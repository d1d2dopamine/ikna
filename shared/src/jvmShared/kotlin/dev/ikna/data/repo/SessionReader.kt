package dev.ikna.data.repo

import dev.ikna.data.db.CardDao
import dev.ikna.data.db.ChunkDao
import dev.ikna.data.db.ClassicQueueCard
import dev.ikna.data.db.DailyPlanEntity
import dev.ikna.data.db.HistoryBoundaryEntity
import dev.ikna.data.db.PlanDao
import dev.ikna.data.db.ReviewDao
import dev.ikna.data.db.StatsDao
import dev.ikna.data.dev.DeveloperAccess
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
    private val builder: () -> SessionBuilder,
    private val developerAccess: suspend () -> DeveloperAccess?,
    private val dailyMinimum: () -> Int,
    private val goalAnswersToday: suspend (Long) -> Int
) {
    /** Lightweight position probe (no card/chunk materialization) for own-action verification. */
    suspend fun observePosition(now: Long): SessionObservation {
        val day = boundary().key(now)
        val start = boundary().startOfDay(now)
        val stored = planDao.plan(day)
        val journal = reviewDao.journalPosition()
        return SessionObservation(
            day, start, journal.highWater, journal.rowCount,
            stored, historyBoundary(), configuredHistoryBoundary(), historyBoundaryToken()
        )
    }

    /** Read one committed snapshot inside the caller's transaction. */
    suspend fun inspect(deckId: String?, now: Long): CommittedSessionSnapshot {
        val day = boundary().key(now)
        val start = boundary().startOfDay(now)
        val cutoff = activeHistoryCutoff()
        val stored = planDao.plan(day)
        val journal = reviewDao.journalPosition()
        val observation = SessionObservation(day, start, journal.highWater, journal.rowCount,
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

    /** Assemble a regular queue after the repository has ensured the daily plan. */
    suspend fun build(plan: DailyPlanEntity, deckId: String?, now: Long): SessionPlan {
        val cutoff = activeHistoryCutoff()
        val answered = reviewDao.answeredKeysSinceAfter(boundary().startOfDay(now), cutoff).toSet()

        // The whole plan is materialised here, not just its pending part, because
        // a deck session counts its answered cards too. Membership in the
        // selected deck is checked by chunk ID.
        // Suppression is checked again after loading the stored plan.
        val hiddenNow = suppressedNow()
        val all = builder().materialize(plan.ids)
            .filterNot { it.chunk.id in hiddenNow }
        val scope = cardsInScope(all, deckId)
        val pending = scope.filterNot { it.card.key in answered }

        val storedReason = runCatching { GovernorReason.valueOf(plan.reason) }
            .getOrDefault(GovernorReason.OK)

        // A finished deck and a quiet day produce exactly the same empty plan,
        // and the governor cannot tell them apart: it rules on how much new
        // material is allowed, never on how much exists. So the one layer that
        // can count does it here. Without this the end of a deck was reported as
        // "everything is repeated, the next ones are not due yet" — a promise of
        // cards that are never coming.
        val reason = if (pending.isEmpty() && untouchedIn(deckId) == 0) {
            GovernorReason.PACK_EXHAUSTED
        } else {
            storedReason
        }

        val access = developerAccess() ?: DeveloperAccess.NONE
        val forcedCards = if (pending.isEmpty() && access.active) {
            val extras = builder().pickExtra(
                emptyList(),
                dailyMinimum().coerceAtLeast(20),
                now,
                deckId,
                suppressedChunkIds = hiddenNow
            ).filterNot { it.chunkId in hiddenNow }
            builder().materialize(extras.map { it.key })
        } else emptyList()
        val forced = forcedCards.isNotEmpty()
        return SessionPlan(
            cards = if (forced) forcedCards else pending,
            plannedTotal = plan.plannedTotal,
            answeredToday = statsDao.day(plan.day)?.reviewsDone ?: 0,
            reason = reason,
            nextDueAt = cardDao.nextDueAt(now),
            deckId = deckId,
            deckTitle = deckId?.let { id -> chunkDao.pack(id)?.title ?: id },
            sessionTotal = if (forced) forcedCards.size else scope.size,
            sessionDone = if (forced) 0 else scope.size - pending.size,
            forcedByDeveloper = forced,
            goalAnswersToday = goalAnswersToday(now)
        )
    }

    /** Compute both per-deck remaining counts and global summary in a single SQLite pass. */
    suspend fun todayOverview(plan: DailyPlanEntity, now: Long): Pair<Map<String, Int>, TodayStudySummary> {
        val cutoff = activeHistoryCutoff()
        val answered = reviewDao.answeredKeysSinceAfter(boundary().startOfDay(now), cutoff).toSet()
        val hidden = suppressedNow()
        val materialized = readQueueCards(plan.ids)
        val pending = materialized.filterNot { it.chunkId in hidden || it.key in answered }
        val summary = TodayStudySummary(
            remaining = pending.map { it.key }.distinct().size,
            started = materialized.any { it.key in answered },
            returning = plan.reason == GovernorReason.RETURN_MODE.name,
            reviewOnly = pending.isNotEmpty() && pending.none { it.isNew && it.reps == 0 },
            reviewOnlyReason = if (plan.allowedNew == 0) {
                runCatching { GovernorReason.valueOf(plan.reason) }.getOrNull()
            } else null
        )
        if (pending.isEmpty()) return emptyMap<String, Int>() to summary
        val memberships = readMemberships(pending.map { it.chunkId }.distinct())
            .groupBy { it.chunkId }
        val counts = linkedMapOf<String, Int>()
        for (card in pending) {
            for (membership in memberships[card.chunkId].orEmpty()) {
                counts[membership.packId] = (counts[membership.packId] ?: 0) + 1
            }
        }
        return counts to summary
    }

    /** Home and the widget share the same unique global queue. */
    suspend fun todayStudySummary(plan: DailyPlanEntity, now: Long): TodayStudySummary {
        val cutoff = activeHistoryCutoff()
        val answered = reviewDao.answeredKeysSinceAfter(boundary().startOfDay(now), cutoff).toSet()
        val hidden = suppressedNow()
        val materialized = readQueueCards(plan.ids)
        val pending = materialized.filterNot { it.chunkId in hidden || it.key in answered }
        return TodayStudySummary(
            remaining = pending.map { it.key }.distinct().size,
            started = materialized.any { it.key in answered },
            returning = plan.reason == GovernorReason.RETURN_MODE.name,
            reviewOnly = pending.isNotEmpty() && pending.none { it.isNew && it.reps == 0 },
            reviewOnlyReason = if (plan.allowedNew == 0) {
                runCatching { GovernorReason.valueOf(plan.reason) }.getOrNull()
            } else null
        )
    }

    /**
     * What each deck still owes today.
     *
     * Read by the deck list, which is the first screen. A deck showing zero is
     * not a deck that failed — the day's capacity is one number for the whole
     * app and the plan spends it where the schedule points, so a quiet deck today
     * is simply a deck whose cards are not due today.
     */
    suspend fun remainingByDeck(plan: DailyPlanEntity, now: Long): Map<String, Int> {
        val cutoff = activeHistoryCutoff()
        val answered = reviewDao.answeredKeysSinceAfter(boundary().startOfDay(now), cutoff).toSet()
        val hidden = suppressedNow()
        val pending = readQueueCards(plan.ids)
            .filterNot { it.chunkId in hidden || it.key in answered }
        if (pending.isEmpty()) return emptyMap()
        val memberships = readMemberships(pending.map { it.chunkId }.distinct())
            .groupBy { it.chunkId }
        val counts = linkedMapOf<String, Int>()
        for (card in pending) {
            for (membership in memberships[card.chunkId].orEmpty()) {
                counts[membership.packId] = (counts[membership.packId] ?: 0) + 1
            }
        }
        return counts
    }

    /** The counters need a classic schedule and an existing target, in stored plan order. */
    private suspend fun readQueueCards(keys: List<String>): List<ClassicQueueCard> {
        val chunkIds = keys.asSequence().filter { it.endsWith(":0") }
            .map { it.removeSuffix(":0") }.distinct().toList()
        if (chunkIds.isEmpty()) return emptyList()
        val cards = LinkedHashMap<String, ClassicQueueCard>(chunkIds.size)
        for (batch in chunkIds.chunked(SESSION_MEMBERSHIP_QUERY_LIMIT)) {
            for (card in cardDao.classicQueueCardsForChunks(batch)) {
                cards[card.key] = card
            }
        }
        if (cards.isEmpty()) return emptyList()

        val existing = HashSet<String>(cards.size)
        for (batch in cards.values.map { it.chunkId }.distinct().chunked(SESSION_MEMBERSHIP_QUERY_LIMIT)) {
            existing.addAll(chunkDao.existingChunkIds(batch))
        }
        return keys.mapNotNull { key -> cards[key]?.takeIf { it.chunkId in existing } }
    }

    private suspend fun readMemberships(chunkIds: List<String>): List<dev.ikna.data.db.PackChunkEntity> {
        if (chunkIds.size <= SESSION_MEMBERSHIP_QUERY_LIMIT) return chunkDao.membershipsFor(chunkIds)
        val out = ArrayList<dev.ikna.data.db.PackChunkEntity>(chunkIds.size)
        for (batch in chunkIds.chunked(SESSION_MEMBERSHIP_QUERY_LIMIT)) {
            out.addAll(chunkDao.membershipsFor(batch))
        }
        return out
    }

    private suspend fun cardsInScope(cards: List<SessionCard>, deckId: String?): List<SessionCard> {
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
    private suspend fun untouchedIn(deckId: String?): Int =
        if (deckId == null) chunkDao.untouchedCount() else chunkDao.untouchedCountFor(deckId)

    private companion object {
        const val SESSION_MEMBERSHIP_QUERY_LIMIT = 400
    }
}
