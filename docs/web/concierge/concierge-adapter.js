/**
 * MineralAtlas Scientific Assistant — Hybrid Provider Adapter (Pure ES Module, zero DOM)
 *
 * Aligned with roshanravan/occulta1337 & roshanravan/jewelry architecture:
 * 1. Computes grounded local scientific retrieval + refusal checks first.
 * 2. Default mode: 100% offline deterministic scientific RAG (zero API keys, zero network calls).
 * 3. Optional hosted mode: Cloudflare Worker proxy (`projectId: "mineralatlas-web"`), DISABLED by default
 *    until configured via `window.MINERALATLAS_WEB_CONCIERGE_CONFIG`.
 *    Includes client-side sliding-window RateLimiter, Turnstile hook, timeout abort, 429 handling,
 *    HTML-stripping response sanitization, and seamless offline fallback.
 */

import { loadKnowledgeIndex, answerLocally, getToolSuggestions, sanitizeLink } from './concierge-rag.js';

export const CLOUDFLARE_WEB_CONCIERGE_CONTRACT = Object.freeze({
  apiSchemaVersion: '2.0',
  projectId: 'mineralatlas-web',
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
  const validEp = /^https:\/\/[^\s]+$/.test(rawEp) ? rawEp : '';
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

export function sanitizeHostedResponse(raw, fallbackLinks = []) {
  if (!raw || typeof raw.answer !== 'string' || !raw.answer.trim()) return null;
  const stripHtml = s => String(s ?? '').replace(/<[^>]*>/g, '').trim();
  const safeLinks = Array.isArray(raw.links)
    ? raw.links.map(sanitizeLink).filter(Boolean).slice(0, 3)
    : fallbackLinks;
  const safeFollowUps = Array.isArray(raw.followUps)
    ? raw.followUps.map(stripHtml).filter(Boolean).slice(0, 4)
    : [];
  return {
    answer: stripHtml(raw.answer).slice(0, 2200),
    details: stripHtml(raw.details || '').slice(0, 1800),
    confidence: ['HIGH', 'MEDIUM', 'LOW'].includes(raw.confidence) ? raw.confidence : 'MEDIUM',
    sourceLabel: stripHtml(raw.sourceLabel || 'MineralAtlas Scientific AI (Hosted)'),
    links: safeLinks,
    followUps: safeFollowUps,
    isRefusal: Boolean(raw.isRefusal),
    provider: 'cloudflare-worker',
    transport: 'cloudflare-worker',
  };
}

export class LocalScientificConciergeProvider {
  constructor() {
    this.id = 'local-scientific-rag-v2';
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
    this.id = 'cloudflare-worker-scientific-v2';
    const rawEp = String(endpoint || workerEndpoint || '').trim();
    const validEp = /^https:\/\/[^\s]+$/.test(rawEp) ? rawEp : '';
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

  buildRequestPayload(question, pageCtx = {}, turnstileToken = null, localRes = null) {
    const cleanQ = String(question ?? '').trim().slice(0, 600);
    const payload = {
      apiSchemaVersion: CLOUDFLARE_WEB_CONCIERGE_CONTRACT.apiSchemaVersion,
      projectId: CLOUDFLARE_WEB_CONCIERGE_CONTRACT.projectId,
      question: cleanQ,
      query: cleanQ,
      language: 'en',
      publicContext: {
        route: String(pageCtx.route || 'home').replace(/^#/, '').slice(0, 64),
        toolName: String(pageCtx.toolName || 'Tool Hub').slice(0, 80),
      },
      groundedContext: localRes
        ? {
            confidence: localRes.confidence,
            sourceLabel: localRes.sourceLabel,
            summary: String(localRes.answer || '').slice(0, 900),
            chunks: (localRes.groundedChunks || []).slice(0, 3),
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
        body: JSON.stringify(this.buildRequestPayload(question, pageCtx, token, localRes)),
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
      const clean = sanitizeHostedResponse(json, localRes.links);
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
