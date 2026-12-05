"""Audit source candidates using the actual dictionary store on an Android emulator.

Use --private-root only on the owner workstation. Outputs contain private research metadata.
"""
import argparse
from collections import Counter, defaultdict
from contextlib import closing
import csv
import hashlib
import json
from pathlib import Path
import re
import sqlite3
import subprocess
import time
import unicodedata
from zipfile import ZipFile

PROBES = """Diamond|Ruby|Emerald|Sapphire|Alexandrite|Hydrothermal|Hydrothermal synthesis|Flux growth|HPHT|CVD|Bort|Carbonado|Ballas|Birefringence|Pleochroism|Dichroism|Trichroism|Dispersion|Refraction|Refractive index|Specific gravity|Fluorescence|Phosphorescence|Asterism|Chatoyancy|Adularescence|Labradorescence|Critical angle|Total internal reflection|Isotropic|Anisotropic|Uniaxial|Biaxial|Optic sign|ADR|Jardin|Trapiche emerald|Emerald cut|Fracture filling|Diffusion treatment|Irradiation|Synthetic gemstone|Simulant|Doublet|Triplet|Balas ruby|Oriental emerald""".split("|")
PROBE_TARGETS = {"HPHT": "high pressure high temperature", "CVD": "chemical vapor deposition",
                 "ADR": "anomalous double refraction", "Synthetic gemstone": "synthetic gem"}
PACKAGE = "com.roshanravan.mineralatlas"

# Only columns intended to identify a material, scientific term, named property or code.
# Prose, report wording, specimen readings and source arrangement are excluded.
SCIENCE_FIELDS = {
    "ri_observations": "material", "treatment_codes": "code label", "gia_ri_chart_rows": "material",
    "gia_profile_index": "species_raw variety_raw", "gia_profile_fields": "field",
    "gia_property_chart_rows": "material_raw", "agta_chart_blocks": "candidate_code",
    "agta_edition_rows": "material_raw code_raw method_raw", "gia_cut_examples": "grade polish symmetry",
    "gia_limiting_parameters": "parameter", "colored_clarity_reference": "type grade",
    "diamond_grading_reference": "code label", "treatment_quantification": "material mechanism code",
    "laboratory_nomenclature": "category material", "corundum_source_localities": "material inclusion_type",
    "corundum_inclusion_types": "inclusion_type", "appraisal_weight_formulas": "material cut",
    "appraisal_weight_adjustments": "material condition", "appraisal_size_weights": "material_group shape",
    "appraisal_unit_conversions": "from_unit to_unit", "cut_vocabulary": "label",
    "faceted_model_review": "cut measurement", "faceted_correction_review": "condition",
    "mineral_name_crosswalk": "source_name", "property_enrichment_candidates": "mineral_name variety_raw field",
    "gemmo_source_rows": "gemstone", "gemmo_property_comparison": "property",
    "verified_mass_constants": "unit", "mass_conversion_audit": "from_unit to_unit",
    "property_validation_queue": "gemstone property",
}
SOURCE_NAMES = {
    "gia_ri_chart_rows": "GIA refractive index chart", "gia_profile_index": "GIA Gem Identification Lab Manual",
    "gia_profile_fields": "GIA Gem Identification Lab Manual", "gia_property_chart_rows": "GIA Gem Property Charts A & B",
    "gemmo_source_rows": "Gemmo.eu", "gemmo_property_comparison": "Gemmo.eu comparison",
}


def key(text):
    chars = unicodedata.normalize("NFKD", text.lower())
    return " ".join("".join(c if c.isalnum() else " " for c in chars
                            if not unicodedata.category(c).startswith("M")).split())


def db(path):
    conn = sqlite3.connect(path.resolve().as_uri() + "?mode=ro", uri=True)
    conn.row_factory = sqlite3.Row
    return closing(conn)


