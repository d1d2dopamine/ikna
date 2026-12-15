package dev.ikna.data.db

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.SkipQueryVerification
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

// A retracted answer is one whose id appears in some row's `undoOf`. Every
// query that reads "what did the user actually answer" has to exclude those,
// so the condition lives in one place as a string constant.
private const val NOT_RETRACTED =
    "rating > 0 AND id NOT IN (SELECT undoOf FROM reviews WHERE undoOf IS NOT NULL)"

private const val STUDY_ANSWERS_BETWEEN =
    " FROM reviews WHERE ts BETWEEN :from AND :until AND " + NOT_RETRACTED +
        " AND rating BETWEEN 1 AND 4 ORDER BY ts ASC, COALESCE(eventId, printf('%020d', id)) ASC, id ASC"

private const val VALID_STUDY_ANSWER =
    NOT_RETRACTED + " AND rating BETWEEN 1 AND 4 AND undoOf IS NULL"

private const val FIRST_RECORDED_TARGET_TIMES =
    "SELECT chunkId, MIN(ts) AS firstTs FROM reviews WHERE " +
        NOT_RETRACTED + " AND rating BETWEEN 1 AND 4 AND ts <= :until GROUP BY chunkId"

private const val RECENT_ACTIVE_REVIEW_WINDOW =
    " FROM reviews WHERE id > :afterLocalId AND " + NOT_RETRACTED +
        " ORDER BY ts DESC, COALESCE(eventId, printf('%020d', id)) DESC LIMIT :limit"

private const val RECENT_GRADING_TIMINGS =
    " FROM reviews WHERE " + NOT_RETRACTED +
    " AND ts <= :beforeTs AND inputMethod = :inputMethod AND inputRating = 3" +
    " AND peekSemantics = :peekSemantics AND peeked = 1" +
    " AND latencyMs BETWEEN 1 AND 60000 AND timingDiscardReason IS NULL" +
    " AND ((:inputMethod = 'swipe' AND swipeVelocityX IS NOT NULL)" +
    " OR (:inputMethod = 'keyboard' AND swipeVelocityX IS NULL))" +
    " AND presentationLength BETWEEN 1 AND 4000 AND level BETWEEN 0 AND 2" +
    " ORDER BY ts DESC, COALESCE(eventId, printf('%020d', id)) DESC LIMIT :limit"

data class GradingTimingRow(
    val latencyMs: Long,
    val level: Int,
    val presentationLength: Int,
    val swipeVelocityX: Float?,
    val undoOf: Long?,
    val rating: Int
)

data class DeckWithCounts(
    @Embedded val pack: PackEntity,
    val total: Int,
    val introduced: Int,
    val known: Int
)

data class DeckProgressCounts(val packId: String, val total: Int, val known: Int, val studied: Int)

@Dao
interface ChunkDao {
    // Full profile reads include legacy/orphaned retained content, not only visible decks.
    @Query("SELECT * FROM chunks ORDER BY id")
    suspend fun allChunks(): List<ChunkEntity>
    @Query("SELECT * FROM chunk_tokens ORDER BY chunkId, position")
    suspend fun allTokens(): List<ChunkTokenEntity>
    @Query("SELECT * FROM pack_chunks ORDER BY packId, chunkId")
    suspend fun allMemberships(): List<PackChunkEntity>
    @Query("SELECT * FROM chunk_contexts ORDER BY packId, chunkId, contextId, meaningId")
    suspend fun allContexts(): List<ChunkContextEntity>

    @Upsert suspend fun upsertChunks(chunks: List<ChunkEntity>)
    @Upsert suspend fun upsertTokens(tokens: List<ChunkTokenEntity>)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChunksIgnore(chunks: List<ChunkEntity>)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTokensIgnore(tokens: List<ChunkTokenEntity>)
    @Upsert suspend fun upsertPackChunks(rows: List<PackChunkEntity>)
    @Upsert suspend fun upsertChunkContexts(rows: List<ChunkContextEntity>)
    @Upsert suspend fun upsertPack(pack: PackEntity)

    @Query("SELECT * FROM packs WHERE id = :id")
    suspend fun pack(id: String): PackEntity?

    @Query("SELECT * FROM packs ORDER BY installedAt ASC")
    suspend fun packs(): List<PackEntity>

    @Query("UPDATE packs SET isActive = :active WHERE id = :id")
    suspend fun setPackActive(id: String, active: Boolean)

    @Query("UPDATE packs SET lang = :lang WHERE id = :id")
    suspend fun setPackLang(id: String, lang: String)

    // Renaming touches the title column and nothing else. The id was derived
    // from the file name once, at import, and every chunk, card and review row
    // hangs off it -- a rename that regenerated the id would look like a
    // rename and behave like deleting the deck and importing an empty copy.
    @Query("UPDATE packs SET title = :title WHERE id = :id")
    suspend fun setPackTitle(id: String, title: String)

    // A Catalogue v2 target can belong to several decks. Remove only this
    // membership; shared schedule/content survives while another deck owns it.
    @Query(
        "UPDATE chunks SET packId = (SELECT MIN(other.packId) FROM pack_chunks other " +
            "WHERE other.chunkId = chunks.id AND other.packId != :packId) " +
            "WHERE packId = :packId AND EXISTS (SELECT 1 FROM pack_chunks other " +
            "WHERE other.chunkId = chunks.id AND other.packId != :packId)"
    )
    suspend fun rehomeChunksForPack(packId: String)

    @Query(
        "DELETE FROM cards WHERE chunkId IN (SELECT mine.chunkId FROM pack_chunks mine " +
            "WHERE mine.packId = :packId AND NOT EXISTS (SELECT 1 FROM pack_chunks other " +
            "WHERE other.chunkId = mine.chunkId AND other.packId != :packId))"
    )
    suspend fun deleteCardsExclusiveToPack(packId: String)

    @Query(
        "DELETE FROM chunk_tokens WHERE chunkId IN (SELECT mine.chunkId FROM pack_chunks mine " +
            "WHERE mine.packId = :packId AND NOT EXISTS (SELECT 1 FROM pack_chunks other " +
            "WHERE other.chunkId = mine.chunkId AND other.packId != :packId))"
    )
    suspend fun deleteTokensExclusiveToPack(packId: String)

    @Query(
        "DELETE FROM chunks WHERE id IN (SELECT mine.chunkId FROM pack_chunks mine " +
            "WHERE mine.packId = :packId AND NOT EXISTS (SELECT 1 FROM pack_chunks other " +
            "WHERE other.chunkId = mine.chunkId AND other.packId != :packId))"
    )
    suspend fun deleteChunksExclusiveToPack(packId: String)

    @Query("DELETE FROM chunk_contexts WHERE packId = :packId")
    suspend fun deleteContextsForPack(packId: String)

