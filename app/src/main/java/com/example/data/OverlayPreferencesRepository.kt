package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.OverlayConfig
import com.example.model.OverlayTextAlignment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.overlayDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "trackfloat_overlay_prefs")

class OverlayPreferencesRepository(private val context: Context) {

  private object Keys {
    val TEXT_SIZE_SP = floatPreferencesKey("text_size_sp")
    val TITLE_TEXT_SIZE_SP = floatPreferencesKey("title_text_size_sp")
    val ARTIST_TEXT_SIZE_SP = floatPreferencesKey("artist_text_size_sp")
    val LINK_TEXT_SIZES = booleanPreferencesKey("link_text_sizes")
    val LINE_COUNT = intPreferencesKey("line_count")
    val SHOW_TITLE = booleanPreferencesKey("show_title")
    val SHOW_ARTIST = booleanPreferencesKey("show_artist")
    val SWAP_TITLE_AND_ARTIST = booleanPreferencesKey("swap_title_and_artist")
    val WORD_WRAP = booleanPreferencesKey("word_wrap")
    val WINDOW_WIDTH_DP = floatPreferencesKey("window_width_dp")
    val WINDOW_HEIGHT_DP = floatPreferencesKey("window_height_dp")
    val OVERLAY_MARGIN_DP = floatPreferencesKey("overlay_margin_dp")
    val TEXT_ALIGNMENT = stringPreferencesKey("text_alignment")
    val BACKGROUND_OPACITY = floatPreferencesKey("background_opacity")
    val CORNER_RADIUS_DP = floatPreferencesKey("corner_radius_dp")
    val SHOW_WINDOW_OUTLINE = booleanPreferencesKey("show_window_outline")
    val SHOW_TEXT_OUTLINE = booleanPreferencesKey("show_text_outline")
    val CLICK_THROUGH = booleanPreferencesKey("click_through")
    val IS_CENTERED_HORIZONTALLY = booleanPreferencesKey("is_centered_horizontally")
    val OVERLAY_X = intPreferencesKey("overlay_x")
    val OVERLAY_Y = intPreferencesKey("overlay_y")
  }