def inventory(private, terms):
    def record(source, ref, spelling, kind, *, page="", target="", issue=""):
        return dict(source=source, source_id=ref, spelling=str(spelling), normalized=key(str(spelling)),
                    page=page or "", classification=kind, expected_id=target, issue=issue)

    for term in terms.values():
        identity, title, info = term["id"], term["title"], term["info"]
        yield record("Production dictionary", identity, title, "entry", target=identity)
        for field, kind in (("aliases", "alternative name"), ("abbreviations", "abbreviation"),
                            ("historicalNames", "historical terminology")):
            for name in info[field]:
                yield record("Production dictionary", identity, name, kind, target=identity)
        for name in info["related"]:
            yield record("Production dictionary", identity, name, "related scientific concept", target=identity)

    for query in PROBES:
        yield record("Mandatory scientific regression", query, query, "mandatory",
                     target=PROBE_TARGETS.get(query, key(query)))

    source = Path("app/src/main/java/com/roshanravan/mineralatlas/DictionaryCatalog.kt").read_text(encoding="utf8")
    for term in re.findall(r'ReferenceTerm\("([^"]+)",', source):
        yield record("Original glossary", term, term, "glossary entry", target=key(term))

    if private is None:
        return
    with db(private / "dictionary-local-facts-checkpoint.sqlite") as conn:
        for row in conn.execute("select * from assessment order by edition,source_id"):
            yield record(row["edition"], row["source_id"], row["headword"], row["status"],
                         page=row["page_start"], issue=row["issue"])
        for row in conn.execute("select * from headword_status order by staging_key"):
            yield record("Consolidated staging candidates", row["staging_key"], row["headword"], row["status"],
                         issue=row["issue"])

    profiles = {key(t["title"]): t["id"] for t in terms.values()
                if key(t["title"]) in {key(p) for p in t["info"]["profiles"]}}
    with db(private / "private-v02/science.sqlite") as conn:
        for row in conn.execute("select id,name from mineral order by id"):
            yield record("Pocket Minerals profiles", row["id"], row["name"], "mineral profile",
                         target=profiles.get(key(row["name"]), f'mineral-profile-{row["id"]}'))
        for row in conn.execute("select a.id,a.name,m.name as profile from alternate_name a join mineral m on m.id=a.mineral_id order by a.id"):
            canonical = key(row["profile"])
            explicit = key(row["name"]) if canonical == "diamond" and key(row["name"]) in {"bort", "carbonado"} else ""
            yield record("Pocket Minerals alternative names", row["id"], row["name"], "historical terminology",
                         target=explicit or profiles.get(canonical, ""), issue=row["profile"])

    with db(private / "research-integration-v010/gemology.sqlite") as conn:
        for table, fields in SCIENCE_FIELDS.items():
            for row in conn.execute(f"select rowid,* from {table} order by rowid"):
                for field in fields.split():
                    value = row[field]
                    if value is None or not str(value).strip():
                        continue
                    yield record(SOURCE_NAMES.get(table, f"Scientific pack / {table}"), f'{table}:{row[0]}:{field}',
                                 value, "source candidate", page=row["pdf_page"] if "pdf_page" in row.keys() else "",
                                 issue="Field label or material name requires scientific and redistribution review")


def android(adb, serial, *args, binary=False):
    return subprocess.run([adb, "-s", serial, *args], capture_output=True, check=True,
                          encoding=None if binary else "utf8", timeout=1800).stdout


def probe_device(args, requests):
    payload = "".join(json.dumps(r, ensure_ascii=True) + "\n" for r in requests)
    command = [args.adb, "-s", args.serial]
    subprocess.run(command + ["shell", "-T", "run-as", PACKAGE, "tee",
                              "files/dictionary-verification-input.jsonl"], input=payload,
                   stdout=subprocess.DEVNULL, encoding="utf8", check=True)
    log = android(args.adb, args.serial, "shell", "am", "instrument", "-w", "-r",
                  f"{PACKAGE}/.DictionaryVerification")
    if "INSTRUMENTATION_CODE: -1" not in log:
        raise RuntimeError(log)
    output = android(args.adb, args.serial, "exec-out", "run-as", PACKAGE, "cat",
                     "files/dictionary-verification-output.jsonl")
    results = [json.loads(line) for line in output.splitlines()]
    if len(results) != len(requests):
        raise RuntimeError(f"Expected {len(requests)} engine responses, received {len(results)}")
    return results


