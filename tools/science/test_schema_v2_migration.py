#!/usr/bin/env python3
"""
Isolated Cycle II Final Hardened Schema v1 -> v2 Migration & Full INSERT/UPDATE/DELETE Regression Tests.
Validates every CP138 audit & final hardening requirement against Production020's read-only schema_v1.sql.
"""
from __future__ import annotations

import pathlib
import sqlite3
import unittest

PROD_SCHEMA_V1 = pathlib.Path(__file__).resolve().parents[2] / "app" / "src" / "main" / "assets" / "professional" / "schema_v1.sql"
CYCLE2_SCHEMA_V2 = pathlib.Path(__file__).resolve().parents[2] / "app" / "src" / "main" / "assets" / "professional" / "schema_v2_upgrade.sql"


def exec_delimited(db: sqlite3.Connection, path: pathlib.Path) -> None:
    text = path.read_text(encoding="utf-8")
    sql_body = "\n".join(ln for ln in text.splitlines() if not ln.lstrip().startswith("--"))
    assert "json_valid" not in sql_body.lower(), f"API 26 violation: json_valid() found in {path.name}"
    for stmt in [s.strip() for s in text.split("\n--@@\n") if s.strip()]:
        db.execute(stmt)


class Cycle2FinalHardenedSchemaTests(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.db.execute("PRAGMA foreign_keys = ON")
        exec_delimited(self.db, PROD_SCHEMA_V1)
        self.db.executescript(
            """
            INSERT INTO meta VALUES('schema_version', '1');
            INSERT INTO item(id,title,kind,gross_g,created_at,updated_at) VALUES
                ('it1','Fictitious Ruby Ring','jewelry',6.4,'2026-12-20','2026-12-20'),
                ('it2','Fictitious Sapphire Pendant','jewelry',4.1,'2026-12-20','2026-12-20');
            INSERT INTO component(id,item_id,kind,material,count,weight_ct,weight_basis) VALUES
                ('c1','it1','gem','Ruby',1,2.50,'measured'),
                ('c2','it2','gem','Sapphire',1,1.80,'measured');
            INSERT INTO party VALUES ('p_seller','Synthetic Seller LLC'), ('p_buyer','Synthetic Buyer Corp'), ('p_broker','Synthetic Broker Co');
            INSERT INTO trade(id,kind,direction,party_id,status,currency,created_at) VALUES
                ('tr1','memo','outgoing','p_buyer','open','USD','2026-12-20');
            INSERT INTO lab_report VALUES
                ('rep_a','it1','c1','Lab Alpha','A-001','2026-10-01',NULL,1),
                ('rep_b','it1','c1','Lab Beta','B-002','2026-11-15',NULL,1),
                ('rep_other','it2','c2','Lab Gamma','G-999','2026-11-20',NULL,1);
            """
        )
        exec_delimited(self.db, CYCLE2_SCHEMA_V2)

    def tearDown(self):
        self.assertEqual(self.db.execute("PRAGMA integrity_check").fetchone()[0], "ok")
        self.assertEqual(self.db.execute("PRAGMA foreign_key_check").fetchall(), [])
        self.db.close()

    def test_gap1_brokerage_insert_settled_split_delete_and_evidence_reconciliation(self):
        # GAP 1: Direct INSERT into 'settled' status MUST FAIL
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO brokerage_deal VALUES('d_bad','it1','tr1','p_seller','p_buyer','p_broker','brokerage_mandate',2000000,'USD',2,'flat',500,100000,NULL,'seller','settled',1,1,1,'2026-12-20')")
        # Valid active deal expecting 100,000 minor settlement evidence
        self.db.execute("INSERT INTO brokerage_deal VALUES('d1','it1','tr1','p_seller','p_buyer','p_broker','brokerage_mandate',2000000,'USD',2,'flat',500,100000,NULL,'seller','active',1,1,1,'2026-12-20')")
        self.db.execute("INSERT INTO brokerage_split VALUES('s1','d1','p_broker',6000)")
        self.db.execute("INSERT INTO brokerage_split VALUES('s2','d1','p_seller',4000)")
        # Unreconciled evidence amount (50000 != 100000) -> settle MUST FAIL
        self.db.execute("INSERT INTO brokerage_settlement_evidence VALUES('ev1','d1','wire_receipt','WIRE-1',50000,'USD','2026-12-20')")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE brokerage_deal SET status='settled' WHERE id='d1'")
        # Wrong currency evidence -> MUST FAIL
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO brokerage_settlement_evidence VALUES('ev_eur','d1','wire_receipt','WIRE-E',50000,'EUR','2026-12-20')")
        # Add remaining 50000 evidence -> settle SUCCEEDS
        self.db.execute("INSERT INTO brokerage_settlement_evidence VALUES('ev2','d1','wire_receipt','WIRE-2',50000,'USD','2026-12-20')")
        self.db.execute("UPDATE brokerage_deal SET status='settled' WHERE id='d1'")
        # Settled deal immutability & split/deal DELETE guards
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("DELETE FROM brokerage_split WHERE id='s1'")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("DELETE FROM brokerage_deal WHERE id='d1'")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE brokerage_deal SET status='active' WHERE id='d1'")

    def test_gap2_and_gap4_kyc_insert_reviewed_blocked_structured_codes_only_and_delete_guards(self):
        # GAP 2: Direct INSERT into 'user_reviewed' status MUST FAIL
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO kyc_dossier VALUES('k_bad','p_buyer','GENERIC_INTL','business','unassessed','user_reviewed','vault:kyc_party_001','2027-06-01',1,'2026-12-20')")
        # GAP 4: Free-text/invalid jurisdiction_code rejected; no arbitrary free-text columns exist
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO kyc_dossier VALUES('k_txt','p_buyer','John Doe 123-45-6789','business','unassessed','incomplete','vault:kyc_party_001','2027-06-01',1,'2026-12-20')")
        cols = {row[1] for row in self.db.execute("PRAGMA table_info(kyc_checklist_item)").fetchall()}
        self.assertNotIn("label", cols)
        self.assertNotIn("notes", cols)
        # Valid dossier + verified item with vault ref -> user_reviewed succeeds
        self.db.execute("INSERT INTO kyc_dossier VALUES('k1','p_buyer','GENERIC_INTL','business','unassessed','incomplete','vault:kyc_party_001','2027-06-01',1,'2026-12-20')")
        # Vaultless verified item blocked
        self.db.execute("INSERT INTO kyc_checklist_item VALUES('ci1','k1','ID_VERIFY','documented','verified_by_user',NULL,NULL,'2026-12-20')")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE kyc_dossier SET checklist_status='user_reviewed' WHERE id='k1'")
        # Attach validated evidence vault ref -> review succeeds
        self.db.execute("UPDATE kyc_checklist_item SET evidence_vault_ref='vault:ev_id_doc_001' WHERE id='ci1'")
        self.db.execute("UPDATE kyc_dossier SET checklist_status='user_reviewed' WHERE id='k1'")
        # Downgrading or deleting verified item while dossier is user_reviewed MUST FAIL
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE kyc_checklist_item SET state='pending' WHERE id='ci1'")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("DELETE FROM kyc_checklist_item WHERE id='ci1'")

    def test_gap3_and_gap6_exposure_paid_balance_zero_and_partial_memo_conversion_guards(self):
        # GAP 3: Direct INSERT into 'paid' status MUST FAIL
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO credit_exposure VALUES('e_bad','p_buyer','tr1','invoice',NULL,100000,'USD',2,'2026-12-01','2026-12-31','paid',1,'2026-12-01')")
        # Valid open invoice with 100,000 principal and only 40,000 paid
        self.db.execute("INSERT INTO credit_exposure VALUES('inv1','p_buyer','tr1','invoice',NULL,100000,'USD',2,'2026-12-01','2026-12-31','open',1,'2026-12-01')")
        self.db.execute("INSERT INTO credit_payment VALUES('pay1','inv1',40000,'USD','2026-12-10','WIRE-1')")
        # Marking 'paid' while 60,000 balance remains MUST FAIL
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("UPDATE credit_exposure SET status='paid', version=2 WHERE id='inv1'")
        # Deleting exposure with recorded payment MUST FAIL
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("DELETE FROM credit_exposure WHERE id='inv1'")
        # Pay remaining 60,000 -> marking 'paid' SUCCEEDS
        self.db.execute("INSERT INTO credit_payment VALUES('pay2','inv1',60000,'USD','2026-12-15','WIRE-2')")
        self.db.execute("UPDATE credit_exposure SET status='paid', version=2 WHERE id='inv1'")

        # GAP 6: Partial memo-to-invoice conversion link guards
        self.db.execute("INSERT INTO credit_exposure VALUES('m1','p_buyer','tr1','memo',NULL,200000,'USD',2,'2026-12-01',NULL,'memo_open',1,'2026-12-01')")
        self.db.execute("INSERT INTO credit_exposure VALUES('inv_p1','p_buyer','tr1','invoice','m1',60000,'USD',2,'2026-12-05','2027-01-04','open',1,'2026-12-05')")
        self.db.execute("INSERT INTO memo_conversion_link VALUES('mc1','m1','inv_p1',60000,'2026-12-05')")
        self.db.execute("UPDATE credit_exposure SET status='memo_partially_converted', version=2 WHERE id='m1'")
        # Excess second conversion (150000 + 60000 = 210000 > 200000) MUST FAIL
        self.db.execute("INSERT INTO credit_exposure VALUES('inv_p2','p_buyer','tr1','invoice','m1',150000,'USD',2,'2026-12-06','2027-01-05','open',1,'2026-12-06')")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO memo_conversion_link VALUES('mc2','m1','inv_p2',150000,'2026-12-06')")

    def test_gap5_multilab_delete_and_membership_guards(self):
        self.db.execute("INSERT INTO lab_report_structured VALUES('rep_a','lab alpha','a-001',1,'original',NULL,'colored_stone',2.50,'8.1x6.9x4.7','{}','System A','2026-12-20')")
        self.db.execute("INSERT INTO lab_report_structured VALUES('rep_b','lab beta','b-002',1,'original',NULL,'colored_stone',2.52,'8.1x6.9x4.8','{}','System B','2026-12-20')")
        self.db.execute("INSERT INTO lab_comparison_session VALUES('cmp1','it1','c1','{}','{}','2026-12-20')")
        self.db.execute("INSERT INTO lab_comparison_member VALUES('cmp1','rep_a')")
        self.db.execute("INSERT INTO lab_comparison_member VALUES('cmp1','rep_b')")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("DELETE FROM lab_report_structured WHERE report_id='rep_a'")
        with self.assertRaises(sqlite3.IntegrityError):
            self.db.execute("INSERT INTO lab_comparison_member VALUES('cmp1','rep_other')")


if __name__ == "__main__":
    unittest.main(verbosity=2)

