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


class GemColorSchemaV3MigrationTests(unittest.TestCase):
    def setUp(self):
        self.s1 = (PROF_DIR / "schema_v1.sql").read_text(encoding="utf-8")
        self.s2 = (PROF_DIR / "schema_v2_upgrade.sql").read_text(encoding="utf-8")
        self.s3 = (PROF_DIR / "schema_v3_upgrade.sql").read_text(encoding="utf-8")

    def test_v1_v2_to_v3_additive_migration_rollback_and_negative_guards(self):
        with tempfile.TemporaryDirectory() as td:
            db_path = pathlib.Path(td) / "prof_v3.db"
            conn = sqlite3.connect(str(db_path), isolation_level=None)
            try:
                conn.execute("PRAGMA foreign_keys = ON")
                conn.execute("BEGIN IMMEDIATE")
                exec_sql(conn, self.s1)
                exec_sql(conn, self.s2)
                conn.execute("COMMIT")

                v12_tables = sorted(
                    r[0] for r in conn.execute("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'").fetchall()
                )
                self.assertEqual(47, len(v12_tables))
                self.assertEqual("2", conn.execute("SELECT value FROM meta WHERE key='schema_version'").fetchone()[0])

                conn.execute("BEGIN IMMEDIATE")
                conn.execute("INSERT INTO item(id, title, kind, created_at, updated_at) VALUES ('i1','Ruby Ring','jewelry','2026-01-10T00:00:00Z','2026-01-10T00:00:00Z')")
                conn.execute("INSERT INTO item(id, title, kind, created_at, updated_at) VALUES ('i2','Sapphire','loose','2026-01-11T00:00:00Z','2026-01-11T00:00:00Z')")
                conn.execute("INSERT INTO component(id, item_id, kind, material) VALUES ('c1','i1','gemstone','Ruby')")
                conn.execute("INSERT INTO component(id, item_id, kind, material) VALUES ('c2','i2','gemstone','Sapphire')")
                conn.execute("INSERT INTO lab_report(id, item_id, component_id, laboratory, report_number) VALUES ('lr1','i1','c1','GIA','111')")
                conn.execute("INSERT INTO lab_report(id, item_id, component_id, laboratory, report_number) VALUES ('lr2','i2','c2','SSEF','222')")
                conn.execute("INSERT INTO party(id, name) VALUES ('p1','Dealer A')")
                conn.execute("INSERT INTO credit_profile(party_id, credit_limit_minor, currency, currency_minor_digits, updated_at) VALUES ('p1',500000,'USD',2,'2026-01-10T00:00:00Z')")
                conn.execute("INSERT INTO calculation_event(id, item_id, tool, method, basis, inputs_json, units, result_json, created_at) VALUES ('ce1','i1','calc.wt','formula','estimated','{}','ct','{}','2026-01-10T00:00:00Z')")
                conn.execute("COMMIT")

                tracked = ["item", "component", "lab_report", "party", "credit_profile", "calculation_event", "meta"]
                pre_digest = digest_tables(conn, tracked)

                # Atomic B9 rollback after schema_v3_upgrade.sql sets meta='3'
                conn.execute("BEGIN IMMEDIATE")
                with self.assertRaises(sqlite3.OperationalError):
                    exec_sql(conn, self.s3)
                    self.assertEqual("3", conn.execute("SELECT value FROM meta WHERE key='schema_version'").fetchone()[0])
                    conn.execute("INJECTED_FAULT_SQL")
                conn.execute("ROLLBACK")
                self.assertEqual("2", conn.execute("SELECT value FROM meta WHERE key='schema_version'").fetchone()[0])
                self.assertEqual(pre_digest, digest_tables(conn, tracked))

                # Real atomic v2 -> v3 upgrade
                conn.execute("BEGIN IMMEDIATE")
                exec_sql(conn, self.s3)
                conn.execute("COMMIT")
                v3_tables = sorted(
                    r[0] for r in conn.execute("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'").fetchall()
                )
                v3_triggers = conn.execute("SELECT count(*) FROM sqlite_master WHERE type='trigger'").fetchone()[0]
                self.assertEqual(51, len(v3_tables))
                self.assertEqual(75, v3_triggers)
                self.assertEqual("3", conn.execute("SELECT value FROM meta WHERE key='schema_version'").fetchone()[0])

                # Positive v3 records
                conn.execute("""
                    INSERT INTO color_grading_assessment(id, item_id, component_id, lab_report_id, material_mode, basis, confidence_tier,
                        measurement_method, viewing_illuminant, light_return_pct, windowing_pct, extinction_pct, created_at, updated_at)
                    VALUES ('a1','i1','c1','lr1','colored_stone','observed','visual_controlled','visual_graded','D65',75,10,15,'2026-03-01','2026-03-01')
                """)
                conn.execute("""
                    INSERT INTO colored_stone_valuation_bracket(id, source_name, license_scope, market_level, species_variety, sizing_mode,
                        carat_min, carat_max, quality_tier, baseline_treatment, price_unit, price_low_minor, price_mid_minor, price_high_minor,
                        currency, currency_minor_digits, effective_date, created_at)
                    VALUES ('b1','Private','user_private','wholesale','Ruby','carat_range',1.0,2.0,'Fine','N','per_carat',1000,1500,2000,'JPY',0,'2024-02-29','2026-03-01')
                """)

                # Negative guards (v1 + v2 + v3)
                bad_sqls = [
                    "INSERT INTO color_grading_assessment(id,item_id,component_id,material_mode,basis,confidence_tier,measurement_method,created_at,updated_at) VALUES ('x1','i1','c2','colored_stone','observed','visual_controlled','visual_graded','2026-03-01','2026-03-01')",
                    "INSERT INTO color_grading_assessment(id,item_id,lab_report_id,material_mode,basis,confidence_tier,measurement_method,created_at,updated_at) VALUES ('x2','i1','lr2','colored_stone','observed','visual_controlled','lab_report_transcribed','2026-03-01','2026-03-01')",
                    "INSERT INTO color_grading_assessment(id,item_id,material_mode,basis,confidence_tier,measurement_method,light_return_pct,windowing_pct,extinction_pct,created_at,updated_at) VALUES ('x3','i1','colored_stone','observed','visual_controlled','visual_graded',60,25,25,'2026-03-01','2026-03-01')",
                    "INSERT INTO colored_stone_valuation_bracket(id,source_name,license_scope,market_level,species_variety,sizing_mode,carat_min,carat_max,quality_tier,baseline_treatment,price_unit,price_low_minor,price_high_minor,currency,effective_date,created_at) VALUES ('xb1','S','user_private','wholesale','Ruby','carat_range',1,2,'Fine','N','per_carat',100,200,'ZZZ','2026-01-01','2026-01-01')",
                    "INSERT INTO colored_stone_valuation_bracket(id,source_name,license_scope,market_level,species_variety,sizing_mode,carat_min,carat_max,quality_tier,baseline_treatment,price_unit,price_low_minor,price_high_minor,currency,currency_minor_digits,effective_date,created_at) VALUES ('xb2','S','user_private','wholesale','Ruby','carat_range',1,2,'Fine','N','per_carat',100,200,'USD',5,'2026-01-01','2026-01-01')",
                    "INSERT INTO colored_stone_valuation_bracket(id,source_name,license_scope,market_level,species_variety,sizing_mode,carat_min,carat_max,quality_tier,baseline_treatment,price_unit,price_low_minor,price_high_minor,currency,effective_date,created_at) VALUES ('xb3','S','user_private','wholesale','Ruby','carat_range',1,2,'Fine','N','per_carat',100,200,'USD','2026-02-31','2026-01-01')",
                    "INSERT INTO colored_stone_valuation_bracket(id,source_name,license_scope,market_level,species_variety,sizing_mode,carat_min,carat_max,quality_tier,baseline_treatment,price_unit,price_low_minor,price_high_minor,currency,effective_date,created_at) VALUES ('xb4','S','user_private','wholesale','Ruby','carat_range',1,2,'Fine','N','per_carat',100,200,'USD','1900-02-29','2026-01-01')",
                    "INSERT INTO valuation_adjustment_rule(id,bracket_id,source_name,species_variety,factor_type,factor_key,multiplier_min_bp,multiplier_max_bp,effective_date) VALUES ('xr1','b1','S','Emerald','enhancement','O',8000,9000,'2026-01-01')",
                    "DELETE FROM calculation_event WHERE id='ce1'",
                ]
                for sql in bad_sqls:
                    with self.assertRaises(sqlite3.IntegrityError, msg=f"Guard failed to abort: {sql}"):
                        conn.execute(sql)
            finally:
                conn.close()


if __name__ == "__main__":
    unittest.main()
