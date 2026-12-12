package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Pinch
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BackdropPreset
import com.example.model.BackgroundTransform
import com.example.model.DesignStyle
import com.example.model.EditableLayer
import com.example.model.ElementTransform
import com.example.model.EpochDayUtil
import com.example.model.PlacementScreen
import com.example.model.TextAlignOption
import com.example.model.WallpaperConfig
import com.example.render.WallpaperDesignMetrics
import com.example.ui.theme.SpaceGroteskFamily
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun InteractiveWallpaperStage(
    config: WallpaperConfig,
    todayEpochDay: Long,
    selectedLayer: EditableLayer,
    editingScreen: PlacementScreen,
    isCleanPreview: Boolean,
    showLockClockOverlay: Boolean,
    isSnappedCenterX: Boolean,
    isSnappedCenterY: Boolean,
    onSelectLayer: (EditableLayer) -> Unit,
    onSelectPlacementMode: (separate: Boolean, screen: PlacementScreen) -> Unit,
    onGestureStart: (EditableLayer) -> Unit,
    onTransformGesture: (EditableLayer, Float, Float, Float, Float) -> Unit,
    onGestureEnd: () -> Unit,
    onResetLayout: () -> Unit,
    onResetBackdrop: () -> Unit,
    onOpenFullScreenPreview: () -> Unit,
    modifier: Modifier = Modifier,
    compactControls: Boolean = false
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Quick screen placement switcher: Same vs separate Home & Lock layout
        AnimatedVisibility(
            visible = !isCleanPreview,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            PlacementModeSwitcherBar(
                separateScreenLayouts = config.separateScreenLayouts,
                editingScreen = editingScreen,
                onSelectPlacementMode = onSelectPlacementMode,
                modifier = Modifier.padding(bottom = if (compactControls) 6.dp else 8.dp)
            )
        }

        // Framed proportional phone wallpaper canvas
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f, fill = true)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val phoneAspect = 9f / 19.5f
            val availableW = maxWidth
            val availableH = maxHeight
            val widthConstrained = availableW / availableH < phoneAspect

            val frameModifier = if (widthConstrained) {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(phoneAspect)
            } else {
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(phoneAspect)
            }

            BoxWithConstraints(
                modifier = frameModifier,
                contentAlignment = Alignment.Center
            ) {
                val proportionalOuterCorner = (maxWidth * 0.135f).coerceIn(14.dp, 28.dp)
                val proportionalInnerCorner = (proportionalOuterCorner - 3.dp).coerceAtLeast(11.dp)

                WallpaperCanvasFrame(
                    config = config,
                    todayEpochDay = todayEpochDay,
                    selectedLayer = selectedLayer,
                    editingScreen = editingScreen,
                    isCleanPreview = isCleanPreview,
                    showLockClockOverlay = showLockClockOverlay,
                    isSnappedCenterX = isSnappedCenterX,
                    isSnappedCenterY = isSnappedCenterY,
                    outerCorner = proportionalOuterCorner,
                    innerCorner = proportionalInnerCorner,
                    onGestureStart = onGestureStart,
                    onTransformGesture = onTransformGesture,
                    onGestureEnd = onGestureEnd,
                    onOpenFullScreenPreview = onOpenFullScreenPreview,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        AnimatedVisibility(
            visible = !isCleanPreview,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = if (compactControls) 6.dp else 8.dp)
            ) {
                LayerControlRibbon(
                    selectedLayer = selectedLayer,
                    linkElements = config.linkElements,
                    onSelectLayer = onSelectLayer,
                    onResetActive = {
                        if (selectedLayer == EditableLayer.BACKGROUND) {
                            onResetBackdrop()
                        } else {
                            onResetLayout()
                        }
                    }
                )
                if (!compactControls) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pinch,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (selectedLayer == EditableLayer.BACKGROUND) {
                                stringResource(R.string.gesture_hint_backdrop)
                            } else {
                                stringResource(R.string.gesture_hint)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlacementModeSwitcherBar(
    separateScreenLayouts: Boolean,
    editingScreen: PlacementScreen,
    onSelectPlacementMode: (separate: Boolean, screen: PlacementScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlacementModeChip(
                label = stringResource(R.string.placement_same),
                icon = Icons.Rounded.PhoneAndroid,
                selected = !separateScreenLayouts,
                onClick = { onSelectPlacementMode(false, PlacementScreen.HOME) },
                testTag = "placement_mode_same"
            )
            PlacementModeChip(
                label = stringResource(R.string.placement_home),
                icon = Icons.Rounded.Home,
                selected = separateScreenLayouts && editingScreen == PlacementScreen.HOME,
                onClick = { onSelectPlacementMode(true, PlacementScreen.HOME) },
                testTag = "placement_mode_home"
            )
            PlacementModeChip(
                label = stringResource(R.string.placement_lock),
                icon = Icons.Rounded.Lock,
                selected = separateScreenLayouts && editingScreen == PlacementScreen.LOCK,
                onClick = { onSelectPlacementMode(true, PlacementScreen.LOCK) },
                testTag = "placement_mode_lock"
            )
        }
    }
}

@Composable
private fun PlacementModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val content = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        modifier = Modifier
            .height(30.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = content,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = content,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun LayerControlRibbon(
    selectedLayer: EditableLayer,
    linkElements: Boolean,
    onSelectLayer: (EditableLayer) -> Unit,
    onResetActive: () -> Unit
) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LayerChip(
            label = stringResource(R.string.layer_count),
            selected = !linkElements && selectedLayer == EditableLayer.COUNT,
            onClick = { onSelectLayer(EditableLayer.COUNT) },
            testTag = "layer_chip_count"
        )
        LayerChip(
            label = stringResource(R.string.layer_event),
            selected = !linkElements && selectedLayer == EditableLayer.EVENT,
            onClick = { onSelectLayer(EditableLayer.EVENT) },
            testTag = "layer_chip_event"
        )
        LayerChip(
            label = stringResource(R.string.layer_linked),
            selected = linkElements && selectedLayer != EditableLayer.BACKGROUND,
            leadingIcon = Icons.Rounded.Link,
            onClick = { onSelectLayer(EditableLayer.LINKED) },
            testTag = "layer_chip_linked"
        )
        LayerChip(
            label = stringResource(R.string.layer_backdrop),
            selected = selectedLayer == EditableLayer.BACKGROUND,
            leadingIcon = Icons.Rounded.CropFree,
            onClick = { onSelectLayer(EditableLayer.BACKGROUND) },
            testTag = "layer_chip_backdrop"
        )
        Surface(
            onClick = onResetActive,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
            modifier = Modifier
                .requiredSize(36.dp)
                .testTag("reset_layout_quick_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = if (selectedLayer == EditableLayer.BACKGROUND) {
                        stringResource(R.string.action_reset_backdrop)
                    } else {
                        stringResource(R.string.cd_reset_layout)
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun LayerChip(
    label: String,
    selected: Boolean,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
    testTag: String
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    val content = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .height(36.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = content,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun WallpaperCanvasFrame(
    config: WallpaperConfig,
    todayEpochDay: Long,
    selectedLayer: EditableLayer,
    editingScreen: PlacementScreen,
    isCleanPreview: Boolean,
    showLockClockOverlay: Boolean,
    isSnappedCenterX: Boolean,
    isSnappedCenterY: Boolean,
    outerCorner: androidx.compose.ui.unit.Dp,
    innerCorner: androidx.compose.ui.unit.Dp,
    onGestureStart: (EditableLayer) -> Unit,
    onTransformGesture: (EditableLayer, Float, Float, Float, Float) -> Unit,
    onGestureEnd: () -> Unit,
    onOpenFullScreenPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag("interactive_wallpaper_canvas"),
        shape = RoundedCornerShape(outerCorner),
        color = Color(0xFF0A0B0F),
        border = BorderStroke(
            width = 1.5.dp,
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.08f)
                )
            )
        ),
        shadowElevation = 18.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .clip(RoundedCornerShape(innerCorner))
        ) {
            WallpaperInteractiveSurface(
                config = config,
                todayEpochDay = todayEpochDay,
                selectedLayer = selectedLayer,
                editingScreen = editingScreen,
                isCleanPreview = isCleanPreview,
                showLockClockOverlay = showLockClockOverlay,
                isSnappedCenterX = isSnappedCenterX,
                isSnappedCenterY = isSnappedCenterY,
                showBottomGesturePill = true,
                onGestureStart = onGestureStart,
                onTransformGesture = onTransformGesture,
                onGestureEnd = onGestureEnd,
                modifier = Modifier.fillMaxSize()
            )

            // Quick Expand Full-Screen Preview button on top-right corner of framed canvas
            if (!isCleanPreview) {
                Surface(
                    onClick = onOpenFullScreenPreview,
                    shape = CircleShape,
                    color = Color(0xFF0A1222).copy(alpha = 0.58f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.26f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(34.dp)
                        .testTag("canvas_expand_fullscreen_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = stringResource(R.string.cd_open_fullscreen_preview),
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Reusable 1:1 interactive wallpaper canvas used by both the framed Studio preview
 * and the edge-to-edge Full-Screen Interactive Wallpaper Preview & Editor.
 */
@Composable
fun WallpaperInteractiveSurface(
    config: WallpaperConfig,
    todayEpochDay: Long,
    selectedLayer: EditableLayer,
    editingScreen: PlacementScreen,
    isCleanPreview: Boolean,
    showLockClockOverlay: Boolean,
    isSnappedCenterX: Boolean,
    isSnappedCenterY: Boolean,
    showBottomGesturePill: Boolean,
    showZoomBadge: Boolean = true,
    onGestureStart: (EditableLayer) -> Unit,
    onTransformGesture: (EditableLayer, Float, Float, Float, Float) -> Unit,
    onGestureEnd: () -> Unit,
    onCanvasTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val latestConfig by rememberUpdatedState(config)
    val latestSelectedLayer by rememberUpdatedState(selectedLayer)
    val latestEditingScreen by rememberUpdatedState(editingScreen)
    val latestIsCleanPreview by rememberUpdatedState(isCleanPreview)
    val latestOnStart by rememberUpdatedState(onGestureStart)
    val latestOnTransform by rememberUpdatedState(onTransformGesture)
    val latestOnEnd by rememberUpdatedState(onGestureEnd)
    val latestOnCanvasTap by rememberUpdatedState(onCanvasTap)
    val haptic = LocalHapticFeedback.current
    val guideColor = MaterialTheme.colorScheme.primary

    LaunchedEffect(isSnappedCenterX, isSnappedCenterY) {
        if (isSnappedCenterX || isSnappedCenterY) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val computed = remember(
        config.eventTitle,
        config.phrasePrefix,
        config.countDirection,
        config.countFromEpochDay,
        config.targetEpochDay,
        config.isUppercase,
        todayEpochDay
    ) {
        EpochDayUtil.compute(config, todayEpochDay = todayEpochDay)
    }

    BoxWithConstraints(
        modifier = modifier
            .background(Color(0xFF0A0B0F))
            .clipToBounds()
            .pointerInput(Unit) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val cfg = latestConfig

                    // In clean full-screen preview, a simple tap restores controls
                    val startedClean = latestIsCleanPreview

                    val activeTarget: EditableLayer = when {
                        latestSelectedLayer == EditableLayer.BACKGROUND -> EditableLayer.BACKGROUND
                        cfg.linkElements -> EditableLayer.LINKED
                        else -> {
                            val activeCount = cfg.countTransformFor(latestEditingScreen)
                            val activeEvent = cfg.eventTransformFor(latestEditingScreen)
                            val nx = down.position.x / w
                            val ny = down.position.y / h
                            val distCount = hypot(
                                (nx - activeCount.xFraction).toDouble(),
                                ((ny - activeCount.yFraction) * 1.4).toDouble()
                            )
                            val distEvent = hypot(
                                (nx - activeEvent.xFraction).toDouble(),
                                ((ny - activeEvent.yFraction) * 1.4).toDouble()
                            )
                            if (minOf(distCount, distEvent) < 0.26) {
                                if (distCount <= distEvent) EditableLayer.COUNT else EditableLayer.EVENT
                            } else {
                                if (latestSelectedLayer == EditableLayer.LINKED) EditableLayer.COUNT else latestSelectedLayer
                            }
                        }
                    }

                    if (!startedClean) {
                        latestOnStart(activeTarget)
                    }

                    var pastSlop = false
                    var zoomAccum = 1f
                    var rotationAccum = 0f
                    var panAccum = Offset.Zero

                    do {
                        val event = awaitPointerEvent()
                        val canceled = event.changes.any { it.isConsumed }
                        if (!canceled) {
                            val pointerCount = event.changes.count { it.pressed }
                            val zoomChange = event.calculateZoom()
                            val rotationChange = if (pointerCount >= 2 && activeTarget != EditableLayer.BACKGROUND) {
                                event.calculateRotation()
                            } else {
                                0f
                            }
                            val panChange = event.calculatePan()

                            if (!pastSlop) {
                                zoomAccum *= zoomChange
                                rotationAccum += rotationChange
                                panAccum += panChange
                                val centroidSize = event.calculateCentroidSize(useCurrent = false)
                                val zoomMotion = abs(1f - zoomAccum) * centroidSize
                                val rotationMotion = abs(rotationAccum * Math.PI.toFloat() * centroidSize / 180f)
                                val panMotion = panAccum.getDistance()

                                if (zoomMotion > touchSlop ||
                                    rotationMotion > touchSlop ||
                                    panMotion > touchSlop ||
                                    pointerCount >= 2
                                ) {
                                    pastSlop = true
                                    if (startedClean) {
                                        latestOnStart(activeTarget)
                                    }
                                }
                            }

                            if (pastSlop) {
                                if (panChange != Offset.Zero || zoomChange != 1f || rotationChange != 0f) {
                                    latestOnTransform(
                                        activeTarget,
                                        panChange.x / w,
                                        panChange.y / h,
                                        zoomChange,
                                        rotationChange
                                    )
                                }
                                event.changes.forEach { change ->
                                    if (change.positionChanged()) {
                                        change.consume()
                                    }
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })

                    if (!pastSlop) {
                        latestOnCanvasTap?.invoke()
                    }
                    latestOnEnd()
                }
            }
    ) {
        val canvasWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val canvasHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val density = LocalDensity.current

        // 1. Background Wallpaper Image / Procedural Backdrop with 1:1 Zoom & Pan (per active screen)
        WallpaperBackgroundLayer(config = config, screen = editingScreen)

        // 2. Scrim Dimming + Atmospheric Vignette (matches WallpaperRenderer 1:1)
        val activeScrimAlpha = config.scrimAlphaFor(editingScreen)
        if (activeScrimAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF080A10).copy(alpha = activeScrimAlpha))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xFF06080E).copy(alpha = 0.25f),
                        0.25f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1f to Color(0xFF06080E).copy(alpha = 0.37f)
                    )
                )
        )

        // 3. Optional Minimal Lock-Screen Clock Guide (helps avoid overlapping Android clock)
        if (showLockClockOverlay) {
            LockScreenClockGhost(
                canvasWidthPx = canvasWidthPx,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = with(density) { (canvasHeightPx * 0.075f).toDp() })
            )
        }

        // 4. Magnetic Center Alignment Guides + Subtle Backdrop Framing Grid when Photo layer is active
        if (!isCleanPreview && (isSnappedCenterX || isSnappedCenterY || selectedLayer == EditableLayer.BACKGROUND)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (selectedLayer == EditableLayer.BACKGROUND) {
                    val gridColor = Color.White.copy(alpha = 0.14f)
                    drawLine(gridColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), strokeWidth = 1f)
                    drawLine(gridColor, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), strokeWidth = 1f)
                    drawLine(gridColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), strokeWidth = 1f)
                    drawLine(gridColor, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), strokeWidth = 1f)
                }
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                if (isSnappedCenterX) {
                    drawLine(
                        color = guideColor.copy(alpha = 0.88f),
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width / 2f, size.height),
                        strokeWidth = 2f,
                        pathEffect = dash
                    )
                }
                if (isSnappedCenterY) {
                    drawLine(
                        color = guideColor.copy(alpha = 0.88f),
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 2f,
                        pathEffect = dash
                    )
                }
            }
        }

        // 5. Interactive Count Text Element
        val activeCountTransform = config.countTransformFor(editingScreen)
        val activeEventTransform = config.eventTransformFor(editingScreen)
        val isBackdropEditing = selectedLayer == EditableLayer.BACKGROUND
        val countSelected = !isCleanPreview && !isBackdropEditing &&
            (config.linkElements || selectedLayer == EditableLayer.COUNT)
        PositionedCanvasElement(
            transform = activeCountTransform,
            canvasWidthPx = canvasWidthPx,
            canvasHeightPx = canvasHeightPx,
            isSelected = countSelected,
            badgeLabel = if (!isCleanPreview && !isBackdropEditing && selectedLayer == EditableLayer.COUNT) {
                "${(activeCountTransform.scale * 100).roundToInt()}%"
            } else null
        ) {
            CountBlockPreview(
                text = computed.primaryCountText,
                config = config,
                canvasWidthPx = canvasWidthPx
            )
        }

        // 6. Interactive Event Text Element
        val eventSelected = !isCleanPreview && !isBackdropEditing &&
            (config.linkElements || selectedLayer == EditableLayer.EVENT)
        PositionedCanvasElement(
            transform = activeEventTransform,
            canvasWidthPx = canvasWidthPx,
            canvasHeightPx = canvasHeightPx,
            isSelected = eventSelected,
            badgeLabel = if (!isCleanPreview && !isBackdropEditing && selectedLayer == EditableLayer.EVENT) {
                "${(activeEventTransform.scale * 100).roundToInt()}%"
            } else null
        ) {
            EventBlockPreview(
                eventText = computed.eventLineText,
                subtitleText = if (config.showDateSubtitle) computed.dateSubtitleText else null,
                showProgress = config.showProgressBar || config.designStyle == DesignStyle.PROGRESS_CARD,
                progressFraction = computed.progressFraction,
                config = config,
                canvasWidthPx = canvasWidthPx
            )
        }

        // Subtle live zoom badge when adjusting Photo / Wallpaper zoom
        val activeBgTransform = config.backgroundTransformFor(editingScreen)
        if (!isCleanPreview && isBackdropEditing && showZoomBadge) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF0A1222).copy(alpha = 0.68f),
                border = BorderStroke(1.dp, guideColor.copy(alpha = 0.72f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = "${stringResource(R.string.label_zoom_level)} ${(activeBgTransform.scale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        // Tiny subtle phone gesture pill at very bottom for framed phone mockup feel
        if (showBottomGesturePill) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .width(54.dp)
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.35f))
            )
        }
    }
}

