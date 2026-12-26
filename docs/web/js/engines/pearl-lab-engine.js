/**
 * MineralAtlas Web — Pearl Laboratory Engine (Examination, Color, Shapes & Comparison)
 * Exact read-only port of `PearlEngine.kt` examination, color-wheel, 7-shape & 7-value-factor
 * comparison domain from MineralAtlas Android v1.8.2 (Build 64).
 *
 * Scientific guardrails:
 * - Never fabricates missing scientific values or invents a composite numerical pearl quality score.
 * - Never grades pearls from screen RGB values and never automatically claims natural origin or
 *   untreated status without laboratory X-radiography verification.
 * - Preserves both Classic GIA Pearls (2011) nacre terms and the GIA Summer 2025 5-tier Nacre scale.
 * - Zero DOM dependencies. Pure ES module.
 */

export const PEARL_UNKNOWN = 'Unknown';
export const PEARL_NOT_EXAMINED = 'Not examined';
export const PEARL_NOT_APPLICABLE = 'Not applicable';

export const PEARL_ITEM_FORMATS = [
  { id: 'Individual', label: 'Individual Pearl' },
  { id: 'Pair', label: 'Matched Pair' },
  { id: 'Parcel', label: 'Parcel / Lot' },
  { id: 'Strand', label: 'Strand / Necklace' },
];

export const PEARL_DESCRIPTION_STYLES = [
  { id: 'Inventory', label: 'Inventory' },
  { id: 'Examination', label: 'Examination' },
  { id: 'Appraisal', label: 'Appraisal' },
];

export const PEARL_NACRE_SCALES = [
  { id: 'Gia2025', label: 'GIA 2025 Scale (5-Tier)' },
  { id: 'GiaClassic2011', label: 'GIA Classic Scale (2011)' },
];

export const GIA_7_SHAPES = ['Round', 'Near-round', 'Oval', 'Button', 'Drop', 'Semi-baroque', 'Baroque'];
export const LUSTER_GRADES = ['Excellent', 'Very Good', 'Good', 'Fair', 'Poor'];
export const SURFACE_GRADES = ['Clean', 'Lightly Spotted', 'Moderately Spotted', 'Heavily Spotted'];
export const NACRE_CLASSIC_2011 = ['Acceptable', 'Nucleus Visible', 'Chalky Appearance', 'Peeling / Cracked'];
export const NACRE_GIA_2025 = ['Excellent', 'Very Good', 'Good', 'Fair', 'Poor'];
export const MATCHING_GRADES = ['Excellent', 'Very Good', 'Good', 'Fair', 'Poor'];
export const ORIENT_CHOICES = [PEARL_NOT_EXAMINED, 'None', 'Weak', 'Moderate', 'Strong', PEARL_UNKNOWN, PEARL_NOT_APPLICABLE];

export const REPORTED_PEARL_TYPES = [
  PEARL_UNKNOWN,
  'Akoya Cultured (Beaded, Saltwater)',
  'South Sea Cultured (Beaded, Saltwater)',
  'Tahitian Cultured (Beaded, Saltwater)',
  'Freshwater Cultured (Non-Beaded)',
  'Freshwater Cultured (Beaded / Edison)',
  'Keshi Cultured (Non-Beaded)',
  'Mabe / Assembled Blister Cultured',
  'Sea of Cortez Cultured (Saltwater)',
  'Natural Saltwater (Lab Report Required)',
  'Natural Freshwater (Lab Report Required)',
  'Conch Non-Nacreous (Lab Report Required)',
  'Melo Non-Nacreous (Lab Report Required)',
  'Abalone Pearl',
  'Imitation / Simulated Pearl',
];

export const ORIGIN_VERIFICATION_CHOICES = [
  'Unverified / Visual observation only',
  'Reported by vendor (unverified)',
  'Laboratory X-ray verified (cultured)',
  'Laboratory X-ray verified (natural)',
  PEARL_NOT_EXAMINED,
];

