package com.example.common

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors

enum class HapticStrength(val label: String) {
    LIGHT("Light"),
    MEDIUM("Medium"),
    STRONG("Strong")
}

class HapticManager(context: Context) {
    private val appContext: Context = context.applicationContext ?: context

    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    fun performFlagHaptic(strength: HapticStrength = globalStrength) {
        hapticExecutor.execute {
            val vib = vibrator ?: return@execute
            if (!vib.hasVibrator()) return@execute
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val effect = when (strength) {
                        HapticStrength.LIGHT -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                        HapticStrength.MEDIUM -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                        HapticStrength.STRONG -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                    }
                    vib.vibrate(effect)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val (duration, amplitude) = when (strength) {
                        HapticStrength.LIGHT -> 20L to 70
                        HapticStrength.MEDIUM -> 35L to 150
                        HapticStrength.STRONG -> 60L to 255
                    }
                    vib.vibrate(VibrationEffect.createOneShot(duration, amplitude))
                } else {
                    @Suppress("DEPRECATION")
                    val duration = when (strength) {
                        HapticStrength.LIGHT -> 20L
                        HapticStrength.MEDIUM -> 35L
                        HapticStrength.STRONG -> 60L
                    }
                    vib.vibrate(duration)
                }
            } catch (_: Exception) {}
        }
    }

    fun performRevealHaptic(strength: HapticStrength = globalStrength) {
        hapticExecutor.execute {
            val vib = vibrator ?: return@execute
            if (!vib.hasVibrator()) return@execute
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val (duration, amplitude) = when (strength) {
                        HapticStrength.LIGHT -> 10L to 45
                        HapticStrength.MEDIUM -> 16L to 85
                        HapticStrength.STRONG -> 24L to 155
                    }
                    vib.vibrate(VibrationEffect.createOneShot(duration, amplitude))
                } else {
                    @Suppress("DEPRECATION")
                    val duration = when (strength) {
                        HapticStrength.LIGHT -> 10L
                        HapticStrength.MEDIUM -> 15L
                        HapticStrength.STRONG -> 24L
                    }
                    vib.vibrate(duration)
                }
            } catch (_: Exception) {}
        }
    }

    fun performCompletionHaptic(strength: HapticStrength = globalStrength) {
        hapticExecutor.execute {
            val vib = vibrator ?: return@execute
            if (!vib.hasVibrator()) return@execute
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val (d1, d2, a1, a2) = when (strength) {
                        HapticStrength.LIGHT -> listOf(12, 18, 65, 105)
                        HapticStrength.MEDIUM -> listOf(18, 26, 105, 165)
                        HapticStrength.STRONG -> listOf(26, 38, 175, 255)
                    }
                    val pattern = longArrayOf(0L, d1.toLong(), 48L, d2.toLong())
                    val amplitudes = intArrayOf(0, a1, 0, a2)
                    vib.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(longArrayOf(0L, 18L, 48L, 26L), -1)
                }
            } catch (_: Exception) {}
        }
    }

    fun performExplosionHaptic(strength: HapticStrength = globalStrength) {
        hapticExecutor.execute {
            val vib = vibrator ?: return@execute
            if (!vib.hasVibrator()) return@execute
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val (a1, a2) = when (strength) {
                        HapticStrength.LIGHT -> 115 to 165
                        HapticStrength.MEDIUM -> 200 to 255
                        HapticStrength.STRONG -> 255 to 255
                    }
                    val (d1, d2) = when (strength) {
                        HapticStrength.LIGHT -> 55L to 95L
                        HapticStrength.MEDIUM -> 80L to 150L
                        HapticStrength.STRONG -> 105L to 190L
                    }
                    val pattern = longArrayOf(0, d1, 50, d2)
                    val amplitudes = intArrayOf(0, a1, 0, a2)
                    vib.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(longArrayOf(0, 80, 50, 150), -1)
                }
            } catch (_: Exception) {}
        }
    }

    companion object {
        private val hapticExecutor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "DailyBoardgames-Haptics").apply { isDaemon = true }
        }

        @Volatile
        private var globalStrength: HapticStrength = HapticStrength.MEDIUM

        fun setGlobalStrength(strength: HapticStrength) {
            globalStrength = strength
        }
    }
}
