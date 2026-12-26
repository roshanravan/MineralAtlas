/**
 * MineralAtlas Web — Knowledge Maps & Educational Mind Maps Suite (2 Full-Parity Tools)
 * - Interactive Knowledge Map Explorer (12 original Mermaid maps · 748 searchable nodes · collapsible tree + cross-map search)
 * - Educational Mind Maps (Visual radial SVG diagram viewer & interactive branch explorer)
 */

import {
  KNOWLEDGE_AUTHOR,
  KNOWLEDGE_MAPS,
  KNOWLEDGE_MAPS_BY_ID,
  KNOWLEDGE_MAP_CATEGORIES,
  TOTAL_KNOWLEDGE_NODES,
  visibleOutlineNodes,
  breadcrumbPath,
  relatedNodes,
  searchAcrossMaps,
  buildRadialLayout,
} from '../engines/knowledge-map-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function renderRadialSvg(map, focusNodeId) {
  const { center, branches } = buildRadialLayout(map, focusNodeId);
  if (!center) return '';
  const edges = branches.map(b =>
    `<line x1="340" y1="230" x2="${b.x.toFixed(1)}" y2="${b.y.toFixed(1)}" stroke="var(--line)" stroke-width="2"/>`
  ).join('');
  const nodes = branches.map(b => {
    const lbl = (b.node.label || '').length > 26 ? `${b.node.label.slice(0, 24)}…` : b.node.label;
    return `
      <g data-radial-node="${esc(b.node.id)}" style="cursor:pointer">
        <rect x="${(b.x - 82).toFixed(1)}" y="${(b.y - 18).toFixed(1)}" width="164" height="36" rx="10" fill="var(--surface)" stroke="${b.childCount ? 'var(--accent)' : 'var(--line)'}" stroke-width="${b.childCount ? '1.8' : '1.2'}"/>
        <text x="${b.x.toFixed(1)}" y="${(b.y + 4).toFixed(1)}" text-anchor="middle" font-size="11" font-weight="700" fill="var(--text)">${esc(lbl)}</text>
        ${b.childCount ? `<text x="${(b.x + 70).toFixed(1)}" y="${(b.y - 6).toFixed(1)}" text-anchor="middle" font-size="9" font-weight="800" fill="var(--accent)">+${b.childCount}</text>` : ''}
      </g>
    `;
  }).join('');
  const centerLbl = (center.label || '').length > 24 ? `${center.label.slice(0, 22)}…` : center.label;
  return `
    <svg viewBox="0 0 680 460" style="width:100%;height:auto;display:block;background:var(--bg);border:1px solid var(--line);border-radius:.8rem" role="img" aria-label="Interactive radial mind map diagram for ${esc(map.title)}">
      ${edges}
      ${nodes}
      <g>
        <rect x="248" y="206" width="184" height="48" rx="24" fill="var(--accent)" stroke="var(--accent)"/>
        <text x="340" y="234" text-anchor="middle" font-size="12" font-weight="800" fill="var(--on-accent)">${esc(centerLbl)}</text>
      </g>
    </svg>
  `;
}

