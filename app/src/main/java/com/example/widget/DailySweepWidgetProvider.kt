package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R
import com.example.common.DailySweepDeepLinks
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
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, DailySweepWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids == null || ids.isEmpty()) return
            for (id in ids) {
                updateWidget(appContext, manager, id)
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val snapshot = DailySweepSnapshotReader.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_daily_sweep)

            val progressMax = snapshot.totalCount.coerceAtLeast(1)
            views.setProgressBar(R.id.widget_progress, progressMax, snapshot.completedCount.coerceIn(0, progressMax), false)
            views.setTextViewText(R.id.widget_progress_label, "${snapshot.completedCount}/${snapshot.totalCount}")

            val streakLabel = buildString {
                append("${snapshot.sweepStreakDays}d")
                if (snapshot.freezesAvailable > 0) {
                    append(" • ${snapshot.freezesAvailable}\u2744")
                }
            }
            views.setTextViewText(R.id.widget_streak_label, streakLabel)

            val subtitleText = if (snapshot.allCompleted) {
                context.getString(R.string.widget_all_done)
            } else {
                val nextTitle = snapshot.nextUnfinishedGame?.let { gameTitleFor(it) }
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

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
