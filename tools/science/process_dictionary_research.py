"""Resume private source extraction and reconciliation without exporting protected text."""
import argparse
from collections import Counter, defaultdict
import hashlib
import json
import math
from pathlib import Path
import re
import sqlite3
import unicodedata


def key(text):
    folded = unicodedata.normalize("NFKC", text).casefold().replace("’", "'").replace("\u00ad", "")
    return " ".join(folded.strip(' .“”"').split())


def positioned_entries(page):
    lines = defaultdict(list)

    def collect(text, matrix, position, font, size):
        text = text.strip()
        effective_size = size * math.hypot(position[0], position[1])
        if not text or not font or not 7 <= effective_size <= 14:
            return
        x, y = position[4:6]
        if 37 <= y <= 679 and 30 <= x <= 520:
            lines[x >= 275, round(y, 1)].append((x, "bold" in font.get("/BaseFont", "").lower(), text))

    page.extract_text(visitor_text=collect)
    entries = []
    current = None
    for (right, _), fragments in sorted(lines.items(), key=lambda item: (item[0][0], -item[0][1])):
        fragments.sort(key=lambda item: item[0])
        margin = 284 if right else 36
        leading = []
        for _, bold, text in fragments:
            if not bold:
                break
            leading.append(text)
            if ";" in text:
                break
        joined = " ".join(leading).replace(" ;", ";")
        match = re.match(r"^([^;]{1,180});", joined)
        line = " ".join(text for _, _, text in fragments)
        if match and abs(fragments[0][0] - margin) <= 8:
            current = [match[1].strip(), [line.partition(";")[2].strip()]]
            entries.append(current)
        elif current is not None:
            current[1].append(line)
    return [(title, " ".join(body).strip()) for title, body in entries]


