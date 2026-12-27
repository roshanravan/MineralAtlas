/**
 * MineralAtlas Scientific Assistant — Hybrid Provider Adapter (Pure ES Module, zero DOM)
 *
 * v2.1 Hybrid Intent-First Architecture:
 * 1. Tier 1 (Online): Shared Cloudflare Workers AI (`POST /api/assistant/chat`) running
 *    `@cf/meta/llama-3.3-70b-instruct-fp8-fast`, grounded in the structured Tool Catalog JSON
 *    and top-K retrieved documentation snippets. Returns structured JSON:
 *    `{ reply, followUpQuestions[], recommendedTools[{ id, label, route, reason }], mode: "ai_guided" }`
 *    -> renders calibrated badge: `AI GUIDED`.
 * 2. Tier 2 (Offline / Automatic Fallback): Upgraded Intent-First Offline Router (`concierge-rag.js`)
 *    -> renders calibrated badge: `OFFLINE TOOL MATCH`, `CLARIFY`, or `POLICY GUARD`.
 *    NEVER displays a misleading `VERIFIED` badge on low-confidence or mismatched hits.
 */

import {
  loadKnowledgeIndex,
  answerLocally,
  getToolSuggestions,
  sanitizeLink,
  badgeForMode,
} from './concierge-rag.js';

export const CLOUDFLARE_WEB_CONCIERGE_CONTRACT = Object.freeze({
  apiSchemaVersion: '2.1',
  projectId: 'mineralatlas-web',
  endpointPath: '/api/assistant/chat',
  model: '@cf/meta/llama-3.3-70b-instruct-fp8-fast',
  enabledByDefault: false,
  endpoint: '',
  turnstileSiteKey: '',
  timeoutMs: 12000,
  maxRequestsPerMinute: 12,
});

export class RateLimiter {
  constructor(maxPerMinute = 12, nowFn = () => Date.now()) {
    this.maxPerMinute = maxPerMinute;
    this.nowFn = nowFn;
    this.timestamps = [];
  }

  allow() {
    const now = this.nowFn();
    this.timestamps = this.timestamps.filter(ts => now - ts < 60000);
    if (this.timestamps.length >= this.maxPerMinute) return false;
    this.timestamps.push(now);
    return true;
  }

  remaining() {
    const now = this.nowFn();
    this.timestamps = this.timestamps.filter(ts => now - ts < 60000);
    return Math.max(0, this.maxPerMinute - this.timestamps.length);
  }
}

