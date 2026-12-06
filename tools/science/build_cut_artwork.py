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


def main():
    p = argparse.ArgumentParser(description=__doc__)
    for name in ("archive", "work", "output"):
        p.add_argument(name, type=Path)
    p.add_argument("--ghostscript", type=Path)
    a = p.parse_args()
    if any(".local" not in path.resolve().parts for path in (a.work, a.output)):
        p.error("Artwork work and output directories must stay under .local")
    a.work.mkdir(parents=True, exist_ok=True)
    a.output.mkdir(parents=True, exist_ok=True)
    assets, illustrations = records(a.archive, a.work)
    renders = (a.work / "renders").resolve()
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
    grouped = defaultdict(list)
    for row in illustrations:
        if statuses[row["asset_id"]][1]:
            grouped[row["asset_id"]].append(row)
    entries = []
    for asset, refs in sorted(grouped.items()):
        row = refs[0]
        families = {r["source_family"] for r in refs}
        source_family = row["source_family"]
        view_labels = {VIEWS.get(r["source_view"], "Unknown") for r in refs}
        view = view_labels.pop() if len(view_labels) == 1 else "Unknown"
        style = ("Historic" if source_family == "Old Cuts" else "Step" if source_family in ("Step","Emerald")
                 else "Brilliant" if source_family.endswith("Brill") or source_family == "Trilliant" else "Other")
        entries.append(dict(id=asset, name=row["source_name"], family=FAMILY.get(source_family, "Custom")
                            if len(families) == 1 else "Custom", group=row["family_label"] if len(families) == 1 else "Multiple source groups",
                            style=style, aliases=sorted({r["source_name"] for r in refs} | {r["family_label"] for r in refs}
                                                       | {r["source_path"] for r in refs} | {r["id"] for r in refs}),
                            illustrations=[dict(view=view, variant="Source drawing", source=" · ".join(r["source_path"] for r in refs),
                                                file=f"{asset}.webp", thumbnail=f"thumb_{asset}.webp")]))
    (a.output / "manifest.json").write_text(json.dumps(dict(schema=1,cuts=entries),ensure_ascii=False)+"\n",encoding="utf-8")
    with (a.work / "asset-validation.csv").open("w",encoding="utf-8-sig",newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(("asset_id","format","status","width","height","left","top","right","bottom","ink_pixels"))
        for row in assets:
            state, metrics = statuses[row["asset_id"]]
            writer.writerow((row["asset_id"],row["format"],state,*metrics))
    with (a.work / "illustration-validation.csv").open("w", encoding="utf-8-sig", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(("illustration_id", "asset_id", "source_path", "source_family",
                         "source_view", "render_status", "semantic_status"))
        for row in illustrations:
            writer.writerow((row["id"], row["asset_id"], row["source_path"], row["source_family"],
                             row["source_view"], statuses[row["asset_id"]][0],
                             "Source metadata retained; cut identity and cross-view pairing unverified"))
    summary = dict(source_records=len(illustrations), distinct_assets=len(assets), duplicate_records=len(illustrations)-len(assets),
                   rendered_assets=sum((renders/f"{r['asset_id']}.png").exists() for r in assets),
                   accepted_render_checks=len(entries), failed_or_held=len(assets)-len(entries),
                   view_counts=Counter(r["illustrations"][0]["view"] for r in entries),
                   family_counts=Counter(r["group"] for r in entries),
                   name_semantics="Source names, not individually verified cut names")
    (a.work / "artwork-summary.json").write_text(json.dumps(summary,indent=2)+"\n",encoding="utf-8")
    print(json.dumps(summary))


if __name__ == "__main__":
    main()
