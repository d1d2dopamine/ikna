package dev.ikna.data.repo

import dev.ikna.data.db.DailyPlanEntity
import dev.ikna.data.db.DailyStatEntity
import dev.ikna.data.db.PlanDao
import dev.ikna.data.db.ReviewDao
import dev.ikna.data.db.StatsDao
import dev.ikna.domain.fsrs.Rating
import dev.ikna.domain.time.DayBoundary
import java.lang.reflect.Proxy
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/** Exercises the production answer counter and required-card check with synthetic DAO rows. */
class StudyDayProgressTest {
    @Test
    fun morningAnswerCompletesOnlyTheNewStudyPlanAcrossClockChanges() = runBlocking {
        for ((yesterday, today, boundaryUtc) in listOf(
            Triple("2026-03-28", "2026-03-29", "2026-03-29T02:00:00Z"),
            Triple("2026-10-24", "2026-10-25", "2026-10-25T03:00:00Z")
        )) {
            val start = Instant.parse(boundaryUtc).toEpochMilli()
            val boundary = DayBoundary(4, ZoneId.of("Europe/Warsaw"))
            val plans = mapOf(
                yesterday to plan(yesterday, "old-card:0", start - 60_000),
                today to plan(today, "new-card:0", start)
            )
            val stats = mutableMapOf<String, DailyStatEntity>()
            val journal = mutableListOf<Pair<Long, String>>()
            val reviewedSince = mutableListOf<Long>()
            val planDao = dao<PlanDao> { name, args -> when (name) {
                "plan" -> plans[args[0]]
                else -> error("Unexpected plan call: $name")
            } }
            val statsDao = dao<StatsDao> { name, args -> when (name) {
                "day" -> stats[args[0]]
                "upsert" -> { val row = args[0] as DailyStatEntity; stats[row.day] = row }
                else -> error("Unexpected stats call: $name")
            } }
            val reviewDao = dao<ReviewDao> { name, args -> when (name) {
                "answeredKeysSinceAfter" -> {
                    val since = args[0] as Long
                    reviewedSince.add(since)
                    journal.filter { (ts, _) -> ts >= since }.map { it.second }
                }
                else -> error("Unexpected review call: $name")
            } }
            val recording = DailyReviewStats(statsDao, planDao, reviewDao, { boundary }, { 0L }, { 1 })

            journal += (start - 1) to "old-card:0"
            val evening = recording.bumpDailyStat(start - 1, Rating.GOOD, 800)
            journal += start to "new-card:0"
            val morning = recording.bumpDailyStat(start, Rating.GOOD, 900)

            assertEquals(yesterday, evening.stats.day)
            assertEquals(today, morning.stats.day)
            assertEquals(1, morning.stats.reviewsDone)
            assertEquals(900L, morning.stats.activeMs)
            assertEquals(start, reviewedSince.last())
            assertTrue(morning.stats.planCompleted)
            assertEquals(evening.stats, stats[yesterday])
            assertEquals(today, morning.plan?.day)
        }
    }

    private fun plan(day: String, key: String, createdAt: Long) =
        DailyPlanEntity(day, key, 1, 1, 0, 0, "OK", 0, createdAt)

    private inline fun <reified T> dao(crossinline call: (String, Array<out Any>) -> Any?): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
            call(method.name, args ?: emptyArray())
        } as T
}
