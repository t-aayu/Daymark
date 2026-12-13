package com.example.scheduler

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Restores the daily 12:00 AM wallpaper schedule after device reboot, app update,
 * system date/timezone changes, or exact-alarm permission changes, and catches up
 * immediately if the calendar day has already rolled over.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val handledActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
        if (action !in handledActions) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val outcome = MidnightUpdateRunner.runIfDue(appContext)
                if (outcome is MidnightUpdateOutcome.Failed) {
                    MidnightScheduler.scheduleImmediateRetryJob(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
