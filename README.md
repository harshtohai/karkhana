# Karkhana (कारखाना)

> Simple, tiny (**1.47 MB**), **100% offline** Android app for contractors to manage sites, workers, attendance, daily wages, machines, consumables, and site hisab.

[![Platform](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%E2%80%9335)-0F172A?style=flat-square)](https://developer.android.com)
[![APK Size](https://img.shields.io/badge/Release%20APK-1.47%20MB-D97706?style=flat-square)](https://github.com/harshtohai/karkhana/releases/latest)
[![Offline](https://img.shields.io/badge/Data-100%25%20Offline%20Room%20SQLite-15803D?style=flat-square)](docs/architecture.md)
[![Languages](https://img.shields.io/badge/Languages-English%20%7C%20%E0%A4%B9%E0%A4%BF%E0%A4%A8%E0%A5%8D%E0%A4%A6%E0%A5%80-1D4ED8?style=flat-square)](#features)

## Download

- **Direct APK Download (`v1.0.0`, 1.47 MB):** [karkhana-v1.0.0.apk](https://github.com/harshtohai/karkhana/releases/download/v1.0.0/karkhana-v1.0.0.apk)
- **All Releases:** [GitHub Releases](https://github.com/harshtohai/karkhana/releases/latest)
- **Minimum Android:** Android 7.0 (`minSdk 24`) up to Android 15 (`targetSdk 35`)
- **Permissions:** Zero dangerous runtime permissions (uses system Camera Intent & Android Photo Picker)
- **SHA-256:** `126bc25721255b93ac51bec3ca6c061b05690262154fc1b4a900e6d0f624e1e1`
- **Signing note:** `v1.0.0` is signed with a debug key for direct sideload testing.

---

## Features

- **Sites & Godown / Store**
  - Track active, on-hold, and completed sites with work type, client details, location, notes, and photos.
  - Permanent built-in **`Godown / Store` (`गोदाम / स्टोर`)** location for storing idle machines.
  - History protection: sites with attendance, payments, or consumables cannot be accidentally wiped.
- **Workers, 1-Tap Attendance & Wage History**
  - Worker profiles with compressed photos, preset & custom role tags (`Helper`, `Karigar`, `Welder`, `Fitter`, `Grinder`, `Painter`, `Supervisor`), and click-to-dial phone numbers.
  - Single active site assignment (moving a worker keeps past attendance on the old site).
  - Effective-dated **wage rate history** — changing a worker's rate today never alters past months' slips.
  - Simple 1-tap attendance: **`P` (`हाज़िर`) / `½` (`आधा दिन`) / `A` (`गैरहाज़िर`)** with **no overtime**, bulk `All Present`, `Undo` snackbar, and an interactive monthly calendar.
- **Machines & Site-to-Site Transfer History**
  - Exact 4 condition states: **`Working`**, **`Needs Maintenance`**, **`Under Repair`**, **`Out of Order`**.
  - Location tracked separately from condition (any Site or `Godown / Store`).
  - Immutable transfer timeline (`From → To`, timestamp, state at move, note, optional handover photo).
- **Consumables (Rods, Disks, Gas, etc.)**
  - Track **`Added / Used / Left`** per site with quick presets (`Welding Rods`, `Cutting Disk`, `Grinding Disk`, `Gas Cylinder`, `Safety Gloves`).
  - Optional purchase cost when adding stock auto-creates a linked **Site Expense** entry.
- **Hisab, P&L & Payment Labels**
  - Clear non-double-counting site math: **Returns (Income)**, **Wages Earned**, **Actually Paid**, **Worker Pending Due**, **Other Expenses**, **Actual Cash Out**, **Cash in Hand**, and **Profit / Loss**.
  - Exact integer-paise arithmetic with half-up daily rounding and exact half-unit accumulation (two odd-paise half-days equal one full day).
  - Full payment labels on every entry: `Mode` (`Cash` / `UPI` / `Bank` / `Cheque`), `Paid To / From Name`, `Phone / UPI ID / Last 4 digits`, **`Paid By` tag** (`Self`, `Partner`, `Site Supervisor` + custom), `Ref / UTR / Note`, and receipt photo.
- **WhatsApp-Ready Reports & Offline Backup**
  - Native **PDF & PNG** export for **Worker Hisab Slips** (with photo + calendar grid + balance due) and **Site Summary Reports** (no external PDF/chart libraries).
  - One-tap **`.zip` Backup & Restore** containing `manifest.json`, checkpointed `karkhana.db`, and all compressed photos, with integrity verification and atomic rollback.
- **Bilingual English & Hindi**
  - Instant zero-flicker **`EN / हिं`** toggle across all screens, tabs, sheets, and dialogs.
  - High-contrast **Safety Amber + Deep Slate** Material 3 light theme engineered for outdoor sunlight legibility.

---

## Project Structure

```text
karkhana/
├── AGENTS.md                        # Guide & invariants for AI coding agents
├── README.md
├── LICENSE
├── docs/
│   ├── architecture.md              # Room schema, Repository, ViewModel & APK size strategy
│   ├── ui-ux-spec.md                # Field-ready Material 3, contrast, 360dp & Hindi UX specs
│   ├── backup-and-reports.md        # ZIP backup format, integrity checks & PDF/PNG export
│   └── testing-and-qa.md            # Robolectric/Room TDD suite, Lint & device QA checklist
├── settings.gradle.kts              # Repositories (includes Google Maven Central mirror)
├── build.gradle.kts
├── gradle.properties
└── app/
    ├── build.gradle.kts             # Kotlin/Compose/Room/R8 shrinking config
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/                 # Adaptive icon, FileProvider paths, EN/HI strings, themes
        │   └── java/com/karkhana/app/
        │       ├── KarkhanaApp.kt
        │       ├── MainActivity.kt
        │       ├── data/            # Room Entities, DAOs, DB, Repository & AppPrefs
        │       ├── util/            # MoneyUtil, DateUtil, PhotoStore, BackupManager, ReportExporter
        │       └── ui/              # Theme, L10n, AppIcons, FormSheets, ViewModel, Screens & NavHost
        └── test/java/com/karkhana/app/
            ├── AppPrefsTest.kt
            ├── BackupManagerTest.kt
            ├── DateUtilTest.kt
            ├── KarkhanaMathTest.kt
            ├── KarkhanaRepositoryTest.kt
            ├── MoneyUtilTest.kt
            ├── PhotoStoreTest.kt
            └── ReportExporterTest.kt
```

---

## Build & Test

**Requirements:** JDK 17–21, Gradle 8.8+, Android SDK (`compileSdk 35`, `build-tools 35.0.0`). Set `sdk.dir` in `local.properties` or export `ANDROID_HOME`.

```bash
# Run full Robolectric + Room SQLite + JUnit test suite
gradle --no-daemon -Pkotlin.compiler.execution.strategy=in-process testDebugUnitTest

# Run Android Lint
gradle --no-daemon lintDebug

# Build R8-minified, resource-shrunk release APK
gradle --no-daemon -Pkotlin.compiler.execution.strategy=in-process assembleRelease
```

The release APK is written to `app/build/outputs/apk/release/app-release.apk` (**~1.47 MB**).

> **Note:** `settings.gradle.kts` places Google's official Maven Central mirror ahead of `mavenCentral()` to avoid HTTP 429 rate limits in shared CI/cloud runners.

---

## Documentation

- [Architecture & Database Schema](docs/architecture.md)
- [UI/UX Specification (Outdoor Field Design)](docs/ui-ux-spec.md)
- [Offline Backup & PDF/PNG Reports](docs/backup-and-reports.md)
- [Testing, TDD & QA Checklist](docs/testing-and-qa.md)
- [Agent Instructions (`AGENTS.md`)](AGENTS.md)

## License

[MIT](LICENSE)
