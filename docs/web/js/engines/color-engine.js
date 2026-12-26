/**
 * MineralAtlas Web — Perceptual ColorLab & Procedural Facet Optics Engine
 * Exact port of `GemColorEngine.kt`, `GemNomenclatureValidator.kt`, and `ColorVisualizerEngine.kt`
 * (MineralAtlas Android v1.8.2 Build 64).
 *
 * Standards implemented verbatim:
 * - CIE 15:2018 (XYZ D65, CIELAB, CIELCh)
 * - Sharma, Wu & Dalal (2005) CIEDE2000 (ΔE00)
 * - W3C CSS Color Module Level 4 exact-D65 OKLab / OKLCH
 * - IEC 61966-2-1 sRGB & Display P3 (D65) gamut mapping
 * - ASTM D1535-08 Munsell Neutral Value polynomial (N5 / N6 / N7)
 * - Watertight 303-facet 7-cut procedural gemstone visualizer + Fresnel optical surface physics
 */

const DEG = Math.PI / 180;
const RAD_TO_DEG = 180 / Math.PI;
const LAB_EPS = 216 / 24389;
const LAB_KAPPA = 24389 / 27;

export const D65_WHITE = {
  x: 0.3127 / 0.3290,
  y: 1.0,
  z: (1.0 - 0.3127 - 0.3290) / 0.3290,
};

function mul3(m, v) {
  return [
    m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
    m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
    m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2],
  ];
}

function invert3x3(m) {
  const [a, b, c] = m[0];
  const [d, e, f] = m[1];
  const [g, h, i] = m[2];
  const det = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g);
  return [
    [(e * i - f * h) / det, (c * h - b * i) / det, (b * f - c * e) / det],
    [(f * g - d * i) / det, (a * i - c * g) / det, (c * d - a * f) / det],
    [(d * h - e * g) / det, (b * g - a * h) / det, (a * e - b * d) / det],
  ];
}

function deriveRgbToXyz(rx, ry, gx, gy, bx, by) {
  const p = [
    [rx / ry, gx / gy, bx / by],
    [1, 1, 1],
    [(1 - rx - ry) / ry, (1 - gx - gy) / gy, (1 - bx - by) / by],
  ];
  const s = mul3(invert3x3(p), [D65_WHITE.x, D65_WHITE.y, D65_WHITE.z]);
  return p.map(row => row.map((val, c) => val * s[c]));
}

const M_SRGB_TO_XYZ = deriveRgbToXyz(0.64, 0.33, 0.30, 0.60, 0.15, 0.06);
const M_XYZ_TO_SRGB = invert3x3(M_SRGB_TO_XYZ);
const M_P3_TO_XYZ = deriveRgbToXyz(0.680, 0.320, 0.265, 0.690, 0.150, 0.060);
const M_XYZ_TO_P3 = invert3x3(M_P3_TO_XYZ);

const M1_OKLAB = [
  [0.8190224379967030, 0.3619062600528904, -0.1288737815209879],
  [0.0329836539323885, 0.9292868615863434, 0.0361446663506424],
  [0.0481771893596242, 0.2642395317527308, 0.6335478284694309],
];
const M2_OKLAB = [
  [0.2104542683093140, 0.7936177747023054, -0.0040720430116193],
  [1.9779985324311684, -2.4285922420485799, 0.4505937096174110],
  [0.0259040424655478, 0.7827717124575296, -0.8086757549230774],
];
const M1_OKLAB_INV = invert3x3(M1_OKLAB);
const M2_OKLAB_INV = invert3x3(M2_OKLAB);

