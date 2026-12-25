# Karkhana (कारखाना)

> Simple, tiny (**~1.51 MB**), **100% offline** Android app for contractors to manage sites, workers, attendance, daily wages, machines, consumables, work photos, and site hisab.

[![Platform](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%E2%80%9335)-0F172A?style=flat-square)](https://developer.android.com)
[![APK Size](https://img.shields.io/badge/Release%20APK-1.51%20MB-D97706?style=flat-square)](https://github.com/harshtohai/karkhana/releases/latest)
[![Offline](https://img.shields.io/badge/Data-100%25%20Offline%20Room%20SQLite-15803D?style=flat-square)](docs/architecture.md)
[![Languages](https://img.shields.io/badge/Languages-English%20%7C%20%E0%A4%B9%E0%A4%BF%E0%A4%A8%E0%A5%8D%E0%A4%A6%E0%A5%80-1D4ED8?style=flat-square)](#features)

## Download

- **Direct APK Download (`v1.1.0`, ~1.51 MB):** [karkhana-v1.1.0.apk](https://github.com/harshtohai/karkhana/releases/download/v1.1.0/karkhana-v1.1.0.apk)
- **All Releases:** [GitHub Releases](https://github.com/harshtohai/karkhana/releases/latest)
- **Minimum Android:** Android 7.0 (`minSdk 24`) up to Android 15 (`targetSdk 35`)
- **Permissions:** Zero dangerous runtime permissions (uses system Camera Intent & Android Photo Picker)
- **SHA-256:** `4cedbba19f5dd653970f489cdf5f02183a6312c5b88b661e8050b1ea1a5f54b4`
- **Signing note:** `v1.1.0` is signed with a debug key for direct sideload testing.

---

## Features

- **Site-First Home & Elapsed Time**
  - Home opens on **`Sites`** (focused on active sites, present today, and each site's own Profit/Loss) with a separate **`Overall`** tab when you want combined totals across all sites.
  - Visiting any site shows its **status**, **days running since start**, and a quick jump to its **Work Photos**.
  - Permanent built-in **`Godown / Store` (`गोदाम / स्टोर`)** location for storing idle machines.
  - History protection: sites with attendance, payments, or consumables cannot be accidentally wiped.
- **Work Photo Gallery (Per Site)**
  - Save progress photos with optional captions in a 3-column grid inside each site's **Info** tab (Room schema v2 with automatic migration from v1 and full `.zip` backup/restore support).
  - Tap any photo for full-screen preview and delete.
- **Workers, Existing-Worker Picker, 1-Tap Attendance & Wage History**
  - Inside any site, **Add Worker** lets you pick from **existing workers** (unassigned first) or create a new worker.
  - Full cross-connectivity: creating/editing a worker reflects immediately across Sites, Directories, Payments, and Home, with tappable **Site** links on Worker & Machine profiles, tappable **Worker** badges on Site payments, and `"Marked at <Site>"` warnings when attendance was already logged at another site.
  - Simple 1-tap attendance: **`Present` (`हाज़िर`) / `½ Half` (`आधा`) / `Absent` (`छुट्टी`)** with **no overtime**, **future dates locked**, bulk `All Present`, `Undo` snackbar, and an interactive monthly calendar.
  - Effective-dated **wage rate history** — changing a worker's rate today never alters past months' slips.
- **Machines & Site-to-Site Transfer History**
  - Exact 4 condition states: **`Working`**, **`Needs Service`**, **`In Repair`**, **`Broken`**.
  - Location tracked separately from condition (any Site or `Godown / Store`) with immutable transfer timeline (`From → To`, timestamp, state at move, note, optional handover photo).
- **Consumables (Rods, Disks, Gas, etc.)**
  - Track **`Came In / Used / Left`** per site with optional purchase cost auto-logged as a linked **Site Expense**.
- **Simple Site Hisab & Smart Payment Sheet**
  - Clear cost breakdown: **`1. Spent on Workers (Karigar)`** (with `Paid` / `Still to give`), **`2. Material, Machines & Other`**, **`= Total Site Cost`**, **`Payment Received`**, and **`Profit / Loss`**.
  - When paying a worker, shows **only** **`Give Advance`** and **`Pay Salary`** (no irrelevant categories).
  - Full payment labels on every entry: `Mode` (`Cash` / `UPI` / `Bank` / `Cheque`), `Person / Shop Name`, `Phone / UPI ID / Last 4`, **`Who Paid`** tag, `Note / Bill No.`, and receipt photo.
- **Dark Mode & Bilingual English / Hindi**
  - Instant **`Light / Dark / System`** theme toggle (plus 1-tap Sun/Moon button on Home) and zero-flicker **`EN / हिं`** switch.
  - Hardened single-read JPEG photo import with Android 11+ `<queries>` visibility and full EXIF rotation support.
- **WhatsApp-Ready Reports & Offline Backup**
  - Native **PDF & PNG** export for **Worker Hisab Slips** and **Site Summary Reports** (no external PDF/chart libraries).
  - One-tap **`.zip` Backup & Restore** containing `manifest.json`, checkpointed `karkhana.db`, and all compressed photos, with integrity verification and atomic rollback.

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
