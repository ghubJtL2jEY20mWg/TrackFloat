package com.example.ui.components

import android.media.session.PlaybackState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActiveSessionSummary
import com.example.model.MediaPlaybackInfo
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
fun MediaSessionPanel(
  playbackInfo: MediaPlaybackInfo,
  hasNotificationAccess: Boolean,
  externalSessions: List<ActiveSessionSummary>,
  pinnedPackage: String?,
  onPinPackage: (String?) -> Unit,
  onTogglePlayPause: () -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val stateLabel =
    when (playbackInfo.playbackState) {
      PlaybackState.STATE_PLAYING -> stringResource(R.string.media_session_state_playing)
      PlaybackState.STATE_PAUSED -> stringResource(R.string.media_session_state_paused)
      PlaybackState.STATE_STOPPED -> stringResource(R.string.media_session_state_stopped)
      PlaybackState.STATE_BUFFERING -> stringResource(R.string.media_session_state_buffering)
      else -> stringResource(R.string.media_session_state_idle)
    }
  val stateColor =
    when (playbackInfo.playbackState) {
      PlaybackState.STATE_PLAYING -> EmeraldGlow
      PlaybackState.STATE_PAUSED -> AmberPaused
      else -> MutedSlate
    }

  val sourceSubtitle =
    when {
      playbackInfo.sourceAppName.isNotBlank() ->
        stringResource(R.string.media_session_source_external, playbackInfo.sourceAppName)
      hasNotificationAccess -> stringResource(R.string.media_session_source_waiting)
      else -> stringResource(R.string.media_session_source_needs_access)
    }

  Surface(
    modifier = modifier.fillMaxWidth().testTag("media_session_panel"),
    shape = MaterialTheme.shapes.medium,
    color = StudioSurface,
    tonalElevation = 2.dp,
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_graphic_eq),
            contentDescription = null,
            tint = CyanAccent,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = sourceSubtitle,
            style = MaterialTheme.typography.labelSmall,
            color = if (playbackInfo.isExternalSession) CyanAccent else MutedSlate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("media_session_source_label"),
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Row(
          modifier =
            Modifier.clip(RoundedCornerShape(50))
              .background(stateColor.copy(alpha = 0.14f))
              .border(1.dp, stateColor.copy(alpha = 0.45f), RoundedCornerShape(50))
              .padding(horizontal = 6.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(stateColor))
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = stateLabel,
            style = MaterialTheme.typography.labelSmall,
            color = stateColor,
            modifier = Modifier.testTag("playback_state_badge"),
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(StudioSurfaceHigh)
            .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = playbackInfo.title.ifBlank { stringResource(R.string.waiting_for_media_title) },
            style = MaterialTheme.typography.titleSmall,
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("session_current_title"),
          )
          Text(
            text = playbackInfo.artist.ifBlank { stringResource(R.string.waiting_for_media_artist) },
            style = MaterialTheme.typography.labelSmall,
            color = MutedSlate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("session_current_artist"),
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilledTonalIconButton(
            onClick = onPrevious,
            colors =
              IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = StudioSurface,
                contentColor = PureWhite,
              ),
            modifier = Modifier.size(34.dp).testTag("transport_previous_button"),
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_skip_previous),
              contentDescription = stringResource(R.string.action_previous_track),
              modifier = Modifier.size(18.dp),
            )
          }

          FilledIconButton(
            onClick = onTogglePlayPause,
            colors =
              IconButtonDefaults.filledIconButtonColors(
                containerColor = EmeraldGlow,
                contentColor = StudioObsidian,
              ),
            modifier = Modifier.size(34.dp).testTag("transport_play_pause_button"),
          ) {
            if (playbackInfo.isPlaying) {
              Icon(
                painter = painterResource(R.drawable.ic_pause),
                contentDescription = stringResource(R.string.action_play_pause),
                modifier = Modifier.size(18.dp),
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.action_play_pause),
                modifier = Modifier.size(18.dp),
              )
            }
          }

          FilledTonalIconButton(
            onClick = onNext,
            colors =
              IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = StudioSurface,
                contentColor = PureWhite,
              ),
            modifier = Modifier.size(34.dp).testTag("transport_next_button"),
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_skip_next),
              contentDescription = stringResource(R.string.action_next_track),
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      if (externalSessions.isNotEmpty()) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.active_sessions_label),
          style = MaterialTheme.typography.labelSmall,
          color = MutedSlate,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          SessionPillChip(
            label = stringResource(R.string.session_auto_follow),
            selected = pinnedPackage == null,
            isAccentCyan = false,
            onClick = { onPinPackage(null) },
            modifier = Modifier.testTag("session_auto_chip"),
          )
          externalSessions.forEach { session ->
            val selected = pinnedPackage == session.packageName
            SessionPillChip(
              label =
                if (session.title.isNotBlank()) "${session.appName}: ${session.title}"
                else session.appName,
              selected = selected,
              isAccentCyan = true,
              onClick = { onPinPackage(session.packageName) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SessionPillChip(
  label: String,
  selected: Boolean,
  isAccentCyan: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accentColor = if (isAccentCyan) CyanAccent else EmeraldGlow
  val bgColor = if (selected) accentColor.copy(alpha = 0.16f) else StudioSurfaceHigh
  val textColor = if (selected) accentColor else MutedSlate
  val borderColor = if (selected) accentColor.copy(alpha = 0.55f) else StudioBorder

  Box(
    modifier =
      modifier
        .height(26.dp)
        .clip(RoundedCornerShape(7.dp))
        .background(bgColor)
        .border(1.dp, borderColor, RoundedCornerShape(7.dp))
        .clickable(role = Role.RadioButton, onClick = onClick)
        .padding(horizontal = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = textColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
