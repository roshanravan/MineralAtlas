/**
 * MineralAtlas Web — Diamond Shapes & Cuts Engine (Scoped / Lite, Pure JS, zero DOM)
 *
 * Exact read-only port of CutVectorStore (MAV1 binary decoder) & CutReference filtering
 * from Android CutLibrary.kt:
 * - Lazy-loads docs/web/data/cuts_catalog.json (2,347 cuts: 50 Classic Pinkish Illustrations + 2,297 Vector Line Drawings)
 * - Classic plates (50 cuts + 49 side profiles = 99 WebPs in docs/web/data/cuts_classic/, 2.60 MiB) load one plate at a time on demand
 * - Technical vector cuts decode lazily from docs/web/data/cuts_vectors.bin (2.75 MiB MAV1 binary) into theme-adaptive inline SVG
 * - Intentionally omits the 24.7 MiB raster WMF archive (4,595 files) for lean Web PWA delivery.
 */

const CATALOG_URL = new URL('../../data/cuts_catalog.json', import.meta.url).href;
const VECTORS_URL = new URL('../../data/cuts_vectors.bin', import.meta.url).href;
const CLASSIC_BASE_URL = new URL('../../data/cuts_classic/', import.meta.url).href;

let _catalog = null;
let _catalogInflight = null;
let _vecBuffer = null;
let _vecIndex = null;
let _vecInflight = null;
const _decodedCache = new Map();

export const CUT_STYLES_RENDER = [
  { id: 'auto', label: 'Theme Adaptive' },
  { id: 'blue', label: 'Professional Blue' },
  { id: 'cyan', label: 'Bright Cyan' },
  { id: 'monochrome', label: 'Monochrome' },
];

export const CUT_STROKES = [
  { id: 'fine', label: 'Fine', width: 1.0 },
  { id: 'standard', label: 'Standard', width: 1.65 },
  { id: 'bold', label: 'Bold', width: 2.35 },
];

export const CUT_TABLE_RANGES = [
  { id: 'ALL', label: 'Any Table %', min: 0, max: 100 },
  { id: 'LT55', label: '< 55%', min: 1, max: 54 },
  { id: '55_62', label: '55\u201362%', min: 55, max: 62 },
  { id: '63_70', label: '63\u201370%', min: 63, max: 70 },
  { id: 'GT70', label: '> 70%', min: 71, max: 99 },
];

export function classicImageUrl(filename) {
  return filename ? `${CLASSIC_BASE_URL}${filename}` : '';
}

export async function loadCutsCatalog(fetchImpl = globalThis.fetch) {
  if (_catalog) return _catalog;
  if (_catalogInflight) return _catalogInflight;
  _catalogInflight = Promise.resolve()
    .then(() => fetchImpl(CATALOG_URL))
    .then(resp => {
      if (!resp || !resp.ok) throw new Error(`Failed to load cuts_catalog.json (${resp?.status ?? 'network'})`);
      return resp.json();
    })
    .then(json => {
      const cuts = (json.cuts || []).map(c => ({
        id: c.id,
        vectorId: c.vid || c.id,
        name: c.n,
        commonLabel: c.cl || null,
        title: c.cm && c.cl ? c.cl : c.n,
        family: c.f || 'Other',
        group: c.g || '',
        style: c.st || 'Other',
        browseCategory: c.bc || 'standard',
        collection: c.col || 'vector',
        isClassic: c.col === 'classic',
        isCommon: Boolean(c.cm),
        plateOrder: c.po ?? null,
        sourcePlate: c.sp || '',
        imageFile: c.img || null,
        sideFile: c.side || null,
        description: c.d || '',
        tablePercent: c.tp ?? null,
        cuttingStyle: c.cs || '',
        views: c.v || [],
        aliases: c.al || [],
        _hay: [c.n, c.cl, c.f, c.g, c.st, c.cs, c.sp, c.d, (c.al || []).join(' '), (c.v || []).join(' '), c.tp != null ? `${c.tp}% table` : ''].join(' ').toLowerCase(),
      }));
      const byId = new Map(cuts.map(c => [c.id, c]));
      _catalog = {
        counts: json.counts || { total: cuts.length },
        families: json.families || [],
        styles: json.styles || [],
        cuts,
        byId,
      };
      return _catalog;
    })
    .finally(() => {
      _catalogInflight = null;
    });
  return _catalogInflight;
}

