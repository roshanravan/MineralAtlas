/**
 * MineralAtlas Web — Complete Precious Metals & Jeweler Engineering Suite (60 Modes + Metallurgy Reference)
 * Full Android parity with `PreciousMetalsEngine.kt`, `JewelerFormCalculators.kt`, and `PreciousMetalsLabScreen.kt`.
 */

import * as PM from '../engines/precious-metals-engine.js';
import { parseWeightNumber } from '../engines/weight-engine.js';

const HIST_KEY = 'mineralatlas-web-pm-history-v1';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function num(v) {
  return parseWeightNumber(v);
}

function intVal(v) {
  const s = String(v ?? '').trim();
  return /^-?\d+$/.test(s) ? Number(s) : null;
}

function loadHist() {
  try {
    const raw = JSON.parse(localStorage.getItem(HIST_KEY) || '[]');
    return Array.isArray(raw) ? raw.slice(0, 30) : [];
  } catch {
    return [];
  }
}

function saveHist(items) {
  try { localStorage.setItem(HIST_KEY, JSON.stringify(items.slice(0, 30))); } catch {}
}

// ── Inline SVG Engineering Diagrams (matches CalcDiagramType in PreciousMetalsEngine.kt) ──
function renderDiagramSvg(res) {
  if (!res || !res.diagramType || res.diagramType === 'None') return '';
  const { diagramType: t, diagramParamA: a, diagramParamB: b, diagramParamC: c, diagramLabel: lbl } = res;
  let inner = '';

  if (t === 'AlloyBar') {
    const pct = Math.max(0, Math.min(100, a));
    const wPure = (pct / 100) * 320;
    inner = `
      <rect x="20" y="22" width="320" height="24" rx="6" fill="var(--panel)" stroke="var(--line)"/>
      <rect x="20" y="22" width="${wPure.toFixed(1)}" height="24" rx="6" fill="var(--accent)"/>
      <text x="180" y="64" text-anchor="middle" font-size="11" fill="var(--muted)">${esc(lbl)}</text>
    `;
  } else if (t === 'BangleProfile' || t === 'RingProfile' || t === 'WireCrossSection') {
    const isHollow = t === 'BangleProfile' && c > 0;
    const rx = Math.max(16, Math.min(55, (a / Math.max(a, b, 1)) * 46));
    const ry = Math.max(14, Math.min(40, (b / Math.max(a, b, 1)) * 34));
    inner = `
      <ellipse cx="180" cy="36" rx="${rx.toFixed(1)}" ry="${ry.toFixed(1)}" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="2"/>
      ${isHollow ? `<ellipse cx="180" cy="36" rx="${Math.max(6, rx * 0.62).toFixed(1)}" ry="${Math.max(5, ry * 0.62).toFixed(1)}" fill="var(--bg)" stroke="var(--accent)" stroke-width="1.4" stroke-dasharray="4 3"/>` : ''}
      <text x="180" y="76" text-anchor="middle" font-size="11" fill="var(--muted)">${esc(lbl)}</text>
    `;
  } else if (t === 'ChainLayout') {
    const n = Math.min(15, Math.max(3, Math.round(a || 9)));
    const startX = 40;
    const step = 280 / Math.max(1, n - 1);
    const mid = (n - 1) / 2;
    const grad = c > 0 && Math.abs(b - c) > 0.05;
    let dots = '';
    for (let i = 0; i < n; i++) {
      const f = grad && mid > 0 ? 1 - Math.abs(i - mid) / mid : 1;
      const r = grad ? 4.5 + f * 5.5 : 7;
      dots += `<circle cx="${(startX + i * step).toFixed(1)}" cy="34" r="${r.toFixed(1)}" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.5"/>`;
    }
    inner = `<line x1="30" y1="34" x2="330" y2="34" stroke="var(--line)" stroke-width="1.5"/>${dots}<text x="180" y="68" text-anchor="middle" font-size="11" fill="var(--muted)">${esc(lbl)}</text>`;
  } else if (t === 'StoneCircle') {
    const n = Math.min(28, Math.max(4, Math.round(a || 12)));
    const deg = Math.min(360, Math.max(60, b || 360));
    const rad = 26;
    const startRad = (-deg / 2 - 90) * (Math.PI / 180);
    let dots = '';
    for (let i = 0; i < n; i++) {
      const frac = deg >= 359 ? i / n : (n === 1 ? 0.5 : i / (n - 1));
      const ang = startRad + frac * deg * (Math.PI / 180);
      const cx = 180 + rad * Math.cos(ang);
      const cy = 38 + rad * Math.sin(ang);
      dots += `<circle cx="${cx.toFixed(1)}" cy="${cy.toFixed(1)}" r="3.4" fill="var(--accent)" />`;
    }
    inner = `<circle cx="180" cy="38" r="${rad}" fill="none" stroke="var(--line)" stroke-width="1.5"/>${dots}<text x="180" y="76" text-anchor="middle" font-size="11" fill="var(--muted)">${esc(lbl)}</text>`;
  } else if (t === 'PlatingFilm') {
    const h = Math.max(4, Math.min(18, Math.log10(Math.max(0.1, a) * 10 + 1) * 7));
    inner = `
      <rect x="40" y="34" width="280" height="22" rx="4" fill="var(--panel)" stroke="var(--line)"/>
      <rect x="40" y="${(34 - h).toFixed(1)}" width="280" height="${h.toFixed(1)}" rx="3" fill="var(--accent)"/>
      <text x="180" y="72" text-anchor="middle" font-size="11" fill="var(--muted)">${esc(lbl)}</text>
    `;
  } else {
    return '';
  }

  return `<div style="background:var(--bg);border:1px solid var(--line);border-radius:.7rem;padding:.45rem;margin-bottom:.75rem;text-align:center">
    <svg viewBox="0 0 360 82" style="width:100%;max-width:360px;height:76px;display:block;margin:0 auto" aria-hidden="true">${inner}</svg>
  </div>`;
}

// ── Shared Helper Presets ──
const ALLOYS = PM.PRECIOUS_METALS_DATASET.alloys;
const RING_SIZES = PM.PRECIOUS_METALS_DATASET.ringSizes;
const PLATING_ELS = PM.PRECIOUS_METALS_DATASET.platingElements;

const CURRENCY_OPTS = ['USD', 'EUR', 'GBP', 'CAD', 'CHF', 'AUD', 'JPY'];

