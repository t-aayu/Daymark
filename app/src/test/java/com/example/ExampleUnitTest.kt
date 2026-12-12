package com.example

import com.example.model.AppAccent
import com.example.model.BackdropPreset
import com.example.model.BackgroundTransform
import com.example.model.CuratedWallpaperTemplates
import com.example.model.CountDirection
import com.example.model.ElementTransform
import com.example.model.EpochDayUtil
import com.example.model.PlacementScreen
import com.example.model.ScreenAppearanceSnapshot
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

    @Test
    fun separateScreenLayoutsResolvesDistinctHomeAndLockTransforms() {
        val homeCount = ElementTransform(xFraction = 0.35f, yFraction = 0.28f, scale = 1.1f, rotationDeg = 0f)
        val lockCount = ElementTransform(xFraction = 0.50f, yFraction = 0.62f, scale = 0.9f, rotationDeg = 5f)

        val shared = WallpaperConfig(
            separateScreenLayouts = false,
            countTransform = homeCount,
            lockCountTransform = lockCount
        )
        assertEquals(homeCount, shared.countTransformFor(PlacementScreen.HOME))
        assertEquals(homeCount, shared.countTransformFor(PlacementScreen.LOCK))

        val split = shared.copy(separateScreenLayouts = true)
        assertEquals(homeCount, split.countTransformFor(PlacementScreen.HOME))
        assertEquals(lockCount, split.countTransformFor(PlacementScreen.LOCK))
    }

    @Test
    fun backgroundTransformClampsZoomAndOffsetsSafely() {
        val defaultBg = BackgroundTransform()
        assertTrue(defaultBg.isDefault)

        val zoomedIn = BackgroundTransform(scale = 8.0f, offsetXFraction = 5.0f, offsetYFraction = -5.0f).clamped()
        assertEquals(BackgroundTransform.MAX_SCALE, zoomedIn.scale, 0.001f)
        assertTrue(zoomedIn.offsetXFraction <= 2.2f)
        assertTrue(zoomedIn.offsetYFraction >= -2.2f)
        assertFalse(zoomedIn.isDefault)

        val zoomedOut = BackgroundTransform(scale = 0.1f, offsetXFraction = 0.2f, offsetYFraction = -0.2f).clamped()
        assertEquals(BackgroundTransform.MIN_SCALE, zoomedOut.scale, 0.001f)
        assertEquals(0.2f, zoomedOut.offsetXFraction, 0.001f)
    }

    @Test
    fun separateScreenLayoutsResolvesIndependentHomeAndLockBackdropsAndPhotos() {
        val homeBg = BackgroundTransform(scale = 1.4f, offsetXFraction = 0.15f, offsetYFraction = -0.1f)
        val lockBg = BackgroundTransform(scale = 0.85f, offsetXFraction = -0.2f, offsetYFraction = 0.25f)

        val shared = WallpaperConfig(
            separateScreenLayouts = false,
            backdropPreset = BackdropPreset.CUSTOM,
            customPhotoPath = "/data/home_photo.jpg",
            backgroundTransform = homeBg,
            scrimAlpha = 0.22f,
            lockBackdropPreset = BackdropPreset.CUSTOM,
            lockCustomPhotoPath = "/data/lock_photo.jpg",
            lockBackgroundTransform = lockBg,
            lockScrimAlpha = 0.45f
        )

        // When unified, both screens resolve to the shared Home configuration
        assertEquals("/data/home_photo.jpg", shared.customPhotoPathFor(PlacementScreen.HOME))
        assertEquals("/data/home_photo.jpg", shared.customPhotoPathFor(PlacementScreen.LOCK))
        assertEquals(homeBg, shared.backgroundTransformFor(PlacementScreen.LOCK))
        assertEquals(0.22f, shared.scrimAlphaFor(PlacementScreen.LOCK), 0.001f)

        // When separated, Home and Lock retain completely independent photos, presets, framing, and scrims
        val split = shared.copy(separateScreenLayouts = true)
        assertEquals("/data/home_photo.jpg", split.customPhotoPathFor(PlacementScreen.HOME))
        assertEquals("/data/lock_photo.jpg", split.customPhotoPathFor(PlacementScreen.LOCK))
        assertEquals(homeBg, split.backgroundTransformFor(PlacementScreen.HOME))
        assertEquals(lockBg, split.backgroundTransformFor(PlacementScreen.LOCK))
        assertEquals(0.22f, split.scrimAlphaFor(PlacementScreen.HOME), 0.001f)
        assertEquals(0.45f, split.scrimAlphaFor(PlacementScreen.LOCK), 0.001f)

        val homeSnap = split.snapshotFor(PlacementScreen.HOME)
        val lockSnap = split.snapshotFor(PlacementScreen.LOCK)
        assertTrue(homeSnap.hasDifferentBackdropFrom(lockSnap))
        assertFalse(homeSnap.hasDifferentBackdropFrom(ScreenAppearanceSnapshot(
            backdropPreset = BackdropPreset.CUSTOM,
            customPhotoPath = "/data/home_photo.jpg",
            backgroundTransform = homeBg,
            scrimAlpha = 0.22f,
            countTransform = split.countTransform,
            eventTransform = split.eventTransform
        )))
    }
}
