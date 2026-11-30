package dev.ikna.data.repo

import dev.ikna.data.db.CardDao
import dev.ikna.data.db.ReviewDao
import dev.ikna.data.db.ReviewEntity
import dev.ikna.data.export.JournalIdentity
import dev.ikna.data.export.ReviewRecord
import kotlin.math.abs

/** Retracts the most recent answer within the repository's write transaction. */
internal class UndoService(
    private val cardDao: CardDao,
    private val reviewDao: ReviewDao,
    private val dailyReviewStats: DailyReviewStats,
    private val historyBoundary: suspend () -> Long?,
    private val replayHistory: suspend (Long) -> Unit,
    private val uncountIntroduced: suspend (Long) -> Unit
) {
    suspend fun undoLast(now: Long, expectedId: Long? = null): String? {
        historyBoundary()?.let { cutoff ->
            val rows = reviewDao.afterId(cutoff)
            val stable = JournalIdentity.normalize(rows.map { ReviewRecord.of(it) })
            val byId = rows.zip(stable).associate { it.first.id to it.second.eventId!! }
            val last = reviewDao.answersAfterId(cutoff)
                .maxWithOrNull(compareBy<ReviewEntity> { it.ts }.thenBy { byId[it.id] }) ?: return null
            if (expectedId != null && last.id != expectedId) return null
            reviewDao.insert(ReviewEntity(purpose = last.purpose, chunkId = last.chunkId, level = last.level, ts = now,
                rating = 0, elapsedDays = 0.0, stabilityBefore = last.stabilityAfter,
                stabilityAfter = last.stabilityBefore, difficultyBefore = last.difficultyAfter,
                difficultyAfter = last.difficultyBefore, durationMs = 0, wasAmnesty = last.wasAmnesty,
                undoOf = last.id, undoEventId = byId.getValue(last.id)))
            replayHistory(cutoff)
            return last.chunkId + ":" + last.level
        }
        val last = reviewDao.lastAnswer() ?: return null
        if (expectedId != null && last.id != expectedId) return null
        val stability = last.prevStability ?: return null
        val difficulty = last.prevDifficulty ?: return null
        val dueAt = last.prevDueAt ?: return null
        val reps = last.prevReps ?: return null
        val lapses = last.prevLapses ?: return null
        val wasNew = last.prevIsNew ?: return null

        val card = cardDao.card(last.chunkId, last.level) ?: return null

        // A snapshot written before a scheduler migration describes the old
        // algorithm's state. The immutable review row is still true history,
        // but restoring that snapshot would put one card back on FSRS-4.5.
        // A current state that does not equal the row's recorded after-state is
        // therefore an undo boundary. After one new FSRS-6 answer the values
        // match again, and ordinary multi-step undo continues to work.
        if (abs(card.stability - last.stabilityAfter) > STATE_EPSILON ||
            abs(card.difficulty - last.difficultyAfter) > STATE_EPSILON
        ) return null

        cardDao.upsert(
            card.copy(
                stability = stability,
                difficulty = difficulty,
                dueAt = dueAt,
                lastReviewAt = last.prevLastReviewAt,
                reps = reps,
                lapses = lapses,
                isNew = wasNew,
                inAmnesty = last.prevInAmnesty ?: card.inAmnesty
            )
        )

        // If that answer promoted the chunk to a new level, take the promotion
        // back too, but only while the new level is still untouched.
        val promotedLevel = last.level + 1
        cardDao.card(last.chunkId, promotedLevel)?.let { promoted ->
            if (promoted.isNew && promoted.reps == 0 && promoted.introducedAt == last.ts) {
                cardDao.delete(last.chunkId, promotedLevel)
                // Give the budget back with it, or a session of undone answers
                // would spend the day's new material without introducing any.
                uncountIntroduced(last.ts)
            }
        }

        reviewDao.insert(
            ReviewEntity(
                purpose = last.purpose,
                chunkId = last.chunkId,
                level = last.level,
                ts = now,
                rating = 0,
                elapsedDays = 0.0,
                stabilityBefore = last.stabilityAfter,
                stabilityAfter = last.stabilityBefore,
                difficultyBefore = last.difficultyAfter,
                difficultyAfter = last.difficultyBefore,
                durationMs = 0L,
                wasAmnesty = last.wasAmnesty,
                undoOf = last.id,
                undoEventId = last.eventId
            )
        )

        dailyReviewStats.unbumpDailyStat(last)
        return last.chunkId + ":" + last.level
    }

    private companion object {
        const val STATE_EPSILON = 1e-9
    }
}
