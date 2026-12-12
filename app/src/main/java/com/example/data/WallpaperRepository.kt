package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppAccent
import com.example.model.BackdropPreset
import com.example.model.BackgroundTransform
import com.example.model.CountDirection
import com.example.model.DesignStyle
import com.example.model.ElementTransform
import com.example.model.EpochDayUtil
import com.example.model.PlacementScreen
import com.example.model.ScreenAppearanceSnapshot
import com.example.model.TextAlignOption
import com.example.model.ThemeMode
import com.example.model.WallpaperConfig
import com.example.model.WallpaperFont
import com.example.model.WallpaperTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

private val Context.daymarkDataStore: DataStore<Preferences> by preferencesDataStore(name = "daymark_wallpaper_prefs")

class WallpaperRepository(private val appContext: Context) {

    private object Keys {
        val EVENT_TITLE = stringPreferencesKey("event_title")
        val PHRASE_PREFIX = stringPreferencesKey("phrase_prefix")
        val COUNT_DIRECTION = stringPreferencesKey("count_direction")
        val COUNT_FROM_EPOCH_DAY = longPreferencesKey("count_from_epoch_day")
        val TARGET_EPOCH_DAY = longPreferencesKey("target_epoch_day")
        val SHOW_DATE_SUBTITLE = booleanPreferencesKey("show_date_subtitle")
        val SHOW_PROGRESS_BAR = booleanPreferencesKey("show_progress_bar")
        val BACKDROP_PRESET = stringPreferencesKey("backdrop_preset")
        val CUSTOM_PHOTO_PATH = stringPreferencesKey("custom_photo_path")
        val BG_SCALE = floatPreferencesKey("bg_scale")
        val BG_OFFSET_X = floatPreferencesKey("bg_offset_x")
        val BG_OFFSET_Y = floatPreferencesKey("bg_offset_y")
        val SCRIM_ALPHA = floatPreferencesKey("scrim_alpha")
        val FONT = stringPreferencesKey("font")
        val DESIGN_STYLE = stringPreferencesKey("design_style")
        val TEXT_COLOR_ARGB = longPreferencesKey("text_color_argb")
        val ACCENT_COLOR_ARGB = longPreferencesKey("accent_color_argb")
        val TEXT_ALIGN = stringPreferencesKey("text_align")
        val HAS_DROP_SHADOW = booleanPreferencesKey("has_drop_shadow")
        val IS_UPPERCASE = booleanPreferencesKey("is_uppercase")
        val LINK_ELEMENTS = booleanPreferencesKey("link_elements")

        val COUNT_X = floatPreferencesKey("count_x")
        val COUNT_Y = floatPreferencesKey("count_y")
        val COUNT_SCALE = floatPreferencesKey("count_scale")
        val COUNT_ROT = floatPreferencesKey("count_rot")

        val EVENT_X = floatPreferencesKey("event_x")
        val EVENT_Y = floatPreferencesKey("event_y")
        val EVENT_SCALE = floatPreferencesKey("event_scale")
        val EVENT_ROT = floatPreferencesKey("event_rot")

        val SEPARATE_SCREEN_LAYOUTS = booleanPreferencesKey("separate_screen_layouts")
        val LOCK_BACKDROP_PRESET = stringPreferencesKey("lock_backdrop_preset")
        val LOCK_CUSTOM_PHOTO_PATH = stringPreferencesKey("lock_custom_photo_path")
        val LOCK_BG_SCALE = floatPreferencesKey("lock_bg_scale")
        val LOCK_BG_OFFSET_X = floatPreferencesKey("lock_bg_offset_x")
        val LOCK_BG_OFFSET_Y = floatPreferencesKey("lock_bg_offset_y")
        val LOCK_SCRIM_ALPHA = floatPreferencesKey("lock_scrim_alpha")
        val LOCK_COUNT_X = floatPreferencesKey("lock_count_x")
        val LOCK_COUNT_Y = floatPreferencesKey("lock_count_y")
        val LOCK_COUNT_SCALE = floatPreferencesKey("lock_count_scale")
        val LOCK_COUNT_ROT = floatPreferencesKey("lock_count_rot")
        val LOCK_EVENT_X = floatPreferencesKey("lock_event_x")
        val LOCK_EVENT_Y = floatPreferencesKey("lock_event_y")
        val LOCK_EVENT_SCALE = floatPreferencesKey("lock_event_scale")
        val LOCK_EVENT_ROT = floatPreferencesKey("lock_event_rot")

