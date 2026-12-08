package dev.ikna.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.ikna.data.prefs.APP_ICON_FOLLOW_PALETTE
import dev.ikna.data.prefs.IknaSettings
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.IknaPalette
import dev.ikna.ui.theme.IknaPalettes
import dev.ikna.ui.theme.IknaSoundCue
import dev.ikna.ui.theme.LocalIknaMotionEnabled
import dev.ikna.ui.theme.LocalIknaPalette
import dev.ikna.ui.theme.LocalIknaSoundFeedback
import dev.ikna.ui.theme.SignalFramePlacement
import dev.ikna.ui.theme.iknaFrameRadius
import dev.ikna.ui.theme.iknaKnobShape
import dev.ikna.ui.theme.iknaPointerHand
import dev.ikna.ui.theme.iknaPressScale
import dev.ikna.ui.theme.iknaSignalFrame
import dev.ikna.ui.theme.iknaTileShape
import dev.ikna.ui.theme.resolveAppIconPalette
import dev.ikna.ui.theme.resolveAppIconPaletteId

/** Exact 6x7 pixel-cluster coordinates matching ikna's launcher icon master. */
val IKNA_APP_ICON_CELLS: List<Pair<Int, Int>> = listOf(
    0 to 0, 1 to 0, 2 to 0, 4 to 0, 5 to 0,
    0 to 1, 2 to 1, 3 to 1, 5 to 1,
    1 to 2, 2 to 2, 4 to 2, 5 to 2,
    0 to 3, 3 to 3, 4 to 3,
    0 to 4, 1 to 4, 4 to 4,
    2 to 5, 4 to 5,
    2 to 6
)

val IKNA_APP_ICON_HIGHLIGHTS: Set<Pair<Int, Int>> = setOf(
    5 to 0,
    4 to 2,
    0 to 3,
    2 to 6
)

/**
 * Miniature squircle preview of ikna's pixel app icon painted in the given palette.
 */
@Composable
fun IknaAppIconGlyph(
    background: Color,
    ink: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    borderColor: Color = ink.copy(alpha = 0.14f)
) {
    val iconShape = RoundedCornerShape(size * 0.24f)
    Canvas(
        modifier = modifier
            .size(size)
            .clip(iconShape)
            .background(background)
            .border(1.dp, borderColor, iconShape)
    ) {
        val pad = this.size.minDimension * 0.20f
        val availW = this.size.width - pad * 2f
        val availH = this.size.height - pad * 2f
        val cell = minOf(availW / 6f, availH / 7f)
        val ox = (this.size.width - cell * 6f) / 2f
        val oy = (this.size.height - cell * 7f) / 2f
        IKNA_APP_ICON_CELLS.forEach { (col, row) ->
            val color = if ((col to row) in IKNA_APP_ICON_HIGHLIGHTS) accent else ink
            drawRect(
                color = color,
                topLeft = Offset(ox + col * cell, oy + row * cell),
                size = Size(cell + 0.35f, cell + 0.35f)
            )
        }
    }
}

/**
 * Shared app-icon colour picker rendered in Ikna's calm editorial grammar.
 *
 * Offers a "Match palette" mode plus all 12 built-in palettes so the launcher
 * icon (Android) or window/taskbar icon (Desktop) can either follow the active
 * theme or stay pinned to a favourite colour.
 */
