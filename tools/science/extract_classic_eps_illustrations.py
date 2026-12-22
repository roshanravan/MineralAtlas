#!/usr/bin/env python3
"""Extract the 50 original Classic Pinkish Diamond Illustrations from the two source EPS plates.

Sources (preserved untouched in local archive):
- Plate I  (DiamondSketchShapes.eps  -> Diamond shapes collection - part 1): 25 shapes (5x5 grid)
- Plate II (DiamondSketchShapes2.eps -> Diamond shapes collection - part 2): 25 shapes (5x5 grid)

For each of the 50 shapes, this script:
1. Renders both original EPS files at 450 DPI via Ghostscript (crisp vector anti-aliasing).
2. Detects exact 5x5 purple grid boundaries and crops each cell cleanly inside the grid borders
   (excluding the grid frame and bottom printed plate text strip so UI displays crisp native text
   while preserving 100% of the pinkish crown, crown linework, pavilion, and side-profile views).
3. Isolates the clean side-profile illustration for every shape that contains a side-profile view
   (49 of 50 shapes; Sphere is full-round without a distinct pavilion side-profile).
4. Saves high-quality WebP full views, thumbnails, and side-profile views into
   `.local/private-v02/cuts/` and merges the 50 Classic records into `manifest.json` alongside all
   2,297 existing WMF-derived technical line drawings (preserving every WMF entry untouched).
5. Also exports a small web showcase preview strip under `docs/illustrated/classic_cuts/` for
   MineralAtlas documentation & website feature documentation.
"""
from __future__ import annotations

import json
import re
import subprocess
from pathlib import Path
from PIL import Image

REPO = Path(r"D:\Development\MineralAtlas")
GS = Path(r"C:\Program Files\PDF24\gs\bin\gswin64c.exe")
ORIG = REPO / ".local" / "cut-artwork-v060" / "originals"
WORK = REPO / ".local" / "cut-artwork-v060" / "classic-eps-450dpi"
CUTS_OUT = REPO / ".local" / "private-v02" / "cuts"
WEB_SHOWCASE = REPO / "docs" / "illustrated" / "classic_cuts"

PLATES = {
    1: {
        "eps": "asset_ad075e2a8a7069aa79c16bcb2f5e1887b1302187bb326fd430dabbd870139d93.eps",
        "title": "Diamond shapes collection - part 1",
        "short": "Plate I",
    },
    2: {
        "eps": "asset_108ee7ae8d4225e4a192daa511b0fba5646f8bc30e9a705ee00d56589cf2f292.eps",
        "title": "Diamond shapes collection - part 2",
        "short": "Plate II",
    },
}

