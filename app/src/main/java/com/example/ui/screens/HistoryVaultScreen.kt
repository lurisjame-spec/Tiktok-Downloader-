package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadRecordEntity
import com.example.data.model.DownloadFormat
import com.example.ui.components.GlassActionChip
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.Media3PreviewPlayer
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PrismCoral
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.HistoryFilter
import com.example.util.Formatters

@Composable
fun HistoryVaultScreen(
  items: List<DownloadRecordEntity>,
  currentFilter: HistoryFilter,
  activePreviewMediaUri: String?,
  activePreviewTitle: String?,
  onSelectFilter: (HistoryFilter) -> Unit,
  onPlayItem: (DownloadRecordEntity) -> Unit,
  onClosePlayer: () -> Unit,
  onDeleteItem: (DownloadRecordEntity, Boolean) -> Unit,
  onClearHistory: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var showClearConfirm by remember { mutableStateOf(false) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.widthIn(max = 640.dp)
          .fillMaxSize()
          .padding(horizontal = 18.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "Media Vault",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Text(
            text = "${items.size} saved in Gallery & Music",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }
        if (items.isNotEmpty()) {
          IconButton(
            onClick = { showClearConfirm = true },
            modifier = Modifier.testTag("clear_history_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteSweep,
              contentDescription = "Clear download history",
              tint = ErrorCrimson,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        HistoryFilter.entries.forEach { filter ->
          GlassActionChip(
            text = filter.label,
            selected = currentFilter == filter,
            accentColor = if (filter == HistoryFilter.AUDIO) PrismCoral else PrismCyan,
            onClick = { onSelectFilter(filter) },
            modifier = Modifier.testTag("filter_${filter.name}"),
          )
        }
      }

      if (items.isEmpty()) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_glass_empty_state_1796450971646),
              contentDescription = "Empty vault illustration",
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.fillMaxWidth()
                  .height(140.dp)
                  .clip(RoundedCornerShape(16.dp)),
            )
            Text(
              text = stringResource(R.string.empty_history_title),
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
            )
            Text(
              text = stringResource(R.string.empty_history_subtitle),
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(items, key = { it.id }) { record ->
            VaultHistoryCard(
              record = record,
              onPlay = { onPlayItem(record) },
              onOpenGallery = { openInSystemPlayer(context, record.mediaUri, onShowMessage) },
              onShare = {
                val fmt =
                  DownloadFormat.entries.firstOrNull { it.name == record.format }
                    ?: DownloadFormat.MP4_HD
                shareMediaUri(context, record.mediaUri, fmt.mimeType, onShowMessage)
              },
              onDelete = { onDeleteItem(record, false) },
            )
          }
        }
      }
    }
  }

  if (activePreviewMediaUri != null) {
    Dialog(
      onDismissRequest = onClosePlayer,
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      GlassCard(
        elevated = true,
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
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            IconButton(onClick = onClosePlayer) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close player",
                tint = TextPrimary,
              )
            }
          }
          Media3PreviewPlayer(
            mediaUrl = activePreviewMediaUri,
            modifier =
              Modifier.fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(16.dp)),
          )
        }
      }
    }
  }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      containerColor = ObsidianSurface,
      title = { Text("Clear Download History?", color = TextPrimary) },
      text = {
        Text(
          "This removes entries from YodaSave Vault history. Files already saved in Gallery/Music stay on your device.",
          color = TextSecondary,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showClearConfirm = false
            onClearHistory()
          }
        ) {
          Text("Clear", color = ErrorCrimson)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) {
          Text("Cancel", color = PrismCyan)
        }
      },
    )
  }
}

@Composable
private fun VaultHistoryCard(
  record: DownloadRecordEntity,
  onPlay: () -> Unit,
  onOpenGallery: () -> Unit,
  onShare: () -> Unit,
  onDelete: () -> Unit,
) {
  val format =
    DownloadFormat.entries.firstOrNull { it.name == record.format } ?: DownloadFormat.MP4_HD

  GlassCard(
    contentPadding = PaddingValues(14.dp),
    modifier = Modifier.fillMaxWidth().testTag("vault_item_${record.id}"),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(width = 76.dp, height = 92.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(ObsidianBg)
              .clickable(onClick = onPlay),
          contentAlignment = Alignment.Center,
        ) {
          AsyncImage(
            model = record.coverUrl,
            contentDescription = "Saved media cover",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier =
              Modifier.size(34.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.6f))
                .border(1.dp, PrismCyan, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector =
                if (format.isAudio) Icons.Rounded.MusicNote else Icons.Rounded.PlayArrow,
              contentDescription = "Play saved media",
              tint = TextPrimary,
              modifier = Modifier.size(20.dp),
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
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              if (record.authorHandle.isNotBlank()) "${record.authorName} · ${record.authorHandle}"
              else record.authorName,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassBadge(
              text = format.shortTag,
              accentColor = if (format.isAudio) PrismCoral else PrismCyan,
            )
            if (record.isWatermarkFree) {
              GlassBadge(text = "No WM", accentColor = SuccessEmerald)
            }
          }
          Text(
            text =
              "${Formatters.formatBytes(record.fileSizeBytes)} · ${Formatters.formatTimestamp(record.createdAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onOpenGallery) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = stringResource(R.string.btn_open_gallery),
            tint = PrismCyan,
          )
        }
        IconButton(onClick = onShare) {
          Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = stringResource(R.string.btn_share),
            tint = TextPrimary,
          )
        }
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = stringResource(R.string.btn_delete),
            tint = ErrorCrimson,
          )
        }
      }
    }
  }
}