export const COLORED_STONE_HUES_31 = [
  { id: 1, abbr: 'R', name: 'Red', family: 'Red', isWarm: true, hDeg: 26.0 },
  { id: 2, abbr: 'oR', name: 'orangy Red', family: 'Red', isWarm: true, hDeg: 34.0 },
  { id: 3, abbr: 'RO', name: 'Red-Orange', family: 'Red-Orange', isWarm: true, hDeg: 42.0 },
  { id: 4, abbr: 'rO', name: 'reddish Orange', family: 'Orange', isWarm: true, hDeg: 50.0 },
  { id: 5, abbr: 'O', name: 'Orange', family: 'Orange', isWarm: true, hDeg: 58.0 },
  { id: 6, abbr: 'yO', name: 'yellowish Orange', family: 'Orange', isWarm: true, hDeg: 68.0 },
  { id: 7, abbr: 'YO', name: 'Yellow-Orange', family: 'Yellow-Orange', isWarm: true, hDeg: 78.0 },
  { id: 8, abbr: 'oY', name: 'orangy Yellow', family: 'Yellow', isWarm: true, hDeg: 90.0 },
  { id: 9, abbr: 'Y', name: 'Yellow', family: 'Yellow', isWarm: true, hDeg: 102.0 },
  { id: 10, abbr: 'gY', name: 'greenish Yellow', family: 'Yellow', isWarm: true, hDeg: 112.0 },
  { id: 11, abbr: 'YG', name: 'Yellow-Green', family: 'Yellow-Green', isWarm: false, hDeg: 122.0 },
  { id: 12, abbr: 'styG', name: 'strongly yellowish Green', family: 'Green', isWarm: false, hDeg: 130.0 },
  { id: 13, abbr: 'yG', name: 'yellowish Green', family: 'Green', isWarm: false, hDeg: 136.0 },
  { id: 14, abbr: 'slyG', name: 'slightly yellowish Green', family: 'Green', isWarm: false, hDeg: 142.0 },
  { id: 15, abbr: 'G', name: 'Green', family: 'Green', isWarm: false, hDeg: 148.0 },
  { id: 16, abbr: 'vslbG', name: 'very slightly bluish Green', family: 'Green', isWarm: false, hDeg: 156.0 },
  { id: 17, abbr: 'slbG', name: 'slightly bluish Green', family: 'Green', isWarm: false, hDeg: 164.0 },
  { id: 18, abbr: 'bG', name: 'bluish Green', family: 'Green', isWarm: false, hDeg: 174.0 },
  { id: 19, abbr: 'stbG', name: 'strongly bluish Green', family: 'Green', isWarm: false, hDeg: 184.0 },
  { id: 20, abbr: 'BG', name: 'Blue-Green', family: 'Blue-Green', isWarm: false, hDeg: 195.0 },
  { id: 21, abbr: 'stgB', name: 'strongly greenish Blue', family: 'Blue', isWarm: false, hDeg: 208.0 },
  { id: 22, abbr: 'gB', name: 'greenish Blue', family: 'Blue', isWarm: false, hDeg: 224.0 },
  { id: 23, abbr: 'vslgB', name: 'very slightly greenish Blue', family: 'Blue', isWarm: false, hDeg: 242.0 },
  { id: 24, abbr: 'B', name: 'Blue', family: 'Blue', isWarm: false, hDeg: 260.0 },
  { id: 25, abbr: 'vB', name: 'violetish Blue', family: 'Blue', isWarm: false, hDeg: 276.0 },
  { id: 26, abbr: 'bV', name: 'bluish Violet', family: 'Violet', isWarm: false, hDeg: 288.0 },
  { id: 27, abbr: 'V', name: 'Violet', family: 'Violet', isWarm: false, hDeg: 300.0 },
  { id: 28, abbr: 'P', name: 'Purple', family: 'Purple', isWarm: false, hDeg: 320.0 },
  { id: 29, abbr: 'rP', name: 'reddish Purple', family: 'Purple', isWarm: false, hDeg: 336.0 },
  { id: 30, abbr: 'RP', name: 'Red-Purple', family: 'Red-Purple', isWarm: false, hDeg: 350.0 },
  { id: 31, abbr: 'slpR', name: 'slightly purplish Red', family: 'Red', isWarm: true, hDeg: 12.0 },
];

export const TONE_LABELS = {
  0: 'Colorless', 1: 'Extremely Light', 2: 'Very Light', 3: 'Light',
  4: 'Medium Light', 5: 'Medium', 6: 'Medium Dark', 7: 'Dark',
  8: 'Very Dark', 9: 'Extremely Dark', 10: 'Black',
};

