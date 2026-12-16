package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CellScannerRepository
import com.example.data.local.RfPulseDatabase
import com.example.model.CellMeasurement
import com.example.model.NeighborFilter
import com.example.model.RadioAccessTech
import com.example.model.RfScannerSnapshot
import com.example.util.CsvExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RfUiState(
  val snapshot: RfScannerSnapshot = RfScannerSnapshot(),
  val isRecording: Boolean = false,
  val loggedRowCount: Int = 0,
  val neighborFilter: NeighborFilter = NeighborFilter.ALL,
  val sortNeighborsDescending: Boolean = true,
  val hasPermissions: Boolean = false,
  val hasCoarseOnly: Boolean = false,
  val statusMessage: String? = null,
) {
  val filteredNeighbors: List<CellMeasurement>
    get() {
      val filtered =
        when (neighborFilter) {
          NeighborFilter.ALL -> snapshot.neighborCells
          NeighborFilter.NR -> snapshot.neighborCells.filter { it.rat == RadioAccessTech.NR }
          NeighborFilter.LTE -> snapshot.neighborCells.filter { it.rat == RadioAccessTech.LTE }
        }
      return if (sortNeighborsDescending) {
        filtered.sortedByDescending { it.rsrp ?: Int.MIN_VALUE }
      } else {
        filtered.sortedBy { it.rsrp ?: Int.MAX_VALUE }
      }
    }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val database = RfPulseDatabase.getInstance(application)
  private val repository = CellScannerRepository(application, database.driveTestDao())

  private val neighborFilter = MutableStateFlow(NeighborFilter.ALL)
  private val sortDescending = MutableStateFlow(true)
  private val hasPermissions = MutableStateFlow(repository.hasRequiredPermissions())
  private val hasCoarseOnly = MutableStateFlow(repository.hasCoarseOnlyLocation())
  private val statusMessage = MutableStateFlow<String?>(null)

  private data class AuxState(
    val filter: NeighborFilter,
    val sortDesc: Boolean,
    val perms: Boolean,
    val coarseOnly: Boolean,
    val message: String?,
  )

  private val auxStateFlow =
    combine(neighborFilter, sortDescending, hasPermissions, hasCoarseOnly, statusMessage) {
      filter,
      sortDesc,
      perms,
      coarseOnly,
      msg ->
      AuxState(filter, sortDesc, perms, coarseOnly, msg)
    }

  val uiState: StateFlow<RfUiState> =
    combine(
        repository.snapshot,
        repository.isRecording,
        repository.loggedRowCount,
        auxStateFlow,
      ) { snapshot, recording, rowCount, aux ->
        RfUiState(
          snapshot = snapshot,
          isRecording = recording,
          loggedRowCount = rowCount,
          neighborFilter = aux.filter,
          sortNeighborsDescending = aux.sortDesc,
          hasPermissions = aux.perms,
          hasCoarseOnly = aux.coarseOnly,
          statusMessage = aux.message,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue =
          RfUiState(
            hasPermissions = repository.hasRequiredPermissions(),
            hasCoarseOnly = repository.hasCoarseOnlyLocation(),
          ),
      )

  init {
    repository.startScanning()
  }

  fun setForeground(inForeground: Boolean) {
    repository.setAppForeground(inForeground)
  }

  fun onPermissionsResult() {
    val granted = repository.hasRequiredPermissions()
    val coarseOnly = repository.hasCoarseOnlyLocation()
    hasPermissions.value = granted
    hasCoarseOnly.value = coarseOnly
    repository.onPermissionsChanged()
    if (coarseOnly) {
      statusMessage.value = "Precise Location is required by Android to read CellInfo."
    } else if (!granted) {
      statusMessage.value = "Location & Phone permissions are required for live RF telemetry."
    }
  }

  fun refreshNow() {
    hasPermissions.value = repository.hasRequiredPermissions()
    hasCoarseOnly.value = repository.hasCoarseOnlyLocation()
    repository.triggerImmediateRefresh()
    statusMessage.value = "Refreshing cellular & GPS telemetry..."
  }

  fun cycleSimSlot() {
    val sims = uiState.value.snapshot.availableSims
    if (sims.size <= 1) {
      statusMessage.value = "Single SIM active (${sims.firstOrNull()?.carrierName ?: "SIM 1"})"
      return
    }
    val current = uiState.value.snapshot.selectedSimSlot
    val currentIdx = sims.indexOfFirst { it.slotIndex == current }.coerceAtLeast(0)
    val nextSim = sims[(currentIdx + 1) % sims.size]
    repository.selectSimSlot(nextSim.slotIndex)
    statusMessage.value = "Switched to ${nextSim.displayName} (${nextSim.carrierName})"
  }

  fun clearHistory() {
    repository.clearHistory()
  }

  fun setNeighborFilter(filter: NeighborFilter) {
    neighborFilter.value = filter
  }

  fun toggleNeighborSort() {
    sortDescending.value = !sortDescending.value
    statusMessage.value =
      if (sortDescending.value) "Sorted strongest RSRP first" else "Sorted weakest RSRP first"
  }

  fun toggleRecording() {
    val next = !uiState.value.isRecording
    if (next && !uiState.value.hasPermissions) {
      statusMessage.value = "Grant Precise Location & Phone permissions first."
      return
    }
    if (next && !uiState.value.snapshot.isLocationEnabled) {
      statusMessage.value = "Enable device Location service before recording."
      return
    }
    repository.setRecording(next)
    statusMessage.value =
      if (next) "Drive-test logging started (1 Hz)" else "Drive-test logging paused"
  }

  fun clearRecordedSession() {
    viewModelScope.launch {
      repository.clearRecordedSession()
      statusMessage.value = "Cleared recorded drive-test buffer"
    }
  }

  fun exportCsvToUri(context: Context, uri: Uri) {
    viewModelScope.launch {
      val logs = withContext(Dispatchers.IO) { repository.getAllRecordedLogs() }
      if (logs.isEmpty()) {
        statusMessage.value = "No logged samples yet. Tap Record first."
        return@launch
      }
      val csv = withContext(Dispatchers.Default) { CsvExporter.serializeToCsv(logs) }
      val result = withContext(Dispatchers.IO) { CsvExporter.writeCsvToUri(context, uri, csv) }
      statusMessage.value =
        if (result.isSuccess) "Saved ${logs.size} rows to CSV"
        else "CSV export failed: ${result.exceptionOrNull()?.localizedMessage}"
    }
  }

  fun shareCsv(context: Context) {
    viewModelScope.launch {
      val logs = withContext(Dispatchers.IO) { repository.getAllRecordedLogs() }
      if (logs.isEmpty()) {
        statusMessage.value = "No logged samples yet. Tap Record first."
        return@launch
      }
      val filename = CsvExporter.generateFilename()
      val csv = withContext(Dispatchers.Default) { CsvExporter.serializeToCsv(logs) }
      val intentResult =
        withContext(Dispatchers.IO) { CsvExporter.createShareCsvIntent(context, filename, csv) }
      intentResult
        .onSuccess { intent ->
          try {
            context.startActivity(intent)
          } catch (_: Exception) {
            statusMessage.value = "No app available to share CSV files."
          }
        }
        .onFailure { err ->
          statusMessage.value = "Unable to share CSV: ${err.localizedMessage}"
        }
    }
  }

  fun showMessage(message: String) {
    statusMessage.value = message
  }

  fun consumeStatusMessage() {
    statusMessage.value = null
  }

  override fun onCleared() {
    super.onCleared()
    repository.stopScanning()
  }
}
