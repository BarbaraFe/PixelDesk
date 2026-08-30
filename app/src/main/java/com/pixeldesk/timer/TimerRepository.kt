package com.pixeldesk.timer

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.timerDataStore: DataStore<Preferences> by preferencesDataStore(name = "pixeldesk_timer")

/**
 * Persistência do timer — DataStore próprio, separado de UserPreferences (configurações)
 * e WeatherCache (clima), para não misturar responsabilidades (mesmo princípio já usado
 * no calendário e no clima).
 *
 * O que é salvo é justamente o que permite reconstruir o estado certo depois do app
 * fechar: o horário final esperado (timestamp absoluto) quando RUNNING, e o tempo
 * restante congelado quando PAUSED — nunca "só o contador".
 */
class TimerRepository(context: Context) {

    private val dataStore = context.applicationContext.timerDataStore

    private object Keys {
        val ID = longPreferencesKey("timer_id")
        val DURATION_MS = longPreferencesKey("timer_duration_ms")
        val END_TIME_MS = longPreferencesKey("timer_end_time_ms")
        val REMAINING_MS = longPreferencesKey("timer_remaining_ms")
        val STATUS = stringPreferencesKey("timer_status")
    }

    val timer: Flow<DeskTimer> = dataStore.data.map { prefs ->
        val statusName = prefs[Keys.STATUS] ?: TimerStatus.IDLE.name
        DeskTimer(
            id = prefs[Keys.ID] ?: 0L,
            durationMillis = prefs[Keys.DURATION_MS] ?: 0L,
            endTimeMillis = prefs[Keys.END_TIME_MS],
            remainingMillis = prefs[Keys.REMAINING_MS] ?: 0L,
            status = runCatching { TimerStatus.valueOf(statusName) }.getOrDefault(TimerStatus.IDLE)
        )
    }

    suspend fun save(timer: DeskTimer) {
        dataStore.edit { prefs ->
            prefs[Keys.ID] = timer.id
            prefs[Keys.DURATION_MS] = timer.durationMillis
            if (timer.endTimeMillis != null) {
                prefs[Keys.END_TIME_MS] = timer.endTimeMillis
            } else {
                prefs.remove(Keys.END_TIME_MS)
            }
            prefs[Keys.REMAINING_MS] = timer.remainingMillis
            prefs[Keys.STATUS] = timer.status.name
        }
    }
}
