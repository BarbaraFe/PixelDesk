package com.pixeldesk.media

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Implementação degradada da mídia: sem acesso especial do Android, o PixelDesk não tenta
 * obter sessões de mídia de outros apps.
 *
 * Isso evita a instalação em APK bloqueado pelo Play Protect e preserva a estabilidade do
 * app. Quando o Android não oferece essa integração sem permissões especiais, o estado da
 * mídia fica em "Nenhuma mídia em reprodução" e a UI continua estável.
 *
 * Funcionalidade não disponível sem acesso especial do Android.
 */
class MediaRepository(context: Context) {

    private val _state = MutableStateFlow(MediaPlaybackState())
    val state: StateFlow<MediaPlaybackState> = _state

    fun hasNotificationAccess(): Boolean = false

    fun notificationAccessSettingsIntent(): Intent = Intent()

    fun start() {
        _state.value = MediaPlaybackState()
    }

    fun stop() {
        _state.value = MediaPlaybackState()
    }

    fun play() = Unit
    fun pause() = Unit
    fun skipToNext() = Unit
    fun skipToPrevious() = Unit

    fun sourceAppLaunchIntent(): Intent? = null
}
