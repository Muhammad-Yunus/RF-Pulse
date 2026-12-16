package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CellMeasurement
import com.example.model.NeighborFilter
import com.example.ui.RfUiState
import com.example.ui.components.CircularFluentIconButton
import com.example.ui.components.FluentCard
import com.example.ui.components.LocationDisabledCard
import com.example.ui.components.MarginArcGauge
import com.example.ui.components.PermissionPromptCard
import com.example.ui.theme.AccentFluentLime
import com.example.ui.theme.AccentLimeInk
import com.example.ui.theme.AccentLimeVivid
import com.example.ui.theme.BgCanvasMica
import com.example.ui.theme.BgRowSubtle
import com.example.ui.theme.BgSurfaceSubtle
import com.example.ui.theme.BorderAcrylic
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusAnomaly
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun NeighboringCellsScreen(
  uiState: RfUiState,
  onBack: () -> Unit,
  onToggleSort: () -> Unit,
  onRefreshNow: () -> Unit,
  onSelectFilter: (NeighborFilter) -> Unit,
  onGrantPermissions: () -> Unit,
  onOpenLocationSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val snapshot = uiState.snapshot
  val serving = snapshot.servingCell
  val neighbors = uiState.filteredNeighbors
  val bestNeighbor = snapshot.neighborCells.maxByOrNull { it.rsrp ?: Int.MIN_VALUE }

  val servingRsrp = serving?.rsrp
  val bestNeighborRsrp = bestNeighbor?.rsrp
  val marginDb =
    if (servingRsrp != null && bestNeighborRsrp != null) servingRsrp - bestNeighborRsrp else null

  val (marginText, marginColor) =
    when {
      marginDb == null -> "--" to TextMuted
      marginDb >= 3 -> "Δ +$marginDb dB • Excellent" to AccentLimeVivid
      marginDb >= 0 -> "Δ +$marginDb dB • Nominal" to AccentLimeVivid
      marginDb >= -4 -> "Δ $marginDb dB • Handover Zone" to StatusWarning
      else -> "Δ $marginDb dB • Weak Margin" to StatusAnomaly
    }

  Box(
    modifier = modifier.fillMaxSize().background(BgCanvasMica),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top Bar
      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          CircularFluentIconButton(
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = "Back to RF Scanner",
            onClick = onBack,
            modifier = Modifier.testTag("neighbors_back_button"),
          )
          Text(
            text = stringResource(R.string.screen_neighboring_cells),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
          )
          CircularFluentIconButton(
            icon = Icons.Default.FilterList,
            contentDescription = "Sort Neighbor Cells by RSRP",
            onClick = onToggleSort,
            modifier = Modifier.testTag("neighbors_sort_button"),
          )
        }
      }

      if (!uiState.hasPermissions) {
        item {
          PermissionPromptCard(
            hasCoarseOnly = uiState.hasCoarseOnly,
            onGrantPermissions = onGrantPermissions,
          )
        }
      } else if (!snapshot.isLocationEnabled) {
        item { LocationDisabledCard(onOpenLocationSettings = onOpenLocationSettings) }
      }

      // Card 1: Serving vs Best Neighbor Margin Gauge
      item {
        FluentCard(contentPadding = PaddingValues(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Serving vs Best Neighbor",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = TextPrimary,
            )

            Surface(
              onClick = onRefreshNow,
              shape = RoundedCornerShape(50),
              color = BgRowSubtle,
              border = BorderStroke(1.dp, BorderAcrylic),
              modifier = Modifier.testTag("neighbor_live_scan_pill"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Text(
                  text = "Live Scan",
                  style = MaterialTheme.typography.labelMedium,
                  color = TextPrimary,
                )
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = "Refresh Neighbor Scan",
                  tint = TextSecondary,
                  modifier = Modifier.size(14.dp),
                )
              }
            }
          }

          MarginArcGauge(
            neighborCount = snapshot.neighborCells.size,
            marginDb = marginDb,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(horizontalAlignment = Alignment.Start) {
              Text(
                text = "Serving",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
              Text(
                text = servingRsrp?.let { "$it dBm" } ?: "-- dBm",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
              )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "Margin",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
              Text(
                text = marginText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = marginColor,
              )
            }

            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "Best Neighbor",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
              Text(
                text = bestNeighborRsrp?.let { "$it dBm" } ?: "-- dBm",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
              )
            }
          }
        }
      }

      // Filter Pill Row
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          NeighborFilter.entries.forEach { filter ->
            val selected = uiState.neighborFilter == filter
            Surface(
              onClick = { onSelectFilter(filter) },
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("filter_${filter.name.lowercase()}"),
              shape = RoundedCornerShape(50),
              color = if (selected) AccentFluentLime else BgSurfaceSubtle,
              border =
                if (selected) BorderStroke(1.dp, AccentLimeVivid.copy(alpha = 0.5f)) else null,
            ) {
              Box(
                modifier = Modifier.padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = filter.label,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = if (selected) AccentLimeInk else TextSecondary,
                )
              }
            }
          }
        }
      }

      // Card 2: Neighboring Cell List
      item {
        FluentCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Sensors,
              contentDescription = null,
              tint = TextPrimary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "Neighboring Cell List",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = TextPrimary,
              modifier = Modifier.weight(1f),
            )
            Box(
              modifier =
                Modifier.clip(RoundedCornerShape(50))
                  .background(BgRowSubtle)
                  .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
              Text(
                text = "${neighbors.size} cells",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = TextSecondary,
              )
            }
          }

          if (neighbors.isEmpty()) {
            Text(
              text =
                if (!uiState.hasPermissions) {
                  "Grant Precise Location and Phone permissions to read neighboring cells from the modem."
                } else if (!snapshot.isLocationEnabled) {
                  "Device Location service is turned off. Enable Location to scan neighboring cells."
                } else {
                  "No neighboring cells reported by the modem for this filter yet."
                },
              style = MaterialTheme.typography.bodyMedium,
              color = TextMuted,
              modifier = Modifier.padding(vertical = 14.dp),
            )
          } else {
            neighbors.forEachIndexed { idx, cell ->
              NeighborCellRow(cell = cell)
              if (idx < neighbors.lastIndex) {
                HorizontalDivider(color = DividerSubtle, thickness = 1.dp)
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(10.dp)) }
    }
  }
}

