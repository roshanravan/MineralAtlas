"""Audit and migrate read-only Pocket Minerals inputs."""
import argparse
from collections import Counter, defaultdict
from contextlib import closing
import hashlib
from io import BytesIO
import json
import math
from pathlib import Path
import re
import sqlite3
import tempfile
import warnings

KEYS = {
    "dbo_Minerals": "MineralID", "dbo_Varieties": "VarietyID",
    "dbo_CrystalClasses": "CrystalClassID", "dbo_Strunz": "StrunzID",
    "dbo_Elements": "ElementID", "dbo_Lusters": "Lusterid",
}
RANGES = {
    "hardness": ("HardnessMin", "HardnessMax", 1, 10),
    "density": ("DensityMin", "DensityMax", 0, math.inf),
    "ri_a": ("RIa", "RIa2", 0, math.inf),
    "ri_b": ("RIb", "RIb2", 0, math.inf),
    "ri_c": ("RIc", "RIc2", 0, math.inf),
}


def open_readonly(path):
    connection = sqlite3.connect(path.resolve().as_uri() + "?mode=ro&immutable=1", uri=True)
    connection.row_factory = sqlite3.Row
    return connection


def digest(data):
    return hashlib.sha256(data).hexdigest()


def clean(value):
    if value is None:
        return None
    return " ".join(str(value).split()) or None


def formula_display(value):
    # Only format unambiguous stoichiometric integers. Preserve uncertain notation.
    value = clean(value)
    if value is None:
        return None
    if not re.fullmatch(r"(?:[A-Z][a-z]?|\(|\)|\[|\]|\d+|[·. ])+", value):
        return value
    if re.search(r"\d\.\d", value):
        return value
    return re.sub(r"(?<=[A-Za-z)\]])\d+", lambda m: m[0].translate(
        str.maketrans("0123456789", "₀₁₂₃₄₅₆₇₈₉")), value)


def photos(folder):
    if folder is None:
        return {}, {}
    from PIL import Image
    inventory = {}
    groups = defaultdict(list)
    for path in sorted(folder.rglob("*")):
        if path.suffix.lower() not in {".jpeg", ".jpg"} or not path.is_file():
            continue
        key = path.stem.casefold()
        if key in inventory:
            raise ValueError(f"Ambiguous photo ID: {key}")
        data = path.read_bytes()
        checksum = digest(data)
        width = height = None
        readable = False
        try:
            with warnings.catch_warnings():
                warnings.simplefilter("error")
                with Image.open(BytesIO(data)) as image:
                    width, height = image.size
                    image.verify()
                with Image.open(BytesIO(data)) as image:
                    image.load()
                    readable = image.format == "JPEG"
        except (OSError, ValueError, SyntaxError, Warning, Image.DecompressionBombError):
            pass
        filename = path.relative_to(folder).as_posix()
        inventory[key] = (key, filename, checksum, width, height, int(readable), None)
        groups[checksum].append(filename)
    return inventory, {key: names for key, names in groups.items() if len(names) > 1}


def read_source(path):
    with closing(open_readonly(path)) as connection:
        integrity = [row[0] for row in connection.execute("PRAGMA integrity_check")]
        schema = {}
        tables = {}
        for name, ddl in connection.execute(
            "SELECT name, sql FROM sqlite_master WHERE type='table' ORDER BY name"
        ):
            quoted = '"' + name.replace('"', '""') + '"'
            columns = [dict(row) for row in connection.execute(f"PRAGMA table_info({quoted})")]
            rows = [dict(row) for row in connection.execute(f"SELECT rowid AS source_row, * FROM {quoted} ORDER BY rowid")]
            key = KEYS.get(name)
            counts = Counter(row[key] for row in rows) if key else Counter()
            payloads = Counter(json.dumps({k: v for k, v in row.items() if k not in {key, "source_row"}},
                                          sort_keys=True) for row in rows)
            schema[name] = {
                "ddl": ddl, "columns": columns, "rows": len(rows), "candidate_key": key,
                "indexes": [dict(row) for row in connection.execute(f"PRAGMA index_list({quoted})")],
                "foreign_keys": [dict(row) for row in connection.execute(f"PRAGMA foreign_key_list({quoted})")],
                "duplicate_keys": {k: n for k, n in counts.items() if k is not None and n > 1},
                "null_keys": counts[None], "duplicate_payload_rows": sum(n - 1 for n in payloads.values()),
                "duplicate_symbols": {symbol: n for symbol, n in Counter(
                    clean(r["Symbol"]) for r in rows).items() if n > 1} if name == "dbo_Elements" else {},
                "storage_types": {c["name"]: dict(Counter(type(r[c["name"]]).__name__ for r in rows)) for c in columns},
                "missing_values": {c["name"]: sum(clean(r[c["name"]]) is None for r in rows) for c in columns},
            }
            tables[name] = rows
    return tables, {"integrity": integrity, "tables": schema, "source_sha256": digest(path.read_bytes())}


