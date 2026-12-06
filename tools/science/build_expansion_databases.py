#!/usr/bin/env python3
"""
Deterministic preparatory scientific & historical SQLite builder for upcoming MineralAtlas milestones:
  - v0.7.3: jewelry_history.sqlite (Jewelry History Atlas & Historical Diamond Cut Evolution)
  - v0.7.4: knowledge_maps.sqlite (Interactive Knowledge Map Explorer — parses all 12 owner Mermaid maps)
  - v0.7.5: trade_color_terms.sqlite (Gemstone Trade Color Terminology Atlas)

Staged strictly under `.local/expansion-staging-v073/` (gitignored; NOT bundled into v0.7.2 Build 27 APKs).
Preserves Farshid Roshanravan's authorship, separates original content from verified supplementary references,
never fabricates missing historical facts or probability percentages, and never assigns trade color terms from RGB.
"""

from __future__ import annotations

import argparse
import datetime
import json
import pathlib
import re
import sqlite3
from typing import Any


def _clean_mermaid_label(raw: str) -> tuple[str, str]:
    s = raw.strip()
    if s.startswith("root((") and s.endswith("))"):
        return s[6:-2].strip(), "root_circle"
    if s.startswith("((") and s.endswith("))"):
        return s[2:-2].strip(), "circle"
    if s.startswith("[") and s.endswith("]"):
        return s[1:-1].strip(), "rect"
    if s.startswith("(") and s.endswith(")"):
        return s[1:-1].strip(), "rounded"
    if s.startswith('"') and s.endswith('"') and len(s) >= 2:
        return s[1:-1].strip(), "quoted"
    return s, "default"


def _infer_canonical_link(label: str) -> tuple[str | None, str | None]:
    low = label.lower()
    if any(k in low for k in ("old mine", "old european", "rose cut", "table cut", "point cut", "step cut", "brilliant", "briolette", "asscher", "mazarin", "peruzzi")):
        return "CutLibrary", label
    if any(k in low for k in ("pigeon", "royal blue", "cornflower", "padparadscha", "paraiba", "paraíba", "mandarin", "jedi", "tsavorite", "imperial jade")):
        return "TradeColorTerm", label
    if any(k in low for k in ("pearl", "akoya", "south sea", "tahitian", "conch", "abalone", "nacre")):
        return "PearlLab", label
    if any(k in low for k in ("fancy color", "fancy diamond", "chameleon", "type iia", "type iib", "hpht", "cvd")):
        return "FancyDiamondLab", label
    if any(k in low for k in ("victorian", "georgian", "edwardian", "art deco", "art nouveau", "renaissance", "byzantine", "egypt", "persia", "ottoman", "mughal", "meiji", "qing")):
        return "JewelryPeriod", label
    if any(k in low for k in ("oil", "resin", "filler", "heat", "diffusion", "pleochroism", "asterism", "inclusion", "fluorescence")):
        return "Dictionary", label
    return None, None


def parse_mermaid_diagram(readme_text: str) -> tuple[str, list[dict[str, Any]]] | None:
    """CommonMark-compliant Mermaid extractor supporting both closed ``` and EOF-closed fences."""
    m = re.search(r"```mermaid[ \t]*\r?\n(.*?)(?:```|\Z)", readme_text, flags=re.S | re.I)
    if not m:
        return None
    raw_block = m.group(1)
    lines = [
        ln
        for ln in raw_block.splitlines()
        if ln.strip() and not ln.strip().startswith("%%") and not ln.strip().startswith("</details>")
    ]
    if not lines:
        return None
    header = lines[0].strip().lower()
    nodes: list[dict[str, Any]] = []

    if header.startswith("mindmap"):
        stack: list[tuple[int, int]] = []  # (indent, node_idx)
        sibling_counter: dict[int | None, int] = {}
        for ln in lines[1:]:
            indent = len(ln) - len(ln.lstrip(" "))
            label, shape = _clean_mermaid_label(ln)
            if not label:
                continue
            while stack and stack[-1][0] >= indent:
                stack.pop()
            parent_idx = stack[-1][1] if stack else None
            depth = len(stack)
            order = sibling_counter.get(parent_idx, 0)
            sibling_counter[parent_idx] = order + 1
            link_type, link_id = _infer_canonical_link(label)
            idx = len(nodes) + 1
            nodes.append({
                "local_idx": idx,
                "parent_idx": parent_idx,
                "depth": depth,
                "sibling_order": order,
                "label": label,
                "node_shape": shape,
                "date_range_label": None,
                "canonical_link_type": link_type,
                "canonical_link_id": link_id,
            })
            stack.append((indent, idx))
        return "mindmap", nodes

    if header.startswith("gantt"):
        root_idx = 1
        title = "Timeline"
        for ln in lines[1:]:
            if ln.strip().lower().startswith("title "):
                title = ln.strip()[6:].strip()
                break
        nodes.append({
            "local_idx": root_idx,
            "parent_idx": None,
            "depth": 0,
            "sibling_order": 0,
            "label": title,
            "node_shape": "root_timeline",
            "date_range_label": None,
            "canonical_link_type": None,
            "canonical_link_id": None,
        })
        current_section_idx = root_idx
        sec_order = 0
        item_order = 0
        for ln in lines[1:]:
            s = ln.strip()
            if s.lower().startswith(("dateformat", "title ", "axisformat")):
                continue
            if s.lower().startswith("section "):
                sec_label = s[8:].strip()
                current_section_idx = len(nodes) + 1
                nodes.append({
                    "local_idx": current_section_idx,
                    "parent_idx": root_idx,
                    "depth": 1,
                    "sibling_order": sec_order,
                    "label": sec_label,
                    "node_shape": "section",
                    "date_range_label": None,
                    "canonical_link_type": None,
                    "canonical_link_id": None,
                })
                sec_order += 1
                item_order = 0
            elif ":" in s:
                item_label, meta = s.split(":", 1)
                years = re.findall(r"\b\d{4}\b", meta)
                date_lbl = f"{years[0]}–{years[-1]}" if len(years) >= 2 else (years[0] if years else None)
                link_type, link_id = _infer_canonical_link(item_label.strip())
                nodes.append({
                    "local_idx": len(nodes) + 1,
                    "parent_idx": current_section_idx,
                    "depth": 2,
                    "sibling_order": item_order,
                    "label": item_label.strip(),
                    "node_shape": "milestone",
                    "date_range_label": date_lbl,
                    "canonical_link_type": link_type,
                    "canonical_link_id": link_id,
                })
                item_order += 1
        return "timeline_gantt", nodes

    return None


