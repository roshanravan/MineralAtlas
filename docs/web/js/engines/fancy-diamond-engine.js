/**
 * MineralAtlas Web — Fancy Color Diamond Laboratory Engine
 * Exact read-only port of `FancyDiamondEngine.kt` (public core + perceptual CIE/OKLCH/CIEDE2000 engine)
 * from MineralAtlas Android v1.8.2 (Build 64).
 *
 * Scientific guardrails:
 * - Strictly separates official GIA colored diamond nomenclature from Gemewizard shorthand and
 *   colored-gemstone conventions.
 * - Illustrative swatch colors are strictly visual aids — NEVER maps RGB/HSV/HSL values to a
 *   fancy color grade and NEVER performs automated natural-vs-treated origin determination.
 * - Zero DOM dependencies. Pure ES module.
 */

import {
  srgbToXyzD65,
  xyzD65ToOkLab,
  okLabToOkLch,
  okLchToXyzD65,
  xyzToLab,
  xyzD65ToDisplayRgb,
  deltaE2000,
} from './color-engine.js';

export const UNKNOWN_STATE = 'Unknown / Not examined';

export const NOMENCLATURE_SYSTEMS = [
  { id: 'GiaDiamond', label: 'GIA Colored Diamond', badge: 'GIA' },
  { id: 'GemewizardShorthand', label: 'Gemewizard Shorthand', badge: 'Gemewizard' },
];

export const ALL_9_GIA_GRADES = [
  'Faint',
  'Very Light',
  'Light',
  'Fancy Light',
  'Fancy',
  'Fancy Intense',
  'Fancy Vivid',
  'Fancy Deep',
  'Fancy Dark',
];

export const YELLOW_BROWN_GIA_GRADES = [
  'Fancy Light',
  'Fancy',
  'Fancy Intense',
  'Fancy Vivid',
  'Fancy Deep',
  'Fancy Dark',
];

export const FANCY_ONLY_GRADES = ['Fancy'];

export const OPTIONAL_LOW_SAT_MODIFIERS = [
  'None',
  'Grayish',
  'Gray',
  'Brownish',
  'Brown',
  'Purplish',
  'Pinkish',
  'Orangy',
  'Yellowish',
  'Greenish',
  'Bluish',
  'Violetish',
  UNKNOWN_STATE,
];

export const COLOR_DISTRIBUTIONS = [UNKNOWN_STATE, 'Even', 'Uneven'];

export const DIAMOND_TYPE_CHOICES = [
  UNKNOWN_STATE,
  'Type IaA',
  'Type IaB',
  'Type IaAB',
  'Type Ib',
  'Type IIa',
  'Type IIb',
];

const GRADE_RANK = Object.fromEntries(ALL_9_GIA_GRADES.map((g, i) => [g.toLowerCase(), i + 1]));

const ORDERED_GRADES_FOR_PARSING = [
  'Fancy Intense',
  'Fancy Vivid',
  'Fancy Light',
  'Fancy Deep',
  'Fancy Dark',
  'Very Light',
  'Fancy',
  'Light',
  'Faint',
];

const GIA_MODIFIER_WORDS = new Set([
  'grayish', 'greyish', 'gray', 'grey', 'brownish', 'brown',
  'purplish', 'purple', 'pinkish', 'orangy', 'orangey',
  'yellowish', 'greenish', 'bluish', 'violetish', 'reddish',
]);

const GEMEWIZARD_HUE_CODES = {
  R: 'Red',
  O: 'Orange',
  Y: 'Yellow',
  G: 'Green',
  B: 'Blue',
  V: 'Violet',
  P: 'Pink / Purple (context-dependent in Gemewizard)',
};

const GEMEWIZARD_MODIFIER_CHAR = {
  r: 'reddish',
  o: 'orangy',
  y: 'yellowish',
  g: 'greenish',
  b: 'bluish',
  v: 'violetish',
  p: 'purplish',
  k: 'pinkish',
  n: 'brownish',
};

function capFirst(s) {
  return s ? s.charAt(0).toUpperCase() + s.slice(1) : '';
}

function clamp(v, lo, hi) {
  return Math.max(lo, Math.min(hi, v));
}

