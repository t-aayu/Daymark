package com.example

import com.example.model.AppAccent
import com.example.model.CuratedWallpaperTemplates
import com.example.model.CountDirection
import com.example.model.EpochDayUtil
import com.example.model.ThemeMode
import com.example.model.WallpaperConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {

    @Test
    fun countdownComputesExactDaysRemaining() {
        val startDay = 20_100L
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
    fun resumingAtLaterDateRecalculatesDaysRemaining() {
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

    @Test
    fun midnightSnapshotComputesExactRemainingHmsAndProgress() {
        val sampleCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.NOVEMBER)
            set(Calendar.DAY_OF_MONTH, 24)
            set(Calendar.HOUR_OF_DAY, 18)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 15)
            set(Calendar.MILLISECOND, 0)
        }
        val snapshot = EpochDayUtil.currentMidnightSnapshot(sampleCal)
        assertEquals(5, snapshot.hoursRemaining)
        assertEquals(29, snapshot.minutesRemaining)
        assertEquals(45, snapshot.secondsRemaining)
        assertTrue(snapshot.dayElapsedFraction in 0.76f..0.78f)
    }

    @Test
    fun themeModesAccentsDynamicColorAndTemplatesAreValid() {
        assertEquals(listOf(ThemeMode.DARK, ThemeMode.LIGHT, ThemeMode.SYSTEM), ThemeMode.entries)
        assertEquals(
            listOf("Daymark Blue", "Deep Teal", "Slate Blue", "Forest Sage", "Warm Terracotta"),
            AppAccent.entries.map { it.displayName }
        )
        assertFalse(WallpaperConfig().useDynamicColor)
        assertTrue(CuratedWallpaperTemplates.all.size >= 8)
    }
}
