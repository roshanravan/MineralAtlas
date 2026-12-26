import {
  DIAMOND_SHAPES,
  COLOR_GRADES,
  CLARITY_GRADES,
  FICTIONAL_DEMO_CSV,
  getShapeByCode,
  parseNum,
  formatMoney,
  formatPct,
  calculateFromAdjustment,
  calculateFromNetPerCt,
  calculateFromNetTotal,
  lookupBenchmark,
  parseDiamondCsv,
  formatCopyOutput,
} from '../engines/diamond-engine.js';

const CSV_STORAGE_KEY = 'mineralatlas-web-diamond-csv-v1';
const MEM_STORAGE_KEY = 'mineralatlas-web-diamond-memory-v1';

function loadSavedCsv() {
  try {
    const raw = JSON.parse(localStorage.getItem(CSV_STORAGE_KEY) || 'null');
    return raw && Array.isArray(raw.entries) ? raw : null;
  } catch { return null; }
}

function saveCsvMeta(obj) {
  try {
    if (!obj) localStorage.removeItem(CSV_STORAGE_KEY);
    else localStorage.setItem(CSV_STORAGE_KEY, JSON.stringify(obj));
  } catch {}
}

function loadMemory() {
  try {
    const arr = JSON.parse(localStorage.getItem(MEM_STORAGE_KEY) || '[]');
    return Array.isArray(arr) ? arr.slice(0, 20) : [];
  } catch { return []; }
}

function saveMemory(list) {
  try { localStorage.setItem(MEM_STORAGE_KEY, JSON.stringify(list.slice(0, 20))); } catch {}
}

