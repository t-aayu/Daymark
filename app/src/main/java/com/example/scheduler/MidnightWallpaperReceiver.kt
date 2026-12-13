package com.example.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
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
                val outcome = MidnightUpdateRunner.runIfDue(appContext)
                if (outcome is MidnightUpdateOutcome.Failed) {
                    MidnightScheduler.scheduleImmediateRetryJob(appContext)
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
