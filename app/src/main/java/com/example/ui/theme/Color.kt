package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Fluent Light Mode - Mica & Acrylic Surfaces
val BgCanvasMica = Color(0xFFF3F3F3)
val BgSurfacePure = Color(0xFFFFFFFF)
val BgAcrylicGlass = Color(0xDBFFFFFF)
val BorderAcrylic = Color(0x140F172A)
val BgSurfaceSubtle = Color(0xFFE2E8F0)
val BgRowSubtle = Color(0xFFF8FAFC)
val DividerSubtle = Color(0xFFE8EEF5)

// Accents & Actions
val AccentFluentLime = Color(0xFFD9F99D)
val AccentLimeVivid = Color(0xFF84CC16)
val AccentLimeInk = Color(0xFF1A2E05)
val AccentFluentBlue = Color(0xFF0078D4)
val ActionObsidian = Color(0xFF0F172A)

// Typography & Semantic Status
val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF475569)
val TextMuted = Color(0xFF94A3B8)

val StatusVerified = Color(0xFF10B981)
val StatusWarning = Color(0xFFF59E0B)
val StatusAnomaly = Color(0xFFEF4444)

fun rsrpQualityColor(rsrp: Int?): Color {
  return when {
    rsrp == null -> TextMuted
    rsrp > -80 -> StatusVerified
    rsrp >= -95 -> StatusWarning
    else -> StatusAnomaly
  }
}

fun rsrpQualityLabel(rsrp: Int?): String {
  return when {
    rsrp == null -> "No Signal"
    rsrp > -80 -> "Excellent"
    rsrp >= -95 -> "Good"
    rsrp >= -105 -> "Fair"
    else -> "Weak"
  }
}

fun sinrQualityLabel(sinr: Double?): String {
  return when {
    sinr == null -> "N/A"
    sinr >= 20.0 -> "Excellent"
    sinr >= 13.0 -> "Good"
    sinr >= 0.0 -> "Fair"
    else -> "Poor"
  }
}
