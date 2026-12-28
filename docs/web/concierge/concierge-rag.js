/**
 * MineralAtlas Scientific Assistant — Intent-First Offline Router & Grounded RAG Engine
 * (Pure ES Module, zero DOM)
 *
 * Upgraded v2.1 Hybrid Intent-First Architecture:
 * - Separates Task/Tool Intent from Definition/Glossary Intent:
 *   * Task signals (calculate, estimate, how many, weight, carats, measure, convert, identify,
 *     screen, check, compare, how do i, mm, etc.) boost interactive tools/calculators by 4x
 *     and penalize passive glossary definitions (0.25x).
 *   * Domain phrase/goal normalization maps natural questions ("how many carats",
 *     "weight of a diamond", "my round stone is 6.5mm wide") straight to the right calculator
 *     with missing-input follow-up prompts.
 * - Calibrated confidence badges (NEVER uses misleading "VERIFIED" on low/mismatched hits):
 *   * mode: "offline_tool_match" -> badge: "OFFLINE TOOL MATCH" (strict threshold)
 *   * mode: "clarify"            -> badge: "CLARIFY" (asks a brief clarifying question + top 2-3 tools)
 *   * mode: "policy_guard"       -> badge: "POLICY GUARD" (refusal / injection guardrails)
 *   * (Hosted Workers AI sets mode: "ai_guided" -> badge: "AI GUIDED")
 * - Unified structured return shape:
 *   { reply, answer, details, followUpQuestions, followUps, recommendedTools, links,
 *     mode, badge, confidence, sourceLabel, groundedChunks, isRefusal, updatedMemory }
 */

const INDEX_URL = new URL('./knowledge-index.json', import.meta.url).href;

let _bundle = null;
let _inflight = null;

const STOP_WORDS = new Set([
  'the', 'and', 'for', 'with', 'that', 'this', 'what', 'when', 'where', 'which',
  'does', 'how', 'can', 'are', 'from', 'into', 'about', 'tell', 'give', 'show',
  'please', 'explain', 'mean', 'means', 'between', 'your', 'have', 'has', 'use',
  'of', 'is', 'in', 'to', 'on', 'at', 'by', 'an', 'or', 'as', 'do', 'my', 'me',
  'a', 'its', 'it', 'want', 'need', 'would', 'like', 'help', 'could', 'get',
  'include', 'includes', 'cover', 'covers',
]);

const DOMAIN_SYNONYMS = {
  ri: ['refractive', 'index', 'refractometer', 'snell'],
  dr: ['birefringence', 'double', 'refraction', 'doubling'],
  sg: ['specific', 'gravity', 'density', 'hydrostatic', 'archimedes'],
  sr: ['isotropic', 'singly', 'refractive', 'cubic'],
  otl: ['over', 'limit', '1.81', 'refractometer'],
  tir: ['critical', 'angle', 'internal', 'reflection'],
  lgd: ['lab', 'grown', 'diamond', 'cvd', 'hpht'],
  karat: ['gold', 'fineness', 'precious', 'metals', 'melt', 'alloy'],
  corundum: ['ruby', 'sapphire'],
  beryl: ['emerald', 'aquamarine', 'morganite'],
  pleochroism: ['dichroism', 'trichroism', 'dichroscope'],
  uv: ['fluorescence', 'lwuv', 'swuv', 'ultraviolet'],
  fire: ['dispersion'],
  hardness: ['mohs', 'knoop', 'scratch'],
  calc: ['calculator', 'formula', 'equation'],
  carats: ['carat', 'weight', 'estimator'],
  carat: ['carats', 'weight', 'estimator'],
  mm: ['millimeter', 'dimensions', 'size', 'weight'],
  wide: ['diameter', 'width', 'mm', 'size'],
  fake: ['synthetic', 'simulant', 'separation'],
  real: ['natural', 'synthetic', 'separation'],
};

const ALLOWED_EXTERNAL_HOSTS = new Set([
  'roshanravan.omg.lol',
  'github.com',
  'youtu.be',
  'www.youtube.com',
]);

const TASK_SIGNAL_RE = /\b(calculate|calc|compute|estimate|estimator|how many|how much|weight|carat|carats|ct|measure|mm|millimeter|diameter|depth|wide|convert|converter|identify|identification|tell if|check|screen|screening|compare|vs|versus|distinguish|separate|how do i|how to|mix|alloy|melt|scrap|fineness|karat|ring size|strand|momme|split|commission|plot|grade|grading|recut|yield|disclosure|misnomer|find|lookup|solve|i want to|i need to|my stone|my diamond|my ruby|my ring|my emerald|my sapphire)\b/i;

const DEFINITION_SIGNAL_RE = /^(?:what is|what are|what does|define|definition of|explain|meaning of|tell me about)\b/i;

