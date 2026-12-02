package dev.ikna.data.repo

import dev.ikna.data.db.CardDao
import dev.ikna.data.db.ChunkDao
import dev.ikna.data.db.ReviewDao
import dev.ikna.data.db.ReviewEntity
import dev.ikna.data.db.StatsDao
import dev.ikna.domain.fsrs.DAY_MS
import dev.ikna.domain.fsrs.Rating
import dev.ikna.domain.time.DayBoundary
import java.time.Instant
import java.time.ZoneId

/**
 * Read-only study telemetry helpers extracted from [LearningRepository]
 * (activity maps, due forecasts, median pace, and the statistics digest).
 */
internal class LearningStatsService(
    private val cardDao: CardDao,
    private val chunkDao: ChunkDao,
    private val reviewDao: ReviewDao,
    private val statsDao: StatsDao,
    private val boundary: DayBoundary,
    private val activeHistoryCutoff: suspend () -> Long
) {
    suspend fun activityMap(days: Int, now: Long): List<Boolean> {
        val active = statsDao.lastDays(days)
            .filter { it.reviewsDone > 0 }
            .map { it.day }
            .toSet()
        return (0 until days).map { d -> boundary.key(now - d * DAY_MS) in active }
    }

    suspend fun forecast(days: Int, now: Long): List<Int> =
        (1..days).map { d -> cardDao.dueBetween(now + (d - 1) * DAY_MS, now + d * DAY_MS) }

    suspend fun medianAnswerMs(
        sampleLimit: Int,
        minSamples: Int,
        minMs: Long,
        maxMs: Long
    ): Long? {
        val cutoff = activeHistoryCutoff()
        val samples = reviewDao.recentDurationsAfter(cutoff, sampleLimit)
            .filter { it in minMs..maxMs }
        if (samples.size < minSamples) return null
        val sorted = samples.sorted()
        return sorted[sorted.size / 2]
    }

    suspend fun statsDigest(reviews: List<ReviewEntity>): StatsDigest {
        val recalled = reviews.count { it.rating >= Rating.HARD.value }
        val retention =
            if (reviews.size >= RETENTION_MIN_SAMPLE) recalled.toDouble() / reviews.size else null

        val hours = hourlySlices(reviews)
        val confidentHours = hours.filter { it.answers >= HOUR_MIN_SAMPLE }
        val bestHour = if (confidentHours.size >= HOUR_MIN_BUCKETS) {
            confidentHours
                .maxWithOrNull(compareBy<HourSlice> { it.accuracy }.thenBy { it.answers })
                ?.hour
        } else null

        val leeches = leeches(LEECH_MIN_LAPSES, LEECH_LIMIT)

        return StatsDigest(
            targetsWithHistory = reviewDao.distinctTargetCount(),
            totalAnswers = reviewDao.total(),
            answers30 = reviews.size,
            retention = retention,
            retentionSample = reviews.size,
            hours = hours,
            bestHour = bestHour,
            leeches = leeches
        )
    }

    fun hourlySlices(reviews: List<ReviewEntity>, zone: ZoneId = ZoneId.systemDefault()): List<HourSlice> {
        val buckets = HashMap<Int, IntArray>()
        reviews.forEach { review ->
            val hour = Instant.ofEpochMilli(review.ts).atZone(zone).hour
            val slot = buckets.getOrPut(hour) { IntArray(2) }
            slot[0]++
            if (review.rating >= Rating.HARD.value) slot[1]++
        }
        return buckets.entries
            .sortedBy { it.key }
            .map { (hour, slot) ->
                HourSlice(hour = hour, answers = slot[0], accuracy = slot[1].toDouble() / slot[0])
            }
    }

    suspend fun leeches(minLapses: Int, limit: Int): List<LeechItem> {
        val leechCards = cardDao.leeches(minLapses, limit)
        val chunks = chunkDao.chunks(leechCards.map { it.chunkId }.distinct()).associateBy { it.id }
        return leechCards
            .mapNotNull { card ->
                val chunk = chunks[card.chunkId] ?: return@mapNotNull null
                LeechItem(
                    text = chunk.text,
                    translation = chunk.translation,
                    lapses = card.lapses
                )
            }
            .distinctBy { it.text }
    }

    companion object {
        private const val STATS_WINDOW_DAYS = 30L

        suspend fun readDigestReviews(reviewDao: ReviewDao, now: Long, cutoff: Long): List<ReviewEntity> =
            reviewDao.sinceAfter(now - STATS_WINDOW_DAYS * DAY_MS, cutoff)
                .filter { it.prevIsNew == false }

        /**
         * Sizes for the statistics screen.
         *
         * The two sample floors are the difference between a measurement and a
         * rumour: twenty reviews before a retention figure is shown at all, and
         * twelve answers in each of three different hours before the screen may
         * claim that one hour works better. Four forgettings is where a phrase
         * stops being hard and starts
         * being broken.
         */
        private const val RETENTION_MIN_SAMPLE = 20
        private const val HOUR_MIN_SAMPLE = 12
        private const val HOUR_MIN_BUCKETS = 3
        private const val LEECH_MIN_LAPSES = 4
        private const val LEECH_LIMIT = 8
    }
}
