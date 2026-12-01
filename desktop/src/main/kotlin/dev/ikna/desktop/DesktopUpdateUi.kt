package dev.ikna.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.ikna.data.update.DesktopUpdateRelease
import dev.ikna.data.update.megabytes
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.IknaProgress
import dev.ikna.ui.theme.IknaTextButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

internal enum class DesktopUpdatePhase {
    IDLE,
    DOWNLOADING,
    INSTALLING,
    MANUAL_DONE,
    FAILED
}

internal class DesktopUpdateDownloadState(
    private val home: File,
    private val scope: CoroutineScope,
    private val onQuitForUpdate: () -> Unit
) {
    var phase by mutableStateOf(DesktopUpdatePhase.IDLE)
        private set

    var readBytes by mutableStateOf(0L)
        private set

    var totalBytes by mutableStateOf(0L)
        private set

    private var job: Job? = null

    val percent: Int get() = desktopProgressPercent(readBytes, totalBytes)
    val fraction: Float get() = desktopProgressFraction(readBytes, totalBytes)
    val busy: Boolean get() = phase == DesktopUpdatePhase.DOWNLOADING || phase == DesktopUpdatePhase.INSTALLING

    fun start(release: DesktopUpdateRelease) {
        if (busy) return
        val target = resolveDesktopUpdateTarget(release)
        if (target == null) {
            phase = DesktopUpdatePhase.FAILED
            return
        }
        readBytes = 0L
        totalBytes = target.asset.sizeBytes
        phase = DesktopUpdatePhase.DOWNLOADING
        job = scope.launch {
            val file = downloadDesktopUpdateAsset(home, target.asset) { read, total ->
                readBytes = read
                if (total > 0L) totalBytes = total
            }
            if (file == null) {
                phase = DesktopUpdatePhase.FAILED
                return@launch
            }
            phase = DesktopUpdatePhase.INSTALLING
            when (applyDesktopUpdate(home, target, file)) {
                DesktopApplyOutcome.HANDOFF_QUIT -> onQuitForUpdate()
                DesktopApplyOutcome.OPENED_FOLDER -> phase = DesktopUpdatePhase.MANUAL_DONE
                DesktopApplyOutcome.FAILED -> phase = DesktopUpdatePhase.FAILED
            }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        readBytes = 0L
        totalBytes = 0L
        phase = DesktopUpdatePhase.IDLE
    }
}

@Composable
internal fun rememberDesktopUpdateDownload(
    home: File,
    onQuitForUpdate: () -> Unit
): DesktopUpdateDownloadState {
    val scope = rememberCoroutineScope()
    return remember(home, scope, onQuitForUpdate) {
        DesktopUpdateDownloadState(home, scope, onQuitForUpdate)
    }
}

/**
 * Shared desktop update progress and action controls used by both the update dialog
 * and Settings -> Updates.
 */
@Composable
internal fun DesktopUpdateDownloadPanel(
    state: DesktopUpdateDownloadState,
    release: DesktopUpdateRelease,
    onBrowser: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        when (state.phase) {
            DesktopUpdatePhase.IDLE -> Unit

            DesktopUpdatePhase.DOWNLOADING -> {
                Text(
                    text = S.t("upd.017") + "  " + state.percent + "%",
                    style = MaterialTheme.typography.labelLarge,
                    color = ink
                )
                Spacer(Modifier.height(10.dp))
                IknaProgress(
                    fraction = state.fraction,
                    height = 6.dp,
                    color = ink,
                    track = true
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = (if (state.readBytes > 0L) megabytes(state.readBytes) else "0.0") +
                        " / " + megabytes(state.totalBytes) + " " + S.t("upd.003"),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IknaTextButton(
                        label = S.t("upd.019"),
                        onClick = { state.cancel() },
                        color = muted
                    )
                }
            }

            DesktopUpdatePhase.INSTALLING -> {
                Text(
                    text = S.t("upd.026"),
                    style = MaterialTheme.typography.bodySmall,
                    color = ink
                )
                Spacer(Modifier.height(10.dp))
                IknaProgress(
                    fraction = 1f,
                    height = 6.dp,
                    color = MaterialTheme.colorScheme.primary,
                    track = true
                )
            }

            DesktopUpdatePhase.MANUAL_DONE -> {
                Text(
                    text = S.t("upd.027"),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted
                )
            }

            DesktopUpdatePhase.FAILED -> {
                Text(
                    text = S.t("upd.023"),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IknaTextButton(
                        label = S.t("upd.025"),
                        onClick = onBrowser,
                        color = muted
                    )
                    Spacer(Modifier.width(20.dp))
                    IknaTextButton(
                        label = S.t("upd.024"),
                        onClick = { state.start(release) },
                        color = ink
                    )
                }
            }
        }
    }
}
