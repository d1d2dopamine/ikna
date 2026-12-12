package dev.ikna.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import dev.ikna.data.prefs.IknaAppearanceVariant
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlin.math.floor

/*
 * The parts Material would otherwise decide for us.
 *
 * Everything here is a rectangle drawn by hand: no elevation, no ripple shapes,
 * no icon library. Two reasons. Flat right angles are the look, and a geometric
 * glyph drawn in ten lines of Canvas never looks like a placeholder the way a
 * character from a font does.
 *
 * Why this file has to cover buttons, switches, chips and dialogs as well:
 * a Material 3 component does not take its shape from MaterialTheme.shapes. It
 * reads its own token, and for every button, switch and chip that token is
 * CornerFull, which is hardcoded to CircleShape. Setting a square shape scheme
 * in the theme therefore does nothing to them. One stock Button left on a screen
 * is enough to make the app look like two apps stitched together, which is
 * exactly what it looked like. Nothing below can round itself behind our back.
 *
 * Nothing here reads a colour constant either. Every value comes from the
 * scheme, which is what lets a user-defined palette reach the switches and the
 * rules instead of stopping at the text.
 */

/**
 * Marks and controls. Primitives on purpose — they read as a set instead of as
 * clip-art, and a pulled-in icon font would bring Material's rounded geometry
 * back through the side door.
 */
enum class IknaGlyph {
    SPARK, BROWSE, BARS, PROFILE, SLIDERS, GEAR, PLUS, BACK, FORWARD, ARROW_UP, SOUND, DOTS, SEARCH, DECK_PANEL, SUPPORT,
    UNDO, CLOSE, CHECK, PALETTE, GLOBE, FONT, KEYBOARD, BELL, UPDATE, DATA, ADVANCED, LOCAL, PRIVACY, MEMORY
}

