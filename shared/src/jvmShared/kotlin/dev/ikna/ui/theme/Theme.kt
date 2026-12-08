package dev.ikna.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.ikna.data.prefs.APP_ICON_FOLLOW_PALETTE
import dev.ikna.data.prefs.DEFAULT_PALETTE_ID
import dev.ikna.data.prefs.FontStore
import dev.ikna.data.prefs.FontMode
import dev.ikna.data.prefs.IknaAppearanceVariant
import dev.ikna.data.prefs.IknaSettings
import dev.ikna.data.prefs.ThemeMode
import kotlin.math.abs
import kotlin.math.min

/*
 * Paper and ink, one accent, right angles.
 *
 * What this deliberately is not: a Material 3 default. No dynamic colour from
 * the wallpaper, no rounded corners, no elevation tints, no green/red pair on
 * the answer buttons. Punishment colours are a bad idea for anyone and a worse
 * one here.
 *
 * A theme is exactly four colours — background, ink, muted, accent — and
 * everything else is derived from them. That is not minimalism for its own sake:
 * it is what makes a user-defined theme possible at all. The old file also kept
 * four colours as top-level constants shared by both schemes, which is why the
 * light theme came out brown: a muted warm grey that works on near-black is a
 * brown smudge on paper, and it was the same value in both.
 */

// ---- danger ----------------------------------------------------------------
//
// Reserved for destructive controls only: wiping data, starting over.
//
// Deliberately not part of [IknaPalette] — "this one is dangerous" has to
// survive any colour scheme, including one the user invented. But it cannot be a
// single constant either, and the old one proved it twice over:
//
// #B44A34 measured 3.5:1 on every dark background the app ships, which is below
// the line for text and was the least readable colour in the product — on the one
// control where a misread is unrecoverable. So there are two, one per lighting.
//
// And a red warning stops being a warning next to a warm accent: on the default
// palette the ember accent and any red are the same colour to a glance, so
// "стереть всё" would look like an ordinary button. When the accent is that
// close in hue, danger is carried by the word and the frame instead, and the
// colour steps back to ink. Colour was never allowed to be the only carrier of
// meaning anyway.
private val DangerOnDark = Color(0xFFFF7A66)
private val DangerOnLight = Color(0xFF962A17)

private const val DANGER_HUE = 8f
private const val DANGER_HUE_GUARD = 26f
private const val DANGER_MIN_SATURATION = 0.35f

/** The colour of a destructive control under this palette. */
fun dangerFor(palette: IknaPalette): Color {
    if (clashesWithDanger(palette.accent)) return palette.ink
    return if (palette.light) DangerOnLight else DangerOnDark
}

/** True when the accent is close enough to the danger red to be mistaken for it. */
fun clashesWithDanger(accent: Color): Boolean {
    val (hue, saturation) = hueAndSaturation(accent)
    if (saturation < DANGER_MIN_SATURATION) return false
    val distance = abs(hue - DANGER_HUE)
    return min(distance, 360f - distance) < DANGER_HUE_GUARD
}

/**
 * Hue in degrees and saturation, computed rather than taken from the platform:
 * android.graphics.Color is not available in a unit test, and this rule is
 * asserted by one.
 */
fun hueAndSaturation(color: Color): Pair<Float, Float> {
    val r = color.red
    val g = color.green
    val b = color.blue
    val high = maxOf(r, g, b)
    val low = minOf(r, g, b)
    val span = high - low
    if (span <= 0f || high <= 0f) return 0f to 0f
    val raw = when (high) {
        r -> 60f * ((g - b) / span)
        g -> 60f * ((b - r) / span + 2f)
        else -> 60f * ((r - g) / span + 4f)
    }
    val hue = ((raw % 360f) + 360f) % 360f
    return hue to (span / high)
}

/**
 * A whole theme.
 *
 * Four colours in, everything else out. Panel and line are mixed from the first
 * two rather than picked, so a custom theme cannot end up with a panel that is
 * invisible against its own background.
 */
data class IknaPalette(
    val background: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color
) {
    /** Surfaces that need to be a step away from the background. */
    val panel: Color get() = mix(background, ink, 0.07f)

    /** Borders and rules. */
    val line: Color get() = mix(background, ink, 0.28f)

    /** Drives the colour scheme choice and the system bar icons. */
    val light: Boolean get() = isLight(background)
}

