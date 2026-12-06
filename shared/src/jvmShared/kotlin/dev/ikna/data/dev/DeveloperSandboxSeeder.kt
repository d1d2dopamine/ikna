package dev.ikna.data.dev

import dev.ikna.data.db.CardEntity
import dev.ikna.data.db.ChunkDao
import dev.ikna.data.db.ChunkEntity
import dev.ikna.data.db.ChunkTokenEntity
import dev.ikna.data.db.DailyPlanEntity
import dev.ikna.data.db.DailyStatEntity
import dev.ikna.data.db.GovernorLogEntity
import dev.ikna.data.db.IknaDatabase
import dev.ikna.data.db.PackChunkEntity
import dev.ikna.data.db.PackEntity
import dev.ikna.data.db.ReviewEntity
import dev.ikna.data.db.inTransaction
import dev.ikna.data.db.wipeAllData
import dev.ikna.data.prefs.DEFAULT_PALETTE_ID
import dev.ikna.data.prefs.DeckBackground
import dev.ikna.data.prefs.IknaAppearanceVariant
import dev.ikna.data.prefs.SettingsStore
import dev.ikna.data.prefs.ThemeMode
import dev.ikna.data.repo.CURRENT_SCHEDULER_VERSION
import dev.ikna.data.repo.ComponentRepository
import dev.ikna.domain.fsrs.ComponentPrior
import dev.ikna.domain.fsrs.DAY_MS
import dev.ikna.domain.fsrs.FsrsParams
import dev.ikna.domain.fsrs.Rating
import dev.ikna.domain.fsrs.Scheduler
import dev.ikna.domain.governor.GovernorConfig
import dev.ikna.domain.governor.GovernorReason
import dev.ikna.domain.time.DayBoundary
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

/** A compact description shown in Settings after a deterministic seed. */
data class DeveloperSandboxSummary(
    val scenario: DeveloperScenario,
    val reviewCount: Int,
    val cardCount: Int,
    val historyDays: Int
)

private data class SeededContent(
    val allIds: List<String>,
    val idsByPack: Map<String, List<String>>
)

private data class HistoryProfile(
    val spanDays: Int,
    val maxCards: Int,
    val minDailyReviews: Int,
    val maxDailyReviews: Int,
    val activeDayRate: Double,
    val seed: Long,
    val includeHardDays: Boolean = false,
    val ensureDueToday: Int = 10
)

/**
 * Deterministic synthetic learner state for the isolated developer profile.
 *
 * This writes the real schema and real FSRS-shaped review/card rows using
 * curated European language decks (DE/ES/FR/IT → EN) and organic multi-month
 * study rhythms. It never runs against the real profile: containers only
 * construct it for DEVELOPER.
 */