        val APPLIED_HOME_SET = booleanPreferencesKey("applied_home_set")
        val APPLIED_HOME_PRESET = stringPreferencesKey("applied_home_preset")
        val APPLIED_HOME_PHOTO = stringPreferencesKey("applied_home_photo")
        val APPLIED_HOME_BG_SCALE = floatPreferencesKey("applied_home_bg_scale")
        val APPLIED_HOME_BG_X = floatPreferencesKey("applied_home_bg_x")
        val APPLIED_HOME_BG_Y = floatPreferencesKey("applied_home_bg_y")
        val APPLIED_HOME_SCRIM = floatPreferencesKey("applied_home_scrim")
        val APPLIED_HOME_COUNT_X = floatPreferencesKey("applied_home_count_x")
        val APPLIED_HOME_COUNT_Y = floatPreferencesKey("applied_home_count_y")
        val APPLIED_HOME_COUNT_SCALE = floatPreferencesKey("applied_home_count_scale")
        val APPLIED_HOME_COUNT_ROT = floatPreferencesKey("applied_home_count_rot")
        val APPLIED_HOME_EVENT_X = floatPreferencesKey("applied_home_event_x")
        val APPLIED_HOME_EVENT_Y = floatPreferencesKey("applied_home_event_y")
        val APPLIED_HOME_EVENT_SCALE = floatPreferencesKey("applied_home_event_scale")
        val APPLIED_HOME_EVENT_ROT = floatPreferencesKey("applied_home_event_rot")

        val APPLIED_LOCK_SET = booleanPreferencesKey("applied_lock_set")
        val APPLIED_LOCK_PRESET = stringPreferencesKey("applied_lock_preset")
        val APPLIED_LOCK_PHOTO = stringPreferencesKey("applied_lock_photo")
        val APPLIED_LOCK_BG_SCALE = floatPreferencesKey("applied_lock_bg_scale")
        val APPLIED_LOCK_BG_X = floatPreferencesKey("applied_lock_bg_x")
        val APPLIED_LOCK_BG_Y = floatPreferencesKey("applied_lock_bg_y")
        val APPLIED_LOCK_SCRIM = floatPreferencesKey("applied_lock_scrim")
        val APPLIED_LOCK_COUNT_X = floatPreferencesKey("applied_lock_count_x")
        val APPLIED_LOCK_COUNT_Y = floatPreferencesKey("applied_lock_count_y")
        val APPLIED_LOCK_COUNT_SCALE = floatPreferencesKey("applied_lock_count_scale")
        val APPLIED_LOCK_COUNT_ROT = floatPreferencesKey("applied_lock_count_rot")
        val APPLIED_LOCK_EVENT_X = floatPreferencesKey("applied_lock_event_x")
        val APPLIED_LOCK_EVENT_Y = floatPreferencesKey("applied_lock_event_y")
        val APPLIED_LOCK_EVENT_SCALE = floatPreferencesKey("applied_lock_event_scale")
        val APPLIED_LOCK_EVENT_ROT = floatPreferencesKey("applied_lock_event_rot")

        val WALLPAPER_TARGET = stringPreferencesKey("wallpaper_target")
        val DAILY_AUTO_UPDATE = booleanPreferencesKey("daily_auto_update")
        val LAST_APPLIED_TS = longPreferencesKey("last_applied_ts")
        val LAST_APPLIED_EPOCH_DAY = longPreferencesKey("last_applied_epoch_day")
        val ACTIVE_EVENT_ID = longPreferencesKey("active_event_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_ACCENT = stringPreferencesKey("app_accent")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
    }

