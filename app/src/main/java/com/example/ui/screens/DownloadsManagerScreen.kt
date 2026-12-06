package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.download.QueueSettings
import com.example.data.local.DownloadRecordEntity
import com.example.data.local.DownloadTaskEntity
import com.example.data.model.DownloadFormat
import com.example.data.model.QueueMetrics
import com.example.data.model.QueueTaskStatus
import com.example.data.network.NetworkSnapshot
import com.example.ui.components.CircularTaskProgressRing
import com.example.ui.components.GlassActionChip
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.Media3PreviewPlayer
import com.example.ui.components.PrismPrimaryButton
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SnapOrange
import com.example.ui.theme.SnapPurple
import com.example.ui.theme.SnapRed
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.YodaTheme
import com.example.ui.viewmodel.HistoryFilter
import com.example.ui.viewmodel.QueueUiExtras
import com.example.util.Formatters
import com.example.util.openInSystemPlayer
import com.example.util.shareMediaUri

@Composable
fun DownloadsManagerScreen(
  tasks: List<DownloadTaskEntity>,
  metrics: QueueMetrics,
  settings: QueueSettings,
  networkState: NetworkSnapshot,
  extras: QueueUiExtras,
  historyItems: List<DownloadRecordEntity>,
  historyFilter: HistoryFilter,
  activePreviewMediaUri: String?,
  activePreviewTitle: String?,
  showBulkDialog: Boolean,
  onSetShowBulkDialog: (Boolean) -> Unit,
  onBulkTextChanged: (String) -> Unit,
  onSelectBulkFormat: (DownloadFormat) -> Unit,
  onToggleBulkWatermarkFree: () -> Unit,
  onImportBulkText: () -> Unit,
  onImportTxtUri: (Uri) -> Unit,
  onClearImportBanner: () -> Unit,
  onStartOrResumeAll: () -> Unit,
  onPauseAll: () -> Unit,
  onRetryAllFailed: () -> Unit,
  onClearFinishedTasks: () -> Unit,
  onPauseTask: (Long) -> Unit,
  onResumeTask: (Long) -> Unit,
  onRetryTask: (Long) -> Unit,
  onCancelTask: (Long) -> Unit,
  onSelectHistoryFilter: (HistoryFilter) -> Unit,
  onPlayHistoryItem: (DownloadRecordEntity) -> Unit,
  onClosePlayer: () -> Unit,
  onDeleteHistoryItem: (DownloadRecordEntity, Boolean) -> Unit,
  onClearHistory: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = YodaTheme.glass
  val context = LocalContext.current
  var showClearHistoryConfirm by remember { mutableStateOf(false) }

  val activeTasks =
    remember(tasks) { tasks.filter { it.statusEnum != QueueTaskStatus.COMPLETED } }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Top Title + Bulk Import CTA
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Download Manager",
              style = MaterialTheme.typography.headlineMedium,
              color = tokens.textPrimary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                "${metrics.activeCount} active · ${historyItems.size} completed · ${Formatters.formatSpeed(metrics.combinedSpeedBytesPerSec)}",
              style = MaterialTheme.typography.labelMedium,
              color = SnapOrange,
            )
          }

          GlassActionChip(
            text = "Bulk +",
            selected = true,
            accentColor = SnapPurple,
            onClick = { onSetShowBulkDialog(true) },
            modifier = Modifier.testTag("downloads_bulk_button"),
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.AddLink,
                contentDescription = "Bulk import links",
                tint = SnapPurple,
                modifier = Modifier.size(18.dp),
              )
            },
          )
        }
      }

      // Import Summary Banner
      extras.lastImportReport?.let { report ->
        item {
          GlassCard(
            cornerRadius = 20.dp,
            borderColors = listOf(SuccessEmerald.copy(alpha = 0.6f), tokens.borderSubtle),
            contentPadding = PaddingValues(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Queued ${report.addedCount} links",
                  style = MaterialTheme.typography.titleMedium,
                  color = SuccessEmerald,
                )
                Text(
                  text =
                    "${report.duplicateSkipped} duplicates · ${report.invalidSkipped} invalid skipped",
                  style = MaterialTheme.typography.bodyMedium,
                  color = tokens.textSecondary,
                )
              }
              IconButton(onClick = onClearImportBanner) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Dismiss report",
                  tint = tokens.textSecondary,
                )
              }
            }
          }
        }
      }

      // Active Downloads Control Card
      item {
        GlassCard(elevated = true, cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector =
                    if (networkState.isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                  contentDescription = null,
                  tint = if (networkState.isConnected) SuccessEmerald else ErrorCrimson,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text =
                    if (!networkState.isConnected) "Offline · Auto-resume ready"
                    else if (settings.wifiOnly && networkState.isMetered) "Waiting for Wi-Fi"
                    else
                      "${networkState.transport.label} · ${if (settings.autoOptimizeNetwork) networkState.recommendedParallelDownloads else settings.manualMaxConcurrency}x Parallel",
                  style = MaterialTheme.typography.labelMedium,
                  color = tokens.textSecondary,
                )
              }
              if (metrics.remainingCount > 0) {
                Text(
                  text = "${(metrics.overallProgress * 100).toInt()}%",
                  style = MaterialTheme.typography.labelLarge,
                  color = SnapOrange,
                  fontWeight = FontWeight.Bold,
                )
              }
            }

            if (activeTasks.isNotEmpty()) {
              LinearProgressIndicator(
                progress = { metrics.overallProgress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                color = SnapOrange,
                trackColor = tokens.trackColor,
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (metrics.isRunning) {
                  GlassActionChip(
                    text = "Pause All",
                    onClick = onPauseAll,
                    accentColor = WarningAmber,
                    modifier = Modifier.weight(1f).testTag("pause_all_button"),
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(18.dp),
                      )
                    },
                  )
                } else {
                  PrismPrimaryButton(
                    text = if (metrics.pausedCount > 0) "Resume All" else "Start Queue",
                    onClick = onStartOrResumeAll,
                    enabled = metrics.remainingCount > 0,
                    modifier = Modifier.weight(1f).testTag("start_queue_button"),
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                      )
                    },
                  )
                }

                if (metrics.failedCount > 0) {
                  GlassActionChip(
                    text = "Retry (${metrics.failedCount})",
                    onClick = onRetryAllFailed,
                    accentColor = SnapRed,
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = SnapRed,
                        modifier = Modifier.size(18.dp),
                      )
                    },
                  )
                }

                if (metrics.completedCount > 0) {
                  IconButton(onClick = onClearFinishedTasks, modifier = Modifier.size(48.dp)) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteSweep,
                      contentDescription = "Clear finished queue tasks",
                      tint = tokens.textSecondary,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Active Downloads Section Header
      item {
        Text(
          text = "Active Downloads (${activeTasks.size})",
          style = MaterialTheme.typography.titleLarge,
          color = tokens.textPrimary,
        )
      }

      if (activeTasks.isEmpty()) {
        item {
          GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "No active downloads right now. Paste a link on Home or tap Bulk +.",
              style = MaterialTheme.typography.bodyMedium,
              color = tokens.textSecondary,
            )
          }
        }
      } else {
        items(activeTasks, key = { "active_${it.id}" }) { task ->
          ActiveDownloadTaskCard(
            task = task,
            onPause = { onPauseTask(task.id) },
            onResume = { onResumeTask(task.id) },
            onRetry = { onRetryTask(task.id) },
            onCancel = { onCancelTask(task.id) },
          )
        }
      }

      // Completed Downloads History Section Header
      item {
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Completed Downloads (${historyItems.size})",
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary,
          )
          if (historyItems.isNotEmpty()) {
            IconButton(
              onClick = { showClearHistoryConfirm = true },
              modifier = Modifier.size(48.dp).testTag("clear_history_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteSweep,
                contentDescription = "Clear completed history",
                tint = tokens.textSecondary,
              )
            }
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          HistoryFilter.entries.forEach { filter ->
            GlassActionChip(
              text = filter.label,
              selected = historyFilter == filter,
              accentColor = SnapRed,
              onClick = { onSelectHistoryFilter(filter) },
              modifier = Modifier.testTag("history_filter_${filter.name}"),
            )
          }
        }
      }

      if (historyItems.isEmpty()) {
        item {
          GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(44.dp)
                    .clip(CircleShape)
                    .background(tokens.glassElevated),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.DownloadDone,
                  contentDescription = null,
                  tint = SnapOrange,
                )
              }
              Column {
                Text(
                  text = stringResource(R.string.empty_history_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = tokens.textPrimary,
                )
                Text(
                  text = stringResource(R.string.empty_history_subtitle),
                  style = MaterialTheme.typography.bodyMedium,
                  color = tokens.textSecondary,
                )
              }
            }
          }
        }
      } else {
        items(historyItems, key = { "done_${it.id}" }) { record ->
          CompletedDownloadCard(
            record = record,
            onPlay = { onPlayHistoryItem(record) },
            onOpen = { openInSystemPlayer(context, record.mediaUri, onShowMessage) },
            onShare = {
              val fmt =
                DownloadFormat.entries.firstOrNull { it.name == record.format }
                  ?: DownloadFormat.MP4_HD
              shareMediaUri(context, record.mediaUri, fmt.mimeType, onShowMessage)
            },
            onDelete = { onDeleteHistoryItem(record, false) },
          )
        }
      }
    }
  }

  if (showBulkDialog) {
    BulkImportDialog(
      extras = extras,
      onTextChanged = onBulkTextChanged,
      onSelectFormat = onSelectBulkFormat,
      onToggleWatermarkFree = onToggleBulkWatermarkFree,
      onImportText = {
        onImportBulkText()
        if (extras.bulkInputText.isNotBlank()) {
          onSetShowBulkDialog(false)
        }
      },
      onImportTxtUri = { uri ->
        onImportTxtUri(uri)
        onSetShowBulkDialog(false)
      },
      onDismiss = { onSetShowBulkDialog(false) },
    )
  }

  if (activePreviewMediaUri != null) {
    Dialog(
      onDismissRequest = onClosePlayer,
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      GlassCard(
        frostedModal = true,
        modifier = Modifier.fillMaxWidth(0.92f).widthIn(max = 560.dp),
        contentPadding = PaddingValues(14.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = activePreviewTitle ?: "Saved Media",
              style = MaterialTheme.typography.titleMedium,
              color = tokens.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            IconButton(onClick = onClosePlayer) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close player",
                tint = tokens.textPrimary,
              )
            }
          }
          Media3PreviewPlayer(
            mediaUrl = activePreviewMediaUri,
            modifier =
              Modifier.fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(18.dp)),
          )
        }
      }
    }
  }

  if (showClearHistoryConfirm) {
    AlertDialog(
      onDismissRequest = { showClearHistoryConfirm = false },
      containerColor = ObsidianSurface,
      title = { Text("Clear Completed History?", color = Color.White) },
      text = {
        Text(
          "Files already saved to your device remain untouched.",
          color = Color.White.copy(alpha = 0.75f),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showClearHistoryConfirm = false
            onClearHistory()
          }
        ) {
          Text("Clear", color = ErrorCrimson)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearHistoryConfirm = false }) {
          Text("Cancel", color = SnapOrange)
        }
      },
    )
  }
}