def resolve(value, ids, issues, field, row_id):
    if value is None or value in ids:
        return value
    issues[field].append({"id": row_id, "value": value})
    return None


def normalize_range(row, key, issues):
    low_key, high_key, minimum, maximum = RANGES[key]
    values = []
    for column in (low_key, high_key):
        value = row[column]
        if value is not None and (
            not isinstance(value, (int, float)) or not math.isfinite(value)
            or not minimum <= value <= maximum or (minimum == 0 and value == 0)
        ):
            issues[key].append({"id": row["MineralID"], "column": column, "value": value})
            value = None
        if key == "density" and value is not None and value > 30:
            issues["density_scale_review"].append({"id": row["MineralID"], "column": column, "value": value})
        values.append(value)
    low, high = values
    if low is not None and high is not None and low > high:
        issues[key].append({"id": row["MineralID"], "reversed": values})
        return None, None
    return low, high


def prepare(tables, inventory):
    data = defaultdict(list)
    issues = defaultdict(list)
    data["classification"] = [(r["StrunzID"], clean(r["Description"])) for r in tables["dbo_Strunz"]]
    data["crystal_class"] = [(r["CrystalClassID"], clean(r["UnitCellType"]), clean(r["CrystalClass"]),
                              clean(r["SpaceGroup"])) for r in tables["dbo_CrystalClasses"]]
    data["element"] = [(r["ElementID"], clean(r["Name"]), clean(r["Symbol"])) for r in tables["dbo_Elements"]]
    data["luster"] = [(r["Lusterid"], clean(r["Describe"])) for r in tables["dbo_Lusters"]]
    data["photo"] = list(inventory.values())
    classes = {row[0] for row in data["classification"]}
    crystals = {row[0] for row in data["crystal_class"]}
    minerals = tables["dbo_Minerals"]
    ids = {row["MineralID"] for row in minerals}
    aliases = defaultdict(list)
    for row in tables["dbo_Varieties"]:
        mineral_id = resolve(row["MineralID"], ids, issues, "variety_mineral", row["VarietyID"])
        name = clean(row["VarietyName"])
        data["alternate_name"].append((row["VarietyID"], mineral_id, name, clean(row["OfficialName"]), "legacy variety"))
        if mineral_id is not None and name:
            aliases[mineral_id].append(name)

    references = Counter()
    for row in minerals:
        rid = row["MineralID"]
        name, formula, group, locality, photo = (
            clean(row[key]) for key in ("MineralName", "Formula", "MineralGroup", "TypeLocal", "TitleImageID")
        )
        if name is None:
            issues["missing_name"].append(rid)
        if formula and "\ufffd" in formula:
            issues["formula_replacement_character"].append(rid)
        classification = resolve(clean(row["StrunzID"]), classes, issues, "strunz", rid)
        crystal = resolve(row["CrystalClassID"], crystals, issues, "crystal", rid)
        description = "\n\n".join(filter(None, (clean(row["CommentI"]), clean(row["CommentII"])))) or None
        data["mineral"].append((rid, name, row["Formula"], formula_display(formula), classification,
                                crystal, group, clean(row["NameOrigin"]), description, None))
        if locality:
            data["locality"].append((rid, locality))
        data["physical"].append((rid, *normalize_range(row, "hardness", issues),
                                *normalize_range(row, "density", issues),
                                *(clean(row[key]) for key in ("Luster", "Cleavage", "Tenacity", "Streak", "Color", "Opacity"))))
        data["optical"].append((rid, clean(row["OpticalType"]), clean(row["Sign"]),
                               *(value for key in ("ri_a", "ri_b", "ri_c") for value in normalize_range(row, key, issues))))
        data["crystallography"].append((rid, clean(row["Habit"]), clean(row["Twinning"]),
                                        clean(row["SpaceGroup"]), row["ALength"], row["BLength"], row["CLength"]))
        data["mineral_search"].append((rid, name, formula, " ".join(aliases[rid]),
                                       " ".join(filter(None, (group, classification, locality)))))
        if photo:
            photo = photo.casefold()
            references[photo] += 1
            if photo in inventory:
                data["mineral_photo"].append((rid, photo))

    data["mineral_group"] = [(name,) for name in sorted({r[6] for r in data["mineral"] if r[6]})]
    data["raw_record"] = [(name, row["source_row"], json.dumps(
        {k: v for k, v in row.items() if k != "source_row"}, ensure_ascii=False, sort_keys=True))
        for name, rows in tables.items() for row in rows]
    return data, issues, references


