package com.example.model

enum class RadioAccessTech(val label: String, val csvValue: String) {
  NR(label = "5G NR", csvValue = "NR"),
  LTE(label = "4G LTE", csvValue = "LTE"),
  WCDMA(label = "3G WCDMA", csvValue = "WCDMA"),
  GSM(label = "2G GSM", csvValue = "GSM"),
}

enum class CellRole(val csvValue: String) {
  SERVING("SERVING"),
  NEIGHBOR("NEIGHBOR"),
}

enum class NeighborFilter(val label: String) {
  ALL("All"),
  NR("5G NR"),
  LTE("4G LTE"),
}

data class SimSlotInfo(
  val subscriptionId: Int,
  val slotIndex: Int,
  val displayName: String,
  val carrierName: String,
  val mcc: String = "",
  val mnc: String = "",
)

data class GpsLocationData(
  val lat: Double = 0.0,
  val lon: Double = 0.0,
  val altitude: Double = 0.0,
  val accuracyMeters: Float = 0f,
  val hasFix: Boolean = false,
  val updatedAtMillis: Long = 0L,
)

data class CellMeasurement(
  val simSlotIndex: Int,
  val isServing: Boolean,
  val mcc: String,
  val mnc: String,
  val rat: RadioAccessTech,
  val arfcn: Int?,
  val band: String,
  val shortBand: String,
  val pci: Int?,
  val rsrp: Int?,
  val rsrq: Int?,
  val sinr: Double?,
  val timestampMillis: Long,
) {
  val plmn: String
    get() = if (mcc.isNotBlank() && mnc.isNotBlank()) "$mcc-$mnc" else "--"

  val arfcnLabel: String
    get() =
      when (rat) {
        RadioAccessTech.NR -> "NR-ARFCN"
        RadioAccessTech.LTE -> "EARFCN"
        RadioAccessTech.WCDMA -> "UARFCN"
        RadioAccessTech.GSM -> "ARFCN"
      }
}

data class RsrpHistoryPoint(
  val timestampMillis: Long,
  val rsrpDbm: Int,
  val rat: RadioAccessTech,
)

data class RfScannerSnapshot(
  val servingCell: CellMeasurement? = null,
  val neighborCells: List<CellMeasurement> = emptyList(),
  val allSimServingCells: List<CellMeasurement> = emptyList(),
  val availableSims: List<SimSlotInfo> = emptyList(),
  val selectedSimSlot: Int = 0,
  val gps: GpsLocationData = GpsLocationData(),
  val rsrpHistory: List<RsrpHistoryPoint> = emptyList(),
  val isLocationEnabled: Boolean = true,
  val isPollingActive: Boolean = false,
  val lastUpdatedMillis: Long = 0L,
)
