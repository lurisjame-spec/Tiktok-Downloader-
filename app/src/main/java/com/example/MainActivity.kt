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
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.VideoLibrary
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.components.PrismAtmosphericBackdrop
import com.example.ui.screens.BuildInfoScreen
import com.example.ui.screens.DownloaderScreen
import com.example.ui.screens.HistoryVaultScreen
import com.example.ui.screens.QueueManagerScreen
import com.example.ui.theme.GlassBorderHighlight
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PrismCoral
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.YodaSaveTheme
import com.example.ui.viewmodel.DownloaderViewModel
import com.example.ui.viewmodel.QueueViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data object DownloaderRoute

@Serializable data object QueueRoute

@Serializable data object VaultRoute

@Serializable data object InfoRoute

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
      YodaSaveTheme {
        val downloaderViewModel: DownloaderViewModel = viewModel()
        val queueViewModel: QueueViewModel = viewModel()
        val pendingShared by incomingSharedText.collectAsStateWithLifecycle()

        LaunchedEffect(pendingShared) {
          pendingShared?.let { shared ->
            downloaderViewModel.onSharedTextReceived(shared)
            incomingSharedText.value = null
          }
        }

        YodaSaveApp(viewModel = downloaderViewModel, queueViewModel = queueViewModel)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    extractSharedIntentText(intent)?.let { incomingSharedText.value = it }
  }

  private fun extractSharedIntentText(intent: Intent?): String? {
    if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
      return intent.getStringExtra(Intent.EXTRA_TEXT)
    }
    return null
  }
}

