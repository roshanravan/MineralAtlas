import copy
import json
from pathlib import Path
import sqlite3
from contextlib import closing
import tempfile
import unittest

from build_foundation import ANDROID, canonical, build, validate


def example():
    return {
        "schema": 1, "revision": "synthetic-1",
        "sources": [{"id":"source.test","issuer":"Synthetic fixture","edition":"1","locator":"Example","url":"https://example.org"}],
        "entities": [
            {"id":"mineral.test","name":"Test species","kind":"species","aliases":[]},
            {"id":"gem.test","name":"Test variety","kind":"variety","aliases":["Fixture"]},
        ],
        "relationships": [{"subject":"gem.test","kind":"variety_of","object":"mineral.test","source":"source.test"}],
        "observations": [{"id":"obs.test","entity":"gem.test","property":"Refractive index","unit":"1",
            "low":"1.6","high":"1.7","context":"Synthetic specimen","source":"source.test",
            "status":"reviewed","distribution":"public_fact"}],
    }


class FoundationTest(unittest.TestCase):
    def test_reproducible_database_and_foreign_keys(self):
        data = validate(example())
        with tempfile.TemporaryDirectory() as tmp:
            a, b = (Path(tmp) / name for name in ("one.sqlite","two.sqlite"))
            build(a,data)
            build(b,data)
            self.assertEqual(a.read_bytes(),b.read_bytes())
            with closing(sqlite3.connect(a)) as con:
                self.assertEqual(con.execute("SELECT entity,low,high FROM observation").fetchall(),[("gem.test","1.6","1.7")])
                self.assertEqual(con.execute("PRAGMA foreign_key_check").fetchall(),[])

    def test_reject_unreviewed_restricted_dangling_and_inverted_rows(self):
        for key, value in (("status","draft"),("distribution","restricted"),("source","source.other"),("low","1.9")):
            data = example()
            data["observations"][0][key] = value
            with self.subTest(key=key), self.assertRaises(ValueError):
                validate(data)

    def test_reject_duplicate_ids_and_invalid_relationships(self):
        data = example()
        data["entities"].append(copy.deepcopy(data["entities"][0]))
        with self.assertRaises(ValueError):
            validate(data)
        data = example()
        data["relationships"][0]["object"] = "gem.test"
        with self.assertRaises(ValueError):
            validate(data)

    def test_spectral_properties_reject_bad_wavelengths_and_units(self):
        data = example()
        row = data["observations"][0]
        row.update(property="UV–Vis absorption band", unit="nm", low="405", high="410")
        self.assertIs(data, validate(data))
        row["high"] = "3000"
        with self.assertRaises(ValueError):
            validate(data)
        row.update(high="410",property="Specific gravity")
        with self.assertRaises(ValueError):
            validate(data)

    def test_bundled_projection_is_valid_and_canonical(self):
        text = ANDROID.read_text(encoding="utf8")
        self.assertEqual(text.encode("utf8"), canonical(validate(json.loads(text))))
