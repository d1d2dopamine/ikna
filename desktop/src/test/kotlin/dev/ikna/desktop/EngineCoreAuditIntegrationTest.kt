package dev.ikna.desktop

import dev.ikna.data.db.CardDao
import dev.ikna.data.db.CardEntity
import dev.ikna.data.db.ChunkContextEntity
import dev.ikna.data.db.ChunkDao
import dev.ikna.data.db.ChunkEntity
import dev.ikna.data.db.ChunkTokenEntity
import dev.ikna.data.db.DailyPlanEntity
import dev.ikna.data.db.DailyStatEntity
import dev.ikna.data.db.HistoryBoundaryEntity
import dev.ikna.data.db.PackChunkEntity
import dev.ikna.data.db.PackEntity
import dev.ikna.data.db.PlanDao
import dev.ikna.data.db.PlannedScheduleSignals
import dev.ikna.data.db.ReviewDao
import dev.ikna.data.db.ReviewEntity
import dev.ikna.data.db.StatsDao
import dev.ikna.data.db.openIknaDatabase
import dev.ikna.data.export.ReviewRecord
import dev.ikna.data.repo.ComponentRepository
import dev.ikna.data.repo.LearningRepository
import dev.ikna.data.repo.TodayStudySummary
import dev.ikna.data.repo.gradingWindowFromReviews
import dev.ikna.data.repo.outcomeRating
import dev.ikna.domain.fsrs.DAY_MS
import dev.ikna.domain.fsrs.Rating
import dev.ikna.domain.fsrs.Scheduler
import dev.ikna.domain.governor.ChunkSelector
import dev.ikna.domain.governor.ComponentKey
import dev.ikna.domain.governor.GovernorConfig
import dev.ikna.domain.governor.GovernorReason
import dev.ikna.domain.grading.DERIVED_GRADING_VERSION
import dev.ikna.domain.grading.DerivedGrading
import dev.ikna.domain.grading.GRADING_WINDOW_SIZE
import dev.ikna.domain.grading.INPUT_KEYBOARD
import dev.ikna.domain.grading.INPUT_SWIPE
import dev.ikna.domain.grading.PEEK_REQUIRED
import dev.ikna.domain.session.Level
import dev.ikna.domain.session.ReviewSignals
import dev.ikna.domain.session.SessionCard
import dev.ikna.domain.session.SessionBuilder
import java.nio.file.Files
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.TimeZone
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Real Room integration tests for the Phase 1 & Phase 2 engine refactor. */
class EngineCoreAuditIntegrationTest {

    private class Fixture {
        val home = Files.createTempDirectory("ikna-engine-audit-").toFile()
        val file = home.resolve("profile.db")
        val db = openIknaDatabase(file)
        var hidden = emptySet<String>()
        val config = GovernorConfig(earnedNewPerReviews = 4)
        val components = ComponentRepository(db.componentDao(), db.chunkDao(), db.reviewDao(), db)
        fun repo(
            statsDao: StatsDao = db.statsDao(),
            planDao: PlanDao = db.planDao(),
            cardDao: CardDao = db.cardDao(),
            chunkDao: ChunkDao = db.chunkDao(),
            config: GovernorConfig = this.config,
            reviewDao: ReviewDao = db.reviewDao()
        ) = LearningRepository(
            db, cardDao, chunkDao, reviewDao, statsDao,
            db.governorDao(), planDao, db.browseDao(),
            components, Scheduler(dayStartHour = config.dayStartHour), ChunkSelector(), config
        ).also { it.suppressedChunks = { hidden } }
        fun close() { db.close(); home.deleteRecursively() }
    }

    private suspend fun fixture(block: suspend (Fixture) -> Unit) {
        val f = Fixture()
        try { block(f) } finally { f.close() }
    }

