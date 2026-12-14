# MineralAtlas v1.1.0 (Build 53) — Professional Diamond Pricing Workbench

**Release Date:** December 2026  
**Version:** `v1.1.0` (`versionCode = 53`)  
**Edition:** **MineralAtlas Full Edition** *(Single Official Public Edition)*  
**Package ID:** `com.roshanravan.mineralatlas`  
**Minimum Android:** Android 8.0 (API 26) · Target SDK 36  
**Signing Certificate SHA-256:**  
`81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE`

---

## Highlights

### 1. Traditional List 5 & Optional List 10 Diamond Pricing (Centralized Resolver)
- **Corrected Large-Diamond Benchmark Resolution:** Eliminated the previous fallback to Manual Pricing for diamonds weighing `6.00 ct` or more.
- **Traditional List 5 (Default):** Diamonds below `6.00 ct` match their exact weight bracket; all diamonds weighing `6.00 ct` or more (including `6.50 ct`, `8.00 ct`, `10.00 ct`, `25.00 ct`, `50.00 ct`, `100.00+ ct`) default to the `5.00–5.99 ct` reference price/ct table for both Round and Pear benchmarks (and compatible custom CSV lists). Totals always use the actual diamond weight with no artificial upper weight limit.
- **Optional Enable 10-Carat Price List (Default: OFF):** Persistent toggle under **Setup & Settings**. When enabled, diamonds from `6.00 ct` to below `10.00 ct` continue using List 5, while diamonds `10.00 ct` or more resolve dynamically against the available 10-carat reference table without assuming a fixed upper boundary. If List 10 is unavailable for the chosen shape/color/clarity, MineralAtlas transparently falls back to List 5 and flags the fallback clearly.
- Shared centralized resolver guarantees identical pricing convention behavior across Calculator, Price Matrix, Historical Comparisons, and Memory Recalculation.

### 2. Blank Initial Carat Weight & Always-Accessible New Calculation Button
- Removed the hardcoded `1.50 ct` initial weight: every new session starts cleanly with a blank Carat Weight field (`Enter Carat Weight`) and zero misleading sample totals.
- Added a pinned **New Calculation** button with a reset icon directly in the fixed Diamond Price Calculator header (always accessible without scrolling, single-tap instant reset with zero confirmation dialog): clears carat weight, totals, purchase/selling/expenses/markup/profit values, and notes while restoring user defaults and preserving persistent preferences, List 5/List 10 selection, downloaded price lists, credentials, and Memory records.

### 3. Interactive Discount / Premium Carousel, Optional Slider & Precision Controls
- **Carousel Picker (Default):** Horizontally scrollable, smooth-snapping percentage wheel (`−99%` to `+100%`) with centered highlighted selection pill, color-coded semantics (**Red** for discounts, **Green** for premiums, **Neutral** for `RAP / 0%`, WCAG-accessible in Light & Dark themes), tap-to-jump ticks, fine `−/+` step buttons, and optional haptic feedback.
- **Optional Horizontal Slider & Manual Numeric Entry:** Persistent selector lets dealers switch between Carousel Picker, Horizontal Slider, or Manual Entry Only while retaining direct numeric entry (including manual premiums above `+100%`).
- **Selectable Precision & Quick Presets:** Persistent `1%` and `0.5%` step precision plus optional customizable horizontally scrollable Quick Presets (`−50%`, `−40%`, `−30%`, `−20%`, `−10%`, `−5%`, `RAP`, `+5%`, `+10%`, `+20%`, `+30%`, `+50%`, `+100%`).
- Preserves exact `BigDecimal` (`DECIMAL128`) bidirectional solving with `Lock %`, `Lock $/ct`, and `Lock Total`.

