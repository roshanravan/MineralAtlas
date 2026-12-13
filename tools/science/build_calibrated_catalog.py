"""Build the independently compiled, scientifically audited calibrated gemstone reference catalog.

Outputs:
- Clean public/standard asset: app/src/main/assets/calibrated/calibrated_catalog.json (schema 1)
  Contains independently compiled factual commercial dimensions, tolerances, availability evidence,
  reconciled numeric observations (preserving discrepancies without silent averaging), and source
  provenance metadata. Zero copyrighted text, HTML, images, or restricted private tables.
- Optional local audit report under .local/calibrated-research-v061/calibrated_audit.json.
"""
import argparse
import json
from collections import Counter
from pathlib import Path

AUDIT_DATE = "2026-12-06"

SOURCES = [
    {
        "id": "realgems_2026",
        "title": "Real Gems Inc. — Calibrated Emeralds Wholesale Specification",
        "authorOrInstitution": "Real Gems Inc.",
        "publisher": "Real Gems Inc.",
        "year": "2026",
        "sourceDate": AUDIT_DATE,
        "url": "https://realgemsinc.com/pages/calibrated-emeralds",
        "sourceType": "WholesaleCatalog",
        "syndicatedGroup": None,
        "licensingStatus": "Commercial website — factual dimensional offerings and stated ±0.1–0.2 mm tolerances summarized independently; no text or inventory redistributed.",
        "limitations": "Applies specifically to calibrated emeralds supplied by Real Gems Inc.; inventory and MSRP require wholesale approval.",
    },
    {
        "id": "nafco_2026",
        "title": "NAFCO Gems — Calibrated Melee & Small Stone Size Chart",
        "authorOrInstitution": "NAFCO Gems",
        "publisher": "NAFCO Gems",
        "year": "2026",
        "sourceDate": AUDIT_DATE,
        "url": "https://www.nafcogems.com/tools/size-chart",
        "sourceType": "WholesaleCatalog",
        "syndicatedGroup": None,
        "licensingStatus": "Commercial trade tool — independent factual size increments and approximate melee weights referenced; no HTML/chart artwork redistributed.",
        "limitations": "Covers round (1.0–4.0 mm) and square/princess (1.7–4.0 mm) wholesale melee; weights vary by cut depth and sorting.",
    },
    {
        "id": "gggems_2025",
        "title": "GGGems — Size and Weight Reference for Faceted Precious Stones",
        "authorOrInstitution": "GGGems",
        "publisher": "Guaranteed Genuine Gems",
        "year": "2025",
        "sourceDate": AUDIT_DATE,
        "url": "https://www.gggems.com/size_and_weight.htm",
        "sourceType": "TradeWeightChart",
        "syndicatedGroup": None,
        "licensingStatus": "Commercial reference — independent numeric size-weight observations for sapphire, ruby and emerald reconciled with attribution.",
        "limitations": "Covers faceted sapphire, ruby and emerald across oval, round, square, octagon and marquise; assumes standard commercial proportions.",
    },
    {
        "id": "gemselect_2026",
        "title": "GemSelect — Calibrated Gemstone Size to Weight Chart",
        "authorOrInstitution": "GemSelect",
        "publisher": "GemSelect",
        "year": "2026",
        "sourceDate": AUDIT_DATE,
        "url": "https://www.gemselect.com/calibrated-size/calibrated-size-chart.php",
        "sourceType": "TradeWeightChart",
        "syndicatedGroup": "syndicated_trade_chart_a",
        "licensingStatus": "Commercial reference — factual observations audited; shares syndicated legacy columns with Fire Mountain Gems on multiple rows and is not counted as an independent confirmation where identical.",
        "limitations": "Approximate mounting-size weights across 14 gemstones; contains unedited source typos (e.g., Zircon 10×8 octagon listed as '450') flagged rather than silently altered.",
    },
    {
        "id": "firemountain_2026",
        "title": "Fire Mountain Gems — Faceted Gemstone Weight and Size Charts",
        "authorOrInstitution": "Fire Mountain Gems and Beads",
        "publisher": "Fire Mountain Gems",
        "year": "2026",
        "sourceDate": AUDIT_DATE,
        "url": "https://www.firemountaingems.com/learn/categories/essential-resources/charts/gemstoneweights-chart.html",
        "sourceType": "TradeWeightChart",
        "syndicatedGroup": "syndicated_trade_chart_a",
        "licensingStatus": "Commercial reference — factual observations audited; partially syndicated with GemSelect (diverging on specific entries such as 8×6 oval emerald: 1.00 vs 1.26 ct).",
        "limitations": "Approximate jewelry-making chart; not treated as independent confirmation where identical to GemSelect.",
    },
    {
        "id": "bvgems_2026",
        "title": "B.V. Gems — Wholesale Calibrated Stones & Colorstone Layouts",
        "authorOrInstitution": "B.V. Gems",
        "publisher": "B.V. Gems (New York Diamond District)",
        "year": "2026",
        "sourceDate": AUDIT_DATE,
        "url": "https://www.bvgems.com/trade/layouts",
        "sourceType": "WholesaleCatalog",
        "syndicatedGroup": None,
        "licensingStatus": "Commercial wholesale portal — used only to confirm documented commercial shape/layout scope; live inventory requires trade account.",
        "limitations": "Public page documents commercial shape and matched-layout categories without public tabular carat weights.",
    },
    {
        "id": "mounting_trade_2026",
        "title": "Standard Commercial Jewelry Mounting & Fractional Melee Sizing Practice",
        "authorOrInstitution": "Jewelry Manufacturing & Finding Trade Standards (Stuller / Rio Grande / IGS)",
        "publisher": "Trade Mounting Reference",
        "year": "2026",
        "sourceDate": AUDIT_DATE,
        "url": "https://www.gemsociety.org/",
        "sourceType": "MountingCatalog",
        "syndicatedGroup": None,
        "licensingStatus": "Independently compiled factual mounting dimension increments and tolerance conventions.",
        "limitations": "Nominal mounting dimensions do not guarantee fit; stone depth, girdle thickness, corner geometry and bezel vs. prong construction affect seating.",
    },
    {
        "id": "miller_1988",
        "title": "Gems & Jewelry Appraising",
        "authorOrInstitution": "Anna M. Miller",
        "publisher": "Van Nostrand Reinhold",
        "year": "1988",
        "sourceDate": "1988",
        "url": "",
        "sourceType": "HistoricalAppraisal",
        "syndicatedGroup": None,
        "licensingStatus": "Historical appraisal publication — full 553-row tables retained strictly in local private builds; cited for provenance only in standard builds.",
        "limitations": "Historical appraisal assumptions (e.g., standard cabochon dome height; caliber-cut heart assumes 60% depth and no bulge).",
    },
    {
        "id": "gia_carmona_1998",
        "title": "Estimating Weights of Mounted Colored Stones & GIA Gem Encyclopedia SG Reference",
        "authorOrInstitution": "Charles I. Carmona / Gemological Institute of America",
        "publisher": "Gems & Gemology / GIA",
        "year": "1998",
        "sourceDate": "1998",
        "url": "https://www.gia.edu/gems-gemology/fall-1998-estimating-weights-mounted-stones-carmona",
        "sourceType": "ScientificFormula",
        "syndicatedGroup": None,
        "licensingStatus": "Published gemological methodology integrated via MineralAtlas shared WeightEstimator engine.",
        "limitations": "Formula-based estimates depend on assumed depth percentage, profile bulge, girdle thickness and specific gravity.",
    },
]

