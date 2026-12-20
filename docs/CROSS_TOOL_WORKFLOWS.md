# MineralAtlas v1.5.0 — Integrated Cross-Tool Professional Workflows

> **Fictional Training Scenarios:** Every person, company, laboratory number, and dollar figure below is synthetic/fictional. These three end-to-end workflows demonstrate how the **Shared Jewelry Record** (`mineralatlas_professional.db` schema v2) connects all 11 development tracks across MineralAtlas without re-entering measurements or losing provenance.

---

## Workflow 1: High-Value Colored Stone Acquisition, Multi-Lab Reconciliation & Co-Brokered Sale
*(Tracks 1, 3, 5, 6, 8, 9, 10, 11)*

**Fictional Case:** *Meridian Gems* considers brokering a `3.20 ct` unheated Kashmir-type blue sapphire (`SKU: SYNTH-SAP-320`) accompanied by two laboratory reports for a wholesale business buyer (`PARTY_SYNTH_BUYER_04`) at **`USD 36,000.00`**.

1. **Create Canonical Shared Record (Track 5 — Examination Workbench):**
   - Log physical measurements (`9.12 × 7.64 × 5.21 mm`), RI (`1.762–1.770`, DR `0.008`), microscopic inclusions (`silk`, `fingerprint`, `color zoning`), and attach a plotted diagram from **Inclusion Plotter**.
   - Tag every measurement explicitly as `Measured` or `Observed`.
2. **Verify Spectroscopy & Treatment Claims (Track 3 — Advanced Spectroscopy):**
   - Import local `532 nm` Raman and FTIR XY spectra into **OpticsLab → Advanced 7-Modality** (`C11` axis check passes).
   - Inspect unfiltered local maxima (`3309 cm⁻¹` absence/presence context) and attach the spectrum summary + file SHA-256 hash to the Shared Record.
3. **Compare Both Laboratory Reports Side-by-Side (Track 11 — Multi-Lab Report Comparator):**
   - Enter `Synthetic Lab Alpha #4410` (`3.200 ct`, *"No indications of heating"* `[NEGATIVE_FINDING]`, *"Region A"* `[OPINION]`) and `Synthetic Lab Beta #9921` (`3.215 ct`, *"No indications of heating"* `[NEGATIVE_FINDING]`, *"Region B"* `[OPINION]`).
   - With no tolerance set, weight shows exact delta `0.015 ct`; origin shows **`OPINION_DIFFERENCE`** without picking a winner.
4. **Audit Marketing & Invoice Description (Track 1 — Trade Disclosure Checker):**
   - Paste draft sale description into **Trade Disclosure Checker** → Verify zero `C08` treatment contradictions and confirm conflicting lab origin opinions are disclosed transparently rather than cherry-picked.
5. **Complete Organizational KYC Checklist (Track 10 — AML/KYC Companion):**
   - Unlock local authenticated session (`KYC_READ/WRITE/EXPORT`).
   - Verify structured counterparty code `PARTY_SYNTH_BUYER_04` has non-expired, vault-backed (`vault:*`) verification items on file; enter internal company threshold (`USD 10,000.00`) → Structured code `USER_THRESHOLD_MET` logged (zero free-text PII).
6. **Check Counterparty Exposure & Convert Memo (Track 6 + Track 8 — Dealer Workbench & Trade Credit):**
   - Log incoming memo custody in **Dealer Workbench** (`Ownership = Vendor Owned`, `Custody = In Vault`).
   - Check buyer's open receivables & credit limit in **Trade Credit** as of sale date (`USD` ledger checked separately from any `EUR` exposures).
7. **Calculate Tiered Commission & Co-Broker Split (Track 9 — Brokerage & Trade Contract):**
   - Compute Progressive commission (`10%` on first `$10,000` + `5%` on `$26,000` = **`USD 2,300.00`**), split `60% / 40%` (`$1,380.00` / `$920.00`) via Largest-Remainder allocation, keep internal splits hidden from the external operational summary, and lock deal to `SETTLED` only after reconciled wire evidence totals match.

