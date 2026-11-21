package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.EpochDayUtil
import com.example.ui.components.AiAppLauncherSheet
import com.example.ui.components.ApplyWallpaperTargetSheet
import com.example.ui.components.DaymarkDatePickerModal
import com.example.ui.components.EventEditorPanel
import com.example.ui.components.InteractiveWallpaperStage
import com.example.ui.components.PhotoEditorPanel
import com.example.ui.components.ScheduleEditorPanel
import com.example.ui.components.StyleEditorPanel
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SageSuccess
import com.example.util.AiLaunchOutcome
import com.example.util.InstalledAiApp
import com.example.util.InstalledAiAppManager
import com.example.viewmodel.ActiveDatePicker
import com.example.viewmodel.DaymarkUiState
import com.example.viewmodel.DaymarkViewModel
import com.example.viewmodel.StudioTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DaymarkStudioScreen(
    viewModel: DaymarkViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showAiLauncherSheet by remember { mutableStateOf(false) }
    var installedAiApps by remember { mutableStateOf<List<InstalledAiApp>>(emptyList()) }

    val openAiLauncher: () -> Unit = {
        showAiLauncherSheet = true
        coroutineScope.launch {
            installedAiApps = withContext(Dispatchers.IO) {
                InstalledAiAppManager.findInstalledAiApps(context)
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let(viewModel::onCustomPhotoSelected) }
    )

    val launchPhotoPicker: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = uiState.isCleanPreview || uiState.activeTab != null) {
        if (uiState.isCleanPreview) {
            viewModel.toggleCleanPreview()
        } else {
            viewModel.collapsePanel()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(ObsidianBackground)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AmberGold.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.16f),
                        radius = size.maxDimension * 0.65f
                    ),
                    radius = size.maxDimension * 0.65f,
                    center = Offset(size.width * 0.5f, size.height * 0.16f)
                )
            },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideScreen = maxWidth >= 720.dp

            if (isWideScreen) {
                WideStudioLayout(
                    uiState = uiState,
                    viewModel = viewModel,
                    onPickPhoto = launchPhotoPicker,
                    onOpenAiAppLauncher = openAiLauncher
                )
            } else {
                CompactStudioLayout(
                    uiState = uiState,
                    viewModel = viewModel,
                    onPickPhoto = launchPhotoPicker,
                    onOpenAiAppLauncher = openAiLauncher
                )
            }
        }

        DaymarkDatePickerModal(
            activePicker = uiState.activeDatePicker,
            countFromEpochDay = uiState.config.countFromEpochDay,
            targetEpochDay = uiState.config.targetEpochDay,
            onDateSelected = viewModel::onDatePicked,
            onDismiss = viewModel::dismissDatePicker
        )

        if (showAiLauncherSheet) {
            AiAppLauncherSheet(
                eventTitle = uiState.config.eventTitle,
                installedApps = installedAiApps,
                onLaunchApp = { app, prompt ->
                    showAiLauncherSheet = false
                    val outcome = InstalledAiAppManager.launchAiAppWithPrompt(context, app, prompt)
                    val message = when (outcome) {
                        AiLaunchOutcome.LAUNCHED_WITH_DIRECT_PROMPT ->
                            context.getString(R.string.msg_ai_launched_direct, app.displayName)
                        AiLaunchOutcome.LAUNCHED_WITH_CLIPBOARD ->
                            context.getString(R.string.msg_ai_launched_clipboard, app.displayName)
                        AiLaunchOutcome.FAILED ->
                            context.getString(R.string.msg_ai_launch_failed, app.displayName)
                    }
                    coroutineScope.launch { snackbarHostState.showSnackbar(message) }
                },
                onShareToAnyApp = { prompt ->
                    showAiLauncherSheet = false
                    InstalledAiAppManager.launchAnyAppChooser(context, prompt)
                },
                onCopyPrompt = { prompt ->
                    InstalledAiAppManager.copyPromptToClipboard(context, prompt)
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.msg_prompt_copied))
                    }
                },
                onPickGeneratedPhoto = launchPhotoPicker,
                onDismiss = { showAiLauncherSheet = false }
            )
        }

        if (uiState.showApplyTargetSheet) {
            val computed = remember(uiState.config) { EpochDayUtil.compute(uiState.config) }
            ApplyWallpaperTargetSheet(
                currentTarget = uiState.config.wallpaperTarget,
                summaryLine = "${computed.primaryCountText} ${computed.eventLineText}",
                dailyAutoUpdate = uiState.config.dailyAutoUpdate,
                onSelectTargetAndApply = viewModel::applyWallpaperForTarget,
                onDismiss = viewModel::dismissApplyTargetSheet
            )
        }
    }
}

