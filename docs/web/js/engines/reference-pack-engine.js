/**
 * MineralAtlas Web — Reference Pack Engine (Periodic Table, 7 Crystal Systems, Research Publications)
 * Exact read-only port of:
 *   - `ToolkitReferences.kt` (`PeriodicTool`, `CrystalTool`, `UnitCellDiagram`)
 *   - `formula-engine.js` (`ELEMENTS` — 118 IUPAC elements)
 *   - `app/src/main/assets/creator/portfolio.json` (15 verified open-access publications)
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { ELEMENTS } from './formula-engine.js';
import { RESEARCH_PORTFOLIO_DATA } from './wave7-data.js';

function periodAndGroup(z) {
  if (z === 1) return { period: 1, group: 1, row: 1, col: 1 };
  if (z === 2) return { period: 1, group: 18, row: 1, col: 18 };
  if (z >= 3 && z <= 4) return { period: 2, group: z - 2, row: 2, col: z - 2 };
  if (z >= 5 && z <= 10) return { period: 2, group: z + 8, row: 2, col: z + 8 };
  if (z >= 11 && z <= 12) return { period: 3, group: z - 10, row: 3, col: z - 10 };
  if (z >= 13 && z <= 18) return { period: 3, group: z, row: 3, col: z };
  if (z >= 19 && z <= 36) return { period: 4, group: z - 18, row: 4, col: z - 18 };
  if (z >= 37 && z <= 54) return { period: 5, group: z - 36, row: 5, col: z - 36 };
  if (z >= 55 && z <= 56) return { period: 6, group: z - 54, row: 6, col: z - 54 };
  if (z >= 57 && z <= 71) return { period: 6, group: null, row: 8, col: (z - 57) + 3 };
  if (z >= 72 && z <= 86) return { period: 6, group: z - 68, row: 6, col: z - 68 };
  if (z >= 87 && z <= 88) return { period: 7, group: z - 86, row: 7, col: z - 86 };
  if (z >= 89 && z <= 103) return { period: 7, group: null, row: 9, col: (z - 89) + 3 };
  if (z >= 104 && z <= 118) return { period: 7, group: z - 100, row: 7, col: z - 100 };
  return { period: 0, group: null, row: 0, col: 0 };
}

export const PERIODIC_ELEMENTS = ELEMENTS.map(el => ({
  ...el,
  ...periodAndGroup(el.number),
}));

export const ELEMENT_CATEGORIES = [
  'All',
  ...[...new Set(PERIODIC_ELEMENTS.map(e => e.category).filter(Boolean))].sort(),
];

export function filterPeriodicElements({ query = '', category = 'All' } = {}) {
  const q = String(query ?? '').trim().toLowerCase();
  return PERIODIC_ELEMENTS.filter(el => {
    if (category !== 'All' && el.category !== category) return false;
    if (!q) return true;
    return el.name.toLowerCase().includes(q)
      || el.symbol.toLowerCase() === q
      || String(el.number) === q
      || el.category.toLowerCase().includes(q);
  });
}

export function formatElementSummary(el) {
  const wt = el.standardWeight !== null ? `${el.weightText} g/mol` : 'Unavailable (no standard terrestrial atomic weight)';
  const grp = el.group !== null ? `Group ${el.group}` : 'f-block';
  const ox = el.number < 104 && el.oxidation && el.oxidation !== '—' ? el.oxidation : 'Unavailable for this reference';
  return [
    `${el.number} · ${el.name} (${el.symbol})`,
    `Category: ${el.category} · Period ${el.period} · ${grp}`,
    `Standard Atomic Weight: ${wt}`,
    `Electron Configuration: ${el.configuration || 'Unavailable'}`,
    `Reported Oxidation States: ${ox}`,
  ].join('\n');
}

export const CRYSTAL_SYSTEMS = [
  {
    id: 'Cubic',
    label: 'Cubic (Isometric)',
    edges: 'a = b = c',
    angles: 'α = β = γ = 90°',
    symmetry: 'Four threefold symmetry axes',
    opticClass: 'Isotropic (SR — singly refractive)',
    specimens: ['Diamond', 'Fluorite', 'Spinel', 'Garnet Group'],
    axisParams: { ax: 0.31, ay: -0.07, bx: 0.13, by: -0.24, cx: 0.0, cy: -0.49 },
  },
  {
    id: 'Tetragonal',
    label: 'Tetragonal',
    edges: 'a = b; c independent',
    angles: 'α = β = γ = 90°',
    symmetry: 'One principal fourfold rotation or rotoinversion axis',
    opticClass: 'Anisotropic — Uniaxial (DR)',
    specimens: ['Zircon', 'Rutile', 'Idocrase (Vesuvianite)', 'Scapolite'],
    axisParams: { ax: 0.36, ay: -0.07, bx: 0.13, by: -0.24, cx: 0.0, cy: -0.64 },
  },
  {
    id: 'Orthorhombic',
    label: 'Orthorhombic',
    edges: 'a, b, c independent',
    angles: 'α = β = γ = 90°',
    symmetry: 'Three perpendicular symmetry directions',
    opticClass: 'Anisotropic — Biaxial (DR)',
    specimens: ['Topaz', 'Peridot (Olivine)', 'Chrysoberyl (Alexandrite)', 'Tanzanite (Zoisite)', 'Iolite'],
    axisParams: { ax: 0.36, ay: -0.07, bx: 0.13, by: -0.24, cx: 0.0, cy: -0.49 },
  },
  {
    id: 'Hexagonal',
    label: 'Hexagonal',
    edges: 'a = b; c independent',
    angles: 'α = β = 90°; γ = 120°',
    symmetry: 'Principal sixfold rotation or rotoinversion axis',
    opticClass: 'Anisotropic — Uniaxial (DR)',
    specimens: ['Beryl (Emerald, Aquamarine, Morganite)', 'Apatite', 'Taaffeite'],
    axisParams: { ax: 0.36, ay: -0.07, bx: -0.14, by: -0.24, cx: 0.0, cy: -0.49 },
  },
  {
    id: 'Trigonal',
    label: 'Trigonal',
    edges: 'a = b; c independent in hexagonal axes',
    angles: 'α = β = 90°; γ = 120°',
    symmetry: 'Principal threefold axis. In rhombohedral axes the edges and angles are each equal.',
    opticClass: 'Anisotropic — Uniaxial (DR)',
    specimens: ['Corundum (Ruby, Sapphire)', 'Quartz (Amethyst, Citrine)', 'Tourmaline', 'Calcite', 'Benitoite'],
    axisParams: { ax: 0.36, ay: -0.07, bx: -0.14, by: -0.24, cx: 0.0, cy: -0.49 },
  },
  {
    id: 'Monoclinic',
    label: 'Monoclinic',
    edges: 'a, b, c independent',
    angles: 'α = γ = 90°; β independent',
    symmetry: 'A unique twofold axis or mirror, or both',
    opticClass: 'Anisotropic — Biaxial (DR)',
    specimens: ['Orthoclase (Moonstone)', 'Spodumene (Kunzite)', 'Jadeite', 'Nephrite', 'Malachite'],
    axisParams: { ax: 0.36, ay: -0.07, bx: 0.13, by: -0.24, cx: -0.08, cy: -0.49 },
  },
  {
    id: 'Triclinic',
    label: 'Triclinic',
    edges: 'a, b, c independent',
    angles: 'α, β, γ independent',
    symmetry: 'Identity with or without inversion',
    opticClass: 'Anisotropic — Biaxial (DR)',
    specimens: ['Albite / Labradorite / Sunstone (Plagioclase)', 'Kyanite', 'Turquoise', 'Rhodonite'],
    axisParams: { ax: 0.36, ay: -0.07, bx: 0.13, by: -0.24, cx: 0.10, cy: -0.49 },
  },
];

/**
 * Exact 3D-projected unit-cell edge geometry ported from `UnitCellDiagram` in `ToolkitReferences.kt`.
 */
