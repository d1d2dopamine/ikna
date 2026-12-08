package dev.ikna.desktop

import androidx.compose.ui.graphics.toArgb
import dev.ikna.ui.theme.IknaPalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIconRendererTest {

    @Test
    fun rendersAllIconSizesWithPaletteColours() {
        for (spec in IknaPalettes) {
            val images = renderDesktopWindowIconImages(spec.dark)
            assertEquals(listOf(16, 24, 32, 48, 64, 128, 256), images.map { it.width })
            val large = images.last()
            assertEquals(256, large.height)
            // Outer corner stays transparent for rounded squircle silhouette.
            assertEquals(0, (large.getRGB(0, 0) ushr 24) and 0xFF)
            // Check that the rendered bitmap contains the palette background, ink, and accent.
            val pixels = HashSet<Int>()
            for (y in 0 until large.height step 4) {
                for (x in 0 until large.width step 4) {
                    pixels.add(large.getRGB(x, y))
                }
            }
            assertTrue("Missing background for ${spec.id}", spec.dark.background.toArgb() in pixels)
            assertTrue("Missing ink for ${spec.id}", spec.dark.ink.toArgb() in pixels)
            assertTrue("Missing accent for ${spec.id}", spec.dark.accent.toArgb() in pixels)
        }
    }
}