@Composable
fun IknaAppIconPicker(
    settings: IknaSettings,
    onPick: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    columns: Int = 4,
    gap: Dp = 8.dp
) {
    val activeUiPalette = LocalIknaPalette.current
    val motionEnabled = LocalIknaMotionEnabled.current
    val sound = LocalIknaSoundFeedback.current
    val shape = iknaTileShape()
    val dotShape = iknaKnobShape()
    val perRow = if (columns < 1) 1 else columns

    val matchSelected = settings.appIconId == APP_ICON_FOLLOW_PALETTE
    val resolvedId = resolveAppIconPaletteId(settings)
    val previewPalette: IknaPalette = resolveAppIconPalette(settings)

    Column(
        modifier = modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        // First row: "Match palette" option with live preview of the resolved icon.
        val matchInteraction = remember { MutableInteractionSource() }
        val matchFocused by matchInteraction.collectIsFocusedAsState()
        val matchHovered by matchInteraction.collectIsHoveredAsState()
        val matchPressed by matchInteraction.collectIsPressedAsState()
        val matchScale = iknaPressScale(matchPressed, motionEnabled, pressedScale = 0.985f)
        val matchBorder = when {
            matchSelected || matchFocused -> activeUiPalette.accent
            matchHovered -> activeUiPalette.line
            else -> activeUiPalette.line.copy(alpha = 0.55f)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = matchScale
                    scaleY = matchScale
                }
                .clip(shape)
                .background(
                    if (matchSelected) activeUiPalette.accent.copy(alpha = 0.10f)
                    else activeUiPalette.background.copy(alpha = 0.55f)
                )
                .border(1.dp, matchBorder, shape)
                .hoverable(matchInteraction)
                .iknaPointerHand()
                .semantics { this.selected = matchSelected }
                .iknaSignalFrame(
                    matchInteraction,
                    cornerRadius = iknaFrameRadius(rounded = 12.dp, angular = 8.dp),
                    placement = SignalFramePlacement.Outer
                )
                .clickable(
                    interactionSource = matchInteraction,
                    indication = null,
                    role = Role.RadioButton,
                    onClickLabel = S.t("set.app_icon_match"),
                    onClick = {
                        sound.play(IknaSoundCue.TAP)
                        onPick(APP_ICON_FOLLOW_PALETTE)
                    }
                )
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IknaAppIconGlyph(
                background = previewPalette.background,
                ink = previewPalette.ink,
                accent = previewPalette.accent,
                size = 28.dp
            )
            Text(
                text = S.t("set.app_icon_match"),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (matchSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = activeUiPalette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (matchSelected) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(dotShape)
                        .background(activeUiPalette.accent)
                )
            }
        }

        // Grid of all 12 built-in palettes as genuine miniature ikna icons.
        IknaPalettes.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { spec ->
                    val p = spec.dark
                    val explicitlySelected = !matchSelected && spec.id == resolvedId
                    val activeViaMatch = matchSelected && spec.id == resolvedId
                    val tileInteraction = remember(spec.id) { MutableInteractionSource() }
                    val tileFocused by tileInteraction.collectIsFocusedAsState()
                    val tileHovered by tileInteraction.collectIsHoveredAsState()
                    val tilePressed by tileInteraction.collectIsPressedAsState()
                    val pressScale = iknaPressScale(tilePressed, motionEnabled, pressedScale = 0.96f)
                    val borderColor = when {
                        explicitlySelected || tileFocused -> p.accent
                        activeViaMatch -> p.accent.copy(alpha = 0.45f)
                        tileHovered -> activeUiPalette.line
                        else -> activeUiPalette.line.copy(alpha = 0.45f)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .clip(shape)
                            .background(
                                if (explicitlySelected) p.background
                                else activeUiPalette.background.copy(alpha = 0.45f)
                            )
                            .border(1.dp, borderColor, shape)
                            .hoverable(tileInteraction)
                            .iknaPointerHand()
                            .semantics { this.selected = explicitlySelected }
                            .iknaSignalFrame(
                                tileInteraction,
                                cornerRadius = iknaFrameRadius(rounded = 12.dp, angular = 8.dp),
                                placement = SignalFramePlacement.Outer
                            )
                            .clickable(
                                interactionSource = tileInteraction,
                                indication = null,
                                role = Role.RadioButton,
                                onClickLabel = S.t(spec.nameKey),
                                onClick = {
                                    sound.play(IknaSoundCue.TAP)
                                    onPick(spec.id)
                                }
                            )
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            IknaAppIconGlyph(
                                background = p.background,
                                ink = p.ink,
                                accent = p.accent,
                                size = 34.dp
                            )
                            if (explicitlySelected) {
                                Box(
                                    modifier = Modifier
                                        .padding(2.dp)
                                        .size(6.dp)
                                        .clip(dotShape)
                                        .background(p.accent)
                                )
                            }
                        }
                        Text(
                            text = S.t(spec.nameKey),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (explicitlySelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (explicitlySelected) p.ink else activeUiPalette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        Text(
            text = hint,
            style = MaterialTheme.typography.labelMedium,
            color = activeUiPalette.muted
        )
    }
}
