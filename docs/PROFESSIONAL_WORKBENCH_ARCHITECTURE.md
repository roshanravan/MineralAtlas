# MineralAtlas — Unified Professional Examination Workbench Architecture

**Introduced:** `v0.9.0` (Build 40) · **Enhanced:** `v0.9.5` (JSON Portability) & `v1.0.0-rc2` (Jewelry Workspace & Help Integration)

## 1. Purpose & Evidence Discipline

The **Unified Professional Examination Workbench** (`ExaminationWorkbenchEngine.kt`, `ExaminationWorkbenchStore.kt`, `ExaminationWorkbenchPanels.kt`, `ExaminationWorkbenchScreen.kt`, `ExaminationWorkbenchExporter.kt`) gives gemologists, jewelers, and appraisers a structured, 100% offline dossier environment for multi-component jewelry examination.

Every record enforces strict separation across five epistemological tiers:
1. **Observed** — Visual traits, observed purity stamps, and observed signatures recorded strictly as text (never authenticated by software; zero hallmark photo libraries).
2. **Measured** — Direct instrument readings (dimensions in mm, gram weights, RI, DR, SG).
3. **Estimated** — Mounted gemstone weights (Carmona/GIA formulas) and geometric metal estimates.
4. **User-Supplied Provenance** — Client receipts, auction records, or verbal histories explicitly labeled *User-Supplied / Unverified*.
5. **Working Examination Output** — Clearly stamped *"Practitioner working worksheet — NOT an official gemological laboratory certificate or formal USPAP appraisal."*

## 2. Canonical Cross-Module Integration

- **Unified Inclusion Plotter:** Links directly to saved plots in `InclusionPlotterStore` via stable plot IDs without copying canvas files.
- **Jewelry & Gemology Workspaces:** Accessible from both `Jewelry` and `Gemology` (plus `Universal Tool Finder`) pointing to one canonical `Toolkit.ExaminationWorkbench` screen and one local JSON store.
- **Cost & Value Calculation Worksheet:** Explicitly distinguishes **Markup %** `(Price − Cost) / Cost` from **Gross Margin %** `(Price − Cost) / Price`.
- **Offline Data Portability:** Exports printable multi-page **PDF**, **Plain Text**, and full **JSON Backups** via `FileProvider` (`cacheDir/workbench_exports/`), with non-destructive merge restore in `Settings → Offline Backup & Data Portability`.
- **Strict Privacy Isolation:** Never touches network permissions, cloud storage, or the In-App Testing Assistant's exports.
