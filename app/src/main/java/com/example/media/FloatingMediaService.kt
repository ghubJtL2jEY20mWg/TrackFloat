package com.example.media

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.TouchDelegate
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.ServiceCompat
import androidx.core.content.res.ResourcesCompat
import com.example.MainActivity
import com.example.R
import com.example.data.OverlayPreferencesRepository
import com.example.model.MediaPlaybackInfo
import com.example.model.OverlayConfig
import com.example.model.OverlayTextAlignment
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class FloatingMediaService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private lateinit var windowManager: WindowManager
  private lateinit var notificationManager: NotificationManager
  private lateinit var coordinator: MediaSessionCoordinator
  private lateinit var prefsRepository: OverlayPreferencesRepository

  private var overlayRoot: FrameLayout? = null
  private var cardContainer: LinearLayout? = null
  private var titleTextView: OutlinedTextView? = null
  private var artistTextView: OutlinedTextView? = null
  private var textColumn: LinearLayout? = null
  private var closeButton: ImageButton? = null
  private var windowParams: WindowManager.LayoutParams? = null

  private var latestConfig: OverlayConfig = OverlayConfig.Default
  private var latestPlayback: MediaPlaybackInfo = MediaPlaybackInfo()
  private var overlayAttached = false
  private var isUserDragging = false

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    coordinator = MediaSessionCoordinator.getInstance(applicationContext)
    prefsRepository = OverlayPreferencesRepository(applicationContext)

    createNotificationChannel()
    startForegroundWithMediaNotification()

    serviceScope.launch {
      combine(prefsRepository.configFlow, coordinator.playbackInfo) { config, playback ->
          config to playback
        }
        .collect { (config, playback) ->
          latestConfig = config
          latestPlayback = playback
          updateNotification()
          if (overlayAttached) {
            applyConfigAndPlaybackToOverlay(config, playback)
          }
        }
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_PLAY_PAUSE -> coordinator.togglePlayPause()
      ACTION_NEXT -> coordinator.dispatchTransportNext()
      ACTION_PREVIOUS -> coordinator.dispatchTransportPrevious()
      ACTION_HIDE_OVERLAY -> {
        removeOverlayWindow()
        coordinator.setOverlayRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
      }
      ACTION_EXIT_APP -> {
        removeOverlayWindow()
        coordinator.setOverlayRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager.cancel(NOTIFICATION_ID)
        stopSelf()
        AppExitController.terminateProcess(applicationContext)
      }
      ACTION_TOGGLE_CLICK_THROUGH -> {
        val nextState = !latestConfig.clickThrough
        serviceScope.launch { prefsRepository.updateClickThrough(nextState) }
      }
      ACTION_SYNC_NOTIFICATION -> {
        updateNotification()
      }
      ACTION_SHOW_OVERLAY, null -> {
        if (Settings.canDrawOverlays(this)) {
          ensureOverlayWindowAttached()
          applyConfigAndPlaybackToOverlay(latestConfig, latestPlayback)
          coordinator.setOverlayRunning(true)
        } else {
          coordinator.setOverlayRunning(false)
        }
      }
    }
    return START_NOT_STICKY
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onDestroy() {
    removeOverlayWindow()
    coordinator.setOverlayRunning(false)
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
          }
      notificationManager.createNotificationChannel(channel)
    }
  }

  private fun startForegroundWithMediaNotification() {
    val notification = buildMediaNotification(coordinator.playbackInfo.value)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      ServiceCompat.startForeground(
        this,
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
  }

  private fun updateNotification() {
    val notification = buildMediaNotification(latestPlayback)
    notificationManager.notify(NOTIFICATION_ID, notification)
  }

  private fun buildMediaNotification(info: MediaPlaybackInfo): Notification {
    val openAppIntent =
      PendingIntent.getActivity(
        this,
        10,
        Intent(this, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val clickThroughIntent = serviceActionPendingIntent(ACTION_TOGGLE_CLICK_THROUGH, 16)
    val hideIntent = serviceActionPendingIntent(ACTION_HIDE_OVERLAY, 14)
    val exitIntent = serviceActionPendingIntent(ACTION_EXIT_APP, 15)

    val title = normalizeText(info.title).ifBlank { getString(R.string.waiting_for_media_title) }
    val artist = normalizeText(info.artist)
    val trackSummary = if (artist.isNotBlank()) "$title — $artist" else title
    val subText =
      buildList {
          if (info.sourceAppName.isNotBlank()) add(info.sourceAppName)
          if (latestConfig.clickThrough) add(getString(R.string.notification_action_click_through_on))
        }
        .joinToString(" • ")

    val builder =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Notification.Builder(this, CHANNEL_ID)
      } else {
        @Suppress("DEPRECATION") Notification.Builder(this)
      }

    builder
      .setSmallIcon(android.R.drawable.ic_media_play)
      .setContentTitle(getString(R.string.app_name))
      .setContentText(trackSummary)
      .setContentIntent(openAppIntent)
      .setVisibility(Notification.VISIBILITY_PUBLIC)
      .setOngoing(info.isPlaying || overlayAttached)
      .setOnlyAlertOnce(true)

    if (subText.isNotBlank()) {
      builder.setSubText(subText)
    }

    val clickThroughAction =
      Notification.Action.Builder(
          Icon.createWithResource(this, R.drawable.ic_layers),
          getString(R.string.notification_action_click_through),
          clickThroughIntent,
        )
        .build()

    val hideAction =
      Notification.Action.Builder(
          Icon.createWithResource(this, R.drawable.ic_layers_clear),
          getString(R.string.notification_action_hide),
          hideIntent,
        )
        .build()

    val exitAction =
      Notification.Action.Builder(
          Icon.createWithResource(this, R.drawable.ic_power_off),
          getString(R.string.notification_action_exit),
          exitIntent,
        )
        .build()

    builder.addAction(clickThroughAction).addAction(hideAction).addAction(exitAction)

    return builder.build()
  }

  private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
    val intent = Intent(this, FloatingMediaService::class.java).apply { this.action = action }
    return PendingIntent.getService(
      this,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun ensureOverlayWindowAttached() {
    if (overlayAttached) return

    val windowType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      } else {
        @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
      }

    val (displayWidthPx, displayHeightPx) = getDisplayBoundsPx()
    val targetWidthPx = resolveTargetWidthPx(latestConfig.windowWidthDp, displayWidthPx)
    val minHeightPx = dpToPx(latestConfig.windowHeightDp)
    val targetX = resolveTargetX(latestConfig, targetWidthPx, displayWidthPx)
    val targetY =
      latestConfig.overlayY.coerceIn(0, (displayHeightPx - minHeightPx).coerceAtLeast(0))

    val params =
      WindowManager.LayoutParams(
          targetWidthPx,
          WindowManager.LayoutParams.WRAP_CONTENT,
          windowType,
          resolveWindowFlags(latestConfig.clickThrough),
          PixelFormat.TRANSLUCENT,
        )
        .apply {
          gravity = Gravity.TOP or Gravity.START
          x = targetX
          y = targetY
        }

    val robotoCondensed = ResourcesCompat.getFont(this, R.font.roboto_condensed)

    val root = FrameLayout(this).apply { minimumHeight = minHeightPx }

    val card =
      LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = minHeightPx
      }

    val textCol =
      LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
      }

    val strokePadX = if (latestConfig.showTextOutline) dpToPx(2f) else 0
    val strokePadY = if (latestConfig.showTextOutline) dpToPx(1f) else 0
    val titleTv =
      OutlinedTextView(this).apply {
        setTextColor(Color.WHITE)
        typeface = robotoCondensed ?: Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        isSingleLine = false
        maxLines = Int.MAX_VALUE
        ellipsize = null
        includeFontPadding = false
        setPadding(strokePadX, strokePadY, strokePadX, strokePadY)
        layoutParams =
          LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
          )
      }

    val artistTv =
      OutlinedTextView(this).apply {
        setTextColor(Color.WHITE)
        typeface = robotoCondensed ?: Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        isSingleLine = false
        maxLines = Int.MAX_VALUE
        ellipsize = null
        includeFontPadding = false
        setPadding(strokePadX, strokePadY, strokePadX, strokePadY)
        val lp =
          LinearLayout.LayoutParams(
              LinearLayout.LayoutParams.MATCH_PARENT,
              LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            .apply { topMargin = dpToPx(2f) }
        layoutParams = lp
      }

    textCol.addView(titleTv)
    textCol.addView(artistTv)
    card.addView(textCol)

    val closeBtn =
      ImageButton(this).apply {
        setImageResource(R.drawable.ic_overlay_close)
        setColorFilter(Color.argb(165, 255, 255, 255))
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        background = null
        contentDescription = getString(R.string.overlay_close_cd)
        val btnSize = dpToPx(28f)
        val iconPad = dpToPx(8f)
        setPadding(iconPad, iconPad, iconPad, iconPad)
        layoutParams =
          FrameLayout.LayoutParams(btnSize, btnSize).apply {
            gravity = Gravity.TOP or Gravity.END
            topMargin = dpToPx(2f)
            marginEnd = dpToPx(2f)
          }
        setOnClickListener {
          removeOverlayWindow()
          coordinator.setOverlayRunning(false)
          stopForeground(STOP_FOREGROUND_REMOVE)
          stopSelf()
        }
      }

    root.addView(
      card,
      FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.MATCH_PARENT,
        FrameLayout.LayoutParams.WRAP_CONTENT,
      ),
    )
    root.addView(closeBtn)

    val updateCloseTouchDelegate = {
      val hitRect = Rect()
      closeBtn.getHitRect(hitRect)
      val expand = dpToPx(10f)
      hitRect.top -= expand
      hitRect.bottom += expand
      hitRect.left -= expand
      hitRect.right += expand
      root.touchDelegate = TouchDelegate(hitRect, closeBtn)
    }
    root.post { updateCloseTouchDelegate() }
    root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateCloseTouchDelegate() }

    val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
    var initialX = 0
    var initialY = 0
    var initialTouchX = 0f
    var initialTouchY = 0f
    var isDragging = false
    var wasSnappedX = false
    var wasSnappedY = false

    root.setOnTouchListener { _, event ->
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          initialX = params.x
          initialY = params.y
          initialTouchX = event.rawX
          initialTouchY = event.rawY
          isDragging = false
          isUserDragging = true
          wasSnappedX = latestConfig.isCenteredHorizontally
          wasSnappedY = false
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = (event.rawX - initialTouchX).roundToInt()
          val dy = (event.rawY - initialTouchY).roundToInt()
          if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
            isDragging = true
          }
          if (isDragging) {
            val (displayW, displayH) = getDisplayBoundsPx()
            val effectiveW = root.width.takeIf { it > 0 } ?: params.width
            val effectiveH = root.height.takeIf { it > 0 } ?: dpToPx(latestConfig.windowHeightDp)
            val maxX = (displayW - effectiveW).coerceAtLeast(0)
            val maxY = (displayH - effectiveH).coerceAtLeast(0)
            val centerX = maxX / 2
            val centerY = maxY / 2
            val snapThresholdPx = dpToPx(18f)

            val rawX = (initialX + dx).coerceIn(0, maxX)
            val rawY = (initialY + dy).coerceIn(0, maxY)

            val snapX = maxX > snapThresholdPx && abs(rawX - centerX) <= snapThresholdPx
            val snapY = maxY > snapThresholdPx && abs(rawY - centerY) <= snapThresholdPx

            params.x = if (snapX) centerX else rawX
            params.y = if (snapY) centerY else rawY

            if ((snapX && !wasSnappedX) || (snapY && !wasSnappedY)) {
              root.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            wasSnappedX = snapX
            wasSnappedY = snapY

            if (overlayAttached) {
              windowManager.updateViewLayout(root, params)
            }
          }
          true
        }
        MotionEvent.ACTION_UP -> {
          isUserDragging = false
          if (isDragging) {
            val finalX = params.x
            val finalY = params.y
            val centeredX = wasSnappedX
            serviceScope.launch {
              prefsRepository.updateOverlayPosition(finalX, finalY, centeredX)
            }
          } else {
            val openIntent =
              Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
              }
            startActivity(openIntent)
          }
          true
        }
        MotionEvent.ACTION_CANCEL -> {
          isUserDragging = false
          true
        }
        else -> false
      }
    }

    overlayRoot = root
    cardContainer = card
    titleTextView = titleTv
    artistTextView = artistTv
    textColumn = textCol
    closeButton = closeBtn
    windowParams = params

    windowManager.addView(root, params)
    overlayAttached = true
  }

  private fun applyConfigAndPlaybackToOverlay(config: OverlayConfig, playback: MediaPlaybackInfo) {
    val root = overlayRoot ?: return
    val card = cardContainer ?: return
    val titleTv = titleTextView ?: return
    val artistTv = artistTextView ?: return
    val textCol = textColumn ?: return
    val params = windowParams ?: return

    val showTitle = config.showTitle || !config.showArtist
    val showArtist = config.showArtist
    val titleText = normalizeText(playback.title).ifBlank { getString(R.string.waiting_for_media_title) }
    val artistText = normalizeText(playback.artist).ifBlank { getString(R.string.waiting_for_media_artist) }
    val titleSizeSp = config.titleTextSizeSp
    val artistSizeSp = config.artistTextSizeSp

    val strokePadX = if (config.showTextOutline) dpToPx(2f) else 0
    val strokePadY = if (config.showTextOutline) dpToPx(1f) else 0
    titleTv.setPadding(strokePadX, strokePadY, strokePadX, strokePadY)
    artistTv.setPadding(strokePadX, strokePadY, strokePadX, strokePadY)
    titleTv.showOutline = config.showTextOutline
    artistTv.showOutline = config.showTextOutline

    val (gravityValue, textAlignValue) =
      when (config.textAlignment) {
        OverlayTextAlignment.LEFT -> Gravity.START to View.TEXT_ALIGNMENT_VIEW_START
        OverlayTextAlignment.CENTER -> Gravity.CENTER_HORIZONTAL to View.TEXT_ALIGNMENT_CENTER
        OverlayTextAlignment.RIGHT -> Gravity.END to View.TEXT_ALIGNMENT_VIEW_END
      }
    textCol.gravity = gravityValue
    titleTv.gravity = gravityValue
    titleTv.textAlignment = textAlignValue
    artistTv.gravity = gravityValue
    artistTv.textAlignment = textAlignValue

    if (showTitle && showArtist) {
      if (config.lineCount == 1) {
        val firstText = if (config.swapTitleAndArtist) artistText else titleText
        val secondText = if (config.swapTitleAndArtist) titleText else artistText
        val firstSizeSp = if (config.swapTitleAndArtist) artistSizeSp else titleSizeSp
        val secondSizeSp = if (config.swapTitleAndArtist) titleSizeSp else artistSizeSp

        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, firstSizeSp)
        val ssb = SpannableStringBuilder(firstText)
        val secondStart = ssb.length
        ssb.append(" — ").append(secondText)
        ssb.setSpan(
          RelativeSizeSpan((secondSizeSp / firstSizeSp).coerceAtLeast(0.4f)),
          secondStart,
          ssb.length,
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        titleTv.text = ssb
        titleTv.visibility = View.VISIBLE
        artistTv.visibility = View.GONE
      } else {
        val firstText = if (config.swapTitleAndArtist) artistText else titleText
        val secondText = if (config.swapTitleAndArtist) titleText else artistText
        val firstSizeSp = if (config.swapTitleAndArtist) artistSizeSp else titleSizeSp
        val secondSizeSp = if (config.swapTitleAndArtist) titleSizeSp else artistSizeSp

        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, firstSizeSp)
        titleTv.text = firstText
        titleTv.visibility = View.VISIBLE

        artistTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, secondSizeSp)
        artistTv.text = secondText
        artistTv.visibility = View.VISIBLE
        (artistTv.layoutParams as? LinearLayout.LayoutParams)?.topMargin =
          if (config.windowHeightDp < 46f) 0 else dpToPx(2f)
      }
    } else if (showTitle) {
      titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, titleSizeSp)
      titleTv.text = titleText
      titleTv.visibility = View.VISIBLE
      artistTv.visibility = View.GONE
    } else {
      titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, artistSizeSp)
      titleTv.text = artistText
      titleTv.visibility = View.VISIBLE
      artistTv.visibility = View.GONE
    }

    val isSingleRow = artistTv.visibility != View.VISIBLE || config.windowHeightDp < 34f
    val marginPx = dpToPx(config.overlayMarginDp)
    val endPadPx = if (config.clickThrough) marginPx else maxOf(marginPx, dpToPx(22f))
    card.setPadding(marginPx, marginPx, endPadPx, marginPx)

    closeButton?.let { btn ->
      btn.visibility = if (config.clickThrough) View.GONE else View.VISIBLE
      val btnHeightPx = if (isSingleRow) dpToPx(18f) else dpToPx(24f)
      val btnWidthPx = if (isSingleRow) dpToPx(22f) else dpToPx(24f)
      val iconPad = if (isSingleRow) dpToPx(4f) else dpToPx(6f)
      btn.setPadding(iconPad, iconPad, iconPad, iconPad)
      btn.layoutParams =
        FrameLayout.LayoutParams(btnWidthPx, btnHeightPx).apply {
          gravity =
            if (isSingleRow) Gravity.CENTER_VERTICAL or Gravity.END
            else Gravity.TOP or Gravity.END
          topMargin = if (isSingleRow) 0 else dpToPx(2f)
          marginEnd = dpToPx(2f)
        }
    }

    val bgAlpha = (config.backgroundOpacity * 255f).roundToInt().coerceIn(0, 255)
    val backgroundDrawable =
      GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dpToPx(config.cornerRadiusDp).toFloat()
        setColor(Color.argb(bgAlpha, 0, 0, 0))
        if (config.showWindowOutline) {
          val strokeAlpha = ((config.backgroundOpacity * 0.35f) * 255f).roundToInt().coerceIn(24, 96)
          setStroke(dpToPx(1f), Color.argb(strokeAlpha, 255, 255, 255))
        }
      }
    card.background = backgroundDrawable

    val (displayWidthPx, displayHeightPx) = getDisplayBoundsPx()
    val requestedWidthPx = resolveTargetWidthPx(config.windowWidthDp, displayWidthPx)
    val horizontalChromePx = marginPx + endPadPx + strokePadX * 2
    val topDesiredPx =
      if (titleTv.visibility == View.VISIBLE && !titleTv.text.isNullOrEmpty()) {
        ceil(Layout.getDesiredWidth(titleTv.text, titleTv.paint).toDouble()).toInt()
      } else {
        0
      }
    val bottomDesiredPx =
      if (artistTv.visibility == View.VISIBLE && !artistTv.text.isNullOrEmpty()) {
        ceil(Layout.getDesiredWidth(artistTv.text, artistTv.paint).toDouble()).toInt()
      } else {
        0
      }

    val widthPx =
      if (config.wordWrap) {
        val topCharPx =
          if (titleTv.visibility == View.VISIBLE) {
            ceil(titleTv.paint.measureText("M").toDouble()).toInt()
          } else {
            0
          }
        val bottomCharPx =
          if (artistTv.visibility == View.VISIBLE) {
            ceil(artistTv.paint.measureText("M").toDouble()).toInt()
          } else {
            0
          }
        val minFixedWidthPx = maxOf(topCharPx, bottomCharPx) + horizontalChromePx
        maxOf(requestedWidthPx, minFixedWidthPx).coerceAtMost(displayWidthPx)
      } else {
        val naturalWidthPx = maxOf(topDesiredPx, bottomDesiredPx) + horizontalChromePx + dpToPx(2f)
        maxOf(requestedWidthPx, naturalWidthPx).coerceAtMost(displayWidthPx)
      }

    val minHeightPx = dpToPx(config.windowHeightDp)
    root.minimumHeight = minHeightPx
    card.minimumHeight = minHeightPx

    val effectiveHeightPx = root.height.takeIf { it > 0 } ?: minHeightPx
    val targetFlags = resolveWindowFlags(config.clickThrough)
    val targetX =
      if (isUserDragging) params.x else resolveTargetX(config, widthPx, displayWidthPx)
    val targetY =
      if (isUserDragging) params.y
      else config.overlayY.coerceIn(0, (displayHeightPx - effectiveHeightPx).coerceAtLeast(0))

    if (
      params.width != widthPx ||
        params.height != WindowManager.LayoutParams.WRAP_CONTENT ||
        params.flags != targetFlags ||
        params.x != targetX ||
        params.y != targetY
    ) {
      params.width = widthPx
      params.height = WindowManager.LayoutParams.WRAP_CONTENT
      params.flags = targetFlags
      params.x = targetX
      params.y = targetY
      windowManager.updateViewLayout(root, params)
    }
  }

  private fun removeOverlayWindow() {
    if (overlayAttached) {
      overlayRoot?.let { root -> runCatching { windowManager.removeView(root) } }
    }
    overlayAttached = false
    overlayRoot = null
    cardContainer = null
    titleTextView = null
    artistTextView = null
    textColumn = null
    closeButton = null
    windowParams = null
  }

  private fun getDisplayBoundsPx(): Pair<Int, Int> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = windowManager.maximumWindowMetrics.bounds
      bounds.width() to bounds.height()
    } else {
      val dm = DisplayMetrics()
      @Suppress("DEPRECATION") windowManager.defaultDisplay.getRealMetrics(dm)
      dm.widthPixels to dm.heightPixels
    }
  }

  private fun resolveTargetWidthPx(windowWidthDp: Float, displayWidthPx: Int): Int {
    val requestedPx = dpToPx(windowWidthDp)
    return if (requestedPx >= displayWidthPx - 2) displayWidthPx
    else requestedPx.coerceAtMost(displayWidthPx)
  }

  private fun resolveTargetX(
    config: OverlayConfig,
    targetWidthPx: Int,
    displayWidthPx: Int,
  ): Int {
    val maxX = (displayWidthPx - targetWidthPx).coerceAtLeast(0)
    return if (config.isCenteredHorizontally || targetWidthPx >= displayWidthPx) {
      maxX / 2
    } else {
      config.overlayX.coerceIn(0, maxX)
    }
  }

  private fun resolveWindowFlags(clickThrough: Boolean): Int {
    val base =
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
    return if (clickThrough) {
      base or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
    } else {
      base
    }
  }

  private fun normalizeText(raw: String): String =
    raw.trim().replace(MULTI_SPACE_REGEX, " ")

  private fun dpToPx(dp: Float): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics)
      .roundToInt()

  private class OutlinedTextView(context: Context) : TextView(context) {
    private var suppressInvalidate = false
    private var fillColor = Color.WHITE

    var showOutline: Boolean = true
      set(value) {
        if (field != value) {
          field = value
          invalidate()
        }
      }

    override fun setTextColor(color: Int) {
      if (!suppressInvalidate) {
        fillColor = color
      }
      super.setTextColor(color)
    }

    override fun invalidate() {
      if (!suppressInvalidate) super.invalidate()
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun invalidate(l: Int, t: Int, r: Int, b: Int) {
      if (!suppressInvalidate) super.invalidate(l, t, r, b)
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun invalidate(dirty: Rect) {
      if (!suppressInvalidate) super.invalidate(dirty)
    }

    override fun onDraw(canvas: Canvas) {
      val p = paint
      suppressInvalidate = true
      try {
        if (showOutline) {
          val density = resources.displayMetrics.density.coerceAtLeast(1f)
          val strokePx = (textSize * 0.16f).coerceIn(density * 1.2f, density * 3.0f)
          p.style = Paint.Style.STROKE
          p.strokeWidth = strokePx
          p.strokeJoin = Paint.Join.ROUND
          p.strokeCap = Paint.Cap.ROUND
          super.setTextColor(Color.BLACK)
          super.onDraw(canvas)
        }

        p.style = Paint.Style.FILL
        super.setTextColor(fillColor)
        super.onDraw(canvas)
      } finally {
        suppressInvalidate = false
      }
    }
  }

  companion object {
    private val MULTI_SPACE_REGEX = Regex("\\s+")
    const val CHANNEL_ID = "trackfloat_media_channel"
    const val NOTIFICATION_ID = 4001

    const val ACTION_SHOW_OVERLAY = "com.uncute.floatingsongtitle.action.SHOW_OVERLAY"
    const val ACTION_HIDE_OVERLAY = "com.uncute.floatingsongtitle.action.HIDE_OVERLAY"
    const val ACTION_EXIT_APP = "com.uncute.floatingsongtitle.action.EXIT_APP"
    const val ACTION_TOGGLE_CLICK_THROUGH =
      "com.uncute.floatingsongtitle.action.TOGGLE_CLICK_THROUGH"
    const val ACTION_PLAY_PAUSE = "com.uncute.floatingsongtitle.action.PLAY_PAUSE"
    const val ACTION_NEXT = "com.uncute.floatingsongtitle.action.NEXT"
    const val ACTION_PREVIOUS = "com.uncute.floatingsongtitle.action.PREVIOUS"
    const val ACTION_SYNC_NOTIFICATION = "com.uncute.floatingsongtitle.action.SYNC_NOTIFICATION"
  }
}
