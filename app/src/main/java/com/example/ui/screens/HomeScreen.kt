package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadRecordEntity
import com.example.data.model.DownloadFormat
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.PrismPrimaryButton
import com.example.ui.theme.YodaTheme
import com.example.ui.viewmodel.DownloaderUiState
import com.example.util.Formatters

@Composable
fun HomeScreen(
  uiState: DownloaderUiState,
  recentDownloads: List<DownloadRecordEntity>,
  onUrlChanged: (String) -> Unit,
  onClearSearch: () -> Unit,
  onSubmitTikTokLink: () -> Unit,
  onAnalyzeDirectUrl: (String) -> Unit,
  onOpenPlatformInBrowser: (String) -> Unit,
  onOpenDeviceMediaPicker: () -> Unit,
  onPlaySavedItem: (DownloadRecordEntity) -> Unit,
  onOpenSettings: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val keyboard = LocalSoftwareKeyboardController.current
  val tokens = YodaTheme.glass

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Top Header with Cyberpunk Logo & Themes/Settings Button
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_yodasave_cyberpunk_1798686272926),
              contentDescription = "YodaSave cyberpunk logo",
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.size(46.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .border(
                    1.2.dp,
                    Brush.linearGradient(listOf(tokens.accentPrimary, tokens.accentSecondary)),
                    RoundedCornerShape(14.dp),
                  ),
            )
            Column {
              Text(
                text = "YodaSave",
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.textPrimary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "TikTok HD · No Watermark & Audio",
                style = MaterialTheme.typography.labelSmall,
                color = if (tokens.isDark) tokens.accentPrimary else tokens.accentSecondary,
              )
            }
          }

          Box(
            modifier =
              Modifier.size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(tokens.glassElevated, tokens.glassBottom)))
                .border(1.dp, tokens.borderHighlight, RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenSettings)
                .testTag("home_themes_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Palette,
              contentDescription = "Themes and settings",
              tint = tokens.accentPrimary,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      // TikTok Link Input + Full-Width Paste Link CTA
      item {
        GlassCard(elevated = true, cornerRadius = 20.dp) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              GlassBadge(text = "TikTok Only", accentColor = tokens.accentPrimary)
              GlassBadge(text = "HD · MP3", accentColor = tokens.accentSecondary)
            }

            OutlinedTextField(
              value = uiState.urlInput,
              onValueChange = onUrlChanged,
              modifier = Modifier.fillMaxWidth().testTag("home_search_input"),
              placeholder = {
                Text(
                  text = stringResource(R.string.search_or_paste_hint),
                  color = tokens.textMuted,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.MusicNote,
                  contentDescription = null,
                  tint = tokens.accentPrimary,
                )
              },
              trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  if (uiState.urlInput.isNotBlank()) {
                    IconButton(
                      onClick = onClearSearch,
                      modifier = Modifier.testTag("clear_search_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.btn_clear),
                        tint = tokens.textSecondary,
                      )
                    }
                  }
                  IconButton(
                    onClick = {
                      keyboard?.hide()
                      onSubmitTikTokLink()
                    },
                    modifier = Modifier.testTag("submit_search_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Download,
                      contentDescription = "Analyze TikTok link",
                      tint = tokens.accentPrimary,
                    )
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = tokens.accentPrimary,
                  unfocusedBorderColor = tokens.borderSubtle,
                  focusedContainerColor = tokens.glassTop.copy(alpha = if (tokens.isDark) 0.16f else 0.72f),
                  unfocusedContainerColor = tokens.glassBottom.copy(alpha = if (tokens.isDark) 0.25f else 0.55f),
                  focusedTextColor = tokens.textPrimary,
                  unfocusedTextColor = tokens.textPrimary,
                  cursorColor = tokens.accentPrimary,
                ),
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
              keyboardActions =
                KeyboardActions(
                  onGo = {
                    keyboard?.hide()
                    onSubmitTikTokLink()
                  }
                ),
            )

            PrismPrimaryButton(
              text = stringResource(R.string.btn_paste_link),
              onClick = {
                keyboard?.hide()
                val clipText =
                  runCatching {
                    val clipboard =
                      context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    val clip = clipboard?.primaryClip
                    if (clip != null && clip.itemCount > 0) {
                      clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                    } else null
                  }.getOrNull()

                if (!clipText.isNullOrBlank()) {
                  onUrlChanged(clipText)
                  onAnalyzeDirectUrl(clipText)
                } else if (uiState.urlInput.isNotBlank()) {
                  onSubmitTikTokLink()
                } else {
                  onShowMessage("Clipboard is empty. Copy a TikTok link first.")
                }
              },
              modifier = Modifier.fillMaxWidth().testTag("prominent_paste_button"),
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.ContentPaste,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
              },
            )
          }
        }
      }

      // Quick Actions: TikTok, TikTok Login, Open Phone Video
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Quick Actions",
            style = MaterialTheme.typography.titleMedium,
            color = tokens.textPrimary,
            fontWeight = FontWeight.SemiBold,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            QuickActionTile(
              label = "Open\nTikTok",
              icon = Icons.Rounded.MusicNote,
              tint = tokens.accentPrimary,
              onClick = { onOpenPlatformInBrowser("https://www.tiktok.com") },
              modifier = Modifier.weight(1f).testTag("quick_open_tiktok"),
            )
            QuickActionTile(
              label = "Phone\nVideo",
              icon = Icons.Rounded.VideoLibrary,
              tint = tokens.accentSecondary,
              onClick = onOpenDeviceMediaPicker,
              modifier = Modifier.weight(1f).testTag("quick_open_phone_media"),
            )
            QuickActionTile(
              label = "TikTok\nLogin",
              icon = Icons.Rounded.AccountCircle,
              tint = tokens.accentTertiary,
              onClick = { onOpenPlatformInBrowser("https://www.tiktok.com/login") },
              modifier = Modifier.weight(1f).testTag("quick_tiktok_login"),
            )
          }
        }
      }

      // Device Storage Media Player Card (zero-permission SAF picker)
      item {
        GlassCard(cornerRadius = 20.dp) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.accentSecondary.copy(alpha = 0.22f))
                    .border(1.dp, tokens.accentSecondary.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.FolderOpen,
                  contentDescription = null,
                  tint = tokens.accentSecondary,
                  modifier = Modifier.size(24.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Open Storage Video & Audio",
                  style = MaterialTheme.typography.titleMedium,
                  color = tokens.textPrimary,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Pick any video or audio file from your phone and play it inside YodaSave.",
                  style = MaterialTheme.typography.bodySmall,
                  color = tokens.textSecondary,
                )
              }
            }
            PrismPrimaryButton(
              text = stringResource(R.string.btn_open_device_media),
              onClick = onOpenDeviceMediaPicker,
              modifier = Modifier.fillMaxWidth().testTag("home_open_device_media_button"),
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
      }

      // Recent Saved TikTok Media (if any) or 3-Step Guide
      if (recentDownloads.isNotEmpty()) {
        item {
          Text(
            text = "Recent TikTok Saves",
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary,
          )
        }
        items(recentDownloads.take(4), key = { "recent_${it.id}" }) { record ->
          RecentSavedCard(record = record, onClick = { onPlaySavedItem(record) })
        }
      } else {
        item {
          GlassCard(cornerRadius = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "How to Save TikTok Videos",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                fontWeight = FontWeight.Bold,
              )
              GuideStepRow("1", "Copy any TikTok video link or tap Share → YodaSave.")
              GuideStepRow("2", "Tap Paste TikTok Link above to load HD & MP3 options.")
              GuideStepRow("3", "Save watermark-free HD video or play in Built-in Player.")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickActionTile(
  label: String,
  icon: ImageVector,
  tint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = YodaTheme.glass
  GlassCard(
    cornerRadius = 18.dp,
    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
    onClick = onClick,
    modifier = modifier,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Box(
        modifier =
          Modifier.size(42.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.22f))
            .border(1.dp, tint.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label.replace("\n", " "),
          tint = tint,
          modifier = Modifier.size(22.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = tokens.textPrimary,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        maxLines = 2,
      )
    }
  }
}

@Composable
private fun GuideStepRow(stepNumber: String, text: String) {
  val tokens = YodaTheme.glass
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier =
        Modifier.size(28.dp)
          .clip(CircleShape)
          .background(tokens.brandGradientBrush)
          .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = stepNumber,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        fontWeight = FontWeight.Bold,
      )
    }
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = tokens.textSecondary,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun RecentSavedCard(
  record: DownloadRecordEntity,
  onClick: () -> Unit,
) {
  val tokens = YodaTheme.glass
  val format =
    DownloadFormat.entries.firstOrNull { it.name == record.format } ?: DownloadFormat.MP4_HD
  GlassCard(
    cornerRadius = 16.dp,
    contentPadding = PaddingValues(10.dp),
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("recent_saved_${record.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(width = 72.dp, height = 54.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.bgTop)
            .border(0.8.dp, tokens.borderSubtle, RoundedCornerShape(10.dp)),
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
            Modifier.size(28.dp)
              .clip(CircleShape)
              .background(tokens.brandGradientBrush),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (format.isAudio) Icons.Rounded.MusicNote else Icons.Rounded.PlayArrow,
            contentDescription = "Play ${record.title}",
            tint = Color.White,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = record.title,
          style = MaterialTheme.typography.titleSmall,
          color = tokens.textPrimary,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "${format.shortTag} · ${Formatters.formatBytes(record.fileSizeBytes)}",
          style = MaterialTheme.typography.labelSmall,
          color = tokens.textSecondary,
          maxLines = 1,
        )
      }
    }
  }
}
