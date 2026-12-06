package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.BrowsingHistoryEntity
import com.example.ui.components.GlassActionChip
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.PrismPrimaryButton
import com.example.ui.theme.BrandGradientBrush
import com.example.ui.theme.SnapOrange
import com.example.ui.theme.SnapPurple
import com.example.ui.theme.SnapRed
import com.example.ui.theme.YodaTheme
import com.example.util.Formatters
import java.net.URLEncoder

private data class QuickSite(
  val title: String,
  val url: String,
  val icon: ImageVector,
  val accent: Color,
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
  initialTargetUrl: String?,
  onConsumeTargetUrl: () -> Unit,
  browsingHistory: List<BrowsingHistoryEntity>,
  onRecordVisit: (url: String, title: String) -> Unit,
  onDeleteHistoryItem: (Long) -> Unit,
  onClearBrowsingHistory: () -> Unit,
  onDownloadDetectedMedia: (pageUrl: String, pageTitle: String, detectedStreams: List<String>) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = YodaTheme.glass
  val context = LocalContext.current
  val keyboard = LocalSoftwareKeyboardController.current

  var addressInput by remember { mutableStateOf("") }
  var activeUrl by remember { mutableStateOf<String?>(null) }
  var currentTitle by remember { mutableStateOf("") }
  var loadProgress by remember { mutableIntStateOf(0) }
  var isLoading by remember { mutableStateOf(false) }
  var canGoBack by remember { mutableStateOf(false) }
  var showHistorySheet by remember { mutableStateOf(false) }
  val detectedVideoUrls = remember { mutableStateListOf<String>() }

  val webViewRef = remember { mutableStateOf<WebView?>(null) }

  val navigateToUrl: (String) -> Unit = { rawInput ->
    val trimmed = rawInput.trim()
    val resolved =
      when {
        trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
        trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
        else -> "https://www.google.com/search?q=${URLEncoder.encode(trimmed, "UTF-8")}"
      }
    detectedVideoUrls.clear()
    addressInput = resolved
    activeUrl = resolved
    showHistorySheet = false
    webViewRef.value?.loadUrl(resolved)
  }

  LaunchedEffect(initialTargetUrl) {
    if (!initialTargetUrl.isNullOrBlank()) {
      navigateToUrl(initialTargetUrl)
      onConsumeTargetUrl()
    }
  }

  BackHandler(enabled = activeUrl != null && (canGoBack || showHistorySheet)) {
    when {
      showHistorySheet -> showHistorySheet = false
      webViewRef.value?.canGoBack() == true -> webViewRef.value?.goBack()
      else -> {
        activeUrl = null
        addressInput = ""
        detectedVideoUrls.clear()
      }
    }
  }

  val quickSites = remember {
    listOf(
      QuickSite("YouTube", "https://m.youtube.com", Icons.Rounded.PlayCircleFilled, SnapRed),
      QuickSite("TikTok", "https://www.tiktok.com", Icons.Rounded.MusicNote, Color(0xFF25F4EE)),
      QuickSite("Facebook", "https://m.facebook.com", Icons.Rounded.ThumbUp, Color(0xFF1877F2)),
      QuickSite("Instagram", "https://www.instagram.com", Icons.Rounded.CameraAlt, SnapOrange),
      QuickSite("Google", "https://www.google.com", Icons.Rounded.Public, SnapPurple),
      QuickSite("Vimeo", "https://vimeo.com/watch", Icons.Rounded.VideoLibrary, Color(0xFF1AB7EA)),
    )
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Top Address & Search Bar
      GlassCard(
        elevated = true,
        cornerRadius = 0.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            IconButton(
              onClick = {
                if (webViewRef.value?.canGoBack() == true) {
                  webViewRef.value?.goBack()
                } else {
                  activeUrl = null
                  addressInput = ""
                  detectedVideoUrls.clear()
                }
              },
              enabled = activeUrl != null,
              modifier = Modifier.size(44.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = if (activeUrl != null) tokens.textPrimary else tokens.textMuted,
              )
            }

            IconButton(
              onClick = {
                activeUrl = null
                addressInput = ""
                showHistorySheet = false
                detectedVideoUrls.clear()
              },
              modifier = Modifier.size(44.dp).testTag("browser_home_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Home,
                contentDescription = "Browser start page",
                tint = tokens.textPrimary,
              )
            }

            OutlinedTextField(
              value = addressInput,
              onValueChange = { addressInput = it },
              modifier = Modifier.weight(1f).testTag("browser_address_bar"),
              placeholder = {
                Text(
                  text = "Search or enter URL…",
                  color = tokens.textMuted,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.Search,
                  contentDescription = null,
                  tint = SnapOrange,
                  modifier = Modifier.size(18.dp),
                )
              },
              trailingIcon = {
                if (addressInput.isNotBlank()) {
                  IconButton(onClick = { addressInput = "" }) {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = "Clear address",
                      tint = tokens.textSecondary,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(999.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = SnapOrange,
                  unfocusedBorderColor = tokens.borderSubtle,
                  focusedContainerColor = tokens.glassTop,
                  unfocusedContainerColor = tokens.glassBottom,
                  focusedTextColor = tokens.textPrimary,
                  unfocusedTextColor = tokens.textPrimary,
                ),
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
              keyboardActions =
                KeyboardActions(
                  onGo = {
                    keyboard?.hide()
                    if (addressInput.isNotBlank()) navigateToUrl(addressInput)
                  }
                ),
            )

            if (activeUrl != null) {
              IconButton(
                onClick = { webViewRef.value?.reload() },
                modifier = Modifier.size(44.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = "Reload page",
                  tint = tokens.textPrimary,
                )
              }
            }

            IconButton(
              onClick = { showHistorySheet = !showHistorySheet },
              modifier = Modifier.size(44.dp).testTag("browser_history_toggle"),
            ) {
              Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = "Browsing history",
                tint = if (showHistorySheet) SnapOrange else tokens.textPrimary,
              )
            }
          }

          if (isLoading && loadProgress in 1..99) {
            LinearProgressIndicator(
              progress = { loadProgress / 100f },
              modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(999.dp)),
              color = SnapOrange,
              trackColor = tokens.trackColor,
            )
          }
        }
      }

      // Main Browser Viewport or Start Page / History
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (activeUrl == null || showHistorySheet) {
          BrowserStartAndHistoryPage(
            quickSites = quickSites,
            browsingHistory = browsingHistory,
            onOpenSite = { url -> navigateToUrl(url) },
            onDeleteHistory = onDeleteHistoryItem,
            onClearHistory = onClearBrowsingHistory,
          )
        } else {
          AndroidView(
            modifier = Modifier.fillMaxSize().padding(bottom = 80.dp),
            factory = { ctx ->
              WebView(ctx).apply {
                layoutParams =
                  ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                  )
                settings.apply {
                  javaScriptEnabled = true
                  domStorageEnabled = true
                  mediaPlaybackRequiresUserGesture = false
                  useWideViewPort = true
                  loadWithOverviewMode = true
                  mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                  userAgentString =
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                }

                webChromeClient =
                  object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                      loadProgress = newProgress
                      isLoading = newProgress < 100
                    }

                    override fun onReceivedTitle(view: WebView?, title: String?) {
                      if (!title.isNullOrBlank()) currentTitle = title
                    }
                  }

                webViewClient =
                  object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                      if (!url.isNullOrBlank()) {
                        addressInput = url
                        activeUrl = url
                        detectedVideoUrls.clear()
                      }
                      isLoading = true
                      canGoBack = view?.canGoBack() == true
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                      isLoading = false
                      canGoBack = view?.canGoBack() == true
                      if (!url.isNullOrBlank()) {
                        addressInput = url
                        val pageTitle = view?.title?.takeIf { it.isNotBlank() } ?: url
                        currentTitle = pageTitle
                        onRecordVisit(url, pageTitle)
                        // Scan DOM for HTML5 video/source tags
                        view?.evaluateJavascript(
                          """
                          (function() {
                            var urls = [];
                            document.querySelectorAll('video, source').forEach(function(el) {
                              var src = el.currentSrc || el.src;
                              if (src && src.indexOf('http') === 0) urls.push(src);
                            });
                            return JSON.stringify(urls);
                          })();
                          """.trimIndent()
                        ) { json ->
                          val cleanJson = json?.trim('"')?.replace("\\\"", "\"")
                          if (!cleanJson.isNullOrBlank() && cleanJson.startsWith("[")) {
                            runCatching {
                              val arr = org.json.JSONArray(cleanJson)
                              for (i in 0 until arr.length()) {
                                val found = arr.optString(i)
                                if (found.startsWith("http") && !detectedVideoUrls.contains(found)) {
                                  detectedVideoUrls.add(found)
                                }
                              }
                            }
                          }
                        }
                      }
                    }

                    override fun shouldInterceptRequest(
                      view: WebView?,
                      request: WebResourceRequest?,
                    ): WebResourceResponse? {
                      val reqUrl = request?.url?.toString() ?: return null
                      if (isLikelyVideoOrAudioStream(reqUrl)) {
                        post {
                          if (!detectedVideoUrls.contains(reqUrl) && detectedVideoUrls.size < 20) {
                            detectedVideoUrls.add(reqUrl)
                          }
                        }
                      }
                      return super.shouldInterceptRequest(view, request)
                    }
                  }

                activeUrl?.let { loadUrl(it) }
                webViewRef.value = this
              }
            },
            update = { webView ->
              webViewRef.value = webView
            },
          )

          DisposableEffect(Unit) {
            onDispose {
              webViewRef.value?.stopLoading()
              webViewRef.value?.destroy()
              webViewRef.value = null
            }
          }

          // Floating Video Link Detection Download Pill
          androidx.compose.animation.AnimatedVisibility(
            visible = activeUrl != null && !showHistorySheet,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier =
              Modifier.align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 96.dp),
          ) {
            val count = detectedVideoUrls.size
            PrismPrimaryButton(
              text = if (count > 0) "Download ($count)" else "Download Video",
              pulse = count > 0,
              onClick = {
                val url = activeUrl ?: return@PrismPrimaryButton
                onDownloadDetectedMedia(url, currentTitle, detectedVideoUrls.toList())
              },
              modifier = Modifier.testTag("browser_download_fab"),
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.Download,
                  contentDescription = "Download detected video",
                  tint = Color.White,
                  modifier = Modifier.size(20.dp),
                )
              },
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrowserStartAndHistoryPage(
  quickSites: List<QuickSite>,
  browsingHistory: List<BrowsingHistoryEntity>,
  onOpenSite: (String) -> Unit,
  onDeleteHistory: (Long) -> Unit,
  onClearHistory: () -> Unit,
) {
  val tokens = YodaTheme.glass
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Quick Access Sites",
          style = MaterialTheme.typography.titleLarge,
          color = tokens.textPrimary,
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          quickSites.forEach { site ->
            GlassCard(
              cornerRadius = 20.dp,
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
              onClick = { onOpenSite(site.url) },
              modifier = Modifier.testTag("browser_quick_${site.title}"),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(34.dp)
                      .clip(CircleShape)
                      .background(site.accent.copy(alpha = 0.16f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = site.icon,
                    contentDescription = site.title,
                    tint = site.accent,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Text(
                  text = site.title,
                  style = MaterialTheme.typography.labelLarge,
                  color = tokens.textPrimary,
                )
              }
            }
          }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Browsing History",
          style = MaterialTheme.typography.titleLarge,
          color = tokens.textPrimary,
        )
        if (browsingHistory.isNotEmpty()) {
          IconButton(onClick = onClearHistory, modifier = Modifier.size(48.dp)) {
            Icon(
              imageVector = Icons.Rounded.DeleteSweep,
              contentDescription = "Clear browsing history",
              tint = tokens.textSecondary,
            )
          }
        }
      }
    }

    if (browsingHistory.isEmpty()) {
      item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.History,
              contentDescription = null,
              tint = SnapOrange,
            )
            Column {
              Text(
                text = "No Browsing History Yet",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
              )
              Text(
                text = "Open any site above. Playable videos are detected automatically.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
              )
            }
          }
        }
      }
    } else {
      items(browsingHistory, key = { it.id }) { entry ->
        GlassCard(
          cornerRadius = 18.dp,
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
          onClick = { onOpenSite(entry.url) },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${entry.domain} · ${Formatters.formatTimestamp(entry.visitedAt)}",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(
              onClick = { onDeleteHistory(entry.id) },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete history entry",
                tint = tokens.textMuted,
              )
            }
          }
        }
      }
    }
  }
}

private fun isLikelyVideoOrAudioStream(rawUrl: String): Boolean {
  val lower = rawUrl.lowercase()
  if (lower.endsWith(".js") || lower.endsWith(".css") || lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".webp") || lower.endsWith(".svg") || lower.endsWith(".woff2")) {
    return false
  }
  return lower.contains(".mp4") ||
    lower.contains(".webm") ||
    lower.contains(".mov") ||
    lower.contains(".mkv") ||
    lower.contains(".mp3") ||
    lower.contains(".m4a") ||
    (lower.contains("videoplayback") && lower.contains("mime=video")) ||
    (lower.contains("fbcdn.net") && lower.contains(".mp4")) ||
    (lower.contains("cdninstagram.com") && lower.contains(".mp4")) ||
    (lower.contains("tiktokcdn") && lower.contains("video"))
}
