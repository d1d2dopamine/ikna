package dev.ikna.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as DrawCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.ikna.data.prefs.DeckBackground
import dev.ikna.data.prefs.IknaAppearanceVariant
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private const val TAU = (PI * 2.0).toFloat()
private const val BRAND_PATTERN_PERIOD_MS = 26_000L

/**
 * Exact 6x7 Ikna pixel emblem from the brand banner.
 * '#' = primary ink/slate cell, 'A' = accent cell, '.' = empty.
 */
private val IKNA_PIXEL_EMBLEM: Array<String> = arrayOf(
    "###.#A",
    "#.##.#",
    ".##.A#",
    "A..##.",
    "##..#.",
    "..#.#.",
    "..A..."
)

@Composable
private fun rememberBackdropPhaseState(animated: Boolean, durationMillis: Int, label: String): State<Float> {
    if (!animated) return remember { mutableFloatStateOf(0f) }
    val transition = rememberInfiniteTransition(label = label)
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "$label-phase"
    )
}

@Composable
private fun rememberSharedBrandPatternPhaseState(animated: Boolean): State<Float> {
    if (!animated) return remember { mutableFloatStateOf(0f) }
    val startOffsetMs = remember {
        Math.floorMod(System.nanoTime() / 1_000_000L, BRAND_PATTERN_PERIOD_MS).toInt()
    }
    val transition = rememberInfiniteTransition(label = "brand-pattern")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = BRAND_PATTERN_PERIOD_MS.toInt(),
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(startOffsetMs, StartOffsetType.FastForward)
        ),
        label = "brand-pattern-phase"
    )
}

internal fun brandPatternCellColors(
    background: Color,
    ink: Color,
    accent: Color,
    intensity: Float
): Pair<Color, Color> {
    val nearBlack = (1f - background.luminance() / 0.008f).coerceIn(0f, 1f)

    fun cell(foreground: Color, normalMix: Float, blackMix: Float): Color {
        val normal = lerp(background, foreground, normalMix * intensity)
        if (nearBlack == 0f) return normal
        // Compose's Oklab lerp makes small mixes into black almost invisible.
        val boosted = foreground.copy(alpha = blackMix * intensity).compositeOver(background)
        return lerp(normal, boosted, nearBlack)
    }

    return cell(ink, 0.048f, 0.085f) to cell(accent, 0.11f, 0.145f)
}

/**
 * One raster buffer per backdrop. Repaint it only from the draw pass, so a
 * cancelled composition cannot change the image that is still on screen.
 */
private class BrandPatternTile(density: Density) {
    private val cellPx = with(density) { 7.dp.toPx() }
    val pitchX = with(density) { 112.dp.toPx() }.roundToInt().coerceAtLeast(1)
    val pitchY = with(density) { 104.dp.toPx() }.roundToInt().coerceAtLeast(1)
    private val bitmap = ImageBitmap(pitchX, pitchY * 2)
    private val canvas = DrawCanvas(bitmap)
    private val inkPaint = Paint().apply { isAntiAlias = false }
    private val accentPaint = Paint().apply { isAntiAlias = false }
    private var brush: ShaderBrush? = null
    private var lastInk = Color.Unspecified
    private var lastAccent = Color.Unspecified

    fun brushFor(ink: Color, accent: Color): ShaderBrush {
        val cached = brush
        if (cached != null && ink == lastInk && accent == lastAccent) return cached

        // Opaque cells overwrite the exact same pixels. Translucent custom
        // colours must start from a clean tile rather than blend with old ink.
        if (ink.alpha < 1f || accent.alpha < 1f) {
            val clear = Paint().apply { blendMode = BlendMode.Clear }
            canvas.drawRect(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat(), clear)
        }
        inkPaint.color = ink
        accentPaint.color = accent
        drawEmblemAt(0f, 0f)
        drawEmblemAt(pitchX * 0.5f, pitchY.toFloat())
        return ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated)).also {
            brush = it
            lastInk = ink
            lastAccent = accent
        }
    }

    private fun drawEmblemAt(ox: Float, oy: Float) {
        for (r in IKNA_PIXEL_EMBLEM.indices) {
            val patternRow = IKNA_PIXEL_EMBLEM[r]
            val top = oy + r * cellPx
            val bottom = top + cellPx + 0.5f
            for (c in patternRow.indices) {
                val ch = patternRow[c]
                if (ch == '.') continue
                val left = ox + c * cellPx
                canvas.drawRect(left, top, left + cellPx + 0.5f, bottom, if (ch == 'A') accentPaint else inkPaint)
            }
        }
    }
}

