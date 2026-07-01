# ChargeTrack Pro ⚡

ChargeTrack Pro is a premium, secure, native Android application written in Kotlin utilizing Jetpack Compose and Material Design 3. The app tracks power source connections/disconnections, calculates elapsed charging durations in the background, calculates hardware indices (like voltage, heat, technology), and presents beautiful custom visual insights.

---

## 🎨 Visual Identity & Theme
- **Branding**: Vibrant Crimson Charging Red (`#D32F2F`) and Clean White/Charcoal Slate backdrops.
- **Micro-animations**: Dynamic pulsing circular charger emblem on the splash entry card.
- **Dynamic Adaptability**: Premium native Dark and Light mode support reading from localized UserSettings.
- **Canvas Engines**: Custom-drawn, highly performant bar charts, donut segments, and progress heatbars—built directly using Compose canvas draw blocks (no external web interfaces required).

---

## ⚙️ Key Features

### 1. Advanced Background Charging Tracker
- Robust **Foreground Service** (`ChargingTrackerService`) to guarantee 100% reliable tracking on Android 10 to Android 16 (fully accommodating energy optimizations).
- Dynamic broadcast monitoring, capturing AC, USB, and wireless sources natively.
- **Boot Completed Receiver** (`BootCompletedReceiver`) automatically restores monitoring active states immediately if the device restarts.

### 2. Multi-Tier History Log & Filters
- Retains comprehensive charging records including action types, battery percentages, exact date-stamps, temperature, voltage, and session durations.
- Interactive text search query matching action types or source plug states.
- Rapid filter buttons for **Today**, **Last 7 Days**, **Last 30 Days**.
- Selective deletion of individual records or wiping the entire history.

### 3. Live Hardware Diagnostics Engine
- Displays live, real-time parameters:
  - Battery Percentage Ring
  - Core Health Status (e.g. Good, Overheat, Over-voltage)
  - Heat Indicators (°C)
  - Electric Voltage Potential (mV)
  - Storage Chemical Tech (e.g., Li-ion, Li-Po)

### 4. Interactive Performance Statistics
- **Weekly Activity Chart**: Custom drawn bar graph indicating charging session frequencies.
- **Connection Ratio**: Custom drawn donut chart indicating Connected vs. Disconnected ratios.
- **Daily Hour density**: Heat distribution categorizing cycles into Morning, Afternoon, Evening, and Night, analyzing user behavior.

### 5. Native PDF & CSV Report Exporter
- Robust **CSV log generator** creating Excel-compatible files.
- High-fidelity **PDF doc engine** utilizing the native Android `PdfDocument` graphics writer, implementing page-break margins for large data sets.
- Safe integration of `FileProvider` to instantly trigger system chooser shares without exposing raw folder paths.

### 6. Local Secure Sandbox Guarantee
- Entirely local SQLite architecture utilizing Room DB.
- **No Internet Permissions** declared—ensuring 100% security and privacy.
- Optional automatic cleaning loops after 7, 30, or 90 days.

---

## 🏗️ Architecture Structure

The applet follows a clean, decoupled **MVVM (Model-View-ViewModel)** and **Repository Pattern**:

```
com.example
├── MainActivity.kt               # Central coordinator: permissions, main tabs
├── data                          # Room SQLite engine
│   ├── AppDatabase.kt            # DB abstract Singleton
│   ├── ChargingDao.kt            # All query definitions
│   ├── ChargingHistory.kt        # history data model
│   └── UserSettings.kt           # global settings model
├── receiver
│   └── BootCompletedReceiver.kt  # Restarts service on device boot
├── service
│   └── ChargingTrackerService.kt # Foreground service tracking connections
├── ui
│   ├── screens
│   │   ├── DashboardScreen.kt    # Home dashboard, indicators & recent lists
│   │   ├── HistoryScreen.kt      # Searches, filter ranges, deletions
│   │   ├── SettingsScreen.kt     # Sound/vibe alerts, theme selections, auto-cleanups
│   │   ├── SplashScreen.kt       # Pulse branding entry screen
│   │   └── StatisticsScreen.kt   # Canvas charts, pattern distribution curves
│   └── theme
│       ├── Color.kt              # Red/White custom colors
│       ├── Theme.kt              # Material 3 dark/light palettes
│       └── Type.kt               # Typography definitions
└── util
    └── Exporter.kt               # Native PDF & CSV file generators & shares
```

---

## 🛠️ Diagnostics & Code Quality
- Build validation completed successfully.
- Implements accessible touch targets exceeding `48.dp`.
- Complies with Jetpack Compose performance standards using scoped `Flow` combinations and key constraints.
