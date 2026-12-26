/**
 * MineralAtlas Web — Text-Only Mineralogy Engine (Scoped / Lite, Pure JS, zero DOM)
 *
 * Shared lazy-loaded engine powering 3 Scoped Lite Web tools (NO specimen photography —
 * the 133.9 MiB photo archive stays Android-only):
 * 1. ref-mineralogy        (4,144 mineral species encyclopedia, search, filters & profiles)
 * 2. identify-mineralogy   (Mineralogy Mode reusing identifyMaterials() scoring from identify-gemology-engine.js)
 * 3. calc-compare-minerals (2–4 column side-by-side mineral property comparator)
 *
 * Lazy-loads docs/web/data/mineralogy_index.json (2.17 MiB, 4,144 species, zero photos).
 */

import {
  DIAGNOSTIC_BY_KEY,
  buildObservations,
  identifyMaterials,
  suggestedChecks,
  formatIdentifyCopySummary,
} from './identify-gemology-engine.js';

const DATA_URL = new URL('../../data/mineralogy_index.json', import.meta.url).href;

let _cache = null;
let _inflight = null;

export const MINERALOGY_IDENTIFY_SECTIONS = [
  { title: '1. Physical & Crystallographic Properties', keys: ['Hardness', 'Streak', 'Luster', 'Cleavage', 'Tenacity', 'Habit', 'CrystalSystem'] },
  { title: '2. Visual Observations', keys: ['Color', 'Transparency'] },
  { title: '3. Specific Gravity / Density', keys: ['SpecificGravity'] },
  { title: '4. Optical Properties', keys: ['RefractiveIndex', 'OpticalCharacter', 'OpticSign'] },
];

export const MINERAL_COMPARE_PRESETS = [
  { label: 'Quartz vs. Corundum vs. Topaz vs. Beryl', names: ['Quartz', 'Corundum', 'Topaz', 'Beryl'] },
  { label: 'Calcite vs. Dolomite vs. Fluorite vs. Barite', names: ['Calcite', 'Dolomite', 'Fluorite', 'Barite'] },
  { label: 'Pyrite vs. Chalcopyrite vs. Galena vs. Hematite', names: ['Pyrite', 'Chalcopyrite', 'Galena', 'Hematite'] },
  { label: 'Malachite vs. Azurite vs. Chrysocolla vs. Turquoise', names: ['Malachite', 'Azurite', 'Chrysocolla', 'Turquoise'] },
];

export const MINERAL_ID_PRESETS = [
  {
    label: 'Pyrite (Metallic, H 6–6.5, Black Streak, Cubic)',
    obs: {
      Luster: { kind: 'terms', values: ['metallic'] },
      Hardness: { kind: 'reading', low: '6.25', high: '', tol: '0.25' },
      Streak: { kind: 'terms', values: ['black'] },
      CrystalSystem: { kind: 'terms', values: ['cubic (isometric)'] },
      SpecificGravity: { kind: 'reading', low: '5.0', high: '', tol: '0.15' },
    },
  },
  {
    label: 'Calcite (Vitreous, H 3, Perfect Cleavage, SG 2.71)',
    obs: {
      Luster: { kind: 'terms', values: ['vitreous'] },
      Hardness: { kind: 'reading', low: '3', high: '', tol: '0.25' },
      Cleavage: { kind: 'terms', values: ['perfect'] },
      SpecificGravity: { kind: 'reading', low: '2.71', high: '', tol: '0.05' },
    },
  },
  {
    label: 'Fluorite (Vitreous, H 4, Cubic, Isotropic, RI 1.434)',
    obs: {
      Hardness: { kind: 'reading', low: '4', high: '', tol: '0.25' },
      CrystalSystem: { kind: 'terms', values: ['cubic (isometric)'] },
      OpticalCharacter: { kind: 'terms', values: ['isotropic'] },
      RefractiveIndex: { kind: 'reading', low: '1.434', high: '', tol: '0.005' },
    },
  },
  {
    label: 'Quartz (Vitreous, H 7, Uniaxial +, RI 1.544–1.553)',
    obs: {
      Luster: { kind: 'terms', values: ['vitreous'] },
      Hardness: { kind: 'reading', low: '7', high: '', tol: '0.25' },
      RefractiveIndex: { kind: 'reading', low: '1.544', high: '1.553', tol: '0.005' },
      OpticalCharacter: { kind: 'terms', values: ['uniaxial'] },
      OpticSign: { kind: 'terms', values: ['positive'] },
    },
  },
];

