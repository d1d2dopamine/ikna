package dev.ikna.desktop

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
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
import dev.ikna.data.prefs.DeckLook
import dev.ikna.data.repo.DeckSummary
import dev.ikna.data.repo.NO_LANG
import dev.ikna.data.repo.TodayStudySummary
import dev.ikna.ui.decks.IknaDeckMark
import dev.ikna.ui.decks.iknaCardWord
import dev.ikna.ui.decks.iknaMinutesTail
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.IknaGlyph
import dev.ikna.ui.theme.IknaGlyphIcon
import dev.ikna.ui.theme.IknaIconButton
import dev.ikna.ui.theme.IknaRule
import dev.ikna.ui.theme.IknaSoundCue
import dev.ikna.ui.theme.LocalIknaControlColors
import dev.ikna.ui.theme.LocalIknaMotionEnabled
import dev.ikna.ui.theme.LocalIknaSoundFeedback
import dev.ikna.ui.theme.SignalFramePlacement
import dev.ikna.ui.theme.Space
import dev.ikna.ui.theme.iknaCardShape
import dev.ikna.ui.theme.iknaCompactShape
import dev.ikna.ui.theme.iknaControlShape
import dev.ikna.ui.theme.iknaFrameRadius
import dev.ikna.ui.theme.iknaInspect
import dev.ikna.ui.theme.iknaNumberStyle
import dev.ikna.ui.theme.iknaPointerHand
import dev.ikna.ui.theme.iknaSignalFrame
import kotlin.math.roundToInt

/**
 * Compact desktop Today bar used when the learner enables the compact sidebar
 * mode, giving immediate vertical room to the deck list while keeping one-click
 * access to today's queue.
 */
