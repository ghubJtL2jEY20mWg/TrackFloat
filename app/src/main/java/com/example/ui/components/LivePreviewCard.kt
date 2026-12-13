package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.OverlayConfig
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.StudioSurface
import kotlin.math.roundToInt

@Composable
fun LivePreviewCard(
  config: OverlayConfig,
  maxDisplayWidthDp: Float,
  modifier: Modifier = Modifier,
) {
  val clampedWidthDp = config.windowWidthDp.coerceIn(OverlayConfig.MIN_WIDTH_DP, maxDisplayWidthDp)

  Surface(
    modifier = modifier.fillMaxWidth().testTag("live_preview_card"),
    shape = MaterialTheme.shapes.large,
    color = StudioSurface,
    tonalElevation = 2.dp,
  ) {
    Box(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text =
          stringResource(
            R.string.preview_dimensions_format,
            clampedWidthDp.roundToInt(),
            config.windowHeightDp.roundToInt(),
            config.titleTextSizeSp.roundToInt(),
            config.artistTextSizeSp.roundToInt(),
            (config.backgroundOpacity * 100f).roundToInt(),
          ),
        style = MaterialTheme.typography.labelMedium,
        color = MutedSlate,
        modifier = Modifier.testTag("preview_metrics_label"),
      )
    }
  }
}
