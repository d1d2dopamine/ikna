package dev.ikna.data.repo

import dev.ikna.data.db.CardDao
import dev.ikna.data.db.ChunkDao
import dev.ikna.data.db.PlanDao
import dev.ikna.data.db.ReviewDao
import dev.ikna.data.dev.DeveloperAccess
import dev.ikna.data.dev.DeveloperDeck
import dev.ikna.data.dev.DeveloperDiagnostics
import dev.ikna.domain.governor.GovernorConfig
import dev.ikna.domain.governor.RiarManage
import dev.ikna.domain.session.SessionBuilder
import dev.ikna.domain.session.classicOnly
import dev.ikna.domain.time.DayBoundary

/** Assembles a read-only developer snapshot while the repository holds its write lock. */
internal class DeveloperDiagnosticsReader(
    private val planDao: PlanDao,
    private val reviewDao: ReviewDao,
    private val cardDao: CardDao,
    private val chunkDao: ChunkDao,
    private val boundary: () -> DayBoundary,
    private val activeHistoryCutoff: suspend () -> Long,
    private val suppressedNow: suspend () -> Set<String>,
    private val builder: () -> SessionBuilder,
    private val previewTarget: suspend () -> Int,
    private val signalReader: GovernorSignalReader,
    private val baseConfig: GovernorConfig,
    private val dailyPlanGovernor: DailyPlanGovernor,
    private val developerAccess: suspend () -> DeveloperAccess?
) {
    suspend fun read(now: Long): DeveloperDiagnostics {
        val plan = planDao.plan(boundary().key(now))?.classicOnly()
        val cutoff = activeHistoryCutoff()
        val answered = reviewDao.answeredKeysSinceAfter(boundary().startOfDay(now), cutoff).toSet()
        val hidden = suppressedNow()
        val pending = builder().materialize(plan?.ids.orEmpty())
            .count { it.card.key !in answered && it.chunk.id !in hidden }
        val target = previewTarget()
        val signals = signalReader.collect(now, targetOverride = target, inPlanTransaction = false)
        val preview = RiarManage(baseConfig.copy(targetDailyReviews = target))
        val decision = dailyPlanGovernor.withNightRule(preview.decide(signals), now)
        return DeveloperDiagnostics(
            capturedAt = now, planReason = plan?.reason,
            governorReason = decision.reason.name + (decision.gate?.let { "/" + it.name } ?: ""),
            allowedNew = decision.allowedNew, capacity = decision.capacity,
            pending = pending, planSize = plan?.plannedTotal ?: 0,
            due = signals.dueToday, backlog = signals.backlog,
            reviewRows = reviewDao.totalAfter(cutoff), retiredCards = cardDao.retiredCount(),
            overrideEnabled = developerAccess()?.active == true,
            decks = chunkDao.packs().map { DeveloperDeck(it.id, it.title ?: it.id) }
        )
    }
}
