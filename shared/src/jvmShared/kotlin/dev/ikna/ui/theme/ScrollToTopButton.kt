package dev.ikna.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.ikna.data.prefs.IknaAppearanceVariant
import dev.ikna.ui.text.S
import kotlinx.coroutines.launch

/**
 * Quiet floating jump-to-top control that appears only once a scrollable screen
 * passes a comfortable reading threshold.
 */
@Composable
fun IknaScrollToTopButton(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    thresholdPx: Int = 560
) {
    val visible by remember(scrollState, thresholdPx) {
        derivedStateOf { scrollState.value > thresholdPx }
    }
    val scope = rememberCoroutineScope()
    val motionEnabled = LocalIknaMotionEnabled.current
    ScrollToTopAction(
        visible = visible,
        modifier = modifier,
        onClick = {
            scope.launch {
                if (motionEnabled) scrollState.animateScrollTo(0) else scrollState.scrollTo(0)
            }
        }
    )
}

@Composable
fun IknaScrollToTopButton(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    thresholdIndex: Int = 4,
    thresholdOffsetPx: Int = 480
) {
    val visible by remember(listState, thresholdIndex, thresholdOffsetPx) {
        derivedStateOf {
            listState.firstVisibleItemIndex >= thresholdIndex ||
                (listState.firstVisibleItemIndex > 0 && listState.firstVisibleItemScrollOffset > thresholdOffsetPx)
        }
    }
    val scope = rememberCoroutineScope()
    val motionEnabled = LocalIknaMotionEnabled.current
    ScrollToTopAction(
        visible = visible,
        modifier = modifier,
        onClick = {
            scope.launch {
                if (motionEnabled) listState.animateScrollToItem(0) else listState.scrollToItem(0)
            }
        }
    )
}

@Composable
private fun ScrollToTopAction(
    visible: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val motionEnabled = LocalIknaMotionEnabled.current
    val rounded = LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED
    val colors = MaterialTheme.colorScheme
    val shape = if (rounded) CircleShape else RectangleShape
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val sound = LocalIknaSoundFeedback.current
    val label = S.t("a11y.020")

    val baseFill = lerp(colors.background, colors.surfaceVariant, 0.56f)
    val fill = when {
        pressed -> lerp(baseFill, colors.primary, 0.20f)
        hovered -> lerp(baseFill, colors.onSurface, 0.08f)
        else -> baseFill
    }
    val borderColor = if (hovered || pressed) colors.primary.copy(alpha = 0.62f) else colors.outline.copy(alpha = 0.55f)
    val iconColor = if (hovered || pressed) colors.primary else colors.onBackground

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (motionEnabled) fadeIn(tween(140)) + scaleIn(tween(150), initialScale = 0.90f) else EnterTransition.None,
        exit = if (motionEnabled) fadeOut(tween(110)) else ExitTransition.None
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = label }
                .hoverable(interaction)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                    sound.play(IknaSoundCue.TAP)
                    onClick()
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .iknaSignalFrame(interaction, cornerRadius = if (rounded) 21.dp else 0.dp)
                    .clip(shape)
                    .background(fill, shape)
                    .border(1.dp, borderColor, shape),
                contentAlignment = Alignment.Center
            ) {
                IknaGlyphIcon(
                    glyph = IknaGlyph.ARROW_UP,
                    color = iconColor,
                    size = 18.dp
                )
            }
        }
    }
}
