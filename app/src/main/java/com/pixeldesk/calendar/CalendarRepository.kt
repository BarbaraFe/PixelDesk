package com.pixeldesk.calendar

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Único ponto de acesso ao calendário para o restante do app (requisito 22: a UI não
 * fala com ContentResolver diretamente).
 *
 * Importante: o PixelDesk não usa nenhuma API própria do Google Calendar nem acessa a
 * internet para isso — lê só o que o Android já sincronizou localmente via Calendar
 * Provider (requisito 27).
 */
class CalendarRepository(private val context: Context) {

    private val manager = CalendarManager(context)

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Busca os eventos de hoje. Uma chamada pontual (I/O), executada em Dispatchers.IO —
     * quem decide a frequência com que isso é chamado é o ViewModel (requisito 11: nada
     * de polling agressivo).
     */
    suspend fun getTodayEvents(): List<CalendarEvent> {
        if (!hasPermission()) return emptyList()
        return withContext(Dispatchers.IO) {
            manager.queryEventsForDay(LocalDate.now())
        }
    }

    suspend fun sources(): List<CalendarSource> = withContext(Dispatchers.IO) {
        if (hasPermission()) manager.sources() else emptyList()
    }
}