    @Query("DELETE FROM pack_chunks WHERE packId = :packId")
    suspend fun deletePackChunkLinks(packId: String)

    @Query("DELETE FROM packs WHERE id = :id")
    suspend fun deletePack(id: String)

    /** Keep deletion indivisible with journal merge and its content validation/replay. */
    @Transaction
    suspend fun deletePackPreservingSharedHistory(packId: String) {
        rehomeChunksForPack(packId)
        deleteCardsExclusiveToPack(packId)
        deleteTokensExclusiveToPack(packId)
        deleteChunksExclusiveToPack(packId)
        deleteContextsForPack(packId)
        deletePackChunkLinks(packId)
        deletePack(packId)
    }

    @Query("SELECT * FROM pack_chunks WHERE packId = :packId ORDER BY freqRank ASC, chunkId ASC")
    suspend fun packChunks(packId: String): List<PackChunkEntity>

    @Query("SELECT chunkId FROM pack_chunks WHERE packId = :packId ORDER BY freqRank ASC, chunkId ASC LIMIT :limit")
    suspend fun firstPackChunkIds(packId: String, limit: Long): List<String>

    @Query("SELECT chunkId FROM pack_chunks WHERE packId = :packId AND chunkId IN (:chunkIds)")
    suspend fun matchingPackChunkIds(packId: String, chunkIds: List<String>): List<String>

    @Query("SELECT * FROM pack_chunks WHERE chunkId IN (:chunkIds)")
    suspend fun membershipsFor(chunkIds: List<String>): List<PackChunkEntity>

    // Includes shared targets and retained history, even if a deck was updated
    // or an earlier card is no longer scheduled.
    @Query(
        "SELECT p.id FROM packs p WHERE p.id IN (:packIds) AND p.isActive = 1 " +
            "AND NOT EXISTS (SELECT 1 FROM pack_chunks pc WHERE pc.packId = p.id AND (" +
            "EXISTS (SELECT 1 FROM cards c WHERE c.chunkId = pc.chunkId) OR " +
            "EXISTS (SELECT 1 FROM reviews r WHERE r.chunkId = pc.chunkId)))"
    )
    suspend fun unstartedPacks(packIds: List<String>): List<String>

    @Query("SELECT * FROM chunk_contexts WHERE chunkId = :chunkId ORDER BY packId, freqRank, contextId")
    suspend fun contextsFor(chunkId: String): List<ChunkContextEntity>

    @Query("SELECT * FROM chunk_contexts WHERE chunkId IN (:chunkIds) ORDER BY packId, freqRank, contextId")
    suspend fun contextsForChunks(chunkIds: List<String>): List<ChunkContextEntity>

    @Query("SELECT * FROM chunks WHERE id = :id")
    suspend fun chunk(id: String): ChunkEntity?

    @Query("SELECT * FROM chunks WHERE id IN (:ids)")
    suspend fun chunks(ids: List<String>): List<ChunkEntity>

    /**
     * Local concordance over installed content, by scan.
     *
     * This used to be the only search, and the comment here used to defend that
     * on the grounds that a second index can drift out of sync. The drift is
     * real and it is handled -- triggers plus a rebuild, in [ChunkFtsIndex] --
     * whereas the cost of the scan grows with everything the user installs, and
     * it grows in the one place where somebody is waiting while typing.
     *
     * So the scan stays, as the fallback for a query the index cannot parse or
     * an index that is not there. Slow search is a much better failure than no
     * search: [searchFts] is tried first, this answers when it cannot.
     */
    @Query(
        "SELECT c.id AS chunkId, c.packId AS packId, " +
            "COALESCE(p.title, p.id) AS packTitle, c.lang AS lang, " +
            "c.text AS text, c.contextSentence AS contextSentence, " +
            "c.translation AS translation, c.freqRank AS freqRank " +
            "FROM chunks c JOIN packs p ON p.id = c.packId " +
            "WHERE c.text COLLATE NOCASE LIKE :pattern ESCAPE '\\' " +
            "OR c.contextSentence COLLATE NOCASE LIKE :pattern ESCAPE '\\' " +
            "OR c.translation COLLATE NOCASE LIKE :pattern ESCAPE '\\' " +
            "ORDER BY CASE " +
            "WHEN c.text COLLATE NOCASE LIKE :prefix ESCAPE '\\' THEN 0 " +
            "WHEN c.contextSentence COLLATE NOCASE LIKE :prefix ESCAPE '\\' THEN 1 " +
            "ELSE 2 END, c.freqRank ASC, c.id ASC LIMIT :limit"
    )
    suspend fun search(pattern: String, prefix: String, limit: Int): List<ChunkSearchRow>

    /**
     * The same concordance, through the full-text index.
     *
     * Same columns, same prefix boost, same ordering, so the results are the
     * ones the screen already knows how to show; only the way the rows are found
     * differs. `MATCH` takes the query built by `ftsMatch`.
     *
     * `@SkipQueryVerification` is required and is the price of the index being
     * hand-written SQL: Room cannot verify a query against a table it did not
     * generate. In exchange, an upgrade cannot be broken by Room refusing to
     * open a database whose virtual table it does not recognise. The read path
     * treats a failure here as "use the scan".
     */
    @SkipQueryVerification
    @Query(
        "SELECT c.id AS chunkId, c.packId AS packId, " +
            "COALESCE(p.title, p.id) AS packTitle, c.lang AS lang, " +
            "c.text AS text, c.contextSentence AS contextSentence, " +
            "c.translation AS translation, c.freqRank AS freqRank " +
            "FROM chunks_fts " +
            "JOIN chunks c ON c.rowid = chunks_fts.docid " +
            "JOIN packs p ON p.id = c.packId " +
            "WHERE chunks_fts MATCH :match " +
            "ORDER BY CASE " +
            "WHEN c.text COLLATE NOCASE LIKE :prefix ESCAPE '\\' THEN 0 " +
            "WHEN c.contextSentence COLLATE NOCASE LIKE :prefix ESCAPE '\\' THEN 1 " +
            "ELSE 2 END, c.freqRank ASC, c.id ASC LIMIT :limit"
    )
    suspend fun searchFts(match: String, prefix: String, limit: Int): List<ChunkSearchRow>

    @Query("SELECT * FROM chunk_tokens WHERE chunkId IN (:ids)")
    suspend fun tokensFor(ids: List<String>): List<ChunkTokenEntity>

