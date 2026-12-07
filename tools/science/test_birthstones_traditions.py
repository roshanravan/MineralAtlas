#!/usr/bin/env python3
"""Verification tests for MineralAtlas Birthstones, Anniversaries & Gemstone Traditions dataset."""
from __future__ import annotations

import json
import pathlib
import sqlite3
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
PUBLIC_JSON = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "birthstones_traditions.json"
GEM_ENCYCLOPEDIA_JSON = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "gemstone_encyclopedia.json"
PRIVATE_SQLITE = ROOT / ".local" / "private-v02" / "laboratories" / "birthstones_traditions.sqlite"


class BirthstonesTraditionsDatasetTest(unittest.TestCase):
    def test_public_json_completeness_crosslinks_and_scientific_integrity(self) -> None:
        self.assertTrue(PUBLIC_JSON.is_file(), f"Missing {PUBLIC_JSON}")
        data = json.loads(PUBLIC_JSON.read_text(encoding="utf-8"))
        self.assertEqual(data["schema"], "mineralatlas.birthstones_traditions.v1")
        self.assertIn("NOT scientifically established", data["disclaimer"].replace("never as scientifically established", "NOT scientifically established"))

        counts = data["counts"]
        self.assertEqual(counts["months"], 12)
        self.assertGreaterEqual(counts["anniversaries"], 30)
        self.assertEqual(counts["zodiacSigns"], 12)
        self.assertEqual(counts["seasons"], 4)
        self.assertEqual(counts["planetaryTraditions"], 9)
        self.assertEqual(counts["daysOfWeek"], 7)
        self.assertGreaterEqual(counts["historicalSymbolism"], 15)
        self.assertGreaterEqual(counts["culturalTraditions"], 10)
        self.assertGreaterEqual(counts["giftOccasions"], 6)

        # Verify every gemEncyclopediaId cross-link points to an existing gemstone_encyclopedia.json ID
        valid_gem_ids = {g["id"] for g in json.loads(GEM_ENCYCLOPEDIA_JSON.read_text(encoding="utf-8"))["gemstones"]}
        for m in data["monthBirthstones"]:
            self.assertGreaterEqual(len(m["modern"]), 1)
            self.assertGreaterEqual(len(m["regionalVariations"]), 4)
            for g in m["modern"]:
                self.assertIn(g["gemEncyclopediaId"], valid_gem_ids, f"Invalid gem ID in {m['month']}: {g['gemEncyclopediaId']}")
        for a in data["weddingAnniversaries"]:
            self.assertIn(a["gemEncyclopediaId"], valid_gem_ids, f"Invalid gem ID in year {a['year']}: {a['gemEncyclopediaId']}")
        for z in data["zodiacGems"]:
            self.assertIn(z["primaryGemId"], valid_gem_ids, f"Invalid gem ID in {z['sign']}")
        for p in data["planetaryTraditions"]:
            self.assertIn(p["gemEncyclopediaId"], valid_gem_ids, f"Invalid gem ID in {p['body']}")
        for d in data["daysOfWeek"]:
            self.assertIn(d["primaryGemId"], valid_gem_ids, f"Invalid gem ID in {d['day']}")
        for s in data["historicalSymbolism"]:
            self.assertIn(s["gemEncyclopediaId"], valid_gem_ids, f"Invalid gem ID in {s['id']}")
        for c in data["culturalTraditions"]:
            for gid in c["linkedGems"]:
                self.assertIn(gid, valid_gem_ids, f"Invalid gem ID in {c['id']}: {gid}")

    def test_private_sqlite_fts4(self) -> None:
        if not PRIVATE_SQLITE.is_file():
            self.skipTest("Private SQLite not present in CI")
        con = sqlite3.connect(PRIVATE_SQLITE)
        try:
            cur = con.cursor()
            self.assertEqual(cur.execute("SELECT COUNT(*) FROM birthstones").fetchone()[0], 12)
            self.assertGreaterEqual(cur.execute("SELECT COUNT(*) FROM anniversaries").fetchone()[0], 30)
            hits = cur.execute("SELECT COUNT(*) FROM birthstones_fts WHERE birthstones_fts MATCH 'Navaratna'").fetchone()[0]
            self.assertGreaterEqual(hits, 1)
        finally:
            con.close()


if __name__ == "__main__":
    unittest.main(verbosity=2)
