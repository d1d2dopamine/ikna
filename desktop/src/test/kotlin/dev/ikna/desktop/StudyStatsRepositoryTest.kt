package dev.ikna.desktop

import dev.ikna.data.db.CardEntity
import dev.ikna.data.db.PackChunkEntity
import dev.ikna.data.db.PackEntity
import dev.ikna.data.db.ReviewEntity
import dev.ikna.data.db.openIknaDatabase
import dev.ikna.data.repo.ProfileDeckProgress
import dev.ikna.data.repo.ProfileLanguageSummary
import dev.ikna.data.repo.StudyStatsRepository
import java.nio.file.Files
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

/** Synthetic journal rows only; never opens a learner profile. */
class StudyStatsRepositoryTest {
    private val now = Instant.parse("2026-10-12T12:00:00Z").toEpochMilli()
    private fun row(target: String, daysAgo: Int, rating: Int = 3, previousNew: Boolean? = false,
        undoOf: Long? = null) = ReviewEntity(chunkId = target, level = 0,
        ts = now - daysAgo * 86_400_000L, rating = rating, elapsedDays = 1.0,
        stabilityBefore = 1.0, stabilityAfter = 2.0, difficultyBefore = 5.0,
        difficultyAfter = 5.0, durationMs = 0, wasAmnesty = false,
        prevIsNew = previousNew, undoOf = undoOf)

    @Test fun journalCountsExcludeUndoAndFutureAndRespectGlobalIdentity() = runBlocking {
        val home = Files.createTempDirectory("ikna-dev-stats-").toFile()
        val db = openIknaDatabase(home.resolve("disposable.db"))
        try {
            val dao = db.reviewDao()
            val old = dao.insert(row("dev-a", 10, previousNew = true))
            dao.insert(row("dev-a", 2))
            dao.insert(row("dev-a", 1))
            dao.insert(row("dev-b", 1, previousNew = null))
            dao.insert(row("dev-future", -1))
            val repo = StudyStatsRepository(db)
            val first = repo.load(now, ZoneId.of("UTC"))
            assertEquals(2, first.week.targets)
            assertEquals(1, first.week.firstRecordedTargets)
            assertEquals(2, first.month.firstRecordedTargets)
            assertEquals(2, first.week.repeatAnswers)
            assertEquals(1, first.week.unclassifiedAnswers)
            dao.insert(row("dev-a", 0, rating = 0, undoOf = old))
            val before = dao.all()
            val afterUndo = repo.load(now, ZoneId.of("UTC"))
            assertEquals(2, afterUndo.week.firstRecordedTargets)
            assertEquals(3, afterUndo.week.answers)
            assertEquals(before, dao.all()) // Statistics is read-only, including its transaction.
        } finally { db.close(); home.deleteRecursively() }
    }

    @Test fun actualDaoExcludesRetractedMissFromPatternsAndKeepsMissingContent() = runBlocking {
        val home = Files.createTempDirectory("ikna-dev-stats-pattern-").toFile()
        val db = openIknaDatabase(home.resolve("disposable.db"))
        try {
            val dao = db.reviewDao()
            val miss = dao.insert(row("dev-a", 3, rating = 1))
            dao.insert(row("dev-a", 2)); dao.insert(row("dev-a", 1))
            val repo = StudyStatsRepository(db)
            val before = repo.load(now, ZoneId.of("UTC"))
            assertEquals(1, before.week.recovered.size)
            assertEquals("", before.week.recovered.single().text)
            dao.insert(row("dev-a", 0, rating = 0, undoOf = miss))
            assertTrue(repo.load(now, ZoneId.of("UTC")).week.recovered.isEmpty())
        } finally { db.close(); home.deleteRecursively() }
    }

    @Test fun deckProgressCountsClassicCardsInEveryMembership() = runBlocking {
        val home = Files.createTempDirectory("ikna-dev-stats-decks-").toFile()
        val db = openIknaDatabase(home.resolve("disposable.db"))
        try {
            val chunks = db.chunkDao()
            chunks.upsertPack(PackEntity("a", 1, "EN", 3, now, " A "))
            chunks.upsertPack(PackEntity("b", 1, "en", 3, now, isActive = false))
            chunks.upsertPack(PackEntity("empty", 1, "en", 0, now))
            chunks.upsertPackChunks(listOf(
                PackChunkEntity("a", "mature", 1),
                PackChunkEntity("a", "studied", 2),
                PackChunkEntity("a", "untouched", 3),
                PackChunkEntity("b", "mature", 1),
                PackChunkEntity("b", "below-threshold", 2),
                PackChunkEntity("b", "retired-only", 3)
            ))
            fun card(id: String, level: Int, stability: Double) =
                CardEntity(id, level, stability, 5.0, now, now, now, reps = 1, isNew = false)

            db.cardDao().upsertAll(listOf(
                card("mature", 0, 21.0),
                card("studied", 0, 0.001),
                card("below-threshold", 0, 0.0009),
                card("retired-only", 1, 50.0)
            ))

            val insights = StudyStatsRepository(db).load(now, ZoneId.of("UTC")).insights
            assertEquals(
                listOf(ProfileDeckProgress("A", 1, 3, 2, "en"), ProfileDeckProgress("b", 1, 3, 1, "en")),
                insights.topDecks
            )
            assertEquals(listOf(ProfileLanguageSummary("en", 2, 2, 3)), insights.languages)
        } finally { db.close(); home.deleteRecursively() }
    }
}
