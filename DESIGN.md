# Karkhana — Design System (`DESIGN.md`)

> **Ideology:** *Instrument-Grade Minimalism.* Inspired by modular Bento utility widgets, Dieter Rams' "less, but better," and high-contrast precision telemetry. Every screen is a quiet grid of self-contained rounded tiles where **92% of pixels are calm neutrals** and **color speaks only when data demands attention**.

---

## 1. Core Principles

1. **One Tile, One Thought** — Never nest cards inside cards. Each tile answers a single glanceable question (e.g., *Present today*, *Profit / Loss on this site*, *Rods left*, *Worker attendance streak*).
2. **Surface Polarity Over Chrome** — Replace heavy top bars, drop shadows, and boxed outlines with pure **value contrast**: matte alabaster canvas (`#F1F1F1`) with crisp white tiles (`#FFFFFF`), or matte obsidian canvas (`#0F0F0F`) with carbon tiles (`#1C1C1C`). Use a single contrasting **Hero Tile** (carbon inside light mode, elevated graphite inside dark mode) to anchor the most important number on a screen.
3. **Signal Color Discipline** — Neutrals carry layout and text. Saturated accents are reserved **exclusively for state & telemetry**:
   - **Volt Lime** (`#C6F432`) → *Present / Complete / Positive / Go*
   - **Signal Vermilion** (`#FF4520`) → *Absent / Cost / Deficit / Out of Order / Urgent*
   - **Fresh Mint** (`#22C55E`) → *Active / Working / Income / Toggle On*
   - **Utility Sky** (`#2589FF`) → *Media / Photos / Location utility badges*
4. **Typography as Structure** — Massive tabular numerals paired with small inline units (`18/24`, `₹12,400`, `24d`) replace redundant labels and icons. Quiet muted micro-labels sit above values.
5. **Generous Geometry, Hairline Separators** — Squircle/super-rounded corners (`24dp` cards, `999dp` pills & circular day cells). Separate zones with **whitespace** or a **single `1dp` hairline rule**—never double borders.
6. **Zero Visual Noise** — No gradients, no glassmorphism blur, no decorative illustrations, no drop shadows (`0dp` elevation on cards), no ALL-CAPS shouting.

---

## 2. Dual-Polarity Color Tokens

| Token | Light Mode (*Matte Paper*) | Dark Mode (*Carbon Obsidian*) | Usage |
|---|---|---|---|
| `surface.canvas` | `#F1F1F1` | `#0E0E0E` | App background behind all Bento tiles |
| `surface.card` | `#FFFFFF` | `#1B1B1B` | Standard widget / tile surface |
| `surface.cardSubtle` | `#F7F7F7` | `#242424` | Tinted controls, inactive pills, unfilled calendar dots |
| `surface.hero` | `#191919` | `#232323` | High-focus inverted telemetry tile (Money / Due / Active Calendar) |
| `surface.topBar` | `#F1F1F1` | `#0E0E0E` | Seamless canvas-matched header (no heavy colored slab!) |
| `border.hairline` | `#E6E6E6` | `#2B2B2B` | `1dp` horizontal dividers & subtle tile outlines |
| `border.strong` | `#D1D1D1` | `#3F3F3F` | Outlined buttons, inactive chips, focus rings |
| `ink.primary` | `#141414` | `#F5F5F5` | Hero stats, titles, primary values |
| `ink.secondary` | `#525252` | `#B5B5B5` | Body text, secondary metadata |
| `ink.muted` | `#7A7A7A` | `#808080` | Eyebrow labels, unit suffixes, timestamps, future dates |
| `ink.onHero` | `#FFFFFF` | `#F5F5F5` | Primary numerals on inverted Hero tiles |
| `ink.onHeroMuted` | `#9A9A9A` | `#9A9A9A` | Micro-labels inside inverted Hero tiles |
| `signal.lime` | `#C6F432` | `#C6F432` | **Volt Lime** — Primary CTA fill, active chip, `Present` circle, charging/active bar |
| `signal.onLime` | `#141414` | `#141414` | Ink on Volt Lime (> 12:1 contrast) |
| `signal.limeSoft` | `#F2FCD0` | `#2A3310` | Soft background for `Present` pill / positive highlight |
| `signal.limeText` | `#4D6B00` | `#C6F432` | High-contrast lime text on light/dark cards |
| `signal.vermilion` | `#FF4520` | `#FF4D2A` | **Signal Vermilion** — `Absent`, `Broken`, Cost/Loss, urgent bar, active dot |
| `signal.vermilionSoft` | `#FFEBE6` | `#361710` | Soft tint for absent/cost badges |
| `signal.vermilionText` | `#C92A0B` | `#FF6E50` | Accessible vermilion text on card surfaces |
| `signal.mint` | `#19C35A` | `#25D366` | **Fresh Mint** — `Active` site dot, `Working` machine, `Payment Received` |
| `signal.mintSoft` | `#E6F9ED` | `#0F2E1A` | Soft tint for active/working/income pills |
| `signal.mintText` | `#0E7D38` | `#4ADE80` | Accessible mint text on card surfaces |
| `signal.amber` | `#F59E0B` | `#FBBF24` | **Warm Amber** — `Half Day`, `On Hold`, `Needs Service` |
| `signal.amberSoft` | `#FEF3C7` | `#35280A` | Soft tint for warning/half-day pills |
| `signal.amberText` | `#92400E` | `#FCD34D` | Accessible amber text on card surfaces |
| `signal.sky` | `#2589FF` | `#4DA3FF` | **Utility Sky** — Photo gallery icon badge, `In Repair`, clickable links |
| `signal.skySoft` | `#E8F2FF` | `#102642` | Soft tint for utility/link pills |
| `signal.skyText` | `#0E5EC4` | `#6EB5FF` | Accessible sky text on card surfaces |

