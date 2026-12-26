/**
 * MineralAtlas Web — Gem & Mineral Dictionary & Optical Properties Engine (Pure JS, zero DOM)
 *
 * Mirrors Android DictionaryStore.kt & DictionaryCatalog.kt exactly:
 * - NFKD accent-stripped dictionaryKey() normalization
 * - Exact, alias/abbreviation, prefix, related, full-text & oneEditApart() typo suggestions
 * - Category, status, A–Z initial letter, and local bookmark filtering
 * - Lazy-loaded from docs/web/data/dictionary_index.json (4,410 entries: 318 curated + 4,092 mineral facts)
 */

const DATA_URL = new URL('../../data/dictionary_index.json', import.meta.url).href;

let _cache = null;
let _inflight = null;

export function dictionaryKey(text) {
  return String(text ?? '')
    .toLowerCase()
    .normalize('NFKD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[^\p{L}\p{N}]+/gu, ' ')
    .trim();
}

export function oneEditApart(a, b) {
  if (Math.abs(a.length - b.length) > 1) return false;
  if (a.length > b.length) return oneEditApart(b, a);
  let first = -1;
  for (let i = 0; i < a.length; i++) {
    if (a[i] !== b[i]) {
      first = i;
      break;
    }
  }
  if (first === -1) return true;
  if (a.length < b.length) {
    return a.slice(first) === b.slice(first + 1);
  }
  if (a.slice(first + 1) === b.slice(first + 1)) return true;
  return (
    first + 1 < a.length &&
    a[first] === b[first + 1] &&
    a[first + 1] === b[first] &&
    a.slice(first + 2) === b.slice(first + 2)
  );
}

function hydrateIndex(raw) {
  const catMap = {};
  for (const c of raw.categories || []) catMap[c.key] = c.label;
  const entries = (raw.entries || []).map(r => {
    const titleKey = dictionaryKey(r.t);
    const aliases = r.a || [];
    const abbr = r.ab || [];
    const related = r.r || [];
    const hist = r.hn || [];
    const profiles = r.p || [];
    const addCats = r.ac || [];
    const allCats = [r.c, ...addCats];
    const nameKeys = [...new Set([titleKey, ...aliases.map(dictionaryKey), ...abbr.map(dictionaryKey)].filter(Boolean))];
    const relKey = [...related, ...hist, ...profiles].map(dictionaryKey).join(' ');
    const meaningText = [r.d || '', r.fx || '', ...(r.sn || []).map(s => s.definition || '')].join(' ').toLowerCase();
    const citations = [...(r.cit || [])];
    if (r.pm) citations.push({ author: 'Pocket Minerals', edition: 'Historical mineral catalog', pages: [] });
    return {
      id: r.id,
      title: r.t,
      category: r.c,
      categoryLabel: catMap[r.c] || r.c,
      additionalCategories: addCats,
      allCategories: allCats,
      status: r.st || 'Current',
      definition: r.d || '',
      aliases,
      abbreviations: abbr,
      related,
      profiles,
      source: r.src || null,
      pages: r.pg || [],
      pronunciation: r.pr || null,
      note: r.n || null,
      senses: r.sn || [],
      citations,
      historicalNames: hist,
      facts: r.fx || '',
      initial: titleKey.slice(0, 1).toUpperCase(),
      _titleKey: titleKey,
      _nameKeys: nameKeys,
      _relKey: relKey,
      _meaning: meaningText,
      _allSearch: `${titleKey} ${nameKeys.join(' ')} ${relKey} ${meaningText}`,
    };
  });
  const byId = new Map();
  const byNameKey = new Map();
  for (const e of entries) {
    byId.set(e.id, e);
    for (const nk of e._nameKeys) {
      if (!byNameKey.has(nk)) byNameKey.set(nk, e);
    }
  }
  return {
    categories: raw.categories || [],
    statuses: raw.statuses || ['Current', 'Historical', 'Obsolete', 'Misleading', 'Commercial', 'Alternative'],
    counts: raw.counts || { total: entries.length },
    catMap,
    entries,
    byId,
    byNameKey,
  };
}

export function getDictionaryData() {
  return _cache;
}

export function setDictionaryData(raw) {
  _cache = hydrateIndex(raw);
  return _cache;
}

export async function loadDictionaryData(fetchImpl = globalThis.fetch) {
  if (_cache) return _cache;
  if (_inflight) return _inflight;
  _inflight = Promise.resolve()
    .then(() => fetchImpl(DATA_URL))
    .then(resp => {
      if (!resp || !resp.ok) throw new Error(`Failed to load dictionary_index.json (${resp?.status ?? 'network'})`);
      return resp.json();
    })
    .then(json => {
      _cache = hydrateIndex(json);
      return _cache;
    })
    .finally(() => {
      _inflight = null;
    });
  return _inflight;
}

export function findExactTerm(index, text) {
  if (!index) return null;
  const key = dictionaryKey(text);
  if (!key) return null;
  return index.byId.get(key) || index.byNameKey.get(key) || null;
}

export function searchDictionary(index, {
  text = '',
  category = '',
  status = '',
  letter = '',
  bookmarks = null,
  curatedOnly = false,
  offset = 0,
  limit = 60,
} = {}) {
  if (!index) return { total: 0, rows: [], fuzzy: false };
  const key = dictionaryKey(String(text).slice(0, 160));
  const words = key ? key.split(' ').filter(Boolean) : [];
  const bmSet = bookmarks ? new Set(bookmarks) : null;

  const base = [];
  for (const e of index.entries) {
    if (curatedOnly && !e.definition) continue;
    if (category && !e.allCategories.includes(category)) continue;
    if (status && e.status !== status) continue;
    if (letter && e.initial !== letter) continue;
    if (bmSet && !bmSet.has(e.id)) continue;
    base.push(e);
  }

  if (words.length === 0) {
    return {
      total: base.length,
      rows: base.slice(offset, offset + limit).map(e => ({ entry: e, match: null })),
      fuzzy: false,
    };
  }

  const hits = [];
  for (const e of base) {
    let allMatch = true;
    for (const w of words) {
      if (!e._allSearch.includes(w)) {
        allMatch = false;
        break;
      }
    }
    if (!allMatch) continue;
    let rank = 5;
    let label = 'Definition or property match';
    if (e._titleKey === key) {
      rank = 0;
      label = 'Exact term';
    } else if (e._nameKeys.includes(key)) {
      rank = 1;
      label = 'Alternative name or abbreviation';
    } else if (e._titleKey.startsWith(key)) {
      rank = 2;
      label = 'Name match';
    } else if (e._nameKeys.some(nk => nk.startsWith(key))) {
      rank = 3;
      label = 'Name match';
    } else if (e._relKey.includes(key)) {
      rank = 4;
      label = 'Related terminology';
    }
    hits.push({ entry: e, rank, match: label });
  }

  if (hits.length > 0) {
    hits.sort((a, b) => (a.rank - b.rank) || a.entry.title.localeCompare(b.entry.title));
    return {
      total: hits.length,
      rows: hits.slice(offset, offset + limit).map(h => ({ entry: h.entry, match: h.match })),
      fuzzy: false,
    };
  }

  // Fallback: single-word 1-edit typo match (exact parity with DictionaryStore.kt)
  if (words.length === 1 && key.length >= 4 && key.length <= 45) {
    const prefix = key.slice(0, 2);
    const fuzzy = [];
    for (const e of base) {
      if (e._nameKeys.some(nk => nk.startsWith(prefix) && oneEditApart(nk, key))) {
        fuzzy.push({ entry: e, match: 'Similar spelling' });
      }
    }
    return {
      total: fuzzy.length,
      rows: fuzzy.slice(offset, offset + limit),
      fuzzy: true,
    };
  }

  return { total: 0, rows: [], fuzzy: false };
}

export function formatEntryCopyText(entry) {
  if (!entry) return '';
  const lines = [`${entry.title} [${entry.categoryLabel}${entry.status !== 'Current' ? ` \u00b7 ${entry.status}` : ''}]`];
  if (entry.pronunciation) lines.push(`Pronunciation: ${entry.pronunciation}`);
  if (entry.definition) lines.push(entry.definition);
  if (entry.facts) lines.push(`Properties: ${entry.facts}`);
  if (entry.senses?.length) {
    for (const s of entry.senses) lines.push(`${s.label}: ${s.definition}`);
  }
  if (entry.aliases?.length) lines.push(`Aliases: ${entry.aliases.join(', ')}`);
  if (entry.abbreviations?.length) lines.push(`Abbreviations: ${entry.abbreviations.join(', ')}`);
  if (entry.historicalNames?.length) lines.push(`Historical names: ${entry.historicalNames.join(', ')}`);
  if (entry.related?.length) lines.push(`Related: ${entry.related.join(', ')}`);
  if (entry.note) lines.push(`Note: ${entry.note}`);
  if (entry.citations?.length) {
    const cStr = entry.citations.map(c => `${c.author} \u2014 ${c.edition}${c.pages?.length ? ` (p. ${c.pages.join(', ')})` : ''}`).join('; ');
    lines.push(`References: ${cStr}`);
  }
  if (entry.source) lines.push(`Source: ${entry.source}`);
  return lines.join('\n');
}