    // Candidate pool: chunks with no card yet, cheapest first by frequency.
    // Only active packs contribute, which is what the deck switch controls.
    @Query(
        "SELECT c.* FROM chunks c WHERE EXISTS (SELECT 1 FROM pack_chunks pc " +
            "JOIN packs p ON p.id = pc.packId WHERE pc.chunkId = c.id AND p.isActive = 1) " +
            "AND c.id NOT IN (SELECT DISTINCT chunkId FROM cards WHERE level = 0) " +
            "ORDER BY c.freqRank ASC LIMIT :limit"
    )
    suspend fun unintroducedByFrequency(limit: Int): List<ChunkEntity>

    // The same pool inside one deck, and deliberately without the isActive
    // filter. This is only ever asked because the user opened that deck and
    // asked it for more, which is a plainer statement of intent than the switch
    // on the list is.
    @Query(
        "SELECT c.* FROM chunks c JOIN pack_chunks pc ON pc.chunkId = c.id " +
            "WHERE pc.packId = :packId AND c.id NOT IN (SELECT DISTINCT chunkId FROM cards WHERE level = 0) " +
            "ORDER BY pc.freqRank ASC, c.id ASC LIMIT :limit"
    )
    suspend fun unintroducedByFrequencyFor(packId: String, limit: Int): List<ChunkEntity>

    @Query("SELECT COUNT(*) FROM chunks")
    suspend fun chunkCount(): Int

    // How much is left to meet for the first time. The session screen needs this
    // to tell "nothing is due yet" apart from "there is nothing left" — the two
    // look identical in an empty plan, and only one of them means new cards are
    // coming tomorrow.
    @Query(
        "SELECT COUNT(*) FROM chunks c WHERE EXISTS (SELECT 1 FROM pack_chunks pc " +
            "JOIN packs p ON p.id = pc.packId WHERE pc.chunkId = c.id AND p.isActive = 1) " +
            "AND c.id NOT IN (SELECT DISTINCT chunkId FROM cards WHERE level = 0)"
    )
    suspend fun untouchedCount(): Int

    // Same question as untouchedCount(), asked about one deck. It has to apply
    // the same isActive filter, or the deck list and the session screen disagree
    // about whether a switched-off deck still has anything left in it.
    @Query(
        "SELECT COUNT(*) FROM pack_chunks pc JOIN chunks c ON c.id = pc.chunkId " +
            "JOIN packs p ON p.id = pc.packId WHERE pc.packId = :packId AND p.isActive = 1 " +
            "AND c.id NOT IN (SELECT DISTINCT chunkId FROM cards WHERE level = 0)"
    )
    suspend fun untouchedCountFor(packId: String): Int

    // ---- per deck counters, for the Decks screen -------------------------

    /**
     * Every chunk of one deck, in the order the deck itself is in. Used by the
     * share sheet: a deck leaves this phone as the same three columns it
     * arrived as, so what one person sends another person can import.
     */
    @Query("SELECT c.* FROM chunks c JOIN pack_chunks pc ON pc.chunkId = c.id WHERE pc.packId = :packId ORDER BY pc.freqRank ASC, c.id ASC")
    suspend fun chunksForPack(packId: String): List<ChunkEntity>

    @Query("SELECT COUNT(*) FROM pack_chunks WHERE packId = :packId")
    suspend fun chunkCountFor(packId: String): Int

    /**
     * Whether this deck was built with transcriptions.
     *
     * EXISTS rather than COUNT, because the question is "any" and not "how
     * many": on a three thousand card deck this stops at the first matching row
     * instead of reading all of them, and a deck built before version 5 stops
     * at the first row it looks at.
     *
     * Asked at all because the deck's settings must not offer a switch that
     * does nothing. Every deck installed before this release, every deck
     * somebody wrote by hand, and every deck built from a catalogue without the
     * phonetics step answers false, and the section stays off the screen.
     */
    @Query(
        "SELECT EXISTS(SELECT 1 FROM pack_chunks pc JOIN chunks c ON c.id = pc.chunkId " +
            "WHERE pc.packId = :packId AND c.ipa IS NOT NULL AND c.ipa != '')"
    )
    suspend fun hasPhonetics(packId: String): Boolean

    // How far into this deck the reader has come *here*, which is not the
    // number of card rows. An imported deck arrives with a card for every note
    // and a schedule replayed from its old answers, and counting rows showed
    // such a deck as finished the moment it landed. Answered since the deck
    // arrived is the honest measure, and it is the same measure for a deck that
    // came from the catalogue.
    @Query(
        "SELECT COUNT(DISTINCT c.chunkId) FROM cards c " +
            "JOIN pack_chunks pc ON pc.chunkId = c.chunkId " +
            "WHERE pc.packId = :packId AND c.lastReviewAt IS NOT NULL " +
            "AND c.lastReviewAt >= :since"
    )
    suspend fun introducedCountFor(packId: String, since: Long): Int

    @Query(
        "SELECT COUNT(*) FROM cards c JOIN pack_chunks pc ON pc.chunkId = c.chunkId " +
            "WHERE pc.packId = :packId AND c.level = 0 AND c.stability >= :minStability"
    )
    suspend fun knownCountFor(packId: String, minStability: Double): Int

    /**
     * The (packId, chunkId) key already guarantees one row per membership.
     * Count it directly instead of deduplicating the joined schedules a second time.
     * A retired schedule can still establish a post-install answer.
     */
    @Query(
        "SELECT p.*, (SELECT COUNT(*) FROM pack_chunks WHERE packId = p.id) AS total, " +
            "COUNT(DISTINCT CASE WHEN c.lastReviewAt >= p.installedAt THEN pc.chunkId END) AS introduced, " +
            "COUNT(CASE WHEN c.level = 0 AND c.stability >= :minStability THEN 1 END) AS known " +
            "FROM packs p LEFT JOIN pack_chunks pc ON pc.packId = p.id " +
            "LEFT JOIN cards c ON c.chunkId = pc.chunkId " +
            "GROUP BY p.id ORDER BY p.installedAt ASC, p.rowid ASC"
    )
    suspend fun decksWithCounts(minStability: Double): List<DeckWithCounts>

    /** Count studied cards as the profile's maturity chart does, not from an initial estimate. */
    @Query(
        "SELECT pc.packId, COUNT(*) AS total, " +
            "COUNT(CASE WHEN c.stability >= :matureStability THEN 1 END) AS known, " +
            "COUNT(CASE WHEN c.stability >= :studiedStability THEN 1 END) AS studied " +
            "FROM pack_chunks pc LEFT JOIN cards c ON c.chunkId = pc.chunkId AND c.level = 0 " +
            "AND c.isNew = 0 AND c.reps > 0 " +
            "GROUP BY pc.packId"
    )
    suspend fun deckProgressCounts(matureStability: Double, studiedStability: Double): List<DeckProgressCounts>
}

data class ProfileCardRow(
    val chunkId: String,
    val stability: Double,
    val dueAt: Long,
    val lastReviewAt: Long?,
    val reps: Int,
    val inAmnesty: Boolean,
    val isNew: Boolean
)

