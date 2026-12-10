package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.player.PlayerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlaybackLifecycleTest {

    @Test
    fun `stopAndClearPlayback resets player state and clears queue`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val playerManager = PlayerManager.getInstance(context)

        // Invoke stopAndClearPlayback
        playerManager.stopAndClearPlayback()

        val state = playerManager.playerState.value
        assertFalse(state.isPlaying)
        assertNull(state.currentSong)
        assertEquals(0, state.queue.size)
        assertEquals(0f, state.currentPositionSeconds, 0.01f)
        assertEquals(0, playerManager.exoPlayer.mediaItemCount)
    }

    @Test
    fun `release resets player instance so next getInstance returns new healthy player`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val firstManager = PlayerManager.getInstance(context)

        // Release first instance (simulating app close)
        firstManager.release()

        // Next getInstance must create a fresh, non-null, healthy instance
        val secondManager = PlayerManager.getInstance(context)
        assertNotNull(secondManager)
        assertNotNull(secondManager.exoPlayer)
        assertEquals(0, secondManager.exoPlayer.mediaItemCount)
        assertFalse(secondManager.playerState.value.isPlaying)
    }

    @Test
    fun `updateSongLikedState updates current song and queue reactive state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val playerManager = PlayerManager.getInstance(context)

        val testSong = com.example.data.model.Song(
            id = "test-123",
            title = "Test Song",
            artist = "Test Artist",
            isLiked = false
        )

        playerManager.playSong(testSong, listOf(testSong))
        assertEquals(false, playerManager.playerState.value.currentSong?.isLiked)

        // Like song
        playerManager.updateSongLikedState("test-123", true)
        assertEquals(true, playerManager.playerState.value.currentSong?.isLiked)
        assertEquals(true, playerManager.playerState.value.queue.firstOrNull()?.isLiked)

        // Unlike song
        playerManager.updateSongLikedState("test-123", false)
        assertEquals(false, playerManager.playerState.value.currentSong?.isLiked)

        playerManager.stopAndClearPlayback()
    }

    @Test
    fun `cancelSleepTimer clears active sleep timer minutes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val playerManager = PlayerManager.getInstance(context)

        playerManager.startSleepTimer(15)
        assertEquals(15, playerManager.playerState.value.sleepTimerMinutesLeft)

        playerManager.cancelSleepTimer()
        assertNull(playerManager.playerState.value.sleepTimerMinutesLeft)
    }
}
