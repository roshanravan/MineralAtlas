/**
 * MineralAtlas Web — Local Mineral Bookmarks Shelf Engine (Scoped Lite, Pure JS, zero DOM)
 *
 * Manages browser localStorage-backed favorite mineral IDs tied to the text-only
 * ref-mineralogy and calc-compare-minerals Web views, with explicit JSON export/import
 * and one-click Compare handoff.
 *
 * Clearly NOT an encrypted vault replacement — browser storage can be cleared by the OS/browser.
 */

export const MINERAL_BOOKMARKS_STORAGE_KEY = 'mineralatlas-mineral-bookmarks-v1';

let _pendingCompareIds = null;

function defaultStorage() {
  try {
    return typeof localStorage !== 'undefined' ? localStorage : null;
  } catch {
    return null;
  }
}

export function loadFavoriteMineralIds(storage = defaultStorage()) {
  if (!storage) return [];
  try {
    const raw = JSON.parse(storage.getItem(MINERAL_BOOKMARKS_STORAGE_KEY) || '[]');
    if (!Array.isArray(raw)) return [];
    const seen = new Set();
    const out = [];
    for (const v of raw) {
      const id = Number(v);
      if (Number.isInteger(id) && id > 0 && !seen.has(id)) {
        seen.add(id);
        out.push(id);
      }
    }
    return out;
  } catch {
    return [];
  }
}

export function saveFavoriteMineralIds(ids, storage = defaultStorage()) {
  const clean = [];
  const seen = new Set();
  for (const v of ids || []) {
    const id = Number(v);
    if (Number.isInteger(id) && id > 0 && !seen.has(id)) {
      seen.add(id);
      clean.push(id);
    }
  }
  if (storage) {
    try {
      storage.setItem(MINERAL_BOOKMARKS_STORAGE_KEY, JSON.stringify(clean));
    } catch {}
  }
  return clean;
}

export function isFavoriteMineral(id, storage = defaultStorage()) {
  return loadFavoriteMineralIds(storage).includes(Number(id));
}

export function toggleFavoriteMineral(id, storage = defaultStorage()) {
  const num = Number(id);
  const cur = loadFavoriteMineralIds(storage);
  const next = cur.includes(num) ? cur.filter(x => x !== num) : [...cur, num];
  saveFavoriteMineralIds(next, storage);
  return { ids: next, saved: next.includes(num) };
}

export function setPendingCompareIds(ids) {
  const clean = (ids || []).map(Number).filter(n => Number.isInteger(n) && n > 0).slice(0, 4);
  _pendingCompareIds = clean.length >= 2 ? clean : null;
}

export function consumePendingCompareIds() {
  const out = _pendingCompareIds;
  _pendingCompareIds = null;
  return out;
}

export function exportMineralBookmarksPayload(ids, mineralogyData) {
  const items = (ids || [])
    .map(id => mineralogyData?.byId?.get(id))
    .filter(Boolean)
    .map(m => ({ id: m.id, name: m.name, formula: m.formula || '', crystalSystem: m.crystalSystem || '' }));
  return {
    schema: 'mineralatlas.web.mineral_bookmarks.v1',
    exportedAtIso: new Date().toISOString(),
    note: 'MineralAtlas Web Lite browser bookmark export (non-encrypted).',
    ids: items.map(i => i.id),
    minerals: items,
  };
}

export function parseImportedMineralBookmarks(jsonText, mineralogyData) {
  const parsed = JSON.parse(String(jsonText || ''));
  const candidateIds = [];
  const seen = new Set();
  const pushValid = id => {
    const num = Number(id);
    if (!Number.isInteger(num) || num <= 0 || seen.has(num)) return;
    if (mineralogyData?.byId && !mineralogyData.byId.has(num)) return;
    seen.add(num);
    candidateIds.push(num);
  };

  if (Array.isArray(parsed)) {
    for (const v of parsed) pushValid(typeof v === 'object' ? v?.id : v);
  } else if (parsed && typeof parsed === 'object') {
    if (Array.isArray(parsed.ids)) {
      for (const v of parsed.ids) pushValid(v);
    }
    if (Array.isArray(parsed.minerals)) {
      for (const item of parsed.minerals) {
        if (item?.id != null) pushValid(item.id);
        else if (item?.name && mineralogyData?.byName) {
          const hit = mineralogyData.byName.get(String(item.name).trim().toLowerCase());
          if (hit) pushValid(hit.id);
        }
      }
    }
  } else {
    throw new Error('Unsupported bookmark JSON structure.');
  }
  return candidateIds;
}
