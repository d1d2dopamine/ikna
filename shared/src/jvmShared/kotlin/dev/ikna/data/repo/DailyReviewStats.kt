package dev.ikna.data.repo

import dev.ikna.data.db.DailyStatEntity
import dev.ikna.data.db.ReviewEntity
import dev.ikna.data.db.StatsDao
import dev.ikna.domain.fsrs.Rating
import dev.ikna.domain.time.DayBoundary

/** Updates daily statistics in the caller's review transaction. */
internal class DailyReviewStats(
    private val statsDao: StatsDao,
    private val boundary: () -> DayBoundary,
    private val planCompleted: suspend (String, Int, Long) -> Boolean
) {
    suspend fun bumpDailyStat(now: Long, rating: Rating, durationMs: Long) {
        val day = boundary().key(now)
        val prev = statsDao.day(day) ?: DailyStatEntity(day, 0, 0, 0L, 1.0, false)
        val done = prev.reviewsDone + 1
        val correct = prev.correctCount + if (rating.value >= 3) 1 else 0
        statsDao.upsert(
            prev.copy(
                reviewsDone = done,
                correctCount = correct,
                activeMs = Math.addExact(prev.activeMs, durationMs),
                accuracy = correct.toDouble() / done,
                planCompleted = planCompleted(day, done, now)
            )
        )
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
}
