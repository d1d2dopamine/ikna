package dev.ikna.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Quiet containers are not text ink. In particular, dark-mode buttons must not
 * turn into near-white rectangles. These roles keep the palette's hue, with
 * contrast reserved for letters, thin boundaries and the small moving thumb.
 * No extra preference and no platform-specific palette are needed.
 */
data class IknaControlColors(
    val fill: Color,
    val hover: Color,
    val pressed: Color,
    val idle: Color,
    val label: Color,
    val quietLabel: Color,
    val outline: Color,
    val mark: Color,
    val primaryFill: Color = fill,
    val primaryHover: Color = hover,
    val primaryPressed: Color = pressed,
    val primaryLabel: Color = label
)

val LocalIknaControlColors = staticCompositionLocalOf { controlColors(DarkPalette) }

internal const val CONTROL_FILL_DARK = 0.12f
internal const val CONTROL_FILL_LIGHT = 0.06f
internal const val CONTROL_HOVER_DARK = 0.15f
internal const val CONTROL_HOVER_LIGHT = 0.08f
internal const val CONTROL_PRESS_DARK = 0.18f
internal const val CONTROL_PRESS_LIGHT = 0.10f
internal const val CONTROL_IDLE_MIX = 0.035f
private const val MARK_CONTRAST = 3.15
private const val QUIET_TEXT_CONTRAST = 4.6

/** Called once per palette by IknaTheme; not once per frame or per control. */
fun controlColors(p: IknaPalette): IknaControlColors {
    val fill = readableFill(p, p.accent, if (p.light) CONTROL_FILL_LIGHT else CONTROL_FILL_DARK)
    val hover = readableFill(p, p.accent, if (p.light) CONTROL_HOVER_LIGHT else CONTROL_HOVER_DARK)
    val pressed = readableFill(p, p.accent, if (p.light) CONTROL_PRESS_LIGHT else CONTROL_PRESS_DARK)
    val idle = readableFill(p, p.ink, CONTROL_IDLE_MIX)
    val surfaces = listOf(p.background, fill, hover, pressed, idle)
    val basePrimaryFill = primarySurface(p, 0.84f)
    val basePrimaryHover = primarySurface(p, 0.92f)
    val basePrimaryPressed = primarySurface(p, 0.74f)
    val primaryLabel = primaryInkFor(p, listOf(basePrimaryFill, basePrimaryHover, basePrimaryPressed))
    val primaryNudgeTarget = if (relativeLuminance(primaryLabel) >= 0.25) Color.Black else Color.White
    val primaryFill = ensurePrimaryReadable(basePrimaryFill, primaryLabel, primaryNudgeTarget)
    val primaryHover = ensurePrimaryReadable(basePrimaryHover, primaryLabel, primaryNudgeTarget)
    val primaryPressed = ensurePrimaryReadable(basePrimaryPressed, primaryLabel, primaryNudgeTarget)
    return IknaControlColors(
        fill = fill,
        hover = hover,
        pressed = pressed,
        idle = idle,
        label = p.ink,
        quietLabel = quietMark(p.muted, p.ink, surfaces, QUIET_TEXT_CONTRAST),
        outline = quietMark(p.muted, p.ink, surfaces, MARK_CONTRAST),
        mark = quietMark(p.accent, p.ink, surfaces, MARK_CONTRAST),
        primaryFill = primaryFill,
        primaryHover = primaryHover,
        primaryPressed = primaryPressed,
        primaryLabel = primaryLabel
    )
}

/** Rich primary button fill softened against background so near-white accents stay calm instead of blinding bricks. */
private fun primarySurface(p: IknaPalette, strength: Float): Color {
    val accentLuma = relativeLuminance(p.accent)
    val capped = when {
        !p.light && accentLuma > 0.72 -> (strength * 0.72f).coerceIn(0.48f, 0.70f)
        !p.light && accentLuma > 0.45 -> (strength * 0.84f).coerceIn(0.62f, 0.82f)
        else -> strength
    }
    return blend(p.background, p.accent, capped)
}

/** Highest-contrast readable ink over the solid primary fill states. */
private fun primaryInkFor(p: IknaPalette, surfaces: List<Color>): Color {
    val candidates = listOf(p.background, p.ink, Color(0xFF0A0C0E), Color(0xFFF8F9FA))
    return candidates.maxByOrNull { candidate ->
        surfaces.minOf { surface -> contrastRatio(candidate, surface) }
    } ?: p.background
}

/** Gently nudges mid-luminance primary fills (e.g. warm amber/ember) to guarantee >= 4.5:1 contrast. */
private fun ensurePrimaryReadable(surface: Color, label: Color, nudgeTarget: Color): Color {
    val minimum = MIN_READABLE_CONTRAST + 0.05
    if (contrastRatio(label, surface) >= minimum) return surface
    var low = 0f
    var high = 1f
    repeat(20) {
        val mid = (low + high) / 2f
        if (contrastRatio(label, blend(surface, nudgeTarget, mid)) >= minimum) {
            high = mid
        } else {
            low = mid
        }
    }
    return blend(surface, nudgeTarget, high)
}

/** A valid custom ink/background pair must stay readable on the derived fill. */
private fun readableFill(p: IknaPalette, tint: Color, amount: Float): Color {
    val desired = blend(p.background, tint, amount)
    if (contrastRatio(p.ink, desired) >= MIN_READABLE_CONTRAST) return desired
    var low = 0f
    var high = amount
    repeat(20) {
        val mid = (low + high) / 2f
        if (contrastRatio(p.ink, blend(p.background, tint, mid)) >= MIN_READABLE_CONTRAST) {
            low = mid
        } else high = mid
    }
    return blend(p.background, tint, low)
}

/**
 * The least bright/dark mark that clears every interactive surface. Prefer the
 * authored hue, then ink. Black/white are calculation endpoints for an invalid
 * custom pair, never the normal fill of a button, chip or switch.
 */
private fun quietMark(preferred: Color, ink: Color, surfaces: List<Color>, minimum: Double): Color {
    fun clears(color: Color): Boolean = surfaces.all { contrastRatio(color, it) >= minimum }
    val target = when {
        clears(preferred) -> preferred
        clears(ink) -> ink
        else -> listOf(ink, Color.Black, Color.White).maxByOrNull { color ->
            surfaces.minOf { contrastRatio(color, it) }
        } ?: ink
    }
    if (!clears(target)) return target
    var low = 0f
    var high = 1f
    repeat(20) {
        val mid = (low + high) / 2f
        if (clears(blend(surfaces.first(), target, mid))) high = mid else low = mid
    }
    return blend(surfaces.first(), target, high)
}

/** Explicit sRGB-channel mixing; the offline audit uses the same arithmetic. */
private fun blend(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f
)
