import json
import pathlib
import sqlite3
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
JSON_PATH = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "optics_lab.json"
SQLITE_PATH = ROOT / ".local" / "private-v02" / "laboratories" / "optics_lab.sqlite"


class OpticsLabDatasetTests(unittest.TestCase):
    def test_public_json_integrity(self) -> None:
        self.assertTrue(JSON_PATH.is_file())
        data = json.loads(JSON_PATH.read_text(encoding="utf-8"))
        self.assertGreaterEqual(len(data["spectra"]), 28)
        self.assertGreaterEqual(len(data["uvProfiles"]), 30)
        self.assertGreaterEqual(len(data["refractometerPresets"]), 8)
        for sp in data["spectra"]:
            self.assertGreaterEqual(len(sp["features"]), 1)
            for f in sp["features"]:
                self.assertTrue(400.0 <= f["wavelengthNm"] <= 700.0, sp["gemName"])

    def test_private_sqlite_matches_json(self) -> None:
        if not SQLITE_PATH.is_file():
            self.skipTest("Private SQLite not present in CI")
        data = json.loads(JSON_PATH.read_text(encoding="utf-8"))
        con = sqlite3.connect(SQLITE_PATH)
        cur = con.cursor()
        self.assertEqual(cur.execute("SELECT COUNT(*) FROM spectra").fetchone()[0], len(data["spectra"]))
        self.assertEqual(cur.execute("SELECT COUNT(*) FROM uv_profiles").fetchone()[0], len(data["uvProfiles"]))
        con.close()


if __name__ == "__main__":
    unittest.main()
