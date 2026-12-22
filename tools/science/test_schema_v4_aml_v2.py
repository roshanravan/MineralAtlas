import hashlib
import json
import pathlib
import re
import sqlite3
import tempfile
import unittest

REPO_ROOT = pathlib.Path(__file__).resolve().parents[2]
PROF_DIR = REPO_ROOT / "app" / "src" / "main" / "assets" / "professional"
DELIM = re.compile(r"(?m)^\s*--@@\s*$")


def split_sql(sql: str) -> list[str]:
    out = []
    for chunk in DELIM.split(sql):
        s = chunk.strip()
        if s and not all((not ln.strip() or ln.strip().startswith("--")) for ln in s.splitlines()):
            out.append(s)
    return out


def exec_sql(conn: sqlite3.Connection, sql: str) -> None:
    for stmt in split_sql(sql):
        conn.execute(stmt)


def digest_tables(conn: sqlite3.Connection, tables: list[str]) -> str:
    h = hashlib.sha256()
    for t in tables:
        rows = conn.execute(f"SELECT * FROM {t} ORDER BY 1").fetchall()
        h.update((t + ":" + json.dumps(rows, sort_keys=True) + "\n").encode("utf-8"))
    return h.hexdigest()


class AmlKycV2SchemaV4MigrationTests(unittest.TestCase):
    def setUp(self):
        self.s1 = (PROF_DIR / "schema_v1.sql").read_text(encoding="utf-8")
        self.s2 = (PROF_DIR / "schema_v2_upgrade.sql").read_text(encoding="utf-8")
        self.s3 = (PROF_DIR / "schema_v3_upgrade.sql").read_text(encoding="utf-8")
        self.s4 = (PROF_DIR / "schema_v4_upgrade.sql").read_text(encoding="utf-8")

    def test_v1_v2_v3_to_v4_additive_migration_rollback_and_immutability(self):
        with tempfile.TemporaryDirectory() as td:
            db_path = pathlib.Path(td) / "prof_v4.db"
            conn = sqlite3.connect(str(db_path), isolation_level=None)
            try:
                conn.execute("PRAGMA foreign_keys = ON")
                conn.execute("BEGIN IMMEDIATE")
                exec_sql(conn, self.s1)
                exec_sql(conn, self.s2)
                exec_sql(conn, self.s3)
                conn.execute("COMMIT")

                v3_tables = sorted(
                    r[0] for r in conn.execute("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'").fetchall()
                )
                self.assertEqual(51, len(v3_tables))
                self.assertEqual("3", conn.execute("SELECT value FROM meta WHERE key='schema_version'").fetchone()[0])

                # Seed v1/v2/v3 rows to prove lossless migration
                conn.execute("BEGIN IMMEDIATE")
                conn.execute("INSERT INTO item(id, title, kind, created_at, updated_at) VALUES ('i1','Emerald Ring','jewelry','2026-01-10T00:00:00Z','2026-01-10T00:00:00Z')")
                conn.execute("INSERT INTO component(id, item_id, kind, material) VALUES ('c1','i1','gemstone','Emerald')")
                conn.execute("INSERT INTO party(id, name) VALUES ('p1','Synthetic Counterparty')")
                conn.execute("COMMIT")

                tracked = ["item", "component", "party", "meta"]
                pre_digest = digest_tables(conn, tracked)

                # Atomic rollback test
                conn.execute("BEGIN IMMEDIATE")
                with self.assertRaises(sqlite3.OperationalError):
                    exec_sql(conn, self.s4)
                    self.assertEqual("4", conn.execute("SELECT value FROM meta WHERE key='schema_version'").fetchone()[0])
                    conn.execute("INJECTED_FAULT_SQL")
                conn.execute("ROLLBACK")
                self.assertEqual("3", conn.execute("SELECT value FROM meta WHERE key='schema_version'").fetchone()[0])
                self.assertEqual(pre_digest, digest_tables(conn, tracked))

                # Real atomic v3 -> v4 upgrade
                conn.execute("BEGIN IMMEDIATE")
                exec_sql(conn, self.s4)
                conn.execute("COMMIT")

                v4_tables = sorted(
                    r[0] for r in conn.execute("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'").fetchall()
                )
                v4_triggers = conn.execute("SELECT count(*) FROM sqlite_master WHERE type='trigger'").fetchone()[0]
                self.assertEqual(54, len(v4_tables))
                self.assertEqual(78, v4_triggers)
                self.assertEqual("4", conn.execute("SELECT value FROM meta WHERE key='schema_version'").fetchone()[0])
                self.assertIn("dealer_profile", v4_tables)
                self.assertIn("aml_compliance_snapshot", v4_tables)
                self.assertIn("aml_rolling_window_config", v4_tables)

                # Verify pre-existing v1 rows untouched
                self.assertEqual("Emerald Ring", conn.execute("SELECT title FROM item WHERE id='i1'").fetchone()[0])

                # Positive v4 inserts
                conn.execute("""
                    INSERT INTO dealer_profile(id, company_name, business_address, phone_email, trade_membership, compliance_officer_name, arbitration_clause, updated_at)
                    VALUES ('primary','Atlas Gems LLC','580 Fifth Ave','+1-212-555-0100','DDC','Officer A','DDC Arbitration','2026-06-15T10:00:00Z')
                """)
                conn.execute("""
                    INSERT INTO aml_rolling_window_config(currency, enabled, window_days, threshold_minor, updated_at)
                    VALUES ('USD', 1, 30, 1500000, '2026-06-15T10:00:00Z')
                """)
                conn.execute("""
                    INSERT INTO aml_compliance_snapshot(
                        id, party_code_ref, jurisdiction_code, transaction_profile, currency, currency_minor_digits,
                        total_amount_minor, user_threshold_minor, rolling_window_days, rolling_total_minor,
                        rails_json, checklist_json, advisory_codes_json, vault_refs_json,
                        dossier_status, session_id, recorded_at_utc
                    ) VALUES (
                        'snap_01','PARTY_SYNTH_01','GENERIC_INTL','B2B_DOMESTIC','USD',2,
                        1200000, 1000000, 30, 1200000,
                        '[{"rail":"BANK_WIRE_NAMED_PARTY","amountMinor":1200000}]',
                        '[{"code":"CERT_OF_INCORP","state":"ATTACHED","vaultRef":"vault:inc_1"}]',
                        '["USER_THRESHOLD_MET"]','["vault:inc_1"]',
                        'USER_REVIEWED','sess_001','2026-06-15T10:05:00Z'
                    )
                """)

                # Negative immutability & guard tests
                bad_sqls = [
                    # Append-only immutability: UPDATE forbidden
                    "UPDATE aml_compliance_snapshot SET total_amount_minor = 1 WHERE id = 'snap_01'",
                    # Append-only immutability: DELETE forbidden
                    "DELETE FROM aml_compliance_snapshot WHERE id = 'snap_01'",
                    # Hard-lock trigger: USER_REVIEWED with empty checklist_json forbidden
                    """INSERT INTO aml_compliance_snapshot(
                        id, party_code_ref, jurisdiction_code, transaction_profile, currency, currency_minor_digits,
                        total_amount_minor, rails_json, checklist_json, advisory_codes_json, vault_refs_json,
                        dossier_status, session_id, recorded_at_utc
                    ) VALUES (
                        'snap_bad_empty','PARTY_02','GENERIC_INTL','B2B_DOMESTIC','USD',2,
                        100000,'[]','[]','[]','[]','USER_REVIEWED','sess_001','2026-06-15T10:06:00Z'
                    )""",
                    # Hard-lock trigger: USER_REVIEWED with MISSING item forbidden
                    """INSERT INTO aml_compliance_snapshot(
                        id, party_code_ref, jurisdiction_code, transaction_profile, currency, currency_minor_digits,
                        total_amount_minor, rails_json, checklist_json, advisory_codes_json, vault_refs_json,
                        dossier_status, session_id, recorded_at_utc
                    ) VALUES (
                        'snap_bad_miss','PARTY_02','GENERIC_INTL','B2B_DOMESTIC','USD',2,
                        100000,'[]','[{"code":"CERT_OF_INCORP","state":"MISSING"}]','[]','[]','USER_REVIEWED','sess_001','2026-06-15T10:06:00Z'
                    )""",
                    # Invalid transaction_profile CHECK constraint
                    """INSERT INTO aml_compliance_snapshot(
                        id, party_code_ref, jurisdiction_code, transaction_profile, currency, currency_minor_digits,
                        total_amount_minor, rails_json, checklist_json, advisory_codes_json, vault_refs_json,
                        dossier_status, session_id, recorded_at_utc
                    ) VALUES (
                        'snap_bad_prof','PARTY_02','GENERIC_INTL','INVALID_PROFILE','USD',2,
                        100000,'[]','[{"code":"X"}]','[]','[]','INCOMPLETE','sess_001','2026-06-15T10:06:00Z'
                    )""",
                    # Negative rolling window days CHECK constraint
                    "INSERT INTO aml_rolling_window_config(currency, enabled, window_days, threshold_minor, updated_at) VALUES ('EUR', 1, 0, 100000, '2026-06-15T10:00:00Z')",
                ]
                for sql in bad_sqls:
                    with self.assertRaises(sqlite3.IntegrityError, msg=f"Expected IntegrityError for: {sql}"):
                        conn.execute(sql)
            finally:
                conn.close()


if __name__ == "__main__":
    unittest.main()
