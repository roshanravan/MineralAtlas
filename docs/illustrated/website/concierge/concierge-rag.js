/**
 * MineralAtlas Main Website AI Concierge — Intent-First Offline Router & Grounded RAG Engine
 * (Pure ES Module, zero DOM)
 *
 * Strictly scoped to the public-facing MineralAtlas website (https://roshanravan.omg.lol/MineralAtlas/).
 * v2.1 Hybrid Intent-First Architecture:
 * - Separates Task/Tool Intent from Definition/Glossary Intent (4x tool/calculator boost on task
 *   signals, 0.25x penalty on passive entries, missing-input follow-up prompts)
 * - Calibrated confidence badges (NEVER uses misleading "VERIFIED"):
 *   * mode: "offline_tool_match" -> badge: "OFFLINE TOOL MATCH"
 *   * mode: "clarify"            -> badge: "CLARIFY" (brief clarifying question + top 2-3 tools)
 *   * mode: "policy_guard"       -> badge: "POLICY GUARD" (refusals / prompt-injection guard)
 *   * (Hosted Cloudflare Workers AI sets mode: "ai_guided" -> badge: "AI GUIDED")
 * - Unified structured return shape:
 *   { reply, answer, details, mode, badge, confidence, sourceLabel, recommendedTools, links,
 *     followUpQuestions, followUps, groundedChunks, isRefusal, updatedMemory }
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
  ri: ['refractive', 'index', 'refractometer'],
  dr: ['birefringence', 'double', 'refraction'],
  sg: ['specific', 'gravity', 'density', 'hydrostatic'],
  sr: ['isotropic', 'singly', 'refractive'],
  otl: ['over', 'limit', '1.81', 'refractometer'],
  tir: ['critical', 'angle', 'internal', 'reflection'],
  lgd: ['lab', 'grown', 'diamond', 'cvd', 'hpht'],
  apk: ['download', 'install', 'android', 'github'],
  pwa: ['web', 'browser', 'offline', 'iphone', 'ipad'],
  ios: ['iphone', 'ipad', 'web', 'pwa'],
  karat: ['gold', 'fineness', 'precious', 'metals', 'melt'],
  corundum: ['ruby', 'sapphire'],
  beryl: ['emerald', 'aquamarine'],
  carats: ['carat', 'weight', 'estimator'],
  carat: ['carats', 'weight', 'estimator'],
  mm: ['millimeter', 'dimensions', 'size', 'weight'],
};

const ALLOWED_EXTERNAL_HOSTS = new Set([
  'github.com',
  'youtu.be',
  'www.youtube.com',
  'ko-fi.com',
  'roshanravan.omg.lol',
  'roshanravan.url.lol',
]);

const TASK_SIGNAL_RE = /\b(calculate|calc|compute|estimate|estimator|how many|how much|weight|carat|carats|ct|measure|mm|millimeter|diameter|depth|wide|convert|converter|identify|identification|tell if|check|screen|screening|compare|vs|versus|distinguish|separate|how do i|how to|mix|alloy|melt|scrap|fineness|karat|ring size|strand|momme|split|commission|download|install|verify|restore|backup|i want to|i need to|my stone|my diamond|my ruby|my ring)\b/i;

const DEFINITION_SIGNAL_RE = /^(?:what is|what are|what does|define|definition of|explain|meaning of|tell me about)\b/i;

export function sanitizeLink(link) {
  if (!link || typeof link.href !== 'string') return null;
  const href = link.href.trim();
  const label = String(link.label ?? '').replace(/<[^>]*>/g, '').trim().slice(0, 64);
  if (!label || !href) return null;
  if (/^(?:#[a-z0-9_-]+|\.\/web\/(?:#[a-z0-9_-]+)?|privacy\.html)$/i.test(href)) {
    return { label, href, external: false };
  }
  try {
    const u = new URL(href);
    if (u.protocol === 'https:' && ALLOWED_EXTERNAL_HOSTS.has(u.hostname)) {
      return { label, href: u.href, external: true };
    }
  } catch {}
  return null;
}

export async function loadKnowledgeIndex(fetchImpl = globalThis.fetch) {
  if (_bundle) return _bundle;
  if (_inflight) return _inflight;
  _inflight = Promise.resolve()
    .then(() => fetchImpl(INDEX_URL))
    .then(resp => {
      if (!resp || !resp.ok) throw new Error(`Unable to load website knowledge index (${resp?.status ?? 'offline'})`);
      return resp.json();
    })
    .then(json => {
      _bundle = json;
      return _bundle;
    })
    .finally(() => { _inflight = null; });
  return _inflight;
}

export function setKnowledgeIndex(bundle) {
  _bundle = bundle;
  return _bundle;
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

export function classifyIntent(normQ) {
  const hasMeasurement = /\b\d+(?:\.\d+)?\s*(?:mm|ct|carat|carats|g|gram|grams|dwt|ozt|momme|k|kt|karat)\b/i.test(normQ);
  const hasTaskSignal = TASK_SIGNAL_RE.test(normQ) || hasMeasurement;
  const startsWithDef = DEFINITION_SIGNAL_RE.test(normQ);
  if (hasTaskSignal && (!startsWithDef || /\b(carat|carats|weight|convert|calculate|estimate|measure|identify|synthetic|tell if|compare|distinguish|separate|ring size|melt|alloy|split|commission|download|install)\b/i.test(normQ))) {
    return 'task';
  }
  if (startsWithDef) return 'definition';
  return hasTaskSignal ? 'task' : 'general';
}

function norm(s) {
  return String(s ?? '')
    .toLowerCase()
    .replace(/(\d+(?:\.\d+)?)\s*mm\b/g, '$1 mm')
    .replace(/[^a-z0-9.%+\-\s]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

function tokenize(s) {
  return String(s ?? '')
    .split(/[^a-z0-9.]+/)
    .map(w => (/^v\d+\.\d+/.test(w) ? w.slice(1) : w))
    .filter(w => w.length >= 2 && !STOP_WORDS.has(w));
}

function expandSynonyms(tokens) {
  const out = new Set(tokens);
  for (const t of tokens) {
    const syns = DOMAIN_SYNONYMS[t];
    if (syns) for (const x of syns) out.add(x);
  }
  return out;
}

function editDistanceAtMostOne(a, b) {
  if (/\d/.test(a) || /\d/.test(b)) return false;
  if (Math.abs(a.length - b.length) > 1) return false;
  let i = 0, j = 0, edits = 0;
  while (i < a.length && j < b.length) {
    if (a[i] === b[j]) { i++; j++; }
    else {
      if (++edits > 1) return false;
      if (a.length > b.length) i++;
      else if (b.length > a.length) j++;
      else { i++; j++; }
    }
  }
  if (i < a.length || j < b.length) edits++;
  return edits <= 1;
}

function dedupeLinks(links, excludeHrefs = new Set()) {
  const seen = new Set(excludeHrefs);
  const out = [];
  for (const raw of links || []) {
    const clean = sanitizeLink(raw);
    if (!clean || seen.has(clean.href)) continue;
    seen.add(clean.href);
    out.push(clean);
    if (out.length >= 3) break;
  }
  return out;
}

function makeToolRec(bundle, id, reason = '') {
  const t = (bundle?.toolCatalog || []).find(x => x.id === id);
  if (!t) return null;
  return {
    id: t.id,
    label: t.shortName || t.title || t.id,
    route: t.route,
    reason: reason || String(t.purpose || '').slice(0, 140),
  };
}

function finalizeResponse({
  reply,
  details = '',
  mode = 'offline_tool_match',
  confidence = 'HIGH',
  sourceLabel = 'MineralAtlas Website Concierge',
  recommendedTools = [],
  links = [],
  followUpQuestions = [],
  groundedChunks = [],
  isRefusal = false,
  updatedMemory = undefined,
}) {
  const cleanTools = [];
  const seenRoutes = new Set();
  for (const t of recommendedTools || []) {
    if (!t || !t.route || !/^(?:#[a-z0-9_-]+|\.\/web\/(?:#[a-z0-9_-]+)?|privacy\.html)$/i.test(t.route)) continue;
    if (seenRoutes.has(t.route)) continue;
    seenRoutes.add(t.route);
    cleanTools.push({
      id: String(t.id || t.route),
      label: String(t.label || t.id || 'Open Tool').slice(0, 64),
      route: t.route,
      reason: String(t.reason || '').slice(0, 140),
    });
    if (cleanTools.length >= 3) break;
  }
  const safeLinks = dedupeLinks(links, seenRoutes);
  const cleanFollowUps = (followUpQuestions || []).map(x => String(x || '').trim()).filter(Boolean).slice(0, 3);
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

function findGemstoneByQuery(bundle, qNorm) {
  const gems = bundle.gemstones || [];
  const exact = gems.find(g => norm(g.name) === qNorm || (g.species && norm(g.species) === qNorm));
  if (exact) return exact;
  let best = null;
  for (const g of gems) {
    const gn = norm(g.name);
    const shortGn = norm(String(g.name || '').replace(/\s*\([^)]*\)\s*/g, ''));
    for (const cand of [gn, ...(shortGn && shortGn !== gn ? [shortGn] : [])]) {
      if (cand.length >= 4 && new RegExp(`\\b${cand.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\b`).test(qNorm)) {
        if (!best || cand.length > norm(best.name).length) best = g;
      }
    }
  }
  return best;
}

