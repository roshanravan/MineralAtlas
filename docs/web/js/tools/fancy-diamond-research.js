/**
 * MineralAtlas Web — Fancy Color Diamond Science & Historic Studies UI
 *
 * Exports:
 * - mountFancyDiamondScience(container, ctx)  -> lab.fancy_diamond.science
 * - mountFancyDiamondStudies(container, ctx)  -> lab.fancy_diamond.studies
 *
 * Lazy-loads docs/web/data/fancy_diamond_lab.json on demand.
 */

import {
  loadFancyDiamondLabData,
  formatCitation,
  filterColorCauses,
  filterTreatmentsScreening,
  filterTerminology,
  filterNotableDiamonds,
  groupStudySeries,
  formatScienceCopySummary,
} from '../engines/fancy-diamond-lab-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function renderLoading(container, title, subtitle) {
  container.innerHTML = `
    <div class="tool-header">
      <div>
        <span class="eyebrow">Fancy Color Diamond Laboratory</span>
        <h2>${esc(title)}</h2>
        <p>${esc(subtitle)}</p>
      </div>
    </div>
    <div class="card">
      <p class="muted" style="margin:0;">Loading lazy scientific dataset (<code>fancy_diamond_lab.json</code>) on demand\u2026</p>
    </div>
  `;
}

function renderError(container, err, onRetry) {
  container.innerHTML = `
    <div class="notice-banner err">
      <div><strong>Could not load Fancy Diamond Lab dataset.</strong> ${esc(err?.message || err)}</div>
    </div>
    <div class="actions" style="margin-top:12px;">
      <button type="button" class="btn-sm primary" id="fd-retry">Retry load</button>
    </div>
  `;
  container.querySelector('#fd-retry')?.addEventListener('click', onRetry);
}

// ── 1. Diamond Causes of Color, Types & Screening ────────────────────────────

