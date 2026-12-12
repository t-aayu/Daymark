package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.CountdownEventEntity
import com.example.model.CountDirection
import com.example.model.CuratedWallpaperTemplates
import com.example.model.EpochDayUtil
import com.example.model.MidnightClockSnapshot
import com.example.model.PlacementScreen
import com.example.model.WallpaperConfig
import com.example.model.WallpaperTemplate
import com.example.ui.components.DaymarkGlassCard
import com.example.ui.components.WallpaperMiniPreview
import com.example.ui.theme.CountdownDigitTextStyle
import com.example.ui.theme.LocalDaymarkBrandColors
import com.example.ui.theme.SageSuccess
import com.example.viewmodel.DaymarkUiState
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    uiState: DaymarkUiState,
    onTogglePauseUpdates: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenFullScreenPreview: () -> Unit,
    onSelectPreviewScreen: (PlacementScreen) -> Unit,
    onOpenTemplates: () -> Unit,
    onApplyWallpaperClick: () -> Unit,
    onSelectSavedEvent: (CountdownEventEntity) -> Unit,
    onDeleteSavedEvent: (Long) -> Unit,
    onApplyTemplate: (WallpaperTemplate) -> Unit,
    modifier: Modifier = Modifier
) {
    val computed = remember(
        uiState.config.eventTitle,
        uiState.config.phrasePrefix,
        uiState.config.countDirection,
        uiState.config.countFromEpochDay,
        uiState.config.targetEpochDay,
        uiState.config.isUppercase,
        uiState.todayEpochDay
    ) {
        EpochDayUtil.compute(uiState.config, todayEpochDay = uiState.todayEpochDay)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Hero Midnight Countdown Card (Visual Centrepiece)
            MidnightCountdownHeroCard(
                snapshot = uiState.midnightClock,
                dailyAutoUpdate = uiState.config.dailyAutoUpdate,
                isApplying = uiState.isApplyingWallpaper,
                onTogglePauseUpdates = onTogglePauseUpdates
            )

            // 2. Active Event Wallpaper Preview & Quick Actions
            ActiveWallpaperShowcaseCard(
                config = uiState.config,
                editingScreen = uiState.editingScreen,
                computed = computed,
                isApplying = uiState.isApplyingWallpaper,
                onSelectPreviewScreen = onSelectPreviewScreen,
                onPreviewClick = onOpenFullScreenPreview,
                onCustomizeClick = onOpenStudio,
                onApplyClick = onApplyWallpaperClick
            )

            // 3. Saved Countdowns (Room DB — cleanly handles empty state)
            DashboardSavedEventsSection(
                savedEvents = uiState.savedEvents,
                activeEventId = uiState.activeEventId,
                todayEpochDay = uiState.todayEpochDay,
                onSelectEvent = onSelectSavedEvent,
                onDeleteEvent = onDeleteSavedEvent,
                onOpenStudio = onOpenStudio
            )

            // 4. Curated Templates Preview Strip
            DashboardTemplatesPreviewSection(
                computed = computed,
                onApplyTemplate = onApplyTemplate,
                onSeeAllClick = onOpenTemplates
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MidnightCountdownHeroCard(
    snapshot: MidnightClockSnapshot,
    dailyAutoUpdate: Boolean,
    isApplying: Boolean,
    onTogglePauseUpdates: () -> Unit
) {
    val brand = LocalDaymarkBrandColors.current
    val isPaused = !dailyAutoUpdate
    val animatedProgress by animateFloatAsState(
        targetValue = snapshot.dayElapsedFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "day_progress_anim"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(brand.heroBrush)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.08f)
                    )
                ),
                shape = RoundedCornerShape(28.dp)
            )
            .testTag("dashboard_midnight_hero_card")
    ) {
        // Subtle light arcs echoing the Daymark icon's circular clock & soft lighting
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.16f),
                    radius = size.width * 0.60f
                ),
                radius = size.width * 0.60f,
                center = Offset(size.width * 0.88f, size.height * 0.16f)
            )
            val arcRadius = size.width * 0.42f
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = arcRadius,
                center = Offset(size.width * 0.92f, size.height * 0.20f),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top metadata row: Today's date + Pause/Resume pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = snapshot.formattedTodayDate,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = onTogglePauseUpdates,
                    enabled = !isApplying,
                    shape = RoundedCornerShape(999.dp),
                    color = if (isPaused) Color(0xFF0A1D36).copy(alpha = 0.56f)
                    else Color.White.copy(alpha = 0.18f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isPaused) brand.cyanHighlight.copy(alpha = 0.8f)
                        else Color.White.copy(alpha = 0.26f)
                    ),
                    modifier = Modifier.testTag("pause_resume_homepage_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            tint = if (isPaused) brand.cyanHighlight else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isPaused) {
                                stringResource(R.string.action_resume_updates)
                            } else {
                                stringResource(R.string.action_pause_updates)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Centerpiece HH : MM : SS Midnight Countdown
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = Color(0xFFBDF6FA),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.dashboard_midnight_target),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedTimeUnitBox(
                        value = snapshot.hoursRemaining,
                        unitLabel = stringResource(R.string.dashboard_unit_hours),
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 88.dp)
                    )
                    TimeColonSeparator()
                    AnimatedTimeUnitBox(
                        value = snapshot.minutesRemaining,
                        unitLabel = stringResource(R.string.dashboard_unit_minutes),
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 88.dp)
                    )
                    TimeColonSeparator()
                    AnimatedTimeUnitBox(
                        value = snapshot.secondsRemaining,
                        unitLabel = stringResource(R.string.dashboard_unit_seconds),
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 88.dp)
                    )
                }
            }

            // Minimal Day Passage Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_day_progress),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                    Text(
                        text = "${(animatedProgress * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCFF9FC)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress.coerceIn(0.02f, 1f))
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.White.copy(alpha = 0.92f), Color(0xFF9DF2F7))
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedTimeUnitBox(
    value: Int,
    unitLabel: String,
    modifier: Modifier = Modifier
) {
    val formatted = "%02d".format(value)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.15f))
                .border(
                    width = 0.9.dp,
                    color = Color.White.copy(alpha = 0.26f),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(vertical = 10.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = formatted,
                transitionSpec = {
                    (slideInVertically { it / 3 } + fadeIn()) togetherWith
                        (slideOutVertically { -it / 3 } + fadeOut())
                },
                label = "countdown_digit_$unitLabel"
            ) { targetText ->
                Text(
                    text = targetText,
                    style = CountdownDigitTextStyle,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        Text(
            text = unitLabel,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f),
            maxLines = 1
        )
    }
}

