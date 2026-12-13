#!/usr/bin/env python3
"""
Builds the MineralAtlas v0.8.1 Diamond Color (D–Z), Clarity, Proportions, Cut Reference,
Diamond Types & Lab-Grown Diamond Screening dataset.

Outputs:
1. Redistribution-cleared public JSON:
   app/src/main/assets/knowledge/diamond_grading_screening.json
2. Private Scientific FTS4 SQLite database:
   .local/private-v02/laboratories/diamond_grading_screening.sqlite

Sources & Guardrails:
- Incorporates Farshid Roshanravan's owner-authorized publications:
  `Lab-Grown-Diamond-Screening`, `Lab-Grown-Diamond-Strategies-2025`,
  `diamond-dilemma`, `diamond-grading-shift`, and `lab-grown-diamonds-book` (MIT).
- Educational proportion calculations use exact trigonometry + documented public GIA
  proportion ranges without substituting for official laboratory grading.
"""

from __future__ import annotations

import datetime
import json
import pathlib
import sqlite3
from typing import Any

ROOT = pathlib.Path(__file__).resolve().parents[2]
PUBLIC_OUT = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "diamond_grading_screening.json"
PRIVATE_OUT = ROOT / ".local" / "private-v02" / "laboratories" / "diamond_grading_screening.sqlite"

SOURCES: list[dict[str, str]] = [
    {"id": "roshanravan_lgd_screening", "title": "Lab-Grown Diamond Screening: Technologies and Market Developments", "author": "Farshid Roshanravan", "year": "2025", "tier": "owner_original"},
    {"id": "roshanravan_lgd_2025", "title": "2025 Lab-Grown Diamond Playbook & Diamond Grading Shift", "author": "Farshid Roshanravan", "year": "2025", "tier": "owner_original"},
    {"id": "roshanravan_dilemma", "title": "The Diamond Dilemma: Navigating a Turbulent New Era", "author": "Farshid Roshanravan", "year": "2025", "tier": "owner_original"},
    {"id": "tolkowsky_1919", "title": "Diamond Design: A Study of the Reflection and Refraction of Light in a Diamond", "author": "Marcel Tolkowsky", "year": "1919", "tier": "public_domain"},
    {"id": "diamond_grading_standards", "title": "GIA D–Z Color, FL–I3 Clarity, Round Brilliant Proportions & Diamond Type Physics (Factual Summary)", "author": "MineralAtlas Scientific Compilation", "year": "2026", "tier": "scientific_facts"},
]

