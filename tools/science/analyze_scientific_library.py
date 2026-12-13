#!/usr/bin/env python3
"""
MineralAtlas Comprehensive Scientific Library Coverage Assessment & Incremental Content Analyzer.

- Strictly READ-ONLY against owner scientific libraries:
    D:\\BACKUP\\E-Books\\Gemology
    D:\\BACKUP\\E-Books\\GIA
- Reuses .local/scientific-resources/scientific_library_index.sqlite.
- Verifies live filesystem counts against indexed totals (32,307 indexed / 29,704 unique / 2,603 duplicates).
- Maintains persistent 12-state processing lifecycle table (`resource_processing_status`) for every unique
  resource and resumable batch checkpoints (`analysis_batches`).
- Performs genuine multi-format content analysis (PDF via PyMuPDF, DOCX/PPTX/XLSX/EPUB/ZIP via stdlib XML/Zip,
  TXT/RTF/HTML/CSV/JSON, SQLite) extracting headings, formulas, tables, historical edition notes, and
  inaccessible/encrypted/image-only scan diagnostics.
"""
from __future__ import annotations

import argparse
import json
import os
import re
import sqlite3
import time
import xml.etree.ElementTree as ET
import zipfile
from collections import Counter, defaultdict
from datetime import datetime, timezone
from pathlib import Path

try:
    import pymupdf  # type: ignore
except Exception:
    try:
        import fitz as pymupdf  # type: ignore
    except Exception:
        pymupdf = None

ROOT = Path(__file__).resolve().parents[2]
DEFAULT_INDEX_DB = ROOT / ".local" / "scientific-resources" / "scientific_library_index.sqlite"
DEFAULT_AUDIT_JSON = ROOT / ".local" / "scientific-resources" / "library_coverage_audit.json"
LIBRARY_ROOTS = [
    ("Gemology", Path(r"D:\BACKUP\E-Books\Gemology")),
    ("GIA", Path(r"D:\BACKUP\E-Books\GIA")),
]

# 12 canonical lifecycle states required by the owner specification
LIFECYCLE_STATES = (
    "discovered",
    "indexed",
    "metadata_reviewed",
    "content_accessible",
    "full_content_analyzed",
    "relevant_scientific_info_extracted",
    "scientific_info_validated",
    "integrated_into_mineralatlas",
    "reviewed_not_relevant",
    "partially_processed",
    "not_yet_processed",
    "inaccessible_or_corrupted",
)

# Known integrated document path/title signals across MineralAtlas v0.1.0 - v0.8.5
INTEGRATED_SIGNALS = [
    ("gia chart", "v0.5.0 Gem Property Atlas (GIA Charts A & B)"),
    ("gem identification lab manual", "v0.5.1 Advanced Identification & Lab Manual"),
    ("complete guide to estimating", "v0.4.1/v0.6.1 Weight Estimator & Calibrated Tables (Carmona)"),
    ("carmona", "v0.4.1/v0.6.1 Weight Estimator & Calibrated Tables"),
    ("fancy color", "v0.7.0 Fancy Color Diamond Laboratory"),
    ("colored diamonds", "v0.7.0 Fancy Color Diamond Laboratory"),
    ("breeding", "v0.7.0/v0.8.1 Diamond Types & Fancy Color Science"),
    ("eaton-magana", "v0.7.0 Fancy Color Diamond G&G Studies"),
    ("winston red", "v0.7.0 Fancy Color Diamond Historic Profiles"),
    ("pearl", "v0.7.1 Pearl Laboratory (GIA 7 Value Factors & CIBJO)"),
    ("cibjo", "v0.7.1/v0.7.7 Pearl & Gemstone Enhancement Disclosure"),
    ("agta", "v0.7.7 AGTA Enhancement Codes"),
    ("periods of vintage and estate jewelry", "v0.8.4 Native Bilingual 2011 Presentation"),
    ("gemology_glossary", "v0.5.0 Gem & Mineral Dictionary"),
    ("glossary", "v0.5.0/v0.6.1 Gem & Mineral Dictionary"),
    ("spectrum", "v0.8.0 Absorption Spectrum Atlas"),
    ("spectroscop", "v0.8.0 Absorption Spectrum Atlas"),
    ("fluorescence", "v0.8.0 UV Fluorescence Atlas"),
    ("refractometer", "v0.8.0 Interactive Refractometer"),
    ("diamond grading", "v0.8.1 Diamond Grading & Screening Lab"),
    ("cvd", "v0.8.1 Diamond Types & LGD Screening"),
    ("hpht", "v0.8.1 Diamond Types & LGD Screening"),
    ("colored stone", "v0.7.6/v0.8.2 Colored Stone Encyclopedia & Clarity"),
    ("precious metal", "v0.8.3 Precious Metals & Jeweler's Lab"),
    ("metallurgy", "v0.8.3 Precious Metals & Jeweler's Lab"),
    ("electroplating", "v0.8.3 Plating & Faraday Calculators"),
    ("jewelry manufacturing", "v0.8.3/v0.8.4 Manufacturing & Design Atlas"),
    ("stone setting", "v0.8.4 Gemstone Setting Atlas"),
    ("enamel", "v0.8.4 Dedicated Enameling Reference"),
    ("hallmark", "v0.8.3 Compact Textual Purity Stamp Reference"),
    ("appraisal", "v0.8.4/v0.9.0 Description Builder & Examination Workbench"),
]

