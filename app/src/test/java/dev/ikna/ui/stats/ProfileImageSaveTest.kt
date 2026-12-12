package dev.ikna.ui.stats

import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ProfileImageSaveTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun brokenWritesNeverPublishOrDeleteTheCurrentFile() = runBlocking {
        for (kind in ProfileImageKind.entries) {
            val dir = folder.newFolder(kind.directory)
            val old = File(dir, kind.prefix + "1.png").apply { writeText("old") }
            for (failure in listOf("declined", "exception", "empty", "settings", "cancelled")) {
                var current = old.absolutePath
                try {
                    val saved = saveProfileImage(folder.root, kind, { current }, { path ->
                        assertEquals("old", old.readText())
                        assertEquals("new", File(path).readText())
                        if (failure == "settings") throw IOException("preference write failed")
                        if (failure == "cancelled") throw CancellationException()
                        current = path
                    }) { out ->
                        if (failure != "empty") out.write("new".toByteArray())
                        if (failure == "exception") throw IOException("storage full")
                        failure != "declined"
                    }
                    assertNotEquals("cancelled", failure)
                    assertFalse(saved)
                } catch (_: CancellationException) {
                    assertEquals("cancelled", failure)
                }
                assertEquals(old.absolutePath, current)
                assertEquals("old", old.readText())
                assertEquals(listOf(old), dir.listFiles()?.toList())
            }
        }
    }

    @Test
    fun successfulSavePublishesCompleteFileBeforeRetiringOnlyPreviousCopy() = runBlocking {
        for (kind in ProfileImageKind.entries) {
            val dir = folder.newFolder(kind.directory)
            val old = File(dir, kind.prefix + "1.png").apply { writeText("old") }
            val other = File(dir, kind.prefix + "2.png").apply { writeText("other profile") }
            var current = old.absolutePath
            assertTrue(saveProfileImage(folder.root, kind, { current }, { path ->
                assertEquals("old", old.readText())
                assertEquals("new", File(path).readText())
                current = path
            }) { it.write("new".toByteArray()); true })
            assertFalse(old.exists())
            assertEquals("new", File(current).readText())
            assertEquals("other profile", other.readText())
        }
    }

    @Test
    fun unmanagedFilesAreNeverDeleted() = runBlocking {
        val outside = folder.newFile("avatar-1.png")
        val unrelated = File(folder.newFolder("avatars"), "avatar-custom.png")
        for (original in listOf(outside, unrelated)) {
            original.writeText("original")
            var current = original.absolutePath
            assertTrue(saveProfileImage(folder.root, ProfileImageKind.AVATAR, { current }, { current = it }) {
                it.write(1)
                true
            })
            assertNotEquals(original.absolutePath, current)
            assertEquals("original", original.readText())
        }
    }
}
