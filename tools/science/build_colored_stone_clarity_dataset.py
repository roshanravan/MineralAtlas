#!/usr/bin/env python3
"""
Builds the MineralAtlas v0.8.2 Colored Gemstone Clarity, Cutting Quality &
Clean-Room Inclusion Plotting dataset.

Outputs:
1. Redistribution-cleared public JSON:
   app/src/main/assets/knowledge/colored_stone_clarity_plotting.json
2. Private Scientific FTS4 SQLite database:
   .local/private-v02/laboratories/colored_stone_clarity_plotting.sqlite

Licensing & Scientific Guardrails:
- 100% clean-room implementation — ZERO GPL-2.0 code derived from `diamond-plotting-software`.
- Follows standard international red (internal) / green (external) plotting color conventions
  and GIA Colored Stone Clarity Types (Type I, II, III).
"""

from __future__ import annotations

import datetime
import json
import pathlib
import sqlite3
from typing import Any

ROOT = pathlib.Path(__file__).resolve().parents[2]
PUBLIC_OUT = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "colored_stone_clarity_plotting.json"
PRIVATE_OUT = ROOT / ".local" / "private-v02" / "laboratories" / "colored_stone_clarity_plotting.sqlite"

SOURCES: list[dict[str, str]] = [
    {"id": "gia_cs_clarity", "title": "Colored Stone Clarity Types (Type I / II / III) & Eye-Distance Grading Conventions (Factual Summary)", "author": "MineralAtlas Scientific Compilation", "year": "2026", "tier": "scientific_facts"},
    {"id": "cs_cutting_optics", "title": "Colored Gemstone Cutting Quality — Windowing, Extinction, Bulge & Optical Return Reference", "author": "MineralAtlas Optical Physics Compilation", "year": "2026", "tier": "scientific_facts"},
    {"id": "plotting_symbols_std", "title": "Standard Gemological Inclusion Plotting Symbols (Red Internal / Green External Conventions)", "author": "MineralAtlas Clean-Room Implementation", "year": "2026", "tier": "scientific_facts"},
]

CLARITY_TYPES: list[dict[str, Any]] = [
    {
        "type": "Type I",
        "headline": "Normally Eye-Clean Gemstones",
        "description": "Species/varieties that frequently grow virtually free of eye-visible inclusions. Even minor eye-visible inclusions noticeably impact value.",
        "vvsExpectation": "Minute inclusions difficult to find even at 10× magnification.",
        "vsExpectation": "Minor inclusions visible under 10×; completely eye-clean face-up at normal viewing distance (~15 cm / 6 in).",
        "siExpectation": "Noticeable under 10×; very slight to subtle eye-visible inclusions begin to reduce market appeal.",
        "iExpectation": "Obvious eye-visible inclusions lowering brilliance, transparency, or durability.",
        "gemstones": [
            "Aquamarine", "Morganite", "Heliodor / Golden Beryl", "Goshenite",
            "Blue Topaz", "Imperial Topaz", "Colorless Topaz",
            "Tanzanite (Zoisite)", "Citrine", "Smoky Quartz", "Ametrine", "Rock Crystal",
            "Green Tourmaline (Verdelite)", "Yellow-Green Chrysoberyl", "Kunzite",
            "High Zircon (Blue / White)", "Danburite", "Moldavite", "Fluorite",
        ],
    },
    {
        "type": "Type II",
        "headline": "Typically Included Gemstones",
        "description": "Species/varieties that normally form with some inclusions; truly eye-clean fine stones command strong premiums, while minor eye-visible inclusions are well accepted.",
        "vvsExpectation": "Minute inclusions difficult to see at 10×; exceptionally rare in natural unheated fine stones.",
        "vsExpectation": "Minor inclusions somewhat easy at 10×; eye-clean or virtually eye-clean face-up.",
        "siExpectation": "Slightly eye-visible inclusions accepted in commercial-to-fine trade if they do not impair brilliance or durability.",
        "iExpectation": "Prominent eye-visible inclusions (dense silk, dark crystals, heavy feathers) affecting transparency or structural integrity.",
        "gemstones": [
            "Ruby", "Blue Sapphire", "Padparadscha Sapphire", "Fancy Sapphire",
            "Alexandrite", "Spinel (Red, Jedi, Cobalt, Pink)",
            "Tsavorite Garnet", "Demantoid Garnet", "Mandarin Spessartine Garnet",
            "Rhodolite Garnet", "Almandine Garnet", "Pyrope Garnet", "Hessonite Garnet",
            "Color-Change Garnet", "Malaya Garnet", "Peridot", "Amethyst",
            "Paraíba Tourmaline", "Indicolite Tourmaline", "Chrome Tourmaline",
            "Iolite", "Andalusite", "Benitoite", "Sphene (Titanite)",
            "Color-Change Diaspore (Zultanite)", "Chrome Diopside", "Apatite",
            "Kornerupine", "Taaffeite", "Axinite", "Sinhalite", "Scapolite",
            "Euclase", "Hiddenite", "Haüyne", "Low / Metamict Zircon",
        ],
    },
    {
        "type": "Type III",
        "headline": "Almost Always Included Gemstones",
        "description": "Species/varieties whose geological growth environments almost inevitably produce abundant internal fissures, fluid inclusions, or crystal jardin. Vivid color & transparency outweigh loupe-cleanliness.",
        "vvsExpectation": "Very minor inclusions visible under 10× (exceedingly rare in natural Type III stones — always screen carefully for synthetics!).",
        "vsExpectation": "Small eye-visible inclusions expected and prized as fine clarity for Type III.",
        "siExpectation": "Moderate eye-visible jardin/feathers standard in fine commercial jewelry when brilliance remains lively.",
        "iExpectation": "Heavy surface-reaching fractures, opaque clouds, or durability-threatening cleavages.",
        "gemstones": [
            "Emerald", "Red Beryl", "Rubellite Tourmaline", "Watermelon / Bi-Color Tourmaline",
            "Pezzottaite", "Grandidierite", "Kyanite", "Sphalerite",
        ],
    },
]