export const TREATMENT_STATUS_CHOICES = [
  'Not laboratory-tested / Unknown',
  'Routine processing assumed (bleaching/polishing)',
  'Disclosed: Bleached',
  'Disclosed: Maeshori / Luster enhanced',
  'Disclosed: Dyed / Color treated',
  'Disclosed: Irradiated',
  'Disclosed: Coated / Waxed / Oiled',
  'Laboratory-verified: No indications of color treatment',
  PEARL_NOT_EXAMINED,
];

export const GIA_SEVEN_VALUE_FACTORS = [
  { order: 1, name: 'Size', summary: 'Measured in millimeters (diameter for round; L × W × D for symmetrical/baroque; stated downwards per CIBJO).' },
  { order: 2, name: 'Shape', summary: '7 official GIA categories across Spherical (Round, Near-round), Symmetrical (Oval, Button, Drop), and Baroque (Semi-baroque, Baroque), plus Circled modifier.' },
  { order: 3, name: 'Color', summary: 'Separated into Bodycolor (19 hues + Neutrals + Near-Neutrals), Overtone (translucent secondary sheen), and Orient (iridescent rainbow phenomenon).' },
  { order: 4, name: 'Luster', summary: 'Intensity and sharpness of light reflected from the pearl surface: Excellent, Very Good, Good, Fair, Poor.' },
  { order: 5, name: 'Surface Quality', summary: 'Frequency, size, and visibility of blemishes (abrasions, bumps, chips, pits, spots, wrinkles): Clean, Lightly, Moderately, Heavily Spotted.' },
  { order: 6, name: 'Nacre Quality', summary: 'Nacre thickness, layering, and durability evaluated on either GIA 2025 5-Tier (Excellent–Poor) or Classic 2011 (Acceptable / Nucleus Visible / Chalky / Peeling).' },
  { order: 7, name: 'Matching', summary: 'Uniformity across multiple pearls in pairs, parcels, and strands: Excellent, Very Good, Good, Fair, Poor (Not applicable to single pearls).' },
];

