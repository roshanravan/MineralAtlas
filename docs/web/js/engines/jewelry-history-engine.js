/**
 * MineralAtlas Web — Jewelry History Atlas, Historical Cut Evolution & Houses Engine
 * Exact read-only port of `JewelryHistoryEngine.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { JEWELRY_HISTORY_DATASET } from './wave6-data.js';

export { JEWELRY_HISTORY_DATASET };

export const HISTORY_TAXONOMIES = [
  { key: 'all', label: 'All' },
  { key: 'political_era', label: 'Political Eras' },
  { key: 'artistic_movement', label: 'Artistic Movements' },
  { key: 'revival_style', label: 'Revival Styles' },
  { key: 'global_tradition', label: 'Global Traditions' },
];

export const QUICK_MATERIAL_CHIPS = [
  'Platinum', 'Gold', 'Silver', 'Enamel', 'Pearl', 'Old Mine', 'Old European', 'Rose Cut', 'Emerald', 'Turquoise', 'Jade',
];

export const COMPARISON_PRESETS = [
  { label: 'Georgian vs. Victorian Romantic', leftId: 'georgian', rightId: 'early_romantic' },
  { label: 'Belle Époque / Edwardian vs. Art Deco', leftId: 'belle_poque_edwardian', rightId: 'art_deco' },
  { label: 'Archaeological Revival vs. Etruscans', leftId: 'archaeological_revival', rightId: 'etruscans' },
  { label: 'Persia / Iran vs. South Asia (Mughal)', leftId: 'persia_iran', rightId: 'south_asia' },
  { label: 'Art Nouveau vs. Arts & Crafts', leftId: 'art_nouveau', rightId: 'arts_crafts' },
];

export function taxonomyLabel(key) {
  return HISTORY_TAXONOMIES.find(t => t.key === String(key || '').toLowerCase())?.label || 'Political Eras';
}

export function filterPeriods(
  {
    query = '',
    taxonomy = 'all',
    mourningOnly = false,
    favoritesOnly = false,
    materialOrCutChip = '',
    yearMin = null,
    yearMax = null,
  } = {},
  favoriteIds = new Set(),
  dataset = JEWELRY_HISTORY_DATASET,
) {
  const q = String(query ?? '').trim().toLowerCase();
  const chip = String(materialOrCutChip ?? '').trim().toLowerCase();
  const favSet = favoriteIds instanceof Set ? favoriteIds : new Set(favoriteIds || []);

  return dataset.periods.filter(p => {
    if (taxonomy !== 'all' && String(p.taxonomyType || '').toLowerCase() !== taxonomy) return false;
    if (mourningOnly && !p.isMourningRelevant) return false;
    if (favoritesOnly && !favSet.has(p.id)) return false;
    if (yearMin !== null && p.endYear != null && p.endYear < yearMin) return false;
    if (yearMax !== null && p.startYear != null && p.startYear > yearMax) return false;

    const hay = [
      p.name, p.sectionGroup, p.regionGroup, p.dateDisplay, p.summary,
      ...(p.metalsAndAlloys || []),
      ...(p.gemstones || []),
      ...(p.diamondCuts || []),
      ...(p.settings || []),
      ...(p.manufacturingTechniques || []),
      ...(p.enamelingTechniques || []),
      ...(p.motifs || []),
      ...(p.jewelryForms || []),
      p.hallmarkingNotes,
    ].join(' ').toLowerCase();

    if (chip && !hay.includes(chip)) return false;
    if (q) {
      const tokens = q.split(/\s+/).filter(Boolean);
      const decadeM = q.match(/\b(\d{4})s?\b/);
      const decadeYear = decadeM ? Number(decadeM[1]) : null;
      const matchesDecade = decadeYear !== null && p.startYear != null && p.endYear != null && decadeYear >= p.startYear && decadeYear <= p.endYear;
      if (!matchesDecade && !tokens.every(t => hay.includes(t))) return false;
    }
    return true;
  });
}

export function comparePeriods(left, right) {
  if (!left || !right) return [];
  const joinOr = (arr, fallback) => (arr && arr.length ? arr.join(', ') : fallback);
  return [
    { dimension: 'Date Range', leftValue: left.dateDisplay, rightValue: right.dateDisplay },
    { dimension: 'Classification', leftValue: taxonomyLabel(left.taxonomyType), rightValue: taxonomyLabel(right.taxonomyType) },
    { dimension: 'Geographic Context', leftValue: left.regionGroup, rightValue: right.regionGroup },
    { dimension: 'Metals & Alloys', leftValue: joinOr(left.metalsAndAlloys, 'See profile notes'), rightValue: joinOr(right.metalsAndAlloys, 'See profile notes') },
    { dimension: 'Signature Gemstones', leftValue: joinOr(left.gemstones, 'See profile notes'), rightValue: joinOr(right.gemstones, 'See profile notes') },
    { dimension: 'Diamond Cuts', leftValue: joinOr(left.diamondCuts, 'Minimal / not characteristic'), rightValue: joinOr(right.diamondCuts, 'Minimal / not characteristic') },
    { dimension: 'Settings', leftValue: joinOr(left.settings, 'See profile notes'), rightValue: joinOr(right.settings, 'See profile notes') },
    { dimension: 'Enameling', leftValue: joinOr(left.enamelingTechniques, 'Not a primary focus'), rightValue: joinOr(right.enamelingTechniques, 'Not a primary focus') },
    { dimension: 'Motifs', leftValue: joinOr(left.motifs, 'See profile notes'), rightValue: joinOr(right.motifs, 'See profile notes') },
    { dimension: 'Hallmarking', leftValue: left.hallmarkingNotes, rightValue: right.hallmarkingNotes },
    { dimension: 'Authentication Cues', leftValue: left.authenticationConsiderations, rightValue: right.authenticationConsiderations },
  ];
}

export function chronologicalTimeline(periods = JEWELRY_HISTORY_DATASET.periods) {
  return [...periods].sort((a, b) => ((a.startYear ?? 10000) - (b.startYear ?? 10000)) || a.name.localeCompare(b.name));
}

export function filterHouses(query = '', dataset = JEWELRY_HISTORY_DATASET) {
  const q = String(query ?? '').trim().toLowerCase();
  if (!q) return dataset.houses;
  return dataset.houses.filter(h =>
    `${h.name} ${h.country} ${h.activePeriod} ${h.signatureTechniques} ${(h.associatedPeriods || []).join(' ')}`.toLowerCase().includes(q)
  );
}
