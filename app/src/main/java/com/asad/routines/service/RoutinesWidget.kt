package com.asad.routines.service

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.asad.routines.R
import com.asad.routines.data.Engine
import com.asad.routines.storage.Store
import com.asad.routines.ui.MainActivity

/**
 * Home screen widget (Premium): up to 3 routines, each starts with one tap.
 * Without Premium it shows a short note that opens the Premium screen.
 */
class RoutinesWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, views(context)) }
    }

    companion object {
        const val EXTRA_OPEN_PREMIUM = "openPremium"

        private val rows = listOf(
            Triple(R.id.row1, R.id.row1_emoji, R.id.row1_text),
            Triple(R.id.row2, R.id.row2_emoji, R.id.row2_text),
            Triple(R.id.row3, R.id.row3_emoji, R.id.row3_text),
        )

        /** Redraws every placed widget. Call whenever routines or Premium change. */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, RoutinesWidget::class.java))
            if (ids.isEmpty()) return
            val v = views(context)
            ids.forEach { manager.updateAppWidget(it, v) }
        }

        private fun views(context: Context): RemoteViews {
            val store = Store.get(context)
            val v = RemoteViews(context.packageName, R.layout.widget_routines)
            val routines = store.routines()
            if (!store.premium) {
                rows.forEach { v.setViewVisibility(it.first, View.GONE) }
                v.setViewVisibility(R.id.locked, View.VISIBLE)
                v.setOnClickPendingIntent(R.id.root, openApp(context, premium = true))
                return v
            }
            v.setViewVisibility(R.id.locked, View.GONE)
            v.setOnClickPendingIntent(R.id.root, openApp(context, premium = false))
            rows.forEachIndexed { i, (row, emoji, text) ->
                val r = routines.getOrNull(i)
                if (r == null || r.steps.isEmpty()) {
                    v.setViewVisibility(row, View.GONE)
                } else {
                    v.setViewVisibility(row, View.VISIBLE)
                    v.setTextViewText(emoji, r.emoji)
                    v.setTextViewText(text, "${r.name} · ${Engine.duration(r.totalMinutes)}")
                    v.setOnClickPendingIntent(row, Reminders.startIntent(context, r.id))
                }
            }
            return v
        }

        private fun openApp(context: Context, premium: Boolean): PendingIntent =
            PendingIntent.getActivity(
                context, if (premium) 2 else 1,
                Intent(context, MainActivity::class.java)
                    .setAction(if (premium) "premium" else Intent.ACTION_MAIN)
                    .putExtra(EXTRA_OPEN_PREMIUM, premium)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
    }
}
