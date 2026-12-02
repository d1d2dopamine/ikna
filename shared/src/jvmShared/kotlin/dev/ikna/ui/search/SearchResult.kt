package dev.ikna.ui.search
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import dev.ikna.data.catalog.catalogMeaning
import dev.ikna.data.db.ChunkSearchRow
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.*

@Composable
fun IknaSearchResult(
    row: ChunkSearchRow,
    onOpenDeck: () -> Unit,
    onSource: (String) -> Unit
) {
    val meaning = catalogMeaning(row.translation)
    val colors = MaterialTheme.colorScheme
    val controlColors = LocalIknaControlColors.current
    val motionEnabled = LocalIknaMotionEnabled.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val hoverFill by animateColorAsState(
        targetValue = controlColors.hover.copy(alpha = if (hovered) 0.36f else 0f),
        animationSpec = if (motionEnabled) tween(
            durationMillis = Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "search-result-hover"
    )
    val shape = iknaControlShape()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(hoverFill, shape)
            .hoverable(interaction)
            .padding(horizontal = Space.sm, vertical = Space.sm)
    ) {
        Text(
            text = row.text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = colors.onBackground
        )
        Spacer(Modifier.height(Space.xs))
        Text(
            text = row.contextSentence,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onBackground
        )
        Spacer(Modifier.height(Space.xs))
        Text(
            text = meaning.text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )
        meaning.tatoebaId?.let { id ->
            Spacer(Modifier.height(Space.xs))
            val linkInteraction = remember(id) { MutableInteractionSource() }
            Text(
                text = S.t("src.001") + "Tatoeba #" + id,
                style = MaterialTheme.typography.labelMedium,
                color = colors.primary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .iknaPointerHand()
                    .clickable(
                        interactionSource = linkInteraction,
                        indication = null,
                        onClick = { onSource(id) }
                    )
            )
        }
        Spacer(Modifier.height(Space.xs))
        IknaTextButton(
            label = S.t("search.010") + row.packTitle,
            onClick = onOpenDeck,
            color = colors.onSurfaceVariant,
            horizontalPadding = 0.dp
        )
    }
}
