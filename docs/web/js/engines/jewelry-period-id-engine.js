/**
 * MineralAtlas Web — Evidence-Based Jewelry Period Identification Assistant Engine
 * Exact read-only port of `JewelryPeriodIdEngine.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Scientific & Historical Guardrails:
 * - ZERO invented probability percentages or opaque scores.
 * - Explicitly separates Supporting, Conflicting, Missing Evidence, Overlaps,
 *   Revival Candidates, and Composite / Later Alteration indicators.
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { JEWELRY_HISTORY_DATASET } from './wave6-data.js';

export const COMPONENT_TAGS = [
  { id: 'Overall', label: 'Overall Piece' },
  { id: 'Mounting', label: 'Mounting / Chassis' },
  { id: 'Stones', label: 'Gemstones & Cuts' },
  { id: 'Findings', label: 'Clasps & Findings' },
  { id: 'Alterations', label: 'Repairs / Alterations' },
];

export const ALIGNMENT_TIERS = {
  Strong: { id: 'Strong', label: 'Strong historical alignment' },
  Consistent: { id: 'Consistent', label: 'Consistent / partial alignment' },
  RevivalOrComposite: { id: 'RevivalOrComposite', label: 'Possible revival or composite assembly' },
  Conflicting: { id: 'Conflicting', label: 'Conflicting chronological indicators' },
  Insufficient: { id: 'Insufficient', label: 'Insufficient observations' },
};

export const OBSERVATION_CATALOG = [
  {
    category: 'Metal',
    defaultComponent: 'Mounting',
    options: [
      'High-karat gold (18K–22K)', '15K Gold (UK 625, 1854–1932)', 'Rose gold (14K/18K)',
      'Silver-topped gold', 'Platinum', '18K White gold', 'Palladium',
      'Hammered silver', 'Whitby jet / Gutta-percha', 'Shakudō / Mokume-gane',
    ],
  },
  {
    category: 'Gemstone',
    defaultComponent: 'Stones',
    options: [
      'Diamond', 'Pearl', 'Emerald', 'Ruby', 'Sapphire', 'Turquoise',
      'Garnet', 'Onyx', 'Opal', 'Moonstone', 'Hairwork / Jet', 'Jadeite',
      'Citrine / Aquamarine', 'Synthetic ruby / sapphire',
    ],
  },
  {
    category: 'Diamond Cut',
    defaultComponent: 'Stones',
    options: [
      'Point / Table Cut', 'Rose Cut', 'Old Mine Cut', 'Old European Cut',
      'Transitional Cut', 'Emerald / Asscher / Baguette Step Cut', 'Modern Round Brilliant',
    ],
  },
  {
    category: 'Setting',
    defaultComponent: 'Mounting',
    options: [
      'Closed-back foiled bezel', 'Cut-down / pinched collet', 'Open-back claw / prong',
      'Millegrain / knife-edge platinum', 'Calibré channel setting', 'Invisible / Mystery Set',
      'Kundan foil setting', 'Hand-rubbed bezel',
    ],
  },
  {
    category: 'Manufacturing',
    defaultComponent: 'Mounting',
    options: [
      '100% Hand-forged & pierced', 'Granulation / Filigree', 'Die-struck / early stamping',
      'Oxy-acetylene platinum lace', 'Hand-hammered planished surface', 'Lost-wax investment casting',
      'Florentine textured gold',
    ],
  },
  {
    category: 'Enamel',
    defaultComponent: 'Overall',
    options: [
      'Cloisonné', 'Champlevé', 'Plique-à-jour', 'Guilloché',
      'Ronde-bosse', 'Black mourning enamel', 'Meenakari', 'Qajar painted enamel',
    ],
  },
  {
    category: 'Motif',
    defaultComponent: 'Overall',
    options: [
      'Scarab / Lotus / Egyptian', 'Serpent / Heart / Acrostic', 'Garland / Bow / Lace',
      'Geometric / Chevron / Skyscraper', 'Whiplash / Dragonfly / Flora', 'Mourning urn / Hairwork',
      'Celtic / Medieval arch', 'Boteh / Peacock / Dragon',
    ],
  },
  {
    category: 'Findings',
    defaultComponent: 'Findings',
    options: [
      'Simple C-clasp & extended pin', 'Tube hinge', 'Trombone clasp',
      'Modern roll-over safety catch', 'Omega / paddle clip-back', 'Box clasp with safety',
    ],
  },
  {
    category: 'Alterations',
    defaultComponent: 'Alterations',
    options: [
      'Lead / soft solder repair', 'Re-tipped prongs / rebuilt gallery', 'Converted brooch or pendant',
      'Replacement modern-cut stones', 'Modern laser weld seam',
    ],
  },
];

function extractKeywords(label) {
  const low = String(label ?? '').toLowerCase();
  if (low.includes('15k')) return ['15k', '15ct', '625'];
  if (low.includes('silver-topped')) return ['silver-topped'];
  if (low.includes('platinum')) return ['platinum'];
  if (low.includes('white gold')) return ['white gold'];
  if (low.includes('rose gold')) return ['rose gold'];
  if (low.includes('palladium')) return ['palladium'];
  if (low.includes('hammered silver')) return ['hammered silver', 'silver'];
  if (low.includes('whitby jet')) return ['jet', 'gutta-percha', 'vulcanite'];
  if (low.includes('shakud')) return ['shakud', 'mokume'];
  if (low.includes('high-karat')) return ['18k', '22k', 'high-karat', 'yellow gold'];
  if (low.includes('point / table')) return ['point cut', 'table cut'];
  if (low.includes('rose cut')) return ['rose cut'];
  if (low.includes('old mine')) return ['old mine'];
  if (low.includes('old european')) return ['old european'];
  if (low.includes('transitional')) return ['transitional'];
  if (low.includes('emerald / asscher')) return ['baguette', 'emerald cut', 'asscher', 'step', 'carré', 'french cut'];
  if (low.includes('modern round')) return ['modern round brilliant'];
  if (low.includes('closed-back')) return ['closed-back', 'foil'];
  if (low.includes('cut-down')) return ['cut-down', 'collet'];
  if (low.includes('open-back')) return ['open-back', 'claw', 'prong'];
  if (low.includes('millegrain')) return ['millegrain', 'knife-edge'];
  if (low.includes('calibr')) return ['calibré', 'channel'];
  if (low.includes('mystery set')) return ['mystery set', 'invisible'];
  if (low.includes('kundan')) return ['kundan'];
  if (low.includes('plique')) return ['plique-à-jour', 'plique'];
  if (low.includes('guilloch')) return ['guilloch'];
  if (low.includes('ronde-bosse')) return ['ronde-bosse'];
  if (low.includes('meenakari')) return ['meenakari'];
  if (low.includes('qajar')) return ['qajar'];
  if (low.includes('mourning enamel')) return ['mourning enamel', 'black enamel'];
  if (low.includes('scarab')) return ['scarab', 'egypt', 'lotus', 'sphinx'];
  if (low.includes('serpent')) return ['serpent', 'heart', 'acrostic', 'clasped hands'];
  if (low.includes('garland')) return ['garland', 'bow', 'lace', 'ribbon'];
  if (low.includes('geometric')) return ['geometric', 'chevron', 'skyscraper', 'ziggurat'];
  if (low.includes('whiplash')) return ['whiplash', 'dragonfly', 'iris', 'orchid', 'flora'];
  if (low.includes('mourning urn')) return ['mourning', 'hairwork', 'urn', 'weeping willow'];
  if (low.includes('celtic')) return ['celtic', 'pointed arch', 'quatrefoil', 'medieval'];
  if (low.includes('boteh')) return ['boteh', 'peacock', 'dragon', 'paisley'];
  if (low.includes('c-clasp')) return ['c-clasp', 'pin'];
  if (low.includes('trombone')) return ['trombone'];
  if (low.includes('florentine')) return ['florentine', 'textured'];
  if (low.includes('oxy-acetylene')) return ['oxy-acetylene', 'platinum lace', 'pierced platinum'];
  if (low.includes('granulation')) return ['granulation', 'filigree'];
  if (low.includes('hand-forged')) return ['hand-forged', 'hand-pierced'];
  return [low.split('(')[0].split('/')[0].trim()];
}

function componentLabel(compId) {
  return COMPONENT_TAGS.find(c => c.id === compId)?.label || compId;
}

export function detectAnachronisms(period, obs) {
  const endY = period.endYear;
  if (endY == null) return null;
  const low = String(obs.value ?? '').toLowerCase();
  const cLabel = componentLabel(obs.component);
  if (low.includes('platinum') && endY < 1890) {
    return `${obs.value} (${cLabel}) became practical for fine jewelry only in the late 1890s–1900s, post-dating ${period.name} (${period.dateDisplay}).`;
  }
  if (low.includes('white gold') && endY < 1912) {
    return `Commercial 18K White gold (${cLabel}) was introduced around 1912–1915, post-dating ${period.name}.`;
  }
  if (low.includes('modern round brilliant') && endY < 1930) {
    return `Modern Round Brilliant proportions (${cLabel}) developed post-1919/1930s — suggests either a later period, reproduction, or replacement stone.`;
  }
  if (low.includes('mystery set') && endY < 1933) {
    return `Mystery Set was patented in 1933 (Van Cleef & Arpels), post-dating ${period.name}.`;
  }
  if (low.includes('synthetic ruby') && endY < 1902) {
    return `Verneuil flame-fusion synthetic ruby/sapphire (${cLabel}) entered trade after 1902, post-dating ${period.name}.`;
  }
  if (low.includes('15k') && (period.startYear ?? 0) > 1935) {
    return `UK 15ct (625) gold standard was abolished in 1932, pre-dating ${period.name}.`;
  }
  if (low.includes('modern roll-over safety') && endY < 1910) {
    return `Modern roll-over safety catch (${cLabel}) post-dates ${period.name} (common later retrofit on antique brooches).`;
  }
  if (low.includes('laser weld') && endY < 1990) {
    return `Laser weld seam (${cLabel}) indicates modern repair/alteration rather than original ${period.name} fabrication.`;
  }
  if (low.includes('old european') && endY < 1875) {
    return `Lathe-bruted Old European Cut (${cLabel}) emerged c. 1880s, post-dating ${period.name}.`;
  }
  return null;
}

export function evaluatePeriodId(
  { observations = [], hallmarksNote = '', makersMarkObserved = false, provenanceNote = '' } = {},
  limit = 8,
  dataset = JEWELRY_HISTORY_DATASET,
) {
  const activeObs = observations.filter(o => o && String(o.value ?? '').trim());
  if (!activeObs.length && !String(hallmarksNote).trim()) return [];

  const alterationObs = activeObs.filter(o => o.component === 'Alterations' || o.category === 'Alterations');
  const nonAltObs = activeObs.filter(o => !(o.component === 'Alterations' || o.category === 'Alterations'));
  const distinctComponents = new Set(nonAltObs.map(o => o.component));

  const ranked = [];

  for (const period of dataset.periods) {
    const hay = [
      period.name, period.summary,
      ...(period.metalsAndAlloys || []),
      ...(period.gemstones || []),
      ...(period.diamondCuts || []),
      ...(period.settings || []),
      ...(period.manufacturingTechniques || []),
      ...(period.enamelingTechniques || []),
      ...(period.motifs || []),
      ...(period.jewelryForms || []),
      period.hallmarkingNotes, period.authenticationConsiderations,
    ].join(' ').toLowerCase();

    const supporting = [];
    const conflicting = [];

    for (const obs of nonAltObs) {
      const anach = detectAnachronisms(period, obs);
      if (anach) {
        conflicting.push(anach);
        continue;
      }
      const keys = extractKeywords(obs.value);
      if (keys.some(k => k.length >= 3 && hay.includes(k))) {
        supporting.push(`${obs.category}: ${obs.value} (${componentLabel(obs.component)})`);
      }
    }

    const hTrim = String(hallmarksNote ?? '').trim();
    if (hTrim) {
      const hq = hTrim.toLowerCase();
      const hn = String(period.hallmarkingNotes || '').toLowerCase();
      if (hn.includes(hq) || (hq.includes('625') && hn.includes('15ct')) || (hq.includes('dog') && hn.includes('dog')) || (hq.includes('eagle') && hn.includes('eagle'))) {
        supporting.push(`Hallmark note aligns with ${period.name} assay practices (${hTrim})`);
      }
    }

    if (!supporting.length && !conflicting.length) continue;

    const recordedCats = new Set(nonAltObs.map(o => o.category));
    const missingEvidence = [];
    if (!recordedCats.has('Metal')) missingEvidence.push('Metal / alloy composition not recorded');
    if (!recordedCats.has('Diamond Cut') && (period.diamondCuts || []).length) missingEvidence.push('Diamond / gemstone cutting style not examined');
    if (!recordedCats.has('Setting')) missingEvidence.push('Setting & gallery construction not recorded');
    if (!recordedCats.has('Findings')) missingEvidence.push('Clasps, hinges & pin findings not inspected');
    if (!hTrim && !makersMarkObserved) missingEvidence.push("Hallmarks & maker's marks not recorded");

    const potentialAlterations = alterationObs.map(a => `Observed alteration: ${a.value}`);
    if (conflicting.length && supporting.length) {
      potentialAlterations.push('Mixed era signals detected — inspect whether stones, clasps, or mountings originate from different historical periods (composite/married piece or conversion).');
    }
    if (distinctComponents.size >= 2 && conflicting.length) {
      potentialAlterations.push(`Component-level discrepancy across ${[...distinctComponents].map(componentLabel).join(', ')}.`);
    }

    const possibleRevivals = [...new Set([
      ...(period.revivalStyles || []),
      ...(period.taxonomyType === 'revival_style' ? ['This entry itself is a historical revival style — verify construction & marks against original ancient/medieval pieces.'] : []),
    ])];

    let alignmentTier;
    if (supporting.length >= 3 && !conflicting.length && !alterationObs.length) alignmentTier = ALIGNMENT_TIERS.Strong;
    else if (supporting.length && (conflicting.length || alterationObs.length || period.taxonomyType === 'revival_style')) alignmentTier = ALIGNMENT_TIERS.RevivalOrComposite;
    else if (supporting.length && !conflicting.length) alignmentTier = ALIGNMENT_TIERS.Consistent;
    else if (!supporting.length && conflicting.length) alignmentTier = ALIGNMENT_TIERS.Conflicting;
    else alignmentTier = ALIGNMENT_TIERS.Insufficient;

    const recommendedChecks = [];
    if (period.hallmarkingNotes) recommendedChecks.push(`Verify assay/hallmark expectations: ${period.hallmarkingNotes}`);
    if (period.authenticationConsiderations) recommendedChecks.push(`Bench check: ${period.authenticationConsiderations}`);
    if (period.reproductionsAndAlterations) recommendedChecks.push(`Reproduction watch: ${period.reproductionsAndAlterations}`);

    const sortRank = supporting.length * 20 - conflicting.length * 12 +
      (alignmentTier.id === 'Strong' ? 15 : 0) +
      (alignmentTier.id === 'RevivalOrComposite' && supporting.length >= 2 ? 8 : 0);

    ranked.push({
      sortRank,
      result: {
        period,
        alignmentTier,
        supporting,
        conflicting,
        missingEvidence,
        overlaps: period.overlappingPeriods || [],
        possibleRevivals,
        potentialAlterations,
        recommendedChecks,
      },
    });
  }

  return ranked
    .filter(x => x.result.supporting.length > 0)
    .sort((a, b) => (b.sortRank - a.sortRank) || a.result.period.name.localeCompare(b.result.period.name))
    .slice(0, limit)
    .map(x => x.result);
}

export function formatPeriodExaminationSummary(input, results) {
  const lines = [
    '=== MineralAtlas Jewelry Period Examination Summary ===',
    'Note: Evidence-based historical guidance only — not definitive authentication, maker attribution, or provenance.',
    `Recorded Observations (${(input.observations || []).length}):`,
    ...(input.observations || []).map(o => `• [${componentLabel(o.component)}] ${o.category}: ${o.value}`),
  ];
  if (input.hallmarksNote?.trim()) lines.push(`• Hallmarks / Marks: ${input.hallmarksNote.trim()}`);
  if (input.provenanceNote?.trim()) lines.push(`• Provenance Notes: ${input.provenanceNote.trim()}`);
  lines.push('', 'Candidate Historical Periods:');
  for (const r of (results || []).slice(0, 4)) {
    lines.push(`- ${r.period.name} (${r.period.dateDisplay}) — ${r.alignmentTier.label}`);
    lines.push(`  Supporting: ${r.supporting.join('; ')}`);
    if (r.conflicting.length) lines.push(`  Conflicting: ${r.conflicting.join('; ')}`);
    if (r.possibleRevivals.length) lines.push(`  Revivals to consider: ${r.possibleRevivals.join(', ')}`);
    if (r.potentialAlterations.length) lines.push(`  Alteration / Composite notes: ${r.potentialAlterations.join('; ')}`);
  }
  return lines.join('\n');
}
