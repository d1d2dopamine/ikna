package dev.ikna.data.repo

import dev.ikna.data.db.DailyPlanEntity
import dev.ikna.data.db.DailyStatEntity
import dev.ikna.data.db.PlanDao
import dev.ikna.data.db.ReviewDao
import dev.ikna.data.db.ReviewEntity
import dev.ikna.data.db.StatsDao
import dev.ikna.domain.fsrs.Rating
import dev.ikna.domain.session.BrowsePolicy
import dev.ikna.domain.session.classicOnly
import dev.ikna.domain.time.DayBoundary

/** Tracks daily review totals and plan completion within the caller's transaction. */
internal class DailyReviewStats(
    private val statsDao: StatsDao,
    private val planDao: PlanDao,
    private val reviewDao: ReviewDao,
    private val boundary: () -> DayBoundary,
    private val activeHistoryCutoff: suspend () -> Long,
    private val dailyMinimum: () -> Int
) {
    data class AnswerProgress(val stats: DailyStatEntity, val plan: DailyPlanEntity?)

    suspend fun bumpDailyStat(now: Long, rating: Rating, durationMs: Long): AnswerProgress {
        val day = boundary().key(now)
        val prev = statsDao.day(day) ?: DailyStatEntity(day, 0, 0, 0L, 1.0, false)
        val done = prev.reviewsDone + 1
        val correct = prev.correctCount + if (rating.value >= 3) 1 else 0
        val activeMs = Math.addExact(prev.activeMs, durationMs)
        val plan = planDao.plan(day)?.classicOnly()
        val updated = prev.copy(
            reviewsDone = done,
            correctCount = correct,
            activeMs = activeMs,
            accuracy = correct.toDouble() / done,
            planCompleted = planCompleted(plan, done, now)
        )
        statsDao.upsert(updated)
        return AnswerProgress(updated, plan)
    }

    suspend fun unbumpDailyStat(review: ReviewEntity) {
        val day = boundary().key(review.ts)
        val prev = statsDao.day(day) ?: return
        val done = (prev.reviewsDone - 1).coerceAtLeast(0)
        val correct = (prev.correctCount - if (review.outcomeRating >= 3) 1 else 0).coerceAtLeast(0)
        statsDao.upsert(
            prev.copy(
                reviewsDone = done,
                correctCount = correct,
                activeMs = (prev.activeMs - review.durationMs).coerceAtLeast(0L),
                accuracy = if (done == 0) 1.0 else (correct.toDouble() / done).coerceIn(0.0, 1.0),
                planCompleted = planCompleted(day, done, review.ts)
            )
        )
    }

    /**
     * Did this day's plan actually get finished?
     *
     * The governor counts consecutive days with this flag and raises the daily
     * target after five of them. It
     * used to be set by `done >= dailyMinimumCards`, and dailyMinimumCards is 1
     * — so answering a single card, on a day the governor had planned forty,
     * counted as a clean day, and a week of one card an evening was rewarded
     * with a larger target. The plan the governor built is the obligation.
     *
     * Extras are subtracted out: "ещё немного" is voluntary, and pressing it
     * must not move the finish line further away. Repeated AGAIN answers count
     * in reviewsDone but do not complete another required question, so the
     * unique keys in the immutable required prefix are checked directly.
     * If there is no plan row for the day (an old day whose row has been cleaned
     * up, or a replay from the log) the old minimum is the fallback.
     */
    suspend fun planCompleted(day: String, done: Int, ts: Long): Boolean =
        planCompleted(planDao.plan(day)?.classicOnly(), done, ts)

    private suspend fun planCompleted(plan: DailyPlanEntity?, done: Int, ts: Long): Boolean {
        if (plan == null) return admissionReviewsDone(done, ts) >= dailyMinimum()
        val required = BrowsePolicy.requiredIds(plan.ids, plan.extraRequested)
        val cutoff = activeHistoryCutoff()
        val answered = reviewDao.answeredKeysSinceAfter(boundary().startOfDay(ts), cutoff).toSet()
        return BrowsePolicy.requiredComplete(required, answered)
    }

    /** Reads progress toward the minimum inside the caller's transaction. */
    suspend fun goalAnswersToday(now: Long): Int {
        val factualDone = statsDao.day(boundary().key(now))?.reviewsDone ?: 0
        return admissionReviewsDone(factualDone, now)
    }

    /** Keep historical/cached normal totals unchanged; optional credit is derived from the journal. */
    suspend fun admissionReviewsDone(factualDone: Int, ts: Long): Int {
        val until = boundary().nextDayStart(ts)
        val cutoff = activeHistoryCutoff()
        return (factualDone - reviewDao.optionalHardCountBetween(boundary().startOfDay(ts), until, cutoff)).coerceAtLeast(0)
    }

    /** Recalled ordinary answers (GOOD+), excluding optional hard sessions. */
    suspend fun admissionCorrectReviewsDone(factualCorrect: Int, ts: Long): Int {
        val until = boundary().nextDayStart(ts)
        val cutoff = activeHistoryCutoff()
        return (factualCorrect - reviewDao.optionalHardCorrectCountBetween(boundary().startOfDay(ts), until, cutoff)).coerceAtLeast(0)
    }
}
