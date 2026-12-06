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
    private const val IDLE_CLOSE_MS = 4_000L
    private val format = AudioFormat(IKNA_SOUND_SAMPLE_RATE.toFloat(), 16, 1, true, false)
    private val cache: Map<IknaSoundCue, ByteArray> by lazy {
        EnumMap<IknaSoundCue, ByteArray>(IknaSoundCue::class.java).apply {
            IknaSoundCue.entries.forEach { put(it, synthesizeIknaCuePcm16Le(it)) }
        }
    }
    private val lastTapAt = AtomicLong(0L)
    private val queue = LinkedBlockingQueue<IknaSoundCue>(4)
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
            if (now - prev < 18_000_000L) return false
            if (lastTapAt.compareAndSet(prev, now)) return true
        }
    }

    /** Reuse one open SourceDataLine across active clicks, closing cleanly after IDLE_CLOSE_MS. */
    private fun runSession() {
        var line: SourceDataLine? = null
        try {
            var nextCue: IknaSoundCue? = queue.poll()
            while (nextCue != null && iknaUiSoundsLiveGate.get()) {
                val pcm = cache[nextCue]
                if (pcm != null) {
                    runCatching {
                        val activeLine = line ?: AudioSystem.getSourceDataLine(format).apply {
                            open(format, pcm.size.coerceAtLeast(4096))
                            start()
                            line = this
                        }
                        activeLine.write(pcm, 0, pcm.size)
                    }.onFailure {
                        closeLine(line)
                        line = null
                    }
                }
                nextCue = if (iknaUiSoundsLiveGate.get()) {
                    queue.poll(IDLE_CLOSE_MS, TimeUnit.MILLISECONDS)
                } else {
                    null
                }
            }
            if (!iknaUiSoundsLiveGate.get()) {
                queue.clear()
            }
        } finally {
            line?.let { activeLine ->
                runCatching { activeLine.drain() }
                closeLine(activeLine)
            }
            workerActive.set(false)
            if (queue.isNotEmpty() && iknaUiSoundsLiveGate.get() && workerActive.compareAndSet(false, true)) {
                executor.execute(::runSession)
            }
        }
    }

    private fun closeLine(line: SourceDataLine?) {
        if (line == null) return
        runCatching { line.stop() }
        runCatching { line.close() }
    }
}

actual fun playIknaSoundCue(cue: IknaSoundCue) {
    DesktopSoundEngine.play(cue)
}