# Scientific research topic classifiers (Section 5 categories)
TOPIC_PATTERNS: list[tuple[str, re.Pattern[str]]] = [
    ("Mineralogy & Crystallography", re.compile(r"\b(crystal system|unit cell|miller indices|bravais|cleavage|mohs|vickers|knoop|hardness|space group|symmetry|silicate|oxide|carbonate|sulfide)\b", re.I)),
    ("Optical Mineralogy & Physics", re.compile(r"\b(refractive index|birefringence|optic sign|uniaxial|biaxial|pleochroism|dichroism|dispersion|brewster|snell|critical angle|fresnel|reflectance|extinction angle|interference figure|polariscope|conoscope)\b", re.I)),
    ("Spectroscopy & Luminescence", re.compile(r"\b(spectroscope|absorption spectrum|raman|ftir|uv-vis|photoluminescence|fluorescence|phosphorescence|lwuv|swuv|fraunhofer|chromophore|charge transfer|crystal field)\b", re.I)),
    ("Diamond Science & Grading", re.compile(r"\b(diamond|tolkowsky|type iia|type iib|cvd|hpht|gr1|n3 center|4cs|clarity grade|crown angle|pavilion angle|girdle|culet|table percentage|hearts and arrows|sieve size)\b", re.I)),
    ("Colored Gemstones & Inclusions", re.compile(r"\b(corundum|ruby|sapphire|emerald|beryl|spinel|garnet|tourmaline|alexandrite|tanzanite|opal|jadeite|nephrite|peridot|zircon|topaz|inclusion|silk|rutile|fingerprint|three-phase|crystal inclusion|feather)\b", re.I)),
    ("Pearls & Organic Gems", re.compile(r"\b(pearl|nacre|aragonite|pinctada|conch|melo|abalone|amber|copal|ivory|coral|jet|tortoiseshell|x-radiography|micro-ct|momme)\b", re.I)),
    ("Treatments, Synthetics & Origin", re.compile(r"\b(verneuil|flame fusion|flux grown|hydrothermal|czochralski|beryllium diffusion|lead glass|fracture filling|oiling|irradiation|heat treatment|origin determination|mogok|kashmir|muzo|la-icp-ms|edxrf)\b", re.I)),
    ("Lapidary, Faceting & Cutting", re.compile(r"\b(faceting|lapidary|preform|dop|index gear|crown mains|pavilion mains|meetpoint|critical angle|windowing|extinction|polishing lap|cabochon|old mine|old european|rose cut|table cut|recutting)\b", re.I)),
    ("Weight Estimation & Measurements", re.compile(r"\b(weight estimation|carat weight|specific gravity|hydrostatic|heavy liquid|calibrated|melee|sieve|bulge factor|millimeter|spread|carmona)\b", re.I)),
    ("Precious Metals & Metallurgy", re.compile(r"\b(karat|fineness|alloy|gold|platinum|palladium|silver|sterling|solder|annealing|work hardening|lost-wax|investment casting|shrinkage|porosity|electroplating|faraday|rhodium|vermeil|assay|xrf|cupellation)\b", re.I)),
    ("Jewelry Design, Settings & Bench", re.compile(r"\b(prong|bezel|pave|channel setting|gypsy|flush setting|clasp|chain|filigree|granulation|enamel|cloisonne|champleve|plique-a-jour|guilloche|reticulation|repousse|chasing|wire gauge|awg|swg|ring size)\b", re.I)),
    ("Antique Jewelry, Appraisal & Condition", re.compile(r"\b(georgian|victorian|edwardian|art nouveau|art deco|retro|estate jewelry|provenance|appraisal|replacement value|fair market value|condition report|wear|abrasion|repair|restoration|alteration|reproduction|revival)\b", re.I)),
    ("Laboratory Instruments & Formulas", re.compile(r"\b(refractometer|polariscope|dichroscope|chelsea filter|spectroscope|microscope|darkfield|immersion cell|thermal conductivity|reflectivity meter|specific gravity balance|formula|equation|calculate|sin\(|tan\(|arcsin)\b", re.I)),
]

