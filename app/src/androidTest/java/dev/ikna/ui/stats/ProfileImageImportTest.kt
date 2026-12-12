package dev.ikna.ui.stats

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayOutputStream
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileImageImportTest {
    @Test
    fun validBoundsReopenTheSourceAndPreserveCenterCropAndDimensions() {
        val pixels = IntArray(800 * 400) { i ->
            if (i % 800 in 200..599 && i / 800 in 80..319) Color.GREEN else Color.RED
        }
        val image = Bitmap.createBitmap(pixels, 800, 400, Bitmap.Config.ARGB_8888)
        val bytes = ByteArrayOutputStream()
        try {
            assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, bytes))
        } finally {
            image.recycle()
        }
        val source = bytes.toByteArray()
        for (kind in ProfileImageKind.entries) {
            val output = ByteArrayOutputStream()
            var opens = 0
            assertTrue(encodeProfileImage(kind, output) { opens++; source.inputStream() })
            assertEquals(2, opens)
            val result = checkNotNull(BitmapFactory.decodeByteArray(output.toByteArray(), 0, output.size()))
            try {
                val avatar = kind == ProfileImageKind.AVATAR
                assertEquals(if (avatar) 256 else 1200, result.width)
                assertEquals(if (avatar) 256 else 360, result.height)
                assertEquals(Color.GREEN, result.getPixel(result.width / 2, result.height / 2))
                assertEquals(if (avatar) Color.GREEN else Color.RED, result.getPixel(8, result.height / 2))
                assertEquals(if (avatar) Color.RED else Color.GREEN, result.getPixel(result.width / 2, 8))
            } finally {
                result.recycle()
            }
        }
    }

    @Test
    fun unreadableSourceDoesNotEncodeAnImage() {
        val output = ByteArrayOutputStream()
        var opens = 0
        assertFalse(encodeProfileImage(ProfileImageKind.AVATAR, output) {
            opens++
            byteArrayOf(1, 2, 3).inputStream()
        })
        assertEquals(1, opens)
        assertEquals(0, output.size())
    }
}
