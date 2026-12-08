package dev.ikna.ui.decks

import dev.ikna.domain.session.BrowseAvailability
import dev.ikna.domain.session.BrowseUnavailableReason
import dev.ikna.ui.session.browseUnavailableText
import dev.ikna.ui.text.S

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ikna.AppContainer
import dev.ikna.data.prefs.IknaSettings
import dev.ikna.data.prefs.lookFor
import dev.ikna.data.prefs.phoneticsFor
import dev.ikna.data.repo.DeckRepository
import dev.ikna.data.repo.DeckSummary
import dev.ikna.domain.phonetics.Phonetics
import dev.ikna.domain.phonetics.PhoneticsMode
import dev.ikna.ui.settings.IknaSettingsGroup
import dev.ikna.ui.theme.BarHeight
import dev.ikna.ui.theme.Edge
import dev.ikna.ui.theme.IknaBottomBar
import dev.ikna.ui.theme.IknaButtonTone
import dev.ikna.ui.theme.IknaChip
import dev.ikna.ui.theme.IknaGlyph
import dev.ikna.ui.theme.IknaIconButton
import dev.ikna.ui.theme.IknaProgress
import dev.ikna.ui.theme.IknaSegmentedControl
import dev.ikna.ui.theme.IknaTextButton
import dev.ikna.ui.theme.IknaWideButton
import dev.ikna.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * One deck, and the things that are done to it once rather than every day.
 *
 * The on/off switch is deliberately NOT here. Switching decks is the one action
 * performed while comparing them — this one on, that one off — so it belongs on
 * the list where all of them are visible at once, and duplicating it here would
 * put two controls on one piece of state. The state is shown as a word instead.
 *
 * What lives here is everything that concerns a single deck and is done rarely:
 * the language, sending it to someone, and deleting it. Deleting is the only
 * irreversible action in the app, which is the main reason this is a screen and
 * not a sheet that can be flicked away half-confirmed.
 */
