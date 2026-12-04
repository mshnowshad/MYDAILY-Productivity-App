# MYDAILY

An offline-first everyday productivity Android application built with **Kotlin** and **Jetpack Compose** using the **Calm Focus Slate & Teal** Material 3 design system.

MYDAILY keeps all user data locally on the device using **Room** and **Jetpack DataStore**, with full runtime bilingual support for **English** and **বাংলা (Bangla)**.

---

## Features

### Implemented

- **Income & Expense Tracker** (`screens/tools/income_expense`)
  - Offline SQLite ledger powered by Room (`transactions` table) with exact integer (`amountPaisa`) arithmetic.
  - Supports **Income** and **Expense** CRUD (add, edit, delete with confirmation dialog).
  - Consistent form field order: **Note → Amount → Category → Date → Save**.
  - Transaction cards prioritize **Note**, followed by **Category**, **Date**, and clearly formatted amounts.
  - **Due / Loan (`ঋণ`) Category Rules:** Stored as an Income category while kept separate from **All Income** and **Net Balance** (`Net Balance = All Income (excluding Due) - All Expense`).
  - Search by note/category (English & বাংলা) and filter by type (All / Income / Expense), date range (Today, This Week, This Month, Custom), and category.
- **Customizable Home Dashboard** (`screens/home`)
  - Live financial overview card showing **Net Balance**, **All Income**, **All Expense**, and **Due / Loan**.
  - Reorder, show/hide, or reset dashboard widget cards via `CustomizeDashboardSheet`.
  - Changes persist permanently across app restarts in Jetpack DataStore Preferences.
- **Pinned Tool Shortcuts Bar** (`components/PinnedToolsBar.kt`)
  - Pin up to 2 quick-access tools directly above the bottom navigation bar (`PinToolsBottomSheet`).
  - Supports 0, 1, or 2 pinned tools and preserves selection and order across restarts.
- **Bilingual Language System (English / বাংলা)** (`core/localization`)
  - Instant in-app switching between **English** (`en`) and **বাংলা** (`bn`) from **Settings → Language**, backed by `res/values/` and `res/values-bn/`.
- **Theme & Display Currency** (`screens/settings`)
  - **Theme Selector:** Light Mode, Dark Mode, or System Default.
  - **Display-Only Currency Selector:** `BDT (৳)` (default), `USD ($)`, `EUR (€)`, `GBP (£)`, `INR (₹)`. Changing display currency updates symbols without altering or recalculating saved transaction amounts or stored currency codes.
- **Centralized Data Export & Import** (`Settings → Data Management`)
  - Uses Android Storage Access Framework (`CreateDocument` / `OpenDocument`) — no broad storage permissions required.
  - Supports **JSON** (structured backup) and **CSV** (UTF-8 with BOM for বাংলা text compatibility).
  - Safe import flow: file validation, live record preview, duplicate detection, and conflict resolution (`Skip duplicates`, `Replace matching`, or `Import new only`).

### Planned / Placeholder Modules

The architecture and dashboard cards are already scaffolded for four additional tools (currently displaying preview/UI state only):

- `habit_tracker` — Habit Tracker
- `clock_tools` — Clock, Stopwatch & Focus Timer
- `water_reminder` — Water Reminder & Quiet Hours
- `shorts_blocker` — Shorts & Reels Blocker

---

## Tech Stack

| Category | Technology |
| :--- | :--- |
| Language | Kotlin (`2.4.21`) |
| UI Toolkit | Jetpack Compose + Material Design 3 (`Compose BOM 2024.09.00`) |
| Architecture | MVVM + Repository Pattern (`ViewModel`, `StateFlow`) |
| Local Database | Room (`2.7.0`) with KSP (`2.3.14`) |
| Preferences Storage | Jetpack DataStore Preferences (`1.1.7`) |
| Async & Concurrency | Kotlin Coroutines & Flow (`1.10.2`) |
| JSON Serialization | Moshi (`1.15.2`) |
| Build System | Android Gradle Plugin (`9.1.1`) with Version Catalog (`libs.versions.toml`) |
| SDK Levels | `minSdk 24` · `targetSdk 36` · `compileSdk 36` |
| Testing | JUnit 4, Kotlinx Coroutines Test, Robolectric (`4.16.1`) |

---

## Project Structure

```text
MYDAILY/
├── gradle/libs.versions.toml             # Centralized dependency & plugin catalog
└── app/src/main/
    ├── AndroidManifest.xml
    ├── res/
    │   ├── values/strings.xml            # English resources
    │   └── values-bn/strings.xml         # Bangla (বাংলা) resources
    └── java/com/example/
        ├── MainActivity.kt               # Edge-to-edge host + DataStore startup gate
        ├── components/                   # Shared bottom bar, pinned bar, cards, headers
        ├── core/
        │   ├── currency/                 # Display currency definitions & formatting
        │   ├── data/
        │   │   ├── database/             # Room database, DAO, entity
        │   │   ├── export/               # JSON & CSV exporters
        │   │   ├── importdata/           # JSON & CSV importers
        │   │   ├── models/               # Data models
        │   │   ├── preferences/          # UserPreferencesRepository (DataStore)
        │   │   ├── repositories/         # TransactionRepository & data source
        │   │   └── validation/           # Import/backup validation & conflict rules
        │   └── localization/             # Runtime EN/BN locale provider
        ├── navigation/
        │   └── AppNavigation.kt          # Tab routing & tool navigation
        ├── previews/                     # Jetpack Compose @Preview suites
        ├── screens/
        │   ├── home/                     # Home Dashboard UI, state, ViewModel, cards
        │   ├── settings/                 # Settings UI, DataManagementViewModel, sheets
        │   └── tools/
        │       ├── ToolsScreen.kt
        │       ├── ToolsUiState.kt       # MydailyToolId & tool metadata
        │       ├── income_expense/       # Income & Expense Tracker + Due rules
        │       ├── habit_tracker/        # Upcoming module
        │       ├── clock_tools/          # Upcoming module
        │       ├── water_reminder/       # Upcoming module
        │       └── shorts_blocker/       # Upcoming module
        └── theme/                        # Color, Typography, Dimensions, Theme
```

---

## Getting Started

### Prerequisites

- **Android Studio** (supporting AGP `9.1.1` and JDK `11`+)
- **Android SDK 36** installed

### Build & Run

1. Clone the repository:
   ```bash
   git clone <your-repo-url>
   cd MYDAILY
   ```
2. Open the project in Android Studio and let Gradle sync, or build from the command line:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   *(If running in an environment where global `gradle` is used instead of the wrapper, run `gradle :app:assembleDebug`.)*

3. Install on a connected device or emulator, or locate the built APK at:
   `app/build/outputs/apk/debug/app-debug.apk`

### Running Tests

Run the local JVM unit test suites:

```bash
./gradlew :app:testDebugUnitTest \
  --tests "com.example.ExampleUnitTest" \
  --tests "com.example.TransactionCrudAndBalanceTest" \
  --tests "com.example.ExportImportAndPreferencesTest" \
  --tests "com.example.DashboardAndPinPersistenceTest"
```

---

## Privacy & Permissions

MYDAILY works offline for its core money tracking, dashboard customization, and backup features without requiring broad storage permissions (`READ_EXTERNAL_STORAGE`) or mandatory cloud accounts—backups are explicitly saved/restored by the user through the Android file picker.
