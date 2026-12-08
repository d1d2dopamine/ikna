package dev.ikna.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
// Wildcard on purpose: Window, WindowState, application and the rest of the
// window vocabulary all live in this one package.
import androidx.compose.ui.window.*
import dev.ikna.data.prefs.FontStore
import dev.ikna.data.prefs.IknaSettings
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.resolveAppIconPalette
import kotlinx.coroutines.runBlocking
import java.awt.Desktop
import java.awt.Dimension
import java.awt.Component
import java.awt.Point
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.datatransfer.DataFlavor
import java.awt.dnd.DnDConstants
import java.awt.dnd.DropTarget
import java.awt.dnd.DropTargetAdapter
import java.awt.dnd.DropTargetDropEvent
import java.io.File
import java.io.PrintWriter
import java.io.RandomAccessFile
import java.io.StringWriter
import java.nio.channels.FileLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties
import javax.swing.JOptionPane
import kotlin.system.exitProcess
import kotlin.math.roundToInt

/**
 * Where the database, the settings, the log and an installed font live.
 *
 * On Windows that is the roaming application data folder, which Windows backs up
 * and moves with a profile. Anywhere else it is a dot folder in the home
 * directory, so the same code on Linux or macOS lands somewhere unsurprising.
 */
fun iknaHome(): File {
    // Development tooling may point the desktop process at an isolated home so
    // hot-reload experiments cannot touch the normal learner database/settings.
    // Packaged launches never set this variable and keep the ordinary location.
    val override = System.getenv("IKNA_HOME_OVERRIDE")?.takeIf { it.isNotBlank() }
    if (override != null) {
        return File(override).absoluteFile.also { it.mkdirs() }
    }

    val appData = System.getenv("APPDATA")
    val base = if (!appData.isNullOrBlank()) {
        File(appData, "Ikna")
    } else {
        File(System.getProperty("user.home") ?: ".", ".ikna")
    }
    base.mkdirs()
    return base
}

// ---------------------------------------------------------------------------
// The log.
//
// A packaged desktop application has nowhere to print to: there is no console
// behind the window, and jpackage's launcher answers a crash with a message box
// containing one line of text and no way to copy it. That is how the palette
// bug arrived -- a box that said "sun/misc/Unsafe" and nothing else. Everything
// that goes wrong from now on is written down first, in a file the user can be
// asked for, and only then shown.
// ---------------------------------------------------------------------------

private const val LOG_BYTES_KEPT = 256 * 1024

/** Set once at startup so the crash handlers can find the folder. */
private var logHome: File? = null

fun iknaLogFile(home: File): File {
    val folder = File(home, "logs")
    folder.mkdirs()
    return File(folder, "ikna-desktop.log")
}

fun logLine(text: String) {
    val home = logHome ?: return
    runCatching {
        val file = iknaLogFile(home)
        // Trimmed rather than rotated: one file is one thing to ask for, and a
        // quarter of a megabyte is several sessions of history.
        if (file.length() > LOG_BYTES_KEPT) {
            val kept = file.readText().takeLast(LOG_BYTES_KEPT / 2)
            file.writeText(kept)
        }
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(Date())
        file.appendText(stamp + "  " + text + "\n")
    }
}

private fun traceOf(error: Throwable): String {
    val writer = StringWriter()
    error.printStackTrace(PrintWriter(writer))
    return writer.toString()
}

/**
 * What the user sees when something escapes.
 *
 * The name of the failure and the path of the log, in the interface language.
 * Not a stack trace: the trace is in the file, and a wall of frames in a modal
 * box tells nobody anything.
 */
fun reportCrash(where: String, error: Throwable) {
    val home = logHome
    logLine("CRASH in " + where + "\n" + traceOf(error))
    runCatching {
        val path = if (home == null) "" else "\n\n" + iknaLogFile(home).absolutePath
        val name = error::class.java.simpleName + ": " + (error.message ?: "")
        JOptionPane.showMessageDialog(
            null,
            S.t("pc.013") + path + "\n\n" + name.trim().take(300),
            "Ikna",
            JOptionPane.ERROR_MESSAGE
        )
    }
}