def reconcile(folder, tables):
    report = {}
    for filename in ("CC.txt", "Elements.txt", "Luster.txt", "PREFS.txt", "GPSLOG.TXT", "USER MANUAL PRO 1.1.txt"):
        path = folder / filename
        if path.is_file():
            payload = path.read_bytes()
            report[filename] = {"bytes": len(payload), "nonblank_lines": sum(bool(line.strip()) for line in payload.splitlines())}
    luster_path = folder / "Luster.txt"
    if luster_path.is_file():
        lines = luster_path.read_text(encoding="utf-8-sig").splitlines()
        txt = {int(key): clean(label) for key, label in zip(lines[::2], lines[1::2])}
        db = {r["Lusterid"]: clean(r["Describe"]) for r in tables["dbo_Lusters"]}
        report["Luster.txt"].update(entries=len(txt), text_only_ids=sorted(txt.keys() - db.keys()),
                                    database_only_ids=sorted(db.keys() - txt.keys()),
                                    differing_labels=sorted(k for k in txt.keys() & db.keys() if txt[k] != db[k]))
    crystal_path = folder / "CC.txt"
    if crystal_path.is_file():
        lines = crystal_path.read_text(encoding="utf-8-sig").splitlines()
        txt = {int(key): (clean(system), clean(group))
               for key, system, group in zip(lines[::3], lines[1::3], lines[2::3])}
        db = {r["CrystalClassID"]: (clean(r["UnitCellType"]), clean(r["CrystalClass"]))
              for r in tables["dbo_CrystalClasses"]}
        report["CC.txt"].update(entries=len(txt), text_only_ids=sorted(txt.keys() - db.keys()),
                                database_only_ids=sorted(db.keys() - txt.keys()),
                                differing_labels=sorted(k for k in txt.keys() & db.keys() if txt[k] != db[k]))
    element_path = folder / "Elements.txt"
    if element_path.is_file():
        txt = dict((symbol, clean(label)) for symbol, label in re.findall(
            r"^([A-Z][a-z]?)\s+\.\s*\.\s*\.\s*(.+)$",
            element_path.read_text(encoding="utf-8-sig"), re.MULTILINE))
        db = {clean(r["Symbol"]): clean(r["Name"]) for r in tables["dbo_Elements"]}
        report["Elements.txt"].update(entries=len(txt), text_only_symbols=sorted(txt.keys() - db.keys()),
                                      database_only_symbols=sorted(db.keys() - txt.keys()),
                                      differing_labels=sorted(k for k in txt.keys() & db.keys() if txt[k] != db[k]))
    return report


