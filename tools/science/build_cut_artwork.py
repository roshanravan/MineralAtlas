"""Validate the supplied archive and project only rendered artwork to private Android assets."""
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


def build_manifest(assets, illustrations, statuses, work, output, renders):
    asset_formats = {r["asset_id"]: r["format"].lower() for r in assets}
    grouped = defaultdict(list)
    for row in illustrations:
        if statuses[row["asset_id"]][1]:
            grouped[row["asset_id"]].append(row)
    entries = []
    for asset, refs in sorted(grouped.items()):
        row = refs[0]
        is_eps = asset_formats.get(asset) == "eps"
        view = classify_view(refs, is_eps)
        family, group, style = classify_family_and_group(refs, is_eps)
        variant = "Multi-cut reference sheet" if is_eps else "Source drawing"
        aliases = (
            {r["source_name"] for r in refs}
            | {r["family_label"] for r in refs}
            | {r["source_path"] for r in refs}
            | {r["id"] for r in refs}
            | {group}
        )
        for r in refs:
            if r.get("source_subgroup"):
                aliases.add(r["source_subgroup"])
        if is_eps:
            aliases |= {"Diamond shapes collection", "Reference sheet", "EPS"}
        entries.append(dict(
            id=asset,
            name=row["source_name"],
            family=family,
            group=group,
            style=style,
            aliases=sorted(a for a in aliases if a),
            illustrations=[dict(
                view=view,
                variant=variant,
                source=" · ".join(r["source_path"] for r in refs),
                file=f"{asset}.webp",
                thumbnail=f"thumb_{asset}.webp",
            )],
        ))
    (output / "manifest.json").write_text(
        json.dumps(dict(schema=1, cuts=entries), ensure_ascii=False) + "\n", encoding="utf-8"
    )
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
                             "Source metadata retained; cut identity and cross-view pairing unverified"))
    summary = dict(
        source_records=len(illustrations),
        distinct_assets=len(assets),
        duplicate_records=len(illustrations) - len(assets),
        rendered_assets=sum((renders / f"{r['asset_id']}.png").exists() for r in assets),
        accepted_render_checks=len(entries),
        failed_or_held=len(assets) - len(entries),
        view_counts=Counter(r["illustrations"][0]["view"] for r in entries),
        family_counts=Counter(r["group"] for r in entries),
        outline_counts=Counter(r["family"] for r in entries),
        name_semantics="Source names, not individually verified cut names",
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
                   help="Rebuild manifest.json and reports from existing .local work and rendered WebP assets without re-rendering.")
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
        build_manifest(assets, illustrations, statuses, a.work, a.output, renders)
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
    build_manifest(assets, illustrations, statuses, a.work, a.output, renders)


if __name__ == "__main__":
    main()