    @Test
    fun `repeated AGAIN lapses never earn new cards while recalled reviews still do`() = runBlocking {
        fixture { f ->
            f.db.chunkDao().upsertPack(PackEntity("pack", 1, "en", 3, NOW))
            val ids = listOf("req", "fresh-1", "fresh-2")
            f.db.chunkDao().insertChunksIgnore(ids.mapIndexed { i, id ->
                ChunkEntity(id, "pack", "en", id, "context $id", "tr $id", 0, id.length, i)
            })
            f.db.chunkDao().insertTokensIgnore(ids.map { id ->
                ChunkTokenEntity(id, 0, id, id, "NOUN", true, true, 1.0)
            })
            f.db.chunkDao().upsertPackChunks(ids.mapIndexed { i, id -> PackChunkEntity("pack", id, i) })
            f.db.cardDao().upsert(CardEntity("req", 0, 3.0, 5.0, NOW, NOW - DAY_MS, NOW - 2 * DAY_MS, reps = 3, isNew = false))
            f.db.planDao().upsert(DailyPlanEntity(DAY, "req:0", 1, 40, 1, 0, "NO_HEADROOM", 0, NOW - 1000))
            f.db.statsDao().upsert(DailyStatEntity(DAY, 0, 1, 0L, 1.0, false, 0))

            var planReads = 0
            var statReads = 0
            val plans = f.db.planDao()
            val stats = f.db.statsDao()
            val repo = f.repo(
                statsDao = object : StatsDao by stats {
                    override suspend fun day(day: String): DailyStatEntity? {
                        statReads++
                        return stats.day(day)
                    }
                },
                planDao = object : PlanDao by plans {
                    override suspend fun plan(day: String): DailyPlanEntity? {
                        planReads++
                        return plans.plan(day)
                    }
                }
            )
            val card = SessionBuilder(f.db.cardDao(), f.db.chunkDao(), f.config).materialize(listOf("req:0")).single()

            // Failing 6 times in a row must NEVER reward the learner with a new card.
            for (i in 0 until 6) {
                repo.answer(card, Rating.AGAIN, 1500L, NOW + i * 1000L)
            }
            assertNull("Repeated AGAIN must not introduce fresh-1", f.db.cardDao().card("fresh-1", 0))
            assertNull("Repeated AGAIN must not introduce fresh-2", f.db.cardDao().card("fresh-2", 0))

            // 5 recalled GOOD answers (1 obligation + 4 beyond) still earn 1 new card.
            for (i in 0 until 5) {
                repo.answer(card, Rating.GOOD, 1500L, NOW + 10_000L + i * 1000L)
            }
            assertNotNull("Recalled answers beyond obligation should earn a new card", f.db.cardDao().card("fresh-1", 0))
            assertNull(f.db.cardDao().card("fresh-2", 0))
            val progress = checkNotNull(stats.day(DAY))
            assertEquals(11, progress.reviewsDone)
            assertEquals(5, progress.correctCount)
            assertEquals(2, progress.newIntroduced)
            assertEquals(16_500L, progress.activeMs)
            assertTrue(progress.planCompleted)
            val plan = checkNotNull(plans.plan(DAY))
            assertEquals(listOf("req:0", "fresh-1:0"), plan.ids)
            assertEquals(2, plan.plannedTotal)
            assertEquals(1, plan.extraRequested)
            // One plan/stat read per answer and one additional stat read for the introduction.
            assertEquals(11, planReads)
            assertEquals(12, statReads)
        }
    }

    @Test
    fun `resetProgressWithBoundary isolates live governor signals and daily plan from pre-reset reviews`() = runBlocking {
        fixture { f ->
            f.db.chunkDao().upsertPack(PackEntity("pack", 1, "en", 3, NOW))
            val ids = listOf("c1", "c2", "c3")
            f.db.chunkDao().insertChunksIgnore(ids.mapIndexed { i, id ->
                ChunkEntity(id, "pack", "en", id, "sentence $id", "meaning $id", 0, id.length, i)
            })
            f.db.chunkDao().insertTokensIgnore(ids.map { id ->
                ChunkTokenEntity(id, 0, id, id, "NOUN", true, true, 1.0)
            })
            f.db.chunkDao().upsertPackChunks(ids.mapIndexed { i, id -> PackChunkEntity("pack", id, i) })

            val repo = f.repo()
            val initialSession = repo.buildSession(now = NOW - 14 * DAY_MS)
            assertTrue(initialSession.cards.isNotEmpty())
            for ((idx, card) in initialSession.cards.withIndex()) {
                repo.answer(card, Rating.AGAIN, 2000L, NOW - 14 * DAY_MS + idx * 1000L)
            }

            // Reset progress today — archived rows remain in `reviews`, but boundary is recorded.
            repo.resetProgressWithBoundary()

            val signals = repo.collectSignals(NOW)
            assertEquals("Pre-reset reviews must not leak into totalReviews", 0, signals.totalReviews)
            assertEquals("Pre-reset timestamps must not trigger absence gap", 0, signals.daysSinceLastSession)
            assertEquals("Pre-reset failures must not tank post-reset accuracy", 1.0, signals.accuracyRecent, 1e-9)

            val freshPlan = repo.ensureDailyPlan(NOW)
            assertEquals(GovernorReason.FIRST_RUN.name, freshPlan.reason)
            assertTrue("Fresh post-reset plan should introduce cards cleanly", freshPlan.plannedTotal > 0)
        }
    }

