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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.RfUiState
import com.example.ui.components.CircularFluentIconButton
import com.example.ui.components.FluentCard
import com.example.ui.components.LocationDisabledCard
import com.example.ui.components.PermissionPromptCard
import com.example.ui.components.RsrpWaveformChart
import com.example.ui.components.SinrSegmentedBar
import com.example.ui.theme.BgCanvasMica
import com.example.ui.theme.BgRowSubtle
import com.example.ui.theme.BgSurfaceSubtle
import com.example.ui.theme.BorderAcrylic
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.rsrpQualityColor
import com.example.ui.theme.sinrQualityLabel
import java.util.Locale

@Composable
fun ServingCellScreen(
  uiState: RfUiState,
  onBackOrReset: () -> Unit,
  onExportCsvClick: () -> Unit,
  onCycleSim: () -> Unit,
  onGrantPermissions: () -> Unit,
  onOpenLocationSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val snapshot = uiState.snapshot
  val serving = snapshot.servingCell
  val gps = snapshot.gps
  val activeSim = snapshot.availableSims.firstOrNull { it.slotIndex == snapshot.selectedSimSlot }
  val scrollState = rememberScrollState()

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(BgCanvasMica)
        .verticalScroll(scrollState)
        .padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
      // Top Bar
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        CircularFluentIconButton(
          icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
          contentDescription = "Back to RF Scanner",
          onClick = onBackOrReset,
          modifier = Modifier.testTag("serving_back_button"),
        )
        Text(
          text = stringResource(R.string.screen_serving_cell),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.SemiBold,
          color = TextPrimary,
        )
        CircularFluentIconButton(
          icon = Icons.Outlined.DocumentScanner,
          contentDescription = "Export Drive-Test CSV",
          onClick = onExportCsvClick,
          modifier = Modifier.testTag("serving_export_button"),
        )
      }

      if (!uiState.hasPermissions) {
        PermissionPromptCard(
          hasCoarseOnly = uiState.hasCoarseOnly,
          onGrantPermissions = onGrantPermissions,
        )
        Spacer(modifier = Modifier.height(12.dp))
      } else if (!snapshot.isLocationEnabled) {
        LocationDisabledCard(onOpenLocationSettings = onOpenLocationSettings)
        Spacer(modifier = Modifier.height(12.dp))
      }

      // Card 1: Live RSRP Waveform Card
      FluentCard(contentPadding = PaddingValues(18.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = serving?.rsrp?.let { "$it dBm" } ?: "-- dBm",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
              )
              Box(
                modifier =
                  Modifier.size(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(rsrpQualityColor(serving?.rsrp))
              )
            }
            Text(
              text = "RSRP",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }

          Surface(
            onClick = onCycleSim,
            shape = RoundedCornerShape(50),
            color = BgRowSubtle,
            border = BorderStroke(1.dp, BorderAcrylic),
            modifier = Modifier.testTag("sim_selector_pill"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              val carrier = activeSim?.carrierName?.take(12) ?: "Live"
              Text(
                text = "SIM ${snapshot.selectedSimSlot + 1} • $carrier",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
              )
              Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Switch SIM slot",
                tint = TextSecondary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        RsrpWaveformChart(
          history = snapshot.rsrpHistory,
          currentRsrp = serving?.rsrp,
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Card 2: SINR Quality Bar Card
      FluentCard(contentPadding = PaddingValues(18.dp)) {
        SinrSegmentedBar(sinrDb = serving?.sinr)
        Spacer(modifier = Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val sinrText =
            serving?.sinr?.let {
              String.format(Locale.US, "%.1f dB • %s", it, sinrQualityLabel(it))
            } ?: "-- dB • N/A"
          Text(
            text = sinrText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
          )

          Box(
            modifier =
              Modifier.clip(RoundedCornerShape(50))
                .background(BgSurfaceSubtle)
                .padding(horizontal = 12.dp, vertical = 6.dp)
          ) {
            val ratBandText =
              if (serving != null) "${serving.rat.label} • ${serving.band}"
              else "Scanning RAT..."
            Text(
              text = ratBandText,
              style = MaterialTheme.typography.labelMedium,
              color = TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Card 3: Serving Parameters Registry
      FluentCard(contentPadding = PaddingValues(18.dp)) {
        Text(
          text = "Serving Parameters",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.SemiBold,
          color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(12.dp))

        val pciLabel =
          when (serving?.rat) {
            com.example.model.RadioAccessTech.WCDMA -> "PSC"
            com.example.model.RadioAccessTech.GSM -> "BSIC"
            else -> "PCI"
          }
        val qualLabel =
          when (serving?.rat) {
            com.example.model.RadioAccessTech.WCDMA -> "Ec/No / SINR"
            else -> "RSRQ / SINR"
          }
        ParameterRow("RAT", serving?.rat?.label ?: "--")
        ParameterRow("Band", serving?.band ?: "--")
        ParameterRow(
          label = "$pciLabel / ${serving?.arfcnLabel ?: "ARFCN"}",
          value = "${serving?.pci ?: "--"} / ${serving?.arfcn ?: "--"}",
        )
        ParameterRow(
          label = "MCC / MNC",
          value =
            if (serving != null && serving.mcc.isNotBlank()) "${serving.mcc} / ${serving.mnc}"
            else "-- / --",
        )
        ParameterRow(
          label = qualLabel,
          value =
            "${serving?.rsrq?.let { "$it dB" } ?: "--"} / ${
              serving?.sinr?.takeIf { it.isFinite() }?.let { String.format(Locale.US, "%.1f dB", it) } ?: "--"
            }",
        )
        ParameterRow(
          label = "GPS Lat / Lon",
          value =
            if (gps.hasFix) String.format(Locale.US, "%.6f, %.6f", gps.lat, gps.lon)
            else "Acquiring GPS fix...",
        )
        ParameterRow(
          label = "Altitude",
          value =
            if (gps.hasFix) {
              String.format(Locale.US, "%.1f m (Acc: %.1f m)", gps.altitude, gps.accuracyMeters)
            } else {
              "--"
            },
          showDivider = false,
        )
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun ParameterRow(
  label: String,
  value: String,
  showDivider: Boolean = true,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        color = TextSecondary,
      )
      Text(
        text = value,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (showDivider) {
      HorizontalDivider(color = DividerSubtle, thickness = 1.dp)
    }
  }
}
