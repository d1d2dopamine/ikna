package dev.ikna.ui.session

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.ikna.audio.Speaker
import dev.ikna.data.db.CardEntity
import dev.ikna.data.db.ChunkEntity
import dev.ikna.data.db.DailyPlanEntity
import dev.ikna.data.db.PackChunkEntity
import dev.ikna.data.db.PackEntity
import dev.ikna.data.db.openIknaDatabase
import dev.ikna.data.prefs.SettingsStore
import dev.ikna.data.repo.ComponentRepository
import dev.ikna.data.repo.LearningRepository
import dev.ikna.domain.fsrs.DAY_MS
import dev.ikna.domain.fsrs.Rating
import dev.ikna.domain.fsrs.Scheduler
import dev.ikna.domain.governor.ChunkSelector
import dev.ikna.domain.governor.GovernorConfig
import java.io.File
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Real Android lesson controller, preferences and Room. Only disposable synthetic data. */
@RunWith(AndroidJUnit4::class)
class SessionUndoRepeatTest {
    @Test fun undoSecondAnswerReopensThePromptWithoutAddingRequiredWork() = runBlocking {
        withLesson { f ->
            val first = f.rate("a", Rating.AGAIN)
            assertEquals("b", first.current?.chunk?.id)
            assertEquals("a", f.rate("b", Rating.GOOD).current?.chunk?.id)
            val finished = f.rate("a", Rating.GOOD)
            assertTrue(finished.finished)
            assertTrue(finished.undoVisible)
            val secondA = f.db.reviewDao().allAnswers().last()
            assertEquals(3L, f.db.reviewDao().rawCount())

            val undone = f.undo()
            assertEquals(4L, f.db.reviewDao().rawCount())
            assertEquals(listOf("a", "b"), f.db.reviewDao().allAnswers().map { it.chunkId })
            assertEquals(secondA.id, f.db.reviewDao().all().single { it.undoOf != null }.undoOf)
            assertEquals("a", undone.current?.chunk?.id)
            assertFalse(undone.finished)
            assertFalse(undone.revealed)
            assertEquals(0, undone.remaining)
            assertEquals(2, undone.sessionDone)
            assertEquals(2, undone.sessionTotal)
            assertEquals(2, undone.answeredToday)

            val corrected = f.rate("a", Rating.GOOD)
            assertTrue(corrected.finished)
            assertEquals(3, corrected.answeredToday)
            assertEquals(listOf("a", "b", "a"), f.db.reviewDao().allAnswers().map { it.chunkId })
            assertEquals(5L, f.db.reviewDao().rawCount())
        }
    }

    @Test fun undoFirstAnswerReturnsExactlyOneRequiredPrompt() = runBlocking {
        withLesson { f ->
            f.rate("a", Rating.AGAIN)
            val undone = f.undo()
            assertEquals(listOf("a", "b"), undone.queue.map { it.chunk.id })
            assertEquals(2, undone.remaining)
            assertEquals(0, undone.sessionDone)
            assertEquals(0, undone.answeredToday)
            assertEquals(2L, f.db.reviewDao().rawCount())
            assertTrue(f.db.reviewDao().allAnswers().isEmpty())
        }
    }

    @Test fun staleRepeatUndoDoesNotRetractAnInterveningAnswer() = runBlocking {
        withLesson { f ->
            f.rate("a", Rating.AGAIN)
            f.rate("b", Rating.GOOD)
            f.rate("a", Rating.GOOD)
            f.answerInOtherDeck()
            val untouched = f.undo()
            assertTrue(untouched.undoFailed)
            assertEquals(4L, f.db.reviewDao().rawCount())
            assertEquals(listOf("a", "b", "a", "c"), f.db.reviewDao().allAnswers().map { it.chunkId })
        }
    }

