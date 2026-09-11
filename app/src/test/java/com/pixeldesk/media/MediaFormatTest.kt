package com.pixeldesk.media

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaFormatTest {

    @Test
    fun `formata posicao como MM SS`() {
        assertEquals("02:14", formatMediaTime(134_000L))
        assertEquals("00:05", formatMediaTime(5_000L))
        assertEquals("00:00", formatMediaTime(0L))
    }

    @Test
    fun `formatacao nunca fica negativa`() {
        assertEquals("00:00", formatMediaTime(-5_000L))
    }

    @Test
    fun `posicao pausada fica congelada no valor salvo`() {
        val state = MediaPlaybackState(
            status = MediaPlaybackStatus.PAUSED,
            progressMillis = 60_000L,
            progressUpdatedAtMillis = 0L,
            durationMillis = 200_000L
        )

        // mesmo passando bastante tempo, PAUSADO não avança
        val position = computeLivePosition(state, nowMillis = 120_000L)

        assertEquals(60_000L, position)
    }

    @Test
    fun `posicao tocando avanca com o tempo decorrido entre consultas`() {
        // Simula: Spotify informou progress=60s no timestamp 0; 5s depois (sem nova
        // consulta), a UI deve estimar 65s sozinha.
        val state = MediaPlaybackState(
            status = MediaPlaybackStatus.PLAYING,
            progressMillis = 60_000L,
            progressUpdatedAtMillis = 0L,
            durationMillis = 200_000L
        )

        val position = computeLivePosition(state, nowMillis = 5_000L)

        assertEquals(65_000L, position)
    }

    @Test
    fun `posicao nunca ultrapassa a duracao total`() {
        val state = MediaPlaybackState(
            status = MediaPlaybackStatus.PLAYING,
            progressMillis = 190_000L,
            progressUpdatedAtMillis = 0L,
            durationMillis = 200_000L
        )

        // 30s decorridos ultrapassaria a duração de 200s -> deve travar em 200s
        val position = computeLivePosition(state, nowMillis = 30_000L)

        assertEquals(200_000L, position)
    }

    @Test
    fun `sem duracao conhecida ainda assim nao fica negativa`() {
        val state = MediaPlaybackState(
            status = MediaPlaybackStatus.PLAYING,
            progressMillis = 0L,
            progressUpdatedAtMillis = 10_000L,
            durationMillis = 0L
        )

        // "agora" antes do timestamp registrado (raro, mas não deve gerar posição negativa)
        val position = computeLivePosition(state, nowMillis = 0L)

        assertEquals(0L, position)
    }
}
