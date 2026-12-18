package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.OverlayConfig
import com.example.model.OverlayTextAlignment
import com.example.ui.SizePreset
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import kotlin.math.roundToInt

@Composable
fun ConfigurationPanel(
  config: OverlayConfig,
  maxDisplayWidthDp: Float,
  onTitleTextSizeChange: (Float) -> Unit,
  onArtistTextSizeChange: (Float) -> Unit,
  onLinkTextSizesChange: (Boolean) -> Unit,
  onLineCountChange: (Int) -> Unit,
  onShowTitleChange: (Boolean) -> Unit,
  onShowArtistChange: (Boolean) -> Unit,
  onSwapTitleAndArtistChange: (Boolean) -> Unit,
  onWordWrapChange: (Boolean) -> Unit,
  onWindowWidthChange: (Float) -> Unit,
  onWindowHeightChange: (Float) -> Unit,
  onOverlayMarginChange: (Float) -> Unit,
  onAlignmentChange: (OverlayTextAlignment) -> Unit,
  onOpacityChange: (Float) -> Unit,
  onCornerRadiusChange: (Float) -> Unit,
  onShowWindowOutlineChange: (Boolean) -> Unit,
  onShowTextOutlineChange: (Boolean) -> Unit,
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
    shape = MaterialTheme.shapes.medium,
    color = StudioSurface,
    tonalElevation = 2.dp,
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CompactPillButton(
          label = stringResource(R.string.preset_compact),
          selected =
            config.windowWidthDp.roundToInt() == 200 &&
              config.titleTextSizeSp.roundToInt() == 13 &&
              config.artistTextSizeSp.roundToInt() == 11,
          onClick = { onPresetSelect(SizePreset.COMPACT) },
          showCheck = false,
          modifier = Modifier.weight(1f).testTag("preset_compact_chip"),
        )
        CompactPillButton(
          label = stringResource(R.string.preset_standard),
          selected =
            config.windowWidthDp.roundToInt() == 264 &&
              config.titleTextSizeSp.roundToInt() == 16 &&
              config.artistTextSizeSp.roundToInt() == 13,
          onClick = { onPresetSelect(SizePreset.STANDARD) },
          showCheck = false,
          modifier = Modifier.weight(1f).testTag("preset_standard_chip"),
        )
        CompactPillButton(
          label = stringResource(R.string.preset_large),
          selected =
            config.windowWidthDp.roundToInt() == 332 &&
              config.titleTextSizeSp.roundToInt() == 21 &&
              config.artistTextSizeSp.roundToInt() == 17,
          onClick = { onPresetSelect(SizePreset.LARGE) },
          showCheck = false,
          modifier = Modifier.weight(1f).testTag("preset_large_chip"),
        )
        Row(
          modifier =
            Modifier.height(28.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(StudioSurfaceHigh)
              .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
              .clickable(role = Role.Button, onClick = onResetDefaults)
              .padding(horizontal = 8.dp)
              .testTag("reset_defaults_button"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_restart),
            contentDescription = stringResource(R.string.action_reset_defaults),
            tint = CyanAccent,
            modifier = Modifier.size(13.dp),
          )
          Text(
            text = stringResource(R.string.action_reset_defaults),
            style = MaterialTheme.typography.labelSmall,
            color = CyanAccent,
            maxLines = 1,
          )
        }
      }

      Spacer(modifier = Modifier.height(5.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        CompactPillButton(
          label = stringResource(R.string.config_show_title),
          selected = config.showTitle,
          onClick = { onShowTitleChange(!config.showTitle) },
          modifier = Modifier.weight(1f).testTag("show_title_toggle"),
        )
        CompactPillButton(
          label = stringResource(R.string.config_show_artist),
          selected = config.showArtist,
          onClick = { onShowArtistChange(!config.showArtist) },
          modifier = Modifier.weight(1f).testTag("show_artist_toggle"),
        )
        CompactPillButton(
          label = stringResource(R.string.config_swap_order),
          selected = config.swapTitleAndArtist,
          onClick = { onSwapTitleAndArtistChange(!config.swapTitleAndArtist) },
          showCheck = false,
          iconRes = R.drawable.ic_swap_vert,
          modifier = Modifier.weight(0.95f).testTag("swap_order_toggle"),
        )
      }

      Spacer(modifier = Modifier.height(5.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Row(
          modifier =
            Modifier.weight(1.1f)
              .height(28.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(StudioSurfaceHigh)
              .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
              .padding(2.dp),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          SegmentedMiniOption(
            label = stringResource(R.string.config_one_line),
            selected = config.lineCount == 1,
            onClick = { onLineCountChange(1) },
            modifier = Modifier.weight(1f).testTag("one_line_button"),
          )
          SegmentedMiniOption(
            label = stringResource(R.string.config_two_lines),
            selected = config.lineCount == 2,
            onClick = { onLineCountChange(2) },
            modifier = Modifier.weight(1f).testTag("two_lines_button"),
          )
        }
        CompactPillButton(
          label = stringResource(R.string.config_word_wrap),
          selected = config.wordWrap,
          onClick = { onWordWrapChange(!config.wordWrap) },
          modifier = Modifier.weight(0.9f).testTag("word_wrap_toggle"),
        )
      }

      Spacer(modifier = Modifier.height(5.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        CompactPillButton(
          label = stringResource(R.string.config_click_through),
          selected = config.clickThrough,
          onClick = { onClickThroughChange(!config.clickThrough) },
          modifier = Modifier.weight(1f).testTag("click_through_switch"),
        )
        CompactPillButton(
          label = stringResource(R.string.config_link_text_sizes),
          selected = config.linkTextSizes,
          onClick = { onLinkTextSizesChange(!config.linkTextSizes) },
          iconRes = R.drawable.ic_link,
          modifier = Modifier.weight(1f).testTag("link_text_sizes_switch"),
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      if (config.linkTextSizes) {
        InlineSliderRow(
          label = stringResource(R.string.config_linked_text_size_label),
          valueDisplay = "${config.titleTextSizeSp.roundToInt()}sp",
          value = config.titleTextSizeSp,
          valueRange = OverlayConfig.MIN_TEXT_SIZE_SP..OverlayConfig.MAX_TEXT_SIZE_SP,
          onValueChange = onTitleTextSizeChange,
          sliderTag = "title_text_size_slider",
        )
      } else {
        if (config.showTitle) {
          InlineSliderRow(
            label = stringResource(R.string.config_title_text_size_label),
            valueDisplay = "${config.titleTextSizeSp.roundToInt()}sp",
            value = config.titleTextSizeSp,
            valueRange = OverlayConfig.MIN_TEXT_SIZE_SP..OverlayConfig.MAX_TEXT_SIZE_SP,
            onValueChange = onTitleTextSizeChange,
            sliderTag = "title_text_size_slider",
          )
        }
        if (config.showTitle && config.showArtist) {
          Spacer(modifier = Modifier.height(2.dp))
        }
        if (config.showArtist) {
          InlineSliderRow(
            label = stringResource(R.string.config_artist_text_size_label),
            valueDisplay = "${config.artistTextSizeSp.roundToInt()}sp",
            value = config.artistTextSizeSp,
            valueRange = OverlayConfig.MIN_TEXT_SIZE_SP..OverlayConfig.MAX_TEXT_SIZE_SP,
            onValueChange = onArtistTextSizeChange,
            sliderTag = "artist_text_size_slider",
          )
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      val clampedWidth = config.windowWidthDp.coerceIn(OverlayConfig.MIN_WIDTH_DP, maxDisplayWidthDp)
      val isFullWidth = clampedWidth >= maxDisplayWidthDp - 0.5f
      InlineSliderRow(
        label = stringResource(R.string.config_window_width_label),
        valueDisplay =
          if (isFullWidth) {
            stringResource(R.string.config_full_width_format)
          } else {
            "${clampedWidth.roundToInt()}dp"
          },
        value = clampedWidth,
        valueRange = OverlayConfig.MIN_WIDTH_DP..maxDisplayWidthDp,
        onValueChange = onWindowWidthChange,
        sliderTag = "window_width_slider",
      )

      Spacer(modifier = Modifier.height(2.dp))

      InlineSliderRow(
        label = stringResource(R.string.config_window_height_label),
        valueDisplay = "${config.windowHeightDp.roundToInt()}dp",
        value = config.windowHeightDp,
        valueRange = OverlayConfig.MIN_HEIGHT_DP..OverlayConfig.MAX_HEIGHT_DP,
        onValueChange = onWindowHeightChange,
        sliderTag = "window_height_slider",
      )

      Spacer(modifier = Modifier.height(2.dp))

      InlineSliderRow(
        label = stringResource(R.string.config_margin_label),
        valueDisplay = "${config.overlayMarginDp.roundToInt()}dp",
        value = config.overlayMarginDp,
        valueRange = OverlayConfig.MIN_MARGIN_DP..OverlayConfig.MAX_MARGIN_DP,
        onValueChange = onOverlayMarginChange,
        sliderTag = "overlay_margin_slider",
      )

      Spacer(modifier = Modifier.height(2.dp))

      InlineSliderRow(
        label = stringResource(R.string.config_opacity_label),
        valueDisplay = "${(config.backgroundOpacity * 100f).roundToInt()}%",
        value = config.backgroundOpacity,
        valueRange = OverlayConfig.MIN_OPACITY..OverlayConfig.MAX_OPACITY,
        onValueChange = onOpacityChange,
        sliderTag = "opacity_slider",
      )

      Spacer(modifier = Modifier.height(2.dp))

      InlineSliderRow(
        label = stringResource(R.string.config_corner_radius_label),
        valueDisplay = "${config.cornerRadiusDp.roundToInt()}dp",
        value = config.cornerRadiusDp,
        valueRange = OverlayConfig.MIN_CORNER_RADIUS_DP..OverlayConfig.MAX_CORNER_RADIUS_DP,
        onValueChange = onCornerRadiusChange,
        sliderTag = "corner_radius_slider",
      )

      Spacer(modifier = Modifier.height(5.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        CompactPillButton(
          label = stringResource(R.string.config_window_outline),
          selected = config.showWindowOutline,
          onClick = { onShowWindowOutlineChange(!config.showWindowOutline) },
          modifier = Modifier.weight(1f).testTag("window_outline_toggle"),
        )
        CompactPillButton(
          label = stringResource(R.string.config_text_outline),
          selected = config.showTextOutline,
          onClick = { onShowTextOutlineChange(!config.showTextOutline) },
          modifier = Modifier.weight(1f).testTag("text_outline_toggle"),
        )
      }

      Spacer(modifier = Modifier.height(5.dp))

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(StudioSurfaceHigh)
            .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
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

      Spacer(modifier = Modifier.height(5.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        OutlinedButton(
          onClick = onCenterOverlay,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, StudioBorder),
          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
          modifier = Modifier.weight(1f).height(32.dp).testTag("center_overlay_button"),
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_align_center),
            contentDescription = null,
            tint = CyanAccent,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = stringResource(R.string.action_center_overlay),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        OutlinedButton(
          onClick = onSaveSettings,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, StudioBorder),
          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
          modifier = Modifier.weight(1f).height(32.dp).testTag("save_settings_button"),
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_save_file),
            contentDescription = null,
            tint = EmeraldGlow,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = stringResource(R.string.action_save_settings),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        OutlinedButton(
          onClick = onRestoreSettings,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, StudioBorder),
          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
          modifier = Modifier.weight(1f).height(32.dp).testTag("restore_settings_button"),
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_restore_file),
            contentDescription = null,
            tint = CyanAccent,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = stringResource(R.string.action_restore_settings),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun SegmentedMiniOption(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bgColor = if (selected) EmeraldGlow.copy(alpha = 0.20f) else StudioSurfaceHigh
  val contentColor = if (selected) EmeraldGlow else MutedSlate
  val borderColor = if (selected) EmeraldGlow.copy(alpha = 0.55f) else StudioSurfaceHigh

  Box(
    modifier =
      modifier
        .height(24.dp)
        .clip(RoundedCornerShape(6.dp))
        .background(bgColor)
        .border(1.dp, borderColor, RoundedCornerShape(6.dp))
        .clickable(role = Role.RadioButton, onClick = onClick)
        .padding(horizontal = 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun CompactPillButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  showCheck: Boolean = true,
  @DrawableRes iconRes: Int? = null,
) {
  val bgColor = if (selected) EmeraldGlow.copy(alpha = 0.18f) else StudioSurfaceHigh
  val contentColor = if (selected) EmeraldGlow else MutedSlate
  val borderColor = if (selected) EmeraldGlow.copy(alpha = 0.55f) else StudioBorder

  Row(
    modifier =
      modifier
        .height(28.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(bgColor)
        .border(1.dp, borderColor, RoundedCornerShape(8.dp))
        .clickable(role = Role.Checkbox, onClick = onClick)
        .padding(horizontal = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    if (showCheck && selected) {
      Icon(
        imageVector = Icons.Rounded.Check,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(12.dp),
      )
      Spacer(modifier = Modifier.width(3.dp))
    } else if (iconRes != null) {
      Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(12.dp),
      )
      Spacer(modifier = Modifier.width(3.dp))
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun InlineSliderRow(
  label: String,
  valueDisplay: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
  sliderTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth().height(24.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.width(62.dp),
    )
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
      modifier = Modifier.weight(1f).height(24.dp).testTag(sliderTag),
    )
    Box(
      modifier =
        Modifier.width(42.dp)
          .clip(RoundedCornerShape(5.dp))
          .background(StudioSurfaceHigh)
          .padding(horizontal = 4.dp, vertical = 2.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = valueDisplay,
        style = MaterialTheme.typography.labelSmall,
        color = EmeraldGlow,
        textAlign = TextAlign.Center,
        maxLines = 1,
      )
    }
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
        .height(26.dp)
        .clip(RoundedCornerShape(6.dp))
        .background(bgColor)
        .border(1.dp, borderColor, RoundedCornerShape(6.dp))
        .clickable(role = Role.RadioButton, onClick = onClick)
        .padding(horizontal = 6.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      painter = painterResource(iconRes),
      contentDescription = label,
      tint = contentColor,
      modifier = Modifier.size(13.dp),
    )
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = contentColor,
      maxLines = 1,
    )
  }
}
