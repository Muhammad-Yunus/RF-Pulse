package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.outlined.CellTower
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainViewModel
import com.example.ui.screens.NeighboringCellsScreen
import com.example.ui.screens.RfScannerScreen
import com.example.ui.screens.ServingCellScreen
import com.example.ui.theme.AccentFluentLime
import com.example.ui.theme.AccentLimeInk
import com.example.ui.theme.BgCanvasMica
import com.example.ui.theme.BgSurfacePure
import com.example.ui.theme.RfPulseTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.CsvExporter
import kotlinx.coroutines.launch

private data class NavTab(
  val title: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val RfNavTabs =
  listOf(
    NavTab("Serving Cell", Icons.Filled.Sensors, Icons.Outlined.Sensors, "nav_serving_cell"),
    NavTab("RF Scanner", Icons.Filled.CellTower, Icons.Outlined.CellTower, "nav_rf_scanner"),
    NavTab("Neighbors", Icons.Filled.Hub, Icons.Outlined.Hub, "nav_neighbor_cells"),
  )

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      RfPulseTheme {
        RfPulseApp()
      }
    }
  }
}

@Composable
fun RfPulseApp(viewModel: MainViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val pagerState = rememberPagerState(initialPage = 1, pageCount = { RfNavTabs.size })

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
      viewModel.onPermissionsResult()
    }

  val createCsvLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
      if (uri != null) {
        viewModel.exportCsvToUri(context, uri)
      }
    }

  val requestTelemetryPermissions = {
    if (uiState.hasCoarseOnly) {
      try {
        val intent =
          Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
          )
        context.startActivity(intent)
      } catch (_: Exception) {
        viewModel.showMessage("Open system Settings to enable Precise Location.")
      }
    } else {
      permissionLauncher.launch(
        arrayOf(
          Manifest.permission.ACCESS_FINE_LOCATION,
          Manifest.permission.ACCESS_COARSE_LOCATION,
          Manifest.permission.READ_PHONE_STATE,
        )
      )
    }
  }

  val openLocationSettings = {
    try {
      context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    } catch (_: Exception) {
      viewModel.showMessage("Open system Settings to turn on Location.")
    }
  }

  val launchSaveCsv = {
    if (uiState.loggedRowCount <= 0) {
      scope.launch {
        snackbarHostState.showSnackbar("Tap Record to capture drive-test samples before exporting.")
      }
    } else {
      try {
        createCsvLauncher.launch(CsvExporter.generateFilename())
      } catch (_: Exception) {
        viewModel.showMessage("Unable to open document picker on this device.")
      }
    }
  }

  // Request runtime permissions on first launch if not yet granted
  LaunchedEffect(Unit) {
    if (!uiState.hasPermissions && !uiState.hasCoarseOnly) {
      permissionLauncher.launch(
        arrayOf(
          Manifest.permission.ACCESS_FINE_LOCATION,
          Manifest.permission.ACCESS_COARSE_LOCATION,
          Manifest.permission.READ_PHONE_STATE,
        )
      )
    }
  }

  // Manage foreground polling / battery safety & re-check permissions on resume
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_START -> {
          viewModel.setForeground(true)
          viewModel.onPermissionsResult()
        }
        Lifecycle.Event.ON_STOP -> {
          viewModel.setForeground(false)
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(uiState.statusMessage) {
    val msg = uiState.statusMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.consumeStatusMessage()
    }
  }

  BackHandler(enabled = pagerState.currentPage != 1) {
    scope.launch { pagerState.animateScrollToPage(1) }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(BgCanvasMica)) {
    val useNavRail = maxWidth >= 720.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = BgCanvasMica,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useNavRail) {
          NavigationBar(
            containerColor = BgSurfacePure,
            tonalElevation = 2.dp,
            modifier = Modifier.navigationBarsPadding(),
          ) {
            RfNavTabs.forEachIndexed { index, tab ->
              val selected = pagerState.currentPage == index
              NavigationBarItem(
                selected = selected,
                onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.title,
                  )
                },
                label = { Text(text = tab.title) },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = AccentLimeInk,
                    selectedTextColor = TextPrimary,
                    indicatorColor = AccentFluentLime,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                  ),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavRail) {
          NavigationRail(
            containerColor = BgSurfacePure,
            modifier = Modifier.fillMaxHeight(),
          ) {
            RfNavTabs.forEachIndexed { index, tab ->
              val selected = pagerState.currentPage == index
              NavigationRailItem(
                selected = selected,
                onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.title,
                  )
                },
                label = { Text(text = tab.title) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = AccentLimeInk,
                    selectedTextColor = TextPrimary,
                    indicatorColor = AccentFluentLime,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                  ),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
          ) { page ->
            when (page) {
              0 ->
                ServingCellScreen(
                  uiState = uiState,
                  onBackOrReset = {
                    scope.launch { pagerState.animateScrollToPage(1) }
                  },
                  onExportCsvClick = { launchSaveCsv() },
                  onCycleSim = { viewModel.cycleSimSlot() },
                  onGrantPermissions = requestTelemetryPermissions,
                  onOpenLocationSettings = openLocationSettings,
                )
              1 ->
                RfScannerScreen(
                  uiState = uiState,
                  onRefreshNow = { viewModel.refreshNow() },
                  onToggleRecording = { viewModel.toggleRecording() },
                  onSaveCsv = { launchSaveCsv() },
                  onShareCsv = { viewModel.shareCsv(context) },
                  onClearSession = { viewModel.clearRecordedSession() },
                  onCycleSim = { viewModel.cycleSimSlot() },
                  onGrantPermissions = requestTelemetryPermissions,
                  onOpenLocationSettings = openLocationSettings,
                )
              else ->
                NeighboringCellsScreen(
                  uiState = uiState,
                  onBack = {
                    scope.launch { pagerState.animateScrollToPage(1) }
                  },
                  onToggleSort = { viewModel.toggleNeighborSort() },
                  onRefreshNow = { viewModel.refreshNow() },
                  onSelectFilter = { viewModel.setNeighborFilter(it) },
                  onGrantPermissions = requestTelemetryPermissions,
                  onOpenLocationSettings = openLocationSettings,
                )
            }
          }
        }
      }
    }
  }
}
