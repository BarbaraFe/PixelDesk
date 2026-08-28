package com.pixeldesk.calendar

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarEventTest {

    private fun timedEvent(start: Long, end: Long) =
        CalendarEvent(id = 1L, title = "EVENTO", startTime = start, endTime = end, allDay = false, calendarName = null)

    @Test
    fun `evento esta em andamento quando agora esta entre inicio e fim`() {
        val ev = timedEvent(start = 1_000L, end = 2_000L)
        assertTrue(ev.isOngoing(1_500L))
        assertFalse(ev.isOngoing(999L))
        assertFalse(ev.isOngoing(2_000L)) // fim é exclusivo
    }

    @Test
    fun `evento e futuro antes do inicio`() {
        val ev = timedEvent(start = 1_000L, end = 2_000L)
        assertTrue(ev.isUpcoming(500L))
        assertFalse(ev.isUpcoming(1_000L))
    }

    @Test
    fun `evento esta terminado apos o fim`() {
        val ev = timedEvent(start = 1_000L, end = 2_000L)
        assertTrue(ev.isFinished(2_000L))
        assertTrue(ev.isFinished(3_000L))
        assertFalse(ev.isFinished(1_500L))
    }

    @Test
    fun `evento de dia inteiro nunca e ongoing upcoming ou finished`() {
        val allDay = CalendarEvent(
            id = 1L,
            title = "FERIADO",
            startTime = 0L,
            endTime = 86_400_000L,
            allDay = true,
            calendarName = null
        )
        assertFalse(allDay.isOngoing(1_000L))
        assertFalse(allDay.isUpcoming(1_000L))
        assertFalse(allDay.isFinished(1_000L))
    }
}
