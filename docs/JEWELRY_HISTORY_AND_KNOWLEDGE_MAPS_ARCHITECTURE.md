# MineralAtlas — Jewelry History Atlas, Period ID Assistant, Knowledge Map Explorer & Trade Color Terms Architecture (`v0.7.3` – `v0.7.5`)

**Status:** Approved Architectural Blueprint (Planning only — **do not implement** until authorized after `v0.7.1`–`v0.7.2`)
**Design Principles:** 100% offline-first, KMP-ready pure Kotlin domain engines, portable SQLite schemas with FTS4 search, zero fabricated historical/scientific facts, strict authorship & redistribution separation, unobtrusive contextual `ⓘ` provenance dialogs, and strict preservation of the 5 bottom navigation tabs (**Discover**, **Explore**, **Identify**, **Gemology**, **Tools**).

---

## 1. Jewelry History Atlas Architecture (`v0.7.3`)

### 1.1 Scope & Non-Western Framework
Grounded in Farshid Roshanravan's original **`jewelry-history-timeline`** (`39` documented eras/traditions + Cuts & Settings evolution + Revival Movements) and verified supplementary museum/historical sources, the Atlas models **Western chronological periods**, **Artistic movements**, **Revival movements**, and **Parallel Global Traditions** as first-class records — explicitly separating **political/dynastic periods** (e.g., Georgian, Victorian, Edwardian, Qing, Edo, Qajar, Mughal, Ottoman) from **artistic movements** (e.g., Rococo, Neoclassical, Arts & Crafts, Art Nouveau, Art Deco, Modernist) and preserving overlapping date spans and regional variations.

