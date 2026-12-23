package com.asad.routines.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Fires when the current step's time is up. */
class StepAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Runner.onAlarm(
            context,
            intent.getIntExtra(Runner.EXTRA_STEP, -1),
            intent.getLongExtra(Runner.EXTRA_ENDS_AT, -1L),
        )
    }
}

/** Puts the alarm back after the phone restarts or the alarm permission changes. */
class RestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Runner.restore(context)
        Reminders.scheduleAll(context)
    }
}

/** Fires when it's time to start a routine. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(Reminders.EXTRA_ROUTINE) ?: return
        Reminders.onAlarm(context, id)
    }
}