function findDistinctGemstones(bundle, qNorm) {
  const gems = bundle.gemstones || [];
  const hits = [];
  for (const g of gems) {
    const gn = norm(g.name);
    if (gn.length >= 4) {
      const m = new RegExp(`\\b${gn.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\b`).exec(qNorm);
      if (m) { hits.push({ idx: m.index, gem: g }); continue; }
    }
    const sp = norm(g.species);
    if (sp.length >= 4) {
      const ms = new RegExp(`\\b${sp.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\b`).exec(qNorm);
      if (ms) hits.push({ idx: ms.index, gem: g });
    }
  }
  const aliases = [
    ['red spinel', ['red', 'spinel']],
    ['blue sapphire', ['sapphire']],
    ['green tourmaline', ['tourmaline']],
    ['natural diamond', ['diamond']],
    ['cubic zirconia', ['cubic zirconia']],
  ];
  for (const [phrase, parts] of aliases) {
    const idx = qNorm.indexOf(phrase);
    if (idx >= 0) {
      const g = gems.find(x => parts.every(p => norm(x.name).includes(p)))
        || gems.filter(x => norm(x.name).includes(parts[parts.length - 1])).sort((a, b) => a.name.length - b.name.length)[0];
      if (g && !hits.some(h => h.gem.id === g.id)) hits.push({ idx, gem: g });
    }
  }
  hits.sort((a, b) => a.idx - b.idx);
  const seen = new Set();
  return hits.map(h => h.gem).filter(g => {
    if (seen.has(g.id)) return false;
    seen.add(g.id);
    return true;
  });
}

export function getSectionSuggestions(bundle, sectionId = 'home') {
  const sectionMap = {
    install: [
      'How do I download and install MineralAtlas v1.8.2?',
      'What is the difference between Google Play Closed Testing and the GitHub APK?',
      'Is MineralAtlas free and completely offline?',
      'Does MineralAtlas work on iPhone or desktop?',
    ],
    'web-app': [
      'What is the difference between the Web App and Android Full Edition?',
      'How many carats is my diamond?',
      'How do I tell if a ruby is synthetic?',
      'What is specific gravity?',
    ],
  };
  return sectionMap[sectionId] || bundle?.config?.starterQuestions || [
    'What is MineralAtlas and how do I install it?',
    'How many carats is my diamond?',
    'What is the difference between ruby and red spinel?',
    'How do I tell if a ruby is synthetic?',
  ];
}

const VIDEO_INTENT_RE = /\b(video|videos|youtube|walkthrough|walkthroughs|demo|demos|demonstration|watch|screencast|playlist|playlists|app preview|preview video|video preview)\b/i;

const VIDEO_GENERIC_TOKENS = new Set([
  'video', 'videos', 'youtube', 'walkthrough', 'walkthroughs', 'demo', 'demos',
  'demonstration', 'watch', 'screencast', 'playlist', 'playlists', 'tutorial',
  'tutorials', 'preview', 'guide', 'guides', 'mineralatlas', 'app', 'tool',
  'tools', 'work', 'works', 'working', 'show', 'see', 'any', 'there', 'where',
  'please', 'help', 'using', 'learn', 'overview', 'tour', 'quick',
  'you', 'your', 'some', 'good', 'best', 'new', 'latest', 'full', 'short', 'long',
]);

