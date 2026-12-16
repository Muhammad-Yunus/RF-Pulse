package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "drive_test_logs")
data class DriveTestLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val timestampIso: String,
  val cellRole: String,
  val lat: Double?,
  val lon: Double?,
  val altitude: Double?,
  val mcc: String,
  val mnc: String,
  val rat: String,
  val arfcn: Int?,
  val pci: Int?,
  val rsrp: Int?,
  val rsrq: Int?,
  val sinr: Double?,
  val simSlot: Int,
)
