/**
 * MineralAtlas Web — Precious Metals & Jeweler Engineering Engine (Full 60-Mode Parity)
 * Exact read-only port of `PreciousMetalsEngine.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { PRECIOUS_METALS_DATASET } from './precious-metals-data.js';
import {
  calculateStrand,
  classifyStrandLength,
  buildGraduatedDiameterSeries,
} from './pearl-engine.js';

export { PRECIOUS_METALS_DATASET };

export const TROY_OZ_GRAMS = 31.1034768;
export const DWT_GRAMS = 1.55517384;
export const GRAIN_GRAMS = 0.06479891;
export const CARAT_GRAMS = 0.2;
export const MM_PER_INCH = 25.4;
export const FARADAY_C_PER_MOL = 96485.33212;

export function fmt(v, d = 2) {
  return Number.isFinite(v) ? v.toFixed(d) : '0';
}

export function normalizeText(raw) {
  return String(raw ?? '')
    .trim()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9./+\-\s]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

export function toCopyText(res) {
  if (!res) return '';
  const lines = [
    `${res.title} (${res.classification})`,
    `Result: ${res.primaryHeadline}`,
    ...res.metrics.map(([k, v]) => `• ${k}: ${v}`),
    `Formula: ${res.formulaUsed}`,
  ];
  if (res.assumptions?.length) lines.push(`Assumptions: ${res.assumptions.join(' ')}`);
  if (res.limitations?.length) lines.push(`Limitations: ${res.limitations.join(' ')}`);
  lines.push(`Source: ${res.sourceRef}`);
  return lines.join('\n');
}

function makeRes(obj) {
  return {
    diagramType: 'None',
    diagramParamA: 0,
    diagramParamB: 0,
    diagramParamC: 0,
    diagramLabel: '',
    assumptions: [],
    limitations: [],
    ...obj,
  };
}

// ═══════════════════════════════════════════════════════════════════════════
// PART 1: PRECIOUS METAL CALCULATORS (#1 – #15)
// ═══════════════════════════════════════════════════════════════════════════

export function calcMetalValue(weightGrams, finenessPermille, spotPricePerTroyOz, currency = 'USD') {
  if (!(weightGrams > 0) || !(finenessPermille >= 0.1 && finenessPermille <= 1000.0) || !(spotPricePerTroyOz >= 0)) return null;
  const fineGrams = weightGrams * (finenessPermille / 1000.0);
  const pricePerFineGram = spotPricePerTroyOz / TROY_OZ_GRAMS;
  const fineOz = fineGrams / TROY_OZ_GRAMS;
  const value = fineGrams * pricePerFineGram;
  return makeRes({
    calcId: 'pm_value',
    title: 'Precious Metal Value Calculator',
    classification: 'Exact Mathematical (Intrinsic Melt Value)',
    primaryHeadline: `${currency} ${fmt(value, 2)}`,
    metrics: [
      ['Fine Metal Weight', `${fmt(fineGrams, 3)} g (${fmt(fineOz, 4)} ozt)`],
      ['Price per Fine Gram', `${currency} ${fmt(pricePerFineGram, 2)} / g`],
      [`Price per Alloy Gram (${fmt(finenessPermille, 1)}‰)`, `${currency} ${fmt(pricePerFineGram * finenessPermille / 1000.0, 2)} / g`],
      ['Gross Alloy Weight', `${fmt(weightGrams, 3)} g (${fmt(weightGrams / DWT_GRAMS, 2)} dwt)`],
    ],
    formulaUsed: 'Value = Weight_g × (Fineness / 1000) × (SpotPricePerOzt / 31.1034768)',
    assumptions: [`Uses user-entered spot price (${currency} ${fmt(spotPricePerTroyOz, 2)}/ozt) and fineness ${fmt(finenessPermille, 1)}‰.`],
    limitations: ['Intrinsic melt value only — excludes refining fees, design/labor value, gemstones, or dealer spread. A purity stamp does not guarantee assayed fineness.'],
    sourceRef: 'ISO 9202 Fineness Standard · Troy Ounce = 31.1034768 g',
    diagramType: 'AlloyBar',
    diagramParamA: finenessPermille / 10.0,
    diagramParamB: 100.0 - (finenessPermille / 10.0),
    diagramLabel: `${fmt(finenessPermille / 10.0, 1)}% Pure · ${fmt(100.0 - finenessPermille / 10.0, 1)}% Alloy`,
  });
}

export function calcKaratFineness(value, inputSystem) {
  if (!(value > 0)) return null;
  let millesimal;
  if (inputSystem === 'Karat') { if (value > 24.0) return null; millesimal = (value / 24.0) * 1000.0; }
  else if (inputSystem === 'Millesimal') { if (value > 1000.0) return null; millesimal = value; }
  else if (inputSystem === 'Percent') { if (value > 100.0) return null; millesimal = value * 10.0; }
  else if (inputSystem === 'Zolotnik') { if (value > 96.0) return null; millesimal = (value / 96.0) * 1000.0; }
  else if (inputSystem === 'Loth') { if (value > 16.0) return null; millesimal = (value / 16.0) * 1000.0; }
  else return null;

  const karat = (millesimal / 1000.0) * 24.0;
  const pct = millesimal / 10.0;
  const zolotnik = (millesimal / 1000.0) * 96.0;
  const loth = (millesimal / 1000.0) * 16.0;
  return makeRes({
    calcId: 'pm_karat_fineness',
    title: 'Karat & Fineness Converter',
    classification: 'Exact Mathematical',
    primaryHeadline: `${fmt(millesimal, 1)}‰ (${fmt(karat, 2)}K · ${fmt(pct, 2)}%)`,
    metrics: [
      ['Millesimal Fineness (ISO 9202)', `${fmt(millesimal, 2)} ‰`],
      ['Gold Karat (24-part)', `${fmt(karat, 2)} K`],
      ['Weight Percentage', `${fmt(pct, 2)} %`],
      ['Historical Russian Zolotnik (96-part)', `${fmt(zolotnik, 2)} zolotnik`],
      ['Historical German/Austrian Loth (16-part)', `${fmt(loth, 2)} loth`],
    ],
    formulaUsed: '‰ = (K/24)×1000 = %×10 = (Zolotnik/96)×1000 = (Loth/16)×1000',
    assumptions: [`Converted from ${inputSystem} = ${fmt(value, 2)}.`],
    limitations: ['Karat applies to gold only; Loth applies historically to silver. Nominal stamp values can differ slightly from exact fractions (e.g., 14K = 583.3‰ vs. 585‰ European mark).'],
    sourceRef: 'ISO 9202 · CIBJO Precious Metals Blue Book · Corti (2003)',
    diagramType: 'AlloyBar',
    diagramParamA: pct,
    diagramParamB: 100.0 - pct,
    diagramLabel: `${fmt(pct, 1)}% Fine Metal`,
  });
}

export function calcPureContent(grossGrams, finenessPermille) {
  if (!(grossGrams > 0) || !(finenessPermille >= 0.1 && finenessPermille <= 1000.0)) return null;
  const fine = grossGrams * finenessPermille / 1000.0;
  const alloy = grossGrams - fine;
  return makeRes({
    calcId: 'pm_pure_content',
    title: 'Pure Metal Content Calculator',
    classification: 'Exact Mathematical',
    primaryHeadline: `${fmt(fine, 3)} g Fine · ${fmt(alloy, 3)} g Alloy Metals`,
    metrics: [
      ['Fine Precious Metal', `${fmt(fine, 3)} g (${fmt(fine / TROY_OZ_GRAMS, 4)} ozt · ${fmt(fine / DWT_GRAMS, 3)} dwt)`],
      ['Non-Precious / Alloying Base', `${fmt(alloy, 3)} g (${fmt(100.0 - finenessPermille / 10.0, 2)}%)`],
      ['Gross Weight', `${fmt(grossGrams, 3)} g`],
    ],
    formulaUsed: 'Fine = Gross × (Fineness / 1000); Alloy = Gross − Fine',
    assumptions: [`Assumes solid homogeneous alloy at ${fmt(finenessPermille, 1)}‰.`],
    limitations: ['Does not apply to plated, gold-filled, vermeil, or bimetallic pieces.'],
    sourceRef: 'Grimwade — Basic Metallurgy of the Precious Metals',
    diagramType: 'AlloyBar',
    diagramParamA: finenessPermille / 10.0,
    diagramParamB: 100.0 - finenessPermille / 10.0,
    diagramLabel: `${fmt(fine, 2)} g Fine / ${fmt(alloy, 2)} g Base`,
  });
}

export function calcAlloyPreparation(targetTotalGrams, targetFineness, silverShareOfBasePct = 50.0) {
  if (!(targetTotalGrams > 0) || !(targetFineness >= 1.0 && targetFineness <= 999.9) || !(silverShareOfBasePct >= 0.0 && silverShareOfBasePct <= 100.0)) return null;
  const pureNeeded = targetTotalGrams * (targetFineness / 1000.0);
  const masterBase = targetTotalGrams - pureNeeded;
  const agPart = masterBase * (silverShareOfBasePct / 100.0);
  const cuPart = masterBase - agPart;
  return makeRes({
    calcId: 'pm_alloy_prep',
    title: 'Alloy Preparation Calculator',
    classification: 'Exact Mathematical Mass Balance',
    primaryHeadline: `${fmt(pureNeeded, 3)} g Fine + ${fmt(masterBase, 3)} g Master Alloy`,
    metrics: [
      ['Fine Precious Metal (1000‰)', `${fmt(pureNeeded, 3)} g`],
      ['Total Master / Base Alloy', `${fmt(masterBase, 3)} g`],
      [`Example Split — Silver (${fmt(silverShareOfBasePct, 0)}% of base)`, `${fmt(agPart, 3)} g`],
      [`Example Split — Copper/Other (${fmt(100.0 - silverShareOfBasePct, 0)}% of base)`, `${fmt(cuPart, 3)} g`],
      ['Finished Batch Weight', `${fmt(targetTotalGrams, 3)} g @ ${fmt(targetFineness, 1)}‰`],
    ],
    formulaUsed: 'Pure = TargetWeight × (TargetFineness / 1000); MasterAlloy = TargetWeight − Pure',
    assumptions: ['Assumes 999.9+ pure starting bullion and zero volatilization loss.'],
    limitations: ['Allow slight over-fineness tolerance (+1–2‰) when casting to satisfy statutory assay minimums; zinc volatilizes at high melt temperatures.'],
    sourceRef: 'Corti (WGC) · Handy & Harman (1914)',
    diagramType: 'AlloyBar',
    diagramParamA: targetFineness / 10.0,
    diagramParamB: 100.0 - targetFineness / 10.0,
    diagramLabel: `${fmt(pureNeeded, 2)}g Pure + ${fmt(masterBase, 2)}g Master`,
  });
}

export function calcAlloyDilution(currentGrams, currentFineness, targetFineness) {
  if (!(currentGrams > 0) || !(currentFineness >= 1.0 && currentFineness <= 1000.0) || !(targetFineness >= 1.0 && targetFineness < currentFineness)) return null;
  const addedBase = currentGrams * (currentFineness - targetFineness) / targetFineness;
  const finalWeight = currentGrams + addedBase;
  const fineMetal = currentGrams * (currentFineness / 1000.0);
  return makeRes({
    calcId: 'pm_alloy_dilution',
    title: 'Alloy Dilution Calculator',
    classification: 'Exact Mathematical Mass Balance',
    primaryHeadline: `Add ${fmt(addedBase, 3)} g Alloy Base → ${fmt(finalWeight, 3)} g @ ${fmt(targetFineness, 1)}‰`,
    metrics: [
      ['Base / Master Alloy to Add (0‰)', `${fmt(addedBase, 3)} g`],
      ['Final Total Batch Weight', `${fmt(finalWeight, 3)} g`],
      ['Conserved Fine Metal', `${fmt(fineMetal, 3)} g (${fmt(fineMetal / finalWeight * 1000.0, 2)}‰ verified)`],
      ['Target Karat Equivalent', `${fmt(targetFineness * 24.0 / 1000.0, 2)} K`],
    ],
    formulaUsed: 'AddedBase = W × (F_current − F_target) / F_target',
    assumptions: ['Added alloy contains 0‰ of the target precious metal.'],
    limitations: ['Verify base alloy color compatibility (yellow vs. rose vs. white) before melting.'],
    sourceRef: 'Grimwade — Basic Metallurgy · Gee (1881)',
    diagramType: 'AlloyBar',
    diagramParamA: targetFineness / 10.0,
    diagramParamB: 100.0 - targetFineness / 10.0,
    diagramLabel: `Diluted to ${fmt(targetFineness, 0)}‰`,
  });
}

export function calcAlloyEnrichment(currentGrams, currentFineness, targetFineness, addedFineness = 999.9) {
  if (!(currentGrams > 0) || !(currentFineness >= 1.0 && currentFineness < targetFineness) || !(targetFineness >= 1.0 && targetFineness < addedFineness) || addedFineness > 1000.0) return null;
  const addedFine = currentGrams * (targetFineness - currentFineness) / (addedFineness - targetFineness);
  const finalWeight = currentGrams + addedFine;
  const verifyF = (currentGrams * currentFineness + addedFine * addedFineness) / finalWeight;
  return makeRes({
    calcId: 'pm_alloy_enrichment',
    title: 'Alloy Enrichment Calculator',
    classification: 'Exact Mathematical Mass Balance',
    primaryHeadline: `Add ${fmt(addedFine, 3)} g (${fmt(addedFineness, 1)}‰) → ${fmt(finalWeight, 3)} g @ ${fmt(targetFineness, 1)}‰`,
    metrics: [
      ['High-Fineness Metal to Add', `${fmt(addedFine, 3)} g @ ${fmt(addedFineness, 1)}‰`],
      ['Final Batch Weight', `${fmt(finalWeight, 3)} g`],
      ['Round-Trip Verified Fineness', `${fmt(verifyF, 2)} ‰ (${fmt(verifyF * 24.0 / 1000.0, 2)} K)`],
    ],
    formulaUsed: 'AddedMetal = W × (F_target − F_current) / (F_added − F_target)',
    assumptions: [`Assumes accurate assayed starting fineness (${fmt(currentFineness, 1)}‰) and clean uncontaminated scrap.`],
    limitations: ['Do not mix solder-heavy or unknown white-gold nickel scrap with yellow gold without refining.'],
    sourceRef: 'Grimwade — Basic Metallurgy · Handy & Harman (1914)',
    diagramType: 'AlloyBar',
    diagramParamA: targetFineness / 10.0,
    diagramParamB: 100.0 - targetFineness / 10.0,
    diagramLabel: `Enriched to ${fmt(targetFineness, 0)}‰`,
  });
}

export function calcMixedKarat(lots) {
  const valid = (lots || []).filter(([w, f]) => w > 0 && f >= 0 && f <= 1000.0);
  if (!valid.length) return null;
  const totalW = valid.reduce((a, [w]) => a + w, 0);
  const totalFine = valid.reduce((a, [w, f]) => a + w * (f / 1000.0), 0);
  const mixedF = (totalFine / totalW) * 1000.0;
  const mixedK = mixedF * 24.0 / 1000.0;
  return makeRes({
    calcId: 'pm_mixed_karat',
    title: 'Mixed Karat Calculator',
    classification: 'Exact Weighted Mass Balance',
    primaryHeadline: `${fmt(mixedF, 2)}‰ (${fmt(mixedK, 2)}K) · ${fmt(totalW, 3)} g total`,
    metrics: [
      ['Resulting Fineness', `${fmt(mixedF, 2)} ‰ (${fmt(mixedF / 10.0, 2)}%)`],
      ['Resulting Karat', `${fmt(mixedK, 2)} K`],
      ['Total Combined Weight', `${fmt(totalW, 3)} g`],
      ['Total Fine Precious Metal', `${fmt(totalFine, 3)} g`],
      ['Lots Combined', `${valid.length}`],
    ],
    formulaUsed: 'F_mix = Σ(W_i × F_i) / Σ(W_i)',
    assumptions: ['Assumes all lots belong to the same precious metal family and melt homogeneously.'],
    limitations: ['Mixed melt may fall between legal hallmark grades (e.g., 16K) and require enrichment or dilution before hallmarking.'],
    sourceRef: 'ISO 9202 Mass Balance',
    diagramType: 'AlloyBar',
    diagramParamA: mixedF / 10.0,
    diagramParamB: 100.0 - mixedF / 10.0,
    diagramLabel: `${fmt(mixedK, 2)}K Blend`,
  });
}

export function calcMetalWeightConvert(value, fromUnit) {
  if (!(value > 0)) return null;
  const map = { g: 1, kg: 1000.0, ozt: TROY_OZ_GRAMS, dwt: DWT_GRAMS, gr: GRAIN_GRAMS, ct: CARAT_GRAMS };
  if (!(fromUnit in map)) return null;
  const grams = value * map[fromUnit];
  return makeRes({
    calcId: 'pm_weight_conv',
    title: 'Metal Weight Converter',
    classification: 'Exact International Mass Conversion',
    primaryHeadline: `${fmt(grams, 4)} g = ${fmt(grams / TROY_OZ_GRAMS, 4)} ozt`,
    metrics: [
      ['Grams (g)', fmt(grams, 4)],
      ['Kilograms (kg)', fmt(grams / 1000.0, 6)],
      ['Troy Ounces (ozt)', fmt(grams / TROY_OZ_GRAMS, 5)],
      ['Pennyweights (dwt)', fmt(grams / DWT_GRAMS, 4)],
      ['Troy Grains (gr)', fmt(grams / GRAIN_GRAMS, 3)],
      ['Metric Carats (ct)', fmt(grams / CARAT_GRAMS, 3)],
    ],
    formulaUsed: '1 ozt = 31.1034768 g = 20 dwt = 480 grains; 1 ct = 0.2 g',
    assumptions: [`Input: ${fmt(value, 4)} ${fromUnit}.`],
    limitations: ['Uses troy ounces (31.1034768 g), NOT avoirdupois ounces (28.3495 g).'],
    sourceRef: 'NIST Special Publication 811 · CIBJO',
  });
}

export function calcMetalDensity(components) {
  const valid = (components || []).filter(([, pct, rho]) => pct > 0 && rho > 0);
  const sumPct = valid.reduce((a, [, p]) => a + p, 0);
  if (!valid.length || Math.abs(sumPct - 100.0) > 0.5) return null;
  const invDensity = valid.reduce((a, [, p, r]) => a + (p / sumPct) / r, 0);
  const rho = 1.0 / invDensity;
  return makeRes({
    calcId: 'pm_density_est',
    title: 'Metal Density Estimator',
    classification: 'Theoretical Rule-of-Mixtures Estimate',
    primaryHeadline: `${fmt(rho, 2)} g/cm³ (estimated alloy density)`,
    metrics: [
      ['Theoretical Alloy Density', `${fmt(rho, 3)} g/cm³`],
      ['Volume per 10 g', `${fmt(10.0 / rho, 3)} cm³`],
      ['Composition Sum', `${fmt(sumPct, 1)}% (${valid.map(([n, p]) => `${fmt(p, 1)}% ${n}`).join(' + ')})`],
    ],
    formulaUsed: 'ρ_alloy = 1 / Σ(w_i / ρ_i)',
    assumptions: ['Ideal volume additivity of constituent pure elements at 20 °C.'],
    limitations: ['Real solid-solution alloys and castings typically vary ±1–3% due to lattice contraction/expansion and cast porosity.'],
    sourceRef: 'Grimwade — Basic Metallurgy · Corti (WGC)',
    diagramType: 'AlloyBar',
    diagramParamA: valid[0][1],
    diagramParamB: 100.0 - valid[0][1],
    diagramLabel: `ρ ≈ ${fmt(rho, 2)} g/cm³`,
  });
}

export function calcMetalReplacement(originalGrams, originalDensity, targetDensity) {
  if (!(originalGrams > 0) || !(originalDensity > 0) || !(targetDensity > 0)) return null;
  const ratio = targetDensity / originalDensity;
  const newGrams = originalGrams * ratio;
  const volCm3 = originalGrams / originalDensity;
  return makeRes({
    calcId: 'pm_replacement',
    title: 'Metal Replacement Weight Calculator',
    classification: 'Exact Constant-Volume Ratio',
    primaryHeadline: `${fmt(newGrams, 3)} g (×${fmt(ratio, 3)} ratio)`,
    metrics: [
      ['Target Alloy Weight', `${fmt(newGrams, 3)} g (${fmt(newGrams / DWT_GRAMS, 2)} dwt)`],
      ['Density Ratio (ρ_new / ρ_old)', fmt(ratio, 4)],
      ['Weight Difference', `${newGrams >= originalGrams ? '+' : ''}${fmt(newGrams - originalGrams, 3)} g`],
      ['Model Volume', `${fmt(volCm3, 4)} cm³ (${fmt(volCm3 * 1000.0, 1)} mm³)`],
    ],
    formulaUsed: 'W_new = W_old × (ρ_new / ρ_old)',
    assumptions: ['Identical finished metal volume (excluding gemstones and hollow wall changes).'],
    limitations: ['Different casting shrinkage or wall thickness adjustments (e.g., thinner platinum prongs vs. gold) will alter final weight.'],
    sourceRef: 'PGI / World Gold Council Casting Conversion',
  });
}

export function calcScrapParcel(lots, spotPricePerOz, currency = 'USD') {
  const valid = (lots || []).filter(([w, f]) => w > 0 && f >= 0.1 && f <= 1000.0);
  if (!valid.length || !(spotPricePerOz >= 0)) return null;
  const gross = valid.reduce((a, [w]) => a + w, 0);
  const fineG = valid.reduce((a, [w, f]) => a + w * (f / 1000.0), 0);
  const priceG = spotPricePerOz / TROY_OZ_GRAMS;
  const meltVal = fineG * priceG;
  return makeRes({
    calcId: 'pm_scrap_parcel',
    title: 'Scrap & Parcel Calculator',
    classification: 'Exact Multi-Lot Melt Valuation',
    primaryHeadline: `${currency} ${fmt(meltVal, 2)} (${fmt(fineG, 3)} g fine)`,
    metrics: [
      ['Total Gross Scrap Weight', `${fmt(gross, 3)} g`],
      ['Total Fine Metal Content', `${fmt(fineG, 3)} g (${fmt(fineG / TROY_OZ_GRAMS, 4)} ozt)`],
      ['Average Parcel Fineness', `${fmt(fineG / gross * 1000.0, 1)} ‰`],
      ['Total Intrinsic Melt Value', `${currency} ${fmt(meltVal, 2)}`],
    ],
    formulaUsed: 'TotalFine = Σ(W_i × F_i/1000); MeltValue = TotalFine × (Spot / 31.1034768)',
    assumptions: [`${valid.length} verified-metal lots at ${currency} ${fmt(spotPricePerOz, 2)}/ozt.`],
    limitations: ['Deduct all gemstones, watch movements, steel springs inside clasps, and solder joints before weighing.'],
    sourceRef: 'CIBJO / Refining Trade Settlement Practice',
  });
}

export function calcRefiningReturn(grossGrams, finenessPermille, spotPricePerOz, recoveryPct, assayFee, currency = 'USD') {
  if (!(grossGrams > 0) || !(finenessPermille >= 0.1 && finenessPermille <= 1000.0) || !(spotPricePerOz >= 0) || !(recoveryPct >= 1.0 && recoveryPct <= 100.0) || !(assayFee >= 0)) return null;
  const fineG = grossGrams * (finenessPermille / 1000.0);
  const paidFineG = fineG * (recoveryPct / 100.0);
  const grossVal = fineG * (spotPricePerOz / TROY_OZ_GRAMS);
  const netReturn = Math.max(0.0, paidFineG * (spotPricePerOz / TROY_OZ_GRAMS) - assayFee);
  const effectivePct = grossVal > 0 ? (netReturn / grossVal) * 100.0 : 0.0;
  return makeRes({
    calcId: 'pm_refining_return',
    title: 'Refining Return Calculator',
    classification: 'Commercial Settlement Formula',
    primaryHeadline: `${currency} ${fmt(netReturn, 2)} (${fmt(effectivePct, 1)}% effective)`,
    metrics: [
      ['Gross Intrinsic Melt Value', `${currency} ${fmt(grossVal, 2)}`],
      [`Payable Fine Metal (${fmt(recoveryPct, 1)}%)`, `${fmt(paidFineG, 3)} g`],
      ['Melt / Assay / Treatment Fee', `${currency} ${fmt(assayFee, 2)}`],
      ['Estimated Net Refining Payout', `${currency} ${fmt(netReturn, 2)}`],
    ],
    formulaUsed: 'NetReturn = (Fine_g × Recovery% × SpotPerGram) − Fees',
    assumptions: [`User-entered recovery (${fmt(recoveryPct, 1)}%) and fixed assay/melt fee (${currency} ${fmt(assayFee, 2)}).`],
    limitations: ['Actual refiner settlement depends on fire-assay melt loss, stone burnout, and refiner fee schedule.'],
    sourceRef: 'Commercial Precious Metal Refining Settlement',
  });
}

export function calcNetMetalWeight(grossGrams, totalGemCarats, otherNonMetalGrams = 0.0) {
  if (!(grossGrams > 0) || !(totalGemCarats >= 0) || !(otherNonMetalGrams >= 0)) return null;
  const gemGrams = totalGemCarats * CARAT_GRAMS;
  const netMetal = grossGrams - gemGrams - otherNonMetalGrams;
  if (netMetal < 0) return null;
  return makeRes({
    calcId: 'pm_net_weight',
    title: 'Net Metal Weight Calculator',
    classification: 'Exact Deduction (or Estimated if Gem Carats Estimated)',
    primaryHeadline: `${fmt(netMetal, 3)} g Net Metal`,
    metrics: [
      ['Gross Mounted Weight', `${fmt(grossGrams, 3)} g`],
      [`Gemstone Deduction (${fmt(totalGemCarats, 2)} ct)`, `−${fmt(gemGrams, 3)} g`],
      ['Non-Metal Deduction (springs, enamel, cement)', `−${fmt(otherNonMetalGrams, 3)} g`],
      ['Estimated Net Metal Weight', `${fmt(netMetal, 3)} g (${fmt(netMetal / DWT_GRAMS, 2)} dwt)`],
    ],
    formulaUsed: 'NetMetal_g = Gross_g − (TotalGemCarats × 0.2) − NonMetal_g',
    assumptions: ['1 metric carat = 0.200 g exact.'],
    limitations: ['If gemstone weights are estimated via dimensions, resulting net metal weight is an estimate only. Watch for hidden steel clasp springs or loaded bangles.'],
    sourceRef: 'Metric Carat Standard (1 ct = 200 mg)',
  });
}

export function calcPurchaseOffer(netGrams, finenessPermille, spotPricePerOz, marginPct, fixedDeduction = 0.0, currency = 'USD') {
  if (!(netGrams > 0) || !(finenessPermille >= 0.1 && finenessPermille <= 1000.0) || !(spotPricePerOz >= 0) || !(marginPct >= 0.0 && marginPct <= 95.0) || !(fixedDeduction >= 0)) return null;
  const fineG = netGrams * (finenessPermille / 1000.0);
  const meltVal = fineG * (spotPricePerOz / TROY_OZ_GRAMS);
  const offer = Math.max(0.0, meltVal * (1.0 - marginPct / 100.0) - fixedDeduction);
  const perGramOffer = offer / netGrams;
  return makeRes({
    calcId: 'pm_purchase_offer',
    title: 'Purchase Offer Calculator',
    classification: 'Commercial Buying Formula',
    primaryHeadline: `${currency} ${fmt(offer, 2)} (${fmt(100.0 - marginPct, 1)}% of melt)`,
    metrics: [
      ['Intrinsic Melt Value', `${currency} ${fmt(meltVal, 2)}`],
      [`Buyer Margin / Spread (${fmt(marginPct, 1)}%)`, `−${currency} ${fmt(meltVal * marginPct / 100.0, 2)}`],
      ['Fixed Handling / Testing Deduction', `−${currency} ${fmt(fixedDeduction, 2)}`],
      ['Offer Price per Gross Gram', `${currency} ${fmt(perGramOffer, 2)} / g`],
    ],
    formulaUsed: 'Offer = MeltValue × (1 − Margin%) − FixedDeduction',
    assumptions: [`User-entered buying margin (${fmt(marginPct, 1)}%) and spot price.`],
    limitations: ['Applies to bullion/scrap buying; antique, signed, or estate jewelry may carry value far above metal melt.'],
    sourceRef: 'Retail / Estate Precious Metal Purchasing Practice',
  });
}

export function calcSolderComposition(karat, grade, batchGrams) {
  if (!(karat >= 8.0 && karat <= 22.0) || !(batchGrams > 0)) return null;
  const auPct = (karat / 24.0) * 100.0;
  const remPct = 100.0 - auPct;
  const presets = {
    Hard: [0.18, 0.42, '760–815 °C (approx.)'],
    Medium: [0.28, 0.37, '715–765 °C (approx.)'],
    Easy: [0.38, 0.32, '670–725 °C (approx.)'],
    'Extra-Easy': [0.45, 0.28, '630–680 °C (approx.)'],
  };
  const [znShare, agShare, flowRange] = presets[grade] || presets['Extra-Easy'];
  const cuShare = Math.max(0.0, 1.0 - znShare - agShare);
  const auG = batchGrams * auPct / 100.0;
  const agG = batchGrams * (remPct * agShare) / 100.0;
  const cuG = batchGrams * (remPct * cuShare) / 100.0;
  const znG = batchGrams * (remPct * znShare) / 100.0;
  return makeRes({
    calcId: 'pm_solder_comp',
    title: 'Solder Composition Calculator',
    classification: 'Cadmium-Free Metallurgical Estimate',
    primaryHeadline: `${fmt(karat, 0)}K ${grade} Solder (${fmt(batchGrams, 2)} g · ${flowRange})`,
    metrics: [
      [`Fine Gold (${fmt(auPct, 1)}%)`, `${fmt(auG, 3)} g`],
      [`Fine Silver (${fmt(remPct * agShare, 1)}%)`, `${fmt(agG, 3)} g`],
      [`Copper (${fmt(remPct * cuShare, 1)}%)`, `${fmt(cuG, 3)} g`],
      [`Zinc / Indium Flow Depressant (${fmt(remPct * znShare, 1)}%)`, `${fmt(znG, 3)} g`],
      ['Indicative Flow Range', flowRange],
    ],
    formulaUsed: 'Plumb Karat Au% preserved; remaining (100−Au%) partitioned into Ag, Cu, and Zn/In flow depressant',
    assumptions: ['Cadmium-free plumb karat gold solder formulation for yellow gold.'],
    limitations: ['Actual solidus/liquidus depends heavily on exact ternary/quaternary phase diagram and manufacturer deoxidizers. Never use cadmium-bearing solders due to toxic fumes.'],
    sourceRef: 'Grimwade — Basic Metallurgy · World Gold Council Soldering Handbook',
    diagramType: 'AlloyBar',
    diagramParamA: auPct,
    diagramParamB: remPct,
    diagramLabel: `${fmt(karat, 0)}K ${grade} Plumb Solder`,
  });
}

// ═══════════════════════════════════════════════════════════════════════════
// PART 2: BRACELET & BANGLE CALCULATORS (#16 – #22)
// ═══════════════════════════════════════════════════════════════════════════

export function calcBraceletSize(wristMm, fitStyle) {
  if (!(wristMm >= 90.0 && wristMm <= 300.0)) return null;
  const allowanceMm = fitStyle === 'Snug' ? 12.7 : fitStyle === 'Loose' ? 25.4 : 19.05;
  const finishedMm = wristMm + allowanceMm;
  const sizeBand = finishedMm < 165 ? 'XS / Petite' : finishedMm < 178 ? 'S (6.5–7.0 in)' : finishedMm < 191 ? 'M (7.0–7.5 in)' : finishedMm < 205 ? 'L (7.5–8.0 in)' : 'XL (8.0+ in)';
  return makeRes({
    calcId: 'br_size_conv',
    title: 'Bracelet Size Converter',
    classification: 'Exact Conversion + Fit Allowance',
    primaryHeadline: `${fmt(finishedMm / 10.0, 1)} cm (${fmt(finishedMm / MM_PER_INCH, 2)} in) · ${sizeBand}`,
    metrics: [
      ['Wrist Circumference', `${fmt(wristMm / 10.0, 1)} cm (${fmt(wristMm / MM_PER_INCH, 2)} in)`],
      [`Fit Allowance (${fitStyle})`, `+${fmt(allowanceMm, 1)} mm (+${fmt(allowanceMm / MM_PER_INCH, 2)} in)`],
      ['Recommended Finished Length', `${fmt(finishedMm, 1)} mm (${fmt(finishedMm / MM_PER_INCH, 2)} in)`],
    ],
    formulaUsed: 'FinishedLength = WristCircumference + FitAllowance',
    assumptions: ['Standard allowances: Snug +0.5 in (12.7 mm), Comfort +0.75 in (19.1 mm), Loose +1.0 in (25.4 mm).'],
    limitations: ['Thick-walled cuffs, wide link bracelets, or large-diameter bead strands require extra inner-circumference clearance.'],
    sourceRef: 'Standard Jewelry Sizing Conventions',
  });
}

export function calcBangleSize(innerMajorMm, innerMinorMm, isOval) {
  if (!(innerMajorMm >= 35.0 && innerMajorMm <= 110.0)) return null;
  const minor = isOval ? innerMinorMm : innerMajorMm;
  if (!(minor >= 30.0 && minor <= innerMajorMm)) return null;
  const a = innerMajorMm / 2.0;
  const b = minor / 2.0;
  const innerCirc = !isOval ? Math.PI * innerMajorMm : Math.PI * (3.0 * (a + b) - Math.sqrt((3.0 * a + b) * (a + 3.0 * b)));
  const equivDiam = innerCirc / Math.PI;
  const indianSize = equivDiam < 55.5 ? '2-2 (XS)' : equivDiam < 58.7 ? '2-4 (S)' : equivDiam < 61.9 ? '2-6 (M)' : equivDiam < 65.1 ? '2-8 (L)' : '2-10+ (XL)';
  return makeRes({
    calcId: 'br_bangle_size',
    title: 'Bangle Size Calculator',
    classification: 'Exact Geometric / Ramanujan Ellipse',
    primaryHeadline: `Inner Circ. ${fmt(innerCirc, 1)} mm (${fmt(innerCirc / MM_PER_INCH, 2)} in) · ${indianSize}`,
    metrics: [
      ['Shape', isOval ? `Oval (${fmt(innerMajorMm, 1)} × ${fmt(minor, 1)} mm ID)` : `Round (${fmt(innerMajorMm, 1)} mm ID)`],
      ['Inner Circumference', `${fmt(innerCirc, 1)} mm (${fmt(innerCirc / 10.0, 2)} cm)`],
      ['Equivalent Round Diameter', `${fmt(equivDiam, 2)} mm (${fmt(equivDiam / MM_PER_INCH, 2)} in)`],
      ['Reference Bangle Size Band', indianSize],
    ],
    formulaUsed: isOval ? 'P ≈ π[3(a+b) − √((3a+b)(a+3b))]' : 'C = π × InnerDiameter',
    assumptions: ['Slip-on solid bangles must clear the widest folded-hand knuckle circumference; hinged oval bangles fit wrist directly.'],
    limitations: ['Regional bangle size codes vary slightly by workshop.'],
    sourceRef: 'Standard Bangle Sizing · Ramanujan Ellipse Geometry',
    diagramType: 'BangleProfile',
    diagramParamA: innerMajorMm,
    diagramParamB: minor,
    diagramParamC: 0,
    diagramLabel: isOval ? `Oval ${fmt(innerMajorMm, 0)}×${fmt(minor, 0)} mm` : `Round ${fmt(innerMajorMm, 0)} mm`,
  });
}

export function calcBangleWeight(innerMajorMm, innerMinorMm, widthMm, thicknessMm, wallThicknessMm, profile, density) {
  if (!(innerMajorMm >= 35.0 && innerMajorMm <= 110.0) || !(innerMinorMm >= 30.0 && innerMinorMm <= innerMajorMm) || !(widthMm > 0) || !(thicknessMm > 0) || !(density > 0)) return null;
  const isHollow = wallThicknessMm > 0 && wallThicknessMm * 2.0 < Math.min(widthMm, thicknessMm);
  const kArea = profile === 'Flat' ? 1.0 : (profile === 'D-Shape / Half-Round' || profile === 'Round Tube/Wire') ? Math.PI / 4.0 : 0.85;
  const outerArea = kArea * widthMm * thicknessMm;
  const innerHoleArea = isHollow ? kArea * (widthMm - 2.0 * wallThicknessMm) * (thicknessMm - 2.0 * wallThicknessMm) : 0.0;
  const netArea = Math.max(0.0, outerArea - innerHoleArea);
  const aMid = (innerMajorMm + thicknessMm) / 2.0;
  const bMid = (innerMinorMm + thicknessMm) / 2.0;
  const meanCirc = Math.PI * (3.0 * (aMid + bMid) - Math.sqrt((3.0 * aMid + bMid) * (aMid + 3.0 * bMid)));
  const volMm3 = netArea * meanCirc;
  const grams = (volMm3 / 1000.0) * density;
  return makeRes({
    calcId: 'br_bangle_weight',
    title: 'Bangle Metal Weight Estimator',
    classification: 'Geometric Volume Estimate (Pappus)',
    primaryHeadline: `${fmt(grams, 2)} g (${isHollow ? `Hollow ${fmt(wallThicknessMm, 2)} mm wall` : 'Solid'})`,
    metrics: [
      ['Estimated Metal Weight', `${fmt(grams, 2)} g (${fmt(grams / DWT_GRAMS, 2)} dwt)`],
      ['Cross-Section Net Area', `${fmt(netArea, 2)} mm² (${profile})`],
      ['Mean Path Circumference', `${fmt(meanCirc, 1)} mm`],
      ['Metal Volume', `${fmt(volMm3 / 1000.0, 3)} cm³`],
    ],
    formulaUsed: 'W = (A_outer − A_inner) × MeanPerimeter × ρ / 1000',
    assumptions: [`Uniform ${profile} cross-section (${fmt(widthMm, 1)} × ${fmt(thicknessMm, 1)} mm) at ρ = ${fmt(density, 2)} g/cm³.`],
    limitations: ['Excludes hinges, safety clasps, stone cutouts, and decorative engraving; hollow weights vary significantly with wall thickness tolerance.'],
    sourceRef: 'Pappus Centroid Volume Theorem',
    diagramType: 'BangleProfile',
    diagramParamA: widthMm,
    diagramParamB: thicknessMm,
    diagramParamC: isHollow ? wallThicknessMm : 0.0,
    diagramLabel: `${profile} · ${isHollow ? 'Hollow' : 'Solid'}`,
  });
}

export function calcTennisBracelet(lengthMm, claspMm, stoneDiamMm, settingGapMm, caratPerStone) {
  if (!(lengthMm > claspMm) || !(stoneDiamMm > 0.5) || !(settingGapMm >= 0) || !(caratPerStone > 0)) return null;
  const usable = lengthMm - claspMm;
  const pitch = stoneDiamMm + settingGapMm;
  const count = Math.max(1, Math.floor(usable / pitch));
  const tcw = count * caratPerStone;
  const actualLength = count * pitch + claspMm;
  return makeRes({
    calcId: 'br_tennis',
    title: 'Tennis Bracelet Calculator',
    classification: 'Geometric Layout Estimate',
    primaryHeadline: `${count} stones · ${fmt(tcw, 2)} ct TCW`,
    metrics: [
      ['Estimated Stone Count', `${count} stones`],
      ['Estimated Total Carat Weight', `${fmt(tcw, 2)} ct`],
      ['Link Pitch (Stone + Metal Gap)', `${fmt(pitch, 2)} mm`],
      ['Actual Fitted Length', `${fmt(actualLength, 1)} mm (${fmt(actualLength / MM_PER_INCH, 2)} in)`],
    ],
    formulaUsed: 'Count = floor((Length − Clasp) / (StoneDiam + Gap)); TCW = Count × CaratPerStone',
    assumptions: [`Uniform stones (${fmt(stoneDiamMm, 2)} mm, ${fmt(caratPerStone, 3)} ct each) with ${fmt(settingGapMm, 2)} mm metal articulation gap.`],
    limitations: ['4-prong basket, bezel, and S-link hinges have different link pitches; always confirm against CAD/bench sample.'],
    sourceRef: 'Geometric Pitch Layout · Melee & Parcel Standard',
    diagramType: 'ChainLayout',
    diagramParamA: count,
    diagramParamB: stoneDiamMm,
    diagramParamC: settingGapMm,
    diagramLabel: `${count} links @ ${fmt(pitch, 1)} mm pitch`,
  });
}

export function calcLinkBracelet(lengthMm, claspMm, linkPitchMm, weightPerLinkG, claspWeightG) {
  if (!(lengthMm > claspMm) || !(linkPitchMm > 0.5) || !(weightPerLinkG > 0) || !(claspWeightG >= 0)) return null;
  const count = Math.max(1, Math.floor((lengthMm - claspMm) / linkPitchMm));
  const totalG = count * weightPerLinkG + claspWeightG;
  const finishedMm = count * linkPitchMm + claspMm;
  return makeRes({
    calcId: 'br_link',
    title: 'Link Bracelet Calculator',
    classification: 'Exact Pitch & Unit-Weight Model',
    primaryHeadline: `${count} links · ${fmt(totalG, 2)} g total`,
    metrics: [
      ['Link Count', `${count} links`],
      ['Links Metal Weight', `${fmt(count * weightPerLinkG, 2)} g`],
      ['Total Bracelet Weight (incl. clasp)', `${fmt(totalG, 2)} g`],
      ['Finished Length', `${fmt(finishedMm, 1)} mm (${fmt(finishedMm / MM_PER_INCH, 2)} in)`],
    ],
    formulaUsed: 'Count = floor((L − Clasp) / Pitch); Weight = Count × W_link + W_clasp',
    assumptions: [`Requires measured/CAD single-link pitch (${fmt(linkPitchMm, 2)} mm) and weight (${fmt(weightPerLinkG, 3)} g).`],
    limitations: ['Articulation overlap reduces effective pitch below outer link length — measure effective center-to-center pitch.'],
    sourceRef: 'Mechanical Link Pitch Geometry',
    diagramType: 'ChainLayout',
    diagramParamA: count,
    diagramParamB: linkPitchMm,
    diagramLabel: `${count} links · ${fmt(totalG, 1)} g`,
  });
}

export function calcBraceletResize(currentLenMm, targetLenMm, linkPitchMm, weightPerLinkG) {
  if (!(currentLenMm > 0) || !(targetLenMm > 0) || !(linkPitchMm > 0.5) || !(weightPerLinkG >= 0)) return null;
  const deltaMm = targetLenMm - currentLenMm;
  const deltaLinks = Math.round(deltaMm / linkPitchMm);
  const achievedLen = currentLenMm + deltaLinks * linkPitchMm;
  const deltaWeight = deltaLinks * weightPerLinkG;
  return makeRes({
    calcId: 'br_resize',
    title: 'Bracelet Resizing Calculator',
    classification: 'Exact Pitch Adjustment',
    primaryHeadline: `${deltaLinks >= 0 ? `Add +${deltaLinks}` : `Remove ${Math.abs(deltaLinks)}`} links (${deltaWeight >= 0 ? '+' : ''}${fmt(deltaWeight, 2)} g)`,
    metrics: [
      ['Requested Length Change', `${deltaMm >= 0 ? '+' : ''}${fmt(deltaMm, 1)} mm`],
      ['Whole Links to Add / Remove', `${deltaLinks >= 0 ? '+' : ''}${deltaLinks} links`],
      ['Achieved New Length', `${fmt(achievedLen, 1)} mm (${fmt(achievedLen / MM_PER_INCH, 2)} in)`],
      ['Estimated Metal Weight Delta', `${deltaWeight >= 0 ? '+' : ''}${fmt(deltaWeight, 2)} g`],
    ],
    formulaUsed: 'ΔLinks = round((L_target − L_current) / Pitch); ΔWeight = ΔLinks × W_link',
    assumptions: [`Discrete link pitch = ${fmt(linkPitchMm, 2)} mm.`],
    limitations: ['Non-modular or tapered designs cannot be adjusted symmetrically by arbitrary link counts.'],
    sourceRef: 'Bench Jewelry Repair & Resizing',
  });
}

export function calcBeadedBracelet(targetLengthMm, beadDiamMm, spacingMm, claspMm, sg) {
  const strand = calculateStrand({
    mode: 'LengthToCount', isGraduated: false,
    centerDiameterMm: beadDiamMm, endDiameterMm: beadDiamMm,
    targetLengthMm, claspLengthMm: claspMm, knotAllowanceMm: spacingMm,
    strandCount: 1, sg,
  });
  if (!strand) return null;
  return makeRes({
    calcId: 'br_beaded',
    title: 'Beaded Bracelet Calculator',
    classification: 'Reuses PearlEngine Strand Geometry',
    primaryHeadline: `${strand.totalPearlCount} beads · ${fmt(strand.estimatedTotalWeight.grams, 2)} g (${fmt(strand.estimatedTotalWeight.carats, 1)} ct)`,
    metrics: [
      ['Bead Count', `${strand.totalPearlCount} beads (${fmt(beadDiamMm, 1)} mm)`],
      ['Finished Length', `${fmt(strand.finishedLengthMm, 1)} mm (${fmt(strand.finishedLengthInches, 2)} in)`],
      ['Knot / Spacer Total', `${fmt(strand.totalKnotLengthMm, 1)} mm`],
      [`Estimated Bead Weight (SG ${fmt(sg, 2)})`, `${fmt(strand.estimatedTotalWeight.grams, 2)} g (${fmt(strand.estimatedTotalWeight.carats, 1)} ct)`],
    ],
    formulaUsed: 'Delegated to PearlEngine.calculateStrand (exact spherical volume & spacing)',
    assumptions: [`Spherical beads at SG ${fmt(sg, 2)}; drill-hole weight reduction (~1–4%) neglected.`],
    limitations: ['Large-diameter beads (≥10 mm) require extra outer-path length compared to wrist circumference.'],
    sourceRef: 'MineralAtlas PearlEngine · Shared Strand Engine',
    diagramType: 'ChainLayout',
    diagramParamA: strand.totalPearlCount,
    diagramParamB: beadDiamMm,
    diagramParamC: spacingMm,
    diagramLabel: `${strand.totalPearlCount} beads · ${fmt(beadDiamMm, 1)} mm`,
  });
}

// ═══════════════════════════════════════════════════════════════════════════
// PART 3: NECKLACE & CHAIN CALCULATORS (#23 – #30)
// ═══════════════════════════════════════════════════════════════════════════

export function calcNecklaceLength(value, unit) {
  if (!(value > 0)) return null;
  const mm = unit === 'in' ? value * MM_PER_INCH : unit === 'cm' ? value * 10.0 : unit === 'mm' ? value : null;
  if (mm === null) return null;
  const inches = mm / MM_PER_INCH;
  const style = classifyStrandLength(inches);
  return makeRes({
    calcId: 'nk_length_ref',
    title: 'Necklace Length Reference & Converter',
    classification: 'Exact Unit Conversion + Trade Standards',
    primaryHeadline: `${fmt(inches, 1)} in · ${fmt(mm / 10.0, 1)} cm (${style})`,
    metrics: [
      ['Standard Classification', style],
      ['Inches', `${fmt(inches, 2)} in`],
      ['Centimeters', `${fmt(mm / 10.0, 2)} cm`],
      ['Millimeters', `${fmt(mm, 1)} mm`],
      ['Reference Scale', 'Collar 12–13" · Choker 14–16" · Princess 17–19" · Matinee 20–24" · Opera 30–36" · Rope >36"'],
    ],
    formulaUsed: '1 in = 25.4 mm = 2.54 cm (classifications synced with PearlEngine)',
    assumptions: ['Standard adult necklace drape categories.'],
    limitations: ['Visual drop on the neck varies with individual neck circumference and pendant weight.'],
    sourceRef: 'GIA / CIBJO Necklace Length Standards',
  });
}

export function calcChainWeight(lengthCm, refWeightPerCmG, refDensity, targetDensity, hollowFillRatio = 1.0) {
  if (!(lengthCm > 0) || !(refWeightPerCmG > 0) || !(refDensity > 0) || !(targetDensity > 0) || !(hollowFillRatio >= 0.1 && hollowFillRatio <= 1.0)) return null;
  const adjustedPerCm = refWeightPerCmG * (targetDensity / refDensity) * hollowFillRatio;
  const totalG = lengthCm * adjustedPerCm;
  return makeRes({
    calcId: 'nk_chain_weight',
    title: 'Chain Weight Estimator',
    classification: 'Proportional Empirical Estimate',
    primaryHeadline: `${fmt(totalG, 2)} g (${fmt(adjustedPerCm, 3)} g/cm)`,
    metrics: [
      ['Estimated Chain Weight', `${fmt(totalG, 2)} g (${fmt(totalG / DWT_GRAMS, 2)} dwt)`],
      ['Adjusted Linear Density', `${fmt(adjustedPerCm, 3)} g/cm`],
      ['Construction Factor', hollowFillRatio < 0.99 ? `Hollow (${fmt(hollowFillRatio * 100.0, 0)}% of solid)` : 'Solid (100%)'],
      ['Chain Length', `${fmt(lengthCm, 1)} cm (${fmt(lengthCm / 2.54, 1)} in)`],
    ],
    formulaUsed: 'W = Length_cm × RefGramsPerCm × (ρ_target / ρ_ref) × HollowFactor',
    assumptions: ['Requires known/measured reference weight-per-cm for the specific chain weave (Cable, Curb, Cuban, Rope, Byzantine, etc.).'],
    limitations: ['Because chain weave packing varies wildly across manufacturers, MineralAtlas never fabricates universal weight-per-mm tables; always weigh a known sample length when quoting.'],
    sourceRef: 'Empirical Chain Scaling · Zero Fabricated Weave Factors',
  });
}

export function calcChainLengthWeight(knownLengthCm, knownWeightG, targetInput, solveForWeight) {
  if (!(knownLengthCm > 0) || !(knownWeightG > 0) || !(targetInput > 0)) return null;
  const gPerCm = knownWeightG / knownLengthCm;
  const resultVal = solveForWeight ? targetInput * gPerCm : targetInput / gPerCm;
  return makeRes({
    calcId: 'nk_chain_len_wt',
    title: 'Chain Length & Weight Calculator',
    classification: 'Exact Linear Proportion (Forward / Reverse)',
    primaryHeadline: solveForWeight ? `${fmt(resultVal, 2)} g @ ${fmt(targetInput, 1)} cm` : `${fmt(resultVal, 1)} cm (${fmt(resultVal / 2.54, 1)} in) @ ${fmt(targetInput, 2)} g`,
    metrics: [
      ['Unit Linear Weight', `${fmt(gPerCm, 4)} g/cm (${fmt(gPerCm * 2.54, 3)} g/in)`],
      [solveForWeight ? 'Target Weight' : 'Solved Length', solveForWeight ? `${fmt(resultVal, 2)} g` : `${fmt(resultVal, 1)} cm (${fmt(resultVal / 2.54, 2)} in)`],
    ],
    formulaUsed: solveForWeight ? 'W_target = (W_known / L_known) × L_target' : 'L_target = W_target / (W_known / L_known)',
    assumptions: ['Uniform chain gauge and clasp weight negligible or excluded from known sample.'],
    limitations: ['For heavy clasps on short chains, subtract clasp weight before scaling.'],
    sourceRef: 'Exact Proportional Scaling',
  });
}

export function calcDiamondRiviere(lengthMm, claspMm, centerDiamMm, endDiamMm, linkGapMm, graduated) {
  if (!(lengthMm > claspMm) || !(centerDiamMm > 1.0) || !(endDiamMm > 0.8) || endDiamMm > centerDiamMm || !(linkGapMm >= 0)) return null;
  const usable = lengthMm - claspMm;
  const avgDiam = graduated ? (centerDiamMm + endDiamMm) / 2.0 : centerDiamMm;
  const count = Math.max(3, Math.floor(usable / (avgDiam + linkGapMm)));
  const series = buildGraduatedDiameterSeries(count, centerDiamMm, graduated ? endDiamMm : centerDiamMm, graduated);
  const tcw = series.reduce((a, d) => a + d * d * d * 0.00372, 0);
  const totalSpan = series.reduce((a, d) => a + d, 0) + count * linkGapMm + claspMm;
  return makeRes({
    calcId: 'nk_diamond_riviere',
    title: 'Diamond Necklace / Rivière Calculator',
    classification: 'Geometric Layout & Carat Estimate',
    primaryHeadline: `${count} diamonds · ~${fmt(tcw, 2)} ct TCW`,
    metrics: [
      ['Layout', graduated ? `Graduated (${fmt(endDiamMm, 1)} → ${fmt(centerDiamMm, 1)} → ${fmt(endDiamMm, 1)} mm)` : `Uniform (${fmt(centerDiamMm, 1)} mm)`],
      ['Estimated Diamond Count', `${count} stones`],
      ['Estimated Total Carat Weight', `~${fmt(tcw, 2)} ct`],
      ['Center Stone Est. Carat', `~${fmt(Math.pow(centerDiamMm, 3) * 0.00372, 2)} ct`],
      ['Finished Length', `${fmt(totalSpan, 1)} mm (${fmt(totalSpan / MM_PER_INCH, 2)} in)`],
    ],
    formulaUsed: 'Graduated series via PearlEngine; Round diamond ct ≈ 0.0061 × d² × (0.61·d)',
    assumptions: [`Round brilliant ideal-depth (~61%) diamonds; ${fmt(linkGapMm, 2)} mm link pitch clearance.`],
    limitations: ['Carat totals are geometric estimates; actual parcel weights vary by cut depth and girdle thickness.'],
    sourceRef: 'GIA Round Brilliant Weight Formula · PearlEngine Graduated Series',
    diagramType: 'ChainLayout',
    diagramParamA: count,
    diagramParamB: centerDiamMm,
    diagramParamC: graduated ? endDiamMm : centerDiamMm,
    diagramLabel: `${count} stones · ~${fmt(tcw, 1)} ct`,
  });
}

export function calcGraduatedLayout(count, centerMm, endMm, gapMm, sg) {
  if (!Number.isInteger(count) || count < 3 || count > 300 || !(centerMm > 0.5) || !(endMm > 0.5) || endMm > centerMm || !(gapMm >= 0) || !(sg > 0.5)) return null;
  const series = buildGraduatedDiameterSeries(count, centerMm, endMm, true);
  const totalSpanMm = series.reduce((a, d) => a + d, 0) + Math.max(0, count - 1) * gapMm;
  const estCarats = series.reduce((a, d) => a + d * d * d * 0.62 * sg * 0.0018, 0);
  return makeRes({
    calcId: 'nk_graduated_layout',
    title: 'Graduated Gemstone Layout Calculator',
    classification: 'Reuses PearlEngine Graduated Series',
    primaryHeadline: `${count} stones · Span ${fmt(totalSpanMm, 1)} mm · ~${fmt(estCarats, 2)} ct`,
    metrics: [
      ['Stone Count', `${count} (symmetric graduation)`],
      ['Size Progression', `${fmt(endMm, 2)} mm ends → ${fmt(centerMm, 2)} mm center`],
      ['Total Linear Span (incl. gaps)', `${fmt(totalSpanMm, 1)} mm (${fmt(totalSpanMm / MM_PER_INCH, 2)} in)`],
      [`Estimated Faceted Round TCW (SG ${fmt(sg, 2)})`, `~${fmt(estCarats, 2)} ct`],
    ],
    formulaUsed: 'd_i = d_end + (d_center − d_end)×(1 − |i − mid|/mid); Weight via WeightEstimator round geometry',
    assumptions: [`Symmetric linear graduation across ${count} round gemstones at SG ${fmt(sg, 2)}.`],
    limitations: ['Fancy shapes (ovals, pears, cushions) require individual calibrated weights.'],
    sourceRef: 'MineralAtlas PearlEngine + WeightEstimator',
    diagramType: 'ChainLayout',
    diagramParamA: count,
    diagramParamB: centerMm,
    diagramParamC: endMm,
    diagramLabel: `Graduated ${fmt(endMm, 1)}–${fmt(centerMm, 1)} mm`,
  });
}

export function calcBeadStrand(targetLengthMm, beadDiamMm, endDiamMm, graduated, knotMm, claspMm, sg) {
  const r = calculateStrand({
    mode: 'LengthToCount', isGraduated: graduated,
    centerDiameterMm: beadDiamMm, endDiameterMm: graduated ? endDiamMm : beadDiamMm,
    targetLengthMm, claspLengthMm: claspMm, knotAllowanceMm: knotMm, strandCount: 1, sg,
  });
  if (!r) return null;
  return makeRes({
    calcId: 'nk_bead_strand',
    title: 'Bead Strand Calculator',
    classification: 'Shared PearlEngine Strand Engine',
    primaryHeadline: `${r.totalPearlCount} beads · ${fmt(r.finishedLengthInches, 1)} in (${r.styleClassification})`,
    metrics: [
      ['Bead Count', `${r.totalPearlCount} beads`],
      ['Finished Length', `${fmt(r.finishedLengthCm, 1)} cm (${fmt(r.finishedLengthInches, 2)} in)`],
      ['Knot / Spacer Allowance', `${fmt(r.totalKnotLengthMm, 1)} mm total`],
      [`Estimated Weight (SG ${fmt(sg, 2)})`, `${fmt(r.estimatedTotalWeight.grams, 2)} g (${fmt(r.estimatedTotalWeight.carats, 1)} ct)`],
    ],
    formulaUsed: 'Delegated directly to PearlEngine.calculateStrand',
    assumptions: r.notes,
    limitations: ['Assumes spherical beads; oval/rondelle beads require axial drill-length entry.'],
    sourceRef: 'MineralAtlas PearlEngine · CIBJO',
    diagramType: 'ChainLayout',
    diagramParamA: r.totalPearlCount,
    diagramParamB: r.centerDiameterMm,
    diagramParamC: r.endDiameterMm,
    diagramLabel: `${r.totalPearlCount} beads · ${r.styleClassification}`,
  });
}

export function calcMultiStrand(innerLengthMm, strandCount, stepMm, beadDiamMm, knotMm, claspMm, sg) {
  const r = calculateStrand({
    mode: 'LengthToCount', isGraduated: false,
    centerDiameterMm: beadDiamMm, targetLengthMm: innerLengthMm,
    claspLengthMm: claspMm, knotAllowanceMm: knotMm, strandCount, sg, multiStrandStepMm: stepMm,
  });
  if (!r) return null;
  const outerLengthMm = r.finishedLengthMm + (strandCount - 1) * stepMm;
  return makeRes({
    calcId: 'nk_multi_strand',
    title: 'Multi-Strand Necklace Calculator',
    classification: 'Shared PearlEngine Multi-Strand Engine',
    primaryHeadline: `${strandCount} strands · ${r.totalPearlCount} total beads · ${fmt(r.estimatedTotalWeight.grams, 1)} g`,
    metrics: [
      ['Inner Strand Length', `${fmt(r.finishedLengthCm, 1)} cm (${fmt(r.finishedLengthInches, 1)} in · ${r.pearlCountPerStrand} beads)`],
      ['Outer Strand Length', `${fmt(outerLengthMm / 10.0, 1)} cm (${fmt(outerLengthMm / MM_PER_INCH, 1)} in)`],
      [`Total Beads Across ${strandCount} Strands`, `${r.totalPearlCount} beads`],
      ['Estimated Total Bead Weight', `${fmt(r.estimatedTotalWeight.grams, 2)} g (${fmt(r.estimatedTotalWeight.carats, 1)} ct)`],
    ],
    formulaUsed: `Delegated directly to PearlEngine.calculateStrand (nested outer drape +${fmt(stepMm, 1)} mm/strand)`,
    assumptions: r.notes,
    limitations: ['Torsade/twisted multi-strand necklaces require additional ~10–15% length for twist take-up.'],
    sourceRef: 'MineralAtlas PearlEngine',
    diagramType: 'ChainLayout',
    diagramParamA: r.totalPearlCount,
    diagramParamB: beadDiamMm,
    diagramLabel: `${strandCount} strands · ${r.totalPearlCount} beads`,
  });
}

export function calcNecklaceResize(currentLenMm, targetLenMm, currentWeightG, unitPitchMm) {
  if (!(currentLenMm > 0) || !(targetLenMm > 0) || !(currentWeightG >= 0) || !(unitPitchMm > 0.2)) return null;
  const deltaMm = targetLenMm - currentLenMm;
  const units = Math.round(deltaMm / unitPitchMm);
  const deltaWeight = currentWeightG > 0 ? currentWeightG * (deltaMm / currentLenMm) : 0.0;
  return makeRes({
    calcId: 'nk_resize',
    title: 'Necklace Resizing Calculator',
    classification: 'Proportional & Pitch Estimate',
    primaryHeadline: `${deltaMm >= 0 ? 'Lengthen +' : 'Shorten −'}${fmt(Math.abs(deltaMm), 1)} mm (${units >= 0 ? `+${units}` : units} links/beads)`,
    metrics: [
      ['Length Delta', `${deltaMm >= 0 ? '+' : ''}${fmt(deltaMm, 1)} mm (${deltaMm >= 0 ? '+' : ''}${fmt(deltaMm / MM_PER_INCH, 2)} in)`],
      ['Estimated Link / Bead Delta', `${units >= 0 ? '+' : ''}${units} units @ ${fmt(unitPitchMm, 1)} mm pitch`],
      ['Estimated Weight Change', `${deltaWeight >= 0 ? '+' : ''}${fmt(deltaWeight, 2)} g`],
      ['New Style Category', classifyStrandLength(targetLenMm / MM_PER_INCH)],
    ],
    formulaUsed: 'ΔUnits = round((L_target − L_current) / Pitch); ΔWeight ≈ W_current × (ΔL / L_current)',
    assumptions: ['Uniform chain/strand construction along adjusted section.'],
    limitations: ['Graduated necklaces must be lengthened/shortened symmetrically near the clasp ends.'],
    sourceRef: 'Bench Jewelry Resizing Practice',
  });
}

// ═══════════════════════════════════════════════════════════════════════════
// PART 4: EARRING CALCULATORS (#31 – #35)
// ═══════════════════════════════════════════════════════════════════════════

export function calcDiamondStud(inputCarats, inputIsPairTcw) {
  if (!(inputCarats > 0)) return null;
  const singleCt = inputIsPairTcw ? inputCarats / 2.0 : inputCarats;
  const pairTcw = singleCt * 2.0;
  const estDiamMm = Math.cbrt(singleCt / 0.00372);
  return makeRes({
    calcId: 'er_diamond_stud',
    title: 'Diamond Stud Calculator',
    classification: 'Exact TCW + Ideal-Cut Diameter Estimate',
    primaryHeadline: `${fmt(pairTcw, 2)} ct Pair (${fmt(singleCt, 2)} ct each · ~${fmt(estDiamMm, 2)} mm)`,
    metrics: [
      ['Pair Total Carat Weight (TCW)', `${fmt(pairTcw, 2)} ct`],
      ['Single Stud Carat Weight', `${fmt(singleCt, 3)} ct`],
      ['Approx. Round Brilliant Diameter', `~${fmt(estDiamMm, 2)} mm each`],
      ['Approx. 4-Prong Setting Outer Width', `~${fmt(estDiamMm + 0.8, 1)} mm`],
    ],
    formulaUsed: 'PairTCW = 2 × SingleCt; d ≈ (SingleCt / 0.00372)^(1/3) mm',
    assumptions: ['Round brilliant cut at ~61% total depth.'],
    limitations: ['Deep-cut diamonds face up smaller and shallow cuts face up larger than the nominal diameter.'],
    sourceRef: 'GIA Round Brilliant Geometry',
  });
}

export function calcHoopWeight(outerDiamMm, tubeDiamMm, wallMm, arcDegrees, density) {
  if (!(outerDiamMm >= 6.0 && outerDiamMm <= 120.0) || !(tubeDiamMm > 0.5) || tubeDiamMm * 2.0 >= outerDiamMm || !(arcDegrees >= 90.0 && arcDegrees <= 360.0) || !(density > 0)) return null;
  const isHollow = wallMm > 0 && wallMm * 2.0 < tubeDiamMm;
  const rMajor = (outerDiamMm - tubeDiamMm) / 2.0;
  const rOut = tubeDiamMm / 2.0;
  const rIn = isHollow ? rOut - wallMm : 0.0;
  const arcFrac = arcDegrees / 360.0;
  const volOneMm3 = arcFrac * 2.0 * Math.PI * Math.PI * rMajor * (rOut * rOut - rIn * rIn);
  const singleG = (volOneMm3 / 1000.0) * density;
  const pairG = singleG * 2.0;
  const comfortNote = singleG <= 4.0 ? 'Very comfortable everyday ear weight (≤4 g/ear).' : singleG <= 8.0 ? 'Moderate statement weight (4–8 g/ear).' : 'Heavy per-ear weight (>8 g/ear) — consider hollow tubing or ear-support backs.';
  return makeRes({
    calcId: 'er_hoop_weight',
    title: 'Hoop Earring Weight Calculator',
    classification: 'Geometric Torus Estimate',
    primaryHeadline: `${fmt(pairG, 2)} g Pair (${fmt(singleG, 2)} g each)`,
    metrics: [
      ['Pair Metal Weight', `${fmt(pairG, 2)} g`],
      ['Single Hoop Weight', `${fmt(singleG, 2)} g`],
      ['Inner Hoop Diameter', `${fmt(outerDiamMm - 2.0 * tubeDiamMm, 1)} mm`],
      ['Construction', isHollow ? `Hollow (${fmt(wallMm, 2)} mm wall)` : 'Solid Round Wire/Tube'],
      ['Wear Comfort Note', comfortNote],
    ],
    formulaUsed: 'V_one = (Arc°/360) × 2π²R(r_out² − r_in²); Pair = 2 × V_one × ρ / 1000',
    assumptions: [`Circular cross-section hoop over ${fmt(arcDegrees, 0)}° arc at ρ = ${fmt(density, 2)} g/cm³.`],
    limitations: ['Excludes post, click-top hinge, and internal solder.'],
    sourceRef: 'Torus / Pappus Geometric Volume',
    diagramType: 'BangleProfile',
    diagramParamA: tubeDiamMm,
    diagramParamB: tubeDiamMm,
    diagramParamC: isHollow ? wallMm : 0.0,
    diagramLabel: `Hoop Ø${fmt(outerDiamMm, 0)}mm · ${isHollow ? 'Hollow' : 'Solid'}`,
  });
}

export function calcInsideOutHoop(outerDiamMm, hoopThickMm, stoneDiamMm, gapMm, caratPerStone) {
  if (!(outerDiamMm >= 10.0 && outerDiamMm <= 100.0) || !(hoopThickMm > 1.0) || !(stoneDiamMm > 0.5) || !(gapMm >= 0) || !(caratPerStone > 0)) return null;
  const innerDiamMm = Math.max(4.0, outerDiamMm - 2.0 * hoopThickMm);
  const pitch = stoneDiamMm + gapMm;
  const outerFrontCount = Math.max(1, Math.floor((Math.PI * outerDiamMm * 0.5) / pitch));
  const innerBackCount = Math.max(1, Math.floor((Math.PI * innerDiamMm * 0.5) / pitch));
  const perEarring = outerFrontCount + innerBackCount;
  const pairTotal = perEarring * 2;
  const pairTcw = pairTotal * caratPerStone;
  return makeRes({
    calcId: 'er_inside_out_hoop',
    title: 'Inside-Out Hoop Calculator',
    classification: 'Geometric Arc-Layout Estimate',
    primaryHeadline: `${pairTotal} stones/pair (${perEarring} each) · ${fmt(pairTcw, 2)} ct TCW`,
    metrics: [
      ['Outer Front Half (per earring)', `${outerFrontCount} stones (on Ø${fmt(outerDiamMm, 1)} mm outer arc)`],
      ['Inner Back Half (per earring)', `${innerBackCount} stones (on Ø${fmt(innerDiamMm, 1)} mm inner arc)`],
      ['Total Stones per Pair', `${pairTotal} stones`],
      ['Estimated Pair TCW', `${fmt(pairTcw, 2)} ct`],
    ],
    formulaUsed: 'OuterCount = floor(0.5·π·OD / Pitch); InnerCount = floor(0.5·π·ID / Pitch); Pair = 2×(Outer+Inner)',
    assumptions: [`180° outer-front and 180° inner-back stone setting at ${fmt(pitch, 2)} mm stone pitch.`],
    limitations: ['Hinge and latch zones typically consume 1–2 stone positions near top/bottom.'],
    sourceRef: 'Circular Arc Packing Geometry',
    diagramType: 'StoneCircle',
    diagramParamA: outerFrontCount,
    diagramParamB: 180.0,
    diagramLabel: `${outerFrontCount} outer + ${innerBackCount} inner / ear`,
  });
}

export function calcEarringPair(singleMetalG, singleGemCt) {
  if (!(singleMetalG >= 0) || !(singleGemCt >= 0) || (singleMetalG === 0 && singleGemCt === 0)) return null;
  const singleTotalG = singleMetalG + singleGemCt * CARAT_GRAMS;
  const pairMetalG = singleMetalG * 2.0;
  const pairGemCt = singleGemCt * 2.0;
  const pairTotalG = singleTotalG * 2.0;
  return makeRes({
    calcId: 'er_pair_calc',
    title: 'Earring Pair Calculator',
    classification: 'Exact Mathematical',
    primaryHeadline: `${fmt(pairTotalG, 2)} g Pair (${fmt(singleTotalG, 2)} g/ear) · ${fmt(pairGemCt, 2)} ct TCW`,
    metrics: [
      ['Pair Gross Weight', `${fmt(pairTotalG, 2)} g (${fmt(singleTotalG, 2)} g per earring)`],
      ['Pair Net Metal Weight', `${fmt(pairMetalG, 2)} g (${fmt(singleMetalG, 2)} g each)`],
      ['Pair Total Gem Weight', `${fmt(pairGemCt, 2)} ct (${fmt(singleGemCt, 2)} ct each)`],
      ['Ear Comfort Guidance', singleTotalG <= 5.0 ? 'Light–Medium (comfortable for extended wear)' : 'Statement weight (>5 g/ear)'],
    ],
    formulaUsed: 'PairGross = 2 × (SingleMetal_g + SingleGem_ct × 0.2)',
    assumptions: ['Matched left and right earrings.'],
    limitations: ['Include earring backs/butterfly nuts if weighing complete retail assembly.'],
    sourceRef: 'Exact Mass Balance',
  });
}

export function calcEarringMatching(l1, w1, d1, ct1, l2, w2, d2, ct2, dimTolMm = 0.20, ctTolPct = 5.0) {
  if (!(l1 > 0) || !(w1 > 0) || !(l2 > 0) || !(w2 > 0) || !(dimTolMm > 0) || !(ctTolPct > 0)) return null;
  const dL = Math.abs(l1 - l2);
  const dW = Math.abs(w1 - w2);
  const dD = Math.abs(d1 - d2);
  const avgCt = (ct1 + ct2) / 2.0;
  const ctDiffPct = avgCt > 0 ? (Math.abs(ct1 - ct2) / avgCt) * 100.0 : 0.0;
  const allWithin = dL <= dimTolMm && dW <= dimTolMm && dD <= dimTolMm * 1.5 && ctDiffPct <= ctTolPct;
  return makeRes({
    calcId: 'er_matching_assist',
    title: 'Earring Matching Assistant',
    classification: 'User-Tolerance Comparison (Zero Universal Score)',
    primaryHeadline: allWithin ? 'All Measurements Within User Tolerances' : 'One or More Dimensions Exceed User Tolerances',
    metrics: [
      ['Length Δ', `${fmt(dL, 2)} mm (${dL <= dimTolMm ? 'Within' : 'EXCEEDS'} ±${fmt(dimTolMm, 2)} mm)`],
      ['Width Δ', `${fmt(dW, 2)} mm (${dW <= dimTolMm ? 'Within' : 'EXCEEDS'} ±${fmt(dimTolMm, 2)} mm)`],
      ['Depth Δ', `${fmt(dD, 2)} mm (${dD <= dimTolMm * 1.5 ? 'Within' : 'EXCEEDS'} ±${fmt(dimTolMm * 1.5, 2)} mm)`],
      ['Weight Δ', `${fmt(Math.abs(ct1 - ct2), 3)} ct (${fmt(ctDiffPct, 1)}% — ${ctDiffPct <= ctTolPct ? 'Within' : 'EXCEEDS'} ±${fmt(ctTolPct, 1)}%)`],
      ['Pair Combined Weight', `${fmt(ct1 + ct2, 2)} ct`],
    ],
    formulaUsed: 'Compares |L1−L2|, |W1−W2|, |D1−D2| vs. ±Tol_mm and |ct1−ct2|/avg vs. ±Tol_%',
    assumptions: [`Evaluated strictly against user-defined tolerances (±${fmt(dimTolMm, 2)} mm face-up, ±${fmt(ctTolPct, 1)}% weight).`],
    limitations: ['Color, clarity, brilliance, fluorescence, and cut appearance must always be matched visually side-by-side under controlled lighting. No artificial numeric matching score is invented.'],
    sourceRef: 'Gemological Pair-Matching Tolerance Practice',
  });
}

// ═══════════════════════════════════════════════════════════════════════════
// PART 5: RING & SETTING CALCULATORS (#36 – #43)
// ═══════════════════════════════════════════════════════════════════════════

export function calcRingBandWeight(innerDiamMm, widthMm, thicknessMm, profile, density) {
  if (!(innerDiamMm >= 11.0 && innerDiamMm <= 26.0) || !(widthMm > 0.5) || !(thicknessMm > 0.4) || !(density > 0)) return null;
  const areaFactor = profile === 'Flat' ? 1.0 : profile === 'Half-Round / D-Shape' ? Math.PI / 4.0 : profile === 'Knife-Edge' ? 0.55 : 0.85;
  const areaMm2 = areaFactor * widthMm * thicknessMm;
  const meanCircMm = Math.PI * (innerDiamMm + thicknessMm);
  const volMm3 = areaMm2 * meanCircMm;
  const grams = (volMm3 / 1000.0) * density;
  return makeRes({
    calcId: 'rg_band_weight',
    title: 'Ring Band Weight Calculator',
    classification: 'Geometric Estimate (Pappus Centroid)',
    primaryHeadline: `${fmt(grams, 2)} g (${profile} · ID ${fmt(innerDiamMm, 2)} mm)`,
    metrics: [
      ['Estimated Band Weight', `${fmt(grams, 2)} g (${fmt(grams / DWT_GRAMS, 2)} dwt)`],
      ['Inner Circumference', `${fmt(Math.PI * innerDiamMm, 2)} mm`],
      [`Cross-Section Area (${profile})`, `${fmt(areaMm2, 2)} mm²`],
      ['Estimated Metal Volume', `${fmt(volMm3 / 1000.0, 3)} cm³`],
    ],
    formulaUsed: 'V = k_profile × W × T × π × (ID + T); Weight = (V / 1000) × ρ',
    assumptions: [`Uniform un-tapered shank (${fmt(widthMm, 1)} mm wide × ${fmt(thicknessMm, 1)} mm thick) at ρ = ${fmt(density, 2)} g/cm³.`],
    limitations: ['Excludes head/gallery, hollowed under-galleries, stone cutouts, and heavy shank taper.'],
    sourceRef: 'Pappus Theorem · ISO 8653 Ring Sizing',
    diagramType: 'RingProfile',
    diagramParamA: widthMm,
    diagramParamB: thicknessMm,
    diagramParamC: areaFactor,
    diagramLabel: `${profile} ${fmt(widthMm, 1)}×${fmt(thicknessMm, 1)} mm`,
  });
}

export function calcRingResize(oldDiamMm, newDiamMm, widthMm, thicknessMm, density) {
  if (!(oldDiamMm >= 11.0 && oldDiamMm <= 26.0) || !(newDiamMm >= 11.0 && newDiamMm <= 26.0) || !(widthMm > 0) || !(thicknessMm > 0) || !(density > 0)) return null;
  const oldCirc = Math.PI * oldDiamMm;
  const newCirc = Math.PI * newDiamMm;
  const deltaLen = newCirc - oldCirc;
  const volDeltaMm3 = Math.abs(deltaLen) * (widthMm * thicknessMm * 0.85);
  const metalDeltaG = (volDeltaMm3 / 1000.0) * density * (deltaLen >= 0 ? 1.0 : -1.0);
  return makeRes({
    calcId: 'rg_resize',
    title: 'Ring Resizing Calculator',
    classification: 'Exact Circumference Delta + Metal Estimate',
    primaryHeadline: `${deltaLen >= 0 ? 'Add +' : 'Remove −'}${fmt(Math.abs(deltaLen), 2)} mm strip (~${metalDeltaG >= 0 ? '+' : ''}${fmt(metalDeltaG, 2)} g)`,
    metrics: [
      ['Old → New Inner Circumference', `${fmt(oldCirc, 2)} mm → ${fmt(newCirc, 2)} mm`],
      ['Sizing Strip Length (Neutral Axis)', `${deltaLen >= 0 ? '+' : ''}${fmt(deltaLen, 2)} mm`],
      ['Estimated Sizing Metal Weight', `${metalDeltaG >= 0 ? '+' : ''}${fmt(metalDeltaG, 2)} g`],
      ['Bench Caution', Math.abs(newDiamMm - oldDiamMm) > 1.5 ? 'Large resize (>2 US sizes) — inspect pavé/prong tension closely!' : 'Standard resize range.'],
    ],
    formulaUsed: 'ΔC = π × (D_new − D_old); ΔWeight ≈ ΔC × (0.85·W·T) × ρ / 1000',
    assumptions: [`Assumes comfort-fit/court shank cross-section (${fmt(widthMm, 1)} × ${fmt(thicknessMm, 1)} mm) at ρ = ${fmt(density, 2)} g/cm³.`],
    limitations: ['Full eternity bands, tension settings, and heavy enamel rings generally cannot be conventionally cut-and-solder resized.'],
    sourceRef: 'ISO 8653 · Bench Goldsmithing Resizing',
  });
}

export function calcEternityBand(innerDiamMm, settingHeightMm, stoneDiamMm, gapMm, caratPerStone) {
  if (!(innerDiamMm >= 11.0 && innerDiamMm <= 26.0) || !(settingHeightMm >= 0) || !(stoneDiamMm > 0.5) || !(gapMm >= 0) || !(caratPerStone > 0)) return null;
  const outerStonePathCirc = Math.PI * (innerDiamMm + 2.0 * settingHeightMm);
  const pitch = stoneDiamMm + gapMm;
  const count = Math.max(1, Math.floor(outerStonePathCirc / pitch));
  const tcw = count * caratPerStone;
  const residualMm = outerStonePathCirc - (count * pitch);
  return makeRes({
    calcId: 'rg_eternity',
    title: 'Eternity Band Calculator',
    classification: 'Geometric Circular Packing Estimate',
    primaryHeadline: `${count} stones · ${fmt(tcw, 2)} ct TCW`,
    metrics: [
      ['Full-Circle Stone Count', `${count} stones`],
      ['Estimated Total Carat Weight', `${fmt(tcw, 2)} ct`],
      ['Stone-Girdle Path Circumference', `${fmt(outerStonePathCirc, 2)} mm`],
      ['Residual Circumference Spread', `${fmt(residualMm, 2)} mm (${fmt(residualMm / count, 3)} mm/stone)`],
    ],
    formulaUsed: 'Circ = π × (ID + 2×SettingHeight); Count = floor(Circ / (StoneDiam + Gap))',
    assumptions: [`Stones seated at radial height +${fmt(settingHeightMm, 1)} mm above inner finger diameter.`],
    limitations: ['Actual CAD stone count may adjust by ±1 stone to close the circle evenly without an awkward metal gap.'],
    sourceRef: 'Circular Setting Geometry',
    diagramType: 'StoneCircle',
    diagramParamA: count,
    diagramParamB: 360.0,
    diagramLabel: `${count} stones · 360° Eternity`,
  });
}

export function calcHalfEternity(innerDiamMm, settingHeightMm, coverageDeg, stoneDiamMm, gapMm, caratPerStone) {
  if (!(innerDiamMm >= 11.0 && innerDiamMm <= 26.0) || !(coverageDeg >= 60.0 && coverageDeg <= 300.0) || !(stoneDiamMm > 0.5) || !(gapMm >= 0) || !(caratPerStone > 0)) return null;
  const arcMm = (coverageDeg / 360.0) * Math.PI * (innerDiamMm + 2.0 * settingHeightMm);
  const pitch = stoneDiamMm + gapMm;
  const count = Math.max(1, Math.floor(arcMm / pitch));
  const tcw = count * caratPerStone;
  return makeRes({
    calcId: 'rg_half_eternity',
    title: 'Half-Eternity Calculator',
    classification: 'Geometric Arc Layout Estimate',
    primaryHeadline: `${count} stones (${fmt(coverageDeg, 0)}° arc) · ${fmt(tcw, 2)} ct TCW`,
    metrics: [
      ['Stone Count', `${count} stones`],
      ['Estimated Total Carat Weight', `${fmt(tcw, 2)} ct`],
      ['Set Arc Length', `${fmt(arcMm, 2)} mm (${fmt(coverageDeg, 0)}°)`],
      ['Plain Sizing-Bar Arc Remaining', `${fmt(360.0 - coverageDeg, 0)}° (allows conventional resizing)`],
    ],
    formulaUsed: 'Arc = (Coverage°/360) × π × (ID + 2×H); Count = floor(Arc / (d + Gap))',
    assumptions: [`Coverage = ${fmt(coverageDeg, 0)}° (180° = Half-Eternity, 270° = Three-Quarter Eternity).`],
    limitations: ['Keep at least 90°–120° plain metal at bottom shank to preserve resizing ability.'],
    sourceRef: 'Circular Arc Setting Geometry',
    diagramType: 'StoneCircle',
    diagramParamA: count,
    diagramParamB: coverageDeg,
    diagramLabel: `${count} stones · ${fmt(coverageDeg, 0)}° Arc`,
  });
}

export function calcHaloStones(centerShape, centerLengthMm, centerWidthMm, airlineGapMm, meleeDiamMm, meleeGapMm, meleeCarat) {
  if (!(centerLengthMm > 2.0) || !(centerWidthMm > 2.0) || !(airlineGapMm >= 0) || !(meleeDiamMm > 0.5) || !(meleeGapMm >= 0) || !(meleeCarat > 0)) return null;
  const offset = airlineGapMm + (meleeDiamMm / 2.0);
  let haloPerim;
  if (centerShape === 'Round') haloPerim = Math.PI * (centerLengthMm + 2.0 * offset);
  else if (centerShape === 'Oval') {
    const a = centerLengthMm / 2.0 + offset;
    const b = centerWidthMm / 2.0 + offset;
    haloPerim = Math.PI * (3.0 * (a + b) - Math.sqrt((3.0 * a + b) * (a + 3.0 * b)));
  } else if (centerShape === 'Emerald / Cushion') {
    const cornerR = Math.min(centerLengthMm, centerWidthMm) * 0.2 + offset;
    haloPerim = 2.0 * Math.max(0.0, centerLengthMm - 2.0 * (cornerR - offset)) +
      2.0 * Math.max(0.0, centerWidthMm - 2.0 * (cornerR - offset)) +
      2.0 * Math.PI * cornerR;
  } else {
    haloPerim = 2.0 * (centerLengthMm + centerWidthMm) + 2.0 * Math.PI * offset;
  }
  const count = Math.max(4, Math.floor(haloPerim / (meleeDiamMm + meleeGapMm)));
  const tcw = count * meleeCarat;
  return makeRes({
    calcId: 'rg_halo',
    title: 'Halo Stone Calculator',
    classification: 'Geometric Perimeter Estimate',
    primaryHeadline: `${count} melee stones · ${fmt(tcw, 2)} ct Halo TCW`,
    metrics: [
      ['Estimated Halo Melee Count', `${count} stones (${fmt(meleeDiamMm, 2)} mm each)`],
      ['Estimated Halo TCW', `${fmt(tcw, 2)} ct`],
      ['Melee Centerline Perimeter', `${fmt(haloPerim, 2)} mm`],
      ['Center Stone + Airline', `${centerShape} ${fmt(centerLengthMm, 1)}×${fmt(centerWidthMm, 1)} mm (+${fmt(airlineGapMm, 2)} mm gap)`],
    ],
    formulaUsed: 'Count = floor(HaloCenterlinePerimeter / (MeleeDiam + Gap))',
    assumptions: [`Single-row uniform halo around ${centerShape} center.`],
    limitations: ['Sharp corners on princess/marquise/pear halos require custom corner stone sizing.'],
    sourceRef: 'CAD Halo Perimeter Geometry',
    diagramType: 'StoneCircle',
    diagramParamA: count,
    diagramParamB: 360.0,
    diagramLabel: `${count} Halo Melee (${centerShape})`,
  });
}

export function calcPaveStones(lengthMm, widthMm, meleeDiamMm, beadGapMm, meleeCarat) {
  if (!(lengthMm > 1.0) || !(widthMm > 1.0) || !(meleeDiamMm > 0.5) || !(beadGapMm >= 0) || !(meleeCarat > 0)) return null;
  const pitch = meleeDiamMm + beadGapMm;
  const rowPitch = pitch * 0.8660254;
  const rows = widthMm < pitch ? 1 : Math.max(1, 1 + Math.floor((widthMm - meleeDiamMm) / rowPitch));
  const stonesEven = Math.max(1, Math.floor(lengthMm / pitch));
  const stonesOdd = rows > 1 ? Math.max(1, Math.floor((lengthMm - pitch * 0.5) / pitch)) : stonesEven;
  let total = 0;
  for (let r = 0; r < rows; r++) total += (r % 2 === 0 ? stonesEven : stonesOdd);
  const tcw = total * meleeCarat;
  return makeRes({
    calcId: 'rg_pave',
    title: 'Pavé Stone Calculator',
    classification: 'Hexagonal / Honeycomb Packing Estimate',
    primaryHeadline: `${total} melee across ${rows} row(s) · ${fmt(tcw, 2)} ct TCW`,
    metrics: [
      ['Estimated Stone Count', `${total} stones (${rows} staggered row(s))`],
      ['Estimated Pavé TCW', `${fmt(tcw, 2)} ct`],
      ['Pavé Zone Area', `${fmt(lengthMm * widthMm, 1)} mm² (${fmt(lengthMm, 1)} × ${fmt(widthMm, 1)} mm)`],
      ['Center-to-Center Pitch', `${fmt(pitch, 2)} mm (row spacing ${fmt(rowPitch, 2)} mm)`],
    ],
    formulaUsed: 'Honeycomb packing: RowSpacing = (d + Gap) × √3/2',
    assumptions: [`Flat or gently curved pavé field with ${fmt(beadGapMm, 2)} mm shared-bead wall clearance.`],
    limitations: ['Double-curved bombé surfaces, borders, and tapered galleries reduce effective packable count by 10–25%.'],
    sourceRef: 'Hexagonal Circle Packing Geometry',
  });
}

export function calcChannelSetting(channelLengthMm, stoneLengthMm, clearanceMm, caratPerStone) {
  if (!(channelLengthMm > 1.0) || !(stoneLengthMm > 0.5) || !(clearanceMm >= 0) || !(caratPerStone > 0)) return null;
  const pitch = stoneLengthMm + clearanceMm;
  const count = Math.max(1, Math.floor(channelLengthMm / pitch));
  const usedMm = count * pitch;
  const leftoverMm = channelLengthMm - usedMm;
  return makeRes({
    calcId: 'rg_channel',
    title: 'Channel Setting Calculator',
    classification: 'Geometric Linear Estimate',
    primaryHeadline: `${count} stones · ${fmt(count * caratPerStone, 2)} ct TCW`,
    metrics: [
      ['Stone Count', `${count} stones`],
      ['Estimated TCW', `${fmt(count * caratPerStone, 2)} ct`],
      ['Occupied Channel Length', `${fmt(usedMm, 2)} mm of ${fmt(channelLengthMm, 2)} mm`],
      ['Residual End Gap', `${fmt(leftoverMm, 2)} mm ${leftoverMm > 0.4 ? '(adjust channel length or stone size!)' : '(tight fit)'}`],
    ],
    formulaUsed: 'Count = floor(ChannelLength / (StoneLength + Clearance))',
    assumptions: [`Uniform princess/baguette/round stones (${fmt(stoneLengthMm, 2)} mm) with ${fmt(clearanceMm, 2)} mm inter-stone clearance.`],
    limitations: ['Curved ring channels have slightly different inner-girdle vs. table spacing; never let diamond girdles touch hard under pressure.'],
    sourceRef: 'Bench Stone-Setting Channel Geometry',
  });
}

export function calcBezelMetal(stoneLengthMm, stoneWidthMm, isOval, bezelHeightMm, stripThickMm, density) {
  if (!(stoneLengthMm > 1.0) || !(stoneWidthMm > 1.0) || !(bezelHeightMm > 0.5) || !(stripThickMm > 0.1) || !(density > 0)) return null;
  let perim;
  if (!isOval && Math.abs(stoneLengthMm - stoneWidthMm) < 1e-6) {
    perim = Math.PI * stoneLengthMm;
  } else {
    const a = stoneLengthMm / 2.0;
    const b = stoneWidthMm / 2.0;
    perim = Math.PI * (3.0 * (a + b) - Math.sqrt((3.0 * a + b) * (a + 3.0 * b)));
  }
  const stripLenMm = perim + Math.PI * stripThickMm;
  const volMm3 = stripLenMm * bezelHeightMm * stripThickMm;
  const grams = (volMm3 / 1000.0) * density;
  return makeRes({
    calcId: 'rg_bezel',
    title: 'Bezel Metal Calculator',
    classification: 'Exact Neutral-Axis Bending Formula',
    primaryHeadline: `Cut Strip ${fmt(stripLenMm, 2)} mm · ${fmt(grams, 2)} g`,
    metrics: [
      ['Stone Girdle Perimeter', `${fmt(perim, 2)} mm`],
      ['Required Blank Strip Length', `${fmt(stripLenMm, 2)} mm (includes +π·t = +${fmt(Math.PI * stripThickMm, 2)} mm bending allowance)`],
      ['Strip Dimensions', `${fmt(stripLenMm, 2)} × ${fmt(bezelHeightMm, 2)} × ${fmt(stripThickMm, 2)} mm`],
      ['Estimated Bezel Strip Weight', `${fmt(grams, 3)} g`],
    ],
    formulaUsed: 'StripLength = StonePerimeter + π × Thickness; Weight = L × H × T × ρ / 1000',
    assumptions: [`Neutral bending axis at mid-thickness; density = ${fmt(density, 2)} g/cm³.`],
    limitations: ['Add ~0.5–1.0 mm extra for filing/fitting seam and stone-girdle tolerance if hand-fitting cabochons.'],
    sourceRef: 'McCreight — The Complete Metalsmith · Neutral Axis Bending',
  });
}

// ═══════════════════════════════════════════════════════════════════════════
// PART 6: MANUFACTURING & BENCH JEWELER CALCULATORS (#44 – #54)
// ═══════════════════════════════════════════════════════════════════════════

export function calcWireWeight(profile, dimAMm, dimBMm, lengthMm, density) {
  if (!(dimAMm > 0) || !(lengthMm > 0) || !(density > 0)) return null;
  const b = (profile === 'Round' || profile === 'Square') ? dimAMm : dimBMm;
  if (!(b > 0)) return null;
  let areaMm2;
  if (profile === 'Square') areaMm2 = dimAMm * dimAMm;
  else if (profile === 'Rectangular') areaMm2 = dimAMm * b;
  else if (profile === 'Half-Round' || profile === 'Oval') areaMm2 = Math.PI * dimAMm * b / 4.0;
  else areaMm2 = Math.PI * dimAMm * dimAMm / 4.0;
  const volMm3 = areaMm2 * lengthMm;
  const grams = (volMm3 / 1000.0) * density;
  return makeRes({
    calcId: 'mf_wire_weight',
    title: 'Wire Weight Calculator',
    classification: 'Exact Geometric Formula',
    primaryHeadline: `${fmt(grams, 3)} g (${fmt(grams / (lengthMm / 100.0), 3)} g per 10 cm)`,
    metrics: [
      ['Wire Weight', `${fmt(grams, 3)} g (${fmt(grams / DWT_GRAMS, 3)} dwt)`],
      [`Cross-Section Area (${profile})`, `${fmt(areaMm2, 3)} mm²`],
      ['Length', `${fmt(lengthMm, 1)} mm (${fmt(lengthMm / MM_PER_INCH, 2)} in)`],
      ['Metal Volume', `${fmt(volMm3 / 1000.0, 4)} cm³`],
    ],
    formulaUsed: 'W = Area × Length × ρ / 1000',
    assumptions: [`Uniform solid ${profile} wire at ρ = ${fmt(density, 2)} g/cm³.`],
    limitations: ['Drawn wire tolerances typically ±0.02 mm.'],
    sourceRef: 'Exact Solid Geometry · Handy & Harman (1914)',
    diagramType: 'WireCrossSection',
    diagramParamA: dimAMm,
    diagramParamB: b,
    diagramLabel: `${profile} Wire ${fmt(dimAMm, 2)} mm`,
  });
}

export function calcWireGauge(inputValue, inputMode) {
  if (!(inputValue >= 0)) return null;
  const gauges = PRECIOUS_METALS_DATASET.wireGauges;
  const nearestBy = fn => gauges.reduce((best, cur) => (fn(cur) < fn(best) ? cur : best), gauges[0]);
  let mm, nearestAwg, nearestSwg;
  if (inputMode === 'AWG') {
    const g = Math.max(0, Math.min(36, Math.round(inputValue)));
    mm = 0.127 * Math.pow(92.0, (36 - g) / 39.0);
    nearestAwg = nearestBy(e => Math.abs(e.gauge - g));
    nearestSwg = nearestBy(e => Math.abs(e.swgMm - mm));
  } else if (inputMode === 'SWG') {
    const g = Math.max(0, Math.min(36, Math.round(inputValue)));
    nearestSwg = nearestBy(e => Math.abs(e.gauge - g));
    mm = nearestSwg.swgMm;
    nearestAwg = nearestBy(e => Math.abs(e.awgMm - mm));
  } else if (inputMode === 'in') {
    if (!(inputValue > 0)) return null;
    mm = inputValue * MM_PER_INCH;
    nearestAwg = nearestBy(e => Math.abs(e.awgMm - mm));
    nearestSwg = nearestBy(e => Math.abs(e.swgMm - mm));
  } else {
    if (!(inputValue > 0)) return null;
    mm = inputValue;
    nearestAwg = nearestBy(e => Math.abs(e.awgMm - mm));
    nearestSwg = nearestBy(e => Math.abs(e.swgMm - mm));
  }
  return makeRes({
    calcId: 'mf_wire_gauge',
    title: 'Wire Gauge Converter',
    classification: 'Exact ASTM B258 (AWG) & BSI (SWG)',
    primaryHeadline: `${fmt(mm, 3)} mm · Nearest ${nearestAwg.gauge} AWG / ${nearestSwg.gauge} SWG`,
    metrics: [
      ['Millimeters', `${fmt(mm, 3)} mm`],
      ['Inches', `${fmt(mm / MM_PER_INCH, 4)} in`],
      ['Nearest American Wire Gauge (AWG / B&S)', `${nearestAwg.gauge} AWG (${fmt(nearestAwg.awgMm, 3)} mm)`],
      ['Nearest British Standard Wire Gauge (SWG)', `${nearestSwg.gauge} SWG (${fmt(nearestSwg.swgMm, 3)} mm)`],
      ['Round Cross-Section Area', `${fmt(Math.PI * mm * mm / 4.0, 4)} mm²`],
    ],
    formulaUsed: 'AWG: d = 0.127 × 92^((36 − n) / 39) mm; SWG: BSI table',
    assumptions: [`Input mode: ${inputMode}.`],
    limitations: ['Jewelry sheet/wire suppliers in North America use B&S/AWG; UK workshops historically use SWG.'],
    sourceRef: 'ASTM B258 · British Standard Wire Gauge',
  });
}

export function calcSheetWeight(lengthMm, widthMm, thickMm, density) {
  if (!(lengthMm > 0) || !(widthMm > 0) || !(thickMm > 0) || !(density > 0)) return null;
  const volMm3 = lengthMm * widthMm * thickMm;
  const grams = (volMm3 / 1000.0) * density;
  return makeRes({
    calcId: 'mf_sheet_weight',
    title: 'Sheet Metal Weight Calculator',
    classification: 'Exact Geometric Formula',
    primaryHeadline: `${fmt(grams, 3)} g (${fmt(grams / DWT_GRAMS, 2)} dwt)`,
    metrics: [
      ['Sheet Weight', `${fmt(grams, 3)} g (${fmt(grams / TROY_OZ_GRAMS, 4)} ozt)`],
      ['Area (one side)', `${fmt(lengthMm * widthMm / 100.0, 2)} cm²`],
      ['Volume', `${fmt(volMm3 / 1000.0, 4)} cm³`],
    ],
    formulaUsed: 'W = L × W × T × ρ / 1000',
    assumptions: [`Uniform flat rolled sheet at ρ = ${fmt(density, 2)} g/cm³.`],
    limitations: ['Rolled sheet thickness tolerances are typically ±0.01–0.03 mm.'],
    sourceRef: 'Exact Rectangular Volume',
  });
}

export function calcTubeWeight(outerDiamMm, wallThickMm, lengthMm, density) {
  if (!(outerDiamMm > 0) || !(wallThickMm > 0) || wallThickMm * 2.0 >= outerDiamMm || !(lengthMm > 0) || !(density > 0)) return null;
  const innerDiamMm = outerDiamMm - 2.0 * wallThickMm;
  const areaMm2 = (Math.PI / 4.0) * (outerDiamMm * outerDiamMm - innerDiamMm * innerDiamMm);
  const volMm3 = areaMm2 * lengthMm;
  const grams = (volMm3 / 1000.0) * density;
  return makeRes({
    calcId: 'mf_tube_weight',
    title: 'Metal Tube Weight Calculator',
    classification: 'Exact Hollow-Cylinder Formula',
    primaryHeadline: `${fmt(grams, 3)} g (ID ${fmt(innerDiamMm, 2)} mm)`,
    metrics: [
      ['Tube Weight', `${fmt(grams, 3)} g (${fmt(grams / DWT_GRAMS, 3)} dwt)`],
      ['Inner Diameter (ID)', `${fmt(innerDiamMm, 2)} mm`],
      ['Annular Wall Area', `${fmt(areaMm2, 3)} mm²`],
      ['Metal Volume', `${fmt(volMm3 / 1000.0, 4)} cm³`],
    ],
    formulaUsed: 'W = (π/4) × (OD² − (OD − 2·t)²) × L × ρ / 1000',
    assumptions: [`Seamless uniform cylindrical tubing at ρ = ${fmt(density, 2)} g/cm³.`],
    limitations: ['Seamless vs. seamed hinge tubing tolerances vary slightly.'],
    sourceRef: 'Hollow Cylinder Geometry',
    diagramType: 'BangleProfile',
    diagramParamA: outerDiamMm,
    diagramParamB: outerDiamMm,
    diagramParamC: wallThickMm,
    diagramLabel: `Tube OD ${fmt(outerDiamMm, 1)} · Wall ${fmt(wallThickMm, 2)} mm`,
  });
}

export function calcWaxToMetal(waxGrams, waxDensity, metalDensity, buttonGrams) {
  if (!(waxGrams > 0) || !(waxDensity >= 0.7 && waxDensity <= 1.4) || !(metalDensity > 0) || !(buttonGrams >= 0)) return null;
  const ratio = metalDensity / waxDensity;
  const castingOnlyG = waxGrams * ratio;
  const totalChargeG = castingOnlyG + buttonGrams;
  return makeRes({
    calcId: 'mf_wax_to_metal',
    title: 'Wax-to-Metal Calculator',
    classification: 'Exact Density Ratio + User Button',
    primaryHeadline: `${fmt(totalChargeG, 2)} g Total Charge (${fmt(castingOnlyG, 2)} g castings)`,
    metrics: [
      ['Casting + Sprue Metal Needed', `${fmt(castingOnlyG, 2)} g (ratio ×${fmt(ratio, 2)})`],
      ['Casting Button Reserve (user-defined)', `+${fmt(buttonGrams, 2)} g`],
      ['Total Crucible Metal Charge', `${fmt(totalChargeG, 2)} g (${fmt(totalChargeG / DWT_GRAMS, 2)} dwt)`],
      ['Wax / Resin Volume', `${fmt(waxGrams / waxDensity, 3)} cm³`],
    ],
    formulaUsed: 'TotalCharge = Wax_g × (ρ_metal / ρ_wax) + Button_g',
    assumptions: [`Editable wax/castable-resin density = ${fmt(waxDensity, 2)} g/cm³ (carving wax ~0.95–0.98; 3D castable resin ~1.05–1.18).`],
    limitations: ['Weigh sprued wax tree together or add sprue weight separately; button size depends on flask/centrifugal vs. vacuum casting setup.'],
    sourceRef: 'Handbook of Investment Casting · PGI Casting Tech',
  });
}

export function calcCastingShrinkage(finishedDimMm, userLinearShrinkPct) {
  if (!(finishedDimMm > 0) || !(userLinearShrinkPct >= 0.0 && userLinearShrinkPct <= 15.0)) return null;
  const s = userLinearShrinkPct / 100.0;
  const cadDimMm = finishedDimMm / (1.0 - s);
  const volShrinkPct = (1.0 - Math.pow(1.0 - s, 3)) * 100.0;
  return makeRes({
    calcId: 'mf_casting_shrink',
    title: 'Casting Shrinkage Calculator',
    classification: 'User-Defined Linear Scaling (Zero Hardcoded %)',
    primaryHeadline: `Scale CAD / Wax to ${fmt(cadDimMm, 3)} mm (+${fmt((cadDimMm / finishedDimMm - 1.0) * 100.0, 2)}%)`,
    metrics: [
      ['Target Finished Dimension', `${fmt(finishedDimMm, 3)} mm`],
      ['Required Pre-Shrinkage CAD / Master', `${fmt(cadDimMm, 3)} mm`],
      ['Applied Linear Shrinkage (user-defined)', `${fmt(userLinearShrinkPct, 2)} %`],
      ['Equivalent Volumetric Shrinkage', `${fmt(volShrinkPct, 2)} %`],
    ],
    formulaUsed: 'D_master = D_finished / (1 − s); Volumetric = 1 − (1 − s)³',
    assumptions: [`Isotropic linear shrinkage using user's measured shop factor (${fmt(userLinearShrinkPct, 2)}%).`],
    limitations: ['No universal casting shrinkage exists — wax injection, rubber mold, 3D resin curing, investment expansion, and alloy solidification vary by workshop. Calibrate with test bars.'],
    sourceRef: 'Investment Casting Process Engineering',
  });
}

export function calcCastingYield(totalChargeG, finishedCastingsG, sprueButtonG) {
  if (!(totalChargeG > 0) || !(finishedCastingsG >= 0) || !(sprueButtonG >= 0) || finishedCastingsG + sprueButtonG > totalChargeG + 1e-6) return null;
  const yieldPct = (finishedCastingsG / totalChargeG) * 100.0;
  const spruePct = (sprueButtonG / totalChargeG) * 100.0;
  const lossG = Math.max(0.0, totalChargeG - finishedCastingsG - sprueButtonG);
  const lossPct = (lossG / totalChargeG) * 100.0;
  return makeRes({
    calcId: 'mf_casting_yield',
    title: 'Casting Yield Calculator',
    classification: 'Exact Workshop Mass Balance',
    primaryHeadline: `${fmt(yieldPct, 1)}% Net Yield · ${fmt(lossG, 2)} g Unrecovered (${fmt(lossPct, 2)}%)`,
    metrics: [
      ['Finished Castings Yield', `${fmt(finishedCastingsG, 2)} g (${fmt(yieldPct, 1)}%)`],
      ['Recoverable Sprues & Button', `${fmt(sprueButtonG, 2)} g (${fmt(spruePct, 1)}%)`],
      ['Process / Polishing / Grinding Loss', `${fmt(lossG, 2)} g (${fmt(lossPct, 2)}%)`],
    ],
    formulaUsed: 'Yield% = Castings / TotalCharge × 100; Loss = TotalCharge − Castings − RecoverableSprue',
    assumptions: ['Based on actual measured crucible charge, finished pieces, and weighed sprues/button.'],
    limitations: ['Bench filings and polishing sweeps are partially recoverable via periodic refining.'],
    sourceRef: 'Jewelry Manufacturing Mass Balance',
  });
}

export function calcMetalVolume(inputValue, density, solveForVolume) {
  if (!(inputValue > 0) || !(density > 0)) return null;
  const volCm3 = solveForVolume ? inputValue / density : inputValue;
  const massG = solveForVolume ? inputValue : inputValue * density;
  return makeRes({
    calcId: 'mf_metal_volume',
    title: 'Metal Volume Calculator',
    classification: 'Exact Physical Relation (m = ρ·V)',
    primaryHeadline: solveForVolume ? `${fmt(volCm3, 4)} cm³ (${fmt(volCm3 * 1000.0, 1)} mm³)` : `${fmt(massG, 3)} g (${fmt(massG / DWT_GRAMS, 2)} dwt)`,
    metrics: [
      ['Metal Mass', `${fmt(massG, 3)} g`],
      ['Volume (cm³ / mL)', `${fmt(volCm3, 4)} cm³`],
      ['Volume (mm³ — CAD output)', `${fmt(volCm3 * 1000.0, 1)} mm³`],
      ['Density Used', `${fmt(density, 2)} g/cm³`],
    ],
    formulaUsed: 'V_cm3 = Mass_g / ρ; Mass_g = V_cm3 × ρ',
    assumptions: [`Solid non-porous metal at ρ = ${fmt(density, 2)} g/cm³.`],
    limitations: ['CAD mm³ volumes assume finished geometry prior to hand-polishing loss (~2–5%).'],
    sourceRef: 'Exact Density Relation',
  });
}

export function calcJumpRing(mandrelIdMm, wireDiamMm, ringCount, density) {
  if (!(mandrelIdMm > 0.5) || !(wireDiamMm > 0.2) || !Number.isInteger(ringCount) || ringCount < 1 || ringCount > 100000 || !(density > 0)) return null;
  const aspectRatio = mandrelIdMm / wireDiamMm;
  const outerDiamMm = mandrelIdMm + 2.0 * wireDiamMm;
  const wirePerRingMm = Math.PI * (mandrelIdMm + wireDiamMm);
  const totalWireMm = wirePerRingMm * ringCount;
  const areaMm2 = Math.PI * wireDiamMm * wireDiamMm / 4.0;
  const totalGrams = (areaMm2 * totalWireMm / 1000.0) * density;
  return makeRes({
    calcId: 'mf_jump_ring',
    title: 'Jump Ring Calculator',
    classification: 'Exact Mandrel & Aspect Ratio',
    primaryHeadline: `AR ${fmt(aspectRatio, 2)} · ${fmt(totalWireMm / 10.0, 1)} cm wire · ${fmt(totalGrams, 2)} g`,
    metrics: [
      ['Aspect Ratio (AR = ID / Wire Ø)', fmt(aspectRatio, 2)],
      ['Outer Ring Diameter (OD)', `${fmt(outerDiamMm, 2)} mm`],
      ['Wire per Single Ring (Neutral Axis)', `${fmt(wirePerRingMm, 2)} mm`],
      [`Total Wire Needed (${ringCount} rings)`, `${fmt(totalWireMm, 1)} mm (${fmt(totalWireMm / 10.0, 1)} cm)`],
      ['Estimated Metal Weight', `${fmt(totalGrams, 3)} g (${fmt(totalGrams / ringCount, 4)} g/ring)`],
    ],
    formulaUsed: 'AR = ID / d; WirePerRing = π × (ID + d); Weight = N × WirePerRing × (πd²/4) × ρ / 1000',
    assumptions: ['Zero saw-kerf loss and zero springback; real wire coils spring open slightly (~3–8% depending on temper).'],
    limitations: ['Add ~5–10% extra wire length for coil end waste and saw-blade kerf.'],
    sourceRef: 'McCreight — The Complete Metalsmith · Chainmaille AR Standard',
  });
}

export function calcMaterialCost(metalGrams, metalPricePerG, lossPct, gemCost, findingsCost, laborHours, laborRate, overhead, currency = 'USD') {
  if (!(metalGrams >= 0) || !(metalPricePerG >= 0) || !(lossPct >= 0 && lossPct <= 50.0) || !(gemCost >= 0) || !(findingsCost >= 0) || !(laborHours >= 0) || !(laborRate >= 0) || !(overhead >= 0)) return null;
  const metalCost = metalGrams * metalPricePerG * (1.0 + lossPct / 100.0);
  const laborCost = laborHours * laborRate;
  const totalCost = metalCost + gemCost + findingsCost + laborCost + overhead;
  return makeRes({
    calcId: 'mf_material_cost',
    title: 'Material Cost Calculator',
    classification: 'Workshop Cost Accounting',
    primaryHeadline: `${currency} ${fmt(totalCost, 2)} Total Production Cost`,
    metrics: [
      [`Precious Metal (incl. +${fmt(lossPct, 1)}% loss)`, `${currency} ${fmt(metalCost, 2)}`],
      ['Gemstones & Melee', `${currency} ${fmt(gemCost, 2)}`],
      ['Findings / Chain / Setting Parts', `${currency} ${fmt(findingsCost, 2)}`],
      [`Bench Labor (${fmt(laborHours, 1)} h × ${currency} ${fmt(laborRate, 2)})`, `${currency} ${fmt(laborCost, 2)}`],
      ['Overhead / Assay / Packaging', `${currency} ${fmt(overhead, 2)}`],
      ['Total Landed Cost', `${currency} ${fmt(totalCost, 2)}`],
    ],
    formulaUsed: 'Cost = Metal×(1+Loss%) + Gems + Findings + (Hours×Rate) + Overhead',
    assumptions: [`User-entered shop loss factor (${fmt(lossPct, 1)}%) and rates.`],
    limitations: ['Tracks direct production cost; use Jewelry Pricing Calculator for wholesale/retail margin vs. markup.'],
    sourceRef: 'Standard Jewelry Workshop Costing',
  });
}

export function calcJewelryPricing(unitCost, wholesaleMultiplier, retailMultiplier, currency = 'USD') {
  if (!(unitCost > 0) || !(wholesaleMultiplier >= 1.0) || !(retailMultiplier >= 1.0)) return null;
  const wholesale = unitCost * wholesaleMultiplier;
  const retail = wholesale * retailMultiplier;
  const wsMarkupPct = ((wholesale - unitCost) / unitCost) * 100.0;
  const wsMarginPct = ((wholesale - unitCost) / wholesale) * 100.0;
  const totalMarkupPct = ((retail - unitCost) / unitCost) * 100.0;
  const retailMarginPct = ((retail - wholesale) / retail) * 100.0;
  const directMarginPct = ((retail - unitCost) / retail) * 100.0;
  return makeRes({
    calcId: 'mf_jewelry_pricing',
    title: 'Jewelry Pricing Calculator',
    classification: 'Exact Financial — Markup ≠ Gross Margin',
    primaryHeadline: `Wholesale ${currency} ${fmt(wholesale, 2)} · Retail ${currency} ${fmt(retail, 2)}`,
    metrics: [
      [`Wholesale Price (×${fmt(wholesaleMultiplier, 2)})`, `${currency} ${fmt(wholesale, 2)} (Markup ${fmt(wsMarkupPct, 1)}% · Gross Margin ${fmt(wsMarginPct, 1)}%)`],
      [`Retail Price (×${fmt(retailMultiplier, 2)} over WS)`, `${currency} ${fmt(retail, 2)} (Retailer Gross Margin ${fmt(retailMarginPct, 1)}%)`],
      ['Direct-to-Consumer vs. Cost', `Markup ${fmt(totalMarkupPct, 1)}% · Gross Margin ${fmt(directMarginPct, 1)}%`],
      ['Key Distinction', '100% Markup (×2.0) = 50.0% Gross Margin; never confuse Markup% with Margin%.'],
    ],
    formulaUsed: 'Markup% = (Price − Cost)/Cost × 100; GrossMargin% = (Price − Cost)/Price × 100',
    assumptions: [`Cost = ${currency} ${fmt(unitCost, 2)}; Wholesale ×${fmt(wholesaleMultiplier, 2)}; Retail ×${fmt(retailMultiplier, 2)}.`],
    limitations: ['Excludes VAT/sales taxes, payment processing fees, and discounting.'],
    sourceRef: 'Standard Retail & Wholesale Accounting Definitions',
  });
}

// ═══════════════════════════════════════════════════════════════════════════
// PART 7: PLATING & SURFACE TREATMENT CALCULATORS (#55 – #60)
// ═══════════════════════════════════════════════════════════════════════════

export function calcCoatingThickness(value, fromUnit) {
  if (!(value > 0)) return null;
  const um = fromUnit === 'µm' ? value : fromUnit === 'nm' ? value / 1000.0 : fromUnit === 'mm' ? value * 1000.0 : fromUnit === 'µin' ? value / 39.37007874 : null;
  if (um === null) return null;
  const ftcNote = um < 0.175
    ? 'Below 0.175 µm (7 µin): Flash / Gold Wash tier under US FTC.'
    : um < 0.5 ? '0.175–0.5 µm: Light Electroplate (typical decorative rhodium topcoat).'
    : um < 2.5 ? '0.5–2.5 µm: Standard Jewelry Electroplate.'
    : '≥2.5 µm (≈100 µin): Meets US FTC minimum thickness for Heavy Gold Electroplate / Vermeil (if ≥10K over sterling).';
  return makeRes({
    calcId: 'pl_thickness_conv',
    title: 'Coating Thickness Converter',
    classification: 'Exact Unit Conversion',
    primaryHeadline: `${fmt(um, 3)} µm = ${fmt(um * 39.37007874, 2)} µin`,
    metrics: [
      ['Microns (µm)', fmt(um, 4)],
      ['Nanometers (nm)', fmt(um * 1000.0, 1)],
      ['Millimeters (mm)', fmt(um / 1000.0, 6)],
      ['Microinches (µin / millionths of an inch)', fmt(um * 39.37007874, 2)],
      ['Regulatory Context (US FTC)', ftcNote],
    ],
    formulaUsed: '1 µm = 1,000 nm = 0.001 mm = 39.3700787 µin',
    assumptions: ['Exact SI / international inch definition (1 in = 25.4 mm).'],
    limitations: ['Minimum legal plating thicknesses vary by country (e.g., France Plaqué Or ≥3 µm for jewelry / ≥5 µm for watches).'],
    sourceRef: 'US FTC 16 CFR Part 23 · ISO 27874',
    diagramType: 'PlatingFilm',
    diagramParamA: um,
    diagramLabel: `${fmt(um, 2)} µm Coating Layer`,
  });
}

export function calcPlatingQuantity(areaCm2, thicknessUm, density) {
  if (!(areaCm2 > 0) || !(thicknessUm > 0) || !(density > 0)) return null;
  const volCm3 = areaCm2 * (thicknessUm * 1e-4);
  const massG = volCm3 * density;
  const massMg = massG * 1000.0;
  return makeRes({
    calcId: 'pl_metal_qty',
    title: 'Plating Metal Quantity Estimator',
    classification: 'Exact Uniform-Film Geometry (Theoretical)',
    primaryHeadline: `${fmt(massMg, 2)} mg (${fmt(massG, 5)} g)`,
    metrics: [
      ['Theoretical Deposited Metal Mass', `${fmt(massMg, 3)} mg (${fmt(massG, 5)} g)`],
      ['Deposited Film Volume', `${fmt(volCm3 * 1000.0, 4)} mm³`],
      ['Coverage Rate', `${fmt((thicknessUm * 1e-4) * density * 1000.0, 3)} mg/cm²`],
    ],
    formulaUsed: 'Mass_g = Area_cm² × (Thickness_µm × 10⁻⁴ cm/µm) × ρ',
    assumptions: [`Uniform pore-free deposit of ${fmt(thicknessUm, 2)} µm over ${fmt(areaCm2, 2)} cm² at ρ = ${fmt(density, 2)} g/cm³.`],
    limitations: ['Actual industrial consumption is higher due to edge-buildup (high current density corners), rack plating, and bath drag-out.'],
    sourceRef: 'Uniform Film Geometry · Electroplating Fundamentals',
    diagramType: 'PlatingFilm',
    diagramParamA: thicknessUm,
    diagramLabel: `${fmt(massMg, 1)} mg @ ${fmt(thicknessUm, 2)} µm`,
  });
}

export function calcSurfaceArea(shape, dimA, dimB, dimC, complexityFactor = 1.0) {
  if (!(dimA > 0) || !(complexityFactor >= 0.5 && complexityFactor <= 3.0)) return null;
  let baseMm2;
  if (shape === 'Ring Band (ID, W, T)') {
    if (!(dimB > 0) || !(dimC > 0)) return null;
    baseMm2 = Math.PI * (dimA + dimC) * 2.0 * (dimB + dimC);
  } else if (shape === 'Flat Sheet (L, W, T)') {
    if (!(dimB > 0) || !(dimC >= 0)) return null;
    baseMm2 = 2.0 * (dimA * dimB + dimA * dimC + dimB * dimC);
  } else if (shape === 'Wire / Chain (Ø, Length)') {
    if (!(dimB > 0)) return null;
    baseMm2 = Math.PI * dimA * dimB;
  } else {
    baseMm2 = Math.PI * dimA * dimA;
  }
  const adjMm2 = baseMm2 * complexityFactor;
  const cm2 = adjMm2 / 100.0;
  const dm2 = cm2 / 100.0;
  return makeRes({
    calcId: 'pl_surface_area',
    title: 'Surface Area Estimator',
    classification: 'Geometric Surface Estimate',
    primaryHeadline: `${fmt(cm2, 2)} cm² (${fmt(dm2, 4)} dm²)`,
    metrics: [
      ['Estimated Surface Area (cm²)', `${fmt(cm2, 2)} cm²`],
      ['Electroplating Area (dm²)', `${fmt(dm2, 4)} dm² (1 dm² = 100 cm²)`],
      ['Surface Area (mm²)', `${fmt(adjMm2, 1)} mm²`],
      ['Applied Complexity Factor', `×${fmt(complexityFactor, 2)}`],
    ],
    formulaUsed: 'Geometric surface area × user complexity factor (1 dm² = 100 cm² = 10,000 mm²)',
    assumptions: [`Shape: ${shape} with user-defined filigree/setting complexity factor ×${fmt(complexityFactor, 2)}.`],
    limitations: ['Intricate pavé galleries, chains, and openwork filigree have significantly larger true surface areas than smooth geometric solids.'],
    sourceRef: 'Surface Geometry for Electroplating',
  });
}

export function calcPlatingMaterialCost(areaCm2, thicknessUm, density, metalPricePerG, dragoutPct, currency = 'USD') {
  if (!(areaCm2 > 0) || !(thicknessUm > 0) || !(density > 0) || !(metalPricePerG >= 0) || !(dragoutPct >= 0 && dragoutPct <= 100.0)) return null;
  const filmMassG = areaCm2 * (thicknessUm * 1e-4) * density;
  const totalMetalUsedG = filmMassG * (1.0 + dragoutPct / 100.0);
  const cost = totalMetalUsedG * metalPricePerG;
  return makeRes({
    calcId: 'pl_material_cost',
    title: 'Theoretical Plating Material Cost Calculator',
    classification: 'Theoretical Material Cost Only',
    primaryHeadline: `${currency} ${fmt(cost, 3)} (${fmt(totalMetalUsedG * 1000.0, 2)} mg metal)`,
    metrics: [
      ['Theoretical Deposited Mass', `${fmt(filmMassG * 1000.0, 3)} mg`],
      [`Allowance for Drag-Out / Rack (+${fmt(dragoutPct, 0)}%)`, `${fmt(totalMetalUsedG * 1000.0, 3)} mg total`],
      ['Theoretical Metal Cost', `${currency} ${fmt(cost, 3)}`],
    ],
    formulaUsed: 'Cost = Area_cm² × Thickness_µm × 10⁻⁴ × ρ × (1 + DragOut%) × PricePerGram',
    assumptions: [`Uses user metal salt/bullion cost (${currency} ${fmt(metalPricePerG, 2)}/g) and drag-out loss (${fmt(dragoutPct, 0)}%).`],
    limitations: ['Excludes bath replenishment chemistry, electricity, surface prep, ultrasonic cleaning, waste treatment, and bench labor. Commercial rhodium salts cost substantially more per gram of Rh than spot metal.'],
    sourceRef: 'Electroplating Material Accounting',
  });
}

export function calcCurrentDensity(areaCm2, currentOrJ, solveForDensity) {
  if (!(areaCm2 > 0) || !(currentOrJ > 0)) return null;
  const areaDm2 = areaCm2 / 100.0;
  const currentA = solveForDensity ? currentOrJ : currentOrJ * areaDm2;
  const densityAdm2 = solveForDensity ? currentOrJ / areaDm2 : currentOrJ;
  const densityAsf = densityAdm2 * 9.290304;
  return makeRes({
    calcId: 'pl_current_density',
    title: 'Electroplating Current Density Calculator',
    classification: 'Exact Electrical Relation',
    primaryHeadline: solveForDensity ? `${fmt(densityAdm2, 2)} A/dm² (${fmt(densityAsf, 1)} ASF)` : `Set Rectifier to ${fmt(currentA, 3)} A`,
    metrics: [
      ['Current Density (A/dm²)', `${fmt(densityAdm2, 3)} A/dm²`],
      ['Current Density (A/ft² · ASF)', `${fmt(densityAsf, 2)} ASF`],
      ['Total DC Current (I)', `${fmt(currentA, 3)} A`],
      ['Immersed Cathode Area', `${fmt(areaCm2, 2)} cm² (${fmt(areaDm2, 4)} dm²)`],
    ],
    formulaUsed: 'J (A/dm²) = I (A) / Area (dm²); 1 dm² = 100 cm²; 1 A/dm² = 9.2903 ASF',
    assumptions: ['Uniform current distribution across immersed piece.'],
    limitations: ['Always follow the specific commercial plating solution manufacturer\'s datasheet for safe voltage/current density range. MineralAtlas does not supply chemical bath recipes.'],
    sourceRef: 'Electrochemical Engineering Standard',
  });
}

export function calcDepositionTime(areaCm2, thicknessUm, density, molarMass, valence, currentA, efficiencyPct) {
  if (!(areaCm2 > 0) || !(thicknessUm > 0) || !(density > 0) || !(molarMass > 0) || !Number.isInteger(valence) || valence < 1 || valence > 6 || !(currentA > 0) || !(efficiencyPct >= 1.0 && efficiencyPct <= 100.0)) return null;
  const massG = areaCm2 * (thicknessUm * 1e-4) * density;
  const eta = efficiencyPct / 100.0;
  const seconds = (massG * valence * FARADAY_C_PER_MOL) / (molarMass * currentA * eta);
  const minutes = seconds / 60.0;
  const eceMgPerC = (molarMass / (valence * FARADAY_C_PER_MOL)) * 1000.0;
  return makeRes({
    calcId: 'pl_deposition_time',
    title: 'Theoretical Electroplating Deposition Time',
    classification: "Faraday's Law of Electrolysis (Theoretical)",
    primaryHeadline: `${fmt(minutes, 2)} min (${fmt(seconds, 1)} s)`,
    metrics: [
      ['Theoretical Deposition Time', `${fmt(seconds, 1)} seconds (${fmt(minutes, 2)} minutes)`],
      ['Target Deposited Metal Mass', `${fmt(massG * 1000.0, 3)} mg`],
      ['Electrochemical Equivalent (ECE)', `${fmt(eceMgPerC, 4)} mg/C (M=${fmt(molarMass, 2)}, n=${valence})`],
      ['Cathode Current Efficiency (η)', `${fmt(efficiencyPct, 1)}% at ${fmt(currentA, 3)} A`],
    ],
    formulaUsed: 't = (m × n × F) / (M × I × η); F = 96,485.33212 C/mol',
    assumptions: [`Uniform current density, constant cathode efficiency (${fmt(efficiencyPct, 1)}%), valence n=${valence}.`],
    limitations: ['THEORETICAL CALCULATION ONLY — actual industrial plating time depends on bath temperature, agitation, metal concentration, throwing power, and piece geometry. Follow manufacturer datasheets; zero hazardous bath recipes are provided.'],
    sourceRef: "Faraday's Law · NIST CODATA F = 96,485.33212 C/mol · IUPAC",
    diagramType: 'PlatingFilm',
    diagramParamA: thicknessUm,
    diagramLabel: `${fmt(thicknessUm, 2)} µm in ~${fmt(minutes, 1)} min`,
  });
}

export function filterAlloys(query = '', family = 'All') {
  const norm = normalizeText(query);
  return PRECIOUS_METALS_DATASET.alloys.filter(a =>
    (family === 'All' || !family || a.family.toLowerCase() === family.toLowerCase()) &&
    (!norm || normalizeText(`${a.name} ${a.family} ${a.composition} ${a.properties} ${a.testing} ${Math.trunc(a.fineness)} ${Math.trunc(a.karat)}k`).includes(norm))
  );
}
