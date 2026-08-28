package com.pixeldesk.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pixeldesk.brightness.BrightnessController
import com.pixeldesk.calendar.CalendarEvent
import com.pixeldesk.calendar.CalendarRepository
import com.pixeldesk.config.AppConfig
import com.pixeldesk.idle.IdleController
import com.pixeldesk.settings.NightMode
import com.pixeldesk.settings.UserPreferences
import com.pixeldesk.settings.UserSettings
import com.pixeldesk.state.DeviceState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class PixelDeskUiState(
    val deviceState: DeviceState = DeviceState.ATIVO,
    val brightnessPercent: Int = (AppConfig.DEFAULT_ACTIVE_BRIGHTNESS * 100).toInt(),
    val settings: UserSettings = UserSettings(),
    val isNightTimeNow: Boolean = false,
    val calendarEvents: List<CalendarEvent> = emptyList()
)

class PixelDeskViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = UserPreferences(application)
    private val calendarRepository = CalendarRepository(application)
    private val idleController = IdleController(viewModelScope, AppConfig.DEFAULT_REST_AFTER_MS)
    private var brightnessController: BrightnessController? = null
    private var lastBrightnessValue = AppConfig.DEFAULT_ACTIVE_BRIGHTNESS
    private val _uiState = MutableStateFlow(PixelDeskUiState())
    val uiState: StateFlow<PixelDeskUiState> = _uiState

    init {
        viewModelScope.launch {
            combine(idleController.state, preferences.settings) { deviceState, settings -> deviceState to settings }
                .collect { (deviceState, settings) ->
                    idleController.updateRestAfterMs(settings.restAfterMs)
                    val isNight = settings.nightModeEnabled && NightMode.isNightTime()
                    val brightnessValue = effectiveBrightness(deviceState, settings, isNight)
                    lastBrightnessValue = brightnessValue
                    brightnessController?.setBrightness(brightnessValue)
                    _uiState.value = PixelDeskUiState(deviceState, (brightnessValue * 100).toInt(), settings, isNight)
                }
        }
    }

    fun attachWindow(controller: BrightnessController) {
        brightnessController = controller
        controller.setBrightness(lastBrightnessValue)
    }

    fun onInteraction() = idleController.onInteraction()
    fun hasCalendarPermission(): Boolean = calendarRepository.hasPermission()

    fun refreshCalendar() = viewModelScope.launch {
        val events = calendarRepository.getTodayEvents()
        _uiState.value = _uiState.value.copy(calendarEvents = events)
    }

    fun setActiveBrightness(value: Float) = viewModelScope.launch { preferences.setActiveBrightness(value) }
    fun setRestBrightness(value: Float) = viewModelScope.launch { preferences.setRestBrightness(value) }
    fun setRestAfterMs(value: Long) = viewModelScope.launch { preferences.setRestAfterMs(value) }
    fun setNightModeEnabled(value: Boolean) = viewModelScope.launch { preferences.setNightModeEnabled(value) }

    override fun onCleared() {
        idleController.stop()
        super.onCleared()
    }

    private fun effectiveBrightness(deviceState: DeviceState, settings: UserSettings, isNight: Boolean): Float {
        val base = if (deviceState == DeviceState.ATIVO) settings.activeBrightness else settings.restBrightness
        val factor = if (!isNight) 1f else if (deviceState == DeviceState.ATIVO) NightMode.NIGHT_ACTIVE_FACTOR else NightMode.NIGHT_REST_FACTOR
        return (base * factor).coerceIn(0.01f, 1f)
    }
}
