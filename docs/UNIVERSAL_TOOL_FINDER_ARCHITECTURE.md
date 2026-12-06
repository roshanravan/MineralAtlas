# MineralAtlas — Universal Tool Finder Architecture (`v0.7.2` Priority)

**Status:** Approved Architectural Blueprint for `v0.7.2` (Planning only — **do not implement** until `v0.7.1` physical-device testing and owner authorization for `v0.7.2`)
**Core Principle:** Expand and replace the ad-hoc `FoundationSearch` (`FoundationScreens.kt`) with **one shared, offline-first, KMP-ready Universal Tool Finder & Feature Registry** accessible consistently from **Discover**, **Gemology**, and **Tools** — zero duplicate search engines, zero network calls, zero cloud AI, and zero fake links to unimplemented modules.

---

## 1. Architectural Overview & KMP Modular Boundary

```mermaid
flowchart TD
    UI["UniversalSearchOverlay / Screen<br/>(Consistent access from Discover, Gemology & Tools)"] --> Engine["UniversalSearchEngine.kt<br/>(Pure Kotlin · Zero Android imports · KMP-ready)"]
    Engine --> Reg["FeatureRegistry.kt<br/>(Declarative catalog of all implemented tools, labs & subtools)"]
    Engine --> Intent["OfflineIntentMatcher<br/>(Natural-language patterns, units, dimensions, synonyms, typos)"]
    Engine --> Providers["Entity Search Providers (Read-Only Offline Adapters)"]
    Providers --> P1["ScienceRepository (4,144 Minerals + FTS4)"]
    Providers --> P2["DictionaryStore (5,445+ Terms + FTS4)"]
    Providers --> P3["FancyDiamondStore (27 Hues, 22 Icons, Types, Defects)"]
    Providers --> P4["PearlStore (15 Species, 13 Shapes, 7 Factors, Strand/Weight)"]
    Providers --> P5["CutLibrary & CalibratedCatalog (2,297 Cuts, 38 Calibrated Gems)"]
    Providers --> P6["Future Providers (v0.7.3+ Jewelry Periods, Knowledge Maps, Trade Colors, Publications)"]
    Engine --> Usage["SearchUsageStore (SharedPreferences)<br/>Recent searches, clear history, tool launch frequency, pins"]
```

- **Pure Kotlin Core (`FeatureRegistry.kt`, `UniversalSearchEngine.kt`):** Zero `android.*` or `androidx.*` imports; ready for direct reuse in future KMP `commonMain` (post-`v1.0.0`).
- **Android Platform Adapter (`UniversalSearchStore.kt`):** Connects offline SQLite FTS4 providers and persists `recent_searches` (with one-tap clear) and local `tool_usage_counts` (for **Frequently Used Tools**) in `SharedPreferences` (`mineralatlas_universal_search`), strictly offline with zero telemetry.
- **Unified Navigation Contract (`UniversalDestination`):** Replaces the flat `(Toolkit, String)` callback with a typed sealed route supporting direct tool & subtool deep-linking plus optional pre-filled query/parameter payloads.

---

## 2. Centralized, Extensible `FeatureRegistry` Data Model

Every implemented MineralAtlas tool, laboratory, subtool, and reference registers declaratively in one canonical registry. Newly added modules in `v0.7.3+` automatically appear in Universal Search simply by registering a `RegisteredFeature` entry.