/**
 * A palette and both of its lightings.
 *
 * The pair is authored by hand, not derived. The second lighting is grey: the
 * same room poured in concrete. The greys carry a whisper of the palette's hue
 * so twelve palettes do not collapse into one, the ink is a soft light grey
 * rather than white. The accent keeps the dark palette's recognisable colour
 * on the grey field, and white itself appears no more often than it does in
 * the dark lighting.
 *
 * The name is a key in the string catalogue, so palettes are translated like
 * everything else in the interface.
 */
data class IknaPaletteSpec(
    val id: String,
    val nameKey: String,
    val dark: IknaPalette,
    val grey: IknaPalette
) {
    fun palette(grey: Boolean): IknaPalette = if (grey) this.grey else this.dark
}

/**
 * Every palette the app ships, in the order they are offered.
 *
 * Each one is a hue in the background with a grey second lighting of the same
 * hue — one brand in two lightings. "Ноль" is the exception on purpose: pure
 * black in dark lighting and pure grey in the grey one. Its recognisable part
 * is the absence of hue, not an obligation to draw blinding white fills.
 *
 * Every entry here is asserted readable, in both lightings, by PaletteTest.
 */
val IknaPalettes: List<IknaPaletteSpec> = listOf(
    // Чернила. Soft slate-navy paper with a muted terracotta-coral accent.
    IknaPaletteSpec(
        id = "ink",
        nameKey = "set.118",
        dark = IknaPalette(
            background = Color(0xFF141926),
            ink = Color(0xFFDDE3EE),
            muted = Color(0xFF8895AC),
            accent = Color(0xFFE38D76)
        ),
        grey = IknaPalette(
            background = Color(0xFF272933),
            ink = Color(0xFFDFE5F0),
            muted = Color(0xFF9BA7BC),
            accent = Color(0xFFEC9A84)
        )
    ),
    // Библиотека. Soft bottle-green reading room with warm antique brass.
    IknaPaletteSpec(
        id = "library",
        nameKey = "set.117",
        dark = IknaPalette(
            background = Color(0xFF141C17),
            ink = Color(0xFFDFE6DC),
            muted = Color(0xFF889B8E),
            accent = Color(0xFFD7B26E)
        ),
        grey = IknaPalette(
            background = Color(0xFF222C26),
            ink = Color(0xFFE0E8E2),
            muted = Color(0xFF98AB9E),
            accent = Color(0xFFE2BE7A)
        )
    ),
    // Уголь. Warm burnt earth and a restrained ember glow.
    IknaPaletteSpec(
        id = "ember",
        nameKey = "set.116",
        dark = IknaPalette(
            background = Color(0xFF1E1612),
            ink = Color(0xFFE9DFD4),
            muted = Color(0xFF9E8A7C),
            accent = Color(0xFFDE7E57)
        ),
        grey = IknaPalette(
            background = Color(0xFF2D2521),
            ink = Color(0xFFEAE1D8),
            muted = Color(0xFFAA998D),
            accent = Color(0xFFE88E68)
        )
    ),
    // Слива. Velvet aubergine paired with soft sage-mint.
    IknaPaletteSpec(
        id = "plum",
        nameKey = "set.119",
        dark = IknaPalette(
            background = Color(0xFF1B1522),
            ink = Color(0xFFE5DFEB),
            muted = Color(0xFF94889F),
            accent = Color(0xFF72C5A8)
        ),
        grey = IknaPalette(
            background = Color(0xFF2B2531),
            ink = Color(0xFFE7E0EE),
            muted = Color(0xFFA396B0),
            accent = Color(0xFF82D1B5)
        )
    ),
    // Роза. Muted wine-dark surface with dusty rose accent.
    IknaPaletteSpec(
        id = "rose",
        nameKey = "set.125",
        dark = IknaPalette(
            background = Color(0xFF1F151B),
            ink = Color(0xFFECE0E6),
            muted = Color(0xFFA48895),
            accent = Color(0xFFDF8AB0)
        ),
        grey = IknaPalette(
            background = Color(0xFF2F242A),
            ink = Color(0xFFECE1E7),
            muted = Color(0xFFB096A2),
            accent = Color(0xFFEA98BC)
        )
    ),
    // Иней. Calm slate-blue field with muted teal accent.
    IknaPaletteSpec(
        id = "frost",
        nameKey = "set.126",
        dark = IknaPalette(
            background = Color(0xFF181F2D),
            ink = Color(0xFFD5DFEE),
            muted = Color(0xFF8E9EB8),
            accent = Color(0xFF74B2B8)
        ),
        grey = IknaPalette(
            background = Color(0xFF2A2C35),
            ink = Color(0xFFDAE3F0),
            muted = Color(0xFF9AA8BF),
            accent = Color(0xFF84C2C8)
        )
    ),
    // Фосфор. Softened monochrome sage-phosphor for long dark sessions without glare.
    IknaPaletteSpec(
        id = "phosphor",
        nameKey = "set.127",
        dark = IknaPalette(
            background = Color(0xFF111A14),
            ink = Color(0xFFCBE8D4),
            muted = Color(0xFF7EA88C),
            accent = Color(0xFF6EC98E)
        ),
        grey = IknaPalette(
            background = Color(0xFF202A24),
            ink = Color(0xFFD2ECDA),
            muted = Color(0xFF8EB39A),
            accent = Color(0xFF7ED49C)
        )
    ),
    // Ноль. Pure neutral monochrome softened off absolute black/white so eyes never strain.
    IknaPaletteSpec(
        id = "zero",
        nameKey = "set.120",
        dark = IknaPalette(
            background = Color(0xFF121212),
            ink = Color(0xFFE2E2E2),
            muted = Color(0xFF969696),
            accent = Color(0xFFC8C8C8)
        ),
        grey = IknaPalette(
            background = Color(0xFF262626),
            ink = Color(0xFFE5E5E5),
            muted = Color(0xFFA2A2A2),
            accent = Color(0xFFD2D2D2)
        )
    ),
    // Кофе (default, stored under the neutral id). Warm charcoal-espresso paper with
    // soft parchment ink and clay-terracotta accent — comfortable for hours of reading.
    IknaPaletteSpec(
        id = "neutral",
        nameKey = "set.121",
        dark = IknaPalette(
            background = Color(0xFF1E1D1A),
            ink = Color(0xFFE6E1D6),
            muted = Color(0xFF9D968A),
            accent = Color(0xFFD97757)
        ),
        grey = IknaPalette(
            background = Color(0xFF2B2926),
            ink = Color(0xFFEBE6DC),
            muted = Color(0xFFABA498),
            accent = Color(0xFFE28566)
        )
    ),
    // Ультрафиолет. Soft dusk-violet surface with calm lavender ink accent.
    IknaPaletteSpec(
        id = "ultraviolet",
        nameKey = "set.141",
        dark = IknaPalette(
            background = Color(0xFF181426),
            ink = Color(0xFFE6DFF2),
            muted = Color(0xFF9A8DB5),
            accent = Color(0xFFB494E8)
        ),
        grey = IknaPalette(
            background = Color(0xFF282632),
            ink = Color(0xFFE8E1F4),
            muted = Color(0xFFA497BC),
            accent = Color(0xFFC1A3F0)
        )
    ),
    // Лагуна. Calm deep teal paper with soft seafoam accent.
    IknaPaletteSpec(
        id = "lagoon",
        nameKey = "set.142",
        dark = IknaPalette(
            background = Color(0xFF111E1D),
            ink = Color(0xFFD9ECE8),
            muted = Color(0xFF85A39E),
            accent = Color(0xFF75C8B5)
        ),
        grey = IknaPalette(
            background = Color(0xFF212A2C),
            ink = Color(0xFFDCEEEB),
            muted = Color(0xFF92ABA7),
            accent = Color(0xFF84D4C1)
        )
    ),
    // Moss keeps the stored cobalt id so an existing selection follows the new colors.
    IknaPaletteSpec(
        id = "cobalt",
        nameKey = "set.143",
        dark = IknaPalette(
            background = Color(0xFF161B15),
            ink = Color(0xFFE1E8DC),
            muted = Color(0xFF8F9D89),
            accent = Color(0xFFA7C97E)
        ),
        grey = IknaPalette(
            background = Color(0xFF222621),
            ink = Color(0xFFE4EBDF),
            muted = Color(0xFF9CA997),
            accent = Color(0xFFB3D38A)
        )
    )
)