export function mount(container, ctx) {
  const savedCsv = loadSavedCsv();
  const state = {
    provider: savedCsv ? 'csv' : 'manual', // 'manual' | 'csv'
    carat: '1.25',
    shapeCode: 'RD',
    color: 'F',
    clarity: 'VS1',
    manualRefPerCt: '9400',
    adjustmentPct: '-30',
    netPerCtInput: '',
    netTotalInput: '',
    lastEdited: 'adj', // 'adj' | 'perct' | 'total'
    mapFlToIf: true,
    enableList10: false,
    sellMarkupPct: '15',
    expenses: '0',
    csvScale: 'auto', // 'auto' | '1' | '100'
    csvData: savedCsv, // { filename, pubDate, entries, warnings, appliedMultiplier }
    rawCsvText: '',
    memory: loadMemory(),
  };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">Diamond Trade · Exact Bidirectional Pricing</p>
        <h1>Diamond Price Calculator (CSV / Manual)</h1>
        <p class="muted">Manual reference pricing and 100% in-browser CSV price list lookup with Traditional List 5 / optional List 10 conventions.</p>
      </div>
      <div class="actions">
        <button type="button" class="btn" id="dp-new-calc">↻ New Calculation</button>
      </div>
    </div>

    <div class="notice-banner warn" role="note">
      <strong>Browser CORS Notice:</strong> Direct Rapaport subscriber login is <strong>Android-only</strong> because web browsers block direct cross-origin authentication requests to third-party APIs. On MineralAtlas Web, import your own authorized CSV price list locally (parsed strictly inside your browser — <strong>never uploaded</strong>) or use Manual Pricing.
    </div>

    <div class="grid-2">
      <div>
        <div class="card">
          <div class="actions" style="justify-content:space-between;margin-bottom:.75rem">
            <h3 style="margin:0">1. Specification &amp; Pricing</h3>
            <div class="chip-row">
              <button type="button" class="chip" id="dp-mode-manual" aria-pressed="true">Manual Pricing</button>
              <button type="button" class="chip" id="dp-mode-csv" aria-pressed="false">CSV Import</button>
            </div>
          </div>

          <div class="form-grid">
            <div class="field">
              <label for="dp-carat">Carat Weight (ct)</label>
              <input id="dp-carat" type="number" step="0.01" min="0.01" value="${state.carat}">
            </div>
            <div class="field">
              <label for="dp-shape">Shape</label>
              <select id="dp-shape">${DIAMOND_SHAPES.map(s => `<option value="${s.code}">${s.label} (${s.benchmark} ref)</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="dp-color">Color</label>
              <select id="dp-color">${COLOR_GRADES.map(c => `<option value="${c}">${c}</option>`).join('')}</select>
            </div>
            <div class="field">
              <label for="dp-clarity">Clarity</label>
              <select id="dp-clarity">${CLARITY_GRADES.map(c => `<option value="${c}">${c}</option>`).join('')}</select>
            </div>
          </div>

          <div class="form-grid" style="margin-top:.85rem">
            <div class="field" id="dp-manual-ref-wrap">
              <label for="dp-ref">Reference Benchmark ($/ct)</label>
              <input id="dp-ref" type="number" step="10" min="0" value="${state.manualRefPerCt}">
            </div>
            <div class="field">
              <label for="dp-adj">Discount / Premium (%)</label>
              <input id="dp-adj" type="number" step="0.5" min="-100" value="${state.adjustmentPct}">
            </div>
            <div class="field">
              <label for="dp-net-ct">Net Price / ct (USD)</label>
              <input id="dp-net-ct" type="number" step="1" min="0" placeholder="Solved or enter">
            </div>
            <div class="field">
              <label for="dp-net-tot">Net Total (USD)</label>
              <input id="dp-net-tot" type="number" step="1" min="0" placeholder="Solved or enter">
            </div>
          </div>

          <div class="chip-row" style="margin-top:.75rem">
            <button type="button" class="chip" id="dp-fl-if" aria-pressed="true">Map FL → IF</button>
            <button type="button" class="chip" id="dp-list10" aria-pressed="false">Enable List 10 (≥10 ct)</button>
          </div>
          <p class="muted" id="dp-lookup-note" style="font-size:.84rem;margin:.55rem 0 0"></p>
        </div>

        <div class="card" id="dp-csv-panel">
          <h3>Client-Side CSV Price List (Never Uploaded)</h3>
          <p class="muted" style="font-size:.86rem">Supports standard 6–7 column CSVs (<code>shape, clarity, color, low_size, high_size, price[, date]</code> or <code>shape, low_size, high_size, color, clarity, price</code>).</p>
          <div class="form-grid">
            <div class="field">
              <label for="dp-csv-file">Choose Authorized CSV File</label>
              <input id="dp-csv-file" type="file" accept=".csv,.txt,text/csv">
            </div>
            <div class="field">
              <label for="dp-csv-scale">Price Unit Scale</label>
              <select id="dp-csv-scale">
                <option value="auto">Auto-detect (×100 if median &lt; 500)</option>
                <option value="1">Full USD/ct (×1)</option>
                <option value="100">Printed Hundreds (×100)</option>
              </select>
            </div>
          </div>
          <div class="actions" style="margin-top:.7rem">
            <button type="button" class="btn-sm" id="dp-load-demo">Load Fictional Demo CSV</button>
            <button type="button" class="btn-sm" id="dp-clear-csv">Remove Loaded CSV</button>
          </div>
          <div id="dp-csv-status" style="margin-top:.7rem"></div>
        </div>

        <div class="card">
          <h3>Optional Dealer Markup &amp; Profit</h3>
          <div class="form-grid">
            <div class="field">
              <label for="dp-markup">Selling Markup over Purchase (%)</label>
              <input id="dp-markup" type="number" step="0.5" value="${state.sellMarkupPct}">
            </div>
            <div class="field">
              <label for="dp-expenses">Additional Expenses (USD)</label>
              <input id="dp-expenses" type="number" step="1" min="0" value="${state.expenses}">
            </div>
          </div>
        </div>
      </div>

      <div>
        <div class="card" id="dp-output"></div>
        <div class="card">
          <div class="actions" style="justify-content:space-between;margin-bottom:.4rem">
            <h3 style="margin:0">Saved Memory (Local Browser)</h3>
            <button type="button" class="btn-sm" id="dp-clear-mem">Clear</button>
          </div>
          <div id="dp-memory" class="history-list"></div>
        </div>
      </div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  $('dp-shape').value = state.shapeCode;
  $('dp-color').value = state.color;
  $('dp-clarity').value = state.clarity;

  let currentResult = null;
  let currentCopyCtx = null;

  function renderCsvStatus() {
    const el = $('dp-csv-status');
    if (!state.csvData) {
      el.innerHTML = `<p class="muted" style="font-size:.84rem;margin:0">No CSV loaded. Import your file above or click <strong>Load Fictional Demo CSV</strong> to test bracket matching.</p>`;
      return;
    }
    const d = state.csvData;
    const warnHtml = (d.warnings || []).map(w => `<div class="notice-banner warn" style="margin:.45rem 0 0;padding:.55rem .75rem;font-size:.82rem">${w}</div>`).join('');
    el.innerHTML = `
      <div class="notice-banner ok" style="margin:0;padding:.65rem .8rem;font-size:.85rem">
        <strong>Loaded:</strong> ${d.filename} · <strong>${d.entries.length}</strong> records · Shapes: ${d.shapes.join(', ')} · Date: ${d.pubDate} · Scale: ×${d.appliedMultiplier}
      </div>
      ${warnHtml}
    `;
  }

  function renderMemory() {
    const host = $('dp-memory');
    if (!state.memory.length) {
      host.innerHTML = `<p class="muted" style="font-size:.85rem;margin:0">No saved valuations yet.</p>`;
      return;
    }
    host.innerHTML = state.memory.map(m => `
      <div class="history-item">
        <div><strong>${m.title}</strong><div class="muted" style="font-size:.8rem">${m.sub}</div></div>
        <span class="tag">${m.ts}</span>
      </div>
    `).join('');
  }

  function render() {
    $('dp-mode-manual').setAttribute('aria-pressed', String(state.provider === 'manual'));
    $('dp-mode-csv').setAttribute('aria-pressed', String(state.provider === 'csv'));
    $('dp-fl-if').setAttribute('aria-pressed', String(state.mapFlToIf));
    $('dp-list10').setAttribute('aria-pressed', String(state.enableList10));
    $('dp-csv-panel').hidden = state.provider !== 'csv';

    const shape = getShapeByCode(state.shapeCode);
    const weightCt = parseNum(state.carat);

    let benchmarkPerCt = null;
    let lookup = null;
    let sourceLabel = 'Manual Pricing';

    if (state.provider === 'csv' && state.csvData) {
      lookup = lookupBenchmark(state.csvData.entries, shape.benchmark, weightCt, state.color, state.clarity, state.mapFlToIf, state.enableList10);
      $('dp-lookup-note').textContent = lookup.statusNote;
      if (lookup.matchedEntry) {
        benchmarkPerCt = lookup.matchedEntry.pricePerCarat;
        sourceLabel = state.csvData.filename;
        $('dp-ref').value = String(benchmarkPerCt);
      } else {
        benchmarkPerCt = parseNum(state.manualRefPerCt);
      }
    } else {
      $('dp-lookup-note').textContent = state.provider === 'csv'
        ? 'Load a local CSV below, or enter a manual reference price/ct.'
        : `Manual Pricing · ${shape.label} (${shape.benchmark} reference convention)`;
      benchmarkPerCt = parseNum(state.manualRefPerCt);
    }

    let res;
    if (state.lastEdited === 'perct') {
      res = calculateFromNetPerCt(weightCt, benchmarkPerCt, parseNum(state.netPerCtInput));
      if (res.valid) {
        if (res.adjustmentPct != null) $('dp-adj').value = res.adjustmentPct.toFixed(2);
        $('dp-net-tot').value = res.netTotal.toFixed(2);
      }
    } else if (state.lastEdited === 'total') {
      res = calculateFromNetTotal(weightCt, benchmarkPerCt, parseNum(state.netTotalInput));
      if (res.valid) {
        if (res.adjustmentPct != null) $('dp-adj').value = res.adjustmentPct.toFixed(2);
        $('dp-net-ct').value = res.netPerCt.toFixed(2);
      }
    } else {
      res = calculateFromAdjustment(weightCt, benchmarkPerCt, parseNum(state.adjustmentPct) ?? 0);
      if (res.valid) {
        $('dp-net-ct').value = res.netPerCt.toFixed(2);
        $('dp-net-tot').value = res.netTotal.toFixed(2);
      }
    }

    currentResult = res;
    const out = $('dp-output');

    if (!res.valid) {
      out.innerHTML = `<div class="notice-banner err">${res.error}</div>`;
      return;
    }

    const markupPct = parseNum(state.sellMarkupPct) ?? 0;
    const expenses = Math.max(0, parseNum(state.expenses) ?? 0);
    const totalCost = res.netTotal + expenses;
    const sellingTotal = res.netTotal * (1 + markupPct / 100);
    const sellingPerCt = sellingTotal / res.weightCt;
    const netProfit = sellingTotal - totalCost;
    const marginPct = sellingTotal > 0 ? (netProfit / sellingTotal) * 100 : 0;

    currentCopyCtx = {
      shape,
      benchmarkShape: shape.benchmark,
      color: state.color,
      clarity: state.clarity,
      result: res,
      sourceLabel,
      bracketLabel: lookup?.bracketLabel || null,
      convention: lookup?.convention || null,
    };

    out.innerHTML = `
      <div class="metric-hero">
        <div class="eyebrow">${res.weightCt.toFixed(2)} ct ${shape.label} · ${state.color} / ${state.clarity}</div>
        <div class="metric-value mono">${formatMoney(res.netTotal)}</div>
        <div class="metric-sub mono">${formatMoney(res.netPerCt)} / ct${res.adjustmentPct != null ? ` · ${formatPct(res.adjustmentPct)} off ref` : ''}</div>
      </div>

      <div class="kv-list">
        ${res.hasReferenceBenchmark ? `<div class="kv-row"><span class="kv-label">Reference Benchmark (${shape.benchmark})</span><span class="kv-val mono">${formatMoney(res.benchmarkPerCt)} / ct (${formatMoney(res.benchmarkTotal)})</span></div>` : ''}
        ${lookup?.bracketLabel ? `<div class="kv-row"><span class="kv-label">Active Bracket / Convention</span><span class="kv-val">${lookup.bracketLabel} · ${lookup.convention}</span></div>` : ''}
        <div class="kv-row"><span class="kv-label">Adjusted Net $/ct</span><span class="kv-val mono">${formatMoney(res.netPerCt)}</span></div>
        <div class="kv-row"><span class="kv-label">Adjusted Net Total</span><span class="kv-val mono">${formatMoney(res.netTotal)}</span></div>
        <div class="kv-row"><span class="kv-label">Selling Price (${formatPct(markupPct)} markup)</span><span class="kv-val mono">${formatMoney(sellingTotal)} (${formatMoney(sellingPerCt)}/ct)</span></div>
        <div class="kv-row"><span class="kv-label">Net Profit (after ${formatMoney(expenses)} exp.)</span><span class="kv-val mono">${formatMoney(netProfit)} (${marginPct.toFixed(1)}% margin)</span></div>
      </div>

      <div class="actions" style="margin-top:.85rem">
        <button type="button" class="btn primary" id="dp-save-mem">Save to Memory</button>
        <button type="button" class="btn-sm" id="dp-copy-compact">Copy Compact</button>
        <button type="button" class="btn-sm" id="dp-copy-dealer">Copy Dealer Memo</button>
        <button type="button" class="btn-sm" id="dp-copy-detailed">Copy Detailed</button>
      </div>
    `;

    $('dp-save-mem').onclick = () => {
      const rec = {
        title: formatCopyOutput('Compact', currentCopyCtx),
        sub: `${sourceLabel}${lookup?.bracketLabel ? ` · ${lookup.bracketLabel}` : ''}`,
        ts: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      };
      state.memory = [rec, ...state.memory].slice(0, 20);
      saveMemory(state.memory);
      renderMemory();
      ctx.showToast('Saved to local Memory');
    };
    $('dp-copy-compact').onclick = () => ctx.copyText(formatCopyOutput('Compact', currentCopyCtx), 'Compact summary copied');
    $('dp-copy-dealer').onclick = () => ctx.copyText(formatCopyOutput('Dealer', currentCopyCtx), 'Dealer memo copied');
    $('dp-copy-detailed').onclick = () => ctx.copyText(formatCopyOutput('Detailed', currentCopyCtx), 'Detailed breakdown copied');
  }

  function applyCsvText(rawText, filename) {
    state.rawCsvText = rawText;
    const scale = state.csvScale === '1' ? 1 : state.csvScale === '100' ? 100 : null;
    const parsed = parseDiamondCsv(rawText, scale);
    if (!parsed.valid) {
      $('dp-csv-status').innerHTML = `<div class="notice-banner err" style="margin:0">${parsed.errors.join('<br>')}</div>`;
      return;
    }
    state.csvData = {
      filename,
      pubDate: parsed.pubDate,
      shapes: parsed.shapes,
      warnings: parsed.warnings,
      appliedMultiplier: parsed.appliedMultiplier,
      entries: parsed.entries,
    };
    saveCsvMeta(state.csvData);
    state.provider = 'csv';
    state.lastEdited = 'adj';
    renderCsvStatus();
    render();
    ctx.showToast(`Imported ${parsed.entries.length} CSV records locally`);
  }

  $('dp-mode-manual').onclick = () => { state.provider = 'manual'; state.lastEdited = 'adj'; render(); };
  $('dp-mode-csv').onclick = () => { state.provider = 'csv'; state.lastEdited = 'adj'; render(); };
  $('dp-fl-if').onclick = () => { state.mapFlToIf = !state.mapFlToIf; state.lastEdited = 'adj'; render(); };
  $('dp-list10').onclick = () => { state.enableList10 = !state.enableList10; state.lastEdited = 'adj'; render(); };

  $('dp-carat').addEventListener('input', e => { state.carat = e.target.value; state.lastEdited = 'adj'; render(); });
  $('dp-shape').addEventListener('change', e => { state.shapeCode = e.target.value; state.lastEdited = 'adj'; render(); });
  $('dp-color').addEventListener('change', e => { state.color = e.target.value; state.lastEdited = 'adj'; render(); });
  $('dp-clarity').addEventListener('change', e => { state.clarity = e.target.value; state.lastEdited = 'adj'; render(); });
  $('dp-ref').addEventListener('input', e => { state.manualRefPerCt = e.target.value; state.lastEdited = 'adj'; render(); });
  $('dp-adj').addEventListener('input', e => { state.adjustmentPct = e.target.value; state.lastEdited = 'adj'; render(); });
  $('dp-net-ct').addEventListener('input', e => { state.netPerCtInput = e.target.value; state.lastEdited = 'perct'; render(); });
  $('dp-net-tot').addEventListener('input', e => { state.netTotalInput = e.target.value; state.lastEdited = 'total'; render(); });
  $('dp-markup').addEventListener('input', e => { state.sellMarkupPct = e.target.value; render(); });
  $('dp-expenses').addEventListener('input', e => { state.expenses = e.target.value; render(); });

  $('dp-csv-file').addEventListener('change', async e => {
    const file = e.target.files?.[0];
    if (!file) return;
    const text = await file.text();
    applyCsvText(text, file.name);
  });
  $('dp-csv-scale').addEventListener('change', e => {
    state.csvScale = e.target.value;
    if (state.rawCsvText && state.csvData) applyCsvText(state.rawCsvText, state.csvData.filename);
  });
  $('dp-load-demo').onclick = () => applyCsvText(FICTIONAL_DEMO_CSV, 'Fictional Demo CSV');
  $('dp-clear-csv').onclick = () => {
    state.csvData = null;
    state.rawCsvText = '';
    saveCsvMeta(null);
    $('dp-csv-file').value = '';
    renderCsvStatus();
    render();
    ctx.showToast('Removed local CSV price list');
  };
  $('dp-clear-mem').onclick = () => {
    state.memory = [];
    saveMemory([]);
    renderMemory();
    ctx.showToast('Cleared saved Memory');
  };
  $('dp-new-calc').onclick = () => {
    state.carat = '1.00';
    state.shapeCode = 'RD';
    state.color = 'F';
    state.clarity = 'VS1';
    state.adjustmentPct = '0';
    state.expenses = '0';
    state.lastEdited = 'adj';
    $('dp-carat').value = state.carat;
    $('dp-shape').value = state.shapeCode;
    $('dp-color').value = state.color;
    $('dp-clarity').value = state.clarity;
    $('dp-adj').value = state.adjustmentPct;
    $('dp-expenses').value = state.expenses;
    render();
    ctx.showToast('New calculation ready');
  };

  renderCsvStatus();
  renderMemory();
  render();
}
