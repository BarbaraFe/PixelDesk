package com.pixeldesk.spotify

import com.pixeldesk.media.MediaPlaybackStatus
import com.pixeldesk.spotify.SpotifyApiService.ApiResult
import org.junit.Assert.*
import org.junit.Test

class SpotifyPlaybackTest {
    private val api = SpotifyApiService()
    private val track = """{"is_playing":true,"progress_ms":1234,"item":{"name":"Teste","duration_ms":9000,
        "artists":[{"name":"A"},{"name":"B"}],"album":{"images":[{"url":"cover"}]}}}"""

    @Test fun readsTitleArtistsCoverAndProgress() {
        val response = requireNotNull(api.parsePlayerState(track))
        val state = playbackSnapshot(response, 55L)
        assertTrue(state.isPlaying)
        assertEquals("Teste", state.title)
        assertEquals("A, B", state.artist)
        assertEquals("cover", state.artworkUrl)
        assertEquals(1234L, state.progressMillis)
        assertEquals(MediaPlaybackStatus.PAUSED, playbackSnapshot(response.copy(isPlaying = false), 60L).status)
    }

    @Test fun emptyPlayerKeepsConnectedPanelVisible() {
        val state = playbackSnapshot(null, 10L)
        assertTrue(state.hasVisibleContent)
        assertFalse(state.isAvailable)
    }

    @Test fun fallsBackOnceWhenPlaybackIsMissing() {
        val expected = ApiResult.Success(api.parsePlayerState(track))
        assertEquals(expected, api.withCurrentlyPlayingFallback(ApiResult.Success(null)) { expected })
        assertEquals(expected, api.withCurrentlyPlayingFallback(ApiResult.HttpError(403)) { expected })
        assertSame(expected, api.withCurrentlyPlayingFallback(expected) { error("duplicate request") })
    }

    @Test fun noFallbackOnThrottleOrExpiredSession() {
        assertEquals(ApiResult.RateLimited(45), api.withCurrentlyPlayingFallback(ApiResult.RateLimited(45)) { error("retry") })
        assertEquals(ApiResult.HttpError(401), api.withCurrentlyPlayingFallback(ApiResult.HttpError(401)) { error("retry") })
    }
}
