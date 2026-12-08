package dev.ikna.ui.stats

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import dev.ikna.data.prefs.IknaAppearanceVariant
import dev.ikna.data.repo.ProfileDeckProgress
import dev.ikna.data.repo.ProfileLanguageSummary
import dev.ikna.data.repo.ProfileLearnedPhrase
import dev.ikna.data.repo.StudyStats
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.IknaBracketDirection
import dev.ikna.ui.theme.IknaDashedRule
import dev.ikna.ui.theme.IknaEditorialBracket
import dev.ikna.ui.theme.IknaPalette
import dev.ikna.ui.theme.IknaTextButton
import dev.ikna.ui.theme.IknaTextField
import dev.ikna.ui.theme.IknaWideButton
import dev.ikna.ui.theme.LocalIknaAppearanceVariant
import dev.ikna.ui.theme.LocalIknaPalette
import dev.ikna.ui.theme.Space
import dev.ikna.ui.theme.iknaNumberStyle
import dev.ikna.ui.theme.iknaPointerHand
import dev.ikna.ui.theme.iknaTileShape
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ProfileTab { OVERVIEW, ANALYTICS }

data class ProfileStatsCardData(
    val profileName: String,
    val profileBio: String = "",
    val profileAvatar: String = "",
    val headerText: String,
    val subtitle: String,
    val periodLabel: String,
    val generatedDate: String,
    val targets: Int,
    val firstRecorded: Int,
    val answers: Int,
    val repeatAnswers: Int,
    val recalledRepeatAnswers: Int,
    val recoveredCount: Int,
    val matureCards: Int = 0,
    val youngCards: Int = 0,
    val learningCards: Int = 0,
    val avgStabilityDays: Double = 0.0,
    val studyMinutes30d: Int = 0,
    val medianSecPerCard30d: Int = 0,
    val activeDays30d: Int = 0,
    val dailyActivity84d: List<Int> = emptyList(),
    val topDecks: List<ProfileDeckProgress> = emptyList(),
    val labelTargets: String,
    val labelNew: String,
    val labelAnswers: String,
    val labelRecall: String,
    val labelRecallLowSample: String,
    val labelMature: String = "",
    val labelStudyTime: String = "",
    val labelActiveDays: String = "",
    val labelHeatmap: String = "",
    val labelMaturity: String = "",
    val labelDecks: String = "",
    val labelYoung: String = "",
    val labelLearning: String = "",
    val footerText: String,
    val recoveredText: String,
    val bgArgb: Int,
    val panelArgb: Int,
    val lineArgb: Int,
    val inkArgb: Int,
    val mutedArgb: Int,
    val accentArgb: Int,
    val unitDay: String = "d",
    val labelDeckMatureFmt: String = "{count} mature",
    val labelDeckStudiedFmt: String = "{count} studied",
    val labelDeckReady: String = ""
) {
    val recallPercentText: String
        get() = if (repeatAnswers >= 5) {
            "${(recalledRepeatAnswers * 100 / repeatAnswers)}%"
        } else {
            "—"
        }

    val studyTimeText: String
        get() = formatStudyMinutesLocalized(studyMinutes30d)
}

internal fun formatStudyMinutesLocalized(minutes: Int): String {
    val uMin = S.t("prof.unit_min")
    val uHour = S.t("prof.unit_hour")
    return when {
        minutes <= 0 -> "0 $uMin"
        minutes < 60 -> "$minutes $uMin"
        else -> {
            val h = minutes / 60
            val m = minutes % 60
            if (m == 0) "$h $uHour" else "$h $uHour $m $uMin"
        }
    }
}

/** Platform PNG renderer (1200x720) in the active Ikna palette. */
expect fun renderProfileStatsCardPng(data: ProfileStatsCardData): ByteArray

/** Loads a user-picked local image file into a Compose ImageBitmap, or null if absent. */
expect fun loadProfileAvatarBitmap(path: String): ImageBitmap?

internal val PROFILE_CARD_EMBLEM: Array<String> = arrayOf(
    "###.#A",
    "#.##.#",
    ".##.A#",
    "A..##.",
    "##..#.",
    "..#.#.",
    "..A..."
)

fun buildProfileStatsCardData(
    profileName: String,
    snapshot: StudyStats,
    palette: IknaPalette,
    paletteDisplayName: String,
    profileBio: String = "",
    profileAvatar: String = ""
): ProfileStatsCardData {
    val period = snapshot.month
    val ins = snapshot.insights
    val zone = runCatching { ZoneId.of(snapshot.zone) }.getOrDefault(ZoneId.systemDefault())
    val dateStr = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT)
        .format(Instant.ofEpochMilli(period.until).atZone(zone))
    return ProfileStatsCardData(
        profileName = profileName.trim().ifEmpty { S.t("prof.default_name") },
        profileBio = profileBio.trim(),
        profileAvatar = profileAvatar.trim(),
        headerText = S.t("prof.card_header"),
        subtitle = S.t("study.002"),
        periodLabel = S.t("study.002"),
        generatedDate = dateStr,
        targets = period.targets,
        firstRecorded = period.firstRecordedTargets,
        answers = period.answers,
        repeatAnswers = period.repeatAnswers,
        recalledRepeatAnswers = period.recalledRepeatAnswers,
        recoveredCount = period.recovered.size,
        matureCards = ins.matureCards,
        youngCards = ins.youngCards,
        learningCards = ins.learningCards,
        avgStabilityDays = ins.avgStabilityDays,
        studyMinutes30d = ins.studyMinutes30d,
        medianSecPerCard30d = ins.medianSecPerCard30d,
        activeDays30d = ins.activeDays30d,
        dailyActivity84d = ins.dailyActivity84d,
        topDecks = ins.topDecks,
        labelTargets = S.t("study.003"),
        labelNew = S.t("study.004"),
        labelAnswers = S.t("prof.metric_answers"),
        labelRecall = S.t("prof.pill_recall"),
        labelRecallLowSample = S.t("stats.recall_sample"),
        labelMature = S.t("prof.kpi_mature"),
        labelStudyTime = S.t("prof.kpi_time"),
        labelActiveDays = S.t("prof.kpi_active_days"),
        labelHeatmap = S.t("prof.heatmap_title"),
        labelMaturity = S.t("prof.maturity_title"),
        labelDecks = S.t("prof.decks_title"),
        labelYoung = S.t("prof.stage_young"),
        labelLearning = S.t("prof.stage_learning"),
        footerText = S.t("prof.card_footer").replace("{date}", dateStr),
        recoveredText = S.t("prof.card_recovered").replace("{count}", period.recovered.size.toString()),
        bgArgb = palette.background.toArgb(),
        panelArgb = palette.panel.toArgb(),
        lineArgb = palette.line.toArgb(),
        inkArgb = palette.ink.toArgb(),
        mutedArgb = palette.muted.toArgb(),
        accentArgb = palette.accent.toArgb(),
        unitDay = S.t("prof.unit_day"),
        labelDeckMatureFmt = S.t("prof.deck_mature_count"),
        labelDeckStudiedFmt = S.t("prof.deck_in_progress"),
        labelDeckReady = S.t("prof.deck_ready")
    )
}

/**
 * User avatar photo, or a generative emblem matching the active cover banner style (or '+' in edit mode).
 */