function norm(s) {
  return String(s ?? '')
    .toLowerCase()
    .normalize('NFKD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/\s+/g, ' ')
    .trim();
}

function fmtRange(iv, digits = 3) {
  if (!iv || iv.length < 2) return '';
  const a = Number(iv[0]), b = Number(iv[1]);
  const fa = Number.isInteger(a) ? String(a) : a.toFixed(digits).replace(/0+$/, '').replace(/\.$/, '');
  const fb = Number.isInteger(b) ? String(b) : b.toFixed(digits).replace(/0+$/, '').replace(/\.$/, '');
  return Math.abs(a - b) < 1e-6 ? fa : `${fa}\u2013${fb}`;
}

function hydrateMineralogy(raw) {
  const systems = raw.systems || [];
  const classifications = raw.classifications || [];
  const groups = raw.groups || [];
  const byId = new Map();
  const byName = new Map();
  const identifyRecords = [];

  const minerals = (raw.minerals || []).map(m => {
    const system = m.cs != null ? (systems[m.cs] || '') : '';
    const classification = m.cl != null ? (classifications[m.cl] || '') : '';
    const group = m.g != null ? (groups[m.g] || '') : '';
    const riDisplay = m.ri?.length ? m.ri.map(iv => fmtRange(iv, 4)).join(' ; ') : '';
    const riMin = m.ri?.length ? Math.min(...m.ri.map(iv => iv[0])) : null;
    const riMax = m.ri?.length ? Math.max(...m.ri.map(iv => iv[1])) : null;
    const rec = {
      id: m.id,
      name: m.n,
      normName: norm(m.n),
      formula: m.fm || '',
      group,
      strunz: m.st || '',
      classification,
      crystalSystem: system,
      pointGroup: m.pg || '',
      spaceGroup: m.sgp || '',
      hardness: m.h || null,
      hardnessDisplay: fmtRange(m.h, 2),
      sg: m.sg || null,
      sgDisplay: fmtRange(m.sg, 3),
      luster: m.lu || '',
      cleavage: m.cv || '',
      tenacity: m.tn || '',
      streak: m.sk || '',
      color: m.co || '',
      opacity: m.op || '',
      habit: m.hb || '',
      twinning: m.tw || '',
      opticalType: m.ot || '',
      opticalSign: m.os || '',
      riSlots: m.ri || [],
      riMin,
      riMax,
      riDisplay,
      aliases: m.al || [],
      occurrence: m.oc || '',
      gemRelations: m.gr || [],
      isGroup: Boolean(m.ig),
      diagTerms: m.dt || {},
      _search: norm([m.n, m.fm, group, system, classification, m.st, (m.al || []).join(' '), (m.gr || []).join(' ')].join(' ')),
    };
    byId.set(rec.id, rec);
    if (!byName.has(rec.normName)) byName.set(rec.normName, rec);

    // Build compatible IdentificationRecord for identifyMaterials()
    if (!rec.isGroup) {
      const fields = {};
      for (const [prop, terms] of Object.entries(rec.diagTerms)) {
        if (terms?.length) {
          fields[prop] = [{
            display: terms.join(', '),
            source: `Pocket Minerals \u00b7 ${prop}`,
            terms: new Set(terms),
            ranges: [],
            canContradict: true,
          }];
        }
      }
      if (rec.hardness) {
        fields.Hardness = [{
          display: rec.hardnessDisplay,
          source: 'Pocket Minerals \u00b7 Mohs',
          terms: new Set(),
          ranges: [rec.hardness],
          canContradict: true,
        }];
      }
      if (rec.sg) {
        fields.SpecificGravity = [{
          display: rec.sgDisplay,
          source: 'Pocket Minerals \u00b7 Density',
          terms: new Set(),
          ranges: [rec.sg],
          canContradict: false,
        }];
      }
      if (rec.riSlots.length) {
        fields.RefractiveIndex = [{
          display: rec.riDisplay,
          source: 'Pocket Minerals \u00b7 RI slots',
          terms: new Set(),
          ranges: rec.riSlots,
          canContradict: true,
        }];
      }
      identifyRecords.push({
        id: rec.id,
        name: rec.name,
        normName: rec.normName,
        formula: rec.formula,
        species: null,
        gemReference: false,
        requiredGemHue: new Set(),
        fields,
      });
    }
    return rec;
  });

  return {
    counts: raw.counts || { total: minerals.length },
    systems,
    classifications,
    groups,
    vocab: raw.vocab || {},
    minerals,
    byId,
    byName,
    identifyData: { counts: { total: identifyRecords.length }, vocab: raw.vocab || {}, records: identifyRecords },
  };
}

export function getMineralogyData() {
  return _cache;
}

export function setMineralogyData(raw) {
  _cache = hydrateMineralogy(raw);
  return _cache;
}

export async function loadMineralogyData(fetchImpl = globalThis.fetch) {
  if (_cache) return _cache;
  if (_inflight) return _inflight;
  _inflight = Promise.resolve()
    .then(() => fetchImpl(DATA_URL))
    .then(resp => {
      if (!resp || !resp.ok) throw new Error(`Failed to load mineralogy_index.json (${resp?.status ?? 'network'})`);
      return resp.json();
    })
    .then(json => {
      _cache = hydrateMineralogy(json);
      return _cache;
    })
    .finally(() => {
      _inflight = null;
    });
  return _inflight;
}

export function filterMinerals(data, {
  query = '',
  system = '',
  letter = '',
  minHardness = '',
  maxHardness = '',
  onlyWithRI = false,
  offset = 0,
  limit = 60,
} = {}) {
  if (!data) return { total: 0, rows: [] };
  const q = norm(query);
  const words = q ? q.split(' ').filter(Boolean) : [];
  const hMin = minHardness !== '' && Number.isFinite(Number(minHardness)) ? Number(minHardness) : null;
  const hMax = maxHardness !== '' && Number.isFinite(Number(maxHardness)) ? Number(maxHardness) : null;

  const hits = [];
  for (const m of data.minerals) {
    if (system && m.crystalSystem !== system) continue;
    if (letter && m.normName.slice(0, 1).toUpperCase() !== letter) continue;
    if (onlyWithRI && !m.riSlots.length) continue;
    if (hMin !== null && (!m.hardness || m.hardness[1] < hMin)) continue;
    if (hMax !== null && (!m.hardness || m.hardness[0] > hMax)) continue;
    if (words.length) {
      let ok = true;
      for (const w of words) {
        if (!m._search.includes(w)) { ok = false; break; }
      }
      if (!ok) continue;
    }
    let rank = 2;
    if (q) {
      if (m.normName === q) rank = 0;
      else if (m.normName.startsWith(q)) rank = 1;
    }
    hits.push({ mineral: m, rank });
  }
  if (q) {
    hits.sort((a, b) => (a.rank - b.rank) || a.mineral.name.localeCompare(b.mineral.name));
  }
  return {
    total: hits.length,
    rows: hits.slice(offset, offset + limit).map(h => h.mineral),
  };
}

export function identifyMinerals(data, rawObs, { strict = true } = {}) {
  const { observations, errors } = buildObservations(rawObs);
  if (errors.length) return { observations, errors, results: [], checks: [] };
  const results = identifyMaterials(data.identifyData, observations, { strict, mode: 'mineralogy' });
  const checks = suggestedChecks(results, Object.keys(observations));
  return { observations, errors: [], results, checks };
}

export function formatMineralProfileCopy(m) {
  if (!m) return '';
  const lines = [
    `MineralAtlas Web (Text-Only Lite) \u2014 ${m.name}`,
    m.formula ? `Formula: ${m.formula}` : null,
    m.crystalSystem ? `Crystal System: ${m.crystalSystem}${m.pointGroup ? ` (${m.pointGroup})` : ''}${m.spaceGroup ? ` \u00b7 ${m.spaceGroup}` : ''}` : null,
    m.hardnessDisplay ? `Mohs Hardness: ${m.hardnessDisplay}` : null,
    m.sgDisplay ? `Density / SG: ${m.sgDisplay}` : null,
    m.riDisplay ? `Refractive Index: ${m.riDisplay}${m.opticalType ? ` (${m.opticalType}${m.opticalSign ? ` ${m.opticalSign}` : ''})` : ''}` : null,
    m.luster ? `Luster: ${m.luster}` : null,
    m.cleavage ? `Cleavage: ${m.cleavage}` : null,
    m.color ? `Color: ${m.color}` : null,
    m.streak ? `Streak: ${m.streak}` : null,
    m.opacity ? `Opacity: ${m.opacity}` : null,
    m.habit ? `Habit: ${m.habit}` : null,
    m.strunz || m.classification ? `Strunz / Classification: ${[m.strunz, m.classification].filter(Boolean).join(' \u2014 ')}` : null,
    m.aliases?.length ? `Aliases: ${m.aliases.join(', ')}` : null,
    m.occurrence ? `Occurrence: ${m.occurrence}` : null,
  ].filter(Boolean);
  return lines.join('\n');
}

export function formatMineralCompareCopy(minerals) {
  if (!minerals?.length) return '';
  const fields = [
    ['Formula', m => m.formula || '\u2014'],
    ['Crystal System', m => m.crystalSystem || '\u2014'],
    ['Mohs Hardness', m => m.hardnessDisplay || '\u2014'],
    ['Density / SG', m => m.sgDisplay || '\u2014'],
    ['Refractive Index', m => m.riDisplay || '\u2014'],
    ['Optic Character', m => [m.opticalType, m.opticalSign].filter(Boolean).join(' ') || '\u2014'],
    ['Luster', m => m.luster || '\u2014'],
    ['Cleavage', m => m.cleavage || '\u2014'],
    ['Streak', m => m.streak || '\u2014'],
    ['Color', m => m.color || '\u2014'],
    ['Opacity', m => m.opacity || '\u2014'],
    ['Habit', m => m.habit || '\u2014'],
    ['Group / Strunz', m => [m.group, m.strunz].filter(Boolean).join(' \u00b7 ') || '\u2014'],
  ];
  const lines = [`MineralAtlas Web (Text-Only Lite) \u2014 Mineral Comparison (${minerals.map(m => m.name).join(' vs. ')})`, ''];
  for (const [label, fn] of fields) {
    lines.push(`${label}: ${minerals.map(m => `${m.name}=${fn(m)}`).join(' | ')}`);
  }
  return lines.join('\n');
}

export { DIAGNOSTIC_BY_KEY, formatIdentifyCopySummary };
