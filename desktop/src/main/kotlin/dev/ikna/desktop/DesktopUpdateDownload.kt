package dev.ikna.desktop

import dev.ikna.data.update.DesktopUpdatePackage
import dev.ikna.data.update.DesktopUpdateRelease
import dev.ikna.data.update.UpdateAsset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale
import java.util.zip.ZipInputStream

internal const val DESKTOP_UPDATE_DIR: String = "updates"
private const val CONNECT_TIMEOUT_MS = 15_000
private const val READ_TIMEOUT_MS = 60_000
private const val BUFFER_BYTES = 64 * 1024
private const val MAX_UPDATE_BYTES: Long = 500L * 1024L * 1024L
private const val NSIS_MARKER_FILE = ".ikna-install-root"

internal enum class DesktopInstallKind {
    WINDOWS_NSIS,
    WINDOWS_PORTABLE,
    LINUX_APPIMAGE,
    MANUAL_DOWNLOAD
}

internal data class DesktopUpdateTarget(
    val packageKind: DesktopUpdatePackage,
    val asset: UpdateAsset,
    val installKind: DesktopInstallKind,
    val installTarget: File?
)

internal enum class DesktopApplyOutcome {
    /** Detached updater launched; caller should close the running application cleanly. */
    HANDOFF_QUIT,
    /** Downloaded to disk, opened containing folder for manual completion. */
    OPENED_FOLDER,
    /** Failed to prepare or start installation. */
    FAILED
}

