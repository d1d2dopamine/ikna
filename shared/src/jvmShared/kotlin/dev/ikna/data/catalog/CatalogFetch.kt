package dev.ikna.data.catalog

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import dev.ikna.data.pack.PackChunk
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.CharacterCodingException
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

/*
 * The static requests the catalogue can make, and nothing else.
 *
 * Until this version the app opened one socket in its life, to ask the releases
 * page for a newer build. This adds a second of the same shape, and the shape is
 * the promise: a GET for a static file, no body, no cookie, no identifier, and
 * nothing about the person on the phone travelling in either direction. A deck
 * is downloaded because somebody tapped it, and the server learns what a web
 * server learns when a browser asks for a file.
 *
 * The index, a bounded preview prefix and the full deck all live in one release,
 * so every URL is fixed at build time. A deck's
 * address is its file name joined to that release -- never a URL out of the
 * index, because an index is data off the network and data off the network does
 * not get to choose which host this app downloads from.
 */

/** The release the pipeline publishes the catalogue into. */
const val CATALOG_BASE_URL: String =
    "https://github.com/d1d2dopamine/ikna/releases/download/catalog/"

/** The one file that lists everything. About a hundred kilobytes. */
const val CATALOG_INDEX_URL: String = CATALOG_BASE_URL + "index.json"

/** The page a person can read the same thing on, when the app cannot. */
const val CATALOG_PAGE_URL: String =
    "https://github.com/d1d2dopamine/ikna/releases/tag/catalog"

private const val CONNECT_TIMEOUT_MS = 15_000
private const val READ_TIMEOUT_MS = 60_000
private const val BUFFER_BYTES = 64 * 1024

/**
 * Ceilings, because a download with nowhere to stop is a way to fill a phone.
 * The index is a list of a few hundred decks; a deck of ten thousand chunks with
 * its token arrays is a couple of megabytes.
 */
private const val MAX_INDEX_BYTES = 2 * 1024 * 1024
private const val MAX_DECK_BYTES = 24 * 1024 * 1024
private const val MAX_DECK_DOWNLOAD_BYTES = 24 * 1024 * 1024
private const val MAX_PREVIEW_BYTES = 96 * 1024
private const val PREVIEW_SCAN_LINES = 12
const val CATALOG_PREVIEW_COUNT = 3

/**
 * Turns a deck's file name into the address it is fetched from.
 *
 * The name is checked, not repaired. Stripping the characters a file name cannot
 * hold would quietly turn `https://elsewhere/x.jsonl` into a name that passes,
 * and a check that edits its input until it agrees is not a check. So anything
 * that is not a plain file name of ours -- a slash, a colon, a dot leading
 * nowhere, an extension that is not a deck -- is refused, and nothing is
 * fetched. The address itself is always built here, from our own release.
 */
fun catalogDeckUrl(fileName: String): String? {
    val name = fileName.trim()
    if (name.length < 3 || name.length > 120) return null
    if (!name.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '.' || it == '-' || it == '_' }) {
        return null
    }
    if (name.startsWith(".") || name.contains("..")) return null
    if (!name.endsWith(".jsonl", ignoreCase = true) && !name.endsWith(".jsonl.gz", ignoreCase = true)) return null
    return CATALOG_BASE_URL + name
}

/**
 * The two hosts use a deck id both as a list key and as a durable local pack id.
 * Do not pick a winner when the index would map two rows to the same pack.
 */
internal fun CatalogIndex.canInstallDecks(): Boolean {
    if (decks.isEmpty()) return false
    val legacy = version == 1 && catalogueVersion == 1
    val packs = HashSet<String>()
    for (deck in decks) {
        if (deck.id.isBlank() || deck.id.length > 120) return false
        val packId = catalogPackId(deck.id)
        if (!packs.add(packId)) return false
        if (!legacy && packId != "catalog-${deck.id}") return false
    }
    if (legacy) return true
    if (version < 2 || catalogueVersion < 2) return false
    if (targetIdentity?.version != 2 || targetIdentity.method != "nfkc-casefold-exact") return false

    val collectionIds = HashSet<String>()
    for (collection in collections) {
        if (collection.id.isBlank() || !collectionIds.add(collection.id)) return false
    }
    val sourceIds = HashSet<String>()
    for (source in sourceFamilies) {
        if (source.id.isBlank() || !sourceIds.add(source.id)) return false
        if (source.licence.isBlank() || source.attribution.isBlank()) return false
    }
    return decks.all { deck ->
        // The collection separates a v2 pack from an already installed v1 pack.
        deck.collection in collectionIds && deck.sourceFamily in sourceIds &&
            deck.id == "${deck.lang}-${deck.meaningLang}-${deck.collection}-${deck.level}" &&
            (deck.file == "${deck.id}.jsonl" || deck.file == "${deck.id}.jsonl.gz") &&
            catalogDeckUrl(deck.file) != null && deck.chunkCount > 0 &&
            deck.licence.isNotBlank() && deck.attribution.isNotBlank() &&
            deck.sources.isNotEmpty() && deck.sources.none { it.isBlank() }
    }
}

