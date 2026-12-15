package dev.ikna.data.repo

import java.nio.ByteBuffer
import java.security.MessageDigest

/** A fresh text import cannot claim an older deck's positional card IDs. */
internal fun manualTextPackId(stem: String, language: String, text: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    for (field in listOf(stem, language, text.replace("\r\n", "\n").replace('\r', '\n'))) {
        val bytes = field.encodeToByteArray()
        digest.update(ByteBuffer.allocate(Int.SIZE_BYTES).putInt(bytes.size).array())
        digest.update(bytes)
    }
    // A delimiter the old slug generator never emitted prevents legacy ID collisions.
    return "user-text:" + digest.digest().joinToString("") { "%02x".format(it) }
}
