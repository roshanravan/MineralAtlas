/**
 * MineralAtlas Web — Refractive Index Lookup Engine (Pure JS, zero DOM)
 *
 * Mirrors Android Toolkit.Index (OpticalLookup in ToolkitScreens.kt) using a
 * compact, lazy-loaded RI-only slice: docs/web/data/ri_lookup_index.json
 * (121 GIA Chart A & B gemstones + 3,122 mineral species with recorded RI).
 */

const DATA_URL = new URL('../../data/ri_lookup_index.json', import.meta.url).href;

let _cache = null;
let _inflight = null;

export const OPTIC_CHARACTER_OPTIONS = [
  { id: 'unknown', label: 'Any optical character' },
  { id: 'isotropic', label: 'Isotropic (SR)' },
  { id: 'uniaxial', label: 'Uniaxial (DR)' },
  { id: 'biaxial', label: 'Biaxial (DR)' },
  { id: 'anisotropic', label: 'Anisotropic (DR / Unspecified)' },
  { id: 'aggregate', label: 'Aggregate (AGG)' },
];

export const OPTIC_SIGN_OPTIONS = [
  { id: 'unknown', label: 'Any optic sign' },
  { id: 'positive', label: 'Positive (+)' },
  { id: 'negative', label: 'Negative (\u2212)' },
];

export const RI_PRESETS = [
  { label: 'Quartz (1.544\u20131.553)', low: '1.544', high: '1.553', dr: '0.009', character: 'uniaxial', sign: 'positive' },
  { label: 'Emerald / Beryl (1.577\u20131.583)', low: '1.577', high: '1.583', dr: '0.006', character: 'uniaxial', sign: 'negative' },
  { label: 'Tourmaline (1.624\u20131.644)', low: '1.624', high: '1.644', dr: '0.020', character: 'uniaxial', sign: 'negative' },
  { label: 'Tanzanite / Zoisite (1.691\u20131.700)', low: '1.691', high: '1.700', dr: '0.009', character: 'biaxial', sign: 'positive' },
  { label: 'Spinel (1.718 SR)', low: '1.718', high: '', dr: '', character: 'isotropic', sign: 'unknown' },
  { label: 'Ruby / Sapphire (1.762\u20131.770)', low: '1.762', high: '1.770', dr: '0.008', character: 'uniaxial', sign: 'negative' },
  { label: 'OTL (> 1.81)', low: '1.81', high: '3.50', dr: '', character: 'unknown', sign: 'unknown' },
];

export function getRiLookupData() {
  return _cache;
}

export function setRiLookupData(data) {
  _cache = normalizeData(data);
  return _cache;
}

function normalizeData(raw) {
  if (!raw || !Array.isArray(raw.records)) return { counts: { giaChart: 0, minerals: 0, total: 0 }, records: [] };
  const records = raw.records.map((r, idx) => ({
    idx,
    name: r[0],
    kind: r[1], // 'G' = GIA Chart, 'M' = Mineral
    opticType: r[2] || '',
    opticSign: r[3] || '',
    riMin: r[4],
    riMax: r[5],
    drMin: r[6],
    drMax: r[7],
    crystalSystem: r[8] || '',
    riDisplay: r[9] || '',
    source: r[10] || '',
    otl: r[4] > 1.81 || r[5] > 1.81,
  }));
  return { counts: raw.counts || { total: records.length }, records };
}

export async function loadRiLookupData(fetchImpl = globalThis.fetch) {
  if (_cache) return _cache;
  if (_inflight) return _inflight;
  _inflight = Promise.resolve()
    .then(() => fetchImpl(DATA_URL))
    .then(resp => {
      if (!resp || !resp.ok) throw new Error(`Failed to load ri_lookup_index.json (${resp?.status ?? 'network'})`);
      return resp.json();
    })
    .then(json => {
      _cache = normalizeData(json);
      return _cache;
    })
    .finally(() => {
      _inflight = null;
    });
  return _inflight;
}