PLOTTING_SYMBOLS: list[dict[str, str]] = [
    {"id": "sym_crystal", "label": "Crystal", "colorRole": "red", "category": "Internal", "description": "Solid enclosed mineral crystal (closed red outline)."},
    {"id": "sym_feather", "label": "Feather / Fissure", "colorRole": "red", "category": "Internal", "description": "Internal break, fracture, or cleavage plane (red jagged line)."},
    {"id": "sym_fingerprint", "label": "Fingerprint / Veil", "colorRole": "red", "category": "Internal", "description": "Healed fracture / liquid-filled veil (red dotted arc)."},
    {"id": "sym_needle_silk", "label": "Needle / Silk", "colorRole": "red", "category": "Internal", "description": "Fine acicular needle or rutile silk bundle (red thin lines)."},
    {"id": "sym_cloud", "label": "Cloud / Pinpoints", "colorRole": "red", "category": "Internal", "description": "Microscopic pinpoint cluster or haze zone (red stippled oval)."},
    {"id": "sym_zoning", "label": "Color Zoning", "colorRole": "red", "category": "Internal", "description": "Angular or straight color bands (parallel red dashed lines)."},
    {"id": "sym_multiphase", "label": "2-/3-Phase Inclusion", "colorRole": "red", "category": "Internal", "description": "Liquid + gas bubble (+/- halite crystal) cavity (red box + dot)."},
    {"id": "sym_filled", "label": "Filled Fissure (F)", "colorRole": "red_green", "category": "Treatment", "description": "Oil/resin/glass clarity-enhanced surface-reaching fissure (red+green line)."},
    {"id": "sym_cavity", "label": "Cavity", "colorRole": "red_green", "category": "Surface-Reaching", "description": "Open surface pit/cavity (red outline with green rim)."},
    {"id": "sym_natural", "label": "Natural (Girdle)", "colorRole": "green", "category": "External", "description": "Unpolished original rough skin on girdle (green line)."},
    {"id": "sym_indented_nat", "label": "Indented Natural", "colorRole": "red_green", "category": "Surface-Reaching", "description": "Rough crystal skin dipping beneath surface (red+green hatch)."},
    {"id": "sym_nick_chip", "label": "Nick / Chip", "colorRole": "green", "category": "External", "description": "Small edge notch or conchoidal chip (green V-mark)."},
    {"id": "sym_abrasion", "label": "Abrasion / Polish", "colorRole": "green", "category": "External", "description": "Facet-edge paper wear or polish lines (green parallel ticks)."},
    {"id": "sym_extra_facet", "label": "Extra Facet", "colorRole": "green", "category": "External", "description": "Non-symmetrical facet polished near girdle/pavilion (green line)."},
]

