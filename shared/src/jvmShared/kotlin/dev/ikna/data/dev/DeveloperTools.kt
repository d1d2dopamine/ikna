package dev.ikna.data.dev

import dev.ikna.data.db.IknaDatabase
import dev.ikna.data.db.inTransaction
import dev.ikna.data.prefs.DEFAULT_PALETTE_ID
import dev.ikna.data.prefs.DeckBackground
import dev.ikna.data.prefs.IknaAppearanceVariant
import dev.ikna.data.prefs.SettingsStore
import dev.ikna.data.prefs.ThemeMode
import dev.ikna.data.repo.LearningRepository
import dev.ikna.domain.fsrs.DAY_MS
import dev.ikna.domain.session.BrowseAvailability
import java.time.LocalDate

enum class DeveloperDestination { SESSION, BROWSE, STATS, CATALOG, SEARCH }
data class DeveloperDeck(val id: String, val title: String)
data class DeveloperDiagnostics(
    val capturedAt: Long,
    val planReason: String?, val governorReason: String,
    val allowedNew: Int, val capacity: Int, val pending: Int, val planSize: Int,
    val due: Int, val backlog: Int, val reviewRows: Int, val retiredCards: Int,
    val overrideEnabled: Boolean, val decks: List<DeveloperDeck>
)

/** All operations are backed by the same settings/repository as normal features. */
class DeveloperTools(
    private val profile: IknaDataProfile,
    private val learning: LearningRepository,
    private val settings: SettingsStore,
    private val db: IknaDatabase,
    private val onSandboxMutated: () -> Unit = {}
) {
    init { require(profile == IknaDataProfile.DEVELOPER) }

    suspend fun snapshot(): DeveloperDiagnostics = learning.developerDiagnostics()

    suspend fun applyProductLimits(on: Boolean) = settings.setDeveloperApplyProductLimits(on)

    /** Explicit feature check: the normal Browse path may create today's plan/settle credits. */
    suspend fun checkBrowse(deckId: String): BrowseAvailability =
        requireNotNull(learning.browseDeckAvailability(listOf(deckId))[deckId])

    /** Resets DEV appearance to English + default palette immediately without restarting. */
    suspend fun applyShowcaseLook() {
        require(profile == IknaDataProfile.DEVELOPER)
        settings.setLanguage("en")
        settings.setPalette(DEFAULT_PALETTE_ID)
        settings.setTheme(ThemeMode.DARK)
        settings.setAppearanceVariant(IknaAppearanceVariant.ROUNDED)
        settings.setDeckBackground(DeckBackground.TONAL)
    }

    /**
     * Simulates [days] elapsing inside the isolated DEV database without touching OS clocks.
     * Shifts card due/review timestamps, review timestamps, and daily stats backward by [days],
     * clears today's cached plan and browse credits so the governor recomputes naturally.
     */
    suspend fun shiftSandboxDays(days: Int) {
        require(profile == IknaDataProfile.DEVELOPER)
        require(days in 1..90) { "Shift must be between 1 and 90 days" }
        val deltaMs = days.toLong() * DAY_MS
        learning.withJournalWriteLock {
            db.inTransaction {
                val shiftedCards = db.cardDao().all().map { card ->
                    card.copy(
                        dueAt = (card.dueAt - deltaMs).coerceAtLeast(1L),
                        lastReviewAt = card.lastReviewAt?.let { (it - deltaMs).coerceAtLeast(1L) },
                        introducedAt = if (card.introducedAt > 0L) (card.introducedAt - deltaMs).coerceAtLeast(1L) else 0L
                    )
                }
                if (shiftedCards.isNotEmpty()) {
                    db.cardDao().upsertAll(shiftedCards)
                }

                val existingReviews = db.reviewDao().all()
                if (existingReviews.isNotEmpty()) {
                    db.wipeDao().clearReviews()
                    val oldToNewId = HashMap<Long, Long>(existingReviews.size)
                    for (row in existingReviews) {
                        val remappedUndo = row.undoOf?.let { oldToNewId[it] }
                        val shifted = row.copy(
                            id = 0L,
                            ts = (row.ts - deltaMs).coerceAtLeast(1L),
                            prevDueAt = row.prevDueAt?.let { (it - deltaMs).coerceAtLeast(1L) },
                            prevLastReviewAt = row.prevLastReviewAt?.let { (it - deltaMs).coerceAtLeast(1L) },
                            undoOf = remappedUndo
                        )
                        val newId = db.reviewDao().insert(shifted)
                        oldToNewId[row.id] = newId
                    }
                }

                val shiftedStats = db.statsDao().lastDays(3650).mapNotNull { stat ->
                    val shiftedDay = runCatching {
                        LocalDate.parse(stat.day).minusDays(days.toLong()).toString()
                    }.getOrNull() ?: return@mapNotNull null
                    stat.copy(day = shiftedDay)
                }
                db.statsDao().clear()
                if (shiftedStats.isNotEmpty()) {
                    db.statsDao().upsertAll(shiftedStats)
                }

                db.planDao().clear()
                db.wipeDao().clearGovernorLog()
                db.browseDao().clear()
            }
            settings.clearBrowseCredits()
        }
        onSandboxMutated()
    }
}
