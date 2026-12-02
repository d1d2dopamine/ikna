package dev.ikna.data.repo

import dev.ikna.data.db.StudyAnswerRow
import dev.ikna.domain.session.ReviewDuration
import java.time.Instant
import java.time.ZoneId

/** Facts about the retained local journal, never a language-proficiency score. */
data class StudyStats(
    val week: StudyPeriod,
    val month: StudyPeriod,
    val zone: String,
    val dayStartHour: Int,
    val nextDueAt: Long? = null,
    val insights: ProfileInsights = ProfileInsights()
)

data class ProfileDeckProgress(
    val title: String,
    val known: Int,
    val total: Int,
    val studied: Int = known,
    val lang: String = ""
)

data class ProfileLanguageSummary(
    val lang: String,
    val decks: Int,
    val mature: Int,
    val studied: Int
)

private const val TOP_DECK_LIMIT = 4

private val profileDeckOrder = compareByDescending<ProfileDeckProgress> { it.known }
    .thenByDescending { it.studied }
    .thenBy { it.title.lowercase() }

private class ProfileLanguageTotals {
    var decks = 0
    var mature = 0
    var studied = 0
}

internal fun summarizeProfileDecks(
    decks: Sequence<ProfileDeckProgress>
): Pair<List<ProfileDeckProgress>, List<ProfileLanguageSummary>> {
    val topDecks = ArrayList<ProfileDeckProgress>(TOP_DECK_LIMIT)
    val totalsByLanguage = mutableMapOf<String, ProfileLanguageTotals>()
    for (deck in decks) {
        if (deck.lang.isNotBlank()) {
            val totals = totalsByLanguage.getOrPut(deck.lang) { ProfileLanguageTotals() }
            totals.decks++
            totals.mature += deck.known
            totals.studied += deck.studied
        }

        // Insert after equal decks so existing ties keep the order provided by the DAO.
        var position = topDecks.size
        while (position > 0 && profileDeckOrder.compare(deck, topDecks[position - 1]) < 0) {
            position--
        }
        if (position < TOP_DECK_LIMIT) {
            if (topDecks.size == TOP_DECK_LIMIT) topDecks.removeAt(TOP_DECK_LIMIT - 1)
            topDecks.add(position, deck)
        }
    }

    val languages = totalsByLanguage.map { (lang, totals) ->
        ProfileLanguageSummary(lang, totals.decks, totals.mature, totals.studied)
    }.sortedWith(
        compareByDescending<ProfileLanguageSummary> { it.mature }
            .thenByDescending { it.studied }
            .thenBy { it.lang }
    )
    return topDecks to languages
}

data class ProfileLearnedPhrase(
    val text: String,
    val translation: String,
    val lang: String,
    val isMature: Boolean
)

data class ProfileInsights(
    val matureCards: Int = 0,
    val youngCards: Int = 0,
    val learningCards: Int = 0,
    val totalCards: Int = 0,
    val avgStabilityDays: Double = 0.0,
    val studyMinutes30d: Int = 0,
    val medianSecPerCard30d: Int = 0,
    val activeDays30d: Int = 0,
    val activeDays84d: Int = 0,
    val dailyActivity84d: List<Int> = emptyList(),
    val forecastNext7d: List<Int> = emptyList(),
    val topDecks: List<ProfileDeckProgress> = emptyList(),
    val memberSinceMs: Long? = null,
    val totalAnswersAllTime: Int = 0,
    val firstMatureAtMs: Long? = null,
    val hundredthAnswerAtMs: Long? = null,
    val fiveHundredthAnswerAtMs: Long? = null,
    val rhythmBuckets: List<Int> = emptyList(),
    val languages: List<ProfileLanguageSummary> = emptyList(),
    val recentLearned: List<ProfileLearnedPhrase> = emptyList()
)

data class StudyPeriod(
    val days: Int,
    val from: Long,
    val until: Long,
    val targets: Int,
    val firstRecordedTargets: Int,
    val answers: Int,
    val repeatAnswers: Int,
    val recalledRepeatAnswers: Int,
    val unclassifiedAnswers: Int,
    val recovered: List<StudyTarget>,
    val attention: List<StudyTarget>
)

data class StudyTarget(
    val id: String,
    val text: String,
    val translation: String,
    val language: String,
    val misses: Int,
    val laterRecalls: Int
)

internal data class TargetEvidence(val id: String, val misses: Int, val laterRecalls: Int, val lastAt: Long)
internal data class StudyEvidence(
    val targets: Int, val answers: Int, val repeats: Int, val recalled: Int,
    val unclassified: Int, val recovered: List<TargetEvidence>, val attention: List<TargetEvidence>
)

/** Calendar study days in the current device zone; DST does not turn a day into 24 fixed hours. */
internal fun studyWindowStart(now: Long, days: Int, zone: ZoneId, dayStartHour: Int): Long {
    require(days > 0)
    require(dayStartHour in 0..23)
    val local = Instant.ofEpochMilli(now).atZone(zone)
    val date = if (local.hour < dayStartHour) local.toLocalDate().minusDays(1) else local.toLocalDate()
    return date.minusDays(days.toLong() - 1).atTime(dayStartHour, 0).atZone(zone).toInstant().toEpochMilli()
}

