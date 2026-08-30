package com.pixeldesk.weather

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherFormatTest {

    @Test
    fun `temperatura e arredondada e formatada com grau C`() {
        // API retorna 23.4 -> UI mostra 23°C (requisito 30)
        assertEquals("23°C", formatTemperature(23.4))
        assertEquals("23°C", formatTemperature(22.6))
        assertEquals("0°C", formatTemperature(0.4))
        assertEquals("-3°C", formatTemperature(-3.2))
    }

    @Test
    fun `tempo decorrido menor que 1 minuto mostra AGORA`() {
        assertEquals("AGORA", formatElapsedSince(updatedAt = 1_000L, nowMillis = 1_000L + 30_000L))
    }

    @Test
    fun `tempo decorrido em minutos`() {
        val updatedAt = 0L
        val now = 45 * 60_000L
        assertEquals("HÁ 45MIN", formatElapsedSince(updatedAt, now))
    }

    @Test
    fun `tempo decorrido em horas e minutos`() {
        val updatedAt = 0L
        val now = (60 + 20) * 60_000L // 1h20
        assertEquals("HÁ 1H20", formatElapsedSince(updatedAt, now))
    }

    @Test
    fun `tempo decorrido em horas exatas nao mostra minutos`() {
        val updatedAt = 0L
        val now = 2 * 60 * 60_000L // 2h certas
        assertEquals("HÁ 2H", formatElapsedSince(updatedAt, now))
    }
}
