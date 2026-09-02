package com.pixeldesk.media

/**
 * Calcula a posição "ao vivo" da música a partir do snapshot salvo em [state], sem
 * depender de um contador que decrementa/incrementa sozinho a cada tick — mesmo
 * princípio já usado no timer (ver `TimerController.tick`).
 *
 * Quando pausada, a posição fica congelada em [MediaPlaybackState.positionMillis].
 * Quando tocando, soma o tempo decorrido desde [MediaPlaybackState.positionUpdatedAtMillis]
 * (multiplicado pela velocidade de reprodução), e nunca ultrapassa a duração total.
 */
fun computeLivePosition(state: MediaPlaybackState, nowMillis: Long): Long {
    if (state.status != MediaPlaybackStatus.PLAYING) {
        return state.positionMillis.coerceAtLeast(0L)
    }

    val elapsedMillis = ((nowMillis - state.positionUpdatedAtMillis) * state.playbackSpeed).toLong()
    val position = state.positionMillis + elapsedMillis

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