// ── Complete 60-Calculator Schema Definitions across All 7 Groups ──
const GROUPS = {
  precious_metals: {
    eyebrow: 'Precious Metals Laboratory · 15 Exact & Commercial Modes',
    title: 'Precious Metals & Alloy Calculators',
    subtitle: 'Intrinsic melt value, karat/fineness conversion (K, ‰, %, Zolotnik, Loth), alloy preparation/dilution/enrichment, mixed batches, density, replacement, scrap, refining, net metal, purchase offers & plumb solders.',
    calcs: [
      {
        id: 'pm_value', name: '1. Melt Value',
        helper: 'alloyDensityFineness',
        fields: [
          { k: 'w', l: 'Gross Weight (g)', v: '10.0' },
          { k: 'f', l: 'Fineness (‰ · e.g. 585, 750, 950)', v: '750' },
          { k: 'spot', l: 'Spot Price (per Troy Oz)', v: '2650' },
          { k: 'cur', l: 'Currency', type: 'select', opts: CURRENCY_OPTS, v: 'USD' },
        ],
        run: f => PM.calcMetalValue(num(f.w), num(f.f), num(f.spot), f.cur),
      },
      {
        id: 'pm_karat_fineness', name: '2. Karat & Fineness',
        fields: [
          { k: 'val', l: 'Input Purity Value', v: '18' },
          { k: 'sys', l: 'Input System', type: 'select', opts: ['Karat', 'Millesimal', 'Percent', 'Zolotnik', 'Loth'], v: 'Karat' },
        ],
        run: f => PM.calcKaratFineness(num(f.val), f.sys),
      },
      {
        id: 'pm_pure_content', name: '3. Pure Content',
        helper: 'alloyDensityFineness',
        fields: [
          { k: 'w', l: 'Gross Alloy Weight (g)', v: '12.5' },
          { k: 'f', l: 'Fineness (‰)', v: '585' },
        ],
        run: f => PM.calcPureContent(num(f.w), num(f.f)),
      },
      {
        id: 'pm_alloy_prep', name: '4. Alloy Prep',
        fields: [
          { k: 'w', l: 'Target Total Weight (g)', v: '20.0' },
          { k: 'f', l: 'Target Fineness (‰)', v: '750' },
          { k: 'ag', l: 'Silver Share of Base Alloy (%)', v: '50' },
        ],
        run: f => PM.calcAlloyPreparation(num(f.w), num(f.f), num(f.ag)),
      },
      {
        id: 'pm_alloy_dilution', name: '5. Alloy Dilution',
        fields: [
          { k: 'w', l: 'Current Metal Weight (g)', v: '10.0' },
          { k: 'cf', l: 'Current Fineness (‰)', v: '750' },
          { k: 'tf', l: 'Target Lower Fineness (‰)', v: '585' },
        ],
        run: f => PM.calcAlloyDilution(num(f.w), num(f.cf), num(f.tf)),
      },
      {
        id: 'pm_alloy_enrichment', name: '6. Alloy Enrichment',
        fields: [
          { k: 'w', l: 'Current Metal Weight (g)', v: '10.0' },
          { k: 'cf', l: 'Current Fineness (‰)', v: '585' },
          { k: 'tf', l: 'Target Higher Fineness (‰)', v: '750' },
          { k: 'af', l: 'Added High-Fineness Metal (‰)', v: '999.9' },
        ],
        run: f => PM.calcAlloyEnrichment(num(f.w), num(f.cf), num(f.tf), num(f.af)),
      },
      {
        id: 'pm_mixed_karat', name: '7. Mixed Karat',
        fields: [
          { k: 'w1', l: 'Lot 1 Weight (g)', v: '8.0' }, { k: 'f1', l: 'Lot 1 Fineness (‰)', v: '750' },
          { k: 'w2', l: 'Lot 2 Weight (g)', v: '6.0' }, { k: 'f2', l: 'Lot 2 Fineness (‰)', v: '585' },
          { k: 'w3', l: 'Lot 3 Weight (g, opt)', v: '' }, { k: 'f3', l: 'Lot 3 Fineness (‰)', v: '417' },
          { k: 'w4', l: 'Lot 4 Weight (g, opt)', v: '' }, { k: 'f4', l: 'Lot 4 Fineness (‰)', v: '916.7' },
        ],
        run: f => PM.calcMixedKarat([
          [num(f.w1), num(f.f1)], [num(f.w2), num(f.f2)], [num(f.w3), num(f.f3)], [num(f.w4), num(f.f4)],
        ].filter(([w, fn]) => w !== null && fn !== null)),
      },
      {
        id: 'pm_weight_conv', name: '8. Weight Convert',
        fields: [
          { k: 'val', l: 'Mass Value', v: '1.0' },
          { k: 'u', l: 'Input Unit', type: 'select', opts: ['ozt', 'g', 'dwt', 'gr', 'ct', 'kg'], v: 'ozt' },
        ],
        run: f => PM.calcMetalWeightConvert(num(f.val), f.u),
      },
      {
        id: 'pm_density_est', name: '9. Alloy Density',
        fields: [
          { k: 'p1', l: 'Gold (Au, 19.32) %', v: '75.0' },
          { k: 'p2', l: 'Silver (Ag, 10.49) %', v: '12.5' },
          { k: 'p3', l: 'Copper (Cu, 8.96) %', v: '12.5' },
          { k: 'p4', l: 'Palladium (Pd, 12.02) %', v: '0' },
          { k: 'p5', l: 'Zinc (Zn, 7.14) %', v: '0' },
        ],
        run: f => PM.calcMetalDensity([
          ['Au', num(f.p1) || 0, 19.32],
          ['Ag', num(f.p2) || 0, 10.49],
          ['Cu', num(f.p3) || 0, 8.96],
          ['Pd', num(f.p4) || 0, 12.02],
          ['Zn', num(f.p5) || 0, 7.14],
        ]),
      },
      {
        id: 'pm_replacement', name: '10. Metal Replacement',
        fields: [
          { k: 'w', l: 'Original Metal Weight (g)', v: '6.0' },
          { k: 'd1', l: 'Original Alloy Density (g/cm³)', v: '13.07' },
          { k: 'd2', l: 'Target Alloy Density (g/cm³)', v: '20.10' },
        ],
        run: f => PM.calcMetalReplacement(num(f.w), num(f.d1), num(f.d2)),
      },
      {
        id: 'pm_scrap_parcel', name: '11. Scrap Parcel',
        fields: [
          { k: 'w1', l: 'Lot 1 Weight (g)', v: '12.0' }, { k: 'f1', l: 'Lot 1 Fineness (‰)', v: '585' },
          { k: 'w2', l: 'Lot 2 Weight (g)', v: '8.5' }, { k: 'f2', l: 'Lot 2 Fineness (‰)', v: '750' },
          { k: 'w3', l: 'Lot 3 Weight (g, opt)', v: '' }, { k: 'f3', l: 'Lot 3 Fineness (‰)', v: '417' },
          { k: 'spot', l: 'Spot Price (per Troy Oz)', v: '2650' },
          { k: 'cur', l: 'Currency', type: 'select', opts: CURRENCY_OPTS, v: 'USD' },
        ],
        run: f => PM.calcScrapParcel([
          [num(f.w1), num(f.f1)], [num(f.w2), num(f.f2)], [num(f.w3), num(f.f3)],
        ].filter(([w, fn]) => w !== null && fn !== null), num(f.spot), f.cur),
      },
      {
        id: 'pm_refining_return', name: '12. Refining Return',
        helper: 'alloyDensityFineness',
        fields: [
          { k: 'w', l: 'Gross Scrap Weight (g)', v: '50.0' },
          { k: 'f', l: 'Assayed Fineness (‰)', v: '585' },
          { k: 'spot', l: 'Spot Price (per Troy Oz)', v: '2650' },
          { k: 'rec', l: 'Refiner Recovery (%)', v: '98.0' },
          { k: 'fee', l: 'Fixed Assay / Melt Fee', v: '75' },
          { k: 'cur', l: 'Currency', type: 'select', opts: CURRENCY_OPTS, v: 'USD' },
        ],
        run: f => PM.calcRefiningReturn(num(f.w), num(f.f), num(f.spot), num(f.rec), num(f.fee), f.cur),
      },
      {
        id: 'pm_net_weight', name: '13. Net Metal Weight',
        fields: [
          { k: 'w', l: 'Gross Mounted Weight (g)', v: '8.50' },
          { k: 'ct', l: 'Total Mounted Gem Carats (ct)', v: '2.50' },
          { k: 'other', l: 'Other Non-Metal (springs/enamel, g)', v: '0.15' },
        ],
        run: f => PM.calcNetMetalWeight(num(f.w), num(f.ct), num(f.other) ?? 0),
      },
      {
        id: 'pm_purchase_offer', name: '14. Purchase Offer',
        helper: 'alloyDensityFineness',
        fields: [
          { k: 'w', l: 'Net Metal Weight (g)', v: '15.0' },
          { k: 'f', l: 'Fineness (‰)', v: '585' },
          { k: 'spot', l: 'Spot Price (per Troy Oz)', v: '2650' },
          { k: 'margin', l: 'Buyer Margin / Spread (%)', v: '18' },
          { k: 'ded', l: 'Fixed Handling Deduction', v: '0' },
          { k: 'cur', l: 'Currency', type: 'select', opts: CURRENCY_OPTS, v: 'USD' },
        ],
        run: f => PM.calcPurchaseOffer(num(f.w), num(f.f), num(f.spot), num(f.margin), num(f.ded) ?? 0, f.cur),
      },
      {
        id: 'pm_solder_comp', name: '15. Plumb Solder',
        fields: [
          { k: 'k', l: 'Gold Karat (8–22K)', v: '14' },
          { k: 'grade', l: 'Flow Grade', type: 'select', opts: ['Hard', 'Medium', 'Easy', 'Extra-Easy'], v: 'Medium' },
          { k: 'w', l: 'Batch Weight (g)', v: '10.0' },
        ],
        run: f => PM.calcSolderComposition(num(f.k), f.grade, num(f.w)),
      },
    ],
  },

  bracelets_bangles: {
    eyebrow: 'Bracelet & Bangle Engineering · 7 Full-Parity Modes',
    title: 'Bracelet & Bangle Calculators',
    subtitle: 'Wrist fit allowances, circular & oval bangle sizing (Ramanujan ellipse), solid/hollow bangle weight (Pappus), tennis/link/beaded bracelet layouts, and link resizing.',
    calcs: [
      {
        id: 'br_size_conv', name: '1. Bracelet Size',
        fields: [
          { k: 'wrist', l: 'Wrist Circumference (mm)', v: '165' },
          { k: 'fit', l: 'Fit Style', type: 'select', opts: ['Snug', 'Comfort', 'Loose'], v: 'Comfort' },
        ],
        run: f => PM.calcBraceletSize(num(f.wrist), f.fit),
      },
      {
        id: 'br_bangle_size', name: '2. Bangle Size',
        fields: [
          { k: 'maj', l: 'Inner Major Diameter (mm)', v: '62' },
          { k: 'min', l: 'Inner Minor Diameter (mm, oval)', v: '52' },
          { k: 'oval', l: 'Shape', type: 'select', opts: ['Oval', 'Round'], v: 'Oval' },
        ],
        run: f => PM.calcBangleSize(num(f.maj), num(f.min), f.oval === 'Oval'),
      },
      {
        id: 'br_bangle_weight', name: '3. Bangle Weight',
        helper: 'alloyDensityOnly',
        fields: [
          { k: 'maj', l: 'Inner Major ID (mm)', v: '62' },
          { k: 'min', l: 'Inner Minor ID (mm)', v: '52' },
          { k: 'w', l: 'Band Width (mm)', v: '5.0' },
          { k: 't', l: 'Band Thickness (mm)', v: '2.5' },
          { k: 'wall', l: 'Hollow Wall (mm · 0 = solid)', v: '0' },
          { k: 'prof', l: 'Cross-Section', type: 'select', opts: ['Comfort-Fit Oval', 'Flat', 'D-Shape / Half-Round', 'Round Tube/Wire'], v: 'D-Shape / Half-Round' },
          { k: 'rho', l: 'Alloy Density (g/cm³)', v: '15.58' },
        ],
        run: f => PM.calcBangleWeight(num(f.maj), num(f.min), num(f.w), num(f.t), num(f.wall) ?? 0, f.prof, num(f.rho)),
      },
      {
        id: 'br_tennis', name: '4. Tennis Bracelet',
        fields: [
          { k: 'len', l: 'Finished Length (mm · 7" = 177.8)', v: '177.8' },
          { k: 'clasp', l: 'Clasp Length (mm)', v: '10.0' },
          { k: 'sd', l: 'Stone Diameter (mm)', v: '3.0' },
          { k: 'gap', l: 'Setting Link Gap (mm)', v: '0.6' },
          { k: 'ct', l: 'Carat per Stone (ct)', v: '0.10' },
        ],
        run: f => PM.calcTennisBracelet(num(f.len), num(f.clasp), num(f.sd), num(f.gap), num(f.ct)),
      },
      {
        id: 'br_link', name: '5. Link Bracelet',
        fields: [
          { k: 'len', l: 'Target Length (mm)', v: '190.5' },
          { k: 'clasp', l: 'Clasp Length (mm)', v: '12.0' },
          { k: 'pitch', l: 'Effective Link Pitch (mm)', v: '8.5' },
          { k: 'wl', l: 'Weight per Link (g)', v: '0.75' },
          { k: 'wc', l: 'Clasp Weight (g)', v: '1.8' },
        ],
        run: f => PM.calcLinkBracelet(num(f.len), num(f.clasp), num(f.pitch), num(f.wl), num(f.wc)),
      },
      {
        id: 'br_resize', name: '6. Bracelet Resize',
        fields: [
          { k: 'cur', l: 'Current Length (mm)', v: '190.5' },
          { k: 'tgt', l: 'Target Length (mm)', v: '177.8' },
          { k: 'pitch', l: 'Link Pitch (mm)', v: '6.5' },
          { k: 'wl', l: 'Weight per Link (g)', v: '0.60' },
        ],
        run: f => PM.calcBraceletResize(num(f.cur), num(f.tgt), num(f.pitch), num(f.wl)),
      },
      {
        id: 'br_beaded', name: '7. Beaded Bracelet',
        fields: [
          { k: 'len', l: 'Target Length (mm)', v: '180' },
          { k: 'bd', l: 'Bead Diameter (mm)', v: '8.0' },
          { k: 'sp', l: 'Knot / Spacer Gap (mm)', v: '0.3' },
          { k: 'clasp', l: 'Clasp Length (mm)', v: '10.0' },
          { k: 'sg', l: 'Gem / Bead SG', v: '2.66' },
        ],
        run: f => PM.calcBeadedBracelet(num(f.len), num(f.bd), num(f.sp), num(f.clasp), num(f.sg)),
      },
    ],
  },

  necklaces_chains: {
    eyebrow: 'Necklace & Chain Engineering · 8 Full-Parity Modes',
    title: 'Necklace & Chain Calculators',
    subtitle: 'Necklace length standards, empirical chain weight & length scaling, diamond rivière & graduated layouts, bead & multi-strand calculators, and necklace resizing.',
    calcs: [
      {
        id: 'nk_length_ref', name: '1. Length Standards',
        fields: [
          { k: 'v', l: 'Necklace Length', v: '18' },
          { k: 'u', l: 'Unit', type: 'select', opts: ['in', 'cm', 'mm'], v: 'in' },
        ],
        run: f => PM.calcNecklaceLength(num(f.v), f.u),
      },
      {
        id: 'nk_chain_weight', name: '2. Chain Weight',
        fields: [
          { k: 'len', l: 'Chain Length (cm)', v: '45.7' },
          { k: 'refW', l: 'Sample Ref Weight per cm (g/cm)', v: '0.45' },
          { k: 'r1', l: 'Ref Alloy Density (g/cm³)', v: '13.07' },
          { k: 'r2', l: 'Target Alloy Density (g/cm³)', v: '15.58' },
          { k: 'fill', l: 'Hollow Fill Ratio (0.1–1.0)', v: '1.0' },
        ],
        run: f => PM.calcChainWeight(num(f.len), num(f.refW), num(f.r1), num(f.r2), num(f.fill)),
      },
      {
        id: 'nk_chain_len_wt', name: '3. Chain Length ↔ Weight',
        fields: [
          { k: 'kl', l: 'Known Sample Length (cm)', v: '45.0' },
          { k: 'kw', l: 'Known Sample Weight (g)', v: '18.0' },
          { k: 'tgt', l: 'Target Length (cm) or Weight (g)', v: '50.8' },
          { k: 'mode', l: 'Solve For', type: 'select', opts: ['Weight (g)', 'Length (cm)'], v: 'Weight (g)' },
        ],
        run: f => PM.calcChainLengthWeight(num(f.kl), num(f.kw), num(f.tgt), f.mode === 'Weight (g)'),
      },
      {
        id: 'nk_diamond_riviere', name: '4. Diamond Rivière',
        fields: [
          { k: 'len', l: 'Finished Length (mm · 16" = 406.4)', v: '406.4' },
          { k: 'clasp', l: 'Clasp Length (mm)', v: '12.0' },
          { k: 'c', l: 'Center Stone Diameter (mm)', v: '4.5' },
          { k: 'e', l: 'End Stone Diameter (mm)', v: '2.8' },
          { k: 'gap', l: 'Link Clearance Gap (mm)', v: '0.6' },
          { k: 'grad', l: 'Layout', type: 'select', opts: ['Graduated', 'Uniform'], v: 'Graduated' },
        ],
        run: f => PM.calcDiamondRiviere(num(f.len), num(f.clasp), num(f.c), num(f.e), num(f.gap), f.grad === 'Graduated'),
      },
      {
        id: 'nk_graduated_layout', name: '5. Graduated Layout',
        fields: [
          { k: 'cnt', l: 'Stone Count (3–300)', v: '45' },
          { k: 'c', l: 'Center Diameter (mm)', v: '6.0' },
          { k: 'e', l: 'End Diameter (mm)', v: '3.0' },
          { k: 'gap', l: 'Gap Between Stones (mm)', v: '0.5' },
          { k: 'sg', l: 'Gemstone SG', v: '4.00' },
        ],
        run: f => PM.calcGraduatedLayout(intVal(f.cnt), num(f.c), num(f.e), num(f.gap), num(f.sg)),
      },
      {
        id: 'nk_bead_strand', name: '6. Bead Strand',
        fields: [
          { k: 'len', l: 'Target Length (mm · 18" = 457.2)', v: '457.2' },
          { k: 'c', l: 'Center Bead Diameter (mm)', v: '8.0' },
          { k: 'e', l: 'End Bead Diameter (mm)', v: '6.0' },
          { k: 'grad', l: 'Layout', type: 'select', opts: ['Uniform', 'Graduated'], v: 'Uniform' },
          { k: 'knot', l: 'Knot Allowance (mm)', v: '0.4' },
          { k: 'clasp', l: 'Clasp Length (mm)', v: '12.0' },
          { k: 'sg', l: 'Bead SG', v: '2.66' },
        ],
        run: f => PM.calcBeadStrand(num(f.len), num(f.c), num(f.e), f.grad === 'Graduated', num(f.knot), num(f.clasp), num(f.sg)),
      },
      {
        id: 'nk_multi_strand', name: '7. Multi-Strand',
        fields: [
          { k: 'len', l: 'Inner Strand Length (mm)', v: '406.4' },
          { k: 'strands', l: 'Number of Strands (1–8)', v: '3' },
          { k: 'step', l: 'Outer Strand Drape Step (mm)', v: '12.7' },
          { k: 'bd', l: 'Bead Diameter (mm)', v: '6.0' },
          { k: 'knot', l: 'Knot Allowance (mm)', v: '0.3' },
          { k: 'clasp', l: 'Clasp Length (mm)', v: '12.0' },
          { k: 'sg', l: 'Bead SG', v: '2.73' },
        ],
        run: f => PM.calcMultiStrand(num(f.len), intVal(f.strands), num(f.step), num(f.bd), num(f.knot), num(f.clasp), num(f.sg)),
      },
      {
        id: 'nk_resize', name: '8. Necklace Resize',
        fields: [
          { k: 'cur', l: 'Current Length (mm)', v: '457.2' },
          { k: 'tgt', l: 'Target Length (mm)', v: '508.0' },
          { k: 'wt', l: 'Current Weight (g)', v: '22.0' },
          { k: 'pitch', l: 'Link / Bead Pitch (mm)', v: '5.0' },
        ],
        run: f => PM.calcNecklaceResize(num(f.cur), num(f.tgt), num(f.wt), num(f.pitch)),
      },
    ],
  },

  earrings: {
    eyebrow: 'Earring Engineering & Pair Matching · 5 Full-Parity Modes',
    title: 'Earring Calculators & Matching Assistant',
    subtitle: 'Diamond stud TCW & diameter sizing, solid/hollow torus hoop weights, inside-out hoop layouts, pair mass balance, and user-tolerance stone matching.',
    calcs: [
      {
        id: 'er_diamond_stud', name: '1. Diamond Stud',
        fields: [
          { k: 'ct', l: 'Carat Weight Input (ct)', v: '1.00' },
          { k: 'mode', l: 'Input Represents', type: 'select', opts: ['Pair TCW', 'Single Stud'], v: 'Pair TCW' },
        ],
        run: f => PM.calcDiamondStud(num(f.ct), f.mode === 'Pair TCW'),
      },
      {
        id: 'er_hoop_weight', name: '2. Hoop Weight',
        helper: 'alloyDensityOnly',
        fields: [
          { k: 'od', l: 'Hoop Outer Diameter (mm)', v: '30.0' },
          { k: 'td', l: 'Tube / Wire Diameter (mm)', v: '2.5' },
          { k: 'wall', l: 'Hollow Wall (mm · 0 = solid)', v: '0.4' },
          { k: 'arc', l: 'Arc Coverage (90–360°)', v: '320' },
          { k: 'rho', l: 'Alloy Density (g/cm³)', v: '13.07' },
        ],
        run: f => PM.calcHoopWeight(num(f.od), num(f.td), num(f.wall) ?? 0, num(f.arc), num(f.rho)),
      },
      {
        id: 'er_inside_out_hoop', name: '3. Inside-Out Hoop',
        fields: [
          { k: 'od', l: 'Outer Diameter (mm)', v: '28.0' },
          { k: 'th', l: 'Hoop Radial Thickness (mm)', v: '2.8' },
          { k: 'sd', l: 'Stone Diameter (mm)', v: '2.0' },
          { k: 'gap', l: 'Setting Gap (mm)', v: '0.35' },
          { k: 'ct', l: 'Carat per Stone (ct)', v: '0.033' },
        ],
        run: f => PM.calcInsideOutHoop(num(f.od), num(f.th), num(f.sd), num(f.gap), num(f.ct)),
      },
      {
        id: 'er_pair_calc', name: '4. Earring Pair',
        fields: [
          { k: 'mg', l: 'Single Earring Metal Weight (g)', v: '2.40' },
          { k: 'ct', l: 'Single Earring Gem Carats (ct)', v: '0.75' },
        ],
        run: f => PM.calcEarringPair(num(f.mg), num(f.ct)),
      },
      {
        id: 'er_matching_assist', name: '5. Pair Matching',
        fields: [
          { k: 'l1', l: 'Stone 1 Length (mm)', v: '6.50' }, { k: 'w1', l: 'Stone 1 Width (mm)', v: '6.48' },
          { k: 'd1', l: 'Stone 1 Depth (mm)', v: '3.98' }, { k: 'c1', l: 'Stone 1 Weight (ct)', v: '1.02' },
          { k: 'l2', l: 'Stone 2 Length (mm)', v: '6.56' }, { k: 'w2', l: 'Stone 2 Width (mm)', v: '6.52' },
          { k: 'd2', l: 'Stone 2 Depth (mm)', v: '4.04' }, { k: 'c2', l: 'Stone 2 Weight (ct)', v: '1.05' },
          { k: 'dtol', l: 'Face-Up Tolerance (± mm)', v: '0.20' }, { k: 'ctol', l: 'Weight Tolerance (± %)', v: '5.0' },
        ],
        run: f => PM.calcEarringMatching(num(f.l1), num(f.w1), num(f.d1) ?? 0, num(f.c1) ?? 0, num(f.l2), num(f.w2), num(f.d2) ?? 0, num(f.c2) ?? 0, num(f.dtol), num(f.ctol)),
      },
    ],
  },

  rings_settings: {
    eyebrow: 'Ring & Stone-Setting Engineering · 8 Full-Parity Modes',
    title: 'Ring & Setting Calculators',
    subtitle: 'Ring band weight (Pappus), resizing strip delta, full/half-eternity circular packing, halo perimeters, honeycomb pavé, channel layouts, and neutral-axis bezel strip bending.',
    calcs: [
      {
        id: 'rg_band_weight', name: '1. Ring Band Weight',
        helper: 'ringAndAlloy',
        fields: [
          { k: 'id', l: 'Inner Diameter (mm · US 7 = 17.32)', v: '17.32' },
          { k: 'w', l: 'Band Width (mm)', v: '4.0' },
          { k: 't', l: 'Band Thickness (mm)', v: '1.8' },
          { k: 'prof', l: 'Shank Profile', type: 'select', opts: ['Comfort-Fit / Court', 'Flat', 'Half-Round / D-Shape', 'Knife-Edge'], v: 'Comfort-Fit / Court' },
          { k: 'rho', l: 'Alloy Density (g/cm³)', v: '15.58' },
        ],
        run: f => PM.calcRingBandWeight(num(f.id), num(f.w), num(f.t), f.prof, num(f.rho)),
      },
      {
        id: 'rg_resize', name: '2. Ring Resizing',
        helper: 'alloyDensityOnly',
        fields: [
          { k: 'd1', l: 'Old Inner Diameter (mm)', v: '16.51' },
          { k: 'd2', l: 'New Inner Diameter (mm)', v: '17.32' },
          { k: 'w', l: 'Shank Width (mm)', v: '3.0' },
          { k: 't', l: 'Shank Thickness (mm)', v: '1.6' },
          { k: 'rho', l: 'Alloy Density (g/cm³)', v: '15.58' },
        ],
        run: f => PM.calcRingResize(num(f.d1), num(f.d2), num(f.w), num(f.t), num(f.rho)),
      },
      {
        id: 'rg_eternity', name: '3. Eternity Band',
        helper: 'ringOnly',
        fields: [
          { k: 'id', l: 'Inner Diameter (mm)', v: '17.32' },
          { k: 'h', l: 'Setting Radial Height (mm)', v: '2.0' },
          { k: 'sd', l: 'Stone Diameter (mm)', v: '2.5' },
          { k: 'gap', l: 'Shared-Prong Gap (mm)', v: '0.35' },
          { k: 'ct', l: 'Carat per Stone (ct)', v: '0.06' },
        ],
        run: f => PM.calcEternityBand(num(f.id), num(f.h), num(f.sd), num(f.gap), num(f.ct)),
      },
      {
        id: 'rg_half_eternity', name: '4. Half-Eternity',
        helper: 'ringOnly',
        fields: [
          { k: 'id', l: 'Inner Diameter (mm)', v: '17.32' },
          { k: 'h', l: 'Setting Radial Height (mm)', v: '2.0' },
          { k: 'deg', l: 'Coverage Angle (60–300°)', v: '180' },
          { k: 'sd', l: 'Stone Diameter (mm)', v: '2.5' },
          { k: 'gap', l: 'Gap (mm)', v: '0.35' },
          { k: 'ct', l: 'Carat per Stone (ct)', v: '0.06' },
        ],
        run: f => PM.calcHalfEternity(num(f.id), num(f.h), num(f.deg), num(f.sd), num(f.gap), num(f.ct)),
      },
      {
        id: 'rg_halo', name: '5. Halo Stones',
        fields: [
          { k: 'shape', l: 'Center Shape', type: 'select', opts: ['Round', 'Oval', 'Emerald / Cushion', 'Rectangle'], v: 'Oval' },
          { k: 'cl', l: 'Center Length (mm)', v: '8.0' },
          { k: 'cw', l: 'Center Width (mm)', v: '6.0' },
          { k: 'air', l: 'Airline Gap (mm)', v: '0.25' },
          { k: 'md', l: 'Melee Diameter (mm)', v: '1.3' },
          { k: 'mg', l: 'Melee Gap (mm)', v: '0.2' },
          { k: 'ct', l: 'Carat per Melee (ct)', v: '0.01' },
        ],
        run: f => PM.calcHaloStones(f.shape, num(f.cl), num(f.cw), num(f.air), num(f.md), num(f.mg), num(f.ct)),
      },
      {
        id: 'rg_pave', name: '6. Pavé Stones',
        fields: [
          { k: 'l', l: 'Zone Length (mm)', v: '14.0' },
          { k: 'w', l: 'Zone Width (mm)', v: '5.0' },
          { k: 'md', l: 'Melee Diameter (mm)', v: '1.2' },
          { k: 'gap', l: 'Bead Clearance (mm)', v: '0.25' },
          { k: 'ct', l: 'Carat per Melee (ct)', v: '0.008' },
        ],
        run: f => PM.calcPaveStones(num(f.l), num(f.w), num(f.md), num(f.gap), num(f.ct)),
      },
      {
        id: 'rg_channel', name: '7. Channel Setting',
        fields: [
          { k: 'cl', l: 'Channel Length (mm)', v: '22.0' },
          { k: 'sl', l: 'Stone Length (mm)', v: '2.5' },
          { k: 'gap', l: 'Inter-Stone Clearance (mm)', v: '0.1' },
          { k: 'ct', l: 'Carat per Stone (ct)', v: '0.09' },
        ],
        run: f => PM.calcChannelSetting(num(f.cl), num(f.sl), num(f.gap), num(f.ct)),
      },
      {
        id: 'rg_bezel', name: '8. Bezel Strip',
        helper: 'alloyDensityOnly',
        fields: [
          { k: 'l', l: 'Stone Length (mm)', v: '8.0' },
          { k: 'w', l: 'Stone Width (mm)', v: '6.0' },
          { k: 'oval', l: 'Outline', type: 'select', opts: ['Oval', 'Round'], v: 'Oval' },
          { k: 'h', l: 'Bezel Height (mm)', v: '3.5' },
          { k: 't', l: 'Strip Thickness (mm)', v: '0.6' },
          { k: 'rho', l: 'Alloy Density (g/cm³)', v: '15.58' },
        ],
        run: f => PM.calcBezelMetal(num(f.l), num(f.w), f.oval === 'Oval', num(f.h), num(f.t), num(f.rho)),
      },
    ],
  },

  manufacturing_bench: {
    eyebrow: 'Manufacturing & Bench Jeweler Engineering · 11 Full-Parity Modes',
    title: 'Manufacturing & Bench Jeweler Calculators',
    subtitle: 'Wire, ASTM B258 AWG / BSI SWG gauge, sheet & hollow tube weights, wax-to-metal casting charges, shrinkage scaling, yield accounting, metal volume, jump rings, workshop cost, and markup vs. margin pricing.',
    calcs: [
      {
        id: 'mf_wire_weight', name: '1. Wire Weight',
        helper: 'alloyDensityOnly',
        fields: [
          { k: 'prof', l: 'Wire Profile', type: 'select', opts: ['Round', 'Square', 'Rectangular', 'Half-Round', 'Oval'], v: 'Round' },
          { k: 'a', l: 'Diameter / Width A (mm)', v: '1.63' },
          { k: 'b', l: 'Height B (mm · Rect/Half/Oval)', v: '1.0' },
          { k: 'len', l: 'Length (mm)', v: '150' },
          { k: 'rho', l: 'Alloy Density (g/cm³)', v: '13.07' },
        ],
        run: f => PM.calcWireWeight(f.prof, num(f.a), num(f.b), num(f.len), num(f.rho)),
      },
      {
        id: 'mf_wire_gauge', name: '2. Wire Gauge',
        fields: [
          { k: 'v', l: 'Input Value', v: '14' },
          { k: 'm', l: 'Input System', type: 'select', opts: ['AWG', 'SWG', 'mm', 'in'], v: 'AWG' },
        ],
        run: f => PM.calcWireGauge(num(f.v), f.m),
      },
      {
        id: 'mf_sheet_weight', name: '3. Sheet Weight',
        helper: 'alloyDensityOnly',
        fields: [
          { k: 'l', l: 'Length (mm)', v: '50' },
          { k: 'w', l: 'Width (mm)', v: '30' },
          { k: 't', l: 'Thickness (mm)', v: '1.0' },
          { k: 'rho', l: 'Alloy Density (g/cm³)', v: '10.36' },
        ],
        run: f => PM.calcSheetWeight(num(f.l), num(f.w), num(f.t), num(f.rho)),
      },
      {
        id: 'mf_tube_weight', name: '4. Tube Weight',
        helper: 'alloyDensityOnly',
        fields: [
          { k: 'od', l: 'Outer Diameter (mm)', v: '4.0' },
          { k: 'wall', l: 'Wall Thickness (mm)', v: '0.5' },
          { k: 'len', l: 'Length (mm)', v: '50' },
          { k: 'rho', l: 'Alloy Density (g/cm³)', v: '15.58' },
        ],
        run: f => PM.calcTubeWeight(num(f.od), num(f.wall), num(f.len), num(f.rho)),
      },
      {
        id: 'mf_wax_to_metal', name: '5. Wax-to-Metal',
        helper: 'alloyDensityOnly',
        fields: [
          { k: 'wax', l: 'Sprued Wax / Resin Weight (g)', v: '1.20' },
          { k: 'wd', l: 'Wax / Resin Density (0.7–1.4)', v: '0.98' },
          { k: 'rho', l: 'Target Metal Density (g/cm³)', v: '15.58' },
          { k: 'btn', l: 'Casting Button Reserve (g)', v: '12.0' },
        ],
        run: f => PM.calcWaxToMetal(num(f.wax), num(f.wd), num(f.rho), num(f.btn)),
      },
      {
        id: 'mf_casting_shrink', name: '6. Casting Shrinkage',
        fields: [
          { k: 'dim', l: 'Target Finished Dimension (mm)', v: '17.32' },
          { k: 'pct', l: 'Measured Shop Linear Shrinkage (%)', v: '2.5' },
        ],
        run: f => PM.calcCastingShrinkage(num(f.dim), num(f.pct)),
      },
      {
        id: 'mf_casting_yield', name: '7. Casting Yield',
        fields: [
          { k: 'chg', l: 'Total Crucible Charge (g)', v: '45.0' },
          { k: 'fin', l: 'Finished Castings Weight (g)', v: '24.5' },
          { k: 'spr', l: 'Recoverable Sprues & Button (g)', v: '19.8' },
        ],
        run: f => PM.calcCastingYield(num(f.chg), num(f.fin), num(f.spr)),
      },
      {
        id: 'mf_metal_volume', name: '8. Metal Volume',
        helper: 'alloyDensityOnly',
        fields: [
          { k: 'v', l: 'Input Mass (g) or Volume (cm³)', v: '10.0' },
          { k: 'rho', l: 'Alloy Density (g/cm³)', v: '15.58' },
          { k: 'm', l: 'Solve For', type: 'select', opts: ['Volume (cm³)', 'Mass (g)'], v: 'Volume (cm³)' },
        ],
        run: f => PM.calcMetalVolume(num(f.v), num(f.rho), f.m === 'Volume (cm³)'),
      },
      {
        id: 'mf_jump_ring', name: '9. Jump Ring',
        helper: 'alloyDensityOnly',
        fields: [
          { k: 'id', l: 'Mandrel Inner Diameter (mm)', v: '4.0' },
          { k: 'wd', l: 'Wire Diameter (mm)', v: '1.0' },
          { k: 'cnt', l: 'Ring Count', v: '50' },
          { k: 'rho', l: 'Alloy Density (g/cm³)', v: '10.36' },
        ],
        run: f => PM.calcJumpRing(num(f.id), num(f.wd), intVal(f.cnt), num(f.rho)),
      },
      {
        id: 'mf_material_cost', name: '10. Material Cost',
        fields: [
          { k: 'mg', l: 'Metal Weight (g)', v: '6.5' },
          { k: 'mp', l: 'Metal Cost per Gram', v: '64.0' },
          { k: 'loss', l: 'Workshop Loss (%)', v: '8.0' },
          { k: 'gem', l: 'Gemstones Cost', v: '450' },
          { k: 'find', l: 'Findings / Setting Cost', v: '35' },
          { k: 'hrs', l: 'Bench Labor Hours', v: '3.5' },
          { k: 'rate', l: 'Labor Rate / Hour', v: '75' },
          { k: 'ovh', l: 'Overhead / Assay / Box', v: '40' },
          { k: 'cur', l: 'Currency', type: 'select', opts: CURRENCY_OPTS, v: 'USD' },
        ],
        run: f => PM.calcMaterialCost(num(f.mg), num(f.mp), num(f.loss), num(f.gem), num(f.find), num(f.hrs), num(f.rate), num(f.ovh), f.cur),
      },
      {
        id: 'mf_jewelry_pricing', name: '11. Markup vs Margin',
        fields: [
          { k: 'cost', l: 'Total Unit Cost', v: '500' },
          { k: 'ws', l: 'Wholesale Multiplier (≥1.0)', v: '2.0' },
          { k: 'ret', l: 'Retail Multiplier over WS (≥1.0)', v: '2.2' },
          { k: 'cur', l: 'Currency', type: 'select', opts: CURRENCY_OPTS, v: 'USD' },
        ],
        run: f => PM.calcJewelryPricing(num(f.cost), num(f.ws), num(f.ret), f.cur),
      },
    ],
  },

  plating_surface: {
    eyebrow: 'Plating & Surface Treatment Engineering · 6 Full-Parity Modes',
    title: 'Plating & Surface Treatment Calculators',
    subtitle: 'Coating thickness (µm / nm / mm / µin + US FTC tiers), theoretical deposited mass, surface area, plating material cost, current density (A/dm² & ASF), and Faraday deposition time.',
    calcs: [
      {
        id: 'pl_thickness_conv', name: '1. Coating Thickness',
        fields: [
          { k: 'v', l: 'Thickness Value', v: '2.5' },
          { k: 'u', l: 'Unit', type: 'select', opts: ['µm', 'nm', 'mm', 'µin'], v: 'µm' },
        ],
        run: f => PM.calcCoatingThickness(num(f.v), f.u),
      },
      {
        id: 'pl_metal_qty', name: '2. Plating Mass',
        helper: 'platingElementBasic',
        fields: [
          { k: 'a', l: 'Immersed Area (cm²)', v: '12.0' },
          { k: 't', l: 'Target Thickness (µm)', v: '0.5' },
          { k: 'rho', l: 'Plating Metal Density (g/cm³)', v: '12.41' },
        ],
        run: f => PM.calcPlatingQuantity(num(f.a), num(f.t), num(f.rho)),
      },
      {
        id: 'pl_surface_area', name: '3. Surface Area',
        fields: [
          { k: 'shape', l: 'Part Geometry', type: 'select', opts: ['Ring Band (ID, W, T)', 'Flat Sheet (L, W, T)', 'Wire / Chain (Ø, Length)', 'Sphere / Bead (Ø)'], v: 'Ring Band (ID, W, T)' },
          { k: 'a', l: 'Dim A (ID / L / Ø, mm)', v: '17.32' },
          { k: 'b', l: 'Dim B (W / Length, mm)', v: '4.0' },
          { k: 'c', l: 'Dim C (Thickness, mm)', v: '1.8' },
          { k: 'cf', l: 'Complexity Factor (0.5–3.0)', v: '1.15' },
        ],
        run: f => PM.calcSurfaceArea(f.shape, num(f.a), num(f.b) ?? 0, num(f.c) ?? 0, num(f.cf)),
      },
      {
        id: 'pl_material_cost', name: '4. Plating Cost',
        helper: 'platingElementBasic',
        fields: [
          { k: 'a', l: 'Immersed Area (cm²)', v: '12.0' },
          { k: 't', l: 'Thickness (µm)', v: '0.5' },
          { k: 'rho', l: 'Metal Density (g/cm³)', v: '12.41' },
          { k: 'p', l: 'Plating Metal Price / g', v: '160.0' },
          { k: 'drag', l: 'Drag-Out / Rack Allowance (%)', v: '20' },
          { k: 'cur', l: 'Currency', type: 'select', opts: CURRENCY_OPTS, v: 'USD' },
        ],
        run: f => PM.calcPlatingMaterialCost(num(f.a), num(f.t), num(f.rho), num(f.p), num(f.drag), f.cur),
      },
      {
        id: 'pl_current_density', name: '5. Current Density',
        fields: [
          { k: 'a', l: 'Immersed Area (cm²)', v: '15.0' },
          { k: 'v', l: 'Current (A) or Density (A/dm²)', v: '0.30' },
          { k: 'm', l: 'Solve For', type: 'select', opts: ['Density (A/dm²)', 'Rectifier Current (A)'], v: 'Density (A/dm²)' },
        ],
        run: f => PM.calcCurrentDensity(num(f.a), num(f.v), f.m === 'Density (A/dm²)'),
      },
      {
        id: 'pl_deposition_time', name: '6. Faraday Time',
        helper: 'platingElementFull',
        fields: [
          { k: 'a', l: 'Immersed Area (cm²)', v: '12.0' },
          { k: 't', l: 'Target Thickness (µm)', v: '0.5' },
          { k: 'rho', l: 'Metal Density (g/cm³)', v: '12.41' },
          { k: 'mm', l: 'Molar Mass (g/mol)', v: '102.91' },
          { k: 'n', l: 'Ionic Valence (1–6)', v: '3' },
          { k: 'i', l: 'DC Current (A)', v: '0.30' },
          { k: 'eff', l: 'Cathode Efficiency (%)', v: '80' },
        ],
        run: f => PM.calcDepositionTime(num(f.a), num(f.t), num(f.rho), num(f.mm), intVal(f.n), num(f.i), num(f.eff)),
      },
    ],
  },
};

