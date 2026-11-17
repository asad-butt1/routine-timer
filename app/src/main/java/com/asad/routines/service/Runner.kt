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
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.asad.routines.R
import com.asad.routines.data.Completion
import com.asad.routines.data.Engine
import com.asad.routines.data.Routine
import com.asad.routines.data.RunState
import com.asad.routines.storage.Store
import com.asad.routines.ui.MainActivity
import java.time.LocalDate

/**
 * Runs a routine: saves where you are, sets the "time's up" alarm for the current step,
 * and keeps the notification up to date. The screens call these functions.
 */
object Runner {

    private const val CHANNEL_RUNNING = "running"
    private const val CHANNEL_TIMES_UP = "times_up_v1"
    private const val NOTIF_RUNNING = 1
    private const val NOTIF_TIMES_UP = 2

    const val EXTRA_STEP = "step"
    const val EXTRA_ENDS_AT = "endsAt"

    fun start(context: Context, routine: Routine): RunState {
        val run = Engine.start(routine, System.currentTimeMillis())
        apply(context, routine, run)
        return run
    }

    /** Marks the current step done. Returns the new state, or null if the routine is finished. */
    fun done(context: Context, routine: Routine, run: RunState): RunState? {
        val now = System.currentTimeMillis()
        val next = Engine.next(routine, run, now)
        if (next == null) {
            Store.get(context).addCompletion(
                Completion(routine.id, LocalDate.now().toEpochDay(), now, now - run.startedAt)
            )
            stop(context)
            return null
        }
        apply(context, routine, next)
        return next
    }

    fun addMinute(context: Context, routine: Routine, run: RunState): RunState =
        Engine.addMinute(run).also { apply(context, routine, it) }

    fun pause(context: Context, routine: Routine, run: RunState): RunState =
        Engine.pause(run, System.currentTimeMillis()).also { apply(context, routine, it) }

    fun resume(context: Context, routine: Routine, run: RunState): RunState =
        Engine.resume(run, System.currentTimeMillis()).also { apply(context, routine, it) }

    /** Ends the routine without counting it as finished. */
    fun stop(context: Context) {
        Store.get(context).setRun(null)
        cancelAlarm(context)
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.cancel(NOTIF_RUNNING)
        nm?.cancel(NOTIF_TIMES_UP)
    }

    /** After a phone restart, or when the app opens: put the alarm and notification back. */
    fun restore(context: Context) {
        val store = Store.get(context)
        val run = store.run() ?: return
        val routine = store.routine(run.routineId)
        if (routine == null || run.stepIndex > routine.steps.lastIndex) {
            stop(context)
            return
        }
        apply(context, routine, run, cancelTimesUp = false)
    }

    /** Called by the alarm. Shows "time's up" if the alarm still matches the current step. */
    fun onAlarm(context: Context, stepIndex: Int, endsAt: Long) {
        val store = Store.get(context)
        val run = store.run() ?: return
        if (run.stepIndex != stepIndex || run.stepEndsAt != endsAt || run.isPaused) return
        val routine = store.routine(run.routineId) ?: return
        val step = routine.steps.getOrNull(run.stepIndex) ?: return
        val nextStep = routine.steps.getOrNull(run.stepIndex + 1)
        notify(
            context, NOTIF_TIMES_UP,
            Notification.Builder(context, CHANNEL_TIMES_UP)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Time's up: ${step.title}")
                .setContentText(
                    if (nextStep != null) "Next: ${nextStep.emoji} ${nextStep.title}. Tap Done when you're ready."
                    else "That was the last step. Tap Done to finish."
                )
                .setCategory(Notification.CATEGORY_ALARM)
                .setContentIntent(openApp(context))
                .setAutoCancel(true)
                .build()
        )
    }

    fun canAlertOnTime(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        return context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ?: false
    }

    // ---- internals ----

    private fun apply(context: Context, routine: Routine, run: RunState, cancelTimesUp: Boolean = true) {
        Store.get(context).setRun(run)
        if (cancelTimesUp) context.getSystemService(NotificationManager::class.java)?.cancel(NOTIF_TIMES_UP)
        if (run.isPaused) cancelAlarm(context) else scheduleAlarm(context, run)
        showRunning(context, routine, run)
    }

    private fun scheduleAlarm(context: Context, run: RunState) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        if (run.stepEndsAt <= now) {
            cancelAlarm(context)
            return
        }
        val pi = alarmIntent(context, run)
        if (canAlertOnTime(context)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, run.stepEndsAt, pi)
        } else {
            // Without the "alarms" permission Android may deliver this a little late.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, run.stepEndsAt, pi)
        }
    }

    private fun cancelAlarm(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(
            PendingIntent.getBroadcast(
                context, 0, Intent(context, StepAlarmReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
    }

    private fun alarmIntent(context: Context, run: RunState): PendingIntent =
        PendingIntent.getBroadcast(
            context, 0,
            Intent(context, StepAlarmReceiver::class.java)
                .putExtra(EXTRA_STEP, run.stepIndex)
                .putExtra(EXTRA_ENDS_AT, run.stepEndsAt),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun openApp(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun showRunning(context: Context, routine: Routine, run: RunState) {
        val step = routine.steps.getOrNull(run.stepIndex) ?: return
        val b = Notification.Builder(context, CHANNEL_RUNNING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("${step.emoji} ${step.title}")
            .setContentText("${routine.name} · step ${run.stepIndex + 1} of ${routine.steps.size}" +
                if (run.isPaused) " · paused" else "")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openApp(context))
        if (!run.isPaused && run.stepEndsAt > System.currentTimeMillis()) {
            b.setWhen(run.stepEndsAt).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
        } else {
            b.setShowWhen(false)
        }
        notify(context, NOTIF_RUNNING, b.build())
    }

    private fun notify(context: Context, id: Int, notification: Notification) {
        ensureChannels(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        context.getSystemService(NotificationManager::class.java)?.notify(id, notification)
    }

    private fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_RUNNING, "Running routine", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Shows the current step and how long is left."
                setShowBadge(false)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_TIMES_UP, "Time's up alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Rings when a step's time is up."
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
        )
    }
}