/** Only a plain JSONL prefix is independently readable. Gzip previews live in the index. */
internal fun CatalogDeck.previewRangeUrl(): String? =
    if (compression.isNotEmpty() || file.endsWith(".gz", ignoreCase = true)) null else catalogDeckUrl(file)

/**
 * The catalogue over the network.
 *
 * Every failure arrives as null. There is no retry loop, no error code and no
 * message for the interface to explain: either the list is here or the screen
 * says it could not be fetched and offers the page in a browser.
 */
class CatalogFetch(
    private val installedVersion: String,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {

    /** The whole list, or null. */
    suspend fun index(): CatalogIndex? = withContext(Dispatchers.IO) {
        val text = runCatching { text(CATALOG_INDEX_URL, MAX_INDEX_BYTES) }.getOrNull()
            ?: return@withContext null
        runCatching { json.decodeFromString<CatalogIndex>(text) }.getOrNull()
            ?.takeIf { it.canInstallDecks() }
    }

    /**
     * One deck's lines, as text, or null.
     *
     * [onProgress] is called with the bytes so far and the total, once per whole
     * percent, exactly as the updater's download reports itself -- the band on
     * screen is the same band, so it had better be fed the same way.
     *
     * Catalogue v2 deck assets are gzip-compressed on the release. The download
     * ceiling and the decompressed ceiling are checked independently: compression
     * is a storage optimisation, never a way around the amount of text the app is
     * willing to hold and import.
     */
    suspend fun deck(
        deck: CatalogDeck,
        onProgress: (read: Long, total: Long) -> Unit
    ): String? = withContext(Dispatchers.IO) {
        val url = catalogDeckUrl(deck.file) ?: return@withContext null
        if (!deck.validByteCounts()) return@withContext null
        var connection: HttpURLConnection? = null
        try {
            connection = open(url)
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null

            val declared = connection.contentLengthLong
            val total = if (declared > 0L) declared else deck.sizeBytes
            if (total > MAX_DECK_DOWNLOAD_BYTES) return@withContext null
            if (declared > 0L && deck.sizeBytes > 0L && declared != deck.sizeBytes) return@withContext null

            val bytes = CatalogBytes(
                minOf(
                    if (total in 1..Int.MAX_VALUE.toLong()) total.toInt() else BUFFER_BYTES,
                    MAX_DECK_DOWNLOAD_BYTES
                )
            )
            var read = 0L
            var shown = -1
            onProgress(0L, total)
            connection.inputStream.use { input ->
                val buffer = ByteArray(BUFFER_BYTES)
                while (true) {
                    // Leaving the screen has to stop the socket, not just stop
                    // looking at it.
                    if (!isActive) return@withContext null
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (read + count > MAX_DECK_DOWNLOAD_BYTES || (total > 0L && read + count > total)) {
                        return@withContext null
                    }
                    bytes.write(buffer, 0, count)
                    read += count
                    val percent = progressPercentOf(read, total)
                    if (percent != shown) {
                        shown = percent
                        onProgress(read, total)
                    }
                }
            }
            if (read == 0L || (total > 0L && read != total)) return@withContext null
            onProgress(read, total)
            decodeCatalogDeckBytes(bytes.finishedBytes(), deck)
        } catch (failed: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Three real cards before the full deck is requested.
     *
     * Plain JSONL can use a Range request for the beginning. Some HTTP mirrors
     * ignore ranges, so [prefix] also stops reading locally at 96 KiB and closes
     * the socket. A preview can therefore never turn into a hidden full download.
     */
    suspend fun preview(deck: CatalogDeck): List<CatalogPreviewCard>? =
        withContext(Dispatchers.IO) {
            if (deck.preview.isNotEmpty()) {
                return@withContext deck.preview.take(CATALOG_PREVIEW_COUNT)
            }
            val url = deck.previewRangeUrl() ?: return@withContext null
            val text = runCatching { prefix(url, MAX_PREVIEW_BYTES) }.getOrNull()
                ?: return@withContext null
            parseCatalogPreview(text, CATALOG_PREVIEW_COUNT, json)
                .takeIf { it.isNotEmpty() }
        }

    private fun text(url: String, cap: Int): String? {
        var connection: HttpURLConnection? = null
        try {
            connection = open(url)
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            return connection.inputStream.use { readCatalogText(it, cap) }
        } finally {
            connection?.disconnect()
        }
    }

    private fun prefix(url: String, cap: Int): String? {
        var connection: HttpURLConnection? = null
        try {
            connection = open(url).apply {
                setRequestProperty("Range", "bytes=0-${cap - 1}")
            }
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK && code != HttpURLConnection.HTTP_PARTIAL) {
                return null
            }

            val bytes = ByteArrayOutputStream(cap)
            val buffer = ByteArray(8 * 1024)
            var lines = 0
            connection.inputStream.use { input ->
                while (bytes.size() < cap && lines < PREVIEW_SCAN_LINES) {
                    val wanted = minOf(buffer.size, cap - bytes.size())
                    val read = input.read(buffer, 0, wanted)
                    if (read <= 0) break
                    bytes.write(buffer, 0, read)
                    for (i in 0 until read) if (buffer[i] == '\n'.code.toByte()) lines++
                }
            }
            return bytes.toString(Charsets.UTF_8.name()).takeIf { it.isNotBlank() }
        } finally {
            connection?.disconnect()
        }
    }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json, text/plain")
            // The version is here for the same reason it is on the update check:
            // so a broken catalogue can be recognised in a log, not so anybody
            // can be counted.
            setRequestProperty("User-Agent", "ikna/" + installedVersion)
        }
}

private fun CatalogDeck.validByteCounts(): Boolean =
    sizeBytes in 0L..MAX_DECK_DOWNLOAD_BYTES.toLong() && uncompressedSizeBytes in 0L..MAX_DECK_BYTES.toLong()

// Never grow the buffer past the advertised byte count. A precise size also lets a
// full download pass to the decoder without making a second copy of the asset.
private class CatalogBytes(capacity: Int) : ByteArrayOutputStream(capacity) {
    fun finishedBytes(): ByteArray = if (count == buf.size) buf else toByteArray()
    fun text(): String? = buf.strictUtf8(count)
}

private fun ByteArray.strictUtf8(length: Int): String? = try {
    decodeToString(endIndex = length, throwOnInvalidSequence = true)
} catch (_: CharacterCodingException) {
    null
}

/** Both the index limit and the unpacked deck limit are in bytes, not UTF-16 units. */
internal fun readCatalogText(input: InputStream, limit: Int, expected: Long = 0L): String? {
    if (expected !in 0L..limit.toLong()) return null
    val cap = if (expected > 0L) expected.toInt() else limit
    val out = CatalogBytes(if (expected > 0L) cap else minOf(cap, BUFFER_BYTES))
    val buffer = ByteArray(BUFFER_BYTES)
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        if (count > cap - out.size()) return null
        out.write(buffer, 0, count)
    }
    if (out.size() == 0 || (expected > 0L && out.size().toLong() != expected)) return null
    return out.text()
}

