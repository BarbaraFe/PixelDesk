package com.pixeldesk.media

import kotlinx.coroutines.flow.StateFlow

/**
 * Único ponto de acesso à mídia para o resto do app (UI/ViewModel nunca falam com um
 * [MediaProvider] concreto diretamente).
 *
 * 0.6 FIX: deixou de usar `MediaSessionManager`/`NotificationListenerService` (removidos
 * por completo desta versão, por instabilidade de instalação no Galaxy A11) — agora
 * delega a um [MediaProvider] injetado (nesta versão, sempre um `SpotifyMediaProvider`).
 * Essa indireção é o que permite adicionar outras fontes de mídia no futuro sem tocar na
 * UI nem no restante do app.
 */
class MediaRepository(private val provider: MediaProvider) {

    val state: StateFlow<MediaPlaybackState> = provider.state

    fun start() = provider.start()
    fun stop() = provider.stop()

    fun play() = provider.play()
    fun pause() = provider.pause()
    fun next() = provider.next()
    fun previous() = provider.previous()
}
