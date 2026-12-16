package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AccentFluentBlue
import com.example.ui.theme.AccentFluentLime
import com.example.ui.theme.AccentLimeInk
import com.example.ui.theme.AccentLimeVivid
import com.example.ui.theme.ActionObsidian
import com.example.ui.theme.BgAcrylicGlass
import com.example.ui.theme.BgSurfacePure
import com.example.ui.theme.BgSurfaceSubtle
import com.example.ui.theme.BorderAcrylic
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusAnomaly
import com.example.ui.theme.StatusVerified
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FluentCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 24.dp,
  contentPadding: PaddingValues = PaddingValues(18.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(cornerRadius),
    color = BgSurfacePure,
    tonalElevation = 0.dp,
    shadowElevation = 2.dp,
    border = BorderStroke(1.dp, BorderAcrylic),
  ) {
    Column(modifier = Modifier.padding(contentPadding), content = content)
  }
}

@Composable
fun AcrylicPillCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  val clickMod =
    if (onClick != null) {
      Modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick)
    } else {
      Modifier
    }
  Surface(
    modifier = modifier.then(clickMod),
    shape = RoundedCornerShape(18.dp),
    color = BgAcrylicGlass,
    shadowElevation = 1.dp,
    border = BorderStroke(1.dp, BorderAcrylic),
  ) {
    content()
  }
}

@Composable
fun CircularFluentIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  tint: Color = TextPrimary,
  containerColor: Color = BgAcrylicGlass,
) {
  Surface(
    onClick = onClick,
    modifier = modifier.minimumInteractiveComponentSize().size(44.dp),
    shape = CircleShape,
    color = containerColor,
    shadowElevation = 1.dp,
    border = BorderStroke(1.dp, BorderAcrylic),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
fun LiveStatusPill(
  hasPermissions: Boolean,
  isLocationEnabled: Boolean,
  hasSignal: Boolean,
  onRefreshClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val (label, dotColor, bgColor) =
    when {
      !hasPermissions -> Triple("No Perms", StatusAnomaly, BgSurfacePure)
      !isLocationEnabled -> Triple("GPS Off", StatusWarning, BgSurfacePure)
      hasSignal -> Triple("Live RF", StatusVerified, AccentFluentLime)
      else -> Triple("Scanning", AccentFluentBlue, BgSurfacePure)
    }
  val animatedBg by animateColorAsState(targetValue = bgColor, label = "live_pill_bg")
  val textColor = if (hasPermissions && isLocationEnabled && hasSignal) AccentLimeInk else TextPrimary

  Surface(
    onClick = onRefreshClick,
    modifier = modifier.minimumInteractiveComponentSize().testTag("live_status_pill"),
    shape = RoundedCornerShape(50),
    color = animatedBg,
    border = BorderStroke(1.dp, BorderAcrylic),
    shadowElevation = 1.dp,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = textColor,
      )
    }
  }
}

@Composable
fun DriveTestControlBar(
  isRecording: Boolean,
  loggedRowCount: Int,
  onToggleRecording: () -> Unit,
  onSaveCsv: () -> Unit,
  onShareCsv: () -> Unit,
  onClearSession: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Button(
      onClick = onToggleRecording,
      modifier = Modifier.weight(1f).height(48.dp).testTag("record_toggle_button"),
      shape = RoundedCornerShape(16.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = if (isRecording) StatusAnomaly else ActionObsidian,
          contentColor = BgSurfacePure,
        ),
      contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
      Icon(
        imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
        contentDescription = if (isRecording) "Stop Recording" else "Start Recording",
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = if (isRecording) "Stop" else "Record",
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (loggedRowCount > 0) {
        Spacer(modifier = Modifier.width(6.dp))
        Box(
          modifier =
            Modifier.clip(RoundedCornerShape(50))
              .background(Color.White.copy(alpha = 0.2f))
              .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
          Text(
            text = loggedRowCount.toString(),
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = BgSurfacePure,
          )
        }
      }
    }

    OutlinedButton(
      onClick = onSaveCsv,
      enabled = loggedRowCount > 0,
      modifier = Modifier.height(48.dp).testTag("save_csv_button"),
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, if (loggedRowCount > 0) BorderAcrylic else BgSurfaceSubtle),
      colors =
        ButtonDefaults.outlinedButtonColors(
          containerColor = BgSurfacePure,
          contentColor = TextPrimary,
        ),
      contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
      Icon(
        imageVector = Icons.Default.SaveAlt,
        contentDescription = "Save CSV",
        tint = if (loggedRowCount > 0) AccentFluentBlue else TextSecondary.copy(alpha = 0.4f),
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = "CSV",
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
      )
    }

    CircularFluentIconButton(
      icon = Icons.Default.Share,
      contentDescription = "Share CSV",
      onClick = onShareCsv,
      tint = if (loggedRowCount > 0) AccentFluentBlue else TextSecondary.copy(alpha = 0.4f),
      containerColor = BgSurfacePure,
      modifier = Modifier.testTag("share_csv_button"),
    )

    if (loggedRowCount > 0 && !isRecording) {
      CircularFluentIconButton(
        icon = Icons.Outlined.DeleteSweep,
        contentDescription = "Clear Logged Session",
        onClick = onClearSession,
        tint = TextSecondary,
        containerColor = BgSurfacePure,
        modifier = Modifier.testTag("clear_logs_button"),
      )
    }
  }
}

@Composable
fun PermissionPromptCard(
  hasCoarseOnly: Boolean,
  onGrantPermissions: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FluentCard(modifier = modifier.padding(vertical = 4.dp)) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier.size(44.dp).clip(CircleShape).background(AccentFluentLime),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.Sensors,
          contentDescription = null,
          tint = AccentLimeInk,
          modifier = Modifier.size(24.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.permission_title),
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
        Text(
          text =
            if (hasCoarseOnly) {
              "Approximate location only is granted. Switch to Precise Location in permission settings so Android exposes live cellular tower metrics."
            } else {
              stringResource(R.string.permission_rationale)
            },
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }
    }
    Spacer(modifier = Modifier.height(14.dp))
    Button(
      onClick = onGrantPermissions,
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("grant_permissions_button"),
      shape = RoundedCornerShape(16.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = ActionObsidian,
          contentColor = BgSurfacePure,
        ),
    ) {
      Icon(
        imageVector = Icons.Default.LocationOn,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text =
          if (hasCoarseOnly) "Grant Precise Location"
          else stringResource(R.string.grant_permissions),
        maxLines = 1,
      )
    }
  }
}

@Composable
fun LocationDisabledCard(
  onOpenLocationSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FluentCard(modifier = modifier.padding(vertical = 4.dp)) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(44.dp).clip(CircleShape).background(StatusWarning.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.GpsOff,
          contentDescription = null,
          tint = StatusWarning,
          modifier = Modifier.size(22.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.location_off_title),
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
        Text(
          text = stringResource(R.string.location_off_rationale),
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }
    }
    Spacer(modifier = Modifier.height(12.dp))
    Button(
      onClick = onOpenLocationSettings,
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("enable_location_button"),
      shape = RoundedCornerShape(16.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = ActionObsidian,
          contentColor = BgSurfacePure,
        ),
    ) {
      Text(text = stringResource(R.string.enable_location))
    }
  }
}
