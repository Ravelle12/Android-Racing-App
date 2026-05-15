# RaveTech Drive — GitHub Copilot Instructions

## What this app is

RaveTech Drive is a Kotlin Android app for the Samsung S24 Ultra.
It connects to a Draggy GPS v1 device over Bluetooth to capture high-accuracy
10Hz GPS timing data for drag racing and road performance tracking.
The app projects its UI to an Audi RS3 8V2 MMI head unit via wired USB Android Auto.
No OBD. No car telemetry. Data sources are Draggy Bluetooth only, with phone GPS as fallback.

---

## Tech stack

| Layer | Choice |
|---|---|
| Language | Kotlin |
| Phone UI | Jetpack Compose + Material3 |
| Car UI | Car App Library (androidx.car.app) |
| DI | Hilt |
| Local DB | Room |
| Backend | Firebase (Auth + Firestore + Realtime Database) |
| Networking | Ktor Client |
| Async | Kotlin Coroutines + StateFlow |
| Build | Gradle KTS |
| Min SDK | 26 |

---

## Project structure

```
com.ravetech.drive/
├── di/
│   └── AppModule.kt
├── data/
│   ├── bluetooth/
│   │   └── DraggySource.kt           # BT RFCOMM socket, NMEA stream
│   ├── local/
│   │   ├── AppDatabase.kt
│   │   ├── RunDao.kt
│   │   └── RunEntity.kt
│   └── remote/
│       ├── FirebaseAuthService.kt
│       ├── FirebaseRunService.kt
│       └── FirebaseRaceService.kt    # RTDB live positions
├── domain/
│   ├── model/
│   │   ├── RaceRun.kt
│   │   ├── LiveTelemetry.kt
│   │   ├── RaceRoom.kt
│   │   └── OpponentPosition.kt
│   ├── TelemetryAggregator.kt        # G-force, benchmarks, splits
│   ├── QuarterMileTracker.kt         # Launch detection, 402m splits
│   ├── GhostCar.kt                   # Personal best replay
│   └── RaceCommentator.kt            # TTS + Claude API post-run
├── service/
│   └── DriveService.kt               # Foreground service, keeps BT alive
├── auto/
│   ├── RaveTechCarService.kt         # CarAppService entry point
│   ├── HomeScreen.kt
│   ├── RaceScreen.kt                 # NavigationTemplate + SurfaceCallback
│   └── HistoryScreen.kt
└── ui/
    ├── theme/
    │   ├── Theme.kt
    │   └── Color.kt
    ├── screen/
    │   ├── LoginScreen.kt
    │   ├── HomeScreen.kt
    │   ├── RaceScreen.kt
    │   ├── LobbyScreen.kt
    │   ├── LiveRaceScreen.kt
    │   ├── HistoryScreen.kt
    │   └── LeaderboardScreen.kt
    └── MainNavGraph.kt
```

---

## Core domain models

```kotlin
data class LiveTelemetry(
    val speedKph: Double = 0.0,
    val gForce: Double = 0.0,
    val distanceM: Double = 0.0,
    val elapsedS: Double = 0.0,
    val peakSpeedKph: Double = 0.0,
    val peakGForce: Double = 0.0,
    val time0to60: Double? = null,
    val time0to100: Double? = null,
    val time0to160: Double? = null,
    val time0to200: Double? = null,
    val split60ft: Double? = null,
    val split330ft: Double? = null,
    val split660ft: Double? = null,
    val split1000ft: Double? = null,
    val split1320ft: Double? = null,
    val trapSpeedKph: Double? = null
)

data class RaceRun(
    val id: String,
    val et: Double,
    val trapSpeedKph: Double,
    val split60ft: Double?,
    val split330ft: Double?,
    val split660ft: Double?,
    val split1000ft: Double?,
    val time0to60: Double?,
    val time0to100: Double?,
    val timestamp: Long
)

sealed class DraggyFrame {
    data class Speed(val kph: Double) : DraggyFrame()
    data class Position(
        val speedKph: Double,
        val lat: Double,
        val lon: Double,
        val timestamp: Long
    ) : DraggyFrame()
}

data class OpponentPosition(
    val progress: Double,   // 0.0–1.0 down the strip
    val speedKph: Double,
    val timestamp: Long
)

sealed class RunEvent {
    data object LaunchDetected : RunEvent()
    data object RunAborted : RunEvent()
    data class SplitUpdate(
        val distanceM: Double,
        val speedKph: Double,
        val elapsedS: Double,
        val splits: Map<String, Double>
    ) : RunEvent()
    data class RunComplete(val run: RaceRun) : RunEvent()
}
```

---

## Design system — exact colours

```kotlin
// ui/theme/Color.kt
val Cyan    = Color(0xFF00D4FF)   // primary — speed, splits, your car
val Amber   = Color(0xFFF0A030)   // secondary — opponent/ghost car, benchmarks
val Green   = Color(0xFF00FF88)   // success — GPS connected, ahead of ghost
val Purple  = Color(0xFF7C3AED)   // AI commentator
val BgPrimary   = Color(0xFF0A0A0A)
val BgSurface   = Color(0xFF0D1117)
val BgCard      = Color(0xFF111820)
val BorderDim   = Color(0xFF1E2530)
val TextMuted   = Color(0xFF4A5568)
val TextPrimary = Color(0xFFF0F0F0)
```