/**
 * The AWT event thread's own escape hatch.
 *
 * Swing does not route an exception thrown inside an event to the thread's
 * default handler; it looks for a class named by this property and calls
 * handle(Throwable) on it, reflectively, which is why the class is public, has
 * a constructor taking nothing, and is kept by name in compose-desktop.pro.
 */
class AwtCrashHandler {
    fun handle(error: Throwable) {
        reportCrash("awt-event-thread", error)
    }
}

private fun installCrashHandlers(home: File) {
    logHome = home
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, error ->
        reportCrash(thread.name, error)
        previous?.uncaughtException(thread, error)
    }
    System.setProperty("sun.awt.exception.handler", AwtCrashHandler::class.java.name)
}

// ---------------------------------------------------------------------------
// One window per computer.
// ---------------------------------------------------------------------------

/** Held for the lifetime of the process on purpose; releasing it frees the lock. */
private var instanceLock: FileLock? = null

private fun claimSingleInstance(home: File): Boolean = runCatching {
    val channel = RandomAccessFile(File(home, "ikna.lock"), "rw").channel
    val lock = channel.tryLock()
    if (lock == null) {
        channel.close()
        false
    } else {
        instanceLock = lock
        true
    }
    // A filesystem that cannot lock is not a reason to refuse to start.
}.getOrDefault(true)

// ---------------------------------------------------------------------------
// Window geometry.
//
// A desktop application that opens at the same size in the middle of the screen
// every morning is a phone application in a window. Where it was put and how big
// it was made is a decision the user already took.
// ---------------------------------------------------------------------------

// The floor of the window, in the same units the window state is written in.
//
// Not a taste: it is the width at which every part still has the room its own
// content needs -- 300dp for the deck column and its bottom bar of five
// buttons, one for the rule, and what is left for the pane beside it, which is
// never less than the 720dp column the panes cap themselves at minus their
// insets. The height is the header, the progress line, a card worth drawing and
// the bottom bar, with nothing pushed off the bottom edge.
private const val MIN_WINDOW_WIDTH = 1000
private const val MIN_WINDOW_HEIGHT = 660

private class Geometry(
    val size: DpSize,
    val position: WindowPosition,
    val placement: WindowPlacement
)

private class WindowGeometryMemory(initial: Geometry) {
    var floatingSize: DpSize = initial.size
        private set
    var floatingPosition: WindowPosition = initial.position
        private set
    private val restore = WindowBoundsEdits.Restore()

    fun capture(state: WindowState) {
        // A placement transition rewrites WindowState.size/position. Never let
        // those transient maximized/fullscreen bounds replace the last real
        // floating bounds while Restore is still settling.
        if (restore.isPending) return
        floatingSize = state.size
        floatingPosition = state.position
    }

    fun requestRestore() {
        restore.request(
            Dimension(floatingSize.width.value.roundToInt(), floatingSize.height.value.roundToInt()),
            if (floatingPosition.isSpecified) {
                Point(floatingPosition.x.value.roundToInt(), floatingPosition.y.value.roundToInt())
            } else null
        )
    }

    fun cancelRestore() {
        restore.cancel()
    }

    /** Drop a saved monitor position after the monitor layout made it unusable. */
    fun forgetPosition() {
        floatingPosition = WindowPosition.PlatformDefault
    }

    @OptIn(ExperimentalComposeUiApi::class)
    fun restoreAfterNativeResize(window: ComposeWindow, state: WindowState) {
        val bounds = restore.afterNativeResize(
            window.bounds,
            state.placement == WindowPlacement.Floating,
            window.placement == WindowPlacement.Floating,
            window.isMinimized
        ) ?: return
        // One native write. Compose's listeners observe it; do not also write
        // state.size and state.position, which would create another update path.
        WindowBoundsEdits.applyIfChanged(window, bounds)
    }
}

