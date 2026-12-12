package dev.ikna.data.repo

import dev.ikna.data.db.CardDao
import dev.ikna.data.db.CardEntity
import dev.ikna.data.db.ChunkDao
import dev.ikna.data.db.DailyStatEntity
import dev.ikna.data.db.StatsDao
import dev.ikna.domain.fsrs.ComponentPrior
import dev.ikna.domain.fsrs.Scheduler
import dev.ikna.domain.governor.ChunkSelector
import dev.ikna.domain.governor.GovernorConfig
import dev.ikna.domain.governor.GovernorDecision
import dev.ikna.domain.session.SessionBuilder
import dev.ikna.domain.time.DayBoundary

/** Introduces new chunks and records the introductions kept in the plan. */
internal class ChunkIntroductionService(
    private val cardDao: CardDao,
    private val chunkDao: ChunkDao,
    private val statsDao: StatsDao,
    private val components: ComponentRepository,
    private val scheduler: Scheduler,
    private val selector: ChunkSelector,
    private val boundary: DayBoundary,
    private val configProvider: () -> GovernorConfig,
    private val suppressedNow: suspend () -> Set<String>
) {
    private val config: GovernorConfig get() = configProvider()

    suspend fun pickForDailyPlan(
        decision: GovernorDecision,
        roomNew: Int,
        now: Long,
        hidden: Set<String>,
        startSeed: Long?
    ): List<CardEntity> {
        // New chunks are introduced at most up to today's remaining budget.
        val introduced = if (roomNew > 0) {
            introduce(roomNew, now, hidden = hidden, startSeed = startSeed)
        } else emptyList()

        val picked = SessionBuilder(cardDao, chunkDao, config).pickForDay(decision, now, introduced, suppressedChunkIds = hidden)
            .filterNot { it.chunkId in hidden }
        val plannedKeys = picked.map { it.key }.toSet()

        // Whatever still did not fit is deleted rather than left behind as a
        // card nobody has ever seen, and only what reached the plan is counted.
        val placed = introduced.count { it.key in plannedKeys }
        for (card in introduced) {
            if (card.key !in plannedKeys) cardDao.delete(card.chunkId, card.level)
        }
        countIntroduced(now, placed)
        return picked
    }

    suspend fun introduce(
        count: Int,
        now: Long,
        packId: String? = null,
        hidden: Set<String>? = null,
        startSeed: Long? = null
    ): List<CardEntity> {
        val suppressed = hidden ?: suppressedNow()
        val candidates = (
            if (packId == null) chunkDao.unintroducedByFrequency(count * 12)
            else chunkDao.unintroducedByFrequencyFor(packId, count * 12)
            ).filterNot { it.id in suppressed }
        if (candidates.isEmpty()) return emptyList()

        val tokens = chunkDao.tokensFor(candidates.map { it.id }).groupBy { it.chunkId }
        val comps = components.componentsForChunks(candidates, tokens)

        val subject = candidates.filter { it.lang == NO_LANG }.sortedBy { it.freqRank }
        val language = candidates.filterNot { it.lang == NO_LANG }
        val share = if (subject.isEmpty() || language.isEmpty()) count else (count + 1) / 2
        val fromSubject = subject.take(share.coerceAtMost(count))

        val subjectPrior = ComponentPrior(
            knownRatio = 0.0,
            unknownContentTokens = 1,
            weakLemmas = emptyList()
        )
        val slots = count - fromSubject.size
        val chosen = if (startSeed != null && slots > 0 && language.any { it.isCatalogueV2Target() }) {
            // Rank the same eligible pool before truncation, so the first six
            // can differ in membership, not merely in display order.
            val ranked = selector.select(language, tokens, comps, now, language.size)
            chunkDao.catalogueStart(ranked, slots, startSeed)
        } else selector.select(language, tokens, comps, now, slots)
        val cards = fromSubject.map { chunk ->
            scheduler.introduce(chunk.id, level = 0, componentPrior = subjectPrior, now = now)
        } + chosen.map { sc ->
            scheduler.introduce(sc.chunk.id, level = 0, componentPrior = sc.prior, now = now)
        }
        cardDao.upsertAll(cards)
        return cards
    }

    suspend fun uncountIntroduced(ts: Long) {
        val day = boundary.key(ts)
        val stat = statsDao.day(day) ?: return
        statsDao.upsert(stat.copy(newIntroduced = (stat.newIntroduced - 1).coerceAtLeast(0)))
    }

    suspend fun countIntroduced(now: Long, added: Int) {
        if (added <= 0) return
        val day = boundary.key(now)
        val stat = statsDao.day(day)
        statsDao.upsert(
            (stat ?: DailyStatEntity(day, 0, 0, 0L, 1.0, false))
                .copy(newIntroduced = (stat?.newIntroduced ?: 0) + added)
        )
    }
}
