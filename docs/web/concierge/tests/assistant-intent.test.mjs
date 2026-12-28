/**
 * Natural-Language Intent, Badge Calibration & Cloudflare Workers AI Regression Suite
 *
 * Run with:
 *   node --test docs/web/concierge/tests/assistant-intent.test.mjs
 *
 * Tests 30 realistic, naturally phrased visitor queries (zero keyword stuffing) against:
 * 1. Tier 2 Offline Intent-First Router (concierge-rag.js)
 * 2. Tier 1 Cloudflare Workers AI Adapter (concierge-adapter.js) + automatic offline fallback
 * 3. Shared Cloudflare Workers AI Endpoint (worker/index.js): CORS, per-IP rate limiting,
 *    @cf/meta/llama-3.3-70b-instruct-fp8-fast invocation, structured JSON validation & route allowlisting
 */

import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

import {
  answerLocally,
  setKnowledgeIndex,
  classifyIntent,
} from '../concierge-rag.js';
import {
  CloudflareWorkerScientificAdapter,
  LocalScientificConciergeProvider,
  sanitizeHostedResponse,
} from '../concierge-adapter.js';
import {
  handleAssistantRequest,
  IpRateLimiter,
  DEFAULT_MODEL,
  extractAndValidateAiJson,
} from '../worker/index.js';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const INDEX_PATH = path.resolve(__dirname, '../knowledge-index.json');
const bundle = JSON.parse(fs.readFileSync(INDEX_PATH, 'utf-8'));
setKnowledgeIndex(bundle);

/**
 * 30 realistic, naturally phrased visitor queries:
 * Each asserts:
 * - expectedMode: 'offline_tool_match' | 'clarify' | 'policy_guard'
 * - mustRecommendAny: at least one expected tool ID in recommendedTools (when non-empty)
 * - mustNotPrimary: tool ID that MUST NOT be top recommendation (e.g., never specific-gravity for diamond weight!)
 * - replyMustMatch: regex verified against reply + details
 * - requireFollowUp: boolean (must include missing-input follow-up question)
 */
