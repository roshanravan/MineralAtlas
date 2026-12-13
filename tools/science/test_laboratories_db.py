"""Unit and integrity tests for MineralAtlas Laboratory SQLite databases."""

from __future__ import annotations

import contextlib
import json
import pathlib
import sqlite3
import tempfile
import unittest

import build_laboratories_db as builder


class LaboratoriesDatabaseTests(unittest.TestCase):
    def setUp(self) -> None:
        self._tmp = tempfile.TemporaryDirectory()
        self.tmp_dir = pathlib.Path(self._tmp.name)
        self.diamonds_path = self.tmp_dir / "diamonds.sqlite"
        self.pearls_path = self.tmp_dir / "pearls.sqlite"
        builder.build_diamonds_db(self.diamonds_path)
        builder.build_pearls_db(self.pearls_path)

    def tearDown(self) -> None:
        self._tmp.cleanup()

    def test_diamonds_integrity_and_foreign_keys(self) -> None:
        with contextlib.closing(sqlite3.connect(self.diamonds_path)) as con:
            self.assertEqual(con.execute("PRAGMA integrity_check").fetchone()[0], "ok")
            self.assertEqual(con.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_diamonds_exact_27_hues_and_5_specials(self) -> None:
        with contextlib.closing(sqlite3.connect(self.diamonds_path)) as con:
            circle = con.execute(
                "SELECT wheel_order, name, valid_grades_json FROM hues WHERE is_special = 0 ORDER BY wheel_order"
            ).fetchall()
            specials = con.execute(
                "SELECT name, valid_grades_json FROM hues WHERE is_special = 1 ORDER BY wheel_order"
            ).fetchall()
            self.assertEqual(len(circle), 27)
            self.assertEqual(circle[0][1], "Red")
            self.assertEqual(circle[8][1], "Yellow")
            self.assertEqual(circle[13][1], "Green")
            self.assertEqual(circle[18][1], "Blue")
            self.assertEqual(circle[26][1], "Purplish Red")
            self.assertEqual([s[0] for s in specials], ["Pink", "Brown", "Gray", "White", "Black"])
            # Red, White, Black take Fancy only; Yellow takes 6 Fancy grades (above D-Z)
            red_grades = json.loads(circle[0][2])
            yellow_grades = json.loads(circle[8][2])
            blue_grades = json.loads(circle[18][2])
            self.assertEqual(red_grades, ["Fancy"])
            self.assertEqual(len(yellow_grades), 6)
            self.assertEqual(yellow_grades[0], "Fancy Light")
            self.assertEqual(len(blue_grades), 9)

    def test_diamonds_verified_study_totals(self) -> None:
        with contextlib.closing(sqlite3.connect(self.diamonds_path)) as con:
            # Backward-compatible Pink 2002 study_grade table
            total, t1, t2 = con.execute(
                "SELECT SUM(total), SUM(type_i), SUM(type_ii) FROM study_grade"
            ).fetchone()
            self.assertEqual(total, 1490)
            self.assertEqual(t1, 1166)
            self.assertEqual(t2, 324)

            # Blue 1998 total = 462, clarity = 294
            blue_total = con.execute(
                "SELECT SUM(count_value) FROM study_series WHERE study_id='study.blue_1998' AND series_name LIKE 'Fancy Grade%'"
            ).fetchone()[0]
            self.assertEqual(blue_total, 462)
            blue_clarity = con.execute(
                "SELECT SUM(count_value) FROM study_series WHERE study_id='study.blue_1998' AND series_name LIKE 'Clarity%'"
            ).fetchone()[0]
            self.assertEqual(blue_clarity, 294)

            # Pink 2002 modifier table = 972
            pink_mods = con.execute(
                "SELECT SUM(count_value) FROM study_series WHERE study_id='study.pink_2002' AND series_name LIKE 'Hue & Modifier%'"
            ).fetchone()[0]
            self.assertEqual(pink_mods, 972)

            # Yellow 2005 spectroscopic groups sum to 100.0%
            yellow_spec_pct = con.execute(
                "SELECT ROUND(SUM(percent_value), 1) FROM study_series WHERE study_id='study.yellow_2005' AND series_name LIKE 'Spectroscopic%'"
            ).fetchone()[0]
            self.assertEqual(yellow_spec_pct, 100.0)

            # Chameleon 2005 total = 39 (31 Classic + 8 Reverse)
            chameleon_total = con.execute(
                "SELECT SUM(count_value) FROM study_series WHERE study_id='study.chameleon_2005'"
            ).fetchone()[0]
            self.assertEqual(chameleon_total, 39)

    def test_diamonds_fts_and_rich_tables(self) -> None:
        with contextlib.closing(sqlite3.connect(self.diamonds_path)) as con:
            self.assertGreaterEqual(con.execute("SELECT COUNT(*) FROM color_causes").fetchone()[0], 13)
            self.assertEqual(con.execute("SELECT COUNT(*) FROM diamond_types").fetchone()[0], 6)
            self.assertGreaterEqual(con.execute("SELECT COUNT(*) FROM treatments_screening").fetchone()[0], 7)
            self.assertGreaterEqual(con.execute("SELECT COUNT(*) FROM notable_diamonds").fetchone()[0], 22)
            self.assertGreaterEqual(con.execute("SELECT COUNT(*) FROM studies").fetchone()[0], 6)
            hits = con.execute("SELECT ref_id FROM search WHERE search MATCH 'Winston'").fetchall()
            self.assertTrue(any("winston" in h[0] for h in hits))
            gw_hits = con.execute("SELECT ref_id FROM search WHERE search MATCH 'slpP'").fetchall()
            self.assertTrue(len(gw_hits) >= 1)

    def test_pearls_integrity_19_hues_and_7_value_factors(self) -> None:
        with contextlib.closing(sqlite3.connect(self.pearls_path)) as con:
            self.assertEqual(con.execute("PRAGMA integrity_check").fetchone()[0], "ok")
            self.assertEqual(con.execute("PRAGMA foreign_key_check").fetchall(), [])
            hues = con.execute("SELECT COUNT(*) FROM pearl_hues WHERE is_neutral=0 AND is_near_neutral=0").fetchone()[0]
            neutrals = con.execute("SELECT COUNT(*) FROM pearl_hues WHERE is_neutral=1").fetchone()[0]
            near = con.execute("SELECT COUNT(*) FROM pearl_hues WHERE is_near_neutral=1").fetchone()[0]
            self.assertEqual(hues, 19)
            self.assertEqual(neutrals, 3)
            self.assertEqual(near, 3)
            factors = con.execute("SELECT COUNT(DISTINCT factor_name) FROM value_factors").fetchone()[0]
            self.assertEqual(factors, 7)
            species = con.execute("SELECT COUNT(*) FROM mollusk_species").fetchone()[0]
            self.assertGreaterEqual(species, 15)
            shapes = con.execute("SELECT COUNT(*) FROM pearl_shapes").fetchone()[0]
            official_shapes = con.execute("SELECT COUNT(*) FROM pearl_shapes WHERE is_official_gia=1").fetchone()[0]
            self.assertEqual(official_shapes, 7)
            self.assertGreaterEqual(shapes, 13)
            overtones = con.execute("SELECT COUNT(*) FROM pearl_overtones").fetchone()[0]
            self.assertGreaterEqual(overtones, 9)
            terms = con.execute("SELECT COUNT(*) FROM pearl_terminology").fetchone()[0]
            self.assertGreaterEqual(terms, 14)
            studies = con.execute("SELECT COUNT(*) FROM pearl_studies").fetchone()[0]
            self.assertGreaterEqual(studies, 2)
            hits = con.execute("SELECT ref_id FROM search WHERE search MATCH 'momme'").fetchall()
            self.assertTrue(len(hits) >= 1)
            cibjo_hits = con.execute("SELECT ref_id FROM search WHERE search MATCH 'CIBJO'").fetchall()
            self.assertTrue(len(cibjo_hits) >= 1)


if __name__ == "__main__":
    unittest.main()
