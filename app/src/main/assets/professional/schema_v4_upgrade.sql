-- MineralAtlas professional record database, additive schema v4 (v1.8.0 AML/KYC Companion v2).
-- Strictly additive migration on top of schema_v1.sql (32 tables, 36 triggers) +
-- schema_v2_upgrade.sql (15 tables, 35 triggers) + schema_v3_upgrade.sql (4 tables, 4 triggers)
-- -> 54 total DDL tables, 78 triggers, 6 indexes.
-- ZERO alterations to any v1, v2, or v3 table, column, or trigger.
-- Statements separated by standalone --@@ delimiter lines matching ProfDbHelper.
-- 100% compatible with Android API 26 (SQLite 3.19) through API 36 (SQLite 3.45+).
-- Strict Zero-PII Architecture: buyer/counterparty PII is NEVER stored in unprotected compliance tables.

CREATE TABLE IF NOT EXISTS dealer_profile(
    id                      TEXT PRIMARY KEY NOT NULL CHECK(id='primary'),
    company_name            TEXT NOT NULL DEFAULT '',
    business_address        TEXT NOT NULL DEFAULT '',
    phone_email             TEXT NOT NULL DEFAULT '',
    trade_membership        TEXT NOT NULL DEFAULT '',
    compliance_officer_name TEXT NOT NULL DEFAULT '',
    arbitration_clause      TEXT NOT NULL DEFAULT '',
    updated_at              TEXT NOT NULL CHECK(length(trim(updated_at))>=10)
)
--@@
CREATE TABLE IF NOT EXISTS aml_compliance_snapshot(
    id                      TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0),
    party_code_ref          TEXT NOT NULL CHECK(party_code_ref NOT GLOB '*[^A-Z0-9_-]*' AND length(party_code_ref) BETWEEN 2 AND 24),
    jurisdiction_code       TEXT NOT NULL CHECK(jurisdiction_code NOT GLOB '*[^A-Z0-9_-]*' AND length(jurisdiction_code) BETWEEN 2 AND 24),
    transaction_profile     TEXT NOT NULL CHECK(transaction_profile IN ('B2B_DOMESTIC','B2B_INTERNATIONAL','RETAIL_DOMESTIC','RETAIL_INTERNATIONAL')),
    currency                TEXT NOT NULL CHECK(length(currency)=3 AND currency=upper(currency)),
    currency_minor_digits   INTEGER NOT NULL DEFAULT 2 CHECK(typeof(currency_minor_digits)='integer' AND currency_minor_digits BETWEEN 0 AND 4),
    total_amount_minor      INTEGER NOT NULL CHECK(typeof(total_amount_minor)='integer' AND total_amount_minor>=0),
    user_threshold_minor    INTEGER CHECK(user_threshold_minor IS NULL OR (typeof(user_threshold_minor)='integer' AND user_threshold_minor>0)),
    rolling_window_days     INTEGER CHECK(rolling_window_days IS NULL OR (typeof(rolling_window_days)='integer' AND rolling_window_days BETWEEN 1 AND 3650)),
    rolling_total_minor     INTEGER CHECK(rolling_total_minor IS NULL OR (typeof(rolling_total_minor)='integer' AND rolling_total_minor>=0)),
    rails_json              TEXT NOT NULL CHECK(length(trim(rails_json))>=2),
    checklist_json          TEXT NOT NULL CHECK(length(trim(checklist_json))>=2),
    advisory_codes_json     TEXT NOT NULL CHECK(length(trim(advisory_codes_json))>=2),
    vault_refs_json         TEXT NOT NULL CHECK(length(trim(vault_refs_json))>=2),
    dossier_status          TEXT NOT NULL CHECK(dossier_status IN ('INCOMPLETE','USER_REVIEWED','EXPIRED')),
    session_id              TEXT NOT NULL CHECK(length(trim(session_id))>0),
    recorded_at_utc         TEXT NOT NULL CHECK(length(trim(recorded_at_utc))>=19)
)
--@@
CREATE TRIGGER IF NOT EXISTS v4_aml_snap_no_update BEFORE UPDATE ON aml_compliance_snapshot
BEGIN SELECT RAISE(ABORT,'aml_compliance_snapshot is immutable append-only'); END
--@@
CREATE TRIGGER IF NOT EXISTS v4_aml_snap_no_delete BEFORE DELETE ON aml_compliance_snapshot
BEGIN SELECT RAISE(ABORT,'aml_compliance_snapshot is immutable append-only'); END
--@@
CREATE TRIGGER IF NOT EXISTS v4_aml_snap_reviewed_guard BEFORE INSERT ON aml_compliance_snapshot
WHEN NEW.dossier_status='USER_REVIEWED' AND (trim(NEW.checklist_json)='[]' OR instr(NEW.checklist_json,'"state":"MISSING"')>0)
BEGIN SELECT RAISE(ABORT,'cannot persist USER_REVIEWED compliance snapshot with empty checklist or MISSING items'); END
--@@
CREATE INDEX IF NOT EXISTS idx_aml_snap_party_utc ON aml_compliance_snapshot(party_code_ref, currency, recorded_at_utc DESC)
--@@
CREATE INDEX IF NOT EXISTS idx_aml_snap_status ON aml_compliance_snapshot(dossier_status, recorded_at_utc DESC)
--@@
CREATE TABLE IF NOT EXISTS aml_rolling_window_config(
    currency                TEXT PRIMARY KEY NOT NULL CHECK(length(currency)=3 AND currency=upper(currency)),
    enabled                 INTEGER NOT NULL DEFAULT 0 CHECK(enabled IN (0,1)),
    window_days             INTEGER CHECK(window_days IS NULL OR (typeof(window_days)='integer' AND window_days BETWEEN 1 AND 3650)),
    threshold_minor         INTEGER CHECK(threshold_minor IS NULL OR (typeof(threshold_minor)='integer' AND threshold_minor>0)),
    updated_at              TEXT NOT NULL CHECK(length(trim(updated_at))>=10)
)
--@@
INSERT OR REPLACE INTO meta(key, value) VALUES('schema_version', '4')
