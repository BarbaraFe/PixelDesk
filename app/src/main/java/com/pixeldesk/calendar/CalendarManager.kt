package com.pixeldesk.calendar

import android.content.ContentUris
import android.content.Context
import android.provider.CalendarContract
import java.time.LocalDate
import java.time.ZoneId

/**
 * Acesso de baixo nível ao Calendar Provider do Android.
 *
 * Usa `CalendarContract.Instances` (não `CalendarContract.Events` diretamente) porque a
 * tabela de Instances já expande eventos recorrentes automaticamente para o intervalo de
 * tempo consultado — não precisamos implementar nenhuma lógica própria de recorrência
 * (requisito 14).
 *
 * Lê só as colunas necessárias para o dashboard (requisito 3): nada de participantes,
 * anexos ou descrição completa.
 */
class CalendarManager(private val context: Context) {

    /** Consulta os eventos cujo intervalo cruza o dia [date] (fuso horário local do aparelho). */
    fun queryEventsForDay(date: LocalDate = LocalDate.now()): List<CalendarEvent> {
        val zone = ZoneId.systemDefault()
        val startMillis = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMillis = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            CalendarContract.Instances.DELETED
        )

        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, startMillis)
        ContentUris.appendId(uriBuilder, endMillis)
        val uri = uriBuilder.build()

        val events = mutableListOf<CalendarEvent>()

        context.contentResolver.query(
            uri,
            projection,
            null,
            null,
            "${CalendarContract.Instances.BEGIN} ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
            val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
            val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
            val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
            val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
            val calNameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
            val deletedIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DELETED)

            while (cursor.moveToNext()) {
                // Eventos excluídos não devem aparecer (requisito 24).
                if (cursor.getInt(deletedIdx) != 0) continue

                val rawTitle = cursor.getString(titleIdx)
                val title = if (rawTitle.isNullOrBlank()) "EVENTO SEM TÍTULO" else rawTitle

                events.add(
                    CalendarEvent(
                        id = cursor.getLong(idIdx),
                        title = title,
                        startTime = cursor.getLong(beginIdx),
                        endTime = cursor.getLong(endIdx),
                        allDay = cursor.getInt(allDayIdx) != 0,
                        calendarName = cursor.getString(calNameIdx)
                    )
                )
            }
        }

        return events
    }
}
