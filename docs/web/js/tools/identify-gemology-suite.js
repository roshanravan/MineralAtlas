/**
 * MineralAtlas Web — Gemstone Identification (Gemology Mode) & Quick Identification UI
 *
 * Exports:
 * - mountIdentifyGemology(container, ctx) -> #identify-gemology (identify.gemology)
 * - mountIdentifyQuick(container, ctx)    -> #identify-quick    (identify.quick)
 *
 * Lazy-loads docs/web/data/identify_gemology_index.json (606 text/property-only materials, ZERO photos).
 */

import {
  DIAGNOSTIC_BY_KEY,
  IDENTIFY_SECTIONS,
  GEM_PRESETS,
  loadIdentifyGemologyData,
  buildObservations,
  identifyMaterials,
  suggestedChecks,
  formatIdentifyCopySummary,
} from '../engines/identify-gemology-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

const DEFAULT_FALLBACK_TERMS = {
  Color: ['black', 'blue', 'brown', 'colorless', 'gray', 'green', 'orange', 'pink', 'purple', 'red', 'violet', 'white', 'yellow'],
  Transparency: ['transparent', 'translucent', 'opaque'],
  Luster: ['adamantine', 'subadamantine', 'vitreous', 'resinous', 'greasy', 'waxy', 'pearly', 'silky', 'metallic', 'submetallic', 'dull', 'earthy'],
  Pleochroism: ['none', 'weak', 'moderate', 'distinct', 'strong'],
  Refraction: ['single refraction', 'double refraction', 'aggregate'],
  OpticalCharacter: ['isotropic', 'uniaxial', 'biaxial'],
  OpticSign: ['positive', 'negative'],
  Cleavage: ['perfect', 'good', 'distinct', 'fair', 'poor', 'indistinct'],
  Tenacity: ['brittle', 'sectile', 'malleable', 'ductile', 'flexible', 'elastic'],
  Doubling: ['doubling visible'],
};

