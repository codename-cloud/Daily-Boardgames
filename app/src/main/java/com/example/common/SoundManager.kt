package com.example.common

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundManager {
    private val audioExecutor = Executors.newSingleThreadExecutor()

    @Volatile
    private var released = false

    private var lastToneMs = 0L
    private var activeTrack: AudioTrack? = null

    private val clickClip: ShortArray by lazy { synthesizeTapClip() }
    private val flagClip: ShortArray by lazy { synthesizeFlagClip() }
    private val chordClip: ShortArray by lazy { synthesizeChordClip() }
    private val explosionClip: ShortArray by lazy { synthesizeExplosionClip() }
    private val victoryClip: ShortArray by lazy { synthesizeVictoryClip() }

    fun playClick() = playClip(clickClip, minIntervalMs = 45L)

    fun playFlag() = playClip(flagClip, minIntervalMs = 45L)

    fun playChord() = playClip(chordClip, minIntervalMs = 55L)

    fun playExplosion() = playClip(explosionClip, minIntervalMs = 0L)

    fun playVictory(@Suppress("UNUSED_PARAMETER") scope: CoroutineScope) {
        playClip(victoryClip, minIntervalMs = 0L)
    }

    private fun playClip(samples: ShortArray, minIntervalMs: Long) {
        if (released || samples.isEmpty()) return
        try {
            audioExecutor.execute {
                if (released) return@execute
                val now = System.currentTimeMillis()
                if (minIntervalMs > 0L && now - lastToneMs < minIntervalMs) return@execute
                lastToneMs = now

                try {
                    activeTrack?.let { prev ->
                        try {
                            prev.stop()
                        } catch (_: Throwable) {}
                        try {
                            prev.release()
                        } catch (_: Throwable) {}
                    }
                    activeTrack = null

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
                    track.play()
                    activeTrack = track
                } catch (_: Throwable) {
                    activeTrack = null
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun release() {
        released = true
        try {
            audioExecutor.execute {
                try {
                    activeTrack?.stop()
                } catch (_: Throwable) {}
                try {
                    activeTrack?.release()
                } catch (_: Throwable) {}
                activeTrack = null
            }
            audioExecutor.shutdown()
        } catch (_: Throwable) {}
    }

    private companion object {
        const val SAMPLE_RATE = 22050

        private fun synthesizeTapClip(): ShortArray {
            val durationSec = 0.028
            val count = (SAMPLE_RATE * durationSec).toInt()
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-t * 145.0) * fadeEdges(i, count, fadeSamples = 28)
                val tone = 0.72 * sin(2.0 * PI * 520.0 * t) + 0.28 * sin(2.0 * PI * 1040.0 * t)
                (tone * env * 0.34 * Short.MAX_VALUE).toInt()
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
                (wave * env * 0.34 * Short.MAX_VALUE).toInt()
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
                (sample * 0.32 * Short.MAX_VALUE).toInt()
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
                (wave * 0.42 * Short.MAX_VALUE).toInt()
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
                val norm = (sum * 0.26 * fadeEdges(i, count, fadeSamples = 120)).coerceIn(-0.95, 0.95)
                (norm * Short.MAX_VALUE).toInt().toShort()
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