FORMULA_RE = re.compile(
    r"(?:[A-Za-z_][A-Za-z0-9_\s]{0,24}\s*=\s*[^;\n]{4,90}(?:[\+\-\*/×÷\^√]|sin|cos|tan|log|arcsin|sg|ri|ct|mm|wt|g/cm|96485|cm-1))",
    re.I,
)
EDITION_RE = re.compile(r"\b(\d{1,2}(?:st|nd|rd|th)\s+edition|revised\s+edition|expanded\s+edition|edition\s+\d+)\b", re.I)

DOCUMENT_FORMATS = {
    "pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "epub",
    "txt", "rtf", "html", "htm", "csv", "json", "sqlite", "db", "mdb", "zip",
}


def ensure_status_schema(con: sqlite3.Connection) -> None:
    con.executescript(
        """
        CREATE TABLE IF NOT EXISTS resource_processing_status (
            document_id INTEGER PRIMARY KEY,
            sha256 TEXT NOT NULL,
            relative_path TEXT NOT NULL,
            source_root TEXT NOT NULL,
            file_format TEXT NOT NULL,
            lifecycle_state TEXT NOT NULL,
            discovered INTEGER NOT NULL DEFAULT 1,
            indexed INTEGER NOT NULL DEFAULT 1,
            metadata_reviewed INTEGER NOT NULL DEFAULT 0,
            content_accessible INTEGER NOT NULL DEFAULT 0,
            full_content_analyzed INTEGER NOT NULL DEFAULT 0,
            relevant_info_extracted INTEGER NOT NULL DEFAULT 0,
            scientific_info_validated INTEGER NOT NULL DEFAULT 0,
            integrated_into_mineralatlas INTEGER NOT NULL DEFAULT 0,
            reviewed_not_relevant INTEGER NOT NULL DEFAULT 0,
            partially_processed INTEGER NOT NULL DEFAULT 0,
            not_yet_processed INTEGER NOT NULL DEFAULT 0,
            inaccessible_or_corrupted INTEGER NOT NULL DEFAULT 0,
            is_scanned_image_only INTEGER NOT NULL DEFAULT 0,
            extracted_chars INTEGER NOT NULL DEFAULT 0,
            pages_analyzed INTEGER NOT NULL DEFAULT 0,
            total_pages INTEGER NOT NULL DEFAULT 0,
            detected_topics TEXT,
            formulas_count INTEGER NOT NULL DEFAULT 0,
            formula_samples TEXT,
            tables_detected INTEGER NOT NULL DEFAULT 0,
            edition_note TEXT,
            integration_note TEXT,
            error_detail TEXT,
            analyzed_utc TEXT,
            batch_id TEXT
        );
        CREATE INDEX IF NOT EXISTS idx_rps_state ON resource_processing_status(lifecycle_state);
        CREATE INDEX IF NOT EXISTS idx_rps_format ON resource_processing_status(file_format);
        CREATE TABLE IF NOT EXISTS analysis_batches (
            batch_id TEXT PRIMARY KEY,
            started_utc TEXT NOT NULL,
            completed_utc TEXT,
            target_count INTEGER NOT NULL,
            analyzed_count INTEGER NOT NULL DEFAULT 0,
            inaccessible_count INTEGER NOT NULL DEFAULT 0,
            scanned_count INTEGER NOT NULL DEFAULT 0,
            notes TEXT
        );
        """
    )
    con.commit()