data class ClassicQueueCard(val chunkId: String, val isNew: Boolean, val reps: Int) {
    val key: String get() = "$chunkId:0"
}

data class PlannedScheduleSignals(val dueToday: Int, val backlog: Int, val hasScheduledCards: Boolean)

@Dao
interface CardDao {
    @Upsert suspend fun upsert(card: CardEntity)
    @Upsert suspend fun upsertAll(cards: List<CardEntity>)

    @Query("SELECT COUNT(*) FROM cards WHERE level != 0")
    suspend fun retiredCount(): Int

    /** Every stored question, including retired modes, for lossless maintenance. */
    @Query("SELECT * FROM cards ORDER BY chunkId ASC, level ASC")
    suspend fun all(): List<CardEntity>

    @Query(
        "SELECT chunkId, stability, dueAt, lastReviewAt, reps, inAmnesty, isNew " +
            "FROM cards WHERE level = 0 ORDER BY chunkId ASC"
    )
    suspend fun classicCardsForProfile(): List<ProfileCardRow>

    /** True after the first batch has actually been scheduled. */
    @Query("SELECT EXISTS(SELECT 1 FROM cards WHERE level = 0)")
    suspend fun hasAny(): Boolean

    @Query("SELECT * FROM cards WHERE chunkId = :chunkId AND level = :level")
    suspend fun card(chunkId: String, level: Int): CardEntity?

    /** Loads exactly the questions the daily plan committed to. */
    @Query("SELECT * FROM cards WHERE (chunkId || ':' || level) IN (:keys)")
    suspend fun byKeys(keys: List<String>): List<CardEntity>

    @Query("SELECT * FROM cards WHERE level = 0 AND chunkId IN (:chunkIds)")
    suspend fun classicCardsForChunks(chunkIds: List<String>): List<CardEntity>

    /** Count a scheduled question only if its target still exists, without fetching the text. */
    @Query(
        "SELECT c.chunkId, c.isNew, c.reps FROM cards c " +
            "WHERE c.level = 0 AND c.chunkId IN (:chunkIds) " +
            "AND EXISTS (SELECT 1 FROM chunks WHERE id = c.chunkId)"
    )
    suspend fun classicQueueCardsForChunks(chunkIds: List<String>): List<ClassicQueueCard>

    @Query("SELECT COUNT(*) FROM cards WHERE level = 0 AND inAmnesty = 0 AND dueAt <= :until")
    suspend fun dueCount(until: Long): Int

    @Query("SELECT COUNT(*) FROM cards WHERE level = 0 AND inAmnesty = 1")
    suspend fun amnestyCount(): Int

    /** One read inside plan assembly; each subquery keeps its own index search. */
    @Query(
        "SELECT " +
            "(SELECT COUNT(*) FROM cards WHERE level = 0 AND inAmnesty = 0 AND dueAt <= :until) AS dueToday, " +
            "(SELECT COUNT(*) FROM cards WHERE level = 0 AND inAmnesty = 1) AS backlog, " +
            "EXISTS(SELECT 1 FROM cards WHERE level = 0) AS hasScheduledCards"
    )
    suspend fun plannedScheduleSignals(until: Long): PlannedScheduleSignals

    /**
     * Cards that keep coming back: [minLapses] forgettings or more.
     *
     * Anki calls these leeches and suspends them behind the user's back. Here
     * they are only listed, because a phrase that will not stick is information
     * about the phrase, not a verdict on the person answering it.
     */
    @Query(
        "SELECT * FROM cards WHERE level = 0 AND lapses >= :minLapses " +
            "ORDER BY lapses DESC, dueAt ASC LIMIT :limit"
    )
    suspend fun leeches(minLapses: Int, limit: Int): List<CardEntity>

    @Query(
        "SELECT * FROM cards WHERE level = 0 AND inAmnesty = 0 AND dueAt <= :until " +
            "ORDER BY dueAt ASC LIMIT :limit"
    )
    suspend fun dueCards(until: Long, limit: Int): List<CardEntity>

    @Query("SELECT * FROM cards WHERE level = 0 AND inAmnesty = 1 ORDER BY dueAt ASC LIMIT :limit")
    suspend fun amnestyCards(limit: Int): List<CardEntity>

    // "ещё немного": more of what is already due, never anything new.
    @Query(
        "SELECT * FROM cards WHERE level = 0 AND inAmnesty = 0 AND dueAt <= :until " +
            "AND chunkId NOT IN (:exclude) ORDER BY dueAt ASC LIMIT :limit"
    )
    suspend fun dueCardsExcluding(until: Long, exclude: List<String>, limit: Int): List<CardEntity>

    @Query(
        "SELECT * FROM cards WHERE level = 0 AND inAmnesty = 1 " +
            "AND chunkId NOT IN (:exclude) ORDER BY dueAt ASC LIMIT :limit"
    )
    suspend fun amnestyCardsExcluding(exclude: List<String>, limit: Int): List<CardEntity>

    // Fuel for "ещё немного" when nothing is due any more: the soonest cards
    // from the future, never unseen ones. Answering a card a day early costs a
    // little scheduling precision and nothing else, which is a fair price for a
    // button that is supposed to always do something.
    @Query(
        "SELECT * FROM cards WHERE level = 0 AND inAmnesty = 0 AND isNew = 0 AND dueAt > :after " +
            "AND chunkId NOT IN (:exclude) ORDER BY dueAt ASC LIMIT :limit"
    )
    suspend fun upcomingCardsExcluding(
        after: Long,
        exclude: List<String>,
        limit: Int
    ): List<CardEntity>

    // The same three questions, asked inside one deck.
    //
    // Pressed inside a deck, "a few more" used to take fifty candidates from the
    // whole collection and then throw away everything belonging to another deck.
    // Whenever those fifty came from elsewhere the button returned nothing and
    // reported that nothing was due - in a deck that was full of it.
    @Query(
        "SELECT c.* FROM cards c JOIN pack_chunks pc ON pc.chunkId = c.chunkId " +
            "WHERE pc.packId = :packId AND c.level = 0 AND c.inAmnesty = 0 AND c.dueAt <= :until " +
            "AND c.chunkId NOT IN (:exclude) " +
            "ORDER BY c.dueAt ASC LIMIT :limit"
    )
    suspend fun dueCardsForPackExcluding(
        packId: String,
        until: Long,
        exclude: List<String>,
        limit: Int
    ): List<CardEntity>

    @Query(
        "SELECT c.* FROM cards c JOIN pack_chunks pc ON pc.chunkId = c.chunkId " +
            "WHERE pc.packId = :packId AND c.level = 0 AND c.inAmnesty = 1 " +
            "AND c.chunkId NOT IN (:exclude) " +
            "ORDER BY c.dueAt ASC LIMIT :limit"
    )
    suspend fun amnestyCardsForPackExcluding(
        packId: String,
        exclude: List<String>,
        limit: Int
    ): List<CardEntity>