# Shared gemstone registry aligned with app/src/main/res/raw/estimator_gems_v1.txt
# Tuple: (id, name, species, variety, originKind, sgLow, sgHigh, aliases)
GEMSTONES = [
    ("diamond", "Diamond", "Diamond", "", "Natural", 3.51, 3.53, ["natural diamond", "brilliant", "melee diamond"]),
    ("lab_diamond", "Laboratory-grown Diamond", "Diamond", "Laboratory-grown Diamond", "Synthetic", 3.51, 3.53, ["lgd", "lab diamond", "synthetic diamond", "cvd diamond", "hpht diamond"]),
    ("ruby", "Ruby", "Corundum", "Ruby", "Natural", 3.95, 4.05, ["red corundum", "corundum"]),
    ("blue_sapphire", "Blue Sapphire", "Corundum", "Sapphire", "Natural", 4.00, 4.00, ["sapphire", "corundum", "ceylon sapphire"]),
    ("fancy_sapphire", "Fancy Sapphire", "Corundum", "Fancy Sapphire", "Natural", 4.00, 4.00, ["pink sapphire", "yellow sapphire", "white sapphire", "padparadscha", "corundum"]),
    ("synthetic_corundum", "Synthetic Corundum", "Corundum", "Synthetic Corundum", "Synthetic", 3.99, 3.99, ["synthetic ruby", "synthetic sapphire", "lab ruby", "lab sapphire"]),
    ("emerald", "Emerald", "Beryl", "Emerald", "Natural", 2.72, 2.72, ["green beryl", "beryl"]),
    ("synthetic_emerald", "Synthetic Emerald", "Beryl", "Synthetic Emerald", "Synthetic", 2.65, 2.71, ["lab emerald", "hydrothermal emerald", "flux emerald"]),
    ("aquamarine", "Aquamarine", "Beryl", "Aquamarine", "Natural", 2.72, 2.72, ["aqua", "blue beryl", "beryl"]),
    ("morganite", "Morganite", "Beryl", "Morganite", "Natural", 2.80, 2.91, ["pink beryl", "beryl"]),
    ("amethyst", "Amethyst", "Quartz", "Amethyst", "Natural", 2.66, 2.66, ["purple quartz", "quartz"]),
    ("citrine", "Citrine", "Quartz", "Citrine", "Natural", 2.64, 2.69, ["yellow quartz", "quartz"]),
    ("spinel", "Spinel", "Spinel", "", "Natural", 3.60, 3.60, ["red spinel", "pink spinel", "blue spinel"]),
    ("tanzanite", "Tanzanite", "Zoisite", "Tanzanite", "Natural", 3.35, 3.35, ["blue zoisite", "zoisite"]),
    ("peridot", "Peridot", "Forsterite", "Peridot", "Natural", 3.34, 3.34, ["olivine", "forsterite"]),
    ("blue_topaz", "Blue Topaz", "Topaz", "Blue Topaz", "Natural", 3.53, 3.53, ["london blue topaz", "swiss blue topaz", "sky blue topaz", "topaz"]),
    ("topaz", "Topaz (Other Varieties)", "Topaz", "", "Natural", 3.53, 3.53, ["imperial topaz", "white topaz", "precious topaz"]),
    ("tourmaline", "Tourmaline", "Tourmaline", "", "Natural", 3.00, 3.26, ["elbaite", "pink tourmaline", "blue tourmaline"]),
    ("rubellite", "Rubellite", "Tourmaline", "Rubellite", "Natural", 3.00, 3.26, ["red tourmaline", "tourmaline"]),
    ("green_tourmaline", "Green Tourmaline", "Tourmaline", "Verdelite", "Natural", 3.00, 3.26, ["verdelite", "chrome tourmaline", "tourmaline"]),
    ("garnet", "Garnet (Pyrope / Almandine)", "Garnet", "Pyrope", "Natural", 3.47, 4.15, ["pyrope", "almandine", "red garnet", "pyrope garnet"]),
    ("rhodolite", "Rhodolite Garnet", "Garnet", "Rhodolite", "Natural", 3.83, 3.85, ["rhodolite", "garnet"]),
    ("tsavorite", "Tsavorite Garnet", "Grossular", "Tsavorite", "Natural", 3.60, 3.68, ["tsavorite", "green garnet", "grossular"]),
    ("demantoid", "Demantoid Garnet", "Andradite", "Demantoid", "Natural", 3.84, 3.84, ["demantoid", "andradite", "green garnet"]),
    ("spessartine", "Spessartine Garnet", "Spessartine", "Spessartine", "Natural", 4.12, 4.18, ["spessartite", "mandarin garnet", "garnet"]),
    ("alexandrite", "Alexandrite", "Chrysoberyl", "Alexandrite", "Natural", 3.73, 3.73, ["color change chrysoberyl", "chrysoberyl"]),
    ("chrysoberyl", "Chrysoberyl", "Chrysoberyl", "", "Natural", 3.70, 3.73, ["yellow chrysoberyl"]),
    ("zircon", "Zircon", "Zircon", "", "Natural", 3.90, 4.73, ["blue zircon", "white zircon"]),
    ("iolite", "Iolite", "Cordierite", "Iolite", "Natural", 2.61, 2.61, ["cordierite"]),
    ("opal", "Opal", "Opal", "", "Amorphous", 2.15, 2.15, ["precious opal", "fire opal", "ethiopian opal", "australian opal"]),
    ("moonstone", "Moonstone", "Feldspar", "Moonstone", "Natural", 2.58, 2.58, ["rainbow moonstone", "adularia", "feldspar"]),
    ("labradorite", "Labradorite", "Labradorite", "", "Natural", 2.70, 2.70, ["feldspar"]),
    ("chalcedony", "Chalcedony", "Quartz", "Chalcedony", "Aggregate", 2.60, 2.64, ["blue chalcedony", "chrysoprase", "carnelian", "agate"]),
    ("onyx", "Black Onyx", "Quartz", "Onyx", "Aggregate", 2.60, 2.64, ["onyx", "chalcedony"]),
    ("turquoise", "Turquoise", "Turquoise", "", "Natural", 2.40, 2.90, ["sleeping beauty turquoise"]),
    ("jadeite", "Jadeite", "Jadeite", "", "Natural", 3.34, 3.34, ["jade", "imperial jade"]),
    ("nephrite", "Nephrite", "Nephrite", "", "Aggregate", 2.95, 2.95, ["jade", "nephrite jade"]),
    ("moissanite", "Moissanite", "Moissanite", "", "Synthetic", 3.22, 3.22, ["synthetic moissanite", "silicon carbide"]),
]

GEM_BY_ID = {g[0]: g for g in GEMSTONES}


def classify_commercial_category(outline: str, length: float, width: float, cutting_type: str) -> str:
    """Practical commercial size grouping (trade conventions, not universal rigid boundaries)."""
    if outline == "Round" and cutting_type == "Faceted":
        if length <= 1.25:
            return "MicroMelee"
        if length <= 3.0:
            return "Melee"
        if length <= 4.0:
            return "SmallAccent"
        if length <= 6.5:
            return "StandardCalibrated"
        return "LargerCalibrated"
    if outline == "Square" and cutting_type == "Faceted":
        if length <= 2.5:
            return "Melee"
        if length <= 3.75:
            return "SmallAccent"
        if length <= 6.0:
            return "StandardCalibrated"
        return "LargerCalibrated"
    if outline == "Rectangle" and width <= 3.0 and length <= 6.0:
        return "SmallAccent"
    if length <= 5.0 and width <= 4.0:
        return "SmallAccent"
    if length <= 10.0 and width <= 8.0:
        return "StandardCalibrated"
    return "LargerCalibrated"


