package com.pixeldesk.spotify

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

/**
 * Orquestra o fluxo OAuth Authorization Code with PKCE do Spotify — nenhuma outra classe
 * do app fala com [SpotifyApiService] ou [SpotifyTokenRepository] para fins de
 * autenticação além desta.
 *
 * Fluxo:
 * 1. [buildAuthorizationUrl] gera verifier/state novos, salva como "pendentes" e retorna
 *    a URL para abrir no navegador.
 * 2. A usuária faz login no Spotify (fora do app).
 * 3. O Spotify redireciona para `pixeldesk://spotify/callback?code=...&state=...`,
 *    capturado pelo MainActivity e repassado para [handleRedirect].
 * 4. [handleRedirect] valida o `state` (proteção CSRF), troca o `code` pelos tokens, e
 *    salva tudo via [SpotifyTokenRepository] (nunca em texto simples).
 */
class SpotifyAuthManager(context: Context) {

    private val appContext = context.applicationContext
    private val api = SpotifyApiService()
    private val tokenRepository = SpotifyTokenRepository(appContext)

    private val _authState = MutableStateFlow(
        if (tokenRepository.load() != null) SpotifyAuthState.CONNECTED else SpotifyAuthState.NOT_CONNECTED
    )
    val authState: StateFlow<SpotifyAuthState> = _authState

    /** Gera um novo par verifier/challenge, salva como pendente, e retorna a URL para abrir no navegador. */
    fun buildAuthorizationUrl(): String? {
        if (!SpotifyConfig.isConfigured()) {
            _authState.value = SpotifyAuthState.ERROR
            return null
        }

        val verifier = SpotifyPkce.generateCodeVerifier()
        val challenge = SpotifyPkce.generateCodeChallenge(verifier)
        val state = SpotifyPkce.generateState()

        tokenRepository.savePendingAuth(verifier, state)
        _authState.value = SpotifyAuthState.CONNECTING

        return SpotifyPkce.buildAuthorizationUrl(
            clientId = SpotifyConfig.CLIENT_ID,
            redirectUri = SpotifyConfig.REDIRECT_URI,
            codeChallenge = challenge,
            scopes = SpotifyConfig.SCOPES,
            state = state
        )
    }

    /**
     * Processa o retorno do navegador. Trata explicitamente: usuária cancelou (sem
     * "code" na URI), `state` inválido/ausente (possível CSRF — descarta), e falha na
     * troca do código pelos tokens. Nunca lança exceção para quem chama.
     */
    suspend fun handleRedirect(uri: Uri): SpotifyAuthState {
        val pending = tokenRepository.loadPendingAuth()
        tokenRepository.clearPendingAuth()

        val error = uri.getQueryParameter("error")
        if (error != null) {
            // Ex.: "access_denied" quando a usuária cancela o login.
            _authState.value = SpotifyAuthState.NOT_CONNECTED
            return _authState.value
        }

        val code = uri.getQueryParameter("code")
        val returnedState = uri.getQueryParameter("state")

        if (pending == null || code.isNullOrBlank() || returnedState != pending.second) {
            _authState.value = SpotifyAuthState.ERROR
            return _authState.value
        }

        val (verifier, _) = pending

        return withContext(Dispatchers.IO) {
            when (val result = api.exchangeCodeForTokens(SpotifyConfig.CLIENT_ID, SpotifyConfig.REDIRECT_URI, code, verifier)) {
                is SpotifyApiService.ApiResult.Success -> {
                    val token = result.value
                    tokenRepository.save(
                        SpotifyTokenRepository.TokenSet(
                            accessToken = token.accessToken,
                            refreshToken = token.refreshToken ?: "",
                            expiresAtMillis = System.currentTimeMillis() + token.expiresInSeconds * 1_000L
                        )
                    )
                    _authState.value = SpotifyAuthState.CONNECTED
                    SpotifyAuthState.CONNECTED
                }
                else -> {
                    _authState.value = SpotifyAuthState.ERROR
                    SpotifyAuthState.ERROR
                }
            }
        }
    }

    /**
     * Retorna um access token válido, renovando via refresh token se necessário. Retorna
     * null se não houver conexão ou se o refresh falhar (nesse caso já marca
     * TOKEN_EXPIRED, pedindo nova autenticação).
     */
    suspend fun getValidAccessToken(): String? {
        val tokens = tokenRepository.load() ?: run {
            _authState.value = SpotifyAuthState.NOT_CONNECTED
            return null
        }

        if (!tokenRepository.isAccessTokenExpired(System.currentTimeMillis())) {
            return tokens.accessToken
        }

        return withContext(Dispatchers.IO) {
            when (val result = api.refreshAccessToken(SpotifyConfig.CLIENT_ID, tokens.refreshToken)) {
                is SpotifyApiService.ApiResult.Success -> {
                    val token = result.value
                    tokenRepository.updateAccessToken(
                        accessToken = token.accessToken,
                        expiresAtMillis = System.currentTimeMillis() + token.expiresInSeconds * 1_000L,
                        newRefreshToken = token.refreshToken
                    )
                    _authState.value = SpotifyAuthState.CONNECTED
                    token.accessToken
                }
                else -> {
                    // Refresh falhou: não insiste indefinidamente, pede nova autenticação.
                    tokenRepository.clear()
                    _authState.value = SpotifyAuthState.TOKEN_EXPIRED
                    null
                }
            }
        }
    }

    fun disconnect() {
        tokenRepository.clear()
        _authState.value = SpotifyAuthState.NOT_CONNECTED
    }

    /**
     * Força uma renovação mesmo que o access token local ainda pareça válido — usado
     * quando a API retorna 401 apesar disso (token revogado do lado do Spotify, por
     * exemplo). Se não houver refresh token para usar, marca TOKEN_EXPIRED.
     */
    suspend fun forceRefresh(): String? {
        val tokens = tokenRepository.load() ?: run {
            _authState.value = SpotifyAuthState.NOT_CONNECTED
            return null
        }

        return withContext(Dispatchers.IO) {
            when (val result = api.refreshAccessToken(SpotifyConfig.CLIENT_ID, tokens.refreshToken)) {
                is SpotifyApiService.ApiResult.Success -> {
                    val token = result.value
                    tokenRepository.updateAccessToken(
                        accessToken = token.accessToken,
                        expiresAtMillis = System.currentTimeMillis() + token.expiresInSeconds * 1_000L,
                        newRefreshToken = token.refreshToken
                    )
                    _authState.value = SpotifyAuthState.CONNECTED
                    token.accessToken
                }
                else -> {
                    tokenRepository.clear()
                    _authState.value = SpotifyAuthState.TOKEN_EXPIRED
                    null
                }
            }
        }
    }
}