def build_knowledge_maps_db(out_path: pathlib.Path, github_docs: dict[str, Any]) -> dict[str, Any]:
    out_path.parent.mkdir(parents=True, exist_ok=True)
    if out_path.exists():
        out_path.unlink()

    conn = sqlite3.connect(str(out_path))
    conn.execute("PRAGMA foreign_keys = ON")
    conn.executescript(
        """
        CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
        CREATE TABLE knowledge_maps (
            id TEXT PRIMARY KEY,
            slug TEXT NOT NULL UNIQUE,
            title TEXT NOT NULL,
            author TEXT NOT NULL,
            publication_repo TEXT NOT NULL,
            publication_url TEXT NOT NULL,
            diagram_type TEXT NOT NULL,
            category TEXT NOT NULL,
            license_note TEXT NOT NULL,
            node_count INTEGER NOT NULL,
            max_depth INTEGER NOT NULL
        );
        CREATE TABLE map_nodes (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            map_id TEXT NOT NULL REFERENCES knowledge_maps(id) ON DELETE CASCADE,
            parent_node_id INTEGER REFERENCES map_nodes(id) ON DELETE CASCADE,
            depth INTEGER NOT NULL,
            sibling_order INTEGER NOT NULL,
            label TEXT NOT NULL,
            node_shape TEXT NOT NULL,
            date_range_label TEXT,
            canonical_link_type TEXT,
            canonical_link_id TEXT
        );
        CREATE VIRTUAL TABLE map_fts USING fts4(map_id, node_id, label, canonical_link_type);
        """
    )

    category_map = {
        "jewelry-history-timeline": "Jewelry History",
        "Gemstone-Color-Terms": "Trade Color Terminology",
        "Power-of-Provenance-Story-Origin-Paperwork-That-Move-Prices": "Provenance & Valuation",
        "Dealer-s-Guide-to-Emerald-Fillers-2025": "Gemstone Treatments",
        "Emerald-Enigma-The-Straightforward-Buyer-s-Guide": "Gemological Guides",
        "Sapphire-Field-Manual-Color-Cut-Treatment-Truth": "Gemological Guides",
        "The-Ruby-Buyer-s-Field-Guide": "Gemological Guides",
        "Lab-Grown-Diamond-Strategies-2025": "Diamond Screening & Industry",
        "diamond-dilemma": "Diamond Screening & Industry",
        "diamond-grading-shift": "Diamond Grading & Standards",
        "Smartphone-Gem-Photo-Manual-2025": "Examination & Photography",
        "jewelry-client-psychology-and-dealer-strategy": "Trade & Consultation",
    }

    total_maps = 0
    total_nodes = 0
    linked_nodes = 0

    for repo_name, rec in sorted(github_docs.items()):
        readme = rec.get("files", {}).get("README.md", "")
        parsed = parse_mermaid_diagram(readme)
        if not parsed:
            continue
        diagram_type, nodes = parsed
        if not nodes:
            continue
        h1 = re.search(r"^#\s+(.+)$", readme, flags=re.M)
        title = h1.group(1).strip() if h1 else repo_name
        slug = re.sub(r"[^a-z0-9]+", "_", repo_name.lower()).strip("_")
        map_id = f"kmap_{slug}"
        max_depth = max(n["depth"] for n in nodes) + 1
        lic = "CC BY-NC 4.0 (owner-authored; verify before Apache-2.0 public release)" if "CC BY-NC 4.0" in readme else (
            rec.get("license") or "Original work by Farshid Roshanravan (owner-authorized for MineralAtlas)"
        )

        conn.execute(
            """INSERT INTO knowledge_maps
               (id, slug, title, author, publication_repo, publication_url, diagram_type, category, license_note, node_count, max_depth)
               VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
            (
                map_id,
                slug,
                title,
                "Farshid Roshanravan",
                repo_name,
                rec.get("url", f"https://github.com/roshanravan/{repo_name}"),
                diagram_type,
                category_map.get(repo_name, "Gemology & Jewelry"),
                lic,
                len(nodes),
                max_depth,
            ),
        )
        local_to_db: dict[int, int] = {}
        for n in nodes:
            parent_db = local_to_db.get(n["parent_idx"]) if n["parent_idx"] is not None else None
            cur = conn.execute(
                """INSERT INTO map_nodes
                   (map_id, parent_node_id, depth, sibling_order, label, node_shape, date_range_label, canonical_link_type, canonical_link_id)
                   VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                (
                    map_id,
                    parent_db,
                    n["depth"],
                    n["sibling_order"],
                    n["label"],
                    n["node_shape"],
                    n["date_range_label"],
                    n["canonical_link_type"],
                    n["canonical_link_id"],
                ),
            )
            db_id = cur.lastrowid
            local_to_db[n["local_idx"]] = db_id
            conn.execute(
                "INSERT INTO map_fts (map_id, node_id, label, canonical_link_type) VALUES (?, ?, ?, ?)",
                (map_id, str(db_id), n["label"], n["canonical_link_type"] or ""),
            )
            total_nodes += 1
            if n["canonical_link_type"]:
                linked_nodes += 1
        total_maps += 1

    conn.execute("INSERT INTO meta VALUES ('schema_version', '1')")
    conn.execute("INSERT INTO meta VALUES ('built_utc', ?)", (datetime.datetime.now(datetime.timezone.utc).isoformat(),))
    conn.commit()
    ok = conn.execute("PRAGMA integrity_check").fetchone()[0]
    fk = conn.execute("PRAGMA foreign_key_check").fetchall()
    conn.close()
    assert ok == "ok" and not fk
    return {"maps": total_maps, "nodes": total_nodes, "canonical_linked_nodes": linked_nodes, "size_bytes": out_path.stat().st_size}