@Composable
private fun TimeColonSeparator() {
    Text(
        text = ":",
        style = CountdownDigitTextStyle.copy(fontSize = 32.sp),
        color = Color.White.copy(alpha = 0.65f),
        modifier = Modifier.padding(bottom = 18.dp)
    )
}

@Composable
private fun ActiveWallpaperShowcaseCard(
    config: WallpaperConfig,
    editingScreen: PlacementScreen,
    computed: com.example.model.ComputedCountdown,
    isApplying: Boolean,
    onSelectPreviewScreen: (PlacementScreen) -> Unit,
    onPreviewClick: () -> Unit,
    onCustomizeClick: () -> Unit,
    onApplyClick: () -> Unit
) {
    val lastAppliedLabel = if (config.lastAppliedTimestampMs > 0L) {
        EpochDayUtil.formatTimestamp(config.lastAppliedTimestampMs)
    } else {
        stringResource(R.string.label_never_updated)
    }

    DaymarkGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isCompactCard = maxWidth < 360.dp
            val thumbWidth = if (isCompactCard) 88.dp else 104.dp

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isCompactCard) 12.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isCompactCard) 12.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(thumbWidth)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onPreviewClick)
                        .testTag("dashboard_wallpaper_fullscreen_preview")
                ) {
                    WallpaperMiniPreview(
                        preset = config.backdropPresetFor(editingScreen),
                        customPhotoPath = config.customPhotoPathFor(editingScreen),
                        backgroundTransform = config.backgroundTransformFor(editingScreen),
                        designStyle = config.designStyle,
                        font = config.font,
                        textColorArgb = config.textColorArgb,
                        scrimAlpha = config.scrimAlphaFor(editingScreen),
                        computed = computed,
                        showDateSubtitle = config.showDateSubtitle,
                        showProgressBar = config.showProgressBar,
                        isUppercase = config.isUppercase,
                        aspectRatio = 9f / 16f,
                        cornerRadius = 16.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF0A1424).copy(alpha = 0.65f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = stringResource(R.string.cd_open_fullscreen_preview),
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_active_wallpaper),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (config.separateScreenLayouts) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    PlacementScreen.HOME to Pair(Icons.Rounded.Home, stringResource(R.string.placement_home)),
                                    PlacementScreen.LOCK to Pair(Icons.Rounded.Lock, stringResource(R.string.placement_lock))
                                ).forEach { (screen, iconAndLabel) ->
                                    val selected = editingScreen == screen
                                    Surface(
                                        onClick = { onSelectPreviewScreen(screen) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier.testTag("dashboard_preview_screen_${screen.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = iconAndLabel.first,
                                                contentDescription = iconAndLabel.second,
                                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = iconAndLabel.second,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = computed.primaryCountText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = computed.eventLineText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${computed.dateSubtitleText} · ${config.wallpaperTarget.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = lastAppliedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val buttonLabelStyle = if (isCompactCard) {
                        MaterialTheme.typography.labelMedium
                    } else {
                        MaterialTheme.typography.labelLarge
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCustomizeClick,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(
                                horizontal = if (isCompactCard) 6.dp else 10.dp,
                                vertical = 10.dp
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_customize_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.dashboard_edit_studio),
                                style = buttonLabelStyle,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = onApplyClick,
                            enabled = !isApplying,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(
                                horizontal = if (isCompactCard) 6.dp else 10.dp,
                                vertical = 10.dp
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_apply_wallpaper_button")
                        ) {
                            if (isApplying) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Wallpaper,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.action_apply),
                                    style = buttonLabelStyle,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardSavedEventsSection(
    savedEvents: List<CountdownEventEntity>,
    activeEventId: Long?,
    todayEpochDay: Long,
    onSelectEvent: (CountdownEventEntity) -> Unit,
    onDeleteEvent: (Long) -> Unit,
    onOpenStudio: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.section_saved_events),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            TextButton(onClick = onOpenStudio) {
                Text(
                    text = stringResource(R.string.dashboard_create_event),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        if (savedEvents.isEmpty()) {
            DaymarkGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp
            ) {
                Text(
                    text = stringResource(R.string.dashboard_saved_events_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                savedEvents.forEach { entity ->
                    val isActive = entity.id == activeEventId
                    val computed = remember(entity, todayEpochDay) {
                        EpochDayUtil.compute(
                            WallpaperConfig(
                                eventTitle = entity.title,
                                phrasePrefix = entity.phrasePrefix,
                                countDirection = entity.countDirection(),
                                countFromEpochDay = entity.countFromEpochDay,
                                targetEpochDay = entity.targetEpochDay
                            ),
                            todayEpochDay = todayEpochDay
                        )
                    }
                    val dateLabel = if (entity.countDirection() == CountDirection.COUNTDOWN_TO) {
                        EpochDayUtil.formatEpochDay(entity.targetEpochDay)
                    } else {
                        "Since ${EpochDayUtil.formatEpochDay(entity.countFromEpochDay)}"
                    }

                    DaymarkGlassCard(
                        highlighted = isActive,
                        cornerRadius = 18.dp,
                        onClick = { onSelectEvent(entity) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_saved_event_${entity.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = computed.primaryCountText,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isActive) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = entity.title.ifBlank { "Untitled Event" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDeleteEvent(entity.id) },
                                modifier = Modifier.testTag("dashboard_delete_event_${entity.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_saved_event),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardTemplatesPreviewSection(
    computed: com.example.model.ComputedCountdown,
    onApplyTemplate: (WallpaperTemplate) -> Unit,
    onSeeAllClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.dashboard_quick_templates),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            TextButton(
                onClick = onSeeAllClick,
                modifier = Modifier.testTag("dashboard_see_all_templates")
            ) {
                Text(
                    text = stringResource(R.string.dashboard_see_all),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(CuratedWallpaperTemplates.all.take(5), key = { it.id }) { template ->
                DaymarkGlassCard(
                    onClick = { onApplyTemplate(template) },
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .width(122.dp)
                        .testTag("dashboard_template_${template.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        WallpaperMiniPreview(
                            preset = template.backdropPreset,
                            customPhotoPath = null,
                            designStyle = template.designStyle,
                            font = template.font,
                            textColorArgb = template.textColorArgb,
                            scrimAlpha = template.scrimAlpha,
                            computed = computed,
                            showDateSubtitle = template.showDateSubtitle,
                            showProgressBar = template.showProgressBar,
                            isUppercase = template.isUppercase,
                            aspectRatio = 9f / 14f,
                            cornerRadius = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = template.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
