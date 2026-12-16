package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.DriveTestLogEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

object CsvExporter {
  private const val CSV_HEADER =
    "timestamp,cell_role,lat,lon,altitude,mcc,mnc,rat,arfcn,pci,rsrp,rsrq,sinr"

  fun generateFilename(nowMillis: Long = System.currentTimeMillis()): String {
    val formatter = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    return "rf_scan_${formatter.format(Date(nowMillis))}.csv"
  }

  fun formatIsoTimestamp(millis: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
    formatter.timeZone = TimeZone.getTimeZone("UTC")
    return formatter.format(Date(millis))
  }

  fun serializeToCsv(logs: List<DriveTestLogEntity>): String {
    val sb = StringBuilder()
    sb.appendLine(CSV_HEADER)
    for (log in logs) {
      val latStr = log.lat?.takeIf { it.isFinite() }?.let { String.format(Locale.US, "%.6f", it) } ?: ""
      val lonStr = log.lon?.takeIf { it.isFinite() }?.let { String.format(Locale.US, "%.6f", it) } ?: ""
      val altStr = log.altitude?.takeIf { it.isFinite() }?.let { String.format(Locale.US, "%.1f", it) } ?: ""
      val mccStr = escapeCsv(log.mcc)
      val mncStr = escapeCsv(log.mnc)
      val arfcnStr = log.arfcn?.toString() ?: ""
      val pciStr = log.pci?.toString() ?: ""
      val rsrpStr = log.rsrp?.toString() ?: ""
      val rsrqStr = log.rsrq?.toString() ?: ""
      val sinrStr =
        log.sinr?.takeIf { it.isFinite() }?.let {
          if (it % 1.0 == 0.0) it.roundToInt().toString()
          else String.format(Locale.US, "%.1f", it)
        } ?: ""

      sb.append(log.timestampIso)
        .append(',')
        .append(log.cellRole)
        .append(',')
        .append(latStr)
        .append(',')
        .append(lonStr)
        .append(',')
        .append(altStr)
        .append(',')
        .append(mccStr)
        .append(',')
        .append(mncStr)
        .append(',')
        .append(log.rat)
        .append(',')
        .append(arfcnStr)
        .append(',')
        .append(pciStr)
        .append(',')
        .append(rsrpStr)
        .append(',')
        .append(rsrqStr)
        .append(',')
        .append(sinrStr)
        .append('\n')
    }
    return sb.toString()
  }

  fun writeCsvToUri(context: Context, uri: Uri, csvContent: String): Result<Unit> = runCatching {
    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
      outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
        writer.write(csvContent)
      }
    } ?: error("Unable to open destination file stream")
  }

  fun createShareCsvIntent(context: Context, filename: String, csvContent: String): Result<Intent> =
    runCatching {
      val exportDir = File(context.cacheDir, "exports")
      if (!exportDir.exists()) exportDir.mkdirs()
      // Remove stale temporary export files so cache doesn't grow unboundedly
      exportDir.listFiles()?.forEach { oldFile ->
        if (oldFile.isFile) oldFile.delete()
      }
      val csvFile = File(exportDir, filename)
      csvFile.writeText(csvContent, Charsets.UTF_8)

      val contentUri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", csvFile)

      val sendIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = "text/csv"
          putExtra(Intent.EXTRA_STREAM, contentUri)
          putExtra(Intent.EXTRA_SUBJECT, "RF Pulse Drive-Test Log ($filename)")
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      Intent.createChooser(sendIntent, "Share RF Drive-Test CSV")
    }

  private fun escapeCsv(value: String): String {
    if (value.contains(',') || value.contains('"') || value.contains('\n')) {
      return "\"${value.replace("\"", "\"\"")}\""
    }
    return value
  }
}
