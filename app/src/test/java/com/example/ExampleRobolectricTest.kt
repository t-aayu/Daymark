package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.CountdownEventRepository
import com.example.data.local.CountdownEventEntity
import com.example.data.local.DaymarkDatabase
import com.example.model.CountDirection
import com.example.model.EpochDayUtil
import com.example.model.WallpaperConfig
import com.example.render.WallpaperRenderer
import com.example.util.InstalledAiAppManager
import com.example.util.PromptStylePreset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Daymark`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Daymark", context.getString(R.string.app_name))
    }

    @Test
    fun `countdown computes exact days remaining and phrasing`() {
        val startDay = 20_000L
        val config = WallpaperConfig(
            eventTitle = "Kyoto Trip",
            phrasePrefix = "to",
            countDirection = CountDirection.COUNTDOWN_TO,
            countFromEpochDay = startDay,
            targetEpochDay = startDay + 37L
        )
        val result = EpochDayUtil.compute(config, todayEpochDay = startDay)
        assertEquals(37L, result.daysCount)
        assertEquals("37 days", result.primaryCountText)
        assertEquals("to Kyoto Trip", result.eventLineText)
    }

    @Test
    fun `count up computes elapsed days since anchor date`() {
        val startDay = 20_000L
        val config = WallpaperConfig(
            eventTitle = "Running Streak",
            phrasePrefix = "since",
            countDirection = CountDirection.COUNT_UP_FROM,
            countFromEpochDay = startDay,
            targetEpochDay = startDay + 100L
        )
        val result = EpochDayUtil.compute(config, todayEpochDay = startDay + 14L)
        assertEquals(14L, result.daysCount)
        assertEquals("14 days", result.primaryCountText)
        assertEquals("since Running Streak", result.eventLineText)
    }

    @Test
    fun `wallpaper renderer creates valid bitmap`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bitmap = WallpaperRenderer.renderWallpaperBitmap(context, WallpaperConfig())
        assertTrue(bitmap.width >= 1080)
        assertTrue(bitmap.height >= 1920)
        bitmap.recycle()
    }

    @Test
    fun `ai prompt builder incorporates event title and vertical wallpaper framing`() {
        val prompt = InstalledAiAppManager.buildWallpaperPrompt("Kyoto Trip", PromptStylePreset.ANIME)
        assertTrue(prompt.contains("Kyoto Trip"))
        assertTrue(prompt.contains("9:16"))
        assertTrue(prompt.contains("anime"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val apps = InstalledAiAppManager.findInstalledAiApps(context)
        assertNotNull(apps)
    }

    @Test
    fun `room database persists retrieves updates and deletes countdown events`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, DaymarkDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = CountdownEventRepository(db.countdownEventDao())
            val startDay = 20_100L
            val insertedId = repo.saveEvent(
                CountdownEventEntity(
                    title = "Summer Vacation",
                    phrasePrefix = "to",
                    countDirectionName = CountDirection.COUNTDOWN_TO.name,
                    countFromEpochDay = startDay,
                    targetEpochDay = startDay + 45L
                )
            )
            assertTrue(insertedId > 0L)

            val savedList = repo.allEvents.first()
            assertEquals(1, savedList.size)
            assertEquals("Summer Vacation", savedList.first().title)
            assertEquals(startDay + 45L, savedList.first().targetEpochDay)

            // Update event target date
            repo.saveEvent(savedList.first().copy(targetEpochDay = startDay + 60L))
            val updated = repo.getEventById(insertedId)
            assertNotNull(updated)
            assertEquals(startDay + 60L, updated?.targetEpochDay)

            // Delete event and verify Room remains empty (no default auto-recreation)
            repo.deleteEventById(insertedId)
            assertTrue(repo.allEvents.first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `resuming at a later date recalculates remaining days accurately`() {
        val pausedDay = 20_100L
        val targetDay = pausedDay + 20L
        val resumedDay = pausedDay + 8L
        val config = WallpaperConfig(
            eventTitle = "Conference",
            phrasePrefix = "to",
            countDirection = CountDirection.COUNTDOWN_TO,
            countFromEpochDay = pausedDay,
            targetEpochDay = targetDay
        )
        val beforePause = EpochDayUtil.compute(config, todayEpochDay = pausedDay)
        val afterResume = EpochDayUtil.compute(config, todayEpochDay = resumedDay)
        assertEquals(20L, beforePause.daysCount)
        assertEquals(12L, afterResume.daysCount)
        assertEquals("12 days", afterResume.primaryCountText)
    }
}
