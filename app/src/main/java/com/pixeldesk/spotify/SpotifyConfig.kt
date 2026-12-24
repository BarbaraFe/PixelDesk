package com.pixeldesk.spotify

import com.pixeldesk.BuildConfig
import android.content.Context

/**
 * Client ID e Redirect URI vêm do `local.properties` (nunca commitado — já está no
 * `.gitignore` padrão do Android), injetados via `BuildConfig` (ver app/build.gradle.kts).
 * Client ID não é secreto por natureza (é público em qualquer app OAuth), mas mesmo
 * assim não fica hardcoded no código-fonte, para cada desenvolvedora poder usar seu
 * próprio app Spotify sem editar `.kt`. O Client Secret nunca é usado (fluxo PKCE).
 */
object SpotifyConfig {

    val CLIENT_ID: String get() = BuildConfig.SPOTIFY_CLIENT_ID
    val REDIRECT_URI: String get() = BuildConfig.SPOTIFY_REDIRECT_URI

    /** Escopos mínimos necessários — só leitura por padrão; modify-playback-state habilita os controles. */
    val SCOPES = listOf(
        "user-read-playback-state",
        "user-read-currently-playing",
        "user-modify-playback-state"
    )

    // A personal build may not have a repository variable. Store only the public
    // app identifier locally, separate from the encrypted OAuth token store.
    fun clientId(context: Context): String = CLIENT_ID.ifBlank {
        context.getSharedPreferences("spotify_app", Context.MODE_PRIVATE)
            .getString("client_id", null).orEmpty()
    }

    fun validId(value: String): Boolean = value.matches(Regex("[0-9a-fA-F]{32}"))

    fun saveId(context: Context, value: String) {
        require(validId(value))
        context.getSharedPreferences("spotify_app", Context.MODE_PRIVATE)
            .edit().putString("client_id", value).apply()
    }
}
