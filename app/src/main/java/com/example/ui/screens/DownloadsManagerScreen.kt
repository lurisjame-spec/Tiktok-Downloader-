package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Image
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.ui.components.PrismPrimaryButton
import androidx.compose.material.icons.rounded.VideoLibrary
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.YodaTheme
import com.example.ui.viewmodel.HistoryFilter
import com.example.util.Formatters
import com.example.util.openInSystemPlayer
import com.example.util.shareMediaUri

@Composable
fun DownloadsManagerScreen(
  tasks: List<DownloadTaskEntity>,
  metrics: QueueMetrics,
  settings: QueueSettings,
  networkState: NetworkSnapshot,
  historyItems: List<DownloadRecordEntity>,
  historyFilter: HistoryFilter,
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
  onDeleteHistoryItem: (DownloadRecordEntity, Boolean) -> Unit,
  onClearHistory: () -> Unit,
  onOpenDeviceMediaPicker: () -> Unit,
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
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Clear Classic Aero Header
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Downloads",
            style = MaterialTheme.typography.headlineMedium,
            color = tokens.textPrimary,
            fontWeight = FontWeight.Bold,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            DownloadSummaryStat(
              label = "Active",
              value = activeTasks.size.toString(),
              accent = tokens.accentPrimary,
              modifier = Modifier.weight(1f),
            )
            DownloadSummaryStat(
              label = "Saved",
              value = historyItems.size.toString(),
              accent = SuccessEmerald,
              modifier = Modifier.weight(1f),
            )
            DownloadSummaryStat(
              label = "Speed",
              value = Formatters.formatSpeed(metrics.combinedSpeedBytesPerSec),
              accent = tokens.accentSecondary,
              modifier = Modifier.weight(1.3f),
            )
          }
          Spacer(modifier = Modifier.height(2.dp))
          PrismPrimaryButton(
            text = stringResource(R.string.btn_open_device_media),
            onClick = onOpenDeviceMediaPicker,
            modifier = Modifier.fillMaxWidth().testTag("downloads_open_device_media"),
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.VideoLibrary,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
            },
          )
        }
      }

      // Network Status & Queue Controls Card
      if (activeTasks.isNotEmpty() || !networkState.isConnected || (settings.wifiOnly && networkState.isMetered)) {
        item {
          GlassCard(elevated = true, cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                      if (!networkState.isConnected) "Offline · Will auto-resume"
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
                    color = tokens.accentPrimary,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }

              if (activeTasks.isNotEmpty()) {
                LinearProgressIndicator(
                  progress = { metrics.overallProgress },
                  modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                  color = tokens.accentPrimary,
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
                      text = if (metrics.pausedCount > 0) "Resume All" else "Start All",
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
                      accentColor = tokens.accentSecondary,
                      leadingIcon = {
                        Icon(
                          imageVector = Icons.Rounded.Refresh,
                          contentDescription = null,
                          tint = tokens.accentSecondary,
                          modifier = Modifier.size(18.dp),
                        )
                      },
                    )
                  }

                  if (metrics.completedCount > 0) {
                    IconButton(onClick = onClearFinishedTasks) {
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
      }

      // Active Downloads Section (shown prominently whenever tasks are active)
      if (activeTasks.isNotEmpty()) {
        item {
          Text(
            text = "Active (${activeTasks.size})",
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary,
          )
        }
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

      // Completed Downloads Library Header
      item {
        Spacer(modifier = Modifier.height(2.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Saved (${historyItems.size})",
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary,
          )
          if (historyItems.isNotEmpty()) {
            IconButton(
              onClick = { showClearHistoryConfirm = true },
              modifier = Modifier.testTag("clear_history_button"),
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
              accentColor = tokens.accentPrimary,
              onClick = { onSelectHistoryFilter(filter) },
              modifier = Modifier.testTag("history_filter_${filter.name}"),
            )
          }
        }
      }

      if (historyItems.isEmpty()) {
        item {
          GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Image(
                painter = painterResource(id = R.drawable.img_glass_empty_state_1796450971646),
                contentDescription = "No saved downloads yet",
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier.fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, tokens.borderSubtle, RoundedCornerShape(12.dp)),
              )
              Text(
                text = stringResource(R.string.empty_history_title),
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Paste a TikTok link to save 4K video or HD images.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
              )
            }
          }
        }
      } else {
        items(historyItems, key = { "done_${it.id}" }) { record ->
          CompletedDownloadCard(
            record = record,
            onPlay = { onPlayHistoryItem(record) },
            onOpenExternal = { openInSystemPlayer(context, record.mediaUri, onShowMessage) },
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

  if (showClearHistoryConfirm) {
    AlertDialog(
      onDismissRequest = { showClearHistoryConfirm = false },
      containerColor = tokens.dialogSurface,
      title = { Text("Clear Download List?", color = tokens.textPrimary) },
      text = {
        Text(
          "Files already saved to your device remain safe in storage.",
          color = tokens.textSecondary,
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
          Text("Cancel", color = tokens.accentPrimary)
        }
      },
    )
  }
}

@Composable
private fun DownloadSummaryStat(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val tokens = YodaTheme.glass
  GlassCard(
    cornerRadius = 14.dp,
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    modifier = modifier,
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = tokens.textSecondary,
        maxLines = 1,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        color = accent,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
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
      QueueTaskStatus.RESOLVING -> tokens.accentPrimary
      else -> tokens.accentSecondary
    }
  val pct = (task.progress * 100).toInt().coerceIn(0, 100)

  GlassCard(
    cornerRadius = 18.dp,
    contentPadding = PaddingValues(12.dp),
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
        verticalArrangement = Arrangement.spacedBy(4.dp),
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
            IconButton(onClick = onPause) {
              Icon(
                imageVector = Icons.Rounded.Pause,
                contentDescription = "Pause download",
                tint = WarningAmber,
              )
            }
          }
          QueueTaskStatus.PAUSED -> {
            IconButton(onClick = onResume) {
              Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Resume download",
                tint = tokens.accentPrimary,
              )
            }
          }
          QueueTaskStatus.FAILED -> {
            IconButton(onClick = onRetry) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Retry download",
                tint = tokens.accentPrimary,
              )
            }
          }
          else -> Unit
        }
        IconButton(onClick = onCancel) {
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
  onOpenExternal: () -> Unit,
  onShare: () -> Unit,
  onDelete: () -> Unit,
) {
  val tokens = YodaTheme.glass
  val format =
    DownloadFormat.entries.firstOrNull { it.name == record.format } ?: DownloadFormat.MP4_HD

  GlassCard(
    cornerRadius = 18.dp,
    contentPadding = PaddingValues(12.dp),
    onClick = onPlay,
    modifier = Modifier.fillMaxWidth().testTag("completed_item_${record.id}"),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(width = 84.dp, height = 64.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(tokens.bgTop)
              .border(0.9.dp, tokens.borderSubtle, RoundedCornerShape(12.dp)),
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
              Modifier.size(34.dp)
                .clip(CircleShape)
                .background(tokens.brandGradientBrush)
                .border(1.dp, Color.White.copy(alpha = 0.72f), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector =
                when {
                  format.isImage -> Icons.Rounded.Image
                  format.isAudio -> Icons.Rounded.MusicNote
                  else -> Icons.Rounded.PlayArrow
                },
              contentDescription = "Open in built-in player",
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
            text = Formatters.cleanMediaTitle(record.title, "Saved Media"),
            style = MaterialTheme.typography.titleMedium,
            color = tokens.textPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            GlassBadge(
              text = format.shortTag,
              accentColor =
                when {
                  format.isImage -> tokens.accentTertiary
                  format.isAudio -> tokens.accentSecondary
                  else -> tokens.accentPrimary
                },
            )
            Text(
              text = Formatters.formatBytes(record.fileSizeBytes),
              style = MaterialTheme.typography.labelSmall,
              color = tokens.textSecondary,
            )
            if (record.durationSeconds > 0 && !format.isImage) {
              Text(
                text = "· ${Formatters.formatDuration(record.durationSeconds)}",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textMuted,
              )
            }
          }
          Text(
            text = Formatters.formatTimestamp(record.createdAt),
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textMuted,
          )
        }
      }

      // Clear Built-in Open / Share / External / Delete Action Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        PrismPrimaryButton(
          text =
            when {
              format.isImage -> "View HD"
              format.isAudio -> "Play Audio"
              else -> "Play Video"
            },
          onClick = onPlay,
          modifier = Modifier.weight(1f).testTag("play_builtin_${record.id}"),
          leadingIcon = {
            Icon(
              imageVector =
                when {
                  format.isImage -> Icons.Rounded.Image
                  format.isAudio -> Icons.Rounded.MusicNote
                  else -> Icons.Rounded.PlayArrow
                },
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          },
        )
        Spacer(modifier = Modifier.width(6.dp))
        IconButton(onClick = onShare) {
          Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = stringResource(R.string.btn_share),
            tint = tokens.accentPrimary,
          )
        }
        IconButton(onClick = onOpenExternal) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = stringResource(R.string.btn_open_file),
            tint = tokens.textPrimary,
          )
        }
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = stringResource(R.string.btn_delete),
            tint = tokens.textMuted,
          )
        }
      }
    }
  }
}
