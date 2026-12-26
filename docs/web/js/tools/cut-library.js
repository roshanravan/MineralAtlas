/**
 * MineralAtlas Web — Diamond Shapes & Cuts Browser UI (Scoped / Lite)
 *
 * Route: #ref-cut-library (androidId: ref.cut_library)
 * - Classic Tab (Default): 50 Classic Pinkish Illustrations + 49 isolated side profiles
 *   (lazy-loaded one WebP at a time from docs/web/data/cuts_classic/, 2.60 MiB total on disk).
 * - Technical Vector Tab: 2,297 lossless MAV1 vector line drawings decoded lazily from
 *   docs/web/data/cuts_vectors.bin (2.75 MiB) into theme-adaptive inline SVG (Professional Blue,
 *   Bright Cyan, Monochrome; Fine / Standard / Bold strokes) with SVG download.
 * - Intentionally omits the 24.7 MiB raster WMF set (4,595 files) for lean Web PWA delivery.
 */

import {
  CUT_STYLES_RENDER,
  CUT_STROKES,
  CUT_TABLE_RANGES,
  classicImageUrl,
  loadCutsCatalog,
  loadVectorsBinary,
  getDecodedVector,
  renderVectorToSvg,
  filterCuts,
  formatCutCopySummary,
} from '../engines/cut-library-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function resolveStrokeColor(styleId) {
  if (styleId === 'blue') return '#2563eb';
  if (styleId === 'cyan') return '#22d3ee';
  if (styleId === 'monochrome') return 'currentColor';
  const t = document.documentElement.dataset.theme;
  return t === 'light' ? '#1d4ed8' : '#38bdf8';
}

