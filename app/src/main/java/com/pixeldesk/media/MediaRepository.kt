package com.pixeldesk.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Único ponto de acesso à mídia do sistema para o resto do app (mesmo princípio de
 * [com.pixeldesk.calendar.CalendarRepository]/[com.pixeldesk.weather.WeatherRepository]).
 *
 * Usa `MediaSessionManager` + `MediaController.Callback` — atualização por evento, nunca
 * por polling. Não lê áudio, não grava nada, só metadados e estado de reprodução da
 * sessão ativa (requisito de privacidade).
 */
class MediaRepository(context: Context) {

    private val appContext = context.applicationContext
    private val sessionManager =
        appContext.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val listenerComponent = ComponentName(appContext, MediaNotificationListenerService::class.java)

    // Escopo próprio só para o processamento (leve) da artwork em background — cancelado
    // em stop(), nunca vaza.
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var activeController: MediaController? = null
    private var controllerCallback: MediaController.Callback? = null

    private var lastArtworkKey: String? = null
    private var lastArtworkProcessed: Bitmap? = null

    private val _state = MutableStateFlow(MediaPlaybackState())
    val state: StateFlow<MediaPlaybackState> = _state

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers -> attachToBestController(controllers) }

    /** true se a usuária já concedeu o acesso especial de notificações (não é um runtime permission dialog). */
    fun hasNotificationAccess(): Boolean {
        val enabled = Settings.Secure.getString(appContext.contentResolver, "enabled_notification_listeners")
        return enabled?.contains(appContext.packageName) == true
    }

    /** Intent para abrir a tela do sistema onde a usuária concede o acesso. */
    fun notificationAccessSettingsIntent(): Intent =
        Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")

    /**
     * Começa a observar sessões de mídia ativas. Se o acesso não estiver concedido, ou
     * se algo falhar, não quebra o app — só mantém o estado em NO_MEDIA (requisito:
     * "se não for possível acessar uma MediaSession, não quebrar o aplicativo").
     */
    fun start() {
        if (!hasNotificationAccess()) {
            _state.value = MediaPlaybackState()
            return
        }
        try {
            sessionManager.addOnActiveSessionsChangedListener(sessionsChangedListener, listenerComponent)
            attachToBestController(sessionManager.getActiveSessions(listenerComponent))
        } catch (e: SecurityException) {
            _state.value = MediaPlaybackState()
        } catch (e: Exception) {
            _state.value = MediaPlaybackState()
        }
    }

    fun stop() {
        try {
            sessionManager.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        } catch (e: Exception) {
            // Sem problema se já não estava registrado.
        }
        detachController()
    }

    fun play() = activeController?.transportControls?.play()
    fun pause() = activeController?.transportControls?.pause()
    fun skipToNext() = activeController?.transportControls?.skipToNext()
    fun skipToPrevious() = activeController?.transportControls?.skipToPrevious()

    /** Intent para abrir o app de origem da mídia atual (ex.: Spotify), se houver uma sessão ativa. */
    fun sourceAppLaunchIntent(): Intent? {
        val packageName = activeController?.packageName ?: return null
        return appContext.packageManager.getLaunchIntentForPackage(packageName)
    }

    private fun attachToBestController(controllers: List<MediaController>?) {
        detachController()

        val controller = controllers?.firstOrNull { it.playbackState != null }
        if (controller == null) {
            _state.value = MediaPlaybackState()
            return
        }

        val callback = object : MediaController.Callback() {
            override fun onPlaybackStateChanged(state: PlaybackState?) = updateState()
            override fun onMetadataChanged(metadata: MediaMetadata?) = updateState()
            override fun onSessionDestroyed() {
                detachController()
                _state.value = MediaPlaybackState()
            }
        }

        activeController = controller
        controllerCallback = callback
        controller.registerCallback(callback)
        updateState()
    }

    private fun detachController() {
        val controller = activeController
        val callback = controllerCallback
        if (controller != null && callback != null) {
            try {
                controller.unregisterCallback(callback)
            } catch (e: Exception) {
                // Sessão já pode ter sido destruída.
            }
        }
        activeController = null
        controllerCallback = null
    }

    private fun updateState() {
        val controller = activeController
        val playback = controller?.playbackState

        val status = when (playback?.state) {
            PlaybackState.STATE_PLAYING -> MediaPlaybackStatus.PLAYING
            PlaybackState.STATE_PAUSED -> MediaPlaybackStatus.PAUSED
            null -> MediaPlaybackStatus.NO_MEDIA
            else -> MediaPlaybackStatus.STOPPED
        }

        if (controller == null || status == MediaPlaybackStatus.NO_MEDIA || status == MediaPlaybackStatus.STOPPED) {
            _state.value = MediaPlaybackState(status = if (controller == null) MediaPlaybackStatus.NO_MEDIA else status)
            return
        }

        val metadata = controller.metadata

        val newState = MediaPlaybackState(
            status = status,
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() },
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() },
            album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() },
            durationMillis = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L,
            positionMillis = playback.position.coerceAtLeast(0L),
            positionUpdatedAtMillis = playback.lastPositionUpdateTime,
            playbackSpeed = playback.playbackSpeed.takeIf { it > 0f } ?: 1f,
            artwork = null,
            packageName = controller.packageName
        )

        _state.value = newState
        processArtworkIfNeeded(metadata, newState)
    }

    private fun processArtworkIfNeeded(metadata: MediaMetadata?, referenceState: MediaPlaybackState) {
        val rawArtwork = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: return

        val key = "${referenceState.title}|${referenceState.artist}|${referenceState.album}"

        if (key == lastArtworkKey && lastArtworkProcessed != null) {
            _state.value = _state.value.copy(artwork = lastArtworkProcessed)
            return
        }

        repoScope.launch {
            val processed = try {
                ArtworkProcessor.process(rawArtwork)
            } catch (e: Exception) {
                null
            }

            lastArtworkKey = key
            lastArtworkProcessed = processed

            // Só aplica se ainda estivermos falando da mesma música (evita condição de
            // corrida com uma troca de faixa que aconteceu enquanto processava).
            val current = _state.value
            if (processed != null && current.title == referenceState.title && current.artist == referenceState.artist) {
                _state.value = current.copy(artwork = processed)
            }
        }
    }
}
