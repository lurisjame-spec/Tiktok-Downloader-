package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DownloadFormat
import com.example.data.model.DownloadStreamState
import com.example.data.model.TikTokMediaMetadata
import com.example.ui.components.AnimatedDownloadRing
import com.example.ui.components.GlassActionChip
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.Media3PreviewPlayer
import com.example.ui.components.PrismPrimaryButton
import com.example.ui.components.RingVisualState
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AnalysisUiState
import com.example.ui.viewmodel.DownloaderUiState
import com.example.util.Formatters

@Composable
fun DownloaderScreen(
  uiState: DownloaderUiState,
  onUrlChanged: (String) -> Unit,
  onClearUrl: () -> Unit,
  onAnalyzeClick: () -> Unit,
  onOneClickDownload: () -> Unit,
  onToggleWatermarkFree: () -> Unit,
  onSelectFormat: (DownloadFormat) -> Unit,
  onTogglePreviewPlayer: (Boolean) -> Unit,
  onStartDownload: () -> Unit,
  onCancelDownload: () -> Unit,
  onRetryDownload: () -> Unit,
  onResetDownload: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val keyboard = LocalSoftwareKeyboardController.current
  val scrollState = rememberScrollState()

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.widthIn(max = 580.dp)
          .fillMaxWidth()
          .verticalScroll(scrollState)
          .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Minimal iOS-style Large Title
      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.displayLarge,
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
      )

      // Clean iPhone Frosted Input Card
      GlassCard(elevated = true, cornerRadius = 28.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          OutlinedTextField(
            value = uiState.urlInput,
            onValueChange = onUrlChanged,
            modifier = Modifier.fillMaxWidth().testTag("tiktok_url_input"),
            placeholder = {
              Text(
                text = stringResource(R.string.paste_hint),
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.White.copy(alpha = 0.35f),
                unfocusedBorderColor = GlassBorderSubtle,
                focusedContainerColor = Color.White.copy(alpha = 0.08f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = Color.White,
              ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions =
              KeyboardActions(
                onSearch = {
                  keyboard?.hide()
                  onAnalyzeClick()
                }
              ),
            trailingIcon = {
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (uiState.urlInput.isNotBlank()) {
                  IconButton(
                    onClick = onClearUrl,
                    modifier = Modifier.testTag("clear_url_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = stringResource(R.string.btn_clear),
                      tint = TextSecondary,
                    )
                  }
                }
                IconButton(
                  onClick = {
                    val clipboard =
                      context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clipText =
                      clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                    if (!clipText.isNullOrBlank()) {
                      onUrlChanged(clipText)
                    } else {
                      onShowMessage("Clipboard is empty.")
                    }
                  },
                  modifier = Modifier.testTag("paste_url_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = stringResource(R.string.btn_paste),
                    tint = Color.White,
                  )
                }
              }
            },
          )

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .clickable { onToggleWatermarkFree() }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "No Watermark HD",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Switch(
              checked = uiState.preferWatermarkFree,
              onCheckedChange = { onToggleWatermarkFree() },
              modifier = Modifier.testTag("watermark_toggle"),
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = SuccessEmerald,
                  uncheckedThumbColor = TextSecondary,
                  uncheckedTrackColor = Color.White.copy(alpha = 0.16f),
                ),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            GlassActionChip(
              text = stringResource(R.string.btn_fetch_preview),
              onClick = {
                keyboard?.hide()
                onAnalyzeClick()
              },
              selected = uiState.analysisState is AnalysisUiState.Ready,
              modifier = Modifier.weight(0.9f).testTag("analyze_button"),
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.PlayArrow,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
              },
            )

            PrismPrimaryButton(
              text = stringResource(R.string.btn_one_click_hd),
              onClick = {
                keyboard?.hide()
                onOneClickDownload()
              },
              enabled =
                uiState.downloadState !is DownloadStreamState.Downloading &&
                  uiState.downloadState !is DownloadStreamState.Saving,
              modifier = Modifier.weight(1.1f).testTag("one_click_download_button"),
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.ArrowDownward,
                  contentDescription = null,
                  tint = ObsidianBg,
                  modifier = Modifier.size(18.dp),
                )
              },
            )
          }
        }
      }

      // Download Progress Ring Card
      AnimatedVisibility(
        visible = uiState.downloadState !is DownloadStreamState.Idle,
        enter = fadeIn() + expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
        exit = fadeOut() + shrinkVertically(),
      ) {
        DownloadProgressGlassCard(
          downloadState = uiState.downloadState,
          onCancel = onCancelDownload,
          onRetry = onRetryDownload,
          onDone = onResetDownload,
          onOpenMedia = { uri -> openInSystemPlayer(context, uri, onShowMessage) },
          onShareMedia = { uri, mime -> shareMediaUri(context, uri, mime, onShowMessage) },
        )
      }

      // Analysis & Preview Stage
      AnimatedContent(
        targetState = uiState.analysisState,
        transitionSpec = { fadeIn().togetherWith(fadeOut()) },
        label = "ios_analysis_stage",
      ) { stage ->
        when (stage) {
          AnalysisUiState.Idle -> {
            EmptyDownloaderCard()
          }

          AnalysisUiState.Loading -> {
            GlassCard {
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                CircularProgressIndicator(
                  color = Color.White,
                  strokeWidth = 2.5.dp,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = "Fetching video…",
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                )
              }
            }
          }

          is AnalysisUiState.Error -> {
            GlassCard(borderColors = listOf(ErrorCrimson.copy(alpha = 0.6f), GlassBorderSubtle)) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = "Error",
                    tint = ErrorCrimson,
                    modifier = Modifier.size(22.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Could Not Load Link",
                    style = MaterialTheme.typography.titleMedium,
                    color = ErrorCrimson,
                  )
                }
                Text(
                  text = stage.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
                GlassActionChip(
                  text = stringResource(R.string.btn_retry),
                  onClick = onAnalyzeClick,
                  modifier = Modifier.testTag("retry_analyze_button"),
                )
              }
            }
          }

          is AnalysisUiState.Ready -> {
            MediaPreviewGlassCard(
              metadata = stage.metadata,
              preferWatermarkFree = uiState.preferWatermarkFree,
              selectedFormat = uiState.selectedFormat,
              isPreviewPlaying = uiState.isPreviewPlaying,
              isDownloadBusy =
                uiState.downloadState is DownloadStreamState.Downloading ||
                  uiState.downloadState is DownloadStreamState.Saving,
              onSelectFormat = onSelectFormat,
              onTogglePreviewPlayer = onTogglePreviewPlayer,
              onStartDownload = onStartDownload,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(84.dp))
    }
  }
}