- **Western Periods & Movements (28+ documented):** Prehistoric & Bronze/Iron Age, Mesopotamia & Levant, Ancient Egypt, Minoan & Mycenaean, Ancient Greek, Etruscan, Roman, Byzantine, Medieval Europe, Renaissance, Baroque, Rococo, Neoclassical, Georgian, Victorian Romantic (Early), Victorian Grand (High), Victorian Aesthetic (Late), Archaeological Revival, Gothic Revival, Egyptian Revival, Renaissance Revival, Arts & Crafts, Art Nouveau, Belle Époque, Edwardian, Art Deco, Retro / WWII, Mid-Century Modern, Studio / Modernist & Scandinavian, Space-Age / Pop / Bohemian, Postmodern, Contemporary.
- **Parallel Global Traditions (11+ documented):** Persia / Iran (Achaemenid, Sasanian, Safavid, Qajar), South Asia / Indian & Mughal (*Kundan*, *Meenakari*, *Polki*), Early & Classical Islamic, Ottoman Empire, Imperial China (Han–Qing jade, kingfisher *tian-tsui*, filigree), Japan (Edo–Meiji–Taishō *kanzashi*, *netsuke*, *shakudō*/*mokume-gane*), Korea (Joseon), Pre-Columbian Americas, Africa, Russian Imperial, Iberian & Colonial, Native American Southwest.
- **Integrated Thematic & Cross-Linked Modules:**
  - **Mourning & Sentimental Jewelry** thematic track (`Hairwork`, `Whitby Jet`, `Gutta-percha`, `Black Enamel`, `Acrostic Rings`, `Lover's Eye`, `Memento Mori`).
  - **Historical Diamond Cut Evolution** cross-linked directly to MineralAtlas's existing `CutLibrary` (`164` Antique & Historic vector drawings across `20` styles: Point/Table concept → Rose → Mazarin → Peruzzi → Old Mine → Old European → Transitional → Modern Brilliant & Art Deco step cuts).
  - **Important Houses & Designers** linked profiles (Castellani, Giuliano, Tiffany & Co., Lalique, Fabergé, Cartier, Van Cleef & Arpels, Boucheron, Chaumet, Belperron, Boivin, David Webb, Schlumberger — factual summaries only, zero trademark logo copying).

### 1.2 Portable SQLite Schema (`jewelry_history.sqlite`)

| Table | Purpose & Key Columns |
| --- | --- |
| `sources` | `id`, `title`, `author`, `publisher`, `year`, `source_tier` (`owner_original`, `public_domain_classic`, `museum_open_access`, `peer_reviewed`, `trade_standard`), `license_status`, `notes` |
| `periods` | `id`, `slug`, `name`, `taxonomy_type` (`political_era`, `artistic_movement`, `revival_style`, `global_tradition`), `region_group`, `subregion`, `start_year` (signed int, negative for BCE), `end_year`, `date_display`, `summary`, `historical_influences`, `design_characteristics`, `hallmarking_notes`, `authentication_notes`, `reproductions_alterations`, `is_mourning_relevant`, `source_ids_json` |
| `period_relations` | `from_period_id`, `to_period_id`, `relation_type` (`overlaps`, `influences`, `revives`, `subperiod_of`, `parallel_to`), `explanation` |
| `period_traits` | Normalized multi-value attributes for filtering & Period ID matching: `period_id`, `trait_category` (`metal_alloy`, `gemstone`, `diamond_cut`, `gemstone_cut`, `setting`, `manufacturing`, `enameling`, `decorative_technique`, `motif`, `jewelry_form`, `clasp_finding`), `trait_value`, `typicality` (`signature`, `common`, `occasional`, `anachronistic`), `notes`, `canonical_link_type`, `canonical_link_id` |
| `makers_houses` | `id`, `name`, `active_start_year`, `active_end_year`, `country`, `period_ids_json`, `signature_techniques`, `historical_summary`, `hallmark_notes`, `source_id` |
| `historical_examples` | `id`, `period_id`, `title`, `date_approx`, `institution_or_collection`, `materials_summary`, `image_asset_path` *(nullable)*, `image_license` (`CC0`, `PD_PRE_1930`, `ORIGINAL_VECTOR`, `NONE`), `attribution_line`, `source_id` |
| `history_fts` (`FTS4`) | Full-text index across `periods`, `period_traits`, `makers_houses`, and `historical_examples` (auto-indexed by Universal Tool Finder) |

### 1.3 Interactive Features & Entry Points
- **Entry Points:** Surfaced in **Discover** (*Jewelry History Atlas* card) and **Gemology** (*Historical & Cultural References* section) + **Universal Tool Finder** (no 6th bottom tab).
- **Interactive Views:**
  1. **Interactive Chronological Timeline** (zoomable horizontal/vertical band view showing overlapping Western + Global tracks side by side).
  2. **Period Profile & Visual Browser** with filters for Region/Culture, Date Range, Metal/Gemstone, Diamond/Gem Cut, Motif, Construction/Setting, and Mourning/Sentimental track.
  3. **Side-by-Side Period Comparison** (e.g., *Georgian vs. Victorian Romantic*, *Edwardian vs. Art Deco*, *Victorian Archaeological Revival vs. Ancient Etruscan*, *Mughal vs. Qajar Persian*).
  4. **Cross-Links:** Direct deep links from period profiles into **Diamond Shapes & Cuts**, **Gem Property Atlas**, **Dictionary**, **Precious Metals/Hallmarks**, and **Period Identification Assistant**.

---

## 2. Jewelry Period Identification Assistant Architecture (`v0.7.4`)

### 2.1 Scientific & Historical Guardrails (No Invented Probabilities)
- **Zero fabricated percentage scores:** Mirrors MineralAtlas's transparent evidence-classification architecture (`Strong alignment`, `Consistent / Partial alignment`, `Revival or Alteration candidate`, `Conflicting indicators`, `Insufficient evidence`) rather than invented `"87% Art Deco"` percentages.
- **Composite / Multi-Period Assembly Support:** Explicitly allows users to tag observations by component (`Mounting / Chassis`, `Center Stone / Cut`, `Side Stones`, `Clasp / Pin Stem / Findings`, `Repair / Modification`) so a Georgian rose-cut diamond reset in an Edwardian platinum mounting or a Victorian brooch retrofitted with a modern safety clasp is explained clearly instead of misclassified!
- **Explicit Disclaimers:** Never claims definitive authentication, maker attribution, provenance, or exact production date from visual observations alone.

### 2.2 Pure Kotlin Matching Engine (`JewelryPeriodEngine.kt` — KMP-Ready)

```kotlin
data class JewelryObservation(
    val component: JewelryComponent = JewelryComponent.OVERALL, // OVERALL, MOUNTING, STONES, FINDINGS, REPAIR
    val metalsAndAlloys: Set<String> = emptySet(),              // e.g. "Platinum", "Silver-topped gold", "18K Rose Gold"
    val hallmarksText: String = "",
    val makersMarkObserved: Boolean? = null,
    val gemstones: Set<String> = emptySet(),
    val diamondCuts: Set<String> = emptySet(),                  // Canonical IDs shared with CutLibrary
    val gemstoneCuts: Set<String> = emptySet(),
    val settings: Set<String> = emptySet(),                     // e.g. "Closed-back foil", "Millegrain", "Calibré channel"
    val manufacturing: Set<String> = emptySet(),                // e.g. "Hand-forged", "Die-struck", "Lost-wax cast"
    val enameling: Set<String> = emptySet(),                    // e.g. "Plique-à-jour", "Guilloché", "Champlevé"
    val decorativeTechniques: Set<String> = emptySet(),
    val motifs: Set<String> = emptySet(),
    val claspsAndFindings: Set<String> = emptySet(),            // e.g. "C-clasp", "Trombone clasp", "Modern roll-over safety"
    val repairOrAlterationSigns: Set<String> = emptySet(),      // e.g. "Lead solder", "Re-tipped prongs", "Replacement stones"
    val provenanceNotes: String = ""
)

data class PeriodMatchEvaluation(
    val periodId: String,
    val alignmentTier: AlignmentTier,                           // STRONG, CONSISTENT, POSSIBLE_REVIVAL_OR_ALTERATION, CONFLICTING
    val supportingObservations: List<EvidenceItem>,
    val conflictingObservations: List<EvidenceItem>,            // e.g. "Platinum alloy predates 1890s → conflicts with Georgian"
    val missingKeyEvidence: List<String>,                       // e.g. "Clasp/pin hinge & hallmark inspection not recorded"
    val historicalOverlaps: List<String>,                       // e.g. "Overlaps Belle Époque (1890–1914) & Edwardian (1901–1910)"
    val possibleRevivalStyles: List<String>,                    // e.g. "Consider Victorian Archaeological Revival vs. Ancient original"
    val potentialLaterAlterations: List<String>,                // e.g. "Modern safety catch on 19th-c. frame suggests later conversion"
    val recommendedNextChecks: List<String>                     // Actionable bench/lab follow-up checks
)
```

---

## 3. Interactive Knowledge Map Explorer Architecture (`v0.7.4`)

### 3.1 Ingestion of Owner's Original Mind Maps (`tools/science/build_knowledge_maps_db.py`)
Converts Farshid Roshanravan's **12 verified Mermaid diagrams** (`11` `mindmap` trees + `1` `gantt` timeline, `749` total nodes) — plus any future Mermaid/OPML/JSON educational maps — into a structured, offline, searchable knowledge graph (**never** static screenshots).

- **CommonMark + Mermaid Parser:**
  - Parses indentation-based `mindmap` hierarchies (preserving root shapes `((...))`, `[...]`, `(...)`, branch order, indentation depth `1..N`, explanatory notes extracted from matching `README.md` `<details>`/headings, authorship, and GitHub publication URL).
  - Handles both closed ` ``` ` fences and EOF-implied closures cleanly without modifying the owner's original repositories.
  - Parses `gantt` timelines (`diamond-grading-shift`) into structured chronological section/milestone nodes.
- **Canonical Cross-Linking (Zero Scientific Duplication):**
  - Mind map nodes carry optional `canonical_target_type` + `canonical_target_id` pointers into existing MineralAtlas modules (e.g., `Old Mine Cut` → `CutLibrary("Old Mine")`; `Pigeon's Blood Ruby` → `TradeColorTerm("pigeon_blood")`; `Oil vs. Resin` → `Dictionary("fracture filling")`; `Victorian Romantic` → `JewelryPeriod("victorian_romantic")`; `Lab-Grown Screening` → `FancyDiamondLab` / `DiamondScreening`).

### 3.2 Portable SQLite Schema (`knowledge_maps.sqlite`)

| Table | Purpose & Key Columns |
| --- | --- |
| `knowledge_maps` | `id`, `slug`, `title`, `author` (`Farshid Roshanravan`), `publication_repo`, `publication_url`, `diagram_type` (`mindmap`, `timeline_gantt`, `concept_graph`), `category`, `license_note`, `summary`, `node_count`, `max_depth` |
| `map_nodes` | `id`, `map_id`, `parent_node_id`, `depth`, `sibling_order`, `label`, `node_shape`, `note_markdown`, `date_range_label`, `canonical_link_type`, `canonical_link_id` |
| `map_edges` | Explicit cross-branch & cross-map links: `id`, `from_node_id`, `to_node_id`, `relation_label` |
| `map_fts` (`FTS4`) | Full-text index of all `749+` node labels and notes, wired directly into **Universal Tool Finder** |

### 3.3 Interactive Dual-Mode Compose UI (`KnowledgeMapScreen.kt`)
1. **Interactive Visual Graph Mode:** Native Compose `Canvas` radial/tree mind-map renderer supporting **pinch-to-zoom (`0.5×–3.0×`)**, **2D panning**, **tap to expand/collapse branches**, **tap node to open Detail Sheet** (showing original explanatory notes, authorship/publication reference via `ⓘ`, related nodes, bookmark toggle, and direct **"Open in MineralAtlas"** canonical tool links), plus Light/Dark/AMOLED high-contrast palettes.
2. **Structured Tree & Outline Mode:** Accessible collapsible outline view optimized for small phones, font scaling, rapid reading, and in-map keyword filtering.
3. **Offline Bookmarks:** Saved in `SharedPreferences` (`mineralatlas_knowledge_maps`) per `(map_id, node_id)`.

---

## 4. Gemstone Trade Color Terminology Atlas Architecture (`v0.7.5`)

Grounded in Farshid Roshanravan's **`Gemstone-Color-Terms`** publication & mind map, supplemented by verified factual criteria from **SSEF** (`2017`), **Gübelin** (`2015`), **GRS** (`2015`), **GIA**, **AGL**, **LMHC** (`2004–2025`), and **CIBJO**:

### 4.1 Core Terms & Structured Schema (`trade_color_terms.sqlite`)
Covers **Pigeon's Blood (Ruby)**, **Royal Blue (Sapphire)**, **Cornflower Blue (Sapphire)**, **Kashmir Blue (Sapphire)**, **Padparadscha (Sapphire)**, **Paraíba (Cuprian Tourmaline)**, **Mandarin (Spessartine Garnet)**, **Santa Maria (Aquamarine)**, **Jedi (Spinel)**, **Tsavorite (Grossular Garnet)**, **Imperial (Jadeite & Topaz)**, **Neon / Electric (Paraíba & Spinel)**, **Peacock (Tahitian Pearl — cross-linked directly to Pearl Lab)**, and **Canary / Argyle Champagne (cross-linked directly to Fancy Color Diamond Lab)**.

Each record explicitly separates **8 required dimensions**:
1. `commercial_usage` (how the trade uses the term and market positioning)
2. `scientific_description` (chromophores, hue/tone/saturation boundaries, fluorescence/optical behavior)
3. `historical_usage` (etymology and traditional geographic/cultural roots)
4. `laboratory_criteria_json` (side-by-side matrix comparing **GIA**, **SSEF**, **Gübelin**, **GRS**, **AGL**, **LMHC**, and **CIBJO** — highlighting where labs harmonize vs. diverge)
5. `geographic_associations` (traditional regions associated with the appearance)
6. `origin_implications_and_limitations` (**explicit guardrail:** color appearance alone NEVER proves geographic origin)
7. `treatment_considerations` (e.g., whether heat treatment disqualifies `Pigeon's Blood` or `Royal Blue` at SSEF/Gübelin vs. other labs; beryllium diffusion vs. natural `Padparadscha`)
8. `canonical_links` (links into **Hue, Tone & Saturation Reference**, **Fancy Color Diamond Lab**, **Pearl Lab**, **Gem Property Atlas**, and **Dictionary**).

- **Non-Negotiable Scientific Guardrails:**
  - **NEVER** assign a trade color term from RGB, HSV, or HSL values or screen swatches.
  - **NEVER** imply geographic origin merely from a color description.
