/**
 * MineralAtlas Web — Comprehensive Gemstone Encyclopedia & Multi-Gemstone Diagnostic Comparison Engine
 * Exact read-only port of `GemstoneEncyclopediaEngine.kt` + 91 verified profiles from
 * `app/src/main/assets/knowledge/gemstone_encyclopedia.json` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { GEMSTONE_ENCYCLOPEDIA_DATA } from './wave7-data.js';

function formatMohs(v) {
  return Math.abs(v - Math.trunc(v)) < 0.05 ? String(Math.trunc(v)) : v.toFixed(1);
}

export function normalizeText(raw) {
  return String(raw ?? '')
    .trim()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9./+\-\s]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

export function enrichGemstone(g) {
  const riDisplay = Math.abs(g.riMax - g.riMin) < 0.0005
    ? g.riMin.toFixed(3) + (g.riMin >= 1.81 ? ' (OTL)' : '')
    : `${g.riMin.toFixed(3)}–${g.riMax.toFixed(3)}${g.riMax >= 1.81 ? ' (OTL)' : ''}`;
  const sgDisplay = Math.abs(g.sgMax - g.sgMin) < 0.005
    ? g.sgMin.toFixed(2)
    : `${g.sgMin.toFixed(2)}–${g.sgMax.toFixed(2)}`;
  const mohsDisplay = Math.abs(g.mohsMax - g.mohsMin) < 0.05
    ? formatMohs(g.mohsMin)
    : `${formatMohs(g.mohsMin)}–${formatMohs(g.mohsMax)}`;
  const isUltrasonicForbidden = /^never/i.test(g.ultrasonic || '');
  const isSteamForbidden = /^never/i.test(g.steam || '');
  const w = String(g.wearability || '');
  const durabilityTier = /^excellent/i.test(w)
    ? 'Excellent'
    : /^very good/i.test(w)
      ? 'Very Good'
      : /^good/i.test(w)
        ? 'Good'
        : /^fair/i.test(w)
          ? 'Fair'
          : 'Delicate / Collector';

  return {
    ...g,
    riDisplay,
    sgDisplay,
    mohsDisplay,
    isUltrasonicForbidden,
    isSteamForbidden,
    durabilityTier,
  };
}

export const GEMSTONES = GEMSTONE_ENCYCLOPEDIA_DATA.gemstones.map(enrichGemstone);
export const GEMSTONES_BY_ID = Object.fromEntries(GEMSTONES.map(g => [g.id, g]));
export const ENCYCLOPEDIA_SOURCES = GEMSTONE_ENCYCLOPEDIA_DATA.sources || [];
export const ENCYCLOPEDIA_SOURCES_BY_ID = Object.fromEntries(ENCYCLOPEDIA_SOURCES.map(s => [s.id, s]));
export const GEMSTONE_COMPARISON_PRESETS = GEMSTONE_ENCYCLOPEDIA_DATA.comparisonPresets || [];
export const GEMSTONE_GROUPS = ['All', ...[...new Set(GEMSTONES.map(g => g.group).filter(Boolean))].sort()];
export const GEMSTONE_OPTIC_FILTERS = ['All', 'Isotropic (SR)', 'Doubly Refractive (DR)', 'Aggregate (AGG)'];
export const GEMSTONE_DURABILITY_FILTERS = ['All', 'Excellent', 'Very Good', 'Good', 'Fair', 'Delicate / Collector'];
export const CARE_SAFETY_MODES = [
  'All',
  'Daily Rings',
  'Ultrasonic Forbidden',
  'Cleavage Risk',
  'Chemical / Acid Sensitive',
  'Light / Heat Sensitive',
];

export function findGem(query) {
  const norm = normalizeText(query);
  if (!norm) return null;
  return GEMSTONES.find(g => normalizeText(g.id) === norm)
    || GEMSTONES.find(g => normalizeText(g.name) === norm)
    || GEMSTONES.find(g => normalizeText(g.name).startsWith(norm))
    || GEMSTONES.find(g => normalizeText(g.name).includes(norm))
    || null;
}

export function filterByCareSafety(list, mode) {
  switch (mode) {
    case 'Daily Rings':
      return list.filter(g => g.durabilityTier === 'Excellent' || g.durabilityTier === 'Very Good');
    case 'Ultrasonic Forbidden':
      return list.filter(g => g.isUltrasonicForbidden);
    case 'Cleavage Risk':
      return list.filter(g => /perfect/i.test(g.cleavage || '') || /cleavage/i.test(g.toughness || ''));
    case 'Chemical / Acid Sensitive':
      return list.filter(g => /(acid|solvent|dissolve)/i.test(g.thermalChemical || ''));
    case 'Light / Heat Sensitive':
      return list.filter(g => /(fade|heat|thermal shock)/i.test(g.thermalChemical || ''));
    default:
      return list;
  }
}

export function filterGemstones({
  query = '',
  groupFilter = 'All',
  colorFilter = 'All',
  opticFilter = 'All',
  durabilityFilter = 'All',
  careMode = 'All',
  minMohs = null,
  targetRi = null,
  riTolerance = 0.025,
  targetSg = null,
  sgTolerance = 0.12,
} = {}) {
  const normQ = normalizeText(query);
  const tokens = normQ ? normQ.split(' ').filter(Boolean) : [];
  const base = filterByCareSafety(GEMSTONES, careMode);

  return base.filter(g => {
    if (groupFilter !== 'All' && (g.group || '').toLowerCase() !== groupFilter.toLowerCase()) return false;
    if (colorFilter !== 'All' && !(g.colors || []).some(c => c.toLowerCase().includes(colorFilter.toLowerCase()))) return false;
    if (opticFilter !== 'All') {
      const oc = (g.opticCharacter || '').toLowerCase();
      if (opticFilter === 'Isotropic (SR)' && !oc.includes('sr')) return false;
      if (opticFilter === 'Doubly Refractive (DR)' && !oc.includes('dr')) return false;
      if (opticFilter === 'Aggregate (AGG)' && !oc.includes('agg')) return false;
    }
    if (durabilityFilter !== 'All' && g.durabilityTier.toLowerCase() !== durabilityFilter.toLowerCase()) return false;
    if (minMohs !== null && Number.isFinite(minMohs) && g.mohsMax < minMohs) return false;
    if (targetRi !== null && Number.isFinite(targetRi) && (targetRi < g.riMin - riTolerance || targetRi > g.riMax + riTolerance)) return false;
    if (targetSg !== null && Number.isFinite(targetSg) && (targetSg < g.sgMin - sgTolerance || targetSg > g.sgMax + sgTolerance)) return false;

    if (!tokens.length) return true;
    const haystack = normalizeText([
      g.name, g.species, g.group, g.formula, g.crystalSystem, g.opticCharacter,
      (g.colors || []).join(' '), g.chromophore, g.inclusions,
      (g.localities || []).join(' '), (g.treatments || []).join(' '),
      (g.lookalikes || []).join(' '), g.separationKeys, g.tradeTermLink,
    ].join(' '));
    return tokens.every(tok => haystack.includes(tok));
  });
}

export function analyzeComparison(gems) {
  if (!gems || gems.length < 2) {
    return {
      gems: gems || [],
      riSeparationNote: 'Select at least two gemstones to analyze diagnostic optical and physical separators.',
      sgSeparationNote: '',
      opticSeparationNote: '',
      durabilityNote: '',
      topDiagnosticActions: [],
    };
  }

  const actions = [];

  // 1. RI Overlap Analysis
  const riOverlaps = [];
  const otlGems = gems.filter(g => g.riMin >= 1.81);
  for (let i = 0; i < gems.length; i++) {
    for (let j = i + 1; j < gems.length; j++) {
      const a = gems[i];
      const b = gems[j];
      const overlaps = !(a.riMax + 0.005 < b.riMin || b.riMax + 0.005 < a.riMin);
      if (overlaps) riOverlaps.push(`${a.name} & ${b.name}`);
    }
  }
  let riSeparationNote;
  if (!riOverlaps.length && !otlGems.length) {
    actions.push('Refractometer (RI) cleanly separates every selected gemstone with non-overlapping RI intervals.');
    riSeparationNote = `Clean RI separation across all ${gems.length} stones (no overlapping intervals).`;
  } else if (otlGems.length) {
    const names = otlGems.map(g => g.name).join(', ');
    actions.push(`Standard refractometer (1.81 limit) will show OTL for ${names} — combine with SG, polariscope, and loupe doubling check.`);
    riSeparationNote = `Over-the-limit (OTL ≥ 1.81) present (${names}); ` + (riOverlaps.length ? `overlaps: ${riOverlaps.join(', ')}.` : 'in-range stones do not overlap.');
  } else {
    actions.push(`RI intervals overlap for ${riOverlaps.join(', ')} — confirm using optic character (SR vs. DR), birefringence, SG, and inclusions.`);
    riSeparationNote = `RI overlap detected between: ${riOverlaps.join(', ')}.`;
  }

  // 2. SG Overlap Analysis
  const sgOverlaps = [];
  for (let i = 0; i < gems.length; i++) {
    for (let j = i + 1; j < gems.length; j++) {
      const a = gems[i];
      const b = gems[j];
      const overlaps = !(a.sgMax + 0.05 < b.sgMin || b.sgMax + 0.05 < a.sgMin);
      if (overlaps) sgOverlaps.push(`${a.name} & ${b.name}`);
    }
  }
  let sgSeparationNote;
  if (!sgOverlaps.length) {
    actions.push(`Hydrostatic Specific Gravity cleanly separates all ${gems.length} stones (loose stones).`);
    sgSeparationNote = `Clean SG separation across all ${gems.length} stones (${gems.map(g => `${g.name}: ${g.sgDisplay}`).join(', ')}).`;
  } else {
    sgSeparationNote = `SG ranges overlap for ${sgOverlaps.join(', ')} — rely on optical/spectroscopic diagnostics.`;
  }

  // 3. Optic Character (SR vs. DR vs. AGG)
  const hasSr = gems.some(g => /sr/i.test(g.opticCharacter || ''));
  const hasDr = gems.some(g => /dr/i.test(g.opticCharacter || ''));
  const hasAgg = gems.some(g => /agg/i.test(g.opticCharacter || ''));
  let opticSeparationNote;
  if (hasSr && hasDr) {
    actions.push('Polariscope / dichroscope provides rapid separation between isotropic (SR) and doubly refractive (DR) candidates.');
    opticSeparationNote = 'Mixed SR (isotropic) and DR (anisotropic) stones — polariscope & dichroscope are high-value primary checks.';
  } else if (hasAgg && (hasSr || hasDr)) {
    opticSeparationNote = 'Includes aggregate (AGG) material alongside single-crystal species — polariscope shows uniform brightness (AGG) vs. 4× blink (DR) or dark (SR).';
  } else {
    const cls = (gems[0].opticCharacter || '').split(' ')[0];
    opticSeparationNote = `All selected stones share similar optical class (${cls}) — compare exact DR magnitude, optic sign, and spectrum.`;
  }

  // 4. Durability & Cleaning Contrast
  const ultraForbidden = gems.filter(g => g.isUltrasonicForbidden);
  const minMohs = Math.min(...gems.map(g => g.mohsMin));
  const maxMohs = Math.max(...gems.map(g => g.mohsMax));
  const mohsSpan = maxMohs - minMohs;
  let durabilityNote = `Mohs range spans ${minMohs} to ${maxMohs}`;
  if (mohsSpan >= 2.0) durabilityNote += ' (major wearability contrast)';
  if (ultraForbidden.length) {
    durabilityNote += `. Ultrasonic/steam FORBIDDEN for: ${ultraForbidden.map(g => g.name).join(', ')}.`;
  } else {
    durabilityNote += '. Verify fracture/filler absence before ultrasonic cleaning.';
  }

  return {
    gems,
    riSeparationNote,
    sgSeparationNote,
    opticSeparationNote,
    durabilityNote,
    topDiagnosticActions: actions,
  };
}
