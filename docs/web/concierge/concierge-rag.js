/**
 * MineralAtlas Scientific Assistant — Offline Deterministic Scientific RAG Engine (Pure ES Module, zero DOM)
 *
 * Strictly scoped to MineralAtlas Web (https://roshanravan.omg.lol/MineralAtlas/web/).
 * Lazy-loads ./knowledge-index.json on demand and provides:
 * - Prompt-injection defense & domain refusal guardrails
 * - Live read-only workstation route context ("How do I use this calculator?", "Explain this formula")
 * - Side-by-side gemstone comparison across 91 verified profiles (RI, DR, SG, Mohs, crystal system, optics)
 * - Deep single-gemstone scientific profile lookup
 * - Numeric RI, SG & Mohs range lookups
 * - Multi-turn follow-up context (treatment / inclusions / optics follow-ups)
 * - Weighted exact, prefix, keyword, synonym & 1-edit typo retrieval across 511 entries
 * - Strictly allowlisted workstation (#route) & site links
 */

const INDEX_URL = new URL('./knowledge-index.json', import.meta.url).href;

let _bundle = null;
let _inflight = null;

const STOP_WORDS = new Set([
  'the', 'and', 'for', 'with', 'that', 'this', 'what', 'when', 'where', 'which',
  'does', 'how', 'can', 'are', 'from', 'into', 'about', 'tell', 'give', 'show',
  'please', 'explain', 'mean', 'means', 'between', 'your', 'have', 'has', 'use',
  'of', 'is', 'in', 'to', 'on', 'at', 'by', 'an', 'or', 'as', 'do', 'my', 'me', 'a', 'its', 'it',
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
};

const ALLOWED_EXTERNAL_HOSTS = new Set([
  'roshanravan.omg.lol',
  'github.com',
  'youtu.be',
  'www.youtube.com',
]);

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

function normalize(s) {
  return String(s ?? '')
    .toLowerCase()
    .replace(/[’']/g, "'")
    .replace(/[^a-z0-9.\-+#/\s]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

function tokenize(s) {
  return normalize(s)
    .split(/[\s/]+/)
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

export async function loadKnowledgeIndex() {
  if (_bundle) return _bundle;
  if (_inflight) return _inflight;
  _inflight = fetch(INDEX_URL, { cache: 'default' })
    .then(r => {
      if (!r.ok) throw new Error(`HTTP ${r.status}`);
      return r.json();
    })
    .then(data => {
      data._indexed = (data.entries || []).map(e => {
        const titleNorm = normalize(e.title);
        const kwNorm = normalize((e.keywords || []).join(' '));
        const bodyNorm = normalize(`${e.summary || ''} ${e.details || ''}`);
        const tokens = new Set([...tokenize(titleNorm), ...tokenize(kwNorm), ...tokenize(bodyNorm)]);
        return { entry: e, titleNorm, kwNorm, bodyNorm, tokens };
      });
      _bundle = data;
      return data;
    })
    .finally(() => { _inflight = null; });
  return _inflight;
}

export function getToolSuggestions(bundle, route) {
  const r = String(route || 'home').replace(/^#/, '');
  const map = {
    'weight-estimator': [
      'How do I use this calculator?',
      'Explain this formula',
      'What does specific gravity indicate?',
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
      'Explain karat and fineness conversion',
      'Explain this formula',
      'How do I convert ring sizes?',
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
      'How do I distinguish ruby from red spinel?',
      'Which identification tool should I use?',
      'What is the difference between natural and synthetic ruby?',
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
    'How do I distinguish ruby from red spinel?',
    'Explain birefringence',
    'Compare moissanite and diamond',
    'Which identification tool should I use?',
  ];
}

function checkGuards(bundle, normQ) {
  const guard = bundle.config?.promptInjectionGuard;
  if (guard?.blockedPatterns?.some(p => normQ.includes(p.toLowerCase()))) {
    return {
      answer: guard.refusalMessage,
      details: '',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Scientific Assistant Policy',
      links: [sanitizeLink({ label: 'Tool Hub', href: '#home' })].filter(Boolean),
      followUps: ['How do I distinguish ruby from red spinel?', 'Explain birefringence'],
      isRefusal: true,
    };
  }
  for (const rule of bundle.config?.refusalRules || []) {
    if ((rule.patterns || []).some(p => normQ.includes(p.toLowerCase()))) {
      return {
        answer: rule.message,
        details: '',
        confidence: 'HIGH',
        sourceLabel: 'MineralAtlas Scientific Scope & Accuracy Policy',
        links: (rule.links || []).map(sanitizeLink).filter(Boolean),
        followUps: (rule.alternatives || []).slice(0, 3),
        isRefusal: true,
      };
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

function formatGemComparison(a, b) {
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
  return {
    answer: summary,
    details: table + (notes.length ? '\n\n' + notes.join('\n') : ''),
    confidence: 'HIGH',
    sourceLabel: 'MineralAtlas Verified Gemstone Encyclopedia (91 profiles)',
    links: [
      sanitizeLink({ label: 'Gemstone Comparison', href: '#gemstone-comparison' }),
      sanitizeLink({ label: 'Gemstone Identification', href: '#identify-gemology' }),
      sanitizeLink({ label: 'Refractometer Guide', href: '#refractometer' }),
    ].filter(Boolean),
    followUps: [
      `How is ${a.name.toLowerCase()} treated?`,
      `What are ${b.name.toLowerCase()} inclusions?`,
      'Explain birefringence',
    ],
    isRefusal: false,
    updatedMemory: { lastGem: a.name, lastGems: [a.name, b.name] },
  };
}

function formatSingleGemProfile(g) {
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
  return {
    answer: summary,
    details: lines.join('\n'),
    confidence: 'HIGH',
    sourceLabel: 'MineralAtlas Verified Gemstone Encyclopedia (91 profiles)',
    links: [
      sanitizeLink({ label: 'Gemstone Encyclopedia', href: '#ref-gemstone-encyclopedia' }),
      sanitizeLink({ label: 'Gem Property Atlas', href: '#ref-gem-atlas' }),
      sanitizeLink({ label: 'Gemstone Comparison', href: '#calc-compare' }),
    ].filter(Boolean),
    followUps: [
      `How is ${g.name.toLowerCase()} treated?`,
      `Compare ${g.name.toLowerCase()} and ${g.name.toLowerCase() === 'ruby' ? 'red spinel' : 'quartz'}`,
      'Which identification tool should I use?',
    ],
    isRefusal: false,
    updatedMemory: { lastGem: g.name },
  };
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
      return {
        answer: `Verified gemstones near RI ${val.toFixed(3)} (${hits.length} matches): ${hits.slice(0, 6).map(g => g.name).join(', ')}.`,
        details: `Matches within ±0.012 RI tolerance:\n• ${list}\n\nConfirm candidates using birefringence (DR), optic sign, SG, and microscopy in RI Lookup (#calc-ri-lookup).`,
        confidence: 'HIGH',
        sourceLabel: 'MineralAtlas Numeric RI Lookup',
        links: [
          sanitizeLink({ label: 'RI Lookup', href: '#calc-ri-lookup' }),
          sanitizeLink({ label: 'Gemstone Identification', href: '#identify-gemology' }),
        ].filter(Boolean),
        followUps: ['Explain birefringence', 'Which identification tool should I use?'],
        isRefusal: false,
      };
    }
  }
  const sgMatch = normQ.match(/\b(?:sg|specific gravity|density)\s*(?:of|is|=|near|around)?\s*(\d\.\d{1,3})\b/);
  if (sgMatch) {
    const val = parseFloat(sgMatch[1]);
    const hits = (bundle.gemstones || []).filter(g => g.sgRange && val >= g.sgRange[0] - 0.08 && val <= g.sgRange[1] + 0.08);
    if (hits.length) {
      const list = hits.slice(0, 10).map(g => `${g.name} (SG ${g.sg}, RI ${g.ri || 'n/a'}, Mohs ${g.mohs || 'n/a'})`).join('\n• ');
      return {
        answer: `Verified gemstones near SG ${val.toFixed(2)} (${hits.length} matches): ${hits.slice(0, 6).map(g => g.name).join(', ')}.`,
        details: `Matches within ±0.08 SG tolerance:\n• ${list}\n\nPair SG with RI and polariscope testing in Specific Gravity Calculator (#specific-gravity).`,
        confidence: 'HIGH',
        sourceLabel: 'MineralAtlas Numeric SG Lookup',
        links: [
          sanitizeLink({ label: 'Specific Gravity Calculator', href: '#specific-gravity' }),
          sanitizeLink({ label: 'Gemstone Identification', href: '#identify-gemology' }),
        ].filter(Boolean),
        followUps: ['What does specific gravity indicate?', 'Which identification tool should I use?'],
        isRefusal: false,
      };
    }
  }
  const mohsMatch = normQ.match(/\bmohs\s*(?:hardness)?\s*(?:of|is|=)?\s*(\d(?:\.\d)?|10)\b/);
  if (mohsMatch) {
    const val = parseFloat(mohsMatch[1]);
    const hits = (bundle.gemstones || []).filter(g => g.mohsRange && val >= g.mohsRange[0] - 0.25 && val <= g.mohsRange[1] + 0.25);
    if (hits.length) {
      return {
        answer: `Verified gemstones near Mohs ${val}: ${hits.slice(0, 8).map(g => g.name).join(', ')} (${hits.length} matches).`,
        details: '• ' + hits.slice(0, 10).map(g => `${g.name} (Mohs ${g.mohs}, SG ${g.sg || 'n/a'}, RI ${g.ri || 'n/a'})`).join('\n• '),
        confidence: 'HIGH',
        sourceLabel: 'MineralAtlas Mohs Hardness Lookup',
        links: [sanitizeLink({ label: 'Mohs & Knoop Reference', href: '#mohs-reference' })].filter(Boolean),
        followUps: ['Explain Mohs vs Knoop hardness', 'Explain the seven crystal systems'],
        isRefusal: false,
      };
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

  // Prefer a curated FAQ specifically explaining this calculator/formula if available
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
      return {
        answer: `[Active Tool: ${tool.name}] ${faq.summary}`,
        details: faq.details || '',
        confidence: 'HIGH',
        sourceLabel: `MineralAtlas Web Active Tool Context (#${route})`,
        links: (faq.links || []).map(sanitizeLink).filter(Boolean),
        followUps: faq.followUps || ['Which identification tool should I use?'],
        isRefusal: false,
      };
    }
  }

  // Otherwise compose contextual answer directly from tool descriptor + matching formula entries
  const toolTokens = tokenize(tool.name);
  const matchingFormulas = (bundle.entries || [])
    .filter(e => e.kind === 'formula' && toolTokens.some(t => normalize(e.title).includes(t)))
    .slice(0, 3);
  const formulaNotes = matchingFormulas.map(f => `• ${f.summary}`).join('\n');
  return {
    answer: `You are viewing ${tool.name} (#${route}, ${tool.category}): ${tool.summary}`,
    details: (tool.androidOnly
      ? `Android-Only Gate: ${tool.androidReason}`
      : 'This tool runs 100% client-side in MineralAtlas Web with zero server calls.') +
      (formulaNotes ? `\n\nRelated verified formulas:\n${formulaNotes}` : ''),
    confidence: 'HIGH',
    sourceLabel: `MineralAtlas Web Active Tool Context (#${route})`,
    links: [
      sanitizeLink({ label: tool.shortName, href: `#${route}` }),
      sanitizeLink({ label: 'Tool Hub', href: '#home' }),
    ].filter(Boolean),
    followUps: ['Which identification tool should I use?', 'How do I compare two gemstones?'],
    isRefusal: false,
  };
}

function tryGemFollowUp(bundle, normQ, memory) {
  if (!memory?.lastGem) return null;
  const g = (bundle.gemstones || []).find(x => x.name === memory.lastGem);
  if (!g) return null;
  const hasPronoun = /\b(it|its|that stone|this gem|this stone|them)\b/.test(normQ);
  if (!hasPronoun) return null;
  if (/\b(treat|treated|treatment|enhance|heat|fill)\b/.test(normQ) && g.treatments) {
    return {
      answer: `Common treatments for ${g.name}: ${g.treatments}`,
      details: g.inclusions ? `Diagnostic inclusions to inspect: ${g.inclusions}` : '',
      confidence: 'HIGH',
      sourceLabel: `MineralAtlas Follow-Up (${g.name})`,
      links: [sanitizeLink({ label: 'Treatments & Synthetics', href: '#ref-treatments' })].filter(Boolean),
      followUps: [`What are ${g.name.toLowerCase()} inclusions?`, 'Which identification tool should I use?'],
      isRefusal: false,
      updatedMemory: memory,
    };
  }
  if (/\b(inclusion|inclusions|microscop|inside|clarity)\b/.test(normQ) && g.inclusions) {
    return {
      answer: `Diagnostic inclusions in ${g.name}: ${g.inclusions}`,
      details: g.separations ? `Key separations: ${g.separations}` : '',
      confidence: 'HIGH',
      sourceLabel: `MineralAtlas Follow-Up (${g.name})`,
      links: [sanitizeLink({ label: 'Colored Stone Clarity', href: '#lab-colored-clarity' })].filter(Boolean),
      followUps: [`How is ${g.name.toLowerCase()} treated?`, 'How do I compare two gemstones?'],
      isRefusal: false,
      updatedMemory: memory,
    };
  }
  return null;
}

export function answerLocally(bundle, rawQuestion, pageCtx = {}, memory = {}) {
  const q = String(rawQuestion ?? '').trim();
  const normQ = normalize(q);
  if (!normQ) {
    return {
      answer: bundle.config?.greeting || 'Ask a mineralogy, gemology, formula, or workstation question.',
      details: '',
      confidence: 'HIGH',
      sourceLabel: 'MineralAtlas Scientific Assistant',
      links: [sanitizeLink({ label: 'Tool Hub', href: '#home' })].filter(Boolean),
      followUps: getToolSuggestions(bundle, pageCtx.route),
      isRefusal: false,
    };
  }

  // 1. Prompt-injection & refusal guardrails
  const blocked = checkGuards(bundle, normQ);
  if (blocked) return blocked;

  // 2. Active workstation tool context ("How do I use this calculator?", "Explain this formula")
  const ctxAns = tryActiveToolContext(bundle, normQ, pageCtx);
  if (ctxAns) return ctxAns;

  // 3. Multi-turn follow-up on previous gemstone
  const followAns = tryGemFollowUp(bundle, normQ, memory);
  if (followAns) return followAns;

  // 4. Numeric RI / SG / Mohs lookup
  const numAns = tryNumericLookup(bundle, normQ);
  if (numAns) return numAns;

  // 5. Side-by-side gemstone comparison (2 distinct gems mentioned)
  const gemsInQ = findDistinctGemstones(bundle, normQ);
  const isCompareIntent = /\b(compare|versus|vs|difference|distinguish|separate|between|or)\b/.test(normQ);
  if (gemsInQ.length >= 2 && (isCompareIntent || gemsInQ.length === 2)) {
    return formatGemComparison(gemsInQ[0], gemsInQ[1]);
  }

  // 6. Direct single-gemstone scientific profile query (unless specifically asking about treatments/synthetics/trade color/cuts)
  const isSpecificSubtopic = /\b(synthetic|natural vs|treatment|heat|fracture|fill|pigeon blood|cornflower|padparadscha|royal blue|santa maria|calculator|weight|formula|plotter|cuts|shapes|moissanite|cvd|hpht|lab-grown|lab grown|simulant)\b/.test(normQ);
  if (gemsInQ.length === 1 && !isSpecificSubtopic) {
    const g = gemsInQ[0];
    if (/\b(what is|tell me about|properties|optical|ri|sg|hardness|profile|specs|details)\b/.test(normQ) || tokenize(normQ).length <= 2) {
      return formatSingleGemProfile(g);
    }
  }

  // 7. Weighted retrieval across all 511 indexed entries (with synonym & 1-edit typo expansion)
  const baseTokens = tokenize(normQ);
  const expanded = new Set(baseTokens);
  for (const t of baseTokens) {
    for (const syn of DOMAIN_SYNONYMS[t] || []) expanded.add(syn);
  }
  const expandedList = [...expanded];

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
        // 1-edit typo tolerance against indexed tokens (5+ char tokens only)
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

    // Strongly prefer curated FAQs over short 1-sentence glossary entries when all or most query terms match
    if (e.kind === 'faq' && tokenHits >= 1 && (tokenHits === baseTokens.length || exactHits >= 2)) score += 95;
    else if (e.kind === 'faq' && exactHits >= 1 && baseTokens.length <= 2) score += 50;
    if (e.kind === 'doc_section' && /\b(tutorial|step|steps|workflow|example|how to|guide|troubleshoot|walkthrough|procedure|protocol)\b/.test(normQ) && tokenHits >= 2) score += 26;
    if (e.kind === 'treatment' && /\b(cvd|hpht|lab-grown|synthetic|simulant|heat|fracture|fill)\b/.test(normQ) && tokenHits >= 1) score += 34;
    if (e.kind === 'trade_color' && tokenHits >= 2) score += 28;
    if (e.kind === 'formula' && /\b(formula|equation|calculate|compute)\b/.test(normQ)) score += 16;
    if (e.toolId && pageCtx?.route && e.toolId === String(pageCtx.route).replace(/^#/, '')) score += 18;

    if (score >= 20) scored.push({ entry: e, score, tokenHits });
  }

  scored.sort((a, b) => b.score - a.score);
  const top = scored[0];

  // Fallback to single gem profile if a gem was mentioned and entry match is weak
  if ((!top || top.score < 32) && gemsInQ.length === 1) {
    return formatSingleGemProfile(gemsInQ[0]);
  }

  if (!top || top.score < 26) {
    return {
      answer: "I don't have verified MineralAtlas scientific knowledge matching that exact question, and I will not fabricate scientific values or formulas. Try asking about a gemstone separation (e.g., ruby vs. red spinel), optical property (birefringence, RI, SG, dispersion), treatment, or any of the 92 MineralAtlas Web tools.",
      details: 'You can also browse all 99 cataloged tools in the Tool Hub (#home) or search the 4,144-species Mineralogy index (#ref-mineralogy) and Gemology Dictionary (#gem-dictionary).',
      confidence: 'LOW',
      sourceLabel: 'MineralAtlas Scientific Honesty Guardrail',
      links: [
        sanitizeLink({ label: 'Tool Hub', href: '#home' }),
        sanitizeLink({ label: 'Gemology Dictionary', href: '#gem-dictionary' }),
        sanitizeLink({ label: 'Gemstone Identification', href: '#identify-gemology' }),
      ].filter(Boolean),
      followUps: getToolSuggestions(bundle, pageCtx.route),
      isRefusal: false,
    };
  }

  const e = top.entry;
  const conf = top.score >= 46 ? 'HIGH' : 'MEDIUM';
  const related = scored
    .slice(1, 3)
    .filter(x => x.score >= top.score * 0.55 && x.entry.title !== e.title);
  const detailsParts = [];
  if (e.details) detailsParts.push(e.details);
  if (related.length) {
    detailsParts.push('Related verified documentation:\n' + related.map(r => `• ${r.entry.title}: ${r.entry.summary.slice(0, 170)}`).join('\n'));
  }

  const groundedChunks = [e, ...related.map(r => r.entry)].map(x => ({
    id: x.id,
    title: x.title,
    category: x.category,
    sourceLabel: x.sourceLabel || `MineralAtlas Web Knowledge · ${x.category}`,
    summary: String(x.summary || '').slice(0, 320),
    excerpt: String(x.details || '').slice(0, 420),
  }));
  const mergedLinks = [...(e.links || []), ...related.flatMap(r => r.entry.links || [])]
    .map(sanitizeLink)
    .filter(Boolean)
    .filter((l, idx, arr) => arr.findIndex(x => x.href === l.href) === idx)
    .slice(0, 3);

  const nextMem = gemsInQ.length ? { lastGem: gemsInQ[0].name } : memory;
  return {
    answer: e.summary,
    details: detailsParts.join('\n\n'),
    confidence: conf,
    sourceLabel: e.sourceLabel || `MineralAtlas Web Knowledge · ${e.category}`,
    links: mergedLinks,
    followUps: (e.followUps || []).slice(0, 3),
    groundedChunks,
    isRefusal: false,
    updatedMemory: nextMem,
  };
}