// ── 1. Interactive Knowledge Map Explorer (12 Maps · 748 Nodes) ─────────────
export function mountKnowledgeMapExplorer(container, ctx) {
  let category = 'All';
  let mapId = KNOWLEDGE_MAPS[0]?.id || '';
  let localQuery = '';
  let globalQuery = '';
  let collapsedIds = new Set();
  let selectedNodeId = KNOWLEDGE_MAPS[0]?.rootNode?.id || null;

  function render() {
    const filteredMaps = category === 'All' ? KNOWLEDGE_MAPS : KNOWLEDGE_MAPS.filter(m => m.category === category);
    const activeMap = KNOWLEDGE_MAPS_BY_ID[mapId] || filteredMaps[0] || KNOWLEDGE_MAPS[0];
    if (!selectedNodeId || !activeMap.nodesById[selectedNodeId]) selectedNodeId = activeMap.rootNode?.id || null;
    const outline = visibleOutlineNodes(activeMap, collapsedIds, localQuery);
    const selectedNode = selectedNodeId ? activeMap.nodesById[selectedNodeId] : activeMap.rootNode;
    const crumb = selectedNode ? breadcrumbPath(activeMap, selectedNode.id) : [];
    const related = selectedNode ? relatedNodes(activeMap, selectedNode.id) : [];
    const globalHits = globalQuery.trim().length >= 2 ? searchAcrossMaps(globalQuery, 14) : [];

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Knowledge Graph Explorer · ${KNOWLEDGE_MAPS.length} Maps · ${TOTAL_KNOWLEDGE_NODES} Nodes · ${esc(KNOWLEDGE_AUTHOR)}</p>
          <h1>Interactive Knowledge Map Explorer</h1>
          <p class="muted">Explore all ${KNOWLEDGE_MAPS.length} original Mermaid mind maps &amp; timelines (${TOTAL_KNOWLEDGE_NODES} searchable nodes) with collapsible branches, breadcrumb navigation, and cross-map search.</p>
        </div>
        <div class="actions">
          <a class="btn-sm" href="#pub-mind-maps">Visual Mind Maps View →</a>
          <button type="button" class="btn-sm primary" id="km-copy">Copy Outline</button>
          <button type="button" class="btn-sm" id="km-reset">Reset</button>
        </div>
      </div>

      <section class="card" style="margin-bottom:1rem">
        <div class="grid-3">
          <div class="field">
            <label for="km-gsearch">Cross-Map Search (all ${TOTAL_KNOWLEDGE_NODES} nodes)</label>
            <input type="search" id="km-gsearch" value="${esc(globalQuery)}" placeholder="Search across all 12 maps (e.g., Pigeon, Muzo, Art Deco)…">
          </div>
          <div class="field">
            <label for="km-cat">Category</label>
            <select id="km-cat">${KNOWLEDGE_MAP_CATEGORIES.map(c => `<option value="${esc(c)}" ${c === category ? 'selected' : ''}>${esc(c)}</option>`).join('')}</select>
          </div>
          <div class="field">
            <label for="km-map">Active Map (${filteredMaps.length} shown)</label>
            <select id="km-map">${filteredMaps.map(m => `<option value="${esc(m.id)}" ${m.id === activeMap.id ? 'selected' : ''}>${esc(m.title)} (${m.nodes.length} nodes · ${esc(m.diagramType)})</option>`).join('')}</select>
          </div>
        </div>
        ${globalHits.length ? `
          <div class="source-box" style="margin-top:.65rem">
            <strong>Cross-Map Matches (${globalHits.length}):</strong>
            <div class="actions" style="margin-top:.4rem">
              ${globalHits.map((h, i) => `<button type="button" class="btn-sm" data-ghit="${i}">${esc(h.node.label)} <span class="muted">(${esc(h.map.title)})</span></button>`).join('')}
            </div>
          </div>
        ` : ''}
      </section>

      <div class="grid-2">
        <section class="card">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:.5rem;flex-wrap:wrap;margin-bottom:.6rem">
            <h2 style="margin:0">${esc(activeMap.title)}</h2>
            <div class="actions">
              <button type="button" class="btn-sm" id="km-expand">Expand All</button>
              <button type="button" class="btn-sm" id="km-collapse">Collapse L1</button>
            </div>
          </div>
          <div class="field" style="margin-bottom:.6rem">
            <label for="km-lsearch">Filter nodes inside this map (${outline.length} / ${activeMap.nodes.length} visible)</label>
            <input type="search" id="km-lsearch" value="${esc(localQuery)}" placeholder="Filter current map…">
          </div>
          <div class="picker-list" style="max-height:520px">
            ${outline.map(n => {
              const kids = activeMap.childrenByParent[n.id] || [];
              const isCol = collapsedIds.has(n.id);
              const isSel = selectedNode && n.id === selectedNode.id;
              return `
                <div class="picker-row ${isSel ? 'is-selected' : ''}" style="margin-left:${Math.min(n.depth * 14, 70)}px">
                  ${kids.length ? `<button type="button" data-toggle="${esc(n.id)}" aria-label="Toggle branch" style="border:0;background:none;color:var(--accent);cursor:pointer;font-weight:800;padding:0 .3rem">${isCol ? '▸' : '▾'}</button>` : '<span style="width:18px;display:inline-block;text-align:center;color:var(--muted)">·</span>'}
                  <button type="button" class="picker-row-main" data-node="${esc(n.id)}">
                    <span style="font-weight:${n.depth <= 1 ? '700' : '500'}">${esc(n.label)}</span>
                    ${n.dateRange ? ` <span class="pill">${esc(n.dateRange)}</span>` : ''}
                  </button>
                  ${kids.length ? `<span class="muted" style="font-size:.74rem">${kids.length}</span>` : ''}
                </div>
              `;
            }).join('')}
          </div>
        </section>

        <section class="card">
          <h2>Node Inspector &amp; Context</h2>
          ${selectedNode ? `
            <div class="muted" style="font-size:.82rem;margin-bottom:.4rem">${crumb.map(c => esc(c.label)).join(' → ')}</div>
            <h3 style="font-size:1.18rem;margin:.2rem 0 .45rem">${esc(selectedNode.label)}</h3>
            <div class="actions" style="margin-bottom:.75rem">
              <span class="pill">Depth ${selectedNode.depth}</span>
              <span class="pill">${esc(activeMap.diagramType)}</span>
              ${selectedNode.dateRange ? `<span class="pill">${esc(selectedNode.dateRange)}</span>` : ''}
            </div>
            <div class="source-box" style="margin-top:0">
              <div><strong>Map Summary:</strong> ${esc(activeMap.summary)}</div>
              <div style="margin-top:.35rem"><strong>Source Repository:</strong> <a href="${esc(activeMap.url)}" target="_blank" rel="noopener noreferrer">${esc(activeMap.repo)} ↗</a></div>
              <div class="muted" style="margin-top:.25rem">${esc(activeMap.licenseNote)}</div>
            </div>
            ${related.length ? `
              <h3 style="margin-top:.9rem">Child &amp; Sibling Nodes</h3>
              <div class="actions">
                ${related.map(r => `<button type="button" class="btn-sm" data-node="${esc(r.id)}">${esc(r.label)}</button>`).join('')}
              </div>
            ` : ''}
          ` : ''}
        </section>
      </div>
    `;

    const bindInput = (id, setter) => {
      const el = container.querySelector(`#${id}`);
      el?.addEventListener('input', e => {
        setter(e.target.value);
        const pos = e.target.selectionStart;
        render();
        const next = container.querySelector(`#${id}`);
        if (next) { next.focus(); next.setSelectionRange(pos, pos); }
      });
    };
    bindInput('km-gsearch', v => { globalQuery = v; });
    bindInput('km-lsearch', v => { localQuery = v; });
    container.querySelector('#km-cat')?.addEventListener('change', e => {
      category = e.target.value;
      const list = category === 'All' ? KNOWLEDGE_MAPS : KNOWLEDGE_MAPS.filter(m => m.category === category);
      if (list.length) { mapId = list[0].id; collapsedIds = new Set(); selectedNodeId = list[0].rootNode?.id || null; }
      render();
    });
    container.querySelector('#km-map')?.addEventListener('change', e => {
      mapId = e.target.value;
      collapsedIds = new Set();
      selectedNodeId = KNOWLEDGE_MAPS_BY_ID[mapId]?.rootNode?.id || null;
      render();
    });
    container.querySelectorAll('[data-ghit]').forEach(b => b.addEventListener('click', () => {
      const h = globalHits[Number(b.getAttribute('data-ghit'))];
      if (!h) return;
      category = 'All';
      mapId = h.map.id;
      collapsedIds = new Set();
      selectedNodeId = h.node.id;
      render();
    }));
    container.querySelectorAll('[data-toggle]').forEach(b => b.addEventListener('click', () => {
      const id = b.getAttribute('data-toggle');
      if (collapsedIds.has(id)) collapsedIds.delete(id);
      else collapsedIds.add(id);
      render();
    }));
    container.querySelectorAll('[data-node]').forEach(b => b.addEventListener('click', () => {
      selectedNodeId = b.getAttribute('data-node');
      render();
    }));
    container.querySelector('#km-expand')?.addEventListener('click', () => { collapsedIds = new Set(); render(); });
    container.querySelector('#km-collapse')?.addEventListener('click', () => {
      collapsedIds = new Set(activeMap.nodes.filter(n => n.depth === 1).map(n => n.id));
      render();
    });
    container.querySelector('#km-copy')?.addEventListener('click', () => {
      const text = `${activeMap.title} (${activeMap.url})\n` + outline.map(n => `${'  '.repeat(n.depth)}- ${n.label}${n.dateRange ? ` (${n.dateRange})` : ''}`).join('\n');
      ctx.copyText(text, 'Knowledge map outline copied');
    });
    container.querySelector('#km-reset')?.addEventListener('click', () => {
      category = 'All';
      mapId = KNOWLEDGE_MAPS[0]?.id || '';
      localQuery = '';
      globalQuery = '';
      collapsedIds = new Set();
      selectedNodeId = KNOWLEDGE_MAPS[0]?.rootNode?.id || null;
      render();
    });
  }

  render();
  return () => {};
}

