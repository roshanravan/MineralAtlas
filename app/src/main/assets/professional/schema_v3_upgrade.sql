-- MineralAtlas professional record database, additive schema v3 (v1.7.0 GemColor Integration).
-- Strictly additive migration on top of schema_v1.sql (32 tables, 36 triggers) +
-- schema_v2_upgrade.sql (15 Cycle II tables, 35 triggers) -> 51 total DDL tables, 75 triggers, 4 indexes.
-- ZERO alterations to any v1 or v2 table, column, or trigger.
-- Statements separated by standalone --@@ delimiter lines matching ProfDbHelper.
-- 100% compatible with Android API 26 (SQLite 3.19) through API 36 (SQLite 3.45+):
-- uses deterministic integer arithmetic & IN-list CHECKs only (zero date() or json_valid() in CHECK).
CREATE TABLE IF NOT EXISTS color_grading_assessment(
    id                        TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0),
    item_id                   TEXT NOT NULL REFERENCES item(id) ON DELETE CASCADE,
    component_id              TEXT REFERENCES component(id) ON DELETE CASCADE,
    lab_report_id             TEXT REFERENCES lab_report(id) ON DELETE SET NULL,
    material_mode             TEXT NOT NULL CHECK(material_mode IN ('colored_stone','fancy_diamond','near_colorless_diamond')),
    basis                     TEXT NOT NULL CHECK(basis IN ('observed','measured','estimated','reported','opinion','unknown')),
    confidence_tier           TEXT NOT NULL CHECK(confidence_tier IN ('tier_a_spectroscopic','tier_b_calibrated','tier_c_experimental','visual_controlled','visual_casual')),
    measurement_method        TEXT NOT NULL CHECK(measurement_method IN ('visual_graded','calibrated_photo','uncalibrated_photo','uvvis_spectrophotometer','lab_report_transcribed')),
    viewing_illuminant        TEXT NOT NULL DEFAULT 'D65' CHECK(viewing_illuminant IN ('D65','D55','C','A','LED_UNKNOWN','MIXED','UNKNOWN')),
    surround_munsell          TEXT DEFAULT 'N6',
    color_distribution        TEXT CHECK(color_distribution IS NULL OR color_distribution IN ('even','moderately_even','uneven','zoned','parti_colored','unknown')),
    color_zoning_level        TEXT CHECK(color_zoning_level IS NULL OR color_zoning_level IN ('none','weak','moderate','strong','unknown')),
    pleochroism_type          TEXT CHECK(pleochroism_type IS NULL OR pleochroism_type IN ('none','dichroic','trichroic','unknown')),
    pleochroism_strength      TEXT CHECK(pleochroism_strength IS NULL OR pleochroism_strength IN ('none','weak','moderate','strong','extreme','unknown')),
    color_change_strength     TEXT CHECK(color_change_strength IS NULL OR color_change_strength IN ('none','weak_shift','moderate','strong','dramatic','unknown')),
    color_change_delta_h      REAL CHECK(color_change_delta_h IS NULL OR (color_change_delta_h>=0 AND color_change_delta_h<=180)),
    color_change_delta_e00    REAL CHECK(color_change_delta_e00 IS NULL OR color_change_delta_e00>=0),
    light_return_pct          INTEGER CHECK(light_return_pct IS NULL OR (typeof(light_return_pct)='integer' AND light_return_pct BETWEEN 0 AND 100)),
    windowing_pct             INTEGER CHECK(windowing_pct IS NULL OR (typeof(windowing_pct)='integer' AND windowing_pct BETWEEN 0 AND 100)),
    extinction_pct            INTEGER CHECK(extinction_pct IS NULL OR (typeof(extinction_pct)='integer' AND extinction_pct BETWEEN 0 AND 100)),
    glare_pct                 INTEGER CHECK(glare_pct IS NULL OR (typeof(glare_pct)='integer' AND glare_pct BETWEEN 0 AND 100)),
    cut_optics_basis          TEXT CHECK(cut_optics_basis IS NULL OR cut_optics_basis IN ('visual_estimate','photo_experimental','educational_simulation','unknown')),
    calibration_mode          TEXT CHECK(calibration_mode IS NULL OR calibration_mode IN ('none','gray_card','colorchecker_24','spectrometer')),
    calibration_residual_de00 REAL CHECK(calibration_residual_de00 IS NULL OR calibration_residual_de00>=0),
    notes                     TEXT,
    created_at                TEXT NOT NULL CHECK(
        substr(created_at,1,10) GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'
        AND CAST(substr(created_at,1,4) AS INTEGER) BETWEEN 1900 AND 2999
        AND CAST(substr(created_at,6,2) AS INTEGER) BETWEEN 1 AND 12
        AND CAST(substr(created_at,9,2) AS INTEGER) BETWEEN 1 AND (
            CASE CAST(substr(created_at,6,2) AS INTEGER)
                WHEN 2 THEN CASE WHEN (CAST(substr(created_at,1,4) AS INTEGER)%400=0) OR (CAST(substr(created_at,1,4) AS INTEGER)%4=0 AND CAST(substr(created_at,1,4) AS INTEGER)%100!=0) THEN 29 ELSE 28 END
                WHEN 4 THEN 30 WHEN 6 THEN 30 WHEN 9 THEN 30 WHEN 11 THEN 30 ELSE 31
            END
        )
    ),
    updated_at                TEXT NOT NULL CHECK(
        substr(updated_at,1,10) GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'
        AND CAST(substr(updated_at,1,4) AS INTEGER) BETWEEN 1900 AND 2999
        AND CAST(substr(updated_at,6,2) AS INTEGER) BETWEEN 1 AND 12
        AND CAST(substr(updated_at,9,2) AS INTEGER) BETWEEN 1 AND (
            CASE CAST(substr(updated_at,6,2) AS INTEGER)
                WHEN 2 THEN CASE WHEN (CAST(substr(updated_at,1,4) AS INTEGER)%400=0) OR (CAST(substr(updated_at,1,4) AS INTEGER)%4=0 AND CAST(substr(updated_at,1,4) AS INTEGER)%100!=0) THEN 29 ELSE 28 END
                WHEN 4 THEN 30 WHEN 6 THEN 30 WHEN 9 THEN 30 WHEN 11 THEN 30 ELSE 31
            END
        )
        AND updated_at>=created_at
    ),
    CHECK(coalesce(light_return_pct,0) + coalesce(windowing_pct,0) + coalesce(extinction_pct,0) <= 100)
)
--@@
CREATE TRIGGER IF NOT EXISTS v3_color_assess_scope_ins BEFORE INSERT ON color_grading_assessment
WHEN (NEW.component_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM component WHERE id=NEW.component_id AND item_id=NEW.item_id))
  OR (NEW.lab_report_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM lab_report WHERE id=NEW.lab_report_id AND item_id=NEW.item_id))
