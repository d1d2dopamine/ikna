package dev.ikna.desktop

import dev.ikna.data.db.CardEntity
import dev.ikna.data.db.ReviewEntity
import dev.ikna.data.db.openIknaDatabase
import dev.ikna.data.pack.PackLoader
import dev.ikna.data.pack.SeedFormat
import dev.ikna.data.repo.DeckRepository
import dev.ikna.platform.ClasspathAssets
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManualTextImportIdentityTest {
    @Test
    fun distinctImportsDoNotShareProgressAndExactRetryDoesNotWrite() = runBlocking {
        val home = Files.createTempDirectory("ikna-import-identity-").toFile()
        val db = openIknaDatabase(home.resolve("profile.db"))
        try {
            val dao = db.chunkDao()
            val decks = DeckRepository(db, PackLoader(ClasspathAssets, dao))
            val title = "Итальянский.txt"
            val original = "ciao | Io dico ciao. | Hello\narrivederci | Dico arrivederci. | Goodbye"
            val first = decks.importText(title, original, "Deck", lang = "it")
            val studied = dao.chunksForPack(first.packId).first { it.text == "ciao" }
            val pack = requireNotNull(dao.pack(first.packId))
            val now = pack.installedAt + 1
            val schedule = CardEntity(
                chunkId = studied.id, level = 0, stability = 2.0, difficulty = 5.0,
                dueAt = now + 86_400_000, lastReviewAt = now, introducedAt = now, reps = 1, isNew = false
            )
            db.cardDao().upsert(schedule)
            db.reviewDao().insert(ReviewEntity(
                chunkId = studied.id, level = 0, ts = now, rating = 3, elapsedDays = 0.0,
                stabilityBefore = 1.0, stabilityAfter = 2.0, difficultyBefore = 5.0,
                difficultyAfter = 5.0, durationMs = 900, wasAmnesty = false
            ))
            val journal = db.reviewDao().all()

            val japanese = decks.importText("Японский.txt", "neko | Kore wa neko desu. | Cat", "Deck", lang = "ja")
            val sameFilename = decks.importText(title, "cane | Vedo un cane. | Dog", "Deck", lang = "it")
            assertEquals(3, dao.packs().size)
            assertNotEquals(first.packId, japanese.packId)
            assertNotEquals(first.packId, sameFilename.packId)
            assertEquals(setOf("ciao", "arrivederci"), dao.chunksForPack(first.packId).map { it.text }.toSet())
            assertEquals("neko", dao.chunksForPack(japanese.packId).single().text)
            assertEquals("cane", dao.chunksForPack(sameFilename.packId).single().text)
            assertNull(db.cardDao().card(dao.chunksForPack(japanese.packId).single().id, 0))

            val retry = decks.importText(title, original.replace("\n", "\r\n"), "Deck", lang = "it")
            assertEquals(first.packId, retry.packId)
            assertTrue(retry.alreadyInstalled)
            assertEquals(0, retry.installed)
            assertEquals(pack, dao.pack(first.packId))
            assertEquals(studied, dao.chunk(studied.id))
            assertEquals(schedule, db.cardDao().card(studied.id, 0))
            assertEquals(journal, db.reviewDao().all())
        } finally {
            db.close()
            home.deleteRecursively()
        }
        Unit
    }

    @Test
    fun exactLegacyRetryKeepsItsIdWithoutRewritingIt() = runBlocking {
        val home = Files.createTempDirectory("ikna-import-legacy-").toFile()
        val db = openIknaDatabase(home.resolve("profile.db"))
        try {
            val dao = db.chunkDao()
            val loader = PackLoader(ClasspathAssets, dao)
            val text = "ciao | Io dico ciao. | Hello"
            loader.importChunks("user-pack", "Итальянский", "it", SeedFormat.chunks("user-pack", SeedFormat.parse(text).rows))
            val before = dao.pack("user-pack")
            val result = DeckRepository(db, loader).importText("Итальянский.txt", text, "Deck", lang = "it")
            assertEquals("user-pack", result.packId)
            assertTrue(result.alreadyInstalled)
            assertEquals(before, dao.pack("user-pack"))
            assertEquals(1, dao.packs().size)
        } finally {
            db.close()
            home.deleteRecursively()
        }
        Unit
    }
}
