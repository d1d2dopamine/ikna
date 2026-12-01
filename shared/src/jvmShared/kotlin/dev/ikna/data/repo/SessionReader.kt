package dev.ikna.data.repo

import dev.ikna.data.db.CardDao
import dev.ikna.data.db.ChunkDao
import dev.ikna.data.db.HistoryBoundaryEntity
import dev.ikna.data.db.PlanDao
import dev.ikna.data.db.ReviewDao
import dev.ikna.data.db.StatsDao
import dev.ikna.domain.governor.GovernorReason
import dev.ikna.domain.session.BrowsePolicy
import dev.ikna.domain.session.CommittedSessionSnapshot
import dev.ikna.domain.session.SessionBuilder
import dev.ikna.domain.session.SessionCard
import dev.ikna.domain.session.SessionObservation
import dev.ikna.domain.session.SessionPlan
import dev.ikna.domain.session.classicOnly
import dev.ikna.domain.time.DayBoundary

internal class SessionReader(
    private val planDao: PlanDao,
    private val reviewDao: ReviewDao,
    private val statsDao: StatsDao,
    private val cardDao: CardDao,
    private val chunkDao: ChunkDao,
    private val dailyReviewStats: DailyReviewStats,
    private val boundary: () -> DayBoundary,
    private val activeHistoryCutoff: suspend () -> Long,
    private val historyBoundary: suspend () -> HistoryBoundaryEntity?,
    private val configuredHistoryBoundary: () -> Long?,
    private val historyBoundaryToken: () -> String?,
    private val suppressedNow: suspend () -> Set<String>,
    private val builder: () -> SessionBuilder
) {
    /** Read one committed snapshot inside the caller's transaction. */
    suspend fun inspect(deckId: String?, now: Long): CommittedSessionSnapshot {
        val day = boundary().key(now)
        val start = boundary().startOfDay(now)
        val cutoff = activeHistoryCutoff()
        val stored = planDao.plan(day)
        val observation = SessionObservation(day, start, reviewDao.maxId(), reviewDao.rawCount(),
            stored, historyBoundary(), configuredHistoryBoundary(), historyBoundaryToken())
        val answered = reviewDao.answeredKeysSinceAfter(start, cutoff).toSet()
        val factual = statsDao.day(day)?.reviewsDone ?: 0
        val goal = dailyReviewStats.admissionReviewsDone(factual, now)
        val active = stored?.classicOnly()
        val required = active?.let { BrowsePolicy.requiredIds(it.ids, it.extraRequested) }
        val complete = required != null && BrowsePolicy.requiredComplete(required, answered)
        val plan = active?.let {
            val hidden = suppressedNow()
            val all = builder().materialize(it.ids).filterNot { card -> card.chunk.id in hidden }
            val scope = cardsInScope(all, deckId)
            val pending = scope.filterNot { card -> card.card.key in answered }
            val storedReason = runCatching { GovernorReason.valueOf(it.reason) }.getOrDefault(GovernorReason.OK)
            SessionPlan(cards = pending, plannedTotal = it.plannedTotal, answeredToday = factual,
                reason = if (pending.isEmpty() && untouchedIn(deckId) == 0) GovernorReason.PACK_EXHAUSTED else storedReason,
                nextDueAt = cardDao.nextDueAt(now), deckId = deckId,
                deckTitle = deckId?.let { id -> chunkDao.pack(id)?.title ?: id },
                sessionTotal = scope.size, sessionDone = scope.size - pending.size,
                goalAnswersToday = goal)
        }
        return CommittedSessionSnapshot(observation, plan, answered, complete, factual, goal)
    }

    suspend fun cardsInScope(cards: List<SessionCard>, deckId: String?): List<SessionCard> {
        if (deckId == null) return cards
        val chunkIds = cards.map { it.chunk.id }.distinct()
        val targets = when {
            chunkIds.isEmpty() -> return emptyList()
            chunkIds.size <= SESSION_MEMBERSHIP_QUERY_LIMIT ->
                chunkDao.matchingPackChunkIds(deckId, chunkIds).toHashSet()
            // Keep one SQLite snapshot for oversized plans and stay under the bind limit.
            else -> chunkDao.packChunks(deckId).mapTo(HashSet()) { it.chunkId }
        }
        return cards.filter { it.chunk.id in targets }
    }

    /**
     * Chunks never met, in one deck or across every active deck.
     *
     * Zero does not mean the deck is over for good — its cards keep coming back
     * for review — it means there is nothing left in it to meet for a first time.
     */
    suspend fun untouchedIn(deckId: String?): Int =
        if (deckId == null) chunkDao.untouchedCount() else chunkDao.untouchedCountFor(deckId)

    private companion object {
        const val SESSION_MEMBERSHIP_QUERY_LIMIT = 400
    }
}
