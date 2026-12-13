"""Validate an existing migrated reference database without opening it for writes."""
import argparse
from contextlib import closing
import json
from pathlib import Path
import sqlite3

from pipeline import open_readonly, validate

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("database", type=Path)
    args = parser.parse_args()
    try:
        with closing(open_readonly(args.database)) as connection:
            result = validate(connection)
    except sqlite3.DatabaseError as error:
        result = {"valid": False, "error": str(error)}
    print(json.dumps(result, indent=2))
    raise SystemExit(0 if result["valid"] else 1)