private fun WindowPlacement.asDesktopPlacement(): DesktopWindowPlacement = when (this) {
    WindowPlacement.Floating -> DesktopWindowPlacement.FLOATING
    WindowPlacement.Maximized -> DesktopWindowPlacement.MAXIMIZED
    WindowPlacement.Fullscreen -> DesktopWindowPlacement.FULLSCREEN
}

private fun DesktopWindowPlacement.asComposePlacement(): WindowPlacement = when (this) {
    DesktopWindowPlacement.FLOATING -> WindowPlacement.Floating
    DesktopWindowPlacement.MAXIMIZED -> WindowPlacement.Maximized
    DesktopWindowPlacement.FULLSCREEN -> WindowPlacement.Fullscreen
}

private fun geometryFile(home: File) = File(home, "window.properties")

private fun loadGeometry(home: File): Geometry {
    val fallback = Geometry(
        size = DpSize(1180.dp, 800.dp),
        position = WindowPosition.PlatformDefault,
        placement = WindowPlacement.Floating
    )
    val file = geometryFile(home)
    if (!file.exists()) return fallback
    return runCatching {
        val properties = Properties()
        file.inputStream().use { properties.load(it) }
        val width = properties.getProperty("width")?.toFloatOrNull() ?: 1180f
        val height = properties.getProperty("height")?.toFloatOrNull() ?: 800f
        val x = properties.getProperty("x")?.toFloatOrNull()
        val y = properties.getProperty("y")?.toFloatOrNull()
        val maximized = properties.getProperty("maximized") == "true"
        Geometry(
            // Clamped: a window restored at 200 by 100, or at a position on a
            // screen that is no longer attached, is a window nobody can use.
            size = DpSize(
                width.coerceIn(MIN_WINDOW_WIDTH.toFloat(), 6000f).dp,
                height.coerceIn(MIN_WINDOW_HEIGHT.toFloat(), 4000f).dp
            ),
            position = if (x == null || y == null || x < -3000f || y < -3000f) {
                WindowPosition.PlatformDefault
            } else {
                WindowPosition(x.dp, y.dp)
            },
            placement = if (maximized) WindowPlacement.Maximized else WindowPlacement.Floating
        )
    }.getOrDefault(fallback)
}

private fun saveGeometry(
    home: File,
    size: DpSize,
    position: WindowPosition,
    placement: DesktopWindowPlacement
) {
    runCatching {
        val properties = Properties()
        properties.setProperty("width", size.width.value.toString())
        properties.setProperty("height", size.height.value.toString())
        if (position.isSpecified) {
            properties.setProperty("x", position.x.value.toString())
            properties.setProperty("y", position.y.value.toString())
        }
        properties.setProperty(
            "maximized",
            (placement == DesktopWindowPlacement.MAXIMIZED).toString()
        )
        geometryFile(home).outputStream().use { properties.store(it, "Ikna window") }
    }
}

// ---------------------------------------------------------------------------
// The self test.
//
// Run by CI on the packaged application, with --selftest, before anything is
// uploaded. It does the two things that only fail once the runtime image has
// been trimmed: it opens the database, and it writes a setting. The palette
// crash was a write on a runtime image with no jdk.unsupported in it -- this
// would have caught it on the build machine, in the job that produced it.
// ---------------------------------------------------------------------------

/**
 * Said twice: once to the console for a person running this by hand, once to
 * the log for the packaged launcher, which has no console to say it to.
 */
private fun say(text: String) {
    println(text)
    logLine(text)
}

