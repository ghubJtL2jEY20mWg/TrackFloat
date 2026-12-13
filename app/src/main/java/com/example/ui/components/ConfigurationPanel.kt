package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.OverlayConfig
import com.example.model.OverlayTextAlignment
import com.example.ui.SizePreset
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import kotlin.math.roundToInt

@Composable
fun ConfigurationPanel(
  config: OverlayConfig,
  maxDisplayWidthDp: Float,
  onTitleTextSizeChange: (Float) -> Unit,
  onArtistTextSizeChange: (Float) -> Unit,
  onWindowWidthChange: (Float) -> Unit,
  onWindowHeightChange: (Float) -> Unit,
  onAlignmentChange: (OverlayTextAlignment) -> Unit,
  onOpacityChange: (Float) -> Unit,
  onCornerRadiusChange: (Float) -> Unit,
  onShowIndicatorChange: (Boolean) -> Unit,
  onClickThroughChange: (Boolean) -> Unit,
  onCenterOverlay: () -> Unit,
  onSaveSettings: () -> Unit,
  onRestoreSettings: () -> Unit,
  onPresetSelect: (SizePreset) -> Unit,
  onResetDefaults: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth().testTag("configuration_panel"),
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
        Text(
          text = stringResource(R.string.section_configuration),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        TextButton(
          onClick = onResetDefaults,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("reset_defaults_button"),
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_restart),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = stringResource(R.string.action_reset_defaults))
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PresetChip(
          label = stringResource(R.string.preset_compact),
          selected =
            config.windowWidthDp.roundToInt() == 200 &&
              config.titleTextSizeSp.roundToInt() == 13 &&
              config.artistTextSizeSp.roundToInt() == 11,
          onClick = { onPresetSelect(SizePreset.COMPACT) },
          modifier = Modifier.weight(1f).testTag("preset_compact_chip"),
        )
        PresetChip(
          label = stringResource(R.string.preset_standard),
          selected =
            config.windowWidthDp.roundToInt() == 264 &&
              config.titleTextSizeSp.roundToInt() == 16 &&
              config.artistTextSizeSp.roundToInt() == 13,
          onClick = { onPresetSelect(SizePreset.STANDARD) },
          modifier = Modifier.weight(1f).testTag("preset_standard_chip"),
        )
        PresetChip(
          label = stringResource(R.string.preset_large),
          selected =
            config.windowWidthDp.roundToInt() == 332 &&
              config.titleTextSizeSp.roundToInt() == 21 &&
              config.artistTextSizeSp.roundToInt() == 17,
          onClick = { onPresetSelect(SizePreset.LARGE) },
          modifier = Modifier.weight(1f).testTag("preset_large_chip"),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(StudioSurfaceHigh)
            .clickable { onClickThroughChange(!config.clickThrough) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = stringResource(R.string.config_click_through),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.config_click_through_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate,
          )
        }
        Switch(
          checked = config.clickThrough,
          onCheckedChange = onClickThroughChange,
          colors =
            SwitchDefaults.colors(
              checkedThumbColor = StudioObsidian,
              checkedTrackColor = EmeraldGlow,
            ),
          modifier = Modifier.testTag("click_through_switch"),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      ConfigSliderRow(
        iconRes = R.drawable.ic_format_size,
        label = stringResource(R.string.config_title_text_size_label),
        valueDisplay = "${config.titleTextSizeSp.roundToInt()} sp",
        value = config.titleTextSizeSp,
        valueRange = OverlayConfig.MIN_TEXT_SIZE_SP..OverlayConfig.MAX_TEXT_SIZE_SP,
        onValueChange = onTitleTextSizeChange,
        sliderTag = "title_text_size_slider",
      )

      Spacer(modifier = Modifier.height(10.dp))

      ConfigSliderRow(
        iconRes = R.drawable.ic_format_size,
        label = stringResource(R.string.config_artist_text_size_label),
        valueDisplay = "${config.artistTextSizeSp.roundToInt()} sp",
        value = config.artistTextSizeSp,
        valueRange = OverlayConfig.MIN_TEXT_SIZE_SP..OverlayConfig.MAX_TEXT_SIZE_SP,
        onValueChange = onArtistTextSizeChange,
        sliderTag = "artist_text_size_slider",
      )

      Spacer(modifier = Modifier.height(10.dp))

      val clampedWidth = config.windowWidthDp.coerceIn(OverlayConfig.MIN_WIDTH_DP, maxDisplayWidthDp)
      val isFullWidth = clampedWidth >= maxDisplayWidthDp - 0.5f
      ConfigSliderRow(
        iconRes = R.drawable.ic_swap_horiz,
        label = stringResource(R.string.config_window_width_label),
        valueDisplay =
          if (isFullWidth) {
            stringResource(R.string.config_full_width_format, maxDisplayWidthDp.roundToInt())
          } else {
            "${clampedWidth.roundToInt()} dp"
          },
        value = clampedWidth,
        valueRange = OverlayConfig.MIN_WIDTH_DP..maxDisplayWidthDp,
        onValueChange = onWindowWidthChange,
        sliderTag = "window_width_slider",
      )

      Spacer(modifier = Modifier.height(10.dp))

      ConfigSliderRow(
        iconRes = R.drawable.ic_height,
        label = stringResource(R.string.config_window_height_label),
        valueDisplay = "${config.windowHeightDp.roundToInt()} dp",
        value = config.windowHeightDp,
        valueRange = OverlayConfig.MIN_HEIGHT_DP..OverlayConfig.MAX_HEIGHT_DP,
        onValueChange = onWindowHeightChange,
        sliderTag = "window_height_slider",
      )

      Spacer(modifier = Modifier.height(10.dp))

      ConfigSliderRow(
        iconRes = R.drawable.ic_opacity,
        label = stringResource(R.string.config_opacity_label),
        valueDisplay = "${(config.backgroundOpacity * 100f).roundToInt()}%",
        value = config.backgroundOpacity,
        valueRange = OverlayConfig.MIN_OPACITY..OverlayConfig.MAX_OPACITY,
        onValueChange = onOpacityChange,
        sliderTag = "opacity_slider",
      )

      Spacer(modifier = Modifier.height(10.dp))

      ConfigSliderRow(
        iconRes = R.drawable.ic_rounded_corner,
        label = stringResource(R.string.config_corner_radius_label),
        valueDisplay = "${config.cornerRadiusDp.roundToInt()} dp",
        value = config.cornerRadiusDp,
        valueRange = OverlayConfig.MIN_CORNER_RADIUS_DP..OverlayConfig.MAX_CORNER_RADIUS_DP,
        onValueChange = onCornerRadiusChange,
        sliderTag = "corner_radius_slider",
      )

      Spacer(modifier = Modifier.height(14.dp))
      HorizontalDivider(color = StudioBorder)
      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = stringResource(R.string.config_text_alignment_label),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(StudioSurfaceHigh)
            .border(1.dp, StudioBorder, MaterialTheme.shapes.medium)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        AlignmentOptionButton(
          label = stringResource(R.string.align_left),
          iconRes = R.drawable.ic_align_left,
          selected = config.textAlignment == OverlayTextAlignment.LEFT,
          onClick = { onAlignmentChange(OverlayTextAlignment.LEFT) },
          modifier = Modifier.weight(1f).testTag("align_left_button"),
        )
        AlignmentOptionButton(
          label = stringResource(R.string.align_center),
          iconRes = R.drawable.ic_align_center,
          selected = config.textAlignment == OverlayTextAlignment.CENTER,
          onClick = { onAlignmentChange(OverlayTextAlignment.CENTER) },
          modifier = Modifier.weight(1f).testTag("align_center_button"),
        )
        AlignmentOptionButton(
          label = stringResource(R.string.align_right),
          iconRes = R.drawable.ic_align_right,
          selected = config.textAlignment == OverlayTextAlignment.RIGHT,
          onClick = { onAlignmentChange(OverlayTextAlignment.RIGHT) },
          modifier = Modifier.weight(1f).testTag("align_right_button"),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(StudioSurfaceHigh)
            .clickable { onShowIndicatorChange(!config.showPlaybackIndicator) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = stringResource(R.string.config_show_status_indicator),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.config_show_status_indicator_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate,
          )
        }
        Switch(
          checked = config.showPlaybackIndicator,
          onCheckedChange = onShowIndicatorChange,
          colors =
            SwitchDefaults.colors(
              checkedThumbColor = StudioObsidian,
              checkedTrackColor = EmeraldGlow,
            ),
          modifier = Modifier.testTag("playback_indicator_switch"),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedButton(
        onClick = onCenterOverlay,
        shape = MaterialTheme.shapes.medium,
        border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("center_overlay_button"),
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_align_center),
          contentDescription = null,
          tint = CyanAccent,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.action_center_overlay),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onSaveSettings,
          shape = MaterialTheme.shapes.medium,
          border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
          modifier =
            Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_settings_button"),
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_save_file),
            contentDescription = null,
            tint = EmeraldGlow,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_save_settings),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }

        OutlinedButton(
          onClick = onRestoreSettings,
          shape = MaterialTheme.shapes.medium,
          border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
          modifier =
            Modifier.weight(1f).heightIn(min = 48.dp).testTag("restore_settings_button"),
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_restore_file),
            contentDescription = null,
            tint = CyanAccent,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_restore_settings),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
      }
    }
  }
}

