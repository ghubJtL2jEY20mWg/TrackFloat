package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.OverlayPreferencesRepository
import com.example.media.AppExitController
import com.example.media.FloatingMediaService
import com.example.media.MediaSessionCoordinator
import com.example.model.ActiveSessionSummary
import com.example.model.MediaPlaybackInfo
import com.example.model.OverlayConfig
import com.example.model.OverlayTextAlignment
import com.example.model.getDisplayWidthDp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SizePreset {
  COMPACT,
  STANDARD,
  LARGE,
}

class TrackFloatViewModel(application: Application) : AndroidViewModel(application) {

  private val appContext = application.applicationContext
  private val prefsRepository = OverlayPreferencesRepository(appContext)
  private val coordinator = MediaSessionCoordinator.getInstance(appContext)

  val config: StateFlow<OverlayConfig> =
    prefsRepository.configFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000L),
      initialValue = OverlayConfig.Default,
    )

  val playbackInfo: StateFlow<MediaPlaybackInfo> = coordinator.playbackInfo
  val isOverlayRunning: StateFlow<Boolean> = coordinator.isOverlayRunning
  val hasNotificationAccess: StateFlow<Boolean> = coordinator.hasNotificationAccess
  val externalSessions: StateFlow<List<ActiveSessionSummary>> = coordinator.externalSessions
  val pinnedPackage: StateFlow<String?> = coordinator.pinnedPackage

  private val _hasOverlayPermission = MutableStateFlow(Settings.canDrawOverlays(appContext))
  val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

  private val _maxDisplayWidthDp = MutableStateFlow(getDisplayWidthDp(appContext))
  val maxDisplayWidthDp: StateFlow<Float> = _maxDisplayWidthDp.asStateFlow()

  private val _statusMessageResId = MutableSharedFlow<Int>(extraBufferCapacity = 4)
  val statusMessageResId: SharedFlow<Int> = _statusMessageResId.asSharedFlow()

  fun refreshPermissionsAndSessions() {
    _hasOverlayPermission.value = Settings.canDrawOverlays(appContext)
    _maxDisplayWidthDp.value = getDisplayWidthDp(appContext)
    coordinator.checkNotificationAccess()
    coordinator.refreshExternalSessions()
  }

  fun pinExternalPackage(packageName: String?) {
    coordinator.pinExternalPackage(packageName)
  }

  fun setTitleTextSize(sizeSp: Float) {
    viewModelScope.launch { prefsRepository.updateTitleTextSize(sizeSp) }
  }

  fun setArtistTextSize(sizeSp: Float) {
    viewModelScope.launch { prefsRepository.updateArtistTextSize(sizeSp) }
  }

  fun setLinkTextSizes(linked: Boolean) {
    viewModelScope.launch { prefsRepository.updateLinkTextSizes(linked) }
  }

  fun setLineCount(lineCount: Int) {
    viewModelScope.launch { prefsRepository.updateLineCount(lineCount) }
  }

  fun setShowTitle(show: Boolean) {
    viewModelScope.launch { prefsRepository.updateShowTitle(show) }
  }

  fun setShowArtist(show: Boolean) {
    viewModelScope.launch { prefsRepository.updateShowArtist(show) }
  }

  fun setSwapTitleAndArtist(swapped: Boolean) {
    viewModelScope.launch { prefsRepository.updateSwapTitleAndArtist(swapped) }
  }

  fun setWordWrap(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.updateWordWrap(enabled) }
  }

  fun setWindowWidth(widthDp: Float) {
    val currentHeight = config.value.windowHeightDp
    viewModelScope.launch { prefsRepository.updateWindowSize(widthDp, currentHeight) }
  }

  fun setWindowHeight(heightDp: Float) {
    val currentWidth = config.value.windowWidthDp
    viewModelScope.launch { prefsRepository.updateWindowSize(currentWidth, heightDp) }
  }

  fun setTextAlignment(alignment: OverlayTextAlignment) {
    viewModelScope.launch { prefsRepository.updateTextAlignment(alignment) }
  }

  fun setBackgroundOpacity(opacity: Float) {
    viewModelScope.launch { prefsRepository.updateBackgroundOpacity(opacity) }
  }

  fun setCornerRadius(radiusDp: Float) {
    viewModelScope.launch { prefsRepository.updateCornerRadius(radiusDp) }
  }

  fun setOverlayMargin(marginDp: Float) {
    viewModelScope.launch { prefsRepository.updateOverlayMargin(marginDp) }
  }

  fun setShowWindowOutline(show: Boolean) {
    viewModelScope.launch { prefsRepository.updateShowWindowOutline(show) }
  }

  fun setShowTextOutline(show: Boolean) {
    viewModelScope.launch { prefsRepository.updateShowTextOutline(show) }
  }

  fun setClickThrough(enabled: Boolean) {
    viewModelScope.launch { prefsRepository.updateClickThrough(enabled) }
  }

  fun centerOverlayHorizontally() {
    viewModelScope.launch { prefsRepository.updateCenteredHorizontally(true) }
  }

  fun applyPreset(preset: SizePreset) {
    viewModelScope.launch {
      when (preset) {
        SizePreset.COMPACT ->
          prefsRepository.applyPreset(
            titleTextSizeSp = 13f,
            artistTextSizeSp = 11f,
            windowWidthDp = 200f,
            windowHeightDp = 60f,
            cornerRadiusDp = 12f,
          )
        SizePreset.STANDARD ->
          prefsRepository.applyPreset(
            titleTextSizeSp = 16f,
            artistTextSizeSp = 13f,
            windowWidthDp = 264f,
            windowHeightDp = 78f,
            cornerRadiusDp = 16f,
          )
        SizePreset.LARGE ->
          prefsRepository.applyPreset(
            titleTextSizeSp = 21f,
            artistTextSizeSp = 17f,
            windowWidthDp = 332f,
            windowHeightDp = 96f,
            cornerRadiusDp = 22f,
          )
      }
    }
  }

  fun resetDefaults() {
    viewModelScope.launch { prefsRepository.resetToDefaults() }
  }

  fun saveSettingsToUri(uri: Uri) {
    viewModelScope.launch {
      val saved =
        runCatching {
            val json = prefsRepository.exportToJson()
            withContext(Dispatchers.IO) {
              appContext.contentResolver.openOutputStream(uri, "wt")?.use { output ->
                output.write(json.toByteArray(Charsets.UTF_8))
                output.flush()
              } ?: error("Unable to open output stream")
            }
          }
          .isSuccess
      _statusMessageResId.tryEmit(
        if (saved) R.string.settings_saved_success else R.string.settings_save_error
      )
    }
  }

  fun restoreSettingsFromUri(uri: Uri) {
    viewModelScope.launch {
      val restored =
        runCatching {
            val rawJson =
              withContext(Dispatchers.IO) {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                  input.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Unable to open input stream")
              }
            prefsRepository.restoreFromJson(rawJson).getOrThrow()
          }
          .isSuccess
      _statusMessageResId.tryEmit(
        if (restored) R.string.settings_restored_success else R.string.settings_restore_error
      )
    }
  }

  fun togglePlayPause() {
    coordinator.togglePlayPause()
    syncNotificationIfRunning()
  }

  fun skipToNext() {
    coordinator.dispatchTransportNext()
    syncNotificationIfRunning()
  }

  fun skipToPrevious() {
    coordinator.dispatchTransportPrevious()
    syncNotificationIfRunning()
  }

  fun startFloatingOverlay() {
    refreshPermissionsAndSessions()
    if (!Settings.canDrawOverlays(appContext)) return
    val intent =
      Intent(appContext, FloatingMediaService::class.java).apply {
        action = FloatingMediaService.ACTION_SHOW_OVERLAY
      }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      appContext.startForegroundService(intent)
    } else {
      appContext.startService(intent)
    }
  }

  fun stopFloatingOverlay() {
    val intent =
      Intent(appContext, FloatingMediaService::class.java).apply {
        action = FloatingMediaService.ACTION_HIDE_OVERLAY
      }
    appContext.startService(intent)
  }

  fun exitAppCompletely() {
    AppExitController.exitAppCompletely(appContext)
  }

  private fun syncNotificationIfRunning() {
    if (isOverlayRunning.value) {
      val intent =
        Intent(appContext, FloatingMediaService::class.java).apply {
          action = FloatingMediaService.ACTION_SYNC_NOTIFICATION
        }
      appContext.startService(intent)
    }
  }
}
