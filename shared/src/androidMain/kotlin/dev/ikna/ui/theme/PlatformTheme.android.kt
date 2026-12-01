package dev.ikna.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import dev.ikna.shared.R
import java.io.File

actual fun iknaFontFamily(file: File): FontFamily = FontFamily(Font(file))
actual fun iknaGeologicaFontFamily(): FontFamily = FontFamily(
    Font(R.font.geologica_regular, weight = FontWeight.Normal),
    Font(R.font.geologica_medium, weight = FontWeight.Medium),
    Font(R.font.geologica_semibold, weight = FontWeight.SemiBold)
)
actual fun iknaPlexMonoMediumFontFamily(): FontFamily =
    FontFamily(Font(R.font.ibm_plex_mono_medium, weight = FontWeight.Medium))
actual fun iknaPlexMonoSemiBoldFontFamily(): FontFamily =
    FontFamily(Font(R.font.ibm_plex_mono_semibold, weight = FontWeight.SemiBold))

@Composable
actual fun iknaWordmarkPainter(): Painter = painterResource(R.drawable.ikna_wordmark)

@Composable
actual fun iknaWordmarkAccentPainter(): Painter = painterResource(R.drawable.ikna_wordmark_accent)

@Composable
actual fun iknaReadingCatPainter(): Painter {
    val bitmap = ImageBitmap.imageResource(R.drawable.ikna_reading_cat)
    return remember(bitmap) {
        // Android collapses non-None filter qualities to bilinear. Request the
        // native renderer's downscale levels as well; the source pixels stay intact.
        bitmap.asAndroidBitmap().setHasMipMap(true)
        BitmapPainter(bitmap, filterQuality = FilterQuality.Medium)
    }
}

actual fun Modifier.iknaPointerHand(): Modifier = this
