package dev.ikna.data.repo

import dev.ikna.data.db.GovernorDao
import dev.ikna.data.db.GovernorLogEntity
import dev.ikna.domain.governor.GovernorDecision
import dev.ikna.domain.governor.GovernorSignals

/** Records the governor's decision in the caller's daily-plan transaction. */
internal class DailyPlanGovernor(private val governorDao: GovernorDao) {
    suspend fun recordDecision(day: String, now: Long, signals: GovernorSignals, decision: GovernorDecision) {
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
