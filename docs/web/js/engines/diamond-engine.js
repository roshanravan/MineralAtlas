/**
 * MineralAtlas Web — Diamond Price Calculator Engine (CSV / Manual)
 * Exact port of `DiamondPriceCalculatorEngine.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Strictly zero proprietary Rapaport price lists are bundled.
 * Direct Rapaport network login is Android-only due to browser CORS restrictions;
 * this web module supports Manual Pricing and 100% client-side authorized CSV import.
 */

export const DIAMOND_SHAPES = [
  { code: 'RD', label: 'Round', benchmark: 'Round' },
  { code: 'PR', label: 'Princess', benchmark: 'Pear' },
  { code: 'CU', label: 'Cushion', benchmark: 'Pear' },
  { code: 'OV', label: 'Oval', benchmark: 'Pear' },
  { code: 'EM', label: 'Emerald', benchmark: 'Pear' },
  { code: 'AS', label: 'Asscher', benchmark: 'Pear' },
  { code: 'RA', label: 'Radiant', benchmark: 'Pear' },
  { code: 'PS', label: 'Pear', benchmark: 'Pear' },
  { code: 'MQ', label: 'Marquise', benchmark: 'Pear' },
  { code: 'HT', label: 'Heart', benchmark: 'Pear' },
  { code: 'OEC', label: 'Old European', benchmark: 'Round' },
  { code: 'OMC', label: 'Old Mine', benchmark: 'Pear' },
];

export const COLOR_GRADES = ['D', 'E', 'F', 'G', 'H', 'I', 'J', 'K', 'L', 'M'];
export const CLARITY_GRADES = ['FL', 'IF', 'VVS1', 'VVS2', 'VS1', 'VS2', 'SI1', 'SI2', 'SI3', 'I1', 'I2', 'I3'];

export function getShapeByCode(code) {
  return DIAMOND_SHAPES.find(s => s.code === code) || DIAMOND_SHAPES[0];
}

export function parseNum(raw) {
  if (raw === null || raw === undefined) return null;
  const clean = String(raw).trim().replace(/[$,\s%]/g, '');
  if (!clean || !/^[+-]?(?:\d+(?:\.\d+)?|\.\d+)$/.test(clean)) return null;
  const n = Number(clean);
  return Number.isFinite(n) ? n : null;
}

export function formatMoney(n, decimals = 2) {
  if (!Number.isFinite(n)) return '—';
  const sign = n < 0 ? '-' : '';
  const abs = Math.abs(n).toFixed(decimals);
  const [i, f] = abs.split('.');
  const grouped = i.replace(/\B(?=(\d{3})+(?!\d))/g, ',');
  return `${sign}$${f !== undefined ? `${grouped}.${f}` : grouped}`;
}

export function formatPct(n, decimals = 2) {
  if (!Number.isFinite(n)) return '—';
  const rounded = Number(n.toFixed(decimals));
  if (rounded === 0) return '0%';
  return `${rounded > 0 ? '+' : ''}${rounded}%`;
}

/**
 * Exact bidirectional pricing formulas matching DiamondPriceCalculatorEngine.kt:
 *   Benchmark Total = W × R
 *   P = R × (1 + D/100)
 *   T = W × P
 */
export function calculateFromAdjustment(weightCt, benchmarkPerCt, adjustmentPct = 0) {
  if (!(weightCt > 0)) return { valid: false, error: 'Enter a carat weight greater than zero.' };
  if (!(benchmarkPerCt > 0)) return { valid: false, error: 'Enter a positive benchmark or manual reference price/ct.' };
  const adj = Number.isFinite(adjustmentPct) ? adjustmentPct : 0;
  if (adj < -100) return { valid: false, error: 'Adjustment cannot be below -100%.' };
  const factor = 1 + adj / 100;
  const benchmarkTotal = weightCt * benchmarkPerCt;
  const netPerCt = Math.max(0, benchmarkPerCt * factor);
  const netTotal = Math.max(0, weightCt * netPerCt);
  return { valid: true, weightCt, benchmarkPerCt, benchmarkTotal, adjustmentPct: adj, netPerCt, netTotal, hasReferenceBenchmark: true };
}

