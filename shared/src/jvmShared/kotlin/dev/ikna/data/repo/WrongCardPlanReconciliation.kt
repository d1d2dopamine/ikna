package dev.ikna.data.repo

import dev.ikna.data.db.CardDao
import dev.ikna.data.db.PlanDao
import dev.ikna.data.db.StatsDao
import dev.ikna.domain.session.SessionCard
import dev.ikna.domain.session.classicOnly

/** Updates the daily plan within the repository's transaction after a card is hidden. */
internal class WrongCardPlanReconciliation(
    private val planDao: PlanDao,
    private val cardDao: CardDao,
    private val statsDao: StatsDao,
    private val dailyReviewStats: DailyReviewStats,
    private val dayKey: (Long) -> String,
    private val uncountIntroduced: suspend (Long) -> Unit
) {
    suspend fun removeFromPlan(sessionCard: SessionCard, now: Long) {
        val chunkId = sessionCard.chunk.id
        val plan = planDao.plan(dayKey(now))?.classicOnly() ?: return
        // Every level of the chunk leaves the plan, not just the one on screen.
        val requiredCount = (plan.ids.size - plan.extraRequested).coerceAtLeast(0)
        val required = plan.ids.take(requiredCount)
        val extras = plan.ids.drop(requiredCount)
        val keptRequired = required.filterNot { it.substringBeforeLast(':') == chunkId }
        val keptExtras = extras.filterNot { it.substringBeforeLast(':') == chunkId }
        val kept = keptRequired + keptExtras
        val removed = plan.ids.size - kept.size
        if (removed > 0) {
            planDao.upsert(
                plan.copy(
                    plannedIds = kept.joinToString(","),
                    plannedTotal = kept.size,
                    extraRequested = keptExtras.size
                )
            )
            statsDao.day(plan.day)?.let { stat ->
                statsDao.upsert(
                    stat.copy(
                        planCompleted = dailyReviewStats.planCompleted(plan.day, stat.reviewsDone, now)
                    )
                )
            }
        }

        // A chunk met for the first time today and thrown away was never learned,
        // so the day's new-material budget is handed back and a real card can take
        // its place. A chunk from an earlier day keeps its history: those answers
        // happened, whatever the card turned out to be.
        val card = cardDao.card(chunkId, sessionCard.level.value)
        if (card != null && card.isNew && dayKey(card.introducedAt) == dayKey(now)) {
            uncountIntroduced(now)
        }
    }
}
