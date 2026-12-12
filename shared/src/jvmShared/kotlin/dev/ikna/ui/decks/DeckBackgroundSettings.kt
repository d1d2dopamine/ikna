package dev.ikna.ui.decks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.ikna.data.prefs.DeckBackground
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.IknaHomeBackdrop
import dev.ikna.ui.theme.IknaSoundCue
import dev.ikna.ui.theme.LocalIknaDeckBackgroundAnimated
import dev.ikna.ui.theme.LocalIknaMotionEnabled
import dev.ikna.ui.theme.LocalIknaSoundFeedback
import dev.ikna.ui.theme.SignalFramePlacement
import dev.ikna.ui.theme.Space
import dev.ikna.ui.theme.iknaFrameRadius
import dev.ikna.ui.theme.iknaPointerHand
import dev.ikna.ui.theme.iknaPressScale
import dev.ikna.ui.theme.iknaSignalFrame
import dev.ikna.ui.theme.iknaTileShape
import java.util.Locale

/** Balanced 3x3 grid for the nine deck screen backdrops, with crisp miniature previews. */
@Composable
fun IknaDeckBackgroundSettings(
    background: DeckBackground,
    onBackground: (DeckBackground) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shape = iknaTileShape()
    val sound = LocalIknaSoundFeedback.current
    val motionEnabled = LocalIknaMotionEnabled.current
    val animateSelected = LocalIknaDeckBackgroundAnimated.current
    val captionBar = lerp(colors.background, colors.surfaceVariant, 0.58f)

    Column(
        modifier = modifier.widthIn(max = 540.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        Text(
            text = S.t("deck.background_title"),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariant
        )
        Column(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            DeckBackground.entries.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    row.forEach { option ->
                        val selected = option == background
                        val interaction = remember(option) { MutableInteractionSource() }
                        val hovered by interaction.collectIsHoveredAsState()
                        val focused by interaction.collectIsFocusedAsState()
                        val pressed by interaction.collectIsPressedAsState()
                        val pressScale by iknaPressScale(pressed, motionEnabled, pressedScale = 0.97f)
                        val borderColor = when {
                            selected || focused -> colors.primary
                            hovered -> colors.outline
                            else -> colors.outlineVariant.copy(alpha = 0.55f)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                }
                                .clip(shape)
                                .border(if (selected || focused) 1.5.dp else 1.dp, borderColor, shape)
                                .hoverable(interaction)
                                .iknaPointerHand()
                                .iknaSignalFrame(
                                    interaction,
                                    cornerRadius = iknaFrameRadius(rounded = 12.dp, angular = 8.dp),
                                    placement = SignalFramePlacement.Outer
                                )
                                .selectable(
                                    selected = selected,
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = {
                                        sound.play(IknaSoundCue.TAP)
                                        onBackground(option)
                                    }
                                )
                        ) {
                            Box(Modifier.fillMaxWidth().height(56.dp)) {
                                IknaHomeBackdrop(
                                    background = option,
                                    animated = selected && animateSelected,
                                    preview = true
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (selected) colors.primary.copy(alpha = 0.16f) else captionBar)
                                    .padding(horizontal = Space.xs, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = S.t("deck.background_" + option.name.lowercase(Locale.ROOT)),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) colors.onBackground else colors.onSurfaceVariant,
                                    letterSpacing = 0.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
