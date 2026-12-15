package dev.ikna.ui.decks

import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

private const val MAX_FILE_BYTES = 4 * 1024 * 1024

internal sealed interface DeckFileRead {
    data class Ready(val name: String, val text: String) : DeckFileRead
    data object TooLarge : DeckFileRead
    data object Unreadable : DeckFileRead
}

/** File providers may omit the length or report a stale value. Bound the stream too. */
internal suspend fun readDeckFile(
    reportedSize: () -> Long?,
    displayName: () -> String,
    open: () -> InputStream?
): DeckFileRead = withContext(Dispatchers.IO) {
    try {
        if ((reportedSize() ?: 0L) > MAX_FILE_BYTES) return@withContext DeckFileRead.TooLarge
        open()?.use { input ->
            val text = readTextWithinLimit(input)
            if (text == null) DeckFileRead.TooLarge else DeckFileRead.Ready(displayName(), text)
        } ?: DeckFileRead.Unreadable
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        ensureActive()
        DeckFileRead.Unreadable
    }
}

private suspend fun readTextWithinLimit(input: InputStream): String? {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    val bytes = ByteArrayOutputStream(DEFAULT_BUFFER_SIZE)
    var remaining = MAX_FILE_BYTES
    while (remaining > 0) {
        coroutineContext.ensureActive()
        val read = input.read(buffer, 0, minOf(remaining, buffer.size))
        if (read < 0) return bytes.toString(Charsets.UTF_8.name())
        check(read > 0) { "Document input stream made no progress" }
        bytes.write(buffer, 0, read)
        remaining -= read
    }
    // Read one byte to distinguish exactly 4 MiB from a longer file without
    // accumulating anything past the advertised limit.
    coroutineContext.ensureActive()
    return if (input.read() == -1) bytes.toString(Charsets.UTF_8.name()) else null
}
