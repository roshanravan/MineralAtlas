/**
 * MineralAtlas Web — Gemstone Weight Estimator Engine (Full Android Parity)
 * Exact read-only port of:
 *   - `WeightEstimator.kt`
 *   - `WeightDiagrams.kt`
 *   - `GemCalculations.kt`
 *   - `ProfessionalWeightScreen.kt`
 *   - `res/raw/estimator_gems_v1.txt` (138 gemstone materials)
 * from MineralAtlas Android v1.8.2 (Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

export const WEIGHT_REFERENCE_VERSION = 1;
export const CARMONA_URL = 'https://www.gia.edu/gems-gemology/fall-1998-estimating-weights-mounted-stones-carmona';

export const ESTIMATE_NOTE =
  'Estimated weight based on dimensions, specific gravity and the selected calculation model. ' +
  'Actual weight may differ due to cutting proportions, inclusions, cavities, girdle thickness and other physical characteristics.';

export const OUTLINES = [
  'Round', 'Oval', 'Cushion', 'Rectangle', 'Square', 'Pear', 'Marquise',
  'Heart', 'Triangle', 'Octagon', 'Hexagon', 'Kite', 'Shield', 'Custom',
];

export const CUT_STYLES = [
  'Brilliant', 'Step', 'Mixed', 'Historic', 'Cabochon', 'Bead', 'Pearl', 'Other',
];

export const WEIGHT_METHODS = {
  Published: {
    id: 'Published',
    label: 'Carmona empirical coefficient',
    correctionMin: -25.0,
    correctionMax: 40.0,
    hasCorrection: true,
  },
  AppraisalCabochon: {
    id: 'AppraisalCabochon',
    label: 'GIA appraisal cabochon coefficient',
    correctionMin: 0.0,
    correctionMax: 6.0,
    hasCorrection: true,
  },
  AppraisalDiamond: {
    id: 'AppraisalDiamond',
    label: 'GIA appraisal diamond coefficient',
    correctionMin: 0.0,
    correctionMax: 10.0,
    hasCorrection: true,
  },
  Sphere: {
    id: 'Sphere',
    label: 'Spherical volume approximation',
    correctionMin: 0.0,
    correctionMax: 0.0,
    hasCorrection: false,
  },
  Ellipsoid: {
    id: 'Ellipsoid',
    label: 'Ellipsoidal volume approximation',
    correctionMin: 0.0,
    correctionMax: 0.0,
    hasCorrection: false,
  },
  Unverified: {
    id: 'Unverified',
    label: 'Calculation method unverified',
    correctionMin: 0.0,
    correctionMax: 0.0,
    hasCorrection: false,
  },
};

export const WEIGHT_METHOD_SOURCES = {
  Published: {
    title: 'Estimating Weights of Mounted Colored Stones',
    author: 'Charles I. Carmona',
    date: 'Fall 1998',
    url: CARMONA_URL,
    applies: 'Outline coefficients and profile-adjustment method',
    verification: 'Published empirical model',
    limitations: 'Calibrated stones and specified outlines. Outline and profile departures require judgment.',
  },
  AppraisalCabochon: {
    title: 'Gems and Jewelry Appraising · Weight Estimation Formulas, p. 176',
    author: 'GIA formula reproduced in the appraisal reference',
    date: '1988',
    url: '',
    applies: 'Single domes. Separate normal and shallow coefficients.',
    verification: 'Published empirical model',
    limitations: 'Manual bulge correction is capped at 6%. Double domes and sugarloaf profiles are excluded.',
  },
  AppraisalDiamond: {
    title: 'Gems and Jewelry Appraising · Weight Estimation Formulas, p. 176',
    author: 'GIA formula reproduced in the appraisal reference',
    date: '1988',
    url: '',
    applies: 'Round and oval diamond. Diameter is averaged for ovals.',
    verification: 'Published empirical model',
    limitations: 'Baseline represents a thin-to-medium girdle. The supplied thicker-girdle bands are +2–4% and +5–10%.',
  },
  Sphere: {
    title: 'Sphere and ellipsoid volume',
    author: 'OpenStax',
    date: '2016',
    url: 'https://openstax.org/books/calculus-volume-3/pages/5-5-triple-integrals-in-cylindrical-and-spherical-coordinates',
    applies: 'Sphere V = πD³/6. Uniform density and SG-to-density convention for mass.',
    verification: 'Approximate geometric model',
    limitations: 'Smooth solid sphere. Drill holes, shape departures, cavities and uneven density are excluded from the volume model.',
  },
  Ellipsoid: {
    title: 'Volume under changes of variables',
    author: 'OpenStax',
    date: '2016',
    url: 'https://openstax.org/books/calculus-volume-3/pages/5-7-change-of-variables-in-multiple-integrals',
    applies: 'Ellipsoid V = πLWD/6 using three full axis lengths.',
    verification: 'Approximate geometric model',
    limitations: 'Smooth solid ellipsoid with uniform density. Irregular and hollow pearls need a different model.',
  },
};

export const GEM_MATERIALS = {
  Natural: 'Natural mineral or gem material',
  Synthetic: 'Laboratory-grown material',
  Organic: 'Organic material',
  Biogenic: 'Biogenic material',
  Amorphous: 'Amorphous material',
  Aggregate: 'Rock or mineral aggregate',
  Composite: 'Composite material',
};

// Profile options matching WeightDiagrams.kt & ProfessionalWeightScreen.kt
export const GIRDLE_OPTIONS = [
  'Unknown', 'Extremely Thin', 'Very Thin', 'Thin', 'Medium',
  'Slightly Thick', 'Thick', 'Very Thick', 'Extremely Thick',
];
export const BULGE_OPTIONS = ['Unknown', 'None', 'Marginal', 'Slight', 'Noticeable', 'Obvious', 'Extreme'];
export const CROWN_OPTIONS = ['Unknown', 'Shallow', 'Normal', 'High'];
export const CULET_OPTIONS = ['Unknown', 'Pointed', 'Small', 'Broad'];
export const DOME_OPTIONS = ['Unknown', 'Low', 'Medium', 'High'];
export const BASE_OPTIONS = ['Unknown', 'Flat', 'Convex'];

// All 43 EstimatorCut entries in exact Android order
const RAW_CUTS = [
  ['Round', 'Round brilliant', 'Round', 'Brilliant', 0.00200, 'Published'],
  ['Oval', 'Oval brilliant', 'Oval', 'Brilliant', 0.00210, 'Published'],
  ['Cushion', 'Cushion brilliant', 'Cushion', 'Brilliant', 0.00235, 'Published'],
  ['SquareCushion', 'Square cushion', 'Cushion', 'Brilliant', 0.00235, 'Published'],
  ['ElongatedCushion', 'Elongated cushion brilliant', 'Cushion', 'Brilliant', 0.00235, 'Published'],
  ['Emerald', 'Rectangular emerald cut', 'Octagon', 'Step', 0.00270, 'Published'],
  ['Asscher', 'Asscher cut', 'Octagon', 'Step', null, 'Unverified'],
  ['Radiant', 'Rectangular radiant', 'Octagon', 'Mixed', 0.00260, 'Published'],
  ['Princess', 'Rectangular princess with keel', 'Rectangle', 'Brilliant', 0.00290, 'Published'],
  ['Pear', 'Pear shape', 'Pear', 'Brilliant', 0.00200, 'Published'],
  ['Marquise', 'Marquise', 'Marquise', 'Brilliant', null, 'Unverified'],
  ['Heart', 'Heart with medium cleft', 'Heart', 'Brilliant', 0.00195, 'Published'],
  ['Trillion', 'Trillion', 'Triangle', 'Brilliant', null, 'Unverified'],
  ['Trilliant', 'Trilliant', 'Triangle', 'Brilliant', null, 'Unverified'],
  ['Baguette', 'Straight baguette', 'Rectangle', 'Step', null, 'Unverified'],
  ['TaperedBaguette', 'Tapered baguette', 'Rectangle', 'Step', null, 'Unverified'],
  ['SquareStep', 'Square step cut', 'Square', 'Step', 0.00250, 'Published'],
  ['RectangleStep', 'Rectangular step cut with keel', 'Rectangle', 'Step', 0.00300, 'Published'],
  ['Octagonal', 'Octagonal cut', 'Octagon', 'Mixed', null, 'Unverified'],
  ['Hexagonal', 'Hexagonal cut', 'Hexagon', 'Mixed', null, 'Unverified'],
  ['Kite', 'Kite cut', 'Kite', 'Mixed', null, 'Unverified'],
  ['Shield', 'Shield cut', 'Shield', 'Mixed', null, 'Unverified'],
  ['OldEuropean', 'Old European cut', 'Round', 'Historic', null, 'Unverified'],
  ['OldMine', 'Old Mine cut', 'Cushion', 'Historic', null, 'Unverified'],
  ['Transitional', 'Transitional cut', 'Round', 'Historic', null, 'Unverified'],
  ['Single', 'Single cut', 'Round', 'Historic', null, 'Unverified'],
  ['Rose', 'Rose cut', 'Round', 'Historic', null, 'Unverified'],
  ['DoubleRose', 'Double rose cut', 'Round', 'Historic', null, 'Unverified'],
  ['Briolette', 'Briolette', 'Pear', 'Historic', null, 'Unverified'],
  ['RoundCab', 'Round cabochon', 'Round', 'Cabochon', 0.00270, 'Published'],
  ['OvalCab', 'Oval cabochon', 'Oval', 'Cabochon', 0.00270, 'Published'],
  ['Sugarloaf', 'Sugarloaf cabochon', 'Cushion', 'Cabochon', null, 'Unverified'],
  ['DoubleCab', 'Double cabochon', 'Oval', 'Cabochon', null, 'Unverified'],
  ['Bead', 'Spherical bead', 'Round', 'Bead', null, 'Sphere'],
  ['Pearl', 'Spherical pearl', 'Round', 'Pearl', null, 'Sphere'],
  ['OvalPearl', 'Oval pearl', 'Oval', 'Pearl', null, 'Ellipsoid'],
  ['Custom', 'Other or custom shape', 'Custom', 'Other', null, 'Unverified'],
  ['DiamondRound', 'Diamond round brilliant', 'Round', 'Brilliant', 0.00610, 'AppraisalDiamond'],
  ['DiamondOval', 'Diamond oval brilliant', 'Oval', 'Brilliant', 0.00620, 'AppraisalDiamond'],
  ['AppraisalRoundCab', 'Round cabochon · GIA appraisal', 'Round', 'Cabochon', 0.00260, 'AppraisalCabochon'],
  ['AppraisalOvalCab', 'Oval cabochon · GIA appraisal', 'Oval', 'Cabochon', 0.00260, 'AppraisalCabochon'],
  ['ShallowRoundCab', 'Shallow round cabochon · GIA appraisal', 'Round', 'Cabochon', 0.00290, 'AppraisalCabochon'],
  ['ShallowOvalCab', 'Shallow oval cabochon · GIA appraisal', 'Oval', 'Cabochon', 0.00290, 'AppraisalCabochon'],
];

const FACETED_STYLES = new Set(['Brilliant', 'Step', 'Mixed', 'Historic']);

export const ESTIMATOR_CUTS = RAW_CUTS.map(([id, label, outline, style, coefficient, method]) => ({
  id,
  label,
  outline,
  style,
  coefficient,
  method,
  diameterBased: outline === 'Round',
  faceted: FACETED_STYLES.has(style),
}));

export function getCutById(id) {
  return ESTIMATOR_CUTS.find(c => c.id === id) || ESTIMATOR_CUTS[0];
}

export function defaultReverseProportions(cut) {
  if (cut.method === 'Sphere') return { ratio: 1.0, depthPercent: 100.0 };
  if (cut.diameterBased && cut.id === 'ShallowRoundCab') return { ratio: 1.0, depthPercent: 35.0 };
  if (cut.diameterBased && cut.style === 'Cabochon') return { ratio: 1.0, depthPercent: 50.0 };
  if (cut.diameterBased) return { ratio: 1.0, depthPercent: 60.0 };
  if (cut.id === 'ShallowOvalCab') return { ratio: 1.25, depthPercent: 35.0 };
  if (cut.style === 'Cabochon') return { ratio: 1.25, depthPercent: 50.0 };
  if (cut.id === 'OvalPearl') return { ratio: 1.25, depthPercent: 100.0 };
  if (cut.outline === 'Square' || cut.id === 'SquareCushion') return { ratio: 1.0, depthPercent: 65.0 };
  if (cut.id === 'Princess') return { ratio: 1.0, depthPercent: 70.0 };
  if (cut.id === 'Heart') return { ratio: 1.0, depthPercent: 60.0 };
  if (cut.id === 'Pear') return { ratio: 1.50, depthPercent: 60.0 };
  if (cut.id === 'Cushion') return { ratio: 1.20, depthPercent: 65.0 };
  if (cut.id === 'ElongatedCushion') return { ratio: 1.30, depthPercent: 65.0 };
  if (cut.id === 'Emerald' || cut.id === 'Radiant' || cut.id === 'RectangleStep') return { ratio: 1.33, depthPercent: 65.0 };
  if (cut.id === 'Oval' || cut.id === 'DiamondOval') return { ratio: 1.33, depthPercent: 60.0 };
  return { ratio: 1.25, depthPercent: 60.0 };
}

// Exact 138-entry catalog from app/src/main/res/raw/estimator_gems_v1.txt
const ESTIMATOR_GEMS_RAW = `Agate|Quartz|Agate|Aggregate|-|-|-|-|-|-
Alexandrite|Chrysoberyl|Alexandrite|Natural|3.73|3.73|https://www.gia.edu/alexandrite|GIA Gem Encyclopedia: Alexandrite|Gemological Institute of America|Nominal published reference for this gem material.
Almandine|Almandine|-|Natural|-|-|-|-|-|-
Amazonite|Microcline|Amazonite|Natural|-|-|-|-|-|-
Amber|-|-|Organic|1.08|1.08|https://www.gia.edu/amber|GIA Gem Encyclopedia: Amber|Gemological Institute of America|Nominal published reference for this gem material.
Amethyst|Quartz|Amethyst|Natural|2.66|2.66|https://www.gia.edu/amethyst|GIA Gem Encyclopedia: Amethyst|Gemological Institute of America|Nominal published reference for this gem material.
Ametrine|Quartz|Ametrine|Natural|2.64|2.69|https://www.gia.edu/ametrine|GIA Gem Encyclopedia: Ametrine|Gemological Institute of America|Published range or bounds expanded from the reported nominal value and variation.
Andalusite|Andalusite|-|Natural|-|-|-|-|-|-
Andradite|Andradite|-|Natural|-|-|-|-|-|-
Apatite|-|-|Natural|-|-|-|-|-|-
Aquamarine|Beryl|Aquamarine|Natural|2.72|2.72|https://www.gia.edu/aquamarine|GIA Gem Encyclopedia: Aquamarine|Gemological Institute of America|Nominal published reference for this gem material.
Assembled Doublet|-|-|Composite|-|-|-|-|-|-
Axinite|-|-|Natural|-|-|-|-|-|-
Azurite|Azurite|-|Natural|-|-|-|-|-|-
Benitoite|Benitoite|-|Natural|3.65|3.8|https://cms.gia.edu/dam/jcr%3A83c99228-e5e4-4b38-85c0-5df118af2a1c/FA97.pdf#page=21|Benitoite, Table 1|Gems & Gemology|Fall 1997;Measured specimens in the study.
Beryl|Beryl|-|Natural|-|-|-|-|-|-
Bloodstone|Quartz|Bloodstone|Aggregate|-|-|-|-|-|-
Carnelian|Quartz|Carnelian|Aggregate|-|-|-|-|-|-
Cassiterite|Cassiterite|-|Natural|-|-|-|-|-|-
Chalcedony|Quartz|Chalcedony|Aggregate|-|-|-|-|-|-
Charoite|Charoite|-|Natural|-|-|-|-|-|-
Chrome Diopside|Diopside|Chrome Diopside|Natural|-|-|-|-|-|-
Chrysoberyl|Chrysoberyl|-|Natural|-|-|-|-|-|-
Chrysoprase|Quartz|Chrysoprase|Aggregate|-|-|-|-|-|-
Citrine|Quartz|Citrine|Natural|2.64|2.69|https://www.gia.edu/citrine|GIA Gem Encyclopedia: Citrine|Gemological Institute of America|Published range or bounds expanded from the reported nominal value and variation.
Clinohumite|Clinohumite|-|Natural|-|-|-|-|-|-
Color-change Garnet|-|-|Natural|-|-|-|-|-|-
Common Opal|Opal|Common Opal|Amorphous|-|-|-|-|-|-
Coral|-|-|Biogenic|-|-|-|-|-|-
Corundum|Corundum|-|Natural|4.0|4.03|https://www.gia.edu/doc/Winter-2008-Gems-Gemology-Rubies-Sapphire-Winza-Tanzania.pdf|Rubies and Sapphires from Winza|Gems & Gemology|2008;Measured Winza ruby and sapphire samples only.
Cubic Zirconia|-|-|Synthetic|-|-|-|-|-|-
Danburite|Danburite|-|Natural|-|-|-|-|-|-
Datolite|Datolite|-|Natural|-|-|-|-|-|-
Demantoid|Andradite|Demantoid|Natural|3.84|3.84|https://www.gia.edu/doc/WN11.pdf#page=19|Magnetic Susceptibility of Garnet|Gems & Gemology|Winter 2011;Measured specimens in the comparison table. Limited to study samples.
Diamond|Diamond|-|Natural|3.51|3.53|https://www.gia.edu/diamond|GIA Gem Encyclopedia: Diamond|Gemological Institute of America|Published range or bounds expanded from the reported nominal value and variation.
Diaspore|Diaspore|-|Natural|-|-|-|-|-|-
Diopside|Diopside|-|Natural|-|-|-|-|-|-
Dravite|Dravite|-|Natural|-|-|-|-|-|-
Elbaite|Elbaite|-|Natural|-|-|-|-|-|-
Emerald|Beryl|Emerald|Natural|2.72|2.72|https://www.gia.edu/emerald|GIA Gem Encyclopedia: Emerald|Gemological Institute of America|Nominal published reference for this gem material.
Enstatite|Enstatite|-|Natural|-|-|-|-|-|-
Euclase|Euclase|-|Natural|-|-|-|-|-|-
Fire Opal|Opal|Fire Opal|Amorphous|-|-|-|-|-|-
Fluorite|Fluorite|-|Natural|-|-|-|-|-|-
Garnet|-|-|Natural|3.47|4.15|https://www.gia.edu/garnet|GIA Gem Encyclopedia: Garnet|Gemological Institute of America|Published range or bounds expanded from the reported nominal value and variation.
GGG|-|-|Synthetic|-|-|-|-|-|-
Glass|-|-|Amorphous|-|-|-|-|-|-
Goshenite|Beryl|Goshenite|Natural|-|-|-|-|-|-
Grandidierite|Grandidierite|-|Natural|2.91|2.91|https://www.gia.edu/dam/jcr%3Aad496826-dc24-4ade-94c9-5a4944a1e400/Winter-2015-Gems-Gemology.pdf#page=106|Grandidierite comparison, Table 1|Gems & Gemology|Winter 2015;Measured Madagascar rough specimen only.
Grossular|Grossular|-|Natural|-|-|-|-|-|-
Hackmanite|Sodalite|Hackmanite|Natural|-|-|-|-|-|-
Hambergite|Hambergite|-|Natural|-|-|-|-|-|-
Heliodor|Beryl|Heliodor|Natural|2.68|2.74|https://gem-a.com/wp-content/uploads/2023/11/JoG-34-1-LR.pdf#page=31|Table I: gem materials studied by Galileo|The Journal of Gemmology|2014;Comparative reported range in table I.
Hematite|Hematite|-|Natural|-|-|-|-|-|-
Hessonite|Grossular|Hessonite|Natural|3.65|3.65|https://www.gia.edu/doc/WN11.pdf#page=19|Magnetic Susceptibility of Garnet|Gems & Gemology|Winter 2011;Measured specimens in the comparison table. Limited to study samples.
Hiddenite|Spodumene|Hiddenite|Natural|-|-|-|-|-|-
Indicolite|-|-|Natural|-|-|-|-|-|-
Iolite|Cordierite|Iolite|Natural|2.61|2.61|https://www.gia.edu/iolite|GIA Gem Encyclopedia: Iolite|Gemological Institute of America|Nominal published reference for this gem material.
Jadeite|Jadeite|-|Natural|3.34|3.34|https://www.gia.edu/jade|GIA Gem Encyclopedia: Jade|Gemological Institute of America|Nominal published reference for this gem material.
Jasper|Quartz|Jasper|Aggregate|-|-|-|-|-|-
Jeremejevite|Jeremejevite|-|Natural|-|-|-|-|-|-
Jet|-|-|Organic|-|-|-|-|-|-
Kornerupine|Kornerupine|-|Natural|-|-|-|-|-|-
Kunzite|Spodumene|Kunzite|Natural|3.18|3.18|https://www.gia.edu/kunzite|GIA Gem Encyclopedia: Kunzite|Gemological Institute of America|Nominal published reference for this gem material.
Kyanite|Kyanite|-|Natural|-|-|-|-|-|-
Laboratory-grown Diamond|Diamond|Laboratory-grown Diamond|Synthetic|-|-|-|-|-|-
Labradorite|Labradorite|-|Natural|2.7|2.7|https://www.gia.edu/sunstone|GIA Gem Encyclopedia: Sunstone|Gemological Institute of America|Published nominal value for labradorite sunstone. Use for a specimen of comparable composition.
Lapis Lazuli|-|-|Aggregate|-|-|-|-|-|-
Larimar|Pectolite|Larimar|Natural|-|-|-|-|-|-
Malachite|Malachite|-|Natural|-|-|-|-|-|-
Malaya Garnet|-|-|Natural|3.9|3.9|https://www.gia.edu/doc/WN11.pdf#page=19|Magnetic Susceptibility of Garnet|Gems & Gemology|Winter 2011;Measured specimens in the comparison table. Limited to study samples.
Moissanite|Moissanite|-|Synthetic|3.22|3.22|https://www.gia.edu/gems-gemology/winter-1997-synthetic-moissanite-nassau|Synthetic Moissanite: A New Diamond Substitute|Kurt Nassau et al.|Winter 1997;Synthetic material examined in this study.
Moonstone|-|-|Natural|2.58|2.58|https://www.gia.edu/moonstone|GIA Gem Encyclopedia: Moonstone|Gemological Institute of America|Nominal published reference for this gem material.
Morganite|Beryl|Morganite|Natural|2.8|2.91|https://www.gia.edu/morganite|GIA Gem Encyclopedia: Morganite|Gemological Institute of America|Published range or bounds expanded from the reported nominal value and variation.
Musgravite|-|-|Natural|-|-|-|-|-|-
Nephrite|-|-|Aggregate|2.95|2.95|https://www.gia.edu/jade|GIA Gem Encyclopedia: Jade|Gemological Institute of America|Nominal published reference for this gem material.
Obsidian|-|-|Amorphous|-|-|-|-|-|-
Onyx|Quartz|Onyx|Aggregate|-|-|-|-|-|-
Opal|-|-|Amorphous|2.15|2.15|https://www.gia.edu/opal|GIA Gem Encyclopedia: Opal|Gemological Institute of America|GIA nominal SG for general opal. Variety ranges are unavailable here.
Orthoclase|Orthoclase|-|Natural|2.58|2.58|https://www.gia.edu/sunstone|GIA Gem Encyclopedia: Sunstone|Gemological Institute of America|Published nominal value for orthoclase sunstone. Use for an orthoclase specimen of comparable composition.
Painite|Painite|-|Natural|-|-|-|-|-|-
Paraíba Tourmaline|-|-|Natural|-|-|-|-|-|-
Pearl|-|-|Biogenic|2.6|2.85|https://www.gia.edu/pearl|GIA Gem Encyclopedia: Pearl|Gemological Institute of America|Published range or bounds expanded from the reported nominal value and variation.
Peridot|Forsterite|Peridot|Natural|3.34|3.34|https://www.gia.edu/peridot|GIA Gem Encyclopedia: Peridot|Gemological Institute of America|Nominal published reference for this gem material.
Petalite|Petalite|-|Natural|-|-|-|-|-|-
Pezzottaite|Pezzottaite|-|Natural|3.09|3.11|https://www.gia.edu/gems-gemology/winter-2003-pezzottaite-madagascar-laurs|Pezzottaite from Ambatovita, Madagascar|Brendan M. Laurs et al.|Winter 2003;Typical values from the reported material.
Phenakite|Phenakite|-|Natural|-|-|-|-|-|-
Poudretteite|Poudretteite|-|Natural|-|-|-|-|-|-
Prasiolite|Quartz|Prasiolite|Natural|-|-|-|-|-|-
Precious Coral|-|-|Biogenic|2.8|2.8|https://cibjo.org/wp-content/uploads/2024/04/CIBJO-Coral-Blue-Book-2024.pdf#page=9|Coral Blue Book|CIBJO|2024;Approximate value for precious coral in the Corallidae group.
Precious Opal|Opal|Precious Opal|Amorphous|-|-|-|-|-|-
Prehnite|Prehnite|-|Natural|-|-|-|-|-|-
Pyrope|Pyrope|-|Natural|-|-|-|-|-|-
Rainbow Moonstone|Labradorite|Rainbow Moonstone|Natural|-|-|-|-|-|-
Red Beryl|Beryl|Red Beryl|Natural|-|-|-|-|-|-
Rhodochrosite|Rhodochrosite|-|Natural|-|-|-|-|-|-
Rhodolite|-|-|Natural|3.83|3.85|https://www.gia.edu/doc/WN11.pdf#page=19|Magnetic Susceptibility of Garnet|Gems & Gemology|Winter 2011;Measured specimens in the comparison table. Limited to study samples.
Rhodonite|Rhodonite|-|Natural|-|-|-|-|-|-
Rock Crystal|Quartz|Rock Crystal|Natural|-|-|-|-|-|-
Rose Quartz|Quartz|Rose Quartz|Natural|2.64|2.69|https://www.gia.edu/rose-quartz|GIA Gem Encyclopedia: Rose Quartz|Gemological Institute of America|Published range or bounds expanded from the reported nominal value and variation.
Rubellite|-|-|Natural|-|-|-|-|-|-
Ruby|Corundum|Ruby|Natural|3.95|4.05|https://www.gia.edu/ruby|GIA Gem Encyclopedia: Ruby|Gemological Institute of America|Published range or bounds expanded from the reported nominal value and variation.
Rutile|Rutile|-|Natural|-|-|-|-|-|-
Sapphire|Corundum|Sapphire|Natural|4.0|4.0|https://www.gia.edu/sapphire|GIA Gem Encyclopedia: Sapphire|Gemological Institute of America|Nominal published reference for this gem material.
Scapolite|-|-|Natural|-|-|-|-|-|-
Scheelite|Scheelite|-|Natural|-|-|-|-|-|-
Schorl|Schorl|-|Natural|-|-|-|-|-|-
Serendibite|Serendibite|-|Natural|-|-|-|-|-|-
Serpentine|-|-|Natural|-|-|-|-|-|-
Shell|-|-|Biogenic|-|-|-|-|-|-
Sillimanite|Sillimanite|-|Natural|-|-|-|-|-|-
Sinhalite|Sinhalite|-|Natural|-|-|-|-|-|-
Smoky Quartz|Quartz|Smoky Quartz|Natural|-|-|-|-|-|-
Sodalite|Sodalite|-|Natural|-|-|-|-|-|-
Spessartine|Spessartine|-|Natural|-|-|-|-|-|-
Sphalerite|Sphalerite|-|Natural|-|-|-|-|-|-
Sphene (Titanite)|Titanite|Sphene (Titanite)|Natural|-|-|-|-|-|-
Spinel|Spinel|-|Natural|3.6|3.6|https://www.gia.edu/spinel|GIA Gem Encyclopedia: Spinel|Gemological Institute of America|Nominal published reference for this gem material.
Spodumene|Spodumene|-|Natural|-|-|-|-|-|-
Sugilite|Sugilite|-|Natural|-|-|-|-|-|-
Sunstone|-|-|Natural|-|-|-|-|-|-
Synthetic Corundum|Corundum|Synthetic Corundum|Synthetic|3.99|3.99|https://gem-a.com/wp-content/uploads/2023/11/JoG1970_12_4.pdf#page=45|Table of constants of synthetic crystals|The Journal of Gemmology|1970;Reported materials and growth compositions in this table.
Synthetic Emerald|Beryl|Synthetic Emerald|Synthetic|2.65|2.71|https://gem-a.com/wp-content/uploads/2023/11/JoG1970_12_4.pdf#page=45|Table of constants of synthetic crystals|The Journal of Gemmology|1970;Reported materials and growth compositions in this table.
Synthetic Spinel|Spinel|Synthetic Spinel|Synthetic|-|-|-|-|-|-
Taaffeite|-|-|Natural|-|-|-|-|-|-
Tanzanite|Zoisite|Tanzanite|Natural|3.35|3.35|https://www.gia.edu/tanzanite|GIA Gem Encyclopedia: Tanzanite|Gemological Institute of America|Nominal published reference for this gem material.
Tiger’s Eye|Quartz|Tiger’s Eye|Aggregate|-|-|-|-|-|-
Topaz|Topaz|-|Natural|3.53|3.53|https://www.gia.edu/topaz|GIA Gem Encyclopedia: Topaz|Gemological Institute of America|Nominal published reference for this gem material.
Tourmaline|-|-|Natural|3.0|3.26|https://www.gia.edu/tourmaline|GIA Gem Encyclopedia: Tourmaline|Gemological Institute of America|Published range or bounds expanded from the reported nominal value and variation.
Tsavorite|Grossular|Tsavorite|Natural|-|-|-|-|-|-
Turquoise|Turquoise|-|Natural|2.4|2.9|https://www.gia.edu/turquoise|GIA Gem Encyclopedia: Turquoise|Gemological Institute of America|Published range or bounds expanded from the reported nominal value and variation.
Uvarovite|Uvarovite|-|Natural|-|-|-|-|-|-
Verdelite|-|-|Natural|-|-|-|-|-|-
Vesuvianite|Vesuvianite|-|Natural|-|-|-|-|-|-
Watermelon Tourmaline|-|-|Natural|-|-|-|-|-|-
YAG|-|-|Synthetic|4.57|4.57|https://gem-a.com/wp-content/uploads/2023/11/JoG1970_12_4.pdf#page=45|Table of constants of synthetic crystals|The Journal of Gemmology|1970;Reported materials and growth compositions in this table.
Zircon|Zircon|-|Natural|3.9|4.73|https://www.gia.edu/zircon|GIA Gem Encyclopedia: Zircon|Gemological Institute of America|Published range or bounds expanded from the reported nominal value and variation.
Zoisite|Zoisite|-|Natural|-|-|-|-|-|-`;

const GEM_ALIASES = {
  'Rock Crystal': ['clear quartz'],
  'Sphene (Titanite)': ['sphene', 'titanite'],
  'Laboratory-grown Diamond': ['lab diamond', 'synthetic diamond'],
  'Cubic Zirconia': ['CZ'],
  'YAG': ['yttrium aluminium garnet'],
  'GGG': ['gadolinium gallium garnet'],
};

export function normalizeQuery(s) {
  return String(s || '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, ' ')
    .trim();
}

function parseEstimatorGems(rawText) {
  const lines = rawText.split(/\r?\n/).filter(l => l.trim().length > 0);
  const items = lines.map(line => {
    const row = line.split('|');
    const val = idx => (row[idx] === '-' || row[idx] === undefined ? null : row[idx]);
    const low = val(4) !== null ? Number(val(4)) : null;
    const high = val(5) !== null ? Number(val(5)) : null;
    const url = val(6);
    let source = null;
    if (url !== null) {
      const rest = row[9] || '';
      const semi = rest.indexOf(';');
      const date = semi >= 0 ? rest.slice(0, semi) : 'Undated';
      const limitations = semi >= 0 ? rest.slice(semi + 1) : rest;
      source = {
        title: row[7],
        author: row[8],
        date,
        url,
        applies: 'Specific gravity',
        verification: 'Published reference checked',
        limitations,
      };
    }
    const name = row[0];
    const sg = low !== null && high !== null ? { low, high, representative: (low + high) / 2 } : null;
    return {
      name,
      species: val(1),
      variety: val(2),
      material: row[3],
      materialLabel: GEM_MATERIALS[row[3]] || row[3],
      sg,
      source,
      aliases: GEM_ALIASES[name] || [],
    };
  });
  items.sort((a, b) => normalizeQuery(a.name).localeCompare(normalizeQuery(b.name)));
  return items;
}

export const ESTIMATOR_GEMS = parseEstimatorGems(ESTIMATOR_GEMS_RAW);

export function getGemByName(name) {
  if (!name) return null;
  return ESTIMATOR_GEMS.find(g => g.name === name) || null;
}

export function gemMatchesQuery(gem, query) {
  const q = normalizeQuery(query);
  if (!q) return true;
  const fields = [gem.name, gem.species, gem.variety, ...gem.aliases].filter(Boolean);
  return fields.some(f => normalizeQuery(f).includes(q));
}

export function formatInterval(interval) {
  if (!interval) return '';
  if (interval.low === interval.high) return decimal(interval.low, 3);
  return `${decimal(interval.low, 3)}–${decimal(interval.high, 3)}`;
}

// Exact port of GemCalculations.kt `positive` and `decimal`
export function positive(v) {
  return typeof v === 'number' && Number.isFinite(v) && v > 0;
}

export function decimal(value, digits = 6) {
  if (!Number.isFinite(value)) return '0';
  if (value !== 0 && (Math.abs(value) < 0.000001 || Math.abs(value) >= 1e10)) {
    return value.toPrecision(6);
  }
  const s = value.toFixed(digits).replace(/0+$/, '').replace(/\.$/, '');
  return s === '-0' ? '0' : s;
}

// Exact port of ProfessionalWeightScreen.kt `estimateDigits()` (3 significant digits, plain string)
export function estimateDigits(value) {
  if (!Number.isFinite(value) || value === 0) return '0';
  const prec = Number(value.toPrecision(3));
  if (Math.abs(prec) >= 1e-6 && Math.abs(prec) < 1e15) {
    const abs = Math.abs(prec);
    const exp = Math.floor(Math.log10(abs));
    const decPlaces = Math.max(0, 2 - exp);
    return prec.toFixed(decPlaces).replace(/(\.\d*?[1-9])0+$/, '$1').replace(/\.0+$/, '');
  }
  return String(prec);
}

// Exact port of WeightEstimator.kt `parseWeightNumber`
const DECIMAL_INPUT_RE = /^[+-]?(?:[0-9]+(?:[.,][0-9]+)?|[.,][0-9]+)$/;
export function parseWeightNumber(raw) {
  if (raw === null || raw === undefined) return null;
  const trimmed = String(raw).trim();
  if (!DECIMAL_INPUT_RE.test(trimmed)) return null;
  const num = Number(trimmed.replace(',', '.'));
  return Number.isFinite(num) ? num : null;
}

export function formulaLabel(cut) {
  switch (cut.method) {
    case 'Published':
    case 'AppraisalCabochon':
      return `L × W × total depth × SG × ${cut.coefficient} × (1 + adjustment/100)`;
    case 'AppraisalDiamond':
      return `Average diameter² × total depth × ${cut.coefficient} × (1 + adjustment/100)`;
    case 'Sphere':
      return 'π × diameter³ ÷ 6 × SG ÷ 200';
    case 'Ellipsoid':
      return 'π × length × width × depth ÷ 6 × SG ÷ 200';
    default:
      return 'Unavailable';
  }
}

// Exact port of WeightEstimator.kt `estimateWeight`
export function estimateWeight(cut, spec) {
  if (cut.method === 'Unverified') {
    return { valid: false, reason: 'A validated calculation method is unavailable for this cut.' };
  }
  const { length, width, depth, sg, correction = 0, sgRange = null } = spec;
  if (![length, width, depth].every(v => typeof v === 'number' && Number.isFinite(v) && v > 0 && v <= 1000)) {
    return { valid: false, reason: 'Enter positive dimensions up to 1,000 mm.' };
  }
  if (typeof sg !== 'number' || !Number.isFinite(sg) || sg <= 0 || sg > 30) {
    return { valid: false, reason: 'Enter a specific gravity above 0 and at most 30.' };
  }
  if (width > length) {
    return { valid: false, reason: 'Length must be the largest face-up dimension. Check the length and width.' };
  }
  if (cut.method === 'Sphere' && (length !== width || length !== depth)) {
    return { valid: false, reason: 'The spherical model requires one diameter for all three axes.' };
  }
  if (cut.method === 'Ellipsoid' && depth > length) {
    return { valid: false, reason: 'Use the longest axis as length for the ellipsoidal model.' };
  }
  const m = WEIGHT_METHODS[cut.method];
  const minC = m && m.hasCorrection ? m.correctionMin : 0.0;
  const maxC = m && m.hasCorrection ? m.correctionMax : 0.0;
  if (typeof correction !== 'number' || !Number.isFinite(correction) || correction < minC || correction > maxC) {
    return { valid: false, reason: `The selected method permits a correction from ${minC} to ${maxC}%.` };
  }
  if (
    cut.method === 'AppraisalDiamond' &&
    correction !== 0.0 &&
    !(correction >= 2.0 && correction <= 4.0) &&
    !(correction >= 5.0 && correction <= 10.0)
  ) {
    return { valid: false, reason: 'Enter 0%, 2–4% or 5–10%, as appropriate for the measured girdle.' };
  }
  if (cut.method === 'AppraisalCabochon' && correction !== 0.0 && !(correction >= 2.0 && correction <= 6.0)) {
    return { valid: false, reason: 'Enter 0% or a 2–6% correction for a bulging profile.' };
  }
  if (sgRange !== null) {
    if (
      sgRange.low > sg || sgRange.high < sg ||
      sgRange.low <= 0 || sgRange.high > 30 ||
      !Number.isFinite(sgRange.low) || !Number.isFinite(sgRange.high)
    ) {
      return { valid: false, reason: 'The SG interval must be valid and contain the selected value.' };
    }
  }
  const coefficient = cut.coefficient !== null && cut.coefficient !== undefined ? cut.coefficient : (Math.PI / 1200.0);
  const diamondModel = cut.method === 'AppraisalDiamond';
  const averageDiameter = (length + width) / 2.0;
  const base = diamondModel
    ? averageDiameter * averageDiameter * depth * coefficient
    : length * width * depth * sg * coefficient;
  const finalCarats = base * (1.0 + correction / 100.0);
  if (!positive(finalCarats)) {
    return { valid: false, reason: 'The calculated weight is outside the supported range.' };
  }
  const range = (sgRange && !diamondModel && sgRange.low !== sgRange.high)
    ? { low: finalCarats * (sgRange.low / sg), high: finalCarats * (sgRange.high / sg) }
    : null;

  return {
    valid: true,
    estimate: {
      base,
      carats: finalCarats,
      grams: finalCarats * 0.2,
      grains: finalCarats * 4.0,
      coefficient,
      range,
    },
  };
}

// Exact port of WeightEstimator.kt `weightInput()`
export function weightInput(fields, cut, gem) {
  if (cut.method === 'Unverified') {
    return { valid: false, reason: 'Calculation method unverified for this cut.' };
  }
  if (cut.method === 'AppraisalDiamond' && gem && gem.species !== 'Diamond') {
    return { valid: false, reason: 'Use the diamond appraisal formula only for diamond.' };
  }
  if ((cut.method === 'Published' || cut.method === 'AppraisalCabochon') && gem && gem.species === 'Diamond') {
    return { valid: false, reason: 'This published coefficient is for colored stones. A diamond-specific estimate is unavailable for the selected cut.' };
  }

  const length = parseWeightNumber(fields.Length ?? '');
  if (length === null) return { valid: false, reason: 'Enter the length or diameter in millimeters.' };

  const paired = cut.diameterBased && fields.DiameterPair === 'true';
  const width = (cut.diameterBased && !paired) ? length : parseWeightNumber(fields.Width ?? '');
  if (width === null) {
    return { valid: false, reason: paired ? 'Enter the minimum diameter.' : 'Enter the width.' };
  }
  if (paired && width > length) {
    return { valid: false, reason: 'Maximum diameter must be at least the minimum diameter.' };
  }
  const average = paired ? (length + width) / 2.0 : length;
  if (paired && (length <= 0 || length > 1000 || width <= 0)) {
    return { valid: false, reason: 'Enter positive diameters up to 1,000 mm.' };
  }

  const depth = cut.method === 'Sphere' ? average : parseWeightNumber(fields.Depth ?? '');
  if (depth === null) return { valid: false, reason: 'Enter total depth in millimeters.' };

  const sg = cut.method === 'AppraisalDiamond' ? 1.0 : parseWeightNumber(fields.Sg ?? '');
  if (sg === null) return { valid: false, reason: 'Enter specific gravity or choose a sourced gemstone.' };

  const m = WEIGHT_METHODS[cut.method];
  let adjustment = 0.0;
  if (m && m.hasCorrection && fields.Advanced === 'true') {
    const rawCorr = fields.Correction ?? '';
    if (String(rawCorr).trim() !== '') {
      const parsed = parseWeightNumber(rawCorr);
      if (parsed === null) {
        return { valid: false, reason: 'Enter a valid signed percentage for the manual adjustment.' };
      }
      adjustment = parsed;
    }
  }

  const sgRange = (gem && gem.sg && fields.SgOverride !== 'true' && cut.method !== 'AppraisalDiamond')
    ? { low: gem.sg.low, high: gem.sg.high }
    : null;

  return estimateWeight(cut, {
    length: average,
    width: cut.diameterBased ? average : width,
    depth,
    sg,
    correction: adjustment,
    sgRange,
  });
}

// Exact port of WeightEstimator.kt `solveWeightDimensionsDetailed()`
export function solveWeightDimensionsDetailed(cut, unknown, target, known, ratio = 1.0, depthFraction = 1.0) {
  if (cut.method === 'Unverified') {
    return { valid: false, reason: 'A validated calculation method is unavailable for this cut.' };
  }
  if (!positive(target)) {
    return { valid: false, reason: 'Enter a positive target carat weight.' };
  }
  const round = cut.diameterBased;
  const sphere = cut.method === 'Sphere';
  if (sphere && unknown !== 'Overall') {
    return { valid: false, reason: 'Spherical models use a single diameter for all axes.' };
  }

  let seed;
  if (unknown === 'Overall') {
    const proportions = round ? 1.0 : ratio;
    const depth = sphere ? 1.0 : depthFraction;
    if (!Number.isFinite(proportions) || proportions < 1.0) {
      return { valid: false, reason: 'Enter a length-to-width ratio of at least 1.0.' };
    }
    if (!Number.isFinite(depth) || depth <= 0.0) {
      return { valid: false, reason: 'Enter a positive depth percentage.' };
    }
    seed = { ...known, length: proportions, width: 1.0, depth };
  } else if (unknown === 'Depth') {
    seed = {
      ...known,
      depth: Math.min(1.0, known.length),
      width: round ? known.length : known.width,
    };
  } else if (unknown === 'Length') {
    seed = round
      ? { ...known, length: 1.0, width: 1.0 }
      : { ...known, length: Math.max(known.width, cut.method === 'Ellipsoid' ? known.depth : 0.0) };
  } else {
    seed = round
      ? { ...known, length: 1.0, width: 1.0 }
      : { ...known, width: known.length };
  }

  const seedRes = estimateWeight(cut, seed);
  if (!seedRes.valid) return { valid: false, reason: seedRes.reason };
  const seedWeight = seedRes.estimate.carats;
  const multiplier = target / seedWeight;
  if (!positive(multiplier)) {
    return { valid: false, reason: "The target weight is outside this model's supported range." };
  }

  let solution;
  if (unknown === 'Overall') {
    const scale = Math.cbrt(multiplier);
    solution = { ...seed, length: seed.length * scale, width: seed.width * scale, depth: seed.depth * scale };
  } else if (unknown === 'Depth') {
    solution = { ...seed, depth: seed.depth * multiplier };
  } else if (round) {
    const d = Math.sqrt(multiplier);
    solution = { ...seed, length: d, width: d };
  } else if (cut.method === 'AppraisalDiamond') {
    const axisSum = (seed.length + seed.width) * Math.sqrt(multiplier);
    solution = unknown === 'Length'
      ? { ...seed, length: axisSum - seed.width }
      : { ...seed, width: axisSum - seed.length };
  } else if (unknown === 'Length') {
    solution = { ...seed, length: seed.length * multiplier };
  } else {
    solution = { ...seed, width: seed.width * multiplier };
  }

  const verify = estimateWeight(cut, solution);
  if (!verify.valid) return { valid: false, reason: verify.reason };
  const verifiedCarats = verify.estimate.carats;
  if (Math.abs(verifiedCarats / target - 1.0) >= 1e-9) {
    return { valid: false, reason: 'The solved dimensions did not pass forward consistency verification.' };
  }

  return {
    valid: true,
    spec: solution,
    verifiedCarats,
    grams: verify.estimate.grams,
    grains: verify.estimate.grains,
    ratio: solution.length / solution.width,
    depthPercent: (solution.depth / solution.width) * 100.0,
  };
}

// Exact port of ProfessionalWeightScreen.kt `summary()`
export function buildEstimateSummary(fields, cut, gem, estimate) {
  const lines = [];
  lines.push(`MineralAtlas · Gemstone weight estimate · reference v${WEIGHT_REFERENCE_VERSION}`);
  lines.push(`${gem ? gem.name : 'Manual SG'} · ${cut.label}`);
  const paired = cut.diameterBased && fields.DiameterPair === 'true';
  if (paired) {
    lines.push(`Maximum/minimum diameter: ${fields.Length} / ${fields.Width} mm`);
  } else if (cut.diameterBased) {
    lines.push(`Diameter: ${fields.Length} mm`);
  } else {
    lines.push(`Length / width: ${fields.Length} / ${fields.Width} mm`);
  }
  if (cut.method !== 'Sphere') lines.push(`Total depth: ${fields.Depth} mm`);
  if (cut.method !== 'AppraisalDiamond') lines.push(`SG: ${fields.Sg}`);
  if (cut.method !== 'AppraisalDiamond' && fields.SgOverride !== 'true' && gem && gem.source) {
    lines.push(`SG reference: ${gem.source.title} · ${gem.source.url}`);
  }
  lines.push(`Model: ${formulaLabel(cut)}`);
  lines.push(`Base: ${estimateDigits(estimate.base)} ct`);
  const m = WEIGHT_METHODS[cut.method];
  const corr = (m && m.hasCorrection && fields.Advanced === 'true')
    ? (parseWeightNumber(fields.Correction ?? '') ?? 0.0)
    : 0.0;
  lines.push(`Combined manual adjustment: ${decimal(corr)}%`);
  lines.push(`Final: ${estimateDigits(estimate.carats)} ct · ${estimateDigits(estimate.grams)} g`);
  if (estimate.range) {
    lines.push(`SG-only range: ${estimateDigits(estimate.range.low)}–${estimateDigits(estimate.range.high)} ct`);
  }
  const src = WEIGHT_METHOD_SOURCES[cut.method];
  if (src) {
    lines.push(`${src.title} · ${src.author} · ${src.date}${src.url ? ' · ' + src.url : ''}`);
  }
  if (fields.Notes && fields.Notes.trim()) {
    lines.push(`Notes: ${fields.Notes.trim()}`);
  }
  lines.push(ESTIMATE_NOTE);
  return lines.join('\n');
}

// Exact port of WeightDiagrams.kt `outlinePoints()` (normalized [0..1] x [0..1])
export function outlinePoints(outline) {
  const closed = (...xy) => {
    const pts = [];
    for (let i = 0; i < xy.length; i += 2) pts.push([xy[i], xy[i + 1]]);
    return pts;
  };
  switch (outline) {
    case 'Rectangle': return closed(.14,.26, .86,.26, .86,.74, .14,.74);
    case 'Square':    return closed(.21,.21, .79,.21, .79,.79, .21,.79);
    case 'Octagon':   return closed(.27,.23, .73,.23, .86,.36, .86,.64, .73,.77, .27,.77, .14,.64, .14,.36);
    case 'Hexagon':   return closed(.27,.20, .73,.20, .88,.50, .73,.80, .27,.80, .12,.50);
    case 'Triangle':  return closed(.50,.12, .87,.72, .72,.82, .28,.82, .13,.72);
    case 'Pear':      return closed(.50,.10, .63,.28, .76,.50, .80,.63, .74,.78, .62,.87, .38,.87, .26,.78, .20,.63, .24,.50, .37,.28);
    case 'Marquise':  return closed(.10,.50, .25,.33, .39,.25, .61,.25, .75,.33, .90,.50, .75,.67, .61,.75, .39,.75, .25,.67);
    case 'Heart':     return closed(.50,.33, .39,.20, .23,.19, .12,.32, .14,.49, .24,.65, .50,.87, .76,.65, .86,.49, .88,.32, .77,.19, .61,.20);
    case 'Cushion':   return closed(.22,.20, .78,.20, .86,.28, .86,.72, .78,.80, .22,.80, .14,.72, .14,.28);
    case 'Kite':      return closed(.50,.10, .80,.36, .50,.89, .20,.36);
    case 'Shield':    return closed(.20,.22, .80,.22, .85,.48, .70,.70, .50,.86, .30,.70, .15,.48);
    case 'Custom':    return closed(.27,.24, .72,.18, .87,.48, .73,.77, .42,.83, .17,.60);
    default: {
      const ry = outline === 'Round' ? 0.36 : 0.25;
      const pts = [];
      for (let i = 0; i < 24; i++) {
        const a = (i * Math.PI) / 12;
        pts.push([0.5 + 0.36 * Math.cos(a), 0.5 + ry * Math.sin(a)]);
      }
      return pts;
    }
  }
}

// Exact port of WeightDiagrams.kt side-profile parameters
export function profileDiagramOffsets(cut, fields) {
  const step = (val, options, fallback) => {
    const normalized = val === 'Point' ? 'Pointed' : val === 'Large' ? 'Broad' : val;
    const idx = options.indexOf(normalized);
    return idx > 0 ? idx : fallback;
  };
  const girdle = (step(fields.Girdle, GIRDLE_OPTIONS, 4) - 4) * 0.012;
  const bulge = (step(fields.Bulge, BULGE_OPTIONS, 1) - 1) * 0.043;
  const crown = (step(fields.Crown, CROWN_OPTIONS, 2) - 2) * 0.055;
  const culet = (step(fields.Culet, CULET_OPTIONS, 1) - 1) * 0.065;
  const dome = (step(fields.Dome, DOME_OPTIONS, 2) - 2) * 0.09;
  const curvedBase = cut.id === 'DoubleCab' || fields.Base === 'Convex';
  return { girdle, bulge, crown, culet, dome, curvedBase };
}