BEGIN SELECT RAISE(ABORT,'component or lab_report item mismatch'); END
--@@
CREATE TRIGGER IF NOT EXISTS v3_color_assess_scope_upd BEFORE UPDATE ON color_grading_assessment
WHEN (NEW.component_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM component WHERE id=NEW.component_id AND item_id=NEW.item_id))
  OR (NEW.lab_report_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM lab_report WHERE id=NEW.lab_report_id AND item_id=NEW.item_id))
BEGIN SELECT RAISE(ABORT,'component or lab_report item mismatch'); END
--@@
CREATE INDEX IF NOT EXISTS idx_color_assess_item ON color_grading_assessment(item_id, component_id)
--@@
CREATE TABLE IF NOT EXISTS color_observation(
    id                        TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0),
    assessment_id             TEXT NOT NULL REFERENCES color_grading_assessment(id) ON DELETE CASCADE,
    role                      TEXT NOT NULL CHECK(role IN ('primary_faceup','secondary_flash_1','secondary_flash_2','pleochroic_o','pleochroic_e','pleochroic_alpha','pleochroic_beta','pleochroic_gamma','color_change_daylight','color_change_incandescent','uv_lw_fluorescence','uv_sw_fluorescence')),
    illuminant_code           TEXT NOT NULL DEFAULT 'D65' CHECK(illuminant_code IN ('D65','D55','C','A','UV_365','UV_254','UNKNOWN')),
    hue_sector_31             INTEGER CHECK(hue_sector_31 IS NULL OR (typeof(hue_sector_31)='integer' AND hue_sector_31 BETWEEN 1 AND 31)),
    hue_label                 TEXT,
    tone_level                INTEGER CHECK(tone_level IS NULL OR (typeof(tone_level)='integer' AND tone_level BETWEEN 0 AND 10)),
    saturation_level          INTEGER CHECK(saturation_level IS NULL OR (typeof(saturation_level)='integer' AND saturation_level BETWEEN 1 AND 6)),
    fancy_grade_code          TEXT,
    fancy_primary_hue         TEXT,
    fancy_modifier_1          TEXT,
    fancy_modifier_2          TEXT,
    optical_cause             TEXT CHECK(optical_cause IS NULL OR optical_cause IN ('body_color','pleochroism','color_zoning','dispersion','fluorescence','phenomenon','unknown')),
    strength_note             TEXT,
    cie_lab_l                 REAL CHECK(cie_lab_l IS NULL OR cie_lab_l BETWEEN 0 AND 100),
    cie_lab_a                 REAL,
    cie_lab_b                 REAL,
    oklch_l                   REAL CHECK(oklch_l IS NULL OR oklch_l BETWEEN 0 AND 1),
    oklch_c                   REAL CHECK(oklch_c IS NULL OR oklch_c>=0),
    oklch_h                   REAL CHECK(oklch_h IS NULL OR (oklch_h>=0 AND oklch_h<360)),
    munsell_notation          TEXT,
    srgb_hex_mapped           TEXT CHECK(srgb_hex_mapped IS NULL OR (length(srgb_hex_mapped)=7 AND srgb_hex_mapped GLOB '#[0-9A-Fa-f][0-9A-Fa-f][0-9A-Fa-f][0-9A-Fa-f][0-9A-Fa-f][0-9A-Fa-f]')),
    is_in_srgb_gamut          INTEGER CHECK(is_in_srgb_gamut IS NULL OR is_in_srgb_gamut IN (0,1)),
    cluster_share_pct         REAL CHECK(cluster_share_pct IS NULL OR (cluster_share_pct>=0 AND cluster_share_pct<=100)),
    UNIQUE(assessment_id, role)
)
--@@
CREATE INDEX IF NOT EXISTS idx_color_obs_assessment ON color_observation(assessment_id)
--@@
CREATE TABLE IF NOT EXISTS colored_stone_valuation_bracket(
    id                        TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0),
    source_name               TEXT NOT NULL CHECK(length(trim(source_name))>0),
    license_scope             TEXT NOT NULL CHECK(license_scope IN ('user_private','public_auction_comp','licensed_feed')),
    market_level              TEXT NOT NULL CHECK(market_level IN ('wholesale','retail_replacement','auction_hammer')),
    species_variety           TEXT NOT NULL CHECK(length(trim(species_variety))>0),
    shape_code                TEXT,
    sizing_mode               TEXT NOT NULL CHECK(sizing_mode IN ('carat_range','calibrated_mm')),
    carat_min                 REAL CHECK(carat_min IS NULL OR carat_min>0),
    carat_max                 REAL CHECK(carat_max IS NULL OR carat_max>0),
    calibrated_mm_spec        TEXT,
    quality_tier              TEXT NOT NULL CHECK(length(trim(quality_tier))>0),
    baseline_treatment        TEXT NOT NULL CHECK(length(trim(baseline_treatment))>0),
    price_unit                TEXT NOT NULL CHECK(price_unit IN ('per_carat','per_piece')),
    price_low_minor           INTEGER NOT NULL CHECK(typeof(price_low_minor)='integer' AND price_low_minor>=0),
    price_mid_minor           INTEGER CHECK(price_mid_minor IS NULL OR (typeof(price_mid_minor)='integer' AND price_mid_minor>=price_low_minor AND price_mid_minor<=price_high_minor)),
    price_high_minor          INTEGER NOT NULL CHECK(typeof(price_high_minor)='integer' AND price_high_minor>=price_low_minor),
    currency                  TEXT NOT NULL CHECK(currency IN (
        'AED','AFN','ALL','AMD','ANG','AOA','ARS','AUD','AWG','AZN',
        'BAM','BBD','BDT','BGN','BHD','BIF','BMD','BND','BOB','BRL',
        'BSD','BTN','BWP','BYN','BZD','CAD','CDF','CHF','CLP','CNY',
        'COP','CRC','CUP','CVE','CZK','DJF','DKK','DOP','DZD','EGP',
        'ERN','ETB','EUR','FJD','FKP','GBP','GEL','GHS','GIP','GMD',
        'GNF','GTQ','GYD','HKD','HNL','HTG','HUF','IDR','ILS','INR',
        'IQD','IRR','ISK','JMD','JOD','JPY','KES','KGS','KHR','KMF',
        'KPW','KRW','KWD','KYD','KZT','LAK','LBP','LKR','LRD','LSL',
        'LYD','MAD','MDL','MGA','MKD','MMK','MNT','MOP','MRU','MUR',
        'MVR','MWK','MXN','MYR','MZN','NAD','NGN','NIO','NOK','NPR',
        'NZD','OMR','PAB','PEN','PGK','PHP','PKR','PLN','PYG','QAR',
        'RON','RSD','RUB','RWF','SAR','SBD','SCR','SDG','SEK','SGD',
        'SHP','SLE','SOS','SRD','SSP','STN','SVC','SYP','SZL','THB',
        'TJS','TMT','TND','TOP','TRY','TTD','TWD','TZS','UAH','UGX',
        'USD','UYU','UZS','VED','VES','VND','VUV','WST','XAF','XCD',
        'XCG','XOF','XPF','YER','ZAR','ZMW','ZWG'
    )),
    currency_minor_digits     INTEGER NOT NULL DEFAULT 2 CHECK(typeof(currency_minor_digits)='integer' AND currency_minor_digits BETWEEN 0 AND 4),
    effective_date            TEXT NOT NULL CHECK(
        effective_date GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'
        AND CAST(substr(effective_date,1,4) AS INTEGER) BETWEEN 1900 AND 2999
        AND CAST(substr(effective_date,6,2) AS INTEGER) BETWEEN 1 AND 12
        AND CAST(substr(effective_date,9,2) AS INTEGER) BETWEEN 1 AND (
            CASE CAST(substr(effective_date,6,2) AS INTEGER)
                WHEN 2 THEN CASE WHEN (CAST(substr(effective_date,1,4) AS INTEGER)%400=0) OR (CAST(substr(effective_date,1,4) AS INTEGER)%4=0 AND CAST(substr(effective_date,1,4) AS INTEGER)%100!=0) THEN 29 ELSE 28 END
                WHEN 4 THEN 30 WHEN 6 THEN 30 WHEN 9 THEN 30 WHEN 11 THEN 30 ELSE 31
            END
        )
    ),
    expires_at                TEXT CHECK(expires_at IS NULL OR (
        expires_at GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'
        AND CAST(substr(expires_at,1,4) AS INTEGER) BETWEEN 1900 AND 2999
        AND CAST(substr(expires_at,6,2) AS INTEGER) BETWEEN 1 AND 12
        AND CAST(substr(expires_at,9,2) AS INTEGER) BETWEEN 1 AND (
            CASE CAST(substr(expires_at,6,2) AS INTEGER)
                WHEN 2 THEN CASE WHEN (CAST(substr(expires_at,1,4) AS INTEGER)%400=0) OR (CAST(substr(expires_at,1,4) AS INTEGER)%4=0 AND CAST(substr(expires_at,1,4) AS INTEGER)%100!=0) THEN 29 ELSE 28 END
                WHEN 4 THEN 30 WHEN 6 THEN 30 WHEN 9 THEN 30 WHEN 11 THEN 30 ELSE 31
            END
        )
        AND expires_at>=effective_date
    )),
    notes                     TEXT,
    created_at                TEXT NOT NULL CHECK(
        substr(created_at,1,10) GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'
        AND CAST(substr(created_at,1,4) AS INTEGER) BETWEEN 1900 AND 2999
        AND CAST(substr(created_at,6,2) AS INTEGER) BETWEEN 1 AND 12
        AND CAST(substr(created_at,9,2) AS INTEGER) BETWEEN 1 AND (
            CASE CAST(substr(created_at,6,2) AS INTEGER)
                WHEN 2 THEN CASE WHEN (CAST(substr(created_at,1,4) AS INTEGER)%400=0) OR (CAST(substr(created_at,1,4) AS INTEGER)%4=0 AND CAST(substr(created_at,1,4) AS INTEGER)%100!=0) THEN 29 ELSE 28 END
                WHEN 4 THEN 30 WHEN 6 THEN 30 WHEN 9 THEN 30 WHEN 11 THEN 30 ELSE 31
            END
        )
    ),
    CHECK(
        (sizing_mode='carat_range' AND carat_min IS NOT NULL AND carat_max IS NOT NULL AND carat_min<=carat_max AND calibrated_mm_spec IS NULL)
        OR
        (sizing_mode='calibrated_mm' AND calibrated_mm_spec IS NOT NULL AND length(trim(calibrated_mm_spec))>0 AND carat_min IS NULL AND carat_max IS NULL)
    )
)
--@@
CREATE INDEX IF NOT EXISTS idx_cs_val_lookup ON colored_stone_valuation_bracket(species_variety, sizing_mode, effective_date)
--@@
CREATE TABLE IF NOT EXISTS valuation_adjustment_rule(
    id                        TEXT PRIMARY KEY NOT NULL CHECK(length(trim(id))>0),
    bracket_id                TEXT REFERENCES colored_stone_valuation_bracket(id) ON DELETE CASCADE,
    source_name               TEXT NOT NULL CHECK(length(trim(source_name))>0),
    species_variety           TEXT CHECK(species_variety IS NULL OR length(trim(species_variety))>0),
    factor_type               TEXT NOT NULL CHECK(factor_type IN ('enhancement','origin','cut_windowing','cut_extinction','fluorescence','lab_cert','retail_markup')),
    factor_key                TEXT NOT NULL CHECK(length(trim(factor_key))>0),
    multiplier_min_bp         INTEGER NOT NULL CHECK(typeof(multiplier_min_bp)='integer' AND multiplier_min_bp BETWEEN 500 AND 50000),
    multiplier_max_bp         INTEGER NOT NULL CHECK(typeof(multiplier_max_bp)='integer' AND multiplier_max_bp BETWEEN multiplier_min_bp AND 50000),
    notes                     TEXT,
    effective_date            TEXT NOT NULL CHECK(
        effective_date GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'
        AND CAST(substr(effective_date,1,4) AS INTEGER) BETWEEN 1900 AND 2999
        AND CAST(substr(effective_date,6,2) AS INTEGER) BETWEEN 1 AND 12
        AND CAST(substr(effective_date,9,2) AS INTEGER) BETWEEN 1 AND (
            CASE CAST(substr(effective_date,6,2) AS INTEGER)
                WHEN 2 THEN CASE WHEN (CAST(substr(effective_date,1,4) AS INTEGER)%400=0) OR (CAST(substr(effective_date,1,4) AS INTEGER)%4=0 AND CAST(substr(effective_date,1,4) AS INTEGER)%100!=0) THEN 29 ELSE 28 END
                WHEN 4 THEN 30 WHEN 6 THEN 30 WHEN 9 THEN 30 WHEN 11 THEN 30 ELSE 31
            END
        )
    ),
    expires_at                TEXT CHECK(expires_at IS NULL OR (
        expires_at GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'
        AND CAST(substr(expires_at,1,4) AS INTEGER) BETWEEN 1900 AND 2999
        AND CAST(substr(expires_at,6,2) AS INTEGER) BETWEEN 1 AND 12
        AND CAST(substr(expires_at,9,2) AS INTEGER) BETWEEN 1 AND (
            CASE CAST(substr(expires_at,6,2) AS INTEGER)
                WHEN 2 THEN CASE WHEN (CAST(substr(expires_at,1,4) AS INTEGER)%400=0) OR (CAST(substr(expires_at,1,4) AS INTEGER)%4=0 AND CAST(substr(expires_at,1,4) AS INTEGER)%100!=0) THEN 29 ELSE 28 END
                WHEN 4 THEN 30 WHEN 6 THEN 30 WHEN 9 THEN 30 WHEN 11 THEN 30 ELSE 31
            END
        )
        AND expires_at>=effective_date
    ))
)
--@@
CREATE TRIGGER IF NOT EXISTS v3_val_adj_bracket_species_ins BEFORE INSERT ON valuation_adjustment_rule
WHEN NEW.bracket_id IS NOT NULL AND NEW.species_variety IS NOT NULL AND NOT EXISTS(
    SELECT 1 FROM colored_stone_valuation_bracket WHERE id=NEW.bracket_id AND species_variety=NEW.species_variety
)
BEGIN SELECT RAISE(ABORT,'valuation adjustment rule species mismatch with parent bracket'); END
--@@
CREATE TRIGGER IF NOT EXISTS v3_val_adj_bracket_species_upd BEFORE UPDATE ON valuation_adjustment_rule
WHEN NEW.bracket_id IS NOT NULL AND NEW.species_variety IS NOT NULL AND NOT EXISTS(
    SELECT 1 FROM colored_stone_valuation_bracket WHERE id=NEW.bracket_id AND species_variety=NEW.species_variety
)
BEGIN SELECT RAISE(ABORT,'valuation adjustment rule species mismatch with parent bracket'); END
--@@
CREATE INDEX IF NOT EXISTS idx_val_adj_bracket ON valuation_adjustment_rule(bracket_id, species_variety, factor_type)
--@@
INSERT OR REPLACE INTO meta(key, value) VALUES ('schema_version', '3')
