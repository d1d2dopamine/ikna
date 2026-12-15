package dev.ikna.data.repo

import dev.ikna.data.db.ChunkDao
import dev.ikna.data.db.ChunkSearchRow
import dev.ikna.data.db.IknaDatabase
import dev.ikna.data.db.PackEntity
import dev.ikna.data.db.inTransaction
import dev.ikna.data.pack.ImportResult
import dev.ikna.data.pack.PackLoader
import dev.ikna.data.pack.SeedFormat
import dev.ikna.data.pack.SeedLineProblem
import dev.ikna.data.pack.SeedLineWarning
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * What a deck starts as when nobody has said which language it is in.
 *
 * A file says nothing about the language inside it, and guessing from the
 * alphabet gets English and Polish wrong in opposite directions. No language
 * means no voice, so this value is why a deck made by the user used to be silent
 * -- which is the reason the import now asks.
 */
const val NO_LANG = "custom"

/**
 * What an import did, in enough detail to say it out loud.
 *
 * The old import reported two numbers and nothing else, so a file that produced
 * nothing produced no explanation either — and a file written by hand, or by a
 * model that wandered off the format, is exactly the file that produces nothing.
 * [firstProblem] is the first line that did not make it and why, which is the
 * one piece of information that lets someone fix their file.
 */
data class DeckImport(
    val packId: String,
    val installed: Int,
    val skipped: Int,
    val firstProblem: SeedLineProblem?,
    /**
     * Cards that were accepted and are still worth reading first. Nothing in
     * this app can tell whether an imported card is true, so the next best thing
     * is to say which ones look like they were written to fill a quota. See
     * [dev.ikna.data.pack.SeedWarning].
     */
    val flagged: Int = 0,
    val firstWarning: SeedLineWarning? = null,
    val stagedAiImport: Boolean = false,
    val alreadyInstalled: Boolean = false
)

/** Everything the seal on a study card uses. No progress counters are needed. */
sealed interface DeckIdentity {
    val id: String
    val title: String
    val lang: String
    val isActive: Boolean
    val installedAt: Long
}

private class SessionDeck(pack: PackEntity) : DeckIdentity {
    override val id = pack.id
    override val title = pack.title ?: pack.id
    override val lang = pack.lang
    override val isActive = pack.isActive
    override val installedAt = pack.installedAt
}

data class DeckSummary(
    override val id: String,
    override val title: String,
    override val lang: String,
    val total: Int,
    val introduced: Int,
    val known: Int,
    override val isActive: Boolean,
    /**
     * Whether the deck was built with pronunciation. Defaulted, so the few
     * places that build a summary for something other than a real deck do not
     * have to have an opinion about it.
     */
    val hasPhonetics: Boolean = false,
    /** Stable seed source created when this pack was installed on this device. */
    override val installedAt: Long = 0L
) : DeckIdentity

/**
 * The Decks screen.
 *
 * Turning a deck off only stops NEW chunks coming from it. Everything already
 * started keeps its schedule and its history, so switching decks is never a
 * decision with consequences — which is the point, because a decision with
 * consequences is a decision the user will avoid making.
 *
 * The daily load budget is shared across all active decks. Two active decks do
 * not mean twice the reviews; they mean the same budget drawn from two pools.
 */