@Composable
internal fun DesktopCompactTodayBar(
    summary: TodayStudySummary,
    perCardMs: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val controlColors = LocalIknaControlColors.current
    val sound = LocalIknaSoundFeedback.current
    val total = summary.remaining
    val shape = iknaCardShape()
    val buttonInteraction = remember { MutableInteractionSource() }
    val buttonHovered by buttonInteraction.collectIsHoveredAsState()
    val buttonShape = iknaControlShape()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceVariant, shape)
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.42f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .iknaInspect("DesktopCompactTodayBar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = S.t("deck.007"),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (total > 0) {
                    "$total ${iknaCardWord(total)}${iknaMinutesTail(total, perCardMs)}"
                } else {
                    S.t("deck.008")
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        val actionBg = if (total > 0) {
            if (buttonHovered) colors.primary.copy(alpha = 0.9f) else colors.primary
        } else {
            if (buttonHovered) controlColors.hover else controlColors.fill
        }
        val actionFg = if (total > 0) colors.onPrimary else colors.onSurface
        Box(
            modifier = Modifier
                .clip(buttonShape)
                .background(actionBg, buttonShape)
                .hoverable(buttonInteraction)
                .iknaPointerHand()
                .iknaSignalFrame(buttonInteraction)
                .clickable(
                    interactionSource = buttonInteraction,
                    indication = null,
                    role = Role.Button
                ) {
                    sound.play(IknaSoundCue.TAP)
                    onClick()
                }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = S.t(
                    when {
                        total <= 0 -> "a11y.019"
                        summary.started || summary.returning -> "today.resume"
                        else -> "today.start"
                    }
                ),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = actionFg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Desktop-native deck row: keeps a compact progress readout, reveals Browse and
 * Settings actions on hover instead of occupying permanent touch space, and
 * supports a secondary-button context menu.
 */
@Composable
internal fun DesktopDeckRow(
    deck: DeckSummary,
    look: DeckLook,
    dueToday: Int,
    selected: Boolean,
    onOpen: () -> Unit,
    onBrowse: () -> Unit,
    onManage: () -> Unit,
    onToggleActive: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val controlColors = LocalIknaControlColors.current
    val motionEnabled = LocalIknaMotionEnabled.current
    val sound = LocalIknaSoundFeedback.current
    val owes = dueToday > 0

    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    var menuOpen by remember(deck.id) { mutableStateOf(false) }
    var menuAnchorOffset by remember(deck.id) { mutableStateOf(IntOffset.Zero) }

    val rowTint by animateColorAsState(
        targetValue = when {
            pressed -> controlColors.pressed.copy(alpha = 0.72f)
            selected -> controlColors.fill
            hovered || menuOpen -> controlColors.hover.copy(alpha = 0.58f)
            else -> controlColors.hover.copy(alpha = 0f)
        },
        animationSpec = if (motionEnabled) tween(
            durationMillis = dev.ikna.ui.theme.Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "desktop-deck-row-tint"
    )

    LaunchedEffect(interaction, sound) {
        interaction.interactions.collect { event ->
            if (event is PressInteraction.Release) {
                sound.play(IknaSoundCue.TAP)
            }
        }
    }

    val statusText = when {
        owes -> S.t("deck.009") + dueToday
        !deck.isActive -> S.t("deck.ctx_paused")
        else -> S.t("deck.010")
    }
    val progressTail = if (deck.total > 0) " \u00B7 ${deck.introduced}/${deck.total}" else ""
    val langTag = deck.lang.takeIf { it.isNotBlank() && it != NO_LANG }?.uppercase()
    val showHoverActions = hovered || menuOpen
    val actionsAlpha by animateFloatAsState(
        targetValue = if (showHoverActions) 1f else 0f,
        animationSpec = if (motionEnabled) tween(
            durationMillis = dev.ikna.ui.theme.Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "desktop-deck-actions-alpha"
    )
    val rowShape = iknaControlShape()
    val actionsBackdrop = rowTint.compositeOver(colors.background)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .hoverable(interaction)
            .iknaPointerHand()
            .clip(rowShape)
            .background(rowTint, rowShape)
            .iknaSignalFrame(
                interaction,
                cornerRadius = iknaFrameRadius(rounded = 8.dp, angular = 0.dp),
                placement = SignalFramePlacement.Outer
            )
            .pointerInput(deck.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            val pos = event.changes.firstOrNull()?.position
                            if (pos != null) {
                                menuAnchorOffset = IntOffset(pos.x.roundToInt(), pos.y.roundToInt())
                            }
                            event.changes.forEach { it.consume() }
                            menuOpen = true
                        }
                    }
                }
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = S.t("today.start"),
                onClick = onOpen
            )
            .iknaInspect("DesktopDeckRow[${deck.title}]")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Space.sm, end = Space.sm, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 3.dp, height = 22.dp)
                    .background(if (selected) colors.primary else Color.Transparent, iknaControlShape())
            )
            Spacer(Modifier.width(Space.sm))
            IknaDeckMark(deck = deck, owes = owes, look = look, compact = true)
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = deck.title,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected || deck.isActive || owes) colors.onSurface else colors.onSurfaceVariant
                    )
                    if (langTag != null) {
                        Text(
                            text = langTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                            maxLines = 1,
                            modifier = Modifier
                                .graphicsLayer { alpha = (1f - actionsAlpha).coerceIn(0f, 1f) }
                                .background(colors.surfaceVariant.copy(alpha = 0.7f), iknaCompactShape())
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (owes) colors.primary else colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (progressTail.isNotEmpty()) {
                        Text(
                            text = progressTail,
                            style = iknaNumberStyle(MaterialTheme.typography.labelSmall),
                            color = colors.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Smoothly cross-fade quick actions over the trailing edge inside the clipped row shape.
        if (actionsAlpha > 0.01f) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(vertical = 2.dp, horizontal = 2.dp)
                    .graphicsLayer { alpha = actionsAlpha }
                    .clip(rowShape)
                    .background(
                        Brush.horizontalGradient(
                            0f to actionsBackdrop.copy(alpha = 0f),
                            0.28f to actionsBackdrop,
                            1f to actionsBackdrop
                        )
                    )
                    .padding(start = 20.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IknaIconButton(
                    glyph = IknaGlyph.BROWSE,
                    onClick = onBrowse,
                    enabled = showHoverActions,
                    size = 28.dp,
                    glyphSize = 15.dp,
                    color = colors.onSurfaceVariant,
                    label = S.t("a11y.012")
                )
                IknaIconButton(
                    glyph = IknaGlyph.GEAR,
                    onClick = onManage,
                    enabled = showHoverActions,
                    size = 28.dp,
                    glyphSize = 15.dp,
                    color = colors.onSurfaceVariant,
                    label = S.t("a11y.010")
                )
            }
        }

        if (menuOpen) {
            DeckContextMenu(
                anchorOffset = menuAnchorOffset,
                isActive = deck.isActive,
                onDismiss = { menuOpen = false },
                onStudy = {
                    menuOpen = false
                    onOpen()
                },
                onBrowse = {
                    menuOpen = false
                    onBrowse()
                },
                onSettings = {
                    menuOpen = false
                    onManage()
                },
                onToggleActive = {
                    menuOpen = false
                    onToggleActive()
                }
            )
        }
    }
}

private class PointerContextPositionProvider(
    private val localOffset: IntOffset
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val margin = 8
        val desiredX = anchorBounds.left + localOffset.x
        val desiredY = anchorBounds.top + localOffset.y
        val maxX = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)
        val maxY = (windowSize.height - popupContentSize.height - margin).coerceAtLeast(margin)
        return IntOffset(
            x = desiredX.coerceIn(margin.coerceAtMost(maxX), maxX),
            y = desiredY.coerceIn(margin.coerceAtMost(maxY), maxY)
        )
    }
}

