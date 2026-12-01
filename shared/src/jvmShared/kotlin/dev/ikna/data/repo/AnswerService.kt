package dev.ikna.data.repo

import dev.ikna.data.db.CardDao
import dev.ikna.data.db.ReviewDao
import dev.ikna.data.db.ReviewEntity
import dev.ikna.domain.fsrs.Rating
import dev.ikna.domain.fsrs.Scheduler
import dev.ikna.domain.grading.DERIVED_GRADING_VERSION
import dev.ikna.domain.grading.DerivedGrading
import dev.ikna.domain.grading.EASY_MIN_PRIOR_SUCCESSES
import dev.ikna.domain.grading.GRADING_WINDOW_SIZE
import dev.ikna.domain.grading.INPUT_KEYBOARD
import dev.ikna.domain.grading.INPUT_SWIPE
import dev.ikna.domain.grading.PEEK_REQUIRED
import dev.ikna.domain.grading.TimingSample
import dev.ikna.domain.grading.TimingWindow
import dev.ikna.domain.session.ReviewDuration
import dev.ikna.domain.session.ReviewSignals
import dev.ikna.domain.session.SessionCard

/** Records an answer and its derived writes inside the repository's transaction. */
internal class AnswerService(
    private val cardDao: CardDao,
    private val reviewDao: ReviewDao,
    private val components: ComponentRepository,
    private val scheduler: Scheduler,
    private val dailyReviewStats: DailyReviewStats,
    private val dailyPlanProgression: () -> DailyPlanProgression,
    private val derivedGradingEnabled: suspend () -> Boolean
) {
    suspend fun recordAnswer(
        sessionCard: SessionCard,
        rating: Rating,
        durationMs: Long,
        now: Long,
        signals: ReviewSignals,
        purpose: String? = null
    ): Long {
        // Normalize only newly recorded activity, independently of grading latency
        // and the event timestamp. Both ordinary and optional answers enter here.
        val recordedDurationMs = ReviewDuration.normalize(durationMs)
        // Read the row instead of trusting the copy the UI holds: a card that
        // was rated "again" earlier in the same session is shown again from an
        // in-memory copy, and that copy is stale.
        val before = cardDao.card(sessionCard.chunk.id, sessionCard.level.value) ?: sessionCard.card
        val length = sessionCard.prompt.codePointCount(0, sessionCard.prompt.length)
        // Pointer and keyboard reaction times have different motor overhead, so
        // each modality learns only from its own prior answers. A keyboard-only
        // learner therefore reaches warm-up without borrowing mouse behaviour.
        val gradingInput = signals.inputMethod
        val window = TimingWindow()
        if (gradingInput == INPUT_SWIPE || gradingInput == INPUT_KEYBOARD) {
            val timings = reviewDao.recentGradingTimingRows(gradingInput, PEEK_REQUIRED, GRADING_WINDOW_SIZE, now)
            // These checks used to run on the full rows after SQL applied LIMIT.
            for (row in timings.asReversed()) {
                if (row.undoOf != null || row.rating == 0) continue
                if (gradingInput == INPUT_SWIPE && row.swipeVelocityX?.isFinite() != true) continue
                window.add(TimingSample(row.latencyMs, row.level, row.presentationLength))
            }
        }
        val priorSuccesses = (before.reps - before.lapses).coerceAtLeast(0)
        val decision = DerivedGrading.decide(
            rating, signals, sessionCard.level.value, length, window,
            enabled = derivedGradingEnabled(),
            easyEligible = !before.isNew && priorSuccesses >= EASY_MIN_PRIOR_SUCCESSES
        )
        val version = if (decision.rating != rating) DERIVED_GRADING_VERSION else null
        val answerScheduler = scheduler.snapshot()
        val parameterSnapshot = dev.ikna.domain.fsrs.FsrsSnapshotCodec.encode(answerScheduler.currentParameters())
        val result = if (version != null) answerScheduler.applyDerivedV1(before, decision.rating, now)
        else answerScheduler.apply(before, rating, now)
        cardDao.upsert(result.card)

        val reviewId = reviewDao.insert(
            ReviewEntity(
                purpose = purpose,
                chunkId = sessionCard.chunk.id,
                level = sessionCard.level.value,
                ts = now,
                rating = decision.rating.value,
                inputRating = rating.value,
                gradingVersion = version,
                fsrsParameters = parameterSnapshot,
                gradingReason = decision.reason,
                presentationLength = length,
                inputMethod = signals.inputMethod,
                peekSemantics = signals.peekSemantics,
                elapsedDays = result.elapsedDays,
                stabilityBefore = result.before.stability,
                stabilityAfter = result.after.stability,
                difficultyBefore = result.before.difficulty,
                difficultyAfter = result.after.difficulty,
                durationMs = recordedDurationMs,
                wasAmnesty = sessionCard.fromAmnesty,
                latencyMs = signals.latencyMs,
                swipeVelocityX = signals.swipeVelocityX,
                peeked = signals.peeked,
                timingDiscardReason = decision.timingDiscardReason,
                // Snapshot for undo. Restoring a saved state is the only honest
                // way back: FSRS is not invertible.
                prevStability = before.stability,
                prevDifficulty = before.difficulty,
                prevDueAt = before.dueAt,
                prevLastReviewAt = before.lastReviewAt,
                prevReps = before.reps,
                prevLapses = before.lapses,
                prevIsNew = before.isNew,
                prevInAmnesty = before.inAmnesty
            )
        )

        components.recordAnswer(sessionCard.chunk.id, rating.value, now)

        val progress = dailyReviewStats.bumpDailyStat(now, rating, recordedDurationMs)

        // Work past the day's obligation buys new material now rather than
        // tomorrow. See [DailyPlanProgression.earnNewIfDue].
        if (purpose == null) dailyPlanProgression().earnNewIfDue(now, progress)
        return reviewId
    }
}
