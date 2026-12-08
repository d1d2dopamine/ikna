package dev.ikna.ui.decks

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ikna.data.prefs.DeckLook
import dev.ikna.data.prefs.NO_TINT
import dev.ikna.data.repo.DeckSummary
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IknaDeckAppearance(
    look: DeckLook,
    defaultMonogram: String = "",
    deck: DeckSummary? = null,
    onChange: (String, Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val muted = colors.onSurfaceVariant
    val tintColor = DeckTints.getOrNull(look.tint)
    val accent = deckTintColor(look.tint, colors.primary)
    val previewFill = tintColor?.copy(alpha = 0.16f) ?: colors.surfaceVariant.copy(alpha = 0.35f)
    val previewBorder = tintColor?.copy(alpha = 0.72f) ?: colors.outline
    val previewInk = tintColor ?: colors.onBackground
    val swatchShape = iknaWindowShape()
    val hasCustomLook = look.label.isNotEmpty() || look.tint != NO_TINT

    Text(
        text = S.t("look.001"),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Medium
    )
    Spacer(Modifier.height(Space.xs))
    Text(
        text = S.t("look.002"),
        style = MaterialTheme.typography.bodySmall,
        color = muted
    )
    Spacer(Modifier.height(Space.md))

    if (deck != null) {
        val cardShape = iknaCardShape()
        val innerShape = iknaControlShape()
        val cardFill = lerp(colors.background, colors.surfaceVariant, 0.34f)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            IknaDeckMark(deck = deck, owes = true, look = look, compact = false)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(cardShape)
                    .background(cardFill, cardShape)
                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.58f), cardShape)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IknaDeckMark(deck = deck, owes = false, look = look, compact = true)
                    Text(
                        text = deck.title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(5.dp)
                            .clip(innerShape)
                            .background(colors.onSurface.copy(alpha = 0.24f), innerShape)
                    )
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(5.dp)
                            .clip(innerShape)
                            .background(accent.copy(alpha = 0.78f), innerShape)
                    )
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(5.dp)
                            .clip(innerShape)
                            .background(colors.onSurface.copy(alpha = 0.18f), innerShape)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(innerShape)
                        .background(accent.copy(alpha = 0.10f), innerShape)
                )
            }
        }
        Spacer(Modifier.height(Space.md))
    }

    // Two characters, typed, rather than a grid of emoji.
    // Shows a live tinted preview and falls back visually to the deck's derived monogram.
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(iknaTileShape())
                .background(previewFill, iknaTileShape())
                .border(if (tintColor != null) 1.5.dp else Space.hair, previewBorder, iknaTileShape()),
            contentAlignment = Alignment.Center
        ) {
            if (look.label.isEmpty() && defaultMonogram.isNotEmpty()) {
                Text(
                    text = defaultMonogram,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = previewInk.copy(alpha = 0.45f),
                    textAlign = TextAlign.Center
                )
            }
            BasicTextField(
                value = look.label,
                onValueChange = { typed ->
                    onChange(typed, look.tint)
                },
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    color = previewInk,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                ),
                singleLine = true,
                cursorBrush = SolidColor(previewInk),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Text(
            text = S.t("look.004"),
            style = MaterialTheme.typography.bodySmall,
            color = muted,
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(Modifier.height(Space.md))
    Text(
        text = S.t("look.003"),
        style = MaterialTheme.typography.bodySmall,
        color = muted
    )
    Spacer(Modifier.height(Space.sm))

    // Explicit default swatch first + eight fixed palette-safe colours, so resetting is obvious.
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        verticalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        val isDefault = look.tint == NO_TINT
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(swatchShape)
                .background(colors.surfaceVariant.copy(alpha = 0.55f), swatchShape)
                .border(
                    if (isDefault) 2.dp else Space.hair,
                    if (isDefault) colors.onBackground else colors.outline,
                    swatchShape
                )
                .semantics {
                    selected = isDefault
                    contentDescription = S.t("look.005")
                }
                .iknaPointerHand()
                .clickable(role = Role.RadioButton) {
                    onChange(look.label, NO_TINT)
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(16.dp)) {
                val stroke = 1.5.dp.toPx()
                val slashColor = if (isDefault) colors.onBackground else muted.copy(alpha = 0.72f)
                drawLine(
                    color = slashColor,
                    start = Offset(size.width * 0.18f, size.height * 0.82f),
                    end = Offset(size.width * 0.82f, size.height * 0.18f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
        DeckTints.forEachIndexed { index, colour ->
            val picked = look.tint == index
            val checkColor = if (colour.luminance() > 0.42f) Color.Black else Color.White
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(swatchShape)
                    .background(colour, swatchShape)
                    .border(
                        if (picked) 2.dp else Space.hair,
                        if (picked) colors.onBackground else colors.outline,
                        swatchShape
                    )
                    .semantics { selected = picked }
                    .iknaPointerHand()
                    .clickable(role = Role.RadioButton) {
                        onChange(look.label, if (picked) NO_TINT else index)
                    },
                contentAlignment = Alignment.Center
            ) {
                if (picked) {
                    Canvas(modifier = Modifier.size(12.dp)) {
                        val stroke = 1.8.dp.toPx()
                        drawLine(
                            color = checkColor,
                            start = Offset(size.width * 0.16f, size.height * 0.54f),
                            end = Offset(size.width * 0.42f, size.height * 0.78f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = checkColor,
                            start = Offset(size.width * 0.42f, size.height * 0.78f),
                            end = Offset(size.width * 0.84f, size.height * 0.24f),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }

    if (hasCustomLook) {
        Spacer(Modifier.height(Space.xs))
        IknaTextButton(
            label = S.t("look.006"),
            color = muted,
            horizontalPadding = 0.dp,
            onClick = { onChange("", NO_TINT) }
        )
    }

    Spacer(Modifier.height(Space.md))
}