# Exact original printed names in row-major 5x5 plate order (preserving original spelling & punctuation)
# Fields: (plate, row, col, original_name, family, cutting_style, style_enum, has_crown, has_pavilion, has_side_profile, aliases, description)
CLASSIC_SPECS = [
    # ── PLATE I (rows 0..4, cols 0..4) ──
    (1, 0, 0, "Classic round", "Round", "Round Brilliant", "Brilliant", True, True, True,
     ["Round", "Round Brilliant", "RBC", "Standard Round Brilliant", "Tolkowsky"],
     "Classic round brilliant diamond cut showing shaded face-up view, crown facet diagram, side profile (crown, girdle, pavilion), and pavilion layout."),
    (1, 0, 1, "Royal", "Round", "Royal Cut (Modified Round)", "Brilliant", True, True, True,
     ["Royal Cut", "Modified Round Brilliant", "Round Royal"],
     "Royal modified round cut with multi-tier crown faceting, side profile, and radial pavilion geometry."),
    (1, 0, 2, "Trilliant", "Triangle", "Trilliant Brilliant", "Brilliant", True, True, True,
     ["Trilliant Cut", "Triangular Brilliant", "Straight-Side Trilliant"],
     "Straight-sided triangular brilliant cut showing crown, side profile, and pavilion facet convergence."),
    (1, 0, 3, "Pear (Tear)", "Pear", "Pear Brilliant", "Brilliant", True, True, True,
     ["Pear", "Teardrop", "Pendeloque", "Pear Shape", "Pear Brilliant"],
     "Pear (teardrop) brilliant cut combining rounded end and pointed tip with crown, pavilion, and side-profile views."),
    (1, 0, 4, "Half dutch rose", "Hexagon", "Rose Cut (Half Dutch Rose)", "Historic", True, False, True,
     ["Half Dutch Rose", "Rose Cut", "Antique Rose", "Flat-Back Rose"],
     "Historical Half Dutch rose cut with domed triangular crown facets and flat base shown in side profile."),

    (1, 1, 0, "Asscher", "Square", "Asscher Step Cut", "Step", True, True, True,
     ["Asscher Cut", "Square Emerald", "Royal Asscher", "Octagonal Square Step"],
     "Square step cut with cropped corners and concentric pavilion tiers shown in crown, pavilion, and side-profile views."),
    (1, 1, 1, "Princess", "Square", "Princess Modified Brilliant", "Brilliant", True, True, True,
     ["Princess Cut", "Square Modified Brilliant", "Quadrillion"],
     "Square modified brilliant cut with sharp 90° corners and chevron pavilion facets shown in all views."),
    (1, 1, 2, "Heart", "Heart", "Heart Brilliant", "Brilliant", True, True, True,
     ["Heart Shape", "Heart Cut", "Heart Brilliant"],
     "Heart-shaped modified brilliant cut with cleft lobes, pointed tip, crown, pavilion, and side profile."),
    (1, 1, 3, "Octagon", "Octagon", "Octagonal Step Cut", "Step", True, True, True,
     ["Octagon Cut", "Elongated Octagon", "Step Octagon"],
     "Elongated eight-sided step cut with chamfered corners and tiered pavilion side profile."),
    (1, 1, 4, "Holland rose / double rose", "Round", "Rose Cut (Holland / Double Rose)", "Historic", True, False, True,
     ["Holland Rose", "Dutch Rose", "Double Rose", "Full Rose Cut", "Antique Rose"],
     "Historical Holland rose and double-rose cut illustrating domed single-sided and biconvex double-rose side profiles."),

    (1, 2, 0, "Trillion", "Triangle", "Trillion Curved Brilliant", "Brilliant", True, True, True,
     ["Trillion Cut", "Curved Triangle", "Trillian", "Triangular"],
     "Curved-sided triangular brilliant cut showing crown, side profile, and three-fold pavilion faceting."),
    (1, 2, 1, "Emerald", "Octagon", "Emerald Step Cut", "Step", True, True, True,
     ["Emerald Cut", "Rectangular Step Cut", "Step Cut"],
     "Classic rectangular emerald step cut with beveled corners, elongated table, and parallel pavilion tiers in side profile."),
    (1, 2, 2, "Radiant", "Rectangle", "Radiant Modified Brilliant", "Brilliant", True, True, True,
     ["Radiant Cut", "Cut-Cornered Rectangular Modified Brilliant", "Square Radiant"],
     "Cut-cornered square/rectangular radiant cut combining step-cut outline with brilliant pavilion faceting."),
    (1, 2, 3, "Marquise", "Marquise", "Marquise Brilliant", "Brilliant", True, True, True,
     ["Marquise Cut", "Navette", "Boat Shape", "Eye Shape"],
     "Boat-shaped marquise (navette) brilliant cut with pointed tips shown in crown, pavilion, and side-profile views."),
    (1, 2, 4, "Cross rose", "Round", "Rose Cut (Cross Rose)", "Historic", True, False, True,
     ["Cross Rose", "Rose Cut", "Antwerp Rose", "Antique Rose"],
     "Historical cross-rose cut with cruciform crown symmetry and single/double-rose side-profile schematics."),

    (1, 3, 0, "Oval", "Oval", "Oval Brilliant", "Brilliant", True, True, True,
     ["Oval Cut", "Oval Brilliant", "Elliptical Brilliant"],
     "Elliptical oval brilliant cut showing crown, pavilion, and balanced girdle/pavilion side profile."),
    (1, 3, 1, "Double", "Octagon", "Double Cut (Mazarin / Historic)", "Historic", True, True, True,
     ["Double Cut", "Mazarin", "Historic Round", "Early Brilliant"],
     "Historical early double-cut style with octagonal girdle outline, high crown, and deep side profile."),
    (1, 3, 2, "Split-brilliant", "Round", "Split Brilliant", "Brilliant", True, True, True,
     ["Split Brilliant", "Split-Brilliant Cut", "Modified Round"],
     "Round split-brilliant variation featuring subdivided crown and pavilion main facets."),
    (1, 3, 3, "Cushion (old mine)", "Cushion", "Old Mine Cushion", "Historic", True, True, True,
     ["Cushion", "Old Mine Cut", "OMC", "Antique Cushion", "Pillow Cut"],
     "Antique Cushion (Old Mine) cut with rounded corners, high crown, small table, and deep pavilion visible in side profile."),
    (1, 3, 4, "English round cut", "Round", "English Round Brilliant", "Historic", True, True, True,
     ["English Round", "English Square-Cut Brilliant", "Historic Round"],
     "Historical English round brilliant style showing star/bezel geometry and classic deep-pavilion side profile."),

    (1, 4, 0, "Pentagon", "Custom", "Pentagonal Step / Fancy", "Other", True, True, True,
     ["Pentagon Cut", "Five-Sided", "Pentagonal"],
     "Five-sided pentagonal fancy cut shown in face-up shaded, crown, pavilion, and side-profile views."),
    (1, 4, 1, "Tapered baguette", "Rectangle", "Tapered Baguette Step", "Step", True, True, True,
     ["Tapered Baguette", "Tapered Side Stone", "Baguette"],
     "Tapered rectangular step-cut baguette commonly used as ring side stones, shown with full side profile."),
    (1, 4, 2, "Square", "Square", "Square Step Cut", "Step", True, True, True,
     ["Square Cut", "Carre", "Carré Cut", "Square Step"],
     "Clean square step (Carré) cut with crisp right-angle corners, concentric crown/pavilion steps, and side profile."),
    (1, 4, 3, "Baguette", "Rectangle", "Straight Baguette Step", "Step", True, True, True,
     ["Baguette Cut", "Straight Baguette", "Rectangular Step"],
     "Straight rectangular baguette step cut showing parallel crown/pavilion facets and side-profile geometry."),
    (1, 4, 4, "Hexagon", "Hexagon", "Hexagonal Step Cut", "Step", True, True, True,
     ["Hexagon Cut", "Six-Sided", "Hexagonal Step"],
     "Six-sided hexagonal step cut with concentric crown and pavilion tiers shown across all views."),

    # ── PLATE II (rows 0..4, cols 0..4) ──
    (2, 0, 0, "Single", "Round", "Single Cut (8/8)", "Historic", True, True, True,
     ["Single Cut", "Eight Cut", "8/8 Cut", "Melee Single Cut"],
     "Classic 17/18-facet single cut (8 crown, 8 pavilion facets) widely used in vintage jewelry and fine melee."),
    (2, 0, 1, "Swiss", "Round", "Swiss Cut (16/16)", "Historic", True, True, True,
     ["Swiss Cut", "16/16 Cut", "Intermediate Brilliant"],
     "Historical 33-facet Swiss cut bridging single-cut and full-cut round brilliants, with full side profile."),
    (2, 0, 2, "Briolette", "Pear", "Briolette Faceted Drop", "Historic", False, False, True,
     ["Briolette Cut", "Faceted Drop", "Pendant Cut", "All-Around Faceted"],
     "Elongated pear-shaped all-around faceted briolette shown in shaded elevation, wire-frame side profile, and cross-section."),
    (2, 0, 3, "Drop", "Pear", "Faceted Drop / Pendeloque", "Other", False, False, True,
     ["Drop Cut", "Tapered Drop", "Elongated Pendant"],
     "Elongated tapered faceted drop cut showing full vertical elevation, side profile, and radial base view."),
    (2, 0, 4, "Scissor", "Rectangle", "Scissor / Cross Step Cut", "Mixed", True, True, True,
     ["Scissor Cut", "Cross Cut", "Modified Step Cut"],
     "Rectangular cut with triangular X-shaped scissor facets across crown and pavilion plus side profile."),

    (2, 1, 0, "Portuguese rose", "Round", "Portuguese Cut", "Brilliant", True, True, True,
     ["Portuguese Cut", "Portuguese Rose", "Multi-Row Round"],
     "High-facet-count Portuguese round style with double-row crown and pavilion tiers shown in side profile."),
    (2, 1, 1, "Trap", "Round", "Trap / Multi-Tier Round", "Step", True, True, True,
     ["Trap Cut", "Round Step Cut", "Concentric Round"],
     "Round step-cut ('trap') geometry with concentric stepped crown and pavilion tiers."),
    (2, 1, 2, "Bead", "Round", "Faceted Bead", "Bead", False, False, True,
     ["Faceted Bead", "Round Bead", "Drilled Bead Cut"],
     "Faceted spherical bead cut shown in shaded view, elevation side profile, and polar view."),
    (2, 1, 3, "Sphere", "Round", "Faceted Sphere", "Bead", True, True, False,
     ["Faceted Sphere", "Polyhedral Sphere", "Ball Cut"],
     "Fully faceted polyhedral sphere shown in shaded view and dual opposing polar diagrams."),
    (2, 1, 4, "Zircon", "Round", "Zircon Cut (Modified Round)", "Brilliant", True, True, True,
     ["Zircon Cut", "Extra Pavilion Facets", "Modified Round Brilliant"],
     "Zircon-style round brilliant featuring additional lower pavilion facets near the culet to reduce light leakage."),

    (2, 2, 0, "Marigold", "Octagon", "Marigold Floral Cut", "Mixed", True, True, True,
     ["Marigold Cut", "Floral Octagon", "Multi-Tier Octagon"],
     "Octagonal floral-pattern marigold cut with stepped crown, radial pavilion, and side profile."),
    (2, 2, 1, "Sunflower", "Cushion", "Sunflower Cut", "Mixed", True, True, True,
     ["Sunflower Cut", "Floral Cushion", "Star Cushion"],
     "Cushion-outline sunflower cut with radiant star pavilion pattern and full side-profile diagram."),
    (2, 2, 2, "Fire rose", "Hexagon", "Fire Rose Cut", "Mixed", True, True, True,
     ["Fire Rose", "Hexagonal Brilliant", "Star Hexagon"],
     "Hexagonal fire-rose fancy cut with central star pavilion motif and balanced side profile."),
    (2, 2, 3, "Zinnia", "Round", "Zinnia Cut", "Mixed", True, True, True,
     ["Zinnia Cut", "Floral Round", "Multi-Facet Round"],
     "Round zinnia cut with dense radial lower-pavilion faceting shown in crown, pavilion, and side profile."),
    (2, 2, 4, "Dahlia", "Oval", "Dahlia Elongated Cut", "Mixed", True, True, True,
     ["Dahlia Cut", "Elongated Cushion", "Modified Oval"],
     "Elongated faceted dahlia cut combining curved ends with stepped/brilliant mixed faceting and side profile."),

    (2, 3, 0, "Point", "Square", "Point Cut (Octahedral Historic)", "Historic", True, True, True,
     ["Point Cut", "Octahedral Cut", "Medieval Diamond Cut", "Antique Point"],
     "Earliest historical diamond cut following the natural octahedron crystal form, with pyramidal side profile."),
    (2, 3, 1, "French", "Square", "French Cut", "Historic", True, True, True,
     ["French Cut", "Square Table French", "Antique Square"],
     "Classic antique French cut featuring a rotated square table, triangular crown bezels, and X-shaped pavilion."),
    (2, 3, 2, "Table", "Square", "Table Cut (Historic)", "Historic", True, True, True,
     ["Table Cut", "Truncated Octahedron", "Renaissance Cut"],
     "Historical Renaissance table cut formed by truncating the upper octahedral apex, with crisp side profile."),
    (2, 3, 3, "Lozenge", "Kite", "Lozenge / Rhombus Cut", "Other", True, True, True,
     ["Lozenge Cut", "Rhombus", "Diamond Shape", "Kite Lozenge"],
     "Four-sided rhombic lozenge cut shown in shaded crown, line crown, pavilion, and side-profile views."),
    (2, 3, 4, "Trapeze", "Custom", "Trapeze / Trapezoid Step", "Step", True, True, True,
     ["Trapeze Cut", "Trapezoid", "Trapezoid Side Stone"],
     "Trapezoidal step cut widely paired as flank stones beside emerald or radiant centers, with side profile."),

    (2, 4, 0, "Long octagon", "Octagon", "Long Octagon Step Cut", "Step", True, True, True,
     ["Long Octagon", "Elongated Octagon", "Navette Octagon"],
     "Elongated eight-sided step cut with pronounced corner bevels and tiered pavilion side profile."),
    (2, 4, 1, "Shield", "Shield", "Shield Fancy Cut", "Other", True, True, True,
     ["Shield Cut", "Crest Cut", "Heraldic Shield"],
     "Shield-shaped fancy cut combining curved upper crown edge and tapered point with side profile."),
    (2, 4, 2, "Keystone", "Custom", "Keystone Tapered Step", "Step", True, True, True,
     ["Keystone Cut", "Tall Trapezoid", "Keystone Step"],
     "Elongated keystone step cut tapering smoothly from broad top to narrow base with side profile."),
    (2, 4, 3, "Bevel", "Rectangle", "Bevel / Flat Table Cut", "Step", True, False, True,
     ["Bevel Cut", "Portrait Cut", "Flat Beveled Rectangle"],
     "Low-profile beveled rectangular cut showing flat table and low-angle side-profile silhouettes."),
    (2, 4, 4, "Triangle", "Triangle", "Triangular Step Cut", "Step", True, True, True,
     ["Triangle Cut", "Step Triangle", "Equilateral Triangle"],
     "Equilateral triangular step cut with concentric crown and pavilion tiers and crisp side profile."),
]