### 4. Pricing Transparency, Quick Markup & Purchase/Selling Profit Workbench
- **Pricing Transparency Card:** Displays Actual Weight, Reference Table, Pricing Convention (`Traditional List 5`, `10-Carat Price List`, `List 10 → List 5 Fallback`), Actual vs. Benchmark Shape, Color, Clarity, Benchmark $/ct & Total, Adj %, Adjusted $/ct & Total, Source, Effective Date, Historical List Change, and optional Secondary Currency.
- **Quick Markup Controls:** Two customizable markup buttons supporting **Benchmark List Price**, **Adjusted Purchase $/ct**, or **Purchase Total** basis, displaying true **Margin %** separately from **Markup %** without falsely combining markup and discount percentages, plus one-tap transfer to the Profit Calculator.
- **Expandable Purchase Cost, Selling Price & Profit Calculator (Collapsed by Default):** Bidirectional Buy $/ct ↔ Buy Total and Sell $/ct ↔ Sell Total, Additional Expenses, **Gross Profit**, **Net Profit (after expenses)**, **Gross & Net Markup %**, **Gross & Net Margin %**, and Buy/Sell % vs. Benchmark.

### 5. Historical Price Lists, Price List Management & Authorized SAF CSV Export
- **Safe SQLite Schema v1 → v2 Migration:** Preserves all existing local pricing records while retaining up to 3/6/12/24 historical lists per shape locally (configurable), showing date-to-date benchmark changes (`Prev $/ct → Curr $/ct · ±$ · ±%`), and enabling historical snapshot selection and deletion.
- **Dedicated Price List Management:** Displays Round & Pear status, effective dates, last sync timestamp, validated record counts, available brackets, explicit **List 5** and **List 10** availability, Custom CSV Import, and Android Storage Access Framework (SAF) CSV export (original & normalized CSV for user-owned custom imported lists).
- **Direct Rapaport Connectivity Preserved:** Retains direct HTTPS subscriber login (`CSV2_Round.aspx`, `CSV2_Pear.aspx`) with Android Keystore AES-256-GCM encryption and non-destructive refresh failure handling.

### 6. Enhanced Price Matrix, Memory & Optional Currency Conversion
- **Price Matrix:** Uses the centralized List 5 / List 10 resolver, syncs with active actual weight, highlights the selected Color/Clarity cell, supports **Current & Historical** local snapshots, and switches cleanly between **Benchmark $/ct**, **Adjusted $/ct**, **Benchmark Total**, **Adjusted Total**, and **Full USD / Hundreds**.
- **Memory:** Stores complete valuation snapshots (including reference table, convention, trading profit/margin, and optional notes), with separate **Restore Original** (never mutates historical snapshots) and **Recalculate Latest** actions, plus **Edit Note**, **Duplicate**, **Delete**, and **Search**.
- **Optional Secondary Currency Conversion:** USD always remains primary; supports manual exchange rate entry and optional free ECB reference rate refresh (`api.frankfurter.dev`, zero API key, cached offline with source, timestamp, and >7-day staleness warning).

---

## Provider-Data & Scope Disclosures
- **CSV Export Restriction for Provider Downloads:** To comply with proprietary subscriber redistribution terms, SAF original/normalized CSV export is enabled for **user-owned custom imported CSV lists** only; provider-downloaded Rapaport files remain locally cached for offline calculations and historical comparison without re-export.
- **Optional ECB Currency Coverage:** Free ECB reference rates via Frankfurter cover major ECB-published currencies (EUR, GBP, CHF, CAD, AUD, JPY, INR, HKD, SGD, CNY, etc.); currencies not published by ECB (such as AED) remain fully supported via manual exchange rate entry.
- **Verification Scope Notice:** This release was verified via compilation, JVM unit tests (`V100ReleaseFeaturesTest`, `Build47AcceptanceTest`, `HelpAndTestingRegistryTest`), production Full Edition packaging, `apksigner` permanent certificate verification, `aapt` metadata/permissions audit, APK ZIP integrity, SHA-256 verification, and live GitHub Release download verification. A separate comprehensive emulator or manual device testing campaign was not performed for this release per release authorization.

---

## Full Edition Single-Release Policy & Upgrade Path
- MineralAtlas publishes **only the Full Edition** (`MineralAtlas-v1.1.0-full.apk`, `com.roshanravan.mineralatlas`) signed with the permanent RSA-4096 production key.
- **Upgrading from `v1.0.0` or `v1.0.1` (Full or production-signed Standard Edition):** Install `MineralAtlas-v1.1.0-full.apk` directly in-place; all local preferences, price lists, credentials, Memory entries, favorites, pins, dossiers, and plots are preserved automatically (SQLite v1 → v2 migration runs seamlessly).
- **Obtainium Filter Regex:** `MineralAtlas-.*-full\.apk$`