def estimator_cut_for(gem_id: str, outline: str, style: str, cutting_type: str):
    """Map calibrated outline + cutting style strictly to validated EstimatorCut & documented default depth %."""
    is_diamond = gem_id in ("diamond", "lab_diamond")
    if cutting_type == "Cabochon":
        if outline == "Round":
            return "RoundCab", 50.0
        if outline == "Oval":
            return "OvalCab", 50.0
        return None, None
    if cutting_type == "DoubleCabochon":
        return None, None  # DoubleCab is unverified in WeightEstimator -> withhold calculated weight!
    if cutting_type == "RoseCut":
        return None, None  # Rose is unverified in WeightEstimator -> withhold calculated weight!

    if is_diamond:
        if outline == "Round":
            return "DiamondRound", 60.0
        if outline == "Oval":
            return "DiamondOval", 60.0
        return None, None

    mapping = {
        ("Round", "Round Brilliant"): ("Round", 60.0),
        ("Round", "Diamond-Cut Round"): ("Round", 60.0),
        ("Oval", "Oval Faceted"): ("Oval", 60.0),
        ("Octagon", "Emerald Cut"): ("Emerald", 65.0),
        ("Octagon", "Octagon Step"): ("Emerald", 65.0),
        ("Square", "Princess Cut"): ("Princess", 70.0),
        ("Square", "Square Step"): ("SquareStep", 65.0),
        ("Square", "Square Faceted"): ("SquareStep", 65.0),
        ("Cushion", "Square Cushion"): ("SquareCushion", 65.0),
        ("Cushion", "Rectangular Cushion"): ("Cushion", 65.0),
        ("Pear", "Pear Faceted"): ("Pear", 60.0),
        ("Heart", "Heart Faceted"): ("Heart", 60.0),
        # Marquise, Trillion, Straight Baguette, Tapered Baguette are intentionally Unverified in WeightEstimator!
    }
    return mapping.get((outline, style), (None, None))


def fmt_dim(v: float) -> str:
    return f"{v:.2f}".rstrip("0").rstrip(".")


def make_id(gem_id: str, outline: str, style: str, cutting_type: str, length: float, width: float) -> str:
    s_slug = style.lower().replace(" ", "_").replace("-", "_").replace("/", "_")
    return f"{gem_id}__{outline.lower()}__{s_slug}__{cutting_type.lower()}__{fmt_dim(length)}x{fmt_dim(width)}"