/** The palette behind a stored id. Anything unknown resolves to the default. */
fun paletteSpec(id: String): IknaPaletteSpec =
    IknaPalettes.firstOrNull { it.id == id }
        ?: IknaPalettes.first { it.id == DEFAULT_PALETTE_ID }

/**
 * Resolved built-in palette id for the app icon (used by Android launcher aliases
 * and as the swatch identity in settings).
 */
fun resolveAppIconPaletteId(settings: IknaSettings): String {
    val target = if (settings.appIconId == APP_ICON_FOLLOW_PALETTE) {
        settings.paletteId
    } else {
        settings.appIconId
    }
    return paletteSpec(target).id
}

/**
 * Resolved colours for the runtime app icon (used by the desktop window/taskbar
 * icon and settings preview). Follows custom colours when [APP_ICON_FOLLOW_PALETTE]
 * is active alongside [ThemeMode.CUSTOM].
 */
fun resolveAppIconPalette(settings: IknaSettings): IknaPalette {
    if (settings.appIconId == APP_ICON_FOLLOW_PALETTE && settings.theme == ThemeMode.CUSTOM) {
        return customPaletteOf(settings)
    }
    return paletteSpec(resolveAppIconPaletteId(settings)).dark
}

/** The app's own palette. */
val DefaultPaletteSpec: IknaPaletteSpec get() = paletteSpec(DEFAULT_PALETTE_ID)

