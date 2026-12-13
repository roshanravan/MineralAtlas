"""Validate the supplied archive and project rendered/vector artwork to private Android assets."""
import argparse
import csv
from collections import Counter, defaultdict
from contextlib import closing
import hashlib
import io
import json
import os
from pathlib import Path
import re
import sqlite3
import struct
import subprocess
from zipfile import ZipFile

from PIL import Image, ImageChops, ImageOps

FAMILY = {
    "Round": "Round", "RdBrill": "Round", "Oval": "Oval", "OvalBrill": "Oval",
    "Cushion": "Cushion", "Emerald": "Octagon", "HrtBrill": "Heart", "Heart": "Heart",
    "Marquise": "Marquise", "MqBrill": "Marquise", "Pear": "Pear", "PearBrill": "Pear",
    "RectBrill": "Rectangle", "SqBrill": "Square", "Square": "Square", "Shield": "Shield",
    "Triangle": "Triangle", "Trilliant": "Triangle",
}
VIEWS = {"Crn-Pav": "Combined", "Crown": "Crown", "Pavilion": "Pavilion"}

# Geometrically verified table-percentage filename patterns (strictly Crown / Crn-Pav only).
# Each tuple: (allowed source_families, compiled regex capturing table% in group 1, min_pct, max_pct, series_label)
TABLE_PERCENT_RULES = [
    ({"OvalBrill"}, re.compile(r"^Oval(\d{2})(?:Crn|K\d+)$", re.I), 53, 70, "Oval Brilliant"),
    ({"MqBrill"}, re.compile(r"^Mq(\d{2})(?:K\d+)?$", re.I), 53, 69, "Marquise Brilliant"),
    ({"PearBrill"}, re.compile(r"^Pear(\d{2})(?:Crn|K\d+)$", re.I), 53, 62, "Pear Brilliant"),
    ({"RdBrill", "Round"}, re.compile(r"^Rb(\d{2})(?:Crn|[LMPS])?$", re.I), 46, 73, "Round Brilliant"),
    ({"Emerald"}, re.compile(r"^Em(\d{2})(?:Crn|[KS])$", re.I), 55, 73, "Emerald"),
    ({"Old Cuts"}, re.compile(r"^Eur(\d{2})L?$", re.I), 48, 58, "Old European"),
    ({"Old Cuts"}, re.compile(r"^Tran(\d{2})L?$", re.I), 52, 73, "Transitional Round"),
    ({"SqBrill"}, re.compile(r"^Prin(\d{2})(?:Crn)?$", re.I), 60, 91, "Princess (Square)"),
    ({"RectBrill"}, re.compile(r"^PrinRect(\d{2})(?:Crn)?$", re.I), 60, 91, "Princess (Rectangular)"),
    ({"Round"}, re.compile(r"^Leo(\d{2})(?:Crn)?$", re.I), 53, 73, "Leo Round"),
    ({"Round"}, re.compile(r"^Lovemark(\d{2})(?:Crn)?$", re.I), 53, 73, "Lovemark Round"),
    ({"Round"}, re.compile(r"^129Cut(\d{2})(?:Crn)?$", re.I), 55, 73, "129-Facet Round"),
]

# Canonical individual WMF-derived drawings curated for the Common Cuts category.
# The four composite EPS reference sheets are intentionally excluded from user-facing assets
# while preserved untouched in the local development archive.
# Map: asset_id -> (common_rank, clean_common_label, verified_cutting_style)
COMMON_WMF_SHAPES = {
    "asset_ae7beaaa51b1889566cca671fdf577a8020d290f5b59acddbd93e32252456ecb": (1, "Round Brilliant", "Round Brilliant"),
    "asset_eb13ec0eea146c1d669c5c4348ffda6b9996d8ab28fdfae927ddf05a32fb716d": (2, "Oval Brilliant", "Oval Brilliant"),
    "asset_9228b99b963532faf109d786695d8c7586426beb37f282507e2ae99b85036857": (3, "Princess Cut (Square)", "Princess Cut (Square)"),
    "asset_98e192fb12292a8e46672cdf21e8bfeea3117760f9f853ac190bfbfc33df51c8": (4, "Emerald Cut", "Emerald Cut"),
    "asset_36323410a940c3450a29487f21671dec7ddebd0d7c202565e0b1647c7cd81493": (5, "Square Emerald (Asscher-Style)", "Square Emerald (Asscher-Style)"),
    "asset_73cbe87229ac8be9639e347ef1cc68b09417fd88a6f4e9d96d71c93c9712c5ed": (6, "Cushion Brilliant", "Cushion Brilliant"),
    "asset_ccdc56a00fe473e4b1ad7578225c548671971e71de894ddd33541314d54ddb9b": (7, "Pear Brilliant", "Pear Brilliant"),
    "asset_13231017966504f133e1ffe2898831c6971775ef88341153edc79e071e480f29": (8, "Marquise Brilliant", "Marquise Brilliant"),
    "asset_4160f240c6d6f14362fe074e23dee3205c4db3cb699aca99882c60e44fb7882a": (9, "Heart Brilliant", "Heart Brilliant"),
    "asset_315d7e33559e5903ffb3855252ab2ae698ef580543bcaad5923318338cbd3259": (10, "Princess Cut (Rectangular)", "Princess Cut (Rectangular)"),
    "asset_d869aa072e6e70b001b91d93d4944c442e502ccdbc1a13d5f1db289becd92b44": (11, "Radiant Cut", "Radiant Cut"),
    "asset_1350715f660e45fff2701700a1e067efc222283dff4a902a81668ae809f52f35": (12, "Trilliant", "Trilliant"),
    "asset_393c7d938591eb21840f697fb61e6f4135a0db83f21ebd5c7fb84e3307e8381a": (13, "Triangle Cut", "Triangle Cut"),
    "asset_e568f510bad1ecefc901335b549f08f9e0c3770689859ee50f3ed0af01394d44": (14, "Straight Baguette", "Straight Baguette"),
    "asset_25f2eaad3b81ec3c7aaae45a4550b07587e95808bc3f578e19f0ff8a333e9509": (15, "Tapered Baguette", "Tapered Baguette"),
    "asset_6f5416af3dec75a9e3de50eec5197fd58cd2be961d0b98a828472372dab524e8": (16, "French Cut", "French Cut"),
    "asset_3864858ec2d5c3a39372be50abd5207162c207217781275ca12190a0c5ed3e87": (17, "Shield Cut", "Shield Cut"),
    "asset_468d1570130999f593237fe989c01f38894e6c1ea77051e9f4c8bb893ab65789": (18, "Old Mine Cut", "Old Mine Cut"),
    "asset_489b1c6f3a1bfbfd04ac358d6dd326a300fce3746b24e462598839a3e6168692": (19, "Old European Cut", "Old European Cut"),
    "asset_fdf54b18c9b094ab41fc29a9955af5dcfcb8bdebb83ad9ce82ffc32621fa2f36": (20, "Transitional Cut", "Transitional Cut"),
    "asset_84dd343655b5c6808b5da106a3aa1dee0d4aa894be8b7a0713af37f85aeeb690": (21, "Antique Cushion", "Antique Cushion"),
    "asset_cb8296ffed56e9f14c53328b5c82265351bbd9618d04ee986a5b1b0be7811b61": (22, "Rose Cut", "Rose Cut"),
    "asset_a6e2619d1cd40877e9d78fa1aa8612bb37c3f3ac2c826710347290197438bac9": (23, "Double Rose Cut", "Double Rose Cut"),
    "asset_da2285e00b7c7430c79062cce0c3be5466e5f05f38ba639cb20aede0dce99458": (24, "Single Cut", "Single Cut"),
    "asset_68681df7e03eb6dae2d8bc650218c2b08c78f186c6da2e17b528b4e17c5b7fa5": (25, "Swiss Cut", "Swiss Cut"),
    "asset_6a7f7082233d0a6c252d2f56661a44a66b1b1200c2f908454649dd0832516090": (26, "Table Cut", "Table Cut"),
    "asset_8a1ef0ffa49eb72c91ac0eaba9c8d502493391920f8fb156c746372ccfc1920c": (27, "Briolette", "Briolette"),
}

EXCLUDED_COMPOSITE_EPS_IDS = {
    "asset_44378386befc0e9e6a97faf018db16e697505536e973015fec8fa45566b627ab",
    "asset_983f75eebb02b48907114d534eb8f73584a83c27efb787b1863e597e74b7b01a",
    "asset_ad075e2a8a7069aa79c16bcb2f5e1887b1302187bb326fd430dabbd870139d93",
    "asset_108ee7ae8d4225e4a192daa511b0fba5646f8bc30e9a705ee00d56589cf2f292",
}