@Composable
fun IknaGlyphIcon(
    glyph: IknaGlyph,
    color: Color,
    size: Dp = 24.dp,
    /**
     * What a screen reader should call this mark. Null means decorative: the
     * glyph sits next to text that already says the same thing, and announcing
     * it twice is worse than not announcing it at all.
     */
    label: String? = null
) {
    // A hand-drawn Canvas has no text in it, so without this a screen reader
    // finds nothing to say and skips the control entirely. Every mark in this
    // app is drawn, which is why silence here means a silent interface.
    val described = if (label == null) {
        Modifier
    } else {
        Modifier.semantics { contentDescription = label }
    }

    // The rounded appearance variant softens every mark: square cells gain
    // a proportional corner radius and open strokes gain round caps. The
    // angular system draws the same geometry with hard corners.
    val roundMarks = LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED
    val lineCap = if (roundMarks) StrokeCap.Round else StrokeCap.Butt

    Canvas(modifier = Modifier.size(size).then(described)) {
        val s = this.size.minDimension
        val markCorner = CornerRadius(if (roundMarks) s * 0.16f else 0f)
        when (glyph) {
            // The app mark: same spark as the launcher icon.
            IknaGlyph.SPARK -> {
                val path = Path().apply {
                    moveTo(s * 0.5f, 0f)
                    quadraticTo(s * 0.57f, s * 0.43f, s, s * 0.5f)
                    quadraticTo(s * 0.57f, s * 0.57f, s * 0.5f, s)
                    quadraticTo(s * 0.43f, s * 0.57f, 0f, s * 0.5f)
                    quadraticTo(s * 0.43f, s * 0.43f, s * 0.5f, 0f)
                    close()
                }
                drawPath(path, color)
            }
            // Browse: three left-aligned lines of text. At the 18dp size used
            // beside a deck they are approximately 14 / 11 / 8dp long, with
            // the same geometry and optical weight as the other marks.
            IknaGlyph.BROWSE -> {
                val h = s * 0.10f
                val x = s * 0.11f
                listOf(
                    s * 0.17f to s * 0.78f,
                    s * 0.45f to s * 0.61f,
                    s * 0.73f to s * 0.44f
                ).forEach { (y, width) ->
                    drawRoundRect(color, Offset(x, y), Size(width, h), markCorner)
                }
            }
            // Progress: bars of different heights, never a rising curve.
            IknaGlyph.BARS -> {
                val w = s * 0.22f
                val gap = (s - w * 3) / 2f
                listOf(0.45f, 0.75f, 1f).forEachIndexed { i, k ->
                    val barHeight = s * k
                    drawRoundRect(
                        color,
                        Offset(i * (w + gap), s - barHeight),
                        Size(w, barHeight),
                        markCorner
                    )
                }
            }
            // Local learner profile: clean geometric head and shoulders outline.
            IknaGlyph.PROFILE -> {
                val stroke = s * 0.11f
                if (roundMarks) {
                    drawCircle(
                        color = color,
                        radius = s * 0.19f,
                        center = Offset(s * 0.5f, s * 0.30f),
                        style = Stroke(width = stroke)
                    )
                    val shoulders = Path().apply {
                        moveTo(s * 0.16f, s * 0.87f)
                        quadraticTo(s * 0.16f, s * 0.58f, s * 0.50f, s * 0.58f)
                        quadraticTo(s * 0.84f, s * 0.58f, s * 0.84f, s * 0.87f)
                    }
                    drawPath(shoulders, color, style = Stroke(width = stroke, cap = lineCap))
                } else {
                    val head = s * 0.34f
                    drawRect(
                        color = color,
                        topLeft = Offset((s - head) / 2f, s * 0.13f),
                        size = Size(head, head),
                        style = Stroke(width = stroke, join = StrokeJoin.Miter)
                    )
                    val shoulders = Path().apply {
                        moveTo(s * 0.16f, s * 0.87f)
                        lineTo(s * 0.16f, s * 0.64f)
                        lineTo(s * 0.30f, s * 0.57f)
                        lineTo(s * 0.70f, s * 0.57f)
                        lineTo(s * 0.84f, s * 0.64f)
                        lineTo(s * 0.84f, s * 0.87f)
                    }
                    drawPath(shoulders, color, style = Stroke(width = stroke, cap = StrokeCap.Butt, join = StrokeJoin.Miter))
                }
            }
            // Two rules with a knob each. Kept for anywhere that means
            // "adjust" rather than "settings".
            IknaGlyph.SLIDERS -> {
                val line = s * 0.1f
                val knob = s * 0.3f
                drawRoundRect(color, Offset(0f, s * 0.22f), Size(s, line), markCorner)
                drawRoundRect(color, Offset(s * 0.58f, s * 0.22f - knob * 0.35f), Size(knob, knob), markCorner)
                drawRoundRect(color, Offset(0f, s * 0.68f), Size(s, line), markCorner)
                drawRoundRect(color, Offset(s * 0.12f, s * 0.68f - knob * 0.35f), Size(knob, knob), markCorner)
            }
            // Settings: a cog with square teeth, because a round one would be the
            // only circle in the app.
            IknaGlyph.GEAR -> {
                val tooth = s * 0.17f
                val span = s * 0.2f
                val mid = (s - span) / 2f
                drawRoundRect(color, Offset(mid, 0f), Size(span, tooth), markCorner)
                drawRoundRect(color, Offset(mid, s - tooth), Size(span, tooth), markCorner)
                drawRoundRect(color, Offset(0f, mid), Size(tooth, span), markCorner)
                drawRoundRect(color, Offset(s - tooth, mid), Size(tooth, span), markCorner)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(s * 0.19f, s * 0.19f),
                    size = Size(s * 0.62f, s * 0.62f),
                    cornerRadius = markCorner,
                    style = Stroke(width = s * 0.13f)
                )
            }
            // Add.
            IknaGlyph.PLUS -> {
                val bar = s * 0.14f
                val mid = (s - bar) / 2f
                drawRoundRect(color, Offset(mid, 0f), Size(bar, s), markCorner)
                drawRoundRect(color, Offset(0f, mid), Size(s, bar), markCorner)
            }
            // Speech. Angular on purpose — a rounded speaker would be the only
            // curve in the app.
            IknaGlyph.SOUND -> {
                val cone = Path().apply {
                    moveTo(s * 0.04f, s * 0.36f)
                    lineTo(s * 0.24f, s * 0.36f)
                    lineTo(s * 0.46f, s * 0.12f)
                    lineTo(s * 0.46f, s * 0.88f)
                    lineTo(s * 0.24f, s * 0.64f)
                    lineTo(s * 0.04f, s * 0.64f)
                    close()
                }
                drawPath(cone, color)
                drawRoundRect(color, Offset(s * 0.60f, s * 0.34f), Size(s * 0.09f, s * 0.32f), markCorner)
                drawRoundRect(color, Offset(s * 0.78f, s * 0.22f), Size(s * 0.09f, s * 0.56f), markCorner)
            }
            // Everything done to one deck rarely. Three marks in a column is
            // the one shape a phone reader takes as "more about this row"
            // without a word beside it, which is why it is not a gear: a gear
            // in a list row reads as the settings of the app, not of the row.
            IknaGlyph.DOTS -> {
                val d = s * 0.16f
                val x = (s - d) / 2f
                drawRoundRect(color, Offset(x, s * 0.10f), Size(d, d), markCorner)
                drawRoundRect(color, Offset(x, (s - d) / 2f), Size(d, d), markCorner)
                drawRoundRect(color, Offset(x, s * 0.90f - d), Size(d, d), markCorner)
            }
            // Search: a lens kept in the same right-angle vocabulary
            // as the other marks rather than importing one rounded icon.
            IknaGlyph.SEARCH -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(s * 0.08f, s * 0.08f),
                    size = Size(s * 0.58f, s * 0.58f),
                    cornerRadius = markCorner,
                    style = Stroke(width = s * 0.11f, cap = lineCap)
                )
                drawLine(
                    color,
                    Offset(s * 0.62f, s * 0.62f),
                    Offset(s * 0.96f, s * 0.96f),
                    strokeWidth = s * 0.13f,
                    cap = lineCap
                )
            }
            IknaGlyph.SUPPORT -> {
                val stroke = s * 0.10f
                val inset = s * 0.10f
                val frame = s - inset * 2f
                val frameCorner = CornerRadius(if (roundMarks) frame * 0.48f else 0f)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(inset, inset),
                    size = Size(frame, frame),
                    cornerRadius = frameCorner,
                    style = Stroke(width = stroke)
                )
                val dot = s * 0.12f
                drawRoundRect(
                    color = color,
                    topLeft = Offset((s - dot) / 2f, s * 0.27f),
                    size = Size(dot, dot),
                    cornerRadius = CornerRadius(if (roundMarks) dot / 2f else 0f)
                )
                drawLine(
                    color = color,
                    start = Offset(s * 0.50f, s * 0.48f),
                    end = Offset(s * 0.50f, s * 0.72f),
                    strokeWidth = stroke,
                    cap = lineCap
                )
            }
            IknaGlyph.DECK_PANEL -> {
                val inset = s * 0.12f
                val width = s * 0.76f
                val height = s * 0.62f
                val top = (s - height) / 2f
                drawRoundRect(color, Offset(inset, top), Size(width, height), markCorner,
                    style = Stroke(width = s * 0.09f))
                drawLine(color, Offset(s * 0.36f, top), Offset(s * 0.36f, top + height),
                    strokeWidth = s * 0.09f)
            }
            IknaGlyph.BACK, IknaGlyph.FORWARD -> {
                val w = s * 0.12f
                val y = s * 0.5f
                fun x(fraction: Float) = s * if (glyph == IknaGlyph.BACK) fraction else 1f - fraction
                val tip = Offset(x(0.06f), y)
                drawLine(color, Offset(x(1f), y), tip, strokeWidth = w, cap = lineCap)
                drawLine(color, tip, Offset(x(0.46f), s * 0.12f), strokeWidth = w, cap = lineCap)
                drawLine(color, tip, Offset(x(0.46f), s * 0.88f), strokeWidth = w, cap = lineCap)
            }
            IknaGlyph.ARROW_UP -> {
                val w = s * 0.12f
                val x = s * 0.5f
                val tip = Offset(x, s * 0.12f)
                drawLine(color, Offset(x, s * 0.88f), tip, strokeWidth = w, cap = lineCap)
                drawLine(color, tip, Offset(s * 0.16f, s * 0.46f), strokeWidth = w, cap = lineCap)
                drawLine(color, tip, Offset(s * 0.84f, s * 0.46f), strokeWidth = w, cap = lineCap)
            }
            IknaGlyph.UNDO -> {
                val w = s * 0.11f
                val join = if (roundMarks) StrokeJoin.Round else StrokeJoin.Miter
                val head = Path().apply {
                    moveTo(s * 0.34f, s * 0.16f)
                    lineTo(s * 0.12f, s * 0.36f)
                    lineTo(s * 0.34f, s * 0.56f)
                }
                drawPath(head, color, style = Stroke(width = w, cap = lineCap, join = join))
                val arc = Path().apply {
                    moveTo(s * 0.16f, s * 0.36f)
                    lineTo(s * 0.62f, s * 0.36f)
                    if (roundMarks) {
                        quadraticTo(s * 0.88f, s * 0.36f, s * 0.88f, s * 0.60f)
                        quadraticTo(s * 0.88f, s * 0.84f, s * 0.62f, s * 0.84f)
                    } else {
                        lineTo(s * 0.88f, s * 0.36f)
                        lineTo(s * 0.88f, s * 0.84f)
                    }
                    lineTo(s * 0.38f, s * 0.84f)
                }
                drawPath(arc, color, style = Stroke(width = w, cap = lineCap, join = join))
            }
            IknaGlyph.CLOSE -> {
                val w = s * 0.12f
                drawLine(color, Offset(s * 0.18f, s * 0.18f), Offset(s * 0.82f, s * 0.82f), strokeWidth = w, cap = lineCap)
                drawLine(color, Offset(s * 0.82f, s * 0.18f), Offset(s * 0.18f, s * 0.82f), strokeWidth = w, cap = lineCap)
            }
            IknaGlyph.CHECK -> {
                val w = s * 0.13f
                val join = if (roundMarks) StrokeJoin.Round else StrokeJoin.Miter
                val tick = Path().apply {
                    moveTo(s * 0.14f, s * 0.54f)
                    lineTo(s * 0.40f, s * 0.80f)
                    lineTo(s * 0.86f, s * 0.24f)
                }
                drawPath(tick, color, style = Stroke(width = w, cap = lineCap, join = join))
            }
            IknaGlyph.PALETTE -> {
                val cell = s * 0.36f
                val gap = s * 0.12f
                val start = (s - cell * 2 - gap) / 2f
                val c = CornerRadius(if (roundMarks) s * 0.10f else 0f)
                drawRoundRect(color, Offset(start, start), Size(cell, cell), c)
                drawRoundRect(color.copy(alpha = 0.55f), Offset(start + cell + gap, start), Size(cell, cell), c)
                drawRoundRect(color.copy(alpha = 0.55f), Offset(start, start + cell + gap), Size(cell, cell), c)
                drawRoundRect(
                    color,
                    Offset(start + cell + gap, start + cell + gap),
                    Size(cell, cell),
                    c,
                    style = Stroke(width = s * 0.09f)
                )
            }
            IknaGlyph.GLOBE -> {
                val w = s * 0.095f
                val inset = s * 0.10f
                val span = s - inset * 2
                val frameRadius = CornerRadius(if (roundMarks) span * 0.48f else 0f)
                drawRoundRect(color, Offset(inset, inset), Size(span, span), frameRadius, style = Stroke(width = w))
                drawLine(color, Offset(inset, s * 0.5f), Offset(s - inset, s * 0.5f), strokeWidth = w)
                drawLine(color, Offset(s * 0.5f, inset), Offset(s * 0.5f, s - inset), strokeWidth = w)
                val innerInset = s * 0.28f
                drawRoundRect(
                    color,
                    Offset(innerInset, inset),
                    Size(s - innerInset * 2, span),
                    CornerRadius(if (roundMarks) (s - innerInset * 2) * 0.48f else 0f),
                    style = Stroke(width = w * 0.82f)
                )
            }
            IknaGlyph.FONT -> {
                val w = s * 0.10f
                val join = if (roundMarks) StrokeJoin.Round else StrokeJoin.Miter
                val letterA = Path().apply {
                    moveTo(s * 0.10f, s * 0.84f)
                    lineTo(s * 0.31f, s * 0.18f)
                    lineTo(s * 0.52f, s * 0.84f)
                }
                drawPath(letterA, color, style = Stroke(width = w, cap = lineCap, join = join))
                drawLine(color, Offset(s * 0.18f, s * 0.63f), Offset(s * 0.44f, s * 0.63f), strokeWidth = w * 0.9f, cap = lineCap)

                val smallTop = Path().apply {
                    moveTo(s * 0.64f, s * 0.44f)
                    if (roundMarks) {
                        lineTo(s * 0.78f, s * 0.44f)
                        quadraticTo(s * 0.88f, s * 0.44f, s * 0.88f, s * 0.54f)
                    } else {
                        lineTo(s * 0.88f, s * 0.44f)
                    }
                    lineTo(s * 0.88f, s * 0.84f)
                }
                drawPath(smallTop, color, style = Stroke(width = w, cap = lineCap, join = join))
                val bowlCorner = CornerRadius(if (roundMarks) s * 0.11f else 0f)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(s * 0.61f, s * 0.59f),
                    size = Size(s * 0.27f, s * 0.25f),
                    cornerRadius = bowlCorner,
                    style = Stroke(width = w * 0.92f)
                )
            }
            IknaGlyph.KEYBOARD -> {
                val w = s * 0.095f
                drawRoundRect(color, Offset(s * 0.08f, s * 0.20f), Size(s * 0.84f, s * 0.60f), markCorner, style = Stroke(width = w))
                val key = s * 0.10f
                val c = CornerRadius(if (roundMarks) s * 0.03f else 0f)
                for (kx in listOf(0.22f, 0.45f, 0.68f)) {
                    drawRoundRect(color, Offset(s * kx, s * 0.36f), Size(key, key), c)
                }
                drawRoundRect(color, Offset(s * 0.26f, s * 0.58f), Size(s * 0.48f, s * 0.09f), c)
            }
            IknaGlyph.BELL -> {
                val w = s * 0.095f
                val join = if (roundMarks) StrokeJoin.Round else StrokeJoin.Miter
                val dome = Path().apply {
                    moveTo(s * 0.16f, s * 0.72f)
                    lineTo(s * 0.24f, s * 0.62f)
                    lineTo(s * 0.24f, s * 0.42f)
                    if (roundMarks) {
                        quadraticTo(s * 0.24f, s * 0.16f, s * 0.50f, s * 0.16f)
                        quadraticTo(s * 0.76f, s * 0.16f, s * 0.76f, s * 0.42f)
                    } else {
                        lineTo(s * 0.24f, s * 0.18f)
                        lineTo(s * 0.76f, s * 0.18f)
                        lineTo(s * 0.76f, s * 0.42f)
                    }
                    lineTo(s * 0.76f, s * 0.62f)
                    lineTo(s * 0.84f, s * 0.72f)
                    close()
                }
                drawPath(dome, color, style = Stroke(width = w, join = join, cap = lineCap))
                drawRoundRect(color, Offset(s * 0.40f, s * 0.80f), Size(s * 0.20f, s * 0.10f), markCorner)
            }
            IknaGlyph.UPDATE -> {
                val w = s * 0.11f
                val join = if (roundMarks) StrokeJoin.Round else StrokeJoin.Miter
                drawLine(color, Offset(s * 0.50f, s * 0.70f), Offset(s * 0.50f, s * 0.14f), strokeWidth = w, cap = lineCap)
                val tip = Path().apply {
                    moveTo(s * 0.26f, s * 0.38f)
                    lineTo(s * 0.50f, s * 0.14f)
                    lineTo(s * 0.74f, s * 0.38f)
                }
                drawPath(tip, color, style = Stroke(width = w, cap = lineCap, join = join))
                val tray = Path().apply {
                    moveTo(s * 0.14f, s * 0.66f)
                    lineTo(s * 0.14f, s * 0.86f)
                    lineTo(s * 0.86f, s * 0.86f)
                    lineTo(s * 0.86f, s * 0.66f)
                }
                drawPath(tray, color, style = Stroke(width = w, cap = lineCap, join = join))
            }
            IknaGlyph.DATA -> {
                val w = s * 0.095f
                val h = s * 0.22f
                val c = CornerRadius(if (roundMarks) s * 0.08f else 0f)
                drawRoundRect(color, Offset(s * 0.14f, s * 0.14f), Size(s * 0.72f, h), c, style = Stroke(width = w))
                drawRoundRect(color, Offset(s * 0.14f, s * 0.40f), Size(s * 0.72f, h), c, style = Stroke(width = w))
                drawRoundRect(color, Offset(s * 0.14f, s * 0.66f), Size(s * 0.72f, h), c, style = Stroke(width = w))
            }
            IknaGlyph.ADVANCED -> {
                val w = s * 0.11f
                val join = if (roundMarks) StrokeJoin.Round else StrokeJoin.Miter
                val chevron = Path().apply {
                    moveTo(s * 0.16f, s * 0.26f)
                    lineTo(s * 0.44f, s * 0.50f)
                    lineTo(s * 0.16f, s * 0.74f)
                }
                drawPath(chevron, color, style = Stroke(width = w, cap = lineCap, join = join))
                drawLine(color, Offset(s * 0.52f, s * 0.74f), Offset(s * 0.86f, s * 0.74f), strokeWidth = w, cap = lineCap)
            }
            IknaGlyph.LOCAL -> {
                val w = s * 0.095f
                drawRoundRect(color, Offset(s * 0.12f, s * 0.16f), Size(s * 0.76f, s * 0.54f), markCorner, style = Stroke(width = w))
                drawLine(color, Offset(s * 0.30f, s * 0.84f), Offset(s * 0.70f, s * 0.84f), strokeWidth = w, cap = lineCap)
                drawLine(color, Offset(s * 0.50f, s * 0.70f), Offset(s * 0.50f, s * 0.84f), strokeWidth = w, cap = lineCap)
                val dot = s * 0.14f
                drawRoundRect(color, Offset(s * 0.50f - dot / 2f, s * 0.43f - dot / 2f), Size(dot, dot), CornerRadius(if (roundMarks) dot / 2f else 0f))
            }
            IknaGlyph.PRIVACY -> {
                val w = s * 0.095f
                val join = if (roundMarks) StrokeJoin.Round else StrokeJoin.Miter
                val shackle = Path().apply {
                    moveTo(s * 0.30f, s * 0.44f)
                    lineTo(s * 0.30f, s * 0.30f)
                    if (roundMarks) {
                        quadraticTo(s * 0.30f, s * 0.12f, s * 0.50f, s * 0.12f)
                        quadraticTo(s * 0.70f, s * 0.12f, s * 0.70f, s * 0.30f)
                    } else {
                        lineTo(s * 0.30f, s * 0.14f)
                        lineTo(s * 0.70f, s * 0.14f)
                    }
                    lineTo(s * 0.70f, s * 0.44f)
                }
                drawPath(shackle, color, style = Stroke(width = w, cap = lineCap, join = join))
                drawRoundRect(color, Offset(s * 0.18f, s * 0.44f), Size(s * 0.64f, s * 0.44f), markCorner, style = Stroke(width = w))
                drawRoundRect(color, Offset(s * 0.45f, s * 0.60f), Size(s * 0.10f, s * 0.14f), CornerRadius(if (roundMarks) s * 0.05f else 0f))
            }
            IknaGlyph.MEMORY -> {
                val cell = s * 0.22f
                val c = CornerRadius(if (roundMarks) s * 0.06f else 0f)
                val coords = listOf(
                    0.12f to 0.12f, 0.39f to 0.12f, 0.66f to 0.39f,
                    0.39f to 0.39f, 0.12f to 0.66f, 0.66f to 0.66f
                )
                coords.forEachIndexed { idx, (fx, fy) ->
                    val alpha = if (idx == 2 || idx == 4) 1f else 0.48f
                    drawRoundRect(color.copy(alpha = alpha), Offset(s * fx, s * fy), Size(cell, cell), c)
                }
            }
        }
    }
}

