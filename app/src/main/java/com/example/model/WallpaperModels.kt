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
    PLAYFAIR(
        displayName = "Playfair",
        sampleGlyph = "37",
        fontResId = R.font.playfair_display,
        composeFamily = PlayfairDisplayFamily,
        countScaleMultiplier = 1.05f,
        letterSpacingEm = -0.02f
    ),
    SPACE_GROTESK(
        displayName = "Space",
        sampleGlyph = "37",
        fontResId = R.font.space_grotesk,
        composeFamily = SpaceGroteskFamily,
        countScaleMultiplier = 1.0f,
        letterSpacingEm = -0.03f
    ),
    BEBAS_NEUE(
        displayName = "Bebas",
        sampleGlyph = "37",
        fontResId = R.font.bebas_neue,
        composeFamily = BebasNeueFamily,
        countScaleMultiplier = 1.24f,
        letterSpacingEm = 0.04f
    ),
    PLUS_JAKARTA(
        displayName = "Jakarta",
        sampleGlyph = "37",
        fontResId = R.font.plus_jakarta_sans,
        composeFamily = PlusJakartaSansFamily,
        countScaleMultiplier = 0.96f,
        letterSpacingEm = -0.01f
    ),
    JETBRAINS_MONO(
        displayName = "Mono",
        sampleGlyph = "37",
        fontResId = R.font.jetbrains_mono,
        composeFamily = JetBrainsMonoFamily,
        countScaleMultiplier = 0.90f,
        letterSpacingEm = 0.02f
    ),
    CAVEAT(
        displayName = "Caveat",
        sampleGlyph = "37",
        fontResId = R.font.caveat,
        composeFamily = CaveatFamily,
        countScaleMultiplier = 1.22f,
        letterSpacingEm = 0.01f
    )
}

enum class DesignStyle(val displayName: String, val subtitle: String) {
    MINIMAL("Minimal", "Airy type with soft shadow"),
    GLASS_PILL("Glass Pill", "Frosted translucent badge"),
    EDITORIAL("Editorial", "Hairline frame & divider"),
    BOLD_POSTER("Poster", "High-contrast dark plaque"),
    PROGRESS_CARD("Progress", "Glass card with timeline bar")
}

enum class WallpaperTarget(val displayName: String) {
    HOME("Home"),
    LOCK("Lock"),
    BOTH("Both")
}

enum class TextAlignOption(val displayName: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class EditableLayer {
    LINKED,
    COUNT,
    EVENT
}

enum class BackdropPreset(
    val displayName: String,
    @DrawableRes val drawableResId: Int?
) {
    ALPINE_DUSK("Alpine Dusk", R.drawable.img_wall_alpine_dusk_1795241238800),
    TERRACOTTA_DUNES("Terracotta", R.drawable.img_wall_terracotta_dunes_1795241239187),
    MIDNIGHT_OCEAN("Moon Ocean", R.drawable.img_wall_midnight_ocean_1795241238727),
    CUSTOM("Custom", null)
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

data class WallpaperConfig(
    val eventTitle: String = "Kyoto Trip",
    val phrasePrefix: String = "to",
    val countDirection: CountDirection = CountDirection.COUNTDOWN_TO,
    val countFromEpochDay: Long = EpochDayUtil.todayEpochDay(),
    val targetEpochDay: Long = EpochDayUtil.todayEpochDay() + 37L,
    val showDateSubtitle: Boolean = true,
    val showProgressBar: Boolean = false,
    val backdropPreset: BackdropPreset = BackdropPreset.ALPINE_DUSK,
    val customPhotoPath: String? = null,
    val scrimAlpha: Float = 0.16f,
    val font: WallpaperFont = WallpaperFont.PLAYFAIR,
    val designStyle: DesignStyle = DesignStyle.MINIMAL,
    val textColorArgb: Long = 0xFFFDFBF7L,
    val accentColorArgb: Long = 0xFFF5A623L,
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
    val wallpaperTarget: WallpaperTarget = WallpaperTarget.BOTH,
    val dailyAutoUpdate: Boolean = true,
    val lastAppliedTimestampMs: Long = 0L,
    val lastAppliedEpochDay: Long = -1L
)

data class ComputedCountdown(
    val daysCount: Long,
    val primaryCountText: String,
    val eventLineText: String,
    val dateSubtitleText: String,
    val progressFraction: Float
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