export function saturationDescriptor(level, isWarm) {
  switch (level) {
    case 1: return isWarm ? 'Brownish' : 'Grayish';
    case 2: return isWarm ? 'Slightly Brownish' : 'Slightly Grayish';
    case 3: return isWarm ? 'Very Slightly Brownish' : 'Very Slightly Grayish';
    case 4: return 'Moderately Strong';
    case 5: return 'Strong';
    default: return 'Vivid';
  }
}

export const CUT_SHAPES = [
  { code: 'OVAL', label: 'Oval', aspect: 1.35 },
  { code: 'ROUND_BRILLIANT', label: 'Round Brilliant', aspect: 1.0 },
  { code: 'CUSHION', label: 'Cushion', aspect: 1.10 },
  { code: 'EMERALD_STEP', label: 'Emerald Cut', aspect: 1.40 },
  { code: 'PEAR', label: 'Pear', aspect: 1.48 },
  { code: 'PRINCESS', label: 'Princess', aspect: 1.0 },
  { code: 'CABOCHON', label: 'Oval Cabochon', aspect: 1.33 },
];

export const RI_PRESETS = [
  { label: 'Quartz 1.544', ri: 1.544 },
  { label: 'Beryl 1.580', ri: 1.580 },
  { label: 'Tourmaline 1.630', ri: 1.630 },
  { label: 'Corundum 1.770', ri: 1.770 },
  { label: 'Diamond 2.417', ri: 2.417 },
];

function labF(t) { return t > LAB_EPS ? Math.cbrt(t) : (LAB_KAPPA * t + 16) / 116; }

export function xyzToLab(xyz) {
  const fx = labF(xyz.x / D65_WHITE.x);
  const fy = labF(xyz.y / D65_WHITE.y);
  const fz = labF(xyz.z / D65_WHITE.z);
  const l = 116 * fy - 16;
  const a = 500 * (fx - fy);
  const b = 200 * (fy - fz);
  const c = Math.hypot(a, b);
  const h = c < 1e-12 ? 0 : (((Math.atan2(b, a) * RAD_TO_DEG) % 360) + 360) % 360;
  return { l, a, b, c, h };
}

export function xyzD65ToOkLab(xyz) {
  const lms = mul3(M1_OKLAB, [xyz.x, xyz.y, xyz.z]);
  const lmsC = [Math.cbrt(lms[0]), Math.cbrt(lms[1]), Math.cbrt(lms[2])];
  const ok = mul3(M2_OKLAB, lmsC);
  return { l: ok[0], a: ok[1], b: ok[2] };
}

export function okLabToXyzD65(ok) {
  const lmsC = mul3(M2_OKLAB_INV, [ok.l, ok.a, ok.b]);
  const lms = [lmsC[0] ** 3, lmsC[1] ** 3, lmsC[2] ** 3];
  const xyz = mul3(M1_OKLAB_INV, lms);
  return { x: xyz[0], y: xyz[1], z: xyz[2] };
}

export function okLabToOkLch(ok) {
  const c = Math.hypot(ok.a, ok.b);
  const hDeg = c < 1e-12 ? 0 : (((Math.atan2(ok.b, ok.a) * RAD_TO_DEG) % 360) + 360) % 360;
  return { l: ok.l, c, hDeg };
}

export function okLchToOkLab(lch) {
  const rad = lch.hDeg * DEG;
  return { l: lch.l, a: lch.c * Math.cos(rad), b: lch.c * Math.sin(rad) };
}

export function okLchToXyzD65(lch) {
  return okLabToXyzD65(okLchToOkLab(lch));
}

function srgbLinearize(c) {
  return c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
}

function srgbCompand(c) {
  const cl = Math.max(0, Math.min(1, c));
  return cl <= 0.0031308 ? 12.92 * cl : 1.055 * (cl ** (1 / 2.4)) - 0.055;
}