/**
 * A glyph you can press.
 *
 * The touch target is 44dp square while the mark inside stays small, so the top
 * bar reads as quiet without being hard to hit. This is what replaced the
 * 20dp invisible strip at the left edge: that strip was the only way into the
 * navigation panel, and on Android 10 and later it is also where the system
 * takes its own back gesture from — the app lost that fight roughly every other
 * try.
 */
@Composable
internal fun iknaPressScale(
    pressed: Boolean,
    motionEnabled: Boolean,
    pressedScale: Float = 0.975f
): State<Float> {
    // Read the scale in graphicsLayer so the spring doesn't recompose its control.
    return animateFloatAsState(
        targetValue = if (pressed && motionEnabled) pressedScale else 1f,
        animationSpec = if (motionEnabled) {
            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessHigh)
        } else {
            snap()
        },
        label = "ikna-press-scale"
    )
}

@Composable
fun IknaIconButton(
    glyph: IknaGlyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    glyphSize: Dp = 20.dp,
    color: Color = MaterialTheme.colorScheme.onBackground,
    /** Persistent navigation state; ordinary buttons should leave this false. */
    selected: Boolean = false,
    /** The name a screen reader reads out. Every call site should pass one. */
    label: String? = null
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val motionEnabled = LocalIknaMotionEnabled.current
    val sound = LocalIknaSoundFeedback.current
    val pressScale by iknaPressScale(enabled && pressed, motionEnabled, pressedScale = 0.92f)
    val hoverBase = if (selected) scheme.primary else scheme.onBackground
    val hoverFill by animateColorAsState(
        targetValue = hoverBase.copy(
            alpha = when {
                enabled && pressed -> 0.16f
                enabled && hovered -> if (selected) 0.12f else 0.09f
                else -> 0f
            }
        ),
        animationSpec = if (motionEnabled) tween(
            durationMillis = Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "icon-button-hover"
    )
    val iconColor = when {
        !enabled -> color.copy(alpha = 0.35f)
        hovered && !selected -> scheme.onBackground
        else -> color
    }
    Box(
        modifier = modifier
            .iknaInspect("IknaIconButton[${label ?: glyph.name}]")
            .size(size.coerceAtLeast(48.dp))
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(iknaControlShape())
            .background(hoverFill, iknaControlShape())
            .semantics {
                role = Role.Button
                if (selected) this.selected = true
                if (label != null) contentDescription = label
            }
            .hoverable(interaction, enabled = enabled)
            .then(if (enabled) Modifier.iknaPointerHand() else Modifier)
            .iknaSignalFrame(interaction, enabled = enabled, selected = selected, pressFeedback = false)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    sound.play(IknaSoundCue.TAP)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        IknaGlyphIcon(
            glyph = glyph,
            color = iconColor,
            size = glyphSize
        )
    }
}

enum class IknaButtonTone {
    PRIMARY,
    SECONDARY,
    GHOST,
    DESTRUCTIVE
}

/**
 * Four-tier button with a stable minimum height.
 *
 * - PRIMARY: solid accent fill with high-contrast ink (1 main action per screen).
 * - SECONDARY: soft tonal surface without a heavy resting border.
 * - GHOST: borderless quiet action with a subtle hover wash.
 * - DESTRUCTIVE: quiet red/terracotta tonal fill for irreversible actions.
 */
@Composable
fun IknaWideButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    quiet: Boolean = false,
    enabled: Boolean = true,
    height: Dp = 56.dp,
    fillWidth: Boolean = true,
    soundCue: IknaSoundCue? = IknaSoundCue.TAP,
    tone: IknaButtonTone? = null
) {
    val resolvedTone = tone ?: when {
        filled -> IknaButtonTone.PRIMARY
        quiet -> IknaButtonTone.GHOST
        else -> IknaButtonTone.SECONDARY
    }
    val colors = LocalIknaControlColors.current
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val motionEnabled = LocalIknaMotionEnabled.current
    val sound = LocalIknaSoundFeedback.current
    val pressScale by iknaPressScale(enabled && pressed, motionEnabled, pressedScale = 0.985f)
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.35f,
        animationSpec = if (motionEnabled) tween(
            durationMillis = Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "wide-button-alpha"
    )
    val secondaryBase = androidx.compose.ui.graphics.lerp(colors.idle, scheme.surfaceVariant, 0.55f)
    val fillColor by key(colors) { animateColorAsState(
        targetValue = when (resolvedTone) {
            IknaButtonTone.PRIMARY -> when {
                !enabled -> secondaryBase
                pressed -> colors.primaryPressed
                hovered -> colors.primaryHover
                else -> colors.primaryFill
            }
            IknaButtonTone.SECONDARY -> when {
                enabled && pressed -> colors.pressed
                enabled && hovered -> colors.hover
                else -> secondaryBase
            }
            IknaButtonTone.GHOST -> when {
                enabled && pressed -> colors.pressed
                enabled && hovered -> colors.idle
                else -> colors.fill.copy(alpha = 0f)
            }
            IknaButtonTone.DESTRUCTIVE -> when {
                enabled && pressed -> scheme.error.copy(alpha = 0.28f)
                enabled && hovered -> scheme.error.copy(alpha = 0.20f)
                else -> scheme.error.copy(alpha = 0.12f)
            }
        },
        animationSpec = if (motionEnabled) tween(
            durationMillis = Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "wide-button-fill"
    ) }
    val boundary = when {
        enabled && focused -> colors.mark
        resolvedTone == IknaButtonTone.DESTRUCTIVE -> scheme.error
        resolvedTone == IknaButtonTone.SECONDARY && enabled && hovered -> colors.outline
        else -> Color.Transparent
    }
    val boundaryAlpha = when {
        enabled && focused -> alpha
        resolvedTone == IknaButtonTone.DESTRUCTIVE -> alpha * (if (hovered) 0.75f else 0.45f)
        resolvedTone == IknaButtonTone.SECONDARY && enabled && hovered -> alpha * 0.55f
        else -> 0f
    }
    val labelColor = when (resolvedTone) {
        IknaButtonTone.PRIMARY -> if (enabled) colors.primaryLabel else colors.quietLabel
        IknaButtonTone.SECONDARY -> colors.label
        IknaButtonTone.GHOST -> colors.quietLabel
        IknaButtonTone.DESTRUCTIVE -> scheme.error
    }

    Box(
        modifier = modifier
            .iknaInspect("IknaWideButton[$label]")
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = height.coerceAtLeast(48.dp))
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(iknaControlShape())
            .background(fillColor.copy(alpha = fillColor.alpha * alpha))
            .then(
                if (boundaryAlpha > 0f) {
                    Modifier.border(if (enabled && focused) 2.dp else 1.dp, boundary.copy(alpha = boundaryAlpha), iknaControlShape())
                } else Modifier
            )
            .hoverable(interaction, enabled = enabled)
            .then(if (enabled) Modifier.iknaPointerHand() else Modifier)
            .iknaSignalFrame(
                interaction,
                enabled = enabled,
                cornerRadius = iknaFrameRadius(rounded = 10.dp, angular = 8.dp),
                placement = SignalFramePlacement.Outer,
                pressFeedback = false
            )
            .clickable(interactionSource = interaction, indication = null,
                enabled = enabled, role = Role.Button, onClick = {
                    soundCue?.let(sound::play)
                    onClick()
                })
            .padding(horizontal = Space.md, vertical = Space.sm),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (resolvedTone == IknaButtonTone.PRIMARY) FontWeight.SemiBold else FontWeight.Medium,
            color = labelColor.copy(alpha = alpha),
            textAlign = TextAlign.Center
        )
    }
}