  val configFlow: Flow<OverlayConfig> =
    context.overlayDataStore.data.map { prefs ->
      val alignmentName =
        prefs[Keys.TEXT_ALIGNMENT] ?: OverlayConfig.Default.textAlignment.name
      val alignment =
        runCatching { OverlayTextAlignment.valueOf(alignmentName) }
          .getOrDefault(OverlayConfig.Default.textAlignment)

      val legacyTextSize = prefs[Keys.TEXT_SIZE_SP]
      val titleSize =
        (prefs[Keys.TITLE_TEXT_SIZE_SP] ?: legacyTextSize ?: OverlayConfig.Default.titleTextSizeSp)
          .coerceIn(OverlayConfig.MIN_TEXT_SIZE_SP, OverlayConfig.MAX_TEXT_SIZE_SP)
      val artistSize =
        (prefs[Keys.ARTIST_TEXT_SIZE_SP]
            ?: legacyTextSize?.times(0.82f)
            ?: OverlayConfig.Default.artistTextSizeSp)
          .coerceIn(OverlayConfig.MIN_TEXT_SIZE_SP, OverlayConfig.MAX_TEXT_SIZE_SP)

      val linkTextSizes = prefs[Keys.LINK_TEXT_SIZES] ?: OverlayConfig.Default.linkTextSizes
      val rawShowTitle = prefs[Keys.SHOW_TITLE] ?: OverlayConfig.Default.showTitle
      val rawShowArtist = prefs[Keys.SHOW_ARTIST] ?: OverlayConfig.Default.showArtist
      val effectiveShowTitle = if (!rawShowTitle && !rawShowArtist) true else rawShowTitle

      OverlayConfig(
        titleTextSizeSp = titleSize,
        artistTextSizeSp = if (linkTextSizes) titleSize else artistSize,
        linkTextSizes = linkTextSizes,
        lineCount =
          (prefs[Keys.LINE_COUNT] ?: OverlayConfig.Default.lineCount).coerceIn(
            OverlayConfig.MIN_LINE_COUNT,
            OverlayConfig.MAX_LINE_COUNT,
          ),
        showTitle = effectiveShowTitle,
        showArtist = rawShowArtist,
        swapTitleAndArtist =
          prefs[Keys.SWAP_TITLE_AND_ARTIST] ?: OverlayConfig.Default.swapTitleAndArtist,
        wordWrap = prefs[Keys.WORD_WRAP] ?: OverlayConfig.Default.wordWrap,
        windowWidthDp =
          (prefs[Keys.WINDOW_WIDTH_DP] ?: OverlayConfig.Default.windowWidthDp).coerceIn(
            OverlayConfig.MIN_WIDTH_DP,
            OverlayConfig.MAX_WIDTH_DP,
          ),
        windowHeightDp =
          (prefs[Keys.WINDOW_HEIGHT_DP] ?: OverlayConfig.Default.windowHeightDp).coerceIn(
            OverlayConfig.MIN_HEIGHT_DP,
            OverlayConfig.MAX_HEIGHT_DP,
          ),
        overlayMarginDp =
          (prefs[Keys.OVERLAY_MARGIN_DP] ?: OverlayConfig.Default.overlayMarginDp).coerceIn(
            OverlayConfig.MIN_MARGIN_DP,
            OverlayConfig.MAX_MARGIN_DP,
          ),
        textAlignment = alignment,
        backgroundOpacity =
          (prefs[Keys.BACKGROUND_OPACITY] ?: OverlayConfig.Default.backgroundOpacity).coerceIn(
            OverlayConfig.MIN_OPACITY,
            OverlayConfig.MAX_OPACITY,
          ),
        cornerRadiusDp =
          (prefs[Keys.CORNER_RADIUS_DP] ?: OverlayConfig.Default.cornerRadiusDp).coerceIn(
            OverlayConfig.MIN_CORNER_RADIUS_DP,
            OverlayConfig.MAX_CORNER_RADIUS_DP,
          ),
        showWindowOutline =
          prefs[Keys.SHOW_WINDOW_OUTLINE] ?: OverlayConfig.Default.showWindowOutline,
        showTextOutline = prefs[Keys.SHOW_TEXT_OUTLINE] ?: OverlayConfig.Default.showTextOutline,
        clickThrough = prefs[Keys.CLICK_THROUGH] ?: OverlayConfig.Default.clickThrough,
        isCenteredHorizontally =
          prefs[Keys.IS_CENTERED_HORIZONTALLY] ?: OverlayConfig.Default.isCenteredHorizontally,
        overlayX = prefs[Keys.OVERLAY_X] ?: OverlayConfig.Default.overlayX,
        overlayY = prefs[Keys.OVERLAY_Y] ?: OverlayConfig.Default.overlayY,
      )
    }

  suspend fun updateTitleTextSize(sizeSp: Float) {
    val clamped = sizeSp.coerceIn(OverlayConfig.MIN_TEXT_SIZE_SP, OverlayConfig.MAX_TEXT_SIZE_SP)
    context.overlayDataStore.edit { prefs ->
      prefs[Keys.TITLE_TEXT_SIZE_SP] = clamped
      if (prefs[Keys.LINK_TEXT_SIZES] == true) {
        prefs[Keys.ARTIST_TEXT_SIZE_SP] = clamped
      }
    }
  }

  suspend fun updateArtistTextSize(sizeSp: Float) {
    val clamped = sizeSp.coerceIn(OverlayConfig.MIN_TEXT_SIZE_SP, OverlayConfig.MAX_TEXT_SIZE_SP)
    context.overlayDataStore.edit { prefs ->
      prefs[Keys.ARTIST_TEXT_SIZE_SP] = clamped
      if (prefs[Keys.LINK_TEXT_SIZES] == true) {
        prefs[Keys.TITLE_TEXT_SIZE_SP] = clamped
      }
    }
  }