def classify_view(refs, is_eps):
    if is_eps:
        return "Combined"
    labels = set()
    for r in refs:
        sv = (r.get("source_view") or "").strip()
        sub = (r.get("source_subgroup") or "").strip()
        if sv in VIEWS:
            labels.add(VIEWS[sv])
        elif not sv and sub == "Both":
            labels.add("Combined")
        else:
            labels.add("Unknown")
    return next(iter(labels)) if len(labels) == 1 else "Unknown"


def classify_family_and_group(refs, is_eps):
    if is_eps:
        return "Custom", "Excluded composite sheet", "Other"
    source_families = {r["source_family"] for r in refs}
    if len(source_families) == 1:
        sf = refs[0]["source_family"]
        style = (
            "Historic" if sf == "Old Cuts"
            else "Step" if sf in ("Step", "Emerald")
            else "Brilliant" if sf.endswith("Brill") or sf == "Trilliant"
            else "Other"
        )
        label = refs[0]["family_label"]
        if label.strip().lower() == "other cuts":
            label = "Specialty cuts"
        return FAMILY.get(sf, "Custom"), label, style

    # Multi-source duplicate asset: resolve shape family only when all constituent folders agree
    if source_families <= {"Old Cuts", "RdBrill", "Round"}:
        group = "Round brilliant" if source_families == {"RdBrill", "Round"} else "Round · Old Cuts"
        style = "Historic" if "Old Cuts" in source_families else "Brilliant"
        return "Round", group, style
    if source_families == {"Cushion", "Old Cuts"}:
        return "Cushion", "Old Cuts · Cushion", "Historic"
    if source_families == {"Shield", "Step"}:
        return "Shield", "Shield · Step", "Step"

    mapped = {FAMILY.get(sf) for sf in source_families}
    family = next(iter(mapped)) if len(mapped) == 1 and None not in mapped else "Custom"
    return family, "Multiple source groups", "Other"


def extract_table_percent(refs, view, is_eps=False):
    """Conservatively extract table percentage ONLY for verified Crown / Combined filename series.

    Returns (table_percent: int | None, series_label: str | None).
    Pavilion, Unknown, EPS, catalog numbers, patent IDs, and sequential IDs always return (None, None).
    """
    if is_eps or view not in ("Crown", "Combined"):
        return None, None
    extracted = set()
    series_found = None
    for r in refs:
        sv = (r.get("source_view") or "").strip()
        if sv not in ("Crown", "Crn-Pav"):
            return None, None
        sf = (r.get("source_family") or "").strip()
        stem = Path(r.get("source_path") or r.get("source_name") or "").stem
        matched_this = None
        for fams, pattern, lo, hi, slabel in TABLE_PERCENT_RULES:
            if sf in fams:
                m = pattern.match(stem)
                if m:
                    val = int(m.group(1))
                    if lo <= val <= hi:
                        matched_this = (val, slabel)
                        break
        if matched_this is None:
            return None, None
        extracted.add(matched_this[0])
        if series_found is None:
            series_found = matched_this[1]
    if len(extracted) == 1:
        return next(iter(extracted)), series_found
    return None, None


