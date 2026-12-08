package dev.ikna.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import dev.ikna.ui.settings.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import dev.ikna.data.dev.IknaDataProfile
import dev.ikna.data.prefs.FontStore
import dev.ikna.data.prefs.FontMode
import dev.ikna.data.prefs.IknaAppearanceVariant
import dev.ikna.data.prefs.IknaSettings
import dev.ikna.data.prefs.LANGUAGE_SYSTEM
import dev.ikna.data.prefs.ThemeMode
import dev.ikna.data.update.DesktopUpdatePackage
import dev.ikna.data.update.DesktopUpdateRelease
import dev.ikna.data.update.UpdateCheck
import dev.ikna.data.update.formatInstalledBuildLabel
import dev.ikna.data.update.megabytes
import dev.ikna.ui.text.S
import dev.ikna.ui.text.UI_LANGUAGES
import dev.ikna.ui.text.uiLanguageLabel
import dev.ikna.ui.theme.IknaButtonTone
import dev.ikna.ui.theme.IknaChip
import dev.ikna.ui.theme.IknaGlyph
import dev.ikna.ui.theme.IknaHexField
import dev.ikna.ui.theme.IknaPalette
import dev.ikna.ui.theme.IknaSegmentedControl
import dev.ikna.ui.theme.IknaSwatch
import dev.ikna.ui.theme.IknaWideButton
import dev.ikna.ui.theme.Space
import dev.ikna.ui.theme.MIN_READABLE_CONTRAST
import dev.ikna.ui.theme.contrastRatio
import dev.ikna.ui.theme.hexOf
import dev.ikna.ui.theme.palettePreviewUsesGrey
import dev.ikna.ui.theme.parseHexColor
import dev.ikna.ui.theme.ratioText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Application settings.
 *
 * The same controls the phone has, in the same order, drawn by the same code
 * wherever there is code to share: the palettes are the phone's own tiles, the
 * lighting is the phone's own chips, and the custom colours are the phone's own
 * swatch-and-hex rows. A desktop settings screen that offered a list of palette
 * names instead of the palettes would be a different app wearing the same name.
 *
 * Speech and Anki import appear with their real headings and a line saying they
 * are not available on the desktop yet. Leaving them out entirely would read as
 * "this build has fewer features and does not say which".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsPane(
    container: DesktopContainer,
    settings: IknaSettings,
    palette: IknaPalette,
    onOpenBackup: () -> Unit = {},
    onWiped: () -> Unit = {},
    onRestartRequested: () -> Unit,
    onOpenDeveloper: (dev.ikna.data.dev.DeveloperDestination, String?) -> Unit = { _, _ -> },
    onBack: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()

    // Every setting is written through here.
    //
    // Storing a preference is the one thing this screen does, and it is the one
    // thing that reaches outside the process: a file, a folder, a filesystem
    // that may be read-only, locked by a backup agent, or -- as it turned out --
    // served by a runtime image with no sun.misc.Unsafe in it. A raw
    // scope.launch turns any of that into an uncaught exception on the UI
    // thread. The choice is either written down or it is not, and the log says
    // which; the window stays.
    val save: (suspend () -> Unit) -> Unit = { block ->
        scope.launch {
            runCatching { block() }
                .onFailure { error -> logLine("settings write failed: " + error) }
        }
    }

    // Notes and armed states for the sections that touch the disk.
    var fontNote by remember { mutableStateOf<String?>(null) }
    var dataNote by remember { mutableStateOf<String?>(null) }
    var advancedNote by remember { mutableStateOf<String?>(null) }
    var syncFileBusy by remember { mutableStateOf(false) }
    var syncFileStatus by remember { mutableStateOf<String?>(null) }
    var syncFileError by remember { mutableStateOf(false) }
    var updateNote by remember { mutableStateOf<String?>(null) }
    var desktopUpdate by remember { mutableStateOf<DesktopUpdateRelease?>(null) }
    var checking by remember { mutableStateOf(false) }
    val quitForUpdate = LocalDesktopQuitForUpdate.current
    val updateDownload = rememberDesktopUpdateDownload(container.home, quitForUpdate)
    // Rare stays closed; DEV exit is visible outside the fold.
    var advancedOpen by remember { mutableStateOf(false) }
    var developerRestarting by remember { mutableStateOf(false) }
    var resetAsking by remember { mutableStateOf(false) }
    var wipeArmed by remember { mutableStateOf(false) }
    var wiping by remember { mutableStateOf(false) }
    var diagOpen by remember { mutableStateOf(false) }
    var diagText by remember { mutableStateOf("") }

    fun switchDeveloperProfile(profile: IknaDataProfile) {
        check(!developerRestarting)
        container.requestDataProfile(profile)
        try { onRestartRequested(); developerRestarting = true }
        catch (failure: Exception) {
            container.requestDataProfile(container.dataProfile)
            throw failure
        }
    }

    var selectedSection by remember { mutableStateOf("load") }
    val sections = listOf("load" to "set.091", "look" to "set.092", "language" to "set.093",
        "font" to "set.095", "keys" to "keys.001",
        "update" to "set.140", "data" to "set.097", "advanced" to "set.098")
    DesktopPaneFrame(S.t("set.012"), onBack, icon = IknaGlyph.GEAR) {
        val scrollState = rememberScrollState()
        LaunchedEffect(selectedSection) { scrollState.scrollTo(0) }

        val categoryBody: @Composable () -> Unit = {
            when (selectedSection) {
                "load" -> {
                    IknaSettingsSection(S.t("set.013"), null, icon = iknaSettingsSectionGlyph("load"), showBreak = false) {
                        IknaSettingsGroup {
                            IknaSegmentedControl(
                                options = listOf(true to S.t("set.015"), false to S.t("set.016")),
                                selected = settings.autoLoad,
                                onSelect = { auto -> save { container.settings.setAutoLoad(auto) } },
                                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()
                            )
                            if (!settings.autoLoad) {
                                Spacer(Modifier.height(6.dp))
                                IknaSettingsStepper(settings.manualLoad, enabled = true) { value ->
                                    save { container.settings.setManualLoad(value) }
                                }
                                Text(S.t("set.018"), style = MaterialTheme.typography.labelMedium, color = palette.muted)
                            }
                        }
                    }
                }
                "look" -> {
                    IknaSettingsSection(S.t("set.019"), null, icon = iknaSettingsSectionGlyph("look"), showBreak = false) {
                        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                            IknaSettingsGroup(title = S.t("set.114")) {
                                IknaPaletteTiles(
                                    selectedId = settings.paletteId,
                                    // Match the desktop shell's SYSTEM fallback to dark.
                                    grey = palettePreviewUsesGrey(settings, systemDark = true),
                                    columns = 4,
                                    onPick = { id -> save { container.settings.setPalette(id) } }
                                )
                            }

                            IknaSettingsGroup(title = S.t("set.app_icon")) {
                                IknaAppIconPicker(
                                    settings = settings,
                                    columns = 6,
                                    hint = S.t("set.app_icon_hint_desktop"),
                                    onPick = { id -> save { container.settings.setAppIcon(id) } }
                                )
                            }

                            IknaSettingsGroup {
                                Text(
                                    text = S.t("set.122"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.muted
                                )
                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    if (maxWidth >= 460.dp) {
                                        IknaSegmentedControl(
                                            options = ThemeMode.entries.map { it to themeLabel(it) },
                                            selected = settings.theme,
                                            onSelect = { mode -> save { container.settings.setTheme(mode) } },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            IknaSegmentedControl(
                                                options = listOf(ThemeMode.DARK, ThemeMode.GREY).map { it to themeLabel(it) },
                                                selected = settings.theme,
                                                onSelect = { mode -> save { container.settings.setTheme(mode) } },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            IknaSegmentedControl(
                                                options = listOf(ThemeMode.SYSTEM, ThemeMode.CUSTOM).map { it to themeLabel(it) },
                                                selected = settings.theme,
                                                onSelect = { mode -> save { container.settings.setTheme(mode) } },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = S.t("set.153"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.muted
                                )
                                IknaSegmentedControl(
                                    options = listOf(
                                        IknaAppearanceVariant.ANGULAR to S.t("set.151"),
                                        IknaAppearanceVariant.ROUNDED to S.t("set.152")
                                    ),
                                    selected = settings.appearanceVariant,
                                    onSelect = { variant -> save { container.settings.setAppearanceVariant(variant) } },
                                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()
                                )
                                if (settings.theme == ThemeMode.CUSTOM) {
                                    Spacer(Modifier.height(8.dp))
                                    CustomColors(settings = settings, palette = palette) { bg, ink, muted, accent ->
                                        save { container.settings.setCustomColors(bg, ink, muted, accent) }
                                    }
                                }
                            }

                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                if (maxWidth >= 560.dp) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                        horizontalArrangement = Arrangement.spacedBy(Space.md)
                                    ) {
                                        IknaSettingsGroup(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                            ToggleRow(S.t("set.020"), settings.animations, palette) {
                                                save { container.settings.setAnimations(it) }
                                            }
                                            ToggleRow(S.t("set.ui_sounds"), settings.uiSounds, palette) {
                                                save { container.settings.setUiSounds(it) }
                                            }
                                            ToggleRow(S.t("deck.background_anim"), settings.deckBackgroundAnimation, palette) {
                                                save { container.settings.setDeckBackgroundAnimation(it) }
                                            }
                                        }
                                        IknaSettingsGroup(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                            ToggleRow(S.t("bar.compact_sidebar"), settings.desktopCompactSidebar, palette) {
                                                save { container.settings.setDesktopCompactSidebar(it) }
                                            }
                                            ToggleRow(S.t("bar.dock_top"), settings.homeDockAtTop, palette) {
                                                save { container.settings.setHomeDockAtTop(it) }
                                            }
                                            ToggleRow(S.t("bar.dock_full"), settings.homeDockFullWidth, palette) {
                                                save { container.settings.setHomeDockFullWidth(it) }
                                            }
                                        }
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                                        IknaSettingsGroup {
                                            ToggleRow(S.t("set.020"), settings.animations, palette) {
                                                save { container.settings.setAnimations(it) }
                                            }
                                            ToggleRow(S.t("set.ui_sounds"), settings.uiSounds, palette) {
                                                save { container.settings.setUiSounds(it) }
                                            }
                                            ToggleRow(S.t("deck.background_anim"), settings.deckBackgroundAnimation, palette) {
                                                save { container.settings.setDeckBackgroundAnimation(it) }
                                            }
                                        }
                                        IknaSettingsGroup {
                                            ToggleRow(S.t("bar.compact_sidebar"), settings.desktopCompactSidebar, palette) {
                                                save { container.settings.setDesktopCompactSidebar(it) }
                                            }
                                            ToggleRow(S.t("bar.dock_top"), settings.homeDockAtTop, palette) {
                                                save { container.settings.setHomeDockAtTop(it) }
                                            }
                                            ToggleRow(S.t("bar.dock_full"), settings.homeDockFullWidth, palette) {
                                                save { container.settings.setHomeDockFullWidth(it) }
                                            }
                                        }
                                    }
                                }
                            }

                            IknaSettingsGroup(title = S.t("card.look_title")) {
                                IknaCardAppearanceSettings(
                                    surfaceStyle = settings.cardSurfaceStyle,
                                    textAlign = settings.cardTextAlign,
                                    fontScale = settings.cardFontScale,
                                    minimalChrome = settings.cardMinimalChrome,
                                    onSurfaceStyle = { style -> save { container.settings.setCardSurfaceStyle(style) } },
                                    onTextAlign = { align -> save { container.settings.setCardTextAlign(align) } },
                                    onFontScale = { scale -> save { container.settings.setCardFontScale(scale) } },
                                    onMinimalChrome = { minimal -> save { container.settings.setCardMinimalChrome(minimal) } }
                                )
                            }

                            IknaSettingsGroup {
                                dev.ikna.ui.decks.IknaDeckBackgroundSettings(
                                    background = settings.deckBackground,
                                    onBackground = { background -> save { container.settings.setDeckBackground(background) } }
                                )
                            }
                        }
                    }
                }
                "language" -> {
                    IknaSettingsSection(S.t("set.024"), null, icon = iknaSettingsSectionGlyph("language"), showBreak = false) {
                        IknaSettingsGroup {
                            val languages = listOf(LANGUAGE_SYSTEM) + UI_LANGUAGES.map { it.code }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                languages.forEach { code ->
                                    val label = if (code == LANGUAGE_SYSTEM) S.t("set.099")
                                    else uiLanguageLabel(code) ?: code.uppercase()
                                    IknaChip(label, selected = settings.language == code,
                                        onClick = { save { container.settings.setLanguage(code) } })
                                }
                            }
                        }
                    }
                }
                "font" -> {
                    IknaSettingsSection(S.t("set.040"), S.t("set.041"), icon = iknaSettingsSectionGlyph("font"), showBreak = false) {
                        IknaSettingsGroup {
                            Text(
                                text = when (settings.fontMode) {
                                    FontMode.GEOLOGICA -> S.t("set.042")
                                    FontMode.CUSTOM -> S.t("set.043") + settings.fontName
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IknaChip(S.t("set.150"), selected = settings.fontMode == FontMode.GEOLOGICA, onClick = {
                                    save { container.settings.setFontMode(FontMode.GEOLOGICA) }
                                })
                                if (settings.fontName.isNotBlank()) {
                                    IknaChip(settings.fontName, selected = settings.fontMode == FontMode.CUSTOM, onClick = {
                                        save { container.settings.setFontMode(FontMode.CUSTOM) }
                                    })
                                }
                            }
                            IknaButton(label = S.t("set.044"), palette = palette) {
                                val picked = pickFileForRead(S.t("set.040"))
                                if (picked != null) {
                                    val problem = runCatching {
                                        picked.inputStream().use { stream -> FontStore.install(stream) }
                                    }.getOrElse { S.t("set.057") }
                                    if (problem == null) {
                                        save { container.settings.setCustomFont(picked.name) }
                                        fontNote = null
                                    } else {
                                        fontNote = problem
                                    }
                                }
                            }
                            fontNote?.let { line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
                "keys" -> {
                    IknaSettingsSection(S.t("keys.001"), S.t("keys.002"), icon = iknaSettingsSectionGlyph("keys"), showBreak = false) {
                        IknaSettingsGroup {
                            HotkeySettingsContent(
                                settings = settings,
                                palette = palette,
                                onSetHotkey = { action, chord ->
                                    save { container.settings.setHotkey(action, chord) }
                                },
                                onResetHotkeys = {
                                    save { container.settings.setHotkeys(IknaSettings().hotkeys) }
                                }
                            )
                        }
                    }
                }
                "update" -> {
                    IknaSettingsSection(S.t("set.138"), S.t("set.139"), icon = iknaSettingsSectionGlyph("update"), showBreak = false) {
                        IknaSettingsGroup {
                            ToggleRow(S.t("upd.008"), settings.updateCheck, palette) {
                                save { container.settings.setUpdateCheck(it) }
                            }
                            Text(
                                text = S.t("upd.009"),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                            Spacer(Modifier.height(4.dp))
                            ToggleRow(S.t("upd.029"), settings.updateMainChannel, palette) {
                                save { container.settings.setUpdateMainChannel(it) }
                            }
                            Text(
                                text = S.t("upd.030"),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = S.t("upd.011") + formatInstalledBuildLabel(APP_VERSION),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                            if (settings.updateSkipped.isNotEmpty()) {
                                Text(
                                    text = S.t("upd.015") + settings.updateSkipped,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IknaButton(
                                    label = if (checking) S.t("upd.014") else S.t("upd.010"),
                                    palette = palette,
                                    filled = true,
                                    enabled = !checking && !updateDownload.busy
                                ) {
                                    scope.launch {
                                        checking = true
                                        val release = runCatching {
                                            UpdateCheck(APP_VERSION).latestDesktop(
                                                osName = System.getProperty("os.name").orEmpty(),
                                                architecture = System.getProperty("os.arch").orEmpty(),
                                                includeMainCommits = settings.updateMainChannel
                                            )
                                        }.getOrNull()
                                        checking = false
                                        desktopUpdate = release
                                        save { container.settings.markUpdateChecked(System.currentTimeMillis()) }
                                        updateNote = if (release == null) S.t("upd.012")
                                        else S.t("upd.016") + release.version
                                    }
                                }
                                IknaButton(label = S.t("upd.013"), palette = palette) {
                                    openInBrowser(UpdateCheck.RELEASES_PAGE)
                                }
                            }
                            updateNote?.let { line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.ink
                                )
                            }
                            desktopUpdate?.let { release ->
                                val target = remember(release) { resolveDesktopUpdateTarget(release) }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (target != null && target.asset.sizeBytes > 0L) {
                                        Text(
                                            text = S.t("upd.002") + megabytes(target.asset.sizeBytes) + " " + S.t("upd.003"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.muted
                                        )
                                    }
                                    if (release.notes.isNotBlank()) {
                                        Text(release.notes, style = MaterialTheme.typography.bodySmall, color = palette.muted, maxLines = 5)
                                    }
                                    if (updateDownload.phase == DesktopUpdatePhase.IDLE) {
                                        if (target != null) {
                                            IknaWideButton(
                                                label = S.t("upd.005"),
                                                filled = true,
                                                height = 46.dp,
                                                onClick = { updateDownload.start(release) }
                                            )
                                        }
                                    } else {
                                        DesktopUpdateDownloadPanel(
                                            state = updateDownload,
                                            release = release,
                                            onBrowser = { openInBrowser(target?.asset?.url ?: UpdateCheck.RELEASES_PAGE) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                "data" -> {
                    IknaSettingsSection(S.t("set.052"), null, icon = iknaSettingsSectionGlyph("data"), showBreak = false) {
                        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                            LocalProfileSettingsCard(
                                profileName = settings.profileName,
                                onSaveName = { name -> save { container.settings.setProfileName(name) } }
                            )
                            if (!container.isDeveloperMode) {
                                DeviceSyncSettings(
                                    controller = container.deviceSync,
                                    localProfileName = settings.profileName
                                )
                                IknaSettingsGroup {
                                    dev.ikna.ui.settings.SyncFilePanel(
                                        busy = syncFileBusy,
                                        statusMessage = syncFileStatus,
                                        isError = syncFileError,
                                        onExportFile = {
                                            val chooser = javax.swing.JFileChooser().apply {
                                                selectedFile = File("ikna-sync.${dev.ikna.sync.SyncDeltaFile.FILE_EXTENSION}")
                                            }
                                            if (chooser.showSaveDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) {
                                                val dest = chooser.selectedFile
                                                if (!dest.exists() || javax.swing.JOptionPane.showConfirmDialog(
                                                        chooser, dest.path, S.t("stats.save"), javax.swing.JOptionPane.YES_NO_OPTION
                                                    ) == javax.swing.JOptionPane.YES_OPTION
                                                ) {
                                                    syncFileBusy = true
                                                    syncFileError = false
                                                    syncFileStatus = null
                                                    scope.launch {
                                                        try {
                                                            val exported = dev.ikna.sync.SyncDeltaFile.exportFrom(
                                                                container.restoreRepository,
                                                                profileName = settings.profileName
                                                            )
                                                            withContext(Dispatchers.IO) { dest.writeBytes(exported.bytes) }
                                                            syncFileStatus = S.t("sync.file_exported")
                                                                .replace("{count}", exported.recordCount.toString())
                                                        } catch (_: Exception) {
                                                            syncFileError = true
                                                            syncFileStatus = S.t("sync.file_error")
                                                        } finally {
                                                            syncFileBusy = false
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        onMergeFile = {
                                            val chooser = javax.swing.JFileChooser()
                                            if (chooser.showOpenDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) {
                                                val src = chooser.selectedFile
                                                syncFileBusy = true
                                                syncFileError = false
                                                syncFileStatus = null
                                                scope.launch {
                                                    try {
                                                        val bytes = withContext(Dispatchers.IO) {
                                                            src.inputStream().use { dev.ikna.sync.SyncDeltaFile.readBounded(it) }
                                                        }
                                                        val merged = dev.ikna.sync.SyncDeltaFile.mergeInto(
                                                            bytes,
                                                            container.restoreRepository
                                                        )
                                                        syncFileStatus = S.t("sync.file_merged")
                                                            .replace("{imported}", merged.imported.toString())
                                                            .replace("{skipped}", merged.skipped.toString())
                                                    } catch (_: Exception) {
                                                        syncFileError = true
                                                        syncFileStatus = S.t("sync.file_error")
                                                    } finally {
                                                        syncFileBusy = false
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                            } else {
                                IknaSettingsGroup(title = S.t("sync.title")) {
                                    Text(
                                        text = S.t("sync.dev_notice"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.muted
                                    )
                                }
                            }

                            IknaSettingsGroup(title = S.t("set.053")) {
                                ToggleRow(S.t("set.054"), settings.autoExport, palette) {
                                    save { container.settings.setAutoExport(it) }
                                }
                                Text(
                                    text = container.home.absolutePath,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IknaButton(label = S.t("set.056"), palette = palette) {
                                        scope.launch {
                                            val target = File(container.home, "export")
                                            val written = runCatching {
                                                target.mkdirs()
                                                var count = 0
                                                container.deckRepository.decks().forEach { deck ->
                                                    val body = container.deckRepository.exportText(deck.id)
                                                    if (body.isNotBlank()) {
                                                        File(target, fileNameFor(deck.title)).writeText(body)
                                                        count += 1
                                                    }
                                                }
                                                count
                                            }.getOrNull()
                                            dataNote = when {
                                                written == null -> S.t("set.057")
                                                written == 0 -> S.t("set.058")
                                                else -> target.absolutePath
                                            }
                                        }
                                    }
                                    IknaButton(label = S.t("pc.011"), palette = palette) {
                                        openFolder(container.home)
                                    }
                                    IknaButton(label = S.t("bk.001"), palette = palette) {
                                        onOpenBackup()
                                    }
                                }
                                val hidden = settings.suppressed.split(",").count { it.isNotBlank() }
                                if (hidden > 0) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = S.t("set.135") + hidden,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted
                                    )
                                    IknaButton(label = S.t("set.136"), palette = palette) {
                                        scope.launch {
                                            try {
                                                container.settings.clearSuppressed()
                                                container.learningRepository.invalidatePlan()
                                                dataNote = S.t("set.137")
                                            } catch (cancelled: CancellationException) {
                                                throw cancelled
                                            } catch (error: Exception) {
                                                logLine("clear suppressed failed: " + error)
                                                dataNote = S.t("set.057")
                                            }
                                        }
                                    }
                                }
                            }

                            IknaSettingsGroup(title = S.t("diag.001"), subtitle = S.t("diag.002")) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IknaButton(
                                        label = if (diagOpen) S.t("diag.004") else S.t("diag.003"),
                                        palette = palette
                                    ) {
                                        if (diagOpen) {
                                            diagOpen = false
                                        } else {
                                            diagOpen = true
                                            diagText = S.t("diag.005")
                                            scope.launch {
                                                diagText = runCatching { diagnosticsText(container) }
                                                    .getOrElse { S.t("diag.008") }
                                            }
                                        }
                                    }
                                    if (diagOpen) {
                                        IknaButton(label = S.t("diag.006"), palette = palette) {
                                            writeClipboardText(diagText)
                                            dataNote = S.t("diag.007")
                                        }
                                    }
                                }
                                if (diagOpen) {
                                    Text(
                                        text = diagText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted
                                    )
                                }
                                dataNote?.let { line ->
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.ink
                                    )
                                }
                            }
                        }
                    }
                }
                "advanced" -> {
                    IknaSettingsSection(S.t("set.063"), null, icon = iknaSettingsSectionGlyph("advanced"), showBreak = false) {
                        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                            if (container.isDeveloperMode) {
                                IknaSettingsGroup {
                                    dev.ikna.ui.dev.DeveloperProfileControls(
                                        profile = container.dataProfile,
                                        enabled = !developerRestarting,
                                        scenarioId = settings.developerScenario,
                                        onQuickShowcase = {
                                            check(!developerRestarting)
                                            container.requestDeveloperScenario(dev.ikna.data.dev.DeveloperScenario.SHOWCASE_ONBOARDING)
                                            try { switchDeveloperProfile(IknaDataProfile.DEVELOPER) }
                                            catch (failure: Exception) {
                                                container.cancelDeveloperScenarioRequest()
                                                throw failure
                                            }
                                        },
                                        onSwitch = ::switchDeveloperProfile
                                    )
                                }
                            }
                            IknaSettingsGroup {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IknaButton(
                                        label = if (advancedOpen) S.t("set.065") else S.t("set.066"),
                                        palette = palette
                                    ) { if (!developerRestarting) advancedOpen = !advancedOpen }
                                }
                                if (advancedOpen) {
                                    if (!container.isDeveloperMode) {
                                        dev.ikna.ui.dev.DeveloperProfileControls(
                                            profile = container.dataProfile, enabled = !developerRestarting,
                                            onSwitch = ::switchDeveloperProfile
                                        )
                                    } else {
                                        dev.ikna.ui.dev.DeveloperScenarioControls(
                                            scenarioId = settings.developerScenario, enabled = !developerRestarting,
                                            onReseed = { scenario ->
                                                check(!developerRestarting)
                                                container.requestDeveloperScenario(scenario)
                                                try { switchDeveloperProfile(IknaDataProfile.DEVELOPER) }
                                                catch (failure: Exception) {
                                                    container.cancelDeveloperScenarioRequest()
                                                    throw failure
                                                }
                                            }
                                        )
                                        container.developerTools?.let { tools ->
                                            dev.ikna.ui.dev.DeveloperToolsPanel(
                                                tools = tools, enabled = !developerRestarting,
                                                applyProductLimits = settings.developerApplyProductLimits,
                                                onOpen = onOpenDeveloper
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = S.t("set.144"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.ink
                                    )
                                    IknaSettingsToggleRow(
                                        title = S.t("pseudo.001"),
                                        subtitle = S.t("pseudo.002"),
                                        checked = settings.pseudoLocale,
                                        onCheckedChange = { on ->
                                            save { container.settings.setPseudoLocale(on) }
                                        }
                                    )
                                    IknaSettingsToggleRow(
                                        title = S.t("inspector.001"),
                                        subtitle = S.t("inspector.002"),
                                        checked = settings.elementInspector,
                                        onCheckedChange = { on ->
                                            save { container.settings.setElementInspector(on) }
                                        }
                                    )
                                    if (container.isDeveloperMode) {
                                        IknaButton(label = S.t("set.067"), palette = palette) {
                                            scope.launch {
                                                runCatching { container.componentRepository.rebuildFromReviews() }
                                                    .onFailure { error -> logLine("rebuild failed: " + error) }
                                                advancedNote = S.t("set.068")
                                            }
                                        }
                                    }
                                    if (!resetAsking) {
                                        IknaButton(label = S.t("set.070"), palette = palette) { resetAsking = true }
                                    } else {
                                        Text(
                                            text = S.t("set.078"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.ink
                                        )
                                        Text(
                                            text = S.t("set.079") + "\n\n" + S.t("sync.reset_warning"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.muted
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            IknaButton(
                                                label = S.t("set.080"),
                                                palette = palette,
                                                tone = IknaButtonTone.DESTRUCTIVE
                                            ) {
                                                scope.launch {
                                                    try {
                                                        withContext(Dispatchers.IO) { container.resetProgress() }
                                                        advancedNote = S.t("set.081")
                                                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                                        throw cancelled
                                                    } catch (_: Exception) {
                                                        advancedNote = S.t("sync.reset_failed")
                                                    }
                                                    resetAsking = false
                                                }
                                            }
                                            IknaButton(label = S.t("set.082"), palette = palette, tone = IknaButtonTone.GHOST) {
                                                resetAsking = false
                                            }
                                        }
                                    }
                                }
                            }

                            if (advancedOpen) {
                                IknaSettingsGroup(title = S.t("set.071"), subtitle = S.t("pc.021")) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        IknaButton(
                                            label = if (wipeArmed) S.t("set.073") else S.t("set.074"),
                                            enabled = !wiping,
                                            palette = palette,
                                            tone = if (wipeArmed) IknaButtonTone.DESTRUCTIVE else IknaButtonTone.SECONDARY
                                        ) {
                                            if (!wipeArmed) {
                                                wipeArmed = true
                                                advancedNote = S.t("set.075")
                                            } else {
                                                wipeArmed = false
                                                wiping = true
                                                scope.launch {
                                                    try {
                                                        withContext(Dispatchers.IO) {
                                                            backupDeckTextsThenWipe(
                                                                exportRoot = File(container.home, "export"),
                                                                decks = { container.deckRepository.decks() },
                                                                fileName = { deck -> fileNameFor(deck.title) },
                                                                exportText = { deck -> container.deckRepository.exportText(deck.id) },
                                                                wipe = { container.wipeAllData() }
                                                            )
                                                        }
                                                        advancedNote = null
                                                        onWiped()
                                                    } catch (cancelled: CancellationException) {
                                                        throw cancelled
                                                    } catch (error: Exception) {
                                                        logLine("backup or wipe failed: " + error)
                                                        advancedNote = S.t(if (error is PreWipeDeckBackupException)
                                                            "wipe.003" else "wipe.002")
                                                    } finally {
                                                        wiping = false
                                                    }
                                                }
                                            }
                                        }
                                        if (wipeArmed && !wiping) {
                                            IknaButton(label = S.t("set.082"), palette = palette, tone = IknaButtonTone.GHOST) {
                                                wipeArmed = false
                                                advancedNote = null
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (wipeArmed) S.t("set.076") else S.t("set.077"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (wipeArmed) MaterialTheme.colorScheme.error else palette.muted
                                    )
                                }
                            }

                            advancedNote?.let { line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.ink
                                )
                            }
                        }
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxSize()
                .align(Alignment.CenterHorizontally)
        ) {
            if (maxWidth >= 760.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 40.dp, vertical = Space.sm),
                    horizontalArrangement = Arrangement.spacedBy(Space.xl)
                ) {
                    IknaSettingsSidebar(
                        categories = sections.map { it.first to S.t(it.second) },
                        selectedId = selectedSection,
                        onSelect = { selectedSection = it },
                        modifier = Modifier
                            .width(216.dp)
                            .fillMaxHeight()
                            .padding(top = Space.md)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(scrollState)
                            .padding(bottom = 32.dp)
                    ) {
                        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                            categoryBody()
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    IknaSettingsCategoryTabs(
                        categories = sections,
                        selectedId = selectedSection,
                        animations = settings.animations,
                        onSelect = { selectedSection = it },
                        horizontalPadding = 24.dp
                    )
                    dev.ikna.ui.theme.IknaRule(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 24.dp, vertical = Space.sm)
                    ) {
                        categoryBody()
                        Spacer(Modifier.height(32.dp))
                    }
                }
            }
            dev.ikna.ui.theme.IknaScrollToTopButton(
                scrollState = scrollState,
                modifier = Modifier.align(Alignment.BottomEnd).padding(Space.lg)
            )
        }
    }
}

/** A name on the left, a switch on the right, the whole row a click target. */
@Composable
private fun ToggleRow(title: String, checked: Boolean, palette: IknaPalette, onCheckedChange: (Boolean) -> Unit) {
    IknaSettingsToggleRow(title, null, checked, onCheckedChange = onCheckedChange)
}

/** The four colours of a custom scheme, with the contrast they produce. */
@Composable
private fun CustomColors(
    settings: IknaSettings,
    palette: IknaPalette,
    onChange: (Int, Int, Int, Int) -> Unit
) {
    val background = Color(settings.customBackground)
    val ink = Color(settings.customInk)
    val muted = Color(settings.customMuted)
    val accent = Color(settings.customAccent)

    ColorRow(S.t("set.083"), background, palette) {
        onChange(it, settings.customInk, settings.customMuted, settings.customAccent)
    }
    ColorRow(S.t("set.084"), ink, palette) {
        onChange(settings.customBackground, it, settings.customMuted, settings.customAccent)
    }
    ColorRow(S.t("set.085"), muted, palette) {
        onChange(settings.customBackground, settings.customInk, it, settings.customAccent)
    }
    ColorRow(S.t("set.086"), accent, palette) {
        onChange(settings.customBackground, settings.customInk, settings.customMuted, it)
    }

    Spacer(Modifier.height(12.dp))

    val inkRatio = contrastRatio(ink, background)
    val mutedRatio = contrastRatio(muted, background)
    val accentRatio = contrastRatio(accent, background)
    Text(
        text = S.t("set.087") + ratioText(inkRatio) +
            S.t("set.088") + ratioText(mutedRatio) +
            S.t("set.089") + ratioText(accentRatio),
        style = MaterialTheme.typography.labelSmall,
        color = palette.muted
    )

    if (minOf(inkRatio, mutedRatio, accentRatio) < MIN_READABLE_CONTRAST) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = S.t("set.090"),
            style = MaterialTheme.typography.bodySmall,
            color = palette.accent
        )
    }

    val defaults = remember { IknaSettings() }
    val customized = settings.customBackground != defaults.customBackground ||
        settings.customInk != defaults.customInk ||
        settings.customMuted != defaults.customMuted ||
        settings.customAccent != defaults.customAccent
    if (customized) {
        Spacer(Modifier.height(8.dp))
        dev.ikna.ui.theme.IknaTextButton(
            label = S.t("set.154"),
            color = palette.muted,
            horizontalPadding = 0.dp,
            onClick = {
                onChange(
                    defaults.customBackground,
                    defaults.customInk,
                    defaults.customMuted,
                    defaults.customAccent
                )
            }
        )
    }
}

@Composable
private fun ColorRow(
    label: String,
    color: Color,
    palette: IknaPalette,
    onColor: (Int) -> Unit
) {
    // Seeded from the stored colour and written back only when the text is a
    // complete one, so half-typed hex never repaints the whole app.
    var text by remember(color) { mutableStateOf(hexOf(color)) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IknaSwatch(color = color)
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.muted,
            modifier = Modifier.weight(1f)
        )
        Box(Modifier.width(104.dp)) {
            IknaHexField(
                value = text,
                onValueChange = { typed ->
                    text = typed
                    parseHexColor(typed)?.let { onColor(it.toArgb()) }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.DARK -> S.t("set.101")
    ThemeMode.GREY -> S.t("set.102")
    ThemeMode.SYSTEM -> S.t("set.099")
    ThemeMode.CUSTOM -> S.t("set.103")
}

/**
 * What this build calls itself.
 *
 * The phone reads its version out of the package manager. There is no package
 * manager here, so the number lives next to the code that shows it and next to
 * the code that asks the release feed whether anything newer exists.
 */
internal fun DesktopUpdatePackage.updateLabel(): String = S.t(when (this) {
    DesktopUpdatePackage.WINDOWS_SETUP -> "upd.desktop_setup"
    DesktopUpdatePackage.WINDOWS_PORTABLE -> "upd.desktop_portable"
    DesktopUpdatePackage.LINUX_APPIMAGE -> "upd.desktop_appimage"
})

internal val APP_VERSION: String by lazy {
    object {}.javaClass.getResourceAsStream("/ikna-version.txt")
        ?.bufferedReader(Charsets.UTF_8)?.use { it.readText().trim() }
        ?.takeIf(String::isNotEmpty) ?: "?"
}

/**
 * The technical summary behind the diagnostics button.
 *
 * Deliberately dull: versions, sizes, counts. No deck titles, no card text, no
 * answer history -- the heading promises that and the promise has to hold, since
 * the whole point is that a person can paste this into a bug report without
 * reading it first.
 */


private suspend fun diagnosticsText(container: DesktopContainer): String {
    val decks = container.deckRepository.decks()
    val known = runCatching { container.componentRepository.knownWordCount() }.getOrNull()
    val reviews = runCatching { container.totalReviewCount() }.getOrDefault(-1)
    val optimizerState = if (container.optimizer.state.value.usingOptimized) "personalized" else "default"
    val runtime = Runtime.getRuntime()
    val megabyte = 1024L * 1024L
    return buildString {
        appendLine("ikna " + APP_VERSION + " desktop")
        appendLine(
            "os: " + System.getProperty("os.name") + " " +
                System.getProperty("os.version") + " " + System.getProperty("os.arch")
        )
        appendLine(
            "java: " + System.getProperty("java.version") + " " +
                System.getProperty("java.vm.name")
        )
        appendLine("database: v" + dev.ikna.data.db.IKNA_DATABASE_VERSION + " (" + container.activeDatabaseSizeKb + " kb)")
        appendLine("scheduler: FSRS-" + dev.ikna.data.repo.CURRENT_SCHEDULER_VERSION + " · optimizer=" + optimizerState)
        appendLine("home: " + container.home.absolutePath)
        appendLine("decks: " + decks.size + " (active: " + decks.count { it.isActive } + ")")
        appendLine("cards: " + decks.sumOf { it.total })
        appendLine("introduced: " + decks.sumOf { it.introduced })
        appendLine("known: " + (known ?: -1))
        if (reviews >= 0) appendLine("reviews: " + reviews)
        appendLine("safetySnapshots: " + container.safetySnapshotCount)
        appendLine(
            "heap: " + (runtime.totalMemory() / megabyte) + " of " +
                (runtime.maxMemory() / megabyte) + " mb"
        )
        append("font: " + (if (FontStore.exists()) "file" else "system"))
    }
}

private fun pickFileForRead(title: String): java.io.File? {
    val chooser = javax.swing.JFileChooser()
    chooser.dialogTitle = title
    chooser.fileSelectionMode = javax.swing.JFileChooser.FILES_ONLY
    chooser.isMultiSelectionEnabled = false
    val answer = chooser.showOpenDialog(null)
    if (answer != javax.swing.JFileChooser.APPROVE_OPTION) return null
    val picked: java.io.File = chooser.selectedFile ?: return null
    return if (picked.isFile) picked else null
}

private fun fileNameFor(title: String): String {
    val cleaned = title.trim().map { ch -> if (ch.isLetterOrDigit()) ch else '-' }.joinToString("")
    val trimmed = cleaned.trim('-').take(48)
    return (if (trimmed.isEmpty()) "deck" else trimmed) + ".txt"
}

private fun writeClipboardText(text: String) {
    runCatching {
        val selection = java.awt.datatransfer.StringSelection(text)
        java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(selection, selection)
    }.onFailure { error -> logLine("clipboard failed: " + error) }
}