/**
 * A quiet ghost action with no container at rest and a soft hover wash.
 */
@Composable
fun IknaTextButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.onBackground,
    horizontalPadding: Dp = 8.dp
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val motionEnabled = LocalIknaMotionEnabled.current
    val sound = LocalIknaSoundFeedback.current
    val pressScale by iknaPressScale(enabled && pressed, motionEnabled, pressedScale = 0.96f)
    val hoverWash by animateColorAsState(
        targetValue = scheme.onBackground.copy(
            alpha = when {
                enabled && pressed -> 0.14f
                enabled && hovered -> 0.085f
                else -> 0f
            }
        ),
        animationSpec = if (motionEnabled) tween(
            durationMillis = Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "text-button-hover"
    )
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.35f,
        animationSpec = if (motionEnabled) tween(
            durationMillis = Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "text-button-alpha"
    )
    Box(
        modifier = modifier
            .iknaInspect("IknaTextButton[$label]")
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(iknaControlShape())
            .background(hoverWash, iknaControlShape())
            .hoverable(interaction, enabled = enabled)
            .then(if (enabled) Modifier.iknaPointerHand() else Modifier)
            .iknaSignalFrame(interaction, enabled = enabled)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    sound.play(IknaSoundCue.TAP)
                    onClick()
                }
            )
            .padding(horizontal = horizontalPadding, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = color.copy(alpha = alpha),
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Compact segmented control for mutually exclusive choices (mode, shape, phonetics).
 * Replaces loose rows of bordered chips with one unified track and active segment.
 */
@Composable
fun <T> IknaSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val controlColors = LocalIknaControlColors.current
    val motionEnabled = LocalIknaMotionEnabled.current
    val sound = LocalIknaSoundFeedback.current
    val outerShape = iknaControlShape()
    val innerShape = iknaCompactShape()
    val trackFill = androidx.compose.ui.graphics.lerp(scheme.background, scheme.surfaceVariant, 0.55f)

    Row(
        modifier = modifier
            .clip(outerShape)
            .background(trackFill, outerShape)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.28f), outerShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val interaction = remember(value) { MutableInteractionSource() }
            val hovered by interaction.collectIsHoveredAsState()
            val pressed by interaction.collectIsPressedAsState()
            val scale by iknaPressScale(pressed, motionEnabled, pressedScale = 0.97f)
            val segFill by animateColorAsState(
                targetValue = when {
                    isSelected -> controlColors.fill
                    pressed -> controlColors.pressed.copy(alpha = 0.65f)
                    hovered -> controlColors.hover.copy(alpha = 0.55f)
                    else -> controlColors.hover.copy(alpha = 0f)
                },
                animationSpec = if (motionEnabled) tween(Motion.controlChangeDurationMillis) else snap(),
                label = "seg-fill"
            )
            val segTextColor by animateColorAsState(
                targetValue = if (isSelected) controlColors.label else scheme.onSurfaceVariant,
                animationSpec = if (motionEnabled) tween(Motion.controlChangeDurationMillis) else snap(),
                label = "seg-text"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(innerShape)
                    .background(segFill, innerShape)
                    .semantics { this.selected = isSelected }
                    .hoverable(interaction)
                    .iknaPointerHand()
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.RadioButton
                    ) {
                        if (!isSelected) {
                            sound.play(IknaSoundCue.TAP)
                            onSelect(value)
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = segTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * A switch made of two rectangles.
 *
 * The filled block travels the track minus the knob between its two unambiguous end states.
 * It never bounces and snaps immediately when the app's Animations switch is off.
 */
@Composable
fun IknaToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /**
     * A name for the switch itself. Only needed where the row around it does not
     * already say what is being switched - a deck row, for instance, is read out
     * as the deck's title, and the switch beside it would otherwise be announced
     * as a nameless control.
     */
    label: String? = null
) {
    val colors = LocalIknaControlColors.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val alpha = if (enabled) 1f else 0.35f
    val motionEnabled = LocalIknaMotionEnabled.current
    val sound = LocalIknaSoundFeedback.current
    val knobPressScale by iknaPressScale(enabled && pressed, motionEnabled, pressedScale = 0.92f)
    // The rounded variant uses a rounded knob one size smaller than the
    // content area, so it floats with visible gaps on every side of the pill.
    // The angular knob keeps its 24dp square and its own gaps.
    val roundedKnob = LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED
    val knobSize = if (roundedKnob) 22.dp else 24.dp
    val knobShape = iknaKnobShape()
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 48.dp - knobSize else 0.dp,
        animationSpec = if (motionEnabled) tween(
            durationMillis = Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "toggle-position"
    )
    val knobColor by key(colors) { animateColorAsState(
        targetValue = if (checked) colors.mark else colors.idle,
        animationSpec = if (motionEnabled) tween(
            durationMillis = Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "toggle-fill"
    ) }
    val trackColor by key(colors) { animateColorAsState(
        targetValue = when {
            enabled && pressed -> colors.pressed
            enabled && hovered -> colors.hover
            checked -> colors.fill
            else -> colors.idle
        },
        animationSpec = if (motionEnabled) tween(
            durationMillis = Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "toggle-track"
    ) }
    val boundary = if (checked || (enabled && focused)) colors.mark else colors.outline

    Box(
        modifier = modifier
            .iknaInspect("IknaToggle[${label ?: if (checked) "on" else "off"}]")
            .width(56.dp)
            .height(48.dp)
            // Position and a solid/outlined thumb identify the state without
            // relying on hue. The platform still announces a real switch.
            .semantics { if (label != null) contentDescription = label }
            .hoverable(interaction, enabled = enabled)
            .then(if (enabled) Modifier.iknaPointerHand() else Modifier)
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { next ->
                    sound.play(if (next) IknaSoundCue.TOGGLE_ON else IknaSoundCue.TOGGLE_OFF)
                    onCheckedChange(next)
                }
            )
            // The hit target is 48dp tall; the authored track stays 32dp.
            .padding(vertical = 8.dp)
            .background(trackColor.copy(alpha = alpha), iknaToggleTrackShape())
            .border(if (enabled && focused) 2.dp else 1.dp, boundary.copy(alpha = alpha), iknaToggleTrackShape())
            .iknaSignalFrame(
                interaction,
                enabled = enabled,
                cornerRadius = iknaFrameRadius(rounded = 8.dp, angular = 7.dp),
                placement = SignalFramePlacement.Outer,
                pressFeedback = false
            )
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobOffset)
                .graphicsLayer {
                    scaleX = knobPressScale
                    scaleY = knobPressScale
                }
                .size(width = knobSize, height = knobSize)
                .clip(knobShape)
                .background(knobColor.copy(alpha = alpha))
                .border(1.dp, (if (checked) colors.mark else colors.outline).copy(alpha = alpha), knobShape)
        )
    }
}

/** Selection has a quiet fill and a heavier variant-shaped boundary, never inverted ink. */
@Composable
fun IknaChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalIknaControlColors.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val motionEnabled = LocalIknaMotionEnabled.current
    val sound = LocalIknaSoundFeedback.current
    val pressScale by iknaPressScale(pressed, motionEnabled, pressedScale = 0.965f)
    val fillColor by key(colors) { animateColorAsState(
        targetValue = when {
            pressed -> colors.pressed
            hovered -> colors.hover
            selected -> colors.fill
            else -> colors.fill.copy(alpha = 0f)
        },
        animationSpec = if (motionEnabled) tween(
            durationMillis = Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "chip-fill"
    ) }
    val borderColor by key(colors) { animateColorAsState(
        targetValue = if (selected || focused) colors.mark else colors.outline,
        animationSpec = if (motionEnabled) tween(
            durationMillis = Motion.controlChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "chip-border"
    ) }

    val chipBorderAlpha = when {
        selected || focused -> 1f
        hovered -> 0.65f
        else -> 0.36f
    }

    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(iknaControlShape())
            .background(if (!selected) colors.idle else Color.Transparent)
            .background(fillColor)
            .border(if (selected || focused) 2.dp else 1.dp, borderColor.copy(alpha = chipBorderAlpha), iknaControlShape())
            .semantics { this.selected = selected }
            .hoverable(interaction)
            .iknaPointerHand()
            .iknaSignalFrame(
                interaction,
                cornerRadius = iknaFrameRadius(rounded = 10.dp, angular = 7.dp),
                placement = SignalFramePlacement.Outer,
                pressFeedback = false
            )
            .clickable(interactionSource = interaction, indication = null,
                role = Role.Button, onClick = {
                    sound.play(IknaSoundCue.TAP)
                    onClick()
                })
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.label,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
            maxLines = 2
        )
    }
}