def validate(connection):
    integrity = [r[0] for r in connection.execute("PRAGMA integrity_check")]
    foreign_keys = [list(r) for r in connection.execute("PRAGMA foreign_key_check")]
    mineral_count = connection.execute("SELECT count(*) FROM mineral").fetchone()[0]
    search_count = connection.execute("SELECT count(*) FROM mineral_search").fetchone()[0]
    unindexed = connection.execute(
        "SELECT id FROM mineral EXCEPT SELECT docid FROM mineral_search").fetchall()
    versions = connection.execute("PRAGMA user_version").fetchone()[0]
    return {"valid": integrity == ["ok"] and not foreign_keys and versions == 1
            and mineral_count == search_count and not unindexed,
            "integrity": integrity, "foreign_key_errors": foreign_keys, "schema_version": versions,
            "mineral_count": mineral_count, "search_count": search_count,
            "unindexed_ids": [r[0] for r in unindexed]}


def write_database(output, data, report):
    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=output.parent) as directory:
        pending = Path(directory) / "science.sqlite"
        with closing(sqlite3.connect(pending)) as connection, connection:
            connection.execute("PRAGMA foreign_keys=ON")
            connection.executescript(Path(__file__).with_name("schema.sql").read_text(encoding="utf-8"))
            connection.executemany("INSERT INTO metadata VALUES (?, ?)", (
                ("database_version", "1"), ("source_sha256", report["source_sha256"]),
                ("source", "Pocket Minerals SQLite")))
            for table in (
                "classification", "crystal_class", "element", "luster", "mineral_group",
                "mineral", "alternate_name", "locality", "physical", "optical", "crystallography",
                "photo", "mineral_photo", "raw_record", "mineral_search"
            ):
                rows = data[table]
                if rows:
                    markers = ", ".join("?" for _ in rows[0])
                    target = "mineral_search(docid,name,formula,alternate_names,search_context)" if table == "mineral_search" else table
                    connection.executemany(f"INSERT INTO {target} VALUES ({markers})", rows)
            result = validate(connection)
            if not result["valid"]:
                raise ValueError(result)
        pending.replace(output)
    return result


def run(source, photo_folder=None, text_folder=None, output=None):
    tables, report = read_source(source)
    inventory, duplicates = photos(photo_folder)
    data, issues, refs = prepare(tables, inventory)
    invalid = (report["integrity"] != ["ok"] or any(
        report["tables"][name]["duplicate_keys"] or report["tables"][name]["null_keys"] for name in KEYS))
    report.update({
        "photos": {"audited": photo_folder is not None, "files": len(inventory), "references": sum(refs.values()),
                   "distinct_references": len(refs), "matched": len(refs.keys() & inventory.keys()),
                   "missing": sorted(refs.keys() - inventory.keys()) if photo_folder is not None else [],
                   "orphaned": sorted(inventory.keys() - refs.keys()),
                   "unreadable": sorted(key for key, value in inventory.items() if not value[5]),
                   "exact_duplicate_groups": duplicates},
        "review": dict(issues),
        "supporting_text": reconcile(text_folder, tables) if text_folder else {},
        "source_valid_for_migration": not invalid,
    })
    if output and not invalid:
        if output.resolve() == source.resolve():
            raise ValueError("Output must be separate from the legacy source")
        report["validation"] = write_database(output, data, report)
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("--photos", type=Path)
    parser.add_argument("--text", type=Path)
    parser.add_argument("--output", type=Path)
    parser.add_argument("--report", type=Path, required=True)
    args = parser.parse_args()
    paths = [path.resolve() for path in (args.source, args.output, args.report) if path]
    if len(set(paths)) != len(paths):
        parser.error("Source, output and report must be different files")
    for folder in (args.photos, args.text):
        if folder is not None and not folder.is_dir():
            parser.error(f"Directory does not exist: {folder}")
    report = run(args.source, args.photos, args.text, args.output)
    args.report.parent.mkdir(parents=True, exist_ok=True)
    args.report.write_text(json.dumps(report, indent=2, ensure_ascii=False, sort_keys=True) + "\n", encoding="utf-8")
    return 0 if report["source_valid_for_migration"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
