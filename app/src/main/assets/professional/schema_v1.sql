-- MineralAtlas professional record database, schema v1 (Production020 unified architecture).
-- Statements are separated by standalone delimiter lines. JSON is validated strictly in Kotlin (API 26 SQLite).
-- Foreign keys MUST be enabled per connection by the caller (PRAGMA foreign_keys = ON).
CREATE TABLE meta(key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL)
--@@
CREATE TABLE legacy_import(batch_id TEXT PRIMARY KEY NOT NULL, source_sha256 TEXT NOT NULL UNIQUE, raw_json TEXT NOT NULL, record_count INTEGER NOT NULL CHECK(typeof(record_count)='integer' AND record_count>=0), imported_at TEXT NOT NULL, verified INTEGER NOT NULL DEFAULT 0 CHECK(verified IN (0,1)))
--@@
CREATE TABLE legacy_dossier(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), batch_id TEXT NOT NULL REFERENCES legacy_import(batch_id), ordinal INTEGER NOT NULL CHECK(typeof(ordinal)='integer' AND ordinal>=0), raw_json TEXT NOT NULL, UNIQUE(batch_id,ordinal))
--@@
CREATE TABLE item(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), title TEXT NOT NULL, kind TEXT NOT NULL CHECK(kind IN ('jewelry','loose','parcel','set')), gross_g REAL CHECK(gross_g>=0), legacy_dossier_id TEXT REFERENCES legacy_dossier(id), created_at TEXT NOT NULL, updated_at TEXT NOT NULL)
--@@
CREATE TABLE dossier_snapshot(item_id TEXT PRIMARY KEY NOT NULL REFERENCES item(id), dossier_json TEXT NOT NULL, updated_at TEXT NOT NULL)
--@@
CREATE TABLE classification(item_id TEXT PRIMARY KEY NOT NULL REFERENCES item(id), category TEXT, period TEXT)
--@@
CREATE TABLE component(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), item_id TEXT NOT NULL REFERENCES item(id), kind TEXT NOT NULL, material TEXT, count INTEGER CHECK(count>0), weight_ct REAL CHECK(weight_ct>=0), weight_basis TEXT CHECK(weight_basis IN ('measured','estimated','reported','unknown')), hallmark TEXT, fineness INTEGER CHECK(fineness BETWEEN 0 AND 1000))
--@@
CREATE TABLE attribute(id INTEGER PRIMARY KEY, item_id TEXT NOT NULL REFERENCES item(id), component_id TEXT REFERENCES component(id), field TEXT NOT NULL, value TEXT NOT NULL, basis TEXT NOT NULL CHECK(basis IN ('observed','measured','estimated','reported','opinion','unknown')), source TEXT, UNIQUE(item_id, component_id, field, basis, value))
--@@
CREATE TRIGGER attribute_scope BEFORE INSERT ON attribute WHEN NEW.component_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM component WHERE id=NEW.component_id AND item_id=NEW.item_id) BEGIN SELECT RAISE(ABORT,'component mismatch'); END
--@@
CREATE TRIGGER qa_attribute_update BEFORE UPDATE ON attribute WHEN NEW.component_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM component WHERE id=NEW.component_id AND item_id=NEW.item_id) BEGIN SELECT RAISE(ABORT,'component mismatch'); END
--@@
CREATE TABLE examination(id TEXT PRIMARY KEY NOT NULL, item_id TEXT NOT NULL REFERENCES item(id), examined_at TEXT NOT NULL, limitations TEXT, snapshot_json TEXT NOT NULL)
--@@
CREATE TABLE evidence(id TEXT PRIMARY KEY NOT NULL, item_id TEXT NOT NULL REFERENCES item(id), kind TEXT NOT NULL, locator TEXT, source TEXT)
--@@
CREATE TABLE evidence_component(evidence_id TEXT NOT NULL REFERENCES evidence(id), component_id TEXT NOT NULL REFERENCES component(id), PRIMARY KEY(evidence_id,component_id))
--@@
CREATE TRIGGER evidence_scope BEFORE INSERT ON evidence_component WHEN (SELECT item_id FROM evidence WHERE id=NEW.evidence_id)<>(SELECT item_id FROM component WHERE id=NEW.component_id) BEGIN SELECT RAISE(ABORT,'evidence mismatch'); END
--@@
CREATE TRIGGER qa_evidence_scope_update BEFORE UPDATE ON evidence_component WHEN (SELECT item_id FROM evidence WHERE id=NEW.evidence_id)<>(SELECT item_id FROM component WHERE id=NEW.component_id) BEGIN SELECT RAISE(ABORT,'evidence mismatch'); END
--@@
CREATE TABLE lab_report(id TEXT PRIMARY KEY NOT NULL, item_id TEXT NOT NULL REFERENCES item(id), component_id TEXT REFERENCES component(id), laboratory TEXT NOT NULL, report_number TEXT, report_date TEXT, locator TEXT, verified INTEGER NOT NULL DEFAULT 0 CHECK(verified IN (0,1)))
--@@
CREATE TRIGGER lab_report_scope BEFORE INSERT ON lab_report WHEN NEW.component_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM component WHERE id=NEW.component_id AND item_id=NEW.item_id) BEGIN SELECT RAISE(ABORT,'component mismatch'); END
--@@
CREATE TRIGGER qa_lab_report_scope_update BEFORE UPDATE ON lab_report WHEN NEW.component_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM component WHERE id=NEW.component_id AND item_id=NEW.item_id) BEGIN SELECT RAISE(ABORT,'component mismatch'); END
--@@
CREATE TABLE treatment_record(id TEXT PRIMARY KEY NOT NULL, item_id TEXT NOT NULL REFERENCES item(id), component_id TEXT REFERENCES component(id), treatment TEXT NOT NULL, status TEXT NOT NULL CHECK(status IN ('treated','not_detected','undetermined','untreated_claimed')), evidence_basis TEXT NOT NULL CHECK(evidence_basis IN ('observed','measured','reported','lab_report','opinion','unknown')), permanence TEXT, care_notes TEXT, recorded_at TEXT NOT NULL)
--@@
CREATE TRIGGER treatment_scope BEFORE INSERT ON treatment_record WHEN NEW.component_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM component WHERE id=NEW.component_id AND item_id=NEW.item_id) BEGIN SELECT RAISE(ABORT,'component mismatch'); END
--@@
CREATE TRIGGER qa_treatment_scope_update BEFORE UPDATE ON treatment_record WHEN NEW.component_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM component WHERE id=NEW.component_id AND item_id=NEW.item_id) BEGIN SELECT RAISE(ABORT,'component mismatch'); END
--@@
CREATE TABLE disclosure_review(id TEXT PRIMARY KEY NOT NULL, item_id TEXT NOT NULL REFERENCES item(id), description_text TEXT NOT NULL, findings_json TEXT NOT NULL, reviewed_at TEXT NOT NULL)
--@@
CREATE TABLE calculation_event(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), item_id TEXT NOT NULL REFERENCES item(id), component_id TEXT REFERENCES component(id), tool TEXT NOT NULL, method TEXT NOT NULL, basis TEXT NOT NULL CHECK(basis IN ('measured','estimated','reported','observed','verified','unknown')), inputs_json TEXT NOT NULL, units TEXT NOT NULL, result_json TEXT NOT NULL, created_at TEXT NOT NULL)
--@@
CREATE TRIGGER calc_scope BEFORE INSERT ON calculation_event WHEN NEW.component_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM component WHERE id=NEW.component_id AND item_id=NEW.item_id) BEGIN SELECT RAISE(ABORT,'component mismatch'); END
--@@
CREATE TRIGGER calc_no_update BEFORE UPDATE ON calculation_event BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER calc_no_delete BEFORE DELETE ON calculation_event BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TABLE spectrum_record(id TEXT PRIMARY KEY NOT NULL, item_id TEXT NOT NULL REFERENCES item(id), component_id TEXT REFERENCES component(id), modality TEXT NOT NULL CHECK(modality IN ('raman','ftir','pl','uvvisnir','libs','edxrf','xrd')), axis TEXT NOT NULL, origin TEXT NOT NULL CHECK(origin IN ('measured','reference','simulated')), point_count INTEGER NOT NULL CHECK(point_count>0), data_json TEXT NOT NULL, source_label TEXT, created_at TEXT NOT NULL)
--@@
CREATE TRIGGER spectrum_scope BEFORE INSERT ON spectrum_record WHEN NEW.component_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM component WHERE id=NEW.component_id AND item_id=NEW.item_id) BEGIN SELECT RAISE(ABORT,'component mismatch'); END
--@@
CREATE TRIGGER qa_spectrum_scope_update BEFORE UPDATE ON spectrum_record WHEN NEW.component_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM component WHERE id=NEW.component_id AND item_id=NEW.item_id) BEGIN SELECT RAISE(ABORT,'component mismatch'); END
--@@
CREATE TABLE opal_assessment(id TEXT PRIMARY KEY NOT NULL, item_id TEXT NOT NULL REFERENCES item(id), component_id TEXT REFERENCES component(id), structure TEXT NOT NULL, construction TEXT NOT NULL, commercial_desc TEXT NOT NULL, body_tone TEXT NOT NULL, play_of_color TEXT NOT NULL, transparency TEXT NOT NULL, poc_pattern TEXT, matrix_pattern TEXT, brightness_scale TEXT NOT NULL, brightness_value TEXT, hydrophane TEXT NOT NULL, treatment TEXT NOT NULL, synthesis TEXT NOT NULL, stability TEXT NOT NULL, weight_method TEXT NOT NULL, evidence_notes TEXT, created_at TEXT NOT NULL)
--@@
CREATE TRIGGER opal_scope BEFORE INSERT ON opal_assessment WHEN NEW.component_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM component WHERE id=NEW.component_id AND item_id=NEW.item_id) BEGIN SELECT RAISE(ABORT,'component mismatch'); END
--@@
CREATE TRIGGER opal_pattern_guard BEFORE INSERT ON opal_assessment WHEN lower(NEW.play_of_color)='absent' AND NEW.poc_pattern IS NOT NULL AND length(trim(NEW.poc_pattern))>0 AND lower(trim(NEW.poc_pattern))<>'unknown' BEGIN SELECT RAISE(ABORT,'opal play-of-color contradiction'); END
--@@
CREATE TABLE party(id TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0), name TEXT NOT NULL)
--@@
CREATE TABLE ownership(id TEXT PRIMARY KEY NOT NULL, item_id TEXT NOT NULL REFERENCES item(id), party_id TEXT NOT NULL REFERENCES party(id), share_bp INTEGER NOT NULL CHECK(share_bp BETWEEN 1 AND 10000), effective_from TEXT NOT NULL, effective_to TEXT)
--@@
CREATE TRIGGER qa_ownership_insert BEFORE INSERT ON ownership WHEN typeof(NEW.share_bp)<>'integer' OR (NEW.effective_to IS NOT NULL AND NEW.effective_to<=NEW.effective_from) OR EXISTS (SELECT 1 FROM (SELECT NEW.effective_from AS t UNION SELECT effective_from FROM ownership WHERE item_id=NEW.item_id ) AS points WHERE points.t>=NEW.effective_from AND (NEW.effective_to IS NULL OR points.t<NEW.effective_to) AND NEW.share_bp+coalesce((SELECT sum(share_bp) FROM ownership WHERE item_id=NEW.item_id  AND effective_from<=points.t AND (effective_to IS NULL OR effective_to>points.t)),0)>10000) BEGIN SELECT RAISE(ABORT,'ownership overlap'); END
--@@
CREATE TRIGGER qa_ownership_update BEFORE UPDATE ON ownership WHEN typeof(NEW.share_bp)<>'integer' OR (NEW.effective_to IS NOT NULL AND NEW.effective_to<=NEW.effective_from) OR EXISTS (SELECT 1 FROM (SELECT NEW.effective_from AS t UNION SELECT effective_from FROM ownership WHERE item_id=NEW.item_id  AND id<>OLD.id) AS points WHERE points.t>=NEW.effective_from AND (NEW.effective_to IS NULL OR points.t<NEW.effective_to) AND NEW.share_bp+coalesce((SELECT sum(share_bp) FROM ownership WHERE item_id=NEW.item_id  AND id<>OLD.id AND effective_from<=points.t AND (effective_to IS NULL OR effective_to>points.t)),0)>10000) BEGIN SELECT RAISE(ABORT,'ownership overlap'); END
--@@
CREATE TABLE custody(id TEXT PRIMARY KEY NOT NULL, item_id TEXT NOT NULL REFERENCES item(id), party_id TEXT NOT NULL REFERENCES party(id), event_at TEXT NOT NULL, location TEXT, state TEXT NOT NULL DEFAULT 'in_house' CHECK(state IN ('in_house','memo_in','memo_out','consign_in','consign_out','exam','lab','repair','exhibition')))
--@@
CREATE TRIGGER custody_no_update BEFORE UPDATE ON custody BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER custody_no_delete BEFORE DELETE ON custody BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TABLE inventory(item_id TEXT PRIMARY KEY NOT NULL REFERENCES item(id), sku TEXT UNIQUE, quantity INTEGER CHECK(quantity>=0), weight_mct INTEGER CHECK(weight_mct>=0))
--@@
CREATE TRIGGER qa_inventory_insert BEFORE INSERT ON inventory WHEN (NEW.quantity IS NOT NULL AND typeof(NEW.quantity)<>'integer') OR (NEW.weight_mct IS NOT NULL AND typeof(NEW.weight_mct)<>'integer') BEGIN SELECT RAISE(ABORT,'integer quantity'); END
--@@
CREATE TRIGGER qa_inventory_update BEFORE UPDATE ON inventory WHEN (NEW.quantity IS NOT NULL AND typeof(NEW.quantity)<>'integer') OR (NEW.weight_mct IS NOT NULL AND typeof(NEW.weight_mct)<>'integer') BEGIN SELECT RAISE(ABORT,'integer quantity'); END
--@@
CREATE TABLE commercial_price(id TEXT PRIMARY KEY NOT NULL, item_id TEXT NOT NULL REFERENCES item(id), kind TEXT NOT NULL CHECK(kind IN ('cost','asking','realized','msrp','expense','minimum')), amount_minor INTEGER NOT NULL CHECK(typeof(amount_minor)='integer' AND amount_minor>=0), currency TEXT NOT NULL CHECK(length(currency)=3), effective_at TEXT NOT NULL)
--@@
CREATE TRIGGER price_no_update BEFORE UPDATE ON commercial_price BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER price_no_delete BEFORE DELETE ON commercial_price BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TABLE assignment(id TEXT PRIMARY KEY NOT NULL, client_id TEXT REFERENCES party(id), purpose TEXT, intended_users TEXT, scope_of_work TEXT, value_definition TEXT, examination_date TEXT, effective_date TEXT NOT NULL, limiting_conditions TEXT, created_at TEXT NOT NULL)
--@@
CREATE TABLE valuation(id TEXT PRIMARY KEY NOT NULL, assignment_id TEXT NOT NULL REFERENCES assignment(id), item_id TEXT NOT NULL REFERENCES item(id), amount_minor INTEGER CHECK(amount_minor>=0), currency TEXT CHECK(length(currency)=3), method_note TEXT, entered_by TEXT NOT NULL DEFAULT 'user', snapshot_json TEXT NOT NULL, created_at TEXT NOT NULL)
--@@
CREATE TABLE market_evidence(id TEXT PRIMARY KEY NOT NULL, valuation_id TEXT NOT NULL REFERENCES valuation(id), source_type TEXT NOT NULL, description TEXT, sale_date TEXT, amount_minor INTEGER CHECK(amount_minor>=0), currency TEXT CHECK(length(currency)=3), adjustments TEXT)
--@@
CREATE TABLE trade(id TEXT PRIMARY KEY NOT NULL, kind TEXT NOT NULL CHECK(kind IN ('memo','consignment')), direction TEXT NOT NULL CHECK(direction IN ('incoming','outgoing')), party_id TEXT NOT NULL REFERENCES party(id), due_date TEXT, status TEXT NOT NULL DEFAULT 'open' CHECK(status IN ('open','settled','cancelled')), commission_bp INTEGER CHECK(commission_bp BETWEEN 0 AND 10000), currency TEXT CHECK(length(currency)=3), created_at TEXT NOT NULL)
--@@
CREATE TABLE trade_line(id TEXT PRIMARY KEY NOT NULL, trade_id TEXT NOT NULL REFERENCES trade(id), item_id TEXT NOT NULL REFERENCES item(id), qty INTEGER NOT NULL CHECK(qty>0), weight_mct INTEGER CHECK(weight_mct>=0), sale_authorized INTEGER NOT NULL DEFAULT 0 CHECK(sale_authorized IN (0,1)), agreed_minor INTEGER CHECK(agreed_minor>=0))
--@@
CREATE TRIGGER line_allocation BEFORE INSERT ON trade_line WHEN (SELECT direction FROM trade WHERE id=NEW.trade_id)='outgoing' AND EXISTS(SELECT 1 FROM inventory WHERE item_id=NEW.item_id AND quantity IS NOT NULL) AND (NEW.qty+coalesce((SELECT sum(l.qty-coalesce((SELECT sum(d.qty) FROM disposition d WHERE d.line_id=l.id AND d.kind='return'),0)) FROM trade_line l JOIN trade t ON t.id=l.trade_id WHERE l.item_id=NEW.item_id AND t.direction='outgoing' AND t.status<>'cancelled'),0)>(SELECT quantity FROM inventory WHERE item_id=NEW.item_id) OR ((SELECT weight_mct FROM inventory WHERE item_id=NEW.item_id) IS NOT NULL AND (NEW.weight_mct IS NULL OR NEW.weight_mct+coalesce((SELECT sum(l.weight_mct-coalesce((SELECT sum(d.weight_mct) FROM disposition d WHERE d.line_id=l.id AND d.kind='return'),0)) FROM trade_line l JOIN trade t ON t.id=l.trade_id WHERE l.item_id=NEW.item_id AND t.direction='outgoing' AND t.status<>'cancelled'),0)>(SELECT weight_mct FROM inventory WHERE item_id=NEW.item_id)))) BEGIN SELECT RAISE(ABORT,'allocation limit'); END
--@@
CREATE TRIGGER qa_line_allocation_update BEFORE UPDATE ON trade_line WHEN (SELECT direction FROM trade WHERE id=NEW.trade_id)='outgoing' AND EXISTS(SELECT 1 FROM inventory WHERE item_id=NEW.item_id AND quantity IS NOT NULL) AND (NEW.qty+coalesce((SELECT sum(l.qty-coalesce((SELECT sum(d.qty) FROM disposition d WHERE d.line_id=l.id AND d.kind='return'),0)) FROM trade_line l JOIN trade t ON t.id=l.trade_id WHERE l.item_id=NEW.item_id AND l.id<>OLD.id AND t.direction='outgoing' AND t.status<>'cancelled'),0)>(SELECT quantity FROM inventory WHERE item_id=NEW.item_id) OR ((SELECT weight_mct FROM inventory WHERE item_id=NEW.item_id) IS NOT NULL AND (NEW.weight_mct IS NULL OR NEW.weight_mct+coalesce((SELECT sum(l.weight_mct-coalesce((SELECT sum(d.weight_mct) FROM disposition d WHERE d.line_id=l.id AND d.kind='return'),0)) FROM trade_line l JOIN trade t ON t.id=l.trade_id WHERE l.item_id=NEW.item_id AND l.id<>OLD.id AND t.direction='outgoing' AND t.status<>'cancelled'),0)>(SELECT weight_mct FROM inventory WHERE item_id=NEW.item_id)))) BEGIN SELECT RAISE(ABORT,'allocation limit'); END
--@@
CREATE TABLE disposition(id TEXT PRIMARY KEY NOT NULL, line_id TEXT NOT NULL REFERENCES trade_line(id), kind TEXT NOT NULL CHECK(kind IN ('sale','return')), qty INTEGER NOT NULL CHECK(qty>0), weight_mct INTEGER CHECK(weight_mct>=0), occurred_at TEXT NOT NULL DEFAULT '', sale_price_minor INTEGER CHECK(sale_price_minor>=0))
--@@
CREATE TRIGGER disposition_limit BEFORE INSERT ON disposition WHEN NEW.qty+coalesce((SELECT sum(qty) FROM disposition WHERE line_id=NEW.line_id),0)>(SELECT qty FROM trade_line WHERE id=NEW.line_id) OR (SELECT weight_mct FROM trade_line WHERE id=NEW.line_id) IS NOT NULL AND (NEW.weight_mct IS NULL OR NEW.weight_mct+coalesce((SELECT sum(weight_mct) FROM disposition WHERE line_id=NEW.line_id),0)>(SELECT weight_mct FROM trade_line WHERE id=NEW.line_id)) BEGIN SELECT RAISE(ABORT,'parcel limit'); END
--@@
CREATE TRIGGER qa_disposition_update BEFORE UPDATE ON disposition WHEN NEW.qty+coalesce((SELECT sum(qty) FROM disposition WHERE line_id=NEW.line_id AND id<>OLD.id),0)>(SELECT qty FROM trade_line WHERE id=NEW.line_id) OR (SELECT weight_mct FROM trade_line WHERE id=NEW.line_id) IS NOT NULL AND (NEW.weight_mct IS NULL OR NEW.weight_mct+coalesce((SELECT sum(weight_mct) FROM disposition WHERE line_id=NEW.line_id AND id<>OLD.id),0)>(SELECT weight_mct FROM trade_line WHERE id=NEW.line_id)) BEGIN SELECT RAISE(ABORT,'parcel limit'); END
--@@
CREATE TRIGGER disposition_sale_auth BEFORE INSERT ON disposition WHEN NEW.kind='sale' AND (SELECT sale_authorized FROM trade_line WHERE id=NEW.line_id)=0 BEGIN SELECT RAISE(ABORT,'sale not authorized'); END
--@@
CREATE TRIGGER qa_disposition_sale_auth_update BEFORE UPDATE ON disposition WHEN NEW.kind='sale' AND (SELECT sale_authorized FROM trade_line WHERE id=NEW.line_id)=0 BEGIN SELECT RAISE(ABORT,'sale not authorized'); END
--@@
CREATE TRIGGER disposition_exhaust BEFORE INSERT ON disposition WHEN (SELECT weight_mct FROM trade_line WHERE id=NEW.line_id) IS NOT NULL AND ((NEW.qty+coalesce((SELECT sum(qty) FROM disposition WHERE line_id=NEW.line_id),0)=(SELECT qty FROM trade_line WHERE id=NEW.line_id)) <> (NEW.weight_mct+coalesce((SELECT sum(weight_mct) FROM disposition WHERE line_id=NEW.line_id),0)=(SELECT weight_mct FROM trade_line WHERE id=NEW.line_id))) BEGIN SELECT RAISE(ABORT,'unreconciled weight'); END
--@@
CREATE TRIGGER qa_disposition_exhaust_update BEFORE UPDATE ON disposition WHEN (SELECT weight_mct FROM trade_line WHERE id=NEW.line_id) IS NOT NULL AND ((NEW.qty+coalesce((SELECT sum(qty) FROM disposition WHERE line_id=NEW.line_id AND id<>OLD.id),0)=(SELECT qty FROM trade_line WHERE id=NEW.line_id)) <> (NEW.weight_mct+coalesce((SELECT sum(weight_mct) FROM disposition WHERE line_id=NEW.line_id AND id<>OLD.id),0)=(SELECT weight_mct FROM trade_line WHERE id=NEW.line_id))) BEGIN SELECT RAISE(ABORT,'unreconciled weight'); END
--@@
CREATE TABLE settlement(id TEXT PRIMARY KEY NOT NULL, trade_id TEXT NOT NULL REFERENCES trade(id), kind TEXT NOT NULL CHECK(kind IN ('commission','expense','payment','proceeds')), amount_minor INTEGER NOT NULL CHECK(typeof(amount_minor)='integer' AND amount_minor>=0), currency TEXT NOT NULL CHECK(length(currency)=3), occurred_at TEXT NOT NULL, note TEXT)
--@@
CREATE TRIGGER trade_close_guard BEFORE UPDATE OF status ON trade WHEN NEW.status='settled' AND EXISTS(SELECT 1 FROM trade_line l WHERE l.trade_id=NEW.id AND (l.qty<>coalesce((SELECT sum(qty) FROM disposition WHERE line_id=l.id),0) OR (l.weight_mct IS NOT NULL AND l.weight_mct<>coalesce((SELECT sum(weight_mct) FROM disposition WHERE line_id=l.id),0)))) BEGIN SELECT RAISE(ABORT,'unreconciled trade'); END
--@@
CREATE TABLE set_member(set_id TEXT NOT NULL REFERENCES item(id), member_id TEXT NOT NULL REFERENCES item(id), CHECK(set_id<>member_id), PRIMARY KEY(set_id,member_id))
--@@
CREATE TRIGGER qa_set_insert BEFORE INSERT ON set_member WHEN EXISTS(WITH RECURSIVE descendants(id) AS (SELECT NEW.member_id UNION SELECT s.member_id FROM set_member s JOIN descendants d ON s.set_id=d.id ) SELECT 1 FROM descendants WHERE id=NEW.set_id) BEGIN SELECT RAISE(ABORT,'set cycle'); END
--@@
CREATE TRIGGER qa_set_update BEFORE UPDATE ON set_member WHEN EXISTS(WITH RECURSIVE descendants(id) AS (SELECT NEW.member_id UNION SELECT s.member_id FROM set_member s JOIN descendants d ON s.set_id=d.id WHERE NOT (s.set_id=OLD.set_id AND s.member_id=OLD.member_id)) SELECT 1 FROM descendants WHERE id=NEW.set_id) BEGIN SELECT RAISE(ABORT,'set cycle'); END
--@@
CREATE TABLE confidential_vault(id TEXT PRIMARY KEY NOT NULL, scope_type TEXT NOT NULL, scope_id TEXT NOT NULL, field_key TEXT NOT NULL, ciphertext_b64 TEXT NOT NULL, iv_b64 TEXT NOT NULL, key_alias TEXT NOT NULL, updated_at TEXT NOT NULL, UNIQUE(scope_type, scope_id, field_key))
--@@
CREATE TABLE history_event(id INTEGER PRIMARY KEY AUTOINCREMENT, item_id TEXT, at TEXT NOT NULL, domain TEXT NOT NULL, action TEXT NOT NULL, summary TEXT NOT NULL)
--@@
CREATE TRIGGER history_no_update BEFORE UPDATE ON history_event BEGIN SELECT RAISE(ABORT,'append-only'); END
--@@
CREATE TRIGGER history_no_delete BEFORE DELETE ON history_event BEGIN SELECT RAISE(ABORT,'append-only'); END
