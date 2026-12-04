"""Generate private thumbnails from the validated photograph inventory."""
import argparse
from contextlib import closing
from io import BytesIO
from pathlib import Path
import re

from PIL import Image, ImageOps

from pipeline import digest, open_readonly


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("assets", type=Path)
    parser.add_argument("photos", type=Path)
    parser.add_argument("--include-originals", action="store_true",
                        help="Copy verified original-resolution JPEGs into the private asset folder")
    args = parser.parse_args()
    local = Path(".local").resolve()
    assets = args.assets.resolve()
    source = args.photos.resolve()
    if not assets.is_relative_to(local) or assets.is_relative_to(source) or source.is_relative_to(assets):
        parser.error("Write to an ignored .local asset directory separate from the originals")
    target = assets / "thumbnails"
    full_size = assets / "photos"
    if target.exists() or full_size.exists():
        parser.error("Use a fresh asset directory to avoid mixing thumbnails from different imports")
    with closing(open_readonly(assets / "science.sqlite")) as db:
        rows = db.execute("""SELECT DISTINCT photo.id, source_name, sha256 FROM photo
                             JOIN mineral_photo ON photo.id = photo_id WHERE readable = 1 ORDER BY photo.id""").fetchall()
    target.mkdir()
    if args.include_originals:
        full_size.mkdir()
    for key, name, checksum in rows:
        if not re.fullmatch(r"[a-z0-9_-]+", key):
            raise ValueError(f"Unsupported photo ID: {key}")
        path = (source / name).resolve()
        if not path.is_relative_to(source):
            raise ValueError(f"Photo is outside the source directory: {name}")
        data = path.read_bytes()
        if digest(data) != checksum:
            raise ValueError(f"Photo changed since the audit: {name}")
        with Image.open(BytesIO(data)) as image:
            thumb = ImageOps.exif_transpose(image).convert("RGB")
            thumb.thumbnail((192, 192), Image.Resampling.LANCZOS)
            thumb.save(target / f"{key}.webp", "WEBP", quality=80)
            if args.include_originals:
                # Preserve bytes for normally oriented images. Bake in EXIF orientation otherwise
                # because Android's BitmapFactory displays raw pixel orientation.
                if image.getexif().get(274, 1) == 1:
                    (full_size / f"{key}.jpg").write_bytes(data)
                else:
                    ImageOps.exif_transpose(image).convert("RGB").save(
                        full_size / f"{key}.jpg", "JPEG", quality=96)
    print(f"Generated {len(rows)} private WebP thumbnails")


if __name__ == "__main__":
    main()
