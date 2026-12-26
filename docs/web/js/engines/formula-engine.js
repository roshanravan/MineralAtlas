/**
 * MineralAtlas Web — Chemical Formula Parser & Molar Mass Engine
 * Exact read-only port of `FormulaChemistry.kt` + `res/raw/element_reference.tsv` (118 IUPAC elements)
 * from MineralAtlas Android v1.8.2 (Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

const MISSING_STANDARD_WEIGHT = new Set([
  43, 61, 84, 85, 86, 87, 88, 89, 93, 94, 95, 96, 97, 98, 99,
  100, 101, 102, 103, 104, 105, 106, 107, 108, 109, 110, 111,
  112, 113, 114, 115, 116, 117, 118,
]);

const ELEMENTS_RAW_TSV = `1	H	Hydrogen	1.0080	Nonmetal	1s1	+1, -1
2	He	Helium	4.00260	Noble gas	1s2	0
3	Li	Lithium	7.0	Alkali metal	[He]2s1	+1
4	Be	Beryllium	9.012183	Alkaline earth metal	[He]2s2	+2
5	B	Boron	10.81	Metalloid	[He]2s2 2p1	+3
6	C	Carbon	12.011	Nonmetal	[He]2s2 2p2	+4, +2, -4
7	N	Nitrogen	14.007	Nonmetal	[He] 2s2 2p3	+5, +4, +3, +2, +1, -1, -2, -3
8	O	Oxygen	15.999	Nonmetal	[He]2s2 2p4	-2
9	F	Fluorine	18.99840316	Halogen	[He]2s2 2p5	-1
10	Ne	Neon	20.180	Noble gas	[He]2s2 2p6	0
11	Na	Sodium	22.9897693	Alkali metal	[Ne]3s1	+1
12	Mg	Magnesium	24.305	Alkaline earth metal	[Ne]3s2	+2
13	Al	Aluminum	26.981538	Post-transition metal	[Ne]3s2 3p1	+3
14	Si	Silicon	28.085	Metalloid	[Ne]3s2 3p2	+4, +2, -4
15	P	Phosphorus	30.97376200	Nonmetal	[Ne]3s2 3p3	+5, +3, -3
16	S	Sulfur	32.07	Nonmetal	[Ne]3s2 3p4	+6, +4, -2
17	Cl	Chlorine	35.45	Halogen	[Ne]3s2 3p5	+7, +5, +1, -1
18	Ar	Argon	39.9	Noble gas	[Ne]3s2 3p6	0
19	K	Potassium	39.0983	Alkali metal	[Ar]4s1	+1
20	Ca	Calcium	40.08	Alkaline earth metal	[Ar]4s2	+2
21	Sc	Scandium	44.95591	Transition metal	[Ar]4s2 3d1	+3
22	Ti	Titanium	47.867	Transition metal	[Ar]4s2 3d2	+4, +3, +2
23	V	Vanadium	50.9415	Transition metal	[Ar]4s2 3d3	+5, +4, +3, +2
24	Cr	Chromium	51.996	Transition metal	[Ar]3d5 4s1	+6, +3, +2
25	Mn	Manganese	54.93804	Transition metal	[Ar]4s2 3d5	+7, +4, +3, +2
26	Fe	Iron	55.84	Transition metal	[Ar]4s2 3d6	+3, +2
27	Co	Cobalt	58.93319	Transition metal	[Ar]4s2 3d7	+3, +2
28	Ni	Nickel	58.693	Transition metal	[Ar]4s2 3d8	+3, +2
29	Cu	Copper	63.55	Transition metal	[Ar]4s1 3d10	+2, +1
30	Zn	Zinc	65.4	Transition metal	[Ar]4s2 3d10	+2
31	Ga	Gallium	69.723	Post-transition metal	[Ar]4s2 3d10 4p1	+3
32	Ge	Germanium	72.63	Metalloid	[Ar]4s2 3d10 4p2	+4, +2
33	As	Arsenic	74.92159	Metalloid	[Ar]4s2 3d10 4p3	+5, +3, -3
34	Se	Selenium	78.97	Nonmetal	[Ar]4s2 3d10 4p4	+6, +4, -2
35	Br	Bromine	79.90	Halogen	[Ar]4s2 3d10 4p5	+5, +1, -1
36	Kr	Krypton	83.80	Noble gas	[Ar]4s2 3d10 4p6	0
37	Rb	Rubidium	85.468	Alkali metal	[Kr]5s1	+1
38	Sr	Strontium	87.62	Alkaline earth metal	[Kr]5s2	+2
39	Y	Yttrium	88.90584	Transition metal	[Kr]5s2 4d1	+3
40	Zr	Zirconium	91.22	Transition metal	[Kr]5s2 4d2	+4
41	Nb	Niobium	92.90637	Transition metal	[Kr]5s1 4d4	+5, +3
42	Mo	Molybdenum	95.95	Transition metal	[Kr]5s1 4d5	+6
43	Tc	Technetium	96.90636	Transition metal	[Kr]5s2 4d5	+7, +6, +4
44	Ru	Ruthenium	101.1	Transition metal	[Kr]5s1 4d7	+3
45	Rh	Rhodium	102.9055	Transition metal	[Kr]5s1 4d8	+3
46	Pd	Palladium	106.42	Transition metal	[Kr]4d10	+3, +2
47	Ag	Silver	107.868	Transition metal	[Kr]5s1 4d10	+1
48	Cd	Cadmium	112.41	Transition metal	[Kr]5s2 4d10	+2
49	In	Indium	114.818	Post-transition metal	[Kr]5s2 4d10 5p1	+3
50	Sn	Tin	118.71	Post-transition metal	[Kr]5s2 4d10 5p2	+4, +2
51	Sb	Antimony	121.760	Metalloid	[Kr]5s2 4d10 5p3	+5, +3, -3
52	Te	Tellurium	127.6	Metalloid	[Kr]5s2 4d10 5p4	+6, +4, -2
53	I	Iodine	126.9045	Halogen	[Kr]5s2 4d10 5p5	+7, +5, +1, -1
54	Xe	Xenon	131.29	Noble gas	[Kr]5s2 4d10 5p6	0
55	Cs	Cesium	132.9054520	Alkali metal	[Xe]6s1	+1
56	Ba	Barium	137.33	Alkaline earth metal	[Xe]6s2	+2
57	La	Lanthanum	138.9055	Lanthanide	[Xe]6s2 5d1	+3
58	Ce	Cerium	140.116	Lanthanide	[Xe]6s2 4f1 5d1	+4, +3
59	Pr	Praseodymium	140.90766	Lanthanide	[Xe]6s2 4f3	+3
60	Nd	Neodymium	144.24	Lanthanide	[Xe]6s2 4f4	+3
61	Pm	Promethium	144.91276	Lanthanide	[Xe]6s2 4f5	+3
62	Sm	Samarium	150.4	Lanthanide	[Xe]6s2 4f6	+3, +2
63	Eu	Europium	151.964	Lanthanide	[Xe]6s2 4f7	+3, +2
64	Gd	Gadolinium	157.25	Lanthanide	[Xe]6s2 4f7 5d1	+3
65	Tb	Terbium	158.92535	Lanthanide	[Xe]6s2 4f9	+3
66	Dy	Dysprosium	162.500	Lanthanide	[Xe]6s2 4f10	+3
67	Ho	Holmium	164.93033	Lanthanide	[Xe]6s2 4f11	+3
68	Er	Erbium	167.26	Lanthanide	[Xe]6s2 4f12	+3
69	Tm	Thulium	168.93422	Lanthanide	[Xe]6s2 4f13	+3
70	Yb	Ytterbium	173.05	Lanthanide	[Xe]6s2 4f14	+3, +2
71	Lu	Lutetium	174.9667	Lanthanide	[Xe]6s2 4f14 5d1	+3
72	Hf	Hafnium	178.49	Transition metal	[Xe]6s2 4f14 5d2	+4
73	Ta	Tantalum	180.9479	Transition metal	[Xe]6s2 4f14 5d3	+5
74	W	Tungsten	183.84	Transition metal	[Xe]6s2 4f14 5d4	+6
75	Re	Rhenium	186.207	Transition metal	[Xe]6s2 4f14 5d5	+7, +6, +4
76	Os	Osmium	190.2	Transition metal	[Xe]6s2 4f14 5d6	+4, +3
77	Ir	Iridium	192.22	Transition metal	[Xe]6s2 4f14 5d7	+4, +3
78	Pt	Platinum	195.08	Transition metal	[Xe]6s1 4f14 5d9	+4, +2
79	Au	Gold	196.96657	Transition metal	[Xe]6s1 4f14 5d10	+3, +1
80	Hg	Mercury	200.59	Transition metal	[Xe]6s2 4f14 5d10	+2, +1
81	Tl	Thallium	204.383	Post-transition metal	[Xe]6s2 4f14 5d10 6p1	+3, +1
82	Pb	Lead	207	Post-transition metal	[Xe]6s2 4f14 5d10 6p2	+4, +2
83	Bi	Bismuth	208.98040	Post-transition metal	[Xe]6s2 4f14 5d10 6p3	+5, +3
84	Po	Polonium	208.98243	Metalloid	[Xe]6s2 4f14 5d10 6p4	+4, +2
85	At	Astatine	209.98715	Halogen	[Xe]6s2 4f14 5d10 6p5	7, 5, 3, 1, -1
86	Rn	Radon	222.01758	Noble gas	[Xe]6s2 4f14 5d10 6p6	0
87	Fr	Francium	223.01973	Alkali metal	[Rn]7s1	+1
88	Ra	Radium	226.02541	Alkaline earth metal	[Rn]7s2	+2
89	Ac	Actinium	227.02775	Actinide	[Rn]7s2 6d1	+3
90	Th	Thorium	232.038	Actinide	[Rn]7s2 6d2	+4
91	Pa	Protactinium	231.03588	Actinide	[Rn]7s2 5f2 6d1	+5, +4
92	U	Uranium	238.0289	Actinide	[Rn]7s2 5f3 6d1	+6, +5, +4, +3
93	Np	Neptunium	237.048172	Actinide	[Rn]7s2 5f4 6d1	+6, +5, +4, +3
94	Pu	Plutonium	244.06420	Actinide	[Rn]7s2 5f6	+6, +5, +4, +3
95	Am	Americium	243.061380	Actinide	[Rn]7s2 5f7	+6, +5, +4, +3
96	Cm	Curium	247.07035	Actinide	[Rn]7s2 5f7 6d1	+3
97	Bk	Berkelium	247.07031	Actinide	[Rn]7s2 5f9	+4, +3
98	Cf	Californium	251.07959	Actinide	[Rn]7s2 5f10	+3
99	Es	Einsteinium	252.0830	Actinide	[Rn]7s2 5f11	+3
100	Fm	Fermium	257.09511	Actinide	[Rn] 5f12 7s2	+3
101	Md	Mendelevium	258.09843	Actinide	[Rn]7s2 5f13	+3, +2
102	No	Nobelium	259.10100	Actinide	[Rn]7s2 5f14	+3, +2
103	Lr	Lawrencium	266.120	Actinide	[Rn]7s2 5f14 6d1	+3
104	Rf	Rutherfordium	267.122	Transition metal	[Rn]7s2 5f14 6d2	+4
105	Db	Dubnium	268.126	Transition metal	[Rn]7s2 5f14 6d3	5, 4, 3
106	Sg	Seaborgium	269.128	Transition metal	[Rn]7s2 5f14 6d4	6, 5, 4, 3, 0
107	Bh	Bohrium	270.133	Transition metal	[Rn]7s2 5f14 6d5	7, 5, 4, 3
108	Hs	Hassium	269.1336	Transition metal	[Rn]7s2 5f14 6d6	8, 6, 5, 4, 3, 2
109	Mt	Meitnerium	277.154	Transition metal	[Rn]7s2 5f14 6d7 (calculated)	9, 8, 6, 4, 3, 1
110	Ds	Darmstadtium	282.166	Transition metal	[Rn]7s2 5f14 6d8 (predicted)	8, 6, 4, 2, 0
111	Rg	Roentgenium	282.169	Transition metal	[Rn]7s2 5f14 6d9 (predicted)	5, 3, 1, -1
112	Cn	Copernicium	286.179	Transition metal	[Rn]7s2 5f14 6d10 (predicted)	2, 1, 0
113	Nh	Nihonium	286.182	Post-transition metal	[Rn]5f14 6d10 7s2 7p1 (predicted)	—
114	Fl	Flerovium	290.192	Post-transition metal	[Rn]7s2 7p2 5f14 6d10 (predicted)	6, 4,2, 1, 0
115	Mc	Moscovium	290.196	Post-transition metal	[Rn]7s2 7p3 5f14 6d10 (predicted)	3, 1
116	Lv	Livermorium	293.205	Post-transition metal	[Rn]7s2 7p4 5f14 6d10 (predicted)	+4, +2, -2
117	Ts	Tennessine	294.211	Halogen	[Rn]7s2 7p5 5f14 6d10 (predicted)	+5, +3, +1, -1
118	Og	Oganesson	295.216	Noble gas	[Rn]7s2 7p6 5f14 6d10 (predicted)	+6, +4, +2, +1, 0, -1`;

export const ELEMENTS = ELEMENTS_RAW_TSV.split(/\r?\n/).filter(Boolean).map(line => {
  const [zStr, symbol, name, weightText, category, configuration, oxidation] = line.split('\t');
  const number = Number(zStr);
  const parsed = Number(weightText);
  const standardWeight = Number.isFinite(parsed) && !MISSING_STANDARD_WEIGHT.has(number) ? parsed : null;
  return { number, symbol, name, weightText, standardWeight, category, configuration, oxidation };
});

export const ELEMENT_BY_SYMBOL = Object.fromEntries(ELEMENTS.map(e => [e.symbol, e]));
const SYMBOLS = new Set(ELEMENTS.map(e => e.symbol));

export const FORMULA_PRESETS = [
  { name: 'Corundum (Ruby / Sapphire)', formula: 'Al₂O₃' },
  { name: 'Emerald / Beryl', formula: 'Be₃Al₂Si₆O₁₈' },
  { name: 'Quartz', formula: 'SiO₂' },
  { name: 'Diamond', formula: 'C' },
  { name: 'Spinel', formula: 'MgAl₂O₄' },
  { name: 'Topaz (Fluortopaz)', formula: 'Al₂SiO₄F₂' },
  { name: 'Pyrope Garnet', formula: 'Mg₃Al₂(SiO₄)₃' },
  { name: 'Zircon', formula: 'ZrSiO₄' },
  { name: 'Tanzanite / Zoisite', formula: 'Ca₂Al₃(SiO₄)₃(OH)' },
  { name: 'Chalcanthite', formula: 'CuSO₄·5H₂O' },
  { name: 'Malachite', formula: 'Cu₂CO₃(OH)₂' },
  { name: 'Turquoise', formula: 'CuAl₆(PO₄)₄(OH)₈·4H₂O' },
];

const DECIMAL_HYDRATION_RE = /\d+\.\d+H2O(?:$|[·∙⋅])/;
const FORMULA_NUMBER_RE = /^[0-9]+(?:\.[0-9]+)?/;

function positive(v) {
  return typeof v === 'number' && Number.isFinite(v) && v > 0;
}

function mergeAtoms(target, values, factor) {
  for (const [symbol, count] of values.entries()) {
    const total = (target.get(symbol) || 0) + factor * count;
    if (!positive(total)) throw new Error('The atomic count is outside the supported range.');
    target.set(symbol, total);
  }
}

class Stoichiometry {
  constructor(text) {
    this.text = text;
    this.cursor = 0;
  }

  quantity() {
    const m = FORMULA_NUMBER_RE.exec(this.text.slice(this.cursor));
    if (!m) return 1.0;
    this.cursor += m[0].length;
    const val = Number(m[0]);
    if (!positive(val)) throw new Error('Atomic counts must be positive.');
    return val;
  }

  group(end, depth) {
    if (depth > 20) throw new Error('The formula has too many nested groups.');
    const grp = new Map();
    while (this.cursor < this.text.length && this.text[this.cursor] !== end) {
      const ch = this.text[this.cursor++];
      if (ch === '(' || ch === '[') {
        const nested = this.group(ch === '(' ? ')' : ']', depth + 1);
        mergeAtoms(grp, nested, this.quantity());
      } else if (ch >= 'A' && ch <= 'Z') {
        const next = this.text[this.cursor];
        const symbol = next && next >= 'a' && next <= 'z' ? ch + this.text[this.cursor++] : ch;
        if (!SYMBOLS.has(symbol)) throw new Error(`Unrecognized element or placeholder: ${symbol}.`);
        mergeAtoms(grp, new Map([[symbol, 1.0]]), this.quantity());
      } else {
        throw new Error('Variable composition, alternative occupancy, charges and ambiguous notation require an explicit composition.');
      }
    }
    if (end !== null && this.text[this.cursor++] !== end) {
      throw new Error('Check the matching parentheses and brackets.');
    }
    if (grp.size === 0) throw new Error('Every formula segment must contain an element.');
    return grp;
  }
}

export function parseFormula(raw) {
  const input = String(raw ?? '').trim();
  if (!input) return { valid: false, reason: 'Enter a chemical formula.' };
  if (input.length > 512) return { valid: false, reason: 'The formula is too long.' };

  let normalized = '';
  for (const ch of input) {
    const code = ch.charCodeAt(0);
    if (code >= 0x2080 && code <= 0x2089) {
      normalized += String.fromCharCode(0x30 + (code - 0x2080));
    } else {
      normalized += ch;
    }
  }
  normalized = normalized.replace(/\s*[·∙⋅]\s*/g, '·');

  if (DECIMAL_HYDRATION_RE.test(normalized)) {
    return { valid: false, reason: 'Use a middle dot for hydration. The decimal dot here is ambiguous.' };
  }

  try {
    const atoms = new Map();
    for (const part of normalized.split('·')) {
      const parser = new Stoichiometry(part);
      const coeff = parser.quantity();
      mergeAtoms(atoms, parser.group(null, 0), coeff);
    }
    return { valid: true, atoms: Object.fromEntries(atoms.entries()) };
  } catch (err) {
    return { valid: false, reason: err?.message || 'The composition is ambiguous.' };
  }
}

export function molarMass(parsed) {
  if (!parsed || !parsed.valid) return null;
  const composition = [];
  let total = 0;
  for (const [symbol, count] of Object.entries(parsed.atoms)) {
    const el = ELEMENT_BY_SYMBOL[symbol];
    if (!el || el.standardWeight === null) return null;
    const mass = count * el.standardWeight;
    if (!positive(mass)) return null;
    composition.push({
      symbol,
      name: el.name,
      number: el.number,
      atomicWeight: el.standardWeight,
      count,
      mass,
    });
    total += mass;
  }
  if (!positive(total)) return null;
  return {
    total,
    composition: composition.map(row => ({
      ...row,
      massPercent: (100.0 * row.mass) / total,
    })),
  };
}
