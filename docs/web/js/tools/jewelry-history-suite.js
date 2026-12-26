/**
 * MineralAtlas Web — Jewelry History & Period Identification UI Suite
 * Exports:
 *   - mountJewelryHistory (42 Periods, Timeline & Side-by-Side Comparison)
 *   - mountCutEvolution (10 Historical Diamond Cut Stages with SVG diagrams)
 *   - mountMourningJewelry (Georgian & Victorian Mourning & Sentimental Guide)
 *   - mountJewelryHouses (14 Influential Jewelry Houses & Designers)
 *   - mountPeriodAssistant (Evidence-Based Period Identification & Anachronism Engine)
 */

import {
  JEWELRY_HISTORY_DATASET as DS,
  HISTORY_TAXONOMIES,
  QUICK_MATERIAL_CHIPS,
  COMPARISON_PRESETS,
  taxonomyLabel,
  filterPeriods,
  comparePeriods,
  chronologicalTimeline,
  filterHouses,
} from '../engines/jewelry-history-engine.js';

import {
  COMPONENT_TAGS,
  OBSERVATION_CATALOG,
  evaluatePeriodId,
  formatPeriodExaminationSummary,
} from '../engines/jewelry-period-id-engine.js';

function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

// ═══════════════════════════════════════════════════════════════════════════
// 1. JEWELRY HISTORY ATLAS (42 PERIODS + TIMELINE + COMPARISON)
// ═══════════════════════════════════════════════════════════════════════════
export function mountJewelryHistory(container, ctx) {
  const FAV_KEY = 'mineralatlas-history-favs';
  let favs = new Set();
  try { favs = new Set(JSON.parse(localStorage.getItem(FAV_KEY) || '[]')); } catch {}
  const saveFavs = () => { try { localStorage.setItem(FAV_KEY, JSON.stringify([...favs])); } catch {} };

  let state = {
    tab: 'timeline',
    query: '',
    taxonomy: 'all',
    chip: '',
    mourningOnly: false,
    favOnly: false,
    leftId: 'belle_poque_edwardian',
    rightId: 'art_deco',
  };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">JEWELRY HISTORY ATLAS · ${DS.periods.length} WESTERN &amp; PARALLEL GLOBAL PERIODS</p>
        <h1>Jewelry History Atlas</h1>
        <p class="muted">Explore ${DS.periods.length} documented historical periods, artistic movements, revival styles, and global traditions (Egypt, Persia, India, Ottoman, China, Japan, Georgian–Contemporary) with decade search and side-by-side comparison.</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap">
        <div class="chip-row" id="jh-tabs" role="tablist">
          <button type="button" class="chip" data-tab="timeline" aria-pressed="true">Chronological Atlas (${DS.periods.length})</button>
          <button type="button" class="chip" data-tab="compare" aria-pressed="false">Compare Two Periods</button>
        </div>
        <div class="actions">
          <button type="button" class="btn primary" id="jh-copy">Copy Current View</button>
          <button type="button" class="btn" id="jh-reset">Reset</button>
        </div>
      </div>
    </div>

    <div id="jh-body"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function render() {
    $('jh-tabs').querySelectorAll('button[data-tab]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.tab === state.tab)));
    const body = $('jh-body');

    if (state.tab === 'timeline') {
      const list = chronologicalTimeline(filterPeriods({
        query: state.query,
        taxonomy: state.taxonomy,
        mourningOnly: state.mourningOnly,
        favoritesOnly: state.favOnly,
        materialOrCutChip: state.chip,
      }, favs));

      body.innerHTML = `
        <div class="card" style="margin-bottom:1rem">
          <div class="form-grid" style="margin-bottom:.65rem">
            <div class="field">
              <label for="jh-q">Search Era, Decade ("1920s"), Metal, Cut, or Motif (${list.length} / ${DS.periods.length})</label>
              <input id="jh-q" type="search" value="${esc(state.query)}" placeholder="e.g. Art Deco, 1850s, platinum, enamel, filigree, Persia">
            </div>
            <div class="field">
              <label for="jh-tax">Taxonomy</label>
              <select id="jh-tax">
                ${HISTORY_TAXONOMIES.map(t => `<option value="${t.key}"${state.taxonomy === t.key ? ' selected' : ''}>${esc(t.label)}</option>`).join('')}
              </select>
            </div>
          </div>
          <div class="chip-row" id="jh-chips" style="margin-bottom:.55rem">
            ${QUICK_MATERIAL_CHIPS.map(c => `<button type="button" class="chip" data-mc="${esc(c)}" aria-pressed="${state.chip === c}">${esc(c)}</button>`).join('')}
          </div>
          <div class="actions">
            <label class="toggle-row" style="margin:0"><input type="checkbox" id="jh-mourn" ${state.mourningOnly ? 'checked' : ''}> Mourning-Relevant Only</label>
            <label class="toggle-row" style="margin:0"><input type="checkbox" id="jh-fav" ${state.favOnly ? 'checked' : ''}> Favorites Only (${favs.size})</label>
          </div>
        </div>

        <div style="display:grid;gap:.85rem">
          ${list.map(p => `
            <div class="card">
              <div style="display:flex;justify-content:space-between;gap:.5rem;flex-wrap:wrap;align-items:baseline;margin-bottom:.35rem">
                <div>
                  <h3 style="margin:0">${esc(p.name)}</h3>
                  <span class="muted" style="font-size:.82rem">${esc(p.dateDisplay)} · ${esc(p.regionGroup)}</span>
                </div>
                <div class="actions">
                  <span class="tag accent">${esc(taxonomyLabel(p.taxonomyType))}</span>
                  <button type="button" class="btn-sm" data-fav="${esc(p.id)}">${favs.has(p.id) ? '★ Saved' : '☆ Save'}</button>
                </div>
              </div>
              <p style="margin:0 0 .45rem;font-size:.88rem">${esc(p.summary)}</p>
              <div class="kv-list">
                ${p.metalsAndAlloys?.length ? `<div class="kv-row"><span class="kv-label">Metals &amp; Alloys</span><span class="kv-val" style="max-width:72%;font-weight:500">${esc(p.metalsAndAlloys.join(', '))}</span></div>` : ''}
                ${p.gemstones?.length ? `<div class="kv-row"><span class="kv-label">Gemstones</span><span class="kv-val" style="max-width:72%;font-weight:500">${esc(p.gemstones.join(', '))}</span></div>` : ''}
                ${p.diamondCuts?.length ? `<div class="kv-row"><span class="kv-label">Diamond Cuts</span><span class="kv-val" style="max-width:72%;font-weight:500">${esc(p.diamondCuts.join(', '))}</span></div>` : ''}
                ${p.settings?.length ? `<div class="kv-row"><span class="kv-label">Settings</span><span class="kv-val" style="max-width:72%;font-weight:500">${esc(p.settings.join(', '))}</span></div>` : ''}
                ${p.motifs?.length ? `<div class="kv-row"><span class="kv-label">Motifs</span><span class="kv-val" style="max-width:72%;font-weight:500">${esc(p.motifs.join(', '))}</span></div>` : ''}
              </div>
              <p class="muted" style="margin:.35rem 0 0;font-size:.8rem"><strong>Hallmarks &amp; Auth:</strong> ${esc(p.hallmarkingNotes)} ${esc(p.authenticationConsiderations)}</p>
            </div>
          `).join('') || `<p class="muted">No historical periods match your active filters.</p>`}
        </div>
      `;

      $('jh-q').oninput = e => { state.query = e.target.value; render(); };
      $('jh-tax').onchange = e => { state.taxonomy = e.target.value; render(); };
      $('jh-mourn').onchange = e => { state.mourningOnly = e.target.checked; render(); };
      $('jh-fav').onchange = e => { state.favOnly = e.target.checked; render(); };
      $('jh-chips').querySelectorAll('button[data-mc]').forEach(b => {
        b.onclick = () => { state.chip = state.chip === b.dataset.mc ? '' : b.dataset.mc; render(); };
      });
      body.querySelectorAll('button[data-fav]').forEach(b => {
        b.onclick = () => {
          if (favs.has(b.dataset.fav)) favs.delete(b.dataset.fav);
          else favs.add(b.dataset.fav);
          saveFavs();
          render();
        };
      });
    } else {
      const left = DS.periods.find(p => p.id === state.leftId) || DS.periods[0];
      const right = DS.periods.find(p => p.id === state.rightId) || DS.periods[1];
      const rows = comparePeriods(left, right);
      body.innerHTML = `
        <div class="card" style="margin-bottom:1rem">
          <div class="chip-row" id="jh-presets" style="margin-bottom:.75rem">
            ${COMPARISON_PRESETS.map((pr, i) => `<button type="button" class="chip" data-pr="${i}">${esc(pr.label)}</button>`).join('')}
          </div>
          <div class="form-grid">
            <div class="field">
              <label for="jh-left">Period A</label>
              <select id="jh-left">${DS.periods.map(p => `<option value="${esc(p.id)}"${p.id === left.id ? ' selected' : ''}>${esc(p.name)} (${esc(p.dateDisplay)})</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="jh-right">Period B</label>
              <select id="jh-right">${DS.periods.map(p => `<option value="${esc(p.id)}"${p.id === right.id ? ' selected' : ''}>${esc(p.name)} (${esc(p.dateDisplay)})</option>`).join('')}</select>
            </div>
          </div>
        </div>

        <div class="card">
          <div class="table-wrap">
            <table>
              <thead><tr><th>Dimension</th><th>${esc(left.name)}</th><th>${esc(right.name)}</th></tr></thead>
              <tbody>
                ${rows.map(r => `<tr><td style="font-weight:700;white-space:normal">${esc(r.dimension)}</td><td style="white-space:normal">${esc(r.leftValue)}</td><td style="white-space:normal">${esc(r.rightValue)}</td></tr>`).join('')}
              </tbody>
            </table>
          </div>
        </div>
      `;
      $('jh-left').onchange = e => { state.leftId = e.target.value; render(); };
      $('jh-right').onchange = e => { state.rightId = e.target.value; render(); };
      $('jh-presets').querySelectorAll('button[data-pr]').forEach(b => {
        b.onclick = () => {
          const pr = COMPARISON_PRESETS[Number(b.dataset.pr)];
          state.leftId = pr.leftId;
          state.rightId = pr.rightId;
          render();
        };
      });
    }
  }

  $('jh-tabs').querySelectorAll('button[data-tab]').forEach(b => { b.onclick = () => { state.tab = b.dataset.tab; render(); }; });
  $('jh-copy').onclick = () => {
    if (state.tab === 'compare') {
      const left = DS.periods.find(p => p.id === state.leftId);
      const right = DS.periods.find(p => p.id === state.rightId);
      const rows = comparePeriods(left, right);
      ctx.copyText(`MineralAtlas Period Comparison: ${left.name} vs. ${right.name}\n` + rows.map(r => `• ${r.dimension}: [${left.name}] ${r.leftValue} | [${right.name}] ${r.rightValue}`).join('\n'), 'Comparison copied');
    } else {
      const list = filterPeriods({ query: state.query, taxonomy: state.taxonomy, mourningOnly: state.mourningOnly, favoritesOnly: state.favOnly, materialOrCutChip: state.chip }, favs);
      ctx.copyText(`MineralAtlas Jewelry History (${list.length} periods)\n` + list.slice(0, 15).map(p => `• ${p.name} (${p.dateDisplay}): ${p.summary}`).join('\n'), 'History summary copied');
    }
  };
  $('jh-reset').onclick = () => {
    state = { tab: 'timeline', query: '', taxonomy: 'all', chip: '', mourningOnly: false, favOnly: false, leftId: 'belle_epoque_edwardian', rightId: 'art_deco' };
    render();
    ctx.showToast('Jewelry History reset');
  };

  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 2. HISTORICAL DIAMOND CUT EVOLUTION (10 CHRONOLOGICAL STAGES)
// ═══════════════════════════════════════════════════════════════════════════
function renderCutStageSvg(order) {
  const W = 120, H = 82, cx = 60, cy = 41;
  if (order <= 2) {
    return `<svg viewBox="0 0 ${W} ${H}" style="width:110px;height:74px;display:block"><polygon points="${cx},8 96,${cy} ${cx},74 24,${cy}" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.8"/><rect x="46" y="27" width="28" height="28" fill="none" stroke="var(--accent)" stroke-width="1.2"/></svg>`;
  }
  if (order === 3) {
    return `<svg viewBox="0 0 ${W} ${H}" style="width:110px;height:74px;display:block"><circle cx="${cx}" cy="${cy}" r="30" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.8"/><polygon points="${cx},11 86,56 34,56" fill="none" stroke="var(--accent)" stroke-width="1.1"/><polygon points="${cx},71 86,26 34,26" fill="none" stroke="var(--accent)" stroke-width="1.1"/></svg>`;
  }
  if (order <= 6) {
    return `<svg viewBox="0 0 ${W} ${H}" style="width:110px;height:74px;display:block"><rect x="26" y="11" width="68" height="60" rx="16" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.8"/><rect x="42" y="24" width="36" height="34" rx="7" fill="none" stroke="var(--accent)" stroke-width="1.2"/><circle cx="${cx}" cy="${cy}" r="4.5" fill="var(--accent)"/></svg>`;
  }
  return `<svg viewBox="0 0 ${W} ${H}" style="width:110px;height:74px;display:block"><circle cx="${cx}" cy="${cy}" r="31" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.8"/><polygon points="60,18 76,25 83,41 76,57 60,64 44,57 37,41 44,25" fill="none" stroke="var(--accent)" stroke-width="1.2"/><circle cx="${cx}" cy="${cy}" r="${order >= 9 ? 1.5 : 3.5}" fill="var(--accent)"/></svg>`;
}

export function mountCutEvolution(container, ctx) {
  let query = '';
  const stages = [...DS.cutEvolution].sort((a, b) => a.stageOrder - b.stageOrder);

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">HISTORICAL DIAMOND CUTTING · ${stages.length} CHRONOLOGICAL STAGES</p>
        <h1>Historical Diamond Cut Evolution</h1>
        <p class="muted">Trace diamond faceting from 14th-century Point &amp; Table cuts through Rose, Mazarin, Peruzzi, Old Mine, Old European, Transitional, and Modern Round Brilliants.</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap">
        <input id="ce-q" type="search" placeholder="Search stage, culet, girdle, or era (e.g. Old Mine, Rose, Tolkowsky)..." style="max-width:420px;flex:1">
        <div class="actions">
          <button type="button" class="btn primary" id="ce-copy">Copy Cut Evolution</button>
          <button type="button" class="btn" id="ce-reset">Reset</button>
        </div>
      </div>
    </div>

    <div id="ce-list" style="display:grid;gap:.85rem"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function render() {
    const q = query.trim().toLowerCase();
    const list = stages.filter(s => !q || `${s.name} ${s.dateRange} ${s.structuralTraits} ${s.culet} ${s.girdle} ${(s.primaryPeriods || []).join(' ')}`.toLowerCase().includes(q));
    $('ce-list').innerHTML = list.map(s => `
      <div class="card">
        <div style="display:flex;gap:1rem;flex-wrap:wrap;align-items:flex-start">
          <div>${renderCutStageSvg(s.stageOrder)}</div>
          <div style="flex:1;min-width:220px">
            <div style="display:flex;justify-content:space-between;gap:.5rem;flex-wrap:wrap;align-items:baseline;margin-bottom:.3rem">
              <h3 style="margin:0">Stage ${s.stageOrder}: ${esc(s.name)}</h3>
              <span class="tag accent">${esc(s.dateRange)}</span>
            </div>
            <p style="margin:0 0 .4rem;font-size:.87rem">${esc(s.structuralTraits)}</p>
            <div class="kv-list">
              <div class="kv-row"><span class="kv-label">Table Range</span><span class="kv-val">${esc(s.tableRange)}</span></div>
              <div class="kv-row"><span class="kv-label">Culet</span><span class="kv-val">${esc(s.culet)}</span></div>
              <div class="kv-row"><span class="kv-label">Girdle</span><span class="kv-val">${esc(s.girdle)}</span></div>
              <div class="kv-row"><span class="kv-label">Primary Periods</span><span class="kv-val">${esc((s.primaryPeriods || []).join(', '))}</span></div>
            </div>
          </div>
        </div>
      </div>
    `).join('') || `<p class="muted">No cut evolution stages match your search.</p>`;
  }

  $('ce-q').oninput = e => { query = e.target.value; render(); };
  $('ce-copy').onclick = () => ctx.copyText('MineralAtlas Historical Diamond Cut Evolution\n' + stages.map(s => `${s.stageOrder}. ${s.name} (${s.dateRange}): Table ${s.tableRange}, Culet ${s.culet}, Girdle ${s.girdle}`).join('\n'), 'Cut evolution copied');
  $('ce-reset').onclick = () => { query = ''; $('ce-q').value = ''; render(); ctx.showToast('Filter cleared'); };

  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 3. MOURNING & SENTIMENTAL JEWELRY GUIDE
// ═══════════════════════════════════════════════════════════════════════════
export function mountMourningJewelry(container, ctx) {
  let query = '';
  const mourningPeriods = chronologicalTimeline(filterPeriods({ mourningOnly: true }));

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">HISTORICAL SPECIALTY GUIDE · ${mourningPeriods.length} MOURNING-RELEVANT PERIODS</p>
        <h1>Mourning &amp; Sentimental Jewelry</h1>
        <p class="muted">Curated historical reference covering Georgian and Victorian mourning rings, hairwork, Whitby jet, vulcanite/gutta-percha, lover's eyes, acrostic jewels, and memento mori.</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap">
        <input id="mj-q" type="search" placeholder="Search mourning motifs, jet, hairwork, enamel, acrostic..." style="max-width:420px;flex:1">
        <div class="actions">
          <button type="button" class="btn primary" id="mj-copy">Copy Guide</button>
          <button type="button" class="btn" id="mj-reset">Reset</button>
        </div>
      </div>
    </div>

    <div id="mj-list" style="display:grid;gap:.85rem"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function render() {
    const list = chronologicalTimeline(filterPeriods({ mourningOnly: true, query }));
    $('mj-list').innerHTML = list.map(p => `
      <div class="card">
        <div style="display:flex;justify-content:space-between;gap:.4rem;flex-wrap:wrap;align-items:baseline;margin-bottom:.3rem">
          <h3 style="margin:0">${esc(p.name)}</h3>
          <span class="tag accent">${esc(p.dateDisplay)}</span>
        </div>
        <p style="margin:0 0 .4rem;font-size:.87rem">${esc(p.summary)}</p>
        <div class="kv-list">
          <div class="kv-row"><span class="kv-label">Key Materials</span><span class="kv-val" style="max-width:72%;font-weight:500">${esc([...(p.metalsAndAlloys || []), ...(p.gemstones || [])].slice(0, 8).join(', '))}</span></div>
          <div class="kv-row"><span class="kv-label">Motifs &amp; Forms</span><span class="kv-val" style="max-width:72%;font-weight:500">${esc([...(p.motifs || []), ...(p.jewelryForms || [])].slice(0, 8).join(', '))}</span></div>
        </div>
        <p class="muted" style="margin:.35rem 0 0;font-size:.81rem"><strong>Authentication &amp; Alterations:</strong> ${esc(p.authenticationConsiderations)} ${esc(p.reproductionsAndAlterations)}</p>
      </div>
    `).join('') || `<p class="muted">No mourning entries match your search.</p>`;
  }

  $('mj-q').oninput = e => { query = e.target.value; render(); };
  $('mj-copy').onclick = () => ctx.copyText('MineralAtlas Mourning & Sentimental Jewelry Guide\n' + mourningPeriods.map(p => `• ${p.name} (${p.dateDisplay}): ${p.summary}`).join('\n'), 'Mourning guide copied');
  $('mj-reset').onclick = () => { query = ''; $('mj-q').value = ''; render(); ctx.showToast('Search cleared'); };

  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 4. IMPORTANT JEWELRY HOUSES & DESIGNERS (14 PROFILES)
// ═══════════════════════════════════════════════════════════════════════════
export function mountJewelryHouses(container, ctx) {
  let query = '';

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">HISTORICAL MAKER REFERENCE · ${DS.houses.length} INFLUENTIAL HOUSES</p>
        <h1>Important Jewelry Houses &amp; Designers</h1>
        <p class="muted">Factual historical profiles, signature techniques, and hallmark notes for ${DS.houses.length} influential houses (never a substitute for independent archive authentication).</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap">
        <input id="jh-hq" type="search" placeholder="Search house, country, technique (e.g. Cartier, Fabergé, Lalique, Mystery Set)..." style="max-width:440px;flex:1">
        <div class="actions">
          <button type="button" class="btn primary" id="jh-hcopy">Copy Houses</button>
          <button type="button" class="btn" id="jh-hreset">Reset</button>
        </div>
      </div>
    </div>

    <div id="jh-hgrid" class="grid-2"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function render() {
    const list = filterHouses(query);
    $('jh-hgrid').innerHTML = list.map(h => `
      <div class="card">
        <div style="display:flex;justify-content:space-between;gap:.4rem;align-items:baseline;margin-bottom:.25rem">
          <h3 style="margin:0">${esc(h.name)}</h3>
          <span class="tag accent">${esc(h.country)}</span>
        </div>
        <div class="muted" style="font-size:.8rem;margin-bottom:.4rem">${esc(h.activePeriod)}</div>
        <div class="chip-row" style="margin-bottom:.45rem">${(h.associatedPeriods || []).map(p => `<span class="tag">${esc(p)}</span>`).join('')}</div>
        <p style="margin:0 0 .3rem;font-size:.85rem"><strong>Signature Techniques:</strong> ${esc(h.signatureTechniques)}</p>
        <p class="muted" style="margin:0;font-size:.8rem"><strong>Hallmark Notes:</strong> ${esc(h.hallmarkNotes)}</p>
      </div>
    `).join('') || `<p class="muted">No jewelry houses match your search.</p>`;
  }

  $('jh-hq').oninput = e => { query = e.target.value; render(); };
  $('jh-hcopy').onclick = () => {
    const list = filterHouses(query);
    ctx.copyText(`MineralAtlas Jewelry Houses (${list.length})\n` + list.map(h => `• ${h.name} (${h.country}, ${h.activePeriod}): ${h.signatureTechniques}`).join('\n'), 'Houses copied');
  };
  $('jh-hreset').onclick = () => { query = ''; $('jh-hq').value = ''; render(); ctx.showToast('Search cleared'); };

  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 5. JEWELRY PERIOD IDENTIFICATION ASSISTANT
// ═══════════════════════════════════════════════════════════════════════════
export function mountPeriodAssistant(container, ctx) {
  let state = {
    activeCat: 'Metal',
    activeComponent: 'Mounting',
    observations: [],
    hallmarksNote: '',
    makersMarkObserved: false,
    provenanceNote: '',
  };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">EVIDENCE-BASED PERIOD ANALYSIS · ANACHRONISM &amp; COMPOSITE DETECTOR</p>
        <h1>Jewelry Period Identification Assistant</h1>
        <p class="muted">Record component-level clues (metal, diamond cut, setting, enamel, motifs, findings, alterations) to evaluate candidate eras, revivals, and composite assemblies with zero invented percentages.</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="form-grid" style="margin-bottom:.7rem">
          <div class="field">
            <label for="pa-comp">Component Being Examined</label>
            <select id="pa-comp">${COMPONENT_TAGS.map(c => `<option value="${c.id}"${c.id === state.activeComponent ? ' selected' : ''}>${esc(c.label)}</option>`).join('')}</select>
          </div>
          <div class="field">
            <label for="pa-cat">Clue Category</label>
            <select id="pa-cat">${OBSERVATION_CATALOG.map(c => `<option value="${esc(c.category)}">${esc(c.category)}</option>`).join('')}</select>
          </div>
        </div>

        <div class="chip-row" id="pa-opts" style="margin-bottom:.8rem"></div>

        <div class="form-grid" style="margin-bottom:.75rem">
          <div class="field">
            <label for="pa-hall">Hallmarks / Assay Marks</label>
            <input id="pa-hall" type="text" placeholder="e.g. UK 625, French eagle head, dog head">
          </div>
          <div class="field">
            <label for="pa-prov">Provenance Note (Optional)</label>
            <input id="pa-prov" type="text" placeholder="User-supplied context">
          </div>
        </div>

        <label class="toggle-row" style="margin-top:0">
          <input type="checkbox" id="pa-maker"> Maker's mark observed
        </label>

        <div id="pa-selected" style="margin-bottom:.75rem"></div>

        <div class="actions">
          <button type="button" class="btn primary" id="pa-copy">Copy Examination Summary</button>
          <button type="button" class="btn" id="pa-reset">Reset</button>
        </div>
      </div>

      <div class="card" id="pa-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastResults = [];

  function render() {
    const catObj = OBSERVATION_CATALOG.find(c => c.category === state.activeCat) || OBSERVATION_CATALOG[0];
    $('pa-opts').innerHTML = catObj.options.map(opt => {
      const selected = state.observations.some(o => o.category === catObj.category && o.value === opt);
      return `<button type="button" class="chip" data-opt="${esc(opt)}" aria-pressed="${selected}">${esc(opt)}</button>`;
    }).join('');

    $('pa-opts').querySelectorAll('button[data-opt]').forEach(b => {
      b.onclick = () => {
        const val = b.dataset.opt;
        const idx = state.observations.findIndex(o => o.category === catObj.category && o.value === val);
        if (idx >= 0) state.observations.splice(idx, 1);
        else state.observations.push({ component: state.activeComponent, category: catObj.category, value: val });
        render();
      };
    });

    $('pa-selected').innerHTML = state.observations.length
      ? `<div class="chip-row">${state.observations.map((o, i) => `<button type="button" class="tag accent" data-rm="${i}" style="cursor:pointer;border:0">${esc(o.category)}: ${esc(o.value)} ✕</button>`).join('')}</div>`
      : `<p class="muted" style="font-size:.82rem;margin:0">Select observed clues above (e.g. Platinum + Old European Cut + Millegrain) to evaluate candidate historical periods.</p>`;

    $('pa-selected').querySelectorAll('button[data-rm]').forEach(b => {
      b.onclick = () => { state.observations.splice(Number(b.dataset.rm), 1); render(); };
    });

    lastResults = evaluatePeriodId(state);
    const tierCol = id => id === 'Strong' ? '#10b981' : id === 'RevivalOrComposite' ? '#f59e0b' : id === 'Conflicting' ? '#ef4444' : 'var(--accent)';

    $('pa-output').innerHTML = `
      <div class="metric-hero">
        <p class="eyebrow">CANDIDATE HISTORICAL PERIODS</p>
        <div class="metric-value" style="font-size:1.25rem">${lastResults.length} Candidate Period(s) · ${state.observations.length} Clue(s)</div>
        <p class="metric-sub">Evidence-based alignment tiers only — never definitive authentication or provenance.</p>
      </div>
      <div style="display:grid;gap:.65rem;max-height:540px;overflow:auto">
        ${lastResults.map(r => `
          <div class="panel" style="border-left:4px solid ${tierCol(r.alignmentTier.id)}">
            <div style="display:flex;justify-content:space-between;gap:.4rem;flex-wrap:wrap;margin-bottom:.25rem">
              <strong>${esc(r.period.name)} (${esc(r.period.dateDisplay)})</strong>
              <span class="tag ${r.alignmentTier.id === 'Strong' ? 'accent' : 'warn'}">${esc(r.alignmentTier.label)}</span>
            </div>
            <p style="margin:0 0 .25rem;font-size:.83rem"><strong>Supporting (${r.supporting.length}):</strong> ${esc(r.supporting.join('; '))}</p>
            ${r.conflicting.length ? `<p style="margin:0 0 .25rem;font-size:.83rem;color:var(--err-text)"><strong>Conflicting / Anachronisms:</strong> ${esc(r.conflicting.join(' '))}</p>` : ''}
            ${r.potentialAlterations.length ? `<p style="margin:0 0 .25rem;font-size:.81rem"><strong>Composite / Alteration Watch:</strong> ${esc(r.potentialAlterations.join(' '))}</p>` : ''}
            ${r.possibleRevivals.length ? `<p class="muted" style="margin:0 0 .2rem;font-size:.8rem"><strong>Revivals to consider:</strong> ${esc(r.possibleRevivals.join(', '))}</p>` : ''}
            <p class="muted" style="margin:0;font-size:.78rem"><strong>Missing Evidence:</strong> ${esc(r.missingEvidence.join('; '))}</p>
          </div>
        `).join('') || `<p class="muted">No observations recorded yet.</p>`}
      </div>
    `;
  }

  $('pa-comp').onchange = e => { state.activeComponent = e.target.value; };
  $('pa-cat').onchange = e => {
    state.activeCat = e.target.value;
    const defComp = OBSERVATION_CATALOG.find(c => c.category === state.activeCat)?.defaultComponent;
    if (defComp) { state.activeComponent = defComp; $('pa-comp').value = defComp; }
    render();
  };
  $('pa-hall').oninput = e => { state.hallmarksNote = e.target.value; render(); };
  $('pa-prov').oninput = e => { state.provenanceNote = e.target.value; };
  $('pa-maker').onchange = e => { state.makersMarkObserved = e.target.checked; render(); };
  $('pa-copy').onclick = () => ctx.copyText(formatPeriodExaminationSummary(state, lastResults), 'Period examination summary copied');
  $('pa-reset').onclick = () => {
    state = { activeCat: 'Metal', activeComponent: 'Mounting', observations: [], hallmarksNote: '', makersMarkObserved: false, provenanceNote: '' };
    $('pa-cat').value = 'Metal';
    $('pa-comp').value = 'Mounting';
    $('pa-hall').value = '';
    $('pa-prov').value = '';
    $('pa-maker').checked = false;
    render();
    ctx.showToast('Period assistant reset');
  };

  render();
}