@Composable
fun WallpaperBackgroundLayer(
    config: WallpaperConfig,
    screen: PlacementScreen = PlacementScreen.HOME,
    modifier: Modifier = Modifier
) {
    WallpaperPresetBackground(
        preset = config.backdropPresetFor(screen),
        customPhotoPath = config.customPhotoPathFor(screen),
        backgroundTransform = config.backgroundTransformFor(screen),
        modifier = modifier
    )
}

@Composable
fun WallpaperPresetBackground(
    preset: BackdropPreset,
    customPhotoPath: String? = null,
    backgroundTransform: BackgroundTransform = BackgroundTransform(),
    modifier: Modifier = Modifier
) {
    val clamped = backgroundTransform.clamped()
    val density = LocalDensity.current

    if (preset == BackdropPreset.CUSTOM && !customPhotoPath.isNullOrBlank()) {
        val photoFile = remember(customPhotoPath) { File(customPhotoPath) }
        if (photoFile.exists()) {
            val photoAspect = remember(customPhotoPath) {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(customPhotoPath, opts)
                if (opts.outWidth > 0 && opts.outHeight > 0) {
                    opts.outWidth.toFloat() / opts.outHeight.toFloat()
                } else {
                    null
                }
            }
            BoxWithConstraints(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A0B0F))
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                val imgModifier = if (photoAspect != null && photoAspect > 0f) {
                    val canvasAspect = canvasW / canvasH
                    val (baseW, baseH) = if (photoAspect > canvasAspect) {
                        (canvasH * photoAspect) to canvasH
                    } else {
                        canvasW to (canvasW / photoAspect)
                    }
                    Modifier
                        .requiredSize(
                            width = with(density) { baseW.toDp() },
                            height = with(density) { baseH.toDp() }
                        )
                        .graphicsLayer {
                            scaleX = clamped.scale
                            scaleY = clamped.scale
                            translationX = clamped.offsetXFraction * canvasW
                            translationY = clamped.offsetYFraction * canvasH
                        }
                } else {
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = clamped.scale
                            scaleY = clamped.scale
                            translationX = clamped.offsetXFraction * canvasW
                            translationY = clamped.offsetYFraction * canvasH
                        }
                }
                AsyncImage(
                    model = photoFile,
                    contentDescription = stringResource(R.string.backdrop_custom),
                    contentScale = if (photoAspect != null) ContentScale.FillBounds else ContentScale.Crop,
                    modifier = imgModifier
                )
            }
            return
        }
    }

    val resId = preset.drawableResId
    if (resId != null) {
        val painter = painterResource(id = resId)
        val intrinsic = painter.intrinsicSize
        val imgAspect = if (intrinsic.width.isFinite() && intrinsic.height.isFinite() &&
            intrinsic.width > 0f && intrinsic.height > 0f
        ) {
            intrinsic.width / intrinsic.height
        } else {
            null
        }
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF0A0B0F))
                .clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val imgModifier = if (imgAspect != null) {
                val canvasAspect = canvasW / canvasH
                val (baseW, baseH) = if (imgAspect > canvasAspect) {
                    (canvasH * imgAspect) to canvasH
                } else {
                    canvasW to (canvasW / imgAspect)
                }
                Modifier
                    .requiredSize(
                        width = with(density) { baseW.toDp() },
                        height = with(density) { baseH.toDp() }
                    )
                    .graphicsLayer {
                        scaleX = clamped.scale
                        scaleY = clamped.scale
                        translationX = clamped.offsetXFraction * canvasW
                        translationY = clamped.offsetYFraction * canvasH
                    }
            } else {
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = clamped.scale
                        scaleY = clamped.scale
                        translationX = clamped.offsetXFraction * canvasW
                        translationY = clamped.offsetYFraction * canvasH
                    }
            }
            Image(
                painter = painter,
                contentDescription = preset.displayName,
                contentScale = if (imgAspect != null) ContentScale.FillBounds else ContentScale.Crop,
                modifier = imgModifier
            )
        }
    } else {
        val start = Color(preset.gradientStartArgb)
        val mid = Color(preset.gradientMidArgb)
        val end = Color(preset.gradientEndArgb)
        Canvas(modifier = modifier.fillMaxSize().clipToBounds()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(start, mid, end),
                    start = Offset.Zero,
                    end = Offset(size.width * 0.85f, size.height)
                )
            )
            withTransform({
                translate(
                    left = size.width / 2f + clamped.offsetXFraction * size.width,
                    top = size.height / 2f + clamped.offsetYFraction * size.height
                )
                scale(scaleX = clamped.scale, scaleY = clamped.scale, pivot = Offset.Zero)
                translate(left = -size.width / 2f, top = -size.height / 2f)
            }) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x4879E3E8), Color.Transparent),
                        center = Offset(size.width * 0.78f, size.height * 0.22f),
                        radius = size.width * 0.85f
                    ),
                    topLeft = Offset(-size.width, -size.height),
                    size = Size(size.width * 3f, size.height * 3f)
                )
                if (preset.hasAbstractTimeArcs) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.43f
                    val strokeW = (size.width * 0.0038f).coerceAtLeast(1.2.dp.toPx())
                    listOf(0.24f, 0.38f, 0.54f, 0.72f).forEachIndexed { idx, factor ->
                        val r = size.width * factor
                        drawArc(
                            color = Color.White.copy(alpha = (0.22f - idx * 0.04f).coerceAtLeast(0.07f)),
                            startAngle = -60f + idx * 35f,
                            sweepAngle = 255f,
                            useCenter = false,
                            topLeft = Offset(cx - r, cy - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = strokeW)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LockScreenClockGhost(
    canvasWidthPx: Float,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val clockSp = with(density) { (canvasWidthPx * 0.165f / density.fontScale).toSp() }
    val dateSp = with(density) { (canvasWidthPx * 0.036f / density.fontScale).toSp() }
    val todayLabel = remember {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "12:00",
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Light,
            fontSize = clockSp,
            lineHeight = clockSp,
            color = Color.White.copy(alpha = 0.42f)
        )
        Text(
            text = todayLabel,
            fontFamily = SpaceGroteskFamily,
            fontSize = dateSp,
            color = Color.White.copy(alpha = 0.38f)
        )
    }
}

/**
 * Places a composable centered at (transform.xFraction * canvasWidthPx, transform.yFraction * canvasHeightPx),
 * then applies scale and rotation around its exact center.
 */
@Composable
private fun PositionedCanvasElement(
    transform: ElementTransform,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    isSelected: Boolean,
    badgeLabel: String?,
    content: @Composable () -> Unit
) {
    val clamped = transform.clamped()
    val selectionAccent = MaterialTheme.colorScheme.primary
    val onSelectionAccent = MaterialTheme.colorScheme.onPrimary
    Box(
        modifier = Modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(
                    constraints.copy(minWidth = 0, minHeight = 0)
                )
                layout(placeable.width, placeable.height) {
                    val cx = (clamped.xFraction * canvasWidthPx).roundToInt()
                    val cy = (clamped.yFraction * canvasHeightPx).roundToInt()
                    placeable.place(
                        x = cx - placeable.width / 2,
                        y = cy - placeable.height / 2
                    )
                }
            }
            .graphicsLayer {
                scaleX = clamped.scale
                scaleY = clamped.scale
                rotationZ = clamped.rotationDeg
            }
    ) {
        Box(
            modifier = Modifier
                .drawBehind {
                    if (isSelected) {
                        val dash = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
                        drawRoundRect(
                            color = selectionAccent.copy(alpha = 0.90f),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = Stroke(width = 1.6.dp.toPx(), pathEffect = dash)
                        )
                        val r = 3.5.dp.toPx()
                        val corners = listOf(
                            Offset(0f, 0f),
                            Offset(size.width, 0f),
                            Offset(0f, size.height),
                            Offset(size.width, size.height)
                        )
                        corners.forEach { corner ->
                            drawCircle(color = selectionAccent, radius = r, center = corner)
                        }
                    }
                }
                .padding(if (isSelected) 4.dp else 0.dp)
        ) {
            content()
        }

        if (badgeLabel != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(x = 8, y = -22) }
                    .background(selectionAccent, RoundedCornerShape(999.dp))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = onSelectionAccent,
                    fontSize = 8.sp
                )
            }
        }
    }
}

