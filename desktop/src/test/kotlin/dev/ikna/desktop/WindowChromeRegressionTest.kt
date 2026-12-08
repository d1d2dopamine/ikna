package dev.ikna.desktop

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowChromeRegressionTest {
    @Test
    fun `maximized custom title bar is not draggable`() {
        val source = source("WindowTitleBar.kt")
        assertTrue(source.contains("if (state.placement == WindowPlacement.Floating)"))
        assertTrue(source.contains("WindowDraggableArea(modifier = titleModifier)"))
        assertTrue(source.contains("Box(modifier = titleModifier) { titleContent() }"))
    }

    @Test
    fun `saved window geometry uses floating bounds`() {
        val source = source("Main.kt")
        assertTrue(source.contains("geometryMemory.floatingSize"))
        assertTrue(source.contains("geometryMemory.floatingPosition"))
        assertTrue(source.contains("placementMemory.persisted(current)"))
    }

    @Test
    fun `window resize does not relaunch an effect for every bounds event`() {
        val source = source("Main.kt")
        assertTrue(source.contains("LaunchedEffect(windowState.placement)"))
        assertTrue(!source.contains("LaunchedEffect(windowState.placement, windowState.size, windowState.position)"))
    }

    @Test
    fun `restore bounds come from native resize acknowledgement`() {
        val source = source("Main.kt")
        assertTrue(source.contains("geometryMemory.requestRestore()"))
        assertTrue(source.contains("geometryMemory.restoreAfterNativeResize(window, windowState)"))
        assertTrue(source.contains("override fun componentResized(event: ComponentEvent)"))
        assertTrue(source.contains("window.removeComponentListener(listener)"))
        assertTrue(!source.contains("restoreAfterPlacement"))
    }

    @Test
    fun `offscreen recovery runs once on the native window path`() {
        val source = source("Main.kt")
        assertTrue(source.contains("recoverOffScreenWindow(window)"))
        assertTrue(source.contains("geometryMemory.forgetPosition()"))
        assertTrue(!source.contains("windowState.position, attachedScreenBounds"))
    }

    @Test
    fun `native resizable style stays stable across placement changes`() {
        val source = source("Main.kt")
        assertTrue(source.contains("WindowDecoration.Undecorated("))
        assertTrue(source.contains("IknaWindowResizeOverlay(windowState)"))
        assertTrue(source.contains("0.dp"))
        assertTrue(source.contains("resizable = true"))
        assertTrue(!source.contains("resizable = !customTitleBar || windowState.placement"))
    }

    @Test
    fun `resize overlay writes one bounds update and checks native placement`() {
        val source = source("WindowResizeOverlay.kt")
        assertTrue(source.contains("window.placement == WindowPlacement.Floating && !window.isMinimized"))
        assertTrue(source.contains("WindowBoundsEdits.applyIfChanged(window, WindowBoundsEdits.resize("))
        assertTrue(!source.contains("window.setLocation"))
        assertTrue(!source.contains("window.setSize"))
    }

    @Test
    fun `session header clears custom title bar and centers inside reading measure`() {
        val bar = source("WindowTitleBar.kt")
        val pane = source("SessionPane.kt")
        val chrome = source("PaneChrome.kt")
        val browse = source("BrowsePane.kt")
        assertTrue(bar.contains("internal const val WINDOWS_TITLE_BAR_HEIGHT = 38"))
        assertTrue(bar.contains("LocalDesktopTitleBarInset"))
        assertTrue(pane.contains("LocalDesktopTitleBarInset.current"))
        assertTrue(pane.contains(".padding(top = topChromeInset)"))
        assertTrue(pane.contains(".widthIn(max = 680.dp)"))
        assertTrue(!pane.contains(".fillMaxWidth().widthIn(max = 680.dp)"))
        assertTrue(chrome.contains("LocalDesktopTitleBarInset.current"))
        assertTrue(chrome.contains("top = topChromeInset"))
        assertTrue(browse.contains("LocalDesktopTitleBarInset.current"))
        assertTrue(browse.contains(".padding(top = topChromeInset)"))
    }

    @Test
    fun `desktop sound engine stops and flushes warm line between cues`() {
        val sound = repoFile("shared/src/desktopMain/kotlin/dev/ikna/ui/theme/PlatformSound.desktop.kt")
        assertTrue(sound.contains("tailSilence"))
        assertTrue(sound.contains("activeLine.flush()"))
        assertTrue(sound.contains("silenceLine(line)"))
        assertTrue(!sound.contains("activeLine.drain()"))
    }

    private fun source(name: String): String =
        repoFile("desktop/src/main/kotlin/dev/ikna/desktop/$name")

    private fun repoFile(relativePath: String): String {
        val start = File(System.getProperty("user.dir")).canonicalFile
        val file = generateSequence(start) { it.parentFile }
            .map { File(it, relativePath) }
            .firstOrNull { it.isFile }
            ?: error("Could not locate $relativePath from ${start.path}")
        return file.readText()
    }
}
