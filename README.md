# MYDAILY

An offline-first everyday productivity Android app built with **Kotlin** and **Jetpack Compose** using Material Design 3.

MYDAILY saves all user data locally on the device using **Room** and **Jetpack DataStore**, with instant in-app language switching between **English** and **বাংলা (Bangla)**.

---

## What We Did (Implemented)

### 1. Income & Expense Tracker (`screens/tools/income_expense`)
- Offline SQLite ledger powered by Room (`AppDatabase` v3) with exact integer (`amountPaisa`) arithmetic.
- Full **Income** and **Expense** CRUD (add, edit, delete with confirmation).
- Financial system entities: **Transactions**, **Accounts**, **People**, **Categories**, **Receivables**, **Payables**, and **Settlements**.
- **Due / Loan (`ঋণ`) Rules:** Stored separately from **All Income** and **Net Balance**.
- Search by note or category (English & বাংলা) and filter by type, date range, and category.

### 2. Task Manager (`screens/tools/task_manager`)
- Offline Room-backed task storage (`TaskEntity` / `TaskDao`).
- Date bucketing (`TaskDateBucketer`), task creation, editing, completion toggling, and live summary integration on the Home Dashboard.

### 3. Flip Clock — Phase 1 (`screens/tools/flip_clock`)
- **Single-Row Landscape Desk Clock:** Centered mechanical split-flap clock with one card per digit and a crisp horizontal split seam at the exact midpoint of each card.
- **3D Split-Flap Animation:** Upper and lower halves align pixel-for-pixel and animate only when a digit actually changes.
- **Large Digits & 3 Font Styles:** Bold, card-filling digits calibrated per typeface so text stays centered and inside every card:
  - `Roboto Bold / Inter Black` (default)
  - `Arial Black / Helvetica Neue Bold` (bundled `archivo_black.ttf`)
  - `Oswald / Bebas Neue` (bundled `bebas_neue.ttf`)
- **Pinch-to-Zoom:** Two-finger pinch outward to zoom in and inward to zoom out, scaling cards, digits, and spacing proportionally while staying centered and within screen boundaries.
- **AM/PM Inside Minute Card:** Small `AM`/`PM` text placed in the top-right corner of the minute ones card in 12-hour mode (clear of the digit and center seam), and completely hidden in 24-hour mode.
- **Top Status Info:** Live Date & Day at top-left and custom live Battery icon, percentage, and charging indicator at top-right.
- **Global Theme Consistency:** Uses the app's global Material 3 Dark and Light `ColorScheme` (no hardcoded pure black dark background, and clear card borders + middle seam in Light Mode).
- **Controls & Android System Behavior:** Tap screen to show/hide Back and Settings buttons (auto-hides after inactivity), 12h/24h format toggle, Show Seconds toggle, Font Style selector (persisted in DataStore), landscape lock, immersive full-screen mode, keep-screen-on, and clean restoration on exit.

### 4. Home Dashboard, Navigation, Settings & Backup
- **Customizable Home Dashboard** (`screens/home`): Reorder, show/hide, or reset dashboard cards (`CustomizeDashboardSheet`), saved in DataStore.
- **Pinned Tool Shortcuts Bar** (`components/PinnedToolsBar.kt`): Pin 0, 1, or 2 quick-access tools above the bottom bar (defaults to Income & Expense and Task Manager).
- **Bilingual Support** (`core/localization`): Live switching between **English** (`en`) and **বাংলা** (`bn`) from Settings.
- **Theme & Display Currency** (`screens/settings`): Light, Dark, or System theme, plus display-only currency selector (`BDT ৳`, `USD $`, `EUR €`, `GBP £`, `INR ₹`).
- **Local Backup & Restore** (`Settings → Data Management`): JSON and CSV (UTF-8 with BOM) export/import using Android Storage Access Framework (`CreateDocument` / `OpenDocument`) with validation and duplicate conflict handling.

---

## What Is Working & Verified

- **App Build:** Debug compilation (`./gradlew :app:assembleDebug`) succeeds cleanly.
- **JVM Unit Tests:** Pure-JVM unit tests pass, including:
  - `FlipClockLogicTest` (time formatting, midnight/timezone ticks, battery parsing, split-panel geometry, font style sizing, global theme palette, pinch-zoom clamping, and in-card AM/PM clearance)
  - `TaskManagerLogicTest`
  - `FinancialSystemUpgradeTest`
  - `TransactionCrudAndBalanceTest`
  - `ExportImportAndPreferencesTest`
  - `DashboardAndPinPersistenceTest`
  - `ExampleUnitTest`