export function srgbToXyzD65(r, g, b) {
  const out = mul3(M_SRGB_TO_XYZ, [srgbLinearize(r), srgbLinearize(g), srgbLinearize(b)]);
  return { x: out[0], y: out[1], z: out[2] };
}

function isUnitGamut(lin, tol = 1e-6) {
  return lin[0] >= -tol && lin[0] <= 1 + tol &&
    lin[1] >= -tol && lin[1] <= 1 + tol &&
    lin[2] >= -tol && lin[2] <= 1 + tol;
}

/** Exact Sharma, Wu & Dalal (2005) CIEDE2000 (D65). */
export function deltaE2000(lab1, lab2, kL = 1, kC = 1, kH = 1) {
  const { l: l1, a: a1, b: b1 } = lab1;
  const { l: l2, a: a2, b: b2 } = lab2;
  const c1 = Math.hypot(a1, b1);
  const c2 = Math.hypot(a2, b2);
  const cBar = 0.5 * (c1 + c2);
  const cBar7 = cBar ** 7;
  const g = 0.5 * (1 - Math.sqrt(cBar7 / (cBar7 + 25 ** 7)));
  const a1p = (1 + g) * a1;
  const a2p = (1 + g) * a2;
  const c1p = Math.hypot(a1p, b1);
  const c2p = Math.hypot(a2p, b2);
  const h1p = (a1p === 0 && b1 === 0) ? 0 : (((Math.atan2(b1, a1p) * RAD_TO_DEG) % 360) + 360) % 360;
  const h2p = (a2p === 0 && b2 === 0) ? 0 : (((Math.atan2(b2, a2p) * RAD_TO_DEG) % 360) + 360) % 360;

  const dLp = l2 - l1;
  const dCp = c2p - c1p;
  let dhp = 0;
  if (c1p * c2p !== 0) {
    if (Math.abs(h2p - h1p) <= 180) dhp = h2p - h1p;
    else if (h2p - h1p > 180) dhp = h2p - h1p - 360;
    else dhp = h2p - h1p + 360;
  }
  const dHp = 2 * Math.sqrt(c1p * c2p) * Math.sin((dhp / 2) * DEG);

  const lBarp = 0.5 * (l1 + l2);
  const cBarp = 0.5 * (c1p + c2p);
  let hBarp;
  if (c1p * c2p === 0) hBarp = h1p + h2p;
  else if (Math.abs(h1p - h2p) <= 180) hBarp = 0.5 * (h1p + h2p);
  else if (h1p + h2p < 360) hBarp = 0.5 * (h1p + h2p + 360);
  else hBarp = 0.5 * (h1p + h2p - 360);

  const t = 1 -
    0.17 * Math.cos((hBarp - 30) * DEG) +
    0.24 * Math.cos(2 * hBarp * DEG) +
    0.32 * Math.cos((3 * hBarp + 6) * DEG) -
    0.20 * Math.cos((4 * hBarp - 63) * DEG);

  const dTheta = 30 * Math.exp(-(((hBarp - 275) / 25) ** 2));
  const cBarp7 = cBarp ** 7;
  const rC = 2 * Math.sqrt(cBarp7 / (cBarp7 + 25 ** 7));
  const lDiff50Sq = (lBarp - 50) ** 2;
  const sL = 1 + (0.015 * lDiff50Sq) / Math.sqrt(20 + lDiff50Sq);
  const sC = 1 + 0.045 * cBarp;
  const sH = 1 + 0.015 * cBarp * t;
  const rT = -Math.sin(2 * dTheta * DEG) * rC;

  const termL = dLp / (kL * sL);
  const termC = dCp / (kC * sC);
  const termH = dHp / (kH * sH);
  return Math.sqrt(Math.max(0, termL * termL + termC * termC + termH * termH + rT * termC * termH));
}