/**
 * Parses the MAV1 binary directory from cuts_vectors.bin (exact mirror of CutVectorStore.parseDirectory in CutLibrary.kt).
 */
export function parseVectorsDirectory(arrayBuffer) {
  const bytes = new Uint8Array(arrayBuffer);
  if (bytes.length < 8) return new Map();
  if (bytes[0] !== 0x4D || bytes[1] !== 0x41 || bytes[2] !== 0x56 || bytes[3] !== 0x31) {
    throw new Error('Invalid MAV1 magic header in cuts_vectors.bin');
  }
  const view = new DataView(arrayBuffer);
  const decoder = new TextDecoder('utf-8');
  let pos = 4;
  const count = view.getInt32(pos, true);
  pos += 4;
  const index = new Map();
  for (let i = 0; i < count; i++) {
    if (pos + 2 > bytes.length) break;
    const idLen = view.getUint16(pos, true);
    pos += 2;
    if (pos + idLen + 8 > bytes.length) break;
    const id = decoder.decode(bytes.subarray(pos, pos + idLen));
    pos += idLen;
    const off = view.getInt32(pos, true);
    const len = view.getInt32(pos + 4, true);
    pos += 8;
    index.set(id, { off, len });
  }
  return index;
}

/**
 * Decodes a single vector cut payload (exact mirror of CutVectorStore.decodePayload in CutLibrary.kt).
 */
export function decodeVectorPayload(arrayBuffer, off, len) {
  if (off < 0 || len < 10 || off + len > arrayBuffer.byteLength) return null;
  const view = new DataView(arrayBuffer, off, len);
  const aspectWidth = Math.max(1, view.getFloat32(0, true));
  const aspectHeight = Math.max(1, view.getFloat32(4, true));
  const polyCount = view.getUint16(8, true);
  let pos = 10;
  const polylines = [];
  for (let i = 0; i < polyCount; i++) {
    if (pos + 3 > len) break;
    const style = view.getUint8(pos);
    const ptCount = view.getUint16(pos + 1, true);
    pos += 3;
    if (pos + ptCount * 4 > len) break;
    const points = [];
    for (let j = 0; j < ptCount; j++) {
      const x = view.getUint16(pos, true) / 65535;
      const y = view.getUint16(pos + 2, true) / 65535;
      pos += 4;
      points.push([x, y]);
    }
    polylines.push({ style, points });
  }
  return { aspectWidth, aspectHeight, polylines };
}

export async function loadVectorsBinary(fetchImpl = globalThis.fetch) {
  if (_vecBuffer && _vecIndex) return { buffer: _vecBuffer, index: _vecIndex };
  if (_vecInflight) return _vecInflight;
  _vecInflight = Promise.resolve()
    .then(() => fetchImpl(VECTORS_URL))
    .then(resp => {
      if (!resp || !resp.ok) throw new Error(`Failed to load cuts_vectors.bin (${resp?.status ?? 'network'})`);
      return resp.arrayBuffer();
    })
    .then(buf => {
      _vecBuffer = buf;
      _vecIndex = parseVectorsDirectory(buf);
      return { buffer: _vecBuffer, index: _vecIndex };
    })
    .finally(() => {
      _vecInflight = null;
    });
  return _vecInflight;
}

export function getDecodedVector(vectorId) {
  if (!_vecBuffer || !_vecIndex) return null;
  if (_decodedCache.has(vectorId)) return _decodedCache.get(vectorId);
  const entry = _vecIndex.get(vectorId);
  if (!entry) return null;
  const decoded = decodeVectorPayload(_vecBuffer, entry.off, entry.len);
  if (decoded) {
    if (_decodedCache.size > 240) {
      const firstKey = _decodedCache.keys().next().value;
      _decodedCache.delete(firstKey);
    }
    _decodedCache.set(vectorId, decoded);
  }
  return decoded;
}

