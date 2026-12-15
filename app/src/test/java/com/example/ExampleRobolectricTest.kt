package com.example

import android.content.Context
import android.media.session.PlaybackState
import androidx.test.core.app.ApplicationProvider
import com.example.data.OverlayPreferencesRepository
import com.example.media.MediaSessionCoordinator
import com.example.model.OverlayTextAlignment
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("unCute Floating Song Title", appName)
  }

  @Test
  fun `media session coordinator tracks metadata and playback state in real time`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val coordinator = MediaSessionCoordinator.getInstance(context)

    coordinator.updateCustomTrack(title = "Nightcall", artist = "Kavinsky")
    shadowOf(android.os.Looper.getMainLooper()).idle()

    val updated = coordinator.playbackInfo.value
    assertEquals("Nightcall", updated.title)
    assertEquals("Kavinsky", updated.artist)

    coordinator.play()
    shadowOf(android.os.Looper.getMainLooper()).idle()
    assertTrue(coordinator.playbackInfo.value.isPlaying)
    assertEquals(PlaybackState.STATE_PLAYING, coordinator.playbackInfo.value.playbackState)

    coordinator.pause()
    shadowOf(android.os.Looper.getMainLooper()).idle()
    assertFalse(coordinator.playbackInfo.value.isPlaying)
    assertEquals(PlaybackState.STATE_PAUSED, coordinator.playbackInfo.value.playbackState)
  }

  @Test
  fun `overlay preferences repository persists configuration updates`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = OverlayPreferencesRepository(context)

    repo.updateTitleTextSize(22f)
    repo.updateArtistTextSize(11f)
    repo.updateWindowSize(widthDp = 412f, heightDp = 96f)
    repo.updateTextAlignment(OverlayTextAlignment.CENTER)
    repo.updateBackgroundOpacity(0.65f)
    repo.updateClickThrough(true)
    repo.updateCenteredHorizontally(true)

    val config = repo.configFlow.first()
    assertEquals(22f, config.titleTextSizeSp, 0.01f)
    assertEquals(11f, config.artistTextSizeSp, 0.01f)
    assertEquals(412f, config.windowWidthDp, 0.01f)
    assertEquals(96f, config.windowHeightDp, 0.01f)
    assertEquals(OverlayTextAlignment.CENTER, config.textAlignment)
    assertEquals(0.65f, config.backgroundOpacity, 0.01f)
    assertTrue(config.clickThrough)
    assertTrue(config.isCenteredHorizontally)
  }

  @Test
  fun `overlay preferences repository exports and restores settings json`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = OverlayPreferencesRepository(context)

    repo.updateTitleTextSize(19f)
    repo.updateArtistTextSize(12f)
    repo.updateWindowSize(widthDp = 280f, heightDp = 42f)
    repo.updateTextAlignment(OverlayTextAlignment.RIGHT)
    repo.updateBackgroundOpacity(0.55f)
    repo.updateCornerRadius(10f)
    repo.updateShowPlaybackIndicator(false)
    repo.updateClickThrough(true)
    repo.updateOverlayPosition(x = 32, y = 140, centeredHorizontally = false)

    val exportedJson = repo.exportToJson()

    repo.resetToDefaults()
    val resetConfig = repo.configFlow.first()
    assertEquals(16f, resetConfig.titleTextSizeSp, 0.01f)
    assertFalse(resetConfig.clickThrough)

    val restoreResult = repo.restoreFromJson(exportedJson)
    assertTrue(restoreResult.isSuccess)

    val restored = repo.configFlow.first()
    assertEquals(19f, restored.titleTextSizeSp, 0.01f)
    assertEquals(12f, restored.artistTextSizeSp, 0.01f)
    assertEquals(280f, restored.windowWidthDp, 0.01f)
    assertEquals(42f, restored.windowHeightDp, 0.01f)
    assertEquals(OverlayTextAlignment.RIGHT, restored.textAlignment)
    assertEquals(0.55f, restored.backgroundOpacity, 0.01f)
    assertEquals(10f, restored.cornerRadiusDp, 0.01f)
    assertFalse(restored.showPlaybackIndicator)
    assertTrue(restored.clickThrough)
    assertFalse(restored.isCenteredHorizontally)
    assertEquals(32, restored.overlayX)
    assertEquals(140, restored.overlayY)

    assertTrue(repo.restoreFromJson("{}").isFailure)
    assertTrue(repo.restoreFromJson("not-json").isFailure)
  }
}