    @Query(
        "SELECT c.* FROM cards c JOIN pack_chunks pc ON pc.chunkId = c.chunkId " +
            "WHERE pc.packId = :packId AND c.level = 0 AND c.inAmnesty = 0 AND c.isNew = 0 " +
            "AND c.dueAt > :after " +
            "AND c.chunkId NOT IN (:exclude) " +
            "ORDER BY c.dueAt ASC LIMIT :limit"
    )
    suspend fun upcomingCardsForPackExcluding(
        packId: String,
        after: Long,
        exclude: List<String>,
        limit: Int
    ): List<CardEntity>

    /**
     * Learned recognition cards that are still in the future. Browse applies
     * the understandable familiarity rule in Kotlin: successful reviews on
     * three study days, no answer today, no suppression and no recent Browse.
     */
    @Query(
        "SELECT c.* FROM cards c JOIN pack_chunks pc ON pc.chunkId = c.chunkId " +
            "WHERE pc.packId = :packId AND c.level = 0 AND c.isNew = 0 " +
            "AND c.inAmnesty = 0 AND c.dueAt > :after " +
            "ORDER BY c.dueAt ASC LIMIT :limit"
    )
    suspend fun browseCandidatesForPack(
        packId: String,
        after: Long,
        limit: Int
    ): List<CardEntity>

    // Forecast: how many cards fall due on each of the next days.
    @Query(
        "SELECT COUNT(*) FROM cards WHERE level = 0 AND inAmnesty = 0 " +
            "AND dueAt > :from AND dueAt <= :to"
    )
    suspend fun dueBetween(from: Long, to: Long): Int

    /** For the empty state: when does the next card actually come back. */
    @Query("SELECT MIN(dueAt) FROM cards WHERE level = 0 AND inAmnesty = 0 AND dueAt > :after")
    suspend fun nextDueAt(after: Long): Long?

    @Query("UPDATE cards SET inAmnesty = 1 WHERE level = 0 AND inAmnesty = 0 AND dueAt < :threshold")
    suspend fun moveOverdueToAmnesty(threshold: Long): Int

    // There is deliberately no "shift every schedule forward" query here any
    // more. An absence is absorbed by the amnesty pool instead: overdue cards
    // leave the visible queue and are drip-fed back a fifth of a session at a
    // time. Rewriting dueAt in bulk also rewrote lastReviewAt, which is the
    // input FSRS uses to work out how much time really passed — so the
    // scheduler was being told a lie about the one thing it measures, and the
    // lie was nowhere in the review log, which meant a restore from that log
    // produced different dates than the phone had.

    @Query("DELETE FROM cards WHERE chunkId = :chunkId AND level = :level")
    suspend fun delete(chunkId: String, level: Int)

    @Query("DELETE FROM cards")
    suspend fun clear()

    @Query("SELECT COUNT(*) FROM cards WHERE level = 0")
    fun cardCountFlow(): Flow<Int>
}

data class StudyAnswerRow(
    val id: Long,
    val chunkId: String,
    val level: Int,
    val ts: Long,
    val rating: Int,
    val durationMs: Long,
    val prevIsNew: Boolean?,
    val undoOf: Long?,
    val eventId: String? = null
)

data class StudyHistorySummary(
    val totalAnswers: Int,
    val memberSinceMs: Long?,
    val firstMatureAtMs: Long?
)

data class FirstRecordedTargetCounts(val week: Int, val month: Int)

data class RecentReviewOutcomeCounts(val sampleSize: Int, val recalled: Int)

data class ReviewJournalPosition(val highWater: Long, val rowCount: Long)

@Dao
interface ReviewDao {
    @Query("SELECT * FROM reviews WHERE id = :id")
    suspend fun byId(id: Long): ReviewEntity?
    @Query("SELECT * FROM reviews WHERE eventId = :eventId AND id > :afterLocalId")
    suspend fun activeByEventId(eventId: String, afterLocalId: Long): ReviewEntity?

    /** Invalidated by append/undo/import/reset; no timing data or settings UI needed. */
    @Query("SELECT COUNT(*) FROM reviews")
    fun observeOptimizerChanges(): Flow<Long>

    // Deliberately INSERT-only: no update, no delete, anywhere in the codebase.
    // Undo is itself an insert (see ReviewEntity.undoOf).
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(review: ReviewEntity): Long

    /**
     * Bulk insert for restore, returning the id assigned to each row in order.
     *
     * Rows are passed in with `id = 0` and numbered by SQLite, because the ids
     * in an export file belong to the phone that wrote it. The returned ids are
     * what lets a retraction from that file be re-pointed at the right row here.
     * ABORT rather than IGNORE: with generated ids there is nothing left to
     * collide, and silently dropping rows from the one irreplaceable table is
     * not an acceptable failure mode.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(reviews: List<ReviewEntity>): List<Long>

    /** Raw log, retractions included. Used by the exporter only. */
    @Query("SELECT * FROM reviews ORDER BY ts ASC, COALESCE(eventId, printf('%020d', id)) ASC")
    suspend fun all(): List<ReviewEntity>

    /** Active raw journal only, with identical ordering and undo rows to [all]. */
    @Query("SELECT * FROM reviews WHERE id > :afterLocalId ORDER BY ts ASC, COALESCE(eventId, printf('%020d', id)) ASC")
    suspend fun afterId(afterLocalId: Long): List<ReviewEntity>

    @Query("SELECT COALESCE(MAX(id), 0) FROM reviews")
    suspend fun maxId(): Long

    /** Scalar observation for session refresh; includes append-only Undo rows. */
    @Query("SELECT COUNT(*) FROM reviews")
    suspend fun rawCount(): Long

    /** Separate subqueries retain SQLite's fast MAX(id) and COUNT(*) paths. */
    @Query(
        "SELECT (SELECT COALESCE(MAX(id), 0) FROM reviews) AS highWater, " +
            "(SELECT COUNT(*) FROM reviews) AS rowCount"
    )
    suspend fun journalPosition(): ReviewJournalPosition

    /** Keep the global retraction predicate; only move the local cutoff into SQL. */
    @Query("SELECT * FROM reviews WHERE id > :afterLocalId AND " + NOT_RETRACTED +
        " ORDER BY ts ASC, COALESCE(eventId, printf('%020d', id)) ASC")
    suspend fun answersAfterId(afterLocalId: Long): List<ReviewEntity>