/**
 * Six hex digits, typed.
 *
 * A colour picker is a wheel, a wheel is a circle, and there are no circles
 * here. A hex field is also the only control that can be checked for contrast
 * before it is applied, which is the part that actually matters when the user
 * can pick their own background.
 */
@Composable
fun IknaHexField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val line = MaterialTheme.colorScheme.outline
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    Box(
        modifier = modifier
            .height(40.dp)
            .border(
                if (focused) 2.dp else 1.dp,
                if (focused) LocalIknaControlColors.current.mark else line,
                iknaControlShape()
            )
            .hoverable(interaction)
            .iknaSignalFrame(
                interaction,
                cornerRadius = iknaFrameRadius(rounded = 10.dp, angular = 7.dp),
                placement = SignalFramePlacement.Outer
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = { text -> onValueChange(text.take(7)) },
            textStyle = MaterialTheme.typography.labelLarge.copy(color = ink),
            singleLine = true,
            cursorBrush = SolidColor(ink),
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Ordinary single-line text, in the same rectangular shell as every field. */
@Composable
fun IknaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    maxLength: Int = 80
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Box(
        modifier = modifier
            .height(48.dp)
            .border(
                if (focused) 2.dp else 1.dp,
                if (focused) LocalIknaControlColors.current.mark else MaterialTheme.colorScheme.outline,
                iknaControlShape()
            )
            .hoverable(interaction)
            .iknaSignalFrame(
                interaction,
                cornerRadius = iknaFrameRadius(rounded = 10.dp, angular = 7.dp),
                placement = SignalFramePlacement.Outer
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = { onValueChange(it.take(maxLength)) },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = ink),
            singleLine = true,
            cursorBrush = SolidColor(ink),
            interactionSource = interaction,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = muted)
                }
                inner()
            }
        )
    }
}