export function readWebConciergeConfig(globalObj = globalThis) {
  const custom = globalObj?.MINERALATLAS_WEB_CONCIERGE_CONFIG;
  if (!custom || typeof custom !== 'object') return { ...CLOUDFLARE_WEB_CONCIERGE_CONTRACT };
  const rawEp = String(custom.endpoint || custom.workerEndpoint || '').trim();
  const validEp = /^https?:\/\/[^\s]+$/.test(rawEp) && (rawEp.startsWith('https://') || /^http:\/\/(localhost|127\.0\.0\.1)(:\d+)?\//i.test(rawEp))
    ? rawEp
    : '';
  const enabled = Boolean(validEp && custom.enabled !== false);
  return {
    apiSchemaVersion: CLOUDFLARE_WEB_CONCIERGE_CONTRACT.apiSchemaVersion,
    projectId: CLOUDFLARE_WEB_CONCIERGE_CONTRACT.projectId,
    enabledByDefault: false,
    enabled,
    endpoint: enabled ? validEp : '',
    turnstileSiteKey: typeof custom.turnstileSiteKey === 'string' ? custom.turnstileSiteKey.trim() : '',
    timeoutMs: Number.isFinite(custom.timeoutMs) && custom.timeoutMs >= 2000 && custom.timeoutMs <= 30000
      ? custom.timeoutMs
      : CLOUDFLARE_WEB_CONCIERGE_CONTRACT.timeoutMs,
    maxRequestsPerMinute: Number.isFinite(custom.maxRequestsPerMinute) && custom.maxRequestsPerMinute >= 1 && custom.maxRequestsPerMinute <= 60
      ? custom.maxRequestsPerMinute
      : CLOUDFLARE_WEB_CONCIERGE_CONTRACT.maxRequestsPerMinute,
    turnstileTokenProvider: typeof custom.turnstileTokenProvider === 'function' ? custom.turnstileTokenProvider : null,
  };
}

export function sanitizeHostedResponse(raw, fallbackLinks = [], fallbackTools = [], toolsMap = null) {
  if (!raw || typeof raw !== 'object') return null;
  const rawReply = typeof raw.reply === 'string' ? raw.reply : (typeof raw.answer === 'string' ? raw.answer : '');
  const stripHtml = s => String(s ?? '').replace(/<[^>]*>/g, '').trim();
  const reply = stripHtml(rawReply).slice(0, 2200);
  if (!reply) return null;

  const safeTools = [];
  const seenRoutes = new Set();
  const rawTools = Array.isArray(raw.recommendedTools) ? raw.recommendedTools : [];
  for (const t of rawTools) {
    if (!t || typeof t !== 'object') continue;
    const route = String(t.route || (t.id ? `#${t.id}` : '')).trim();
    if (!/^#[a-z0-9_-]+$/i.test(route)) continue;
    const tid = route.slice(1);
    if (toolsMap && !toolsMap[tid]) continue;
    if (seenRoutes.has(route)) continue;
    seenRoutes.add(route);
    safeTools.push({
      id: tid,
      label: stripHtml(t.label || toolsMap?.[tid]?.shortName || tid).slice(0, 64),
      route,
      reason: stripHtml(t.reason || toolsMap?.[tid]?.summary || '').slice(0, 140),
    });
    if (safeTools.length >= 3) break;
  }

  const finalTools = safeTools.length ? safeTools : (fallbackTools || []).slice(0, 3);
  const safeLinks = Array.isArray(raw.links)
    ? raw.links.map(sanitizeLink).filter(Boolean).slice(0, 3)
    : fallbackLinks;
  const rawFollows = Array.isArray(raw.followUpQuestions)
    ? raw.followUpQuestions
    : (Array.isArray(raw.followUps) ? raw.followUps : []);
  const safeFollowUps = rawFollows.map(stripHtml).filter(Boolean).slice(0, 3);

  const mode = raw.mode === 'clarify' ? 'clarify' : 'ai_guided';
  return {
    reply,
    answer: reply,
    details: stripHtml(raw.details || '').slice(0, 1800),
    mode,
    badge: badgeForMode(mode),
    confidence: mode === 'clarify' ? 'LOW' : 'HIGH',
    sourceLabel: stripHtml(raw.sourceLabel || 'Cloudflare Workers AI · Llama 3.3 70B'),
    recommendedTools: finalTools,
    links: safeLinks,
    followUpQuestions: safeFollowUps,
    followUps: safeFollowUps,
    isRefusal: Boolean(raw.isRefusal),
    provider: 'cloudflare-workers-ai',
    transport: 'cloudflare-workers-ai',
  };
}

export class LocalScientificConciergeProvider {
  constructor() {
    this.id = 'local-intent-router-v2.1';
    this.offlineCapable = true;
    this.loadMs = 0;
  }

  async ready() {
    const t0 = performance.now();
    const bundle = await loadKnowledgeIndex();
    if (!this.loadMs) this.loadMs = Math.max(1, Math.round(performance.now() - t0));
    return bundle;
  }

  async intro(pageCtx = {}) {
    const bundle = await this.ready();
    const r = String(pageCtx.route || 'home').replace(/^#/, '');
    const activeTool = bundle.toolsMap?.[r] || null;
    return {
      greeting: bundle.config?.greeting || 'Welcome to MineralAtlas Scientific Assistant.',
      suggestions: getToolSuggestions(bundle, r),
      activeTool,
      entryCount: bundle.entries?.length || 0,
      loadMs: this.loadMs,
    };
  }

  async ask(question, pageCtx = {}, memory = {}) {
    const bundle = await this.ready();
    const t0 = performance.now();
    const res = answerLocally(bundle, question, pageCtx, memory);
    return {
      ...res,
      provider: this.id,
      transport: res.isRefusal ? 'local-guardrail' : 'offline-local',
      latencyMs: Math.max(0, Math.round((performance.now() - t0) * 10) / 10),
    };
  }
}

export class CloudflareWorkerScientificAdapter {
  constructor({
    enabled = false,
    endpoint = '',
    workerEndpoint = null,
    turnstileSiteKey = '',
    turnstileTokenProvider = null,
    timeoutMs = CLOUDFLARE_WEB_CONCIERGE_CONTRACT.timeoutMs,
    maxRequestsPerMinute = CLOUDFLARE_WEB_CONCIERGE_CONTRACT.maxRequestsPerMinute,
    fetchImpl = (...args) => globalThis.fetch(...args),
    isOnline = () => (typeof navigator === 'undefined' ? true : navigator.onLine !== false),
    localFallback = new LocalScientificConciergeProvider(),
  } = {}) {
    this.id = 'cloudflare-workers-ai-v2.1';
    const rawEp = String(endpoint || workerEndpoint || '').trim();
    const validEp = /^https?:\/\/[^\s]+$/.test(rawEp) && (rawEp.startsWith('https://') || /^http:\/\/(localhost|127\.0\.0\.1)(:\d+)?\//i.test(rawEp))
      ? rawEp
      : '';
    this.enabled = Boolean(enabled && validEp);
    this.workerEndpoint = this.enabled ? validEp : null;
    this.turnstileSiteKey = String(turnstileSiteKey || '').trim();
    this.turnstileTokenProvider = typeof turnstileTokenProvider === 'function' ? turnstileTokenProvider : null;
    this.timeoutMs = timeoutMs;
    this.rateLimiter = new RateLimiter(maxRequestsPerMinute);
    this.fetchImpl = fetchImpl;
    this.isOnline = isOnline;
    this.localFallback = localFallback;
  }

  async intro(pageCtx = {}) {
    return this.localFallback.intro(pageCtx);
  }

  buildRequestPayload(question, pageCtx = {}, turnstileToken = null, localRes = null, bundle = null) {
    const cleanQ = String(question ?? '').trim().slice(0, 600);
    // Ground in structured Tool Catalog (prioritizing tools with requiredInputs/exampleGoals + local recommendations)
    const fullCatalog = Array.isArray(bundle?.toolCatalog) ? bundle.toolCatalog : [];
    const prioritizedIds = new Set((localRes?.recommendedTools || []).map(t => t.id));
    const catalogSlice = [
      ...fullCatalog.filter(t => prioritizedIds.has(t.id)),
      ...fullCatalog.filter(t => !prioritizedIds.has(t.id) && (t.requiredInputs?.length || !t.androidOnly)),
    ]
      .slice(0, 24)
      .map(t => ({
        id: t.id,
        title: t.title,
        shortName: t.shortName,
        route: t.route,
        purpose: t.purpose,
        requiredInputs: t.requiredInputs || [],
        exampleGoals: t.exampleGoals || [],
      }));

    const docSnippets = (localRes?.groundedChunks || []).slice(0, 4);
    const payload = {
      apiSchemaVersion: CLOUDFLARE_WEB_CONCIERGE_CONTRACT.apiSchemaVersion,
      projectId: CLOUDFLARE_WEB_CONCIERGE_CONTRACT.projectId,
      message: cleanQ,
      question: cleanQ,
      query: cleanQ,
      language: 'en',
      publicContext: {
        route: String(pageCtx.route || 'home').replace(/^#/, '').slice(0, 64),
        toolName: String(pageCtx.toolName || 'Tool Hub').slice(0, 80),
      },
      toolCatalog: catalogSlice,
      docSnippets,
      groundedContext: localRes
        ? {
            mode: localRes.mode,
            confidence: localRes.confidence,
            sourceLabel: localRes.sourceLabel,
            summary: String(localRes.reply || '').slice(0, 900),
            chunks: docSnippets,
            links: (localRes.links || []).slice(0, 3),
          }
        : undefined,
    };
    if (turnstileToken) {
      payload.turnstileToken = String(turnstileToken);
      payload.cf_turnstile_token = String(turnstileToken);
    }
    return payload;
  }

  async ask(question, pageCtx = {}, memory = {}) {
    const bundle = await this.localFallback.ready();
    const localRes = await this.localFallback.ask(question, pageCtx, memory);
    if (!this.enabled || !this.workerEndpoint || localRes.isRefusal) {
      return localRes;
    }
    if (!this.isOnline()) {
      return { ...localRes, transport: 'offline-fallback' };
    }
    if (!this.rateLimiter.allow()) {
      return {
        ...localRes,
        transport: 'rate-limited-fallback',
        sourceLabel: `${localRes.sourceLabel} (local rate-limit fallback)`,
      };
    }
    const ctrl = typeof AbortController === 'function' ? new AbortController() : null;
    const timer = ctrl ? setTimeout(() => ctrl.abort(), this.timeoutMs) : null;
    try {
      const token = this.turnstileTokenProvider
        ? await this.turnstileTokenProvider(this.turnstileSiteKey)
        : null;
      const resp = await this.fetchImpl(this.workerEndpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(this.buildRequestPayload(question, pageCtx, token, localRes, bundle)),
        signal: ctrl?.signal,
      });
      if (resp.status === 429) {
        return {
          ...localRes,
          transport: 'rate-limited-fallback',
          sourceLabel: `${localRes.sourceLabel} (hosted busy · offline fallback)`,
        };
      }
      if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
      const json = await resp.json();
      const clean = sanitizeHostedResponse(json, localRes.links, localRes.recommendedTools, bundle?.toolsMap);
      return clean
        ? { ...clean, updatedMemory: localRes.updatedMemory }
        : { ...localRes, transport: 'offline-fallback' };
    } catch {
      return { ...localRes, transport: 'offline-fallback' };
    } finally {
      if (timer) clearTimeout(timer);
    }
  }
}

export function createWebConciergeAdapter(opts = {}) {
  const cfg = readWebConciergeConfig(globalThis);
  return new CloudflareWorkerScientificAdapter({
    ...cfg,
    ...opts,
  });
}