@Composable
fun DeckScreen(
    container: AppContainer,
    settings: IknaSettings,
    deckId: String,
    onStudy: () -> Unit,
    onBrowse: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var deck by remember { mutableStateOf<DeckSummary?>(null) }
    var pendingRename by remember(deckId) { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    var actionNotice by remember(deckId) { mutableStateOf<String?>(null) }
    var changing by remember(deckId) { mutableStateOf(false) }

    LaunchedEffect(deckId, pendingRename) {
        val target = pendingRename ?: return@LaunchedEffect
        delay(250L)
        container.deckRepository.rename(deckId, target)
    }


    // Deleting takes two taps on the same button rather than a dialog, the way
    // erasing everything already works in settings. A dialog asks a question the
    // second tap answers by itself.
    var armed by remember { mutableStateOf(false) }

    suspend fun reload() {
        deck = container.deckRepository.deck(deckId)
    }

    // Adding cards to a deck that already exists: this button, then the file.
    // There was no way to do it at all -- every import made a deck, so a course
    // arriving in portions turned into five decks with the same name.
    var adding by remember { mutableStateOf(false) }
    val more = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val size = sizeOf(context, uri)
            if (size != null && size > MAX_FILE_BYTES) {
                note = S.t("add.018")
                return@launch
            }
            adding = true
            val read = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)
                        ?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            val report = if (read == null) null else withContext(Dispatchers.IO) {
                runCatching {
                    container.deckRepository.importText(
                        fileName = displayName(context, uri),
                        text = read,
                        fallbackTitle = S.t("deckrepo.001"),
                        appendTo = deckId
                    )
                }.getOrNull()
            }
            adding = false
            if (report != null && report.installed > 0) {
                // The day was planned before these cards existed.
                if (!report.stagedAiImport) container.learningRepository.invalidatePlan()
                reload()
            }
            note = if (report == null) S.t("add.019") else describe(report)
        }
    }

    LaunchedEffect(deckId) { reload() }

    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val current = deck

    Box(modifier = Modifier.fillMaxSize()) {
        dev.ikna.ui.theme.IknaBrandPatternBackdrop(intensity = 0.65f)
        Column(modifier = Modifier.fillMaxSize().padding(bottom = BarHeight)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BarHeight)
                    .padding(horizontal = Space.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = current?.title ?: "",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = Space.xs)
                )
            }

            if (current != null) {
                var deckTab by remember(deckId) { mutableStateOf(0) }
                val scrollState = rememberScrollState()
                LaunchedEffect(deckTab) { scrollState.scrollTo(0) }

                IknaSegmentedControl(
                    options = listOf(0 to S.t("dp.020"), 1 to S.t("a11y.002")),
                    selected = deckTab,
                    onSelect = { deckTab = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Edge, vertical = Space.xs)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                        .padding(horizontal = Edge, vertical = Space.sm),
                    verticalArrangement = Arrangement.spacedBy(Space.md)
                ) {
                    if (deckTab == 0) {
                        IknaSettingsGroup {
                            Text(
                                text = stateLine(current),
                                style = MaterialTheme.typography.bodyMedium,
                                color = muted
                            )
                            IknaDeckProgress(
                                introduced = current.introduced,
                                total = current.total,
                                color = dev.ikna.ui.theme.deckTintColor(
                                    settings.lookFor(deckId).tint,
                                    MaterialTheme.colorScheme.primary
                                )
                            )
                            Spacer(Modifier.height(Space.xs))
                            IknaDeckActions(
                                active = current.isActive,
                                changing = changing,
                                onStudy = onStudy,
                                onBrowse = {
                                    scope.launch {
                                        val latest = runCatching {
                                            container.learningRepository.browseDeckAvailability(listOf(deckId))[deckId]
                                        }.getOrNull() ?: BrowseAvailability.blocked(BrowseUnavailableReason.CHECK_FAILED)
                                        if (latest.available) onBrowse()
                                        else actionNotice = browseUnavailableText(latest)
                                    }
                                },
                                onToggle = { active ->
                                    if (!changing) {
                                        changing = true
                                        scope.launch {
                                            try {
                                                container.deckRepository.setActive(deckId, active)
                                                container.learningRepository.invalidatePlan()
                                                deck = deck?.copy(isActive = active)
                                                actionNotice = null
                                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                                throw cancelled
                                            } catch (_: Exception) {
                                                actionNotice = S.t("today.deck_change_failed")
                                            } finally {
                                                changing = false
                                            }
                                        }
                                    }
                                }
                            )
                            IknaHiddenDeckCards(deckId, settings.suppressed, container.deckRepository, container.settings)
                            actionNotice?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        IknaSettingsGroup {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.sm)
                            ) {
                                IknaWideButton(
                                    label = if (adding) S.t("dp.011") else S.t("dp.010"),
                                    enabled = !adding,
                                    height = 48.dp,
                                    modifier = Modifier.weight(1f),
                                    onClick = { more.launch(ACCEPTED_TYPES) }
                                )
                                IknaWideButton(
                                    label = S.t("dp.006"),
                                    height = 48.dp,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        scope.launch {
                                            val body = container.deckRepository.exportText(deckId)
                                            note = when {
                                                body.isBlank() -> S.t("share.004")
                                                !DeckShare.shareText(
                                                    context = context,
                                                    fileName = DeckShare.fileNameFor(current.title),
                                                    body = body,
                                                    chooserTitle = S.t("share.002")
                                                ) -> S.t("share.003")
                                                else -> null
                                            }
                                        }
                                    }
                                )
                            }
                            note?.let { text ->
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = muted
                                )
                            }
                        }
                    } else {
                        IknaSettingsGroup {
                            Text(
                                text = S.t("dp.013"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = muted
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(Space.hair, MaterialTheme.colorScheme.outline, dev.ikna.ui.theme.iknaControlShape())
                                    .padding(horizontal = Space.md, vertical = Space.sm)
                            ) {
                                BasicTextField(
                                    value = current.title,
                                    onValueChange = { raw ->
                                        val value = raw.take(DeckRepository.MAX_TITLE)
                                        deck = deck?.copy(title = value)
                                        pendingRename = value
                                    },
                                    textStyle = MaterialTheme.typography.titleMedium.copy(
                                        color = MaterialTheme.colorScheme.onBackground
                                    ),
                                    singleLine = true,
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text(
                                text = S.t("dp.003") + " · " + (current.lang.takeUnless { it == "custom" }
                                    ?.let { java.util.Locale.forLanguageTag(it).getDisplayLanguage(java.util.Locale.forLanguageTag(S.lang)) }
                                    ?: S.t("deck.language_unknown")),
                                style = MaterialTheme.typography.bodySmall,
                                color = muted
                            )
                            if (current.hasPhonetics && current.lang in Phonetics.SUPPORTED) {
                                val mode = settings.phoneticsFor(deckId)
                                Spacer(Modifier.height(Space.xs))
                                Text(
                                    text = S.t("dp.014"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = muted
                                )
                                Text(
                                    text = S.t("dp.015"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = muted
                                )
                                IknaSegmentedControl(
                                    options = listOf(
                                        PhoneticsMode.RESPELL to S.t("dp.016"),
                                        PhoneticsMode.IPA to S.t("dp.017"),
                                        PhoneticsMode.OFF to S.t("dp.018")
                                    ),
                                    selected = mode,
                                    onSelect = { next ->
                                        scope.launch { container.settings.setDeckPhonetic(deckId, next) }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = Phonetics.sample(current.lang, mode) ?: S.t("dp.019"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = muted
                                )
                            }
                        }

                        IknaSettingsGroup {
                            IknaDeckAppearance(
                                look = settings.lookFor(deckId),
                                defaultMonogram = monogramOf(current.lang, current.title),
                                deck = current
                            ) { label, tint ->
                                scope.launch { container.settings.setDeckLook(deckId, label, tint) }
                            }
                        }

                        IknaSettingsGroup {
                            Text(
                                text = S.t("dp.009"),
                                style = MaterialTheme.typography.bodySmall,
                                color = muted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                                IknaWideButton(
                                    label = if (armed) S.t("dp.008") else S.t("dp.007"),
                                    height = 48.dp,
                                    fillWidth = false,
                                    tone = if (armed) IknaButtonTone.DESTRUCTIVE else IknaButtonTone.GHOST,
                                    onClick = {
                                        if (!armed) {
                                            armed = true
                                        } else {
                                            scope.launch {
                                                container.deckRepository.delete(deckId)
                                                container.learningRepository.invalidatePlan()
                                                onBack()
                                            }
                                        }
                                    }
                                )
                                if (armed) {
                                    IknaTextButton(
                                        label = S.t("prof.cancel"),
                                        color = muted,
                                        onClick = { armed = false }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(Space.xl))
                }
            }
        }
        IknaBottomBar(modifier = Modifier.align(Alignment.BottomCenter)) {
            IknaIconButton(glyph = IknaGlyph.BACK, onClick = onBack, label = S.t("a11y.001"))
        }
    }
}

/** State and position in the deck; the named progress line owns the percentage. */
private fun stateLine(deck: DeckSummary): String {
    val state = if (deck.isActive) S.t("dp.001") else S.t("dp.002")
    return state + " · " + deck.introduced + " / " + deck.total
}
