package dev.ikna.desktop
import dev.ikna.domain.session.BrowseAvailability
import dev.ikna.domain.session.BrowseUnavailableReason
import dev.ikna.ui.session.browseUnavailableText
import dev.ikna.ui.decks.IknaDeckActions
import dev.ikna.ui.decks.IknaDeckAppearance
import dev.ikna.ui.decks.IknaDeckProgress
import dev.ikna.ui.decks.describe
import dev.ikna.data.prefs.lookFor
import dev.ikna.domain.phonetics.Phonetics
import dev.ikna.ui.theme.IknaChip
import dev.ikna.ui.theme.IknaTextButton
import dev.ikna.ui.theme.IknaWideButton
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.SolidColor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.ikna.data.prefs.IknaSettings
import dev.ikna.data.prefs.phoneticsFor
import dev.ikna.data.repo.DeckSummary
import dev.ikna.domain.phonetics.PhoneticsMode
import dev.ikna.ui.decks.iknaCardWord
import dev.ikna.ui.decks.iknaPercentDone
import dev.ikna.ui.settings.IknaSettingsGroup
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.IknaButtonTone
import dev.ikna.ui.theme.IknaSegmentedControl
import dev.ikna.ui.theme.iknaNumberStyle
import dev.ikna.ui.theme.IknaPalette
import dev.ikna.ui.theme.IknaProgress
import dev.ikna.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.swing.JFileChooser

/** The languages the transcription pipeline covers, plus the subject-deck case. */
private val DECK_LANGS = listOf("en", "ru", "pl", "es", "fr", "de", "it", "pt")

/** A file bigger than this is not a list of cards; it is a mistake. */
private const val DECK_MAX_FILE_BYTES = 4L * 1024L * 1024L

/**
 * One deck's settings.
 *
 * This is where the transcription switch lives -- per deck, in the deck's own
 * settings, which is what was asked for: not at download time and not a global
 * preference, because a session draws from several decks at once and Polish and
 * Spanish can reasonably want different answers.
 */
