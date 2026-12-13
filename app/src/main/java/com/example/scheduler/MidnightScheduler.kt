package com.example.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.example.model.EpochDayUtil

object MidnightScheduler {
    private const val REQUEST_CODE_MIDNIGHT = 1042
    private const val JOB_ID_MIDNIGHT_ONE_SHOT = 2042
    private const val JOB_ID_PERIODIC_CATCHUP = 2043
    private const val JOB_ID_IMMEDIATE_RETRY = 2044
    private const val PERIODIC_CATCHUP_INTERVAL_MS = 30L * 60L * 1000L // 30 minutes
    private const val MIDNIGHT_JOB_WINDOW_MS = 10L * 60L * 1000L // 10 minutes after midnight

    /**
     * Schedules three cooperating layers so the wallpaper updates reliably at midnight even across
     * Doze mode, OEM battery optimizations, and device reboots:
     * 1. AlarmManager wakeup at 12:00:05 AM (exact when granted, Doze-idle fallback otherwise).
     * 2. Persisted JobScheduler one-shot job targeting 12:00:05 AM..12:10:05 AM with OS WakeLock.
     * 3. Persisted JobScheduler periodic catch-up check every 30 minutes (no-op once updated today).
     */
    fun scheduleNextMidnight(context: Context) {
        val appContext = context.applicationContext
        val triggerAtMillis = EpochDayUtil.nextMidnightTriggerMillis()
        val delayMs = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(5_000L)

        scheduleAlarm(appContext, triggerAtMillis)
        scheduleMidnightOneShotJob(appContext, delayMs)
        ensurePeriodicCatchupJob(appContext)
    }

    fun scheduleImmediateRetryJob(context: Context) {
        val appContext = context.applicationContext
        val scheduler = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        val component = ComponentName(appContext, MidnightWallpaperJobService::class.java)
        val job = JobInfo.Builder(JOB_ID_IMMEDIATE_RETRY, component)
            .setMinimumLatency(15_000L)
            .setOverrideDeadline(2L * 60L * 1000L)
            .setBackoffCriteria(5L * 60L * 1000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
            .build()
        runCatching { scheduler.schedule(job) }
    }

    fun cancelMidnightUpdate(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        alarmManager?.cancel(buildPendingIntent(appContext))

        val scheduler = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
        scheduler?.cancel(JOB_ID_MIDNIGHT_ONE_SHOT)
        scheduler?.cancel(JOB_ID_PERIODIC_CATCHUP)
        scheduler?.cancel(JOB_ID_IMMEDIATE_RETRY)
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun createExactAlarmSettingsIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        return Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createBatteryOptimizationSettingsIntent(context: Context): Intent {
        val batteryListIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (batteryListIntent.resolveActivity(context.packageManager) != null) {
            batteryListIntent
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    private fun scheduleAlarm(context: Context, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(context)
        alarmManager.cancel(pendingIntent)

        if (canScheduleExactAlarms(context)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun scheduleMidnightOneShotJob(context: Context, delayMs: Long) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        val component = ComponentName(context, MidnightWallpaperJobService::class.java)
        val job = JobInfo.Builder(JOB_ID_MIDNIGHT_ONE_SHOT, component)
            .setMinimumLatency(delayMs)
            .setOverrideDeadline(delayMs + MIDNIGHT_JOB_WINDOW_MS)
            .setPersisted(true)
            .setBackoffCriteria(5L * 60L * 1000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
            .build()
        runCatching { scheduler.schedule(job) }
    }

    private fun ensurePeriodicCatchupJob(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        val alreadyPending = scheduler.getPendingJob(JOB_ID_PERIODIC_CATCHUP) != null
        if (alreadyPending) return

        val component = ComponentName(context, MidnightWallpaperJobService::class.java)
        val job = JobInfo.Builder(JOB_ID_PERIODIC_CATCHUP, component)
            .setPeriodic(PERIODIC_CATCHUP_INTERVAL_MS)
            .setPersisted(true)
            .build()
        runCatching { scheduler.schedule(job) }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context.applicationContext, MidnightWallpaperReceiver::class.java).apply {
            action = MidnightWallpaperReceiver.ACTION_MIDNIGHT_REFRESH
        }
        return PendingIntent.getBroadcast(
            context.applicationContext,
            REQUEST_CODE_MIDNIGHT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
