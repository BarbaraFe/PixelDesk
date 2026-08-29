package com.pixeldesk.weather

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** O que aconteceu na tentativa de atualizar o clima — a UI decide o que mostrar a partir disto. */
sealed class WeatherOutcome {
    /** Dado novo, recebido agora mesmo da API. */
    data class Fresh(val data: WeatherData) : WeatherOutcome()

    /** Sem internet ou API falhou, mas havia um clima válido salvo em cache. */
    data class Stale(val data: WeatherData) : WeatherOutcome()

    /** Sem internet/API falhou e não havia nenhum cache — nada para mostrar. */
    object Unavailable : WeatherOutcome()

    /** Nenhuma cidade configurada ainda. */
    object NotConfigured : WeatherOutcome()
}

/**
 * Único ponto de acesso ao clima para o restante do app (requisito 24: a UI não fala com
 * WeatherService/WeatherCache diretamente — só com este repositório).
 */
class WeatherRepository(context: Context) {

    private val appContext = context.applicationContext
    private val service = WeatherService()
    private val cache = WeatherCache(appContext)

    data class RefreshResult(
        val outcome: WeatherOutcome,
        // Coordenadas resolvidas nesta chamada (só quando uma geocodificação nova foi
        // feita) — quem chama deve persistir isso para não geocodificar de novo à toa.
        val resolvedLocation: WeatherService.GeocodeResult?
    )

    /**
     * Atualiza o clima para [cityQuery]. Se [knownLatitude]/[knownLongitude] já forem
     * conhecidos (cidade já geocodificada antes), pula a geocodificação — só volta a
     * geocodificar quando eles são nulos (cidade nova, ainda não resolvida).
     */
    suspend fun refresh(
        cityQuery: String,
        knownLatitude: Double?,
        knownLongitude: Double?
    ): RefreshResult = withContext(Dispatchers.IO) {
        if (cityQuery.isBlank()) {
            return@withContext RefreshResult(WeatherOutcome.NotConfigured, resolvedLocation = null)
        }

        if (!isOnline()) {
            return@withContext fallbackToCache()
        }

        val location = if (knownLatitude != null && knownLongitude != null) {
            WeatherService.GeocodeResult(knownLatitude, knownLongitude, displayName = "")
        } else {
            service.geocodeCity(cityQuery)
        }

        if (location == null) {
            return@withContext fallbackToCache()
        }

        val apiResult = service.fetchCurrentWeather(location.latitude, location.longitude)
        if (apiResult == null) {
            val fallback = fallbackToCache()
            // Mesmo com a busca de clima falhando, se a geocodificação deu certo agora,
            // vale a pena guardar as coordenadas para a próxima tentativa não precisar
            // geocodificar de novo.
            return@withContext fallback.copy(resolvedLocation = location.takeIf { knownLatitude == null })
        }

        val label = location.displayName.ifBlank { cityQuery }

        val data = WeatherData(
            temperature = apiResult.temperature,
            feelsLike = apiResult.feelsLike,
            minTemperature = apiResult.minTemperature,
            maxTemperature = apiResult.maxTemperature,
            condition = WeatherCondition.fromWmoCode(apiResult.weatherCode),
            locationLabel = label,
            updatedAt = System.currentTimeMillis()
        )

        cache.save(data)

        RefreshResult(
            outcome = WeatherOutcome.Fresh(data),
            resolvedLocation = location.takeIf { knownLatitude == null }
        )
    }

    private suspend fun fallbackToCache(): RefreshResult {
        val cached = cache.load()
        val outcome = if (cached != null) WeatherOutcome.Stale(cached) else WeatherOutcome.Unavailable
        return RefreshResult(outcome, resolvedLocation = null)
    }

    private fun isOnline(): Boolean {
        val connectivityManager =
            appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
