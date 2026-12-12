package dev.ikna.ui.decks

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ikna.data.update.UpdateCheck
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.*

private const val REPOSITORY = "https://github.com/d1d2dopamine/ikna"

private enum class SupportDestination(val label: String, val url: String, val icon: SupportBrandIcon) {
    REPO("support.repo", REPOSITORY, SupportBrandIcon.REPOSITORY),
    ISSUE("support.issue", "$REPOSITORY/issues/new/choose", SupportBrandIcon.ISSUE),
    MAIL("support.mail", "mailto:d1d2dopamine@gmail.com", SupportBrandIcon.GMAIL),
    AUTHOR("support.author", "https://github.com/d1d2dopamine", SupportBrandIcon.AUTHOR),
    SITE("support.site", "https://d1d2dopamine.is-a.dev/", SupportBrandIcon.WEBSITE)
}

private data class SupportPillar(
    val glyph: IknaGlyph,
    val titleKey: String,
    val bodyKey: String
)

private val SUPPORT_PILLARS = listOf(
    SupportPillar(IknaGlyph.LOCAL, "support.pillar_local_title", "support.pillar_local_body"),
    SupportPillar(IknaGlyph.PRIVACY, "support.pillar_private_title", "support.pillar_private_body"),
    SupportPillar(IknaGlyph.MEMORY, "support.pillar_engine_title", "support.pillar_engine_body")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IknaSupportScreen(installedVersion: String, onBack: () -> Unit) {
    val handler = LocalUriHandler.current
    var failed by remember { mutableStateOf(false) }
    val unifiedFooter = LocalIknaUnifiedFooter.current
    val colors = MaterialTheme.colorScheme
    val versionShape = iknaCompactShape()
    val versionFill = lerp(colors.surface, colors.surfaceVariant, 0.45f)

    Box(Modifier.fillMaxSize().background(colors.background)) {
        IknaBrandPatternBackdrop(intensity = 0.72f)
        Column(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = Edge, end = Edge, top = Space.xl, bottom = Space.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 700.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Space.lg),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Space.sm)
                    ) {
                        IknaWordmark(height = 28.dp)
                        Text(
                            text = S.t("support.description"),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(Space.xs, Alignment.CenterVertically)
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .clip(versionShape)
                                    .background(versionFill, versionShape)
                                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.45f), versionShape)
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = S.t("upd.011") + installedVersion,
                                    style = iknaNumberStyle(MaterialTheme.typography.labelMedium),
                                    color = colors.onSurfaceVariant
                                )
                            }
                            IknaTextButton(
                                label = S.t("support.changelog"),
                                color = colors.primary,
                                onClick = {
                                    failed = runCatching { handler.openUri(UpdateCheck.RELEASES_PAGE) }.isFailure
                                }
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Space.sm)
                    ) {
                        IknaEditorialBracket(
                            direction = IknaBracketDirection.DOWN,
                            verticalPadding = 0.dp,
                            legHeight = 12.dp
                        )

                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            if (maxWidth >= 560.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Space.lg)
                                ) {
                                    for (pillar in SUPPORT_PILLARS) {
                                        SupportPillarItem(
                                            pillar = pillar,
                                            compact = false,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(Space.md)
                                ) {
                                    for (pillar in SUPPORT_PILLARS) {
                                        SupportPillarItem(
                                            pillar = pillar,
                                            compact = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        IknaEditorialBracket(
                            direction = IknaBracketDirection.UP,
                            verticalPadding = 0.dp,
                            legHeight = 12.dp
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Space.md),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = S.t("support.body"),
                            modifier = Modifier.widthIn(max = 560.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            if (maxWidth >= 340.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Space.sm),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    for (destination in SupportDestination.entries) {
                                        SupportLinkTile(
                                            destination = destination,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            failed = runCatching { handler.openUri(destination.url) }.isFailure
                                        }
                                    }
                                }
                            } else {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(Space.sm)
                                ) {
                                    for (destination in SupportDestination.entries) {
                                        SupportLinkTile(
                                            destination = destination,
                                            modifier = Modifier.widthIn(min = 104.dp)
                                        ) {
                                            failed = runCatching { handler.openUri(destination.url) }.isFailure
                                        }
                                    }
                                }
                            }
                        }
                        if (failed) {
                            Text(
                                text = S.t("support.open_failed"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error
                            )
                        }
                    }
                }
            }
            if (!unifiedFooter) {
                IknaBottomBar {
                    IknaIconButton(IknaGlyph.BACK, onClick = onBack, label = S.t("a11y.001"))
                }
            }
        }
    }
}

@Composable
private fun SupportPillarItem(
    pillar: SupportPillar,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val iconShape = iknaCompactShape()
    val iconFill = lerp(colors.surface, colors.surfaceVariant, 0.48f)

    if (compact) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(Space.md),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(iconShape)
                    .background(iconFill, iconShape)
                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.45f), iconShape),
                contentAlignment = Alignment.Center
            ) {
                IknaGlyphIcon(
                    glyph = pillar.glyph,
                    color = colors.primary,
                    size = 14.dp
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = S.t(pillar.titleKey),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onBackground
                )
                Text(
                    text = S.t(pillar.bodyKey),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(iconShape)
                    .background(iconFill, iconShape)
                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.45f), iconShape),
                contentAlignment = Alignment.Center
            ) {
                IknaGlyphIcon(
                    glyph = pillar.glyph,
                    color = colors.primary,
                    size = 15.dp
                )
            }
            Text(
                text = S.t(pillar.titleKey),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackground
            )
            Text(
                text = S.t(pillar.bodyKey),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SupportLinkTile(
    destination: SupportDestination,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val controlColors = LocalIknaControlColors.current
    val shape = iknaControlShape()
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val motionEnabled = LocalIknaMotionEnabled.current
    val scale by iknaPressScale(pressed, motionEnabled, pressedScale = 0.96f)
    val sound = LocalIknaSoundFeedback.current
    val restFill = lerp(colors.surface, colors.surfaceVariant, 0.35f)
    val fill by animateColorAsState(
        targetValue = when {
            pressed -> controlColors.pressed
            hovered -> controlColors.hover
            else -> restFill
        },
        animationSpec = if (motionEnabled) tween(
            durationMillis = Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "support-link-fill"
    )
    val border by animateColorAsState(
        targetValue = when {
            hovered || pressed -> colors.primary.copy(alpha = 0.58f)
            else -> colors.outlineVariant.copy(alpha = 0.48f)
        },
        animationSpec = if (motionEnabled) tween(
            durationMillis = Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "support-link-border"
    )
    val iconTint = if (hovered || pressed) colors.primary else colors.onSurface.copy(alpha = 0.88f)

    Column(
        modifier = modifier
            .heightIn(min = 70.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(fill, shape)
            .border(1.dp, border, shape)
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
            .padding(horizontal = Space.sm, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.xs, Alignment.CenterVertically)
    ) {
        SupportBrandMark(destination.icon, tint = iconTint, size = 20.dp)
        Text(
            text = S.t(destination.label),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = if (hovered || pressed) colors.onBackground else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
