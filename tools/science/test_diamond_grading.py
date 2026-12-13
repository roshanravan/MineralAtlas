import json
import pathlib
import sqlite3
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
JSON_PATH = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "diamond_grading_screening.json"
SQLITE_PATH = ROOT / ".local" / "private-v02" / "laboratories" / "diamond_grading_screening.sqlite"


class DiamondGradingDatasetTests(unittest.TestCase):
    def test_public_json_integrity(self) -> None:
        self.assertTrue(JSON_PATH.is_file())
        data = json.loads(JSON_PATH.read_text(encoding="utf-8"))
        self.assertEqual(len(data["colorGroups"]), 5)
        total_dz = sum(len(g["grades"]) for g in data["colorGroups"])
        self.assertEqual(total_dz, 23)  # D through Z inclusive
        self.assertEqual(len(data["clarityGrades"]), 11)  # FL through I3
        self.assertEqual(len(data["clarityFactors"]), 5)
        self.assertGreaterEqual(len(data["clarityCharacteristics"]), 14)
        self.assertEqual(len(data["diamondTypes"]), 6)
        self.assertGreaterEqual(len(data["screeningInstruments"]), 6)

    def test_private_sqlite_matches_json(self) -> None:
        if not SQLITE_PATH.is_file():
            self.skipTest("Private SQLite not present in CI")
        data = json.loads(JSON_PATH.read_text(encoding="utf-8"))
        con = sqlite3.connect(SQLITE_PATH)
        cur = con.cursor()
        self.assertEqual(cur.execute("SELECT COUNT(*) FROM clarity_grades").fetchone()[0], len(data["clarityGrades"]))
        self.assertEqual(cur.execute("SELECT COUNT(*) FROM diamond_types").fetchone()[0], len(data["diamondTypes"]))
        con.close()


if __name__ == "__main__":
    unittest.main()