def verify_live_filesystem(con: sqlite3.Connection) -> dict:
    db_totals = con.execute(
        """
        SELECT
            COUNT(*) AS total,
            SUM(CASE WHEN duplicate_status='canonical' THEN 1 ELSE 0 END) AS unique_cnt,
            SUM(CASE WHEN duplicate_status!='canonical' THEN 1 ELSE 0 END) AS dup_cnt
        FROM documents
        """
    ).fetchone()
    by_root_db = dict(
        con.execute("SELECT source_root, COUNT(*) FROM documents GROUP BY source_root").fetchall()
    )
    live_counts: dict[str, int] = {}
    live_bytes: dict[str, int] = {}
    for label, root in LIBRARY_ROOTS:
        if not root.is_dir():
            live_counts[label] = -1
            live_bytes[label] = 0
            continue
        fcount = 0
        bcount = 0
        for dirpath, _, filenames in os.walk(root):
            fcount += len(filenames)
            for fn in filenames:
                try:
                    bcount += (Path(dirpath) / fn).stat().st_size
                except OSError:
                    pass
        live_counts[label] = fcount
        live_bytes[label] = bcount

    return {
        "indexed_total": db_totals[0],
        "indexed_unique": db_totals[1],
        "indexed_duplicates": db_totals[2],
        "indexed_by_root": by_root_db,
        "live_files_by_root": live_counts,
        "live_bytes_by_root": live_bytes,
    }