class DeveloperSandboxSeeder(
    private val db: IknaDatabase,
    private val settings: SettingsStore,
    private val components: ComponentRepository,
    private val config: GovernorConfig
) {
    private val chunks: ChunkDao get() = db.chunkDao()
    private val scheduler = Scheduler(
        FsrsParams(desiredRetention = config.desiredRetention),
        dayStartHour = config.dayStartHour
    )
    private val boundary = DayBoundary(config.dayStartHour)

    suspend fun seed(
        scenario: DeveloperScenario,
        now: Long = System.currentTimeMillis()
    ): DeveloperSandboxSummary {
        db.wipeAllData()
        // A seeded DEV scenario is fresh synthetic history, never a paired learner reset.
        db.wipeDao().clearHistoryBoundary()
        settings.clearAll()
        settings.setOnboardingDone(!scenario.startsWithOnboarding)
        settings.setReminder(false, 20, 0)
        settings.setAutoExport(false)
        settings.setDeveloperScenario(scenario.id)

        if (scenario.startsWithOnboarding) {
            settings.setLanguage("en")
            settings.setPalette(DEFAULT_PALETTE_ID)
            settings.setTheme(ThemeMode.DARK)
            settings.setAppearanceVariant(IknaAppearanceVariant.ROUNDED)
            settings.setDeckBackground(DeckBackground.TONAL)
        }
        if (scenario == DeveloperScenario.SHOWCASE_ONBOARDING) {
            // Keep normal daily completion ("That is all for today") reachable during recording,
            // while ensuring every European deck has due review cards ready (never blocked by late night).
            settings.setDeveloperApplyProductLimits(true)
        }

        val content = if (!scenario.installsSyntheticContent) {
            SeededContent(emptyList(), emptyMap())
        } else {
            settings.setProfileName(SHOWCASE_PROFILE_NAME)
            settings.setProfileBio(SHOWCASE_PROFILE_BIO)
            settings.setAnswerMs(3_400)
            installEuropeanDecks(now)
        }

        when (scenario) {
            DeveloperScenario.EMPTY,
            DeveloperScenario.FRESH_ONBOARDING -> Unit

            DeveloperScenario.SHOWCASE_ONBOARDING -> generateRealisticHistory(
                content = content,
                profile = HistoryProfile(
                    spanDays = 96,
                    maxCards = 108,
                    minDailyReviews = 9,
                    maxDailyReviews = 26,
                    activeDayRate = 0.76,
                    seed = 2026_0901L,
                    includeHardDays = true,
                    ensureDueToday = 12
                ),
                now = now
            )

            DeveloperScenario.EARLY_HISTORY -> generateRealisticHistory(
                content = content,
                profile = HistoryProfile(
                    spanDays = 6,
                    maxCards = 28,
                    minDailyReviews = 9,
                    maxDailyReviews = 15,
                    activeDayRate = 0.86,
                    seed = 2026_0106L,
                    ensureDueToday = 10
                ),
                now = now
            )

            DeveloperScenario.MATURE_HISTORY -> generateRealisticHistory(
                content = content,
                profile = HistoryProfile(
                    spanDays = 45,
                    maxCards = 84,
                    minDailyReviews = 11,
                    maxDailyReviews = 24,
                    activeDayRate = 0.78,
                    seed = 2026_0450L,
                    ensureDueToday = 12
                ),
                now = now
            )

            DeveloperScenario.BROWSE_READY -> {
                generateRealisticHistory(
                    content = content,
                    profile = HistoryProfile(
                        spanDays = 45,
                        maxCards = 84,
                        minDailyReviews = 11,
                        maxDailyReviews = 24,
                        activeDayRate = 0.78,
                        seed = 2026_0451L,
                        ensureDueToday = 8
                    ),
                    now = now
                )
                val frenchIds = content.idsByPack[DEVELOPER_PACK_FRENCH].orEmpty()
                prepareBrowseReady(frenchIds.ifEmpty { content.allIds }, now)
            }

            DeveloperScenario.RICH_STATISTICS -> generateRealisticHistory(
                content = content,
                profile = HistoryProfile(
                    spanDays = 112,
                    maxCards = 120,
                    minDailyReviews = 11,
                    maxDailyReviews = 30,
                    activeDayRate = 0.78,
                    seed = 2026_1120L,
                    includeHardDays = true,
                    ensureDueToday = 12
                ),
                now = now
            )

            DeveloperScenario.RETURN_AFTER_BREAK -> {
                generateRealisticHistory(
                    content = content,
                    profile = HistoryProfile(
                        spanDays = 48,
                        maxCards = 80,
                        minDailyReviews = 10,
                        maxDailyReviews = 22,
                        activeDayRate = 0.76,
                        seed = 2026_0480L,
                        includeHardDays = true,
                        ensureDueToday = 0
                    ),
                    now = now - 16L * DAY_MS
                )
                val overdue = db.cardDao().all().mapIndexed { index, card ->
                    if (index % 3 == 0) card.copy(inAmnesty = true, dueAt = now - 7L * DAY_MS)
                    else card.copy(dueAt = now - (2L + (index % 5)) * DAY_MS)
                }
                db.cardDao().upsertAll(overdue)
            }
        }
        components.rebuildFromReviews()
        settings.setSchedulerVersion(CURRENT_SCHEDULER_VERSION)
        return summary(scenario)
    }

    suspend fun summary(scenario: DeveloperScenario = DeveloperScenario.EMPTY): DeveloperSandboxSummary {
        val stats = db.statsDao().lastDays(365)
        return DeveloperSandboxSummary(
            scenario = scenario,
            reviewCount = db.reviewDao().total(),
            cardCount = db.cardDao().all().size,
            historyDays = stats.size
        )
    }

    private suspend fun installEuropeanDecks(now: Long): SeededContent = db.inTransaction {
        val allIds = ArrayList<String>(132)
        val idsByPack = LinkedHashMap<String, List<String>>()
        val installedAgeDays = listOf(96L, 74L, 52L, 26L)

        for ((packIndex, pack) in DEVELOPER_EUROPEAN_PACKS.withIndex()) {
            val packIds = ArrayList<String>(pack.cards.size)
            val chunkRows = ArrayList<ChunkEntity>(pack.cards.size)
            val tokenRows = ArrayList<ChunkTokenEntity>(pack.cards.size)
            val membershipRows = ArrayList<PackChunkEntity>(pack.cards.size)

            pack.cards.forEachIndexed { localIndex, spec ->
                val rank = localIndex + 1
                val id = "dev-${pack.lang}-%03d".format(rank)
                val start = spec.sentence.indexOf(spec.target, ignoreCase = true)
                require(start >= 0) { "Target '${spec.target}' not found in '${spec.sentence}'" }
                val end = start + spec.target.length
                val surface = spec.sentence.substring(start, end)
                val lemma = spec.target.lowercase()

                allIds += id
                packIds += id
                chunkRows += ChunkEntity(
                    id = id,
                    packId = pack.id,
                    lang = pack.lang,
                    text = spec.target,
                    contextSentence = spec.sentence,
                    translation = spec.translation,
                    targetStart = start,
                    targetEnd = end,
                    freqRank = rank
                )
                tokenRows += ChunkTokenEntity(
                    chunkId = id,
                    position = 0,
                    surface = surface,
                    lemma = lemma,
                    pos = spec.pos,
                    isTarget = true,
                    isContent = true,
                    weight = 1.0
                )
                membershipRows += PackChunkEntity(
                    packId = pack.id,
                    chunkId = id,
                    freqRank = rank
                )
            }

            val ageDays = installedAgeDays.getOrElse(packIndex) { 14L }
            chunks.upsertPack(
                PackEntity(
                    id = pack.id,
                    version = 1,
                    lang = pack.lang,
                    chunkCount = packIds.size,
                    installedAt = (now - ageDays * DAY_MS).coerceAtLeast(1L) + packIndex,
                    title = pack.title,
                    isActive = true
                )
            )
            chunks.upsertChunks(chunkRows)
            chunks.upsertTokens(tokenRows)
            chunks.upsertPackChunks(membershipRows)
            idsByPack[pack.id] = packIds
        }
        SeededContent(allIds = allIds, idsByPack = idsByPack)
    }

    /**
     * Simulates an organic, deterministic multi-month learner history:
     * - Realistic calendar cadence with occasional 1–2 day breaks and lighter weekends
     * - Gradual introduction across German, Spanish, French, and Italian decks
     * - True due-first FSRS-6 scheduling producing Mature, Young, and Learning cards
     * - Realistic response times, accuracy dips, and morning/lunch/evening study slots
     */
    private suspend fun generateRealisticHistory(
        content: SeededContent,
        profile: HistoryProfile,
        now: Long
    ) {
        val rng = Random(profile.seed)
        val introductionPool = buildIntroductionOrder(content.idsByPack, profile.maxCards)
        if (introductionPool.isEmpty()) return

        val reviews = ArrayList<ReviewEntity>(profile.spanDays * profile.maxDailyReviews)
        val cards = linkedMapOf<String, CardEntity>()
        val stats = linkedMapOf<String, DailyStatEntity>()
        val zone = ZoneId.systemDefault()
        val baseDay = LocalDate.ofInstant(Instant.ofEpochMilli(now), zone)
        var nextNewIndex = 0
        var consecutiveSkips = 0

        for (offset in profile.spanDays downTo 1) {
            val date = baseDay.minusDays(offset.toLong())
            val isWeekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
            val mustStudy = offset == 1 || offset == profile.spanDays || consecutiveSkips >= 2
            val effectiveChance = if (isWeekend) profile.activeDayRate - 0.10 else profile.activeDayRate + 0.04
            val activeToday = mustStudy || rng.nextDouble() < effectiveChance.coerceIn(0.45, 0.95)
            if (!activeToday) {
                consecutiveSkips++
                continue
            }
            consecutiveSkips = 0

            val dayEndMs = date.plusDays(1).atTime(config.dayStartHour, 0)
                .atZone(zone).toInstant().toEpochMilli()
            val startHour = when (rng.nextInt(10)) {
                0, 1, 2 -> 8 + rng.nextInt(2)   // morning
                3, 4 -> 12 + rng.nextInt(2)     // lunch
                else -> 19 + rng.nextInt(3)     // evening
            }
            val startMinute = rng.nextInt(45)
            var currentTs = date.atTime(startHour, startMinute)
                .atZone(zone).toInstant().toEpochMilli()
                .coerceAtMost(now - 60_000L)

            val span = (profile.maxDailyReviews - profile.minDailyReviews).coerceAtLeast(1)
            val weekendPenalty = if (isWeekend) 3 else 0
            val dailyBudget = (profile.minDailyReviews + rng.nextInt(span + 1) - weekendPenalty)
                .coerceAtLeast(6)
            val isTiredDay = profile.includeHardDays && rng.nextDouble() < 0.13

            val dueToday = cards.values
                .filter { it.dueAt <= dayEndMs }
                .sortedBy { it.dueAt }
                .map { it.chunkId }

            val plannedForDay = ArrayList<String>(dailyBudget)
            val seenToday = HashSet<String>(dailyBudget * 2)

            for (chunkId in dueToday) {
                if (plannedForDay.size >= dailyBudget) break
                if (seenToday.add(chunkId)) plannedForDay += chunkId
            }

            // Introduce new cards gradually while staying inside the day's budget.
            val targetNew = when {
                cards.size < 12 -> 5
                isWeekend -> 1 + rng.nextInt(2)
                else -> 2 + rng.nextInt(3)
            }
            var newToday = 0
            while (
                newToday < targetNew &&
                plannedForDay.size < dailyBudget &&
                nextNewIndex < introductionPool.size
            ) {
                val candidate = introductionPool[nextNewIndex++]
                if (seenToday.add(candidate)) {
                    plannedForDay += candidate
                    newToday++
                }
            }

            // If few cards were due and the pool is full, review a couple of soonest cards.
            if (plannedForDay.size < profile.minDailyReviews && cards.isNotEmpty()) {
                val soonest = cards.values.sortedBy { it.dueAt }.map { it.chunkId }
                for (chunkId in soonest) {
                    if (plannedForDay.size >= profile.minDailyReviews) break
                    if (seenToday.add(chunkId)) plannedForDay += chunkId
                }
            }

            if (plannedForDay.isEmpty()) continue

            var correct = 0
            var activeMs = 0L
            for ((index, chunkId) in plannedForDay.withIndex()) {
                val existing = cards[chunkId]
                val before = existing ?: scheduler.introduce(
                    chunkId = chunkId,
                    level = 0,
                    componentPrior = ComponentPrior(0.0, 1, emptyList()),
                    now = currentTs
                )
                val rating = realisticRating(before, isTiredDay, rng)
                val duration = realisticDurationMs(rating, before.stability, rng)
                val result = scheduler.apply(before, rating, currentTs)
                cards[chunkId] = result.card
                if (rating.value >= Rating.GOOD.value) correct++
                activeMs += duration

                reviews += ReviewEntity(
                    chunkId = chunkId,
                    level = 0,
                    ts = currentTs,
                    rating = rating.value,
                    elapsedDays = result.elapsedDays,
                    stabilityBefore = result.before.stability,
                    stabilityAfter = result.after.stability,
                    difficultyBefore = result.before.difficulty,
                    difficultyAfter = result.after.difficulty,
                    durationMs = duration,
                    wasAmnesty = false,
                    prevStability = before.stability,
                    prevDifficulty = before.difficulty,
                    prevDueAt = before.dueAt,
                    prevLastReviewAt = before.lastReviewAt,
                    prevReps = before.reps,
                    prevLapses = before.lapses,
                    prevIsNew = before.isNew,
                    prevInAmnesty = before.inAmnesty,
                    inputRating = rating.value,
                    presentationLength = 16 + ((index * 7) % 28),
                    inputMethod = if (rng.nextInt(3) == 0) "keyboard" else "tap",
                    peekSemantics = "required",
                    latencyMs = (duration * 0.65).toLong().coerceIn(800L, 60_000L),
                    peeked = true
                )
                currentTs += duration + 1_200L + rng.nextLong(2_800L)
            }

            val key = boundary.key(
                date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
            )
            val completed = plannedForDay.size >= 10 || rng.nextDouble() < 0.78
            stats[key] = DailyStatEntity(
                day = key,
                reviewsDone = plannedForDay.size,
                newIntroduced = newToday,
                activeMs = activeMs,
                accuracy = correct.toDouble() / plannedForDay.size.coerceAtLeast(1),
                planCompleted = completed,
                correctCount = correct
            )
        }

        // Guarantee every European deck has active due review cards today without overflowing
        // daily plan capacity (so all 4 decks always appear in today's plan, even late at night).
        if (profile.ensureDueToday > 0 && cards.isNotEmpty()) {
            val packTargets = listOf(
                DEVELOPER_PACK_GERMAN,
                DEVELOPER_PACK_SPANISH,
                DEVELOPER_PACK_FRENCH,
                DEVELOPER_PACK_ITALIAN
            )
            val perDeckTarget = (profile.ensureDueToday / packTargets.size).coerceAtLeast(2)
            val totalDueSlots = perDeckTarget * packTargets.size
            var futureOffset = 2
            for ((packIndex, packId) in packTargets.withIndex()) {
                val packChunkIds = content.idsByPack[packId].orEmpty().toSet()
                val packCards = cards.values.filter { it.chunkId in packChunkIds }
                val recentDue = packCards.filter { it.dueAt <= now }.sortedByDescending { it.dueAt }
                val upcoming = packCards.filter { it.dueAt > now }.sortedBy { it.dueAt }
                val chosenForToday = (recentDue + upcoming).take(perDeckTarget)
                val chosenIds = chosenForToday.map { it.chunkId }.toSet()

                // Interleave due timestamps round-robin across all 4 decks so ORDER BY dueAt ASC
                // always grants every European deck cards in today's plan regardless of capacity.
                chosenForToday.forEachIndexed { slot, card ->
                    val rank = slot * packTargets.size + packIndex
                    cards[card.chunkId] = card.copy(
                        isNew = false,
                        inAmnesty = false,
                        dueAt = now - (totalDueSlots - rank).toLong() * 1_800_000L
                    )
                }
                recentDue
                    .filterNot { it.chunkId in chosenIds }
                    .forEach { card ->
                        val daysAhead = (2 + (futureOffset++ % 5)).toLong()
                        cards[card.chunkId] = card.copy(
                            inAmnesty = false,
                            dueAt = now + daysAhead * DAY_MS
                        )
                    }
            }
        }

        db.inTransaction {
            reviews.chunked(250).forEach { db.reviewDao().insertAll(it) }
            db.cardDao().upsertAll(cards.values.toList())
            db.statsDao().upsertAll(stats.values.toList())
        }
    }

    /**
     * Staggers card introductions across the four European decks so German and Spanish
     * lead early, French joins shortly after, and Italian enters later — giving every
     * deck a distinct, believable progress percentage.
     */
    private fun buildIntroductionOrder(
        idsByPack: Map<String, List<String>>,
        limit: Int
    ): List<String> {
        val de = idsByPack[DEVELOPER_PACK_GERMAN].orEmpty()
        val es = idsByPack[DEVELOPER_PACK_SPANISH].orEmpty()
        val fr = idsByPack[DEVELOPER_PACK_FRENCH].orEmpty()
        val it = idsByPack[DEVELOPER_PACK_ITALIAN].orEmpty()

        val result = ArrayList<String>(limit)
        var iDe = 0
        var iEs = 0
        var iFr = 0
        var iIt = 0

        while (result.size < limit && (iDe < de.size || iEs < es.size || iFr < fr.size || iIt < it.size)) {
            if (iDe < de.size && result.size < limit) result += de[iDe++]
            if (iEs < es.size && result.size < limit) result += es[iEs++]
            if (iFr < fr.size && result.size < limit && result.size >= 8) result += fr[iFr++]
            if (iDe < de.size && result.size < limit && iDe < de.size - 4) result += de[iDe++]
            if (iIt < it.size && result.size < limit && result.size >= 26) result += it[iIt++]
            if (iEs < es.size && result.size < limit && iEs < es.size - 5) result += es[iEs++]
            if (iFr < fr.size && result.size < limit && iFr < fr.size - 6) result += fr[iFr++]
        }
        return result
    }

    private fun realisticRating(before: CardEntity, tiredDay: Boolean, rng: Random): Rating {
        val roll = rng.nextDouble()
        val lapseBoost = if (tiredDay) 0.08 else 0.0
        val hardBoost = if (tiredDay) 0.06 else 0.0
        return when {
            before.reps == 0 -> when {
                roll < 0.08 + lapseBoost -> Rating.AGAIN
                roll < 0.22 + lapseBoost + hardBoost -> Rating.HARD
                roll < 0.95 -> Rating.GOOD
                else -> Rating.EASY
            }
            before.stability < 14.0 -> when {
                roll < 0.09 + lapseBoost -> Rating.AGAIN
                roll < 0.21 + lapseBoost + hardBoost -> Rating.HARD
                roll < 0.92 -> Rating.GOOD
                else -> Rating.EASY
            }
            else -> when {
                roll < 0.05 + lapseBoost -> Rating.AGAIN
                roll < 0.13 + lapseBoost + hardBoost -> Rating.HARD
                roll < 0.87 -> Rating.GOOD
                else -> Rating.EASY
            }
        }
    }

    private fun realisticDurationMs(rating: Rating, stability: Double, rng: Random): Long = when (rating) {
        Rating.EASY -> 1_650L + rng.nextLong(1_450L)
        Rating.GOOD -> if (stability >= 21.0) 2_100L + rng.nextLong(1_800L) else 2_600L + rng.nextLong(2_300L)
        Rating.HARD -> 4_100L + rng.nextLong(3_200L)
        Rating.AGAIN -> 3_400L + rng.nextLong(3_100L)
    }

    private suspend fun prepareBrowseReady(deckIds: List<String>, now: Long) {
        val reviewIds = deckIds.take(6)
        val browseCandidateIds = deckIds.drop(6).take(8)
        val day = boundary.key(now)
        val currentCards = db.cardDao().all().associateBy { it.chunkId }.toMutableMap()
        val familiarDays = listOf(now - 12L * DAY_MS, now - 5L * DAY_MS)
        val rows = ArrayList<ReviewEntity>()

        browseCandidateIds.forEachIndexed { index, chunkId ->
            var state = currentCards[chunkId]
            val existingTimes = db.reviewDao().successfulReviewTimesForChunks(listOf(chunkId))
            val existingDays = existingTimes.map { boundary.key(it.ts) }.toSet()
            val neededDays = familiarDays.filter { boundary.key(it) !in existingDays }
            val missingCount = (2 - existingDays.size).coerceAtLeast(0)
            for (dayTs in neededDays.take(missingCount)) {
                val ts = dayTs + index * 10_000L
                val before = state ?: scheduler.introduce(
                    chunkId, 0, ComponentPrior(0.0, 1, emptyList()), ts
                )
                val applied = scheduler.apply(before, Rating.GOOD, ts)
                state = applied.card
                rows += ReviewEntity(
                    chunkId = chunkId,
                    level = 0,
                    ts = ts,
                    rating = Rating.GOOD.value,
                    elapsedDays = applied.elapsedDays,
                    stabilityBefore = applied.before.stability,
                    stabilityAfter = applied.after.stability,
                    difficultyBefore = applied.before.difficulty,
                    difficultyAfter = applied.after.difficulty,
                    durationMs = 2_600L + index * 120L,
                    wasAmnesty = false,
                    prevStability = before.stability,
                    prevDifficulty = before.difficulty,
                    prevDueAt = before.dueAt,
                    prevLastReviewAt = before.lastReviewAt,
                    prevReps = before.reps,
                    prevLapses = before.lapses,
                    prevIsNew = before.isNew,
                    prevInAmnesty = before.inAmnesty,
                    inputRating = Rating.GOOD.value,
                    presentationLength = 18,
                    inputMethod = "tap",
                    peekSemantics = "required",
                    latencyMs = 2_100L,
                    peeked = true
                )
            }
            if (state != null) {
                currentCards[chunkId] = state.copy(
                    isNew = false,
                    inAmnesty = false,
                    dueAt = now + 30L * DAY_MS
                )
            }
        }

        val todayRows = ArrayList<ReviewEntity>()
        for ((index, chunkId) in reviewIds.withIndex()) {
            val ts = now - (60_000L * (reviewIds.size - index))
            val before = currentCards[chunkId] ?: scheduler.introduce(
                chunkId, 0, ComponentPrior(0.0, 1, emptyList()), ts
            )
            val result = scheduler.apply(before, Rating.GOOD, ts)
            currentCards[chunkId] = result.card
            val row = ReviewEntity(
                chunkId = chunkId,
                level = 0,
                ts = ts,
                rating = Rating.GOOD.value,
                elapsedDays = result.elapsedDays,
                stabilityBefore = result.before.stability,
                stabilityAfter = result.after.stability,
                difficultyBefore = result.before.difficulty,
                difficultyAfter = result.after.difficulty,
                durationMs = 2_400L + index * 140L,
                wasAmnesty = false,
                prevStability = before.stability,
                prevDifficulty = before.difficulty,
                prevDueAt = before.dueAt,
                prevLastReviewAt = before.lastReviewAt,
                prevReps = before.reps,
                prevLapses = before.lapses,
                prevIsNew = before.isNew,
                prevInAmnesty = before.inAmnesty,
                inputRating = Rating.GOOD.value,
                presentationLength = 18,
                inputMethod = "tap",
                peekSemantics = "required",
                latencyMs = 1_900L,
                peeked = true
            )
            rows += row
            todayRows += row
        }
        db.inTransaction {
            db.reviewDao().insertAll(rows)
            db.cardDao().upsertAll(currentCards.values.toList())
            db.planDao().upsert(
                DailyPlanEntity(
                    day = day,
                    plannedIds = reviewIds.joinToString(",") { "$it:0" },
                    plannedTotal = reviewIds.size,
                    capacity = reviewIds.size,
                    allowedNew = 0,
                    amnestyQuota = 0,
                    reason = GovernorReason.OK.name,
                    extraRequested = 0,
                    createdAt = now - 10 * 60_000L
                )
            )
            db.governorDao().insert(
                GovernorLogEntity(
                    ts = now - 10 * 60_000L,
                    day = day,
                    dueToday = reviewIds.size,
                    forecastAvg3d = reviewIds.size.toDouble(),
                    backlog = 0,
                    accuracyRecent = 0.9,
                    daysSinceLastSession = 1,
                    reviewsDoneToday = reviewIds.size,
                    capacity = reviewIds.size,
                    headroom = 1.0,
                    allowedNew = 0,
                    reason = GovernorReason.OK.name
                )
            )
            db.statsDao().upsert(
                DailyStatEntity(
                    day = day,
                    reviewsDone = reviewIds.size,
                    newIntroduced = 0,
                    activeMs = todayRows.sumOf { it.durationMs },
                    accuracy = 1.0,
                    planCompleted = true,
                    correctCount = reviewIds.size
                )
            )
        }
        settings.clearBrowseCredits()
    }

    companion object {
        const val SHOWCASE_PROFILE_NAME = "Clara Lindholm"
        const val SHOWCASE_PROFILE_BIO = "German, Spanish & French · 15 minutes a day"
    }
}
