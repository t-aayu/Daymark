package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.FontRes
import androidx.compose.ui.text.font.FontFamily
import com.example.R
import com.example.ui.theme.BebasNeueFamily
import com.example.ui.theme.CaveatFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

enum class CountDirection(val label: String) {
    COUNTDOWN_TO("Count Down To"),
    COUNT_UP_FROM("Count Up From")
}

enum class WallpaperFont(
    val displayName: String,
    val sampleGlyph: String,
    @FontRes val fontResId: Int,
    val composeFamily: FontFamily,
    val countScaleMultiplier: Float = 1.0f,
    val letterSpacingEm: Float = 0.0f
) {
    SPACE_GROTESK(
        displayName = "Space",
        sampleGlyph = "14",
        fontResId = R.font.space_grotesk,
        composeFamily = SpaceGroteskFamily,
        countScaleMultiplier = 1.0f,
        letterSpacingEm = -0.03f
    ),
    PLUS_JAKARTA(
        displayName = "Jakarta",
        sampleGlyph = "14",
        fontResId = R.font.plus_jakarta_sans,
        composeFamily = PlusJakartaSansFamily,
        countScaleMultiplier = 0.96f,
        letterSpacingEm = -0.01f
    ),
    PLAYFAIR(
        displayName = "Playfair",
        sampleGlyph = "14",
        fontResId = R.font.playfair_display,
        composeFamily = PlayfairDisplayFamily,
        countScaleMultiplier = 1.05f,
        letterSpacingEm = -0.02f
    ),
    BEBAS_NEUE(
        displayName = "Bebas",
        sampleGlyph = "14",
        fontResId = R.font.bebas_neue,
        composeFamily = BebasNeueFamily,
        countScaleMultiplier = 1.24f,
        letterSpacingEm = 0.04f
    ),
    JETBRAINS_MONO(
        displayName = "Mono",
        sampleGlyph = "14",
        fontResId = R.font.jetbrains_mono,
        composeFamily = JetBrainsMonoFamily,
        countScaleMultiplier = 0.90f,
        letterSpacingEm = 0.02f
    ),
    CAVEAT(
        displayName = "Caveat",
        sampleGlyph = "14",
        fontResId = R.font.caveat,
        composeFamily = CaveatFamily,
        countScaleMultiplier = 1.22f,
        letterSpacingEm = 0.01f
    )
}

enum class DesignStyle(val displayName: String, val subtitle: String) {
    MINIMAL("Minimal", "Airy type with soft shadow"),
    GLASS_PILL("Glass Pill", "Frosted translucent badge"),
    TIME_RING("Time Ring", "Minimal orbital clock motif"),
    EDITORIAL("Editorial", "Hairline frame & divider"),
    BOLD_POSTER("Poster", "High-contrast dark plaque"),
    PROGRESS_CARD("Progress", "Glass card with timeline bar")
}

enum class WallpaperTarget(val displayName: String) {
    HOME("Home"),
    LOCK("Lock"),
    BOTH("Both")
}

enum class PlacementScreen(val displayName: String) {
    HOME("Home"),
    LOCK("Lock")
}

