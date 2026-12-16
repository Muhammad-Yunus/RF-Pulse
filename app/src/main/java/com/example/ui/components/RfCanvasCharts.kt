package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CellMeasurement
import com.example.model.RsrpHistoryPoint
import com.example.ui.theme.AccentFluentBlue
import com.example.ui.theme.AccentFluentLime
import com.example.ui.theme.AccentLimeInk
import com.example.ui.theme.AccentLimeVivid
import com.example.ui.theme.BgSurfacePure
import com.example.ui.theme.BgSurfaceSubtle
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RsrpWaveformChart(
  history: List<RsrpHistoryPoint>,
  currentRsrp: Int?,
  modifier: Modifier = Modifier,
) {
  val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

  Column(modifier = modifier.fillMaxWidth()) {
    Box(modifier = Modifier.fillMaxWidth().height(164.dp)) {
      if (history.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(
            text = "Waiting for live modem RSRP samples...",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
          )
        }
      } else {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height
          val topPad = 36.dp.toPx()
          val bottomPad = 12.dp.toPx()
          val chartH = (h - topPad - bottomPad).coerceAtLeast(10f)

          val gridCount = 4
          for (i in 0..gridCount) {
            val gx = w * i / gridCount.toFloat()
            drawLine(
              color = DividerSubtle,
              start = Offset(gx, topPad * 0.4f),
              end = Offset(gx, h - bottomPad),
              strokeWidth = 1.dp.toPx(),
            )
          }

          val minDbm = -125f
          val maxDbm = -55f
          val rightEdge = (w - 8.dp.toPx()).coerceAtLeast(1f)

          val points =
            history.mapIndexed { idx, pt ->
              val x =
                if (history.size == 1) rightEdge
                else (idx.toFloat() / (history.size - 1).toFloat()) * rightEdge
              val norm = ((pt.rsrpDbm - minDbm) / (maxDbm - minDbm)).coerceIn(0f, 1f)
              val y = topPad + chartH * (1f - norm)
              Offset(x, y)
            }

          val linePath = Path()
          val fillPath = Path()

          points.forEachIndexed { idx, pt ->
            if (idx == 0) {
              linePath.moveTo(pt.x, pt.y)
              fillPath.moveTo(pt.x, h - bottomPad)
              fillPath.lineTo(pt.x, pt.y)
            } else {
              val prev = points[idx - 1]
              val midX = (prev.x + pt.x) / 2f
              linePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
              fillPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
            }
          }

          val lastPt = points.last()
          fillPath.lineTo(lastPt.x, h - bottomPad)
          fillPath.close()

          if (points.size > 1) {
            drawPath(
              path = fillPath,
              brush =
                Brush.verticalGradient(
                  colors =
                    listOf(
                      AccentLimeVivid.copy(alpha = 0.45f),
                      AccentLimeVivid.copy(alpha = 0.04f),
                    ),
                  startY = topPad,
                  endY = h - bottomPad,
                ),
            )

            drawPath(
              path = linePath,
              color = AccentLimeVivid,
              style =
                Stroke(
                  width = 2.5.dp.toPx(),
                  cap = StrokeCap.Round,
                  join = StrokeJoin.Round,
                ),
            )
          }

          drawLine(
            color = TextMuted.copy(alpha = 0.35f),
            start = Offset(lastPt.x, topPad * 0.5f),
            end = Offset(lastPt.x, h - bottomPad),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
          )

          drawCircle(
            color = BgSurfacePure,
            radius = 6.dp.toPx(),
            center = lastPt,
          )
          drawCircle(
            color = AccentLimeVivid,
            radius = 3.8.dp.toPx(),
            center = lastPt,
          )
        }

        val badgeText =
          if (currentRsrp != null) "RSRP $currentRsrp dBm" else "RSRP -- dBm"
        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .padding(end = 8.dp, top = 2.dp)
              .clip(RoundedCornerShape(50))
              .background(AccentFluentLime)
              .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
          Text(
            text = badgeText,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = AccentLimeInk,
          )
        }
      }
    }

    if (history.isNotEmpty()) {
      val firstTs = timeFormatter.format(Date(history.first().timestampMillis))
      val midTs = timeFormatter.format(Date(history[history.size / 2].timestampMillis))
      val lastTs = timeFormatter.format(Date(history.last().timestampMillis))
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(firstTs, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = TextMuted)
        Text(midTs, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = TextMuted)
        Text(lastTs, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = AccentLimeVivid)
      }
    }
  }
}

