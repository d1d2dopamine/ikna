package dev.ikna.data.repo

import dev.ikna.data.db.ChunkDao
import dev.ikna.data.db.ChunkEntity
import dev.ikna.domain.governor.ScoredChunk
import java.nio.ByteBuffer
import java.security.MessageDigest

private const val START_SLOTS = 6
private const val START_WINDOW = 12
private val v2Pack = Regex("catalog-[a-z]{2,3}-[a-z]{2,3}-(everyday|knowledge|world)-(beginner|middle|advanced)")
private val v2Target = Regex("t2:[a-z]{2,3}:[0-9a-f]{16}")

internal fun ChunkEntity.isCatalogueV2Target(): Boolean =
    id.startsWith("t2:$lang:") && packId.startsWith("catalog-$lang-") &&
        v2Pack.matches(packId) && v2Target.matches(id)

/** Only relax frequency within the same deck, level and component difficulty. */
internal suspend fun ChunkDao.catalogueStart(
    ranked: List<ScoredChunk>,
    limit: Int,
    seed: Long
): List<ScoredChunk> {
    val selected = ranked.take(limit).toMutableList()
    val packs = selected.filter { it.chunk.isCatalogueV2Target() }.map { it.chunk.packId }.distinct()
    if (packs.isEmpty()) return selected
    val fresh = unstartedPacks(packs).toSet()
    if (fresh.isEmpty()) return selected

    // A shared target occupies a slot in more than one deck. Leave it where
    // the selector put it rather than changing another deck's first session.
    val candidates = ranked.indices.filter {
        val chunk = ranked[it].chunk
        chunk.packId in fresh && chunk.isCatalogueV2Target()
    }
    val links = membershipsFor(candidates.map { ranked[it].chunk.id }).groupBy { it.chunkId }
    val eligible = candidates.filter {
        val chunk = ranked[it].chunk
        val link = links[chunk.id]?.singleOrNull() ?: return@filter false
        link.packId == chunk.packId && link.primaryContextId != null && link.primaryMeaningId != null
    }
    val slots = eligible.takeWhile { it < selected.size }.take(START_SLOTS)
    if (slots.isEmpty()) return selected

    val digest = MessageDigest.getInstance("SHA-256")
    fun group(index: Int) = ranked[index].let { it.chunk.packId to it.prior }
    for ((cohort, positions) in slots.groupBy(::group)) {
        val pool = eligible.asSequence().filter { group(it) == cohort }.take(START_WINDOW)
            // A larger daily allowance may already have reserved positions 7–12.
            .filter { it >= selected.size || it in positions }
            .map { ranked[it] }
            .map { entry ->
                val key = "$seed\u0000${entry.chunk.packId}\u0000${entry.chunk.id}"
                ByteBuffer.wrap(digest.digest(key.toByteArray(Charsets.UTF_8))).long to entry
            }
            .sortedBy { it.first }
        positions.zip(pool.asIterable()).forEach { (slot, draw) -> selected[slot] = draw.second }
    }
    return selected
}