export function buildPearlCoreDataset() {
  const warmHues = [
    ['Purplish Red', '#A9325A'], ['Red', '#C0392B'], ['Orangy Red', '#D35436'],
    ['Reddish Orange', '#DC7633'], ['Orange', '#E67E22'], ['Yellowish Orange', '#EB984E'],
    ['Orangy Yellow', '#F5B041'], ['Yellow', '#F4D03F'], ['Greenish Yellow', '#D4DC53'],
    ['Yellowish Green', '#9CCC65'],
  ].map(([name, hex], i) => ({
    id: `pub.ph.${i + 1}`, wheelOrder: i + 1, name, hueGroup: 'Warm',
    isNeutral: false, isNearNeutral: false, swatchHex: hex,
    notes: 'Illustrative warm pearl hue position on the GIA 19-hue pearl wheel.',
  }));

  const coolHues = [
    ['Green', '#43A047'], ['Bluish Green', '#26A69A'], ['Blue-Green', '#00897B'],
    ['Green-Blue', '#00838F'], ['Greenish Blue', '#0288D1'], ['Blue', '#1E88E5'],
    ['Violet', '#5E35B1'], ['Purple', '#8E24AA'], ['Reddish Purple', '#AB47BC'],
  ].map(([name, hex], i) => ({
    id: `pub.ph.${i + 11}`, wheelOrder: i + 11, name, hueGroup: 'Cool',
    isNeutral: false, isNearNeutral: false, swatchHex: hex,
    notes: 'Illustrative cool pearl hue position on the GIA 19-hue pearl wheel.',
  }));

  const neutrals = [
    { id: 'pub.pn.1', wheelOrder: 20, name: 'White', hueGroup: 'Neutral', isNeutral: true, isNearNeutral: false, swatchHex: '#F5F5F5', notes: 'Achromatic neutral white.' },
    { id: 'pub.pn.2', wheelOrder: 21, name: 'Gray', hueGroup: 'Neutral', isNeutral: true, isNearNeutral: false, swatchHex: '#90A4AE', notes: 'Achromatic neutral gray.' },
    { id: 'pub.pn.3', wheelOrder: 22, name: 'Black', hueGroup: 'Neutral', isNeutral: true, isNearNeutral: false, swatchHex: '#263238', notes: 'Achromatic neutral black.' },
  ];

  const nearNeutrals = [
    { id: 'pub.pnn.1', wheelOrder: 23, name: 'Silver', hueGroup: 'Near-Neutral', isNeutral: false, isNearNeutral: true, swatchHex: '#CFD8DC', notes: 'Near-neutral cool silver.' },
    { id: 'pub.pnn.2', wheelOrder: 24, name: 'Cream', hueGroup: 'Near-Neutral', isNeutral: false, isNearNeutral: true, swatchHex: '#FFF3E0', notes: 'Near-neutral warm cream.' },
    { id: 'pub.pnn.3', wheelOrder: 25, name: 'Brown', hueGroup: 'Near-Neutral', isNeutral: false, isNearNeutral: true, swatchHex: '#8D6E63', notes: 'Near-neutral brown.' },
  ];

  const overtones = [
    { id: 'pub.ov.0', name: 'None (Bodycolor Only)', toneGroup: 'Neutral', swatchHex: '#FFFFFF', description: 'Bodycolor only, with no translucent secondary overtone.' },
    { id: 'pub.ov.1', name: 'Rosé (Pink)', toneGroup: 'Warm', swatchHex: '#F8BBD0', description: 'Translucent pink overtone commonly prized on white Akoya pearls.' },
    { id: 'pub.ov.2', name: 'Silver', toneGroup: 'Cool / Near-Neutral', swatchHex: '#CFD8DC', description: 'Bright cool silver sheen over white, cream, or gray bodycolor.' },
    { id: 'pub.ov.3', name: 'Green', toneGroup: 'Cool', swatchHex: '#81C784', description: 'Translucent green overtone frequently seen in Tahitian pearls.' },
    { id: 'pub.ov.4', name: 'Peacock (Green with Pink/Purple)', toneGroup: 'Multi-Overtone', swatchHex: '#26A69A', description: 'Iconic dark-pearl overtone combining green with pink/purple accents.' },
    { id: 'pub.ov.5', name: 'Orient (Iridescent Rainbow)', toneGroup: 'Phenomenon', swatchHex: '#80DEEA', description: 'Multi-color rainbow iridescence from light diffraction through thin nacre platelets.' },
  ];

  const shapes = [
    { id: 'pub.sh.1', displayOrder: 1, name: 'Round', shapeGroup: 'Spherical', isOfficialGia: true, measurementAxes: 'Single diameter (d)', volumeModel: 'Sphere: V = π·d³/6', description: 'Visually spherical with minimal diameter variation across axes.' },
    { id: 'pub.sh.2', displayOrder: 2, name: 'Near-round', shapeGroup: 'Spherical', isOfficialGia: true, measurementAxes: 'Min × max diameter', volumeModel: 'Spheroid approx.', description: 'Minor departure from a true sphere, appearing slightly elongated or flattened.' },
    { id: 'pub.sh.3', displayOrder: 3, name: 'Oval', shapeGroup: 'Symmetrical', isOfficialGia: true, measurementAxes: 'Length × width (× depth)', volumeModel: 'Ellipsoid: V = π·L·W·D/6', description: 'Symmetrical elongated outline narrower at the ends than at the center.' },
    { id: 'pub.sh.4', displayOrder: 4, name: 'Button', shapeGroup: 'Symmetrical', isOfficialGia: true, measurementAxes: 'Diameter × height', volumeModel: 'Oblate spheroid: V = π·d²·h/6', description: 'Flattened circular dome outline, widely used for stud earrings and rings.' },
    { id: 'pub.sh.5', displayOrder: 5, name: 'Drop', shapeGroup: 'Symmetrical', isOfficialGia: true, measurementAxes: 'Length × max width', volumeModel: 'Tapered solid: V ≈ 0.88·π·W²·L/6', description: 'Symmetrical pear or teardrop outline prized for pendants and drop earrings.' },
    { id: 'pub.sh.6', displayOrder: 6, name: 'Semi-baroque', shapeGroup: 'Baroque', isOfficialGia: true, measurementAxes: 'L × W × D', volumeModel: 'Ellipsoid approx.', description: 'Slightly irregular outline that still suggests a recognizable oval, button, or drop form.' },
    { id: 'pub.sh.7', displayOrder: 7, name: 'Baroque', shapeGroup: 'Baroque', isOfficialGia: true, measurementAxes: 'L × W × D', volumeModel: 'Approximate only; weigh directly', description: 'Noticeably irregular, non-symmetrical organic contour unique to each pearl.' },
  ];

  const species = [
    { id: 'pub.sp.1', commonType: 'Akoya Cultured', scientificName: 'Pinctada fucata', commonMollusk: 'Akoya oyster', habitatWater: 'Saltwater', nucleationMethod: 'Bead-nucleated', typicalSizeMm: '2–10 mm', typicalColors: 'White, cream, silver', keyRegions: 'Japan, China, Vietnam', isNacreous: true, notes: 'Classic round saltwater cultured pearl.' },
    { id: 'pub.sp.2', commonType: 'South Sea Cultured', scientificName: 'Pinctada maxima', commonMollusk: 'Silver/Gold-lipped oyster', habitatWater: 'Saltwater', nucleationMethod: 'Bead-nucleated', typicalSizeMm: '9–20+ mm', typicalColors: 'White, silver, golden', keyRegions: 'Australia, Indonesia, Philippines, Myanmar', isNacreous: true, notes: 'Large thick-nacre saltwater cultured pearl.' },
    { id: 'pub.sp.3', commonType: 'Tahitian Cultured', scientificName: 'Pinctada margaritifera', commonMollusk: 'Black-lipped oyster', habitatWater: 'Saltwater', nucleationMethod: 'Bead-nucleated', typicalSizeMm: '8–16+ mm', typicalColors: 'Black, gray, green, peacock', keyRegions: 'French Polynesia', isNacreous: true, notes: 'Naturally dark saltwater cultured pearl.' },
    { id: 'pub.sp.4', commonType: 'Freshwater Cultured', scientificName: 'Hyriopsis cumingii', commonMollusk: 'Triangle mussel', habitatWater: 'Freshwater', nucleationMethod: 'Tissue or bead-nucleated', typicalSizeMm: '3–14+ mm', typicalColors: 'White, pink, peach, lavender', keyRegions: 'China', isNacreous: true, notes: 'Abundant freshwater cultured pearl.' },
    { id: 'pub.sp.5', commonType: 'Conch Pearl', scientificName: 'Strombus gigas', commonMollusk: 'Queen conch', habitatWater: 'Saltwater (Natural)', nucleationMethod: 'Natural non-nacreous', typicalSizeMm: '3–12 mm', typicalColors: 'Pink, salmon, orange', keyRegions: 'Caribbean Sea', isNacreous: false, notes: 'Non-nacreous porcelain pearl with flame structure.' },
  ];

  const strandStandards = [
    { id: 'pub.st.1', styleName: 'Collar', lengthInches: '12–13 in.', lengthCm: '30–33 cm', typicalUse: 'Mid-neck fit', notes: 'Standard necklace length.' },
    { id: 'pub.st.2', styleName: 'Choker', lengthInches: '14–16 in.', lengthCm: '36–41 cm', typicalUse: 'Base of neck', notes: 'Standard necklace length.' },
    { id: 'pub.st.3', styleName: 'Princess', lengthInches: '17–19 in.', lengthCm: '43–48 cm', typicalUse: 'Below collarbone', notes: 'Classic 18-in. length.' },
    { id: 'pub.st.4', styleName: 'Matinee', lengthInches: '20–24 in.', lengthCm: '51–61 cm', typicalUse: 'Top of bust', notes: 'Standard necklace length.' },
    { id: 'pub.st.5', styleName: 'Opera', lengthInches: '30–36 in.', lengthCm: '76–91 cm', typicalUse: 'Below bust / double', notes: 'Standard necklace length.' },
    { id: 'pub.st.6', styleName: 'Rope', lengthInches: 'Over 36 in.', lengthCm: 'Over 91 cm', typicalUse: 'Multi-wrap / knotted', notes: 'Standard necklace length.' },
  ];

  const circleHues = [...warmHues, ...coolHues];
  const hues = [...circleHues, ...neutrals, ...nearNeutrals];
  return {
    hues,
    circleHues,
    warmHues,
    coolHues,
    neutrals,
    nearNeutrals,
    overtones,
    shapes,
    species,
    strandStandards,
    findHue(name) {
      const q = String(name ?? '').trim().toLowerCase();
      return hues.find(h => h.name.toLowerCase() === q) || null;
    },
  };
}