def build_jewelry_history_db(out_path: pathlib.Path, timeline_readme: str) -> dict[str, Any]:
    out_path.parent.mkdir(parents=True, exist_ok=True)
    if out_path.exists():
        out_path.unlink()

    conn = sqlite3.connect(str(out_path))
    conn.execute("PRAGMA foreign_keys = ON")
    conn.executescript(
        """
        CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
        CREATE TABLE sources (
            id TEXT PRIMARY KEY,
            title TEXT NOT NULL,
            author TEXT NOT NULL,
            year TEXT NOT NULL,
            source_tier TEXT NOT NULL,
            license_status TEXT NOT NULL
        );
        CREATE TABLE periods (
            id TEXT PRIMARY KEY,
            name TEXT NOT NULL,
            taxonomy_type TEXT NOT NULL,
            region_group TEXT NOT NULL,
            date_display TEXT NOT NULL,
            start_year INTEGER,
            end_year INTEGER,
            summary TEXT NOT NULL,
            is_mourning_relevant INTEGER NOT NULL DEFAULT 0,
            source_id TEXT NOT NULL REFERENCES sources(id)
        );
        CREATE TABLE period_traits (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            period_id TEXT NOT NULL REFERENCES periods(id) ON DELETE CASCADE,
            trait_category TEXT NOT NULL,
            trait_value TEXT NOT NULL,
            typicality TEXT NOT NULL DEFAULT 'common'
        );
        CREATE TABLE period_relations (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            from_period_id TEXT NOT NULL REFERENCES periods(id) ON DELETE CASCADE,
            to_period_id TEXT NOT NULL REFERENCES periods(id) ON DELETE CASCADE,
            relation_type TEXT NOT NULL,
            explanation TEXT NOT NULL
        );
        CREATE TABLE makers_houses (
            id TEXT PRIMARY KEY,
            name TEXT NOT NULL,
            country TEXT NOT NULL,
            active_period TEXT NOT NULL,
            signature_techniques TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES sources(id)
        );
        CREATE VIRTUAL TABLE history_fts USING fts4(entity_type, entity_id, title, body);
        """
    )

    sources = [
        ("roshanravan_jht", "The Enduring Allure: A Master Timeline of Jewelry Through the Ages", "Farshid Roshanravan", "2025", "owner_original", "Owner-authored original educational resource"),
        ("clifford_smith_1908", "Jewellery", "H. Clifford Smith", "1908", "public_domain_classic", "US Public Domain (Pre-1930)"),
        ("evans_1921", "English Jewellery from the Fifth Century A.D. to 1800", "Joan Evans", "1921", "public_domain_classic", "US Public Domain (Pre-1930)"),
        ("marshall_1911", "Catalogue of the Jewellery, Greek, Etruscan, and Roman, in the British Museum", "F. H. Marshall", "1911", "public_domain_classic", "US Public Domain (Pre-1930)"),
        ("campbell_1867", "Self-Instructor in the Art of Hair Work", "Mark Campbell", "1867", "public_domain_classic", "US Public Domain (Pre-1930)"),
        ("castellani_1871", "Gems: Notes and Extracts", "Augusto Castellani", "1871", "public_domain_classic", "US Public Domain (Pre-1930)"),
    ]
    conn.executemany("INSERT INTO sources VALUES (?, ?, ?, ?, ?, ?)", sources)

    # Parse every <details><summary>...</summary>...</details> block from jewelry-history-timeline/README.md
    current_h2 = "General"
    period_count = 0
    trait_count = 0
    seen_ids: set[str] = set()

    # Walk sections cleanly (note: [^\r\n]+ prevents DOTALL from swallowing the rest of the file)
    section_re = re.compile(r"^(##\s+[^\r\n]+)$|<details>\s*<summary>(.*?)</summary>(.*?)</details>", flags=re.M | re.S | re.I)
    for m in section_re.finditer(timeline_readme):
        if m.group(1):
            current_h2 = m.group(1).lstrip("#").strip()
            continue
        raw_title = re.sub(r"<[^>]+>", "", m.group(2)).strip()
        body = re.sub(r"<[^>]+>", "", m.group(3)).strip()
        if not raw_title or not body:
            continue
        slug = re.sub(r"[^a-z0-9]+", "_", raw_title.lower()).strip("_")
        if slug in seen_ids:
            continue
        seen_ids.add(slug)

        # Extract date display if parenthesized
        dm = re.search(r"\(([^)]*(?:BCE|CE|\d{3,4}|Present|present|c\.)[^)]*)\)", raw_title)
        date_display = dm.group(1).strip() if dm else current_h2
        clean_name = re.sub(r"\s*\([^)]*\)\s*$", "", raw_title).strip() or raw_title

        is_global = "parallel global" in current_h2.lower()
        is_movement = "artistic movement" in current_h2.lower() or any(
            w in clean_name.lower() for w in ("baroque", "rococo", "neoclassical", "art deco", "art nouveau", "arts & crafts", "modernist", "postmodern")
        )
        is_revival = "revival" in clean_name.lower() or "revival" in current_h2.lower()
        taxonomy = (
            "global_tradition" if is_global else
            "revival_style" if is_revival else
            "artistic_movement" if is_movement else
            "political_era"
        )
        region = clean_name if is_global else ("Ancient Near East & Mediterranean" if "ancient" in current_h2.lower() else "Europe & North America")

        # Parse numeric years conservatively where explicit
        years = re.findall(r"(\d{3,5})\s*(BCE|CE)?", date_display, flags=re.I)
        start_y = None
        end_y = None
        if years:
            y0, era0 = int(years[0][0]), years[0][1].upper()
            start_y = -y0 if era0 == "BCE" or ("BCE" in date_display.upper() and y0 > 500 and len(years) == 2 and "CE" not in date_display.upper()) else y0
            if len(years) >= 2:
                y1, era1 = int(years[-1][0]), years[-1][1].upper()
                end_y = -y1 if era1 == "BCE" else y1
            elif "present" in date_display.lower():
                end_y = 2026

        mourning = 1 if any(w in (raw_title + " " + body).lower() for w in ("mourning", "jet", "hairwork", "hair work", "sentimental", "memento mori")) else 0
        summary_lines = [ln.lstrip("-•* ").strip() for ln in body.splitlines() if ln.strip()]
        summary = " · ".join(summary_lines[:6])[:900]

        conn.execute(
            """INSERT INTO periods (id, name, taxonomy_type, region_group, date_display, start_year, end_year, summary, is_mourning_relevant, source_id)
               VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
            (slug, clean_name, taxonomy, region, date_display, start_y, end_y, summary, mourning, "roshanravan_jht"),
        )
        conn.execute(
            "INSERT INTO history_fts (entity_type, entity_id, title, body) VALUES (?, ?, ?, ?)",
            ("period", slug, f"{clean_name} ({date_display})", summary),
        )
        period_count += 1

        # Extract bullet traits conservatively without inventing values
        for ln in summary_lines:
            low = ln.lower()
            cat = (
                "diamond_cut" if any(k in low for k in ("cut", "rose", "old mine", "old european", "baguette", "step-cut", "table cut", "point cut", "brilliant")) else
                "enameling" if "enamel" in low or "cloisonn" in low or "plique" in low or "guilloch" in low else
                "setting" if any(k in low for k in ("set", "foil", "collet", "millegrain", "pavé", "pave", "bezel", "prong", "channel", "invisible")) else
                "metal_alloy" if any(k in low for k in ("gold", "platinum", "silver", "bronze", "copper", "steel", "pinchbeck", "palladium")) else
                "motif" if any(k in low for k in ("motif", "floral", "geometric", "scarab", "serpent", "garland", "bow", "insect", "dragon", "crescent")) else
                "characteristic"
            )
            conn.execute(
                "INSERT INTO period_traits (period_id, trait_category, trait_value, typicality) VALUES (?, ?, ?, ?)",
                (slug, cat, ln[:220], "common"),
            )
            trait_count += 1

    # Seed verified factual historical houses (strictly factual, zero copyrighted logos)
    houses = [
        ("house_castellani", "Castellani", "Italy", "1814–1930", "Archaeological Revival Etruscan granulation, micromosaics & ancient goldsmithing", "castellani_1871"),
        ("house_giuliano", "Carlo & Arthur Giuliano", "United Kingdom / Italy", "1860–1914", "Renaissance & Archaeological Revival polychrome enameling and wirework", "clifford_smith_1908"),
        ("house_tiffany", "Tiffany & Co.", "United States", "1837–Present", "Six-prong Tiffany setting (1886), American gemstones, Art Nouveau & Mid-Century", "roshanravan_jht"),
        ("house_lalique", "René Lalique", "France", "1885–1912 (Jewelry)", "Art Nouveau plique-à-jour enamel, horn, carved glass, flora & fauna motifs", "roshanravan_jht"),
        ("house_faberge", "House of Fabergé", "Russia", "1842–1918", "Imperial Russian guilloché enamel, hardstone carvings & Imperial Easter Eggs", "roshanravan_jht"),
        ("house_cartier", "Cartier", "France", "1847–Present", "Belle Époque platinum garland style, Art Deco Tutti Frutti & Panthère", "roshanravan_jht"),
        ("house_vca", "Van Cleef & Arpels", "France", "1906–Present", "Mystery Set (patented 1933), Art Deco minaudières & Retro Zip necklace", "roshanravan_jht"),
        ("house_boucheron", "Boucheron", "France", "1858–Present", "Place Vendôme high jewelry, Question Mark necklace & plique-à-jour enamel", "roshanravan_jht"),
    ]
    conn.executemany("INSERT INTO makers_houses VALUES (?, ?, ?, ?, ?, ?)", houses)
    for h in houses:
        conn.execute(
            "INSERT INTO history_fts (entity_type, entity_id, title, body) VALUES (?, ?, ?, ?)",
            ("house", h[0], h[1], f"{h[2]} ({h[3]}): {h[4]}"),
        )

    conn.execute("INSERT INTO meta VALUES ('schema_version', '1')")
    conn.execute("INSERT INTO meta VALUES ('built_utc', ?)", (datetime.datetime.now(datetime.timezone.utc).isoformat(),))
    conn.commit()
    ok = conn.execute("PRAGMA integrity_check").fetchone()[0]
    fk = conn.execute("PRAGMA foreign_key_check").fetchall()
    conn.close()
    assert ok == "ok" and not fk
    return {"periods": period_count, "traits": trait_count, "houses": len(houses), "size_bytes": out_path.stat().st_size}


def build_trade_color_terms_db(out_path: pathlib.Path) -> dict[str, Any]:
    out_path.parent.mkdir(parents=True, exist_ok=True)
    if out_path.exists():
        out_path.unlink()

    conn = sqlite3.connect(str(out_path))
    conn.execute("PRAGMA foreign_keys = ON")
    conn.executescript(
        """
        CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
        CREATE TABLE sources (
            id TEXT PRIMARY KEY,
            title TEXT NOT NULL,
            author_or_institution TEXT NOT NULL,
            year TEXT NOT NULL
        );
        CREATE TABLE trade_color_terms (
            id TEXT PRIMARY KEY,
            term TEXT NOT NULL,
            gemstone_species TEXT NOT NULL,
            commercial_usage TEXT NOT NULL,
            scientific_description TEXT NOT NULL,
            historical_usage TEXT NOT NULL,
            laboratory_criteria_json TEXT NOT NULL,
            geographic_associations TEXT NOT NULL,
            origin_limitations TEXT NOT NULL,
            treatment_considerations TEXT NOT NULL,
            canonical_link_type TEXT,
            canonical_link_id TEXT,
            source_ids_json TEXT NOT NULL
        );
        CREATE VIRTUAL TABLE trade_color_fts USING fts4(term_id, term, gemstone_species, body);
        """
    )

    sources = [
        ("roshanravan_gct", "Distinguishing the Extraordinary: Trade Color Terms in Gemstones", "Farshid Roshanravan", "2025"),
        ("ssef_2017", "SSEF Criteria for Pigeon Blood Ruby and Royal Blue Sapphire", "SSEF Swiss Gemmological Institute", "2017"),
        ("ssef_ggl_2015", "Harmonization of Pigeon Blood & Royal Blue Criteria", "SSEF & Gübelin Gem Lab", "2015"),
        ("grs_2015", "The Making of a Brand: GRS-Type Pigeon's Blood", "GRS GemResearch Swisslab", "2015"),
        ("lmhc_2025", "LMHC Information Sheets & Harmonization Updates", "Laboratory Manual Harmonisation Committee", "2004–2025"),
        ("gia_gg", "Gems & Gemology Monographs (Kashmir, Padparadscha, Paraíba)", "GIA", "1983–2025"),
    ]
    conn.executemany("INSERT INTO sources VALUES (?, ?, ?, ?)", sources)

    terms = [
        (
            "pigeon_blood", "Pigeon's Blood", "Ruby (Corundum)",
            "Top-tier commercial designation commanding strong trade premiums for vivid red rubies.",
            "Vivid saturated red to slightly purplish red corundum with strong red UV fluorescence (chromium-rich, low iron) enhancing face-up brightness.",
            "Historically associated with finest Mogok (Myanmar/Burma) marble-hosted rubies.",
            json.dumps({
                "SSEF_Gubelin": "Harmonized 2015: vivid red within masterstone range, strong fluorescence, NO heat treatment allowed.",
                "GIA": "Color callout only (not tied to Burma origin); allows standard heat if no foreign residue, requires vivid red.",
                "GRS": "GRS-type Pigeon's Blood distinguishes unheated vs. heated ('vivid red') and applies to multiple origins including Mozambique.",
                "AGL": "Historically avoids poetic trade color callouts on standard reports.",
            }),
            "Historically Mogok (Myanmar); modern stones also from Mozambique, Vietnam, Tajikistan, Madagascar.",
            "Color callout NEVER proves Burmese or any other geographic origin; origin requires independent inclusion, trace-element (LA-ICP-MS) and spectroscopic testing.",
            "SSEF & Gübelin strictly require NO indications of heating; lead-glass filling or beryllium diffusion disqualifies the term across all major labs.",
            "ColorReference", "Ruby", json.dumps(["roshanravan_gct", "ssef_2017", "ssef_ggl_2015", "grs_2015"]),
        ),
        (
            "royal_blue", "Royal Blue", "Blue Sapphire (Corundum)",
            "High-prestige trade term for deeply saturated, rich velvety blue sapphires.",
            "Vivid, medium-dark to dark saturated pure blue to slightly violetish blue corundum driven by Fe2+–Ti4+ intervalence charge transfer.",
            "Traditional trade benchmark for top Burmese/Ceylon-style rich deep blue sapphires.",
            json.dumps({
                "SSEF_Gubelin": "Harmonized 2015: narrow vivid deep blue window; unheated required for top-tier callout at SSEF/Gübelin.",
                "GRS": "Used for vivid deep blue sapphires (both unheated and heated disclosed separately).",
                "GIA": "Auxiliary trade-term callout based on color range, separate from geographic origin.",
            }),
            "Historically Myanmar (Burma), Sri Lanka (Ceylon), Madagascar, Kashmir.",
            "Royal Blue describes color appearance only and NEVER implies Burmese or Kashmir origin.",
            "Labs differ on whether standard heat treatment is permitted; lattice diffusion (Ti/Be) disqualifies the designation.",
            "ColorReference", "Sapphire", json.dumps(["roshanravan_gct", "ssef_2017", "ssef_ggl_2015"]),
        ),
        (
            "cornflower_blue", "Cornflower Blue", "Blue Sapphire (Corundum)",
            "Evocative trade term for bright, medium-toned velvety pure blue sapphires without overly dark extinction.",
            "Medium to medium-strong vivid pure blue corundum with high brightness and fine light scattering (often associated with delicate silk).",
            "Classic comparison to Centaurea cyanus petals, traditionally linked with fine Kashmir and Sri Lankan sapphires.",
            json.dumps({
                "GRS_Gubelin": "Used as a distinct slightly lighter, brighter vivid-blue lane compared to darker Royal Blue.",
                "GIA": "Not a mandatory primary grade; descriptive trade term only.",
            }),
            "Traditionally Kashmir and Sri Lanka; also seen in Madagascar and Montana.",
            "Does NOT prove Kashmir or Ceylon geographic origin; appearance overlaps across multiple deposits.",
            "Standard heat treatment disclosure varies by lab; diffusion or fracture filling disqualifies.",
            "ColorReference", "Sapphire", json.dumps(["roshanravan_gct", "gia_gg"]),
        ),
        (
            "kashmir_blue", "Kashmir Blue", "Blue Sapphire (Corundum)",
            "Historic benchmark term — strictly a geographic origin when used accurately, often misused in trade as a color shorthand.",
            "Velvety, slightly sleepy vivid medium-dark blue resulting from microscopic exsolved silk/cloud bands scattering light softly.",
            "1881 Paddar Valley (Jammu & Kashmir, India) high-altitude deposit.",
            json.dumps({
                "All_Major_Labs": "Kashmir is a GEOGRAPHIC ORIGIN determination (inclusions, zoning, trace-element chemistry), NOT a color-only grade.",
                "CIBJO_LMHC": "Using 'Kashmir' solely to describe a blue color on non-Kashmir stones is misleading.",
            }),
            "Paddar Valley, Jammu & Kashmir (India).",
            "NEVER apply 'Kashmir' based on color appearance alone; Madagascar and Sri Lankan sapphires can mimic the velvety appearance.",
            "Authentic classic Kashmir sapphires are predominantly unheated; heating alters signature silk clouds.",
            "ColorReference", "Sapphire", json.dumps(["roshanravan_gct", "gia_gg"]),
        ),
        (
            "padparadscha", "Padparadscha", "Pinkish-Orange Sapphire (Corundum)",
            "Rare, prized commercial term for delicate lotus-blossom pinkish-orange to orangy-pink sapphires.",
            "Delicate pastel to medium-vivid blend of pink (Cr3+) and orange (Fe3+ / trapped-hole centers) with balanced hue and no brown/gray masking.",
            "Derived from Sinhalese 'padmaraga' (lotus blossom), historically discovered in Sri Lanka.",
            json.dumps({
                "LMHC": "Information Sheet #4: harmonized definition requiring delicate pink-orange blend, natural color, excluding Be-diffused or irradiated unstable orange.",
                "GIA_SSEF_Gubelin": "Strictly excludes beryllium-diffused stones and requires stability check (photochromic fade test).",
            }),
            "Historically Sri Lanka; also Madagascar, Tanzania (Tunduru), Vietnam.",
            "LMHC explicitly states Padparadscha is a color variety term, NOT restricted to Sri Lankan origin.",
            "Beryllium lattice diffusion strictly disqualifies; unstable irradiation-induced orange must be tested via fade/stability protocol.",
            "ColorReference", "Sapphire", json.dumps(["roshanravan_gct", "lmhc_2025", "gia_gg"]),
        ),
        (
            "paraiba", "Paraíba", "Cuprian Elbaite / Liddicoatite Tourmaline",
            "High-value trade designation for vivid electric neon blue, green-blue, and turquoise copper-bearing tourmalines.",
            "Color caused by Cu2+ (copper) with Mn2+/Mn3+ producing intense neon blue-to-green absorption spectra.",
            "Discovered 1989 at São José da Batalha, Paraíba State, Brazil; later found in Rio Grande do Norte (Brazil), Nigeria (2001), and Mozambique (2005).",
            json.dumps({
                "LMHC": "Information Sheet #6: defines 'Paraíba tourmaline' as copper- and manganese-bearing blue/greenish-blue/violetish-blue elbaite regardless of geographic origin.",
                "SSEF_Gubelin_GIA": "Require confirmed Cu presence (EDXRF / LA-ICP-MS) and issue separate geographic origin determination (Brazil vs. Mozambique vs. Nigeria).",
            }),
            "Brazil (Paraíba & Rio Grande do Norte), Mozambique, Nigeria.",
            "LMHC 'Paraíba' is a composition-and-color variety term, NOT proof of Brazilian origin — Brazilian origin commands a separate premium and requires LA-ICP-MS chemistry.",
            "Low-temperature heating is common to reduce Mn3+ purple/violet tones and enhance Cu2+ neon blue; must be disclosed when detected.",
            "ColorReference", "Tourmaline", json.dumps(["roshanravan_gct", "lmhc_2025", "gia_gg"]),
        ),
        (
            "mandarin", "Mandarin", "Spessartine Garnet",
            "Commercial name for bright, vivid pure orange to slightly yellowish-orange spessartine garnet.",
            "High-manganese (Mn2+) spessartine with low iron (almandine component) avoiding brownish/reddish darkening.",
            "Coined in the 1990s for vivid bright orange spessartines discovered along the Kunene River, Namibia.",
            json.dumps({
                "Trade_Labs": "Commercial variety/color descriptor; not a formal IMA mineral species name.",
            }),
            "Originally Kunene River (Namibia); also Nigeria, Mozambique, Madagascar, Tanzania.",
            "Does NOT prove Namibian origin; vivid low-iron spessartines occur in Nigeria and East Africa.",
            "Spessartine garnet is generally untreated.",
            "ColorReference", "Garnet", json.dumps(["roshanravan_gct"]),
        ),
        (
            "santa_maria", "Santa Maria", "Aquamarine (Beryl)",
            "Prestigious trade term for unusually saturated deep sky-to-royal blue aquamarine.",
            "Fe2+/Fe3+ chromophores in beryl yielding rich saturated blue rather than typical pale pastel greenish-blue.",
            "Named after the historic Santa Maria de Itabira mine in Minas Gerais, Brazil.",
            json.dumps({
                "Trade_Labs": "Descriptive trade color benchmark; sometimes extended as 'Santa Maria Africana' for Mozambique stones.",
            }),
            "Historically Minas Gerais (Brazil); deep-blue aquamarines also mined in Mozambique and Madagascar.",
            "Color saturation alone never proves Santa Maria de Itabira geographic provenance.",
            "Gentle heat treatment (~400°C) is routine to remove greenish components and is generally undetectable.",
            "ColorReference", "Beryl", json.dumps(["roshanravan_gct"]),
        ),
        (
            "jedi", "Jedi", "Spinel",
            "Modern trade nickname for exceptionally bright, neon-like pinkish-red spinel devoid of dark iron-induced extinction.",
            "Chromium-dominant, ultra-low-iron MgAl2O4 spinel with vivid red fluorescence and minimal dark overtone.",
            "Popularized in the 2000s by gemologist Vincent Pardieu for bright Burmese spinels from Man Sin & Namya ('untouched by the dark side').",
            json.dumps({
                "Trade_Labs": "Informal trade/collector term; major labs report natural vivid pink-red spinel with separate origin.",
            }),
            "Man Sin and Namya (Myanmar/Burma); bright neon spinels also occur in Mahenge (Tanzania) and Vietnam.",
            "Bright neon appearance alone does not establish Man Sin/Namya origin without inclusion/chemical testing.",
            "Authentic top spinels are unheated; synthetic flame-fusion/flux spinels must be ruled out via RI, inclusions & PL/Raman.",
            "ColorReference", "Spinel", json.dumps(["roshanravan_gct"]),
        ),
        (
            "tsavorite", "Tsavorite", "Green Grossular Garnet",
            "Universally accepted commercial variety name for vivid vanadium/chromium-bearing green grossular garnet.",
            "Ca3Al2(SiO4)3 colored by V3+ (and minor Cr3+); isotropic (singly refractive, RI ~1.740), bright green to yellowish-green.",
            "Named in 1974 by Henry Platt (Tiffany & Co.) after Tsavo National Park near Campbell Bridges' Kenyan discovery.",
            json.dumps({
                "CIBJO_Labs": "Accepted variety name for green grossular garnet colored by vanadium/chromium.",
            }),
            "Kenya (Tsavo/Taita-Taveta), Tanzania (Merelani), Madagascar.",
            "Variety name applies to all East African & Malagasy deposits; does not specify Kenya vs. Tanzania.",
            "Tsavorite is routinely untreated.",
            "ColorReference", "Garnet", json.dumps(["roshanravan_gct"]),
        ),
        (
            "imperial_jade_topaz", "Imperial (Jadeite & Topaz)", "Jadeite Jade / Topaz",
            "Two distinct pinnacle trade designations: 'Imperial Jade' (vivid emerald-green translucent jadeite) and 'Imperial Topaz' (reddish-orange to golden-pink natural topaz).",
            "Imperial Jadeite: Cr3+-colored fine-grained translucent jadeite (Type A untreated). Imperial Topaz: natural golden-orange to pinkish-red OH-rich topaz.",
            "Imperial Jade rooted in Qing Dynasty China; Imperial Topaz associated with Ouro Preto (Minas Gerais, Brazil) & 19th-c. Russian Imperial court.",
            json.dumps({
                "LMHC_CIBJO": "Jadeite must be Type A (untreated — no bleaching/polymer/dye). Topaz definitions vary slightly between golden-orange vs. strictly pinkish-orange.",
            }),
            "Jadeite: Myanmar (Hpakan). Topaz: Ouro Preto (Brazil), historically Urals (Russia).",
            "Color alone cannot separate natural Imperial Jadeite from B/C-treated jadeite or distinguish Brazilian vs. Pakistani pink-orange topaz.",
            "Polymer impregnation (Type B) or dyeing (Type C) disqualifies Imperial Jade; irradiation/coating must be excluded for Imperial Topaz.",
            "ColorReference", "Jadeite", json.dumps(["roshanravan_gct", "lmhc_2025"]),
        ),
        (
            "neon", "Neon / Electric", "Paraíba Tourmaline, Spinel & Apatite",
            "Informal trade intensity descriptor emphasizing unusually luminous, glowing face-up color saturation.",
            "High optical transmission in narrow spectral bands combined with strong chromophore contrast or fluorescence (e.g., Cu2+ in Paraíba, Cr3+ in Mahenge spinel).",
            "Modern 1990s–2000s trade terminology driven by Paraíba tourmaline and Mahenge spinel discoveries.",
            json.dumps({
                "Trade_Labs": "Non-standardized descriptive trade adjective; never an official GIA/SSEF/CIBJO grade.",
            }),
            "Associated with Paraíba (Brazil/Mozambique), Mahenge (Tanzania), Luc Yen (Vietnam).",
            "Purely descriptive visual impression; carries zero geographic origin implication.",
            "Check carefully for synthetic spinel, blue apatite simulants, or coated/diffused stones.",
            "ColorReference", "Tourmaline", json.dumps(["roshanravan_gct"]),
        ),
        (
            "peacock", "Peacock", "Black-Lipped Cultured Pearl (Pinctada margaritifera)",
            "Most coveted commercial color descriptor for Tahitian cultured pearls.",
            "Dark gray-to-black bodycolor overlaid by vivid greenish-pink/rose/purple iridescent overtone & orient produced by thin-film interference in aragonite nacre.",
            "Classic Tahitian pearl trade benchmark from French Polynesia.",
            json.dumps({
                "GIA_CIBJO": "GIA records bodycolor (e.g., Dark Gray/Black) + specific overtones (Green, Rose/Pink) & orient rather than relying solely on 'Peacock' trade shorthand.",
            }),
            "French Polynesia (Tahiti / Tuamotu Archipelago), Cook Islands, Fiji.",
            "Trade color appearance does not distinguish French Polynesian vs. Cook Islands/Fiji farms or natural vs. dyed black pearls.",
            "Must verify natural color vs. dyeing/silver-nitrate or irradiation treatments (UV-Vis, fluorescence & drill-hole inspection).",
            "PearlLab", "subtool:color|Peacock", json.dumps(["roshanravan_gct"]),
        ),
    ]

    conn.executemany(
        """INSERT INTO trade_color_terms
           (id, term, gemstone_species, commercial_usage, scientific_description, historical_usage,
            laboratory_criteria_json, geographic_associations, origin_limitations, treatment_considerations,
            canonical_link_type, canonical_link_id, source_ids_json)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
        terms,
    )
    for t in terms:
        conn.execute(
            "INSERT INTO trade_color_fts (term_id, term, gemstone_species, body) VALUES (?, ?, ?, ?)",
            (t[0], t[1], t[2], f"{t[3]} {t[4]} {t[5]} {t[7]}"),
        )

    conn.execute("INSERT INTO meta VALUES ('schema_version', '1')")
    conn.execute("INSERT INTO meta VALUES ('built_utc', ?)", (datetime.datetime.now(datetime.timezone.utc).isoformat(),))
    conn.commit()
    ok = conn.execute("PRAGMA integrity_check").fetchone()[0]
    fk = conn.execute("PRAGMA foreign_key_check").fetchall()
    conn.close()
    assert ok == "ok" and not fk
    return {"terms": len(terms), "sources": len(sources), "size_bytes": out_path.stat().st_size}