export function calculateFromNetPerCt(weightCt, benchmarkPerCt, netPerCt) {
  if (!(weightCt > 0)) return { valid: false, error: 'Enter a carat weight greater than zero.' };
  if (!(netPerCt >= 0)) return { valid: false, error: 'Net price per carat cannot be negative.' };
  const netTotal = weightCt * netPerCt;
  const hasRef = benchmarkPerCt > 0;
  const benchmarkTotal = hasRef ? weightCt * benchmarkPerCt : null;
  const adjustmentPct = hasRef ? ((netPerCt / benchmarkPerCt) - 1) * 100 : null;
  return { valid: true, weightCt, benchmarkPerCt: hasRef ? benchmarkPerCt : null, benchmarkTotal, adjustmentPct, netPerCt, netTotal, hasReferenceBenchmark: hasRef };
}

export function calculateFromNetTotal(weightCt, benchmarkPerCt, netTotal) {
  if (!(weightCt > 0)) return { valid: false, error: 'Enter a carat weight greater than zero.' };
  if (!(netTotal >= 0)) return { valid: false, error: 'Net total price cannot be negative.' };
  const netPerCt = netTotal / weightCt;
  const hasRef = benchmarkPerCt > 0;
  const benchmarkTotal = hasRef ? weightCt * benchmarkPerCt : null;
  const adjustmentPct = hasRef ? ((netTotal / benchmarkTotal) - 1) * 100 : null;
  return { valid: true, weightCt, benchmarkPerCt: hasRef ? benchmarkPerCt : null, benchmarkTotal, adjustmentPct, netPerCt, netTotal, hasReferenceBenchmark: hasRef };
}

/**
 * Centralized Traditional List 5 (>= 6.00 ct) & Optional List 10 (>= 10.00 ct with List 5 fallback) resolver.
 */
