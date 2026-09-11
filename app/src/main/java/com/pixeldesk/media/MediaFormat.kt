package com.pixeldesk.media

/**
 * Calcula a posição "ao vivo" da música a partir do snapshot salvo em [state], sem
 * precisar consultar a Web API a cada segundo — mesmo princípio já usado no timer
 * (ver `TimerController.tick`). Quando pausada, a posição fica congelada em
 * [MediaPlaybackState.progressMillis]. Quando tocando, soma o tempo decorrido desde
 * [MediaPlaybackState.progressUpdatedAtMillis], e nunca ultrapassa a duração total.
 */
fun computeLivePosition(state: MediaPlaybackState, nowMillis: Long): Long {
    if (state.status != MediaPlaybackStatus.PLAYING) {
        return state.progressMillis.coerceAtLeast(0L)
    }

    val elapsedMillis = nowMillis - state.progressUpdatedAtMillis
    val position = state.progressMillis + elapsedMillis

    val upperBound = if (state.durationMillis > 0L) state.durationMillis else Long.MAX_VALUE
    return position.coerceIn(0L, upperBound)
}

/** Formata milissegundos como "MM:SS" (ex.: "02:14"). */
fun formatMediaTime(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