    /** Real answers, newest first. Retracted ones are gone. */
    @Query("SELECT * FROM reviews WHERE " + NOT_RETRACTED + " ORDER BY ts DESC, COALESCE(eventId, printf('%020d', id)) DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<ReviewEntity>

    @Query("SELECT *" + RECENT_ACTIVE_REVIEW_WINDOW)
    suspend fun recentAfter(afterLocalId: Long, limit: Int): List<ReviewEntity>

    @Query(
        "SELECT COUNT(*) AS sampleSize, COUNT(CASE WHEN outcome >= 3 THEN 1 END) AS recalled " +
            "FROM (SELECT CASE WHEN gradingVersion = :derivedVersion THEN COALESCE(inputRating, rating) ELSE rating END AS outcome" +
            RECENT_ACTIVE_REVIEW_WINDOW + ")"
    )
    suspend fun recentOutcomeCounts(afterLocalId: Long, limit: Int, derivedVersion: Int): RecentReviewOutcomeCounts

    @Query("SELECT * FROM reviews WHERE " + NOT_RETRACTED + " ORDER BY ts ASC, COALESCE(eventId, printf('%020d', id)) ASC")
    suspend fun allAnswers(): List<ReviewEntity>

    /**
     * Every real answer since a moment, oldest first.
     *
     * Retention, minutes spent and the hour of the day are all derived from this
     * one read instead of three SQL aggregates. SQLite would have to be told
     * that a day here starts at 04:00 and that the phone has a timezone; Kotlin
     * already knows both.
     */
    @Query("SELECT * FROM reviews WHERE ts >= :from AND " + NOT_RETRACTED + " ORDER BY ts ASC, COALESCE(eventId, printf('%020d', id)) ASC")
    suspend fun since(from: Long): List<ReviewEntity>

    @Query("SELECT * FROM reviews WHERE id > :afterLocalId AND ts >= :from AND " + NOT_RETRACTED + " ORDER BY ts ASC, COALESCE(eventId, printf('%020d', id)) ASC")
    suspend fun sinceAfter(from: Long, afterLocalId: Long): List<ReviewEntity>

    @Query("SELECT COUNT(*) FROM reviews WHERE ts >= :from AND " + NOT_RETRACTED)
    suspend fun countSince(from: Long): Int

    @Query("SELECT MAX(ts) FROM reviews WHERE " + NOT_RETRACTED)
    suspend fun lastReviewTs(): Long?

    @Query("SELECT MAX(ts) FROM reviews WHERE id > :afterLocalId AND " + NOT_RETRACTED)
    suspend fun lastReviewTsAfter(afterLocalId: Long): Long?

    @Query("SELECT COUNT(*) FROM reviews WHERE " + NOT_RETRACTED)
    suspend fun total(): Int

    @Query("SELECT COUNT(*) FROM reviews WHERE id > :afterLocalId AND " + NOT_RETRACTED)
    suspend fun totalAfter(afterLocalId: Long): Int

    /** Global learning targets that have ever received a real answer. */
    @Query("SELECT COUNT(DISTINCT chunkId) FROM reviews WHERE " + NOT_RETRACTED)
    suspend fun distinctTargetCount(): Int

    @Query("SELECT COUNT(DISTINCT chunkId) FROM reviews WHERE id > :afterLocalId AND " + NOT_RETRACTED)
    suspend fun distinctTargetCountAfter(afterLocalId: Long): Int

    @Query("SELECT *" + STUDY_ANSWERS_BETWEEN)
    suspend fun studyAnswersBetween(from: Long, until: Long): List<ReviewEntity>

    /** Statistics uses one bounded, chronological, undo-aware journal snapshot. */
    @Query("SELECT id, chunkId, level, ts, rating, durationMs, prevIsNew, undoOf, eventId" + STUDY_ANSWERS_BETWEEN)
    suspend fun studyAnswerRowsBetween(from: Long, until: Long): List<StudyAnswerRow>

    @Query(
        "SELECT COUNT(*) AS totalAnswers, MIN(ts) AS memberSinceMs, " +
            "MIN(CASE WHEN stabilityAfter >= :matureStability THEN ts END) AS firstMatureAtMs " +
            "FROM reviews WHERE ts BETWEEN 0 AND :until AND " + VALID_STUDY_ANSWER
    )
    suspend fun studyHistorySummary(until: Long, matureStability: Double): StudyHistorySummary

    @Query(
        "SELECT ts FROM reviews WHERE ts BETWEEN 0 AND :until AND " + VALID_STUDY_ANSWER +
            " ORDER BY ts ASC LIMIT 1 OFFSET :offset"
    )
    suspend fun studyAnswerTimeAtOffset(until: Long, offset: Int): Long?

    /** First retained answer, not an inferred date of learning or first exposure. */
    @Query("SELECT COUNT(*) FROM (" + FIRST_RECORDED_TARGET_TIMES + ") WHERE firstTs >= :from")
    suspend fun firstRecordedTargetCount(from: Long, until: Long): Int

    @Query(
        "SELECT COUNT(CASE WHEN firstTs >= :weekFrom THEN 1 END) AS week, " +
            "COUNT(CASE WHEN firstTs >= :monthFrom THEN 1 END) AS month " +
            "FROM (" + FIRST_RECORDED_TARGET_TIMES + ")"
    )
    suspend fun firstRecordedTargetCounts(weekFrom: Long, monthFrom: Long, until: Long): FirstRecordedTargetCounts

    /**
     * The questions already answered today. This is what makes the session
     * counter monotonic: today's remaining set is the day's plan minus these,
     * so it is identical after a rotation, a tab switch or a process death.
     */
    @Query(
        "SELECT DISTINCT chunkId || ':' || level FROM reviews " +
            "WHERE ts >= :from AND purpose IS NULL AND " + NOT_RETRACTED
    )
    suspend fun answeredKeysSince(from: Long): List<String>

    @Query(
        "SELECT DISTINCT chunkId || ':' || level FROM reviews " +
            "WHERE id > :afterLocalId AND ts >= :from AND purpose IS NULL AND " + NOT_RETRACTED
    )
    suspend fun answeredKeysSinceAfter(from: Long, afterLocalId: Long): List<String>

    /** Factual totals retain optional answers; admission/completion credit subtracts them. */
    @Query("SELECT COUNT(*) FROM reviews WHERE id > :afterLocalId AND ts >= :from AND ts < :until " +
        "AND purpose = 'optional_hard' AND " + NOT_RETRACTED)
    suspend fun optionalHardCountBetween(from: Long, until: Long, afterLocalId: Long): Int

    /** Optional answers whose learner input was recalled (GOOD+), subtracted from earned-new credit. */
    @Query("SELECT COUNT(*) FROM reviews WHERE id > :afterLocalId AND ts >= :from AND ts < :until " +
        "AND purpose = 'optional_hard' AND COALESCE(inputRating, rating) >= 3 AND " + NOT_RETRACTED)
    suspend fun optionalHardCorrectCountBetween(from: Long, until: Long, afterLocalId: Long): Int

    @Query("SELECT * FROM reviews WHERE " + NOT_RETRACTED + " ORDER BY ts DESC, COALESCE(eventId, printf('%020d', id)) DESC LIMIT 1")
    suspend fun lastAnswer(): ReviewEntity?

    /** Recent answer times, newest first: turns "12 left" into "~3 min". */
    @Query(
        "SELECT durationMs FROM reviews WHERE " + NOT_RETRACTED +
            " AND durationMs > 0 ORDER BY ts DESC, COALESCE(eventId, printf('%020d', id)) DESC LIMIT :limit"
    )
    suspend fun recentDurations(limit: Int): List<Long>

    @Query(
        "SELECT durationMs FROM reviews WHERE id > :afterLocalId AND " + NOT_RETRACTED +
            " AND durationMs > 0 ORDER BY ts DESC, COALESCE(eventId, printf('%020d', id)) DESC LIMIT :limit"
    )
    suspend fun recentDurationsAfter(afterLocalId: Long, limit: Int): List<Long>

    /** All input modes, newest valid answers in one bounded SQLite snapshot. */
    @Query("SELECT * FROM reviews WHERE " + NOT_RETRACTED +
        " AND rating BETWEEN 1 AND 4 AND ts BETWEEN 1 AND :beforeTs" +
        " ORDER BY ts DESC, COALESCE(eventId, printf('%020d', id)) DESC LIMIT :limit")
    suspend fun optimizerHistory(limit: Int, beforeTs: Long): List<ReviewEntity>

    /** Boundary-aware optimizer history so post-reset archived reviews never pollute fitting. */
    @Query("SELECT * FROM reviews WHERE id > :afterLocalId AND " + NOT_RETRACTED +
        " AND rating BETWEEN 1 AND 4 AND ts BETWEEN 1 AND :beforeTs" +
        " ORDER BY ts DESC, COALESCE(eventId, printf('%020d', id)) DESC LIMIT :limit")
    suspend fun optimizerHistoryAfter(afterLocalId: Long, limit: Int, beforeTs: Long): List<ReviewEntity>

    /** Latest usable timings for one native input modality, excluding undo. */
    @Query("SELECT *" + RECENT_GRADING_TIMINGS)
    suspend fun recentGradingTimings(inputMethod: String, peekSemantics: String, limit: Int, beforeTs: Long): List<ReviewEntity>

    @Query("SELECT latencyMs, level, presentationLength, swipeVelocityX, undoOf, rating" + RECENT_GRADING_TIMINGS)
    suspend fun recentGradingTimingRows(
        inputMethod: String,
        peekSemantics: String,
        limit: Int,
        beforeTs: Long
    ): List<GradingTimingRow>

    /** Identity used to skip duplicates when restoring from an export file. */
    @Query("SELECT chunkId || ':' || level || ':' || ts FROM reviews")
    suspend fun signatures(): List<String>

    /**
     * The same identity, with the id it belongs to here.
     *
     * A restore needs both: the signature to recognise an answer it already
     * has, and this database's id so a retraction that arrives in the same file
     * can be attached to it.
     */
    @Query("SELECT id, COALESCE(eventId, chunkId || ':' || level || ':' || ts) AS signature FROM reviews")
    suspend fun keys(): List<ReviewKey>

    @Query("SELECT * FROM reviews WHERE chunkId = :chunkId AND " + NOT_RETRACTED + " ORDER BY ts DESC")
    suspend fun forChunk(chunkId: String): List<ReviewEntity>

    /** GOOD/EASY days only: failures and same-day drills do not make a card familiar. */
    @Query(
        "SELECT chunkId, ts FROM reviews WHERE chunkId IN (:chunkIds) " +
            "AND rating >= 3 AND " + NOT_RETRACTED + " ORDER BY ts ASC, COALESCE(eventId, printf('%020d', id)) ASC"
    )
    suspend fun successfulReviewTimesForChunks(chunkIds: List<String>): List<ChunkReviewTime>
}

data class ChunkReviewTime(val chunkId: String, val ts: Long)

@Dao
interface BrowseDao {
    /** The unique day/chunk index makes recording the same visible card a no-op. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(exposure: BrowseExposureEntity): Long

    @Query("SELECT COUNT(*) FROM browse_exposures WHERE day = :day")
    suspend fun countForDay(day: String): Int

    /** Global spending counter: switching decks or restarting cannot mint slots. */
    @Query("SELECT COUNT(*) FROM browse_exposures")
    suspend fun countAll(): Int

