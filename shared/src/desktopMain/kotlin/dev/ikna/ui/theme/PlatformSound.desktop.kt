package dev.ikna.ui.theme

import java.util.EnumMap
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.SourceDataLine

private object DesktopSoundEngine {
    private const val BYTES_PER_FRAME = 2
    private const val BYTES_PER_SECOND = IKNA_SOUND_SAMPLE_RATE * BYTES_PER_FRAME
    private const val IDLE_CLOSE_MS = 4_000L
    private const val TAIL_SILENCE_MS = 40L
    private const val STOP_MARGIN_MS = 35L
    private const val TAP_DEBOUNCE_NANOS = 28_000_000L
    // Larger than DirectSound's 400 ms monitor interval and every cue so a single
    // playback can never wrap the circular buffer before the line stops and flushes.
    private const val MIN_BUFFER_BYTES = 24_576
    private val format = AudioFormat(IKNA_SOUND_SAMPLE_RATE.toFloat(), 16, 1, true, false)
    private val tailSilence = ByteArray(
        ((BYTES_PER_SECOND * TAIL_SILENCE_MS) / 1_000L).toInt().let { it - (it % BYTES_PER_FRAME) }
    )
    private val cache: Map<IknaSoundCue, ByteArray> by lazy {
        EnumMap<IknaSoundCue, ByteArray>(IknaSoundCue::class.java).apply {
            IknaSoundCue.entries.forEach { put(it, synthesizeIknaCuePcm16Le(it)) }
        }
    }
    private val lastTapAt = AtomicLong(Long.MIN_VALUE)
    // Keep only the latest pending cue so rapid clicks never build an echoing backlog.
    private val queue = LinkedBlockingQueue<IknaSoundCue>(1)
    private val workerActive = AtomicBoolean(false)
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "ikna-ui-sound").apply { isDaemon = true }
    }

    fun play(cue: IknaSoundCue) {
        if (!iknaUiSoundsLiveGate.get()) {
            queue.clear()
            return
        }
        if (cue == IknaSoundCue.TAP && !tryAcquireTapSlot()) return
        while (!queue.offer(cue)) {
            queue.poll()
        }
        if (workerActive.compareAndSet(false, true)) {
            executor.execute(::runSession)
        }
    }

    private fun tryAcquireTapSlot(): Boolean {
        val now = System.nanoTime()
        while (true) {
            val prev = lastTapAt.get()
            if (prev != Long.MIN_VALUE && now - prev < TAP_DEBOUNCE_NANOS) return false
            if (lastTapAt.compareAndSet(prev, now)) return true
        }
    }

    /**
     * Reuse one open SourceDataLine across active clicks, keeping it stopped and
     * flushed while idle so Windows DirectSound never loops stale PCM samples.
     */
    private fun runSession() {
        var line: SourceDataLine? = null
        try {
            var nextCue: IknaSoundCue? = queue.poll()
            while (nextCue != null && iknaUiSoundsLiveGate.get()) {
                val pcm = cache[nextCue]
                var waitMs = 0L
                if (pcm != null) {
                    runCatching {
                        val activeLine = line ?: AudioSystem.getSourceDataLine(format).apply {
                            val requestedBytes = (pcm.size + tailSilence.size).coerceAtLeast(MIN_BUFFER_BYTES)
                            open(format, requestedBytes + (requestedBytes % BYTES_PER_FRAME))
                            line = this
                        }
                        if (activeLine.isRunning) activeLine.stop()
                        activeLine.flush()
                        val prefillFits = pcm.size + tailSilence.size <= activeLine.bufferSize
                        if (!prefillFits) activeLine.start()
                        activeLine.write(pcm, 0, pcm.size)
                        activeLine.write(tailSilence, 0, tailSilence.size)
                        if (prefillFits) activeLine.start()
                        waitMs = pcmDurationMs(pcm.size) + TAIL_SILENCE_MS + STOP_MARGIN_MS
                    }.onFailure {
                        closeLine(line)
                        line = null
                    }
                }
                nextCue = if (iknaUiSoundsLiveGate.get()) {
                    if (waitMs > 0L) queue.poll(waitMs, TimeUnit.MILLISECONDS) else queue.poll()
                } else {
                    null
                }
                if (nextCue == null) {
                    silenceLine(line)
                    if (iknaUiSoundsLiveGate.get()) {
                        nextCue = queue.poll(IDLE_CLOSE_MS, TimeUnit.MILLISECONDS)
                    }
                }
            }
            if (!iknaUiSoundsLiveGate.get()) {
                queue.clear()
            }
        } finally {
            closeLine(line)
            workerActive.set(false)
            if (queue.isNotEmpty() && iknaUiSoundsLiveGate.get() && workerActive.compareAndSet(false, true)) {
                executor.execute(::runSession)
            }
        }
    }

    private fun pcmDurationMs(byteCount: Int): Long =
        ((byteCount.toLong() * 1_000L) + BYTES_PER_SECOND - 1L) / BYTES_PER_SECOND

    private fun silenceLine(line: SourceDataLine?) {
        if (line == null) return
        runCatching { line.stop() }
        runCatching { line.flush() }
    }

    private fun closeLine(line: SourceDataLine?) {
        if (line == null) return
        silenceLine(line)
        runCatching { line.close() }
    }
}

actual fun playIknaSoundCue(cue: IknaSoundCue) {
    DesktopSoundEngine.play(cue)
}