class DeckRepository(
    private val database: IknaDatabase,
    private val packLoader: PackLoader
) {
    private val chunkDao: ChunkDao = database.chunkDao()

    // Catalogue badges only need membership, including inactive and empty decks.
    suspend fun installedDeckIds(): Set<String> = chunkDao.packs().mapTo(mutableSetOf()) { it.id }

    // A disabled deck can still have due cards. Don't filter it out or count its schedules.
    suspend fun sessionDecks(): Map<String, DeckIdentity> =
        chunkDao.packs().associate { it.id to SessionDeck(it) }

    // The full list does not need the per-deck phonetics check used by deck().
    suspend fun decks(): List<DeckSummary> = chunkDao.decksWithCounts(KNOWN_STABILITY_DAYS).map { row ->
        val pack = row.pack
        DeckSummary(
            id = pack.id,
            title = pack.title ?: pack.id,
            lang = pack.lang,
            total = row.total,
            introduced = row.introduced,
            known = row.known,
            isActive = pack.isActive,
            installedAt = pack.installedAt
        )
    }

    /**
     * Up to eighty matches from decks already on this phone.
     *
     * The index answers, and the scan is the fallback -- for a query with no
     * words in it, for a database whose index has not been built, and for
     * anything else that makes the fast path fail. Search getting slower is
     * recoverable; search returning nothing because an index was missing is the
     * kind of bug that looks like an empty collection.
     *
     * An empty result from the index is treated as a reason to scan rather than
     * as an answer. That costs one wasted query on a genuinely unmatched search
     * and buys correctness on a partially built index.
     */
    suspend fun search(raw: String, limit: Int = 80): List<ChunkSearchRow> {
        val terms = localSearchTerms(raw) ?: return emptyList()
        val capped = limit.coerceIn(1, 80)

        val match = terms.match
        val indexed = if (match.isNotEmpty()) {
            try {
                chunkDao.searchFts(
                    match = match,
                    prefix = terms.prefix,
                    limit = capped
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
        if (indexed.isNotEmpty()) return indexed

        return chunkDao.search(
            pattern = terms.contains,
            prefix = terms.prefix,
            limit = capped
        )
    }

    suspend fun hiddenCards(deckId: String, hiddenIds: Set<String>): List<dev.ikna.data.db.ChunkEntity> {
        if (hiddenIds.isEmpty()) return emptyList()
        val matchedIds = ArrayList<String>(hiddenIds.size)
        for (batch in hiddenIds.toList().chunked(400)) {
            matchedIds.addAll(chunkDao.matchingPackChunkIds(deckId, batch))
        }
        if (matchedIds.isEmpty()) return emptyList()
        val out = ArrayList<dev.ikna.data.db.ChunkEntity>(matchedIds.size)
        for (batch in matchedIds.chunked(400)) {
            out.addAll(chunkDao.chunks(batch))
        }
        return out
    }

    suspend fun setActive(id: String, active: Boolean) = chunkDao.setPackActive(id, active)

    /** One deck, for its own screen. Null once it has been deleted. */
    suspend fun deck(id: String): DeckSummary? = database.inTransaction {
        chunkDao.pack(id)?.let { pack ->
            DeckSummary(
                id = pack.id,
                title = pack.title ?: pack.id,
                lang = pack.lang,
                total = chunkDao.chunkCountFor(pack.id),
                introduced = chunkDao.introducedCountFor(pack.id, pack.installedAt),
                known = chunkDao.knownCountFor(pack.id, KNOWN_STABILITY_DAYS),
                isActive = pack.isActive,
                hasPhonetics = chunkDao.hasPhonetics(pack.id),
                installedAt = pack.installedAt
            )
        }
    }

    /**
     * Which language a deck is in.
     *
     * Asked once while the deck is being imported, and changeable here for as
     * long as the deck exists. A deck that arrived before the import asked
     * carries [NO_LANG] and cannot be read aloud, so this row is not only for
     * people who changed their mind.
     */
    suspend fun setLang(id: String, lang: String) = chunkDao.setPackLang(id, lang)

    /**
     * Renames a deck.
     *
     * Until now there was no way to. A deck pasted from a chat arrived as
     * whatever the template called it and a deck from a file arrived as the
     * file name, and both were final -- so the only way to fix a name was to
     * delete the deck and import it again, which costs the schedule.
     *
     * Only the title moves. [packIdFor] built the id from the file name at
     * import, and cards, chunks and the review log all point at that id, so it
     * is deliberately no longer related to what the deck is called.
     *
     * A blank name is ignored rather than stored: an empty row in the list is
     * unopenable in practice, because there is nothing left to aim at.
     */
    suspend fun rename(id: String, title: String) {
        val trimmed = title.trim().take(MAX_TITLE)
        if (trimmed.isEmpty()) return
        chunkDao.setPackTitle(id, trimmed)
    }

    /**
     * Deletes a deck: its cards, its tokens, its chunks, and the pack row.
     *
     * The answers in `reviews` stay. That table is append-only and it is the one
     * irreplaceable thing in the database - the statistics are computed from it -
     * so tidying up a deck must not cost months of history. Chunk ids are derived
     * from the deck id and the line number, so re-importing the same file later
     * lines the old answers back up with it.
     */
    suspend fun delete(id: String) {
        // Catalogue v2 targets can be shared by several installed decks.
        // Removing one deck removes its membership and source contexts; the
        // schedule survives while another deck still references the target.
        chunkDao.deletePackPreservingSharedHistory(id)
    }

    /**
     * Imports a `.jsonl` pack picked in the system file browser.
     *
     * @param fallbackTitle what to call a deck whose file name is only an
     *   extension. Passed in rather than read from the string catalogue here:
     *   the catalogue is UI state, and a repository that reaches up into it
     *   cannot be tested without it and quietly bakes the language into stored
     *   data. The caller is on screen and already knows the language.
     * @param lang which language the cards are in, used by the voice and nothing
     *   else. Defaults to [NO_LANG]: a file cannot be asked, but the screen that
     *   imported it can, and does.
     */
    suspend fun importFile(
        fileName: String,
        text: String,
        fallbackTitle: String,
        lang: String = NO_LANG
    ): ImportResult {
        val stem = fileName.substringBeforeLast('.')
        return packLoader.importJsonl(
            packId = packIdFor(stem),
            title = stem.ifEmpty { fallbackTitle },
            lang = lang,
            text = text
        )
    }

    /**
     * Imports whatever the user brought, in whichever of the two shapes it is in.
     *
     * A deck used to have to be `.jsonl`: one JSON object per line, with token
     * arrays and character offsets in it. That is a format for a generator, not
     * for a person, and it made adding a deck the hardest thing in the app —
     * which for an app aimed at people who struggle to start is the worst
     * possible place to put the difficulty. The three-column format is the one
     * a model can be asked for and a person can read; `.jsonl` still imports so
     * that packs made with the tool in `tools/genpack` keep working.
     *
     * The shape is decided by looking at the text, not at the file name, because
     * a file arrives named anything at all and text pasted into the field has no
     * name in the first place.
     */
    suspend fun importText(
        fileName: String,
        text: String,
        fallbackTitle: String,
        lang: String = NO_LANG,
        appendTo: String? = null,
        inferLanguage: Boolean = true
    ): DeckImport {
        val header = "# Ikna MCP v1: "
        val firstLine = text.lineSequence().first()
        val stagedTitle = if (firstLine.startsWith(header)) {
            firstLine.removePrefix(header).trim().also {
                require(it.isNotEmpty() && it.length <= 200)
                require(text.lineSequence().drop(1).filter { row -> row.isNotBlank() }.take(1001).count() <= 1000)
            }
        } else null
        // Keep duplicate detection, existing membership and writes in one
        // transaction: concurrent imports must not replace an in-use deck.
        val caller = currentCoroutineContext()
        return database.inTransaction {
            val report = importPack(fileName, text, fallbackTitle, lang, appendTo, inferLanguage, stagedTitle)
            caller.ensureActive()
            report
        }
    }

    private suspend fun importPack(
        fileName: String,
        text: String,
        fallbackTitle: String,
        lang: String,
        appendTo: String?,
        inferLanguage: Boolean,
        stagedTitle: String? = null
    ): DeckImport {
        val into = appendTo?.let { requireNotNull(chunkDao.pack(it)) { "Deck no longer exists" } }
        val stagedAiImport = stagedTitle != null
        require(!stagedAiImport || appendTo == null || into?.title == stagedTitle)
        val stem = fileName.substringBeforeLast('.')
        // A deck being added to keeps its own name and its own language. The
        // name of the file a second portion happened to arrive in is not a
        // reason to rename a deck somebody is halfway through.
        val title = into?.title ?: stagedTitle ?: stem.ifEmpty { fallbackTitle }
        val deckLang = into?.lang ?: lang

        if (!stagedAiImport && SeedFormat.looksLikeJsonl(text)) {
            val packId = into?.id ?: packIdFor(stem)
            val result = if (into != null) packLoader.appendJsonl(into, text)
            else packLoader.importJsonl(packId, title, deckLang, text)
            return DeckImport(packId, result.installed, result.skipped, null)
        }

        val parse = SeedFormat.parse(text)
        val importLanguage = if (inferLanguage && into == null && deckLang == NO_LANG) {
            detectDeckLanguage(parse.rows.map { it.sentence }) ?: NO_LANG
        } else deckLang
        val packId = into?.id ?: manualTextPackId(stem, importLanguage, text)
        if (into == null && parse.rows.isNotEmpty()) {
            if (chunkDao.pack(packId) != null) {
                return DeckImport(packId, 0, 0, null, stagedAiImport = stagedAiImport, alreadyInstalled = true)
            }
            // Recognize a still-installed legacy deck only if the generated
            // card IDs and their contents all match. Its name alone is not proof.
            val legacyId = packIdFor(stem)
            val legacy = chunkDao.pack(legacyId)
            if (legacy != null && legacy.title == title && legacy.lang == importLanguage) {
                val expected = SeedFormat.chunks(legacyId, parse.rows)
                val stored = chunkDao.chunksForPack(legacyId).associateBy { it.id }
                if (stored.size == expected.size && expected.all { card ->
                        stored[card.id]?.let {
                            it.text == card.text && it.contextSentence == card.context && it.translation == card.translation &&
                                it.targetStart == card.targetStart && it.targetEnd == card.targetEnd
                        } == true
                    }) {
                    return DeckImport(legacyId, 0, 0, null, stagedAiImport = stagedAiImport, alreadyInstalled = true)
                }
            }
        }
        // Match SeedFormat.parse: differences in case don't make a new card.
        // Overlapping portions must not split one phrase's review history.
        val existing = if (into == null) emptyList() else chunkDao.chunksForPack(packId)
        val rows = if (into == null) parse.rows else {
            val known = existing.mapTo(HashSet()) { it.text.lowercase() }
            parse.rows.filterNot { it.phrase.lowercase() in known }
        }
        val skipped = parse.problems.size + (parse.rows.size - rows.size)
        if (rows.isEmpty()) {
            return DeckImport(packId, 0, skipped, parse.problems.firstOrNull(), stagedAiImport = stagedAiImport)
        }
        val result = packLoader.importChunks(
            packId = packId,
            title = title,
            lang = importLanguage,
            // A mixed-format deck can already contain a later numbered ID.
            source = SeedFormat.chunks(packId, rows, existing.size, existing.mapTo(HashSet()) { it.id }),
            skipped = skipped,
            append = into != null
        )
        // Only warnings about rows that actually landed. A portion added to an
        // existing deck drops the rows it already has, and quoting a line the
        // import skipped anyway would send someone to fix a card that is not there.
        val kept = rows.mapTo(HashSet()) { it.phrase }
        val flagged = parse.warnings.filter { warning ->
            parse.rows.any { it.phrase in kept && warning.text.contains(it.phrase) }
        }
        return DeckImport(
            packId = packId,
            installed = result.installed,
            skipped = skipped,
            firstProblem = parse.problems.firstOrNull(),
            flagged = flagged.size,
            firstWarning = flagged.firstOrNull(),
            stagedAiImport = stagedAiImport
        )
    }

    /**
     * A deck as text, in the same three columns the importer accepts.
     *
     * Sharing a deck is the only way content moves between two people here:
     * there is no account, no server and no permission to reach one. What comes
     * out is what a person could have typed, so the person receiving it can read
     * it, edit it, or feed it to a model, instead of trusting an opaque blob.
     *
     * A bar inside a field would split a column that is not meant to split, so
     * it is replaced by a slash rather than the line being dropped.
     */
    suspend fun exportText(packId: String): String =
        chunkDao.chunksForPack(packId).joinToString("\n") { c ->
            listOf(c.text, c.contextSentence, c.translation)
                .joinToString("|") { field ->
                    field.replace('|', '/').replace('\n', ' ').trim()
                }
        }

    private fun packIdFor(stem: String): String {
        val slug = stem.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifEmpty { "pack" }
        return "user-" + slug
    }

    companion object {
        /** "Known" for the deck counter: three weeks of predicted stability. */
        const val KNOWN_STABILITY_DAYS = 21.0

        /**
         * The longest a deck name may be.
         *
         * Not a database limit -- SQLite does not care -- but a list limit: the
         * row shows one line, so anything past this is a name the user cannot
         * read back and would have no way of knowing was truncated.
         */
        const val MAX_TITLE = 60
    }
}
