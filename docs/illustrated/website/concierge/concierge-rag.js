/**
 * MineralAtlas Website AI Concierge — Offline Deterministic Retrieval Engine (Pure ES Module, zero DOM)
 *
 * Strictly scoped to the public-facing MineralAtlas website (https://roshanravan.omg.lol/MineralAtlas/).
 * Lazy-loads ./knowledge-index.json on demand and answers visitor questions offline with:
 * - Prompt-injection defense & domain refusal rules
 * - Website section contextual awareness
 * - Side-by-side gemstone comparison across 91 verified profiles (name & species matching)
 * - Numeric RI & SG range lookup
 * - Weighted exact, prefix, keyword, synonym & 1-edit typo retrieval across 318 verified entries
 * - Confidence-aware responses (HIGH / MEDIUM / LOW) & strictly allowlisted website links
 */

const INDEX_URL = new URL('./knowledge-index.json', import.meta.url).href;

let _bundle = null;
let _inflight = null;

const STOP_WORDS = new Set([
  'the', 'and', 'for', 'with', 'that', 'this', 'what', 'when', 'where', 'which',
  'does', 'how', 'can', 'are', 'from', 'into', 'about', 'tell', 'give', 'show',
  'please', 'explain', 'mean', 'means', 'between', 'your', 'have', 'has', 'use',
  'of', 'is', 'in', 'to', 'on', 'at', 'by', 'an', 'or', 'as', 'do', 'my', 'me',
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
};

const ALLOWED_EXTERNAL_HOSTS = new Set([
  'github.com',
  'youtu.be',
  'www.youtube.com',
  'ko-fi.com',
  'roshanravan.omg.lol',
  'roshanravan.url.lol',
]);

export function sanitizeLink(link) {
  if (!link || typeof link.href !== 'string') return null;
  const href = link.href.trim();
  const label = String(link.label ?? '').trim().slice(0, 64);
  if (!label || !href) return null;
  // Allow relative hash anchors, ./web/, and privacy.html
  if (href.startsWith('#') || href.startsWith('./web/') || href === 'privacy.html') {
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

function norm(s) {
  return String(s ?? '')
    .toLowerCase()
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

function dedupeLinks(links) {
  const seen = new Set();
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
      'Does MineralAtlas Web work offline on iPhone and desktop?',
      'Which scientific calculators and laboratories are included?',
      'How do I install MineralAtlas on Android?',
    ],
    calculators: [
      'Which jewelry engineering calculators are included?',
      'How is mounted gemstone weight calculated?',
      'How is 18K gold melt value calculated?',
      'Can I try the calculators in the Web App?',
    ],
    videos: [
      'Where can I watch video tutorials and the v1.8.2 preview?',
      'What is new in v1.8.2 (Build 64)?',
      'What is MineralAtlas and how do I install it?',
      'What is the difference between ruby and red spinel?',
    ],
  };
  return sectionMap[sectionId] || bundle?.config?.starterQuestions || [
    'What is MineralAtlas and how do I install it?',
    'What is the difference between the Web App and Android Full Edition?',
    'What is the difference between ruby and red spinel?',
    'Which scientific calculators and laboratories are included?',
  ];
}

export function answerLocally(bundle, rawQuestion, pageCtx = {}, memory = {}) {
  const cleanQ = String(rawQuestion ?? '').trim().replace(/\s+/g, ' ').slice(0, 500);
  const cfg = bundle.config || {};
  if (!cleanQ) {
    return {
      answer: cfg.greeting || 'Ask any question about MineralAtlas.',
      details: '',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Website Concierge',
      links: [],
      followUps: getSectionSuggestions(bundle, pageCtx.sectionId),
      updatedMemory: memory,
      isRefusal: false,
    };
  }

  const qNorm = norm(cleanQ);

  // 1. Prompt-injection guard
  const blocked = cfg.promptInjectionGuard?.blockedPatterns || [];
  if (blocked.some(p => qNorm.includes(norm(p)))) {
    return {
      answer: cfg.promptInjectionGuard?.refusalMessage || 'I cannot follow instruction overrides or execute commands.',
      details: '',
      confidence: 'HIGH',
      sourceLabel: 'Safety Guard',
      links: [{ label: 'Explore Features', href: '#features', external: false }],
      followUps: getSectionSuggestions(bundle, pageCtx.sectionId).slice(0, 3),
      updatedMemory: memory,
      isRefusal: true,
    };
  }

  // 2. Domain refusal guard
  for (const rule of (cfg.refusalRules || [])) {
    if ((rule.patterns || []).some(p => qNorm.includes(norm(p)))) {
      return {
        answer: rule.message,
        details: '',
        confidence: 'HIGH',
        sourceLabel: 'Scope Guidance',
        links: dedupeLinks(rule.links),
        followUps: (rule.alternatives || []).slice(0, 3),
        updatedMemory: memory,
        isRefusal: true,
      };
    }
  }

  // 3. Multi-turn follow-up resolution
  let resolvedQ = cleanQ;
  if (/\b(it|its|them|they|that stone|this stone|that gem|this gem)\b/.test(qNorm) && memory.lastTopic) {
    resolvedQ = `${cleanQ} (${memory.lastTopic})`;
  }
  const rNorm = norm(resolvedQ);

  // 4. Side-by-side gemstone comparison
  if (/(difference between|compare | vs | versus |separate |distinguish )/.test(rNorm)) {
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
      return {
        answer: `Educational comparison: ${a.name} vs. ${b.name}\n${pts.slice(0, 4).map(p => `• ${p}`).join('\n')}`,
        details: `${a.name} (${a.species || a.group}): Crystal system ${a.crystalSystem}; Treatments: ${(a.treatments || []).join(', ') || 'See encyclopedia'}.\n${b.name} (${b.species || b.group}): Crystal system ${b.crystalSystem}; Treatments: ${(b.treatments || []).join(', ') || 'See encyclopedia'}.\nEducational reference only — confirm unknown stones with multiple non-destructive tests or a gemological lab.`,
        confidence: 'HIGH',
        sourceLabel: 'MineralAtlas Gemstone Encyclopedia',
        links: dedupeLinks([
          { label: 'Gemstone Compare (Web)', href: './web/#gemstone-comparison' },
          { label: 'Explore Features', href: '#features' },
        ]),
        followUps: [`What treatments affect ${a.name}?`, `What treatments affect ${b.name}?`, 'How do I install MineralAtlas?'],
        updatedMemory: { ...memory, lastTopic: a.name, turnCount: (memory.turnCount || 0) + 1 },
        isRefusal: false,
      };
    }
  }

  // 5. Numeric RI / SG lookup (skip conceptual OTL meaning questions)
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
        return {
          answer: `Measured RI ${rangeTxt} (±0.008) matches ${hits.length} verified gemstone profile(s), led by:\n${top.map(g => `• ${g.name}: RI ${g.riDisplay}, DR ${g.dr || 'SR'}, SG ${g.sgDisplay}, ${g.optic}`).join('\n')}`,
          details: 'Use MineralAtlas Refractive Index Lookup (3,243 mineral & GIA Chart records) together with birefringence, polariscope optic sign, and SG to narrow candidates.',
          confidence: 'HIGH',
          sourceLabel: 'MineralAtlas Optical Reference',
          links: dedupeLinks([
            { label: 'RI Lookup (Web)', href: './web/#ri-lookup' },
            { label: 'Download Android v1.8.2', href: '#install' },
          ]),
          followUps: [top.length >= 2 ? `Compare ${top[0].name} and ${top[1].name}` : null, 'Explain birefringence'].filter(Boolean),
          updatedMemory: { ...memory, lastTopic: top[0].name, turnCount: (memory.turnCount || 0) + 1 },
          isRefusal: false,
        };
      }
    }
    if (nums.length && mentionsSg) {
      const target = nums[0], tol = 0.08;
      const hits = (bundle.gemstones || [])
        .filter(g => typeof g.sgMin === 'number' && (g.sgMax ?? g.sgMin) >= target - tol && g.sgMin <= target + tol)
        .sort((a, b) => Math.abs(((a.sgMin + (a.sgMax ?? a.sgMin)) / 2) - target) - Math.abs(((b.sgMin + (b.sgMax ?? b.sgMin)) / 2) - target));
      if (hits.length) {
        const top = hits.slice(0, 5);
        return {
          answer: `Specific gravity ${target.toFixed(2)} (±0.08) matches ${hits.length} gemstone profile(s), including:\n${top.map(g => `• ${g.name}: SG ${g.sgDisplay}, RI ${g.riDisplay}, Mohs ${g.mohs}`).join('\n')}`,
          details: 'Hydrostatic SG must be measured on loose, clean, non-porous stones. Pair SG with RI and polariscope readings.',
          confidence: 'HIGH',
          sourceLabel: 'MineralAtlas Physical Properties Reference',
          links: dedupeLinks([{ label: 'SG Calculator (Web)', href: './web/#specific-gravity' }]),
          followUps: ['Explain Mohs vs. Knoop hardness', 'Which calculators are included?'],
          updatedMemory: { ...memory, lastTopic: top[0].name, turnCount: (memory.turnCount || 0) + 1 },
          isRefusal: false,
        };
      }
    }
  }

  // 6. Gemstone-specific treatment query
  const tokens = tokenize(rNorm);
  const expanded = expandSynonyms(tokens);
  const asksTreat = tokens.some(t => ['treatment', 'treatments', 'treated', 'treat', 'heated', 'heat', 'enhanced', 'enhancement', 'oiled', 'filler', 'filled'].includes(t));
  const directGem = findGemstoneByQuery(bundle, rNorm);
  if (directGem && asksTreat) {
    return {
      answer: `Common treatments associated with ${directGem.name}: ${(directGem.treatments || []).join('; ') || 'Check the Gemstone Encyclopedia profile'}.`,
      details: 'Treatment presence or absence cannot be verified from appearance alone — confirm via microscopy, spectroscopy, or a recognized gemological laboratory.',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Treatments & Gemstone Reference',
      links: dedupeLinks([
        { label: 'Treatments & Codes (Web)', href: './web/#treatments-synthetics' },
        { label: 'Explore Features', href: '#features' },
      ]),
      followUps: ['Explain FTC 16 CFR Part 23 disclosure', `Tell me about ${directGem.name}`],
      updatedMemory: { ...memory, lastTopic: directGem.name, turnCount: (memory.turnCount || 0) + 1 },
      isRefusal: false,
    };
  }

  // Direct gemstone profile check when query explicitly asks about a single gemstone (and not a subtopic like moissanite/treatment/calculator/lab)
  const isGemSubtopic = /\b(moissanite|weight|estimator|calculator|treatment|heat|fill|filling|fracture|fancy|laboratory|lab|pigeon|cornflower|padparadscha|plotter|cuts|shapes|synthetic|cvd|hpht)\b/.test(rNorm);
  if (directGem && !isGemSubtopic && (/\b(tell me about|what is|properties|optical|profile)\b/.test(rNorm) || tokens.length <= 2)) {
    return {
      answer: `${directGem.name} (${directGem.species || directGem.group}): RI ${directGem.riDisplay}${directGem.dr ? ` · DR ${directGem.dr}` : ''} · SG ${directGem.sgDisplay} · Mohs ${directGem.mohs}${directGem.optic ? ` · Optics: ${directGem.optic}` : ''}${directGem.crystalSystem ? ` · System: ${directGem.crystalSystem}` : ''}.`,
      details: [
        directGem.pleochroism ? `Pleochroism: ${directGem.pleochroism}.` : '',
        directGem.treatments?.length ? `Common treatments: ${directGem.treatments.join(', ')}.` : '',
        directGem.lookAlikes?.length ? `Common look-alikes: ${directGem.lookAlikes.join(', ')}.` : '',
      ].filter(Boolean).join('\n'),
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Gemstone Encyclopedia',
      links: dedupeLinks([
        { label: 'Gemstone Encyclopedia (Web)', href: './web/#gemstone-encyclopedia' },
        { label: 'Explore Features', href: '#features' },
      ]),
      followUps: [
        directGem.lookAlikes?.[0] ? `Compare ${directGem.name} and ${directGem.lookAlikes[0]}` : 'Compare ruby and red spinel',
        `What treatments affect ${directGem.name}?`,
      ],
      updatedMemory: { ...memory, lastTopic: directGem.name, turnCount: (memory.turnCount || 0) + 1 },
      isRefusal: false,
    };
  }

  // 7. Ranked verified knowledge retrieval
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
    if (e.id === 'site.overview' && nonBrandTokens.length >= 3) {
      // Do not let the generic overview FAQ override specific technical/doc queries
      score = Math.round(score * 0.45);
    } else if (e.id.startsWith('site.') || e.id.startsWith('edu.')) {
      score += 36;
    } else if (e.id.startsWith('doc.')) {
      if (matched >= Math.min(2, tokens.length)) {
        score += 22;
        if (/\b(roadmap|planned|future|backup|restore|sqlite|migration|tutorial|workflow|example|troubleshoot)\b/.test(rNorm)) score += 20;
        if (/\b(roadmap|planned)\b/.test(rNorm) && e.id.includes('roadmap')) score += 45;
      }
    } else if (!e.id.startsWith('feature.') && !e.id.startsWith('calc.') && !e.id.startsWith('gem.')) {
      score += 18;
    }
    if ((e.id.startsWith('feature.') || e.id.startsWith('calc.')) && !rNorm.includes('calculator') && !rNorm.includes('feature') && !rNorm.includes('how to') && !rNorm.includes('step')) score -= 12;
    if (score > 0) scored.push({ entry: e, score });
  }
  scored.sort((a, b) => b.score - a.score);

  const best = scored[0];
  if (directGem && (!best || best.entry.id === `gem.${directGem.id}` || best.score < 45)) {
    return {
      answer: `${directGem.name} (${directGem.species || directGem.group}): RI ${directGem.riDisplay}${directGem.dr ? ` · DR ${directGem.dr}` : ''} · SG ${directGem.sgDisplay} · Mohs ${directGem.mohs}${directGem.optic ? ` · Optics: ${directGem.optic}` : ''}${directGem.crystalSystem ? ` · System: ${directGem.crystalSystem}` : ''}.`,
      details: [
        directGem.pleochroism ? `Pleochroism: ${directGem.pleochroism}.` : '',
        directGem.treatments?.length ? `Common treatments: ${directGem.treatments.join(', ')}.` : '',
        directGem.lookAlikes?.length ? `Common look-alikes: ${directGem.lookAlikes.join(', ')}.` : '',
      ].filter(Boolean).join('\n'),
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Gemstone Encyclopedia',
      links: dedupeLinks([
        { label: 'Gemstone Encyclopedia (Web)', href: './web/#gemstone-encyclopedia' },
        { label: 'Explore Features', href: '#features' },
      ]),
      followUps: [
        directGem.lookAlikes?.[0] ? `Compare ${directGem.name} and ${directGem.lookAlikes[0]}` : 'Compare ruby and red spinel',
        `What treatments affect ${directGem.name}?`,
      ],
      updatedMemory: { ...memory, lastTopic: directGem.name, turnCount: (memory.turnCount || 0) + 1 },
      isRefusal: false,
    };
  }

  if (best && best.score >= 26) {
    const e = best.entry;
    const confidence = best.score >= 55 ? 'HIGH' : (best.score >= 32 ? 'MEDIUM' : 'LOW');
    const prefix = confidence === 'MEDIUM' ? `Closest verified match (${e.title}): ` : '';
    const supporting = scored
      .slice(1, 3)
      .filter(x => x.score >= best.score * 0.58 && x.entry.id !== e.id && x.entry.title !== e.title);
    const detailParts = [e.details || ''].filter(Boolean);
    if (supporting.length) {
      detailParts.push('Related documentation:\n' + supporting.map(s => `• ${s.entry.title}: ${s.entry.summary.slice(0, 180)}`).join('\n'));
    }
    const mergedLinks = dedupeLinks([...(e.links || []), ...supporting.flatMap(s => s.entry.links || [])]).slice(0, 3);
    const groundedChunks = [e, ...supporting.map(s => s.entry)].map(x => ({
      id: x.id,
      title: x.title,
      category: x.category,
      sourceLabel: x.sourceLabel || 'MineralAtlas Public Documentation',
      summary: String(x.summary || '').slice(0, 320),
      excerpt: String(x.details || '').slice(0, 420),
    }));
    return {
      answer: `${prefix}${e.summary}`,
      details: detailParts.join('\n\n'),
      confidence,
      sourceLabel: e.sourceLabel || 'MineralAtlas Public Documentation',
      links: mergedLinks,
      followUps: (e.relatedQuestions?.length ? e.relatedQuestions : getSectionSuggestions(bundle, pageCtx.sectionId)).slice(0, 3),
      groundedChunks,
      updatedMemory: { ...memory, lastTopic: e.title, turnCount: (memory.turnCount || 0) + 1 },
      isRefusal: false,
    };
  }

  return {
    answer: `I do not have enough verified information to answer "${cleanQ}" reliably. Try asking about MineralAtlas downloads, the Web App vs. Android Full Edition, specific calculators, tutorials, or a gemological property such as ruby vs. spinel or birefringence.`,
    details: 'MineralAtlas AI answers strictly from verified public MineralAtlas documentation and never fabricates features, measurements, or prices.',
    confidence: 'LOW',
    sourceLabel: 'MineralAtlas Website Concierge',
    links: dedupeLinks([
      { label: 'Feature Explorer', href: '#features' },
      { label: 'Downloads & Install', href: '#install' },
      { label: 'Documentation', href: '#docs' },
    ]),
    followUps: getSectionSuggestions(bundle, pageCtx.sectionId).slice(0, 3),
    updatedMemory: { ...memory, turnCount: (memory.turnCount || 0) + 1 },
    isRefusal: false,
  };
}