  suspend fun updateLinkTextSizes(linked: Boolean) {
    context.overlayDataStore.edit { prefs ->
      prefs[Keys.LINK_TEXT_SIZES] = linked
      if (linked) {
        val currentTitle =
          (prefs[Keys.TITLE_TEXT_SIZE_SP] ?: OverlayConfig.Default.titleTextSizeSp).coerceIn(
            OverlayConfig.MIN_TEXT_SIZE_SP,
            OverlayConfig.MAX_TEXT_SIZE_SP,
          )
        prefs[Keys.ARTIST_TEXT_SIZE_SP] = currentTitle
      }
    }
  }

  suspend fun updateLineCount(lineCount: Int) {
    context.overlayDataStore.edit { prefs ->
      prefs[Keys.LINE_COUNT] =
        lineCount.coerceIn(OverlayConfig.MIN_LINE_COUNT, OverlayConfig.MAX_LINE_COUNT)
    }
  }

  suspend fun updateShowTitle(show: Boolean) {
    context.overlayDataStore.edit { prefs ->
      val currentArtist = prefs[Keys.SHOW_ARTIST] ?: OverlayConfig.Default.showArtist
      prefs[Keys.SHOW_TITLE] = show
      if (!show && !currentArtist) {
        prefs[Keys.SHOW_ARTIST] = true
      }
    }
  }

  suspend fun updateShowArtist(show: Boolean) {
    context.overlayDataStore.edit { prefs ->
      val currentTitle = prefs[Keys.SHOW_TITLE] ?: OverlayConfig.Default.showTitle
      prefs[Keys.SHOW_ARTIST] = show
      if (!show && !currentTitle) {
        prefs[Keys.SHOW_TITLE] = true
      }
    }
  }

  suspend fun updateSwapTitleAndArtist(swapped: Boolean) {
    context.overlayDataStore.edit { prefs -> prefs[Keys.SWAP_TITLE_AND_ARTIST] = swapped }
  }

  suspend fun updateWordWrap(enabled: Boolean) {
    context.overlayDataStore.edit { prefs -> prefs[Keys.WORD_WRAP] = enabled }
  }

  suspend fun updateWindowSize(widthDp: Float, heightDp: Float) {
    context.overlayDataStore.edit { prefs ->
      prefs[Keys.WINDOW_WIDTH_DP] =
        widthDp.coerceIn(OverlayConfig.MIN_WIDTH_DP, OverlayConfig.MAX_WIDTH_DP)
      prefs[Keys.WINDOW_HEIGHT_DP] =
        heightDp.coerceIn(OverlayConfig.MIN_HEIGHT_DP, OverlayConfig.MAX_HEIGHT_DP)
    }
  }

  suspend fun updateTextAlignment(alignment: OverlayTextAlignment) {
    context.overlayDataStore.edit { prefs -> prefs[Keys.TEXT_ALIGNMENT] = alignment.name }
  }

  suspend fun updateBackgroundOpacity(opacity: Float) {
    context.overlayDataStore.edit { prefs ->
      prefs[Keys.BACKGROUND_OPACITY] =
        opacity.coerceIn(OverlayConfig.MIN_OPACITY, OverlayConfig.MAX_OPACITY)
    }
  }

  suspend fun updateCornerRadius(radiusDp: Float) {
    context.overlayDataStore.edit { prefs ->
      prefs[Keys.CORNER_RADIUS_DP] =
        radiusDp.coerceIn(OverlayConfig.MIN_CORNER_RADIUS_DP, OverlayConfig.MAX_CORNER_RADIUS_DP)
    }
  }

  suspend fun updateOverlayMargin(marginDp: Float) {
    context.overlayDataStore.edit { prefs ->
      prefs[Keys.OVERLAY_MARGIN_DP] =
        marginDp.coerceIn(OverlayConfig.MIN_MARGIN_DP, OverlayConfig.MAX_MARGIN_DP)
    }
  }

  suspend fun updateShowWindowOutline(show: Boolean) {
    context.overlayDataStore.edit { prefs -> prefs[Keys.SHOW_WINDOW_OUTLINE] = show }
  }

  suspend fun updateShowTextOutline(show: Boolean) {
    context.overlayDataStore.edit { prefs -> prefs[Keys.SHOW_TEXT_OUTLINE] = show }
  }

  suspend fun updateClickThrough(enabled: Boolean) {
    context.overlayDataStore.edit { prefs -> prefs[Keys.CLICK_THROUGH] = enabled }
  }