export function parseRiQuery({
  low = '',
  high = '',
  tolerance = '0.005',
  birefringence = '',
  drTolerance = '0.004',
  character = 'unknown',
  sign = 'unknown',
  scope = 'all', // 'all' | 'gia' | 'mineral'
  strict = true,
  query = '',
} = {}) {
  const sLow = String(low ?? '').trim();
  const sHigh = String(high ?? '').trim();
  const sTol = String(tolerance ?? '').trim();
  const sDr = String(birefringence ?? '').trim();
  const sDrTol = String(drTolerance ?? '').trim();

  let riRange = null;
  if (sLow || sHigh) {
    const a = sLow ? Number(sLow) : Number(sHigh);
    const b = sHigh ? Number(sHigh) : a;
    const tol = sTol === '' ? 0.005 : Number(sTol);
    if (!Number.isFinite(a) || !Number.isFinite(b) || !Number.isFinite(tol)) {
      return { valid: false, error: 'Enter valid numeric RI readings and tolerance.' };
    }
    if (a < 1.0 || a > 5.0 || b < 1.0 || b > 5.0 || tol < 0 || tol > 1.5) {
      return { valid: false, error: 'Refractive index must be between 1.000 and 5.000, with nonnegative tolerance.' };
    }
    const lo = Math.min(a, b);
    const hi = Math.max(a, b);
    riRange = {
      low: lo,
      high: hi,
      tol,
      min: Math.max(1.0, lo - tol),
      max: Math.min(5.0, hi + tol),
      mid: (lo + hi) / 2,
    };
  }

  let drRange = null;
  if (sDr) {
    const v = Number(sDr);
    const dt = sDrTol === '' ? 0.004 : Number(sDrTol);
    if (!Number.isFinite(v) || v < 0 || v > 1.0 || !Number.isFinite(dt) || dt < 0) {
      return { valid: false, error: 'Birefringence must be between 0.000 and 1.000 with nonnegative tolerance.' };
    }
    drRange = { value: v, tol: dt, min: Math.max(0, v - dt), max: v + dt };
  }

  return {
    valid: true,
    error: null,
    riRange,
    drRange,
    character: character || 'unknown',
    sign: sign || 'unknown',
    scope: scope || 'all',
    strict: Boolean(strict),
    query: String(query ?? '').trim().toLowerCase(),
  };
}

function charMatches(recChar, wanted) {
  if (!wanted || wanted === 'unknown') return 'na';
  if (!recChar) return 'missing';
  if (recChar === wanted) return 'match';
  if (wanted === 'anisotropic' && (recChar === 'uniaxial' || recChar === 'biaxial' || recChar === 'anisotropic')) return 'match';
  if ((wanted === 'uniaxial' || wanted === 'biaxial') && recChar === 'anisotropic') return 'partial';
  return 'conflict';
}

function signMatches(recSign, wanted) {
  if (!wanted || wanted === 'unknown') return 'na';
  if (!recSign) return 'missing';
  if (recSign === wanted || recSign === 'variable') return 'match';
  return 'conflict';
}

