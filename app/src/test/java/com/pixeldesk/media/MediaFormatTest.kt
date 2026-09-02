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
            positionMillis = 60_000L,
            positionUpdatedAtMillis = 0L,
            durationMillis = 200_000L
        )

        // mesmo passando bastante tempo, PAUSADO não avança
        val position = computeLivePosition(state, nowMillis = 120_000L)

        assertEquals(60_000L, position)
    }

    @Test
    fun `posicao tocando avanca com o tempo decorrido`() {
        val state = MediaPlaybackState(
            status = MediaPlaybackStatus.PLAYING,
            positionMillis = 60_000L,
            positionUpdatedAtMillis = 0L,
            durationMillis = 200_000L,
            playbackSpeed = 1f
        )

        val position = computeLivePosition(state, nowMillis = 5_000L)

        assertEquals(65_000L, position)
    }

    @Test
    fun `posicao respeita velocidade de reproducao diferente de 1x`() {
        val state = MediaPlaybackState(
            status = MediaPlaybackStatus.PLAYING,
            positionMillis = 0L,
            positionUpdatedAtMillis = 0L,
            durationMillis = 200_000L,
            playbackSpeed = 2f
        )

        val position = computeLivePosition(state, nowMillis = 10_000L)

        assertEquals(20_000L, position)
    }

    @Test
    fun `posicao nunca ultrapassa a duracao total`() {
        val state = MediaPlaybackState(
            status = MediaPlaybackStatus.PLAYING,
            positionMillis = 190_000L,
            positionUpdatedAtMillis = 0L,
            durationMillis = 200_000L,
            playbackSpeed = 1f
        )

        // 30s decorridos ultrapassaria a duração de 200s -> deve travar em 200s
        val position = computeLivePosition(state, nowMillis = 30_000L)

        assertEquals(200_000L, position)
    }

    @Test
    fun `sem duracao conhecida ainda assim nao fica negativa`() {
        val state = MediaPlaybackState(
            status = MediaPlaybackStatus.PLAYING,
            positionMillis = 0L,
            positionUpdatedAtMillis = 10_000L,
            durationMillis = 0L
        )

        // "agora" antes do timestamp registrado (raro, mas não deve gerar posição negativa)
        val position = computeLivePosition(state, nowMillis = 0L)

        assertEquals(0L, position)
    }
}