export const PEARL_LAB_DATASET = buildPearlCoreDataset();

function formatLabel(formatId) {
  return PEARL_ITEM_FORMATS.find(f => f.id === formatId)?.label || formatId;
}

function nacreScaleLabel(scaleId) {
  return PEARL_NACRE_SCALES.find(s => s.id === scaleId)?.label || scaleId;
}

export function buildPearlDescription(exam, styleId = 'Examination') {
  const cautions = [];
  const repL = String(exam.reportedType ?? '').toLowerCase();
  const isNaturalClaimed = repL.includes('natural') || repL.includes('conch') || repL.includes('melo');
  const isNaturalVerified = String(exam.originVerification ?? '').toLowerCase().includes('verified (natural)');
  if (isNaturalClaimed && !isNaturalVerified) {
    cautions.push('Natural pearl origin cannot be claimed from visual examination alone — laboratory X-radiography verification is required.');
  }
  const treatL = String(exam.treatmentStatus ?? '').toLowerCase();
  if (treatL.includes('not laboratory-tested') || exam.treatmentStatus === PEARL_NOT_EXAMINED) {
    cautions.push('Untreated status is NOT assumed; report clearly states treatment status was not laboratory-tested.');
  }
  if (exam.itemFormat === 'Individual' && exam.matching !== PEARL_NOT_APPLICABLE) {
    cautions.push('Matching normally applies to pairs, parcels, and strands (set Matching to Not applicable for single pearls).');
  }

  const shapePhrase = (exam.circledModifier && ![PEARL_UNKNOWN, PEARL_NOT_EXAMINED, PEARL_NOT_APPLICABLE].includes(exam.shape))
    ? `Circled ${exam.shape}`
    : exam.shape;

  let colorPhrase = exam.bodycolor;
  if (exam.overtone && !['None', 'None (Bodycolor Only)', PEARL_UNKNOWN, PEARL_NOT_EXAMINED, PEARL_NOT_APPLICABLE].includes(exam.overtone)) {
    colorPhrase += ` with ${exam.overtone} overtone`;
  }
  if (exam.orient && !['None', PEARL_UNKNOWN, PEARL_NOT_EXAMINED, PEARL_NOT_APPLICABLE].includes(exam.orient)) {
    colorPhrase += ` and ${exam.orient.toLowerCase()} orient`;
  }

  const originTag = (isNaturalClaimed && !isNaturalVerified)
    ? `${exam.reportedType.split(' (')[0]} [origin unverified — lab X-ray required]`
    : exam.reportedType;

  const scaleLbl = nacreScaleLabel(exam.nacreScale);
  const nacreLabel = `${exam.nacre} (${scaleLbl})`;
  const itemLbl = formatLabel(exam.itemFormat);
  const sizeTrim = String(exam.sizeText ?? '').trim();
  const wtTrim = String(exam.measuredWeightText ?? '').trim();
  const notesTrim = String(exam.notes ?? '').trim();

  let text = '';
  if (styleId === 'Inventory') {
    text = `${itemLbl}: ${originTag}`;
    if (sizeTrim) text += ` · Size: ${sizeTrim}`;
    text += ` · Shape: ${shapePhrase} · Color: ${colorPhrase}`;
    text += ` · Luster: ${exam.luster} · Surface: ${exam.surface} · Nacre: ${nacreLabel}`;
    if (exam.itemFormat !== 'Individual') text += ` · Matching: ${exam.matching}`;
    if (wtTrim) text += ` · Measured Wt: ${wtTrim}`;
    text += ` · Treatment: ${exam.treatmentStatus}`;
  } else if (styleId === 'Appraisal') {
    text = `One ${itemLbl.toLowerCase()} described as ${originTag}`;
    if (sizeTrim) text += `, measuring ${sizeTrim}`;
    text += `, ${shapePhrase} shape, ${colorPhrase} color, ${exam.luster.toLowerCase()} luster, `;
    text += `${exam.surface.toLowerCase()} surface, ${exam.nacre.toLowerCase()} nacre (${scaleLbl})`;
    if (exam.itemFormat !== 'Individual' && exam.matching !== PEARL_NOT_APPLICABLE) {
      text += `, and ${exam.matching.toLowerCase()} matching`;
    }
    text += '. ';
    if (wtTrim) text += `Measured weight: ${wtTrim}. `;
    text += `Origin verification: ${exam.originVerification}. Treatment status: ${exam.treatmentStatus}.`;
    if (notesTrim) text += ` Remarks: ${notesTrim}.`;
  } else {
    const lines = [
      `PEARL EXAMINATION RECORD (${itemLbl})`,
      `Reported Type: ${originTag}`,
      `Origin Verification: ${exam.originVerification}`,
      `Treatment / Processing: ${exam.treatmentStatus}`,
      `1. Size: ${sizeTrim || PEARL_NOT_EXAMINED}`,
      `2. Shape: ${shapePhrase}`,
      `3. Color: ${colorPhrase}`,
      `4. Luster: ${exam.luster}`,
      `5. Surface Quality: ${exam.surface}`,
      `6. Nacre Quality: ${nacreLabel}`,
      `7. Matching: ${exam.itemFormat === 'Individual' ? PEARL_NOT_APPLICABLE : exam.matching}`,
    ];
    if (wtTrim) lines.push(`Measured Weight: ${wtTrim}`);
    if (notesTrim) lines.push(`Notes: ${notesTrim}`);
    text = lines.join('\n');
  }
  return { text, cautions };
}