val DarkPalette: IknaPalette get() = DefaultPaletteSpec.dark

val GreyPalette: IknaPalette get() = DefaultPaletteSpec.grey

private fun mix(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f
)

/** The user's four colours, as stored. */
fun customPaletteOf(settings: IknaSettings): IknaPalette = IknaPalette(
    background = Color(settings.customBackground),
    ink = Color(settings.customInk),
    muted = Color(settings.customMuted),
    accent = Color(settings.customAccent)
)

/**
 * The palette to paint with. Used by the theme and by the system bars.
 *
 * Two independent choices meet here: which palette (the app's identity, the
 * user's to pick) and how it is lit (dark, grey, or whatever the phone is doing
 * right now). Only the second one is allowed to change by itself.
 *
 * systemDark defaults to true so that a caller with no window — a preview, a
 * test — gets the dark lighting rather than a compile error.
 */
fun paletteFor(settings: IknaSettings, systemDark: Boolean = true): IknaPalette {
    val spec = paletteSpec(settings.paletteId)
    return when (settings.theme) {
        ThemeMode.DARK -> spec.dark
        ThemeMode.GREY -> spec.grey
        ThemeMode.SYSTEM -> spec.palette(grey = !systemDark)
        ThemeMode.CUSTOM -> customPaletteOf(settings)
    }
}

/** Grey lighting is a mode, not a light-background luminance classification. */
fun palettePreviewUsesGrey(settings: IknaSettings, systemDark: Boolean = true): Boolean =
    when (settings.theme) {
        ThemeMode.DARK -> false
        ThemeMode.GREY -> true
        ThemeMode.SYSTEM -> !systemDark
        // A custom scheme has no authored lighting; retain its brightness-based
        // preview choice without misclassifying the authored grey palettes.
        ThemeMode.CUSTOM -> isLight(customPaletteOf(settings).background)
    }

/**
 * Every Material slot the app actually reads, filled from four colours.
 *
 * onSurfaceVariant is the muted colour and outline is the line colour, so a
 * screen never has to import a constant to draw secondary text — which is what
 * made the old palette impossible to theme.
 */
private fun schemeOf(p: IknaPalette, controls: IknaControlColors) = if (p.light) {
    lightColorScheme(
        primary = p.accent,
        onPrimary = p.background,
        primaryContainer = controls.fill,
        onPrimaryContainer = controls.label,
        secondary = p.accent,
        onSecondary = p.background,
        secondaryContainer = controls.fill,
        onSecondaryContainer = controls.label,
        background = p.background,
        onBackground = p.ink,
        surface = p.panel,
        onSurface = p.ink,
        surfaceVariant = p.panel,
        onSurfaceVariant = p.muted,
        outline = p.line,
        outlineVariant = p.line,
        error = dangerFor(p),
        onError = p.background
    )
} else {
    darkColorScheme(
        primary = p.accent,
        onPrimary = p.background,
        primaryContainer = controls.fill,
        onPrimaryContainer = controls.label,
        secondary = p.accent,
        onSecondary = p.background,
        secondaryContainer = controls.fill,
        onSecondaryContainer = controls.label,
        background = p.background,
        onBackground = p.ink,
        surface = p.panel,
        onSurface = p.ink,
        surfaceVariant = p.panel,
        onSurfaceVariant = p.muted,
        outline = p.line,
        outlineVariant = p.line,
        error = dangerFor(p),
        onError = p.background
    )
}

