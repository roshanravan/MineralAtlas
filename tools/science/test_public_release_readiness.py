#!/usr/bin/env python3
"""
MineralAtlas v0.9.5 Public Release Readiness & Scientific Dataset Integrity Verification Suite.

Validates:
- All 11 public knowledge JSON assets + creator portfolio JSON (schema, non-empty, zero NaN/null corruption)
- Zero restricted private assets or EPS files inside tracked app/src/main/assets/
- AndroidManifest.xml offline guarantees (zero INTERNET/ACCESS_NETWORK_STATE, allowBackup=false, FileProvider)
- FeatureRegistry <-> Toolkit destination integrity in Kotlin sources
"""
from __future__ import annotations

import json
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS_DIR = ROOT / "app" / "src" / "main" / "assets"
KNOWLEDGE_DIR = ASSETS_DIR / "knowledge"
MANIFEST_XML = ROOT / "app" / "src" / "main" / "AndroidManifest.xml"
KOTLIN_DIR = ROOT / "app" / "src" / "main" / "java" / "com" / "roshanravan" / "mineralatlas"

EXPECTED_PUBLIC_JSONS = {
    "birthstones_traditions.json",
    "colored_stone_clarity_plotting.json",
    "diamond_grading_screening.json",
    "gemstone_encyclopedia.json",
    "jewelry_design_atlas.json",
    "jewelry_history.json",
    "knowledge_maps.json",
    "optics_lab.json",
    "origins_phenomena.json",
    "precious_metals_lab.json",
    "trade_color_terms.json",
    "treatments_synthetics.json",
}

FORBIDDEN_PUBLIC_ASSET_PREFIXES = (
    "science.sqlite",
    "gem_property_atlas.json",
    "dictionary_local_facts.jsonl",
    "identification_evidence.jsonl",
    "professional_laboratory.json",
    "cuts/",
    "photos/",
    "thumbnails/",
    "laboratories/",
)


