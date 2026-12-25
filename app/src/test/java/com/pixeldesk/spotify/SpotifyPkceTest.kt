package com.pixeldesk.spotify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom

class SpotifyPkceTest {
    @Test
    fun rfc7636AppendixB() {
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
            SpotifyPkce.generateCodeChallenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"))
    }


    @Test
    fun `code verifier tem tamanho dentro do exigido pela RFC 7636 (43 a 128)`() {
        val verifier = SpotifyPkce.generateCodeVerifier()
        assertTrue(verifier.length in 43..128)
    }

    @Test
    fun `code verifier usa apenas caracteres permitidos`() {
        val verifier = SpotifyPkce.generateCodeVerifier()
        val allowed = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~".toSet()
        assertTrue(verifier.all { it in allowed })
    }

    @Test
    fun `dois code verifiers gerados sao diferentes`() {
        val a = SpotifyPkce.generateCodeVerifier()
        val b = SpotifyPkce.generateCodeVerifier()
        assertFalse(a == b)
    }

    @Test
    fun `code challenge e deterministico para o mesmo verifier`() {
        val verifier = "abcDEF123-._~abcDEF123-._~abcDEF123-._~abcDEF123-._~abcDEF12"
        val challengeA = SpotifyPkce.generateCodeChallenge(verifier)
        val challengeB = SpotifyPkce.generateCodeChallenge(verifier)
        assertEquals(challengeA, challengeB)
    }

    @Test
    fun `code challenge nao contem caracteres de padding base64 padrao`() {
        val verifier = SpotifyPkce.generateCodeVerifier()
        val challenge = SpotifyPkce.generateCodeChallenge(verifier)
        // Base64URL sem padding: nunca deve conter '+', '/' ou '='.
        assertFalse(challenge.contains("+"))
        assertFalse(challenge.contains("/"))
        assertFalse(challenge.contains("="))
    }

    @Test
    fun `url de autorizacao contem os parametros obrigatorios do PKCE`() {
        val url = SpotifyPkce.buildAuthorizationUrl(
            clientId = "abc123",
            redirectUri = "pixeldesk://spotify/callback",
            codeChallenge = "challenge-value",
            scopes = listOf("user-read-playback-state", "user-modify-playback-state"),
            state = "state-value"
        )

        assertTrue(url.startsWith("https://accounts.spotify.com/authorize"))
        assertTrue(url.contains("client_id=abc123"))
        assertTrue(url.contains("response_type=code"))
        assertTrue(url.contains("code_challenge_method=S256"))
        assertTrue(url.contains("code_challenge=challenge-value"))
        assertTrue(url.contains("state=state-value"))
        // Nunca deve haver client_secret em nenhuma URL do fluxo PKCE.
        assertFalse(url.contains("client_secret"))
    }

    @Test
    fun `state gerado tem entropia (nao vazio e varia entre chamadas)`() {
        val a = SpotifyPkce.generateState()
        val b = SpotifyPkce.generateState()
        assertTrue(a.isNotBlank())
        assertFalse(a == b)
    }

    @Test
    fun `geracao e reprodutivel com um random com seed fixa (para depuracao)`() {
        val verifierA = SpotifyPkce.generateCodeVerifier(SecureRandom.getInstance("SHA1PRNG").apply { setSeed(42L) })
        val verifierB = SpotifyPkce.generateCodeVerifier(SecureRandom.getInstance("SHA1PRNG").apply { setSeed(42L) })
        assertEquals(verifierA, verifierB)
    }
}
