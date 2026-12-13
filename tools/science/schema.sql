PRAGMA user_version = 1;
CREATE TABLE metadata (key TEXT PRIMARY KEY, value TEXT NOT NULL);
CREATE TABLE raw_record (
    source_table TEXT NOT NULL, source_row INTEGER NOT NULL, payload TEXT NOT NULL,
    PRIMARY KEY (source_table, source_row)
);
CREATE TABLE classification (id TEXT PRIMARY KEY, description TEXT);
CREATE TABLE crystal_class (id INTEGER PRIMARY KEY, system TEXT, point_group TEXT, space_group TEXT);
CREATE TABLE element (id INTEGER PRIMARY KEY, name TEXT, symbol TEXT);
CREATE TABLE luster (id INTEGER PRIMARY KEY, description TEXT);
CREATE TABLE mineral_group (name TEXT PRIMARY KEY);
CREATE TABLE mineral (
    id INTEGER PRIMARY KEY, name TEXT, formula_raw TEXT, formula_display TEXT,
    classification_id TEXT REFERENCES classification(id),
    crystal_class_id INTEGER REFERENCES crystal_class(id),
    group_name TEXT REFERENCES mineral_group(name), name_origin TEXT, description TEXT,
    material_kind TEXT CHECK (material_kind IN ('species','group','variety','mineraloid','organic','rock','synthetic'))
);
CREATE TABLE alternate_name (
    id INTEGER PRIMARY KEY, mineral_id INTEGER REFERENCES mineral(id), name TEXT,
    official_name TEXT, kind TEXT NOT NULL CHECK (kind IN ('legacy variety','synonym','historical','variety'))
);
CREATE TABLE locality (mineral_id INTEGER REFERENCES mineral(id), description TEXT NOT NULL, PRIMARY KEY (mineral_id, description));
CREATE TABLE physical (
    mineral_id INTEGER PRIMARY KEY REFERENCES mineral(id), hardness_min REAL, hardness_max REAL,
    density_min REAL, density_max REAL, luster TEXT, cleavage TEXT, tenacity TEXT, streak TEXT, color TEXT, opacity TEXT,
    CHECK (hardness_min <= hardness_max), CHECK (density_min <= density_max)
);
CREATE TABLE optical (
    mineral_id INTEGER PRIMARY KEY REFERENCES mineral(id), optical_type TEXT, optical_sign TEXT,
    ri_a_min REAL, ri_a_max REAL, ri_b_min REAL, ri_b_max REAL, ri_c_min REAL, ri_c_max REAL
);
CREATE TABLE crystallography (
    mineral_id INTEGER PRIMARY KEY REFERENCES mineral(id), habit TEXT, twinning TEXT, space_group TEXT,
    a_length REAL, b_length REAL, c_length REAL
);
CREATE TABLE mineral_element (
    mineral_id INTEGER REFERENCES mineral(id), element_id INTEGER REFERENCES element(id),
    PRIMARY KEY (mineral_id, element_id)
);
CREATE TABLE photo (
    id TEXT PRIMARY KEY, source_name TEXT NOT NULL, sha256 TEXT NOT NULL,
    width INTEGER, height INTEGER, readable INTEGER NOT NULL, attribution TEXT
);
CREATE TABLE mineral_photo (
    mineral_id INTEGER REFERENCES mineral(id), photo_id TEXT REFERENCES photo(id),
    PRIMARY KEY (mineral_id, photo_id)
);
CREATE TABLE scientific_reference (id INTEGER PRIMARY KEY, citation TEXT NOT NULL, url TEXT);
CREATE TABLE mineral_reference (
    mineral_id INTEGER REFERENCES mineral(id), reference_id INTEGER REFERENCES scientific_reference(id),
    PRIMARY KEY (mineral_id, reference_id)
);
CREATE TABLE occurrence (
    id INTEGER PRIMARY KEY, mineral_id INTEGER NOT NULL REFERENCES mineral(id), description TEXT NOT NULL,
    reference_id INTEGER REFERENCES scientific_reference(id)
);
CREATE TABLE mineral_association (
    mineral_id INTEGER REFERENCES mineral(id), associated_id INTEGER REFERENCES mineral(id),
    reference_id INTEGER REFERENCES scientific_reference(id),
    PRIMARY KEY (mineral_id, associated_id), CHECK (mineral_id <> associated_id)
);
CREATE TABLE gemological_property (
    id INTEGER PRIMARY KEY, mineral_id INTEGER NOT NULL REFERENCES mineral(id), property TEXT NOT NULL,
    value TEXT NOT NULL, reference_id INTEGER REFERENCES scientific_reference(id)
);
CREATE TABLE gem_relationship (
    mineral_id INTEGER REFERENCES mineral(id), related_id INTEGER REFERENCES mineral(id),
    kind TEXT CHECK (kind IN ('simulant','synthetic counterpart')), reference_id INTEGER REFERENCES scientific_reference(id),
    PRIMARY KEY (mineral_id, related_id, kind), CHECK (mineral_id <> related_id)
);
CREATE TABLE treatment (
    id INTEGER PRIMARY KEY, mineral_id INTEGER NOT NULL REFERENCES mineral(id), description TEXT NOT NULL,
    reference_id INTEGER REFERENCES scientific_reference(id)
);
CREATE TABLE spectrum (
    id INTEGER PRIMARY KEY, mineral_id INTEGER NOT NULL REFERENCES mineral(id), technique TEXT NOT NULL,
    x_units TEXT NOT NULL, y_units TEXT NOT NULL, reference_id INTEGER REFERENCES scientific_reference(id)
);
CREATE TABLE spectrum_point (
    spectrum_id INTEGER REFERENCES spectrum(id), position REAL, intensity REAL NOT NULL,
    PRIMARY KEY (spectrum_id, position)
);
CREATE TABLE glossary (term TEXT PRIMARY KEY, definition TEXT NOT NULL, reference_id INTEGER REFERENCES scientific_reference(id));
CREATE INDEX hardness_range ON physical(hardness_min, hardness_max);
CREATE INDEX density_range ON physical(density_min, density_max);
CREATE INDEX ri_a_range ON optical(ri_a_min, ri_a_max);
CREATE INDEX alternate_name_mineral ON alternate_name(mineral_id);
CREATE VIRTUAL TABLE mineral_search USING fts4(name, formula, alternate_names, search_context, tokenize=unicode61);