export function comparePearls(left, right) {
  const factorComparisons = [
    ['Reported Type', left.reportedType, right.reportedType],
    ['Size', String(left.sizeText || '').trim() || PEARL_NOT_EXAMINED, String(right.sizeText || '').trim() || PEARL_NOT_EXAMINED],
    ['Shape', left.circledModifier ? `Circled ${left.shape}` : left.shape, right.circledModifier ? `Circled ${right.shape}` : right.shape],
    ['Bodycolor / Overtone', `${left.bodycolor} (${left.overtone})`, `${right.bodycolor} (${right.overtone})`],
    ['Orient', left.orient, right.orient],
    ['Luster', left.luster, right.luster],
    ['Surface Quality', left.surface, right.surface],
    ['Nacre Quality', `${left.nacre} [${nacreScaleLabel(left.nacreScale)}]`, `${right.nacre} [${nacreScaleLabel(right.nacreScale)}]`],
    ['Matching', left.matching, right.matching],
    ['Treatment Status', left.treatmentStatus, right.treatmentStatus],
  ];

  const rankIn = (list, value) => {
    const idx = list.findIndex(v => v.toLowerCase() === String(value ?? '').toLowerCase());
    return idx >= 0 ? idx : null;
  };
  const observations = [];
  const lL = rankIn(LUSTER_GRADES, left.luster);
  const rL = rankIn(LUSTER_GRADES, right.luster);
  if (lL !== null && rL !== null && lL !== rL) {
    observations.push(`Luster difference: ${lL < rL ? left.title : right.title} shows sharper, brighter surface reflections (${left.luster} vs. ${right.luster}).`);
  }
  const lS = rankIn(SURFACE_GRADES, left.surface);
  const rS = rankIn(SURFACE_GRADES, right.surface);
  if (lS !== null && rS !== null && lS !== rS) {
    observations.push(`Surface cleanliness: ${lS < rS ? left.title : right.title} exhibits fewer surface blemishes (${left.surface} vs. ${right.surface}).`);
  }
  if (left.shape !== right.shape) {
    observations.push(`Shape comparison: ${left.shape} vs. ${right.shape} — spherical forms typically command higher rarity within the same mollusk type.`);
  }
  if (left.nacreScale !== right.nacreScale) {
    observations.push(`Note: Specimens use different GIA Nacre scales (${nacreScaleLabel(left.nacreScale)} vs. ${nacreScaleLabel(right.nacreScale)}); compare durability and nacre continuity directly.`);
  }
  observations.push('Factors are evaluated independently per GIA 7 Value Factors — MineralAtlas does not invent an arbitrary numerical composite pearl score.');
  return { left, right, factorComparisons, observations };
}