export function lookupBenchmark(entries, benchmarkShape, weightCt, colorGrade, clarityGrade, mapFlToIf = true, enableList10 = false) {
  if (!(weightCt > 0)) {
    return { matchedEntry: null, bracketLabel: null, statusNote: 'Enter a valid carat weight.', convention: 'Manual' };
  }
  if (!entries || !entries.length) {
    return { matchedEntry: null, bracketLabel: null, statusNote: 'No CSV price list loaded — Manual Pricing active.', convention: 'Manual' };
  }
  const colorUp = colorGrade.trim().toUpperCase();
  const clarityUp = clarityGrade.trim().toUpperCase();

  const fmtBracket = e => `${e.minCt.toFixed(2)}–${e.maxCt.toFixed(2)} ct`;

  const resolve = (targetClarity, mappedFl) => {
    const spec = entries.filter(e =>
      e.shape === benchmarkShape &&
      e.color === colorUp &&
      e.clarity === targetClarity
    );
    if (!spec.length) return null;

    const list5 = spec.find(e => e.minCt === 5 && e.maxCt < 6)
      || spec.filter(e => e.minCt >= 5 && e.minCt < 6).sort((a, b) => a.minCt - b.minCt)[0] || null;

    const tenPlus = spec.filter(e => e.minCt >= 10);
    const list10 = tenPlus.find(e => weightCt >= e.minCt && weightCt <= e.maxCt)
      || tenPlus.find(e => e.minCt === 10)
      || tenPlus.sort((a, b) => a.minCt - b.minCt)[0] || null;

    const flTag = mappedFl ? ' (FL→IF ref)' : '';

    if (weightCt < 6) {
      const exact = spec.find(e => weightCt >= e.minCt && weightCt <= e.maxCt);
      if (!exact) return null;
      const label = fmtBracket(exact);
      const isList5 = exact.minCt >= 5 && exact.minCt < 6;
      return {
        matchedEntry: exact,
        bracketLabel: label,
        usedFlToIf: mappedFl,
        convention: isList5 ? 'Traditional List 5' : 'Standard Weight Bracket',
        statusNote: `Matched ${benchmarkShape} ${label} · ${colorUp} ${targetClarity}${flTag}`,
      };
    }

    if (enableList10 && weightCt >= 10) {
      if (list10) {
        const label = fmtBracket(list10);
        return {
          matchedEntry: list10,
          bracketLabel: label,
          usedFlToIf: mappedFl,
          convention: '10-Carat Price List (List 10)',
          statusNote: `List 10 (${label}) applied to ${weightCt.toFixed(2)} ct ${benchmarkShape} ${colorUp} ${targetClarity}${flTag}`,
        };
      }
      if (list5) {
        const label = fmtBracket(list5);
        return {
          matchedEntry: list5,
          bracketLabel: label,
          usedFlToIf: mappedFl,
          convention: 'Traditional List 5 (List 10 Unavailable)',
          statusNote: `List 10 unavailable — fell back to Traditional List 5 (${label})${flTag}`,
        };
      }
      return null;
    }

    if (list5) {
      const label = fmtBracket(list5);
      return {
        matchedEntry: list5,
        bracketLabel: label,
        usedFlToIf: mappedFl,
        convention: 'Traditional List 5',
        statusNote: `Traditional List 5 (${label}) applied to ${weightCt.toFixed(2)} ct ${benchmarkShape} ${colorUp} ${targetClarity}${flTag}`,
      };
    }
    return null;
  };

  const direct = resolve(clarityUp, false);
  if (direct) return direct;
  if (clarityUp === 'FL' && mapFlToIf) {
    const flMapped = resolve('IF', true);
    if (flMapped) return flMapped;
  }
  return {
    matchedEntry: null,
    bracketLabel: null,
    usedFlToIf: false,
    convention: 'Manual Fallback',
    statusNote: `No CSV entry for ${benchmarkShape} ${weightCt.toFixed(2)} ct ${colorUp} ${clarityUp} — enter a manual reference price/ct.`,
  };
}

function splitCsvLine(line, delim) {
  const out = [];
  let cur = '';
  let inQuotes = false;
  for (let i = 0; i < line.length; i++) {
    const ch = line[i];
    if (ch === '"') { inQuotes = !inQuotes; continue; }
    if (ch === delim && !inQuotes) { out.push(cur.trim()); cur = ''; continue; }
    cur += ch;
  }
  out.push(cur.trim());
  return out;
}

/**
 * Client-side CSV validator & normalizer matching DiamondPriceListParser.inspectAndParseCsv().
 * Rejects HTML/login pages, invalid grades, negative prices, and overlapping brackets.
 * Detects printed-hundreds (×100) scaling when median raw price < 500.
 */
