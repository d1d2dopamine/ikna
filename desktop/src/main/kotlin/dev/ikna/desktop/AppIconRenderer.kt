package dev.ikna.desktop

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import dev.ikna.ui.settings.IKNA_APP_ICON_CELLS
import dev.ikna.ui.settings.IKNA_APP_ICON_HIGHLIGHTS
import dev.ikna.ui.theme.IknaPalette
import java.awt.RenderingHints
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import kotlin.math.roundToInt

private val DESKTOP_ICON_SIZES = listOf(16, 24, 32, 48, 64, 128, 256)

/**
 * Renders ikna's rounded pixel app icon in the exact colours of [palette] for the
 * desktop window title bar, taskbar, and Alt-Tab switcher.
 */
fun renderDesktopAppIcon(palette: IknaPalette, sizePx: Int): BufferedImage {
    val size = sizePx.coerceAtLeast(16)
    val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g = image.createGraphics()
    try {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)

        val arc = size * 0.44
        g.color = palette.background.toAwtColor()
        g.fill(RoundRectangle2D.Double(0.0, 0.0, size.toDouble(), size.toDouble(), arc, arc))

        // Disable AA for pixel-grid cells so edges remain razor-sharp at 16–32 px taskbar sizes.
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF)
        val pad = size * 0.21
        val cell = minOf((size - pad * 2.0) / 6.0, (size - pad * 2.0) / 7.0)
        val ox = (size - cell * 6.0) / 2.0
        val oy = (size - cell * 7.0) / 2.0

        val inkColor = palette.ink.toAwtColor()
        val accentColor = palette.accent.toAwtColor()

        IKNA_APP_ICON_CELLS.forEach { (col, row) ->
            g.color = if ((col to row) in IKNA_APP_ICON_HIGHLIGHTS) accentColor else inkColor
            val x0 = (ox + col * cell).roundToInt()
            val y0 = (oy + row * cell).roundToInt()
            val x1 = (ox + (col + 1) * cell).roundToInt()
            val y1 = (oy + (row + 1) * cell).roundToInt()
            g.fillRect(x0, y0, (x1 - x0).coerceAtLeast(1), (y1 - y0).coerceAtLeast(1))
        }
    } finally {
        g.dispose()
    }
    return image
}

fun renderDesktopWindowIconImages(palette: IknaPalette): List<BufferedImage> =
    DESKTOP_ICON_SIZES.map { size -> renderDesktopAppIcon(palette, size) }

fun renderDesktopWindowIconPainter(palette: IknaPalette): Painter =
    BitmapPainter(renderDesktopAppIcon(palette, 256).toComposeImageBitmap())

private fun Color.toAwtColor(): java.awt.Color = java.awt.Color(toArgb(), true)