---

## 3. Typography & Scale

- **Font Family:** Geometric neo-grotesque sans-serif (`Inter` / `Roboto` / system default sans-serif) with **`tnum` (tabular lining numerals)** enforced on all money, counts, dates, and quantities.
- **Scale & Hierarchy:**

| Role | Size | Weight | Tracking | Example |
|---|---|---|---|---|
| **Display Hero** | `34sp` | Medium (`500`) | `-0.03em` | `₹42,800` |
| **Tile Metric** | `26sp` | Medium (`500`) | `-0.025em` | `18/24` · `2.8` |
| **Inline Unit Suffix** | `13sp` | Normal (`400`) | `0` | `/day` · `pkt` · `days` |
| **Screen Title** | `22sp` | SemiBold (`600`) | `-0.02em` | `Karkhana` |
| **Card Title** | `16sp` | SemiBold (`600`) | `-0.01em` | `Tata Shed` |
| **Body** | `14sp` | Normal (`400`) | `0` | `Welding & Roofing Shed` |
| **Action / Pill** | `12sp` | SemiBold (`600`) | `0` | `Present` · `Move` |
| **Eyebrow / Micro-Label** | `11sp` | Medium (`500`) | `+0.01em` | `Spent on workers` |

---

## 4. Spacing, Grid & Geometry

- **Base Grid:** `4dp` unit (`4, 8, 12, 16, 20, 24`).
- **Outer Screen Margin:** `16dp`.
- **Bento Gutter (between tiles):** `10dp`–`12dp`.
- **Tile Internal Padding:** `16dp` (compact tiles `14dp`, hero tiles `18dp`).
- **Corner Radii:**
  - Bento Tile / Card: **`24dp`**
  - Bottom Sheet top corners: **`28dp`**
  - Embedded Buttons / Attendance Pills / Inputs: **`16dp`** or **`999dp`** full pill
  - Status Dots, Calendar Day Cells, Corner `↗` Buttons, Avatars: **`999dp`** (true circle)
  - Thumbnails / Work Gallery Grid Items: **`16dp`**
- **Touch Targets:** Minimum **`48dp × 48dp`** on every interactive control (field/gloved-hand usability preserved).
- **Elevation:** Flat **`0dp`**. Hierarchy comes purely from background tone shift + optional `1dp` hairline border.

---

## 5. Signature Bento Component Anatomy

### A. Seamless Canvas Header (`KarkhanaTopBar`)
- **No heavy dark slab.** Matches `surface.canvas` seamlessly.
- Left: bold clean title (`22sp`, `ink.primary`) with optional quiet eyebrow/subtitle (`12sp`, `ink.muted`).
- Right: minimal circular icon buttons (`38–40dp` visual inside `48dp` touch target) — Theme toggle (`☾/☀`), Language pill (`हिं/EN`), Settings gear.
- **No colored accent bar underneath** — pure whitespace separation.