COLOR_GROUPS: list[dict[str, Any]] = [
    {
        "id": "dz_colorless", "group": "Colorless", "grades": ["D", "E", "F"],
        "visualTintNote": "No perceptible yellow/brown tint face-up; D–E–F distinctions require side-by-side face-down comparison against calibrated masterstones under standardized D65 daylight illumination.",
        "mountingNote": "Platinum or white gold preserves pure colorless appearance; yellow gold can reflect warmth into pavilion.",
        "fluorescenceNote": "Very Strong Blue fluorescence in D–F can occasionally cause hazy/oily 'overblue' milkiness in bright UV sunlight — always inspect in direct daylight.",
    },
    {
        "id": "dz_near_colorless", "group": "Near-Colorless", "grades": ["G", "H", "I", "J"],
        "visualTintNote": "Face-up appears near-colorless to untrained eyes; subtle warmth becomes visible face-down through the pavilion (especially I–J in larger sizes or step cuts).",
        "mountingNote": "G–H pairs seamlessly with white metals; I–J often looks brighter in yellow/rose gold or with Medium Blue fluorescence.",
        "fluorescenceNote": "Medium to Strong Blue fluorescence in I–J often visually improves face-up whiteness in daylight (complementary blue counteracts pale yellow).",
    },
    {
        "id": "dz_faint", "group": "Faint", "grades": ["K", "L", "M"],
        "visualTintNote": "Faint warm yellow, brown, or gray tint noticeable face-up in larger stones (>1 ct) and step cuts (emerald/asscher).",
        "mountingNote": "Warm yellow or rose gold settings flatter K–M stones and historic antique cuts (Old Mine / Old European).",
        "fluorescenceNote": "Blue fluorescence may make K–M stones appear 1–2 grades whiter under daylight UV.",
    },
    {
        "id": "dz_very_light", "group": "Very Light", "grades": ["N", "O", "P", "Q", "R"],
        "visualTintNote": "Clearly visible pale yellow or light brown tint both face-down and face-up; distinct warm vintage character.",
        "mountingNote": "Yellow gold bezels and antique-style mountings complement warm bodycolor.",
        "fluorescenceNote": "Check for Cape 415.5 nm absorption line in natural yellow-tinted Type Ia stones.",
    },
    {
        "id": "dz_light", "group": "Light (Transition to Fancy Color)", "grades": ["S", "T", "U", "V", "W", "X", "Y", "Z"],
        "visualTintNote": "Obvious light yellow or brown tint face-up. Beyond Z (deeper saturation than the Z masterstone), diamonds transition into the GIA Fancy Color Diamond system (Fancy Light -> Fancy -> Fancy Intense -> Fancy Vivid).",
        "mountingNote": "Compare directly in MineralAtlas Fancy Color Diamond Laboratory once color exceeds Z or exhibits non-yellow/brown hues (pink, blue, green, red).",
        "fluorescenceNote": "Verify natural vs. HPHT/irradiated origin on strongly tinted yellow/brown stones.",
    },
]

CLARITY_GRADES: list[dict[str, str]] = [
    {"grade": "FL", "name": "Flawless", "criteria10x": "Zero internal inclusions and zero external blemishes visible to a skilled grader under 10× binocular magnification."},
    {"grade": "IF", "name": "Internally Flawless", "criteria10x": "Zero internal inclusions under 10×; only minor surface blemishes (polish lines, tiny naturals/extra facets) removable by minor repolishing."},
    {"grade": "VVS1", "name": "Very, Very Slightly Included 1", "criteria10x": "Minute inclusions (pinpoints, faint needles/clouds) extremely difficult to locate under 10× — typically pavilion-only or near girdle edge."},
    {"grade": "VVS2", "name": "Very, Very Slightly Included 2", "criteria10x": "Minute inclusions very difficult to locate under 10× (e.g., tiny pinpoint cluster or micro-feather visible from crown or pavilion)."},
    {"grade": "VS1", "name": "Very Slightly Included 1", "criteria10x": "Minor inclusions (small crystals, feathers, clouds) difficult to see under 10×; essentially always eye-clean."},
    {"grade": "VS2", "name": "Very Slightly Included 2", "criteria10x": "Minor inclusions somewhat easy to see under 10× (e.g., small crystal/feather under table); almost always eye-clean in brilliants."},
    {"grade": "SI1", "name": "Slightly Included 1", "criteria10x": "Noticeable inclusions easy to see under 10×; often eye-clean face-up in round brilliants (less forgiving in step/emerald cuts)."},
    {"grade": "SI2", "name": "Slightly Included 2", "criteria10x": "Very easy to see under 10×; may be faintly eye-visible face-up depending on relief, position (center table vs. bezel), and dark contrast."},
    {"grade": "I1", "name": "Included 1", "criteria10x": "Obvious inclusions under 10× and typically visible to the unaided eye; minimal-to-moderate impact on brilliance or durability."},
    {"grade": "I2", "name": "Included 2", "criteria10x": "Prominent eye-visible inclusions noticeably affecting transparency/brilliance or introducing moderate durability risk."},
    {"grade": "I3", "name": "Included 3", "criteria10x": "Severe eye-visible inclusions and/or structural cleavages/feathers seriously compromising brilliance and structural durability."},
]

