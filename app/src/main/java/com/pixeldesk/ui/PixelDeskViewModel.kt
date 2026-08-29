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
import com.pixeldesk.weather.WeatherOutcome
import com.pixeldesk.weather.WeatherRepository
import com.pixeldesk.weather.WeatherUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado pronto para a UI consumir — já com o brilho efetivo calculado. */
data class PixelDeskUiState(
    val deviceState: DeviceState = DeviceState.ATIVO,
    val brightnessPercent: Int = (AppConfig.DEFAULT_ACTIVE_BRIGHTNESS * 100).toInt(),
    val settings: UserSettings = UserSettings(),
    val isNightTimeNow: Boolean = false,
    // Novidades da 0.3:
    val todayEvents: List<CalendarEvent> = emptyList(),
    val calendarPermissionGranted: Boolean = false,
    // Novidade da 0.4:
    val weather: WeatherUiState = WeatherUiState.Loading
)

/**
 * Une as peças que a 0.3 já tinha soltas dentro da MainActivity, mais o clima da 0.4:
 * - [IdleController] → estado ATIVO/REPOUSO (preservado, sem alteração nesta versão).
 * - [BrightnessController] → aplica o brilho na Window (preservado, sem alteração).
 * - [UserPreferences] → configurações persistidas (preservado; ganhou campos novos).
 * - [CalendarRepository] → eventos de hoje (preservado, sem alteração nesta versão).
 * - [WeatherRepository] → clima atual, atualizado periodicamente, sem polling agressivo
 *   (requisito 5), com cache local para funcionar offline (requisito 16).
 */
class PixelDeskViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = UserPreferences(application)
    private val calendarRepository = CalendarRepository(application)
    private val weatherRepository = WeatherRepository(application)

    private val idleController = IdleController(
        scope = viewModelScope,
        initialRestAfterMs = AppConfig.DEFAULT_REST_AFTER_MS
    )

    private var brightnessController: BrightnessController? = null

    // Guarda o último brilho calculado para poder aplicá-lo assim que a Window ficar
    // disponível, mesmo que isso aconteça depois da primeira leitura do DataStore
    // (evita a tela ficar no brilho padrão do Android até a próxima mudança de estado).
    private var lastBrightnessValue: Float = AppConfig.DEFAULT_ACTIVE_BRIGHTNESS

    private val calendarPermissionGranted = MutableStateFlow(calendarRepository.hasPermission())

    // Evita duas atualizações de clima simultâneas (requisito 6): checado e marcado de
    // forma síncrona dentro do viewModelScope (dispatcher Main, thread única), então um
    // simples Boolean já é suficiente — sem necessidade de Mutex.
    private var weatherRefreshInProgress = false
    private var lastWeatherCity: String? = null

    private val _uiState = MutableStateFlow(PixelDeskUiState())
    val uiState: StateFlow<PixelDeskUiState> = _uiState

    init {
        // Brilho + preferências (preservado da 0.2/0.3, sem alteração de comportamento).
        viewModelScope.launch {
            combine(idleController.state, preferences.settings) { deviceState, settings ->
                deviceState to settings
            }.collect { (deviceState, settings) ->
                idleController.updateRestAfterMs(settings.restAfterMs)

                val isNight = settings.nightModeEnabled && NightMode.isNightTime()
                val brightnessValue = effectiveBrightness(deviceState, settings, isNight)

                lastBrightnessValue = brightnessValue
                brightnessController?.setBrightness(brightnessValue)

                _uiState.update {
                    it.copy(
                        deviceState = deviceState,
                        brightnessPercent = (brightnessValue * 100).toInt(),
                        settings = settings,
                        isNightTimeNow = isNight
                    )
                }
            }
        }

        // Calendário (preservado da 0.3, sem alteração): busca os eventos assim que a
        // permissão está concedida (ou some se for revogada), e periodicamente depois.
        viewModelScope.launch {
            calendarPermissionGranted.collect { granted ->
                _uiState.update { it.copy(calendarPermissionGranted = granted) }
                if (granted) {
                    refreshCalendarEvents()
                } else {
                    _uiState.update { it.copy(todayEvents = emptyList()) }
                }
            }
        }

        viewModelScope.launch {
            while (true) {
                delay(CALENDAR_REFRESH_INTERVAL_MS)
                if (calendarPermissionGranted.value) {
                    refreshCalendarEvents()
                }
            }
        }

        // Clima (novo na 0.4): busca ao iniciar e sempre que a cidade configurada mudar
        // (requisito 5: "quando a configuração de localização mudar").
        viewModelScope.launch {
            preferences.settings.collect { settings ->
                if (settings.weatherCity != lastWeatherCity) {
                    lastWeatherCity = settings.weatherCity
                    performWeatherRefresh(settings)
                }
            }
        }

        // Atualização periódica do clima — intervalo configurável, nunca por segundo
        // (requisito 5: "isso é PROIBIDO").
        viewModelScope.launch {
            while (true) {
                val intervalMs = preferences.settings.first().weatherUpdateIntervalMs
                delay(intervalMs)
                performWeatherRefresh(preferences.settings.first())
            }
        }
    }

    /** Chamado uma vez pela MainActivity, assim que a Window está disponível. */
    fun attachWindow(controller: BrightnessController) {
        brightnessController = controller
        controller.setBrightness(lastBrightnessValue)
    }

    fun onInteraction() {
        idleController.onInteraction()
    }

    fun setActiveBrightness(value: Float) {
        viewModelScope.launch { preferences.setActiveBrightness(value) }
    }

    fun setRestBrightness(value: Float) {
        viewModelScope.launch { preferences.setRestBrightness(value) }
    }

    fun setRestAfterMs(value: Long) {
        viewModelScope.launch { preferences.setRestAfterMs(value) }
    }

    fun setNightModeEnabled(value: Boolean) {
        viewModelScope.launch { preferences.setNightModeEnabled(value) }
    }

    /** Chamado assim que a tela de permissão é dispensada (permitida ou "agora não"). */
    fun markCalendarPermissionRequested() {
        viewModelScope.launch { preferences.setCalendarPermissionRequested(true) }
    }

    /** Chamado com o resultado do diálogo de permissão do sistema. */
    fun onCalendarPermissionResult(granted: Boolean) {
        calendarPermissionGranted.value = granted
    }

    fun setWeatherCity(city: String) {
        viewModelScope.launch { preferences.setWeatherCity(city) }
    }

    fun setWeatherUpdateInterval(intervalMs: Long) {
        viewModelScope.launch { preferences.setWeatherUpdateIntervalMs(intervalMs) }
    }

    /** Toque no bloco de clima (requisito 6) — ignorado se já houver uma atualização em curso. */
    fun refreshWeatherManually() {
        if (weatherRefreshInProgress) return
        viewModelScope.launch { performWeatherRefresh(preferences.settings.first()) }
    }

    /**
     * Chamado quando a Activity volta ao foreground. Atualiza calendário (preservado da
     * 0.3) e clima (novo na 0.4) — sem depender de fechar/abrir o app.
     */
    fun onResumeFromForeground() {
        calendarPermissionGranted.value = calendarRepository.hasPermission()
        if (calendarPermissionGranted.value) {
            refreshCalendarEvents()
        }
        viewModelScope.launch {
            if (!weatherRefreshInProgress) {
                performWeatherRefresh(preferences.settings.first())
            }
        }
    }

    private fun refreshCalendarEvents() {
        viewModelScope.launch {
            val events = calendarRepository.getTodayEvents()
            _uiState.update { it.copy(todayEvents = events) }
        }
    }

    private suspend fun performWeatherRefresh(settings: UserSettings) {
        if (weatherRefreshInProgress) return
        weatherRefreshInProgress = true
        _uiState.update { it.copy(weather = WeatherUiState.Loading) }

        try {
            val result = weatherRepository.refresh(
                cityQuery = settings.weatherCity,
                knownLatitude = settings.weatherLatitude,
                knownLongitude = settings.weatherLongitude
            )

            result.resolvedLocation?.let { location ->
                preferences.setWeatherLocation(settings.weatherCity, location.latitude, location.longitude)
            }

            val newState = when (val outcome = result.outcome) {
                is WeatherOutcome.Fresh -> WeatherUiState.Ready(outcome.data, isStale = false)
                is WeatherOutcome.Stale -> WeatherUiState.Ready(outcome.data, isStale = true)
                WeatherOutcome.Unavailable -> WeatherUiState.Unavailable
                WeatherOutcome.NotConfigured -> WeatherUiState.NotConfigured
            }
            _uiState.update { it.copy(weather = newState) }
        } finally {
            weatherRefreshInProgress = false
        }
    }

    override fun onCleared() {
        idleController.stop()
        super.onCleared()
    }

    private fun effectiveBrightness(
        deviceState: DeviceState,
        settings: UserSettings,
        isNight: Boolean
    ): Float {
        val base = when (deviceState) {
            DeviceState.ATIVO -> settings.activeBrightness
            DeviceState.REPOUSO -> settings.restBrightness
        }

        val factor = if (!isNight) {
            1f
        } else when (deviceState) {
            DeviceState.ATIVO -> NightMode.NIGHT_ACTIVE_FACTOR
            DeviceState.REPOUSO -> NightMode.NIGHT_REST_FACTOR
        }

        return (base * factor).coerceIn(0.01f, 1f)
    }

    private companion object {
        // "Intervalo razoável" (requisito 11 da 0.3): não consultamos o ContentResolver a
        // cada segundo — só a cada 5 minutos, mais nos gatilhos explícitos.
        const val CALENDAR_REFRESH_INTERVAL_MS = 5 * 60_000L
    }
}