/** Pure decoder so the compressed catalogue contract is unit-testable without a socket. */
fun decodeCatalogDeckBytes(bytes: ByteArray, deck: CatalogDeck): String? {
    if (bytes.isEmpty() || bytes.size > MAX_DECK_DOWNLOAD_BYTES || !deck.validByteCounts()) return null
    if (deck.sizeBytes > 0L && bytes.size.toLong() != deck.sizeBytes) return null
    if (deck.compression.isNotEmpty() && !deck.compression.equals("gzip", ignoreCase = true)) return null
    val expectedHash = deck.sha256.trim().lowercase()
    if (expectedHash.isNotEmpty()) {
        if (!expectedHash.matches(Regex("[0-9a-f]{64}"))) return null
        if (catalogSha256Hex(bytes) != expectedHash) return null
    }
    val compressed = deck.compression.equals("gzip", ignoreCase = true) ||
        deck.file.endsWith(".gz", ignoreCase = true)
    if (!compressed) {
        if (bytes.size > MAX_DECK_BYTES) return null
        if (deck.uncompressedSizeBytes > 0L && bytes.size.toLong() != deck.uncompressedSizeBytes) return null
        return bytes.strictUtf8(bytes.size)
    }
    return runCatching {
        GZIPInputStream(ByteArrayInputStream(bytes)).use { input ->
            readCatalogText(input, MAX_DECK_BYTES, deck.uncompressedSizeBytes)
        }
    }.getOrNull()
}

/** Pure parser kept outside the socket so malformed-prefix cases are unit tested. */
fun parseCatalogPreview(
    text: String,
    limit: Int = CATALOG_PREVIEW_COUNT,
    json: Json = Json { ignoreUnknownKeys = true }
): List<CatalogPreviewCard> {
    if (limit <= 0) return emptyList()
    val cards = ArrayList<CatalogPreviewCard>(limit)
    for (line in text.lineSequence().take(PREVIEW_SCAN_LINES)) {
        if (line.isBlank()) continue
        val card = runCatching { json.decodeFromString<PackChunk>(line) }.getOrNull() ?: continue
        if (card.text.isBlank() || card.context.isBlank()) continue
        val meaning = catalogMeaning(card.translation)
        cards += CatalogPreviewCard(
            text = card.text,
            context = card.context,
            translation = meaning.text,
            tatoebaId = meaning.tatoebaId
        )
        if (cards.size == limit) break
    }
    return cards
}

/**
 * The number beside the band, 0 to 100.
 *
 * The same arithmetic the updater uses, spelled out here rather than imported,
 * because a deck download reporting characters and an APK download reporting
 * bytes are two different totals and only one of them may ever be called "the
 * size of the file".
 */
fun progressPercentOf(read: Long, total: Long): Int {
    if (total <= 0L || read <= 0L) return 0
    val fraction = (read.toDouble() / total.toDouble()).coerceIn(0.0, 1.0)
    return (fraction * 100.0).toInt().coerceIn(0, 100)
}

/** How full the band is drawn. Unknown length means nothing is drawn. */
fun progressFractionOf(read: Long, total: Long): Float {
    if (total <= 0L || read <= 0L) return 0f
    return (read.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

internal fun catalogSha256Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
