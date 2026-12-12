package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BackgroundTransform
import com.example.model.CountDirection
import com.example.model.EditableLayer
import com.example.model.EpochDayUtil
import com.example.model.PlacementScreen
import com.example.model.TextAlignOption
import com.example.model.WallpaperConfig
import kotlin.math.roundToInt

private val FullScreenHudSurface = Color(0xFF0A1424).copy(alpha = 0.78f)
private val FullScreenHudSurfaceStrong = Color(0xFF0A1424).copy(alpha = 0.90f)
private val FullScreenHudBorder = Color.White.copy(alpha = 0.22f)
private val FullScreenAccentCyan = Color(0xFF79E3E8)

/**
 * True edge-to-edge Full-Screen Interactive Wallpaper Preview & Live Editor.
 * Allows direct drag/pinch positioning & resizing of countdown text, pinch-to-zoom & pan
 * of the wallpaper background, Home vs Lock placement switching, and inline text editing
 * right on top of the full-size wallpaper preview.
 */
@Composable
fun FullScreenWallpaperEditor(
    config: WallpaperConfig,
    todayEpochDay: Long,
    selectedLayer: EditableLayer,
    editingScreen: PlacementScreen,
    isCleanPreview: Boolean,
    showLockClockOverlay: Boolean,
    isSnappedCenterX: Boolean,
    isSnappedCenterY: Boolean,
    isApplying: Boolean,
    onSelectLayer: (EditableLayer) -> Unit,
    onSelectPlacementMode: (separate: Boolean, screen: PlacementScreen) -> Unit,
    onGestureStart: (EditableLayer) -> Unit,
    onTransformGesture: (EditableLayer, Float, Float, Float, Float) -> Unit,
    onGestureEnd: () -> Unit,
    onSetActiveScale: (Float) -> Unit,
    onAdjustBackgroundZoom: (Float) -> Unit,
    onResetLayout: () -> Unit,
    onResetBackdrop: () -> Unit,
    onToggleLockClockOverlay: () -> Unit,
    onToggleCleanPreview: () -> Unit,
    onDirectionChange: (CountDirection) -> Unit,
    onEventTitleChange: (String) -> Unit,
    onPhrasePrefixChange: (String) -> Unit,
    onOpenCountFromPicker: () -> Unit,
    onOpenTargetPicker: () -> Unit,
    onShowSubtitleChange: (Boolean) -> Unit,
    onShowProgressChange: (Boolean) -> Unit,
    onUppercaseChange: (Boolean) -> Unit,
    onSelectAlign: (TextAlignOption) -> Unit,
    onApplyClick: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showQuickTextEditor by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        when {
            showQuickTextEditor -> showQuickTextEditor = false
            isCleanPreview -> onToggleCleanPreview()
            else -> onClose()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF060A12))
            .testTag("fullscreen_wallpaper_editor")
    ) {
        // 1. Edge-to-edge 1:1 Interactive Wallpaper Canvas
        WallpaperInteractiveSurface(
            config = config,
            todayEpochDay = todayEpochDay,
            selectedLayer = selectedLayer,
            editingScreen = editingScreen,
            isCleanPreview = isCleanPreview,
            showLockClockOverlay = showLockClockOverlay,
            isSnappedCenterX = isSnappedCenterX,
            isSnappedCenterY = isSnappedCenterY,
            showBottomGesturePill = false,
            showZoomBadge = false,
            onGestureStart = onGestureStart,
            onTransformGesture = onTransformGesture,
            onGestureEnd = onGestureEnd,
            onCanvasTap = {
                if (isCleanPreview) {
                    onToggleCleanPreview()
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Floating Glassmorphic Top Action Bar
        AnimatedVisibility(
            visible = !isCleanPreview,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            FullScreenTopBar(
                separateScreenLayouts = config.separateScreenLayouts,
                editingScreen = editingScreen,
                showLockClockOverlay = showLockClockOverlay,
                isApplying = isApplying,
                onSelectPlacementMode = onSelectPlacementMode,
                onToggleClockOverlay = onToggleLockClockOverlay,
                onEnterCleanView = {
                    showQuickTextEditor = false
                    onToggleCleanPreview()
                },
                onApplyClick = onApplyClick,
                onClose = onClose
            )
        }

        // 3. Clean Preview Restore Pill (minimal unobtrusive affordance when HUD is hidden)
        AnimatedVisibility(
            visible = isCleanPreview,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
        ) {
            Surface(
                onClick = onToggleCleanPreview,
                shape = RoundedCornerShape(999.dp),
                color = FullScreenHudSurface,
                border = BorderStroke(1.dp, FullScreenHudBorder),
                modifier = Modifier.testTag("fullscreen_restore_controls_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = FullScreenAccentCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_show_controls),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // 4. Floating Bottom Editing Dock & Inline Quick Text Editor
        AnimatedVisibility(
            visible = !isCleanPreview,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Collapsible Inline Quick Text & Date Editor Card
                AnimatedVisibility(
                    visible = showQuickTextEditor,
                    enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                    exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut()
                ) {
                    FullScreenQuickTextEditorCard(
                        config = config,
                        onDirectionChange = onDirectionChange,
                        onEventTitleChange = onEventTitleChange,
                        onPhrasePrefixChange = onPhrasePrefixChange,
                        onOpenCountFromPicker = onOpenCountFromPicker,
                        onOpenTargetPicker = onOpenTargetPicker,
                        onShowSubtitleChange = onShowSubtitleChange,
                        onShowProgressChange = onShowProgressChange,
                        onUppercaseChange = onUppercaseChange,
                        onSelectAlign = onSelectAlign,
                        onDone = { showQuickTextEditor = false }
                    )
                }

                // Bottom Layer + Size/Zoom Dock (hidden while text editor is expanded so keyboard fits cleanly)
                if (!showQuickTextEditor) {
                    FullScreenBottomControlDock(
                        config = config,
                        selectedLayer = selectedLayer,
                        editingScreen = editingScreen,
                        onSelectLayer = onSelectLayer,
                        onSetActiveScale = onSetActiveScale,
                        onAdjustBackgroundZoom = onAdjustBackgroundZoom,
                        onOpenTextEditor = { showQuickTextEditor = true },
                        onResetActive = {
                            if (selectedLayer == EditableLayer.BACKGROUND) {
                                onResetBackdrop()
                            } else {
                                onResetLayout()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FullScreenTopBar(
    separateScreenLayouts: Boolean,
    editingScreen: PlacementScreen,
    showLockClockOverlay: Boolean,
    isApplying: Boolean,
    onSelectPlacementMode: (separate: Boolean, screen: PlacementScreen) -> Unit,
    onToggleClockOverlay: () -> Unit,
    onEnterCleanView: () -> Unit,
    onApplyClick: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = FullScreenHudSurface,
            border = BorderStroke(1.dp, FullScreenHudBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("fullscreen_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_exit_fullscreen_preview),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onToggleClockOverlay,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("fullscreen_toggle_clock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = stringResource(R.string.cd_toggle_lock_overlay),
                            tint = if (showLockClockOverlay) FullScreenAccentCyan else Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onEnterCleanView,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("fullscreen_hide_controls_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = stringResource(R.string.cd_toggle_preview_clean),
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Button(
                        onClick = onApplyClick,
                        enabled = !isApplying,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 1.dp, minHeight = 36.dp)
                            .height(36.dp)
                            .testTag("fullscreen_apply_button")
                    ) {
                        if (isApplying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.action_apply),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Compact Home / Lock / Same placement switcher pill
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = FullScreenHudSurface,
            border = BorderStroke(1.dp, FullScreenHudBorder)
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FullScreenMiniChip(
                    label = stringResource(R.string.placement_same),
                    icon = Icons.Rounded.PhoneAndroid,
                    selected = !separateScreenLayouts,
                    onClick = { onSelectPlacementMode(false, PlacementScreen.HOME) },
                    testTag = "fullscreen_placement_same"
                )
                FullScreenMiniChip(
                    label = stringResource(R.string.placement_home),
                    icon = Icons.Rounded.Home,
                    selected = separateScreenLayouts && editingScreen == PlacementScreen.HOME,
                    onClick = { onSelectPlacementMode(true, PlacementScreen.HOME) },
                    testTag = "fullscreen_placement_home"
                )
                FullScreenMiniChip(
                    label = stringResource(R.string.placement_lock),
                    icon = Icons.Rounded.Lock,
                    selected = separateScreenLayouts && editingScreen == PlacementScreen.LOCK,
                    onClick = { onSelectPlacementMode(true, PlacementScreen.LOCK) },
                    testTag = "fullscreen_placement_lock"
                )
            }
        }
    }
}

@Composable
private fun FullScreenBottomControlDock(
    config: WallpaperConfig,
    selectedLayer: EditableLayer,
    editingScreen: PlacementScreen,
    onSelectLayer: (EditableLayer) -> Unit,
    onSetActiveScale: (Float) -> Unit,
    onAdjustBackgroundZoom: (Float) -> Unit,
    onOpenTextEditor: () -> Unit,
    onResetActive: () -> Unit
) {
    val isBackdrop = selectedLayer == EditableLayer.BACKGROUND
    val currentScale = when (selectedLayer) {
        EditableLayer.BACKGROUND -> config.backgroundTransformFor(editingScreen).scale
        EditableLayer.EVENT -> config.eventTransformFor(editingScreen).scale
        else -> config.countTransformFor(editingScreen).scale
    }
    val minScale = if (isBackdrop) BackgroundTransform.MIN_SCALE else 0.45f
    val maxScale = if (isBackdrop) BackgroundTransform.MAX_SCALE else 2.8f

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = FullScreenHudSurface,
        border = BorderStroke(1.dp, FullScreenHudBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Layer Selector + Edit Text + Reset Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FullScreenMiniChip(
                    label = stringResource(R.string.layer_count),
                    icon = null,
                    selected = !config.linkElements && selectedLayer == EditableLayer.COUNT,
                    onClick = { onSelectLayer(EditableLayer.COUNT) },
                    testTag = "fullscreen_layer_count"
                )
                FullScreenMiniChip(
                    label = stringResource(R.string.layer_event),
                    icon = null,
                    selected = !config.linkElements && selectedLayer == EditableLayer.EVENT,
                    onClick = { onSelectLayer(EditableLayer.EVENT) },
                    testTag = "fullscreen_layer_event"
                )
                FullScreenMiniChip(
                    label = stringResource(R.string.layer_linked),
                    icon = Icons.Rounded.Link,
                    selected = config.linkElements && !isBackdrop,
                    onClick = { onSelectLayer(EditableLayer.LINKED) },
                    testTag = "fullscreen_layer_linked"
                )
                FullScreenMiniChip(
                    label = stringResource(R.string.layer_backdrop),
                    icon = Icons.Rounded.CropFree,
                    selected = isBackdrop,
                    onClick = { onSelectLayer(EditableLayer.BACKGROUND) },
                    testTag = "fullscreen_layer_backdrop"
                )

                // Direct Edit Text Pill
                Surface(
                    onClick = onOpenTextEditor,
                    shape = RoundedCornerShape(999.dp),
                    color = FullScreenAccentCyan.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, FullScreenAccentCyan.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("fullscreen_edit_text_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = FullScreenAccentCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_edit_text),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Reset active layer button
                Surface(
                    onClick = onResetActive,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, FullScreenHudBorder),
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("fullscreen_reset_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = if (isBackdrop) {
                                stringResource(R.string.action_reset_backdrop)
                            } else {
                                stringResource(R.string.cd_reset_layout)
                            },
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Live Size / Wallpaper Zoom Control Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isBackdrop) {
                        stringResource(R.string.label_zoom_level)
                    } else {
                        stringResource(R.string.label_text_size)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    softWrap = false
                )

                Surface(
                    onClick = {
                        if (isBackdrop) onAdjustBackgroundZoom(-0.15f)
                        else onSetActiveScale(currentScale - 0.10f)
                    },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("fullscreen_scale_minus_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isBackdrop) Icons.Rounded.ZoomOut else Icons.Rounded.Remove,
                            contentDescription = if (isBackdrop) {
                                stringResource(R.string.cd_zoom_out)
                            } else {
                                stringResource(R.string.cd_text_smaller)
                            },
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Slider(
                    value = currentScale.coerceIn(minScale, maxScale),
                    onValueChange = onSetActiveScale,
                    valueRange = minScale..maxScale,
                    colors = SliderDefaults.colors(
                        thumbColor = FullScreenAccentCyan,
                        activeTrackColor = FullScreenAccentCyan,
                        inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .testTag("fullscreen_scale_slider")
                )

                Surface(
                    onClick = {
                        if (isBackdrop) onAdjustBackgroundZoom(0.15f)
                        else onSetActiveScale(currentScale + 0.10f)
                    },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("fullscreen_scale_plus_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isBackdrop) Icons.Rounded.ZoomIn else Icons.Rounded.Add,
                            contentDescription = if (isBackdrop) {
                                stringResource(R.string.cd_zoom_in)
                            } else {
                                stringResource(R.string.cd_text_larger)
                            },
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Text(
                    text = "${(currentScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = FullScreenAccentCyan,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Text(
                text = if (isBackdrop) {
                    stringResource(R.string.gesture_hint_backdrop)
                } else {
                    stringResource(R.string.gesture_hint)
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun FullScreenQuickTextEditorCard(
    config: WallpaperConfig,
    onDirectionChange: (CountDirection) -> Unit,
    onEventTitleChange: (String) -> Unit,
    onPhrasePrefixChange: (String) -> Unit,
    onOpenCountFromPicker: () -> Unit,
    onOpenTargetPicker: () -> Unit,
    onShowSubtitleChange: (Boolean) -> Unit,
    onShowProgressChange: (Boolean) -> Unit,
    onUppercaseChange: (Boolean) -> Unit,
    onSelectAlign: (TextAlignOption) -> Unit,
    onDone: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val phraseSuggestions = remember(config.countDirection) {
        if (config.countDirection == CountDirection.COUNTDOWN_TO) {
            listOf("to", "until", "before", "till")
        } else {
            listOf("since", "after", "of")
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = FullScreenHudSurfaceStrong,
        border = BorderStroke(1.dp, FullScreenHudBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 380.dp)
            .testTag("fullscreen_quick_text_editor_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.title_quick_text_editor),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Surface(
                    onClick = {
                        focusManager.clearFocus()
                        onDone()
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("fullscreen_text_editor_done_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_done),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            // Count Direction Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CountDirection.entries.forEach { dir ->
                    val selected = config.countDirection == dir
                    Surface(
                        onClick = { onDirectionChange(dir) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                        else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) FullScreenAccentCyan else FullScreenHudBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .testTag("fullscreen_dir_${dir.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (dir == CountDirection.COUNTDOWN_TO) {
                                    stringResource(R.string.mode_countdown_to)
                                } else {
                                    stringResource(R.string.mode_count_up_from)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) FullScreenAccentCyan else Color.White.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Event Name Input
            OutlinedTextField(
                value = config.eventTitle,
                onValueChange = onEventTitleChange,
                label = { Text(stringResource(R.string.label_event_title)) },
                placeholder = { Text(stringResource(R.string.placeholder_event_title)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = FullScreenAccentCyan,
                    unfocusedBorderColor = FullScreenHudBorder,
                    focusedLabelColor = FullScreenAccentCyan,
                    unfocusedLabelColor = Color.White.copy(alpha = 0.7f),
                    cursorColor = FullScreenAccentCyan,
                    focusedContainerColor = Color.White.copy(alpha = 0.07f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.05f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fullscreen_event_title_input")
            )

            // Connecting Phrase Input + Quick Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = config.phrasePrefix,
                    onValueChange = onPhrasePrefixChange,
                    label = { Text(stringResource(R.string.label_phrase_prefix)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = FullScreenAccentCyan,
                        unfocusedBorderColor = FullScreenHudBorder,
                        focusedLabelColor = FullScreenAccentCyan,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.7f),
                        cursorColor = FullScreenAccentCyan,
                        focusedContainerColor = Color.White.copy(alpha = 0.07f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.05f)
                    ),
                    modifier = Modifier
                        .width(128.dp)
                        .testTag("fullscreen_phrase_prefix_input")
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    phraseSuggestions.forEach { word ->
                        val selected = config.phrasePrefix.equals(word, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { onPhrasePrefixChange(word) },
                            label = { Text(word, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.08f),
                                labelColor = Color.White.copy(alpha = 0.85f),
                                selectedContainerColor = FullScreenAccentCyan.copy(alpha = 0.22f),
                                selectedLabelColor = FullScreenAccentCyan
                            )
                        )
                    }
                }
            }

            // Date Picker Shortcuts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FullScreenDateButton(
                    label = stringResource(R.string.label_count_from_date),
                    value = EpochDayUtil.formatEpochDay(config.countFromEpochDay),
                    onClick = onOpenCountFromPicker,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fullscreen_pick_from_date")
                )
                if (config.countDirection == CountDirection.COUNTDOWN_TO) {
                    FullScreenDateButton(
                        label = stringResource(R.string.label_target_date),
                        value = EpochDayUtil.formatEpochDay(config.targetEpochDay),
                        onClick = onOpenTargetPicker,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fullscreen_pick_target_date")
                    )
                }
            }

            // Quick Alignment & Display Toggles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FullScreenIconToggle(
                    icon = Icons.AutoMirrored.Rounded.FormatAlignLeft,
                    contentDesc = "Align left",
                    selected = config.textAlign == TextAlignOption.LEFT,
                    onClick = { onSelectAlign(TextAlignOption.LEFT) }
                )
                FullScreenIconToggle(
                    icon = Icons.Rounded.FormatAlignCenter,
                    contentDesc = "Align center",
                    selected = config.textAlign == TextAlignOption.CENTER,
                    onClick = { onSelectAlign(TextAlignOption.CENTER) }
                )
                FullScreenIconToggle(
                    icon = Icons.AutoMirrored.Rounded.FormatAlignRight,
                    contentDesc = "Align right",
                    selected = config.textAlign == TextAlignOption.RIGHT,
                    onClick = { onSelectAlign(TextAlignOption.RIGHT) }
                )

                Spacer(modifier = Modifier.width(4.dp))

                FullScreenMiniChip(
                    label = "Date",
                    icon = null,
                    selected = config.showDateSubtitle,
                    onClick = { onShowSubtitleChange(!config.showDateSubtitle) },
                    testTag = "fullscreen_toggle_date"
                )
                FullScreenMiniChip(
                    label = "Bar",
                    icon = null,
                    selected = config.showProgressBar,
                    onClick = { onShowProgressChange(!config.showProgressBar) },
                    testTag = "fullscreen_toggle_progress"
                )
                FullScreenMiniChip(
                    label = "CAPS",
                    icon = null,
                    selected = config.isUppercase,
                    onClick = { onUppercaseChange(!config.isUppercase) },
                    testTag = "fullscreen_toggle_caps"
                )
            }
        }
    }
}

@Composable
private fun FullScreenDateButton(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, FullScreenHudBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = FullScreenAccentCyan,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FullScreenIconToggle(
    icon: ImageVector,
    contentDesc: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) FullScreenAccentCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, if (selected) FullScreenAccentCyan else FullScreenHudBorder),
        modifier = Modifier.size(36.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = if (selected) FullScreenAccentCyan else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun FullScreenMiniChip(
    label: String,
    icon: ImageVector?,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.10f)
    val border = if (selected) FullScreenAccentCyan else FullScreenHudBorder
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.88f)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .height(34.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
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
