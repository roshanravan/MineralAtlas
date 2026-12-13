#!/usr/bin/env python3
"""Permanent, reusable, read-only Scientific Resource Library Indexer for MineralAtlas.

Recursively inventories authorized local gemological and mineralogical backup directories
in strict READ-ONLY mode without moving, renaming, modifying, or deleting any original file.

Outputs (all strictly under `.local/scientific-resources/`, excluded from Git):
  - `scientific_library_index.sqlite`  (portable SQLite database with FTS4 + checkpoints)
  - `library_inventory_summary.json`   (machine-readable inventory & priority summary)
  - `library_inventory_summary.md`     (human-readable inventory report)
  - `extracted/<sha256>.json`          (incremental cached text extractions on demand)

Reusable by both OpenAI Codex and Google Antigravity via CLI:
  python tools/science/index_scientific_library.py index
  python tools/science/index_scientific_library.py summary
  python tools/science/index_scientific_library.py query --category "Fancy color diamonds" --limit 30
  python tools/science/index_scientific_library.py query --search "pearl" --limit 25
  python tools/science/index_scientific_library.py extract --doc-id 42 --milestone v0.7.0
"""

from __future__ import annotations

import argparse
import collections
import concurrent.futures
import contextlib
import datetime as dt
import hashlib
import json
import os
import pathlib
import re
import sqlite3
import sys
import uuid
import zipfile
from typing import Any
from xml.etree import ElementTree as ET

try:
    import pymupdf as fitz  # PyMuPDF (modern import)
    fitz.TOOLS.mupdf_display_errors(False)
    fitz.TOOLS.mupdf_display_warnings(False)
except ImportError:
    fitz = None


REPO_ROOT = pathlib.Path(__file__).resolve().parents[2]
DEFAULT_INDEX_DIR = REPO_ROOT / ".local" / "scientific-resources"
DEFAULT_DB_PATH = DEFAULT_INDEX_DIR / "scientific_library_index.sqlite"

DEFAULT_AUTHORIZED_ROOTS: list[tuple[str, pathlib.Path]] = [
    ("LocalStaging", DEFAULT_INDEX_DIR),
    ("GIA", pathlib.Path(r"D:\BACKUP\E-Books\GIA")),
    ("Gemology", pathlib.Path(r"D:\BACKUP\E-Books\Gemology")),
]

DOC_EXTENSIONS = {
    ".pdf", ".doc", ".docx", ".rtf", ".xls", ".xlsx", ".epub", ".djvu", ".txt", ".csv",
}
IMAGE_EXTENSIONS = {
    ".png", ".jpg", ".jpeg", ".webp", ".tif", ".tiff", ".bmp", ".svg", ".wmf", ".eps",
}
SUPPORTED_EXTENSIONS = DOC_EXTENSIONS | IMAGE_EXTENSIONS

# Exact 24 owner-authorized multi-category scientific taxonomy
SCIENTIFIC_CATEGORIES: list[str] = [
    "Mineralogy and crystallography",
    "Gemology",
    "Gemstone identification",
    "Diamonds",
    "Fancy color diamonds",
    "Diamond grading",
    "Diamond cutting and proportions",
    "Natural and laboratory-grown diamonds",
    "Colored gemstones",
    "Pearls",
    "Treatments and enhancements",
    "Synthetic gemstones and simulants",
    "Gemstone origins",
    "Inclusions",
    "Spectroscopy",
    "Fluorescence",
    "Optical properties and phenomena",
    "Gemological instruments",
    "Jewelry appraisal",
    "Gemstone weight estimation",
    "Calibrated sizes",
    "Gemological terminology",
    "Historical and antique jewelry",
    "Scientific research publications",
]

