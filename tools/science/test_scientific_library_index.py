"""Unit tests for the Permanent Scientific Resource Library Indexer."""

from __future__ import annotations

import contextlib
import pathlib
import sqlite3
import tempfile
import unittest

import index_scientific_library as indexer


class ScientificLibraryIndexTests(unittest.TestCase):
    def setUp(self) -> None:
        self._tmp = tempfile.TemporaryDirectory()
        self.root = pathlib.Path(self._tmp.name)
        self.gia_dir = self.root / "GIA" / "Pearls"
        self.gem_dir = self.root / "Gemology" / "Rare Fancy Colored Diamonds"
        self.gia_dir.mkdir(parents=True)
        self.gem_dir.mkdir(parents=True)

        # Synthetic test documents (no copyrighted content)
        self.doc_a = self.gem_dir / "G&G in Review-Colored Diamonds.txt"
        self.doc_a.write_text("Fancy color diamonds Type IIb blue chameleon 2006 GIA", encoding="utf-8")

        # Exact duplicate copy in second root to verify SHA-256 deduplication
        self.doc_dup = self.gia_dir / "Colored_Diamonds_Copy.txt"
        self.doc_dup.write_text("Fancy color diamonds Type IIb blue chameleon 2006 GIA", encoding="utf-8")

        self.doc_pearl = self.gia_dir / "GIA Pearls 2011 Value Factors.txt"
        self.doc_pearl.write_text("Pinctada maxima South Sea pearl luster nacre 2011", encoding="utf-8")

        self.img = self.gem_dir / "inclusion_plate.png"
        self.img.write_bytes(b"\x89PNG\r\n\x1a\nfakeimage")

        self.db_path = self.root / "out" / "scientific_library_index.sqlite"

    def tearDown(self) -> None:
        self._tmp.cleanup()

    def test_index_dedup_categories_fts_and_incremental_skip(self) -> None:
        roots = [("GIA", self.root / "GIA"), ("Gemology", self.root / "Gemology")]
        res1 = indexer.index_roots(self.db_path, roots, workers=2, include_images=True)
        self.assertEqual(res1["processed_new_or_updated"], 4)
        self.assertEqual(res1["canonical_documents"], 3)
        self.assertEqual(res1["exact_duplicates"], 1)

        # Second run with unchanged files must skip all 4 cleanly (incremental checkpointing)
        res2 = indexer.index_roots(self.db_path, roots, workers=2, include_images=True)
        self.assertEqual(res2["processed_new_or_updated"], 0)
        self.assertEqual(res2["skipped_unchanged"], 4)

        with contextlib.closing(sqlite3.connect(self.db_path)) as con:
            self.assertEqual(con.execute("PRAGMA integrity_check").fetchone()[0], "ok")
            self.assertEqual(con.execute("PRAGMA foreign_key_check").fetchall(), [])
            cat_count = con.execute("SELECT COUNT(*) FROM categories").fetchone()[0]
            self.assertEqual(cat_count, 24)

        # Multi-category & FTS queries
        fancy_hits = indexer.query_index(self.db_path, category="Fancy color diamonds", search=None, limit=10, canonical_only=True)
        self.assertTrue(len(fancy_hits) >= 1)
        pearl_hits = indexer.query_index(self.db_path, category="Pearls", search="Value", limit=10, canonical_only=True)
        self.assertEqual(len(pearl_hits), 1)

        # Incremental SHA-256 cached extraction
        ex1 = indexer.extract_document_text(self.db_path, pearl_hits[0]["id"], milestone_tag="v0.7.1")
        self.assertEqual(ex1["status"], "extracted")
        ex2 = indexer.extract_document_text(self.db_path, pearl_hits[0]["id"], milestone_tag="v0.7.1")
        self.assertEqual(ex2["status"], "cached")

        # Summary generation
        summary = indexer.generate_summary(self.db_path, self.db_path.parent)
        self.assertEqual(summary["totals"]["total_indexed_files"], 4)
        self.assertEqual(summary["totals"]["exact_duplicates"], 1)
        self.assertTrue((self.db_path.parent / "library_inventory_summary.md").exists())


if __name__ == "__main__":
    unittest.main()
