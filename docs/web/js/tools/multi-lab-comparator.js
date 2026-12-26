/**
 * MineralAtlas Web — Multi-Lab Report Comparator UI (Scoped / Lite)
 *
 * Route: #lab-multi-lab-comparator (androidId: lab.multi_lab_comparator)
 * Session-only side-by-side GIA / SSEF / Gübelin / AGL comparator preserving verbatim wording,
 * explicit ObservationStates, user-defined tolerances & JSON import/export (no SQLite revision vault).
 */

import {
  MATERIAL_CLASSES,
  REPORT_KINDS,
  OBSERVATION_STATES,
  OBSERVATION_FIELDS,
  MULTILAB_PRESETS,
  MULTILAB_DISCLAIMER,
  compareReports,
  formatMultiLabCopySummary,
} from '../engines/multi-lab-comparator-engine.js';

function esc(s) {
  return String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function clonePreset(p) {
  return {
    itemId: p.itemId,
    componentId: p.componentId || '',
    weightTol: p.parameters.weightDeltaThresholdCt != null ? String(p.parameters.weightDeltaThresholdCt) : '',
    dimTol: p.parameters.dimensionDeltaThresholdMm != null ? String(p.parameters.dimensionDeltaThresholdMm) : '',
    basisLabel: p.parameters.parameterBasisLabel || '',
    reports: p.reports.map(r => ({
      ...r,
      weightCt: r.weightCt != null ? String(r.weightCt) : '',
      dimsText: (r.dimensionsMm || []).join(', '),
      speciesVariety: { ...r.speciesVariety },
      treatmentCall: { ...r.treatmentCall },
      originOpinion: { ...r.originOpinion },
      colorCall: { ...r.colorCall },
      clarityCall: { ...r.clarityCall },
      cutGrade: { ...r.cutGrade },
      fluorescence: { ...r.fluorescence },
    })),
  };
}

export function mount(container, ctx) {
  let state = clonePreset(MULTILAB_PRESETS[0]);
  let activeEditIdx = 0;
  let importMsg = '';

  function toEngineReports() {
    return state.reports.map(r => ({
      ...r,
      itemId: state.itemId,
      componentId: state.componentId || null,
      revisionNo: Number(r.revisionNo || 1),
      weightCt: String(r.weightCt ?? '').trim() === '' ? null : Number(r.weightCt),
      dimensionsMm: String(r.dimsText ?? '').trim()
        ? String(r.dimsText).split(/[\s,x×]+/i).filter(Boolean).map(Number)
        : [],
    }));
  }

  function render(focusInfo = null) {
    if (activeEditIdx >= state.reports.length) activeEditIdx = Math.max(0, state.reports.length - 1);
    const cmp = compareReports({
      targetItemId: state.itemId,
      targetComponentId: state.componentId || null,
      reports: toEngineReports(),
      parameters: {
        weightDeltaThresholdCt: state.weightTol === '' ? null : Number(state.weightTol),
        dimensionDeltaThresholdMm: state.dimTol === '' ? null : Number(state.dimTol),
        parameterBasisLabel: state.basisLabel,
      },
    });
    const cur = state.reports[activeEditIdx];

    container.innerHTML = `
      <div class="tool-header">
        <div>
          <span class="eyebrow">Laboratories &middot; Scoped Web Lite (Session-Only Comparator)</span>
          <h2>Multi-Lab Report Comparator</h2>
          <p>Side-by-side verbatim comparison of 2\u20134 GIA, SSEF, G\u00fcbelin, or AGL reports preserving exact wording, explicit observation states, user-defined tolerances &amp; JSON session export. Persistent SQLite v4 revision vaults stay in Android Full Edition.</p>
        </div>
      </div>

      <div class="card" style="margin-bottom:14px;">
        <span class="muted" style="font-size:0.8rem;display:block;margin-bottom:6px;">Sample Comparison Scenarios:</span>
        <div class="actions" style="margin-bottom:10px;">
          ${MULTILAB_PRESETS.map((p, i) => `<button type="button" class="btn-sm" data-preset="${i}">${esc(p.label)}</button>`).join('')}
        </div>
        <div class="grid-3">
          <div class="field">
            <label for="ml-item">Target Item ID</label>
            <input id="ml-item" type="text" value="${esc(state.itemId)}" />
          </div>
          <div class="field">
            <label for="ml-comp">Component ID (optional)</label>
            <input id="ml-comp" type="text" value="${esc(state.componentId)}" placeholder="e.g. CENTER" />
          </div>
          <div class="field">
            <label for="ml-basis">Tolerance Basis Label</label>
            <input id="ml-basis" type="text" value="${esc(state.basisLabel)}" placeholder="Raw deltas only" />
          </div>
        </div>
        <div class="grid-3" style="margin-top:10px;">
          <div class="field">
            <label for="ml-wtol">Weight Tolerance (ct, blank = raw \u0394 only)</label>
            <input id="ml-wtol" type="text" inputmode="decimal" value="${esc(state.weightTol)}" placeholder="e.g. 0.02" />
          </div>
          <div class="field">
            <label for="ml-dtol">Dimension Tolerance (mm, blank = raw \u0394)</label>
            <input id="ml-dtol" type="text" inputmode="decimal" value="${esc(state.dimTol)}" placeholder="e.g. 0.10" />
          </div>
          <div class="field">
            <label>Session JSON &amp; Actions</label>
            <div class="actions" style="padding-top:4px;">
              <button type="button" class="btn-sm primary" id="ml-copy"${!cmp.valid ? ' disabled' : ''}>Copy Comparison</button>
              <button type="button" class="btn-sm" id="ml-export">Export JSON</button>
              <label class="btn-sm" style="cursor:pointer;">Import JSON<input id="ml-import" type="file" accept="application/json" style="display:none;" /></label>
              <button type="button" class="btn-sm" id="ml-reset">Reset</button>
            </div>
          </div>
        </div>
        ${importMsg ? `<p class="muted" style="margin:8px 0 0;font-size:0.82rem;">${esc(importMsg)}</p>` : ''}
      </div>

      ${!cmp.valid ? `
        <div class="notice-banner err" style="margin-bottom:14px;">
          <div><strong>Validation Error:</strong> ${cmp.errors.map(esc).join(' \u00b7 ')}</div>
        </div>
      ` : `
        ${cmp.crossLaboratoryWarning ? `<div class="notice-banner warn" style="margin-bottom:12px;"><div><strong>Cross-Laboratory Notice:</strong> ${esc(cmp.crossLaboratoryWarning)}</div></div>` : ''}
        ${cmp.disclosureReviewFlagged ? `<div class="notice-banner err" style="margin-bottom:12px;"><div><strong>Disclosure Review Flagged:</strong> Treatment / Enhancement wording or polarity differs across reports. Preserve all findings verbatim and review before commercial disclosure.</div></div>` : ''}
        ${cmp.revisionLinksDetected.length ? `<div class="notice-banner ok" style="margin-bottom:12px;"><div><strong>Revision Lineage Detected:</strong> ${cmp.revisionLinksDetected.map(esc).join(' \u00b7 ')}</div></div>` : ''}

        <div class="card" style="margin-bottom:14px;">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:10px;">
            <h3 style="margin:0;">Side-by-Side Verbatim Comparison Matrix</h3>
            <span class="badge ${cmp.hasConflictOrParameterExceedance ? 'warn' : 'ok'}">${cmp.hasConflictOrParameterExceedance ? 'Conflicts / Exceedances Flagged' : 'No Direct Polarity Conflicts'}</span>
          </div>
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Field</th>
                  ${cmp.reportLabels.map(lbl => `<th>${esc(lbl)}</th>`).join('')}
                  <th>Finding Status &amp; Note</th>
                </tr>
              </thead>
              <tbody>
                ${cmp.fieldComparisons.map(fc => {
                  const bCls = fc.status === 'EXACT_TEXT_AND_STATE_MATCH' || fc.status === 'WITHIN_USER_PARAMETER'
                    ? 'ok'
                    : (fc.status === 'CONFLICT_REVIEW_REQUIRED' || fc.status === 'EXCEEDS_USER_PARAMETER' ? 'warn' : '');
                  return `
                    <tr>
                      <td><strong>${esc(fc.fieldName)}</strong></td>
                      ${cmp.reportLabels.map(lbl => `<td style="font-size:0.86rem;">${esc(fc.verbatimByReport[lbl] || '\u2014')}</td>`).join('')}
                      <td style="font-size:0.82rem;">
                        <div><span class="badge ${bCls}">${esc(fc.statusLabel)}</span></div>
                        <div class="muted" style="margin-top:4px;">${esc(fc.note)}</div>
                      </td>
                    </tr>
                  `;
                }).join('')}
              </tbody>
            </table>
          </div>
        </div>
      `}

      <div class="card" style="margin-bottom:14px;">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:12px;">
          <div class="actions">
            ${state.reports.map((r, i) => `<button type="button" class="btn-sm${i === activeEditIdx ? ' primary' : ''}" data-rep-tab="${i}">${esc(r.laboratoryName || 'Lab')} #${esc(r.reportNumber || i + 1)}</button>`).join('')}
          </div>
          <div class="actions">
            <button type="button" class="btn-sm" id="ml-add-rep"${state.reports.length >= 4 ? ' disabled' : ''}>+ Add report (max 4)</button>
            <button type="button" class="btn-sm" id="ml-del-rep"${state.reports.length <= 2 ? ' disabled' : ''}>Remove active</button>
          </div>
        </div>

        ${cur ? `
          <div class="grid-3">
            <div class="field">
              <label for="ml-lab">Laboratory</label>
              <input id="ml-lab" type="text" value="${esc(cur.laboratoryName)}" placeholder="GIA, SSEF, G\u00fcbelin, AGL" />
            </div>
            <div class="field">
              <label for="ml-num">Report Number</label>
              <input id="ml-num" type="text" value="${esc(cur.reportNumber)}" />
            </div>
            <div class="field">
              <label for="ml-date">Report Date (ISO)</label>
              <input id="ml-date" type="text" value="${esc(cur.reportDateIso)}" placeholder="YYYY-MM-DD" />
            </div>
          </div>

          <div class="grid-3" style="margin-top:10px;">
            <div class="field">
              <label for="ml-rev">Revision #</label>
              <input id="ml-rev" type="number" min="1" value="${esc(cur.revisionNo)}" />
            </div>
            <div class="field">
              <label for="ml-kind">Report Kind</label>
              <select id="ml-kind">
                ${REPORT_KINDS.map(k => `<option value="${k}"${cur.reportKind === k ? ' selected' : ''}>${k}</option>`).join('')}
              </select>
            </div>
            <div class="field">
              <label for="ml-mat">Material Class</label>
              <select id="ml-mat">
                ${MATERIAL_CLASSES.map(m => `<option value="${m}"${cur.materialClass === m ? ' selected' : ''}>${m}</option>`).join('')}
              </select>
            </div>
          </div>

          <div class="grid-3" style="margin-top:10px;">
            <div class="field">
              <label for="ml-wt">Carat Weight (ct)</label>
              <input id="ml-wt" type="text" inputmode="decimal" value="${esc(cur.weightCt)}" placeholder="e.g. 3.04" />
            </div>
            <div class="field">
              <label for="ml-dims">Dimensions (mm, comma/x separated)</label>
              <input id="ml-dims" type="text" value="${esc(cur.dimsText)}" placeholder="e.g. 9.12, 7.45, 4.62" />
            </div>
            <div class="field">
              <label for="ml-parent">Parent Report ID (for revisions)</label>
              <input id="ml-parent" type="text" value="${esc(cur.parentReportId || '')}" placeholder="Optional" />
            </div>
          </div>

          <div style="margin-top:14px;display:flex;flex-direction:column;gap:10px;">
            ${OBSERVATION_FIELDS.map(f => {
              const obs = cur[f.key] || { originalText: '', state: 'NOT_REPORTED' };
              return `
                <div class="grid-2" style="padding:10px;border-radius:10px;background:var(--surface-2);">
                  <div class="field">
                    <label for="ml-obs-txt-${f.key}">${esc(f.label)} \u2014 Verbatim Text</label>
                    <input id="ml-obs-txt-${f.key}" data-obs-txt="${f.key}" type="text" value="${esc(obs.originalText)}" placeholder="Exact wording from report\u2026" />
                  </div>
                  <div class="field">
                    <label for="ml-obs-st-${f.key}">Observation State</label>
                    <select id="ml-obs-st-${f.key}" data-obs-st="${f.key}">
                      ${OBSERVATION_STATES.map(s => `<option value="${s}"${obs.state === s ? ' selected' : ''}>${s}</option>`).join('')}
                    </select>
                  </div>
                </div>
              `;
            }).join('')}
          </div>
        ` : ''}
      </div>

      <div class="source-box">
        <strong>Scientific Guardrail:</strong> ${esc(MULTILAB_DISCLAIMER)}
      </div>
    `;

    const bindTop = (sel, key) => {
      container.querySelector(sel)?.addEventListener('input', e => {
        state[key] = e.target.value;
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    };
    bindTop('#ml-item', 'itemId');
    bindTop('#ml-comp', 'componentId');
    bindTop('#ml-basis', 'basisLabel');
    bindTop('#ml-wtol', 'weightTol');
    bindTop('#ml-dtol', 'dimTol');

    container.querySelectorAll('[data-preset]').forEach(btn => {
      btn.addEventListener('click', () => {
        state = clonePreset(MULTILAB_PRESETS[Number(btn.dataset.preset)]);
        activeEditIdx = 0;
        importMsg = '';
        render();
      });
    });

    container.querySelectorAll('[data-rep-tab]').forEach(btn => {
      btn.addEventListener('click', () => { activeEditIdx = Number(btn.dataset.repTab); render(); });
    });

    container.querySelector('#ml-add-rep')?.addEventListener('click', () => {
      if (state.reports.length >= 4) return;
      const n = state.reports.length + 1;
      state.reports.push({
        reportId: `R-CUSTOM-${Date.now().toString().slice(-4)}-${n}`,
        itemId: state.itemId,
        componentId: state.componentId,
        laboratoryName: `Lab ${n}`,
        reportNumber: `00000${n}`,
        revisionNo: 1,
        reportKind: 'ORIGINAL',
        parentReportId: '',
        reportDateIso: '',
        materialClass: 'COLORED_STONE',
        weightCt: '',
        dimsText: '',
        speciesVariety: { originalText: '', state: 'NOT_REPORTED' },
        treatmentCall: { originalText: '', state: 'NOT_REPORTED' },
        originOpinion: { originalText: '', state: 'NOT_REPORTED' },
        colorCall: { originalText: '', state: 'NOT_REPORTED' },
        clarityCall: { originalText: '', state: 'NOT_REPORTED' },
        cutGrade: { originalText: '', state: 'NOT_REPORTED' },
        fluorescence: { originalText: '', state: 'NOT_REPORTED' },
      });
      activeEditIdx = state.reports.length - 1;
      render();
    });

    container.querySelector('#ml-del-rep')?.addEventListener('click', () => {
      if (state.reports.length <= 2) return;
      state.reports.splice(activeEditIdx, 1);
      activeEditIdx = Math.max(0, activeEditIdx - 1);
      render();
    });

    const bindRep = (sel, key) => {
      container.querySelector(sel)?.addEventListener('input', e => {
        cur[key] = e.target.value;
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    };
    bindRep('#ml-lab', 'laboratoryName');
    bindRep('#ml-num', 'reportNumber');
    bindRep('#ml-date', 'reportDateIso');
    bindRep('#ml-rev', 'revisionNo');
    bindRep('#ml-wt', 'weightCt');
    bindRep('#ml-dims', 'dimsText');
    bindRep('#ml-parent', 'parentReportId');

    container.querySelector('#ml-kind')?.addEventListener('change', e => { cur.reportKind = e.target.value; render(); });
    container.querySelector('#ml-mat')?.addEventListener('change', e => { cur.materialClass = e.target.value; render(); });

    container.querySelectorAll('[data-obs-txt]').forEach(inp => {
      inp.addEventListener('input', e => {
        const k = inp.dataset.obsTxt;
        cur[k].originalText = e.target.value;
        render({ id: e.target.id, pos: e.target.selectionStart });
      });
    });
    container.querySelectorAll('[data-obs-st]').forEach(sel => {
      sel.addEventListener('change', e => {
        const k = sel.dataset.obsSt;
        cur[k].state = e.target.value;
        render();
      });
    });

    container.querySelector('#ml-copy')?.addEventListener('click', () => {
      if (cmp.valid) ctx.copyText(formatMultiLabCopySummary(cmp), 'Copied multi-lab comparison');
    });

    container.querySelector('#ml-reset')?.addEventListener('click', () => {
      state = clonePreset(MULTILAB_PRESETS[0]);
      activeEditIdx = 0;
      importMsg = '';
      render();
    });

    container.querySelector('#ml-export')?.addEventListener('click', () => {
      const payload = {
        schema: 'mineralatlas.multilab.session.v1',
        exportedAtIso: new Date().toISOString(),
        itemId: state.itemId,
        componentId: state.componentId,
        parameters: {
          weightDeltaThresholdCt: state.weightTol === '' ? null : Number(state.weightTol),
          dimensionDeltaThresholdMm: state.dimTol === '' ? null : Number(state.dimTol),
          parameterBasisLabel: state.basisLabel,
        },
        reports: toEngineReports(),
      };
      const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `mineralatlas-multilab-${(state.itemId || 'session').replace(/[^a-z0-9_-]/gi, '_')}.json`;
      a.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
      ctx.showToast('Exported session JSON');
    });

    container.querySelector('#ml-import')?.addEventListener('change', e => {
      const file = e.target.files?.[0];
      if (!file) return;
      file.text().then(txt => {
        const parsed = JSON.parse(txt);
        if (!Array.isArray(parsed.reports) || parsed.reports.length < 2) {
          throw new Error('JSON must contain at least 2 reports.');
        }
        state = clonePreset({
          itemId: parsed.itemId || 'IMPORTED-ITEM',
          componentId: parsed.componentId || '',
          parameters: parsed.parameters || { weightDeltaThresholdCt: null, dimensionDeltaThresholdMm: null, parameterBasisLabel: '' },
          reports: parsed.reports,
        });
        activeEditIdx = 0;
        importMsg = `Loaded ${parsed.reports.length} reports from ${file.name}.`;
        render();
      }).catch(err => {
        importMsg = `Import failed: ${err?.message || err}`;
        render();
      });
    });

    if (focusInfo?.id) {
      const el = container.querySelector(`#${focusInfo.id}`);
      if (el) {
        el.focus();
        if (typeof focusInfo.pos === 'number' && el.setSelectionRange) {
          el.setSelectionRange(focusInfo.pos, focusInfo.pos);
        }
      }
    }
  }

  render();
  return () => {};
}