/**
 * Geologica is Ikna's default voice: geometric enough to belong beside the
 * square chrome, but less anonymous than the platform sans. The middle weights
 * are deliberate; body text must not look hairline-thin and headings do not need
 * a 700/800 jump when their size already creates hierarchy.
 *
 * IBM Plex Mono is reserved for service labels and data. It gives counters,
 * percentages and times stable tabular rhythm without turning prose into a
 * developer console.
 */
private val Geologica by lazy { iknaGeologicaFontFamily() }
private val PlexMonoMedium by lazy { iknaPlexMonoMediumFontFamily() }
private val PlexMonoSemiBold by lazy { iknaPlexMonoSemiBoldFontFamily() }

private val WeightBody = FontWeight.Medium
private val WeightBodySmall = FontWeight.Normal
private val WeightTitle = FontWeight.Medium
private val WeightHeadline = FontWeight.SemiBold
private val WeightDisplay = FontWeight.SemiBold

private val IknaTypography by lazy {
    Typography(
        displayLarge = TextStyle(
            fontFamily = Geologica,
            fontSize = 46.sp,
            lineHeight = 52.sp,
            fontWeight = WeightDisplay,
            letterSpacing = (-1.0).sp
        ),
        displayMedium = TextStyle(
            fontFamily = Geologica,
            fontSize = 38.sp,
            lineHeight = 44.sp,
            fontWeight = WeightDisplay,
            letterSpacing = (-0.7).sp
        ),
        displaySmall = TextStyle(
            fontFamily = Geologica,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            fontWeight = WeightDisplay,
            letterSpacing = (-0.4).sp
        ),
        headlineLarge = TextStyle(fontFamily = Geologica, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = WeightHeadline),
        headlineMedium = TextStyle(fontFamily = Geologica, fontSize = 25.sp, lineHeight = 32.sp, fontWeight = WeightHeadline),
        headlineSmall = TextStyle(fontFamily = Geologica, fontSize = 20.sp, lineHeight = 27.sp, fontWeight = WeightHeadline),
        titleLarge = TextStyle(fontFamily = Geologica, fontSize = 18.sp, lineHeight = 26.sp, fontWeight = WeightTitle),
        titleMedium = TextStyle(fontFamily = Geologica, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = WeightTitle),
        titleSmall = TextStyle(fontFamily = Geologica, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = WeightTitle),
        bodyLarge = TextStyle(fontFamily = Geologica, fontSize = 17.sp, lineHeight = 25.sp, fontWeight = WeightBody),
        bodyMedium = TextStyle(fontFamily = Geologica, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = WeightBody),
        bodySmall = TextStyle(fontFamily = Geologica, fontSize = 13.sp, lineHeight = 19.sp, fontWeight = WeightBodySmall),
        labelLarge = TextStyle(
            fontFamily = PlexMonoMedium,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.1.sp
        ),
        labelMedium = TextStyle(
            fontFamily = PlexMonoMedium,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.4.sp
        ),
        labelSmall = TextStyle(
            fontFamily = PlexMonoMedium,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.6.sp
        )
    )
}

/** Stable data figures: medium for inline counts, semibold only for large focal values. */
fun iknaNumberStyle(base: TextStyle, strong: Boolean = false): TextStyle = base.copy(
    fontFamily = if (strong) PlexMonoSemiBold else PlexMonoMedium,
    fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Medium,
    letterSpacing = 0.sp
)

/** Every corner in the app is a right angle. This is the whole shape system. */
private val Square = RoundedCornerShape(0.dp)

private val IknaShapes = Shapes(
    extraSmall = Square,
    small = Square,
    medium = Square,
    large = Square,
    extraLarge = Square
)

/**
 * The rounded mirror of the angular system (Track J, variant 2). One component
 * tree serves both: every corner-owning surface reads the variant, nothing is
 * forked. The pixel signatures - lattice marks, progress cells, deck seals,
 * the wordmark - stay square in both variants on purpose.
 */
