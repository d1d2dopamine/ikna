package dev.ikna.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.ikna.ui.theme.DarkPalette
import dev.ikna.ui.theme.GreyPalette
import dev.ikna.ui.theme.IknaTheme
import dev.ikna.ui.theme.paletteSpec
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import org.jetbrains.skia.Bitmap

@OptIn(ExperimentalComposeUiApi::class)
class SettingsPaletteTest {
    @Test
    fun mobileTabsFollowTheCurrentThemeFrameWithoutASecondColourTween() {
        val target = mutableStateOf(DarkPalette)
        val options = listOf("load" to "set.091", "look" to "set.092")
        val scene = ImageComposeScene(320, 128, coroutineContext = Dispatchers.Unconfined) {
            IknaTheme(palette = target.value) {
                Column {
                    // Same controls and theme. The second row reads each colour immediately.
                    for (motion in listOf(true, false)) {
                        Box(Modifier.size(320.dp, 64.dp)) {
                            IknaSettingsCategoryTabs(
                                categories = options,
                                selectedId = "look",
                                animations = motion,
                                onSelect = {},
                                paletteTarget = target.value
                            )
                        }
                    }
                }
            }
        }
        try {
            var frame = 0L
            fun render() = scene.render(frame++ * 16_666_667L)
            repeat(8) { render().close() }
            val light = GreyPalette.copy(background = Color.White, ink = Color.Black)
            for (p in listOf(GreyPalette, paletteSpec("ink").dark, light, DarkPalette)) {
                target.value = p
                Snapshot.sendApplyNotifications()
                repeat(6) {
                    render().use { image ->
                        Bitmap().use { bitmap ->
                            check(bitmap.allocPixels(image.imageInfo))
                            check(image.readPixels(bitmap))
                            val pixels = checkNotNull(bitmap.readPixels())
                            val split = pixels.size / 2
                            assertTrue(
                                pixels.copyOfRange(0, split).contentEquals(pixels.copyOfRange(split, pixels.size)),
                                "mismatched tab at frame $frame"
                            )
                        }
                    }
                }
            }
        } finally {
            scene.close()
        }
    }
}
