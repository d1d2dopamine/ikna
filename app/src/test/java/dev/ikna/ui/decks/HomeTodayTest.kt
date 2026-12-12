package dev.ikna.ui.decks

import dev.ikna.data.repo.TodayStudySummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class HomeTodayTest {
    private val counts = linkedMapOf("z" to 2, "a" to 2)
    private val total = TodayStudySummary(remaining = 3, started = true)

    @Test
    fun successful_overview_keeps_unique_count_and_skips_both_fallbacks() = runBlocking {
        var reads = 0
        val expected = counts to total
        val actual = readHomeToday(
            overview = {
                reads++
                expected
            },
            byDeck = { throw AssertionError("unexpected deck read") },
            summary = { throw AssertionError("unexpected summary read") }
        )
        assertSame(expected, actual)
        assertEquals(1, reads)
        assertEquals(listOf("z", "a"), actual.first.keys.toList())
        assertEquals(3, actual.second.remaining)
    }

    @Test
    fun an_overview_failure_recovers_each_counter_independently() = runBlocking {
        for (failDeck in listOf(false, true)) {
            for (failTotal in listOf(false, true)) {
                val calls = mutableListOf<String>()
                val actual = readHomeToday(
                    overview = {
                        calls += "overview"
                        error("overview")
                    },
                    byDeck = {
                        calls += "decks"
                        if (failDeck) error("decks")
                        counts
                    },
                    summary = {
                        calls += "summary"
                        if (failTotal) error("summary")
                        total
                    }
                )
                assertEquals(listOf("overview", "decks", "summary"), calls)
                assertEquals(if (failDeck) emptyMap() else counts, actual.first)
                assertEquals(if (failTotal) TodayStudySummary() else total, actual.second)
            }
        }
    }

    @Test
    fun cancellation_at_any_read_stops_the_refresh() = runBlocking {
        for (stop in 1..3) {
            var calls = 0
            val cancelled = CancellationException("left Home")
            fun next(): Nothing {
                if (++calls == stop) throw cancelled
                error("read failed")
            }
            try {
                readHomeToday({ next() }, { next() }, { next() })
                throw AssertionError("cancellation was swallowed")
            } catch (actual: CancellationException) {
                assertSame(cancelled, actual)
            }
            assertEquals(stop, calls)
        }
    }
}