@Composable
private fun ActiveDownloadTaskCard(
  task: DownloadTaskEntity,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onRetry: () -> Unit,
  onCancel: () -> Unit,
) {
  val tokens = YodaTheme.glass
  val status = task.statusEnum
  val statusColor =
    when (status) {
      QueueTaskStatus.FAILED,
      QueueTaskStatus.CANCELLED -> ErrorCrimson
      QueueTaskStatus.PAUSED -> WarningAmber
      QueueTaskStatus.DOWNLOADING,
      QueueTaskStatus.SAVING,
      QueueTaskStatus.RESOLVING -> SnapOrange
      else -> SnapPurple
    }
  val pct = (task.progress * 100).toInt().coerceIn(0, 100)

  GlassCard(
    cornerRadius = 22.dp,
    contentPadding = PaddingValues(14.dp),
    modifier = Modifier.fillMaxWidth().testTag("active_task_${task.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      CircularTaskProgressRing(
        progress = task.progress,
        percentageText = "$pct%",
        accentColor = statusColor,
      )

      Spacer(modifier = Modifier.width(12.dp))

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = task.title,
          style = MaterialTheme.typography.titleMedium,
          color = tokens.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val telemetry =
          when (status) {
            QueueTaskStatus.DOWNLOADING ->
              "${Formatters.formatSpeed(task.speedBytesPerSec)} · ${Formatters.formatBytes(task.downloadedBytes)} / ${Formatters.formatBytes(task.totalBytes)}"
            QueueTaskStatus.PAUSED ->
              "Paused · ${Formatters.formatBytes(task.downloadedBytes)}"
            QueueTaskStatus.FAILED -> task.errorMessage ?: "Download failed"
            else -> "${status.label} · ${task.formatEnum.shortTag}"
          }
        Text(
          text = telemetry,
          style = MaterialTheme.typography.labelSmall,
          color = if (status == QueueTaskStatus.FAILED) ErrorCrimson else tokens.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        when (status) {
          QueueTaskStatus.QUEUED,
          QueueTaskStatus.RESOLVING,
          QueueTaskStatus.DOWNLOADING -> {
            IconButton(onClick = onPause, modifier = Modifier.size(48.dp)) {
              Icon(
                imageVector = Icons.Rounded.Pause,
                contentDescription = "Pause download",
                tint = WarningAmber,
              )
            }
          }
          QueueTaskStatus.PAUSED -> {
            IconButton(onClick = onResume, modifier = Modifier.size(48.dp)) {
              Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Resume download",
                tint = SnapOrange,
              )
            }
          }
          QueueTaskStatus.FAILED -> {
            IconButton(onClick = onRetry, modifier = Modifier.size(48.dp)) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Retry download",
                tint = SnapOrange,
              )
            }
          }
          else -> Unit
        }
        IconButton(onClick = onCancel, modifier = Modifier.size(48.dp)) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Cancel download",
            tint = tokens.textMuted,
          )
        }
      }
    }
  }
}

