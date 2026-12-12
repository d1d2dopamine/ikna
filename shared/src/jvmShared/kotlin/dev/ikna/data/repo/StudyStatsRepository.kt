package dev.ikna.data.repo

import androidx.room.deferredTransaction
import androidx.room.useReaderConnection
import dev.ikna.data.db.IknaDatabase
import dev.ikna.data.db.ProfileCardRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

private const val RECENT_LEARNED_LIMIT = 4
private val recentLearnedOrder = compareByDescending<ProfileCardRow> { it.stability >= 21.0 }
    .thenByDescending { it.stability >= 3.0 }
    .thenByDescending { it.lastReviewAt ?: 0L }
    .thenByDescending { it.stability }

/** A single read-only snapshot; no tracking, settings, schedule or history writes. */
class StudyStatsRepository(private val db: IknaDatabase, private val dayStartHour: Int = 4) {
    /** Emits whenever reviews or card states change so Profile/Analytics stay live without polling. */
    fun observeChanges(): Flow<Long> = combine(
        db.reviewDao().observeOptimizerChanges(),
        db.cardDao().cardCountFlow()
    ) { reviews, cards -> (reviews shl 20) xor cards.toLong() }
    suspend fun export(days: Int?, format: StatsExportFormat, now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()): String = withContext(Dispatchers.IO) {
        require(days == null || days == 7 || days == 30)
        val from = days?.let { studyWindowStart(now, it, zone, dayStartHour) } ?: 0L
        val report = db.useReaderConnection { connection ->
            connection.deferredTransaction {
                val rows = db.reviewDao().studyAnswerRowsBetween(from, now)
                val evidence = studyEvidence(rows, from, now)
                StatsExportReport(
                    days?.let { exportTime(from) }, exportTime(now), zone.id, dayStartHour,
                    evidence.targets, db.reviewDao().firstRecordedTargetCount(from, now),
                    evidence.answers, evidence.repeats, evidence.recalled, evidence.unclassified,
                    rows.map { StatsExportAnswer(exportTime(it.ts), it.chunkId, it.level, it.rating) }
                )
            }
        }
        report.render(format)
    }

