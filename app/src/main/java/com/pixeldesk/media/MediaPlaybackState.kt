package com.pixeldesk.media

/**
 * Estado da mídia em reprodução, já traduzido para um modelo próprio do PixelDesk — a UI
 * nunca fala com a Spotify Web API (nem com nenhum outro provider futuro) diretamente,
 * só com isto.
 *
 * 0.6 FIX: [artworkUrl] substitui o antigo `Bitmap` — a capa agora vem por URL da Web
 * API, carregada pela UI via Coil (com cache/placeholder/erro próprios da biblioteca).
 *
 * [progressMillis]/[progressUpdatedAtMillis] são os dois campos que permitem estimar a
 * posição "ao vivo" entre uma consulta e outra, sem precisar consultar a API a cada
 * segundo (ver [computeLivePosition] em MediaFormat.kt) — mesmo princípio já usado no
 * timer (horário absoluto, nunca um contador que decrementa sozinho).
 */
data class MediaPlaybackState(
    val status: MediaPlaybackStatus = MediaPlaybackStatus.NO_MEDIA,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val durationMillis: Long = 0L,
    val progressMillis: Long = 0L,
    val progressUpdatedAtMillis: Long = 0L,
    val artworkUrl: String? = null,
    val deviceName: String? = null,
    val lastUpdatedMillis: Long = 0L,
    val message: String? = null
) {
    val isAvailable: Boolean get() = status == MediaPlaybackStatus.PLAYING || status == MediaPlaybackStatus.PAUSED
    val isPlaying: Boolean get() = status == MediaPlaybackStatus.PLAYING

    /**
     * true sempre que [MediaSection] tem algo para desenhar (inclusive LOADING/ERROR) —
     * diferente de [isAvailable], que só é true com uma música de verdade tocando/pausada.
     * Os layouts usam isto para decidir se reservam espaço para o bloco de mídia no modo
     * ATIVO; o modo REPOUSO continua usando [isAvailable] (não mostra LOADING/ERROR lá).
     */
    val hasVisibleContent: Boolean get() = status != MediaPlaybackStatus.NO_MEDIA || message != null
}
