package com.example

import com.example.data.local.DriveTestLogEntity
import com.example.model.RadioAccessTech
import com.example.util.BandCalculator
import com.example.util.CsvExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RfPulseUnitTest {

  @Test
  fun bandCalculator_resolvesNrAndLteBands() {
    val nr40 = BandCalculator.resolveBand(RadioAccessTech.NR, 460000)
    assertEquals("n40", nr40.shortName)
    assertEquals("n40 (2300 MHz)", nr40.fullName)

    val lteB3 = BandCalculator.resolveBand(RadioAccessTech.LTE, 1350)
    assertEquals("B3", lteB3.shortName)
    assertEquals("B3 (1800 MHz)", lteB3.fullName)
  }

  @Test
  fun csvExporter_producesExactHeaderAndRowFormat() {
    val logs =
      listOf(
        DriveTestLogEntity(
          id = 1L,
          timestampIso = "2026-12-15T22:30:01Z",
          cellRole = "SERVING",
          lat = -6.175402,
          lon = 106.827151,
          altitude = 24.5,
          mcc = "510",
          mnc = "10",
          rat = "NR",
          arfcn = 460000,
          pci = 348,
          rsrp = -78,
          rsrq = -11,
          sinr = 18.0,
          simSlot = 0,
        ),
        DriveTestLogEntity(
          id = 2L,
          timestampIso = "2026-12-15T22:30:02Z",
          cellRole = "SERVING",
          lat = null,
          lon = null,
          altitude = null,
          mcc = "510",
          mnc = "10",
          rat = "LTE",
          arfcn = 1350,
          pci = 124,
          rsrp = -85,
          rsrq = -12,
          sinr = null,
          simSlot = 0,
        ),
      )
    val csv = CsvExporter.serializeToCsv(logs)
    val lines = csv.trim().lines()
    assertEquals(
      "timestamp,cell_role,lat,lon,altitude,mcc,mnc,rat,arfcn,pci,rsrp,rsrq,sinr",
      lines[0],
    )
    assertEquals(
      "2026-12-15T22:30:01Z,SERVING,-6.175402,106.827151,24.5,510,10,NR,460000,348,-78,-11,18",
      lines[1],
    )
    assertEquals(
      "2026-12-15T22:30:02Z,SERVING,,,,510,10,LTE,1350,124,-85,-12,",
      lines[2],
    )
    assertTrue(CsvExporter.generateFilename().startsWith("rf_scan_"))
    assertTrue(CsvExporter.generateFilename().endsWith(".csv"))
  }
}