CLARITY_FACTORS: list[dict[str, str]] = [
    {"factor": "1. Size", "detail": "Larger inclusions weigh more heavily on clarity grade than smaller ones of the same nature."},
    {"factor": "2. Number", "detail": "Multiple scattered inclusions lower clarity more than a single isolated feature."},
    {"factor": "3. Position", "detail": "Inclusions directly under the table (and reflected multiple times by pavilion facets!) impact clarity far more than identical features tucked near the girdle."},
    {"factor": "4. Nature", "detail": "Surface-reaching feathers/cleavages, knots, and cavities carry structural durability risk and impact grade more heavily than harmless internal pinpoints."},
    {"factor": "5. Relief", "detail": "High-contrast dark opaque crystals (sulfides/graphite) stand out sharply compared to transparent colorless crystals or faint clouds."},
]

CLARITY_CHARACTERISTICS: list[dict[str, str]] = [
    {"name": "Crystal (Included Crystal)", "kind": "Internal Inclusion", "detail": "Mineral crystal (olivine, garnet, diopside, sulfide, or diamond-in-diamond) trapped during growth; dark sulfide crystals have high relief."},
    {"name": "Feather", "kind": "Internal Inclusion", "detail": "General trade term for any internal break/cleavage/fracture; check whether it reaches the surface (durability risk in ultrasonic/setting!)."},
    {"name": "Cloud", "kind": "Internal Inclusion", "detail": "Cluster of many tightly grouped microscopic pinpoints that can scatter light and cause haziness if dense."},
    {"name": "Pinpoint", "kind": "Internal Inclusion", "detail": "Very tiny crystal appearing as a bright or dark speck under 10× magnification."},
    {"name": "Needle", "kind": "Internal Inclusion", "detail": "Long, thin hair-like crystal inclusion visible under 10×."},
    {"name": "Twinning Wisp", "kind": "Internal Inclusion", "detail": "Series of pinpoints, clouds, or tiny crystals aligned along a crystal twinning plane."},
    {"name": "Cavity & Indented Natural", "kind": "Internal / Surface-Reaching", "detail": "Angular opening left when a surface crystal drops out (cavity) or original rough crystal skin dipping below the polished surface (indented natural)."},
    {"name": "Bearding (Bearded Girdle)", "kind": "Internal Inclusion", "detail": "Fine hair-like feathers extending inward from a bruted girdle caused by aggressive bruting."},
    {"name": "Internal Graining", "kind": "Internal Inclusion", "detail": "Lines, angles, or curves of crystal growth irregularity (may be reflective, whitish, or colored — e.g., pink/brown lamellae in Argyle diamonds)."},
    {"name": "Laser Drill Hole / KM", "kind": "Clarity Treatment (Internal)", "detail": "Microscopic laser tunnel reaching a dark inclusion to bleach it (MUST be disclosed as L — permanent clarity treatment!)."},
    {"name": "Fracture Filling (Clarity Enhanced)", "kind": "Clarity Treatment", "detail": "High-RI lead glass injected into surface-reaching feathers — displays vivid purple/blue/orange flash effects (MUST be disclosed; NEVER ultrasonic/torch!)."},
    {"name": "Natural & Extra Facet", "kind": "External Blemish", "detail": "Unpolished portion of original rough crystal left on girdle (Natural — often a cutter's weight-retention cue) or extra unplanned facet polished to remove a tiny chip."},
    {"name": "Polish Lines, Nick & Abrasion", "kind": "External Blemish", "detail": "Fine parallel polishing grooves, tiny girdle notches (nick), or white paper-wear abrasion along facet junctions."},
    {"name": "Metallic Flux Inclusion", "kind": "HPHT Lab-Grown Diagnostic", "detail": "Opaque dark metallic Fe-Ni-Co flux droplets trapped inside HPHT lab-grown diamonds (can cause slight pull toward a strong neodymium magnet!)."},
]