    @Test
    fun `governor accuracy counts the same retained review window in SQLite`() = runBlocking {
        fixture { f ->
            val dao = f.db.reviewDao()
            fun review(event: String, offset: Long, rating: Int, input: Int? = null, version: Int? = null) =
                ReviewEntity(chunkId = "target", level = 0, ts = NOW + offset, rating = rating,
                    elapsedDays = 0.0, stabilityBefore = 3.0, stabilityAfter = 3.0,
                    difficultyBefore = 5.0, difficultyAfter = 5.0, durationMs = 0, wasAmnesty = false,
                    inputRating = input, gradingVersion = version, eventId = event)
            val archived = dao.insert(review("archived", 1, 4))
            dao.insertAll(listOf(
                review("legacy", -4, 2, input = 4),
                review("derived", -3, 2, input = 3, version = DERIVED_GRADING_VERSION),
                review("missing-input", -6, 3, version = DERIVED_GRADING_VERSION),
                review("a", -2, 2, input = 3, version = DERIVED_GRADING_VERSION + 1),
                review("z", -2, 3)
            ))
            val retracted = dao.insert(review("retracted", 1, 4))
            dao.insert(review("undo", 2, 0).copy(undoOf = retracted))

            for (cutoff in listOf(0L, archived, retracted + 1)) {
                for (limit in listOf(0, 1, 3, 200, -1)) {
                    val baseline = dao.recentAfter(cutoff, limit)
                    val counts = dao.recentOutcomeCounts(cutoff, limit, DERIVED_GRADING_VERSION)
                    assertEquals(baseline.size, counts.sampleSize)
                    assertEquals(baseline.count { it.outcomeRating >= 3 }, counts.recalled)
                }
            }

            val repo = f.repo().apply { syncHistoryBoundary = { archived } }
            assertEquals(3.0 / 5, repo.collectSignals(NOW).accuracyRecent, 0.0)
        }
    }

    @Test
    fun `live answer keeps the original timing window for swipe and keyboard`() = runBlocking {
        fixture { f ->
            val dao = f.db.reviewDao()
            val repo = f.repo().also { it.derivedGradingEnabled = { true } }
            for (input in listOf(INPUT_SWIPE, INPUT_KEYBOARD)) {
                val swipe = input == INPUT_SWIPE
                dao.insertAll(List(220) { index ->
                    ReviewEntity(
                        chunkId = "calibration", level = 0, ts = NOW - 221 + index,
                        rating = Rating.GOOD.value, elapsedDays = 0.0, stabilityBefore = 1.0,
                        stabilityAfter = 1.0, difficultyBefore = 5.0, difficultyAfter = 5.0,
                        durationMs = 1000, wasAmnesty = false, latencyMs = 1000L + index,
                        swipeVelocityX = if (!swipe) null else if (index >= 69) Float.POSITIVE_INFINITY else 50f,
                        peeked = true, inputRating = Rating.GOOD.value, presentationLength = 4,
                        inputMethod = input, peekSemantics = PEEK_REQUIRED, eventId = "$input-$index"
                    )
                })
                val fullRows = dao.recentGradingTimings(input, PEEK_REQUIRED, GRADING_WINDOW_SIZE, NOW)
                val baselineWindow = gradingWindowFromReviews(fullRows.asReversed(), input)
                // Non-finite velocities are rejected only after the newest 200 rows are selected.
                assertEquals(if (swipe) 49 else 200, baselineWindow.size)
                val chunk = ChunkEntity(input, "deck", "en", "word", "word", "meaning", 0, 4, 0)
                val card = CardEntity(input, 0, 3.0, 5.0, NOW, NOW - DAY_MS, NOW - DAY_MS, reps = 8, isNew = false)
                val signals = ReviewSignals(
                    latencyMs = 1600, swipeVelocityX = if (swipe) 50f else null,
                    peeked = true, inputMethod = input, peekSemantics = PEEK_REQUIRED
                )
                val baseline = DerivedGrading.decide(
                    Rating.GOOD, signals, 0, 4, baselineWindow, enabled = true, easyEligible = true
                )
                assertEquals(if (swipe) "warmup" else "slow_verified", baseline.reason)
                repo.answer(SessionCard(card, chunk, Level.RECOGNITION, fromAmnesty = false),
                    Rating.GOOD, 1600, NOW, signals)
                val saved = dao.afterId(fullRows.maxOf { it.id }).single()
                assertEquals(baseline.rating.value, saved.rating)
                assertEquals(baseline.reason, saved.gradingReason)
                assertEquals(baseline.timingDiscardReason, saved.timingDiscardReason)
            }
        }
    }

    @Test
    fun `plan coalesces schedule signals while standalone keeps separate reads`() = runBlocking {
        fixture { f ->
            val cards = f.db.cardDao()
            val future = CardEntity("future", 0, 3.0, 5.0, NOW + 1, NOW - DAY_MS, NOW, reps = 2, isNew = false)

            suspend fun checkCounts(expected: PlannedScheduleSignals) {
                val individual = PlannedScheduleSignals(cards.dueCount(NOW), cards.amnestyCount(), cards.hasAny())
                assertEquals(expected, individual)
                assertEquals(individual, cards.plannedScheduleSignals(NOW))
            }

            checkCounts(PlannedScheduleSignals(0, 0, false))
            cards.upsert(future.copy(chunkId = "retired", level = 1, dueAt = NOW))
            checkCounts(PlannedScheduleSignals(0, 0, false))
            cards.upsert(future)
            checkCounts(PlannedScheduleSignals(0, 0, true))
            cards.upsertAll(listOf(
                future.copy(chunkId = "due-now", dueAt = NOW),
                future.copy(chunkId = "amnesty", dueAt = NOW, inAmnesty = true)
            ))
            checkCounts(PlannedScheduleSignals(1, 1, true))

            val reads = mutableListOf<String>()
            val repo = f.repo(cardDao = object : CardDao by cards {
                override suspend fun dueCount(until: Long): Int {
                    reads += "due"
                    return cards.dueCount(until)
                }
                override suspend fun amnestyCount(): Int {
                    reads += "amnesty"
                    return cards.amnestyCount()
                }
                override suspend fun hasAny(): Boolean {
                    reads += "exists"
                    return cards.hasAny()
                }
                override suspend fun plannedScheduleSignals(until: Long): PlannedScheduleSignals {
                    reads += "combined"
                    return cards.plannedScheduleSignals(until)
                }
            })
            val standalone = repo.collectSignals(NOW)
            assertEquals(listOf("due", "amnesty", "exists"), reads)
            assertTrue(standalone.hasScheduledCards)
            reads.clear()

            repo.ensureDailyPlan(NOW)
            assertEquals(listOf("combined"), reads)
            val logged = f.db.governorDao().recent(1).single()
            assertEquals(standalone.dueToday, logged.dueToday)
            assertEquals(standalone.backlog, logged.backlog)
            assertEquals(0, logged.allowedNew)
        }
    }

