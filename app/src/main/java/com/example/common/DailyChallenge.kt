package com.example.common

import com.example.home.GameDestination
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DailyChallengeHelper {
    private const val FNV_OFFSET_BASIS = -3750763034362895579L // 0xcbf29ce484222325
    private const val FNV_PRIME = 1099511628211L // 0x100000001b3

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun dailySeedFor(
        game: GameDestination,
        dateKey: String = todayDateKey()
    ): Long {
        val input = "DailyBoardgames:$dateKey:${game.name}"
        var hash = FNV_OFFSET_BASIS
        for (ch in input) {
            hash = hash xor ch.code.toLong()
            hash *= FNV_PRIME
        }
        return hash
    }

    fun dailyDealNumberForFreeCell(dateKey: String = todayDateKey()): Int {
        val positive = dailySeedFor(GameDestination.FREECELL, dateKey) and 0x7FFF_FFFF_FFFF_FFFFL
        return ((positive % 99_999L) + 1L).toInt()
    }
}
