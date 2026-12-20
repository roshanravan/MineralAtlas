-- MineralAtlas Cycle II Final Hardened Additive Schema Proposal (v1 -> v2) — ISOLATED WORKSPACE ONLY.
-- Extends Production020 schema_v1.sql strictly additively. API 26 SQLite safe (zero json_valid()).
-- Enforces INSERT, UPDATE, and DELETE invariants across all four Cycle II domains.

CREATE TABLE operation_receipt(operation_id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(operation_id))>0), domain TEXT NOT NULL, payload_sha256 TEXT NOT NULL CHECK(length(payload_sha256)=64), recorded_at TEXT NOT NULL)
--@@
CREATE TRIGGER c2_receipt_no_update BEFORE UPDATE ON operation_receipt BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER c2_receipt_no_delete BEFORE DELETE ON operation_receipt BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
-- Track 8: Trade Credit & Counterparty Risk (partial memo->invoice link table, strict paid==0 balance, INSERT/UPDATE/DELETE guards)
CREATE TABLE credit_profile(party_id TEXT PRIMARY KEY NOT NULL REFERENCES party(id), credit_limit_minor INTEGER CHECK(credit_limit_minor IS NULL OR (typeof(credit_limit_minor)='integer' AND credit_limit_minor>=0)), currency TEXT NOT NULL CHECK(length(currency)=3), currency_minor_digits INTEGER NOT NULL DEFAULT 2 CHECK(typeof(currency_minor_digits)='integer' AND currency_minor_digits BETWEEN 0 AND 4), payment_terms_days INTEGER CHECK(payment_terms_days IS NULL OR (typeof(payment_terms_days)='integer' AND payment_terms_days>=0)), hold_status TEXT NOT NULL DEFAULT 'active' CHECK(hold_status IN ('active','review','hold')), version INTEGER NOT NULL DEFAULT 1 CHECK(typeof(version)='integer' AND version>=1), updated_at TEXT NOT NULL)
--@@
CREATE TABLE credit_exposure(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), party_id TEXT NOT NULL REFERENCES party(id), trade_id TEXT REFERENCES trade(id), kind TEXT NOT NULL DEFAULT 'invoice' CHECK(kind IN ('memo','invoice')), source_memo_id TEXT REFERENCES credit_exposure(id), principal_minor INTEGER CHECK(principal_minor IS NULL OR (typeof(principal_minor)='integer' AND principal_minor>0)), currency TEXT NOT NULL CHECK(length(currency)=3), currency_minor_digits INTEGER NOT NULL DEFAULT 2 CHECK(typeof(currency_minor_digits)='integer' AND currency_minor_digits BETWEEN 0 AND 4), issued_date TEXT NOT NULL, due_date TEXT, status TEXT NOT NULL DEFAULT 'open' CHECK(status IN ('memo_open','memo_partially_converted','converted_to_invoice','closed_returned','open','partial','paid','disputed','written_off')), version INTEGER NOT NULL DEFAULT 1 CHECK(typeof(version)='integer' AND version>=1), created_at TEXT NOT NULL, CHECK(due_date IS NULL OR due_date>=issued_date), CHECK(source_memo_id IS NULL OR source_memo_id<>id))
--@@
CREATE TABLE memo_conversion_link(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), memo_id TEXT NOT NULL REFERENCES credit_exposure(id), invoice_id TEXT NOT NULL UNIQUE REFERENCES credit_exposure(id), converted_minor INTEGER NOT NULL CHECK(typeof(converted_minor)='integer' AND converted_minor>0), converted_date TEXT NOT NULL, CHECK(memo_id<>invoice_id))
--@@
CREATE TABLE credit_payment(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), exposure_id TEXT NOT NULL REFERENCES credit_exposure(id), amount_minor INTEGER NOT NULL CHECK(typeof(amount_minor)='integer' AND amount_minor>0), currency TEXT NOT NULL CHECK(length(currency)=3), paid_date TEXT NOT NULL, reference_code TEXT NOT NULL DEFAULT '')
--@@
CREATE TRIGGER c2_credit_exp_insert_guard BEFORE INSERT ON credit_exposure WHEN NEW.status IN ('paid','converted_to_invoice','memo_partially_converted') BEGIN SELECT RAISE(ABORT,'cannot insert exposure directly into paid or converted status'); END
--@@
CREATE TRIGGER c2_memo_conv_insert_guard BEFORE INSERT ON memo_conversion_link WHEN (SELECT kind FROM credit_exposure WHERE id=NEW.memo_id)<>'memo' OR (SELECT kind FROM credit_exposure WHERE id=NEW.invoice_id)<>'invoice' OR (SELECT principal_minor FROM credit_exposure WHERE id=NEW.memo_id) IS NULL OR NEW.converted_minor+coalesce((SELECT sum(converted_minor) FROM memo_conversion_link WHERE memo_id=NEW.memo_id),0)>(SELECT principal_minor FROM credit_exposure WHERE id=NEW.memo_id) BEGIN SELECT RAISE(ABORT,'invalid or excess memo conversion'); END
--@@
CREATE TRIGGER c2_memo_conv_no_update BEFORE UPDATE ON memo_conversion_link BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER c2_memo_conv_no_delete BEFORE DELETE ON memo_conversion_link BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER c2_credit_pay_guard BEFORE INSERT ON credit_payment WHEN (SELECT status FROM credit_exposure WHERE id=NEW.exposure_id) IN ('paid','written_off','converted_to_invoice','closed_returned') OR (SELECT principal_minor FROM credit_exposure WHERE id=NEW.exposure_id) IS NULL OR NEW.currency<>(SELECT currency FROM credit_exposure WHERE id=NEW.exposure_id) OR NEW.paid_date<(SELECT issued_date FROM credit_exposure WHERE id=NEW.exposure_id) OR NEW.amount_minor+coalesce((SELECT sum(amount_minor) FROM credit_payment WHERE exposure_id=NEW.exposure_id),0)>(SELECT principal_minor FROM credit_exposure WHERE id=NEW.exposure_id) BEGIN SELECT RAISE(ABORT,'invalid credit payment: terminal/unknown principal, currency, date, or overpayment'); END
--@@
CREATE TRIGGER c2_credit_exp_update_guard BEFORE UPDATE ON credit_exposure WHEN (NEW.principal_minor IS NOT NULL AND NEW.principal_minor<coalesce((SELECT sum(amount_minor) FROM credit_payment WHERE exposure_id=OLD.id),0)+coalesce((SELECT sum(converted_minor) FROM memo_conversion_link WHERE memo_id=OLD.id),0)) OR (NEW.status='paid' AND (NEW.principal_minor IS NULL OR coalesce((SELECT sum(amount_minor) FROM credit_payment WHERE exposure_id=OLD.id),0)<>NEW.principal_minor)) OR (OLD.status IN ('paid','written_off','converted_to_invoice','closed_returned') AND NEW.status<>OLD.status) OR (NEW.version<>OLD.version+1) BEGIN SELECT RAISE(ABORT,'invalid exposure update: non-zero balance on paid, principal floor, terminal transition, or version mismatch'); END
--@@
CREATE TRIGGER c2_credit_exp_delete_guard BEFORE DELETE ON credit_exposure WHEN EXISTS(SELECT 1 FROM credit_payment WHERE exposure_id=OLD.id) OR EXISTS(SELECT 1 FROM memo_conversion_link WHERE memo_id=OLD.id OR invoice_id=OLD.id) BEGIN SELECT RAISE(ABORT,'cannot delete exposure with recorded payments or conversions'); END
--@@
CREATE TRIGGER c2_credit_pay_no_update BEFORE UPDATE ON credit_payment BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER c2_credit_pay_no_delete BEFORE DELETE ON credit_payment BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
-- Track 9: Brokerage & Trade Contract (INSERT settled guard, settled immutability, split delete guard, evidence reconciliation)
CREATE TABLE brokerage_deal(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), item_id TEXT REFERENCES item(id), trade_id TEXT REFERENCES trade(id), seller_party_id TEXT NOT NULL REFERENCES party(id), buyer_party_id TEXT REFERENCES party(id), broker_party_id TEXT REFERENCES party(id), deal_type TEXT NOT NULL CHECK(deal_type IN ('brokerage_mandate','purchase_memo','sale_agreement_draft','joint_venture_memo')), gross_minor INTEGER NOT NULL CHECK(typeof(gross_minor)='integer' AND gross_minor>=0), currency TEXT NOT NULL CHECK(length(currency)=3), currency_minor_digits INTEGER NOT NULL DEFAULT 2 CHECK(typeof(currency_minor_digits)='integer' AND currency_minor_digits BETWEEN 0 AND 4), tier_mode TEXT NOT NULL DEFAULT 'flat' CHECK(tier_mode IN ('flat','progressive','whole_amount')), commission_bp INTEGER NOT NULL CHECK(typeof(commission_bp)='integer' AND commission_bp BETWEEN 0 AND 10000), expected_settlement_minor INTEGER NOT NULL DEFAULT 0 CHECK(typeof(expected_settlement_minor)='integer' AND expected_settlement_minor>=0), tiers_json TEXT, commission_payer TEXT NOT NULL CHECK(commission_payer IN ('seller','buyer','split')), status TEXT NOT NULL DEFAULT 'draft' CHECK(status IN ('draft','active','settled','cancelled')), agreement_version INTEGER NOT NULL DEFAULT 1 CHECK(agreement_version>=1), version INTEGER NOT NULL DEFAULT 1 CHECK(version>=1), non_legal_ack INTEGER NOT NULL DEFAULT 1 CHECK(non_legal_ack=1), created_at TEXT NOT NULL, CHECK(buyer_party_id IS NULL OR buyer_party_id<>seller_party_id))
--@@
CREATE TABLE brokerage_split(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), deal_id TEXT NOT NULL REFERENCES brokerage_deal(id), recipient_party_id TEXT NOT NULL REFERENCES party(id), share_bp INTEGER NOT NULL CHECK(typeof(share_bp)='integer' AND share_bp BETWEEN 1 AND 10000))
--@@
CREATE TABLE brokerage_agreement_revision(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), deal_id TEXT NOT NULL REFERENCES brokerage_deal(id), agreement_version INTEGER NOT NULL CHECK(agreement_version>=1), summary_code TEXT NOT NULL, reviewed_by TEXT NOT NULL, reviewed_at TEXT NOT NULL, UNIQUE(deal_id, agreement_version))
--@@
CREATE TABLE brokerage_settlement_evidence(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), deal_id TEXT NOT NULL REFERENCES brokerage_deal(id), evidence_kind TEXT NOT NULL, reference_code TEXT NOT NULL, amount_minor INTEGER NOT NULL CHECK(typeof(amount_minor)='integer' AND amount_minor>=0), currency TEXT NOT NULL CHECK(length(currency)=3), recorded_at TEXT NOT NULL)
--@@
CREATE TRIGGER c2_brokerage_insert_settled_guard BEFORE INSERT ON brokerage_deal WHEN NEW.status='settled' BEGIN SELECT RAISE(ABORT,'cannot insert brokerage deal directly into settled status'); END
--@@
CREATE TRIGGER c2_split_insert_guard BEFORE INSERT ON brokerage_split WHEN (SELECT status FROM brokerage_deal WHERE id=NEW.deal_id)='settled' OR NEW.share_bp+coalesce((SELECT sum(share_bp) FROM brokerage_split WHERE deal_id=NEW.deal_id),0)>10000 BEGIN SELECT RAISE(ABORT,'brokerage split exceeds 100% or deal already settled'); END
--@@
CREATE TRIGGER c2_split_update_guard BEFORE UPDATE ON brokerage_split WHEN (SELECT status FROM brokerage_deal WHERE id=OLD.deal_id)='settled' OR NEW.share_bp+coalesce((SELECT sum(share_bp) FROM brokerage_split WHERE deal_id=NEW.deal_id AND id<>OLD.id),0)>10000 BEGIN SELECT RAISE(ABORT,'brokerage split exceeds 100% or deal already settled'); END
--@@
CREATE TRIGGER c2_split_delete_guard BEFORE DELETE ON brokerage_split WHEN (SELECT status FROM brokerage_deal WHERE id=OLD.deal_id)='settled' BEGIN SELECT RAISE(ABORT,'cannot delete splits from settled brokerage deal'); END
--@@
CREATE TRIGGER c2_brokerage_ev_currency_guard BEFORE INSERT ON brokerage_settlement_evidence WHEN NEW.currency<>(SELECT currency FROM brokerage_deal WHERE id=NEW.deal_id) BEGIN SELECT RAISE(ABORT,'settlement evidence currency mismatch'); END
--@@
CREATE TRIGGER c2_brokerage_settle_guard BEFORE UPDATE ON brokerage_deal WHEN (OLD.status='settled' AND (NEW.status<>'settled' OR NEW.gross_minor<>OLD.gross_minor OR NEW.commission_bp<>OLD.commission_bp)) OR (NEW.status='settled' AND (coalesce((SELECT sum(share_bp) FROM brokerage_split WHERE deal_id=NEW.id),0)<>10000 OR NOT EXISTS(SELECT 1 FROM brokerage_settlement_evidence WHERE deal_id=NEW.id) OR coalesce((SELECT sum(amount_minor) FROM brokerage_settlement_evidence WHERE deal_id=NEW.id),0)<>NEW.expected_settlement_minor)) BEGIN SELECT RAISE(ABORT,'brokerage settlement requires 10000bp split, reconciled evidence, and immutability'); END
--@@
CREATE TRIGGER c2_brokerage_deal_delete_guard BEFORE DELETE ON brokerage_deal WHEN OLD.status='settled' OR EXISTS(SELECT 1 FROM brokerage_settlement_evidence WHERE deal_id=OLD.id) BEGIN SELECT RAISE(ABORT,'cannot delete settled brokerage deal'); END
--@@
CREATE TRIGGER c2_brokerage_rev_no_update BEFORE UPDATE ON brokerage_agreement_revision BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER c2_brokerage_rev_no_delete BEFORE DELETE ON brokerage_agreement_revision BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER c2_brokerage_ev_no_update BEFORE UPDATE ON brokerage_settlement_evidence BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER c2_brokerage_ev_no_delete BEFORE DELETE ON brokerage_settlement_evidence BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
-- Track 10: AML/KYC Companion (ZERO arbitrary free-text columns; structured codes + vault refs ONLY; INSERT/UPDATE/DELETE guards)
CREATE TABLE kyc_dossier(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), party_id TEXT NOT NULL REFERENCES party(id), jurisdiction_code TEXT NOT NULL CHECK(jurisdiction_code NOT GLOB '*[^A-Z0-9_-]*' AND length(jurisdiction_code) BETWEEN 2 AND 24), entity_kind TEXT NOT NULL CHECK(entity_kind IN ('individual','business','trust_or_estate','unspecified')), risk_band TEXT NOT NULL DEFAULT 'unassessed' CHECK(risk_band IN ('unassessed','low','medium','elevated','escalate')), checklist_status TEXT NOT NULL DEFAULT 'incomplete' CHECK(checklist_status IN ('incomplete','user_reviewed','expired')), vault_ref_key TEXT NOT NULL CHECK(vault_ref_key GLOB 'vault:*' AND substr(vault_ref_key,7) NOT GLOB '*[^A-Za-z0-9_:-]*' AND length(vault_ref_key) BETWEEN 12 AND 70), review_due_date TEXT, version INTEGER NOT NULL DEFAULT 1 CHECK(version>=1), updated_at TEXT NOT NULL)
--@@
CREATE TABLE kyc_checklist_item(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), kyc_id TEXT NOT NULL REFERENCES kyc_dossier(id), item_code TEXT NOT NULL CHECK(item_code IN ('ID_VERIFY','ENTITY_REG','UBO_DOC','SOURCE_FUNDS','AUTHORITY','PERIODIC_REFRESH')), state TEXT NOT NULL CHECK(state IN ('pending','documented','not_applicable','flag_for_counsel')), evidence_state TEXT NOT NULL DEFAULT 'missing' CHECK(evidence_state IN ('missing','unverified','verified_by_user','expired')), evidence_vault_ref TEXT CHECK(evidence_vault_ref IS NULL OR (evidence_vault_ref GLOB 'vault:*' AND substr(evidence_vault_ref,7) NOT GLOB '*[^A-Za-z0-9_:-]*' AND length(evidence_vault_ref) BETWEEN 12 AND 70)), evidence_expires_on TEXT, recorded_at TEXT NOT NULL, UNIQUE(kyc_id, item_code))
--@@
CREATE TRIGGER c2_kyc_insert_reviewed_guard BEFORE INSERT ON kyc_dossier WHEN NEW.checklist_status='user_reviewed' BEGIN SELECT RAISE(ABORT,'cannot insert kyc dossier directly into user_reviewed status'); END
--@@
CREATE TRIGGER c2_kyc_complete_guard BEFORE UPDATE OF checklist_status ON kyc_dossier WHEN NEW.checklist_status='user_reviewed' AND (NOT EXISTS(SELECT 1 FROM kyc_checklist_item WHERE kyc_id=NEW.id AND state='documented' AND evidence_state='verified_by_user' AND evidence_vault_ref IS NOT NULL) OR EXISTS(SELECT 1 FROM kyc_checklist_item WHERE kyc_id=NEW.id AND (state IN ('pending','flag_for_counsel') OR (state='documented' AND (evidence_state<>'verified_by_user' OR evidence_vault_ref IS NULL))))) BEGIN SELECT RAISE(ABORT,'cannot mark kyc dossier reviewed with empty, pending, unverified, vaultless, or flagged items'); END
--@@
CREATE TRIGGER c2_kyc_item_update_guard BEFORE UPDATE ON kyc_checklist_item WHEN (SELECT checklist_status FROM kyc_dossier WHERE id=OLD.kyc_id)='user_reviewed' AND (NEW.state IN ('pending','flag_for_counsel') OR (NEW.state='documented' AND (NEW.evidence_state<>'verified_by_user' OR NEW.evidence_vault_ref IS NULL))) BEGIN SELECT RAISE(ABORT,'revert kyc dossier status to incomplete before downgrading verified checklist item'); END
--@@
CREATE TRIGGER c2_kyc_item_delete_guard BEFORE DELETE ON kyc_checklist_item WHEN (SELECT checklist_status FROM kyc_dossier WHERE id=OLD.kyc_id)='user_reviewed' BEGIN SELECT RAISE(ABORT,'cannot delete checklist item from user_reviewed kyc dossier'); END
--@@
CREATE TABLE aml_screening_note(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), party_id TEXT NOT NULL REFERENCES party(id), trade_id TEXT REFERENCES trade(id), amount_minor INTEGER CHECK(amount_minor IS NULL OR amount_minor>=0), currency TEXT CHECK(currency IS NULL OR length(currency)=3), payment_rail TEXT NOT NULL CHECK(payment_rail IN ('BANK_WIRE_NAMED_PARTY','BANK_CHECK_NAMED_PARTY','CARD_PROCESSOR','CASH_OR_EQUIVALENT','THIRD_PARTY_PAYER','SPLIT_STRUCTURED_PAYMENTS','CRYPTO_OR_UNVERIFIED')), advisory_codes_json TEXT NOT NULL, vault_ref_key TEXT NOT NULL CHECK(vault_ref_key GLOB 'vault:*' AND substr(vault_ref_key,7) NOT GLOB '*[^A-Za-z0-9_:-]*' AND length(vault_ref_key) BETWEEN 12 AND 70), reviewed_at TEXT NOT NULL)
--@@
CREATE TRIGGER c2_aml_note_no_update BEFORE UPDATE ON aml_screening_note BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER c2_aml_note_no_delete BEFORE DELETE ON aml_screening_note BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
-- Track 11: Multi-Lab Report Comparator (composite identity, item/component scope across INSERT/UPDATE/DELETE)
CREATE TABLE lab_report_structured(report_id TEXT PRIMARY KEY NOT NULL REFERENCES lab_report(id), laboratory_key TEXT NOT NULL, report_number_key TEXT NOT NULL, revision_no INTEGER NOT NULL DEFAULT 1 CHECK(revision_no>=1), report_kind TEXT NOT NULL DEFAULT 'original' CHECK(report_kind IN ('original','revision','supplement')), parent_report_id TEXT REFERENCES lab_report(id), material_class TEXT NOT NULL CHECK(material_class IN ('diamond','colored_stone','pearl','opal','other')), weight_ct REAL CHECK(weight_ct IS NULL OR weight_ct>=0), measurements_mm TEXT, observations_json TEXT NOT NULL, grading_system_note TEXT, recorded_at TEXT NOT NULL, UNIQUE(laboratory_key, report_number_key, revision_no), CHECK(parent_report_id IS NULL OR parent_report_id<>report_id))
--@@
CREATE TABLE lab_comparison_session(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), item_id TEXT NOT NULL REFERENCES item(id), component_id TEXT REFERENCES component(id), parameters_json TEXT NOT NULL, discrepancy_summary_json TEXT NOT NULL, created_at TEXT NOT NULL)
--@@
CREATE TABLE lab_comparison_member(session_id TEXT NOT NULL REFERENCES lab_comparison_session(id), report_id TEXT NOT NULL REFERENCES lab_report(id), PRIMARY KEY(session_id, report_id))
--@@
CREATE TRIGGER c2_lab_cmp_scope BEFORE INSERT ON lab_comparison_session WHEN NEW.component_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM component WHERE id=NEW.component_id AND item_id=NEW.item_id) BEGIN SELECT RAISE(ABORT,'component mismatch'); END
--@@
CREATE TRIGGER c2_lab_cmp_member_scope BEFORE INSERT ON lab_comparison_member WHEN (SELECT item_id FROM lab_report WHERE id=NEW.report_id)<>(SELECT item_id FROM lab_comparison_session WHERE id=NEW.session_id) OR ((SELECT component_id FROM lab_comparison_session WHERE id=NEW.session_id) IS NOT NULL AND coalesce((SELECT component_id FROM lab_report WHERE id=NEW.report_id),'')<>(SELECT component_id FROM lab_comparison_session WHERE id=NEW.session_id)) BEGIN SELECT RAISE(ABORT,'report item/component mismatch'); END
--@@
CREATE TRIGGER c2_lab_cmp_no_update BEFORE UPDATE ON lab_comparison_session BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER c2_lab_cmp_no_delete BEFORE DELETE ON lab_comparison_session BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER c2_lab_member_no_update BEFORE UPDATE ON lab_comparison_member BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER c2_lab_member_no_delete BEFORE DELETE ON lab_comparison_member BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER c2_lab_report_struct_delete_guard BEFORE DELETE ON lab_report_structured WHEN EXISTS(SELECT 1 FROM lab_comparison_member WHERE report_id=OLD.report_id) BEGIN SELECT RAISE(ABORT,'cannot delete structured lab report referenced by comparison session'); END
--@@
INSERT OR REPLACE INTO meta(key, value) VALUES('schema_version', '2')
