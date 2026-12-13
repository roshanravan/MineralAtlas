# MineralAtlas — Permanent Scientific Resource Library Index

This document defines the architecture, database schema, security rules, and shared CLI workflow for the **Permanent Scientific Resource Library Index**, designed for joint reuse by **OpenAI Codex** and **Google Antigravity** across all future MineralAtlas milestones (`v0.7.0` → `v1.0.0+`).

---

## 1. Authorized Read-Only Backup Roots & Preservation Policy

The project owner has authorized **strictly READ-ONLY** recursive access to two local backup directories:

| Source Root Name | Local Directory | Access Mode | Role |
| --- | --- | --- | --- |
| `GIA` | `D:\BACKUP\E-Books\GIA` | **READ-ONLY** | GIA coursebooks, *Gems & Gemology* archive (through 2025), Lab Manuals, Gem Property Charts, Pearls, Diamonds & Diamond Grading |
| `Gemology` | `D:\BACKUP\E-Books\Gemology` | **READ-ONLY** | CIBJO Blue Books, SSEF, Gübelin, Gem-A, LMHC, AGL, AGS, AGTA, AIGS, GRS, HRD, NCDIA, Mineral Data Publishing, Gemewizard, Appraisal & Reference Handbooks |
| `LocalStaging` | `D:\Development\MineralAtlas\.local\scientific-resources` | Read/Write index output | Local index SQLite DB, JSON/Markdown summaries, and cached incremental text extractions |

### Non-Negotiable Security & Licensing Safeguards
1. **Never modify, rename, move, reorganize, or delete** any file inside `D:\BACKUP\E-Books\GIA` or `D:\BACKUP\E-Books\Gemology`.
2. **Never access unrelated backup directories** outside the two explicitly authorized roots.
3. **Never commit or upload** `.local/scientific-resources/`, original PDFs/DOCs, cached extractions, or `scientific_library_index.sqlite` to GitHub, public repositories, or Standard Edition APKs.
4. All indexed publications default to `redistribution_status = 'restricted_private_reference'` unless explicitly cleared for public redistribution by the project owner.

---

## 2. Local Artifacts & Portable SQLite Schema

All generated index outputs reside under `D:\Development\MineralAtlas\.local\scientific-resources\` (gitignored):

- **`scientific_library_index.sqlite`** — Portable, platform-independent SQLite database with FTS4 full-text search and persistent resumable checkpoints.
- **`library_inventory_summary.json`** / **`library_inventory_summary.md`** — Machine- and human-readable inventory reports.
- **`extracted/<sha256_prefix>_<doc_id>.json`** — On-demand, SHA-256 cached text extractions created **only** for documents required by the active milestone.

### Schema Overview (`tools/science/index_scientific_library.py`)
- **`source_roots`** (`name`, `root_path`, `access_mode`, `last_scanned_utc`)
- **`categories`** (`id`, `name`, `display_order`) — Exact **24** multi-label scientific categories (`Mineralogy and crystallography`, `Gemology`, `Gemstone identification`, `Diamonds`, `Fancy color diamonds`, `Diamond grading`, `Diamond cutting and proportions`, `Natural and laboratory-grown diamonds`, `Colored gemstones`, `Pearls`, `Treatments and enhancements`, `Synthetic gemstones and simulants`, `Gemstone origins`, `Inclusions`, `Spectroscopy`, `Fluorescence`, `Optical properties and phenomena`, `Gemological instruments`, `Jewelry appraisal`, `Gemstone weight estimation`, `Calibrated sizes`, `Gemological terminology`, `Historical and antique jewelry`, `Scientific research publications`).
- **`documents`** — Stores `source_root`, `original_path`, `relative_path`, `filename`, `file_format`, `resource_kind` (`document`/`image`), `file_size`, `mtime_ns`, `sha256`, `duplicate_status` (`canonical`/`duplicate_exact`), `canonical_document_id`, `title`, `author`, `publisher_or_institution`, `publication_year`, `edition`, `keywords`, `page_count`, `text_layer_status` (`searchable_text`/`partial_text`/`image_only_needs_ocr`/`non_pdf`/`metadata_error`), `extraction_status`, `scientific_relevance`, `relevance_score`, `authority_tier`, `redistribution_status`, `core_target_match`, `notes`, `indexed_utc`.
- **`document_categories`** — Many-to-many join allowing each document to belong to multiple categories.
- **`checkpoints`** — Tracks resumable incremental scans (`run_id`, `stage`, `processed_count`, `total_count`, `status`, `notes`).
- **`extractions`** — SHA-256 keyed cache of extracted text files so repeated work is avoided across Codex and Antigravity sessions.
- **`documents_fts`** — FTS4 virtual search table across title, author, publisher, categories, keywords, filename, and relative path.

---

## 3. Shared CLI Workflow for Codex & Antigravity

Run from `D:\Development\MineralAtlas\tools\science`:

```powershell
# 1. Incremental rescan (skips unchanged files by path + size + mtime_ns; hashes in parallel, probes PDFs safely)
python index_scientific_library.py index --workers 8

# 2. Query canonical documents by category or FTS keyword without loading full PDFs into AI context
python index_scientific_library.py query --category "Pearls" --limit 25
python index_scientific_library.py query --search "CIBJO OR Nacre" --limit 20

# 3. Extract a single authoritative document on demand (cached by SHA-256; OCR only if text_layer_status == image_only_needs_ocr)
python index_scientific_library.py extract --doc-id 12470 --milestone v0.7.1

# 4. Regenerate local JSON + Markdown inventory summaries
python index_scientific_library.py summary
```

---

## 4. Baseline Inventory Snapshot (2026-12-06)

- **Total indexed files:** `32,307` (`57.20 GB`) across `Gemology` (`25,138`), `GIA` (`7,163`), and `LocalStaging` (`6`) — **`0` indexing errors**.
- **Canonical unique files (by SHA-256):** `29,704` (`18,128` documents + `11,576` images).
- **Exact SHA-256 duplicates detected:** `2,603` (`3.53 GB`), preserved untouched in read-only roots and linked to canonical records (`GIA > Gemology > LocalStaging` preference).
- **PDF text-layer profile:** `16,979` searchable text, `196` partial text, `1,691` image-only (OCR deferred until specifically needed), `670` non-PDF documents, `125` unreadable/protected PDFs, `8` empty PDFs.
- **Immediate Priority 6 Core Sources:** **6 / 6 FOUND** and SHA-256 verified against `.local/scientific-resources/`, plus **13 additional landmark 2009–2025 peer-reviewed sources** (Breeding & Shigley 2009, van der Bogert et al. 2009, Gaillou et al. 2010, Breeding et al. 2018 Green, Eaton-Magaña et al. 2018 Blue/Gray/Violet, 2018 Pink/Purple/Red/Brown, 2019 Fancy White/Black, Spring 2025 Winston Red, CIBJO Pearl Blue Book 2020, CIBJO Pearl Classification Guide 2021, GIA 7 Pearl Value Factors 2021, GIA Summer 2025 Nacre Update, and SSEF Krzemnicki et al. 2017 X-Ray Phase-Contrast/Darkfield Imaging) incrementally extracted and integrated into `diamonds.sqlite` (`v0.7.0`) and `pearls.sqlite` (`v0.7.1`).
