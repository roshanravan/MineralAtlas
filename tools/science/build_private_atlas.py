"""Build the local-only Gem Property Atlas from audited chart transcriptions.

Usage: python tools/science/build_private_atlas.py STAGING REVIEW LEGACY OUTPUT REPORT
REVIEW is a JSON object keyed by chart-row ID. Preserve it alongside the local source audit.
"""
import argparse
from collections import Counter, defaultdict
import csv
from decimal import Decimal
import json
from pathlib import Path
import re
import sqlite3

FIELDS = {"RI": (1, 5), "Birefringence": (0, 4), "SG": (0.1, 30), "Hardness": (1, 10)}
EXPECTED = {f"{chart}-{row}" for chart, count in (("A", 64), ("B", 63)) for row in range(1, count + 1)}
TERMS = {"Color", "Transparency", "Character", "Sign", "Crystal"}
SOURCE = "Gemological Institute of America · Gem Property Charts A & B · 1992"


def read_database(path):
    return sqlite3.connect(path.resolve().as_uri() + "?mode=ro&immutable=1", uri=True)


def bounds(text, property_name):
    if text == "-":
        return None
    number = r"(?:\d+(?:\.\d+)?|\.\d+)"
    match = re.fullmatch(fr"({number})(?:([:±+])({number})(?:-({number}))?)?", text)
    if not match:
        raise ValueError(f"Malformed reviewed value for {property_name}: {text}")
    center, mode, amount, offset = match.groups()
    center = Decimal(center)
    amount = Decimal(amount or "0")
    if mode == "+" and offset is None:
        raise ValueError("Asymmetric data requires both offsets")
    if offset is not None and mode != "+":
        raise ValueError("Unexpected second offset")
    if mode == ":":
        low, high = center, amount
    elif mode == "±":
        low, high = center - amount, center + amount
    elif mode == "+":
        low, high = center - Decimal(offset), center + amount
    else:
        low = high = center
    minimum, maximum = FIELDS[property_name]
    if not Decimal(str(minimum)) <= low <= high <= Decimal(str(maximum)):
        raise ValueError(f"Numeric value out of bounds for {property_name}: {text}")
    return [float(low), float(high)]


def load_staging(staging):
    with (staging / "gia_property_chart_rows.csv").open(encoding="utf-8-sig", newline="") as stream:
        csv_rows = list(csv.DictReader(stream))
    with read_database(staging / "gemology.sqlite") as database:
        database.row_factory = sqlite3.Row
        sql_rows = [dict(row) for row in database.execute("SELECT * FROM gia_property_chart_rows")]
    sql_index = {(row["chart"], int(row["row_number"])): row for row in sql_rows}
    for row in csv_rows:
        sql = sql_index[(row["chart"], int(row["row_number"]))]
        if any(("" if sql[key] is None else str(sql[key])) != value for key, value in row.items() if key != "y_center") or float(row["y_center"]) != sql["y_center"]:
            raise ValueError("Staging CSV and SQLite disagree")
    if len(csv_rows) != len(EXPECTED) or len(sql_index) != len(EXPECTED):
        raise ValueError("Chart staging record count differs from expected A/B chart inventory")
    return csv_rows


