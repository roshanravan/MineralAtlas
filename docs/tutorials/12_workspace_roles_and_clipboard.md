# Track 12 — Workspace Role Picker & App-Wide Copy-to-Clipboard (`v1.8.0`–`v1.8.2`)

> **Applies to:** MineralAtlas **v1.8.2 (Build 64 — Full Edition)** · Introduced in `v1.8.0` (Build 62), refined in `v1.8.1` (Build 63) and `v1.8.2` (Build 64).
> **Offline & Privacy Guarantee:** Role preferences stay strictly local in `SharedPreferences`. Sensitive clipboard exports (such as AML/KYC audit snippets) automatically tag Android 13+ (`API 33+`) clipboard entries with `ClipDescription.EXTRA_IS_SENSITIVE = true`.

---

## 1. Workspace Role Picker (Soft Search Prioritization)

MineralAtlas packs **100 registered destinations** and **60 jewelry calculation modes** into a single offline Android workstation. To help professionals find their daily tools faster without ever hiding or locking out any feature, MineralAtlas provides **five selectable Workspace Roles**:

| Role | Prioritized Focus | Mapped Tools (`v1.8.2`) |
| :--- | :--- | :---: |
| **All Tools** *(Default)* | Neutral search ranking across every workspace — zero boosting or partitioning. | All 100 |
| **Gemologist / Lab** | Identification, optics, spectroscopy, Perceptual ColorLab, Fancy Color Diamond Lab, Opal & Pearl labs, inclusion plotting, mineral/gemstone encyclopedias, and molar mass calculation. | 56 |
| **Wholesaler / Dealer** | Diamond Price Calculator, Diamond Recut & Yield Planner, Melee & Parcel, Dealer Inventory/Memo Workbench, Trade Credit, Brokerage & Trade Contract, AML/KYC Companion, Precious Metals, and Plating & Surface Treatment calculators. | 37 |
| **Appraiser** | Examination Workbench, Appraisal Companion, Jewelry History & Period Identification, Jewelry Design/Anatomy Atlases, Multi-Lab Report Comparator, Trade Disclosure Checker, and pricing/valuation tools. | 48 |
| **Collector / Student** | Mineralogy Encyclopedia, Gemstone Encyclopedia, Gem & Mineral Dictionary, Birthstones & Traditions, Knowledge Maps, Optical Phenomena, Crystal Systems, Periodic Table, Mohs Scale, and Offline Help Center. | 44 |

### Where to Set or Switch Your Role

1. **First-Launch Welcome Screen:** Choose an optional starting role during onboarding (or stay on **All Tools**).
2. **Discover Homepage Quick-Switch Chip:** Tap the **`Role: …`** pill directly above the Universal Search bar on Discover to switch roles instantaneously.
3. **Universal Tool Finder:** Switch roles live inside the search results header to compare prioritization in real time.
4. **App Settings:** Configure your persistent default under **Settings → Workspace Role**.

![Discover Hub with Workspace Role Picker](../illustrated/screenshots/v182-discover-role-picker.webp)
![Open Workspace Role Picker showing all 5 roles](../illustrated/screenshots/v182-role-picker-menu.webp)

### How Search Ranking & Guardrails Work (`v1.8.1`–`v1.8.2`)

- **Soft Prioritization, Never Filtering:** Every single tool remains unlocked and searchable regardless of your active role. Your **Recent** and **Pinned Tools** strips remain completely unchanged.
- **Role Boost (`+45`) with Relevance Floor (`>= 48`):** A matching tool receives the `+45` role boost **only** when its base text relevance score is at least `48` (title, alias, or strong keyword match). Weak description-only hits (`baseScore < 48`) are never elevated above exact title matches from other roles.
- **Balanced `"Other Categories"` Slicing:** When a broad query matches more than 16 tools, MineralAtlas reserves at least `max(4, limit / 3)` slots for the highest-scoring non-role matches beneath a subtle **`Other Categories`** divider so high-value tools outside your active role are never clipped off screen.

---

## 2. App-Wide Copy-to-Clipboard Rollout (`v1.8.0`–`v1.8.2`)

Every major calculation, colorimetry, optics, and trade workbench supports one-tap structured clipboard export with consistent confirmation feedback:

### Perceptual ColorLab (`Copy Summary` & `Copy Full Telemetry`)
- **Copy Summary:** Copies the concise gemstone color notation (`G 5/5 · Green`, viewing surround, optical summary) ready for appraisal notes or email drafts.
- **Copy Full Telemetry:** Copies full colorimetric coordinates (`CIE L*a*b* D65`, `OKLCH`, `Display P3`, `sRGB hex`, gamut status, RI critical angle `θc`, windowing/extinction percentages, and active CIEDE2000 `ΔE00` comparisons).

![Perceptual ColorLab with Copy Summary and Copy Full Telemetry](../illustrated/screenshots/v182-colorlab-telemetry-copy.webp)

### Precious Metals & Bench Calculators (`Copy Result`)
- Tap **`Copy Result`** beneath any calculated valuation, alloy dilution, casting charge, or carat weight estimate to copy a clean multi-line breakdown (inputs, formula basis, calculated values, and explicit assumptions/limitations) directly to the Android clipboard.

![Precious Metals Melt Value with Copy Result](../illustrated/screenshots/v182-precious-metals-copy.webp)

### Sensitive Compliance Exports (`EXTRA_IS_SENSITIVE`)
- Inside **AML / KYC Dealer Compliance Workbench**, tapping **`Copy Audit Snippet`** flags the clipboard payload with `ClipDescription.EXTRA_IS_SENSITIVE = true` on Android 13+ (`API 33+`), preventing Android's clipboard preview popup from displaying compliance reference codes on screen.
- Consistent one-tap Copy actions are also available across **Trade Credit**, **Brokerage & Trade Contract**, **Multi-Lab Report Comparator**, **Trade Disclosure Checker**, **Opal Laboratory**, **Diamond Grading**, **Colored Stone Clarity**, **Colored Stone Valuation**, **Optics Lab**, **Trade Color Terms**, **Mineral Encyclopedia (`Copy chemical formula`)**, and **Calibrated Size & Weight**.

---

## 3. Related Guides

- [All 11+ Professional Tutorials Index](README.md)
- [Track 10 — AML / KYC Dealer Compliance Workbench v2](10_aml_kyc_companion.md)
- [v1.8.2 Release Notes (Play Store Readiness, R8 & FileProvider Fix)](../RELEASE_1.8.2.md)
- [v1.8.1 Release Notes (Role Picker & Search Guardrails)](../RELEASE_1.8.1.md)
- [v1.8.0 Release Notes (Role Workspaces, Clipboard & AML/KYC v2)](../RELEASE_1.8.0.md)
