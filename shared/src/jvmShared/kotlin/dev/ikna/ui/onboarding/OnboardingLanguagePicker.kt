package dev.ikna.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import dev.ikna.data.prefs.IknaAppearanceVariant
import dev.ikna.ui.text.S
import dev.ikna.ui.text.UI_LANGUAGES
import dev.ikna.ui.theme.LocalIknaAppearanceVariant
import dev.ikna.ui.theme.LocalIknaMotionEnabled
import dev.ikna.ui.theme.Motion
import dev.ikna.ui.theme.Space
import dev.ikna.ui.theme.iknaCardShape
import dev.ikna.ui.theme.iknaPointerHand
import dev.ikna.ui.theme.iknaTileShape
import java.util.Locale

/**
 * Quiet top-corner language selector for the first-launch screens so a user can
 * switch the interface language before finishing onboarding.
 */
@Composable
fun IknaOnboardingLanguagePicker(
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    val activeCode = S.lang
    val rounded = LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED
    val chipShape = iknaTileShape()
    val motionEnabled = LocalIknaMotionEnabled.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val hoverFill = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val bg by animateColorAsState(
        targetValue = if (enabled && (hovered || expanded)) hoverFill else hoverFill.copy(alpha = 0f),
        animationSpec = if (motionEnabled) tween(Motion.controlChangeDurationMillis) else snap(),
        label = "onb-lang-bg"
    )
    val borderColor = if (expanded) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .heightIn(min = 40.dp)
                .clip(chipShape)
                .background(bg, chipShape)
                .border(1.dp, borderColor, chipShape)
                .then(if (enabled) Modifier.iknaPointerHand() else Modifier)
                .hoverable(interactionSource = interaction, enabled = enabled)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.DropdownList
                ) { expanded = !expanded }
                .semantics { contentDescription = S.t("set.024") }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = activeCode.uppercase(Locale.ROOT),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            val chevronColor = MaterialTheme.colorScheme.onSurfaceVariant
            Canvas(modifier = Modifier.size(10.dp)) {
                val stroke = 1.5.dp.toPx()
                val left = size.width * 0.16f
                val mid = size.width * 0.5f
                val right = size.width * 0.84f
                val top = size.height * 0.34f
                val bottom = size.height * 0.68f
                val yEdge = if (expanded) bottom else top
                val yTip = if (expanded) top else bottom
                drawLine(chevronColor, Offset(left, yEdge), Offset(mid, yTip), stroke, StrokeCap.Round)
                drawLine(chevronColor, Offset(mid, yTip), Offset(right, yEdge), stroke, StrokeCap.Round)
            }
        }

        if (expanded) {
            val positionProvider = remember {
                object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect,
                        windowSize: IntSize,
                        layoutDirection: LayoutDirection,
                        popupContentSize: IntSize
                    ): IntOffset {
                        val x = (anchorBounds.right - popupContentSize.width)
                            .coerceIn(8, (windowSize.width - popupContentSize.width - 8).coerceAtLeast(8))
                        val y = (anchorBounds.bottom + 8)
                            .coerceIn(8, (windowSize.height - popupContentSize.height - 8).coerceAtLeast(8))
                        return IntOffset(x, y)
                    }
                }
            }
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true)
            ) {
                Surface(
                    modifier = Modifier.width(196.dp),
                    shape = iknaCardShape(),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(Space.xs),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        UI_LANGUAGES.forEach { language ->
                            val selected = language.code == activeCode
                            val itemInteraction = remember(language.code) { MutableInteractionSource() }
                            val itemHovered by itemInteraction.collectIsHoveredAsState()
                            val itemBg by animateColorAsState(
                                targetValue = when {
                                    selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    itemHovered -> hoverFill
                                    else -> hoverFill.copy(alpha = 0f)
                                },
                                animationSpec = if (motionEnabled) tween(Motion.controlChangeDurationMillis) else snap(),
                                label = "onb-lang-item-bg"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 40.dp)
                                    .clip(chipShape)
                                    .background(itemBg, chipShape)
                                    .iknaPointerHand()
                                    .hoverable(interactionSource = itemInteraction)
                                    .clickable(
                                        interactionSource = itemInteraction,
                                        indication = null,
                                        role = Role.RadioButton
                                    ) {
                                        expanded = false
                                        onSelect(language.code)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = language.nativeLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(if (rounded) CircleShape else RectangleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
