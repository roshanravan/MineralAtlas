/**
 * MineralAtlas Web — Gemstone & Quick Identification Engine (Pure JS, zero DOM)
 *
 * Exact read-only port of Android IdentificationEngine.kt + IdentifyMode.kt.
 * Lazy-loads docs/web/data/identify_gemology_index.json (606 text/property-only
 * gemological species, varieties, synthetics, simulants & GIA Chart A/B materials — ZERO photos).
 */

const DATA_URL = new URL('../../data/identify_gemology_index.json', import.meta.url).href;

let _cache = null;
let _inflight = null;

export const DIAGNOSTICS = [
  { key: 'Color', label: 'Color', weight: 1, quick: true, kind: 'terms' },
  { key: 'Hardness', label: 'Mohs hardness', weight: 4, quick: true, kind: 'reading', limits: [1.0, 10.0], defaultTolerance: 0.25 },
  { key: 'Luster', label: 'Luster', weight: 2, quick: true, kind: 'terms' },
  { key: 'Transparency', label: 'Transparency', weight: 2, quick: true, kind: 'terms' },
  { key: 'Streak', label: 'Streak', weight: 2, quick: true, kind: 'terms' },
  { key: 'CrystalSystem', label: 'Crystal system', weight: 4, quick: true, kind: 'terms' },
  { key: 'Cleavage', label: 'Cleavage quality', weight: 2, quick: false, kind: 'terms' },
  { key: 'Tenacity', label: 'Tenacity', weight: 2, quick: false, kind: 'terms' },
  { key: 'Habit', label: 'Crystal habit', weight: 2, quick: false, kind: 'terms' },
  { key: 'RefractiveIndex', label: 'Refractive index (unitless)', weight: 6, quick: false, kind: 'reading', limits: [1.0, 5.0], defaultTolerance: 0.005 },
  { key: 'Birefringence', label: 'Birefringence (unitless)', weight: 6, quick: false, kind: 'reading', limits: [0.0, 4.0], defaultTolerance: 0.001 },
  { key: 'OpticalCharacter', label: 'Optical character', weight: 4, quick: false, kind: 'terms' },
  { key: 'OpticSign', label: 'Optic sign', weight: 3, quick: false, kind: 'terms' },
  { key: 'SpecificGravity', label: 'Specific gravity (unitless)', weight: 5, quick: false, kind: 'reading', limits: [0.1, 30.0], defaultTolerance: 0.05 },
  { key: 'Refraction', label: 'Refraction behavior', weight: 4, quick: false, kind: 'terms' },
  { key: 'Pleochroism', label: 'Pleochroism', weight: 3, quick: false, kind: 'terms' },
  { key: 'Dispersion', label: 'Dispersion (unitless)', weight: 3, quick: false, kind: 'reading', limits: [0.0, 1.0], defaultTolerance: 0.003 },
  { key: 'Absorption', label: 'Absorption spectrum', weight: 4, quick: false, kind: 'terms' },
  { key: 'Fluorescence', label: 'UV fluorescence', weight: 3, quick: false, kind: 'terms' },
  { key: 'Magnification', label: 'Magnification / inclusions', weight: 3, quick: false, kind: 'terms' },
  { key: 'Doubling', label: 'Facet doubling', weight: 3, quick: false, kind: 'terms' },
];

export const DIAGNOSTIC_BY_KEY = Object.fromEntries(DIAGNOSTICS.map((d, idx) => [d.key, { ...d, ordinal: idx }]));

const VARIETY_DIAGNOSTICS = new Set([
  'RefractiveIndex', 'Birefringence', 'SpecificGravity', 'OpticalCharacter', 'Refraction', 'Absorption', 'OpticSign',
]);

export const IDENTIFY_SECTIONS = {
  quick: [
    { title: 'Common observations', keys: ['Color', 'Transparency', 'Luster', 'Hardness', 'SpecificGravity', 'RefractiveIndex'] },
  ],
  gemology: [
    { title: '1. Visual observations', keys: ['Color', 'Transparency', 'Pleochroism', 'Luster'] },
    { title: '2. Optical properties', keys: ['RefractiveIndex', 'Birefringence', 'Refraction', 'OpticalCharacter', 'OpticSign', 'Dispersion'] },
    { title: '3. Physical properties', keys: ['SpecificGravity', 'Hardness', 'Cleavage', 'Tenacity', 'Streak'] },
    { title: '4. Spectroscopic properties', keys: ['Absorption'] },
    { title: '5. Fluorescence', keys: ['Fluorescence'] },
    { title: '6. Microscopic observations', keys: ['Magnification', 'Doubling'] },
    { title: '7. Crystallographic properties', keys: ['CrystalSystem', 'Habit'] },
  ],
};

