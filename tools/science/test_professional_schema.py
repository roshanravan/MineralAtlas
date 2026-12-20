#!/usr/bin/env python3
"""
Production020 SQLite Schema v1 verification suite.
Validates app/src/main/assets/professional/schema_v1.sql against:
- API 26 compatibility (zero json_valid() calls, statement delimiter --@@)
- QA017B Database_Tests (QA-011..QA-015)
- Production019D lossless legacy staging, idempotence, duplicate/collision rollback, 150+ records
- C03 append-only calculation_event & component scope
- C10 cumulative atomic quantity & weight allocation, parcel exhaustion & trade close guards
- C12 opal play-of-color contradiction guard
- Append-only custody, commercial_price, history_event guards
"""
from __future__ import annotations

import hashlib
import json
import pathlib
import sqlite3
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
SCHEMA_PATH = ROOT / "app" / "src" / "main" / "assets" / "professional" / "schema_v1.sql"


def load_schema_db() -> sqlite3.Connection:
    text = SCHEMA_PATH.read_text(encoding="utf-8")
    sql_body = "\n".join(line for line in text.splitlines() if not line.lstrip().startswith("--"))
    assert "json_valid" not in sql_body.lower(), "API 26 SQLite does not guarantee json_valid()"
    statements = [s.strip() for s in text.split("\n--@@\n") if s.strip()]
    db = sqlite3.connect(":memory:")
    db.execute("PRAGMA foreign_keys = ON")
    for stmt in statements:
        db.execute(stmt)
    return db


def stage_legacy_json(db: sqlite3.Connection, raw: str) -> bool:
    records = json.loads(raw, parse_constant=lambda x: (_ for _ in ()).throw(ValueError(x)))
    if not isinstance(records, list):
        raise ValueError("array required")
    seen = set()
    for r in records:
        if not isinstance(r, dict) or not isinstance(r.get("id"), str) or not r["id"].strip() or r["id"] in seen:
            raise ValueError("invalid or duplicate id")
        seen.add(r["id"])
    digest = hashlib.sha256(raw.encode("utf-8")).hexdigest()
    with db:
        if db.execute("SELECT 1 FROM legacy_import WHERE source_sha256 = ?", (digest,)).fetchone():
            return False
        db.execute(
            "INSERT INTO legacy_import(batch_id, source_sha256, raw_json, record_count, imported_at, verified) VALUES(?,?,?,?,?,1)",
            (digest, digest, raw, len(records), "2026-12-20T15:00:00Z"),
        )
        for idx, rec in enumerate(records):
            db.execute(
                "INSERT INTO legacy_dossier(id, batch_id, ordinal, raw_json) VALUES(?,?,?,?)",
                (rec["id"], digest, idx, json.dumps(rec, ensure_ascii=False, allow_nan=False)),
            )
        actual = db.execute("SELECT count(*) FROM legacy_dossier WHERE batch_id = ?", (digest,)).fetchone()[0]
        if actual != len(records):
            raise ValueError("count mismatch")
    return True