/** A colour, shown as a colour. Bordered so that black on black is still visible. */
@Composable
fun IknaSwatch(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(iknaWindowShape())
            .background(color)
            .border(1.dp, MaterialTheme.colorScheme.outline, iknaWindowShape())
    )
}

/**
 * A dialog that is a rectangle on the background colour.
 *
 * AlertDialog is the one Material component that does read the theme's shape
 * scheme, but it also brings a tonal surface, a 6dp elevation and pill-shaped
 * text buttons, so it is easier to draw than to argue with.
 */
@Composable
fun IknaDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String,
    onDismiss: () -> Unit,
    confirmColor: Color = MaterialTheme.colorScheme.onBackground
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .clip(iknaCardShape())
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, LocalIknaControlColors.current.outline, iknaCardShape())
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = muted
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IknaTextButton(label = dismissLabel, onClick = onDismiss, color = muted)
                Spacer(Modifier.width(20.dp))
                IknaTextButton(label = confirmLabel, onClick = onConfirm, color = confirmColor)
            }
        }
    }
}

/**
 * The row of marks a screen is steered with, pinned to the bottom edge.
 *
 * It used to live at the top, which is where a desktop menu bar belongs and where
 * a thumb does not reach. A phone is held low in one hand: the top eighth of a
 * six-inch screen is the one part of it that requires regrasping the device, and
 * every screen in this app put its way out and its settings exactly there.
 *
 * A rule above the row separates it from whatever scrolls behind it, so the bar
 * does not need a panel, a shadow or a colour of its own to stop being part of
 * the content.
 */
