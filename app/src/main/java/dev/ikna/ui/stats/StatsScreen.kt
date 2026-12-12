package dev.ikna.ui.stats

import dev.ikna.ui.text.S
import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import dev.ikna.data.repo.StatsExportFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.ikna.AppContainer
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import dev.ikna.data.prefs.IknaSettings
import dev.ikna.data.repo.StudyStats
import dev.ikna.ui.theme.LocalIknaPalette
import dev.ikna.ui.theme.paletteSpec
import kotlinx.coroutines.CancellationException
import dev.ikna.ui.theme.IknaLatticePlaceholder
import dev.ikna.ui.theme.IknaBottomBar
import dev.ikna.ui.theme.IknaGlyph
import dev.ikna.ui.theme.IknaIconButton

/** Shared factual journal summary; loading failures never become empty history. */

private val EDGE = 20.dp

@Composable
fun StatsScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.flow.collectAsState(initial = IknaSettings())
    val activePalette = LocalIknaPalette.current
    var pending by remember { mutableStateOf<Pair<Int?, StatsExportFormat>?>(null) }
    var exporting by remember { mutableStateOf(false) }
    var exportFailed by remember { mutableStateOf(false) }
    var pendingPngExport by rememberSaveable { mutableStateOf(false) }
    var exportingPng by remember { mutableStateOf(false) }
    var pngStatus by remember { mutableStateOf<String?>(null) }
    var snapshot by remember { mutableStateOf<StudyStats?>(null) }
    // Serialize picks, removals and presets so a slow decode cannot overwrite a later choice.
    val imageChanges = remember { Mutex() }
    fun changeImage(action: suspend () -> Unit) {
        scope.launch { imageChanges.withLock { action() } }
    }
    val pickAvatar = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        changeImage {
            saveProfileImage(
                context.filesDir, ProfileImageKind.AVATAR,
                previousPath = { container.settings.current().profileAvatar },
                publish = container.settings::setProfileAvatar
            ) { output ->
                encodeProfileImage(ProfileImageKind.AVATAR, output) { context.contentResolver.openInputStream(uri) }
            }
        }
    }
    val pickBanner = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        changeImage {
            saveProfileImage(
                context.filesDir, ProfileImageKind.BANNER,
                previousPath = { container.settings.current().profileBanner },
                publish = container.settings::setProfileBanner
            ) { output ->
                encodeProfileImage(ProfileImageKind.BANNER, output) { context.contentResolver.openInputStream(uri) }
            }
        }
    }
    val savePng = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val shouldExport = pendingPngExport
        pendingPngExport = false
        if (uri != null && shouldExport) {
            exportingPng = true
            pngStatus = null
            scope.launch {
                try {
                    val currentSnapshot = snapshot ?: container.studyStatsRepository.load()
                    val currentSettings = container.settings.current()
                    val card = buildProfileStatsCardData(
                        profileName = currentSettings.profileName,
                        snapshot = currentSnapshot,
                        palette = activePalette,
                        paletteDisplayName = S.t(paletteSpec(currentSettings.paletteId).nameKey),
                        profileBio = currentSettings.profileBio,
                        profileAvatar = currentSettings.profileAvatar
                    )
                    val bytes = withContext(Dispatchers.Default) { renderProfileStatsCardPng(card) }
                    withContext(Dispatchers.IO) {
                        checkNotNull(context.contentResolver.openOutputStream(uri)).use { it.write(bytes) }
                    }
                    pngStatus = S.t("prof.png_saved")
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    pngStatus = S.t("share.003")
                } finally {
                    exportingPng = false
                }
            }
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val request = pending
        pending = null
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null && request != null) {
            exporting = true
            scope.launch {
                try {
                    val content = container.studyStatsRepository.export(request.first, request.second)
                    withContext(Dispatchers.IO) {
                        checkNotNull(context.contentResolver.openOutputStream(uri)).bufferedWriter(Charsets.UTF_8)
                            .use { it.write(content) }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    exportFailed = true
                } finally {
                    exporting = false
                }
            }
        }
    }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var selectedTab by remember { mutableStateOf(ProfileTab.OVERVIEW) }
    var showJournalDetails by remember { mutableStateOf(false) }
    // Keep both database observers alive across tab, export and profile edits.
    val changeToken by remember(container.studyStatsRepository) {
        container.studyStatsRepository.observeChanges()
    }.collectAsState(initial = null)
    val syncGeneration by container.sessionChanges.generation.collectAsState()
    LaunchedEffect(reload, changeToken, syncGeneration) {
        if (changeToken == null) return@LaunchedEffect
        failed = false
        try {
            snapshot = container.studyStatsRepository.load()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }

    val scrollState = rememberScrollState()
    Box(modifier = Modifier.fillMaxSize()) {
        dev.ikna.ui.theme.IknaBrandPatternBackdrop(intensity = 0.26f)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = EDGE)
        ) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = S.t("stats.001"),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(16.dp))
            IknaLocalProfileCard(
                profileName = settings.profileName,
                profileBio = settings.profileBio,
                profileAvatar = settings.profileAvatar,
                profileBanner = settings.profileBanner,
                snapshot = snapshot,
                paletteDisplayName = S.t(paletteSpec(settings.paletteId).nameKey),
                exportingPng = exportingPng,
                pngStatus = pngStatus,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                onSaveName = { name -> scope.launch { container.settings.setProfileName(name) } },
                onSaveProfile = { name, bio ->
                    scope.launch {
                        container.settings.setProfileName(name)
                        container.settings.setProfileBio(bio)
                    }
                },
                onPickAvatar = { pickAvatar.launch("image/*") },
                onRemoveAvatar = {
                    changeImage {
                        withContext(Dispatchers.IO) {
                            runCatching { java.io.File(context.filesDir, "avatars").deleteRecursively() }
                        }
                        container.settings.setProfileAvatar("")
                    }
                },
                onPickBanner = { pickBanner.launch("image/*") },
                onRemoveBanner = {
                    changeImage {
                        withContext(Dispatchers.IO) {
                            runCatching { java.io.File(context.filesDir, "banners").deleteRecursively() }
                        }
                        container.settings.setProfileBanner("")
                    }
                },
                onSelectBannerPreset = { presetId ->
                    changeImage {
                        container.settings.setProfileBanner("preset:$presetId")
                    }
                },
                onExportPng = {
                    pendingPngExport = true
                    savePng.launch("ikna-profile-stats.png")
                }
            )
            Spacer(Modifier.height(16.dp))
            when {
                failed -> IknaStatsLoadFailure { reload++ }
                snapshot == null -> IknaLatticePlaceholder()
                selectedTab == ProfileTab.ANALYTICS -> {
                    dev.ikna.ui.theme.IknaDashedRule(verticalPadding = dev.ikna.ui.theme.Space.xs)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dev.ikna.ui.theme.IknaTextButton(
                            label = S.t(if (showJournalDetails) "prof.details_hide" else "prof.details_show"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            horizontalPadding = 0.dp,
                            onClick = { showJournalDetails = !showJournalDetails }
                        )
                        if (showJournalDetails) {
                            IknaStatsExportAction(enabled = pending == null && !exporting) { days, format ->
                                exportFailed = false
                                pending = days to format
                                save.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                                    addCategory(Intent.CATEGORY_OPENABLE)
                                    type = format.mimeType
                                    putExtra(Intent.EXTRA_TITLE, "ikna-statistics.${format.extension}")
                                })
                            }
                        }
                    }
                    if (showJournalDetails) {
                        if (exportFailed) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = S.t("share.003"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        IknaStudyStatsContent(requireNotNull(snapshot))
                    }
                }
            }

            // Room for the bar to sit over nothing but background.
            Spacer(Modifier.height(96.dp))
        }

        dev.ikna.ui.theme.IknaScrollToTopButton(
            scrollState = scrollState,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = EDGE, bottom = dev.ikna.ui.theme.BarHeight + dev.ikna.ui.theme.Space.md)
        )
        IknaBottomBar(modifier = Modifier.align(Alignment.BottomCenter)) {
            IknaIconButton(glyph = IknaGlyph.BACK, onClick = onBack, label = S.t("a11y.001"))
        }
    }
}