PROPORTION_PRESETS: list[dict[str, Any]] = [
    {"id": "prop_tolkowsky", "label": "Tolkowsky 1919 Benchmark", "tablePct": 53.0, "crownAngle": 34.5, "pavilionAngle": 40.75, "girdlePct": 2.5, "culetPct": 0.0},
    {"id": "prop_gia_ex", "label": "Modern GIA Excellent Target", "tablePct": 57.0, "crownAngle": 34.5, "pavilionAngle": 40.8, "girdlePct": 3.5, "culetPct": 0.0},
    {"id": "prop_shallow", "label": "Shallow / Fisheye Leakage", "tablePct": 64.0, "crownAngle": 29.0, "pavilionAngle": 38.5, "girdlePct": 2.5, "culetPct": 0.0},
    {"id": "prop_deep", "label": "Steep & Deep / Nailhead Dark", "tablePct": 55.0, "crownAngle": 37.5, "pavilionAngle": 42.6, "girdlePct": 5.5, "culetPct": 0.0},
    {"id": "prop_oec", "label": "Old European Cut (Historic)", "tablePct": 47.0, "crownAngle": 39.0, "pavilionAngle": 41.2, "girdlePct": 3.0, "culetPct": 5.0},
    {"id": "prop_omc", "label": "Old Mine Cut (Historic)", "tablePct": 44.0, "crownAngle": 41.0, "pavilionAngle": 42.0, "girdlePct": 4.0, "culetPct": 7.0},
]

DIAMOND_TYPES: list[dict[str, str]] = [
    {"type": "Type IaAB (~95% of natural gems)", "nitrogen": "Aggregated A (pairs) + B (4-atom) nitrogen clusters + N3 (3N+V)", "screeningSignificance": "Overwhelmingly natural! Displays 415.5 nm Cape line & natural tatami strain. Very rare in lab-grown diamonds (except heavily annealed experimental HPHT)."},
    {"type": "Type IaA", "nitrogen": "Nitrogen pairs (A-centers)", "screeningSignificance": "Natural diamond; blocks UV below ~320 nm (UV-opaque in Type IIa screening instruments)."},
    {"type": "Type IaB", "nitrogen": "4-nitrogen + vacancy clusters (B-centers)", "screeningSignificance": "Natural diamond formed under prolonged high mantle heat; UV-opaque below ~300 nm."},
    {"type": "Type Ib (~0.1% natural; common yellow HPHT)", "nitrogen": "Isolated single substitutional nitrogen (C-centers)", "screeningSignificance": "Produces intense canary yellow/orange. Common in untreated yellow HPHT lab-grown diamonds — ALWAYS refer Type Ib yellows for PL/FTIR/DiamondView!"},
    {"type": "Type IIa (~1–2% natural; MOST colorless CVD & HPHT!)", "nitrogen": "Virtually zero detectable nitrogen in FTIR", "screeningSignificance": "HIGHEST SCREENING PRIORITY: UV-transparent down to ~225 nm! Nearly all colorless CVD and HPHT lab-grown diamonds are Type IIa — MUST undergo secondary PL/DiamondView/FTIR verification!"},
    {"type": "Type IIb (~0.1% natural; boron HPHT blue)", "nitrogen": "No nitrogen + trace Boron (B) -> electrically conductive!", "screeningSignificance": "Electrically conductive blue/gray diamond (Hope Diamond, Wittelsbach). Also common in blue HPHT lab-grown diamonds — ALWAYS verify via lab spectroscopy/DiamondView!"},
]

