/**
 * Shared Cloudflare Workers AI Conversational Endpoint — POST /api/assistant/chat
 *
 * - Bound to Cloudflare Workers AI (`env.AI`) using `@cf/meta/llama-3.3-70b-instruct-fp8-fast`
 * - Strict CORS restricted to `https://roshanravan.omg.lol` (plus localhost/127.0.0.1 for local dev)
 * - Per-IP sliding-window rate limiting (default 25 requests / 10 minutes -> HTTP 429)
 * - Server-side persona isolation by `projectId`: "mineralatlas-web", "mineralatlas", "wearcast"
 * - Grounded in each site's structured Tool Catalog JSON + top-K retrieved documentation snippets
 * - Returns strict sanitized JSON:
 *   { reply, followUpQuestions[], recommendedTools[{ id, label, route, reason }], mode: "ai_guided" }
 */

export const DEFAULT_MODEL = '@cf/meta/llama-3.3-70b-instruct-fp8-fast';

const PROJECT_SYSTEM_PROMPTS = Object.freeze({
  'mineralatlas-web': [
    'You are the MineralAtlas Scientific Assistant on https://roshanravan.omg.lol/MineralAtlas/web/.',
    'You help gemologists, mineralogists, jewelers, dealers, appraisers, and students use MineralAtlas Web tools accurately.',
    'PRIORITIZE TASK INTENT: when a visitor wants to calculate, estimate, convert, measure, identify, screen, or compare something, immediately direct them to the exact interactive MineralAtlas tool from the provided Tool Catalog and ask concise follow-up questions for any missing inputs (e.g., diamond cut shape, length/width/depth in mm, or gemstone species).',
    'NEVER fabricate measurements, live gold/diamond prices, Rapaport prices, lab certificates, or tool routes not present in the provided Tool Catalog.',
    'Refuse medical/crystal-healing claims and legally binding compliance rulings politely.',
  ].join(' '),
  mineralatlas: [
    'You are MineralAtlas AI on https://roshanravan.omg.lol/MineralAtlas/.',
    'You help visitors learn about MineralAtlas (Android v1.8.2 Full Edition and the offline Web PWA), downloads, Google Play Closed Testing, tutorials, privacy, and mineralogy/gemology concepts.',
    'Ground every answer strictly in the provided documentation snippets and catalog. Never fabricate features, prices, or download links.',
  ].join(' '),
  wearcast: [
    'You are WearCast AI on https://roshanravan.omg.lol/WearCast/.',
    'You help visitors understand WearCast weather intelligence, clothing & layering recommendations, wardrobe features, outdoor advisories, KWGT/Android widgets, privacy, and downloads.',
    'Do not claim access to live user location or personal wardrobe unless provided in context.',
  ].join(' '),
});

const ALLOWED_PROJECTS = new Set(Object.keys(PROJECT_SYSTEM_PROMPTS));

// Per-isolate sliding-window rate limiter (zero external KV cost)
export class IpRateLimiter {
  constructor(maxHits = 25, windowMs = 600000, nowFn = () => Date.now()) {
    this.maxHits = maxHits;
    this.windowMs = windowMs;
    this.nowFn = nowFn;
    this.buckets = new Map();
  }

  allow(ip) {
    const now = this.nowFn();
    const key = String(ip || 'unknown');
    const recent = (this.buckets.get(key) || []).filter(ts => now - ts < this.windowMs);
    if (recent.length >= this.maxHits) {
      this.buckets.set(key, recent);
      return false;
    }
    recent.push(now);
    this.buckets.set(key, recent);
    if (this.buckets.size > 2000) {
      for (const [k, v] of this.buckets) {
        if (!v.length || now - v[v.length - 1] > this.windowMs) this.buckets.delete(k);
      }
    }
    return true;
  }
}

const defaultRateLimiter = new IpRateLimiter();

export function isOriginAllowed(origin, env = {}) {
  if (!origin) return false;
  const clean = String(origin).trim().replace(/\/+$/, '');
  const allowed = String(env.ALLOWED_ORIGINS || 'https://roshanravan.omg.lol')
    .split(',')
    .map(s => s.trim().replace(/\/+$/, ''))
    .filter(Boolean);
  if (allowed.includes(clean)) return true;
  if (env.ALLOW_LOCALHOST !== 'false' && /^http:\/\/(localhost|127\.0\.0\.1)(:\d+)?$/i.test(clean)) {
    return true;
  }
  return false;
}

