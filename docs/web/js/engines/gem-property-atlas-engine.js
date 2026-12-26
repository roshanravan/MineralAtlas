/**
 * MineralAtlas Web — Gem Property Atlas Engine (127 Chart A & B Materials)
 * Exact read-only port of `GemPropertyAtlas.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

export const ATLAS_NUMBERS = [
  { key: 'RI', label: 'RI', min: 1.0, max: 5.0, digits: 3 },
  { key: 'SG', label: 'Specific gravity', min: 0.1, max: 30.0, digits: 2 },
  { key: 'Birefringence', label: 'Birefringence', min: 0.0, max: 4.0, digits: 3 },
  { key: 'Hardness', label: 'Mohs hardness', min: 1.0, max: 10.0, digits: 1 },
];

export const ATLAS_NUMBER_BY_KEY = Object.fromEntries(ATLAS_NUMBERS.map(n => [n.key, n]));

export const ATLAS_TERMS = [
  { key: 'Color', label: 'Color' },
  { key: 'Transparency', label: 'Transparency' },
  { key: 'Character', label: 'Optical character' },
  { key: 'Sign', label: 'Optic sign' },
  { key: 'Crystal', label: 'Crystal system' },
];

export const ATLAS_TERM_BY_KEY = Object.fromEntries(ATLAS_TERMS.map(t => [t.key, t]));

export function searchKey(value) {
  return String(value ?? '')
    .toLowerCase()
    .normalize('NFKD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[^a-z0-9]+/g, ' ')
    .trim();
}

export function formatAtlasInterval(pair, digits = 3) {
  if (!pair || !Array.isArray(pair) || pair.length !== 2) return '—';
  const [lo, hi] = pair;
  const fmt = v => {
    const s = Number(v).toFixed(digits);
    return digits > 2 ? s : s.replace(/\.0+$/, '');
  };
  return Math.abs(lo - hi) < 1e-9 ? fmt(lo) : `${fmt(lo)}–${fmt(hi)}`;
}

export function atlasRange(propertyKey, lowerStr, upperStr) {
  const prop = ATLAS_NUMBER_BY_KEY[propertyKey];
  if (!prop) return null;
  const loTrim = String(lowerStr ?? '').trim().replace(',', '.');
  const hiTrim = String(upperStr ?? '').trim().replace(',', '.');
  const low = loTrim === '' ? prop.min : Number(loTrim);
  const high = hiTrim === '' ? prop.max : Number(hiTrim);
  if (!Number.isFinite(low) || !Number.isFinite(high)) return null;
  if (low < prop.min || high > prop.max || low > high) return null;
  return [low, high];
}

function intervalsIntersect(a, b) {
  return a[0] <= b[1] + 1e-9 && b[0] <= a[1] + 1e-9;
}

export function prepareGemPropertyAtlas(raw) {
  if (!raw || raw.schema !== 1 || !Array.isArray(raw.materials)) {
    throw new Error('Invalid Gem Property Atlas schema.');
  }
  const seen = new Set();
  const materials = raw.materials.map(row => {
    if (!/^[AB]-[1-9][0-9]?$/.test(row.id) || seen.has(row.id)) {
      throw new Error(`Invalid or duplicate atlas ID: ${row.id}`);
    }
    seen.add(row.id);
    const [chart, rowNumStr] = row.id.split('-');
    const aliases = Array.isArray(row.aliases) ? row.aliases : [];
    const searchable = searchKey([row.name, row.profile || '', ...aliases].join(' '));
    return {
      id: row.id,
      chart,
      rowNum: Number(rowNumStr),
      name: row.name,
      profileName: row.profile || null,
      aliases,
      numbers: row.numbers || {},
      terms: row.terms || {},
      details: row.details || {},
      notes: Array.isArray(row.notes) ? row.notes : [],
      searchable,
      sortKey: searchKey(row.name),
    };
  });

  const termOptions = {};
  for (const t of ATLAS_TERMS) {
    const vals = new Set();
    for (const m of materials) {
      for (const v of (m.terms[t.key] || [])) vals.add(v);
    }
    termOptions[t.key] = [...vals].sort();
  }

  return {
    schema: raw.schema,
    source: raw.source || '',
    materials,
    materialsById: Object.fromEntries(materials.map(m => [m.id, m])),
    termOptions,
  };
}

/**
 * Exact port of `AtlasFilter.apply()` in `GemPropertyAtlas.kt`.
 */
export function applyAtlasFilter(materials, {
  query = '',
  chart = '',
  ranges = {},
  terms = {},
  sort = '',
  descending = false,
} = {}) {
  const words = searchKey(query).split(' ').filter(Boolean);
  const rangeEntries = Object.entries(ranges).filter(([, r]) => r != null);
  const termEntries = Object.entries(terms).filter(([, v]) => v);

  const filtered = materials.filter(m => {
    if (chart && m.chart !== chart) return false;
    if (words.length && !words.every(w => m.searchable.includes(w))) return false;
    for (const [prop, range] of rangeEntries) {
      const val = m.numbers[prop];
      if (!val || !intervalsIntersect(val, range)) return false;
    }
    for (const [prop, val] of termEntries) {
      const set = m.terms[prop] || [];
      if (!set.includes(val)) return false;
    }
    return true;
  });

  const cmpName = (a, b) => a.sortKey.localeCompare(b.sortKey) || a.id.localeCompare(b.id);
  const dir = descending ? -1 : 1;

  filtered.sort((a, b) => {
    if (!sort || !ATLAS_NUMBER_BY_KEY[sort]) {
      return descending ? cmpName(b, a) : cmpName(a, b);
    }
    const av = a.numbers[sort];
    const bv = b.numbers[sort];
    if (!av && !bv) return cmpName(a, b);
    if (!av) return 1;
    if (!bv) return -1;
    const diff = (av[0] - bv[0]) * dir;
    return Math.abs(diff) > 1e-12 ? diff : cmpName(a, b);
  });

  return filtered;
}

export function formatAtlasMaterialSummary(m, source = '') {
  const lines = [`${m.name} (Chart ${m.chart}, Row ${m.rowNum} · ${m.id})`];
  if (m.aliases.length) lines.push(`Aliases: ${m.aliases.join(', ')}`);
  const nums = ATLAS_NUMBERS
    .filter(n => m.numbers[n.key])
    .map(n => `${n.label}: ${formatAtlasInterval(m.numbers[n.key], n.digits)}`);
  if (nums.length) lines.push(nums.join(' | '));
  const ts = ATLAS_TERMS
    .filter(t => (m.terms[t.key] || []).length)
    .map(t => `${t.label}: ${m.terms[t.key].join(', ')}`);
  if (ts.length) lines.push(ts.join(' | '));
  for (const [k, v] of Object.entries(m.details || {})) lines.push(`${k}: ${v}`);
  for (const note of m.notes || []) lines.push(`Note: ${note}`);
  if (source) lines.push(`Source: ${source}`);
  return lines.join('\n');
}