export function buildFancyDiamondDataset() {
  const publicSource = {
    id: 'public_core',
    title: 'MineralAtlas Fancy Diamond Public Reference',
    author: 'MineralAtlas Scientific Core',
    publisher: 'MineralAtlas',
    year: 2026,
    notes: 'Independently compiled standard colored diamond nomenclature and defect physics reference.',
  };

  const rawCircle = [
    [1, 'Red', '#B71C1C'],
    [2, 'Orangy Red', '#C62828'],
    [3, 'Reddish Orange', '#D84315'],
    [4, 'Orange', '#E65100'],
    [5, 'Yellowish Orange', '#EF6C00'],
    [6, 'Yellow-Orange', '#F57C00'],
    [7, 'Orange-Yellow', '#FB8C00'],
    [8, 'Orangy Yellow', '#FFA726'],
    [9, 'Yellow', '#FDD835'],
    [10, 'Greenish Yellow', '#D4E157'],
    [11, 'Green-Yellow', '#C0CA33'],
    [12, 'Yellow-Green', '#9CCC65'],
    [13, 'Yellowish Green', '#7CB342'],
    [14, 'Green', '#2E7D32'],
    [15, 'Bluish Green', '#00897B'],
    [16, 'Blue-Green', '#00838F'],
    [17, 'Green-Blue', '#0277BD'],
    [18, 'Greenish Blue', '#0288D1'],
    [19, 'Blue', '#1565C0'],
    [20, 'Violetish Blue', '#283593'],
    [21, 'Bluish Violet', '#4527A0'],
    [22, 'Violet', '#5E35B1'],
    [23, 'Purple', '#6A1B9A'],
    [24, 'Reddish Purple', '#8E24AA'],
    [25, 'Red-Purple', '#AD1457'],
    [26, 'Purple-Red', '#C2185B'],
    [27, 'Purplish Red', '#AD1457'],
  ];

  const circleHues = rawCircle.map(([order, name, hex]) => {
    const dom = name.split(/[\s-]+/).at(-1);
    const validGrades = name === 'Red'
      ? FANCY_ONLY_GRADES
      : dom === 'Yellow'
        ? YELLOW_BROWN_GIA_GRADES
        : ALL_9_GIA_GRADES;
    const warmth = ['Red', 'Orange', 'Yellow'].includes(dom)
      ? 'Warm'
      : ['Blue', 'Violet', 'Green'].includes(dom)
        ? 'Cool'
        : 'Transition';
    return {
      id: `public.hue.${order}`,
      wheelOrder: order,
      name,
      category: 'Hue Circle',
      dominantFamily: dom,
      warmth,
      isSpecial: false,
      modifierRole: (name.includes(' ') || name.includes('-')) ? `${dom} dominant (final hue)` : 'Single dominant hue',
      validGrades,
      dzTransition: dom === 'Yellow' ? 'Paler tones use D–Z; Fancy grades begin at Fancy Light.' : 'No D–Z equivalent.',
      lowSatConsolidation: warmth === 'Warm'
        ? 'Low saturation consolidates toward Brownish/Brown or Pink.'
        : 'Low saturation consolidates toward Grayish/Gray.',
      swatchHex: hex,
      notes: 'Illustrative visual position on the 27-hue diamond circle (never for screen-based grading).',
      sourceId: 'public_core',
      locator: 'Public Core',
    };
  });

  const specialHues = [
    {
      id: 'public.special.pink', wheelOrder: 28, name: 'Pink', category: 'Special Appearance Category',
      dominantFamily: 'Pink', warmth: 'Warm', isSpecial: true,
      modifierRole: 'Paler/lower-saturation red-to-purple/orange substitute', validGrades: ALL_9_GIA_GRADES,
      dzTransition: 'No D–Z equivalent; Faint through Fancy Vivid.',
      lowSatConsolidation: 'Consolidates to Brownish Pink / Brown-Pink at low saturation.',
      swatchHex: '#F48FB1', notes: 'Special non-hue appearance category.', sourceId: 'public_core', locator: 'Public Core',
    },
    {
      id: 'public.special.brown', wheelOrder: 29, name: 'Brown', category: 'Special Appearance Category',
      dominantFamily: 'Brown', warmth: 'Warm', isSpecial: true,
      modifierRole: 'Low-saturation / dark warm appearance', validGrades: YELLOW_BROWN_GIA_GRADES,
      dzTransition: 'K–Z uses Faint/Very Light/Light brown; Fancy grades start at Fancy Light.',
      lowSatConsolidation: 'Warm hues consolidate into Brown at low saturation.',
      swatchHex: '#795548', notes: 'Special non-hue appearance category.', sourceId: 'public_core', locator: 'Public Core',
    },
    {
      id: 'public.special.gray', wheelOrder: 30, name: 'Gray', category: 'Special Appearance Category',
      dominantFamily: 'Gray', warmth: 'Cool / Achromatic', isSpecial: true,
      modifierRole: 'Low-saturation achromatic / cool appearance', validGrades: ALL_9_GIA_GRADES,
      dzTransition: 'K–Z uses Faint/Very Light/Light gray; Fancy grades start at Fancy Light.',
      lowSatConsolidation: 'Cool hues consolidate into Gray at very low saturation.',
      swatchHex: '#78909C', notes: 'Special non-hue appearance category.', sourceId: 'public_core', locator: 'Public Core',
    },
    {
      id: 'public.special.white', wheelOrder: 31, name: 'White', category: 'Special Appearance Category',
      dominantFamily: 'White', warmth: 'Achromatic', isSpecial: true,
      modifierRole: 'Milky / opalescent translucent diamond', validGrades: FANCY_ONLY_GRADES,
      dzTransition: 'Uses Fancy white only.', lowSatConsolidation: 'Single Fancy grade only.',
      swatchHex: '#ECEFF1', notes: 'Special non-hue appearance category.', sourceId: 'public_core', locator: 'Public Core',
    },
    {
      id: 'public.special.black', wheelOrder: 32, name: 'Black', category: 'Special Appearance Category',
      dominantFamily: 'Black', warmth: 'Achromatic', isSpecial: true,
      modifierRole: 'Opaque dark inclusion-colored diamond', validGrades: FANCY_ONLY_GRADES,
      dzTransition: 'Uses Fancy black only.', lowSatConsolidation: 'Single Fancy grade only.',
      swatchHex: '#263238', notes: 'Special non-hue appearance category.', sourceId: 'public_core', locator: 'Public Core',
    },
  ];

  const gradeTerms = ALL_9_GIA_GRADES.map((name, idx) => ({
    id: `public.grade.${idx + 1}`,
    rankOrder: idx + 1,
    name,
    toneRange: ['Faint', 'Very Light', 'Light', 'Fancy Light'].includes(name)
      ? 'Light'
      : name === 'Fancy Deep'
        ? 'Medium to Dark'
        : name === 'Fancy Dark'
          ? 'Dark'
          : 'Light to Medium',
    saturationRange: ['Faint', 'Very Light', 'Light'].includes(name)
      ? 'Weak'
      : name === 'Fancy Light'
        ? 'Moderate-Low'
        : name === 'Fancy'
          ? 'Moderate'
          : name === 'Fancy Intense'
            ? 'Strong'
            : name === 'Fancy Vivid'
              ? 'Very Strong'
              : name === 'Fancy Deep'
                ? 'Moderate to Strong'
                : 'Low to Moderate',
    appliesToYellow: idx >= 3,
    appliesToBluePink: true,
    appliesToWhiteBlack: name === 'Fancy',
    notes: 'Standard colored-diamond tone/saturation reference term; never assigned automatically from screen color.',
  }));

  const diamondTypes = [
    { id: 'pub.iaa', typeCode: 'Type IaA', parentType: 'Type I', impurityStructure: 'Nitrogen pairs (A aggregates)', irFeatures: '1282 cm⁻¹', swuvTransparency: 'Opaque <300 nm', electricalConductivity: 'Nonconductive', typicalColors: 'Colorless, yellow, brown', rarityNote: 'Common natural nitrogen form' },
    { id: 'pub.iab', typeCode: 'Type IaB', parentType: 'Type I', impurityStructure: 'Four nitrogen + vacancy (B aggregates)', irFeatures: '1175 cm⁻¹', swuvTransparency: 'Opaque <300 nm', electricalConductivity: 'Nonconductive', typicalColors: 'Colorless, yellow, white', rarityNote: 'High-temperature mantle aggregation' },
    { id: 'pub.iaab', typeCode: 'Type IaAB', parentType: 'Type I', impurityStructure: 'Mixed A + B nitrogen aggregates', irFeatures: '1282 & 1175 cm⁻¹', swuvTransparency: 'Opaque <300 nm', electricalConductivity: 'Nonconductive', typicalColors: 'Most natural D–Z, yellow, pink, brown', rarityNote: 'Vast majority of natural diamonds' },
    { id: 'pub.ib', typeCode: 'Type Ib', parentType: 'Type I', impurityStructure: 'Isolated single nitrogen (C-center)', irFeatures: '1344 & 1130 cm⁻¹', swuvTransparency: 'Opaque <300 nm', electricalConductivity: 'Nonconductive', typicalColors: 'Intense yellow, orange', rarityNote: 'Rare in nature; common in HPHT yellow synthetics' },
    { id: 'pub.iia', typeCode: 'Type IIa', parentType: 'Type II', impurityStructure: 'No IR-detectable nitrogen or boron', irFeatures: 'No 1-phonon N peaks', swuvTransparency: 'Transparent to ~225 nm', electricalConductivity: 'Nonconductive', typicalColors: 'Colorless, brown, pink, green', rarityNote: 'Rare (~1–2% natural); requires HPHT/CVD screening' },
    { id: 'pub.iib', typeCode: 'Type IIb', parentType: 'Type II', impurityStructure: 'Substitutional boron acceptor', irFeatures: '2802 & 2455 cm⁻¹', swuvTransparency: 'Transparent to ~225 nm', electricalConductivity: 'Semiconductive', typicalColors: 'Blue, grayish blue, gray', rarityNote: 'Exceedingly rare (<0.1% natural)' },
  ];

  const colorCauses = [
    { id: 'pub.c.n3', name: 'Nitrogen Aggregates (N3 / Cape)', defectCode: 'N3 (3N + V)', opticalMechanism: 'Absorbs violet/blue light', spectralFeatures: '415.2 nm line', typicalHues: 'Yellow', diamondTypes: 'Type Ia', luminescence: 'Often blue LWUV', stabilityNotes: 'Most common cause of natural yellow.' },
    { id: 'pub.c.b', name: 'Substitutional Boron', defectCode: 'Boron acceptor', opticalMechanism: 'Absorbs IR and red light', spectralFeatures: '2802 cm⁻¹ IR', typicalHues: 'Blue / Grayish Blue', diamondTypes: 'Type IIb', luminescence: 'Usually LWUV inert; occasional red/blue phosphorescence', stabilityNotes: 'Electrically conductive.' },
    { id: 'pub.c.def', name: 'Plastic Deformation', defectCode: 'Slip-plane defects / 550 nm band', opticalMechanism: 'Absorbs green-yellow or broad spectrum', spectralFeatures: '550 nm broad band / graining', typicalHues: 'Pink, Red, Brown', diamondTypes: 'Type Ia & IIa', luminescence: 'Variable', stabilityNotes: 'Characteristic parallel graining.' },
    { id: 'pub.c.gr1', name: 'Radiation Vacancy (GR1)', defectCode: 'GR1 (V⁰)', opticalMechanism: 'Absorbs red/orange light', spectralFeatures: '741.2 nm line', typicalHues: 'Green / Blue-Green', diamondTypes: 'Type Ia & IIa', luminescence: 'Weak / inert', stabilityNotes: 'Occurs naturally and via lab irradiation; lab origin test required.' },
  ];

  const hues = [...circleHues, ...specialHues];
  return {
    sources: { [publicSource.id]: publicSource },
    hues,
    circleHues,
    specialHues,
    gradeTerms,
    diamondTypes,
    colorCauses,
    findHue(name) {
      const q = String(name ?? '').trim().toLowerCase();
      return hues.find(h => h.name.toLowerCase() === q) || null;
    },
  };
}

