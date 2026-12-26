# Karkhana (कारखाना)

> Simple, tiny (**~1.76 MB**), **100% offline** Android app for contractors to manage sites, workers, attendance, daily wages, machines, consumables, work photos, and site hisab.

[![Platform](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%E2%80%9335)-141414?style=flat-square)](https://developer.android.com)
[![APK Size](https://img.shields.io/badge/Release%20APK-1.76%20MB-C6F432?style=flat-square&labelColor=141414)](https://github.com/harshtohai/karkhana/releases/latest)
[![Offline](https://img.shields.io/badge/Data-100%25%20Offline%20Room%20SQLite-19C35A?style=flat-square)](docs/architecture.md)
[![Languages](https://img.shields.io/badge/Languages-English%20%7C%20%E0%A4%B9%E0%A4%BF%E0%A4%A8%E0%A5%8D%E0%A4%A6%E0%A5%80-2589FF?style=flat-square)](#features)

## Download

- **Direct APK Download (`v2.2.4`, ~1.76 MB):** [karkhana-v2.2.4.apk](https://github.com/harshtohai/karkhana/releases/download/v2.2.4/karkhana-v2.2.4.apk)
- **All Releases:** [GitHub Releases](https://github.com/harshtohai/karkhana/releases/latest)
- **Minimum Android:** Android 7.0 (`minSdk 24`) up to Android 15 (`targetSdk 35`)
- **Permissions:** Zero dangerous runtime permissions (uses system Camera Intent & Android Photo Picker)
- **SHA-256:** `59bcc2a07978c11b58498ee11858290aaae297a2e0ef8c568916ac9f84ecb22b`
- **Signing note:** `v2.2.4` is signed with the repository's 4096-bit RSA release keystore (cert SHA-256: `54:9A:A8:AE:D3:5E:2F:07:62:35:CB:11:CB:F4:81:87:BB:F3:B6:05:E4:15:36:2D:89:CB:8B:22:DD:E0:C1:1D`). Upgrading from release-signed `v2.2.0`/`v2.2.1`/`v2.2.2`/`v2.2.3` installs cleanly in place.

---

## Features

- **Temp / Badli Collapsible & Duplicate Worker Handling (`v2.2.4`)**
  - **Collapsible `Temp / Badli (N)` section (`SiteDetailScreen.kt`):** replaces the `Show Temp` filter chip with an expandable section below regular workers (matching `Archived (N)` style on Home, live `P: x/N` present count, auto-expanded when there are no regular workers or right after adding a temp worker).
  - **Duplicate-name warning & disambiguation (`FormSheets.kt`, `KarkhanaViewModel.kt`, `SiteDetailScreen.kt`, `WorkersDirectoryScreen.kt`):** live inline amber warning in both `WorkerFormSheet` and `QuickTempWorkerSheet` whenever a typed name matches an existing worker, with **`Use Existing`** (opens profile on root / assigns straight to site inside a site) and a 1-tap rename suggestion (`"<name> #2"`). When 2+ workers share a name, rows and payment chips automatically display `••last4` (or `#id`).
- **Welder's Ignition Splash & Date Slide Polish (`v2.2.3`)**
  - **Animated logo splash (`KarkhanaSplash.kt`):** draws the Brush Devanagari **"का"** logo live via Compose `PathMeasure` with welding arc tip, 22 gravity-driven ballistic sparks, Vermilion seal stamp shockwave, metallic sheen, blueprint crosshairs, bilingual tagline, and Volt Lime iris-ring exit (plays once per cold launch, tap-to-skip, skipped on shortcuts, respects *Remove animations*).
  - **Attendance date header polish (`SiteDetailScreen.kt`):** smooth directional horizontal slide animation (`AnimatedContent`) on the date title, crisp `CLOCK_TICK` haptics, `<` / `>` arrows, header swipe-left/right, and tap-to-open calendar picker (7-day week strip removed).
- **Launch Crash Hotfix (`v2.2.2`)**
  - Fixed immediate cold-start crash (`java.lang.ClassFormatError: Too many arguments in method signature` in `Strings` after passing 255 fields in `v2.2.0`/`v2.2.1`) by converting `data class Strings` to `interface Strings` with `object EnStrings` / `object HiStrings`, plus permanent `MainActivitySmokeTest` (API 24 & API 34 launch verification).
- **Reliability, Crash Fixes, A11y & Polish (`v2.2.1`)**
  - **Runtime & Data Integrity:** fixed `MIGRATION_1_2` v1→v2 upgrade mismatch, added legacy PNG launcher icons (`mdpi–xxxhdpi`) + distinct shortcut vectors for API 24–25, bundled allowlisted `prefs.json` in `.zip` backups with restore locking & `BackHandler`, fixed Recycle Bin photo GC / `takenAt` / FK checks, fixed `holdRepeat` coroutine leak, added `PhotoLightbox` pager/zoom disambiguation & `getOrNull` bounds guard, branched `WORKER_BONUS`/`WORKER_DEDUCTION` cleanly in PDF/PNG slips, and added `runSuspendCatching` (`CancellationException`-safe).
  - **UI, A11y & UX:** fixed Light/Sunlight `primary` (`#4D6B00` / `#000000`) & `mutedText` contrast, `ConfirmDeleteDialog` & `ABSENT` calendar contrast, `>=48.dp` touch targets & `>=12.sp` Devanagari floor, TalkBack semantics (`Role.Tab`, `Role.Switch`, `Role.Checkbox`, `heading()`, `Eye`/`EyeOff` privacy toggle, calendar day descriptions), sticky Save footers, `MoreVert` menu on `PaymentListCard`, `Empty Bin`/rate delete confirms, warm `onNewIntent` shortcuts, dark-mode logo border, and cold-start theme flash fix.
- **Gestures, Quick Menus & Lightbox (`v2.2.0`)**
  - **Long-press quick menus** on **Site cards** (jump to Workers/Machines/Hisab/Photos, Pin/Unpin, Move Up/Down, Archive/Restore), **Payment rows** (Duplicate for Today / Edit / Delete to Recycle Bin), and **Machine cards** (Move / 4 states / Mark Broken).
  - **Pin top sites & custom ordering**, **double-tap `₹` profit card** privacy mask (Overall & Site Hisab), **horizontal day scrubber** with haptic ticks on Attendance, **hold `−` / `+` auto-repeat** on consumable steppers, scroll-morphing **Add pill FAB**, and **pinch-to-zoom (`1x–4x`) & swipe `PhotoLightbox`**.
- **Field Workflows, Sunlight Mode & Recycle Bin (`v2.2.0`)**
  - **Quick Daily / Badli temp worker entry** with `Temp (N)` filter chip, **smart over-advance warning** (Earned vs Given), and **`WORKER_BONUS` / `WORKER_DEDUCTION`** ledger lines.
  - **Site Bills photo proof gallery** + `Bills Only` filter and **Pinned Drawings / Measurement photos** in Site Info.
  - **30-day Recycle Bin** in Settings (1-tap Restore or Empty Bin), **High-Contrast Outdoor Sunlight Mode**, crisp symmetric icons & dual-polarity **`New Site`** pill, **app icon long-press shortcuts** (`Mark Attendance`, `Add Payment`, `Add Work Photo`), and **conditional CI release signing** (`docs/release-signing.md`).
- **Safe Site Archive (`v2.1.0`)**
  - Archive finished sites from the site **Info** tab (`Archive Site` / `Restore Site`) without losing any history or affecting `Overall` totals.
  - Archived sites move neatly into a collapsible **`Archived (N)`** section on Home and stay searchable via universal search.
- **Default Consumable Rate Card (`v2.1.0`)**
  - Editable default rates for common items (`Welding Rods`, `Cutting Disk`, `Grinding Disk`, `Gas Cylinder`, `Safety Gloves`, plus custom items) in **Settings**.
  - Live `qty × default rate` auto-fill when adding consumable stock (`+ Added`), with instant manual override.
- **Brush Devanagari “का” Identity, Icons & V2 Motion (`Motion.kt`)**
  - Custom **Brush Devanagari “का”** adaptive launcher icon (`#111111` Carbon Obsidian, `#C6F432` Volt Lime, `#F4F4F0` Off-White, `#FF4520` Signal Vermilion seal dot) with **Android 13+ monochrome themed icon** support and matching in-app header brand mark.
  - Zero-bloat **Compose-native animations**: tactile press-scale springs (`bentoPress`), sliding capsule indicator on `BentoSegmentedTabs`, animated 5-block consumable meters, rolling `₹` profit counters (`AnimatedMoneyText`), `NavHost` fade/slide transitions, `180°` rotating Sun/Moon theme toggle, directional month slide on the `Daily Activity` calendar, and haptic-tick attendance bounces.
- **Minimalist Dual-Polarity Bento UI (`DESIGN.md`)**
  - Matte Paper light mode (`#F1F1F1` / `#FFFFFF`) and Carbon Obsidian dark mode (`#0E0E0E` / `#1B1B1B`) with **Volt Lime**, **Signal Vermilion**, **Fresh Mint**, and **Utility Sky** signal accents.
  - Dual-weight inline header (**`Karkhana,`** *`25 Dec`*), **universal search bar** across **Sites (incl. Godown & Archived), Workers, Machines, and Photos**, and a sleek 3-tab bottom dock (**`Sites` · `Add` · `Overall`** with dedicated `PieChart` icon).
- **Site Activity Cards & Elapsed Time**
  - Clicking a site card or name (`↗`) opens its status, elapsed days, photos badge, and workers; each stat tile (`Workers`, `Machines`, `Profit / Loss`) jumps straight to its tab.
  - Profit/Loss stays **site-based** by default; combined totals live under the **`Overall`** tab.
  - Permanent built-in **`Godown / Store` (`गोदाम / स्टोर`)** location for storing idle machines, plus history protection against accidental deletes.
- **Work Photo Gallery (Per Site)**
  - Save progress photos with optional captions in a 3-column grid inside each site's **Info** tab (Room schema v2 with automatic migration from v1 and full `.zip` backup/restore support).
  - Tap any photo for full-screen preview and delete.
- **Workers, Circular Calendar, Existing-Worker Picker & Wage History**
  - Inside any site, **Add Worker** lets you pick from **existing workers** (unassigned first) or create a new worker.
  - Full cross-connectivity: creating/editing a worker reflects immediately across Sites, Directories, Payments, and Home, with tappable **Site** links on Worker/Machine profiles and directories, tappable **Worker** badges on Site payments, and `"Marked at <Site>"` warnings.
  - Inverted matte carbon **`Daily Activity` circular calendar** on Worker Profile (Volt Lime `Present`, Lime ring `Half Day`, Vermilion `Absent`, locked future dates).
  - Simple 1-tap attendance (**no overtime**, **future dates locked**, bulk **`All Present`** upgrading same-site `Half Day`/`Absent` while protecting other sites, exact snapshot **`Undo`**) and effective-dated **wage rate history**.
- **Machines & Consumables Block Meters + Slider**
  - Exact 4 condition states (`Working`, `Needs Service`, `In Repair`, `Broken`) tracked separately from location with immutable transfer history.
  - Consumables (`Came In / Used / Left`) feature an animated **5-block vertical capsule meter**, **default count `1`**, `−` / `+` steppers, smooth **slider**, and live `Left:` readout with optional auto-linked site expense.
- **Simple Site Hisab & Smart Payment Sheet**
  - Clear cost breakdown: **`1. Spent on Workers (Karigar)`** (`Paid` / `Still to give`), **`2. Material, Machines & Other`**, **`= Total Site Cost`**, **`Payment Received`**, and **`Profit / Loss`**.
  - When paying a worker, shows **only** **`Give Advance`** and **`Pay Salary`** with full payment labels (`Mode`, `Person / Shop Name`, `Phone / UPI ID / Last 4`, `Who Paid`, `Note / Bill No.`, receipt photo).
- **WhatsApp-Ready Reports, Backup & Bilingual EN / हिं**
  - Native **PDF & PNG** export for **Worker Hisab Slips** and **Site Summary Reports**, one-tap **`.zip` Backup & Restore** with integrity check and atomic rollback, hardened single-read photo import, and instant **`EN / हिं`** toggle.

---

## Project Structure

```text
karkhana/
├── AGENTS.md                        # Guide & invariants for AI coding agents
├── DESIGN.md                        # Minimalist dual-polarity Bento design system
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
- [Release Signing Keystore Setup](docs/release-signing.md)
- [Agent Instructions (`AGENTS.md`)](AGENTS.md)

## License

[MIT](LICENSE)
