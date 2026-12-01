package dev.ikna.data.repo

import dev.ikna.data.db.CardDao
import dev.ikna.data.db.ReviewDao
import dev.ikna.data.db.StatsDao
import dev.ikna.domain.fsrs.DAY_MS
import dev.ikna.domain.governor.GovernorConfig
import dev.ikna.domain.governor.GovernorSignalCollector
import dev.ikna.domain.governor.GovernorSignals
import dev.ikna.domain.grading.DERIVED_GRADING_VERSION
import dev.ikna.domain.time.DayBoundary
import kotlin.math.max

/** Reads the governor's inputs in the caller's existing transaction, if any. */
internal class GovernorSignalReader(
    private val cardDao: CardDao,
    private val reviewDao: ReviewDao,
    private val statsDao: StatsDao,
    private val configProvider: () -> GovernorConfig,
    private val boundary: () -> DayBoundary,
    private val activeHistoryCutoff: suspend () -> Long,
    private val currentDailyTarget: suspend () -> Int,
    private val introductionService: () -> ChunkIntroductionService
) {
    private val config: GovernorConfig get() = configProvider()

    suspend fun collect(
        now: Long, targetOverride: Int?, inPlanTransaction: Boolean
    ): GovernorSignals {
        // These schedules share one snapshot until the plan transaction makes its next write.
        val scheduled = if (inPlanTransaction) cardDao.plannedScheduleSignals(now) else null
        val dueToday = scheduled?.dueToday ?: cardDao.dueCount(now)
        val backlog = scheduled?.backlog ?: cardDao.amnestyCount()

        val horizonDays = config.forecastHorizonDays
        val forecastEnd = now + horizonDays * DAY_MS
        // Inside the plan transaction, adjacent (from, to] windows share one
        // snapshot. Keep the per-day reads for other callers and wrapped bounds.
        val forecastTotal = if (inPlanTransaction && horizonDays > 0 && forecastEnd > now) {
            cardDao.dueBetween(now, forecastEnd)
        } else {
            (1..horizonDays).sumOf { day ->
                cardDao.dueBetween(now + (day - 1) * DAY_MS, now + day * DAY_MS)
            }
        }
        val forecastAvg = forecastTotal.toDouble() / max(1, horizonDays)

        val cutoff = activeHistoryCutoff()
        val recent = reviewDao.recentOutcomeCounts(cutoff, config.recentWindowSize, DERIVED_GRADING_VERSION)
        val accuracy = if (recent.sampleSize == 0) 1.0 else recent.recalled.toDouble() / recent.sampleSize

        val lastTs = reviewDao.lastReviewTsAfter(cutoff)
        val daysSince = if (lastTs == null) 0
        else ((startOfDay(now) - startOfDay(lastTs)) / DAY_MS).toInt()

        val today = statsDao.day(dayKey(now))
        val cleanDays = introductionService().countCleanDays(now, CLEAN_DAY_SCAN)
        val valveWindowStart = dayKey(now - config.safetyValveDays * DAY_MS)

        return GovernorSignals(
            dueToday = dueToday,
            forecastAvg3d = forecastAvg,
            backlog = backlog,
            accuracyRecent = accuracy,
            activityRatio = activityRatio(now, targetOverride),
            daysSinceLastSession = daysSince,
            daysSinceStart = introductionService().daysSinceStart(now),
            reviewsDoneToday = today?.reviewsDone ?: 0,
            cleanDays = cleanDays,
            newIntroducedLastWeek = statsDao.newIntroducedSince(valveWindowStart) ?: 0,
            totalReviews = reviewDao.totalAfter(cutoff),
            hasScheduledCards = scheduled?.hasScheduledCards ?: cardDao.hasAny(),
            daysSinceReturn = introductionService().daysSinceReturn(now, RETURN_SCAN_DAYS),
            overheated = introductionService().overheating(now)
        )
    }

    /**
     * How much work counts as a day fully used. Deliberately generous: a third
     * of the norm buys the whole day, because the goal is a queue that stays
     * small, not a quota that has to be met.
     */
    private suspend fun expectedForCredit(targetOverride: Int? = null): Double =
        max(
            config.dailyMinimumCards.toDouble(),
            (targetOverride ?: currentDailyTarget()) * config.idleCreditRatio
        )

    suspend fun activityRatio(now: Long, targetOverride: Int?): Double {
        val window = config.activityWindowDays
        val all = statsDao.lastDays(window * 3)
        return GovernorSignalCollector.computeActivityRatio(
            recentDays = all,
            todayKey = dayKey(now),
            cutoffKey = dayKey(now - (window - 1) * DAY_MS),
            windowDays = window,
            activeDaysPerWeek = config.activeDaysPerWeek,
            expectedForCredit = expectedForCredit(targetOverride)
        )
    }

    private fun dayKey(ts: Long): String = boundary().key(ts)

    private fun startOfDay(ts: Long): Long = boundary().startOfDay(ts)

    private companion object {
        const val CLEAN_DAY_SCAN = 30
        const val RETURN_SCAN_DAYS = 90
    }
}