---

## Workflow 2: Estate Opal Ring Examination, Hydrophane Safety & Insurance Appraisal
*(Tracks 1, 2, 4, 5, 7)*

**Fictional Case:** A private client brings an antique-style 18K yellow gold ring set with an oval cabochon opal (`11.4 × 8.6 × 4.1 mm`) for an insurance replacement appraisal.

1. **Structural & Style Documentation (Track 7 — Jewelry Design Atlas & Description Builder):**
   - Identify setting and style in **Jewelry Design Atlas**: *Bezel-set cathedral solitaire with hand-engraved scroll gallery and milgrain edge*.
   - Compose the structured ring description with ring-specific conditional attributes (`Size 6.5 US`, `Half-round 2.4 mm shank`, `Stamped 750 [Reported]`).
2. **Safe Opal Assessment (Track 4 — Opal Laboratory):**
   - Inspect girdle seam against **Opal Lab** schematics → Confirmed **Solid Opal** (no flat cement doublet plane or quartz triplet cap).
   - Check hydrophane indicators → Because origin is unverified and porosity is suspected, follow **CONF-OP-005 Non-Immersion Safety Protocol** (skip hydrostatic SG in water; use **Cabochon Weight Estimator** from dimensions instead: `~2.35 ct` `[Estimated]`).
   - Log uncalibrated tone (`N6` Dark Opal range), brightness (`4/5`), and `Flash` play-of-color pattern (`C12` separates from matrix patterns).
3. **Transfer Calculations (Track 5 — Shared Record `C03`):**
   - Append cabochon weight estimate (`2.35 ct`) and precious-metal alloy weight estimate (`18K`, `4.90 g` net mounting) to the Shared Jewelry Record immutably.
4. **Disclosure Hygiene & Appraisal Completion (Track 1 + Track 2):**
   - Run **Trade Disclosure Checker** (`0` contradictions).
   - Enter 3 independent human-researched market comparables and the appraiser's manual Replacement Value conclusion in **Appraisal Companion**, complete the USPAP/limiting-conditions checklist, and export the **Client Insurance Summary (Redacted)** profile (`C04`/`C06`).

---

## Workflow 3: Calibrated Melee Parcel Partial Sale, Partial Return & Historical Aging Audit
*(Tracks 5, 6, 8)*

**Fictional Case:** *Atlas Wholesale Diamonds* sends a `50`-stone melee parcel (`10.000 ct` = `10,000 mct`) on outgoing memo valued at `USD 12,000.00` (`USD 1,200.00/ct`) on `2026-11-01`.

1. **Allocate Outgoing Memo Atomically (Track 6 — Dealer Workbench `C10`):**
   - `C10` verifies sufficient unallocated stock and non-null weight (`10,000 mct`) before recording custody transfer (`Custody = Out on Memo`).
2. **Record Partial Sale & Partial Return (Track 6 + Track 8):**
   - On `2026-11-12`, customer keeps `20` stones (`4.000 ct` = `4,000 mct`, `USD 4,800.00`) and returns `10` stones (`2.000 ct` = `2,000 mct`). `20` stones (`4.000 ct`, `USD 4,800.00`) remain on open memo.
   - In **Trade Credit**, perform atomic **Partial Memo-to-Invoice Conversion (`$4,800.00`)** on `2026-11-12` (`memo_conversion_link` recorded).
3. **Audit Historical Exposure on Any Date (Track 8):**
   - `asOf = 2026-11-05` → Reconstructs original memo exposure cleanly without future invoice leakage.
   - `asOf = 2026-11-15` → Reconstructs exact combined exposure (remaining open memo + new `$4,800.00` invoice) with **zero double-counting**.
   - Attempting to mark the `$4,800.00` invoice `PAID` before full payment is recorded is blocked at both repository and SQLite trigger levels (`Gap 3`).
