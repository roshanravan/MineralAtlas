/**
 * MineralAtlas Web — Gemstone Origins, Provenance Audit & Optical Phenomena Engine
 * Exact read-only port of `OriginsPhenomenaEngine.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { ORIGINS_PHENOMENA_DATASET } from './wave5-data.js';

export { ORIGINS_PHENOMENA_DATASET };

export const ORIGIN_GUARDRAIL =
  'Geographic origin is a laboratory opinion combining microscopy, trace-element chemistry (LA-ICP-MS/EDXRF) & spectroscopy — color appearance NEVER proves geographic origin.';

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

export function filterDeposits(
  { query = '', gemFilter = 'All', geologyFilter = 'All' } = {},
  dataset = ORIGINS_PHENOMENA_DATASET,
) {
  const norm = normalize(query);
  const tokens = norm ? norm.split(' ').filter(Boolean) : [];
  const gemLow = String(gemFilter || 'All').toLowerCase();
  const geoLow = String(geologyFilter || 'All').toLowerCase();

  return dataset.deposits.filter(d => {
    if (gemLow !== 'all' && !(d.primaryGems || []).some(g => g.toLowerCase().includes(gemLow))) return false;
    if (geoLow !== 'all' && !String(d.geology || '').toLowerCase().includes(geoLow)) return false;
    if (!tokens.length) return true;
    const hay = normalize(`${d.name} ${d.country} ${(d.primaryGems || []).join(' ')} ${d.geology} ${d.inclusions} ${d.chemistry}`);
    return tokens.every(t => hay.includes(t));
  });
}

export function filterPhenomena(query = '', dataset = ORIGINS_PHENOMENA_DATASET) {
  const norm = normalize(query);
  if (!norm) return dataset.opticalPhenomena;
  const tokens = norm.split(' ').filter(Boolean);
  return dataset.opticalPhenomena.filter(ph => {
    const hay = normalize(`${ph.name} ${ph.mechanism} ${ph.structuralCause} ${(ph.classicGems || []).join(' ')} ${ph.caution}`);
    return tokens.every(t => hay.includes(t));
  });
}

export function buildProvenanceAuditSummary(subjectLabel, checkedIds, dataset = ORIGINS_PHENOMENA_DATASET) {
  const label = String(subjectLabel ?? '').trim() || 'Unnamed Gemstone / Jewelry Item';
  const set = new Set(checkedIds || []);
  const completed = dataset.provenanceChecklist.filter(it => set.has(it.id));
  const remaining = dataset.provenanceChecklist.filter(it => !set.has(it.id));
  const lines = [
    'MineralAtlas Provenance & Paperwork Audit (Power of Provenance Framework)',
    `Subject: ${label}`,
    `Verified Steps: ${completed.length} / ${dataset.provenanceChecklist.length}`,
  ];
  if (completed.length) {
    lines.push('', 'Completed Checks:', ...completed.map(c => `  [x] ${c.title}`));
  }
  if (remaining.length) {
    lines.push('', 'Pending / Open Verification Steps:', ...remaining.map(c => `  [ ] ${c.title}`));
  }
  lines.push('', `Note: ${ORIGIN_GUARDRAIL}`);
  return lines.join('\n');
}