@Composable
fun DeckPane(
    container: DesktopContainer,
    settings: IknaSettings,
    palette: IknaPalette,
    deckId: String,
    onStudy: () -> Unit,
    onBrowse: () -> Unit,
    onChanged: () -> Unit,
    onDeleted: () -> Unit,
    onBack: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var deck by remember(deckId) { mutableStateOf<DeckSummary?>(null) }
    var title by remember(deckId) { mutableStateOf("") }
    var pendingRename by remember(deckId) { mutableStateOf<String?>(null) }
    var confirmDelete by remember(deckId) { mutableStateOf(false) }
    var reload by remember(deckId) { mutableStateOf(0) }
    var adding by remember(deckId) { mutableStateOf(false) }
    var note by remember(deckId) { mutableStateOf<String?>(null) }
    var actionNotice by remember(deckId) { mutableStateOf<String?>(null) }
    var changing by remember(deckId) { mutableStateOf(false) }

    LaunchedEffect(deckId, pendingRename) {
        val target = pendingRename ?: return@LaunchedEffect
        delay(250L)
        runCatching { container.deckRepository.rename(deckId, target) }
            .onFailure { logLine("rename failed: " + it) }
        onChanged()
    }


    LaunchedEffect(deckId, reload) {
        val loaded = runCatching { container.deckRepository.deck(deckId) }.getOrNull()
        deck = loaded
        title = loaded?.title ?: ""
    }

    val current = deck
    if (current == null) {
        Centered(S.t("sess.001"), palette)
        return
    }

    val mode = settings.phoneticsFor(current.id)



    // Adding to a deck that exists, which the phone can do and the window could not.
    fun addCards() {
        val file = deckPickFileForRead() ?: return
        if (file.length() > DECK_MAX_FILE_BYTES) {
            note = S.t("add.018")
            return
        }
        val text = runCatching { file.readText() }.getOrNull()
        if (text == null) {
            note = S.t("add.019")
            return
        }
        adding = true
        note = S.t("dp.011")
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val report = container.deckRepository.importText(
                        fileName = file.name,
                        text = text,
                        fallbackTitle = current.title,
                        appendTo = current.id
                    )
                    if (report.installed > 0 && !report.stagedAiImport) {
                        container.learningRepository.invalidatePlan()
                    }
                    report
                }
            }
            adding = false
            outcome
                .onSuccess { report ->
                    note = describe(report)
                    reload += 1
                    onChanged()
                }
                .onFailure { error ->
                    note = S.t("add.019")
                    logLine("deck append failed: " + error)
                }
        }
    }

    // Sending the deck out as text, the phone's share turned into a file dialog.
    fun exportDeck() {
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching { container.deckRepository.exportText(current.id) }.getOrNull()
            }
            if (text == null) {
                note = S.t("share.003")
                return@launch
            }
            if (text.isBlank()) {
                note = S.t("share.004")
                return@launch
            }
            val target = deckPickFileForSave(current.id + ".txt") ?: return@launch
            val saved = withContext(Dispatchers.IO) { runCatching { target.writeText(text) } }
            if (saved.isSuccess) {
                note = S.t("add.026")
            } else {
                note = S.t("share.003")
                logLine("deck export failed: " + saved.exceptionOrNull())
            }
        }
    }

    DesktopScrollablePane(current.title, onBack, readingWidth = 960.dp, icon = dev.ikna.ui.theme.IknaGlyph.SLIDERS) {
        val muted = palette.muted

        val overviewColumn: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                IknaSettingsGroup {
                    Text(
                        text = current.total.toString() + " " + iknaCardWord(current.total),
                        style = iknaNumberStyle(MaterialTheme.typography.labelMedium),
                        color = muted
                    )
                    IknaDeckProgress(
                        introduced = current.introduced,
                        total = current.total,
                        modifier = Modifier.fillMaxWidth(),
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
                                        onChanged()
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
                    dev.ikna.ui.decks.IknaHiddenDeckCards(deckId, settings.suppressed, container.deckRepository, container.settings)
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
                            height = 46.dp,
                            modifier = Modifier.weight(1f),
                            onClick = { addCards() }
                        )
                        IknaWideButton(
                            label = S.t("dp.006"),
                            height = 46.dp,
                            modifier = Modifier.weight(1f),
                            onClick = { exportDeck() }
                        )
                    }
                    val outcome = note
                    if (outcome != null) {
                        Text(
                            text = outcome,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.ink
                        )
                    }
                }
            }
        }

        val settingsColumn: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                IknaSettingsGroup {
                    Text(
                        text = S.t("dp.013"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = muted
                    )
                    Box(Modifier.fillMaxWidth().border(Space.hair, palette.line, dev.ikna.ui.theme.iknaControlShape()).padding(Space.md)) {
                        BasicTextField(value = title, onValueChange = { raw ->
                            val value = raw.take(dev.ikna.data.repo.DeckRepository.MAX_TITLE)
                            title = value; deck = deck?.copy(title = value)
                            pendingRename = value
                        }, singleLine = true, textStyle = MaterialTheme.typography.titleMedium.copy(color = palette.ink),
                            cursorBrush = SolidColor(palette.ink), modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(Space.xs))
                    Text(
                        text = S.t("dp.003") + " · " + (current.lang.takeUnless { it == "custom" }
                            ?.let { java.util.Locale.forLanguageTag(it).getDisplayLanguage(java.util.Locale.forLanguageTag(S.lang)) }
                            ?: S.t("deck.language_unknown")),
                        style = MaterialTheme.typography.bodySmall,
                        color = muted
                    )
                    if (current.hasPhonetics && current.lang in Phonetics.SUPPORTED) {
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
                        defaultMonogram = dev.ikna.ui.decks.monogramOf(current.lang, current.title),
                        deck = current
                    ) { label, tint ->
                        scope.launch { container.settings.setDeckLook(deckId, label, tint) }
                    }
                }

                IknaSettingsGroup {
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                        IknaButton(
                            label = if (confirmDelete) S.t("dp.008") else S.t("dp.007"),
                            palette = palette,
                            tone = if (confirmDelete) IknaButtonTone.DESTRUCTIVE else IknaButtonTone.GHOST,
                            onClick = {
                                if (!confirmDelete) {
                                    confirmDelete = true
                                } else {
                                    scope.launch {
                                        runCatching {
                                            container.deckRepository.delete(current.id)
                                            container.learningRepository.invalidatePlan()
                                        }.onSuccess { onDeleted() }.onFailure { note = S.t("set.057") }
                                    }
                                }
                            }
                        )
                        if (confirmDelete) {
                            IknaButton(
                                label = S.t("prof.cancel"),
                                palette = palette,
                                tone = IknaButtonTone.GHOST,
                                onClick = { confirmDelete = false }
                            )
                        }
                    }
                    if (confirmDelete) {
                        Text(S.t("dp.009"), color = muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth >= 680.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.lg)
                ) {
                    Box(Modifier.weight(1f)) { overviewColumn() }
                    Box(Modifier.weight(1.05f)) { settingsColumn() }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                    overviewColumn()
                    settingsColumn()
                }
            }
        }
        Spacer(Modifier.height(Space.lg))
    }
}

/** Ask for a file of cards to fold into this deck. */
private fun deckPickFileForRead(): File? {
    val chooser = JFileChooser()
    val answer = chooser.showOpenDialog(null)
    return if (answer == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
}

/** Ask where to write this deck out. */
private fun deckPickFileForSave(suggested: String): File? {
    val chooser = JFileChooser()
    chooser.selectedFile = File(suggested)
    val answer = chooser.showSaveDialog(null)
    return if (answer == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
}
