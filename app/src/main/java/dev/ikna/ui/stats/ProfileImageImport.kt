package dev.ikna.ui.stats

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal enum class ProfileImageKind(
    val directory: String,
    val prefix: String,
    val sampleSide: Int,
    val width: Int,
    val height: Int,
    val quality: Int
) {
    AVATAR("avatars", "avatar-", 512, 256, 256, 95),
    BANNER("banners", "banner-", 1600, 1200, 360, 92)
}

/** The bounds pass returns null even for a valid image; only its dimensions matter. */
private fun decodeSampledBitmap(open: () -> InputStream?, sampleSide: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val input = open() ?: return null
    input.use { BitmapFactory.decodeStream(it, null, bounds) }
    val srcW = bounds.outWidth
    val srcH = bounds.outHeight
    if (srcW <= 0 || srcH <= 0) return null
    var sample = 1
    while (srcW / (sample * 2) >= sampleSide && srcH / (sample * 2) >= sampleSide) {
        sample *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    return open()?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
}

internal fun encodeProfileImage(
    kind: ProfileImageKind,
    output: OutputStream,
    open: () -> InputStream?
): Boolean {
    var image = decodeSampledBitmap(open, kind.sampleSide) ?: return false
    try {
        val targetRatio = kind.width.toDouble() / kind.height
        val srcRatio = image.width.toDouble() / image.height
        val (cropW, cropH) = if (srcRatio > targetRatio) {
            (image.height * targetRatio).toInt().coerceAtLeast(1) to image.height
        } else {
            image.width to (image.width / targetRatio).toInt().coerceAtLeast(1)
        }
        val sx = ((image.width - cropW) / 2).coerceAtLeast(0)
        val sy = ((image.height - cropH) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(image, sx, sy, cropW, cropH)
        if (cropped !== image) image.recycle()
        image = cropped
        val scaled = Bitmap.createScaledBitmap(image, kind.width, kind.height, true)
        if (scaled !== image) image.recycle()
        image = scaled
        return image.compress(Bitmap.CompressFormat.PNG, kind.quality, output)
    } finally {
        image.recycle()
    }
}

/** Publish a unique, complete PNG before retiring only this profile's previous app copy. */
internal suspend fun saveProfileImage(
    filesDir: File,
    kind: ProfileImageKind,
    previousPath: suspend () -> String,
    publish: suspend (String) -> Unit,
    encode: (OutputStream) -> Boolean
): Boolean = withContext(Dispatchers.IO) {
    try {
        val previous = File(previousPath())
        val dir = File(filesDir, kind.directory)
        if (!dir.isDirectory && !dir.mkdirs()) return@withContext false
        val candidate = File.createTempFile(kind.prefix, ".png", dir)
        var published = false
        try {
            // SettingsStore limits profile paths to 512 characters.
            if (candidate.absolutePath.length > 512) return@withContext false
            candidate.outputStream().use { output ->
                if (!encode(output)) return@withContext false
                output.fd.sync()
            }
            if (candidate.length() == 0L) return@withContext false
            currentCoroutineContext().ensureActive()
            // Cancellation after a successful preference edit must not delete its target.
            withContext(NonCancellable) {
                publish(candidate.absolutePath)
                published = true
            }
            if (previous != candidate && previous.parentFile == dir &&
                previous.name.matches(Regex("${kind.prefix}[0-9]+[.]png")) && previous.isFile
            ) {
                previous.delete()
            }
            true
        } finally {
            if (!published) candidate.delete()
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        false
    }
}