    @Test
    fun `plan forecast counts adjacent windows in one Room read`() = runBlocking {
        fixture { f ->
            val cards = f.db.cardDao()
            val offsets = listOf(0L, 1L, DAY_MS, DAY_MS + 1, 3 * DAY_MS, 3 * DAY_MS + 1)
            val scheduled = offsets.mapIndexed { index, offset ->
                CardEntity("due-$index", 0, 3.0, 5.0, NOW + offset, NOW - DAY_MS, NOW - DAY_MS,
                    reps = 2, isNew = false)
            }
            cards.upsertAll(scheduled + listOf(
                scheduled[1].copy(chunkId = "amnesty", inAmnesty = true),
                scheduled[1].copy(chunkId = "retired", level = 1)
            ))
            val windows = mutableListOf<Pair<Long, Long>>()
            val repo = f.repo(cardDao = object : CardDao by cards {
                override suspend fun dueBetween(from: Long, to: Long): Int {
                    windows.add(Pair(from, to))
                    return cards.dueBetween(from, to)
                }
            })

            val separate = repo.collectSignals(NOW).forecastAvg3d
            assertEquals(4.0 / 3, separate, 0.0)
            assertEquals(3, windows.size)
            windows.clear()

            repo.ensureDailyPlan(NOW)
            assertEquals(separate, f.db.governorDao().recent(1).single().forecastAvg3d, 0.0)
            assertEquals(listOf(NOW to (NOW + 3 * DAY_MS)), windows)
        }
    }

    @Test
    fun `empty and wrapped plan forecast windows retain the standalone read path`() = runBlocking {
        for ((horizon, now) in listOf(0 to NOW, 3 to (Long.MAX_VALUE - DAY_MS))) {
            fixture { f ->
                val cards = f.db.cardDao()
                val windows = mutableListOf<Pair<Long, Long>>()
                val repo = f.repo(
                    config = f.config.copy(forecastHorizonDays = horizon),
                    cardDao = object : CardDao by cards {
                        override suspend fun dueBetween(from: Long, to: Long): Int {
                            windows.add(from to to)
                            return cards.dueBetween(from, to)
                        }
                    }
                )
                val expected = (1..horizon).map { day ->
                    now + (day - 1) * DAY_MS to now + day * DAY_MS
                }
                val standalone = repo.collectSignals(now)
                assertEquals(expected, windows)
                windows.clear()

                repo.ensureDailyPlan(now)
                assertEquals(expected, windows)
                assertEquals(standalone.forecastAvg3d, f.db.governorDao().recent(1).single().forecastAvg3d, 0.0)
            }
        }
    }