  suspend fun updateCenteredHorizontally(centered: Boolean) {
    context.overlayDataStore.edit { prefs -> prefs[Keys.IS_CENTERED_HORIZONTALLY] = centered }
  }

  suspend fun updateOverlayPosition(x: Int, y: Int, centeredHorizontally: Boolean) {
    context.overlayDataStore.edit { prefs ->
      prefs[Keys.OVERLAY_X] = x
      prefs[Keys.OVERLAY_Y] = y
      prefs[Keys.IS_CENTERED_HORIZONTALLY] = centeredHorizontally
    }
  }

  suspend fun applyPreset(
    titleTextSizeSp: Float,
    artistTextSizeSp: Float,
    windowWidthDp: Float,
    windowHeightDp: Float,
    cornerRadiusDp: Float,
  ) {
    context.overlayDataStore.edit { prefs ->
      val linked = prefs[Keys.LINK_TEXT_SIZES] == true
      prefs[Keys.TITLE_TEXT_SIZE_SP] = titleTextSizeSp
      prefs[Keys.ARTIST_TEXT_SIZE_SP] = if (linked) titleTextSizeSp else artistTextSizeSp
      prefs[Keys.WINDOW_WIDTH_DP] = windowWidthDp
      prefs[Keys.WINDOW_HEIGHT_DP] = windowHeightDp
      prefs[Keys.CORNER_RADIUS_DP] = cornerRadiusDp
    }
  }

  suspend fun resetToDefaults() {
    context.overlayDataStore.edit { prefs ->
      val currentX = prefs[Keys.OVERLAY_X] ?: OverlayConfig.Default.overlayX
      val currentY = prefs[Keys.OVERLAY_Y] ?: OverlayConfig.Default.overlayY
      prefs.clear()
      prefs[Keys.OVERLAY_X] = currentX
      prefs[Keys.OVERLAY_Y] = currentY
    }
  }

  suspend fun exportToJson(): String {
    val current = configFlow.first()
    return serializeConfig(current)
  }

  suspend fun restoreFromJson(rawJson: String): Result<OverlayConfig> {
    return parseConfig(rawJson).onSuccess { restored -> restoreConfig(restored) }
  }

  suspend fun restoreConfig(config: OverlayConfig) {
    context.overlayDataStore.edit { prefs ->
      prefs[Keys.TITLE_TEXT_SIZE_SP] =
        config.titleTextSizeSp.coerceIn(
          OverlayConfig.MIN_TEXT_SIZE_SP,
          OverlayConfig.MAX_TEXT_SIZE_SP,
        )
      prefs[Keys.ARTIST_TEXT_SIZE_SP] =
        (if (config.linkTextSizes) config.titleTextSizeSp else config.artistTextSizeSp).coerceIn(
          OverlayConfig.MIN_TEXT_SIZE_SP,
          OverlayConfig.MAX_TEXT_SIZE_SP,
        )
      prefs[Keys.LINK_TEXT_SIZES] = config.linkTextSizes
      prefs[Keys.LINE_COUNT] =
        config.lineCount.coerceIn(OverlayConfig.MIN_LINE_COUNT, OverlayConfig.MAX_LINE_COUNT)
      val effectiveShowTitle = if (!config.showTitle && !config.showArtist) true else config.showTitle
      prefs[Keys.SHOW_TITLE] = effectiveShowTitle
      prefs[Keys.SHOW_ARTIST] = config.showArtist
      prefs[Keys.SWAP_TITLE_AND_ARTIST] = config.swapTitleAndArtist
      prefs[Keys.WORD_WRAP] = config.wordWrap
      prefs[Keys.WINDOW_WIDTH_DP] =
        config.windowWidthDp.coerceIn(OverlayConfig.MIN_WIDTH_DP, OverlayConfig.MAX_WIDTH_DP)
      prefs[Keys.WINDOW_HEIGHT_DP] =
        config.windowHeightDp.coerceIn(OverlayConfig.MIN_HEIGHT_DP, OverlayConfig.MAX_HEIGHT_DP)
      prefs[Keys.OVERLAY_MARGIN_DP] =
        config.overlayMarginDp.coerceIn(OverlayConfig.MIN_MARGIN_DP, OverlayConfig.MAX_MARGIN_DP)
      prefs[Keys.TEXT_ALIGNMENT] = config.textAlignment.name
      prefs[Keys.BACKGROUND_OPACITY] =
        config.backgroundOpacity.coerceIn(OverlayConfig.MIN_OPACITY, OverlayConfig.MAX_OPACITY)
      prefs[Keys.CORNER_RADIUS_DP] =
        config.cornerRadiusDp.coerceIn(
          OverlayConfig.MIN_CORNER_RADIUS_DP,
          OverlayConfig.MAX_CORNER_RADIUS_DP,
        )
      prefs[Keys.SHOW_WINDOW_OUTLINE] = config.showWindowOutline
      prefs[Keys.SHOW_TEXT_OUTLINE] = config.showTextOutline
      prefs[Keys.CLICK_THROUGH] = config.clickThrough
      prefs[Keys.IS_CENTERED_HORIZONTALLY] = config.isCenteredHorizontally
      prefs[Keys.OVERLAY_X] = config.overlayX.coerceAtLeast(0)
      prefs[Keys.OVERLAY_Y] = config.overlayY.coerceAtLeast(0)
    }
  }