All UI uses this dark theme exclusively. No light mode. Monospace font for all
numeric readouts. Compose `fontVariantNumeric = FontVariantNumeric.TabularNums`
on every number to prevent layout shift.

---

## Draggy Bluetooth connection

Draggy GPS v1 connects over Bluetooth Classic SPP (Serial Port Profile).
USB powers the device only — all data comes via Bluetooth.

```kotlin
val SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

// NMEA sentences to parse:
// \$GPVTG → field[7] = speed in km/h
// \$GPRMC → field[7] = speed in knots, field[3/4] = lat, field[5/6] = lon
// Parse with split(",") — never use regex on NMEA

// Speed conversion: knots * 1.852 = km/h
// Distance integration: avgSpeedMs = ((speedA + speedB) / 2) / 3.6
//                       distanceDelta = avgSpeedMs * dt_seconds
```

Always handle `readLine()` in a try-catch. If null or exception, close and emit
a disconnected state — never crash the service.

---

## Quarter mile detection

A run starts when speed exceeds 8 km/h from near-zero.
Splits fire at these exact distances (metres):

```
60ft   = 18.288m
330ft  = 100.584m
660ft  = 201.168m
1000ft = 304.8m
1320ft = 402.336m  ← quarter mile, run complete
```

Velocity benchmarks fire when speed crosses: 60, 100, 160, 200 km/h.
G-force = (delta_speed_ms) / (delta_time_s) / 9.81

---

## Android Auto

Android Auto connects via wired USB from the S24 Ultra to the car.
Uses Car App Library (androidx.car.app), NOT MediaSession or Navigation APIs.

The race screen uses `NavigationTemplate` with `SurfaceCallback`:
- `onSurfaceAvailable` → store surface, draw immediately
- `onSurfaceDestroyed` → null the surface reference
- Draw via `surface.lockCanvas(null)` / `surface.unlockCanvasAndPost(canvas)`
- Never draw on the main thread — use a dedicated render coroutine

The strip map draws two cars (yours = cyan, opponent = amber) side by side.
Your car is always in the left lane. Opponent/ghost is in the right lane.

---

## Firebase schema

### Firestore
```
users/{uid}       → username, carName, personalBest, totalRuns
runs/{runId}      → userId, et, trapKph, allSplits, timestamp, synced
raceRooms/{code}  → hostId, guestId, status, createdAt
```

### Realtime Database (low-latency, used during active race only)
```
/liveRace/{roomCode}/host  → { progress, speedKph, ts }
/liveRace/{roomCode}/guest → { progress, speedKph, ts }
```

Push position updates at every Draggy frame during an active race.
Read opponent updates via `addValueEventListener`, wrap in `callbackFlow`.

---

## AI commentator

TTS (Android TextToSpeech) fires at each GPS distance trigger during the run.
These are pre-scripted — no API call during the run.

Claude API fires AFTER the run completes (3s delay), generates 1–2 sentence
coaching note comparing current run to personal best. Speak result via TTS.

```kotlin
model = "claude-sonnet-4-20250514"
max_tokens = 120
// System: "You are a drag racing coach. 1-2 spoken sentences only.
//          No symbols or formatting. Reference specific split times."
```

API key stored in local.properties as ANTHROPIC_API_KEY, never committed.

---

## Coding conventions

- All async work in Kotlin coroutines. No RxJava, no callbacks except Android APIs.
- ViewModels expose `StateFlow`, never `LiveData`.
- Repository pattern: ViewModels never touch Room or Firebase directly.
- `DriveService` is the single source of truth for live telemetry during a session.
- Compose screens use `collectAsStateWithLifecycle()`, never `collectAsState()`.
- Hilt `@Singleton` for all repositories and services.
- `sealed class` for all state (connected/connecting/disconnected, run events).
- Unit test all domain logic (TelemetryAggregator, QuarterMileTracker, GhostCar)
  with mocked Flow inputs before any UI or hardware testing.

---

## What NOT to do

- Do not add OBD, ELM327, or any car data beyond Draggy GPS
- Do not use LiveData — StateFlow only
- Do not call Firebase directly from a ViewModel — always via repository
- Do not draw on the Android Auto surface from the main thread
- Do not store the Anthropic API key in any file that gets committed
- Do not use Glide or Coil — no image loading needed in this app
- Do not use ConstraintLayout — Compose only for phone UI
- Do not use Google Maps SDK — the strip is a custom Canvas drawing, not a map

---

## Key distances for the strip canvas

```
Strip total:   402.336m
Car Y position = (distanceCovered / 402.336).coerceIn(0.0, 1.0) * stripHeight
Your car X:    stripCenterX - laneOffset   (left lane)
Ghost car X:   stripCenterX + laneOffset   (right lane)
```

Split line Y positions (from bottom of strip, as percentage of strip height):
```
60ft   → 4.55%
330ft  → 25.0%
660ft  → 50.0%
1000ft → 75.7%
Finish → 100%
```