function mountCalculatorGroup(groupKey, container, ctx) {
  const group = GROUPS[groupKey];
  let activeIdx = 0;
  let valuesByCalc = Object.fromEntries(
    group.calcs.map(c => [c.id, Object.fromEntries(c.fields.map(f => [f.k, f.v]))])
  );
  let history = loadHist();

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">${esc(group.eyebrow)}</p>
        <h1>${esc(group.title)}</h1>
        <p class="muted">${esc(group.subtitle)}</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="chip-row" id="pm-tabs" role="tablist" aria-label="Calculator modes">
        ${group.calcs.map((c, i) => `<button type="button" class="chip" data-ci="${i}" aria-pressed="${i === 0}">${esc(c.name)}</button>`).join('')}
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div id="pm-helper-bar"></div>
        <div id="pm-form" class="form-grid"></div>
        <div class="actions" style="margin-top:.9rem">
          <button type="button" class="btn primary" id="pm-copy">Copy Result</button>
          <button type="button" class="btn" id="pm-save">Save to History</button>
          <button type="button" class="btn" id="pm-reset">Reset Mode</button>
        </div>
      </div>

      <div>
        <div class="card" id="pm-output"></div>
        <div class="card">
          <div class="actions" style="justify-content:space-between;margin-bottom:.35rem">
            <h3 style="margin:0">Saved Jeweler Calculations (${history.length})</h3>
            <button type="button" class="btn-sm" id="pm-clear-hist">Clear</button>
          </div>
          <div id="pm-history" class="history-list"></div>
        </div>
      </div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastRes = null;

  function renderHelper(calc) {
    const host = $('pm-helper-bar');
    if (!calc.helper) { host.innerHTML = ''; return; }
    const parts = [];
    if (calc.helper === 'alloyDensityFineness' || calc.helper === 'alloyDensityOnly' || calc.helper === 'ringAndAlloy') {
      parts.push(`
        <div class="field">
          <label for="pm-alloy-preset">Quick Alloy Preset (${ALLOYS.length} Alloys)</label>
          <select id="pm-alloy-preset">
            <option value="">— Select alloy to fill density / fineness —</option>
            ${ALLOYS.map(a => `<option value="${esc(a.id)}">${esc(a.name)} (${a.fineness}‰ · ρ ${a.density})</option>`).join('')}
          </select>
        </div>
      `);
    }
    if (calc.helper === 'ringOnly' || calc.helper === 'ringAndAlloy') {
      parts.push(`
        <div class="field">
          <label for="pm-ring-preset">Quick Ring Size Preset (US / UK / EU / JP)</label>
          <select id="pm-ring-preset">
            <option value="">— Select ring size to fill ID (mm) —</option>
            ${RING_SIZES.map((r, i) => `<option value="${i}">US ${esc(r.us)} · UK ${esc(r.uk)} · EU ${esc(r.eu)} · JP ${esc(r.jp)} (${r.diameterMm} mm)</option>`).join('')}
          </select>
        </div>
      `);
    }
    if (calc.helper === 'platingElementBasic' || calc.helper === 'platingElementFull') {
      parts.push(`
        <div class="field">
          <label for="pm-plate-preset">Quick Plating Element (${PLATING_ELS.length} Elements)</label>
          <select id="pm-plate-preset">
            <option value="">— Select plating metal —</option>
            ${PLATING_ELS.map(p => `<option value="${esc(p.symbol)}">${esc(p.name)} (${esc(p.symbol)} · ρ ${p.density} · M=${p.molarMass} · n=${p.valence})</option>`).join('')}
          </select>
        </div>
      `);
    }
    host.innerHTML = `<div class="form-grid" style="margin-bottom:.85rem">${parts.join('')}</div>`;

    const aSel = $('pm-alloy-preset');
    if (aSel) {
      aSel.onchange = e => {
        const al = ALLOYS.find(x => x.id === e.target.value);
        if (!al) return;
        const vals = valuesByCalc[calc.id];
        if ('f' in vals) vals.f = String(al.fineness);
        if ('rho' in vals) vals.rho = String(al.density);
        renderForm();
        renderResult();
        ctx.showToast(`Applied ${al.name}`);
      };
    }
    const rSel = $('pm-ring-preset');
    if (rSel) {
      rSel.onchange = e => {
        const rs = RING_SIZES[Number(e.target.value)];
        if (!rs) return;
        valuesByCalc[calc.id].id = String(rs.diameterMm);
        renderForm();
        renderResult();
        ctx.showToast(`Applied US ${rs.us} (${rs.diameterMm} mm ID)`);
      };
    }
    const pSel = $('pm-plate-preset');
    if (pSel) {
      pSel.onchange = e => {
        const pe = PLATING_ELS.find(x => x.symbol === e.target.value);
        if (!pe) return;
        const vals = valuesByCalc[calc.id];
        if ('rho' in vals) vals.rho = String(pe.density);
        if ('t' in vals) vals.t = String(pe.defaultThicknessUm);
        if ('mm' in vals) vals.mm = String(pe.molarMass);
        if ('n' in vals) vals.n = String(pe.valence);
        if ('eff' in vals) vals.eff = String(pe.defaultEffPct);
        renderForm();
        renderResult();
        ctx.showToast(`Applied ${pe.name} (${pe.symbol})`);
      };
    }
  }

  function renderForm() {
    const calc = group.calcs[activeIdx];
    const vals = valuesByCalc[calc.id];
    $('pm-form').innerHTML = calc.fields.map(f => {
      if (f.type === 'select') {
        return `<div class="field"><label for="pm-f-${f.k}">${esc(f.l)}</label>
          <select id="pm-f-${f.k}" data-k="${f.k}">${f.opts.map(o => `<option value="${esc(o)}"${vals[f.k] === o ? ' selected' : ''}>${esc(o)}</option>`).join('')}</select>
        </div>`;
      }
      return `<div class="field"><label for="pm-f-${f.k}">${esc(f.l)}</label>
        <input id="pm-f-${f.k}" data-k="${f.k}" type="text" inputmode="decimal" autocomplete="off" value="${esc(vals[f.k])}">
      </div>`;
    }).join('');

    $('pm-form').querySelectorAll('input,select').forEach(el => {
      const evt = el.tagName === 'SELECT' ? 'change' : 'input';
      el.addEventListener(evt, e => {
        valuesByCalc[calc.id][e.target.dataset.k] = e.target.value;
        renderResult();
      });
    });
  }

  function renderResult() {
    const calc = group.calcs[activeIdx];
    const vals = valuesByCalc[calc.id];
    const res = calc.run(vals);
    lastRes = res;
    const out = $('pm-output');

    if (!res) {
      out.innerHTML = `<div class="notice-banner err">Check input values for <strong>${esc(calc.name)}</strong> — all physical measurements, densities, and purity bounds must be valid.</div>`;
      return;
    }

    out.innerHTML = `
      <div class="metric-hero">
        <div class="eyebrow">${esc(res.classification)}</div>
        <div class="metric-value mono">${esc(res.primaryHeadline)}</div>
        <div class="metric-sub">${esc(res.title)}</div>
      </div>
      ${renderDiagramSvg(res)}
      <div class="kv-list">
        ${res.metrics.map(([k, v]) => `<div class="kv-row"><span class="kv-label">${esc(k)}</span><span class="kv-val mono">${esc(v)}</span></div>`).join('')}
      </div>
      <div class="source-box">
        <div><strong>Formula:</strong> <code>${esc(res.formulaUsed)}</code></div>
        ${res.assumptions.length ? `<div class="muted" style="margin-top:.3rem"><strong>Assumptions:</strong> ${esc(res.assumptions.join(' '))}</div>` : ''}
        ${res.limitations.length ? `<div class="muted" style="margin-top:.3rem"><strong>Limitations:</strong> ${esc(res.limitations.join(' '))}</div>` : ''}
        <div class="muted" style="margin-top:.3rem"><strong>Reference:</strong> ${esc(res.sourceRef)}</div>
      </div>
    `;
  }

  function renderHistory() {
    const host = $('pm-history');
    const hdr = container.querySelector('#pm-clear-hist')?.previousElementSibling;
    if (hdr) hdr.textContent = `Saved Jeweler Calculations (${history.length})`;
    if (!history.length) {
      host.innerHTML = `<p class="muted" style="font-size:.84rem;margin:0">No saved calculations yet.</p>`;
      return;
    }
    host.innerHTML = history.map(h => `
      <div class="history-item">
        <div style="min-width:0;flex:1">
          <strong>${esc(h.title)}</strong>
          <div class="mono" style="font-size:.82rem;color:var(--accent)">${esc(h.headline)}</div>
        </div>
        <div class="actions">
          <button type="button" class="btn-sm" data-hcopy="${esc(h.id)}">Copy</button>
          <button type="button" class="btn-sm" data-hdel="${esc(h.id)}" aria-label="Delete">✕</button>
        </div>
      </div>
    `).join('');

    host.querySelectorAll('[data-hcopy]').forEach(btn => {
      btn.onclick = () => {
        const it = history.find(x => x.id === btn.dataset.hcopy);
        if (it) ctx.copyText(it.summary, 'Saved calculation copied');
      };
    });
    host.querySelectorAll('[data-hdel]').forEach(btn => {
      btn.onclick = () => {
        history = history.filter(x => x.id !== btn.dataset.hdel);
        saveHist(history);
        renderHistory();
      };
    });
  }

  function selectTab(idx) {
    activeIdx = idx;
    container.querySelectorAll('[data-ci]').forEach(b => b.setAttribute('aria-pressed', String(Number(b.dataset.ci) === idx)));
    renderHelper(group.calcs[idx]);
    renderForm();
    renderResult();
  }

  container.querySelectorAll('[data-ci]').forEach(btn => {
    btn.onclick = () => selectTab(Number(btn.dataset.ci));
  });
  $('pm-copy').onclick = () => {
    if (!lastRes) { ctx.showToast('Complete a valid calculation first'); return; }
    ctx.copyText(PM.toCopyText(lastRes), 'Calculation copied to clipboard');
  };
  $('pm-save').onclick = () => {
    if (!lastRes) { ctx.showToast('Complete a valid calculation first'); return; }
    const item = {
      id: `${lastRes.calcId}_${Date.now()}`,
      calcId: lastRes.calcId,
      title: lastRes.title,
      headline: lastRes.primaryHeadline,
      summary: PM.toCopyText(lastRes),
    };
    history = [item, ...history].slice(0, 30);
    saveHist(history);
    renderHistory();
    ctx.showToast('Saved to local history');
  };
  $('pm-reset').onclick = () => {
    const calc = group.calcs[activeIdx];
    valuesByCalc[calc.id] = Object.fromEntries(calc.fields.map(f => [f.k, f.v]));
    renderForm();
    renderResult();
    ctx.showToast('Mode reset to defaults');
  };
  $('pm-clear-hist').onclick = () => {
    history = [];
    saveHist([]);
    renderHistory();
    ctx.showToast('History cleared');
  };

  selectTab(0);
  renderHistory();
}

