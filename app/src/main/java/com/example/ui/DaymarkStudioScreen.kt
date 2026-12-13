package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.EditableLayer
import com.example.model.EpochDayUtil
import com.example.model.WallpaperTarget
import com.example.scheduler.MidnightScheduler
import com.example.ui.components.AiAppLauncherSheet
import com.example.ui.components.ApplyWallpaperTargetSheet
import com.example.ui.components.DaymarkBrandBadge
import com.example.ui.components.DaymarkConfirmationDialog
import com.example.ui.components.DaymarkDatePickerModal
import com.example.ui.components.EventEditorPanel
import com.example.ui.components.FullScreenWallpaperEditor
import com.example.ui.components.InteractiveWallpaperStage
import com.example.ui.components.PhotoEditorPanel
import com.example.ui.components.ScheduleEditorPanel
import com.example.ui.components.StyleEditorPanel
import com.example.ui.theme.LocalDaymarkBrandColors
import com.example.util.AiLaunchOutcome
import com.example.util.InstalledAiApp
import com.example.util.InstalledAiAppManager
import com.example.viewmodel.ActiveDatePicker
import com.example.viewmodel.DaymarkUiState
import com.example.viewmodel.DaymarkViewModel
import com.example.viewmodel.MainDestination
import com.example.viewmodel.PendingConfirmation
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
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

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
        onResult = { uri ->
            uri?.let {
                viewModel.onCustomPhotoSelected(it)
                viewModel.openStudio(StudioTab.PHOTO)
            }
        }
    )

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let {
                viewModel.onCustomPhotoSelected(it)
                viewModel.openStudio(StudioTab.PHOTO)
            }
        }
    )

    val launchPhotoPicker: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val launchFilePicker: () -> Unit = {
        filePickerLauncher.launch(arrayOf("image/*"))
    }

    val openExactAlarmSettings: () -> Unit = {
        MidnightScheduler.createExactAlarmSettingsIntent(context)?.let { intent ->
            runCatching { context.startActivity(intent) }
        }
    }

    val openBatterySettings: () -> Unit = {
        val intent = MidnightScheduler.createBatteryOptimizationSettingsIntent(context)
        runCatching { context.startActivity(intent) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(
        enabled = !uiState.isSettingsOpen && !uiState.isFullScreenPreview && (
            uiState.isCleanPreview ||
                (uiState.currentDestination == MainDestination.STUDIO && uiState.activeTab != null) ||
                uiState.currentDestination != MainDestination.DASHBOARD
            )
    ) {
        when {
            uiState.isCleanPreview -> viewModel.toggleCleanPreview()
            uiState.currentDestination == MainDestination.STUDIO && uiState.activeTab != null -> viewModel.collapsePanel()
            else -> viewModel.selectDestination(MainDestination.DASHBOARD)
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val brand = LocalDaymarkBrandColors.current

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(backgroundColor)
                // Soft cobalt-blue ambient radial glow at top
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            brand.gradientMid.copy(alpha = if (brand.isDark) 0.20f else 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.08f),
                        radius = size.maxDimension * 0.58f
                    ),
                    radius = size.maxDimension * 0.58f,
                    center = Offset(size.width * 0.18f, size.height * 0.08f)
                )
                // Soft cyan atmospheric halo at top-right
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            brand.gradientEnd.copy(alpha = if (brand.isDark) 0.14f else 0.09f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.14f),
                        radius = size.maxDimension * 0.48f
                    ),
                    radius = size.maxDimension * 0.48f,
                    center = Offset(size.width * 0.88f, size.height * 0.14f)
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
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }
    ) { innerPadding ->
        if (uiState.isFullScreenPreview) {
            FullScreenWallpaperEditor(
                config = uiState.config,
                todayEpochDay = uiState.todayEpochDay,
                selectedLayer = uiState.selectedLayer,
                editingScreen = uiState.editingScreen,
                isCleanPreview = uiState.isCleanPreview,
                showLockClockOverlay = uiState.showLockClockOverlay,
                isSnappedCenterX = uiState.isSnappedCenterX,
                isSnappedCenterY = uiState.isSnappedCenterY,
                isApplying = uiState.isApplyingWallpaper,
                onSelectLayer = viewModel::selectLayer,
                onSelectPlacementMode = viewModel::selectPlacementMode,
                onGestureStart = viewModel::onGestureStart,
                onTransformGesture = viewModel::onTransformGesture,
                onGestureEnd = viewModel::onGestureEnd,
                onSetActiveScale = viewModel::setActiveScale,
                onAdjustBackgroundZoom = viewModel::adjustBackgroundZoomBy,
                onResetLayout = viewModel::requestResetLayout,
                onResetBackdrop = viewModel::resetBackgroundTransform,
                onToggleLockClockOverlay = viewModel::toggleLockClockOverlay,
                onToggleCleanPreview = viewModel::toggleCleanPreview,
                onDirectionChange = viewModel::updateCountDirection,
                onEventTitleChange = viewModel::updateEventTitle,
                onPhrasePrefixChange = viewModel::updatePhrasePrefix,
                onOpenCountFromPicker = { viewModel.openDatePicker(ActiveDatePicker.COUNT_FROM) },
                onOpenTargetPicker = { viewModel.openDatePicker(ActiveDatePicker.TARGET) },
                onShowSubtitleChange = viewModel::setShowDateSubtitle,
                onShowProgressChange = viewModel::setShowProgressBar,
                onUppercaseChange = viewModel::setUppercase,
                onSelectAlign = viewModel::selectTextAlign,
                onApplyClick = viewModel::openApplyTargetSheet,
                onClose = viewModel::closeFullScreenPreview
            )
        } else if (uiState.isSettingsOpen) {
            SettingsScreen(
                config = uiState.config,
                nextMidnightIn = uiState.nextMidnightIn,
                isApplyingWallpaper = uiState.isApplyingWallpaper,
                canScheduleExactAlarms = uiState.canScheduleExactAlarms,
                isIgnoringBatteryOptimizations = uiState.isIgnoringBatteryOptimizations,
                onOpenExactAlarmSettings = openExactAlarmSettings,
                onOpenBatterySettings = openBatterySettings,
                onSetPaused = viewModel::requestSetWallpaperUpdatesPaused,
                onSelectThemeMode = viewModel::selectThemeMode,
                onSelectAccent = viewModel::selectAppAccent,
                onToggleDynamicColor = viewModel::setUseDynamicColor,
                onBack = viewModel::closeSettings
            )
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isWideScreen = maxWidth >= 720.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    // Wide screens & foldables use M3 NavigationRail
                    if (isWideScreen) {
                        DaymarkNavigationRail(
                            currentDestination = uiState.currentDestination,
                            onSelectDestination = viewModel::selectDestination,
                            modifier = Modifier.statusBarsPadding()
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .imePadding()
                    ) {
                        DaymarkTopBar(
                            currentDestination = uiState.currentDestination,
                            isCleanPreview = uiState.isCleanPreview,
                            showLockClockOverlay = uiState.showLockClockOverlay,
                            isApplying = uiState.isApplyingWallpaper,
                            onToggleClockOverlay = viewModel::toggleLockClockOverlay,
                            onToggleCleanPreview = viewModel::toggleCleanPreview,
                            onOpenSettings = viewModel::openSettings,
                            onApplyClick = viewModel::openApplyTargetSheet,
                            modifier = Modifier.statusBarsPadding()
                        )

                        AnimatedContent(
                            targetState = uiState.currentDestination,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "daymark_destination_transition",
                            modifier = Modifier.weight(1f)
                        ) { destination ->
                            when (destination) {
                                MainDestination.DASHBOARD -> DashboardScreen(
                                    uiState = uiState,
                                    onTogglePauseUpdates = viewModel::requestTogglePauseWallpaperUpdates,
                                    onOpenStudio = { viewModel.openStudio(StudioTab.EVENT) },
                                    onOpenFullScreenPreview = viewModel::openFullScreenPreview,
                                    onSelectPreviewScreen = { screen -> viewModel.selectPlacementMode(true, screen) },
                                    onOpenTemplates = { viewModel.selectDestination(MainDestination.TEMPLATES) },
                                    onApplyWallpaperClick = viewModel::openApplyTargetSheet,
                                    onSelectSavedEvent = viewModel::selectSavedEvent,
                                    onDeleteSavedEvent = viewModel::requestDeleteSavedEvent,
                                    onApplyTemplate = { viewModel.requestApplyTemplate(it, openStudioAfter = true) }
                                )

                                MainDestination.STUDIO -> {
                                    if (isWideScreen) {
                                        WideStudioContent(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            onPickPhoto = launchPhotoPicker,
                                            onBrowseFiles = launchFilePicker,
                                            onOpenAiAppLauncher = openAiLauncher,
                                            onOpenExactAlarmSettings = openExactAlarmSettings,
                                            onOpenBatterySettings = openBatterySettings
                                        )
                                    } else {
                                        CompactStudioContent(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            isImeVisible = isImeVisible,
                                            onPickPhoto = launchPhotoPicker,
                                            onBrowseFiles = launchFilePicker,
                                            onOpenAiAppLauncher = openAiLauncher,
                                            onOpenExactAlarmSettings = openExactAlarmSettings,
                                            onOpenBatterySettings = openBatterySettings
                                        )
                                    }
                                }

                                MainDestination.TEMPLATES -> TemplatesScreen(
                                    uiState = uiState,
                                    onApplyTemplate = { viewModel.requestApplyTemplate(it, openStudioAfter = true) },
                                    onPickCustomPhoto = launchPhotoPicker,
                                    onOpenAiAppLauncher = openAiLauncher
                                )
                            }
                        }

                        // Compact bottom M3 NavigationBar (hidden when keyboard is open for form visibility)
                        if (!isWideScreen && !isImeVisible) {
                            DaymarkBottomNavigationBar(
                                currentDestination = uiState.currentDestination,
                                onSelectDestination = viewModel::selectDestination
                            )
                        }
                    }
                }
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
            val computed = remember(uiState.config, uiState.todayEpochDay) {
                EpochDayUtil.compute(uiState.config, todayEpochDay = uiState.todayEpochDay)
            }
            ApplyWallpaperTargetSheet(
                currentTarget = uiState.config.wallpaperTarget,
                summaryLine = "${computed.primaryCountText} ${computed.eventLineText}",
                dailyAutoUpdate = uiState.config.dailyAutoUpdate,
                onSelectTargetAndApply = viewModel::requestApplyWallpaperForTarget,
                onDismiss = viewModel::dismissApplyTargetSheet
            )
        }

        if (uiState.pendingConfirmation != null) {
            val computed = remember(uiState.config, uiState.todayEpochDay) {
                EpochDayUtil.compute(uiState.config, todayEpochDay = uiState.todayEpochDay)
            }
            val effectiveTarget = (uiState.pendingConfirmation as? PendingConfirmation.ApplyWallpaperNow)?.target
                ?: uiState.config.wallpaperTarget
            val targetScreenLabel = when (effectiveTarget) {
                WallpaperTarget.HOME -> stringResource(R.string.apply_option_home_title).lowercase()
                WallpaperTarget.LOCK -> stringResource(R.string.apply_option_lock_title).lowercase()
                WallpaperTarget.BOTH -> stringResource(R.string.apply_option_both_title).lowercase()
            }
            DaymarkConfirmationDialog(
                confirmation = uiState.pendingConfirmation,
                countdownSummary = "${computed.primaryCountText} ${computed.eventLineText}".trim(),
                targetDisplayName = targetScreenLabel,
                separateScreenLayouts = uiState.config.separateScreenLayouts,
                editingScreen = uiState.editingScreen,
                onConfirm = viewModel::confirmPendingAction,
                onDismiss = viewModel::dismissConfirmation
            )
        }
    }
}