- **Not Verified on Real Hardware:** Because this build environment has no live Android emulator or physical device, on-device visual rendering, touch/pinch gestures, real battery broadcasts, and screen orientation transitions have not been manually tested on a phone yet.
- **Known Test Environment Limit:** `ExampleRobolectricTest` requires downloading Android SDK 36 Robolectric jars, which is unavailable offline in this container.

---

## What We Didn't Do Yet (Not Implemented / Planned)

- **Flip Clock Future Phases:**
  - Countdown Timer (not implemented yet)
  - Stopwatch (not implemented yet)
  - Swipe navigation between clock modes (not implemented yet)
- **Upcoming Tools** (listed in `ToolsUiState.kt` with `isImplemented = false`):
  - **Habit Tracker** (`HABIT_TRACKER`)
  - **Water Reminder** (`WATER_REMINDER`)
  - **Shorts & Reels Blocker** (`SHORTS_BLOCKER`)
- **Cloud Sync & Accounts:** Not implemented — all data stays strictly offline on the device.
- **Prebuilt APK in Repo:** Copied APK files (`APK_DOWNLOAD/app-debug.apk` and `.build-outputs/app-debug.apk`) were removed on request. You can generate a fresh APK anytime using Gradle.

---

## Tech Stack

| Category | Technology |
| :--- | :--- |
| Language | Kotlin |
| UI Toolkit | Jetpack Compose + Material Design 3 |
| Architecture | MVVM + Repository Pattern (`ViewModel`, `StateFlow`) |
| Local Database | Room (`AppDatabase` v3) with KSP |
| Preferences Storage | Jetpack DataStore Preferences |
| Async & Concurrency | Kotlin Coroutines & Flow |
| JSON Serialization | Moshi |
| Build System | Gradle Kotlin DSL with Version Catalog (`gradle/libs.versions.toml`) |
| SDK Levels | `minSdk 24` · `targetSdk 36` · `compileSdk 36` |
| Testing | JUnit 4, Kotlinx Coroutines Test, Robolectric |

---

## Project Structure

```text
MYDAILY/
├── gradle/libs.versions.toml             # Dependency & plugin catalog
└── app/src/main/
    ├── AndroidManifest.xml
    ├── res/
    │   ├── font/                         # Bundled clock fonts (archivo_black.ttf, bebas_neue.ttf)
    │   ├── values/strings.xml            # English strings
    │   └── values-bn/strings.xml         # Bangla (বাংলা) strings
    └── java/com/example/
        ├── MainActivity.kt               # Edge-to-edge host + DataStore startup gate
        ├── components/                   # Bottom bar, pinned tools bar, shared cards
        ├── core/
        │   ├── currency/                 # Display currency formatting
        │   ├── data/                     # Room database, migrations, DAOs, repositories, export/import, preferences
        │   └── localization/             # Runtime EN/BN locale provider
        ├── navigation/
        │   └── AppNavigation.kt          # Tab routing & tool navigation
        ├── screens/
        │   ├── home/                     # Home Dashboard UI, state, ViewModel, customizable cards
        │   ├── settings/                 # Settings UI & DataManagementViewModel
        │   └── tools/
        │       ├── ToolsScreen.kt
        │       ├── ToolsUiState.kt       # MydailyToolId & tool metadata
        │       ├── income_expense/       # Income & Expense Tracker (implemented)
        │       ├── task_manager/         # Task Manager (implemented)
        │       └── flip_clock/           # Flip Clock Phase 1 (implemented)
        └── theme/                        # Color, Typography, Dimensions, Theme
```

---

## Build & Test Commands

Build the debug APK:

```bash
./gradlew :app:assembleDebug
```

The built APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`

Run the local JVM unit tests:

```bash
./gradlew :app:testDebugUnitTest \
  --tests "com.example.FlipClockLogicTest" \
  --tests "com.example.TaskManagerLogicTest" \
  --tests "com.example.FinancialSystemUpgradeTest" \
  --tests "com.example.TransactionCrudAndBalanceTest" \
  --tests "com.example.ExportImportAndPreferencesTest" \
  --tests "com.example.DashboardAndPinPersistenceTest" \
  --tests "com.example.ExampleUnitTest"
```

---

## Privacy & Permissions

MYDAILY runs offline without requiring cloud accounts or broad storage permissions (`READ_EXTERNAL_STORAGE`). Backups are exported and imported only when the user picks a file using Android's system file picker.