export function mountFancyDiamondScience(container, ctx) {
  let alive = true;
  let data = null;
  let tab = 'causes';
  let query = '';
  let typeFilter = 'ALL';
  let treatCategory = 'ALL';
  let termClass = 'ALL';

  const load = () => {
    renderLoading(
      container,
      'Diamond Causes of Color, Types & Screening',
      '13 verified causes of color, 6 diamond types (IaA\u2013IIb), origin/treatment screening protocols & commercial terminology.'
    );
    loadFancyDiamondLabData()
      .then(d => {
        if (!alive) return;
        data = d;
        render();
      })
      .catch(err => {
        if (!alive) return;
        renderError(container, err, load);
      });
  };

  function render() {
    if (!data) return;
    const treatCats = [...new Set(data.treatmentsScreening.map(r => r.category).filter(Boolean))];
    const termClasses = [...new Set(data.terminology.map(r => r.classification).filter(Boolean))];
    const causes = filterColorCauses(data, { query, diamondType: typeFilter });
    const treats = filterTreatmentsScreening(data, { query, category: treatCategory });
    const terms = filterTerminology(data, { query, classification: termClass });

    let bodyHtml = '';
    if (tab === 'causes') {
      bodyHtml = `
        <div class="card" style="margin-bottom:14px;">
          <div class="grid-2">
            <div class="field">
              <label for="fds-q">Filter causes, defects, spectra, or hues</label>
              <input id="fds-q" type="text" value="${esc(query)}" placeholder="e.g. N3, boron, GR1, H3, nitrogen, pink\u2026" />
            </div>
            <div class="field">
              <label for="fds-dt">Diamond Type</label>
              <select id="fds-dt">
                <option value="ALL"${typeFilter === 'ALL' ? ' selected' : ''}>All Diamond Types</option>
                ${['IaA', 'IaB', 'IaAB', 'Ib', 'IIa', 'IIb'].map(t => `<option value="${t}"${typeFilter === t ? ' selected' : ''}>Type ${t}</option>`).join('')}
              </select>
            </div>
          </div>
          <div class="actions" style="margin-top:10px;">
            <span class="pill">${causes.length} / ${data.colorCauses.length} causes shown</span>
            <button type="button" class="btn-sm" id="fds-reset">Reset filters</button>
          </div>
        </div>
        <div class="grid-2" id="fds-list">
          ${causes.length ? causes.map(c => `
            <article class="card">
              <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;flex-wrap:wrap;">
                <div>
                  <span class="badge ok">${esc(c.defect_code || 'Defect')}</span>
                  <h3 style="margin:6px 0 4px;">${esc(c.name)}</h3>
                </div>
                <button type="button" class="btn-sm" data-copy-cause="${c.id}">Copy</button>
              </div>
              <p style="margin:6px 0 10px;font-size:0.9rem;">${esc(c.optical_mechanism)}</p>
              <div class="result-grid" style="margin-bottom:8px;">
                <div class="metric"><span class="metric-label">Typical Hues</span><span class="metric-value" style="font-size:0.92rem;">${esc(c.typical_hues || '\u2014')}</span></div>
                <div class="metric"><span class="metric-label">Diamond Types</span><span class="metric-value" style="font-size:0.92rem;">${esc(c.diamond_types || '\u2014')}</span></div>
              </div>
              <p class="muted" style="font-size:0.84rem;margin:4px 0;"><strong>Spectra:</strong> ${esc(c.spectral_features || '\u2014')}</p>
              <p class="muted" style="font-size:0.84rem;margin:4px 0;"><strong>Luminescence:</strong> ${esc(c.luminescence || '\u2014')}</p>
              <p class="muted" style="font-size:0.84rem;margin:4px 0;"><strong>Stability:</strong> ${esc(c.stability_notes || '\u2014')}</p>
              <p class="muted" style="font-size:0.76rem;margin:8px 0 0;">Source: ${esc(formatCitation(data, c.source_id, c.locator))}</p>
            </article>
          `).join('') : '<div class="card"><p class="muted" style="margin:0;">No color causes match the active filters.</p></div>'}
        </div>
      `;
    } else if (tab === 'types') {
      bodyHtml = `
        <div class="grid-2">
          ${data.diamondTypes.map(t => `
            <article class="card">
              <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;flex-wrap:wrap;">
                <div>
                  <span class="badge ok">${esc(t.parent_type || 'Type')}</span>
                  <h3 style="margin:6px 0 4px;">Type ${esc(t.type_code)}</h3>
                </div>
                <button type="button" class="btn-sm" data-copy-type="${t.id}">Copy</button>
              </div>
              <p style="margin:6px 0 8px;font-size:0.9rem;"><strong>Impurity Structure:</strong> ${esc(t.impurity_structure)}</p>
              <p class="muted" style="font-size:0.85rem;margin:4px 0;"><strong>IR Absorption:</strong> ${esc(t.ir_features)}</p>
              <p class="muted" style="font-size:0.85rem;margin:4px 0;"><strong>SWUV Transparency:</strong> ${esc(t.swuv_transparency)}</p>
              <p class="muted" style="font-size:0.85rem;margin:4px 0;"><strong>Electrical Conductivity:</strong> ${esc(t.electrical_conductivity)}</p>
              <p class="muted" style="font-size:0.85rem;margin:4px 0;"><strong>Typical Colors:</strong> ${esc(t.typical_colors)}</p>
              <p class="muted" style="font-size:0.85rem;margin:4px 0;"><strong>Rarity:</strong> ${esc(t.rarity_note)}</p>
              <p class="muted" style="font-size:0.76rem;margin:8px 0 0;">Source: ${esc(formatCitation(data, t.source_id, t.locator))}</p>
            </article>
          `).join('')}
        </div>
      `;
    } else if (tab === 'screening') {
      bodyHtml = `
        <div class="card" style="margin-bottom:14px;">
          <div class="grid-2">
            <div class="field">
              <label for="fds-q">Filter treatments, lab cues, or colors</label>
              <input id="fds-q" type="text" value="${esc(query)}" placeholder="e.g. HPHT, irradiation, CVD, coating, PL\u2026" />
            </div>
            <div class="field">
              <label for="fds-tc">Category</label>
              <select id="fds-tc">
                <option value="ALL"${treatCategory === 'ALL' ? ' selected' : ''}>All Categories</option>
                ${treatCats.map(c => `<option value="${esc(c)}"${treatCategory === c ? ' selected' : ''}>${esc(c)}</option>`).join('')}
              </select>
            </div>
          </div>
          <div class="actions" style="margin-top:10px;">
            <span class="pill">${treats.length} / ${data.treatmentsScreening.length} protocols</span>
            <button type="button" class="btn-sm" id="fds-reset">Reset filters</button>
          </div>
        </div>
        <div class="grid-2">
          ${treats.map(t => `
            <article class="card">
              <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;flex-wrap:wrap;">
                <div>
                  <span class="badge warn">${esc(t.category)}</span>
                  <h3 style="margin:6px 0 4px;">${esc(t.process_name)}</h3>
                </div>
                <button type="button" class="btn-sm" data-copy-treat="${t.id}">Copy</button>
              </div>
              <p class="muted" style="font-size:0.85rem;margin:4px 0;"><strong>Target Colors:</strong> ${esc(t.target_colors)}</p>
              <p style="font-size:0.88rem;margin:6px 0;"><strong>Visual / Microscopic Cues:</strong> ${esc(t.visual_microscopic_cues)}</p>
              <p style="font-size:0.88rem;margin:6px 0;"><strong>Spectroscopic / Lab Cues:</strong> ${esc(t.spectroscopic_lab_cues)}</p>
              <p class="muted" style="font-size:0.84rem;margin:4px 0;"><strong>Reporting Policy:</strong> ${esc(t.reporting_policy)}</p>
              ${t.caution_note ? `<div class="notice-banner warn" style="margin-top:8px;font-size:0.82rem;">${esc(t.caution_note)}</div>` : ''}
              <p class="muted" style="font-size:0.76rem;margin:8px 0 0;">Source: ${esc(formatCitation(data, t.source_id, t.locator))}</p>
            </article>
          `).join('')}
        </div>
      `;
    } else {
      bodyHtml = `
        <div class="card" style="margin-bottom:14px;">
          <div class="grid-2">
            <div class="field">
              <label for="fds-q">Filter trade terminology</label>
              <input id="fds-q" type="text" value="${esc(query)}" placeholder="e.g. Canary, Cognac, Champagne, Chameleon\u2026" />
            </div>
            <div class="field">
              <label for="fds-cls">Classification</label>
              <select id="fds-cls">
                <option value="ALL"${termClass === 'ALL' ? ' selected' : ''}>All Classifications</option>
                ${termClasses.map(c => `<option value="${esc(c)}"${termClass === c ? ' selected' : ''}>${esc(c)}</option>`).join('')}
              </select>
            </div>
          </div>
          <div class="actions" style="margin-top:10px;">
            <span class="pill">${terms.length} / ${data.terminology.length} terms</span>
            <button type="button" class="btn-sm" id="fds-reset">Reset filters</button>
          </div>
        </div>
        <div class="card">
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Term</th>
                  <th>Classification</th>
                  <th>Official GIA Equivalent</th>
                  <th>Description &amp; Trade Caution</th>
                </tr>
              </thead>
              <tbody>
                ${terms.map(r => `
                  <tr>
                    <td><strong>${esc(r.term)}</strong></td>
                    <td><span class="pill">${esc(r.classification)}</span></td>
                    <td>${esc(r.official_gia_equivalent || '\u2014')}</td>
                    <td>
                      <div>${esc(r.description)}</div>
                      ${r.trade_caution ? `<div class="muted" style="font-size:0.82rem;margin-top:4px;"><strong>Caution:</strong> ${esc(r.trade_caution)}</div>` : ''}
                    </td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          </div>
        </div>
      `;
    }

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Fancy Color Diamond Laboratory &middot; Lazy Dataset</span>
          <h2>Diamond Causes of Color, Types &amp; Screening</h2>
          <p>13 atomic color causes, 6 diamond types (IaA\u2013IIb), 7 origin &amp; treatment screening protocols, and 10 trade terminology records from the MineralAtlas diamond laboratory archive.</p>
        </div>
      </div>

      <div class="actions" style="margin-bottom:14px;">
        <button type="button" class="btn-sm${tab === 'causes' ? ' primary' : ''}" data-tab="causes">Causes of Color (${data.colorCauses.length})</button>
        <button type="button" class="btn-sm${tab === 'types' ? ' primary' : ''}" data-tab="types">Diamond Types (${data.diamondTypes.length})</button>
        <button type="button" class="btn-sm${tab === 'screening' ? ' primary' : ''}" data-tab="screening">Treatments &amp; Screening (${data.treatmentsScreening.length})</button>
        <button type="button" class="btn-sm${tab === 'terminology' ? ' primary' : ''}" data-tab="terminology">Trade Terminology (${data.terminology.length})</button>
        <button type="button" class="btn-sm" id="fds-goto-studies">Historic Diamonds &amp; G&amp;G Studies &rarr;</button>
      </div>

      ${bodyHtml}

      <div class="source-box" style="margin-top:16px;">
        <strong>Laboratory Scope:</strong> Screening cues are educational reference guidance; definitive natural-vs.-treated or natural-vs.-synthetic color origin determination requires cryogenic PL, FTIR, UV-Vis-NIR, and DiamondView spectroscopy at a qualified gemological laboratory.
      </div>
    `;

    container.querySelectorAll('[data-tab]').forEach(btn => {
      btn.addEventListener('click', () => {
        tab = btn.dataset.tab;
        render();
      });
    });
    container.querySelector('#fds-goto-studies')?.addEventListener('click', () => ctx.navigate('fancy-diamond-studies'));
    container.querySelector('#fds-q')?.addEventListener('input', e => {
      query = e.target.value;
      render();
      const inp = container.querySelector('#fds-q');
      if (inp) { inp.focus(); inp.setSelectionRange(query.length, query.length); }
    });
    container.querySelector('#fds-dt')?.addEventListener('change', e => { typeFilter = e.target.value; render(); });
    container.querySelector('#fds-tc')?.addEventListener('change', e => { treatCategory = e.target.value; render(); });
    container.querySelector('#fds-cls')?.addEventListener('change', e => { termClass = e.target.value; render(); });
    container.querySelector('#fds-reset')?.addEventListener('click', () => {
      query = '';
      typeFilter = 'ALL';
      treatCategory = 'ALL';
      termClass = 'ALL';
      render();
    });
    container.querySelectorAll('[data-copy-cause]').forEach(btn => {
      btn.addEventListener('click', () => {
        const item = data.colorCauses.find(x => String(x.id) === btn.dataset.copyCause);
        ctx.copyText(formatScienceCopySummary('cause', item, data), `Copied ${item?.name || 'cause'}`);
      });
    });
    container.querySelectorAll('[data-copy-type]').forEach(btn => {
      btn.addEventListener('click', () => {
        const item = data.diamondTypes.find(x => String(x.id) === btn.dataset.copyType);
        ctx.copyText(formatScienceCopySummary('type', item, data), `Copied Type ${item?.type_code || ''}`);
      });
    });
    container.querySelectorAll('[data-copy-treat]').forEach(btn => {
      btn.addEventListener('click', () => {
        const item = data.treatmentsScreening.find(x => String(x.id) === btn.dataset.copyTreat);
        ctx.copyText(formatScienceCopySummary('treatment', item, data), `Copied ${item?.process_name || 'protocol'}`);
      });
    });
  }

  load();
  return () => { alive = false; };
}

// ── 2. Historic Colored Diamonds & GIA G&G Studies ───────────────────────────

export function mountFancyDiamondStudies(container, ctx) {
  let alive = true;
  let data = null;
  let tab = 'notable';
  let query = '';
  let typeFilter = 'ALL';
  let sortBy = 'weight_desc';
  let selectedStudyId = null;

  const load = () => {
    renderLoading(
      container,
      'Historic Colored Diamonds & G&G Studies',
      '22 historic notable colored diamond profiles and 6 published GIA Gems & Gemology statistical grading studies.'
    );
    loadFancyDiamondLabData()
      .then(d => {
        if (!alive) return;
        data = d;
        selectedStudyId = d.studies?.[0]?.id ?? null;
        render();
      })
      .catch(err => {
        if (!alive) return;
        renderError(container, err, load);
      });
  };

  function render() {
    if (!data) return;
    const notables = filterNotableDiamonds(data, { query, diamondType: typeFilter, sortBy });
    const study = data.studies.find(s => s.id === selectedStudyId) || data.studies[0];
    const seriesGroups = study ? groupStudySeries(study) : [];

    let bodyHtml = '';
    if (tab === 'notable') {
      bodyHtml = `
        <div class="card" style="margin-bottom:14px;">
          <div class="grid-3">
            <div class="field">
              <label for="fdst-q">Search historic diamonds</label>
              <input id="fdst-q" type="text" value="${esc(query)}" placeholder="e.g. Hope, Pink Star, Dresden, Tiffany\u2026" />
            </div>
            <div class="field">
              <label for="fdst-dt">Diamond Type</label>
              <select id="fdst-dt">
                <option value="ALL"${typeFilter === 'ALL' ? ' selected' : ''}>All Types</option>
                ${['Ia', 'Ib', 'IIa', 'IIb'].map(t => `<option value="${t}"${typeFilter === t ? ' selected' : ''}>Type ${t}</option>`).join('')}
              </select>
            </div>
            <div class="field">
              <label for="fdst-sort">Sort order</label>
              <select id="fdst-sort">
                <option value="weight_desc"${sortBy === 'weight_desc' ? ' selected' : ''}>Weight (heaviest first)</option>
                <option value="year_desc"${sortBy === 'year_desc' ? ' selected' : ''}>Year (newest first)</option>
                <option value="name_asc"${sortBy === 'name_asc' ? ' selected' : ''}>Name (A\u2013Z)</option>
              </select>
            </div>
          </div>
          <div class="actions" style="margin-top:10px;">
            <span class="pill">${notables.length} / ${data.notableDiamonds.length} historic diamonds</span>
            <button type="button" class="btn-sm" id="fdst-reset">Reset</button>
          </div>
        </div>
        <div class="grid-2">
          ${notables.map(d => `
            <article class="card">
              <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:10px;">
                <div style="display:flex;align-items:center;gap:10px;min-width:0;">
                  <span style="width:24px;height:24px;border-radius:50%;flex:0 0 24px;border:1px solid var(--border-strong);background:${esc(d.swatch_hex || '#888')};" aria-hidden="true"></span>
                  <div style="min-width:0;">
                    <h3 style="margin:0;font-size:1.02rem;">${esc(d.name)}</h3>
                    <div class="muted" style="font-size:0.82rem;">${d.weight_ct != null ? `${d.weight_ct} ct` : '\u2014'} &middot; ${esc(d.cut_shape || '\u2014')} &middot; ${esc(d.notable_year || '\u2014')}</div>
                  </div>
                </div>
                <button type="button" class="btn-sm" data-copy-notable="${d.id}">Copy</button>
              </div>
              <div class="actions" style="margin-top:8px;">
                <span class="badge ok">${esc(d.gia_color_grade || '\u2014')}</span>
                ${d.diamond_type ? `<span class="pill">${esc(d.diamond_type)}</span>` : ''}
                ${d.clarity_grade ? `<span class="pill">${esc(d.clarity_grade)}</span>` : ''}
              </div>
              <p class="muted" style="font-size:0.84rem;margin:8px 0 4px;"><strong>Origin / Provenance:</strong> ${esc(d.origin_provenance || '\u2014')}</p>
              <p style="font-size:0.88rem;margin:4px 0 0;">${esc(d.scientific_highlights || '')}</p>
              <p class="muted" style="font-size:0.76rem;margin:8px 0 0;">Source: ${esc(formatCitation(data, d.source_id, d.locator))}</p>
            </article>
          `).join('')}
        </div>
      `;
    } else if (tab === 'studies') {
      bodyHtml = `
        <div class="card" style="margin-bottom:14px;">
          <div class="field">
            <label for="fdst-study-sel">Select Published GIA Gems &amp; Gemology Study (${data.studies.length})</label>
            <select id="fdst-study-sel">
              ${data.studies.map(s => `<option value="${s.id}"${s.id === study?.id ? ' selected' : ''}>${esc(s.title)} (${s.year || ''}) &mdash; n=${esc(s.sample_size)}</option>`).join('')}
            </select>
          </div>
          ${study ? `
            <div style="margin-top:12px;">
              <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px;flex-wrap:wrap;">
                <div>
                  <h3 style="margin:0 0 4px;">${esc(study.title)}</h3>
                  <div class="muted" style="font-size:0.85rem;">${esc(study.authors)} (${esc(study.year)}) &middot; Sample: <strong>${esc(study.sample_size)}</strong> &middot; Focus: ${esc(study.hue_focus)}</div>
                </div>
                <button type="button" class="btn-sm" id="fdst-copy-study">Copy study summary</button>
              </div>
              <p style="margin:10px 0 6px;font-size:0.9rem;">${esc(study.summary)}</p>
              <p class="muted" style="font-size:0.78rem;margin:0;">Source: ${esc(formatCitation(data, study.source_id, study.locator))}</p>
            </div>
          ` : ''}
        </div>
        ${seriesGroups.map(g => {
          const maxVal = Math.max(...g.rows.map(r => Number(r.percent_value ?? r.count_value ?? 0)), 1);
          return `
            <div class="card" style="margin-bottom:14px;">
              <h3 style="margin:0 0 8px;">${esc(g.name)} <span class="muted" style="font-weight:400;font-size:0.84rem;">(${esc(g.metricUnit || 'series')})</span></h3>
              <div class="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Category / Bin</th>
                      <th>Count</th>
                      <th>Percent</th>
                      <th>Visual Share</th>
                      <th>Sub-Breakdown / Notes</th>
                    </tr>
                  </thead>
                  <tbody>
                    ${g.rows.map(r => {
                      const val = Number(r.percent_value ?? r.count_value ?? 0);
                      const pctWidth = Math.max(2, Math.min(100, Math.round((val / maxVal) * 100)));
                      const subs = [];
                      if (r.sub_label_a && r.sub_value_a != null) subs.push(`${r.sub_label_a}: ${r.sub_value_a}`);
                      if (r.sub_label_b && r.sub_value_b != null) subs.push(`${r.sub_label_b}: ${r.sub_value_b}`);
                      if (r.notes) subs.push(r.notes);
                      return `
                        <tr>
                          <td><strong>${esc(r.label)}</strong></td>
                          <td>${r.count_value != null ? esc(r.count_value) : '\u2014'}</td>
                          <td>${r.percent_value != null ? `${r.percent_value}%` : '\u2014'}</td>
                          <td style="min-width:110px;">
                            <div style="height:8px;border-radius:999px;background:var(--surface-2);overflow:hidden;">
                              <div style="height:100%;width:${pctWidth}%;background:var(--accent);"></div>
                            </div>
                          </td>
                          <td class="muted" style="font-size:0.83rem;">${esc(subs.join(' \u00b7 ') || '\u2014')}</td>
                        </tr>
                      `;
                    }).join('')}
                  </tbody>
                </table>
              </div>
            </div>
          `;
        }).join('')}
      `;
    } else {
      bodyHtml = `
        <div class="card">
          <h3 style="margin:0 0 8px;">Published GIA Grade Distribution by Diamond Type</h3>
          <p class="muted" style="margin:0 0 12px;font-size:0.86rem;">Published Type I vs. Type II distribution across GIA fancy color grades.</p>
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>GIA Grade</th>
                  <th>Total</th>
                  <th>Type I</th>
                  <th>Type II</th>
                  <th>Reference</th>
                </tr>
              </thead>
              <tbody>
                ${data.studyGrade.map(g => `
                  <tr>
                    <td><strong>${esc(g.grade)}</strong></td>
                    <td>${esc(g.total)}</td>
                    <td>${esc(g.type_i)}</td>
                    <td>${esc(g.type_ii)}</td>
                    <td class="muted" style="font-size:0.82rem;">${esc(formatCitation(data, g.source_id, g.locator))}</td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          </div>
        </div>
      `;
    }

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Fancy Color Diamond Laboratory &middot; Lazy Dataset</span>
          <h2>Historic Colored Diamonds &amp; G&amp;G Studies</h2>
          <p>22 documented historic colored diamonds alongside 6 published GIA Gems &amp; Gemology statistical studies (74 data series + grade distributions).</p>
        </div>
      </div>

      <div class="actions" style="margin-bottom:14px;">
        <button type="button" class="btn-sm${tab === 'notable' ? ' primary' : ''}" data-tab="notable">Historic Diamonds (${data.notableDiamonds.length})</button>
        <button type="button" class="btn-sm${tab === 'studies' ? ' primary' : ''}" data-tab="studies">GIA G&amp;G Studies (${data.studies.length})</button>
        <button type="button" class="btn-sm${tab === 'grades' ? ' primary' : ''}" data-tab="grades">Type I vs. II Grades (${data.studyGrade.length})</button>
        <button type="button" class="btn-sm" id="fdst-goto-science">Causes of Color &amp; Screening &rarr;</button>
      </div>

      ${bodyHtml}
    `;

    container.querySelectorAll('[data-tab]').forEach(btn => {
      btn.addEventListener('click', () => { tab = btn.dataset.tab; render(); });
    });
    container.querySelector('#fdst-goto-science')?.addEventListener('click', () => ctx.navigate('fancy-diamond-science'));
    container.querySelector('#fdst-q')?.addEventListener('input', e => {
      query = e.target.value;
      render();
      const inp = container.querySelector('#fdst-q');
      if (inp) { inp.focus(); inp.setSelectionRange(query.length, query.length); }
    });
    container.querySelector('#fdst-dt')?.addEventListener('change', e => { typeFilter = e.target.value; render(); });
    container.querySelector('#fdst-sort')?.addEventListener('change', e => { sortBy = e.target.value; render(); });
    container.querySelector('#fdst-reset')?.addEventListener('click', () => {
      query = ''; typeFilter = 'ALL'; sortBy = 'weight_desc'; render();
    });
    container.querySelector('#fdst-study-sel')?.addEventListener('change', e => {
      selectedStudyId = Number(e.target.value);
      render();
    });
    container.querySelector('#fdst-copy-study')?.addEventListener('click', () => {
      ctx.copyText(formatScienceCopySummary('study', study, data), 'Copied study summary');
    });
    container.querySelectorAll('[data-copy-notable]').forEach(btn => {
      btn.addEventListener('click', () => {
        const item = data.notableDiamonds.find(x => String(x.id) === btn.dataset.copyNotable);
        ctx.copyText(formatScienceCopySummary('notable', item, data), `Copied ${item?.name || 'diamond'}`);
      });
    });
  }

  load();
  return () => { alive = false; };
}
