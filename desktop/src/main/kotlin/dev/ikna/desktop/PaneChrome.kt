package dev.ikna.desktop
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.*
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp

import dev.ikna.data.prefs.DeckBackground

internal val LocalDesktopDeckBackground = staticCompositionLocalOf { DeckBackground.TONAL }

@Composable
fun DesktopPaneFrame(title: String, onBack: () -> Unit,
    titleStyle: TextStyle = MaterialTheme.typography.headlineSmall,
    icon: IknaGlyph? = null,
    backdropIntensity: Float = 0.72f,
    content: @Composable ColumnScope.() -> Unit) {
    val unifiedFooter = LocalIknaUnifiedFooter.current
    val topChromeInset = LocalDesktopTitleBarInset.current
    val deckBackground = LocalDesktopDeckBackground.current
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).clipToBounds()) {
        if (deckBackground == DeckBackground.EMBLEM) {
            IknaBrandPatternBackdrop(intensity = backdropIntensity)
        } else {
            IknaHomeBackdrop(deckBackground)
        }
        Column(Modifier.fillMaxSize().padding(top = topChromeInset, bottom = if (unifiedFooter) 0.dp else BarHeight)) {
            Row(Modifier.fillMaxWidth().height(BarHeight).padding(horizontal = 40.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (icon != null) {
                    IknaGlyphIcon(
                        glyph = icon,
                        color = MaterialTheme.colorScheme.primary,
                        size = 20.dp
                    )
                }
                Text(
                    text = title,
                    style = titleStyle,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Column(Modifier.weight(1f).fillMaxWidth(), content = content)
        }
        if (!unifiedFooter) {
            IknaBottomBar(Modifier.align(Alignment.BottomCenter)) {
                IknaIconButton(IknaGlyph.BACK, onClick = onBack, label = S.t("a11y.001"))
            }
        }
    }
}

@Composable
fun DesktopScrollablePane(title: String, onBack: () -> Unit,
    titleStyle: TextStyle = MaterialTheme.typography.headlineSmall,
    readingWidth: Dp = 760.dp,
    icon: IknaGlyph? = null,
    backdropIntensity: Float = 0.72f,
    content: @Composable ColumnScope.() -> Unit) {
    DesktopPaneFrame(title, onBack, titleStyle, icon = icon, backdropIntensity = backdropIntensity) {
        val scrollState = rememberScrollState()
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(scrollState).padding(horizontal = 40.dp)) {
                Spacer(Modifier.height(Space.md))
                // The reading measure centres in the pane instead of hugging the
                // deck list: on a wide window the empty side is intentional space.
                Column(Modifier.widthIn(max = readingWidth).fillMaxWidth().align(Alignment.CenterHorizontally), content = content)
                Spacer(Modifier.height(Space.xxl))
            }
            IknaScrollToTopButton(
                scrollState = scrollState,
                modifier = Modifier.align(Alignment.BottomEnd).padding(Space.lg)
            )
        }
    }
}

/** The same frame/reading measure as DesktopScrollablePane, with one bounded lazy viewport. */
@Composable
fun DesktopLazyPane(title: String, onBack: () -> Unit,
    titleStyle: TextStyle = MaterialTheme.typography.headlineSmall,
    readingWidth: Dp = 760.dp,
    icon: IknaGlyph? = null,
    content: LazyListScope.() -> Unit) {
    DesktopPaneFrame(title, onBack, titleStyle, icon = icon) {
        val listState = rememberLazyListState()
        Box(Modifier.fillMaxSize().padding(horizontal = 40.dp)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = readingWidth).fillMaxWidth().fillMaxHeight()
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(top = Space.md, bottom = Space.xxl),
                content = content
            )
            IknaScrollToTopButton(
                listState = listState,
                modifier = Modifier.align(Alignment.BottomEnd).padding(vertical = Space.lg)
            )
        }
    }
}
