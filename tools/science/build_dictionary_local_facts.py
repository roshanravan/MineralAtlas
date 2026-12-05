"""Project authorized local mineral facts and triage all supplied dictionary staging rows.

Source text is read only. Neither this script nor its report grants release clearance for
source expression, illustrations, unreviewed scientific readings, or compilations.
"""
import argparse
from collections import Counter, defaultdict
import hashlib
import json
import math
from pathlib import Path
import re
import sqlite3
import unicodedata


def read_only(path):
    connection = sqlite3.connect(path.resolve().as_uri() + "?mode=ro&immutable=1", uri=True)
    connection.row_factory = sqlite3.Row
    return connection


def name_key(name):
    return " ".join(re.findall(r"[^\W_]+", "".join(ch for ch in unicodedata.normalize("NFKD", name.lower())
        if not unicodedata.category(ch).startswith("M"))))


def interval(low, high, minimum, maximum):
    if low is None or high is None:
        return None
    if not all(isinstance(x, (float, int)) and math.isfinite(x) for x in (low, high)):
        return None
    if not minimum <= low <= high <= maximum:
        return None
    return f"{low:g}" + (f"–{high:g}" if low != high else "")


def mineral_projection(minerals, output):
    aliases = defaultdict(list)
    alias_ids = set()
    for row in minerals.execute("SELECT id,mineral_id,name FROM alternate_name ORDER BY id"):
        if not row["name"].strip():
            raise ValueError(f"Empty legacy name {row['id']}")
        aliases[row["mineral_id"]].append(dict(row))
        alias_ids.add(row["id"])
    rows = minerals.execute("""SELECT m.id,m.name,m.formula_display,m.formula_raw,c.system,
        p.hardness_min,p.hardness_max,p.density_min,p.density_max
        FROM mineral m LEFT JOIN crystal_class c ON c.id=m.crystal_class_id
        LEFT JOIN physical p ON p.mineral_id=m.id ORDER BY m.id""")
    names = defaultdict(list)
    omitted = Counter()
    totals = Counter()
    ids = set()
    with output.open("w", encoding="utf-8", newline="\n") as stream:
        for row in rows:
            ids.add(row["id"])
            names[name_key(row["name"])].append(row["id"])
            totals["profiles"] += 1
            labels = [item["name"] for item in aliases[row["id"]]]
            for label in labels:
                names[name_key(label)].append(row["id"])
            facts = []
            formula = row["formula_display"] or row["formula_raw"]
            if formula and formula.strip():
                facts.append(f"Recorded formula: {formula.strip()}.")
                totals["recorded_formula"] += 1
            if (row["system"] or "").strip().casefold() in {
                "triclinic", "monoclinic", "orthorhombic", "tetragonal", "trigonal", "hexagonal", "cubic", "isometric"
            }:
                facts.append(f"Recorded crystal system: {row['system'].strip().lower()}.")
                totals["recorded_crystal_system"] += 1
            for label, bounds, units in (
                ("Mohs hardness", (row["hardness_min"], row["hardness_max"], 1, 10), ""),
                ("Density", (row["density_min"], row["density_max"], 0.1, 30), " g/cm³"),
            ):
                value = interval(*bounds)
                if value:
                    facts.append(f"Recorded {label.lower()}: {value}{units}.")
                    totals[label] += 1
                elif bounds[0] is not None or bounds[1] is not None:
                    omitted[label] += 1
            if not facts:
                totals["profile_link_only"] += 1
            stream.write(json.dumps({"id": row["id"], "title": row["name"], "facts": facts, "aliases": labels},
                                    ensure_ascii=False) + "\n")
    if not aliases.keys() <= ids:
        raise ValueError("Orphan legacy alternatives")
    return names, dict(totals), dict(omitted), len(alias_ids)


