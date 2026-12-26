/**
 * MineralAtlas Web — Pearl Encyclopedia, Species, X-Ray ID & Treatments Engine (Pure JS, zero DOM)
 *
 * Lazy-loads docs/web/data/pearl_encyclopedia.json (exported from laboratories/pearls.sqlite):
 * - 15 mollusk species (Akoya, South Sea, Tahitian, Freshwater, Conch, Melo, Abalone, Pipi, Quahog, etc.)
 * - 9 treatments & laboratory testing protocols (X-radiography, micro-CT, SSEF, dyeing, irradiation, bleaching)
 * - 34 GIA Value Factor reference definitions
 * - 13 pearl shapes, 9 overtones, 8 strand standards, 14 terminology entries, 2 published studies
 */

const DATA_URL = new URL('../../data/pearl_encyclopedia.json', import.meta.url).href;

let _cache = null;
let _inflight = null;

export function getPearlEncyclopediaData() {
  return _cache;
}

export function setPearlEncyclopediaData(data) {
  _cache = data;
  return _cache;
}

export async function loadPearlEncyclopediaData(fetchImpl = globalThis.fetch) {
  if (_cache) return _cache;
  if (_inflight) return _inflight;
  _inflight = Promise.resolve()
    .then(() => fetchImpl(DATA_URL))
    .then(resp => {
      if (!resp || !resp.ok) throw new Error(`Failed to load pearl_encyclopedia.json (${resp?.status ?? 'network'})`);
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

export function formatPearlCitation(data, sourceId, locator) {
  const src = data?.sources?.[sourceId];
  if (!src) return locator ? String(locator) : '';
  const bits = [src.author, src.title, src.publisher, src.year ? `(${src.year})` : ''].filter(Boolean);
  return locator ? `${bits.join(' — ')} [${locator}]` : bits.join(' — ');
}

export function filterMolluskSpecies(data, { query = '', habitat = 'ALL', nacreous = 'ALL' } = {}) {
  const rows = data?.molluskSpecies || [];
  const q = norm(query);
  const hab = norm(habitat);
  return rows.filter(r => {
    if (hab && hab !== 'all' && !norm(r.habitat_water).includes(hab)) return false;
    if (nacreous === 'nacreous' && !r.nacreous) return false;
    if (nacreous === 'non_nacreous' && r.nacreous) return false;
    if (!q) return true;
    const hay = norm([
      r.common_type, r.scientific_name, r.common_mollusk, r.habitat_water,
      r.nucleation_method, r.typical_size_mm, r.typical_colors, r.key_regions, r.notes,
    ].join(' '));
    return hay.includes(q);
  });
}

export function filterPearlTreatments(data, { query = '', category = 'ALL' } = {}) {
  const rows = data?.treatmentsTesting || [];
  const q = norm(query);
  const cat = norm(category);
  return rows.filter(r => {
    if (cat && cat !== 'all' && norm(r.category) !== cat) return false;
    if (!q) return true;
    const hay = norm([
      r.name, r.category, r.target_pearls, r.visual_cues,
      r.lab_testing_cues, r.disclosure_notes,
    ].join(' '));
    return hay.includes(q);
  });
}

export function groupValueFactors(data) {
  const map = new Map();
  for (const vf of data?.valueFactors || []) {
    const key = vf.factor_name || 'Factor';
    if (!map.has(key)) map.set(key, []);
    map.get(key).push(vf);
  }
  return [...map.entries()].map(([name, rows]) => ({
    name,
    category: rows[0]?.category || '',
    rows: rows.sort((a, b) => (a.grade_rank ?? 0) - (b.grade_rank ?? 0)),
  }));
}

export function filterPearlTerminology(data, { query = '', category = 'ALL' } = {}) {
  const rows = data?.terminology || [];
  const q = norm(query);
  const cat = norm(category);
  return rows.filter(r => {
    if (cat && cat !== 'all' && norm(r.category) !== cat) return false;
    if (!q) return true;
    return norm([r.term, r.category, r.definition].join(' ')).includes(q);
  });
}

export function formatPearlCopySummary(kind, item, data) {
  if (!item) return '';
  if (kind === 'species') {
    return [
      `Pearl Species: ${item.common_type} (${item.scientific_name})`,
      `Mollusk: ${item.common_mollusk || '—'} | Structure: ${item.nacreous ? 'Nacreous' : 'Non-nacreous (Porcelaneous)'}`,
      `Habitat: ${item.habitat_water || '—'} | Nucleation: ${item.nucleation_method || '—'}`,
      `Typical Size: ${item.typical_size_mm || '—'} | Typical Colors: ${item.typical_colors || '—'}`,
      `Key Regions: ${item.key_regions || '—'}`,
      `Notes: ${item.notes || '—'}`,
      `Source: ${formatPearlCitation(data, item.source_id, item.locator)}`,
    ].join('\n');
  }
  if (kind === 'treatment') {
    return [
      `Pearl Testing / Treatment: ${item.name} [${item.category || ''}]`,
      `Target Pearls: ${item.target_pearls || '—'}`,
      `Visual Cues: ${item.visual_cues || '—'}`,
      `Laboratory Testing (X-Ray / Micro-CT / Raman): ${item.lab_testing_cues || '—'}`,
      `Disclosure Notes: ${item.disclosure_notes || '—'}`,
      `Source: ${formatPearlCitation(data, item.source_id, item.locator)}`,
    ].join('\n');
  }
  return `${item.term} (${item.category || ''}): ${item.definition || ''}`;
}