OUTLINE_TEMPLATES: list[dict[str, str]] = [
    {"id": "round", "label": "Round"},
    {"id": "oval", "label": "Oval"},
    {"id": "emerald", "label": "Emerald / Octagon"},
    {"id": "cushion", "label": "Cushion"},
    {"id": "pear", "label": "Pear"},
    {"id": "marquise", "label": "Marquise"},
    {"id": "trillion", "label": "Trillion"},
    {"id": "cabochon", "label": "Cabochon"},
]


def build_datasets() -> None:
    total_gems = sum(len(t["gemstones"]) for t in CLARITY_TYPES)
    payload = {
        "schema": "mineralatlas.colored_stone_clarity_plotting.v1",
        "generatedUtc": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "sources": SOURCES,
        "clarityTypes": CLARITY_TYPES,
        "plottingSymbols": PLOTTING_SYMBOLS,
        "outlineTemplates": OUTLINE_TEMPLATES,
    }
    PUBLIC_OUT.parent.mkdir(parents=True, exist_ok=True)
    PUBLIC_OUT.write_text(json.dumps(payload, indent=2, ensure_ascii=False), encoding="utf-8")

    PRIVATE_OUT.parent.mkdir(parents=True, exist_ok=True)
    if PRIVATE_OUT.exists():
        PRIVATE_OUT.unlink()

    con = sqlite3.connect(PRIVATE_OUT)
    cur = con.cursor()
    cur.executescript(
        """
        CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
        CREATE TABLE sources (id TEXT PRIMARY KEY, title TEXT NOT NULL, author TEXT NOT NULL, year TEXT NOT NULL, tier TEXT NOT NULL);
        CREATE TABLE clarity_types (clarity_type TEXT PRIMARY KEY, headline TEXT NOT NULL, payload_json TEXT NOT NULL);
        CREATE TABLE plotting_symbols (id TEXT PRIMARY KEY, label TEXT NOT NULL, color_role TEXT NOT NULL, category TEXT NOT NULL, description TEXT NOT NULL);
        CREATE VIRTUAL TABLE clarity_plotting_fts USING fts4(record_type, title, body);
        """
    )
    cur.executemany(
        "INSERT INTO meta VALUES (?, ?)",
        [
            ("schema", payload["schema"]),
            ("generated_utc", payload["generatedUtc"]),
            ("clarity_type_count", str(len(CLARITY_TYPES))),
            ("mapped_gemstone_count", str(total_gems)),
            ("symbol_count", str(len(PLOTTING_SYMBOLS))),
            ("outline_count", str(len(OUTLINE_TEMPLATES))),
        ],
    )
    cur.executemany("INSERT INTO sources VALUES (?, ?, ?, ?, ?)", [(s["id"], s["title"], s["author"], s["year"], s["tier"]) for s in SOURCES])
    for ct in CLARITY_TYPES:
        cur.execute("INSERT INTO clarity_types VALUES (?, ?, ?)", (ct["type"], ct["headline"], json.dumps(ct, ensure_ascii=False)))
        cur.execute("INSERT INTO clarity_plotting_fts VALUES (?, ?, ?)", ("clarity_type", f"{ct['type']} {ct['headline']}", f"{ct['description']} {', '.join(ct['gemstones'])}"))
    for sym in PLOTTING_SYMBOLS:
        cur.execute("INSERT INTO plotting_symbols VALUES (?, ?, ?, ?, ?)", (sym["id"], sym["label"], sym["colorRole"], sym["category"], sym["description"]))
        cur.execute("INSERT INTO clarity_plotting_fts VALUES (?, ?, ?)", ("symbol", sym["label"], f"{sym['category']} {sym['description']}"))
    con.commit()
    con.close()

    print(f"Wrote {PUBLIC_OUT} ({PUBLIC_OUT.stat().st_size} B): {len(CLARITY_TYPES)} clarity types ({total_gems} mapped gems), {len(PLOTTING_SYMBOLS)} plotting symbols, {len(OUTLINE_TEMPLATES)} outlines.")
    print(f"Wrote {PRIVATE_OUT} ({PRIVATE_OUT.stat().st_size} B) with FTS4 index.")


if __name__ == "__main__":
    build_datasets()
