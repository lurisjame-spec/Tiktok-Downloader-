package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.AeroSplashOverlay
import com.example.ui.components.BuiltInMediaPlayerDialog
import com.example.ui.components.PrismAtmosphericBackdrop
import com.example.ui.screens.DownloadSheetDialog
import com.example.ui.screens.DownloadsManagerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import android.net.Uri
import android.provider.OpenableColumns
import com.example.ui.theme.YodaSaveTheme
import com.example.ui.theme.YodaTheme
import com.example.ui.viewmodel.DownloaderViewModel
import com.example.ui.viewmodel.QueueViewModel
import com.example.util.openInSystemPlayer
import com.example.util.shareMediaUri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute

@Serializable data object DownloadsRoute

@Serializable data object SettingsRoute

private data class NavDestinationItem(
  val route: Any,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

class MainActivity : ComponentActivity() {
  private val incomingSharedText = MutableStateFlow<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    extractSharedIntentText(intent)?.let { incomingSharedText.value = it }

    setContent {
      val downloaderViewModel: DownloaderViewModel = viewModel()
      val queueViewModel: QueueViewModel = viewModel()
      val appSettings by downloaderViewModel.appSettings.collectAsStateWithLifecycle()
      val pendingShared by incomingSharedText.collectAsStateWithLifecycle()

      LaunchedEffect(pendingShared) {
        pendingShared?.let { shared ->
          downloaderViewModel.onSharedTextReceived(shared)
          incomingSharedText.value = null
        }
      }

      YodaSaveTheme(
        themeStyle = appSettings.themeStyle,
        customPalette = appSettings.customPalette,
      ) {
        YodaSaveApp(viewModel = downloaderViewModel, queueViewModel = queueViewModel)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    extractSharedIntentText(intent)?.let { incomingSharedText.value = it }
  }

  private fun extractSharedIntentText(intent: Intent?): String? {
    return runCatching {
      if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
        intent.getStringExtra(Intent.EXTRA_TEXT)
      } else null
    }.getOrNull()
  }
}

@Composable
fun YodaSaveApp(viewModel: DownloaderViewModel, queueViewModel: QueueViewModel) {
  val context = LocalContext.current
  val tokens = YodaTheme.glass
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  var showSplash by rememberSaveable { mutableStateOf(true) }

  val notificationLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

  val showMessage: (String) -> Unit = { msg ->
    scope.launch { snackbarHostState.showSnackbar(msg) }
  }

  // Zero-permission SAF media picker (Google Play policy compliant — no broad storage permissions)
  val deviceMediaPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
      if (uri != null) {
        runCatching {
          context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
          )
        }
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
        val displayName =
          runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
              ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
              }
          }.getOrNull()
        val isImage = mime.startsWith("image/") ||
          displayName?.lowercase()?.let {
            it.endsWith(".jpg") || it.endsWith(".jpeg") || it.endsWith(".png") || it.endsWith(".webp")
          } == true
        val isAudio = !isImage && (mime.startsWith("audio/") ||
          displayName?.lowercase()?.let {
            it.endsWith(".mp3") || it.endsWith(".m4a") || it.endsWith(".wav") || it.endsWith(".ogg")
          } == true)
        viewModel.openDeviceMedia(
          mediaUri = uri.toString(),
          title = displayName ?: if (isImage) "Device Image" else if (isAudio) "Device Audio" else "Device Video",
          isAudio = isAudio,
          isImage = isImage,
          mimeType = mime.ifBlank { if (isImage) "image/*" else if (isAudio) "audio/*" else "video/*" },
        )
      }
    }

  val openDeviceMediaPicker: () -> Unit = {
    runCatching {
      deviceMediaPickerLauncher.launch(arrayOf("video/*", "image/*", "audio/*"))
    }.onFailure {
      showMessage("Unable to open device media picker on this device.")
    }
  }

  val requestNotificationsIfNeeded = {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      runCatching {
        val granted =
          ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
          notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
      }
    }
  }

  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
  val recentSavedHistory by viewModel.recentSavedHistory.collectAsStateWithLifecycle()
  val historyItems by viewModel.filteredHistory.collectAsStateWithLifecycle()
  val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
  val totalSavedCount by viewModel.totalSavedCount.collectAsStateWithLifecycle()

  val queueTasks by queueViewModel.filteredTasks.collectAsStateWithLifecycle()
  val queueMetrics by queueViewModel.metrics.collectAsStateWithLifecycle()
  val queueSettings by queueViewModel.settings.collectAsStateWithLifecycle()
  val networkState by queueViewModel.networkState.collectAsStateWithLifecycle()

  val destinations = remember {
    listOf(
      NavDestinationItem(
        route = HomeRoute,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home",
      ),
      NavDestinationItem(
        route = DownloadsRoute,
        labelRes = R.string.nav_downloads,
        selectedIcon = Icons.Rounded.Download,
        unselectedIcon = Icons.Outlined.Download,
        testTag = "nav_downloads",
      ),
      NavDestinationItem(
        route = SettingsRoute,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
      ),
    )
  }

  val navigateTo: (Any) -> Unit = { route ->
    runCatching {
      navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp
    PrismAtmosphericBackdrop()

    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        Row(modifier = Modifier.fillMaxSize()) {
          if (useRail) {
            NavigationRail(
              containerColor = tokens.dockBackgroundTop,
              modifier = Modifier.fillMaxHeight().border(0.9.dp, tokens.borderSubtle),
            ) {
              destinations.forEach { item ->
                val selected = currentDestination?.hasRoute(item.route::class) == true
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateTo(item.route) },
                  modifier = Modifier.testTag(item.testTag),
                  colors =
                    NavigationRailItemDefaults.colors(
                      selectedIconColor = Color.White,
                      selectedTextColor = tokens.textPrimary,
                      indicatorColor = tokens.accentSecondary,
                      unselectedIconColor = tokens.textMuted,
                      unselectedTextColor = tokens.textMuted,
                    ),
                  icon = {
                    NavItemIcon(
                      item = item,
                      selected = selected,
                      badgeCount =
                        if (item.route == DownloadsRoute) queueMetrics.remainingCount else 0,
                      badgeColor = tokens.accentPrimary,
                      unselectedColor = tokens.textMuted,
                    )
                  },
                  label = { Text(text = stringResource(item.labelRes)) },
                )
              }
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            NavHost(
              navController = navController,
              startDestination = HomeRoute,
              enterTransition = {
                fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 18 }
              },
              exitTransition = {
                fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { -it / 18 }
              },
              popEnterTransition = { fadeIn(tween(220)) },
              popExitTransition = { fadeOut(tween(180)) },
            ) {
              composable<HomeRoute> {
                HomeScreen(
                  uiState = uiState,
                  recentDownloads = recentSavedHistory,
                  onUrlChanged = viewModel::onUrlChanged,
                  onClearSearch = viewModel::clearUrl,
                  onSubmitTikTokLink = viewModel::submitTikTokLink,
                  onAnalyzeDirectUrl = { url ->
                    viewModel.analyzeLink(rawInputOverride = url, autoDownloadBestHd = false)
                  },
                  onOpenTikTokExternal = { url ->
                    runCatching {
                      context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(url))
                          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                      )
                    }.onFailure {
                      showMessage("No browser app found to open link.")
                    }
                  },
                  onOpenDeviceMediaPicker = openDeviceMediaPicker,
                  onPlaySavedItem = viewModel::openVaultPlayer,
                  onOpenSettings = { navigateTo(SettingsRoute) },
                  onShowMessage = showMessage,
                )
              }

              composable<DownloadsRoute> {
                DownloadsManagerScreen(
                  tasks = queueTasks,
                  metrics = queueMetrics,
                  settings = queueSettings,
                  networkState = networkState,
                  historyItems = historyItems,
                  historyFilter = historyFilter,
                  onStartOrResumeAll = {
                    if (appSettings.notificationsEnabled) requestNotificationsIfNeeded()
                    queueViewModel.startOrResumeQueue()
                  },
                  onPauseAll = queueViewModel::pauseAll,
                  onRetryAllFailed = {
                    if (appSettings.notificationsEnabled) requestNotificationsIfNeeded()
                    queueViewModel.retryAllFailed()
                  },
                  onClearFinishedTasks = queueViewModel::clearFinished,
                  onPauseTask = queueViewModel::pauseTask,
                  onResumeTask = { id ->
                    if (appSettings.notificationsEnabled) requestNotificationsIfNeeded()
                    queueViewModel.resumeTask(id)
                  },
                  onRetryTask = { id ->
                    if (appSettings.notificationsEnabled) requestNotificationsIfNeeded()
                    queueViewModel.retryTask(id)
                  },
                  onCancelTask = queueViewModel::cancelTask,
                  onSelectHistoryFilter = viewModel::setHistoryFilter,
                  onPlayHistoryItem = viewModel::openVaultPlayer,
                  onDeleteHistoryItem = viewModel::deleteHistoryItem,
                  onClearHistory = viewModel::clearHistory,
                  onOpenDeviceMediaPicker = openDeviceMediaPicker,
                  onShowMessage = showMessage,
                )
              }

              composable<SettingsRoute> {
                SettingsScreen(
                  settings = appSettings,
                  totalSavedCount = totalSavedCount,
                  onSelectThemeStyle = viewModel::setThemeStyle,
                  onUpdateCustomPalette = viewModel::setCustomThemePalette,
                  onToggleEnhanced4kAuto = viewModel::setEnhanced4kAutoMode,
                  onSelectDownloadLocation = viewModel::setDownloadLocation,
                  onSelectDefaultResolution = viewModel::setDefaultResolution,
                  onToggleWifiOnly = viewModel::setWifiOnly,
                  onToggleNotifications = { enabled ->
                    if (enabled) requestNotificationsIfNeeded()
                    viewModel.setNotificationsEnabled(enabled)
                  },
                  onToggleAutoOptimize = queueViewModel::setAutoOptimizeNetwork,
                  onChangeManualConcurrency = queueViewModel::setManualConcurrency,
                )
              }
            }
          }
        }

        if (!useRail) {
          FloatingAeroDockBar(
            destinations = destinations,
            currentDestination = currentDestination,
            queueRemaining = queueMetrics.remainingCount,
            onNavigate = navigateTo,
            modifier =
              Modifier.align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
          )
        }
      }
    }

    // Download Screen Modal Sheet
    DownloadSheetDialog(
      uiState = uiState,
      enhanced4kAuto = appSettings.enhanced4kAutoMode,
      onToggleEnhanced4kAuto = viewModel::setEnhanced4kAutoMode,
      onDismiss = viewModel::dismissDownloadSheet,
      onRetryAnalyze = { viewModel.analyzeLink(autoDownloadBestHd = false) },
      onOpenExternalUrl = { url ->
        viewModel.dismissDownloadSheet()
        runCatching {
          context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
              .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          )
        }.onFailure {
          showMessage("No browser app found to open link.")
        }
      },
      onToggleWatermarkFree = viewModel::toggleWatermarkPreference,
      onSelectFormat = viewModel::selectFormat,
      onTogglePreviewPlayer = viewModel::toggleInlinePreview,
      onStartDownload = { urlOverride -> viewModel.startDownload(streamUrlOverride = urlOverride) },
      onDownloadAllImages = viewModel::downloadAllImages,
      onAddToQueue = {
        if (appSettings.notificationsEnabled) requestNotificationsIfNeeded()
        viewModel.addToDownloadQueue { added ->
          viewModel.dismissDownloadSheet()
          showMessage(if (added) "Added to Download List" else "Already in download list")
          navigateTo(DownloadsRoute)
        }
      },
      onCancelDownload = viewModel::cancelDownload,
      onRetryDownload = viewModel::retryDownload,
      onResetDownload = viewModel::resetDownloadState,
      onPlayBuiltIn = { uri, title, format, coverUrl ->
        viewModel.openBuiltInPlayer(uri, title, format, coverUrl)
      },
      onShowMessage = showMessage,
    )

    // Root-level Full-Screen Animated Built-in Media Player Dialog (video, image & audio)
    uiState.activePreviewMediaUri?.let { mediaUri ->
      val currentIndex = recentSavedHistory.indexOfFirst { it.mediaUri == mediaUri }
      val playlistBadge =
        if (currentIndex >= 0 && recentSavedHistory.size > 1) {
          "${currentIndex + 1}/${recentSavedHistory.size}"
        } else null
      val onPrev: (() -> Unit)? =
        if (currentIndex > 0) {
          { viewModel.playAdjacentSavedMedia(-1) }
        } else null
      val onNext: (() -> Unit)? =
        if (currentIndex >= 0 && currentIndex < recentSavedHistory.lastIndex) {
          { viewModel.playAdjacentSavedMedia(1) }
        } else null

      BuiltInMediaPlayerDialog(
        mediaUri = mediaUri,
        title = uiState.activePreviewTitle ?: "Saved Media",
        isAudio = uiState.activePreviewIsAudio,
        isImage = uiState.activePreviewIsImage,
        coverUrl = uiState.activePreviewCoverUrl,
        formatLabel = uiState.activePreviewFormatLabel,
        mimeTypeHint = uiState.activePreviewMimeType,
        playlistBadge = playlistBadge,
        onPrevious = onPrev,
        onNext = onNext,
        onClose = viewModel::closeVaultPlayer,
        onOpenExternal = { openInSystemPlayer(context, mediaUri, showMessage) },
        onShare = {
          shareMediaUri(context, mediaUri, uiState.activePreviewMimeType, showMessage)
        },
      )
    }

    // Opening Aero Glass Logo Animation Overlay
    AeroSplashOverlay(
      visible = showSplash,
      onFinished = { showSplash = false },
    )
  }
}