export function lookupRefractiveIndex(data, params = {}) {
  const parsed = parseRiQuery(params);
  if (!parsed.valid) return { valid: false, error: parsed.error, supported: [], lowEvidence: [], total: 0 };

  const records = data?.records || [];
  const hasAnyFilter = Boolean(
    parsed.riRange || parsed.drRange || parsed.character !== 'unknown' || parsed.sign !== 'unknown' || parsed.query
  );
  if (!hasAnyFilter) {
    return { valid: true, error: null, supported: [], lowEvidence: [], total: 0, awaitingInput: true };
  }

  const supported = [];
  const lowEvidence = [];

  for (const rec of records) {
    if (parsed.scope === 'gia' && rec.kind !== 'G') continue;
    if (parsed.scope === 'mineral' && rec.kind !== 'M') continue;
    if (parsed.query && !rec.name.toLowerCase().includes(parsed.query) && !rec.crystalSystem.toLowerCase().includes(parsed.query)) {
      continue;
    }

    const evidence = [];
    let conflicts = 0;
    let matched = 0;
    let comparable = 0;
    let distance = 0;

    if (parsed.riRange) {
      comparable++;
      const overlap = rec.riMax >= parsed.riRange.min && rec.riMin <= parsed.riRange.max;
      if (overlap) {
        matched++;
        const recMid = (rec.riMin + rec.riMax) / 2;
        const exactIn = parsed.riRange.low <= rec.riMax && parsed.riRange.high >= rec.riMin;
        distance = exactIn ? Math.abs(recMid - parsed.riRange.mid) * 0.25 : Math.min(Math.abs(rec.riMin - parsed.riRange.high), Math.abs(rec.riMax - parsed.riRange.low)) + 0.001;
        evidence.push({ property: 'Refractive Index', status: exactIn ? 'Exact overlap' : 'Within tolerance', recorded: rec.riDisplay });
      } else {
        conflicts++;
        evidence.push({ property: 'Refractive Index', status: 'Outside range', recorded: rec.riDisplay });
      }
    }

    if (parsed.drRange) {
      if (rec.drMin != null && rec.drMax != null) {
        comparable++;
        const overlap = rec.drMax >= parsed.drRange.min && rec.drMin <= parsed.drRange.max;
        if (overlap) {
          matched++;
          evidence.push({ property: 'Birefringence', status: 'Compatible', recorded: rec.drMin === rec.drMax ? rec.drMin.toFixed(4) : `${rec.drMin.toFixed(4)}\u2013${rec.drMax.toFixed(4)}` });
        } else {
          conflicts++;
          evidence.push({ property: 'Birefringence', status: 'Outside range', recorded: `${rec.drMin.toFixed(4)}\u2013${rec.drMax.toFixed(4)}` });
        }
      } else {
        evidence.push({ property: 'Birefringence', status: 'Unavailable', recorded: 'Not recorded' });
      }
    }

    if (parsed.character !== 'unknown') {
      const st = charMatches(rec.opticType, parsed.character);
      if (st === 'match' || st === 'partial') {
        comparable++;
        matched++;
        evidence.push({ property: 'Optical Character', status: st === 'match' ? 'Compatible' : 'Broad match', recorded: rec.opticType });
      } else if (st === 'conflict') {
        comparable++;
        conflicts++;
        evidence.push({ property: 'Optical Character', status: 'Conflict', recorded: rec.opticType });
      } else {
        evidence.push({ property: 'Optical Character', status: 'Unavailable', recorded: 'Not recorded' });
      }
    }

    if (parsed.sign !== 'unknown') {
      const st = signMatches(rec.opticSign, parsed.sign);
      if (st === 'match') {
        comparable++;
        matched++;
        evidence.push({ property: 'Optic Sign', status: 'Compatible', recorded: rec.opticSign });
      } else if (st === 'conflict') {
        comparable++;
        conflicts++;
        evidence.push({ property: 'Optic Sign', status: 'Conflict', recorded: rec.opticSign });
      } else {
        evidence.push({ property: 'Optic Sign', status: 'Unavailable', recorded: 'Not recorded' });
      }
    }

    if (parsed.strict && conflicts > 0) continue;
    if (!parsed.strict && conflicts > 1) continue;
    if (evidence.length > 0 && matched === 0 && !parsed.query) continue;

    const quality = conflicts === 0
      ? (matched === evidence.length ? 'Strong match' : 'Compatible')
      : 'Flexible match (1 conflict)';
    const lowEv = evidence.length > 1 && comparable < evidence.length;
    const item = {
      ...rec,
      evidence,
      matched,
      comparable,
      conflicts,
      quality,
      lowEvidence: lowEv,
      score: matched * 100 - conflicts * 80 + (rec.kind === 'G' ? 12 : 0) - distance * 500,
    };
    if (lowEv) lowEvidence.push(item);
    else supported.push(item);
  }

  const cmp = (a, b) => (b.score - a.score) || a.name.localeCompare(b.name);
  supported.sort(cmp);
  lowEvidence.sort(cmp);

  return {
    valid: true,
    error: null,
    parsed,
    supported,
    lowEvidence,
    total: supported.length + lowEvidence.length,
  };
}

export function formatRiCopySummary(params, result, limit = 15) {
  const lines = ['MineralAtlas — Refractive Index Lookup'];
  if (params.low || params.high) {
    lines.push(`RI Reading: ${params.low || params.high}${params.high && params.high !== params.low ? `\u2013${params.high}` : ''} (\u00b1${params.tolerance || '0.005'})`);
  }
  if (params.birefringence) lines.push(`Birefringence: ${params.birefringence}`);
  if (params.character && params.character !== 'unknown') lines.push(`Optical Character: ${params.character}`);
  if (params.sign && params.sign !== 'unknown') lines.push(`Optic Sign: ${params.sign}`);
  lines.push(`Candidates: ${result.supported.length} supported, ${result.lowEvidence.length} low-evidence`);
  lines.push('');
  for (const r of result.supported.slice(0, limit)) {
    const dr = r.drMin != null ? ` | DR ${r.drMin === r.drMax ? r.drMin.toFixed(4) : `${r.drMin.toFixed(4)}\u2013${r.drMax.toFixed(4)}`}` : '';
    const oc = r.opticType ? ` | ${r.opticType}${r.opticSign ? ` (${r.opticSign})` : ''}` : '';
    lines.push(`- ${r.name} [${r.kind === 'G' ? 'GIA Chart' : 'Mineral'}]: RI ${r.riDisplay}${dr}${oc} (${r.source})`);
  }
  return lines.join('\n');
}