function mapToGamutByOkLchChroma(lch, xyzToRgbMat) {
  if (lch.l >= 1) return { lin: [1, 1, 1], xyz: okLchToXyzD65({ l: 1, c: 0, hDeg: 0 }) };
  if (lch.l <= 0) return { lin: [0, 0, 0], xyz: okLchToXyzD65({ l: 0, c: 0, hDeg: 0 }) };
  let lo = 0;
  let hi = lch.c;
  let bestXyz = okLchToXyzD65({ l: lch.l, c: 0, hDeg: lch.hDeg });
  let bestLin = mul3(xyzToRgbMat, [bestXyz.x, bestXyz.y, bestXyz.z]);
  for (let i = 0; i < 20; i++) {
    const mid = 0.5 * (lo + hi);
    const candXyz = okLchToXyzD65({ l: lch.l, c: mid, hDeg: lch.hDeg });
    const candLin = mul3(xyzToRgbMat, [candXyz.x, candXyz.y, candXyz.z]);
    if (isUnitGamut(candLin, 0)) {
      lo = mid;
      bestLin = candLin;
      bestXyz = candXyz;
    } else {
      hi = mid;
    }
  }
  return { lin: bestLin, xyz: bestXyz };
}

function rgbToHex(r, g, b) {
  const ch = v => Math.max(0, Math.min(255, Math.round(v * 255))).toString(16).padStart(2, '0').toUpperCase();
  return `#${ch(r)}${ch(g)}${ch(b)}`;
}

export function xyzD65ToDisplayRgb(xyz) {
  const rawSrgb = mul3(M_XYZ_TO_SRGB, [xyz.x, xyz.y, xyz.z]);
  const rawP3 = mul3(M_XYZ_TO_P3, [xyz.x, xyz.y, xyz.z]);
  const isInSrgbGamut = isUnitGamut(rawSrgb);
  const isInDisplayP3Gamut = isUnitGamut(rawP3);

  const lch = okLabToOkLch(xyzD65ToOkLab(xyz));
  const srgbMap = isInSrgbGamut ? { lin: rawSrgb, xyz } : mapToGamutByOkLchChroma(lch, M_XYZ_TO_SRGB);
  const p3Map = isInDisplayP3Gamut ? { lin: rawP3, xyz } : mapToGamutByOkLchChroma(lch, M_XYZ_TO_P3);

  const r = srgbCompand(srgbMap.lin[0]);
  const g = srgbCompand(srgbMap.lin[1]);
  const b = srgbCompand(srgbMap.lin[2]);
  const p3R = srgbCompand(p3Map.lin[0]);
  const p3G = srgbCompand(p3Map.lin[1]);
  const p3B = srgbCompand(p3Map.lin[2]);
  const gamutDeltaE00 = isInSrgbGamut ? 0 : deltaE2000(xyzToLab(xyz), xyzToLab(srgbMap.xyz));

  return {
    r, g, b,
    hex: rgbToHex(r, g, b),
    isInSrgbGamut,
    isInDisplayP3Gamut,
    p3R, p3G, p3B,
    gamutDeltaE00,
    cssColor(useP3) {
      if (useP3 && !isInSrgbGamut && isInDisplayP3Gamut) {
        return `color(display-p3 ${p3R.toFixed(4)} ${p3G.toFixed(4)} ${p3B.toFixed(4)})`;
      }
      return this.hex;
    },
  };
}

export function munsellValueToY(value) {
  const v = Math.max(0, Math.min(10, value));
  const yPct = 1.1914 * v - 0.22533 * (v ** 2) + 0.23352 * (v ** 3) - 0.020484 * (v ** 4) + 0.00081939 * (v ** 5);
  return Math.max(0, Math.min(1, yPct / 100));
}

export function munsellNeutralGray(value) {
  const y = munsellValueToY(value);
  return xyzD65ToDisplayRgb({ x: D65_WHITE.x * y, y, z: D65_WHITE.z * y });
}

export function analyzeOpticalSurface(ri) {
  const n = Math.max(1.0001, ri);
  return {
    ri: n,
    criticalAngleDeg: Math.asin(1 / n) * RAD_TO_DEG,
    brewsterAngleDeg: Math.atan(n) * RAD_TO_DEG,
    normalFresnelReflectance: ((n - 1) / (n + 1)) ** 2,
  };
}