@Composable
fun IknaProfileAvatar(
    avatarPath: String,
    size: Dp = 74.dp,
    modifier: Modifier = Modifier,
    displayName: String = "",
    showAddHint: Boolean = false,
    bannerPresetId: String = DEFAULT_BANNER_PRESET
) {
    val colors = MaterialTheme.colorScheme
    val bitmap = produceState<ImageBitmap?>(initialValue = null, avatarPath) {
        value = if (avatarPath.isBlank()) null else withContext(Dispatchers.IO) {
            loadProfileAvatarBitmap(avatarPath)
        }
    }.value

    val avatarShape = dev.ikna.ui.theme.iknaCardShape()
    Box(
        modifier = modifier
            .size(size)
            .clip(avatarShape)
            .background(colors.surface, avatarShape)
            .border(1.dp, colors.outline.copy(alpha = 0.50f), avatarShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = S.t("prof.pick_avatar"),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!showAddHint) {
            ProfileAvatarPresetCanvas(
                presetId = bannerPresetId,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val arm = this.size.minDimension * 0.14f
                val stroke = 1.75.dp.toPx()
                drawLine(
                    color = colors.onSurfaceVariant,
                    start = Offset(cx - arm, cy),
                    end = Offset(cx + arm, cy),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = colors.onSurfaceVariant,
                    start = Offset(cx, cy - arm),
                    end = Offset(cx, cy + arm),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun ProfileAvatarPresetCanvas(
    presetId: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalIknaPalette.current
    val rounded = LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val bg = palette.background
        val ink = palette.ink
        val accent = palette.accent
        fun tint(fg: Color, alpha: Float): Color = fg.copy(alpha = alpha).compositeOver(bg)
        val deepSurface = tint(ink, 0.045f)
        val hairline = 1.dp.toPx()

        when (presetId) {
            "horizon" -> {
                val bands = floatArrayOf(0f, 0.28f, 0.54f, 0.74f, 1f)
                val tones = arrayOf(
                    tint(ink, 0.035f),
                    tint(ink, 0.07f),
                    tint(accent, 0.13f),
                    tint(ink, 0.045f)
                )
                for (i in tones.indices) {
                    drawRect(tones[i], Offset(0f, h * bands[i]), Size(w, h * (bands[i + 1] - bands[i]) + 0.5f))
                }
                drawLine(
                    color = accent.copy(alpha = 0.72f),
                    start = Offset(0f, h * bands[2]),
                    end = Offset(w, h * bands[2]),
                    strokeWidth = hairline * 1.4f
                )
            }
            "topo" -> {
                drawRect(tint(ink, 0.06f))
                val lineCount = 5
                val samples = 28
                for (i in 0 until lineCount) {
                    val t = i.toFloat() / (lineCount - 1)
                    val baseY = h * (0.22f + t * 0.58f)
                    val amp = h * (0.08f + (1f - t) * 0.04f)
                    val phase = i * 0.55f
                    val path = Path()
                    for (s in 0..samples) {
                        val u = s.toFloat() / samples
                        val x = u * w
                        val dy = sin(u * 2.2f * PI.toFloat() + phase) * amp
                        if (s == 0) path.moveTo(x, baseY + dy) else path.lineTo(x, baseY + dy)
                    }
                    val focal = i == 2
                    drawPath(
                        path = path,
                        color = if (focal) accent.copy(alpha = 0.72f) else ink.copy(alpha = 0.18f),
                        style = Stroke(width = if (focal) hairline * 1.45f else hairline, cap = StrokeCap.Round)
                    )
                }
            }
            "grid" -> {
                drawRect(deepSurface)
                val n = 4
                val step = w / n
                val arm = step * 0.18f
                for (r in 1 until n) {
                    for (c in 1 until n) {
                        val ix = c * step
                        val iy = r * step
                        val focal = c == 2 && r == 2
                        val col = if (focal) accent.copy(alpha = 0.78f) else ink.copy(alpha = 0.22f)
                        drawLine(col, Offset(ix - arm, iy), Offset(ix + arm, iy), hairline)
                        drawLine(col, Offset(ix, iy - arm), Offset(ix, iy + arm), hairline)
                    }
                }
                val gridCorner = if (rounded) CornerRadius(step * 0.22f) else CornerRadius.Zero
                drawRoundRect(accent.copy(alpha = 0.16f), Offset(step * 2f, step), Size(step, step), cornerRadius = gridCorner)
                drawRoundRect(accent.copy(alpha = 0.60f), Offset(step * 2f, step), Size(step, step), cornerRadius = gridCorner, style = Stroke(hairline))
            }
            "prism" -> {
                drawRect(bg)
                val cuts = floatArrayOf(0f, 0.22f, 0.44f, 0.62f, 0.72f, 1f)
                val alphas = floatArrayOf(0.03f, 0.07f, 0.045f, -1f, 0.08f)
                for (i in alphas.indices) {
                    val x0 = w * cuts[i]
                    val x1 = w * cuts[i + 1]
                    val col = if (alphas[i] < 0f) tint(accent, 0.30f) else tint(ink, alphas[i])
                    drawRect(col, Offset(x0, 0f), Size(x1 - x0 + 0.5f, h))
                    if (i > 0) {
                        val edge = alphas[i] < 0f || alphas[i - 1] < 0f
                        drawLine(
                            color = if (edge) accent.copy(alpha = 0.62f) else ink.copy(alpha = 0.10f),
                            start = Offset(x0, 0f),
                            end = Offset(x0, h),
                            strokeWidth = hairline
                        )
                    }
                }
            }
            else -> {
                // Default "aurora": miniature 5x5 Swiss halftone matrix matching the cover banner.
                drawRect(deepSurface)
                val n = 5
                val pad = w * 0.14f
                val step = (w - pad * 2f) / n
                val maxCell = step * 0.66f
                val radius = if (rounded) CornerRadius(maxCell * 0.28f) else CornerRadius.Zero
                for (r in 0 until n) {
                    for (c in 0 until n) {
                        val nx = (c + 0.5f) / n
                        val ny = (r + 0.5f) / n
                        val wave = 0.5f + 0.5f * sin((nx * 2.1f - ny * 1.4f) * PI.toFloat())
                        val density = (0.35f + 0.65f * wave) * (0.45f + 0.55f * (nx + (1f - ny)) / 2f)
                        val cell = maxCell * density.coerceIn(0.32f, 1f)
                        val cx = pad + (c + 0.5f) * step - cell / 2f
                        val cy = pad + (r + 0.5f) * step - cell / 2f
                        val isAccent = (c == 3 && r == 1) || (c == 2 && r == 2) || (c == 4 && r == 0)
                        val color = if (isAccent) {
                            accent.copy(alpha = if (c == 3 && r == 1) 0.85f else 0.58f)
                        } else {
                            ink.copy(alpha = (0.09f + density * 0.18f).coerceAtMost(0.28f))
                        }
                        drawRoundRect(color, Offset(cx, cy), Size(cell, cell), radius)
                    }
                }
            }
        }
    }
}

/**
 * Full-fledged local learner Profile with a cover banner hero, overlapping circular avatar,
 * identity meta-line, and clean Overview / Analytics tabs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IknaLocalProfileCard(
    profileName: String,
    snapshot: StudyStats?,
    paletteDisplayName: String,
    exportingPng: Boolean,
    pngStatus: String?,
    onSaveName: (String) -> Unit,
    onExportPng: (ProfileStatsCardData) -> Unit,
    modifier: Modifier = Modifier,
    profileBio: String = "",
    profileAvatar: String = "",
    profileBanner: String = "",
    onSaveProfile: ((name: String, bio: String) -> Unit)? = null,
    onPickAvatar: (() -> Unit)? = null,
    onRemoveAvatar: (() -> Unit)? = null,
    onPickBanner: (() -> Unit)? = null,
    onRemoveBanner: (() -> Unit)? = null,
    onSelectBannerPreset: ((String) -> Unit)? = null,
    selectedTab: ProfileTab? = null,
    onSelectTab: ((ProfileTab) -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val palette = LocalIknaPalette.current
    val hairline = colors.outline.copy(alpha = 0.42f)
    var editing by remember { mutableStateOf(false) }
    var draftName by remember(profileName) { mutableStateOf(profileName) }
    var draftBio by remember(profileBio) { mutableStateOf(profileBio) }
    var internalTab by remember { mutableStateOf(ProfileTab.OVERVIEW) }
    val activeTab = selectedTab ?: internalTab
    val setTab: (ProfileTab) -> Unit = { tab ->
        if (onSelectTab != null) onSelectTab(tab) else internalTab = tab
    }

    val saveProfile = {
        if (onSaveProfile != null) {
            onSaveProfile(draftName.trim(), draftBio.trim())
        } else {
            onSaveName(draftName.trim())
        }
        editing = false
    }

    val displayName = profileName.trim().ifEmpty { S.t("prof.default_name") }
    val zone = remember(snapshot?.zone) {
        runCatching { ZoneId.of(snapshot?.zone ?: "") }.getOrDefault(ZoneId.systemDefault())
    }
    val dateFmt = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT) }
    val monthYearFmt = remember { DateTimeFormatter.ofPattern("yyyy-MM", Locale.ROOT) }

    val sinceFmt = S.t("prof.since")
    val memberSinceLabel = remember(snapshot, zone, sinceFmt) {
        snapshot?.insights?.memberSinceMs?.let { ts ->
            val label = monthYearFmt.format(Instant.ofEpochMilli(ts).atZone(zone))
            sinceFmt.replace("{date}", label)
        }.orEmpty()
    }
    val avatarPresetId = remember(profileBanner) {
        resolveBannerPresetId(profileBanner) ?: DEFAULT_BANNER_PRESET
    }

    val badges = remember(snapshot, zone, S.lang, S.pseudo) {
        buildFactualProfileBadges(snapshot?.insights, zone, dateFmt)
    }
    val earnedBadges = remember(badges) { badges.filter { it.earned } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Space.lg)
    ) {
        // 1. Hero Profile Header — quiet editorial framing, adaptive for desktop and mobile
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val compactHeader = maxWidth < 440.dp
            val bannerHeight = if (compactHeader) 108.dp else 132.dp
            val avatarOuter = if (compactHeader) 74.dp else 82.dp
            val avatarInner = avatarOuter - 6.dp
            val avatarTopOffset = bannerHeight - avatarOuter / 2

            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    ProfileCoverBanner(
                        bannerPath = profileBanner,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(bannerHeight)
                            .then(
                                if (editing && onPickBanner != null) Modifier.iknaPointerHand().clickable(onClick = onPickBanner) else Modifier
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = avatarTopOffset, start = 14.dp, end = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val avatarFrameShape = dev.ikna.ui.theme.iknaCardShape()
                        Box(
                            modifier = Modifier
                                .size(avatarOuter)
                                .background(colors.background, avatarFrameShape)
                                .padding(3.dp)
                        ) {
                            IknaProfileAvatar(
                                avatarPath = profileAvatar,
                                size = avatarInner,
                                displayName = displayName,
                                showAddHint = editing,
                                bannerPresetId = avatarPresetId,
                                modifier = if (onPickAvatar != null) {
                                    Modifier.iknaPointerHand().clickable(onClick = onPickAvatar)
                                } else {
                                    Modifier
                                }
                            )
                        }

                        if (!compactHeader) {
                            Box(modifier = Modifier.padding(bottom = 2.dp)) {
                                ProfileHeaderActions(
                                    editing = editing,
                                    snapshot = snapshot,
                                    exportingPng = exportingPng,
                                    onToggleEdit = {
                                        editing = !editing
                                        if (editing) {
                                            draftName = profileName
                                            draftBio = profileBio
                                        }
                                    },
                                    onExportPng = { snap ->
                                        onExportPng(
                                            buildProfileStatsCardData(
                                                profileName = profileName,
                                                snapshot = snap,
                                                palette = palette,
                                                paletteDisplayName = paletteDisplayName,
                                                profileBio = profileBio,
                                                profileAvatar = profileAvatar
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, start = 2.dp, end = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (compactHeader) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (earnedBadges.isNotEmpty()) {
                            ProfileEarnedBadgesRow(
                                badges = earnedBadges,
                                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (earnedBadges.isNotEmpty()) {
                                ProfileEarnedBadgesRow(badges = earnedBadges)
                            }
                        }
                    }

                    val customBio = profileBio.trim()
                    if (customBio.isNotEmpty()) {
                        Text(
                            text = customBio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (compactHeader) {
                        Spacer(Modifier.height(8.dp))
                        ProfileHeaderActions(
                            editing = editing,
                            snapshot = snapshot,
                            exportingPng = exportingPng,
                            onToggleEdit = {
                                editing = !editing
                                if (editing) {
                                    draftName = profileName
                                    draftBio = profileBio
                                }
                            },
                            onExportPng = { snap ->
                                onExportPng(
                                    buildProfileStatsCardData(
                                        profileName = profileName,
                                        snapshot = snap,
                                        palette = palette,
                                        paletteDisplayName = paletteDisplayName,
                                        profileBio = profileBio,
                                        profileAvatar = profileAvatar
                                    )
                                )
                            }
                        )
                    }
                }

                if (!pngStatus.isNullOrBlank()) {
                    Spacer(Modifier.height(Space.sm))
                    Text(
                        text = pngStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.primary
                    )
                }
            }
        }

        // 2. Inline Profile Editor (Avatar + Cover Banner Presets / Upload + Name + Bio)
        if (editing) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface.copy(alpha = 0.72f), iknaTileShape())
                    .border(1.dp, hairline, iknaTileShape())
                    .padding(Space.md),
                verticalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Space.md),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onPickAvatar != null) {
                        IknaTextButton(
                            label = S.t("prof.pick_avatar"),
                            color = colors.primary,
                            horizontalPadding = 0.dp,
                            onClick = onPickAvatar
                        )
                    }
                    if (profileAvatar.isNotBlank() && onRemoveAvatar != null) {
                        IknaTextButton(
                            label = S.t("prof.remove_avatar"),
                            color = colors.onSurfaceVariant,
                            horizontalPadding = 0.dp,
                            onClick = onRemoveAvatar
                        )
                    }
                    if (onPickBanner != null) {
                        IknaTextButton(
                            label = S.t("prof.pick_banner"),
                            color = colors.primary,
                            horizontalPadding = 0.dp,
                            onClick = onPickBanner
                        )
                    }
                    if (profileBanner.isNotBlank() && onRemoveBanner != null) {
                        IknaTextButton(
                            label = S.t("prof.remove_banner"),
                            color = colors.onSurfaceVariant,
                            horizontalPadding = 0.dp,
                            onClick = onRemoveBanner
                        )
                    }
                }
                if (onSelectBannerPreset != null) {
                    Text(
                        text = S.t("prof.banner_presets"),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                    val activePreset = resolveBannerPresetId(profileBanner)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PROFILE_BANNER_PRESETS.forEach { preset ->
                            val isSelected = activePreset == preset.id
                            val swatchShape = iknaTileShape()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(swatchShape)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) colors.primary else colors.outline.copy(alpha = 0.35f),
                                        shape = swatchShape
                                    )
                                    .iknaPointerHand()
                                    .clickable { onSelectBannerPreset(preset.id) }
                            ) {
                                ProfileBannerPresetCanvas(
                                    presetId = preset.id,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
                IknaTextField(
                    value = draftName,
                    onValueChange = { draftName = it.take(48) },
                    placeholder = S.t("prof.name_placeholder"),
                    onSearch = saveProfile,
                    modifier = Modifier.fillMaxWidth(),
                    maxLength = 48
                )
                IknaTextField(
                    value = draftBio,
                    onValueChange = { draftBio = it.take(80) },
                    placeholder = S.t("prof.bio_placeholder"),
                    onSearch = saveProfile,
                    modifier = Modifier.fillMaxWidth(),
                    maxLength = 80
                )
                IknaWideButton(
                    label = S.t("prof.save_name"),
                    height = 44.dp,
                    filled = true,
                    onClick = saveProfile
                )
            }
        }

        if (snapshot != null) {
            val month = snapshot.month
            val ins = snapshot.insights
            val uDay = S.t("prof.unit_day")

            // 3. Clean Editorial 2-Tab Switcher: Profile (Overview) | Analytics  + compact since date on the right
            ProfileTabBar(
                selected = activeTab,
                onSelect = setTab,
                hairline = hairline,
                trailingMeta = memberSinceLabel
            )

            if (activeTab == ProfileTab.OVERVIEW) {
                // OVERVIEW TAB: Open editorial layout — earned badges live compactly in the header.
                val hasLanguages = ins.languages.isNotEmpty()
                val hasRhythm = ins.rhythmBuckets.size == 4 && ins.rhythmBuckets.any { it > 0 }
                val milestones = buildList<Pair<String, String>> {
                    ins.memberSinceMs?.let { add(S.t("prof.milestone_first") to dateFmt.format(Instant.ofEpochMilli(it).atZone(zone))) }
                    ins.firstMatureAtMs?.let { add(S.t("prof.milestone_mature") to dateFmt.format(Instant.ofEpochMilli(it).atZone(zone))) }
                    ins.hundredthAnswerAtMs?.let { add(S.t("prof.milestone_hundred") to dateFmt.format(Instant.ofEpochMilli(it).atZone(zone))) }
                    ins.fiveHundredthAnswerAtMs?.let { add(S.t("prof.milestone_five_hundred") to dateFmt.format(Instant.ofEpochMilli(it).atZone(zone))) }
                }
                val hasBottom = hasRhythm || milestones.isNotEmpty()

                if (hasLanguages) {
                    LanguagesSection(languages = ins.languages)
                }

                if (hasLanguages && hasBottom) {
                    IknaDashedRule(verticalPadding = Space.xs)
                }

                if (hasBottom) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val sideBySide = maxWidth >= 540.dp && hasRhythm && milestones.isNotEmpty()
                        if (sideBySide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.xl),
                                verticalAlignment = Alignment.Top
                            ) {
                                StudyRhythmSection(
                                    buckets = ins.rhythmBuckets,
                                    modifier = Modifier.weight(1f)
                                )
                                MilestonesSection(
                                    milestones = milestones,
                                    hairline = hairline,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(Space.lg)) {
                                if (hasRhythm) {
                                    StudyRhythmSection(buckets = ins.rhythmBuckets)
                                }
                                if (milestones.isNotEmpty()) {
                                    MilestonesSection(milestones = milestones, hairline = hairline)
                                }
                            }
                        }
                    }
                }
            } else {
                // ANALYTICS TAB: KPI Strip + Side-by-side 12-Week Heatmap, Maturity & 7-Day Forecast
                val recallText = if (month.repeatAnswers >= 5) {
                    "${(month.recalledRepeatAnswers * 100 / month.repeatAnswers)}%"
                } else {
                    "—"
                }
                val stabNote = if (ins.avgStabilityDays >= 1.0) "~${ins.avgStabilityDays.roundToInt()} $uDay" else ""
                val recallNote = if (month.repeatAnswers >= 5) "${month.recalledRepeatAnswers}/${month.repeatAnswers}" else ""
                val answersNote = if (month.answers > 0) {
                    S.t("prof.total_answers_short").replace("{count}", month.answers.toString())
                } else {
                    ""
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val wide = maxWidth >= 520.dp
                    if (wide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Space.lg)
                        ) {
                            ProfileMetricColumn(
                                value = ins.matureCards.toString(),
                                label = S.t("prof.kpi_mature"),
                                detail = stabNote,
                                emphasized = ins.matureCards > 0,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileMetricColumn(
                                value = recallText,
                                label = S.t("prof.pill_recall"),
                                detail = recallNote,
                                emphasized = month.repeatAnswers >= 5,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileMetricColumn(
                                value = formatStudyMinutesLocalized(ins.studyMinutes30d),
                                label = S.t("prof.kpi_time"),
                                detail = answersNote,
                                emphasized = false,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileMetricColumn(
                                value = "${ins.activeDays30d}/30",
                                label = S.t("prof.kpi_active_days"),
                                detail = "",
                                emphasized = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.md)
                            ) {
                                ProfileMetricColumn(
                                    value = ins.matureCards.toString(),
                                    label = S.t("prof.kpi_mature"),
                                    detail = stabNote,
                                    emphasized = ins.matureCards > 0,
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileMetricColumn(
                                    value = recallText,
                                    label = S.t("prof.pill_recall"),
                                    detail = recallNote,
                                    emphasized = month.repeatAnswers >= 5,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Box(Modifier.fillMaxWidth().height(1.dp).background(hairline.copy(alpha = 0.55f)))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.md)
                            ) {
                                ProfileMetricColumn(
                                    value = formatStudyMinutesLocalized(ins.studyMinutes30d),
                                    label = S.t("prof.kpi_time"),
                                    detail = answersNote,
                                    emphasized = false,
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileMetricColumn(
                                    value = "${ins.activeDays30d}/30",
                                    label = S.t("prof.kpi_active_days"),
                                    detail = "",
                                    emphasized = false,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                val hasHeatmap = ins.dailyActivity84d.size == 84
                val studiedTotal = ins.matureCards + ins.youngCards + ins.learningCards
                val hasForecast = ins.forecastNext7d.size == 7 && ins.forecastNext7d.any { it > 0 }
                val hasRightCol = studiedTotal > 0 || hasForecast
                if (hasHeatmap || hasRightCol) {
                    IknaEditorialBracket(
                        direction = IknaBracketDirection.DOWN,
                        verticalPadding = 0.dp
                    )
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val sideBySide = maxWidth >= 560.dp && hasHeatmap && hasRightCol
                        if (sideBySide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.xl),
                                verticalAlignment = Alignment.Top
                            ) {
                                ActivityHeatmapSection(
                                    dailyActivity84d = ins.dailyActivity84d,
                                    activeDays84d = ins.activeDays84d,
                                    uDay = uDay,
                                    modifier = Modifier.weight(1.05f)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(Space.lg)
                                ) {
                                    if (studiedTotal > 0) {
                                        MemoryMaturitySection(
                                            mature = ins.matureCards,
                                            young = ins.youngCards,
                                            learning = ins.learningCards
                                        )
                                    }
                                    if (hasForecast) {
                                        ForecastBarsSection(forecast = ins.forecastNext7d)
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(Space.lg)) {
                                if (hasHeatmap) {
                                    ActivityHeatmapSection(
                                        dailyActivity84d = ins.dailyActivity84d,
                                        activeDays84d = ins.activeDays84d,
                                        uDay = uDay
                                    )
                                }
                                if (studiedTotal > 0) {
                                    MemoryMaturitySection(
                                        mature = ins.matureCards,
                                        young = ins.youngCards,
                                        learning = ins.learningCards
                                    )
                                }
                                if (hasForecast) {
                                    ForecastBarsSection(forecast = ins.forecastNext7d)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal data class ProfileBannerPreset(val id: String)

internal val PROFILE_BANNER_PRESETS: List<ProfileBannerPreset> = listOf(
    ProfileBannerPreset("horizon"),
    ProfileBannerPreset("aurora"),
    ProfileBannerPreset("topo"),
    ProfileBannerPreset("grid"),
    ProfileBannerPreset("prism")
)

private const val DEFAULT_BANNER_PRESET = "aurora"

internal fun resolveBannerPresetId(bannerPath: String): String? = when {
    bannerPath.isBlank() -> DEFAULT_BANNER_PRESET
    bannerPath.startsWith("preset:") -> {
        val raw = bannerPath.removePrefix("preset:")
        if (PROFILE_BANNER_PRESETS.any { it.id == raw }) raw else DEFAULT_BANNER_PRESET
    }
    else -> null
}

@Composable
private fun ProfileCoverBanner(
    bannerPath: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shape = iknaTileShape()
    val presetId = remember(bannerPath) { resolveBannerPresetId(bannerPath) }
    val bitmap = produceState<ImageBitmap?>(initialValue = null, bannerPath, presetId) {
        value = if (presetId != null || bannerPath.isBlank()) null else withContext(Dispatchers.IO) {
            loadProfileAvatarBitmap(bannerPath)
        }
    }.value

    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.surface, shape)
            .border(1.dp, colors.outline.copy(alpha = 0.28f), shape)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                colors.background.copy(alpha = 0.36f)
                            )
                        )
                    )
            )
        } else {
            ProfileBannerPresetCanvas(
                presetId = presetId ?: DEFAULT_BANNER_PRESET,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun ProfileBannerPresetCanvas(
    presetId: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalIknaPalette.current
    val rounded = LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val bg = palette.background
        val ink = palette.ink
        val accent = palette.accent
        fun tint(fg: Color, alpha: Float): Color = fg.copy(alpha = alpha).compositeOver(bg)
        val surface = tint(ink, 0.06f)
        val deepSurface = tint(ink, 0.03f)
        val hairline = (h * 0.008f).coerceIn(0.75.dp.toPx(), 1.25.dp.toPx())

        when (presetId) {
            "horizon" -> {
                // Editorial linen strata: quiet stepped horizontal bands + clean horizon accent rule.
                val bands = floatArrayOf(0f, 0.24f, 0.46f, 0.64f, 0.82f, 1f)
                val tones = arrayOf(
                    tint(ink, 0.03f),
                    tint(ink, 0.055f),
                    tint(ink, 0.085f),
                    tint(accent, 0.075f),
                    tint(ink, 0.035f)
                )
                for (i in tones.indices) {
                    val y0 = h * bands[i]
                    val y1 = h * bands[i + 1]
                    drawRect(tones[i], Offset(0f, y0), Size(w, y1 - y0 + 0.5f))
                }
                for (i in 1 until bands.size - 1) {
                    val y = h * bands[i]
                    val isHorizon = i == 3
                    drawLine(
                        color = if (isHorizon) accent.copy(alpha = 0.58f) else ink.copy(alpha = 0.09f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = if (isHorizon) hairline * 1.3f else hairline
                    )
                }
            }
            "topo" -> {
                // Swiss cartographic ridgelines: crisp parallel harmonic contour engravings across the banner.
                drawRect(surface)
                val lineCount = 7
                val samples = 64
                for (i in 0 until lineCount) {
                    val t = i.toFloat() / (lineCount - 1)
                    val baseY = h * (0.20f + t * 0.66f)
                    val amp1 = h * (0.065f + (1f - t) * 0.045f)
                    val amp2 = h * 0.032f
                    val phase = i * 0.42f
                    val path = Path()
                    for (s in 0..samples) {
                        val u = s.toFloat() / samples
                        val x = u * w
                        val envelope = 0.35f + 0.65f * sin(u * PI.toFloat())
                        val dy = (sin(u * 2.6f * PI.toFloat() + phase) * amp1 +
                            cos(u * 5.2f * PI.toFloat() - phase * 0.7f) * amp2) * envelope
                        val y = baseY + dy
                        if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    val isFocal = i == 3
                    drawPath(
                        path = path,
                        color = if (isFocal) accent.copy(alpha = 0.56f) else ink.copy(alpha = 0.08f + (1f - kotlin.math.abs(t - 0.5f) * 2f) * 0.10f),
                        style = Stroke(
                            width = if (isFocal) hairline * 1.45f else hairline,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
            "grid" -> {
                // Precision drafting index card: micro crosshair intersections + architectural framing + focal cluster.
                drawRect(deepSurface)
                val cols = 12
                val rows = 4
                val stepX = w / cols
                val stepY = h / rows
                val crossArm = minOf(stepX, stepY) * 0.11f
                // Fine horizontal baseline rules (index-card rhythm)
                for (r in 1 until rows) {
                    val y = r * stepY
                    drawLine(ink.copy(alpha = 0.07f), Offset(0f, y), Offset(w, y), strokeWidth = hairline * 0.8f)
                }
                // Precision '+' registration crosshairs at intersections
                for (r in 1 until rows) {
                    for (c in 1 until cols) {
                        val ix = c * stepX
                        val iy = r * stepY
                        val emphasis = c >= cols - 4 && r <= 2
                        val markColor = if (emphasis) accent.copy(alpha = 0.42f) else ink.copy(alpha = 0.18f)
                        drawLine(markColor, Offset(ix - crossArm, iy), Offset(ix + crossArm, iy), hairline)
                        drawLine(markColor, Offset(ix, iy - crossArm), Offset(ix, iy + crossArm), hairline)
                    }
                }
                // Highlighted coordinate cell on upper-right
                val cellX = (cols - 3) * stepX
                val cellY = 1f * stepY
                val cellCorner = if (rounded) CornerRadius(minOf(stepX, stepY) * 0.22f) else CornerRadius.Zero
                drawRoundRect(
                    color = accent.copy(alpha = 0.10f),
                    topLeft = Offset(cellX, cellY),
                    size = Size(stepX, stepY),
                    cornerRadius = cellCorner
                )
                drawRoundRect(
                    color = accent.copy(alpha = 0.45f),
                    topLeft = Offset(cellX, cellY),
                    size = Size(stepX, stepY),
                    cornerRadius = cellCorner,
                    style = Stroke(width = hairline)
                )
            }
            "prism" -> {
                // Bauhaus architectural louvers: golden-proportion vertical pillars + clean accent light slit.
                drawRect(bg)
                val cuts = floatArrayOf(0f, 0.14f, 0.25f, 0.41f, 0.53f, 0.68f, 0.705f, 0.83f, 1f)
                val alphas = floatArrayOf(0.02f, 0.05f, 0.03f, 0.07f, 0.04f, -1f, 0.08f, 0.035f)
                for (i in alphas.indices) {
                    val x0 = w * cuts[i]
                    val x1 = w * cuts[i + 1]
                    val fillColor = if (alphas[i] < 0f) {
                        tint(accent, 0.24f)
                    } else {
                        tint(ink, alphas[i])
                    }
                    drawRect(fillColor, Offset(x0, 0f), Size(x1 - x0 + 0.5f, h))
                    if (i > 0) {
                        val isSlitEdge = alphas[i] < 0f || alphas[i - 1] < 0f
                        drawLine(
                            color = if (isSlitEdge) accent.copy(alpha = 0.52f) else ink.copy(alpha = 0.08f),
                            start = Offset(x0, 0f),
                            end = Offset(x0, h),
                            strokeWidth = hairline
                        )
                    }
                }
            }
            else -> {
                // "aurora" default: Swiss halftone pixel-wave modulated by a calm diagonal density field.
                drawRect(deepSurface)
                val cols = 28
                val rows = 9
                val stepX = w / cols
                val stepY = h / rows
                val maxCell = minOf(stepX, stepY) * 0.62f
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val nx = (c + 0.5f) / cols
                        val ny = (r + 0.5f) / rows
                        // Keep bottom-left calm behind the overlapping profile avatar.
                        val avatarClear = ((nx - 0.14f) * (nx - 0.14f) * 2.2f + (ny - 0.88f) * (ny - 0.88f) * 2.6f)
                        val wave = 0.5f + 0.5f * sin((nx * 2.4f - ny * 1.3f) * PI.toFloat())
                        val ridge = 0.5f + 0.5f * cos((nx * 1.7f + ny * 2.1f) * PI.toFloat())
                        val density = (wave * 0.65f + ridge * 0.35f) * (nx * 0.75f + 0.25f)
                        if (avatarClear < 0.09f || density < 0.24f) continue
                        val cell = maxCell * ((density - 0.20f) / 0.80f).coerceIn(0.22f, 1f)
                        val cx = (c + 0.5f) * stepX - cell / 2f
                        val cy = (r + 0.5f) * stepY - cell / 2f
                        val isAccentBand = density > 0.78f && ((c + r) % 2 == 0)
                        val color = if (isAccentBand) {
                            accent.copy(alpha = (0.34f + (density - 0.78f) * 1.4f).coerceAtMost(0.68f))
                        } else {
                            ink.copy(alpha = (0.05f + density * 0.14f).coerceAtMost(0.20f))
                        }
                        val dotCorner = if (rounded) CornerRadius(cell * 0.30f) else CornerRadius.Zero
                        drawRoundRect(color, Offset(cx, cy), Size(cell, cell), cornerRadius = dotCorner)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileHeaderActions(
    editing: Boolean,
    snapshot: StudyStats?,
    exportingPng: Boolean,
    onToggleEdit: () -> Unit,
    onExportPng: (StudyStats) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val actionShape = iknaTileShape()
    val editInteraction = remember { MutableInteractionSource() }
    val editHovered by editInteraction.collectIsHoveredAsState()
    val editBg by animateColorAsState(
        targetValue = when {
            editing && editHovered -> colors.primary.copy(alpha = 0.22f).compositeOver(colors.surface)
            editing -> colors.primary.copy(alpha = 0.14f).compositeOver(colors.surface)
            editHovered -> lerp(colors.surface, colors.onBackground, 0.08f)
            else -> colors.surface.copy(alpha = 0.88f)
        },
        animationSpec = tween(durationMillis = 90),
        label = "profile-edit-bg"
    )
    val editBorder by animateColorAsState(
        targetValue = when {
            editing -> colors.primary.copy(alpha = 0.65f)
            editHovered -> colors.outline.copy(alpha = 0.72f)
            else -> colors.outline.copy(alpha = 0.45f)
        },
        animationSpec = tween(durationMillis = 90),
        label = "profile-edit-border"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(actionShape)
                .background(editBg, actionShape)
                .border(1.dp, editBorder, actionShape)
                .hoverable(editInteraction)
                .iknaPointerHand()
                .clickable(
                    interactionSource = editInteraction,
                    indication = null,
                    onClick = onToggleEdit
                )
                .padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = S.t(if (editing) "prof.cancel" else "prof.edit_name"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = if (editing) colors.primary else colors.onBackground,
                maxLines = 1,
                softWrap = false
            )
        }
        if (snapshot != null) {
            IknaTextButton(
                label = if (exportingPng) S.t("bk.005") else S.t("prof.download_png"),
                color = colors.onSurfaceVariant,
                horizontalPadding = 6.dp,
                onClick = { if (!exportingPng) onExportPng(snapshot) }
            )
        }
    }
}

internal enum class ProfileBadgeKind {
    FIRST_SESSION,
    HUNDRED_ANSWERS,
    FIRST_MATURE,
    MULTILINGUAL,
    FIVE_HUNDRED_ANSWERS
}

internal data class FactualProfileBadge(
    val kind: ProfileBadgeKind,
    val title: String,
    val detail: String,
    val earned: Boolean
)

internal fun buildFactualProfileBadges(
    ins: dev.ikna.data.repo.ProfileInsights?,
    zone: ZoneId,
    dateFmt: DateTimeFormatter
): List<FactualProfileBadge> {
    if (ins == null) return emptyList()
    fun dateOrEmpty(ms: Long?) = ms?.let { dateFmt.format(Instant.ofEpochMilli(it).atZone(zone)) }.orEmpty()
    val pending = S.t("prof.badge_unearned")
    return listOf(
        FactualProfileBadge(
            kind = ProfileBadgeKind.FIRST_SESSION,
            title = S.t("prof.milestone_first"),
            detail = dateOrEmpty(ins.memberSinceMs).ifBlank { pending },
            earned = ins.memberSinceMs != null
        ),
        FactualProfileBadge(
            kind = ProfileBadgeKind.HUNDRED_ANSWERS,
            title = S.t("prof.milestone_hundred"),
            detail = if (ins.totalAnswersAllTime >= 100) {
                dateOrEmpty(ins.hundredthAnswerAtMs).ifBlank { "${ins.totalAnswersAllTime}" }
            } else {
                "${ins.totalAnswersAllTime}/100"
            },
            earned = ins.totalAnswersAllTime >= 100
        ),
        FactualProfileBadge(
            kind = ProfileBadgeKind.FIRST_MATURE,
            title = S.t("prof.milestone_mature"),
            detail = if (ins.matureCards > 0 || ins.firstMatureAtMs != null) {
                dateOrEmpty(ins.firstMatureAtMs).ifBlank { "${ins.matureCards}" }
            } else {
                pending
            },
            earned = ins.matureCards > 0 || ins.firstMatureAtMs != null
        ),
        FactualProfileBadge(
            kind = ProfileBadgeKind.MULTILINGUAL,
            title = S.t("prof.badge_multilingual"),
            detail = if (ins.languages.size >= 2) {
                ins.languages.joinToString(" · ") { it.lang.uppercase(Locale.ROOT) }
            } else {
                "${ins.languages.size}/2"
            },
            earned = ins.languages.size >= 2
        ),
        FactualProfileBadge(
            kind = ProfileBadgeKind.FIVE_HUNDRED_ANSWERS,
            title = S.t("prof.milestone_five_hundred"),
            detail = if (ins.totalAnswersAllTime >= 500) {
                dateOrEmpty(ins.fiveHundredthAnswerAtMs).ifBlank { "${ins.totalAnswersAllTime}" }
            } else {
                "${ins.totalAnswersAllTime}/500"
            },
            earned = ins.totalAnswersAllTime >= 500
        )
    )
}

@Composable
private fun ProfileBadgeEmblem(
    kind: ProfileBadgeKind,
    earned: Boolean,
    size: Dp = 15.dp
) {
    val colors = MaterialTheme.colorScheme
    val rounded = LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED
    val tint = if (earned) colors.primary.copy(alpha = 0.92f) else colors.onSurfaceVariant.copy(alpha = 0.38f)
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val strokeWidth = (w * 0.095f).coerceAtLeast(1.15.dp.toPx())
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            ProfileBadgeKind.FIRST_SESSION -> {
                // Signature 4-point Ikna spark: crisp solid silhouette
                val spark = Path().apply {
                    moveTo(cx, h * 0.06f)
                    quadraticTo(w * 0.56f, h * 0.44f, w * 0.94f, cy)
                    quadraticTo(w * 0.56f, h * 0.56f, cx, h * 0.94f)
                    quadraticTo(w * 0.44f, h * 0.56f, w * 0.06f, cy)
                    quadraticTo(w * 0.44f, h * 0.44f, cx, h * 0.06f)
                    close()
                }
                drawPath(spark, color = tint)
            }
            ProfileBadgeKind.HUNDRED_ANSWERS -> {
                // Momentum: three clean ascending solid bars
                val barW = w * 0.21f
                val gap = w * 0.11f
                val startX = (w - (barW * 3f + gap * 2f)) / 2f
                val corner = if (rounded) CornerRadius(barW * 0.35f) else CornerRadius.Zero
                val heights = listOf(0.36f, 0.62f, 0.86f)
                heights.forEachIndexed { idx, frac ->
                    val bh = h * frac
                    val alpha = if (idx == 2) 1f else if (idx == 1) 0.78f else 0.56f
                    drawRoundRect(
                        color = tint.copy(alpha = tint.alpha * alpha),
                        topLeft = Offset(startX + idx * (barW + gap), h * 0.93f - bh),
                        size = Size(barW, bh),
                        cornerRadius = corner
                    )
                }
            }
            ProfileBadgeKind.FIRST_MATURE -> {
                // Matured memory: crisp solid bookmark ribbon
                val ribbon = Path().apply {
                    moveTo(w * 0.22f, h * 0.10f)
                    lineTo(w * 0.78f, h * 0.10f)
                    lineTo(w * 0.78f, h * 0.90f)
                    lineTo(cx, h * 0.68f)
                    lineTo(w * 0.22f, h * 0.90f)
                    close()
                }
                drawPath(ribbon, color = tint)
            }
            ProfileBadgeKind.MULTILINGUAL -> {
                // Languages: clean minimal globe balanced to sibling solid badges
                val r = w * 0.40f
                val globeStroke = Stroke(width = strokeWidth * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawCircle(color = tint.copy(alpha = tint.alpha * 0.22f), radius = r, center = Offset(cx, cy))
                drawCircle(color = tint, radius = r, center = Offset(cx, cy), style = globeStroke)
                drawLine(tint.copy(alpha = tint.alpha * 0.90f), Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = strokeWidth)
                drawOval(
                    color = tint.copy(alpha = tint.alpha * 0.90f),
                    topLeft = Offset(cx - r * 0.46f, cy - r),
                    size = Size(r * 0.92f, r * 2f),
                    style = Stroke(width = strokeWidth)
                )
            }
            ProfileBadgeKind.FIVE_HUNDRED_ANSWERS -> {
                // Milestone: clean minimal 3-peak geometric crown
                val crown = Path().apply {
                    moveTo(w * 0.12f, h * 0.76f)
                    lineTo(w * 0.16f, h * 0.30f)
                    lineTo(w * 0.36f, h * 0.50f)
                    lineTo(cx, h * 0.20f)
                    lineTo(w * 0.64f, h * 0.50f)
                    lineTo(w * 0.84f, h * 0.30f)
                    lineTo(w * 0.88f, h * 0.76f)
                    close()
                }
                drawPath(crown, color = tint)
                val baseCorner = if (rounded) CornerRadius(h * 0.06f) else CornerRadius.Zero
                drawRoundRect(
                    color = tint.copy(alpha = tint.alpha * 0.78f),
                    topLeft = Offset(w * 0.14f, h * 0.82f),
                    size = Size(w * 0.72f, h * 0.10f),
                    cornerRadius = baseCorner
                )
            }
        }
    }
}

private class BadgePillPositionProvider(
    private val gapPx: Int,
    private val edgePx: Int
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val centeredX = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
        val maxX = (windowSize.width - edgePx - popupContentSize.width).coerceAtLeast(0)
        val x = centeredX.coerceIn(edgePx.coerceAtMost(maxX), maxX)
        val aboveY = anchorBounds.top - gapPx - popupContentSize.height
        val belowY = anchorBounds.bottom + gapPx
        val maxY = (windowSize.height - edgePx - popupContentSize.height).coerceAtLeast(0)
        val y = if (aboveY >= edgePx) aboveY else belowY.coerceIn(edgePx.coerceAtMost(maxY), maxY)
        return IntOffset(x, y)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileEarnedBadgesRow(
    badges: List<FactualProfileBadge>,
    modifier: Modifier = Modifier
) {
    if (badges.isEmpty()) return
    var pinnedKind by remember { mutableStateOf<ProfileBadgeKind?>(null) }
    val badgesLabel = S.t("prof.badges_title")
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        badges.forEach { badge ->
            ProfileBadgeMedallion(
                badge = badge,
                badgesLabel = badgesLabel,
                pinned = pinnedKind == badge.kind,
                onTogglePin = {
                    pinnedKind = if (pinnedKind == badge.kind) null else badge.kind
                },
                onDismissPin = {
                    if (pinnedKind == badge.kind) pinnedKind = null
                }
            )
        }
    }
}

@Composable
private fun ProfileBadgeMedallion(
    badge: FactualProfileBadge,
    badgesLabel: String,
    pinned: Boolean,
    onTogglePin: () -> Unit,
    onDismissPin: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = dev.ikna.ui.theme.iknaCompactShape()
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var hoverPopupVisible by remember { mutableStateOf(false) }
    LaunchedEffect(hovered) {
        if (hovered) {
            delay(140L)
            hoverPopupVisible = true
        } else {
            hoverPopupVisible = false
        }
    }
    val active = hovered || pinned
    val showPopup = hoverPopupVisible || pinned

    val restingBg = lerp(colors.surface, colors.surfaceVariant, 0.45f)
    val bg by animateColorAsState(
        targetValue = if (active) colors.primary.copy(alpha = 0.16f).compositeOver(colors.surfaceVariant) else restingBg,
        animationSpec = tween(durationMillis = 100),
        label = "badge_medallion_bg"
    )
    val rim by animateColorAsState(
        targetValue = if (active) colors.primary.copy(alpha = 0.62f) else colors.outlineVariant.copy(alpha = 0.50f),
        animationSpec = tween(durationMillis = 100),
        label = "badge_medallion_rim"
    )
    val density = LocalDensity.current
    val pillPosition = remember(density) {
        BadgePillPositionProvider(
            gapPx = with(density) { 8.dp.roundToPx() },
            edgePx = with(density) { 12.dp.roundToPx() }
        )
    }

    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(shape)
            .background(bg, shape)
            .border(1.dp, rim, shape)
            .hoverable(interaction)
            .iknaPointerHand()
            .semantics {
                contentDescription = "$badgesLabel: ${badge.title} — ${badge.detail}"
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onTogglePin
            ),
        contentAlignment = Alignment.Center
    ) {
        ProfileBadgeEmblem(
            kind = badge.kind,
            earned = true,
            size = 14.dp
        )

        if (showPopup) {
            val pillShape = dev.ikna.ui.theme.iknaControlShape()
            val pillBg = colors.surfaceVariant.copy(alpha = 0.96f).compositeOver(colors.background)
            Popup(
                popupPositionProvider = pillPosition,
                onDismissRequest = onDismissPin,
                properties = PopupProperties(focusable = pinned)
            ) {
                Surface(
                    shape = pillShape,
                    color = pillBg,
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.42f)),
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileBadgeEmblem(
                            kind = badge.kind,
                            earned = true,
                            size = 13.dp
                        )
                        Text(
                            text = badge.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onBackground,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (badge.detail.isNotBlank()) {
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant.copy(alpha = 0.55f),
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = badge.detail,
                                style = iknaNumberStyle(MaterialTheme.typography.labelSmall),
                                color = colors.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun cleanLanguageDisplayName(code: String): String = when (code.trim().lowercase(Locale.ROOT)) {
    "en" -> "English"
    "ru" -> "Русский"
    "de" -> "Deutsch"
    "es" -> "Español"
    "fr" -> "Français"
    "pl" -> "Polski"
    "pt" -> "Português"
    "zh" -> "中文"
    "ja" -> "日本語"
    "ko" -> "한국어"
    "it" -> "Italiano"
    "tr" -> "Türkçe"
    "uk" -> "Українська"
    "ar" -> "العربية"
    "nl" -> "Nederlands"
    "sv" -> "Svenska"
    "cs" -> "Čeština"
    "fi" -> "Suomi"
    "el" -> "Ελληνικά"
    "he" -> "עברית"
    "hi" -> "हिन्दी"
    "vi" -> "Tiếng Việt"
    else -> code.trim().uppercase(Locale.ROOT)
}

@Composable
private fun ProfileTabBar(
    selected: ProfileTab,
    onSelect: (ProfileTab) -> Unit,
    hairline: Color,
    trailingMeta: String = ""
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
                listOf(
                    ProfileTab.OVERVIEW to S.t("prof.tab_overview"),
                    ProfileTab.ANALYTICS to S.t("prof.tab_analytics")
                ).forEach { (tab, title) ->
                    val isSelected = selected == tab
                    val tabInteraction = remember(tab) { MutableInteractionSource() }
                    val tabHovered by tabInteraction.collectIsHoveredAsState()
                    Column(
                        modifier = Modifier
                            .hoverable(tabInteraction)
                            .iknaPointerHand()
                            .clickable(
                                interactionSource = tabInteraction,
                                indication = null,
                                onClick = { onSelect(tab) }
                            )
                            .padding(top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = when {
                                isSelected -> colors.onBackground
                                tabHovered -> colors.onBackground.copy(alpha = 0.86f)
                                else -> colors.onSurfaceVariant
                            },
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        val indicatorShape = if (LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED) CircleShape else RectangleShape
                        Box(
                            modifier = Modifier
                                .width(48.dp)
                                .height(2.dp)
                                .background(if (isSelected) colors.primary else Color.Transparent, indicatorShape)
                        )
                    }
                }
            }
            if (trailingMeta.isNotBlank()) {
                Spacer(Modifier.weight(1f))
                Text(
                    text = trailingMeta,
                    style = iknaNumberStyle(MaterialTheme.typography.labelSmall),
                    color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = Space.md, bottom = 6.dp)
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(hairline))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanguagesSection(
    languages: List<ProfileLanguageSummary>
) {
    val colors = MaterialTheme.colorScheme
    val shape = iknaTileShape()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = S.t("prof.languages_title"),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onBackground
            )
            Text(
                text = languages.size.toString(),
                style = iknaNumberStyle(MaterialTheme.typography.bodySmall),
                color = colors.onSurfaceVariant
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
            verticalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            languages.forEach { item ->
                val code = item.lang.uppercase(Locale.ROOT)
                val name = cleanLanguageDisplayName(item.lang)
                Row(
                    modifier = Modifier
                        .background(colors.surface.copy(alpha = 0.62f), shape)
                        .border(1.dp, colors.outline.copy(alpha = 0.32f), shape)
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = code,
                        style = iknaNumberStyle(MaterialTheme.typography.labelMedium, strong = true),
                        color = colors.primary,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (name != code) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onBackground,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyRhythmSection(
    buckets: List<Int>,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val maxVal = (buckets.maxOrNull() ?: 1).coerceAtLeast(1)
    val total = buckets.sum().coerceAtLeast(1)
    val labels = listOf(
        S.t("prof.rhythm_morning"),
        S.t("prof.rhythm_afternoon"),
        S.t("prof.rhythm_evening"),
        S.t("prof.rhythm_night")
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = S.t("prof.rhythm_title"),
            style = MaterialTheme.typography.titleSmall,
            color = colors.onBackground
        )
        buckets.forEachIndexed { idx, count ->
            val frac = (count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
            val pct = (count * 100) / total
            val isPeak = count > 0 && count == maxVal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = labels[idx],
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isPeak) colors.onBackground else colors.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.width(68.dp)
                )
                val barShape = if (LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED) {
                    RoundedCornerShape(2.dp)
                } else {
                    RoundedCornerShape(0.dp)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(colors.outline.copy(alpha = 0.22f), barShape)
                ) {
                    if (frac > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac)
                                .height(4.dp)
                                .background(
                                    color = if (isPeak) colors.primary else colors.primary.copy(alpha = 0.42f),
                                    shape = barShape
                                )
                        )
                    }
                }
                Text(
                    text = if (count > 0) "$pct%" else "—",
                    style = iknaNumberStyle(MaterialTheme.typography.labelSmall, strong = isPeak),
                    color = if (isPeak) colors.onBackground else colors.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(36.dp)
                )
            }
        }
    }
}

@Composable
private fun MilestonesSection(
    milestones: List<Pair<String, String>>,
    hairline: Color,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = S.t("prof.milestones_title"),
            style = MaterialTheme.typography.titleSmall,
            color = colors.onBackground
        )
        val dotShape = if (LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED) CircleShape else RectangleShape
        Column(modifier = Modifier.fillMaxWidth()) {
            milestones.forEachIndexed { idx, (label, date) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(colors.primary.copy(alpha = 0.85f), dotShape)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = date,
                        style = iknaNumberStyle(MaterialTheme.typography.labelSmall),
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (idx < milestones.lastIndex) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(hairline.copy(alpha = 0.30f)))
                }
            }
        }
    }
}

internal fun formatDeckProgressQuiet(
    deck: ProfileDeckProgress,
    matureFmt: String,
    studiedFmt: String,
    readyLabel: String
): String = when {
    deck.known > 0 -> matureFmt.replace("{count}", deck.known.toString())
    deck.studied > 0 -> studiedFmt.replace("{count}", deck.studied.toString())
    else -> readyLabel
}

@Composable
private fun ActivityHeatmapSection(
    dailyActivity84d: List<Int>,
    activeDays84d: Int,
    uDay: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val rounded = LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED
    val maxDay = (dailyActivity84d.maxOrNull() ?: 0).coerceAtLeast(1)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val cols = 12
        val rows = 7
        val gapDp = 4.dp
        val cellDp = ((maxWidth - gapDp * (cols - 1)) / cols).coerceIn(10.dp, 18.dp)
        val gridWidth = cellDp * cols + gapDp * (cols - 1)
        val gridHeight = cellDp * rows + gapDp * (rows - 1)
        Column(
            modifier = Modifier.width(gridWidth),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = S.t("prof.heatmap_title"),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(Space.sm))
                Text(
                    text = "$activeDays84d / 84 $uDay",
                    style = iknaNumberStyle(MaterialTheme.typography.bodySmall),
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Canvas(modifier = Modifier.size(width = gridWidth, height = gridHeight)) {
                val cellPx = cellDp.toPx()
                val gapPx = gapDp.toPx()
                val corner = if (rounded) CornerRadius(3.dp.toPx(), 3.dp.toPx()) else CornerRadius.Zero
                val emptyBorder = Stroke(width = 0.75.dp.toPx())
                for (i in 0 until 84) {
                    val col = i / 7
                    val row = i % 7
                    val count = dailyActivity84d[i]
                    val topLeft = Offset(col * (cellPx + gapPx), row * (cellPx + gapPx))
                    val cellSize = Size(cellPx, cellPx)
                    val fill = when {
                        count <= 0 -> colors.surface.copy(alpha = 0.75f)
                        count <= maxDay / 4 -> colors.primary.copy(alpha = 0.28f)
                        count <= maxDay / 2 -> colors.primary.copy(alpha = 0.52f)
                        count <= (maxDay * 3) / 4 -> colors.primary.copy(alpha = 0.78f)
                        else -> colors.primary
                    }
                    drawRoundRect(
                        color = fill,
                        topLeft = topLeft,
                        size = cellSize,
                        cornerRadius = corner
                    )
                    if (count <= 0) {
                        drawRoundRect(
                            color = colors.outline.copy(alpha = 0.16f),
                            topLeft = topLeft,
                            size = cellSize,
                            cornerRadius = corner,
                            style = emptyBorder
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileMetricColumn(
    value: String,
    label: String,
    detail: String,
    emphasized: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = iknaNumberStyle(MaterialTheme.typography.headlineMedium, strong = true),
            color = if (emphasized) colors.primary else colors.onBackground,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (detail.isNotBlank()) {
            Text(
                text = detail,
                style = iknaNumberStyle(MaterialTheme.typography.labelSmall),
                color = colors.onSurfaceVariant.copy(alpha = 0.78f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MemoryMaturitySection(
    mature: Int,
    young: Int,
    learning: Int,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val rounded = LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED
    val studied = (mature + young + learning).coerceAtLeast(1)
    val matureColor = colors.primary
    val youngColor = colors.primary.copy(alpha = 0.52f)
    val learningColor = colors.onSurfaceVariant.copy(alpha = 0.42f)
    val trackColor = colors.outline.copy(alpha = 0.20f)
    val segments = remember(mature, young, learning, matureColor, youngColor, learningColor) {
        listOf(
            mature to matureColor,
            young to youngColor,
            learning to learningColor
        ).filter { it.first > 0 }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = S.t("prof.maturity_title"),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onBackground
            )
            Text(
                text = studied.toString(),
                style = iknaNumberStyle(MaterialTheme.typography.bodySmall),
                color = colors.onSurfaceVariant
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 7.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    val arcTopLeft = Offset(inset, inset)
                    val cap = if (rounded) StrokeCap.Round else StrokeCap.Butt
                    val ringStroke = Stroke(width = strokePx, cap = cap)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx)
                    )
                    if (segments.size == 1) {
                        drawArc(
                            color = segments[0].second,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx)
                        )
                    } else if (segments.isNotEmpty()) {
                        val gapDeg = if (rounded) 15f else 4f
                        val usableDeg = (360f - gapDeg * segments.size).coerceAtLeast(30f)
                        val minSweep = if (rounded) 2f else 4f
                        val rawSweeps = FloatArray(segments.size) { i ->
                            (usableDeg * (segments[i].first.toFloat() / studied.toFloat())).coerceAtLeast(minSweep)
                        }
                        val sweepSum = rawSweeps.sum()
                        val scale = if (sweepSum > usableDeg) usableDeg / sweepSum else 1f
                        var startAngle = -90f + gapDeg / 2f
                        for (i in segments.indices) {
                            val sweep = rawSweeps[i] * scale
                            drawArc(
                                color = segments[i].second,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = ringStroke
                            )
                            startAngle += sweep + gapDeg
                        }
                    }
                }
                Text(
                    text = studied.toString(),
                    style = iknaNumberStyle(MaterialTheme.typography.titleMedium, strong = true),
                    color = colors.onBackground
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MaturityLegendRow(matureColor, S.t("prof.kpi_mature"), mature)
                MaturityLegendRow(youngColor, S.t("prof.stage_young"), young)
                MaturityLegendRow(learningColor, S.t("prof.stage_learning"), learning)
            }
        }
    }
}

@Composable
private fun MaturityLegendRow(dotColor: Color, label: String, count: Int) {
    val colors = MaterialTheme.colorScheme
    val dotShape = if (LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED) CircleShape else RectangleShape
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(7.dp).background(dotColor, dotShape))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = count.toString(),
            style = iknaNumberStyle(MaterialTheme.typography.labelSmall, strong = true),
            color = colors.onBackground
        )
    }
}

@Composable
private fun ForecastBarsSection(
    forecast: List<Int>,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val maxDue = (forecast.maxOrNull() ?: 1).coerceAtLeast(1)
    val rounded = LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED
    val barShape = if (rounded) {
        RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
    } else {
        RoundedCornerShape(0.dp)
    }
    val emptyBarShape = if (rounded) RoundedCornerShape(1.dp) else RoundedCornerShape(0.dp)
    val uDay = S.t("prof.unit_day")

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = S.t("prof.forecast_title"),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onBackground
            )
            Text(
                text = forecast.sum().toString(),
                style = iknaNumberStyle(MaterialTheme.typography.bodySmall),
                color = colors.onSurfaceVariant
            )
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(56.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                forecast.forEachIndexed { idx, due ->
                    val barHeight = if (due > 0) (34f * (due.toFloat() / maxDue.toFloat())).coerceAtLeast(5f).dp else 2.dp
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (due > 0) {
                            Text(
                                text = due.toString(),
                                style = iknaNumberStyle(MaterialTheme.typography.labelSmall),
                                color = if (idx == 0) colors.primary else colors.onSurfaceVariant
                            )
                            Spacer(Modifier.height(3.dp))
                        }
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .height(barHeight)
                                .background(
                                    color = when {
                                        due <= 0 -> colors.outline.copy(alpha = 0.25f)
                                        idx == 0 -> colors.primary
                                        else -> colors.primary.copy(alpha = 0.45f)
                                    },
                                    shape = if (due > 0) barShape else emptyBarShape
                                )
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.outline.copy(alpha = 0.35f)))
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                forecast.indices.forEach { idx ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (idx == 0) S.t("prof.today_short") else "+$idx$uDay",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }
    }
}