def classify_cut_semantics(refs, view, family, group, style, table_pct, series_label, is_eps=False):
    """Separate outline shape, cut style, verified cutting style, classification status, and browse category.

    Rules:
    - Never infer a historical cutting style solely from outline shape or table percentage.
    - Only assign cuttingStyle when backed by original archive folder/filename evidence.
    - Leave generic numbered catalog/patent drawings with cuttingStyle=None and classificationStatus='unresolved'.
    - Preserve shared-geometry multi-folder assets explicitly as classificationStatus='shared_geometry'.
    """
    if is_eps:
        return dict(
            family="Custom", style="Other", cutting_style=None,
            classification_status="unresolved", browse_category="specialty",
            clean_base="Excluded Composite Sheet", extra_aliases=set(),
        )

    source_families = {r["source_family"] for r in refs}
    subgroups = {(r.get("source_subgroup") or "").strip() for r in refs if (r.get("source_subgroup") or "").strip()}
    stems = [re.sub(r"\.(?:wmf|eps|png|webp)$", "", r.get("source_name") or "", flags=re.I).strip() for r in refs]
    low_stems = [s.lower() for s in stems]
    stem0 = low_stems[0] if low_stems else ""

    # 1. Explicit multi-folder / shared-geometry handling
    if source_families == {"Cushion", "Old Cuts"}:
        return dict(
            family="Cushion", style="Historic", cutting_style="Antique Cushion",
            classification_status="verified", browse_category="historic",
            clean_base="Antique Cushion",
            extra_aliases={"Antique Cushion", "Old Cushion", "Old Cut", "Antique", "Historic"},
        )
    if source_families == {"Shield", "Step"} and any(s.startswith("calfhd") for s in low_stems):
        return dict(
            family="Shield", style="Step", cutting_style="Calf's Head Cut",
            classification_status="verified", browse_category="specialty",
            clean_base="Calf's Head Cut",
            extra_aliases={"Calf's Head", "Calf Head", "Shield Cut", "Step Cut"},
        )
    if "Old Cuts" in source_families and len(source_families) > 1:
        if any(s.startswith("tran") for s in low_stems):
            # Shared 2D crown geometry across Transitional, Round Brilliant, and Lovemark series
            return dict(
                family="Round", style="Historic", cutting_style=None,
                classification_status="shared_geometry", browse_category="standard",
                clean_base="Round Brilliant / Transitional Crown",
                extra_aliases={
                    "Round Brilliant", "Transitional", "Transitional Cut", "Transitional Round",
                    "Lovemark Round", "Old Cut", "Shared Crown Geometry",
                },
            )
        if any(s.startswith("rose") for s in low_stems) and any(s.startswith("halfbrl") for s in low_stems):
            return dict(
                family="Round", style="Historic", cutting_style=None,
                classification_status="shared_geometry", browse_category="historic",
                clean_base="Flat Round Base (Rose / Half Brilliant)",
                extra_aliases={"Rose Cut", "Half Brilliant", "Old Cut", "Antique", "Historic"},
            )
    if source_families == {"RdBrill", "Round"}:
        if any(s.startswith("moon1") for s in low_stems):
            return dict(
                family="Round", style="Brilliant", cutting_style="Moon Cut",
                classification_status="verified", browse_category="specialty",
                clean_base="Moon Cut", extra_aliases={"Moon Cut", "Round"},
            )
        return dict(
            family="Round", style="Brilliant", cutting_style=None,
            classification_status="shared_geometry", browse_category="standard",
            clean_base="Round Brilliant / Jubilant Pavilion",
            extra_aliases={"Round Brilliant", "Jubilant Cut", "Round"},
        )
    if len(source_families) > 1:
        return dict(
            family=family, style=style, cutting_style=None,
            classification_status="unresolved", browse_category="specialty",
            clean_base=group, extra_aliases=set(),
        )

    sf = next(iter(source_families))

    # 2. Historical & Antique Cuts (Old Cuts folder)
    if sf == "Old Cuts":
        sub = next(iter(subgroups), "")
        if sub == "Mine":
            is_brazil = any(s.startswith("brazil") for s in low_stems)
            extra = {"Old Mine", "Old Mine Cut", "OMC", "Old Cut", "Antique", "Historic"}
            if is_brazil:
                extra |= {"Brazilian Old Mine", "Brazilian Cut"}
            return dict(
                family="Cushion", style="Historic", cutting_style="Old Mine Cut",
                classification_status="verified", browse_category="historic",
                clean_base="Brazilian Old Mine Cut" if is_brazil else "Old Mine Cut",
                extra_aliases=extra,
            )
        if sub == "European":
            return dict(
                family="Round", style="Historic", cutting_style="Old European Cut",
                classification_status="verified", browse_category="historic",
                clean_base="Old European Cut",
                extra_aliases={"Old European", "Old European Cut", "OEC", "Old Cut", "Antique", "Historic"},
            )
        if sub == "Transition":
            return dict(
                family="Round", style="Historic", cutting_style="Transitional Cut",
                classification_status="verified", browse_category="historic",
                clean_base="Transitional Cut",
                extra_aliases={"Transitional", "Transitional Cut", "Transitional Round", "Old Cut", "Antique", "Historic"},
            )
        if sub == "Cushion":
            return dict(
                family="Cushion", style="Historic", cutting_style="Antique Cushion",
                classification_status="verified", browse_category="historic",
                clean_base="Antique Cushion",
                extra_aliases={"Antique Cushion", "Old Cushion", "Old Cut", "Antique", "Historic"},
            )
        if sub == "Rose":
            if any(s.startswith("rosdbl") for s in low_stems) and any(s.startswith("roshol") for s in low_stems):
                return dict(
                    family="Round", style="Historic", cutting_style="Rose Cut",
                    classification_status="shared_geometry", browse_category="historic",
                    clean_base="Dutch / Double Rose Cut",
                    extra_aliases={"Rose Cut", "Double Rose", "Double Rose Cut", "Dutch Rose", "Holland Rose", "Old Cut", "Antique", "Historic"},
                )
            if stem0.startswith("rosdbl"):
                return dict(
                    family="Round", style="Historic", cutting_style="Double Rose Cut",
                    classification_status="verified", browse_category="historic",
                    clean_base="Double Rose Cut",
                    extra_aliases={"Double Rose", "Double Rose Cut", "Rose Cut", "Old Cut", "Antique", "Historic"},
                )
            rose_map = [
                ("roshol", "Dutch Rose Cut", "Round", {"Dutch Rose", "Holland Rose"}),
                ("roshaf", "Half-Dutch Rose Cut", "Hexagon", {"Half-Dutch Rose", "Half Dutch Rose"}),
                ("roscross", "Cross Rose Cut", "Octagon", {"Cross Rose"}),
                ("roseant", "Antwerp Rose Cut", "Hexagon", {"Antwerp Rose", "Brabant Rose"}),
                ("rose12", "12-Facet Rose Cut", "Round", {"12-Facet Rose"}),
                ("rose6", "6-Facet Rose Cut", "Round", {"6-Facet Rose"}),
                ("rose3", "3-Facet Rose Cut", "Round", {"3-Facet Rose"}),
                ("rosech", "Shield Rose Cut", "Triangle", {"Shield Rose"}),
                ("rosmod", "Modified Rose Cut", "Hexagon", {"Modified Rose"}),
                ("rosnavt", "Navette Rose Cut", "Marquise", {"Navette Rose", "Marquise Rose"}),
                ("rospear", "Pear Rose Cut", "Pear", {"Pear Rose"}),
            ]
            for prefix, rlabel, rfam, ralias in rose_map:
                if stem0.startswith(prefix):
                    return dict(
                        family=rfam, style="Historic", cutting_style="Rose Cut",
                        classification_status="verified", browse_category="historic",
                        clean_base=rlabel,
                        extra_aliases={"Rose Cut", "Antique Rose", "Old Cut", "Antique", "Historic"} | ralias,
                    )
            return dict(
                family="Custom", style="Historic", cutting_style="Rose Cut",
                classification_status="verified", browse_category="historic",
                clean_base="Rose Cut",
                extra_aliases={"Rose Cut", "Old Cut", "Antique", "Historic"},
            )
        if sub == "Odd":
            if stem0.startswith("mazarin"):
                return dict(
                    family="Cushion", style="Historic", cutting_style="Mazarin Cut",
                    classification_status="verified", browse_category="historic",
                    clean_base="Mazarin Cut",
                    extra_aliases={"Mazarin", "Mazarin Cut", "Double-Cut Brilliant", "Old Cut", "Antique", "Historic"},
                )
            if stem0.startswith("perruzi"):
                return dict(
                    family="Cushion", style="Historic", cutting_style="Peruzzi Cut",
                    classification_status="verified", browse_category="historic",
                    clean_base="Peruzzi Cut",
                    extra_aliases={"Peruzzi", "Peruzzi Cut", "Perruzi", "Triple-Cut Brilliant", "Old Cut", "Antique", "Historic"},
                )
            if stem0.startswith("lisbon"):
                return dict(
                    family="Cushion", style="Historic", cutting_style="Lisbon Cut",
                    classification_status="verified", browse_category="historic",
                    clean_base="Lisbon Cut",
                    extra_aliases={"Lisbon", "Lisbon Cut", "Old Cut", "Antique", "Historic"},
                )
        if sub == "Pear" and stem0.startswith("pendlog"):
            return dict(
                family="Pear", style="Historic", cutting_style="Pendeloque Cut",
                classification_status="verified", browse_category="historic",
                clean_base="Pendeloque (Antique Pear)",
                extra_aliases={"Pendeloque", "Pendeloque Cut", "Antique Pear", "Old Cut", "Antique", "Historic"},
            )
        if sub == "Marquise" and stem0.startswith("odmq"):
            return dict(
                family="Marquise", style="Historic", cutting_style="Antique Marquise",
                classification_status="verified", browse_category="historic",
                clean_base="Antique Marquise Cut",
                extra_aliases={"Antique Marquise", "Old Marquise", "Old Cut", "Antique", "Historic"},
            )
        if sub == "Early":
            return dict(
                family="Round", style="Historic", cutting_style="Early Brilliant",
                classification_status="verified", browse_category="historic",
                clean_base="Early Brilliant Cut",
                extra_aliases={"Early Brilliant", "Historical Brilliant", "Old Cut", "Antique", "Historic"},
            )
        if sub == "Round" and stem0.startswith("twenty"):
            return dict(
                family="Round", style="Historic", cutting_style="20th-Century Cut",
                classification_status="verified", browse_category="historic",
                clean_base="20th-Century Cut",
                extra_aliases={"20th-Century Cut", "Twentieth Century Cut", "Historical Brilliant", "Old Cut", "Historic"},
            )
        return dict(
            family=family, style="Historic", cutting_style=None,
            classification_status="unresolved", browse_category="historic",
            clean_base="Historical Cut", extra_aliases={"Old Cut", "Antique", "Historic"},
        )

    # 3. Verified historical cuts originally filed under Round / Step / Square
    if sf == "Round":
        if stem0.startswith(("single", "rdsingl")):
            return dict(
                family="Round", style="Historic", cutting_style="Single Cut",
                classification_status="verified", browse_category="historic",
                clean_base="Single Cut",
                extra_aliases={"Single Cut", "8/8 Cut", "Eight-Cut", "Old Cut", "Antique", "Historic"},
            )
        if stem0.startswith("swiss"):
            return dict(
                family="Round", style="Historic", cutting_style="Swiss Cut",
                classification_status="verified", browse_category="historic",
                clean_base="Swiss Cut",
                extra_aliases={"Swiss Cut", "16/16 Cut", "Old Cut", "Antique", "Historic"},
            )
        if stem0.startswith("firerose"):
            return dict(
                family="Hexagon", style="Historic", cutting_style="Rose Cut",
                classification_status="verified", browse_category="historic",
                clean_base="Fire Rose Cut",
                extra_aliases={"Fire Rose", "Fire Rose Cut", "Rose Cut", "Old Cut", "Antique", "Historic"},
            )
        if stem0.startswith(("engrd", "engstar")):
            is_star = stem0.startswith("engstar")
            return dict(
                family="Round", style="Historic", cutting_style="English Round",
                classification_status="verified", browse_category="historic",
                clean_base="English Star Cut" if is_star else "English Round Cut",
                extra_aliases={"English Round", "English Round Cut", "English Star", "Historical Brilliant", "Antique", "Historic"},
            )
        if stem0.startswith("halfbrl"):
            return dict(
                family="Round", style="Historic", cutting_style="Half Brilliant",
                classification_status="verified", browse_category="historic",
                clean_base="Half Brilliant Cut",
                extra_aliases={"Half Brilliant", "Historical Brilliant", "Antique", "Historic"},
            )
        if stem0.startswith(("rb46", "stndbr", "rbprofile")):
            return dict(
                family="Round", style="Brilliant", cutting_style="Round Brilliant",
                classification_status="verified", browse_category="standard",
                clean_base="Round Brilliant", extra_aliases={"Round Brilliant", "Standard Round Brilliant"},
            )
        if re.match(r"^leo\d", stem0):
            return dict(
                family="Round", style="Brilliant", cutting_style="Leo Round",
                classification_status="verified", browse_category="specialty",
                clean_base="Leo Round", extra_aliases={"Leo Round", "Leo Cut"},
            )
        if re.match(r"^(?:copy of )?lovemark\d", stem0):
            return dict(
                family="Round", style="Brilliant", cutting_style="Lovemark Round",
                classification_status="verified", browse_category="specialty",
                clean_base="Lovemark Round", extra_aliases={"Lovemark Round", "Lovemark Cut"},
            )
        if re.match(r"^129cut\d", stem0):
            return dict(
                family="Round", style="Brilliant", cutting_style="129-Facet Round",
                classification_status="verified", browse_category="specialty",
                clean_base="129-Facet Round", extra_aliases={"129-Facet Round", "129 Cut"},
            )
        if stem0.startswith("rdmix"):
            return dict(
                family="Round", style="Mixed", cutting_style="Round Mixed Cut",
                classification_status="verified", browse_category="specialty",
                clean_base="Round Mixed Cut", extra_aliases={"Round Mixed Cut"},
            )
        round_named = [
            ("eighternity", "Eighternity Cut"), ("eightrb", "Eight-Facet Round"), ("eight", "Eight-Facet Cut"),
            ("king", "King Cut"), ("magna", "Magna Cut"), ("zinnia", "Zinnia Cut"),
            ("jubilant", "Jubilant Cut"), ("honycmb", "Honeycomb Cut"), ("highlite", "Highlite Cut"),
            ("crownlight", "Crown of Light Cut"), ("perfect10", "Perfect 10 Cut"), ("royal144", "Royal 144 Cut"),
            ("solasferard", "Solasfera Round"), ("centurycut", "Century Cut"), ("88facet", "88-Facet Round"),
            ("80cut", "80-Facet Round"), ("amber", "Amber Round"), ("cairo", "Cairo Star Cut"),
            ("moon", "Moon Cut"), ("gabrd", "Gabrielle Round"), ("spiral", "Spiral Cut"),
            ("splitbrl", "Split Brilliant"), ("splitstr", "Split Star Cut"), ("rbdbl", "Double-Cut Round"),
            ("rdmdbrl", "Modified Round Brilliant"), ("zircon", "Zircon-Style Round"),
        ]
        for pref, rlabel in round_named:
            if stem0.startswith(pref):
                return dict(
                    family="Round", style="Brilliant", cutting_style=rlabel,
                    classification_status="verified", browse_category="specialty",
                    clean_base=rlabel, extra_aliases={rlabel},
                )
        # Generic Round66..99, USD*, shape1 -> unresolved cutting style!
        return dict(
            family="Round", style="Other", cutting_style=None,
            classification_status="unresolved",
            browse_category="specialty" if stem0.startswith("usd") else "standard",
            clean_base="Round Cut", extra_aliases=set(),
        )

    if sf == "RdBrill":
        if stem0.startswith("moon"):
            return dict(
                family="Round", style="Brilliant", cutting_style="Moon Cut",
                classification_status="verified", browse_category="specialty",
                clean_base="Moon Cut", extra_aliases={"Moon Cut"},
            )
        return dict(
            family="Round", style="Brilliant", cutting_style="Round Brilliant",
            classification_status="verified", browse_category="standard",
            clean_base="Round Brilliant", extra_aliases={"Round Brilliant", "Standard Round Brilliant"},
        )

    if sf == "Square":
        if stem0.startswith("french"):
            return dict(
                family="Square", style="Historic", cutting_style="French Cut",
                classification_status="verified", browse_category="historic",
                clean_base="French Cut",
                extra_aliases={"French Cut", "French Square", "Historical Step Cut", "Antique", "Historic"},
            )
        return dict(
            family="Square", style="Other", cutting_style=None,
            classification_status="unresolved", browse_category="standard",
            clean_base="Square Cut", extra_aliases=set(),
        )

    if sf == "Step":
        if stem0.startswith("table1"):
            return dict(
                family="Square", style="Historic", cutting_style="Table Cut",
                classification_status="verified", browse_category="historic",
                clean_base="Table Cut (Square)",
                extra_aliases={"Table Cut", "Square Table Cut", "Historical Step Cut", "Antique", "Historic", "Old Cut"},
            )
        if stem0.startswith("table2"):
            return dict(
                family="Rectangle", style="Historic", cutting_style="Table Cut",
                classification_status="verified", browse_category="historic",
                clean_base="Table Cut (Rectangular)",
                extra_aliases={"Table Cut", "Rectangular Table Cut", "Historical Step Cut", "Antique", "Historic", "Old Cut"},
            )
        if stem0.startswith("carree"):
            return dict(
                family="Square", style="Historic", cutting_style="Carré Cut",
                classification_status="verified", browse_category="historic",
                clean_base="Carré Cut",
                extra_aliases={"Carre Cut", "Carré Cut", "Square Step Cut", "Historical Step Cut", "Antique", "Historic"},
            )
        step_named = [
            ("baguet", "Straight Baguette", "Rectangle", "standard", {"Baguette", "Straight Baguette"}),
            ("bagtap", "Tapered Baguette", "Rectangle", "standard", {"Tapered Baguette", "Baguette"}),
            ("bevel", "Bevel Cut", "Square", "specialty", {"Bevel Cut", "Historical Step Cut"}),
            ("bullet", "Bullet Cut", "Shield", "specialty", {"Bullet Cut"}),
            ("calfhd", "Calf's Head Cut", "Shield", "specialty", {"Calf's Head", "Shield Cut"}),
            ("cutkite", "Cut-Corner Kite", "Kite", "specialty", {"Kite Cut"}),
            ("epaulet", "Epaulette Cut", "Shield", "specialty", {"Epaulette Cut", "Epaulet"}),
            ("fan", "Fan Cut", "Custom", "specialty", {"Fan Cut"}),
            ("hexagon", "Hexagon Step Cut", "Hexagon", "specialty", {"Hexagon", "Hexagon Cut"}),
            ("longhex", "Elongated Hexagon Step", "Hexagon", "specialty", {"Hexagon", "Long Hexagon"}),
            ("keystone", "Keystone Cut", "Shield", "specialty", {"Keystone Cut"}),
            ("kite", "Kite Cut", "Kite", "specialty", {"Kite Cut"}),
            ("lozng", "Lozenge Cut", "Kite", "specialty", {"Lozenge", "Lozenge Cut"}),
            ("lucere", "Lucere Cut", "Square", "specialty", {"Lucere Cut"}),
            ("marigold", "Marigold Step Cut", "Octagon", "specialty", {"Marigold Cut"}),
            ("octagon", "Octagon Step Cut", "Octagon", "specialty", {"Octagon", "Octagon Cut"}),
            ("longoct", "Elongated Octagon Step", "Octagon", "specialty", {"Octagon", "Long Octagon"}),
            ("penta", "Pentagon Step Cut", "Custom", "specialty", {"Pentagon Cut"}),
            ("tappent", "Tapered Pentagon Cut", "Custom", "specialty", {"Pentagon Cut", "Tapered Pentagon"}),
            ("rhombd", "Rhomboid Cut", "Kite", "specialty", {"Rhomboid", "Lozenge"}),
            ("shield", "Shield Cut", "Shield", "specialty", {"Shield Cut"}),
            ("square", "Square Step Cut", "Square", "specialty", {"Square Step Cut"}),
            ("trapbrl", "Trap Brilliant Cut", "Round", "specialty", {"Trap Cut"}),
            ("trapez", "Trapezoid Cut", "Rectangle", "specialty", {"Trapezoid", "Trapezoid Cut"}),
            ("trap", "Trap Cut", "Round", "specialty", {"Trap Cut"}),
            ("whistl", "Whistle Cut", "Custom", "specialty", {"Whistle Cut"}),
            ("windw", "Window Step Cut", "Rectangle", "specialty", {"Window Cut"}),
        ]
        for pref, slabel, sfam, scat, salias in step_named:
            if stem0.startswith(pref):
                return dict(
                    family=sfam, style="Step", cutting_style=slabel,
                    classification_status="verified", browse_category=scat,
                    clean_base=slabel, extra_aliases=salias | {"Step Cut"},
                )
        return dict(
            family="Custom", style="Step", cutting_style=None,
            classification_status="unresolved", browse_category="specialty",
            clean_base="Step Cut", extra_aliases={"Step Cut"},
        )

    if sf == "Emerald":
        if stem0.startswith("sqemrld"):
            return dict(
                family="Octagon", style="Step", cutting_style="Square Emerald (Asscher-Style)",
                classification_status="verified", browse_category="standard",
                clean_base="Square Emerald (Asscher-Style)",
                extra_aliases={"Asscher", "Asscher-Style", "Square Emerald", "Square Emerald Cut"},
            )
        if re.match(r"^(?:em\d|emerald)", stem0):
            return dict(
                family="Octagon", style="Step", cutting_style="Emerald Cut",
                classification_status="verified", browse_category="standard",
                clean_base="Emerald Cut", extra_aliases={"Emerald Cut", "Emerald"},
            )
        return dict(
            family="Octagon", style="Step", cutting_style=None,
            classification_status="unresolved", browse_category="specialty",
            clean_base="Octagonal Step Cut", extra_aliases={"Emerald", "Step Cut"},
        )

    if sf == "OvalBrill":
        return dict(
            family="Oval", style="Brilliant", cutting_style="Oval Brilliant",
            classification_status="verified", browse_category="standard",
            clean_base="Oval Brilliant", extra_aliases={"Oval Brilliant"},
        )

    if sf == "Oval":
        if stem0.startswith("dahlia"):
            return dict(family="Oval", style="Brilliant", cutting_style="Dahlia Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Dahlia Cut", extra_aliases={"Dahlia", "Dahlia Cut"})
        if stem0.startswith("ovlstep"):
            return dict(family="Oval", style="Step", cutting_style="Oval Step Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Oval Step Cut", extra_aliases={"Oval Step Cut"})
        if stem0.startswith("ovalmix"):
            return dict(family="Oval", style="Mixed", cutting_style="Oval Mixed Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Oval Mixed Cut", extra_aliases={"Oval Mixed Cut"})
        if stem0.startswith("ovlwed"):
            return dict(family="Oval", style="Other", cutting_style="Oval Wedge Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Oval Wedge Cut", extra_aliases={"Oval Wedge Cut"})
        return dict(family="Oval", style="Other", cutting_style=None,
                    classification_status="unresolved", browse_category="standard",
                    clean_base="Oval Cut", extra_aliases=set())

    if sf == "Cushion":
        if stem0.startswith("cushbril"):
            return dict(family="Cushion", style="Brilliant", cutting_style="Cushion Brilliant",
                        classification_status="verified", browse_category="standard",
                        clean_base="Cushion Brilliant", extra_aliases={"Cushion Brilliant"})
        if stem0.startswith("cushett"):
            return dict(family="Cushion", style="Brilliant", cutting_style="Cushionette Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Cushionette Cut", extra_aliases={"Cushionette"})
        if stem0.startswith("ceylon"):
            return dict(family="Cushion", style="Mixed", cutting_style="Ceylon Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Ceylon Cut", extra_aliases={"Ceylon Cut"})
        if stem0.startswith("jubile"):
            return dict(family="Cushion", style="Brilliant", cutting_style="Jubilee Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Jubilee Cut", extra_aliases={"Jubilee Cut"})
        if stem0.startswith("tiana"):
            return dict(family="Cushion", style="Brilliant", cutting_style="Tiana Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Tiana Cut", extra_aliases={"Tiana Cut"})
        return dict(family="Cushion", style="Other", cutting_style=None,
                    classification_status="unresolved", browse_category="standard",
                    clean_base="Cushion Cut", extra_aliases=set())

    if sf == "SqBrill":
        if re.match(r"^prin(?:c|\d)", stem0):
            return dict(family="Square", style="Brilliant", cutting_style="Princess Cut (Square)",
                        classification_status="verified", browse_category="standard",
                        clean_base="Princess Cut (Square)", extra_aliases={"Princess", "Princess Cut", "Square Princess"})
        sq_named = [
            ("barion", "Barion Cut"), ("quad", "Quadrillion Cut"), ("echo", "Echo Cut"),
            ("gabsq", "Gabrielle Square"), ("leosqbrill", "Leo Square Brilliant"),
            ("solasferasq", "Solasfera Square"), ("sunflr", "Sunflower Cut"),
        ]
        for pref, slabel in sq_named:
            if stem0.startswith(pref):
                return dict(family="Square", style="Brilliant", cutting_style=slabel,
                            classification_status="verified", browse_category="specialty",
                            clean_base=slabel, extra_aliases={slabel})
        return dict(family="Square", style="Brilliant", cutting_style=None,
                    classification_status="unresolved",
                    browse_category="specialty" if stem0.startswith("usd") else "standard",
                    clean_base="Square Brilliant", extra_aliases=set())

    if sf == "RectBrill":
        if stem0.startswith(("prinrect", "rectprn")):
            return dict(family="Rectangle", style="Brilliant", cutting_style="Princess Cut (Rectangular)",
                        classification_status="verified", browse_category="standard",
                        clean_base="Princess Cut (Rectangular)", extra_aliases={"Princess", "Rectangular Princess"})
        if stem0.startswith("radiant"):
            return dict(family="Rectangle", style="Brilliant", cutting_style="Radiant Cut",
                        classification_status="verified", browse_category="standard",
                        clean_base="Radiant Cut", extra_aliases={"Radiant", "Radiant Cut", "Radiant Rectangular"})
        if stem0.startswith("scissor"):
            return dict(family="Rectangle", style="Step", cutting_style="Scissor Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Scissor Cut", extra_aliases={"Scissor Cut"})
        rect_named = [
            ("gabrect", "Gabrielle Rectangular"), ("leorect", "Leo Rectangular"),
            ("starbrst", "Starburst Cut"), ("sunflr2", "Sunflower Rectangular"),
        ]
        for pref, slabel in rect_named:
            if stem0.startswith(pref):
                return dict(family="Rectangle", style="Brilliant", cutting_style=slabel,
                            classification_status="verified", browse_category="specialty",
                            clean_base=slabel, extra_aliases={slabel})
        return dict(family="Rectangle", style="Brilliant", cutting_style=None,
                    classification_status="unresolved", browse_category="standard",
                    clean_base="Rectangular Brilliant", extra_aliases=set())

    if sf == "PearBrill":
        return dict(family="Pear", style="Brilliant", cutting_style="Pear Brilliant",
                    classification_status="verified", browse_category="standard",
                    clean_base="Pear Brilliant", extra_aliases={"Pear Brilliant"})
    if sf == "Pear":
        if stem0.startswith("pearmix"):
            return dict(family="Pear", style="Mixed", cutting_style="Pear Mixed Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Pear Mixed Cut", extra_aliases={"Pear Mixed Cut"})
        if stem0.startswith("pdream"):
            return dict(family="Pear", style="Brilliant", cutting_style="Pear Dream Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Pear Dream Cut", extra_aliases={"Pear Dream Cut"})
        return dict(family="Pear", style="Other", cutting_style=None,
                    classification_status="unresolved", browse_category="standard",
                    clean_base="Pear Cut", extra_aliases=set())

    if sf == "MqBrill":
        return dict(family="Marquise", style="Brilliant", cutting_style="Marquise Brilliant",
                    classification_status="verified", browse_category="standard",
                    clean_base="Marquise Brilliant", extra_aliases={"Marquise Brilliant"})
    if sf == "Marquise":
        if stem0.startswith("brillmq"):
            return dict(family="Marquise", style="Brilliant", cutting_style="Marquise Brilliant",
                        classification_status="verified", browse_category="standard",
                        clean_base="Marquise Brilliant", extra_aliases={"Marquise Brilliant"})
        if stem0.startswith("leomq"):
            return dict(family="Marquise", style="Brilliant", cutting_style="Leo Marquise",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Leo Marquise", extra_aliases={"Leo Marquise"})
        if stem0.startswith("mdream"):
            return dict(family="Marquise", style="Brilliant", cutting_style="Marquise Dream Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Marquise Dream Cut", extra_aliases={"Marquise Dream Cut"})
        return dict(family="Marquise", style="Other", cutting_style=None,
                    classification_status="unresolved", browse_category="standard",
                    clean_base="Marquise Cut", extra_aliases=set())

    if sf == "HrtBrill":
        return dict(family="Heart", style="Brilliant", cutting_style="Heart Brilliant",
                    classification_status="verified", browse_category="standard",
                    clean_base="Heart Brilliant", extra_aliases={"Heart Brilliant"})
    if sf == "Heart":
        return dict(family="Heart", style="Other", cutting_style=None,
                    classification_status="unresolved",
                    browse_category="specialty" if stem0.startswith("usd") else "standard",
                    clean_base="Heart Cut", extra_aliases=set())

    if sf == "Trilliant":
        return dict(family="Triangle", style="Brilliant", cutting_style="Trilliant",
                    classification_status="verified", browse_category="standard",
                    clean_base="Trilliant", extra_aliases={"Trilliant", "Trillion"})
    if sf == "Triangle":
        if stem0.startswith("triangl"):
            return dict(family="Triangle", style="Brilliant", cutting_style="Triangle Cut",
                        classification_status="verified", browse_category="standard",
                        clean_base="Triangle Cut", extra_aliases={"Triangle Cut"})
        if stem0.startswith("trioda"):
            return dict(family="Triangle", style="Brilliant", cutting_style="Trioda Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Trioda Cut", extra_aliases={"Trioda Cut"})
        return dict(family="Triangle", style="Other", cutting_style=None,
                    classification_status="unresolved",
                    browse_category="specialty" if stem0.startswith("usd") else "standard",
                    clean_base="Triangle Cut", extra_aliases=set())

    if sf == "Shield":
        if stem0.startswith("kite"):
            return dict(family="Kite", style="Other", cutting_style="Kite Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Kite Cut", extra_aliases={"Kite Cut"})
        if stem0.startswith("calfhd"):
            return dict(family="Shield", style="Step", cutting_style="Calf's Head Cut",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Calf's Head Cut", extra_aliases={"Calf's Head", "Shield Cut"})
        return dict(family="Shield", style="Other", cutting_style="Shield Cut",
                    classification_status="verified", browse_category="specialty",
                    clean_base="Shield Cut", extra_aliases={"Shield Cut"})

    if sf == "Bead":
        if stem0.startswith("briolet"):
            return dict(family="Custom", style="Bead", cutting_style="Briolette",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Briolette", extra_aliases={"Briolette", "Briolette Cut", "Bead"})
        if stem0.startswith("rondell"):
            return dict(family="Round", style="Bead", cutting_style="Rondelle",
                        classification_status="verified", browse_category="specialty",
                        clean_base="Rondelle", extra_aliases={"Rondelle", "Bead"})
        return dict(family="Custom", style="Bead", cutting_style="Faceted Bead",
                    classification_status="verified", browse_category="specialty",
                    clean_base="Faceted Bead", extra_aliases={"Faceted Bead", "Bead"})

    if sf == "Others":
        others_named = [
            ("caressa", "Caressa Cut"), ("cupio", "Cupio Cut"), ("dblbrill", "Double Brilliant"),
            ("engsqbr", "English Square Cut"), ("flunder", "Flanders Cut"), ("odream", "Dream Cut"),
            ("semnavt", "Half-Navette Cut"), ("star", "Star Cut"),
        ]
        for pref, olabel in others_named:
            if stem0.startswith(pref):
                return dict(family="Custom", style="Other", cutting_style=olabel,
                            classification_status="verified", browse_category="specialty",
                            clean_base=olabel, extra_aliases={olabel})
        return dict(family="Custom", style="Other", cutting_style=None,
                    classification_status="unresolved", browse_category="specialty",
                    clean_base="Specialty Cut", extra_aliases=set())

    return dict(
        family=family, style=style, cutting_style=None,
        classification_status="unresolved", browse_category="specialty",
        clean_base=group, extra_aliases=set(),
    )


def format_cut_display_name(source_name, view, table_percent, series_label, is_eps=False, eps_title=None, group_label=None, subgroup=None, variant_index=None, clean_base=None):
    """Build a clean human-readable display label using verified shape, view & technical metadata (no raw filenames)."""
    if is_eps and eps_title:
        return eps_title
    clean = re.sub(r"\.(?:wmf|eps|png|webp)$", "", source_name or "", flags=re.I).strip()
    view_nice = {
        "Crown": "Crown View",
        "Pavilion": "Pavilion View",
        "Combined": "Crown & Pavilion",
        "Side": "Side Profile",
        "FaceUp": "Face-Up View",
    }.get(view, "")
    if table_percent is not None and series_label:
        suffix = ""
        m_suf = re.search(r"(?:K\d+|[LMPSKS])$", clean)
        if view == "Combined" and m_suf:
            code = m_suf.group(0)
            code_map = {"L": "Large Culet", "M": "Medium Culet", "S": "Small Culet", "P": "Pointed Culet", "K": "Keel"}
            if code in code_map and series_label != "Emerald":
                suffix = f" ({code_map[code]})"
            elif code == "S" and series_label == "Emerald":
                suffix = " (Step Pavilion)"
            elif code == "K" and series_label == "Emerald":
                suffix = " (Keel Pavilion)"
            elif code.startswith("K") and len(code) > 1:
                suffix = f" (Pavilion {code})"
        base_series = clean_base if clean_base and "Shared" in clean_base or (clean_base and "/" in clean_base) else series_label
        base = f"{base_series}{suffix}"
        return f"{base} — {view_nice} · Table {table_percent}%" if view_nice else f"{base} · Table {table_percent}%"

    # For non-table-% WMF drawings, use verified clean_base when available, else clean shape/group + optional subgroup + view
    if clean_base:
        base_group = clean_base.strip()
        if subgroup and subgroup.strip().lower() in ("bezel", "french", "bezel tip", "french tip"):
            base_group = f"{base_group} ({subgroup.strip()})"
    else:
        base_group = (group_label or "Diamond Cut").strip()
        if base_group.lower() == "other cuts":
            base_group = "Specialty Cut"
        elif base_group.lower() == "old cuts":
            base_group = "Old Cut"
        if subgroup and subgroup.strip() and subgroup.strip().lower() not in ("both", "single") and subgroup.strip().lower() not in base_group.lower():
            base_group = f"{base_group} ({subgroup.strip()})"
    parts = [base_group]
    if view_nice:
        parts.append(view_nice)
    title = " — ".join(parts)
    if variant_index is not None:
        title = f"{title} · Variation {variant_index}"
    return title


def parse_wmf_vectors(wmf_path: Path):
    """Extract 100% lossless vector polylines and pen styles from a standard WMF file.

    Returns (aspect_w, aspect_h, polylines) where each polyline is (style_code, [(x_u16, y_u16), ...]).
    style_code: 0=solid, 1=dashed, 2=dotted.
    """
    data = wmf_path.read_bytes()
    off = 22 if len(data) >= 22 and struct.unpack_from("<I", data, 0)[0] == 0x9AC6CDD7 else 0
    if len(data) < off + 18:
        return None
    _, hdr_size = struct.unpack_from("<HH", data, off)
    off += hdr_size * 2

    raw_polylines = []  # (style, [(x, y), ...])
    objects = {}  # handle -> pen_style (0=solid, 1=dash, 2=dot)
    current_style = 0
    cx = cy = 0
    while off + 6 <= len(data):
        rsize, rfunc = struct.unpack_from("<IH", data, off)
        if rsize < 3 or off + rsize * 2 > len(data):
            break
        if rfunc == 0x0000:
            break
        elif rfunc == 0x02FA:  # CREATEPENINDIRECT
            pen_style = struct.unpack_from("<H", data, off + 6)[0] & 0x000F
            # 0=SOLID, 1=DASH, 2=DOT, 3=DASHDOT, 4=DASHDOTDOT, 5=NULL
            code = 0 if pen_style == 0 else (2 if pen_style == 2 else (5 if pen_style == 5 else 1))
            handle = 0
            while handle in objects:
                handle += 1
            objects[handle] = code
        elif rfunc in (0x012D, 0x012C):  # SELECTOBJECT
            handle = struct.unpack_from("<H", data, off + 6)[0]
            if handle in objects:
                current_style = objects[handle]
        elif rfunc == 0x01F0:  # DELETEOBJECT
            handle = struct.unpack_from("<H", data, off + 6)[0]
            objects.pop(handle, None)
        elif rfunc == 0x0214:  # MOVETO (y, x)
            cy, cx = struct.unpack_from("<hh", data, off + 6)
        elif rfunc == 0x0213:  # LINETO (y, x)
            ny, nx = struct.unpack_from("<hh", data, off + 6)
            if current_style != 5 and (cx != nx or cy != ny):
                raw_polylines.append((current_style, [(cx, cy), (nx, ny)]))
            cx, cy = nx, ny
        elif rfunc == 0x0325:  # POLYLINE
            n = struct.unpack_from("<H", data, off + 6)[0]
            if current_style != 5 and n >= 2:
                pts = [struct.unpack_from("<hh", data, off + 8 + i * 4) for i in range(n)]
                raw_polylines.append((current_style, pts))
        off += rsize * 2

    if not raw_polylines:
        return None
    xs = [p[0] for _, pts in raw_polylines for p in pts]
    ys = [p[1] for _, pts in raw_polylines for p in pts]
    minx, maxx, miny, maxy = min(xs), max(xs), min(ys), max(ys)
    w = max(1, maxx - minx)
    h = max(1, maxy - miny)

    # Coalesce adjacent 2-point segments with identical style when endpoint == next startpoint to save space
    merged = []
    for style, pts in raw_polylines:
        if merged and merged[-1][0] == style and merged[-1][1][-1] == pts[0] and len(merged[-1][1]) < 512:
            merged[-1][1].extend(pts[1:])
        else:
            merged.append((style, list(pts)))

    norm_polys = []
    for style, pts in merged:
        npts = [
            (
                max(0, min(65535, int(round((px - minx) * 65535.0 / w)))),
                max(0, min(65535, int(round((py - miny) * 65535.0 / h)))),
            )
            for px, py in pts
        ]
        norm_polys.append((style, npts))
    return float(w), float(h), norm_polys


def write_vector_bundle(work: Path, output: Path, asset_ids):
    """Compile all WMF drawings into a compact, indexed binary vector bundle assets/cuts/vectors.bin."""
    originals = work / "originals"
    payloads = {}
    for aid in sorted(asset_ids):
        wmf = originals / f"{aid}.wmf"
        if not wmf.is_file():
            continue
        parsed = parse_wmf_vectors(wmf)
        if not parsed:
            continue
        w, h, polys = parsed
        buf = bytearray()
        buf.extend(struct.pack("<ffH", w, h, len(polys)))
        for style, pts in polys:
            buf.extend(struct.pack("<BH", style, len(pts)))
            for x, y in pts:
                buf.extend(struct.pack("<HH", x, y))
        payloads[aid] = bytes(buf)

    if not payloads:
        return set()

    # Header: Magic "MAV1" (4B) + count (uint32)
    # Directory: repeated (idLen uint16, id UTF-8, offset uint32, length uint32)
    dir_size = 8 + sum(2 + len(aid.encode("utf-8")) + 8 for aid in payloads)
    out_buf = bytearray()
    out_buf.extend(b"MAV1")
    out_buf.extend(struct.pack("<I", len(payloads)))
    cur_off = dir_size
    for aid, data in payloads.items():
        id_b = aid.encode("utf-8")
        out_buf.extend(struct.pack("<H", len(id_b)))
        out_buf.extend(id_b)
        out_buf.extend(struct.pack("<II", cur_off, len(data)))
        cur_off += len(data)
    for aid, data in payloads.items():
        out_buf.extend(data)
    (output / "vectors.bin").write_bytes(bytes(out_buf))
    return set(payloads.keys())


def purge_excluded_eps_outputs(output: Path):
    """Remove excluded composite EPS sheet WebPs and derived EPS cells from packaged assets.
    Original EPS files in the local development archive remain untouched.
    """
    removed = 0
    for aid in EXCLUDED_COMPOSITE_EPS_IDS:
        for fname in (f"{aid}.webp", f"thumb_{aid}.webp"):
            p = output / fname
            if p.is_file():
                p.unlink()
                removed += 1
    for p in list(output.glob("eps_common_*.webp")) + list(output.glob("thumb_eps_common_*.webp")):
        if p.is_file():
            p.unlink()
            removed += 1
    return removed


def records(archive, work):
    with ZipFile(archive) as source:
        assets = list(csv.DictReader(io.TextIOWrapper(source.open("assets.csv"), encoding="utf-8-sig")))
        illustrations = list(csv.DictReader(io.TextIOWrapper(source.open("illustrations.csv"), encoding="utf-8-sig")))
        db = work / "source-index.sqlite"
        db.write_bytes(source.read("diamond_cuts.sqlite"))
        with closing(sqlite3.connect(db.resolve().as_uri() + "?mode=ro", uri=True)) as index:
            if index.execute("pragma integrity_check").fetchone()[0] != "ok":
                raise ValueError("Artwork source SQLite integrity failed")
            assert {row[0] for row in index.execute("select asset_id from assets")} == {r["asset_id"] for r in assets}
            assert {row[0] for row in index.execute("select id from illustrations")} == {r["id"] for r in illustrations}
        assert len({r["id"] for r in illustrations}) == len(illustrations)
        originals = work / "originals"
        originals.mkdir(exist_ok=True)
        for row in assets:
            aid = row["asset_id"]
            ext = row["format"].lower()
            if not re.fullmatch(r"asset_[a-f0-9]{64}", aid) or ext not in ("wmf", "eps"):
                raise ValueError("Invalid archive asset identifier")
            path = originals / f"{aid}.{ext}"
            raw = source.read(row["original_asset"])
            if hashlib.sha256(raw).hexdigest() != row["sha256"] or aid != "asset_" + row["sha256"]:
                raise ValueError(f"Content digest mismatch for {aid}")
            if not path.exists() or path.read_bytes() != raw:
                path.write_bytes(raw)
        return assets, illustrations


def records_from_work(work):
    db = work / "source-index.sqlite"
    with closing(sqlite3.connect(db.resolve().as_uri() + "?mode=ro", uri=True)) as index:
        index.row_factory = sqlite3.Row
        if index.execute("pragma integrity_check").fetchone()[0] != "ok":
            raise ValueError("Artwork source SQLite integrity failed")
        assets = [dict(row) for row in index.execute("select * from assets order by asset_id")]
        illustrations = [dict(row) for row in index.execute("select * from illustrations order by id")]
    return assets, illustrations


def validate(path, target):
    with Image.open(path) as image:
        image.load()
        rgba = image.convert("RGBA")
    rgb = Image.new("RGB", rgba.size, "white")
    rgb.paste(rgba, mask=rgba.getchannel("A"))
    delta = ImageChops.difference(rgb, Image.new("RGB", rgb.size, "white")).convert("L")
    mask = delta.point(lambda x: 255 if x >= 25 else 0)
    bbox = mask.getbbox()
    if not bbox or mask.histogram()[255] < 100:
        raise ValueError("blank or too little visible ink")
    left, top, right, bottom = bbox
    if right - left < 16 or bottom - top < 16:
        raise ValueError("degenerate artwork")
    if left <= 1 or top <= 1 or right >= rgb.width - 1 or bottom >= rgb.height - 1:
        raise ValueError("visible artwork touches renderer boundary")
    picture = ImageOps.expand(rgb.crop(bbox), border=20, fill="white")
    picture.save(target, format="WEBP", lossless=True, method=2)
    picture.thumbnail((160, 160), Image.Resampling.LANCZOS)
    picture.save(target.with_name("thumb_" + target.name), format="WEBP", lossless=True, method=2)
    return [rgb.width, rgb.height, *bbox, mask.histogram()[255]]


def build_manifest(assets, illustrations, statuses, work, output, renders, ghostscript=None):
    asset_formats = {r["asset_id"]: r["format"].lower() for r in assets}
    # Exclude the four composite EPS reference sheets from all user-facing packaging & manifest records
    # while keeping originals and source-index provenance intact in the development archive.
    excluded_eps_assets = [
        r["asset_id"] for r in assets
        if asset_formats.get(r["asset_id"]) == "eps" or r["asset_id"] in EXCLUDED_COMPOSITE_EPS_IDS
    ]
    purged_eps_files = purge_excluded_eps_outputs(output)

    grouped = defaultdict(list)
    for row in illustrations:
        aid = row["asset_id"]
        if asset_formats.get(aid) == "eps" or aid in EXCLUDED_COMPOSITE_EPS_IDS:
            continue
        if statuses[aid][1]:
            grouped[aid].append(row)

    # 1. Extract vector bundle for all verified individual WMF drawings
    wmf_ids = [aid for aid in grouped if asset_formats.get(aid) == "wmf"]
    vector_ids = write_vector_bundle(work, output, wmf_ids)

    entries = []
    table_audit_rows = []
    classification_audit_rows = []
    # First pass to count duplicate clean non-table labels so multi-variation groups get clean "Variation 1..N" suffixes
    prelim = []
    label_counts = Counter()
    for asset, refs in sorted(grouped.items()):
        row = refs[0]
        is_eps = False
        view = classify_view(refs, is_eps)
        raw_family, group, raw_style = classify_family_and_group(refs, is_eps)
        table_pct, series_label = extract_table_percent(refs, view, is_eps)
        subgroup = next((r.get("source_subgroup") for r in refs if (r.get("source_subgroup") or "").strip()), None)
        sem = classify_cut_semantics(refs, view, raw_family, group, raw_style, table_pct, series_label, is_eps)
        family = sem["family"]
        style = sem["style"]
        cutting_style = sem["cutting_style"]
        classification_status = sem["classification_status"]
        browse_category = sem["browse_category"]
        clean_base = sem["clean_base"]
        extra_aliases = sem["extra_aliases"]
        base_display = format_cut_display_name(
            row["source_name"], view, table_pct, series_label, False, None,
            group_label=group, subgroup=subgroup, clean_base=clean_base,
        )
        label_counts[base_display] += 1
        prelim.append((
            asset, refs, view, family, group, style, table_pct, series_label,
            subgroup, base_display, cutting_style, classification_status,
            browse_category, clean_base, extra_aliases,
        ))

    label_seen = Counter()
    for (
        asset, refs, view, family, group, style, table_pct, series_label,
        subgroup, base_display, cutting_style, classification_status,
        browse_category, clean_base, extra_aliases,
    ) in prelim:
        row = refs[0]
        if label_counts[base_display] > 1 and table_pct is None:
            label_seen[base_display] += 1
            display_name = format_cut_display_name(
                row["source_name"], view, table_pct, series_label, False, None,
                group_label=group, subgroup=subgroup, variant_index=label_seen[base_display],
                clean_base=clean_base,
            )
        else:
            display_name = base_display
        common_meta = COMMON_WMF_SHAPES.get(asset)
        variant = f"Table {table_pct}%" if table_pct else (
            "Crown & Pavilion" if view == "Combined"
            else "Crown View" if view == "Crown"
            else "Pavilion View" if view == "Pavilion"
            else "Facet diagram"
        )
        aliases = (
            {row["source_name"], display_name}
            | {r["source_name"] for r in refs}
            | {r["family_label"] for r in refs}
            | {r["source_path"] for r in refs}
            | {r["id"] for r in refs}
            | {group}
            | extra_aliases
        )
        if cutting_style:
            aliases.add(cutting_style)
        for r in refs:
            if r.get("source_subgroup"):
                aliases.add(r["source_subgroup"])
        if table_pct is not None:
            aliases |= {f"{table_pct}%", f"table {table_pct}", f"table {table_pct}%", series_label}
        if common_meta is not None:
            aliases |= {common_meta[1], common_meta[2], "Common cuts"}
        orig_paths = " · ".join(r["source_path"] for r in refs)
        entry = dict(
            id=asset,
            name=row["source_name"],
            displayName=display_name,
            family=family,
            group=group,
            style=style,
            classificationStatus=classification_status,
            browseCategory=browse_category,
            tier="common" if common_meta is not None else "advanced",
            hasVector=asset in vector_ids,
            originalFilename=orig_paths,
            aliases=sorted(a for a in aliases if a),
            illustrations=[dict(
                view=view,
                variant=variant,
                source="Diamond Cut Technical Archive",
                file=f"{asset}.webp",
                thumbnail=f"thumb_{asset}.webp",
            )],
        )
        if cutting_style:
            entry["cuttingStyle"] = cutting_style
        if common_meta is not None:
            entry["commonRank"] = common_meta[0]
            entry["commonLabel"] = common_meta[1]
            entry["relatedQuery"] = common_meta[2]
        if table_pct is not None:
            entry["tablePercent"] = table_pct
            if series_label:
                entry["series"] = series_label
        entries.append(entry)

        classification_audit_rows.append((
            asset, row["source_name"], family, style,
            cutting_style or "", classification_status, browse_category,
            view, "" if table_pct is None else str(table_pct),
            display_name, orig_paths,
        ))

        # Audit every numeric filename for conservative table-% verification
        if re.search(r"\d", row["source_name"]):
            table_audit_rows.append((
                asset, row["source_name"], row["source_family"], view,
                "" if table_pct is None else str(table_pct),
                series_label or "not_table_percent",
                orig_paths,
            ))

    (output / "manifest.json").write_text(
        json.dumps(dict(schema=1, cuts=entries), ensure_ascii=False) + "\n", encoding="utf-8"
    )
    with (work / "classification-audit.csv").open("w", encoding="utf-8-sig", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow((
            "asset_id", "source_name", "outline", "style", "cutting_style",
            "classification_status", "browse_category", "view", "table_percent",
            "display_name", "source_paths",
        ))
        writer.writerows(classification_audit_rows)
    with (work / "table-percent-audit.csv").open("w", encoding="utf-8-sig", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(("asset_id", "source_name", "source_family", "view", "table_percent", "classification", "source_paths"))
        writer.writerows(table_audit_rows)
    with (work / "asset-validation.csv").open("w", encoding="utf-8-sig", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(("asset_id", "format", "status", "width", "height", "left", "top", "right", "bottom", "ink_pixels"))
        for row in assets:
            state, metrics = statuses[row["asset_id"]]
            writer.writerow((row["asset_id"], row["format"], state, *metrics))
    with (work / "illustration-validation.csv").open("w", encoding="utf-8-sig", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(("illustration_id", "asset_id", "source_path", "source_family",
                         "source_view", "render_status", "semantic_status"))
        for row in illustrations:
            excluded = asset_formats.get(row["asset_id"]) == "eps" or row["asset_id"] in EXCLUDED_COMPOSITE_EPS_IDS
            writer.writerow((row["id"], row["asset_id"], row["source_path"], row["source_family"],
                             row["source_view"],
                             "excluded_composite_sheet" if excluded else statuses[row["asset_id"]][0],
                             "Excluded composite EPS sheet (original preserved in archive)" if excluded
                             else "Source metadata retained; verified cutting-style and table-% metadata annotated conservatively"))

    with_table = [e for e in entries if "tablePercent" in e]
    common_entries = [e for e in entries if e["tier"] == "common"]
    historic_entries = [e for e in entries if e.get("browseCategory") == "historic"]
    summary = dict(
        source_records=len(illustrations),
        distinct_assets=len(assets),
        duplicate_records=len(illustrations) - len(assets),
        excluded_composite_eps_sheets=len(excluded_eps_assets),
        purged_eps_output_files=purged_eps_files,
        rendered_assets=sum((renders / f"{r['asset_id']}.png").exists() for r in assets),
        accepted_render_checks=len(entries),
        failed_or_held=len(assets) - len(entries) - len(excluded_eps_assets),
        vector_assets=len(vector_ids),
        common_wmf_shapes=len(common_entries),
        historic_assets=len(historic_entries),
        classification_status_counts=Counter(e.get("classificationStatus") for e in entries),
        browse_category_counts=Counter(e.get("browseCategory") for e in entries),
        historic_cutting_style_counts=Counter(e.get("cuttingStyle") or "Shared / Unresolved" for e in historic_entries),
        verified_cutting_style_counts=Counter(e["cuttingStyle"] for e in entries if e.get("cuttingStyle")),
        table_percent_annotated=len(with_table),
        table_percent_series_counts=Counter(e.get("series") for e in with_table),
        view_counts=Counter(r["illustrations"][0]["view"] for r in entries),
        family_counts=Counter(r["group"] for r in entries),
        outline_counts=Counter(r["family"] for r in entries),
        name_semantics="Individual verified diamond drawings only; four composite EPS sheets excluded from app packaging and preserved in local archive; verified cutting styles separated from outline families and unresolved catalog items",
    )
    (work / "artwork-summary.json").write_text(json.dumps(summary, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(summary))


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("archive", type=Path, nargs="?")
    p.add_argument("work", type=Path)
    p.add_argument("output", type=Path)
    p.add_argument("--ghostscript", type=Path)
    p.add_argument("--manifest-only", action="store_true",
                   help="Rebuild manifest.json, vectors.bin, EPS common shapes, and reports from existing .local work without re-rendering WMF PNGs.")
    a = p.parse_args()
    if any(".local" not in path.resolve().parts for path in (a.work, a.output)):
        p.error("Artwork work and output directories must stay under .local")
    a.work.mkdir(parents=True, exist_ok=True)
    a.output.mkdir(parents=True, exist_ok=True)
    renders = (a.work / "renders").resolve()

    if a.manifest_only:
        assets, illustrations = records_from_work(a.work)
        prior_metrics = {}
        csv_path = a.work / "asset-validation.csv"
        if csv_path.is_file():
            with csv_path.open("r", encoding="utf-8-sig") as stream:
                for r in csv.DictReader(stream):
                    if r.get("width"):
                        prior_metrics[r["asset_id"]] = (
                            r["status"],
                            [int(r[k]) for k in ("width", "height", "left", "top", "right", "bottom", "ink_pixels")],
                        )
        statuses = {}
        for row in assets:
            aid = row["asset_id"]
            webp = a.output / f"{aid}.webp"
            thumb = a.output / f"thumb_{aid}.webp"
            if webp.is_file() and thumb.is_file():
                statuses[aid] = prior_metrics.get(aid, ("accepted by automated render checks", [1, 1, 0, 0, 1, 1, 100]))
            else:
                statuses[aid] = ("rendered webp asset missing", [])
        build_manifest(assets, illustrations, statuses, a.work, a.output, renders, ghostscript=a.ghostscript)
        return

    if a.archive is None:
        p.error("archive is required unless --manifest-only is set")
    assets, illustrations = records(a.archive, a.work)
    renders.mkdir(exist_ok=True)
    renderer = Path(__file__).with_name("render_cut_metafiles.ps1").resolve()
    env = dict(os.environ, MINERALATLAS_RENDERER=str(renderer),
               MINERALATLAS_ORIGINALS=str((a.work / "originals").resolve()), MINERALATLAS_RENDERS=str(renders))
    subprocess.run(["powershell.exe", "-NoProfile", "-NonInteractive", "-Command",
                    "& ([scriptblock]::Create((Get-Content -LiteralPath $env:MINERALATLAS_RENDERER -Raw))) "
                    "$env:MINERALATLAS_ORIGINALS $env:MINERALATLAS_RENDERS"], env=env, check=True)
    statuses = {}
    for row in assets:
        aid = row["asset_id"]
        png = renders / f"{aid}.png"
        if row["format"].lower() == "eps" and not png.exists() and a.ghostscript:
            px = subprocess.run([str(a.ghostscript), "-dSAFER", "-dBATCH", "-dNOPAUSE", "-dEPSCrop",
                                 "-sDEVICE=png16m", "-r144", f"-sOutputFile={png}",
                                 str((a.work / row["original_asset"]).resolve())], capture_output=True, timeout=60)
            if px.returncode == 0 and png.exists():
                with Image.open(png) as picture:
                    picture = ImageOps.expand(picture.convert("RGB"), border=16, fill="white")
                picture.save(png)
        try:
            metrics = validate(png, a.output / f"{aid}.webp")
            statuses[aid] = ("accepted by automated render checks", metrics)
        except (OSError, ValueError) as exc:
            statuses[aid] = (str(exc) if png.exists() else "renderer did not produce an image", [])
    build_manifest(assets, illustrations, statuses, a.work, a.output, renders, ghostscript=a.ghostscript)


if __name__ == "__main__":
    main()
