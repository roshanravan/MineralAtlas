#!/usr/bin/env python3
"""
Validates Diamond Shapes & Cuts plotting template compatibility, exact 1-to-1 Crown/Pavilion
pair matching, exclusions, and all 12 Interactive Knowledge Maps structural integrity (v0.8.5).
Compatible with both `python tools/science/test_cut_plotting_templates.py` and
`python -m unittest discover -s tools/science -v`.
"""
from __future__ import annotations

import json
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
PRIVATE_MANIFEST = ROOT / ".local" / "private-v02" / "cuts" / "manifest.json"
KNOWLEDGE_MAPS_JSON = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "knowledge_maps.json"

SIDE_PROFILE_RE = re.compile(r"(profile|side[_-]?view|persp|3d|cross[_-]?section)", re.IGNORECASE)


def pair_match_key(cut: dict) -> str | None:
    raw = (cut.get("originalFilename") or "").replace("\\", "/").strip()
    if raw:
        parts = [p for p in raw.split("/") if p]
        if not parts:
            return None
        fname = parts[-1]
        dir_norm = "/".join(
            "_view_" if seg.lower() in {"crown", "pavilion", "pavillion"} else seg.lower()
            for seg in parts[:-1]
        )
        stem = fname.rsplit(".", 1)[0].lower()
        stem = re.sub(r"(crn|crown|pav|pavilion)$", "", stem)
        stem = re.sub(r"[_-]+$", "", stem)
        if len(stem) < 2:
            return None
        return f"{cut.get('family')}|{(cut.get('group') or '').lower()}|{dir_norm}|{stem}"
    return None


class CutPlottingAndKnowledgeMapsTest(unittest.TestCase):
    def test_knowledge_maps_structural_integrity(self) -> None:
        self.assertTrue(KNOWLEDGE_MAPS_JSON.is_file(), f"Missing {KNOWLEDGE_MAPS_JSON}")
        data = json.loads(KNOWLEDGE_MAPS_JSON.read_text(encoding="utf-8"))
        maps = data.get("maps", [])
        self.assertEqual(len(maps), 12)
        total_nodes = 0
        for m in maps:
            nodes = m.get("nodes", [])
            self.assertGreaterEqual(len(nodes), 5, f"Map {m.get('id')} has too few nodes")
            ids = {n["id"] for n in nodes}
            self.assertEqual(len(ids), len(nodes), f"Duplicate node IDs in {m.get('id')}")
            roots = [n for n in nodes if not n.get("parentId")]
            self.assertGreaterEqual(len(roots), 1, f"No root node in {m.get('id')}")
            for n in nodes:
                self.assertTrue((n.get("label") or "").strip(), f"Empty label in {m.get('id')}:{n.get('id')}")
            total_nodes += len(nodes)
        self.assertEqual(total_nodes, 748)

    def test_private_cut_manifest_plotting_compatibility(self) -> None:
        if not PRIVATE_MANIFEST.is_file():
            return  # Private manifest is intentionally absent in public / CI checkouts

        data = json.loads(PRIVATE_MANIFEST.read_text(encoding="utf-8"))
        cuts = data.get("cuts", [])
        classic_cuts = [c for c in cuts if c.get("collection") == "classic"]
        tech_cuts = [c for c in cuts if c.get("collection") != "classic"]

        # v1.7.2: 50 restored Classic Pinkish Illustrations (49 side profiles) + 2,297 preserved WMF drawings = 2,347
        self.assertEqual(len(cuts), 2347)
        self.assertEqual(len(classic_cuts), 50)
        self.assertEqual(sum(1 for c in classic_cuts if c.get("hasSideProfile")), 49)
        self.assertEqual(len(tech_cuts), 2297)

        cuts_dir = PRIVATE_MANIFEST.parent
        for c in classic_cuts:
            self.assertFalse(c.get("hasVector"), f"Classic illustration {c['id']} should use raster path")
            self.assertGreaterEqual(len(c["illustrations"]), 1)
            for ill in c["illustrations"]:
                self.assertTrue((cuts_dir / ill["file"]).is_file(), f"Missing {ill['file']}")
                self.assertTrue((cuts_dir / ill["thumbnail"]).is_file(), f"Missing {ill['thumbnail']}")

        crown_count = 0
        pav_count = 0
        comb_count = 0
        excl_side = 0
        excl_unk = 0
        crown_buckets: dict[str, list[dict]] = {}
        pav_buckets: dict[str, list[dict]] = {}

        for c in tech_cuts:
            view = c["illustrations"][0]["view"]
            name_check = f"{c.get('originalFilename') or ''} {c.get('displayName') or ''} {c.get('name') or ''}"
            self.assertTrue(c.get("hasVector"), f"Cut {c['id']} missing vector geometry")
            if view == "Side" or SIDE_PROFILE_RE.search(name_check):
                excl_side += 1
                continue
            if view == "Unknown":
                excl_unk += 1
                continue
            if view == "Crown":
                crown_count += 1
                k = pair_match_key(c)
                if k:
                    crown_buckets.setdefault(k, []).append(c)
            elif view == "Pavilion":
                pav_count += 1
                k = pair_match_key(c)
                if k:
                    pav_buckets.setdefault(k, []).append(c)
            elif view == "Combined":
                comb_count += 1

        compatible = crown_count + pav_count + comb_count
        excluded = excl_side + excl_unk
        pairs = 0
        for k, crows in crown_buckets.items():
            pavs = pav_buckets.get(k)
            if pavs and len(crows) == 1 and len(pavs) == 1:
                if crows[0]["family"] == pavs[0]["family"] and crows[0]["group"] == pavs[0]["group"]:
                    pairs += 1

        self.assertEqual(compatible, 2270)
        self.assertEqual(crown_count, 630)
        self.assertEqual(pav_count, 512)
        self.assertEqual(comb_count, 1128)
        self.assertEqual(excluded, 27)
        self.assertEqual(excl_side, 3)
        self.assertEqual(excl_unk, 24)
        self.assertEqual(pairs, 392)


if __name__ == "__main__":
    unittest.main(verbosity=2)