private fun selfTest(home: File): Int = try {
    logHome = home
    // The class that was missing. Named here so a broken runtime image fails
    // with a sentence rather than with a message box the CI machine has nobody
    // to show to.
    Class.forName("sun.misc.Unsafe")
    say("selftest: sun.misc.Unsafe present")

    runBlocking {
        val container = DesktopContainer(home)
        container.install()
        val before = container.settings.current()
        // A real write through DataStore, protobuf and Unsafe. Same value, so
        // running the test changes nothing.
        container.settings.setPalette(before.paletteId)
        container.settings.setAnimations(before.animations)
        val after = container.settings.current()
        check(after.paletteId == before.paletteId) { "settings did not round-trip" }

        val decks = container.deckRepository.decks()
        val plan = container.learningRepository.buildSession(deckId = null)
        say(
            "selftest: decks=" + decks.size +
                " cards=" + plan.cards.size +
                " palette=" + after.paletteId
        )
    }
    say("selftest: ok")
    0
} catch (error: Throwable) {
    System.err.println("selftest: FAILED")
    error.printStackTrace()
    logLine("selftest: FAILED\n" + traceOf(error))
    1
}

@OptIn(ExperimentalComposeUiApi::class)
fun main(args: Array<String>) {
    awaitPreviousProcess(args)
    if (args.any { it == "--selftest" }) {
        // Where the test runs is an input, because the packaged launcher is a
        // windowed program: nothing it prints reaches a console, so the build
        // machine reads the result out of the log file and has to be told where
        // that file will be.
        val chosen = System.getenv("IKNA_SELFTEST_HOME")?.takeIf { it.isNotBlank() }
        val sandbox =
            if (chosen != null) File(chosen)
            else File(System.getProperty("java.io.tmpdir"), "ikna-selftest")
        sandbox.mkdirs()
        FontStore.baseDir = sandbox
        exitProcess(selfTest(sandbox))
    }

    val home = iknaHome()
    installCrashHandlers(home)
    WindowsFramePacing.configure(System.getProperty("os.name"), System.getProperties())

    // The window is drawn before any setting has been read, and the two dialogs
    // below can happen before that too, so the language starts as the computer's
    // own. IknaDesktopApp switches it to the chosen one as soon as the settings
    // arrive.
    S.apply("system")

    if (!claimSingleInstance(home)) {
        logLine("second instance refused")
        runCatching {
            JOptionPane.showMessageDialog(
                null,
                S.t("pc.012"),
                "Ikna",
                JOptionPane.INFORMATION_MESSAGE
            )
        }
        exitProcess(0)
    }

    logLine(
        "start  java=" + System.getProperty("java.version") +
            "  os=" + System.getProperty("os.name") +
            "  home=" + home.absolutePath
    )

    // FontStore is a singleton with no constructor, so the folder it writes an
    // installed font into has to be set before anything reads a font. IknaApp
    // does the same thing in onCreate on Android.
    FontStore.baseDir = home

    val container = DesktopContainer(home)

    // The database is opened here, before Compose is touched and before a
    // window exists. That ordering is a fix, not a preference.
    //
    // The SQLite that Room talks to is a prebuilt native library with its own
    // copy of the C++ standard library compiled into it. Skia loads the
    // system libstdc++ into the same process while the first frame is being
    // prepared, and from that moment the dynamic linker is free to answer the
    // SQLite library's own calls with the system implementation instead. The
    // two disagree about how a std::string is laid out, so the next statement
    // executed dies with SIGSEGV inside the SQLite library about a second
    // after launch -- which is the crash Linux users saw, and the reason
    // --selftest, which never opens a window, always passed.
    //
    // Opening the database while it is still the only C++ runtime in the
    // process resolves its symbols against itself; AppRun sets LD_BIND_NOW so
    // that resolution is final rather than deferred to the first call. The
    // deck installation also stops competing with the first frame, which is
    // where it never belonged.
    runBlocking {
        runCatching { container.install() }
            .onFailure { error ->
                logLine("install failed: " + error)
                // Never expose a partly reseeded sandbox as a successful scenario.
                if (container.isDeveloperMode) throw error
            }
    }
    // Plain object rather than remembered state: it is created once, before the
    // composition exists, because the menu bar and the window's key handler both
    // need to reach the same screen state the shell is drawing from.
    var restartArranged = false
    val ui = DesktopUi()
    val geometry = loadGeometry(home)
    val customTitleBar = TitleBarClicks.useCustomTitleBar(System.getProperty("os.name"))

    application {
        val windowSettings by container.settings.flow.collectAsState(initial = IknaSettings())
        val appIconPalette = remember(
            windowSettings.appIconId,
            windowSettings.paletteId,
            windowSettings.theme,
            windowSettings.customBackground,
            windowSettings.customInk,
            windowSettings.customMuted,
            windowSettings.customAccent
        ) { resolveAppIconPalette(windowSettings) }
        val appIconPainter = remember(appIconPalette) { renderDesktopWindowIconPainter(appIconPalette) }

        val windowState = rememberWindowState(
            size = geometry.size,
            position = geometry.position,
            placement = geometry.placement
        )
        val geometryMemory = remember { WindowGeometryMemory(geometry) }
        val placementMemory = remember { WindowPlacementMemory(geometry.placement.asDesktopPlacement()) }
        // Plain measurements: observing root layout must not recompose the UI.
        val frameLayout = remember { WindowFrameLayout() }

        // WindowState.size/position change for every native resize/move event. Do
        // not key an effect on them: doing so cancels and relaunches a coroutine
        // for every pixel while the user drags an edge, which made the window
        // itself feel much heavier than the UI it contains. Floating bounds are
        // captured only at the transitions that can destroy them, and on close.
        LaunchedEffect(windowState.placement) {
            val placement = windowState.placement.asDesktopPlacement()
            placementMemory.observe(placement)
        }

        val toggleMaximize: () -> Unit = {
            val current = windowState.placement.asDesktopPlacement()
            if (current == DesktopWindowPlacement.FLOATING) geometryMemory.capture(windowState)
            val target = placementMemory.toggleMaximize(current)
            if (target == DesktopWindowPlacement.FLOATING) geometryMemory.requestRestore()
            else geometryMemory.cancelRestore()
            // Only a native resize acknowledgement may restore floating bounds.
            windowState.placement = target.asComposePlacement()
        }
        val toggleFullscreen: () -> Unit = {
            val current = windowState.placement.asDesktopPlacement()
            if (current == DesktopWindowPlacement.FLOATING) geometryMemory.capture(windowState)
            val target = placementMemory.toggleFullscreen(current)
            if (target == DesktopWindowPlacement.FLOATING) geometryMemory.requestRestore()
            else geometryMemory.cancelRestore()
            windowState.placement = target.asComposePlacement()
        }
        val closeWindow: () -> Unit = {
            val current = windowState.placement.asDesktopPlacement()
            if (current == DesktopWindowPlacement.FLOATING) geometryMemory.capture(windowState)
            saveGeometry(
                home,
                geometryMemory.floatingSize,
                geometryMemory.floatingPosition,
                placementMemory.persisted(current)
            )
            logLine("exit")
            exitApplication()
        }
        Window(
            onCloseRequest = closeWindow,
            decoration = if (customTitleBar) {
                // Use the identical edge zones below with a single setBounds
                // per step. The pinned Compose resizer calls setLocation then
                // setSize, exposing intermediate bounds on left/top drags.
                WindowDecoration.Undecorated(resizerThickness = 0.dp)
            } else {
                WindowDecoration.SystemDefault
            },
            resizable = true,
            title = if (container.isDeveloperMode) "Ikna · DEV" else "Ikna",
            // Live window and taskbar icon: follows the chosen app-icon colour
            // while Ikna is open (the packaged .ico remains the default Coffee mark).
            icon = appIconPainter,
            state = windowState,
            onKeyEvent = { event -> handleWindowKey(event, ui, toggleFullscreen, closeWindow) }
        ) {
            androidx.compose.runtime.LaunchedEffect(container) {
                container.deviceSync.setForeground(true)
                try { kotlinx.coroutines.awaitCancellation() }
                finally { kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                    container.deviceSync.setForeground(false)
                } }
            }
            DisposableEffect(window) {
                val surfaceSynchronization = if (customTitleBar) {
                    installWindowSurfaceSynchronization(
                        window, frameLayout, if (container.isDeveloperMode) home else null
                    )
                } else null
                val listener = object : ComponentAdapter() {
                    override fun componentResized(event: ComponentEvent) {
                        geometryMemory.restoreAfterNativeResize(window, windowState)
                    }
                }
                window.addComponentListener(listener)
                logLine("window immediate-vsync=" + System.getProperty(WindowsFramePacing.IMMEDIATE_VSYNC) +
                    " renderApi=" + window.renderApi)
                onDispose {
                    window.removeComponentListener(listener)
                    surfaceSynchronization?.close()
                }
            }
            // Compose has no minimum size of its own: the window state only says
            // how big the window opens, and after that the frame can be dragged
            // down to a strip in which the deck column, the rule and the pane
            // divide two hundred pixels between them, every caption wraps onto
            // three lines and every number moves. AWT holds the limit, so the
            // layout is never asked to draw itself smaller than it can be drawn.
            LaunchedEffect(window, appIconPalette) {
                window.iconImages = renderDesktopWindowIconImages(appIconPalette)
            }
            LaunchedEffect(window) {
                window.minimumSize = Dimension(
                    MIN_WINDOW_WIDTH,
                    MIN_WINDOW_HEIGHT + if (customTitleBar) WINDOWS_TITLE_BAR_HEIGHT else 0
                )
                if (windowState.placement == WindowPlacement.Floating && recoverOffScreenWindow(window)) {
                    // Keep the repaired native location for this session, but do
                    // not write the stale coordinates back if the user closes
                    // before Compose reports the native move into WindowState.
                    geometryMemory.forgetPosition()
                    logLine("window position repaired after display-layout change")
                }
                installDropTarget(window, ui)
            }
            Box(Modifier.fillMaxSize().onSizeChanged { size ->
                frameLayout.observeComposeSize(size.width, size.height)
            }) {
                val profileRestart by container.profileRestartGate.required.collectAsState()
                val titleBarInset = if (customTitleBar && windowState.placement != WindowPlacement.Fullscreen) {
                    WINDOWS_TITLE_BAR_HEIGHT.dp
                } else {
                    0.dp
                }
                if (profileRestart) {
                    dev.ikna.ui.settings.ProfileRestartScreen(container.profileRestartGate, onClose = closeWindow)
                } else CompositionLocalProvider(LocalDesktopTitleBarInset provides titleBarInset) {
                    IknaDesktopApp(
                        container = container,
                        ui = ui,
                        onRestartRequested = {
                            if (!restartArranged) {
                                arrangeDesktopRestart(home)
                                restartArranged = true
                                closeWindow()
                            }
                        },
                        onQuitForUpdate = closeWindow,
                        titleBar = { palette, showWordmark ->
                            if (customTitleBar && windowState.placement != WindowPlacement.Fullscreen) {
                                IknaWindowTitleBar(
                                    windowState,
                                    palette,
                                    closeWindow,
                                    toggleMaximize,
                                    showWordmark
                                )
                            }
                        }
                    )
                }
                if (customTitleBar) IknaWindowResizeOverlay(windowState)
            }
        }
    }
}

