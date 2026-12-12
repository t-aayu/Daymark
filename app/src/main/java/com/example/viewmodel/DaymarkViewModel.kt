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
import com.example.model.TextAlignOption
import com.example.model.ThemeMode
import com.example.model.WallpaperConfig
import com.example.model.WallpaperFont
import com.example.model.WallpaperTarget
import com.example.model.WallpaperTemplate
import com.example.render.WallpaperRenderer
import com.example.scheduler.MidnightScheduler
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

            val today = EpochDayUtil.todayEpochDay()
            _uiState.update {
                it.copy(
                    config = syncedConfig,
                    activeEventId = resolvedEventId,
                    todayEpochDay = today,
                    isLoaded = true,
                    selectedLayer = if (syncedConfig.linkElements) EditableLayer.LINKED else EditableLayer.COUNT
                )
            }

            if (syncedConfig.dailyAutoUpdate) {
                MidnightScheduler.scheduleNextMidnight(appContext)
                if (syncedConfig.lastAppliedEpochDay in 0 until today) {
                    WallpaperRenderer.applyWallpaper(appContext, syncedConfig)
                }
            }
        }

        // Keep live HH:MM:SS midnight countdown & current calendar day ticking every second
        viewModelScope.launch {
            while (true) {
                val snapshot = EpochDayUtil.currentMidnightSnapshot()
                val today = EpochDayUtil.todayEpochDay()
                _uiState.update {
                    it.copy(
                        todayEpochDay = today,
                        midnightClock = snapshot,
                        nextMidnightIn = snapshot.shortRemainingLabel
                    )
                }
                delay(1_000L)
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
        updateConfig { current ->
            current.copy(
                backdropPreset = template.backdropPreset,
                backgroundTransform = BackgroundTransform(),
                designStyle = template.designStyle,
                font = template.font,
                textColorArgb = template.textColorArgb,
                scrimAlpha = template.scrimAlpha,
                isUppercase = template.isUppercase,
                showProgressBar = template.showProgressBar,
                showDateSubtitle = template.showDateSubtitle
            )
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
            val updated = state.config.copy(separateScreenLayouts = separate)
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
                    val bg = state.config.backgroundTransform.clamped()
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
                    state.config.copy(
                        backgroundTransform = BackgroundTransform(
                            scale = newScale,
                            offsetXFraction = newOffX,
                            offsetYFraction = newOffY
                        ).clamped()
                    )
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
        updateConfig { current ->
            current.copy(
                backgroundTransform = current.backgroundTransform.copy(scale = scale).clamped()
            )
        }
    }

    fun adjustBackgroundZoomBy(delta: Float) {
        updateConfig { current ->
            val next = (current.backgroundTransform.scale + delta)
                .coerceIn(BackgroundTransform.MIN_SCALE, BackgroundTransform.MAX_SCALE)
            current.copy(
                backgroundTransform = current.backgroundTransform.copy(scale = next).clamped()
            )
        }
    }

    fun resetBackgroundTransform() {
        updateConfig { it.copy(backgroundTransform = BackgroundTransform()) }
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
        updateConfig { current ->
            val nextTransform = if (current.backdropPreset != preset) {
                BackgroundTransform()
            } else {
                current.backgroundTransform
            }
            current.copy(backdropPreset = preset, backgroundTransform = nextTransform)
        }
    }

    fun updateScrimAlpha(alpha: Float) {
        updateConfig { it.copy(scrimAlpha = alpha.coerceIn(0f, 0.75f)) }
    }

    fun onCustomPhotoSelected(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingPhoto = true) }
            val result = repository.persistPickedPhoto(uri)
            result.onSuccess { path ->
                updateConfig {
                    it.copy(
                        backdropPreset = BackdropPreset.CUSTOM,
                        customPhotoPath = path,
                        backgroundTransform = BackgroundTransform()
                    )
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
        applyWallpaperNow()
    }

    fun requestApplyWallpaperNow() {
        if (_uiState.value.isApplyingWallpaper) return
        _uiState.update { it.copy(pendingConfirmation = PendingConfirmation.ApplyWallpaperNow()) }
    }

    fun applyWallpaperNow() {
        val currentState = _uiState.value
        val currentConfig = currentState.config
        if (currentState.isApplyingWallpaper) return

        viewModelScope.launch {
            _uiState.update { it.copy(isApplyingWallpaper = true, showApplyTargetSheet = false) }
            persistJob?.cancel()
            repository.saveConfig(currentConfig)

            // Sync to Room only if editing an existing saved event — never resurrect deleted events
            currentState.activeEventId?.let { existingId ->
                eventRepository.saveEvent(
                    CountdownEventEntity.fromConfig(currentConfig, existingId = existingId)
                )
            }

            val today = EpochDayUtil.todayEpochDay()
            val result = WallpaperRenderer.applyWallpaper(appContext, currentConfig)
            result.onSuccess { appliedTs ->
                if (currentConfig.dailyAutoUpdate) {
                    MidnightScheduler.scheduleNextMidnight(appContext)
                }
                _uiState.update {
                    it.copy(
                        todayEpochDay = today,
                        config = it.config.copy(
                            lastAppliedTimestampMs = appliedTs,
                            lastAppliedEpochDay = today
                        )
                    )
                }
                val msgRes = when (currentConfig.wallpaperTarget) {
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
