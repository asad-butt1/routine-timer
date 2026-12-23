package com.asad.routines.service

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.asad.routines.R
import com.asad.routines.data.Engine
import com.asad.routines.data.Routine
import com.asad.routines.storage.Store
import com.asad.routines.ui.MainActivity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Daily "time to start your routine" reminders (Premium). One alarm per routine; when it rings we
 * show a notification that starts the routine with one tap, then set the alarm for the next day.
 */
object Reminders {

    private const val CHANNEL = "reminders_v1"
    const val EXTRA_ROUTINE = "routineId"

    /** Sets (or clears) the alarm of every routine. Call after any change, a restart or a Premium change. */
    fun scheduleAll(context: Context) {
        Store.get(context).routines().forEach { schedule(context, it) }
    }

    fun schedule(context: Context, routine: Routine) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = alarmIntent(context, routine.id)
        am.cancel(pi)
        if (!Store.get(context).premium) return
        val now = LocalDateTime.now()
        val ahead = Engine.daysUntilReminder(
            routine.remindAt, routine.remindDays, now.dayOfWeek.value, now.hour * 60 + now.minute,
        ) ?: return
        val at = LocalDate.now().plusDays(ahead.toLong()).atStartOfDay()
            .plusMinutes(routine.remindAt!!.toLong())
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (Runner.canAlertOnTime(context)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun cancel(context: Context, routineId: String) {
        context.getSystemService(AlarmManager::class.java)?.cancel(alarmIntent(context, routineId))
        context.getSystemService(NotificationManager::class.java)?.cancel(notificationId(routineId))
    }

    /** Called by the alarm. */
    fun onAlarm(context: Context, routineId: String) {
        val store = Store.get(context)
        val routine = store.routine(routineId) ?: return
        if (store.premium && store.run() == null) show(context, routine)
        schedule(context, routine)
    }

    private fun show(context: Context, routine: Routine) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Routine reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Reminds you when it's time to start a routine."
            }
        )
        val first = routine.steps.firstOrNull()
        nm.notify(
            notificationId(routine.id),
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Time for ${routine.name} ${routine.emoji}")
                .setContentText(
                    if (first != null) "Tap to start. First step: ${first.emoji} ${first.title}"
                    else "Tap to start."
                )
                .setCategory(Notification.CATEGORY_REMINDER)
                .setContentIntent(startIntent(context, routine.id))
                .setAutoCancel(true)
                .build()
        )
    }

    /** Opens the app and starts [routineId] straight away. Used by reminders and the widget. */
    fun startIntent(context: Context, routineId: String): PendingIntent =
        PendingIntent.getActivity(
            context, routineId.hashCode(),
            Intent(context, MainActivity::class.java)
                .setAction("start:$routineId")
                .putExtra(EXTRA_ROUTINE, routineId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun notificationId(routineId: String) = 1000 + (routineId.hashCode() and 0xFFFF)

    private fun alarmIntent(context: Context, routineId: String): PendingIntent =
        PendingIntent.getBroadcast(
            context, routineId.hashCode(),
            Intent(context, ReminderReceiver::class.java)
                .setAction("remind:$routineId")
                .putExtra(EXTRA_ROUTINE, routineId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