enum class ThemeMode(val displayName: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class AppAccent(
    val displayName: String,
    val previewColorArgb: Long
) {
    DAYMARK_BLUE("Daymark Blue", 0xFF1769C2L),
    DEEP_TEAL("Deep Teal", 0xFF0F766EL),
    SLATE_BLUE("Slate Blue", 0xFF4A6994L),
    FOREST_SAGE("Forest Sage", 0xFF3E7356L),
    WARM_TERRACOTTA("Warm Terracotta", 0xFFC85D3EL)
}

enum class TextAlignOption(val displayName: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class EditableLayer {
    LINKED,
    COUNT,
    EVENT,
    BACKGROUND
}

enum class BackdropPreset(
    val displayName: String,
    @DrawableRes val drawableResId: Int?,
    val gradientStartArgb: Long = 0xFF1053A5L,
    val gradientMidArgb: Long = 0xFF1769C2L,
    val gradientEndArgb: Long = 0xFF00B8C9L,
    val hasAbstractTimeArcs: Boolean = false
) {
    DAYMARK_HORIZON(
        displayName = "Cobalt Cyan",
        drawableResId = null,
        gradientStartArgb = 0xFF1053A5L,
        gradientMidArgb = 0xFF1769C2L,
        gradientEndArgb = 0xFF00B8C9L
    ),
    MIDNIGHT_AURORA(
        displayName = "Midnight",
        drawableResId = null,
        gradientStartArgb = 0xFF050B16L,
        gradientMidArgb = 0xFF0D2142L,
        gradientEndArgb = 0xFF074C66L
    ),
    TIME_RINGS(
        displayName = "Time Rings",
        drawableResId = null,
        gradientStartArgb = 0xFF0B2552L,
        gradientMidArgb = 0xFF135EAEL,
        gradientEndArgb = 0xFF00A7BBL,
        hasAbstractTimeArcs = true
    ),
    NOCTURNE_SLATE(
        displayName = "Nocturne",
        drawableResId = null,
        gradientStartArgb = 0xFF080D18L,
        gradientMidArgb = 0xFF121C30L,
        gradientEndArgb = 0xFF192B47L
    ),
    ALPINE_DUSK("Alpine Dusk", R.drawable.img_wall_alpine_dusk_1795241238800),
    TERRACOTTA_DUNES("Terracotta", R.drawable.img_wall_terracotta_dunes_1795241239187),
    MIDNIGHT_OCEAN("Moon Ocean", R.drawable.img_wall_midnight_ocean_1795241238727),
    CUSTOM("Custom", null)
}

enum class TemplateCategory(val displayName: String) {
    ALL("All"),
    MINIMAL("Minimal"),
    GRADIENT("Gradient"),
    MIDNIGHT("Midnight"),
    TYPOGRAPHY("Typography"),
    CLOCK("Clock"),
    ABSTRACT("Abstract")
}

data class WallpaperTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: TemplateCategory,
    val backdropPreset: BackdropPreset,
    val designStyle: DesignStyle,
    val font: WallpaperFont,
    val textColorArgb: Long,
    val scrimAlpha: Float,
    val isUppercase: Boolean = false,
    val showProgressBar: Boolean = false,
    val showDateSubtitle: Boolean = true
)

object CuratedWallpaperTemplates {
    val all: List<WallpaperTemplate> = listOf(
        WallpaperTemplate(
            id = "daymark_signature",
            title = "Daymark Signature",
            subtitle = "Cobalt-to-cyan icon gradient",
            category = TemplateCategory.GRADIENT,
            backdropPreset = BackdropPreset.DAYMARK_HORIZON,
            designStyle = DesignStyle.MINIMAL,
            font = WallpaperFont.SPACE_GROTESK,
            textColorArgb = 0xFFFFFFFFL,
            scrimAlpha = 0.06f
        ),
        WallpaperTemplate(
            id = "midnight_glass",
            title = "Midnight Glass",
            subtitle = "Deep navy with frosted pill",
            category = TemplateCategory.MIDNIGHT,
            backdropPreset = BackdropPreset.MIDNIGHT_AURORA,
            designStyle = DesignStyle.GLASS_PILL,
            font = WallpaperFont.PLUS_JAKARTA,
            textColorArgb = 0xFFFFFFFFL,
            scrimAlpha = 0.12f
        ),
        WallpaperTemplate(
            id = "orbital_clock",
            title = "Orbital Clock",
            subtitle = "Minimal time-ring framing",
            category = TemplateCategory.CLOCK,
            backdropPreset = BackdropPreset.TIME_RINGS,
            designStyle = DesignStyle.TIME_RING,
            font = WallpaperFont.SPACE_GROTESK,
            textColorArgb = 0xFFFFFFFFL,
            scrimAlpha = 0.08f
        ),
        WallpaperTemplate(
            id = "quiet_nocturne",
            title = "Quiet Nocturne",
            subtitle = "Pure minimalist countdown",
            category = TemplateCategory.MINIMAL,
            backdropPreset = BackdropPreset.NOCTURNE_SLATE,
            designStyle = DesignStyle.MINIMAL,
            font = WallpaperFont.JETBRAINS_MONO,
            textColorArgb = 0xFF79E3E8L,
            scrimAlpha = 0.08f
        ),
        WallpaperTemplate(
            id = "editorial_serif",
            title = "Editorial Serif",
            subtitle = "Hairline rule & classic serif",
            category = TemplateCategory.TYPOGRAPHY,
            backdropPreset = BackdropPreset.ALPINE_DUSK,
            designStyle = DesignStyle.EDITORIAL,
            font = WallpaperFont.PLAYFAIR,
            textColorArgb = 0xFFFDFBF7L,
            scrimAlpha = 0.22f
        ),
        WallpaperTemplate(
            id = "bold_poster",
            title = "Display Poster",
            subtitle = "Tall display numerals & plaque",
            category = TemplateCategory.TYPOGRAPHY,
            backdropPreset = BackdropPreset.TERRACOTTA_DUNES,
            designStyle = DesignStyle.BOLD_POSTER,
            font = WallpaperFont.BEBAS_NEUE,
            textColorArgb = 0xFFFFFFFFL,
            scrimAlpha = 0.18f,
            isUppercase = true
        ),
        WallpaperTemplate(
            id = "horizon_progress",
            title = "Journey Glass",
            subtitle = "Translucent card with progress",
            category = TemplateCategory.ABSTRACT,
            backdropPreset = BackdropPreset.TIME_RINGS,
            designStyle = DesignStyle.PROGRESS_CARD,
            font = WallpaperFont.PLUS_JAKARTA,
            textColorArgb = 0xFFFFFFFFL,
            scrimAlpha = 0.10f,
            showProgressBar = true
        ),
        WallpaperTemplate(
            id = "moon_ocean",
            title = "Moonlit Tide",
            subtitle = "Calm ocean horizon at dusk",
            category = TemplateCategory.MIDNIGHT,
            backdropPreset = BackdropPreset.MIDNIGHT_OCEAN,
            designStyle = DesignStyle.GLASS_PILL,
            font = WallpaperFont.SPACE_GROTESK,
            textColorArgb = 0xFFFFFFFFL,
            scrimAlpha = 0.16f
        )
    )
}

data class ElementTransform(
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.40f,
    val scale: Float = 1.0f,
    val rotationDeg: Float = 0f
) {
    fun clamped(): ElementTransform = copy(
        xFraction = xFraction.coerceIn(0.08f, 0.92f),
        yFraction = yFraction.coerceIn(0.08f, 0.92f),
        scale = scale.coerceIn(0.45f, 2.8f),
        rotationDeg = rotationDeg.coerceIn(-45f, 45f)
    )
}

data class BackgroundTransform(
    val scale: Float = 1.0f,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f
) {
    fun clamped(): BackgroundTransform {
        val safeScale = scale.coerceIn(MIN_SCALE, MAX_SCALE)
        val maxOffset = (0.65f + (safeScale - 1f).coerceAtLeast(0f) * 0.55f).coerceIn(0.65f, 2.2f)
        return BackgroundTransform(
            scale = safeScale,
            offsetXFraction = offsetXFraction.coerceIn(-maxOffset, maxOffset),
            offsetYFraction = offsetYFraction.coerceIn(-maxOffset, maxOffset)
        )
    }

    val isDefault: Boolean
        get() = abs(scale - 1.0f) < 0.005f &&
            abs(offsetXFraction) < 0.005f &&
            abs(offsetYFraction) < 0.005f

    companion object {
        const val MIN_SCALE = 0.5f
        const val MAX_SCALE = 3.5f
    }
}

data class ScreenAppearanceSnapshot(
    val backdropPreset: BackdropPreset = BackdropPreset.DAYMARK_HORIZON,
    val customPhotoPath: String? = null,
    val backgroundTransform: BackgroundTransform = BackgroundTransform(),
    val scrimAlpha: Float = 0.10f,
    val countTransform: ElementTransform = ElementTransform(0.5f, 0.38f, 1.0f, 0f),
    val eventTransform: ElementTransform = ElementTransform(0.5f, 0.49f, 1.0f, 0f)
) {
    fun hasDifferentBackdropFrom(other: ScreenAppearanceSnapshot): Boolean =
        backdropPreset != other.backdropPreset ||
            customPhotoPath != other.customPhotoPath ||
            backgroundTransform != other.backgroundTransform ||
            abs(scrimAlpha - other.scrimAlpha) > 0.005f
}

data class WallpaperConfig(
    val eventTitle: String = "Kyoto Trip",
    val phrasePrefix: String = "to",
    val countDirection: CountDirection = CountDirection.COUNTDOWN_TO,
    val countFromEpochDay: Long = EpochDayUtil.todayEpochDay(),
    val targetEpochDay: Long = EpochDayUtil.todayEpochDay() + 37L,
    val showDateSubtitle: Boolean = true,
    val showProgressBar: Boolean = false,
    val backdropPreset: BackdropPreset = BackdropPreset.DAYMARK_HORIZON,
    val customPhotoPath: String? = null,
    val backgroundTransform: BackgroundTransform = BackgroundTransform(),
    val scrimAlpha: Float = 0.10f,
    val font: WallpaperFont = WallpaperFont.SPACE_GROTESK,
    val designStyle: DesignStyle = DesignStyle.MINIMAL,
    val textColorArgb: Long = 0xFFFFFFFFL,
    val accentColorArgb: Long = 0xFF00B8C9L,
    val textAlign: TextAlignOption = TextAlignOption.CENTER,
    val hasDropShadow: Boolean = true,
    val isUppercase: Boolean = false,
    val linkElements: Boolean = false,
    val countTransform: ElementTransform = ElementTransform(
        xFraction = 0.5f,
        yFraction = 0.38f,
        scale = 1.0f,
        rotationDeg = 0f
    ),
    val eventTransform: ElementTransform = ElementTransform(
        xFraction = 0.5f,
        yFraction = 0.49f,
        scale = 1.0f,
        rotationDeg = 0f
    ),
    val separateScreenLayouts: Boolean = false,
    val lockBackdropPreset: BackdropPreset = BackdropPreset.DAYMARK_HORIZON,
    val lockCustomPhotoPath: String? = null,
    val lockBackgroundTransform: BackgroundTransform = BackgroundTransform(),
    val lockScrimAlpha: Float = 0.10f,
    val lockCountTransform: ElementTransform = ElementTransform(
        xFraction = 0.5f,
        yFraction = 0.54f,
        scale = 1.0f,
        rotationDeg = 0f
    ),
    val lockEventTransform: ElementTransform = ElementTransform(
        xFraction = 0.5f,
        yFraction = 0.65f,
        scale = 1.0f,
        rotationDeg = 0f
    ),
    val wallpaperTarget: WallpaperTarget = WallpaperTarget.BOTH,
    val dailyAutoUpdate: Boolean = true,
    val lastAppliedTimestampMs: Long = 0L,
    val lastAppliedEpochDay: Long = -1L,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appAccent: AppAccent = AppAccent.DAYMARK_BLUE,
    val useDynamicColor: Boolean = false
) {
    fun countTransformFor(screen: PlacementScreen): ElementTransform =
        if (separateScreenLayouts && screen == PlacementScreen.LOCK) lockCountTransform else countTransform

    fun eventTransformFor(screen: PlacementScreen): ElementTransform =
        if (separateScreenLayouts && screen == PlacementScreen.LOCK) lockEventTransform else eventTransform

    fun backdropPresetFor(screen: PlacementScreen): BackdropPreset =
        if (separateScreenLayouts && screen == PlacementScreen.LOCK) lockBackdropPreset else backdropPreset

    fun customPhotoPathFor(screen: PlacementScreen): String? =
        if (separateScreenLayouts && screen == PlacementScreen.LOCK) lockCustomPhotoPath else customPhotoPath

    fun backgroundTransformFor(screen: PlacementScreen): BackgroundTransform =
        if (separateScreenLayouts && screen == PlacementScreen.LOCK) lockBackgroundTransform else backgroundTransform

    fun scrimAlphaFor(screen: PlacementScreen): Float =
        if (separateScreenLayouts && screen == PlacementScreen.LOCK) lockScrimAlpha else scrimAlpha

    fun snapshotFor(screen: PlacementScreen): ScreenAppearanceSnapshot =
        ScreenAppearanceSnapshot(
            backdropPreset = backdropPresetFor(screen),
            customPhotoPath = customPhotoPathFor(screen),
            backgroundTransform = backgroundTransformFor(screen),
            scrimAlpha = scrimAlphaFor(screen),
            countTransform = countTransformFor(screen),
            eventTransform = eventTransformFor(screen)
        )
}

data class ComputedCountdown(
    val daysCount: Long,
    val primaryCountText: String,
    val eventLineText: String,
    val dateSubtitleText: String,
    val progressFraction: Float
)

data class MidnightClockSnapshot(
    val hoursRemaining: Int,
    val minutesRemaining: Int,
    val secondsRemaining: Int,
    val dayElapsedFraction: Float,
    val formattedTodayDate: String,
    val shortRemainingLabel: String
)

/**
 * API-24-safe local calendar day math (no java.time required).
 */
object EpochDayUtil {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        return calendarToEpochDay(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
    }

    fun calendarToEpochDay(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, dayOfMonth, 0, 0, 0)
        }
        return Math.floorDiv(utc.timeInMillis, MILLIS_PER_DAY)
    }

    fun utcMillisToEpochDay(utcMillis: Long): Long {
        return Math.floorDiv(utcMillis, MILLIS_PER_DAY)
    }

    fun epochDayToUtcMillis(epochDay: Long): Long {
        return epochDay * MILLIS_PER_DAY
    }

    fun formatEpochDay(epochDay: Long, pattern: String = "MMM d, yyyy"): String {
        val sdf = SimpleDateFormat(pattern, Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(epochDayToUtcMillis(epochDay)))
    }

    fun formatTimestamp(timestampMs: Long): String {
        if (timestampMs <= 0L) return ""
        val sdf = SimpleDateFormat("MMM d · h:mm a", Locale.getDefault())
        return sdf.format(Date(timestampMs))
    }

    fun nextMidnightTriggerMillis(): Long {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 5)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun formatTimeUntilMidnight(): String {
        val now = System.currentTimeMillis()
        val next = nextMidnightTriggerMillis()
        val diffMs = (next - now).coerceAtLeast(0L)
        val totalMinutes = diffMs / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    }

    fun currentMidnightSnapshot(nowCal: Calendar = Calendar.getInstance()): MidnightClockSnapshot {
        val startOfDay = (nowCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nextMidnight = (startOfDay.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val nowMs = nowCal.timeInMillis
        val totalDayMs = (nextMidnight.timeInMillis - startOfDay.timeInMillis).coerceAtLeast(1L)
        val elapsedMs = (nowMs - startOfDay.timeInMillis).coerceIn(0L, totalDayMs)
        val remainingMs = (nextMidnight.timeInMillis - nowMs).coerceAtLeast(0L)

        val totalSeconds = (remainingMs / 1000L).toInt()
        val hours = (totalSeconds / 3600).coerceIn(0, 23)
        val minutes = ((totalSeconds % 3600) / 60).coerceIn(0, 59)
        val seconds = (totalSeconds % 60).coerceIn(0, 59)

        val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        val shortLabel = if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"

        return MidnightClockSnapshot(
            hoursRemaining = hours,
            minutesRemaining = minutes,
            secondsRemaining = seconds,
            dayElapsedFraction = (elapsedMs.toFloat() / totalDayMs.toFloat()).coerceIn(0f, 1f),
            formattedTodayDate = dateFmt.format(nowCal.time),
            shortRemainingLabel = shortLabel
        )
    }

    fun compute(config: WallpaperConfig, todayEpochDay: Long = todayEpochDay()): ComputedCountdown {
        val cleanEvent = config.eventTitle.trim().ifEmpty { "My Event" }
        val cleanPrefix = config.phrasePrefix.trim()

        val rawDays: Long
        val countText: String
        val eventLine: String
        val subtitle: String
        val progress: Float

        when (config.countDirection) {
            CountDirection.COUNTDOWN_TO -> {
                rawDays = config.targetEpochDay - todayEpochDay
                countText = when {
                    rawDays > 1L -> "$rawDays days"
                    rawDays == 1L -> "1 day"
                    rawDays == 0L -> "Today"
                    rawDays == -1L -> "1 day ago"
                    else -> "${abs(rawDays)} days ago"
                }
                val prefix = cleanPrefix.ifEmpty { "to" }
                eventLine = if (rawDays == 0L) cleanEvent else "$prefix $cleanEvent"
                subtitle = formatEpochDay(config.targetEpochDay)

                val totalSpan = (config.targetEpochDay - config.countFromEpochDay).coerceAtLeast(1L)
                val elapsed = (todayEpochDay - config.countFromEpochDay).coerceIn(0L, totalSpan)
                progress = elapsed.toFloat() / totalSpan.toFloat()
            }

            CountDirection.COUNT_UP_FROM -> {
                rawDays = todayEpochDay - config.countFromEpochDay
                countText = when {
                    rawDays == 1L -> "1 day"
                    rawDays >= 0L -> "$rawDays days"
                    rawDays == -1L -> "Starts tomorrow"
                    else -> "In ${abs(rawDays)} days"
                }
                val prefix = cleanPrefix.ifEmpty { "since" }
                eventLine = "$prefix $cleanEvent"
                subtitle = "Started ${formatEpochDay(config.countFromEpochDay)}"
                progress = if (config.targetEpochDay > config.countFromEpochDay) {
                    val totalSpan = (config.targetEpochDay - config.countFromEpochDay).coerceAtLeast(1L)
                    rawDays.coerceIn(0L, totalSpan).toFloat() / totalSpan.toFloat()
                } else {
                    1f
                }
            }
        }

        val finalCount = if (config.isUppercase) countText.uppercase(Locale.getDefault()) else countText
        val finalEvent = if (config.isUppercase) eventLine.uppercase(Locale.getDefault()) else eventLine
        val finalSubtitle = if (config.isUppercase) subtitle.uppercase(Locale.getDefault()) else subtitle

        return ComputedCountdown(
            daysCount = rawDays,
            primaryCountText = finalCount,
            eventLineText = finalEvent,
            dateSubtitleText = finalSubtitle,
            progressFraction = progress.coerceIn(0f, 1f)
        )
    }
}
