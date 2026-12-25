package com.pixeldesk.spotify

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Acesso de baixo nível à Spotify Web API (https://developer.spotify.com/documentation/web-api).
 *
 * Mesma filosofia do `WeatherService`: `HttpURLConnection` + `org.json`, sem biblioteca
 * de rede nova. Nenhum método aqui lê nem escreve nada além do necessário — token
 * exchange/refresh, estado de reprodução, e os quatro comandos de transporte.
 */
class SpotifyApiService {

    sealed class ApiResult<out T> {
        data class Success<T>(val value: T) : ApiResult<T>()
        data class RateLimited(val retryAfterSeconds: Int?) : ApiResult<Nothing>()
        data class HttpError(val code: Int) : ApiResult<Nothing>()
        object NetworkError : ApiResult<Nothing>()
    }

    data class TokenResponse(
        val accessToken: String,
        val refreshToken: String?,
        val expiresInSeconds: Int
    )

    /** Troca o authorization code (do redirect) por access+refresh tokens. Nunca envia client_secret (PKCE). */
    fun exchangeCodeForTokens(
        clientId: String,
        redirectUri: String,
        code: String,
        codeVerifier: String
    ): ApiResult<TokenResponse> {
        val body = formBody(
            "grant_type" to "authorization_code",
            "code" to code,
            "redirect_uri" to redirectUri,
            "client_id" to clientId,
            "code_verifier" to codeVerifier
        )
        return postToken(body)
    }

    /** Troca um refresh token por um novo access token (o Spotify pode ou não devolver um novo refresh token). */
    fun refreshAccessToken(clientId: String, refreshToken: String): ApiResult<TokenResponse> {
        val body = formBody(
            "grant_type" to "refresh_token",
            "refresh_token" to refreshToken,
            "client_id" to clientId
        )
        return postToken(body)
    }

    data class PlayerStateResponse(
        val isPlaying: Boolean,
        val progressMs: Long,
        val durationMs: Long,
        val title: String?,
        val artist: String?,
        val album: String?,
        val artworkUrl: String?,
        val deviceName: String?
    )

    /** GET /me/player — estado de reprodução, conteúdo atual, dispositivo ativo. */
    fun getPlayerState(accessToken: String): ApiResult<PlayerStateResponse?> {
        val primary = readPlayer(accessToken, "player")
        return withCurrentlyPlayingFallback(primary) {
            readPlayer(accessToken, "player/currently-playing")
        }
    }

    internal fun withCurrentlyPlayingFallback(
        primary: ApiResult<PlayerStateResponse?>,
        fallback: () -> ApiResult<PlayerStateResponse?>
    ): ApiResult<PlayerStateResponse?> {
        val missing = primary is ApiResult.Success && primary.value?.title.isNullOrBlank()
        val denied = primary is ApiResult.HttpError && primary.code == 403
        if (!missing && !denied) return primary
        val alternate = fallback()
        return if (denied && alternate is ApiResult.Success && alternate.value == null) primary else alternate
    }

    private fun readPlayer(accessToken: String, path: String): ApiResult<PlayerStateResponse?> {
        val connection = openConnection("https://api.spotify.com/v1/me/$path", "GET", accessToken) ?: return ApiResult.NetworkError

        return try {
            when (val code = connection.responseCode) {
                // 204 = sem dispositivo ativo/nenhuma reprodução — não é erro.
                204 -> ApiResult.Success(null)
                200 -> {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    ApiResult.Success(parsePlayerState(body))
                }
                401 -> ApiResult.HttpError(401)
                403 -> ApiResult.HttpError(403)
                429 -> ApiResult.RateLimited(connection.getHeaderField("Retry-After")?.toIntOrNull())
                else -> ApiResult.HttpError(code)
            }
        } catch (e: Exception) {
            ApiResult.NetworkError
        } finally {
            connection.disconnect()
        }
    }

    fun play(accessToken: String): ApiResult<Unit> = sendCommand("https://api.spotify.com/v1/me/player/play", "PUT", accessToken)
    fun pause(accessToken: String): ApiResult<Unit> = sendCommand("https://api.spotify.com/v1/me/player/pause", "PUT", accessToken)
    fun next(accessToken: String): ApiResult<Unit> = sendCommand("https://api.spotify.com/v1/me/player/next", "POST", accessToken)
    fun previous(accessToken: String): ApiResult<Unit> = sendCommand("https://api.spotify.com/v1/me/player/previous", "POST", accessToken)

    private fun sendCommand(url: String, method: String, accessToken: String): ApiResult<Unit> {
        val connection = openConnection(url, method, accessToken) ?: return ApiResult.NetworkError
        return try {
            connection.outputStream.use { }
            when (val code = connection.responseCode) {
                in 200..299 -> ApiResult.Success(Unit)
                401 -> ApiResult.HttpError(401)
                403 -> ApiResult.HttpError(403) // ex.: conta não-Premium, ou controle indisponível no dispositivo atual
                429 -> ApiResult.RateLimited(connection.getHeaderField("Retry-After")?.toIntOrNull())
                else -> ApiResult.HttpError(code)
            }
        } catch (e: Exception) {
            ApiResult.NetworkError
        } finally {
            connection.disconnect()
        }
    }

    internal fun parsePlayerState(body: String): PlayerStateResponse? {
        if (body.isBlank()) return null
        val json = JSONObject(body)
        val item = json.optJSONObject("item") ?: return PlayerStateResponse(
            isPlaying = json.optBoolean("is_playing", false),
            progressMs = json.optLong("progress_ms", 0L),
            durationMs = 0L,
            title = null,
            artist = null,
            album = null,
            artworkUrl = null,
            deviceName = json.optJSONObject("device")?.optString("name")
        )

        val artists = item.optJSONArray("artists")
        val artistName = if (artists != null && artists.length() > 0) {
            (0 until artists.length()).joinToString(", ") { i -> artists.getJSONObject(i).optString("name") }
        } else null

        val album = item.optJSONObject("album")
        val images = album?.optJSONArray("images") ?: item.optJSONArray("images")
        val artworkUrl = if (images != null && images.length() > 0) images.getJSONObject(0).optString("url") else null

        return PlayerStateResponse(
            isPlaying = json.optBoolean("is_playing", false),
            progressMs = json.optLong("progress_ms", 0L),
            durationMs = item.optLong("duration_ms", 0L),
            title = item.optString("name", "").takeIf { it.isNotBlank() },
            artist = artistName ?: item.optJSONObject("show")?.optString("name"),
            album = album?.optString("name")?.takeIf { it.isNotBlank() },
            artworkUrl = artworkUrl,
            deviceName = json.optJSONObject("device")?.optString("name")
        )
    }

    private fun postToken(body: String): ApiResult<TokenResponse> {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL("https://accounts.spotify.com/api/token").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            }
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

            when (val code = connection.responseCode) {
                200 -> {
                    val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(responseBody)
                    ApiResult.Success(
                        TokenResponse(
                            accessToken = json.getString("access_token"),
                            refreshToken = json.optString("refresh_token", "").takeIf { it.isNotBlank() },
                            expiresInSeconds = json.optInt("expires_in", 3600)
                        )
                    )
                }
                429 -> ApiResult.RateLimited(connection.getHeaderField("Retry-After")?.toIntOrNull())
                else -> ApiResult.HttpError(code)
            }
        } catch (e: Exception) {
            ApiResult.NetworkError
        } finally {
            connection?.disconnect()
        }
    }

    private fun openConnection(url: String, method: String, accessToken: String): HttpURLConnection? {
        return try {
            (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Authorization", "Bearer $accessToken")
                if (method == "PUT" || method == "POST") {
                    doOutput = true
                    setFixedLengthStreamingMode(0)
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun formBody(vararg pairs: Pair<String, String>): String =
        pairs.joinToString("&") { (key, value) -> "$key=${URLEncoder.encode(value, "UTF-8")}" }
}
