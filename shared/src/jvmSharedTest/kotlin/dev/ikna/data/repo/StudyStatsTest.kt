package dev.ikna.data.repo

import dev.ikna.data.db.StudyAnswerRow
import java.time.Instant
import java.time.ZoneId
import kotlin.test.*

class StudyStatsTest {
    private fun row(id: Long, target: String = "dev-target", rating: Int = 3,
        ts: Long = id, previousNew: Boolean? = false, level: Int = 0, undoOf: Long? = null) =
        StudyAnswerRow(id, target, level, ts, rating, durationMs = 1000, prevIsNew = previousNew, undoOf = undoOf)

    @Test fun profileDeckSummaryMatchesStableFullSortAndIncludesEveryLanguageDeck() {
        val tied = listOf(
            ProfileDeckProgress("Same", 3, 5, 4, "fr"),
            ProfileDeckProgress("SAME", 3, 6, 4, "en"),
            ProfileDeckProgress("same", 3, 7, 4, "fr"),
            ProfileDeckProgress("SaMe", 3, 8, 4, "de"),
            ProfileDeckProgress("sAME", 3, 9, 4, "en")
        )
        val input = tied + listOf(
            ProfileDeckProgress("Best", 4, 9, 8, ""),
            ProfileDeckProgress("First by title", 3, 5, 4, "de"),
            ProfileDeckProgress("First by studied", 3, 6, 5, "fr"),
            ProfileDeckProgress("Below the cutoff", 0, 7, 2, "es"),
            tied.first()
        )
        for (decks in listOf(emptyList(), tied.take(2), tied, tied.reversed(), input, input.reversed())) {
            val sorted = decks.sortedWith(compareByDescending<ProfileDeckProgress> { it.known }
                .thenByDescending { it.studied }
                .thenBy { it.title.lowercase() })
            val languages = sorted.filter { it.lang.isNotBlank() }.groupBy { it.lang }.map { (lang, rows) ->
                ProfileLanguageSummary(lang, rows.size, rows.sumOf { it.known }, rows.sumOf { it.studied })
            }.sortedWith(compareByDescending<ProfileLanguageSummary> { it.mature }
                .thenByDescending { it.studied }
                .thenBy { it.lang })
            assertEquals(sorted.take(4) to languages, summarizeProfileDecks(decks.asSequence()))
        }
    }

    @Test fun countsTargetsByIdentityAndKeepsUnknownSeparate() {
        val facts = studyEvidence(listOf(
            row(1, "dev-en"), row(2, "dev-en", previousNew = true),
            row(3, "dev-de", previousNew = null), row(4, "dev-de", rating = 1)
        ), 0, 10)
        assertEquals(2, facts.targets)
        assertEquals(4, facts.answers)
        assertEquals(2, facts.repeats)
        assertEquals(1, facts.recalled)
        assertEquals(1, facts.unclassified)
    }

    @Test fun recoveryRequiresTwoLaterRecallAnswersAfterLatestMiss() {
        assertTrue(studyEvidence(listOf(row(1, rating = 1), row(2)), 0, 10).recovered.isEmpty())
        val facts = studyEvidence(listOf(row(1, rating = 1), row(2), row(3, rating = 2)), 0, 10)
        assertEquals(2, facts.recovered.single().laterRecalls)
        assertTrue(studyEvidence(listOf(row(1, rating = 1), row(2), row(3), row(4, rating = 1)), 0, 10)
            .recovered.isEmpty())
    }

    @Test fun attentionNeedsRepeatedMissesAndLatestReviewMiss() {
        assertTrue(studyEvidence(listOf(row(1, rating = 1)), 0, 10).attention.isEmpty())
        assertEquals(1, studyEvidence(listOf(row(1, rating = 1), row(2, rating = 1)), 0, 10).attention.size)
        assertTrue(studyEvidence(listOf(row(1, rating = 1), row(2, rating = 1), row(3)), 0, 10).attention.isEmpty())
    }

    @Test fun firstContactsUnknownAndOtherQuestionLevelsCannotCreateRecovery() {
        val rows = listOf(row(1, rating = 1), row(2, previousNew = true), row(3, previousNew = null),
            row(4, level = 1), row(5, level = 2))
        assertTrue(studyEvidence(rows, 0, 10).recovered.isEmpty())
        assertTrue(studyEvidence(rows, 0, 10).attention.isEmpty())
    }