@Composable
private fun DeckContextMenu(
    anchorOffset: IntOffset,
    isActive: Boolean,
    onDismiss: () -> Unit,
    onStudy: () -> Unit,
    onBrowse: () -> Unit,
    onSettings: () -> Unit,
    onToggleActive: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = iknaCardShape()
    val bg = colors.surfaceVariant.copy(alpha = 0.98f).compositeOver(colors.background)
    val position = remember(anchorOffset) { PointerContextPositionProvider(anchorOffset) }

    Popup(
        popupPositionProvider = position,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            shape = shape,
            color = bg,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.48f)),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 188.dp, max = 240.dp)
                    .padding(vertical = 4.dp, horizontal = 4.dp)
            ) {
                ContextMenuItem(
                    glyph = IknaGlyph.SPARK,
                    label = S.t("a11y.019"),
                    onClick = onStudy
                )
                ContextMenuItem(
                    glyph = IknaGlyph.BROWSE,
                    label = S.t("a11y.012"),
                    onClick = onBrowse
                )
                ContextMenuItem(
                    glyph = IknaGlyph.GEAR,
                    label = S.t("a11y.010"),
                    onClick = onSettings
                )
                Spacer(Modifier.height(4.dp))
                IknaRule(color = colors.outlineVariant.copy(alpha = 0.45f))
                Spacer(Modifier.height(4.dp))
                ContextMenuItem(
                    glyph = IknaGlyph.CHECK,
                    label = S.t(if (isActive) "deck.ctx_pause" else "deck.ctx_resume"),
                    onClick = onToggleActive
                )
            }
        }
    }
}

@Composable
private fun ContextMenuItem(
    glyph: IknaGlyph,
    label: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val controlColors = LocalIknaControlColors.current
    val sound = LocalIknaSoundFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = iknaControlShape()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (hovered) controlColors.hover else Color.Transparent, shape)
            .hoverable(interaction)
            .iknaPointerHand()
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button
            ) {
                sound.play(IknaSoundCue.TAP)
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IknaGlyphIcon(
            glyph = glyph,
            color = if (hovered) colors.primary else colors.onSurfaceVariant,
            size = 15.dp
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
