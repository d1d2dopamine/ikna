package dev.ikna.desktop

import dev.ikna.data.db.ChunkEntity
import dev.ikna.data.db.ReviewEntity
import dev.ikna.data.db.openIknaDatabase
import dev.ikna.data.repo.StudyStatsRepository
import java.nio.file.Files
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Two synthetic local journals with identical events but different insertion orders. */
class StudyStatsSyncOrderTest {
    @Test fun recoveredCardsAgreeAcrossDifferentLocalJournalOrders() = runBlocking {
        val temp = Files.createTempDirectory("ikna-stats-sync-order-").toFile()
        val leftDb = openIknaDatabase(temp.resolve("left.db"))
        val rightDb = openIknaDatabase(temp.resolve("right.db"))
        try {
            val chunk = ChunkEntity("synthetic-target", "synthetic-pack", "en", "sample",
                "A sample sentence.", "synthetic meaning", 2, 8, 1)
            for (db in listOf(leftDb, rightDb)) db.chunkDao().insertChunksIgnore(listOf(chunk))

            val tied = Instant.parse("2026-10-10T12:00:00Z").toEpochMilli()
            fun review(event: String, ts: Long, rating: Int) = ReviewEntity(
                chunkId = "synthetic-target", level = 0, ts = ts, rating = rating,
                elapsedDays = 1.0, stabilityBefore = 1.0, stabilityAfter = 2.0,
                difficultyBefore = 5.0, difficultyAfter = 5.0, durationMs = 1000,
                wasAmnesty = false, prevIsNew = false, eventId = event
            )
            val first = review("a-miss", tied, 1)
            val second = review("b-recall", tied, 3)
            val third = review("c-recall", tied + 86_400_000L, 3)
            leftDb.reviewDao().insertAll(listOf(first, second, third))
            rightDb.reviewDao().insertAll(listOf(second, first, third))
            val now = third.ts + 1
            val leftIds = leftDb.reviewDao().studyAnswerRowsBetween(0, now).map { it.id }
            val rightIds = rightDb.reviewDao().studyAnswerRowsBetween(0, now).map { it.id }
            assertNotEquals(leftIds, rightIds)

            val zone = ZoneId.of("UTC")
            val left = StudyStatsRepository(leftDb).load(now, zone)
            val right = StudyStatsRepository(rightDb).load(now, zone)
            assertEquals(3, left.week.answers)
            assertEquals(3, right.week.answers)
            assertEquals("sample", left.week.recovered.single().text)
            assertEquals(left.week.recovered, right.week.recovered)
            assertEquals(left.month.recovered, right.month.recovered)
            assertEquals(2, right.week.recovered.single().laterRecalls)
        } finally {
            leftDb.close()
            rightDb.close()
            temp.deleteRecursively()
        }
    }
}