    @Test
    fun `statistics digest keeps its active repeat window and captures the day boundary after reading it`() = runBlocking {
        val originalZone = TimeZone.getDefault()
        val utc = TimeZone.getTimeZone("UTC")
        val twoHoursAhead = TimeZone.getTimeZone("GMT+02:00")
        try {
            TimeZone.setDefault(utc)
            fixture { f ->
                val now = Instant.parse("2026-10-12T03:30:00Z").toEpochMilli()
                val windowStart = now - 30 * DAY_MS
                val reviews = f.db.reviewDao()
                fun row(id: String, ts: Long, prevIsNew: Boolean?) =
                    ReviewRecord(chunkId = id, ts = ts, rating = Rating.GOOD.value,
                        prevIsNew = prevIsNew, eventId = id).toEntity()

                val archived = reviews.insert(row("archived", now - 1, false))
                f.db.historyBoundaryDao().put(HistoryBoundaryEntity(afterLocalId = archived, token = "digest-reset"))
                reviews.insertAll(listOf(
                    row("outside-window", windowStart - 1, false),
                    row("window-start", windowStart, false),
                    row("repeat", now - 2, false),
                    row("first-contact", now - 3, true),
                    row("unknown-first-contact", now - 4, null)
                ))
                val retracted = reviews.insert(row("retracted", now - 5, false))
                reviews.insert(row("undo", now - 4, false).copy(rating = 0, undoOf = retracted))
                f.db.statsDao().upsert(DailyStatEntity("2026-10-12", 1, 0, 0L, 1.0, false))

                val repo = f.repo(reviewDao = object : ReviewDao by reviews {
                    override suspend fun sinceAfter(from: Long, afterLocalId: Long): List<ReviewEntity> {
                        assertEquals(windowStart, from)
                        assertEquals(archived, afterLocalId)
                        return reviews.sinceAfter(from, afterLocalId).also { TimeZone.setDefault(twoHoursAhead) }
                    }
                })
                val digest = repo.statsDigest(now)
                assertEquals(2, digest.answers30)
                assertEquals(2, digest.retentionSample)
                assertEquals(6, digest.totalAnswers)
                assertEquals(6, digest.targetsWithHistory)

                TimeZone.setDefault(utc)
                assertEquals("2026-10-11", repo.dayKey(now))
                assertEquals(listOf(true), repo.activityMap(days = 1, now = now))
            }
        } finally {
            TimeZone.setDefault(originalZone)
        }
    }

    @Test
    fun `historical governor windows share the first study boundary and keep their read order`() = runBlocking {
        val originalZone = TimeZone.getDefault()
        val utc = TimeZone.getTimeZone("UTC")
        val twoHoursAhead = TimeZone.getTimeZone("GMT+02:00")
        try {
            TimeZone.setDefault(twoHoursAhead)
            fixture { f ->
                val now = Instant.parse("2026-10-12T03:30:00Z").toEpochMilli()
                val chunks = f.db.chunkDao()
                chunks.upsertPack(PackEntity("pack", 1, "en", 1, now))
                chunks.insertChunksIgnore(listOf(ChunkEntity("fresh", "pack", "en", "fresh",
                    "fresh example", "meaning", 0, 5, 0)))
                chunks.insertTokensIgnore(listOf(ChunkTokenEntity("fresh", 0, "fresh", "fresh",
                    "NOUN", true, true, 1.0)))
                chunks.upsertPackChunks(listOf(PackChunkEntity("pack", "fresh", 0)))

                val stats = f.db.statsDao()
                stats.upsertAll(listOf(
                    DailyStatEntity("2026-10-11", 10, 0, 0L, 1.0, true),
                    DailyStatEntity("2026-10-10", 30, 0, 0L, 0.6, true),
                    DailyStatEntity("2026-10-09", 10, 0, 0L, 1.0, true),
                    DailyStatEntity("2026-10-08", 10, 0, 0L, 1.0, true),
                    DailyStatEntity("2026-09-20", 10, 0, 0L, 1.0, true)
                ))

                val reads = mutableListOf<String>()
                val repo = f.repo(statsDao = object : StatsDao by stats {
                    override suspend fun day(day: String): DailyStatEntity? {
                        reads += "day $day"
                        return stats.day(day)
                    }

                    override suspend fun lastDays(limit: Int): List<DailyStatEntity> {
                        reads += "last $limit"
                        if (limit == 30) TimeZone.setDefault(twoHoursAhead)
                        return stats.lastDays(limit)
                    }

                    override suspend fun firstDay(): String? {
                        reads += "first"
                        return stats.firstDay()
                    }

                    override suspend fun newIntroducedSince(fromDay: String): Int? {
                        reads += "introductions $fromDay"
                        return stats.newIntroducedSince(fromDay)
                    }
                })
                TimeZone.setDefault(utc)
                val signals = repo.collectSignals(now, targetOverride = 40)
                assertEquals(listOf("day 2026-10-11", "last 30", "last 21", "first",
                    "introductions 2026-10-05", "last 90", "last 14"), reads)
                assertEquals("2026-10-12", repo.dayKey(now))
                assertEquals(4, signals.cleanDays)
                assertEquals(21, signals.daysSinceStart)
                assertEquals(3, signals.daysSinceReturn)
                assertTrue(signals.overheated)

                val plan = repo.ensureDailyPlan(now)
                assertEquals(listOf("fresh:0"), plan.ids)
                assertEquals(1, stats.day("2026-10-11")?.newIntroduced)
                assertNull(stats.day("2026-10-12"))
                val logged = f.db.governorDao().recent(1).single()
                assertEquals(signals.cleanDays, logged.cleanDays)
                assertEquals(signals.daysSinceStart, logged.daysSinceStart)
                assertEquals(signals.daysSinceReturn, logged.daysSinceReturn)
                assertTrue(logged.overheated)
            }
        } finally {
            TimeZone.setDefault(originalZone)
        }
    }