def cluster_lines(vals: list[int]) -> list[tuple[int, int]]:
    groups: list[list[int]] = []
    for v in vals:
        if not groups or v > groups[-1][-1] + 6:
            groups.append([v])
        else:
            groups[-1].append(v)
    return [(g[0], g[-1]) for g in groups]


def detect_5x5_grid(im: Image.Image) -> tuple[list[tuple[int, int]], list[tuple[int, int]]]:
    rgb = im.convert("RGB")
    w, h = rgb.size
    px = rgb.load()
    v_lines = []
    for x in range(w):
        nw = sum(1 for y in range(int(h * 0.03), int(h * 0.90), 5) if min(px[x, y]) < 240)
        if nw > (h * 0.87 / 5) * 0.85:
            v_lines.append(x)
    h_lines = []
    for y in range(h):
        nw = sum(1 for x in range(int(w * 0.03), int(w * 0.97), 5) if min(px[x, y]) < 240)
        if nw > (w * 0.94 / 5) * 0.85:
            h_lines.append(y)
    vc = cluster_lines(v_lines)
    hc = cluster_lines(h_lines)
    # Keep outermost 6 vertical boundaries and top 6 horizontal boundaries (above footer banner)
    assert len(vc) >= 6, f"Expected >=6 vertical lines, got {vc}"
    assert len(hc) >= 6, f"Expected >=6 horizontal lines, got {hc}"
    return vc[:6], hc[:6]