@Composable
fun SinrSegmentedBar(
  sinrDb: Double?,
  segmentCount: Int = 24,
  modifier: Modifier = Modifier,
) {
  val normalized =
    if (sinrDb == null || !sinrDb.isFinite()) 0f
    else ((sinrDb.toFloat() - (-10f)) / 40f).coerceIn(0f, 1f)
  val filledCount = (normalized * segmentCount).toInt().coerceIn(0, segmentCount)

  Row(
    modifier = modifier.fillMaxWidth().height(24.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    for (i in 0 until segmentCount) {
      val active = i < filledCount
      Box(
        modifier =
          Modifier.weight(1f)
            .height(22.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) AccentLimeVivid else BgSurfaceSubtle)
      )
    }
  }
}

@Composable
fun TelecomTowerVisual(
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "tower_pulse")
  val pulse by
    infiniteTransition.animateFloat(
      initialValue = 0.88f,
      targetValue = 1.06f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "sector_pulse",
    )

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val headY = h * 0.30f

    fun drawSectorCone(
      origin: Offset,
      angleDeg: Float,
      spreadDeg: Float,
      length: Float,
      baseColor: Color,
    ) {
      val safeLength = length.coerceAtLeast(1f)
      val radCenter = Math.toRadians(angleDeg.toDouble())
      val radStart = Math.toRadians((angleDeg - spreadDeg / 2f).toDouble())
      val radEnd = Math.toRadians((angleDeg + spreadDeg / 2f).toDouble())

      val p1 =
        Offset(
          origin.x + (cos(radStart) * safeLength).toFloat(),
          origin.y + (sin(radStart) * safeLength).toFloat(),
        )
      val p2 =
        Offset(
          origin.x + (cos(radEnd) * safeLength).toFloat(),
          origin.y + (sin(radEnd) * safeLength).toFloat(),
        )
      val tip =
        Offset(
          origin.x + (cos(radCenter) * safeLength * 1.08f).toFloat(),
          origin.y + (sin(radCenter) * safeLength * 1.08f).toFloat(),
        )

      val conePath =
        Path().apply {
          moveTo(origin.x, origin.y)
          lineTo(p1.x, p1.y)
          quadraticTo(tip.x, tip.y, p2.x, p2.y)
          close()
        }

      drawPath(
        path = conePath,
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                baseColor.copy(alpha = 0.48f),
                baseColor.copy(alpha = 0.14f),
                baseColor.copy(alpha = 0.03f),
              ),
            center = origin,
            radius = safeLength,
          ),
      )

      val midEdge = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
      val ringRadius = (p2 - p1).getDistance() * 0.48f
      if (ringRadius > 0f) {
        drawCircle(
          color = baseColor.copy(alpha = 0.22f),
          radius = ringRadius * 0.72f,
          center = midEdge,
          style = Stroke(width = 1.4.dp.toPx()),
        )
      }
    }

    drawSectorCone(
      origin = Offset(cx - 12.dp.toPx(), headY - 4.dp.toPx()),
      angleDeg = 188f,
      spreadDeg = 28f,
      length = w * 0.44f * pulse,
      baseColor = AccentLimeVivid,
    )
    drawSectorCone(
      origin = Offset(cx + 12.dp.toPx(), headY - 4.dp.toPx()),
      angleDeg = -8f,
      spreadDeg = 28f,
      length = w * 0.44f * pulse,
      baseColor = AccentFluentBlue,
    )

    val mastTopWidth = 10.dp.toPx()
    val mastBottomWidth = 22.dp.toPx()
    val mastTopY = h * 0.20f
    val mastBottomY = h * 0.96f

    val mastPath =
      Path().apply {
        moveTo(cx - mastTopWidth / 2f, mastTopY)
        lineTo(cx + mastTopWidth / 2f, mastTopY)
        lineTo(cx + mastBottomWidth / 2f, mastBottomY)
        lineTo(cx - mastBottomWidth / 2f, mastBottomY)
        close()
      }
    drawPath(
      path = mastPath,
      brush =
        Brush.horizontalGradient(
          colors = listOf(Color(0xFF94A3B8), Color(0xFFE2E8F0), Color(0xFF64748B)),
          startX = cx - mastBottomWidth / 2f,
          endX = cx + mastBottomWidth / 2f,
        ),
    )
    drawPath(
      path = mastPath,
      color = Color(0xFF475569).copy(alpha = 0.35f),
      style = Stroke(width = 1.dp.toPx()),
    )

    val collarY = h * 0.46f
    drawRoundRect(
      color = Color(0xFFCBD5E1),
      topLeft = Offset(cx - 14.dp.toPx(), collarY),
      size = Size(28.dp.toPx(), 7.dp.toPx()),
      cornerRadius = CornerRadius(3.dp.toPx()),
    )
    val strutStroke = 2.dp.toPx()
    drawLine(
      color = Color(0xFF64748B),
      start = Offset(cx - 10.dp.toPx(), collarY + 6.dp.toPx()),
      end = Offset(cx + 9.dp.toPx(), h * 0.62f),
      strokeWidth = strutStroke,
    )
    drawLine(
      color = Color(0xFF64748B),
      start = Offset(cx + 10.dp.toPx(), collarY + 6.dp.toPx()),
      end = Offset(cx - 9.dp.toPx(), h * 0.62f),
      strokeWidth = strutStroke,
    )
    drawLine(
      color = Color(0xFF64748B),
      start = Offset(cx - 9.dp.toPx(), h * 0.62f),
      end = Offset(cx + 11.dp.toPx(), h * 0.80f),
      strokeWidth = strutStroke,
    )
    drawLine(
      color = Color(0xFF64748B),
      start = Offset(cx + 9.dp.toPx(), h * 0.62f),
      end = Offset(cx - 11.dp.toPx(), h * 0.80f),
      strokeWidth = strutStroke,
    )

    drawOval(
      color = Color(0xFF94A3B8),
      topLeft = Offset(cx - 24.dp.toPx(), headY + 18.dp.toPx()),
      size = Size(48.dp.toPx(), 12.dp.toPx()),
      style = Stroke(width = 2.5.dp.toPx()),
    )

    drawLine(
      color = Color(0xFF64748B),
      start = Offset(cx, h * 0.11f),
      end = Offset(cx, mastTopY),
      strokeWidth = 2.5.dp.toPx(),
      cap = StrokeCap.Round,
    )

    fun drawPanelAntenna(x: Float, y: Float, panelW: Float, panelH: Float) {
      drawRoundRect(
        brush =
          Brush.horizontalGradient(
            colors = listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF94A3B8)),
            startX = x,
            endX = x + panelW,
          ),
        topLeft = Offset(x, y),
        size = Size(panelW, panelH),
        cornerRadius = CornerRadius(4.dp.toPx()),
      )
      drawRoundRect(
        color = Color(0xFF475569).copy(alpha = 0.45f),
        topLeft = Offset(x, y),
        size = Size(panelW, panelH),
        cornerRadius = CornerRadius(4.dp.toPx()),
        style = Stroke(width = 1.dp.toPx()),
      )
    }

    drawPanelAntenna(cx - 26.dp.toPx(), headY - 14.dp.toPx(), 11.dp.toPx(), 42.dp.toPx())
    drawPanelAntenna(cx + 15.dp.toPx(), headY - 14.dp.toPx(), 11.dp.toPx(), 42.dp.toPx())
    drawPanelAntenna(cx - 6.dp.toPx(), headY - 8.dp.toPx(), 12.dp.toPx(), 44.dp.toPx())

    drawSectorCone(
      origin = Offset(cx - 20.dp.toPx(), headY + 6.dp.toPx()),
      angleDeg = 148f,
      spreadDeg = 32f,
      length = w * 0.46f * pulse,
      baseColor = AccentLimeVivid,
    )
    drawSectorCone(
      origin = Offset(cx + 20.dp.toPx(), headY + 6.dp.toPx()),
      angleDeg = 32f,
      spreadDeg = 32f,
      length = w * 0.46f * pulse,
      baseColor = AccentFluentBlue,
    )
  }
}

