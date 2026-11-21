package com.example.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.WallpaperRepository
import com.example.render.WallpaperRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MidnightWallpaperReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val repo = WallpaperRepository(appContext)
                val config = repo.getConfigOnce()
                if (config.dailyAutoUpdate) {
                    WallpaperRenderer.applyWallpaper(appContext, config)
                    MidnightScheduler.scheduleNextMidnight(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MIDNIGHT_REFRESH = "com.aistudio.daymark.ACTION_MIDNIGHT_REFRESH"
    }
}