```kotlin
enum class FeatureCategory {
    LABORATORY,
    CALCULATOR,
    IDENTIFICATION,
    REFERENCE_ATLAS,
    DICTIONARY_TERMINOLOGY,
    JEWELRY_HISTORY,     // Active in v0.7.3+
    KNOWLEDGE_MAPS,      // Active in v0.7.4+
    PUBLICATIONS
}

enum class EditionAvailability {
    ALL_EDITIONS,        // Available in both Standard & Private Scientific Editions
    PRIVATE_ENRICHED,    // Works in Standard (public core), enriched in Private Edition
    PRIVATE_ONLY         // Hidden or clearly marked unavailable in Standard Edition
}

sealed interface UniversalDestination {
    data class Tool(val toolkit: Toolkit, val subtoolId: String? = null, val prefillQuery: String? = null) : UniversalDestination
    data class IdentifyModeTarget(val mode: String, val prefillColor: String? = null) : UniversalDestination
    data object GemPropertyAtlas : UniversalDestination
    data class MineralProfile(val mineralId: Long) : UniversalDestination
    data class DictionaryEntry(val entryId: String) : UniversalDestination
    data class FoundationRef(val refId: String) : UniversalDestination
    data class Publication(val publicationId: String) : UniversalDestination
    // Extended in v0.7.3+ for JewelryPeriod(id), KnowledgeMapNode(mapId, nodeId), TradeColorTerm(id)
}

data class RegisteredFeature(
    val id: String,                            // Stable ID, e.g. "pearl_lab.strand_calculator"
    val displayName: String,                   // e.g. "Pearl Strand Calculator"
    val alternativeNames: List<String>,        // e.g. ["Necklace Pearl Counter", "Graduated Strand Estimator"]
    val description: String,
    val keywords: List<String>,                // e.g. ["strand", "necklace", "choker", "princess", "graduated", "knotted"]
    val synonyms: List<String>,                // e.g. ["how many pearls", "pearl count", "strand length"]
    val abbreviations: List<String>,           // e.g. ["mm", "in", "momme"]
    val professionalTerms: List<String>,       // e.g. ["CIBJO 4.1.6", "drape", "clasp allowance", "opera", "matinee"]
    val category: FeatureCategory,
    val destination: UniversalDestination,
    val parentFeatureId: String? = null,       // Links subtools to parent lab (e.g. "pearl_lab")
    val relatedFeatureIds: List<String>,       // e.g. ["pearl_lab.weight_estimator", "tool.calibrated_size"]
    val editionAvailability: EditionAvailability,
    val isImplemented: Boolean = true          // Guardrail: ONLY implemented features are indexed & shown
)
```