private fun shapesFor(variant: IknaAppearanceVariant): Shapes = when (variant) {
    IknaAppearanceVariant.ANGULAR -> IknaShapes
    IknaAppearanceVariant.ROUNDED -> Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(8.dp),
        large = RoundedCornerShape(12.dp),
        extraLarge = RoundedCornerShape(12.dp)
    )
}

val LocalIknaAppearanceVariant = staticCompositionLocalOf { IknaAppearanceVariant.ROUNDED }
val LocalIknaDeckBackgroundAnimated = staticCompositionLocalOf { true }

private val Rounded5 = RoundedCornerShape(5.dp)
private val Rounded6 = RoundedCornerShape(6.dp)
private val Rounded8 = RoundedCornerShape(8.dp)
private val Rounded12 = RoundedCornerShape(12.dp)

/** Compact nested items: deck seals, segmented inner thumbs, badges, tags, swatches. */
@Composable
fun iknaCompactShape(): Shape = when (LocalIknaAppearanceVariant.current) {
    IknaAppearanceVariant.ANGULAR -> Square
    IknaAppearanceVariant.ROUNDED -> Rounded6
}

/** Chips, buttons, fields, notices, tiles: the unified control corner of the variant. */
@Composable
fun iknaControlShape(): Shape = when (LocalIknaAppearanceVariant.current) {
    IknaAppearanceVariant.ANGULAR -> Square
    IknaAppearanceVariant.ROUNDED -> Rounded8
}

/** Content blocks, cards, groups, panels, avatars: the unified surface corner. */
@Composable
fun iknaCardShape(): Shape = when (LocalIknaAppearanceVariant.current) {
    IknaAppearanceVariant.ANGULAR -> Square
    IknaAppearanceVariant.ROUNDED -> Rounded12
}

/** Palette tiles and other mid-size squares, aligned with controls. */
@Composable
fun iknaTileShape(): Shape = when (LocalIknaAppearanceVariant.current) {
    IknaAppearanceVariant.ANGULAR -> Square
    IknaAppearanceVariant.ROUNDED -> Rounded8
}

/** Window chrome hover fills. */
@Composable
fun iknaWindowShape(): Shape = when (LocalIknaAppearanceVariant.current) {
    IknaAppearanceVariant.ANGULAR -> Square
    IknaAppearanceVariant.ROUNDED -> Rounded8
}

/** The toggle track: matches control geometry instead of mixing capsules with rectangles. */
@Composable
fun iknaToggleTrackShape(): Shape = when (LocalIknaAppearanceVariant.current) {
    IknaAppearanceVariant.ANGULAR -> Square
    IknaAppearanceVariant.ROUNDED -> Rounded8
}

/** The toggle knob inside the track (concentric with the 8dp outer track). */
@Composable
fun iknaKnobShape(): Shape = when (LocalIknaAppearanceVariant.current) {
    IknaAppearanceVariant.ANGULAR -> Square
    IknaAppearanceVariant.ROUNDED -> Rounded5
}

/**
 * The signal frame hugs its host control, so its radius follows the variant:
 * in the angular system the frames keep their calibrated values, in the
 * rounded one they match the host corner.
 */
@Composable
fun iknaFrameRadius(rounded: Dp, angular: Dp): Dp = when (LocalIknaAppearanceVariant.current) {
    IknaAppearanceVariant.ANGULAR -> angular
    IknaAppearanceVariant.ROUNDED -> rounded
}

/**
 * The selected main face changes prose/content roles only. Labels and data stay
 * in Plex Mono so switching to a custom font does not destroy the
 * numeric rhythm that belongs to Ikna itself.
 */
private fun typographyOf(content: FontFamily?): Typography {
    val main = content ?: Geologica
    val base = IknaTypography
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = main),
        displayMedium = base.displayMedium.copy(fontFamily = main),
        displaySmall = base.displaySmall.copy(fontFamily = main),
        headlineLarge = base.headlineLarge.copy(fontFamily = main),
        headlineMedium = base.headlineMedium.copy(fontFamily = main),
        headlineSmall = base.headlineSmall.copy(fontFamily = main),
        titleLarge = base.titleLarge.copy(fontFamily = main),
        titleMedium = base.titleMedium.copy(fontFamily = main),
        titleSmall = base.titleSmall.copy(fontFamily = main),
        bodyLarge = base.bodyLarge.copy(fontFamily = main),
        bodyMedium = base.bodyMedium.copy(fontFamily = main),
        bodySmall = base.bodySmall.copy(fontFamily = main)
    )
}

