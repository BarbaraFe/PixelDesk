package com.pixeldesk.media

import android.graphics.Bitmap

/**
 * Estado da mídia em reprodução, já traduzido para um modelo próprio do PixelDesk — a UI
 * nunca fala com `MediaController`/`MediaMetadata`/`PlaybackState` do Android diretamente,
 * só com isto (requisito de arquitetura da 0.6).
 *
 * [positionMillis]/[positionUpdatedAtMillis]/[playbackSpeed] são os três campos que
 * permitem calcular a posição "ao vivo" sem consultar o sistema a cada segundo (ver
 * [computeLivePosition] em MediaFormat.kt) — a mesma filosofia já usada no timer
 * (horário absoluto, não um contador que decrementa sozinho).
 */
data class MediaPlaybackState(
    val status: MediaPlaybackStatus = MediaPlaybackStatus.NO_MEDIA,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val durationMillis: Long = 0L,
    val positionMillis: Long = 0L,
    val positionUpdatedAtMillis: Long = 0L,
    val playbackSpeed: Float = 1f,
    val artwork: Bitmap? = null,
    val packageName: String? = null
) {
    val isAvailable: Boolean get() = status != MediaPlaybackStatus.NO_MEDIA
    val isPlaying: Boolean get() = status == MediaPlaybackStatus.PLAYING
}
