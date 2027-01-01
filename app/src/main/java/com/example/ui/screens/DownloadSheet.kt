package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadRecordEntity
import com.example.data.model.DownloadFormat
import com.example.data.model.DownloadStreamState
import com.example.data.model.MediaPlatform
import com.example.data.model.TikTokMediaMetadata
import com.example.ui.components.GlassActionChip
import com.example.ui.components.MatrixDownloadHud
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.Media3PreviewPlayer
import com.example.ui.components.PrismPrimaryButton
import com.example.ui.components.RingVisualState
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.YodaTheme
import com.example.ui.viewmodel.AnalysisUiState
import com.example.ui.viewmodel.DownloaderUiState
import com.example.util.Formatters
import com.example.util.openInSystemPlayer
import com.example.util.shareMediaUri

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DownloadSheetDialog(
  uiState: DownloaderUiState,
  enhanced4kAuto: Boolean,
  onToggleEnhanced4kAuto: (Boolean) -> Unit,
  onDismiss: () -> Unit,
  onRetryAnalyze: () -> Unit,
  onOpenExternalUrl: (String) -> Unit,
  onToggleWatermarkFree: () -> Unit,
  onSelectFormat: (DownloadFormat) -> Unit,
  onTogglePreviewPlayer: (Boolean) -> Unit,
  onStartDownload: (String?) -> Unit,
  onDownloadAllImages: () -> Unit,
  onAddToQueue: () -> Unit,
  onCancelDownload: () -> Unit,
  onRetryDownload: () -> Unit,
  onResetDownload: () -> Unit,
  onPlayBuiltIn: (mediaUri: String, title: String, format: DownloadFormat, coverUrl: String?) -> Unit,
  onPlaySavedDuplicate: (DownloadRecordEntity) -> Unit,
  onShowMessage: (String) -> Unit,
) {
  if (uiState.analysisState is AnalysisUiState.Idle) return

  val tokens = YodaTheme.glass
  val context = LocalContext.current

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    GlassCard(
      frostedModal = true,
      cornerRadius = 22.dp,
      contentPadding = PaddingValues(18.dp),
      modifier = Modifier.fillMaxWidth(0.94f).widthIn(max = 560.dp),
    ) {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Save Media",
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary,
            fontWeight = FontWeight.Bold,
          )
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_download_sheet")) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Close download sheet",
              tint = tokens.textPrimary,
            )
          }
        }

        AnimatedContent(
          targetState = uiState.analysisState,
          transitionSpec = { fadeIn().togetherWith(fadeOut()) },
          label = "download_sheet_stage",
        ) { stage ->
          when (stage) {
            AnalysisUiState.Idle -> Unit

            AnalysisUiState.Loading -> {
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                CircularProgressIndicator(
                  color = tokens.accentPrimary,
                  strokeWidth = 3.dp,
                  modifier = Modifier.size(28.dp),
                )
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                  text = "Fetching TikTok HD & audio…",
                  style = MaterialTheme.typography.titleMedium,
                  color = tokens.textPrimary,
                )
              }
            }

            is AnalysisUiState.Error -> {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = "Error",
                    tint = ErrorCrimson,
                    modifier = Modifier.size(24.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Stream Unavailable",
                    style = MaterialTheme.typography.titleMedium,
                    color = ErrorCrimson,
                  )
                }
                Text(
                  text = stage.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = tokens.textSecondary,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  GlassActionChip(
                    text = stringResource(R.string.btn_retry),
                    onClick = onRetryAnalyze,
                    modifier = Modifier.weight(0.9f),
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(16.dp),
                      )
                    },
                  )
                  if (stage.sourceUrl.startsWith("http")) {
                    PrismPrimaryButton(
                      text = "Open TikTok",
                      onClick = { onOpenExternalUrl(stage.sourceUrl) },
                      modifier = Modifier.weight(1.45f),
                      leadingIcon = {
                        Icon(
                          imageVector = Icons.Rounded.Public,
                          contentDescription = null,
                          tint = Color.White,
                          modifier = Modifier.size(18.dp),
                        )
                      },
                    )
                  }
                }
              }
            }

            is AnalysisUiState.Ready -> {
              val metadata = stage.metadata
              if (uiState.downloadState !is DownloadStreamState.Idle) {
                ActiveDownloadSection(
                  downloadState = uiState.downloadState,
                  onCancel = onCancelDownload,
                  onRetry = onRetryDownload,
                  onDone = {
                    onResetDownload()
                    onDismiss()
                  },
                  onPlayBuiltIn = { uri, fmt ->
                    onResetDownload()
                    onDismiss()
                    onPlayBuiltIn(uri, metadata.title, fmt, metadata.coverUrl)
                  },
                  onOpenMedia = { uri -> openInSystemPlayer(context, uri, onShowMessage) },
                  onShareMedia = { uri, mime -> shareMediaUri(context, uri, mime, onShowMessage) },
                )
              } else {
                ReadyMediaSelection(
                  metadata = metadata,
                  duplicateRecord = uiState.duplicateRecord,
                  onPlaySavedDuplicate = onPlaySavedDuplicate,
                  preferWatermarkFree = uiState.preferWatermarkFree,
                  enhanced4kAuto = enhanced4kAuto,
                  onToggleEnhanced4kAuto = onToggleEnhanced4kAuto,
                  selectedFormat = uiState.selectedFormat,
                  isPreviewPlaying = uiState.isPreviewPlaying,
                  onToggleWatermarkFree = onToggleWatermarkFree,
                  onSelectFormat = onSelectFormat,
                  onTogglePreviewPlayer = onTogglePreviewPlayer,
                  onStartDownload = onStartDownload,
                  onDownloadAllImages = onDownloadAllImages,
                  onAddToQueue = onAddToQueue,
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadyMediaSelection(
  metadata: TikTokMediaMetadata,
  duplicateRecord: DownloadRecordEntity?,
  onPlaySavedDuplicate: (DownloadRecordEntity) -> Unit,
  preferWatermarkFree: Boolean,
  enhanced4kAuto: Boolean,
  onToggleEnhanced4kAuto: (Boolean) -> Unit,
  selectedFormat: DownloadFormat,
  isPreviewPlaying: Boolean,
  onToggleWatermarkFree: () -> Unit,
  onSelectFormat: (DownloadFormat) -> Unit,
  onTogglePreviewPlayer: (Boolean) -> Unit,
  onStartDownload: (String?) -> Unit,
  onDownloadAllImages: () -> Unit,
  onAddToQueue: () -> Unit,
) {
  val tokens = YodaTheme.glass
  val allOptions = metadata.resolvedStreamOptions(preferWatermarkFree)
  val videoOptions = allOptions.filter { !it.format.isAudio && !it.format.isImage }
  val imageOptions = allOptions.filter { it.format.isImage }
  val audioOptions = allOptions.filter { it.format.isAudio }

  var mediaTab by remember(metadata.videoId, selectedFormat) {
    mutableStateOf(
      when {
        selectedFormat.isImage || (metadata.isPhotoPost && videoOptions.isEmpty()) -> 1
        selectedFormat.isAudio -> 2
        else -> 0
      }
    )
  }

  val photoList = remember(metadata.imageUrls, metadata.primaryHdImageUrl) {
    metadata.imageUrls.ifEmpty { listOfNotNull(metadata.primaryHdImageUrl) }
  }
  val pagerState = rememberPagerState(pageCount = { photoList.size.coerceAtLeast(1) })
  val currentImageUrl = photoList.getOrNull(pagerState.currentPage) ?: metadata.primaryHdImageUrl

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Auto-detected duplicate alert
    duplicateRecord?.let { existing ->
      val fmt = DownloadFormat.entries.firstOrNull { it.name == existing.format } ?: DownloadFormat.MP4_HD
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF062512).copy(alpha = if (tokens.isDark) 0.92f else 0.14f))
            .border(1.dp, Color(0xFF00E676).copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("sheet_duplicate_alert"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = "Already downloaded",
          tint = if (tokens.isDark) Color(0xFF00FF41) else Color(0xFF008F39),
          modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Already Downloaded",
            style = MaterialTheme.typography.labelLarge,
            color = if (tokens.isDark) Color(0xFF00FF41) else Color(0xFF007A30),
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${fmt.shortTag} · ${Formatters.formatBytes(existing.fileSizeBytes)}",
            style = MaterialTheme.typography.labelSmall,
            color = if (tokens.isDark) Color(0xFFB9F6CA) else tokens.textSecondary,
          )
        }
        GlassActionChip(
          text = "Play",
          accentColor = Color(0xFF00E676),
          onClick = { onPlaySavedDuplicate(existing) },
        )
      }
    }

    // Large Thumbnail / Swipeable HD Image Carousel / Inline Preview Player
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .aspectRatio(if (metadata.isPhotoPost) 4f / 5f else 16f / 9f)
          .clip(RoundedCornerShape(18.dp))
          .background(tokens.bgTop),
      contentAlignment = Alignment.Center,
    ) {
      val streamUrl = metadata.previewStreamUrl
      if (isPreviewPlaying && !streamUrl.isNullOrBlank() && !metadata.isPhotoPost) {
        Media3PreviewPlayer(
          mediaUrl = streamUrl,
          userAgent = metadata.userAgentFor(streamUrl),
          httpHeaders = metadata.streamHeaders,
          onCancel = { onTogglePreviewPlayer(false) },
          modifier = Modifier.fillMaxSize(),
        )
      } else if (mediaTab == 1 && photoList.isNotEmpty()) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
          AsyncImage(
            model = photoList[page],
            contentDescription = metadata.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
        GlassBadge(
          text = if (enhanced4kAuto) "4K Auto IMG" else "HD Original",
          accentColor = tokens.accentPrimary,
          modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
        )
        if (photoList.size > 1) {
          GlassBadge(
            text = "${pagerState.currentPage + 1}/${photoList.size}",
            accentColor = Color.White,
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
          )
        }
      } else {
        AsyncImage(
          model = metadata.coverUrl,
          contentDescription = metadata.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  listOf(Color.Black.copy(alpha = 0.12f), Color.Black.copy(alpha = 0.55f))
                )
              )
        )
        if (!streamUrl.isNullOrBlank() && !metadata.isPhotoPost) {
          Box(
            modifier =
              Modifier.size(56.dp)
                .clip(CircleShape)
                .background(tokens.brandGradientBrush)
                .clickable { onTogglePreviewPlayer(true) }
                .testTag("sheet_play_preview"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = "Preview video",
              tint = Color.White,
              modifier = Modifier.size(30.dp),
            )
          }
        }
        GlassBadge(
          text = metadata.originalResolutionLabel.ifBlank { "TikTok" },
          accentColor = tokens.accentPrimary,
          modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
        )
        if (metadata.durationSeconds > 0 && !metadata.isPhotoPost) {
          GlassBadge(
            text = Formatters.formatDuration(metadata.durationSeconds),
            accentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
          )
        }
      }
    }

    // Clean short title & info
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = Formatters.cleanMediaTitle(metadata.title, "TikTok Media"),
        style = MaterialTheme.typography.titleMedium,
        color = tokens.textPrimary,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      val estSize = metadata.estimatedSizeFor(selectedFormat)
      val sizeInfo = if (estSize > 0L) " · ${Formatters.formatBytes(estSize)}" else ""
      Text(
        text = "${metadata.authorName} · ${selectedFormat.shortTag}$sizeInfo",
        style = MaterialTheme.typography.bodySmall,
        color = tokens.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    // Enhanced 4K Auto Mode + Watermark-free quick toggles
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      GlassActionChip(
        text = if (enhanced4kAuto) "4K Auto ON" else "4K Auto OFF",
        selected = enhanced4kAuto,
        accentColor = tokens.accentPrimary,
        onClick = { onToggleEnhanced4kAuto(!enhanced4kAuto) },
        modifier = Modifier.weight(1f).testTag("sheet_4k_auto_toggle"),
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.HighQuality,
            contentDescription = null,
            tint = if (enhanced4kAuto) tokens.accentPrimary else tokens.textSecondary,
            modifier = Modifier.size(16.dp),
          )
        },
      )
      if (metadata.platform == MediaPlatform.TIKTOK && mediaTab == 0 && !metadata.isPhotoPost) {
        GlassActionChip(
          text = if (preferWatermarkFree) "No WM" else "With WM",
          selected = preferWatermarkFree,
          accentColor = tokens.accentSecondary,
          onClick = onToggleWatermarkFree,
          modifier = Modifier.weight(1f).testTag("sheet_wm_toggle"),
        )
      }
    }

    // Media Type Tabs: Video | Image | Audio
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      if (videoOptions.isNotEmpty()) {
        GlassActionChip(
          text = "Video",
          selected = mediaTab == 0,
          accentColor = tokens.accentPrimary,
          onClick = {
            mediaTab = 0
            videoOptions.firstOrNull()?.let { onSelectFormat(it.format) }
          },
          modifier = Modifier.weight(1f).testTag("tab_video_formats"),
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Videocam,
              contentDescription = null,
              tint = if (mediaTab == 0) tokens.accentPrimary else tokens.textSecondary,
              modifier = Modifier.size(16.dp),
            )
          },
        )
      }
      if (imageOptions.isNotEmpty() || photoList.isNotEmpty()) {
        GlassActionChip(
          text = if (photoList.size > 1) "Image (${photoList.size})" else "Image",
          selected = mediaTab == 1,
          accentColor = tokens.accentTertiary,
          onClick = {
            mediaTab = 1
            onSelectFormat(DownloadFormat.IMAGE_HD_ORIGINAL)
          },
          modifier = Modifier.weight(1f).testTag("tab_image_formats"),
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Image,
              contentDescription = null,
              tint = if (mediaTab == 1) tokens.accentTertiary else tokens.textSecondary,
              modifier = Modifier.size(16.dp),
            )
          },
        )
      }
      GlassActionChip(
        text = "Audio",
        selected = mediaTab == 2,
        accentColor = tokens.accentSecondary,
        onClick = {
          mediaTab = 2
          audioOptions.firstOrNull()?.let { onSelectFormat(it.format) }
        },
        modifier = Modifier.weight(1f).testTag("tab_audio_formats"),
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = if (mediaTab == 2) tokens.accentSecondary else tokens.textSecondary,
            modifier = Modifier.size(16.dp),
          )
        },
      )
    }

    // Format Option Chips
    when (mediaTab) {
      0 -> {
        val displayTiers =
          listOf(
            DownloadFormat.MP4_SD,
            DownloadFormat.MP4_480P,
            DownloadFormat.MP4_HD,
            DownloadFormat.MP4_1080P,
            DownloadFormat.MP4_2K,
            DownloadFormat.MP4_4K,
          )
        val extraWatermark = videoOptions.filter { it.format == DownloadFormat.MP4_WATERMARK }
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          displayTiers.forEach { tier ->
            val matched = videoOptions.firstOrNull { it.format == tier }
            val isAvailable = matched != null
            val sizeLabel =
              if (matched != null && matched.sizeBytes > 0L)
                "${tier.shortTag} · ${Formatters.formatBytes(matched.sizeBytes)}"
              else tier.shortTag
            ResolutionOptionPill(
              label = sizeLabel,
              available = isAvailable,
              selected = selectedFormat == tier,
              onClick = { if (isAvailable) onSelectFormat(tier) },
            )
          }
          extraWatermark.forEach { wmOpt ->
            ResolutionOptionPill(
              label = wmOpt.format.shortTag,
              available = true,
              selected = selectedFormat == wmOpt.format,
              onClick = { onSelectFormat(wmOpt.format) },
            )
          }
        }
      }
      1 -> {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ResolutionOptionPill(
            label = if (enhanced4kAuto) "4K Auto IMG" else "HD Original",
            available = currentImageUrl != null,
            selected = selectedFormat == DownloadFormat.IMAGE_HD_ORIGINAL,
            onClick = { onSelectFormat(DownloadFormat.IMAGE_HD_ORIGINAL) },
          )
        }
      }
      else -> {
        if (audioOptions.isEmpty()) {
          Text(
            text = "Audio track unavailable for this link.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textMuted,
          )
        } else {
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            audioOptions.forEach { opt ->
              val label =
                if (opt.sizeBytes > 0L) "${opt.format.shortTag} · ${Formatters.formatBytes(opt.sizeBytes)}"
                else opt.format.shortTag
              ResolutionOptionPill(
                label = label,
                available = true,
                selected = selectedFormat == opt.format,
                onClick = { onSelectFormat(opt.format) },
              )
            }
          }
        }
      }
    }

    // Download CTA Row
    if (mediaTab == 1 && photoList.size > 1) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        GlassActionChip(
          text = "Save #${pagerState.currentPage + 1}",
          onClick = { onStartDownload(currentImageUrl) },
          accentColor = tokens.accentPrimary,
          modifier = Modifier.weight(1f).testTag("sheet_download_single_image"),
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Image,
              contentDescription = null,
              tint = tokens.accentPrimary,
              modifier = Modifier.size(16.dp),
            )
          },
        )
        PrismPrimaryButton(
          text = "Save All (${photoList.size})",
          onClick = onDownloadAllImages,
          pulse = true,
          modifier = Modifier.weight(1.3f).testTag("sheet_download_all_images"),
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Collections,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          },
        )
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val downloadLabel =
          if (mediaTab == 1) {
            if (enhanced4kAuto) "Save 4K IMG" else "Save HD IMG"
          } else {
            "Save ${selectedFormat.shortTag}"
          }
        PrismPrimaryButton(
          text = downloadLabel,
          onClick = { onStartDownload(if (mediaTab == 1) currentImageUrl else null) },
          pulse = true,
          enabled =
            if (mediaTab == 1) !currentImageUrl.isNullOrBlank()
            else metadata.urlFor(selectedFormat) != null,
          modifier = Modifier.weight(1f).testTag("sheet_download_button"),
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.ArrowDownward,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          },
        )

        if (!selectedFormat.isImage) {
          GlassActionChip(
            text = "Queue",
            onClick = onAddToQueue,
            accentColor = tokens.accentSecondary,
            modifier = Modifier.testTag("sheet_queue_button"),
            leadingIcon = {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                contentDescription = "Add to download queue",
                tint = tokens.accentSecondary,
                modifier = Modifier.size(18.dp),
              )
            },
          )
        }
      }
    }
  }
}