### B. Segmented Pill Switcher (Home `Sites | Overall`, Site Tabs)
- Full-pill track (`surface.cardSubtle`, `999dp` radius, `4dp` padding).
- Active segment: crisp pill fill (`surface.card` with subtle `1dp` border, or `ink.primary` with inverted text).
- Inactive segment: quiet `ink.muted` label. Zero chunky Material underlines.

### C. Wide Instrument Tile (2×1)
Used for **Site Cards**, **Site Hisab**, and **Machine Summary**:
1. **Top row:** Quiet eyebrow + bold hero stat/title on left; **circular `↗` action dot** or **circular ring badge** (`e.g. 64%`) on right.
2. **Optional progress line:** Minimal `2dp` track with active Vermilion/Lime fill + crisp circular endpoint dot (e.g., *time running / payment progress*).
3. **Single `1dp` hairline rule (`border.hairline`).**
4. **Bottom 3-column metadata strip:** Equal-width columns, zero vertical dividers — muted label on top, crisp tabular value below (e.g., `Workers | Machines | Profit`, or `Came In | Used | Left`).

### D. Square Bento Stat Tile (1×1)
- Used in pairs (`2-column` row) on Home for **`Active Sites`** and **`Present Today`**, and quick access **`All Workers`** / **`All Machines`**.
- Top-left: `34dp` circular utility icon badge (soft signal fill, colored icon) — **or** clean quiet label.
- Top-right: faint circular `↗` arrow dot when clickable.
- Bottom: big `28sp` tabular numeral + quiet 1-line subtitle.

### E. Segmented Pill-Block Meter (Consumables)
- Directly adapted from the reference `57%` battery tile:
- 5–6 rounded vertical capsule blocks (`width 10dp, height 24dp, radius 5dp`).
- Filled blocks in **Fresh Mint** (healthy > 40%), **Warm Amber** (medium 20–40%), or **Signal Vermilion** (low < 20%); remaining blocks in `surface.cardSubtle`.
- Instant sunlight-legible readout of rods, disks, and gas left on site.

### F. Circular `Daily Activity` Calendar (Worker Profile)
- Signature **inverted matte carbon tile (`surface.hero`)** even in light mode (mirrors the centerpiece calendar in the reference!).
- Header: quiet title + pill month switcher (`‹ December 2026 ›`).
- **7-column grid of circular day cells (`999dp`, `40–44dp` visual / `48dp` hit target):**
  - `Present`: **Volt Lime** `#C6F432` solid circle + dark `#141414` numeral
  - `Half Day`: Outlined ring (`#C6F432` stroke, transparent fill) + light numeral
  - `Absent`: **Signal Vermilion** `#FF4520` solid circle + white numeral
  - `Unmarked`: subtle `#2A2A2A` circle + muted numeral
  - `Today`: subtle `1.5dp` white ring + floating white pill marker if needed
  - `Future dates`: dimmed low-opacity `#1F1F1F` (locked — tap shows inline toast)

### G. Floating Primary Action Pill (FAB)
- Single compact pill or circular button in **Volt Lime (`#C6F432`)** with **Carbon Ink (`#141414`)** icon & label (`+ Add`).
- Clean flat contrast, subtle soft shadow only for floating lift above scrolling cards.

### H. Minimalist Attendance Pills (Site → Workers)
- 3 full-pill buttons (`999dp`): `Present` · `½ Half` · `Absent`.
- Unselected: quiet `surface.cardSubtle` with crisp readable label.
- Selected: solid signal fill (**Volt Lime** + `#141414` ink, **Warm Amber** + `#141414` ink, **Signal Vermilion** + `#FFFFFF` ink).

---

## 6. Karkhana Signal Mapping

| Domain State | Token | Visual Form |
|---|---|---|
| Site `Active` | `signal.mint` | Soft pill with dot |
| Site `On Hold` | `signal.amber` | Soft pill |
| Site `Done` | `ink.muted` / `surface.cardSubtle` | Quiet neutral pill |
| Attendance `Present` | `signal.lime` | Solid circle / pill (`#141414` ink) |
| Attendance `Half Day` | `signal.amber` (or lime outline on dark calendar) | Outlined ring / amber pill |
| Attendance `Absent` | `signal.vermilion` | Solid circle / pill |
| Machine `Working` | `signal.mint` | Soft pill |
| Machine `Needs Service` | `signal.amber` | Soft pill |
| Machine `In Repair` | `signal.sky` | Soft pill |
| Machine `Broken` | `signal.vermilion` | Soft pill |
| Money `Received` / Profit | `signal.mint` | `+₹` tabular |
| Money `Cost` / Loss | `signal.vermilion` | `-₹` tabular |
| Consumables Low (<25%) | `signal.vermilion` | Pill-block meter |
| Consumables Healthy | `signal.mint` / `signal.lime` | Pill-block meter |
| Cross-links (`Open Site`, `Photos`, `Worker`) | `signal.sky` / `↗` circle dot | Circular arrow chip or soft sky pill |

