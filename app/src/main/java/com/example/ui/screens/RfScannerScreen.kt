package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.RfUiState
import com.example.ui.components.AcrylicPillCard
import com.example.ui.components.CircularFluentIconButton
import com.example.ui.components.DriveTestControlBar
import com.example.ui.components.FluentCard
import com.example.ui.components.LiveStatusPill
import com.example.ui.components.LocationDisabledCard
import com.example.ui.components.PermissionPromptCard
import com.example.ui.components.SpectrumEqualizerChart
import com.example.ui.components.TelecomTowerVisual
import com.example.ui.theme.AccentFluentLime
import com.example.ui.theme.AccentLimeVivid
import com.example.ui.theme.BgCanvasMica
import com.example.ui.theme.BgRowSubtle
import com.example.ui.theme.BgSurfacePure
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusAnomaly
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.rsrpQualityColor
import java.util.Locale

@Composable
fun RfScannerScreen(
  uiState: RfUiState,
  onRefreshNow: () -> Unit,
  onToggleRecording: () -> Unit,
  onSaveCsv: () -> Unit,
  onShareCsv: () -> Unit,
  onClearSession: () -> Unit,
  onCycleSim: () -> Unit,
  onGrantPermissions: () -> Unit,
  onOpenLocationSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val snapshot = uiState.snapshot
  val serving = snapshot.servingCell
  val gps = snapshot.gps
  val scrollState = rememberScrollState()

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(BgCanvasMica, BgCanvasMica, AccentFluentLime.copy(alpha = 0.08f))
          )
        )
        .verticalScroll(scrollState)
        .padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
      // Top Bar
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        LiveStatusPill(
          hasPermissions = uiState.hasPermissions,
          isLocationEnabled = snapshot.isLocationEnabled,
          hasSignal = serving != null,
          onRefreshClick = onRefreshNow,
        )

        Text(
          text = stringResource(R.string.screen_rf_scanner),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.SemiBold,
          color = TextPrimary,
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CircularFluentIconButton(
            icon = if (uiState.isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
            contentDescription = if (uiState.isRecording) "Pause Logging" else "Record Session",
            onClick = onToggleRecording,
            tint = if (uiState.isRecording) StatusAnomaly else TextPrimary,
            modifier = Modifier.testTag("top_record_button"),
          )
          CircularFluentIconButton(
            icon = Icons.Default.SaveAlt,
            contentDescription = "Export CSV",
            onClick = onSaveCsv,
            modifier = Modifier.testTag("top_export_button"),
          )
        }
      }

      if (!uiState.hasPermissions) {
        PermissionPromptCard(
          hasCoarseOnly = uiState.hasCoarseOnly,
          onGrantPermissions = onGrantPermissions,
        )
        Spacer(modifier = Modifier.height(10.dp))
      } else if (!snapshot.isLocationEnabled) {
        LocationDisabledCard(onOpenLocationSettings = onOpenLocationSettings)
        Spacer(modifier = Modifier.height(10.dp))
      }

      // Hero Section: Left telemetry, Center 3D tower with sector cones, Right stacked Acrylic pills
      Box(modifier = Modifier.fillMaxWidth().height(264.dp)) {
        TelecomTowerVisual(
          modifier =
            Modifier.fillMaxWidth()
              .height(238.dp)
              .align(Alignment.BottomCenter)
              .padding(top = 18.dp),
        )

        Column(
          modifier = Modifier.align(Alignment.TopStart).padding(top = 6.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "Serving PCI: ${serving?.pci ?: "--"}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = serving?.rsrp?.let { "$it dBm" } ?: "-- dBm",
              style = MaterialTheme.typography.displayLarge,
              fontSize = 32.sp,
              fontWeight = FontWeight.Bold,
              color = TextPrimary,
            )
            Box(
              modifier =
                Modifier.size(9.dp)
                  .clip(CircleShape)
                  .background(rsrpQualityColor(serving?.rsrp))
            )
          }
          Text(
            text = "RSRP",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
          Text(
            text =
              if (serving != null) "${serving.rat.label} (${serving.plmn})"
              else if (!uiState.hasPermissions) "Permissions needed"
              else if (!snapshot.isLocationEnabled) "Enable Location"
              else "Scanning modem...",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = TextSecondary,
          )
        }

        Column(
          modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp),
          verticalArrangement = Arrangement.spacedBy(9.dp),
          horizontalAlignment = Alignment.End,
        ) {
          HeroMetricPill(
            icon = Icons.Default.Sensors,
            label = "MCC-MNC",
            value = serving?.plmn ?: "--",
            onClick = onCycleSim,
          )
          HeroMetricPill(
            icon = Icons.Default.CellTower,
            label = "PCI",
            value =
              if (serving?.pci != null) "${serving.pci} (${serving.shortBand})" else "--",
          )
          HeroMetricPill(
            icon = Icons.Default.Sensors,
            label = "ARFCN",
            value = serving?.arfcn?.toString() ?: "--",
          )
        }
      }

      // Bottom Elevated Card
      FluentCard(
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(16.dp),
      ) {
        StatusPillRow(
          icon = Icons.Default.CellTower,
          title = "Serving",
          subtitle =
            if (serving != null) {
              "${serving.rat.label} • ${serving.shortBand} • PCI ${serving.pci ?: "--"} • ARFCN ${serving.arfcn ?: "--"}"
            } else {
              "Waiting for real cellular modem CellInfo..."
            },
        )

        Spacer(modifier = Modifier.height(10.dp))

        StatusPillRow(
          icon = Icons.Default.LocationOn,
          title = "GPS",
          subtitle =
            if (gps.hasFix) {
              String.format(
                Locale.US,
                "Lat %.6f, Lon %.6f, Alt %.1f m",
                gps.lat,
                gps.lon,
                gps.altitude,
              )
            } else {
              "Acquiring GPS coordinates..."
            },
        )

        Spacer(modifier = Modifier.height(14.dp))

        SpectrumEqualizerChart(
          servingCell = serving,
          neighborCells = snapshot.neighborCells,
        )

        Spacer(modifier = Modifier.height(14.dp))

        DriveTestControlBar(
          isRecording = uiState.isRecording,
          loggedRowCount = uiState.loggedRowCount,
          onToggleRecording = onToggleRecording,
          onSaveCsv = onSaveCsv,
          onShareCsv = onShareCsv,
          onClearSession = onClearSession,
        )
      }

      Spacer(modifier = Modifier.height(14.dp))
    }
  }
}

@Composable
private fun HeroMetricPill(
  icon: ImageVector,
  label: String,
  value: String,
  onClick: (() -> Unit)? = null,
) {
  AcrylicPillCard(
    modifier = Modifier.width(134.dp),
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier = Modifier.size(30.dp).clip(CircleShape).background(BgRowSubtle),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = TextPrimary,
          modifier = Modifier.size(16.dp),
        )
      }
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          fontSize = 10.sp,
          color = TextSecondary,
        )
        Text(
          text = value,
          fontFamily = JetBrainsMonoFamily,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun StatusPillRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(BgRowSubtle)
        .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier.size(36.dp).clip(CircleShape).background(BgSurfacePure),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = AccentLimeVivid,
        modifier = Modifier.size(18.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary,
      )
      Text(
        text = subtitle,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 11.sp,
        color = TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
