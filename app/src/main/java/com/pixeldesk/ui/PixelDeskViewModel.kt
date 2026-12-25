package com.pixeldesk.ui

import android.app.Application
import androidx.compose.runtime.*
import com.pixeldesk.calendar.CalendarSource
import com.pixeldesk.calendar.forCalendars
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pixeldesk.brightness.BrightnessController
import com.pixeldesk.calendar.CalendarEvent
import com.pixeldesk.calendar.CalendarRepository
import com.pixeldesk.config.AppConfig
import com.pixeldesk.idle.IdleController
import com.pixeldesk.media.MediaPlaybackState
import com.pixeldesk.media.MediaRepository
import com.pixeldesk.settings.NightMode
import com.pixeldesk.settings.OrientationMode
import com.pixeldesk.settings.UserPreferences
import com.pixeldesk.settings.UserSettings
import com.pixeldesk.state.DeviceState
import com.pixeldesk.spotify.SpotifyAuthManager
import com.pixeldesk.spotify.SpotifyAuthState
import com.pixeldesk.spotify.SpotifyMediaProvider
import com.pixeldesk.timer.DeskTimer
import com.pixeldesk.timer.TimerController
import com.pixeldesk.timer.TimerRepository
import com.pixeldesk.timer.TimerStatus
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
    val weather: WeatherUiState = WeatherUiState.Loading,
    // Novidade da 0.5:
    val timer: DeskTimer = DeskTimer(),
    // 0.6 FIX: Spotify Web API substitui por completo a abordagem de
    // NotificationListenerService da 0.6 original.
    val media: MediaPlaybackState = MediaPlaybackState(),
    val spotifyAuthState: SpotifyAuthState = SpotifyAuthState.NOT_CONNECTED
)

/**
 * Une as peças que a 0.5 já tinha soltas dentro da MainActivity, mais a mídia da 0.6 FIX:
 * - [IdleController] → estado ATIVO/REPOUSO (preservado, sem alteração nesta versão).
 * - [BrightnessController] → aplica o brilho na Window (preservado, sem alteração).
 * - [UserPreferences] → configurações persistidas (preservado, sem alteração nesta versão).
 * - [CalendarRepository] → eventos de hoje (preservado, sem alteração nesta versão).
 * - [WeatherRepository] → clima atual (preservado, sem alteração nesta versão).
 * - [TimerRepository] → timer do PixelDesk (preservado, sem alteração nesta versão).
 * - [SpotifyAuthManager] → fluxo OAuth PKCE (novo).
 * - [MediaRepository] → agora delega a um [SpotifyMediaProvider], consultando a Spotify
 *   Web API em intervalo moderado — NÃO usa mais NotificationListenerService (removido
 *   por completo nesta correção, por instabilidade de instalação no Galaxy A11).
 */
class PixelDeskViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = UserPreferences(application)
    private val display = application.getSharedPreferences("display", android.content.Context.MODE_PRIVATE)
    var light by mutableStateOf(display.getBoolean("white", false))
        private set
    fun changeTheme(value: Boolean) {
        light = value
        display.edit().putBoolean("white", value).apply()
    }
    var mascotEnabled by mutableStateOf(display.getBoolean("mascot", true))
        private set
    fun changeMascot(value: Boolean) {
        mascotEnabled = value
        display.edit().putBoolean("mascot", value).apply()
    }
    var immersive by mutableStateOf(display.getBoolean("immersive", true))
        private set
    fun changeImmersive(value: Boolean) {
        immersive = value
        display.edit().putBoolean("immersive", value).apply()
    }
    var sources by mutableStateOf(emptyList<CalendarSource>())
        private set
    var selection by mutableStateOf(display.getStringSet("sources", null)?.mapNotNull { it.toLongOrNull() }?.toSet())
        private set
    private var unfiltered = emptyList<CalendarEvent>()
    fun chooseSources(value: Set<Long>?) {
        selection = value
        display.edit().putStringSet("sources", value?.map { it.toString() }?.toSet()).apply()
        _uiState.update { it.copy(todayEvents = unfiltered.forCalendars(selection)) }
    }
    private var calendarJob: kotlinx.coroutines.Job? = null
    private val calendarRepository = CalendarRepository(application)
    private val weatherRepository = WeatherRepository(application)
    private val timerRepository = TimerRepository(application)

    private val spotifyAuthManager = SpotifyAuthManager(application)
    private val mediaRepository = MediaRepository(SpotifyMediaProvider(spotifyAuthManager))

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

    // Último estado do timer lido/gravado no DataStore. O tick de cada segundo trabalha
    // em cima dele em memória; só grava de volta quando o status realmente muda (início,
    // pausa, retomada, cancelamento ou chegada a zero) — nunca a cada segundo, para não
    // encher o DataStore de escritas.
    private var persistedTimer: DeskTimer = DeskTimer()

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
                    calendarJob?.cancel()
                    sources = emptyList()
                    unfiltered = emptyList()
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

        // Clima (preservado da 0.4, sem alteração): busca ao iniciar e sempre que a
        // cidade configurada mudar.
        viewModelScope.launch {
            preferences.settings.collect { settings ->
                if (settings.weatherCity != lastWeatherCity) {
                    lastWeatherCity = settings.weatherCity
                    performWeatherRefresh(settings)
                }
            }
        }

        viewModelScope.launch {
            while (true) {
                val intervalMs = preferences.settings.first().weatherUpdateIntervalMs
                delay(intervalMs)
                performWeatherRefresh(preferences.settings.first())
            }
        }

        // Timer: restauração de UMA VEZ ao abrir o app — recalcula pelo relógio real
        // (é isso que resolve corretamente um timer que ficou "rodando" enquanto o app
        // estava fechado). Importante: usa first(), não collect(). Um collect() aqui
        // era o bug da 0.5 — cada tick recalculado tem remainingMillis levemente
        // diferente do valor salvo, então "recalculated != stored" dava quase sempre
        // true, disparando um save() -> nova emissão -> collect() de novo -> save() de
        // novo, em loop infinito, brigando com o loop de segundo abaixo e travando a
        // contagem visível assim que o timer começava.
        viewModelScope.launch {
            val stored = timerRepository.timer.first()
            val recalculated = TimerController.tick(stored, System.currentTimeMillis())
            persistedTimer = recalculated
            if (recalculated != stored) {
                timerRepository.save(recalculated)
            }
            _uiState.update { it.copy(timer = recalculated) }
        }

        // Único loop de segundo para o timer (nunca múltiplos loops concorrentes) — é a
        // ÚNICA fonte contínua de atualização depois da restauração inicial acima. Só
        // grava no DataStore quando o status muda de verdade (chegada a FINISHED); o
        // restante do tempo, a contagem existe só em memória.
        viewModelScope.launch {
            while (true) {
                delay(1_000L)
                if (persistedTimer.status == TimerStatus.RUNNING) {
                    val recalculated = TimerController.tick(persistedTimer, System.currentTimeMillis())
                    persistedTimer = recalculated
                    _uiState.update { it.copy(timer = recalculated) }
                    if (recalculated.status == TimerStatus.FINISHED) {
                        timerRepository.save(recalculated)
                    }
                }
            }
        }

        // Mídia (0.6 FIX): dois collects independentes — o estado de reprodução (polling
        // moderado dentro do SpotifyMediaProvider, nunca por evento de notificação) e o
        // estado de autenticação (conectado/expirado/erro), que a UI usa para decidir
        // entre mostrar o dashboard normal ou o convite para conectar.
        viewModelScope.launch {
            mediaRepository.state.collect { media ->
                _uiState.update { it.copy(media = media) }
            }
        }
        viewModelScope.launch {
            spotifyAuthManager.authState.collect { authState ->
                _uiState.update { it.copy(spotifyAuthState = authState) }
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

    fun setOrientationMode(value: OrientationMode) {
        viewModelScope.launch { preferences.setOrientationMode(value) }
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
     * Chamado quando a Activity volta ao foreground. Atualiza calendário e clima
     * (preservado da 0.3/0.4), recalcula o timer pelo relógio real, e reinicia o polling
     * de mídia — sem depender de fechar/abrir o app.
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
        applyTimerTransition { TimerController.tick(persistedTimer, System.currentTimeMillis()) }
        mediaRepository.start()
    }

    fun onBackground() = mediaRepository.stop()

    // ---- Spotify / mídia (0.6 FIX) ----

    /** PLAY se estiver pausada, PAUSE se estiver tocando — o botão único de play/pause. */
    fun onMediaPlayPause() {
        if (_uiState.value.media.isPlaying) mediaRepository.pause() else mediaRepository.play()
    }

    fun onMediaNext() = mediaRepository.next()

    fun onMediaPrevious() = mediaRepository.previous()

    /**
     * Toque na artwork/título: abre o Spotify. Diferente da 0.6 original (que abria o
     * app de origem detectado via MediaSession), agora é sempre o Spotify — único
     * provider desta versão — usando o launch intent padrão do pacote.
     */
    fun openMediaSource() {
        val packageManager = getApplication<Application>().packageManager
        val intent = packageManager.getLaunchIntentForPackage(SPOTIFY_PACKAGE_NAME) ?: return
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            getApplication<Application>().startActivity(intent)
        } catch (e: Exception) {
            // Spotify desinstalado, ou qualquer outra falha — não quebra o dashboard.
        }
    }

    /** Gera a URL de login do Spotify (PKCE) e retorna para a MainActivity abrir no navegador. */
    fun connectSpotify(): String? = spotifyAuthManager.buildAuthorizationUrl()

    fun disconnectSpotify() {
        spotifyAuthManager.disconnect()
    }

    /** Chamado pela MainActivity ao receber o deep link de retorno do login do Spotify. */
    fun handleSpotifyRedirect(uri: android.net.Uri) {
        viewModelScope.launch {
            spotifyAuthManager.handleRedirect(uri)
        }
    }

    // ---- Timer (0.5 FIX: redesenhado — duração em HORAS/MINUTOS/SEGUNDOS, com REINICIAR) ----

    /**
     * Aplica a duração escolhida na tela de criação e efetivamente inicia a contagem.
     * Este é o método que corrige o bug da 0.5: antes, ajustar os valores na tela de
     * criação não tinha nenhum efeito no timer real — só chamar isto, vindo do botão
     * APLICAR, é que muda [TimerStatus] para RUNNING de verdade.
     */
    fun startTimer(durationMillis: Long) {
        val clamped = durationMillis.coerceIn(1_000L, AppConfig.MAX_TIMER_DURATION_MS)
        applyTimerTransition {
            TimerController.start(durationMillis = clamped, nowMillis = System.currentTimeMillis())
        }
    }

    fun pauseTimer() {
        applyTimerTransition { TimerController.pause(persistedTimer, System.currentTimeMillis()) }
    }

    fun resumeTimer() {
        applyTimerTransition { TimerController.resume(persistedTimer, System.currentTimeMillis()) }
    }

    /** Volta a contar do início, com a mesma duração original (novo na 0.5 FIX). */
    fun restartTimer() {
        applyTimerTransition { TimerController.restart(persistedTimer, System.currentTimeMillis()) }
    }

    fun cancelTimer() {
        applyTimerTransition { TimerController.cancel(persistedTimer) }
    }

    fun dismissTimer() {
        applyTimerTransition { TimerController.dismiss(persistedTimer) }
    }

    /**
     * Aplica uma transição do timer e a torna visível para a UI de forma síncrona com a
     * gravação: [persistedTimer] e [_uiState] são atualizados ANTES de chamar
     * [TimerRepository.save] para não haver nenhuma janela em que a UI mostre um estado
     * diferente do que está prestes a ser salvo.
     */
    private fun applyTimerTransition(transition: () -> DeskTimer) {
        viewModelScope.launch {
            val updated = transition()
            persistedTimer = updated
            _uiState.update { it.copy(timer = updated) }
            timerRepository.save(updated)
        }
    }

    private fun refreshCalendarEvents() {
        calendarJob?.cancel()
        calendarJob = viewModelScope.launch {
            try {
                sources = calendarRepository.sources()
                unfiltered = calendarRepository.getTodayEvents()
                _uiState.update { it.copy(todayEvents = unfiltered.forCalendars(selection)) }
            } catch (_: SecurityException) {
                calendarPermissionGranted.value = false
            }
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
        mediaRepository.stop()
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

        const val SPOTIFY_PACKAGE_NAME = "com.spotify.music"
    }
}
