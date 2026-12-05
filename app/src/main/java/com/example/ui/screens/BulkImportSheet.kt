package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.MusicNote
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DownloadFormat
import com.example.ui.components.GlassActionChip
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.PrismPrimaryButton
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PrismCoral
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.QueueUiExtras
import com.example.util.BulkUrlParser

@Composable
fun BulkImportDialog(
  extras: QueueUiExtras,
  onTextChanged: (String) -> Unit,
  onSelectFormat: (DownloadFormat) -> Unit,
  onToggleWatermarkFree: () -> Unit,
  onImportText: () -> Unit,
  onImportTxtUri: (Uri) -> Unit,
  onDismiss: () -> Unit,
) {
  val txtPickerLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        onImportTxtUri(uri)
      }
    }

  val livePreviewStats =
    remember(extras.bulkInputText, extras.bulkFormat) {
      if (extras.bulkInputText.isBlank()) null
      else BulkUrlParser.parseFromText(extras.bulkInputText, extras.bulkFormat.name)
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    GlassCard(
      elevated = true,
      modifier = Modifier.fillMaxWidth(0.94f),
    ) {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(
              text = "Bulk Link Importer",
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
            )
            Text(
              text = "Supports 100–500+ links via paste or .TXT",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Close bulk importer",
              tint = TextPrimary,
            )
          }
        }

        // Format Selection
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          GlassActionChip(
            text = "HD MP4",
            selected = extras.bulkFormat == DownloadFormat.MP4_HD,
            accentColor = PrismCyan,
            onClick = { onSelectFormat(DownloadFormat.MP4_HD) },
            modifier = Modifier.weight(1f).testTag("bulk_format_mp4"),
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Hd,
                contentDescription = null,
                tint = PrismCyan,
                modifier = Modifier.size(18.dp),
              )
            },
          )
          GlassActionChip(
            text = "MP3 Audio",
            selected = extras.bulkFormat == DownloadFormat.MP3_AUDIO,
            accentColor = PrismCoral,
            onClick = { onSelectFormat(DownloadFormat.MP3_AUDIO) },
            modifier = Modifier.weight(1f).testTag("bulk_format_mp3"),
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = PrismCoral,
                modifier = Modifier.size(18.dp),
              )
            },
          )
        }

        if (extras.bulkFormat != DownloadFormat.MP3_AUDIO) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .clickable { onToggleWatermarkFree() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Watermark-Free HD (where permitted)",
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
            )
            Switch(
              checked = extras.preferWatermarkFree,
              onCheckedChange = { onToggleWatermarkFree() },
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = ObsidianBg,
                  checkedTrackColor = PrismCyan,
                ),
            )
          }
        }

        // Multi-line Paste Area
        OutlinedTextField(
          value = extras.bulkInputText,
          onValueChange = onTextChanged,
          modifier = Modifier.fillMaxWidth().height(170.dp).testTag("bulk_urls_input"),
          placeholder = {
            Text(
              text = "Paste 100+ TikTok links here (one per line, comma, or space separated)…",
              color = TextMuted,
            )
          },
          shape = RoundedCornerShape(18.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = PrismCyan,
              unfocusedBorderColor = GlassBorderSubtle,
              focusedContainerColor = Color.White.copy(alpha = 0.05f),
              unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
        )

        if (livePreviewStats != null) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassBadge(
              text = "${livePreviewStats.validUrls.size} valid",
              accentColor = PrismCyan,
            )
            if (livePreviewStats.duplicateInBatchCount > 0) {
              GlassBadge(
                text = "${livePreviewStats.duplicateInBatchCount} dupes",
                accentColor = PrismCoral,
              )
            }
            if (livePreviewStats.invalidCount > 0) {
              GlassBadge(
                text = "${livePreviewStats.invalidCount} invalid",
                accentColor = ErrorCrimson,
              )
            }
          }
        }

        if (!extras.importError.isNullOrBlank()) {
          Text(
            text = extras.importError,
            style = MaterialTheme.typography.bodyMedium,
            color = ErrorCrimson,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          GlassActionChip(
            text = "Import .TXT",
            onClick = { txtPickerLauncher.launch(arrayOf("text/plain")) },
            accentColor = PrismCoral,
            modifier = Modifier.weight(1f).testTag("import_txt_button"),
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = PrismCoral,
                modifier = Modifier.size(18.dp),
              )
            },
          )

          PrismPrimaryButton(
            text = if (extras.isImporting) "Queuing…" else "Queue & Start",
            enabled = !extras.isImporting,
            onClick = onImportText,
            modifier = Modifier.weight(1.2f).testTag("queue_bulk_submit_button"),
            leadingIcon = {
              if (extras.isImporting) {
                CircularProgressIndicator(
                  color = ObsidianBg,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(16.dp),
                )
              } else {
                Icon(
                  imageVector = Icons.Rounded.Bolt,
                  contentDescription = null,
                  tint = ObsidianBg,
                  modifier = Modifier.size(18.dp),
                )
              }
            },
          )
        }
      }
    }
  }
}
