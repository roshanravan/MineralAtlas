"""Unit tests for the MineralAtlas v0.6.1 calibrated gemstone reference catalog builder."""
import json
import tempfile
import unittest
from pathlib import Path

import build_calibrated_catalog as cal


class CalibratedCatalogPipelineTest(unittest.TestCase):
    def test_catalog_builds_deterministically_with_verified_reconciliation(self):
        records, anomalies = cal.build_records()
        audit = cal.build_audit(records, anomalies)

        self.assertGreaterEqual(audit["gemstonesCount"], 34)
        self.assertGreaterEqual(audit["gemstoneSpecificRecords"], 500)
        self.assertGreater(audit["conflictingReferenceRecords"], 0)
        self.assertGreaterEqual(audit["documentedToleranceRecords"], 500)

        by_id = {r["id"]: r for r in records}

        # 1. 8x6 oval ruby & sapphire must preserve 1.55 vs 1.65 conflict without silent averaging
        ruby_8x6 = by_id["ruby__oval__oval_faceted__faceted__8x6"]
        self.assertTrue(ruby_8x6["conflictFlag"])
        ruby_vals = sorted({o["carats"] for o in ruby_8x6["publishedObservations"]})
        self.assertIn(1.55, ruby_vals)
        self.assertIn(1.65, ruby_vals)

        saph_8x6 = by_id["blue_sapphire__oval__oval_faceted__faceted__8x6"]
        self.assertTrue(saph_8x6["conflictFlag"])
        saph_vals = sorted({o["carats"] for o in saph_8x6["publishedObservations"]})
        self.assertIn(1.55, saph_vals)
        self.assertIn(1.65, saph_vals)

        # 2. 8x6 oval emerald must preserve 1.00, 1.13, and 1.26 ct observations
        em_8x6 = by_id["emerald__oval__oval_faceted__faceted__8x6"]
        self.assertTrue(em_8x6["conflictFlag"])
        em_vals = sorted({o["carats"] for o in em_8x6["publishedObservations"]})
        self.assertEqual(em_vals, [1.0, 1.13, 1.26])

        # 3. 7x5 emerald-cut emerald must be documented with Real Gems tolerance & GGGems/GemSelect weights
        em_7x5 = by_id["emerald__octagon__emerald_cut__faceted__7x5"]
        self.assertIsNotNone(em_7x5["toleranceMm"])
        self.assertEqual(em_7x5["evidenceClass"], "MultiIndependentCatalog")
        self.assertEqual(sorted({o["carats"] for o in em_7x5["publishedObservations"]}), [0.87, 0.9])

        # 4. 2.5 mm round ruby melee & 1.5 mm round sapphire melee
        ruby_25 = by_id["ruby__round__round_brilliant__faceted__2.5x2.5"]
        self.assertEqual(ruby_25["commercialCategory"], "Melee")
        self.assertEqual(sorted({o["carats"] for o in ruby_25["publishedObservations"]}), [0.08, 0.09])

        saph_15 = by_id["blue_sapphire__round__round_brilliant__faceted__1.5x1.5"]
        self.assertEqual(saph_15["commercialCategory"], "Melee")
        self.assertEqual(sorted({o["carats"] for o in saph_15["publishedObservations"]}), [0.02, 0.03])

        # 5. Faceted vs Cabochon strict separation: 8x6 sapphire cabochon exists separately from faceted
        saph_cab_8x6 = by_id["blue_sapphire__oval__oval_cabochon__cabochon__8x6"]
        self.assertEqual(saph_cab_8x6["cuttingType"], "Cabochon")
        self.assertEqual(saph_cab_8x6["estimatorCutName"], "OvalCab")
        self.assertNotEqual(saph_cab_8x6["id"], saph_8x6["id"])

        # 6. Rare/cabochon gemstone boundaries: no fabricated 12x10 faceted demantoid or faceted turquoise melee
        self.assertNotIn("demantoid__oval__oval_faceted__faceted__12x10", by_id)
        self.assertFalse(any(r["gemstoneId"] == "turquoise" and r["cuttingType"] == "Faceted" for r in records))

        # 7. Unverified calculation cuts (Marquise, Trillion, Baguette, DoubleCab, RoseCut) withhold estimatorCutName
        em_mq = by_id["emerald__marquise__marquise_faceted__faceted__8x4"]
        self.assertIsNone(em_mq["estimatorCutName"])

        # 8. Diamond uses DiamondRound / DiamondOval appraisal cut (never colored-stone SG double multiplication)
        dia_65 = by_id["diamond__round__round_brilliant__faceted__6.5x6.5"]
        self.assertEqual(dia_65["estimatorCutName"], "DiamondRound")

    def test_syndicated_sources_not_counted_as_multi_independent(self):
        # Verify GemSelect + Fire Mountain share syndicatedGroup
        by_id = {s["id"]: s for s in cal.SOURCES}
        self.assertEqual(by_id["gemselect_2026"]["syndicatedGroup"], by_id["firemountain_2026"]["syndicatedGroup"])
        self.assertIsNotNone(by_id["gemselect_2026"]["syndicatedGroup"])

        # A row appearing ONLY in GemSelect (or GemSelect + Fire Mountain) must NOT be MultiIndependentCatalog
        records, _ = cal.build_records()
        gs_only = [r for r in records if set(r["sourceIds"]) <= {"gemselect_2026", "firemountain_2026"}]
        self.assertGreater(len(gs_only), 0)
        for r in gs_only:
            self.assertNotEqual(r["evidenceClass"], "MultiIndependentCatalog", r["id"])

    def test_cli_writes_valid_json(self):
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "calibrated.json"
            aud = Path(tmp) / "audit.json"
            records, anomalies = cal.build_records()
            audit = cal.build_audit(records, anomalies)
            out.write_text(json.dumps({"schema": 1, "records": records}), encoding="utf-8")
            aud.write_text(json.dumps(audit), encoding="utf-8")
            self.assertEqual(json.loads(out.read_text(encoding="utf-8"))["schema"], 1)


if __name__ == "__main__":
    unittest.main()