    @Test
    fun `plan and diagnostics use the same night rule`() = runBlocking {
        data class NightCase(val time: String, val rating: Rating?, val reason: GovernorReason)

        val cases = listOf(
            NightCase("20:59", Rating.GOOD, GovernorReason.OK),
            NightCase("21:00", Rating.GOOD, GovernorReason.LATE_NIGHT),
            NightCase("04:59", Rating.GOOD, GovernorReason.LATE_NIGHT),
            NightCase("05:00", Rating.GOOD, GovernorReason.OK),
            NightCase("21:00", null, GovernorReason.FIRST_RUN),
            NightCase("21:00", Rating.AGAIN, GovernorReason.LOW_ACCURACY)
        )
        for (case in cases) {
            fixture { f ->
                val now = LocalDate.of(2026, 10, 12).atTime(LocalTime.parse(case.time))
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val config = f.config.copy(dayStartHour = 5, nightCutoffHour = 21, minActivityRatio = 0.0)
                val repo = f.repo(config = config).apply { autoLoad = false }
                case.rating?.let { rating ->
                    val reviewedAt = now - 60_000
                    f.db.reviewDao().insert(ReviewRecord(chunkId = "reviewed", ts = reviewedAt,
                        rating = rating.value, eventId = "prior-review").toEntity())
                    // One recent introduction keeps the safety valve closed.
                    f.db.statsDao().upsert(DailyStatEntity(repo.dayKey(reviewedAt), 1, 1, 0L,
                        if (rating == Rating.GOOD) 1.0 else 0.0, true))
                    f.db.cardDao().upsert(CardEntity("due", 0, 3.0, 5.0, now, reviewedAt, reviewedAt,
                        reps = 2, isNew = false))
                }

                val preview = repo.developerDiagnostics(now)
                assertEquals(case.toString(), case.reason.name, preview.governorReason)
                assertNull(f.db.planDao().plan(repo.dayKey(now)))
                val plan = repo.ensureDailyPlan(now)
                val logged = f.db.governorDao().recent(1).single()
                assertEquals(case.toString(), preview.governorReason, plan.reason)
                assertEquals(case.toString(), preview.allowedNew, plan.allowedNew)
                assertEquals(case.toString(), preview.governorReason, logged.reason)
                assertEquals(case.toString(), preview.allowedNew, logged.allowedNew)
                assertEquals(case.toString(), case.reason in setOf(GovernorReason.OK, GovernorReason.FIRST_RUN),
                    plan.allowedNew > 0)
                if (case.rating == null) {
                    assertEquals(config.maxNewPerDay, plan.allowedNew)
                } else {
                    assertEquals(listOf("due:0"), plan.ids)
                }
            }
        }
    }

    @Test
    fun `diagnostics previews stored or fallback load without changing the saved plan`() = runBlocking {
        fixture { f ->
            val repo = f.repo().apply {
                autoLoad = false
                dailyTargetOverride = 31
            }
            val storedPlan = DailyPlanEntity(repo.dayKey(NOW), "", 0, 40, 0, 0, "OK", 0, NOW)
            f.db.planDao().upsert(storedPlan)
            f.db.statsDao().upsertAll(listOf(20, 30, 40).mapIndexed { daysAgo, count ->
                DailyStatEntity(repo.dayKey(NOW - daysAgo * DAY_MS), count, 0, 0L, 1.0, true)
            })

            suspend fun previewCapacity(setting: LearningRepository.LoadSetting?, expected: Int) {
                var settingsReads = 0
                repo.loadSettings = setting?.let { stored ->
                    suspend {
                        settingsReads++
                        stored
                    }
                }
                val diagnostics = repo.developerDiagnostics(NOW)
                assertEquals(expected, diagnostics.capacity)
                assertEquals(storedPlan.reason, diagnostics.planReason)
                assertEquals(if (setting == null) 0 else 1, settingsReads)
                assertEquals(31, repo.currentDailyTarget())
            }

            previewCapacity(LearningRepository.LoadSetting(auto = false, manual = 57), 57)
            previewCapacity(LearningRepository.LoadSetting(auto = true, manual = 57), 34)
            previewCapacity(null, 31)
            assertEquals(storedPlan, f.db.planDao().plan(storedPlan.day))
            assertTrue(f.db.governorDao().recent(1).isEmpty())
        }
    }

    @Test
    fun `signal override only affects activity credit and reads no stored settings`() = runBlocking {
        fixture { f ->
            val repo = f.repo().apply {
                autoLoad = false
                dailyTargetOverride = 40
            }
            f.db.statsDao().upsert(DailyStatEntity(repo.dayKey(NOW), 3, 0, 0L, 1.0, false, 3))
            var settingsReads = 0
            repo.loadSettings = {
                settingsReads++
                LearningRepository.LoadSetting(auto = false, manual = 30)
            }

            val normal = repo.collectSignals(NOW)
            assertEquals(3 / (40 * f.config.idleCreditRatio), normal.activityRatio, 0.0)
            val overridden = repo.collectSignals(NOW, targetOverride = 20)
            assertEquals(normal.copy(activityRatio = 3 / (20 * f.config.idleCreditRatio)), overridden)
            assertEquals(0, settingsReads)

            repo.ensureDailyPlan(NOW)
            assertEquals(1, settingsReads)
            assertEquals(3 / (30 * f.config.idleCreditRatio), f.db.governorDao().recent(1).single().activityRatio, 0.0)
        }
    }