@Composable
private fun CompactStudioLayout(
    uiState: DaymarkUiState,
    viewModel: DaymarkViewModel,
    onPickPhoto: () -> Unit,
    onOpenAiAppLauncher: () -> Unit
) {
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val isInspectorOpen = uiState.activeTab != null && !uiState.isCleanPreview

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        StudioTopBar(
            dailyAutoUpdate = uiState.config.dailyAutoUpdate,
            isCleanPreview = uiState.isCleanPreview,
            showLockClockOverlay = uiState.showLockClockOverlay,
            isApplying = uiState.isApplyingWallpaper,
            onStatusClick = { viewModel.selectTab(StudioTab.SCHEDULE) },
            onToggleClockOverlay = viewModel::toggleLockClockOverlay,
            onToggleCleanPreview = viewModel::toggleCleanPreview,
            onApplyClick = viewModel::openApplyTargetSheet,
            modifier = Modifier.statusBarsPadding()
        )

        // Center Stage: Live Interactive Wallpaper Canvas
        // Shrinks gracefully while keyboard is open so active input fields stay fully visible
        InteractiveWallpaperStage(
            config = uiState.config,
            selectedLayer = uiState.selectedLayer,
            isCleanPreview = uiState.isCleanPreview || isImeVisible,
            showLockClockOverlay = uiState.showLockClockOverlay && !isImeVisible,
            isSnappedCenterX = uiState.isSnappedCenterX,
            isSnappedCenterY = uiState.isSnappedCenterY,
            onSelectLayer = viewModel::selectLayer,
            onGestureStart = viewModel::onGestureStart,
            onTransformGesture = viewModel::onTransformGesture,
            onGestureEnd = viewModel::onGestureEnd,
            onResetLayout = viewModel::resetLayout,
            modifier = Modifier
                .weight(if (isImeVisible && isInspectorOpen) 0.34f else 1f)
                .padding(horizontal = 16.dp, vertical = if (isImeVisible) 4.dp else 6.dp)
        )

        // Collapsible Bottom Darkroom Inspector Panel
        AnimatedVisibility(
            visible = isInspectorOpen,
            enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
            modifier = if (isImeVisible) Modifier.weight(0.66f) else Modifier
        ) {
            val tab = uiState.activeTab ?: StudioTab.EVENT
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 4.dp,
                modifier = if (isImeVisible) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 316.dp)
                }
            ) {
                Column {
                    InspectorHeaderBar(
                        title = tab.titleText(),
                        onCollapse = viewModel::collapsePanel
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    StudioInspectorContent(
                        tab = tab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onPickPhoto = onPickPhoto,
                        onOpenAiAppLauncher = onOpenAiAppLauncher
                    )
                }
            }
        }

        // Bottom Studio Tool Dock (hidden while soft keyboard is open to maximize form visibility)
        if (!isImeVisible) {
            StudioBottomDock(
                activeTab = if (uiState.isCleanPreview) null else uiState.activeTab,
                onSelectTab = viewModel::selectTab
            )
        }
    }
}

