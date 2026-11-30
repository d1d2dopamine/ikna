package dev.ikna.data.repo

import dev.ikna.data.db.PlanDao
import dev.ikna.data.db.StatsDao
import dev.ikna.domain.governor.GovernorConfig
import dev.ikna.domain.governor.GovernorReason
import dev.ikna.domain.governor.RiarManage
import dev.ikna.domain.session.classicOnly
import dev.ikna.domain.time.DayBoundary

/** Advances the daily plan after an ordinary answer, within the caller's transaction. */
internal class DailyPlanProgression(
    private val planDao: PlanDao,
    private val statsDao: StatsDao,
    private val dailyReviewStats: DailyReviewStats,
    private val introductionService: ChunkIntroductionService,
    private val boundary: () -> DayBoundary,
    private val config: () -> GovernorConfig
) {
    /**
     * Opens one more new chunk once the day's obligation has been paid for.
     *
     * The governor rules once, before the day's first answer, and on a day
     * whose queue already fills the capacity it correctly rules that there is
     * no room -- and then the user answers everything, faster than predicted,
     * and the app has nothing unfamiliar left to show them. That is the exact
     * shape of the treadmill this app was written against: the reward for
     * finishing was that finishing changed nothing.
     *
     * So the budget is re-read as the session goes: every
     * [GovernorConfig.earnedNewPerReviews] reviews past the obligation open one
     * chunk, up to the day's hard ceiling. The price is what the chunk will
     * cost over the coming week, so nothing is borrowed from tomorrow, and the
     * ceiling is what keeps a good evening from emptying the deck.
     *
     * Gates are not overridden. If the morning's reason was a state of the user
     * rather than a shortage of room -- a pile, a quiet week, poor accuracy, a
     * return, an overheated day -- nothing is earned, however much work is
     * done. Counted as extra rather than as plan, so finishing the day still
     * means what it meant when the day started.
     */
    suspend fun earnNewIfDue(now: Long, progress: DailyReviewStats.AnswerProgress) {
        if (boundary().isNight(now, config().nightCutoffHour)) return

        val day = boundary().key(now)
        // Both steps share a writer transaction. Read again only if the
        // study day changed between them (for example after a time-zone change).
        val sameDay = progress.stats.day == day
        val plan = (if (sameDay) progress.plan else planDao.plan(day)?.classicOnly()) ?: return
        val reason = runCatching { GovernorReason.valueOf(plan.reason) }.getOrNull() ?: return
        if (reason !in EARNABLE_REASONS) return

        val stat = if (sameDay) progress.stats else statsDao.day(day) ?: return
        val obligation = (plan.plannedTotal - plan.extraRequested)
            .coerceAtLeast(config().dailyMinimumCards)
        // Only recalled ordinary answers (GOOD/EASY) earn extra new material;
        // repeated AGAIN lapses must never reward the learner with new cards.
        val beyond = dailyReviewStats.admissionCorrectReviewsDone(stat.correctCount, now) - obligation
        if (beyond <= 0) return

        val gov = RiarManage(config())
        val ceiling = gov.dailyNewCeiling(plan.capacity)
        val target = (plan.allowedNew + gov.earnedNew(beyond)).coerceAtMost(ceiling)
        if (stat.newIntroduced >= target) return

        val fresh = introductionService.introduce(1, now)
        if (fresh.isEmpty()) return
        introductionService.countIntroduced(now, fresh.size)
        planDao.upsert(
            plan.copy(
                plannedIds = (plan.ids + fresh.map { it.key }).joinToString(","),
                plannedTotal = plan.plannedTotal + fresh.size,
                extraRequested = plan.extraRequested + fresh.size
            )
        )
    }

    private companion object {
        /**
         * The mornings whose verdict was about room rather than about the user.
         * Only these can be reopened by work done later in the day.
         */
        private val EARNABLE_REASONS = setOf(
            GovernorReason.OK,
            GovernorReason.NO_HEADROOM,
            GovernorReason.FIRST_RUN
        )
    }
}
