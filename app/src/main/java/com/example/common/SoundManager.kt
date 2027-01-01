package com.example.common

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import java.util.EnumMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundManager {

    fun playClick() = SharedAudioEngine.play(SoundClip.CLICK, minIntervalMs = 45L)

    fun playFlag() = SharedAudioEngine.play(SoundClip.FLAG, minIntervalMs = 45L)

    fun playChord() = SharedAudioEngine.play(SoundClip.CHORD, minIntervalMs = 55L)

    fun playExplosion() = SharedAudioEngine.play(SoundClip.EXPLOSION, minIntervalMs = 0L)

    fun playCardSlide() = SharedAudioEngine.play(SoundClip.CARD_SLIDE, minIntervalMs = 45L)

    fun playNoteTick() = SharedAudioEngine.play(SoundClip.NOTE_TICK, minIntervalMs = 35L)

    fun playUndo() = SharedAudioEngine.play(SoundClip.UNDO, minIntervalMs = 40L)

    fun playError() = SharedAudioEngine.play(SoundClip.ERROR, minIntervalMs = 80L)

    fun playWordFound() = SharedAudioEngine.play(SoundClip.WORD_FOUND, minIntervalMs = 55L)

    fun playAscendingChime(step: Int) {
        val clamped = step.coerceIn(0, 12)
        val clip = SoundClip.entries[SoundClip.CHIME_0.ordinal + clamped]
        SharedAudioEngine.play(clip, minIntervalMs = 30L)
    }

    fun playVictory(@Suppress("UNUSED_PARAMETER") scope: CoroutineScope) {
        SharedAudioEngine.play(SoundClip.VICTORY, minIntervalMs = 0L)
    }

    companion object {
        fun setMasterVolume(volume: Float) {
            SharedAudioEngine.setMasterVolume(volume)
        }

        fun releaseIdleTracks() {
            SharedAudioEngine.releaseAllTracks()
        }
    }

    /**
     * Stops any currently playing sound without shutting down the shared process-wide engine,
     * so other ViewModels/screens keep working seamlessly.
     */
    fun release() {
        SharedAudioEngine.stopCurrentTrack()
    }

    private enum class SoundClip {
        CLICK,
        FLAG,
        CHORD,
        EXPLOSION,
        CARD_SLIDE,
        NOTE_TICK,
        UNDO,
        ERROR,
        WORD_FOUND,
        VICTORY,
        CHIME_0, CHIME_1, CHIME_2, CHIME_3, CHIME_4, CHIME_5, CHIME_6,
        CHIME_7, CHIME_8, CHIME_9, CHIME_10, CHIME_11, CHIME_12
    }

    private object SharedAudioEngine {
        private data class PendingPlay(
            val clip: SoundClip,
            val minIntervalMs: Long,
            val requestedAtMs: Long
        )

        private const val SAMPLE_RATE = 22050
        private const val STALE_SOUND_DROP_MS = 180L
        private const val MAX_CACHED_TRACKS = 8
        private const val MAX_PENDING_QUEUE = 4
        private val audioExecutor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "DailyBoardgames-Audio").apply { isDaemon = true }
        }

        private val lock = Any()
        private val pendingQueue = ArrayDeque<PendingPlay>(MAX_PENDING_QUEUE)
        private var isDrainScheduled = false
        private val lastQueuedMsByClip = EnumMap<SoundClip, Long>(SoundClip::class.java)

        private val cachedTracks = LinkedHashMap<SoundClip, AudioTrack>(16, 0.75f, true)

        @Volatile
        private var masterVolume: Float = 1.0f

        fun setMasterVolume(volume: Float) {
            masterVolume = volume.coerceIn(0.1f, 1.0f)
        }

        // Accessed exclusively on audioExecutor
        private val clipSamplesCache = EnumMap<SoundClip, ShortArray>(SoundClip::class.java)

        // Warm C-major/extended ascending scale (13 steps: C5..G6)
        private val chimeFreqs = doubleArrayOf(
            523.25, 554.37, 587.33, 622.25, 659.25, 698.46, 739.99,
            783.99, 830.61, 880.00, 932.33, 987.77, 1046.50
        )

        private fun samplesFor(clip: SoundClip): ShortArray {
            clipSamplesCache[clip]?.let { return it }
            val synthesized = when (clip) {
                SoundClip.CLICK -> synthesizeTapClip()
                SoundClip.FLAG -> synthesizeFlagClip()
                SoundClip.CHORD -> synthesizeChordClip()
                SoundClip.EXPLOSION -> synthesizeExplosionClip()
                SoundClip.CARD_SLIDE -> synthesizeCardSlideClip()
                SoundClip.NOTE_TICK -> synthesizeNoteTickClip()
                SoundClip.UNDO -> synthesizeUndoClip()
                SoundClip.ERROR -> synthesizeErrorClip()
                SoundClip.WORD_FOUND -> synthesizeWordFoundClip()
                SoundClip.VICTORY -> synthesizeVictoryClip()
                else -> {
                    val idx = (clip.ordinal - SoundClip.CHIME_0.ordinal).coerceIn(0, chimeFreqs.lastIndex)
                    // Gently taper gain as pitch rises so bright upper chimes stay balanced without dropping too quiet.
                    val pitchTaper = 1.0 - 0.08 * (idx.toDouble() / (chimeFreqs.size - 1))
                    synthesizeChimeClip(chimeFreqs[idx], gain = 0.31 * pitchTaper)
                }
            }
            clipSamplesCache[clip] = synthesized
            return synthesized
        }

        fun play(clip: SoundClip, minIntervalMs: Long) {
            val nowMs = System.nanoTime() / 1_000_000L
            val shouldSchedule: Boolean
            synchronized(lock) {
                val lastMs = lastQueuedMsByClip[clip]
                if (minIntervalMs > 0L && lastMs != null && nowMs - lastMs < minIntervalMs) {
                    return
                }
                if (pendingQueue.any { it.minIntervalMs == 0L } && minIntervalMs > 0L) {
                    return
                }
                if (pendingQueue.size >= MAX_PENDING_QUEUE) {
                    val dropIdx = pendingQueue.indexOfFirst { it.minIntervalMs > 0L }
                    if (dropIdx >= 0) {
                        pendingQueue.removeAt(dropIdx)
                    } else {
                        pendingQueue.removeFirst()
                    }
                }
                lastQueuedMsByClip[clip] = nowMs
                pendingQueue.addLast(
                    PendingPlay(
                        clip = clip,
                        minIntervalMs = minIntervalMs,
                        requestedAtMs = nowMs
                    )
                )
                shouldSchedule = !isDrainScheduled
                if (shouldSchedule) {
                    isDrainScheduled = true
                }
            }
            if (shouldSchedule) {
                try {
                    audioExecutor.execute { drainPending() }
                } catch (_: Exception) {
                    synchronized(lock) {
                        isDrainScheduled = false
                        pendingQueue.clear()
                    }
                }
            }
        }

        private fun drainPending() {
            while (true) {
                val request = synchronized(lock) {
                    val next = pendingQueue.removeFirstOrNull()
                    if (next == null) {
                        isDrainScheduled = false
                    }
                    next
                } ?: return
                val ageMs = (System.nanoTime() / 1_000_000L) - request.requestedAtMs
                if (request.minIntervalMs > 0L && ageMs > STALE_SOUND_DROP_MS) {
                    continue
                }
                playOnAudioThread(request.clip)
            }
        }

        private fun playOnAudioThread(clip: SoundClip) {
            val samples = samplesFor(clip)
            if (samples.isEmpty()) return
            try {
                if (clip == SoundClip.EXPLOSION || clip == SoundClip.VICTORY) {
                    cachedTracks.forEach { (otherClip, track) ->
                        if (otherClip != clip) {
                            try {
                                if (track.playState != AudioTrack.PLAYSTATE_STOPPED) {
                                    track.stop()
                                }
                            } catch (_: Exception) {}
                        }
                    }
                }

                val existing = cachedTracks[clip]
                if (existing != null) {
                    try {
                        if (existing.playState != AudioTrack.PLAYSTATE_STOPPED) {
                            existing.stop()
                        }
                        if (existing.reloadStaticData() != AudioTrack.SUCCESS) {
                            throw IllegalStateException("AudioTrack reloadStaticData failed")
                        }
                        existing.setVolume(masterVolume)
                        existing.play()
                        return
                    } catch (_: Exception) {
                        try {
                            existing.release()
                        } catch (_: Exception) {}
                        cachedTracks.remove(clip)
                    }
                }

                while (cachedTracks.size >= MAX_CACHED_TRACKS) {
                    val eldest = cachedTracks.entries.iterator().next()
                    val eldestTrack = eldest.value
                    cachedTracks.remove(eldest.key)
                    try {
                        if (eldestTrack.playState != AudioTrack.PLAYSTATE_STOPPED) {
                            eldestTrack.stop()
                        }
                    } catch (_: Exception) {}
                    try {
                        eldestTrack.release()
                    } catch (_: Exception) {}
                }

                val created = createStaticTrack(samples)
                created.setVolume(masterVolume)
                created.play()
                cachedTracks[clip] = created
            } catch (_: Exception) {
                // Ignore transient audio hardware failures
            }
        }

        private fun createStaticTrack(samples: ShortArray): AudioTrack {
            val byteSize = samples.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            return track
        }

        fun stopCurrentTrack() {
            synchronized(lock) {
                pendingQueue.clear()
            }
            try {
                audioExecutor.execute {
                    cachedTracks.values.forEach { track ->
                        try {
                            if (track.playState != AudioTrack.PLAYSTATE_STOPPED) {
                                track.stop()
                            }
                        } catch (_: Exception) {}
                    }
                }
            } catch (_: Exception) {
            }
        }

        fun releaseAllTracks() {
            synchronized(lock) {
                pendingQueue.clear()
            }
            try {
                audioExecutor.execute {
                    cachedTracks.values.forEach { track ->
                        try {
                            if (track.playState != AudioTrack.PLAYSTATE_STOPPED) {
                                track.stop()
                            }
                        } catch (_: Exception) {}
                        try {
                            track.release()
                        } catch (_: Exception) {}
                    }
                    cachedTracks.clear()
                }
            } catch (_: Exception) {
            }
        }

        private fun synthesizeTapClip(): ShortArray {
            val durationSec = 0.028
            val count = (SAMPLE_RATE * durationSec).toInt()
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-t * 145.0) * fadeEdges(i, count, fadeSamples = 28)
                val tone = 0.72 * sin(2.0 * PI * 520.0 * t) + 0.28 * sin(2.0 * PI * 1040.0 * t)
                (tone * env * 0.30 * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        private fun synthesizeFlagClip(): ShortArray {
            val durationSec = 0.048
            val count = (SAMPLE_RATE * durationSec).toInt()
            var phase = 0.0
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / count
                val freq = 580.0 + 340.0 * progress
                phase += 2.0 * PI * freq / SAMPLE_RATE
                val env = exp(-t * 72.0) * fadeEdges(i, count, fadeSamples = 36)
                val wave = 0.78 * sin(phase) + 0.22 * sin(phase * 2.0)
                (wave * env * 0.26 * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        private fun synthesizeChordClip(): ShortArray {
            val durationSec = 0.085
            val count = (SAMPLE_RATE * durationSec).toInt()
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val env1 = exp(-t * 48.0)
                val env2 = if (t > 0.018) exp(-(t - 0.018) * 44.0) else 0.0
                val sample = (0.55 * sin(2.0 * PI * 523.25 * t) * env1 +
                    0.55 * sin(2.0 * PI * 659.25 * t) * env2) *
                    fadeEdges(i, count, fadeSamples = 40)
                (sample * 0.30 * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        private fun synthesizeCardSlideClip(): ShortArray {
            val durationSec = 0.046
            val count = (SAMPLE_RATE * durationSec).toInt()
            var seed = 0x2F4D91A3L
            var prev = 0.0
            var band = 0.0
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / count
                seed = (seed * 6364136223846793005L + 1442695040888963407L)
                val white = ((seed ushr 33).toInt().toDouble() / Int.MAX_VALUE.toDouble()) * 2.0 - 1.0
                val hp = white - prev * 0.72
                prev = white
                band = band * 0.65 + hp * 0.35
                val swishEnv = sin(PI * progress) * exp(-t * 28.0)
                val thump = 0.25 * sin(2.0 * PI * 230.0 * t) * exp(-t * 95.0)
                val sample = (0.78 * band * swishEnv + thump) * fadeEdges(i, count, fadeSamples = 32)
                (sample * 0.54 * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        private fun synthesizeNoteTickClip(): ShortArray {
            val durationSec = 0.022
            val count = (SAMPLE_RATE * durationSec).toInt()
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-t * 195.0) * fadeEdges(i, count, fadeSamples = 20)
                val tone = 0.65 * sin(2.0 * PI * 980.0 * t) + 0.35 * sin(2.0 * PI * 1480.0 * t)
                (tone * env * 0.32 * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        private fun synthesizeUndoClip(): ShortArray {
            val durationSec = 0.036
            val count = (SAMPLE_RATE * durationSec).toInt()
            var phase = 0.0
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / count
                val freq = 620.0 - 210.0 * progress
                phase += 2.0 * PI * freq / SAMPLE_RATE
                val env = exp(-t * 88.0) * fadeEdges(i, count, fadeSamples = 28)
                val wave = 0.85 * sin(phase) + 0.15 * sin(phase * 2.0)
                (wave * env * 0.25 * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        private fun synthesizeErrorClip(): ShortArray {
            val durationSec = 0.145
            val count = (SAMPLE_RATE * durationSec).toInt()
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val pulse1 = exp(-t * 36.0)
                val pulse2 = if (t >= 0.062) exp(-(t - 0.062) * 30.0) else 0.0
                val tone1 = (0.72 * sin(2.0 * PI * 246.94 * t) + 0.28 * sin(2.0 * PI * 493.88 * t)) * pulse1
                val tone2 = (0.72 * sin(2.0 * PI * 196.00 * t) + 0.28 * sin(2.0 * PI * 392.00 * t)) * pulse2
                val sample = (tone1 + tone2) * fadeEdges(i, count, fadeSamples = 44)
                (sample * 0.24 * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        private fun synthesizeWordFoundClip(): ShortArray {
            val durationSec = 0.125
            val count = (SAMPLE_RATE * durationSec).toInt()
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val env1 = exp(-t * 38.0) * (1.0 - exp(-t * 300.0))
                val env2 = if (t >= 0.036) {
                    val dt = t - 0.036
                    exp(-dt * 28.0) * (1.0 - exp(-dt * 300.0))
                } else 0.0
                val n1 = (0.78 * sin(2.0 * PI * 783.99 * t) + 0.22 * sin(2.0 * PI * 1567.98 * t)) * env1
                val n2 = (0.78 * sin(2.0 * PI * 1046.50 * t) + 0.22 * sin(2.0 * PI * 2093.00 * t)) * env2
                val sample = (n1 + n2) * 0.25 * fadeEdges(i, count, fadeSamples = 48)
                (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        private fun synthesizeExplosionClip(): ShortArray {
            val durationSec = 0.24
            val count = (SAMPLE_RATE * durationSec).toInt()
            var phase = 0.0
            var seed = 0x5A17C3B1L
            var filteredNoise = 0.0
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / count
                val subFreq = 115.0 - 72.0 * progress
                phase += 2.0 * PI * subFreq / SAMPLE_RATE
                seed = (seed * 6364136223846793005L + 1442695040888963407L)
                val rawNoise = ((seed ushr 33).toInt().toDouble() / Int.MAX_VALUE.toDouble()) * 2.0 - 1.0
                filteredNoise = filteredNoise * 0.84 + rawNoise * 0.16
                val thumpEnv = exp(-t * 16.0)
                val noiseEnv = exp(-t * 13.0)
                val wave = (0.65 * sin(phase) * thumpEnv + 0.55 * filteredNoise * noiseEnv) *
                    fadeEdges(i, count, fadeSamples = 64)
                (wave * 0.28 * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        private fun synthesizeVictoryClip(): ShortArray {
            val durationSec = 0.58
            val count = (SAMPLE_RATE * durationSec).toInt()
            val notes = listOf(
                0.00 to 523.25,  // C5
                0.085 to 659.25, // E5
                0.170 to 783.99, // G5
                0.260 to 1046.50 // C6
            )
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                var sum = 0.0
                notes.forEachIndexed { idx, (start, freq) ->
                    if (t >= start) {
                        val dt = t - start
                        val decay = if (idx == notes.lastIndex) 7.5 else 11.0
                        val env = exp(-dt * decay) * (1.0 - exp(-dt * 260.0))
                        sum += env * (0.78 * sin(2.0 * PI * freq * dt) + 0.22 * sin(2.0 * PI * freq * 2.0 * dt))
                    }
                }
                val norm = (sum * 0.19 * fadeEdges(i, count, fadeSamples = 120)).coerceIn(-0.95, 0.95)
                (norm * Short.MAX_VALUE).toInt().toShort()
            }
        }

        private fun synthesizeChimeClip(baseFreq: Double, gain: Double): ShortArray {
            val durationSec = 0.085
            val count = (SAMPLE_RATE * durationSec).toInt()
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-t * 42.0) * (1.0 - exp(-t * 320.0)) * fadeEdges(i, count, fadeSamples = 36)
                val tone = 0.78 * sin(2.0 * PI * baseFreq * t) + 0.22 * sin(2.0 * PI * baseFreq * 2.0 * t)
                (tone * env * gain * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        private fun fadeEdges(index: Int, total: Int, fadeSamples: Int): Double {
            if (total <= 0) return 1.0
            val rampIn = if (index < fadeSamples) index.toDouble() / fadeSamples else 1.0
            val rem = total - 1 - index
            val rampOut = if (rem < fadeSamples) rem.toDouble() / fadeSamples else 1.0
            return minOf(rampIn, rampOut).coerceIn(0.0, 1.0)
        }
    }
}