/**
 * True when the desktop shell renders one unified full-width bottom bar that
 * owns Back and session actions, so individual panes omit their second bottom bar.
 */
val LocalIknaUnifiedFooter = staticCompositionLocalOf { false }

@Composable
fun IknaBottomBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        IknaRule()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .padding(horizontal = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.xs),
            content = content
        )
    }
}

/** A rule. Replaces every shadow and every card edge in the app. */
@Composable
fun IknaRule(
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp,
    color: Color = MaterialTheme.colorScheme.outline
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .background(color)
    )
}

/** A quiet hairline between rows inside a list, softer than structural chrome [IknaRule]. */
@Composable
fun IknaListDivider(
    modifier: Modifier = Modifier,
    verticalPadding: Dp = Space.sm,
    color: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = verticalPadding)
            .height(1.dp)
            .background(color)
    )
}

/**
 * A calm, evenly spaced dashed rule (`— — — —`) for ordinary section breaks.
 * Draws without per-frame allocations and adapts caps to ANGULAR / ROUNDED.
 */
@Composable
fun IknaDashedRule(
    modifier: Modifier = Modifier,
    verticalPadding: Dp = Space.md,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f),
    dashLength: Dp = 10.dp,
    gapLength: Dp = 8.dp
) {
    val rounded = LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = verticalPadding)
            .height(1.dp)
            .drawWithCache {
                val strokePx = 1.dp.toPx()
                val dashPx = dashLength.toPx().coerceAtLeast(2f)
                val gapPx = gapLength.toPx().coerceAtLeast(2f)
                val step = dashPx + gapPx
                val count = floor(((size.width + gapPx) / step).toDouble()).toInt().coerceAtLeast(1)
                val totalWidth = count * dashPx + (count - 1) * gapPx
                val startX = ((size.width - totalWidth) / 2f).coerceAtLeast(0f)
                val cy = size.height / 2f
                val cap = if (rounded) StrokeCap.Round else StrokeCap.Butt
                onDrawBehind {
                    var x = startX
                    for (i in 0 until count) {
                        val endX = (x + dashPx).coerceAtMost(size.width)
                        if (endX > x) {
                            drawLine(
                                color = color,
                                start = Offset(x, cy),
                                end = Offset(endX, cy),
                                strokeWidth = strokePx,
                                cap = cap
                            )
                        }
                        x += step
                    }
                }
            }
    )
}

/** Direction of the fading corner legs on [IknaEditorialBracket]. */
enum class IknaBracketDirection { DOWN, UP }

/**
 * An editorial bracket divider (`┌─── • • • ───┐` or `└─── • • • ───┘`) that
 * frames a key content block below ([IknaBracketDirection.DOWN]) or closes one
 * above ([IknaBracketDirection.UP]). Corner legs fade gently toward the framed
 * material so the ornament anchors the layout instead of floating in open space.
 */