// ── 2. Educational Mind Maps (Visual Radial SVG + Branch Explorer) ──────────
export function mountEducationalMindMaps(container, ctx) {
  let mapId = KNOWLEDGE_MAPS[0]?.id || '';
  let focusNodeId = KNOWLEDGE_MAPS[0]?.rootNode?.id || null;

  function render() {
    const activeMap = KNOWLEDGE_MAPS_BY_ID[mapId] || KNOWLEDGE_MAPS[0];
    if (!focusNodeId || !activeMap.nodesById[focusNodeId]) focusNodeId = activeMap.rootNode?.id || null;
    const focusNode = activeMap.nodesById[focusNodeId] || activeMap.rootNode;
    const crumb = focusNode ? breadcrumbPath(activeMap, focusNode.id) : [];
    const children = activeMap.childrenByParent[focusNode?.id] || [];

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <p class="eyebrow">Visual Educational Diagrams · ${KNOWLEDGE_MAPS.length} Maps &amp; Timelines</p>
          <h1>Educational Mind Maps</h1>
          <p class="muted">Click any branch node in the interactive radial diagram to drill down into sub-topics, or jump back up via breadcrumbs.</p>
        </div>
        <div class="actions">
          <a class="btn-sm" href="#maps-explorer">Full Tree Explorer →</a>
          <button type="button" class="btn-sm primary" id="emm-copy">Copy Branch</button>
          <button type="button" class="btn-sm" id="emm-reset">Reset</button>
        </div>
      </div>

      <section class="card" style="margin-bottom:1rem">
        <div class="actions">
          ${KNOWLEDGE_MAPS.map(m => `<button type="button" class="btn-sm ${m.id === activeMap.id ? 'primary' : ''}" data-emap="${esc(m.id)}" style="white-space:normal;text-align:left;max-width:100%">${esc(m.title)}</button>`).join('')}
        </div>
      </section>

      <section class="card">
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:.5rem;margin-bottom:.65rem">
          <div class="actions">
            ${crumb.map((c, idx) => `<button type="button" class="btn-sm ${idx === crumb.length - 1 ? 'primary' : ''}" data-focus="${esc(c.id)}">${esc(c.label)}</button>`).join('<span class="muted">→</span>')}
          </div>
          <a class="btn-sm" href="${esc(activeMap.url)}" target="_blank" rel="noopener noreferrer">Open Repo ↗</a>
        </div>

        ${renderRadialSvg(activeMap, focusNode?.id)}

        <div class="source-box" style="margin-top:.85rem">
          <strong>${esc(activeMap.title)}</strong> (${esc(activeMap.category)} · ${activeMap.nodes.length} nodes)
          <p class="muted" style="margin:.25rem 0 0">${esc(activeMap.summary)}</p>
        </div>
      </section>
    `;

    container.querySelectorAll('[data-emap]').forEach(b => b.addEventListener('click', () => {
      mapId = b.getAttribute('data-emap');
      focusNodeId = KNOWLEDGE_MAPS_BY_ID[mapId]?.rootNode?.id || null;
      render();
    }));
    container.querySelectorAll('[data-focus]').forEach(b => b.addEventListener('click', () => {
      focusNodeId = b.getAttribute('data-focus');
      render();
    }));
    container.querySelectorAll('[data-radial-node]').forEach(g => g.addEventListener('click', () => {
      const nextId = g.getAttribute('data-radial-node');
      if ((activeMap.childrenByParent[nextId] || []).length > 0) {
        focusNodeId = nextId;
        render();
      } else {
        ctx.showToast(`Leaf node: ${activeMap.nodesById[nextId]?.label || ''}`);
      }
    }));
    container.querySelector('#emm-copy')?.addEventListener('click', () => {
      const text = `${activeMap.title} — ${crumb.map(c => c.label).join(' → ')}\n` + children.map(c => `• ${c.label}`).join('\n');
      ctx.copyText(text, 'Mind map branch copied');
    });
    container.querySelector('#emm-reset')?.addEventListener('click', () => {
      focusNodeId = activeMap.rootNode?.id || null;
      render();
    });
  }

  render();
  return () => {};
}
