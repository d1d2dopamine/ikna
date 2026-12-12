package dev.ikna.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.IOException
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking

class CatalogueStartSeedTest {
    @Test
    fun concurrentStartsAndReopenShareOneSeedPerLocalSlot() = runBlocking {
        val dir = Files.createTempDirectory("ikna-seed-").toFile()
        val file = dir.resolve("settings.preferences_pb")
        suspend fun readBoth(): List<Long> {
            val job = SupervisorJob()
            try {
                val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO)) { file }
                val seeds = coroutineScope {
                    List(16) { async { assertNotNull(store.catalogueStartSeed("slot-a.db")) } }.awaitAll()
                }
                val a = seeds.distinct().single()
                val b = assertNotNull(store.catalogueStartSeed("slot-b.db"))
                // Check distinct storage keys, not a probabilistic inequality.
                assertEquals(2, store.data.first().asMap().size)
                return listOf(a, b)
            } finally {
                job.cancelAndJoin()
            }
        }
        try {
            assertEquals(readBoth(), readBoth())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun unavailableStorageFallsBackButCancellationPropagates() = runBlocking {
        fun failed(error: Throwable) = object : DataStore<Preferences> {
            override val data = flow<Preferences> { throw error }
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                error("No write after a failed read")
        }
        assertNull(failed(IOException()).catalogueStartSeed("profile"))
        assertFailsWith<CancellationException> {
            failed(CancellationException()).catalogueStartSeed("profile")
        }
        Unit
    }
}
