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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
    val calendarPermissionGranted: Boolean = false
)

/**
 * Une as peças que a 0.2 já tinha soltas dentro da MainActivity, mais o calendário da
 * 0.3:
 * - [IdleController] → estado ATIVO/REPOUSO (preservado, sem alteração nesta versão).
 * - [BrightnessController] → aplica o brilho na Window (preservado, sem alteração).
 * - [UserPreferences] → configurações persistidas (preservado; ganhou um campo novo).
 * - [CalendarRepository] → eventos de hoje, atualizados periodicamente, sem polling
 *   agressivo (requisito 11).
 */
class PixelDeskViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = UserPreferences(application)
    private val calendarRepository = CalendarRepository(application)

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

    private val _uiState = MutableStateFlow(PixelDeskUiState())
    val uiState: StateFlow<PixelDeskUiState> = _uiState

    init {
        // Brilho + preferências (preservado da 0.2, sem alteração de comportamento).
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

        // Calendário: busca os eventos assim que a permissão está concedida (ou some se
        // for revogada), e periodicamente depois disso.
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

    /**
     * Chamado quando a Activity volta ao foreground (requisito 11: a agenda deve
     * atualizar ao voltar ao app, não só em polling). Também recheca a permissão, caso a
     * usuária a tenha concedido pelas configurações do sistema em vez de pelo app.
     */
    fun onResumeFromForeground() {
        calendarPermissionGranted.value = calendarRepository.hasPermission()
        if (calendarPermissionGranted.value) {
            refreshCalendarEvents()
        }
    }

    private fun refreshCalendarEvents() {
        viewModelScope.launch {
            val events = calendarRepository.getTodayEvents()
            _uiState.update { it.copy(todayEvents = events) }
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
        // "Intervalo razoável" (requisito 11): não consultamos o ContentResolver a cada
        // segundo — só a cada 5 minutos, mais nos gatilhos explícitos (permissão
        // concedida, app voltou ao foreground).
        const val CALENDAR_REFRESH_INTERVAL_MS = 5 * 60_000L
    }
}
