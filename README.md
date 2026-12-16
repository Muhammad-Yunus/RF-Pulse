<div align="center">

<img src="docs/logo.png" width="112" height="112" alt="RF Pulse Logo" />

# RF Pulse

**Real-Time Dual-SIM 5G NR / 4G LTE Cellular RF Scanner & Drive-Test Logger for Android**

[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024--36)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Room](https://img.shields.io/badge/Room-2.7.0-0F172A?style=for-the-badge&logo=sqlite&logoColor=white)](https://developer.android.com/training/data-storage/room)
[![CI Build](https://img.shields.io/badge/GitHub%20Actions-CI%2FCD-2088FF?style=for-the-badge&logo=githubactions&logoColor=white)](.github/workflows/android-ci.yml)

*Built for RF engineers, field testers, and network enthusiasts — zero mock data, real hardware `TelephonyManager` telemetry, Dual-SIM slot inspection, GPS-tagged drive-test recording, and instant CSV export.*

[Overview](#-screenshots) • [Architecture](#-apps-system-architecture) • [Project Structure](#-project-structure) • [Tech Stack](#-tech-stack) • [How to Build](#-how-to-build) • [How to Deploy](#-how-to-deploy)

</div>

---

## 📱 Screenshots

<div align="center">

<table>
  <tr>
    <td align="center" width="33.3%">
      <img src="docs/screenshot-serving-cell.jpg" width="260" alt="Serving Cell Screen" />
      <br />
      <strong>Serving Cell</strong>
      <br />
      <sub>Live RSRP waveform, Dual-SIM selector, segmented SINR meter &amp; 3GPP serving parameters</sub>
    </td>
    <td align="center" width="33.3%">
      <img src="docs/screenshot-rf-scanner.jpg" width="260" alt="RF Scanner Screen" />
      <br />
      <strong>RF Scanner</strong>
      <br />
      <sub>Tower sector telemetry, live GPS lock, 1 Hz Room drive-test logger &amp; CSV export/share</sub>
    </td>
    <td align="center" width="33.3%">
      <img src="docs/screenshot-neighboring-cells.jpg" width="260" alt="Neighboring Cells Screen" />
      <br />
      <strong>Neighboring Cells</strong>
      <br />
      <sub>Serving vs. Best Neighbor gauge, handover margin status, RAT filters &amp; PCI cell list</sub>
    </td>
  </tr>
</table>

</div>

---

## ✨ Key Capabilities

- **100% Real Hardware Telemetry:** Reads live cell data directly from Android `TelephonyManager` (`requestCellInfoUpdate` on API 29+ with `allCellInfo` and `SignalStrength` fallbacks) and validates all RSRP, RSRQ, SINR, ARFCN, and PCI values against 3GPP bounds.
- **Dual-SIM & Multi-RAT Support:** Detects active SIM subscriptions via `SubscriptionManager` (`createForSubscriptionId`), supporting **5G NR**, **4G LTE**, **3G WCDMA**, and **2G GSM** with automatic band/frequency resolution (`BandCalculator`).
- **GPS-Synchronized Drive-Test Logging:** Fuses RF telemetry with `FusedLocationProviderClient` (plus `LocationManager` fallback) and stores every sample at 1 Hz in **Room SQLite**.
- **CSV Export & Instant Share:** Exports `serving` and `neighbor` drive-test logs via Storage Access Framework (SAF) or shares directly through `FileProvider` with header:
  `timestamp,cell_role,lat,lon,altitude,mcc,mnc,rat,arfcn,pci,rsrp,rsrq,sinr`.
- **Fluent Mica & Acrylic UI:** Custom Jetpack Compose Canvas charts (RSRP area waveform, sector radiation tower visual, segmented SINR bars, semi-circular handover gauge) with adaptive `NavigationBar` / `NavigationRail` layout.

---

## 📁 Project Structure

```text
RF-Pulse/
├── .github/
│   └── workflows/
│       └── android-ci.yml                  # CI/CD pipeline (Unit Tests, Debug/Release APK & AAB, GitHub Releases)
├── docs/                                   # README visual assets (logo & app screenshots)
│   ├── logo.png
│   ├── screenshot-serving-cell.jpg
│   ├── screenshot-rf-scanner.jpg
│   └── screenshot-neighboring-cells.jpg
├── gradle/
│   ├── libs.versions.toml                  # Version catalog (AGP, Kotlin, Compose, Room, Play Services)
│   └── wrapper/
├── app/
│   ├── build.gradle.kts                    # App module Gradle configuration & signingConfigs
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml         # Location/Phone permissions & FileProvider declaration
│       │   ├── res/
│       │   │   ├── font/                   # Bundled Plus Jakarta Sans & JetBrains Mono fonts
│       │   │   ├── mipmap-*/               # Adaptive & legacy launcher icons
│       │   │   ├── values/                 # App strings, colors, base XML theme
│       │   │   └── xml/file_paths.xml      # FileProvider cache paths for CSV sharing
│       │   └── java/com/example/
│       │       ├── MainActivity.kt         # Edge-to-edge host, permission flow, HorizontalPager & adaptive nav
│       │       ├── data/
│       │       │   ├── CellScannerRepository.kt  # Real 1 Hz TelephonyManager + GPS polling engine
│       │       │   └── local/
│       │       │       ├── DriveTestDao.kt       # Room DAO queries & transactional inserts
│       │       │       ├── DriveTestLogEntity.kt # Drive-test row entity (serving + neighbors)
│       │       │       └── RfPulseDatabase.kt    # Room database singleton (v2)
│       │       ├── model/
│       │       │   └── CellTelemetryModels.kt    # Domain models (RAT, CellTowerInfo, SimSlotInfo, Snapshot)
│       │       ├── ui/
│       │       │   ├── MainViewModel.kt          # StateFlow orchestration, recording & CSV actions
│       │       │   ├── components/
│       │       │   │   ├── FluentComponents.kt   # Mica/Acrylic cards, pills, metric rows & permission banners
│       │       │   │   └── RfCanvasCharts.kt     # Waveform chart, tower graphic, SINR bar & neighbor gauge
│       │       │   ├── screens/
│       │       │   │   ├── ServingCellScreen.kt      # Screen 1: Live RSRP chart & serving parameters
│       │       │   │   ├── RfScannerScreen.kt        # Screen 2: Sector overview, GPS lock & logger controls
│       │       │   │   └── NeighboringCellsScreen.kt # Screen 3: Handover margin & filterable neighbor list
│       │       │   └── theme/
│       │       │       ├── Color.kt              # Fluent Light tokens (Mica, Acrylic, Lime, Obsidian)
│       │       │       ├── Theme.kt              # Material 3 LightColorScheme
│       │       │       └── Type.kt               # Plus Jakarta Sans + JetBrains Mono typography
│       │       └── util/
│       │           ├── BandCalculator.kt         # 3GPP ARFCN/EARFCN/UARFCN to Band & MHz mapper
│       │           └── CsvExporter.kt            # CSV serializer, SAF writer & FileProvider share helper
│       ├── test/java/com/example/
│       │   ├── ExampleRobolectricTest.kt
│       │   ├── ExampleUnitTest.kt
│       │   └── RfPulseUnitTest.kt                # Unit tests for BandCalculator & CsvExporter
│       └── androidTest/java/com/example/
│           └── ExampleInstrumentedTest.kt
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

---

## 🏗 Apps System Architecture

RF Pulse follows **MVVM + Unidirectional Data Flow (UDF)** with strict separation between hardware telemetry acquisition, domain validation, local Room persistence, and declarative Compose rendering.

```text
┌───────────────────────────────────────────────────────────────────────────────┐
│                         UI Layer (Jetpack Compose M3)                         │
│   ServingCellScreen  │  RfScannerScreen  │  NeighboringCellsScreen            │
│   Custom Canvas Charts (RfCanvasCharts)  •  Fluent Mica/Acrylic Components    │
└───────────────────────────────────────┬───────────────────────────────────────┘
                                        │ observes StateFlow<RfPulseUiState>
                                        ▼
┌───────────────────────────────────────────────────────────────────────────────┐
│                          Presentation Layer (MVVM)                            │
│  MainViewModel                                                                │
│  • Foreground lifecycle gating (ON_START / ON_STOP)                           │
│  • Dual-SIM selection, neighbor RAT filter & sort state                       │
│  • Recording toggle, Room batch persistence & SAF / FileProvider CSV triggers │
└──────────────┬──────────────────────────────────────────┬─────────────────────┘
               │ 1 Hz Coroutine Flow                      │ suspend read/write
               ▼                                          ▼
┌──────────────────────────────────────────┐  ┌─────────────────────────────────┐
│     Hardware & Telemetry Repository      │  │     Local Persistence & Export  │
│  CellScannerRepository                   │  │  RfPulseDatabase (Room SQLite)  │
│  • Mutex + Conflated refresh Channel     │  │  • DriveTestDao                 │
│  • Parallel Dual-SIM async reads         │  │  • DriveTestLogEntity           │
│  • TelephonyManager.requestCellInfoUpdate│  │                                 │
│  • 3GPP range validation + BandCalculator│  │  CsvExporter                    │
│  • FusedLocationProvider + LocationMgr   │  │  • SAF CreateDocument & Share   │
└──────────────────────────────────────────┘  └─────────────────────────────────┘
```

### Runtime Data Flow
1. **Lifecycle-Aware Polling:** `MainActivity` toggles `viewModel.setForeground(true/false)` on `ON_START` / `ON_STOP` so RF & GPS polling runs only while active.
2. **Parallel Dual-SIM Scan:** `CellScannerRepository` queries each active subscription concurrently via `coroutineScope` (`async`/`awaitAll`), normalizes RAT-specific fields (`CellInfoNr`, `CellInfoLte`, `CellInfoWcdma`, `CellInfoGsm`), and resolves human-readable bands via `BandCalculator`.
3. **Location Synchronization:** Latest GPS fix (`FusedLocationProviderClient` high-accuracy stream with `LocationManager` fallback) is attached to each `RfScannerSnapshot`.
4. **Drive-Test Recording:** When recording is active, every 1 Hz snapshot writes the serving cell and all detected neighbors atomically into Room via `DriveTestDao`.

---

## 🛠 Tech Stack

| Category | Technology | Version | Purpose |
| :--- | :--- | :--- | :--- |
| **Language** | Kotlin | `2.4.21` | Primary application language |
| **UI Toolkit** | Jetpack Compose (BOM) | `2024.09.00` | Declarative Material 3 UI & custom Canvas charts |
| **Async / Reactive** | Kotlin Coroutines & Flow | `1.10.2` | 1 Hz polling, concurrent Dual-SIM reads, `StateFlow` |
| **Architecture** | AndroidX Lifecycle / ViewModel | `2.8.7` | Lifecycle-aware state collection (`collectAsStateWithLifecycle`) |
| **Local Database** | Room + KSP | `2.7.0` / `2.3.14` | Persistent drive-test sample logging (`SQLite`) |
| **Location Services** | Play Services Location | `21.3.0` | `FusedLocationProviderClient` GPS coordinates & altitude |
| **Cellular Telemetry** | Android `TelephonyManager` | SDK `24–36` | `requestCellInfoUpdate`, `allCellInfo`, `SubscriptionManager` |
| **Typography** | Plus Jakarta Sans & JetBrains Mono | Bundled `.ttf` | Geometric display/body + monospace RF readouts |
| **Build System** | Android Gradle Plugin / Gradle | `9.1.1` / `9.3.1` | Kotlin DSL build & resource packaging |
| **Testing** | JUnit 4 & Robolectric | `4.13.2` / `4.16.1` | JVM unit tests & Android resource tests |
| **CI/CD** | GitHub Actions | `v4` | Automated testing, APK/AAB signing & GitHub Releases |

---

## 🔨 How to Build

### Prerequisites
- **JDK 21** (Eclipse Temurin recommended)
- **Android SDK** (`compileSdk = 36.1`, `minSdk = 24`, `targetSdk = 36`)
- Physical Android device with active SIM & Location enabled for real cellular telemetry testing

### 1. Clone the Repository
```bash
git clone https://github.com/<your-username>/RF-Pulse.git
cd RF-Pulse
chmod +x gradlew
```

### 2. Run Unit Tests
```bash
./gradlew :app:testDebugUnitTest --no-daemon
```

### 3. Build Debug APK
```bash
./gradlew :app:assembleDebug --no-daemon
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

### 4. Build Signed Release APK & AAB
Set signing environment variables consumed by `app/build.gradle.kts`, then run the release tasks:
```bash
export KEYSTORE_PATH="/path/to/my-upload-key.jks"
export STORE_PASSWORD="your_store_password"
export KEY_PASSWORD="your_key_password"

./gradlew :app:assembleRelease :app:bundleRelease --no-daemon
```
Outputs:
- **APK:** `app/build/outputs/apk/release/app-release.apk`
- **AAB:** `app/build/outputs/bundle/release/app-release.aab`

> **Required Runtime Permissions:** On first launch, grant **Precise Location** (`ACCESS_FINE_LOCATION`) and **Phone** (`READ_PHONE_STATE`), and ensure device **Location** is turned on—Android blocks `TelephonyManager` cell readings when Location is disabled.

---

## 🚀 How to Deploy

This repository includes a complete CI/CD pipeline at [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml).

### 1. Configure GitHub Repository Secrets
In **Settings → Secrets and variables → Actions**, add:

| Secret Name | Required | Description |
| :--- | :--- | :--- |
| `RELEASE_KEYSTORE_BASE64` | Recommended | Base64-encoded `.jks` upload keystore (alias: `upload`). If omitted, CI generates an ephemeral keystore for testing. |
| `STORE_PASSWORD` | With keystore | Keystore password for the release `.jks` |
| `KEY_PASSWORD` | With keystore | Key password for alias `upload` |
| `GEMINI_API_KEY` | Optional | Optional `.env` build config injection if extended later |

To encode your `.jks` keystore cleanly on Linux/macOS:
```bash
base64 -w 0 my-upload-key.jks
```

### 2. Automated CI Builds
Every `push` or `pull_request` to `main` / `master`:
1. **`build-debug`:** Runs `:app:testDebugUnitTest`, builds `app-debug.apk`, signs with v1/v2/v3 via `apksigner`, verifies `zipalign`, and uploads the `rfpulse-debug-apk` artifact.
2. **`build-release`:** Builds and signs `app-release.apk` and `app-release.aab`, uploading both as `rfpulse-release-apk` and `rfpulse-release-aab` workflow artifacts.

### 3. Publish a Versioned GitHub Release
Push a semantic version tag (`v*`) to trigger automatic GitHub Release creation with attached APK & AAB binaries:
```bash
git tag v1.0.0
git push origin v1.0.0
```

### 4. Google Play Console Distribution
Download `app-release.aab` from the GitHub Release (or the `rfpulse-release-aab` workflow artifact) and upload it directly to your **Internal Testing** or **Production** track in Google Play Console.