SCREENING_INSTRUMENTS: list[dict[str, str]] = [
    {"name": "Thermal Conductivity Testers", "whatItSeparates": "Diamond vs. CZ, Glass, YAG, Quartz, White Sapphire", "criticalLimitation": "CANNOT separate Natural Diamond from Lab-Grown Diamond (CVD/HPHT) OR Synthetic Moissanite!"},
    {"name": "Dual Thermal + Electrical Testers", "whatItSeparates": "Diamond vs. Synthetic Moissanite & CZ", "criticalLimitation": "CANNOT separate Natural from CVD/HPHT Lab-Grown Diamonds (and Type IIb natural blue diamonds read conductive!)."},
    {"name": "SWUV / LWUV Transparency Screeners (Type IIa Detectors)", "whatItSeparates": "Passes UV-opaque Type Ia natural diamonds; REFERS UV-transparent Type IIa/IIb/HPHT/CVD stones", "criticalLimitation": "A 'Refer' result does NOT mean synthetic — it means Type IIa (either rare natural Type IIa/HPHT-treated OR lab-grown CVD/HPHT)."},
    {"name": "Automated Fluorescence / Phosphorescence Imaging (e.g., DiamondSure/Sherlock/SYNTHdetect class)", "whatItSeparates": "Rapid parcel & mounted melee screening for Type IIa, HPHT phosphorescence & CVD fluorescence signatures", "criticalLimitation": "Referred stones still require spectroscopic confirmation (Raman/PL/FTIR)."},
    {"name": "Raman & Photoluminescence (PL) Spectroscopy (Cryo-77K)", "whatItSeparates": "Detects CVD 737 nm SiV- peak, HPHT Ni-related 883/884 nm peaks, H2/H3/NV treatment centers", "criticalLimitation": "Gold-standard gemological lab verification (requires specialized optical spectrometer)."},
    {"name": "FTIR Spectroscopy & Deep-UV Fluorescence Imaging (DiamondView)", "whatItSeparates": "Definitive Diamond Type (IaA/IaB/Ib/IIa/IIb) + growth geometry (natural octahedral vs. HPHT cuboctahedral vs. CVD planar striations)", "criticalLimitation": "Definitive laboratory instrumentation for final origin & treatment determination."},
]

SCREENING_SIGNALS: list[dict[str, str]] = [
    {"id": "sig_cape_415", "label": "Sharp 415.5 nm Cape Line / Type Ia UV-Opaque", "category": "Natural Type Ia Cue"},
    {"id": "sig_lwuv_blue", "label": "LWUV Blue Stronger Than SWUV (N3)", "category": "Natural Type Ia Cue"},
    {"id": "sig_tatami", "label": "Cross-Hatched 'Tatami' Strain Under Cross-Polars", "category": "Natural Type Ia Cue"},
    {"id": "sig_natural_xtals", "label": "Natural Mineral Crystals (Olivine / Garnet / Sulfide)", "category": "Natural Type Ia Cue"},
    {"id": "sig_uv_transparent", "label": "UV-Transparent / Screener 'REFER' (Type IIa)", "category": "Refer / LGD Trigger"},
    {"id": "sig_swuv_phospho", "label": "SWUV > LWUV + Persistent Phosphorescence", "category": "HPHT / CVD Trigger"},
    {"id": "sig_magnetic_flux", "label": "Dark Metallic Flux Inclusions / Magnet Pull", "category": "HPHT Trigger"},
    {"id": "sig_columnar_strain", "label": "Banded Columnar Strain / Graphitic Pinpoint Clouds", "category": "CVD Trigger"},
    {"id": "sig_doubling_elec", "label": "Back-Facet Doubling (10×) + Electrically Conductive", "category": "Simulant Alert (Moissanite)"},
    {"id": "sig_fails_thermal", "label": "Fails Thermal Diamond Tester / High SG (~5.8)", "category": "Simulant Alert (CZ / Glass)"},
]


