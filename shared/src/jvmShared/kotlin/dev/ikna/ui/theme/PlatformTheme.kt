package dev.ikna.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontFamily
import java.io.File

/**
 * Loading a font file from disk. Android and the desktop both do it, with the
 * same argument and the same result, from two different packages.
 */
expect fun iknaFontFamily(file: File): FontFamily

/** Product typefaces shipped as verified repository resources on both platforms. */
expect fun iknaGeologicaFontFamily(): FontFamily
expect fun iknaPlexMonoMediumFontFamily(): FontFamily
expect fun iknaPlexMonoSemiBoldFontFamily(): FontFamily

/**
 * Transparent masks for the in-app wordmark. Android loads drawable resources;
 * desktop loads the same PNGs from the classpath. Wordmark.kt applies the active
 * palette to them identically on both platforms.
 */
@Composable
expect fun iknaWordmarkPainter(): Painter

@Composable
expect fun iknaWordmarkAccentPainter(): Painter

/** Shared transparent reading-cat artwork, recoloured by ReadingCat.kt. */
@Composable
expect fun iknaReadingCatPainter(): Painter

/** Hand hover cursor on desktop pointer devices; no-op on touch platforms. */
expect fun Modifier.iknaPointerHand(): Modifier