    @Query("SELECT DISTINCT chunkId FROM browse_exposures WHERE day >= :fromDay")
    suspend fun chunkIdsSince(fromDay: String): List<String>

    @Query("DELETE FROM browse_exposures")
    suspend fun clear()
}

@Dao
interface ComponentDao {
    @Upsert suspend fun upsertAll(items: List<ComponentEntity>)

    @Query("SELECT * FROM components WHERE lemma IN (:lemmas)")
    suspend fun byLemmas(lemmas: List<String>): List<ComponentEntity>

    @Query("SELECT * FROM components")
    suspend fun all(): List<ComponentEntity>

    @Query("SELECT COUNT(*) FROM components WHERE stabilityEst >= :minStability")
    suspend fun knownCount(minStability: Double): Int

    @Query("DELETE FROM components")
    suspend fun clear()
}

/** One row's identity, for restore. See [ReviewDao.keys]. */
data class ReviewKey(val id: Long, val signature: String)

@Dao
interface StatsDao {
    @Upsert suspend fun upsert(stat: DailyStatEntity)

    /** Bulk form, for the replay that rebuilds this table from the log. */
    @Upsert suspend fun upsertAll(stats: List<DailyStatEntity>)

    @Query("SELECT * FROM daily_stats WHERE day = :day")
    suspend fun day(day: String): DailyStatEntity?

    @Query("SELECT * FROM daily_stats ORDER BY day DESC LIMIT :limit")
    suspend fun lastDays(limit: Int): List<DailyStatEntity>

    @Query("SELECT * FROM daily_stats ORDER BY day DESC LIMIT 30")
    fun last30Flow(): Flow<List<DailyStatEntity>>

    @Query("SELECT SUM(newIntroduced) FROM daily_stats WHERE day >= :fromDay")
    suspend fun newIntroducedSince(fromDay: String): Int?

    /**
     * The very first day with any recorded activity.
     *
     * Used to keep the load flat while the habit is still forming: a routine
     * takes months to become automatic, so the first two months are not the
     * time to raise the ceiling just because a good week happened.
     */
    @Query("SELECT MIN(day) FROM daily_stats")
    suspend fun firstDay(): String?

