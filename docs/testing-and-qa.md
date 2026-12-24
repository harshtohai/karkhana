# Testing, TDD & QA Checklist

Karkhana was audited using a multi-agent **app scout + headless Robolectric/Room TDD** pass followed by Android Lint and R8 release verification.

## Test Suites (`app/src/test/java/com/karkhana/app/`)

| Suite | Coverage | Latest Result |
| --- | --- | --- |
| `KarkhanaMathTest` | Indian ₹ grouping, paise parsing, half-day/full-day wages, non-double-counted P&L, calendar grid | **5 / 5 passed** |
| `MoneyUtilTest` | `Long.MIN_VALUE`, `NaN`/`Infinity`/`d`/`f`/scientific rejection, overflow cap, NBSP after `₹`, `formatQty` | **10 / 10 passed** |
| `DateUtilTest` | Strict non-lenient dates, `"2026-13-45"` / `"2026-02-30"`, malformed `ym` inputs, day-31 rollover | **11 / 11 passed** |
| `KarkhanaRepositoryTest` | Real Room SQLite: Godown seed, `RESTRICT` site delete, machine transfer logs, wage history & pre-first-rate fallback, odd-paise half-day rounding, `markAllPresent`, consumable-expense links | **12 / 12 passed** |
| `BackupManagerTest` | Full `.zip` export → wipe → restore round-trip, manifest/version checks, SQLite header/integrity check, zip-slip rejection, corrupt archives | **6 / 6 passed** |
| `AppPrefsTest` | Language pref, defaults, trim, case-insensitive add/remove dedup, remove-last-restores-default, corrupt JSON fallback | **5 / 5 passed** |
| `PhotoStoreTest` | Canonical path traversal rejection (`../`), storage byte accounting, delete, corrupt image handling | **3 / 3 passed** |
| `ReportExporterTest` | Worker slip & site report PNG generation, >15 payments, long names, Devanagari filename collision checks, PDF smoke test | **4 / 5 passed*** |

**Total:** **56 passed / 1 failed** (all 22 previously failing TDD bug tests fixed and passing).

> \* `ReportExporterTest.exportsValidWorkerSlipAndSiteReportPdf` fails only on JVM Robolectric 4.14.1 (`IllegalStateException: document is closed!`) because Robolectric does not implement Android's native `PdfDocument` Skia backend.

## Running Verification Locally

```bash
gradle --no-daemon -Pkotlin.compiler.execution.strategy=in-process testDebugUnitTest
gradle --no-daemon lintDebug
gradle --no-daemon -Pkotlin.compiler.execution.strategy=in-process assembleRelease
```

### Latest Lint & Release Status
- **`lintDebug`:** **0 errors, 14 warnings** (remaining warnings are non-blocking: 10 dependency updates, 1 `OldTargetApi`, 1 `ExifInterface`, 2 `MonochromeLauncherIcon`).
- **`assembleRelease`:** Passed with R8 minify + resource shrink — **`1,472,841 bytes` (`1.40 MiB` / `1.47 MB`)**.

## Manual Physical-Device Smoke Checklist
Because headless CI/VMs lack `/dev/kvm` and physical cameras, run these checks on an Android phone before distributing to contractors:

1. **Camera & low-RAM recovery:** Capture worker, machine, transfer, and receipt photos; rotate screen and return from Camera app to verify compressed thumbnails load and state survives.
2. **Hindi layout & PDF rendering:** Toggle `EN → हिं` across all 7 screens; check Devanagari matra spacing on 360 dp phones and inspect an exported PDF slip for Devanagari glyph shaping (switch canvas `drawText` to `StaticLayout` if complex Hindi conjuncts split on your device).
3. **WhatsApp sharing:** Share a Worker Hisab Slip (PDF + PNG), a Site Summary Report (PDF + PNG), and a `.zip` backup to WhatsApp / Drive.
4. **Backup & restore:** Export a `.zip`, delete/edit test records, restore the `.zip`, confirm the warning dialog appears, and verify all records + photos return immediately.
5. **Outdoor sunlight check:** Open Home and Site Attendance outdoors to verify `Slate900` on `Amber600` CTAs and `P / ½ / A` pills remain easy to read and tap.
6. **Release signing:** Replace the debug signing config in `app/build.gradle.kts` with your own release keystore before Play Store or long-term field rollout.
