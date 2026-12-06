package dev.ikna.desktop

import dev.ikna.data.dev.DEVELOPER_DATABASE_FILE
import dev.ikna.data.dev.DeveloperScenario
import dev.ikna.data.dev.IknaDataProfile
import dev.ikna.data.db.CardEntity
import dev.ikna.data.db.ChunkEntity
import dev.ikna.data.db.DailyPlanEntity
import dev.ikna.data.db.PackChunkEntity
import dev.ikna.data.db.PackEntity
import dev.ikna.domain.fsrs.Rating
import dev.ikna.domain.session.SessionBuilder
import dev.ikna.domain.session.BrowsePolicy
import dev.ikna.domain.session.BrowseUnavailableReason
import dev.ikna.domain.governor.GovernorConfig
import java.nio.file.Files
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeveloperSandboxIntegrationTest {
    @Test
    fun `empty scenario remains empty after installation and cannot alter the real profile`() = runBlocking {
        val home = Files.createTempDirectory("ikna-empty-dev").toFile()
        val real = DesktopContainer(home, IknaDataProfile.REAL)
        val developer = DesktopContainer(home, IknaDataProfile.DEVELOPER)
        try {
            real.install()
            val realDecks = real.deckRepository.decks()
            val realHistory = real.db.reviewDao().total()
            val realSettings = real.settings.current()
            developer.requestDeveloperScenario(DeveloperScenario.EMPTY)
            // install performs a queued seed before the UI can start repository work.
            developer.install()
            assertTrue(developer.deckRepository.decks().isEmpty())
            assertEquals(0, developer.db.reviewDao().total())
            assertTrue(developer.db.cardDao().all().isEmpty())
            assertEquals(realDecks, real.deckRepository.decks())
            assertEquals(realHistory, real.db.reviewDao().total())
            assertEquals(realSettings, real.settings.current())
            assertFalse(home.resolve(dev.ikna.data.dev.DEVELOPER_SCENARIO_REQUEST_FILE).exists())
            developer.requestDataProfile(IknaDataProfile.REAL)
            assertEquals(IknaDataProfile.REAL, developer.profileStore.current())
            assertTrue(developer.isDeveloperMode) // Existing graph cannot silently change its database.
        } finally {
            real.db.close()
            developer.db.close()
            home.deleteRecursively()
        }
    }

    @Test
    fun `developer seed uses its own real room database and creates mature history`() = runBlocking {
        val home = Files.createTempDirectory("ikna-developer-sandbox").toFile()
        val container = DesktopContainer(home, IknaDataProfile.DEVELOPER)
        try {
            val sandbox = requireNotNull(container.developerSandbox)
            val summary = sandbox.seed(DeveloperScenario.MATURE_HISTORY, now = 1_800_000_000_000L)

            assertEquals(DeveloperScenario.MATURE_HISTORY, summary.scenario)
            assertTrue(summary.reviewCount > 0)
            assertTrue(summary.cardCount > 0)
            assertTrue(summary.historyDays >= 20)
            assertTrue(home.resolve(DEVELOPER_DATABASE_FILE).isFile)
            assertFalse(home.resolve("ikna.db").exists())

            val settings = container.settings.current()
            assertTrue(settings.onboardingDone)
            assertFalse(settings.reminderEnabled)
            assertFalse(settings.autoExport)
            assertEquals(DeveloperScenario.MATURE_HISTORY.id, settings.developerScenario)
            assertEquals(summary.reviewCount, container.db.reviewDao().total())
        } finally {
            container.db.close()
            home.deleteRecursively()
        }
    }
    @Test
    fun `developer profile forces browse past late night and unfinished-plan gates`() = runBlocking {
        val home = Files.createTempDirectory("ikna-developer-forced-browse").toFile()
        val container = DesktopContainer(home, IknaDataProfile.DEVELOPER)
        val now = LocalDateTime.of(2026, 9, 23, 23, 30)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        try {
            requireNotNull(container.developerSandbox)
                .seed(DeveloperScenario.EARLY_HISTORY, now = now)

            val availability = requireNotNull(
                container.learningRepository
                    .browseDeckAvailability(listOf("developer-reading"), now)["developer-reading"]
            )
            assertTrue(availability.available)
            assertTrue(availability.forcedByDeveloper)
            assertTrue(
                availability.blockers.contains(dev.ikna.domain.session.BrowseUnavailableReason.LATE_NIGHT) ||
                    availability.blockers.contains(dev.ikna.domain.session.BrowseUnavailableReason.PLAN_NOT_COMPLETE)
            )
            assertTrue(availability.remaining > 0)
        } finally {
            container.db.close()
            home.deleteRecursively()
        }
    }

    @Test
    fun `developer browse skips hidden targets before its cap and records only exposure`() = runBlocking {
        val home = Files.createTempDirectory("ikna-developer-browse-scan").toFile()
        val container = DesktopContainer(home, IknaDataProfile.DEVELOPER)
        val now = LocalDateTime.of(2026, 9, 23, 23, 30)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        try {
            val deck = "browse-scan"
            val ids = List(BrowsePolicy.CANDIDATE_SCAN_LIMIT + 2) { "target-" + it.toString().padStart(3, '0') }
            val chunks = container.db.chunkDao()
            chunks.upsertPack(PackEntity(deck, 1, "en", ids.size, now))
            chunks.insertChunksIgnore(ids.mapIndexed { index, id ->
                ChunkEntity(id, deck, "en", id, "Example $id", id, 0, id.length, index)
            })
            chunks.upsertPackChunks(ids.mapIndexed { index, id -> PackChunkEntity(deck, id, index / 2) }.reversed())
            container.db.cardDao().upsertAll(ids.map { id ->
                CardEntity(id, 0, 3.0, 5.0, now, now - 1, now - 1, reps = 1, isNew = false)
            })
            val repository = container.learningRepository
            val day = repository.dayKey(now)
            container.db.planDao().upsert(DailyPlanEntity(day, "", 0, 40, 0, 0, "OK", 0, now))
            repository.suppressedChunks = { setOf(ids.first()) }
            val availability = requireNotNull(repository.browseDeckAvailability(listOf(deck), now)[deck])
            assertTrue(availability.forcedByDeveloper)
            val feed = repository.startBrowse(deck, now)
            assertEquals(ids.drop(1).take(BrowsePolicy.CANDIDATE_SCAN_LIMIT), feed.cards.map { it.chunk.id })
            assertEquals(0, container.db.browseDao().countAll())
            assertTrue(repository.recordBrowse(feed.cards.first(), deck, now))
            assertFalse(repository.recordBrowse(feed.cards.first(), deck, now))
            assertEquals(1, container.db.browseDao().countAll())
            assertEquals(0, container.db.reviewDao().total())
        } finally {
            container.db.close()
            home.deleteRecursively()
        }
    }

    @Test
    fun `browse ready scenario passes the production browse policy without an override`() = runBlocking {
        val home = Files.createTempDirectory("ikna-developer-browse").toFile()
        val container = DesktopContainer(home, IknaDataProfile.DEVELOPER)
        val now = LocalDateTime.of(2026, 9, 23, 12, 0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        try {
            requireNotNull(container.developerSandbox)
                .seed(DeveloperScenario.BROWSE_READY, now = now)

            val availability = requireNotNull(
                container.learningRepository
                    .browseDeckAvailability(listOf("developer-reading"), now)["developer-reading"]
            )
            assertTrue(availability.available)
            assertFalse(availability.forcedByDeveloper)
            assertTrue(availability.blockers.isEmpty())
            assertTrue(availability.remaining > 0)
        } finally {
            container.db.close()
            home.deleteRecursively()
        }
    }

    @Test
    fun `product limits switch restores real browse gates and can be turned off again`() = runBlocking {
        val home = Files.createTempDirectory("ikna-developer-limits").toFile()
        val container = DesktopContainer(home, IknaDataProfile.DEVELOPER)
        val now = LocalDateTime.of(2026, 9, 23, 23, 30)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        try {
            requireNotNull(container.developerSandbox).seed(DeveloperScenario.EARLY_HISTORY, now)
            val tools = requireNotNull(container.developerTools)
            tools.applyProductLimits(true)
            val normal = requireNotNull(container.learningRepository
                .browseDeckAvailability(listOf("developer-reading"), now)["developer-reading"])
            assertFalse(normal.available)
            assertFalse(normal.forcedByDeveloper)
            assertTrue(normal.blockers.isNotEmpty())
            tools.applyProductLimits(false)
            val forced = requireNotNull(container.learningRepository
                .browseDeckAvailability(listOf("developer-reading"), now)["developer-reading"])
            assertTrue(forced.available)
            assertTrue(forced.forcedByDeveloper)
            // The normal pool requires familiar, future-due cards. DEV can
            // read existing schedules instead, so NO_CANDIDATES may disappear.
            // Product-policy blockers must still be retained exactly.
            assertEquals(normal.blockers.filterNot { it == BrowseUnavailableReason.NO_CANDIDATES }, forced.blockers)
            assertTrue(forced.blockers.contains(BrowseUnavailableReason.LATE_NIGHT))
            val missing = requireNotNull(container.learningRepository
                .browseDeckAvailability(listOf("missing-deck"), now)["missing-deck"])
            assertFalse("DEV must not fabricate content for a missing deck", missing.available)
            assertFalse(missing.forcedByDeveloper)
            assertTrue(missing.blockers.contains(BrowseUnavailableReason.NO_CANDIDATES))
        } finally {
            container.db.close()
            home.deleteRecursively()
        }
    }

    @Test
    fun `diagnostics refresh cannot create a plan or change history and preferences`() = runBlocking {
        val home = Files.createTempDirectory("ikna-developer-inspection").toFile()
        val container = DesktopContainer(home, IknaDataProfile.DEVELOPER)
        val now = 1_800_000_000_000L
        try {
            requireNotNull(container.developerSandbox).seed(DeveloperScenario.MATURE_HISTORY, now)
            val day = container.learningRepository.ensureDailyPlan(now).day
            container.db.planDao().clear()
            val history = container.db.reviewDao().total()
            val cards = container.db.cardDao().all()
            val preferences = container.settings.current()
            val first = container.learningRepository.developerDiagnostics(now)
            val second = container.learningRepository.developerDiagnostics(now)
            assertEquals(first, second)
            assertEquals(null, first.planReason)
            assertEquals(0, first.planSize)
            assertEquals(history, container.db.reviewDao().total())
            assertEquals(cards, container.db.cardDao().all())
            assertEquals(preferences, container.settings.current())
            assertEquals(null, container.db.planDao().plan(day))
        } finally {
            container.db.close()
            home.deleteRecursively()
        }
    }

    @Test
    fun `retired modes survive storage but not materialization or daily plans`() = runBlocking {
        val home = Files.createTempDirectory("ikna-classic-history").toFile()
        val container = DesktopContainer(home, IknaDataProfile.DEVELOPER)
        val now = 1_800_000_000_000L
        try {
            requireNotNull(container.developerSandbox).seed(DeveloperScenario.MATURE_HISTORY, now)
            val dao = container.db.cardDao()
            val classic = dao.all().first()
            val retired = listOf(classic.copy(level = 1), classic.copy(level = 2))
            dao.upsertAll(retired)
            val keys = listOf(classic.key) + retired.map { it.key }
            val builder = SessionBuilder(dao, container.db.chunkDao(), GovernorConfig())
            assertEquals(listOf(classic.key), builder.materialize(keys).map { it.card.key })
            val day = requireNotNull(container.learningRepository.ensureDailyPlan(now)).day
            val mixed = DailyPlanEntity(day, keys.joinToString(","), 3, 40, 5, 0, "OK", 1, now)
            container.db.planDao().upsert(mixed)
            val history = container.db.reviewDao().total()
            val active = container.learningRepository.ensureDailyPlan(now)
            assertEquals(listOf(classic.key), active.ids)
            assertEquals(mixed.capacity, active.capacity)
            assertEquals(mixed.allowedNew, active.allowedNew)
            assertEquals(0, active.extraRequested)
            assertEquals(history, container.db.reviewDao().total())
            assertEquals(retired[0], dao.card(classic.chunkId, 1))
            assertEquals(retired[1], dao.card(classic.chunkId, 2))
        } finally {
            container.db.close()
            home.deleteRecursively()
        }
    }

    @Test
    fun `classic answer keeps scheduling and delayed undo without creating another mode`() = runBlocking {
        val home = Files.createTempDirectory("ikna-classic-answer").toFile()
        val container = DesktopContainer(home, IknaDataProfile.DEVELOPER)
        val now = 1_800_000_000_000L
        try {
            requireNotNull(container.developerSandbox).seed(DeveloperScenario.MATURE_HISTORY, now)
            val plan = container.learningRepository.ensureDailyPlan(now)
            // A mature card with ample allowance used to trigger promotion.
            container.db.planDao().upsert(plan.copy(allowedNew = 100))
            container.db.statsDao().day(plan.day)?.let { stat ->
                container.db.statsDao().upsert(stat.copy(newIntroduced = 0))
            }
            val dao = container.db.cardDao()
            val before = dao.all().first().copy(stability = 100.0, reps = 30, isNew = false)
            dao.upsert(before)
            val card = SessionBuilder(dao, container.db.chunkDao(), GovernorConfig())
                .materialize(listOf(before.key)).single()
            val history = container.db.reviewDao().total()
            val rawRows = container.db.reviewDao().observeOptimizerChanges().first()
            container.learningRepository.answer(card, Rating.GOOD, 4200L, now)
            assertEquals(history + 1, container.db.reviewDao().total())
            assertEquals(before.reps + 1, requireNotNull(dao.card(before.chunkId, 0)).reps)
            assertEquals(null, dao.card(before.chunkId, 1))
            assertEquals(null, dao.card(before.chunkId, 2))
            // The visible Undo action now survives pauses longer than the old six seconds.
            assertTrue(container.learningRepository.undoLast(now + 60_000L) != null)
            assertEquals(before, dao.card(before.chunkId, 0))
            // total() counts non-retracted answers; undo restores that count.
            // The raw journal still appends both the answer and its retraction.
            assertEquals(history, container.db.reviewDao().total())
            assertEquals(rawRows + 2L, container.db.reviewDao().observeOptimizerChanges().first())
        } finally {
            container.db.close()
            home.deleteRecursively()
        }
    }

    @Test
    fun `DEV can reopen scheduled cards without changing a completed daily obligation`() = runBlocking {
        val home = Files.createTempDirectory("ikna-developer-card-access").toFile()
        val container = DesktopContainer(home, IknaDataProfile.DEVELOPER)
        val now = 1_800_000_000_000L
        try {
            requireNotNull(container.developerSandbox).seed(DeveloperScenario.MATURE_HISTORY, now)
            val plan = container.learningRepository.ensureDailyPlan(now)
                .copy(plannedIds = "", plannedTotal = 0, extraRequested = 0)
            container.db.planDao().upsert(plan)
            val history = container.db.reviewDao().total()
            val forced = container.learningRepository.buildSession(now = now)
            assertTrue(forced.forcedByDeveloper)
            assertTrue(forced.cards.isNotEmpty())
            assertTrue(forced.cards.all { it.card.level == 0 })
            assertEquals(plan, container.db.planDao().plan(plan.day))
            assertEquals(history, container.db.reviewDao().total())
            requireNotNull(container.developerTools).applyProductLimits(true)
            val normal = container.learningRepository.buildSession(now = now)
            assertFalse(normal.forcedByDeveloper)
            assertTrue(normal.cards.isEmpty())
            assertEquals(plan, container.db.planDao().plan(plan.day))
        } finally {
            container.db.close()
            home.deleteRecursively()
        }
    }

    @Test
    fun `showcase onboarding opens in English default palette and lands in realistic European profile`() = runBlocking {
        val home = Files.createTempDirectory("ikna-developer-showcase").toFile()
        val container = DesktopContainer(home, IknaDataProfile.DEVELOPER)
        try {
            container.requestDeveloperScenario(DeveloperScenario.SHOWCASE_ONBOARDING)
            container.install()

            val settings = container.settings.current()
            assertFalse(settings.onboardingDone)
            assertEquals("en", settings.language)
            assertEquals(dev.ikna.data.prefs.DEFAULT_PALETTE_ID, settings.paletteId)
            assertEquals(dev.ikna.data.prefs.ThemeMode.DARK, settings.theme)
            assertEquals(dev.ikna.data.prefs.IknaAppearanceVariant.ROUNDED, settings.appearanceVariant)
            assertTrue(settings.profileName.isNotBlank())
            assertTrue(settings.profileBio.isNotBlank())

            val decksBefore = container.deckRepository.decks()
            assertEquals(setOf("de", "es", "fr", "it"), decksBefore.map { it.lang }.toSet())
            assertFalse(decksBefore.any { it.id == "catalog-en-ru-beginner" })

            val stats = container.db.statsDao().lastDays(365)
            assertTrue("Expected multi-month organic history, got ${stats.size} days", stats.size >= 55)
            assertTrue(
                "Expected varied daily review counts rather than flat uniform rows",
                stats.map { it.reviewsDone }.toSet().size >= 6
            )
            val cards = container.db.cardDao().all()
            assertTrue("Expected mature cards in showcase profile", cards.any { it.stability >= 21.0 })

            container.completeOnboarding()
            assertTrue(container.settings.current().onboardingDone)
            assertTrue(container.settings.current().developerApplyProductLimits)
            val decksAfter = container.deckRepository.decks()
            assertFalse(decksAfter.any { it.id == "catalog-en-ru-beginner" })
            val overview = container.learningRepository.todayOverview()
            for (deck in decksAfter) {
                assertTrue(
                    "Expected due cards ready in showcase deck ${deck.title}",
                    (overview.first[deck.id] ?: 0) > 0
                )
            }
            val session = container.learningRepository.buildSession()
            assertTrue("Expected immediate study cards after finishing showcase onboarding", session.cards.isNotEmpty())
        } finally {
            container.db.close()
            home.deleteRecursively()
        }
    }

    @Test
    fun `developer time shift and showcase look mutate only the isolated sandbox`() = runBlocking {
        val home = Files.createTempDirectory("ikna-developer-tools-shift").toFile()
        val container = DesktopContainer(home, IknaDataProfile.DEVELOPER)
        val now = 1_800_000_000_000L
        try {
            requireNotNull(container.developerSandbox).seed(DeveloperScenario.MATURE_HISTORY, now)
            val tools = requireNotNull(container.developerTools)
            container.settings.setLanguage("ru")
            container.settings.setPalette("moss")
            tools.applyShowcaseLook()
            val look = container.settings.current()
            assertEquals("en", look.language)
            assertEquals(dev.ikna.data.prefs.DEFAULT_PALETTE_ID, look.paletteId)

            val beforeDue = container.db.cardDao().all().minOf { it.dueAt }
            val beforeLastReview = requireNotNull(container.db.reviewDao().lastReviewTs())
            val beforeLatestDay = container.db.statsDao().lastDays(1).single().day

            tools.shiftSandboxDays(7)

            val afterDue = container.db.cardDao().all().minOf { it.dueAt }
            val afterLastReview = requireNotNull(container.db.reviewDao().lastReviewTs())
            val afterLatestDay = container.db.statsDao().lastDays(1).single().day
            val sevenDaysMs = 7L * dev.ikna.domain.fsrs.DAY_MS
            assertEquals(beforeDue - sevenDaysMs, afterDue)
            assertEquals(beforeLastReview - sevenDaysMs, afterLastReview)
            assertEquals(
                java.time.LocalDate.parse(beforeLatestDay).minusDays(7).toString(),
                afterLatestDay
            )
            assertEquals(null, container.db.planDao().latest())
        } finally {
            container.db.close()
            home.deleteRecursively()
        }
    }

}
