#!/usr/bin/env python3
"""Verification tests for v0.8.2 Colored Gemstone Clarity, Cutting Quality & Inclusion Plotting datasets."""

from __future__ import annotations

import json
import pathlib
import sqlite3
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
PUBLIC_JSON = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "colored_stone_clarity_plotting.json"
PRIVATE_SQLITE = ROOT / ".local" / "private-v02" / "laboratories" / "colored_stone_clarity_plotting.sqlite"


class ColoredStoneClarityDatasetTest(unittest.TestCase):
    def test_public_json_integrity(self) -> None:
        self.assertTrue(PUBLIC_JSON.is_file(), f"Missing {PUBLIC_JSON}")
        data = json.loads(PUBLIC_JSON.read_text(encoding="utf-8"))
        self.assertEqual(data["schema"], "mineralatlas.colored_stone_clarity_plotting.v1")
        types = data["clarityTypes"]
        self.assertEqual([t["type"] for t in types], ["Type I", "Type II", "Type III"])
        mapped_total = sum(len(t["gemstones"]) for t in types)
        self.assertGreaterEqual(mapped_total, 50)
        # Ensure Emerald is Type III, Ruby is Type II, Aquamarine is Type I
        by_type = {t["type"]: t["gemstones"] for t in types}
        self.assertIn("Aquamarine", by_type["Type I"])
        self.assertIn("Ruby", by_type["Type II"])
        self.assertIn("Emerald", by_type["Type III"])

        symbols = data["plottingSymbols"]
        self.assertEqual(len(symbols), 14)
        valid_roles = {"red", "green", "red_green"}
        for s in symbols:
            self.assertIn(s["colorRole"], valid_roles)

        outlines = data["outlineTemplates"]
        self.assertEqual(len(outlines), 8)
        self.assertIn("emerald", {o["id"] for o in outlines})

    def test_private_sqlite_fts4(self) -> None:
        if not PRIVATE_SQLITE.is_file():
            self.skipTest("Private SQLite not present in CI")
        con = sqlite3.connect(PRIVATE_SQLITE)
        try:
            cur = con.cursor()
            n_types = cur.execute("SELECT COUNT(*) FROM clarity_types").fetchone()[0]
            n_syms = cur.execute("SELECT COUNT(*) FROM plotting_symbols").fetchone()[0]
            self.assertEqual(n_types, 3)
            self.assertEqual(n_syms, 14)
            fts_hits = cur.execute("SELECT COUNT(*) FROM clarity_plotting_fts WHERE clarity_plotting_fts MATCH 'Emerald'").fetchone()[0]
            self.assertGreaterEqual(fts_hits, 1)
        finally:
            con.close()


if __name__ == "__main__":
    unittest.main()
