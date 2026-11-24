package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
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
import com.example.model.CountDirection
import com.example.model.DesignStyle
import com.example.model.ElementTransform
import com.example.model.EpochDayUtil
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
import java.io.FileOutputStream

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
            }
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

    /**
     * Copies a user-selected image URI from the Android Photo Picker into internal storage,
     * downscaling safely if huge so background midnight updates never run out of memory
     * or fail due to expired URI permissions.
     */
    suspend fun persistPickedPhoto(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            } ?: error("Cannot read image stream")

            val maxDimension = 2400
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDimension ||
                boundsOpts.outHeight / sampleSize > maxDimension
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded: Bitmap = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: error("Failed to decode image")

            val outFile = File(appContext.filesDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
            // Clean up any previous custom wallpaper files to keep app storage tidy
            appContext.filesDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("custom_wallpaper_") && file.name != outFile.name) {
                    file.delete()
                }
            }

            FileOutputStream(outFile).use { fos ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            decoded.recycle()
            outFile.absolutePath
        }
    }
}