def build_all(out_dir: pathlib.Path, github_snapshot: pathlib.Path) -> dict[str, Any]:
    github_docs = json.loads(github_snapshot.read_text(encoding="utf-8"))
    timeline_readme = github_docs.get("jewelry-history-timeline", {}).get("files", {}).get("README.md", "")
    summary = {
        "knowledge_maps": build_knowledge_maps_db(out_dir / "knowledge_maps.sqlite", github_docs),
        "jewelry_history": build_jewelry_history_db(out_dir / "jewelry_history.sqlite", timeline_readme),
        "trade_color_terms": build_trade_color_terms_db(out_dir / "trade_color_terms.sqlite"),
    }
    (out_dir / "expansion_build_summary.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")
    return summary


def main() -> int:
    parser = argparse.ArgumentParser(description="Build preparatory v0.7.3-v0.7.5 SQLite databases locally.")
    parser.add_argument(
        "--out-dir",
        type=pathlib.Path,
        default=pathlib.Path(".local/expansion-staging-v073"),
    )
    parser.add_argument(
        "--github-snapshot",
        type=pathlib.Path,
        default=pathlib.Path(".local/scientific-resources/owner-github-snapshot/github_full_docs.json"),
    )
    args = parser.parse_args()
    summary = build_all(args.out_dir, args.github_snapshot)
    print(json.dumps(summary, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
