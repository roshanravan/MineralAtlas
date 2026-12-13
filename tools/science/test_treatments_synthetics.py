import json
import pathlib
import sqlite3
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
JSON_PATH = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "treatments_synthetics.json"
SQLITE_PATH = ROOT / ".local" / "private-v02" / "laboratories" / "treatments_synthetics.sqlite"


class TreatmentsSyntheticsDatasetTests(unittest.TestCase):
    def test_public_json_integrity(self) -> None:
        self.assertTrue(JSON_PATH.is_file())
        data = json.loads(JSON_PATH.read_text(encoding="utf-8"))
        self.assertGreaterEqual(len(data["enhancementCodes"]), 16)
        self.assertGreaterEqual(len(data["emeraldFillers"]), 6)
        self.assertGreaterEqual(len(data["syntheticsAndSimulants"]), 14)
        self.assertGreaterEqual(len(data["diagnosticClues"]), 20)
        codes = {c["code"] for c in data["enhancementCodes"]}
        for required in ("N", "H", "F", "U", "HPHT", "R", "D", "I"):
            self.assertIn(required, codes)

    def test_private_sqlite_matches_json(self) -> None:
        if not SQLITE_PATH.is_file():
            self.skipTest("Private SQLite not present in CI")
        data = json.loads(JSON_PATH.read_text(encoding="utf-8"))
        con = sqlite3.connect(SQLITE_PATH)
        cur = con.cursor()
        self.assertEqual(cur.execute("SELECT COUNT(*) FROM enhancement_codes").fetchone()[0], len(data["enhancementCodes"]))
        self.assertEqual(cur.execute("SELECT COUNT(*) FROM emerald_fillers").fetchone()[0], len(data["emeraldFillers"]))
        self.assertEqual(cur.execute("SELECT COUNT(*) FROM synthetics_simulants").fetchone()[0], len(data["syntheticsAndSimulants"]))
        con.close()


if __name__ == "__main__":
    unittest.main()
