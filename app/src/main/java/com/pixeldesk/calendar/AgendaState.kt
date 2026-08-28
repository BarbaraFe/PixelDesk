package com.pixeldesk.calendar

/** O que o Dashboard deve destacar como "compromisso atual" a cada momento. */
sealed class AgendaHighlight {
    object NoEvents : AgendaHighlight()

    /** [simultaneousCount] = quantos OUTROS eventos também estão em andamento agora. */
    data class Ongoing(val event: CalendarEvent, val simultaneousCount: Int) : AgendaHighlight()

    data class Upcoming(val event: CalendarEvent) : AgendaHighlight()
}

/**
 * Regras de negócio da agenda — deliberadamente sem nenhuma dependência de Android, para
 * poder ser testada em JVM puro (ver AgendaStateTest).
 */
object AgendaState {

    /**
     * Decide o destaque do dashboard: prioriza um evento em andamento; senão, o próximo
     * evento futuro. Eventos de dia inteiro nunca viram destaque (não têm horário para
     * contagem regressiva) — aparecem só na agenda completa.
     *
     * Eventos simultâneos (requisito 25): escolhe o que começou primeiro como principal
     * e informa quantos outros também estão rolando, em vez de escolher arbitrariamente
     * ou quebrar.
     */
    fun computeHighlight(events: List<CalendarEvent>, nowMillis: Long): AgendaHighlight {
        val timed = events.filterNot { it.allDay }

        val ongoing = timed.filter { it.isOngoing(nowMillis) }
        if (ongoing.isNotEmpty()) {
            val primary = ongoing.minBy { it.startTime }
            return AgendaHighlight.Ongoing(primary, simultaneousCount = ongoing.size - 1)
        }

        val next = timed.filter { it.isUpcoming(nowMillis) }.minByOrNull { it.startTime }
        return if (next != null) AgendaHighlight.Upcoming(next) else AgendaHighlight.NoEvents
    }

    /** Eventos com horário, em ordem cronológica — para a tela de agenda completa. */
    fun timedEventsSorted(events: List<CalendarEvent>): List<CalendarEvent> =
        events.filterNot { it.allDay }.sortedBy { it.startTime }

    /** Eventos de dia inteiro do dia — mostrados separadamente (requisito 8). */
    fun allDayEvents(events: List<CalendarEvent>): List<CalendarEvent> =
        events.filter { it.allDay }

    /** Formata milissegundos restantes como "HH:MM:SS", como pedido nos mockups. */
    fun formatCountdown(remainingMillis: Long): String {
        val totalSeconds = (remainingMillis / 1000).coerceAtLeast(0)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return "%02d:%02d:%02d".format(hours, minutes, seconds)
    }

    /** Versão curta ("12 MIN", "1H30") usada no modo REPOUSO, onde o espaço é mínimo. */
    fun formatRemainingShort(remainingMillis: Long): String {
        val totalMinutes = (remainingMillis / 60_000).coerceAtLeast(0)
        return when {
            totalMinutes < 1 -> "MENOS DE 1 MIN"
            totalMinutes < 60 -> "$totalMinutes MIN"
            else -> {
                val hours = totalMinutes / 60
                val minutes = totalMinutes % 60
                if (minutes == 0L) "${hours}H" else "${hours}H$minutes"
            }
        }
    }
}