    val configFlow: Flow<WallpaperConfig> = appContext.daymarkDataStore.data.map { prefs ->
        val today = EpochDayUtil.todayEpochDay()
        val defaultConfig = WallpaperConfig(
            countFromEpochDay = today,
            targetEpochDay = today + 37L
        )
        val savedCustomPath = prefs[Keys.CUSTOM_PHOTO_PATH]?.takeIf { File(it).exists() }
        val savedPreset = prefs[Keys.BACKDROP_PRESET]?.let { name ->
            runCatching { BackdropPreset.valueOf(name) }.getOrNull()
        } ?: defaultConfig.backdropPreset
        val resolvedPreset = if (savedPreset == BackdropPreset.CUSTOM && savedCustomPath == null) {
            BackdropPreset.DAYMARK_HORIZON
        } else {
            savedPreset
        }

        val savedLockCustomPath = prefs[Keys.LOCK_CUSTOM_PHOTO_PATH]?.takeIf { File(it).exists() }
        val savedLockPreset = prefs[Keys.LOCK_BACKDROP_PRESET]?.let { name ->
            runCatching { BackdropPreset.valueOf(name) }.getOrNull()
        } ?: resolvedPreset
        val resolvedLockPreset = if (savedLockPreset == BackdropPreset.CUSTOM && savedLockCustomPath == null) {
            BackdropPreset.DAYMARK_HORIZON
        } else {
            savedLockPreset
        }

        WallpaperConfig(
            eventTitle = prefs[Keys.EVENT_TITLE] ?: defaultConfig.eventTitle,
            phrasePrefix = prefs[Keys.PHRASE_PREFIX] ?: defaultConfig.phrasePrefix,
            countDirection = prefs[Keys.COUNT_DIRECTION]?.let {
                runCatching { CountDirection.valueOf(it) }.getOrNull()
            } ?: defaultConfig.countDirection,
            countFromEpochDay = prefs[Keys.COUNT_FROM_EPOCH_DAY] ?: defaultConfig.countFromEpochDay,
            targetEpochDay = prefs[Keys.TARGET_EPOCH_DAY] ?: defaultConfig.targetEpochDay,
            showDateSubtitle = prefs[Keys.SHOW_DATE_SUBTITLE] ?: defaultConfig.showDateSubtitle,
            showProgressBar = prefs[Keys.SHOW_PROGRESS_BAR] ?: defaultConfig.showProgressBar,
            backdropPreset = resolvedPreset,
            customPhotoPath = savedCustomPath,
            backgroundTransform = BackgroundTransform(
                scale = prefs[Keys.BG_SCALE] ?: defaultConfig.backgroundTransform.scale,
                offsetXFraction = prefs[Keys.BG_OFFSET_X] ?: defaultConfig.backgroundTransform.offsetXFraction,
                offsetYFraction = prefs[Keys.BG_OFFSET_Y] ?: defaultConfig.backgroundTransform.offsetYFraction
            ).clamped(),
            scrimAlpha = prefs[Keys.SCRIM_ALPHA] ?: defaultConfig.scrimAlpha,
            font = prefs[Keys.FONT]?.let {
                runCatching { WallpaperFont.valueOf(it) }.getOrNull()
            } ?: defaultConfig.font,
            designStyle = prefs[Keys.DESIGN_STYLE]?.let {
                runCatching { DesignStyle.valueOf(it) }.getOrNull()
            } ?: defaultConfig.designStyle,
            textColorArgb = prefs[Keys.TEXT_COLOR_ARGB] ?: defaultConfig.textColorArgb,
            accentColorArgb = prefs[Keys.ACCENT_COLOR_ARGB] ?: defaultConfig.accentColorArgb,
            textAlign = prefs[Keys.TEXT_ALIGN]?.let {
                runCatching { TextAlignOption.valueOf(it) }.getOrNull()
            } ?: defaultConfig.textAlign,
            hasDropShadow = prefs[Keys.HAS_DROP_SHADOW] ?: defaultConfig.hasDropShadow,
            isUppercase = prefs[Keys.IS_UPPERCASE] ?: defaultConfig.isUppercase,
            linkElements = prefs[Keys.LINK_ELEMENTS] ?: defaultConfig.linkElements,
            countTransform = ElementTransform(
                xFraction = prefs[Keys.COUNT_X] ?: defaultConfig.countTransform.xFraction,
                yFraction = prefs[Keys.COUNT_Y] ?: defaultConfig.countTransform.yFraction,
                scale = prefs[Keys.COUNT_SCALE] ?: defaultConfig.countTransform.scale,
                rotationDeg = prefs[Keys.COUNT_ROT] ?: defaultConfig.countTransform.rotationDeg
            ).clamped(),
            eventTransform = ElementTransform(
                xFraction = prefs[Keys.EVENT_X] ?: defaultConfig.eventTransform.xFraction,
                yFraction = prefs[Keys.EVENT_Y] ?: defaultConfig.eventTransform.yFraction,
                scale = prefs[Keys.EVENT_SCALE] ?: defaultConfig.eventTransform.scale,
                rotationDeg = prefs[Keys.EVENT_ROT] ?: defaultConfig.eventTransform.rotationDeg
            ).clamped(),
            separateScreenLayouts = prefs[Keys.SEPARATE_SCREEN_LAYOUTS] ?: defaultConfig.separateScreenLayouts,
            lockBackdropPreset = resolvedLockPreset,
            lockCustomPhotoPath = savedLockCustomPath,
            lockBackgroundTransform = BackgroundTransform(
                scale = prefs[Keys.LOCK_BG_SCALE] ?: (prefs[Keys.BG_SCALE] ?: defaultConfig.lockBackgroundTransform.scale),
                offsetXFraction = prefs[Keys.LOCK_BG_OFFSET_X] ?: (prefs[Keys.BG_OFFSET_X] ?: defaultConfig.lockBackgroundTransform.offsetXFraction),
                offsetYFraction = prefs[Keys.LOCK_BG_OFFSET_Y] ?: (prefs[Keys.BG_OFFSET_Y] ?: defaultConfig.lockBackgroundTransform.offsetYFraction)
            ).clamped(),
            lockScrimAlpha = prefs[Keys.LOCK_SCRIM_ALPHA] ?: (prefs[Keys.SCRIM_ALPHA] ?: defaultConfig.lockScrimAlpha),
            lockCountTransform = ElementTransform(
                xFraction = prefs[Keys.LOCK_COUNT_X] ?: defaultConfig.lockCountTransform.xFraction,
                yFraction = prefs[Keys.LOCK_COUNT_Y] ?: defaultConfig.lockCountTransform.yFraction,
                scale = prefs[Keys.LOCK_COUNT_SCALE] ?: defaultConfig.lockCountTransform.scale,
                rotationDeg = prefs[Keys.LOCK_COUNT_ROT] ?: defaultConfig.lockCountTransform.rotationDeg
            ).clamped(),
            lockEventTransform = ElementTransform(
                xFraction = prefs[Keys.LOCK_EVENT_X] ?: defaultConfig.lockEventTransform.xFraction,
                yFraction = prefs[Keys.LOCK_EVENT_Y] ?: defaultConfig.lockEventTransform.yFraction,
                scale = prefs[Keys.LOCK_EVENT_SCALE] ?: defaultConfig.lockEventTransform.scale,
                rotationDeg = prefs[Keys.LOCK_EVENT_ROT] ?: defaultConfig.lockEventTransform.rotationDeg
            ).clamped(),
            wallpaperTarget = prefs[Keys.WALLPAPER_TARGET]?.let {
                runCatching { WallpaperTarget.valueOf(it) }.getOrNull()
            } ?: defaultConfig.wallpaperTarget,
            dailyAutoUpdate = prefs[Keys.DAILY_AUTO_UPDATE] ?: defaultConfig.dailyAutoUpdate,
            lastAppliedTimestampMs = prefs[Keys.LAST_APPLIED_TS] ?: 0L,
            lastAppliedEpochDay = prefs[Keys.LAST_APPLIED_EPOCH_DAY] ?: -1L,
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: defaultConfig.themeMode,
            appAccent = prefs[Keys.APP_ACCENT]?.let {
                runCatching { AppAccent.valueOf(it) }.getOrNull()
            } ?: defaultConfig.appAccent,
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: defaultConfig.useDynamicColor
        )
    }

