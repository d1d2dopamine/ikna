package dev.ikna.desktop

import dev.ikna.data.update.DesktopUpdatePackage
import dev.ikna.data.update.DesktopUpdateRelease
import dev.ikna.data.update.MAIN_STABLE_TAG
import dev.ikna.data.update.UpdateAsset
import dev.ikna.data.update.pickDesktopAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DesktopUpdateAssetsTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun asset(name: String, tag: String = "v0.12.0-press") = UpdateAsset(
        name, "https://github.com/d1d2dopamine/ikna/releases/download/$tag/$name", 100
    )

    @Test
    fun `Windows offers installer and portable for both release naming styles`() {
        val setup = asset("ikna-windows-x64-setup.exe")
        for (portable in listOf(asset("ikna-windows-x64-portable.zip"), asset("ikna-v0.11.0-press-windows-x64.zip"))) {
            assertEquals(
                mapOf(DesktopUpdatePackage.WINDOWS_SETUP to setup, DesktopUpdatePackage.WINDOWS_PORTABLE to portable),
                pickDesktopAssets(listOf(asset("ikna.apk"), portable, setup), "Windows 11", "amd64")
            )
        }
    }

    @Test
    fun `Linux offers its own trusted package on supported hardware`() {
        val image = asset("ikna-linux-x86_64.AppImage")
        val wrongOrigin = image.copy(url = "https://github.com/another/ikna/releases/download/version/ikna-linux-x86_64.AppImage")
        val assets = listOf(wrongOrigin, asset("ikna-windows-x64-setup.exe"), image)
        assertEquals(mapOf(DesktopUpdatePackage.LINUX_APPIMAGE to image), pickDesktopAssets(assets, "Linux", "x86_64"))
        assertTrue(pickDesktopAssets(assets, "Linux", "aarch64").isEmpty())
    }

    @Test
    fun `main-stable prerelease assets pass origin validation and pick silent install target`() {
        val setup = asset("ikna-windows-x64-setup.exe", MAIN_STABLE_TAG)
        val portable = asset("ikna-windows-x64-portable.zip", MAIN_STABLE_TAG)
        assertTrue(isTrustedReleaseAssetUrl(setup.url))
        assertFalse(isTrustedReleaseAssetUrl("https://evil.example/ikna-windows-x64-setup.exe"))

        val release = DesktopUpdateRelease(
            version = "main · b4797bf",
            notes = "",
            packages = mapOf(
                DesktopUpdatePackage.WINDOWS_SETUP to setup,
                DesktopUpdatePackage.WINDOWS_PORTABLE to portable
            ),
            tag = MAIN_STABLE_TAG,
            isMainCommit = true
        )

        val nsisDir = tempFolder.newFolder("nsis-install")
        val nsisExe = File(nsisDir, "Ikna.exe").apply { writeText("exe") }
        File(nsisDir, ".ikna-install-root").writeText("marker")
        val nsisTarget = resolveDesktopUpdateTarget(release, osName = "Windows 11", packagedLauncher = nsisExe.absolutePath)
        assertNotNull(nsisTarget)
        assertEquals(DesktopInstallKind.WINDOWS_NSIS, nsisTarget!!.installKind)
        assertEquals(nsisDir, nsisTarget.installTarget)

        val portableDir = tempFolder.newFolder("portable-install")
        val portableExe = File(portableDir, "Ikna.exe").apply { writeText("exe") }
        File(portableDir, "app").mkdirs()
        File(portableDir, "runtime").mkdirs()
        val portableTarget = resolveDesktopUpdateTarget(release, osName = "Windows 11", packagedLauncher = portableExe.absolutePath)
        assertNotNull(portableTarget)
        assertEquals(DesktopInstallKind.WINDOWS_PORTABLE, portableTarget!!.installKind)
        assertEquals(portableDir, portableTarget.installTarget)
    }

    @Test
    fun `Windows NSIS silent update script uses silent relaunch flags and unquoted D`() {
        val script = buildWindowsNsisUpdateScript()
        assertTrue(script.contains("/S /RELAUNCH=1 /D="))
        assertTrue(script.contains("CreateNoWindow"))
    }
}