    suspend fun load(now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): StudyStats =
        withContext(Dispatchers.IO) {
            val caller = currentCoroutineContext()
            caller.ensureActive()
            val snapshot = db.useReaderConnection { connection ->
                connection.deferredTransaction {
                    val heatmapDays = 84
                    val heatmapStart = studyWindowStart(now, heatmapDays, zone, dayStartHour)
                    val weekStart = studyWindowStart(now, 7, zone, dayStartHour)
                    val monthStart = studyWindowStart(now, 30, zone, dayStartHour)
                    val reviewDao = db.reviewDao()
                    val rows84 = reviewDao.studyAnswerRowsBetween(maxOf(0L, heatmapStart), now)
                    val rows = rows84.filter { it.ts >= monthStart }
                    val (weekEvidence, monthEvidence) = studyEvidenceForPeriods(rows, weekStart, monthStart, now)
                    val evidence = mapOf(7 to weekEvidence, 30 to monthEvidence)
                    val ids = evidence.values.flatMap { it.recovered + it.attention }.map { it.id }.distinct()
                    // Keep SQLite's bind-variable limit independent of retained history size.
                    val chunks = ids.chunked(400).flatMap { db.chunkDao().chunks(it) }.associateBy { it.id }
                    fun period(days: Int, from: Long, firstRecordedTargets: Int): StudyPeriod {
                        val facts = evidence.getValue(days)
                        fun targets(items: List<TargetEvidence>) = items.map { item ->
                            val chunk = chunks[item.id]
                            StudyTarget(item.id, chunk?.text.orEmpty(), chunk?.translation.orEmpty(),
                                chunk?.lang.orEmpty(), item.misses, item.laterRecalls)
                        }
                        return StudyPeriod(days, from, now, facts.targets,
                            firstRecordedTargets, facts.answers,
                            facts.repeats, facts.recalled, facts.unclassified,
                            targets(facts.recovered), targets(facts.attention))
                    }

                    // Rich factual profile insights from existing local cards, packs, and 84d journal.
                    val localNow = Instant.ofEpochMilli(now).atZone(zone)
                    val todayStudyDate = if (localNow.hour < dayStartHour) localNow.toLocalDate().minusDays(1) else localNow.toLocalDate()
                    val firstHeatmapDay = todayStudyDate.toEpochDay() - (heatmapDays - 1)
                    val rules = zone.rules
                    val rhythm = IntArray(4)
                    val dailyCounts = IntArray(heatmapDays)
                    for (r in rows84) {
                        if (r.undoOf != null || r.rating !in 1..4) continue
                        // Apply the offset at each answer, not today's: a local hour may repeat or be skipped.
                        val instant = Instant.ofEpochMilli(r.ts)
                        val localSecond = instant.epochSecond + rules.getOffset(instant).totalSeconds
                        val localHour = Math.floorDiv(localSecond, 3_600L)
                        val studyDay = Math.floorDiv(localHour - dayStartHour, 24L)
                        val idx = (studyDay - firstHeatmapDay).toInt()
                        if (idx in 0 until heatmapDays) dailyCounts[idx]++

                        // Rhythm uses clock hours independently of the study-day boundary.
                        val hour = Math.floorMod(localHour, 24L).toInt()
                        val bucket = when (hour) {
                            in 5..11 -> 0
                            in 12..17 -> 1
                            in 18..22 -> 2
                            else -> 3
                        }
                        rhythm[bucket]++
                    }
                    val activeDays84d = dailyCounts.count { it > 0 }
                    var activeDays30d = 0
                    for (i in (heatmapDays - 30).coerceAtLeast(0) until heatmapDays) {
                        if (dailyCounts[i] > 0) activeDays30d++
                    }

                    val duration = studyDurationSummary(rows)

                    // The DAO keeps chunk order for the stability sum and stable ranking ties.
                    val classicCards = db.cardDao().classicCardsForProfile()
                    val practicedCards = ArrayList<ProfileCardRow>(RECENT_LEARNED_LIMIT)
                    var mature = 0
                    var young = 0
                    var learning = 0
                    var stabilitySum = 0.0
                    var stabilityCount = 0
                    var nextDueAt: Long? = null
                    val forecast = IntArray(7)
                    val tomorrowStart = todayStudyDate.plusDays(1).atTime(dayStartHour, 0).atZone(zone).toInstant().toEpochMilli()
                    val dayMs = 86_400_000L
                    for (c in classicCards) {
                        if (!c.inAmnesty && c.dueAt > now) {
                            val currentMin = nextDueAt
                            if (currentMin == null || c.dueAt < currentMin) nextDueAt = c.dueAt
                        }
                        if (!c.isNew && c.reps > 0) {
                            // Walk back over strictly worse entries so earlier ties keep their positions.
                            var position = practicedCards.size
                            while (position > 0 && recentLearnedOrder.compare(c, practicedCards[position - 1]) < 0) {
                                position--
                            }
                            if (position < RECENT_LEARNED_LIMIT) {
                                if (practicedCards.size == RECENT_LEARNED_LIMIT) {
                                    practicedCards.removeAt(RECENT_LEARNED_LIMIT - 1)
                                }
                                practicedCards.add(position, c)
                            }
                            when {
                                c.stability >= 21.0 -> mature++
                                c.stability >= 3.0 -> young++
                                else -> learning++
                            }
                            if (c.stability > 0.0) {
                                stabilitySum += c.stability
                                stabilityCount++
                            }
                        }
                        if (!c.inAmnesty && !c.isNew) {
                            val bucket = when {
                                c.dueAt < tomorrowStart -> 0
                                else -> (((c.dueAt - tomorrowStart) / dayMs) + 1L).toInt()
                            }
                            if (bucket in 0..6) forecast[bucket]++
                        }
                    }
                    val avgStability = if (stabilityCount > 0) stabilitySum / stabilityCount else 0.0

                    val chunkDao = db.chunkDao()
                    val packs = chunkDao.packs()
                    val countsByPack = chunkDao.deckProgressCounts(matureStability = 21.0, studiedStability = 0.001)
                        .associateBy { it.packId }
                    val allDeckProgress = packs.mapNotNull { pack ->
                        val counts = countsByPack[pack.id] ?: return@mapNotNull null
                        val label = pack.title?.trim()?.takeIf { it.isNotEmpty() } ?: pack.id
                        ProfileDeckProgress(
                            title = label,
                            known = counts.known.coerceAtMost(counts.total),
                            total = counts.total,
                            studied = counts.studied.coerceAtMost(counts.total),
                            lang = pack.lang.trim().lowercase()
                        )
                    }.sortedWith(
                        compareByDescending<ProfileDeckProgress> { it.known }
                            .thenByDescending { it.studied }
                            .thenBy { it.title.lowercase() }
                    )
                    val deckProgress = allDeckProgress.take(4)

                    val languages = allDeckProgress
                        .filter { it.lang.isNotBlank() }
                        .groupBy { it.lang }
                        .map { (lang, list) ->
                            ProfileLanguageSummary(
                                lang = lang,
                                decks = list.size,
                                mature = list.sumOf { it.known },
                                studied = list.sumOf { it.studied }
                            )
                        }
                        .sortedWith(
                            compareByDescending<ProfileLanguageSummary> { it.mature }
                                .thenByDescending { it.studied }
                                .thenBy { it.lang }
                        )

                    val history = reviewDao.studyHistorySummary(now, matureStability = 21.0)
                    val hundredthAnswerAtMs = reviewDao.studyAnswerTimeAtOffset(now, 99)
                    val fiveHundredthAnswerAtMs = reviewDao.studyAnswerTimeAtOffset(now, 499)

                    // Recently learned / practiced real phrases from the learner's own cards
                    val recentChunkIds = practicedCards.map { it.chunkId }.distinct()
                    val recentChunksMap = if (recentChunkIds.isEmpty()) {
                        emptyMap()
                    } else {
                        db.chunkDao().chunks(recentChunkIds).associateBy { it.id }
                    }
                    val recentLearned = practicedCards.mapNotNull { card ->
                        val ch = recentChunksMap[card.chunkId] ?: return@mapNotNull null
                        if (ch.text.isBlank()) return@mapNotNull null
                        ProfileLearnedPhrase(
                            text = ch.text.trim(),
                            translation = ch.translation.trim(),
                            lang = ch.lang.trim().lowercase(),
                            isMature = card.stability >= 21.0
                        )
                    }

                    val insights = ProfileInsights(
                        matureCards = mature,
                        youngCards = young,
                        learningCards = learning,
                        totalCards = classicCards.size,
                        avgStabilityDays = avgStability,
                        studyMinutes30d = duration.minutes,
                        medianSecPerCard30d = duration.medianSeconds,
                        activeDays30d = activeDays30d,
                        activeDays84d = activeDays84d,
                        dailyActivity84d = dailyCounts.toList(),
                        forecastNext7d = forecast.toList(),
                        topDecks = deckProgress,
                        memberSinceMs = history.memberSinceMs,
                        totalAnswersAllTime = history.totalAnswers,
                        firstMatureAtMs = history.firstMatureAtMs,
                        hundredthAnswerAtMs = hundredthAnswerAtMs,
                        fiveHundredthAnswerAtMs = fiveHundredthAnswerAtMs,
                        rhythmBuckets = rhythm.toList(),
                        languages = languages,
                        recentLearned = recentLearned
                    )

                    val firstRecorded = reviewDao.firstRecordedTargetCounts(weekStart, monthStart, now)
                    StudyStats(
                        period(7, weekStart, firstRecorded.week), period(30, monthStart, firstRecorded.month),
                        zone.id, dayStartHour, nextDueAt, insights
                    )
                }
            }
            caller.ensureActive()
            snapshot
        }
}