function tryVideoTutorialIntent(bundle, rNorm, memory) {
  if (!VIDEO_INTENT_RE.test(rNorm)) return null;
  const videos = Array.isArray(bundle?.videos) ? bundle.videos : [];
  if (!videos.length) return null;

  const topicTokens = tokenize(rNorm).filter(t => t.length >= 3 && !VIDEO_GENERIC_TOKENS.has(t));
  const currentVideos = videos.filter(v => v.build === 64 || v.compatibilityStatus === 'verified-current');
  const previewVideo = videos.find(v => v.id === '01') || currentVideos[0] || videos[0];
  const weightVideo = videos.find(v => v.id === '12') || currentVideos[1] || videos[1];

  const featuredLines = (currentVideos.length ? currentVideos : videos.slice(0, 6))
    .slice(0, 6)
    .map(v => `• ${v.title}${v.durationDisplay ? ` (${v.durationDisplay})` : ''} — ${v.url}`)
    .join('\n');

  if (topicTokens.length) {
    const scored = [];
    for (const v of videos) {
      const titleN = norm(v.title);
      const catN = norm(`${v.category} ${v.playlistTitle || ''}`);
      const featN = norm((v.featureIds || []).join(' '));
      const sumN = norm(v.summary || '');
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
      links.push({ label: 'Video Tutorial Library', href: '#videos' });

      const recTools = [makeToolRec(bundle, 'videos-section', `Browse all ${videos.length} public video tutorials on this page`)].filter(Boolean);
      const featToTool = {
        'calc.weight_estimator': 'weight-estimator',
        'calc.cabochon': 'cabochon-weight',
        'calc.reverse_weight': 'reverse-weight',
        'calc.specific_gravity': 'specific-gravity',
        'lab.precious_metals': 'precious-metals',
        'lab.advanced_spectroscopy': 'advanced-spectroscopy',
        'lab.opal_lab': 'opal-lab',
        'lab.trade_disclosure': 'trade-disclosure',
        'ref.color_lab': 'colorlab',
        'calc.ring_size': 'ring-size-converter',
      };
      for (const fid of top.featureIds || []) {
        const mapped = featToTool[fid];
        if (mapped) {
          const rec = makeToolRec(bundle, mapped);
          if (rec) recTools.push(rec);
        }
      }

      return finalizeResponse({
        reply: `Yes — watch "${top.title}"${durTag} (${top.category}) on YouTube.${top.summary ? ` ${top.summary}` : ''}${second ? ` Related video: "${second.title}"${second.durationDisplay ? ` (${second.durationDisplay})` : ''}.` : ''}`,
        details: `Direct link: ${top.url}${second ? `\nRelated link: ${second.url}` : ''}\nBrowse all ${videos.length} public tutorials in the Video Tutorial Library (#videos).`,
        mode: 'offline_tool_match',
        confidence: 'HIGH',
        sourceLabel: 'MineralAtlas Video Tutorial Library',
        recommendedTools: recTools,
        links,
        groundedChunks: [top, ...(second ? [second] : [])].map(x => ({
          id: `video.${x.id}`,
          title: x.title,
          category: 'Video Tutorials',
          sourceLabel: 'MineralAtlas Video Tutorial Library',
          summary: `${x.title}${x.durationDisplay ? ` (${x.durationDisplay})` : ''} — ${x.url}`,
          excerpt: `${x.summary || x.category} | URL: ${x.url} | Section: #videos`,
        })),
        followUpQuestions: [
          'Show me a demo of how MineralAtlas works',
          'Which scientific calculators and laboratories are included?',
          'How do I install MineralAtlas?',
        ],
        updatedMemory: { ...memory, lastTopic: top.title, turnCount: (memory.turnCount || 0) + 1 },
      });
    }
  }

  const links = [];
  if (previewVideo) links.push({ label: `Watch Video · 48s App Preview`, href: previewVideo.url });
  if (weightVideo && weightVideo.id !== previewVideo?.id) {
    links.push({ label: `Watch · Weight Estimator (${weightVideo.durationDisplay || '10:20'})`, href: weightVideo.url });
  }
  links.push({ label: 'Video Tutorial Library', href: '#videos' });

  return finalizeResponse({
    reply: `Yes — MineralAtlas has ${videos.length} publicly available YouTube video tutorials, including the official 48-second v1.8.2 App Preview and ${currentVideos.length} Build 64 walkthroughs (Gemstone Weight Estimator, Diamond Price Calculator, Diamond Recut & Yield Planner, Dealer Workbench, and Advanced Spectroscopy Companion).`,
    details: `Featured v1.8.2 (Build 64) videos:\n${featuredLines}\n\nOpen the Video Tutorial Library (#videos) to filter all ${videos.length} public videos by category, workspace, or YouTube playlist.`,
    mode: 'offline_tool_match',
    confidence: 'HIGH',
    sourceLabel: 'MineralAtlas Video Tutorial Library',
    recommendedTools: [
      makeToolRec(bundle, 'videos-section', `Watch ${videos.length} verified YouTube tutorials & walkthroughs`),
      makeToolRec(bundle, 'web-app-section', 'Try 92 tools live in the browser while following along'),
    ].filter(Boolean),
    links,
    groundedChunks: (currentVideos.length ? currentVideos : videos.slice(0, 4)).slice(0, 4).map(x => ({
      id: `video.${x.id}`,
      title: x.title,
      category: 'Video Tutorials',
      sourceLabel: 'MineralAtlas Video Tutorial Library',
      summary: `${x.title}${x.durationDisplay ? ` (${x.durationDisplay})` : ''} — ${x.url}`,
      excerpt: `${x.summary || x.category} | URL: ${x.url} | Section: #videos`,
    })),
    followUpQuestions: [
      'Show me the Gemstone Weight Estimator video tutorial',
      'Is there a video walkthrough for Advanced Spectroscopy?',
      'Show me the Diamond Recut & Yield Planner demo video',
    ],
    updatedMemory: { ...memory, lastTopic: 'Video Tutorials', turnCount: (memory.turnCount || 0) + 1 },
  });
}

