package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.CountdownEventRepository
import com.example.data.WallpaperRepository
import com.example.data.local.CountdownEventEntity
import com.example.data.local.DaymarkDatabase
import com.example.model.AppAccent
import com.example.model.BackdropPreset
import com.example.model.BackgroundTransform
import com.example.model.CountDirection
import com.example.model.DesignStyle
import com.example.model.EditableLayer
import com.example.model.ElementTransform
import com.example.model.EpochDayUtil
import com.example.model.MidnightClockSnapshot
import com.example.model.PlacementScreen
import com.example.model.ScreenAppearanceSnapshot
import com.example.model.TextAlignOption
import com.example.model.ThemeMode
import com.example.model.WallpaperConfig
import com.example.model.WallpaperFont
import com.example.model.WallpaperTarget
import com.example.model.WallpaperTemplate
import com.example.render.WallpaperRenderer
import com.example.scheduler.MidnightScheduler
import com.example.scheduler.MidnightUpdateOutcome
import com.example.scheduler.MidnightUpdateRunner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class MainDestination {
    DASHBOARD,
    STUDIO,
    TEMPLATES
}

enum class StudioTab {
    EVENT,
    PHOTO,
    STYLE,
    SCHEDULE
}

enum class ActiveDatePicker {
    NONE,
    COUNT_FROM,
    TARGET
}

sealed interface PendingConfirmation {
    data object ResumeAutomation : PendingConfirmation
    data object PauseAutomation : PendingConfirmation
    data class DeleteSavedEvent(val eventId: Long, val title: String) : PendingConfirmation
    data object ResetTextLayout : PendingConfirmation
    data object StartNewEvent : PendingConfirmation
    data class ApplyTemplate(val template: WallpaperTemplate, val openStudioAfter: Boolean) : PendingConfirmation
    data class ApplyWallpaperNow(val target: WallpaperTarget? = null) : PendingConfirmation
}

data class DaymarkUiState(
    val config: WallpaperConfig = WallpaperConfig(),
    val savedEvents: List<CountdownEventEntity> = emptyList(),
    val activeEventId: Long? = null,
    val todayEpochDay: Long = EpochDayUtil.todayEpochDay(),
    val midnightClock: MidnightClockSnapshot = EpochDayUtil.currentMidnightSnapshot(),
    val isLoaded: Boolean = false,
    val currentDestination: MainDestination = MainDestination.DASHBOARD,
    val isSettingsOpen: Boolean = false,
    val activeTab: StudioTab? = StudioTab.EVENT,
    val selectedLayer: EditableLayer = EditableLayer.COUNT,
    val editingScreen: PlacementScreen = PlacementScreen.HOME,
    val isFullScreenPreview: Boolean = false,
    val isCleanPreview: Boolean = false,
    val showLockClockOverlay: Boolean = true,
    val showApplyTargetSheet: Boolean = false,
    val pendingConfirmation: PendingConfirmation? = null,
    val isSnappedCenterX: Boolean = false,
    val isSnappedCenterY: Boolean = false,
    val isApplyingWallpaper: Boolean = false,
    val isImportingPhoto: Boolean = false,
    val activeDatePicker: ActiveDatePicker = ActiveDatePicker.NONE,
    val nextMidnightIn: String = EpochDayUtil.formatTimeUntilMidnight(),
    val canScheduleExactAlarms: Boolean = true,
    val isIgnoringBatteryOptimizations: Boolean = true,
    val snackbarMessage: String? = null
)

class DaymarkViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = WallpaperRepository(appContext)
    private val eventRepository = CountdownEventRepository(
        DaymarkDatabase.getInstance(appContext).countdownEventDao()
    )

    private val _uiState = MutableStateFlow(DaymarkUiState())
    val uiState: StateFlow<DaymarkUiState> = _uiState.asStateFlow()

    private var persistJob: Job? = null
    private var roomSyncJob: Job? = null
    private var appliedHomeSnapshot: ScreenAppearanceSnapshot? = null
    private var appliedLockSnapshot: ScreenAppearanceSnapshot? = null

    private fun isEditingLock(state: DaymarkUiState = _uiState.value): Boolean =
        state.config.separateScreenLayouts && state.editingScreen == PlacementScreen.LOCK

    init {
        // Observe saved countdown events reactively from Room
        viewModelScope.launch {
            eventRepository.allEvents.collect { events ->
                _uiState.update { state ->
                    val validActiveId = state.activeEventId?.takeIf { id -> events.any { it.id == id } }
                    state.copy(
                        savedEvents = events,
                        activeEventId = validActiveId
                    )
                }
            }
        }

        // Hydrate persisted config and active Room countdown event on startup
        // Never auto-create a default Room event if the user deleted all saved events.
        viewModelScope.launch {
            val initialConfig = repository.configFlow.first()
            appliedHomeSnapshot = repository.getAppliedSnapshot(PlacementScreen.HOME)
            appliedLockSnapshot = repository.getAppliedSnapshot(PlacementScreen.LOCK)
            val storedEventId = repository.getActiveEventId()
            val existingEvents = eventRepository.allEvents.first()

            val resolvedEventId: Long? = when {
                storedEventId != null && existingEvents.any { it.id == storedEventId } -> storedEventId
                else -> null
            }

            if (storedEventId != null && resolvedEventId == null) {
                repository.setActiveEventId(null)
            }

            val activeEntity = resolvedEventId?.let { eventRepository.getEventById(it) }
            val syncedConfig = if (activeEntity != null) {
                initialConfig.copy(
                    eventTitle = activeEntity.title,
                    phrasePrefix = activeEntity.phrasePrefix,
                    countDirection = activeEntity.countDirection(),
                    countFromEpochDay = activeEntity.countFromEpochDay,
                    targetEpochDay = activeEntity.targetEpochDay,
                    showDateSubtitle = activeEntity.showDateSubtitle,
                    showProgressBar = activeEntity.showProgressBar
                )
            } else {
                initialConfig
            }

            val initialEditingScreen = if (
                syncedConfig.separateScreenLayouts &&
                syncedConfig.wallpaperTarget == WallpaperTarget.LOCK
            ) {
                PlacementScreen.LOCK
            } else {
                PlacementScreen.HOME
            }

            val today = EpochDayUtil.todayEpochDay()
            _uiState.update {
                it.copy(
                    config = syncedConfig,
                    activeEventId = resolvedEventId,
                    todayEpochDay = today,
                    isLoaded = true,
                    editingScreen = initialEditingScreen,
                    canScheduleExactAlarms = MidnightScheduler.canScheduleExactAlarms(appContext),
                    isIgnoringBatteryOptimizations = MidnightScheduler.isIgnoringBatteryOptimizations(appContext),
                    selectedLayer = if (syncedConfig.linkElements) EditableLayer.LINKED else EditableLayer.COUNT
                )
            }

            if (syncedConfig.dailyAutoUpdate) {
                MidnightScheduler.scheduleNextMidnight(appContext)
                syncWallpaperIfDateRolledOver()
            }
        }

        // Keep live HH:MM:SS midnight countdown & current calendar day ticking every second
        viewModelScope.launch {
            var lastObservedEpochDay = EpochDayUtil.todayEpochDay()
            while (true) {
                val snapshot = EpochDayUtil.currentMidnightSnapshot()
                val today = EpochDayUtil.todayEpochDay()
                val rolledOver = today > lastObservedEpochDay
                lastObservedEpochDay = today
                _uiState.update {
                    it.copy(
                        todayEpochDay = today,
                        midnightClock = snapshot,
                        nextMidnightIn = snapshot.shortRemainingLabel
                    )
                }
                if (rolledOver && _uiState.value.isLoaded && _uiState.value.config.dailyAutoUpdate) {
                    syncWallpaperIfDateRolledOver()
                }
                delay(1_000L)
            }
        }
    }

    /**
     * Called when the activity returns to the foreground (e.g., morning unlock or returning from
     * Android exact-alarm / battery settings). Refreshes reliability indicators, ensures the
     * triple-layered midnight schedule is armed, and catches up if the day rolled over overnight.
     */
    fun onAppResumed() {
        val exactAllowed = MidnightScheduler.canScheduleExactAlarms(appContext)
        val batteryUnrestricted = MidnightScheduler.isIgnoringBatteryOptimizations(appContext)
        val today = EpochDayUtil.todayEpochDay()
        _uiState.update {
            it.copy(
                todayEpochDay = today,
                canScheduleExactAlarms = exactAllowed,
                isIgnoringBatteryOptimizations = batteryUnrestricted
            )
        }
        val state = _uiState.value
        if (state.isLoaded && state.config.dailyAutoUpdate) {
            MidnightScheduler.scheduleNextMidnight(appContext)
            syncWallpaperIfDateRolledOver()
        }
    }

    private fun syncWallpaperIfDateRolledOver() {
        viewModelScope.launch {
            val outcome = MidnightUpdateRunner.runIfDue(appContext, force = false)
            if (outcome is MidnightUpdateOutcome.Updated) {
                _uiState.update {
                    it.copy(
                        todayEpochDay = outcome.epochDay,
                        config = it.config.copy(
                            lastAppliedTimestampMs = outcome.timestampMs,
                            lastAppliedEpochDay = outcome.epochDay
                        )
                    )
                }
            }
        }
    }

    fun selectDestination(destination: MainDestination) {
        _uiState.update {
            it.copy(
                currentDestination = destination,
                isSettingsOpen = false,
                isFullScreenPreview = false,
                isCleanPreview = false
            )
        }
    }

    fun openStudio(tab: StudioTab? = null) {
        _uiState.update {
            it.copy(
                currentDestination = MainDestination.STUDIO,
                isSettingsOpen = false,
                isFullScreenPreview = false,
                isCleanPreview = false,
                activeTab = tab ?: it.activeTab ?: StudioTab.EVENT
            )
        }
    }

    fun openFullScreenPreview() {
        _uiState.update {
            it.copy(
                isFullScreenPreview = true,
                isCleanPreview = false,
                isSettingsOpen = false
            )
        }
    }

    fun closeFullScreenPreview() {
        _uiState.update {
            it.copy(
                isFullScreenPreview = false,
                isCleanPreview = false
            )
        }
    }

    fun openSettings() {
        _uiState.update { it.copy(isSettingsOpen = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun selectThemeMode(mode: ThemeMode) {
        updateConfig { it.copy(themeMode = mode) }
    }

    fun selectAppAccent(accent: AppAccent) {
        updateConfig { it.copy(appAccent = accent, useDynamicColor = false) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        updateConfig { it.copy(useDynamicColor = enabled) }
    }

    fun requestApplyTemplate(template: WallpaperTemplate, openStudioAfter: Boolean = true) {
        _uiState.update {
            it.copy(
                pendingConfirmation = PendingConfirmation.ApplyTemplate(
                    template = template,
                    openStudioAfter = openStudioAfter
                )
            )
        }
    }

    fun applyTemplate(template: WallpaperTemplate, openStudioAfter: Boolean = true) {
        val editingLock = isEditingLock()
        updateConfig { current ->
            if (editingLock) {
                current.copy(
                    lockBackdropPreset = template.backdropPreset,
                    lockBackgroundTransform = BackgroundTransform(),
                    lockScrimAlpha = template.scrimAlpha,
                    designStyle = template.designStyle,
                    font = template.font,
                    textColorArgb = template.textColorArgb,
                    isUppercase = template.isUppercase,
                    showProgressBar = template.showProgressBar,
                    showDateSubtitle = template.showDateSubtitle
                )
            } else {
                current.copy(
                    backdropPreset = template.backdropPreset,
                    backgroundTransform = BackgroundTransform(),
                    scrimAlpha = template.scrimAlpha,
                    designStyle = template.designStyle,
                    font = template.font,
                    textColorArgb = template.textColorArgb,
                    isUppercase = template.isUppercase,
                    showProgressBar = template.showProgressBar,
                    showDateSubtitle = template.showDateSubtitle
                )
            }
        }
        if (openStudioAfter) {
            _uiState.update {
                it.copy(
                    currentDestination = MainDestination.STUDIO,
                    isCleanPreview = false,
                    activeTab = StudioTab.STYLE
                )
            }
        }
        showMessage(appContext.getString(R.string.msg_template_applied, template.title))
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { state ->
            val toggledTab = if (state.activeTab == tab) null else tab
            state.copy(activeTab = toggledTab, isCleanPreview = false)
        }
    }

    fun collapsePanel() {
        _uiState.update { it.copy(activeTab = null) }
    }

    fun toggleCleanPreview() {
        _uiState.update { state ->
            if (!state.isFullScreenPreview) {
                state.copy(
                    isFullScreenPreview = true,
                    isCleanPreview = false,
                    activeTab = null
                )
            } else {
                state.copy(isCleanPreview = !state.isCleanPreview)
            }
        }
    }

    fun toggleLockClockOverlay() {
        _uiState.update { it.copy(showLockClockOverlay = !it.showLockClockOverlay) }
    }

    fun openApplyTargetSheet() {
        _uiState.update { it.copy(showApplyTargetSheet = true) }
    }

    fun dismissApplyTargetSheet() {
        _uiState.update { it.copy(showApplyTargetSheet = false) }
    }

    fun dismissConfirmation() {
        _uiState.update { it.copy(pendingConfirmation = null) }
    }

    fun confirmPendingAction() {
        val pending = _uiState.value.pendingConfirmation ?: return
        _uiState.update { it.copy(pendingConfirmation = null) }
        when (pending) {
            is PendingConfirmation.ResumeAutomation -> setWallpaperUpdatesPaused(paused = false)
            is PendingConfirmation.PauseAutomation -> setWallpaperUpdatesPaused(paused = true)
            is PendingConfirmation.DeleteSavedEvent -> deleteSavedEvent(pending.eventId)
            is PendingConfirmation.ResetTextLayout -> resetLayout()
            is PendingConfirmation.StartNewEvent -> startNewEvent()
            is PendingConfirmation.ApplyTemplate -> applyTemplate(pending.template, pending.openStudioAfter)
            is PendingConfirmation.ApplyWallpaperNow -> {
                if (pending.target != null) {
                    applyWallpaperForTarget(pending.target)
                } else {
                    applyWallpaperNow()
                }
            }
        }
    }

    fun selectLayer(layer: EditableLayer) {
        _uiState.update { state ->
            if (layer == EditableLayer.LINKED) {
                val updated = state.config.copy(linkElements = true)
                schedulePersist(updated)
                state.copy(config = updated, selectedLayer = EditableLayer.LINKED)
            } else {
                val updated = state.config.copy(linkElements = false)
                schedulePersist(updated)
                state.copy(config = updated, selectedLayer = layer)
            }
        }
    }

    fun selectPlacementMode(separate: Boolean, screen: PlacementScreen = _uiState.value.editingScreen) {
        _uiState.update { state ->
            val targetScreen = if (separate) screen else PlacementScreen.HOME
            val current = state.config
            val updated = when {
                separate && !current.separateScreenLayouts -> {
                    val savedHome = appliedHomeSnapshot
                    val savedLock = appliedLockSnapshot
                    val homeDraft = current.snapshotFor(PlacementScreen.HOME)
                    when {
                        savedHome != null && savedLock != null && savedHome.hasDifferentBackdropFrom(savedLock) -> {
                            current.copy(
                                separateScreenLayouts = true,
                                backdropPreset = savedHome.backdropPreset,
                                customPhotoPath = savedHome.customPhotoPath,
                                backgroundTransform = savedHome.backgroundTransform,
                                scrimAlpha = savedHome.scrimAlpha,
                                countTransform = savedHome.countTransform,
                                eventTransform = savedHome.eventTransform,
                                lockBackdropPreset = savedLock.backdropPreset,
                                lockCustomPhotoPath = savedLock.customPhotoPath,
                                lockBackgroundTransform = savedLock.backgroundTransform,
                                lockScrimAlpha = savedLock.scrimAlpha,
                                lockCountTransform = savedLock.countTransform,
                                lockEventTransform = savedLock.eventTransform
                            )
                        }
                        savedLock != null && homeDraft.hasDifferentBackdropFrom(savedLock) -> {
                            current.copy(
                                separateScreenLayouts = true,
                                lockBackdropPreset = savedLock.backdropPreset,
                                lockCustomPhotoPath = savedLock.customPhotoPath,
                                lockBackgroundTransform = savedLock.backgroundTransform,
                                lockScrimAlpha = savedLock.scrimAlpha,
                                lockCountTransform = savedLock.countTransform,
                                lockEventTransform = savedLock.eventTransform
                            )
                        }
                        savedHome != null && homeDraft.hasDifferentBackdropFrom(savedHome) -> {
                            current.copy(
                                separateScreenLayouts = true,
                                backdropPreset = savedHome.backdropPreset,
                                customPhotoPath = savedHome.customPhotoPath,
                                backgroundTransform = savedHome.backgroundTransform,
                                scrimAlpha = savedHome.scrimAlpha,
                                countTransform = savedHome.countTransform,
                                eventTransform = savedHome.eventTransform,
                                lockBackdropPreset = homeDraft.backdropPreset,
                                lockCustomPhotoPath = homeDraft.customPhotoPath,
                                lockBackgroundTransform = homeDraft.backgroundTransform,
                                lockScrimAlpha = homeDraft.scrimAlpha,
                                lockCountTransform = homeDraft.countTransform,
                                lockEventTransform = homeDraft.eventTransform
                            )
                        }
                        else -> {
                            // Seed Lock backdrop from current Home backdrop when splitting for the first time
                            current.copy(
                                separateScreenLayouts = true,
                                lockBackdropPreset = current.backdropPreset,
                                lockCustomPhotoPath = current.customPhotoPath,
                                lockBackgroundTransform = current.backgroundTransform,
                                lockScrimAlpha = current.scrimAlpha
                            )
                        }
                    }
                }
                !separate && current.separateScreenLayouts -> {
                    // Preserve whichever screen the user is currently viewing when returning to Same mode
                    val activeSnapshot = current.snapshotFor(state.editingScreen)
                    current.copy(
                        separateScreenLayouts = false,
                        backdropPreset = activeSnapshot.backdropPreset,
                        customPhotoPath = activeSnapshot.customPhotoPath,
                        backgroundTransform = activeSnapshot.backgroundTransform,
                        scrimAlpha = activeSnapshot.scrimAlpha,
                        countTransform = activeSnapshot.countTransform,
                        eventTransform = activeSnapshot.eventTransform
                    )
                }
                else -> current.copy(separateScreenLayouts = separate)
            }
            schedulePersist(updated)
            state.copy(
                config = updated,
                editingScreen = targetScreen,
                showLockClockOverlay = if (separate) targetScreen == PlacementScreen.LOCK else state.showLockClockOverlay
            )
        }
    }

    fun onGestureStart(targetLayer: EditableLayer) {
        _uiState.update { state ->
            val effectiveLayer = when {
                targetLayer == EditableLayer.BACKGROUND -> EditableLayer.BACKGROUND
                state.config.linkElements -> EditableLayer.LINKED
                else -> targetLayer
            }
            state.copy(selectedLayer = effectiveLayer, isCleanPreview = false)
        }
    }

    fun onTransformGesture(
        targetLayer: EditableLayer,
        dxFraction: Float,
        dyFraction: Float,
        zoomFactor: Float,
        rotationDeltaDeg: Float
    ) {
        _uiState.update { state ->
            val effectiveLayer = when {
                targetLayer == EditableLayer.BACKGROUND -> EditableLayer.BACKGROUND
                state.config.linkElements -> EditableLayer.LINKED
                else -> targetLayer
            }
            val isEditingLock = state.config.separateScreenLayouts && state.editingScreen == PlacementScreen.LOCK
            val currentCount = state.config.countTransformFor(state.editingScreen)
            val currentEvent = state.config.eventTransformFor(state.editingScreen)
            var snapX = false
            var snapY = false

            fun applyDelta(t: ElementTransform): ElementTransform {
                var newX = (t.xFraction + dxFraction).coerceIn(0.08f, 0.92f)
                var newY = (t.yFraction + dyFraction).coerceIn(0.08f, 0.92f)
                if (abs(newX - 0.5f) < 0.015f) {
                    newX = 0.5f
                    snapX = true
                }
                if (abs(newY - 0.5f) < 0.015f) {
                    newY = 0.5f
                    snapY = true
                }
                var newRot = (t.rotationDeg + rotationDeltaDeg).coerceIn(-45f, 45f)
                if (abs(newRot) < 2.2f && abs(rotationDeltaDeg) > 0.01f) {
                    newRot = 0f
                }
                val newScale = (t.scale * zoomFactor).coerceIn(0.45f, 2.8f)
                return ElementTransform(
                    xFraction = newX,
                    yFraction = newY,
                    scale = newScale,
                    rotationDeg = newRot
                )
            }

            fun withTransforms(newCount: ElementTransform, newEvent: ElementTransform): WallpaperConfig =
                if (isEditingLock) {
                    state.config.copy(lockCountTransform = newCount, lockEventTransform = newEvent)
                } else {
                    state.config.copy(countTransform = newCount, eventTransform = newEvent)
                }

            val updatedConfig = when (effectiveLayer) {
                EditableLayer.BACKGROUND -> {
                    val bg = state.config.backgroundTransformFor(state.editingScreen).clamped()
                    val newScale = (bg.scale * zoomFactor).coerceIn(
                        BackgroundTransform.MIN_SCALE,
                        BackgroundTransform.MAX_SCALE
                    )
                    var newOffX = bg.offsetXFraction + dxFraction
                    var newOffY = bg.offsetYFraction + dyFraction
                    if (abs(newOffX) < 0.014f && abs(dxFraction) > 0.0005f) {
                        newOffX = 0f
                        snapX = true
                    }
                    if (abs(newOffY) < 0.014f && abs(dyFraction) > 0.0005f) {
                        newOffY = 0f
                        snapY = true
                    }
                    val nextBg = BackgroundTransform(
                        scale = newScale,
                        offsetXFraction = newOffX,
                        offsetYFraction = newOffY
                    ).clamped()
                    if (isEditingLock) {
                        state.config.copy(lockBackgroundTransform = nextBg)
                    } else {
                        state.config.copy(backgroundTransform = nextBg)
                    }
                }

                EditableLayer.COUNT -> withTransforms(applyDelta(currentCount), currentEvent)
                EditableLayer.EVENT -> withTransforms(currentCount, applyDelta(currentEvent))
                EditableLayer.LINKED -> {
                    val c = currentCount
                    val e = currentEvent
                    val midX = (c.xFraction + e.xFraction) / 2f
                    val midY = (c.yFraction + e.yFraction) / 2f
                    var nextMidX = (midX + dxFraction).coerceIn(0.12f, 0.88f)
                    var nextMidY = (midY + dyFraction).coerceIn(0.12f, 0.88f)
                    if (abs(nextMidX - 0.5f) < 0.015f) {
                        nextMidX = 0.5f
                        snapX = true
                    }
                    if (abs(nextMidY - 0.5f) < 0.015f) {
                        nextMidY = 0.5f
                        snapY = true
                    }
                    val appliedDx = nextMidX - midX
                    val appliedDy = nextMidY - midY

                    val nextCountY = nextMidY + (c.yFraction - midY) * zoomFactor.coerceIn(0.92f, 1.08f)
                    val nextEventY = nextMidY + (e.yFraction - midY) * zoomFactor.coerceIn(0.92f, 1.08f)

                    val nextRot = (c.rotationDeg + rotationDeltaDeg).let {
                        if (abs(it) < 2.2f && abs(rotationDeltaDeg) > 0.01f) 0f else it.coerceIn(-45f, 45f)
                    }

                    withTransforms(
                        newCount = ElementTransform(
                            xFraction = (c.xFraction + appliedDx).coerceIn(0.08f, 0.92f),
                            yFraction = nextCountY.coerceIn(0.08f, 0.92f),
                            scale = (c.scale * zoomFactor).coerceIn(0.45f, 2.8f),
                            rotationDeg = nextRot
                        ),
                        newEvent = ElementTransform(
                            xFraction = (e.xFraction + appliedDx).coerceIn(0.08f, 0.92f),
                            yFraction = nextEventY.coerceIn(0.08f, 0.92f),
                            scale = (e.scale * zoomFactor).coerceIn(0.45f, 2.8f),
                            rotationDeg = nextRot
                        )
                    )
                }
            }
            schedulePersist(updatedConfig)
            state.copy(
                config = updatedConfig,
                selectedLayer = effectiveLayer,
                isSnappedCenterX = snapX,
                isSnappedCenterY = snapY
            )
        }
    }

    fun onGestureEnd() {
        _uiState.update { it.copy(isSnappedCenterX = false, isSnappedCenterY = false) }
    }

    fun setBackgroundScale(scale: Float) {
        val editingLock = isEditingLock()
        updateConfig { current ->
            if (editingLock) {
                current.copy(
                    lockBackgroundTransform = current.lockBackgroundTransform.copy(scale = scale).clamped()
                )
            } else {
                current.copy(
                    backgroundTransform = current.backgroundTransform.copy(scale = scale).clamped()
                )
            }
        }
    }

    fun adjustBackgroundZoomBy(delta: Float) {
        val editingLock = isEditingLock()
        updateConfig { current ->
            if (editingLock) {
                val next = (current.lockBackgroundTransform.scale + delta)
                    .coerceIn(BackgroundTransform.MIN_SCALE, BackgroundTransform.MAX_SCALE)
                current.copy(
                    lockBackgroundTransform = current.lockBackgroundTransform.copy(scale = next).clamped()
                )
            } else {
                val next = (current.backgroundTransform.scale + delta)
                    .coerceIn(BackgroundTransform.MIN_SCALE, BackgroundTransform.MAX_SCALE)
                current.copy(
                    backgroundTransform = current.backgroundTransform.copy(scale = next).clamped()
                )
            }
        }
    }

    fun resetBackgroundTransform() {
        val editingLock = isEditingLock()
        updateConfig { current ->
            if (editingLock) {
                current.copy(lockBackgroundTransform = BackgroundTransform())
            } else {
                current.copy(backgroundTransform = BackgroundTransform())
            }
        }
        showMessage(appContext.getString(R.string.msg_backdrop_reset))
    }

    fun setActiveScale(scale: Float) {
        if (_uiState.value.selectedLayer == EditableLayer.BACKGROUND) {
            setBackgroundScale(scale)
            return
        }
        val clamped = scale.coerceIn(0.45f, 2.8f)
        _uiState.update { state ->
            val isEditingLock = state.config.separateScreenLayouts && state.editingScreen == PlacementScreen.LOCK
            val curCount = state.config.countTransformFor(state.editingScreen)
            val curEvent = state.config.eventTransformFor(state.editingScreen)
            val (nextCount, nextEvent) = when (state.selectedLayer) {
                EditableLayer.COUNT -> curCount.copy(scale = clamped) to curEvent
                EditableLayer.EVENT -> curCount to curEvent.copy(scale = clamped)
                EditableLayer.LINKED -> curCount.copy(scale = clamped) to curEvent.copy(scale = clamped)
                EditableLayer.BACKGROUND -> curCount to curEvent
            }
            val updated = if (isEditingLock) {
                state.config.copy(lockCountTransform = nextCount, lockEventTransform = nextEvent)
            } else {
                state.config.copy(countTransform = nextCount, eventTransform = nextEvent)
            }
            schedulePersist(updated)
            state.copy(config = updated)
        }
    }

    fun requestResetLayout() {
        _uiState.update { it.copy(pendingConfirmation = PendingConfirmation.ResetTextLayout) }
    }

    fun resetLayout() {
        val state = _uiState.value
        val isEditingLock = state.config.separateScreenLayouts && state.editingScreen == PlacementScreen.LOCK
        updateConfig {
            if (isEditingLock) {
                it.copy(
                    lockCountTransform = ElementTransform(0.5f, 0.54f, 1.0f, 0f),
                    lockEventTransform = ElementTransform(0.5f, 0.65f, 1.0f, 0f)
                )
            } else {
                it.copy(
                    countTransform = ElementTransform(0.5f, 0.38f, 1.0f, 0f),
                    eventTransform = ElementTransform(0.5f, 0.49f, 1.0f, 0f)
                )
            }
        }
        showMessage(appContext.getString(R.string.msg_layout_reset))
    }

    // --- Event fields (synced to DataStore + active Room record only when linked) ---

    fun updateEventTitle(title: String) {
        updateEventConfig { it.copy(eventTitle = title.take(64)) }
    }

    fun updatePhrasePrefix(prefix: String) {
        updateEventConfig { it.copy(phrasePrefix = prefix.take(24)) }
    }

    fun updateCountDirection(direction: CountDirection) {
        updateEventConfig { current ->
            val smartPrefix = when {
                direction == CountDirection.COUNT_UP_FROM && current.phrasePrefix in setOf("to", "until", "before", "") -> "since"
                direction == CountDirection.COUNTDOWN_TO && current.phrasePrefix in setOf("since", "after", "") -> "to"
                else -> current.phrasePrefix
            }
            current.copy(countDirection = direction, phrasePrefix = smartPrefix)
        }
    }

    fun openDatePicker(picker: ActiveDatePicker) {
        _uiState.update { it.copy(activeDatePicker = picker) }
    }

    fun dismissDatePicker() {
        _uiState.update { it.copy(activeDatePicker = ActiveDatePicker.NONE) }
    }

    fun onDatePicked(utcMillis: Long) {
        val epochDay = EpochDayUtil.utcMillisToEpochDay(utcMillis)
        val picker = _uiState.value.activeDatePicker
        updateEventConfig { config ->
            when (picker) {
                ActiveDatePicker.COUNT_FROM -> config.copy(countFromEpochDay = epochDay)
                ActiveDatePicker.TARGET -> config.copy(targetEpochDay = epochDay)
                ActiveDatePicker.NONE -> config
            }
        }
        dismissDatePicker()
    }

    fun setShowDateSubtitle(show: Boolean) = updateEventConfig { it.copy(showDateSubtitle = show) }

    fun setShowProgressBar(show: Boolean) = updateEventConfig { it.copy(showProgressBar = show) }

    // --- Room Saved Events CRUD ---

    fun saveCurrentEvent() {
        viewModelScope.launch {
            roomSyncJob?.cancel()
            val state = _uiState.value
            val existingId = state.activeEventId ?: 0L
            val savedId = eventRepository.saveEvent(
                CountdownEventEntity.fromConfig(state.config, existingId = existingId)
            )
            repository.setActiveEventId(savedId)
            _uiState.update { it.copy(activeEventId = savedId) }
            showMessage(appContext.getString(R.string.msg_event_saved))
        }
    }

    fun requestStartNewEvent() {
        val state = _uiState.value
        if (state.config.eventTitle.isNotBlank() || state.activeEventId != null) {
            _uiState.update { it.copy(pendingConfirmation = PendingConfirmation.StartNewEvent) }
        } else {
            startNewEvent()
        }
    }

    fun startNewEvent() {
        viewModelScope.launch {
            roomSyncJob?.cancel()
            val today = EpochDayUtil.todayEpochDay()
            val freshConfig = _uiState.value.config.copy(
                eventTitle = "",
                phrasePrefix = "to",
                countDirection = CountDirection.COUNTDOWN_TO,
                countFromEpochDay = today,
                targetEpochDay = today + 30L
            )
            repository.setActiveEventId(null)
            schedulePersist(freshConfig)
            _uiState.update {
                it.copy(
                    config = freshConfig,
                    activeEventId = null,
                    todayEpochDay = today
                )
            }
            showMessage(appContext.getString(R.string.msg_new_event_started))
        }
    }

    fun selectSavedEvent(entity: CountdownEventEntity) {
        viewModelScope.launch {
            roomSyncJob?.cancel()
            val updated = _uiState.value.config.copy(
                eventTitle = entity.title,
                phrasePrefix = entity.phrasePrefix,
                countDirection = entity.countDirection(),
                countFromEpochDay = entity.countFromEpochDay,
                targetEpochDay = entity.targetEpochDay,
                showDateSubtitle = entity.showDateSubtitle,
                showProgressBar = entity.showProgressBar
            )
            repository.setActiveEventId(entity.id)
            schedulePersist(updated)
            _uiState.update {
                it.copy(
                    config = updated,
                    activeEventId = entity.id
                )
            }
        }
    }

    fun requestDeleteSavedEvent(eventId: Long) {
        val title = _uiState.value.savedEvents.firstOrNull { it.id == eventId }?.title.orEmpty()
        _uiState.update {
            it.copy(pendingConfirmation = PendingConfirmation.DeleteSavedEvent(eventId, title))
        }
    }

    fun deleteSavedEvent(eventId: Long) {
        viewModelScope.launch {
            // Cancel any pending debounced Room write so it cannot resurrect the deleted event
            roomSyncJob?.cancel()
            eventRepository.deleteEventById(eventId)
            if (_uiState.value.activeEventId == eventId) {
                repository.setActiveEventId(null)
                _uiState.update { it.copy(activeEventId = null) }
            }
            showMessage(appContext.getString(R.string.msg_event_deleted))
        }
    }

    // --- Photo & Style ---

    fun selectBackdropPreset(preset: BackdropPreset) {
        val editingLock = isEditingLock()
        updateConfig { current ->
            if (editingLock) {
                val nextTransform = if (current.lockBackdropPreset != preset) {
                    BackgroundTransform()
                } else {
                    current.lockBackgroundTransform
                }
                current.copy(lockBackdropPreset = preset, lockBackgroundTransform = nextTransform)
            } else {
                val nextTransform = if (current.backdropPreset != preset) {
                    BackgroundTransform()
                } else {
                    current.backgroundTransform
                }
                current.copy(backdropPreset = preset, backgroundTransform = nextTransform)
            }
        }
    }

    fun updateScrimAlpha(alpha: Float) {
        val clamped = alpha.coerceIn(0f, 0.75f)
        val editingLock = isEditingLock()
        updateConfig { current ->
            if (editingLock) {
                current.copy(lockScrimAlpha = clamped)
            } else {
                current.copy(scrimAlpha = clamped)
            }
        }
    }

    fun onCustomPhotoSelected(uri: Uri) {
        viewModelScope.launch {
            val startState = _uiState.value
            val editingLock = isEditingLock(startState)
            val cfg = startState.config
            val protectedPaths = setOfNotNull(
                cfg.customPhotoPath,
                cfg.lockCustomPhotoPath,
                appliedHomeSnapshot?.customPhotoPath,
                appliedLockSnapshot?.customPhotoPath
            )

            _uiState.update { it.copy(isImportingPhoto = true) }
            val result = repository.persistPickedPhoto(uri, protectedPaths = protectedPaths)
            result.onSuccess { path ->
                updateConfig { current ->
                    if (editingLock) {
                        current.copy(
                            lockBackdropPreset = BackdropPreset.CUSTOM,
                            lockCustomPhotoPath = path,
                            lockBackgroundTransform = BackgroundTransform()
                        )
                    } else {
                        current.copy(
                            backdropPreset = BackdropPreset.CUSTOM,
                            customPhotoPath = path,
                            backgroundTransform = BackgroundTransform()
                        )
                    }
                }
                showMessage(appContext.getString(R.string.msg_photo_loaded))
            }.onFailure {
                showMessage(appContext.getString(R.string.msg_photo_error))
            }
            _uiState.update { it.copy(isImportingPhoto = false) }
        }
    }

    fun selectFont(font: WallpaperFont) = updateConfig { it.copy(font = font) }

    fun selectDesignStyle(style: DesignStyle) {
        updateConfig {
            it.copy(
                designStyle = style,
                showProgressBar = if (style == DesignStyle.PROGRESS_CARD) true else it.showProgressBar
            )
        }
    }

    fun selectTextColor(argb: Long) = updateConfig { it.copy(textColorArgb = argb) }

    fun selectTextAlign(align: TextAlignOption) = updateConfig { it.copy(textAlign = align) }

    fun setDropShadow(enabled: Boolean) = updateConfig { it.copy(hasDropShadow = enabled) }

    fun setUppercase(enabled: Boolean) = updateConfig { it.copy(isUppercase = enabled) }

    fun selectWallpaperTarget(target: WallpaperTarget) = updateConfig { it.copy(wallpaperTarget = target) }

    // --- Pause / Resume Wallpaper Automation ---

    fun requestTogglePauseWallpaperUpdates() {
        val currentlyPaused = !_uiState.value.config.dailyAutoUpdate
        requestSetWallpaperUpdatesPaused(paused = !currentlyPaused)
    }

    fun requestSetDailyAutoUpdate(enabled: Boolean) {
        requestSetWallpaperUpdatesPaused(paused = !enabled)
    }

    fun requestSetWallpaperUpdatesPaused(paused: Boolean) {
        val currentlyPaused = !_uiState.value.config.dailyAutoUpdate
        if (paused == currentlyPaused) return
        val confirmation = if (paused) {
            PendingConfirmation.PauseAutomation
        } else {
            PendingConfirmation.ResumeAutomation
        }
        _uiState.update { it.copy(pendingConfirmation = confirmation) }
    }

    fun togglePauseWallpaperUpdates() {
        val currentlyPaused = !_uiState.value.config.dailyAutoUpdate
        setWallpaperUpdatesPaused(!currentlyPaused)
    }

    fun setDailyAutoUpdate(enabled: Boolean) {
        setWallpaperUpdatesPaused(!enabled)
    }

    /**
     * Pauses or resumes automatic wallpaper changes.
     * When resumed at a later date, immediately recalculates remaining days for today
     * and applies the updated wallpaper right away.
     */
    fun setWallpaperUpdatesPaused(paused: Boolean) {
        viewModelScope.launch {
            val today = EpochDayUtil.todayEpochDay()
            val updatedConfig = _uiState.value.config.copy(dailyAutoUpdate = !paused)
            _uiState.update {
                it.copy(
                    config = updatedConfig,
                    todayEpochDay = today,
                    nextMidnightIn = EpochDayUtil.formatTimeUntilMidnight()
                )
            }
            persistJob?.cancel()
            repository.saveConfig(updatedConfig)

            if (paused) {
                MidnightScheduler.cancelMidnightUpdate(appContext)
                showMessage(appContext.getString(R.string.msg_wallpaper_paused))
            } else {
                MidnightScheduler.scheduleNextMidnight(appContext)
                if (_uiState.value.isApplyingWallpaper) return@launch

                _uiState.update { it.copy(isApplyingWallpaper = true) }
                val computed = EpochDayUtil.compute(updatedConfig, todayEpochDay = today)
                val result = WallpaperRenderer.applyWallpaper(appContext, updatedConfig)
                result.onSuccess { appliedTs ->
                    _uiState.update {
                        it.copy(
                            config = it.config.copy(
                                lastAppliedTimestampMs = appliedTs,
                                lastAppliedEpochDay = today
                            )
                        )
                    }
                    showMessage(
                        appContext.getString(
                            R.string.msg_wallpaper_resumed_applied,
                            computed.primaryCountText
                        )
                    )
                }.onFailure {
                    showMessage(appContext.getString(R.string.msg_wallpaper_resumed_scheduled))
                }
                _uiState.update { it.copy(isApplyingWallpaper = false) }
            }
        }
    }

    fun requestApplyWallpaperForTarget(target: WallpaperTarget) {
        if (_uiState.value.isApplyingWallpaper) return
        _uiState.update {
            it.copy(
                showApplyTargetSheet = false,
                pendingConfirmation = PendingConfirmation.ApplyWallpaperNow(target = target)
            )
        }
    }

    fun applyWallpaperForTarget(target: WallpaperTarget) {
        _uiState.update { state ->
            state.copy(
                showApplyTargetSheet = false,
                config = state.config.copy(wallpaperTarget = target)
            )
        }
        applyWallpaperNow(promoteMidnightToBothIfSeparated = true)
    }

    fun requestApplyWallpaperNow() {
        if (_uiState.value.isApplyingWallpaper) return
        _uiState.update { it.copy(pendingConfirmation = PendingConfirmation.ApplyWallpaperNow()) }
    }

    fun applyWallpaperNow(promoteMidnightToBothIfSeparated: Boolean = false) {
        val currentState = _uiState.value
        val baseConfig = currentState.config
        if (currentState.isApplyingWallpaper) return

        // If the user previously applied a different wallpaper independently to one screen
        // and is now applying a new wallpaper to the opposite screen while still in "Same" mode,
        // automatically preserve both screens independently instead of overwriting the other screen's photo.
        val (resolvedConfig, resolvedEditingScreen) = resolveConfigForIndependentApply(
            config = baseConfig,
            currentEditingScreen = currentState.editingScreen
        )
        val appliedTarget = resolvedConfig.wallpaperTarget

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isApplyingWallpaper = true,
                    showApplyTargetSheet = false,
                    config = resolvedConfig,
                    editingScreen = resolvedEditingScreen
                )
            }
            persistJob?.cancel()
            repository.saveConfig(resolvedConfig)

            // Sync to Room only if editing an existing saved event — never resurrect deleted events
            currentState.activeEventId?.let { existingId ->
                eventRepository.saveEvent(
                    CountdownEventEntity.fromConfig(resolvedConfig, existingId = existingId)
                )
            }

            val today = EpochDayUtil.todayEpochDay()
            val result = WallpaperRenderer.applyWallpaper(appContext, resolvedConfig)
            result.onSuccess { appliedTs ->
                // Record the exact applied appearance snapshot for each updated screen
                if (appliedTarget == WallpaperTarget.HOME ||
                    appliedTarget == WallpaperTarget.BOTH
                ) {
                    val homeSnap = resolvedConfig.snapshotFor(PlacementScreen.HOME)
                    appliedHomeSnapshot = homeSnap
                    repository.saveAppliedSnapshot(PlacementScreen.HOME, homeSnap)
                }
                if (appliedTarget == WallpaperTarget.LOCK ||
                    appliedTarget == WallpaperTarget.BOTH
                ) {
                    val lockSnap = resolvedConfig.snapshotFor(PlacementScreen.LOCK)
                    appliedLockSnapshot = lockSnap
                    repository.saveAppliedSnapshot(PlacementScreen.LOCK, lockSnap)
                }

                // When both Home and Lock have been independently applied, ensure daily 12:00 AM
                // auto-updates refresh BOTH screens with their own independent photos & layouts.
                val finalMidnightTarget = if (
                    promoteMidnightToBothIfSeparated &&
                    appliedHomeSnapshot != null &&
                    appliedLockSnapshot != null
                ) {
                    WallpaperTarget.BOTH
                } else {
                    appliedTarget
                }

                val finalizedConfig = resolvedConfig.copy(
                    wallpaperTarget = finalMidnightTarget,
                    lastAppliedTimestampMs = appliedTs,
                    lastAppliedEpochDay = today
                )
                if (finalMidnightTarget != appliedTarget) {
                    repository.saveConfig(finalizedConfig)
                }

                if (finalizedConfig.dailyAutoUpdate) {
                    MidnightScheduler.scheduleNextMidnight(appContext)
                }
                _uiState.update {
                    it.copy(
                        todayEpochDay = today,
                        config = it.config.copy(
                            wallpaperTarget = finalMidnightTarget,
                            lastAppliedTimestampMs = appliedTs,
                            lastAppliedEpochDay = today
                        )
                    )
                }
                val msgRes = when (appliedTarget) {
                    WallpaperTarget.HOME -> R.string.msg_wallpaper_applied_home
                    WallpaperTarget.LOCK -> R.string.msg_wallpaper_applied_lock
                    WallpaperTarget.BOTH -> R.string.msg_wallpaper_applied_both
                }
                showMessage(appContext.getString(msgRes))
            }.onFailure {
                showMessage(appContext.getString(R.string.msg_wallpaper_error))
            }
            _uiState.update { it.copy(isApplyingWallpaper = false) }
        }
    }

    private fun resolveConfigForIndependentApply(
        config: WallpaperConfig,
        currentEditingScreen: PlacementScreen
    ): Pair<WallpaperConfig, PlacementScreen> {
        if (config.separateScreenLayouts) {
            return config to currentEditingScreen
        }
        val currentDraft = config.snapshotFor(PlacementScreen.HOME)
        val savedHome = appliedHomeSnapshot
        val savedLock = appliedLockSnapshot

        return when (config.wallpaperTarget) {
            WallpaperTarget.LOCK -> {
                if (savedHome != null && currentDraft != savedHome) {
                    config.copy(
                        separateScreenLayouts = true,
                        backdropPreset = savedHome.backdropPreset,
                        customPhotoPath = savedHome.customPhotoPath,
                        backgroundTransform = savedHome.backgroundTransform,
                        scrimAlpha = savedHome.scrimAlpha,
                        countTransform = savedHome.countTransform,
                        eventTransform = savedHome.eventTransform,
                        lockBackdropPreset = currentDraft.backdropPreset,
                        lockCustomPhotoPath = currentDraft.customPhotoPath,
                        lockBackgroundTransform = currentDraft.backgroundTransform,
                        lockScrimAlpha = currentDraft.scrimAlpha,
                        lockCountTransform = currentDraft.countTransform,
                        lockEventTransform = currentDraft.eventTransform
                    ) to PlacementScreen.LOCK
                } else {
                    config to currentEditingScreen
                }
            }

            WallpaperTarget.HOME -> {
                if (savedLock != null && currentDraft != savedLock) {
                    config.copy(
                        separateScreenLayouts = true,
                        backdropPreset = currentDraft.backdropPreset,
                        customPhotoPath = currentDraft.customPhotoPath,
                        backgroundTransform = currentDraft.backgroundTransform,
                        scrimAlpha = currentDraft.scrimAlpha,
                        countTransform = currentDraft.countTransform,
                        eventTransform = currentDraft.eventTransform,
                        lockBackdropPreset = savedLock.backdropPreset,
                        lockCustomPhotoPath = savedLock.customPhotoPath,
                        lockBackgroundTransform = savedLock.backgroundTransform,
                        lockScrimAlpha = savedLock.scrimAlpha,
                        lockCountTransform = savedLock.countTransform,
                        lockEventTransform = savedLock.eventTransform
                    ) to PlacementScreen.HOME
                } else {
                    config to currentEditingScreen
                }
            }

            WallpaperTarget.BOTH -> config to currentEditingScreen
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun updateConfig(transform: (WallpaperConfig) -> WallpaperConfig) {
        _uiState.update { state ->
            val updated = transform(state.config)
            schedulePersist(updated)
            state.copy(config = updated)
        }
    }

    private fun updateEventConfig(transform: (WallpaperConfig) -> WallpaperConfig) {
        _uiState.update { state ->
            val updated = transform(state.config)
            schedulePersist(updated)
            state.activeEventId?.let { id ->
                scheduleRoomEventSync(id, updated)
            }
            state.copy(config = updated)
        }
    }

    private fun schedulePersist(config: WallpaperConfig) {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(180L)
            repository.saveConfig(config)
        }
    }

    private fun scheduleRoomEventSync(eventId: Long, config: WallpaperConfig) {
        roomSyncJob?.cancel()
        roomSyncJob = viewModelScope.launch {
            delay(250L)
            if (_uiState.value.activeEventId == eventId) {
                eventRepository.saveEvent(CountdownEventEntity.fromConfig(config, existingId = eventId))
            }
        }
    }

    private fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }
}
