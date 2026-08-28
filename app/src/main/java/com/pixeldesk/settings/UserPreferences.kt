package com.pixeldesk.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pixeldesk.config.AppConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pixeldesk_settings")

/**
 * Camada de persistência das configurações do PixelDesk.
 *
 * Usa DataStore Preferences (sem banco de dados, como pedido para a 0.2). Os valores
 * ficam gravados em disco pelo Android e sobrevivem ao fechamento do app, à recriação
 * da Activity e a reinicializações do aparelho.
 */
class UserPreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_BRIGHTNESS = floatPreferencesKey("active_brightness")
        val REST_BRIGHTNESS = floatPreferencesKey("rest_brightness")
        val REST_AFTER_MS = longPreferencesKey("rest_after_ms")
        val NIGHT_MODE_ENABLED = booleanPreferencesKey("night_mode_enabled")
        val CALENDAR_PERMISSION_REQUESTED = booleanPreferencesKey("calendar_permission_requested")
    }

    /** Emite a configuração atual sempre que algo muda; começa com os defaults da 0.1. */
    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            activeBrightness = prefs[Keys.ACTIVE_BRIGHTNESS] ?: AppConfig.DEFAULT_ACTIVE_BRIGHTNESS,
            restBrightness = prefs[Keys.REST_BRIGHTNESS] ?: AppConfig.DEFAULT_REST_BRIGHTNESS,
            restAfterMs = prefs[Keys.REST_AFTER_MS] ?: AppConfig.DEFAULT_REST_AFTER_MS,
            nightModeEnabled = prefs[Keys.NIGHT_MODE_ENABLED] ?: false,
            calendarPermissionRequested = prefs[Keys.CALENDAR_PERMISSION_REQUESTED] ?: false
        )
    }

    suspend fun setActiveBrightness(value: Float) {
        val clamped = value.coerceIn(AppConfig.MIN_ACTIVE_BRIGHTNESS, AppConfig.MAX_ACTIVE_BRIGHTNESS)
        context.dataStore.edit { it[Keys.ACTIVE_BRIGHTNESS] = clamped }
    }

    suspend fun setRestBrightness(value: Float) {
        val clamped = value.coerceIn(AppConfig.MIN_REST_BRIGHTNESS, AppConfig.MAX_REST_BRIGHTNESS)
        context.dataStore.edit { it[Keys.REST_BRIGHTNESS] = clamped }
    }

    suspend fun setRestAfterMs(value: Long) {
        context.dataStore.edit { it[Keys.REST_AFTER_MS] = value }
    }

    suspend fun setNightModeEnabled(value: Boolean) {
        context.dataStore.edit { it[Keys.NIGHT_MODE_ENABLED] = value }
    }

    suspend fun setCalendarPermissionRequested(value: Boolean) {
        context.dataStore.edit { it[Keys.CALENDAR_PERMISSION_REQUESTED] = value }
    }
}