internal fun desktopProgressFraction(read: Long, total: Long): Float {
    if (total <= 0L || read <= 0L) return 0f
    return (read.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

internal fun desktopProgressPercent(read: Long, total: Long): Int =
    (desktopProgressFraction(read, total) * 100f).toInt().coerceIn(0, 100)

internal fun safeDesktopUpdateFileName(assetName: String, fallback: String): String {
    val plain = assetName.substringBefore('?').substringBefore('#').substringAfterLast('/')
    val safe = plain.filter { it.isLetterOrDigit() || it == '.' || it == '-' || it == '_' }
    return if (safe.length > 4 && !safe.startsWith('.')) safe else fallback
}

internal fun isTrustedReleaseAssetUrl(url: String): Boolean {
    val uri = runCatching { URI(url) }.getOrNull() ?: return false
    return uri.scheme == "https" &&
        uri.host == "github.com" &&
        uri.path.startsWith("/d1d2dopamine/ikna/releases/download/")
}

/**
 * Picks the exact release package and silent installation strategy for the running desktop binary.
 */
internal fun resolveDesktopUpdateTarget(
    release: DesktopUpdateRelease,
    osName: String = System.getProperty("os.name").orEmpty(),
    packagedLauncher: String? = System.getProperty("jpackage.app-path"),
    appImageEnv: String? = System.getenv("APPIMAGE")
): DesktopUpdateTarget? {
    val os = osName.lowercase(Locale.ROOT)
    return when {
        os.startsWith("windows") -> {
            val launcherFile = packagedLauncher?.takeIf { it.isNotBlank() }?.let(::File)
            val appDir = launcherFile?.takeIf { it.isFile }?.parentFile
            val isNsisInstall = appDir != null && File(appDir, NSIS_MARKER_FILE).isFile
            val isPortableInstall = appDir != null && !isNsisInstall &&
                File(appDir, "app").isDirectory && File(appDir, "runtime").isDirectory

            val setup = release.packages[DesktopUpdatePackage.WINDOWS_SETUP]
            val portable = release.packages[DesktopUpdatePackage.WINDOWS_PORTABLE]

            when {
                isPortableInstall && portable != null -> DesktopUpdateTarget(
                    packageKind = DesktopUpdatePackage.WINDOWS_PORTABLE,
                    asset = portable,
                    installKind = DesktopInstallKind.WINDOWS_PORTABLE,
                    installTarget = appDir
                )
                setup != null -> DesktopUpdateTarget(
                    packageKind = DesktopUpdatePackage.WINDOWS_SETUP,
                    asset = setup,
                    installKind = DesktopInstallKind.WINDOWS_NSIS,
                    installTarget = if (isNsisInstall) appDir else null
                )
                portable != null -> DesktopUpdateTarget(
                    packageKind = DesktopUpdatePackage.WINDOWS_PORTABLE,
                    asset = portable,
                    installKind = DesktopInstallKind.MANUAL_DOWNLOAD,
                    installTarget = null
                )
                else -> null
            }
        }
        os.startsWith("linux") -> {
            val image = release.packages[DesktopUpdatePackage.LINUX_APPIMAGE] ?: return null
            val currentImage = appImageEnv?.takeIf { it.isNotBlank() }?.let(::File)
            val canReplace = currentImage != null && currentImage.isFile &&
                (currentImage.canWrite() || currentImage.parentFile?.canWrite() == true)
            DesktopUpdateTarget(
                packageKind = DesktopUpdatePackage.LINUX_APPIMAGE,
                asset = image,
                installKind = if (canReplace) DesktopInstallKind.LINUX_APPIMAGE else DesktopInstallKind.MANUAL_DOWNLOAD,
                installTarget = if (canReplace) currentImage else null
            )
        }
        else -> null
    }
}

internal suspend fun downloadDesktopUpdateAsset(
    home: File,
    asset: UpdateAsset,
    onProgress: (read: Long, total: Long) -> Unit
): File? = withContext(Dispatchers.IO) {
    if (!isTrustedReleaseAssetUrl(asset.url)) return@withContext null
    val dir = File(home, DESKTOP_UPDATE_DIR)
    if (!dir.isDirectory && !dir.mkdirs()) return@withContext null

    // Keep updates/ tidy: drop stale downloads and temp scripts from earlier runs.
    dir.listFiles()?.forEach { old ->
        if (old.isDirectory) old.deleteRecursively() else old.delete()
    }

    val fileName = safeDesktopUpdateFileName(asset.name, "ikna-update.bin")
    val target = File(dir, fileName)
    val partial = File(dir, "$fileName.part")
    var connection: HttpURLConnection? = null
    try {
        connection = (URL(asset.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("User-Agent", "ikna/" + APP_VERSION)
        }
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null

        val declared = connection.contentLengthLong
        val total = if (declared > 0L) declared else asset.sizeBytes
        if (total > MAX_UPDATE_BYTES) return@withContext null

        var read = 0L
        var shown = -1
        onProgress(0L, total)
        connection.inputStream.use { input ->
            FileOutputStream(partial).use { output ->
                val buffer = ByteArray(BUFFER_BYTES)
                while (true) {
                    if (!isActive) return@withContext null
                    val count = input.read(buffer)
                    if (count < 0) break
                    output.write(buffer, 0, count)
                    read += count
                    if (read > MAX_UPDATE_BYTES) return@withContext null
                    val pct = desktopProgressPercent(read, total)
                    if (pct != shown) {
                        shown = pct
                        onProgress(read, total)
                    }
                }
                output.flush()
            }
        }

        if (read <= 0L) return@withContext null
        if (total > 0L && read < total) return@withContext null
        if (!partial.renameTo(target)) return@withContext null
        onProgress(read, total)
        target
    } catch (cancelled: CancellationException) {
        partial.delete()
        target.delete()
        throw cancelled
    } catch (error: Exception) {
        logLine("desktop update download failed: " + error)
        partial.delete()
        target.delete()
        null
    } finally {
        connection?.disconnect()
        if (partial.exists()) partial.delete()
    }
}

internal suspend fun applyDesktopUpdate(
    home: File,
    target: DesktopUpdateTarget,
    downloadedFile: File
): DesktopApplyOutcome = withContext(Dispatchers.IO) {
    if (!downloadedFile.isFile) return@withContext DesktopApplyOutcome.FAILED
    val currentPid = ProcessHandle.current().pid()
    when (target.installKind) {
        DesktopInstallKind.WINDOWS_NSIS ->
            if (launchWindowsNsisSilentUpdate(home, downloadedFile, target.installTarget, currentPid)) {
                DesktopApplyOutcome.HANDOFF_QUIT
            } else {
                DesktopApplyOutcome.FAILED
            }

        DesktopInstallKind.WINDOWS_PORTABLE -> {
            val appDir = target.installTarget ?: return@withContext DesktopApplyOutcome.FAILED
            if (launchWindowsPortableSilentUpdate(home, downloadedFile, appDir, currentPid)) {
                DesktopApplyOutcome.HANDOFF_QUIT
            } else {
                DesktopApplyOutcome.FAILED
            }
        }

        DesktopInstallKind.LINUX_APPIMAGE -> {
            val currentImage = target.installTarget ?: return@withContext DesktopApplyOutcome.FAILED
            if (launchLinuxAppImageSilentUpdate(downloadedFile, currentImage, currentPid)) {
                DesktopApplyOutcome.HANDOFF_QUIT
            } else {
                DesktopApplyOutcome.FAILED
            }
        }

        DesktopInstallKind.MANUAL_DOWNLOAD -> {
            if (target.packageKind == DesktopUpdatePackage.LINUX_APPIMAGE) {
                downloadedFile.setExecutable(true, false)
            }
            openFolder(downloadedFile.parentFile ?: home)
            DesktopApplyOutcome.OPENED_FOLDER
        }
    }
}

private fun launchWindowsNsisSilentUpdate(
    home: File,
    setupExe: File,
    installDir: File?,
    oldPid: Long
): Boolean = runCatching {
    val script = File(File(home, DESKTOP_UPDATE_DIR), "apply-nsis-update.ps1")
    script.writeText(
        buildWindowsNsisUpdateScript(),
        Charsets.UTF_8
    )
    val cmd = mutableListOf(
        "powershell.exe",
        "-NoProfile",
        "-NonInteractive",
        "-ExecutionPolicy", "Bypass",
        "-WindowStyle", "Hidden",
        "-File", script.absolutePath,
        "-OldPid", oldPid.toString(),
        "-SetupExe", setupExe.absolutePath,
        "-InstallDir", installDir?.absolutePath.orEmpty()
    )
    ProcessBuilder(cmd)
        .directory(setupExe.parentFile)
        .redirectErrorStream(true)
        .redirectOutput(ProcessBuilder.Redirect.appendTo(iknaLogFile(home)))
        .start()
    true
}.onFailure { error ->
    logLine("desktop NSIS update handoff failed: " + error)
}.getOrDefault(false)

/**
 * Detached PowerShell helper: waits for the running Ikna.exe process to exit,
 * executes NSIS completely silently (/S /RELAUNCH=1, with unquoted /D= as NSIS requires),
 * guarantees relaunch even for older installers, and removes the temporary setup file.
 */
internal fun buildWindowsNsisUpdateScript(): String = """
param(
    [int]${'$'}OldPid,
    [string]${'$'}SetupExe,
    [string]${'$'}InstallDir
)
${'$'}deadline = (Get-Date).AddSeconds(30)
while ((Get-Date) -lt ${'$'}deadline) {
    if (-not (Get-Process -Id ${'$'}OldPid -ErrorAction SilentlyContinue)) { break }
    Start-Sleep -Milliseconds 250
}
Start-Sleep -Milliseconds 300
${'$'}psi = New-Object System.Diagnostics.ProcessStartInfo
${'$'}psi.FileName = ${'$'}SetupExe
${'$'}psi.UseShellExecute = ${'$'}false
${'$'}psi.CreateNoWindow = ${'$'}true
if (${'$'}InstallDir -and ${'$'}InstallDir.Trim().Length -gt 0) {
    ${'$'}psi.Arguments = "/S /RELAUNCH=1 /D=" + ${'$'}InstallDir.Trim()
} else {
    ${'$'}psi.Arguments = "/S /RELAUNCH=1"
}
${'$'}proc = [System.Diagnostics.Process]::Start(${'$'}psi)
${'$'}proc.WaitForExit()
if (${'$'}proc.ExitCode -eq 0) {
    ${'$'}targetDir = ${'$'}InstallDir.Trim()
    if (-not ${'$'}targetDir) {
        ${'$'}reg = Get-ItemProperty -Path 'HKCU:\Software\ikna' -Name 'InstallLocation' -ErrorAction SilentlyContinue
        if (${'$'}reg -and ${'$'}reg.InstallLocation) { ${'$'}targetDir = ${'$'}reg.InstallLocation }
    }
    if (-not ${'$'}targetDir) {
        ${'$'}targetDir = Join-Path ${'$'}env:LOCALAPPDATA 'Programs\ikna'
    }
    ${'$'}exe = Join-Path ${'$'}targetDir 'Ikna.exe'
    Start-Sleep -Milliseconds 700
    if ((Test-Path -LiteralPath ${'$'}exe) -and -not (Get-Process -Name 'Ikna' -ErrorAction SilentlyContinue)) {
        Start-Process -FilePath ${'$'}exe
    }
    Remove-Item -LiteralPath ${'$'}SetupExe -Force -ErrorAction SilentlyContinue
}
""".trimIndent()

private fun launchWindowsPortableSilentUpdate(
    home: File,
    zipFile: File,
    appDir: File,
    oldPid: Long
): Boolean = runCatching {
    val updatesDir = File(home, DESKTOP_UPDATE_DIR)
    val staged = File(updatesDir, "staged")
    if (staged.exists()) staged.deleteRecursively()
    staged.mkdirs()
    unzipSafely(zipFile, staged)

    val sourceRoot = findPortableAppRoot(staged) ?: error("Portable archive has no Ikna.exe")
    val script = File(updatesDir, "apply-portable-update.ps1")
    script.writeText(buildWindowsPortableUpdateScript(), Charsets.UTF_8)
    val cmd = listOf(
        "powershell.exe",
        "-NoProfile",
        "-NonInteractive",
        "-ExecutionPolicy", "Bypass",
        "-WindowStyle", "Hidden",
        "-File", script.absolutePath,
        "-OldPid", oldPid.toString(),
        "-SourceDir", sourceRoot.absolutePath,
        "-TargetDir", appDir.absolutePath,
        "-ZipPath", zipFile.absolutePath,
        "-StagedDir", staged.absolutePath
    )
    ProcessBuilder(cmd)
        .directory(updatesDir)
        .redirectErrorStream(true)
        .redirectOutput(ProcessBuilder.Redirect.appendTo(iknaLogFile(home)))
        .start()
    true
}.onFailure { error ->
    logLine("desktop portable update handoff failed: " + error)
}.getOrDefault(false)

internal fun buildWindowsPortableUpdateScript(): String = """
param(
    [int]${'$'}OldPid,
    [string]${'$'}SourceDir,
    [string]${'$'}TargetDir,
    [string]${'$'}ZipPath,
    [string]${'$'}StagedDir
)
${'$'}deadline = (Get-Date).AddSeconds(30)
while ((Get-Date) -lt ${'$'}deadline) {
    if (-not (Get-Process -Id ${'$'}OldPid -ErrorAction SilentlyContinue)) { break }
    Start-Sleep -Milliseconds 250
}
Start-Sleep -Milliseconds 300
foreach (${'$'}sub in @('app', 'runtime')) {
    ${'$'}oldSub = Join-Path ${'$'}TargetDir ${'$'}sub
    if (Test-Path -LiteralPath ${'$'}oldSub) {
        Remove-Item -LiteralPath ${'$'}oldSub -Recurse -Force -ErrorAction SilentlyContinue
    }
}
Copy-Item -Path (Join-Path ${'$'}SourceDir '*') -Destination ${'$'}TargetDir -Recurse -Force
${'$'}exe = Join-Path ${'$'}TargetDir 'Ikna.exe'
if (Test-Path -LiteralPath ${'$'}exe) {
    Start-Process -FilePath ${'$'}exe
}
Remove-Item -LiteralPath ${'$'}ZipPath -Force -ErrorAction SilentlyContinue
Remove-Item -LiteralPath ${'$'}StagedDir -Recurse -Force -ErrorAction SilentlyContinue
""".trimIndent()

private fun unzipSafely(zipFile: File, destDir: File) {
    val destCanonical = destDir.canonicalPath + File.separator
    ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
            val outFile = File(destDir, entry.name)
            val outCanonical = outFile.canonicalPath
            check(outCanonical.startsWith(destCanonical) || outCanonical == destDir.canonicalPath) {
                "Blocked unsafe zip entry: ${entry.name}"
            }
            if (entry.isDirectory) {
                outFile.mkdirs()
            } else {
                outFile.parentFile?.mkdirs()
                FileOutputStream(outFile).use { zis.copyTo(it) }
            }
            zis.closeEntry()
            entry = zis.nextEntry
        }
    }
}

private fun findPortableAppRoot(staged: File): File? {
    if (File(staged, "Ikna.exe").isFile) return staged
    return staged.listFiles()?.firstOrNull { it.isDirectory && File(it, "Ikna.exe").isFile }
}

private fun launchLinuxAppImageSilentUpdate(
    downloadedFile: File,
    currentImage: File,
    oldPid: Long
): Boolean = runCatching {
    downloadedFile.setExecutable(true, false)
    val script = """
        OLD_PID="${'$'}1"
        NEW_IMG="${'$'}2"
        TARGET_IMG="${'$'}3"
        i=0
        while [ "${'$'}i" -lt 120 ]; do
            kill -0 "${'$'}OLD_PID" 2>/dev/null || break
            sleep 0.25
            i=${'$'}((i + 1))
        done
        if mv -f "${'$'}NEW_IMG" "${'$'}TARGET_IMG" 2>/dev/null; then
            :
        else
            cp -f "${'$'}NEW_IMG" "${'$'}TARGET_IMG" && rm -f "${'$'}NEW_IMG"
        fi
        chmod +x "${'$'}TARGET_IMG"
        nohup "${'$'}TARGET_IMG" >/dev/null 2>&1 &
    """.trimIndent()
    ProcessBuilder(
        "sh", "-c", script, "ikna-updater",
        oldPid.toString(),
        downloadedFile.absolutePath,
        currentImage.absolutePath
    ).start()
    true
}.onFailure { error ->
    logLine("desktop Linux AppImage update handoff failed: " + error)
}.getOrDefault(false)