export const FANCY_DIAMOND_DATASET = buildFancyDiamondDataset();

export function validGradesForHue(hueName, dataset = FANCY_DIAMOND_DATASET) {
  return dataset.findHue(hueName)?.validGrades ?? ALL_9_GIA_GRADES;
}

export function gradeRank(grade) {
  if (!grade) return null;
  const r = GRADE_RANK[String(grade).trim().toLowerCase()];
  return r ?? null;
}

export function perceptualPointFor(swatchHex, grade, modifier = null) {
  const clean = String(swatchHex ?? '#90A4AE').trim().replace(/^#/, '');
  const r = (parseInt(clean.slice(0, 2), 16) || 144) / 255;
  const g = (parseInt(clean.slice(2, 4), 16) || 164) / 255;
  const b = (parseInt(clean.slice(4, 6), 16) || 174) / 255;
  const baseLch = okLabToOkLch(xyzD65ToOkLab(srgbToXyzD65(r, g, b)));

  const mulMap = {
    'Faint': [1.18, 0.28],
    'Very Light': [1.12, 0.42],
    'Light': [1.07, 0.58],
    'Fancy Light': [1.04, 0.72],
    'Fancy': [1.00, 0.90],
    'Fancy Intense': [0.98, 1.12],
    'Fancy Vivid': [1.01, 1.24],
    'Fancy Deep': [0.76, 1.06],
    'Fancy Dark': [0.64, 0.62],
  };
  const [lMul, cMul] = mulMap[grade] || [1.00, 0.90];
  let modCMul = 1.0;
  if (modifier && modifier.trim() && modifier !== 'None' && modifier !== UNKNOWN_STATE) {
    const ml = modifier.toLowerCase();
    modCMul = (ml.includes('gray') || ml.includes('grey') || ml.includes('brown')) ? 0.72 : 0.92;
  }

  const modLch = {
    l: clamp(baseLch.l * lMul, 0.12, 0.96),
    c: clamp(baseLch.c * cMul * modCMul, 0.0, 0.28),
    hDeg: baseLch.hDeg,
  };
  const xyz = okLchToXyzD65(modLch);
  const lab = xyzToLab(xyz);
  const mappedRgb = xyzD65ToDisplayRgb(xyz);
  return { lab, okLch: modLch, mappedRgb, basis: 'EDUCATIONAL_SIMULATION' };
}

export function comparePerceptualPoints(a, b) {
  const de00 = deltaE2000(a.lab, b.lab);
  const dL = b.lab.l - a.lab.l;
  const dC = b.lab.c - a.lab.c;
  const rawH = Math.abs(b.lab.h - a.lab.h);
  const dH = Math.min(rawH, 360 - rawH);
  return { deltaE2000: de00, deltaL: dL, deltaC: dC, deltaH: dH };
}

export function buildGiaColorDescription({
  grade,
  optionalModifier = null,
  hueName,
  distribution = UNKNOWN_STATE,
  isMountedRange = false,
  upperRangeGrade = null,
  dataset = FANCY_DIAMOND_DATASET,
}) {
  const hueSpec = dataset.findHue(hueName);
  const validGrades = hueSpec?.validGrades ?? ALL_9_GIA_GRADES;
  const cleanGrade = String(grade ?? '').trim() || UNKNOWN_STATE;
  const rawMod = String(optionalModifier ?? '').trim();
  const cleanModifier = (rawMod && rawMod.toLowerCase() !== 'none' && rawMod !== UNKNOWN_STATE) ? rawMod : null;
  const cleanDistribution = String(distribution ?? '').trim() || UNKNOWN_STATE;

  const notes = [];
  const isUnknownGrade = cleanGrade === UNKNOWN_STATE;
  const validForHue = isUnknownGrade || validGrades.some(g => g.toLowerCase() === cleanGrade.toLowerCase());

  if (!validForHue && hueSpec) {
    if (hueSpec.validGrades === FANCY_ONLY_GRADES) {
      notes.push(`GIA assigns 'Fancy' only for ${hueSpec.name} diamonds (${hueSpec.dzTransition}).`);
    } else {
      notes.push(`'${cleanGrade}' is outside standard GIA Fancy grades for ${hueSpec.name}. Valid GIA grades: ${hueSpec.validGrades.join(', ')}. ${hueSpec.dzTransition}`);
    }
  }

  if (hueSpec && cleanModifier) {
    const hLow = hueSpec.name.toLowerCase();
    const mLow = cleanModifier.toLowerCase();
    if (hLow === 'white' || hLow === 'black') {
      notes.push(`GIA typically reports opalescent white and opaque black diamonds simply as 'Fancy ${hLow}' without secondary hue modifiers.`);
    }
    if ((mLow === 'brownish' || mLow === 'brown') && hueSpec.warmth.startsWith('Cool')) {
      notes.push(`Cool hues (${hueSpec.name}) typically consolidate toward Grayish/Gray at low saturation rather than Brownish.`);
    }
    if ((mLow === 'grayish' || mLow === 'gray') && (hLow === 'red' || hLow === 'orange')) {
      notes.push('Warm red/orange hues typically shift toward Pink or Brownish/Brown at lower saturation.');
    }
    if (hLow.includes(mLow.replace(/ish$/, ''))) {
      notes.push(`Modifier '${cleanModifier}' overlaps with hue '${hueSpec.name}'; avoid duplicating the same color family.`);
    }
  }

  const hueLower = String(hueName ?? '').trim().toLowerCase();
  const hasUpper = Boolean(isMountedRange && upperRangeGrade && upperRangeGrade.trim() && upperRangeGrade !== UNKNOWN_STATE && upperRangeGrade !== cleanGrade);
  const gradePart = isUnknownGrade
    ? '[Grade not examined]'
    : hasUpper
      ? `${cleanGrade} to ${upperRangeGrade}`
      : cleanGrade;
  if (isMountedRange) {
    notes.push('Mounted colored diamonds are reported as a grade range (e.g., Fancy Light to Fancy) because settings affect light return.');
  }

  const parts = [gradePart];
  if (cleanModifier) parts.push(cleanModifier.toLowerCase());
  parts.push(hueLower);
  const formattedDescription = parts.join(' ');

  const hueTokens = hueLower.split(/[\s-]+/).filter(Boolean);
  const dominantHue = hueTokens.length ? capFirst(hueTokens.at(-1)) : hueName;
  const modSet = new Set();
  const modifyingComponents = [];
  if (cleanModifier) {
    modSet.add(cleanModifier.toLowerCase());
    modifyingComponents.push(cleanModifier);
  }
  if (hueTokens.length > 1) {
    for (const tok of hueTokens.slice(0, -1)) {
      const c = capFirst(tok);
      if (!modSet.has(c.toLowerCase())) {
        modSet.add(c.toLowerCase());
        modifyingComponents.push(c);
      }
    }
  }

  if (hueSpec && hueTokens.length > 1) {
    notes.push(`In GIA colored diamond nomenclature, the final term ('${dominantHue}') is always the dominant color.`);
  }
  if (cleanDistribution !== UNKNOWN_STATE) {
    notes.push(`Color distribution (${cleanDistribution}) is reported separately from the Fancy grade.`);
  }
  notes.push('Educational description aid only — official grades require face-up visual comparison against physical masterstones in a standardized daylight box.');

  const swatchHex = hueSpec?.swatchHex ?? '#90A4AE';
  const perceptual = perceptualPointFor(swatchHex, isUnknownGrade ? 'Fancy' : cleanGrade, cleanModifier);

  return {
    formattedDescription,
    dominantHue,
    modifyingComponents,
    gradeTerm: hasUpper ? `${cleanGrade} to ${upperRangeGrade}` : cleanGrade,
    colorDistribution: cleanDistribution,
    isValidForHue: validForHue,
    guidanceNotes: notes,
    swatchHex,
    perceptual,
  };
}

export function interpretColorDescription(rawInput, systemId = 'GiaDiamond', dataset = FANCY_DIAMOND_DATASET) {
  const trimmed = String(rawInput ?? '').trim();
  if (!trimmed) {
    return {
      rawInput,
      system: systemId,
      recognizedGrade: null,
      dominantHue: null,
      modifiers: [],
      matchedHueSpec: null,
      interpretationSummary: 'Enter a color description to inspect its grade, dominant hue, and modifying components.',
      warnings: [],
      giaEquivalenceNote: null,
    };
  }
  return systemId === 'GemewizardShorthand'
    ? interpretGemewizard(dataset, trimmed)
    : interpretGia(dataset, trimmed);
}

function interpretGia(dataset, input) {
  const warnings = [];
  if (/\b(sl|st)[a-z][A-Z]\b/.test(input) || /\b[A-Z]{2}\/[A-Z]{2}\b/.test(input)) {
    warnings.push('Input contains Gemewizard shorthand (e.g., slpP, stpR, GY/YG). Switch to Gemewizard Shorthand mode to decode it; GIA colored diamond reports do not use this shorthand.');
  }
  if (/\b(slightly|strongly|very strongly|moderately)\b/i.test(input)) {
    warnings.push("Words like 'slightly' or 'strongly' belong to colored-gemstone or Gemewizard descriptions, not official GIA colored diamond report nomenclature.");
  }
  if (/\b(olive|canary|champagne|cognac|peacock|chocolate)\b/i.test(input)) {
    warnings.push('Commercial/historical trade term detected (e.g., canary, champagne, olive). GIA reports use its 27-hue circle + Pink/Brown/Gray/White/Black terms.');
  }

  let remainder = input.toLowerCase().replace(/\s+/g, ' ');
  let detectedGrade = null;
  for (const grade of ORDERED_GRADES_FOR_PARSING) {
    const gLow = grade.toLowerCase();
    if (remainder === gLow || remainder.startsWith(`${gLow} `)) {
      detectedGrade = grade;
      remainder = remainder.slice(gLow.length).trim();
      break;
    }
  }

  if (detectedGrade && remainder.startsWith('to ')) {
    const afterTo = remainder.slice(3).trim();
    for (const grade of ORDERED_GRADES_FOR_PARSING) {
      const gLow = grade.toLowerCase();
      if (afterTo.startsWith(`${gLow} `)) {
        detectedGrade = `${detectedGrade} to ${grade}`;
        remainder = afterTo.slice(gLow.length).trim();
        break;
      }
    }
  }

  const matchedModifiers = [];
  let matchedHue = dataset.findHue(remainder);

  if (!matchedHue && remainder) {
    const words = remainder.split(' ');
    while (words.length > 1 && !matchedHue) {
      matchedHue = dataset.findHue(words.join(' '));
      if (matchedHue) break;
      const first = words[0];
      if (GIA_MODIFIER_WORDS.has(first) || first.endsWith('ish') || first.includes('-')) {
        matchedModifiers.push(capFirst(first));
        words.shift();
        matchedHue = dataset.findHue(words.join(' '));
      } else {
        break;
      }
    }
    if (!matchedHue && words.length) {
      const lastWord = words.at(-1);
      if (lastWord.includes('-')) {
        const parts = lastWord.split('-');
        if (parts.length === 2) {
          matchedModifiers.push(capFirst(parts[0]));
          matchedHue = dataset.findHue(parts[1]);
        }
      } else {
        matchedHue = dataset.findHue(lastWord);
        if (matchedHue && words.length > 1) {
          words.slice(0, -1).forEach(w => matchedModifiers.push(capFirst(w)));
        }
      }
    }
  }

  const dominantHue = matchedHue
    ? capFirst(matchedHue.name.split(/[\s-]+/).at(-1))
    : (() => {
      const last = remainder.split(/[\s-]+/).filter(Boolean).at(-1);
      return last ? capFirst(last) : null;
    })();

  const allModifiers = [...matchedModifiers];
  if (matchedHue) {
    const internal = matchedHue.name.split(/[\s-]+/).slice(0, -1);
    for (const token of internal) {
      const clean = capFirst(token);
      if (!allModifiers.some(m => m.toLowerCase() === clean.toLowerCase())) {
        allModifiers.push(clean);
      }
    }
  }

  const singleGrade = detectedGrade ? detectedGrade.split(' to ')[0] : null;
  if (singleGrade && matchedHue && !matchedHue.validGrades.some(g => g.toLowerCase() === singleGrade.toLowerCase())) {
    warnings.push(`'${singleGrade}' is not a standard GIA Fancy grade for ${matchedHue.name} (${matchedHue.dzTransition}).`);
  }

  let summary = `${detectedGrade || 'No GIA Fancy grade specified'} · Dominant: ${dominantHue || UNKNOWN_STATE}`;
  if (allModifiers.length) summary += ` · Modifiers: ${allModifiers.join(', ')}`;
  if (matchedHue) summary += ` (${matchedHue.category})`;

  return {
    rawInput: input,
    system: 'GiaDiamond',
    recognizedGrade: detectedGrade,
    dominantHue,
    modifiers: allModifiers,
    matchedHueSpec: matchedHue,
    interpretationSummary: summary,
    warnings,
    giaEquivalenceNote: matchedHue?.lowSatConsolidation ?? null,
  };
}

function interpretGemewizard(dataset, input) {
  const warnings = [
    'Gemewizard Diamond Mode shorthand is a commercial communication system and MUST be kept separate from official GIA colored diamond report terminology.',
  ];
  const lower = input.toLowerCase().replace(/\s+/g, ' ');
  let detectedGrade = null;
  let rest = input;
  for (const g of ORDERED_GRADES_FOR_PARSING) {
    if (lower.startsWith(`${g.toLowerCase()} `) || lower === g.toLowerCase()) {
      detectedGrade = g;
      rest = input.slice(g.length).trim();
      break;
    }
  }
  if (detectedGrade && ['faint', 'very light', 'fancy deep'].includes(detectedGrade.toLowerCase())) {
    warnings.push(`Gemewizard Diamond Mode help sheet lists 6 fancy grades (Light, Fancy Light, Fancy, Fancy Intense, Fancy Vivid, Fancy Dark); '${detectedGrade}' is an extended or GIA grade.`);
  }

  const equalMatch = /\b([ROYGBVP])([ROYGBVP])\/([ROYGBVP])([ROYGBVP])\b/.exec(rest);
  if (equalMatch) {
    const c1 = GEMEWIZARD_HUE_CODES[equalMatch[1]] || equalMatch[1];
    const c2 = GEMEWIZARD_HUE_CODES[equalMatch[2]] || equalMatch[2];
    return {
      rawInput: input,
      system: 'GemewizardShorthand',
      recognizedGrade: detectedGrade,
      dominantHue: `Equal ${c1} / ${c2}`,
      modifiers: [`Equal dual-hue notation (${equalMatch[0]})`],
      matchedHueSpec: null,
      interpretationSummary: `${detectedGrade || 'Grade unspecified'} · Equal amounts of ${c1} and ${c2} (${equalMatch[0]}).`,
      warnings,
      giaEquivalenceNote: 'In GIA nomenclature there is no equal dual-hue shorthand: the final hue is always dominant (e.g., Green-Yellow = yellow dominant; Yellow-Green = green dominant).',
    };
  }

  const shortMatch = /\b(sl|st)([roygbvpknc])([ROYGBVP])\b/.exec(rest);
  if (shortMatch) {
    const strength = shortMatch[1] === 'sl' ? 'slightly' : 'strongly';
    const modWord = GEMEWIZARD_MODIFIER_CHAR[shortMatch[2]] || shortMatch[2];
    const domCode = shortMatch[3];
    const domName = domCode === 'P'
      ? (shortMatch[2] === 'p' && strength === 'slightly' ? 'Pink' : 'Pink / Purple')
      : (GEMEWIZARD_HUE_CODES[domCode] || domCode);
    const giaHint = strength === 'strongly'
      ? "GIA expresses strong modifying hues via hyphenation (e.g., Purple-Red) without the word 'strongly'."
      : "GIA uses the '-ish' modifier directly (e.g., Purplish Pink) without the word 'slightly'.";
    return {
      rawInput: input,
      system: 'GemewizardShorthand',
      recognizedGrade: detectedGrade,
      dominantHue: domName,
      modifiers: [`${strength} ${modWord}`],
      matchedHueSpec: dataset.findHue(domName.split(' /')[0]),
      interpretationSummary: `${detectedGrade || 'Grade unspecified'} · ${strength} ${modWord} ${domName} (${shortMatch[0]}).`,
      warnings,
      giaEquivalenceNote: giaHint,
    };
  }

  const tokens = rest.split(/\s+/).filter(Boolean);
  return {
    rawInput: input,
    system: 'GemewizardShorthand',
    recognizedGrade: detectedGrade,
    dominantHue: tokens.length ? capFirst(tokens.at(-1)) : null,
    modifiers: tokens.slice(0, -1),
    matchedHueSpec: dataset.findHue(rest),
    interpretationSummary: `${detectedGrade || 'Grade unspecified'} · ${rest} (Gemewizard descriptive format).`,
    warnings,
    giaEquivalenceNote: "Confirm hue and grade independently against GIA's 27-hue circle and 9 Fancy-grade terms before citing as a GIA grade.",
  };
}

export function compareFancyColors(left, right, dataset = FANCY_DIAMOND_DATASET) {
  const leftBuilt = buildGiaColorDescription({
    grade: left.grade,
    optionalModifier: left.modifier,
    hueName: left.hueName,
    dataset,
  });
  const rightBuilt = buildGiaColorDescription({
    grade: right.grade,
    optionalModifier: right.modifier,
    hueName: right.hueName,
    dataset,
  });
  const leftHue = dataset.findHue(left.hueName);
  const rightHue = dataset.findHue(right.hueName);

  let hueStepDistance = null;
  if (leftHue && rightHue && !leftHue.isSpecial && !rightHue.isSpecial) {
    const raw = Math.abs(leftHue.wheelOrder - rightHue.wheelOrder);
    hueStepDistance = Math.min(raw, 27 - raw);
  }

  const lRank = gradeRank(left.grade);
  const rRank = gradeRank(right.grade);
  const gradeRankDelta = (lRank != null && rRank != null) ? rRank - lRank : null;
  const sameWarmthFamily = Boolean(leftHue && rightHue && leftHue.warmth === rightHue.warmth);

  const keyDifferences = [];
  if (leftBuilt.formattedDescription.toLowerCase() === rightBuilt.formattedDescription.toLowerCase()) {
    keyDifferences.push('Both specimens share the same verbal GIA color description; visual comparison still depends on exact position within the color-space volume and cut geometry.');
  } else {
    keyDifferences.push(`Left: ${leftBuilt.formattedDescription} (dominant: ${leftBuilt.dominantHue}) vs. Right: ${rightBuilt.formattedDescription} (dominant: ${rightBuilt.dominantHue}).`);
  }

  if (hueStepDistance !== null) {
    if (hueStepDistance === 0) keyDifferences.push(`Same position on GIA's 27-hue circle (${leftHue.name}).`);
    else if (hueStepDistance === 1) keyDifferences.push("Adjacent hues on GIA's 27-hue circle (1 step apart).");
    else keyDifferences.push(`Separated by ${hueStepDistance} steps around GIA's 27-hue circle (~${Math.trunc(hueStepDistance * 360 / 27)}°).`);
  } else if (leftHue && rightHue && (leftHue.isSpecial || rightHue.isSpecial)) {
    const sp = [leftHue.isSpecial ? leftHue.name : null, rightHue.isSpecial ? rightHue.name : null].filter(Boolean);
    keyDifferences.push(`Includes special GIA appearance category (${sp.join(' & ')}).`);
  }

  if (leftHue && rightHue && leftHue.validGrades.length !== rightHue.validGrades.length) {
    keyDifferences.push(`Asymmetrical grade spaces: ${leftHue.name} supports ${leftHue.validGrades.length} Fancy grades (${leftHue.validGrades[0]}–${leftHue.validGrades.at(-1)}), whereas ${rightHue.name} supports ${rightHue.validGrades.length} (${rightHue.validGrades[0]}–${rightHue.validGrades.at(-1)}).`);
  }

  if ((leftHue?.dominantFamily === 'Yellow' && rightHue?.dominantFamily === 'Blue') ||
      (leftHue?.dominantFamily === 'Blue' && rightHue?.dominantFamily === 'Yellow')) {
    keyDifferences.push('Saturation asymmetry (King 1994 Fig. 22): natural blue diamonds span less than 1/3 the saturation range of yellow diamonds, so a Fancy blue requires far lower visual saturation than a Fancy yellow.');
  }

  if ((left.modifier || null) !== (right.modifier || null)) {
    keyDifferences.push(`Modifier contrast: '${left.modifier || 'None'}' vs. '${right.modifier || 'None'}' (grayish/brownish modifiers reduce purity/saturation relative to straight hues).`);
  }

  if (left.diamondType && right.diamondType && left.diamondType !== UNKNOWN_STATE && right.diamondType !== UNKNOWN_STATE && left.diamondType !== right.diamondType) {
    keyDifferences.push(`Diamond type contrast: ${left.diamondType} vs. ${right.diamondType} — different atomic defect structures and screening profiles.`);
  }

  const leftPerceptual = perceptualPointFor(leftBuilt.swatchHex, left.grade, left.modifier);
  const rightPerceptual = perceptualPointFor(rightBuilt.swatchHex, right.grade, right.modifier);
  const perceptualDelta = comparePerceptualPoints(leftPerceptual, rightPerceptual);

  return {
    left,
    right,
    leftBuilt,
    rightBuilt,
    hueStepDistance,
    gradeRankDelta,
    sameWarmthFamily,
    keyDifferences,
    leftPerceptual,
    rightPerceptual,
    perceptualDelta,
  };
}

export const FANCY_COMPARISON_PRESETS = [
  {
    id: 'hope-blue-heart',
    name: 'Hope vs. Blue Heart (G&G 2003)',
    left: { title: 'The Hope Diamond (45.52 ct)', grade: 'Fancy Deep', modifier: 'Grayish', hueName: 'Blue', diamondType: 'Type IIb', notes: 'Strong orange-red SWUV phosphorescence; grayish modifier lowers saturation vs. Blue Heart.' },
    right: { title: 'The Blue Heart (30.62 ct)', grade: 'Fancy Deep', modifier: null, hueName: 'Blue', diamondType: 'Type IIb', notes: 'Pure Fancy Deep blue without grayish modifier; higher visual saturation.' },
  },
  {
    id: 'blue-heart-eternity',
    name: 'Blue Heart vs. Heart of Eternity',
    left: { title: 'The Blue Heart (30.62 ct)', grade: 'Fancy Deep', modifier: null, hueName: 'Blue', diamondType: 'Type IIb', notes: 'Medium-to-dark tone with strong saturation (Fancy Deep).' },
    right: { title: 'Heart of Eternity (27.64 ct)', grade: 'Fancy Vivid', modifier: null, hueName: 'Blue', diamondType: 'Type IIb', notes: 'Lighter tone with maximum saturation (Fancy Vivid — ~1% of King 1998 blue study).' },
  },
  {
    id: 'yellow-vs-blue',
    name: 'Yellow vs. Blue Grade Space',
    left: { title: 'Fancy Yellow (Cape Type Ia)', grade: 'Fancy', modifier: null, hueName: 'Yellow', diamondType: 'Type IaAB', notes: 'Requires saturation above Z masterstone; wide saturation space.' },
    right: { title: 'Fancy Blue (Boron Type IIb)', grade: 'Fancy', modifier: null, hueName: 'Blue', diamondType: 'Type IIb', notes: 'No D–Z range; <1/3 the saturation width of yellow (King 1994 Fig. 22).' },
  },
  {
    id: 'argyle-vs-golconda',
    name: 'Argyle Type Ia vs. Golconda Type IIa Pink',
    left: { title: 'Argyle Purplish Pink', grade: 'Fancy Intense', modifier: 'Purplish', hueName: 'Pink', diamondType: 'Type IaAB', notes: '78% of King 2002 pinks are Type I; color often concentrated in parallel pink graining.' },
    right: { title: 'Steinmetz / Golconda Pink', grade: 'Fancy Vivid', modifier: null, hueName: 'Pink', diamondType: 'Type IIa', notes: '22% of King 2002 pinks are Type II; typically more evenly distributed color.' },
  },
  {
    id: 'chameleon-pair',
    name: 'Classic vs. Reverse Chameleon',
    left: { title: 'Classic Chameleon (Room Temp)', grade: 'Fancy Dark', modifier: 'Grayish', hueName: 'Yellowish Green', diamondType: 'Type IaA', notes: '31/39 in Hainschwang 2005; shifts to intense yellow on heating (~150°C) or dark storage.' },
    right: { title: 'Reverse Chameleon (Room Temp)', grade: 'Light', modifier: null, hueName: 'Yellow', diamondType: 'Type IaB', notes: '8/39 in Hainschwang 2005; shifts to greener yellow on heating only (not photochromic).' },
  },
];
