package com.pixeldesk.spotify

/** Estado da conexão com o Spotify. A UI nunca vê tokens — só este estado. */
enum class SpotifyAuthState {
    NOT_CONNECTED,
    CONNECTING,
    CONNECTED,
    TOKEN_EXPIRED,
    ERROR
}
