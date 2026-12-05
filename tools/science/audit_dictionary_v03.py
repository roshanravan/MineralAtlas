"""Audit private v0.3 inventory without exporting source definitions or captions."""
import argparse
from collections import Counter
import csv
import json
from pathlib import Path
import re
import sqlite3
import unicodedata


def normalized(value):
    value = unicodedata.normalize("NFKD", value.casefold())
    return " ".join(re.findall(r"[^\W_]+", "".join(c for c in value if not unicodedata.combining(c))))


def appendix_module(caption):
    groups = {
        "Scientific properties and identification": ("refractive", "hardness", "gravity", "optic", "crystal", "mineral"),
        "Gemological glossary": ("birthstone", "breastplate", "historical"),
        "Weight and dimensions": ("weight", "carat", "dimension"),
        "Deferred reference review": ("diamond", "treatment", "fluorescen", "spectr", "inclusion"),
    }
    return next((name for name, needles in groups.items() if any(word in caption.casefold() for word in needles)),
                "Editorial classification required")


def audit(root, existing, editorial):
    db = sqlite3.connect((root / "dictionary_private.sqlite").resolve().as_uri() + "?mode=ro&immutable=1", uri=True)
    with db:
        assert db.execute("PRAGMA integrity_check").fetchone() == ("ok",)
        pages = db.execute("SELECT page FROM danai_pages ORDER BY page").fetchall()
        assert pages == [(page,) for page in range(1, 1031)]
        inventory = db.execute("SELECT normalized,display_headword,danai_count,old_count,edition4_count "
                               "FROM consolidated_index ORDER BY normalized").fetchall()
        captions = db.execute("SELECT page,caption FROM appendix_index ORDER BY rowid").fetchall()
        sources = {table: db.execute(f"SELECT id,normalized,headword,page_start,page_end,LENGTH(TRIM(source_text)) FROM {table}").fetchall()
                   for table in ("entries", "edition4_candidates", "danai_entries")}
        refs = db.execute("SELECT entry_id,target_id FROM crossrefs").fetchall()
        matches = db.execute("SELECT entry_id,mineral_id FROM danai_mineral_matches").fetchall()
        indexed = db.execute("SELECT count(*) FROM danai_search WHERE danai_search MATCH 'ruby'").fetchone()[0]
    db.close()
    with (root / "consolidated_index.csv").open(encoding="utf-8-sig", newline="") as stream:
        assert [(r["normalized"], r["display_headword"], int(r["danai_count"]), int(r["old_count"]), int(r["edition4_count"]))
                for r in csv.DictReader(stream)] == inventory
    with (root / "appendix_index.csv").open(encoding="utf-8-sig", newline="") as stream:
        assert [(int(r["page"]), r["caption"]) for r in csv.DictReader(stream)] == captions
    counts = {table: Counter(row[1] for row in rows) for table, rows in sources.items()}
    ids = {table: {row[0] for row in rows} for table, rows in sources.items()}
    assert all(source in ids["entries"] and (target is None or target in ids["entries"]) for source, target in refs)
    assert all(source in ids["danai_entries"] for source, _ in matches)
    assert indexed == json.loads((root / "stats.json").read_text(encoding="utf-8"))["ruby_search"]
    assert all((modern, old, fourth) == tuple(counts[table][key] for table in
        ("danai_entries", "entries", "edition4_candidates")) for key, _, modern, old, fourth in inventory)
    suspect = Counter()
    for rows in sources.values():
        for _, key, title, start, end, length in rows:
            if not 1 <= start <= end or not length:
                suspect["invalid page span or empty definition"] += 1
            if not normalized(title):
                suspect["empty searchable headword"] += 1
            if end - start > 2 or len(title.split()) > 10:
                suspect["long title or continuation"] += 1
    seen_editorial = set()
    flags = []
    for ordinal, (key, title, modern, old, fourth) in enumerate(inventory, 1):
        clean = normalized(title)
        if not clean or re.fullmatch(r"(?:table|figure|fig)\s*\d+\b.*", clean):
            disposition = "EXCLUDE"
        elif clean in editorial:
            disposition = editorial[clean]
            seen_editorial.add(clean)
        elif clean in existing:
            disposition = "RETAIN"
        else:
            disposition = "REVIEW"
        flags.append({"index_row": ordinal, "action": disposition, "counts": [modern, old, fourth],
                      "possible_multiple_senses": max(modern, old, fourth) > 1})
    if seen_editorial != editorial.keys():
        raise ValueError("An editorial decision could not be matched to the staging index")
    occurrences = [{"occurrence": number, "page": page, "subject": caption,
                    "module": appendix_module(caption),
                    "usefulness": "Candidate for source review and comparison with existing references",
                    "equivalent": "Unverified", "extraction_required": True, "redistribution": "Permission unverified"}
                   for number, (page, caption) in enumerate(captions, 1)]
    return {"summary": {"consolidated_keys": len(inventory), "source_rows": {k: len(v) for k,v in sources.items()},
                        "pages": len(pages), "appendix_occurrences": len(captions), "mineral_match_candidates": len(matches),
                        "actions": dict(Counter(row["action"] for row in flags)), "source_flags": dict(suspect),
                        "source_reference_candidates": len(refs), "fts_ruby_hits": indexed},
            "decisions": flags, "appendix": occurrences}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("staging", "existing_terms", "output"):
        parser.add_argument(name, type=Path)
    parser.add_argument("--editorial", type=Path)
    args = parser.parse_args()
    if ".local" not in args.output.resolve().parts:
        parser.error("the audit contains private caption metadata and must stay under .local")
    terms = {normalized(term) for term in args.existing_terms.read_text(encoding="utf-8").splitlines()}
    editorial = {} if args.editorial is None else {
        normalized(term): action for term, action in json.loads(args.editorial.read_text(encoding="utf-8")).items()
    }
    if not set(editorial.values()) <= {"ADD", "UPDATE", "ENRICH", "MERGE", "ALIAS", "RETAIN", "HISTORICAL", "EXCLUDE", "REVIEW"}:
        parser.error("unsupported editorial action")
    report = audit(args.staging, terms, editorial)
    args.output.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    print(json.dumps(report["summary"]))


if __name__ == "__main__":
    main()