/** Draw the repeating emblem in one pass. Only the draw phase reads the animation clock. */
@Composable
fun IknaBrandPatternBackdrop(
    modifier: Modifier = Modifier,
    animated: Boolean = LocalIknaDeckBackgroundAnimated.current,
    intensity: Float = 0.72f
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val phaseState = rememberSharedBrandPatternPhaseState(animated)
    val (inkCell, accentCell) = brandPatternCellColors(
        colors.background, colors.onSurface, colors.primary, intensity
    )
    val tile = remember(density.density) { BrandPatternTile(density) }
    val rootOriginState = remember { mutableStateOf(Offset.Zero) }
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                if (pos != rootOriginState.value) rootOriginState.value = pos
            }
    ) {
        val tileBrush = tile.brushFor(inkCell, accentCell)
        val pitchX = tile.pitchX.toFloat()
        val pitchY = tile.pitchY.toFloat()
        val phase = phaseState.value
        val driftX = if (animated) phase * (pitchX * 0.5f) else 0f
        val driftY = if (animated) phase * pitchY else 0f

        val angleDeg = -14f
        val invRad = (-angleDeg * PI / 180.0).toFloat()
        val cosInv = cos(invRad)
        val sinInv = sin(invRad)

        val rootOrigin = rootOriginState.value
        val rx = rootOrigin.x
        val ry = rootOrigin.y
        val w = size.width
        val h = size.height

        var minGx = Float.POSITIVE_INFINITY
        var maxGx = Float.NEGATIVE_INFINITY
        var minGy = Float.POSITIVE_INFINITY
        var maxGy = Float.NEGATIVE_INFINITY
        for (i in 0..3) {
            val wx = if (i % 2 == 0) rx else rx + w
            val wy = if (i < 2) ry else ry + h
            val gx = wx * cosInv - wy * sinInv
            val gy = wx * sinInv + wy * cosInv
            if (gx < minGx) minGx = gx
            if (gx > maxGx) maxGx = gx
            if (gy < minGy) minGy = gy
            if (gy > maxGy) maxGy = gy
        }

        val padX = pitchX * 2f
        val padY = pitchY * 2f
        withTransform({
            translate(left = -rx, top = -ry)
            rotate(degrees = angleDeg, pivot = Offset.Zero)
            translate(left = driftX, top = driftY)
        }) {
            drawRect(
                brush = tileBrush,
                topLeft = Offset(minGx - driftX - padX, minGy - driftY - padY),
                size = Size((maxGx - minGx) + padX * 2f, (maxGy - minGy) + padY * 2f)
            )
        }
    }
}

