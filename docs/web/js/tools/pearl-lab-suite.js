/**
 * MineralAtlas Web — Pearl Laboratory Suite (4 Full-Parity Tools)
 * - Pearl Laboratory Hub (GIA 7 Value Factors + Strand Standards + Core Mollusk Reference)
 * - Pearl Examination & Description Builder (Individual/Pair/Parcel/Strand · Classic 2011 & GIA 2025 Nacre)
 * - Pearl Color Lab & Shapes Diagrams (19-Hue Wheel + Neutrals/Near-Neutrals + SVG Pearl Orb + 7 GIA Shapes)
 * - Pearl Quality Comparison (Side-by-side 7 GIA Value Factors + 4 Presets · Zero Invented Scores)
 */

import {
  PEARL_LAB_DATASET,
  PEARL_ITEM_FORMATS,
  PEARL_DESCRIPTION_STYLES,
  PEARL_NACRE_SCALES,
  GIA_7_SHAPES,
  LUSTER_GRADES,
  SURFACE_GRADES,
  NACRE_CLASSIC_2011,
  NACRE_GIA_2025,
  MATCHING_GRADES,
  ORIENT_CHOICES,
  REPORTED_PEARL_TYPES,
  ORIGIN_VERIFICATION_CHOICES,
  TREATMENT_STATUS_CHOICES,
  GIA_SEVEN_VALUE_FACTORS,
  PEARL_NOT_APPLICABLE,
  PEARL_COMPARISON_PRESETS,
  buildPearlDescription,
  comparePearls,
} from '../engines/pearl-lab-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function renderPearlOrbSvg(bodyHex, overtoneHex, hasOvertone, orientLevel) {
  const showOrient = orientLevel && !['None', 'Unknown', 'Not examined', 'Not applicable'].includes(orientLevel);
  const orientOpacity = orientLevel === 'Strong' ? 0.52 : orientLevel === 'Moderate' ? 0.34 : orientLevel === 'Weak' ? 0.18 : 0;
  return `
    <svg viewBox="0 0 220 220" style="width:min(100%,210px);height:auto;display:block;margin:auto" role="img" aria-label="Illustrative pearl bodycolor, overtone, and orient orb">
      <defs>
        <radialGradient id="pl-body" cx="36%" cy="32%" r="68%">
          <stop offset="0%" stop-color="#ffffff" stop-opacity="0.92"/>
          <stop offset="28%" stop-color="${bodyHex}" stop-opacity="0.95"/>
          <stop offset="88%" stop-color="${bodyHex}" stop-opacity="1"/>
          <stop offset="100%" stop-color="#091114" stop-opacity="0.55"/>
        </radialGradient>
        <radialGradient id="pl-over" cx="62%" cy="62%" r="60%">
          <stop offset="0%" stop-color="${overtoneHex}" stop-opacity="0"/>
          <stop offset="55%" stop-color="${overtoneHex}" stop-opacity="0.45"/>
          <stop offset="100%" stop-color="${overtoneHex}" stop-opacity="0.08"/>
        </radialGradient>
        <linearGradient id="pl-orient" x1="15%" y1="15%" x2="85%" y2="85%">
          <stop offset="0%" stop-color="#ff80ab"/>
          <stop offset="35%" stop-color="#80deea"/>
          <stop offset="70%" stop-color="#a5d6a7"/>
          <stop offset="100%" stop-color="#ce93d8"/>
        </linearGradient>
      </defs>
      <circle cx="110" cy="110" r="96" fill="var(--panel)" stroke="var(--line)" stroke-width="1.5"/>
      <circle cx="110" cy="110" r="76" fill="url(#pl-body)" stroke="rgba(128,128,128,.35)" stroke-width="1.5"/>
      ${hasOvertone ? `<circle cx="110" cy="110" r="75" fill="url(#pl-over)"/>` : ''}
      ${showOrient ? `<circle cx="110" cy="110" r="74" fill="url(#pl-orient)" opacity="${orientOpacity}"/>` : ''}
      <ellipse cx="83" cy="76" rx="20" ry="12" transform="rotate(-28 83 76)" fill="#ffffff" opacity="0.62"/>
      <circle cx="77" cy="71" r="6" fill="#ffffff" opacity="0.88"/>
    </svg>
  `;
}

