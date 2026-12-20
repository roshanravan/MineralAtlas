# Track 1 Tutorial: Trade Disclosure & Misnomer Checker

- **Feature ID:** `lab.trade_disclosure`
- **Access Paths:** **Gemology → Trade Disclosure & Misnomer Checker**, **Jewelry → Professional Jewelry Examination → Trade Disclosure & Misnomer Checker**, **Tools → Specialized laboratories**, or live inside **Professional Examination Workbench**.
- **Scope:** Advisory disclosure review grounded in the **U.S. FTC Guides for the Jewelry, Precious Metals, and Pewter Industries (16 CFR Part 23)**, covering rules `T1–T4` (treatments), `G1–G4` (gemstones & composites), `P1–P2` (pearls), `M1–M3` (precious metals & coatings), and `R1–R2` (synthetics/imitations), plus 13 classic gemstone misnomer cautions and **C08 treatment-vs-description contradiction detection**.

> **Important Scope Notice:** This module is an offline **advisory disclosure aid** for U.S. FTC 16 CFR Part 23 wording hygiene. It is **not legal advice**, does not cover non-U.S. national hallmarking/consumer statutes automatically, and never replaces review by qualified legal counsel.

---

## 1. Core Capabilities

1. **Draft Description Audit:** Paste any catalog listing, invoice line, memo description, or appraisal summary to flag misnomers (e.g., *"Smoky Topaz"*, *"Majorca Pearl"*, *"Brazilian Emerald"*, *"Herkimer Diamond"*, *"Created"* without unqualified clarity, *"Vermeil"* thickness/base-metal requirements, and *"Hollow"* construction cautions).
2. **C08 Treatment Contradiction Guard:** Cross-checks structured treatment records (e.g., `Clarity Enhanced / Lead-Glass Filled`, `Beryllium Diffused`, `Irradiated`, `Dyed`, `Resin Impregnated`) against descriptive prose. If a listing states *"untreated"*, *"unheated"*, or *"natural untreated"* while an active treatment is recorded on the item, `C08` raises a **Critical Contradiction** warning.
3. **Structured Rule Citations:** Every advisory card lists the exact 16 CFR Part 23 section (such as §23.24 for gemstone treatments, §23.22–23.23 for synthetic/imitation stones, §23.4–23.8 for gold/silver/vermeil/platinum) and suggests neutral, compliant phrasing.

---


## Verified Android Runtime Screenshot (v1.5.0 Build 57 · API 36 · Offline)

![Trade Disclosure & Misnomer Checker running offline on Android API 36 (Build 57 Full Edition) showing FTC 16 CFR Part 23 misnomer and disclosure alerts](../illustrated/screenshots/v150-01-trade-disclosure.webp)

*Trade Disclosure & Misnomer Checker running offline on Android API 36 (Build 57 Full Edition) showing FTC 16 CFR Part 23 misnomer and disclosure alerts*

## 2. Step-by-Step Worked Example (Fictional Trade Scenario)

**Scenario (Fictional):** *Northstar Estate Jewelers* prepares an invoice draft for a newly purchased estate ring containing a 2.85 ct fissure-filled ruby set in gold-plated sterling silver. The draft text reads:
> `"Antique-style 18K Vermeil Ring with 2.85 ct Unheated Pigeon Blood Ruby and 0.40 ct Herkimer Diamonds"`

The gemologist's examination record logs:
- Center stone: `Ruby`, observed treatment: `Lead-Glass / Glass-Filled (Fissure Filled)`.
- Side stones: `Double-terminated colorless Quartz`.
- Mounting: `Sterling Silver (925)` with `1.5 µm 18K gold electroplate`.

### Walkthrough in MineralAtlas
1. Open **Trade Disclosure & Misnomer Checker** (or tap **Check Disclosure** inside the **Examination Workbench** dossier).
2. Enter the draft description text and select the logged structured attributes:
   - Material: `Ruby` + Treatment: `Lead-Glass Filled`
   - Mounting claim: `Vermeil` + Measured plating thickness: `1.5 µm`
3. Tap **Run Advisory Check**.

### Expected Advisory Output
| Finding | Severity | Rule / Check | Explanation & Suggested Correction |
| :--- | :--- | :--- | :--- |
| **"Unheated" contradicts recorded Lead-Glass Filling** | **Critical** | `C08` + `T1 / 16 CFR §23.24` | Composite / glass-filled ruby requires heat during manufacture and is non-permanent / requires special care. Remove *"Unheated"* and disclose *"Lead-Glass Filled Ruby (composite; requires special care — avoid ultrasonic/acid)"*. |
| **"Herkimer Diamond" misnomer** | **High** | Misnomer Catalog + `G2 / §23.25` | *"Herkimer Diamond"* is doubly terminated quartz, not diamond. Disclose as *"Colorless Quartz (Herkimer-type)"*. |
| **"Vermeil" below 2.5 µm minimum** | **High** | `M2 / 16 CFR §23.5` | Under FTC §23.5, *Vermeil* requires a sterling silver base plated with ≥ 10K gold at **≥ 2.5 microns (100 millionths of an inch)**. At `1.5 µm`, describe as *"18K Gold-Plated Sterling Silver"*. |
| **Trade color term ("Pigeon Blood")** | **Advisory** | Trade Nomenclature Cross-Link | Verify lab report criteria in **Gemstone Trade Color Terminology**; do not imply unverified lab-grade status on a glass-filled composite. |

---

## 3. Operational Best Practices

- Run the checker **before** generating any client-facing PDF/text export in **Examination Workbench** (`C04`/`C06` Reviewed Export Gate).
- Keep the **Observed / Measured / Estimated / Reported** fact basis clean so unverified seller statements (e.g., *"reported unheated by consignor"*) are never accidentally merged into observed findings.