def readonly(path):
    return sqlite3.connect(path.resolve().as_uri() + "?mode=ro&immutable=1", uri=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("pdf", "staging", "legacy", "checkpoint", "report"):
        parser.add_argument(name, type=Path)
    parser.add_argument("--batch", type=int, default=30)
    args = parser.parse_args()
    if not all(".local" in path.resolve().parts for path in (args.checkpoint, args.report)):
        parser.error("research checkpoints and reports must stay under .local")
    if args.batch < 1:
        parser.error("batch size must be positive")
    from PyPDF2 import PdfReader

    def digest(path):
        with path.open("rb") as stream:
            return hashlib.file_digest(stream, "sha256").hexdigest()

    fingerprints = json.dumps(["layout-v2", digest(args.pdf), digest(args.staging), digest(args.legacy)])
    db = sqlite3.connect(args.checkpoint)
    db.executescript("""
        CREATE TABLE IF NOT EXISTS manifest(id INTEGER PRIMARY KEY CHECK(id=1), fingerprints TEXT NOT NULL);
        CREATE TABLE IF NOT EXISTS page_done(page INTEGER PRIMARY KEY, count INTEGER NOT NULL);
        CREATE TABLE IF NOT EXISTS recovered(page INTEGER, ordinal INTEGER, headword TEXT, normalized TEXT,
            body TEXT, PRIMARY KEY(page,ordinal));
        CREATE TABLE IF NOT EXISTS decision(edition TEXT, source_id INTEGER, source_page INTEGER, end_page INTEGER,
            normalized TEXT, action TEXT, priority TEXT, PRIMARY KEY(edition, source_id));
        CREATE TABLE IF NOT EXISTS edge(edition TEXT, source_id INTEGER, kind TEXT, target TEXT, status TEXT,
            PRIMARY KEY(edition,source_id,kind,target));
    """)
    previous = db.execute("SELECT fingerprints FROM manifest").fetchone()
    if previous and previous[0] != fingerprints:
        parser.error("input changed; use a new checkpoint")
    with db:
        db.execute("INSERT OR IGNORE INTO manifest VALUES(1,?)", (fingerprints,))
    complete = {p for p, in db.execute("SELECT page FROM page_done")}
    pdf = PdfReader(args.pdf)
    for start in range(11, 941, args.batch):
        batch = []
        for page in range(start, min(941, start + args.batch)):
            if page not in complete:
                batch.append((page, positioned_entries(pdf.pages[page-1])))
        if batch:
            with db:
                for page, entries in batch:
                    db.executemany("INSERT INTO recovered VALUES(?,?,?,?,?)",
                        ((page, ordinal, title, key(title), body) for ordinal, (title, body) in enumerate(entries, 1)))
                    db.execute("INSERT INTO page_done VALUES(?,?)", (page, len(entries)))

    stage = readonly(args.staging)
    legacy = readonly(args.legacy)
    names = defaultdict(set)
    for mineral_id, name in legacy.execute("SELECT id,name FROM mineral"):
        if name:
            names[key(name)].add(mineral_id)
    for mineral_id, name in legacy.execute("SELECT mineral_id,name FROM alternate_name"):
        if name:
            names[key(name)].add(mineral_id)
    if not db.execute("SELECT 1 FROM recovered LIMIT 1").fetchone():
        raise ValueError("The layout extractor found no boundaries")
    collected = []
    for edition, table in (("shipley-original", "entries"), ("shipley-fourth", "edition4_candidates"), ("danai-third", "danai_entries")):
        for source_id, title, begin, end, body in stage.execute(f"SELECT id,headword,page_start,page_end,source_text FROM {table} ORDER BY id"):
            collected.append((edition, source_id, begin, end, title, body))
    by_title = defaultdict(list)
    for edition, source_id, _, _, title, _ in collected:
        by_title[key(title)].append((edition, source_id))
    staged = Counter((page, key(title)) for edition, _, page, _, title, _ in collected if edition == "danai-third")
    recovered = []
    for rowid, page, title, body in db.execute("SELECT rowid,page,headword,body FROM recovered ORDER BY page,ordinal"):
        lookup = (page, key(title))
        if staged[lookup]:
            staged[lookup] -= 1
        else:
            recovered.append(("danai-layout-recovery", rowid, page, page, title, body))

    fingerprints_seen = set()
    actions = []
    edges = []
    reference = re.compile(r"^\s*(?:(?:see(?: also)?|same as)\s+|[→®]\s*)([^.!?;\n]{1,120})", re.I)
    alias_pattern = re.compile(r"\b(?:also (?:called|known as)|synonym(?: for| of)?)\s+([^.!?;]{1,90})", re.I)
    abbreviation_pattern = re.compile(r"^\s*(?:abbreviation(?: for| of)?|stands for)\s+([^.!?;]{1,90})", re.I)
    for edition, source_id, page, end, title, body in collected + recovered:
        normalized = key(title)
        cleaned = " ".join((body or "").split())
        identity = (edition, normalized, hashlib.sha256(cleaned.encode()).digest())
        if not normalized or re.fullmatch(r"(?:table|figure|fig\.)\s*\d+", normalized):
            action = "exclude obvious artifact"
        elif not cleaned or page > end:
            action = "review incomplete boundary"
        elif identity in fingerprints_seen:
            action = "same-edition duplicate text candidate"
        elif edition == "danai-layout-recovery":
            action = "review recovered boundary"
        else:
            action = "review scientific meaning and rights"
        fingerprints_seen.add(identity)
        mineral_ids = names[normalized]
        actions.append((edition, source_id, page, end, normalized, action,
                        "mineral identity candidate" if mineral_ids else "general"))
        if len(mineral_ids) == 1:
            edges.append((edition, source_id, "mineral", str(next(iter(mineral_ids))), "unique name candidate"))
        for kind, pattern in (("reference", reference), ("alias", alias_pattern), ("abbreviation", abbreviation_pattern)):
            for match in pattern.finditer(cleaned):
                target = key(match[1])
                candidates = {(e, i) for e, i in by_title[target] if (e, i) != (edition, source_id)}
                if len(candidates) == 1:
                    e, i = next(iter(candidates))
                    edges.append((edition, source_id, kind, f"{e}:{i}", "unique explicit target candidate"))
                else:
                    edges.append((edition, source_id, kind, target, "ambiguous or unavailable"))
    edges = sorted(set(edges))
    with db:
        db.execute("DELETE FROM edge")
        db.executemany("INSERT OR REPLACE INTO decision VALUES(?,?,?,?,?,?,?)", actions)
        db.executemany("INSERT OR REPLACE INTO edge VALUES(?,?,?,?,?)", edges)
    if db.execute("PRAGMA integrity_check").fetchone() != ("ok",):
        raise ValueError("checkpoint integrity failed")
    summary = {
        "source_rows_processed": len(collected), "pages_completed": db.execute("SELECT count(*) FROM page_done").fetchone()[0],
        "layout_boundaries_detected": db.execute("SELECT count(*) FROM recovered").fetchone()[0],
        "additional_page_headword_occurrences": len(recovered), "research_decisions": dict(Counter(r[5] for r in actions)),
        "relationship_candidates": dict(Counter(row[4] for row in edges)),
        "relationship_types": dict(Counter(row[2] for row in edges)), "research_rows_reviewed_for_publication": 0,
    }
    args.report.write_text(json.dumps(summary, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(summary))
    for connection in (db, stage, legacy):
        connection.close()


if __name__ == "__main__":
    main()