def build_datasets() -> None:
    payload = {
        "schema": "mineralatlas.diamond_grading_screening.v1",
        "generatedUtc": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "sources": SOURCES,
        "colorGroups": COLOR_GROUPS,
        "clarityGrades": CLARITY_GRADES,
        "clarityFactors": CLARITY_FACTORS,
        "clarityCharacteristics": CLARITY_CHARACTERISTICS,
        "proportionPresets": PROPORTION_PRESETS,
        "diamondTypes": DIAMOND_TYPES,
        "screeningInstruments": SCREENING_INSTRUMENTS,
        "screeningSignals": SCREENING_SIGNALS,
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
        CREATE TABLE clarity_grades (grade TEXT PRIMARY KEY, name TEXT NOT NULL, criteria_10x TEXT NOT NULL);
        CREATE TABLE clarity_characteristics (name TEXT PRIMARY KEY, kind TEXT NOT NULL, detail TEXT NOT NULL);
        CREATE TABLE diamond_types (type TEXT PRIMARY KEY, nitrogen TEXT NOT NULL, screening_significance TEXT NOT NULL);
        CREATE TABLE screening_instruments (name TEXT PRIMARY KEY, separates TEXT NOT NULL, limitation TEXT NOT NULL);
        CREATE VIRTUAL TABLE diamond_grading_fts USING fts4(record_type, title, body);
        """
    )
    cur.executemany(
        "INSERT INTO meta VALUES (?, ?)",
        [
            ("schema", payload["schema"]),
            ("generated_utc", payload["generatedUtc"]),
            ("color_group_count", str(len(COLOR_GROUPS))),
            ("clarity_grade_count", str(len(CLARITY_GRADES))),
            ("characteristic_count", str(len(CLARITY_CHARACTERISTICS))),
            ("type_count", str(len(DIAMOND_TYPES))),
            ("instrument_count", str(len(SCREENING_INSTRUMENTS))),
        ],
    )
    cur.executemany("INSERT INTO sources VALUES (?, ?, ?, ?, ?)", [(s["id"], s["title"], s["author"], s["year"], s["tier"]) for s in SOURCES])
    for cg in CLARITY_GRADES:
        cur.execute("INSERT INTO clarity_grades VALUES (?, ?, ?)", (cg["grade"], cg["name"], cg["criteria10x"]))
        cur.execute("INSERT INTO diamond_grading_fts VALUES (?, ?, ?)", ("clarity", f"{cg['grade']} {cg['name']}", cg["criteria10x"]))
    for ch in CLARITY_CHARACTERISTICS:
        cur.execute("INSERT INTO clarity_characteristics VALUES (?, ?, ?)", (ch["name"], ch["kind"], ch["detail"]))
        cur.execute("INSERT INTO diamond_grading_fts VALUES (?, ?, ?)", ("characteristic", ch["name"], f"{ch['kind']} {ch['detail']}"))
    for dt in DIAMOND_TYPES:
        cur.execute("INSERT INTO diamond_types VALUES (?, ?, ?)", (dt["type"], dt["nitrogen"], dt["screeningSignificance"]))
        cur.execute("INSERT INTO diamond_grading_fts VALUES (?, ?, ?)", ("diamond_type", dt["type"], f"{dt['nitrogen']} {dt['screeningSignificance']}"))
    for si in SCREENING_INSTRUMENTS:
        cur.execute("INSERT INTO screening_instruments VALUES (?, ?, ?)", (si["name"], si["whatItSeparates"], si["criticalLimitation"]))
        cur.execute("INSERT INTO diamond_grading_fts VALUES (?, ?, ?)", ("instrument", si["name"], f"{si['whatItSeparates']} {si['criticalLimitation']}"))
    con.commit()
    con.close()

    print(f"Wrote {PUBLIC_OUT} ({PUBLIC_OUT.stat().st_size} B): {len(COLOR_GROUPS)} D-Z groups, {len(CLARITY_GRADES)} clarity grades, {len(CLARITY_CHARACTERISTICS)} characteristics, {len(DIAMOND_TYPES)} types, {len(SCREENING_INSTRUMENTS)} screening classes.")
    print(f"Wrote {PRIVATE_OUT} ({PRIVATE_OUT.stat().st_size} B) with FTS4 index.")


if __name__ == "__main__":
    build_datasets()
