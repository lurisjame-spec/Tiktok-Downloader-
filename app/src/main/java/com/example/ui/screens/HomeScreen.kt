package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.MediaPlatform
import com.example.data.model.TrendingVideoItem
import com.example.ui.components.GlassActionChip
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.PrismPrimaryButton
import com.example.ui.theme.AeroAqua
import com.example.ui.theme.AeroIce
import com.example.ui.theme.AeroSapphire
import com.example.ui.theme.BrandGradientBrush
import com.example.ui.theme.YodaTheme
import com.example.ui.viewmodel.DownloaderUiState
import com.example.util.Formatters

private data class PlatformShortcut(
  val label: String,
  val platform: MediaPlatform,
  val icon: ImageVector,
  val tint: Color,
)

@Composable
fun HomeScreen(
  uiState: DownloaderUiState,
  onUrlChanged: (String) -> Unit,
  onClearSearch: () -> Unit,
  onSubmitSearchOrLink: () -> Unit,
  onAnalyzeDirectUrl: (String) -> Unit,
  onOpenPlatformInBrowser: (String) -> Unit,
  onOpenSettings: () -> Unit,
  onRetryTrending: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val keyboard = LocalSoftwareKeyboardController.current
  val tokens = YodaTheme.glass

  val shortcuts = listOf(
    PlatformShortcut("YouTube", MediaPlatform.YOUTUBE, Icons.Rounded.PlayCircleFilled, Color(0xFFFF3B30)),
    PlatformShortcut("TikTok", MediaPlatform.TIKTOK, Icons.Rounded.MusicNote, AeroAqua),
    PlatformShortcut("Facebook", MediaPlatform.FACEBOOK, Icons.Rounded.ThumbUp, Color(0xFF1877F2)),
    PlatformShortcut("Instagram", MediaPlatform.INSTAGRAM, Icons.Rounded.CameraAlt, Color(0xFFE1306C)),
    PlatformShortcut("Web Video", MediaPlatform.CHROME_WEB, Icons.Rounded.Public, AeroSapphire),
  )

  val feedList =
    if (uiState.searchQueryActive) uiState.searchResults else uiState.trendingVideos

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Classic Aero Top Header with Logo & Settings Avatar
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
              painter = painterResource(id = R.drawable.ic_yodasave_foreground_1796450972331),
              contentDescription = "YodaSave logo",
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.size(44.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .border(1.2.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(12.dp)),
            )
            Column {
              Text(
                text = "YodaSave",
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.textPrimary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Classic Aero · HD Video & Audio",
                style = MaterialTheme.typography.labelSmall,
                color = if (tokens.isDark) AeroIce else AeroSapphire,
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
                .testTag("home_profile_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Person,
              contentDescription = "Profile and settings",
              tint = tokens.textPrimary,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      // Aero Glass Link Bar + Full-Width Glossy Paste Link Button (Bulk removed)
      item {
        GlassCard(elevated = true, cornerRadius = 20.dp) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                  imageVector = Icons.Rounded.Search,
                  contentDescription = null,
                  tint = AeroAqua,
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
                      onSubmitSearchOrLink()
                    },
                    modifier = Modifier.testTag("submit_search_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Download,
                      contentDescription = "Analyze link or search",
                      tint = AeroAqua,
                    )
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = AeroAqua,
                  unfocusedBorderColor = tokens.borderSubtle,
                  focusedContainerColor = tokens.glassTop.copy(alpha = if (tokens.isDark) 0.16f else 0.72f),
                  unfocusedContainerColor = tokens.glassBottom.copy(alpha = if (tokens.isDark) 0.25f else 0.55f),
                  focusedTextColor = tokens.textPrimary,
                  unfocusedTextColor = tokens.textPrimary,
                  cursorColor = AeroAqua,
                ),
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
              keyboardActions =
                KeyboardActions(
                  onSearch = {
                    keyboard?.hide()
                    onSubmitSearchOrLink()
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
                  onSubmitSearchOrLink()
                } else {
                  onShowMessage("Clipboard is empty. Copy a video link first.")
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

      // Supported Platform Shortcuts
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Supported Platforms",
            style = MaterialTheme.typography.titleMedium,
            color = tokens.textPrimary,
            fontWeight = FontWeight.SemiBold,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            shortcuts.forEach { shortcut ->
              GlassCard(
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                onClick = { onOpenPlatformInBrowser(shortcut.platform.homeUrl) },
                modifier = Modifier.testTag("platform_shortcut_${shortcut.platform.name}"),
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.widthIn(min = 66.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(40.dp)
                        .clip(CircleShape)
                        .background(shortcut.tint.copy(alpha = 0.20f))
                        .border(1.dp, shortcut.tint.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = shortcut.icon,
                      contentDescription = shortcut.label,
                      tint = shortcut.tint,
                      modifier = Modifier.size(22.dp),
                    )
                  }
                  Text(
                    text = shortcut.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }

      // Trending / Search Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text =
              if (uiState.searchQueryActive) "Search Results"
              else "Trending & Recommended",
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary,
          )
          if (uiState.searchQueryActive) {
            GlassActionChip(
              text = "Trending",
              onClick = onClearSearch,
              accentColor = AeroAqua,
            )
          } else {
            IconButton(onClick = onRetryTrending) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Refresh trending feed",
                tint = tokens.textSecondary,
              )
            }
          }
        }
      }

      // Feed Content
      if ((uiState.isTrendingLoading && !uiState.searchQueryActive) || uiState.isSearching) {
        item {
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CircularProgressIndicator(
                color = AeroAqua,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(24.dp),
              )
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = if (uiState.isSearching) "Searching videos…" else "Loading trending videos…",
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textPrimary,
              )
            }
          }
        }
      } else if (feedList.isEmpty()) {
        item {
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = AeroAqua,
                modifier = Modifier.size(36.dp),
              )
              Text(
                text =
                  if (uiState.searchQueryActive) "No matching videos found"
                  else uiState.trendingError ?: "No trending videos loaded",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassActionChip(
                  text = "Retry",
                  onClick =
                    if (uiState.searchQueryActive) onSubmitSearchOrLink else onRetryTrending,
                )
                GlassActionChip(
                  text = "Open Browser",
                  selected = true,
                  accentColor = AeroSapphire,
                  onClick = {
                    val q = uiState.urlInput.trim()
                    val target =
                      if (q.isNotBlank()) "https://www.google.com/search?q=${android.net.Uri.encode(q)}"
                      else "https://m.youtube.com"
                    onOpenPlatformInBrowser(target)
                  },
                )
              }
            }
          }
        }
      } else {
        items(feedList, key = { it.id }) { item ->
          TrendingVideoCard(
            item = item,
            onClick = { onAnalyzeDirectUrl(item.sourceUrl) },
          )
        }
      }
    }
  }
}

@Composable
private fun TrendingVideoCard(
  item: TrendingVideoItem,
  onClick: () -> Unit,
) {
  val tokens = YodaTheme.glass
  GlassCard(
    cornerRadius = 18.dp,
    contentPadding = PaddingValues(10.dp),
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("trending_card_${item.id}"),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.bgTop)
      ) {
        AsyncImage(
          model = item.thumbnailUrl,
          contentDescription = item.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                )
              )
        )
        if (item.durationSeconds > 0) {
          GlassBadge(
            text = Formatters.formatDuration(item.durationSeconds),
            accentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
          )
        }
        GlassBadge(
          text = item.platform.displayName,
          accentColor = AeroSapphire,
          modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = tokens.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(2.dp))
          val sub =
            listOf(item.author, item.viewsLabel).filter { it.isNotBlank() }.joinToString(" · ")
          Text(
            text = sub,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Box(
          modifier =
            Modifier.size(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(BrandGradientBrush)
              .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Download,
            contentDescription = "Download ${item.title}",
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }
  }
}
