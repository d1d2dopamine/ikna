package dev.ikna.desktop

import dev.ikna.data.db.CardEntity
import dev.ikna.data.db.ChunkEntity
import dev.ikna.data.db.PackChunkEntity
import dev.ikna.data.db.PackEntity
import dev.ikna.data.db.openIknaDatabase
import dev.ikna.data.pack.PackLoader
import dev.ikna.data.repo.DeckRepository
import dev.ikna.data.repo.DeckSummary
import dev.ikna.platform.ClasspathAssets
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeckListIntegrationTest {
    @Test
    fun `deck list preserves order and counts shared targets per installation`() = runBlocking {
        val home = Files.createTempDirectory("ikna-deck-list-").toFile()
        val database = openIknaDatabase(home.resolve("profile.db"))
        try {
            val dao = database.chunkDao()
            val repo = DeckRepository(database, PackLoader(ClasspathAssets, dao))
            assertTrue(repo.decks().isEmpty())
            assertTrue(repo.sessionDecks().isEmpty())
            assertTrue(repo.installedDeckIds().isEmpty())
            dao.upsertPack(PackEntity("z-early", 1, "en", 9, 100))
            dao.upsertPack(PackEntity("a-empty", 1, "pl", 9, 100, title = "Empty", isActive = false))
            dao.upsertPack(PackEntity("later", 1, "en", 9, 200))
            val ids = listOf("shared", "retired-only", "unseen", "known-without-review")
            dao.insertChunksIgnore(ids.mapIndexed { i, id ->
                ChunkEntity(id, "z-early", "en", "", "", "", 0, 0, i)
            })
            dao.upsertPackChunks(ids.flatMapIndexed { i, id ->
                listOf(PackChunkEntity("z-early", id, i), PackChunkEntity("later", id, i))
            })
            database.cardDao().upsertAll(listOf(
                CardEntity("shared", 0, 21.0, 5.0, 300, 100, 0),
                CardEntity("shared", 1, 50.0, 5.0, 300, 199, 0),
                CardEntity("retired-only", 2, 50.0, 5.0, 300, 200, 0),
                CardEntity("known-without-review", 0, 22.0, 5.0, 300, null, 0)
            ))

            val baseline = dao.packs().map { pack ->
                DeckSummary(pack.id, pack.title ?: pack.id, pack.lang, dao.chunkCountFor(pack.id),
                    dao.introducedCountFor(pack.id, pack.installedAt), dao.knownCountFor(pack.id, 21.0),
                    pack.isActive, installedAt = pack.installedAt)
            }
            assertEquals(listOf("z-early", "a-empty", "later"), baseline.map { it.id })
            assertEquals(listOf(4, 0, 4), baseline.map { it.total })
            assertEquals(listOf(2, 0, 1), baseline.map { it.introduced })
            assertEquals(listOf(2, 0, 2), baseline.map { it.known })
            assertEquals(baseline, repo.decks())
            assertEquals(baseline.map { it.id }.toSet(), repo.installedDeckIds())

            val seals = repo.sessionDecks()
            assertEquals(baseline.map { it.id }.toSet(), seals.keys)
            for (summary in baseline) {
                val seal = seals.getValue(summary.id)
                assertEquals(summary.id, seal.id)
                assertEquals(summary.title, seal.title)
                assertEquals(summary.lang, seal.lang)
                assertEquals(summary.isActive, seal.isActive)
                assertEquals(summary.installedAt, seal.installedAt)
            }
            repo.rename("z-early", "Renamed")
            repo.setActive("z-early", false)
            repo.delete("later")
            val reopened = repo.sessionDecks()
            assertEquals(setOf("z-early", "a-empty"), reopened.keys)
            assertEquals("Renamed", reopened.getValue("z-early").title)
            assertEquals(false, reopened.getValue("z-early").isActive)
            assertEquals(setOf("z-early", "a-empty"), repo.installedDeckIds())
        } finally {
            database.close()
            home.deleteRecursively()
        }
    }
}
