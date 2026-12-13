"""Synthetic unit tests for the diamond cut artwork validation and manifest pipeline."""
import csv
import hashlib
import io
import json
import sqlite3
import tempfile
import unittest
from pathlib import Path
from unittest import mock
from zipfile import ZipFile

from PIL import Image, ImageDraw

import build_cut_artwork as cut_art


def make_synthetic_archive(archive_path: Path, tamper_hash: bool = False):
    wmf_a = b"SYNTHETIC_WMF_CONTENT_ALPHA"
    wmf_b = b"SYNTHETIC_WMF_CONTENT_BETA"
    hash_a = hashlib.sha256(wmf_a).hexdigest()
    hash_b = hashlib.sha256(wmf_b).hexdigest()
    id_a = f"asset_{hash_a}"
    id_b = f"asset_{hash_b}"

    assets_rows = [
        {"asset_id": id_a, "format": "wmf", "original_asset": f"originals/{id_a}.wmf",
         "sha256": ("0" * 64 if tamper_hash else hash_a)},
        {"asset_id": id_b, "format": "wmf", "original_asset": f"originals/{id_b}.wmf",
         "sha256": hash_b},
    ]
    # Include a duplicate asset_id spanning two different views/families to test conflict handling
    ill_rows = [
        {"id": "ill_001", "asset_id": id_a, "source_path": "RdBrill/Crn-Pav/RbTest.wmf",
         "source_name": "RbTest", "source_family": "RdBrill", "family_label": "Round brilliant",
         "source_view": "Crn-Pav"},
        {"id": "ill_002", "asset_id": id_b, "source_path": "Marquise/Crown/MqTest.wmf",
         "source_name": "MqTest", "source_family": "Marquise", "family_label": "Marquise",
         "source_view": "Crown"},
        {"id": "ill_003", "asset_id": id_b, "source_path": "Emerald/Pavilion/EmDup.wmf",
         "source_name": "EmDup", "source_family": "Emerald", "family_label": "Emerald",
         "source_view": "Pavilion"},
    ]

    with tempfile.TemporaryDirectory() as tmp:
        db_path = Path(tmp) / "diamond_cuts.sqlite"
        conn = sqlite3.connect(db_path)
        conn.execute("CREATE TABLE assets (asset_id TEXT PRIMARY KEY)")
        conn.execute("CREATE TABLE illustrations (id TEXT PRIMARY KEY)")
        conn.executemany("INSERT INTO assets VALUES (?)", [(r["asset_id"],) for r in assets_rows])
        conn.executemany("INSERT INTO illustrations VALUES (?)", [(r["id"],) for r in ill_rows])
        conn.commit()
        conn.close()
        db_bytes = db_path.read_bytes()

    with ZipFile(archive_path, "w") as zf:
        buf = io.StringIO()
        w = csv.DictWriter(buf, fieldnames=["asset_id", "format", "original_asset", "sha256"])
        w.writeheader()
        w.writerows(assets_rows)
        zf.writestr("assets.csv", buf.getvalue().encode("utf-8-sig"))

        buf2 = io.StringIO()
        w2 = csv.DictWriter(buf2, fieldnames=["id", "asset_id", "source_path", "source_name",
                                              "source_family", "family_label", "source_view"])
        w2.writeheader()
        w2.writerows(ill_rows)
        zf.writestr("illustrations.csv", buf2.getvalue().encode("utf-8-sig"))

        zf.writestr("diamond_cuts.sqlite", db_bytes)
        zf.writestr(f"originals/{id_a}.wmf", wmf_a)
        zf.writestr(f"originals/{id_b}.wmf", wmf_b)
    return id_a, id_b


