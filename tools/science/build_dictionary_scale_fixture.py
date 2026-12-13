"""Create a synthetic-only scale fixture from an initialized dictionary schema."""
import argparse
import json
from pathlib import Path
import sqlite3


def fixture(template, output, count):
    with sqlite3.connect(template.resolve().as_uri() + "?mode=ro&immutable=1", uri=True) as source:
        with sqlite3.connect(output) as db:
            source.backup(db)
            start = db.execute("SELECT max(rowid) FROM term").fetchone()[0] or 0
            detail = json.dumps({"definition": "Synthetic benchmark record.", "aliases": [], "related": [],
                                 "profiles": [], "pages": [], "abbreviations": [], "senses": [], "citations": []})
            db.executemany("INSERT INTO term(rowid,id,title,category,status,initial,detail) VALUES(?,?,?,?,?,?,?)",
                ((start + i + 1, f"fixture specimen {i:05}", f"Fixture specimen {i:05}", "Science",
                  "Historical" if i % 2 else "Current", "F", detail) for i in range(count)))
            db.executemany("INSERT INTO lookup(rowid,headword,aliases,related,meaning) VALUES(?,?,?,?,?)",
                ((start + i + 1, f"fixture specimen {i:05}", f"benchmark {i:05}", "", "Synthetic benchmark record")
                 for i in range(count)))
            db.executemany("INSERT INTO name VALUES(?,?)",
                ((f"benchmark {i:05}", f"fixture specimen {i:05}") for i in range(count)))
            db.executemany("INSERT INTO category VALUES(?,?)",
                (("Science", f"fixture specimen {i:05}") for i in range(count)))
            if db.execute("PRAGMA integrity_check").fetchone() != ("ok",):
                raise ValueError("Fixture integrity check failed")
            db.commit()
            db.execute("PRAGMA journal_mode=delete")
    print(f"{count} synthetic entries, {output.stat().st_size} bytes")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("template", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--count", type=int, default=25000)
    args = parser.parse_args()
    if ".local" not in args.output.resolve().parts or args.output.exists():
        parser.error("output must be a new local fixture")
    if args.count < 1:
        parser.error("count must be positive")
    fixture(args.template, args.output, args.count)
