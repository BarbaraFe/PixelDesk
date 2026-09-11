package com.pixeldesk.media

import kotlinx.coroutines.flow.StateFlow

/**
 * Contrato que qualquer fonte de mídia deve implementar. Nesta versão só existe
 * `SpotifyMediaProvider`, mas a interface já prepara o terreno para outras fontes
 * futuras sem tocar no [MediaRepository] ou na UI.
 */
interface MediaProvider {
    val state: StateFlow<MediaPlaybackState>

    fun start()
    fun stop()

    fun play()
    fun pause()
    fun next()
    fun previous()
}
