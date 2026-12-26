/**
 * MineralAtlas Web — Modular Tool Registry
 *
 * HOW TO ADD A NEW TOOL IN THE FUTURE:
 * 1. Create a self-contained engine in `./engines/<tool>-engine.js` (pure JS, zero DOM).
 * 2. Create a UI module in `./tools/<tool>.js` exporting `mount(container, ctx)`.
 * 3. Add ONE descriptor object to `TOOLS_REGISTRY` below.
 *    Navigation, Hub card, routing (`#<id>`), and mobile drawer update automatically!
 */
export const TOOLS_REGISTRY = [
  {
    id: 'weight-estimator',
    name: 'Gemstone Weight Estimator',
    shortName: 'Weight Estimator',
    category: 'Gemological Calculators',
    icon: '◈',
    badge: 'Exact Math',
    summary: 'Forward carat estimation (Carmona 1998, GIA Appraisal Diamond & Cabochon, Sphere/Ellipsoid) and Reverse Dimension solver with SG presets & local history.',
    load: () => import('./tools/weight-estimator.js'),
  },
  {
    id: 'diamond-price',
    name: 'Diamond Price Calculator',
    shortName: 'Diamond Pricing',
    category: 'Diamond Trade',
    icon: '◇',
    badge: 'CSV / Manual',
    summary: 'Bidirectional Discount %, $/ct & Total pricing with Lock modes, Traditional List 5 / List 10 conventions, Markup & Profit, and local client-side CSV import.',
    load: () => import('./tools/diamond-price.js'),
  },
  {
    id: 'colorlab',
    name: 'Perceptual ColorLab',
    shortName: 'ColorLab',
    category: 'Colorimetry & Optics',
    icon: '◉',
    badge: 'CIE / OKLCH',
    summary: '31 GIA-aligned hues, Tone 0–10, Saturation 1–6, ASTM D1535 Munsell N6 surround, 303-facet 7-cut procedural optics, Display P3 detection & CIEDE2000 pinning.',
    load: () => import('./tools/colorlab.js'),
  },
];

export function findTool(id) {
  return TOOLS_REGISTRY.find(t => t.id === id) || null;
}
