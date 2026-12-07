import json
import pathlib
import sqlite3
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
JSON_PATH = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "origins_phenomena.json"
SQLITE_PATH = ROOT / ".local" / "private-v02" / "laboratories" / "origins_phenomena.sqlite"


class OriginsPhenomenaDatasetTests(unittest.TestCase):
    def test_public_json_integrity(self) -> None:
        self.assertTrue(JSON_PATH.is_file())
        data = json.loads(JSON_PATH.read_text(encoding="utf-8"))
        self.assertGreaterEqual(len(data["deposits"]), 35)
        self.assertEqual(len(data["opticalPhenomena"]), 14)
        self.assertGreaterEqual(len(data["provenanceChecklist"]), 8)
        self.assertGreaterEqual(len(data["depositComparisonPresets"]), 4)

    def test_private_sqlite_matches_json(self) -> None:
        if not SQLITE_PATH.is_file():
            self.skipTest("Private SQLite not present in CI")
        data = json.loads(JSON_PATH.read_text(encoding="utf-8"))
        con = sqlite3.connect(SQLITE_PATH)
        cur = con.cursor()
        self.assertEqual(cur.execute("SELECT COUNT(*) FROM deposits").fetchone()[0], len(data["deposits"]))
        self.assertEqual(cur.execute("SELECT COUNT(*) FROM optical_phenomena").fetchone()[0], len(data["opticalPhenomena"]))
        con.close()


if __name__ == "__main__":
    unittest.main()
