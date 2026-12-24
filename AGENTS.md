# AGENTS.md — Karkhana Engineering Guide

This file guides AI coding agents and contributors working on **Karkhana** (`com.karkhana.app`).

## Product Identity
- **App:** Karkhana — simple, tiny (~1.47 MB), **100% offline** single-phone Android app for Indian contractors.
- **Stack:** Native Android — Kotlin `2.0.21`, Jetpack Compose (BOM `2024.10.01`), Material 3, Room `2.6.1` (`ksp`), Navigation Compose `2.8.3`, AGP `8.5.2`, Gradle `8.8`.
- **SDK range:** `minSdk = 24` (Android 7.0) → `compileSdk = 35`, `targetSdk = 35`.
- **Languages:** Bilingual **English + Hindi** (`ui/strings/L10n.kt`), zero-flicker live toggle.
- **Out of scope:** Cloud sync, logins, app PIN lock, overtime hours, bloated third-party icon/image/PDF libraries (`material-icons-extended`, Coil, Glide, CameraX, iText).

## Build & Test Commands
Always pass `-Pkotlin.compiler.execution.strategy=in-process` on constrained/headless hosts to avoid stale Kotlin daemon cache locks, and **never run overlapping Gradle commands**:

```bash
gradle --no-daemon -Pkotlin.compiler.execution.strategy=in-process testDebugUnitTest
gradle --no-daemon lintDebug
gradle --no-daemon -Pkotlin.compiler.execution.strategy=in-process assembleRelease
```

If you ever see `PersistentBTreeEnumerator` / daemon lock errors after a canceled build, clear `app/build/kotlin` and `app/build/intermediates/java_res` before retrying.

## Non-Negotiable Invariants
1. **API 24 compatibility (`minSdk = 24`):**
   - Do **not** use API 26+ stdlib methods such as `ThreadLocal.withInitial(...)` or un-desugared `java.time.*`. Use `object : ThreadLocal<T>() { override fun initialValue() = ... }`.
   - Keep API 27+ theme attributes (e.g., `android:windowLightNavigationBar`) in `res/values-v27/themes.xml`, not `res/values/themes.xml`.
2. **Never silently lose contractor history:**
   - `AttendanceEntity`, `ConsumableEntity`, and `PaymentEntity` keep `onDelete = ForeignKey.RESTRICT` on `siteId`.
   - `KarkhanaRepository.deleteSite()` must refuse deleting Godown or any site with attendance/payments/consumables; when deleting an empty site with machines, log `MachineTransferEntity` entries moving them to Godown.
   - Built-in `Godown / Store` (`isGodown = true`) must always exist and cannot be deleted.
3. **Money & Wage Math:**
   - Store all currency in **integer paise (`Long`)**. Parse user inputs strictly with `BigDecimal` in `MoneyUtil.parseRupeesToPaise()` (reject `NaN`, `Infinity`, `d`/`f` suffixes, scientific notation, overflow; strip `\u00A0` and `₹`).
   - **No double-counting:** `totalCommittedSpent = wagesEarned + otherExpenses`, `actualCashOut = workerPaid + otherExpenses`, `workerPendingDue = wagesEarned - workerPaid`.
   - `earnedPaiseFor(HALF_DAY, rate)` rounds half-up; `computeSiteFinancials()` and `computeWorkerLedger()` accumulate exact half-units so two odd-paise half-days equal one exact full day.
   - `saveWorker()` only inserts a new `WageRateEntity` when the worker is new or `dailyRatePaise` actually changed. Pre-first-rate attendance falls back to `getEarliestRate()`, never `getLatestRate()`.
   - Attendance has **no overtime** — only `PRESENT`, `HALF_DAY`, `ABSENT`.
4. **Dates:**
   - Use `DateUtil` with strict `isLenient = false` parsers and set `Calendar.DAY_OF_MONTH = 1` before `YEAR`/`MONTH` to avoid day-31 rollover bugs.
   - Store dates as strict `YYYY-MM-DD`; use `DateUtil.toEpochMs` / `fromEpochMs` (UTC) for Material 3 `DatePickerDialog`.
5. **Offline Backups & Photos:**
   - Room uses `JournalMode.TRUNCATE` so `karkhana.db` stays a single self-contained file.
   - `BackupManager` must serialize operations with its `Mutex`, verify `manifest.json` (`version == 1`), SQLite magic header, `PRAGMA integrity_check`, canonical zip-slip paths, byte/entry limits, and snapshot/rollback live files on failure.
   - Always call `attachFlows()` in `finally` after `restoreBackup()` in `KarkhanaViewModel`.
   - `PhotoStore.resolveFile()` must enforce canonical containment inside `photosDir` (no path traversal). Always compress photos (max 1024 px JPEG ~80%) and evict `memoryCache` on delete.
6. **Reports (`ReportExporter`):**
   - Use `safeSlug(name, id)` so non-ASCII/Devanagari names never collide on the same filename.
   - Wrap `PdfDocument.close()` and `Bitmap.recycle()` in `try/finally`. Catch `ActivityNotFoundException` when launching share intents.
   - Keep report content above `y = 800pt` with explicit `...and N more` notes instead of silent truncation.
7. **UI/UX & Bilingual Rules:**
   - Never hardcode user-facing English strings in `ui/` — add every new label to both `EnStrings` and `HiStrings` in `ui/strings/L10n.kt`.
   - Maintain outdoor WCAG AA contrast (`onPrimary = Slate900` on `Amber600` = 5.60:1; never white text on `#D97706`).
   - Keep touch targets `>= 48.dp`, use `.imePadding().navigationBarsPadding()` on bottom sheets, guard Save/Export/Delete buttons against double taps, and use `rememberSaveable` for dialog/tab/camera URI state.
   - Keep the app small: reuse inline vector paths in `ui/components/Icons.kt` and `LocalPhotoImage` instead of adding heavy libraries.
8. **Repositories / Networking:**
   - Keep `maven("https://maven-central.storage-download.googleapis.com/maven2/")` ahead of `mavenCentral()` in `settings.gradle.kts` (and `robolectric.dependency.repo.url` in `app/build.gradle.kts`) to avoid HTTP 429 errors from Maven Central in cloud runners.

## Key File Map
- `data/db/{Entities,Daos,KarkhanaDatabase}.kt` — Room schema, FKs, queries, Godown seed.
- `data/repository/KarkhanaRepository.kt` — Transactions, P&L math, wage history, transfers, consumable-expense links.
- `data/prefs/AppPrefs.kt` — Language, custom role tags, custom `Paid By` tags, last backup timestamp.
- `util/{MoneyUtil,DateUtil,PhotoStore,BackupManager,ReportExporter}.kt` — Pure utilities & Android I/O.
- `ui/state/KarkhanaViewModel.kt` — Atomic `combine()` `StateFlow<KarkhanaUiState>` and action dispatch.
- `ui/strings/L10n.kt` — Complete English/Hindi string tables.
- `ui/components/{CommonComponents,FormSheets,Icons}.kt` — Reusable widgets, pickers, sheets, vectors.
- `ui/screens/*.kt` — Home, Site Detail (4 tabs), Workers Directory/Profile, Machines Directory/Profile, Settings.
- `app/src/test/java/com/karkhana/app/*.kt` — 8 JVM/Robolectric/Room test suites.

## Known Environment Note
- `ReportExporterTest.exportsValidWorkerSlipAndSiteReportPdf` fails only on JVM Robolectric 4.14.1 (`IllegalStateException: document is closed!`) because Robolectric does not implement Android's native `PdfDocument` Skia backend. Run an instrumented/device check for PDF rendering changes.