export function buildUnitCellEdges(systemId, width = 320, height = 190) {
  const sys = CRYSTAL_SYSTEMS.find(s => s.id === systemId) || CRYSTAL_SYSTEMS[0];
  const { ax, ay, bx, by, cx, cy } = sys.axisParams;
  const origin = { x: width * 0.31, y: height * 0.84 };
  const axes = [
    { x: width * ax, y: height * ay, role: 'a' },
    { x: width * bx, y: height * by, role: 'b' },
    { x: width * cx, y: height * cy, role: 'c' },
  ];
  const edges = [];
  for (let vertex = 0; vertex < 8; vertex++) {
    let sx = origin.x;
    let sy = origin.y;
    for (let i = 0; i < 3; i++) {
      if ((vertex & (1 << i)) !== 0) {
        sx += axes[i].x;
        sy += axes[i].y;
      }
    }
    for (let i = 0; i < 3; i++) {
      if ((vertex & (1 << i)) === 0) {
        edges.push({
          x1: sx,
          y1: sy,
          x2: sx + axes[i].x,
          y2: sy + axes[i].y,
          isPrincipalAxis: vertex === 0,
          axisRole: axes[i].role,
        });
      }
    }
  }
  return { system: sys, origin, axes, edges };
}

export const RESEARCH_PUBLICATIONS = RESEARCH_PORTFOLIO_DATA.publications || [];
export const RESEARCH_CREATOR = RESEARCH_PORTFOLIO_DATA.creator || 'Farshid Roshanravan';
export const RESEARCH_GITHUB_URL = RESEARCH_PORTFOLIO_DATA.githubProfileUrl || 'https://github.com/roshanravan';
export const RESEARCH_CATEGORIES = [
  'All',
  ...[...new Set(RESEARCH_PUBLICATIONS.map(p => p.category).filter(Boolean))].sort(),
];

export function filterPublications({ query = '', category = 'All' } = {}) {
  const q = String(query ?? '').trim().toLowerCase();
  return RESEARCH_PUBLICATIONS.filter(p => {
    if (category !== 'All' && p.category !== category) return false;
    if (!q) return true;
    const hay = `${p.title} ${p.category} ${p.type} ${p.abstract} ${p.date} ${p.author}`.toLowerCase();
    return q.split(/\s+/).filter(Boolean).every(tok => hay.includes(tok));
  });
}

export function formatPublicationCitation(p) {
  return `${p.author} (${p.date}). "${p.title}." ${p.type} · ${p.platform}. ${p.url}`;
}