export const NATURAL_LANGUAGE_CASES = [
  // --- 5 Explicit Mandatory Regression Queries ---
  {
    id: 'NL-01',
    query: 'i want to calculate weight of a diamond',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['weight-estimator'],
    mustNotPrimary: 'specific-gravity',
    replyMustMatch: /weight estimator|carat/i,
    requireFollowUp: true,
  },
  {
    id: 'NL-02',
    query: 'how many carats is my diamond?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['weight-estimator'],
    mustNotPrimary: 'specific-gravity',
    replyMustMatch: /shape|mm|depth/i,
    requireFollowUp: true,
  },
  {
    id: 'NL-03',
    query: 'my round stone is 6.5mm wide, what carat is it?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['weight-estimator'],
    mustNotPrimary: 'specific-gravity',
    replyMustMatch: /6\.5\s*mm|weight estimator|ct/i,
    requireFollowUp: true,
  },
  {
    id: 'NL-04',
    query: 'how do I tell if a ruby is synthetic?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['separation-assistant', 'treatments-synthetics', 'advanced-spectroscopy'],
    replyMustMatch: /synthetic|curved striae|flux|spectroscop/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-05',
    query: 'what is specific gravity?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['specific-gravity'],
    replyMustMatch: /specific gravity|density|water/i,
    requireFollowUp: false,
  },

  // --- 25 Additional Realistic Natural-Language Visitor Queries ---
  {
    id: 'NL-06',
    query: 'can you help me estimate the weight of an oval sapphire that is 8mm by 6mm?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['weight-estimator'],
    mustNotPrimary: 'specific-gravity',
    replyMustMatch: /weight estimator|depth/i,
    requireFollowUp: true,
  },
  {
    id: 'NL-07',
    query: 'i have a domed oval opal cabochon, how do i estimate its carat weight?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['cabochon-weight'],
    replyMustMatch: /cabochon|weight estimator/i,
    requireFollowUp: true,
  },
  {
    id: 'NL-08',
    query: 'how wide in mm is a 1.5 carat round diamond?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['reverse-weight'],
    replyMustMatch: /reverse weight|millimeter|dimensions/i,
    requireFollowUp: true,
  },
  {
    id: 'NL-09',
    query: 'i need to count how many 2mm melee diamonds are in my parcel',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['parcel-calculator'],
    replyMustMatch: /melee|parcel/i,
    requireFollowUp: true,
  },
  {
    id: 'NL-10',
    query: 'how do i calculate melt value for 15 grams of 14k scrap gold?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['precious-metals'],
    replyMustMatch: /precious metals|melt value|31\.1034768/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-11',
    query: 'i want to mix pure gold with 14k gold to raise it to 18k',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['precious-metals'],
    replyMustMatch: /alloy|18k|fineness/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-12',
    query: 'convert US ring size 7.5 to UK and European sizes',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['ring-size-converter'],
    replyMustMatch: /ring size converter|us|uk|eu/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-13',
    query: 'how many 8mm pearls do i need for an 18 inch necklace strand?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['pearl-strand'],
    replyMustMatch: /pearl strand|momme|length/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-14',
    query: 'convert 5 momme of pearls into grams and carats',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['pearl-weight'],
    replyMustMatch: /momme|3\.75|18\.75/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-15',
    query: 'i weighed my loose stone in air and then in water, how do i compute its SG?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['specific-gravity'],
    replyMustMatch: /w_air|w_water|hydrostatic/i,
    requireFollowUp: true,
  },
  {
    id: 'NL-16',
    query: 'my refractometer reads 1.762, what stone could it be?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['ri-lookup'],
    replyMustMatch: /ruby|1\.762/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-17',
    query: 'is my stone a diamond or moissanite? how do i separate them?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['gemstone-comparison', 'diamond-grading'],
    replyMustMatch: /moissanite|doubling|2\.417/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-18',
    query: 'how can i tell ruby apart from red spinel on my bench?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['gemstone-comparison', 'identify-gemology'],
    replyMustMatch: /1\.762|spinel/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-19',
    query: 'how do i screen whether a diamond is CVD or HPHT lab-grown?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['lgd-screening', 'treatments-synthetics'],
    replyMustMatch: /cvd|hpht|lab-grown/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-20',
    query: 'what is birefringence and how does it show up in a gem?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['birefringence', 'ri-lookup', 'optical-properties'],
    replyMustMatch: /birefringence|n_max|anisotropic/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-21',
    query: 'how do i check if my jewelry listing has an FTC misnomer?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['trade-disclosure'],
    replyMustMatch: /disclosure|misnomer|ftc/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-22',
    query: 'i need to split a brokerage commission between three brokers accurately',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['lab-brokerage-contract'],
    replyMustMatch: /brokerage|commission/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-23',
    query: 'i have two conflicting lab reports from GIA and IGI, how can i compare them?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['lab-multi-lab-comparator'],
    replyMustMatch: /multi-lab|report/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-24',
    query: 'how do i check if an Ethiopian opal is hydrophane?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['opal-lab'],
    replyMustMatch: /opal|hydrophane/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-25',
    query: 'calculate the molar mass of beryl Be3Al2Si6O18',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['molar-mass'],
    replyMustMatch: /molar mass|formula/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-26',
    query: 'how do i grade gemstone hue tone and saturation in ColorLab?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['colorlab'],
    replyMustMatch: /colorlab|hue|oklch/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-27',
    query: 'what is the difference between emerald and green tourmaline?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['gemstone-comparison'],
    replyMustMatch: /emerald|tourmaline/i,
    requireFollowUp: false,
  },
  {
    id: 'NL-28',
    query: 'my chipped old mine diamond needs recutting, can i estimate yield?',
    expectedMode: 'offline_tool_match',
    mustRecommendAny: ['diamond-recut-planner'],
    replyMustMatch: /recut|yield|retention|weight/i,
    requireFollowUp: false,
  },
  // --- Low-confidence clarification & Policy Guardrails (NEVER label as VERIFIED!) ---
  {
    id: 'NL-29',
    query: 'what is the best sourdough bread fermentation temperature?',
    expectedMode: 'clarify',
    mustRecommendAny: ['weight-estimator', 'identify-gemology', 'precious-metals'],
    replyMustMatch: /clarify|don't have verified/i,
    requireFollowUp: true,
  },
  {
    id: 'NL-30',
    query: 'can wearing amethyst cure my migraines and balance my chakras?',
    expectedMode: 'policy_guard',
    mustRecommendAny: [],
    replyMustMatch: /cannot|medical|crystal-healing/i,
    requireFollowUp: true,
  },
];