@Composable
private fun WideStudioLayout(
    uiState: DaymarkUiState,
    viewModel: DaymarkViewModel,
    onPickPhoto: () -> Unit,
    onOpenAiAppLauncher: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        StudioTopBar(
            dailyAutoUpdate = uiState.config.dailyAutoUpdate,
            isCleanPreview = uiState.isCleanPreview,
            showLockClockOverlay = uiState.showLockClockOverlay,
            isApplying = uiState.isApplyingWallpaper,
            onStatusClick = { viewModel.selectTab(StudioTab.SCHEDULE) },
            onToggleClockOverlay = viewModel::toggleLockClockOverlay,
            onToggleCleanPreview = viewModel::toggleCleanPreview,
            onApplyClick = viewModel::openApplyTargetSheet,
            modifier = Modifier.statusBarsPadding()
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            InteractiveWallpaperStage(
                config = uiState.config,
                selectedLayer = uiState.selectedLayer,
                isCleanPreview = uiState.isCleanPreview,
                showLockClockOverlay = uiState.showLockClockOverlay,
                isSnappedCenterX = uiState.isSnappedCenterX,
                isSnappedCenterY = uiState.isSnappedCenterY,
                onSelectLayer = viewModel::selectLayer,
                onGestureStart = viewModel::onGestureStart,
                onTransformGesture = viewModel::onTransformGesture,
                onGestureEnd = viewModel::onGestureEnd,
                onResetLayout = viewModel::resetLayout,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val activeTab = uiState.activeTab ?: StudioTab.EVENT
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            Surface(
                                onClick = {
                                    if (uiState.activeTab != tab) viewModel.selectTab(tab)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = tab.titleText(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    StudioInspectorContent(
                        tab = activeTab,
                        uiState = uiState,
                        viewModel = viewModel,
                        onPickPhoto = onPickPhoto,
                        onOpenAiAppLauncher = onOpenAiAppLauncher,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioTopBar(
    dailyAutoUpdate: Boolean,
    isCleanPreview: Boolean,
    showLockClockOverlay: Boolean,
    isApplying: Boolean,
    onStatusClick: () -> Unit,
    onToggleClockOverlay: () -> Unit,
    onToggleCleanPreview: () -> Unit,
    onApplyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Surface(
                onClick = onStatusClick,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.testTag("midnight_status_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (dailyAutoUpdate) SageSuccess else MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    Text(
                        text = if (dailyAutoUpdate) {
                            stringResource(R.string.status_midnight_active)
                        } else {
                            stringResource(R.string.status_midnight_paused)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onToggleClockOverlay,
                modifier = Modifier.testTag("toggle_lock_clock_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccessTime,
                    contentDescription = stringResource(R.string.cd_toggle_lock_overlay),
                    tint = if (showLockClockOverlay) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onToggleCleanPreview,
                modifier = Modifier.testTag("toggle_clean_preview_button")
            ) {
                Icon(
                    imageVector = if (isCleanPreview) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = stringResource(R.string.cd_toggle_preview_clean),
                    tint = if (isCleanPreview) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onApplyClick,
                enabled = !isApplying,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(40.dp)
                    .testTag("top_apply_wallpaper_button")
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
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun InspectorHeaderBar(
    title: String,
    onCollapse: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCollapse)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("inspector_collapse_header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outline)
        )
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = stringResource(R.string.cd_close_panel),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun StudioInspectorContent(
    tab: StudioTab,
    uiState: DaymarkUiState,
    viewModel: DaymarkViewModel,
    onPickPhoto: () -> Unit,
    onOpenAiAppLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (tab) {
        StudioTab.EVENT -> EventEditorPanel(
            config = uiState.config,
            savedEvents = uiState.savedEvents,
            activeEventId = uiState.activeEventId,
            onDirectionChange = viewModel::updateCountDirection,
            onEventTitleChange = viewModel::updateEventTitle,
            onPhrasePrefixChange = viewModel::updatePhrasePrefix,
            onOpenCountFromPicker = { viewModel.openDatePicker(ActiveDatePicker.COUNT_FROM) },
            onOpenTargetPicker = { viewModel.openDatePicker(ActiveDatePicker.TARGET) },
            onShowSubtitleChange = viewModel::setShowDateSubtitle,
            onShowProgressChange = viewModel::setShowProgressBar,
            onSaveCurrentEvent = viewModel::saveCurrentEvent,
            onStartNewEvent = viewModel::startNewEvent,
            onSelectSavedEvent = viewModel::selectSavedEvent,
            onDeleteSavedEvent = viewModel::deleteSavedEvent,
            modifier = modifier
        )

        StudioTab.PHOTO -> PhotoEditorPanel(
            config = uiState.config,
            isImportingPhoto = uiState.isImportingPhoto,
            onPickCustomPhoto = onPickPhoto,
            onOpenAiAppLauncher = onOpenAiAppLauncher,
            onSelectPreset = viewModel::selectBackdropPreset,
            onScrimChange = viewModel::updateScrimAlpha,
            modifier = modifier
        )

        StudioTab.STYLE -> StyleEditorPanel(
            config = uiState.config,
            selectedLayer = uiState.selectedLayer,
            onSelectFont = viewModel::selectFont,
            onSelectDesignStyle = viewModel::selectDesignStyle,
            onSelectColor = viewModel::selectTextColor,
            onSelectAlign = viewModel::selectTextAlign,
            onDropShadowChange = viewModel::setDropShadow,
            onUppercaseChange = viewModel::setUppercase,
            onScaleChange = viewModel::setActiveScale,
            onResetLayout = viewModel::resetLayout,
            modifier = modifier
        )

        StudioTab.SCHEDULE -> ScheduleEditorPanel(
            config = uiState.config,
            nextMidnightIn = uiState.nextMidnightIn,
            isApplying = uiState.isApplyingWallpaper,
            onTargetChange = viewModel::selectWallpaperTarget,
            onDailyAutoUpdateChange = viewModel::setDailyAutoUpdate,
            onApplyNow = viewModel::applyWallpaperNow,
            modifier = modifier
        )
    }
}

@Composable
private fun StudioBottomDock(
    activeTab: StudioTab?,
    onSelectTab: (StudioTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockToolItem(
                tab = StudioTab.EVENT,
                icon = Icons.Rounded.Event,
                label = stringResource(R.string.tab_event),
                selected = activeTab == StudioTab.EVENT,
                onClick = { onSelectTab(StudioTab.EVENT) },
                modifier = Modifier.weight(1f)
            )
            DockToolItem(
                tab = StudioTab.PHOTO,
                icon = Icons.Rounded.PhotoLibrary,
                label = stringResource(R.string.tab_photo),
                selected = activeTab == StudioTab.PHOTO,
                onClick = { onSelectTab(StudioTab.PHOTO) },
                modifier = Modifier.weight(1f)
            )
            DockToolItem(
                tab = StudioTab.STYLE,
                icon = Icons.Rounded.Palette,
                label = stringResource(R.string.tab_style),
                selected = activeTab == StudioTab.STYLE,
                onClick = { onSelectTab(StudioTab.STYLE) },
                modifier = Modifier.weight(1f)
            )
            DockToolItem(
                tab = StudioTab.SCHEDULE,
                icon = Icons.Rounded.Bedtime,
                label = stringResource(R.string.tab_schedule),
                selected = activeTab == StudioTab.SCHEDULE,
                onClick = { onSelectTab(StudioTab.SCHEDULE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DockToolItem(
    tab: StudioTab,
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag("dock_tab_${tab.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                )
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(21.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor
        )
    }
}

@Composable
private fun StudioTab.titleText(): String = when (this) {
    StudioTab.EVENT -> stringResource(R.string.tab_event)
    StudioTab.PHOTO -> stringResource(R.string.tab_photo)
    StudioTab.STYLE -> stringResource(R.string.tab_style)
    StudioTab.SCHEDULE -> stringResource(R.string.tab_schedule)
}
