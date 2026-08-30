package com.pixeldesk.timer

import org.junit.Assert.assertEquals
import org.junit.Test

class TimerFormatTest {

    @Test
    fun `formata minutos e segundos com zero a esquerda`() {
        assertEquals("24:59", formatTimerRemaining(24 * 60_000L + 59_000L))
        assertEquals("00:05", formatTimerRemaining(5_000L))
        assertEquals("00:00", formatTimerRemaining(0L))
    }

    @Test
    fun `nunca fica negativo`() {
        assertEquals("00:00", formatTimerRemaining(-5_000L))
    }

    @Test
    fun `formata horas quando a duracao passa de 1h`() {
        assertEquals("1:00:00", formatTimerRemaining(60 * 60_000L))
        assertEquals("1:05:09", formatTimerRemaining(65 * 60_000L + 9_000L))
    }
}
