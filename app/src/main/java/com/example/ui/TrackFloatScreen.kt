package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.ConfigurationPanel
import com.example.ui.components.LivePreviewCard
import com.example.ui.components.MediaSessionPanel
import com.example.ui.theme.AmberPaused
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh

@Composable
fun TrackFloatScreen(viewModel: TrackFloatViewModel) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  val config by viewModel.config.collectAsStateWithLifecycle()
  val playbackInfo by viewModel.playbackInfo.collectAsStateWithLifecycle()
  val isOverlayRunning by viewModel.isOverlayRunning.collectAsStateWithLifecycle()
  val hasOverlayPermission by viewModel.hasOverlayPermission.collectAsStateWithLifecycle()
  val maxDisplayWidthDp by viewModel.maxDisplayWidthDp.collectAsStateWithLifecycle()
  val hasNotificationAccess by viewModel.hasNotificationAccess.collectAsStateWithLifecycle()
  val externalSessions by viewModel.externalSessions.collectAsStateWithLifecycle()
  val pinnedPackage by viewModel.pinnedPackage.collectAsStateWithLifecycle()
  val currentTrackId by viewModel.currentTrackId.collectAsStateWithLifecycle()
  val customTitle by viewModel.customTitleInput.collectAsStateWithLifecycle()
  val customArtist by viewModel.customArtistInput.collectAsStateWithLifecycle()

  var hasNotificationPermission by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    )
  }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotificationPermission = granted
      if (hasOverlayPermission) {
        viewModel.startFloatingOverlay()
      }
    }

  val settingsActivityLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      viewModel.refreshPermissionsAndSessions()
    }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissionsAndSessions()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          hasNotificationPermission =
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
              PackageManager.PERMISSION_GRANTED
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(viewModel) {
    viewModel.statusMessageResId.collect { resId ->
      snackbarHostState.showSnackbar(context.getString(resId))
    }
  }

  val saveSettingsLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
      uri ->
      if (uri != null) {
        viewModel.saveSettingsToUri(uri)
      }
    }

  val restoreSettingsLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        viewModel.restoreSettingsFromUri(uri)
      }
    }

  val onSaveSettingsClick: () -> Unit = {
    saveSettingsLauncher.launch("uncute-floating-song-title-settings.json")
  }

  val onRestoreSettingsClick: () -> Unit = {
    restoreSettingsLauncher.launch(
      arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")
    )
  }

  val onGrantNotificationAccess: () -> Unit = {
    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    settingsActivityLauncher.launch(intent)
  }

  val onLaunchOverlayClick: () -> Unit = {
    if (!hasOverlayPermission) {
      val intent =
        Intent(
          Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
          Uri.parse("package:${context.packageName}"),
        )
      settingsActivityLauncher.launch(intent)
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      viewModel.startFloatingOverlay()
    }
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = StudioObsidian,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(innerPadding).navigationBarsPadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      val isWideLayout = maxWidth >= 780.dp

      if (isWideLayout) {
        Row(
          modifier =
            Modifier.fillMaxSize()
              .widthIn(max = 1120.dp)
              .padding(horizontal = 24.dp, vertical = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
          LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
          ) {
            item {
              AppHeaderAndOverlayCard(
                hasOverlayPermission = hasOverlayPermission,
                hasNotificationAccess = hasNotificationAccess,
                hasNotificationPermission = hasNotificationPermission,
                isOverlayRunning = isOverlayRunning,
                onGrantNotificationAccess = onGrantNotificationAccess,
                onLaunchOverlay = onLaunchOverlayClick,
                onStopOverlay = { viewModel.stopFloatingOverlay() },
                onRequestNotifications = {
                  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                },
              )
            }
            item {
              LivePreviewCard(
                config = config,
                maxDisplayWidthDp = maxDisplayWidthDp,
              )
            }
            item {
              MediaSessionPanel(
                playbackInfo = playbackInfo,
                hasNotificationAccess = hasNotificationAccess,
                externalSessions = externalSessions,
                pinnedPackage = pinnedPackage,
                sampleTracks = viewModel.sampleTracks,
                currentTrackId = currentTrackId,
                customTitle = customTitle,
                customArtist = customArtist,
                onPinPackage = viewModel::pinExternalPackage,
                onCustomTitleChange = viewModel::onCustomTitleChange,
                onCustomArtistChange = viewModel::onCustomArtistChange,
                onApplyCustomMetadata = viewModel::applyCustomTrackMetadata,
                onSelectTrack = viewModel::selectSampleTrack,
                onTogglePlayPause = viewModel::togglePlayPause,
                onPrevious = viewModel::skipToPrevious,
                onNext = viewModel::skipToNext,
              )
            }
          }

          LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
          ) {
            item {
              ConfigurationPanel(
                config = config,
                maxDisplayWidthDp = maxDisplayWidthDp,
                onTitleTextSizeChange = viewModel::setTitleTextSize,
                onArtistTextSizeChange = viewModel::setArtistTextSize,
                onWindowWidthChange = viewModel::setWindowWidth,
                onWindowHeightChange = viewModel::setWindowHeight,
                onAlignmentChange = viewModel::setTextAlignment,
                onOpacityChange = viewModel::setBackgroundOpacity,
                onCornerRadiusChange = viewModel::setCornerRadius,
                onShowIndicatorChange = viewModel::setShowPlaybackIndicator,
                onClickThroughChange = viewModel::setClickThrough,
                onCenterOverlay = viewModel::centerOverlayHorizontally,
                onSaveSettings = onSaveSettingsClick,
                onRestoreSettings = onRestoreSettingsClick,
                onPresetSelect = viewModel::applyPreset,
                onResetDefaults = viewModel::resetDefaults,
              )
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 620.dp),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          item {
            AppHeaderAndOverlayCard(
              hasOverlayPermission = hasOverlayPermission,
              hasNotificationAccess = hasNotificationAccess,
              hasNotificationPermission = hasNotificationPermission,
              isOverlayRunning = isOverlayRunning,
              onGrantNotificationAccess = onGrantNotificationAccess,
              onLaunchOverlay = onLaunchOverlayClick,
              onStopOverlay = { viewModel.stopFloatingOverlay() },
              onRequestNotifications = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
              },
            )
          }
          item {
            LivePreviewCard(
              config = config,
              maxDisplayWidthDp = maxDisplayWidthDp,
            )
          }
          item {
            ConfigurationPanel(
              config = config,
              maxDisplayWidthDp = maxDisplayWidthDp,
              onTitleTextSizeChange = viewModel::setTitleTextSize,
              onArtistTextSizeChange = viewModel::setArtistTextSize,
              onWindowWidthChange = viewModel::setWindowWidth,
              onWindowHeightChange = viewModel::setWindowHeight,
              onAlignmentChange = viewModel::setTextAlignment,
              onOpacityChange = viewModel::setBackgroundOpacity,
              onCornerRadiusChange = viewModel::setCornerRadius,
              onShowIndicatorChange = viewModel::setShowPlaybackIndicator,
              onClickThroughChange = viewModel::setClickThrough,
              onCenterOverlay = viewModel::centerOverlayHorizontally,
              onSaveSettings = onSaveSettingsClick,
              onRestoreSettings = onRestoreSettingsClick,
              onPresetSelect = viewModel::applyPreset,
              onResetDefaults = viewModel::resetDefaults,
            )
          }
          item {
            MediaSessionPanel(
              playbackInfo = playbackInfo,
              hasNotificationAccess = hasNotificationAccess,
              externalSessions = externalSessions,
              pinnedPackage = pinnedPackage,
              sampleTracks = viewModel.sampleTracks,
              currentTrackId = currentTrackId,
              customTitle = customTitle,
              customArtist = customArtist,
              onPinPackage = viewModel::pinExternalPackage,
              onCustomTitleChange = viewModel::onCustomTitleChange,
              onCustomArtistChange = viewModel::onCustomArtistChange,
              onApplyCustomMetadata = viewModel::applyCustomTrackMetadata,
              onSelectTrack = viewModel::selectSampleTrack,
              onTogglePlayPause = viewModel::togglePlayPause,
              onPrevious = viewModel::skipToPrevious,
              onNext = viewModel::skipToNext,
            )
          }
          item { Spacer(modifier = Modifier.height(16.dp)) }
        }
      }
    }
  }
}

