package dev.ikna.ui.dev

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import dev.ikna.data.dev.*
import dev.ikna.ui.session.browseUnavailableText
import dev.ikna.ui.settings.IknaSettingsToggleRow
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.IknaDashedRule
import dev.ikna.ui.theme.IknaTextButton
import dev.ikna.ui.theme.IknaWideButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One DEV surface and action contract on Android and desktop. No mock screens. */
@Composable
fun DeveloperToolsPanel(
    tools: DeveloperTools,
    applyProductLimits: Boolean,
    enabled: Boolean = true,
    onOpen: (DeveloperDestination, String?) -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var snapshot by remember(tools) { mutableStateOf<DeveloperDiagnostics?>(null) }
    var selectedDeck by remember(tools) { mutableStateOf<String?>(null) }
    var inspectorOpen by remember(tools) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }

    fun runOperation(operation: suspend () -> Unit) {
        if (!enabled || busy) return
        busy = true
        note = null
        scope.launch {
            try {
                operation()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                note = S.t("dev.tools.009") + " · " + error.toString().take(240)
            } finally {
                busy = false
            }
        }
    }
    suspend fun refresh() {
        val next = withContext(Dispatchers.IO) { tools.snapshot() }
        snapshot = next
        if (next.decks.none { it.id == selectedDeck }) selectedDeck = next.decks.firstOrNull()?.id
    }
    LaunchedEffect(tools) {
        busy = true
        try { refresh() }
        catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch (error: Exception) { note = S.t("dev.tools.009") + " · " + error.toString().take(240) }
        finally { busy = false }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(S.t("dev.tools.001"), style = MaterialTheme.typography.titleSmall)
        IknaSettingsToggleRow(
            title = S.t("dev.tools.003"),
            subtitle = S.t("dev.tools.004"),
            checked = applyProductLimits,
            enabled = enabled && !busy,
            onCheckedChange = { on -> runOperation {
                withContext(Dispatchers.IO) { tools.applyProductLimits(on) }
                refresh()
            } }
        )
        IknaWideButton(
            label = S.t("dev.tools.030"),
            enabled = enabled && !busy,
            height = 46.dp,
            onClick = {
                runOperation {
                    withContext(Dispatchers.IO) { tools.applyShowcaseLook() }
                    note = S.t("dev.tools.031")
                }
            }
        )
        IknaDashedRule(verticalPadding = 2.dp)
        Text(S.t("dev.tools.024"), style = MaterialTheme.typography.labelMedium)
        Text(
            text = S.t("dev.tools.025"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1 to "dev.tools.026", 7 to "dev.tools.027", 14 to "dev.tools.028").forEach { (days, key) ->
                IknaWideButton(
                    label = S.t(key),
                    enabled = enabled && !busy,
                    modifier = Modifier.weight(1f),
                    height = 44.dp,
                    onClick = {
                        runOperation {
                            withContext(Dispatchers.IO) { tools.shiftSandboxDays(days) }
                            refresh()
                            note = S.t("dev.tools.029") + " · " + S.t(key)
                        }
                    }
                )
            }
        }
        IknaDashedRule(verticalPadding = 2.dp)
        IknaTextButton(
            label = S.t(if (inspectorOpen) "dev.tools.033" else "dev.tools.032"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            onClick = { if (enabled && !busy) inspectorOpen = !inspectorOpen }
        )
        if (inspectorOpen) {
            Text(S.t("dev.tools.002"), style = MaterialTheme.typography.bodySmall)
            IknaWideButton(label = S.t("dev.tools.005"), enabled = enabled && !busy, height = 44.dp, onClick = { runOperation { refresh() } })
            snapshot?.let { state ->
                Text(diagnosticsText(state), style = MaterialTheme.typography.bodySmall)
                IknaWideButton(label = S.t("dev.tools.006"), enabled = enabled && !busy, height = 44.dp, onClick = {
                    clipboard.setText(AnnotatedString(diagnosticsText(state)))
                    note = S.t("dev.tools.007")
                })
                Spacer(Modifier.height(2.dp))
                Text(S.t("dev.tools.010"), style = MaterialTheme.typography.labelMedium)
                state.decks.forEach { deck ->
                    IknaWideButton(
                        label = deck.title,
                        filled = selectedDeck == deck.id, enabled = enabled && !busy,
                        height = 44.dp,
                        onClick = { selectedDeck = deck.id }
                    )
                }
                if (state.decks.isEmpty()) Text(S.t("dev.tools.008"), style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IknaWideButton(
                        label = S.t("dev.tools.011"),
                        enabled = enabled && !busy && selectedDeck != null,
                        modifier = Modifier.weight(1f),
                        height = 44.dp,
                        onClick = { onOpen(DeveloperDestination.SESSION, selectedDeck) }
                    )
                    IknaWideButton(
                        label = S.t("dev.tools.012"),
                        enabled = enabled && !busy && selectedDeck != null,
                        modifier = Modifier.weight(1f),
                        height = 44.dp,
                        onClick = {
                            val deck = selectedDeck ?: return@IknaWideButton
                            runOperation {
                                val availability = withContext(Dispatchers.IO) { tools.checkBrowse(deck) }
                                if (availability.available) onOpen(DeveloperDestination.BROWSE, deck)
                                else note = browseUnavailableText(availability)
                            }
                        }
                    )
                }
                Text(
                    text = S.t("dev.tools.020"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IknaWideButton(label = S.t("dev.tools.013"), enabled = enabled && !busy, modifier = Modifier.weight(1f), height = 44.dp, onClick = { onOpen(DeveloperDestination.STATS, null) })
                    IknaWideButton(label = S.t("dev.tools.014"), enabled = enabled && !busy, modifier = Modifier.weight(1f), height = 44.dp, onClick = { onOpen(DeveloperDestination.CATALOG, null) })
                    IknaWideButton(label = S.t("dev.tools.015"), enabled = enabled && !busy, modifier = Modifier.weight(1f), height = 44.dp, onClick = { onOpen(DeveloperDestination.SEARCH, null) })
                }
            }
        }
        if (busy) Text(S.t("dev.tools.019"), style = MaterialTheme.typography.bodySmall)
        note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}

private fun diagnosticsText(state: DeveloperDiagnostics): String = buildString {
    appendLine("DEV · " + java.time.Instant.ofEpochMilli(state.capturedAt))
    appendLine(S.t("dev.tools.016") + ": " + state.governorReason + " · " + state.allowedNew + " / " + state.capacity)
    appendLine(S.t("dev.tools.017") + ": " + (state.planReason ?: "—") + " · " + state.pending + " / " + state.planSize)
    appendLine(S.t("dev.tools.018") + ": " + state.due + " / " + state.backlog + " · " + state.reviewRows + " · " + state.retiredCards)
    appendLine(S.t("dev.tools.021") + ": " + if (state.overrideEnabled) S.t("dev.tools.022") else S.t("dev.tools.023"))
}