def build(staging, review, legacy):
    staging_rows = load_staging(staging)
    reviewed = json.loads(review.read_text(encoding="utf-8-sig"))
    if reviewed.keys() != EXPECTED:
        raise ValueError("Review must explicitly cover every source row")
    aliases = defaultdict(set)
    with read_database(legacy) as db:
        profiles = defaultdict(list)
        for key, name in db.execute("SELECT id, name FROM mineral"):
            profiles[name.casefold()].append((key, name))
        legacy_limits = {row[0]: row[1:] for row in db.execute(
            "SELECT m.id,p.hardness_min,p.hardness_max,o.ri_a_min,o.ri_a_max,"
            "o.ri_b_min,o.ri_b_max,o.ri_c_min,o.ri_c_max FROM mineral m "
            "LEFT JOIN physical p ON p.mineral_id=m.id LEFT JOIN optical o ON o.mineral_id=m.id"
        )}
        for key, alias in db.execute("SELECT mineral_id, name FROM alternate_name"):
            aliases[key].add(alias)
    materials, concerns = [], []
    comparisons = Counter()
    disjoint = []
    for raw in staging_rows:
        key = f"{raw['chart']}-{raw['row_number']}"
        row = reviewed[key]
        name = row["name"]
        if not name.strip():
            raise ValueError(f"Missing reviewed material name: {key}")
        name_aliases = set(row.get("aliases", []))
        profile = None
        candidates = profiles[(row.get("profile") or "").casefold()]
        if len(candidates) == 1:
            mineral_id, profile = candidates[0]
            name_aliases.update(aliases[mineral_id])
        elif row.get("profile"):
            concerns.append({"id": key, "material": name, "field": "mineral relationship",
                             "reason": "Proposed exact mineral name did not resolve uniquely"})
        values = row["numbers"]
        if values.keys() != FIELDS.keys():
            raise ValueError(f"Review must cover all numerical properties: {key}")
        numbers = {prop: value for prop, text in values.items() if (value := bounds(text, prop)) is not None}
        if profile:
            hardness_low, hardness_high, *indices = legacy_limits[mineral_id]
            legacy_pairs = {
                "Hardness": [(hardness_low, hardness_high)],
                "RI": list(zip(indices[::2], indices[1::2])),
            }
            for property_name, intervals in legacy_pairs.items():
                if property_name not in numbers:
                    continue
                endpoints = [value for reading in intervals for value in reading if value is not None]
                if not endpoints:
                    continue
                legacy_range = [min(endpoints), max(endpoints)]
                low, high = numbers[property_name]
                if high >= legacy_range[0] and low <= legacy_range[1]:
                    comparisons[f"{property_name}_overlap"] += 1
                else:
                    comparisons[f"{property_name}_disjoint"] += 1
                    disjoint.append({"id": key, "material": name, "property": property_name,
                                     "chart": [low, high], "legacy_span": legacy_range,
                                     "resolution": "Retained separately with chart and legacy source scope"})
        if not row["terms"].keys() <= TERMS:
            raise ValueError(f"Unsupported categorical property: {key}")
        terms = {prop: sorted(set(values)) for prop, values in row["terms"].items() if values}
        notes = row.get("notes", [])
        concerns.extend({"id": key, "material": name, "field": prop, "reason": explanation}
                        for prop, explanation in row.get("unresolved", {}).items())
        details = {label: text for label, text in row.get("details", {}).items() if text}
        details.update({f"{prop} chart notation": notation for prop, notation in values.items()
                        if notation != "-" and ("±" in notation or "+" in notation)})
        materials.append({"id": key, "name": name, "profile": profile or "",
                          "aliases": sorted(name_aliases - {name}, key=lambda s: (s.casefold(), s)),
                          "numbers": numbers, "terms": terms, "details": details, "notes": notes})
    report = {
        "source": SOURCE, "staged": len(staging_rows), "imported": len(materials), "excluded_rows": [],
        "charts": dict(Counter(row["id"][0] for row in materials)),
        "linked_profiles": sum(bool(row["profile"]) for row in materials),
        "numeric_coverage": {key: sum(key in row["numbers"] for row in materials) for key in FIELDS},
        "categorical_coverage": {key: sum(key in row["terms"] for row in materials) for key in sorted(TERMS)},
        "legacy_comparisons": dict(comparisons),
        "disjoint_legacy_ranges": disjoint,
        "unresolved": concerns,
    }
    return {"schema": 1, "source": SOURCE, "materials": materials}, report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("staging", "review", "legacy", "output", "report"):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    if not all(".local" in path.resolve().parts for path in (args.output, args.report)):
        parser.error("the atlas and detailed report must remain under .local")
    atlas, report = build(args.staging, args.review, args.legacy)
    for destination, content in ((args.output, atlas), (args.report, report)):
        destination.write_text(json.dumps(content, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({key: value for key, value in report.items() if key not in {"unresolved", "disjoint_legacy_ranges"}}))


if __name__ == "__main__":
    main()