---

## 7. Minimalism Checklist (Before Shipping Any Screen)

- [ ] Is every box a single flat `24dp` tile with **no card-inside-a-card**?
- [ ] Are **90%+ of visible pixels** calm neutrals (`#F1F1F1`/`#FFFFFF` or `#0E0E0E`/`#1B1B1B`)?
- [ ] Does every money value and count use **tabular numerals (`tnum`)** with smaller muted units?
- [ ] Are section breaks done via **whitespace or one `1dp` hairline** instead of thick colored bars?
- [ ] Does every interactive control still satisfy **`≥ 48dp` touch target** and **WCAG AA contrast**?
- [ ] Does the screen feel calm, sparse, and instantly readable in **under 1 second**?

---

## 8. Format, Layout Rhythm & Typography (Feed & Heatmap Pattern)

Combines the **Matte Paper / Carbon Obsidian + Signal Accent** tokens above with the scannable **card-feed format and typography** of our second reference:

1. **Dual-Weight Inline Header**
   - Left: compact circular avatar / brand mark (`36dp`) + **`Title,`** (`20sp SemiBold`, `ink.primary`) paired with **`secondary context`** (`20sp Normal`, `ink.muted`), e.g., **`Karkhana,`** `25 Dec`.
   - Right: up to 3 compact circular icon buttons (`36dp` visual inside `48dp` hit target) — Theme, Language (`हिं/EN`), Settings.
2. **Instant Pill Search Bar**
   - Directly below the header on Home: full-width rounded input (`16dp` radius, `surface.card` / `surface.subtle`, leading search icon, quiet placeholder `Search sites, workers...`).
3. **Section Title Row**
   - Left: **`Your Sites (N)`** (`15sp SemiBold`, `ink.primary`).
   - Right: compact accent pill action (**`+ New Site`** in `signal.lime` with `#141414` ink).
4. **Site Activity Card Format**
   - **Header:** Circular photo/icon badge (`38dp`) + bold title (`16sp SemiBold`) + 1-line quiet metadata (`workType • Started 01 Dec`).
   - **3-Sub-Tile Stat Strip:** Three equal-width rounded inner tiles (`12dp` radius, `surface.subtle`), each centered:
     - Top: `15sp SemiBold` tabular value (`3`, `2`, `+₹42k`)
     - Bottom: `11sp Regular` muted label (`Workers`, `Machines`, `Profit`)
   - **7-Row Attendance Heatmap Grid (`S M T W T F S` × 12 weeks):**
     - Compact rounded squares (`3dp` radius, `3dp` gap).
     - Empty/future: faint tinted square (`borderSubtle` / low-alpha accent).
     - Any worker present on that site that day: intensity scaled from `signal.lime @ 38%` → `signal.lime @ 70%` → `signal.lime @ 100%`!
   - **Card Action Footer:**
     - Primary pill (`Open` / `Attendance` — `signal.lime` fill, `#141414` ink, rounded `12dp`).
     - Secondary pill (`Money` — `surface.subtle` fill, muted accent icon).
     - Compact square photo button (`[🖼]`, `44dp` visual / `48dp` touch target) — opens that site's Work Photo Gallery in 1 tap!
5. **3-Tab Minimal Bottom Dock (Home)**
   - Clean flat bar (`surface.card`, `1dp` top hairline): **`Home`** · **`Add`** (`+` Quick Action) · **`Overall`** (All-Sites Profit & Breakdown).
   - Active tab highlights icon & `11sp` label in `signal.limeText` (or `signal.lime` in dark mode).
6. **Font & Tracking Refinement**
   - Clean geometric sans-serif (`FontFamily.SansSerif`, zero bundled `.ttf` bloat).
   - Tight negative tracking (`-0.02em` to `-0.03em`) on titles and hero numerals; `tnum` on every count, amount, and date.
   - Dual-weight pairing (`SemiBold` primary word + `Normal` muted suffix) for calm, editorial legibility.
