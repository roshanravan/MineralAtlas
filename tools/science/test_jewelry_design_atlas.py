#!/usr/bin/env python3
"""Verification tests for v0.8.4 Jewelry Design, Styles, Settings, Anatomy & Owner 2011 PPTX datasets."""

from __future__ import annotations

import json
import pathlib
import sqlite3
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
PUBLIC_JSON = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "jewelry_design_atlas.json"
PRIVATE_SQLITE = ROOT / ".local" / "private-v02" / "laboratories" / "jewelry_design_atlas.sqlite"


class JewelryDesignAtlasDatasetTest(unittest.TestCase):
    def test_public_json_coverage_and_owner_presentation(self) -> None:
        self.assertTrue(PUBLIC_JSON.is_file(), f"Missing {PUBLIC_JSON}")
        data = json.loads(PUBLIC_JSON.read_text(encoding="utf-8"))
        self.assertEqual(data["schema"], "mineralatlas.jewelry_design_atlas.v1")
        counts = data["counts"]
        self.assertGreaterEqual(counts["styles"], 60)
        self.assertGreaterEqual(counts["settings"], 25)
        self.assertGreaterEqual(counts["finishes"], 22)
        self.assertGreaterEqual(counts["platingCoatings"], 18)
        self.assertGreaterEqual(counts["chains"], 21)
        self.assertGreaterEqual(counts["claspsFindings"], 24)
        self.assertGreaterEqual(counts["techniquesCore"], 20)
        self.assertGreaterEqual(counts["enameling"], 8)
        self.assertEqual(counts["anatomyDiagrams"], 10)
        self.assertGreaterEqual(counts["anatomyHotspots"], 50)
        self.assertEqual(counts["totalAtlasEntries"], len(data["entries"]))

        # Verify Farshid Roshanravan's 2011 presentation metadata preserved cleanly
        pres = data["ownerPresentation"]
        self.assertEqual(pres["author"], "Farshid Roshanravan")
        self.assertEqual(pres["createdDate"], "2011-03-06")
        self.assertIn("excluded", pres["embeddedMediaNote"].lower())

    def test_private_sqlite_fts4(self) -> None:
        if not PRIVATE_SQLITE.is_file():
            self.skipTest("Private SQLite not present in CI")
        con = sqlite3.connect(PRIVATE_SQLITE)
        try:
            cur = con.cursor()
            self.assertGreaterEqual(cur.execute("SELECT COUNT(*) FROM entries").fetchone()[0], 200)
            self.assertEqual(cur.execute("SELECT COUNT(*) FROM anatomy_diagrams").fetchone()[0], 10)
            hits = cur.execute("SELECT COUNT(*) FROM jewelry_design_fts WHERE jewelry_design_fts MATCH 'Florentine'").fetchone()[0]
            self.assertGreaterEqual(hits, 1)
            enamel_hits = cur.execute("SELECT COUNT(*) FROM jewelry_design_fts WHERE jewelry_design_fts MATCH 'Plique'").fetchone()[0]
            self.assertGreaterEqual(enamel_hits, 1)
        finally:
            con.close()


if __name__ == "__main__":
    unittest.main()