@Composable
fun IknaHomeBackdrop(
    background: DeckBackground,
    modifier: Modifier = Modifier,
    animated: Boolean = LocalIknaDeckBackgroundAnimated.current,
    preview: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val isPureBlack = colors.background.luminance() < 0.01f
    val boost = preview || isPureBlack
    val fill = modifier.fillMaxSize()
    when (background) {
        DeckBackground.CLASSIC -> {
            val phaseState = rememberBackdropPhaseState(animated, durationMillis = 9000, label = "classic-backdrop")
            Box(fill.background(colors.background)) {
                IknaMemoryField(seed = 0x1A4B_7C2D, animated = animated, phaseState = phaseState, preview = preview)
            }
        }
        DeckBackground.TONAL -> {
            val phaseState = rememberBackdropPhaseState(animated, durationMillis = 12000, label = "tonal-backdrop")
            Canvas(fill) {
                val wave = if (animated) sin(TAU * phaseState.value) else 0f
                val topMix = 0.48f + 0.08f * wave
                val midStop = (0.55f + 0.11f * wave).coerceIn(0.32f, 0.78f)
                val bottomMix = 0.18f - 0.05f * wave
                val topColor = if (boost) {
                    lerp(colors.background, colors.onSurface, 0.16f + 0.03f * wave)
                } else {
                    lerp(colors.background, colors.surface, topMix)
                }
                val bottomColor = if (boost) {
                    lerp(colors.background, colors.primary, 0.18f - 0.03f * wave)
                } else {
                    lerp(colors.background, colors.primary, bottomMix * 0.45f)
                }
                drawRect(
                    Brush.verticalGradient(
                        0f to topColor,
                        midStop to colors.background,
                        1f to bottomColor
                    )
                )
            }
        }
        DeckBackground.SOLID -> Box(fill.background(colors.background))
        DeckBackground.GLOW -> {
            val phaseState = rememberBackdropPhaseState(animated, durationMillis = 14000, label = "glow-backdrop")
            Canvas(fill) {
                val phase = phaseState.value
                val orbitX = if (animated) 0.055f * cos(TAU * phase) else 0f
                val orbitY = if (animated) 0.045f * sin(TAU * phase) else 0f
                val breathe = if (animated) 0.08f * sin(TAU * phase) else 0f
                val glowMix = (if (boost) 0.30f else 0.16f) + if (animated) (if (boost) 0.05f else 0.03f) * cos(TAU * phase) else 0f
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(lerp(colors.background, colors.primary, glowMix), colors.background),
                        center = Offset(size.width * (0.82f + orbitX), size.height * (0.20f + orbitY)),
                        radius = size.maxDimension.coerceAtLeast(1f) * (0.72f + breathe)
                    )
                )
            }
        }
        DeckBackground.GRID -> {
            val phaseState = rememberBackdropPhaseState(animated, durationMillis = 16000, label = "grid-backdrop")
            Canvas(fill.background(colors.background)) {
                val pitch = (if (preview) 16.dp else 24.dp).toPx()
                val drift = if (animated) phaseState.value * pitch else 0f
                val line = colors.onSurfaceVariant.copy(alpha = if (boost) 0.28f else 0.13f)
                val columns = (size.width / pitch).toInt() + 1
                val rows = (size.height / pitch).toInt() + 1
                for (column in 0..columns) {
                    val x = column * pitch + drift
                    if (x in 0f..size.width) {
                        drawLine(line, Offset(x, 0f), Offset(x, size.height))
                    }
                }
                for (row in 0..rows) {
                    val y = row * pitch + drift
                    if (y in 0f..size.height) {
                        drawLine(line, Offset(0f, y), Offset(size.width, y))
                    }
                }
            }
        }
        DeckBackground.EMBLEM -> {
            Box(fill.background(colors.background)) {
                IknaBrandPatternBackdrop(animated = animated, intensity = if (preview) 1.35f else 0.72f)
            }
        }
        DeckBackground.DOTS -> {
            val phaseState = rememberBackdropPhaseState(animated, durationMillis = 10000, label = "dots-backdrop")
            Canvas(fill.background(colors.background)) {
                val pitch = (if (preview) 13.dp else 18.dp).toPx()
                val baseRadius = (if (preview) 1.6.dp else 1.35.dp).toPx()
                val columns = (size.width / pitch).toInt() + 1
                val rows = (size.height / pitch).toInt() + 1
                val angle = TAU * phaseState.value
                for (row in 0..rows) {
                    val y = row * pitch + pitch * 0.5f
                    if (y > size.height) break
                    for (col in 0..columns) {
                        val x = col * pitch + pitch * 0.5f
                        if (x > size.width) break
                        val wave = if (animated) 0.5f + 0.5f * sin(angle - row * 0.32f - col * 0.24f) else 0.45f
                        val isAccent = ((row * 7 + col * 11) % 19) == 0
                        val color = if (isAccent) {
                            colors.primary.copy(alpha = if (boost) 0.34f + 0.24f * wave else 0.10f + 0.14f * wave)
                        } else {
                            colors.onSurfaceVariant.copy(alpha = if (boost) 0.26f + 0.18f * wave else 0.08f + 0.10f * wave)
                        }
                        drawCircle(
                            color = color,
                            radius = baseRadius * (0.85f + 0.35f * wave),
                            center = Offset(x, y)
                        )
                    }
                }
            }
        }
        DeckBackground.DIAGONAL -> {
            val phaseState = rememberBackdropPhaseState(animated, durationMillis = 48000, label = "diagonal-backdrop")
            Canvas(fill.background(colors.background).clipToBounds()) {
                val pitch = (if (preview) 15.dp else 22.dp).toPx()
                // Every 6th line is accented, so drifting by 6 * pitch loops seamlessly.
                val drift = if (animated) phaseState.value * pitch * 6f else 0f
                val line = colors.onSurfaceVariant.copy(alpha = if (boost) 0.28f else 0.12f)
                val accentLine = colors.primary.copy(alpha = if (boost) 0.34f else 0.11f)
                val span = hypot(size.width, size.height) * 0.75f
                val count = ceil((span * 2f) / pitch).toInt() + 2
                val originY = size.height * 0.5f - (count / 2) * pitch
                rotate(degrees = -14f, pivot = Offset(size.width * 0.5f, size.height * 0.5f)) {
                    for (i in -6..count) {
                        val y = originY + i * pitch + drift
                        drawLine(
                            color = if (Math.floorMod(i, 6) == 0) accentLine else line,
                            start = Offset(size.width * 0.5f - span, y),
                            end = Offset(size.width * 0.5f + span, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
            }
        }
        DeckBackground.WAVES -> {
            val phaseState = rememberBackdropPhaseState(animated, durationMillis = 18000, label = "waves-backdrop")
            val wavePath = remember { Path() }
            Canvas(fill.background(colors.background).clipToBounds()) {
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)
                val layers = 4
                val stepPx = (w / 32f).coerceAtLeast(10f)
                val phase = phaseState.value
                for (layer in 0 until layers) {
                    val baseFrac = 0.42f + layer * 0.15f
                    val amp = (if (preview) 9.dp else 14.dp).toPx() * (0.7f + 0.25f * layer)
                    val speed = if (layer % 2 == 0) 1f else -1f
                    val shift = if (animated) TAU * phase * speed + layer * 1.4f else layer * 1.4f
                    wavePath.reset()
                    wavePath.moveTo(0f, h)
                    var x = 0f
                    while (x <= w + stepPx) {
                        val cx = x.coerceAtMost(w)
                        val y = h * baseFrac + sin((cx / w) * TAU * (1.15f + layer * 0.2f) + shift) * amp
                        if (x == 0f) wavePath.lineTo(0f, y) else wavePath.lineTo(cx, y)
                        x += stepPx
                    }
                    wavePath.lineTo(w, h)
                    wavePath.close()
                    val tint = if (layer == layers - 1) {
                        lerp(colors.background, colors.primary, if (boost) 0.24f else 0.09f)
                    } else {
                        lerp(
                            colors.background,
                            colors.onSurface,
                            if (boost) 0.09f + layer * 0.04f else 0.035f + layer * 0.018f
                        )
                    }
                    drawPath(wavePath, color = tint)
                }
            }
        }
    }
}

/** A dense, low-contrast, deterministic pixel grain for unused screen regions. */
@Composable
private fun IknaMemoryField(
    seed: Int,
    animated: Boolean = false,
    phaseState: State<Float>,
    preview: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val isPureBlack = colors.background.luminance() < 0.01f
    val ink = colors.onSurfaceVariant
    val accent = colors.primary
    val boost = if (preview || isPureBlack) 2.1f else 1f
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val pitch = 7.dp.toPx()
                val dot = 1.25.dp.toPx()
                val jitter = 0.45.dp.toPx()
                val columns = (size.width / pitch).toInt().coerceAtLeast(1)
                val rows = (size.height / pitch).toInt().coerceAtLeast(1)
                val firstRow = (rows * 0.24f).toInt().coerceAtMost(rows - 1)
                val maxCells = ((rows - firstRow).coerceAtLeast(0) * columns)
                // Flat primitive buffers avoid per-frame PRNG and object allocations.
                val xs = FloatArray(maxCells)
                val ys = FloatArray(maxCells)
                val ws = FloatArray(maxCells)
                val hs = FloatArray(maxCells)
                val alphas = FloatArray(maxCells)
                val phaseOffsets = FloatArray(maxCells)
                val accents = BooleanArray(maxCells)
                var count = 0
                var state = seed xor 0x4B1D5A77

                for (row in firstRow until rows) {
                    for (column in 0 until columns) {
                        state = fieldStep(state + row * 131 + column * 53)
                        if ((state ushr 28) >= 8) continue
                        val kind = (state ushr 4) and 15
                        val markWidth = when (kind) {
                            0, 1 -> dot * 3f
                            2, 3, 4 -> dot * 2f
                            else -> dot
                        }
                        val markHeight = when (kind) {
                            5 -> dot * 3f
                            6, 7 -> dot * 2f
                            else -> dot
                        }
                        val baseAlpha = when ((state ushr 24) and 3) {
                            0 -> 0.130f
                            1 -> 0.095f
                            else -> 0.065f
                        } * boost
                        xs[count] = (column * pitch + ((state ushr 8) and 3) * jitter)
                            .coerceIn(0f, (size.width - markWidth).coerceAtLeast(0f))
                        ys[count] = (row * pitch + ((state ushr 10) and 3) * jitter)
                        ws[count] = markWidth
                        hs[count] = markHeight
                        alphas[count] = baseAlpha
                        phaseOffsets[count] = -row * 0.18f - column * 0.11f + ((state ushr 12) and 7) * 0.4f
                        accents[count] = animated && ((state ushr 16) and 31) == 0
                        count++
                    }
                }
                val driftScale = dot * 0.85f
                val accentBase = if (isPureBlack) 0.14f else 0.04f
                val accentGain = if (isPureBlack) 0.24f else 0.14f

                onDrawBehind {
                    val angleBase = TAU * phaseState.value
                    for (i in 0 until count) {
                        val markHeight = hs[i]
                        val wave = if (animated) 0.5f + 0.5f * sin(angleBase + phaseOffsets[i]) else 0.5f
                        val color = if (accents[i]) {
                            accent.copy(alpha = (accentBase + accentGain * wave).coerceAtMost(0.45f))
                        } else {
                            val alpha = (if (animated) alphas[i] * (0.62f + 0.66f * wave) else alphas[i])
                                .coerceAtMost(0.42f)
                            ink.copy(alpha = alpha)
                        }
                        val driftY = if (animated) (wave - 0.5f) * driftScale else 0f
                        val y = (ys[i] + driftY).coerceIn(0f, (size.height - markHeight).coerceAtLeast(0f))
                        drawRect(
                            color = color,
                            topLeft = Offset(xs[i], y),
                            size = Size(ws[i], markHeight)
                        )
                    }
                }
            }
    )
}

