#!/usr/bin/env python3
"""
Deterministic builder for MineralAtlas v0.7.4 Interactive Knowledge Map Explorer.

Parses ALL 12 verified Mermaid diagrams (11 mindmap trees + 1 gantt timeline)
directly from Farshid Roshanravan's read-only GitHub repositories snapshot into:
  - Redistribution-cleared public JSON: `app/src/main/assets/knowledge/knowledge_maps.json`
  - Private enriched SQLite: `.local/private-v02/laboratories/knowledge_maps.sqlite`

Preserves hierarchy, branches, original terminology, section summaries, authorship,
GitHub repository attribution, and canonical cross-links into MineralAtlas modules.
"""

from __future__ import annotations

import argparse
import datetime
import json
import pathlib
import re
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from build_expansion_databases import build_knowledge_maps_db, parse_mermaid_diagram  # noqa: E402


CATEGORY_MAP = {
    "jewelry-history-timeline": "Jewelry History",
    "Gemstone-Color-Terms": "Trade Color Terminology",
    "Power-of-Provenance-Story-Origin-Paperwork-That-Move-Prices": "Provenance & Valuation",
    "Dealer-s-Guide-to-Emerald-Fillers-2025": "Gemstone Treatments",
    "Emerald-Enigma-The-Straightforward-Buyer-s-Guide": "Gemological Guides",
    "Sapphire-Field-Manual-Color-Cut-Treatment-Truth": "Gemological Guides",
    "The-Ruby-Buyer-s-Field-Guide": "Gemological Guides",
    "Lab-Grown-Diamond-Strategies-2025": "Diamond Screening & Industry",
    "diamond-dilemma": "Diamond Screening & Industry",
    "diamond-grading-shift": "Diamond Grading & Standards",
    "Smartphone-Gem-Photo-Manual-2025": "Examination & Photography",
    "jewelry-client-psychology-and-dealer-strategy": "Trade & Consultation",
}


def extract_readme_summary(readme: str) -> str:
    # Grab first clean non-heading paragraph
    for para in re.split(r"\r?\n\r?\n", readme):
        p = re.sub(r"<[^>]+>", "", para).strip()
        if not p or p.startswith(("#", "---", "-", "*", "|", "```")):
            continue
        return re.sub(r"\s+", " ", p)[:280]
    return "Original structured knowledge map authored by Farshid Roshanravan."


def build_knowledge_maps_assets(
    github_snapshot: pathlib.Path,
    public_json_out: pathlib.Path,
    private_sqlite_out: pathlib.Path | None = None,
) -> dict:
    github_docs = json.loads(github_snapshot.read_text(encoding="utf-8"))
    maps_out = []
    total_nodes = 0
    total_linked = 0

    for repo_name, rec in sorted(github_docs.items()):
        readme = rec.get("files", {}).get("README.md", "")
        parsed = parse_mermaid_diagram(readme)
        if not parsed:
            continue
        diagram_type, nodes = parsed
        if not nodes:
            continue
        h1 = re.search(r"^#\s+(.+)$", readme, flags=re.M)
        title = h1.group(1).strip() if h1 else repo_name
        slug = re.sub(r"[^a-z0-9]+", "_", repo_name.lower()).strip("_")
        map_id = f"kmap_{slug}"
        max_depth = max(n["depth"] for n in nodes) + 1
        lic = (
            "CC BY-NC 4.0 (owner-authored; verify license alignment prior to Apache-2.0 public release)"
            if "CC BY-NC 4.0" in readme
            else (rec.get("license") or "Original educational work by Farshid Roshanravan (owner-authorized for MineralAtlas)")
        )

        # Normalize node dicts for Kotlin engine
        json_nodes = []
        for n in nodes:
            json_nodes.append({
                "id": f"{map_id}_n{n['local_idx']}",
                "parentId": f"{map_id}_n{n['parent_idx']}" if n["parent_idx"] is not None else None,
                "depth": n["depth"],
                "order": n["sibling_order"],
                "label": n["label"],
                "shape": n["node_shape"],
                "dateRange": n["date_range_label"],
                "linkType": n["canonical_link_type"],
                "linkId": n["canonical_link_id"],
            })
            total_nodes += 1
            if n["canonical_link_type"]:
                total_linked += 1

        maps_out.append({
            "id": map_id,
            "slug": slug,
            "title": title,
            "author": "Farshid Roshanravan",
            "repo": repo_name,
            "url": rec.get("url", f"https://github.com/roshanravan/{repo_name}"),
            "diagramType": diagram_type,
            "category": CATEGORY_MAP.get(repo_name, "Gemology & Jewelry"),
            "summary": extract_readme_summary(readme),
            "licenseNote": lic,
            "nodeCount": len(json_nodes),
            "maxDepth": max_depth,
            "nodes": json_nodes,
        })

    payload = {
        "schema": 1,
        "author": "Farshid Roshanravan",
        "generatedUtc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
        "maps": maps_out,
    }
    public_json_out.parent.mkdir(parents=True, exist_ok=True)
    public_json_out.write_text(json.dumps(payload, indent=2, ensure_ascii=False), encoding="utf-8")

    sqlite_stats = None
    if private_sqlite_out is not None:
        sqlite_stats = build_knowledge_maps_db(private_sqlite_out, github_docs)

    return {
        "maps": len(maps_out),
        "nodes": total_nodes,
        "canonical_linked_nodes": total_linked,
        "public_json_bytes": public_json_out.stat().st_size,
        "private_sqlite": sqlite_stats,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Build MineralAtlas v0.7.4 Knowledge Map Explorer assets.")
    parser.add_argument(
        "--github-snapshot",
        type=pathlib.Path,
        default=pathlib.Path(".local/scientific-resources/owner-github-snapshot/github_full_docs.json"),
    )
    parser.add_argument(
        "--public-json",
        type=pathlib.Path,
        default=pathlib.Path("app/src/main/assets/knowledge/knowledge_maps.json"),
    )
    parser.add_argument(
        "--private-sqlite",
        type=pathlib.Path,
        default=pathlib.Path(".local/private-v02/laboratories/knowledge_maps.sqlite"),
    )
    args = parser.parse_args()
    print(json.dumps(build_knowledge_maps_assets(args.github_snapshot, args.public_json, args.private_sqlite), indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
