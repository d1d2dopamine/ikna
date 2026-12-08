package dev.ikna.ui.theme

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import java.util.EnumMap
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

private object AndroidSoundEngine {
    private const val BYTES_PER_FRAME = 2
    private const val IDLE_MS = 3_000L
    private const val TAP_DEBOUNCE_NANOS = 28_000_000L
    // Short silence pad after a cue prevents audio-hardware truncation without spinning a loop.
    private val tailSilence = ByteArray(IKNA_SOUND_SAMPLE_RATE * 60 / 1_000 * BYTES_PER_FRAME)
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

    private fun runSession() {
        var track: AudioTrack? = null
        try {
            if (!iknaUiSoundsLiveGate.get()) {
                queue.clear()
                return
            }
            val first = queue.poll() ?: return
            runCatching {
                val output = createTrack().also { track = it }
                check(output.state == AudioTrack.STATE_INITIALIZED)
                stream(output, first)
            }
        } finally {
            releaseTrack(track)
            workerActive.set(false)
            if (queue.isNotEmpty() && iknaUiSoundsLiveGate.get() && workerActive.compareAndSet(false, true)) {
                executor.execute(::runSession)
            }
        }
    }

    private fun releaseTrack(track: AudioTrack?) {
        track?.let { output ->
            runCatching { output.pause() }
            runCatching { output.flush() }
            runCatching { output.release() }
        }
    }

    private fun stream(output: AudioTrack, firstCue: IknaSoundCue) {
        var nextCue: IknaSoundCue? = firstCue
        while (nextCue != null && iknaUiSoundsLiveGate.get()) {
            if (output.playState != AudioTrack.PLAYSTATE_PLAYING) {
                output.play()
            }
            val pcm = cache.getValue(nextCue)
            writeBlocking(output, pcm)
            if (queue.isEmpty()) {
                writeBlocking(output, tailSilence)
                // Pause and flush before idling so low-latency mixer does not underrun for IDLE_MS.
                runCatching { output.pause() }
                runCatching { output.flush() }
            }
            nextCue = if (iknaUiSoundsLiveGate.get()) {
                queue.poll(IDLE_MS, TimeUnit.MILLISECONDS)
            } else {
                null
            }
        }
        if (!iknaUiSoundsLiveGate.get()) {
            queue.clear()
        }
    }

    private fun writeBlocking(output: AudioTrack, samples: ByteArray) {
        var offset = 0
        while (offset < samples.size && iknaUiSoundsLiveGate.get()) {
            val written = output.write(samples, offset, samples.size - offset, AudioTrack.WRITE_BLOCKING)
            check(written >= 0) { "UI sound write failed ($written)" }
            if (written == 0) break
            offset += written
        }
    }

    private fun createTrack(): AudioTrack {
        val minBuf = AudioTrack.getMinBufferSize(
            IKNA_SOUND_SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        check(minBuf > 0)
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(IKNA_SOUND_SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                }
            }
            .build()
    }
}

actual fun playIknaSoundCue(cue: IknaSoundCue) {
    AndroidSoundEngine.play(cue)
}
