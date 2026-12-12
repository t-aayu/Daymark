package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BackdropPreset
import com.example.model.BackgroundTransform
import com.example.model.ComputedCountdown
import com.example.model.DesignStyle
import com.example.model.WallpaperFont
import com.example.ui.theme.LocalDaymarkBrandColors
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Compact brand emblem echoing the Daymark cobalt-to-cyan "14 + clock" launcher icon.
 */
@Composable
fun DaymarkBrandBadge(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val brand = LocalDaymarkBrandColors.current
    val corner = size * 0.28f

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(brand.heroBrush)
            .border(
                width = 0.8.dp,
                color = Color.White.copy(alpha = 0.28f),
                shape = RoundedCornerShape(corner)
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "14",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.42f).sp,
                lineHeight = (size.value * 0.44f).sp,
                color = Color.White
            )
            Canvas(modifier = Modifier.size(size * 0.24f)) {
                val stroke = (this.size.minDimension * 0.14f).coerceAtLeast(1f)
                val inset = stroke
                drawArc(
                    color = Color(0xFFB2F3F8),
                    startAngle = -55f,
                    sweepAngle = 295f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(this.size.width - inset * 2f, this.size.height - inset * 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                drawLine(
                    color = Color.White,
                    start = Offset(cx, cy),
                    end = Offset(cx, cy - this.size.height * 0.22f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White,
                    start = Offset(cx, cy),
                    end = Offset(cx + this.size.width * 0.16f, cy + this.size.height * 0.12f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Lightweight glassmorphic Material 3 container with subtle translucent fill and hairline highlight.
 * Uses layered translucent colors rather than costly real-time blur for 60/120fps scrolling.
 */
@Composable
fun DaymarkGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val brand = LocalDaymarkBrandColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val containerColor = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (brand.isDark) 0.55f else 0.72f)
    } else {
        brand.glassSurface
    }
    val borderBrush = if (highlighted) {
        Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                brand.gradientEnd.copy(alpha = 0.65f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                brand.glassHighlight,
                brand.glassBorder
            )
        )
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = containerColor,
            border = BorderStroke(if (highlighted) 1.4.dp else 1.dp, borderBrush),
            modifier = modifier
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = containerColor,
            border = BorderStroke(if (highlighted) 1.4.dp else 1.dp, borderBrush),
            modifier = modifier
        ) {
            Column(content = content)
        }
    }
}

/**
 * Reusable live miniature wallpaper preview showing a backdrop, design style,
 * font, color, and live countdown values at phone aspect proportions.
 */
@Composable
fun WallpaperMiniPreview(
    preset: BackdropPreset,
    customPhotoPath: String?,
    designStyle: DesignStyle,
    font: WallpaperFont,
    textColorArgb: Long,
    scrimAlpha: Float,
    computed: ComputedCountdown,
    showDateSubtitle: Boolean,
    showProgressBar: Boolean,
    isUppercase: Boolean,
    modifier: Modifier = Modifier,
    backgroundTransform: BackgroundTransform = BackgroundTransform(),
    aspectRatio: Float = 9f / 15.5f,
    cornerRadius: Dp = 18.dp
) {
    val textColor = Color(textColorArgb)
    val displayCount = if (isUppercase) computed.primaryCountText.uppercase() else computed.primaryCountText
    val displayEvent = if (isUppercase) computed.eventLineText.uppercase() else computed.eventLineText

    Box(
        modifier = modifier
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF0A1426))
    ) {
        WallpaperPresetBackground(
            preset = preset,
            customPhotoPath = customPhotoPath,
            backgroundTransform = backgroundTransform,
            modifier = Modifier.fillMaxSize()
        )

        if (scrimAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF060B14).copy(alpha = scrimAlpha.coerceIn(0f, 0.7f)))
            )
        }

        // Subtle atmospheric vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.22f),
                        0.3f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.36f)
                    )
                )
        )

        // Minimal lock-screen clock hint
        Text(
            text = "12:00",
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Light,
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.45f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
        )

        // Center live countdown preview block
        val blockModifier = when (designStyle) {
            DesignStyle.MINIMAL -> Modifier.padding(horizontal = 10.dp)
            DesignStyle.GLASS_PILL, DesignStyle.PROGRESS_CARD -> Modifier
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0A1628).copy(alpha = 0.46f))
                .border(0.8.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
            DesignStyle.TIME_RING -> Modifier
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFF08162E).copy(alpha = 0.38f))
                .border(1.dp, Color(0xFF79E3E8).copy(alpha = 0.62f), RoundedCornerShape(999.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp)
            DesignStyle.EDITORIAL -> Modifier
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF0A101C).copy(alpha = 0.28f))
                .border(0.8.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
            DesignStyle.BOLD_POSTER -> Modifier
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0B111E).copy(alpha = 0.84f))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .then(blockModifier),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = displayCount,
                style = TextStyle(
                    fontFamily = font.composeFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.45f),
                        offset = Offset(0f, 2f),
                        blurRadius = 6f
                    )
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = displayEvent,
                style = TextStyle(
                    fontFamily = font.composeFamily,
                    fontSize = 10.sp,
                    color = textColor.copy(alpha = 0.90f),
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showDateSubtitle) {
                Text(
                    text = computed.dateSubtitleText,
                    style = TextStyle(
                        fontFamily = font.composeFamily,
                        fontSize = 8.sp,
                        color = textColor.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 1
                )
            }
            if (showProgressBar || designStyle == DesignStyle.PROGRESS_CARD) {
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(58.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.28f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(computed.progressFraction.coerceIn(0.08f, 1f))
                            .clip(CircleShape)
                            .background(Color(0xFF79E3E8))
                    )
                }
            }
        }

        // Bottom gesture pill accent
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .width(26.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.35f))
        )
    }
}