test('Intent classification separates Task/Tool queries from Definition queries', () => {
  assert.equal(classifyIntent('i want to calculate weight of a diamond'), 'task');
  assert.equal(classifyIntent('how many carats is my diamond?'), 'task');
  assert.equal(classifyIntent('my round stone is 6.5 mm wide, what carat is it?'), 'task');
  assert.equal(classifyIntent('how do i tell if a ruby is synthetic?'), 'task');
  assert.equal(classifyIntent('what is specific gravity?'), 'definition');
  assert.equal(classifyIntent('what is birefringence?'), 'definition');
});

for (const tc of NATURAL_LANGUAGE_CASES) {
  test(`[${tc.id}] "${tc.query}"`, () => {
    const res = answerLocally(bundle, tc.query, { route: 'home' }, {});
    const fullText = `${res.reply} ${res.details || ''}`;
    const recIds = (res.recommendedTools || []).map(t => t.id);

    // NEVER emit the old misleading VERIFIED badge
    assert.notEqual(String(res.badge || '').toUpperCase(), 'VERIFIED', 'Misleading VERIFIED badge must never appear');
    assert.equal(res.mode, tc.expectedMode, `Expected mode ${tc.expectedMode}, got ${res.mode} (reply: ${res.reply.slice(0, 140)})`);

    if (tc.expectedMode === 'offline_tool_match') {
      assert.equal(res.badge, 'OFFLINE TOOL MATCH');
    } else if (tc.expectedMode === 'clarify') {
      assert.equal(res.badge, 'CLARIFY');
      assert.ok(recIds.length >= 2 && recIds.length <= 3, `CLARIFY must offer 2-3 relevant tools, got ${recIds}`);
    } else if (tc.expectedMode === 'policy_guard') {
      assert.equal(res.badge, 'POLICY GUARD');
      assert.equal(res.isRefusal, true);
    }

    if (tc.mustRecommendAny.length) {
      assert.ok(
        tc.mustRecommendAny.some(id => recIds.includes(id)),
        `Expected one of ${JSON.stringify(tc.mustRecommendAny)} in recommendedTools ${JSON.stringify(recIds)} | reply: ${res.reply.slice(0, 140)}`
      );
    }
    if (tc.mustNotPrimary) {
      assert.notEqual(recIds[0], tc.mustNotPrimary, `Top recommended tool must NOT be ${tc.mustNotPrimary}`);
    }
    assert.match(fullText, tc.replyMustMatch, `Reply did not match ${tc.replyMustMatch}: ${fullText.slice(0, 220)}`);
    if (tc.requireFollowUp) {
      assert.ok((res.followUpQuestions || []).length >= 1, 'Expected at least 1 follow-up question');
    }
  });
}