def triage(staging, names, checkpoint):
    checkpoint.executescript("""
        CREATE TABLE IF NOT EXISTS assessment(edition TEXT, source_id INTEGER, headword TEXT, normalized TEXT,
          page_start INTEGER, page_end INTEGER, status TEXT, issue TEXT, profile_candidates TEXT,
          evidence_kinds TEXT, PRIMARY KEY(edition,source_id));
        CREATE INDEX IF NOT EXISTS assessment_key ON assessment(normalized);
        CREATE TABLE IF NOT EXISTS headword_status(staging_key TEXT PRIMARY KEY, headword TEXT, project_key TEXT,
          status TEXT, issue TEXT, private_expression TEXT, profile_candidates TEXT);
    """)
    proof = {
        "formula notation": re.compile(r"\b(?:chemical formula|formula)\b",re.I),
        "optical measurement": re.compile(r"refractive ind|birefring|optic sign|pleochro",re.I),
        "physical measurement": re.compile(r"hardness|specific gravity|density",re.I),
        "crystal classification": re.compile(r"crystal system|orthorhombic|tetragonal|monoclinic|triclinic",re.I),
        "terminology relationship": re.compile(r"\b(see also|synonym|also called|abbreviation)\b",re.I),
    }
    hashes = set()
    with checkpoint:
        checkpoint.execute("DELETE FROM assessment")
        checkpoint.execute("DELETE FROM headword_status")
        for edition, table in (("Shipley original","entries"),("Shipley fourth","edition4_candidates"),
                               ("Manutchehr-Danai third","danai_entries")):
            def batch():
                for row in staging.execute(f"""SELECT id,headword,page_start,page_end,source_text
                                                FROM {table} ORDER BY id"""):
                    key = name_key(row["headword"])
                    body = " ".join((row["source_text"] or "").split())
                    refs = sorted(set(names.get(key, [])))
                    evidence = sorted(kind for kind, pattern in proof.items() if pattern.search(body))
                    fingerprint = (edition, key, hashlib.sha256(body.encode()).digest())
                    if not key or re.fullmatch(r"(?:table|figure|fig)\s*\d+\b.*", key):
                        state, reason = "extraction artifact", "Headword is empty or formatted as a caption"
                    elif not body or row["page_start"] > row["page_end"]:
                        state, reason = "boundary review", "Definition or source span is incomplete"
                    elif fingerprint in hashes:
                        state, reason = "duplicate wording candidate", "Repeated normalized headword and identical extracted text within this edition; compare senses"
                    elif len(refs) == 1:
                        state, reason = "authorized profile facts available", "Existing local profile and historical label are indexed; source text and identity match remain independent"
                    elif refs:
                        state, reason = "ambiguous profile candidates", "The same normalized name maps to multiple existing profiles; no automatic merge"
                    elif evidence:
                        state, reason = "scientific evidence review", "Candidate properties or relationships need verified values, units, material scope or target identity"
                    else:
                        state, reason = "terminology and sense review", "Establish term meaning and independent wording before importing a scientific definition"
                    hashes.add(fingerprint)
                    yield edition,row["id"],row["headword"],key,row["page_start"],row["page_end"],state,reason,json.dumps(refs),json.dumps(evidence)
            checkpoint.executemany("INSERT INTO assessment VALUES(?,?,?,?,?,?,?,?,?,?)",batch())
        for row in staging.execute("SELECT normalized,display_headword FROM consolidated_index ORDER BY normalized"):
            key = name_key(row[1])
            ids = sorted(set(names.get(key, [])))
            evidence = checkpoint.execute("SELECT DISTINCT status FROM assessment WHERE normalized=? ORDER BY status",(key,)).fetchall()
            states = [r[0] for r in evidence]
            if not key or re.fullmatch(r"(?:table|figure|fig)\s*\d+\b.*", key):
                state, reason = "extraction artifact", "Empty or caption-shaped index key"
            elif ids:
                state = "local mineral search" if len(ids) == 1 else "multiple local profile matches"
                reason = "Authorized local index provides the matching names; source-sense equivalence has not been assumed"
            else:
                state = "scientific evidence review" if "scientific evidence review" in states else "terminology and sense review"
                reason = "Review underlying edition rows: " + ", ".join(states or ["headword normalization correspondence"])
            checkpoint.execute("INSERT INTO headword_status VALUES(?,?,?,?,?,?,?)",
                (row[0], row[1], key, state, reason, "Original wording and illustrations stay private", json.dumps(ids)))
    assert checkpoint.execute("PRAGMA integrity_check").fetchone()[0] == "ok"
    return {table: dict(checkpoint.execute(f"SELECT status,count(*) FROM {table} GROUP BY status"))
            for table in ("assessment","headword_status")}