    suspend fun getConfigOnce(): WallpaperConfig = configFlow.first()

    suspend fun saveConfig(config: WallpaperConfig) {
        appContext.daymarkDataStore.edit { prefs ->
            prefs[Keys.EVENT_TITLE] = config.eventTitle
            prefs[Keys.PHRASE_PREFIX] = config.phrasePrefix
            prefs[Keys.COUNT_DIRECTION] = config.countDirection.name
            prefs[Keys.COUNT_FROM_EPOCH_DAY] = config.countFromEpochDay
            prefs[Keys.TARGET_EPOCH_DAY] = config.targetEpochDay
            prefs[Keys.SHOW_DATE_SUBTITLE] = config.showDateSubtitle
            prefs[Keys.SHOW_PROGRESS_BAR] = config.showProgressBar
            prefs[Keys.BACKDROP_PRESET] = config.backdropPreset.name
            if (config.customPhotoPath != null) {
                prefs[Keys.CUSTOM_PHOTO_PATH] = config.customPhotoPath
            } else {
                prefs.remove(Keys.CUSTOM_PHOTO_PATH)
            }
            prefs[Keys.BG_SCALE] = config.backgroundTransform.scale
            prefs[Keys.BG_OFFSET_X] = config.backgroundTransform.offsetXFraction
            prefs[Keys.BG_OFFSET_Y] = config.backgroundTransform.offsetYFraction
            prefs[Keys.SCRIM_ALPHA] = config.scrimAlpha
            prefs[Keys.FONT] = config.font.name
            prefs[Keys.DESIGN_STYLE] = config.designStyle.name
            prefs[Keys.TEXT_COLOR_ARGB] = config.textColorArgb
            prefs[Keys.ACCENT_COLOR_ARGB] = config.accentColorArgb
            prefs[Keys.TEXT_ALIGN] = config.textAlign.name
            prefs[Keys.HAS_DROP_SHADOW] = config.hasDropShadow
            prefs[Keys.IS_UPPERCASE] = config.isUppercase
            prefs[Keys.LINK_ELEMENTS] = config.linkElements

            prefs[Keys.COUNT_X] = config.countTransform.xFraction
            prefs[Keys.COUNT_Y] = config.countTransform.yFraction
            prefs[Keys.COUNT_SCALE] = config.countTransform.scale
            prefs[Keys.COUNT_ROT] = config.countTransform.rotationDeg

            prefs[Keys.EVENT_X] = config.eventTransform.xFraction
            prefs[Keys.EVENT_Y] = config.eventTransform.yFraction
            prefs[Keys.EVENT_SCALE] = config.eventTransform.scale
            prefs[Keys.EVENT_ROT] = config.eventTransform.rotationDeg

            prefs[Keys.SEPARATE_SCREEN_LAYOUTS] = config.separateScreenLayouts
            prefs[Keys.LOCK_BACKDROP_PRESET] = config.lockBackdropPreset.name
            if (config.lockCustomPhotoPath != null) {
                prefs[Keys.LOCK_CUSTOM_PHOTO_PATH] = config.lockCustomPhotoPath
            } else {
                prefs.remove(Keys.LOCK_CUSTOM_PHOTO_PATH)
            }
            prefs[Keys.LOCK_BG_SCALE] = config.lockBackgroundTransform.scale
            prefs[Keys.LOCK_BG_OFFSET_X] = config.lockBackgroundTransform.offsetXFraction
            prefs[Keys.LOCK_BG_OFFSET_Y] = config.lockBackgroundTransform.offsetYFraction
            prefs[Keys.LOCK_SCRIM_ALPHA] = config.lockScrimAlpha
            prefs[Keys.LOCK_COUNT_X] = config.lockCountTransform.xFraction
            prefs[Keys.LOCK_COUNT_Y] = config.lockCountTransform.yFraction
            prefs[Keys.LOCK_COUNT_SCALE] = config.lockCountTransform.scale
            prefs[Keys.LOCK_COUNT_ROT] = config.lockCountTransform.rotationDeg
            prefs[Keys.LOCK_EVENT_X] = config.lockEventTransform.xFraction
            prefs[Keys.LOCK_EVENT_Y] = config.lockEventTransform.yFraction
            prefs[Keys.LOCK_EVENT_SCALE] = config.lockEventTransform.scale
            prefs[Keys.LOCK_EVENT_ROT] = config.lockEventTransform.rotationDeg

            prefs[Keys.WALLPAPER_TARGET] = config.wallpaperTarget.name
            prefs[Keys.DAILY_AUTO_UPDATE] = config.dailyAutoUpdate
            prefs[Keys.LAST_APPLIED_TS] = config.lastAppliedTimestampMs
            prefs[Keys.LAST_APPLIED_EPOCH_DAY] = config.lastAppliedEpochDay
            prefs[Keys.THEME_MODE] = config.themeMode.name
            prefs[Keys.APP_ACCENT] = config.appAccent.name
            prefs[Keys.USE_DYNAMIC_COLOR] = config.useDynamicColor
        }
    }

