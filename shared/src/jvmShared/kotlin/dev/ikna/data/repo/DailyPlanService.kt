package dev.ikna.data.repo

import dev.ikna.data.db.CardDao
import dev.ikna.data.db.DailyPlanEntity
import dev.ikna.data.db.ReviewDao
import dev.ikna.domain.fsrs.DAY_MS
import dev.ikna.domain.governor.GovernorConfig
import dev.ikna.domain.governor.GovernorSignals
import dev.ikna.domain.governor.RiarManage

/** Assembles a new daily plan within the repository's existing write transaction. */
internal class DailyPlanService(
    private val cardDao: CardDao,
    private val reviewDao: ReviewDao,
    private val store: DailyPlanStore,
    private val governor: DailyPlanGovernor,
    private val introductionService: () -> ChunkIntroductionService,
    private val config: () -> GovernorConfig,
    private val collectSignals: suspend (Long) -> GovernorSignals,
    private val activeHistoryCutoff: suspend () -> Long,
    private val startOfDay: (Long) -> Long
) {
    suspend fun loadAndNormalize(day: String): DailyPlanEntity? = store.loadAndNormalize(day)

    suspend fun assemble(day: String, now: Long, hidden: Set<String>, startSeed: Long?): DailyPlanEntity {
        // Overdue cards leave the visible queue. They are not forgiven, only
        // hidden: FSRS still recomputes their stability from real elapsed time.
        cardDao.moveOverdueToAmnesty(now - config().amnestyAfterDays * DAY_MS)

        val signals = collectSignals(now)
        val rawDecision = RiarManage(config()).decide(signals)
        val introduction = introductionService()
        val decision = governor.withNightRule(rawDecision, now)

        val (authorised, roomNew) = governor.authoriseAndRecord(day, now, signals, decision)

        val picked = introduction.pickForDailyPlan(authorised, roomNew, now, hidden, startSeed)

        val cutoff = activeHistoryCutoff()
        val alreadyAnswered = reviewDao.answeredKeysSinceAfter(startOfDay(now), cutoff).toSet()
        val ids = picked.map { it.key }.filterNot { it in alreadyAnswered }

        return store.storePlan(
            day = day,
            ids = ids,
            capacity = authorised.capacity,
            // Retain today's authorisation across plan invalidation/rebuild.
            allowedNew = authorised.allowedNew,
            amnestyQuota = decision.amnestyQuota,
            reason = decision.reason,
            now = now
        )
    }
}