def numerical_candidates(staging, checkpoint):
    """Record explicit labeled numerical readings for review without importing them as facts."""
    reading = {
        "Mohs hardness": (r"(?:Mohs\s+)?hardness", 1, 10, "Mohs scale; source context pending"),
        "specific gravity": (r"specific\s+gravity|S\s*\.\s*G\s*\.", 0.1, 30, "dimensionless"),
        "refractive index": (r"refractive\s+index|R\s*\.\s*I\s*\.", 1, 5, "dimensionless; wavelength pending"),
    }
    patterns = {kind: (re.compile(r"\b(?:"+label+r")\s*(?:of|is|=|:)?\s*(\d+(?:\.\d+)?)(?:\s*(?:–|—|-|to)\s*(\d+(?:\.\d+)?))?(?![\d.])", re.I),
                      low, high, unit) for kind, (label,low,high,unit) in reading.items()}
    with checkpoint:
        checkpoint.executescript("""
            CREATE TABLE IF NOT EXISTS numerical_review(edition TEXT, source_id INTEGER, page_start INTEGER,
              property TEXT, begin_offset INTEGER, low REAL, high REAL, units TEXT, review_status TEXT,
              PRIMARY KEY(edition,source_id,property,begin_offset));
            DELETE FROM numerical_review;
        """)
        for edition,table in (("Shipley original","entries"),("Shipley fourth","edition4_candidates"),
                              ("Manutchehr-Danai third","danai_entries")):
            for row in staging.execute(f"SELECT id,page_start,source_text FROM {table} ORDER BY id"):
                body=row["source_text"] or ""
                for kind,(pattern,bottom,top,unit) in patterns.items():
                    for match in pattern.finditer(body):
                        lo=float(match[1])
                        hi=float(match[2]) if match[2] else lo
                        remainder=body[match.end():]
                        if re.match(r"\s*[½¼¾/±]",remainder):
                            status="fraction or tolerance omitted by parser; inspect original"
                        elif not bottom <= lo <= hi <= top:
                            status="reading outside bounds or reversed; inspect original"
                        else:
                            status="in-range source candidate; verify material, measurement and source layout"
                        checkpoint.execute("INSERT INTO numerical_review VALUES(?,?,?,?,?,?,?,?,?)",
                            (edition,row["id"],row["page_start"],kind,match.start(),lo,hi,unit,status))
    return {k:v for k,v in checkpoint.execute("SELECT property,count(*) FROM numerical_review GROUP BY property")}


def scientific_inventory(path, checkpoint):
    """Record row-addressable scientific evidence without publishing source-specific claims."""
    with read_only(path) as science, checkpoint:
        checkpoint.executescript("""
            CREATE TABLE IF NOT EXISTS scientific_review(dataset TEXT, source_row INTEGER, populated_fields TEXT,
              review_status TEXT, PRIMARY KEY(dataset,source_row));
            DELETE FROM scientific_review;
        """)
        tables = [row[0] for row in science.execute("SELECT name FROM sqlite_master WHERE type='table' ORDER BY name")
                  if re.fullmatch(r"[a-zA-Z_][a-zA-Z_0-9]*", row[0])]
        for table in tables:
            rows = science.execute(f'SELECT rowid AS "_source_row", * FROM "{table}" ORDER BY rowid')
            checkpoint.executemany("INSERT INTO scientific_review VALUES(?,?,?,?)", (
                (table, row[0], json.dumps([key for key in row.keys()[1:] if row[key] not in (None, "")]),
                 "existing authorized projection retained; compare values and scope before additional intake"
                 if table == "gia_property_chart_rows" else
                 "review source conditions, permissions, existing implementation and scientific relevance")
                for row in rows))
    return {r[0]:r[1] for r in checkpoint.execute("SELECT dataset,count(*) FROM scientific_review GROUP BY dataset")}

def main():
    p=argparse.ArgumentParser(description=__doc__)
    for name in ("minerals","staging","projection","checkpoint","report"):
        p.add_argument(name,type=Path)
    p.add_argument("--science",type=Path)
    a=p.parse_args()
    if not all(".local" in path.resolve().parts for path in (a.projection,a.checkpoint,a.report)):
        p.error("private outputs must remain under .local")
    with read_only(a.minerals) as minerals, read_only(a.staging) as staging, sqlite3.connect(a.checkpoint) as checkpoint:
        names, facts, omitted, aliases = mineral_projection(minerals,a.projection)
        decisions = triage(staging,names,checkpoint)
        readings = numerical_candidates(staging,checkpoint)
        science_counts = scientific_inventory(a.science,checkpoint) if a.science else {}
        report=dict(explicit_numerical_candidates=readings, scientific_resource_records=sum(science_counts.values()), scientific_resource_tables=science_counts,local_structured_facts=facts,untyped_or_out_of_bounds_fields_omitted=omitted,
                    alternative_name_rows=aliases,record_dispositions=decisions["assessment"],
                    headword_dispositions=decisions["headword_status"],
                    records_processed=sum(decisions["assessment"].values()),
                    headwords_processed=sum(decisions["headword_status"].values()),
                    protected_source_text_packaged=0,projection_bytes=a.projection.stat().st_size)
    a.report.write_text(json.dumps(report,indent=2)+"\n",encoding="utf8")
    print(json.dumps(report))


if __name__ == "__main__":
    main()
