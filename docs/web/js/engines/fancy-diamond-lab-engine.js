/**
 * MineralAtlas Web — Fancy Color Diamond Science & Studies Engine (Pure JS, zero DOM)
 *
 * Lazy-loads docs/web/data/fancy_diamond_lab.json (exported from laboratories/diamonds.sqlite):
 * - 13 verified causes of color (atomic defects, spectral features, stability)
 * - 6 diamond types (IaA, IaB, IaAB, Ib, IIa, IIb)
 * - 7 origin & treatment screening protocols (HPHT, Irradiation, CVD, coatings)
 * - 10 commercial & trade terminology records with official GIA equivalents
 * - 6 published GIA G&G studies (74 statistical series + 8 grade breakdown rows)
 * - 22 historic notable colored diamonds
 */

const DATA_URL = new URL('../../data/fancy_diamond_lab.json', import.meta.url).href;

let _cache = null;
let _inflight = null;

export function getFancyDiamondLabData() {
  return _cache;
}

export function setFancyDiamondLabData(data) {
  _cache = data;
  return _cache;
}

export async function loadFancyDiamondLabData(fetchImpl = globalThis.fetch) {
  if (_cache) return _cache;
  if (_inflight) return _inflight;
  _inflight = Promise.resolve()
    .then(() => fetchImpl(DATA_URL))
    .then(resp => {
      if (!resp || !resp.ok) throw new Error(`Failed to load fancy_diamond_lab.json (${resp?.status ?? 'network'})`);
      return resp.json();
    })
    .then(json => {
      _cache = json;
      return json;
    })
    .finally(() => {
      _inflight = null;
    });
  return _inflight;
}

function norm(s) {
  return String(s ?? '').trim().toLowerCase();
}

export function formatCitation(data, sourceId, locator) {
  const src = data?.sources?.[sourceId];
  if (!src) return locator ? String(locator) : '';
  const bits = [src.author, src.title, src.publisher, src.year ? `(${src.year})` : ''].filter(Boolean);
  return locator ? `${bits.join(' — ')} [${locator}]` : bits.join(' — ');
}

export function filterColorCauses(data, { query = '', diamondType = 'ALL', hue = '' } = {}) {
  const rows = data?.colorCauses || [];
  const q = norm(query);
  const dt = norm(diamondType);
  const h = norm(hue);
  return rows.filter(r => {
    if (dt && dt !== 'all' && !norm(r.diamond_types).includes(dt)) return false;
    if (h && !norm(r.typical_hues).includes(h)) return false;
    if (!q) return true;
    const hay = norm([
      r.name, r.defect_code, r.optical_mechanism, r.spectral_features,
      r.typical_hues, r.diamond_types, r.luminescence, r.stability_notes,
    ].join(' '));
    return hay.includes(q);
  });
}

export function filterTreatmentsScreening(data, { query = '', category = 'ALL' } = {}) {
  const rows = data?.treatmentsScreening || [];
  const q = norm(query);
  const cat = norm(category);
  return rows.filter(r => {
    if (cat && cat !== 'all' && norm(r.category) !== cat) return false;
    if (!q) return true;
    const hay = norm([
      r.process_name, r.category, r.target_colors,
      r.visual_microscopic_cues, r.spectroscopic_lab_cues,
      r.reporting_policy, r.caution_note,
    ].join(' '));
    return hay.includes(q);
  });
}

export function filterTerminology(data, { query = '', classification = 'ALL' } = {}) {
  const rows = data?.terminology || [];
  const q = norm(query);
  const cls = norm(classification);
  return rows.filter(r => {
    if (cls && cls !== 'all' && norm(r.classification) !== cls) return false;
    if (!q) return true;
    const hay = norm([
      r.term, r.classification, r.official_gia_equivalent,
      r.description, r.trade_caution,
    ].join(' '));
    return hay.includes(q);
  });
}

