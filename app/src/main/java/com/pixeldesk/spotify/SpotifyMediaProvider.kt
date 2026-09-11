package com.pixeldesk.spotify

import com.pixeldesk.media.MediaPlaybackState
import com.pixeldesk.media.MediaPlaybackStatus
import com.pixeldesk.media.MediaProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Único `MediaProvider` desta versão. Consulta `GET /me/player` em intervalo moderado
 * (nunca por segundo — requisito explícito de rate limit da Web API): a cada ~8s
 * enquanto PLAYING, ~20s enquanto PAUSED, e recua automaticamente quando a API responde
 * 429 (respeitando o `Retry-After`). Entre consultas, a UI estima o progresso sozinha
 * (ver `computeLivePosition`), então a barra de progresso continua fluida sem precisar
 * de mais chamadas de rede.
 */
class SpotifyMediaProvider(private val authManager: SpotifyAuthManager) : MediaProvider {

    private val api = SpotifyApiService()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollJob: Job? = null

    private val _state = MutableStateFlow(MediaPlaybackState())
    override val state: StateFlow<MediaPlaybackState> = _state

    override fun start() {
        if (pollJob?.isActive == true) return
        pollJob = scope.launch {
            while (isActive) {
                val nextDelayMs = pollOnce()
                delay(nextDelayMs)
            }
        }
    }

    override fun stop() {
        pollJob?.cancel()
        pollJob = null
    }

    override fun play() = sendCommandAndRefresh { api.play(it) }
    override fun pause() = sendCommandAndRefresh { api.pause(it) }
    override fun next() = sendCommandAndRefresh { api.next(it) }
    override fun previous() = sendCommandAndRefresh { api.previous(it) }

    private fun sendCommandAndRefresh(command: suspend (String) -> SpotifyApiService.ApiResult<Unit>) {
        scope.launch {
            val token = authManager.getValidAccessToken() ?: return@launch
            val result = command(token)
            // Ignoramos silenciosamente 403 (ex.: controle indisponível para a conta
            // atual/dispositivo) e 429 (respeitados normalmente na próxima consulta) —
            // o requisito é "não quebrar a UI", não relatar cada falha de comando.
            if (result is SpotifyApiService.ApiResult.Success) {
                pollNow()
            }
        }
    }

    /** Depois de um comando (play/pause/etc.), consulta de novo logo, sem esperar o intervalo cheio. */
    private fun pollNow() {
        pollJob?.cancel()
        start()
    }

    private suspend fun pollOnce(): Long {
        val authState = authManager.authState.value
        if (authState != SpotifyAuthState.CONNECTED && authState != SpotifyAuthState.TOKEN_EXPIRED) {
            _state.value = MediaPlaybackState()
            return IDLE_POLL_INTERVAL_MS
        }

        val token = authManager.getValidAccessToken()
        if (token == null) {
            _state.value = MediaPlaybackState()
            return IDLE_POLL_INTERVAL_MS
        }

        if (_state.value.status == MediaPlaybackStatus.NO_MEDIA) {
            _state.value = _state.value.copy(status = MediaPlaybackStatus.LOADING)
        }

        return when (val result = api.getPlayerState(token)) {
            is SpotifyApiService.ApiResult.Success -> {
                applyPlayerState(result.value)
                if (_state.value.status == MediaPlaybackStatus.PLAYING) {
                    PLAYING_POLL_INTERVAL_MS
                } else {
                    PAUSED_POLL_INTERVAL_MS
                }
            }

            is SpotifyApiService.ApiResult.RateLimited -> {
                (result.retryAfterSeconds?.toLong()?.times(1_000L)) ?: RATE_LIMIT_FALLBACK_MS
            }

            is SpotifyApiService.ApiResult.HttpError -> {
                if (result.code == 401) {
                    val refreshed = authManager.forceRefresh()
                    if (refreshed == null) _state.value = MediaPlaybackState()
                } else {
                    // 403 e outros: mantém o dashboard normal, sem quebrar — só marca
                    // erro se já não houvéssemos nenhuma mídia mostrada antes.
                    if (!_state.value.isAvailable) _state.value = MediaPlaybackState(status = MediaPlaybackStatus.ERROR)
                }
                ERROR_POLL_INTERVAL_MS
            }

            SpotifyApiService.ApiResult.NetworkError -> {
                // Sem internet: mantém o último estado conhecido (não zera à toa), só
                // espaça as tentativas seguintes.
                ERROR_POLL_INTERVAL_MS
            }
        }
    }

    private fun applyPlayerState(response: SpotifyApiService.PlayerStateResponse?) {
        if (response == null || response.title.isNullOrBlank()) {
            _state.value = MediaPlaybackState()
            return
        }

        val now = System.currentTimeMillis()
        _state.value = MediaPlaybackState(
            status = if (response.isPlaying) MediaPlaybackStatus.PLAYING else MediaPlaybackStatus.PAUSED,
            title = response.title,
            artist = response.artist,
            album = response.album,
            durationMillis = response.durationMs,
            progressMillis = response.progressMs,
            progressUpdatedAtMillis = now,
            artworkUrl = response.artworkUrl,
            deviceName = response.deviceName,
            lastUpdatedMillis = now
        )
    }

    private companion object {
        const val PLAYING_POLL_INTERVAL_MS = 8_000L
        const val PAUSED_POLL_INTERVAL_MS = 20_000L
        const val IDLE_POLL_INTERVAL_MS = 15_000L
        const val ERROR_POLL_INTERVAL_MS = 15_000L
        const val RATE_LIMIT_FALLBACK_MS = 30_000L
    }
}