    @Test fun anUnknownStatusMissInterruptsTheRecoverySequence() {
        val rows = listOf(row(1, rating = 1), row(2), row(3, rating = 1, previousNew = null), row(4))
        assertTrue(studyEvidence(rows, 0, 10).recovered.isEmpty())
        assertTrue(studyEvidence(rows + row(5), 0, 10).recovered.isEmpty())
    }

    @Test fun boundsAndRetractionsAndInvalidRatingsAreNotAnswers() {
        val facts = studyEvidence(listOf(row(1, ts = 9), row(2, ts = 10), row(3, ts = 20),
            row(4, ts = 21), row(5, ts = 15, undoOf = 1), row(6, ts = 15, rating = 0)), 10, 20)
        assertEquals(2, facts.answers)
        assertTrue(studyEvidence(emptyList(), 10, 20).recovered.isEmpty())
    }

    @Test fun orderingIsDeterministicWhenAnswerTimesMatch() {
        val rows = listOf(row(3, ts = 5), row(1, ts = 5, rating = 1), row(2, ts = 5))
        assertEquals(studyEvidence(rows, 0, 10), studyEvidence(rows.reversed(), 0, 10))
        assertEquals(1, studyEvidence(rows, 0, 10).recovered.size)
    }

    @Test fun profileWindowsKeepIndependentRecoveryAndTheLocalOrderOfTiedAnswers() {
        val rows = listOf(
            row(1, "month-recovery", rating = 1, ts = 10),
            row(2, "month-recovery", ts = 20), row(3, "month-recovery", ts = 21),
            row(4, "week-recovery", rating = 1, ts = 20),
            row(5, "week-recovery", ts = 20), row(6, "week-recovery", ts = 22),
            row(7, "retired-level", rating = 1, ts = 20),
            row(8, "retired-level", ts = 20), row(9, "retired-level", ts = 20, level = 1),
            row(10, "older-only", ts = 19, previousNew = null),
            row(11, "future", ts = 31), row(12, "undo", ts = 30, undoOf = 1)
        ).reversed()
        val (week, month) = studyEvidenceForPeriods(rows, weekStart = 20, monthStart = 10, until = 30)
        assertEquals(studyEvidence(rows, 20, 30), week)
        assertEquals(studyEvidence(rows, 10, 30), month)
        assertEquals(listOf("week-recovery"), week.recovered.map { it.id })
        assertEquals(listOf("week-recovery", "month-recovery"), month.recovered.map { it.id })
        assertEquals(3, week.targets)
        assertEquals(4, month.targets)
        assertEquals(0, week.unclassified)
        assertEquals(1, month.unclassified)
    }

    @Test fun durationSummaryKeepsUpperMedianRoundingAndHistoricalCaps() {
        val durations = listOf(Long.MIN_VALUE, 0L, 499L, 1499L, 1500L, Long.MAX_VALUE)
        val rows = durations.mapIndexed { index, duration ->
            row(index.toLong()).copy(durationMs = duration)
        } + listOf(
            row(10, rating = 5).copy(durationMs = 120_000),
            row(11, undoOf = 1).copy(durationMs = 120_000)
        )
        assertEquals(StudyDurationSummary(2, 2), studyDurationSummary(rows))
        assertEquals(StudyDurationSummary(0, 0), studyDurationSummary(rows.take(2)))
        assertEquals(StudyDurationSummary(0, 1), studyDurationSummary(rows.take(5)))
        assertEquals(StudyDurationSummary(2, 120), studyDurationSummary(listOf(rows[5])))
    }

    @Test fun studyDaysUseLocalFourAmIncludingDstAndBeforeBoundary() {
        val zone = ZoneId.of("Europe/Berlin")
        assertEquals(Instant.parse("2026-03-23T03:00:00Z").toEpochMilli(),
            studyWindowStart(Instant.parse("2026-03-29T12:00:00Z").toEpochMilli(), 7, zone, 4))
        assertEquals(Instant.parse("2026-10-19T02:00:00Z").toEpochMilli(),
            studyWindowStart(Instant.parse("2026-10-25T12:00:00Z").toEpochMilli(), 7, zone, 4))
        assertEquals(Instant.parse("2026-10-11T04:00:00Z").toEpochMilli(),
            studyWindowStart(Instant.parse("2026-10-12T03:59:00Z").toEpochMilli(), 1, ZoneId.of("UTC"), 4))
    }
}
