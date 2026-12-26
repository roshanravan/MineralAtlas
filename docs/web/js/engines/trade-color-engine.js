/**
 * MineralAtlas Web — Gemstone Trade Color Terminology Atlas Engine
 * Exact read-only port of `TradeColorEngine.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Scientific Guardrails:
 * - Strictly ZERO automatic RGB/HSV/HSL assignment of trade color terms.
 * - Strictly ZERO inference of geographic origin from color description alone.
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { TRADE_COLOR_DATASET } from './wave5-data.js';

export { TRADE_COLOR_DATASET };

export const SCIENTIFIC_GUARDRAIL_NOTICE =
  'Trade color terms are never assigned from RGB, HSV, HSL, or screen colors, and a color description never proves geographic origin. Evaluate color, treatments, and origin independently.';

export function normalize(raw) {
  return String(raw ?? '')
    .trim()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9./+\-\s]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

export function filterTerms(
  { query = '', speciesFilter = 'All', favoritesOnly = false, favoriteIds = new Set() } = {},
  dataset = TRADE_COLOR_DATASET,
) {
  const normQ = normalize(query);
  const tokens = normQ ? normQ.split(' ').filter(Boolean) : [];
  const favSet = favoriteIds instanceof Set ? favoriteIds : new Set(favoriteIds || []);
  const spLow = String(speciesFilter || 'All').toLowerCase();

  return dataset.terms.filter(t => {
    if (favoritesOnly && !favSet.has(t.id)) return false;
    if (spLow !== 'all' && !String(t.gemstoneSpecies || '').toLowerCase().includes(spLow)) return false;
    if (!tokens.length) return true;
    const hay = normalize(
      `${t.term} ${t.gemstoneSpecies} ${t.standardizationStatus} ${t.commercialUsage} ${t.scientificDescription} ${t.historicalUsage} ${t.geographicAssociations} ${t.treatmentConsiderations}`
    );
    return tokens.every(tok => hay.includes(tok));
  });
}

export function formatTradeTermCopyText(t) {
  if (!t) return '';
  const labs = Object.entries(t.labCriteria || {}).map(([k, v]) => `  • ${k}: ${v}`);
  return [
    `MineralAtlas Trade Color Term — ${t.term} (${t.gemstoneSpecies})`,
    `Status: ${t.standardizationStatus}`,
    `Scientific Description: ${t.scientificDescription}`,
    `Commercial Usage: ${t.commercialUsage}`,
    `Geographic Associations: ${t.geographicAssociations}`,
    `Origin Limitations: ${t.originLimitations}`,
    `Treatments: ${t.treatmentConsiderations}`,
    ...(labs.length ? ['Laboratory Criteria:', ...labs] : []),
    `Guardrail: ${SCIENTIFIC_GUARDRAIL_NOTICE}`,
  ].join('\n');
}