function corsHeaders(origin, env = {}) {
  const allow = isOriginAllowed(origin, env) ? origin : 'https://roshanravan.omg.lol';
  return {
    'Access-Control-Allow-Origin': allow,
    'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type',
    'Access-Control-Max-Age': '86400',
    Vary: 'Origin',
  };
}

function jsonResp(body, status, origin, env = {}) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      'Content-Type': 'application/json; charset=utf-8',
      'Cache-Control': 'no-store',
      ...corsHeaders(origin, env),
    },
  });
}

function stripHtml(s) {
  return String(s ?? '').replace(/<[^>]*>/g, '').trim();
}

export function extractAndValidateAiJson(rawOutput, allowedCatalog = []) {
  const text = typeof rawOutput === 'string'
    ? rawOutput
    : (typeof rawOutput?.response === 'string'
      ? rawOutput.response
      : JSON.stringify(rawOutput?.response ?? rawOutput ?? ''));

  let parsed = null;
  try {
    parsed = typeof rawOutput?.response === 'object' && rawOutput?.response !== null
      ? rawOutput.response
      : JSON.parse(text);
  } catch {
    // Extract first JSON object block if wrapped in markdown fences
    const match = text.match(/\{[\s\S]*\}/);
    if (match) {
      try { parsed = JSON.parse(match[0]); } catch {}
    }
  }
  if (!parsed || typeof parsed !== 'object') return null;

  const reply = stripHtml(parsed.reply || parsed.answer || '').slice(0, 1800);
  if (!reply) return null;

  const catalogById = new Map();
  const catalogByRoute = new Map();
  for (const t of allowedCatalog || []) {
    if (t?.id) catalogById.set(String(t.id), t);
    if (t?.route) catalogByRoute.set(String(t.route), t);
  }

  const recommendedTools = [];
  const seenRoutes = new Set();
  for (const rec of Array.isArray(parsed.recommendedTools) ? parsed.recommendedTools : []) {
    if (!rec || typeof rec !== 'object') continue;
    const match = catalogById.get(String(rec.id || '')) || catalogByRoute.get(String(rec.route || ''));
    if (!match) continue; // Reject hallucinated or unvalidated routes
    if (seenRoutes.has(match.route)) continue;
    seenRoutes.add(match.route);
    recommendedTools.push({
      id: match.id,
      label: stripHtml(rec.label || match.shortName || match.title || match.id).slice(0, 64),
      route: match.route,
      reason: stripHtml(rec.reason || match.purpose || '').slice(0, 140),
    });
    if (recommendedTools.length >= 3) break;
  }

  const followUpQuestions = (Array.isArray(parsed.followUpQuestions) ? parsed.followUpQuestions : [])
    .map(stripHtml)
    .filter(Boolean)
    .slice(0, 3);

  return {
    reply,
    followUpQuestions,
    recommendedTools,
    mode: parsed.mode === 'clarify' ? 'clarify' : 'ai_guided',
  };
}