    @Test
    fun `remainingByDeck and pickForDay exclude suppressed chunks cleanly`() = runBlocking {
        fixture { f ->
            f.db.chunkDao().upsertPack(PackEntity("pack", 1, "en", 3, NOW))
            val ids = listOf("keep-1", "bad-1", "keep-2")
            f.db.chunkDao().insertChunksIgnore(ids.mapIndexed { i, id ->
                ChunkEntity(id, "pack", "en", id, "sentence $id", "meaning $id", 0, id.length, i)
            })
            f.db.chunkDao().insertTokensIgnore(ids.map { id ->
                ChunkTokenEntity(id, 0, id, id, "NOUN", true, true, 1.0)
            })
            f.db.chunkDao().upsertPackChunks(ids.mapIndexed { i, id -> PackChunkEntity("pack", id, i) })
            f.db.cardDao().upsertAll(ids.map { id ->
                CardEntity(id, 0, 3.0, 5.0, NOW - 1000L, NOW - 2 * DAY_MS, NOW - 5 * DAY_MS, reps = 2, isNew = false)
            })
            f.db.planDao().upsert(DailyPlanEntity(DAY, "keep-1:0,bad-1:0,keep-2:0", 3, 40, 0, 0, "OK", 0, NOW - 1000))

            f.hidden = setOf("bad-1")
            val repo = f.repo()
            assertEquals(mapOf("pack" to 2), repo.remainingByDeck(NOW))
            assertEquals(2, repo.todayStudySummary(NOW).remaining)
        }
    }

    @Test
    fun `indexed materialization retains ordered classic cards and resolves their contexts`() = runBlocking {
        fixture { f ->
            val chunks = f.db.chunkDao()
            val cards = f.db.cardDao()
            val ids = List(1002) { "target:$it" }
            chunks.insertChunksIgnore((ids + "no-schedule").mapIndexed { i, id ->
                ChunkEntity(id, "pack", "en", id, "sentence $id", "meaning $id", 0, id.length, i)
            })
            val matureId = ids.first()
            val scheduled = (ids + "no-text").map { id ->
                CardEntity(id, 0, if (id == matureId) 25.0 else 3.0, 5.0, NOW, NOW - DAY_MS, NOW,
                    reps = 3, isNew = false, inAmnesty = id == matureId)
            }
            cards.upsertAll(scheduled + scheduled.first().copy(level = 1))
            chunks.upsertChunkContexts(List(2) { i ->
                ChunkContextEntity("pack", matureId, "context-$i", "meaning", "test",
                    "alternate $i", "translation $i", 0, 9, i, tokensJson = "[]")
            })
            val keys = listOf("$matureId:1", "no-text:0", "no-schedule:0", "$matureId:00") +
                scheduled.dropLast(1).map { it.key }.reversed() + List(2) { "$matureId:0" }
            val baseline = cards.byKeys(keys).filter { it.level == 0 }.associateBy { it.key }

            val scheduleBatches = mutableListOf<Int>()
            val chunkBatches = mutableListOf<Int>()
            val builder = SessionBuilder(
                object : CardDao by cards {
                    override suspend fun byKeys(keys: List<String>) = error("scan through the composite text key")
                    override suspend fun classicCardsForChunks(chunkIds: List<String>): List<CardEntity> {
                        scheduleBatches += chunkIds.size
                        return cards.classicCardsForChunks(chunkIds)
                    }
                },
                object : ChunkDao by chunks {
                    override suspend fun chunks(ids: List<String>): List<ChunkEntity> {
                        chunkBatches += ids.size
                        return chunks.chunks(ids)
                    }
                },
                f.config
            )
            val materialized = builder.materialize(keys)
            assertEquals(keys.mapNotNull(baseline::get).filterNot { it.chunkId == "no-text" },
                materialized.map { it.card })
            assertEquals(listOf(999, 5), scheduleBatches)
            assertEquals(listOf(999, 4), chunkBatches)
            assertEquals(List(3) { "alternate 1" }, materialized.takeLast(3).map { it.chunk.contextSentence })
            assertTrue(materialized.takeLast(3).all { it.fromAmnesty })
        }
    }