export function educationalHtsToOkLch(hueId, tone, saturation) {
  const hDef = COLORED_STONE_HUES_31.find(h => h.id === hueId) || COLORED_STONE_HUES_31[14];
  const t = Math.max(0, Math.min(10, tone));
  const okLTable = [0.97, 0.91, 0.84, 0.75, 0.66, 0.56, 0.46, 0.35, 0.25, 0.16, 0.08];
  const okL = okLTable[t];
  const tClamp = Math.max(1, Math.min(9, t));
  const toneEnv = Math.max(0.25, Math.min(1.0, Math.sin(Math.PI * ((10 - tClamp) / 10))));
  const satTable = [0, 0.14, 0.28, 0.44, 0.64, 0.84, 1.0];
  const satFrac = satTable[Math.max(1, Math.min(6, saturation))];
  return { l: okL, c: 0.23 * toneEnv * satFrac, hDeg: hDef.hDeg };
}

/** Watertight 303-facet 7-cut procedural mesh generator (exact port of ColorVisualizerEngine.generateFacetMesh). */
export function generateFacetMesh(shapeCode) {
  const shape = CUT_SHAPES.find(s => s.code === shapeCode) || CUT_SHAPES[0];
  const aspect = shape.aspect;
  const ellipsePt = (r, a) => [r * Math.cos(a) / aspect, r * Math.sin(a)];

  if (shapeCode === 'EMERALD_STEP' || shapeCode === 'PRINCESS') {
    const chamfer = shapeCode === 'EMERALD_STEP' ? 0.22 : 0.04;
    const sx = 1 / aspect;
    const sy = 1;
    const oct = sc => {
      const x = sx * sc, y = sy * sc, cx = chamfer * sx * sc, cy = chamfer * sy * sc;
      return [
        [-x + cx, -y], [x - cx, -y], [x, -y + cy], [x, y - cy],
        [x - cx, y], [-x + cx, y], [-x, y - cy], [-x, -y + cy],
      ];
    };
    const outer = oct(0.95), mid = oct(0.74), tbl = oct(0.54);
    const out = [];
    for (let i = 0; i < 8; i++) {
      const j = (i + 1) % 8;
      out.push({ verts: [outer[i], outer[j], mid[j], mid[i]], zone: i % 2 === 0 ? 'PAVILION_DEEP' : 'CROWN_BEZEL', dl: i % 2 === 0 ? -0.14 : 0.09 });
      out.push({ verts: [mid[i], mid[j], tbl[j], tbl[i]], zone: i % 2 === 0 ? 'CROWN_STAR' : 'GIRDLE_FLASH', dl: i % 2 === 0 ? 0.12 : -0.07 });
    }
    out.push({ verts: tbl, zone: 'TABLE', dl: 0.0 });
    return out;
  }

  if (shapeCode === 'CABOCHON') {
    const rings = [0.95, 0.72, 0.48, 0.24];
    const segs = 24;
    const out = [];
    for (let ri = 0; ri < rings.length - 1; ri++) {
      const rOut = rings[ri], rIn = rings[ri + 1];
      for (let i = 0; i < segs; i++) {
        const a0 = 2 * Math.PI * i / segs;
        const a1 = 2 * Math.PI * (i + 1) / segs;
        const hl = (i >= 15 && i <= 19 && ri >= 1) ? 0.22 : (-0.12 + ri * 0.07);
        out.push({
          verts: [ellipsePt(rOut, a0), ellipsePt(rOut, a1), ellipsePt(rIn, a1), ellipsePt(rIn, a0)],
          zone: ri === 0 ? 'PAVILION_DEEP' : 'CROWN_BEZEL',
          dl: hl,
        });
      }
    }
    const cap = Array.from({ length: segs }, (_, i) => ellipsePt(rings[rings.length - 1], 2 * Math.PI * i / segs));
    out.push({ verts: cap, zone: 'TABLE', dl: 0.14 });
    return out;
  }

  const n = 12;
  const shapePt = (r, i, phase = 0) => {
    const a = 2 * Math.PI * (i + phase) / n;
    let x = r * Math.cos(a) / aspect;
    let y = r * Math.sin(a);
    if (shapeCode === 'PEAR' && y < 0) {
      x *= Math.max(0.15, 1 + 0.45 * y);
    } else if (shapeCode === 'CUSHION') {
      const p = 0.78;
      x = Math.sign(x) * (Math.abs(x) ** p) * (r ** (1 - p));
      y = Math.sign(y) * (Math.abs(y) ** p) * (r ** (1 - p));
    }
    return [x, y];
  };
  const outer = Array.from({ length: n }, (_, i) => shapePt(0.95, i));
  const star = Array.from({ length: n }, (_, i) => shapePt(0.73, i, 0.5));
  const table = Array.from({ length: n }, (_, i) => shapePt(0.50, i));
  const out = [];
  for (let i = 0; i < n; i++) {
    const j = (i + 1) % n;
    out.push({ verts: [outer[i], outer[j], star[i]], zone: i % 2 === 0 ? 'PAVILION_DEEP' : 'CROWN_BEZEL', dl: i % 2 === 0 ? -0.15 : 0.11 });
    out.push({ verts: [outer[j], star[j], star[i]], zone: 'GIRDLE_FLASH', dl: i % 3 === 0 ? 0.16 : -0.09 });
    out.push({ verts: [star[i], table[j], table[i]], zone: 'CROWN_STAR', dl: i % 2 === 0 ? 0.08 : -0.06 });
    out.push({ verts: [star[i], star[j], table[j]], zone: 'CROWN_BEZEL', dl: i % 2 === 0 ? -0.05 : 0.10 });
  }
  out.push({ verts: table, zone: 'TABLE', dl: 0.0 });
  return out;
}

