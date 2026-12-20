# Track 11 Tutorial: Multi-Lab Report Comparator

- **Feature ID:** `lab.multi_lab_comparator`
- **Access Paths:** **Gemology → Multi-Lab Report Comparator**, **Tools → Specialized laboratories → Multi-Lab Report Comparator**, or Universal Search (`"compare lab reports"`, `"multi-lab"`, `"certificate diff"`).
- **Status in v1.5.0 Candidate:** Isolated hardened comparison engine + SQLite v2 additive tables (`lab_report_structured`, `lab_report_comparison_set`, `lab_report_comparison_member`) with full `DELETE` integrity protection (`c2_lab_report_struct_delete_guard`). **Unverified cross-lab equivalence rules and fixed tolerances remain DISABLED (`Cycle2FeatureGateConfig`).**

---

## 1. Scientific & Gemological Comparison Principles

Comparing two gemological laboratory reports (or an original report vs. a later recheck) is notoriously error-prone when software oversimplifies terminology. Track 11 enforces four strict scientific rules:

1. **Composite Report Identity (`ReportCompositeIdentity`):**
   - Every report is uniquely identified by `(labName, reportNumber, revisionNo, reportKind)` where `reportKind` distinguishes `ORIGINAL`, `RECHECK`, `UPDATE`, and `CONSULTATION`. An updated report never silently overwrites an earlier report.
2. **Verbatim Observation States (`ObservationState`):**
   - Every key field (`speciesVariety`, `treatmentCall`, `originOpinion`, `colorGrade`, `clarityGrade`) pairs its **exact verbatim wording** with an explicit state:
     - `OBSERVED` — Positive analytical observation (e.g., *"Heated (minor residues)"*)
     - `NEGATIVE_FINDING` — Explicit negative laboratory call (e.g., *"No indications of heating"*)
     - `OPINION` — Interpretive gemological opinion (e.g., geographic origin *"Burma (Myanmar)"*)
     - `NOT_REPORTED` — Field omitted or not requested on that report
   - **Crucial Guard:** `NOT_REPORTED` is **never** equated with `NEGATIVE_FINDING`! A report that simply omitted an origin or treatment test produces `MISSING_OR_UNREPORTED`, never a false match or false contradiction.
3. **Zero Unverified Keyword Equivalence:**
   - MineralAtlas does **not** assume that *"Minor"* at Lab A equals *"F1"* at Lab B, or that *"Pigeon's Blood"* at two labs share identical spectrophotometric boundaries. Exact verbatim matches show `VERBATIM_MATCH`; differing verbatim calls show `DISCREPANCY` (for factual measurements/calls) or `OPINION_DIFFERENCE` (for interpretive calls like geographic origin).
4. **User-Defined Tolerance Parameters Only:**
   - The weight tolerance field starts **blank (`null`)** — no fixed `±0.01 ct` or `±0.02 ct` rule is hardcoded.
   - Without a user tolerance, `2.500 ct` vs. `2.520 ct` is flagged as an exact `DISCREPANCY (Δ = 0.020 ct)`.
   - If the user enters a documented tolerance (e.g., `0.03 ct`, basis: *"Owner bench calibration comparison"*), the comparator reports **`WITHIN_USER_TOLERANCE (Δ = 0.020 ct ≤ ±0.030 ct)`** while explicitly citing the user's stated basis.

---


## Verified Android Runtime Screenshot (v1.5.0 Build 57 · API 36 · Offline)

![Multi-Lab Report Comparator on Android API 36 (Build 57) showing verbatim observation states, C08 treatment disagreement alert, and raw weight delta without hardcoded tolerances](../illustrated/screenshots/v150-11-multilab-comparator.webp)

*Multi-Lab Report Comparator on Android API 36 (Build 57) showing verbatim observation states, C08 treatment disagreement alert, and raw weight delta without hardcoded tolerances*

## 2. Step-by-Step Worked Example (Fictional Trade Scenario)

**Scenario (Fictional):** A colored-stone dealer compares two laboratory reports accompanying the same `2.50 ct` unmounted ruby before finalizing a trade purchase:
- **Report A:** `Synthetic Lab Alpha #1001` (`Original`, `2026-09-01`) — Weight: `2.500 ct`, Species: `Natural Ruby` (`OBSERVED`), Treatment: `No indications of heating` (`NEGATIVE_FINDING`), Origin: `Region X` (`OPINION`).
- **Report B:** `Synthetic Lab Beta #2002` (`Original`, `2026-09-10`) — Weight: `2.520 ct`, Species: `Natural Ruby` (`OBSERVED`), Treatment: *(blank)* (`NOT_REPORTED`), Origin: `Region Y` (`OPINION`).

### Walkthrough & Exact Expected Results
1. Open **Multi-Lab Report Comparator**.
2. Populate Report A and Report B with their exact verbatim fields and observation states.
3. Leave **User Weight Tolerance** blank first → Observe comparison rows:
   | Field | Report A | Report B | Outcome |
   | :--- | :--- | :--- | :--- |
   | **Weight (ct)** | `2.500 ct` | `2.520 ct` | `DISCREPANCY` (`Δ = 0.020 ct`; no user tolerance set) |
   | **Species / Variety** | `Natural Ruby` (`OBSERVED`) | `Natural Ruby` (`OBSERVED`) | `VERBATIM_MATCH` |
   | **Treatment / Enhancement** | `No indications of heating` (`NEGATIVE_FINDING`) | *(Not Reported)* (`NOT_REPORTED`) | `MISSING_OR_UNREPORTED` (explicitly NOT treated as matching or contradicting) |
   | **Geographic Origin** | `Region X` (`OPINION`) | `Region Y` (`OPINION`) | `OPINION_DIFFERENCE` (interpretive lab divergence — review with buyer/seller) |
4. Now enter **User Weight Tolerance = `0.03`** with Basis `"Calibration variance check across two balances"`:
   - Weight row updates transparently to **`WITHIN_USER_TOLERANCE`** (`0.020 ct ≤ 0.030 ct`, attributed to user parameter).
5. Cross-check treatment disclosure implications in **Track 1 (Trade Disclosure Checker)** before quoting the stone.

---

## 3. Limitations

- Offline structured comparison tool only; does **not** connect to laboratory online report-check portals or verify physical certificate authenticity.
- Never replace direct inspection of original certificates and physical stone verification (measurements, weight, inclusion plot match) against each report.
