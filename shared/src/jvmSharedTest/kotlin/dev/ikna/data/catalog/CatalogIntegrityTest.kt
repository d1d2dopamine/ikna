package dev.ikna.data.catalog

import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.zip.GZIPOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CatalogIntegrityTest {
    private val deck = CatalogDeck("dev", "DEV", "en", "ru", file = "dev.jsonl")
    private val text = "Значение 🧩\n"
    private val raw = text.toByteArray()

    private fun gzip(bytes: ByteArray): ByteArray = ByteArrayOutputStream().also { out ->
        GZIPOutputStream(out).use { it.write(bytes) }
    }.toByteArray()

    @Test
    fun readerCountsUtf8BytesNotCharacters() {
        assertEquals(text, readCatalogText(raw.inputStream(), raw.size))
        assertNull(readCatalogText(raw.inputStream(), raw.size - 1))
        assertNull(readCatalogText(raw.inputStream(), raw.size, raw.size + 1L))
        assertNull(readCatalogText(raw.inputStream(), raw.size + 1, raw.size + 1L))
        assertNull(readCatalogText(byteArrayOf(0xc3.toByte()).inputStream(), 10))
    }

    @Test
    fun knownSizesAndFingerprintDescribeDifferentStages() {
        val asset = gzip(raw)
        val hash = MessageDigest.getInstance("SHA-256").digest(asset).joinToString("") { "%02x".format(it) }
        val pin = deck.copy(file = "dev.jsonl.gz", compression = "gzip", sha256 = hash,
            sizeBytes = asset.size.toLong(), uncompressedSizeBytes = raw.size.toLong())
        assertEquals(text, decodeCatalogDeckBytes(asset, pin))
        for (delta in listOf(-1L, 1L)) {
            assertNull(decodeCatalogDeckBytes(asset, pin.copy(sizeBytes = asset.size + delta)))
            assertNull(decodeCatalogDeckBytes(asset, pin.copy(uncompressedSizeBytes = raw.size + delta)))
        }
        // A timestamp byte changes the downloaded file but not the uncompressed text.
        val changed = asset.copyOf().apply { this[4] = (this[4].toInt() xor 1).toByte() }
        assertEquals(text, decodeCatalogDeckBytes(changed, pin.copy(sha256 = "")))
        assertNull(decodeCatalogDeckBytes(changed, pin))
        assertNull(decodeCatalogDeckBytes(asset, pin.copy(sha256 = "truncated")))
        assertNull(decodeCatalogDeckBytes(asset, pin.copy(compression = "unknown")))
    }

    @Test
    fun legacyOmissionsAreNotMismatchesButMalformedBytesAre() {
        assertEquals(text, decodeCatalogDeckBytes(raw, deck))
        assertEquals(text, decodeCatalogDeckBytes(gzip(raw), deck.copy(file = "dev.jsonl.gz")))
        assertNull(decodeCatalogDeckBytes(raw, deck.copy(sizeBytes = -1)))
        assertNull(decodeCatalogDeckBytes(raw, deck.copy(sizeBytes = raw.size + 1L)))
        assertNull(decodeCatalogDeckBytes(raw, deck.copy(uncompressedSizeBytes = raw.size - 1L)))
        assertNull(decodeCatalogDeckBytes(raw, deck.copy(uncompressedSizeBytes = 24L * 1024 * 1024 + 1)))
        val malformed = byteArrayOf(0xc3.toByte())
        assertNull(decodeCatalogDeckBytes(malformed, deck))
        assertNull(decodeCatalogDeckBytes(gzip(malformed), deck.copy(compression = "gzip")))
    }
}