    suspend fun markWallpaperApplied(timestampMs: Long, epochDay: Long) {
        appContext.daymarkDataStore.edit { prefs ->
            prefs[Keys.LAST_APPLIED_TS] = timestampMs
            prefs[Keys.LAST_APPLIED_EPOCH_DAY] = epochDay
        }
    }

    suspend fun getActiveEventId(): Long? {
        val raw = appContext.daymarkDataStore.data.first()[Keys.ACTIVE_EVENT_ID] ?: -1L
        return if (raw > 0L) raw else null
    }

    suspend fun setActiveEventId(eventId: Long?) {
        appContext.daymarkDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_EVENT_ID] = eventId ?: -1L
        }
    }

    suspend fun getAppliedSnapshot(screen: PlacementScreen): ScreenAppearanceSnapshot? {
        val prefs = appContext.daymarkDataStore.data.first()
        val isHome = screen == PlacementScreen.HOME
        val isSet = prefs[if (isHome) Keys.APPLIED_HOME_SET else Keys.APPLIED_LOCK_SET] ?: false
        if (!isSet) return null
        val photoPath = prefs[if (isHome) Keys.APPLIED_HOME_PHOTO else Keys.APPLIED_LOCK_PHOTO]
            ?.takeIf { File(it).exists() }
        val savedPreset = prefs[if (isHome) Keys.APPLIED_HOME_PRESET else Keys.APPLIED_LOCK_PRESET]?.let { name ->
            runCatching { BackdropPreset.valueOf(name) }.getOrNull()
        } ?: BackdropPreset.DAYMARK_HORIZON
        val resolvedPreset = if (savedPreset == BackdropPreset.CUSTOM && photoPath == null) {
            BackdropPreset.DAYMARK_HORIZON
        } else {
            savedPreset
        }
        return ScreenAppearanceSnapshot(
            backdropPreset = resolvedPreset,
            customPhotoPath = photoPath,
            backgroundTransform = BackgroundTransform(
                scale = prefs[if (isHome) Keys.APPLIED_HOME_BG_SCALE else Keys.APPLIED_LOCK_BG_SCALE] ?: 1.0f,
                offsetXFraction = prefs[if (isHome) Keys.APPLIED_HOME_BG_X else Keys.APPLIED_LOCK_BG_X] ?: 0f,
                offsetYFraction = prefs[if (isHome) Keys.APPLIED_HOME_BG_Y else Keys.APPLIED_LOCK_BG_Y] ?: 0f
            ).clamped(),
            scrimAlpha = prefs[if (isHome) Keys.APPLIED_HOME_SCRIM else Keys.APPLIED_LOCK_SCRIM] ?: 0.10f,
            countTransform = ElementTransform(
                xFraction = prefs[if (isHome) Keys.APPLIED_HOME_COUNT_X else Keys.APPLIED_LOCK_COUNT_X] ?: 0.5f,
                yFraction = prefs[if (isHome) Keys.APPLIED_HOME_COUNT_Y else Keys.APPLIED_LOCK_COUNT_Y] ?: (if (isHome) 0.38f else 0.54f),
                scale = prefs[if (isHome) Keys.APPLIED_HOME_COUNT_SCALE else Keys.APPLIED_LOCK_COUNT_SCALE] ?: 1.0f,
                rotationDeg = prefs[if (isHome) Keys.APPLIED_HOME_COUNT_ROT else Keys.APPLIED_LOCK_COUNT_ROT] ?: 0f
            ).clamped(),
            eventTransform = ElementTransform(
                xFraction = prefs[if (isHome) Keys.APPLIED_HOME_EVENT_X else Keys.APPLIED_LOCK_EVENT_X] ?: 0.5f,
                yFraction = prefs[if (isHome) Keys.APPLIED_HOME_EVENT_Y else Keys.APPLIED_LOCK_EVENT_Y] ?: (if (isHome) 0.49f else 0.65f),
                scale = prefs[if (isHome) Keys.APPLIED_HOME_EVENT_SCALE else Keys.APPLIED_LOCK_EVENT_SCALE] ?: 1.0f,
                rotationDeg = prefs[if (isHome) Keys.APPLIED_HOME_EVENT_ROT else Keys.APPLIED_LOCK_EVENT_ROT] ?: 0f
            ).clamped()
        )
    }

    suspend fun saveAppliedSnapshot(screen: PlacementScreen, snapshot: ScreenAppearanceSnapshot) {
        val isHome = screen == PlacementScreen.HOME
        appContext.daymarkDataStore.edit { prefs ->
            prefs[if (isHome) Keys.APPLIED_HOME_SET else Keys.APPLIED_LOCK_SET] = true
            prefs[if (isHome) Keys.APPLIED_HOME_PRESET else Keys.APPLIED_LOCK_PRESET] = snapshot.backdropPreset.name
            val photoKey = if (isHome) Keys.APPLIED_HOME_PHOTO else Keys.APPLIED_LOCK_PHOTO
            if (snapshot.customPhotoPath != null) {
                prefs[photoKey] = snapshot.customPhotoPath
            } else {
                prefs.remove(photoKey)
            }
            prefs[if (isHome) Keys.APPLIED_HOME_BG_SCALE else Keys.APPLIED_LOCK_BG_SCALE] = snapshot.backgroundTransform.scale
            prefs[if (isHome) Keys.APPLIED_HOME_BG_X else Keys.APPLIED_LOCK_BG_X] = snapshot.backgroundTransform.offsetXFraction
            prefs[if (isHome) Keys.APPLIED_HOME_BG_Y else Keys.APPLIED_LOCK_BG_Y] = snapshot.backgroundTransform.offsetYFraction
            prefs[if (isHome) Keys.APPLIED_HOME_SCRIM else Keys.APPLIED_LOCK_SCRIM] = snapshot.scrimAlpha
            prefs[if (isHome) Keys.APPLIED_HOME_COUNT_X else Keys.APPLIED_LOCK_COUNT_X] = snapshot.countTransform.xFraction
            prefs[if (isHome) Keys.APPLIED_HOME_COUNT_Y else Keys.APPLIED_LOCK_COUNT_Y] = snapshot.countTransform.yFraction
            prefs[if (isHome) Keys.APPLIED_HOME_COUNT_SCALE else Keys.APPLIED_LOCK_COUNT_SCALE] = snapshot.countTransform.scale
            prefs[if (isHome) Keys.APPLIED_HOME_COUNT_ROT else Keys.APPLIED_LOCK_COUNT_ROT] = snapshot.countTransform.rotationDeg
            prefs[if (isHome) Keys.APPLIED_HOME_EVENT_X else Keys.APPLIED_LOCK_EVENT_X] = snapshot.eventTransform.xFraction
            prefs[if (isHome) Keys.APPLIED_HOME_EVENT_Y else Keys.APPLIED_LOCK_EVENT_Y] = snapshot.eventTransform.yFraction
            prefs[if (isHome) Keys.APPLIED_HOME_EVENT_SCALE else Keys.APPLIED_LOCK_EVENT_SCALE] = snapshot.eventTransform.scale
            prefs[if (isHome) Keys.APPLIED_HOME_EVENT_ROT else Keys.APPLIED_LOCK_EVENT_ROT] = snapshot.eventTransform.rotationDeg
        }
    }

    /**
     * Copies a user-selected image URI from the Android Photo Picker or file picker into internal
     * storage, handling modern formats (HEIC/HEIF/AVIF/WebP/HDR), EXIF rotation, and one-shot
     * content provider streams reliably across Android devices.
     * Any files in [protectedPaths] (e.g. an independently configured Home or Lock photo) are preserved.
     */
    suspend fun persistPickedPhoto(
        uri: Uri,
        protectedPaths: Set<String> = emptySet()
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val maxDimension = 2400
            val decoded = decodePickedUri(uri, maxDimension)
                ?: error("Failed to decode selected image")

            val softwareBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                decoded.config == Bitmap.Config.HARDWARE
            ) {
                val copy = decoded.copy(Bitmap.Config.ARGB_8888, false)
                decoded.recycle()
                copy ?: error("Failed to copy hardware bitmap")
            } else {
                decoded
            }

            try {
                appContext.filesDir.mkdirs()
                val outFile = File(appContext.filesDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
                FileOutputStream(outFile).use { fos ->
                    val ok = softwareBitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                    if (!ok) error("Failed to write compressed wallpaper image")
                }
                if (!outFile.exists() || outFile.length() <= 0L) {
                    error("Saved wallpaper file is empty")
                }
                // Clean up unused older custom wallpaper files while keeping Home & Lock active photos intact
                val keepSet = protectedPaths + outFile.absolutePath
                appContext.filesDir.listFiles()?.forEach { file ->
                    if (file.name.startsWith("custom_wallpaper_") && file.absolutePath !in keepSet) {
                        file.delete()
                    }
                }
                outFile.absolutePath
            } finally {
                if (!softwareBitmap.isRecycled) {
                    softwareBitmap.recycle()
                }
            }
        }.onFailure { err ->
            Log.e(TAG, "persistPickedPhoto failed for uri=$uri", err)
        }
    }

    private fun decodePickedUri(uri: Uri, maxDimension: Int): Bitmap? {
        // 1. Copy URI bytes once into a temporary local file so one-shot ContentProvider streams
        //    never fail on second reads and both ImageDecoder & BitmapFactory can seek freely.
        val tempFile = copyUriToTempFile(uri)
        try {
            if (tempFile != null && tempFile.length() > 0L) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val decoded = runCatching {
                        decodeWithImageDecoder(ImageDecoder.createSource(tempFile), maxDimension)
                    }.getOrNull()
                    if (decoded != null) return decoded
                }

                val fallback = decodeLocalFileWithBitmapFactory(tempFile, maxDimension)
                if (fallback != null) return fallback
            }
        } finally {
            tempFile?.delete()
        }

        // 2. Fallback: decode directly from ContentResolver (covers virtual/cloud Photo Picker URIs)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                decodeWithImageDecoder(
                    ImageDecoder.createSource(appContext.contentResolver, uri),
                    maxDimension
                )
            }.getOrNull()
            if (decoded != null) return decoded
        }

        // 3. Final fallback: direct single-pass BitmapFactory stream decode
        return runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
    }

    private fun copyUriToTempFile(uri: Uri): File? {
        appContext.cacheDir.mkdirs()
        val tempFile = File.createTempFile("daymark_pick_", ".tmp", appContext.cacheDir)
        val copied = runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                true
            } ?: false
        }.getOrDefault(false)

        if (copied && tempFile.length() > 0L) return tempFile

        val copiedViaAfd = runCatching {
            appContext.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                afd.createInputStream().use { input ->
                    FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                }
                true
            } ?: false
        }.getOrDefault(false)

        if (copiedViaAfd && tempFile.length() > 0L) return tempFile

        val copiedViaPfd = runCatching {
            appContext.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                FileInputStream(pfd.fileDescriptor).use { input ->
                    FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                }
                true
            } ?: false
        }.getOrDefault(false)

        if (copiedViaPfd && tempFile.length() > 0L) return tempFile

        tempFile.delete()
        return null
    }

    private fun decodeWithImageDecoder(source: ImageDecoder.Source, maxDimension: Int): Bitmap {
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = false
            decoder.setOnPartialImageListener { true }
            val srcW = info.size.width
            val srcH = info.size.height
            val largest = max(srcW, srcH)
            if (largest > maxDimension && srcW > 0 && srcH > 0) {
                val scale = maxDimension.toFloat() / largest.toFloat()
                val targetW = (srcW * scale).roundToInt().coerceAtLeast(1)
                val targetH = (srcH * scale).roundToInt().coerceAtLeast(1)
                decoder.setTargetSize(targetW, targetH)
            }
        }
    }

    private fun decodeLocalFileWithBitmapFactory(file: File, maxDimension: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, boundsOpts)

        var sampleSize = 1
        if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
            while (boundsOpts.outWidth / sampleSize > maxDimension ||
                boundsOpts.outHeight / sampleSize > maxDimension
            ) {
                sampleSize *= 2
            }
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
    }

    companion object {
        private const val TAG = "WallpaperRepository"
    }
}
