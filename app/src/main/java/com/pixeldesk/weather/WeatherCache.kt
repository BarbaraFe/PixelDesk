package com.pixeldesk.weather

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.firstOrNull

private val Context.weatherCacheDataStore: DataStore<Preferences> by preferencesDataStore(name = "pixeldesk_weather_cache")

/**
 * Guarda somente o ÚLTIMO clima válido recebido — não um histórico (requisito 16: "não
 * armazenar histórico desnecessário"). Usado como fallback quando não há internet ou a
 * API falha, para o dashboard continuar mostrando algo em vez de sumir com o clima.
 *
 * DataStore próprio (separado de [com.pixeldesk.settings.UserPreferences]) para manter o
 * módulo de clima isolado, como o de calendário (requisito 24).
 */
class WeatherCache(private val context: Context) {

    private object Keys {
        val TEMPERATURE = doublePreferencesKey("temperature")
        val FEELS_LIKE = doublePreferencesKey("feels_like")
        val MIN_TEMP = doublePreferencesKey("min_temperature")
        val MAX_TEMP = doublePreferencesKey("max_temperature")
        val CONDITION = stringPreferencesKey("condition")
        val LOCATION_LABEL = stringPreferencesKey("location_label")
        val UPDATED_AT = longPreferencesKey("updated_at")
    }

    suspend fun save(data: WeatherData) {
        context.weatherCacheDataStore.edit { prefs ->
            prefs[Keys.TEMPERATURE] = data.temperature
            if (data.feelsLike != null) prefs[Keys.FEELS_LIKE] = data.feelsLike else prefs.remove(Keys.FEELS_LIKE)
            if (data.minTemperature != null) prefs[Keys.MIN_TEMP] = data.minTemperature else prefs.remove(Keys.MIN_TEMP)
            if (data.maxTemperature != null) prefs[Keys.MAX_TEMP] = data.maxTemperature else prefs.remove(Keys.MAX_TEMP)
            prefs[Keys.CONDITION] = data.condition.name
            prefs[Keys.LOCATION_LABEL] = data.locationLabel
            prefs[Keys.UPDATED_AT] = data.updatedAt
        }
    }

    suspend fun load(): WeatherData? {
        val prefs = context.weatherCacheDataStore.data.firstOrNull() ?: return null
        val temperature = prefs[Keys.TEMPERATURE] ?: return null
        val conditionName = prefs[Keys.CONDITION] ?: return null
        val locationLabel = prefs[Keys.LOCATION_LABEL] ?: return null
        val updatedAt = prefs[Keys.UPDATED_AT] ?: return null

        return WeatherData(
            temperature = temperature,
            feelsLike = prefs[Keys.FEELS_LIKE],
            minTemperature = prefs[Keys.MIN_TEMP],
            maxTemperature = prefs[Keys.MAX_TEMP],
            condition = runCatching { WeatherCondition.valueOf(conditionName) }.getOrDefault(WeatherCondition.UNKNOWN),
            locationLabel = locationLabel,
            updatedAt = updatedAt
        )
    }
}