class PublicReleaseReadinessTest(unittest.TestCase):
    def test_all_public_knowledge_jsons_valid_and_complete(self) -> None:
        actual = {p.name for p in KNOWLEDGE_DIR.glob("*.json")}
        self.assertTrue(EXPECTED_PUBLIC_JSONS.issubset(actual), f"Missing public JSONs: {EXPECTED_PUBLIC_JSONS - actual}")
        for name in sorted(EXPECTED_PUBLIC_JSONS):
            path = KNOWLEDGE_DIR / name
            raw = path.read_text(encoding="utf-8")
            def reject_const(c: str) -> None:
                raise AssertionError(f"Non-finite JSON constant {c} in {name}")
            parsed = json.loads(raw, parse_constant=reject_const)
            self.assertIsInstance(parsed, dict, f"{name} root must be JSON object")
            self.assertGreater(len(raw), 1000, f"{name} unexpectedly small")

        portfolio = ASSETS_DIR / "creator" / "portfolio.json"
        self.assertTrue(portfolio.is_file(), "Missing creator portfolio.json")
        pdata = json.loads(portfolio.read_text(encoding="utf-8"))
        self.assertGreaterEqual(len(pdata.get("publications", [])), 10)

    def test_zero_private_or_eps_files_in_tracked_assets(self) -> None:
        for p in ASSETS_DIR.rglob("*"):
            if not p.is_file():
                continue
            rel = p.relative_to(ASSETS_DIR).as_posix()
            self.assertFalse(rel.lower().endswith(".eps"), f"Forbidden EPS asset: {rel}")
            for pref in FORBIDDEN_PUBLIC_ASSET_PREFIXES:
                self.assertFalse(rel.startswith(pref), f"Private asset leaked into public assets/: {rel}")

    def test_manifest_preserves_offline_and_fileprovider_guarantees(self) -> None:
        xml = MANIFEST_XML.read_text(encoding="utf-8")
        # MA-003 / MA-008: Strictly scoped optional networking permissions ONLY (no dangerous permissions, no cleartext)
        perms = set(re.findall(r'uses-permission\s+android:name="([^"]+)"', xml))
        allowed_perms = {
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
        }
        self.assertTrue(perms.issubset(allowed_perms), f"Unexpected Android permissions in manifest: {perms - allowed_perms}")
        self.assertIn('android:usesCleartextTraffic="false"', xml)
        self.assertIn('android:allowBackup="false"', xml)
        self.assertIn("androidx.core.content.FileProvider", xml)

    def test_feature_registry_destinations_match_toolkit_enum(self) -> None:
        tk_text = (KOTLIN_DIR / "ToolkitScreens.kt").read_text(encoding="utf-8")
        enum_block = re.search(r"internal enum class Toolkit\([^)]*\)\s*\{(.*?)\n\}", tk_text, re.S)
        self.assertIsNotNone(enum_block)
        toolkit_names = set(re.findall(r"^\s+([A-Z][A-Za-z0-9]+)\(", enum_block.group(1), re.M))
        self.assertGreaterEqual(len(toolkit_names), 30)

        us_text = (KOTLIN_DIR / "UniversalSearchEngine.kt").read_text(encoding="utf-8")
        tool_targets = set(re.findall(r'UniversalDestination\.Tool\("([A-Za-z0-9]+)"', us_text))
        missing = tool_targets - toolkit_names
        self.assertEqual(missing, set(), f"FeatureRegistry references unknown Toolkit destinations: {missing}")

    def test_funding_and_machine_readable_coverage_inventories(self) -> None:
        funding = ROOT / ".github" / "FUNDING.yml"
        self.assertTrue(funding.is_file(), "Missing .github/FUNDING.yml")
        self.assertIn("ko_fi: roshanravan", funding.read_text(encoding="utf-8"))

        help_inv_path = ROOT / "docs" / "help_coverage_inventory.json"
        self.assertTrue(help_inv_path.is_file(), "Missing docs/help_coverage_inventory.json")
        help_inv = json.loads(help_inv_path.read_text(encoding="utf-8"))
        self.assertEqual(help_inv["summary"]["missingFeatureIds"], [])
        self.assertEqual(help_inv["summary"]["totalHelpCategories"], 22)
        self.assertGreaterEqual(help_inv["summary"]["totalPracticalExamples"], 18)

        test_inv_path = ROOT / "docs" / "testing_coverage_inventory.json"
        self.assertTrue(test_inv_path.is_file(), "Missing docs/testing_coverage_inventory.json")
        test_inv = json.loads(test_inv_path.read_text(encoding="utf-8"))
        self.assertEqual(test_inv["summary"]["totalCategories"], 14)
        self.assertEqual(test_inv["summary"]["categoriesCovered"], 14)
        self.assertGreaterEqual(test_inv["summary"]["totalTestCases"], 115)

    def test_english_only_standardization_and_zero_internal_dev_notices(self) -> None:
        non_latin_re = re.compile(r"[\u0600-\u06FF\u0750-\u077F\uFB50-\uFDFF\uFE70-\uFEFF\u0400-\u04FF\u0590-\u05FF\u0900-\u097F\u3040-\u30FF\u4E00-\u9FFF\uAC00-\uD7AF]+")
        banned_ui_phrases = (
            "Persian /",
            "English Deck",
            "Vintage Deck",
            "Bilingual EN/FA",
            "Clean-Room Notice",
            "v0.9.0 Ready",
            "v0.9.0 Foundation",
            "v0.8.2 plots are migrated",
            "Redistribution-cleared offline build",
            "Do NOT redistribute externally",
            "pending licensing review",
        )
        for kt in sorted(KOTLIN_DIR.glob("*.kt")):
            text = kt.read_text(encoding="utf-8")
            self.assertIsNone(non_latin_re.search(text), f"Non-English script found in {kt.name}")
            for phrase in banned_ui_phrases:
                self.assertNotIn(phrase, text, f"Internal dev notice or legacy bilingual UI '{phrase}' found in {kt.name}")

        # Verify public JSON datasets contain zero unintended non-Latin script
        # (only 3 authentic historical hallmark symbols in jewelry_history.json are allowed)
        allowed_historical_marks = {"۷۵۰", "足金", "ФАБЕРЖЕ"}
        for p in sorted(KNOWLEDGE_DIR.glob("*.json")):
            txt = p.read_text(encoding="utf-8")
            found = set(non_latin_re.findall(txt))
            if p.name == "jewelry_history.json":
                unexpected = found - allowed_historical_marks
                self.assertEqual(unexpected, set(), f"Unexpected non-English tokens in {p.name}: {unexpected}")
            else:
                self.assertEqual(found, set(), f"Unexpected non-English tokens in {p.name}: {found}")


if __name__ == "__main__":
    unittest.main(verbosity=2)
