# MineralAtlas — Beta Testing Feedback & Issue Triage Process

To support concurrent testing by gemologists, jewelers, mineralogists, appraisers, and collectors without halting ongoing milestone development, all incoming beta reports are categorized, triaged, and scheduled cleanly across four distinct tracks.

---

## 1. Feedback Taxonomy (Mirrored in Settings → Beta Testing & Feedback)

| Tag | Category | Examples | Default Routing |
| --- | --- | --- | --- |
| **`[BUG]`** | **Technical Bug** | Crash, calculation formula error, persistence loss on upgrade, broken navigation, theme/layout clipping | Crash/data-loss/math bugs → immediate hotfix or current milestone; low-severity polish → next maintenance point release |
| **`[SCIENCE]`** | **Scientific Inaccuracy** | Incorrect SG/RI range, nomenclature wording, GIA/CIBJO/IMA standard discrepancy, missing provenance nuance, historical date/attribution correction | Verified against primary authoritative literature (`scientific_library_index.sqlite` / GIA / CIBJO / IMA) before editing; logged with citation in `docs/SCIENTIFIC_REVIEW.md` and scheduled into next scientific refinement release |
| **`[UX]`** | **Usability Issue** | Hard-to-find tool, confusing filter label, small touch target, slow workflow, unclear unit selector | Grouped by screen and resolved during the active or next UI refinement pass |
| **`[FEATURE]`** | **Feature Suggestion** | New calculator, new pearl/diamond reference chart, additional historical period, export format | Reconciled against [ROADMAP.md](../ROADMAP.md) & [GEMOLOGY_ROADMAP.md](GEMOLOGY_ROADMAP.md); never injected mid-milestone as an unverified placeholder |

---

## 2. Severity & Milestone Triage Rules

1. **P0 — Crash / Data Loss / Redistribution Leak:** Block external distribution immediately; fix and re-audit before issuing a replacement build.
2. **P1 — Calculation or Scientific Error:** Verify mathematically or against authoritative primary sources; fix in the active development branch and add a regression unit test (`JVM` or `Python`).
3. **P2 — Usability / Non-Blocking UI Defect:** Track cleanly in the next refinement checkpoint (`v0.7.2` / `v0.7.3`) without stalling current scientific feature milestones.
4. **P3 — New Feature / Long-Term Enhancement:** Map to the appropriate future milestone (`v0.7.3`–`v0.9.5`) subject to project owner approval.