@Composable
fun YodaSaveApp(viewModel: DownloaderViewModel, queueViewModel: QueueViewModel) {
  val context = LocalContext.current
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  val notificationLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

  val requestNotificationsIfNeeded = {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val historyItems by viewModel.filteredHistory.collectAsStateWithLifecycle()
  val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
  val totalSavedCount by viewModel.totalSavedCount.collectAsStateWithLifecycle()

  val queueTasks by queueViewModel.filteredTasks.collectAsStateWithLifecycle()
  val queueMetrics by queueViewModel.metrics.collectAsStateWithLifecycle()
  val queueSettings by queueViewModel.settings.collectAsStateWithLifecycle()
  val networkState by queueViewModel.networkState.collectAsStateWithLifecycle()
  val queueExtras by queueViewModel.extras.collectAsStateWithLifecycle()

  val destinations = remember {
    listOf(
      NavDestinationItem(
        route = DownloaderRoute,
        labelRes = R.string.nav_downloader,
        selectedIcon = Icons.Rounded.Download,
        unselectedIcon = Icons.Outlined.Download,
        testTag = "nav_downloader",
      ),
      NavDestinationItem(
        route = QueueRoute,
        labelRes = R.string.nav_queue,
        selectedIcon = Icons.AutoMirrored.Rounded.QueueMusic,
        unselectedIcon = Icons.AutoMirrored.Outlined.QueueMusic,
        testTag = "nav_queue",
      ),
      NavDestinationItem(
        route = VaultRoute,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.VideoLibrary,
        unselectedIcon = Icons.Outlined.VideoLibrary,
        testTag = "nav_vault",
      ),
      NavDestinationItem(
        route = InfoRoute,
        labelRes = R.string.nav_info,
        selectedIcon = Icons.Rounded.Info,
        unselectedIcon = Icons.Outlined.Info,
        testTag = "nav_info",
      ),
    )
  }

  val navigateTo: (Any) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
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
              containerColor = ObsidianSurface.copy(alpha = 0.72f),
              modifier = Modifier.fillMaxHeight().border(0.75.dp, GlassBorderSubtle),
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
                      selectedTextColor = Color.White,
                      indicatorColor = Color.White.copy(alpha = 0.16f),
                      unselectedIconColor = TextMuted,
                      unselectedTextColor = TextMuted,
                    ),
                  icon = {
                    NavItemIcon(
                      item = item,
                      selected = selected,
                      badgeCount =
                        when (item.route) {
                          QueueRoute -> queueMetrics.remainingCount
                          VaultRoute -> totalSavedCount
                          else -> 0
                        },
                      badgeColor = if (item.route == QueueRoute) PrismCoral else PrismCyan,
                    )
                  },
                  label = { Text(text = stringResource(item.labelRes)) },
                )
              }
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            NavHost(navController = navController, startDestination = DownloaderRoute) {
              composable<DownloaderRoute> {
                DownloaderScreen(
                  uiState = uiState,
                  onUrlChanged = viewModel::onUrlChanged,
                  onClearUrl = viewModel::clearUrl,
                  onAnalyzeClick = { viewModel.analyzeLink(autoDownloadBestHd = false) },
                  onOneClickDownload = { viewModel.analyzeLink(autoDownloadBestHd = true) },
                  onToggleWatermarkFree = viewModel::toggleWatermarkPreference,
                  onSelectFormat = viewModel::selectFormat,
                  onTogglePreviewPlayer = viewModel::toggleInlinePreview,
                  onStartDownload = { viewModel.startDownload() },
                  onCancelDownload = viewModel::cancelDownload,
                  onRetryDownload = viewModel::retryDownload,
                  onResetDownload = viewModel::resetDownloadState,
                  onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                )
              }

              composable<QueueRoute> {
                QueueManagerScreen(
                  tasks = queueTasks,
                  metrics = queueMetrics,
                  settings = queueSettings,
                  networkState = networkState,
                  extras = queueExtras,
                  onSelectFilter = queueViewModel::selectFilter,
                  onBulkTextChanged = queueViewModel::updateBulkInputText,
                  onSelectBulkFormat = queueViewModel::selectBulkFormat,
                  onToggleBulkWatermarkFree = queueViewModel::toggleBulkWatermarkFree,
                  onImportBulkText = {
                    requestNotificationsIfNeeded()
                    queueViewModel.enqueueFromBulkText(autoStart = true)
                  },
                  onImportTxtUri = { uri ->
                    requestNotificationsIfNeeded()
                    queueViewModel.importFromTxtFile(uri, autoStart = true)
                  },
                  onClearImportBanner = queueViewModel::clearImportFeedback,
                  onStartOrResumeAll = {
                    requestNotificationsIfNeeded()
                    queueViewModel.startOrResumeQueue()
                  },
                  onPauseAll = queueViewModel::pauseAll,
                  onRetryAllFailed = {
                    requestNotificationsIfNeeded()
                    queueViewModel.retryAllFailed()
                  },
                  onClearFinished = queueViewModel::clearFinished,
                  onClearAll = queueViewModel::clearAll,
                  onPauseTask = queueViewModel::pauseTask,
                  onResumeTask = { id ->
                    requestNotificationsIfNeeded()
                    queueViewModel.resumeTask(id)
                  },
                  onRetryTask = { id ->
                    requestNotificationsIfNeeded()
                    queueViewModel.retryTask(id)
                  },
                  onCancelTask = queueViewModel::cancelTask,
                  onToggleAutoOptimize = queueViewModel::setAutoOptimizeNetwork,
                  onChangeManualConcurrency = queueViewModel::setManualConcurrency,
                  onChangeThreads = queueViewModel::setSpeedBoostThreads,
                  onToggleWifiOnly = queueViewModel::setWifiOnly,
                  onToggleAutoRetry = queueViewModel::setAutoRetry,
                )
              }

              composable<VaultRoute> {
                HistoryVaultScreen(
                  items = historyItems,
                  currentFilter = historyFilter,
                  activePreviewMediaUri = uiState.activePreviewMediaUri,
                  activePreviewTitle = uiState.activePreviewTitle,
                  onSelectFilter = viewModel::setHistoryFilter,
                  onPlayItem = viewModel::openVaultPlayer,
                  onClosePlayer = viewModel::closeVaultPlayer,
                  onDeleteItem = viewModel::deleteHistoryItem,
                  onClearHistory = viewModel::clearHistory,
                  onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                )
              }

              composable<InfoRoute> {
                BuildInfoScreen(totalSavedCount = totalSavedCount)
              }
            }
          }
        }

        // Floating iPhone Frosted Glass Bottom Pill Dock
        if (!useRail) {
          FloatingGlassTabBar(
            destinations = destinations,
            currentDestination = currentDestination,
            queueRemaining = queueMetrics.remainingCount,
            savedCount = totalSavedCount,
            onNavigate = navigateTo,
            modifier =
              Modifier.align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun FloatingGlassTabBar(
  destinations: List<NavDestinationItem>,
  currentDestination: androidx.navigation.NavDestination?,
  queueRemaining: Int,
  savedCount: Int,
  onNavigate: (Any) -> Unit,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(32.dp)
  Row(
    modifier =
      modifier
        .widthIn(max = 460.dp)
        .fillMaxWidth()
        .clip(shape)
        .background(
          Brush.verticalGradient(
            listOf(Color(0xD91A2030), Color(0xE6111521))
          )
        )
        .border(
          width = 0.85.dp,
          brush = Brush.verticalGradient(listOf(GlassBorderHighlight, GlassBorderSubtle)),
          shape = shape,
        )
        .padding(horizontal = 8.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    destinations.forEach { item ->
      val selected = currentDestination?.hasRoute(item.route::class) == true
      val pillShape = RoundedCornerShape(24.dp)
      val badgeCount =
        when (item.route) {
          QueueRoute -> queueRemaining
          VaultRoute -> savedCount
          else -> 0
        }

      Column(
        modifier =
          Modifier.weight(1f)
            .heightIn(min = 48.dp)
            .clip(pillShape)
            .background(if (selected) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = ripple(color = Color.White.copy(alpha = 0.2f)),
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
          badgeColor = if (item.route == QueueRoute) PrismCoral else PrismCyan,
        )
        Text(
          text = stringResource(item.labelRes),
          style = MaterialTheme.typography.labelSmall,
          color = if (selected) Color.White else TextMuted,
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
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
) {
  val iconVector = if (selected) item.selectedIcon else item.unselectedIcon
  val iconTint = if (selected) Color.White else TextPrimary.copy(alpha = 0.55f)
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
