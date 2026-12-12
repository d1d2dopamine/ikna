package dev.ikna.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.Dispatchers
import org.jetbrains.skia.Bitmap

@OptIn(ExperimentalComposeUiApi::class)
class PaletteBackdropTest {
    @Test
    fun switchingColoursMatchesAFreshTileEvenWithTranslucentInk() {
        val translucent = IknaPalette(
            Color(0x80122234), Color(0xFFCBCBCB), Color(0xFFA8A8A8), Color(0xFF48ACE0)
        )
        val palettes = listOf(DarkPalette, GreyPalette, translucent, DarkPalette, translucent, GreyPalette)
        val frames = render(palettes)
        assertFalse(frames[0].contentEquals(frames[1]))
        for ((index, palette) in palettes.withIndex()) {
            assertContentEquals(render(listOf(palette)).single(), frames[index], "stale tile at step $index")
        }
    }

    private fun render(palettes: List<IknaPalette>): List<ByteArray> {
        val selected = mutableStateOf(palettes.first())
        val scene = ImageComposeScene(180, 268, density = Density(1.25f), coroutineContext = Dispatchers.Unconfined) {
            val p = selected.value
            MaterialTheme(colorScheme = darkColorScheme(background = p.background, onSurface = p.ink, primary = p.accent)) {
                IknaBrandPatternBackdrop(animated = false, intensity = 0.65f)
            }
        }
        try {
            return palettes.mapIndexed { index, p ->
                selected.value = p
                Snapshot.sendApplyNotifications()
                scene.render(index * 16_666_667L).use { image ->
                    Bitmap().use { pixels ->
                        check(pixels.allocPixels(image.imageInfo))
                        check(image.readPixels(pixels))
                        checkNotNull(pixels.readPixels())
                    }
                }
            }
        } finally {
            scene.close()
        }
    }
}
