package dev.ikna.data.catalog

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CatalogIndexContractTest {
    private val id = "en-ru-everyday-beginner"
    private val deck = CatalogDeck(
        id, "DEV", "en", "ru", level = "beginner", collection = "everyday",
        file = "$id.jsonl.gz", chunkCount = 1, sourceFamily = "source",
        licence = "CC BY 4.0", attribution = "DEV contributors", sources = listOf("DEV")
    )
    private val source = CatalogSourceFamily(
        "source", "DEV", licence = deck.licence, attribution = deck.attribution
    )
    private val index = CatalogIndex(
        version = 2, catalogueVersion = 2, decks = listOf(deck),
        targetIdentity = CatalogTargetIdentity(2, "nfkc-casefold-exact"),
        collections = listOf(CatalogCollection("everyday", "Everyday")),
        sourceFamilies = listOf(source)
    )

    @Test
    fun thinDeckAndLegacyJsonlRemainReadable() {
        assertTrue(index.canInstallDecks())
        assertTrue(index.copy(decks = listOf(deck.copy(file = "$id.jsonl"))).canInstallDecks())
        val old = CatalogDeck("en-ru-beginner", "Old", "en", "ru")
        assertTrue(CatalogIndex(decks = listOf(old)).canInstallDecks())
        assertFalse(CatalogIndex(decks = listOf(old, old.copy(id = "EN/RU beginner"))).canInstallDecks())
    }

    @Test
    fun membershipAndAssetCannotPointAtAnotherPack() {
        assertFalse(index.copy(decks = emptyList()).canInstallDecks())
        assertFalse(index.copy(decks = listOf(deck, deck)).canInstallDecks())
        val old = "en-ru-beginner"
        val mismatches = listOf(
            deck.copy(id = old, file = "$old.jsonl.gz"),
            deck.copy(file = "another.jsonl.gz"),
            deck.copy(meaningLang = "es"),
            deck.copy(id = "EN-ru-everyday-beginner", lang = "EN", file = "EN-ru-everyday-beginner.jsonl.gz"),
            deck.copy(sourceFamily = "unknown"),
            deck.copy(chunkCount = 0),
            deck.copy(licence = ""),
            deck.copy(attribution = " "),
            deck.copy(sources = emptyList())
        )
        for (invalid in mismatches) {
            assertFalse(index.copy(decks = listOf(invalid)).canInstallDecks(), invalid.toString())
        }
    }

    @Test
    fun onlyPlainJsonlCanFallBackToANetworkPreview() {
        assertNull(deck.previewRangeUrl())
        assertNull(deck.copy(file = "$id.jsonl", compression = "gzip").previewRangeUrl())
        assertEquals(CATALOG_BASE_URL + "$id.jsonl", deck.copy(file = "$id.jsonl").previewRangeUrl())
    }

    @Test
    fun publishedIdentityAndCreditsMustResolveUnambiguously() {
        assertFalse(index.copy(targetIdentity = null).canInstallDecks())
        assertFalse(index.copy(targetIdentity = CatalogTargetIdentity(2, "unknown")).canInstallDecks())
        assertFalse(index.copy(collections = emptyList()).canInstallDecks())
        assertFalse(index.copy(collections = index.collections + index.collections).canInstallDecks())
        assertFalse(index.copy(sourceFamilies = listOf(source, source)).canInstallDecks())
        assertFalse(index.copy(sourceFamilies = listOf(source.copy(attribution = ""))).canInstallDecks())
        assertFalse(index.copy(sourceFamilies = listOf(source.copy(licence = ""))).canInstallDecks())
    }
}