export function filterNotableDiamonds(data, { query = '', diamondType = 'ALL', sortBy = 'weight_desc' } = {}) {
  const rows = [...(data?.notableDiamonds || [])];
  const q = norm(query);
  const dt = norm(diamondType);
  const filtered = rows.filter(r => {
    if (dt && dt !== 'all' && !norm(r.diamond_type).includes(dt)) return false;
    if (!q) return true;
    const hay = norm([
      r.name, r.gia_color_grade, r.diamond_type, r.cut_shape,
      r.clarity_grade, r.origin_provenance, r.scientific_highlights,
    ].join(' '));
    return hay.includes(q);
  });
  filtered.sort((a, b) => {
    if (sortBy === 'name_asc') return String(a.name).localeCompare(String(b.name));
    if (sortBy === 'year_desc') return (Number(b.notable_year) || 0) - (Number(a.notable_year) || 0);
    return (Number(b.weight_ct) || 0) - (Number(a.weight_ct) || 0);
  });
  return filtered;
}

export function groupStudySeries(study) {
  const map = new Map();
  for (const row of study?.series || []) {
    const key = row.series_name || 'Distribution';
    if (!map.has(key)) map.set(key, []);
    map.get(key).push(row);
  }
  return [...map.entries()].map(([name, rows]) => ({
    name,
    metricUnit: rows[0]?.metric_unit || '',
    rows: rows.sort((a, b) => (a.display_order ?? 0) - (b.display_order ?? 0)),
  }));
}

export function formatScienceCopySummary(section, item, data) {
  if (!item) return '';
  if (section === 'cause') {
    return [
      `Diamond Cause of Color: ${item.name} (${item.defect_code || 'N/A'})`,
      `Typical Hues: ${item.typical_hues || '—'}`,
      `Diamond Types: ${item.diamond_types || '—'}`,
      `Optical Mechanism: ${item.optical_mechanism || '—'}`,
      `Spectral Features: ${item.spectral_features || '—'}`,
      `Luminescence: ${item.luminescence || '—'}`,
      `Stability Notes: ${item.stability_notes || '—'}`,
      `Source: ${formatCitation(data, item.source_id, item.locator)}`,
    ].join('\n');
  }
  if (section === 'type') {
    return [
      `Diamond Type ${item.type_code} (${item.parent_type || ''})`,
      `Impurity Structure: ${item.impurity_structure || '—'}`,
      `IR Features: ${item.ir_features || '—'}`,
      `SWUV Transparency: ${item.swuv_transparency || '—'}`,
      `Conductivity: ${item.electrical_conductivity || '—'}`,
      `Typical Colors: ${item.typical_colors || '—'}`,
      `Rarity: ${item.rarity_note || '—'}`,
      `Source: ${formatCitation(data, item.source_id, item.locator)}`,
    ].join('\n');
  }
  if (section === 'treatment') {
    return [
      `Screening & Treatment: ${item.process_name} [${item.category || ''}]`,
      `Target Colors: ${item.target_colors || '—'}`,
      `Visual/Microscopic Cues: ${item.visual_microscopic_cues || '—'}`,
      `Spectroscopic/Lab Cues: ${item.spectroscopic_lab_cues || '—'}`,
      `Reporting Policy: ${item.reporting_policy || '—'}`,
      `Caution: ${item.caution_note || '—'}`,
      `Source: ${formatCitation(data, item.source_id, item.locator)}`,
    ].join('\n');
  }
  if (section === 'notable') {
    return [
      `Notable Colored Diamond: ${item.name}`,
      `Weight: ${item.weight_ct != null ? `${item.weight_ct} ct` : '—'} | Shape: ${item.cut_shape || '—'}`,
      `GIA Color Grade: ${item.gia_color_grade || '—'} | Clarity: ${item.clarity_grade || '—'} | Type: ${item.diamond_type || '—'}`,
      `Year: ${item.notable_year || '—'} | Provenance: ${item.origin_provenance || '—'}`,
      `Scientific Highlights: ${item.scientific_highlights || '—'}`,
      `Source: ${formatCitation(data, item.source_id, item.locator)}`,
    ].join('\n');
  }
  return [
    `${item.title} (${item.year || ''})`,
    `Authors: ${item.authors || '—'} | Sample: ${item.sample_size || '—'} | Focus: ${item.hue_focus || '—'}`,
    `Summary: ${item.summary || '—'}`,
    `Source: ${formatCitation(data, item.source_id, item.locator)}`,
  ].join('\n');
}
