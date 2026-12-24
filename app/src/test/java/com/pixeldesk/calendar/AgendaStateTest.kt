package com.pixeldesk.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgendaStateTest {

    private fun event(
        id: Long = 1L,
        title: String = "EVENTO",
        start: Long,
        end: Long,
        allDay: Boolean = false
    ) = CalendarEvent(id = id, title = title, startTime = start, endTime = end, allDay = allDay, calendarName = null)

    @Test
    fun `agenda vazia resulta em SEM MAIS COMPROMISSOS`() {
        val highlight = AgendaState.computeHighlight(emptyList(), nowMillis = 1_000L)
        assertEquals(AgendaHighlight.NoEvents, highlight)
    }

    @Test
    fun `proximo evento calcula contagem regressiva correta`() {
        // agora = 15:00, evento = 16:00 -> COMEÇA EM 01:00:00
        val now = 15 * 3_600_000L
        val eventStart = 16 * 3_600_000L
        val ev = event(start = eventStart, end = eventStart + 1_800_000L)

        val highlight = AgendaState.computeHighlight(listOf(ev), now)

        assertTrue(highlight is AgendaHighlight.Upcoming)
        val remaining = (highlight as AgendaHighlight.Upcoming).event.startTime - now
        assertEquals("01:00:00", AgendaState.formatCountdown(remaining))
    }

    @Test
    fun `evento em andamento mostra TERMINA EM correto`() {
        // evento 15:00 -> 16:00, agora = 15:30 -> TERMINA EM 00:30:00
        val start = 15 * 3_600_000L
        val end = 16 * 3_600_000L
        val now = start + 1_800_000L
        val ev = event(start = start, end = end)

        val highlight = AgendaState.computeHighlight(listOf(ev), now)

        assertTrue(highlight is AgendaHighlight.Ongoing)
        val ongoing = highlight as AgendaHighlight.Ongoing
        assertEquals(ev, ongoing.event)
        assertEquals("00:30:00", AgendaState.formatCountdown(ongoing.event.endTime - now))
    }

    @Test
    fun `evento terminado nao aparece como proximo`() {
        val now = 20 * 3_600_000L
        val finished = event(start = 10 * 3_600_000L, end = 11 * 3_600_000L)

        val highlight = AgendaState.computeHighlight(listOf(finished), now)

        assertEquals(AgendaHighlight.NoEvents, highlight)
    }

    @Test
    fun `eventos aparecem ordenados cronologicamente`() {
        val now = 0L
        val evTarde = event(id = 1, title = "TARDE", start = 5_000L, end = 6_000L)
        val evManha = event(id = 2, title = "MANHA", start = 1_000L, end = 2_000L)
        val evMeioDia = event(id = 3, title = "MEIO-DIA", start = 3_000L, end = 4_000L)

        val sorted = AgendaState.timedEventsSorted(listOf(evTarde, evManha, evMeioDia))

        assertEquals(listOf("MANHA", "MEIO-DIA", "TARDE"), sorted.map { it.title })
    }

    @Test
    fun `evento de dia inteiro e tratado separadamente e nao vira destaque`() {
        val now = 12 * 3_600_000L
        val allDay = event(start = 0L, end = 24 * 3_600_000L, allDay = true)
        val timed = event(start = 15 * 3_600_000L, end = 16 * 3_600_000L)

        val highlight = AgendaState.computeHighlight(listOf(allDay, timed), now)
        assertTrue(highlight is AgendaHighlight.Upcoming)
        assertEquals(timed, (highlight as AgendaHighlight.Upcoming).event)

        assertEquals(listOf(allDay), AgendaState.allDayEvents(listOf(allDay, timed)))
        assertEquals(listOf(timed), AgendaState.timedEventsSorted(listOf(allDay, timed)))
    }

    @Test
    fun `eventos simultaneos nao quebram e informam quantos outros estao acontecendo`() {
        val start = 10 * 3_600_000L
        val end = 11 * 3_600_000L
        val now = start + 100_000L

        val ev1 = event(id = 1, title = "PRIMEIRO", start = start, end = end)
        val ev2 = event(id = 2, title = "SEGUNDO", start = start, end = end)
        val ev3 = event(id = 3, title = "TERCEIRO", start = start, end = end)

        val highlight = AgendaState.computeHighlight(listOf(ev2, ev1, ev3), now)

        assertTrue(highlight is AgendaHighlight.Ongoing)
        val ongoing = highlight as AgendaHighlight.Ongoing
        assertEquals(2, ongoing.simultaneousCount)
    }

    @Test
    fun `formatCountdown nunca fica negativo`() {
        assertEquals("00:00:00", AgendaState.formatCountdown(-5_000L))
    }

    @Test fun filterByCalendarIdEvenWithDuplicateNames() {
        val one = CalendarEvent(1L, "A", 1L, 2L, false, "Agenda", 11L)
        val two = one.copy(id = 2L, calendarId = 12L)
        val items = listOf(one, two)
        assertEquals(items, items.forCalendars(null))
        assertEquals(listOf(two), items.forCalendars(setOf(12L)))
        assertEquals(emptyList<CalendarEvent>(), items.forCalendars(emptySet()))
    }
}
