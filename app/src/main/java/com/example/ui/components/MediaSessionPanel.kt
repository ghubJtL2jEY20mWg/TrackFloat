package com.example.ui.components

import android.media.session.PlaybackState
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActiveSessionSummary
import com.example.model.MediaPlaybackInfo
import com.example.model.TrackItem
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
  sampleTracks: List<TrackItem>,
  currentTrackId: String,
  customTitle: String,
  customArtist: String,
  onPinPackage: (String?) -> Unit,
  onCustomTitleChange: (String) -> Unit,
  onCustomArtistChange: (String) -> Unit,
  onApplyCustomMetadata: () -> Unit,
  onSelectTrack: (TrackItem) -> Unit,
  onTogglePlayPause: () -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showTestControls by remember { mutableStateOf(false) }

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
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            painter = painterResource(R.drawable.ic_graphic_eq),
            contentDescription = null,
            tint = CyanAccent,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.section_media_session),
            style = MaterialTheme.typography.titleMedium,
            color = PureWhite,
          )
        }
        Row(
          modifier =
            Modifier.clip(RoundedCornerShape(50))
              .background(stateColor.copy(alpha = 0.14f))
              .border(1.dp, stateColor.copy(alpha = 0.45f), RoundedCornerShape(50))
              .padding(horizontal = 10.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(stateColor))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stateLabel,
            style = MaterialTheme.typography.labelSmall,
            color = stateColor,
            modifier = Modifier.testTag("playback_state_badge"),
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = sourceSubtitle,
        style = MaterialTheme.typography.labelSmall,
        color = if (playbackInfo.isExternalSession) CyanAccent else MutedSlate,
        modifier = Modifier.testTag("media_session_source_label"),
      )

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(StudioSurfaceHigh)
            .border(1.dp, StudioBorder, MaterialTheme.shapes.medium)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
          Text(
            text = playbackInfo.title.ifBlank { stringResource(R.string.waiting_for_media_title) },
            style = MaterialTheme.typography.titleMedium,
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("session_current_title"),
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = playbackInfo.artist.ifBlank { stringResource(R.string.waiting_for_media_artist) },
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("session_current_artist"),
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilledTonalIconButton(
            onClick = onPrevious,
            colors =
              IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = StudioSurface,
                contentColor = PureWhite,
              ),
            modifier = Modifier.size(48.dp).testTag("transport_previous_button"),
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_skip_previous),
              contentDescription = stringResource(R.string.action_previous_track),
            )
          }

          FilledIconButton(
            onClick = onTogglePlayPause,
            colors =
              IconButtonDefaults.filledIconButtonColors(
                containerColor = EmeraldGlow,
                contentColor = StudioObsidian,
              ),
            modifier = Modifier.size(48.dp).testTag("transport_play_pause_button"),
          ) {
            if (playbackInfo.isPlaying) {
              Icon(
                painter = painterResource(R.drawable.ic_pause),
                contentDescription = stringResource(R.string.action_play_pause),
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.action_play_pause),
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
            modifier = Modifier.size(48.dp).testTag("transport_next_button"),
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_skip_next),
              contentDescription = stringResource(R.string.action_next_track),
            )
          }
        }
      }

      if (externalSessions.isNotEmpty()) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = stringResource(R.string.active_sessions_label),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = pinnedPackage == null,
            onClick = { onPinPackage(null) },
            label = {
              Text(
                text = stringResource(R.string.session_auto_follow),
                style = MaterialTheme.typography.bodyMedium,
              )
            },
            colors =
              FilterChipDefaults.filterChipColors(
                containerColor = StudioSurfaceHigh,
                labelColor = MutedSlate,
                selectedContainerColor = EmeraldGlow.copy(alpha = 0.18f),
                selectedLabelColor = EmeraldGlow,
              ),
            border =
              FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = pinnedPackage == null,
                borderColor = StudioBorder,
                selectedBorderColor = EmeraldGlow.copy(alpha = 0.55f),
              ),
            modifier = Modifier.heightIn(min = 48.dp).testTag("session_auto_chip"),
          )
          externalSessions.forEach { session ->
            val selected = pinnedPackage == session.packageName
            FilterChip(
              selected = selected,
              onClick = { onPinPackage(session.packageName) },
              label = {
                Text(
                  text =
                    if (session.title.isNotBlank()) "${session.appName}: ${session.title}"
                    else session.appName,
                  style = MaterialTheme.typography.bodyMedium,
                )
              },
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = StudioSurfaceHigh,
                  labelColor = MutedSlate,
                  selectedContainerColor = CyanAccent.copy(alpha = 0.16f),
                  selectedLabelColor = CyanAccent,
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = StudioBorder,
                  selectedBorderColor = CyanAccent.copy(alpha = 0.55f),
                ),
              modifier = Modifier.heightIn(min = 48.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      HorizontalDivider(color = StudioBorder)
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable { showTestControls = !showTestControls }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.test_session_title),
          style = MaterialTheme.typography.labelLarge,
          color = MutedSlate,
        )
        Icon(
          painter =
            painterResource(
              if (showTestControls) R.drawable.ic_expand_less else R.drawable.ic_expand_more
            ),
          contentDescription = stringResource(R.string.test_session_title),
          tint = MutedSlate,
        )
      }

      AnimatedVisibility(visible = showTestControls) {
        Column(modifier = Modifier.padding(top = 8.dp)) {
          Text(
            text = stringResource(R.string.sample_tracks_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            sampleTracks.forEach { track ->
              val selected = track.id == currentTrackId && !playbackInfo.isExternalSession
              FilterChip(
                selected = selected,
                onClick = { onSelectTrack(track) },
                label = {
                  Text(
                    text = "${track.artist} — ${track.title}",
                    style = MaterialTheme.typography.bodyMedium,
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = StudioSurfaceHigh,
                    labelColor = MutedSlate,
                    selectedContainerColor = CyanAccent.copy(alpha = 0.16f),
                    selectedLabelColor = CyanAccent,
                  ),
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = StudioBorder,
                    selectedBorderColor = CyanAccent.copy(alpha = 0.55f),
                  ),
                modifier = Modifier.heightIn(min = 48.dp).testTag("sample_track_${track.id}"),
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          OutlinedTextField(
            value = customTitle,
            onValueChange = onCustomTitleChange,
            label = { Text(stringResource(R.string.media_track_title_label)) },
            leadingIcon = {
              Icon(
                painter = painterResource(R.drawable.ic_music_note),
                contentDescription = null,
              )
            },
            singleLine = true,
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EmeraldGlow,
                unfocusedBorderColor = StudioBorder,
                focusedTextColor = PureWhite,
                unfocusedTextColor = PureWhite,
                focusedLabelColor = EmeraldGlow,
                unfocusedLabelColor = MutedSlate,
              ),
            modifier = Modifier.fillMaxWidth().testTag("custom_title_input"),
          )

          Spacer(modifier = Modifier.height(10.dp))

          OutlinedTextField(
            value = customArtist,
            onValueChange = onCustomArtistChange,
            label = { Text(stringResource(R.string.media_artist_name_label)) },
            leadingIcon = {
              Icon(imageVector = Icons.Rounded.Person, contentDescription = null)
            },
            singleLine = true,
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EmeraldGlow,
                unfocusedBorderColor = StudioBorder,
                focusedTextColor = PureWhite,
                unfocusedTextColor = PureWhite,
                focusedLabelColor = EmeraldGlow,
                unfocusedLabelColor = MutedSlate,
              ),
            modifier = Modifier.fillMaxWidth().testTag("custom_artist_input"),
          )

          Spacer(modifier = Modifier.height(12.dp))

          Button(
            onClick = onApplyCustomMetadata,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = StudioSurfaceHigh,
                contentColor = EmeraldGlow,
              ),
            shape = MaterialTheme.shapes.medium,
            modifier =
              Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .border(1.dp, EmeraldGlow.copy(alpha = 0.45f), MaterialTheme.shapes.medium)
                .testTag("apply_metadata_button"),
          ) {
            Text(
              text = stringResource(R.string.action_update_metadata),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}