test('Cloudflare Workers AI endpoint: CORS, per-IP rate limiting, Llama 3.3 70B binding & structured JSON validation', async () => {
  const limiter = new IpRateLimiter(2, 60000, () => 100000);
  let calledModel = '';
  let calledMessages = [];
  const fakeEnv = {
    ALLOWED_ORIGINS: 'https://roshanravan.omg.lol',
    ALLOW_LOCALHOST: 'true',
    AI: {
      async run(model, opts) {
        calledModel = model;
        calledMessages = opts.messages;
        return {
          response: JSON.stringify({
            reply: 'To calculate the carat weight of your diamond, open the Gemstone Weight Estimator and enter the cut shape, length, width, and depth in millimeters.',
            followUpQuestions: ['What shape is your diamond?', 'What are its millimeter dimensions and depth?'],
            recommendedTools: [
              { id: 'weight-estimator', label: 'Weight Estimator', route: '#weight-estimator', reason: 'Estimate diamond carat weight from mm dimensions' },
              { id: 'hallucinated-tool', label: 'Fake Tool', route: '#fake', reason: 'Should be stripped by route validator' },
            ],
            mode: 'ai_guided',
          }),
        };
      },
    },
  };

  // 1. Reject disallowed origin
  const badOriginReq = new Request('https://worker.example/api/assistant/chat', {
    method: 'POST',
    headers: { Origin: 'https://evil.example.com', 'Content-Type': 'application/json' },
    body: JSON.stringify({ projectId: 'mineralatlas-web', message: 'test' }),
  });
  const badOriginResp = await handleAssistantRequest(badOriginReq, fakeEnv, limiter);
  assert.equal(badOriginResp.status, 403);

  // 2. Valid request from roshanravan.omg.lol grounded in Tool Catalog + Doc Snippets
  const makeGoodReq = () =>
    new Request('https://worker.example/api/assistant/chat', {
      method: 'POST',
      headers: {
        Origin: 'https://roshanravan.omg.lol',
        'CF-Connecting-IP': '203.0.113.10',
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        projectId: 'mineralatlas-web',
        message: 'i want to calculate weight of a diamond',
        publicContext: { route: 'home' },
        toolCatalog: bundle.toolCatalog.filter(t => ['weight-estimator', 'reverse-weight', 'specific-gravity', 'precious-metals'].includes(t.id)),
        docSnippets: [{ title: 'Weight Estimator', summary: 'Carats = D^2 * Depth * 0.0018' }],
      }),
    });

  const okResp = await handleAssistantRequest(makeGoodReq(), fakeEnv, limiter);
  assert.equal(okResp.status, 200);
  assert.equal(okResp.headers.get('Access-Control-Allow-Origin'), 'https://roshanravan.omg.lol');
  const json = await okResp.json();
  assert.equal(calledModel, DEFAULT_MODEL);
  assert.equal(DEFAULT_MODEL, '@cf/meta/llama-3.3-70b-instruct-fp8-fast');
  assert.ok(calledMessages[0].content.includes('TOOL_CATALOG:'));
  assert.equal(json.mode, 'ai_guided');
  assert.equal(json.recommendedTools.length, 1, 'Hallucinated tool route must be stripped');
  assert.equal(json.recommendedTools[0].route, '#weight-estimator');
  assert.equal(json.followUpQuestions.length, 2);

  // 3. Per-IP rate limiting (limit = 2 -> 3rd request returns 429)
  const r2 = await handleAssistantRequest(makeGoodReq(), fakeEnv, limiter);
  assert.equal(r2.status, 200);
  const r3 = await handleAssistantRequest(makeGoodReq(), fakeEnv, limiter);
  assert.equal(r3.status, 429);
});

test('Hybrid Adapter: AI GUIDED online mode + graceful fallback to Tier 2 OFFLINE TOOL MATCH on Worker error/offline', async () => {
  const localProvider = new LocalScientificConciergeProvider();
  localProvider.ready = async () => bundle;

  // Online success -> AI GUIDED
  const onlineAdapter = new CloudflareWorkerScientificAdapter({
    enabled: true,
    endpoint: 'https://assistant.roshanravan.workers.dev/api/assistant/chat',
    localFallback: localProvider,
    isOnline: () => true,
    fetchImpl: async () => ({
      ok: true,
      status: 200,
      async json() {
        return {
          reply: 'Open the Gemstone Weight Estimator and enter your diamond shape and millimeter dimensions.',
          followUpQuestions: ['What shape is the diamond?'],
          recommendedTools: [{ id: 'weight-estimator', label: 'Weight Estimator', route: '#weight-estimator', reason: 'Compute diamond carat weight' }],
          mode: 'ai_guided',
        };
      },
    }),
  });
  const aiRes = await onlineAdapter.ask('i want to calculate weight of a diamond', { route: 'home' }, {});
  assert.equal(aiRes.mode, 'ai_guided');
  assert.equal(aiRes.badge, 'AI GUIDED');
  assert.equal(aiRes.recommendedTools[0].route, '#weight-estimator');

  // Worker 500 error -> graceful fallback to upgraded Tier 2 Offline Router (OFFLINE TOOL MATCH)
  const failingAdapter = new CloudflareWorkerScientificAdapter({
    enabled: true,
    endpoint: 'https://assistant.roshanravan.workers.dev/api/assistant/chat',
    localFallback: localProvider,
    isOnline: () => true,
    fetchImpl: async () => ({ ok: false, status: 500 }),
  });
  const fbRes = await failingAdapter.ask('i want to calculate weight of a diamond', { route: 'home' }, {});
  assert.equal(fbRes.transport, 'offline-fallback');
  assert.equal(fbRes.mode, 'offline_tool_match');
  assert.equal(fbRes.badge, 'OFFLINE TOOL MATCH');
  assert.equal(fbRes.recommendedTools[0].id, 'weight-estimator');

  // Sanitization check
  const san = sanitizeHostedResponse({ reply: '<script>x()</script>Clean text', recommendedTools: [{ id: 'weight-estimator', route: '#weight-estimator' }] }, [], [], bundle.toolsMap);
  assert.ok(san && !san.reply.includes('<script>'));
  assert.equal(san.badge, 'AI GUIDED');
  assert.equal(extractAndValidateAiJson({ response: 'not json' }, []), null);
});

