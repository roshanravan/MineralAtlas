/**
 * MineralAtlas Web — International Ring Size Converter Engine (43 Reference Rows)
 * Exact read-only port of RingSizeTool() in ProfessionalScientificTools.kt +
 * the 43-row 
ings correspondence chart from professional_laboratory.json
 * (MineralAtlas Android v1.8.2 Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

export const RING_SCALE_LABELS = [
  'US / Canada',
  'UK / Australia',
  'Switzerland (EU / ISO)',
  'Asia (Japan / China)',
  'Diameter (mm)',
  'Circumference (mm)',
];

// Exact 43 rows: [diameterMm, circumferenceMm, usCanada, ukAustralia, switzerland, asia, sourceRow]
const RAW_RING_ROWS = [[14.1, 44.3, "3", "F", "4", "4", 4], [14.3, 44.9, "3.25", "F.5", "5.25", "5", 5], [14.5, 45.6, "3.5", "G", "", "", 6], [14.7, 46.2, "3.75", "G.5", "6.5", "6", 7], [14.9, 46.8, "4", "H", "", "7", 8], [15.1, 47.4, "4.25", "H.5", "7.75", "", 9], [15.3, 48.1, "4.5", "I", "", "8", 10], [15.5, 48.7, "4.75", "", "9", "", 11], [15.7, 49.3, "5", "J", "", "9", 12], [15.9, 50.0, "5.25", "J.5", "10", "", 13], [16.1, 50.6, "5.5", "K", "", "10", 14], [16.3, 51.2, "5.75", "K.5", "11.75", "", 15], [16.5, 51.8, "6", "L", "12.75", "11", 16], [16.7, 52.5, "6.25", "L.5", "", "12", 17], [16.9, 53.1, "6.5", "M", "14", "13", 18], [17.1, 53.7, "6.75", "M.5", "", "", 19], [17.3, 54.3, "7", "N", "15.25", "14", 20], [17.5, 55.0, "7.25", "N.5", "", "", 21], [17.7, 55.6, "7.5", "O", "16.5", "15", 22], [17.9, 56.2, "7.75", "O.5", "", "", 23], [18.1, 56.9, "8", "P", "17.75", "16", 24], [18.3, 57.5, "8.25", "P.5", "", "", 25], [18.5, 58.1, "8.5", "Q", "", "17", 26], [18.8, 59.1, "8.75", "Q.5", "19", "", 27], [19.0, 59.7, "9", "R", "", "18", 28], [19.2, 60.3, "9.25", "R.5", "20.25", "", 29], [19.4, 60.9, "9.5", "S", "", "19", 30], [19.6, 61.6, "9.75", "S.5", "21.5", "", 31], [19.8, 62.2, "10", "T", "", "20", 32], [20.0, 62.8, "10.25", "T.5", "", "21", 33], [20.2, 63.5, "10.5", "U", "22.75", "22", 34], [20.4, 64.1, "10.75", "U.5", "", "", 35], [20.6, 64.7, "11", "V", "", "23", 36], [20.8, 65.3, "11.25", "V.5", "25", "", 37], [21.0, 66.0, "11.5", "W", "", "24", 38], [21.2, 66.6, "11.75", "W.5", "", "", 39], [21.4, 67.2, "12", "X", "27.5", "25", 40], [21.6, 67.9, "12.25", "X.5", "", "", 41], [21.8, 68.5, "12.5", "Y", "28.75", "26", 42], [22.0, 69.1, "12.75", "Z", "", "", 43], [22.2, 69.7, "13", "Z.5", "", "27", 44], [22.4, 70.4, "13.25", "", "", "", 45], [22.6, 71.0, "13.5", "Z1", "", "", 46]];

export const RING_SIZE_ROWS = RAW_RING_ROWS.map(([diameter, circumference, us, uk, ch, asia, sourceRow]) => ({
  diameter,
  circumference,
  codes: [us, uk, ch, asia],
  us,
  uk,
  switzerland: ch,
  asia,
  euIso: Math.round(circumference),
  sourceRow,
}));

export const RING_BOUNDS = {
  minDiameter: Math.min(...RING_SIZE_ROWS.map(r => r.diameter)),
  maxDiameter: Math.max(...RING_SIZE_ROWS.map(r => r.diameter)),
  minCircumference: Math.min(...RING_SIZE_ROWS.map(r => r.circumference)),
  maxCircumference: Math.max(...RING_SIZE_ROWS.map(r => r.circumference)),
};

export function parseRingNumber(raw) {
  const s = String(raw ?? '').trim().replace(',', '.');
  if (!s || !/^[+-]?(?:\d+(?:\.\d+)?|\.\d+)$/.test(s)) return null;
  const n = Number(s);
  return Number.isFinite(n) ? n : null;
}

/**
 * Exact port of RingSizeTool() matching logic from ProfessionalScientificTools.kt.
 * - systemIndex 0..3: exact case-insensitive regional code match.
 * - systemIndex 4 (Diameter mm) or 5 (Circumference mm): nearest chart row(s) within chart bounds
 *   (tie tolerance 1e-7), plus exact analytical π conversion.
 */
