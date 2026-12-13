package com.example.scheduler

import android.content.Context
import android.os.PowerManager
import android.util.Log
import com.example.data.WallpaperRepository
import com.example.model.EpochDayUtil
import com.example.render.WallpaperRenderer
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface MidnightUpdateOutcome {
    data class Updated(val timestampMs: Long, val epochDay: Long) : MidnightUpdateOutcome
    data object AlreadyUpToDate : MidnightUpdateOutcome
    data object Paused : MidnightUpdateOutcome
    data object NotAppliedYet : MidnightUpdateOutcome
    data class Failed(val error: Throwable) : MidnightUpdateOutcome
}

/**
 * Process-safe, WakeLock-backed runner shared by AlarmManager, JobScheduler, BootCompletedReceiver,
 * and foreground app resume so midnight wallpaper updates never race, never sleep mid-render,
 * and always re-arm the next midnight schedule even after transient errors.
 */
object MidnightUpdateRunner {
    private const val TAG = "DaymarkMidnight"
    private const val WAKELOCK_TAG = "daymark:midnight_wallpaper_update"
    private const val WAKELOCK_TIMEOUT_MS = 30_000L

    private val updateMutex = Mutex()

    suspend fun runIfDue(
        context: Context,
        force: Boolean = false
    ): MidnightUpdateOutcome = updateMutex.withLock {
        val appContext = context.applicationContext
        val repo = WallpaperRepository(appContext)
        val config = repo.getConfigOnce()

        if (!config.dailyAutoUpdate && !force) {
            return@withLock MidnightUpdateOutcome.Paused
        }

        val today = EpochDayUtil.todayEpochDay()
        val hasBeenAppliedBefore = config.lastAppliedEpochDay >= 0L || config.lastAppliedTimestampMs > 0L

        if (!force && !hasBeenAppliedBefore) {
            if (config.dailyAutoUpdate) {
                MidnightScheduler.scheduleNextMidnight(appContext)
            }
            return@withLock MidnightUpdateOutcome.NotAppliedYet
        }

        if (!force && config.lastAppliedEpochDay >= today) {
            if (config.dailyAutoUpdate) {
                MidnightScheduler.scheduleNextMidnight(appContext)
            }
            return@withLock MidnightUpdateOutcome.AlreadyUpToDate
        }

        val wakeLock = acquireShortWakeLock(appContext)
        return@withLock try {
            val result = WallpaperRenderer.applyWallpaper(appContext, config)
            result.fold(
                onSuccess = { appliedTs ->
                    MidnightUpdateOutcome.Updated(timestampMs = appliedTs, epochDay = today)
                },
                onFailure = { error ->
                    Log.e(TAG, "Midnight wallpaper refresh failed", error)
                    MidnightUpdateOutcome.Failed(error)
                }
            )
        } finally {
            releaseWakeLockSafely(wakeLock)
            if (config.dailyAutoUpdate) {
                MidnightScheduler.scheduleNextMidnight(appContext)
            }
        }
    }

    private fun acquireShortWakeLock(context: Context): PowerManager.WakeLock? = runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return null
        pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKELOCK_TAG).apply {
            setReferenceCounted(false)
            acquire(WAKELOCK_TIMEOUT_MS)
        }
    }.getOrNull()

    private fun releaseWakeLockSafely(wakeLock: PowerManager.WakeLock?) {
        runCatching {
            if (wakeLock != null && wakeLock.isHeld) {
                wakeLock.release()
            }
        }
    }
}
