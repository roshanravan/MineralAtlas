/**
 * MineralAtlas Web — Reference Pack Suite (3 Full-Parity Tools)
 * - Periodic Table of Elements (118 IUPAC Elements · Interactive 18-Column Grid + f-block)
 * - Crystal Systems (7 Systems + Interactive 3D-Projected Unit Cell SVG Diagram)
 * - Research & Publications (15 Open-Access Gemology & Trade Publications by Farshid Roshanravan)
 */

import {
  PERIODIC_ELEMENTS,
  ELEMENT_CATEGORIES,
  filterPeriodicElements,
  formatElementSummary,
  CRYSTAL_SYSTEMS,
  buildUnitCellEdges,
  RESEARCH_PUBLICATIONS,
  RESEARCH_CREATOR,
  RESEARCH_GITHUB_URL,
  RESEARCH_CATEGORIES,
  filterPublications,
  formatPublicationCitation,
} from '../engines/reference-pack-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

// ── 1. Periodic Table of Elements (118 IUPAC Elements) ──────────────────────
export function mountPeriodicTable(container, ctx) {
  let query = '';
  let category = 'All';
  let selectedZ = 13; // Aluminum (Al2O3 Corundum)

  function render() {
    const filtered = filterPeriodicElements({ query, category });
    const matchSet = new Set(filtered.map(e => e.number));
    const sel = PERIODIC_ELEMENTS.find(e => e.number === selectedZ) || PERIODIC_ELEMENTS[0];

    const byCell = new Map();
    for (const el of PERIODIC_ELEMENTS) {
      byCell.set(`${el.row}-${el.col}`, el);
    }

    const renderGridRows = rows => rows.map(r => {
      const cells = [];
      for (let c = 1; c <= 18; c++) {
        const el = byCell.get(`${r}-${c}`);
        if (!el) {
          cells.push('<div style="min-height:46px"></div>');
        } else {
          const active = el.number === sel.number;
          const dimmed = !matchSet.has(el.number);
          cells.push(`
            <button type="button" data-z="${el.number}" title="${el.number} ${esc(el.name)} (${esc(el.category)})"
              style="min-height:46px;padding:3px 2px;border-radius:.4rem;border:${active ? '2px solid var(--accent)' : '1px solid var(--line)'};background:${active ? 'var(--accent-soft)' : 'var(--bg)'};color:var(--text);cursor:pointer;display:flex;flex-direction:column;align-items:center;justify-content:center;opacity:${dimmed ? '0.24' : '1'};font:inherit">
              <span style="font-size:.62rem;color:var(--muted);line-height:1">${el.number}</span>
              <strong style="font-size:.82rem;line-height:1.15">${esc(el.symbol)}</strong>
            </button>
          `);
        }
      }
      return cells.join('');
    }).join('');

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">IUPAC Atomic Reference · 118 Elements</p>
          <h1>Periodic Table of Elements</h1>
          <p class="muted">Inspect standard atomic weights, electron configurations, oxidation states, and chemical categories across all 118 IUPAC elements.</p>
        </div>
        <div class="actions">
          <a class="btn-sm" href="#molar-mass">Open Molar Mass Calculator →</a>
          <button type="button" class="btn-sm primary" id="pt-copy">Copy Element</button>
          <button type="button" class="btn-sm" id="pt-reset">Reset</button>
        </div>
      </div>

      <section class="card" style="margin-bottom:1rem">
        <div class="grid-2">
          <div class="field">
            <label for="pt-q">Search element (name, symbol, or atomic number)</label>
            <input type="search" id="pt-q" value="${esc(query)}" placeholder="e.g., Cr, Chromium, 24, Be…">
          </div>
          <div class="field">
            <label for="pt-cat">Chemical Category (${filtered.length} / 118 matching)</label>
            <select id="pt-cat">${ELEMENT_CATEGORIES.map(c => `<option value="${esc(c)}" ${c === category ? 'selected' : ''}>${esc(c)}</option>`).join('')}</select>
          </div>
        </div>
      </section>

      <section class="card" style="margin-bottom:1rem">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:.5rem;margin-bottom:.65rem">
          <div>
            <h2 style="margin:0">${sel.number} · ${esc(sel.name)} (${esc(sel.symbol)})</h2>
            <p class="muted" style="margin:.15rem 0 0">${esc(sel.category)} · Period ${sel.period} · ${sel.group !== null ? `Group ${sel.group}` : 'f-block'}</p>
          </div>
          <span class="pill">Z = ${sel.number}</span>
        </div>
        <div class="result-grid">
          <div class="metric"><span class="metric-label">Standard Atomic Weight</span><strong class="metric-value">${sel.standardWeight !== null ? `${esc(sel.weightText)} g/mol` : 'Unavailable'}</strong></div>
          <div class="metric"><span class="metric-label">Electron Configuration</span><strong class="metric-value mono" style="font-size:.95rem">${esc(sel.configuration || 'Unavailable')}</strong></div>
          <div class="metric"><span class="metric-label">Oxidation States</span><strong class="metric-value">${sel.number < 104 && sel.oxidation && sel.oxidation !== '—' ? esc(sel.oxidation) : 'Unavailable'}</strong></div>
        </div>
      </section>

      <section class="card">
        <p class="sidebar-label" style="margin-top:0">Interactive 18-Column Periodic Table (scroll horizontally on compact screens)</p>
        <div style="overflow-x:auto;padding-bottom:.35rem">
          <div style="display:grid;grid-template-columns:repeat(18,minmax(44px,1fr));gap:4px;min-width:860px">
            ${renderGridRows([1, 2, 3, 4, 5, 6, 7])}
          </div>
          <p class="sidebar-label" style="margin:.75rem 0 .35rem">Lanthanides (57–71) &amp; Actinides (89–103)</p>
          <div style="display:grid;grid-template-columns:repeat(18,minmax(44px,1fr));gap:4px;min-width:860px">
            ${renderGridRows([8, 9])}
          </div>
        </div>
      </section>
    `;

    const qEl = container.querySelector('#pt-q');
    qEl?.addEventListener('input', e => {
      query = e.target.value;
      const pos = e.target.selectionStart;
      render();
      const next = container.querySelector('#pt-q');
      if (next) { next.focus(); next.setSelectionRange(pos, pos); }
    });
    container.querySelector('#pt-cat')?.addEventListener('change', e => { category = e.target.value; render(); });
    container.querySelectorAll('[data-z]').forEach(b => b.addEventListener('click', () => {
      selectedZ = Number(b.getAttribute('data-z'));
      render();
    }));
    container.querySelector('#pt-copy')?.addEventListener('click', () => {
      ctx.copyText(formatElementSummary(sel), `${sel.name} (${sel.symbol}) copied`);
    });
    container.querySelector('#pt-reset')?.addEventListener('click', () => {
      query = '';
      category = 'All';
      selectedZ = 13;
      render();
    });
  }

  render();
  return () => {};
}

// ── 2. Crystal Systems (7 Systems + Live 3D-Projected Unit Cell SVG) ────────
export function mountCrystalSystems(container, ctx) {
  let selectedId = 'Cubic';

  function renderUnitCellSvg(systemId) {
    const { origin, axes, edges } = buildUnitCellEdges(systemId, 340, 210);
    const axisColors = { a: 'var(--accent)', b: '#26A69A', c: 'var(--text)' };
    const lines = edges.map(e => {
      const stroke = e.isPrincipalAxis ? axisColors[e.axisRole] : 'var(--muted)';
      const width = e.isPrincipalAxis ? 3.2 : 1.5;
      const opacity = e.isPrincipalAxis ? 1 : 0.55;
      return `<line x1="${e.x1.toFixed(1)}" y1="${e.y1.toFixed(1)}" x2="${e.x2.toFixed(1)}" y2="${e.y2.toFixed(1)}" stroke="${stroke}" stroke-width="${width}" stroke-linecap="round" opacity="${opacity}"/>`;
    }).join('');

    const labels = axes.map(ax => {
      const lx = origin.x + ax.x * 1.12;
      const ly = origin.y + ax.y * 1.12;
      return `<text x="${lx.toFixed(1)}" y="${ly.toFixed(1)}" font-size="13" font-weight="800" fill="${axisColors[ax.role]}">${ax.role}</text>`;
    }).join('');

    return `
      <svg viewBox="0 0 340 210" style="width:min(100%,340px);height:auto;display:block;margin:auto;background:var(--bg);border:1px solid var(--line);border-radius:.75rem" role="img" aria-label="${esc(systemId)} crystal unit cell diagram">
        ${lines}
        <circle cx="${origin.x.toFixed(1)}" cy="${origin.y.toFixed(1)}" r="4" fill="var(--accent)"/>
        ${labels}
      </svg>
    `;
  }

  function render() {
    const sys = CRYSTAL_SYSTEMS.find(s => s.id === selectedId) || CRYSTAL_SYSTEMS[0];

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Crystallography Reference · 7 Point-Symmetry Crystal Systems</p>
          <h1>Crystal Systems</h1>
          <p class="muted">Compare all seven crystal systems, axial lengths, interaxial angles, principal symmetry elements, optical character, and representative gemstone/mineral examples.</p>
        </div>
        <div class="actions">
          <button type="button" class="btn-sm primary" id="cs-copy">Copy System Spec</button>
          <button type="button" class="btn-sm" id="cs-reset">Reset</button>
        </div>
      </div>

      <section class="card" style="margin-bottom:1rem">
        <div class="actions">
          ${CRYSTAL_SYSTEMS.map(s => `<button type="button" class="btn-sm ${s.id === sys.id ? 'primary' : ''}" data-csys="${s.id}">${esc(s.label)}</button>`).join('')}
        </div>
      </section>

      <div class="grid-2" style="margin-bottom:1rem">
        <section class="card">
          <h2>${esc(sys.label)} Unit Cell</h2>
          ${renderUnitCellSvg(sys.id)}
          <p class="muted" style="font-size:.82rem;text-align:center;margin:.55rem 0 0">Principal axes from origin: <strong>a</strong> (accent emerald), <strong>b</strong> (teal), <strong>c</strong> (text color).</p>
        </section>

        <section class="card">
          <h2>Axial &amp; Symmetry Properties</h2>
          <div class="result-grid" style="margin-bottom:.85rem">
            <div class="metric"><span class="metric-label">Axial Lengths</span><strong class="metric-value">${esc(sys.edges)}</strong></div>
            <div class="metric"><span class="metric-label">Interaxial Angles</span><strong class="metric-value">${esc(sys.angles)}</strong></div>
          </div>
          <div class="source-box" style="margin-top:0">
            <div><strong>Essential Symmetry:</strong> ${esc(sys.symmetry)}</div>
            <div style="margin-top:.35rem"><strong>Optical Character:</strong> ${esc(sys.opticClass)}</div>
            <div style="margin-top:.35rem"><strong>Representative Specimens:</strong> ${esc(sys.specimens.join(', '))}</div>
          </div>
          <p class="muted" style="font-size:.84rem;margin-top:.75rem">Crystal systems classify point symmetry; the hexagonal crystal family includes both trigonal and hexagonal systems. Amorphous materials (opal, natural/manufactured glass, amber) lack long-range crystalline order and have no crystal system.</p>
        </section>
      </div>

      <section class="card">
        <h2>All 7 Crystal Systems Summary</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>System</th><th>Edges</th><th>Angles</th><th>Optic Class</th><th>Examples</th></tr></thead>
            <tbody>
              ${CRYSTAL_SYSTEMS.map(s => `
                <tr style="${s.id === sys.id ? 'background:var(--accent-soft)' : ''}">
                  <td><strong>${esc(s.label)}</strong></td>
                  <td class="mono">${esc(s.edges)}</td>
                  <td class="mono">${esc(s.angles)}</td>
                  <td>${esc(s.opticClass)}</td>
                  <td>${esc(s.specimens.join(', '))}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </section>
    `;

    container.querySelectorAll('[data-csys]').forEach(b => b.addEventListener('click', () => {
      selectedId = b.getAttribute('data-csys');
      render();
    }));
    container.querySelector('#cs-copy')?.addEventListener('click', () => {
      const txt = `${sys.label} Crystal System | Edges: ${sys.edges} | Angles: ${sys.angles} | Symmetry: ${sys.symmetry} | Optic: ${sys.opticClass} | Examples: ${sys.specimens.join(', ')}`;
      ctx.copyText(txt, `${sys.label} spec copied`);
    });
    container.querySelector('#cs-reset')?.addEventListener('click', () => {
      selectedId = 'Cubic';
      render();
    });
  }

  render();
  return () => {};
}

// ── 3. Research & Publications (15 Open-Access Publications) ────────────────
export function mountResearchPublications(container, ctx) {
  let query = '';
  let category = 'All';

  function render() {
    const items = filterPublications({ query, category });

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Open-Access Research Library · ${esc(RESEARCH_CREATOR)}</p>
          <h1>Research &amp; Publications (${RESEARCH_PUBLICATIONS.length})</h1>
          <p class="muted">Verified open-access gemology, jewelry history, trade color terminology, lab-grown diamond, and dealer strategy publications on GitHub.</p>
        </div>
        <div class="actions">
          <a class="btn-sm primary" href="${esc(RESEARCH_GITHUB_URL)}" target="_blank" rel="noopener noreferrer">Author on GitHub ↗</a>
          <button type="button" class="btn-sm" id="rp-reset">Reset</button>
        </div>
      </div>

      <section class="card" style="margin-bottom:1rem">
        <div class="grid-2">
          <div class="field">
            <label for="rp-q">Search publications (${items.length} / ${RESEARCH_PUBLICATIONS.length})</label>
            <input type="search" id="rp-q" value="${esc(query)}" placeholder="e.g., Ruby, Emerald, Provenance, Lab-Grown…">
          </div>
          <div class="field">
            <label for="rp-cat">Topic Category</label>
            <select id="rp-cat">${RESEARCH_CATEGORIES.map(c => `<option value="${esc(c)}" ${c === category ? 'selected' : ''}>${esc(c)}</option>`).join('')}</select>
          </div>
        </div>
      </section>

      <div class="grid-2">
        ${items.map((p, idx) => `
          <article class="card" style="display:flex;flex-direction:column;justify-content:space-between;gap:.6rem">
            <div>
              <div style="display:flex;justify-content:space-between;align-items:center;gap:.4rem;flex-wrap:wrap;margin-bottom:.35rem">
                <span class="pill">${esc(p.category)}</span>
                <span class="muted" style="font-size:.78rem">${esc(p.date)} · ${esc(p.type)}</span>
              </div>
              <h3 style="margin:.15rem 0 .35rem">${esc(p.title)}</h3>
              <p class="muted" style="font-size:.88rem;margin:0">${esc(p.abstract)}</p>
            </div>
            <div class="actions">
              <a class="btn-sm primary" href="${esc(p.url)}" target="_blank" rel="noopener noreferrer">Read Open Access ↗</a>
              <button type="button" class="btn-sm" data-cite="${idx}">Copy Citation</button>
            </div>
          </article>
        `).join('')}
      </div>
    `;

    const qEl = container.querySelector('#rp-q');
    qEl?.addEventListener('input', e => {
      query = e.target.value;
      const pos = e.target.selectionStart;
      render();
      const next = container.querySelector('#rp-q');
      if (next) { next.focus(); next.setSelectionRange(pos, pos); }
    });
    container.querySelector('#rp-cat')?.addEventListener('change', e => { category = e.target.value; render(); });
    container.querySelectorAll('[data-cite]').forEach(b => b.addEventListener('click', () => {
      const pub = items[Number(b.getAttribute('data-cite'))];
      if (pub) ctx.copyText(formatPublicationCitation(pub), 'Citation copied');
    }));
    container.querySelector('#rp-reset')?.addEventListener('click', () => {
      query = '';
      category = 'All';
      render();
    });
  }

  render();
  return () => {};
}