@Composable
private fun AppHeaderAndOverlayCard(
  hasOverlayPermission: Boolean,
  hasNotificationAccess: Boolean,
  hasNotificationPermission: Boolean,
  isOverlayRunning: Boolean,
  onGrantNotificationAccess: () -> Unit,
  onLaunchOverlay: () -> Unit,
  onStopOverlay: () -> Unit,
  onRequestNotifications: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(StudioSurfaceHigh)
              .border(1.dp, EmeraldGlow.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_pip),
            contentDescription = stringResource(R.string.app_name),
            tint = EmeraldGlow,
            modifier = Modifier.size(22.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = PureWhite,
          )
          Text(
            text = stringResource(R.string.header_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate,
          )
        }
      }
    }

    Surface(
      modifier = Modifier.fillMaxWidth().testTag("overlay_control_card"),
      shape = MaterialTheme.shapes.large,
      color = StudioSurface,
      tonalElevation = 2.dp,
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.overlay_card_title),
              style = MaterialTheme.typography.titleMedium,
              color = PureWhite,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              val dotColor = if (isOverlayRunning) EmeraldGlow else AmberPaused
              Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text =
                  stringResource(
                    if (isOverlayRunning) R.string.overlay_status_active
                    else R.string.overlay_status_inactive
                  ),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isOverlayRunning) EmeraldGlow else MutedSlate,
                modifier = Modifier.testTag("overlay_status_text"),
              )
            }
          }
          if (hasNotificationAccess) {
            Row(
              modifier =
                Modifier.clip(RoundedCornerShape(50))
                  .background(EmeraldGlow.copy(alpha = 0.14f))
                  .padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = EmeraldGlow,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = stringResource(R.string.notification_access_granted),
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldGlow,
              )
            }
          }
        }

        if (!hasNotificationAccess) {
          Spacer(modifier = Modifier.height(12.dp))
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(CyanAccent.copy(alpha = 0.12f))
                .border(1.dp, CyanAccent.copy(alpha = 0.4f), MaterialTheme.shapes.medium)
                .padding(12.dp)
          ) {
            Column {
              Text(
                text = stringResource(R.string.notification_access_required_title),
                style = MaterialTheme.typography.labelLarge,
                color = CyanAccent,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = stringResource(R.string.notification_access_required_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite.copy(alpha = 0.85f),
              )
              Spacer(modifier = Modifier.height(10.dp))
              Button(
                onClick = onGrantNotificationAccess,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = CyanAccent,
                    contentColor = StudioObsidian,
                  ),
                shape = MaterialTheme.shapes.medium,
                modifier =
                  Modifier.fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("grant_notification_access_button"),
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_open_in_new),
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = stringResource(R.string.action_grant_notification_access),
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            }
          }
        }

        if (!hasOverlayPermission) {
          Spacer(modifier = Modifier.height(12.dp))
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(AmberPaused.copy(alpha = 0.12f))
                .border(1.dp, AmberPaused.copy(alpha = 0.4f), MaterialTheme.shapes.medium)
                .padding(12.dp)
          ) {
            Column {
              Text(
                text = stringResource(R.string.overlay_permission_required_title),
                style = MaterialTheme.typography.labelLarge,
                color = AmberPaused,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = stringResource(R.string.overlay_permission_required_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite.copy(alpha = 0.85f),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (!hasOverlayPermission) {
          Button(
            onClick = onLaunchOverlay,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = AmberPaused,
                contentColor = StudioObsidian,
              ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("grant_overlay_button"),
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_open_in_new),
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_grant_overlay_permission),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        } else if (isOverlayRunning) {
          OutlinedButton(
            onClick = onStopOverlay,
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
            border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("stop_overlay_button"),
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_layers_clear),
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_stop_overlay),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        } else {
          Button(
            onClick = onLaunchOverlay,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = EmeraldGlow,
                contentColor = StudioObsidian,
              ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("start_overlay_button"),
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_layers),
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_start_overlay),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedButton(
            onClick = onRequestNotifications,
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanAccent),
            border = androidx.compose.foundation.BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f)),
            modifier =
              Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("allow_notifications_button"),
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_notifications_active),
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.action_allow_notifications),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}
