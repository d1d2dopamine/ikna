package dev.ikna.ui.decks

import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DeckFileReadTest {
    @Test
    fun unknownSizePreservesTheExactUnicodeTextAndLineEndings() = runBlocking {
        val text = "Straße | Die Straße ist lang. | улица\r\n道 | 道を渡る。 | дорога\n"
        val caller = Thread.currentThread()
        val providerThreads = mutableListOf<Thread>()
        val input = CountingInput(text.toByteArray(Charsets.UTF_8))
        val read = readDeckFile(
            reportedSize = { providerThreads += Thread.currentThread(); null },
            displayName = { providerThreads += Thread.currentThread(); "cards.txt" },
            open = { providerThreads += Thread.currentThread(); input }
        )
        assertEquals(DeckFileRead.Ready("cards.txt", text), read)
        assertEquals(3, providerThreads.size)
        providerThreads.forEach { assertNotSame(caller, it) }
        assertTrue(input.closed)
    }

    @Test
    fun exactlyFourMiBIsStillAccepted() = runBlocking {
        val input = CountingInput(ByteArray(TEST_LIMIT) { 'x'.code.toByte() })
        val read = readDeckFile({ null }, { "full.jsonl" }, { input }) as DeckFileRead.Ready
        assertEquals(TEST_LIMIT, read.text.length)
        assertEquals(TEST_LIMIT, input.bytesRead)
        assertTrue(input.closed)
    }

    @Test
    fun missingSizeStopsAfterOneExtraByte() = runBlocking {
        val input = CountingInput(ByteArray(6 * 1024 * 1024))
        val read = readDeckFile({ null }, { error("Rejected file needs no name") }, { input })
        assertSame(DeckFileRead.TooLarge, read)
        assertEquals(TEST_LIMIT + 1, input.bytesRead)
        assertTrue(input.closed)
    }

    @Test
    fun aStaleReportedSizeDoesNotBypassTheStreamLimit() = runBlocking {
        val input = CountingInput(ByteArray(TEST_LIMIT + 1))
        val read = readDeckFile({ 512L }, { error("Rejected file needs no name") }, { input })
        assertSame(DeckFileRead.TooLarge, read)
        assertEquals(TEST_LIMIT + 1, input.bytesRead)
        assertTrue(input.closed)
    }

    @Test
    fun knownOversizeDoesNotOpenTheDocument() = runBlocking {
        val read = readDeckFile({ TEST_LIMIT + 1L }, { error("No name") }, { error("Do not open") })
        assertSame(DeckFileRead.TooLarge, read)
    }

    @Test
    fun aReadErrorClosesTheStreamAndDoesNotPassPartialContent() = runBlocking {
        var closed = false
        val input = object : InputStream() {
            override fun read(): Int = throw IOException("Drive disconnected")
            override fun close() { closed = true }
        }
        assertSame(DeckFileRead.Unreadable, readDeckFile({ null }, { "cards.txt" }, { input }))
        assertTrue(closed)
    }

    @Test
    fun aCancelledReadIsNotTurnedIntoAnUnreadableFileNotice() = runBlocking {
        val cancelled = CancellationException("Import screen closed")
        val result = runCatching { readDeckFile({ null }, { "cards.txt" }, { throw cancelled }) }
        assertSame(cancelled, result.exceptionOrNull())
    }

    private class CountingInput(bytes: ByteArray) : ByteArrayInputStream(bytes) {
        var bytesRead = 0
            private set
        var closed = false
            private set

        override fun read(): Int = super.read().also { if (it >= 0) bytesRead++ }
        override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
            super.read(buffer, offset, length).also { if (it > 0) bytesRead += it }

        override fun close() { closed = true }
    }

    private companion object {
        const val TEST_LIMIT = 4 * 1024 * 1024
    }
}