@Composable
private fun NeighborCellRow(cell: CellMeasurement) {
  Column(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val header =
        "PCI ${cell.pci ?: "--"} • ${cell.rat.label} • ${cell.shortBand} • ${cell.arfcnLabel} ${cell.arfcn ?: "--"}"
      Text(
        text = header,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f).padding(end = 8.dp),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (cell.simSlotIndex > 0) {
          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(50))
                .background(AccentFluentLime)
                .padding(horizontal = 7.dp, vertical = 2.dp)
          ) {
            Text(
              text = "SIM ${cell.simSlotIndex + 1}",
              fontFamily = JetBrainsMonoFamily,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = AccentLimeInk,
            )
          }
        }
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(50))
              .background(BgRowSubtle)
              .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
          Text(
            text = cell.plmn,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            color = TextSecondary,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(5.dp))

    val rsrpText = cell.rsrp?.let { "$it dBm" } ?: "--"
    val rsrqText = cell.rsrq?.let { "$it dB" } ?: "--"
    val sinrText = cell.sinr?.takeIf { it.isFinite() }?.let { "${it.roundToInt()} dB" } ?: "--"

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "RSRP: $rsrpText",
        fontFamily = JetBrainsMonoFamily,
        fontSize = 12.sp,
        color = TextSecondary,
      )
      Text(
        text = "RSRQ: $rsrqText",
        fontFamily = JetBrainsMonoFamily,
        fontSize = 12.sp,
        color = TextSecondary,
      )
      Text(
        text = "SINR: $sinrText",
        fontFamily = JetBrainsMonoFamily,
        fontSize = 12.sp,
        color = TextSecondary,
      )
    }
  }
}
