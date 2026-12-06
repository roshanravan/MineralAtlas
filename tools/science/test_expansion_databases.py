import json
import pathlib
import sqlite3
import tempfile
import unittest

from build_expansion_databases import (
    build_all,
    parse_mermaid_diagram,
)


SYNTHETIC_GITHUB_SNAPSHOT = {
    "jewelry-history-timeline": {
        "url": "https://github.com/roshanravan/jewelry-history-timeline",
        "license": None,
        "files": {
            "README.md": """# The Enduring Allure: A Master Timeline of Jewelry Through the Ages

## Victorian Era (1837 – 1901)
<details><summary>Early / Romantic (1837 – c. 1860)</summary>
- Gold filigree, serpent motifs, mourning hairwork and Old Mine Cut diamonds.
</details>

## Modern Eras (1918 – Present)
<details><summary>Art Deco (1920 – 1939)</summary>
- Platinum, geometric step-cut diamonds, onyx and calibré-cut rubies.
</details>

## Parallel Global Traditions
<details><summary>Persia / Iran</summary>
- Achaemenid polychrome inlay, Qajar enamel and turquoise settings.
</details>

## Mind Map
```mermaid
mindmap
  root((Jewelry Eras & Traditions))
    Western Timeline
      Victorian Romantic
        Old Mine Cut
      Art Deco
    Parallel Global Traditions
      Persia / Iran
"""
        },
    },
    "diamond-grading-shift": {
        "url": "https://github.com/roshanravan/diamond-grading-shift",
        "license": None,
        "files": {
            "README.md": """# Diamond Grading Shift
```mermaid
gantt
    dateFormat YYYY
    title Diamond Grading Timeline (2005–2025)
    section GIA
    Full 4Cs online grading :done, 2020, 2024
    Premium/Standard system :crit, 2025, 2025
"""
        },
    },
}


class ExpansionDatabasesTest(unittest.TestCase):
    def test_mermaid_parser_handles_eof_closed_mindmap_and_gantt(self):
        mm = parse_mermaid_diagram(SYNTHETIC_GITHUB_SNAPSHOT["jewelry-history-timeline"]["files"]["README.md"])
        self.assertIsNotNone(mm)
        dtype, nodes = mm
        self.assertEqual(dtype, "mindmap")
        self.assertEqual(len(nodes), 7)
        self.assertTrue(any(n["canonical_link_type"] == "CutLibrary" for n in nodes))

        gt = parse_mermaid_diagram(SYNTHETIC_GITHUB_SNAPSHOT["diamond-grading-shift"]["files"]["README.md"])
        self.assertIsNotNone(gt)
        self.assertEqual(gt[0], "timeline_gantt")
        self.assertEqual(len(gt[1]), 4)

    def test_build_all_synthetic_expansion_databases_pass_integrity_and_guardrails(self):
        with tempfile.TemporaryDirectory() as tmp:
            t = pathlib.Path(tmp)
            snap = t / "snapshot.json"
            snap.write_text(json.dumps(SYNTHETIC_GITHUB_SNAPSHOT), encoding="utf-8")
            out_dir = t / "built"
            summary = build_all(out_dir, snap)

            self.assertEqual(summary["knowledge_maps"]["maps"], 2)
            self.assertEqual(summary["knowledge_maps"]["nodes"], 11)
            self.assertEqual(summary["jewelry_history"]["periods"], 3)
            self.assertGreaterEqual(summary["trade_color_terms"]["terms"], 13)

            # Verify FTS4 & non-Western coverage in jewelry_history.sqlite
            conn = sqlite3.connect(str(out_dir / "jewelry_history.sqlite"))
            self.assertEqual(conn.execute("PRAGMA integrity_check").fetchone()[0], "ok")
            global_cnt = conn.execute(
                "SELECT COUNT(*) FROM periods WHERE taxonomy_type = 'global_tradition'"
            ).fetchone()[0]
            self.assertGreaterEqual(global_cnt, 1)
            conn.close()

            # Verify origin-limitation guardrail in trade_color_terms.sqlite
            tconn = sqlite3.connect(str(out_dir / "trade_color_terms.sqlite"))
            self.assertEqual(tconn.execute("PRAGMA integrity_check").fetchone()[0], "ok")
            rows = tconn.execute("SELECT id, origin_limitations FROM trade_color_terms").fetchall()
            self.assertTrue(all(len(r[1]) > 20 for r in rows))
            tconn.close()


if __name__ == "__main__":
    unittest.main()