@Composable
fun SpectrumEqualizerChart(
  servingCell: CellMeasurement?,
  neighborCells: List<CellMeasurement>,
  modifier: Modifier = Modifier,
) {
  val detectedCells =
    (listOfNotNull(servingCell) + neighborCells)
      .filter { it.rsrp != null }
      .take(16)

  if (detectedCells.isEmpty()) {
    Box(
      modifier = modifier.fillMaxWidth().height(92.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "No detected RF channels yet",
        style = MaterialTheme.typography.bodyMedium,
        color = TextMuted,
      )
    }
    return
  }

  val slotCount = 16
  Canvas(modifier = modifier.fillMaxWidth().height(92.dp)) {
    val w = size.width
    val h = size.height
    val slotW = w / slotCount.toFloat()
    val barW = (slotW * 0.36f).coerceAtLeast(4.dp.toPx())
    val midY = h * 0.54f

    for (idx in 0 until slotCount) {
      val cell = detectedCells.getOrNull(idx)
      val rsrp = cell?.rsrp
      val x = idx * slotW + (slotW - barW) / 2f
      if (cell == null || rsrp == null) {
        val tickH = 8.dp.toPx()
        drawRoundRect(
          color = BgSurfaceSubtle,
          topLeft = Offset(x, midY - tickH / 2f),
          size = Size(barW, tickH),
          cornerRadius = CornerRadius(barW / 2f, barW / 2f),
        )
      } else {
        val norm = ((rsrp - (-125f)) / 70f).coerceIn(0.16f, 0.98f)
        val barH = (h * 0.88f * norm).coerceAtLeast(14.dp.toPx())
        val topY = (midY - barH * 0.55f).coerceAtLeast(2.dp.toPx())
        val clampedH = barH.coerceAtMost(h - topY - 2.dp.toPx()).coerceAtLeast(4f)
        val color =
          when {
            cell.isServing -> AccentLimeVivid
            rsrp >= -90 -> AccentFluentBlue
            else -> Color(0xFFCBD5E1)
          }
        drawRoundRect(
          color = color,
          topLeft = Offset(x, topY),
          size = Size(barW, clampedH),
          cornerRadius = CornerRadius(barW / 2f, barW / 2f),
        )
      }
    }
  }
}

