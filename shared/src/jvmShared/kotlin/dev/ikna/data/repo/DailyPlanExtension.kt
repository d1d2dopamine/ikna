package dev.ikna.data.repo

import dev.ikna.data.db.CardEntity
import dev.ikna.data.db.DailyPlanEntity
import dev.ikna.data.db.PlanDao
import dev.ikna.data.db.ReviewDao
import dev.ikna.domain.session.SessionBuilder
import dev.ikna.domain.session.classicOnly

internal const val DEFAULT_EXTRA_REVIEW_COUNT = 5

/** Appends voluntary reviews while the repository holds the plan write lock. */
internal class DailyPlanExtension(
    private val planDao: PlanDao,
    private val reviewDao: ReviewDao,
    private val ensureDailyPlanLocked: suspend (Long) -> DailyPlanEntity,
    private val activeHistoryCutoff: suspend () -> Long,
    private val dayKey: (Long) -> String,
    private val startOfDay: (Long) -> Long,
    private val suppressedNow: suspend () -> Set<String>,
    private val builder: () -> SessionBuilder
) {
    suspend fun add(count: Int, deckId: String?, now: Long): Int {
        val plan = ensureDailyPlanLocked(now)
        val extra = extraReviewCandidates(plan, count, deckId, now)
        if (extra.isEmpty()) return 0

        planDao.upsert(
            plan.copy(
                plannedIds = (plan.ids + extra.map { it.key }).joinToString(","),
                plannedTotal = plan.plannedTotal + extra.size,
                extraRequested = plan.extraRequested + extra.size
            )
        )
        return extra.size
    }

    /** Probe the same candidates the voluntary review action can actually add. */
    suspend fun available(deckId: String?, now: Long): Boolean {
        val plan = planDao.plan(dayKey(now))?.classicOnly() ?: return false
        return extraReviewCandidates(plan, count = DEFAULT_EXTRA_REVIEW_COUNT, deckId = deckId, now = now).isNotEmpty()
    }

    private suspend fun extraReviewCandidates(
        plan: DailyPlanEntity,
        count: Int,
        deckId: String?,
        now: Long
    ): List<CardEntity> {
        val cutoff = activeHistoryCutoff()
        val answered = reviewDao.answeredKeysSinceAfter(startOfDay(now), cutoff)
        val exclude = (plan.ids + answered).distinct()
        val hidden = suppressedNow()
        return builder().pickExtra(exclude, count, now, deckId, suppressedChunkIds = hidden)
            .filterNot { it.chunkId in hidden }
            .take(count)
    }
}