### 2.1 Honest Availability Guardrail
- **Never display unavailable tools as operational.** Every feature in `FeatureRegistry` must be implemented and reachable in the current build (`isImplemented == true` and compatible with the running build's edition).
- For queries referencing upcoming roadmap concepts before their milestone ships (for example, `"What does 750 mean"` or `"Jewelry from the 1920s"` in `v0.7.2`), Universal Search resolves to **actually implemented** relevant resources (such as matching **Dictionary** entries, **Diamond Shapes & Cuts** historical styles, or **Creator Publications** like *The Enduring Allure* / *Trade Color Terms*) — never a broken route or placeholder screen! Once `v0.7.3`–`v0.8.3` ship, registering `JewelryHistoryAtlas`, `TradeColorTerms`, and `HallmarkLab` immediately elevates those exact intents to direct module destinations with zero search-engine rewrites.

---

## 3. Offline Natural-Language Intent & Relevance Ranking Engine

### 3.1 Query Normalization & Intent Pattern Rules (100% Offline)
Before scoring, queries are normalized (lowercase, unicode/diacritic folding `Paraíba → paraiba`, `×/by/x` normalized, punctuation stripped, stop-words trimmed for keyword matching while preserved for phrase patterns).

| Example User Query | Extracted Offline Intent / Signals | Direct Resolved Destination | Milestone Available |
| --- | --- | --- | --- |
| `"Calculate sapphire weight"` | `action=calculate` + `metric=weight` + `gem=sapphire` | **Gemstone Weight Estimator** (`Toolkit.Carats`, prefill `Sapphire`) | `v0.7.2` |
| `"How many pearls in a necklace"` | `entity=pearl` + `count/necklace/strand` | **Pearl Laboratory → Strand Calculator** (`Toolkit.PearlLab`, subtool `weight_strand`) | `v0.7.2` |
| `"Convert ring size"` | `ring` + `size` / `convert` | **Ring Size Converter** (`Toolkit.RingSize`) | `v0.7.2` |
| `"Identify a blue stone"` | `action=identify` + `color=blue` | **Identification (Gemology Mode)** (prefill Visual color `Blue`) | `v0.7.2` |
| `"Fancy Vivid Pink"` | `GIA fancy grade + hue` | **Fancy Color Diamond Laboratory** (`Toolkit.FancyDiamondLab`, prefill `Fancy Vivid Pink`) | `v0.7.2` |
| `"Old Mine"` / `"OMC"` | `historical diamond cut alias` | **Diamond Shapes & Cuts** (`Toolkit.CutLibrary`, prefill `Old Mine`) | `v0.7.2` |
| `"Calculate density"` / `"SG"` | `density` / `specific gravity` / `hydrostatic` | **Specific Gravity Calculator** (`Toolkit.Gravity`) | `v0.7.2` |
| `"8x6 oval sapphire"` | `dimension pattern \d+x\d+` + `shape` + `gem` | **Calibrated Size & Weight** (`Toolkit.Calibrated`, prefill `8x6 oval sapphire`) | `v0.7.2` |
| `"Jewelry from the 1920s"` | `decade=1920s` + `jewelry` | **Jewelry History Atlas → Art Deco** *(in `v0.7.2`: surfaces matching Cuts/Creator Timeline reference; direct Atlas in `v0.7.3`)* | `v0.7.3` |
| `"What does 750 mean"` | `fineness code 750` + `meaning` | **Precious Metal & Hallmark Lab → 750 (18K Gold)** *(in `v0.7.2`: Dictionary/Units fallback; direct Hallmark Atlas in `v0.8.3`)* | `v0.8.3` |
| `"Pigeon blood"` | `trade color term` | **Gemstone Trade Color Terminology Atlas → Pigeon's Blood Ruby** *(in `v0.7.2`: Dictionary & ColorLab; direct Atlas in `v0.7.5`)* | `v0.7.5` |

### 3.2 Deterministic Multi-Tier Relevance Scoring & Typo Tolerance
Results are ranked transparently using additive weighted tiers (no black-box ML):
1. **Exact Feature Name / Abbreviation Match (`+100`):** e.g., `"SG"`, `"RI"`, `"Pearl Lab"`, `"Ring Size"`.
2. **High-Confidence Structured Intent Pattern Match (`+90`):** Regex & token-pair detectors (`\d+(\.\d+)?\s*[x×by]\s*\d+` → Calibrated Size & Weight; `(how many|count).*pearl.*(strand|necklace)` → Pearl Strand Calculator; `(calculate|estimate|find).*weight` → Weight Estimator; `identify.*(stone|gem|mineral)` → Identify).
3. **Exact Entity Match (`+80`):** Exact mineral name, exact dictionary headword, exact GIA hue, exact notable diamond, exact mollusk species, or exact historical cut style.
4. **Prefix & Synonym / Professional Terminology Match (`+60`):** Matches across `alternativeNames`, `synonyms`, `professionalTerms`, and `keywords`.
5. **Typo-Tolerant Fuzzy Match (`+40`):** Bounded Damerau-Levenshtein edit distance (`≤ 1` for tokens length `4–6`, `≤ 2` for tokens length `≥ 7`, e.g. `"saphire"`, `"birefringance"`, `"tahitain"`, `"calibratd"`, `"marquize"`) computed over the compact in-memory `FeatureRegistry` vocabulary (`< 2 ms` on-device) + existing Dictionary spelling tolerance.
6. **SQLite FTS4 Content Match (`+25`):** Fast bounded FTS4 queries across `science.sqlite`, `dictionary`, `diamonds.sqlite`, `pearls.sqlite`, and future `jewelry_history.sqlite` / `knowledge_maps.sqlite`.
7. **Personal Frequency Boost (`+0` to `+8`, capped):** Mild tie-breaker for frequently used or pinned tools without ever overriding an exact scientific match.

---

## 4. Unified Search Interface (Discover, Gemology & Tools)

- **Consistent Entry Points:** Place a compact, uniform **"Search tools, gems, periods & terms..."** trigger bar / top-bar search icon across **Discover**, **Gemology**, and **Tools**, all opening the exact same shared `UniversalSearchScreen` (preserving the 5 bottom navigation tabs — no 6th tab).
- **Zero-Query Landing State (No Typing Required):**
  1. **Pinned Tools** (synced live with existing independent Pinned Tools store).
  2. **Frequently Used Tools** (top 5 locally tracked tools, shown once usage exists).
  3. **Recent Searches** (up to 10 recent queries with one-tap replay + **"Clear history"** button).
  4. **Quick Search Suggestions** (clickable real-world intent chips like `"8x6 oval sapphire"`, `"How many pearls in a necklace"`, `"Old Mine"`, `"Fancy Vivid Pink"`, `"Calculate density"`).
- **Active-Query Results View:**
  - Horizontal **Category Filter chips** (`All`, `Tools & Labs`, `Minerals & Gems`, `Dictionary`, `Cuts & Diamonds`, `Pearls`, and `History` / `Maps` / `Publications` as implemented).
  - Clear **Result-Type badges** (`Calculator`, `Lab Subtool`, `Mineral`, `Dictionary`, `Diamond Cut`, `Pearl Species`, `History Period`, `Knowledge Map`).
  - Direct navigation into the target tool or exact subtool tab, plus compact **"Related tools"** chips underneath top tool hits (e.g., searching `"Sapphire weight"` surfaces **Gemstone Weight Estimator** with related chips for **Reverse Weight** and **Calibrated Size & Weight**).
