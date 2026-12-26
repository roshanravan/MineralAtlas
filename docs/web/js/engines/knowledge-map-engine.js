/**
 * MineralAtlas Web — Interactive Knowledge Map & Educational Mind Map Engine
 * Exact read-only port of `KnowledgeMapEngine.kt` + 12 original maps (748 searchable nodes)
 * from `app/src/main/assets/knowledge/knowledge_maps.json` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { KNOWLEDGE_MAPS_DATA } from './wave8-data.js';

export const KNOWLEDGE_AUTHOR = KNOWLEDGE_MAPS_DATA.author || 'Farshid Roshanravan';

export const KNOWLEDGE_MAPS = (KNOWLEDGE_MAPS_DATA.maps || []).map(m => {
  const nodes = m.nodes || [];
  const nodesById = Object.fromEntries(nodes.map(n => [n.id, n]));
  const childrenByParent = {};
  for (const n of nodes) {
    const k = n.parentId ?? '__root__';
    if (!childrenByParent[k]) childrenByParent[k] = [];
    childrenByParent[k].push(n);
  }
  for (const list of Object.values(childrenByParent)) {
    list.sort((a, b) => (a.order ?? 0) - (b.order ?? 0));
  }
  const rootNode = nodes.find(n => n.parentId == null) || nodes[0] || null;
  return {
    ...m,
    nodes,
    nodesById,
    childrenByParent,
    rootNode,
  };
});

export const KNOWLEDGE_MAPS_BY_ID = Object.fromEntries(KNOWLEDGE_MAPS.map(m => [m.id, m]));
export const KNOWLEDGE_MAP_CATEGORIES = ['All', ...[...new Set(KNOWLEDGE_MAPS.map(m => m.category).filter(Boolean))].sort()];
export const TOTAL_KNOWLEDGE_NODES = KNOWLEDGE_MAPS.reduce((acc, m) => acc + m.nodes.length, 0);

function traverse(map, collapsedSet) {
  const out = [];
  function walk(parentKey) {
    const kids = map.childrenByParent[parentKey] || [];
    for (const k of kids) {
      out.push(k);
      if (!collapsedSet.has(k.id)) walk(k.id);
    }
  }
  walk('__root__');
  return out;
}

export function visibleOutlineNodes(map, collapsedIds = new Set(), searchQuery = '') {
  if (!map) return [];
  const q = String(searchQuery ?? '').trim().toLowerCase();
  if (q) {
    const matched = map.nodes.filter(n =>
      (n.label || '').toLowerCase().includes(q)
      || (n.dateRange || '').toLowerCase().includes(q)
    );
    const keepIds = new Set();
    for (const m of matched) {
      let cur = m;
      while (cur) {
        keepIds.add(cur.id);
        cur = cur.parentId ? map.nodesById[cur.parentId] : null;
      }
    }
    return traverse(map, new Set()).filter(n => keepIds.has(n.id));
  }
  return traverse(map, collapsedIds);
}

export function breadcrumbPath(map, nodeId) {
  if (!map) return [];
  const path = [];
  let cur = map.nodesById[nodeId];
  while (cur) {
    path.push(cur);
    cur = cur.parentId ? map.nodesById[cur.parentId] : null;
  }
  return path.reverse();
}

export function relatedNodes(map, nodeId) {
  if (!map) return [];
  const node = map.nodesById[nodeId];
  if (!node) return [];
  const pKey = node.parentId ?? '__root__';
  const siblings = (map.childrenByParent[pKey] || []).filter(n => n.id !== nodeId);
  const children = map.childrenByParent[nodeId] || [];
  return [...children, ...siblings].slice(0, 8);
}

export function searchAcrossMaps(query, limit = 16) {
  const q = String(query ?? '').trim().toLowerCase();
  if (q.length < 2) return [];
  const hits = [];
  for (const map of KNOWLEDGE_MAPS) {
    for (const node of map.nodes) {
      if ((node.label || '').toLowerCase().includes(q) || (node.dateRange || '').toLowerCase().includes(q)) {
        hits.push({ map, node });
        if (hits.length >= limit) return hits;
      }
    }
  }
  return hits;
}

/**
 * Deterministic radial layout coordinates for SVG mind-map visualization of root + depth-1/depth-2 nodes.
 */
export function buildRadialLayout(map, focusNodeId = null) {
  if (!map || !map.rootNode) return { center: null, branches: [] };
  const center = (focusNodeId && map.nodesById[focusNodeId]) || map.rootNode;
  const kids = map.childrenByParent[center.id] || [];
  const n = Math.max(1, kids.length);
  const branches = kids.map((child, i) => {
    const angle = -Math.PI / 2 + (2 * Math.PI * i) / n;
    const grandKids = map.childrenByParent[child.id] || [];
    return {
      node: child,
      angle,
      x: 340 + 185 * Math.cos(angle),
      y: 230 + 145 * Math.sin(angle),
      childCount: grandKids.length,
    };
  });
  return { center, branches };
}
