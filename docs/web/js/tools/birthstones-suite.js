/**
 * MineralAtlas Web — Birthstones, Anniversaries, Gemstone Traditions & Gift Finder UI Suite
 * Exports:
 *   - mountBirthstonesTraditions
 *   - mountBirthstoneFinder
 *   - mountAnniversaryFinder
 *   - mountJewelryGiftFinder
 */

import {
  BIRTHSTONES_TRADITIONS_DATASET as DS,
  GIFT_DURABILITY_FILTERS,
  validateMonthDay,
  findBirthstoneByMonth,
  findZodiacByDate,
  findSeasonByMonth,
  findDayOfWeek,
  findAnniversaryByYear,
  recommendGifts,
  searchAllTraditions,
} from '../engines/birthstones-traditions-engine.js';

function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

// ═══════════════════════════════════════════════════════════════════════════
// 1. BIRTHSTONES, ANNIVERSARIES & GEMSTONE TRADITIONS HUB
// ═══════════════════════════════════════════════════════════════════════════
export function mountBirthstonesTraditions(container, ctx) {
  let state = { tab: 'months', query: '' };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">GEMSTONE TRADITIONS · 12 MONTHS · 31 ANNIVERSARIES · ZODIAC · NAVARATNA</p>
        <h1>Birthstones, Anniversaries &amp; Gemstone Traditions</h1>
        <p class="muted">${esc(DS.disclaimer)}</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="actions" style="justify-content:space-between;flex-wrap:wrap;margin-bottom:.65rem">
        <input id="bt-q" type="search" placeholder="Search across all months, anniversaries, zodiac, planetary, days, symbolism..." style="flex:1;min-width:220px;max-width:440px">
        <div class="actions">
          <button type="button" class="btn primary" id="bt-copy">Copy Current View</button>
          <button type="button" class="btn" id="bt-reset">Reset</button>
        </div>
      </div>
      <div class="chip-row" id="bt-tabs" role="tablist">
        <button type="button" class="chip" data-tab="months" aria-pressed="true">Months (${DS.monthBirthstones.length})</button>
        <button type="button" class="chip" data-tab="anniv" aria-pressed="false">Anniversaries (${DS.weddingAnniversaries.length})</button>
        <button type="button" class="chip" data-tab="zodiac" aria-pressed="false">Zodiac (${DS.zodiacGems.length})</button>
        <button type="button" class="chip" data-tab="seasons" aria-pressed="false">Seasons (${DS.seasonalGems.length})</button>
        <button type="button" class="chip" data-tab="planetary" aria-pressed="false">Navaratna / Planetary (${DS.planetaryTraditions.length})</button>
        <button type="button" class="chip" data-tab="days" aria-pressed="false">Days of Week (${DS.daysOfWeek.length})</button>
        <button type="button" class="chip" data-tab="culture" aria-pressed="false">Symbolism &amp; Culture</button>
      </div>
    </div>

    <div id="bt-body"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);

  function render() {
    $('bt-tabs').querySelectorAll('button[data-tab]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.tab === state.tab)));
    const body = $('bt-body');

    if (state.query.trim()) {
      const hits = searchAllTraditions(state.query);
      body.innerHTML = `
        <div class="card">
          <h3 style="margin-top:0">Search Results (${hits.length})</h3>
          <div class="grid-2">
            ${hits.map(h => `
              <div class="panel">
                <div style="display:flex;justify-content:space-between;gap:.4rem;margin-bottom:.25rem">
                  <strong>${esc(h.title)}</strong>
                  <span class="tag accent">${esc(h.category)}</span>
                </div>
                <p class="muted" style="margin:0;font-size:.83rem">${esc(h.subtitle)}</p>
              </div>
            `).join('') || `<p class="muted">No tradition entries match "${esc(state.query)}".</p>`}
          </div>
        </div>
      `;
      return;
    }

    if (state.tab === 'months') {
      body.innerHTML = `
        <div class="grid-2">
          ${DS.monthBirthstones.map(m => `
            <div class="card" style="border-left:4px solid ${esc(m.hexAccent || 'var(--accent)')}">
              <div style="display:flex;justify-content:space-between;align-items:baseline;margin-bottom:.3rem">
                <h3 style="margin:0">${m.monthNumber}. ${esc(m.month)}</h3>
                <span class="tag">${esc(m.season)}</span>
              </div>
              <p style="margin:0 0 .35rem;font-size:.88rem"><strong>Modern (JA/AGTA/GIA):</strong> ${esc(m.modern.map(g => `${g.name} (Mohs ${g.mohs})`).join(', '))}</p>
              <p style="margin:0 0 .3rem;font-size:.83rem"><strong>Traditional:</strong> ${esc(m.traditional.join(', '))}</p>
              <p class="muted" style="margin:0 0 .3rem;font-size:.81rem"><strong>Regional:</strong> ${esc(Object.entries(m.regionalVariations || {}).map(([k, v]) => `${k}: ${v}`).join(' · '))}</p>
              <p class="muted" style="margin:0;font-size:.8rem"><strong>Care:</strong> ${esc(m.careGuidance)}</p>
            </div>
          `).join('')}
        </div>
      `;
    } else if (state.tab === 'anniv') {
      body.innerHTML = `
        <div class="grid-3">
          ${DS.weddingAnniversaries.map(a => `
            <div class="card">
              <div style="display:flex;justify-content:space-between;align-items:baseline;margin-bottom:.25rem">
                <strong>${esc(a.label)}</strong>
                <span class="tag accent">Year ${a.year}</span>
              </div>
              <p style="margin:0 0 .25rem;font-size:.86rem"><strong>Gemstone:</strong> ${esc(a.gemstone)}</p>
              <p style="margin:0 0 .25rem;font-size:.84rem"><strong>Metal:</strong> ${esc(a.preciousMetal)}</p>
              <p class="muted" style="margin:0;font-size:.8rem">Trad: ${esc(a.traditionalGift)} · Mod: ${esc(a.modernGift)}</p>
            </div>
          `).join('')}
        </div>
      `;
    } else if (state.tab === 'zodiac') {
      body.innerHTML = `
        <div class="grid-3">
          ${DS.zodiacGems.map(z => `
            <div class="card">
              <div style="display:flex;justify-content:space-between;align-items:baseline;margin-bottom:.25rem">
                <strong>${esc(z.sign)}</strong>
                <span class="tag">${esc(z.element)}</span>
              </div>
              <div class="muted" style="font-size:.78rem;margin-bottom:.35rem">${esc(z.dates)}</div>
              <p style="margin:0 0 .25rem;font-size:.84rem"><strong>Traditional:</strong> ${esc(z.traditionalGems.join(', '))}</p>
              <p style="margin:0 0 .25rem;font-size:.84rem"><strong>Modern:</strong> ${esc(z.modernGems.join(', '))}</p>
              <p class="muted" style="margin:0;font-size:.79rem">${esc(z.historicalNote)}</p>
            </div>
          `).join('')}
        </div>
      `;
    } else if (state.tab === 'seasons') {
      body.innerHTML = `
        <div class="grid-2">
          ${DS.seasonalGems.map(s => `
            <div class="card">
              <h3 style="margin-top:0">${esc(s.season)} (${esc(s.months)})</h3>
              <p style="margin:0 0 .35rem;font-size:.88rem"><strong>Traditional Gems:</strong> ${esc(s.traditionalGems.join(', '))}</p>
              <p class="muted" style="margin:0;font-size:.83rem">${esc(s.historicalSummary)}</p>
            </div>
          `).join('')}
        </div>
      `;
    } else if (state.tab === 'planetary') {
      body.innerHTML = `
        <div class="grid-3">
          ${DS.planetaryTraditions.map(p => `
            <div class="card">
              <strong>${esc(p.body)}</strong>
              <div class="tag accent" style="margin:.3rem 0">${esc(p.gemstone)}</div>
              <div class="muted" style="font-size:.78rem;margin-bottom:.3rem">${esc(p.tradition)}</div>
              <p class="muted" style="margin:0;font-size:.8rem">${esc(p.historicalContext)}</p>
            </div>
          `).join('')}
        </div>
      `;
    } else if (state.tab === 'days') {
      body.innerHTML = `
        <div class="grid-2">
          ${DS.daysOfWeek.map(d => `
            <div class="card">
              <div style="display:flex;justify-content:space-between;align-items:baseline;margin-bottom:.25rem">
                <strong>${esc(d.day)}</strong>
                <span class="tag">${esc(d.planetaryRoot)}</span>
              </div>
              <p style="margin:0 0 .25rem;font-size:.86rem"><strong>Gemstones:</strong> ${esc(d.gemstones.join(', '))}</p>
              <p class="muted" style="margin:0;font-size:.81rem">${esc(d.historicalNote)}</p>
            </div>
          `).join('')}
        </div>
      `;
    } else {
      body.innerHTML = `
        <div class="grid-2" style="margin-bottom:1rem">
          ${DS.historicalSymbolism.map(s => `
            <div class="card">
              <h3 style="margin-top:0">${esc(s.gemstone)}</h3>
              <p style="margin:0 0 .25rem;font-size:.83rem"><strong>Etymology:</strong> ${esc(s.etymology)}</p>
              <p style="margin:0 0 .25rem;font-size:.83rem"><strong>Historical Themes:</strong> ${esc(s.historicalThemes)}</p>
              <p class="muted" style="margin:0;font-size:.8rem"><strong>Scientific Distinction:</strong> ${esc(s.scientificDistinction)}</p>
            </div>
          `).join('')}
        </div>
        <div class="grid-2">
          ${DS.culturalTraditions.map(c => `
            <div class="card">
              <div style="display:flex;justify-content:space-between;gap:.4rem;align-items:baseline;margin-bottom:.3rem">
                <strong>${esc(c.title)}</strong>
                <span class="tag">${esc(c.regionPeriod)}</span>
              </div>
              <p class="muted" style="margin:0;font-size:.83rem">${esc(c.summary)}</p>
            </div>
          `).join('')}
        </div>
      `;
    }
  }

  $('bt-q').oninput = e => { state.query = e.target.value; render(); };
  $('bt-tabs').querySelectorAll('button[data-tab]').forEach(b => { b.onclick = () => { state.tab = b.dataset.tab; state.query = ''; $('bt-q').value = ''; render(); }; });
  $('bt-copy').onclick = () => {
    const txt = `MineralAtlas Birthstones & Traditions\n` + DS.monthBirthstones.map(m => `${m.month}: ${m.modern.map(g => g.name).join(', ')} (Trad: ${m.traditional.join(', ')})`).join('\n');
    ctx.copyText(txt, 'Birthstones reference copied');
  };
  $('bt-reset').onclick = () => { state = { tab: 'months', query: '' }; $('bt-q').value = ''; render(); ctx.showToast('Reset traditions view'); };

  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 2. INTERACTIVE BIRTHSTONE FINDER
// ═══════════════════════════════════════════════════════════════════════════
export function mountBirthstoneFinder(container, ctx) {
  let state = { month: 7, day: '15', dayOfWeek: 'Sunday' };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">INTERACTIVE LOOKUP · MODERN, TRADITIONAL &amp; REGIONAL CHARTS</p>
        <h1>Interactive Birthstone Finder</h1>
        <p class="muted">Find modern (JA/AGTA/GIA), traditional, UK NAJ, and Japan 2021 birthstones by month, exact birthday (with leap-year calendar validation), zodiac sign, season, or day of week.</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="form-grid">
          <div class="field">
            <label for="bf-month">Birth Month</label>
            <select id="bf-month">
              ${DS.monthBirthstones.map(m => `<option value="${m.monthNumber}"${m.monthNumber === state.month ? ' selected' : ''}>${m.monthNumber} — ${esc(m.month)}</option>`).join('')}
            </select>
          </div>
          <div class="field">
            <label for="bf-day">Optional Day of Month (1–31)</label>
            <input id="bf-day" type="number" min="1" max="31" step="1" value="${esc(state.day)}" placeholder="e.g. 15 or 29">
          </div>
          <div class="field" style="grid-column:1/-1">
            <label for="bf-dow">Optional Day of Week</label>
            <select id="bf-dow">
              ${DS.daysOfWeek.map(d => `<option value="${esc(d.day)}">${esc(d.day)} (${esc(d.planetaryRoot)})</option>`).join('')}
            </select>
          </div>
        </div>
        <div class="actions" style="margin-top:.9rem">
          <button type="button" class="btn primary" id="bf-copy">Copy Result</button>
          <button type="button" class="btn" id="bf-reset">Reset</button>
        </div>
      </div>

      <div class="card" id="bf-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastCopy = '';

  function render() {
    const m = findBirthstoneByMonth(state.month);
    const dayNum = state.day === '' ? null : Number(state.day);
    const dayErr = validateMonthDay(state.month, dayNum);
    const zodiac = !dayErr && dayNum !== null ? findZodiacByDate(state.month, dayNum) : null;
    const season = findSeasonByMonth(state.month);
    const dow = findDayOfWeek(state.dayOfWeek);

    lastCopy = [
      `MineralAtlas Birthstone Finder — ${m.month}${dayNum && !dayErr ? ` ${dayNum}` : ''}`,
      `Modern (JA/AGTA/GIA): ${m.modern.map(g => `${g.name} (Mohs ${g.mohs}, ${g.durability})`).join('; ')}`,
      `Traditional: ${m.traditional.join(', ')}`,
      `Regional Variations: ${Object.entries(m.regionalVariations || {}).map(([k, v]) => `${k}: ${v}`).join(' | ')}`,
      ...(zodiac ? [`Zodiac (${zodiac.sign}, ${zodiac.dates}): Traditional ${zodiac.traditionalGems.join(', ')} · Modern ${zodiac.modernGems.join(', ')}`] : []),
      ...(season ? [`Season (${season.season}): ${season.traditionalGems.join(', ')}`] : []),
      ...(dow ? [`Day of Week (${dow.day}): ${dow.gemstones.join(', ')}`] : []),
      `Care: ${m.careGuidance}`,
    ].join('\n');

    $('bf-output').innerHTML = `
      <div class="metric-hero" style="border-left:4px solid ${esc(m.hexAccent || 'var(--accent)')}">
        <p class="eyebrow">${esc(m.month)} · ${esc(m.colorTheme)}</p>
        <div class="metric-value" style="font-size:clamp(1.25rem,2.3vw,1.7rem)">${esc(m.modern.map(g => g.name).join(' · '))}</div>
        <p class="metric-sub">Traditional: ${esc(m.traditional.join(', '))}</p>
      </div>
      ${dayErr ? `<div class="notice-banner err" style="margin-bottom:.75rem">${esc(dayErr)}</div>` : ''}
      <div class="kv-list">
        ${m.modern.map(g => `<div class="kv-row"><span class="kv-label">${esc(g.name)}</span><span class="kv-val">Mohs ${esc(g.mohs)} · ${esc(g.durability)}</span></div>`).join('')}
        ${Object.entries(m.regionalVariations || {}).map(([k, v]) => `<div class="kv-row"><span class="kv-label">${esc(k)}</span><span class="kv-val">${esc(v)}</span></div>`).join('')}
        ${zodiac ? `<div class="kv-row"><span class="kv-label">Zodiac (${esc(zodiac.sign)})</span><span class="kv-val">${esc(zodiac.traditionalGems.join(', '))}</span></div>` : ''}
        ${season ? `<div class="kv-row"><span class="kv-label">Season (${esc(season.season)})</span><span class="kv-val">${esc(season.traditionalGems.join(', '))}</span></div>` : ''}
        ${dow ? `<div class="kv-row"><span class="kv-label">${esc(dow.day)}</span><span class="kv-val">${esc(dow.gemstones.join(', '))}</span></div>` : ''}
      </div>
      <p style="margin:.5rem 0 .25rem;font-size:.84rem"><strong>Care Guidance:</strong> ${esc(m.careGuidance)}</p>
      <p class="muted" style="margin:0;font-size:.8rem"><strong>Historical Context:</strong> ${esc(m.historicalNotes)}</p>
    `;
  }

  $('bf-month').onchange = e => { state.month = Number(e.target.value); render(); };
  $('bf-day').oninput = e => { state.day = e.target.value; render(); };
  $('bf-dow').onchange = e => { state.dayOfWeek = e.target.value; render(); };
  $('bf-copy').onclick = () => ctx.copyText(lastCopy, 'Birthstone details copied');
  $('bf-reset').onclick = () => { state = { month: 7, day: '15', dayOfWeek: 'Sunday' }; $('bf-month').value = '7'; $('bf-day').value = '15'; $('bf-dow').value = 'Sunday'; render(); ctx.showToast('Birthstone finder reset'); };

  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 3. INTERACTIVE WEDDING ANNIVERSARY FINDER
// ═══════════════════════════════════════════════════════════════════════════
export function mountAnniversaryFinder(container, ctx) {
  let year = 25;
  const quickYears = [1, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 60, 75];

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">31 OFFICIAL MILESTONES (YEARS 1–75) · GEMSTONES &amp; PRECIOUS METALS</p>
        <h1>Interactive Wedding Anniversary Finder</h1>
        <p class="muted">Enter any anniversary year to look up canonical JA/AGTA gemstones, precious metals, traditional vs. modern gifts, and nearest milestones.</p>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <div class="field" style="margin-bottom:.75rem">
          <label for="af-year">Anniversary Year (1–100)</label>
          <input id="af-year" type="number" min="1" max="100" step="1" value="25">
        </div>
        <div class="chip-row" id="af-quick" style="margin-bottom:.85rem">
          ${quickYears.map(y => `<button type="button" class="chip" data-y="${y}">Year ${y}</button>`).join('')}
        </div>
        <div class="actions">
          <button type="button" class="btn primary" id="af-copy">Copy Milestone</button>
          <a class="btn" href="#precious-metals">Open Precious Metals Lab →</a>
          <button type="button" class="btn" id="af-reset">Reset</button>
        </div>
      </div>

      <div class="card" id="af-output"></div>
    </div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastCopy = '';

  function render() {
    const res = findAnniversaryByYear(year);
    const primary = res.exact || res.nearestNext || res.nearestPrevious;
    lastCopy = [
      `MineralAtlas Wedding Anniversary Finder — Year ${res.requestedYear}`,
      res.summaryNote,
      ...(primary ? [
        `Milestone: ${primary.label}`,
        `Gemstone: ${primary.gemstone} | Precious Metal: ${primary.preciousMetal}`,
        `Traditional Gift: ${primary.traditionalGift} | Modern Gift: ${primary.modernGift}`,
        `Notes: ${primary.notes}`,
      ] : []),
    ].join('\n');

    $('af-output').innerHTML = `
      <div class="metric-hero">
        <p class="eyebrow">${res.exact ? 'EXACT MILESTONE MATCH' : `YEAR ${res.requestedYear} — NEAREST MILESTONES`}</p>
        <div class="metric-value" style="font-size:clamp(1.25rem,2.3vw,1.7rem)">${esc(primary ? `${primary.gemstone} · ${primary.preciousMetal}` : `Year ${res.requestedYear}`)}</div>
        <p class="metric-sub">${esc(res.summaryNote)}</p>
      </div>
      ${primary ? `
        <div class="kv-list">
          <div class="kv-row"><span class="kv-label">Milestone</span><span class="kv-val">${esc(primary.label)}</span></div>
          <div class="kv-row"><span class="kv-label">Official Gemstone</span><span class="kv-val">${esc(primary.gemstone)}</span></div>
          <div class="kv-row"><span class="kv-label">Precious Metal</span><span class="kv-val">${esc(primary.preciousMetal)}</span></div>
          <div class="kv-row"><span class="kv-label">Traditional Gift</span><span class="kv-val">${esc(primary.traditionalGift)}</span></div>
          <div class="kv-row"><span class="kv-label">Modern Gift</span><span class="kv-val">${esc(primary.modernGift)}</span></div>
          <div class="kv-row"><span class="kv-label">Color Theme</span><span class="kv-val">${esc(primary.colorTheme)}</span></div>
        </div>
        <p class="muted" style="margin:.45rem 0 0;font-size:.83rem">${esc(primary.notes)}</p>
      ` : ''}
      ${!res.exact && res.nearestPrevious && res.nearestNext ? `
        <div class="grid-2" style="margin-top:.75rem">
          <div class="panel"><strong>Previous: ${esc(res.nearestPrevious.label)}</strong><div class="muted" style="font-size:.82rem">${esc(res.nearestPrevious.gemstone)} · ${esc(res.nearestPrevious.preciousMetal)}</div></div>
          <div class="panel"><strong>Upcoming: ${esc(res.nearestNext.label)}</strong><div class="muted" style="font-size:.82rem">${esc(res.nearestNext.gemstone)} · ${esc(res.nearestNext.preciousMetal)}</div></div>
        </div>
      ` : ''}
    `;
  }

  $('af-year').oninput = e => { year = Math.max(1, Number(e.target.value) || 1); render(); };
  $('af-quick').querySelectorAll('button[data-y]').forEach(b => { b.onclick = () => { year = Number(b.dataset.y); $('af-year').value = String(year); render(); }; });
  $('af-copy').onclick = () => ctx.copyText(lastCopy, 'Anniversary milestone copied');
  $('af-reset').onclick = () => { year = 25; $('af-year').value = '25'; render(); ctx.showToast('Reset to 25th Anniversary'); };

  render();
}

// ═══════════════════════════════════════════════════════════════════════════
// 4. INTERACTIVE JEWELRY GIFT FINDER
// ═══════════════════════════════════════════════════════════════════════════
export function mountJewelryGiftFinder(container, ctx) {
  const defaults = { occasionId: DS.giftOccasions[0]?.id || '', birthMonth: '', anniversaryYear: '', durabilityFilter: 'Any', colorQuery: '', metalQuery: '' };
  let state = { ...defaults };

  container.innerHTML = `
    <div class="page-head">
      <div>
        <p class="eyebrow">PRACTICAL JEWELRY GIFT ENGINE · MOHS &amp; DURABILITY CARE ALERTS</p>
        <h1>Interactive Jewelry Gift Finder</h1>
        <p class="muted">Match gemstones, precious metals, and jewelry styles by occasion, birth month, anniversary year, everyday durability (Mohs 7.5–10), and color with built-in care alerts.</p>
      </div>
    </div>

    <div class="card" style="margin-bottom:1rem">
      <div class="form-grid">
        <div class="field">
          <label for="gf-occ">Occasion</label>
          <select id="gf-occ">${DS.giftOccasions.map(o => `<option value="${esc(o.id)}">${esc(o.occasion)}</option>`).join('')}</select>
        </div>
        <div class="field">
          <label for="gf-dur">Durability Preference</label>
          <select id="gf-dur">${GIFT_DURABILITY_FILTERS.map(f => `<option value="${f.id}">${esc(f.label)}</option>`).join('')}</select>
        </div>
        <div class="field">
          <label for="gf-mon">Optional Birth Month</label>
          <select id="gf-mon">
            <option value="">— Any month —</option>
            ${DS.monthBirthstones.map(m => `<option value="${m.monthNumber}">${m.monthNumber} — ${esc(m.month)}</option>`).join('')}
          </select>
        </div>
        <div class="field">
          <label for="gf-anniv">Optional Anniversary Year</label>
          <input id="gf-anniv" type="number" min="1" max="100" step="1" placeholder="e.g. 10 or 25">
        </div>
        <div class="field">
          <label for="gf-col">Optional Color Keyword</label>
          <input id="gf-col" type="text" placeholder="e.g. blue, green, red, pink">
        </div>
        <div class="field">
          <label for="gf-met">Optional Metal Keyword</label>
          <input id="gf-met" type="text" placeholder="e.g. platinum, gold, silver">
        </div>
      </div>
      <div class="actions" style="margin-top:.85rem">
        <button type="button" class="btn primary" id="gf-copy">Copy Recommendations</button>
        <button type="button" class="btn" id="gf-reset">Reset</button>
      </div>
    </div>

    <div id="gf-output"></div>
  `;

  const $ = id => container.querySelector(`#${id}`);
  let lastRecs = [];

  function render() {
    lastRecs = recommendGifts({
      occasionId: state.occasionId,
      birthMonth: state.birthMonth ? Number(state.birthMonth) : null,
      anniversaryYear: state.anniversaryYear ? Number(state.anniversaryYear) : null,
      durabilityFilter: state.durabilityFilter,
      colorQuery: state.colorQuery,
      metalQuery: state.metalQuery,
    });

    $('gf-output').innerHTML = `
      <div class="card">
        <h3 style="margin-top:0">Recommended Gemstones &amp; Settings (${lastRecs.length})</h3>
        <div class="grid-2">
          ${lastRecs.map(r => `
            <div class="panel">
              <div style="display:flex;justify-content:space-between;gap:.4rem;align-items:baseline;margin-bottom:.25rem">
                <strong>${esc(r.gemstoneName)}</strong>
                <span class="tag accent">Mohs ${esc(r.mohs)}</span>
              </div>
              <div style="font-size:.82rem;color:var(--accent);font-weight:600;margin-bottom:.3rem">${esc(r.matchReason)}</div>
              <div class="muted" style="font-size:.8rem;margin-bottom:.25rem">Color: ${esc(r.color)} · Durability: ${esc(r.durability)}</div>
              <div style="font-size:.82rem;margin-bottom:.25rem"><strong>Suggested Metals:</strong> ${esc(r.recommendedMetals.join(', '))}</div>
              <div style="font-size:.82rem;margin-bottom:.3rem"><strong>Suggested Styles:</strong> ${esc(r.suggestedStyles.join(', '))}</div>
              <div class="muted" style="font-size:.79rem"><strong>Care Alert:</strong> ${esc(r.careAlert)}</div>
            </div>
          `).join('') || `<p class="muted">No gemstones match all active filters — try loosening durability, color, or metal constraints.</p>`}
        </div>
      </div>
    `;
  }

  $('gf-occ').onchange = e => { state.occasionId = e.target.value; render(); };
  $('gf-dur').onchange = e => { state.durabilityFilter = e.target.value; render(); };
  $('gf-mon').onchange = e => { state.birthMonth = e.target.value; render(); };
  $('gf-anniv').oninput = e => { state.anniversaryYear = e.target.value; render(); };
  $('gf-col').oninput = e => { state.colorQuery = e.target.value; render(); };
  $('gf-met').oninput = e => { state.metalQuery = e.target.value; render(); };
  $('gf-copy').onclick = () => {
    const txt = `MineralAtlas Jewelry Gift Recommendations (${lastRecs.length})\n` + lastRecs.slice(0, 8).map(r => `• ${r.gemstoneName} (Mohs ${r.mohs}): ${r.matchReason} | Metals: ${r.recommendedMetals.join(', ')} | Care: ${r.careAlert}`).join('\n');
    ctx.copyText(txt, 'Gift recommendations copied');
  };
  $('gf-reset').onclick = () => {
    state = { ...defaults };
    $('gf-occ').value = state.occasionId;
    $('gf-dur').value = 'Any';
    $('gf-mon').value = '';
    $('gf-anniv').value = '';
    $('gf-col').value = '';
    $('gf-met').value = '';
    render();
    ctx.showToast('Gift finder reset');
  };

  render();
}
