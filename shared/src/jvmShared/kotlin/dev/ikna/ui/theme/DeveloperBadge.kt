package dev.ikna.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.ikna.ui.text.S

/** Quiet tonal status tag shown in Settings when the developer profile is active. */
@Composable
fun IknaDeveloperBadge(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = iknaCompactShape()
    Row(
        modifier = modifier
            .clip(shape)
            .background(colors.primary.copy(alpha = 0.14f), shape)
            .border(1.dp, colors.primary.copy(alpha = 0.34f), shape)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(iknaKnobShape())
                .background(colors.primary)
        )
        Text(
            text = S.t("dev.001"),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.primary
        )
    }
}
