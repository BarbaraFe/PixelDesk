package com.pixeldesk.weather

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Acesso de baixo nível à API pública da Open-Meteo (https://open-meteo.com).
 *
 * Gratuita, sem chave de API, sem cadastro, sem cartão de crédito — uso não comercial
 * livre até 10.000 chamadas/dia (bem acima do necessário aqui, com atualização a cada
 * 30 minutos). Por isso não há segredo algum para gerenciar (requisito 27).
 *
 * Duas chamadas HTTP GET simples, cada uma retornando JSON puro:
 * - [geocodeCity]: nome de cidade → coordenadas (chamada só quando a cidade muda).
 * - [fetchCurrentWeather]: coordenadas → clima atual + mín/máx do dia.
 */
class WeatherService {

    data class GeocodeResult(val latitude: Double, val longitude: Double, val displayName: String)

    data class WeatherApiResult(
        val temperature: Double,
        val feelsLike: Double?,
        val minTemperature: Double?,
        val maxTemperature: Double?,
        val weatherCode: Int
    )

    /** Resolve um nome de cidade para coordenadas. Retorna null se não encontrar ou em caso de erro de rede. */
    fun geocodeCity(cityQuery: String): GeocodeResult? {
        val encoded = URLEncoder.encode(cityQuery, "UTF-8")
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=pt&format=json"
        val json = httpGetJson(url) ?: return null

        val results = json.optJSONArray("results") ?: return null
        if (results.length() == 0) return null

        val first = results.optJSONObject(0) ?: return null
        val name = first.optString("name", cityQuery)
        val admin1 = first.optString("admin1", "")
        val displayName = if (admin1.isNotBlank()) "$name, $admin1" else name

        if (!first.has("latitude") || !first.has("longitude")) return null

        return GeocodeResult(
            latitude = first.optDouble("latitude"),
            longitude = first.optDouble("longitude"),
            displayName = displayName
        )
    }

    /** Busca o clima atual e a mínima/máxima de hoje para as coordenadas informadas. */
    fun fetchCurrentWeather(latitude: Double, longitude: Double): WeatherApiResult? {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$latitude&longitude=$longitude" +
            "&current=temperature_2m,apparent_temperature,weather_code" +
            "&daily=temperature_2m_max,temperature_2m_min" +
            "&timezone=auto&forecast_days=1"

        val json = httpGetJson(url) ?: return null
        val current = json.optJSONObject("current") ?: return null

        if (!current.has("temperature_2m")) return null
        val temperature = current.optDouble("temperature_2m")

        val feelsLike = if (current.has("apparent_temperature")) current.optDouble("apparent_temperature") else null
        val weatherCode = current.optInt("weather_code", -1)

        val daily = json.optJSONObject("daily")
        val minTemp = daily?.optJSONArray("temperature_2m_min")?.takeIf { it.length() > 0 }?.optDouble(0)
        val maxTemp = daily?.optJSONArray("temperature_2m_max")?.takeIf { it.length() > 0 }?.optDouble(0)

        return WeatherApiResult(
            temperature = temperature,
            feelsLike = feelsLike,
            minTemperature = minTemp,
            maxTemperature = maxTemp,
            weatherCode = weatherCode
        )
    }

    /** GET simples com timeout curto; qualquer falha (rede, parsing, HTTP != 200) vira null. */
    private fun httpGetJson(urlString: String): JSONObject? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body)
        } catch (e: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}