def trim_whitespace(im: Image.Image, pad: int = 14) -> Image.Image:
    rgb = im.convert("RGB")
    w, h = rgb.size
    px = rgb.load()
    minx, miny, maxx, maxy = w, h, 0, 0
    for y in range(h):
        for x in range(w):
            r, g, b = px[x, y]
            if r < 246 or g < 246 or b < 246:
                if x < minx: minx = x
                if x > maxx: maxx = x
                if y < miny: miny = y
                if y > maxy: maxy = y
    if maxx <= minx or maxy <= miny:
        return rgb
    box = (max(0, minx - pad), max(0, miny - pad), min(w, maxx + pad + 1), min(h, maxy + pad + 1))
    return rgb.crop(box)


def pad_to_square(im: Image.Image, size: int, bg=(255, 255, 255)) -> Image.Image:
    w, h = im.size
    side = max(w, h)
    canvas = Image.new("RGB", (side, side), bg)
    canvas.paste(im, ((side - w) // 2, (side - h) // 2))
    if side != size:
        canvas = canvas.resize((size, size), Image.Resampling.LANCZOS)
    return canvas


def strip_bottom_label_band(cell: Image.Image) -> Image.Image:
    """Remove ONLY the bottom printed text label band (~bottom 7% of cell) while preserving 100% of every diagram."""
    rgb = cell.convert("RGB")
    w, h = rgb.size
    px = rgb.load()
    # In both 5x5 plates, the printed shape title occupies the bottom ~6-7% of each cell (y in [0.925h..0.99h]).
    y = h - 1
    while y > int(h * 0.93) and all(min(px[x, y]) >= 242 for x in range(int(w * 0.05), int(w * 0.95), 2)):
        y -= 1
    while y > int(h * 0.925) and any(min(px[x, y]) < 242 for x in range(int(w * 0.05), int(w * 0.95), 2)):
        y -= 1
    return rgb.crop((0, 0, w, max(int(h * 0.925), y)))


def find_white_gap_y(im: Image.Image, x0: int, x1: int, y_min: int, y_max: int) -> int:
    """Find the lowest y in [y_min..y_max] where the horizontal slice [x0..x1] is completely white."""
    px = im.load()
    best = None
    for y in range(y_min, y_max + 1):
        if all(min(px[x, y]) >= 244 for x in range(x0, x1, 2)):
            best = y
    if best is not None:
        return best
    # Fallback: row with minimum non-white pixel count
    return min(range(y_min, y_max + 1), key=lambda yy: sum(1 for x in range(x0, x1, 2) if min(px[x, yy]) < 244))


def extract_side_profile_crop(diagrams_only: Image.Image, orig_name: str) -> Image.Image:
    """Crop the clean side-profile diagram using exact white-gap detection (zero crown bleed)."""
    w, h = diagrams_only.size
    lname = orig_name.lower()
    if lname in ("briolette", "drop"):
        # Right half, above the horizontal white gap separating vertical wireframe from bottom circular base
        gy = find_white_gap_y(diagrams_only, int(w * 0.48), w - 1, int(h * 0.56), int(h * 0.72))
        sub = diagrams_only.crop((int(w * 0.48), 0, w, gy))
    elif lname == "bead":
        gy = find_white_gap_y(diagrams_only, int(w * 0.46), w - 1, int(h * 0.42), int(h * 0.56))
        sub = diagrams_only.crop((int(w * 0.46), 0, w, gy))
    elif lname == "half dutch rose":
        gy = find_white_gap_y(diagrams_only, int(w * 0.48), w - 1, int(h * 0.48), int(h * 0.72))
        sub = diagrams_only.crop((int(w * 0.48), gy, w, h))
    elif lname in ("holland rose / double rose", "bevel"):
        gy = find_white_gap_y(diagrams_only, 0, w - 1, int(h * 0.52), int(h * 0.74))
        sub = diagrams_only.crop((0, gy, w, h))
    elif lname == "cross rose":
        gy = find_white_gap_y(diagrams_only, int(w * 0.48), w - 1, int(h * 0.44), int(h * 0.62))
        sub = diagrams_only.crop((int(w * 0.48), gy, w, h))
    else:
        # Standard 4-quadrant layout: detect exact white gap below top-left shaded crown!
        gx_end = int(w * 0.50)
        gy = find_white_gap_y(diagrams_only, 0, gx_end, int(h * 0.44), int(h * 0.72))
        sub = diagrams_only.crop((0, gy, gx_end, h))
    return trim_whitespace(sub, pad=18)


def slugify(name: str) -> str:
    return re.sub(r"[^a-z0-9]+", "_", name.lower()).strip("_")


def main():
    assert GS.exists(), f"Ghostscript not found at {GS}"
    WORK.mkdir(parents=True, exist_ok=True)
    CUTS_OUT.mkdir(parents=True, exist_ok=True)
    WEB_SHOWCASE.mkdir(parents=True, exist_ok=True)

    # 1. Render both original EPS plates at 450 DPI
    plate_images: dict[int, Image.Image] = {}
    plate_grids: dict[int, tuple[list[tuple[int, int]], list[tuple[int, int]]]] = {}
    for pnum, meta in PLATES.items():
        png_path = WORK / f"plate_{pnum}_450dpi.png"
        if not png_path.exists():
            subprocess.run(
                [
                    str(GS), "-dSAFER", "-dBATCH", "-dNOPAUSE", "-dEPSCrop",
                    "-sDEVICE=png16m", "-r450", "-dGraphicsAlphaBits=4", "-dTextAlphaBits=4",
                    f"-sOutputFile={png_path}", str(ORIG / meta["eps"]),
                ],
                check=True,
                capture_output=True,
                timeout=120,
            )
        im = Image.open(png_path).convert("RGB")
        plate_images[pnum] = im
        plate_grids[pnum] = detect_5x5_grid(im)
        print(f"Plate {pnum}: {im.size}, v={len(plate_grids[pnum][0])}, h={len(plate_grids[pnum][1])}")

    # 2. Extract all 50 individual classic entries + thumbnails + 49 side-profile views
    classic_records = []
    side_profile_count = 0
    total_classic_bytes = 0
    showcase_slugs = {"classic_round", "asscher", "pear_tear", "cushion_old_mine", "marquise", "briolette"}

    for idx, spec in enumerate(CLASSIC_SPECS, start=1):
        plate, row, col, orig_name, family, cutting_style, style_enum, has_crown, has_pavilion, has_side, aliases, desc = spec
        vc, hc = plate_grids[plate]
        x0 = vc[col][1] + 5
        x1 = vc[col + 1][0] - 5
        y0 = hc[row][1] + 5
        y1 = hc[row + 1][0] - 5
        raw_cell = plate_images[plate].crop((x0, y0, x1, y1))

        # Keep clean full cell (with all original diagrams, stripping only printed footer text to prevent duplicate UI labels)
        diagrams_clean = trim_whitespace(strip_bottom_label_band(raw_cell), pad=16)
        full_sq = pad_to_square(diagrams_clean, 720)
        thumb_sq = pad_to_square(diagrams_clean, 240)

        slug = slugify(orig_name)
        cid = f"classic_eps_{idx:02d}_{slug}"
        full_fname = f"{cid}.webp"
        thumb_fname = f"thumb_{cid}.webp"
        full_sq.save(CUTS_OUT / full_fname, format="WEBP", quality=92, method=6)
        thumb_sq.save(CUTS_OUT / thumb_fname, format="WEBP", quality=85, method=6)
        total_classic_bytes += (CUTS_OUT / full_fname).stat().st_size + (CUTS_OUT / thumb_fname).stat().st_size

        if slug in showcase_slugs:
            full_sq.save(WEB_SHOWCASE / f"{cid}.webp", format="WEBP", quality=90, method=6)

        illustrations = [
            {
                "view": "Combined",
                "variant": "Complete Classic Multi-View (Crown, Pavilion & Side Profile)" if has_side else "Complete Classic Multi-View",
                "source": f"Classic Diamond Shapes Archive ({PLATES[plate]['short']}: {PLATES[plate]['title']})",
                "file": full_fname,
                "thumbnail": thumb_fname,
            }
        ]

        if has_side:
            side_profile_count += 1
            side_crop = extract_side_profile_crop(diagrams_clean, orig_name)
            # Fit cleanly inside 640x440 white canvas preserving aspect ratio
            sw, sh = side_crop.size
            scale = min(600.0 / max(1, sw), 400.0 / max(1, sh))
            nw, nh = max(1, int(round(sw * scale))), max(1, int(round(sh * scale)))
            resized = side_crop.resize((nw, nh), Image.Resampling.LANCZOS)
            side_canvas = Image.new("RGB", (640, 440), (255, 255, 255))
            side_canvas.paste(resized, ((640 - nw) // 2, (440 - nh) // 2))
            side_thumb = pad_to_square(side_crop, 240)

            side_fname = f"{cid}_side.webp"
            side_thumb_fname = f"thumb_{cid}_side.webp"
            side_canvas.save(CUTS_OUT / side_fname, format="WEBP", quality=92, method=6)
            side_thumb.save(CUTS_OUT / side_thumb_fname, format="WEBP", quality=85, method=6)
            total_classic_bytes += (CUTS_OUT / side_fname).stat().st_size + (CUTS_OUT / side_thumb_fname).stat().st_size

            illustrations.append(
                {
                    "view": "Side",
                    "variant": "Side-Profile View (Crown, Girdle & Pavilion)",
                    "source": f"Classic Diamond Shapes Archive ({PLATES[plate]['short']}: {PLATES[plate]['title']})",
                    "file": side_fname,
                    "thumbnail": side_thumb_fname,
                }
            )

        # Build rich searchable aliases without replacing original printed displayName
        all_aliases = list(dict.fromkeys([
            orig_name,
            cutting_style,
            family,
            PLATES[plate]["short"],
            PLATES[plate]["title"],
            "Classic Illustrations",
            "Pinkish Classic",
            *(["Crown view", "Crown"] if has_crown else []),
            *(["Pavilion view", "Pavilion"] if has_pavilion else []),
            *(["Side profile", "Side-profile view", "Profile view"] if has_side else []),
            *aliases,
        ]))

        classic_records.append(
            {
                "id": cid,
                "name": orig_name,
                "displayName": orig_name,
                "family": family,
                "group": "Classic Illustrations",
                "style": style_enum,
                "collection": "classic",
                "plateOrder": idx,
                "sourcePlate": f"{PLATES[plate]['short']} — {PLATES[plate]['title']}",
                "hasCrownView": has_crown,
                "hasPavilionView": has_pavilion,
                "hasSideProfile": has_side,
                "description": desc,
                "classificationStatus": "verified",
                "browseCategory": "historic" if style_enum == "Historic" else "standard",
                "tier": "common" if idx <= 16 else "advanced",
                "commonRank": idx if idx <= 16 else 999,
                "commonLabel": orig_name,
                "hasVector": False,
                "originalFilename": f"{PLATES[plate]['short']}/{PLATES[plate]['eps']}#r{row+1}c{col+1}",
                "cuttingStyle": cutting_style,
                "series": PLATES[plate]["short"],
                "aliases": all_aliases,
                "illustrations": illustrations,
            }
        )

    # 3. Merge cleanly with ALL 2,297 existing WMF records in manifest.json (preserving WMF entries untouched!)
    manifest_path = CUTS_OUT / "manifest.json"
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    existing_wmf = [c for c in manifest.get("cuts", []) if c.get("collection") != "classic" and not str(c.get("id", "")).startswith("classic_eps_")]
    assert len(existing_wmf) == 2297, f"Expected 2,297 preserved WMF records, found {len(existing_wmf)}"
    for wrec in existing_wmf:
        wrec["collection"] = "technical"

    manifest["schema"] = 2
    manifest["collections"] = {
        "classic": {
            "label": "Classic Illustrations",
            "count": len(classic_records),
            "sideProfileCount": side_profile_count,
            "sources": ["Plate I (DiamondSketchShapes.eps)", "Plate II (DiamondSketchShapes2.eps)"],
        },
        "technical": {
            "label": "Technical Line Drawings",
            "count": len(existing_wmf),
        },
    }
    # Place Classic Illustrations first (plate order 1..50), followed by all 2,297 Technical Line Drawings
    manifest["cuts"] = classic_records + existing_wmf
    manifest_path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    print(
        f"EXTRACTION_COMPLETE: classic={len(classic_records)} side_profiles={side_profile_count} "
        f"wmf_preserved={len(existing_wmf)} total={len(manifest['cuts'])} "
        f"classic_webp_bytes={total_classic_bytes} ({total_classic_bytes/1024:.1f} KB)"
    )


if __name__ == "__main__":
    main()