@Composable
private fun EmptyDownloaderCard() {
  GlassCard(contentPadding = PaddingValues(28.dp)) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(56.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(0.75.dp, Color.White.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.ArrowDownward,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(26.dp),
        )
      }
      Text(
        text = "Ready to Save",
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
      )
      Text(
        text = "Paste any TikTok link above or share directly from TikTok to preview and save in HD.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MediaPreviewGlassCard(
  metadata: TikTokMediaMetadata,
  preferWatermarkFree: Boolean,
  selectedFormat: DownloadFormat,
  isPreviewPlaying: Boolean,
  isDownloadBusy: Boolean,
  onSelectFormat: (DownloadFormat) -> Unit,
  onTogglePreviewPlayer: (Boolean) -> Unit,
  onStartDownload: () -> Unit,
) {
  val availableFormats = metadata.availableFormats(preferWatermarkFree)

  GlassCard(elevated = true, cornerRadius = 28.dp) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        ) {
          AsyncImage(
            model = metadata.authorAvatarUrl,
            contentDescription = "Creator avatar",
            contentScale = ContentScale.Crop,
            modifier =
              Modifier.size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f)),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = metadata.authorName,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (metadata.authorHandle.isNotBlank()) {
              Text(
                text = metadata.authorHandle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
          }
        }

        if (metadata.hdVideoUrl != null) {
          GlassBadge(text = stringResource(R.string.hd_badge), accentColor = PrismCyan)
        }
      }

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianBg),
        contentAlignment = Alignment.Center,
      ) {
        val streamUrl = metadata.previewStreamUrl
        if (isPreviewPlaying && !streamUrl.isNullOrBlank()) {
          Media3PreviewPlayer(mediaUrl = streamUrl, modifier = Modifier.fillMaxSize())
        } else {
          AsyncImage(
            model = metadata.coverUrl,
            contentDescription = "Video preview thumbnail",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.45f))
                  )
                )
          )

          if (!streamUrl.isNullOrBlank()) {
            Box(
              modifier =
                Modifier.size(58.dp)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.24f))
                  .border(0.85.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                  .clickable { onTogglePreviewPlayer(true) }
                  .testTag("play_preview_button"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Play video preview",
                tint = Color.White,
                modifier = Modifier.size(30.dp),
              )
            }
          }

          if (metadata.durationSeconds > 0) {
            GlassBadge(
              text = Formatters.formatDuration(metadata.durationSeconds),
              modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
            )
          }
        }
      }

      Text(
        text = metadata.title,
        style = MaterialTheme.typography.bodyLarge,
        color = TextPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        availableFormats.forEach { format ->
          val sizeEst = metadata.estimatedSizeFor(format)
          val label =
            if (sizeEst > 0L) "${format.shortTag} · ${Formatters.formatBytes(sizeEst)}"
            else format.shortTag
          GlassActionChip(
            text = label,
            selected = selectedFormat == format,
            onClick = { onSelectFormat(format) },
            modifier = Modifier.testTag("format_chip_${format.name}"),
            leadingIcon = {
              Icon(
                imageVector =
                  if (format.isAudio) Icons.Rounded.MusicNote else Icons.Rounded.Videocam,
                contentDescription = null,
                tint = if (selectedFormat == format) Color.White else TextSecondary,
                modifier = Modifier.size(16.dp),
              )
            },
          )
        }
      }

      PrismPrimaryButton(
        text =
          if (selectedFormat.isAudio) stringResource(R.string.btn_download_mp3)
          else "Save ${selectedFormat.shortTag}",
        onClick = onStartDownload,
        enabled = !isDownloadBusy,
        modifier = Modifier.fillMaxWidth().testTag("start_download_button"),
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.Download,
            contentDescription = null,
            tint = ObsidianBg,
            modifier = Modifier.size(18.dp),
          )
        },
      )
    }
  }
}

