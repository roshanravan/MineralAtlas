# MineralAtlas v1.5.0 (Build 57) — Official Full Edition Release Notes

> **Official Release Notice:** MineralAtlas `v1.5.0` (`versionCode = 57`, Full Edition — `MineralAtlas-v1.5.0-full.apk`) is the official combined Production020 + Cycle II release (`applicationId = com.roshanravan.mineralatlas`). Production020 Build 56 (`v1.3.0`) is preserved as an unpublished internal baseline and is not published separately. All unverified scientific tolerances, statutory AML thresholds, automated compliance decisions, and non-U.S. regulatory rules remain **disabled by default** pending independent specialist and legal counsel review. Owner release authorization does **not** constitute independent scientific or legal approval.

---

## Executive Summary

**MineralAtlas v1.5.0 (Build 57)** unifies all **11 professional development tracks** into one offline-first Android workstation (`100` registered features, `100%` offline Help coverage across `22` categories, additive SQLite `DB_VERSION = 2` schema):

- **Production020 Foundation (Tracks 1–7):** Transactional Shared Jewelry Record SQLite store with lossless legacy migration, Trade Disclosure & Misnomer Checker (FTC 16 CFR Part 23 advisory rules), Professional Appraisal Companion (human-entered values + USPAP/ASA/NAJA/IVS gate + `C04`/`C06` reviewed redacted exports), Advanced 7-Modality Spectroscopy Companion (`C11`), Opal Laboratory (`C12` + `CONF-OP-005` hydrophane safety), Dealer Inventory/Memo/Consignment Workbench (`C10`), and Track 7 Jewelry Taxonomy enhancements.
- **Cycle II Hardened Trade & Lab Suite (Tracks 8–11):**
  1. **Track 8 — Trade Credit & Counterparty Risk (`lab.trade_credit`):** Checked 64-bit integer exposure ledger, explicit ISO-4217 currency precision with separate currency totals, unknown limits/dates preserved as `null`, historically accurate `asOf` exposure reconstruction, atomic partial & full memo-to-invoice conversions without double-counting, and `INSERT`/`UPDATE`/`DELETE` balance guards.
  2. **Track 9 — Brokerage & Trade Contract (`lab.brokerage_contract`):** Flat, Progressive, and Whole-Amount commission tier schedules, deterministic Largest-Remainder (Hamilton) multi-broker splits reconciling every minor unit (`2¢` split `30/30/30/10` → `[1¢, 1¢, 0¢, 0¢]`), explicit deficit-balance preservation (never clamped), external split privacy, and evidence-reconciled settlement locks.
  3. **Track 10 — AML / KYC Organizational Companion (`lab.aml_kyc_companion`):** Strict zero-free-text storage (`[A-Z0-9_-]{2,24}` code tokens + closed enums + validated `vault:*` encrypted references), authenticated `SessionScope` enforcement, conservative completeness/expiration guards, and blank-by-default user-defined review thresholds (zero hardcoded statutory thresholds or automated compliance verdicts).
  4. **Track 11 — Multi-Lab Report Comparator (`lab.multi_lab_comparator`):** Side-by-side structured gemological report comparison with composite identity (`lab`, `reportNumber`, `revisionNo`, `reportKind`), verbatim `ObservationState` preservation (`OBSERVED`, `MEASURED`, `OPINION`, `NEGATIVE_FINDING`, `NOT_REPORTED`, `NOT_EXAMINED`), zero keyword-based equivalence assumptions, and optional user-defined tolerance parameters.

---

## Hardening & Safety Matrix (Gaps 1–6 Closed)

