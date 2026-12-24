# Offline Backup & WhatsApp Reports

Karkhana keeps all contractor records and photos strictly on the device, with safe one-tap export/restore and shareable reports.

## `.zip` Backup Format (`BackupManager.kt`)

Every exported backup is written to `cacheDir/exports/karkhana_backup_YYYY-MM-DD_HHmm.zip` and shared via Android's `FileProvider` share sheet (Downloads, Google Drive, WhatsApp, etc.).

```text
karkhana_backup_2026-12-24_1915.zip
├── manifest.json          # {"app":"karkhana","version":1,"exportedAt":...,"date":"YYYY-MM-DD"}
├── karkhana.db            # Consistent single-file SQLite database (TRUNCATE mode)
└── photos/
    ├── worker_*.jpg       # Compressed max 1024px JPEG (~80% quality)
    ├── machine_*.jpg
    ├── site_*.jpg
    ├── transfer_*.jpg
    └── receipt_*.jpg
```

### Restore Safety Guarantees
1. **Confirmation required:** `SettingsScreen` prompts with an explicit confirmation dialog before overwriting live data.
2. **Mutex serialization:** Export and restore never overlap or race with each other.
3. **Zip-slip & zip-bomb guards:** Entries are validated against canonical output paths and capped in entry count and total uncompressed size.
4. **Manifest & SQLite validation:** Rejects missing/unknown `app` id, unsupported schema `version` (`!= 1`), files lacking the `"SQLite format 3\u0000"` magic header, and databases failing `PRAGMA integrity_check` — all *before* touching live data.
5. **Atomic rollback:** Live `karkhana.db` and `photos/` are snapshotted to `.bak` before swapping. If copying fails midway, the previous live DB and photos are restored automatically.
6. **Live UI reload:** `KarkhanaViewModel.restoreBackup()` always calls `attachFlows()` inside a `finally` block so Compose collectors never stall on a closed DB.

## Photo Storage (`PhotoStore.kt`)
- Imported camera/gallery photos are auto-oriented via EXIF, resized to max **1024 px** longest side, and compressed to JPEG quality **80** (~100–180 KB each).
- `resolveFile()` enforces canonical path containment inside `filesDir/photos/` to prevent path traversal (`../`).
- `deletePhoto()` evicts the thumbnail LRU cache immediately; `KarkhanaApp.onTrimMemory()` clears the cache under memory pressure.
- Partial output files are cleaned up on compression failures, and `clearCameraCache()` cleans temporary capture files.

## WhatsApp-Ready Reports (`ReportExporter.kt`)
Generated using Android's native `PdfDocument` (A4 `595×842 pt`) and `Bitmap` Canvas (`1190×1684 px` PNG):

1. **Worker Hisab Slip**
   - Worker photo, name, role tag, site, phone, current daily rate
   - KPI summary (`Present / ½ / A`, `Wages Earned`, `Advance + Paid`, `Balance Due`)
   - Monday-aligned monthly attendance grid (`P`, `½`, `A`)
   - Advances & settlements table (with mode, phone/UPI/number, `Paid By` tag)
   - Verified footer using `summary.earnedPaise`
2. **Site Summary Report**
   - Site name, work type, location, client
   - Non-double-counting P&L breakdown (`Returns`, `Wages Earned`, `Other Expenses`, `Total Committed`, `Actual Cash Out`, `Worker Pending Due`, `Net Profit / Loss`)
   - Active machines with states, consumables left, and recent payment entries

### Hardening Details
- **Collision-resistant filenames:** `safeSlug(name, id)` combines an ASCII slug, entity ID, and stable hex hash so Devanagari/Hindi names of the same length never overwrite each other.
- **Fit & overflow control:** Horizontal text uses `TextUtils.ellipsize`; vertical sections stay above `y = 800pt` and print explicit `...and N more` notices when lists exceed one A4 page.
- **Safe resource handling:** `PdfDocument.close()` and `Bitmap.recycle()` always run in `finally`, and `shareFile()` catches `ActivityNotFoundException` returning `Boolean` so the UI displays a localized error snackbar instead of crashing.