    @Query("DELETE FROM daily_stats")
    suspend fun clear()
}

@Dao
interface GovernorDao {
    @Insert suspend fun insert(entry: GovernorLogEntity)

    @Query("SELECT * FROM governor_log ORDER BY ts DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<GovernorLogEntity>

    @Query("SELECT * FROM governor_log WHERE day = :day ORDER BY ts DESC LIMIT 1")
    suspend fun forDay(day: String): GovernorLogEntity?

    /**
     * The FIRST ruling of the day rather than the last one.
     *
     * The day's load is decided once in the morning, and the plan row is what
     * normally remembers it -- but that row is dropped whenever the content
     * changes underneath it: a deck switched off or on, an import, a restore.
     * This row is not dropped, so it is what a plan rebuilt at noon reads to
     * find out what the day was already allowed to spend.
     */
    @Query("SELECT * FROM governor_log WHERE day = :day ORDER BY ts ASC LIMIT 1")
    suspend fun firstForDay(day: String): GovernorLogEntity?
}

@Dao
interface PlanDao {
    @Upsert suspend fun upsert(plan: DailyPlanEntity)

    @Query("SELECT * FROM daily_plan WHERE day = :day")
    suspend fun plan(day: String): DailyPlanEntity?

    /**
     * The last day a plan was built. Only one row is kept, so this doubles as
     * the marker for "days up to here have already been accounted for", which is
     * what keeps an absence from being repaid twice.
     */
    @Query("SELECT * FROM daily_plan ORDER BY day DESC LIMIT 1")
    suspend fun latest(): DailyPlanEntity?

    @Query("DELETE FROM daily_plan WHERE day <> :day")
    suspend fun clearOtherThan(day: String)

    @Query("DELETE FROM daily_plan")
    suspend fun clear()
}

/**
 * The deliberately destructive half of "erase everything".
 *
 * Ordinary repositories never receive this DAO: deleting one deck preserves
 * its append-only review history by design, while this control promises the
 * exact opposite. Keeping every table-level delete together makes omissions
 * visible when the schema grows and lets [IknaDatabase.wipeAllData] execute the
 * complete set inside one shared Android/Desktop transaction.
 */
@Dao
interface WipeDao {
    @Query("DELETE FROM profile_sync_operations")
    suspend fun clearProfileSyncOperations()

    @Query("DELETE FROM history_boundary")
    suspend fun clearHistoryBoundary()

    @Query("DELETE FROM browse_exposures")
    suspend fun clearBrowseExposures()

    @Query("DELETE FROM reviews")
    suspend fun clearReviews()

    @Query("DELETE FROM cards")
    suspend fun clearCards()

    @Query("DELETE FROM components")
    suspend fun clearComponents()

    @Query("DELETE FROM daily_stats")
    suspend fun clearDailyStats()

    @Query("DELETE FROM governor_log")
    suspend fun clearGovernorLog()

    @Query("DELETE FROM daily_plan")
    suspend fun clearDailyPlan()

    @Query("DELETE FROM chunk_contexts")
    suspend fun clearChunkContexts()

    @Query("DELETE FROM pack_chunks")
    suspend fun clearPackChunks()

    @Query("DELETE FROM chunk_tokens")
    suspend fun clearChunkTokens()

    // Deleting chunks fires ChunkFtsIndex's delete trigger, so the external
    // full-text index cannot retain terms from erased or imported decks.
    @Query("DELETE FROM chunks")
    suspend fun clearChunks()

    @Query("DELETE FROM packs")
    suspend fun clearPacks()
}

@Dao
interface HistoryBoundaryDao {
    @Query("SELECT * FROM history_boundary WHERE id = 1")
    suspend fun current(): HistoryBoundaryEntity?
    @Upsert suspend fun put(boundary: HistoryBoundaryEntity)
}

@Dao
interface ProfileSyncOperationDao {
    @Query("SELECT * FROM profile_sync_operations WHERE opId = :opId")
    suspend fun find(opId: String): ProfileSyncOperationEntity?
    @Insert
    suspend fun insert(operation: ProfileSyncOperationEntity)
}

/** Insert-only: a database slot's provenance never changes after its creation. */
@Dao
interface ProfileOriginDao {
    @Query("SELECT * FROM profile_origin WHERE id = 1")
    suspend fun current(): ProfileOriginEntity?
    @Insert
    suspend fun insert(origin: ProfileOriginEntity)
}

data class JournalReplayIdentity(val id: Long, val rawEventId: String?, val indexedEventId: String?)

@Dao
interface IncrementalJournalDao {
    /** Replay remains full-history; the canonical identity is frozen, never re-derived. */
    @Query("SELECT r.id, r.eventId AS rawEventId, i.eventId AS indexedEventId FROM reviews r LEFT JOIN journal_event_index i ON i.reviewId = r.id AND i.streamId = :streamId WHERE r.id > :cutoff")
    suspend fun replayIdentities(streamId: String, cutoff: Long): List<JournalReplayIdentity>

    @Query("SELECT * FROM journal_stream WHERE id = 1")
    suspend fun stream(): JournalStreamEntity?
    @Upsert suspend fun putStream(value: JournalStreamEntity)
    @Insert suspend fun insertIndex(value: JournalEventIndexEntity)
    @Query("SELECT * FROM journal_event_index WHERE streamId = :streamId AND sequence = :sequence")
    suspend fun at(streamId: String, sequence: Long): JournalEventIndexEntity?
    @Query("SELECT * FROM journal_event_index WHERE streamId = :streamId AND eventId = :eventId")
    suspend fun event(streamId: String, eventId: String): JournalEventIndexEntity?
    @Query("SELECT * FROM journal_event_index WHERE streamId = :streamId AND reviewId = :reviewId")
    suspend fun raw(streamId: String, reviewId: Long): JournalEventIndexEntity?
    @Query("SELECT * FROM journal_event_index WHERE streamId = :streamId AND sequence > :after AND sequence <= :highWater ORDER BY sequence LIMIT :limit")
    suspend fun page(streamId: String, after: Long, highWater: Long, limit: Int): List<JournalEventIndexEntity>
    @Query("SELECT * FROM journal_checkpoint WHERE sourceDevice = :sourceDevice")
    suspend fun checkpoint(sourceDevice: String): JournalCheckpointEntity?
    @Upsert suspend fun putCheckpoint(value: JournalCheckpointEntity)
    @Query("DELETE FROM journal_checkpoint") suspend fun clearCheckpoints()
    @Query("DELETE FROM journal_event_index") suspend fun clearIndex()
    @Query("DELETE FROM journal_stream") suspend fun clearStreams()
    @Transaction suspend fun invalidate() {
        clearCheckpoints(); clearIndex(); clearStreams()
    }
}
