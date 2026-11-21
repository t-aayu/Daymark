package com.example.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.WallpaperRepository
import com.example.model.EpochDayUtil
import com.example.render.WallpaperRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Restores the daily 12:00 AM wallpaper schedule after device reboot, app update,
 * or system date/timezone changes, and catches up immediately if the day already rolled over.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val handledActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED
        )
        if (action !in handledActions) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val repo = WallpaperRepository(appContext)
                val config = repo.getConfigOnce()
                if (config.dailyAutoUpdate) {
                    MidnightScheduler.scheduleNextMidnight(appContext)
                    val today = EpochDayUtil.todayEpochDay()
                    if (config.lastAppliedEpochDay in 0 until today) {
                        WallpaperRenderer.applyWallpaper(appContext, config)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