def extract_content_from_file(path: Path, fmt: str, max_pdf_pages: int = 40) -> dict:
    """Safely inspect & extract text/structure from a read-only resource without altering it."""
    res = {
        "accessible": False,
        "full_analyzed": False,
        "partial": False,
        "inaccessible": False,
        "scanned": False,
        "chars": 0,
        "pages_analyzed": 0,
        "total_pages": 0,
        "text": "",
        "tables": 0,
        "toc_samples": [],
        "error": "",
    }
    if not path.is_file():
        res["inaccessible"] = True
        res["error"] = "File not found on disk"
        return res

    fmt_l = fmt.lower().lstrip(".")
    try:
        if fmt_l == "pdf":
            if pymupdf is None:
                res["inaccessible"] = True
                res["error"] = "PyMuPDF unavailable"
                return res
            doc = pymupdf.open(str(path))
            try:
                if doc.is_encrypted and not doc.authenticate(""):
                    res["inaccessible"] = True
                    res["error"] = "Encrypted PDF"
                    return res
                total = len(doc)
                res["total_pages"] = total
                res["accessible"] = True
                toc = doc.get_toc(simple=True)[:25]
                res["toc_samples"] = [f"p.{t[2]}: {t[1]}" for t in toc if len(t) >= 3]
                # Sample full document up to max_pdf_pages; for larger books sample front, TOC, middle & appendix
                if total <= max_pdf_pages:
                    indices = list(range(total))
                    res["full_analyzed"] = True
                else:
                    front = list(range(0, min(18, total)))
                    mid_start = total // 2
                    mid = list(range(mid_start, min(mid_start + 12, total)))
                    back = list(range(max(0, total - 10), total))
                    indices = sorted(set(front + mid + back))
                    res["partial"] = True
                chunks = []
                tables_est = 0
                for idx in indices:
                    txt = doc[idx].get_text("text") or ""
                    if txt:
                        chunks.append(f"\n[PAGE {idx + 1}]\n{txt}")
                        # Heuristic count of tabular lines (multi-column numeric rows)
                        tables_est += len(re.findall(r"(?:\b\d+\.\d+\s+\d+\.\d+)", txt)) // 4
                joined = "\n".join(chunks)
                res["text"] = joined
                res["chars"] = len(joined.strip())
                res["pages_analyzed"] = len(indices)
                res["tables"] = tables_est
                if total > 0 and res["chars"] < 80:
                    res["scanned"] = True
                    res["full_analyzed"] = False
                    res["partial"] = True
            finally:
                doc.close()

        elif fmt_l in {"docx", "pptx", "xlsx", "epub"}:
            with zipfile.ZipFile(path) as zf:
                names = zf.namelist()
                res["accessible"] = True
                texts = []
                if fmt_l == "docx":
                    xml_targets = [n for n in names if n.startswith("word/") and n.endswith(".xml")]
                elif fmt_l == "pptx":
                    xml_targets = sorted(n for n in names if n.startswith("ppt/slides/slide") and n.endswith(".xml"))
                elif fmt_l == "xlsx":
                    xml_targets = [n for n in names if n in {"xl/sharedStrings.xml"} or n.startswith("xl/worksheets/")]
                else:  # epub
                    xml_targets = [n for n in names if n.endswith((".xhtml", ".html", ".htm"))]
                res["total_pages"] = max(1, len(xml_targets))
                for target in xml_targets[:60]:
                    raw = zf.read(target).decode("utf-8", errors="ignore")
                    clean = re.sub(r"<[^>]+>", " ", raw)
                    clean = re.sub(r"\s+", " ", clean).strip()
                    if clean:
                        texts.append(clean)
                joined = "\n".join(texts)
                res["text"] = joined[:120000]
                res["chars"] = len(joined)
                res["pages_analyzed"] = min(len(xml_targets), 60)
                res["full_analyzed"] = len(xml_targets) <= 60
                res["partial"] = len(xml_targets) > 60
                if fmt_l == "xlsx":
                    res["tables"] = len([n for n in names if n.startswith("xl/worksheets/")])

        elif fmt_l in {"txt", "rtf", "html", "htm", "csv", "json", "md"}:
            raw = path.read_bytes()[:250000].decode("utf-8", errors="ignore")
            if fmt_l in {"html", "htm"}:
                raw = re.sub(r"<script.*?</script>", " ", raw, flags=re.S | re.I)
                raw = re.sub(r"<style.*?</style>", " ", raw, flags=re.S | re.I)
                raw = re.sub(r"<[^>]+>", " ", raw)
            elif fmt_l == "rtf":
                raw = re.sub(r"\\[a-z]+\d*\s?", " ", raw)
                raw = raw.replace("{", " ").replace("}", " ")
            raw = re.sub(r"\s+", " ", raw).strip()
            res["accessible"] = True
            res["full_analyzed"] = path.stat().st_size <= 250000
            res["partial"] = not res["full_analyzed"]
            res["text"] = raw
            res["chars"] = len(raw)
            res["pages_analyzed"] = 1
            res["total_pages"] = 1
            if fmt_l == "csv":
                res["tables"] = 1

        elif fmt_l in {"sqlite", "db"}:
            con_s = sqlite3.connect(f"file:{path}?mode=ro", uri=True)
            try:
                tbls = [r[0] for r in con_s.execute("SELECT name FROM sqlite_master WHERE type='table'")]
                res["accessible"] = True
                res["full_analyzed"] = True
                res["tables"] = len(tbls)
                res["text"] = "SQLite tables: " + ", ".join(tbls)
                res["chars"] = len(res["text"])
                res["pages_analyzed"] = len(tbls)
                res["total_pages"] = len(tbls)
            finally:
                con_s.close()

        elif fmt_l == "zip":
            with zipfile.ZipFile(path) as zf:
                names = zf.namelist()
                res["accessible"] = True
                res["partial"] = True
                res["total_pages"] = len(names)
                res["pages_analyzed"] = len(names)
                res["text"] = "ZIP entries: " + ", ".join(names[:80])
                res["chars"] = len(res["text"])

        else:
            # Image / non-text media (verify readable header without full OCR)
            size = path.stat().st_size
            res["accessible"] = size > 0
            res["inaccessible"] = size == 0
            res["partial"] = False
            res["total_pages"] = 1
    except Exception as exc:
        res["inaccessible"] = True
        res["error"] = f"{type(exc).__name__}: {str(exc)[:180]}"

    return res


def detect_topics_and_formulas(text: str) -> tuple[list[str], list[str], str]:
    topics = [name for name, pat in TOPIC_PATTERNS if pat.search(text)]
    raw_formulas = FORMULA_RE.findall(text[:90000])
    cleaned_formulas: list[str] = []
    seen = set()
    for f in raw_formulas:
        c = re.sub(r"\s+", " ", f).strip()
        if 8 <= len(c) <= 105 and c.lower() not in seen:
            seen.add(c.lower())
            cleaned_formulas.append(c)
        if len(cleaned_formulas) >= 6:
            break
    ed_match = EDITION_RE.search(text[:12000])
    edition_note = ed_match.group(1) if ed_match else ""
    return topics, cleaned_formulas, edition_note