    @Test
    fun `queue counts use schedules and target existence without loading presentation`() = runBlocking {
        fixture { f ->
            val chunks = f.db.chunkDao()
            val cards = f.db.cardDao()
            val reviews = f.db.reviewDao()
            for (pack in listOf("pack-a", "pack-b")) chunks.upsertPack(PackEntity(pack, 1, "en", 8, NOW))
            val ids = listOf("shared:target", "new", "retired", "missing-content",
                "missing-schedule", "hidden", "answered-hidden", "new-with-reps")
            chunks.insertChunksIgnore(ids.filter { it != "missing-content" }.mapIndexed { i, id ->
                ChunkEntity(id, "pack-a", "en", id, "sentence $id", "meaning $id", 0, id.length, i)
            })
            chunks.upsertPackChunks(ids.mapIndexed { i, id ->
                PackChunkEntity(if (id == "new") "pack-b" else "pack-a", id, i)
            } + PackChunkEntity("pack-b", "shared:target", 10))
            cards.upsertAll(ids.filter { it != "missing-schedule" }.map { id ->
                CardEntity(id, if (id == "retired") 1 else 0, 25.0, 5.0, NOW, null, NOW,
                    reps = if (id == "new") 0 else 2, isNew = id == "new" || id == "new-with-reps")
            })
            f.db.planDao().upsert(DailyPlanEntity(DAY,
                ids.joinToString(",") { "$it:${if (it == "retired") 1 else 0}" },
                ids.size, 40, 0, 0, "RETURN_MODE", 0, NOW))
            val answer = ReviewRecord(chunkId = "answered-hidden", ts = NOW, rating = 3,
                durationMs = 100, eventId = "queue-answer").toEntity()
            val answerId = reviews.insert(answer)
            f.hidden = setOf("hidden", "answered-hidden")
            val repo = f.repo(
                cardDao = object : CardDao by cards {
                    override suspend fun byKeys(keys: List<String>) = error("queue counts do not load full schedules")
                },
                chunkDao = object : ChunkDao by chunks {
                    override suspend fun chunks(ids: List<String>) = error("queue counts do not load full chunks")
                    override suspend fun contextsForChunks(chunkIds: List<String>) = error("queue counts do not load contexts")
                }
            )

            val projected = cards.classicQueueCardsForChunks(listOf("shared:target", "retired", "missing-schedule"))
            assertEquals(listOf("shared:target:0"), projected.map { it.key })
            val expected = TodayStudySummary(3, started = true, returning = true,
                reviewOnly = false, reviewOnlyReason = GovernorReason.RETURN_MODE)
            assertEquals(expected, repo.todayStudySummary(NOW))
            assertEquals(3, repo.remainingTodayCount(NOW))
            assertEquals(mapOf("pack-a" to 2, "pack-b" to 2), repo.remainingByDeck(NOW))

            f.hidden += "new"
            assertEquals(expected.copy(remaining = 2, reviewOnly = true), repo.todayStudySummary(NOW))
            reviews.insert(answer.copy(rating = 0, undoOf = answerId, eventId = "queue-undo"))
            assertEquals(expected.copy(remaining = 2, started = false, reviewOnly = true), repo.todayStudySummary(NOW))
            assertEquals(mapOf("pack-a" to 2, "pack-b" to 1), repo.remainingByDeck(NOW))
        }
    }

    @Test
    fun `ComponentRepository respects spacing effect and isolates languages`() = runBlocking {
        fixture { f ->
            f.db.chunkDao().upsertPack(PackEntity("p-en", 1, "en", 1, NOW))
            f.db.chunkDao().upsertPack(PackEntity("p-de", 1, "de", 1, NOW))
            f.db.chunkDao().insertChunksIgnore(listOf(
                ChunkEntity("en-gift", "p-en", "en", "gift", "A gift", "Подарок", 2, 6, 1),
                ChunkEntity("de-gift", "p-de", "de", "Gift", "Das Gift", "Яд", 4, 8, 1)
            ))
            f.db.chunkDao().insertTokensIgnore(listOf(
                ChunkTokenEntity("en-gift", 0, "gift", "gift", "NOUN", true, true, 1.0),
                ChunkTokenEntity("de-gift", 0, "Gift", "gift", "NOUN", true, true, 1.0)
            ))

            // 10 massed repetitions of en-gift within 5 minutes must NOT inflate stability to hundreds of days.
            for (i in 0 until 10) {
                f.components.recordAnswer("en-gift", Rating.GOOD.value, NOW + i * 30_000L)
            }
            val massed = f.components.all()[ComponentKey.forLang("en", "gift", "NOUN")]
            assertNotNull(massed)
            assertTrue("Massed same-session repeats must not inflate stability; got ${massed!!.stabilityEst}", massed.stabilityEst < 3.0)

            // German "Gift" must remain completely separate from English "gift".
            assertNull(f.components.all()[ComponentKey.forLang("de", "gift", "NOUN")])

            // Spaced multi-day repetitions of de-gift grow stability significantly higher than massed practice.
            var t = NOW
            for (i in 0 until 6) {
                f.components.recordAnswer("de-gift", Rating.GOOD.value, t)
                t += (i + 1) * 2L * DAY_MS
            }
            val spaced = f.components.all()[ComponentKey.forLang("de", "gift", "NOUN")]
            assertNotNull(spaced)
            assertTrue(
                "Spaced multi-day practice (${spaced!!.stabilityEst}) must strongly exceed massed practice (${massed.stabilityEst})",
                spaced.stabilityEst > massed.stabilityEst * 4.0
            )
        }
    }

    companion object {
        private val NOW = LocalDateTime.of(2026, 10, 12, 12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        private const val DAY = "2026-10-12"
    }
}
