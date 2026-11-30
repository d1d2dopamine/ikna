package dev.ikna.data.repo

import dev.ikna.data.db.DailyPlanEntity
import dev.ikna.data.db.PlanDao
import dev.ikna.domain.governor.GovernorReason
import dev.ikna.domain.session.classicOnly

/** Persists the daily plan. The caller owns the write lock and transaction boundaries. */
internal class DailyPlanStore(private val planDao: PlanDao) {
    suspend fun loadAndNormalize(day: String): DailyPlanEntity? {
        val stored = planDao.plan(day) ?: return null
        val active = stored.classicOnly()
        if (active != stored) planDao.upsert(active)
        return active
    }

    suspend fun storePlan(
        day: String,
        ids: List<String>,
        capacity: Int,
        allowedNew: Int,
        amnestyQuota: Int,
        reason: GovernorReason,
        now: Long
    ): DailyPlanEntity {
        val plan = DailyPlanEntity(
            day = day,
            plannedIds = ids.joinToString(","),
            plannedTotal = ids.size,
            capacity = capacity,
            allowedNew = allowedNew,
            amnestyQuota = amnestyQuota,
            reason = reason.name,
            extraRequested = 0,
            createdAt = now
        )
        planDao.upsert(plan)
        planDao.clearOtherThan(day)
        return plan
    }
}
