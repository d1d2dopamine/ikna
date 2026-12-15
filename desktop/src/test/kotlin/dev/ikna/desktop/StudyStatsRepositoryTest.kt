package dev.ikna.desktop

import dev.ikna.data.db.CardEntity
import dev.ikna.data.db.ChunkEntity
import dev.ikna.data.db.PackChunkEntity
import dev.ikna.data.db.PackEntity
import dev.ikna.data.db.ReviewEntity
import dev.ikna.data.db.StudyAnswerRow
import dev.ikna.data.db.openIknaDatabase
import dev.ikna.data.repo.ComponentRepository
import dev.ikna.data.repo.LearningRepository
import dev.ikna.data.repo.ProfileDeckProgress
import dev.ikna.data.repo.ProfileLanguageSummary
import dev.ikna.data.repo.StatsExportFormat
import dev.ikna.data.repo.StudyStatsRepository
import dev.ikna.domain.fsrs.ComponentPrior
import dev.ikna.domain.fsrs.Rating
import dev.ikna.domain.fsrs.Scheduler
import dev.ikna.domain.governor.ChunkSelector
import dev.ikna.domain.governor.GovernorConfig
import dev.ikna.domain.session.Level
import dev.ikna.domain.session.SessionCard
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

    @Test fun firstRecordedTargetsShareOneGroupingAcrossBothWindows() = runBlocking {
        val home = Files.createTempDirectory("ikna-dev-stats-first-targets-").toFile()
        val db = openIknaDatabase(home.resolve("disposable.db"))
        try {
            val dao = db.reviewDao()
            val weekStart = Instant.parse("2026-10-06T04:00:00Z").toEpochMilli()
            val monthStart = Instant.parse("2026-09-13T04:00:00Z").toEpochMilli()
            val retracted = dao.insert(row("old-answer-undone", 45))
            dao.insertAll(listOf(
                row("old-answer-undone", 0, rating = 0, undoOf = retracted),
                row("old-answer-undone", 1),
                row("week-boundary", 0).copy(ts = weekStart),
                row("month-boundary", 0).copy(ts = monthStart),
                row("older", 0).copy(ts = monthStart - 1),
                row("older", 1),
                row("future", -1)
            ))

            val stats = StudyStatsRepository(db).load(now, ZoneId.of("UTC"))
            assertEquals(2, stats.week.firstRecordedTargets)
            assertEquals(3, stats.month.firstRecordedTargets)
            for (period in listOf(stats.week, stats.month)) {
                assertEquals(dao.firstRecordedTargetCount(period.from, now), period.firstRecordedTargets)
            }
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

    @Test fun profileMilestonesIncludeOldHistoryButChartsUseTheirWindow() = runBlocking {
        val home = Files.createTempDirectory("ikna-dev-stats-history-").toFile()
        val db = openIknaDatabase(home.resolve("disposable.db"))
        try {
            val dao = db.reviewDao()
            val oldStart = now - 120 * 86_400_000L
            val windowStart = now - 83 * 86_400_000L - 8 * 3_600_000L
            val old = dao.insertAll(List(500) { index ->
                row("old", 120).copy(
                    ts = oldStart + index,
                    stabilityAfter = if (index == 9 || index == 120) 21.0 else 2.0
                )
            })
            dao.insertAll(listOf(
                row("pre-epoch", 0).copy(ts = -1L, stabilityAfter = 50.0),
                row("epoch", 0).copy(ts = 0L),
                row("undo", 0, rating = 0, undoOf = old[9]),
                row("positive-retraction", 0, undoOf = 1_000_000L).copy(stabilityAfter = 50.0),
                row("invalid-rating", 0, rating = 5),
                row("outside-window", 0).copy(ts = windowStart - 1),
                row("window-start", 0).copy(ts = windowStart),
                row("today", 0),
                row("future", -1)
            ))

            val stats = StudyStatsRepository(db).load(now, ZoneId.of("UTC"))
            val insights = stats.insights
            assertEquals(503, insights.totalAnswersAllTime)
            assertEquals(0L, insights.memberSinceMs)
            assertEquals(oldStart + 120, insights.firstMatureAtMs)
            assertEquals(oldStart + 99, insights.hundredthAnswerAtMs)
            assertEquals(oldStart + 499, insights.fiveHundredthAnswerAtMs)
            assertEquals(2, insights.activeDays84d)
            assertEquals(1, insights.dailyActivity84d.first())
            assertEquals(1, insights.dailyActivity84d.last())
            assertEquals(1, stats.week.answers)
        } finally { db.close(); home.deleteRecursively() }
    }

    @Test fun activityChartsKeepRepeatedClockHoursAndTheStudyDayBoundary() = runBlocking {
        val home = Files.createTempDirectory("ikna-dev-stats-activity-charts-").toFile()
        val db = openIknaDatabase(home.resolve("disposable.db"))
        try {
            val dao = db.reviewDao()
            val timesUtc = listOf("00:30", "01:30", "02:30", "03:00", "04:00", "10:00",
                "11:00", "16:00", "17:00", "21:00", "22:00")
            val rows = timesUtc.mapIndexed { index, time ->
                row("clock-$index", 0).copy(ts = Instant.parse("2026-10-25T${time}:00Z").toEpochMilli())
            }
            dao.insertAll(rows)
            val retracted = dao.insert(rows.first().copy(chunkId = "retracted", eventId = "retracted"))
            dao.insert(rows.last().copy(chunkId = "undo", eventId = "undo", rating = 0, undoOf = retracted))
            dao.insert(rows.last().copy(chunkId = "positive-undo", eventId = "positive-undo", undoOf = 1000))

            val insights = StudyStatsRepository(db).load(
                Instant.parse("2026-10-25T22:30:00Z").toEpochMilli(), ZoneId.of("Europe/Berlin")
            ).insights
            assertEquals(listOf(2, 2, 2, 5), insights.rhythmBuckets)
            assertEquals(listOf(3, 8), insights.dailyActivity84d.takeLast(2))
            assertEquals(2, insights.activeDays84d)
            assertEquals(2, insights.activeDays30d)
        } finally { db.close(); home.deleteRecursively() }
    }

    @Test fun halfHourClockChangeKeepsBothRepeatedTimesBeforeTheStudyBoundary() = runBlocking {
        val home = Files.createTempDirectory("ikna-dev-stats-half-hour-").toFile()
        val db = openIknaDatabase(home.resolve("disposable.db"))
        try {
            // Lord Howe falls back from 02:00 to 01:30 local at 15:00 UTC.
            val times = listOf("14:59:59.999", "15:00:00", "15:29:59.999", "15:30:00", "18:30:00")
            db.reviewDao().insertAll(times.mapIndexed { index, time ->
                row("half-hour-$index", 0).copy(ts = Instant.parse("2026-04-04T${time}Z").toEpochMilli())
            })
            val insights = StudyStatsRepository(db, dayStartHour = 2).load(
                Instant.parse("2026-04-04T20:00:00Z").toEpochMilli(), ZoneId.of("Australia/Lord_Howe")
            ).insights
            assertEquals(listOf(3, 2), insights.dailyActivity84d.takeLast(2))
            assertEquals(listOf(1, 0, 0, 4), insights.rhythmBuckets)
        } finally { db.close(); home.deleteRecursively() }
    }

    @Test fun projectedJournalKeepsExportOrderAndProfileValues() = runBlocking {
        val home = Files.createTempDirectory("ikna-dev-stats-projected-journal-").toFile()
        val db = openIknaDatabase(home.resolve("disposable.db"))
        try {
            val dao = db.reviewDao()
            val lower = Instant.parse("2026-10-06T04:00:00Z").toEpochMilli()
            val retracted = dao.insert(row("old", 0).copy(ts = lower))
            dao.insertAll(listOf(
                row("z-first-insert", 0).copy(eventId = "z", durationMs = 90_000),
                row("a-last-insert", 0, previousNew = null).copy(eventId = "a", level = 1, durationMs = 30_000),
                row("legacy", 0, previousNew = true).copy(eventId = null, durationMs = 60_000),
                row("undo", 0, rating = 0, undoOf = retracted),
                row("before-window", 0).copy(ts = lower - 1),
                row("start", 0).copy(ts = lower),
                row("after-window", 0).copy(ts = now + 1)
            ))
            val full = dao.studyAnswersBetween(lower, now)
            val projected = dao.studyAnswerRowsBetween(lower, now)
            assertEquals(full.map { StudyAnswerRow(it.id, it.chunkId, it.level, it.ts, it.rating,
                it.durationMs, it.prevIsNew, it.undoOf, it.eventId) }, projected)
            val order = listOf("start", "legacy", "a-last-insert", "z-first-insert")
            assertEquals(order, projected.map { it.chunkId })

            val repo = StudyStatsRepository(db)
            val zone = ZoneId.of("UTC")
            val profile = repo.load(now, zone)
            assertEquals(4, profile.week.answers)
            assertEquals(1, profile.week.unclassifiedAnswers)
            assertEquals(3, profile.insights.studyMinutes30d)
            assertEquals(60, profile.insights.medianSecPerCard30d)
            val csv = repo.export(7, StatsExportFormat.CSV, now, zone)
            assertEquals(order, csv.lineSequence().filter { it.startsWith("review,") }
                .map { it.split(',')[4].trim('"') }.toList())
        } finally { db.close(); home.deleteRecursively() }
    }

    @Test fun classicCardReadKeepsProfileForecastAndStableRanking() = runBlocking {
        val home = Files.createTempDirectory("ikna-dev-stats-cards-").toFile()
        val db = openIknaDatabase(home.resolve("disposable.db"))
        try {
            val dayMs = 86_400_000L
            val tomorrow = Instant.parse("2026-10-13T04:00:00Z").toEpochMilli()
            fun card(id: String, stability: Double, dueAt: Long) =
                CardEntity(id, 0, stability, 5.0, dueAt, now, now - dayMs, reps = 2, isNew = false)

            val cards = listOf(
                card("b", 21.0, tomorrow + dayMs),
                card("a", 21.0, tomorrow + dayMs),
                card("mature-old", 22.0, tomorrow + 7 * dayMs).copy(lastReviewAt = now - dayMs),
                card("young", 3.0, tomorrow),
                card("learning", 2.0, now).copy(lastReviewAt = null),
                card("amnesty", 0.0, tomorrow).copy(inAmnesty = true, reps = 0),
                card("new", 90.0, tomorrow).copy(isNew = true, reps = 0),
                card("retired", 110.0, tomorrow).copy(level = 1)
            )
            db.cardDao().upsertAll(cards)
            db.chunkDao().insertChunksIgnore(cards.mapIndexed { index, card ->
                ChunkEntity(card.chunkId, "pack", "en", card.chunkId, "context", "meaning", 0, 1, index)
            })

            val insights = StudyStatsRepository(db).load(now, ZoneId.of("UTC")).insights
            assertEquals(7, insights.totalCards)
            assertEquals(3, insights.matureCards)
            assertEquals(1, insights.youngCards)
            assertEquals(1, insights.learningCards)
            assertEquals(69.0 / 5, insights.avgStabilityDays, 0.0)
            assertEquals(listOf(1, 1, 2, 0, 0, 0, 0), insights.forecastNext7d)
            assertEquals(listOf("a", "b", "mature-old", "young"), insights.recentLearned.map { it.text })
            assertEquals(listOf(true, true, true, false), insights.recentLearned.map { it.isMature })
        } finally { db.close(); home.deleteRecursively() }
    }

    @Test fun profileTopFourKeepsNullTiesAndDoesNotReplaceMissingPhrases() = runBlocking {
        val home = Files.createTempDirectory("ikna-dev-stats-top-four-").toFile()
        val db = openIknaDatabase(home.resolve("disposable.db"))
        try {
            fun card(id: String, stability: Double, lastReviewAt: Long?) =
                CardEntity(id, 0, stability, 5.0, now, lastReviewAt, 0L, reps = 2, isNew = false)

            val cards = listOf(
                card("a", 21.0, null), card("b", 21.0, 0), card("c", 21.0, null),
                card("d", 21.0, 0), card("e", 21.0, -1), card("missing", 22.0, 1),
                card("huge", 1.0e16, -100),
                card("small-a", 1.0, now), card("small-b", 1.0, now), card("small-c", 1.0, now)
            )
            db.cardDao().upsertAll(cards.reversed())
            db.chunkDao().insertChunksIgnore(cards.filter { it.chunkId != "missing" }.mapIndexed { index, card ->
                ChunkEntity(card.chunkId, "pack", "en", card.chunkId, "context", "meaning", 0, 1, index)
            })

            val insights = StudyStatsRepository(db).load(now, ZoneId.of("UTC")).insights
            assertEquals(listOf("a", "b", "c"), insights.recentLearned.map { it.text })
            assertEquals(cards.sortedBy { it.chunkId }.sumOf { it.stability } / cards.size,
                insights.avgStabilityDays, 0.0)
        } finally { db.close(); home.deleteRecursively() }
    }

    @Test fun schedulingDoesNotCountAsStudyAndFirstAnswerCanBeUndone() = runBlocking {
        val home = Files.createTempDirectory("ikna-dev-stats-first-answer-").toFile()
        val db = openIknaDatabase(home.resolve("disposable.db"))
        try {
            val packId = "test-deck"
            val chunks = (1..5).map { n ->
                ChunkEntity("test-card-$n", packId, "en", "test", "This is a test.", "example", 10, 14, n)
            }
            val dao = db.chunkDao()
            dao.upsertPack(PackEntity(packId, 1, "en", chunks.size, now, "Test deck"))
            dao.insertChunksIgnore(chunks)
            dao.upsertPackChunks(chunks.map { PackChunkEntity(packId, it.id, it.freqRank) })

            val config = GovernorConfig()
            val scheduler = Scheduler(dayStartHour = config.dayStartHour)
            val fresh = chunks.map { scheduler.introduce(it.id, 0, ComponentPrior(0.0, 1, emptyList()), now) }
            db.cardDao().upsertAll(fresh)
            val learning = LearningRepository(
                db, db.cardDao(), dao, db.reviewDao(), db.statsDao(), db.governorDao(), db.planDao(),
                db.browseDao(), ComponentRepository(db.componentDao(), dao, db.reviewDao(), db),
                scheduler, ChunkSelector(), config
            )
            val stats = StudyStatsRepository(db, config.dayStartHour)
            suspend fun deckProgress() = stats.load(now + 3_000, ZoneId.of("UTC")).insights.topDecks.single()

            assertEquals(ProfileDeckProgress("Test deck", 0, 5, 0, "en"), deckProgress())
            assertEquals(0L, db.reviewDao().rawCount())

            val presented = SessionCard(fresh.first(), chunks.first(), Level.RECOGNITION, fromAmnesty = false)
            learning.answer(presented, Rating.GOOD, 800, now + 1_000)
            assertEquals(ProfileDeckProgress("Test deck", 0, 5, 1, "en"), deckProgress())

            assertEquals(presented.card.key, learning.undoLast(now + 2_000))
            assertEquals(ProfileDeckProgress("Test deck", 0, 5, 0, "en"), deckProgress())
            assertEquals(2L, db.reviewDao().rawCount())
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