@Composable
fun IknaEditorialBracket(
    direction: IknaBracketDirection = IknaBracketDirection.DOWN,
    modifier: Modifier = Modifier,
    verticalPadding: Dp = Space.xs,
    legHeight: Dp = 16.dp
) {
    val colors = MaterialTheme.colorScheme
    val rounded = LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED
    val outerDotColor = colors.onSurfaceVariant.copy(alpha = 0.42f)
    val centreDotColor = colors.primary.copy(alpha = 0.72f)
    val lineColor = colors.onSurfaceVariant.copy(alpha = 0.30f)
    val legDashColor1 = colors.onSurfaceVariant.copy(alpha = 0.22f)
    val legDashColor2 = colors.onSurfaceVariant.copy(alpha = 0.10f)
    val totalHeight = legHeight + 6.dp
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = verticalPadding)
            .height(totalHeight)
            .drawWithCache {
                val strokePx = 1.dp.toPx()
                val cap = if (rounded) StrokeCap.Round else StrokeCap.Butt
                val join = if (rounded) StrokeJoin.Round else StrokeJoin.Miter
                val stroke = Stroke(width = strokePx, cap = cap, join = join)
                val sideDot = 3.dp.toPx()
                val centreDot = 4.2.dp.toPx()
                val pitch = 12.dp.toPx()
                val sideRadius = if (rounded) CornerRadius(sideDot / 2f) else CornerRadius.Zero
                val centreRadius = if (rounded) CornerRadius(centreDot / 2f) else CornerRadius.Zero

                val cx = size.width / 2f
                val down = direction == IknaBracketDirection.DOWN
                val barY = if (down) 3.dp.toPx() else size.height - 3.dp.toPx()
                val sign = if (down) 1f else -1f

                val innerGap = pitch + sideDot / 2f + 14.dp.toPx()
                val edgeX = 1.dp.toPx()
                val leftInnerX = cx - innerGap
                val rightInnerX = cx + innerGap
                val rightEdgeX = size.width - edgeX
                val hasArms = leftInnerX > edgeX + 18.dp.toPx()

                val cornerR = if (rounded) {
                    7.dp.toPx().coerceAtMost((leftInnerX - edgeX) * 0.35f).coerceAtLeast(0f)
                } else {
                    0f
                }
                val solidLegEnd = (if (rounded) cornerR + 1.5.dp.toPx() else 4.dp.toPx())
                    .coerceAtMost(size.height * 0.45f)
                val dashLen = 3.2.dp.toPx()
                val dashGap = 3.dp.toPx()
                val dash1Start = solidLegEnd + dashGap
                val dash1End = (dash1Start + dashLen).coerceAtMost(size.height - 1.dp.toPx())
                val dash2Start = dash1End + dashGap
                val dash2End = (dash2Start + dashLen).coerceAtMost(size.height - 1.dp.toPx())

                val leftPath = if (hasArms) {
                    Path().apply {
                        moveTo(leftInnerX, barY)
                        if (cornerR > 0f) {
                            lineTo(edgeX + cornerR, barY)
                            quadraticTo(edgeX, barY, edgeX, barY + sign * cornerR)
                        } else {
                            lineTo(edgeX, barY)
                        }
                        lineTo(edgeX, barY + sign * solidLegEnd)
                    }
                } else null

                val rightPath = if (hasArms) {
                    Path().apply {
                        moveTo(rightInnerX, barY)
                        if (cornerR > 0f) {
                            lineTo(rightEdgeX - cornerR, barY)
                            quadraticTo(rightEdgeX, barY, rightEdgeX, barY + sign * cornerR)
                        } else {
                            lineTo(rightEdgeX, barY)
                        }
                        lineTo(rightEdgeX, barY + sign * solidLegEnd)
                    }
                } else null

                onDrawBehind {
                    if (leftPath != null && rightPath != null) {
                        drawPath(leftPath, color = lineColor, style = stroke)
                        drawPath(rightPath, color = lineColor, style = stroke)
                        if (dash1End > dash1Start) {
                            drawLine(
                                color = legDashColor1,
                                start = Offset(edgeX, barY + sign * dash1Start),
                                end = Offset(edgeX, barY + sign * dash1End),
                                strokeWidth = strokePx,
                                cap = cap
                            )
                            drawLine(
                                color = legDashColor1,
                                start = Offset(rightEdgeX, barY + sign * dash1Start),
                                end = Offset(rightEdgeX, barY + sign * dash1End),
                                strokeWidth = strokePx,
                                cap = cap
                            )
                        }
                        if (dash2End > dash2Start) {
                            drawLine(
                                color = legDashColor2,
                                start = Offset(edgeX, barY + sign * dash2Start),
                                end = Offset(edgeX, barY + sign * dash2End),
                                strokeWidth = strokePx,
                                cap = cap
                            )
                            drawLine(
                                color = legDashColor2,
                                start = Offset(rightEdgeX, barY + sign * dash2Start),
                                end = Offset(rightEdgeX, barY + sign * dash2End),
                                strokeWidth = strokePx,
                                cap = cap
                            )
                        }
                    }

                    drawRoundRect(
                        color = outerDotColor,
                        topLeft = Offset(cx - pitch - sideDot / 2f, barY - sideDot / 2f),
                        size = Size(sideDot, sideDot),
                        cornerRadius = sideRadius
                    )
                    drawRoundRect(
                        color = centreDotColor,
                        topLeft = Offset(cx - centreDot / 2f, barY - centreDot / 2f),
                        size = Size(centreDot, centreDot),
                        cornerRadius = centreRadius
                    )
                    drawRoundRect(
                        color = outerDotColor,
                        topLeft = Offset(cx + pitch - sideDot / 2f, barY - sideDot / 2f),
                        size = Size(sideDot, sideDot),
                        cornerRadius = sideRadius
                    )
                }
            }
    )
}

/**
 * Progress as a row of memory cells, no rounding and no decorative motion.
 *
 * The gaps are the important part. A solid strip looks like a download widget
 * wherever it appears; a sequence of cells reads as material being introduced
 * one part at a time and agrees with the activity map and the language seals.
 * No track by default, so zero session progress still draws nothing.
 *
 * Deliberately unlabelled. A number that counts up invites arithmetic about how
 * much is left, and that arithmetic is where the wanting-to-stop starts.
 */
@Composable
fun IknaProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 3.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Boolean = false,
    segments: Int = 24
) {
    val safe = fraction.coerceIn(0f, 1f)
    val motionEnabled = LocalIknaMotionEnabled.current
    val shownFraction by animateFloatAsState(
        targetValue = safe,
        animationSpec = if (motionEnabled) tween(
            durationMillis = Motion.progressChangeDurationMillis,
            easing = LinearOutSlowInEasing
        ) else snap(),
        label = "segmented-progress"
    )
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val count = segments.coerceIn(1, 64)
    val fill = segmentFill(shownFraction, count)
    // The rounded variant draws every cell as a pill; the angular system keeps
    // the hard-edged cells. Radius scales with the cell height, so a 3dp strip
    // and a 14dp deck bar round by the same rule.
    val progressVariant = LocalIknaAppearanceVariant.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val gap = minOf(2.dp.toPx(), size.width / (count * 3f))
        val cell = ((size.width - gap * (count - 1)) / count).coerceAtLeast(0f)
        val corner = when (progressVariant) {
            IknaAppearanceVariant.ANGULAR -> CornerRadius(0f, 0f)
            IknaAppearanceVariant.ROUNDED -> CornerRadius(size.height / 2f)
        }
        repeat(count) { index ->
            val left = index * (cell + gap)
            if (track) {
                drawRoundRect(trackColor, Offset(left, 0f), Size(cell, size.height), corner)
            }
            when {
                index < fill.complete ->
                    drawRoundRect(color, Offset(left, 0f), Size(cell, size.height), corner)

                index == fill.complete && fill.partial > 0f ->
                    drawRoundRect(
                        color,
                        Offset(left, 0f),
                        Size(cell * fill.partial, size.height),
                        corner
                    )
            }
        }
    }
}

/** Below this share, progress draws as nothing rather than as a sliver. */
const val MIN_DRAWN_FRACTION = 0.01f

/** The exact full and partial cells represented by a progress fraction. */
data class SegmentFill(val complete: Int, val partial: Float)

/** Pure counterpart of [IknaProgress], kept public so the visual rule is tested. */
fun segmentFill(fraction: Float, segments: Int): SegmentFill {
    val count = segments.coerceAtLeast(1)
    val safe = if (fraction.isFinite()) fraction.coerceIn(0f, 1f) else 0f
    // Under one percent draws nothing at all. The figure beside the bar is in
    // whole percents, so a hair of a cell next to "0%" contradicts the number,
    // and the number is the one that is right. One card of six hundred is a
    // real thing that happened, and it is not progress through the deck yet.
    if (safe < MIN_DRAWN_FRACTION) return SegmentFill(0, 0f)
    val scaled = safe * count
    val complete = floor(scaled.toDouble()).toInt().coerceIn(0, count)
    val partial = if (complete >= count) 0f else (scaled - complete).coerceIn(0f, 1f)
    return SegmentFill(complete, partial)
}

/**
 * A bordered block for text the app is telling you, as opposed to text you are
 * meant to act on.
 *
 * Explanations used to run down the screen as loose paragraphs with a hairline
 * somewhere in the middle, which reads as one long wall: nothing says where the
 * explaining stops and the choosing begins. The border says it. It is heavier
 * than the 1 dp lines used for buttons and fields on purpose -- a control you
 * press and a note you read should not be drawn with the same weight -- and it
 * is the muted palette colour rather than a grey, so it stays correct in all
 * twelve palettes and in both of their variants.
 */
@Composable
fun IknaPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = iknaCardShape()
    val fill = androidx.compose.ui.graphics.lerp(colors.surface, colors.surfaceVariant, 0.35f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill, shape)
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.48f), shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}
