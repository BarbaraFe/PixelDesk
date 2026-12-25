package com.pixeldesk.planner

import java.time.LocalDate

data class DeskTask(
    val id: String,
    val title: String,
    val category: String,
    val start: LocalDate,
    val weekly: Boolean,
    val completed: Set<LocalDate> = emptySet()
) {
    fun occursOn(date: LocalDate): Boolean =
        date == start || (weekly && date > start && date.dayOfWeek == start.dayOfWeek)

    fun toggle(date: LocalDate): DeskTask {
        if (!occursOn(date)) return this
        return copy(completed = if (date in completed) completed - date else completed + date)
    }
}
