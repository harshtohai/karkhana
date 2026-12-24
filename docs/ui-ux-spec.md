# UI/UX Specification (Field-Ready Contractor Design)

Karkhana is designed around **Material Design 3**, **WCAG 2.2 AA outdoor sunlight readability**, and proven Indian contractor workflows (Khatabook / PagarBook / HajriBook).

## Color Palette & Contrast

| Token | Hex | Role | Contrast Check |
| --- | --- | --- | --- |
| `Slate900` | `#0F172A` | Top bars, primary text, CTA button ink | > 15:1 on white; **5.60:1** on `Amber600` |
| `Slate700` / `Slate600` | `#334155` / `#475569` | Secondary & metadata text | > 7:1 on white |
| `SurfaceBg` | `#F8F9FA` | Anti-glare light canvas | — |
| `CardWhite` | `#FFFFFF` | Cards with 1 dp `#E2E8F0` border | — |
| `Amber600` | `#D97706` | Primary action fill (Safety Amber) | Paired with **`Slate900` text** (never white, which fails AA at 3.19:1) |
| `Amber700` / `Amber100` | `#B45309` / `#FEF3C7` | Accessible amber text on light / badge bg | ≥ 4.8:1 on white |
| `Green700` / `Green100` | `#15803D` / `#DCFCE7` | Working / Present / Income | Icon + text + color |
| `Blue700` / `Blue100` | `#1D4ED8` / `#DBEAFE` | Under Repair | Icon + text + color |
| `Red700` / `Red100` | `#B91C1C` / `#FEE2E2` | Absent / Out of Order / Expense | Icon + text + color |

Status is **never communicated by color alone** — every pill and attendance button pairs color with text (and icons where appropriate).

## Ergonomics & Field Usability
- **Touch targets:** Minimum **48 × 48 dp** across buttons, filter chips, language toggle, delete icons, and calendar cells.
- **One-handed flow:** Primary actions sit in the bottom thumb zone (`ExtendedFloatingActionButton` + `ModalBottomSheet`).
- **Keyboard safety:** Every `ModalBottomSheet` applies `.imePadding().navigationBarsPadding()` with `ImeAction.Next` / `Done` progression.
- **Zero-typing speed:**
  - 1-tap `P / ½ / A` attendance pills with instant `Undo` snackbar (prior snackbar dismissed first to prevent race conditions) + bulk `All Present`.
  - Material 3 `DatePickerDialog` on every date field (attendance date header, wage effective date, payment date).
  - Quick-pick chips for worker roles, machine types, machine states, payment modes, `Paid By` tags, and consumable presets.
- **360 dp budget phone layout:**
  - Home summary strip wraps cleanly across two rows so large `₹` balances (`-₹12,45,000`) never clip.
  - Full-width stacked form inputs instead of cramped 155 dp side-by-side fields.
  - `FlowRow` metadata in payment cards and photo picker rows.
  - `TabRow` (not `ScrollableTabRow`) for the 2–4 tabs inside Site Detail.
- **Bilingual English + Hindi (`L10n.kt`):**
  - Instant `EN / हिं` toggle in the top bar and Settings.
  - Generous line heights and minimum `12.sp` labels prevent Devanagari matra clipping.
  - Android 15 `enableEdgeToEdge()` enabled in `MainActivity.kt`.

## Screen Navigation Map

```mermaid
flowchart TD
    Home["Home\nSummary Strip · Active Sites · Godown · + Quick Action"]
    Home --> Site["Site Detail (TabRow)\nWorkers & Attendance | Machines & Consumables | Hisab | Info"]
    Home --> Godown["Godown / Store\n(Opens directly on Machines tab)"]
    Home --> Workers["All Workers Directory\nSearch + Role Filter + Pending Due"]
    Home --> Machines["All Machines Directory\nSearch + 4-State Filter + Move"]
    Home --> Settings["Settings\nEN/HI · Backup/Restore · Custom Tags · Storage"]

    Site --> WorkerProfile["Worker Profile\nPhoto · Wage History · Monthly Calendar · Advances · PDF/PNG Slip"]
    Workers --> WorkerProfile
    Site --> MachineProfile["Machine Profile\nPhoto · 4 States · Move · Transfer Timeline"]
    Machines --> MachineProfile
```

## Safeguards Against Human Error
- Double-tap `saving` / `exporting` / `confirming` guards on all forms, share buttons, and delete dialogs.
- `rememberSaveable` on sheet visibility, active tabs, selected attendance date, and pending camera URI (survives rotation and budget-phone process death during Camera intents).
- Explicit confirmation dialogs before restoring a backup `.zip`, deleting custom tags, deleting workers (explains attendance/payment impact), and deleting payments linked to consumable purchases.
- Distinct empty states: *"No matching results"* + **Clear Filter** when filtered vs *"No workers/machines yet"* when truly empty.
