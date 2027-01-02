package com.example.common

import android.content.Context
import android.os.Build
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.R

object AppShortcutHelper {
    private const val ID_NEXT_GAME = "shortcut_play_next_daily"
    private const val ID_DAILY_WINS = "shortcut_daily_wins"
    private const val ID_STATS = "shortcut_all_stats"

    fun updateDynamicShortcuts(context: Context, snapshot: DailySweepSnapshot? = null) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
        val appContext = context.applicationContext
        runCatching {
            val resolvedSnapshot = snapshot ?: DailySweepSnapshotReader.read(appContext)
            val nextGame = resolvedSnapshot.nextUnfinishedGame

            val shortcuts = buildList {
                if (nextGame != null) {
                    val gameTitle = gameTitleFor(appContext, nextGame)
                    add(
                        ShortcutInfoCompat.Builder(appContext, ID_NEXT_GAME)
                            .setShortLabel(appContext.getString(R.string.shortcut_next_game_named_short, gameTitle))
                            .setLongLabel(appContext.getString(R.string.shortcut_next_game_named_long, gameTitle))
                            .setIcon(IconCompat.createWithResource(appContext, R.drawable.ic_shortcut_play))
                            .setIntent(DailySweepDeepLinks.buildLaunchIntent(appContext, destination = nextGame))
                            .setRank(0)
                            .build()
                    )
                }
                add(
                    ShortcutInfoCompat.Builder(appContext, ID_DAILY_WINS)
                        .setShortLabel(appContext.getString(R.string.shortcut_daily_wins_short))
                        .setLongLabel(appContext.getString(R.string.shortcut_daily_wins_long))
                        .setIcon(IconCompat.createWithResource(appContext, R.drawable.ic_shortcut_daily_wins))
                        .setIntent(
                            DailySweepDeepLinks.buildLaunchIntent(
                                appContext,
                                homeDialog = HomeDialogTarget.DAILY_WINS
                            )
                        )
                        .setRank(1)
                        .build()
                )
                add(
                    ShortcutInfoCompat.Builder(appContext, ID_STATS)
                        .setShortLabel(appContext.getString(R.string.shortcut_stats_short))
                        .setLongLabel(appContext.getString(R.string.shortcut_stats_long))
                        .setIcon(IconCompat.createWithResource(appContext, R.drawable.ic_shortcut_stats))
                        .setIntent(
                            DailySweepDeepLinks.buildLaunchIntent(
                                appContext,
                                homeDialog = HomeDialogTarget.ALL_STATS
                            )
                        )
                        .setRank(2)
                        .build()
                )
            }

            ShortcutManagerCompat.setDynamicShortcuts(appContext, shortcuts)
        }
    }
}