export function parseDiamondCsv(rawText, scaleMultiplier = null) {
  const trimmed = String(rawText || '').trim();
  if (!trimmed) return { valid: false, errors: ['CSV input is empty.'], warnings: [], entries: [] };

  const head = trimmed.slice(0, 400).toLowerCase();
  if (['<html', '<!doctype', '<form', 'unauthorized', 'access denied'].some(t => head.includes(t))) {
    return { valid: false, errors: ['Rejected non-CSV content (looks like an HTML or authentication error page).'], warnings: [], entries: [] };
  }

  const lines = trimmed.split(/\r?\n/).map(l => l.trim()).filter(Boolean);
  if (!lines.length) return { valid: false, errors: ['No rows found in CSV.'], warnings: [], entries: [] };

  const first = lines[0];
  const delim = (first.split(';').length > first.split(',').length) ? ';'
    : (first.split('\t').length > first.split(',').length) ? '\t' : ',';

  const firstCols = splitCsvLine(first, delim);
  const hasHeader = firstCols.some(c => ['shape', 'clarity', 'color', 'low_size', 'high_size', 'caratprice', 'price', 'date'].includes(c.toLowerCase()));
  const dataLines = hasHeader ? lines.slice(1) : lines;
  if (!dataLines.length) return { valid: false, errors: ['CSV contains only a header row and zero records.'], warnings: [], entries: [] };

  const warnings = [];
  const errors = [];
  const rawRows = [];
  const seen = new Set();
  let duplicates = 0;

  dataLines.forEach((line, idx) => {
    const cols = splitCsvLine(line, delim);
    if (cols.length < 6) {
      errors.push(`Row ${idx + 1}: expected at least 6 columns (shape, clarity, color, low_size, high_size, price[, date]).`);
      return;
    }
    const shapeRaw = cols[0].toUpperCase();
    let shape = null;
    if (['BR', 'RD', 'ROUND', 'RB'].includes(shapeRaw)) shape = 'Round';
    else if (['PS', 'PR', 'PEAR', 'FANCY'].includes(shapeRaw)) shape = 'Pear';
    else { errors.push(`Row ${idx + 1}: unrecognized shape '${cols[0]}'.`); return; }

    let clarity, color, minCt, maxCt;
    if (parseNum(cols[1]) !== null) {
      minCt = parseNum(cols[1]);
      maxCt = parseNum(cols[2]);
      color = cols[3].toUpperCase();
      clarity = cols[4].toUpperCase();
    } else {
      clarity = cols[1].toUpperCase();
      color = cols[2].toUpperCase();
      minCt = parseNum(cols[3]);
      maxCt = parseNum(cols[4]);
    }
    const rawPrice = parseNum(cols[5]);
    const pubDate = (cols[6] || '').trim() || 'Unknown';

    if (!COLOR_GRADES.includes(color)) { errors.push(`Row ${idx + 1}: unsupported color '${color}'.`); return; }
    if (!CLARITY_GRADES.includes(clarity)) { errors.push(`Row ${idx + 1}: unsupported clarity '${clarity}'.`); return; }
    if (!(minCt > 0) || !(maxCt >= minCt)) { errors.push(`Row ${idx + 1}: invalid weight bracket.`); return; }
    if (!(rawPrice > 0)) { errors.push(`Row ${idx + 1}: price must be positive.`); return; }

    const key = `${shape}|${minCt}|${maxCt}|${color}|${clarity}`;
    if (seen.has(key)) { duplicates++; return; }
    seen.add(key);
    rawRows.push({ shape, clarity, color, minCt, maxCt, rawPrice, pubDate });
  });

  if (duplicates > 0) warnings.push(`Skipped ${duplicates} duplicate row(s).`);
  if (!rawRows.length) return { valid: false, errors: errors.slice(0, 8), warnings, entries: [] };

  // Overlap check per (shape, color, clarity)
  const groups = new Map();
  for (const r of rawRows) {
    const gk = `${r.shape}|${r.color}|${r.clarity}`;
    if (!groups.has(gk)) groups.set(gk, []);
    groups.get(gk).push(r);
  }
  for (const [gk, arr] of groups.entries()) {
    arr.sort((a, b) => a.minCt - b.minCt);
    for (let i = 0; i < arr.length - 1; i++) {
      if (arr[i].maxCt >= arr[i + 1].minCt) {
        errors.push(`Overlapping brackets for ${gk.replaceAll('|', ' ')}: ${arr[i].minCt}–${arr[i].maxCt} overlaps ${arr[i + 1].minCt}–${arr[i + 1].maxCt}.`);
        break;
      }
    }
  }

  if (errors.length) return { valid: false, errors: errors.slice(0, 8), warnings, entries: [] };

  const sortedPrices = rawRows.map(r => r.rawPrice).sort((a, b) => a - b);
  const medianRaw = sortedPrices[Math.floor(sortedPrices.length / 2)];
  const likelyHundreds = medianRaw < 500;
  const mult = scaleMultiplier ?? (likelyHundreds ? 100 : 1);
  if (likelyHundreds && scaleMultiplier === null) {
    warnings.push(`Median raw CSV price is ${medianRaw} (< 500) — applied ×100 Printed Hundreds normalization. Switch scale below if your file is already in full USD/ct.`);
  }

  const entries = rawRows.map(r => ({
    shape: r.shape,
    clarity: r.clarity,
    color: r.color,
    minCt: r.minCt,
    maxCt: r.maxCt,
    pricePerCarat: r.rawPrice * mult,
    pubDate: r.pubDate,
  }));

  const pubDate = rawRows.find(r => r.pubDate !== 'Unknown')?.pubDate || 'Unknown';
  const shapes = [...new Set(rawRows.map(r => r.shape))];

  return { valid: true, errors: [], warnings, entries, pubDate, shapes, medianRaw, appliedMultiplier: mult };
}