@Composable
private fun DaymarkTopBar(
    currentDestination: MainDestination,
    isCleanPreview: Boolean,
    showLockClockOverlay: Boolean,
    isApplying: Boolean,
    onToggleClockOverlay: () -> Unit,
    onToggleCleanPreview: () -> Unit,
    onOpenSettings: () -> Unit,
    onApplyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            DaymarkBrandBadge(size = 28.dp)
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            if (currentDestination == MainDestination.STUDIO) {
                IconButton(
                    onClick = onToggleClockOverlay,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("toggle_lock_clock_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccessTime,
                        contentDescription = stringResource(R.string.cd_toggle_lock_overlay),
                        tint = if (showLockClockOverlay) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }

                IconButton(
                    onClick = onToggleCleanPreview,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("toggle_clean_preview_button")
                ) {
                    Icon(
                        imageVector = if (isCleanPreview) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = stringResource(R.string.cd_toggle_preview_clean),
                        tint = if (isCleanPreview) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("open_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_open_settings),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }

            if (currentDestination == MainDestination.STUDIO) {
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
                        .defaultMinSize(minWidth = 1.dp, minHeight = 38.dp)
                        .height(38.dp)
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
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStudioContent(
    uiState: DaymarkUiState,
    viewModel: DaymarkViewModel,
    isImeVisible: Boolean,
    onPickPhoto: () -> Unit,
    onBrowseFiles: () -> Unit,
    onOpenAiAppLauncher: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    val isInspectorOpen = uiState.activeTab != null && !uiState.isCleanPreview
    val brand = LocalDaymarkBrandColors.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val availableHeight = maxHeight
        val minCanvasAndRibbon = 216.dp
        val maxAllowedForInspector = (availableHeight - minCanvasAndRibbon).coerceAtLeast(120.dp)
        val maxInspectorHeight = (availableHeight * 0.36f)
            .coerceIn(136.dp, 250.dp)
            .coerceAtMost(maxAllowedForInspector)

        Column(modifier = Modifier.fillMaxSize()) {
            // Prominent Live Interactive Wallpaper Canvas
            InteractiveWallpaperStage(
                config = uiState.config,
                todayEpochDay = uiState.todayEpochDay,
                selectedLayer = uiState.selectedLayer,
                editingScreen = uiState.editingScreen,
                isCleanPreview = uiState.isCleanPreview || isImeVisible,
                showLockClockOverlay = uiState.showLockClockOverlay && !isImeVisible,
                isSnappedCenterX = uiState.isSnappedCenterX,
                isSnappedCenterY = uiState.isSnappedCenterY,
                onSelectLayer = viewModel::selectLayer,
                onSelectPlacementMode = viewModel::selectPlacementMode,
                onGestureStart = viewModel::onGestureStart,
                onTransformGesture = viewModel::onTransformGesture,
                onGestureEnd = viewModel::onGestureEnd,
                onResetLayout = viewModel::requestResetLayout,
                onResetBackdrop = viewModel::resetBackgroundTransform,
                onOpenFullScreenPreview = viewModel::openFullScreenPreview,
                compactControls = isInspectorOpen,
                modifier = Modifier
                    .weight(if (isImeVisible && isInspectorOpen) 0.28f else 1f)
                    .padding(
                        horizontal = 14.dp,
                        vertical = if (isImeVisible || isInspectorOpen) 4.dp else 8.dp
                    )
            )

            // Subtle Glassmorphic Studio Tool Pill Ribbon
            if (!isImeVisible) {
                StudioToolRibbon(
                    activeTab = if (uiState.isCleanPreview) null else uiState.activeTab,
                    onSelectTab = viewModel::selectTab,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }

            // Collapsible Glassmorphic Inspector Sheet
            AnimatedVisibility(
                visible = isInspectorOpen,
                enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
                modifier = if (isImeVisible) Modifier.weight(0.72f) else Modifier
            ) {
                val tab = uiState.activeTab ?: StudioTab.EVENT
                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = brand.glassSurfaceStrong,
                    border = BorderStroke(1.dp, brand.glassBorder),
                    modifier = if (isImeVisible) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxInspectorHeight)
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
                            onBrowseFiles = onBrowseFiles,
                            onOpenAiAppLauncher = onOpenAiAppLauncher,
                            onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                            onOpenBatterySettings = onOpenBatterySettings
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WideStudioContent(
    uiState: DaymarkUiState,
    viewModel: DaymarkViewModel,
    onPickPhoto: () -> Unit,
    onBrowseFiles: () -> Unit,
    onOpenAiAppLauncher: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    val brand = LocalDaymarkBrandColors.current
    Row(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        InteractiveWallpaperStage(
            config = uiState.config,
            todayEpochDay = uiState.todayEpochDay,
            selectedLayer = uiState.selectedLayer,
            editingScreen = uiState.editingScreen,
            isCleanPreview = uiState.isCleanPreview,
            showLockClockOverlay = uiState.showLockClockOverlay,
            isSnappedCenterX = uiState.isSnappedCenterX,
            isSnappedCenterY = uiState.isSnappedCenterY,
            onSelectLayer = viewModel::selectLayer,
            onSelectPlacementMode = viewModel::selectPlacementMode,
            onGestureStart = viewModel::onGestureStart,
            onTransformGesture = viewModel::onTransformGesture,
            onGestureEnd = viewModel::onGestureEnd,
            onResetLayout = viewModel::requestResetLayout,
            onResetBackdrop = viewModel::resetBackgroundTransform,
            onOpenFullScreenPreview = viewModel::openFullScreenPreview,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = brand.glassSurfaceStrong,
            border = BorderStroke(1.dp, brand.glassBorder),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            val activeTab = uiState.activeTab ?: StudioTab.EVENT
            Column(modifier = Modifier.fillMaxSize()) {
                StudioToolRibbon(
                    activeTab = activeTab,
                    onSelectTab = { tab ->
                        if (uiState.activeTab != tab) viewModel.selectTab(tab)
                    },
                    modifier = Modifier.padding(12.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                StudioInspectorContent(
                    tab = activeTab,
                    uiState = uiState,
                    viewModel = viewModel,
                    onPickPhoto = onPickPhoto,
                    onBrowseFiles = onBrowseFiles,
                    onOpenAiAppLauncher = onOpenAiAppLauncher,
                    onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                    onOpenBatterySettings = onOpenBatterySettings,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StudioToolRibbon(
    activeTab: StudioTab?,
    onSelectTab: (StudioTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = LocalDaymarkBrandColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = brand.glassSurface,
        border = BorderStroke(1.dp, brand.glassBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val narrow = maxWidth < 360.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioToolPill(
                    tab = StudioTab.EVENT,
                    icon = Icons.Rounded.Event,
                    label = stringResource(R.string.tab_event),
                    selected = activeTab == StudioTab.EVENT,
                    compact = narrow,
                    onClick = { onSelectTab(StudioTab.EVENT) }
                )
                StudioToolPill(
                    tab = StudioTab.PHOTO,
                    icon = Icons.Rounded.PhotoLibrary,
                    label = stringResource(R.string.tab_photo),
                    selected = activeTab == StudioTab.PHOTO,
                    compact = narrow,
                    onClick = { onSelectTab(StudioTab.PHOTO) }
                )
                StudioToolPill(
                    tab = StudioTab.STYLE,
                    icon = Icons.Rounded.Palette,
                    label = stringResource(R.string.tab_style),
                    selected = activeTab == StudioTab.STYLE,
                    compact = narrow,
                    onClick = { onSelectTab(StudioTab.STYLE) }
                )
                StudioToolPill(
                    tab = StudioTab.SCHEDULE,
                    icon = Icons.Rounded.Bedtime,
                    label = stringResource(R.string.tab_schedule),
                    selected = activeTab == StudioTab.SCHEDULE,
                    compact = narrow,
                    onClick = { onSelectTab(StudioTab.SCHEDULE) }
                )
            }
        }
    }
}

@Composable
private fun StudioToolPill(
    tab: StudioTab,
    icon: ImageVector,
    label: String,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = modifier.testTag("dock_tab_${tab.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 11.dp,
                vertical = 7.dp
            ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else contentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun DaymarkBottomNavigationBar(
    currentDestination: MainDestination,
    onSelectDestination: (MainDestination) -> Unit
) {
    val brand = LocalDaymarkBrandColors.current
    Surface(
        color = brand.glassSurfaceStrong,
        border = BorderStroke(0.8.dp, brand.glassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp
        ) {
            NavigationBarItem(
                selected = currentDestination == MainDestination.DASHBOARD,
                onClick = { onSelectDestination(MainDestination.DASHBOARD) },
                icon = {
                    Icon(
                        imageVector = if (currentDestination == MainDestination.DASHBOARD) {
                            Icons.Rounded.Schedule
                        } else {
                            Icons.Outlined.Schedule
                        },
                        contentDescription = stringResource(R.string.nav_dashboard)
                    )
                },
                label = { Text(stringResource(R.string.nav_dashboard), style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("nav_item_dashboard")
            )
            NavigationBarItem(
                selected = currentDestination == MainDestination.STUDIO,
                onClick = { onSelectDestination(MainDestination.STUDIO) },
                icon = {
                    Icon(
                        imageVector = if (currentDestination == MainDestination.STUDIO) {
                            Icons.Rounded.Palette
                        } else {
                            Icons.Outlined.Palette
                        },
                        contentDescription = stringResource(R.string.nav_studio)
                    )
                },
                label = { Text(stringResource(R.string.nav_studio), style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("nav_item_studio")
            )
            NavigationBarItem(
                selected = currentDestination == MainDestination.TEMPLATES,
                onClick = { onSelectDestination(MainDestination.TEMPLATES) },
                icon = {
                    Icon(
                        imageVector = if (currentDestination == MainDestination.TEMPLATES) {
                            Icons.Rounded.GridView
                        } else {
                            Icons.Outlined.GridView
                        },
                        contentDescription = stringResource(R.string.nav_templates)
                    )
                },
                label = { Text(stringResource(R.string.nav_templates), style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("nav_item_templates")
            )
        }
    }
}

@Composable
private fun DaymarkNavigationRail(
    currentDestination: MainDestination,
    onSelectDestination: (MainDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = LocalDaymarkBrandColors.current
    NavigationRail(
        containerColor = brand.glassSurfaceStrong,
        modifier = modifier
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        NavigationRailItem(
            selected = currentDestination == MainDestination.DASHBOARD,
            onClick = { onSelectDestination(MainDestination.DASHBOARD) },
            icon = {
                Icon(
                    imageVector = if (currentDestination == MainDestination.DASHBOARD) {
                        Icons.Rounded.Schedule
                    } else {
                        Icons.Outlined.Schedule
                    },
                    contentDescription = stringResource(R.string.nav_dashboard)
                )
            },
            label = { Text(stringResource(R.string.nav_dashboard), style = MaterialTheme.typography.labelMedium) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.testTag("rail_item_dashboard")
        )
        NavigationRailItem(
            selected = currentDestination == MainDestination.STUDIO,
            onClick = { onSelectDestination(MainDestination.STUDIO) },
            icon = {
                Icon(
                    imageVector = if (currentDestination == MainDestination.STUDIO) {
                        Icons.Rounded.Palette
                    } else {
                        Icons.Outlined.Palette
                    },
                    contentDescription = stringResource(R.string.nav_studio)
                )
            },
            label = { Text(stringResource(R.string.nav_studio), style = MaterialTheme.typography.labelMedium) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.testTag("rail_item_studio")
        )
        NavigationRailItem(
            selected = currentDestination == MainDestination.TEMPLATES,
            onClick = { onSelectDestination(MainDestination.TEMPLATES) },
            icon = {
                Icon(
                    imageVector = if (currentDestination == MainDestination.TEMPLATES) {
                        Icons.Rounded.GridView
                    } else {
                        Icons.Outlined.GridView
                    },
                    contentDescription = stringResource(R.string.nav_templates)
                )
            },
            label = { Text(stringResource(R.string.nav_templates), style = MaterialTheme.typography.labelMedium) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.testTag("rail_item_templates")
        )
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
    onBrowseFiles: () -> Unit,
    onOpenAiAppLauncher: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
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
            onStartNewEvent = viewModel::requestStartNewEvent,
            onSelectSavedEvent = viewModel::selectSavedEvent,
            onDeleteSavedEvent = viewModel::requestDeleteSavedEvent,
            modifier = modifier
        )

        StudioTab.PHOTO -> PhotoEditorPanel(
            config = uiState.config,
            editingScreen = uiState.editingScreen,
            isImportingPhoto = uiState.isImportingPhoto,
            onSelectPlacementMode = viewModel::selectPlacementMode,
            onPickCustomPhoto = onPickPhoto,
            onBrowseFiles = onBrowseFiles,
            onOpenAiAppLauncher = onOpenAiAppLauncher,
            onSelectPreset = viewModel::selectBackdropPreset,
            onBackgroundScaleChange = viewModel::setBackgroundScale,
            onAdjustBackgroundZoom = viewModel::adjustBackgroundZoomBy,
            onResetBackgroundTransform = viewModel::resetBackgroundTransform,
            onAdjustBackgroundOnCanvas = {
                viewModel.selectLayer(EditableLayer.BACKGROUND)
                viewModel.collapsePanel()
            },
            onScrimChange = viewModel::updateScrimAlpha,
            modifier = modifier
        )

        StudioTab.STYLE -> StyleEditorPanel(
            config = uiState.config,
            selectedLayer = uiState.selectedLayer,
            editingScreen = uiState.editingScreen,
            onSelectPlacementMode = viewModel::selectPlacementMode,
            onSelectFont = viewModel::selectFont,
            onSelectDesignStyle = viewModel::selectDesignStyle,
            onSelectColor = viewModel::selectTextColor,
            onSelectAlign = viewModel::selectTextAlign,
            onDropShadowChange = viewModel::setDropShadow,
            onUppercaseChange = viewModel::setUppercase,
            onScaleChange = viewModel::setActiveScale,
            onResetLayout = viewModel::requestResetLayout,
            modifier = modifier
        )

        StudioTab.SCHEDULE -> ScheduleEditorPanel(
            config = uiState.config,
            nextMidnightIn = uiState.nextMidnightIn,
            isApplying = uiState.isApplyingWallpaper,
            canScheduleExactAlarms = uiState.canScheduleExactAlarms,
            isIgnoringBatteryOptimizations = uiState.isIgnoringBatteryOptimizations,
            onTargetChange = viewModel::selectWallpaperTarget,
            onDailyAutoUpdateChange = viewModel::requestSetDailyAutoUpdate,
            onOpenExactAlarmSettings = onOpenExactAlarmSettings,
            onOpenBatterySettings = onOpenBatterySettings,
            onApplyNow = viewModel::requestApplyWallpaperNow,
            modifier = modifier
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
