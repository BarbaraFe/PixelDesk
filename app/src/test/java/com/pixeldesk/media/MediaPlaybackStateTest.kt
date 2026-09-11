package com.pixeldesk.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaPlaybackStateTest {

    @Test
    fun `sem midia nao esta disponivel nem tocando`() {
        val state = MediaPlaybackState()
        assertFalse(state.isAvailable)
        assertFalse(state.isPlaying)
    }

    @Test
    fun `carregando nao conta como disponivel`() {
        val state = MediaPlaybackState(status = MediaPlaybackStatus.LOADING)
        assertFalse(state.isAvailable)
        assertTrue(state.hasVisibleContent)
    }

    @Test
    fun `erro nao conta como disponivel`() {
        val state = MediaPlaybackState(status = MediaPlaybackStatus.ERROR)
        assertFalse(state.isAvailable)
        assertTrue(state.hasVisibleContent)
    }

    @Test
    fun `sem midia nao tem conteudo visivel`() {
        val state = MediaPlaybackState()
        assertFalse(state.hasVisibleContent)
    }

    @Test
    fun `tocando esta disponivel e tocando`() {
        val state = MediaPlaybackState(status = MediaPlaybackStatus.PLAYING)
        assertTrue(state.isAvailable)
        assertTrue(state.isPlaying)
    }

    @Test
    fun `pausada esta disponivel mas nao tocando`() {
        val state = MediaPlaybackState(status = MediaPlaybackStatus.PAUSED)
        assertTrue(state.isAvailable)
        assertFalse(state.isPlaying)
    }

    @Test
    fun `titulo ausente permite tratamento pela UI sem quebrar`() {
        val state = MediaPlaybackState(status = MediaPlaybackStatus.PLAYING, title = null)
        assertTrue(state.isAvailable)
        assertEquals(null, state.title)
    }
}