/** Purely synthetic educational demo CSV (explicitly fictional — NOT real proprietary market data). */
export const FICTIONAL_DEMO_CSV = `shape,clarity,color,low_size,high_size,caratprice,date
BR,IF,D,1.00,1.49,15000,Fictional Demo
BR,VVS1,D,1.00,1.49,13200,Fictional Demo
BR,VS1,F,1.00,1.49,9400,Fictional Demo
BR,VS2,G,1.00,1.49,7800,Fictional Demo
BR,SI1,G,1.00,1.49,6400,Fictional Demo
BR,VS1,G,1.50,1.99,11200,Fictional Demo
BR,VS2,G,2.00,2.99,16500,Fictional Demo
BR,VS1,F,5.00,5.99,36000,Fictional Demo
BR,VS1,F,10.00,10.99,52000,Fictional Demo
PS,VS1,F,1.00,1.49,8200,Fictional Demo
PS,VS2,G,1.00,1.49,6900,Fictional Demo
PS,VS1,F,5.00,5.99,31000,Fictional Demo`;

export function formatCopyOutput(format, opts) {
  const { shape, benchmarkShape, color, clarity, result, sourceLabel, bracketLabel, convention } = opts;
  if (!result.valid) return 'Incomplete calculation';
  const w = result.weightCt.toFixed(2);
  const p0 = formatMoney(result.netPerCt, 0);
  const t0 = formatMoney(result.netTotal, 0);
  const adj = result.adjustmentPct != null ? ` ${formatPct(result.adjustmentPct)}` : '';
  if (format === 'Compact') return `${w} ${color} ${clarity} ${shape.code}${adj} | ${p0}/ct | ${t0}`;
  if (format === 'Dealer') {
    const refPart = result.adjustmentPct != null
      ? ` (${formatPct(result.adjustmentPct)} off ${benchmarkShape} ref${bracketLabel ? ` ${bracketLabel}` : ''})`
      : ' (Manual)';
    return `${shape.label} ${w}ct ${color}/${clarity}${refPart} -> ${formatMoney(result.netPerCt)}/ct | Total ${formatMoney(result.netTotal)}`;
  }
  const lines = [
    'MineralAtlas Diamond Price Calculation',
    `Spec: ${w} ct ${shape.label} · Color ${color} · Clarity ${clarity}`,
  ];
  if (result.hasReferenceBenchmark && result.benchmarkPerCt != null) {
    lines.push(`Reference (${sourceLabel} · ${benchmarkShape}${bracketLabel ? ` · ${bracketLabel}` : ''}${convention ? ` · ${convention}` : ''}): ${formatMoney(result.benchmarkPerCt)}/ct (Total ${formatMoney(result.benchmarkTotal)})`);
    lines.push(`Adjustment: ${formatPct(result.adjustmentPct)}`);
  } else {
    lines.push('Source: Manual Pricing (no benchmark discount)');
  }
  lines.push(`Net: ${formatMoney(result.netPerCt)}/ct · Net Total: ${formatMoney(result.netTotal)}`);
  return lines.join('\n');
}