| Hardening Item | Repository Enforcement | SQLite Trigger / Constraint Enforcement |
| :--- | :--- | :--- |
| **Gap 1 — Brokerage Settled Guard** | Blocks `saveDeal` with `SETTLED`, requires 10,000 bp split & reconciled evidence in `settleDealAtomic`, blocks post-settlement mutation/deletion | `c2_brokerage_insert_settled_guard`, `c2_brokerage_settle_guard`, `c2_split_delete_guard`, `c2_brokerage_deal_delete_guard` |
| **Gap 2 — KYC Reviewed Guard** | Blocks `saveDossier` directly as `USER_REVIEWED`; `markDossierReviewed` requires non-empty verified non-expired vault-backed checklist | `c2_kyc_insert_reviewed_guard`, `c2_kyc_complete_guard`, `c2_kyc_item_update_guard`, `c2_kyc_item_delete_guard` |
| **Gap 3 — Exposure Paid Guard** | Blocks constructing/updating exposure as `PAID` with non-zero balance; blocks principal reduction below payments/conversions; blocks deleting paid/linked exposures | `c2_credit_exp_insert_guard`, `c2_credit_exp_update_guard`, `c2_credit_exp_delete_guard` |
| **Gap 4 — Zero Free-Text AML** | Removed all free-text fields (`label`, `notes`, `advisoryPrompts`); strict code-token regex + closed `KycItemCode` / `AmlAdvisoryCode` + `vault:*` format validator | `CHECK (col NOT GLOB '*[^A-Z0-9_-]*' AND length(col) BETWEEN 2 AND 24)` + `vault:*` check |
| **Gap 5 — Full CRUD Parity** | Full `INSERT`, `UPDATE`, `DELETE` guards across all 4 repositories including lab-report deletion protection | `c2_lab_report_struct_delete_guard` + full CRUD triggers across Tracks 8–11 |
| **Gap 6 — Partial Memo, As-Of, Scopes & Multi-Tranche Settlement** | `memo_conversion_link` partial/full atomic conversion with crash rollback, exact `asOf` historical reconstruction, `SessionScope` RBAC, multi-tranche evidence sum reconciliation | `memo_conversion_link` FK + trigger guards + `operation_receipt` durable idempotency |

---

## Disabled Feature Gates (Mandatory Pending Independent Review)

`Cycle2FeatureGateConfig` keeps all unaccepted rules strictly **disabled**:
- `UNVERIFIED_STATUTORY_THRESHOLDS_ENABLED = false`
- `AUTOMATED_COMPLIANCE_DECISIONS_ENABLED = false`
- `FIXED_SCIENTIFIC_LAB_TOLERANCES_ENABLED = false`
- `SYNTHETIC_CANDIDATE_MODE = true`

---

## Installation, Lossless Upgrade & Encrypted Backup Guide

- **Fresh Install:** Download `MineralAtlas-v1.5.0-full.apk` and `MineralAtlas-v1.5.0-full.apk.sha256` from the official GitHub Release, verify the SHA-256 checksum, and install on Android 8.0+ (API 26+).
- **Obtainium Auto-Updates:** Track `https://github.com/roshanravan/MineralAtlas` with APK filename filter `MineralAtlas-.*-full\.apk$`.
- **Lossless In-Place Upgrade (`v1.2.1` Build 55 / internal Build 56 → `v1.5.0` Build 57):** Signed with the permanent MineralAtlas RSA-4096 production certificate (`81:57:30:C6:79:2E:26:6A:0B:90:FA:78:16:F9:F1:26:D1:60:07:B0:67:56:AB:B1:16:1A:45:97:45:8E:71:CE`). Installing over `v1.2.1` (Build 55) or internal Build 56 migrates legacy dossiers losslessly into SQLite `v2` (`49` tables, `71` triggers) while preserving favorites, pinned tools, vault keys, and records.
- **Encrypted Backup & Restoration:** In **Examination Workbench → Appraisal & Export**, enter a strong passphrase (`≥ 8` characters, recommended `≥ 14`) and tap **Export Encrypted Full Backup** (`.maenc.json`, PBKDF2-HMAC-SHA256 `120,000` iterations + AES-256-GCM) or **Restore Encrypted Backup** to recover records cleanly on any device.

## Complete Documentation Suite

- [11-Track Professional Tutorials Index (with Genuine API 36 Screenshots)](tutorials/README.md)
- [Integrated Cross-Tool Workflows](CROSS_TOOL_WORKFLOWS.md)
- [Backup, Restore, Migration, Privacy & Security Guide](BACKUP_MIGRATION_PRIVACY_SECURITY.md)
- [Jewelry Data Requirements Audit](JEWELRY_DATA_REQUIREMENTS_AUDIT.md)
- [v1.5.0 Verified Screenshot Log](SCREENSHOT_CAPTURE_PLAN_v1.5.0.md)
- [v1.5.0 Release-Readiness & Governance Report](RELEASE_READINESS_REPORT_v1.5.0.md)