export const PEARL_COMPARISON_PRESETS = [
  {
    id: 'fine-vs-commercial-akoya',
    name: 'Fine vs. Commercial Akoya Strand',
    left: { title: 'Fine Japanese Akoya', itemFormat: 'Strand', reportedType: 'Akoya Cultured (Beaded, Saltwater)', originVerification: 'Laboratory X-ray verified (cultured)', treatmentStatus: 'Disclosed: Bleached', sizeText: '7.5–8.0 mm (18 in.)', shape: 'Round', circledModifier: false, bodycolor: 'White', overtone: 'Rosé (Pink)', orient: 'Weak', luster: 'Excellent', surface: 'Clean', nacreScale: 'Gia2025', nacre: 'Excellent', matching: 'Excellent', measuredWeightText: '', notes: 'Crisp mirror-like reflections' },
    right: { title: 'Commercial Akoya', itemFormat: 'Strand', reportedType: 'Akoya Cultured (Beaded, Saltwater)', originVerification: 'Reported by vendor (unverified)', treatmentStatus: 'Disclosed: Bleached', sizeText: '6.5–7.0 mm (18 in.)', shape: 'Near-round', circledModifier: false, bodycolor: 'Cream', overtone: 'None (Bodycolor Only)', orient: 'None', luster: 'Good', surface: 'Moderately Spotted', nacreScale: 'Gia2025', nacre: 'Good', matching: 'Good', measuredWeightText: '', notes: 'Slight hazy reflection edges' },
  },
  {
    id: 'white-vs-golden-south-sea',
    name: 'Australian White vs. Golden South Sea',
    left: { title: 'Australian White South Sea', itemFormat: 'Individual', reportedType: 'South Sea Cultured (Beaded, Saltwater)', originVerification: 'Laboratory X-ray verified (cultured)', treatmentStatus: 'Not laboratory-tested / Unknown', sizeText: '13.2 mm', shape: 'Round', circledModifier: false, bodycolor: 'White', overtone: 'Silver', orient: 'Moderate', luster: 'Very Good', surface: 'Lightly Spotted', nacreScale: 'Gia2025', nacre: 'Very Good', matching: PEARL_NOT_APPLICABLE, measuredWeightText: '', notes: 'Thick satiny silver-lipped P. maxima nacre' },
    right: { title: 'Philippine Golden South Sea', itemFormat: 'Individual', reportedType: 'South Sea Cultured (Beaded, Saltwater)', originVerification: 'Laboratory X-ray verified (cultured)', treatmentStatus: 'Laboratory-verified: No indications of color treatment', sizeText: '12.8 mm', shape: 'Round', circledModifier: false, bodycolor: 'Orangy Yellow', overtone: 'None (Bodycolor Only)', orient: 'Weak', luster: 'Excellent', surface: 'Clean', nacreScale: 'Gia2025', nacre: 'Excellent', matching: PEARL_NOT_APPLICABLE, measuredWeightText: '', notes: 'Rich natural gold-lipped P. maxima bodycolor' },
  },
  {
    id: 'tahitian-vs-dyed-fw',
    name: 'Tahitian Peacock vs. Dyed Freshwater',
    left: { title: 'Tahitian Peacock Cultured', itemFormat: 'Individual', reportedType: 'Tahitian Cultured (Beaded, Saltwater)', originVerification: 'Laboratory X-ray verified (cultured)', treatmentStatus: 'Laboratory-verified: No indications of color treatment', sizeText: '11.4 mm', shape: 'Round', circledModifier: false, bodycolor: 'Black', overtone: 'Peacock (Green with Pink/Purple)', orient: 'Strong', luster: 'Excellent', surface: 'Lightly Spotted', nacreScale: 'Gia2025', nacre: 'Very Good', matching: PEARL_NOT_APPLICABLE, measuredWeightText: '', notes: 'Natural P. margaritifera dark nacre' },
    right: { title: 'Dyed Black Freshwater', itemFormat: 'Individual', reportedType: 'Freshwater Cultured (Non-Beaded)', originVerification: 'Unverified / Visual observation only', treatmentStatus: 'Disclosed: Dyed / Color treated', sizeText: '9.2 × 8.4 mm', shape: 'Oval', circledModifier: false, bodycolor: 'Black', overtone: 'None (Bodycolor Only)', orient: 'None', luster: 'Good', surface: 'Lightly Spotted', nacreScale: 'GiaClassic2011', nacre: 'Acceptable', matching: PEARL_NOT_APPLICABLE, measuredWeightText: '', notes: 'Dye concentration visible inside drill hole' },
  },
  {
    id: 'natural-gulf-vs-cultured',
    name: 'Natural Gulf vs. Beaded Cultured',
    left: { title: 'Natural Persian Gulf (Basra)', itemFormat: 'Individual', reportedType: 'Natural Saltwater (Lab Report Required)', originVerification: 'Laboratory X-ray verified (natural)', treatmentStatus: 'Laboratory-verified: No indications of color treatment', sizeText: '6.2 × 5.8 mm', shape: 'Near-round', circledModifier: false, bodycolor: 'Cream', overtone: 'Rosé (Pink)', orient: 'Strong', luster: 'Very Good', surface: 'Lightly Spotted', nacreScale: 'Gia2025', nacre: 'Very Good', matching: PEARL_NOT_APPLICABLE, measuredWeightText: '1.65 ct (6.60 gr)', notes: 'Concentric nacre verified by microradiography' },
    right: { title: 'Beaded Saltwater Cultured', itemFormat: 'Individual', reportedType: 'Akoya Cultured (Beaded, Saltwater)', originVerification: 'Laboratory X-ray verified (cultured)', treatmentStatus: 'Disclosed: Bleached', sizeText: '6.5 mm', shape: 'Round', circledModifier: false, bodycolor: 'White', overtone: 'Silver', orient: 'Weak', luster: 'Very Good', surface: 'Clean', nacreScale: 'GiaClassic2011', nacre: 'Acceptable', matching: PEARL_NOT_APPLICABLE, measuredWeightText: '1.98 ct (7.92 gr)', notes: 'Distinct shell bead nucleus on X-radiograph' },
  },
];
