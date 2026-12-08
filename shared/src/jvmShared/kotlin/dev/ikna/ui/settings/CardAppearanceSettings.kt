package dev.ikna.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.ikna.data.prefs.CardFontScale
import dev.ikna.data.prefs.CardSurfaceStyle
import dev.ikna.data.prefs.CardTextAlign
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.IknaSegmentedControl
import dev.ikna.ui.theme.Space

/**
 * Shared study-card appearance controls rendered on both Android and Desktop
 * inside the Look section of Settings.
 */
@Composable
fun IknaCardAppearanceSettings(
    surfaceStyle: CardSurfaceStyle,
    textAlign: CardTextAlign,
    fontScale: CardFontScale,
    minimalChrome: Boolean,
    onSurfaceStyle: (CardSurfaceStyle) -> Unit,
    onTextAlign: (CardTextAlign) -> Unit,
    onFontScale: (CardFontScale) -> Unit,
    onMinimalChrome: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        Text(
            text = S.t("card.look_surface"),
            style = MaterialTheme.typography.labelMedium,
            color = muted
        )
        IknaSegmentedControl(
            options = listOf(
                CardSurfaceStyle.QUIET to S.t("card.look_quiet"),
                CardSurfaceStyle.PAPER to S.t("card.look_paper"),
                CardSurfaceStyle.EDITORIAL to S.t("card.look_editorial")
            ),
            selected = surfaceStyle,
            onSelect = onSurfaceStyle,
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
        )

        Spacer(Modifier.height(2.dp))
        Text(
            text = S.t("card.look_align"),
            style = MaterialTheme.typography.labelMedium,
            color = muted
        )
        IknaSegmentedControl(
            options = listOf(
                CardTextAlign.START to S.t("card.look_align_start"),
                CardTextAlign.CENTER to S.t("card.look_align_center")
            ),
            selected = textAlign,
            onSelect = onTextAlign,
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()
        )

        Spacer(Modifier.height(2.dp))
        Text(
            text = S.t("card.look_size"),
            style = MaterialTheme.typography.labelMedium,
            color = muted
        )
        IknaSegmentedControl(
            options = listOf(
                CardFontScale.COMPACT to S.t("card.look_size_compact"),
                CardFontScale.NORMAL to S.t("card.look_size_normal"),
                CardFontScale.LARGE to S.t("card.look_size_large")
            ),
            selected = fontScale,
            onSelect = onFontScale,
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
        )

        Spacer(Modifier.height(2.dp))
        IknaSettingsToggleRow(
            title = S.t("card.look_minimal"),
            subtitle = null,
            checked = minimalChrome,
            onCheckedChange = onMinimalChrome
        )
    }
}