@Composable
private fun CountBlockPreview(
    text: String,
    config: WallpaperConfig,
    canvasWidthPx: Float
) {
    val density = LocalDensity.current
    val basePx = canvasWidthPx * WallpaperDesignMetrics.COUNT_FONT_WIDTH_RATIO * config.font.countScaleMultiplier
    val fontSizeSp = with(density) { (basePx / density.fontScale).toSp() }
    val maxWidthDp = with(density) { (canvasWidthPx * WallpaperDesignMetrics.MAX_TEXT_WIDTH_FRACTION).toDp() }
    val padHDp = with(density) { (basePx * 0.36f).toDp() }
    val padVDp = with(density) { (basePx * 0.20f).toDp() }
    val cornerDp = with(density) { (basePx * 0.28f).toDp() }

    val textColor = Color(config.textColorArgb)
    val accentColor = Color(config.accentColorArgb)
    val shadow = if (config.hasDropShadow) {
        Shadow(
            color = Color.Black.copy(alpha = 0.62f),
            offset = Offset(0f, basePx * 0.05f),
            blurRadius = basePx * 0.14f
        )
    } else null

    StyledBackdropBox(
        style = config.designStyle,
        accentColor = accentColor,
        cornerRadiusDp = cornerDp,
        isCountBlock = true,
        modifier = Modifier.widthIn(max = maxWidthDp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = padHDp, vertical = padVDp),
            horizontalAlignment = config.textAlign.toHorizontalAlignment()
        ) {
            Text(
                text = text,
                style = TextStyle(
                    fontFamily = config.font.composeFamily,
                    fontSize = fontSizeSp,
                    lineHeight = fontSizeSp * 1.08f,
                    letterSpacing = config.font.letterSpacingEm.em,
                    color = textColor,
                    textAlign = config.textAlign.toComposeTextAlign(),
                    shadow = shadow
                )
            )
            if (config.designStyle == DesignStyle.EDITORIAL) {
                Spacer(modifier = Modifier.height(with(density) { (basePx * 0.10f).toDp() }))
                Box(
                    modifier = Modifier
                        .width(with(density) { (basePx * 0.72f).toDp() })
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}

@Composable
private fun EventBlockPreview(
    eventText: String,
    subtitleText: String?,
    showProgress: Boolean,
    progressFraction: Float,
    config: WallpaperConfig,
    canvasWidthPx: Float
) {
    val density = LocalDensity.current
    val basePx = canvasWidthPx * WallpaperDesignMetrics.EVENT_FONT_WIDTH_RATIO
    val subPx = canvasWidthPx * WallpaperDesignMetrics.SUBTITLE_FONT_WIDTH_RATIO
    val eventSp = with(density) { (basePx / density.fontScale).toSp() }
    val subSp = with(density) { (subPx / density.fontScale).toSp() }
    val maxWidthDp = with(density) { (canvasWidthPx * WallpaperDesignMetrics.MAX_TEXT_WIDTH_FRACTION).toDp() }
    val minProgressWidthDp = with(density) { (canvasWidthPx * 0.44f).toDp() }
    val padHDp = with(density) { (basePx * 0.65f).toDp() }
    val padVDp = with(density) { (basePx * 0.40f).toDp() }
    val cornerDp = with(density) { (basePx * 0.55f).toDp() }

    val textColor = Color(config.textColorArgb)
    val accentColor = Color(config.accentColorArgb)
    val shadow = if (config.hasDropShadow) {
        Shadow(
            color = Color.Black.copy(alpha = 0.60f),
            offset = Offset(0f, basePx * 0.06f),
            blurRadius = basePx * 0.18f
        )
    } else null

    StyledBackdropBox(
        style = config.designStyle,
        accentColor = accentColor,
        cornerRadiusDp = cornerDp,
        isCountBlock = false,
        modifier = Modifier.widthIn(
            min = if (showProgress) minProgressWidthDp else 0.dp,
            max = maxWidthDp
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = padHDp, vertical = padVDp),
            horizontalAlignment = config.textAlign.toHorizontalAlignment()
        ) {
            Text(
                text = eventText,
                style = TextStyle(
                    fontFamily = config.font.composeFamily,
                    fontSize = eventSp,
                    lineHeight = eventSp * 1.15f,
                    letterSpacing = if (config.isUppercase) 0.12.em else 0.02.em,
                    color = textColor,
                    textAlign = config.textAlign.toComposeTextAlign(),
                    shadow = shadow
                )
            )
            if (subtitleText != null) {
                Spacer(modifier = Modifier.height(with(density) { (basePx * 0.24f).toDp() }))
                Text(
                    text = subtitleText,
                    style = TextStyle(
                        fontFamily = config.font.composeFamily,
                        fontSize = subSp,
                        lineHeight = subSp * 1.15f,
                        letterSpacing = 0.08.em,
                        color = textColor.copy(alpha = 0.80f),
                        textAlign = config.textAlign.toComposeTextAlign(),
                        shadow = shadow
                    )
                )
            }
            if (showProgress) {
                Spacer(modifier = Modifier.height(with(density) { (basePx * 0.34f).toDp() }))
                val barHeight = with(density) { (canvasWidthPx * 0.011f).coerceAtLeast(3f).toDp() }
                Box(
                    modifier = Modifier
                        .width(minProgressWidthDp)
                        .height(barHeight)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.28f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFraction.coerceIn(0.04f, 1f))
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun StyledBackdropBox(
    style: DesignStyle,
    accentColor: Color,
    cornerRadiusDp: androidx.compose.ui.unit.Dp,
    isCountBlock: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    when (style) {
        DesignStyle.MINIMAL -> Box(modifier = modifier) { content() }

        DesignStyle.GLASS_PILL, DesignStyle.PROGRESS_CARD -> Box(
            modifier = modifier
                .clip(RoundedCornerShape(cornerRadiusDp))
                .background(Color(0xFF10121C).copy(alpha = 0.46f))
                .border(1.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(cornerRadiusDp))
        ) {
            content()
        }

        DesignStyle.EDITORIAL -> Box(
            modifier = modifier
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF0C0E14).copy(alpha = 0.20f))
                .border(1.dp, Color(0xFFF6F4EE).copy(alpha = 0.50f), RoundedCornerShape(3.dp))
        ) {
            content()
        }

        DesignStyle.TIME_RING -> Box(
            modifier = modifier
                .clip(CircleShape)
                .background(Color(0xFF08162E).copy(alpha = if (isCountBlock) 0.34f else 0.28f))
                .border(
                    width = if (isCountBlock) 1.4.dp else 1.dp,
                    color = Color(0xFF79E3E8).copy(alpha = 0.58f),
                    shape = CircleShape
                )
                .drawBehind {
                    if (isCountBlock) {
                        drawCircle(
                            color = accentColor,
                            radius = 2.5.dp.toPx(),
                            center = Offset(size.width / 2f, 0f)
                        )
                    }
                }
        ) {
            content()
        }

        DesignStyle.BOLD_POSTER -> Box(
            modifier = modifier
                .clip(RoundedCornerShape(cornerRadiusDp * 0.45f))
                .background(Color(0xFF0E1018).copy(alpha = 0.86f))
                .drawBehind {
                    val barW = if (isCountBlock) 4.dp.toPx() else 3.dp.toPx()
                    val inset = size.height * 0.14f
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(0f, inset),
                        size = Size(barW, size.height - inset * 2f),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
        ) {
            content()
        }
    }
}

private fun TextAlignOption.toComposeTextAlign(): TextAlign = when (this) {
    TextAlignOption.LEFT -> TextAlign.Start
    TextAlignOption.CENTER -> TextAlign.Center
    TextAlignOption.RIGHT -> TextAlign.End
}

private fun TextAlignOption.toHorizontalAlignment(): Alignment.Horizontal = when (this) {
    TextAlignOption.LEFT -> Alignment.Start
    TextAlignOption.CENTER -> Alignment.CenterHorizontally
    TextAlignOption.RIGHT -> Alignment.End
}
