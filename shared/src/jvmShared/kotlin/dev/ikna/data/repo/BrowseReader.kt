package dev.ikna.data.repo

import dev.ikna.data.db.BrowseDao
import dev.ikna.data.db.CardDao
import dev.ikna.data.db.CardEntity
import dev.ikna.data.db.ChunkDao
import dev.ikna.data.db.DailyPlanEntity
import dev.ikna.data.db.GovernorDao
import dev.ikna.data.db.ReviewDao
import dev.ikna.data.dev.DeveloperAccess
import dev.ikna.domain.fsrs.Scheduler
import dev.ikna.domain.governor.GovernorConfig
import dev.ikna.domain.governor.GovernorReason
import dev.ikna.domain.session.BrowseAvailability
import dev.ikna.domain.session.BrowsePlan
import dev.ikna.domain.session.BrowsePolicy
import dev.ikna.domain.session.BrowseUnavailableReason
import dev.ikna.domain.session.SessionBuilder
import dev.ikna.domain.session.SessionCard
import dev.ikna.domain.time.DayBoundary
import java.time.LocalDate
import kotlin.math.min

/** Checks Browse allowance and resolves candidates after the repository loads the study plan. */
internal class BrowseReader(
    private val chunkDao: ChunkDao,
    private val cardDao: CardDao,
    private val reviewDao: ReviewDao,
    private val governorDao: GovernorDao,
    private val browseDao: BrowseDao,
    private val scheduler: Scheduler,
    private val boundary: () -> DayBoundary,
    private val config: () -> GovernorConfig,
    private val activeHistoryCutoff: suspend () -> Long,
    private val suppressedNow: suspend () -> Set<String>,
    private val creditLoader: () -> (suspend (String, Int?, Int) -> Int)?,
    private val developerAccess: suspend () -> DeveloperAccess?,
    private val builder: () -> SessionBuilder
) {
    private data class BrowseGate(
        val room: Int,
        val blockers: List<BrowseUnavailableReason> = emptyList(),
        val forcedByDeveloper: Boolean = false
    )

    suspend fun availability(
        deckIds: List<String>, plan: DailyPlanEntity, now: Long
    ): Map<String, BrowseAvailability> {
        val gate = browseGate(plan, now)
        return deckIds.associateWith { deckId ->
            val blockers = gate.blockers.toMutableList()
            if (browseCandidates(deckId, limit = 1, now = now, force = gate.forcedByDeveloper).isEmpty()) {
                blockers += BrowseUnavailableReason.NO_CANDIDATES
            }
            val forced = gate.forcedByDeveloper && BrowsePolicy.developerOverrideAllowed(blockers)
            if ((blockers.isEmpty() || forced) && gate.room > 0) {
                BrowseAvailability(
                    remaining = gate.room,
                    reason = blockers.firstOrNull(),
                    additionalReasons = blockers.drop(1),
                    forcedByDeveloper = forced
                )
            } else {
                BrowseAvailability.blocked(blockers)
            }
        }
    }

    suspend fun open(plan: DailyPlanEntity, deckId: String, title: String, now: Long): BrowsePlan {
        val gate = browseGate(plan, now)
        if (gate.room <= 0) return BrowsePlan(emptyList(), deckId, title)

        val cards = browseCandidates(deckId, limit = gate.room, now = now, force = gate.forcedByDeveloper)
        return BrowsePlan(cards, deckId, title)
    }

    suspend fun room(plan: DailyPlanEntity, now: Long): Int = browseGate(plan, now).room

    private suspend fun browseGate(plan: DailyPlanEntity, now: Long): BrowseGate {
        val blockers = mutableListOf<BrowseUnavailableReason>()
        val required = BrowsePolicy.requiredIds(plan.ids, plan.extraRequested)
        val cutoff = activeHistoryCutoff()
        val answered = reviewDao.answeredKeysSinceAfter(boundary().startOfDay(now), cutoff).toSet()
        val missing = BrowsePolicy.remainingRequired(required, answered)
        val planComplete = missing == 0
        if (!planComplete) blockers += BrowseUnavailableReason.PLAN_NOT_COMPLETE

        if (boundary().isNight(now, config().nightCutoffHour)) {
            blockers += BrowseUnavailableReason.LATE_NIGHT
        } else {
            val log = governorDao.firstForDay(plan.day)
            val reason = runCatching { GovernorReason.valueOf(plan.reason) }.getOrNull()
            val rawGate = log?.gate
            val governorGate = rawGate?.let { value ->
                runCatching { GovernorReason.valueOf(value) }.getOrNull()
            }
            if (reason == null || (rawGate != null && governorGate == null)) {
                blockers += BrowseUnavailableReason.CHECK_FAILED
            } else {
                BrowsePolicy.safetyBlock(reason, governorGate)?.let { blockers += it }
            }
        }

        val totalExposures = browseDao.countAll()
        val creditLoader = creditLoader()
        val creditPoints = if (creditLoader == null) {
            blockers += BrowseUnavailableReason.CHECK_FAILED
            0
        } else {
            creditLoader(
                plan.day,
                required.size.takeIf { planComplete },
                totalExposures
            )
        }
        val usedToday = browseDao.countForDay(plan.day)
        val dailyRoom = (BrowsePolicy.MAX_CARDS_PER_DAY - usedToday).coerceAtLeast(0)
        val creditRoom = BrowsePolicy.cardsForCredits(creditPoints)

        if (planComplete) {
            if (dailyRoom == 0) blockers += BrowseUnavailableReason.LIMIT_REACHED
            else if (creditRoom == 0) blockers += BrowseUnavailableReason.NO_CREDITS
        }

        val productionRoom = min(dailyRoom, creditRoom)
        val unique = blockers.distinct()
        val access = developerAccess() ?: DeveloperAccess.NONE
        val forced = access.active && unique.isNotEmpty() &&
            BrowsePolicy.developerOverrideAllowed(unique)
        return BrowseGate(
            room = when {
                forced -> BrowsePolicy.CANDIDATE_SCAN_LIMIT
                unique.isEmpty() -> productionRoom
                else -> 0
            },
            blockers = unique,
            forcedByDeveloper = forced
        )
    }

    private suspend fun browseCandidates(
        deckId: String,
        limit: Int,
        now: Long,
        force: Boolean = false
    ): List<SessionCard> {
        if (limit <= 0) return emptyList()

        val hidden = suppressedNow()
        if (force) {
            // Each hidden target can remove at most one membership in this deck.
            val scanLimit = BrowsePolicy.CANDIDATE_SCAN_LIMIT.toLong() + hidden.size
            val chunkIds = chunkDao.firstPackChunkIds(deckId, scanLimit)
                .asSequence()
                .filterNot { it in hidden }
                .take(BrowsePolicy.CANDIDATE_SCAN_LIMIT)
                .toList()
            if (chunkIds.isEmpty()) return emptyList()
            val cards = cardDao.classicCardsForChunks(chunkIds).associateBy { it.chunkId }
            val ordered = chunkIds.mapNotNull(cards::get).take(limit)
            return builder().materialize(ordered.map { it.key })
        }
        val candidates = cardDao.browseCandidatesForPack(
            packId = deckId,
            after = now,
            limit = BrowsePolicy.CANDIDATE_SCAN_LIMIT
        ).filterNot { it.chunkId in hidden }
        if (candidates.isEmpty()) return emptyList()

        val day = dayKey(now)
        val cooldownStart = LocalDate.parse(day)
            .minusDays(BrowsePolicy.COOLDOWN_DAYS - 1)
            .toString()
        val viewed = browseDao.chunkIdsSince(cooldownStart).toSet()
        val daysByChunk = reviewDao.successfulReviewTimesForChunks(candidates.map { it.chunkId })
            .groupBy { it.chunkId }
            .mapValues { (_, rows) -> rows.map { dayKey(it.ts) }.toSet() }

        val eligible = candidates.filter { card ->
            val reviewDays = daysByChunk[card.chunkId].orEmpty()
            BrowsePolicy.eligible(
                successfulReviewDays = reviewDays.size,
                isNew = card.isNew,
                inAmnesty = card.inAmnesty,
                dueAt = card.dueAt,
                now = now,
                reviewedToday = day in reviewDays,
                viewedRecently = card.chunkId in viewed
            )
        }.sortedWith(
            compareBy<CardEntity> { scheduler.predictRecall(it, now) }
                .thenBy { it.dueAt }
                .thenBy { it.chunkId }
        ).take(limit)

        return builder().materialize(eligible.map { it.key })
    }

    private fun dayKey(ts: Long): String = boundary().key(ts)
}