@Composable
private fun FloatingAeroDockBar(
  destinations: List<NavDestinationItem>,
  currentDestination: androidx.navigation.NavDestination?,
  queueRemaining: Int,
  onNavigate: (Any) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = YodaTheme.glass
  val shape = RoundedCornerShape(20.dp)
  Row(
    modifier =
      modifier
        .widthIn(max = 520.dp)
        .fillMaxWidth()
        .clip(shape)
        .background(
          Brush.verticalGradient(listOf(tokens.dockBackgroundTop, tokens.dockBackgroundBottom))
        )
        .drawWithContent {
          drawRect(
            brush =
              Brush.verticalGradient(
                listOf(Color.White.copy(alpha = if (tokens.isDark) 0.24f else 0.72f), Color.Transparent)
              ),
            size = Size(size.width, size.height * 0.42f),
          )
          drawContent()
        }
        .border(
          width = 1.dp,
          brush = Brush.verticalGradient(listOf(tokens.borderHighlight, tokens.borderSubtle)),
          shape = shape,
        )
        .padding(horizontal = 8.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    destinations.forEach { item ->
      val selected = currentDestination?.hasRoute(item.route::class) == true
      val pillShape = RoundedCornerShape(14.dp)
      val badgeCount = if (item.route == DownloadsRoute) queueRemaining else 0

      val itemBg =
        if (selected) {
          Modifier.background(tokens.brandGradientBrush)
            .border(0.9.dp, Color.White.copy(alpha = 0.7f), pillShape)
        } else {
          Modifier.background(Color.Transparent)
        }

      Column(
        modifier =
          Modifier.weight(1f)
            .heightIn(min = 48.dp)
            .clip(pillShape)
            .then(itemBg)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = ripple(color = tokens.accentPrimary.copy(alpha = 0.25f)),
              onClick = { onNavigate(item.route) },
            )
            .padding(vertical = 6.dp)
            .testTag(item.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        NavItemIcon(
          item = item,
          selected = selected,
          badgeCount = badgeCount,
          badgeColor = tokens.accentPrimary,
          unselectedColor = tokens.textMuted,
        )
        Text(
          text = stringResource(item.labelRes),
          style = MaterialTheme.typography.labelSmall,
          color = if (selected) Color.White else tokens.textMuted,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun NavItemIcon(
  item: NavDestinationItem,
  selected: Boolean,
  badgeCount: Int,
  badgeColor: Color,
  unselectedColor: Color,
) {
  val iconVector = if (selected) item.selectedIcon else item.unselectedIcon
  val iconTint = if (selected) Color.White else unselectedColor
  if (badgeCount > 0) {
    BadgedBox(
      badge = {
        Badge(containerColor = badgeColor, contentColor = Color.White) {
          Text(text = if (badgeCount > 99) "99+" else badgeCount.toString())
        }
      }
    ) {
      Icon(
        imageVector = iconVector,
        contentDescription = stringResource(item.labelRes),
        tint = iconTint,
        modifier = Modifier.size(22.dp),
      )
    }
  } else {
    Icon(
      imageVector = iconVector,
      contentDescription = stringResource(item.labelRes),
      tint = iconTint,
      modifier = Modifier.size(22.dp),
    )
  }
}