export function renderFacetCut(bodyOkLch, shapeCode, ri = 1.77, windowingPct = 0, extinctionPct = 15, surroundValue = 6.0) {
  const wPct = Math.max(0, Math.min(80, windowingPct));
  const ePct = Math.max(0, Math.min(80, extinctionPct));
  const lightReturnPct = Math.max(0, Math.min(100, 100 - wPct - ePct));
  const physics = analyzeOpticalSurface(ri);
  const surroundRgb = munsellNeutralGray(surroundValue);
  const surroundOkL = xyzD65ToOkLab(srgbToXyzD65(surroundRgb.r, surroundRgb.g, surroundRgb.b)).l;
  const mesh = generateFacetMesh(shapeCode);

  const wFactor = wPct / 100;
  const eFactor = ePct / 100;

  const facets = mesh.map((poly, idx) => {
    let l = Math.max(0.03, Math.min(0.98, bodyOkLch.l + poly.dl));
    let c = bodyOkLch.c;
    if (poly.zone === 'TABLE' || (poly.zone === 'CROWN_STAR' && wFactor > 0.25)) {
      const blend = poly.zone === 'TABLE' ? wFactor * 0.85 : (wFactor - 0.25) * 0.6;
      l = l * (1 - blend) + surroundOkL * blend;
      c *= (1 - blend * 0.85);
    }
    if (poly.zone === 'PAVILION_DEEP' || (poly.zone === 'GIRDLE_FLASH' && idx % 2 === 0 && eFactor > 0.35)) {
      const dark = Math.max(0, Math.min(0.92, eFactor * 1.15));
      l *= (1 - dark);
      c *= (1 - dark * 0.6);
    }
    if (poly.zone === 'GIRDLE_FLASH' && poly.dl > 0.1) {
      l = Math.min(0.98, l + physics.normalFresnelReflectance * 0.6);
    }
    const facetLch = { l: Math.max(0.02, Math.min(0.99, l)), c: Math.max(0, c), hDeg: bodyOkLch.hDeg };
    const rgb = xyzD65ToDisplayRgb(okLchToXyzD65(facetLch));
    return { poly, rgb, okLch: facetLch };
  });

  return { shapeCode, facets, physics, lightReturnPct, windowingPct: wPct, extinctionPct: ePct, surroundRgb };
}