@Composable
private fun ResolutionOptionPill(
  label: String,
  available: Boolean,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val tokens = YodaTheme.glass
  val shape = RoundedCornerShape(14.dp)
  val bg =
    when {
      selected -> tokens.brandGradientBrush
      available -> Brush.linearGradient(listOf(tokens.glassElevated, tokens.glassTop))
      else -> Brush.linearGradient(listOf(tokens.glassBottom, tokens.glassBottom))
    }
  val borderColor =
    when {
      selected -> Color.White.copy(alpha = 0.55f)
      available -> tokens.borderHighlight
      else -> tokens.borderSubtle.copy(alpha = 0.35f)
    }

  Box(
    modifier =
      Modifier.clip(shape)
        .background(bg)
        .border(0.9.dp, borderColor, shape)
        .clickable(enabled = available, onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color =
        when {
          selected -> Color.White
          available -> tokens.textPrimary
          else -> tokens.textMuted.copy(alpha = 0.55f)
        },
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
    )
  }
}

@Composable
private fun ActiveDownloadSection(
  downloadState: DownloadStreamState,
  onCancel: () -> Unit,
  onRetry: () -> Unit,
  onDone: () -> Unit,
  onPlayBuiltIn: (String, DownloadFormat) -> Unit,
  onOpenMedia: (String) -> Unit,
  onShareMedia: (String, String) -> Unit,
) {
  val tokens = YodaTheme.glass
  val ringState =
    when (downloadState) {
      is DownloadStreamState.Downloading -> RingVisualState.DOWNLOADING
      is DownloadStreamState.Saving -> RingVisualState.SAVING
      is DownloadStreamState.Completed -> RingVisualState.SUCCESS
      is DownloadStreamState.Failed -> RingVisualState.ERROR
      DownloadStreamState.Idle -> return
    }

  val progress =
    when (downloadState) {
      is DownloadStreamState.Downloading -> downloadState.progress
      is DownloadStreamState.Saving,
      is DownloadStreamState.Completed -> 1f
      is DownloadStreamState.Failed -> 0.25f
      DownloadStreamState.Idle -> 0f
    }

  val percentage = (progress * 100).toInt().coerceIn(0, 100)
  val speedLabel =
    when (downloadState) {
      is DownloadStreamState.Downloading -> Formatters.formatSpeed(downloadState.speedBytesPerSec)
      is DownloadStreamState.Saving -> "Saving…"
      else -> ""
    }

  val sizeLabel =
    when (downloadState) {
      is DownloadStreamState.Downloading -> {
        val dl = Formatters.formatBytes(downloadState.downloadedBytes)
        val tot =
          if (downloadState.totalBytes > 0L) Formatters.formatBytes(downloadState.totalBytes)
          else "…"
        "$dl / $tot"
      }
      is DownloadStreamState.Saving -> "Writing to storage…"
      is DownloadStreamState.Completed ->
        "${downloadState.fileName} · ${Formatters.formatBytes(downloadState.fileSizeBytes)}"
      is DownloadStreamState.Failed -> downloadState.message
      DownloadStreamState.Idle -> ""
    }

  val statusMessage =
    when (downloadState) {
      is DownloadStreamState.Downloading -> "Downloading ${downloadState.format.shortTag}"
      is DownloadStreamState.Saving -> "Saving File"
      is DownloadStreamState.Completed -> "Download Complete"
      is DownloadStreamState.Failed -> "Download Failed"
      DownloadStreamState.Idle -> ""
    }

  val etaLabel =
    when (downloadState) {
      is DownloadStreamState.Downloading -> {
        val remaining = (downloadState.totalBytes - downloadState.downloadedBytes).coerceAtLeast(0L)
        if (downloadState.totalBytes > 0L && downloadState.speedBytesPerSec > 0L) {
          val secs = (remaining / downloadState.speedBytesPerSec).coerceAtLeast(1L)
          Formatters.formatDuration(secs.toInt())
        } else ""
      }
      else -> ""
    }

  val threadsUsed =
    when (downloadState) {
      is DownloadStreamState.Downloading -> downloadState.threadsUsed
      else -> 1
    }

  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    MatrixDownloadHud(
      progress = progress,
      percentage = percentage,
      speedLabel = speedLabel,
      sizeLabel = sizeLabel,
      etaLabel = etaLabel,
      threadsUsed = threadsUsed,
      state = ringState,
      statusMessage = statusMessage,
    )

    when (downloadState) {
      is DownloadStreamState.Downloading -> {
        GlassActionChip(
          text = stringResource(R.string.btn_cancel),
          onClick = onCancel,
          accentColor = ErrorCrimson,
        )
      }
      is DownloadStreamState.Completed -> {
        PrismPrimaryButton(
          text = if (downloadState.format.isImage) "View HD" else "Play Now",
          onClick = { onPlayBuiltIn(downloadState.mediaUri, downloadState.format) },
          modifier = Modifier.fillMaxWidth().testTag("sheet_play_builtin_button"),
          leadingIcon = {
            Icon(
              imageVector =
                when {
                  downloadState.format.isImage -> Icons.Rounded.Image
                  downloadState.format.isAudio -> Icons.Rounded.MusicNote
                  else -> Icons.Rounded.PlayArrow
                },
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          },
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          GlassActionChip(
            text = "External",
            onClick = { onOpenMedia(downloadState.mediaUri) },
            modifier = Modifier.weight(1f),
            leadingIcon = {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = tokens.textPrimary,
                modifier = Modifier.size(16.dp),
              )
            },
          )
          GlassActionChip(
            text = stringResource(R.string.btn_share),
            onClick = { onShareMedia(downloadState.mediaUri, downloadState.format.mimeType) },
            modifier = Modifier.weight(1f),
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = null,
                tint = tokens.textPrimary,
                modifier = Modifier.size(16.dp),
              )
            },
          )
        }
        GlassActionChip(
          text = stringResource(R.string.btn_done),
          onClick = onDone,
          modifier = Modifier.fillMaxWidth(),
        )
      }
      is DownloadStreamState.Failed -> {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          GlassActionChip(text = stringResource(R.string.btn_retry), onClick = onRetry)
          GlassActionChip(text = "Close", onClick = onDone)
        }
      }
      else -> Unit
    }
  }
}