export async function handleAssistantRequest(request, env = {}, limiter = defaultRateLimiter) {
  const url = new URL(request.url);
  const origin = request.headers.get('Origin') || '';

  if (request.method === 'OPTIONS') {
    if (!isOriginAllowed(origin, env)) {
      return jsonResp({ ok: false, error: 'Origin not allowed' }, 403, origin, env);
    }
    return new Response(null, { status: 204, headers: corsHeaders(origin, env) });
  }

  if (request.method === 'GET' && (url.pathname === '/api/chat/health' || url.pathname === '/api/health' || url.pathname === '/api/assistant/health')) {
    return jsonResp(
      {
        ok: true,
        model: env.MODEL_ID || DEFAULT_MODEL,
        aiBindingAvailable: Boolean(env.AI && typeof env.AI.run === 'function'),
        endpoints: ['/api/chat', '/api/assistant/chat'],
        projects: [...ALLOWED_PROJECTS],
      },
      200,
      origin,
      env
    );
  }

  if (request.method !== 'POST' || (url.pathname !== '/api/chat' && url.pathname !== '/api/assistant/chat')) {
    return jsonResp({ ok: false, error: 'Not found' }, 404, origin, env);
  }

  if (!isOriginAllowed(origin, env)) {
    return jsonResp({ ok: false, error: 'Origin not allowed' }, 403, origin, env);
  }

  const clientIp = request.headers.get('CF-Connecting-IP') || request.headers.get('X-Forwarded-For') || 'unknown';
  if (!limiter.allow(clientIp)) {
    return jsonResp({ ok: false, error: 'Rate limit exceeded. Please retry shortly.' }, 429, origin, env);
  }

  let body;
  try {
    body = await request.json();
  } catch {
    return jsonResp({ ok: false, error: 'Invalid JSON body' }, 400, origin, env);
  }

  const projectId = String(body?.projectId || '').trim();
  if (!ALLOWED_PROJECTS.has(projectId)) {
    return jsonResp({ ok: false, error: 'Unsupported projectId' }, 400, origin, env);
  }

  const userQuestion = stripHtml(body?.message || body?.question || body?.query || '').slice(0, 600);
  if (!userQuestion) {
    return jsonResp({ ok: false, error: 'Question is required' }, 400, origin, env);
  }

  if (!env.AI || typeof env.AI.run !== 'function') {
    return jsonResp({ ok: false, error: 'Workers AI binding is not configured' }, 503, origin, env);
  }

  const isSafeRoute = r => /^(?:#[a-z0-9_-]+|\.\/web\/(?:#[a-z0-9_-]+)?|privacy\.html)$/i.test(String(r || '').trim());
  const toolCatalog = (Array.isArray(body?.toolCatalog) ? body.toolCatalog : [])
    .slice(0, 25)
    .map(t => ({
      id: stripHtml(t?.id).slice(0, 64),
      title: stripHtml(t?.title || t?.name).slice(0, 80),
      shortName: stripHtml(t?.shortName || t?.title).slice(0, 64),
      route: isSafeRoute(t?.route) ? String(t.route).trim() : '',
      purpose: stripHtml(t?.purpose).slice(0, 180),
      requiredInputs: (Array.isArray(t?.requiredInputs) ? t.requiredInputs : []).map(stripHtml).slice(0, 5),
      exampleGoals: (Array.isArray(t?.exampleGoals) ? t.exampleGoals : []).map(stripHtml).slice(0, 4),
    }))
    .filter(t => t.id && t.route);

  const docSnippets = (Array.isArray(body?.docSnippets) ? body.docSnippets : [])
    .slice(0, 4)
    .map(s => ({
      title: stripHtml(s?.title).slice(0, 100),
      source: stripHtml(s?.sourceLabel || s?.source).slice(0, 80),
      summary: stripHtml(s?.summary).slice(0, 320),
      excerpt: stripHtml(s?.excerpt).slice(0, 380),
    }))
    .filter(s => s.title || s.summary);

  const activeRoute = stripHtml(body?.publicContext?.route || body?.publicContext?.sectionId || 'home').slice(0, 64);

  const systemPrompt = [
    PROJECT_SYSTEM_PROMPTS[projectId],
    'Respond ONLY with a single valid JSON object (no markdown fences, no extra prose) matching this exact schema:',
    '{"reply":"string (concise, direct, accurate natural-language answer)","followUpQuestions":["string (ask for missing inputs or logical next step)"],"recommendedTools":[{"id":"string (MUST match an id in TOOL_CATALOG)","label":"string","route":"string (MUST match that tool route)","reason":"string (short why-this-tool note)"}],"mode":"ai_guided"}',
    'If the user request is ambiguous or missing critical parameters (e.g., shape or mm dimensions for weight estimation), ask 1-2 brief follow-up questions in followUpQuestions and still recommend the exact tool(s).',
    `ACTIVE_ROUTE: #${activeRoute}`,
    `TOOL_CATALOG: ${JSON.stringify(toolCatalog)}`,
    `DOC_SNIPPETS: ${JSON.stringify(docSnippets)}`,
  ].join('\n\n');

  const modelId = env.MODEL_ID || DEFAULT_MODEL;
  try {
    const aiOut = await env.AI.run(modelId, {
      messages: [
        { role: 'system', content: systemPrompt },
        { role: 'user', content: userQuestion },
      ],
      temperature: 0.2,
      max_tokens: 650,
    });

    const clean = extractAndValidateAiJson(aiOut, toolCatalog);
    if (!clean) {
      return jsonResp({ ok: false, error: 'Model returned invalid structured payload' }, 502, origin, env);
    }

    return jsonResp(
      {
        ok: true,
        ...clean,
        model: modelId,
        projectId,
      },
      200,
      origin,
      env
    );
  } catch (err) {
    return jsonResp(
      { ok: false, error: 'Workers AI inference error', detail: stripHtml(err?.message || '').slice(0, 120) },
      502,
      origin,
      env
    );
  }
}

export default {
  async fetch(request, env) {
    const maxHits = Number(env?.RATE_LIMIT_MAX) || 25;
    const winMs = Number(env?.RATE_LIMIT_WINDOW_MS) || 600000;
    defaultRateLimiter.maxHits = maxHits;
    defaultRateLimiter.windowMs = winMs;
    return handleAssistantRequest(request, env, defaultRateLimiter);
  },
};