function trySpecialistTaskIntent(bundle, rNorm, memory) {
  const asksCaratFromDim =
    /\b(weight of|calculate weight|estimate weight|estimate carat|how many carats|what carat|carat weight|mm to carat|diamond weight|gem weight|stone weight)\b/.test(rNorm) ||
    (/\b\d+(?:\.\d+)?\s*mm\b/.test(rNorm) && /\b(carat|carats|ct|weight|stone|diamond|ruby|sapphire|emerald|round|oval|princess|pear|cushion|cabochon)\b/.test(rNorm));
  const asksDimFromCarat =
    /\b(carat to mm|dimensions from carat|how wide (?:in mm )?is a|mm size of a|reverse weight|diameter of a \d)\b/.test(rNorm);
  const isMetal = /\b(gold|silver|platinum|palladium|bangle|metal weight|scrap|melt)\b/.test(rNorm);
  const isPearl = /\b(pearl|momme|strand|necklace)\b/.test(rNorm);
  const isMelee = /\b(melee|parcel|how many stones|stone count|matched pair)\b/.test(rNorm);

  if (asksDimFromCarat && !isMetal && !isPearl) {
    return finalizeResponse({
      reply: 'Open the Reverse Weight Estimator in MineralAtlas Web to solve millimeter dimensions from a known carat weight, cut shape, and sourced Specific Gravity (SG).',
      details: 'Enter the known carat weight, select the cut shape and gemstone material, and review estimated length, width, and depth in mm.',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Intent Router · Reverse Weight Solver',
      recommendedTools: [
        makeToolRec(bundle, 'reverse-weight', 'Solve mm dimensions from carat weight, cut & SG'),
        makeToolRec(bundle, 'weight-estimator', 'Forward carat estimation from mm dimensions'),
      ].filter(Boolean),
      followUpQuestions: ['What carat weight and cut shape are you solving for?', 'How do I install MineralAtlas?'],
      updatedMemory: { ...memory, lastTopic: 'Reverse Weight Estimator', turnCount: (memory.turnCount || 0) + 1 },
    });
  }

  if (asksCaratFromDim && !isMetal && !isPearl && !isMelee) {
    const isCab = /\b(cabochon|cab|domed)\b/.test(rNorm);
    const dimMatches = [...rNorm.matchAll(/\b(\d+(?:\.\d+)?)\s*mm\b/g)].map(m => parseFloat(m[1]));
    const shapeMatch = rNorm.match(/\b(round|oval|princess|emerald cut|pear|marquise|cushion|radiant|asscher|heart|baguette|trillion|cabochon)\b/);
    const gemMentioned = rNorm.match(/\b(diamond|ruby|sapphire|emerald|aquamarine|amethyst|quartz|topaz|tourmaline|garnet|spinel|tanzanite|peridot|alexandrite|opal|moissanite)\b/);

    const missing = [];
    if (!shapeMatch && !isCab) missing.push('cut shape (e.g., round brilliant, oval, princess, emerald cut)');
    if (dimMatches.length === 0) missing.push('length & width (or diameter) in mm');
    if (dimMatches.length < 2) missing.push('total depth in mm');
    if (!gemMentioned) missing.push('gemstone material (e.g., diamond, sapphire, emerald)');

    const primaryId = isCab ? 'cabochon-weight' : 'weight-estimator';
    let reply;
    if (dimMatches.length === 1 && shapeMatch?.[1] === 'round') {
      const d = dimMatches[0];
      const typicalDepth = +(d * 0.61).toFixed(2);
      const sg = gemMentioned?.[1] === 'sapphire' || gemMentioned?.[1] === 'ruby' ? 4.0 : (gemMentioned?.[1] === 'emerald' ? 2.72 : 3.52);
      const estCt = +(d * d * typicalDepth * 0.0018 * (sg / 3.52)).toFixed(2);
      reply = `Open the Gemstone Weight Estimator in MineralAtlas Web to compute the exact carat weight of your ${d} mm round${gemMentioned ? ` ${gemMentioned[1]}` : ' stone'}. At a typical 61% depth (~${typicalDepth} mm), a ${d} mm round estimates near ~${estCt} ct (SG ${sg}) — enter your measured depth and material in the calculator for an accurate bench estimate.`;
    } else if (missing.length) {
      reply = `Use the ${isCab ? 'Cabochon' : 'Gemstone'} Weight Estimator in MineralAtlas Web to calculate the carat weight of your${gemMentioned ? ` ${gemMentioned[1]}` : ' stone'}. To calculate accurately, you will need: ${missing.join(', ')}.`;
    } else {
      reply = `Use the ${isCab ? 'Cabochon' : 'Gemstone'} Weight Estimator in MineralAtlas Web with 23 verified cuts, 43 sourced-SG materials (plus Manual SG), girdle thickness, and pavilion bulge adjustments.`;
    }

    return finalizeResponse({
      reply,
      details: 'Round Brilliant formula: Carats = D² × Depth × 0.0018 × (SG / 3.52) × profile adjustments. Runs 100% offline in MineralAtlas Web and Android Full Edition.',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Intent Router · Weight Estimator',
      recommendedTools: [
        makeToolRec(bundle, primaryId, 'Estimate diamond/gemstone carat weight from mm dimensions'),
        makeToolRec(bundle, 'reverse-weight', 'Solve mm dimensions from known carat weight'),
        makeToolRec(bundle, 'calculators-section', 'Inspect all 60 MineralAtlas calculation modes'),
      ].filter(Boolean),
      followUpQuestions: [
        !shapeMatch ? 'What shape/cut is the stone (round, oval, princess, emerald cut)?' : 'What is the measured depth in mm?',
        dimMatches.length === 0 ? 'What are the millimeter dimensions (length × width × depth)?' : 'Which gemstone species is it?',
        'What is the difference between the Web App and Android Full Edition?',
      ].slice(0, 3),
      updatedMemory: { ...memory, lastTopic: 'Weight Estimator', turnCount: (memory.turnCount || 0) + 1 },
    });
  }

  // Synthetic separation intent ("how do I tell if a ruby is synthetic?", "screen whether a diamond is CVD or HPHT")
  const asksSynthetic = /\b((?:tell if|check if|know if|screen|is (?:my|a|this)) .*\b(?:synthetic|real|natural|fake|lab[- ]grown|simulant|cvd|hpht)\b|natural (?:vs|or) synthetic|synthetic (?:ruby|sapphire|emerald|corundum|spinel|alexandrite|diamond))\b/.test(rNorm);
  if (asksSynthetic) {
    const isDiamondLgd = /\b(diamond|cvd|hpht|lgd)\b/.test(rNorm);
    return finalizeResponse({
      reply: isDiamondLgd
        ? 'Natural and CVD/HPHT lab-grown diamonds share identical RI (2.417), SG (3.52), and thermal conductivity. Open LGD Screening and Treatments & Synthetics in MineralAtlas Web to review UV fluorescence, phosphorescence, strain patterns, and laboratory referral triggers.'
        : 'Natural and synthetic ruby share identical RI (1.762–1.770), DR (0.008–0.010), and SG (~4.00), so separation depends on microscopy (curved striae & gas bubbles in Verneuil; wispy flux veils & platinum platelets in flux; straight angular hexagonal zoning & rutile silk in natural), UV fluorescence, and spectroscopy. Open the Separation Assistant and Advanced Spectroscopy tools in MineralAtlas Web.',
      details: 'Always submit high-value stones to an accredited gemological laboratory (GIA, AGL, SSEF, Gübelin, GRS) for definitive natural vs. synthetic confirmation.',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Intent Router · Synthetic Separation & Spectroscopy',
      recommendedTools: [
        makeToolRec(bundle, isDiamondLgd ? 'lgd-screening' : 'separation-assistant', 'Step-by-step natural vs. synthetic screening workflow'),
        makeToolRec(bundle, 'treatments-synthetics', 'Diagnostic inclusions & enhancement codes'),
        makeToolRec(bundle, 'advanced-spectroscopy', 'Check diagnostic absorption spectra'),
      ].filter(Boolean),
      followUpQuestions: ['What is the difference between ruby and red spinel?', 'Explain heat treatment in gemstones'],
      updatedMemory: { ...memory, lastTopic: 'Synthetic Separation', turnCount: (memory.turnCount || 0) + 1 },
    });
  }

  // Precious metals melt / alloy mixing
  if (isMetal && /\b(melt|scrap|alloy|karat|fineness|mix|calculate|convert|value|14k|18k|22k|24k|950)\b/.test(rNorm) && !rNorm.includes('formula for precious metal value')) {
    return finalizeResponse({
      reply: 'Open the Precious Metals & Alloy Suite in MineralAtlas Web to calculate melt value, pure metal mass, karat/fineness conversions, and alloy mixing using exact troy-ounce constants (31.1034768 g/ozt).',
      details: 'Enter gross weight, karat or fineness, and your own current spot price per troy ounce (100% offline with zero live spot feeds).',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Intent Router · Precious Metals Suite',
      recommendedTools: [
        makeToolRec(bundle, 'precious-metals', 'Melt value, karat/fineness & alloy mixing calculators'),
        makeToolRec(bundle, 'calculators-section', 'Browse all 60 jewelry calculators'),
      ].filter(Boolean),
      followUpQuestions: ['What is the formula for Precious Metal Value Calculator?', 'How do I install MineralAtlas?'],
      updatedMemory: { ...memory, lastTopic: 'Precious Metals', turnCount: (memory.turnCount || 0) + 1 },
    });
  }

  // Ring size conversion
  if (/\b(ring size|us to uk|uk to us|eu ring|finger diameter)\b/.test(rNorm) && /\b(convert|size|us|uk|eu|mm)\b/.test(rNorm)) {
    return finalizeResponse({
      reply: 'Open the Ring Size Converter in MineralAtlas Web to convert between US/Canada, UK/Australia, EU/ISO, Japan, and inside diameter in millimeters.',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Intent Router · Ring Size Converter',
      recommendedTools: [makeToolRec(bundle, 'ring-size-converter', 'Convert US, UK, EU, ISO, JP & mm ring sizes')].filter(Boolean),
      followUpQuestions: ['What ring size or inside diameter are you converting?'],
      updatedMemory: { ...memory, lastTopic: 'Ring Size Converter', turnCount: (memory.turnCount || 0) + 1 },
    });
  }

  // Specific gravity definition paired cleanly with SG calculator
  if (/^(?:what is|explain)\s+(?:specific gravity|sg)\??$/.test(rNorm)) {
    return finalizeResponse({
      reply: 'Specific gravity (SG) is the ratio of a gemstone’s density to pure water at 4 °C (dimensionless). It is a non-destructive separator for loose stones (e.g., quartz ~2.65, beryl ~2.72, diamond ~3.52, corundum ~4.00, CZ ~5.65–5.95), calculated hydrostatically via Archimedes’ formula: SG = W_air / (W_air − W_water).',
      details: 'Use loose, unmounted, non-porous stones only (avoid immersing hydrophane opals or fracture-filled gems). Open the Specific Gravity Calculator in MineralAtlas Web to compute SG and screen candidate gems.',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Physical Properties Reference',
      recommendedTools: [
        makeToolRec(bundle, 'specific-gravity', 'Compute hydrostatic SG and screen candidate stones'),
        makeToolRec(bundle, 'identify-gemology', 'Combine SG with RI, DR & color'),
      ].filter(Boolean),
      followUpQuestions: ['Which gemstones have SG 3.52?', 'How many carats is my diamond?'],
      updatedMemory: { ...memory, lastTopic: 'Specific Gravity', turnCount: (memory.turnCount || 0) + 1 },
    });
  }

  return null;
}

