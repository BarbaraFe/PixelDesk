package com.pixeldesk.planner

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class DeskTaskTest {
    private val date = LocalDate.of(2026, 12, 28)
    private val task = DeskTask("id", "Estudar", "QA", date, true)

    @Test fun weeklyFromStartOnly() {
        assertFalse(task.occursOn(date.minusWeeks(1)))
        assertTrue(task.occursOn(date))
        assertFalse(task.occursOn(date.plusDays(1)))
        assertTrue(task.occursOn(date.plusWeeks(1)))
        assertFalse(task.copy(weekly = false).occursOn(date.plusWeeks(1)))
    }

    @Test fun completionIsIndependentForEachWeek() {
        val next = date.plusWeeks(1)
        val both = task.toggle(date).toggle(next)
        assertEquals(setOf(next), both.toggle(date).completed)
        assertEquals(task, task.toggle(date.plusDays(1)))
    }
}