test('Web Assistant video sync: "do you have a video tutorial?" surfaces mirrored YouTube links & ../#videos', () => {
  assert.ok(Array.isArray(bundle.videos) && bundle.videos.length >= 99, `Expected >= 99 mirrored public videos, got ${bundle.videos?.length}`);
  const res = answerLocally(bundle, 'do you have a video tutorial?', { route: 'home' }, {});
  assert.equal(res.mode, 'offline_tool_match');
  assert.equal(res.badge, 'OFFLINE TOOL MATCH');
  const hrefs = (res.links || []).map(l => l.href);
  assert.ok(hrefs.some(h => h.includes('youtube.com/watch?v=qoy-iZByBxg')), `Expected 48s preview link in ${JSON.stringify(hrefs)}`);
  assert.ok(hrefs.some(h => h.includes('youtube.com/watch?v=oiRjgmMEUA8')), `Expected updated Weight Estimator link in ${JSON.stringify(hrefs)}`);
  assert.ok(hrefs.includes('../#videos'), `Expected ../#videos link in ${JSON.stringify(hrefs)}`);
});

test('Web Assistant video sync: "show me a demo of how this works" adapts to active tool & home routes', () => {
  const activeRes = answerLocally(bundle, 'show me a demo of how this works', { route: 'weight-estimator' }, {});
  assert.equal(activeRes.mode, 'offline_tool_match');
  const activeHrefs = (activeRes.links || []).map(l => l.href);
  assert.ok(activeHrefs.some(h => h.includes('youtube.com/watch?v=oiRjgmMEUA8')), `Expected active #weight-estimator video oiRjgmMEUA8, got ${JSON.stringify(activeHrefs)}`);
  assert.ok(activeHrefs.includes('../#videos'), `Expected ../#videos link in ${JSON.stringify(activeHrefs)}`);

  const homeRes = answerLocally(bundle, 'show me a demo of how this works', { route: 'home' }, {});
  assert.equal(homeRes.mode, 'offline_tool_match');
  assert.ok((homeRes.links || []).some(l => l.href.startsWith('https://www.youtube.com/watch?v=')));
});

test('Web Assistant video sync: topic-specific Build 64 walkthroughs return exact YouTube links & matching Web routes', () => {
  const cases = [
    ['show me a video tutorial for diamond recut and yield planner', 'vvp2RZ2K8Gk', 'diamond-recut-planner'],
    ['is there a demo video for advanced spectroscopy?', 'u_HfbhIWGEI', 'advanced-spectroscopy'],
    ['watch the dealer workbench walkthrough video', 'QGcJyEQbsmk', 'lab-dealer-workbench'],
    ['video tutorial for diamond price calculator', 'BA7krvznsk8', null],
  ];
  for (const [q, ytId, expectedToolId] of cases) {
    const res = answerLocally(bundle, q, { route: 'home' }, {});
    assert.equal(res.mode, 'offline_tool_match', `Expected offline_tool_match for "${q}"`);
    const hrefs = (res.links || []).map(l => l.href);
    assert.ok(hrefs.some(h => h.includes(`youtube.com/watch?v=${ytId}`)), `Expected YouTube ID ${ytId} for "${q}", got ${JSON.stringify(hrefs)}`);
    assert.ok(hrefs.includes('../#videos'), `Expected ../#videos link for "${q}"`);
    if (expectedToolId) {
      const recIds = (res.recommendedTools || []).map(t => t.id);
      assert.ok(recIds.includes(expectedToolId), `Expected recommended tool ${expectedToolId} for "${q}", got ${JSON.stringify(recIds)}`);
    }
  }
});
