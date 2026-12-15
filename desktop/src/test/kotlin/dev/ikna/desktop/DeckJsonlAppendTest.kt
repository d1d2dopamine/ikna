package dev.ikna.desktop

import dev.ikna.data.db.CardEntity
import dev.ikna.data.db.IknaDatabase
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

class DeckJsonlAppendTest {
    @Test
    fun mixingJsonlAndTextPreservesTheCardThatOwnsExistingProgress() = fixture { db, decks ->
        val dao = db.chunkDao()
        val first = decks.importText(
            "starter.txt", "walk | I walk home. | go on foot\nread | I read at home. | read books",
            "Deck", lang = "en"
        )
        val packId = first.packId
        val before = dao.chunksForPack(packId)
        val learned = before[1]
        val now = 1_000L
        val schedule = CardEntity(learned.id, 0, 3.0, 5.0, 30_000, now, 0, reps = 1, isNew = false)
        db.cardDao().upsert(schedule)
        db.reviewDao().insert(ReviewEntity(
            chunkId = learned.id, level = 0, ts = now, rating = 3, elapsedDays = 1.0,
            stabilityBefore = 1.0, stabilityAfter = 3.0, difficultyBefore = 5.0,
            difficultyAfter = 5.0, durationMs = 800, wasAmnesty = false
        ))
        val journal = db.reviewDao().all()
        val installed = requireNotNull(dao.pack(packId)).installedAt
        val jsonId = "$packId-0004"
        val json = decks.importText("part.jsonl", row(jsonId, "listen"), "Same deck", appendTo = packId)
        val countAfterJsonl = dao.pack(packId)?.chunkCount
        val pasted = decks.importText("part.txt", "write | I write at home. | use a pen", "Same deck", appendTo = packId)

        assertEquals(1, json.installed)
        assertEquals(1, pasted.installed)
        assertEquals(learned, dao.chunk(learned.id))
        assertEquals(3, countAfterJsonl)
        assertEquals(4, dao.pack(packId)?.chunkCount)
        assertEquals(installed, dao.pack(packId)?.installedAt)
        assertEquals("listen", dao.chunk(jsonId)?.text)
        val added = dao.chunksForPack(packId).single { it.text == "write" }
        assertEquals("$packId-0005", added.id)
        assertNull(db.cardDao().card(added.id, 0))
        assertEquals(schedule, db.cardDao().card(learned.id, 0))
        assertEquals(journal, db.reviewDao().all())
    }

    @Test
    fun appendSkipsExistingIdsInThisAndOtherDecksAndDoesNotRewriteOnRetry() = fixture { db, decks ->
        val dao = db.chunkDao()
        val a = decks.importText("a.txt", "walk | I walk home. | go on foot", "Deck A", lang = "en").packId
        val b = decks.importText("b.txt", "read | I read books. | read", "Deck B", lang = "en").packId
        val aCard = dao.chunksForPack(a).single()
        val bCard = dao.chunksForPack(b).single()
        val text = listOf(
            row(aCard.id, "replace-this"),
            row(bCard.id, "replace-other"),
            row("new-unclaimed-id", "listen"),
            row("new-unclaimed-id", "duplicate"),
            "invalid"
        ).joinToString("\n")
        val report = decks.importText("part.jsonl", text, "Deck A", appendTo = a)
        assertEquals(1, report.installed)
        assertEquals(4, report.skipped)
        assertEquals(aCard, dao.chunk(aCard.id))
        assertEquals(bCard, dao.chunk(bCard.id))
        assertEquals("listen", dao.chunk("new-unclaimed-id")?.text)
        assertEquals(1, dao.pack(b)?.chunkCount)
        val beforeRetry = dao.pack(a)
        val retry = decks.importText("part.jsonl", text, "Deck A", appendTo = a)
        assertEquals(0, retry.installed)
        assertEquals(5, retry.skipped)
        assertEquals(beforeRetry, dao.pack(a))
        assertEquals(2, dao.pack(a)?.chunkCount)
    }

    private fun fixture(block: suspend (IknaDatabase, DeckRepository) -> Unit) = runBlocking {
        val home = Files.createTempDirectory("ikna-jsonl-append-").toFile()
        val db = openIknaDatabase(home.resolve("profile.db"))
        try {
            block(db, DeckRepository(db, PackLoader(ClasspathAssets, db.chunkDao())))
        } finally {
            db.close()
            home.deleteRecursively()
        }
        Unit
    }

    private fun row(id: String, text: String): String =
        """{"id":"$id","text":"$text","context":"$text","translation":"meaning","targetStart":0,"targetEnd":${text.length},"freqRank":1,"tokens":[]}"""
}
