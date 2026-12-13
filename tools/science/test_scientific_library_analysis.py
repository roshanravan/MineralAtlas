#!/usr/bin/env python3
"""
Unit tests for tools/science/analyze_scientific_library.py verifying:
- Persistent 12-state resource_processing_status schema & lifecycle tracking
- Deduplication (exact duplicates not redundantly processed)
- Formula, topic, edition & inaccessible/corrupted detection on synthetic read-only fixtures
"""
from __future__ import annotations

import json
import sqlite3
import tempfile
import unittest
from pathlib import Path

import analyze_scientific_library as asl


class ScientificLibraryAnalysisTests(unittest.TestCase):
    def test_persistent_12_state_tracking_and_content_analysis(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            db_path = root / "index.sqlite"
            audit_json = root / "audit.json"

            # Create synthetic read-only documents (TXT, CSV, corrupt PDF)
            txt_file = root / "optics_guide.txt"
            txt_file.write_text(
                "3rd Edition Optical Mineralogy & Raman Spectroscopy.\n"
                "Refractive index and critical angle formula: sin(theta_c) = 1 / n.\n"
                "Photon energy relation: E = 1239.84 / lambda (nm) and eV = 8065.5 cm-1.\n",
                encoding="utf-8",
            )
            bad_pdf = root / "corrupted.pdf"
            bad_pdf.write_bytes(b"NOT_A_VALID_PDF_STREAM")

            con = sqlite3.connect(db_path)
            con.executescript(
                """
                CREATE TABLE documents (
                    id INTEGER PRIMARY KEY,
                    source_root TEXT,
                    original_path TEXT,
                    relative_path TEXT,
                    filename TEXT,
                    file_format TEXT,
                    resource_kind TEXT,
                    file_size INTEGER,
                    sha256 TEXT,
                    duplicate_status TEXT,
                    title TEXT,
                    relevance_score INTEGER,
                    scientific_relevance TEXT
                );
                CREATE TABLE extractions (
                    sha256 TEXT,
                    document_id INTEGER
                );
                """
            )
            con.executemany(
                "INSERT INTO documents VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                [
                    (1, "Gemology", str(txt_file), "optics_guide.txt", "optics_guide.txt", "txt", "document", txt_file.stat().st_size, "sha1", "canonical", "Optics Guide", 10, "high"),
                    (2, "Gemology", str(txt_file), "dup_optics_guide.txt", "dup_optics_guide.txt", "txt", "document", txt_file.stat().st_size, "sha1", "duplicate", "Optics Guide", 10, "high"),
                    (3, "GIA", str(bad_pdf), "corrupted.pdf", "corrupted.pdf", "pdf", "document", bad_pdf.stat().st_size, "sha3", "canonical", "Corrupt PDF", 5, "medium"),
                ],
            )
            con.commit()
            con.close()

            audit = asl.run_analysis(db_path, audit_json, batch_limit=10)
            self.assertTrue(audit_json.is_file())
            flags = audit["lifecycle_12_flag_totals"]
            # Only the 2 canonical resources are tracked (duplicate skipped)
            self.assertEqual(flags["1_discovered"], 2)
            self.assertEqual(flags["2_indexed"], 2)
            self.assertEqual(flags["5_full_content_analyzed"], 1)
            self.assertEqual(flags["6_relevant_scientific_info_extracted"], 1)
            self.assertEqual(flags["12_inaccessible_or_corrupted"], 1)

            con = sqlite3.connect(db_path)
            try:
                rows = dict(con.execute("SELECT document_id, lifecycle_state FROM resource_processing_status").fetchall())
                self.assertEqual(rows[1], "relevant_scientific_info_extracted")
                self.assertEqual(rows[3], "inaccessible_or_corrupted")
                ed = con.execute("SELECT edition_note, formulas_count FROM resource_processing_status WHERE document_id=1").fetchone()
                self.assertEqual(ed[0], "3rd Edition")
                self.assertGreaterEqual(ed[1], 1)
            finally:
                con.close()


if __name__ == "__main__":
    unittest.main(verbosity=2)