@Composable
private fun PresetChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.fillMaxWidth(),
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
        selected = selected,
        borderColor = StudioBorder,
        selectedBorderColor = EmeraldGlow.copy(alpha = 0.6f),
      ),
    modifier = modifier.heightIn(min = 48.dp),
  )
}

@Composable
private fun ConfigSliderRow(
  @DrawableRes iconRes: Int,
  label: String,
  valueDisplay: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
  sliderTag: String,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          painter = painterResource(iconRes),
          contentDescription = null,
          tint = CyanAccent,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Box(
        modifier =
          Modifier.clip(RoundedCornerShape(8.dp))
            .background(StudioSurfaceHigh)
            .padding(horizontal = 10.dp, vertical = 4.dp)
      ) {
        Text(
          text = valueDisplay,
          style = MaterialTheme.typography.labelMedium,
          color = EmeraldGlow,
        )
      }
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = valueRange,
      colors =
        SliderDefaults.colors(
          thumbColor = EmeraldGlow,
          activeTrackColor = EmeraldGlow,
          inactiveTrackColor = StudioBorder,
        ),
      modifier = Modifier.fillMaxWidth().testTag(sliderTag),
    )
  }
}

@Composable
private fun AlignmentOptionButton(
  label: String,
  @DrawableRes iconRes: Int,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bgColor = if (selected) EmeraldGlow.copy(alpha = 0.20f) else StudioSurfaceHigh
  val contentColor = if (selected) EmeraldGlow else MutedSlate
  val borderColor = if (selected) EmeraldGlow.copy(alpha = 0.55f) else StudioSurfaceHigh

  Row(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(MaterialTheme.shapes.small)
        .background(bgColor)
        .border(1.dp, borderColor, MaterialTheme.shapes.small)
        .clickable(role = Role.RadioButton, onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      painter = painterResource(iconRes),
      contentDescription = label,
      tint = contentColor,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = contentColor,
    )
  }
}