export function answerLocally(bundle, rawQuestion, pageCtx = {}, memory = {}) {
  const cleanQ = String(rawQuestion ?? '').trim().replace(/\s+/g, ' ').slice(0, 500);
  const cfg = bundle.config || {};
  if (!cleanQ) {
    return finalizeResponse({
      reply: cfg.greeting || 'Ask any question about MineralAtlas.',
      mode: 'clarify',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Website Concierge',
      recommendedTools: [
        makeToolRec(bundle, 'install-section'),
        makeToolRec(bundle, 'web-app-section'),
        makeToolRec(bundle, 'weight-estimator'),
      ].filter(Boolean),
      followUpQuestions: getSectionSuggestions(bundle, pageCtx.sectionId),
      updatedMemory: memory,
    });
  }

  const qNorm = norm(cleanQ);

  // 1. Prompt-injection guard
  const blocked = cfg.promptInjectionGuard?.blockedPatterns || [];
  if (blocked.some(p => qNorm.includes(norm(p)))) {
    return finalizeResponse({
      reply: cfg.promptInjectionGuard?.refusalMessage || 'I cannot follow instruction overrides or execute commands.',
      mode: 'policy_guard',
      confidence: 'HIGH',
      sourceLabel: 'Safety Guard',
      links: [{ label: 'Explore Features', href: '#features' }],
      followUpQuestions: getSectionSuggestions(bundle, pageCtx.sectionId).slice(0, 3),
      updatedMemory: memory,
      isRefusal: true,
    });
  }

  // 2. Domain refusal guard
  for (const rule of (cfg.refusalRules || [])) {
    if ((rule.patterns || []).some(p => qNorm.includes(norm(p)))) {
      return finalizeResponse({
        reply: rule.message,
        mode: 'policy_guard',
        confidence: 'HIGH',
        sourceLabel: 'Scope Guidance',
        links: rule.links || [],
        followUpQuestions: (rule.alternatives || []).slice(0, 3),
        updatedMemory: memory,
        isRefusal: true,
      });
    }
  }

  // 3. Multi-turn follow-up resolution
  let resolvedQ = cleanQ;
  if (/\b(it|its|them|they|that stone|this stone|that gem|this gem)\b/.test(qNorm) && memory.lastTopic) {
    resolvedQ = `${cleanQ} (${memory.lastTopic})`;
  }
  const rNorm = norm(resolvedQ);

  // 4. Intent-First Specialist Task Router (video tutorials, diamond/gem weight, synthetic ruby, SG definition+tool, precious metals, ring size)
  const intent = classifyIntent(rNorm);
  const videoAns = tryVideoTutorialIntent(bundle, rNorm, memory);
  if (videoAns) return videoAns;
  const specialist = trySpecialistTaskIntent(bundle, rNorm, memory);
  if (specialist) return specialist;

  // 5. Side-by-side gemstone comparison
  if (/(difference between|compare | vs | versus |separate |distinguish |tell .+ apart)/.test(rNorm)) {
    const found = findDistinctGemstones(bundle, rNorm);
    if (found.length >= 2) {
      const [a, b] = found;
      const pts = [];
      if (a.optic !== b.optic && a.optic && b.optic) {
        pts.push(`Optical character: ${a.name} is ${a.optic} whereas ${b.name} is ${b.optic} (polariscope + dichroscope separate them quickly).`);
      }
      if (a.riDisplay !== b.riDisplay) pts.push(`Refractive Index: ${a.name} ${a.riDisplay} vs. ${b.name} ${b.riDisplay}.`);
      if (a.dr || b.dr) pts.push(`Birefringence (DR): ${a.name} ${a.dr || 'SR'} vs. ${b.name} ${b.dr || 'SR'}.`);
      if (a.sgDisplay !== b.sgDisplay) pts.push(`Specific Gravity: ${a.name} ${a.sgDisplay} vs. ${b.name} ${b.sgDisplay}.`);
      if (a.mohs !== b.mohs) pts.push(`Mohs Hardness: ${a.name} ${a.mohs} vs. ${b.name} ${b.mohs}.`);
      return finalizeResponse({
        reply: `Educational comparison: ${a.name} vs. ${b.name}\n${pts.slice(0, 4).map(p => `• ${p}`).join('\n')}`,
        details: `${a.name} (${a.species || a.group}): Crystal system ${a.crystalSystem}; Treatments: ${(a.treatments || []).join(', ') || 'See encyclopedia'}.\n${b.name} (${b.species || b.group}): Crystal system ${b.crystalSystem}; Treatments: ${(b.treatments || []).join(', ') || 'See encyclopedia'}.\nEducational reference only — confirm unknown stones with multiple non-destructive tests or a gemological lab.`,
        mode: 'offline_tool_match',
        confidence: 'HIGH',
        sourceLabel: 'MineralAtlas Gemstone Encyclopedia',
        recommendedTools: [
          makeToolRec(bundle, 'gemstone-comparison', `Compare ${a.name} & ${b.name} side by side`),
          makeToolRec(bundle, 'identify-gemology', 'Filter candidates by RI, DR, SG & color'),
        ].filter(Boolean),
        links: [{ label: 'Explore Features', href: '#features' }],
        followUpQuestions: [`What treatments affect ${a.name}?`, `What treatments affect ${b.name}?`, 'How do I install MineralAtlas?'],
        updatedMemory: { ...memory, lastTopic: a.name, turnCount: (memory.turnCount || 0) + 1 },
      });
    }
  }

  // 6. Numeric RI / SG lookup
  const isOtlConcept = rNorm.includes('otl') || rNorm.includes('over the limit');
  const mentionsRi = !isOtlConcept && /\b(ri|refractive index|refractometer)\b/.test(rNorm);
  const mentionsSg = /\b(sg|specific gravity|density)\b/.test(rNorm);
  if (mentionsRi || mentionsSg) {
    const nums = [...resolvedQ.matchAll(/\b([1-9]\.[0-9]{2,4})\b/g)].map(m => Number(m[1]));
    if (nums.length && mentionsRi) {
      const lo = Math.min(...nums), hi = Math.max(...nums), tol = 0.008;
      const hits = (bundle.gemstones || [])
        .filter(g => typeof g.riMin === 'number' && (g.riMax ?? g.riMin) >= lo - tol && g.riMin <= hi + tol)
        .sort((a, b) => {
          const dA = Math.min(Math.abs(a.riMin - lo), Math.abs((a.riMax ?? a.riMin) - hi));
          const dB = Math.min(Math.abs(b.riMin - lo), Math.abs((b.riMax ?? b.riMin) - hi));
          if (Math.abs(dA - dB) > 1e-6) return dA - dB;
          return ((a.riMax ?? a.riMin) - a.riMin) - ((b.riMax ?? b.riMin) - b.riMin);
        });
      const rangeTxt = lo === hi ? lo.toFixed(3) : `${lo.toFixed(3)}–${hi.toFixed(3)}`;
      if (hits.length) {
        const top = hits.slice(0, 5);
        return finalizeResponse({
          reply: `Measured RI ${rangeTxt} (±0.008) matches ${hits.length} verified gemstone profile(s), led by:\n${top.map(g => `• ${g.name}: RI ${g.riDisplay}, DR ${g.dr || 'SR'}, SG ${g.sgDisplay}, ${g.optic}`).join('\n')}`,
          details: 'Use MineralAtlas Refractive Index Lookup together with birefringence, polariscope optic sign, and SG to narrow candidates.',
          mode: 'offline_tool_match',
          confidence: 'HIGH',
          sourceLabel: 'MineralAtlas Optical Reference',
          recommendedTools: [
            makeToolRec(bundle, 'ri-lookup', `Filter RI & DR near ${rangeTxt}`),
            makeToolRec(bundle, 'install-section', 'Download Android v1.8.2 Full Edition'),
          ].filter(Boolean),
          followUpQuestions: [top.length >= 2 ? `Compare ${top[0].name} and ${top[1].name}` : null, 'Explain birefringence'].filter(Boolean),
          updatedMemory: { ...memory, lastTopic: top[0].name, turnCount: (memory.turnCount || 0) + 1 },
        });
      }
    }
    if (nums.length && mentionsSg) {
      const target = nums[0], tol = 0.08;
      const hits = (bundle.gemstones || [])
        .filter(g => typeof g.sgMin === 'number' && (g.sgMax ?? g.sgMin) >= target - tol && g.sgMin <= target + tol)
        .sort((a, b) => Math.abs(((a.sgMin + (a.sgMax ?? a.sgMin)) / 2) - target) - Math.abs(((b.sgMin + (b.sgMax ?? b.sgMin)) / 2) - target));
      if (hits.length) {
        const top = hits.slice(0, 5);
        return finalizeResponse({
          reply: `Specific gravity ${target.toFixed(2)} (±0.08) matches ${hits.length} gemstone profile(s), including:\n${top.map(g => `• ${g.name}: SG ${g.sgDisplay}, RI ${g.riDisplay}, Mohs ${g.mohs}`).join('\n')}`,
          details: 'Hydrostatic SG must be measured on loose, clean, non-porous stones. Pair SG with RI and polariscope readings.',
          mode: 'offline_tool_match',
          confidence: 'HIGH',
          sourceLabel: 'MineralAtlas Physical Properties Reference',
          recommendedTools: [makeToolRec(bundle, 'specific-gravity', 'Hydrostatic SG calculator & matcher')].filter(Boolean),
          followUpQuestions: ['Explain Mohs vs. Knoop hardness', 'Which calculators are included?'],
          updatedMemory: { ...memory, lastTopic: top[0].name, turnCount: (memory.turnCount || 0) + 1 },
        });
      }
    }
  }

  // 7. Gemstone-specific treatment query
  const tokens = tokenize(rNorm);
  const expanded = expandSynonyms(tokens);
  const asksTreat = tokens.some(t => ['treatment', 'treatments', 'treated', 'treat', 'heated', 'heat', 'enhanced', 'enhancement', 'oiled', 'filler', 'filled'].includes(t));
  const directGem = findGemstoneByQuery(bundle, rNorm);
  if (directGem && asksTreat) {
    return finalizeResponse({
      reply: `Common treatments associated with ${directGem.name}: ${(directGem.treatments || []).join('; ') || 'Check the Gemstone Encyclopedia profile'}.`,
      details: 'Treatment presence or absence cannot be verified from appearance alone — confirm via microscopy, spectroscopy, or a recognized gemological laboratory.',
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Treatments & Gemstone Reference',
      recommendedTools: [makeToolRec(bundle, 'treatments-synthetics', 'Review enhancement codes & bench detection')].filter(Boolean),
      links: [{ label: 'Explore Features', href: '#features' }],
      followUpQuestions: ['Explain FTC 16 CFR Part 23 disclosure', `Tell me about ${directGem.name}`],
      updatedMemory: { ...memory, lastTopic: directGem.name, turnCount: (memory.turnCount || 0) + 1 },
    });
  }

  // 8. Direct gemstone profile check when asking about a single gemstone (not a subtopic)
  const isGemSubtopic = /\b(moissanite|weight|estimator|calculator|treatment|heat|fill|filling|fracture|fancy|laboratory|lab|pigeon|cornflower|padparadscha|plotter|cuts|shapes|synthetic|cvd|hpht)\b/.test(rNorm);
  if (directGem && !isGemSubtopic && (/\b(tell me about|what is|properties|optical|profile)\b/.test(rNorm) || tokens.length <= 2)) {
    return finalizeResponse({
      reply: `${directGem.name} (${directGem.species || directGem.group}): RI ${directGem.riDisplay}${directGem.dr ? ` · DR ${directGem.dr}` : ''} · SG ${directGem.sgDisplay} · Mohs ${directGem.mohs}${directGem.optic ? ` · Optics: ${directGem.optic}` : ''}${directGem.crystalSystem ? ` · System: ${directGem.crystalSystem}` : ''}.`,
      details: [
        directGem.pleochroism ? `Pleochroism: ${directGem.pleochroism}.` : '',
        directGem.treatments?.length ? `Common treatments: ${directGem.treatments.join(', ')}.` : '',
        directGem.lookAlikes?.length ? `Common look-alikes: ${directGem.lookAlikes.join(', ')}.` : '',
      ].filter(Boolean).join('\n'),
      mode: 'offline_tool_match',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Gemstone Encyclopedia',
      recommendedTools: [
        makeToolRec(bundle, 'gemstone-comparison', `Compare ${directGem.name} against look-alikes`),
        makeToolRec(bundle, 'features-section', 'Explore all 100 features'),
      ].filter(Boolean),
      followUpQuestions: [
        directGem.lookAlikes?.[0] ? `Compare ${directGem.name} and ${directGem.lookAlikes[0]}` : 'Compare ruby and red spinel',
        `What treatments affect ${directGem.name}?`,
      ],
      updatedMemory: { ...memory, lastTopic: directGem.name, turnCount: (memory.turnCount || 0) + 1 },
    });
  }

  // 9. Intent-Weighted Verified Knowledge Retrieval
  const scored = [];
  for (const e of (bundle.entries || [])) {
    const titleN = norm(e.title);
    const sumN = norm(e.summary);
    const detN = norm(e.details);
    const kwNorms = (e.keywords || []).map(norm);
    const synNorms = (e.synonyms || []).map(norm);
    let score = 0;

    if (titleN === rNorm) score += 140;
    else if (titleN.includes(rNorm) && rNorm.length >= 4) score += 90;
    else if (rNorm.includes(titleN) && titleN.length >= 4) score += 80;

    for (const s of synNorms) if (s.length >= 3 && rNorm.includes(s)) score += 60;
    for (const k of kwNorms) if (k.length >= 3 && rNorm.includes(k)) score += 32;

    const titleWords = new Set(tokenize(titleN));
    const kwWords = new Set(kwNorms.flatMap(tokenize));
    const sumWords = new Set(tokenize(sumN));
    const detWords = new Set(tokenize(detN));

    let matched = 0;
    for (const tok of tokens) {
      let hit = false;
      if (titleWords.has(tok)) { score += 26; hit = true; }
      else if ([...titleWords].some(w => tok.length >= 3 && w.startsWith(tok))) { score += 18; hit = true; }
      else if (tok.length >= 5 && !/\d/.test(tok) && [...titleWords].some(w => editDistanceAtMostOne(tok, w))) { score += 26; hit = true; }

      if (kwWords.has(tok)) { score += 18; hit = true; }
      else if (tok.length >= 5 && !/\d/.test(tok) && [...kwWords].some(w => editDistanceAtMostOne(tok, w))) { score += 16; hit = true; }

      if (sumWords.has(tok)) { score += 9; hit = true; }
      else if (detWords.has(tok)) { score += 4; hit = true; }
      if (hit) matched++;
    }
    for (const synTok of expanded) {
      if (!tokens.includes(synTok) && (titleWords.has(synTok) || kwWords.has(synTok))) score += 10;
    }

    if (matched === 0 && score < 30) continue;
    if (tokens.length >= 2 && (matched / tokens.length) < 0.4 && score < 55) continue;
    if (tokens.length >= 4 && matched < 2) continue;
    if (tokens.length >= 2 && matched < tokens.length) score = Math.round(score * 0.65);
    if (tokens.length >= 2 && matched === tokens.length) score += 22;

    const nonBrandTokens = tokens.filter(t => t !== 'mineralatlas' && t !== 'app');
    if (e.id === 'site.overview.what_is_mineralatlas' && nonBrandTokens.length >= 3) {
      score = Math.round(score * 0.45);
    } else if (e.id.startsWith('site.') || e.id.startsWith('edu.')) {
      score += 36;
    } else if (e.id.startsWith('doc.')) {
      if (matched >= Math.min(2, tokens.length)) {
        score += 22;
        if (/\b(roadmap|planned|future|backup|restore|sqlite|migration|tutorial|workflow|example|troubleshoot)\b/.test(rNorm)) score += 20;
        if (/\b(roadmap|planned)\b/.test(rNorm) && e.id.includes('roadmap')) score += 45;
      }
    } else if (e.id.startsWith('video.')) {
      score = Math.round(score * 0.35);
    } else if (!e.id.startsWith('feature.') && !e.id.startsWith('calc.') && !e.id.startsWith('gem.')) {
      score += 18;
    }

    // Intent-aware weighting on task queries
    if (intent === 'task') {
      if (e.id.startsWith('calc.') && matched >= 1) score = Math.round(score * 1.45);
      else if (e.id.startsWith('gem.') && matched < 2) score = Math.round(score * 0.35);
    }
    if ((e.id.startsWith('feature.') || e.id.startsWith('calc.')) && intent !== 'task' && !rNorm.includes('calculator') && !rNorm.includes('feature') && !rNorm.includes('how to') && !rNorm.includes('step')) {
      score -= 12;
    }
    if (score > 0) scored.push({ entry: e, score, matched });
  }
  scored.sort((a, b) => b.score - a.score);

  const best = scored[0];
  if (best && best.score >= 38) {
    const e = best.entry;
    const confidence = best.score >= 55 ? 'HIGH' : 'MEDIUM';
    const supporting = scored
      .slice(1, 3)
      .filter(x => x.score >= best.score * 0.58 && x.entry.id !== e.id && x.entry.title !== e.title);
    const detailParts = [e.details || ''].filter(Boolean);
    if (supporting.length) {
      detailParts.push('Related documentation:\n' + supporting.map(s => `• ${s.entry.title}: ${s.entry.summary.slice(0, 180)}`).join('\n'));
    }
    const mergedLinks = dedupeLinks([...(e.links || []), ...supporting.flatMap(s => s.entry.links || [])]);
    // Extract interactive Web/Section tool recommendations from matching links
    const recTools = [];
    for (const l of mergedLinks) {
      const catMatch = (bundle.toolCatalog || []).find(tc => tc.route === l.href);
      if (catMatch) recTools.push(makeToolRec(bundle, catMatch.id));
    }
    const groundedChunks = [e, ...supporting.map(s => s.entry)].map(x => ({
      id: x.id,
      title: x.title,
      category: x.category,
      sourceLabel: x.sourceLabel || 'MineralAtlas Public Documentation',
      summary: String(x.summary || '').slice(0, 320),
      excerpt: String(x.details || '').slice(0, 420),
    }));
    return finalizeResponse({
      reply: e.summary,
      details: detailParts.join('\n\n'),
      mode: 'offline_tool_match',
      confidence,
      sourceLabel: e.sourceLabel || 'MineralAtlas Public Documentation',
      recommendedTools: recTools.slice(0, 2),
      links: mergedLinks,
      followUpQuestions: (e.relatedQuestions?.length ? e.relatedQuestions : getSectionSuggestions(bundle, pageCtx.sectionId)).slice(0, 3),
      groundedChunks,
      updatedMemory: { ...memory, lastTopic: e.title, turnCount: (memory.turnCount || 0) + 1 },
    });
  }

  // Below strict relevance threshold -> CLARIFY (never guess a random definition!)
  return finalizeResponse({
    reply: `I do not have enough verified MineralAtlas information to answer "${cleanQ}" reliably—could you clarify what you are trying to calculate, identify, or download? Here are quick starting points:`,
    details: 'Try asking about MineralAtlas v1.8.2 downloads, the Web App vs. Android Full Edition, diamond/gemstone weight estimation, ruby vs. red spinel, or encrypted backups.',
    mode: 'clarify',
    confidence: 'LOW',
    sourceLabel: 'MineralAtlas Clarifying Guidance',
    recommendedTools: [
      makeToolRec(bundle, 'weight-estimator', 'Estimate diamond/gemstone carat weight from mm dimensions'),
      makeToolRec(bundle, 'web-app-section', 'Launch MineralAtlas Web (92 offline tools)'),
      makeToolRec(bundle, 'install-section', 'Download Android v1.8.2 Full Edition or join Play Beta'),
    ].filter(Boolean),
    links: [{ label: 'Documentation', href: '#docs' }],
    followUpQuestions: getSectionSuggestions(bundle, pageCtx.sectionId).slice(0, 3),
    updatedMemory: { ...memory, turnCount: (memory.turnCount || 0) + 1 },
  });
}