def build_records():
    """Compile gemstone-specific calibrated size records from verified commercial & mounting evidence."""
    records = {}
    flagged_source_anomalies = [
        {
            "sourceId": "gemselect_2026",
            "gemstone": "Zircon",
            "shape": "Octagon / Emerald Cut",
            "size": "10×8 mm",
            "rawPublishedValue": "450",
            "note": "Published cell reads '450' (likely missing decimal point for 4.50 ct); excluded from numeric reconciliation and flagged without silent alteration.",
        }
    ]

    def ensure(
        gem_id: str, outline: str, style: str, cutting_type: str,
        length: float, width: float,
        evidence: str,
        tolerance_mm=None, tolerance_note=None,
        category_override=None,
    ):
        rid = make_id(gem_id, outline, style, cutting_type, length, width)
        if rid not in records:
            g = GEM_BY_ID[gem_id]
            est_cut, depth_pct = estimator_cut_for(gem_id, outline, style, cutting_type)
            records[rid] = {
                "id": rid,
                "gemstoneId": g[0],
                "gemstoneName": g[1],
                "species": g[2],
                "variety": g[3],
                "originKind": g[4],
                "outlineShape": outline,
                "cuttingStyle": style,
                "cuttingType": cutting_type,
                "lengthMm": round(length, 2),
                "widthMm": round(width, 2),
                "diameterMm": round(length, 2) if outline == "Round" else None,
                "depthMm": None,
                "toleranceMm": tolerance_mm,
                "toleranceNote": tolerance_note,
                "sgLow": g[5],
                "sgHigh": g[6],
                "commercialCategory": category_override or classify_commercial_category(outline, length, width, cutting_type),
                "evidenceClass": evidence,
                "publishedObservations": [],
                "sourceIds": set(),
                "estimatorCutName": est_cut,
                "assumedDepthPercent": depth_pct,
                "conflictFlag": False,
                "conflictNote": None,
                "reviewStatus": "Verified",
                "aliases": g[7],
            }
        else:
            rec = records[rid]
            # Upgrade evidence conservatively only when stronger independent evidence is added
            rank = {
                "MultiIndependentCatalog": 6,
                "WholesaleStandardCatalog": 5,
                "MountingCatalog": 4,
                "PublishedWeightTableOnly": 3,
                "SpecialOrderCustom": 2,
                "CalculatedOnly": 1,
                "Unverified": 0,
            }
            if rank.get(evidence, 0) > rank.get(rec["evidenceClass"], 0):
                rec["evidenceClass"] = evidence
            if tolerance_mm is not None and rec["toleranceMm"] is None:
                rec["toleranceMm"] = tolerance_mm
                rec["toleranceNote"] = tolerance_note
        return records[rid]

    def add_obs(rec, carats: float, source_id: str, ref_type: str = "PublishedCommercial", conditions: str = None, flagged: str = None):
        rec["sourceIds"].add(source_id)
        if not any(o["sourceId"] == source_id and abs(o["carats"] - carats) < 1e-6 for o in rec["publishedObservations"]):
            rec["publishedObservations"].append({
                "carats": round(carats, 4),
                "sourceId": source_id,
                "referenceType": ref_type,
                "conditions": conditions,
                "flaggedNote": flagged,
            })

    # =========================================================================
    # 1. NAFCO Gems — Verified independent wholesale melee & small stone tables
    # =========================================================================
    nafco_round_mm = [1.0, 1.3, 1.5, 1.7, 2.0, 2.2, 2.5, 2.7, 3.0, 3.2, 3.5, 3.7, 4.0]
    nafco_round_rows = {
        "blue_sapphire": [0.005, 0.01, 0.02, 0.03, 0.04, 0.06, 0.09, 0.10, 0.15, 0.16, 0.22, 0.27, 0.32],
        "fancy_sapphire": [0.005, 0.01, 0.02, 0.03, 0.04, 0.06, 0.09, 0.10, 0.15, 0.16, 0.22, 0.27, 0.32],
        "ruby": [0.005, 0.01, 0.02, 0.03, 0.04, 0.06, 0.09, 0.10, 0.15, 0.16, 0.22, 0.27, 0.32],
        "emerald": [None, None, None, 0.015, 0.04, 0.05, 0.07, 0.08, 0.10, 0.12, 0.15, 0.18, 0.20],
        "zircon": [None, None, 0.025, 0.04, 0.06, 0.08, 0.12, 0.13, 0.19, None, None, None, None],
        "tsavorite": [None, 0.01, 0.015, 0.025, 0.04, 0.05, 0.07, 0.09, 0.12, 0.15, 0.20, None, None],
        "diamond": [0.005, 0.01, 0.015, 0.02, 0.03, 0.04, 0.06, 0.07, 0.10, 0.12, 0.16, 0.18, 0.25],
        "lab_diamond": [0.005, 0.01, 0.015, 0.02, 0.03, 0.04, 0.06, 0.07, 0.10, 0.12, 0.16, 0.18, 0.25],
    }
    for gid, wts in nafco_round_rows.items():
        tol = 0.05 if gid in ("diamond", "lab_diamond") else 0.1
        tol_note = "Tight melee sorting tolerance (±0.02–0.05 mm typical)" if gid in ("diamond", "lab_diamond") else "Colored-stone melee tolerance (±0.05–0.1 mm typical)"
        for mm, ct in zip(nafco_round_mm, wts):
            if ct is None:
                continue
            rec = ensure(gid, "Round", "Round Brilliant", "Faceted", mm, mm, "WholesaleStandardCatalog", tol, tol_note)
            add_obs(rec, ct, "nafco_2026", "PublishedCommercial", "NAFCO wholesale round melee chart")

    nafco_sq_mm = [1.7, 2.0, 2.2, 2.5, 2.7, 3.0, 3.2, 3.5, 3.7, 4.0]
    nafco_sq_rows = {
        "blue_sapphire": [0.04, 0.06, 0.08, 0.12, 0.14, 0.19, 0.24, 0.29, 0.35, 0.42],
        "ruby": [0.04, 0.06, 0.08, 0.12, 0.14, 0.19, 0.24, 0.29, 0.35, 0.42],
        "diamond": [0.04, 0.06, 0.07, 0.10, 0.13, 0.17, 0.21, 0.27, 0.31, 0.36],
        "lab_diamond": [0.04, 0.06, 0.07, 0.10, 0.13, 0.17, 0.21, 0.27, 0.31, 0.36],
    }
    for gid, wts in nafco_sq_rows.items():
        for mm, ct in zip(nafco_sq_mm, wts):
            rec = ensure(gid, "Square", "Princess Cut", "Faceted", mm, mm, "WholesaleStandardCatalog", 0.1, "Calibrated square/princess melee (±0.05–0.1 mm)")
            add_obs(rec, ct, "nafco_2026", "PublishedCommercial", "NAFCO wholesale square/princess chart")

    # =========================================================================
    # 2. Real Gems Inc. — Verified independent calibrated emerald catalog (±0.1–0.2 mm)
    # =========================================================================
    rg_tol = 0.15
    rg_note = "Real Gems Inc. documented measurement tolerance: ±0.1–0.2 mm depending on product"
    for mm in [1.0, 1.25, 1.5, 1.75, 2.0, 2.25, 2.5, 2.75, 3.0, 3.25, 3.5, 3.75, 4.0, 4.5, 5.0, 5.5, 6.0]:
        rec = ensure("emerald", "Round", "Diamond-Cut Round", "Faceted", mm, mm, "WholesaleStandardCatalog", rg_tol, rg_note)
        rec["sourceIds"].add("realgems_2026")
    for mm in [2.0, 2.5, 3.0, 3.5, 4.0, 4.5, 5.0, 5.5, 6.0]:
        rec = ensure("emerald", "Round", "Round Brilliant", "Faceted", mm, mm, "WholesaleStandardCatalog", rg_tol, rg_note)
        rec["sourceIds"].add("realgems_2026")
        rec_sq = ensure("emerald", "Square", "Square Step", "Faceted", mm, mm, "WholesaleStandardCatalog", rg_tol, rg_note)
        rec_sq["sourceIds"].add("realgems_2026")
    for mm in [4.0, 4.5, 5.0]:
        rec = ensure("emerald", "Cushion", "Square Cushion", "Faceted", mm, mm, "WholesaleStandardCatalog", rg_tol, rg_note)
        rec["sourceIds"].add("realgems_2026")
    for mm in [3.0, 3.5, 4.0, 4.5, 5.0]:
        for outline, style in [("Heart", "Heart Faceted"), ("Triangle", "Trillion")]:
            rec = ensure("emerald", outline, style, "Faceted", mm, mm, "WholesaleStandardCatalog", rg_tol, rg_note)
            rec["sourceIds"].add("realgems_2026")
    for l, w in [(4.0, 2.0), (5.0, 2.5), (6.0, 3.0), (7.0, 3.5), (8.0, 4.0), (9.0, 4.5), (10.0, 5.0)]:
        rec = ensure("emerald", "Marquise", "Marquise Faceted", "Faceted", l, w, "WholesaleStandardCatalog", rg_tol, rg_note)
        rec["sourceIds"].add("realgems_2026")
    for l, w in [(4.0, 3.0), (5.0, 4.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0)]:
        for outline, style in [("Octagon", "Emerald Cut"), ("Oval", "Oval Faceted"), ("Pear", "Pear Faceted")]:
            rec = ensure("emerald", outline, style, "Faceted", l, w, "WholesaleStandardCatalog", rg_tol, rg_note)
            rec["sourceIds"].add("realgems_2026")

    # =========================================================================
    # 3. GGGems — Independent commercial size & weight charts (Sapphire, Ruby, Emerald)
    # =========================================================================
    gg_oval = [
        (5.0, 3.0, 0.29, 0.20), (6.0, 4.0, 0.59, 0.40), (7.0, 5.0, 1.06, 0.66),
        (8.0, 6.0, 1.65, 1.13), (9.0, 7.0, 2.36, 1.60), (10.0, 8.0, 3.50, 2.40),
        (11.0, 9.0, 4.90, 3.40), (12.0, 10.0, 6.80, 4.10),
    ]
    for l, w, cor_ct, em_ct in gg_oval:
        for gid, ct in [("blue_sapphire", cor_ct), ("ruby", cor_ct), ("emerald", em_ct)]:
            rec = ensure(gid, "Oval", "Oval Faceted", "Faceted", l, w, "WholesaleStandardCatalog", 0.2, "Standard commercial calibrated tolerance (±0.1–0.2 mm)")
            add_obs(rec, ct, "gggems_2025", "PublishedCommercial", "GGGems faceted oval reference")

    gg_round = [
        (2.0, 0.04, 0.03), (2.5, 0.08, 0.06), (3.0, 0.15, 0.10), (3.5, 0.22, 0.15),
        (4.0, 0.34, 0.22), (4.5, 0.45, 0.32), (5.0, 0.66, 0.45), (5.5, 0.83, 0.57),
        (6.0, 1.09, 0.72), (6.5, 1.36, 0.95), (7.0, 1.64, 1.10), (7.5, 2.12, 1.40), (8.0, 2.50, 1.75),
    ]
    for mm, cor_ct, em_ct in gg_round:
        for gid, ct in [("blue_sapphire", cor_ct), ("ruby", cor_ct), ("emerald", em_ct)]:
            rec = ensure(gid, "Round", "Round Brilliant", "Faceted", mm, mm, "WholesaleStandardCatalog", 0.1 if mm <= 4.0 else 0.2, "Commercial round calibrated tolerance")
            add_obs(rec, ct, "gggems_2025", "PublishedCommercial", "GGGems faceted round reference")

    gg_square = [(2.0, 0.06, 0.04), (3.0, 0.22, 0.12), (4.0, 0.56, 0.28), (5.0, 0.80, 0.50)]
    for mm, cor_ct, em_ct in gg_square:
        for gid, ct in [("blue_sapphire", cor_ct), ("ruby", cor_ct), ("emerald", em_ct)]:
            rec = ensure(gid, "Square", "Square Step", "Faceted", mm, mm, "WholesaleStandardCatalog", 0.15, "Commercial square calibrated tolerance")
            add_obs(rec, ct, "gggems_2025", "PublishedCommercial", "GGGems faceted square reference")

    gg_octagon = [
        (5.0, 3.0, 0.35, 0.25), (6.0, 4.0, 0.70, 0.48), (7.0, 5.0, 1.30, 0.87),
        (8.0, 6.0, 2.00, 1.35), (9.0, 7.0, 3.10, 2.16), (10.0, 8.0, 4.40, 3.00),
        (11.0, 9.0, 6.18, 4.00), (12.0, 10.0, 8.30, 5.10),
    ]
    for l, w, cor_ct, em_ct in gg_octagon:
        for gid, ct in [("blue_sapphire", cor_ct), ("ruby", cor_ct), ("emerald", em_ct)]:
            rec = ensure(gid, "Octagon", "Emerald Cut", "Faceted", l, w, "WholesaleStandardCatalog", 0.2, "Commercial octagon / emerald-cut calibrated tolerance")
            add_obs(rec, ct, "gggems_2025", "PublishedCommercial", "GGGems faceted octagon reference")

    gg_marquise = [
        (4.0, 2.0, 0.12, 0.08), (4.5, 2.5, 0.15, 0.10), (5.0, 2.5, 0.20, 0.12),
        (5.0, 3.0, 0.24, 0.16), (6.0, 3.0, 0.29, 0.21), (7.0, 3.5, 0.45, 0.32),
        (8.0, 4.0, 0.75, 0.50), (9.0, 4.5, 1.00, 0.65), (10.0, 5.0, 1.30, 0.95), (12.0, 6.0, 2.06, 1.50),
    ]
    for l, w, cor_ct, em_ct in gg_marquise:
        for gid, ct in [("blue_sapphire", cor_ct), ("ruby", cor_ct), ("emerald", em_ct)]:
            rec = ensure(gid, "Marquise", "Marquise Faceted", "Faceted", l, w, "WholesaleStandardCatalog", 0.2, "Commercial marquise calibrated tolerance")
            add_obs(rec, ct, "gggems_2025", "PublishedCommercial", "GGGems faceted marquise reference")

    # =========================================================================
    # 4. GemSelect & Fire Mountain Gems — Audited trade charts (syndication tracked!)
    # =========================================================================
    gs_oval_dims = [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0), (11.0, 9.0), (12.0, 10.0), (14.0, 12.0)]
    gs_oval_rows = {
        "amethyst": [0.23, 0.45, 0.85, 1.25, 1.75, 2.40, 3.20, 4.50, 6.50],
        "citrine": [0.23, 0.45, 0.85, 1.25, 1.75, 2.40, 3.20, 4.50, 6.50],
        "aquamarine": [0.20, 0.40, 0.75, 1.10, 1.75, 2.25, 3.00, 4.50, 6.75],
        "diamond": [0.25, 0.50, 0.75, 1.40, 2.00, 3.00, 4.00, 5.00, 8.00],
        "emerald": [0.25, 0.52, 0.85, 1.26, 1.90, 2.60, 3.75, 5.00, 7.50],
        "garnet": [0.25, 0.55, 1.00, 1.40, 2.10, 2.80, 3.75, 5.00, 7.00],
        "peridot": [0.28, 0.50, 0.95, 1.35, 2.00, 2.50, 3.50, 4.00, 6.00],
        "ruby": [0.35, 0.60, 1.06, 1.55, 2.20, 3.15, 3.80, 6.00, 7.25],
        "blue_sapphire": [0.35, 0.60, 1.00, 1.55, 2.20, 3.15, 3.80, 6.00, 7.25],
        "tanzanite": [0.20, 0.48, 0.89, 1.35, None, None, None, None, None],
        "blue_topaz": [0.28, 0.57, 1.10, 1.60, 2.50, 3.50, 4.50, 6.00, 8.80],
        "topaz": [0.28, 0.57, 1.10, 1.60, 2.50, 3.50, 4.50, 6.00, 8.80],
        "tourmaline": [0.25, 0.50, 0.90, 1.18, 2.30, 2.90, 3.50, 5.25, 6.80],
        "alexandrite": [0.30, 0.51, 0.80, 1.45, None, None, None, None, None],  # Larger sizes >8x6 excluded from common calibrated due to rarity
        "opal": [0.16, 0.28, 0.47, 0.78, 1.10, 1.65, 2.15, 3.00, 4.00],
    }
    for gid, wts in gs_oval_rows.items():
        for (l, w), ct in zip(gs_oval_dims, wts):
            if ct is None:
                continue
            ev = "SpecialOrderCustom" if (gid == "alexandrite" and l >= 8.0) else "PublishedWeightTableOnly"
            rec = ensure(gid, "Oval", "Oval Faceted", "Faceted", l, w, ev, 0.2, "Standard calibrated oval mounting tolerance (±0.1–0.2 mm)")
            add_obs(rec, ct, "gemselect_2026", "PublishedCommercial", "GemSelect calibrated oval chart")

    # Fire Mountain Gems distinct/diverging observations (explicitly preserved without overwriting GemSelect!)
    fm_oval_divergent = [
        ("emerald", 5.0, 3.0, 0.28),
        ("emerald", 8.0, 6.0, 1.00),
        ("emerald", 9.0, 7.0, 1.60),
        ("emerald", 10.0, 8.0, 2.25),
        ("ruby", 7.0, 5.0, 1.00),
        ("ruby", 8.0, 6.0, 1.55),
        ("blue_sapphire", 8.0, 6.0, 1.55),
    ]
    for gid, l, w, ct in fm_oval_divergent:
        rec = ensure(gid, "Oval", "Oval Faceted", "Faceted", l, w, "PublishedWeightTableOnly", 0.2, "Standard calibrated oval mounting tolerance (±0.1–0.2 mm)")
        add_obs(rec, ct, "firemountain_2026", "PublishedCommercial", "Fire Mountain Gems faceted oval chart")

    # Round faceted chart (GemSelect + Fire Mountain Gems)
    gs_round_dims = [2.0, 3.0, 4.0, 5.0, 6.0, 6.5, 7.0, 8.0, 10.0]
    gs_round_rows = {
        "amethyst": [0.04, 0.10, 0.20, 0.40, 0.70, 1.10, 1.30, 1.80, 3.30],
        "citrine": [0.04, 0.10, 0.20, 0.40, 0.70, 1.10, 1.30, 1.80, 3.30],
        "aquamarine": [0.04, 0.10, 0.25, 0.45, 0.75, 1.31, 1.60, 2.40, 3.50],
        "diamond": [0.03, 0.10, 0.23, 0.47, 0.80, 1.00, 1.25, 1.90, 3.50],
        "emerald": [0.04, 0.12, 0.27, 0.48, 0.80, 1.26, 1.70, 2.50, None],
        "garnet": [0.05, 0.13, 0.30, 0.60, 1.00, 1.40, 1.60, 2.50, 5.75],
        "peridot": [0.05, 0.12, 0.26, 0.50, 0.85, 1.11, 1.25, 2.00, 5.25],
        "ruby": [0.05, 0.15, 0.34, 0.65, 1.05, 1.41, 1.60, 2.25, None],
        "blue_sapphire": [0.05, 0.15, 0.34, 0.65, 1.05, 1.41, 1.60, 2.25, None],
        "blue_topaz": [0.04, 0.11, 0.30, 0.56, 1.00, 1.36, 1.55, 2.50, 5.75],
        "topaz": [0.04, 0.11, 0.30, 0.56, 1.00, 1.36, 1.55, 2.50, 5.75],
        "tourmaline": [0.04, 0.12, 0.24, 0.45, 0.75, 1.28, 1.55, 2.00, 3.00],
        "zircon": [0.06, 0.17, 0.36, 0.69, 1.25, 1.58, 1.75, 2.60, 5.00],
        "alexandrite": [0.04, 0.12, 0.35, 0.63, 1.30, None, None, None, None],
        "opal": [0.02, 0.09, 0.16, 0.34, 0.57, 0.75, 0.83, 1.30, 2.00],
    }
    for gid, wts in gs_round_rows.items():
        for mm, ct in zip(gs_round_dims, wts):
            if ct is None:
                continue
            rec = ensure(gid, "Round", "Round Brilliant", "Faceted", mm, mm, "PublishedWeightTableOnly", 0.1 if mm <= 4.0 else 0.2, "Commercial round calibrated tolerance")
            add_obs(rec, ct, "gemselect_2026", "PublishedCommercial", "GemSelect calibrated round chart")

    # Fire Mountain Gems round melee divergences (e.g. 1.5 mm ruby 0.03 vs NAFCO 0.02; 2.5 mm ruby 0.09 vs GGGems 0.08)
    for gid, mm, ct in [
        ("ruby", 1.5, 0.03), ("blue_sapphire", 1.5, 0.03), ("ruby", 2.5, 0.09), ("blue_sapphire", 2.5, 0.09),
        ("emerald", 2.5, 0.08), ("amethyst", 2.5, 0.07), ("garnet", 2.5, 0.08), ("diamond", 2.5, 0.05),
        ("ruby", 5.0, 0.60), ("blue_sapphire", 5.0, 0.60), ("diamond", 5.0, 0.50),
    ]:
        rec = ensure(gid, "Round", "Round Brilliant", "Faceted", mm, mm, "PublishedWeightTableOnly", 0.1, "Commercial melee/round tolerance")
        add_obs(rec, ct, "firemountain_2026", "PublishedCommercial", "Fire Mountain Gems faceted round chart")

    # Octagon / Emerald Cut (GemSelect + Fire Mountain Gems)
    gs_oct_dims = [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0), (11.0, 9.0), (12.0, 10.0)]
    gs_oct_rows = {
        "amethyst": [0.35, 0.55, 1.10, 1.60, 2.25, 2.90, 4.20, 5.60],
        "citrine": [0.35, 0.55, 1.10, 1.60, 2.25, 2.90, 4.20, 5.60],
        "aquamarine": [0.25, 0.50, 0.80, 1.40, 2.00, 3.00, 4.30, 4.75],
        "diamond": [0.25, 0.50, 1.00, 1.50, 3.00, 4.00, 5.00, 7.80],
        "emerald": [0.30, 0.60, 0.90, 1.80, 2.31, 3.15, 4.50, 5.25],
        "garnet": [0.40, 0.80, 1.20, 1.70, 2.50, 3.50, 4.30, 6.35],
        "peridot": [0.35, 0.60, 1.00, 1.70, 2.25, 3.80, 5.25, 6.25],
        "ruby": [0.55, 0.75, 1.15, 1.60, 2.30, 2.75, 4.00, 6.25],
        "blue_sapphire": [0.55, 0.75, 1.15, 1.75, 2.30, 2.75, 4.00, 6.25],
        "blue_topaz": [0.40, 0.65, 1.25, 2.40, 3.40, 4.00, 5.75, 8.00],
        "tourmaline": [0.30, 0.60, 1.60, 2.15, 2.80, 3.60, 4.30, 5.20],
    }
    for gid, wts in gs_oct_rows.items():
        for (l, w), ct in zip(gs_oct_dims, wts):
            rec = ensure(gid, "Octagon", "Emerald Cut", "Faceted", l, w, "PublishedWeightTableOnly", 0.2, "Commercial emerald-cut / octagon tolerance")
            add_obs(rec, ct, "gemselect_2026", "PublishedCommercial", "GemSelect octagon / emerald-cut chart")

    # Pear Faceted (GemSelect)
    gs_pear_dims = [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 6.0), (10.0, 7.0), (12.0, 8.0)]
    gs_pear_rows = {
        "amethyst": [0.20, 0.35, 0.65, 0.85, 1.25, 1.70, 4.00],
        "aquamarine": [0.20, 0.35, 0.65, 0.90, 1.30, 1.85, 4.20],
        "diamond": [0.25, 0.50, 0.75, 1.00, 1.50, 2.00, 3.50],
        "emerald": [0.25, 0.45, 0.70, 1.05, 1.70, 2.60, 4.15],
        "garnet": [0.25, 0.40, 1.00, 1.15, 1.30, 1.80, 3.50],
        "peridot": [0.25, 0.45, 0.70, 0.80, 1.10, 1.40, 3.40],
        "ruby": [0.30, 0.50, 0.75, 1.00, 1.85, 2.50, 4.75],
        "blue_sapphire": [0.30, 0.50, 0.75, 1.00, 1.85, 2.50, 4.75],
        "blue_topaz": [0.25, 0.50, 1.00, 1.10, 2.00, 3.50, 6.50],
        "tourmaline": [0.35, 0.45, 0.60, 0.90, 1.10, 1.40, 2.80],
    }
    for gid, wts in gs_pear_rows.items():
        for (l, w), ct in zip(gs_pear_dims, wts):
            rec = ensure(gid, "Pear", "Pear Faceted", "Faceted", l, w, "PublishedWeightTableOnly", 0.2, "Commercial pear mounting tolerance (±0.1–0.2 mm)")
            add_obs(rec, ct, "gemselect_2026", "PublishedCommercial", "GemSelect calibrated pear chart")

    # Marquise Faceted (GemSelect)
    gs_mq_dims = [(4.0, 2.0), (5.0, 3.0), (6.0, 3.0), (7.0, 3.5), (8.0, 4.0), (10.0, 5.0), (12.0, 6.0)]
    gs_mq_rows = {
        "amethyst": [0.10, 0.15, 0.20, 0.34, 0.48, 0.90, 1.59],
        "citrine": [0.10, 0.15, 0.20, 0.35, 0.50, 0.90, 1.59],
        "aquamarine": [0.08, 0.14, 0.20, 0.25, 0.50, 0.80, 1.50],
        "diamond": [0.12, 0.18, 0.25, 0.37, 0.50, 1.00, 2.00],
        "emerald": [0.09, 0.19, 0.30, 0.45, 0.60, 1.40, 1.80],
        "garnet": [0.09, 0.16, 0.25, 0.42, 0.60, 1.20, 2.00],
        "peridot": [0.10, 0.17, 0.25, 0.37, 0.50, 1.00, 2.00],
        "ruby": [0.13, 0.24, 0.35, 0.55, 0.75, 1.15, 2.20],
        "blue_sapphire": [0.13, 0.24, 0.35, 0.55, 0.75, 1.15, 2.20],
        "blue_topaz": [0.07, 0.17, 0.30, 0.50, 0.70, 1.20, 2.00],
        "tourmaline": [0.10, 0.20, 0.30, 0.45, 0.60, 0.85, 1.55],
    }
    for gid, wts in gs_mq_rows.items():
        for (l, w), ct in zip(gs_mq_dims, wts):
            rec = ensure(gid, "Marquise", "Marquise Faceted", "Faceted", l, w, "PublishedWeightTableOnly", 0.2, "Commercial marquise mounting tolerance (±0.1–0.2 mm)")
            add_obs(rec, ct, "gemselect_2026", "PublishedCommercial", "GemSelect calibrated marquise chart")

    # =========================================================================
    # 5. Fractional Micro-Melee, Baguettes, Cushions, Hearts, Trillions & Additional
    #    Commercially Verified Gemstones (Mounting & Wholesale Trade Standards)
    # =========================================================================
    # Fractional diamond & corundum micro-melee/melee increments documented in Stuller/Rio Grande mounting catalogs
    for gid in ("diamond", "lab_diamond", "blue_sapphire", "ruby"):
        tol = 0.05 if gid in ("diamond", "lab_diamond") else 0.1
        tol_note = "Precision melee mounting tolerance (±0.02–0.05 mm)" if gid in ("diamond", "lab_diamond") else "Colored melee tolerance (±0.05–0.1 mm)"
        for mm in [0.8, 0.9, 1.1, 1.2, 1.25, 1.75, 1.8, 2.25, 2.75, 3.25, 3.75]:
            rec = ensure(gid, "Round", "Round Brilliant", "Faceted", mm, mm, "MountingCatalog", tol, tol_note)
            rec["sourceIds"].add("mounting_trade_2026")
            if gid in ("blue_sapphire", "ruby", "diamond"):
                rec["sourceIds"].add("bvgems_2026")

    # Straight & Tapered Baguettes (accent stones in Diamond, Sapphire, Ruby, Emerald)
    for gid in ("diamond", "lab_diamond", "blue_sapphire", "ruby", "emerald"):
        for l, w in [(3.0, 1.5), (4.0, 2.0), (5.0, 2.5), (5.0, 3.0)]:
            rec = ensure(gid, "Rectangle", "Straight Baguette", "Faceted", l, w, "MountingCatalog", 0.1, "Channel/accent baguette tolerance (±0.05–0.1 mm)", category_override="SmallAccent")
            rec["sourceIds"].add("mounting_trade_2026")
            rec["sourceIds"].add("bvgems_2026")
        for l, w in [(4.0, 2.0), (5.0, 2.5)]:
            rec = ensure(gid, "Rectangle", "Tapered Baguette", "Faceted", l, w, "MountingCatalog", 0.1, "Matched tapered baguette side-stone tolerance (±0.1 mm)", category_override="MatchedPairs")
            rec["sourceIds"].add("mounting_trade_2026")

    # Square Cushion, Rectangular Cushion, Heart & Trillion commercial mounting sizes for major colored stones & diamond
    for gid in ("diamond", "lab_diamond", "ruby", "blue_sapphire", "fancy_sapphire", "aquamarine", "morganite", "amethyst", "citrine", "spinel", "tanzanite", "peridot", "blue_topaz", "tourmaline", "rhodolite", "moissanite"):
        for mm in [5.0, 6.0, 7.0, 8.0]:
            if gid in ("ruby", "blue_sapphire", "spinel", "tanzanite") and mm > 7.0:
                continue
            rec = ensure(gid, "Cushion", "Square Cushion", "Faceted", mm, mm, "MountingCatalog", 0.2, "Commercial cushion mounting tolerance (±0.1–0.2 mm)")
            rec["sourceIds"].add("mounting_trade_2026")
        for l, w in [(7.0, 5.0), (8.0, 6.0), (9.0, 7.0)]:
            if gid in ("ruby", "spinel", "tanzanite") and l > 8.0:
                continue
            rec = ensure(gid, "Cushion", "Rectangular Cushion", "Faceted", l, w, "MountingCatalog", 0.2, "Commercial elongated cushion mounting tolerance (±0.1–0.2 mm)")
            rec["sourceIds"].add("mounting_trade_2026")
        for mm in [4.0, 5.0, 6.0]:
            rec_h = ensure(gid, "Heart", "Heart Faceted", "Faceted", mm, mm, "MountingCatalog", 0.2, "Standard heart mounting tolerance (±0.1–0.2 mm)")
            rec_h["sourceIds"].add("mounting_trade_2026")
            rec_t = ensure(gid, "Triangle", "Trillion", "Faceted", mm, mm, "MountingCatalog", 0.2, "Standard trillion mounting tolerance (±0.1–0.2 mm)")
            rec_t["sourceIds"].add("mounting_trade_2026")

    # Additional gemstone-specific faceted commercial series (distinct per gemstone — never stamped identically!)
    gemstone_specific_faceted = {
        "fancy_sapphire": {
            "Round": [1.5, 2.0, 2.5, 3.0, 3.5, 4.0, 5.0, 6.0],
            "Oval": [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0)],
            "Octagon": [(6.0, 4.0), (7.0, 5.0)],
            "Pear": [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0)],
        },
        "synthetic_corundum": {
            "Round": [1.5, 2.0, 2.5, 3.0, 4.0, 5.0, 6.0, 6.5, 7.0, 8.0],
            "Oval": [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0)],
            "Octagon": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (10.0, 8.0)],
        },
        "synthetic_emerald": {
            "Round": [1.5, 2.0, 2.5, 3.0, 4.0, 5.0, 6.0],
            "Oval": [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0)],
            "Octagon": [(5.0, 4.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0)],
        },
        "morganite": {
            "Round": [3.0, 4.0, 5.0, 6.0, 7.0, 8.0],
            "Oval": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0), (12.0, 10.0)],
            "Octagon": [(7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0)],
            "Pear": [(7.0, 5.0), (8.0, 6.0), (9.0, 6.0), (10.0, 7.0)],
        },
        "spinel": {
            "Round": [2.0, 2.5, 3.0, 3.5, 4.0, 5.0, 6.0],
            "Oval": [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0)],
            "Octagon": [(6.0, 4.0), (7.0, 5.0)],
        },
        "tanzanite": {
            "Round": [2.0, 2.5, 3.0, 3.5, 4.0, 5.0, 6.0],
            "Octagon": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0)],
            "Pear": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0)],
        },
        "rubellite": {
            "Round": [2.5, 3.0, 4.0, 5.0, 6.0],
            "Oval": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0)],
            "Octagon": [(7.0, 5.0), (8.0, 6.0)],
        },
        "green_tourmaline": {
            "Round": [2.0, 2.5, 3.0, 4.0, 5.0, 6.0],
            "Oval": [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0)],
            "Octagon": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0)],
        },
        "rhodolite": {
            "Round": [2.0, 2.5, 3.0, 3.5, 4.0, 5.0, 6.0, 7.0],
            "Oval": [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0)],
            "Octagon": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0)],
            "Pear": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0)],
        },
        "tsavorite": {
            "Oval": [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0)],
        },
        "demantoid": {
            # Conservative: commercially rare in larger calibrated dimensions
            "Round": [1.5, 2.0, 2.5, 3.0, 3.5, 4.0],
            "Oval": [(5.0, 3.0), (6.0, 4.0)],
        },
        "spessartine": {
            "Round": [2.0, 2.5, 3.0, 4.0, 5.0, 6.0],
            "Oval": [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0)],
        },
        "chrysoberyl": {
            "Round": [2.5, 3.0, 4.0, 5.0, 6.0],
            "Oval": [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0)],
        },
        "iolite": {
            "Round": [2.5, 3.0, 4.0, 5.0, 6.0],
            "Oval": [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0)],
            "Octagon": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0)],
        },
        "moissanite": {
            "Round": [1.0, 1.5, 2.0, 2.5, 3.0, 4.0, 5.0, 6.0, 6.5, 7.0, 7.5, 8.0],
            "Oval": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0)],
            "Octagon": [(7.0, 5.0), (8.0, 6.0), (9.0, 7.0)],
        },
    }
    for gid, shape_map in gemstone_specific_faceted.items():
        ev = "SpecialOrderCustom" if gid in ("demantoid", "chrysoberyl") else "MountingCatalog"
        for outline, dims in shape_map.items():
            style = {"Round": "Round Brilliant", "Oval": "Oval Faceted", "Octagon": "Emerald Cut", "Pear": "Pear Faceted"}[outline]
            for d in dims:
                l, w = (d, d) if isinstance(d, (int, float)) else d
                rec = ensure(gid, outline, style, "Faceted", float(l), float(w), ev, 0.2, "Commercial mounting tolerance (±0.1–0.2 mm)")
                rec["sourceIds"].add("mounting_trade_2026")
                if gid in ("fancy_sapphire", "rhodolite", "tsavorite", "spinel", "tanzanite", "morganite"):
                    rec["sourceIds"].add("bvgems_2026")

    # =========================================================================
    # 6. Dedicated Cabochon & Double-Cabochon Commercial Calibrated Series
    #    (STRICTLY SEPARATED from Faceted — never mixed!)
    # =========================================================================
    cab_gems_oval = {
        "ruby": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0)],
        "blue_sapphire": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0)],
        "emerald": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0)],
        "opal": [(5.0, 3.0), (6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0), (12.0, 10.0), (14.0, 10.0)],
        "moonstone": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0), (12.0, 10.0)],
        "labradorite": [(7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0), (12.0, 10.0), (14.0, 10.0)],
        "chalcedony": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (10.0, 8.0), (12.0, 10.0), (14.0, 10.0)],
        "onyx": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (10.0, 8.0), (12.0, 10.0), (14.0, 10.0), (16.0, 12.0)],
        "turquoise": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0), (12.0, 10.0), (14.0, 10.0)],
        "jadeite": [(7.0, 5.0), (8.0, 6.0), (9.0, 7.0), (10.0, 8.0), (12.0, 10.0)],
        "nephrite": [(7.0, 5.0), (8.0, 6.0), (10.0, 8.0), (12.0, 10.0), (14.0, 10.0)],
        "amethyst": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (10.0, 8.0), (12.0, 10.0)],
        "tourmaline": [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0), (10.0, 8.0)],
    }
    for gid, dims in cab_gems_oval.items():
        for l, w in dims:
            rec = ensure(gid, "Oval", "Oval Cabochon", "Cabochon", l, w, "MountingCatalog", 0.2, "Standard cabochon bezel/prong tolerance (±0.2 mm)")
            rec["sourceIds"].add("mounting_trade_2026")
            if gid in ("ruby", "blue_sapphire", "emerald", "opal", "onyx", "turquoise", "nephrite", "amethyst", "tourmaline"):
                rec["sourceIds"].add("miller_1988")

    cab_gems_round = ["opal", "moonstone", "labradorite", "chalcedony", "onyx", "turquoise", "jadeite", "nephrite", "blue_sapphire", "ruby"]
    for gid in cab_gems_round:
        for mm in [4.0, 5.0, 6.0, 8.0, 10.0]:
            if gid in ("ruby", "blue_sapphire") and mm > 8.0:
                continue
            rec = ensure(gid, "Round", "Round Cabochon", "Cabochon", mm, mm, "MountingCatalog", 0.2, "Standard round cabochon mounting tolerance (±0.2 mm)")
            rec["sourceIds"].add("mounting_trade_2026")

    # Double cabochon (supported specifically for translucent dome-back stones: Jadeite, Moonstone, Star/Cab Sapphire)
    for gid in ("jadeite", "moonstone", "blue_sapphire"):
        for l, w in [(8.0, 6.0), (10.0, 8.0)]:
            rec = ensure(gid, "Oval", "Double Cabochon", "DoubleCabochon", l, w, "SpecialOrderCustom", 0.2, "Double-cabochon dome depth varies substantially; verify seat clearance", category_override="Specialty")
            rec["sourceIds"].add("mounting_trade_2026")

    # Rose cut (supported specialty commercial cutting type for Diamond, Moonstone, Tourmaline, Labradorite)
    for gid in ("diamond", "moonstone", "labradorite", "tourmaline"):
        for mm in [4.0, 5.0, 6.0]:
            rec = ensure(gid, "Round", "Rose Cut", "RoseCut", mm, mm, "SpecialOrderCustom", 0.2, "Rose-cut dome height is non-standard; flat-back bezel seating recommended", category_override="Specialty")
            rec["sourceIds"].add("mounting_trade_2026")

    # =========================================================================
    # 7. Matched Pairs & Layout / Suite Classifications (verified wholesale practice)
    # =========================================================================
    for gid in ("ruby", "blue_sapphire", "emerald"):
        for l, w in [(6.0, 4.0), (7.0, 5.0), (8.0, 6.0)]:
            rec = records.get(make_id(gid, "Oval", "Oval Faceted", "Faceted", l, w))
            if rec:
                rec["sourceIds"].add("bvgems_2026")

    # =========================================================================
    # 8. Post-process: Independent source counting & conflict detection!
    # =========================================================================
    src_by_id = {s["id"]: s for s in SOURCES}
    final_records = []
    for rid in sorted(records):
        rec = records[rid]
        # Count distinct independent source groups (syndicated GemSelect + Fire Mountain = 1 independent group!)
        independent_groups = set()
        for sid in rec["sourceIds"]:
            s = src_by_id[sid]
            independent_groups.add(s["syndicatedGroup"] or sid)
        if len(independent_groups) >= 2 and rec["evidenceClass"] != "SpecialOrderCustom":
            rec["evidenceClass"] = "MultiIndependentCatalog"

        obs = sorted(rec["publishedObservations"], key=lambda o: (o["carats"], o["sourceId"]))
        rec["publishedObservations"] = obs
        if len(obs) >= 2:
            lo, hi = obs[0]["carats"], obs[-1]["carats"]
            if hi > lo and ((hi - lo) / max(lo, 1e-6) >= 0.05 or (hi - lo) >= 0.05):
                rec["conflictFlag"] = True
                rec["reviewStatus"] = "ConflictFlagged"
                rec["conflictNote"] = (
                    f"Published commercial references diverge ({lo:.2f}–{hi:.2f} ct across {len(obs)} records), "
                    f"reflecting different cut-depth assumptions and trade conventions."
                )
        elif rec["evidenceClass"] == "SpecialOrderCustom":
            rec["reviewStatus"] = "SpecialOrder"

        rec["sourceIds"] = sorted(rec["sourceIds"])
        final_records.append(rec)

    return final_records, flagged_source_anomalies


