package com.pixeldesk.weather

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherConditionTest {

    @Test
    fun `codigo 0 e ceu limpo`() {
        assertEquals(WeatherCondition.CLEAR, WeatherCondition.fromWmoCode(0))
    }

    @Test
    fun `codigos 1 e 2 sao parcialmente nublado`() {
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCondition.fromWmoCode(1))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCondition.fromWmoCode(2))
    }

    @Test
    fun `codigo 3 e nublado`() {
        assertEquals(WeatherCondition.CLOUDY, WeatherCondition.fromWmoCode(3))
        assertEquals("NUBLADO", WeatherCondition.fromWmoCode(3).label)
    }

    @Test
    fun `codigos de neblina`() {
        assertEquals(WeatherCondition.FOG, WeatherCondition.fromWmoCode(45))
        assertEquals(WeatherCondition.FOG, WeatherCondition.fromWmoCode(48))
    }

    @Test
    fun `codigos de chuva`() {
        listOf(61, 63, 65, 66, 67, 80, 81, 82).forEach { code ->
            assertEquals("codigo $code deveria ser RAIN", WeatherCondition.RAIN, WeatherCondition.fromWmoCode(code))
        }
    }

    @Test
    fun `codigos de tempestade`() {
        listOf(95, 96, 99).forEach { code ->
            assertEquals(WeatherCondition.THUNDERSTORM, WeatherCondition.fromWmoCode(code))
        }
    }

    @Test
    fun `codigos de neve`() {
        listOf(71, 73, 75, 77, 85, 86).forEach { code ->
            assertEquals(WeatherCondition.SNOW, WeatherCondition.fromWmoCode(code))
        }
    }

    @Test
    fun `codigo desconhecido cai em UNKNOWN`() {
        assertEquals(WeatherCondition.UNKNOWN, WeatherCondition.fromWmoCode(-1))
        assertEquals(WeatherCondition.UNKNOWN, WeatherCondition.fromWmoCode(999))
    }
}
