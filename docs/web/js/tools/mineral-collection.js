/**
 * MineralAtlas Web — Local Mineral Bookmarks Shelf UI (Scoped Lite)
 *
 * Route: #discover-collection (androidId: discover.collection)
 * Tied directly to ref-mineralogy and calc-compare-minerals using browser localStorage
 * favorite IDs, explicit JSON export/import, and one-click Compare handoff.
 */

import {
  loadMineralogyData,
  filterMinerals,
  formatMineralProfileCopy,
} from '../engines/mineralogy-engine.js';
import {
  loadFavoriteMineralIds,
  saveFavoriteMineralIds,
  toggleFavoriteMineral,
  setPendingCompareIds,
  exportMineralBookmarksPayload,
  parseImportedMineralBookmarks,
} from '../engines/mineral-collection-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

export function mount(container, ctx) {
  let alive = true;
  let data = null;
  let favIds = loadFavoriteMineralIds();
  let compareSelection = new Set();
  let searchQ = '';
  let statusMsg = '';

  const load = () => {
    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Reference &amp; Atlases &middot; Saved Mineral Collection</span>
          <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
            <h2 style="margin:0;">Local Mineral Bookmarks Shelf</h2>
            <span class="badge warn">Lite / Browser Bookmarks</span>
          </div>
          <p>Bookmark favorite species from the 4,144-mineral text index, export/import JSON backups, and launch 2\u20134 bookmarked minerals directly into Mineral Comparison.</p>
        </div>
      </div>
      <div class="card"><p class="muted" style="margin:0;">Loading lazy text-only mineralogy index (<code>mineralogy_index.json</code>)\u2026</p></div>
    `;
    loadMineralogyData()
      .then(d => {
        if (!alive) return;
        data = d;
        // Prune any invalid IDs
        favIds = saveFavoriteMineralIds(favIds.filter(id => d.byId.has(id)));
        render();
      })
      .catch(err => {
        if (!alive) return;
        container.innerHTML = `
          <div class="notice-banner err"><div><strong>Could not load mineralogy index.</strong> ${esc(err?.message || err)}</div></div>
          <div class="actions" style="margin-top:12px;"><button type="button" class="btn-sm primary" id="col-retry">Retry</button></div>
        `;
        container.querySelector('#col-retry')?.addEventListener('click', load);
      });
  };

  function render(focusInfo = null) {
    if (!data) return;
    favIds = loadFavoriteMineralIds();
    const savedMinerals = favIds.map(id => data.byId.get(id)).filter(Boolean);
    compareSelection = new Set([...compareSelection].filter(id => favIds.includes(id)));

    const suggestions = searchQ.trim()
      ? filterMinerals(data, { query: searchQ, limit: 12 }).rows.filter(m => !favIds.includes(m.id))
      : [];

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Reference &amp; Atlases &middot; Saved Mineral Collection</span>
          <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
            <h2 style="margin:0;">Local Mineral Bookmarks Shelf</h2>
            <span class="badge warn">Lite / Browser Bookmarks</span>
          </div>
          <p>Quick browser bookmark shelf tied to Mineralogy Encyclopedia (4,144 text profiles) and Mineral Comparison with JSON export/import.</p>
        </div>
      </div>

      <div class="notice-banner warn" style="margin-bottom:14px;">
        <div>
          <strong>Browser Storage Notice:</strong> Bookmarks are saved locally in browser <code>localStorage</code> and are <strong>not an encrypted vault</strong> &mdash; they can be cleared by the OS, Safari ITP, or clearing browser data. Export JSON periodically or use <a href="../#downloads" target="_blank" rel="noopener noreferrer">MineralAtlas Android Full Edition &nearr;</a> for durable encrypted storage and specimen photos.
        </div>
      </div>

      <div class="card" style="margin-bottom:14px;">
        <div class="grid-2" style="align-items:end;">
          <div class="field">
            <label for="col-q">Add a mineral to your shelf (4,144 species)</label>
            <input id="col-q" type="text" value="${esc(searchQ)}" placeholder="Type name or formula (e.g. Corundum, Beryl, Quartz, Tourmaline)\u2026" />
          </div>
          <div class="actions">
            <button type="button" class="btn-sm primary" id="col-launch-cmp"${compareSelection.size < 2 ? ' disabled' : ''}>Compare Selected (${compareSelection.size}/4) &rarr;</button>
            <button type="button" class="btn-sm" id="col-export"${savedMinerals.length === 0 ? ' disabled' : ''}>Export JSON</button>
            <label class="btn-sm" style="cursor:pointer;">Import JSON<input id="col-import" type="file" accept="application/json" style="display:none;" /></label>
            <button type="button" class="btn-sm" id="col-goto-enc">Browse Mineralogy &rarr;</button>
          </div>
        </div>

        ${suggestions.length ? `
          <div class="actions" style="margin-top:10px;">
            ${suggestions.map(m => `<button type="button" class="btn-sm" data-add-fav="${m.id}">+ ${esc(m.name)}${m.crystalSystem ? ` (${esc(m.crystalSystem)})` : ''}</button>`).join('')}
          </div>
        ` : ''}

        ${statusMsg ? `<p class="muted" style="margin:8px 0 0;font-size:0.83rem;">${esc(statusMsg)}</p>` : ''}
      </div>

      <div class="actions" style="margin-bottom:10px;justify-content:space-between;">
        <span class="pill">${savedMinerals.length} bookmarked ${savedMinerals.length === 1 ? 'mineral' : 'minerals'}</span>
        ${savedMinerals.length ? `
          <div class="actions">
            <button type="button" class="btn-sm" id="col-sel-top4">Select first ${Math.min(4, savedMinerals.length)} to compare</button>
            <button type="button" class="btn-sm" id="col-copy-all">Copy list</button>
            <button type="button" class="btn-sm" id="col-clear">Clear shelf</button>
          </div>
        ` : ''}
      </div>

      ${savedMinerals.length === 0 ? `
        <div class="card">
          <p class="muted" style="margin:0 0 10px;">Your local mineral bookmark shelf is empty. Search above, bookmark minerals inside <a href="#ref-mineralogy">Mineralogy Encyclopedia</a>, or load a starter set:</p>
          <div class="actions">
            <button type="button" class="btn-sm primary" id="col-starter">Add Starter Set (Corundum, Beryl, Quartz, Spinel)</button>
          </div>
        </div>
      ` : `
        <div class="grid-2">
          ${savedMinerals.map(m => {
            const checked = compareSelection.has(m.id);
            return `
              <article class="card" style="border-color:${checked ? 'var(--accent)' : 'var(--border)'};">
                <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;flex-wrap:wrap;">
                  <div>
                    <h3 style="margin:0 0 2px;">${esc(m.name)}</h3>
                    <div class="muted" style="font-size:0.82rem;">${esc([m.formula, m.crystalSystem].filter(Boolean).join(' \u00b7 ') || 'Mineral species')}</div>
                  </div>
                  <div class="actions">
                    <button type="button" class="btn-sm${checked ? ' primary' : ''}" data-pick-cmp="${m.id}">${checked ? 'Selected' : 'Select to compare'}</button>
                    <button type="button" class="btn-sm" data-rem-fav="${m.id}">Remove</button>
                  </div>
                </div>
                <div class="result-grid" style="margin:10px 0;">
                  <div class="metric"><span class="metric-label">Mohs</span><span class="metric-value" style="font-size:0.9rem;">${esc(m.hardnessDisplay || '\u2014')}</span></div>
                  <div class="metric"><span class="metric-label">SG</span><span class="metric-value" style="font-size:0.9rem;">${esc(m.sgDisplay || '\u2014')}</span></div>
                  <div class="metric"><span class="metric-label">RI</span><span class="metric-value" style="font-size:0.86rem;">${esc(m.riDisplay || '\u2014')}</span></div>
                </div>
                <div class="actions">
                  <button type="button" class="btn-sm" data-copy-one="${m.id}">Copy profile</button>
                </div>
              </article>
            `;
          }).join('')}
        </div>
      `}
    `;

    container.querySelector('#col-q')?.addEventListener('input', e => {
      searchQ = e.target.value;
      render({ id: e.target.id, pos: e.target.selectionStart });
    });
    container.querySelectorAll('[data-add-fav]').forEach(btn => {
      btn.addEventListener('click', () => {
        toggleFavoriteMineral(Number(btn.dataset.addFav));
        searchQ = '';
        statusMsg = '';
        render();
      });
    });
    container.querySelectorAll('[data-rem-fav]').forEach(btn => {
      btn.addEventListener('click', () => {
        const id = Number(btn.dataset.remFav);
        toggleFavoriteMineral(id);
        compareSelection.delete(id);
        render();
      });
    });
    container.querySelectorAll('[data-pick-cmp]').forEach(btn => {
      btn.addEventListener('click', () => {
        const id = Number(btn.dataset.pickCmp);
        if (compareSelection.has(id)) compareSelection.delete(id);
        else if (compareSelection.size < 4) compareSelection.add(id);
        else ctx.showToast('Select up to 4 minerals for comparison');
        render();
      });
    });
    container.querySelector('#col-sel-top4')?.addEventListener('click', () => {
      compareSelection = new Set(savedMinerals.slice(0, 4).map(m => m.id));
      render();
    });
    container.querySelector('#col-launch-cmp')?.addEventListener('click', () => {
      const ids = [...compareSelection];
      if (ids.length < 2) return;
      setPendingCompareIds(ids);
      ctx.navigate('calc-compare-minerals');
    });
    container.querySelector('#col-starter')?.addEventListener('click', () => {
      const starter = ['corundum', 'beryl', 'quartz', 'spinel']
        .map(n => data.byName.get(n)?.id)
        .filter(Boolean);
      saveFavoriteMineralIds([...favIds, ...starter]);
      compareSelection = new Set(starter);
      statusMsg = 'Added starter set (Corundum, Beryl, Quartz, Spinel).';
      render();
    });
    container.querySelector('#col-export')?.addEventListener('click', () => {
      const payload = exportMineralBookmarksPayload(favIds, data);
      const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'mineralatlas-mineral-bookmarks.json';
      a.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
      ctx.showToast(`Exported ${payload.ids.length} mineral bookmarks`);
    });
    container.querySelector('#col-import')?.addEventListener('change', e => {
      const file = e.target.files?.[0];
      if (!file) return;
      file.text().then(txt => {
        const imported = parseImportedMineralBookmarks(txt, data);
        const merged = saveFavoriteMineralIds([...favIds, ...imported]);
        statusMsg = `Imported ${imported.length} valid mineral bookmark(s) from ${file.name} (${merged.length} total).`;
        render();
      }).catch(err => {
        statusMsg = `Import failed: ${err?.message || err}`;
        render();
      });
    });
    container.querySelector('#col-copy-all')?.addEventListener('click', () => {
      const text = savedMinerals.map(m => `${m.name}${m.formula ? ` (${m.formula})` : ''} \u2014 ${[m.crystalSystem, m.hardnessDisplay ? `H ${m.hardnessDisplay}` : null, m.sgDisplay ? `SG ${m.sgDisplay}` : null].filter(Boolean).join(', ')}`).join('\n');
      ctx.copyText(text, 'Copied bookmarked minerals');
    });
    container.querySelectorAll('[data-copy-one]').forEach(btn => {
      btn.addEventListener('click', () => {
        const m = data.byId.get(Number(btn.dataset.copyOne));
        if (m) ctx.copyText(formatMineralProfileCopy(m), `Copied ${m.name}`);
      });
    });
    container.querySelector('#col-clear')?.addEventListener('click', () => {
      saveFavoriteMineralIds([]);
      compareSelection.clear();
      statusMsg = 'Cleared local browser bookmark shelf.';
      render();
    });
    container.querySelector('#col-goto-enc')?.addEventListener('click', () => ctx.navigate('ref-mineralogy'));

    if (focusInfo?.id) {
      const el = container.querySelector(`#${focusInfo.id}`);
      if (el) { el.focus(); if (typeof focusInfo.pos === 'number' && el.setSelectionRange) el.setSelectionRange(focusInfo.pos, focusInfo.pos); }
    }
  }

  load();
  return () => { alive = false; };
}