class ProfessionalSchemaV1Tests(unittest.TestCase):
    def setUp(self):
        self.db = load_schema_db()
        self.db.executescript(
            """
            INSERT INTO item(id,title,kind,gross_g,created_at,updated_at) VALUES
                ('a','Suite A','set',18.5,'2026-12-20T00:00:00Z','2026-12-20T00:00:00Z'),
                ('b','Suite B','set',9.2,'2026-12-20T00:00:00Z','2026-12-20T00:00:00Z'),
                ('c','Ruby Parcel','parcel',NULL,'2026-12-20T00:00:00Z','2026-12-20T00:00:00Z');
            INSERT INTO component(id,item_id,kind,material,count,weight_ct,weight_basis) VALUES
                ('ca','a','gem','Ruby',1,2.10,'measured'),
                ('cb','b','gem','Sapphire',1,1.85,'measured');
            INSERT INTO attribute(item_id,component_id,field,value,basis) VALUES
                ('a','ca','color','vivid red','observed');
            INSERT INTO party(id,name) VALUES ('p1','Fictitious Dealer A'), ('p2','Fictitious Dealer B');
            INSERT INTO inventory(item_id,sku,quantity,weight_mct) VALUES ('c','SKU-C',15,18400);
            INSERT INTO ownership(id,item_id,party_id,share_bp,effective_from,effective_to) VALUES
                ('o1','a','p1',6000,'2026-01-01',NULL);
            INSERT INTO set_member(set_id,member_id) VALUES ('a','b');
            """
        )

    def tearDown(self):
        self.assertEqual(self.db.execute("PRAGMA integrity_check").fetchone()[0], "ok")
        self.assertEqual(self.db.execute("PRAGMA foreign_key_check").fetchall(), [])
        self.db.close()

    def test_qa017b_five_invariants(self):
        cases = [
            ("QA-011", "UPDATE attribute SET component_id='cb'"),
            ("QA-013", "UPDATE inventory SET quantity=1.5"),
            ("QA-014", "INSERT INTO ownership VALUES ('o2','a','p2',5000,'2026-02-01',NULL)"),
            ("QA-015", "INSERT INTO set_member VALUES ('b','a')"),
        ]
        for label, sql in cases:
            with self.assertRaises(sqlite3.IntegrityError, msg=label):
                self.db.execute(sql)

    def test_c10_allocation_and_parcel_reconciliation(self):
        self.db.execute(
            "INSERT INTO trade(id,kind,direction,party_id,status,currency,created_at) VALUES('t1','memo','outgoing','p1','open','USD','2026-12-20')"
        )
        self.db.execute(
            "INSERT INTO trade_line(id,trade_id,item_id,qty,weight_mct,sale_authorized,agreed_minor) VALUES('l1','t1','c',6,7250,1,500000)"
        )
        # Second outgoing line exceeding remaining weight (18400 - 7250 = 11150) must fail
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute(
                "INSERT INTO trade_line(id,trade_id,item_id,qty,weight_mct,sale_authorized) VALUES('l_over','t1','c',9,11151,1)"
            )
        # Exact remaining fits
        self.db.execute(
            "INSERT INTO trade_line(id,trade_id,item_id,qty,weight_mct,sale_authorized) VALUES('l2','t1','c',9,11150,0)"
        )
        # Sale on unauthorized line l2 must fail
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute(
                "INSERT INTO disposition(id,line_id,kind,qty,weight_mct,occurred_at) VALUES('d_unauth','l2','sale',1,1000,'2026-12-20')"
            )
        # Valid partial sale on l1
        self.db.execute(
            "INSERT INTO disposition(id,line_id,kind,qty,weight_mct,occurred_at) VALUES('d1','l1','sale',2,2500,'2026-12-20')"
        )
        # QA-012 update disposition exceeding line qty fails
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE disposition SET qty=99 WHERE id='d1'")
        # Premature weight exhaustion fails
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute(
                "INSERT INTO disposition(id,line_id,kind,qty,weight_mct,occurred_at) VALUES('d_prem','l1','return',2,4750,'2026-12-20')"
            )
        # Settling unreconciled trade fails
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE trade SET status='settled' WHERE id='t1'")
        # Reconcile both lines completely, then settle succeeds
        self.db.execute(
            "INSERT INTO disposition(id,line_id,kind,qty,weight_mct,occurred_at) VALUES('d2','l1','return',4,4750,'2026-12-20')"
        )
        self.db.execute(
            "INSERT INTO disposition(id,line_id,kind,qty,weight_mct,occurred_at) VALUES('d3','l2','return',9,11150,'2026-12-20')"
        )
        self.db.execute("UPDATE trade SET status='settled' WHERE id='t1'")

    def test_c03_append_only_calculations_and_scope(self):
        self.db.execute(
            "INSERT INTO calculation_event VALUES('e1','a','ca','WeightEstimator','oval-v1','estimated','{\"l\":8.0}','ct','{\"ct\":2.12}','2026-12-20')"
        )
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute(
                "INSERT INTO calculation_event VALUES('e2','a','cb','WeightEstimator','oval-v1','estimated','{}','ct','{}','2026-12-20')"
            )
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE calculation_event SET tool='other' WHERE id='e1'")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("DELETE FROM calculation_event WHERE id='e1'")

    def test_c12_opal_contradiction_guard(self):
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute(
                "INSERT INTO opal_assessment VALUES('op1','a','ca','Opal-A','Solid','Common','N8','Absent','Opaque','Harlequin',NULL,'Unknown',NULL,'Unknown','Unknown','Unknown','No visible damage','Unknown',NULL,'2026-12-20')"
            )
        # Matrix pattern with absent play-of-color IS allowed
        self.db.execute(
            "INSERT INTO opal_assessment VALUES('op2','a','ca','Opal-CT','Matrix','Common','N8','Absent','Opaque',NULL,'Dendritic','Unknown',NULL,'Unknown','Unknown','Unknown','No visible damage','Unknown',NULL,'2026-12-20')"
        )

    def test_append_only_custody_price_history(self):
        self.db.execute(
            "INSERT INTO custody VALUES('cu1','a','p1','2026-12-20','Safe A','in_house')"
        )
        self.db.execute(
            "INSERT INTO commercial_price VALUES('pr1','a','cost',125000,'USD','2026-12-20')"
        )
        self.db.execute(
            "INSERT INTO history_event(item_id,at,domain,action,summary) VALUES('a','2026-12-20','exam','create','Initial record')"
        )
        for sql in [
            "UPDATE custody SET location='Safe B' WHERE id='cu1'",
            "DELETE FROM custody WHERE id='cu1'",
            "UPDATE commercial_price SET amount_minor=1 WHERE id='pr1'",
            "DELETE FROM commercial_price WHERE id='pr1'",
            "UPDATE history_event SET summary='tampered'",
            "DELETE FROM history_event",
        ]:
            with self.assertRaises(sqlite3.IntegrityError, msg=sql):
                self.db.execute(sql)

    def test_legacy_staging_019d_contract(self):
        raw = '[{"id":"d1","gemstones":[{"linkedPlotId":"p1"}],"attachments":[{"filename":"f.jpg"}],"unknownFutureField":42}]'
        self.assertTrue(stage_legacy_json(self.db, raw))
        self.assertFalse(stage_legacy_json(self.db, raw))
        # Collision rollback
        with self.assertRaises(sqlite3.IntegrityError):
            stage_legacy_json(self.db, '[{"id":"d2"},{"id":"d1"}]')
        self.assertEqual(self.db.execute("SELECT count(*) FROM legacy_dossier").fetchone()[0], 1)
        # 150 records (no 100/120 truncation)
        large = json.dumps([{"id": f"bulk_{i}"} for i in range(150)])
        self.assertTrue(stage_legacy_json(self.db, large))
        self.assertEqual(self.db.execute("SELECT count(*) FROM legacy_dossier").fetchone()[0], 151)


if __name__ == "__main__":
    unittest.main(verbosity=2)
