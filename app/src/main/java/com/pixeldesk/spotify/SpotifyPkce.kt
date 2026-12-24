package com.pixeldesk.spotify

import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Implementação do PKCE (Proof Key for Code Exchange) usado pelo fluxo OAuth do Spotify.
 * Deliberadamente sem nenhuma dependência de Android — só `java.security`/`java.util`,
 * então é testável em JVM puro (ver SpotifyPkceTest).
 *
 * O PixelDesk NUNCA guarda um Client Secret (requisito de segurança): PKCE existe
 * exatamente para permitir OAuth seguro em apps públicos (mobile/desktop) sem precisar
 * de um segredo embutido no APK.
 */
@OptIn(ExperimentalEncodingApi::class)
object SpotifyPkce {

    private const val VERIFIER_LENGTH = 64
    private const val ALLOWED_CHARS =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"

    /** Gera um code_verifier aleatório de 64 caracteres (dentro do intervalo 43–128 exigido pela RFC 7636). */
    fun generateCodeVerifier(random: SecureRandom = SecureRandom()): String {
        return buildString(VERIFIER_LENGTH) {
            repeat(VERIFIER_LENGTH) {
                append(ALLOWED_CHARS[random.nextInt(ALLOWED_CHARS.length)])
            }
        }
    }

    /** code_challenge = BASE64URL(SHA-256(code_verifier)), sem padding — exatamente como a RFC exige. */
    fun generateCodeChallenge(codeVerifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(codeVerifier.toByteArray(Charsets.US_ASCII))
        return Base64.UrlSafe.encode(digest).trimEnd('=')
    }

    /** Monta a URL de autorização do Spotify com os parâmetros do PKCE. */
    fun buildAuthorizationUrl(
        clientId: String,
        redirectUri: String,
        codeChallenge: String,
        scopes: List<String>,
        state: String
    ): String {
        val encodedRedirect = java.net.URLEncoder.encode(redirectUri, "UTF-8")
        val encodedScopes = java.net.URLEncoder.encode(scopes.joinToString(" "), "UTF-8")
        val encodedState = java.net.URLEncoder.encode(state, "UTF-8")

        return "https://accounts.spotify.com/authorize" +
            "?client_id=$clientId" +
            "&response_type=code" +
            "&redirect_uri=$encodedRedirect" +
            "&code_challenge_method=S256" +
            "&code_challenge=$codeChallenge" +
            "&scope=$encodedScopes" +
            "&state=$encodedState"
    }

    /** Gera um valor aleatório para o parâmetro `state` (proteção contra CSRF no retorno do OAuth). */
    fun generateState(random: SecureRandom = SecureRandom()): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return Base64.UrlSafe.encode(bytes).trimEnd('=')
    }
}