def load_terms(path):
    with db(path) as conn:
        if conn.execute("PRAGMA integrity_check").fetchone()[0] != "ok":
            raise RuntimeError("Production dictionary SQLite integrity failed")
        return {r["id"]: dict(id=r["id"], title=r["title"], category=r["category"], status=r["status"],
                              info=json.loads(r["detail"])) for r in conn.execute("select * from term order by id")}


def variants(term):
    title = term["title"]
    normalized = key(title)
    base = {"expected": term["id"]}
    yield dict(base, mode="case-insensitive", query=title.upper())
    if len(normalized) >= 4:
        yield dict(base, mode="prefix", query=normalized[:max(3, len(normalized) - 2)])
    if len(normalized) >= 7 and " " not in normalized:
        yield dict(base, mode="interior fragment", query=normalized[1:-1])
        if normalized[-1] != normalized[-2]:
            yield dict(base, mode="typo", query=normalized[:-2] + normalized[-1] + normalized[-2])
    if " " in normalized:
        yield dict(base, mode="multiword", query=normalized)
        if len(normalized.split()) == 2:
            yield dict(base, mode="hyphenated", query=normalized.replace(" ", "-"))
    if normalized and "a" <= normalized[0] <= "z":
        yield dict(base, mode="combined filters", query=title, category=term["category"],
                   status=term["status"], letter=normalized[0].upper())
    if normalized.isascii() and normalized.isalpha() and len(normalized) > 4 and not normalized.endswith(("s", "x")):
        yield dict(base, mode="plural heuristic", query=normalized + "s")


def run_queries(args, requests):
    serializable = lambda r: {k:v for k,v in r.items() if k not in {"mode", "expected"}}
    with closing(sqlite3.connect(args.output / "verification_checkpoint.sqlite")) as cache:
        cache.execute("CREATE TABLE IF NOT EXISTS searches (build TEXT, query TEXT, result TEXT, PRIMARY KEY(build,query))")
        with args.apk.open('rb') as apk_file:
            namespace = hashlib.file_digest(apk_file, 'sha256').hexdigest()
        uniq = dict.fromkeys(json.dumps(serializable(r), ensure_ascii=True, sort_keys=True) for r in requests)
        results = {q: json.loads(r) for q, r in cache.execute("select query,result from searches where build=?", (namespace,))}
        pending = list(uniq.keys() - results.keys())
        pending.sort()
        for start in range(0, len(pending), 2500):
            batch = pending[start:start + 2500]
            answers = probe_device(args, [json.loads(req) for req in batch])
            with cache:
                cache.executemany("INSERT INTO searches VALUES (?,?,?)",
                    [(namespace, req, json.dumps(answer)) for req, answer in zip(batch, answers, strict=True)])
            results.update(zip(batch, answers, strict=True))
            print(f"Android search requests checkpointed: {min(start + 2500, len(pending))}/{len(pending)}", flush=True)
    return [results[json.dumps(serializable(r), ensure_ascii=True, sort_keys=True)] for r in requests]


def quality(term):
    info = term["info"]
    definition = info["definition"].strip()
    issues = []
    if not definition and not info["profiles"]:
        issues.append("Empty definition and no scientific profile")
    if definition and (len(definition) < 20 or not re.search(r'[.!?][”"]?$', definition)):
        issues.append("Review short or potentially truncated definition")
    if "\ufffd" in definition or "\u00ad" in definition:
        issues.append("Review potential OCR corruption")
    if re.match(r"^(see|refer to|consult)\b", definition, re.I):
        issues.append("Review possible cross-reference-only definition")
    if not (info["citations"] or info["pages"] or info.get("source")):
        issues.append("No local bibliographic citation in entry")
    return issues


