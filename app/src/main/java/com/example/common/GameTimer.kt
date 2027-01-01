package com.example.common

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Upper bound for per-game in-memory undo history to prevent unbounded growth in long sessions. */
const val MAX_UNDO_STACK_SIZE: Int = 200

/**
 * Launches a monotonic elapsed-second timer aligned to whole-second boundaries,
 * emitting each strictly advancing second up to [maxSeconds].
 */
fun CoroutineScope.launchElapsedTimer(
    initialSeconds: Int,
    maxSeconds: Int = MAX_GAME_TIMER_SECONDS,
    onTick: (Int) -> Unit
): Job = launch {
    var lastSeconds = initialSeconds
    val startNano = System.nanoTime() - initialSeconds.toLong() * 1_000_000_000L
    while (isActive && lastSeconds < maxSeconds) {
        val elapsedNanos = (System.nanoTime() - startNano).coerceAtLeast(0L)
        val targetSeconds = (elapsedNanos / 1_000_000_000L).toInt() + 1
        val delayMs = ((targetSeconds * 1_000_000_000L - elapsedNanos) / 1_000_000L).coerceIn(1L, 1000L)
        delay(delayMs)
        if (!isActive) break
        val actualSeconds = (((System.nanoTime() - startNano).coerceAtLeast(0L)) / 1_000_000_000L)
            .toInt()
            .coerceAtMost(maxSeconds)
        if (actualSeconds > lastSeconds) {
            lastSeconds = actualSeconds
            onTick(actualSeconds)
        }
    }
}
