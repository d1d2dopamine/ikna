package dev.ikna.data.repo

import dev.ikna.data.db.GovernorDao
import dev.ikna.data.db.GovernorLogEntity
import dev.ikna.data.db.StatsDao
import dev.ikna.domain.governor.GovernorDecision
import dev.ikna.domain.governor.GovernorReason
import dev.ikna.domain.governor.GovernorSignals
import dev.ikna.domain.governor.dailyNewRoom
import dev.ikna.domain.governor.ruledOnceToday
import dev.ikna.domain.time.DayBoundary

/** Applies the night rule, authorises the day's budget, and records the governor's decision. */
internal class DailyPlanGovernor(
    private val governorDao: GovernorDao,
    private val statsDao: StatsDao,
    private val planDayBoundary: () -> DayBoundary,
    private val nightCutoffHour: () -> Int
) {
    data class Budget(val authorised: GovernorDecision, val roomNew: Int)

    fun withNightRule(decision: GovernorDecision, now: Long): GovernorDecision {
        if (decision.allowedNew <= 0 || decision.reason == GovernorReason.FIRST_RUN) {
            return decision
        }
        if (!planDayBoundary().isNight(now, nightCutoffHour())) return decision
        return decision.copy(allowedNew = 0, reason = GovernorReason.LATE_NIGHT)
    }

    suspend fun authoriseAndRecord(
        day: String,
        now: Long,
        signals: GovernorSignals,
        decision: GovernorDecision
    ): Budget {
        // Read before the row below is written, or the day would find itself.
        val ruledEarlier = governorDao.firstForDay(day)
        val authorisedNew = ruledOnceToday(ruledEarlier?.allowedNew, decision.allowedNew)
        val authorisedCapacity = ruledOnceToday(ruledEarlier?.capacity, decision.capacity)
        val roomNew = dailyNewRoom(authorisedNew, statsDao.day(day)?.newIntroduced ?: 0)
        val authorised = decision.copy(
            capacity = authorisedCapacity,
            allowedNew = authorisedNew
        )

        recordDecision(day, now, signals, decision)
        return Budget(authorised, roomNew)
    }

    private suspend fun recordDecision(day: String, now: Long, signals: GovernorSignals, decision: GovernorDecision) {
        governorDao.insert(
            GovernorLogEntity(
                ts = now,
                day = day,
                dueToday = signals.dueToday,
                forecastAvg3d = signals.forecastAvg3d,
                backlog = signals.backlog,
                accuracyRecent = signals.accuracyRecent,
                daysSinceLastSession = signals.daysSinceLastSession,
                reviewsDoneToday = signals.reviewsDoneToday,
                capacity = decision.capacity,
                headroom = decision.headroom,
                allowedNew = decision.allowedNew,
                reason = decision.gate
                    ?.let { decision.reason.name + "/" + it.name }
                    ?: decision.reason.name,
                activityRatio = signals.activityRatio,
                daysSinceStart = signals.daysSinceStart,
                cleanDays = signals.cleanDays,
                newIntroducedLastWeek = signals.newIntroducedLastWeek,
                totalReviews = signals.totalReviews,
                daysSinceReturn = signals.daysSinceReturn,
                overheated = signals.overheated,
                newCeiling = decision.newCeiling,
                gate = decision.gate?.name
            )
        )
    }
}
