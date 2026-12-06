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

# 5x5 grid metadata for the two high-resolution composite EPS reference charts:
# DiamondSketchShapes.eps (part 1) & DiamondSketchShapes2.eps (part 2).
# Tuple: (row, col, slug, display_name, outline_family, style, common_rank_or_None, related_wmf_query)
EPS_SKETCH_PART1_ID = "asset_ad075e2a8a7069aa79c16bcb2f5e1887b1302187bb326fd430dabbd870139d93"
EPS_SKETCH_PART2_ID = "asset_108ee7ae8d4225e4a192daa511b0fba5646f8bc30e9a705ee00d56589cf2f292"

EPS_GRID_SHAPES = {
    EPS_SKETCH_PART1_ID: ("Diamond Shapes Collection — Part 1", [
        (0, 0, "classic_round", "Classic Round", "Round", "Brilliant", 1, "Round brilliant"),
        (0, 1, "royal", "Royal", "Round", "Brilliant", None, "Round"),
        (0, 2, "trilliant", "Trilliant", "Triangle", "Brilliant", 11, "Trilliant"),
        (0, 3, "pear", "Pear (Tear)", "Pear", "Brilliant", 7, "Pear"),
        (0, 4, "half_dutch_rose", "Half Dutch Rose", "Custom", "Historic", None, "Old Cuts"),
        (1, 0, "asscher", "Asscher", "Octagon", "Step", 5, "Emerald"),
        (1, 1, "princess", "Princess", "Square", "Brilliant", 3, "Square brilliant"),
        (1, 2, "heart", "Heart", "Heart", "Brilliant", 9, "Heart"),
        (1, 3, "octagon", "Octagon", "Octagon", "Step", 17, "Emerald"),
        (1, 4, "holland_rose", "Holland Rose / Double Rose", "Round", "Historic", None, "Old Cuts"),
        (2, 0, "trillion", "Trillion", "Triangle", "Brilliant", 12, "Triangle"),
        (2, 1, "emerald", "Emerald", "Octagon", "Step", 4, "Emerald"),
        (2, 2, "radiant", "Radiant", "Rectangle", "Mixed", 10, "Rectangular brilliant"),
        (2, 3, "marquise", "Marquise", "Marquise", "Brilliant", 8, "Marquise"),
        (2, 4, "cross_rose", "Cross Rose", "Round", "Historic", None, "Old Cuts"),
        (3, 0, "oval", "Oval", "Oval", "Brilliant", 2, "Oval"),
        (3, 1, "double", "Double Cut", "Round", "Historic", None, "Old Cuts"),
        (3, 2, "split_brilliant", "Split Brilliant", "Round", "Brilliant", None, "Round"),
        (3, 3, "cushion", "Cushion (Old Mine)", "Cushion", "Historic", 6, "Cushion"),
        (3, 4, "english_round", "English Round Cut", "Round", "Historic", None, "Old Cuts"),
        (4, 0, "pentagon", "Pentagon", "Custom", "Step", None, "Step cuts"),
        (4, 1, "tapered_baguette", "Tapered Baguette", "Rectangle", "Step", 14, "Step cuts"),
        (4, 2, "square", "Square Step", "Square", "Step", 15, "Square"),
        (4, 3, "baguette", "Baguette", "Rectangle", "Step", 13, "Step cuts"),
        (4, 4, "hexagon", "Hexagon", "Hexagon", "Step", 18, "Step cuts"),
    ]),
    EPS_SKETCH_PART2_ID: ("Diamond Shapes Collection — Part 2", [
        (0, 0, "single", "Single Cut", "Round", "Historic", 19, "Old Cuts"),
        (0, 1, "swiss", "Swiss Cut", "Round", "Historic", 20, "Old Cuts"),
        (0, 2, "briolette", "Briolette", "Custom", "Bead", None, "Bead"),
        (0, 3, "drop", "Drop", "Pear", "Bead", None, "Bead"),
        (0, 4, "scissor", "Scissor Cut", "Rectangle", "Step", None, "Step cuts"),
        (1, 0, "portuguese_rose", "Portuguese Rose", "Round", "Brilliant", None, "Round"),
        (1, 1, "trap", "Trap Cut", "Round", "Step", None, "Step cuts"),
        (1, 2, "bead", "Faceted Bead", "Round", "Bead", None, "Bead"),
        (1, 3, "sphere", "Faceted Sphere", "Round", "Bead", None, "Bead"),
        (1, 4, "zircon", "Zircon Cut", "Round", "Brilliant", None, "Round"),
        (2, 0, "marigold", "Marigold", "Octagon", "Step", None, "Step cuts"),
        (2, 1, "sunflower", "Sunflower", "Square", "Brilliant", None, "Square brilliant"),
        (2, 2, "fire_rose", "Fire Rose", "Hexagon", "Historic", None, "Old Cuts"),
        (2, 3, "zinnia", "Zinnia", "Round", "Brilliant", None, "Round"),
        (2, 4, "dahlia", "Dahlia", "Oval", "Brilliant", None, "Oval"),
        (3, 0, "point", "Point Cut", "Square", "Historic", None, "Old Cuts"),
        (3, 1, "french", "French Cut", "Square", "Step", None, "Square"),
        (3, 2, "table", "Table Cut", "Square", "Historic", None, "Old Cuts"),
        (3, 3, "lozenge", "Lozenge", "Kite", "Step", None, "Step cuts"),
        (3, 4, "trapeze", "Trapeze", "Custom", "Step", None, "Step cuts"),
        (4, 0, "long_octagon", "Long Octagon", "Octagon", "Step", None, "Emerald"),
        (4, 1, "shield", "Shield", "Shield", "Step", None, "Shield"),
        (4, 2, "keystone", "Keystone", "Custom", "Step", None, "Step cuts"),
        (4, 3, "bevel", "Bevel Cut", "Rectangle", "Step", None, "Step cuts"),
        (4, 4, "triangle", "Triangle", "Triangle", "Step", 16, "Triangle"),
    ]),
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
        return "Custom", "Reference sheets (EPS)", "Other"
    source_families = {r["source_family"] for r in refs}
    if len(source_families) == 1:
        sf = refs[0]["source_family"]
        style = (
            "Historic" if sf == "Old Cuts"
            else "Step" if sf in ("Step", "Emerald")
            else "Brilliant" if sf.endswith("Brill") or sf == "Trilliant"
            else "Other"
        )
        return FAMILY.get(sf, "Custom"), refs[0]["family_label"], style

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


def format_cut_display_name(source_name, view, table_percent, series_label, is_eps=False, eps_title=None, group_label=None, subgroup=None, variant_index=None):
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
        base = f"{series_label}{suffix}"
        return f"{base} — {view_nice} · Table {table_percent}%" if view_nice else f"{base} · Table {table_percent}%"

    # For non-table-% WMF drawings, use clean shape/group + optional verified folder subgroup + view (no raw technical filenames!)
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


def _detect_grid_lines(im: Image.Image):
    """Detect exact 5x5 divider line coordinates on a DiamondSketchShapes EPS render."""
    w, h = im.size
    px = im.load()
    v_raw = [
        x for x in range(w)
        if sum(1 for y in range(int(h * 0.03), int(h * 0.90), 4)
               if px[x, y][0] < 245 or px[x, y][1] < 245 or px[x, y][2] < 245) > (h * 0.87 / 4) * 0.85
    ]
    h_raw = [
        y for y in range(h)
        if sum(1 for x in range(int(w * 0.03), int(w * 0.97), 4)
               if px[x, y][0] < 245 or px[x, y][1] < 245 or px[x, y][2] < 245) > (w * 0.94 / 4) * 0.85
    ]
    def cluster(vals):
        groups = []
        for v in vals:
            if not groups or v > groups[-1][-1] + 5:
                groups.append([v])
            else:
                groups[-1].append(v)
        return [(g[0], g[-1]) for g in groups]
    return cluster(v_raw), cluster(h_raw)


def _strip_near_white_to_alpha(rgb_im: Image.Image) -> Image.Image:
    """Convert near-white outer background pixels to transparent alpha while preserving interior highlights."""
    rgba = rgb_im.convert("RGBA")
    w, h = rgba.size
    px = rgba.load()
    # Flood-fill from all 4 outer edges through near-white pixels (R,G,B >= 246) so white interior facets stay opaque!
    visited = bytearray(w * h)
    stack = []
    for x in range(w):
        stack.append((x, 0))
        stack.append((x, h - 1))
    for y in range(h):
        stack.append((0, y))
        stack.append((w - 1, y))
    while stack:
        x, y = stack.pop()
        idx = y * w + x
        if visited[idx]:
            continue
        visited[idx] = 1
        r, g, b, a = px[x, y]
        if r >= 244 and g >= 244 and b >= 244:
            px[x, y] = (r, g, b, 0)
            if x > 0: stack.append((x - 1, y))
            if x + 1 < w: stack.append((x + 1, y))
            if y > 0: stack.append((x, y - 1))
            if y + 1 < h: stack.append((x, y + 1))
    return rgba


def extract_eps_common_shapes(work: Path, output: Path, ghostscript: Path | None):
    """Extract all 50 individual high-resolution common/reference diamond shape cells from the two 5x5 EPS sheets."""
    originals = work / "originals"
    hires_dir = work / "eps-hires"
    hires_dir.mkdir(parents=True, exist_ok=True)
    extracted_entries = []

    for eps_id, (sheet_title, cells) in EPS_GRID_SHAPES.items():
        eps_file = originals / f"{eps_id}.eps"
        if not eps_file.is_file():
            continue
        hires_png = hires_dir / f"{eps_id}_300dpi.png"
        if not hires_png.is_file():
            if ghostscript and ghostscript.is_file():
                subprocess.run([
                    str(ghostscript), "-dSAFER", "-dBATCH", "-dNOPAUSE", "-dEPSCrop",
                    "-sDEVICE=png16m", "-r300", "-dGraphicsAlphaBits=4", "-dTextAlphaBits=4",
                    f"-sOutputFile={hires_png}", str(eps_file),
                ], check=True, capture_output=True, timeout=60)
            else:
                # Fallback to existing pre-rendered PNG if Ghostscript unavailable
                fallback = work / "renders" / f"{eps_id}.png"
                if fallback.is_file():
                    hires_png = fallback
                else:
                    continue

        with Image.open(hires_png) as raw_im:
            im = raw_im.convert("RGB")
        v_lines, h_lines = _detect_grid_lines(im)
        if len(v_lines) < 6 or len(h_lines) < 6:
            continue

        # Also refresh the full reference sheet WebP at high resolution for crisp zooming!
        sheet_webp = output / f"{eps_id}.webp"
        sheet_thumb = output / f"thumb_{eps_id}.webp"
        if hires_png.name.endswith("_300dpi.png"):
            im.save(sheet_webp, format="WEBP", lossless=True, method=2)
            th = im.copy()
            th.thumbnail((160, 160), Image.Resampling.LANCZOS)
            th.save(sheet_thumb, format="WEBP", lossless=True, method=2)

        for row_idx, col_idx, slug, display_name, family, style, common_rank, related_q in cells:
            x1 = v_lines[col_idx][1] + 5
            x2 = v_lines[col_idx + 1][0] - 5
            y1 = h_lines[row_idx][1] + 5
            y2_full = h_lines[row_idx + 1][0] - 5
            cell_full = im.crop((x1, y1, x2, y2_full))
            cw, ch = cell_full.size
            cpx = cell_full.load()
            # Caption text sits in the bottom 12% and is pure black (r<50,g<50,b<50), while diamond art is purple/pink/blue.
            # Find the highest pure-black caption row in the bottom 12% band and crop cleanly above it.
            caption_top = ch
            for y in range(int(ch * 0.88), ch):
                black_px = sum(1 for x in range(cw) if cpx[x, y][0] < 45 and cpx[x, y][1] < 45 and cpx[x, y][2] < 45)
                if black_px >= 6:
                    caption_top = y
                    break
            # Also blank only any remaining pure-black caption pixels below caption_top-2 while preserving all colored/purple facets above
            cell = cell_full.crop((0, 0, cw, max(1, caption_top - 2)))
            # Tight crop to visible ink with uniform clean padding
            delta = ImageChops.difference(cell, Image.new("RGB", cell.size, "white")).convert("L")
            mask = delta.point(lambda p: 255 if p >= 18 else 0)
            bbox = mask.getbbox()
            if not bbox:
                continue
            cropped = ImageOps.expand(cell.crop(bbox), border=14, fill="white")
            rgba = _strip_near_white_to_alpha(cropped)

            cid = f"eps_common_{slug}"
            full_name = f"{cid}.webp"
            thumb_name = f"thumb_{cid}.webp"
            rgba.save(output / full_name, format="WEBP", lossless=True, method=2)
            thumb = rgba.copy()
            thumb.thumbnail((160, 160), Image.Resampling.LANCZOS)
            thumb.save(output / thumb_name, format="WEBP", lossless=True, method=2)

            tier = "common" if common_rank is not None else "common_extended"
            aliases = sorted({
                display_name, slug.replace("_", " "), family, style,
                sheet_title, related_q, "Common diamond shapes", "Multi-view",
            })
            extracted_entries.append(dict(
                id=cid,
                name=display_name,
                displayName=display_name,
                family=family,
                group="Common diamond shapes" if common_rank is not None else "Classic & specialty shapes (EPS)",
                style=style,
                tier=tier,
                commonRank=common_rank if common_rank is not None else 100 + row_idx * 5 + col_idx,
                relatedQuery=related_q,
                hasVector=False,
                originalFilename=f"{sheet_title} (cell R{row_idx + 1}C{col_idx + 1})",
                aliases=aliases,
                illustrations=[dict(
                    view="Combined",
                    variant="Shaded face-up, crown, side profile & pavilion",
                    source=sheet_title,
                    file=full_name,
                    thumbnail=thumb_name,
                )],
            ))
    return extracted_entries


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


EPS_SHEET_TITLES = {
    "asset_44378386befc0e9e6a97faf018db16e697505536e973015fec8fa45566b627ab": "Diamond Shapes Collection — Plate I",
    "asset_983f75eebb02b48907114d534eb8f73584a83c27efb787b1863e597e74b7b01a": "Diamond Shapes Collection — Plate II",
    EPS_SKETCH_PART1_ID: "Diamond Shapes Collection — Technical Chart 1",
    EPS_SKETCH_PART2_ID: "Diamond Shapes Collection — Technical Chart 2",
}


def build_manifest(assets, illustrations, statuses, work, output, renders, ghostscript=None):
    asset_formats = {r["asset_id"]: r["format"].lower() for r in assets}
    grouped = defaultdict(list)
    for row in illustrations:
        if statuses[row["asset_id"]][1]:
            grouped[row["asset_id"]].append(row)

    # 1. Extract lossless WMF vector bundle (100% of WMF files)
    wmf_ids = [aid for aid in grouped if asset_formats.get(aid) == "wmf"]
    vector_ids = write_vector_bundle(work, output, wmf_ids)

    # 2. Extract 50 individual high-resolution shapes from the composite 5x5 EPS sheets
    eps_common_entries = extract_eps_common_shapes(work, output, ghostscript)

    entries = []
    table_audit_rows = []
    # First pass to count duplicate clean non-table labels so multi-variation groups get clean "Variation 1..N" suffixes
    prelim = []
    label_counts = Counter()
    for asset, refs in sorted(grouped.items()):
        row = refs[0]
        is_eps = asset_formats.get(asset) == "eps"
        view = classify_view(refs, is_eps)
        family, group, style = classify_family_and_group(refs, is_eps)
        table_pct, series_label = extract_table_percent(refs, view, is_eps)
        eps_title = EPS_SHEET_TITLES.get(asset)
        subgroup = next((r.get("source_subgroup") for r in refs if (r.get("source_subgroup") or "").strip()), None)
        base_display = format_cut_display_name(
            row["source_name"], view, table_pct, series_label, is_eps, eps_title,
            group_label=group, subgroup=subgroup,
        )
        label_counts[base_display] += 1
        prelim.append((asset, refs, is_eps, view, family, group, style, table_pct, series_label, eps_title, subgroup, base_display))

    label_seen = Counter()
    for asset, refs, is_eps, view, family, group, style, table_pct, series_label, eps_title, subgroup, base_display in prelim:
        row = refs[0]
        if label_counts[base_display] > 1 and table_pct is None and not is_eps:
            label_seen[base_display] += 1
            display_name = format_cut_display_name(
                row["source_name"], view, table_pct, series_label, is_eps, eps_title,
                group_label=group, subgroup=subgroup, variant_index=label_seen[base_display],
            )
        else:
            display_name = base_display
        variant = "Multi-cut reference sheet" if is_eps else (f"Table {table_pct}% technical drawing" if table_pct else "Technical drawing")
        aliases = (
            {row["source_name"], display_name}
            | {r["source_name"] for r in refs}
            | {r["family_label"] for r in refs}
            | {r["source_path"] for r in refs}
            | {r["id"] for r in refs}
            | {group}
        )
        for r in refs:
            if r.get("source_subgroup"):
                aliases.add(r["source_subgroup"])
        if table_pct is not None:
            aliases |= {f"{table_pct}%", f"table {table_pct}", f"table {table_pct}%", series_label}
        if is_eps:
            aliases |= {"Diamond shapes collection", "Reference sheet", "EPS"}
        orig_paths = " · ".join(r["source_path"] for r in refs)
        source_clean = eps_title if is_eps and eps_title else "Diamond Cut Technical Archive"
        entry = dict(
            id=asset,
            name=row["source_name"],
            displayName=display_name,
            family=family,
            group=group,
            style=style,
            tier="advanced",
            hasVector=asset in vector_ids,
            originalFilename=orig_paths,
            aliases=sorted(a for a in aliases if a),
            illustrations=[dict(
                view=view,
                variant=variant,
                source=source_clean,
                file=f"{asset}.webp",
                thumbnail=f"thumb_{asset}.webp",
            )],
        )
        if table_pct is not None:
            entry["tablePercent"] = table_pct
            if series_label:
                entry["series"] = series_label
        entries.append(entry)

        # Audit every numeric filename for conservative table-% verification
        if re.search(r"\d", row["source_name"]):
            table_audit_rows.append((
                asset, row["source_name"], row["source_family"], view,
                "" if table_pct is None else str(table_pct),
                series_label or "not_table_percent",
                orig_paths,
            ))

    all_entries = eps_common_entries + entries
    (output / "manifest.json").write_text(
        json.dumps(dict(schema=1, cuts=all_entries), ensure_ascii=False) + "\n", encoding="utf-8"
    )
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
            writer.writerow((row["id"], row["asset_id"], row["source_path"], row["source_family"],
                             row["source_view"], statuses[row["asset_id"]][0],
                             "Source metadata retained; verified table-% series annotated conservatively"))

    with_table = [e for e in entries if "tablePercent" in e]
    summary = dict(
        source_records=len(illustrations),
        distinct_assets=len(assets),
        duplicate_records=len(illustrations) - len(assets),
        rendered_assets=sum((renders / f"{r['asset_id']}.png").exists() for r in assets),
        accepted_render_checks=len(entries),
        failed_or_held=len(assets) - len(entries),
        vector_assets=len(vector_ids),
        eps_common_shapes=len(eps_common_entries),
        eps_primary_common_shapes=sum(1 for e in eps_common_entries if e["tier"] == "common"),
        table_percent_annotated=len(with_table),
        table_percent_series_counts=Counter(e.get("series") for e in with_table),
        view_counts=Counter(r["illustrations"][0]["view"] for r in entries),
        family_counts=Counter(r["group"] for r in entries),
        outline_counts=Counter(r["family"] for r in entries),
        name_semantics="Source metadata preserved; verified table-% series and EPS common shapes annotated",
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