  companion object {
    private const val BACKUP_FORMAT_VERSION = 1
    private const val BACKUP_APP_ID = "unCute Floating Song Title"
    private const val LEGACY_BACKUP_APP_ID = "TrackFloat"
    private const val MAX_BACKUP_BYTES = 64 * 1024

    fun serializeConfig(config: OverlayConfig): String {
      return JSONObject()
        .put("version", BACKUP_FORMAT_VERSION)
        .put("app", BACKUP_APP_ID)
        .put("titleTextSizeSp", config.titleTextSizeSp.toDouble())
        .put("artistTextSizeSp", config.artistTextSizeSp.toDouble())
        .put("linkTextSizes", config.linkTextSizes)
        .put("lineCount", config.lineCount)
        .put("showTitle", config.showTitle)
        .put("showArtist", config.showArtist)
        .put("swapTitleAndArtist", config.swapTitleAndArtist)
        .put("wordWrap", config.wordWrap)
        .put("windowWidthDp", config.windowWidthDp.toDouble())
        .put("windowHeightDp", config.windowHeightDp.toDouble())
        .put("overlayMarginDp", config.overlayMarginDp.toDouble())
        .put("textAlignment", config.textAlignment.name)
        .put("backgroundOpacity", config.backgroundOpacity.toDouble())
        .put("cornerRadiusDp", config.cornerRadiusDp.toDouble())
        .put("showWindowOutline", config.showWindowOutline)
        .put("showTextOutline", config.showTextOutline)
        .put("clickThrough", config.clickThrough)
        .put("isCenteredHorizontally", config.isCenteredHorizontally)
        .put("overlayX", config.overlayX)
        .put("overlayY", config.overlayY)
        .toString(2)
    }

    fun parseConfig(rawJson: String): Result<OverlayConfig> = runCatching {
      require(rawJson.isNotBlank() && rawJson.length <= MAX_BACKUP_BYTES) {
        "Backup file is empty or too large"
      }
      val json = JSONObject(rawJson)
      val appField = json.optString("app")
      val hasRecognizedKey =
        appField == BACKUP_APP_ID ||
          appField == LEGACY_BACKUP_APP_ID ||
          json.has("titleTextSizeSp") ||
          json.has("windowWidthDp") ||
          json.has("windowHeightDp") ||
          json.has("backgroundOpacity")
      require(hasRecognizedKey) { "Not a valid settings file" }

      val defaults = OverlayConfig.Default
      val alignment =
        runCatching {
            OverlayTextAlignment.valueOf(json.optString("textAlignment", defaults.textAlignment.name))
          }
          .getOrDefault(defaults.textAlignment)

      val linkTextSizes = json.optBoolean("linkTextSizes", defaults.linkTextSizes)
      val parsedTitleSize =
        json
          .optDouble("titleTextSizeSp", defaults.titleTextSizeSp.toDouble())
          .toFloat()
          .takeIf { it.isFinite() }
          ?.coerceIn(OverlayConfig.MIN_TEXT_SIZE_SP, OverlayConfig.MAX_TEXT_SIZE_SP)
          ?: defaults.titleTextSizeSp
      val parsedArtistSize =
        json
          .optDouble("artistTextSizeSp", defaults.artistTextSizeSp.toDouble())
          .toFloat()
          .takeIf { it.isFinite() }
          ?.coerceIn(OverlayConfig.MIN_TEXT_SIZE_SP, OverlayConfig.MAX_TEXT_SIZE_SP)
          ?: defaults.artistTextSizeSp

      val parsedShowTitle = json.optBoolean("showTitle", defaults.showTitle)
      val parsedShowArtist = json.optBoolean("showArtist", defaults.showArtist)
      val effectiveShowTitle = if (!parsedShowTitle && !parsedShowArtist) true else parsedShowTitle

      OverlayConfig(
        titleTextSizeSp = parsedTitleSize,
        artistTextSizeSp = if (linkTextSizes) parsedTitleSize else parsedArtistSize,
        linkTextSizes = linkTextSizes,
        lineCount =
          json
            .optInt("lineCount", defaults.lineCount)
            .coerceIn(OverlayConfig.MIN_LINE_COUNT, OverlayConfig.MAX_LINE_COUNT),
        showTitle = effectiveShowTitle,
        showArtist = parsedShowArtist,
        swapTitleAndArtist =
          json.optBoolean("swapTitleAndArtist", defaults.swapTitleAndArtist),
        wordWrap = json.optBoolean("wordWrap", defaults.wordWrap),
        windowWidthDp =
          json
            .optDouble("windowWidthDp", defaults.windowWidthDp.toDouble())
            .toFloat()
            .takeIf { it.isFinite() }
            ?.coerceIn(OverlayConfig.MIN_WIDTH_DP, OverlayConfig.MAX_WIDTH_DP)
            ?: defaults.windowWidthDp,
        windowHeightDp =
          json
            .optDouble("windowHeightDp", defaults.windowHeightDp.toDouble())
            .toFloat()
            .takeIf { it.isFinite() }
            ?.coerceIn(OverlayConfig.MIN_HEIGHT_DP, OverlayConfig.MAX_HEIGHT_DP)
            ?: defaults.windowHeightDp,
        overlayMarginDp =
          json
            .optDouble("overlayMarginDp", defaults.overlayMarginDp.toDouble())
            .toFloat()
            .takeIf { it.isFinite() }
            ?.coerceIn(OverlayConfig.MIN_MARGIN_DP, OverlayConfig.MAX_MARGIN_DP)
            ?: defaults.overlayMarginDp,
        textAlignment = alignment,
        backgroundOpacity =
          json
            .optDouble("backgroundOpacity", defaults.backgroundOpacity.toDouble())
            .toFloat()
            .takeIf { it.isFinite() }
            ?.coerceIn(OverlayConfig.MIN_OPACITY, OverlayConfig.MAX_OPACITY)
            ?: defaults.backgroundOpacity,
        cornerRadiusDp =
          json
            .optDouble("cornerRadiusDp", defaults.cornerRadiusDp.toDouble())
            .toFloat()
            .takeIf { it.isFinite() }
            ?.coerceIn(OverlayConfig.MIN_CORNER_RADIUS_DP, OverlayConfig.MAX_CORNER_RADIUS_DP)
            ?: defaults.cornerRadiusDp,
        showWindowOutline = json.optBoolean("showWindowOutline", defaults.showWindowOutline),
        showTextOutline = json.optBoolean("showTextOutline", defaults.showTextOutline),
        clickThrough = json.optBoolean("clickThrough", defaults.clickThrough),
        isCenteredHorizontally =
          json.optBoolean("isCenteredHorizontally", defaults.isCenteredHorizontally),
        overlayX = json.optInt("overlayX", defaults.overlayX).coerceAtLeast(0),
        overlayY = json.optInt("overlayY", defaults.overlayY).coerceAtLeast(0),
      )
    }
  }
}