function mountIdentifyShared(container, ctx, { mode = 'gemology' } = {}) {
  let alive = true;
  let data = null;
  let rawObs = {};
  let strict = true;
  let bandFilter = 'ALL';
  let absorptionQuery = '';
  let expandedId = null;
  let openSections = new Set(mode === 'quick' ? ['Common observations'] : ['1. Visual observations', '2. Optical properties', '3. Physical properties']);
  const isQuick = mode === 'quick';

  const load = () => {
    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Identification &middot; Text/Property-Only Lazy Index</span>
          <h2>${isQuick ? 'Quick Identification' : 'Gemstone Identification (Gemology Mode)'}</h2>
          <p>${isQuick
            ? 'Streamlined visual & physical identification across 606 gemological species, varieties, synthetics & simulants (text-only, zero photos).'
            : 'Visual-first 7-section diagnostic engine matching color, RI, birefringence, SG, hardness, spectroscopy, UV fluorescence & inclusions (text-only, zero photos).'}</p>
        </div>
      </div>
      <div class="card"><p class="muted" style="margin:0;">Loading lazy text-only identification dataset (<code>identify_gemology_index.json</code>) on demand\u2026</p></div>
    `;
    loadIdentifyGemologyData()
      .then(d => { if (!alive) return; data = d; render(); })
      .catch(err => {
        if (!alive) return;
        container.innerHTML = `
          <div class="notice-banner err"><div><strong>Could not load identification index.</strong> ${esc(err?.message || err)}</div></div>
          <div class="actions" style="margin-top:12px;"><button type="button" class="btn-sm primary" id="id-retry">Retry</button></div>
        `;
        container.querySelector('#id-retry')?.addEventListener('click', load);
      });
  };

  function getVocab(propKey) {
    const list = data?.vocab?.[propKey];
    if (list && list.length) return list;
    return DEFAULT_FALLBACK_TERMS[propKey] || [];
  }

  function renderFieldControl(propKey) {
    const meta = DIAGNOSTIC_BY_KEY[propKey];
    if (!meta) return '';
    if (meta.kind === 'reading') {
      const cur = rawObs[propKey] || { low: '', high: '', tol: String(meta.defaultTolerance) };
      return `
        <div class="card" style="padding:12px;background:var(--surface-2);">
          <div style="font-weight:600;font-size:0.88rem;margin-bottom:8px;">${esc(meta.label)} <span class="muted" style="font-weight:400;">(weight ${meta.weight})</span></div>
          <div class="grid-3">
            <div class="field">
              <label for="id-low-${propKey}">Reading / Min</label>
              <input id="id-low-${propKey}" data-read="${propKey}" data-part="low" type="text" inputmode="decimal" value="${esc(cur.low || '')}" placeholder="${meta.limits[0]}\u2013${meta.limits[1]}" />
            </div>
            <div class="field">
              <label for="id-high-${propKey}">Max (optional)</label>
              <input id="id-high-${propKey}" data-read="${propKey}" data-part="high" type="text" inputmode="decimal" value="${esc(cur.high || '')}" placeholder="Optional" />
            </div>
            <div class="field">
              <label for="id-tol-${propKey}">Tolerance (&plusmn;)</label>
              <input id="id-tol-${propKey}" data-read="${propKey}" data-part="tol" type="text" inputmode="decimal" value="${esc(cur.tol ?? String(meta.defaultTolerance))}" />
            </div>
          </div>
        </div>
      `;
    }

    const selected = new Set(rawObs[propKey]?.values || []);
    let terms = getVocab(propKey);
    const isAbs = propKey === 'Absorption';
    if (isAbs) {
      const q = absorptionQuery.trim().toLowerCase();
      terms = q ? terms.filter(t => t.toLowerCase().includes(q)).slice(0, 36) : ['415 nm', '450 nm', '478 nm', '504 nm', '530 nm', '580 nm', '653 nm', '683 nm', '692 nm', '694 nm', '430 nm', '460 nm', '498 nm', '520 nm', '590 nm', '637 nm', '650 nm', '685 nm'];
    }
    return `
      <div class="card" style="padding:12px;background:var(--surface-2);">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:8px;">
          <div style="font-weight:600;font-size:0.88rem;">${esc(meta.label)} <span class="muted" style="font-weight:400;">(weight ${meta.weight})</span></div>
          ${selected.size ? `<span class="badge ok">${selected.size} selected</span>` : ''}
        </div>
        ${isAbs ? `
          <div class="field" style="margin-bottom:8px;">
            <input id="id-abs-q" type="text" value="${esc(absorptionQuery)}" placeholder="Filter 163 absorption wavelengths (e.g. 694, 450, 415)\u2026" />
          </div>
        ` : ''}
        <div class="actions" style="gap:6px;">
          ${terms.map(t => `<button type="button" class="btn-sm${selected.has(t) ? ' primary' : ''}" data-term-prop="${propKey}" data-term-val="${esc(t)}">${esc(t)}</button>`).join('')}
        </div>
      </div>
    `;
  }

  function render() {
    if (!data) return;
    const { observations, errors } = buildObservations(rawObs);
    const obsCount = Object.keys(observations).length;
    const results = errors.length ? [] : identifyMaterials(data, observations, { strict, mode });
    const checks = suggestedChecks(results, Object.keys(observations));
    const bands = {
      'Strong agreement': results.filter(r => r.band === 'Strong agreement'),
      'Partial agreement': results.filter(r => r.band === 'Partial agreement'),
      'Conflicting evidence': results.filter(r => r.band === 'Conflicting evidence'),
      'Insufficient evidence': results.filter(r => r.band === 'Insufficient evidence'),
    };
    const shown = bandFilter === 'ALL' ? results : (bands[bandFilter] || []);
    const sections = IDENTIFY_SECTIONS[mode];

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Identification &middot; ${data.counts.total} Gemological Profiles (Text-Only)</span>
          <h2>${isQuick ? 'Quick Identification' : 'Gemstone Identification (Gemology Mode)'}</h2>
          <p>${isQuick
            ? `Streamlined 6-observation identification across ${data.counts.total} gemological species, varieties, synthetics &amp; simulants (${data.counts.gemReferenced} GIA gem-referenced, zero photos).`
            : `Visual-first 7-section gemological diagnostic engine across ${data.counts.total} species, varieties, synthetics &amp; simulants (${data.counts.gemReferenced} GIA gem-referenced, zero photos).`}</p>
        </div>
      </div>

      <div class="card" style="margin-bottom:14px;">
        <div style="margin-bottom:10px;">
          <span class="muted" style="font-size:0.8rem;display:block;margin-bottom:6px;">Quick Diagnostic Presets:</span>
          <div class="actions">
            ${GEM_PRESETS.map((p, i) => `<button type="button" class="btn-sm" data-preset="${i}">${esc(p.label)}</button>`).join('')}
          </div>
        </div>
        <div class="actions" style="justify-content:space-between;">
          <div class="actions">
            <button type="button" class="btn-sm${strict ? ' primary' : ''}" id="id-strict">${strict ? 'Strict mode (0 conflicts)' : 'Flexible mode (allow conflicts)'}</button>
            <button type="button" class="btn-sm primary" id="id-copy"${obsCount === 0 ? ' disabled' : ''}>Copy diagnosis</button>
            <button type="button" class="btn-sm" id="id-reset">Reset observations</button>
          </div>
          <div class="actions">
            <button type="button" class="btn-sm" id="id-switch-mode">${isQuick ? 'Open 7-Section Gemology Mode \u2192' : 'Switch to Quick Identification \u2192'}</button>
            <button type="button" class="btn-sm" id="id-goto-ri">RI Lookup &rarr;</button>
          </div>
        </div>
      </div>

      ${errors.length ? `<div class="notice-banner err" style="margin-bottom:14px;"><div>${errors.map(esc).join(' ')}</div></div>` : ''}

      <div style="display:flex;flex-direction:column;gap:12px;margin-bottom:16px;">
        ${sections.map(sec => {
          const isOpen = isQuick || openSections.has(sec.title);
          const activeInSec = sec.keys.filter(k => Boolean(observations[k])).length;
          return `
            <section class="card" style="padding:0;overflow:hidden;">
              <button type="button" data-sec-toggle="${esc(sec.title)}" style="width:100%;text-align:left;background:transparent;border:0;padding:12px 16px;color:inherit;display:flex;justify-content:space-between;align-items:center;gap:10px;cursor:pointer;">
                <span style="font-weight:700;font-size:0.95rem;">${esc(sec.title)} ${activeInSec ? `<span class="badge ok" style="margin-left:6px;">${activeInSec} active</span>` : ''}</span>
                <span style="color:var(--accent);font-weight:700;">${isOpen ? '\u2212' : '+'}</span>
              </button>
              ${isOpen ? `
                <div style="padding:0 16px 16px;display:flex;flex-direction:column;gap:10px;">
                  ${sec.keys.map(renderFieldControl).join('')}
                </div>
              ` : ''}
            </section>
          `;
        }).join('')}
      </div>

      <div class="result-grid" style="margin-bottom:14px;">
        <div class="metric"><span class="metric-label">Active Observations</span><span class="metric-value">${obsCount}</span></div>
        <div class="metric"><span class="metric-label">Strong / Good</span><span class="metric-value">${bands['Strong agreement'].length}</span></div>
        <div class="metric"><span class="metric-label">Partial</span><span class="metric-value">${bands['Partial agreement'].length}</span></div>
        <div class="metric"><span class="metric-label">Total Candidates</span><span class="metric-value">${results.length}</span></div>
      </div>

      ${checks.length ? `
        <div class="notice-banner ok" style="margin-bottom:14px;">
          <div>
            <strong>Suggested Next Discriminating Tests (Top 2 Candidates):</strong>
            <ul style="margin:6px 0 0;padding-left:18px;">
              ${checks.map(c => `<li><strong>${esc(c.label)}:</strong> ${esc(c.first)} <em>vs.</em> ${esc(c.second)}</li>`).join('')}
            </ul>
          </div>
        </div>
      ` : ''}

      <div class="actions" style="margin-bottom:10px;">
        <button type="button" class="btn-sm${bandFilter === 'ALL' ? ' primary' : ''}" data-band="ALL">All (${results.length})</button>
        ${Object.entries(bands).map(([b, arr]) => `<button type="button" class="btn-sm${bandFilter === b ? ' primary' : ''}" data-band="${esc(b)}">${esc(b)} (${arr.length})</button>`).join('')}
      </div>

      ${obsCount === 0 ? `
        <div class="card"><p class="muted" style="margin:0;">Select observations above or tap a preset (e.g., Ruby, Red Spinel, Emerald, Tanzanite) to rank matching gemological candidates.</p></div>
      ` : shown.length === 0 ? `
        <div class="card"><p class="muted" style="margin:0;">No candidates match under current settings. Try widening measurement tolerances or switching to Flexible mode.</p></div>
      ` : `
        <div class="card" style="padding:0;overflow:hidden;">
          ${shown.slice(0, 60).map(r => {
            const open = expandedId === r.record.id;
            const badgeCls = r.band === 'Strong agreement' ? 'ok' : (r.band === 'Conflicting evidence' ? 'warn' : '');
            return `
              <div style="border-bottom:1px solid var(--border);">
                <button type="button" data-cand-toggle="${r.record.id}" style="width:100%;text-align:left;background:transparent;border:0;padding:12px 16px;color:inherit;display:flex;justify-content:space-between;align-items:center;gap:10px;cursor:pointer;">
                  <div style="min-width:0;">
                    <div style="font-weight:700;font-size:0.98rem;">
                      ${esc(r.record.name)}
                      ${r.record.species ? `<span class="muted" style="font-weight:400;font-size:0.84rem;"> (${esc(r.record.species)})</span>` : ''}
                      <span class="badge ${badgeCls}" style="margin-left:6px;">${esc(r.agreement)}</span>
                      ${r.record.gemReference ? '<span class="pill" style="margin-left:4px;">GIA Ref</span>' : ''}
                    </div>
                    <div class="muted" style="font-size:0.81rem;margin-top:3px;">
                      Score ${r.score} &middot; ${r.matches} exact, ${r.partial} partial, ${r.conflicts} conflicts &middot; ${r.comparable}/${r.evidence.length} comparable
                      ${r.record.formula ? ` &middot; ${esc(r.record.formula)}` : ''}
                    </div>
                  </div>
                  <span style="color:var(--accent);font-weight:700;font-size:1.1rem;flex:0 0 auto;">${open ? '\u2212' : '+'}</span>
                </button>
                ${open ? `
                  <div style="padding:6px 16px 16px;background:var(--surface-2);">
                    <div class="table-wrap">
                      <table>
                        <thead><tr><th>Property</th><th>Observed</th><th>Status</th><th>Recorded Value &amp; Citation</th></tr></thead>
                        <tbody>
                          ${r.evidence.map(ev => `
                            <tr>
                              <td><strong>${esc(ev.label)}</strong></td>
                              <td><code>${esc(ev.observation.display)}</code></td>
                              <td><span class="badge ${ev.status === 'Exact' ? 'ok' : (ev.status === 'Conflict' ? 'warn' : '')}">${esc(ev.status)}</span></td>
                              <td>
                                <div>${esc(ev.recorded?.display || 'Unavailable')}</div>
                                ${ev.recorded?.source ? `<div class="muted" style="font-size:0.78rem;">${esc(ev.recorded.source)}</div>` : ''}
                              </td>
                            </tr>
                          `).join('')}
                        </tbody>
                      </table>
                    </div>
                  </div>
                ` : ''}
              </div>
            `;
          }).join('')}
        </div>
      `}

      <div class="source-box" style="margin-top:14px;">
        <strong>Identification Disclaimer:</strong> Text-only gemological matching engine ported from MineralAtlas Android (zero specimen photography). Confirm natural vs. synthetic origin and treatments with standard laboratory instrumentation (microscopy, spectroscopy, FTIR, PL).
      </div>
    `;

    container.querySelectorAll('[data-preset]').forEach(btn => {
      btn.addEventListener('click', () => {
        const p = GEM_PRESETS[Number(btn.dataset.preset)];
        if (!p) return;
        rawObs = JSON.parse(JSON.stringify(p.obs));
        bandFilter = 'ALL';
        expandedId = null;
        render();
      });
    });

    container.querySelector('#id-strict')?.addEventListener('click', () => { strict = !strict; render(); });
    container.querySelector('#id-reset')?.addEventListener('click', () => {
      rawObs = {};
      absorptionQuery = '';
      bandFilter = 'ALL';
      expandedId = null;
      render();
    });
    container.querySelector('#id-copy')?.addEventListener('click', () => {
      ctx.copyText(formatIdentifyCopySummary(mode, observations, results, checks), 'Copied identification report');
    });
    container.querySelector('#id-switch-mode')?.addEventListener('click', () => {
      ctx.navigate(isQuick ? 'identify-gemology' : 'identify-quick');
    });
    container.querySelector('#id-goto-ri')?.addEventListener('click', () => ctx.navigate('ri-lookup'));

    container.querySelectorAll('[data-sec-toggle]').forEach(btn => {
      btn.addEventListener('click', () => {
        if (isQuick) return;
        const t = btn.dataset.secToggle;
        if (openSections.has(t)) openSections.delete(t);
        else openSections.add(t);
        render();
      });
    });

    container.querySelectorAll('[data-term-prop]').forEach(btn => {
      btn.addEventListener('click', () => {
        const prop = btn.dataset.termProp;
        const val = btn.dataset.termVal;
        const cur = new Set(rawObs[prop]?.values || []);
        if (cur.has(val)) cur.delete(val);
        else cur.add(val);
        if (cur.size) rawObs[prop] = { kind: 'terms', values: [...cur] };
        else delete rawObs[prop];
        render();
      });
    });

    container.querySelectorAll('[data-read]').forEach(inp => {
      inp.addEventListener('input', e => {
        const prop = inp.dataset.read;
        const part = inp.dataset.part;
        const meta = DIAGNOSTIC_BY_KEY[prop];
        if (!rawObs[prop]) rawObs[prop] = { kind: 'reading', low: '', high: '', tol: String(meta.defaultTolerance) };
        rawObs[prop][part] = e.target.value;
        if (!rawObs[prop].low && !rawObs[prop].high) delete rawObs[prop];
        const id = inp.id;
        const valLen = e.target.value.length;
        render();
        const nextInp = container.querySelector(`#${id}`);
        if (nextInp) { nextInp.focus(); nextInp.setSelectionRange(valLen, valLen); }
      });
    });

    container.querySelector('#id-abs-q')?.addEventListener('input', e => {
      absorptionQuery = e.target.value;
      render();
      const el = container.querySelector('#id-abs-q');
      if (el) { el.focus(); el.setSelectionRange(absorptionQuery.length, absorptionQuery.length); }
    });

    container.querySelectorAll('[data-band]').forEach(btn => {
      btn.addEventListener('click', () => { bandFilter = btn.dataset.band; render(); });
    });

    container.querySelectorAll('[data-cand-toggle]').forEach(btn => {
      btn.addEventListener('click', () => {
        const id = Number(btn.dataset.candToggle);
        expandedId = expandedId === id ? null : id;
        render();
      });
    });
  }

  load();
  return () => { alive = false; };
}

export function mountIdentifyGemology(container, ctx) {
  return mountIdentifyShared(container, ctx, { mode: 'gemology' });
}

export function mountIdentifyQuick(container, ctx) {
  return mountIdentifyShared(container, ctx, { mode: 'quick' });
}
