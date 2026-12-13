#!/usr/bin/env python3
"""Verification tests for v0.8.3 Precious Metals & Jeweler's Lab datasets and v0.1.0 Resource Archive."""

from __future__ import annotations

import hashlib
import json
import pathlib
import sqlite3
import unittest
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
PUBLIC_JSON = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "precious_metals_lab.json"
PRIVATE_SQLITE = ROOT / ".local" / "private-v02" / "laboratories" / "precious_metals_lab.sqlite"
STAGING_ZIP = ROOT / ".local" / "scientific-resources" / "MineralAtlas-Jewelry-Scientific-Resources-v0.1.0.zip"


class PreciousMetalsLabDatasetTest(unittest.TestCase):
    def test_public_json_has_all_60_calculators_and_metallurgy(self) -> None:
        self.assertTrue(PUBLIC_JSON.is_file(), f"Missing {PUBLIC_JSON}")
        data = json.loads(PUBLIC_JSON.read_text(encoding="utf-8"))
        self.assertEqual(data["schema"], "mineralatlas.precious_metals_lab.v1")
        calcs = data["calculators"]
        self.assertEqual(len(calcs), 60)
        self.assertEqual([c["num"] for c in calcs], list(range(1, 61)))
        self.assertGreaterEqual(len(data["alloys"]), 30)
        self.assertEqual(len(data["finenessSystems"]), 4)
        self.assertGreaterEqual(len(data["purityStamps"]), 15)
        self.assertEqual(len(data["wireGauges"]), 37)  # AWG/SWG 0..36
        self.assertGreaterEqual(len(data["platingElements"]), 8)
        self.assertAlmostEqual(data["faradayConstantCPerMol"], 96485.33212, places=3)

    def test_private_sqlite_and_staged_zip_integrity(self) -> None:
        if not PRIVATE_SQLITE.is_file():
            self.skipTest("Private SQLite not present in CI")
        con = sqlite3.connect(PRIVATE_SQLITE)
        try:
            cur = con.cursor()
            self.assertEqual(cur.execute("SELECT COUNT(*) FROM calculators").fetchone()[0], 60)
            self.assertGreaterEqual(cur.execute("SELECT COUNT(*) FROM alloys").fetchone()[0], 30)
            hits = cur.execute("SELECT COUNT(*) FROM precious_metals_fts WHERE precious_metals_fts MATCH 'Platinum'").fetchone()[0]
            self.assertGreaterEqual(hits, 3)
        finally:
            con.close()

        if STAGING_ZIP.is_file():
            with zipfile.ZipFile(STAGING_ZIP) as zf:
                names = set(zf.namelist())
                self.assertIn("SHA256SUMS.txt", names)
                self.assertIn("licensing_manifest.json", names)
                self.assertIn("owner_vintage_jewelry_presentation.json", names)
                # Verify every SHA-256 entry in SHA256SUMS.txt
                for line in zf.read("SHA256SUMS.txt").decode("utf-8").splitlines():
                    if not line.strip():
                        continue
                    expected_hash, member = line.split("  ", 1)
                    actual_hash = hashlib.sha256(zf.read(member)).hexdigest()
                    self.assertEqual(actual_hash, expected_hash, f"Checksum mismatch for {member}")


if __name__ == "__main__":
    unittest.main()
