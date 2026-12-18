package com.example.media

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat
import com.example.model.ActiveSessionSummary
import com.example.model.MediaPlaybackInfo
import com.example.model.TrackItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Tracks real-time playback state and metadata from external media player apps via
 * MediaSessionManager + MediaNotificationListenerService + MediaController.Callback,
 * with a built-in test MediaSession fallback when no external session is active.
 */
class MediaSessionCoordinator private constructor(context: Context) {

  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val mainHandler = Handler(Looper.getMainLooper())
  private val mediaSessionManager: MediaSessionManager? =
    appContext.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
  private val listenerComponent =
    ComponentName(appContext, MediaNotificationListenerService::class.java)

  val sampleTracks: List<TrackItem> =
    listOf(
      TrackItem(
        id = "t1",
        title = "Midnight City",
        artist = "M83",
        album = "Hurry Up, We're Dreaming",
        durationMs = 243_000L,
      ),
      TrackItem(
        id = "t2",
        title = "Instant Crush",
        artist = "Daft Punk ft. Julian Casablancas",
        album = "Random Access Memories",
        durationMs = 337_000L,
      ),
      TrackItem(
        id = "t3",
        title = "Everything In Its Right Place",
        artist = "Radiohead",
        album = "Kid A",
        durationMs = 251_000L,
      ),
      TrackItem(
        id = "t4",
        title = "Genesis",
        artist = "Grimes",
        album = "Visions",
        durationMs = 255_000L,
      ),
    )

  private var currentTrackIndex = 0
  private var currentTrack: TrackItem = sampleTracks[0]
  private var currentPositionMs = 0L
  private var currentLocalState = PlaybackState.STATE_PAUSED
  private var progressTickerJob: Job? = null

  private var activeExternalControllers: List<MediaController> = emptyList()
  private var trackedExternalController: MediaController? = null
  private var pinnedPackageName: String? = null
  private var sessionsListenerRegistered = false
  private var useBuiltInTestSession = false

  private val _playbackInfo = MutableStateFlow(MediaPlaybackInfo())
  val playbackInfo: StateFlow<MediaPlaybackInfo> = _playbackInfo.asStateFlow()

  private val _isOverlayRunning = MutableStateFlow(false)
  val isOverlayRunning: StateFlow<Boolean> = _isOverlayRunning.asStateFlow()

  private val _currentTrackId = MutableStateFlow(currentTrack.id)
  val currentTrackId: StateFlow<String> = _currentTrackId.asStateFlow()

  private val _hasNotificationAccess = MutableStateFlow(false)
  val hasNotificationAccess: StateFlow<Boolean> = _hasNotificationAccess.asStateFlow()

  private val _externalSessions = MutableStateFlow<List<ActiveSessionSummary>>(emptyList())
  val externalSessions: StateFlow<List<ActiveSessionSummary>> = _externalSessions.asStateFlow()

  private val _pinnedPackage = MutableStateFlow<String?>(null)
  val pinnedPackage: StateFlow<String?> = _pinnedPackage.asStateFlow()

  val mediaSession: MediaSession =
    MediaSession(appContext, "TrackFloatMediaSession").apply {
      setCallback(
        object : MediaSession.Callback() {
          override fun onPlay() {
            play()
          }

          override fun onPause() {
            pause()
          }

          override fun onSkipToNext() {
            skipToNext()
          }

          override fun onSkipToPrevious() {
            skipToPrevious()
          }

          override fun onStop() {
            stop()
          }

          override fun onSeekTo(pos: Long) {
            seekTo(pos)
          }
        },
        mainHandler,
      )
      isActive = false
    }

  private val localMediaController: MediaController =
    MediaController(appContext, mediaSession.sessionToken)

  private val externalControllerCallbacks = mutableMapOf<MediaController, MediaController.Callback>()

