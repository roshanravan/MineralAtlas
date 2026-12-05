"""Validate reviewed Foundation reference assertions and compile deterministic SQLite."""
import argparse
from decimal import Decimal
import json
from pathlib import Path
import re
import sqlite3
from contextlib import closing

ROOT = Path(__file__).resolve().parents[2]
SOURCE = Path(__file__).with_name("foundation") / "reference.json"
ANDROID = ROOT / "app/src/main/res/raw/foundation_reference.json"
ID = re.compile(r"[a-z][a-z0-9.-]{2,80}\Z")
SCHEMA = """
PRAGMA foreign_keys = ON;
PRAGMA user_version = 1;
CREATE TABLE metadata (key TEXT PRIMARY KEY, value TEXT NOT NULL);
CREATE TABLE source (id TEXT PRIMARY KEY, issuer TEXT NOT NULL, edition TEXT NOT NULL, locator TEXT NOT NULL, url TEXT NOT NULL);
CREATE TABLE entity (id TEXT PRIMARY KEY, name TEXT NOT NULL, kind TEXT NOT NULL);
CREATE TABLE alias (entity TEXT REFERENCES entity, name TEXT NOT NULL, PRIMARY KEY(entity,name));
CREATE TABLE relationship (subject TEXT REFERENCES entity, kind TEXT NOT NULL, object TEXT REFERENCES entity,
 source TEXT REFERENCES source, PRIMARY KEY(subject,kind,object));
CREATE TABLE observation (id TEXT PRIMARY KEY, entity TEXT REFERENCES entity, property TEXT NOT NULL,
 unit TEXT NOT NULL, low TEXT, high TEXT, text TEXT, context TEXT NOT NULL, source TEXT REFERENCES source,
 status TEXT NOT NULL, distribution TEXT NOT NULL);
"""

def require(condition, message):
    if not condition:
        raise ValueError(message)

def keyed(rows):
    result = {}
    for row in rows:
        key = row["id"]
        require(ID.fullmatch(key) and key not in result, "Invalid or duplicate ID")
        result[key] = row
    return result

def validate(data):
    require(data["schema"] == 1 and ID.fullmatch(data["revision"]), "Unsupported version")
    entities = keyed(data["entities"])
    sources = keyed(data["sources"])
    for row in sources.values():
        require(row["url"].startswith("https://") and all(row[k].strip() for k in ("issuer","edition","locator")), "Missing provenance")
    for row in entities.values():
        require(row["kind"] in {"species","variety","topic"} and row["name"].strip(), "Invalid entity")
        require(len(set(row["aliases"])) == len(row["aliases"]) and all(a.strip() for a in row["aliases"]), "Invalid aliases")
    seen = set()
    parents = set()
    for row in data["relationships"]:
        a, kind, b = (row[k] for k in ("subject","kind","object"))
        require(a in entities and b in entities and row["source"] in sources and (a,kind,b) not in seen, "Invalid relationship")
        seen.add((a,kind,b))
        if kind == "variety_of":
            require(entities[a]["kind"] == "variety" and entities[b]["kind"] == "species" and a not in parents, "Invalid variety parent")
            parents.add(a)
        else:
            require(kind == "reported_treatment_case" and entities[a]["kind"] == "variety" and entities[b]["kind"] == "topic", "Invalid case relationship")
    require(parents == {e["id"] for e in entities.values() if e["kind"] == "variety"}, "Missing variety parent")
    for row in keyed(data["observations"]).values():
        require(row["entity"] in entities and row["source"] in sources and row["context"].strip() and row["property"].strip(), "Invalid observation")
        require(row["status"] == "reviewed", "Unreviewed evidence")
        if row["unit"] == "text":
            require(row["distribution"] == "original_summary" and row["text"].strip() and "low" not in row and "high" not in row, "Invalid text observation")
        else:
            require(row["unit"] in {"1", "nm"} and row["distribution"] == "public_fact" and "text" not in row, "Invalid numeric observation")
            a, b = (Decimal(row[k]) for k in ("low","high"))
            require(a.is_finite() and b.is_finite() and 0 < a <= b, "Invalid value bounds")
            if row["unit"] == "nm":
                require(row["property"] == "UV–Vis absorption band" and 200 <= a <= b <= 2500,
                        "Invalid spectral marker")
    return data

def canonical(data):
    return (json.dumps(data, sort_keys=True, indent=2, ensure_ascii=False) + "\n").encode("utf-8")

def build(database, data):
    require(not database.exists(), "Build into a new SQLite file")
    with closing(sqlite3.connect(database)) as con, con:
        con.executescript(SCHEMA)
        con.executemany("INSERT INTO metadata VALUES (?,?)", [("revision",data["revision"]),("schema",str(data["schema"]))])
        def insert(table, rows, keys):
            con.executemany(f"INSERT INTO {table} VALUES ({','.join('?' for _ in keys)})",
                [tuple(row.get(k) for k in keys) for row in rows])
        insert("source", data["sources"], ("id","issuer","edition","locator","url"))
        insert("entity", data["entities"], ("id","name","kind"))
        con.executemany("INSERT INTO alias VALUES (?,?)", [(r["id"],a) for r in data["entities"] for a in r["aliases"]])
        insert("relationship", data["relationships"], ("subject","kind","object","source"))
        insert("observation", data["observations"], ("id","entity","property","unit","low","high","text","context","source","status","distribution"))
        require(con.execute("PRAGMA integrity_check").fetchone()==("ok",) and not con.execute("PRAGMA foreign_key_check").fetchall(), "Database integrity failed")

def check_legacy(database, data):
    uri = database.resolve().as_uri() + "?mode=ro&immutable=1"
    with closing(sqlite3.connect(uri, uri=True)) as con:
        for entity in data["entities"]:
            if entity["kind"] != "species":
                continue
            rows = con.execute("SELECT id FROM mineral WHERE name=? COLLATE BINARY", (entity["name"],)).fetchall()
            require(len(rows) == 1, f"Legacy anchor is missing or ambiguous for {entity['id']}")

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--write-android", action="store_true")
    parser.add_argument("--sqlite", type=Path)
    parser.add_argument("--legacy", type=Path, help="Check species anchors against a privately supplied catalog read-only")
    args = parser.parse_args()
    data = validate(json.loads(SOURCE.read_text(encoding="utf-8-sig")))
    if args.legacy:
        check_legacy(args.legacy,data)
    if args.write_android:
        ANDROID.write_bytes(canonical(data))
    require(ANDROID.read_text(encoding="utf8").encode("utf8") == canonical(data), "Generated Android reference is stale")
    if args.sqlite:
        build(args.sqlite,data)
    print(data["revision"], len(data["entities"]),len(data["relationships"]),len(data["observations"]))

if __name__ == "__main__":
    main()