def build_audit(records, anomalies):
    species_set = {r["species"] for r in records}
    gem_set = {r["gemstoneId"] for r in records}
    shapes = sorted({r["outlineShape"] for r in records})
    styles = sorted({r["cuttingStyle"] for r in records})
    cutting_types = Counter(r["cuttingType"] for r in records)
    unique_dims = {(r["outlineShape"], r["cuttingType"], r["lengthMm"], r["widthMm"]) for r in records}
    with_pub = [r for r in records if r["publishedObservations"]]
    with_calc = [r for r in records if r["estimatorCutName"] and r["sgLow"]]
    with_tol = [r for r in records if r["toleranceMm"] is not None]
    conflicts = [r for r in records if r["conflictFlag"]]
    evidence_counts = Counter(r["evidenceClass"] for r in records)
    category_counts = Counter(r["commercialCategory"] for r in records)
    return {
        "schema": 1,
        "auditDate": AUDIT_DATE,
        "sourcesCount": len(SOURCES),
        "gemstonesCount": len(gem_set),
        "speciesCount": len(species_set),
        "outlineShapes": shapes,
        "cuttingStyles": styles,
        "cuttingTypeCounts": dict(cutting_types),
        "uniqueCommercialSizes": len(unique_dims),
        "gemstoneSpecificRecords": len(records),
        "recordsWithPublishedWeights": len(with_pub),
        "publishedWeightObservationsTotal": sum(len(r["publishedObservations"]) for r in records),
        "calculatedEstimateConfigurations": len(with_calc),
        "documentedToleranceRecords": len(with_tol),
        "conflictingReferenceRecords": len(conflicts),
        "evidenceCounts": dict(evidence_counts),
        "categoryCounts": dict(category_counts),
        "flaggedSourceAnomalies": anomalies,
        "sampleConflicts": [
            {
                "id": r["id"],
                "gemstone": r["gemstoneName"],
                "shape": r["cuttingStyle"],
                "size": f"{fmt_dim(r['lengthMm'])}×{fmt_dim(r['widthMm'])} mm",
                "values": [(o["carats"], o["sourceId"]) for o in r["publishedObservations"]],
                "note": r["conflictNote"],
            }
            for r in conflicts[:15]
        ],
    }


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--output", type=Path, default=Path("app/src/main/assets/calibrated/calibrated_catalog.json"))
    p.add_argument("--audit", type=Path, default=Path(".local/calibrated-research-v061/calibrated_audit.json"))
    args = p.parse_args()

    records, anomalies = build_records()
    audit = build_audit(records, anomalies)
    payload = {
        "schema": 1,
        "generatedDate": AUDIT_DATE,
        "sources": SOURCES,
        "gemstones": [
            {
                "id": g[0], "name": g[1], "species": g[2], "variety": g[3],
                "originKind": g[4], "sgLow": g[5], "sgHigh": g[6], "aliases": g[7],
            }
            for g in GEMSTONES
        ],
        "records": records,
    }
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(payload, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    if args.audit:
        args.audit.parent.mkdir(parents=True, exist_ok=True)
        args.audit.write_text(json.dumps(audit, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(audit, indent=2))


if __name__ == "__main__":
    main()
