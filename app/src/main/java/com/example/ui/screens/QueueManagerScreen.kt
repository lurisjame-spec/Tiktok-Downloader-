package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.download.QueueSettings
import com.example.data.local.DownloadTaskEntity
import com.example.data.model.DownloadFormat
import com.example.data.model.QueueFilter
import com.example.data.model.QueueMetrics
import com.example.data.model.QueueTaskStatus
import com.example.data.network.NetworkSnapshot
import com.example.data.network.NetworkTransport
import com.example.ui.components.GlassActionChip
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.PrismPrimaryButton
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PrismCoral
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismViolet
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.QueueUiExtras
import com.example.util.Formatters

@Composable
fun QueueManagerScreen(
  tasks: List<DownloadTaskEntity>,
  metrics: QueueMetrics,
  settings: QueueSettings,
  networkState: NetworkSnapshot,
  extras: QueueUiExtras,
  onSelectFilter: (QueueFilter) -> Unit,
  onBulkTextChanged: (String) -> Unit,
  onSelectBulkFormat: (DownloadFormat) -> Unit,
  onToggleBulkWatermarkFree: () -> Unit,
  onImportBulkText: () -> Unit,
  onImportTxtUri: (Uri) -> Unit,
  onClearImportBanner: () -> Unit,
  onStartOrResumeAll: () -> Unit,
  onPauseAll: () -> Unit,
  onRetryAllFailed: () -> Unit,
  onClearFinished: () -> Unit,
  onClearAll: () -> Unit,
  onPauseTask: (Long) -> Unit,
  onResumeTask: (Long) -> Unit,
  onRetryTask: (Long) -> Unit,
  onCancelTask: (Long) -> Unit,
  onToggleAutoOptimize: (Boolean) -> Unit,
  onChangeManualConcurrency: (Int) -> Unit,
  onChangeThreads: (Int) -> Unit,
  onToggleWifiOnly: (Boolean) -> Unit,
  onToggleAutoRetry: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showBulkDialog by remember { mutableStateOf(false) }
  var showSettingsPanel by remember { mutableStateOf(false) }
  val animatedOverall by
    animateFloatAsState(targetValue = metrics.overallProgress, label = "overall_queue_progress")

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.widthIn(max = 660.dp)
          .fillMaxSize()
          .padding(horizontal = 18.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header + Bulk Import CTA
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Smart Queue",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Text(
            text =
              "${metrics.completedCount} done · ${metrics.remainingCount} remaining · ${Formatters.formatSpeed(metrics.combinedSpeedBytesPerSec)}",
            style = MaterialTheme.typography.labelMedium,
            color = PrismCyan,
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          IconButton(
            onClick = { showSettingsPanel = !showSettingsPanel },
            modifier = Modifier.testTag("queue_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = "Queue speed and concurrency settings",
              tint = if (showSettingsPanel) PrismCyan else TextPrimary,
            )
          }

          GlassActionChip(
            text = "Bulk +",
            onClick = { showBulkDialog = true },
            accentColor = PrismCyan,
            selected = true,
            modifier = Modifier.testTag("open_bulk_import_button"),
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.AddLink,
                contentDescription = null,
                tint = PrismCyan,
                modifier = Modifier.size(18.dp),
              )
            },
          )
        }
      }

      // Network + Speed Boost Telemetry & Global Controls Card
      GlassCard(elevated = true, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                  else if (settings.autoOptimizeNetwork)
                    "${networkState.transport.label} · Auto ${networkState.recommendedParallelDownloads}x Parallel · ${networkState.recommendedThreadsPerDownload}x Boost"
                  else
                    "${networkState.transport.label} · ${settings.manualMaxConcurrency}x Parallel · ${settings.speedBoostThreads}x Boost",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
              )
            }

            if (metrics.totalCount > 0) {
              Text(
                text = "${(animatedOverall * 100).toInt()}%",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = PrismCyan,
              )
            }
          }

          if (metrics.totalCount > 0) {
            LinearProgressIndicator(
              progress = { animatedOverall },
              modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
              color = PrismCyan,
              trackColor = Color.White.copy(alpha = 0.12f),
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
                  text = if (metrics.pausedCount > 0) "Resume Queue" else "Start Queue",
                  onClick = onStartOrResumeAll,
                  enabled = metrics.remainingCount > 0,
                  modifier = Modifier.weight(1f).testTag("start_queue_button"),
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Rounded.PlayArrow,
                      contentDescription = null,
                      tint = ObsidianBg,
                      modifier = Modifier.size(18.dp),
                    )
                  },
                )
              }

              if (metrics.failedCount > 0) {
                GlassActionChip(
                  text = "Retry (${metrics.failedCount})",
                  onClick = onRetryAllFailed,
                  accentColor = PrismCoral,
                  modifier = Modifier.testTag("retry_all_failed_button"),
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Rounded.Refresh,
                      contentDescription = null,
                      tint = PrismCoral,
                      modifier = Modifier.size(18.dp),
                    )
                  },
                )
              }

              if (metrics.completedCount > 0) {
                IconButton(
                  onClick = onClearFinished,
                  modifier = Modifier.testTag("clear_finished_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = "Clear completed tasks",
                    tint = TextSecondary,
                  )
                }
              }
            }
          }
        }
      }

      // Expandable Concurrency & Speed Boost Settings Panel
      AnimatedVisibility(visible = showSettingsPanel) {
        GlassCard(contentPadding = PaddingValues(14.dp)) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Speed Boost & Concurrency",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )

            SettingSwitchRow(
              title = "Smart Network Optimization",
              subtitle = "Auto-adjust parallel tasks & threads for Wi-Fi/Cellular",
              checked = settings.autoOptimizeNetwork,
              onCheckedChange = onToggleAutoOptimize,
            )

            Column {
              Text(
                text =
                  "Parallel Downloads: ${if (settings.autoOptimizeNetwork) networkState.recommendedParallelDownloads else settings.manualMaxConcurrency}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
              )
              Slider(
                value = settings.manualMaxConcurrency.toFloat(),
                onValueChange = { onChangeManualConcurrency(it.toInt()) },
                valueRange = 1f..6f,
                steps = 4,
                colors =
                  SliderDefaults.colors(
                    thumbColor = PrismCyan,
                    activeTrackColor = PrismCyan,
                  ),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Multi-Thread Segments",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 2, 4).forEach { t ->
                  GlassActionChip(
                    text = "${t}x",
                    selected = !settings.autoOptimizeNetwork && settings.speedBoostThreads == t,
                    accentColor = PrismCyan,
                    onClick = { onChangeThreads(t) },
                  )
                }
              }
            }

            SettingSwitchRow(
              title = "Wi-Fi Only Mode",
              subtitle = "Pause cellular bulk downloads automatically",
              checked = settings.wifiOnly,
              onCheckedChange = onToggleWifiOnly,
            )

            SettingSwitchRow(
              title = "Auto-Retry Failed",
              subtitle = "Retry up to 3 times with backoff on transient errors",
              checked = settings.autoRetryFailed,
              onCheckedChange = onToggleAutoRetry,
            )
          }
        }
      }

      // Import Summary Banner
      extras.lastImportReport?.let { report ->
        GlassCard(
          borderColors = listOf(SuccessEmerald.copy(alpha = 0.7f), GlassBorderSubtle),
          contentPadding = PaddingValues(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Imported ${report.addedCount} links to Queue",
                style = MaterialTheme.typography.titleMedium,
                color = SuccessEmerald,
              )
              Text(
                text =
                  "${report.duplicateSkipped} duplicates skipped · ${report.invalidSkipped} invalid ignored",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
            IconButton(onClick = onClearImportBanner) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dismiss import report",
                tint = TextSecondary,
              )
            }
          }
        }
      }

      // Filter Chips Row
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        QueueFilter.entries.forEach { filter ->
          GlassActionChip(
            text = filter.label,
            selected = extras.selectedFilter == filter,
            accentColor = PrismCyan,
            onClick = { onSelectFilter(filter) },
            modifier = Modifier.testTag("queue_filter_${filter.name}"),
          )
        }
        if (metrics.totalCount > 0) {
          GlassActionChip(
            text = "Clear All",
            accentColor = ErrorCrimson,
            onClick = onClearAll,
            modifier = Modifier.testTag("clear_all_queue_button"),
          )
        }
      }

      // Virtualized Task List (smooth for 100-500+ items)
      if (tasks.isEmpty()) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Bolt,
              contentDescription = null,
              tint = PrismCyan,
              modifier = Modifier.size(38.dp),
            )
            Text(
              text = "No Queued Downloads",
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
            )
            Text(
              text = "Tap Bulk + to paste 100+ TikTok URLs or import a .TXT list.",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
            PrismPrimaryButton(
              text = "Bulk Import Links",
              onClick = { showBulkDialog = true },
              modifier = Modifier.testTag("empty_bulk_import_button"),
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(tasks, key = { it.id }) { task ->
            QueueTaskCard(
              task = task,
              onPause = { onPauseTask(task.id) },
              onResume = { onResumeTask(task.id) },
              onRetry = { onRetryTask(task.id) },
              onCancel = { onCancelTask(task.id) },
            )
          }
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
          showBulkDialog = false
        }
      },
      onImportTxtUri = { uri ->
        onImportTxtUri(uri)
        showBulkDialog = false
      },
      onDismiss = { showBulkDialog = false },
    )
  }
}