export function mount(container, ctx) {
  let alive = true;
  let catalog = null;
  let vectorsLoaded = false;
  let vectorsLoading = false;
  let vectorsError = '';

  const state = {
    collection: 'classic', // 'classic' | 'vector' | 'all'
    category: 'ALL',
    family: 'ALL',
    tableRange: 'ALL',
    query: '',
    sort: 'plate',
    renderStyle: 'auto',
    strokePreset: 'standard',
    selectedId: null,
    showSideProfile: false,
    zoom: 1,
    panX: 0,
    panY: 0,
    backdrop: 'auto', // 'auto' | 'light' | 'dark'
    page: 0,
  };
  const PAGE_SIZE = 24;

  const ensureVectors = () => {
    if (vectorsLoaded || vectorsLoading) return;
    vectorsLoading = true;
    vectorsError = '';
    loadVectorsBinary()
      .then(() => {
        if (!alive) return;
        vectorsLoaded = true;
        vectorsLoading = false;
        render();
      })
      .catch(err => {
        if (!alive) return;
        vectorsLoading = false;
        vectorsError = err?.message || String(err);
        render();
      });
  };

  const load = () => {
    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Reference &amp; Atlases &middot; Scoped Web Lite (Classic Plates + MAV1 Vector SVG)</span>
          <h2>Diamond Shapes &amp; Cuts</h2>
          <p>50 Classic Pinkish Illustrations (49 side profiles) plus 2,297 lossless technical vector cuts rendered directly to SVG on demand (skipping the 24.7 MiB raster WMF archive).</p>
        </div>
      </div>
      <div class="card"><p class="muted" style="margin:0;">Loading lazy cut catalog (<code>cuts_catalog.json</code>)\u2026</p></div>
    `;
    loadCutsCatalog()
      .then(cat => {
        if (!alive) return;
        catalog = cat;
        state.selectedId = cat.cuts.find(c => c.isClassic)?.id || cat.cuts[0]?.id || null;
        render();
      })
      .catch(err => {
        if (!alive) return;
        container.innerHTML = `
          <div class="notice-banner err"><div><strong>Could not load cut catalog.</strong> ${esc(err?.message || err)}</div></div>
          <div class="actions" style="margin-top:12px;"><button type="button" class="btn-sm primary" id="cut-retry">Retry</button></div>
        `;
        container.querySelector('#cut-retry')?.addEventListener('click', load);
      });
  };

  function render(focusInfo = null) {
    if (!catalog) return;
    if ((state.collection === 'vector' || state.collection === 'all') && !vectorsLoaded && !vectorsLoading) {
      ensureVectors();
    }
    const res = filterCuts(catalog, {
      collection: state.collection,
      category: state.category,
      family: state.family,
      tableRange: state.tableRange,
      query: state.query,
      sort: state.sort,
      offset: state.page * PAGE_SIZE,
      limit: PAGE_SIZE,
    });
    const totalPages = Math.max(1, Math.ceil(res.total / PAGE_SIZE));
    if (state.page >= totalPages && res.total > 0) {
      state.page = 0;
      render();
      return;
    }

    const sel = catalog.byId.get(state.selectedId) || res.rows[0] || null;
    if (sel && !sel.isClassic && !vectorsLoaded && !vectorsLoading) ensureVectors();

    const strokeObj = CUT_STROKES.find(s => s.id === state.strokePreset) || CUT_STROKES[1];
    const effectiveBg = state.backdrop === 'auto'
      ? (sel?.isClassic ? 'light' : 'dark')
      : state.backdrop;
    const bgClass = effectiveBg === 'light' ? 'is-light-bg' : 'is-dark-bg';
    const strokeColor = state.renderStyle === 'auto'
      ? (effectiveBg === 'light' ? '#1d4ed8' : '#38bdf8')
      : resolveStrokeColor(state.renderStyle);
    const transformCss = `translate(${state.panX.toFixed(1)}px, ${state.panY.toFixed(1)}px) scale(${state.zoom})`;
    const panClass = state.zoom > 1 ? ' is-pannable' : '';

    const inspectorBar = `
      <div class="cut-inspector-toolbar">
        <div class="actions" style="gap:.3rem;">
          ${[1, 1.5, 2].map(z => `<button type="button" class="btn-sm${state.zoom === z ? ' primary' : ''}" data-zoom="${z}">${z}\u00d7</button>`).join('')}
          <button type="button" class="btn-sm" id="cut-zoom-fit">Fit</button>
        </div>
        <div class="actions" style="gap:.3rem;">
          <button type="button" class="btn-sm${effectiveBg === 'light' ? ' primary' : ''}" data-bg="light">Light Stage</button>
          <button type="button" class="btn-sm${effectiveBg === 'dark' ? ' primary' : ''}" data-bg="dark">Dark Stage</button>
        </div>
      </div>
    `;

    let detailVisual = '';
    if (sel) {
      if (sel.isClassic) {
        if (sel.sideFile) {
          const primaryFile = state.showSideProfile ? sel.sideFile : sel.imageFile;
          const primaryLabel = state.showSideProfile ? 'Side Profile' : 'Face-Up Plate';
          const secondaryFile = state.showSideProfile ? sel.imageFile : sel.sideFile;
          const secondaryLabel = state.showSideProfile ? 'Face-Up Plate' : 'Side Profile';
          detailVisual = `
            ${inspectorBar}
            <div class="cut-split-grid">
              <div class="cut-stage-frame">
                <span class="cut-stage-label">${primaryLabel}</span>
                <div class="cut-stage-viewport ${bgClass}${panClass}" data-cut-pan="1">
                  <div class="cut-stage-inner" style="transform:${transformCss}">
                    <img src="${esc(classicImageUrl(primaryFile))}" alt="${esc(sel.title)} (${primaryLabel})" loading="lazy" />
                  </div>
                </div>
              </div>
              <div class="cut-stage-frame cut-split-secondary">
                <span class="cut-stage-label">${secondaryLabel}</span>
                <div class="cut-stage-viewport ${bgClass}${panClass}" data-cut-pan="1">
                  <div class="cut-stage-inner" style="transform:${transformCss}">
                    <img src="${esc(classicImageUrl(secondaryFile))}" alt="${esc(sel.title)} (${secondaryLabel})" loading="lazy" />
                  </div>
                </div>
              </div>
            </div>
          `;
        } else {
          detailVisual = `
            ${inspectorBar}
            <div class="cut-stage-viewport ${bgClass}${panClass}" data-cut-pan="1">
              <div class="cut-stage-inner" style="transform:${transformCss}">
                <img src="${esc(classicImageUrl(sel.imageFile))}" alt="${esc(sel.title)}" loading="lazy" />
              </div>
            </div>
          `;
        }
      } else if (vectorsLoaded) {
        const drawing = getDecodedVector(sel.vectorId);
        detailVisual = drawing
          ? `
            ${inspectorBar}
            <div class="cut-stage-viewport ${bgClass}${panClass}" data-cut-pan="1">
              <div class="cut-stage-inner" style="transform:${transformCss}">
                ${renderVectorToSvg(drawing, { strokeColor, strokeWidth: strokeObj.width, size: 300, title: sel.title })}
              </div>
            </div>
          `
          : `<div class="notice-banner warn"><div>Vector geometry unavailable for ${esc(sel.id)}.</div></div>`;
      } else if (vectorsError) {
        detailVisual = `<div class="notice-banner err"><div>Failed to load vector binary: ${esc(vectorsError)}</div></div>`;
      } else {
        detailVisual = `<div class="card" style="text-align:center;padding:36px;"><p class="muted" style="margin:0;">Loading 2,297-cut MAV1 vector binary (<code>cuts_vectors.bin</code>, 2.75 MiB) on demand\u2026</p></div>`;
      }
    }

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Reference &amp; Atlases &middot; Scoped Web Lite (${catalog.counts.classic} Classic + ${catalog.counts.vector.toLocaleString()} Vector SVG)</span>
          <h2>Diamond Shapes &amp; Cuts</h2>
          <p>Browse ${catalog.counts.classic} restored Classic Pinkish Illustrations (${catalog.counts.classicSideProfiles} side profiles, fetched per plate) and ${catalog.counts.vector.toLocaleString()} lossless MAV1 technical vector line drawings rendered as SVG on demand. The 24.7 MiB raster WMF archive stays Android-only.</p>
        </div>
      </div>

      <div class="actions" style="margin-bottom:14px;">
        <button type="button" class="btn-sm${state.collection === 'classic' ? ' primary' : ''}" data-col="classic">Classic Pinkish Illustrations (${catalog.counts.classic})</button>
        <button type="button" class="btn-sm${state.collection === 'vector' ? ' primary' : ''}" data-col="vector">Technical Vector Drawings (${catalog.counts.vector.toLocaleString()})</button>
        <button type="button" class="btn-sm${state.collection === 'all' ? ' primary' : ''}" data-col="all">All Cuts (${catalog.counts.total.toLocaleString()})</button>
      </div>

      <div class="card" style="margin-bottom:14px;">
        <div class="grid-3">
          <div class="field">
            <label for="cut-q">Search shape, cut name, style, or table %</label>
            <input id="cut-q" type="text" value="${esc(state.query)}" placeholder="e.g. Round, Asscher, Old Mine, Rose, 56%\u2026" />
          </div>
          <div class="field">
            <label for="cut-fam">Shape Family</label>
            <select id="cut-fam">
              <option value="ALL"${state.family === 'ALL' ? ' selected' : ''}>All Shape Families</option>
              ${catalog.families.map(f => `<option value="${esc(f)}"${state.family === f ? ' selected' : ''}>${esc(f)}</option>`).join('')}
            </select>
          </div>
          <div class="field">
            <label for="cut-cat">Browse Category</label>
            <select id="cut-cat">
              <option value="ALL"${state.category === 'ALL' ? ' selected' : ''}>All Categories</option>
              <option value="common"${state.category === 'common' ? ' selected' : ''}>Common Cuts</option>
              <option value="historic"${state.category === 'historic' ? ' selected' : ''}>Antique &amp; Historic</option>
              <option value="specialty"${state.category === 'specialty' ? ' selected' : ''}>Specialty Cuts</option>
            </select>
          </div>
        </div>

        <div class="grid-3" style="margin-top:10px;">
          <div class="field">
            <label for="cut-tr">Table % Range</label>
            <select id="cut-tr">
              ${CUT_TABLE_RANGES.map(r => `<option value="${r.id}"${state.tableRange === r.id ? ' selected' : ''}>${esc(r.label)}</option>`).join('')}
            </select>
          </div>
          <div class="field">
            <label for="cut-sort">Sort Order</label>
            <select id="cut-sort">
              <option value="plate"${state.sort === 'plate' ? ' selected' : ''}>Plate / Recommended Order</option>
              <option value="name_asc"${state.sort === 'name_asc' ? ' selected' : ''}>Name A\u2013Z</option>
              <option value="name_desc"${state.sort === 'name_desc' ? ' selected' : ''}>Name Z\u2013A</option>
              <option value="family"${state.sort === 'family' ? ' selected' : ''}>Shape Family</option>
              <option value="table_asc"${state.sort === 'table_asc' ? ' selected' : ''}>Table % Ascending</option>
              <option value="table_desc"${state.sort === 'table_desc' ? ' selected' : ''}>Table % Descending</option>
            </select>
          </div>
          <div class="field">
            <label>Vector SVG Style &amp; Stroke</label>
            <div class="actions" style="padding-top:4px;">
              <select id="cut-style" aria-label="Vector color style" style="max-width:140px;">
                ${CUT_STYLES_RENDER.map(s => `<option value="${s.id}"${state.renderStyle === s.id ? ' selected' : ''}>${esc(s.label)}</option>`).join('')}
              </select>
              <select id="cut-stroke" aria-label="Vector stroke weight" style="max-width:110px;">
                ${CUT_STROKES.map(s => `<option value="${s.id}"${state.strokePreset === s.id ? ' selected' : ''}>${esc(s.label)}</option>`).join('')}
              </select>
            </div>
          </div>
        </div>

        <div class="actions" style="margin-top:10px;">
          <span class="pill">${res.total.toLocaleString()} matching cuts</span>
          <button type="button" class="btn-sm" id="cut-reset">Reset filters</button>
        </div>
      </div>

      ${sel ? `
        <div class="card" style="margin-bottom:14px;">
          <div class="grid-2" style="align-items:center;">
            <div>
              ${detailVisual}
            </div>
            <div>
              <span class="badge ${sel.isClassic ? 'ok' : ''}">${sel.isClassic ? 'Classic Pinkish Illustration' : 'MAV1 Vector SVG'}</span>
              <span class="pill">${esc(sel.family)}</span>
              ${sel.tablePercent != null ? `<span class="pill">Table ${sel.tablePercent}%</span>` : ''}
              <h3 style="margin:8px 0 6px;">${esc(sel.title)}</h3>
              ${sel.sourcePlate ? `<p class="muted" style="font-size:0.84rem;margin:0 0 6px;">${esc(sel.sourcePlate)}${sel.plateOrder ? ` \u00b7 Plate #${sel.plateOrder}` : ''}</p>` : ''}
              <p class="muted" style="font-size:0.86rem;margin:0 0 8px;"><strong>Group:</strong> ${esc(sel.group)} &middot; <strong>Style:</strong> ${esc(sel.cuttingStyle || sel.style)}</p>
              ${sel.description ? `<p style="font-size:0.9rem;margin:0 0 10px;">${esc(sel.description)}</p>` : ''}
              ${(() => {
                const cleanAliases = (sel.aliases || []).filter(a => !/\.wmf$/i.test(a) && !a.includes('/') && !/^ill_[0-9a-f]{16,}/i.test(a));
                return cleanAliases.length ? `<p class="muted" style="font-size:0.82rem;margin:0 0 10px;"><strong>Aliases:</strong> ${esc(cleanAliases.join(', '))}</p>` : '';
              })()}
              <div class="actions">
                ${sel.isClassic && sel.sideFile ? `<button type="button" class="btn-sm primary cut-mobile-only" id="cut-toggle-side">${state.showSideProfile ? 'Show Face-Up Plate' : 'Show Side Profile'}</button>` : ''}
                ${!sel.isClassic && vectorsLoaded ? `<button type="button" class="btn-sm primary" id="cut-dl-svg">Download SVG</button>` : ''}
                <button type="button" class="btn-sm" id="cut-copy">Copy cut details</button>
              </div>
            </div>
          </div>
        </div>
      ` : ''}

      <div class="grid-3">
        ${res.rows.map(c => {
          const isSel = sel && sel.id === c.id;
          let thumb = '';
          if (c.isClassic) {
            thumb = `<div style="background:#fff;border-radius:8px;padding:8px;height:120px;display:flex;align-items:center;justify-content:center;margin-bottom:8px;"><img src="${esc(classicImageUrl(c.imageFile))}" alt="${esc(c.title)}" loading="lazy" style="max-width:100%;max-height:104px;object-fit:contain;" /></div>`;
          } else if (vectorsLoaded) {
            const dr = getDecodedVector(c.vectorId);
            thumb = `<div style="background:var(--surface-2);border-radius:8px;padding:6px;height:120px;display:flex;align-items:center;justify-content:center;margin-bottom:8px;">${dr ? renderVectorToSvg(dr, { strokeColor, strokeWidth: strokeObj.width, size: 140, title: c.title }) : '<span class="muted">SVG</span>'}</div>`;
          } else {
            thumb = `<div style="background:var(--surface-2);border-radius:8px;height:120px;display:flex;align-items:center;justify-content:center;margin-bottom:8px;"><span class="muted" style="font-size:0.8rem;">Loading vector\u2026</span></div>`;
          }
          return `
            <button type="button" data-pick="${esc(c.id)}" class="card" style="text-align:left;cursor:pointer;padding:12px;border-color:${isSel ? 'var(--accent)' : 'var(--border)'};">
              ${thumb}
              <div style="font-weight:700;font-size:0.9rem;margin-bottom:2px;">${esc(c.title)}</div>
              <div class="muted" style="font-size:0.78rem;">${esc(c.family)} &middot; ${esc(c.cuttingStyle || c.style)}${c.tablePercent != null ? ` &middot; ${c.tablePercent}%` : ''}${c.sideFile ? ' &middot; +Side' : ''}</div>
            </button>
          `;
        }).join('')}
      </div>

      ${totalPages > 1 ? `
        <div class="actions" style="margin-top:14px;justify-content:space-between;">
          <span class="muted" style="font-size:0.84rem;">Page ${state.page + 1} / ${totalPages} (${res.total.toLocaleString()} cuts)</span>
          <div class="actions">
            <button type="button" class="btn-sm" id="cut-prev"${state.page === 0 ? ' disabled' : ''}>Previous</button>
            <button type="button" class="btn-sm" id="cut-next"${state.page >= totalPages - 1 ? ' disabled' : ''}>Next</button>
          </div>
        </div>
      ` : ''}
    `;

    container.querySelectorAll('[data-col]').forEach(btn => {
      btn.addEventListener('click', () => {
        state.collection = btn.dataset.col;
        state.page = 0;
        state.showSideProfile = false;
        state.zoom = 1; state.panX = 0; state.panY = 0;
        const first = filterCuts(catalog, { collection: state.collection, limit: 1 }).rows[0];
        if (first) state.selectedId = first.id;
        render();
      });
    });
    container.querySelector('#cut-q')?.addEventListener('input', e => {
      state.query = e.target.value;
      state.page = 0;
      render({ id: e.target.id, pos: e.target.selectionStart });
    });
    container.querySelector('#cut-fam')?.addEventListener('change', e => { state.family = e.target.value; state.page = 0; render(); });
    container.querySelector('#cut-cat')?.addEventListener('change', e => { state.category = e.target.value; state.page = 0; render(); });
    container.querySelector('#cut-tr')?.addEventListener('change', e => { state.tableRange = e.target.value; state.page = 0; render(); });
    container.querySelector('#cut-sort')?.addEventListener('change', e => { state.sort = e.target.value; state.page = 0; render(); });
    container.querySelector('#cut-style')?.addEventListener('change', e => { state.renderStyle = e.target.value; render(); });
    container.querySelector('#cut-stroke')?.addEventListener('change', e => { state.strokePreset = e.target.value; render(); });
    container.querySelector('#cut-reset')?.addEventListener('click', () => {
      state.category = 'ALL'; state.family = 'ALL'; state.tableRange = 'ALL'; state.query = ''; state.sort = 'plate'; state.page = 0;
      render();
    });
    container.querySelectorAll('[data-pick]').forEach(btn => {
      btn.addEventListener('click', () => {
        state.selectedId = btn.dataset.pick;
        state.showSideProfile = false;
        state.zoom = 1; state.panX = 0; state.panY = 0;
        render();
      });
    });
    container.querySelectorAll('[data-zoom]').forEach(btn => {
      btn.addEventListener('click', () => {
        state.zoom = Number(btn.dataset.zoom) || 1;
        if (state.zoom <= 1) { state.panX = 0; state.panY = 0; }
        render();
      });
    });
    container.querySelector('#cut-zoom-fit')?.addEventListener('click', () => {
      state.zoom = 1; state.panX = 0; state.panY = 0;
      render();
    });
    container.querySelectorAll('[data-bg]').forEach(btn => {
      btn.addEventListener('click', () => {
        state.backdrop = btn.dataset.bg;
        render();
      });
    });
    container.querySelectorAll('[data-cut-pan]').forEach(vp => {
      let dragging = false;
      let startX = 0, startY = 0, baseX = 0, baseY = 0;
      const syncTransforms = () => {
        container.querySelectorAll('.cut-stage-inner').forEach(inner => {
          inner.style.transform = `translate(${state.panX.toFixed(1)}px, ${state.panY.toFixed(1)}px) scale(${state.zoom})`;
        });
      };
      vp.addEventListener('pointerdown', e => {
        if (state.zoom <= 1) return;
        dragging = true;
        startX = e.clientX; startY = e.clientY;
        baseX = state.panX; baseY = state.panY;
        vp.classList.add('is-dragging');
        vp.setPointerCapture?.(e.pointerId);
      });
      vp.addEventListener('pointermove', e => {
        if (!dragging) return;
        const limit = (state.zoom - 1) * 140;
        state.panX = Math.max(-limit, Math.min(limit, baseX + (e.clientX - startX)));
        state.panY = Math.max(-limit, Math.min(limit, baseY + (e.clientY - startY)));
        syncTransforms();
      });
      const stopDrag = () => { dragging = false; vp.classList.remove('is-dragging'); };
      vp.addEventListener('pointerup', stopDrag);
      vp.addEventListener('pointercancel', stopDrag);
    });
    container.querySelector('#cut-toggle-side')?.addEventListener('click', () => {
      state.showSideProfile = !state.showSideProfile;
      render();
    });
    container.querySelector('#cut-copy')?.addEventListener('click', () => {
      if (sel) ctx.copyText(formatCutCopySummary(sel), `Copied ${sel.title}`);
    });
    container.querySelector('#cut-dl-svg')?.addEventListener('click', () => {
      if (!sel || !vectorsLoaded) return;
      const dr = getDecodedVector(sel.vectorId);
      if (!dr) return;
      const svg = renderVectorToSvg(dr, { strokeColor: strokeColor === 'currentColor' ? '#111827' : strokeColor, strokeWidth: strokeObj.width, size: 600, title: sel.title });
      const blob = new Blob([svg], { type: 'image/svg+xml' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `${sel.id}.svg`;
      a.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
      ctx.showToast('Downloaded SVG');
    });
    container.querySelector('#cut-prev')?.addEventListener('click', () => { if (state.page > 0) { state.page--; render(); } });
    container.querySelector('#cut-next')?.addEventListener('click', () => { if (state.page < totalPages - 1) { state.page++; render(); } });

    if (focusInfo?.id) {
      const el = container.querySelector(`#${focusInfo.id}`);
      if (el) { el.focus(); if (typeof focusInfo.pos === 'number' && el.setSelectionRange) el.setSelectionRange(focusInfo.pos, focusInfo.pos); }
    }
  }

  load();
  return () => { alive = false; };
}