# Keyword/path classification rules (a document may match multiple categories)
CATEGORY_RULES: list[tuple[str, tuple[str, ...]]] = [
    ("Mineralogy and crystallography", ("mineral", "crystallograph", "mindata", "mineral data publishing", "ima ", "crystal system", "silicate", "carbonate", "oxide", "sulfide", "handbook of mineralogy")),
    ("Gemology", ("gemolog", "gemmolog", "gia", "g&g", "gems & gemology", "cibjo", "ssef", "gubelin", "gübelin", "gem-a", "agl", "ags", "agta", "aigs", "hrd", "lmhc", "git ", "grs", "handbook of gemmology")),
    ("Gemstone identification", ("identification", "lab manual", "gem property chart", "blue chart", "determinative", "gem id", "gem testing")),
    ("Diamonds", ("diamond", "4cs", "4c", "kimberlit", "melee", "rapaport", "de beers", "wfdb")),
    ("Fancy color diamonds", ("fancy color", "fancy-color", "colored diamond", "coloured diamond", "natural color diamond", "ncdia", "gemefancy", "gemewizard", "chameleon", "argyle", "pink diamond", "blue diamond", "yellow diamond", "green diamond", "red diamond", "brown diamond", "champagne diamond", "cognac diamond", "type iib", "hope diamond", "dresden green")),
    ("Diamond grading", ("diamond grading", "4cs", "clarity grade", "color grade", "grading scale", "grading report", "d-to-z", "d to z", "clarity", "masterstone")),
    ("Diamond cutting and proportions", ("cut grading", "proportion", "brilliant", "facet", "crown", "pavilion", "table size", "girdle", "symmetry", "polish", "cut chart", "old mine", "old european", "rose cut", "heart and arrow")),
    ("Natural and laboratory-grown diamonds", ("laboratory-grown", "lab-grown", "lab grown", "synthetic diamond", "cvd", "hpht", "type iia", "type iib", "type ib", "diamondview", "diamondcheck", "screening", "melee screen")),
    ("Colored gemstones", ("colored stone", "coloured stone", "corundum", "ruby", "sapphire", "emerald", "beryl", "spinel", "tourmaline", "garnet", "opal", "jade", "jadeite", "nephrite", "tanzanite", "alexandrite", "chrysoberyl", "topaz", "peridot", "zircon", "quartz", "amethyst", "citrine", "aquamarine", "morganite", "kunzite", "feldspar", "sunstone", "paraiba", "padparadscha", "turquoise", "lapis", "amber")),
    ("Pearls", ("pearl", "akoya", "south sea", "tahitian", "freshwater", "nacre", "pinctada", "hyriopsis", "pteria", "conch", "melo melo", "abalone", "mabe", "blister", "momme", "overtone", "orient", "mikimoto")),
    ("Treatments and enhancements", ("treatment", "treated", "enhancement", "enhanced", "irradiat", "anneal", "hpht", "heat treat", "beryllium", "diffusion", "fracture fill", "glass fill", "lead glass", "oiling", "resin", "clarity enhance", "coating", "dyeing", "dyed", "bleach", "maeshori", "disclosure")),
    ("Synthetic gemstones and simulants", ("synthetic", "simulant", "imitation", "flux", "hydrothermal", "flame fusion", "verneuil", "czochralski", "moissanite", "cubic zirconia", "assembled", "doublet", "triplet", "cultured")),
    ("Gemstone origins", ("origin", "provenance", "locality", "kashmir", "burma", "myanmar", "mogok", "colombia", "muz", "madagascar", "mozambique", "sri lanka", "ceylon", "songea", "montana", "brazil", "argyle", "golconda", "tanzania", "zambia", "afghanistan", "source type")),
    ("Inclusions", ("inclusion", "photoatlas", "photo atlas", "microscop", "internal feature", "feather", "needle", "silk", "cloud", "graining", "crystal inclusion", "koivula", "gubelin")),
    ("Spectroscopy", ("spectroscop", "spectrum", "spectra", "uv-vis", "ftir", "infrared", "raman", "photoluminescence", "absorption", "edxrf", "la-icp-ms", "gr1", "550 nm", "415 nm")),
    ("Fluorescence", ("fluorescen", "phosphorescen", "luminescen", "ultraviolet", "lwuv", "swuv", "uv lamp")),
    ("Optical properties and phenomena", ("optical", "refractive", "birefring", "pleochro", "dispersion", "asterism", "chatoyan", "cat's eye", "color change", "color-change", "adularesc", "iridesc", "play-of-color", "labradoresc", "phenomen", "critical angle", "polariscope", "dichroscope")),
    ("Gemological instruments", ("instrument", "refractometer", "polariscope", "dichroscope", "spectroscope", "microscope", "loupe", "leveridge", "scanner", "sieve", "conductometer", "diamondview", "specific gravity", "hydrostatic")),
    ("Jewelry appraisal", ("apprais", "valuat", "price list", "rapaport", "auction", "insurance", "market", "ftc", "jvc", "jewelers vigilance", "ethics")),
    ("Gemstone weight estimation", ("weight estimat", "carat weight", "mounted", "carmona", "specific gravity", "formula", "millimeter to carat")),
    ("Calibrated sizes", ("calibrat", "sieve", "mm size", "standard size", "melee size", "parcel")),
    ("Gemological terminology", ("glossary", "dictionary", "terminolog", "nomenclature", "blue book", "cibjo", "lmhc", "harmonisation", "harmonization", "manual", "scale")),
    ("Historical and antique jewelry", ("historic", "antique", "vintage", "estate", "crown jewel", "museum", "tavernier", "hope", "dresden", "golconda", "renaissance", "victorian", "art deco", "signed jewelry")),
    ("Scientific research publications", ("g&g", "gems & gemology", "journal of gemmology", "incolor", "elements magazine", "symposium", "proceedings", "research", "review", "vol.", "issue", "article", "paper", "thesis", "monograph")),
]

# Immediate priority 6 target publications (tolerant of filename & edition variants)
CORE_TARGET_PATTERNS: list[tuple[str, str, tuple[str, ...]]] = [
    ("core_gg_colored_diamonds", "G&G in Review — Colored Diamonds (2006)", ("g&g in review", "colored diamonds", "g&g in review-colored diamonds", "in review colored diamonds")),
    ("core_gemewizard", "Gemewizard Fancy Diamond Color Description System (2010)", ("gemewizard", "fancy diamond color description")),
    ("core_colored_diamond_grading_scales", "Colored Diamond Grading Scales", ("colored diamond grading scales", "colored_diamond_grading_scales")),
    ("core_scale_pdf", "Scale.pdf (GIA/LMHC Grading Scales & Glossary)", ("scale.pdf",)),
    ("core_gia_pearl_grading_manual", "GIA Pearl Grading — Pearl Description System Manual (2000)", ("gia-pearl-grading", "gia pearl grading", "pearl description system")),
    ("core_gia_pearls_2011", "GIA Pearls (2011)", ("pearls_printable", "gia pearls", "pearls 1", "pearls assignment")),
]

AUTHORITATIVE_INSTITUTIONS: list[tuple[str, tuple[str, ...]]] = [
    ("Gemological Institute of America (GIA)", ("\\gia\\", "/gia/", "gia ", "g&g", "gems & gemology", "gemological institute of america")),
    ("CIBJO (World Jewellery Confederation)", ("cibjo",)),
    ("SSEF (Swiss Gemmological Institute)", ("ssef",)),
    ("Gübelin Gem Lab", ("gubelin", "gübelin")),
    ("Gem-A (Gemmological Association of Great Britain)", ("gem-a", "journal of gemmology")),
    ("Laboratory Manual Harmonisation Committee (LMHC)", ("lmhc", "laboratory manual harmonisation")),
    ("American Gemological Laboratories (AGL)", ("\\agl\\", "/agl/", "agl ")),
    ("American Gem Society (AGS)", ("\\ags\\", "/ags/", "ags ")),
    ("American Gem Trade Association (AGTA)", ("agta",)),
    ("Asian Institute of Gemological Sciences (AIGS)", ("aigs",)),
    ("GemResearch Swisslab (GRS)", ("\\grs\\", "/grs/", "grs ")),
    ("HRD Antwerp", ("\\hrd\\", "/hrd/", "hrd ")),
    ("Natural Color Diamond Association (NCDIA)", ("ncdia", "natural color diamond association")),
    ("International Colored Gemstone Association (ICA)", ("international colored gemstone", "incolor")),
    ("Gem and Jewelry Institute of Thailand (GIT)", ("git gem testing",)),
    ("Gemewizard", ("gemewizard", "gemefancy")),
    ("Mineral Data Publishing", ("mineral data publishing",)),
    ("Federal Trade Commission (FTC)", ("\\ftc\\", "/ftc/", "ftc ")),
    ("Jewelers Vigilance Committee (JVC)", ("jewelers vigilance",)),
    ("International Gemological Institute (IGI)", ("igi-usa", "igi ")),
    ("European Gemological Laboratory (EGL)", ("\\egl\\", "/egl/", "egl ")),
]

YEAR_RE = re.compile(r"\b(19[3-9]\d|20[0-2]\d)\b")
EDITION_RE = re.compile(r"\b(\d+(?:st|nd|rd|th)\s+ed(?:ition)?|deluxe|revised|vol(?:ume)?\.?\s*\d+)\b", re.IGNORECASE)


