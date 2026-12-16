package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.telephony.CellIdentityGsm
import android.telephony.CellIdentityLte
import android.telephony.CellIdentityNr
import android.telephony.CellIdentityWcdma
import android.telephony.CellInfo
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellInfoWcdma
import android.telephony.CellSignalStrengthLte
import android.telephony.CellSignalStrengthNr
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.data.local.DriveTestDao
import com.example.data.local.DriveTestLogEntity
import com.example.model.CellMeasurement
import com.example.model.CellRole
import com.example.model.GpsLocationData
import com.example.model.RadioAccessTech
import com.example.model.RfScannerSnapshot
import com.example.model.RsrpHistoryPoint
import com.example.model.SimSlotInfo
import com.example.util.BandCalculator
import com.example.util.CsvExporter
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

class CellScannerRepository(
  private val context: Context,
  private val driveTestDao: DriveTestDao,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val ioExecutor = Dispatchers.IO.asExecutor()
  private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
  private val locationManager =
    context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
  private val baseTelephonyManager =
    context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
  private val subscriptionManager =
    context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager

  private val _snapshot = MutableStateFlow(RfScannerSnapshot())
  val snapshot: StateFlow<RfScannerSnapshot> = _snapshot.asStateFlow()

  private val _isRecording = MutableStateFlow(false)
  val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

  val loggedRowCount: Flow<Int> = driveTestDao.observeLogCount()

  private val pollMutex = Mutex()
  private val locationLock = Any()
  private val refreshSignal = Channel<Unit>(Channel.CONFLATED)

  private var pollingJob: Job? = null
  @Volatile private var isFusedListening = false
  @Volatile private var isPlatformLocationListening = false
  @Volatile private var isForeground = true

  private val locationCallback =
    object : LocationCallback() {
      override fun onLocationResult(result: LocationResult) {
        val loc = result.lastLocation ?: return
        publishLocation(loc)
      }
    }

  private val platformLocationListener =
    object : LocationListener {
      override fun onLocationChanged(location: Location) {
        publishLocation(location)
      }

      @Deprecated("Deprecated in Android API 29")
      override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

      override fun onProviderEnabled(provider: String) {}

      override fun onProviderDisabled(provider: String) {}
    }

  private fun publishLocation(loc: Location) {
    if (!loc.latitude.isFinite() || !loc.longitude.isFinite()) return
    // Ignore uninitialized (0.0, 0.0) without accuracy
    if (loc.latitude == 0.0 && loc.longitude == 0.0 && !loc.hasAccuracy()) return

    val alt = if (loc.hasAltitude() && loc.altitude.isFinite()) loc.altitude else 0.0
    val acc = if (loc.hasAccuracy() && loc.accuracy.isFinite()) loc.accuracy else 0f

    _snapshot.update { current ->
      current.copy(
        gps =
          GpsLocationData(
            lat = loc.latitude,
            lon = loc.longitude,
            altitude = alt,
            accuracyMeters = acc,
            hasFix = true,
            updatedAtMillis = System.currentTimeMillis(),
          )
      )
    }
  }

  /**
   * Android 10+ requires ACCESS_FINE_LOCATION (not just coarse) + READ_PHONE_STATE
   * to access TelephonyManager.requestCellInfoUpdate / getAllCellInfo.
   */
  fun hasRequiredPermissions(): Boolean {
    val fine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val phone =
      ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
        PackageManager.PERMISSION_GRANTED
    return fine && phone
  }

  fun hasCoarseOnlyLocation(): Boolean {
    val fine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return !fine && coarse
  }

  fun isLocationServiceEnabled(): Boolean {
    val lm = locationManager ?: return true
    return LocationManagerCompat.isLocationEnabled(lm)
  }

  fun setAppForeground(inForeground: Boolean) {
    isForeground = inForeground
    if (inForeground) {
      startScanning()
      triggerImmediateRefresh()
    } else if (!_isRecording.value) {
      stopScanning()
    }
  }

  fun startScanning() {
    if (pollingJob?.isActive == true) return
    if (hasRequiredPermissions()) {
      startLocationUpdates()
    }
    pollingJob =
      scope.launch {
        _snapshot.update { it.copy(isPollingActive = true) }
        while (isActive) {
          val cycleStart = System.currentTimeMillis()
          pollMutex.withLock { pollOnce() }
          val elapsed = System.currentTimeMillis() - cycleStart
          val remaining = (1000L - elapsed).coerceAtLeast(150L)
          // Wait for next 1 Hz tick OR immediate manual refresh signal
          withTimeoutOrNull(remaining) {
            refreshSignal.receive()
          }
        }
      }
  }

  fun stopScanning() {
    pollingJob?.cancel()
    pollingJob = null
    _snapshot.update { it.copy(isPollingActive = false) }
    stopLocationUpdates()
  }

  fun triggerImmediateRefresh() {
    if (pollingJob?.isActive != true) {
      startScanning()
    } else {
      refreshSignal.trySend(Unit)
    }
  }

  fun selectSimSlot(slotIndex: Int) {
    _snapshot.update { current ->
      current.copy(
        selectedSimSlot = slotIndex,
        rsrpHistory = emptyList(),
      )
    }
    triggerImmediateRefresh()
  }

  fun clearHistory() {
    _snapshot.update { it.copy(rsrpHistory = emptyList()) }
  }

  fun setRecording(enabled: Boolean) {
    _isRecording.value = enabled
    if (!enabled && !isForeground) {
      stopScanning()
    } else if (enabled && pollingJob?.isActive != true) {
      startScanning()
    }
  }

  suspend fun clearRecordedSession() {
    driveTestDao.clearLogs()
  }

  suspend fun getAllRecordedLogs(): List<DriveTestLogEntity> = driveTestDao.getAllLogs()

  fun onPermissionsChanged() {
    if (hasRequiredPermissions()) {
      startLocationUpdates()
    } else {
      stopLocationUpdates()
    }
    triggerImmediateRefresh()
  }

  @SuppressLint("MissingPermission")
  private fun startLocationUpdates() {
    if (!hasRequiredPermissions() || !isLocationServiceEnabled()) return

    synchronized(locationLock) {
      if (!isFusedListening) {
        try {
          val request =
            LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
              .setMinUpdateIntervalMillis(500L)
              .setMaxUpdateDelayMillis(1500L)
              .build()

          fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) publishLocation(loc)
          }
          isFusedListening = true
          fusedLocationClient
            .requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
            .addOnFailureListener {
              isFusedListening = false
              startPlatformLocationFallback()
            }
        } catch (_: Exception) {
          isFusedListening = false
          startPlatformLocationFallback()
        }
      }

      if (!_snapshot.value.gps.hasFix) {
        startPlatformLocationFallback()
      }
    }
  }

  @SuppressLint("MissingPermission")
  private fun startPlatformLocationFallback() {
    if (!hasRequiredPermissions() || !isLocationServiceEnabled()) return
    val lm = locationManager ?: return
    synchronized(locationLock) {
      if (isPlatformLocationListening) return
      try {
        val cachedGps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        val cachedNet = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        val bestCached =
          when {
            cachedGps != null && cachedNet != null ->
              if (cachedGps.time >= cachedNet.time) cachedGps else cachedNet
            else -> cachedGps ?: cachedNet
          }
        if (bestCached != null && !_snapshot.value.gps.hasFix) {
          publishLocation(bestCached)
        }

        if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
          lm.requestLocationUpdates(
            LocationManager.GPS_PROVIDER,
            1000L,
            0f,
            platformLocationListener,
            Looper.getMainLooper(),
          )
          isPlatformLocationListening = true
        }
        if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
          lm.requestLocationUpdates(
            LocationManager.NETWORK_PROVIDER,
            2000L,
            0f,
            platformLocationListener,
            Looper.getMainLooper(),
          )
          isPlatformLocationListening = true
        }
      } catch (_: Exception) {
        isPlatformLocationListening = false
      }
    }
  }

  private fun stopLocationUpdates() {
    synchronized(locationLock) {
      if (isFusedListening) {
        try {
          fusedLocationClient.removeLocationUpdates(locationCallback)
        } catch (_: Exception) {
          // Ignore cleanup errors
        } finally {
          isFusedListening = false
        }
      }
      if (isPlatformLocationListening) {
        try {
          locationManager?.removeUpdates(platformLocationListener)
        } catch (_: Exception) {
          // Ignore cleanup errors
        } finally {
          isPlatformLocationListening = false
        }
      }
    }
  }

  private suspend fun pollOnce() {
    val now = System.currentTimeMillis()
    val locationOn = isLocationServiceEnabled()
    val permsGranted = hasRequiredPermissions()

    if (!permsGranted || !locationOn) {
      stopLocationUpdates()
      _snapshot.update { current ->
        current.copy(
          isLocationEnabled = locationOn,
          lastUpdatedMillis = now,
        )
      }
      return
    }

    if (!isFusedListening && !isPlatformLocationListening) {
      startLocationUpdates()
    }

    val sims = readActiveSims()
    val state = _snapshot.value
    val effectiveSlot =
      if (sims.any { it.slotIndex == state.selectedSimSlot }) state.selectedSimSlot
      else sims.firstOrNull()?.slotIndex ?: 0

    val allParsedCells: List<CellMeasurement> =
      if (sims.isNotEmpty() && baseTelephonyManager != null) {
        coroutineScope {
          sims
            .map { sim ->
              async {
                val tm =
                  try {
                    baseTelephonyManager.createForSubscriptionId(sim.subscriptionId)
                  } catch (_: Exception) {
                    baseTelephonyManager
                  }
                val rawCells = fetchCellInfo(tm)
                parseCellInfoList(
                  rawCells = rawCells,
                  sim = sim,
                  tm = tm,
                  allSims = sims,
                  timestampMillis = now,
                )
              }
            }
            .awaitAll()
            .flatten()
        }
      } else if (baseTelephonyManager != null) {
        val defaultSim = buildDefaultSimInfo(baseTelephonyManager)
        val rawCells = fetchCellInfo(baseTelephonyManager)
        parseCellInfoList(
          rawCells = rawCells,
          sim = defaultSim,
          tm = baseTelephonyManager,
          allSims = listOf(defaultSim),
          timestampMillis = now,
        )
      } else {
        emptyList()
      }

    val deduplicated = deduplicateCells(allParsedCells)
    val servingCandidates = deduplicated.filter { it.isServing }
    val primaryServing =
      servingCandidates.firstOrNull { it.simSlotIndex == effectiveSlot }
        ?: servingCandidates.firstOrNull()

    val fallbackMcc = primaryServing?.mcc?.takeIf { it.isNotBlank() } ?: ""
    val fallbackMnc = primaryServing?.mnc?.takeIf { it.isNotBlank() } ?: ""

    val neighbors =
      deduplicated
        .filter { cell ->
          cell != primaryServing && !(cell.isServing && cell.simSlotIndex == effectiveSlot)
        }
        .map { cell ->
          if (cell.mcc.isBlank() || cell.mnc.isBlank()) {
            cell.copy(
              mcc = cell.mcc.ifBlank { fallbackMcc },
              mnc = cell.mnc.ifBlank { fallbackMnc },
            )
          } else {
            cell
          }
        }
        .sortedByDescending { it.rsrp ?: Int.MIN_VALUE }

    val updatedHistory =
      if (primaryServing?.rsrp != null) {
        (state.rsrpHistory + RsrpHistoryPoint(now, primaryServing.rsrp, primaryServing.rat))
          .takeLast(45)
      } else {
        state.rsrpHistory
      }

    val resolvedSims =
      sims.ifEmpty {
        listOf(buildDefaultSimInfo(baseTelephonyManager))
      }

    val newSnapshot =
      state.copy(
        servingCell = primaryServing,
        neighborCells = neighbors,
        allSimServingCells = servingCandidates,
        availableSims = resolvedSims,
        selectedSimSlot = effectiveSlot,
        rsrpHistory = updatedHistory,
        isLocationEnabled = locationOn,
        isPollingActive = true,
        lastUpdatedMillis = now,
      )
    _snapshot.value = newSnapshot
    recordSnapshotIfActive(newSnapshot)
  }

  private suspend fun recordSnapshotIfActive(snapshot: RfScannerSnapshot) {
    if (!_isRecording.value) return
    val serving = snapshot.servingCell
    val isoTimestamp = CsvExporter.formatIsoTimestamp(snapshot.lastUpdatedMillis)
    val lat = if (snapshot.gps.hasFix) snapshot.gps.lat else null
    val lon = if (snapshot.gps.hasFix) snapshot.gps.lon else null
    val alt = if (snapshot.gps.hasFix) snapshot.gps.altitude else null
    val rows = mutableListOf<DriveTestLogEntity>()

    if (serving != null) {
      rows +=
        DriveTestLogEntity(
          timestampIso = isoTimestamp,
          cellRole = CellRole.SERVING.csvValue,
          lat = lat,
          lon = lon,
          altitude = alt,
          mcc = serving.mcc,
          mnc = serving.mnc,
          rat = serving.rat.csvValue,
          arfcn = serving.arfcn,
          pci = serving.pci,
          rsrp = serving.rsrp,
          rsrq = serving.rsrq,
          sinr = serving.sinr,
          simSlot = serving.simSlotIndex,
        )
    }

    for (neighbor in snapshot.neighborCells) {
      rows +=
        DriveTestLogEntity(
          timestampIso = isoTimestamp,
          cellRole = CellRole.NEIGHBOR.csvValue,
          lat = lat,
          lon = lon,
          altitude = alt,
          mcc = neighbor.mcc,
          mnc = neighbor.mnc,
          rat = neighbor.rat.csvValue,
          arfcn = neighbor.arfcn,
          pci = neighbor.pci,
          rsrp = neighbor.rsrp,
          rsrq = neighbor.rsrq,
          sinr = neighbor.sinr,
          simSlot = neighbor.simSlotIndex,
        )
    }

    if (rows.isNotEmpty()) {
      driveTestDao.insertLogs(rows)
    }
  }

  private fun buildDefaultSimInfo(tm: TelephonyManager?): SimSlotInfo {
    val opName = tm?.networkOperatorName?.takeIf { it.isNotBlank() } ?: "SIM 1"
    val plmn = tm?.networkOperator.orEmpty()
    val mcc = if (plmn.length >= 3) plmn.substring(0, 3) else ""
    val mnc = if (plmn.length >= 5) plmn.substring(3) else ""
    return SimSlotInfo(
      subscriptionId = -1,
      slotIndex = 0,
      displayName = "SIM 1",
      carrierName = opName,
      mcc = mcc,
      mnc = mnc,
    )
  }

  @SuppressLint("MissingPermission")
  @Suppress("DEPRECATION")
  private fun readActiveSims(): List<SimSlotInfo> {
    return try {
      val list: List<SubscriptionInfo> = subscriptionManager?.activeSubscriptionInfoList.orEmpty()
      list
        .sortedBy { it.simSlotIndex }
        .map { info ->
          val slot = info.simSlotIndex.coerceAtLeast(0)
          val mcc =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              info.mccString.orEmpty()
            } else {
              info.mcc.validNonNegativeOrNull()?.toString()?.padStart(3, '0').orEmpty()
            }
          val mnc =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              info.mncString.orEmpty()
            } else {
              info.mnc.validNonNegativeOrNull()?.toString()?.padStart(2, '0').orEmpty()
            }
          SimSlotInfo(
            subscriptionId = info.subscriptionId,
            slotIndex = slot,
            displayName = "SIM ${slot + 1}",
            carrierName = info.carrierName?.toString()?.takeIf { it.isNotBlank() } ?: "Carrier",
            mcc = mcc,
            mnc = mnc,
          )
        }
    } catch (_: SecurityException) {
      emptyList()
    } catch (_: Exception) {
      emptyList()
    }
  }

  @SuppressLint("MissingPermission")
  private suspend fun fetchCellInfo(tm: TelephonyManager): List<CellInfo> {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val asyncResult =
        withTimeoutOrNull(900L) {
          suspendCancellableCoroutine<List<CellInfo>> { cont ->
            try {
              tm.requestCellInfoUpdate(
                ioExecutor,
                object : TelephonyManager.CellInfoCallback() {
                  override fun onCellInfo(cellInfo: MutableList<CellInfo>) {
                    if (cont.isActive) cont.resume(cellInfo.toList())
                  }

                  override fun onError(errorCode: Int, detail: Throwable?) {
                    if (cont.isActive) cont.resume(emptyList())
                  }
                },
              )
            } catch (_: SecurityException) {
              if (cont.isActive) cont.resume(emptyList())
            } catch (_: Exception) {
              if (cont.isActive) cont.resume(emptyList())
            }
          }
        }
      if (!asyncResult.isNullOrEmpty()) return asyncResult
    }

    return try {
      tm.allCellInfo.orEmpty()
    } catch (_: SecurityException) {
      emptyList()
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun parseCellInfoList(
    rawCells: List<CellInfo>,
    sim: SimSlotInfo,
    tm: TelephonyManager,
    allSims: List<SimSlotInfo>,
    timestampMillis: Long,
  ): List<CellMeasurement> {
    val parsed = mutableListOf<CellMeasurement>()
    val operatorPlmn = tm.networkOperator.orEmpty()
    val fallbackOperatorMcc =
      sim.mcc.ifBlank { if (operatorPlmn.length >= 3) operatorPlmn.substring(0, 3) else "" }
    val fallbackOperatorMnc =
      sim.mnc.ifBlank { if (operatorPlmn.length >= 5) operatorPlmn.substring(3) else "" }

    val signalStrength =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        try {
          tm.signalStrength
        } catch (_: Exception) {
          null
        }
      } else {
        null
      }

    val liveNrSs =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        signalStrength?.getCellSignalStrengths(CellSignalStrengthNr::class.java)?.firstOrNull()
      } else {
        null
      }

    val liveLteSs =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        signalStrength?.getCellSignalStrengths(CellSignalStrengthLte::class.java)?.firstOrNull()
      } else {
        null
      }

    for (cellInfo in rawCells) {
      when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && cellInfo is CellInfoNr -> {
          val id = cellInfo.cellIdentity as? CellIdentityNr ?: continue
          val ss = cellInfo.cellSignalStrength as? CellSignalStrengthNr ?: continue
          val rawMcc = id.mccString.orEmpty()
          val rawMnc = id.mncString.orEmpty()

          if (cellInfo.isRegistered && belongsToDifferentSim(rawMcc, rawMnc, sim, allSims)) {
            continue
          }

          val mcc =
            if (cellInfo.isRegistered) rawMcc.ifBlank { fallbackOperatorMcc } else rawMcc
          val mnc =
            if (cellInfo.isRegistered) rawMnc.ifBlank { fallbackOperatorMnc } else rawMnc
          val arfcn = id.nrarfcn.validNonNegativeOrNull()
          val bandInfo = BandCalculator.resolveNrBand(arfcn)
          val pci = id.pci.validNonNegativeOrNull()

          var rsrp =
            ss.ssRsrp.validRsrpOrNull()
              ?: ss.csiRsrp.validRsrpOrNull()
              ?: ss.dbm.validRsrpOrNull()
          var rsrq = ss.ssRsrq.validRsrqOrNull() ?: ss.csiRsrq.validRsrqOrNull()
          var sinr = parseNrSinr(ss.ssSinr) ?: parseNrSinr(ss.csiSinr)

          if (cellInfo.isRegistered && liveNrSs != null) {
            rsrp = rsrp ?: liveNrSs.ssRsrp.validRsrpOrNull() ?: liveNrSs.csiRsrp.validRsrpOrNull()
            rsrq = rsrq ?: liveNrSs.ssRsrq.validRsrqOrNull() ?: liveNrSs.csiRsrq.validRsrqOrNull()
            sinr = sinr ?: parseNrSinr(liveNrSs.ssSinr) ?: parseNrSinr(liveNrSs.csiSinr)
          }

          parsed +=
            CellMeasurement(
              simSlotIndex = sim.slotIndex,
              isServing = cellInfo.isRegistered,
              mcc = mcc,
              mnc = mnc,
              rat = RadioAccessTech.NR,
              arfcn = arfcn,
              band = bandInfo.fullName,
              shortBand = bandInfo.shortName,
              pci = pci,
              rsrp = rsrp,
              rsrq = rsrq,
              sinr = sinr,
              timestampMillis = timestampMillis,
            )
        }
        cellInfo is CellInfoLte -> {
          val id = cellInfo.cellIdentity
          val ss = cellInfo.cellSignalStrength
          val (rawMcc, rawMnc) = extractLtePlmn(id)

          if (cellInfo.isRegistered && belongsToDifferentSim(rawMcc, rawMnc, sim, allSims)) {
            continue
          }

          val mcc =
            if (cellInfo.isRegistered) rawMcc.ifBlank { fallbackOperatorMcc } else rawMcc
          val mnc =
            if (cellInfo.isRegistered) rawMnc.ifBlank { fallbackOperatorMnc } else rawMnc
          val arfcn = id.earfcn.validNonNegativeOrNull()
          val bandInfo = BandCalculator.resolveLteBand(arfcn)
          val pci = id.pci.validNonNegativeOrNull()

          var rsrp =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
              ss.rsrp.validRsrpOrNull() ?: ss.dbm.validRsrpOrNull()
            } else {
              ss.dbm.validRsrpOrNull()
            }
          var rsrq =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
              ss.rsrq.validRsrqOrNull()
            } else {
              null
            }
          var sinr =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
              parseLteSinr(ss.rssnr)
            } else {
              null
            }

          if (cellInfo.isRegistered && liveLteSs != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            rsrp = rsrp ?: liveLteSs.rsrp.validRsrpOrNull() ?: liveLteSs.dbm.validRsrpOrNull()
            rsrq = rsrq ?: liveLteSs.rsrq.validRsrqOrNull()
            sinr = sinr ?: parseLteSinr(liveLteSs.rssnr)
          }

          parsed +=
            CellMeasurement(
              simSlotIndex = sim.slotIndex,
              isServing = cellInfo.isRegistered,
              mcc = mcc,
              mnc = mnc,
              rat = RadioAccessTech.LTE,
              arfcn = arfcn,
              band = bandInfo.fullName,
              shortBand = bandInfo.shortName,
              pci = pci,
              rsrp = rsrp,
              rsrq = rsrq,
              sinr = sinr,
              timestampMillis = timestampMillis,
            )
        }
        cellInfo is CellInfoWcdma -> {
          val id = cellInfo.cellIdentity
          val ss = cellInfo.cellSignalStrength
          val (rawMcc, rawMnc) = extractWcdmaPlmn(id)
          if (cellInfo.isRegistered && belongsToDifferentSim(rawMcc, rawMnc, sim, allSims)) {
            continue
          }
          val mcc =
            if (cellInfo.isRegistered) rawMcc.ifBlank { fallbackOperatorMcc } else rawMcc
          val mnc =
            if (cellInfo.isRegistered) rawMnc.ifBlank { fallbackOperatorMnc } else rawMnc
          val uarfcn = id.uarfcn.validNonNegativeOrNull()
          val bandInfo = BandCalculator.resolveWcdmaBand(uarfcn)
          val psc = id.psc.validNonNegativeOrNull()
          val rscp = ss.dbm.validRsrpOrNull()
          val ecNo =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
              ss.ecNo.validRsrqOrNull()
            } else {
              null
            }

          parsed +=
            CellMeasurement(
              simSlotIndex = sim.slotIndex,
              isServing = cellInfo.isRegistered,
              mcc = mcc,
              mnc = mnc,
              rat = RadioAccessTech.WCDMA,
              arfcn = uarfcn,
              band = bandInfo.fullName,
              shortBand = bandInfo.shortName,
              pci = psc,
              rsrp = rscp,
              rsrq = ecNo,
              sinr = null,
              timestampMillis = timestampMillis,
            )
        }
        cellInfo is CellInfoGsm -> {
          val id = cellInfo.cellIdentity
          val ss = cellInfo.cellSignalStrength
          val (rawMcc, rawMnc) = extractGsmPlmn(id)
          if (cellInfo.isRegistered && belongsToDifferentSim(rawMcc, rawMnc, sim, allSims)) {
            continue
          }
          val mcc =
            if (cellInfo.isRegistered) rawMcc.ifBlank { fallbackOperatorMcc } else rawMcc
          val mnc =
            if (cellInfo.isRegistered) rawMnc.ifBlank { fallbackOperatorMnc } else rawMnc
          val arfcn = id.arfcn.validNonNegativeOrNull()
          val bandInfo = BandCalculator.resolveGsmBand(arfcn)
          val bsic = id.bsic.validNonNegativeOrNull()
          val rssi = ss.dbm.validRsrpOrNull()

          parsed +=
            CellMeasurement(
              simSlotIndex = sim.slotIndex,
              isServing = cellInfo.isRegistered,
              mcc = mcc,
              mnc = mnc,
              rat = RadioAccessTech.GSM,
              arfcn = arfcn,
              band = bandInfo.fullName,
              shortBand = bandInfo.shortName,
              pci = bsic,
              rsrp = rssi,
              rsrq = null,
              sinr = null,
              timestampMillis = timestampMillis,
            )
        }
      }
    }
    return parsed
  }

  private fun belongsToDifferentSim(
    cellMcc: String,
    cellMnc: String,
    currentSim: SimSlotInfo,
    allSims: List<SimSlotInfo>,
  ): Boolean {
    if (allSims.size <= 1 || cellMcc.isBlank() || cellMnc.isBlank()) return false
    if (currentSim.mcc.isBlank() || currentSim.mnc.isBlank()) return false
    val matchesCurrent = cellMcc == currentSim.mcc && cellMnc == currentSim.mnc
    if (matchesCurrent) return false
    return allSims.any { other ->
      other.slotIndex != currentSim.slotIndex && other.mcc == cellMcc && other.mnc == cellMnc
    }
  }

  @Suppress("DEPRECATION")
  private fun extractLtePlmn(id: CellIdentityLte): Pair<String, String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      id.mccString.orEmpty() to id.mncString.orEmpty()
    } else {
      val mcc = id.mcc.validNonNegativeOrNull()?.toString()?.padStart(3, '0').orEmpty()
      val mnc = id.mnc.validNonNegativeOrNull()?.toString()?.padStart(2, '0').orEmpty()
      mcc to mnc
    }
  }

  @Suppress("DEPRECATION")
  private fun extractWcdmaPlmn(id: CellIdentityWcdma): Pair<String, String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      id.mccString.orEmpty() to id.mncString.orEmpty()
    } else {
      val mcc = id.mcc.validNonNegativeOrNull()?.toString()?.padStart(3, '0').orEmpty()
      val mnc = id.mnc.validNonNegativeOrNull()?.toString()?.padStart(2, '0').orEmpty()
      mcc to mnc
    }
  }

  @Suppress("DEPRECATION")
  private fun extractGsmPlmn(id: CellIdentityGsm): Pair<String, String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      id.mccString.orEmpty() to id.mncString.orEmpty()
    } else {
      val mcc = id.mcc.validNonNegativeOrNull()?.toString()?.padStart(3, '0').orEmpty()
      val mnc = id.mnc.validNonNegativeOrNull()?.toString()?.padStart(2, '0').orEmpty()
      mcc to mnc
    }
  }

  private fun deduplicateCells(cells: List<CellMeasurement>): List<CellMeasurement> {
    val seen = LinkedHashMap<String, CellMeasurement>()
    for (cell in cells) {
      val key = "${cell.simSlotIndex}_${cell.rat}_${cell.pci}_${cell.arfcn}_${cell.isServing}"
      val existing = seen[key]
      if (existing == null || (cell.rsrp ?: Int.MIN_VALUE) > (existing.rsrp ?: Int.MIN_VALUE)) {
        seen[key] = cell
      }
    }
    return seen.values.toList()
  }

  private fun Int.isUnavailable(): Boolean {
    if (this == Int.MAX_VALUE || this == Int.MIN_VALUE) return true
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && this == CellInfo.UNAVAILABLE) return true
    return false
  }

  private fun Int.validNonNegativeOrNull(): Int? {
    if (isUnavailable() || this < 0) return null
    return this
  }

  private fun Int.validRsrpOrNull(): Int? {
    if (isUnavailable()) return null
    // 3GPP RSRP / RSCP / RSSI valid range is -160 dBm to -20 dBm; filter out 0, -1, 99, etc.
    return if (this in -160..-20) this else null
  }

  private fun Int.validRsrqOrNull(): Int? {
    if (isUnavailable()) return null
    // 3GPP RSRQ / EcNo valid range is -50 dB to +20 dB
    return if (this in -50..20) this else null
  }

  private fun parseNrSinr(raw: Int): Double? {
    if (raw.isUnavailable()) return null
    return if (raw in -25..45) raw.toDouble() else null
  }

  private fun parseLteSinr(raw: Int): Double? {
    if (raw.isUnavailable()) return null
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      when (raw) {
        in -25..40 -> raw.toDouble()
        in -250..400 -> raw / 10.0
        else -> null
      }
    } else {
      // Android 8/9 HALs reported rssnr in 0.1 dB units (-200..300)
      if (raw in -250..350) raw / 10.0 else null
    }
  }
}
