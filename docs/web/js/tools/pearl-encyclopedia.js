/**
 * MineralAtlas Web — Pearl Species, X-Ray ID & Treatments UI
 *
 * Route: #pearl-encyclopedia (androidId: lab.pearl.encyclopedia)
 * Lazy-loads docs/web/data/pearl_encyclopedia.json (exported from laboratories/pearls.sqlite).
 */

import {
  loadPearlEncyclopediaData,
  formatPearlCitation,
  filterMolluskSpecies,
  filterPearlTreatments,
  groupValueFactors,
  filterPearlTerminology,
  formatPearlCopySummary,
} from '../engines/pearl-encyclopedia-engine.js';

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
  let tab = 'species';
  let query = '';
  let habitat = 'ALL';
  let nacreous = 'ALL';
  let treatCat = 'ALL';
  let termCat = 'ALL';

  const load = () => {
    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Pearl Laboratory &middot; Lazy Dataset</span>
          <h2>Pearl Species, X-Ray ID &amp; Treatments</h2>
          <p>15 mollusk species, 9 X-radiography / micro-CT / SSEF &amp; treatment protocols, GIA value factors, shapes, overtones &amp; terminology.</p>
        </div>
      </div>
      <div class="card"><p class="muted" style="margin:0;">Loading lazy pearl dataset (<code>pearl_encyclopedia.json</code>) on demand\u2026</p></div>
    `;
    loadPearlEncyclopediaData()
      .then(d => { if (!alive) return; data = d; render(); })
      .catch(err => {
        if (!alive) return;
        container.innerHTML = `
          <div class="notice-banner err"><div><strong>Failed to load pearl encyclopedia.</strong> ${esc(err?.message || err)}</div></div>
          <div class="actions" style="margin-top:12px;"><button type="button" class="btn-sm primary" id="pe-retry">Retry</button></div>
        `;
        container.querySelector('#pe-retry')?.addEventListener('click', load);
      });
  };

  function render() {
    if (!data) return;
    const species = filterMolluskSpecies(data, { query, habitat, nacreous });
    const treats = filterPearlTreatments(data, { query, category: treatCat });
    const terms = filterPearlTerminology(data, { query, category: termCat });
    const vfGroups = groupValueFactors(data);
    const treatCats = [...new Set(data.treatmentsTesting.map(t => t.category).filter(Boolean))];
    const termCats = [...new Set(data.terminology.map(t => t.category).filter(Boolean))];

    let bodyHtml = '';
    if (tab === 'species') {
      bodyHtml = `
        <div class="card" style="margin-bottom:14px;">
          <div class="grid-3">
            <div class="field">
              <label for="pe-q">Search species, mollusk, region, or color</label>
              <input id="pe-q" type="text" value="${esc(query)}" placeholder="e.g. Akoya, Pinctada, Conch, Melo, Tahitian\u2026" />
            </div>
            <div class="field">
              <label for="pe-hab">Habitat Water</label>
              <select id="pe-hab">
                <option value="ALL"${habitat === 'ALL' ? ' selected' : ''}>All Habitats</option>
                <option value="saltwater"${habitat === 'saltwater' ? ' selected' : ''}>Saltwater / Marine</option>
                <option value="freshwater"${habitat === 'freshwater' ? ' selected' : ''}>Freshwater</option>
              </select>
            </div>
            <div class="field">
              <label for="pe-nac">Structure</label>
              <select id="pe-nac">
                <option value="ALL"${nacreous === 'ALL' ? ' selected' : ''}>All Structures</option>
                <option value="nacreous"${nacreous === 'nacreous' ? ' selected' : ''}>Nacreous</option>
                <option value="non_nacreous"${nacreous === 'non_nacreous' ? ' selected' : ''}>Non-Nacreous (Porcelaneous)</option>
              </select>
            </div>
          </div>
          <div class="actions" style="margin-top:10px;">
            <span class="pill">${species.length} / ${data.molluskSpecies.length} species</span>
            <button type="button" class="btn-sm" id="pe-reset">Reset filters</button>
          </div>
        </div>
        <div class="grid-2">
          ${species.length ? species.map(s => `
            <article class="card">
              <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;flex-wrap:wrap;">
                <div>
                  <span class="badge ${s.nacreous ? 'ok' : 'warn'}">${s.nacreous ? 'Nacreous' : 'Non-Nacreous'}</span>
                  <span class="pill">${esc(s.habitat_water)}</span>
                  <h3 style="margin:6px 0 2px;">${esc(s.common_type)}</h3>
                  <div class="muted" style="font-size:0.84rem;font-style:italic;">${esc(s.scientific_name)} &mdash; ${esc(s.common_mollusk)}</div>
                </div>
                <button type="button" class="btn-sm" data-copy-sp="${s.id}">Copy</button>
              </div>
              <div class="result-grid" style="margin:10px 0;">
                <div class="metric"><span class="metric-label">Typical Size</span><span class="metric-value" style="font-size:0.9rem;">${esc(s.typical_size_mm || '\u2014')}</span></div>
                <div class="metric"><span class="metric-label">Nucleation</span><span class="metric-value" style="font-size:0.86rem;">${esc(s.nucleation_method || '\u2014')}</span></div>
              </div>
              <p class="muted" style="font-size:0.84rem;margin:4px 0;"><strong>Colors:</strong> ${esc(s.typical_colors || '\u2014')}</p>
              <p class="muted" style="font-size:0.84rem;margin:4px 0;"><strong>Key Regions:</strong> ${esc(s.key_regions || '\u2014')}</p>
              <p style="font-size:0.88rem;margin:6px 0 0;">${esc(s.notes || '')}</p>
              <p class="muted" style="font-size:0.76rem;margin:8px 0 0;">Source: ${esc(formatPearlCitation(data, s.source_id, s.locator))}</p>
            </article>
          `).join('') : '<div class="card"><p class="muted" style="margin:0;">No mollusk species match the active filters.</p></div>'}
        </div>
      `;
    } else if (tab === 'treatments') {
      bodyHtml = `
        <div class="card" style="margin-bottom:14px;">
          <div class="grid-2">
            <div class="field">
              <label for="pe-q">Search X-ray, micro-CT, SSEF, dyeing, irradiation, or cues</label>
              <input id="pe-q" type="text" value="${esc(query)}" placeholder="e.g. X-radiography, micro-CT, silver nitrate, bleach\u2026" />
            </div>
            <div class="field">
              <label for="pe-tcat">Category</label>
              <select id="pe-tcat">
                <option value="ALL"${treatCat === 'ALL' ? ' selected' : ''}>All Categories</option>
                ${treatCats.map(c => `<option value="${esc(c)}"${treatCat === c ? ' selected' : ''}>${esc(c)}</option>`).join('')}
              </select>
            </div>
          </div>
          <div class="actions" style="margin-top:10px;">
            <span class="pill">${treats.length} / ${data.treatmentsTesting.length} records</span>
            <button type="button" class="btn-sm" id="pe-reset">Reset filters</button>
          </div>
        </div>
        <div class="grid-2">
          ${treats.map(t => `
            <article class="card">
              <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;flex-wrap:wrap;">
                <div>
                  <span class="badge warn">${esc(t.category)}</span>
                  <h3 style="margin:6px 0 4px;">${esc(t.name)}</h3>
                </div>
                <button type="button" class="btn-sm" data-copy-tr="${t.id}">Copy</button>
              </div>
              <p class="muted" style="font-size:0.84rem;margin:4px 0;"><strong>Target Pearls:</strong> ${esc(t.target_pearls || '\u2014')}</p>
              <p style="font-size:0.88rem;margin:6px 0;"><strong>Visual / Microscopic Cues:</strong> ${esc(t.visual_cues || '\u2014')}</p>
              <p style="font-size:0.88rem;margin:6px 0;"><strong>Lab Testing (X-Ray / Micro-CT / Spectroscopy):</strong> ${esc(t.lab_testing_cues || '\u2014')}</p>
              <p class="muted" style="font-size:0.84rem;margin:6px 0 0;"><strong>Disclosure:</strong> ${esc(t.disclosure_notes || '\u2014')}</p>
              <p class="muted" style="font-size:0.76rem;margin:8px 0 0;">Source: ${esc(formatPearlCitation(data, t.source_id, t.locator))}</p>
            </article>
          `).join('')}
        </div>
      `;
    } else if (tab === 'factors') {
      bodyHtml = `
        <div class="grid-2">
          ${vfGroups.map(g => `
            <article class="card">
              <span class="badge ok">${esc(g.category || 'GIA Factor')}</span>
              <h3 style="margin:6px 0 10px;">${esc(g.name)}</h3>
              <div class="table-wrap">
                <table>
                  <thead><tr><th>Grade / Term</th><th>Definition &amp; Protocol</th></tr></thead>
                  <tbody>
                    ${g.rows.map(r => `
                      <tr>
                        <td><strong>${esc(r.grade_term)}</strong></td>
                        <td>
                          <div>${esc(r.definition)}</div>
                          ${r.observation_protocol ? `<div class="muted" style="font-size:0.8rem;margin-top:3px;">${esc(r.observation_protocol)}</div>` : ''}
                        </td>
                      </tr>
                    `).join('')}
                  </tbody>
                </table>
              </div>
            </article>
          `).join('')}
        </div>
      `;
    } else if (tab === 'reference') {
      bodyHtml = `
        <div class="card" style="margin-bottom:14px;">
          <h3 style="margin:0 0 8px;">Pearl Shapes (${data.pearlShapes.length})</h3>
          <div class="table-wrap">
            <table>
              <thead><tr><th>Shape</th><th>Group</th><th>GIA Official</th><th>Axes &amp; Volume Model</th><th>Description</th></tr></thead>
              <tbody>
                ${data.pearlShapes.map(s => `
                  <tr>
                    <td><strong>${esc(s.name)}</strong></td>
                    <td>${esc(s.shape_group)}</td>
                    <td>${s.is_official_gia ? '<span class="badge ok">GIA</span>' : '<span class="pill">Trade</span>'}</td>
                    <td class="muted" style="font-size:0.82rem;">${esc([s.measurement_axes, s.volume_model].filter(Boolean).join(' \u00b7 '))}</td>
                    <td>${esc(s.description)}</td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          </div>
        </div>
        <div class="grid-2" style="margin-bottom:14px;">
          <div class="card">
            <h3 style="margin:0 0 8px;">Pearl Overtones (${data.pearlOvertones.length})</h3>
            ${data.pearlOvertones.map(o => `
              <div style="display:flex;align-items:flex-start;gap:10px;padding:7px 0;border-bottom:1px solid var(--border);">
                <span style="width:18px;height:18px;border-radius:50%;flex:0 0 18px;margin-top:2px;border:1px solid var(--border-strong);background:${esc(o.swatch_hex || '#ccc')};"></span>
                <div>
                  <strong>${esc(o.name)}</strong> <span class="muted" style="font-size:0.82rem;">(${esc(o.tone_group)})</span>
                  <div class="muted" style="font-size:0.84rem;">${esc(o.description)}</div>
                </div>
              </div>
            `).join('')}
          </div>
          <div class="card">
            <h3 style="margin:0 0 8px;">Strand Length Standards (${data.strandStandards.length})</h3>
            <div class="table-wrap">
              <table>
                <thead><tr><th>Style</th><th>Inches</th><th>cm</th><th>Typical Use</th></tr></thead>
                <tbody>
                  ${data.strandStandards.map(st => `
                    <tr>
                      <td><strong>${esc(st.style_name)}</strong></td>
                      <td>${esc(st.length_inches)}</td>
                      <td>${esc(st.length_cm)}</td>
                      <td class="muted" style="font-size:0.83rem;">${esc(st.typical_use)}</td>
                    </tr>
                  `).join('')}
                </tbody>
              </table>
            </div>
          </div>
        </div>
        ${data.studies.length ? `
          <div class="card">
            <h3 style="margin:0 0 8px;">Published Pearl Laboratory Studies (${data.studies.length})</h3>
            ${data.studies.map(st => `
              <div style="padding:8px 0;border-bottom:1px solid var(--border);">
                <strong>${esc(st.title)}</strong> <span class="muted">(${esc(st.authors)}, ${esc(st.year)} &middot; n=${esc(st.sample_size)})</span>
                <p style="margin:4px 0 6px;font-size:0.88rem;">${esc(st.summary)}</p>
                ${st.series?.length ? `<div class="actions">${st.series.map(sr => `<span class="pill">${esc(sr.label)}: ${esc(sr.numeric_value ?? sr.count_value ?? '')} ${esc(sr.metric_unit || '')}</span>`).join('')}</div>` : ''}
              </div>
            `).join('')}
          </div>
        ` : ''}
      `;
    } else {
      bodyHtml = `
        <div class="card" style="margin-bottom:14px;">
          <div class="grid-2">
            <div class="field">
              <label for="pe-q">Search pearl terminology</label>
              <input id="pe-q" type="text" value="${esc(query)}" placeholder="e.g. Orient, Keshi, Mabe, Conchiolin, Blister\u2026" />
            </div>
            <div class="field">
              <label for="pe-termcat">Category</label>
              <select id="pe-termcat">
                <option value="ALL"${termCat === 'ALL' ? ' selected' : ''}>All Categories</option>
                ${termCats.map(c => `<option value="${esc(c)}"${termCat === c ? ' selected' : ''}>${esc(c)}</option>`).join('')}
              </select>
            </div>
          </div>
          <div class="actions" style="margin-top:10px;">
            <span class="pill">${terms.length} / ${data.terminology.length} terms</span>
            <button type="button" class="btn-sm" id="pe-reset">Reset</button>
          </div>
        </div>
        <div class="grid-2">
          ${terms.map(t => `
            <article class="card">
              <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;">
                <div>
                  <span class="pill">${esc(t.category)}</span>
                  <h3 style="margin:6px 0 4px;">${esc(t.term)}</h3>
                </div>
                <button type="button" class="btn-sm" data-copy-term="${t.id}">Copy</button>
              </div>
              <p style="margin:6px 0 0;font-size:0.88rem;">${esc(t.definition)}</p>
              <p class="muted" style="font-size:0.76rem;margin:8px 0 0;">Source: ${esc(formatPearlCitation(data, t.source_id, t.locator))}</p>
            </article>
          `).join('')}
        </div>
      `;
    }

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Pearl Laboratory &middot; Lazy Dataset</span>
          <h2>Pearl Species, X-Ray ID &amp; Treatments</h2>
          <p>15 mollusk species (Akoya, South Sea, Tahitian, Freshwater, Conch, Melo, Abalone, Pipi, Quahog), X-radiography / micro-CT / SSEF testing, GIA 7 Value Factors, shapes, overtones &amp; terminology.</p>
        </div>
      </div>

      <div class="actions" style="margin-bottom:14px;">
        <button type="button" class="btn-sm${tab === 'species' ? ' primary' : ''}" data-tab="species">Mollusk Species (${data.molluskSpecies.length})</button>
        <button type="button" class="btn-sm${tab === 'treatments' ? ' primary' : ''}" data-tab="treatments">X-Ray ID &amp; Treatments (${data.treatmentsTesting.length})</button>
        <button type="button" class="btn-sm${tab === 'factors' ? ' primary' : ''}" data-tab="factors">GIA Value Factors (${data.valueFactors.length})</button>
        <button type="button" class="btn-sm${tab === 'reference' ? ' primary' : ''}" data-tab="reference">Shapes, Overtones &amp; Studies</button>
        <button type="button" class="btn-sm${tab === 'terminology' ? ' primary' : ''}" data-tab="terminology">Terminology (${data.terminology.length})</button>
        <button type="button" class="btn-sm" id="pe-goto-hub">Pearl Laboratory Hub &rarr;</button>
      </div>

      ${bodyHtml}
    `;

    container.querySelectorAll('[data-tab]').forEach(btn => {
      btn.addEventListener('click', () => { tab = btn.dataset.tab; render(); });
    });
    container.querySelector('#pe-goto-hub')?.addEventListener('click', () => ctx.navigate('pearl-lab'));
    container.querySelector('#pe-q')?.addEventListener('input', e => {
      query = e.target.value;
      render();
      const inp = container.querySelector('#pe-q');
      if (inp) { inp.focus(); inp.setSelectionRange(query.length, query.length); }
    });
    container.querySelector('#pe-hab')?.addEventListener('change', e => { habitat = e.target.value; render(); });
    container.querySelector('#pe-nac')?.addEventListener('change', e => { nacreous = e.target.value; render(); });
    container.querySelector('#pe-tcat')?.addEventListener('change', e => { treatCat = e.target.value; render(); });
    container.querySelector('#pe-termcat')?.addEventListener('change', e => { termCat = e.target.value; render(); });
    container.querySelector('#pe-reset')?.addEventListener('click', () => {
      query = ''; habitat = 'ALL'; nacreous = 'ALL'; treatCat = 'ALL'; termCat = 'ALL'; render();
    });
    container.querySelectorAll('[data-copy-sp]').forEach(btn => {
      btn.addEventListener('click', () => {
        const item = data.molluskSpecies.find(x => String(x.id) === btn.dataset.copySp);
        ctx.copyText(formatPearlCopySummary('species', item, data), `Copied ${item?.common_type || 'species'}`);
      });
    });
    container.querySelectorAll('[data-copy-tr]').forEach(btn => {
      btn.addEventListener('click', () => {
        const item = data.treatmentsTesting.find(x => String(x.id) === btn.dataset.copyTr);
        ctx.copyText(formatPearlCopySummary('treatment', item, data), `Copied ${item?.name || 'protocol'}`);
      });
    });
    container.querySelectorAll('[data-copy-term]').forEach(btn => {
      btn.addEventListener('click', () => {
        const item = data.terminology.find(x => String(x.id) === btn.dataset.copyTerm);
        ctx.copyText(formatPearlCopySummary('term', item, data), `Copied ${item?.term || 'term'}`);
      });
    });
  }

  load();
  return () => { alive = false; };
}
