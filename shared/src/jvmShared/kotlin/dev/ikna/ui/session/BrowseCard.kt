package dev.ikna.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.ikna.data.prefs.CardFontScale
import dev.ikna.data.prefs.CardSurfaceStyle
import dev.ikna.data.prefs.CardTextAlign
import dev.ikna.data.prefs.DeckLook
import dev.ikna.data.repo.DeckSummary
import dev.ikna.domain.session.SessionCard
import dev.ikna.ui.decks.IknaDeckMark
import dev.ikna.ui.theme.Space
import dev.ikna.ui.theme.SignalFramePlacement
import dev.ikna.ui.theme.deckTintColor
import dev.ikna.ui.theme.iknaCardShape
import dev.ikna.ui.theme.iknaControlShape
import dev.ikna.ui.theme.iknaFrameRadius
import dev.ikna.ui.theme.iknaPointerHand
import dev.ikna.ui.theme.iknaSignalFrame
import dev.ikna.ui.text.S

/**
 * One item in the passive Browse feed.
 *
 * Browse deliberately does not imitate the review session. The complete item is
 * visible at once: source-language context, pronunciation when available,
 * meaning, and provenance. Moving to another item is ordinary vertical scroll;
 * there is no reveal gesture, rating rail, or horizontal swipe contract here.
 */
@Composable
fun BrowseFeedCard(
    card: SessionCard,
    transcription: String?,
    sourceLabel: String?,
    onSource: (() -> Unit)?,
    modifier: Modifier = Modifier,
    deck: DeckSummary? = null,
    look: DeckLook = DeckLook(),
    surfaceStyle: CardSurfaceStyle = CardSurfaceStyle.QUIET,
    textAlign: CardTextAlign = CardTextAlign.START,
    fontScale: CardFontScale = CardFontScale.NORMAL
) {
    val colors = MaterialTheme.colorScheme
    val accent = deckTintColor(look.tint, colors.primary)
    val surface = when (surfaceStyle) {
        CardSurfaceStyle.QUIET -> lerp(colors.background, colors.surfaceVariant, 0.24f)
        CardSurfaceStyle.PAPER -> lerp(colors.background, colors.surfaceVariant, 0.56f)
        CardSurfaceStyle.EDITORIAL -> Color.Transparent
    }
    val borderModifier = when (surfaceStyle) {
        CardSurfaceStyle.QUIET -> Modifier.border(Space.hair, colors.outlineVariant.copy(alpha = 0.45f), iknaCardShape())
        CardSurfaceStyle.PAPER -> Modifier.border(1.dp, colors.outline.copy(alpha = 0.62f), iknaCardShape())
        CardSurfaceStyle.EDITORIAL -> Modifier.border(Space.hair, colors.outlineVariant.copy(alpha = 0.22f), iknaCardShape())
    }
    val centered = textAlign == CardTextAlign.CENTER
    val contentAlign = if (centered) TextAlign.Center else TextAlign.Start
    val scaleFactor = cardFontScaleFactor(fontScale)
    val cardShape = iknaCardShape()
    val innerShape = iknaControlShape()
    val sourceInteraction = remember { MutableInteractionSource() }
    val sourceFocused by sourceInteraction.collectIsFocusedAsState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(surface, cardShape)
            .then(borderModifier)
            .padding(horizontal = Space.lg, vertical = Space.lg),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        if (deck != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (centered) Arrangement.spacedBy(Space.sm, Alignment.CenterHorizontally) else Arrangement.spacedBy(Space.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IknaDeckMark(deck = deck, owes = false, look = look, compact = true)
                Text(
                    text = deck.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(Space.md))
        }
        Text(
            text = browseMarked(card.prompt, card.promptTarget, accent),
            style = scaledTextStyle(browsePromptStyle(card.prompt), scaleFactor),
            textAlign = contentAlign,
            color = colors.onBackground,
            modifier = Modifier.fillMaxWidth()
        )

        if (!transcription.isNullOrBlank()) {
            Spacer(Modifier.height(Space.sm))
            Text(
                text = transcription,
                style = scaledTextStyle(MaterialTheme.typography.bodyMedium, scaleFactor),
                textAlign = contentAlign,
                color = colors.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(Space.md))
        Text(
            text = card.answer,
            style = scaledTextStyle(MaterialTheme.typography.headlineSmall, scaleFactor),
            textAlign = contentAlign,
            color = colors.onBackground,
            modifier = Modifier
                .fillMaxWidth()
                .clip(innerShape)
                .background(accent.copy(alpha = 0.07f), innerShape)
                .padding(horizontal = Space.md, vertical = Space.md)
        )

        if (!sourceLabel.isNullOrBlank() && onSource != null) {
            Spacer(Modifier.height(Space.sm))
            Text(
                text = sourceLabel,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .border(
                        Space.hair,
                        if (sourceFocused) accent else Color.Transparent,
                        iknaControlShape()
                    )
                    .hoverable(sourceInteraction)
                    .iknaPointerHand()
                    .iknaSignalFrame(
                        sourceInteraction,
                        cornerRadius = iknaFrameRadius(rounded = 10.dp, angular = 6.dp),
                        placement = SignalFramePlacement.Outer
                    )
                    .clickable(
                        interactionSource = sourceInteraction,
                        indication = null,
                        onClickLabel = S.t("a11y.017"),
                        onClick = onSource
                    )
                    .padding(horizontal = Space.xs, vertical = Space.xs)
            )
        }
    }
}

@Composable
private fun browsePromptStyle(prompt: String): TextStyle = when {
    prompt.length <= 42 -> MaterialTheme.typography.headlineMedium
    else -> MaterialTheme.typography.titleLarge
}

/** Same target mark as the review card, but in the compact reading layout. */
private fun browseMarked(text: String, target: IntRange?, color: Color): AnnotatedString {
    if (target == null) return AnnotatedString(text)
    val start = target.first.coerceIn(0, text.length)
    val end = (target.last + 1).coerceIn(start, text.length)
    if (end <= start) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        addStyle(
            SpanStyle(color = color, textDecoration = TextDecoration.Underline),
            start,
            end
        )
    }
}
