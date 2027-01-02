package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.common.AppShortcutHelper
import com.example.common.DailySweepDeepLinks
import com.example.common.DailySweepSnapshot
import com.example.common.DailySweepSnapshotReader
import com.example.common.gameTitleFor

class DailySweepWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED -> updateAllWidgets(context)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snapshot = DailySweepSnapshotReader.read(context)
        AppShortcutHelper.updateDynamicShortcuts(context, snapshot)
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId, snapshot)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val snapshot = DailySweepSnapshotReader.read(context)
        updateWidget(context, appWidgetManager, appWidgetId, snapshot)
    }

    companion object {
        private const val TALL_THRESHOLD_DP = 160
        private const val EXTRA_TALL_THRESHOLD_DP = 200

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val snapshot = DailySweepSnapshotReader.read(appContext)
            AppShortcutHelper.updateDynamicShortcuts(appContext, snapshot)
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, DailySweepWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids == null || ids.isEmpty()) return
            for (id in ids) {
                updateWidget(appContext, manager, id, snapshot)
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            snapshot: DailySweepSnapshot
        ) {
            val compactViews = buildCompactViews(context, appWidgetId, snapshot)

            val outputViews = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val twoRowViews = buildTallViews(context, appWidgetId, snapshot, maxGames = 2)
                val threeRowViews = buildTallViews(context, appWidgetId, snapshot, maxGames = 3)
                RemoteViews(
                    mapOf(
                        SizeF(180f, 90f) to compactViews,
                        SizeF(180f, TALL_THRESHOLD_DP.toFloat()) to twoRowViews,
                        SizeF(180f, EXTRA_TALL_THRESHOLD_DP.toFloat()) to threeRowViews
                    )
                )
            } else {
                val minHeight = appWidgetManager.getAppWidgetOptions(appWidgetId)
                    ?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
                when {
                    minHeight >= EXTRA_TALL_THRESHOLD_DP ->
                        buildTallViews(context, appWidgetId, snapshot, maxGames = 3)
                    minHeight >= TALL_THRESHOLD_DP ->
                        buildTallViews(context, appWidgetId, snapshot, maxGames = 2)
                    else -> compactViews
                }
            }

            appWidgetManager.updateAppWidget(appWidgetId, outputViews)
        }

        private fun formatStreakLabel(context: Context, snapshot: DailySweepSnapshot): String {
            return if (snapshot.freezesAvailable > 0) {
                context.getString(
                    R.string.widget_streak_days_with_freezes,
                    snapshot.sweepStreakDays,
                    snapshot.freezesAvailable
                )
            } else {
                context.getString(R.string.widget_streak_days, snapshot.sweepStreakDays)
            }
        }

        private fun buildCompactViews(
            context: Context,
            appWidgetId: Int,
            snapshot: DailySweepSnapshot
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_daily_sweep)
            val progressMax = snapshot.totalCount.coerceAtLeast(1)
            views.setProgressBar(
                R.id.widget_progress,
                progressMax,
                snapshot.completedCount.coerceIn(0, progressMax),
                false
            )
            views.setTextViewText(
                R.id.widget_progress_label,
                "${snapshot.completedCount}/${snapshot.totalCount}"
            )
            views.setTextViewText(R.id.widget_streak_label, formatStreakLabel(context, snapshot))

            val subtitleText = if (snapshot.allCompleted) {
                context.getString(R.string.widget_all_done)
            } else {
                val nextTitle = snapshot.nextUnfinishedGame?.let { gameTitleFor(context, it) }
                if (nextTitle != null) {
                    context.getString(R.string.widget_next_game, nextTitle)
                } else {
                    context.getString(R.string.widget_keep_going)
                }
            }
            views.setTextViewText(R.id.widget_subtitle, subtitleText)

            val ctaLabel = if (snapshot.allCompleted) {
                context.getString(R.string.widget_cta_open)
            } else {
                context.getString(R.string.widget_cta_play)
            }
            views.setTextViewText(R.id.widget_cta_label, ctaLabel)
            views.setContentDescription(R.id.widget_cta_button, ctaLabel)

            val rootIntent = DailySweepDeepLinks.buildLaunchPendingIntent(
                context = context,
                requestCode = 1000 + appWidgetId,
                destination = null
            )
            val playIntent = DailySweepDeepLinks.buildLaunchPendingIntent(
                context = context,
                requestCode = 2000 + appWidgetId,
                destination = snapshot.nextUnfinishedGame
            )
            views.setOnClickPendingIntent(android.R.id.background, rootIntent)
            views.setOnClickPendingIntent(R.id.widget_cta_button, playIntent)
            return views
        }

        private fun buildTallViews(
            context: Context,
            appWidgetId: Int,
            snapshot: DailySweepSnapshot,
            maxGames: Int
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_daily_sweep_tall)
            val progressMax = snapshot.totalCount.coerceAtLeast(1)
            views.setProgressBar(
                R.id.widget_progress,
                progressMax,
                snapshot.completedCount.coerceIn(0, progressMax),
                false
            )
            views.setTextViewText(
                R.id.widget_progress_label,
                "${snapshot.completedCount}/${snapshot.totalCount}"
            )
            views.setTextViewText(R.id.widget_streak_label, formatStreakLabel(context, snapshot))

            val rootIntent = DailySweepDeepLinks.buildLaunchPendingIntent(
                context = context,
                requestCode = 1000 + appWidgetId,
                destination = null
            )
            views.setOnClickPendingIntent(android.R.id.background, rootIntent)

            val remaining = snapshot.remainingGames.ifEmpty {
                listOfNotNull(snapshot.nextUnfinishedGame)
            }
            val rowIds = intArrayOf(
                R.id.widget_remaining_game_1,
                R.id.widget_remaining_game_2,
                R.id.widget_remaining_game_3
            )

            if (snapshot.allCompleted || remaining.isEmpty()) {
                views.setTextViewText(
                    R.id.widget_subtitle,
                    context.getString(R.string.widget_all_done_note)
                )
                views.setViewVisibility(R.id.widget_remaining_list, View.GONE)
                views.setViewVisibility(R.id.widget_cta_button, View.VISIBLE)
                views.setTextViewText(
                    R.id.widget_cta_label,
                    context.getString(R.string.widget_cta_open)
                )
                views.setContentDescription(
                    R.id.widget_cta_button,
                    context.getString(R.string.widget_cta_open)
                )
                views.setOnClickPendingIntent(R.id.widget_cta_button, rootIntent)
            } else {
                views.setTextViewText(
                    R.id.widget_subtitle,
                    context.getString(R.string.widget_up_next_today)
                )
                views.setViewVisibility(R.id.widget_remaining_list, View.VISIBLE)
                views.setViewVisibility(R.id.widget_cta_button, View.GONE)

                for (i in rowIds.indices) {
                    val game = if (i < maxGames) remaining.getOrNull(i) else null
                    if (game != null) {
                        val title = gameTitleFor(context, game)
                        val label = context.getString(R.string.widget_play_game_item, title)
                        views.setViewVisibility(rowIds[i], View.VISIBLE)
                        views.setTextViewText(rowIds[i], label)
                        views.setContentDescription(rowIds[i], label)
                        val gameIntent = DailySweepDeepLinks.buildLaunchPendingIntent(
                            context = context,
                            requestCode = 3000 + appWidgetId * 10 + i,
                            destination = game
                        )
                        views.setOnClickPendingIntent(rowIds[i], gameIntent)
                    } else {
                        views.setViewVisibility(rowIds[i], View.GONE)
                    }
                }
            }
            return views
        }
    }
}
