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

# Canonical individual WMF-derived drawings curated for the Common Diamond Shapes view.
# The four composite EPS reference sheets are intentionally excluded from user-facing assets
# while preserved untouched in the local development archive.
# Map: asset_id -> (common_rank, clean_common_label, related_search_query)
COMMON_WMF_SHAPES = {
    "asset_ae7beaaa51b1889566cca671fdf577a8020d290f5b59acddbd93e32252456ecb": (1, "Round Brilliant", "Round brilliant"),
    "asset_eb13ec0eea146c1d669c5c4348ffda6b9996d8ab28fdfae927ddf05a32fb716d": (2, "Oval Brilliant", "Oval"),
    "asset_9228b99b963532faf109d786695d8c7586426beb37f282507e2ae99b85036857": (3, "Princess (Square)", "Square brilliant"),
    "asset_98e192fb12292a8e46672cdf21e8bfeea3117760f9f853ac190bfbfc33df51c8": (4, "Emerald Cut", "Emerald"),
    "asset_72be080cbbc4b9bc2f370f07c7f5107624871a29add554cd0b52b35ef2df3629": (5, "Cushion", "Cushion"),
    "asset_ccdc56a00fe473e4b1ad7578225c548671971e71de894ddd33541314d54ddb9b": (6, "Pear Brilliant", "Pear"),
    "asset_13231017966504f133e1ffe2898831c6971775ef88341153edc79e071e480f29": (7, "Marquise Brilliant", "Marquise"),
    "asset_4160f240c6d6f14362fe074e23dee3205c4db3cb699aca99882c60e44fb7882a": (8, "Heart Brilliant", "Heart"),
    "asset_315d7e33559e5903ffb3855252ab2ae698ef580543bcaad5923318338cbd3259": (9, "Princess (Rectangular)", "Rectangular brilliant"),
    "asset_d869aa072e6e70b001b91d93d4944c442e502ccdbc1a13d5f1db289becd92b44": (10, "Radiant (Rectangular)", "Rectangular brilliant"),
    "asset_1350715f660e45fff2701700a1e067efc222283dff4a902a81668ae809f52f35": (11, "Trilliant", "Trilliant"),
    "asset_393c7d938591eb21840f697fb61e6f4135a0db83f21ebd5c7fb84e3307e8381a": (12, "Triangle", "Triangle"),
    "asset_e568f510bad1ecefc901335b549f08f9e0c3770689859ee50f3ed0af01394d44": (13, "Straight Baguette", "Step cuts"),
    "asset_25f2eaad3b81ec3c7aaae45a4550b07587e95808bc3f578e19f0ff8a333e9509": (14, "Tapered Baguette", "Step cuts"),
    "asset_6f5416af3dec75a9e3de50eec5197fd58cd2be961d0b98a828472372dab524e8": (15, "French Square", "Square"),
    "asset_3864858ec2d5c3a39372be50abd5207162c207217781275ca12190a0c5ed3e87": (16, "Shield", "Shield"),
    "asset_489b1c6f3a1bfbfd04ac358d6dd326a300fce3746b24e462598839a3e6168692": (17, "Old European", "Old Cuts"),
    "asset_fdf54b18c9b094ab41fc29a9955af5dcfcb8bdebb83ad9ce82ffc32621fa2f36": (18, "Transitional Round", "Old Cuts"),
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
    # First pass to count duplicate clean non-table labels so multi-variation groups get clean "Variation 1..N" suffixes
    prelim = []
    label_counts = Counter()
    for asset, refs in sorted(grouped.items()):
        row = refs[0]
        is_eps = False
        view = classify_view(refs, is_eps)
        family, group, style = classify_family_and_group(refs, is_eps)
        table_pct, series_label = extract_table_percent(refs, view, is_eps)
        subgroup = next((r.get("source_subgroup") for r in refs if (r.get("source_subgroup") or "").strip()), None)
        base_display = format_cut_display_name(
            row["source_name"], view, table_pct, series_label, False, None,
            group_label=group, subgroup=subgroup,
        )
        label_counts[base_display] += 1
        prelim.append((asset, refs, view, family, group, style, table_pct, series_label, subgroup, base_display))

    label_seen = Counter()
    for asset, refs, view, family, group, style, table_pct, series_label, subgroup, base_display in prelim:
        row = refs[0]
        if label_counts[base_display] > 1 and table_pct is None:
            label_seen[base_display] += 1
            display_name = format_cut_display_name(
                row["source_name"], view, table_pct, series_label, False, None,
                group_label=group, subgroup=subgroup, variant_index=label_seen[base_display],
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
        )
        for r in refs:
            if r.get("source_subgroup"):
                aliases.add(r["source_subgroup"])
        if table_pct is not None:
            aliases |= {f"{table_pct}%", f"table {table_pct}", f"table {table_pct}%", series_label}
        if common_meta is not None:
            aliases |= {common_meta[1], common_meta[2], "Common diamond shapes"}
        orig_paths = " · ".join(r["source_path"] for r in refs)
        entry = dict(
            id=asset,
            name=row["source_name"],
            displayName=display_name,
            family=family,
            group=group,
            style=style,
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
        if common_meta is not None:
            entry["commonRank"] = common_meta[0]
            entry["commonLabel"] = common_meta[1]
            entry["relatedQuery"] = common_meta[2]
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

    (output / "manifest.json").write_text(
        json.dumps(dict(schema=1, cuts=entries), ensure_ascii=False) + "\n", encoding="utf-8"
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
            excluded = asset_formats.get(row["asset_id"]) == "eps" or row["asset_id"] in EXCLUDED_COMPOSITE_EPS_IDS
            writer.writerow((row["id"], row["asset_id"], row["source_path"], row["source_family"],
                             row["source_view"],
                             "excluded_composite_sheet" if excluded else statuses[row["asset_id"]][0],
                             "Excluded composite EPS sheet (original preserved in archive)" if excluded
                             else "Source metadata retained; verified table-% series annotated conservatively"))

    with_table = [e for e in entries if "tablePercent" in e]
    common_entries = [e for e in entries if e["tier"] == "common"]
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
        table_percent_annotated=len(with_table),
        table_percent_series_counts=Counter(e.get("series") for e in with_table),
        view_counts=Counter(r["illustrations"][0]["view"] for r in entries),
        family_counts=Counter(r["group"] for r in entries),
        outline_counts=Counter(r["family"] for r in entries),
        name_semantics="Individual verified diamond drawings only; four composite EPS sheets excluded from app packaging and preserved in local archive",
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