@Composable
private fun DownloadProgressGlassCard(
  downloadState: DownloadStreamState,
  onCancel: () -> Unit,
  onRetry: () -> Unit,
  onDone: () -> Unit,
  onOpenMedia: (String) -> Unit,
  onShareMedia: (String, String) -> Unit,
) {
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
      is DownloadStreamState.Downloading -> {
        val base = Formatters.formatSpeed(downloadState.speedBytesPerSec)
        if (downloadState.threadsUsed > 1) "${downloadState.threadsUsed}x · $base" else base
      }
      is DownloadStreamState.Saving -> "Saving…"
      else -> ""
    }

  val sizeLabel =
    when (downloadState) {
      is DownloadStreamState.Downloading -> {
        val dl = Formatters.formatBytes(downloadState.downloadedBytes)
        val total =
          if (downloadState.totalBytes > 0L) Formatters.formatBytes(downloadState.totalBytes)
          else "…"
        "$dl / $total"
      }
      is DownloadStreamState.Saving -> "Adding to Photos…"
      is DownloadStreamState.Completed ->
        "${downloadState.fileName} · ${Formatters.formatBytes(downloadState.fileSizeBytes)}"
      is DownloadStreamState.Failed -> downloadState.message
      DownloadStreamState.Idle -> ""
    }

  val statusMessage =
    when (downloadState) {
      is DownloadStreamState.Downloading -> "Downloading ${downloadState.format.shortTag}"
      is DownloadStreamState.Saving -> "Saving"
      is DownloadStreamState.Completed -> "Saved to Gallery"
      is DownloadStreamState.Failed -> "Download Failed"
      DownloadStreamState.Idle -> ""
    }

  GlassCard(elevated = true, cornerRadius = 28.dp) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      AnimatedDownloadRing(
        progress = progress,
        percentage = percentage,
        speedLabel = speedLabel,
        sizeLabel = sizeLabel,
        state = ringState,
        statusMessage = statusMessage,
      )

      when (downloadState) {
        is DownloadStreamState.Downloading -> {
          GlassActionChip(
            text = stringResource(R.string.btn_cancel),
            onClick = onCancel,
            modifier = Modifier.testTag("cancel_download_button"),
          )
        }

        is DownloadStreamState.Completed -> {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            GlassActionChip(
              text = stringResource(R.string.btn_open_gallery),
              onClick = { onOpenMedia(downloadState.mediaUri) },
              modifier = Modifier.weight(1f).testTag("open_gallery_button"),
              leadingIcon = {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(16.dp),
                )
              },
            )
            GlassActionChip(
              text = stringResource(R.string.btn_share),
              onClick = { onShareMedia(downloadState.mediaUri, downloadState.format.mimeType) },
              modifier = Modifier.weight(1f).testTag("share_downloaded_button"),
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.Share,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(16.dp),
                )
              },
            )
          }
          PrismPrimaryButton(
            text = stringResource(R.string.btn_done),
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().testTag("done_download_button"),
          )
        }

        is DownloadStreamState.Failed -> {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassActionChip(
              text = stringResource(R.string.btn_retry),
              onClick = onRetry,
              modifier = Modifier.testTag("retry_download_button"),
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(16.dp),
                )
              },
            )
            GlassActionChip(text = "Dismiss", onClick = onDone)
          }
        }

        DownloadStreamState.Idle,
        is DownloadStreamState.Saving -> Unit
      }
    }
  }
}

fun openInSystemPlayer(context: Context, mediaUriString: String, onError: (String) -> Unit) {
  try {
    val uri = Uri.parse(mediaUriString)
    val intent =
      Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, context.contentResolver.getType(uri) ?: "video/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(intent, "Open media with"))
  } catch (_: Exception) {
    onError("Saved in Movies/YodaSave or Music/YodaSave.")
  }
}

fun shareMediaUri(
  context: Context,
  mediaUriString: String,
  mimeType: String,
  onError: (String) -> Unit,
) {
  try {
    val uri = Uri.parse(mediaUriString)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(intent, "Share media"))
  } catch (_: Exception) {
    onError("Unable to open share sheet.")
  }
}