def draw_centered_diamond(path: Path, size=(240, 240), touch_edge: bool = False, blank: bool = False):
    img = Image.new("RGB", size, "white")
    if not blank:
        draw = ImageDraw.Draw(img)
        if touch_edge:
            draw.rectangle((0, 0, size[0] - 1, size[1] - 1), outline="black", width=4)
        else:
            draw.polygon([(120, 40), (200, 120), (120, 200), (40, 120)], outline="black", fill="#cccccc")
    img.save(path, format="PNG")


class CutArtworkPipelineTest(unittest.TestCase):
    def test_validate_accepts_centered_artwork_and_writes_webp_and_thumbnail(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            png = root / "ok.png"
            out = root / "asset_ok.webp"
            draw_centered_diamond(png)
            metrics = cut_art.validate(png, out)
            self.assertEqual(metrics[:2], [240, 240])
            self.assertTrue(out.is_file())
            thumb = root / "thumb_asset_ok.webp"
            self.assertTrue(thumb.is_file())
            with Image.open(thumb) as t:
                self.assertLessEqual(max(t.size), 160)

    def test_validate_rejects_blank_and_boundary_touching_images(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            blank_png = root / "blank.png"
            draw_centered_diamond(blank_png, blank=True)
            with self.assertRaises(ValueError):
                cut_art.validate(blank_png, root / "blank.webp")

            edge_png = root / "edge.png"
            draw_centered_diamond(edge_png, touch_edge=True)
            with self.assertRaises(ValueError):
                cut_art.validate(edge_png, root / "edge.webp")

    def test_records_verifies_digests_and_rejects_tampering(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            good_zip = root / "good.zip"
            id_a, id_b = make_synthetic_archive(good_zip, tamper_hash=False)
            work = root / "work"
            work.mkdir()
            assets, illustrations = cut_art.records(good_zip, work)
            self.assertEqual(len(assets), 2)
            self.assertEqual(len(illustrations), 3)
            self.assertTrue((work / "originals" / f"{id_a}.wmf").is_file())
            self.assertTrue((work / "originals" / f"{id_b}.wmf").is_file())

            bad_zip = root / "bad.zip"
            make_synthetic_archive(bad_zip, tamper_hash=True)
            work2 = root / "work2"
            work2.mkdir()
            with self.assertRaises(ValueError):
                cut_art.records(bad_zip, work2)

    def test_main_enforces_local_directory_and_builds_manifest_with_conflict_handling(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            archive = root / "archive.zip"
            id_a, id_b = make_synthetic_archive(archive)

            # Reject output outside .local
            with mock.patch("sys.argv", ["build_cut_artwork.py", str(archive), str(root / "work"), str(root / "out")]):
                with self.assertRaises(SystemExit):
                    cut_art.main()

            work = root / ".local" / "work"
            out = root / ".local" / "out"

            def fake_render(cmd, env=None, check=True):
                renders = Path(env["MINERALATLAS_RENDERS"])
                draw_centered_diamond(renders / f"{id_a}.png")
                draw_centered_diamond(renders / f"{id_b}.png")

            with mock.patch("sys.argv", ["build_cut_artwork.py", str(archive), str(work), str(out)]):
                with mock.patch("subprocess.run", side_effect=fake_render):
                    cut_art.main()

            manifest = json.loads((out / "manifest.json").read_text(encoding="utf-8"))
            self.assertEqual(manifest["schema"], 1)
            by_id = {c["id"]: c for c in manifest["cuts"]}
            self.assertEqual(set(by_id.keys()), {id_a, id_b})
            self.assertEqual(by_id[id_a]["family"], "Round")
            self.assertEqual(by_id[id_a]["style"], "Brilliant")
            self.assertEqual(by_id[id_a]["illustrations"][0]["view"], "Combined")
            # Conflicting duplicate records collapse to Custom / Multiple source groups / Unknown view
            self.assertEqual(by_id[id_b]["family"], "Custom")
            self.assertEqual(by_id[id_b]["group"], "Multiple source groups")
            self.assertEqual(by_id[id_b]["illustrations"][0]["view"], "Unknown")
            summary = json.loads((work / "artwork-summary.json").read_text(encoding="utf-8"))
            self.assertEqual(summary["source_records"], 3)
            self.assertEqual(summary["distinct_assets"], 2)
            self.assertEqual(summary["duplicate_records"], 1)
            self.assertEqual(summary["accepted_render_checks"], 2)
            self.assertEqual(summary["failed_or_held"], 0)

    def test_anomaly_classification_rules_and_manifest_only(self):
        self.assertEqual(cut_art.classify_view([{"source_view": "", "source_subgroup": "Both"}], False), "Combined")
        self.assertEqual(cut_art.classify_view([{"source_view": "Single", "source_subgroup": "Single"}], False), "Unknown")
        self.assertEqual(cut_art.classify_view([{"source_view": "", "source_subgroup": ""}], True), "Combined")
        self.assertEqual(
            cut_art.classify_family_and_group([{"source_family": "Unclassified EPS", "family_label": "Unclassified EPS"}], True),
            ("Custom", "Excluded composite sheet", "Other"),
        )
        self.assertEqual(
            cut_art.classify_family_and_group([{"source_family": "Others", "family_label": "Other cuts"}], False),
            ("Custom", "Specialty cuts", "Other"),
        )
        self.assertEqual(len(cut_art.EXCLUDED_COMPOSITE_EPS_IDS), 4)
        self.assertEqual(len(cut_art.COMMON_WMF_SHAPES), 27)
        self.assertIn("asset_468d1570130999f593237fe989c01f38894e6c1ea77051e9f4c8bb893ab65789", cut_art.COMMON_WMF_SHAPES)
        self.assertEqual(
            cut_art.COMMON_WMF_SHAPES["asset_468d1570130999f593237fe989c01f38894e6c1ea77051e9f4c8bb893ab65789"][1],
            "Old Mine Cut",
        )

    def test_verified_historical_and_unresolved_cut_semantics(self):
        # Old Mine Cut verified strictly from Old Cuts/Mine folder
        omc = cut_art.classify_cut_semantics(
            [{"source_family": "Old Cuts", "source_subgroup": "Mine", "source_name": "Mine1", "family_label": "Old Cuts"}],
            "Combined", "Custom", "Old Cuts", "Historic", None, None,
        )
        self.assertEqual(omc["cutting_style"], "Old Mine Cut")
        self.assertEqual(omc["family"], "Cushion")
        self.assertEqual(omc["browse_category"], "historic")
        self.assertEqual(omc["classification_status"], "verified")
        self.assertIn("OMC", omc["extra_aliases"])
        self.assertNotIn("Old European", omc["extra_aliases"])

        # Single Cut, Swiss Cut, Table Cut promoted out of generic Round/Step folders
        single = cut_art.classify_cut_semantics(
            [{"source_family": "Round", "source_subgroup": "", "source_name": "Single", "family_label": "Round"}],
            "Combined", "Round", "Round", "Other", None, None,
        )
        self.assertEqual(single["cutting_style"], "Single Cut")
        self.assertEqual(single["style"], "Historic")
        self.assertEqual(single["browse_category"], "historic")

        swiss = cut_art.classify_cut_semantics(
            [{"source_family": "Round", "source_subgroup": "", "source_name": "Swiss", "family_label": "Round"}],
            "Combined", "Round", "Round", "Other", None, None,
        )
        self.assertEqual(swiss["cutting_style"], "Swiss Cut")
        self.assertEqual(swiss["browse_category"], "historic")

        table_cut = cut_art.classify_cut_semantics(
            [{"source_family": "Step", "source_subgroup": "", "source_name": "Table1", "family_label": "Step cuts"}],
            "Combined", "Custom", "Step cuts", "Step", None, None,
        )
        self.assertEqual(table_cut["cutting_style"], "Table Cut")
        self.assertEqual(table_cut["family"], "Square")
        self.assertEqual(table_cut["browse_category"], "historic")

        # Generic numbered Cushion / Round catalog drawings remain unresolved (never guessed as Cushion Brilliant / Round Brilliant)
        cush60 = cut_art.classify_cut_semantics(
            [{"source_family": "Cushion", "source_subgroup": "", "source_name": "Cush60", "family_label": "Cushion"}],
            "Combined", "Cushion", "Cushion", "Other", None, None,
        )
        self.assertIsNone(cush60["cutting_style"])
        self.assertEqual(cush60["classification_status"], "unresolved")

        # Multi-folder shared crown template stays shared_geometry without double-counting
        shared = cut_art.classify_cut_semantics(
            [
                {"source_family": "Old Cuts", "source_subgroup": "Transition", "source_name": "Tran54", "family_label": "Old Cuts"},
                {"source_family": "RdBrill", "source_subgroup": "", "source_name": "RB54", "family_label": "Round brilliant"},
                {"source_family": "Round", "source_subgroup": "", "source_name": "Lovemark54Crn", "family_label": "Round"},
            ],
            "Crown", "Round", "Round · Old Cuts", "Historic", 54, "Transitional Round",
        )
        self.assertIsNone(shared["cutting_style"])
        self.assertEqual(shared["classification_status"], "shared_geometry")
        self.assertEqual(
            cut_art.classify_family_and_group([
                {"source_family": "Old Cuts", "family_label": "Old Cuts"},
                {"source_family": "Round", "family_label": "Round"},
                {"source_family": "RdBrill", "family_label": "Round brilliant"},
            ], False),
            ("Round", "Round · Old Cuts", "Historic"),
        )
        self.assertEqual(
            cut_art.classify_family_and_group([
                {"source_family": "Cushion", "family_label": "Cushion"},
                {"source_family": "Old Cuts", "family_label": "Old Cuts"},
            ], False),
            ("Cushion", "Old Cuts · Cushion", "Historic"),
        )
        self.assertEqual(
            cut_art.classify_family_and_group([
                {"source_family": "Shield", "family_label": "Shield"},
                {"source_family": "Step", "family_label": "Step cuts"},
            ], False),
            ("Shield", "Shield · Step", "Step"),
        )

    def test_conservative_table_percent_extraction_and_display_name(self):
        # Supported verified Crown and Crn-Pav series
        for sf, sv, sp, view, expected_pct in [
            ("OvalBrill", "Crown", "OvalBrill/Crown/Oval67Crn.wmf", "Crown", 67),
            ("OvalBrill", "Crown", "OvalBrill/Crown/Oval53Crn.wmf", "Crown", 53),
            ("OvalBrill", "Crn-Pav", "OvalBrill/Crn-Pav/Oval58K3.wmf", "Combined", 58),
            ("RdBrill", "Crn-Pav", "RdBrill/Crn-Pav/RB53S.wmf", "Combined", 53),
            ("Emerald", "Crown", "Emerald/Crown/Em64Crn.wmf", "Crown", 64),
            ("Old Cuts", "Crown", "Old Cuts/European/Crown/Eur48.wmf", "Crown", 48),
            ("Old Cuts", "Crn-Pav", "Old Cuts/Transition/Crn-Pav/Tran60L.wmf", "Combined", 60),
            ("SqBrill", "Crown", "SqBrill/Crown/Prin75Crn.wmf", "Crown", 75),
            ("RectBrill", "Crown", "RectBrill/Crown/PrinRect62crn.wmf", "Crown", 62),
            ("Round", "Crown", "Round/Crown/129Cut59Crn.wmf", "Crown", 59),
            ("MqBrill", "Crown", "MqBrill/Bezel Tip/Crown/Mq60.wmf", "Crown", 60),
            ("PearBrill", "Crown", "PearBrill/Bezel/Crown/Pear58Crn.wmf", "Crown", 58),
        ]:
            pct, series = cut_art.extract_table_percent([{"source_family": sf, "source_view": sv, "source_path": sp}], view)
            self.assertEqual(pct, expected_pct, sp)
            self.assertIsNotNone(series)

        # Explicitly rejected non-table numeric filenames, catalog IDs, patents, and Pavilion/Unknown views
        for sf, sv, sp, view in [
            ("Round", "Crown", "Round/Crown/USD373551Crn.wmf", "Crown"),
            ("Others", "Crown", "Others/Crown/Cut107Crn.wmf", "Crown"),
            ("Cushion", "Crown", "Cushion/Crown/Cush60Crn.wmf", "Crown"),
            ("Oval", "Crown", "Oval/Crown/Oval85Crn.wmf", "Crown"),
            ("Pear", "Crown", "Pear/Crown/Pear92Crn.wmf", "Crown"),
            ("Round", "Crown", "Round/Crown/Round75Crn.wmf", "Crown"),
            ("SqBrill", "Crown", "SqBrill/Crown/SqBrill64Crn.wmf", "Crown"),
            ("RectBrill", "Crn-Pav", "RectBrill/Crn-Pav/RectBrill89.wmf", "Combined"),
            ("Triangle", "Crown", "Triangle/Crown/Tri66Crn.wmf", "Crown"),
            ("Bead", "Single", "Bead/Single/Bead1.wmf", "Unknown"),
            ("RdBrill", "Pavilion", "RdBrill/Pavilion/Rb46Pav.wmf", "Pavilion"),
            ("OvalBrill", "Crown", "OvalBrill/Crown/Oval67Crn.wmf", "Unknown"),
        ]:
            pct, _ = cut_art.extract_table_percent([{"source_family": sf, "source_view": sv, "source_path": sp}], view)
            self.assertIsNone(pct, f"Should not assign table% to {sp}")

        self.assertEqual(
            cut_art.format_cut_display_name("Oval67Crn.wmf", "Crown", 67, "Oval Brilliant"),
            "Oval Brilliant — Crown View · Table 67%",
        )

    def test_wmf_vector_parsing_and_binary_bundle(self):
        import struct
        # Construct minimal valid WMF (standard header + CREATEPENINDIRECT + SELECTOBJECT + MOVETO + LINETO + POLYLINE + EOF)
        recs = bytearray()
        recs.extend(struct.pack("<IHhhhhhh", 9, 0x02FA, 1, 0, 0, 0, 0, 0))  # dashed pen (handle 0)
        recs.extend(struct.pack("<IHH", 4, 0x012D, 0))  # select handle 0
        recs.extend(struct.pack("<IHhh", 5, 0x0214, 10, 20))  # MOVETO (y=10, x=20)
        recs.extend(struct.pack("<IHhh", 5, 0x0213, 110, 220))  # LINETO (y=110, x=220)
        recs.extend(struct.pack("<IHHhhhh", 8, 0x0325, 2, 20, 10, 20, 110))  # POLYLINE 2 pts
        recs.extend(struct.pack("<IH", 3, 0x0000))  # EOF
        header = struct.pack("<HHHHIHI", 1, 9, 0x0300, (18 + len(recs)) // 2, 1, 9, 0)
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            work = root / ".local" / "w"
            out = root / ".local" / "o"
            (work / "originals").mkdir(parents=True)
            out.mkdir(parents=True)
            aid = "asset_" + "a" * 64
            (work / "originals" / f"{aid}.wmf").write_bytes(header + recs)
            vids = cut_art.write_vector_bundle(work, out, [aid])
            self.assertEqual(vids, {aid})
            blob = (out / "vectors.bin").read_bytes()
            self.assertTrue(blob.startswith(b"MAV1"))
            self.assertEqual(struct.unpack_from("<I", blob, 4)[0], 1)


if __name__ == "__main__":
    unittest.main()