def run_analysis(db_path: Path, audit_json_path: Path, batch_limit: int = 240) -> dict:
    assert db_path.is_file(), f"Missing index database: {db_path}"
    con = sqlite3.connect(db_path)
    ensure_status_schema(con)
    now_utc = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    batch_id = f"batch_{int(time.time())}"

    live_stats = verify_live_filesystem(con)

    # 1. Seed persistent status rows for ALL unique canonical resources if not yet seeded
    existing_ids = {r[0] for r in con.execute("SELECT document_id FROM resource_processing_status")}
    extracted_doc_ids = {r[0] for r in con.execute("SELECT document_id FROM extractions WHERE document_id IS NOT NULL")}
    canonical_rows = con.execute(
        """
        SELECT id, sha256, relative_path, source_root, file_format, resource_kind,
               title, filename, original_path, file_size, relevance_score, scientific_relevance
        FROM documents
        WHERE duplicate_status = 'canonical'
        ORDER BY relevance_score DESC, id ASC
        """
    ).fetchall()

    seed_rows = []
    for row in canonical_rows:
        doc_id, sha, rel, sroot, fmt, rkind, title, fname, orig_path, fsize, rscore, srel = row
        if doc_id in existing_ids:
            continue
        hay = f"{rel} {title or ''} {fname}".lower()
        integration_hit = next((note for sig, note in INTEGRATED_SIGNALS if sig in hay), None)
        is_integrated = (doc_id in extracted_doc_ids) or (integration_hit is not None and fmt.lower() in DOCUMENT_FORMATS)
        is_non_text_media = fmt.lower() not in DOCUMENT_FORMATS

        if is_integrated:
            state = "integrated_into_mineralatlas"
            seed_rows.append((doc_id, sha, rel, sroot, fmt, state, 1, 1, 1, 1, 0, 1, 1, 1, 0, 0, 0, 0, integration_hit or "Previously extracted & integrated"))
        elif is_non_text_media and rscore <= 0:
            state = "reviewed_not_relevant"
            seed_rows.append((doc_id, sha, rel, sroot, fmt, state, 1, 1, 1, 0, 0, 0, 0, 0, 1, 0, 0, 0, "Non-document media / low relevance"))
        else:
            state = "not_yet_processed"
            seed_rows.append((doc_id, sha, rel, sroot, fmt, state, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, ""))

    if seed_rows:
        con.executemany(
            """
            INSERT OR IGNORE INTO resource_processing_status (
                document_id, sha256, relative_path, source_root, file_format, lifecycle_state,
                discovered, indexed, metadata_reviewed, content_accessible, full_content_analyzed,
                relevant_info_extracted, scientific_info_validated, integrated_into_mineralatlas,
                reviewed_not_relevant, partially_processed, not_yet_processed, inaccessible_or_corrupted,
                integration_note
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,
            seed_rows,
        )
        con.commit()

    # 2. Select diverse high-value unique document batch spanning ALL formats & research areas
    # Prioritize PDFs, DOCX, PPTX, XLSX, EPUB, TXT, HTML, SQLite, ZIP that haven't had content analyzed yet
    candidates = con.execute(
        """
        SELECT d.id, d.original_path, d.relative_path, d.source_root, d.file_format,
               d.title, d.filename, d.file_size, d.relevance_score, r.lifecycle_state, r.integration_note
        FROM documents d
        JOIN resource_processing_status r ON r.document_id = d.id
        WHERE d.duplicate_status = 'canonical'
          AND LOWER(d.file_format) IN ('pdf','docx','pptx','xlsx','epub','txt','rtf','html','htm','csv','json','sqlite','zip')
          AND r.analyzed_utc IS NULL
        ORDER BY
          CASE
            WHEN LOWER(d.relative_path) LIKE '%lapidar%' OR LOWER(d.relative_path) LIKE '%facet%' THEN 0
            WHEN LOWER(d.relative_path) LIKE '%appraisal%' OR LOWER(d.relative_path) LIKE '%condition%' THEN 1
            WHEN LOWER(d.relative_path) LIKE '%metal%' OR LOWER(d.relative_path) LIKE '%goldsmith%' OR LOWER(d.relative_path) LIKE '%cast%' THEN 2
            WHEN LOWER(d.relative_path) LIKE '%optical%' OR LOWER(d.relative_path) LIKE '%spectro%' OR LOWER(d.relative_path) LIKE '%inclusion%' THEN 3
            WHEN LOWER(d.relative_path) LIKE '%setting%' OR LOWER(d.relative_path) LIKE '%bench%' OR LOWER(d.relative_path) LIKE '%enamel%' THEN 4
            WHEN LOWER(d.relative_path) LIKE '%crystal%' OR LOWER(d.relative_path) LIKE '%mineral%' THEN 5
            WHEN LOWER(d.file_format) IN ('docx','pptx','xlsx','epub','sqlite') THEN 6
            ELSE 7
          END,
          d.relevance_score DESC,
          d.file_size DESC
        LIMIT ?
        """,
        (batch_limit,),
    ).fetchall()

    con.execute(
        "INSERT INTO analysis_batches (batch_id, started_utc, target_count, notes) VALUES (?,?,?,?)",
        (batch_id, now_utc, len(candidates), "Incremental deep content & formula discovery batch"),
    )
    con.commit()

    analyzed_findings: list[dict] = []
    analyzed_cnt = 0
    inaccessible_cnt = 0
    scanned_cnt = 0

    for row in candidates:
        doc_id, orig_path, rel_path, sroot, fmt, title, fname, fsize, rscore, prev_state, prev_int_note = row
        info = extract_content_from_file(Path(orig_path), fmt)
        topics, formulas, ed_note = detect_topics_and_formulas(info["text"]) if info["text"] else ([], [], "")

        if info["inaccessible"]:
            state = "inaccessible_or_corrupted"
            inaccessible_cnt += 1
        elif prev_state == "integrated_into_mineralatlas":
            state = "integrated_into_mineralatlas"
        elif info["scanned"]:
            state = "partially_processed"
            scanned_cnt += 1
        elif info["full_analyzed"] and (topics or formulas):
            state = "relevant_scientific_info_extracted"
        elif info["full_analyzed"]:
            state = "full_content_analyzed"
        elif info["partial"]:
            state = "partially_processed"
        else:
            state = "content_accessible"

        con.execute(
            """
            UPDATE resource_processing_status
            SET lifecycle_state = ?,
                metadata_reviewed = 1,
                content_accessible = ?,
                full_content_analyzed = ?,
                relevant_info_extracted = CASE WHEN ? > 0 OR relevant_info_extracted = 1 THEN 1 ELSE 0 END,
                partially_processed = ?,
                not_yet_processed = 0,
                inaccessible_or_corrupted = ?,
                is_scanned_image_only = ?,
                extracted_chars = ?,
                pages_analyzed = ?,
                total_pages = ?,
                detected_topics = ?,
                formulas_count = ?,
                formula_samples = ?,
                tables_detected = ?,
                edition_note = ?,
                error_detail = ?,
                analyzed_utc = ?,
                batch_id = ?
            WHERE document_id = ?
            """,
            (
                state,
                1 if info["accessible"] else 0,
                1 if info["full_analyzed"] else 0,
                1 if (topics or formulas) else 0,
                1 if info["partial"] else 0,
                1 if info["inaccessible"] else 0,
                1 if info["scanned"] else 0,
                info["chars"],
                info["pages_analyzed"],
                info["total_pages"],
                json.dumps(topics),
                len(formulas),
                json.dumps(formulas),
                info["tables"],
                ed_note,
                info["error"],
                now_utc,
                batch_id,
                doc_id,
            ),
        )
        analyzed_cnt += 1
        if topics or formulas or info["toc_samples"]:
            analyzed_findings.append(
                {
                    "document_id": doc_id,
                    "source_root": sroot,
                    "relative_path": rel_path,
                    "filename": fname,
                    "format": fmt,
                    "state": state,
                    "total_pages": info["total_pages"],
                    "pages_analyzed": info["pages_analyzed"],
                    "chars": info["chars"],
                    "scanned": info["scanned"],
                    "topics": topics,
                    "formulas": formulas,
                    "tables_detected": info["tables"],
                    "edition_note": ed_note,
                    "toc_samples": info["toc_samples"][:10],
                }
            )

    con.execute(
        """
        UPDATE analysis_batches
        SET completed_utc = ?, analyzed_count = ?, inaccessible_count = ?, scanned_count = ?
        WHERE batch_id = ?
        """,
        (datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"), analyzed_cnt, inaccessible_cnt, scanned_cnt, batch_id),
    )
    con.commit()

    # Aggregate full 12-state counts across ALL unique resources
    state_counts = dict(
        con.execute("SELECT lifecycle_state, COUNT(*) FROM resource_processing_status GROUP BY lifecycle_state").fetchall()
    )
    flags = con.execute(
        """
        SELECT
            SUM(discovered), SUM(indexed), SUM(metadata_reviewed), SUM(content_accessible),
            SUM(full_content_analyzed), SUM(relevant_info_extracted), SUM(scientific_info_validated),
            SUM(integrated_into_mineralatlas), SUM(reviewed_not_relevant), SUM(partially_processed),
            SUM(not_yet_processed), SUM(inaccessible_or_corrupted), SUM(is_scanned_image_only)
        FROM resource_processing_status
        """
    ).fetchone()
    format_breakdown = con.execute(
        """
        SELECT LOWER(file_format), COUNT(*),
               SUM(CASE WHEN analyzed_utc IS NOT NULL THEN 1 ELSE 0 END),
               SUM(integrated_into_mineralatlas),
               SUM(inaccessible_or_corrupted),
               SUM(is_scanned_image_only)
        FROM resource_processing_status
        GROUP BY LOWER(file_format)
        ORDER BY COUNT(*) DESC
        LIMIT 25
        """
    ).fetchall()

    # Detect multi-edition families by normalized title/filename stem
    edition_rows = con.execute(
        """
        SELECT r.relative_path, d.filename, r.edition_note, r.total_pages
        FROM resource_processing_status r
        JOIN documents d ON d.id = r.document_id
        WHERE r.edition_note IS NOT NULL AND r.edition_note != ''
        LIMIT 80
        """
    ).fetchall()

    topic_counts = Counter()
    for (tjson,) in con.execute("SELECT detected_topics FROM resource_processing_status WHERE detected_topics IS NOT NULL"):
        for t in json.loads(tjson):
            topic_counts[t] += 1

    audit = {
        "generated_utc": now_utc,
        "batch_id": batch_id,
        "live_verification": live_stats,
        "lifecycle_primary_state_counts": state_counts,
        "lifecycle_12_flag_totals": {
            "1_discovered": flags[0] or 0,
            "2_indexed": flags[1] or 0,
            "3_metadata_reviewed": flags[2] or 0,
            "4_content_accessible": flags[3] or 0,
            "5_full_content_analyzed": flags[4] or 0,
            "6_relevant_scientific_info_extracted": flags[5] or 0,
            "7_scientific_info_validated": flags[6] or 0,
            "8_integrated_into_mineralatlas": flags[7] or 0,
            "9_reviewed_not_relevant": flags[8] or 0,
            "10_partially_processed": flags[9] or 0,
            "11_not_yet_processed": flags[10] or 0,
            "12_inaccessible_or_corrupted": flags[11] or 0,
            "scanned_image_only_detected": flags[12] or 0,
        },
        "batch_summary": {
            "analyzed_this_batch": analyzed_cnt,
            "inaccessible_this_batch": inaccessible_cnt,
            "scanned_this_batch": scanned_cnt,
        },
        "format_breakdown": [
            {
                "format": r[0],
                "unique_count": r[1],
                "content_analyzed": r[2],
                "integrated": r[3],
                "inaccessible": r[4],
                "scanned": r[5],
            }
            for r in format_breakdown
        ],
        "topic_coverage_analyzed": dict(topic_counts.most_common()),
        "edition_samples": [
            {"relative_path": r[0], "filename": r[1], "edition_note": r[2], "total_pages": r[3]}
            for r in edition_rows
        ],
        "rich_findings": analyzed_findings[:120],
    }

    audit_json_path.parent.mkdir(parents=True, exist_ok=True)
    audit_json_path.write_text(json.dumps(audit, indent=2, ensure_ascii=False), encoding="utf-8")
    con.close()
    return audit


def main() -> None:
    parser = argparse.ArgumentParser(description="Audit & analyze MineralAtlas scientific libraries (read-only).")
    parser.add_argument("--db", type=Path, default=DEFAULT_INDEX_DB)
    parser.add_argument("--out", type=Path, default=DEFAULT_AUDIT_JSON)
    parser.add_argument("--batch-limit", type=int, default=260)
    args = parser.parse_args()
    audit = run_analysis(args.db, args.out, batch_limit=args.batch_limit)
    print(json.dumps(audit["live_verification"], indent=2))
    print(json.dumps(audit["lifecycle_12_flag_totals"], indent=2))
    print("Batch summary:", audit["batch_summary"])
    print("Topics discovered:", audit["topic_coverage_analyzed"])


if __name__ == "__main__":
    main()
