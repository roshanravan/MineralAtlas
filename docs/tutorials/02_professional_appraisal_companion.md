# Track 2 Tutorial: Professional Appraisal Companion

- **Feature ID:** Integrated inside `lab.examination_workbench` (**Professional Examination Workbench → Appraisal Tab**)
- **Access Path:** **Discover → Examination Workbench** (or **Jewelry / Gemology → Professional Examination Workbench**) → Open or create a Shared Jewelry Record → Select **Appraisal Companion**.
- **Scope:** Structured offline appraisal assignment workflow supporting assignment metadata, intended use & market level selection, human-entered valuation amounts, market comparable logging, standards checklist gating (`USPAP`, `ASA`, `NAJA`, `IVS`, or custom framework), and profile-based reviewed exports (`C04` / `C06`).

> **Strict Professional & Ethical Boundary:** MineralAtlas **NEVER** generates automated market values, retail replacement estimates, or appraisal conclusions from formulas or scrap metal spot prices. Every valuation figure must be independently researched and **manually entered by a qualified human appraiser**.

---

## 1. Key Structural Safeguards

1. **Human-Entered Values Only:** Value conclusions are stored in exact integer minor currency units (`Long`) with explicit currency code, effective date, market level (e.g., *Retail Replacement — New*, *Fair Market Value*, *Orderly Liquidation*), and valuation approach (*Sales Comparison*, *Cost*, *Income*).
2. **Explicit Standards Gate:** Before exporting a client appraisal report, the user explicitly confirms scope-of-work disclosures, limiting conditions, appraiser qualifications, and applicable standards framework (`USPAP`, `ASA`, `NAJA`, `IVS`, or `Not Applicable / Internal Worksheet`).
3. **C04 / C06 Reviewed Exports:** Internal dealer cost basis, confidential counterparty notes, and private acquisition margins are **stripped by scalar allowlists (`C04`)** when exporting `Client Appraisal` or `Insurance Summary` profiles. Any user-authored free-text remarks must pass explicit review acknowledgment (`C06`).

---


## Verified Android Runtime Screenshot (v1.5.0 Build 57 · API 36 · Offline)

![Professional Appraisal Companion, AndroidKeyStore AES-256-GCM Vault, and C04/C06 Reviewed Export panel inside Examination Workbench (Android API 36, Build 57)](../illustrated/screenshots/v150-02-appraisal-companion.webp)

*Professional Appraisal Companion, AndroidKeyStore AES-256-GCM Vault, and C04/C06 Reviewed Export panel inside Examination Workbench (Android API 36, Build 57)*

## 2. Step-by-Step Worked Example (Fictional Trade Scenario)

**Scenario (Fictional):** *Mercer Gemological Services* accepts an insurance replacement appraisal assignment for a client's 1.82 ct natural unheated Ceylon blue sapphire platinum solitaire ring.

### Walkthrough in MineralAtlas
1. **Create Shared Jewelry Record:** In **Examination Workbench**, create record `REC-2026-0142` (*"Platinum Sapphire Solitaire Ring"*). Record measured stone dimensions (`7.95 × 6.12 × 4.28 mm`), `Weight Estimator` transfer (`1.82 ct`), `Pt950` alloy weight (`5.40 g`), and lab report reference (`Synthetic Lab Alpha #88412`, *No indications of heating*).
2. **Open Appraisal Companion Tab:**
   - **Assignment Type:** Insurance Replacement Valuation (Retail Replacement — New, Like Kind & Quality).
   - **Effective Date of Value:** `2026-10-15`.
   - **Inspection Date:** `2026-10-15` (Physical examination, unmounted? `No — Mounted; weight calculated/reported from lab report`).
   - **Intended Users:** Named client & named insurance underwriter.
3. **Log Market Comparables (3 Human-Researched Comps):**
   - `Comp 1`: `1.75 ct` unheated Sri Lankan blue sapphire, Pt950 solitaire, retail listing `USD 9,200.00` (Source: Independent trade retail archive, Oct 2026).
   - `Comp 2`: `1.90 ct` unheated Sri Lankan blue sapphire, Pt950 solitaire, retail listing `USD 10,400.00`.
   - `Comp 3`: `1.80 ct` unheated blue sapphire, Pt950 ring, completed retail sale `USD 9,650.00`.
4. **Enter Human Valuation Conclusion:**
   - Appraiser manually enters `USD 9,800.00` (stored as `980000` minor units in `USD`) with written reconciliation narrative.
5. **Run Pre-Export Gates:**
   - Run **Trade Disclosure Checker (`C08`)** — `0` critical contradictions.
   - Review the **Standards & Limiting Conditions Checklist** (confirming mounting limitation: color/clarity graded in mounting as permitted by setting).
   - Select export profile **`Client Insurance Summary (Redacted)`** → Verify confidential internal notes and acquisition costs are excluded (`C04`), confirm reviewed free-text (`C06`), and export PDF/JSON.

---

## 3. Limitations

- Does not connect to live auction archives, Rapaport/GemGuide valuation feeds, or automated AVM models.
- Legal enforceability and USPAP/IVS compliance of a completed appraisal document remain the sole responsibility of the signing appraiser.
