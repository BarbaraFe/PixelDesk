package com.pixeldesk.calendar

/**
 * Evento de calendário, já traduzido para um modelo próprio do PixelDesk.
 *
 * A UI e o ViewModel nunca tocam em `android.provider.CalendarContract` ou `Cursor`
 * diretamente — só em [CalendarEvent], montado por [CalendarManager].
 */
data class CalendarEvent(
    val id: Long,
    val title: String,
    val startTime: Long,
    val endTime: Long,
    val allDay: Boolean,
    val calendarName: String?
) {
    /** true se [nowMillis] está entre o início (inclusive) e o fim (exclusive) do evento. */
    fun isOngoing(nowMillis: Long): Boolean = !allDay && nowMillis >= startTime && nowMillis < endTime

    /** true se o evento ainda não começou. */
    fun isUpcoming(nowMillis: Long): Boolean = !allDay && nowMillis < startTime

    /** true se o evento já terminou. */
    fun isFinished(nowMillis: Long): Boolean = !allDay && nowMillis >= endTime
}
