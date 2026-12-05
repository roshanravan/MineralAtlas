from contextlib import closing
import json
import sqlite3
from pathlib import Path
import tempfile
from types import SimpleNamespace
import unittest

from verify_dictionary_coverage import key, report, variants


class DictionaryCoverageTest(unittest.TestCase):
    def test_unicode_and_compound_normalization(self):
        self.assertEqual(key("  BÉRYL  —  Blue "), "beryl blue")

    def test_incidental_hit_does_not_count_and_homonym_can_rank_tied(self):
        def term(identity, title):
            info = dict(definition="A complete definition for this probe.", profiles=[], related=[],
                        citations=[{"author": "Fixture"}], pages=[])
            return dict(id=identity, title=title, category="Mineralogy", status="Current", info=info)

        terms = dict(copper=term("copper", "Copper"), native=term("native", "Copper"),
                     incidental=term("incidental", "Calcite"))

        def row(spelling, expected):
            return dict(source="test", source_id=expected, spelling=spelling, normalized=key(spelling),
                        page="", classification="entry", expected_id=expected, issue="")

        requests = [row("Copper", "native"), row("Calcite", "incidental")]
        answers = [dict(hits=[dict(id="copper"), dict(id="native")], total=2),
                   dict(hits=[dict(id="copper", match="Definition or property match")], total=1)]
        with tempfile.TemporaryDirectory() as temp:
            output = Path(temp)
            with closing(sqlite3.connect(output / "production.sqlite")) as store:
                store.execute("CREATE TABLE profile (id TEXT, name TEXT)")
            summary, rows = report(SimpleNamespace(output=output), terms, requests, [], answers)
            self.assertEqual(summary["verified_keywords"], 1)
            self.assertEqual(rows[1]["status"], "Incorrect search result")
            self.assertEqual(json.loads((output / "dictionary_coverage_summary.json").read_text())["coverage_percent"], 50)

    def test_variants_include_case_compounds_and_filters(self):
        term = dict(id="trace element", title="Trace element", category="Chemistry", status="Current")
        rows = {item["mode"]: item for item in variants(term)}
        self.assertEqual(rows["hyphenated"]["query"], "trace-element")
        self.assertEqual(rows["combined filters"]["letter"], "T")
        self.assertEqual(rows["case-insensitive"]["query"], "TRACE ELEMENT")