def utc_now() -> str:
    return dt.datetime.now(dt.timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")


def compute_sha256(path: pathlib.Path, chunk_size: int = 2 * 1024 * 1024) -> str:
    h = hashlib.sha256()
    with path.open("rb") as fh:
        while True:
            chunk = fh.read(chunk_size)
            if not chunk:
                break
            h.update(chunk)
    return h.hexdigest()


def clean_title_from_filename(filename: str) -> str:
    stem = pathlib.Path(filename).stem
    cleaned = re.sub(r"[_\s]+", " ", stem).strip(" -_.")
    return cleaned or filename


def extract_pdf_metadata(path: pathlib.Path) -> tuple[dict[str, Any], int | None, str]:
    """Read lightweight PDF metadata, page count, and quick 2-page text layer probe."""
    if fitz is None:
        return {}, None, "pymupdf_unavailable"
    try:
        with fitz.open(path) as doc:
            meta = doc.metadata or {}
            pages = len(doc)
            sample_pages = min(pages, 3)
            text_chars = 0
            for idx in range(sample_pages):
                text_chars += len((doc[idx].get_text("text") or "").strip())
            if pages == 0:
                layer = "empty_pdf"
            elif text_chars >= 80:
                layer = "searchable_text"
            elif text_chars > 0:
                layer = "partial_text"
            else:
                layer = "image_only_needs_ocr"
            return meta, pages, layer
    except Exception:
        return {}, None, "metadata_error"


def extract_docx_xlsx_metadata(path: pathlib.Path) -> dict[str, str]:
    """Read Dublin Core core.xml properties from OOXML (.docx / .xlsx) archives read-only."""
    props: dict[str, str] = {}
    try:
        with zipfile.ZipFile(path, "r") as zf:
            if "docProps/core.xml" not in zf.namelist():
                return props
            root = ET.fromstring(zf.read("docProps/core.xml"))
            for elem in root.iter():
                tag = elem.tag.split("}")[-1].lower()
                text = (elem.text or "").strip()
                if text and tag in ("title", "creator", "subject", "keywords", "created", "modified"):
                    props[tag] = text
    except Exception:
        pass
    return props


def infer_publisher(combined_lower: str, meta_producer: str = "") -> str | None:
    for inst, patterns in AUTHORITATIVE_INSTITUTIONS:
        if any(pat in combined_lower for pat in patterns):
            return inst
    prod = (meta_producer or "").strip()
    if prod and len(prod) <= 120 and not any(x in prod.lower() for x in ("acrobat", "distiller", "ghostscript", "quartz", "microsoft", "pdfwriter", "foxit")):
        return prod
    return None


def infer_year(combined: str, meta_date: str = "") -> int | None:
    if meta_date:
        m = re.search(r"(19[3-9]\d|20[0-2]\d)", meta_date)
        if m:
            yr = int(m.group(1))
            if 1930 <= yr <= 2026:
                return yr
    years = [int(y) for y in YEAR_RE.findall(combined) if 1930 <= int(y) <= 2026]
    return max(years) if years else None


def infer_edition(combined: str) -> str | None:
    m = EDITION_RE.search(combined)
    return m.group(1).strip() if m else None


def classify_categories(combined_lower: str) -> list[str]:
    matched = [cat for cat, pats in CATEGORY_RULES if any(p in combined_lower for p in pats)]
    if not matched:
        matched = ["Gemology"]
    return matched


def match_core_target(filename_lower: str, combined_lower: str) -> str | None:
    if filename_lower == "scale.pdf":
        return "core_scale_pdf"
    if "g&g in review" in combined_lower and "colored diamond" in combined_lower:
        return "core_gg_colored_diamonds"
    if "gemewizard" in combined_lower and ("fancy diamond" in combined_lower or "color description" in combined_lower):
        return "core_gemewizard"
    if "colored diamond grading scales" in combined_lower:
        return "core_colored_diamond_grading_scales"
    if ("gia-pearl-grading" in combined_lower or "gia pearl grading" in combined_lower or "pearl description system" in combined_lower):
        return "core_gia_pearl_grading_manual"
    if "pearls_printable" in combined_lower or ("\\pearls\\" in combined_lower and ("pearls 1" in combined_lower or "value factors" in combined_lower)):
        return "core_gia_pearls_2011"
    return None


def assess_authority_and_relevance(
    resource_kind: str,
    categories: list[str],
    publisher: str | None,
    core_match: str | None,
    combined_lower: str,
    page_count: int | None,
) -> tuple[str, str, int, str]:
    """Return (authority_tier, scientific_relevance, relevance_score, extraction_status)."""
    is_tier1 = publisher in {
        "Gemological Institute of America (GIA)",
        "CIBJO (World Jewellery Confederation)",
        "SSEF (Swiss Gemmological Institute)",
        "Gübelin Gem Lab",
        "Gem-A (Gemmological Association of Great Britain)",
        "Laboratory Manual Harmonisation Committee (LMHC)",
        "American Gemological Laboratories (AGL)",
        "American Gem Society (AGS)",
        "HRD Antwerp",
        "GemResearch Swisslab (GRS)",
        "Asian Institute of Gemological Sciences (AIGS)",
        "Mineral Data Publishing",
    }
    if resource_kind == "image":
        tier = "tier4_general_image"
    elif is_tier1:
        tier = "tier1_institute_journal"
    elif any(k in combined_lower for k in ("handbook", "encyclopedia", "manual", "atlas", "book", "treatise", "dictionary")):
        tier = "tier2_reference_book"
    else:
        tier = "tier3_trade_education"

    score = 20
    if tier == "tier1_institute_journal":
        score += 35
    elif tier == "tier2_reference_book":
        score += 25
    elif tier == "tier3_trade_education":
        score += 10
    else:
        score = 15

    if page_count and page_count >= 10:
        score += 10
    if page_count and page_count >= 50:
        score += 10

    is_fancy = "Fancy color diamonds" in categories
    is_pearl = "Pearls" in categories

    if core_match in ("core_gg_colored_diamonds", "core_gemewizard", "core_colored_diamond_grading_scales", "core_scale_pdf"):
        return tier, "core_v070_diamonds", 100, "integrated_v070"
    if core_match in ("core_gia_pearl_grading_manual", "core_gia_pearls_2011"):
        return tier, "core_v071_pearls", 100, "integrated_v071_staged"
    if resource_kind == "image":
        if is_fancy or is_pearl:
            return tier, "scientific_image", score + 15, "indexed_only"
        return tier, "scientific_image", score, "indexed_only"
    if is_fancy:
        score += 30
        return tier, "high_priority_v070_diamonds", min(score, 98), "queued_v070_diamonds"
    if is_pearl:
        score += 30
        return tier, "high_priority_v071_pearls", min(score, 98), "queued_v071_pearls"
    if is_tier1:
        return tier, "authoritative_reference", min(score + 10, 85), "deferred_milestone"
    if "Historical and antique jewelry" in categories:
        return tier, "historical_reference", min(score, 75), "deferred_milestone"
    return tier, "supporting_reference", min(score, 70), "indexed_only"


def inspect_file_record(
    source_root: str,
    root_path: pathlib.Path,
    file_path: pathlib.Path,
    file_size: int,
    mtime_ns: int,
    precomputed_sha256: str | None = None,
) -> dict[str, Any]:
    """Read-only worker extracting checksum, metadata, categories, and relevance for one file."""
    ext = file_path.suffix.lower()
    resource_kind = "document" if ext in DOC_EXTENSIONS else "image"
    rel_path = str(file_path.relative_to(root_path))
    filename = file_path.name
    sha = precomputed_sha256 or compute_sha256(file_path)

    raw_title = ""
    author = None
    keywords = None
    page_count = None
    text_layer_status = "non_pdf"
    meta_producer = ""
    meta_date = ""

    if ext == ".pdf":
        meta, page_count, text_layer_status = extract_pdf_metadata(file_path)
        raw_title = (meta.get("title") or "").strip()
        author = (meta.get("author") or "").strip() or None
        subj = (meta.get("subject") or "").strip()
        kw = (meta.get("keywords") or "").strip()
        keywords = ", ".join(x for x in (subj, kw) if x) or None
        meta_producer = (meta.get("producer") or meta.get("creator") or "").strip()
        meta_date = (meta.get("creationDate") or meta.get("modDate") or "").strip()
    elif ext in (".docx", ".xlsx"):
        props = extract_docx_xlsx_metadata(file_path)
        raw_title = props.get("title", "")
        author = props.get("creator")
        keywords = ", ".join(x for x in (props.get("subject", ""), props.get("keywords", "")) if x) or None
        meta_date = props.get("created", "") or props.get("modified", "")

    # Reject garbage PDF titles like "Microsoft Word - foo.doc" or single-char strings
    if (
        not raw_title
        or len(raw_title) < 3
        or raw_title.lower().startswith(("microsoft word", "untitled", "powerpoint", "slide 1", "acrobat", "quarkxpress", "page 1"))
        or raw_title.lower().endswith((".doc", ".docx", ".qxd", ".indd", ".cdr", ".ppt"))
    ):
        title = clean_title_from_filename(filename)
    else:
        title = raw_title[:240]

    combined = f"{source_root} {rel_path} {title} {author or ''} {keywords or ''}"
    combined_lower = combined.lower()

    publisher = infer_publisher(combined_lower, meta_producer)
    pub_year = infer_year(combined, meta_date)
    edition = infer_edition(combined)
    categories = classify_categories(combined_lower)
    core_match = match_core_target(filename.lower(), combined_lower)
    authority_tier, relevance, score, extraction_status = assess_authority_and_relevance(
        resource_kind, categories, publisher, core_match, combined_lower, page_count
    )

    return {
        "source_root": source_root,
        "original_path": str(file_path),
        "relative_path": rel_path,
        "filename": filename,
        "file_format": ext.lstrip(".").upper(),
        "resource_kind": resource_kind,
        "file_size": file_size,
        "mtime_ns": mtime_ns,
        "sha256": sha,
        "title": title,
        "author": author,
        "publisher_or_institution": publisher,
        "publication_year": pub_year,
        "edition": edition,
        "keywords": keywords,
        "page_count": page_count,
        "text_layer_status": text_layer_status,
        "extraction_status": extraction_status,
        "scientific_relevance": relevance,
        "relevance_score": score,
        "authority_tier": authority_tier,
        "redistribution_status": "restricted_private_reference",
        "core_target_match": core_match,
        "categories": categories,
    }


def init_schema(con: sqlite3.Connection) -> None:
    con.execute("PRAGMA foreign_keys = ON;")
    con.execute("PRAGMA journal_mode = WAL;")
    con.executescript(
        """
        CREATE TABLE IF NOT EXISTS source_roots (
            name TEXT PRIMARY KEY,
            root_path TEXT NOT NULL,
            access_mode TEXT NOT NULL DEFAULT 'READ_ONLY',
            last_scanned_utc TEXT NOT NULL
        );

        CREATE TABLE IF NOT EXISTS categories (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL UNIQUE,
            display_order INTEGER NOT NULL
        );

        CREATE TABLE IF NOT EXISTS documents (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            source_root TEXT NOT NULL,
            original_path TEXT NOT NULL UNIQUE,
            relative_path TEXT NOT NULL,
            filename TEXT NOT NULL,
            file_format TEXT NOT NULL,
            resource_kind TEXT NOT NULL,
            file_size INTEGER NOT NULL,
            mtime_ns INTEGER NOT NULL,
            sha256 TEXT NOT NULL,
            duplicate_status TEXT NOT NULL DEFAULT 'canonical',
            canonical_document_id INTEGER REFERENCES documents(id),
            title TEXT NOT NULL,
            author TEXT,
            publisher_or_institution TEXT,
            publication_year INTEGER,
            edition TEXT,
            keywords TEXT,
            page_count INTEGER,
            text_layer_status TEXT NOT NULL,
            extraction_status TEXT NOT NULL,
            scientific_relevance TEXT NOT NULL,
            relevance_score INTEGER NOT NULL,
            authority_tier TEXT NOT NULL,
            redistribution_status TEXT NOT NULL,
            core_target_match TEXT,
            notes TEXT,
            indexed_utc TEXT NOT NULL
        );

        CREATE INDEX IF NOT EXISTS idx_documents_sha256 ON documents(sha256);
        CREATE INDEX IF NOT EXISTS idx_documents_relevance ON documents(scientific_relevance, relevance_score DESC);
        CREATE INDEX IF NOT EXISTS idx_documents_format ON documents(file_format);
        CREATE INDEX IF NOT EXISTS idx_documents_dup ON documents(duplicate_status);

        CREATE TABLE IF NOT EXISTS document_categories (
            document_id INTEGER NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
            category_id INTEGER NOT NULL REFERENCES categories(id),
            PRIMARY KEY (document_id, category_id)
        );
        CREATE INDEX IF NOT EXISTS idx_doc_cat_cat ON document_categories(category_id);

        CREATE TABLE IF NOT EXISTS checkpoints (
            run_id TEXT PRIMARY KEY,
            stage TEXT NOT NULL,
            started_utc TEXT NOT NULL,
            updated_utc TEXT NOT NULL,
            completed_utc TEXT,
            processed_count INTEGER NOT NULL,
            total_count INTEGER NOT NULL,
            status TEXT NOT NULL,
            notes TEXT
        );

        CREATE TABLE IF NOT EXISTS extractions (
            sha256 TEXT PRIMARY KEY,
            document_id INTEGER REFERENCES documents(id),
            extracted_path TEXT NOT NULL,
            method TEXT NOT NULL,
            page_count INTEGER,
            ocr_pages INTEGER NOT NULL DEFAULT 0,
            extracted_utc TEXT NOT NULL,
            milestone_tag TEXT
        );

        CREATE VIRTUAL TABLE IF NOT EXISTS documents_fts USING fts4(
            doc_id, title, author, publisher, categories_text, keywords, filename, relative_path
        );
        """
    )
    for idx, cat in enumerate(SCIENTIFIC_CATEGORIES, start=1):
        con.execute(
            "INSERT OR IGNORE INTO categories(name, display_order) VALUES (?, ?)",
            (cat, idx),
        )
    con.commit()


def resolve_duplicates_and_rebuild_fts(con: sqlite3.Connection) -> tuple[int, int]:
    """Deterministic duplicate resolution preferring GIA > Gemology > LocalStaging and shorter clean paths."""
    root_priority = {"GIA": 1, "Gemology": 2, "LocalStaging": 3}
    rows = con.execute(
        "SELECT id, sha256, source_root, LENGTH(relative_path) FROM documents ORDER BY id"
    ).fetchall()
    by_sha: dict[str, list[tuple[int, str, int]]] = collections.defaultdict(list)
    for doc_id, sha, sroot, rlen in rows:
        by_sha[sha].append((doc_id, sroot, rlen))

    canonical_count = 0
    duplicate_count = 0
    updates: list[tuple[str, int | None, int]] = []
    for sha, group in by_sha.items():
        group.sort(key=lambda x: (root_priority.get(x[1], 9), x[2], x[0]))
        canon_id = group[0][0]
        canonical_count += 1
        updates.append(("canonical", None, canon_id))
        for dup_id, _, _ in group[1:]:
            duplicate_count += 1
            updates.append(("duplicate_exact", canon_id, dup_id))

    con.executemany(
        "UPDATE documents SET duplicate_status = ?, canonical_document_id = ? WHERE id = ?",
        updates,
    )

    # Rebuild FTS4 cleanly for fast cross-agent search
    con.execute("DELETE FROM documents_fts;")
    con.execute(
        """
        INSERT INTO documents_fts(doc_id, title, author, publisher, categories_text, keywords, filename, relative_path)
        SELECT
            d.id,
            d.title,
            COALESCE(d.author, ''),
            COALESCE(d.publisher_or_institution, ''),
            COALESCE(GROUP_CONCAT(c.name, ' | '), ''),
            COALESCE(d.keywords, ''),
            d.filename,
            d.relative_path
        FROM documents d
        LEFT JOIN document_categories dc ON dc.document_id = d.id
        LEFT JOIN categories c ON c.id = dc.category_id
        GROUP BY d.id
        """
    )
    con.commit()
    return canonical_count, duplicate_count


def index_roots(
    db_path: pathlib.Path,
    roots: list[tuple[str, pathlib.Path]],
    workers: int = 8,
    include_images: bool = True,
    batch_size: int = 500,
) -> dict[str, Any]:
    """Incrementally scan and index authorized directories in strictly read-only mode."""
    db_path.parent.mkdir(parents=True, exist_ok=True)
    run_id = f"scan-{uuid.uuid4().hex[:10]}"
    started = utc_now()

    with contextlib.closing(sqlite3.connect(db_path)) as con:
        init_schema(con)
        cat_map = dict(con.execute("SELECT name, id FROM categories").fetchall())

        # Load existing file signatures for incremental skipping
        existing = {
            row[0]: (row[1], row[2])
            for row in con.execute("SELECT original_path, file_size, mtime_ns FROM documents")
        }

        # Discover candidate files (strictly skip our own index DB/reports inside LocalStaging)
        allowed_exts = SUPPORTED_EXTENSIONS if include_images else DOC_EXTENSIONS
        candidates: list[tuple[str, pathlib.Path, pathlib.Path, int, int]] = []
        skipped_unchanged = 0
        for root_name, root_path in roots:
            if not root_path.exists():
                continue
            con.execute(
                "INSERT OR REPLACE INTO source_roots(name, root_path, access_mode, last_scanned_utc) VALUES (?, ?, 'READ_ONLY', ?)",
                (root_name, str(root_path), started),
            )
            for dirpath, dirnames, filenames in os.walk(root_path):
                # Do not recurse into our own generated extraction cache under LocalStaging
                if root_name == "LocalStaging":
                    dirnames[:] = [d for d in dirnames if d not in ("extracted",)]
                for fn in filenames:
                    fp = pathlib.Path(dirpath) / fn
                    if root_name == "LocalStaging" and fn.startswith(("scientific_library_index", "library_inventory_summary")):
                        continue
                    if fp.suffix.lower() not in allowed_exts:
                        continue
                    try:
                        st = fp.stat()
                    except OSError:
                        continue
                    key = str(fp)
                    if existing.get(key) == (st.st_size, st.st_mtime_ns):
                        skipped_unchanged += 1
                        continue
                    candidates.append((root_name, root_path, fp, st.st_size, st.st_mtime_ns))

        total_to_process = len(candidates)
        con.execute(
            "INSERT INTO checkpoints(run_id, stage, started_utc, updated_utc, processed_count, total_count, status, notes) VALUES (?,?,?,?,?,?,?,?)",
            (run_id, "index", started, started, 0, total_to_process, "in_progress", f"skipped_unchanged={skipped_unchanged}"),
        )
        con.commit()

        processed = 0
        errors = 0
        now_str = utc_now()

        def _hash_one(item: tuple[str, pathlib.Path, pathlib.Path, int, int]) -> tuple[tuple[str, pathlib.Path, pathlib.Path, int, int], str | None]:
            try:
                return item, compute_sha256(item[2])
            except Exception:
                return item, None

        with concurrent.futures.ThreadPoolExecutor(max_workers=workers) as pool:
            for i in range(0, total_to_process, batch_size):
                chunk = candidates[i : i + batch_size]
                # Hash files in parallel threads (100% thread-safe), then inspect PDF metadata sequentially
                # on the main thread so MuPDF C internals never race across worker threads.
                hashed = list(pool.map(_hash_one, chunk))
                results: list[dict[str, Any] | None] = []
                for item, sha in hashed:
                    if sha is None:
                        results.append(None)
                        continue
                    try:
                        results.append(inspect_file_record(*item, precomputed_sha256=sha))
                    except Exception:
                        results.append(None)
                now_str = utc_now()
                for rec in results:
                    if rec is None:
                        errors += 1
                        continue
                    con.execute(
                        """
                        INSERT INTO documents(
                            source_root, original_path, relative_path, filename, file_format,
                            resource_kind, file_size, mtime_ns, sha256, title, author,
                            publisher_or_institution, publication_year, edition, keywords,
                            page_count, text_layer_status, extraction_status,
                            scientific_relevance, relevance_score, authority_tier,
                            redistribution_status, core_target_match, indexed_utc
                        ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                        ON CONFLICT(original_path) DO UPDATE SET
                            file_size=excluded.file_size,
                            mtime_ns=excluded.mtime_ns,
                            sha256=excluded.sha256,
                            title=excluded.title,
                            author=excluded.author,
                            publisher_or_institution=excluded.publisher_or_institution,
                            publication_year=excluded.publication_year,
                            edition=excluded.edition,
                            keywords=excluded.keywords,
                            page_count=excluded.page_count,
                            text_layer_status=excluded.text_layer_status,
                            extraction_status=excluded.extraction_status,
                            scientific_relevance=excluded.scientific_relevance,
                            relevance_score=excluded.relevance_score,
                            authority_tier=excluded.authority_tier,
                            core_target_match=excluded.core_target_match,
                            indexed_utc=excluded.indexed_utc
                        """,
                        (
                            rec["source_root"], rec["original_path"], rec["relative_path"], rec["filename"],
                            rec["file_format"], rec["resource_kind"], rec["file_size"], rec["mtime_ns"],
                            rec["sha256"], rec["title"], rec["author"], rec["publisher_or_institution"],
                            rec["publication_year"], rec["edition"], rec["keywords"], rec["page_count"],
                            rec["text_layer_status"], rec["extraction_status"], rec["scientific_relevance"],
                            rec["relevance_score"], rec["authority_tier"], rec["redistribution_status"],
                            rec["core_target_match"], now_str,
                        ),
                    )
                    doc_id = con.execute(
                        "SELECT id FROM documents WHERE original_path = ?", (rec["original_path"],)
                    ).fetchone()[0]
                    con.execute("DELETE FROM document_categories WHERE document_id = ?", (doc_id,))
                    con.executemany(
                        "INSERT OR IGNORE INTO document_categories(document_id, category_id) VALUES (?, ?)",
                        [(doc_id, cat_map[c]) for c in rec["categories"] if c in cat_map],
                    )
                    processed += 1

                con.execute(
                    "UPDATE checkpoints SET updated_utc = ?, processed_count = ? WHERE run_id = ?",
                    (now_str, processed, run_id),
                )
                con.commit()
                if total_to_process >= 1000 and (processed % 2500 == 0 or processed == total_to_process):
                    print(f"  [checkpoint] processed {processed:,} / {total_to_process:,} files...", flush=True)

        canonical_cnt, dup_cnt = resolve_duplicates_and_rebuild_fts(con)
        finished = utc_now()
        con.execute(
            "UPDATE checkpoints SET updated_utc = ?, completed_utc = ?, processed_count = ?, status = ?, notes = ? WHERE run_id = ?",
            (finished, finished, processed, "completed", f"skipped={skipped_unchanged}, errors={errors}, canonical={canonical_cnt}, duplicates={dup_cnt}", run_id),
        )
        con.commit()

        return {
            "run_id": run_id,
            "processed_new_or_updated": processed,
            "skipped_unchanged": skipped_unchanged,
            "errors": errors,
            "canonical_documents": canonical_cnt,
            "exact_duplicates": dup_cnt,
        }


def generate_summary(db_path: pathlib.Path, out_dir: pathlib.Path) -> dict[str, Any]:
    with contextlib.closing(sqlite3.connect(db_path)) as con:
        total_files = con.execute("SELECT COUNT(*) FROM documents").fetchone()[0]
        canonical_files = con.execute("SELECT COUNT(*) FROM documents WHERE duplicate_status='canonical'").fetchone()[0]
        dup_files = con.execute("SELECT COUNT(*) FROM documents WHERE duplicate_status='duplicate_exact'").fetchone()[0]
        docs_only = con.execute("SELECT COUNT(*) FROM documents WHERE resource_kind='document'").fetchone()[0]
        canon_docs = con.execute("SELECT COUNT(*) FROM documents WHERE resource_kind='document' AND duplicate_status='canonical'").fetchone()[0]
        images_only = con.execute("SELECT COUNT(*) FROM documents WHERE resource_kind='image'").fetchone()[0]
        total_bytes = con.execute("SELECT COALESCE(SUM(file_size), 0) FROM documents").fetchone()[0]
        dup_bytes = con.execute("SELECT COALESCE(SUM(file_size), 0) FROM documents WHERE duplicate_status='duplicate_exact'").fetchone()[0]

        by_root = dict(con.execute("SELECT source_root, COUNT(*) FROM documents GROUP BY source_root ORDER BY COUNT(*) DESC").fetchall())
        by_format = dict(con.execute("SELECT file_format, COUNT(*) FROM documents GROUP BY file_format ORDER BY COUNT(*) DESC").fetchall())
        by_text_layer = dict(con.execute("SELECT text_layer_status, COUNT(*) FROM documents WHERE resource_kind='document' GROUP BY text_layer_status ORDER BY COUNT(*) DESC").fetchall())
        by_relevance = dict(con.execute("SELECT scientific_relevance, COUNT(*) FROM documents WHERE duplicate_status='canonical' GROUP BY scientific_relevance ORDER BY COUNT(*) DESC").fetchall())
        by_category = [
            {"category": name, "canonical_documents": c_docs, "canonical_total": c_all}
            for name, c_docs, c_all in con.execute(
                """
                SELECT c.name,
                       SUM(CASE WHEN d.resource_kind='document' THEN 1 ELSE 0 END),
                       COUNT(d.id)
                FROM categories c
                LEFT JOIN document_categories dc ON dc.category_id = c.id
                LEFT JOIN documents d ON d.id = dc.document_id AND d.duplicate_status = 'canonical'
                GROUP BY c.id
                ORDER BY c.display_order
                """
            ).fetchall()
        ]

        core_matches = {}
        for key, label, _ in CORE_TARGET_PATTERNS:
            hits = [
                {
                    "id": r[0], "source_root": r[1], "title": r[2], "original_path": r[3],
                    "file_format": r[4], "page_count": r[5], "duplicate_status": r[6], "sha256": r[7][:16],
                }
                for r in con.execute(
                    "SELECT id, source_root, title, original_path, file_format, page_count, duplicate_status, sha256 FROM documents WHERE core_target_match = ? ORDER BY duplicate_status, source_root",
                    (key,),
                ).fetchall()
            ]
            core_matches[key] = {"label": label, "found_count": len(hits), "matches": hits}

        top_fancy_diamonds = [
            {
                "id": r[0], "title": r[1], "source_root": r[2], "publisher": r[3], "year": r[4],
                "pages": r[5], "format": r[6], "score": r[7], "text_layer": r[8], "relative_path": r[9],
            }
            for r in con.execute(
                """
                SELECT id, title, source_root, publisher_or_institution, publication_year,
                       page_count, file_format, relevance_score, text_layer_status, relative_path
                FROM documents
                WHERE duplicate_status='canonical' AND resource_kind='document'
                  AND scientific_relevance IN ('core_v070_diamonds', 'high_priority_v070_diamonds')
                ORDER BY relevance_score DESC, COALESCE(page_count, 0) DESC, title
                LIMIT 60
                """
            ).fetchall()
        ]

        top_pearls = [
            {
                "id": r[0], "title": r[1], "source_root": r[2], "publisher": r[3], "year": r[4],
                "pages": r[5], "format": r[6], "score": r[7], "text_layer": r[8], "relative_path": r[9],
            }
            for r in con.execute(
                """
                SELECT id, title, source_root, publisher_or_institution, publication_year,
                       page_count, file_format, relevance_score, text_layer_status, relative_path
                FROM documents
                WHERE duplicate_status='canonical' AND resource_kind='document'
                  AND scientific_relevance IN ('core_v071_pearls', 'high_priority_v071_pearls')
                ORDER BY relevance_score DESC, COALESCE(page_count, 0) DESC, title
                LIMIT 60
                """
            ).fetchall()
        ]

    summary = {
        "generated_utc": utc_now(),
        "database_path": str(db_path),
        "totals": {
            "total_indexed_files": total_files,
            "canonical_files": canonical_files,
            "exact_duplicates": dup_files,
            "total_documents": docs_only,
            "canonical_documents": canon_docs,
            "total_images": images_only,
            "total_gb": round(total_bytes / 1e9, 2),
            "duplicate_gb": round(dup_bytes / 1e9, 2),
        },
        "by_root": by_root,
        "by_format": by_format,
        "by_text_layer": by_text_layer,
        "by_relevance": by_relevance,
        "by_category": by_category,
        "core_6_targets": core_matches,
        "top_fancy_diamond_documents": top_fancy_diamonds,
        "top_pearl_documents": top_pearls,
    }

    out_dir.mkdir(parents=True, exist_ok=True)
    (out_dir / "library_inventory_summary.json").write_text(json.dumps(summary, indent=2, ensure_ascii=False), encoding="utf-8")

    # Compact Markdown summary
    md = [
        "# MineralAtlas — Permanent Scientific Resource Library Inventory",
        "",
        f"Generated: `{summary['generated_utc']}` · Index DB: `{db_path}` (Strictly READ-ONLY backup roots)",
        "",
        "## Totals",
        f"- **Total indexed files:** {total_files:,} ({summary['totals']['total_gb']} GB)",
        f"- **Canonical unique files (by SHA-256):** {canonical_files:,} ({canon_docs:,} documents + {canonical_files - canon_docs:,} images)",
        f"- **Exact SHA-256 duplicates detected:** {dup_files:,} ({summary['totals']['duplicate_gb']} GB)",
        f"- **By root:** {by_root}",
        f"- **PDF text-layer breakdown:** {by_text_layer}",
        "",
        "## Immediate Priority 6 Target Resources",
    ]
    for key, info in core_matches.items():
        status = f"FOUND ({info['found_count']} copies)" if info["found_count"] else "MISSING"
        md.append(f"- **{info['label']}:** {status}")
        for m in info["matches"][:3]:
            md.append(f"  - `[{m['source_root']} | {m['duplicate_status']}]` {m['original_path']} ({m['page_count']} pp.)")
    md.append("")
    md.append("## Category Breakdown (Canonical Files)")
    md.append("| Category | Canonical Documents | Canonical All (Docs + Images) |")
    md.append("| --- | ---: | ---: |")
    for row in by_category:
        md.append(f"| {row['category']} | {row['canonical_documents']:,} | {row['canonical_total']:,} |")
    md.append("")
    md.append("## Top High-Priority Fancy Color Diamond Documents (Top 25)")
    for d in top_fancy_diamonds[:25]:
        md.append(f"- `[#{d['id']}]` **{d['title']}** ({d['source_root']}, {d['publisher'] or 'Unspecified'}, {d['year'] or 'n.d.'}, {d['pages'] or '?'} pp., {d['text_layer']}) — `{d['relative_path']}`")
    md.append("")
    md.append("## Top High-Priority Pearl Documents (Top 25)")
    for d in top_pearls[:25]:
        md.append(f"- `[#{d['id']}]` **{d['title']}** ({d['source_root']}, {d['publisher'] or 'Unspecified'}, {d['year'] or 'n.d.'}, {d['pages'] or '?'} pp., {d['text_layer']}) — `{d['relative_path']}`")

    (out_dir / "library_inventory_summary.md").write_text("\n".join(md), encoding="utf-8")
    return summary


def extract_document_text(db_path: pathlib.Path, doc_id: int, milestone_tag: str = "v0.7.0", max_pages: int | None = None) -> dict[str, Any]:
    """Incremental, SHA-256 cached text extraction for a single indexed document (strictly read-only)."""
    with contextlib.closing(sqlite3.connect(db_path)) as con:
        row = con.execute(
            "SELECT id, original_path, sha256, file_format, title, page_count, text_layer_status FROM documents WHERE id = ?",
            (doc_id,),
        ).fetchone()
        if row is None:
            raise ValueError(f"Document id={doc_id} not found")
        _, orig_path, sha, fmt, title, page_count, layer = row
        existing = con.execute(
            "SELECT extracted_path, method, page_count, extracted_utc FROM extractions WHERE sha256 = ?", (sha,)
        ).fetchone()
        if existing and pathlib.Path(existing[0]).exists():
            return {"status": "cached", "doc_id": doc_id, "sha256": sha, "extracted_path": existing[0], "method": existing[1]}

        out_dir = db_path.parent / "extracted"
        out_dir.mkdir(parents=True, exist_ok=True)
        out_file = out_dir / f"{sha[:16]}_{doc_id}.json"

        pages_out: list[dict[str, Any]] = []
        method = "unsupported"
        if fmt == "PDF" and fitz is not None:
            method = "pymupdf_text"
            with fitz.open(orig_path) as doc:
                limit = min(len(doc), max_pages) if max_pages else len(doc)
                for pno in range(limit):
                    pages_out.append({"page": pno + 1, "text": doc[pno].get_text("text") or ""})
                toc = doc.get_toc()
            payload = {
                "doc_id": doc_id, "sha256": sha, "title": title, "original_path": orig_path,
                "pages": len(pages_out), "toc": toc, "content": pages_out,
            }
            out_file.write_text(json.dumps(payload, ensure_ascii=False), encoding="utf-8")
        elif fmt in ("TXT", "CSV"):
            method = "plain_text"
            txt = pathlib.Path(orig_path).read_text(encoding="utf-8", errors="replace")
            payload = {"doc_id": doc_id, "sha256": sha, "title": title, "original_path": orig_path, "pages": 1, "content": [{"page": 1, "text": txt}]}
            out_file.write_text(json.dumps(payload, ensure_ascii=False), encoding="utf-8")
        else:
            raise ValueError(f"Format {fmt} requires external/Office converter or OCR pipeline (layer={layer}).")

        now = utc_now()
        con.execute(
            "INSERT OR REPLACE INTO extractions(sha256, document_id, extracted_path, method, page_count, ocr_pages, extracted_utc, milestone_tag) VALUES (?,?,?,?,?,?,?,?)",
            (sha, doc_id, str(out_file), method, len(pages_out) or 1, 0, now, milestone_tag),
        )
        con.execute("UPDATE documents SET extraction_status = 'extracted_text' WHERE sha256 = ? AND extraction_status NOT LIKE 'integrated_%'", (sha,))
        con.commit()
        return {"status": "extracted", "doc_id": doc_id, "sha256": sha, "extracted_path": str(out_file), "method": method, "pages": len(pages_out)}


def query_index(db_path: pathlib.Path, category: str | None, search: str | None, limit: int, canonical_only: bool) -> list[dict[str, Any]]:
    with contextlib.closing(sqlite3.connect(db_path)) as con:
        params: list[Any] = []
        joins = []
        wheres = []
        if canonical_only:
            wheres.append("d.duplicate_status = 'canonical'")
        if category:
            joins.append("JOIN document_categories dc ON dc.document_id = d.id JOIN categories c ON c.id = dc.category_id")
            wheres.append("LOWER(c.name) = LOWER(?)")
            params.append(category)
        if search:
            joins.append("JOIN documents_fts fts ON fts.doc_id = d.id")
            wheres.append("documents_fts MATCH ?")
            params.append(search)
        where_sql = ("WHERE " + " AND ".join(wheres)) if wheres else ""
        sql = f"""
            SELECT DISTINCT d.id, d.title, d.source_root, d.file_format, d.page_count,
                   d.publication_year, d.publisher_or_institution, d.scientific_relevance,
                   d.relevance_score, d.text_layer_status, d.original_path
            FROM documents d
            {' '.join(joins)}
            {where_sql}
            ORDER BY d.relevance_score DESC, COALESCE(d.page_count, 0) DESC, d.title
            LIMIT ?
        """
        params.append(limit)
        rows = con.execute(sql, params).fetchall()
        return [
            {
                "id": r[0], "title": r[1], "source_root": r[2], "format": r[3], "pages": r[4],
                "year": r[5], "publisher": r[6], "relevance": r[7], "score": r[8], "text_layer": r[9],
                "original_path": r[10],
            }
            for r in rows
        ]


def main() -> None:
    parser = argparse.ArgumentParser(description="MineralAtlas Permanent Scientific Resource Library Indexer (READ-ONLY).")
    parser.add_argument("--db", type=pathlib.Path, default=DEFAULT_DB_PATH)
    sub = parser.add_subparsers(dest="cmd", required=True)

    p_idx = sub.add_parser("index", help="Recursively index authorized roots in read-only mode.")
    p_idx.add_argument("--workers", type=int, default=8)
    p_idx.add_argument("--docs-only", action="store_true")

    sub.add_parser("summary", help="Regenerate JSON and Markdown inventory summaries.")

    p_q = sub.add_parser("query", help="Search the scientific library index.")
    p_q.add_argument("--category", default=None)
    p_q.add_argument("--search", default=None)
    p_q.add_argument("--limit", type=int, default=25)
    p_q.add_argument("--include-duplicates", action="store_true")

    p_ex = sub.add_parser("extract", help="Incrementally extract searchable text for a specific document ID.")
    p_ex.add_argument("--doc-id", type=int, required=True)
    p_ex.add_argument("--milestone", default="v0.7.0")
    p_ex.add_argument("--max-pages", type=int, default=None)

    args = parser.parse_args()
    if args.cmd == "index":
        res = index_roots(args.db, DEFAULT_AUTHORIZED_ROOTS, workers=args.workers, include_images=not args.docs_only)
        print("INDEX COMPLETE:", json.dumps(res))
        summary = generate_summary(args.db, args.db.parent)
        print("SUMMARY TOTALS:", json.dumps(summary["totals"]))
    elif args.cmd == "summary":
        summary = generate_summary(args.db, args.db.parent)
        print("SUMMARY TOTALS:", json.dumps(summary["totals"]))
    elif args.cmd == "query":
        hits = query_index(args.db, args.category, args.search, args.limit, canonical_only=not args.include_duplicates)
        print(json.dumps(hits, indent=2, ensure_ascii=False))
    elif args.cmd == "extract":
        res = extract_document_text(args.db, args.doc_id, milestone_tag=args.milestone, max_pages=args.max_pages)
        print(json.dumps(res, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