export function lookupRingSize(systemIndex, rawValue) {
  const trimmed = String(rawValue ?? '').trim();
  if (!trimmed) {
    return { status: 'empty', matches: [], analytical: null, message: '' };
  }

  if (systemIndex >= 0 && systemIndex < 4) {
    const q = trimmed.toLowerCase();
    const matches = RING_SIZE_ROWS.filter(r => r.codes[systemIndex] && r.codes[systemIndex].toLowerCase() === q);
    return {
      status: matches.length ? 'matched' : 'no_match',
      matches,
      analytical: null,
      message: matches.length ? '' : 'No size in the 43-row chart matches this regional entry.',
    };
  }

  const measurement = parseRingNumber(trimmed);
  if (measurement === null || measurement <= 0) {
    return {
      status: 'invalid',
      matches: [],
      analytical: null,
      message: 'Enter a valid positive millimeter measurement.',
    };
  }

  const isDiameter = systemIndex === 4;
  const analytical = isDiameter
    ? { diameterMm: measurement, circumferenceMm: measurement * Math.PI }
    : { diameterMm: measurement / Math.PI, circumferenceMm: measurement };

  const minBound = isDiameter ? RING_BOUNDS.minDiameter : RING_BOUNDS.minCircumference;
  const maxBound = isDiameter ? RING_BOUNDS.maxDiameter : RING_BOUNDS.maxCircumference;
  if (measurement < minBound || measurement > maxBound) {
    return {
      status: 'out_of_chart_range',
      matches: [],
      analytical,
      message: `Measurement is outside the 43-row chart bounds (${minBound.toFixed(1)}–${maxBound.toFixed(1)} mm); showing exact analytical π conversion only.`,
    };
  }

  const metric = row => (isDiameter ? row.diameter : row.circumference);
  const bestDist = Math.min(...RING_SIZE_ROWS.map(r => Math.abs(metric(r) - measurement)));
  const matches = RING_SIZE_ROWS.filter(r => Math.abs(Math.abs(metric(r) - measurement) - bestDist) < 1e-7);

  return {
    status: 'matched',
    matches,
    analytical,
    nearestDeltaMm: bestDist,
    message: '',
  };
}

export function formatRingRowSummary(row) {
  const c = v => (v && String(v).trim() ? v : '—');
  return [
    `International Ring Size (Chart Entry #${row.sourceRow})`,
    `Inside Diameter: ${row.diameter.toFixed(1)} mm · Inside Circumference: ${row.circumference.toFixed(1)} mm`,
    `US / Canada: ${c(row.us)} | UK / Australia: ${c(row.uk)} | Switzerland: ${c(row.switzerland)} | Asia: ${c(row.asia)} | ISO/EU ≈ ${row.euIso}`,
  ].join('\n');
}
