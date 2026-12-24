package com.pixeldesk.spotify

import com.pixeldesk.media.MediaPlaybackState
import com.pixeldesk.media.MediaPlaybackStatus
import com.pixeldesk.media.MediaProvider
import com.pixeldesk.spotify.SpotifyApiService.ApiResult
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest

/** One foreground worker serializes playback reads, token refresh and remote commands. */
class SpotifyMediaProvider(private val authManager: SpotifyAuthManager) : MediaProvider {
    private val api = SpotifyApiService()
    private val _state = MutableStateFlow(MediaPlaybackState())
    override val state: StateFlow<MediaPlaybackState> = _state
    private var worker: Job? = null
    @Volatile private var commands: Channel<(String) -> ApiResult<Unit>>? = null
    @Volatile private var retryAt = 0L

    override fun start() {
        if (worker?.isActive == true) return
        worker = CoroutineScope(Dispatchers.IO).launch {
            authManager.authState.collectLatest { auth ->
                if (auth != SpotifyAuthState.CONNECTED) {
                    _state.value = if (auth == SpotifyAuthState.TOKEN_EXPIRED)
                        errorState("Sessão expirada. Reconecte o Spotify.") else MediaPlaybackState()
                    return@collectLatest
                }
                val queue = Channel<(String) -> ApiResult<Unit>>(1)
                commands = queue
                try {
                    if (!_state.value.hasVisibleContent)
                        _state.value = MediaPlaybackState(status = MediaPlaybackStatus.LOADING)
                    while (currentCoroutineContext().isActive) {
                        delay((retryAt - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0))
                        val result = authorized(api::getPlayerState)
                        currentCoroutineContext().ensureActive()
                        val snapshot = when (result) {
                            is ApiResult.Success -> playbackSnapshot(result.value, System.currentTimeMillis())
                            else -> errorState(explain(result))
                        }
                        _state.value = snapshot
                        if (result is ApiResult.RateLimited) continue
                        val interval = when (snapshot.status) {
                            MediaPlaybackStatus.ERROR -> 20_000L
                            MediaPlaybackStatus.NO_MEDIA -> 10_000L
                            else -> 8_000L
                        }
                        val command = withTimeoutOrNull(interval) { queue.receive() } ?: continue
                        if (!snapshot.isAvailable) continue
                        val sent = authorized(command)
                        currentCoroutineContext().ensureActive()
                        if (sent is ApiResult.Success) delay(600)
                        else {
                            _state.value = snapshot.copy(message = explain(sent))
                            delay(3500)
                        }
                    }
                } finally {
                    queue.cancel()
                }
            }
        }
    }

    override fun stop() {
        worker?.cancel()
        worker = null
        commands = null
    }

    override fun play() { commands?.trySend(api::play) }
    override fun pause() { commands?.trySend(api::pause) }
    override fun next() { commands?.trySend(api::next) }
    override fun previous() { commands?.trySend(api::previous) }

    private suspend fun <T> authorized(request: (String) -> ApiResult<T>): ApiResult<T> {
        val token = authManager.getValidAccessToken() ?: return ApiResult.NetworkError
        val response = request(token)
        currentCoroutineContext().ensureActive()
        if (response !is ApiResult.HttpError || response.code != 401) return response
        val renewed = authManager.forceRefresh() ?: return response
        return request(renewed)
    }

    private fun errorState(message: String) =
        MediaPlaybackState(status = MediaPlaybackStatus.ERROR, message = message)

    private fun explain(result: ApiResult<*>): String = when (result) {
        is ApiResult.RateLimited -> {
            val seconds = (result.retryAfterSeconds ?: 30).coerceAtLeast(1)
            retryAt = android.os.SystemClock.elapsedRealtime() + seconds * 1000L
            "Limite do Spotify. Nova tentativa em ${seconds}s."
        }
        is ApiResult.HttpError -> when (result.code) {
            401 -> "Sessão inválida. Reconecte o Spotify."
            403 -> "Spotify recusou o acesso (403). Confira a conta e as permissões."
            404 -> "Selecione um dispositivo no Spotify."
            else -> "Spotify indisponível (${result.code})."
        }
        else -> "Sem resposta do Spotify. Verifique a conexão."
    }
}

internal fun playbackSnapshot(response: SpotifyApiService.PlayerStateResponse?, now: Long): MediaPlaybackState {
    if (response == null || response.title.isNullOrBlank())
        return MediaPlaybackState(message = "Spotify conectado · Inicie uma faixa na mesma conta")
    return MediaPlaybackState(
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
