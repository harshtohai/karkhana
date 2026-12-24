# Architecture & Database Schema

Karkhana is a **100% offline, single-phone native Android app** optimized for minimal APK size (**1.47 MB** R8 release build) and snappy performance on budget Android devices.

## High-Level Layers

```mermaid
flowchart TD
    UI["Jetpack Compose UI\n(ui/screens, ui/components, ui/strings/L10n)"]
    VM["KarkhanaViewModel\n(Single combine() StateFlow<KarkhanaUiState>)"]
    Repo["KarkhanaRepository\n(Transactions, P&L Math, Validation)"]
    DB["Room SQLite (karkhana.db)\nJournalMode.TRUNCATE"]
    Prefs["AppPrefs\n(SharedPreferences: lang, tags, backup time)"]
    Util["PhotoStore · BackupManager · ReportExporter\n(Compressed JPEGs, .zip, PDF/PNG)"]

    UI --> VM
    VM --> Repo
    VM --> Prefs
    VM --> Util
    Repo --> DB
    Repo --> Util
```

## Small-APK Choices
- **No `material-icons-extended`:** ~28 crisp inline Compose `ImageVector`s in `ui/components/Icons.kt`.
- **No Coil/Glide:** Lightweight `LocalPhotoImage` backed by `LruCache` + downsampled `BitmapFactory`.
- **No CameraX:** System `ACTION_IMAGE_CAPTURE` (`TakePicture`) and Android Photo Picker (`PickVisualMedia`) — also requires zero dangerous runtime permissions.
- **No PDF/Chart libraries:** Native `android.graphics.pdf.PdfDocument` and `Canvas`.
- **No AppCompat bloat:** Live zero-flicker English/Hindi toggle via `CompositionLocalProvider(LocalStrings)`.
- **R8 full shrinking:** `isMinifyEnabled = true`, `isShrinkResources = true`, `resourceConfigurations += listOf("en", "hi")`.

## Room Database Schema (`karkhana.db`)

```mermaid
erDiagram
    SITES ||--o{ WORKERS : "currentSiteId (SET_NULL)"
    SITES ||--o{ ATTENDANCE : "siteId (RESTRICT)"
    SITES ||--o{ MACHINES : "currentSiteId (RESTRICT)"
    SITES ||--o{ MACHINE_TRANSFERS : "from / to (SET_NULL)"
    SITES ||--o{ CONSUMABLES : "siteId (RESTRICT)"
    SITES ||--o{ PAYMENTS : "siteId (RESTRICT)"

    WORKERS ||--o{ WAGE_RATES : "workerId (CASCADE)"
    WORKERS ||--o{ ATTENDANCE : "workerId (CASCADE)"
    WORKERS ||--o{ PAYMENTS : "workerId (SET_NULL)"

    MACHINES ||--o{ MACHINE_TRANSFERS : "machineId (CASCADE)"
    CONSUMABLES ||--o{ CONSUMABLE_LOGS : "consumableId (CASCADE)"
    CONSUMABLE_LOGS |o--o| PAYMENTS : "linkedPaymentId (SET_NULL)"
```

### Key Integrity Rules
1. **Built-in `Godown / Store`:** Seeded inside `KarkhanaDatabase.onCreate` via `ContentValues` with `isGodown = true`. Cannot be deleted.
2. **Site delete protection:** `RESTRICT` foreign keys on `attendance`, `consumables`, and `payments` prevent accidental history loss. `KarkhanaRepository.deleteSite()` returns `false` if history exists; for empty sites it logs `MachineTransferEntity` entries moving machines back to Godown before deleting.
3. **Effective-dated wage history:** Each attendance entry stores `rateSnapshotPaise`. `setAttendance()` and `markAllPresent()` resolve the effective rate on that date (falling back to the worker's *earliest* rate, never a future rate).
4. **No double-counting financial model:**
   - `Returns (Income)` = sum of `CLIENT_RETURN`
   - `Wages Earned` = exact half-unit accumulation of attendance (`PRESENT = 2`, `HALF_DAY = 1`, `ABSENT = 0`) × snapshot rate per rate group
   - `Worker Paid` = `WORKER_ADVANCE` + `WAGE_SETTLEMENT`
   - `Worker Pending Due` = `Wages Earned − Worker Paid`
   - `Total Committed Spent` = `Wages Earned + Other Expenses`
   - `Actual Cash Out` = `Worker Paid + Other Expenses`
   - `Profit / Loss` = `Returns − Total Committed Spent`
   - `Cash in Hand` = `Returns − Actual Cash Out`
5. **Journal mode:** `JournalMode.TRUNCATE` keeps `karkhana.db` in a single file so `.zip` backups and restores are simple and deterministic.

## State Management & Concurrency
- `KarkhanaViewModel` combines all 9 Room `Flow`s with `combine(...)` into a single atomic `StateFlow<KarkhanaUiState>` so multi-table writes (such as consumable purchase + linked expense payment) never expose torn intermediate UI states.
- `KarkhanaApp` caches the `KarkhanaRepository` keyed to the current `KarkhanaDatabase` instance (recreating cleanly after DB restore reset) and clears `PhotoStore` LRU memory on `onTrimMemory()`.
- Backup export and restore are serialized with a Kotlin `Mutex`, and `attachFlows()` always executes inside `finally` after restore.