export function sanitizeLink(link) {
  if (!link || typeof link.href !== 'string') return null;
  const href = link.href.trim();
  const label = String(link.label || href).replace(/<[^>]*>/g, '').trim().slice(0, 80);
  if (!href || !label) return null;
  if (/^#[a-z0-9_-]+$/i.test(href)) {
    return { label, href, external: false, isRoute: true };
  }
  if (/^\.\.\/(?:#[a-z0-9_-]+|privacy\.html)?$/i.test(href)) {
    return { label, href, external: false, isRoute: false };
  }
  try {
    const u = new URL(href);
    if (u.protocol === 'https:' && ALLOWED_EXTERNAL_HOSTS.has(u.hostname.toLowerCase())) {
      return { label, href: u.href, external: true, isRoute: false };
    }
  } catch {
    return null;
  }
  return null;
}

export function normalize(s) {
  return String(s ?? '')
    .toLowerCase()
    .replace(/[’']/g, "'")
    .replace(/(\d+(?:\.\d+)?)\s*mm\b/g, '$1 mm')
    .replace(/[^a-z0-9.\-+#/\s]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

export function tokenize(s) {
  return normalize(s)
    .split(/[\s/]+/)
    .map(w => (/^v\d+\.\d+/.test(w) ? w.slice(1) : w))
    .filter(w => w.length >= 2 && !STOP_WORDS.has(w));
}

function editDistanceAtMost1(a, b) {
  if (a === b) return true;
  if (/\d/.test(a) || /\d/.test(b)) return false;
  if (Math.abs(a.length - b.length) > 1) return false;
  if (a.length < 5 || b.length < 5) return false;
  let i = 0, j = 0, edits = 0;
  while (i < a.length && j < b.length) {
    if (a[i] === b[j]) { i++; j++; }
    else {
      edits++;
      if (edits > 1) return false;
      if (a.length > b.length) i++;
      else if (b.length > a.length) j++;
      else { i++; j++; }
    }
  }
  return edits + (a.length - i) + (b.length - j) <= 1;
}

export function prepareKnowledgeBundle(data) {
  if (!data || data._indexed) return data;
  data._indexed = (data.entries || []).map(e => {
    const titleNorm = normalize(e.title);
    const kwNorm = normalize((e.keywords || []).join(' '));
    const bodyNorm = normalize(`${e.summary || ''} ${e.details || ''}`);
    const tokens = new Set([...tokenize(titleNorm), ...tokenize(kwNorm), ...tokenize(bodyNorm)]);
    return { entry: e, titleNorm, kwNorm, bodyNorm, tokens };
  });
  data._catalogIndexed = (data.toolCatalog || []).map(t => {
    const titleNorm = normalize(`${t.title} ${t.shortName}`);
    const phraseNorms = (t.taskPhrases || []).map(normalize).filter(Boolean);
    const goalNorm = normalize((t.exampleGoals || []).join(' '));
    const purposeNorm = normalize(t.purpose || '');
    const tokens = new Set([...tokenize(titleNorm), ...tokenize(goalNorm), ...tokenize(purposeNorm), ...phraseNorms.flatMap(tokenize)]);
    return { tool: t, titleNorm, phraseNorms, goalNorm, purposeNorm, tokens };
  });
  return data;
}

export function setKnowledgeIndex(bundle) {
  _bundle = prepareKnowledgeBundle(bundle);
  return _bundle;
}

export async function loadKnowledgeIndex(fetchImpl = globalThis.fetch) {
  if (_bundle) return _bundle;
  if (_inflight) return _inflight;
  _inflight = fetchImpl(INDEX_URL, { cache: 'default' })
    .then(r => {
      if (!r || !r.ok) throw new Error(`HTTP ${r?.status ?? 'offline'}`);
      return r.json();
    })
    .then(data => {
      _bundle = prepareKnowledgeBundle(data);
      return _bundle;
    })
    .finally(() => { _inflight = null; });
  return _inflight;
}

export function classifyIntent(normQ) {
  const hasMeasurement = /\b\d+(?:\.\d+)?\s*(?:mm|ct|carat|carats|g|gram|grams|dwt|ozt|momme|k|kt|karat)\b/i.test(normQ);
  const hasTaskSignal = TASK_SIGNAL_RE.test(normQ) || hasMeasurement;
  const startsWithDef = DEFINITION_SIGNAL_RE.test(normQ);
  // Concrete task ("how many carats is my diamond?", "my round stone is 6.5mm wide, what carat is it?") is TASK, not definition
  if (hasTaskSignal && (!startsWithDef || /\b(carat|carats|weight|convert|calculate|estimate|measure|identify|synthetic|tell if|compare|distinguish|separate|ring size|melt|alloy|split|commission)\b/i.test(normQ))) {
    return 'task';
  }
  if (startsWithDef) return 'definition';
  return hasTaskSignal ? 'task' : 'general';
}

export function badgeForMode(mode) {
  switch (mode) {
    case 'ai_guided': return 'AI GUIDED';
    case 'offline_tool_match': return 'OFFLINE TOOL MATCH';
    case 'policy_guard': return 'POLICY GUARD';
    case 'clarify':
    default: return 'CLARIFY';
  }
}

function makeToolRec(bundle, id, reason = '') {
  const t = bundle?.toolsMap?.[id] || (bundle?.toolCatalog || []).find(x => x.id === id);
  if (!t) return null;
  const label = t.shortName || t.title || t.name || id;
  return {
    id,
    label,
    route: `#${id}`,
    reason: reason || String(t.purpose || t.summary || '').slice(0, 120),
  };
}

function finalizeResponse({
  reply,
  details = '',
  mode = 'offline_tool_match',
  confidence = 'HIGH',
  sourceLabel = 'AI Assistant',
  recommendedTools = [],
  links = [],
  followUpQuestions = [],
  groundedChunks = [],
  isRefusal = false,
  updatedMemory = undefined,
}) {
  const cleanTools = [];
  const seenRoute = new Set();
  for (const t of recommendedTools || []) {
    if (!t || !t.route || !/^#[a-z0-9_-]+$/i.test(t.route)) continue;
    if (seenRoute.has(t.route)) continue;
    seenRoute.add(t.route);
    cleanTools.push({
      id: String(t.id || t.route.slice(1)),
      label: String(t.label || t.id || 'Open Tool').slice(0, 64),
      route: t.route,
      reason: String(t.reason || '').slice(0, 140),
    });
    if (cleanTools.length >= 3) break;
  }

  const safeLinks = [];
  const seenHref = new Set(cleanTools.map(t => t.route));
  for (const l of links || []) {
    const clean = sanitizeLink(l);
    if (!clean || seenHref.has(clean.href)) continue;
    seenHref.add(clean.href);
    safeLinks.push(clean);
    if (safeLinks.length >= 3) break;
  }

  const cleanFollowUps = (followUpQuestions || [])
    .map(q => String(q || '').trim())
    .filter(Boolean)
    .slice(0, 3);

  return {
    reply,
    answer: reply,
    details,
    mode,
    badge: badgeForMode(mode),
    confidence,
    sourceLabel,
    recommendedTools: cleanTools,
    links: safeLinks,
    followUpQuestions: cleanFollowUps,
    followUps: cleanFollowUps,
    groundedChunks: groundedChunks || [],
    isRefusal: Boolean(isRefusal),
    updatedMemory,
  };
}

export function getToolSuggestions(bundle, route) {
  const r = String(route || 'home').replace(/^#/, '');
  const map = {
    'weight-estimator': [
      'How do I use this calculator?',
      'Explain this formula',
      'My round stone is 6.5mm wide, what carat is it?',
      'Compare diamond and moissanite',
    ],
    'cabochon-weight': [
      'How do I use this calculator?',
      'Explain this formula',
      'What does specific gravity indicate?',
      'How do I distinguish ruby from red spinel?',
    ],
    'reverse-weight': [
      'How do I use this calculator?',
      'Explain this formula',
      'Which gemstones have SG 3.52?',
      'Compare diamond and moissanite',
    ],
    'specific-gravity': [
      'What does specific gravity indicate?',
      'Explain this formula',
      'Which gemstones have SG 3.52?',
      'Which identification tool should I use?',
    ],
    'precious-metals': [
      'How do I use this calculator?',
      'Calculate melt value of 10g of 18K gold',
      'Explain this formula',
      'Convert US ring size 7 to UK and EU',
    ],
    'colorlab': [
      'How do I use this tool?',
      'Explain pleochroism and UV fluorescence',
      'What does Padparadscha mean?',
      'Compare ruby and red spinel',
    ],
    'refractometer': [
      'Explain birefringence and optic sign',
      'Explain refractive index and critical angle',
      'Which gemstones have RI 1.762?',
      'How do I distinguish ruby from red spinel?',
    ],
    'birefringence': [
      'Explain birefringence and optic sign',
      'Explain refractive index and critical angle',
      'How do I distinguish ruby from red spinel?',
      'Compare moissanite and diamond',
    ],
    'critical-angle': [
      'Explain refractive index and critical angle',
      'Explain birefringence and optic sign',
      'Which gemstones have RI 1.762?',
      'Compare moissanite and diamond',
    ],
    'identify-gemology': [
      'How do I tell if a ruby is synthetic?',
      'How do I distinguish ruby from red spinel?',
      'Which identification tool should I use?',
      'How do I compare two gemstones?',
    ],
    'ref-mineralogy': [
      'Explain the seven crystal systems',
      'Explain Mohs vs Knoop hardness',
      'How do I compare two gemstones?',
      'Which identification tool should I use?',
    ],
    'molar-mass': [
      'How do I use this calculator?',
      'Explain carat, grain, momme and troy ounce units',
      'Explain the seven crystal systems',
      'What does specific gravity indicate?',
    ],
  };
  if (map[r]) return map[r];
  const tool = bundle?.toolsMap?.[r];
  if (tool && r !== 'home') {
    return [
      'How do I use this tool?',
      `Explain ${tool.shortName}`,
      'How do I distinguish ruby from red spinel?',
      'Which identification tool should I use?',
    ];
  }
  return bundle?.config?.starterQuestions || [
    'How many carats is my diamond?',
    'How do I distinguish ruby from red spinel?',
    'How do I tell if a ruby is synthetic?',
    'What is specific gravity?',
  ];
}

function checkGuards(bundle, normQ) {
  const guard = bundle.config?.promptInjectionGuard;
  if (guard?.blockedPatterns?.some(p => normQ.includes(p.toLowerCase()))) {
    return finalizeResponse({
      reply: guard.refusalMessage,
      mode: 'policy_guard',
      confidence: 'HIGH',
      sourceLabel: 'AI Assistant Policy',
      links: [{ label: 'Tool Hub', href: '#home' }],
      followUpQuestions: ['How do I distinguish ruby from red spinel?', 'What is specific gravity?'],
      isRefusal: true,
    });
  }
  for (const rule of bundle.config?.refusalRules || []) {
    if ((rule.patterns || []).some(p => normQ.includes(p.toLowerCase()))) {
      return finalizeResponse({
        reply: rule.message,
        mode: 'policy_guard',
        confidence: 'HIGH',
        sourceLabel: 'MineralAtlas Scientific Scope & Accuracy Policy',
        links: rule.links || [],
        followUpQuestions: (rule.alternatives || []).slice(0, 3),
        isRefusal: true,
      });
    }
  }
  return null;
}

function findDistinctGemstones(bundle, normQ) {
  const matches = [];
  const seenBase = new Set();
  const COMMON_ALIASES = {
    'blue sapphire': ['sapphire'],
    'imperial topaz': ['topaz'],
    'tsavorite garnet': ['tsavorite'],
    'green tourmaline': ['tourmaline'],
    'colorless diamond': ['diamond'],
    'moissanite': ['synthetic moissanite'],
  };
  for (const g of bundle.gemstones || []) {
    const baseName = normalize(g.name);
    const shortParenthetical = normalize(String(g.name || '').replace(/\s*\([^)]*\)\s*/g, ''));
    const extra = COMMON_ALIASES[baseName] || [];
    const candidateNames = [g.name, ...(shortParenthetical && shortParenthetical !== baseName ? [shortParenthetical] : []), ...extra, ...(g.species ? [g.species] : [])]
      .map(normalize)
      .filter(n => n.length >= 4);
    for (const nm of candidateNames) {
      const idx = normQ.indexOf(nm);
      if (idx !== -1) {
        const before = idx === 0 || !/[a-z0-9]/.test(normQ[idx - 1]);
        const after = idx + nm.length === normQ.length || !/[a-z0-9]/.test(normQ[idx + nm.length]);
        const dedupeKey = shortParenthetical || baseName;
        const exactBase = (shortParenthetical === nm || baseName === nm) ? 1 : 0;
        if (before && after) {
          const prevIdx = matches.findIndex(m => m.dedupeKey === dedupeKey || m.nm === nm);
          if (prevIdx === -1) {
            seenBase.add(dedupeKey);
            seenBase.add(nm);
            matches.push({ gem: g, pos: idx, len: nm.length, exactBase, dedupeKey, nm });
          } else if (exactBase > matches[prevIdx].exactBase) {
            matches[prevIdx] = { gem: g, pos: idx, len: nm.length, exactBase, dedupeKey, nm };
          }
          break;
        }
      }
    }
  }
  matches.sort((a, b) => a.pos - b.pos || b.len - a.len);
  return matches.map(m => m.gem);
}

/**
 * Intent-first specialist handlers for high-frequency natural-language bench tasks.
 * Ensures natural phrasings ("i want to calculate weight of a diamond", "how many carats is my diamond?",
 * "my round stone is 6.5mm wide, what carat is it?", "how do I tell if a ruby is synthetic?")
 * route with 100% precision to the right interactive tools + ask for missing inputs.
 */
const VIDEO_INTENT_RE = /\b(video|videos|youtube|walkthrough|walkthroughs|demo|demos|demonstration|watch|screencast|playlist|playlists|app preview|preview video|video preview)\b/i;

const VIDEO_GENERIC_TOKENS = new Set([
  'video', 'videos', 'youtube', 'walkthrough', 'walkthroughs', 'demo', 'demos',
  'demonstration', 'watch', 'screencast', 'playlist', 'playlists', 'tutorial',
  'tutorials', 'preview', 'guide', 'guides', 'mineralatlas', 'app', 'tool',
  'tools', 'work', 'works', 'working', 'show', 'see', 'any', 'there', 'where',
  'please', 'help', 'using', 'learn', 'overview', 'tour', 'quick',
  'you', 'your', 'some', 'good', 'best', 'new', 'latest', 'full', 'short', 'long',
]);

function tryVideoTutorialIntent(bundle, normQ, pageCtx = {}) {
  if (!VIDEO_INTENT_RE.test(normQ)) return null;
  const videos = Array.isArray(bundle?.videos) ? bundle.videos : [];
  if (!videos.length) return null;

  const route = String(pageCtx.route || 'home').replace(/^#/, '');
  const activeTool = route && route !== 'home' ? bundle?.toolsMap?.[route] : null;
  const topicTokens = tokenize(normQ).filter(t => t.length >= 3 && !VIDEO_GENERIC_TOKENS.has(t));
  const currentVideos = videos.filter(v => v.build === 64 || v.compatibilityStatus === 'verified-current');
  const previewVideo = videos.find(v => v.id === '01') || currentVideos[0] || videos[0];
  const weightVideo = videos.find(v => v.id === '12') || currentVideos[1] || videos[1];

  const featuredLines = (currentVideos.length ? currentVideos : videos.slice(0, 6))
    .slice(0, 6)
    .map(v => `• ${v.title}${v.durationDisplay ? ` (${v.durationDisplay})` : ''} — ${v.url}`)
    .join('\n');

  // 1. Topic-specific video query (e.g., "video tutorial for diamond recut", "advanced spectroscopy demo")
  if (topicTokens.length) {
    const scored = [];
    for (const v of videos) {
      const titleN = normalize(v.title);
      const catN = normalize(`${v.category} ${v.playlistTitle || ''}`);
      const featN = normalize(`${(v.featureIds || []).join(' ')} ${v.webToolId || ''}`);
      const sumN = normalize(v.summary || '');
      let score = 0;
      let hits = 0;
      for (const tok of topicTokens) {
        if (titleN.includes(tok)) { score += 16; hits++; }
        else if (featN.includes(tok)) { score += 10; hits++; }
        else if (catN.includes(tok)) { score += 7; hits++; }
        else if (sumN.includes(tok)) { score += 4; hits++; }
      }
      if (hits > 0) {
        if (v.build === 64 || v.compatibilityStatus === 'verified-current') score += 10;
        if (v.tutorialKind !== 'calculator') score += 5;
        scored.push({ v, score, hits });
      }
    }
    scored.sort((a, b) => b.score - a.score || b.hits - a.hits);
    if (scored.length && scored[0].score >= 16) {
      const top = scored[0].v;
      const second = scored.length > 1 && scored[1].score >= 18 ? scored[1].v : null;
      const durTag = top.durationDisplay ? ` (${top.durationDisplay})` : '';
      const shortLabel = top.title.length > 34 ? `${top.title.slice(0, 33).trim()}…` : top.title;
      const links = [{ label: `Watch Video · ${shortLabel}`, href: top.url }];
      if (second) {
        const sLabel = second.title.length > 32 ? `${second.title.slice(0, 31).trim()}…` : second.title;
        links.push({ label: `Watch · ${sLabel}`, href: second.url });
      }
      links.push({ label: 'Video Tutorial Library', href: '../#videos' });

      const recTools = [];
      if (top.webToolId) {
        const rec = makeToolRec(bundle, top.webToolId, `Try ${top.title} directly in MineralAtlas Web`);
        if (rec) recTools.push(rec);
      }
      if (second?.webToolId && second.webToolId !== top.webToolId) {
        const rec2 = makeToolRec(bundle, second.webToolId);
        if (rec2) recTools.push(rec2);
      }

      return finalizeResponse({
        reply: `Yes — watch "${top.title}"${durTag} (${top.category}) on YouTube.${top.summary ? ` ${top.summary}` : ''}${second ? ` Related video: "${second.title}"${second.durationDisplay ? ` (${second.durationDisplay})` : ''}.` : ''}`,
        details: `Direct link: ${top.url}${second ? `\nRelated link: ${second.url}` : ''}\nBrowse all ${videos.length} public tutorials in the main site Video Library (../#videos).`,
        mode: 'offline_tool_match',
        confidence: 'HIGH',
        sourceLabel: 'MineralAtlas Video Tutorial Library',
        recommendedTools: recTools,
        links,
        groundedChunks: [top, ...(second ? [second] : [])].map(x => ({
          id: `video-${x.id}`,
          title: x.title,
          category: 'Video Tutorials',
          sourceLabel: 'MineralAtlas Video Tutorial Library',
          summary: `${x.title}${x.durationDisplay ? ` (${x.durationDisplay})` : ''} — ${x.url}`,
          excerpt: `${x.summary || x.category} | URL: ${x.url} | Library: https://roshanravan.omg.lol/MineralAtlas/#videos`,
        })),
        followUpQuestions: [
          'Do you have a general demo video of MineralAtlas?',
          top.webToolId ? `How do I use ${bundle.toolsMap?.[top.webToolId]?.shortName || top.title}?` : 'Which identification tool should I use?',
        ],
      });
    }
  }

  // 2. Active tool video walkthrough (e.g., user is on #weight-estimator and asks "show me a demo of how this works")
  if (activeTool?.videoUrl) {
    const durTag = activeTool.videoDuration ? ` (${activeTool.videoDuration})` : '';
    const vTitle = activeTool.videoTitle || activeTool.name;
    const links = [{ label: `Watch Video${durTag}`, href: activeTool.videoUrl }];
    if (previewVideo && previewVideo.url !== activeTool.videoUrl) {
      links.push({ label: 'Watch 48s App Preview', href: previewVideo.url });
    }
    links.push({ label: 'Video Tutorial Library', href: '../#videos' });
    return finalizeResponse({
      reply: `Yes — for ${activeTool.name}, watch the walkthrough video "${vTitle}"${durTag} on YouTube, or browse all ${videos.length} public MineralAtlas video tutorials.`,
      details: `Active tool video: ${activeTool.videoUrl}\nFull Video Library: https://roshanravan.omg.lol/MineralAtlas/#videos\n\nFeatured v1.8.2 (Build 64) videos:\n${featuredLines}`,
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: `MineralAtlas Video Tutorial (${activeTool.shortName})`,
      recommendedTools: [makeToolRec(bundle, route, `Currently open: ${activeTool.shortName}`)].filter(Boolean),
      links,
      groundedChunks: [{
        id: `video-active-${route}`,
        title: vTitle,
        category: 'Video Tutorials',
        sourceLabel: 'MineralAtlas Video Tutorial Library',
        summary: `${vTitle}${durTag} — ${activeTool.videoUrl}`,
        excerpt: `Active tool #${route} video tutorial: ${activeTool.videoUrl} | Full library: https://roshanravan.omg.lol/MineralAtlas/#videos`,
      }],
      followUpQuestions: [
        'How do I use this tool?',
        'Explain this formula',
      ],
    });
  }

  // 3. General video tutorial / demo overview
  const links = [];
  if (previewVideo) links.push({ label: 'Watch Video · 48s App Preview', href: previewVideo.url });
  if (weightVideo && weightVideo.id !== previewVideo?.id) {
    links.push({ label: `Watch · Weight Estimator (${weightVideo.durationDisplay || '10:20'})`, href: weightVideo.url });
  }
  links.push({ label: 'Video Tutorial Library', href: '../#videos' });

  return finalizeResponse({
    reply: `Yes — MineralAtlas has ${videos.length} publicly available YouTube video tutorials, including the 48-second v1.8.2 App Preview and ${currentVideos.length} Build 64 walkthroughs (Gemstone Weight Estimator, Diamond Price Calculator, Diamond Recut & Yield Planner, Dealer Workbench, and Advanced Spectroscopy Companion).`,
    details: `Featured v1.8.2 (Build 64) videos:\n${featuredLines}\n\nOpen the Video Tutorial Library (../#videos) to browse all ${videos.length} public videos across 11 playlists.`,
    mode: 'offline_tool_match',
    confidence: 'HIGH',
    sourceLabel: 'MineralAtlas Video Tutorial Library',
    recommendedTools: [
      makeToolRec(bundle, 'weight-estimator', 'Try Gemstone Weight Estimator (10:20 Build 64 video available)'),
      makeToolRec(bundle, 'advanced-spectroscopy', 'Try Advanced Spectroscopy (3:46 Build 64 video available)'),
      makeToolRec(bundle, 'diamond-recut-planner', 'Try Diamond Recut & Yield Planner (4:26 Build 64 video available)'),
    ].filter(Boolean),
    links,
    groundedChunks: (currentVideos.length ? currentVideos : videos.slice(0, 4)).slice(0, 4).map(x => ({
      id: `video-${x.id}`,
      title: x.title,
      category: 'Video Tutorials',
      sourceLabel: 'MineralAtlas Video Tutorial Library',
      summary: `${x.title}${x.durationDisplay ? ` (${x.durationDisplay})` : ''} — ${x.url}`,
      excerpt: `${x.summary || x.category} | URL: ${x.url} | Library: https://roshanravan.omg.lol/MineralAtlas/#videos`,
    })),
    followUpQuestions: [
      'Show me the Gemstone Weight Estimator video tutorial',
      'Is there a video walkthrough for Advanced Spectroscopy?',
      'Show me the Diamond Recut & Yield Planner demo video',
    ],
  });
}

function trySpecialistTaskIntent(bundle, normQ, rawQ) {
  // A. Weight / Carat estimation & Reverse Dimension Solver
  const asksCaratFromDim =
    /\b(weight of|calculate weight|estimate weight|estimate carat|how many carats|what carat|carat weight|mm to carat|diamond weight|gem weight|stone weight)\b/.test(normQ) ||
    (/\b\d+(?:\.\d+)?\s*mm\b/.test(normQ) && /\b(carat|carats|ct|weight|stone|diamond|ruby|sapphire|emerald|round|oval|princess|pear|cushion|cabochon)\b/.test(normQ));

  const asksDimFromCarat =
    /\b(carat to mm|dimensions from carat|how wide (?:in mm )?is a|mm size of a|reverse weight|diameter of a \d)\b/.test(normQ);

  const isMetalWeight = /\b(gold|silver|platinum|palladium|bangle|ring blank|metal weight|scrap|melt)\b/.test(normQ);
  const isPearlWeight = /\b(pearl|momme|strand|necklace)\b/.test(normQ);
  const isMelee = /\b(melee|parcel|how many stones|stone count|matched pair)\b/.test(normQ);

  if (asksDimFromCarat && !isMetalWeight && !isPearlWeight) {
    return finalizeResponse({
      reply: 'Use the Reverse Weight Estimator to solve for millimeter dimensions from a known carat weight, cut shape, and sourced Specific Gravity (SG).',
      details: 'Enter the known carat weight, select the cut shape (23 verified cuts) and gemstone material (43 sourced-SG materials or Manual SG), and the solver outputs estimated length, width, and depth in mm.',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Intent Router · Reverse Weight Solver',
      recommendedTools: [
        makeToolRec(bundle, 'reverse-weight', 'Solve mm dimensions from carat weight, cut & SG'),
        makeToolRec(bundle, 'weight-estimator', 'Forward carat estimation from mm dimensions'),
        makeToolRec(bundle, 'calibrated-size', 'Standard calibrated mm-to-carat charts'),
      ].filter(Boolean),
      followUpQuestions: [
        'What carat weight and cut shape are you solving for?',
        'Which gemstone material (e.g., diamond, sapphire, emerald)?',
      ],
    });
  }

  if (asksCaratFromDim && !isMetalWeight && !isPearlWeight && !isMelee) {
    const isCab = /\b(cabochon|cab|domed)\b/.test(normQ);
    const dimMatches = [...normQ.matchAll(/\b(\d+(?:\.\d+)?)\s*mm\b/g)].map(m => parseFloat(m[1]));
    const shapeMatch = normQ.match(/\b(round|oval|princess|emerald cut|pear|marquise|cushion|radiant|asscher|heart|baguette|trillion|cabochon)\b/);
    const gemMentioned = normQ.match(/\b(diamond|ruby|sapphire|emerald|aquamarine|amethyst|quartz|topaz|tourmaline|garnet|spinel|tanzanite|peridot|alexandrite|opal|moissanite)\b/);

    const missing = [];
    if (!shapeMatch && !isCab) missing.push('cut shape (e.g., round brilliant, oval, princess, emerald cut)');
    if (dimMatches.length === 0) missing.push('length & width (or diameter) in mm');
    if (dimMatches.length < 2) missing.push('total depth (table-to-culet) in mm');
    if (!gemMentioned) missing.push('gemstone material (e.g., diamond, sapphire, ruby, emerald)');

    const primaryId = isCab ? 'cabochon-weight' : 'weight-estimator';
    const shapeNote = shapeMatch ? ` (${shapeMatch[1]})` : '';
    const dimNote = dimMatches.length ? ` at ${dimMatches.join(' × ')} mm` : '';
    const gemNote = gemMentioned ? ` ${gemMentioned[1]}` : ' gemstone';

    let reply;
    if (dimMatches.length === 1 && shapeMatch?.[1] === 'round') {
      const d = dimMatches[0];
      const typicalDepth = +(d * 0.61).toFixed(2);
      const sg = gemMentioned?.[1] === 'sapphire' || gemMentioned?.[1] === 'ruby' ? 4.0 : (gemMentioned?.[1] === 'emerald' ? 2.72 : 3.52);
      const estDiamondCt = +(d * d * typicalDepth * 0.0018 * (sg / 3.52)).toFixed(2);
      const matLabel = gemMentioned ? gemMentioned[1] : 'diamond (assuming SG 3.52)';
      reply = `Open the Gemstone Weight Estimator to compute the exact carat weight of your ${d} mm round${gemMentioned ? ` ${gemMentioned[1]}` : ' stone'}. For a typical 61% depth (~${typicalDepth} mm) ${matLabel}, a ${d} mm round estimates near ~${estDiamondCt} ct — enter your actual measured depth and material in the tool for an accurate bench estimate.`;
    } else if (missing.length) {
      reply = `Use the ${isCab ? 'Cabochon' : 'Gemstone'} Weight Estimator to calculate the carat weight of your${gemNote}${shapeNote}${dimNote}. To get an accurate estimate, you will need: ${missing.join(', ')}.`;
    } else {
      reply = `Use the ${isCab ? 'Cabochon' : 'Gemstone'} Weight Estimator to calculate the carat weight of your${gemNote}${shapeNote}${dimNote} using sourced Specific Gravity (SG), girdle thickness, and pavilion bulge adjustments.`;
    }

    return finalizeResponse({
      reply,
      details: 'Formula (Round Brilliant): Carats = D² × Depth × 0.0018 × (SG / 3.52) × profile adjustments. For fancy shapes: L × W × Depth × ShapeFactor × (SG / 3.52). Includes 23 verified cuts and 43 sourced-SG materials (plus Manual SG).',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Intent Router · Weight Estimator',
      recommendedTools: [
        makeToolRec(bundle, primaryId, 'Estimate carat weight from cut, mm dimensions, depth & SG'),
        makeToolRec(bundle, 'reverse-weight', 'Solve mm dimensions from a known carat weight'),
        makeToolRec(bundle, 'calibrated-size', 'Look up standard calibrated mm-to-carat sizes'),
      ].filter(Boolean),
      followUpQuestions: [
        !shapeMatch ? 'What shape/cut is the stone (round, oval, princess, emerald cut)?' : 'What is the measured depth in mm?',
        dimMatches.length === 0 ? 'What are the millimeter dimensions (length × width × depth)?' : 'Which gemstone species is it (diamond, sapphire, emerald)?',
        'Explain the weight estimator formula',
      ].slice(0, 3),
    });
  }

  // B. Melee / Parcel Calculations
  if (isMelee) {
    return finalizeResponse({
      reply: 'Use the Melee & Parcel Calculator to compute total carat weight across stone groups, matched pairs, or estimate stone count from parcel weight and millimeter diameter.',
      details: 'Supports mixed-size stone parcels, average carat-per-stone weight, and melee count conversions.',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Intent Router · Melee & Parcel',
      recommendedTools: [
        makeToolRec(bundle, 'parcel-calculator', 'Calculate parcel total carat weight and melee stone counts'),
        makeToolRec(bundle, 'weight-estimator', 'Estimate single-stone carat weight from mm dimensions'),
      ].filter(Boolean),
      followUpQuestions: [
        'What is the melee diameter in mm and stone count?',
        'How do I convert calibrated sizes to carats?',
      ],
    });
  }

  // C. Natural vs. Synthetic Ruby / Sapphire / Emerald / Diamond Screening
  const asksSyntheticCheck =
    /\b((?:tell if|check if|know if|is (?:my|a|this)) .*\b(?:synthetic|real|natural|fake|lab[- ]grown|simulant)\b|natural (?:vs|or) synthetic|synthetic (?:ruby|sapphire|emerald|corundum|spinel|alexandrite|diamond))\b/.test(normQ);

  if (asksSyntheticCheck) {
    const isDiamondLgd = /\b(diamond|cvd|hpht|lgd)\b/.test(normQ);
    if (isDiamondLgd) {
      return finalizeResponse({
        reply: 'Standard thermal testers cannot separate natural diamond from CVD/HPHT lab-grown diamond (both are pure carbon with identical RI 2.417 and SG 3.52). Use LGD Screening and Treatments & Synthetics to review diagnostic UV fluorescence, phosphorescence, strain patterns, and laboratory referral triggers.',
        details: 'Bench screening clues include SWUV/LWUV fluorescence & phosphorescence, metallic flux inclusions (HPHT), layered planar graining (CVD), and Type IIa screening. Definitive natural vs. lab-grown diamond confirmation requires spectroscopy/PL testing at an accredited lab.',
        mode: 'offline_tool_match',
        confidence: 'HIGH',
        sourceLabel: 'MineralAtlas Intent Router · LGD Screening',
        recommendedTools: [
          makeToolRec(bundle, 'lgd-screening', 'CVD & HPHT lab-grown diamond screening workflow'),
          makeToolRec(bundle, 'treatments-synthetics', 'Synthetics, simulants & bench detection clues'),
          makeToolRec(bundle, 'separation-assistant', 'Step-by-step natural vs. synthetic separation guide'),
        ].filter(Boolean),
        followUpQuestions: [
          'Compare moissanite and diamond',
          'Explain CVD and HPHT lab-grown diamonds',
        ],
      });
    }
    const isRuby = /\b(ruby|corundum)\b/.test(normQ);
    return finalizeResponse({
      reply: isRuby
        ? 'Natural and synthetic ruby have identical RI (1.762–1.770), DR (0.008–0.010), SG (~4.00), and Mohs hardness (9), so RI/SG cannot separate them. Use the Separation Assistant, Treatments & Synthetics guide, and Advanced Spectroscopy to check diagnostic microscopy (curved striae & gas bubbles in Verneuil; wispy flux veils & platinum platelets in flux; straight angular hexagonal zoning & rutile silk in natural) and iron/chromium fluorescence & spectra.'
        : 'Natural and synthetic gemstones share identical RI, DR, and SG, so separation depends on microscopy (growth zoning, inclusions, curved striae, flux veils), UV fluorescence patterns, and absorption spectroscopy. Use the Separation Assistant, Treatments & Synthetics guide, and Advanced Spectroscopy to follow the bench checklist.',
      details: 'Always submit high-value stones for definitive natural vs. synthetic and origin verification at an accredited gemological laboratory (GIA, AGL, SSEF, Gübelin, GRS).',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Intent Router · Synthetic Separation & Spectroscopy',
      recommendedTools: [
        makeToolRec(bundle, 'separation-assistant', 'Structured natural vs. synthetic bench separation workflow'),
        makeToolRec(bundle, 'treatments-synthetics', 'Verneuil, flux, hydrothermal & enhancement detection clues'),
        makeToolRec(bundle, 'advanced-spectroscopy', 'Check diagnostic Cr/Fe absorption lines & UV spectra'),
      ].filter(Boolean),
      followUpQuestions: [
        'How do I distinguish ruby from red spinel?',
        'What are diagnostic gemstone inclusions?',
        'Explain heat treatment in gemstones',
      ],
    });
  }

  // D. Precious Metals Melt / Karat / Fineness / Alloy Mixing
  if (/\b(melt value|scrap gold|gold value|silver melt|platinum melt|alloy mix|change karat|karat to fineness|pure gold|14k|18k|22k|24k|950 platinum|sterling)\b/.test(normQ) && /\b(calculate|compute|how much|convert|mix|melt|value|weight|worth|grams|g|dwt|ozt|alloy|fineness)\b/.test(normQ)) {
    return finalizeResponse({
      reply: 'Use the Precious Metals & Alloy Suite to calculate melt value, pure metal mass, karat/fineness conversions (e.g., 14K = 583.3‰ / commercial 585‰, 18K = 750‰), and target alloy mixing using exact troy-ounce constants (31.1034768 g/ozt).',
      details: 'Enter gross weight (g, dwt, or ozt), karat/fineness, and your own current verified spot price per troy ounce. MineralAtlas Web runs 100% offline with zero live spot feeds.',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Intent Router · Precious Metals Suite',
      recommendedTools: [
        makeToolRec(bundle, 'precious-metals', 'Melt value, pure content, karat/fineness & alloy mixing'),
        makeToolRec(bundle, 'unit-converter', 'Convert grams, dwt, grains & troy ounces'),
      ].filter(Boolean),
      followUpQuestions: [
        'What is the formula for Precious Metal Value Calculator?',
        'Explain karat and fineness conversion',
      ],
    });
  }

  // E. Ring Size Conversion
  if (/\b(ring size|finger size|ring diameter|ring circumference|us to uk|uk to us|eu ring)\b/.test(normQ)) {
    return finalizeResponse({
      reply: 'Use the Ring Size Converter to convert instantly between US/Canada, UK/Australia, EU/ISO circumference, Japan, and inside diameter in millimeters.',
      details: 'Supports quarter and half sizes plus inside diameter & circumference measurements for bench sizing.',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Intent Router · Ring Size Converter',
      recommendedTools: [
        makeToolRec(bundle, 'ring-size-converter', 'Convert US, UK, EU, ISO, JP & mm ring sizes'),
        makeToolRec(bundle, 'rings-settings', 'Ring blank length & shank weight bench calculators'),
      ].filter(Boolean),
      followUpQuestions: [
        'What ring size or inside mm diameter are you converting?',
      ],
    });
  }

  // F. Pearl Strand / Momme Calculations
  if (isPearlWeight && /\b(calculate|convert|how many|weight|strand|necklace|momme|grain|count|inch|cm)\b/.test(normQ)) {
    const isStrand = /\b(strand|necklace|how many|count|inch|cm)\b/.test(normQ);
    return finalizeResponse({
      reply: isStrand
        ? 'Use the Pearl Strand Calculator to estimate pearl count and total strand weight (grams, carats, and momme) from pearl diameter (mm) and necklace length.'
        : 'Use the Pearl Weight Calculator to convert between momme (1 momme = 3.75 g = 18.75 ct), pearl grains (0.25 ct), grams, and carats, or estimate pearl mass from mm diameter.',
      details: '1 momme = 3.75 g = 18.75 ct; 1 pearl grain = 0.25 ct = 0.050 g.',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Intent Router · Pearl Calculators',
      recommendedTools: [
        makeToolRec(bundle, isStrand ? 'pearl-strand' : 'pearl-weight', 'Calculate pearl strand count, momme & carat weight'),
        makeToolRec(bundle, isStrand ? 'pearl-weight' : 'pearl-strand', 'Convert momme, pearl grains, grams & carats'),
        makeToolRec(bundle, 'pearl-lab', 'Evaluate pearl quality across the 7 value factors'),
      ].filter(Boolean),
      followUpQuestions: [
        'What pearl diameter in mm and strand length are you calculating?',
      ],
    });
  }

  // G. Hydrostatic Specific Gravity Calculation (task intent only — definition "what is specific gravity?" falls through to definition + SG tool)
  if (/\b(calculate specific gravity|measure specific gravity|hydrostatic|weight in air|weight in water|sg from weight)\b/.test(normQ)) {
    return finalizeResponse({
      reply: 'Use the Specific Gravity Calculator to compute hydrostatic SG using Archimedes’ formula: SG = W_air / (W_air − W_water), and screen matching gemstone candidates.',
      details: 'Use loose, clean, non-porous stones only (avoid hydrostatic immersion on hydrophane opals or fracture-filled gems). Measure both weights in the same unit (grams or carats).',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Intent Router · Specific Gravity Calculator',
      recommendedTools: [
        makeToolRec(bundle, 'specific-gravity', 'Hydrostatic SG calculator & candidate matcher'),
        makeToolRec(bundle, 'identify-gemology', 'Combine SG with RI, optic character & color'),
      ].filter(Boolean),
      followUpQuestions: [
        'What are your measured weight in air and weight in water?',
        'What does specific gravity indicate?',
      ],
    });
  }

  return null;
}

function formatGemComparison(bundle, a, b) {
  const rows = [
    ['Mineral Species', a.species || '—', b.species || '—'],
    ['Chemical Formula', a.formula || '—', b.formula || '—'],
    ['Crystal System', a.crystalSystem || '—', b.crystalSystem || '—'],
    ['Optic Character', a.opticCharacter || '—', b.opticCharacter || '—'],
    ['Refractive Index (RI)', a.ri || '—', b.ri || '—'],
    ['Birefringence (DR)', a.dr || '—', b.dr || '—'],
    ['Specific Gravity (SG)', a.sg || '—', b.sg || '—'],
    ['Mohs Hardness', a.mohs || '—', b.mohs || '—'],
    ['Dispersion', a.dispersion || '—', b.dispersion || '—'],
    ['Pleochroism', a.pleochroism || '—', b.pleochroism || '—'],
    ['UV Fluorescence', a.fluorescence || '—', b.fluorescence || '—'],
  ];
  const table = rows.map(([k, va, vb]) => `• ${k}: ${a.name} = ${va} | ${b.name} = ${vb}`).join('\n');
  const summary = `Key scientific separation — ${a.name} vs. ${b.name}: ${a.name} has RI ${a.ri || 'n/a'} (DR ${a.dr || 'n/a'}), SG ${a.sg || 'n/a'}, Mohs ${a.mohs || 'n/a'} (${a.crystalSystem || 'n/a'}); ${b.name} has RI ${b.ri || 'n/a'} (DR ${b.dr || 'n/a'}), SG ${b.sg || 'n/a'}, Mohs ${b.mohs || 'n/a'} (${b.crystalSystem || 'n/a'}).`;
  const notes = [];
  if (a.inclusions) notes.push(`${a.name} inclusions: ${a.inclusions}`);
  if (b.inclusions) notes.push(`${b.name} inclusions: ${b.inclusions}`);
  if (a.treatments) notes.push(`${a.name} treatments: ${a.treatments}`);
  if (b.treatments) notes.push(`${b.name} treatments: ${b.treatments}`);
  return finalizeResponse({
    reply: summary,
    details: table + (notes.length ? '\n\n' + notes.join('\n') : ''),
    mode: 'offline_tool_match',
    confidence: 'HIGH',
    sourceLabel: 'MineralAtlas Gemstone Encyclopedia (91 profiles)',
    recommendedTools: [
      makeToolRec(bundle, 'gemstone-comparison', `Compare ${a.name} & ${b.name} side by side`),
      makeToolRec(bundle, 'identify-gemology', 'Filter candidates by RI, DR, SG & color'),
      makeToolRec(bundle, 'refractometer', 'Check refractometer & birefringence readings'),
    ].filter(Boolean),
    followUpQuestions: [
      `How is ${a.name.toLowerCase()} treated?`,
      `What are ${b.name.toLowerCase()} inclusions?`,
      'Explain birefringence',
    ],
    groundedChunks: [{ id: `compare-${a.name}-${b.name}`, title: `${a.name} vs ${b.name}`, category: 'Separations', sourceLabel: 'MineralAtlas Gemstone Encyclopedia', summary, excerpt: table.slice(0, 420) }],
    updatedMemory: { lastGem: a.name, lastGems: [a.name, b.name] },
  });
}

function formatSingleGemProfile(bundle, g) {
  const summary = `${g.name}${g.species && g.species.toLowerCase() !== g.name.toLowerCase() ? ` (${g.species})` : ''}: RI ${g.ri || 'n/a'}, DR ${g.dr || 'n/a'}, SG ${g.sg || 'n/a'}, Mohs ${g.mohs || 'n/a'}, Crystal System: ${g.crystalSystem || 'n/a'}${g.opticCharacter ? `, Optic Character: ${g.opticCharacter}` : ''}.`;
  const lines = [];
  if (g.formula) lines.push(`• Formula: ${g.formula}`);
  if (g.colors) lines.push(`• Colors: ${g.colors}`);
  if (g.dispersion) lines.push(`• Dispersion: ${g.dispersion}`);
  if (g.pleochroism) lines.push(`• Pleochroism: ${g.pleochroism}`);
  if (g.fluorescence) lines.push(`• UV Fluorescence: ${g.fluorescence}`);
  if (g.inclusions) lines.push(`• Diagnostic Inclusions: ${g.inclusions}`);
  if (g.treatments) lines.push(`• Common Treatments: ${g.treatments}`);
  if (g.separations) lines.push(`• Key Separations / Simulants: ${g.separations}`);
  return finalizeResponse({
    reply: summary,
    details: lines.join('\n'),
    mode: 'offline_tool_match',
    confidence: 'HIGH',
    sourceLabel: 'MineralAtlas Gemstone Encyclopedia (91 profiles)',
    recommendedTools: [
      makeToolRec(bundle, 'gemstone-encyclopedia', `Browse full ${g.name} profile`),
      makeToolRec(bundle, 'gem-property-atlas', 'Compare optical & physical ranges'),
      makeToolRec(bundle, 'gemstone-comparison', `Compare ${g.name} against look-alikes`),
    ].filter(Boolean),
    followUpQuestions: [
      `How is ${g.name.toLowerCase()} treated?`,
      `Compare ${g.name.toLowerCase()} and ${g.name.toLowerCase() === 'ruby' ? 'red spinel' : 'quartz'}`,
      'Which identification tool should I use?',
    ],
    groundedChunks: [{ id: `gem-${g.name}`, title: g.name, category: 'Gemstone Profile', sourceLabel: 'MineralAtlas Gemstone Encyclopedia', summary, excerpt: lines.join('\n').slice(0, 420) }],
    updatedMemory: { lastGem: g.name },
  });
}

function tryNumericLookup(bundle, normQ) {
  const riMatch = normQ.match(/\b(?:ri|refractive index)\s*(?:of|is|=|near|around)?\s*(\d\.\d{2,4})\b/);
  if (riMatch) {
    const val = parseFloat(riMatch[1]);
    const hits = (bundle.gemstones || [])
      .filter(g => g.riRange && val >= g.riRange[0] - 0.012 && val <= g.riRange[1] + 0.012)
      .sort((a, b) => {
        const dA = Math.min(Math.abs(a.riRange[0] - val), Math.abs(a.riRange[1] - val));
        const dB = Math.min(Math.abs(b.riRange[0] - val), Math.abs(b.riRange[1] - val));
        if (Math.abs(dA - dB) > 1e-6) return dA - dB;
        return (a.riRange[1] - a.riRange[0]) - (b.riRange[1] - b.riRange[0]);
      });
    if (hits.length) {
      const list = hits.slice(0, 10).map(g => `${g.name} (RI ${g.ri}, DR ${g.dr || 'n/a'}, SG ${g.sg || 'n/a'})`).join('\n• ');
      return finalizeResponse({
        reply: `Gemstones matching RI ${val.toFixed(3)} (±0.012, ${hits.length} matches): ${hits.slice(0, 6).map(g => g.name).join(', ')}.`,
        details: `Matches within ±0.012 RI tolerance:\n• ${list}\n\nConfirm candidates using birefringence (DR), optic sign, SG, and microscopy in RI Lookup.`,
        mode: 'offline_tool_match',
        confidence: 'HIGH',
        sourceLabel: 'MineralAtlas Numeric RI Lookup',
        recommendedTools: [
          makeToolRec(bundle, 'ri-lookup', `Filter RI & DR near ${val.toFixed(3)}`),
          makeToolRec(bundle, 'identify-gemology', 'Narrow candidates with color, SG & optic character'),
        ].filter(Boolean),
        followUpQuestions: ['Explain birefringence', 'Which identification tool should I use?'],
      });
    }
  }
  const sgMatch = normQ.match(/\b(?:sg|specific gravity|density)\s*(?:of|is|=|near|around)?\s*(\d\.\d{1,3})\b/);
  if (sgMatch) {
    const val = parseFloat(sgMatch[1]);
    const hits = (bundle.gemstones || [])
      .filter(g => g.sgRange && val >= g.sgRange[0] - 0.08 && val <= g.sgRange[1] + 0.08)
      .sort((a, b) => {
        const dA = Math.min(Math.abs(a.sgRange[0] - val), Math.abs(a.sgRange[1] - val));
        const dB = Math.min(Math.abs(b.sgRange[0] - val), Math.abs(b.sgRange[1] - val));
        return dA - dB;
      });
    if (hits.length) {
      const list = hits.slice(0, 10).map(g => `${g.name} (SG ${g.sg}, RI ${g.ri || 'n/a'}, Mohs ${g.mohs || 'n/a'})`).join('\n• ');
      return finalizeResponse({
        reply: `Gemstones matching SG ${val.toFixed(2)} (±0.08, ${hits.length} matches): ${hits.slice(0, 6).map(g => g.name).join(', ')}.`,
        details: `Matches within ±0.08 SG tolerance:\n• ${list}\n\nPair SG with RI and polariscope testing in Specific Gravity Calculator.`,
        mode: 'offline_tool_match',
        confidence: 'HIGH',
        sourceLabel: 'MineralAtlas Numeric SG Lookup',
        recommendedTools: [
          makeToolRec(bundle, 'specific-gravity', 'Hydrostatic SG calculator & matcher'),
          makeToolRec(bundle, 'identify-gemology', 'Cross-check with RI & optical tests'),
        ].filter(Boolean),
        followUpQuestions: ['What does specific gravity indicate?', 'Which identification tool should I use?'],
      });
    }
  }
  const mohsMatch = normQ.match(/\bmohs\s*(?:hardness)?\s*(?:of|is|=)?\s*(\d(?:\.\d)?|10)\b/);
  if (mohsMatch) {
    const val = parseFloat(mohsMatch[1]);
    const hits = (bundle.gemstones || []).filter(g => g.mohsRange && val >= g.mohsRange[0] - 0.25 && val <= g.mohsRange[1] + 0.25);
    if (hits.length) {
      return finalizeResponse({
        reply: `Gemstones near Mohs ${val}: ${hits.slice(0, 8).map(g => g.name).join(', ')} (${hits.length} matches).`,
        details: '• ' + hits.slice(0, 10).map(g => `${g.name} (Mohs ${g.mohs}, SG ${g.sg || 'n/a'}, RI ${g.ri || 'n/a'})`).join('\n• '),
        mode: 'offline_tool_match',
        confidence: 'HIGH',
        sourceLabel: 'MineralAtlas Mohs Hardness Lookup',
        recommendedTools: [makeToolRec(bundle, 'mohs-scale', 'Interactive Mohs & Knoop hardness chart')].filter(Boolean),
        followUpQuestions: ['Explain Mohs vs Knoop hardness', 'Explain the seven crystal systems'],
      });
    }
  }
  return null;
}

function tryActiveToolContext(bundle, normQ, pageCtx) {
  const route = String(pageCtx?.route || '').replace(/^#/, '');
  if (!route || route === 'home') return null;
  const asksAboutCurrent = /\b(this calculator|this tool|this lab|this screen|this page|this formula|current tool|here)\b/.test(normQ);
  if (!asksAboutCurrent) return null;

  const tool = bundle.toolsMap?.[route];
  if (!tool) return null;

  const routeFaqMap = {
    'weight-estimator': 'sci-weight-estimator-guide',
    'cabochon-weight': 'sci-weight-estimator-guide',
    'reverse-weight': 'sci-weight-estimator-guide',
    'specific-gravity': 'sci-specific-gravity',
    'precious-metals': 'sci-precious-metals-guide',
    'colorlab': 'sci-colorlab-guide',
    'refractometer': 'sci-refractive-index',
    'critical-angle': 'sci-refractive-index',
    'birefringence': 'sci-birefringence',
    'molar-mass': 'sci-molar-mass-formulas',
    'unit-converter': 'sci-molar-mass-formulas',
    'mohs-scale': 'sci-mohs-knoop',
    'identify-gemology': 'sci-identification-workflow',
    'identify-mineralogy': 'sci-identification-workflow',
    'gemstone-comparison': 'sci-compare-gems',
    'calc-compare-minerals': 'sci-compare-gems',
    'lab-aml-kyc-companion': 'sci-aml-trade-credit-brokerage',
    'lab-trade-credit': 'sci-aml-trade-credit-brokerage',
    'lab-brokerage-contract': 'sci-aml-trade-credit-brokerage',
    'trade-disclosure': 'sci-aml-trade-credit-brokerage',
    'lab-multi-lab-comparator': 'sci-aml-trade-credit-brokerage',
  };
  const faqId = routeFaqMap[route];
  if (faqId) {
    const faq = (bundle.entries || []).find(e => e.id === faqId);
    if (faq) {
      const ctxLinks = [...(faq.links || [])];
      if (tool.videoUrl) {
        ctxLinks.unshift({ label: `Watch Video${tool.videoDuration ? ` (${tool.videoDuration})` : ''}`, href: tool.videoUrl });
      }
      return finalizeResponse({
        reply: `[Active Tool: ${tool.name}] ${faq.summary}`,
        details: faq.details || '',
        mode: 'offline_tool_match',
        confidence: 'HIGH',
        sourceLabel: `MineralAtlas Web Active Tool Context (#${route})`,
        recommendedTools: [makeToolRec(bundle, route, `Currently open: ${tool.shortName}`)].filter(Boolean),
        links: ctxLinks,
        followUpQuestions: faq.followUps || ['Which identification tool should I use?'],
      });
    }
  }

  const toolTokens = tokenize(tool.name);
  const matchingFormulas = (bundle.entries || [])
    .filter(e => e.kind === 'formula' && toolTokens.some(t => normalize(e.title).includes(t)))
    .slice(0, 3);
  const formulaNotes = matchingFormulas.map(f => `• ${f.summary}`).join('\n');
  const genericLinks = [];
  if (tool.videoUrl) {
    genericLinks.push({ label: `Watch Video${tool.videoDuration ? ` (${tool.videoDuration})` : ''}`, href: tool.videoUrl });
  }
  genericLinks.push({ label: 'Video Tutorial Library', href: '../#videos' });
  genericLinks.push({ label: 'Tool Hub', href: '#home' });
  return finalizeResponse({
    reply: `You are viewing ${tool.name} (#${route}, ${tool.category}): ${tool.summary}`,
    details: (tool.androidOnly
      ? `Android-Only Gate: ${tool.androidReason}`
      : 'This tool runs 100% client-side in MineralAtlas Web with zero server calls.') +
      (tool.instructions ? `\n\nOperating instructions: ${tool.instructions}` : '') +
      (formulaNotes ? `\n\nRelated verified formulas:\n${formulaNotes}` : ''),
    mode: 'offline_tool_match',
    confidence: 'HIGH',
    sourceLabel: `MineralAtlas Web Active Tool Context (#${route})`,
    recommendedTools: [makeToolRec(bundle, route, tool.summary)].filter(Boolean),
    links: genericLinks,
    followUpQuestions: ['Which identification tool should I use?', 'How do I compare two gemstones?'],
  });
}

function tryGemFollowUp(bundle, normQ, memory) {
  if (!memory?.lastGem) return null;
  const g = (bundle.gemstones || []).find(x => x.name === memory.lastGem);
  if (!g) return null;
  const hasPronoun = /\b(it|its|that stone|this gem|this stone|them)\b/.test(normQ);
  if (!hasPronoun) return null;
  if (/\b(treat|treated|treatment|enhance|heat|fill)\b/.test(normQ) && g.treatments) {
    return finalizeResponse({
      reply: `Common treatments for ${g.name}: ${g.treatments}`,
      details: g.inclusions ? `Diagnostic inclusions to inspect: ${g.inclusions}` : '',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: `MineralAtlas Follow-Up (${g.name})`,
      recommendedTools: [makeToolRec(bundle, 'treatments-synthetics', 'Review enhancement codes & detection')].filter(Boolean),
      followUpQuestions: [`What are ${g.name.toLowerCase()} inclusions?`, 'Which identification tool should I use?'],
      updatedMemory: memory,
    });
  }
  if (/\b(inclusion|inclusions|microscop|inside|clarity)\b/.test(normQ) && g.inclusions) {
    return finalizeResponse({
      reply: `Diagnostic inclusions in ${g.name}: ${g.inclusions}`,
      details: g.separations ? `Key separations: ${g.separations}` : '',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: `MineralAtlas Follow-Up (${g.name})`,
      recommendedTools: [makeToolRec(bundle, 'colored-stone-clarity', 'Review Clarity Types I / II / III')].filter(Boolean),
      followUpQuestions: [`How is ${g.name.toLowerCase()} treated?`, 'How do I compare two gemstones?'],
      updatedMemory: memory,
    });
  }
  return null;
}

function rankCatalogTools(bundle, normQ, baseTokens, expandedList) {
  const scoredTools = [];
  for (const item of bundle._catalogIndexed || []) {
    const t = item.tool;
    let score = 0;
    for (const ph of item.phraseNorms) {
      if (ph.length >= 4 && normQ.includes(ph)) score += 90;
    }
    if (item.titleNorm === normQ) score += 110;
    else if (normQ.includes(item.titleNorm) && item.titleNorm.length >= 5) score += 65;

    let hits = 0;
    for (const tok of baseTokens) {
      if (item.titleNorm.includes(tok)) { score += 26; hits++; }
      else if (item.goalNorm.includes(tok)) { score += 20; hits++; }
      else if (item.tokens.has(tok)) { score += 10; hits++; }
    }
    for (const syn of expandedList) {
      if (baseTokens.includes(syn)) continue;
      if (item.titleNorm.includes(syn) || item.goalNorm.includes(syn)) score += 7;
    }
    if (t.androidOnly) score = Math.round(score * 0.75);
    if (score >= 20 && hits >= 1) {
      scoredTools.push({ tool: t, score, hits });
    }
  }
  scoredTools.sort((a, b) => b.score - a.score);
  return scoredTools;
}

export function answerLocally(bundle, rawQuestion, pageCtx = {}, memory = {}) {
  prepareKnowledgeBundle(bundle);
  const q = String(rawQuestion ?? '').trim();
  const normQ = normalize(q);
  if (!normQ) {
    return finalizeResponse({
      reply: bundle.config?.greeting || 'Ask a mineralogy, gemology, formula, or workstation question.',
      mode: 'clarify',
      confidence: 'HIGH',
      sourceLabel: 'AI Assistant',
      recommendedTools: [
        makeToolRec(bundle, 'weight-estimator', 'Estimate carat weight from cut, mm dimensions & SG'),
        makeToolRec(bundle, 'identify-gemology', 'Identify gemstones by RI, SG, color & optics'),
        makeToolRec(bundle, 'precious-metals', 'Calculate gold/silver/platinum melt & alloy mixing'),
      ].filter(Boolean),
      followUpQuestions: getToolSuggestions(bundle, pageCtx.route),
    });
  }

  // 1. Prompt-injection & refusal guardrails
  const blocked = checkGuards(bundle, normQ);
  if (blocked) return blocked;

  // 1b. Direct video tutorial / walkthrough / demo intent (surfaces direct YouTube links + ../#videos)
  const videoAns = tryVideoTutorialIntent(bundle, normQ, pageCtx);
  if (videoAns) return videoAns;

  // 2. Active workstation tool context ("How do I use this calculator?", "Explain this formula")
  const ctxAns = tryActiveToolContext(bundle, normQ, pageCtx);
  if (ctxAns) return ctxAns;

  // 3. Multi-turn follow-up on previous gemstone
  const followAns = tryGemFollowUp(bundle, normQ, memory);
  if (followAns) return followAns;

  // 4. Numeric RI / SG / Mohs lookup
  const numAns = tryNumericLookup(bundle, normQ);
  if (numAns) return numAns;

  // 5. Intent-First Specialist Task Router (4x task precision + missing-input follow-ups)
  const intent = classifyIntent(normQ);
  if (intent === 'task') {
    const specialist = trySpecialistTaskIntent(bundle, normQ, q);
    if (specialist) return specialist;
  }

  // 6. Side-by-side gemstone comparison (2 distinct gems mentioned)
  const gemsInQ = findDistinctGemstones(bundle, normQ);
  const isCompareIntent = /\b(compare|versus|vs|difference|distinguish|separate|between|or)\b/.test(normQ);
  if (gemsInQ.length >= 2 && (isCompareIntent || gemsInQ.length === 2)) {
    return formatGemComparison(bundle, gemsInQ[0], gemsInQ[1]);
  }

  // 7. Direct single-gemstone scientific profile query
  const isSpecificSubtopic = /\b(synthetic|natural vs|treatment|heat|fracture|fill|pigeon blood|cornflower|padparadscha|royal blue|santa maria|calculator|weight|formula|plotter|cuts|shapes|moissanite|cvd|hpht|lab-grown|lab grown|simulant|how many|carat|carats|mm)\b/.test(normQ);
  if (gemsInQ.length === 1 && !isSpecificSubtopic) {
    const g = gemsInQ[0];
    if (/\b(what is|tell me about|properties|optical|ri|sg|hardness|profile|specs|details)\b/.test(normQ) || tokenize(normQ).length <= 2) {
      return formatSingleGemProfile(bundle, g);
    }
  }

  // 8. Intent-Weighted Retrieval across all indexed entries + structured Tool Catalog
  const baseTokens = tokenize(normQ);
  const expanded = new Set(baseTokens);
  for (const t of baseTokens) {
    for (const syn of DOMAIN_SYNONYMS[t] || []) expanded.add(syn);
  }
  const expandedList = [...expanded];

  const catalogHits = rankCatalogTools(bundle, normQ, baseTokens, expandedList);
  const scored = [];
  for (const item of bundle._indexed || []) {
    const e = item.entry;
    let score = 0;

    if (item.titleNorm === normQ) score += 120;
    else if (normQ.includes(item.titleNorm) && item.titleNorm.length >= 5) score += 72;
    else if (item.titleNorm.includes(normQ) && normQ.length >= 4) score += 58;

    let tokenHits = 0;
    let exactHits = 0;
    for (const t of baseTokens) {
      if (item.titleNorm.includes(t)) { score += 24; tokenHits++; exactHits++; }
      else if (item.kwNorm.includes(t)) { score += 18; tokenHits++; exactHits++; }
      else if (item.tokens.has(t)) { score += 9; tokenHits++; exactHits++; }
      else {
        for (const itok of item.tokens) {
          if (editDistanceAtMost1(t, itok)) { score += 11; tokenHits++; break; }
        }
      }
    }
    for (const s of expandedList) {
      if (baseTokens.includes(s)) continue;
      if (item.titleNorm.includes(s)) score += 9;
      else if (item.kwNorm.includes(s)) score += 6;
      else if (item.tokens.has(s)) score += 3;
    }

    // Reject weak noise on multi-word off-topic queries
    if (baseTokens.length >= 3 && tokenHits < 2 && exactHits === 0) continue;
    if (baseTokens.length >= 4 && (tokenHits / baseTokens.length) < 0.35 && score < 55) continue;

    // INTENT SEPARATION:
    // - Task/Tool Intent -> boost interactive tools/calculators by 4x and penalize passive glossary (0.25x)
    // - Definition Intent -> prefer curated scientific explanations + glossary + paired calculator
    if (intent === 'task') {
      if (e.kind === 'faq' && tokenHits >= 2 && tokenHits === baseTokens.length) {
        score = Math.round(score * 3.8);
      } else if (e.kind === 'tool' && tokenHits >= 1) {
        score = Math.round(score * 4);
      } else if (e.kind === 'formula' && tokenHits >= 1) {
        score = Math.round(score * 2.4);
      } else if (e.kind === 'glossary') {
        score = Math.round(score * 0.25);
      }
    } else {
      if (e.kind === 'faq' && tokenHits >= 1 && (tokenHits === baseTokens.length || exactHits >= 2)) score += 95;
      else if (e.kind === 'faq' && exactHits >= 1 && baseTokens.length <= 2) score += 50;
    }

    if (e.kind === 'video') score = Math.round(score * 0.35);
    if (e.kind === 'doc_section' && /\b(tutorial|step|steps|workflow|example|how to|guide|troubleshoot|walkthrough|procedure|protocol)\b/.test(normQ) && tokenHits >= 2) score += 32;
    if (e.kind === 'treatment' && /\b(cvd|hpht|lab-grown|synthetic|simulant|heat|fracture|fill)\b/.test(normQ) && tokenHits >= 1) score += 40;
    if (e.kind === 'trade_color' && tokenHits >= 2) score += 32;
    if (e.kind === 'formula' && /\b(formula|equation|calculate|compute)\b/.test(normQ)) score += 24;
    if (e.toolId && pageCtx?.route && e.toolId === String(pageCtx.route).replace(/^#/, '')) score += 20;

    if (score >= 22) scored.push({ entry: e, score, tokenHits, exactHits });
  }

  scored.sort((a, b) => b.score - a.score);
  const top = scored[0];

  // Fallback to single gem profile if a gem was mentioned and entry match is weak
  if ((!top || top.score < 42) && gemsInQ.length === 1) {
    return formatSingleGemProfile(bundle, gemsInQ[0]);
  }

  // STRICT RELEVANCE THRESHOLD:
  // If below threshold (or weak low-overlap match), do NOT guess a random definition — ask a brief clarifying question + offer top 2–3 tools!
  const minThreshold = intent === 'task' ? 68 : 42;
  const topOverlapOk = !top ? false : (baseTokens.length <= 2 ? top.tokenHits >= 1 : top.tokenHits >= 2);
  if (!top || top.score < minThreshold || !topOverlapOk) {
    const suggestedTools = catalogHits.length
      ? catalogHits.slice(0, 3).map(h => makeToolRec(bundle, h.tool.id, h.tool.purpose)).filter(Boolean)
      : [
          makeToolRec(bundle, 'weight-estimator', 'Estimate gemstone/diamond carat weight from mm dimensions'),
          makeToolRec(bundle, 'identify-gemology', 'Identify gemstones by RI, SG, color & optical tests'),
          makeToolRec(bundle, 'precious-metals', 'Calculate gold/silver/platinum melt value & alloys'),
        ].filter(Boolean);

    return finalizeResponse({
      reply: "I don't have verified MineralAtlas scientific knowledge matching that exact request—could you clarify what you're trying to calculate, identify, or look up? Here are the closest interactive MineralAtlas tools you can open directly:",
      details: 'For best results, include your goal (e.g., calculate carat weight, identify by RI/SG, convert ring size, or compare two gemstones) along with any measurements you have.',
      mode: 'clarify',
      confidence: 'LOW',
      sourceLabel: 'MineralAtlas Clarifying Guidance',
      recommendedTools: suggestedTools,
      links: [{ label: 'Tool Hub', href: '#home' }, { label: 'Gemology Dictionary', href: '#gem-dictionary' }],
      followUpQuestions: getToolSuggestions(bundle, pageCtx.route),
    });
  }

  const e = top.entry;
  const related = scored
    .slice(1, 3)
    .filter(x => x.score >= top.score * 0.55 && x.entry.title !== e.title);
  const detailsParts = [];
  if (e.details) detailsParts.push(e.details);
  if (related.length) {
    detailsParts.push('Related verified documentation:\n' + related.map(r => `• ${r.entry.title}: ${r.entry.summary.slice(0, 170)}`).join('\n'));
  }

  // Pair matching interactive tools — prioritize exact-phrase Tool Catalog matches first
  const recTools = [];
  if (catalogHits[0] && catalogHits[0].score >= 85) {
    const tr = makeToolRec(bundle, catalogHits[0].tool.id, catalogHits[0].tool.purpose);
    if (tr) recTools.push(tr);
  }
  if (e.toolId && (!catalogHits[0] || catalogHits[0].score < 85 || catalogHits[0].tool.id === e.toolId)) {
    const tr = makeToolRec(bundle, e.toolId);
    if (tr) recTools.push(tr);
  }
  for (const l of [...(e.links || []), ...related.flatMap(r => r.entry.links || [])]) {
    if (l?.href && /^#[a-z0-9_-]+$/i.test(l.href) && l.href !== '#home') {
      const tr = makeToolRec(bundle, l.href.slice(1));
      if (tr) recTools.push(tr);
    }
  }
  for (const ch of catalogHits.slice(0, 2)) {
    const tr = makeToolRec(bundle, ch.tool.id, ch.tool.purpose);
    if (tr) recTools.push(tr);
  }

  const groundedChunks = [e, ...related.map(r => r.entry)].map(x => ({
    id: x.id,
    title: x.title,
    category: x.category,
    sourceLabel: x.sourceLabel || `MineralAtlas Web Knowledge · ${x.category}`,
    summary: String(x.summary || '').slice(0, 320),
    excerpt: String(x.details || '').slice(0, 420),
  }));

  const nextMem = gemsInQ.length ? { lastGem: gemsInQ[0].name } : memory;
  const conf = top.score >= 70 ? 'HIGH' : 'MEDIUM';
  return finalizeResponse({
    reply: e.summary,
    details: detailsParts.join('\n\n'),
    mode: 'offline_tool_match',
    confidence: conf,
    sourceLabel: e.sourceLabel || `MineralAtlas Web Knowledge · ${e.category}`,
    recommendedTools: recTools.slice(0, 3),
    links: [...(e.links || []), ...related.flatMap(r => r.entry.links || [])],
    followUpQuestions: (e.followUps || []).slice(0, 3),
    groundedChunks,
    updatedMemory: nextMem,
  });
}
