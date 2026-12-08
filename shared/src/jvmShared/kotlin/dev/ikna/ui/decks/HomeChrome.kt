package dev.ikna.ui.decks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.BarHeight
import dev.ikna.ui.theme.Edge
import dev.ikna.ui.theme.IknaGlyph
import dev.ikna.ui.theme.IknaGlyphIcon
import dev.ikna.ui.theme.IknaIconButton
import dev.ikna.ui.theme.IknaRule
import dev.ikna.ui.theme.IknaSoundCue
import dev.ikna.ui.theme.IknaWordmark
import dev.ikna.ui.theme.LocalIknaControlColors
import dev.ikna.ui.theme.LocalIknaSoundFeedback
import dev.ikna.ui.theme.Space
import dev.ikna.ui.theme.iknaControlShape
import dev.ikna.ui.theme.iknaInspect
import dev.ikna.ui.theme.iknaPointerHand
import dev.ikna.ui.theme.iknaSignalFrame
import dev.ikna.ui.theme.iknaTileShape
import kotlinx.coroutines.delay

enum class HomeDestination(val glyph: IknaGlyph, val labelKey: String) {
    STATS(IknaGlyph.PROFILE, "a11y.003"),
    SETTINGS(IknaGlyph.GEAR, "a11y.002"),
    SEARCH(IknaGlyph.SEARCH, "a11y.011"),
    ADD(IknaGlyph.PLUS, "a11y.004"),
    SUPPORT(IknaGlyph.SUPPORT, "support.title")
}

/** The upper dock belongs between Today and the deck list. */
@Composable
fun IknaHomeChrome(
    dockAtTop: Boolean,
    leftHanded: Boolean,
    selected: HomeDestination? = null,
    showWordmark: Boolean = true,
    fullWidthDock: Boolean = false,
    dockInWindow: Boolean = false,
    today: @Composable ColumnScope.() -> Unit = {},
    onNavigate: (HomeDestination) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        if (!dockAtTop) HomeHeading(showWordmark)
        today()
        if (dockAtTop) {
            IknaHomeDock(leftHanded, selected, fullWidthDock, onNavigate)
            Spacer(Modifier.height(Space.sm))
        }
        content()
        if (dockAtTop) {
            HomeHeading(showWordmark)
        } else if (!dockInWindow) {
            IknaHomeDock(leftHanded, selected, fullWidthDock, onNavigate)
        }
    }
}

@Composable
private fun HomeHeading(showWordmark: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .heightIn(min = BarHeight)
            .padding(start = Edge, end = Space.sm)
            .iknaInspect("Home heading"),
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            if (showWordmark) {
                IknaWordmark(modifier = Modifier.alignBy { it.measuredHeight }, height = 16.dp)
            }
            Text(
                text = S.t("deck.004"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.alignByBaseline(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun IknaHomeDock(
    leftHanded: Boolean,
    selected: HomeDestination?,
    fullWidth: Boolean,
    onNavigate: (HomeDestination) -> Unit,
    leading: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    showLabels: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val rim = dev.ikna.ui.theme.iknaCardShape()
    val order = if (leftHanded) HomeDestination.entries.asReversed() else HomeDestination.entries
    val fill = lerp(colors.surface, colors.outlineVariant, if (fullWidth) 0.08f else 0.12f)
    if (fullWidth) {
        // Match IknaBottomBar exactly (1dp rule + BarHeight row) so the divider aligns
        // pixel-for-pixel with adjacent panes, and host unified Back/session actions
        // when the desktop shell spans the dock across the full window.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background)
        ) {
            IknaRule()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BarHeight)
                    .padding(horizontal = Space.sm)
            ) {
                if (leading != null) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterStart),
                        horizontalArrangement = Arrangement.spacedBy(Space.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        content = leading
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .iknaInspect("Home dock")
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(Space.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (destination in order) {
                        val active = destination == selected
                        DockNavButton(
                            destination = destination,
                            active = active,
                            showLabel = showLabels,
                            onNavigate = onNavigate
                        )
                    }
                }
                if (trailing != null) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        horizontalArrangement = Arrangement.spacedBy(Space.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        content = trailing
                    )
                }
            }
        }
        return
    }
    Box(
        modifier = Modifier.fillMaxWidth().padding(Space.sm),
        contentAlignment = Alignment.Center
    ) {
        val dock = Modifier
            .background(fill, rim)
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.72f), rim)
        Row(
            modifier = dock
                .iknaInspect("Home dock")
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(Space.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (destination in order) {
                val active = destination == selected
                DockNavButton(
                    destination = destination,
                    active = active,
                    onNavigate = onNavigate
                )
            }
        }
    }
}

private class DockTooltipPositionProvider(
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

@Composable
private fun DockNavButton(
    destination: HomeDestination,
    active: Boolean,
    showLabel: Boolean = false,
    onNavigate: (HomeDestination) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val controlColors = LocalIknaControlColors.current
    val sound = LocalIknaSoundFeedback.current
    val label = S.t(destination.labelKey)

    if (showLabel) {
        val interaction = remember(destination) { MutableInteractionSource() }
        val hovered by interaction.collectIsHoveredAsState()
        val shape = iknaControlShape()
        val bg = when {
            active -> colors.primary.copy(alpha = 0.14f)
            hovered -> controlColors.hover.copy(alpha = 0.6f)
            else -> Color.Transparent
        }
        val fg = if (active) colors.primary else colors.onSurfaceVariant
        Row(
            modifier = Modifier
                .height(36.dp)
                .clip(shape)
                .background(bg, shape)
                .hoverable(interaction)
                .iknaPointerHand()
                .iknaSignalFrame(interaction)
                .semantics(mergeDescendants = true) {
                    contentDescription = label
                    semanticsSelected = active
                }
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button
                ) {
                    sound.play(IknaSoundCue.TAP)
                    onNavigate(destination)
                }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IknaGlyphIcon(
                glyph = destination.glyph,
                color = fg,
                size = 16.dp
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                color = if (active) colors.primary else colors.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        return
    }

    val tooltipInteraction = remember(destination) { MutableInteractionSource() }
    val hovered by tooltipInteraction.collectIsHoveredAsState()
    var showTooltip by remember(destination) { mutableStateOf(false) }
    LaunchedEffect(hovered) {
        if (hovered) {
            delay(300L)
            showTooltip = true
        } else {
            showTooltip = false
        }
    }
    val density = LocalDensity.current
    val position = remember(density) {
        DockTooltipPositionProvider(
            gapPx = with(density) { 8.dp.roundToPx() },
            edgePx = with(density) { 10.dp.roundToPx() }
        )
    }
    Box(modifier = Modifier.hoverable(tooltipInteraction)) {
        IknaIconButton(
            glyph = destination.glyph,
            onClick = {
                showTooltip = false
                onNavigate(destination)
            },
            modifier = if (active) Modifier.background(
                colors.primary.copy(alpha = 0.14f), iknaControlShape()
            ) else Modifier,
            selected = active,
            color = if (active) colors.primary else colors.onSurface,
            label = label
        )
        if (showTooltip) {
            val shape = iknaControlShape()
            val bg = colors.surfaceVariant.copy(alpha = 0.96f).compositeOver(colors.background)
            Popup(
                popupPositionProvider = position,
                properties = PopupProperties(focusable = false)
            ) {
                Surface(
                    shape = shape,
                    color = bg,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.42f)),
                    shadowElevation = 0.dp
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.onBackground,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