/**
 * Dropping a file on the window.
 *
 * The alternative is finding the same file twice: once in the folder you dragged
 * it from, and again in a file dialog. Handled through AWT rather than Compose
 * because the window is an AWT frame underneath and the drop carries a real
 * java.io.File -- Compose's own drag target would hand back a transferable to
 * unwrap anyway.
 *
 * The drop only names the file and opens the screen that knows what to do with
 * it; the import itself belongs to that screen, which is where its report and
 * its refusals already live. Nothing is imported without a screen showing it.
 */
private fun installDropTarget(frame: Component, ui: DesktopUi) {
    runCatching {
        DropTarget(frame, DnDConstants.ACTION_COPY, object : DropTargetAdapter() {
            override fun drop(event: DropTargetDropEvent) {
                runCatching {
                    event.acceptDrop(DnDConstants.ACTION_COPY)
                    val dropped = event.transferable
                        .getTransferData(DataFlavor.javaFileListFlavor) as? List<*>
                    // The first file of a kind there is a screen for. Dropping a
                    // folder of forty files is not a request for forty imports.
                    val file = dropped.orEmpty()
                        .filterIsInstance<File>()
                        .firstOrNull { it.isFile && DesktopDrop.accepts(it) }
                    if (file != null) {
                        DesktopDrop.pending = file
                        val name = file.name.lowercase()
                        val target = when {
                            name.endsWith(".apkg") || name.endsWith(".colpkg") ->
                                Pane.ANKI
                            // A saved bundle restores. A .jsonl stays
                            // with the deck importer: that is what it
                            // usually is, and the restore screen has a
                            // picker of its own for the other case.
                            name.endsWith(IknaBundle.EXTENSION) -> Pane.BACKUP
                            else -> Pane.ADD
                        }
                        ui.show(target)
                    }
                    event.dropComplete(true)
                }.onFailure { error ->
                    logLine("drop failed: " + error)
                    runCatching { event.dropComplete(false) }
                }
            }
        })
    }.onFailure { error -> logLine("drop target unavailable: " + error) }
}

