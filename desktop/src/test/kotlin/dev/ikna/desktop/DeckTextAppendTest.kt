package dev.ikna.desktop

import dev.ikna.data.db.CardEntity
import dev.ikna.data.db.ReviewEntity
import dev.ikna.data.db.openIknaDatabase
import dev.ikna.data.pack.PackLoader
import dev.ikna.data.repo.DeckRepository
import dev.ikna.platform.ClasspathAssets
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeckTextAppendTest {
    @Test
    fun appendSkipsCaseOnlyDuplicatesWithoutSplittingReviewHistory() = checkAppend(staged = false)

    @Test
    fun stagedAppendUsesTheSameDuplicateRule() = checkAppend(staged = true)

    private fun checkAppend(staged: Boolean) = runBlocking {
        val home = Files.createTempDirectory("ikna-text-append-").toFile()
        val db = openIknaDatabase(home.resolve("profile.db"))
        try {
            val dao = db.chunkDao()
            val decks = DeckRepository(db, PackLoader(ClasspathAssets, dao))
            val initial = decks.importText(
                "starter.txt", "Hang on | Hang on a second. | Wait a moment.",
                "Starter", lang = "en"
            )
            val deckId = initial.packId
            val studied = dao.chunksForPack(deckId).single()
            val initialPack = requireNotNull(dao.pack(deckId))
            val now = initialPack.installedAt + 1
            val originalSchedule = CardEntity(
                chunkId = studied.id, level = 0, stability = 2.0, difficulty = 5.0,
                dueAt = now + 86_400_000, lastReviewAt = now, introducedAt = now, reps = 1, isNew = false
            )
            db.cardDao().upsert(originalSchedule)
            db.reviewDao().insert(ReviewEntity(
                chunkId = studied.id, level = 0, ts = now, rating = 3, elapsedDays = 0.0,
                stabilityBefore = 1.0, stabilityAfter = 2.0, difficultyBefore = 5.0,
                difficultyAfter = 5.0, durationMs = 900, wasAmnesty = false
            ))
            val originalJournal = db.reviewDao().all()
            val header = if (staged) "# Ikna MCP v1: starter\n" else ""
            val batch = header + """
                hang on | Please hang on. | Stay here.
                tired | I am tired today. | Worn out.
            """.trimIndent()
            val report = decks.importText("next.txt", batch, "Starter", appendTo = deckId)

            assertEquals(1, report.installed)
            assertEquals(1, report.skipped)
            assertEquals(staged, report.stagedAiImport)
            val added = dao.chunksForPack(deckId).single { it.id != studied.id }
            assertEquals("tired", added.text)
            assertEquals(deckId + "-0002", added.id)
            assertEquals(studied, dao.chunk(studied.id))
            assertEquals(originalSchedule, db.cardDao().card(studied.id, 0))
            assertNull(db.cardDao().card(added.id, 0))
            assertEquals(originalJournal, db.reviewDao().all())
            val beforeRetry = requireNotNull(dao.pack(deckId))
            assertEquals(2, beforeRetry.chunkCount)
            assertEquals(initialPack.installedAt, beforeRetry.installedAt)
            assertEquals(initialPack.lang, beforeRetry.lang)
            assertEquals(initialPack.title, beforeRetry.title)

            val retry = decks.importText("next.txt", batch, "Starter", appendTo = deckId)
            assertEquals(0, retry.installed)
            assertEquals(2, retry.skipped)
            assertEquals(beforeRetry, dao.pack(deckId))
            assertEquals(originalJournal, db.reviewDao().all())
        } finally {
            db.close()
            home.deleteRecursively()
        }
        Unit
    }
}