@Composable
private fun QueueTaskCard(
  task: DownloadTaskEntity,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onRetry: () -> Unit,
  onCancel: () -> Unit,
) {
  val status = task.statusEnum
  val statusColor =
    when (status) {
      QueueTaskStatus.COMPLETED -> SuccessEmerald
      QueueTaskStatus.FAILED,
      QueueTaskStatus.CANCELLED -> ErrorCrimson
      QueueTaskStatus.PAUSED -> WarningAmber
      QueueTaskStatus.DOWNLOADING,
      QueueTaskStatus.SAVING,
      QueueTaskStatus.RESOLVING -> PrismCyan
      QueueTaskStatus.QUEUED -> PrismViolet
    }

  GlassCard(
    contentPadding = PaddingValues(12.dp),
    modifier = Modifier.fillMaxWidth().testTag("queue_item_${task.id}"),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = task.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = task.authorHandle.ifBlank { task.sourceUrl },
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          GlassBadge(text = task.formatEnum.shortTag, accentColor = PrismCyan)
          if (status == QueueTaskStatus.DOWNLOADING && task.threadsUsed > 1) {
            GlassBadge(text = "${task.threadsUsed}x", accentColor = PrismCoral)
          }
          GlassBadge(text = status.label, accentColor = statusColor)
        }
      }

      if (status == QueueTaskStatus.DOWNLOADING || status == QueueTaskStatus.PAUSED || status == QueueTaskStatus.SAVING) {
        LinearProgressIndicator(
          progress = { task.progress.coerceIn(0f, 1f) },
          modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
          color = statusColor,
          trackColor = Color.White.copy(alpha = 0.12f),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        val telemetry =
          when (status) {
            QueueTaskStatus.DOWNLOADING ->
              "${(task.progress * 100).toInt()}% · ${Formatters.formatBytes(task.downloadedBytes)} / ${Formatters.formatBytes(task.totalBytes)} · ${Formatters.formatSpeed(task.speedBytesPerSec)}"
            QueueTaskStatus.COMPLETED ->
              "${task.fileName ?: "Saved"} · ${Formatters.formatBytes(task.totalBytes)}"
            QueueTaskStatus.FAILED -> task.errorMessage ?: "Download failed"
            QueueTaskStatus.PAUSED ->
              "Paused at ${(task.progress * 100).toInt()}% (${Formatters.formatBytes(task.downloadedBytes)})"
            QueueTaskStatus.QUEUED ->
              task.errorMessage ?: "Waiting in queue…"
            else -> "${status.label}…"
          }

        Text(
          text = telemetry,
          style = MaterialTheme.typography.labelSmall,
          color = if (status == QueueTaskStatus.FAILED) ErrorCrimson else TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 6.dp),
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
          when (status) {
            QueueTaskStatus.QUEUED,
            QueueTaskStatus.RESOLVING,
            QueueTaskStatus.DOWNLOADING -> {
              IconButton(onClick = onPause, modifier = Modifier.size(40.dp)) {
                Icon(
                  imageVector = Icons.Rounded.Pause,
                  contentDescription = "Pause task",
                  tint = WarningAmber,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            QueueTaskStatus.PAUSED -> {
              IconButton(onClick = onResume, modifier = Modifier.size(40.dp)) {
                Icon(
                  imageVector = Icons.Rounded.PlayArrow,
                  contentDescription = "Resume task",
                  tint = PrismCyan,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            QueueTaskStatus.FAILED -> {
              IconButton(onClick = onRetry, modifier = Modifier.size(40.dp)) {
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = "Retry task",
                  tint = PrismCyan,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            else -> Unit
          }

          IconButton(onClick = onCancel, modifier = Modifier.size(40.dp)) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Remove task",
              tint = ErrorCrimson,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(Color.White.copy(alpha = 0.04f))
        .clickable { onCheckedChange(!checked) }
        .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
      Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = PrismCyan),
    )
  }
}
