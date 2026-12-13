import json
import pathlib
import sqlite3
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
JSON_PATH = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "gemstone_encyclopedia.json"
SQLITE_PATH = ROOT / ".local" / "private-v02" / "laboratories" / "gemstone_encyclopedia.sqlite"


class GemstoneEncyclopediaDatasetTests(unittest.TestCase):
    def test_public_json_integrity_and_constants(self) -> None:
        self.assertTrue(JSON_PATH.is_file(), f"Missing {JSON_PATH}")
        data = json.loads(JSON_PATH.read_text(encoding="utf-8"))
        gems = data["gemstones"]
        presets = data["comparisonPresets"]
        self.assertGreaterEqual(len(gems), 50)
        self.assertGreaterEqual(len(presets), 6)
        ids = {g["id"] for g in gems}
        self.assertEqual(len(ids), len(gems))
        for g in gems:
            self.assertGreaterEqual(g["riMin"], 1.30, g["name"])
            self.assertGreaterEqual(g["riMax"], g["riMin"], g["name"])
            self.assertGreaterEqual(g["sgMin"], 1.00, g["name"])
            self.assertGreaterEqual(g["sgMax"], g["sgMin"], g["name"])
            self.assertTrue(1.0 <= g["mohsMin"] <= g["mohsMax"] <= 10.0, g["name"])
            self.assertTrue(g["separationKeys"].strip(), g["name"])
        for p in presets:
            for gid in p["gemIds"]:
                self.assertIn(gid, ids)
        by_id = {g["id"]: g for g in gems}
        for key in ("gem_ruby", "gem_blue_sapphire", "gem_emerald"):
            self.assertGreaterEqual(len(by_id[key]["fieldChecklist"]), 3)

    def test_private_sqlite_fts_matches_json(self) -> None:
        if not SQLITE_PATH.is_file():
            self.skipTest("Private SQLite not present in CI")
        data = json.loads(JSON_PATH.read_text(encoding="utf-8"))
        con = sqlite3.connect(SQLITE_PATH)
        cur = con.cursor()
        count = cur.execute("SELECT COUNT(*) FROM gemstones").fetchone()[0]
        fts_count = cur.execute("SELECT COUNT(*) FROM gemstones_fts").fetchone()[0]
        con.close()
        self.assertEqual(count, len(data["gemstones"]))
        self.assertEqual(fts_count, len(data["gemstones"]))


if __name__ == "__main__":
    unittest.main()