/** A compact waiting lattice used instead of a dash or a blank chart. */
@Composable
fun IknaLatticePlaceholder(
    modifier: Modifier = Modifier,
    loading: Boolean = false
) {
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    val animated = LocalIknaMotionEnabled.current && loading
    val rounded = LocalIknaAppearanceVariant.current == IknaAppearanceVariant.ROUNDED
    val phaseState = rememberBackdropPhaseState(animated, durationMillis = 1500, label = "lattice-waiting")
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        val columns = 11
        val rows = 3
        val gap = 6.dp.toPx()
        val cell = ((size.width - gap * (columns - 1)) / columns).coerceAtMost(14.dp.toPx())
        val used = cell * columns + gap * (columns - 1)
        val left = (size.width - used) / 2f
        val rowStep = (size.height - cell) / (rows - 1)
        val corner = CornerRadius(if (rounded) 2.5.dp.toPx() else 0f)
        val phase = phaseState.value
        for (row in 0 until rows) {
            for (column in 0 until columns) {
                val present = ((column * 5 + row * 7) % 9 < 3) ||
                    (row == 1 && column in 3..7)
                if (!present) continue
                val baseAlpha = if (row == 1) 0.22f else 0.12f
                val wave = if (animated) {
                    0.5f + 0.5f * sin(TAU * phase - column * 0.55f - row * 0.35f)
                } else {
                    0f
                }
                val accentMix = if (loading) 0.58f else 0.40f
                val alphaBoost = if (loading) {
                    if (row == 1) 0.30f else 0.18f
                } else {
                    if (row == 1) 0.22f else 0.13f
                }
                val color = if (animated && row == 1) {
                    lerp(ink, accent, wave * accentMix).copy(alpha = baseAlpha + alphaBoost * wave)
                } else {
                    ink.copy(alpha = if (animated) baseAlpha + alphaBoost * wave else baseAlpha)
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left + column * (cell + gap), row * rowStep),
                    size = Size(cell, cell),
                    cornerRadius = corner
                )
            }
        }
    }
}

/** A tiny integer generator: deterministic on every Android and JVM version. */
private fun fieldStep(value: Int): Int {
    var x = value
    x = x xor (x shl 13)
    x = x xor (x ushr 17)
    x = x xor (x shl 5)
    return x
}
