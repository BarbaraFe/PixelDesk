package com.pixeldesk.media

/**
 * 0.6 FIX: LOADING (primeira consulta em andamento) e ERROR (falha ao consultar, mas
 * havia conexão Spotify) substituem o antigo STOPPED — refletem melhor os estados
 * possíveis de um provider baseado em rede (a Web API não tem um "stopped" nativo como a
 * MediaSession tinha; ou está tocando, pausada, ou simplesmente não há reprodução).
 */
enum class MediaPlaybackStatus {
    NO_MEDIA,
    LOADING,
    PLAYING,
    PAUSED,
    ERROR
}
