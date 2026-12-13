"""Audit all local dictionary candidates without exporting definition text."""
import argparse
from collections import Counter
import csv
import json
from pathlib import Path
import sqlite3


def audit(staging, mapping):
    db = sqlite3.connect((staging / "dictionary_private.sqlite").resolve().as_uri() + "?mode=ro&immutable=1", uri=True)
    db.row_factory = sqlite3.Row
    with db:
        if db.execute("PRAGMA integrity_check").fetchone()[0] != "ok":
            raise ValueError("Staging database failed its integrity check")
        entries = {row["id"]: row for row in db.execute("SELECT * FROM entries")}
        references = db.execute("SELECT entry_id, target_id FROM crossrefs").fetchall()
        addenda = db.execute("SELECT addendum_id, main_id FROM addenda_matches").fetchall()
        mineral_names = db.execute("SELECT entry_id, mineral_id FROM mineral_matches").fetchall()
    db.close()
    with (staging / "candidate_index.csv").open(encoding="utf-8-sig", newline="") as stream:
        index = list(csv.DictReader(stream))
    pages = json.loads((staging / "source_pages.json").read_text(encoding="utf-8"))
    page_ids = [row["pdf_page"] for row in pages]
    if page_ids != list(range(1, len(pages) + 1)):
        raise ValueError("Source page inventory is not contiguous")
    if len(index) != len(entries) or {int(row["id"]) for row in index} != entries.keys():
        raise ValueError("Staging CSV and SQLite disagree on candidate identities")
    for row in index:
        original = entries[int(row["id"])]
        if any(str(original[key]) != value for key, value in row.items()):
            raise ValueError(f"Candidate index mismatch: {row['id']}")
    if not mapping.keys() <= entries.keys():
        raise ValueError("Review references unknown candidates")
    stats = json.loads((staging / "stats.json").read_text(encoding="utf-8"))
    leftovers = json.loads((staging / "unassigned_lines.json").read_text(encoding="utf-8"))
    folded_pages = {page["pdf_page"]: " ".join(page["text"].casefold().split()) for page in pages}
    groups = Counter(entry["normalized"] for entry in entries.values())
    flags = Counter()
    dispositions = []
    for entry_id, row in entries.items():
        if not 1 <= row["page_start"] <= row["page_end"] <= len(pages):
            raise ValueError(f"Candidate {entry_id} has an invalid page reference")
        review_flags = []
        if groups[row["normalized"]] > 1:
            review_flags.append("repeated normalized headword")
        if any(mark in row["headword"] for mark in (".” ", '." ')):
            review_flags.append("possible merged headword and definition")
        if not row["source_text"].strip() or not row["headword"].strip():
            review_flags.append("missing headword or definition")
        if row["source_misnomer"]:
            review_flags.append("source-marked misnomer candidate")
        if row["pronunciation"]:
            review_flags.append("historical pronunciation candidate")
        if " ".join(row["headword"].casefold().split()) not in folded_pages[row["page_start"]]:
            review_flags.append("headword differs from source page text")
        if row["section"] != "main":
            review_flags.append("addendum")
        flags.update(review_flags)
        dispositions.append({"candidate_id": entry_id, "pdf_pages": [row["page_start"], row["page_end"]],
                             "canonical_term": mapping.get(entry_id),
                             "disposition": "used for reviewed attribution" if entry_id in mapping else
                             "deferred pending independent definition and scientific review", "flags": review_flags})
    if any(row[0] not in entries or (row[1] is not None and row[1] not in entries) for row in references + addenda):
        raise ValueError("Staging link references an unknown candidate")
    if any(row[0] not in entries for row in mineral_names):
        raise ValueError("Mineral match references an unknown candidate")
    summary = {
        "pdf_pages": len(pages), "candidate_entries": len(entries),
        "main_candidates": sum(row["section"] == "main" for row in entries.values()),
        "addenda_candidates": sum(row["section"] != "main" for row in entries.values()),
        "misnomer_marked": flags["source-marked misnomer candidate"],
        "pronunciation_candidates": flags["historical pronunciation candidate"], "unassigned_lines": len(leftovers),
        "mineral_matches": len(mineral_names), "addenda_matches": len(addenda), "crossrefs": len(references),
    }
    if any(stats[key] != value for key, value in summary.items()):
        raise ValueError("Bundle statistics differ from audited inventory")
    summary.update({
        "staging_reference_targets": sum(row[1] is not None for row in references),
        "staging_self_references": sum(row[0] == row[1] for row in references),
        "distinct_normalized_headwords": len(groups), "candidate_flags": dict(flags),
        "reviewed_attributions": len(mapping), "deferred_candidates": len(entries) - len(mapping),
    })
    return {"summary": summary, "candidates": dispositions}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for argument in ("staging", "reviewed_mapping", "report"):
        parser.add_argument(argument, type=Path)
    args = parser.parse_args()
    if ".local" not in args.report.resolve().parts:
        parser.error("candidate audit reports must remain under .local")
    mapping = {int(key): value for key, value in json.loads(args.reviewed_mapping.read_text(encoding="utf-8")).items()}
    report = audit(args.staging, mapping)
    args.report.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report["summary"], indent=2))


if __name__ == "__main__":
    main()