function renderPearlShapeSvg(name) {
  const paths = {
    'Round': `<circle cx="50" cy="50" r="34" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="2.2"/><line x1="16" y1="50" x2="84" y2="50" stroke="var(--muted)" stroke-dasharray="3 3"/>`,
    'Near-round': `<ellipse cx="50" cy="50" rx="34" ry="31" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="2.2"/><line x1="16" y1="50" x2="84" y2="50" stroke="var(--muted)" stroke-dasharray="3 3"/>`,
    'Oval': `<ellipse cx="50" cy="50" rx="25" ry="37" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="2.2"/><line x1="50" y1="13" x2="50" y2="87" stroke="var(--muted)" stroke-dasharray="3 3"/>`,
    'Button': `<ellipse cx="50" cy="56" rx="35" ry="23" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="2.2"/><line x1="15" y1="56" x2="85" y2="56" stroke="var(--muted)" stroke-dasharray="3 3"/>`,
    'Drop': `<path d="M50 14 C62 34 74 48 74 62 A24 24 0 0 1 26 62 C26 48 38 34 50 14 Z" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="2.2"/>`,
    'Semi-baroque': `<path d="M50 17 C68 18 76 34 73 53 C71 71 61 84 46 82 C31 80 23 68 25 49 C27 30 35 16 50 17 Z" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="2.2"/>`,
    'Baroque': `<path d="M44 16 C64 14 78 28 76 44 C74 56 82 69 68 78 C54 87 34 83 25 71 C16 59 24 44 21 32 C19 22 30 17 44 16 Z" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="2.2"/>`,
  };
  return `<svg viewBox="0 0 100 100" width="64" height="64" aria-hidden="true">${paths[name] || paths.Round}</svg>`;
}