export function renderVectorToSvg(drawing, {
  strokeColor = 'currentColor',
  strokeWidth = 1.65,
  size = 320,
  title = 'Diamond Cut Vector',
} = {}) {
  if (!drawing) return '';
  const pad = 16;
  const scale = (size - pad * 2) / Math.max(drawing.aspectWidth, drawing.aspectHeight);
  const w = drawing.aspectWidth * scale;
  const h = drawing.aspectHeight * scale;
  const ox = (size - w) / 2;
  const oy = (size - h) / 2;

  const paths = drawing.polylines.map(pl => {
    if (!pl.points.length) return '';
    const pts = pl.points.map(([x, y]) => `${(ox + x * w).toFixed(2)},${(oy + y * h).toFixed(2)}`).join(' ');
    const dash = pl.style === 1 ? ' stroke-dasharray="5,4"' : (pl.style === 2 ? ' stroke-dasharray="2,3"' : '');
    return `<polyline points="${pts}" fill="none" stroke="${strokeColor}" stroke-width="${strokeWidth}" stroke-linecap="round" stroke-linejoin="round"${dash} />`;
  }).join('');

  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${size} ${size}" width="100%" height="100%" role="img" aria-label="${String(title).replace(/"/g, '&quot;')}">${paths}</svg>`;
}

export function filterCuts(catalog, {
  collection = 'classic', // 'classic' | 'vector' | 'all'
  category = 'ALL',       // 'ALL' | 'common' | 'historic' | 'specialty'
  family = 'ALL',
  tableRange = 'ALL',
  query = '',
  sort = 'plate',
  offset = 0,
  limit = 36,
} = {}) {
  if (!catalog) return { total: 0, rows: [] };
  const q = String(query || '').trim().toLowerCase();
  const tokens = q ? q.split(/\s+/).filter(Boolean) : [];
  const tr = CUT_TABLE_RANGES.find(r => r.id === tableRange) || CUT_TABLE_RANGES[0];

  const list = catalog.cuts.filter(c => {
    if (collection === 'classic' && !c.isClassic) return false;
    if (collection === 'vector' && c.isClassic) return false;
    if (category === 'common' && !c.isCommon) return false;
    if (category === 'historic' && c.browseCategory !== 'historic' && c.style !== 'Historic') return false;
    if (category === 'specialty' && c.browseCategory !== 'specialty') return false;
    if (family !== 'ALL' && c.family !== family) return false;
    if (tr.id !== 'ALL') {
      if (c.tablePercent == null || c.tablePercent < tr.min || c.tablePercent > tr.max) return false;
    }
    if (tokens.length && !tokens.every(t => c._hay.includes(t))) return false;
    return true;
  });

  list.sort((a, b) => {
    if (sort === 'name_asc') return a.title.localeCompare(b.title);
    if (sort === 'name_desc') return b.title.localeCompare(a.title);
    if (sort === 'family') return a.family.localeCompare(b.family) || a.title.localeCompare(b.title);
    if (sort === 'table_asc') return (a.tablePercent ?? 999) - (b.tablePercent ?? 999) || a.title.localeCompare(b.title);
    if (sort === 'table_desc') return (b.tablePercent ?? -1) - (a.tablePercent ?? -1) || a.title.localeCompare(b.title);
    // Default plate order: Classic first by plateOrder, then common, then alphabetical
    if (a.isClassic !== b.isClassic) return a.isClassic ? -1 : 1;
    if (a.isClassic && b.isClassic) return (a.plateOrder ?? 999) - (b.plateOrder ?? 999);
    if (a.isCommon !== b.isCommon) return a.isCommon ? -1 : 1;
    return a.title.localeCompare(b.title);
  });

  return { total: list.length, rows: list.slice(offset, offset + limit) };
}

export function formatCutCopySummary(cut) {
  if (!cut) return '';
  return [
    `MineralAtlas Web (Scoped Lite) \u2014 ${cut.title}`,
    `Collection: ${cut.isClassic ? 'Classic Pinkish Illustrations' : 'Technical Vector Line Drawings (MAV1 SVG)'}`,
    `Shape Family: ${cut.family} | Cutting Style: ${cut.cuttingStyle || cut.style} | Group: ${cut.group}`,
    cut.tablePercent != null ? `Table %: ${cut.tablePercent}%` : null,
    cut.sourcePlate ? `Source Plate: ${cut.sourcePlate}` : null,
    cut.sideFile ? 'Includes isolated Crown/Girdle/Pavilion side-profile illustration.' : null,
    cut.description ? `Description: ${cut.description}` : null,
  ].filter(Boolean).join('\n');
}
