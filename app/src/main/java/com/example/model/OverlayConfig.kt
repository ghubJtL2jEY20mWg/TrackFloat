package com.example.model

import android.content.Context
import android.media.session.PlaybackState
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager

enum class OverlayTextAlignment(val labelResName: String) {
  LEFT("Left"),
  CENTER("Center"),
  RIGHT("Right"),
}

data class OverlayConfig(
  val titleTextSizeSp: Float = 16f,
  val artistTextSizeSp: Float = 13f,
  val linkTextSizes: Boolean = false,
  val lineCount: Int = 2,
  val showTitle: Boolean = true,
  val showArtist: Boolean = true,
  val swapTitleAndArtist: Boolean = false,
  val wordWrap: Boolean = false,
  val windowWidthDp: Float = 264f,
  val windowHeightDp: Float = 78f,
  val overlayMarginDp: Float = 8f,
  val textAlignment: OverlayTextAlignment = OverlayTextAlignment.LEFT,
  val backgroundOpacity: Float = 0.90f,
  val cornerRadiusDp: Float = 16f,
  val showWindowOutline: Boolean = true,
  val showTextOutline: Boolean = true,
  val clickThrough: Boolean = false,
  val isCenteredHorizontally: Boolean = true,
  val overlayX: Int = 48,
  val overlayY: Int = 200,
) {
  companion object {
    val Default = OverlayConfig()
    const val MIN_TEXT_SIZE_SP = 8f
    const val MAX_TEXT_SIZE_SP = 28f
    const val MIN_LINE_COUNT = 1
    const val MAX_LINE_COUNT = 2
    const val MIN_WIDTH_DP = 20f
    const val MAX_WIDTH_DP = 1600f
    const val MIN_HEIGHT_DP = 20f
    const val MAX_HEIGHT_DP = 100f
    const val MIN_MARGIN_DP = 0f
    const val MAX_MARGIN_DP = 24f
    const val MIN_OPACITY = 0.0f
    const val MAX_OPACITY = 1.0f
    const val MIN_CORNER_RADIUS_DP = 0f
    const val MAX_CORNER_RADIUS_DP = 28f
  }
}

fun getDisplayWidthDp(context: Context): Float {
  val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
  val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
  val widthPx =
    if (wm != null) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        wm.maximumWindowMetrics.bounds.width()
      } else {
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(dm)
        dm.widthPixels
      }
    } else {
      context.resources.displayMetrics.widthPixels
    }
  return (widthPx / density).coerceAtLeast(200f)
}

data class TrackItem(
  val id: String,
  val title: String,
  val artist: String,
  val album: String,
  val durationMs: Long,
)

data class MediaPlaybackInfo(
  val title: String = "",
  val artist: String = "",
  val album: String = "",
  val playbackState: Int = PlaybackState.STATE_NONE,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val isPlaying: Boolean = false,
  val sourceAppName: String = "",
  val sourcePackageName: String = "",
  val isExternalSession: Boolean = false,
  val lastUpdatedMs: Long = 0L,
)

data class ActiveSessionSummary(
  val packageName: String,
  val appName: String,
  val title: String,
  val artist: String,
  val isPlaying: Boolean,
)