  private val localControllerCallback =
    object : MediaController.Callback() {
      override fun onPlaybackStateChanged(state: PlaybackState?) {
        if (trackedExternalController == null && useBuiltInTestSession) {
          syncFromLocalController()
        }
      }

      override fun onMetadataChanged(metadata: MediaMetadata?) {
        if (trackedExternalController == null && useBuiltInTestSession) {
          syncFromLocalController()
        }
      }
    }

  private val activeSessionsChangedListener =
    MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
      handleActiveSessionsChanged(controllers.orEmpty())
    }

  init {
    localMediaController.registerCallback(localControllerCallback, mainHandler)
    refreshExternalSessions()
  }

  fun checkNotificationAccess(): Boolean {
    val enabled =
      runCatching {
          NotificationManagerCompat.getEnabledListenerPackages(appContext)
            .contains(appContext.packageName)
        }
        .getOrDefault(false)
    _hasNotificationAccess.value = enabled
    return enabled
  }

  fun onNotificationListenerStateChanged(connected: Boolean) {
    _hasNotificationAccess.value = connected || checkNotificationAccess()
    refreshExternalSessions()
  }

  fun refreshExternalSessions() {
    val hasAccess = checkNotificationAccess()
    if (!hasAccess) {
      unregisterExternalListeners()
      _externalSessions.value = emptyList()
      if (useBuiltInTestSession) {
        syncFromLocalController()
      } else {
        _playbackInfo.value = MediaPlaybackInfo()
      }
      return
    }

    if (!sessionsListenerRegistered) {
      runCatching {
        mediaSessionManager?.addOnActiveSessionsChangedListener(
          activeSessionsChangedListener,
          listenerComponent,
          mainHandler,
        )
        if (mediaSessionManager != null) {
          sessionsListenerRegistered = true
        }
      }
    }

    val controllers =
      runCatching { mediaSessionManager?.getActiveSessions(listenerComponent).orEmpty() }
        .getOrElse { emptyList() }
    handleActiveSessionsChanged(controllers)
  }

  private fun handleActiveSessionsChanged(controllers: List<MediaController>) {
    // Ignore our own test MediaSession when discovering external media players
    val external = controllers.filter { it.packageName != appContext.packageName }

    // Unregister callbacks from controllers no longer present
    val currentSet = external.toSet()
    val toRemove = externalControllerCallbacks.keys.filter { it !in currentSet }
    toRemove.forEach { old ->
      externalControllerCallbacks.remove(old)?.let { cb ->
        runCatching { old.unregisterCallback(cb) }
      }
    }

    // Register real-time MediaController.Callback on every active external MediaController
    external.forEach { controller ->
      if (!externalControllerCallbacks.containsKey(controller)) {
        val cb =
          object : MediaController.Callback() {
            override fun onPlaybackStateChanged(state: PlaybackState?) {
              updateSummariesAndSelectBest()
            }

            override fun onMetadataChanged(metadata: MediaMetadata?) {
              updateSummariesAndSelectBest()
            }

            override fun onSessionDestroyed() {
              refreshExternalSessions()
            }
          }
        externalControllerCallbacks[controller] = cb
        controller.registerCallback(cb, mainHandler)
      }
    }

    activeExternalControllers = external
    updateSummariesAndSelectBest()
  }

  private fun updateSummariesAndSelectBest() {
    val summaries =
      activeExternalControllers.map { controller ->
        val md = controller.metadata
        val pb = controller.playbackState
        val title =
          normalizeText(
            md?.getString(MediaMetadata.METADATA_KEY_TITLE)
              ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
              ?: ""
          )
        val artist =
          normalizeText(
            md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
              ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
              ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
              ?: ""
          )
        ActiveSessionSummary(
          packageName = controller.packageName,
          appName = resolveAppLabel(controller.packageName),
          title = title,
          artist = artist,
          isPlaying = pb?.state == PlaybackState.STATE_PLAYING,
        )
      }
    _externalSessions.value = summaries

    val pinned = pinnedPackageName
    val preferred =
      if (pinned != null) {
        activeExternalControllers.firstOrNull { it.packageName == pinned }
      } else {
        null
      }
        ?: activeExternalControllers.firstOrNull {
          it.playbackState?.state == PlaybackState.STATE_PLAYING
        }
        ?: activeExternalControllers.firstOrNull {
          val md = it.metadata
          !md?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank() ||
            !md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).isNullOrBlank()
        }
        ?: activeExternalControllers.firstOrNull()

    trackedExternalController = preferred
    if (preferred != null) {
      useBuiltInTestSession = false
      mediaSession.isActive = false
      stopTicker()
      syncFromExternalController(preferred)
    } else if (useBuiltInTestSession) {
      syncFromLocalController()
    } else {
      _playbackInfo.value = MediaPlaybackInfo()
    }
  }

  private fun syncFromExternalController(controller: MediaController) {
    val metadata = controller.metadata
    val state = controller.playbackState
    val pbState = state?.state ?: PlaybackState.STATE_NONE
    val title =
      normalizeText(
        metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
          ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
          ?: ""
      )
    val artist =
      normalizeText(
        metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
          ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
          ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
          ?: ""
      )
    val album = normalizeText(metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: "")
    val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
    val position = state?.position ?: 0L

    _playbackInfo.value =
      MediaPlaybackInfo(
        title = title,
        artist = artist,
        album = album,
        playbackState = pbState,
        positionMs = position,
        durationMs = duration,
        isPlaying = pbState == PlaybackState.STATE_PLAYING,
        sourceAppName = resolveAppLabel(controller.packageName),
        sourcePackageName = controller.packageName,
        isExternalSession = true,
        lastUpdatedMs = System.currentTimeMillis(),
      )
  }

  private fun syncFromLocalController() {
    val metadata = localMediaController.metadata
    val state = localMediaController.playbackState
    if (metadata == null && state == null) return

    val pbState = state?.state ?: _playbackInfo.value.playbackState
    val title =
      normalizeText(metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: _playbackInfo.value.title)
    val artist =
      normalizeText(metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: _playbackInfo.value.artist)
    val album =
      normalizeText(metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: _playbackInfo.value.album)
    val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: _playbackInfo.value.durationMs
    val position = state?.position ?: _playbackInfo.value.positionMs

    _playbackInfo.value =
      MediaPlaybackInfo(
        title = title,
        artist = artist,
        album = album,
        playbackState = pbState,
        positionMs = position,
        durationMs = duration,
        isPlaying = pbState == PlaybackState.STATE_PLAYING,
        sourceAppName = "unCute Floating Song Title Test Session",
        sourcePackageName = appContext.packageName,
        isExternalSession = false,
        lastUpdatedMs = System.currentTimeMillis(),
      )
  }

  fun pinExternalPackage(packageName: String?) {
    pinnedPackageName = packageName
    _pinnedPackage.value = packageName
    updateSummariesAndSelectBest()
  }

  private fun unregisterExternalListeners() {
    if (sessionsListenerRegistered) {
      runCatching {
        mediaSessionManager?.removeOnActiveSessionsChangedListener(activeSessionsChangedListener)
      }
      sessionsListenerRegistered = false
    }
    externalControllerCallbacks.forEach { (controller, cb) ->
      runCatching { controller.unregisterCallback(cb) }
    }
    externalControllerCallbacks.clear()
    activeExternalControllers = emptyList()
    trackedExternalController = null
  }

  private fun resolveAppLabel(packageName: String): String {
    return runCatching {
        val pm = appContext.packageManager
        val appInfo =
          if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
          } else {
            @Suppress("DEPRECATION") pm.getApplicationInfo(packageName, 0)
          }
        pm.getApplicationLabel(appInfo).toString()
      }
      .getOrDefault(packageName)
  }

  private fun pushMetadataToLocalSession(track: TrackItem) {
    useBuiltInTestSession = true
    mediaSession.isActive = true
    val metadata =
      MediaMetadata.Builder()
        .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
        .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist)
        .putString(MediaMetadata.METADATA_KEY_ALBUM, track.album)
        .putLong(MediaMetadata.METADATA_KEY_DURATION, track.durationMs)
        .build()
    mediaSession.setMetadata(metadata)
    if (trackedExternalController == null) {
      _playbackInfo.value =
        _playbackInfo.value.copy(
          title = track.title,
          artist = track.artist,
          album = track.album,
          durationMs = track.durationMs,
          sourceAppName = "unCute Floating Song Title Test Session",
          sourcePackageName = appContext.packageName,
          isExternalSession = false,
          lastUpdatedMs = System.currentTimeMillis(),
        )
    }
  }

  private fun pushPlaybackStateToLocalSession(state: Int, positionMs: Long) {
    useBuiltInTestSession = true
    mediaSession.isActive = true
    val actions =
      PlaybackState.ACTION_PLAY or
        PlaybackState.ACTION_PAUSE or
        PlaybackState.ACTION_PLAY_PAUSE or
        PlaybackState.ACTION_SKIP_TO_NEXT or
        PlaybackState.ACTION_SKIP_TO_PREVIOUS or
        PlaybackState.ACTION_STOP or
        PlaybackState.ACTION_SEEK_TO
    val speed = if (state == PlaybackState.STATE_PLAYING) 1.0f else 0f
    val playbackState =
      PlaybackState.Builder()
        .setActions(actions)
        .setState(state, positionMs, speed, SystemClock.elapsedRealtime())
        .build()
    mediaSession.setPlaybackState(playbackState)
    if (trackedExternalController == null) {
      _playbackInfo.value =
        _playbackInfo.value.copy(
          playbackState = state,
          positionMs = positionMs,
          isPlaying = state == PlaybackState.STATE_PLAYING,
          sourceAppName = "unCute Floating Song Title Test Session",
          sourcePackageName = appContext.packageName,
          isExternalSession = false,
          lastUpdatedMs = System.currentTimeMillis(),
        )
    }
  }

  fun play() {
    val external = trackedExternalController
    if (external != null) {
      external.transportControls.play()
      return
    }
    if (!useBuiltInTestSession) {
      pushMetadataToLocalSession(currentTrack)
    }
    currentLocalState = PlaybackState.STATE_PLAYING
    pushPlaybackStateToLocalSession(currentLocalState, currentPositionMs)
    startTicker()
  }

  fun pause() {
    val external = trackedExternalController
    if (external != null) {
      external.transportControls.pause()
      return
    }
    currentLocalState = PlaybackState.STATE_PAUSED
    stopTicker()
    pushPlaybackStateToLocalSession(currentLocalState, currentPositionMs)
  }

  fun togglePlayPause() {
    val external = trackedExternalController
    if (external != null) {
      if (external.playbackState?.state == PlaybackState.STATE_PLAYING) {
        external.transportControls.pause()
      } else {
        external.transportControls.play()
      }
      return
    }
    if (currentLocalState == PlaybackState.STATE_PLAYING && useBuiltInTestSession) {
      localMediaController.transportControls.pause()
    } else {
      if (!useBuiltInTestSession) {
        pushMetadataToLocalSession(currentTrack)
      }
      localMediaController.transportControls.play()
    }
  }

  fun stop() {
    val external = trackedExternalController
    if (external != null) {
      external.transportControls.stop()
      return
    }
    currentLocalState = PlaybackState.STATE_STOPPED
    currentPositionMs = 0L
    stopTicker()
    pushPlaybackStateToLocalSession(currentLocalState, currentPositionMs)
  }

  fun skipToNext() {
    val external = trackedExternalController
    if (external != null) {
      external.transportControls.skipToNext()
      return
    }
    currentTrackIndex = (currentTrackIndex + 1) % sampleTracks.size
    selectTrack(sampleTracks[currentTrackIndex], autoPlay = currentLocalState == PlaybackState.STATE_PLAYING)
  }

  fun skipToPrevious() {
    val external = trackedExternalController
    if (external != null) {
      external.transportControls.skipToPrevious()
      return
    }
    currentTrackIndex =
      if (currentTrackIndex - 1 < 0) sampleTracks.lastIndex else currentTrackIndex - 1
    selectTrack(sampleTracks[currentTrackIndex], autoPlay = currentLocalState == PlaybackState.STATE_PLAYING)
  }

  fun selectTrack(track: TrackItem, autoPlay: Boolean = true) {
    // Switching to built-in test session when user explicitly picks a sample/custom test track
    trackedExternalController = null
    val indexInSamples = sampleTracks.indexOfFirst { it.id == track.id }
    if (indexInSamples >= 0) {
      currentTrackIndex = indexInSamples
    }
    currentTrack = track
    currentPositionMs = 0L
    _currentTrackId.value = track.id
    pushMetadataToLocalSession(track)
    if (autoPlay) {
      currentLocalState = PlaybackState.STATE_PLAYING
      pushPlaybackStateToLocalSession(currentLocalState, currentPositionMs)
      startTicker()
    } else {
      pushPlaybackStateToLocalSession(currentLocalState, currentPositionMs)
    }
  }

  fun updateCustomTrack(title: String, artist: String) {
    val cleanTitle = normalizeText(title).ifEmpty { "Untitled Track" }
    val cleanArtist = normalizeText(artist).ifEmpty { "Unknown Artist" }
    val custom =
      TrackItem(
        id = "custom",
        title = cleanTitle,
        artist = cleanArtist,
        album = "Live MediaSession",
        durationMs = 210_000L,
      )
    selectTrack(custom, autoPlay = true)
  }

  fun seekTo(positionMs: Long) {
    val external = trackedExternalController
    if (external != null) {
      external.transportControls.seekTo(positionMs)
      return
    }
    currentPositionMs = positionMs.coerceIn(0L, currentTrack.durationMs.coerceAtLeast(1L))
    pushPlaybackStateToLocalSession(currentLocalState, currentPositionMs)
  }

  fun dispatchTransportNext() {
    val external = trackedExternalController
    if (external != null) {
      external.transportControls.skipToNext()
    } else {
      localMediaController.transportControls.skipToNext()
    }
  }

  fun dispatchTransportPrevious() {
    val external = trackedExternalController
    if (external != null) {
      external.transportControls.skipToPrevious()
    } else {
      localMediaController.transportControls.skipToPrevious()
    }
  }

  fun setOverlayRunning(running: Boolean) {
    _isOverlayRunning.value = running
  }

  private fun startTicker() {
    progressTickerJob?.cancel()
    progressTickerJob =
      scope.launch {
        while (currentLocalState == PlaybackState.STATE_PLAYING && trackedExternalController == null) {
          delay(1000L)
          currentPositionMs += 1000L
          if (currentTrack.durationMs > 0L && currentPositionMs >= currentTrack.durationMs) {
            skipToNext()
          } else {
            pushPlaybackStateToLocalSession(currentLocalState, currentPositionMs)
          }
        }
      }
  }

  private fun stopTicker() {
    progressTickerJob?.cancel()
    progressTickerJob = null
  }

  private fun normalizeText(raw: String): String =
    raw.trim().replace(MULTI_SPACE_REGEX, " ")

  companion object {
    private val MULTI_SPACE_REGEX = Regex("\\s+")
    @Volatile private var instance: MediaSessionCoordinator? = null

    fun getInstance(context: Context): MediaSessionCoordinator {
      return instance
        ?: synchronized(this) {
          instance ?: MediaSessionCoordinator(context).also { instance = it }
        }
    }
  }
}