def write_csv(path, rows, fields):
    with path.open("w", encoding="utf-8-sig", newline="") as sink:
        writer = csv.DictWriter(sink, fieldnames=fields, extrasaction="ignore")
        writer.writeheader()
        writer.writerows(rows)


def report(args, terms, inventory_rows, probes, answers):
    by_key = defaultdict(list)
    for term in terms.values():
        by_key[key(term["title"])].append(term["id"])
    quality_by_id = {term["id"]: quality(term) for term in terms.values()}
    verified_classes = {"entry", "alternative name", "abbreviation", "historical terminology",
                        "mandatory", "glossary entry", "mineral profile", "related scientific concept"}
    rows = []
    seen = set()
    for row, answer in zip(inventory_rows, answers[:len(inventory_rows)], strict=True):
        normalized = row["normalized"]
        kind = row["classification"]
        expected = row["expected_id"]
        hits = [hit["id"] for hit in answer["hits"]]
        rank = hits.index(expected) + 1 if expected in hits else 0
        known = expected in terms
        winner = hits[0] if hits else ""
        valid = kind in verified_classes and bool(normalized and (expected or kind == "mandatory"))
        eligible = valid and kind != "related scientific concept"
        restriction = ""
        issue = row["issue"]
        term = terms.get(expected)
        if not normalized or kind in {"extraction artifact", "extraction artifact candidate"}:
            status = "Invalid extraction artifact"
        elif not valid:
            status = "Scientific ambiguity requiring review"
            if kind not in verified_classes or "staging" in row["source"].lower():
                restriction = "Source expression or compilation has no verified redistribution permission; independent facts and sense review required"
            if by_key.get(normalized):
                issue = (issue + "; " if issue else "") + "Production spelling exists; source meaning has not been reconciled"
        elif not known:
            status = "Missing keyword"
        elif not rank:
            status = "Exists but is not searchable" if not hits else "Incorrect search result"
        elif (kind in {"entry", "mandatory", "glossary entry", "mineral profile"}
              and normalized == key(term["title"]) and rank > 1 and
              any(key(terms[hit]["title"]) != normalized for hit in hits[:rank - 1])):
            status = "Incorrect search result"
        elif any(not item.startswith("No local bibliographic") for item in quality_by_id[expected]):
            status = "Searchable but missing a meaningful definition"
        elif kind in {"entry", "mandatory", "glossary entry"} and term["category"] in {"Variety", "Misnomer", "Historical"}:
            status = {"Variety": "Verified gemstone variety", "Misnomer": "Verified misleading name",
                      "Historical": "Verified historical terminology"}[term["category"]]
        elif kind == "mandatory" and normalized != key(term["title"]):
            status = "Verified abbreviation" if normalized in {key(a) for a in term["info"]["abbreviations"]} else "Verified alternative name"
        elif kind in {"entry", "mandatory", "glossary entry"}:
            status = "Verified exact entry"
        else:
            status = "Verified " + kind
        if rank > 1 and term and normalized == key(term["title"]) and winner in by_key[normalized]:
            issue = (issue + "; " if issue else "") + "Multiple exact headwords; keep separate scientific meanings"
        fingerprint = (row["source"], normalized, expected, kind, row["page"])
        duplicate = fingerprint in seen
        seen.add(fingerprint)
        rows.append(dict(row, issue=issue, status=status, valid=eligible, duplicate=duplicate, production_spelling=bool(by_key.get(normalized)),
                         expected_rank=rank, first_result=winner, result_count=answer["total"],
                         redistribution=restriction, match_kind=answer["hits"][rank - 1].get("match") if rank else "",
                         local_attribution=bool(term and "No local bibliographic citation in entry" not in quality_by_id[expected])))

    fields = [*inventory_rows[0], "status", "valid", "duplicate", "expected_rank", "first_result",
              "result_count", "redistribution", "match_kind", "local_attribution", "production_spelling"]
    out = args.output
    write_csv(out / "master_keyword_inventory.csv", inventory_rows, list(inventory_rows[0]))
    write_csv(out / "keyword_verification_results.csv", rows, fields)
    write_csv(out / "missing_keywords.csv", [r for r in rows if r["status"] == "Missing keyword"], fields)
    issue_rows = [dict(id=t["id"], title=t["title"], issue=issue) for t in terms.values() for issue in quality_by_id[t["id"]]]
    definitions = defaultdict(list)
    for t in terms.values():
        if t["info"]["definition"].strip():
            definitions[key(t["info"]["definition"])].append(t["id"])
    for identities in definitions.values():
        if len(identities) > 1:
            issue_rows.extend(dict(id=i, title=terms[i]["title"], issue="Duplicated wording; review distinction") for i in identities)
    write_csv(out / "incomplete_definitions.csv", issue_rows, ["id", "title", "issue"])
    write_csv(out / "incorrect_search_results.csv",
              [r for r in rows if r["status"] in {"Incorrect search result", "Exists but is not searchable"}], fields)
    write_csv(out / "synonym_and_alias_audit.csv",
              [r for r in rows if r["classification"] in {"alternative name", "abbreviation", "historical terminology"}], fields)
    relations = []
    with db(out / "production.sqlite") as conn:
        profile_links = {(row["id"], row["name"]) for row in conn.execute("select id,name from profile")}
    for t in terms.values():
        for field in ("related", "profiles"):
            for name in t["info"][field]:
                if field == "profiles":
                    exists = (t["id"], key(name)) in profile_links
                    resolution = "Bidirectional profile index link present" if exists else "Profile index link missing"
                else:
                    exists = bool(by_key.get(key(name)))
                    resolution = "Target spelling exists. Scientific scope requires review." if exists else "Unresolved target spelling"
                relations.append(dict(id=t["id"], title=t["title"], target=name, relation=field, resolution=resolution))
    write_csv(out / "scientific_relationship_audit.csv", relations, ["id", "title", "target", "relation", "resolution"])
    write_csv(out / "duplicate_and_invalid_entries.csv",
              [r for r in rows if r["duplicate"] or r["status"] == "Invalid extraction artifact"], fields)

    def counts(group):
        valid = {r["normalized"] for r in group if r["valid"]}
        failed_search = {r["normalized"] for r in group if r["valid"] and not r["status"].startswith("Verified")}
        uncited = {r["normalized"] for r in group if r["valid"] and not r["local_attribution"]}
        failures = failed_search | uncited
        return dict(candidate_rows=len(group), valid_keywords=len(valid), searchable_keywords=len(valid - failed_search),
                    verified_keywords=len(valid - failures), incomplete_or_unverified_keywords=len(failures),
                    headword_spelling_matches=len({r["normalized"] for r in group if r["production_spelling"]}),
                    unresolved_rows=sum(r["status"] == "Scientific ambiguity requiring review" for r in group),
                    restricted_rows=sum(bool(r["redistribution"]) for r in group),
                    coverage_percent=round(100 * len(valid - failures) / len(valid), 3) if valid else None)

    sources = defaultdict(list)
    for row in rows:
        sources[row["source"]].append(row)
    source_counts = [dict(source=source, **counts(group)) for source, group in sorted(sources.items())]
    write_csv(out / "source_coverage_report.csv", source_counts, list(source_counts[0]))
    checks = [dict(p, expected_rank=next((i for i,h in enumerate(a["hits"], 1) if h["id"] == p["expected"]), 0),
                   total=a["total"], first_result=a["hits"][0]["id"] if a["hits"] else "")
              for p, a in zip(probes, answers[len(inventory_rows):], strict=True)]
    write_csv(out / "search_modes.csv", checks, ["mode", "query", "expected", "category", "letter", "status",
                                               "offset", "expected_rank", "total", "first_result"])
    known_good = {r["expected_id"] for r in rows if r["status"] == "Verified mineral profile"}
    summary = dict(counts(rows), independently_authored_entries=sum(bool(t["info"]["definition"].strip()) for t in terms.values()),
                   production_entries=len(terms), searchable_mineral_profiles=len(known_good),
                   searchable_gemstone_varieties=len({r["expected_id"] for r in rows if r["status"] == "Verified gemstone variety"}),
                   searchable_alternative_names=len({r["normalized"] for r in rows if r["status"] in
                       {"Verified alternative name", "Verified historical terminology"}}),
                   missing_valid_keywords=len({r["normalized"] for r in rows if r["status"] == "Missing keyword"}),
                   incomplete_definition_or_citation_findings=len(issue_rows),
                   incorrect_results=sum(r["status"] == "Incorrect search result" for r in rows),
                   mandatory_passed=sum(r["classification"] == "mandatory" and r["status"].startswith("Verified") for r in rows),
                   mandatory_total=len(PROBES), statuses=dict(Counter(r["status"] for r in rows)),
                   search_modes={mode: dict(attempts=len(items), found=sum(bool(i["expected_rank"]) for i in items))
                                 for mode in sorted({p["mode"] for p in checks})
                                 for items in [[p for p in checks if p["mode"] == mode]]},
                   sources=source_counts, database_bytes=(out / "production.sqlite").stat().st_size)
    (out / "dictionary_coverage_summary.json").write_text(json.dumps(summary, indent=2) + "\n", encoding="utf8")
    lines = [
        "# Dictionary coverage verification", "",
        "Search probes used the installed APK's DictionaryStore with networking disabled.",
        "Coverage uses independently accepted keywords with available local attribution. Unreviewed source senses and their rights restrictions remain in the row-level reports.",
        "Search visibility and a target spelling are structural evidence. They do not establish scientific equivalence.", "",
    ]
    lines += [f"- {name.replace('_', ' ')} · {summary[name]}" for name in (
        "candidate_rows", "valid_keywords", "searchable_keywords", "verified_keywords", "coverage_percent", "independently_authored_entries",
        "searchable_mineral_profiles", "searchable_gemstone_varieties", "searchable_alternative_names",
        "missing_valid_keywords", "incomplete_definition_or_citation_findings", "incorrect_results",
        "unresolved_rows", "restricted_rows", "mandatory_passed", "mandatory_total")]
    lines += ["", "| Resource | Candidate rows | Verified / valid | Unresolved | Coverage |",
              "|---|---:|---:|---:|---:|"]
    lines += [f'| {row["source"]} | {row["candidate_rows"]} | {row["verified_keywords"]}/{row["valid_keywords"]} | {row["unresolved_rows"]} | {row["coverage_percent"] or "—"} |'
              for row in source_counts]
    (out / "SUMMARY.md").write_text("\n".join(lines) + "\n", encoding="utf8")
    return summary, rows


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", default="adb")
    parser.add_argument("--serial", default="emulator-5580")
    parser.add_argument("--apk", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--private-root", type=Path)
    parser.add_argument("--baseline", type=Path)
    parser.add_argument("--require-pass", action="store_true")
    args = parser.parse_args()
    with ZipFile(args.apk) as apk:
        private_assets = "assets/dictionary_local_facts.jsonl" in apk.namelist()
    if private_assets != bool(args.private_root):
        parser.error("Use --private-root for a private APK and omit it for the standard APK")
    if args.private_root and ".local" not in args.output.resolve().parts:
        parser.error("Private reports must be written under .local")
    if not args.serial.startswith("emulator-"):
        parser.error("Use a dedicated emulator. This audit disables Wi-Fi and cellular networking.")
    args.output.mkdir(parents=True, exist_ok=True)
    offline_commands = (
        ("cmd", "connectivity", "airplane-mode", "enable"),
        ("svc", "wifi", "disable"),
        ("svc", "data", "disable"),
    )
    for _ in range(15):
        for command in offline_commands:
            try:
                android(args.adb, args.serial, "shell", *command)
            except subprocess.CalledProcessError:
                # Some emulator images have no initialized telephony service after boot.
                pass
        try:
            airplane = android(args.adb, args.serial, "shell", "settings", "get", "global", "airplane_mode_on").strip()
            network = android(args.adb, args.serial, "shell", "dumpsys", "connectivity")
            if airplane == "1" and "Active default network: none" in network:
                break
        except subprocess.CalledProcessError:
            pass
        time.sleep(2)
    else:
        raise RuntimeError("Could not verify airplane mode and absence of an active default network")
    android(args.adb, args.serial, "install", "-r", str(args.apk.resolve()))
    android(args.adb, args.serial, "shell", "run-as", PACKAGE, "mkdir", "-p", "files")
    probe_device(args, [{"query": "Diamond"}])
    database = "dictionary-reference-local.sqlite" if args.private_root else "dictionary-reference-public.sqlite"
    snapshot = args.output / "production.sqlite"
    snapshot.write_bytes(android(args.adb, args.serial, "exec-out", "run-as", PACKAGE, "cat",
                                 f"databases/{database}", binary=True))
    terms = load_terms(snapshot)
    if args.private_root:
        with db(args.private_root / "research-integration-v010/gemology.sqlite") as conn:
            tables = [row[0] for row in conn.execute("select name from sqlite_master where type='table' order by name")]
            resource_tables = []
            for table in tables:
                sql_name = table.replace('"', '""')
                row_count = conn.execute(f'SELECT count(*) FROM "{sql_name}"').fetchone()[0]
                resource_tables.append(dict(dataset=table, rows=row_count, term_columns=SCIENCE_FIELDS.get(table, ""),
                    scope="Selected term fields" if table in SCIENCE_FIELDS else "No dictionary term field selected"))
        write_csv(args.output / "resource_table_inventory.csv", resource_tables, ["dataset", "rows", "term_columns", "scope"])
    inventory_rows = list(inventory(args.private_root, terms))
    probes = [p for term in terms.values() for p in variants(term)]
    by_initial = defaultdict(list)
    definition_words = Counter()
    token_sets = {}
    for term in terms.values():
        normalized = key(term["title"])
        if normalized and "a" <= normalized[0] <= "z":
            by_initial[normalized[0].upper()].append(term)
        content = {word for word in key(term["info"]["definition"]).split()
                   if len(word) >= 5 and word.isascii()} - set(normalized.split())
        token_sets[term["id"]] = content
        definition_words.update(content)
    for letter, entries in by_initial.items():
        entries.sort(key=lambda term: (term["title"].translate(str.maketrans("ABCDEFGHIJKLMNOPQRSTUVWXYZ",
                           "abcdefghijklmnopqrstuvwxyz")), term["id"]))
        for index, term in enumerate(entries):
            probes.append(dict(mode="alphabetical pagination", query="", expected=term["id"],
                               letter=letter, offset=index // 20 * 20))
    for identity, words in token_sets.items():
        if words:
            word = min(words, key=lambda w: (definition_words[w], -len(w), w))
            probes.append(dict(mode="definition keyword", query=word, expected=identity))
    requests = [dict(query=r["spelling"][:160]) for r in inventory_rows] + probes
    answers = run_queries(args, requests)
    summary, rows = report(args, terms, inventory_rows, probes, answers)
    if args.baseline:
        saved = json.loads(args.baseline.read_text(encoding="utf8"))
        covered = {(r["normalized"], r["expected_id"]) for r in rows if r["status"].startswith("Verified")}
        losses = []
        for row in saved:
            spelling, identity, required_links = row
            info = terms.get(identity, {}).get("info", {})
            links = {key(name) for name in info.get("related", []) + info.get("profiles", [])}
            if ((spelling, identity) not in covered or not info.get("definition", "").strip()
                    or not set(required_links) <= links):
                losses.append(row)
        (args.output / "baseline_losses.json").write_text(json.dumps(losses, indent=2) + "\n", encoding="utf8")
        if losses and args.require_pass:
            raise SystemExit(f"{len(losses)} verified baseline pairs regressed")
    print(json.dumps({k: v for k, v in summary.items() if k != "sources"}, indent=2), flush=True)
    if args.require_pass and summary["mandatory_passed"] != summary["mandatory_total"]:
        raise SystemExit("Mandatory Android coverage regressed")


if __name__ == "__main__":
    main()
