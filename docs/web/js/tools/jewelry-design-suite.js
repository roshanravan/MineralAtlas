/**
 * MineralAtlas Web — Jewelry Design Atlas, Interactive Anatomy & Description Builder UI Suite
 * Exports:
 *   - mountJewelryStyles (68 Forms + Periods of Vintage & Estate Jewelry deck)
 *   - mountGemstoneSettings (25 Settings + Side-by-Side Comparison)
 *   - mountSurfaceFinishes (22 Finishes)
 *   - mountPlatingCoatings (18 Profiles)
 *   - mountChainConstructions (21 Chains)
 *   - mountClaspsFindings (24 Mechanisms)
 *   - mountDecorativeEnameling (22 Techniques + 8 Enameling = 30 Profiles)
 *   - mountJewelryAnatomy (10 Interactive Diagrams · 50 Clickable Hotspots)
 *   - mountJewelryDescriptionBuilder (Structured Observed/Measured/Estimated/Reported Draft Builder)
 */

import {
  JEWELRY_DESIGN_ATLAS_DATASET as DS,
  DESCRIPTION_STYLES,
  filterAtlasEntries,
  compareSettings,
  defaultDescriptionRecord,
  buildProfessionalDescription,
} from '../engines/jewelry-design-atlas-engine.js';

function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