    private class Fixture {
        private val context = ApplicationProvider.getApplicationContext<Context>()
        private val name = "undo-repeat-${UUID.randomUUID()}"
        private val prefsFile = File(context.cacheDir, "$name.preferences_pb")
        private val prefsJob = SupervisorJob()
        private val viewModels = ViewModelStore()
        private val owner = object : ViewModelStoreOwner { override val viewModelStore = viewModels }
        val db = openIknaDatabase(context, "$name.db")
        private val config = GovernorConfig(dayStartHour = (LocalTime.now().hour + 12) % 24)
        private val learning = LearningRepository(db, db.cardDao(), db.chunkDao(), db.reviewDao(), db.statsDao(),
            db.governorDao(), db.planDao(), db.browseDao(),
            ComponentRepository(db.componentDao(), db.chunkDao(), db.reviewDao(), db),
            Scheduler(dayStartHour = config.dayStartHour), ChunkSelector(), config)
        private val prefs = SettingsStore(PreferenceDataStoreFactory.create(
            scope = CoroutineScope(prefsJob + Dispatchers.IO), produceFile = { prefsFile }))
        private lateinit var speaker: Speaker
        private lateinit var vm: SessionViewModel

        suspend fun seed() {
            val now = System.currentTimeMillis()
            val packs = mapOf("a" to "lesson", "b" to "lesson", "c" to "other")
            db.chunkDao().upsertPack(PackEntity("lesson", 1, "en", 2, now))
            db.chunkDao().upsertPack(PackEntity("other", 1, "en", 1, now))
            db.chunkDao().insertChunksIgnore(packs.map { (id, pack) ->
                ChunkEntity(id, pack, "en", id, id, id, 0, id.length, 1)
            })
            db.chunkDao().upsertPackChunks(packs.map { (id, pack) -> PackChunkEntity(pack, id, 1) })
            db.cardDao().upsertAll(packs.keys.map { id ->
                CardEntity(id, 0, 3.0, 5.0, now, now - DAY_MS, now - DAY_MS, reps = 8, isNew = false)
            })
            db.planDao().upsert(DailyPlanEntity(learning.dayKey(now), "a:0,b:0,c:0", 3, 3, 0, 0, "OK", 0, now))
            prefs.setSpeechEnabled(false)
            withContext(Dispatchers.Main) {
                speaker = Speaker(context)
                vm = ViewModelProvider(owner, SessionViewModel.factory(learning, prefs, speaker, "lesson"))[SessionViewModel::class.java]
            }
            idle()
        }

        suspend fun rate(expected: String, rating: Rating): SessionUiState {
            // Journal ordering is by timestamp. Keep separate taps on different milliseconds.
            delay(10)
            withContext(Dispatchers.Main) {
                assertEquals(expected, vm.state.value.current?.chunk?.id)
                vm.reveal()
                vm.rate(rating)
            }
            return idle()
        }

        suspend fun answerInOtherDeck() {
            delay(10)
            val card = learning.buildSession("other").cards.single()
            learning.answer(card, Rating.GOOD, 1000, System.currentTimeMillis())
        }

        suspend fun undo(): SessionUiState {
            withContext(Dispatchers.Main) { vm.undo() }
            return idle()
        }

        private suspend fun idle(): SessionUiState =
            withTimeout(10_000) { vm.state.first { !it.loading && !it.saving } }.also {
                assertFalse(it.loadFailed)
                assertFalse(it.sessionChanged)
            }

        suspend fun close() {
            withContext(Dispatchers.Main) {
                viewModels.clear()
                if (::speaker.isInitialized) speaker.shutdown()
            }
            prefsJob.cancelAndJoin()
            db.close()
            context.deleteDatabase("$name.db")
            prefsFile.delete()
        }
    }

    private suspend fun withLesson(test: suspend (Fixture) -> Unit) {
        val fixture = Fixture()
        try {
            fixture.seed()
            test(fixture)
        } finally {
            withContext(NonCancellable) { fixture.close() }
        }
    }
}
