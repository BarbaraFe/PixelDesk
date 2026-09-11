package com.pixeldesk.spotify

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Guarda os tokens do Spotify (access + refresh) de forma segura, usando
 * EncryptedSharedPreferences (Jetpack Security) — nunca em texto simples, nunca em
 * DataStore comum (que não é criptografado), e nunca em log/README/mensagem de erro.
 *
 * O PixelDesk nunca guarda o Client Secret — o fluxo PKCE não usa nenhum.
 */
class SpotifyTokenRepository(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "pixeldesk_spotify_tokens",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    data class TokenSet(
        val accessToken: String,
        val refreshToken: String,
        val expiresAtMillis: Long
    )

    fun save(tokens: TokenSet) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, tokens.accessToken)
            .putString(KEY_REFRESH_TOKEN, tokens.refreshToken)
            .putLong(KEY_EXPIRES_AT, tokens.expiresAtMillis)
            .apply()
    }

    /** Atualiza só o access token (usado após um refresh bem-sucedido, que pode ou não trazer um novo refresh token). */
    fun updateAccessToken(accessToken: String, expiresAtMillis: Long, newRefreshToken: String? = null) {
        val editor = prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putLong(KEY_EXPIRES_AT, expiresAtMillis)
        if (newRefreshToken != null) {
            editor.putString(KEY_REFRESH_TOKEN, newRefreshToken)
        }
        editor.apply()
    }

    fun load(): TokenSet? {
        val access = prefs.getString(KEY_ACCESS_TOKEN, null) ?: return null
        val refresh = prefs.getString(KEY_REFRESH_TOKEN, null) ?: return null
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L)
        return TokenSet(access, refresh, expiresAt)
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    fun isAccessTokenExpired(nowMillis: Long): Boolean {
        val tokens = load() ?: return true
        // Considera expirado um pouco antes do prazo real, para dar folga a chamadas em voo.
        return nowMillis >= (tokens.expiresAtMillis - EXPIRY_SAFETY_MARGIN_MS)
    }

    /**
     * Guarda o code_verifier/state enquanto a usuária está no navegador fazendo login —
     * precisa sobreviver mesmo se o processo do app for encerrado nesse meio-tempo
     * (comum em aparelhos com pouca RAM, como o Galaxy A11). Não é um segredo de longo
     * prazo (só tem valor durante esta troca), mas ainda assim fica no armazenamento
     * criptografado, por consistência.
     */
    fun savePendingAuth(codeVerifier: String, state: String) {
        prefs.edit()
            .putString(KEY_PENDING_VERIFIER, codeVerifier)
            .putString(KEY_PENDING_STATE, state)
            .apply()
    }

    fun loadPendingAuth(): Pair<String, String>? {
        val verifier = prefs.getString(KEY_PENDING_VERIFIER, null) ?: return null
        val state = prefs.getString(KEY_PENDING_STATE, null) ?: return null
        return verifier to state
    }

    fun clearPendingAuth() {
        prefs.edit()
            .remove(KEY_PENDING_VERIFIER)
            .remove(KEY_PENDING_STATE)
            .apply()
    }

    private companion object {
        const val KEY_ACCESS_TOKEN = "access_token"
        const val KEY_REFRESH_TOKEN = "refresh_token"
        const val KEY_EXPIRES_AT = "expires_at"
        const val KEY_PENDING_VERIFIER = "pending_code_verifier"
        const val KEY_PENDING_STATE = "pending_state"
        const val EXPIRY_SAFETY_MARGIN_MS = 30_000L
    }
}