export const GEM_PRESETS = [
  {
    label: 'Ruby (Red, RI 1.762\u20131.770, SG 4.00)',
    obs: {
      Color: { kind: 'terms', values: ['red'] },
      Transparency: { kind: 'terms', values: ['transparent'] },
      RefractiveIndex: { kind: 'reading', low: '1.762', high: '1.770', tol: '0.005' },
      Birefringence: { kind: 'reading', low: '0.008', high: '', tol: '0.002' },
      Refraction: { kind: 'terms', values: ['double refraction'] },
      OpticalCharacter: { kind: 'terms', values: ['uniaxial'] },
      OpticSign: { kind: 'terms', values: ['negative'] },
      SpecificGravity: { kind: 'reading', low: '4.00', high: '', tol: '0.05' },
    },
  },
  {
    label: 'Blue Sapphire (RI 1.762\u20131.770, SG 4.00)',
    obs: {
      Color: { kind: 'terms', values: ['blue'] },
      Transparency: { kind: 'terms', values: ['transparent'] },
      RefractiveIndex: { kind: 'reading', low: '1.762', high: '1.770', tol: '0.005' },
      Refraction: { kind: 'terms', values: ['double refraction'] },
      OpticalCharacter: { kind: 'terms', values: ['uniaxial'] },
      SpecificGravity: { kind: 'reading', low: '4.00', high: '', tol: '0.05' },
    },
  },
  {
    label: 'Red Spinel (RI 1.718, SR, SG 3.60)',
    obs: {
      Color: { kind: 'terms', values: ['red'] },
      Transparency: { kind: 'terms', values: ['transparent'] },
      RefractiveIndex: { kind: 'reading', low: '1.718', high: '', tol: '0.005' },
      Refraction: { kind: 'terms', values: ['single refraction'] },
      OpticalCharacter: { kind: 'terms', values: ['isotropic'] },
      SpecificGravity: { kind: 'reading', low: '3.60', high: '', tol: '0.05' },
    },
  },
  {
    label: 'Emerald (Green, RI 1.577\u20131.583, SG 2.72)',
    obs: {
      Color: { kind: 'terms', values: ['green'] },
      Transparency: { kind: 'terms', values: ['transparent'] },
      RefractiveIndex: { kind: 'reading', low: '1.577', high: '1.583', tol: '0.005' },
      Refraction: { kind: 'terms', values: ['double refraction'] },
      OpticalCharacter: { kind: 'terms', values: ['uniaxial'] },
      SpecificGravity: { kind: 'reading', low: '2.72', high: '', tol: '0.05' },
    },
  },
  {
    label: 'Tanzanite (Blue/Violet, RI 1.691\u20131.700, SG 3.35)',
    obs: {
      Color: { kind: 'terms', values: ['blue'] },
      Transparency: { kind: 'terms', values: ['transparent'] },
      RefractiveIndex: { kind: 'reading', low: '1.691', high: '1.700', tol: '0.005' },
      OpticalCharacter: { kind: 'terms', values: ['biaxial'] },
      OpticSign: { kind: 'terms', values: ['positive'] },
      SpecificGravity: { kind: 'reading', low: '3.35', high: '', tol: '0.05' },
    },
  },
  {
    label: 'Diamond (Colorless, RI 2.417, SR, SG 3.52)',
    obs: {
      Color: { kind: 'terms', values: ['colorless'] },
      Transparency: { kind: 'terms', values: ['transparent'] },
      RefractiveIndex: { kind: 'reading', low: '2.417', high: '', tol: '0.005' },
      Refraction: { kind: 'terms', values: ['single refraction'] },
      SpecificGravity: { kind: 'reading', low: '3.52', high: '', tol: '0.05' },
      Hardness: { kind: 'reading', low: '10', high: '', tol: '0.25' },
    },
  },
];

export const AGREEMENT_ORDER = [
  'Strong agreement',
  'Good agreement',
  'Partial agreement',
  'Mixed evidence',
  'Insufficient evidence',
  'Incompatible',
];