fun openFolder(home: File) {
    runCatching {
        if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(home)
    }.onFailure { error -> logLine("could not open the data folder: " + error) }
}

/**
 * Window-level keys.
 *
 * Only the ones that belong to the application as a whole. Everything a card
 * responds to -- space, the answer arrows and undo -- stays inside the session,
 * where it can be read next to the thing it acts on.
 */
private fun handleWindowKey(
    event: KeyEvent,
    ui: DesktopUi,
    toggleFullscreen: () -> Unit,
    closeWindow: () -> Unit
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    if (event.key == Key.Escape) {
        if (ui.showShortcuts) {
            ui.showShortcuts = false
            return true
        }
        return when (ui.pane) {
            Pane.SESSION -> false
            Pane.ANKI, Pane.CATALOG -> { ui.show(Pane.ADD); true }
            Pane.BACKUP -> { ui.show(Pane.SETTINGS); true }
            else -> { ui.show(Pane.SESSION); true }
        }
    }
    if (event.key == Key.F11) {
        toggleFullscreen()
        return true
    }
    if (event.key == Key.F1) {
        ui.showShortcuts = !ui.showShortcuts
        return true
    }
    if (!event.isCtrlPressed) return false
    return when (event.key) {
        Key.One -> { ui.show(Pane.SESSION); true }
        Key.Two -> {
            if (ui.openDeck == null && ui.sessionDeck != null) {
                ui.openDeck = ui.sessionDeck
            }
            ui.show(Pane.DECK)
            true
        }
        Key.Three -> { ui.show(Pane.STATS); true }
        Key.Four -> { ui.show(Pane.SETTINGS); true }
        Key.Comma -> { ui.show(Pane.SETTINGS); true }
        Key.B -> {
            if (ui.pane == Pane.SESSION) {
                ui.studyDecksCollapsed = !ui.studyDecksCollapsed
            }
            true
        }
        Key.K, Key.F -> { ui.show(Pane.SEARCH); true }
        Key.N -> { ui.show(Pane.ADD); true }
        Key.Q -> { closeWindow(); true }
        else -> false
    }
}