// ── 8. PRECIOUS METALS METALLURGY & PURITY REFERENCE (ref.precious_metals) ──
export function mountPreciousMetalsRef(container, ctx) {
  const ds = PM.PRECIOUS_METALS_DATASET;
  const families = ['All', ...new Set(ds.alloys.map(a => a.family))];
  let state = { tab: 'alloys', family: 'All', query: '' };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Precious Metals Reference · ISO 9202 · CIBJO · ASTM B258 · ISO 8653</p>
        <h1>Precious Metals Metallurgy &amp; Purity Reference</h1>
        <p class="muted">Complete offline reference for ${ds.alloys.length} precious metal alloys, ${ds.finenessSystems.length} fineness systems, ${ds.purityStamps.length} purity stamps, ${ds.testingMethods.length} assay methods, ${ds.platingElements.length} plating elements, ${ds.wireGauges.length} wire gauges, and ${ds.ringSizes.length} international ring sizes.</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="chip-row" id="pmr-tabs" role="tablist">
        <button type="button" class="chip" data-tab="alloys" aria-pressed="true">Alloys (${ds.alloys.length})</button>
        <button type="button" class="chip" data-tab="stamps" aria-pressed="false">Fineness &amp; Stamps (${ds.purityStamps.length})</button>
        <button type="button" class="chip" data-tab="testing" aria-pressed="false">Assay &amp; Testing (${ds.testingMethods.length})</button>
        <button type="button" class="chip" data-tab="plating" aria-pressed="false">Plating Elements (${ds.platingElements.length})</button>
        <button type="button" class="chip" data-tab="gauges" aria-pressed="false">Wire Gauges (${ds.wireGauges.length})</button>
        <button type="button" class="chip" data-tab="rings" aria-pressed="false">Ring Sizes (${ds.ringSizes.length})</button>
      </div>
    </div>

    <div id="pmr-body"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function render() {
    container.querySelectorAll('[data-tab]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.tab === state.tab)));
    const body = $('pmr-body');

    if (state.tab === 'alloys') {
      const list = PM.filterAlloys(state.query, state.family);
      body.innerHTML = `
        <div class="card" style="margin-bottom:1rem">
          <div class="hub-controls">
            <div class="chip-row">
              ${families.map(f => `<button type="button" class="chip" data-fam="${esc(f)}" aria-pressed="${state.family === f}">${esc(f)}</button>`).join('')}
            </div>
            <input type="search" id="pmr-q" placeholder="Filter alloys (e.g. 18K, platinum, rose, 925)…" value="${esc(state.query)}" style="max-width:300px">
          </div>
        </div>
        <div class="hub-grid">
          ${list.map(a => `
            <div class="card" style="margin:0">
              <div class="actions" style="justify-content:space-between;margin-bottom:.35rem">
                <strong>${esc(a.name)}</strong>
                <span class="tag accent mono">${a.fineness}‰ · ρ ${a.density}</span>
              </div>
              <div class="kv-list" style="margin:.4rem 0">
                <div class="kv-row"><span class="kv-label">Composition</span><span class="kv-val" style="font-weight:500">${esc(a.composition)}</span></div>
                <div class="kv-row"><span class="kv-label">Melting Range</span><span class="kv-val mono">${esc(a.meltingRangeC)}</span></div>
                <div class="kv-row"><span class="kv-label">Hardness</span><span class="kv-val mono">${esc(a.hardnessHv)}</span></div>
              </div>
              <p class="muted" style="font-size:.8rem;margin:.3rem 0 0">${esc(a.properties)}</p>
              <p class="muted" style="font-size:.76rem;margin:.25rem 0 0"><strong>Testing:</strong> ${esc(a.testing)}</p>
            </div>
          `).join('')}
        </div>
      `;
      body.querySelectorAll('[data-fam]').forEach(b => { b.onclick = () => { state.family = b.dataset.fam; render(); }; });
      const qEl = $('pmr-q');
      if (qEl) {
        qEl.addEventListener('input', e => {
          state.query = e.target.value;
          const pos = e.target.selectionStart;
          render();
          const n = $('pmr-q');
          if (n) { n.focus(); n.setSelectionRange(pos, pos); }
        });
      }
      return;
    }

    if (state.tab === 'stamps') {
      body.innerHTML = `
        <div class="grid-2">
          <div class="card">
            <h3 style="margin-top:0">Global Fineness Systems</h3>
            <div class="history-list">
              ${ds.finenessSystems.map(s => `<div class="panel"><strong>${esc(s.system)}</strong> <span class="tag">${esc(s.base)}</span><div class="muted" style="font-size:.82rem;margin-top:.25rem">${esc(s.examples)}</div><div class="muted" style="font-size:.78rem;margin-top:.2rem">${esc(s.notes)}</div></div>`).join('')}
            </div>
          </div>
          <div class="card">
            <h3 style="margin-top:0">Common Purity Stamps &amp; Hallmarks</h3>
            <div class="table-wrap">
              <table>
                <thead><tr><th>Stamp</th><th>Metal</th><th>Nominal</th><th>Notes</th></tr></thead>
                <tbody>${ds.purityStamps.map(s => `<tr><td class="mono"><strong>${esc(s.stamp)}</strong></td><td>${esc(s.metal)}</td><td class="mono">${esc(s.nominal)}</td><td style="white-space:normal;min-width:180px">${esc(s.note)}</td></tr>`).join('')}</tbody>
              </table>
            </div>
          </div>
        </div>
      `;
      return;
    }

    if (state.tab === 'testing') {
      body.innerHTML = `<div class="grid-2">${ds.testingMethods.map(m => `
        <div class="card" style="margin:0">
          <div class="actions" style="justify-content:space-between"><strong>${esc(m.name)}</strong><span class="tag accent">${esc(m.type)}</span></div>
          <p style="font-size:.86rem;margin:.5rem 0 .35rem"><strong>Strengths:</strong> ${esc(m.strengths)}</p>
          <p class="muted" style="font-size:.84rem;margin:0"><strong>Limitations:</strong> ${esc(m.limitations)}</p>
        </div>
      `).join('')}</div>`;
      return;
    }

    if (state.tab === 'plating') {
      body.innerHTML = `
        <div class="card">
          <div class="table-wrap">
            <table>
              <thead><tr><th>Element</th><th>Molar Mass</th><th>Valence (n)</th><th>Density (g/cm³)</th><th>Typ. µm</th><th>Eff. %</th><th>Notes</th></tr></thead>
              <tbody>${ds.platingElements.map(p => `<tr><td><strong>${esc(p.name)} (${esc(p.symbol)})</strong></td><td class="mono">${p.molarMass}</td><td class="mono">${p.valence}</td><td class="mono">${p.density}</td><td class="mono">${p.defaultThicknessUm}</td><td class="mono">${p.defaultEffPct}%</td><td style="white-space:normal;min-width:200px">${esc(p.notes)}</td></tr>`).join('')}</tbody>
            </table>
          </div>
        </div>
      `;
      return;
    }

    if (state.tab === 'gauges') {
      body.innerHTML = `
        <div class="card">
          <div class="actions" style="justify-content:space-between;margin-bottom:.6rem">
            <h3 style="margin:0">ASTM B258 (AWG / B&amp;S) &amp; BSI (SWG) Wire Gauge Table</h3>
            <button type="button" class="btn-sm" id="pmr-copy-gauges">Copy Table</button>
          </div>
          <div class="table-wrap">
            <table>
              <thead><tr><th>Gauge</th><th>AWG / B&amp;S (mm)</th><th>SWG (mm)</th><th>AWG (in)</th></tr></thead>
              <tbody>${ds.wireGauges.map(g => `<tr><td class="mono"><strong>${g.gauge}</strong></td><td class="mono">${g.awgMm.toFixed(3)}</td><td class="mono">${g.swgMm.toFixed(3)}</td><td class="mono">${(g.awgMm / 25.4).toFixed(4)}</td></tr>`).join('')}</tbody>
            </table>
          </div>
        </div>
      `;
      $('pmr-copy-gauges').onclick = () => {
        ctx.copyText(ds.wireGauges.map(g => `${g.gauge}G: AWG ${g.awgMm.toFixed(3)} mm | SWG ${g.swgMm.toFixed(3)} mm`).join('\n'), 'Wire gauge table copied');
      };
      return;
    }

    if (state.tab === 'rings') {
      body.innerHTML = `
        <div class="card">
          <div class="actions" style="justify-content:space-between;margin-bottom:.6rem">
            <h3 style="margin:0">International Ring Size Reference (ISO 8653)</h3>
            <button type="button" class="btn-sm" id="pmr-copy-rings">Copy Chart</button>
          </div>
          <div class="table-wrap">
            <table>
              <thead><tr><th>US / Canada</th><th>UK / AU</th><th>EU (ISO)</th><th>Japan</th><th>Inner Ø (mm)</th><th>Inner Circ. (mm)</th></tr></thead>
              <tbody>${ds.ringSizes.map(r => `<tr><td class="mono"><strong>${esc(r.us)}</strong></td><td class="mono">${esc(r.uk)}</td><td class="mono">${esc(r.eu)}</td><td class="mono">${esc(r.jp)}</td><td class="mono">${r.diameterMm.toFixed(2)}</td><td class="mono">${r.circumferenceMm.toFixed(2)}</td></tr>`).join('')}</tbody>
            </table>
          </div>
        </div>
      `;
      $('pmr-copy-rings').onclick = () => {
        ctx.copyText(ds.ringSizes.map(r => `US ${r.us} | UK ${r.uk} | EU ${r.eu} | JP ${r.jp} | ID ${r.diameterMm} mm | Circ ${r.circumferenceMm} mm`).join('\n'), 'Ring size chart copied');
      };
    }
  }

  container.querySelectorAll('[data-tab]').forEach(btn => {
    btn.onclick = () => { state.tab = btn.dataset.tab; render(); };
  });
  render();
}

export const mountPreciousMetals = (el, ctx) => mountCalculatorGroup('precious_metals', el, ctx);
export const mountBraceletsBangles = (el, ctx) => mountCalculatorGroup('bracelets_bangles', el, ctx);
export const mountNecklacesChains = (el, ctx) => mountCalculatorGroup('necklaces_chains', el, ctx);
export const mountEarrings = (el, ctx) => mountCalculatorGroup('earrings', el, ctx);
export const mountRingsSettings = (el, ctx) => mountCalculatorGroup('rings_settings', el, ctx);
export const mountManufacturingBench = (el, ctx) => mountCalculatorGroup('manufacturing_bench', el, ctx);
export const mountPlatingSurface = (el, ctx) => mountCalculatorGroup('plating_surface', el, ctx);