@Composable
fun MarginArcGauge(
  neighborCount: Int,
  marginDb: Int?,
  modifier: Modifier = Modifier,
) {
  val targetProgress =
    when {
      marginDb != null -> ((marginDb + 10) / 25f).coerceIn(0.15f, 0.95f)
      neighborCount > 0 -> (neighborCount / 10f).coerceIn(0.20f, 0.85f)
      else -> 0f
    }

  val animatedProgress by
    animateFloatAsState(
      targetValue = targetProgress,
      animationSpec = tween(durationMillis = 500),
      label = "gauge_progress",
    )

  Box(
    modifier = modifier.fillMaxWidth().height(172.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.width(236.dp).height(152.dp)) {
      val strokeWidth = 14.dp.toPx()
      val arcSize = Size(size.width - strokeWidth, (size.width - strokeWidth))
      val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f + 10.dp.toPx())

      drawArc(
        color = BgSurfaceSubtle,
        startAngle = 175f,
        sweepAngle = 190f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )

      if (animatedProgress > 0.01f) {
        drawArc(
          color = AccentLimeVivid,
          startAngle = 175f,
          sweepAngle = 190f * animatedProgress,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
      }
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(top = 34.dp),
    ) {
      Text(
        text = neighborCount.toString(),
        style = MaterialTheme.typography.displayLarge,
        fontSize = 38.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = "Neighbors",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
    }
  }
}