/** Resolve the user's main-face choice, with Geologica as the safe fallback. */
@Composable
fun rememberContentFont(mode: FontMode, fontName: String): FontFamily {
    return remember(mode, fontName) {
        when (mode) {
            FontMode.GEOLOGICA -> Geologica
            FontMode.CUSTOM -> {
                val file = FontStore.file()
                if (!file.exists() || file.length() <= 0) Geologica
                else runCatching { iknaFontFamily(file) }.getOrDefault(Geologica)
            }
        }
    }
}

/** Current theme colors for surfaces that use palette tokens directly. */
val LocalIknaPalette = compositionLocalOf { DarkPalette }

@Composable
fun IknaTheme(
    palette: IknaPalette = DarkPalette,
    contentFont: FontFamily? = null,
    motionEnabled: Boolean = true,
    deckBackgroundAnimated: Boolean = true,
    uiSoundsEnabled: Boolean = true,
    appearanceVariant: IknaAppearanceVariant = IknaAppearanceVariant.ROUNDED,
    content: @Composable () -> Unit
) {
    val transition = remember(motionEnabled) {
        if (motionEnabled) tween<Color>(durationMillis = 160, easing = FastOutSlowInEasing) else snap()
    }
    // Reset an in-flight transition when motion or background polarity changes
    // so dark<->light custom switches never dip through low-contrast mid-grey frames.
    val animatedPalette = key(motionEnabled, palette.light) {
        val animBg by animateColorAsState(palette.background, transition, label = "palette-background")
        val animInk by animateColorAsState(palette.ink, transition, label = "palette-ink")
        val animMuted by animateColorAsState(palette.muted, transition, label = "palette-muted")
        val animAccent by animateColorAsState(palette.accent, transition, label = "palette-accent")
        if (motionEnabled) IknaPalette(animBg, animInk, animMuted, animAccent) else palette
    }
    val controls = remember(animatedPalette) { controlColors(animatedPalette) }
    val scheme = remember(animatedPalette, controls) { schemeOf(animatedPalette, controls) }
    val signalFrameCoordinator = rememberSignalFrameCoordinator(motionEnabled)
    iknaUiSoundsLiveGate.set(uiSoundsEnabled)
    MaterialTheme(
        colorScheme = scheme,
        typography = remember(contentFont) { typographyOf(contentFont) },
        shapes = remember(appearanceVariant) { shapesFor(appearanceVariant) }
    ) {
        // Two defaults were quietly overriding the whole palette.
        //
        // Nothing in the tree ever painted the window. There is no Surface
        // anywhere — deliberately, it is a Material 3 component — so what showed
        // through was the Android window background from Theme.Material, a warm
        // dark grey. The light theme was computed correctly and then never
        // reached the screen: what the eye got was that grey plus the blue
        // accent, which is exactly "brown with blue".
        //
        // And LocalContentColor falls back to black when no Surface provides it,
        // so every Text that did not name a colour — the screen titles, most of
        // all — rendered black on both themes.
        //
        // Both are fixed here once, for every screen, instead of per call site.
        CompositionLocalProvider(
            LocalContentColor provides animatedPalette.ink,
            LocalIknaPalette provides animatedPalette,
            LocalIknaControlColors provides controls,
            LocalIknaMotionEnabled provides motionEnabled,
            LocalIknaDeckBackgroundAnimated provides (motionEnabled && deckBackgroundAnimated),
            LocalIknaSoundFeedback provides if (uiSoundsEnabled) LiveIknaSoundFeedback else NoOpIknaSoundFeedback,
            LocalIknaAppearanceVariant provides appearanceVariant,
            LocalSignalFrameCoordinator provides signalFrameCoordinator
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scheme.background)
            ) {
                content()
                // OUTER Signal Frames live above the screen tree so scroll,
                // transition and tight-row clipping cannot cut off one side.
                // INNER frames still draw locally inside their own hit target.
                SignalFrameOverlay(signalFrameCoordinator)
            }
        }
    }
}