internal data class StudyDurationSummary(val minutes: Int, val medianSeconds: Int)

private fun roundedStudySeconds(durationMs: Long): Int =
    ((durationMs + 500L) / 1000L).toInt().coerceAtLeast(1)

internal fun studyDurationSummary(rows: List<StudyAnswerRow>): StudyDurationSummary {
    val bySecond = IntArray(roundedStudySeconds(ReviewDuration.MAX_MS) + 1)
    var totalMs = 0L
    var samples = 0
    for (row in rows) {
        if (row.undoOf != null || row.rating !in 1..4) continue
        val duration = ReviewDuration.normalize(row.durationMs)
        totalMs += duration
        if (duration > 0) {
            bySecond[roundedStudySeconds(duration)]++
            samples++
        }
    }

    val minutes = ((totalMs + 30_000L) / 60_000L).toInt()
    if (samples == 0) return StudyDurationSummary(minutes, 0)
    // Rounding is monotonic, so computing the upper median on reported seconds
    // produces the same result as rounding the upper median of milliseconds.
    var rank = samples / 2
    for (seconds in 1..bySecond.lastIndex) {
        rank -= bySecond[seconds]
        if (rank < 0) return StudyDurationSummary(minutes, seconds)
    }
    error("Study duration histogram does not contain its median")
}

private val studyHistoryOrder = compareBy<StudyAnswerRow> { it.ts }.thenBy { it.id }

/** Input is the DAO's non-retracted journal; ids, not spellings, define a learning target. */
internal fun studyEvidence(rows: List<StudyAnswerRow>, from: Long, until: Long): StudyEvidence =
    summarizeStudyHistories(orderedStudyHistories(rows, from, until), from)

/** Score the two profile windows from one set of ordered per-target histories. */
internal fun studyEvidenceForPeriods(
    rows: List<StudyAnswerRow>, weekStart: Long, monthStart: Long, until: Long
): Pair<StudyEvidence, StudyEvidence> {
    val histories = orderedStudyHistories(rows, minOf(weekStart, monthStart), until)
    return summarizeStudyHistories(histories, weekStart) to summarizeStudyHistories(histories, monthStart)
}

private fun orderedStudyHistories(
    rows: List<StudyAnswerRow>, from: Long, until: Long
): Map<String, List<StudyAnswerRow>> {
    val histories = linkedMapOf<String, MutableList<StudyAnswerRow>>()
    for (row in rows) {
        if (row.ts !in from..until || row.undoOf != null || row.rating !in 1..4) continue
        histories.getOrPut(row.chunkId) { mutableListOf() }.add(row)
    }
    histories.values.forEach { it.sortWith(studyHistoryOrder) }
    return histories
}

private fun summarizeStudyHistories(histories: Map<String, List<StudyAnswerRow>>, from: Long): StudyEvidence {
    var targets = 0
    var answers = 0
    var repeats = 0
    var recalled = 0
    var unclassified = 0
    val recovered = mutableListOf<TargetEvidence>()
    val attention = mutableListOf<TargetEvidence>()
    for ((id, history) in histories) {
        if (history.last().ts < from) continue
        val inWindow = if (history.first().ts >= from) history
            else history.subList(history.indexOfFirst { it.ts >= from }, history.size)
        targets++
        answers += inWindow.size
        for (row in inWindow) {
            when (row.prevIsNew) {
                false -> {
                    repeats++
                    if (row.rating >= 2) recalled++
                }
                null -> unclassified++
                true -> Unit
            }
        }

        // Retired question levels remain in history. Never manufacture a sequence
        // by combining answers to different question types for one target.
        val latestLevel = inWindow.last().level
        val ordered = inWindow.filter { it.level == latestLevel }
        val lastMiss = ordered.indexOfLast { it.rating == 1 }
        val misses = ordered.count { it.rating == 1 && it.prevIsNew == false }
        // Unknown/first-contact successes do not supply recall evidence, but
        // any recorded miss interrupts the claimed recovery sequence.
        val later = if (lastMiss >= 0) ordered.drop(lastMiss + 1)
            .count { it.rating >= 2 && it.prevIsNew == false } else 0
        val evidence = TargetEvidence(id, misses, later, ordered.last().ts)
        if (lastMiss >= 0 && ordered[lastMiss].prevIsNew == false && later >= 2) recovered += evidence
        if (misses >= 2 && ordered.last().rating == 1 && ordered.last().prevIsNew == false) attention += evidence
    }
    val ordering = compareByDescending<TargetEvidence> { it.lastAt }.thenBy { it.id }
    return StudyEvidence(
        targets = targets,
        answers = answers,
        repeats = repeats,
        recalled = recalled,
        unclassified = unclassified,
        recovered = recovered.sortedWith(ordering),
        attention = attention.sortedWith(ordering)
    )
}