@Composable
private fun CompletedDownloadCard(
  record: DownloadRecordEntity,
  onPlay: () -> Unit,
  onOpen: () -> Unit,
  onShare: () -> Unit,
  onDelete: () -> Unit,
) {
  val tokens = YodaTheme.glass
  val format =
    DownloadFormat.entries.firstOrNull { it.name == record.format } ?: DownloadFormat.MP4_HD

  GlassCard(
    cornerRadius = 22.dp,
    contentPadding = PaddingValues(12.dp),
    modifier = Modifier.fillMaxWidth().testTag("completed_item_${record.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(width = 72.dp, height = 72.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.bgTop)
            .clickable(onClick = onPlay),
        contentAlignment = Alignment.Center,
      ) {
        AsyncImage(
          model = record.coverUrl,
          contentDescription = record.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.55f))
              .border(0.75.dp, Color.White.copy(alpha = 0.45f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector =
              if (format.isAudio) Icons.Rounded.MusicNote else Icons.Rounded.PlayArrow,
            contentDescription = "Play downloaded media",
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = record.title,
          style = MaterialTheme.typography.titleMedium,
          color = tokens.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          GlassBadge(text = format.shortTag, accentColor = SnapRed)
          Text(
            text = Formatters.formatBytes(record.fileSizeBytes),
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary,
          )
        }
        Text(
          text = Formatters.formatTimestamp(record.createdAt),
          style = MaterialTheme.typography.labelSmall,
          color = tokens.textMuted,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onOpen, modifier = Modifier.size(44.dp)) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = stringResource(R.string.btn_open_file),
            tint = tokens.textPrimary,
            modifier = Modifier.size(19.dp),
          )
        }
        IconButton(onClick = onShare, modifier = Modifier.size(44.dp)) {
          Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = stringResource(R.string.btn_share),
            tint = SnapOrange,
            modifier = Modifier.size(19.dp),
          )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = stringResource(R.string.btn_delete),
            tint = tokens.textMuted,
            modifier = Modifier.size(19.dp),
          )
        }
      }
    }
  }
}