// ── 1. Pearl Laboratory Hub ─────────────────────────────────────────────────
export function mountPearlHub(container, ctx) {
  container.innerHTML = `
    <div class="tool-header">
      <div>
        <p class="eyebrow">Gemology Laboratory · GIA 7 Value Factors &amp; CIBJO Standards</p>
        <h1>Pearl Laboratory</h1>
        <p class="muted">Unified pearl evaluation workspace covering the GIA Seven Value Factors, 19-hue pearl color wheel, 7 official shapes, weight &amp; strand calculators, and 5 core pearl-producing mollusks.</p>
      </div>
      <div class="actions">
        <button type="button" class="btn-sm" id="pl-hub-copy">Copy 7 Value Factors</button>
      </div>
    </div>

    <div class="grid-3" style="margin-bottom:1rem">
      <a class="card tool-card" href="#pearl-examine" style="text-decoration:none">
        <div class="tool-card-top"><span class="pill">7 Factors</span></div>
        <h3>Examiner &amp; Description Builder →</h3>
        <p class="muted">Individual, Pair, Parcel &amp; Strand · Classic 2011 + GIA 2025 Nacre.</p>
      </a>
      <a class="card tool-card" href="#pearl-color-shapes" style="text-decoration:none">
        <div class="tool-card-top"><span class="pill">19 Hues + 7 Shapes</span></div>
        <h3>Color Lab &amp; Shapes Diagrams →</h3>
        <p class="muted">Interactive pearl color wheel, overtone/orient orb &amp; shape schematics.</p>
      </a>
      <a class="card tool-card" href="#pearl-compare" style="text-decoration:none">
        <div class="tool-card-top"><span class="pill">Side-by-Side</span></div>
        <h3>Pearl Quality Comparison →</h3>
        <p class="muted">Compare two pearls across all 7 GIA Value Factors + 4 presets.</p>
      </a>
    </div>

    <div class="grid-2" style="margin-bottom:1rem">
      <a class="card tool-card" href="#pearl-weight" style="text-decoration:none">
        <div class="tool-card-top"><span class="pill">Calculator</span></div>
        <h3>Pearl Weight Estimator →</h3>
        <p class="muted">Shape-specific forward/reverse weight solver (g, ct, pearl grains, momme, kan).</p>
      </a>
      <a class="card tool-card" href="#pearl-strand" style="text-decoration:none">
        <div class="tool-card-top"><span class="pill">Calculator</span></div>
        <h3>Pearl Strand Calculator →</h3>
        <p class="muted">Uniform &amp; graduated knotted strands (1–8 strands) with length classification.</p>
      </a>
    </div>

    <section class="card" style="margin-bottom:1rem">
      <h2>GIA Seven Value Factors</h2>
      <div class="grid-2">
        ${GIA_SEVEN_VALUE_FACTORS.map(f => `
          <div class="source-box" style="margin-top:0">
            <strong>${f.order}. ${esc(f.name)}</strong>
            <p class="muted" style="margin:.25rem 0 0;font-size:.86rem">${esc(f.summary)}</p>
          </div>
        `).join('')}
      </div>
    </section>

    <div class="grid-2">
      <section class="card">
        <h2>Core Pearl Types (Public Reference)</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Type</th><th>Species</th><th>Size</th><th>Water / Nucleation</th></tr></thead>
            <tbody>
              ${PEARL_LAB_DATASET.species.map(sp => `
                <tr>
                  <td><strong>${esc(sp.commonType)}</strong></td>
                  <td><em>${esc(sp.scientificName)}</em></td>
                  <td>${esc(sp.typicalSizeMm)}</td>
                  <td>${esc(sp.habitatWater)} · ${esc(sp.nucleationMethod)}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </section>

      <section class="card">
        <h2>Standard Strand Lengths</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Style</th><th>Inches</th><th>Centimeters</th><th>Typical Fit</th></tr></thead>
            <tbody>
              ${PEARL_LAB_DATASET.strandStandards.map(st => `
                <tr>
                  <td><strong>${esc(st.styleName)}</strong></td>
                  <td>${esc(st.lengthInches)}</td>
                  <td>${esc(st.lengthCm)}</td>
                  <td>${esc(st.typicalUse)}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  `;

  container.querySelector('#pl-hub-copy')?.addEventListener('click', () => {
    const text = GIA_SEVEN_VALUE_FACTORS.map(f => `${f.order}. ${f.name}: ${f.summary}`).join('\n');
    ctx.copyText(text, 'GIA 7 Value Factors copied');
  });
  return () => {};
}

// ── 2. Pearl Examination & Description Builder ──────────────────────────────
export function mountPearlExamine(container, ctx) {
  const defaultState = () => ({
    itemFormat: 'Strand',
    style: 'Examination',
    reportedType: 'Akoya Cultured (Beaded, Saltwater)',
    originVerification: 'Laboratory X-ray verified (cultured)',
    treatmentStatus: 'Disclosed: Bleached',
    sizeText: '7.5–8.0 mm (18 in.)',
    shape: 'Round',
    circledModifier: false,
    bodycolor: 'White',
    overtone: 'Rosé (Pink)',
    orient: 'Weak',
    luster: 'Excellent',
    surface: 'Lightly Spotted',
    nacreScale: 'Gia2025',
    nacre: 'Very Good',
    matching: 'Excellent',
    measuredWeightText: '',
    notes: '',
  });
  let state = defaultState();

  function render() {
    const nacreOptions = state.nacreScale === 'Gia2025' ? NACRE_GIA_2025 : NACRE_CLASSIC_2011;
    if (!nacreOptions.includes(state.nacre)) state.nacre = nacreOptions[0];
    if (state.itemFormat === 'Individual') state.matching = PEARL_NOT_APPLICABLE;
    else if (state.matching === PEARL_NOT_APPLICABLE) state.matching = 'Very Good';

    const { text, cautions } = buildPearlDescription(state, state.style);
    const bodySpec = PEARL_LAB_DATASET.findHue(state.bodycolor) || PEARL_LAB_DATASET.neutrals[0];
    const overSpec = PEARL_LAB_DATASET.overtones.find(o => o.name === state.overtone) || PEARL_LAB_DATASET.overtones[0];

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">GIA 7 Value Factors · Origin &amp; Treatment Verification Guards</p>
          <h1>Pearl Examination &amp; Description Builder</h1>
          <p class="muted">Document Individual, Pair, Parcel, or Strand pearls across all 7 Value Factors using either GIA 2025 (5-Tier) or Classic 2011 Nacre grading.</p>
        </div>
        <div class="actions">
          <button type="button" class="btn-sm primary" id="pe-copy">Copy Description</button>
          <button type="button" class="btn-sm" id="pe-reset">Reset</button>
        </div>
      </div>

      <div class="grid-2">
        <section class="card">
          <h2>Examination Inputs</h2>
          <div class="grid-2">
            <div class="field">
              <label for="pe-format">Item Format</label>
              <select id="pe-format">${PEARL_ITEM_FORMATS.map(f => `<option value="${f.id}" ${f.id === state.itemFormat ? 'selected' : ''}>${esc(f.label)}</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="pe-style">Output Style</label>
              <select id="pe-style">${PEARL_DESCRIPTION_STYLES.map(s => `<option value="${s.id}" ${s.id === state.style ? 'selected' : ''}>${esc(s.label)}</option>`).join('')}</select>
            </div>
          </div>

          <div class="field">
            <label for="pe-type">Reported Pearl Type</label>
            <select id="pe-type">${REPORTED_PEARL_TYPES.map(t => `<option value="${esc(t)}" ${t === state.reportedType ? 'selected' : ''}>${esc(t)}</option>`).join('')}</select>
          </div>
          <div class="grid-2">
            <div class="field">
              <label for="pe-origin">Origin Verification</label>
              <select id="pe-origin">${ORIGIN_VERIFICATION_CHOICES.map(o => `<option value="${esc(o)}" ${o === state.originVerification ? 'selected' : ''}>${esc(o)}</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="pe-treat">Treatment Status</label>
              <select id="pe-treat">${TREATMENT_STATUS_CHOICES.map(t => `<option value="${esc(t)}" ${t === state.treatmentStatus ? 'selected' : ''}>${esc(t)}</option>`).join('')}</select>
            </div>
          </div>

          <div class="grid-2">
            <div class="field">
              <label for="pe-size">1. Size (mm)</label>
              <input type="text" id="pe-size" value="${esc(state.sizeText)}" placeholder="e.g., 8.0–8.5 mm">
            </div>
            <div class="field">
              <label for="pe-shape">2. Shape</label>
              <select id="pe-shape">${GIA_7_SHAPES.map(s => `<option value="${esc(s)}" ${s === state.shape ? 'selected' : ''}>${esc(s)}</option>`).join('')}</select>
            </div>
          </div>
          <label class="toggle-row"><input type="checkbox" id="pe-circled" ${state.circledModifier ? 'checked' : ''}> Circled / Ringed modifier</label>

          <div class="grid-3">
            <div class="field">
              <label for="pe-body">3a. Bodycolor</label>
              <select id="pe-body">${PEARL_LAB_DATASET.hues.map(h => `<option value="${esc(h.name)}" ${h.name === state.bodycolor ? 'selected' : ''}>${esc(h.name)}</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="pe-over">3b. Overtone</label>
              <select id="pe-over">${PEARL_LAB_DATASET.overtones.map(o => `<option value="${esc(o.name)}" ${o.name === state.overtone ? 'selected' : ''}>${esc(o.name)}</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="pe-orient">3c. Orient</label>
              <select id="pe-orient">${ORIENT_CHOICES.map(o => `<option value="${esc(o)}" ${o === state.orient ? 'selected' : ''}>${esc(o)}</option>`).join('')}</select>
            </div>
          </div>

          <div class="grid-2">
            <div class="field">
              <label for="pe-luster">4. Luster</label>
              <select id="pe-luster">${LUSTER_GRADES.map(g => `<option value="${esc(g)}" ${g === state.luster ? 'selected' : ''}>${esc(g)}</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="pe-surface">5. Surface Quality</label>
              <select id="pe-surface">${SURFACE_GRADES.map(g => `<option value="${esc(g)}" ${g === state.surface ? 'selected' : ''}>${esc(g)}</option>`).join('')}</select>
            </div>
          </div>

          <div class="grid-2">
            <div class="field">
              <label for="pe-nscale">6a. Nacre Scale</label>
              <select id="pe-nscale">${PEARL_NACRE_SCALES.map(s => `<option value="${s.id}" ${s.id === state.nacreScale ? 'selected' : ''}>${esc(s.label)}</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="pe-nacre">6b. Nacre Quality</label>
              <select id="pe-nacre">${nacreOptions.map(n => `<option value="${esc(n)}" ${n === state.nacre ? 'selected' : ''}>${esc(n)}</option>`).join('')}</select>
            </div>
          </div>

          <div class="grid-2">
            <div class="field">
              <label for="pe-matching">7. Matching</label>
              <select id="pe-matching" ${state.itemFormat === 'Individual' ? 'disabled' : ''}>
                ${[...MATCHING_GRADES, PEARL_NOT_APPLICABLE].map(m => `<option value="${esc(m)}" ${m === state.matching ? 'selected' : ''}>${esc(m)}</option>`).join('')}
              </select>
            </div>
            <div class="field">
              <label for="pe-weight">Measured Weight (optional)</label>
              <input type="text" id="pe-weight" value="${esc(state.measuredWeightText)}" placeholder="e.g., 38.4 g (10.24 momme)">
            </div>
          </div>

          <div class="field">
            <label for="pe-notes">Examination Notes</label>
            <input type="text" id="pe-notes" value="${esc(state.notes)}" placeholder="Drill hole observations, reflections, symmetry…">
          </div>
        </section>

        <section class="card">
          <h2>Formatted Output (${esc(state.style)})</h2>
          <div style="margin:.6rem 0">
            ${renderPearlOrbSvg(bodySpec.swatchHex, overSpec.swatchHex, overSpec.name !== 'None (Bodycolor Only)', state.orient)}
          </div>
          <div class="telemetry-box">${esc(text)}</div>
          ${cautions.length ? `
            <div style="margin-top:.85rem;padding:.75rem .9rem;border-radius:.65rem;background:var(--warn-bg);border:1px solid var(--warn-border);color:var(--warn-text)">
              <strong>Scientific &amp; Disclosure Safeguards</strong>
              <ul style="margin:.35rem 0 0;padding-left:1.2rem;display:grid;gap:.3rem;font-size:.86rem">
                ${cautions.map(c => `<li>${esc(c)}</li>`).join('')}
              </ul>
            </div>
          ` : ''}
        </section>
      </div>
    `;

    const bind = (id, key, isCheck = false) => {
      container.querySelector(`#${id}`)?.addEventListener(isCheck ? 'change' : 'change', e => {
        state[key] = isCheck ? e.target.checked : e.target.value;
        render();
      });
    };
    bind('pe-format', 'itemFormat');
    bind('pe-style', 'style');
    bind('pe-type', 'reportedType');
    bind('pe-origin', 'originVerification');
    bind('pe-treat', 'treatmentStatus');
    bind('pe-size', 'sizeText');
    bind('pe-shape', 'shape');
    bind('pe-circled', 'circledModifier', true);
    bind('pe-body', 'bodycolor');
    bind('pe-over', 'overtone');
    bind('pe-orient', 'orient');
    bind('pe-luster', 'luster');
    bind('pe-surface', 'surface');
    bind('pe-nscale', 'nacreScale');
    bind('pe-nacre', 'nacre');
    bind('pe-matching', 'matching');
    bind('pe-weight', 'measuredWeightText');
    bind('pe-notes', 'notes');

    container.querySelector('#pe-copy')?.addEventListener('click', () => ctx.copyText(text, 'Pearl description copied'));
    container.querySelector('#pe-reset')?.addEventListener('click', () => { state = defaultState(); render(); });
  }

  render();
  return () => {};
}

// ── 3. Pearl Color Lab & Shapes Diagrams ────────────────────────────────────
export function mountPearlColorShapes(container, ctx) {
  let bodyName = 'White';
  let overtoneName = 'Rosé (Pink)';
  let orient = 'Moderate';

  function render() {
    const body = PEARL_LAB_DATASET.findHue(bodyName) || PEARL_LAB_DATASET.neutrals[0];
    const over = PEARL_LAB_DATASET.overtones.find(o => o.name === overtoneName) || PEARL_LAB_DATASET.overtones[0];

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">GIA 19-Hue Pearl Color System &amp; 7 Official Shape Categories</p>
          <h1>Pearl Color Lab &amp; Shapes Diagrams</h1>
          <p class="muted">Explore all 19 GIA warm/cool pearl hues, 3 Neutrals, 3 Near-Neutrals, translucent overtones, orient iridescence, and the 7 official pearl shape geometries.</p>
        </div>
        <div class="actions">
          <button type="button" class="btn-sm primary" id="pcs-copy">Copy Color Summary</button>
          <button type="button" class="btn-sm" id="pcs-reset">Reset</button>
        </div>
      </div>

      <div class="grid-2" style="margin-bottom:1rem">
        <section class="card">
          <div style="display:flex;justify-content:space-between;align-items:baseline;flex-wrap:wrap;gap:.4rem">
            <h2 style="margin:0">Interactive Pearl Orb</h2>
            <span class="pill">Illustrative only</span>
          </div>
          ${renderPearlOrbSvg(body.swatchHex, over.swatchHex, over.name !== 'None (Bodycolor Only)', orient)}
          <div class="source-box">
            <div><strong>Bodycolor:</strong> ${esc(body.name)} (${esc(body.hueGroup)})</div>
            <div><strong>Overtone:</strong> ${esc(over.name)} — ${esc(over.description)}</div>
            <div><strong>Orient:</strong> ${esc(orient)}</div>
          </div>
          <div class="grid-2" style="margin-top:.75rem">
            <div class="field">
              <label for="pcs-over">Overtone</label>
              <select id="pcs-over">${PEARL_LAB_DATASET.overtones.map(o => `<option value="${esc(o.name)}" ${o.name === overtoneName ? 'selected' : ''}>${esc(o.name)}</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="pcs-orient">Orient Phenomenon</label>
              <select id="pcs-orient">${['None', 'Weak', 'Moderate', 'Strong'].map(o => `<option value="${o}" ${o === orient ? 'selected' : ''}>${o}</option>`).join('')}</select>
            </div>
          </div>
        </section>

        <section class="card">
          <h2>GIA 19 Hues + Neutrals &amp; Near-Neutrals</h2>
          <p class="sidebar-label">Neutrals (3) &amp; Near-Neutrals (3)</p>
          <div class="actions" style="margin-bottom:.75rem">
            ${[...PEARL_LAB_DATASET.neutrals, ...PEARL_LAB_DATASET.nearNeutrals].map(h => `
              <button type="button" class="btn-sm ${h.name === body.name ? 'primary' : ''}" data-phue="${esc(h.name)}">
                <span style="display:inline-block;width:11px;height:11px;border-radius:50%;background:${h.swatchHex};border:1px solid rgba(128,128,128,.5)"></span>
                ${esc(h.name)}
              </button>
            `).join('')}
          </div>
          <p class="sidebar-label">10 Warm Hues</p>
          <div class="actions" style="margin-bottom:.75rem">
            ${PEARL_LAB_DATASET.warmHues.map(h => `
              <button type="button" class="btn-sm ${h.name === body.name ? 'primary' : ''}" data-phue="${esc(h.name)}">
                <span style="display:inline-block;width:11px;height:11px;border-radius:50%;background:${h.swatchHex};border:1px solid rgba(128,128,128,.5)"></span>
                ${esc(h.name)}
              </button>
            `).join('')}
          </div>
          <p class="sidebar-label">9 Cool Hues</p>
          <div class="actions">
            ${PEARL_LAB_DATASET.coolHues.map(h => `
              <button type="button" class="btn-sm ${h.name === body.name ? 'primary' : ''}" data-phue="${esc(h.name)}">
                <span style="display:inline-block;width:11px;height:11px;border-radius:50%;background:${h.swatchHex};border:1px solid rgba(128,128,128,.5)"></span>
                ${esc(h.name)}
              </button>
            `).join('')}
          </div>
        </section>
      </div>

      <section class="card">
        <h2>7 Official GIA Pearl Shape Categories</h2>
        <div class="grid-3">
          ${PEARL_LAB_DATASET.shapes.map(sh => `
            <article class="source-box" style="margin-top:0;display:flex;gap:.75rem;align-items:flex-start">
              <div style="flex:none">${renderPearlShapeSvg(sh.name)}</div>
              <div style="min-width:0">
                <div style="display:flex;align-items:center;gap:.35rem;flex-wrap:wrap">
                  <strong>${sh.displayOrder}. ${esc(sh.name)}</strong>
                  <span class="pill">${esc(sh.shapeGroup)}</span>
                </div>
                <p class="muted" style="font-size:.82rem;margin:.25rem 0">${esc(sh.description)}</p>
                <div style="font-size:.76rem"><strong>Axes:</strong> ${esc(sh.measurementAxes)}</div>
                <div style="font-size:.76rem"><strong>Model:</strong> <span class="mono">${esc(sh.volumeModel)}</span></div>
              </div>
            </article>
          `).join('')}
        </div>
      </section>
    `;

    container.querySelectorAll('[data-phue]').forEach(b => b.addEventListener('click', () => {
      bodyName = b.getAttribute('data-phue');
      render();
    }));
    container.querySelector('#pcs-over')?.addEventListener('change', e => { overtoneName = e.target.value; render(); });
    container.querySelector('#pcs-orient')?.addEventListener('change', e => { orient = e.target.value; render(); });
    container.querySelector('#pcs-copy')?.addEventListener('click', () => {
      ctx.copyText(`Pearl Color: ${body.name} (${body.hueGroup}) | Overtone: ${over.name} | Orient: ${orient}`, 'Pearl color summary copied');
    });
    container.querySelector('#pcs-reset')?.addEventListener('click', () => {
      bodyName = 'White';
      overtoneName = 'Rosé (Pink)';
      orient = 'Moderate';
      render();
    });
  }

  render();
  return () => {};
}

// ── 4. Pearl Quality Comparison ─────────────────────────────────────────────
export function mountPearlCompare(container, ctx) {
  let left = { ...PEARL_COMPARISON_PRESETS[0].left };
  let right = { ...PEARL_COMPARISON_PRESETS[0].right };

  function renderSide(prefix, rec) {
    const nacreOpts = rec.nacreScale === 'Gia2025' ? NACRE_GIA_2025 : NACRE_CLASSIC_2011;
    return `
      <div class="card">
        <h3>${prefix === 'l' ? 'Pearl A' : 'Pearl B'}</h3>
        <div class="field"><label for="pc-${prefix}-title">Title</label><input type="text" id="pc-${prefix}-title" value="${esc(rec.title)}"></div>
        <div class="grid-2">
          <div class="field"><label for="pc-${prefix}-shape">Shape</label><select id="pc-${prefix}-shape">${GIA_7_SHAPES.map(s => `<option value="${esc(s)}" ${s === rec.shape ? 'selected' : ''}>${esc(s)}</option>`).join('')}</select></div>
          <div class="field"><label for="pc-${prefix}-body">Bodycolor</label><select id="pc-${prefix}-body">${PEARL_LAB_DATASET.hues.map(h => `<option value="${esc(h.name)}" ${h.name === rec.bodycolor ? 'selected' : ''}>${esc(h.name)}</option>`).join('')}</select></div>
        </div>
        <div class="grid-2">
          <div class="field"><label for="pc-${prefix}-luster">Luster</label><select id="pc-${prefix}-luster">${LUSTER_GRADES.map(g => `<option value="${esc(g)}" ${g === rec.luster ? 'selected' : ''}>${esc(g)}</option>`).join('')}</select></div>
          <div class="field"><label for="pc-${prefix}-surf">Surface</label><select id="pc-${prefix}-surf">${SURFACE_GRADES.map(g => `<option value="${esc(g)}" ${g === rec.surface ? 'selected' : ''}>${esc(g)}</option>`).join('')}</select></div>
        </div>
        <div class="grid-2">
          <div class="field"><label for="pc-${prefix}-nscale">Nacre Scale</label><select id="pc-${prefix}-nscale">${PEARL_NACRE_SCALES.map(s => `<option value="${s.id}" ${s.id === rec.nacreScale ? 'selected' : ''}>${esc(s.label)}</option>`).join('')}</select></div>
          <div class="field"><label for="pc-${prefix}-nacre">Nacre</label><select id="pc-${prefix}-nacre">${nacreOpts.map(n => `<option value="${esc(n)}" ${n === rec.nacre ? 'selected' : ''}>${esc(n)}</option>`).join('')}</select></div>
        </div>
      </div>
    `;
  }

  function render() {
    const cmp = comparePearls(left, right);
    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Side-by-Side GIA 7 Value Factors · Zero Invented Numeric Scores</p>
          <h1>Pearl Quality Comparison</h1>
          <p class="muted">Compare two pearls or strands independently across all seven GIA Value Factors with four curated trade &amp; laboratory presets.</p>
        </div>
        <div class="actions">
          <button type="button" class="btn-sm primary" id="pc-copy">Copy Comparison</button>
          <button type="button" class="btn-sm" id="pc-reset">Reset</button>
        </div>
      </div>

      <section class="card" style="margin-bottom:1rem">
        <p class="sidebar-label" style="margin-top:0">Curated Comparison Presets (4)</p>
        <div class="actions">
          ${PEARL_COMPARISON_PRESETS.map((p, i) => `<button type="button" class="btn-sm" data-ppreset="${i}">${esc(p.name)}</button>`).join('')}
        </div>
      </section>

      <div class="grid-2" style="margin-bottom:1rem">
        ${renderSide('l', left)}
        ${renderSide('r', right)}
      </div>

      <section class="card">
        <h2>Factor-by-Factor Matrix</h2>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Factor</th><th>${esc(left.title)}</th><th>${esc(right.title)}</th></tr></thead>
            <tbody>
              ${cmp.factorComparisons.map(([k, a, b]) => `
                <tr>
                  <td><strong>${esc(k)}</strong></td>
                  <td>${esc(a)}</td>
                  <td>${esc(b)}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
        <h3 style="margin-top:.9rem">Diagnostic Observations</h3>
        <ul style="margin:.35rem 0 0;padding-left:1.2rem;display:grid;gap:.35rem;font-size:.9rem">
          ${cmp.observations.map(o => `<li>${esc(o)}</li>`).join('')}
        </ul>
      </section>
    `;

    container.querySelectorAll('[data-ppreset]').forEach(b => b.addEventListener('click', () => {
      const p = PEARL_COMPARISON_PRESETS[Number(b.getAttribute('data-ppreset'))];
      left = { ...p.left };
      right = { ...p.right };
      render();
    }));

    const bind = (prefix, target) => {
      container.querySelector(`#pc-${prefix}-title`)?.addEventListener('change', e => { target.title = e.target.value; render(); });
      container.querySelector(`#pc-${prefix}-shape`)?.addEventListener('change', e => { target.shape = e.target.value; render(); });
      container.querySelector(`#pc-${prefix}-body`)?.addEventListener('change', e => { target.bodycolor = e.target.value; render(); });
      container.querySelector(`#pc-${prefix}-luster`)?.addEventListener('change', e => { target.luster = e.target.value; render(); });
      container.querySelector(`#pc-${prefix}-surf`)?.addEventListener('change', e => { target.surface = e.target.value; render(); });
      container.querySelector(`#pc-${prefix}-nscale`)?.addEventListener('change', e => {
        target.nacreScale = e.target.value;
        target.nacre = e.target.value === 'Gia2025' ? NACRE_GIA_2025[0] : NACRE_CLASSIC_2011[0];
        render();
      });
      container.querySelector(`#pc-${prefix}-nacre`)?.addEventListener('change', e => { target.nacre = e.target.value; render(); });
    };
    bind('l', left);
    bind('r', right);

    container.querySelector('#pc-copy')?.addEventListener('click', () => {
      const lines = [
        `Pearl Comparison: ${left.title} vs. ${right.title}`,
        ...cmp.factorComparisons.map(([k, a, b]) => `${k}: ${a}  ||  ${b}`),
        '',
        ...cmp.observations.map(o => `• ${o}`),
      ];
      ctx.copyText(lines.join('\n'), 'Pearl comparison copied');
    });
    container.querySelector('#pc-reset')?.addEventListener('click', () => {
      left = { ...PEARL_COMPARISON_PRESETS[0].left };
      right = { ...PEARL_COMPARISON_PRESETS[0].right };
      render();
    });
  }

  render();
  return () => {};
}