function normQuery(s) {
  return String(s ?? '')
    .toLowerCase()
    .normalize('NFKD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/\s+/g, ' ')
    .trim();
}

function fmtInterval(lo, hi) {
  if (Math.abs(lo - hi) < 1e-9) return String(lo);
  return `${lo}\u2013${hi}`;
}

function intersects(a, b) {
  return a[0] <= b[1] + 1e-9 && a[1] + 1e-9 >= b[0];
}

function contains(outer, inner) {
  return outer[0] <= inner[0] + 1e-9 && outer[1] + 1e-9 >= inner[1];
}

function expanded(iv, tol) {
  return [iv[0] - tol, iv[1] + tol];
}

function hydrateData(raw) {
  const citations = raw.citations || [];
  const records = (raw.records || []).map(r => {
    const fields = {};
    for (const [prop, lst] of Object.entries(r.f || {})) {
      fields[prop] = lst.map(item => {
        const ranges = item.r || [];
        const terms = item.t || [];
        let display = item.d;
        if (!display) {
          if (terms.length) display = terms.join(', ');
          else if (ranges.length) display = ranges.map(iv => fmtInterval(iv[0], iv[1])).join('; ');
          else display = '';
        }
        return {
          display,
          source: citations[item.s] || '',
          terms: new Set(terms),
          ranges,
          canContradict: !item.nc,
        };
      });
    }
    return {
      id: r.id,
      name: r.n,
      normName: normQuery(r.n),
      formula: r.fm || '',
      species: r.sp || null,
      gemReference: Boolean(r.g),
      requiredGemHue: new Set(r.rh || []),
      fields,
    };
  });
  return {
    counts: raw.counts || { total: records.length },
    vocab: raw.vocab || {},
    records,
  };
}

export function getIdentifyGemologyData() {
  return _cache;
}

export function setIdentifyGemologyData(raw) {
  _cache = hydrateData(raw);
  return _cache;
}

export async function loadIdentifyGemologyData(fetchImpl = globalThis.fetch) {
  if (_cache) return _cache;
  if (_inflight) return _inflight;
  _inflight = Promise.resolve()
    .then(() => fetchImpl(DATA_URL))
    .then(resp => {
      if (!resp || !resp.ok) throw new Error(`Failed to load identify_gemology_index.json (${resp?.status ?? 'network'})`);
      return resp.json();
    })
    .then(json => {
      _cache = hydrateData(json);
      return _cache;
    })
    .finally(() => {
      _inflight = null;
    });
  return _inflight;
}

export function parseReading(propKey, lowText, highText = '', tolText = '') {
  const meta = DIAGNOSTIC_BY_KEY[propKey];
  if (!meta || !meta.limits) return null;
  const [minLim, maxLim] = meta.limits;
  const sLow = String(lowText ?? '').trim();
  const sHigh = String(highText ?? '').trim();
  const sTol = String(tolText ?? '').trim();
  if (!sLow && !sHigh) return null;
  const low = Number(sLow || sHigh);
  if (!Number.isFinite(low) || low < minLim || low > maxLim) return { invalid: true, message: `${meta.label} must be between ${minLim} and ${maxLim}.` };
  const high = sHigh ? Number(sHigh) : low;
  if (!Number.isFinite(high) || high < minLim || high > maxLim || high < low) {
    return { invalid: true, message: `${meta.label} maximum must be \u2265 minimum and within ${minLim}\u2013${maxLim}.` };
  }
  const tol = sTol === '' ? meta.defaultTolerance : Number(sTol);
  if (!Number.isFinite(tol) || tol < 0 || tol > (maxLim - minLim)) {
    return { invalid: true, message: `${meta.label} tolerance must be nonnegative.` };
  }
  return { kind: 'reading', range: [low, high], tolerance: tol, display: fmtInterval(low, high) };
}

export function buildObservations(rawState) {
  const observations = {};
  const errors = [];
  for (const [key, val] of Object.entries(rawState || {})) {
    const meta = DIAGNOSTIC_BY_KEY[key];
    if (!meta || !val) continue;
    if (meta.kind === 'terms') {
      const vals = [...new Set((val.values || []).map(v => String(v).trim().toLowerCase()).filter(Boolean))];
      if (vals.length) {
        observations[key] = { kind: 'terms', values: new Set(vals), display: vals.sort().join(', ') };
      }
    } else if (meta.kind === 'reading') {
      const parsed = parseReading(key, val.low, val.high, val.tol);
      if (parsed?.invalid) errors.push(parsed.message);
      else if (parsed) observations[key] = parsed;
    }
  }
  return { observations, errors };
}

export function resultBand(agreement) {
  if (agreement === 'Strong agreement' || agreement === 'Good agreement') return 'Strong agreement';
  if (agreement === 'Partial agreement') return 'Partial agreement';
  if (agreement === 'Mixed evidence' || agreement === 'Incompatible') return 'Conflicting evidence';
  return 'Insufficient evidence';
}

export function identifyMaterials(data, observations, { strict = true, mode = 'gemology' } = {}) {
  const obsEntries = Object.entries(observations || {});
  if (!data || obsEntries.length === 0) return [];
  obsEntries.sort((a, b) => (DIAGNOSTIC_BY_KEY[a[0]]?.ordinal ?? 99) - (DIAGNOSTIC_BY_KEY[b[0]]?.ordinal ?? 99));

  const selectedHue = observations.Color?.kind === 'terms' ? [...observations.Color.values] : [];
  const results = [];

  for (const record of data.records) {
    const evidence = [];
    for (const [propKey, obs] of obsEntries) {
      const refs = record.fields[propKey] || [];
      const evaluated = refs.map(rec => {
        let cmp = 'Missing';
        if (obs.kind === 'terms') {
          if (obs.values.size === 0 || rec.terms.size === 0) cmp = 'Missing';
          else if ([...obs.values].every(v => rec.terms.has(v))) cmp = 'Exact';
          else if ([...obs.values].some(v => rec.terms.has(v))) cmp = 'Partial';
          else cmp = 'Conflict';
        } else {
          if (rec.ranges.length === 0) cmp = 'Missing';
          else if (obs.range[0] === obs.range[1] && rec.ranges.some(r => intersects(r, expanded(obs.range, obs.tolerance)))) cmp = 'Exact';
          else if (rec.ranges.some(r => contains(r, obs.range))) cmp = 'Exact';
          else if (rec.ranges.some(r => intersects(r, expanded(obs.range, obs.tolerance)))) cmp = 'Partial';
          else cmp = 'Conflict';
        }
        if (cmp === 'Conflict' && !rec.canContradict) cmp = 'Missing';
        return { recorded: rec, status: cmp };
      });

      const support = evaluated.find(e => e.status === 'Exact') || evaluated.find(e => e.status === 'Partial') || null;
      const conflict = evaluated.find(e => e.status === 'Conflict') || null;
      let status = 'Missing';
      if (support && conflict) status = 'Partial';
      else if (support) status = support.status;
      else if (conflict) status = 'Conflict';

      evidence.push({
        property: propKey,
        label: DIAGNOSTIC_BY_KEY[propKey]?.label || propKey,
        weight: DIAGNOSTIC_BY_KEY[propKey]?.weight || 1,
        observation: obs,
        recorded: (support || conflict || evaluated[0] || null)?.recorded || null,
        status,
        references: evaluated,
      });
    }

    let matches = 0, partial = 0, conflicts = 0, unavailable = 0;
    let score = 0, totalWeight = 0, availableWeight = 0, supportedWeight = 0;
    let diagnosticSupport = 0;

    for (const ev of evidence) {
      totalWeight += ev.weight;
      if (ev.status === 'Exact') {
        matches++;
        score += 2 * ev.weight;
        availableWeight += ev.weight;
        supportedWeight += 2 * ev.weight;
        if (VARIETY_DIAGNOSTICS.has(ev.property)) diagnosticSupport++;
      } else if (ev.status === 'Partial') {
        partial++;
        score += ev.weight;
        availableWeight += ev.weight;
        supportedWeight += ev.weight;
        if (VARIETY_DIAGNOSTICS.has(ev.property)) diagnosticSupport++;
      } else if (ev.status === 'Conflict') {
        conflicts++;
        score -= 2 * ev.weight;
        availableWeight += ev.weight;
      } else {
        unavailable++;
      }
    }

    const comparable = evidence.length - unavailable;
    let agreement = 'Partial agreement';
    if (conflicts > 0 && matches + partial === 0) agreement = 'Incompatible';
    else if (conflicts > 0) agreement = 'Mixed evidence';
    else if (matches + partial === 0 || (evidence.length > 2 && matches + partial === 1) || supportedWeight * 5 < totalWeight * 3) {
      agreement = 'Insufficient evidence';
    } else if (comparable >= 3 && matches >= 2 && availableWeight * 5 >= totalWeight * 4 && supportedWeight * 5 >= totalWeight * 8) {
      agreement = 'Strong agreement';
    } else if (comparable >= 2 && availableWeight * 3 >= totalWeight * 2 && supportedWeight * 5 >= totalWeight * 6) {
      agreement = 'Good agreement';
    }

    const lowEvidence = agreement === 'Insufficient evidence' ||
      (agreement === 'Mixed evidence' && (matches + partial < 2 || score <= 0));

    const reqMet = record.requiredGemHue.size === 0 || (
      selectedHue.length > 0 &&
      selectedHue.every(h => record.requiredGemHue.has(h)) &&
      diagnosticSupport >= 2 &&
      conflicts === 0
    );

    if (strict && conflicts > 0) continue;
    if (agreement === 'Incompatible' && mode !== 'gemology') continue;
    if (mode === 'gemology' && !reqMet) continue;

    results.push({
      record,
      evidence,
      matches,
      partial,
      conflicts,
      unavailable,
      comparable,
      score,
      agreement,
      band: resultBand(agreement),
      lowEvidence,
    });
  }

  results.sort((a, b) => {
    if (a.lowEvidence !== b.lowEvidence) return a.lowEvidence ? 1 : -1;
    const agDiff = AGREEMENT_ORDER.indexOf(a.agreement) - AGREEMENT_ORDER.indexOf(b.agreement);
    if (agDiff !== 0) return agDiff;
    if (b.score !== a.score) return b.score - a.score;
    if (a.conflicts !== b.conflicts) return a.conflicts - b.conflicts;
    if (b.comparable !== a.comparable) return b.comparable - a.comparable;
    if (b.matches !== a.matches) return b.matches - a.matches;
    if (mode === 'gemology' && a.record.gemReference !== b.record.gemReference) {
      return a.record.gemReference ? -1 : 1;
    }
    const nm = a.record.normName.localeCompare(b.record.normName);
    if (nm !== 0) return nm;
    return a.record.id - b.record.id;
  });

  return results;
}

export function suggestedChecks(results, usedKeys) {
  const leading = results.filter(r => !r.lowEvidence).slice(0, 2);
  if (leading.length !== 2) return [];
  const used = new Set(usedKeys || []);
  const checkOrder = [
    'RefractiveIndex', 'Birefringence', 'OpticalCharacter', 'OpticSign',
    'SpecificGravity', 'Refraction', 'CrystalSystem', 'Transparency', 'Habit', 'Luster', 'Color',
  ];
  const diffs = [];
  for (const propKey of checkOrder) {
    if (used.has(propKey)) continue;
    const refsA = leading[0].record.fields[propKey] || [];
    const refsB = leading[1].record.fields[propKey] || [];
    if (refsA.length !== 1 || refsB.length !== 1) continue;
    const a = refsA[0], b = refsB[0];
    if (!a.canContradict || !b.canContradict) continue;
    const meta = DIAGNOSTIC_BY_KEY[propKey];
    let distinct = false;
    if (meta.limits) {
      distinct = a.ranges.every(ra => b.ranges.every(rb => !intersects(expanded(ra, meta.defaultTolerance), expanded(rb, meta.defaultTolerance))));
    } else {
      distinct = [...a.terms].every(t => !b.terms.has(t));
    }
    if (distinct) {
      diffs.push({
        property: propKey,
        label: meta.label,
        first: `${leading[0].record.name} \u00b7 ${a.display}`,
        second: `${leading[1].record.name} \u00b7 ${b.display}`,
      });
      if (diffs.length >= 3) break;
    }
  }
  return diffs;
}

export function formatIdentifyCopySummary(mode, observations, results, checks, limit = 12) {
  const lines = [`MineralAtlas \u2014 ${mode === 'quick' ? 'Quick Identification' : 'Gemstone Identification (Gemology Mode)'}`];
  lines.push('Observations:');
  for (const [k, o] of Object.entries(observations || {})) {
    const lbl = DIAGNOSTIC_BY_KEY[k]?.label || k;
    lines.push(`  - ${lbl}: ${o.display}${o.kind === 'reading' ? ` (\u00b1${o.tolerance})` : ''}`);
  }
  const supported = results.filter(r => !r.lowEvidence);
  lines.push(`Candidates: ${supported.length} supported, ${results.length - supported.length} low-evidence`);
  if (checks?.length) {
    lines.push('Suggested next discriminating tests:');
    for (const c of checks) lines.push(`  * ${c.label}: ${c.first} vs. ${c.second}`);
  }
  lines.push('');
  for (const r of results.slice(0, limit)) {
    const sp = r.record.species ? ` (${r.record.species})` : '';
    lines.push(`- ${r.record.name}${sp} \u2014 ${r.agreement} (score ${r.score}, ${r.matches} exact, ${r.partial} partial, ${r.conflicts} conflicts)`);
  }
  return lines.join('\n');
}
