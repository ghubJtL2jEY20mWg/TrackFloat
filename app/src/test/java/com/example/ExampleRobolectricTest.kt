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
  fun `read app name string and package name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("unCute Floating Song Title", appName)
    assertEquals("com.uncute.floatingsongtitle", context.packageName)
  }

  @Test
  fun `media session coordinator tracks metadata and playback state in real time`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val coordinator = MediaSessionCoordinator.getInstance(context)

    coordinator.updateCustomTrack(title = "  Nightcall   Live  ", artist = "  Kavinsky   Feat  ")
    shadowOf(android.os.Looper.getMainLooper()).idle()

    val updated = coordinator.playbackInfo.value
    assertEquals("Nightcall Live", updated.title)
    assertEquals("Kavinsky Feat", updated.artist)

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

    repo.updateLinkTextSizes(false)
    repo.updateTitleTextSize(22f)
    repo.updateArtistTextSize(11f)
    repo.updateLineCount(1)
    repo.updateShowTitle(true)
    repo.updateShowArtist(false)
    repo.updateSwapTitleAndArtist(true)
    repo.updateWordWrap(true)
    repo.updateWindowSize(widthDp = 20f, heightDp = 96f)
    repo.updateOverlayMargin(14f)
    repo.updateTextAlignment(OverlayTextAlignment.CENTER)
    repo.updateBackgroundOpacity(0.0f)
    repo.updateShowWindowOutline(false)
    repo.updateShowTextOutline(false)
    repo.updateClickThrough(true)
    repo.updateCenteredHorizontally(true)

    val config = repo.configFlow.first()
    assertEquals(22f, config.titleTextSizeSp, 0.01f)
    assertEquals(11f, config.artistTextSizeSp, 0.01f)
    assertEquals(1, config.lineCount)
    assertTrue(config.showTitle)
    assertFalse(config.showArtist)
    assertTrue(config.swapTitleAndArtist)
    assertTrue(config.wordWrap)
    assertEquals(20f, config.windowWidthDp, 0.01f)
    assertEquals(96f, config.windowHeightDp, 0.01f)
    assertEquals(14f, config.overlayMarginDp, 0.01f)
    assertEquals(OverlayTextAlignment.CENTER, config.textAlignment)
    assertEquals(0.0f, config.backgroundOpacity, 0.01f)
    assertFalse(config.showWindowOutline)
    assertFalse(config.showTextOutline)
    assertTrue(config.clickThrough)
    assertTrue(config.isCenteredHorizontally)

    // Turning off the only visible field automatically enables the other
    repo.updateShowTitle(false)
    val flippedVisibility = repo.configFlow.first()
    assertFalse(flippedVisibility.showTitle)
    assertTrue(flippedVisibility.showArtist)

    repo.updateLinkTextSizes(true)
    val linked = repo.configFlow.first()
    assertTrue(linked.linkTextSizes)
    assertEquals(22f, linked.artistTextSizeSp, 0.01f)

    repo.updateTitleTextSize(18f)
    val linkedResized = repo.configFlow.first()
    assertEquals(18f, linkedResized.titleTextSizeSp, 0.01f)
    assertEquals(18f, linkedResized.artistTextSizeSp, 0.01f)
  }

  @Test
  fun `overlay preferences repository exports and restores settings json`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = OverlayPreferencesRepository(context)

    repo.updateLinkTextSizes(false)
    repo.updateTitleTextSize(19f)
    repo.updateArtistTextSize(12f)
    repo.updateLineCount(1)
    repo.updateShowTitle(true)
    repo.updateShowArtist(false)
    repo.updateSwapTitleAndArtist(true)
    repo.updateWordWrap(true)
    repo.updateWindowSize(widthDp = 24f, heightDp = 42f)
    repo.updateOverlayMargin(2f)
    repo.updateTextAlignment(OverlayTextAlignment.RIGHT)
    repo.updateBackgroundOpacity(0.0f)
    repo.updateCornerRadius(10f)
    repo.updateShowWindowOutline(false)
    repo.updateShowTextOutline(false)
    repo.updateClickThrough(true)
    repo.updateOverlayPosition(x = 32, y = 140, centeredHorizontally = false)

    val exportedJson = repo.exportToJson()

    repo.resetToDefaults()
    val resetConfig = repo.configFlow.first()
    assertEquals(16f, resetConfig.titleTextSizeSp, 0.01f)
    assertEquals(2, resetConfig.lineCount)
    assertTrue(resetConfig.showTitle)
    assertTrue(resetConfig.showArtist)
    assertFalse(resetConfig.swapTitleAndArtist)
    assertFalse(resetConfig.wordWrap)
    assertEquals(8f, resetConfig.overlayMarginDp, 0.01f)
    assertFalse(resetConfig.clickThrough)
    assertTrue(resetConfig.showWindowOutline)
    assertTrue(resetConfig.showTextOutline)

    val restoreResult = repo.restoreFromJson(exportedJson)
    assertTrue(restoreResult.isSuccess)

    val restored = repo.configFlow.first()
    assertEquals(19f, restored.titleTextSizeSp, 0.01f)
    assertEquals(12f, restored.artistTextSizeSp, 0.01f)
    assertFalse(restored.linkTextSizes)
    assertEquals(1, restored.lineCount)
    assertTrue(restored.showTitle)
    assertFalse(restored.showArtist)
    assertTrue(restored.swapTitleAndArtist)
    assertTrue(restored.wordWrap)
    assertEquals(24f, restored.windowWidthDp, 0.01f)
    assertEquals(42f, restored.windowHeightDp, 0.01f)
    assertEquals(2f, restored.overlayMarginDp, 0.01f)
    assertEquals(OverlayTextAlignment.RIGHT, restored.textAlignment)
    assertEquals(0.0f, restored.backgroundOpacity, 0.01f)
    assertEquals(10f, restored.cornerRadiusDp, 0.01f)
    assertFalse(restored.showWindowOutline)
    assertFalse(restored.showTextOutline)
    assertTrue(restored.clickThrough)
    assertFalse(restored.isCenteredHorizontally)
    assertEquals(32, restored.overlayX)
    assertEquals(140, restored.overlayY)

    assertTrue(repo.restoreFromJson("{}").isFailure)
    assertTrue(repo.restoreFromJson("not-json").isFailure)
  }
}