// ── Shared Section Atlas Renderer ───────────────────────────────────────────
function mountAtlasSection(config, container, ctx) {
  const sections = config.sections;
  const allItems = DS.entries.filter(e => sections.includes(e.section));
  const subCats = ['All', ...new Set(allItems.map(e => e.subCategory).filter(Boolean))];
  let state = {
    tab: 'catalog',
    query: '',
    subCat: 'All',
    leftId: allItems[0]?.id || '',
    rightId: allItems[1]?.id || '',
  };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">${esc(config.eyebrow)} · ${allItems.length} PROFILES</p>
        <h1>${esc(config.title)}</h1>
        <p class="muted">${esc(config.subtitle)}</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap">
        <div class="chip-row" id="ja-tabs">
          <button type="button" class="chip" data-tab="catalog" aria-pressed="true">${esc(config.primaryTabLabel || `Catalog (${allItems.length})`)}</button>
          ${config.enableCompare ? `<button type="button" class="chip" data-tab="compare" aria-pressed="false">Side-by-Side Comparison</button>` : ''}
          ${config.enableDeck ? `<button type="button" class="chip" data-tab="deck" aria-pressed="false">Vintage &amp; Estate Slides (${DS.ownerPresentation.slides.length})</button>` : ''}
        </div>
        <div class="actions">
          ${config.relatedRoute ? `<a class="btn" href="#${config.relatedRoute}">${esc(config.relatedLabel)}</a>` : ''}
          <button type="button" class="btn primary" id="ja-copy">Copy Summary</button>
          <button type="button" class="btn" id="ja-reset">Reset</button>
        </div>
      </div>
    </div>

    <div id="ja-body"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function getFiltered() {
    const q = state.query;
    const out = [];
    for (const sec of sections) {
      out.push(...filterAtlasEntries(q, sec, state.subCat));
    }
    return out;
  }

  function render() {
    $('ja-tabs').querySelectorAll('button[data-tab]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.tab === state.tab)));
    const body = $('ja-body');

    if (state.tab === 'compare' && config.enableCompare) {
      const left = allItems.find(x => x.id === state.leftId) || allItems[0];
      const right = allItems.find(x => x.id === state.rightId) || allItems[1];
      const rows = compareSettings(left, right);
      body.innerHTML = `
        <div class="card" style="margin-bottom:1rem">
          <div class="form-grid">
            <div class="field">
              <label for="ja-left">Setting A</label>
              <select id="ja-left">${allItems.map(x => `<option value="${esc(x.id)}"${x.id === left.id ? ' selected' : ''}>${esc(x.name)}</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="ja-right">Setting B</label>
              <select id="ja-right">${allItems.map(x => `<option value="${esc(x.id)}"${x.id === right.id ? ' selected' : ''}>${esc(x.name)}</option>`).join('')}</select>
            </div>
          </div>
        </div>
        <div class="card">
          <div class="table-wrap">
            <table>
              <thead><tr><th>Dimension</th><th>${esc(left.name)}</th><th>${esc(right.name)}</th></tr></thead>
              <tbody>
                ${rows.map(r => `<tr><td style="font-weight:700;white-space:normal">${esc(r.dimension)}</td><td style="white-space:normal">${esc(r.left)}</td><td style="white-space:normal">${esc(r.right)}</td></tr>`).join('')}
              </tbody>
            </table>
          </div>
        </div>
      `;
      $('ja-left').onchange = e => { state.leftId = e.target.value; render(); };
      $('ja-right').onchange = e => { state.rightId = e.target.value; render(); };
      return;
    }

    if (state.tab === 'deck' && config.enableDeck) {
      const deck = DS.ownerPresentation;
      body.innerHTML = `
        <div class="card" style="margin-bottom:1rem">
          <h3 style="margin-top:0">${esc(deck.title)}</h3>
          <p class="muted" style="font-size:.84rem;margin:0">By ${esc(deck.author)} (${esc(deck.createdDate)}) · ${esc(deck.embeddedMediaNote)}</p>
        </div>
        <div class="grid-2">
          ${deck.slides.map(s => `
            <div class="card">
              <div style="display:flex;justify-content:space-between;gap:.4rem;align-items:baseline;margin-bottom:.3rem">
                <strong>Slide ${s.slideNumber}: ${esc(s.heading)}</strong>
                ${s.dateRange ? `<span class="tag accent">${esc(s.dateRange)}</span>` : ''}
              </div>
              ${(s.paragraphs || []).map(p => `<p style="margin:.25rem 0;font-size:.84rem">${esc(p)}</p>`).join('')}
            </div>
          `).join('')}
        </div>
      `;
      return;
    }

    const list = getFiltered();
    body.innerHTML = `
      <div class="card" style="margin-bottom:1rem">
        <div class="field" style="margin-bottom:.65rem">
          <label for="ja-q">Search Profiles (${list.length} / ${allItems.length})</label>
          <input id="ja-q" type="search" value="${esc(state.query)}" placeholder="${esc(config.placeholder || 'Search name, construction, repair, or history...')}">
        </div>
        <div class="chip-row" id="ja-subs">
          ${subCats.map(sc => `<button type="button" class="chip" data-sc="${esc(sc)}" aria-pressed="${state.subCat === sc}">${esc(sc)}</button>`).join('')}
        </div>
      </div>

      <div class="grid-2">
        ${list.map(e => `
          <div class="card">
            <div style="display:flex;justify-content:space-between;gap:.4rem;align-items:baseline;margin-bottom:.25rem">
              <h3 style="margin:0">${esc(e.name)}</h3>
              <span class="tag accent">${esc(e.subCategory)}</span>
            </div>
            ${e.altNames ? `<div class="muted" style="font-size:.78rem;margin-bottom:.35rem">Also known as: ${esc(e.altNames)}</div>` : ''}
            <p style="margin:0 0 .35rem;font-size:.86rem">${esc(e.definition)}</p>
            <p style="margin:0 0 .25rem;font-size:.83rem"><strong>Characteristics:</strong> ${esc(e.characteristics)}</p>
            <p style="margin:0 0 .25rem;font-size:.83rem"><strong>Construction:</strong> ${esc(e.construction)}</p>
            <p style="margin:0 0 .25rem;font-size:.82rem"><strong>Historical Context:</strong> ${esc(e.historicalAssociations)}</p>
            <p class="muted" style="margin:0;font-size:.8rem"><strong>Inspection &amp; Repair:</strong> ${esc(e.inspectionRepair)}</p>
          </div>
        `).join('') || `<p class="muted">No entries match your active search.</p>`}
      </div>
    `;

    $('ja-q').oninput = e => { state.query = e.target.value; render(); };
    $('ja-subs').querySelectorAll('button[data-sc]').forEach(b => { b.onclick = () => { state.subCat = b.dataset.sc; render(); }; });
  }

  $('ja-tabs').querySelectorAll('button[data-tab]').forEach(b => { b.onclick = () => { state.tab = b.dataset.tab; render(); }; });
  $('ja-copy').onclick = () => {
    const list = getFiltered();
    ctx.copyText(`MineralAtlas ${config.title} (${list.length} profiles)\n` + list.slice(0, 15).map(e => `• ${e.name} [${e.subCategory}]: ${e.definition}`).join('\n'), 'Atlas summary copied');
  };
  $('ja-reset').onclick = () => {
    state = { tab: 'catalog', query: '', subCat: 'All', leftId: allItems[0]?.id || '', rightId: allItems[1]?.id || '' };
    render();
    ctx.showToast('Filters reset');
  };

  render();
}

export const mountJewelryStyles = (el, ctx) => mountAtlasSection({
  eyebrow: 'JEWELRY DESIGN ATLAS',
  title: 'Jewelry Styles & Models Atlas',
  subtitle: '68 historical and contemporary jewelry forms across rings, earrings, necklaces, bracelets, brooches, and regalia + Periods of Vintage & Estate Jewelry presentation slides.',
  sections: ['Styles'],
  enableDeck: true,
  placeholder: 'e.g. solitaire, cathedral, halo, rivière, bangle, chandelier, brooch...',
}, el, ctx);

export const mountGemstoneSettings = (el, ctx) => mountAtlasSection({
  eyebrow: 'STONE-SETTING ENGINEERING',
  title: 'Gemstone Setting Atlas & Comparison',
  subtitle: '25 stone-setting profiles with side-by-side comparison separating retention mechanism, architecture, durability, failure points, and repair considerations.',
  sections: ['Settings'],
  enableCompare: true,
  relatedRoute: 'rings-settings',
  relatedLabel: 'Ring & Setting Calculators →',
  placeholder: 'e.g. prong, bezel, pavé, channel, flush, invisible, tension, kundan...',
}, el, ctx);

export const mountSurfaceFinishes = (el, ctx) => mountAtlasSection({
  eyebrow: 'BENCH METALLURGY REFERENCE',
  title: 'Metal Surface Finishes Reference',
  subtitle: '22 surface finishes distinguishing mechanical finishes, decorative textures, and chemical patinas with wear and bench-maintenance guidance.',
  sections: ['Finishes'],
  placeholder: 'e.g. Florentine, satin, sandblast, hammered, oxidized, mirror polish...',
}, el, ctx);

export const mountPlatingCoatings = (el, ctx) => mountAtlasSection({
  eyebrow: 'SURFACE ENGINEERING & DISCLOSURE',
  title: 'Plating, Coatings & Surface Treatments',
  subtitle: '18 profiles distinguishing solid alloys, mechanically bonded layers (Gold-Filled / Rolled Gold), electroplated, PVD/DLC, vermeil, and historical surface enrichments.',
  sections: ['Plating & Coatings'],
  relatedRoute: 'plating-surface',
  relatedLabel: 'Plating Calculators →',
  placeholder: 'e.g. rhodium, vermeil, gold-filled, PVD, electroplate, depletion gilding...',
}, el, ctx);

export const mountChainConstructions = (el, ctx) => mountAtlasSection({
  eyebrow: 'CHAIN ENGINEERING ATLAS',
  title: 'Chain Styles & Link Construction Atlas',
  subtitle: '21 documented chain weaves detailing link geometry, articulation, solid/hollow variations, damage risks, and repair limitations.',
  sections: ['Chains'],
  relatedRoute: 'necklaces-chains',
  relatedLabel: 'Chain & Necklace Calculators →',
  placeholder: 'e.g. cable, curb, Figaro, rope, Franco, wheat, Byzantine, snake, omega...',
}, el, ctx);

export const mountClaspsFindings = (el, ctx) => mountAtlasSection({
  eyebrow: 'MECHANISMS & BENCH INSPECTION',
  title: 'Clasps, Findings & Mechanisms Atlas',
  subtitle: '24 clasp, finding, hinge, earring-back, and convertible mechanism profiles with inspection guidance (never date a piece solely by its clasp).',
  sections: ['Clasps & Findings'],
  placeholder: 'e.g. lobster, spring ring, box clasp, trombone, C-clasp, omega back, bail...',
}, el, ctx);

export const mountDecorativeEnameling = (el, ctx) => mountAtlasSection({
  eyebrow: 'BENCH CRAFT & ENAMELING',
  title: 'Decorative, Manufacturing & Enameling Techniques',
  subtitle: '22 decorative and manufacturing techniques (filigree, granulation, milgrain, mokume-gane, niello, lost-wax, laser welding, CAD/SLM) plus 8 dedicated Enameling profiles.',
  sections: ['Techniques', 'Enameling'],
  placeholder: 'e.g. plique-à-jour, cloisonné, guilloché, granulation, filigree, lost-wax...',
}, el, ctx);

// ═══════════════════════════════════════════════════════════════════════════
// 8. INTERACTIVE JEWELRY ANATOMY (10 DIAGRAMS · 50 CLICKABLE HOTSPOTS)
// ═══════════════════════════════════════════════════════════════════════════
function renderAnatomyBackdrop(diagram) {
  const id = diagram.id || '';
  if (id.includes('ring')) {
    return `
      <ellipse cx="260" cy="185" rx="95" ry="95" fill="none" stroke="var(--accent)" stroke-width="14" opacity="0.22"/>
      <ellipse cx="260" cy="185" rx="95" ry="95" fill="none" stroke="var(--accent)" stroke-width="1.6"/>
      <polygon points="215,92 305,92 325,112 260,152 195,112" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.8"/>
      <line x1="215" y1="92" x2="260" y2="152" stroke="var(--accent)" stroke-width="1" opacity="0.55"/>
      <line x1="305" y1="92" x2="260" y2="152" stroke="var(--accent)" stroke-width="1" opacity="0.55"/>
    `;
  }
  if (id.includes('chain') || id.includes('necklace') || id.includes('clasp')) {
    return `
      <path d="M 80 120 Q 260 280 440 120" fill="none" stroke="var(--accent)" stroke-width="5" stroke-dasharray="12 6" opacity="0.5"/>
      <rect x="218" y="196" width="84" height="32" rx="14" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.8"/>
      <circle cx="260" cy="108" r="24" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.6"/>
    `;
  }
  if (id.includes('earring')) {
    return `
      <circle cx="260" cy="110" r="36" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.8"/>
      <line x1="260" y1="146" x2="260" y2="255" stroke="var(--accent)" stroke-width="3"/>
      <ellipse cx="260" cy="240" rx="28" ry="38" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.6"/>
    `;
  }
  return `
    <rect x="95" y="75" width="330" height="190" rx="18" fill="var(--accent-soft)" stroke="var(--accent)" stroke-width="1.6"/>
    <ellipse cx="260" cy="170" rx="115" ry="62" fill="none" stroke="var(--accent)" stroke-width="1.4" stroke-dasharray="5 4"/>
    <polygon points="260,108 320,170 260,232 200,170" fill="none" stroke="var(--accent)" stroke-width="1.4"/>
  `;
}

export function mountJewelryAnatomy(container, ctx) {
  const diagrams = DS.anatomyDiagrams;
  let activeDiagId = diagrams[0]?.id || '';
  let activeHotspotId = diagrams[0]?.hotspots?.[0]?.id || '';

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">INTERACTIVE TECHNICAL ANATOMY · ${diagrams.length} DIAGRAMS · ${diagrams.reduce((a, d) => a + d.hotspots.length, 0)} HOTSPOTS</p>
        <h1>Interactive Jewelry Anatomy</h1>
        <p class="muted">Select any technical anatomy plate and tap numbered hotspots to inspect component terminology, structural function, and bench construction.</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="chip-row" id="an-diags" style="margin-bottom:.75rem">
        ${diagrams.map(d => `<button type="button" class="chip" data-did="${esc(d.id)}" aria-pressed="${d.id === activeDiagId}">${esc(d.title)}</button>`).join('')}
      </div>
      <div class="actions">
        <button type="button" class="btn primary" id="an-copy">Copy Diagram Reference</button>
        <button type="button" class="btn" id="an-reset">Reset</button>
      </div>
    </div>

    <div id="an-body"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function render() {
    $('an-diags').querySelectorAll('button[data-did]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.did === activeDiagId)));
    const diag = diagrams.find(d => d.id === activeDiagId) || diagrams[0];
    if (!diag.hotspots.some(h => h.id === activeHotspotId)) {
      activeHotspotId = diag.hotspots[0]?.id || '';
    }
    const hs = diag.hotspots.find(h => h.id === activeHotspotId) || diag.hotspots[0];

    const W = 520, H = 330;
    const markers = diag.hotspots.map((h, i) => {
      const px = Math.min(W - 22, Math.max(22, h.x * W));
      const py = Math.min(H - 22, Math.max(22, h.y * H));
      const active = h.id === hs.id;
      return `
        <g data-hs="${esc(h.id)}" style="cursor:pointer">
          <circle cx="${px.toFixed(1)}" cy="${py.toFixed(1)}" r="${active ? 15 : 12}" fill="${active ? 'var(--accent)' : 'var(--surface)'}" stroke="var(--accent)" stroke-width="2"/>
          <text x="${px.toFixed(1)}" y="${(py + 4).toFixed(1)}" text-anchor="middle" fill="${active ? 'var(--on-accent)' : 'var(--text)'}" font-size="11" font-weight="800">${i + 1}</text>
        </g>
      `;
    }).join('');

    $('an-body').innerHTML = `
      <div class="grid-2">
        <div class="card">
          <div style="display:flex;justify-content:space-between;gap:.4rem;align-items:baseline;margin-bottom:.3rem">
            <h3 style="margin:0">${esc(diag.title)}</h3>
            <span class="tag accent">${esc(diag.viewType)}</span>
          </div>
          <p class="muted" style="font-size:.83rem;margin:0 0 .5rem">${esc(diag.description)}</p>
          <svg viewBox="0 0 ${W} ${H}" style="width:100%;height:auto;display:block;background:var(--bg);border:1px solid var(--line);border-radius:.7rem" role="img" aria-label="${esc(diag.title)} interactive diagram">
            ${renderAnatomyBackdrop(diag)}
            ${markers}
          </svg>
        </div>

        <div class="card">
          <div class="metric-hero">
            <p class="eyebrow">SELECTED ANATOMY HOTSPOT · ${esc(hs.term)}</p>
            <div class="metric-value" style="font-size:1.3rem">${esc(hs.label)}</div>
            <p class="metric-sub" style="color:var(--text)">${esc(hs.function)}</p>
          </div>
          <p style="margin:0 0 .75rem;font-size:.86rem"><strong>Construction &amp; Bench Notes:</strong> ${esc(hs.construction)}</p>
          <h3 style="margin:0 0 .45rem">All Hotspots in This Plate (${diag.hotspots.length})</h3>
          <div style="display:grid;gap:.35rem">
            ${diag.hotspots.map((h, i) => `
              <button type="button" class="panel" data-hs-btn="${esc(h.id)}" style="text-align:left;cursor:pointer;padding:.5rem .65rem;border:1px solid ${h.id === hs.id ? 'var(--accent)' : 'var(--line)'};color:var(--text)">
                <strong>${i + 1}. ${esc(h.label)}</strong> <span class="muted" style="font-size:.78rem">(${esc(h.term)})</span>
              </button>
            `).join('')}
          </div>
        </div>
      </div>
    `;

    $('an-body').querySelectorAll('[data-hs],[data-hs-btn]').forEach(el => {
      el.onclick = () => { activeHotspotId = el.dataset.hs || el.dataset.hsBtn; render(); };
    });
  }

  $('an-diags').querySelectorAll('button[data-did]').forEach(b => { b.onclick = () => { activeDiagId = b.dataset.did; render(); }; });
  $('an-copy').onclick = () => {
    const diag = diagrams.find(d => d.id === activeDiagId) || diagrams[0];
    ctx.copyText(`MineralAtlas Jewelry Anatomy — ${diag.title}\n` + diag.hotspots.map((h, i) => `${i + 1}. ${h.label} (${h.term}): ${h.function} | ${h.construction}`).join('\n'), 'Anatomy plate copied');
  };
  $('an-reset').onclick = () => { activeDiagId = diagrams[0]?.id || ''; activeHotspotId = diagrams[0]?.hotspots?.[0]?.id || ''; render(); ctx.showToast('Anatomy viewer reset'); };

  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 9. PROFESSIONAL JEWELRY DESCRIPTION BUILDER
// ═══════════════════════════════════════════════════════════════════════════
export function mountJewelryDescriptionBuilder(container, ctx) {
  let styleId = 'Inventory';
  let rec = defaultDescriptionRecord();

  const field = (k, label, placeholder = '') => `
    <div class="field">
      <label for="jdb-${k}">${esc(label)}</label>
      <input id="jdb-${k}" data-k="${k}" type="text" value="${esc(rec[k])}" placeholder="${esc(placeholder)}">
    </div>
  `;

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">STRUCTURED DOCUMENTATION · OBSERVED VS. MEASURED VS. REPORTED</p>
        <h1>Professional Jewelry Description Builder</h1>
        <p class="muted">Compose structured offline descriptions cleanly separating observed, measured, estimated, reported, and independently verified details without asserting unverified origin or authenticity.</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap">
        <div class="chip-row" id="jdb-styles" role="tablist">
          ${DESCRIPTION_STYLES.map(s => `<button type="button" class="chip" data-st="${s.id}" aria-pressed="${s.id === styleId}">${esc(s.label)}</button>`).join('')}
        </div>
        <div class="actions">
          <button type="button" class="btn primary" id="jdb-copy">Copy Description</button>
          <button type="button" class="btn" id="jdb-reset">Reset</button>
        </div>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <h3 style="margin-top:0">1. Object &amp; Metal Observations</h3>
        <div class="form-grid" style="margin-bottom:.8rem">
          ${field('title', 'Item Title / Lot #', 'e.g. Lot 104 — Vintage Solitaire')}
          ${field('category', 'Object Category')}
          ${field('styleModel', 'Style / Model')}
          ${field('metalFineness', 'Metal & Fineness')}
          ${field('metalVerification', 'Metal Verification Basis')}
          ${field('observedPurityStamps', 'Observed Purity Stamps')}
          ${field('observedSignatures', 'Observed Signatures / Marks')}
          ${field('constructionMethod', 'Construction Method')}
          ${field('settings', 'Settings')}
          ${field('surfaceFinishes', 'Surface Finishes')}
          ${field('platingCoatings', 'Plating / Coatings')}
          ${field('decorativeTechniques', 'Decorative Techniques')}
          ${field('claspsFindings', 'Clasps & Findings')}
          ${field('grossWeightG', 'Measured Gross Weight (g)')}
          ${field('estimatedNetMetalWeightG', 'Estimated Net Metal Weight (g)')}
        </div>

        <h3>2. Gemstone &amp; Condition Observations</h3>
        <div class="form-grid">
          ${field('gemSpeciesVariety', 'Gemstone Species / Variety')}
          ${field('gemOriginStatus', 'Origin / Verification Basis')}
          ${field('gemShapeCut', 'Shape & Cut')}
          ${field('stoneQuantities', 'Stone Quantities')}
          ${field('measurements', 'Measurements (mm)')}
          ${field('weightBasis', 'Weight Basis')}
          ${field('totalGemWeightCt', 'Total Gem Weight (ct)')}
          ${field('condition', 'Condition')}
          ${field('damage', 'Observed Damage')}
          ${field('repairsAlterations', 'Repairs / Alterations')}
          ${field('historicalAssociation', 'Stylistic / Historical Association')}
          ${field('userSuppliedProvenance', 'User-Supplied Provenance (Unverified)', 'Optional reported provenance')}
          ${field('additionalNotes', 'Examiner Notes', 'Optional bench observations')}
        </div>
      </div>

      <div class="card" id="jdb-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastBuilt = { text: '', cautions: [] };

  function render() {
    $('jdb-styles').querySelectorAll('button[data-st]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.st === styleId)));
    lastBuilt = buildProfessionalDescription(rec, styleId);
    $('jdb-output').innerHTML = `
      <div class="metric-hero">
        <p class="eyebrow">STRUCTURED DRAFT PREVIEW</p>
        <div class="metric-value" style="font-size:1.2rem">${esc(DESCRIPTION_STYLES.find(s => s.id === styleId)?.label || styleId)}</div>
        <p class="metric-sub">${lastBuilt.cautions.length} verification caution(s) flagged</p>
      </div>
      ${lastBuilt.cautions.length ? `
        <div class="notice-banner warn" style="font-size:.82rem;margin-bottom:.75rem">
          <strong>Verification Cautions:</strong>
          <ul style="margin:.3rem 0 0;padding-left:1.1rem">${lastBuilt.cautions.map(c => `<li>${esc(c)}</li>`).join('')}</ul>
        </div>
      ` : ''}
      <pre class="telemetry-box">${esc(lastBuilt.text)}</pre>
    `;
  }

  $('jdb-styles').querySelectorAll('button[data-st]').forEach(b => { b.onclick = () => { styleId = b.dataset.st; render(); }; });
  container.querySelectorAll('input[data-k]').forEach(inp => {
    inp.oninput = e => { rec[inp.dataset.k] = e.target.value; render(); };
  });
  $('jdb-copy').onclick = () => ctx.copyText(lastBuilt.text, 'Description draft copied');
  $('jdb-reset').onclick = () => {
    styleId = 'Inventory';
    rec = defaultDescriptionRecord();
    container.querySelectorAll('input[data-k]').forEach(inp => { inp.value = rec[inp.dataset.k]; });
    render();
    ctx.showToast('Description builder reset');
  };

  render();
}
