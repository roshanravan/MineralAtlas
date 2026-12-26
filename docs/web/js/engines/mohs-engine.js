/**
 * MineralAtlas Web — Mohs & Knoop Hardness Reference Engine
 * Exact read-only port of `MOHS_KNOOP_TABLE` (`ScientificEnhancementsEngine.kt`)
 * and `MohsTool` (`ToolkitReferences.kt`) from MineralAtlas Android v1.8.2 (Build 64).
 *
 * Zero DOM dependencies. Pure ES module.
 */

export const MOHS_PRINCIPLES_NOTE =
  'Mohs is an ordinal scratch-resistance scale. The gap between neighboring numbers varies. ' +
  'Toughness describes resistance to breaking. Durability also depends on heat, light and chemicals.';

export const MOHS_OBJECTS_NOTE =
  'Approximate objects · fingernail 2½, copper 3, ordinary glass about 5½. Objects vary in composition.';

export const MOHS_SAFETY_WARNING =
  'Scratch testing can permanently damage specimens. Avoid it on polished, mounted, valuable, fragile or hazardous material.';

export const MOHS_KNOOP_TABLE = [
  { mohs: 1, mineral: 'Talc', formula: 'Mg₃Si₄O₁₀(OH)₂', knoopLabel: '~1–12', knoopMid: 6, durabilityNote: 'Fingernail (~2.5) easily scratches; extreme care required.', wearTier: 'Collector Only' },
  { mohs: 2, mineral: 'Gypsum', formula: 'CaSO₄·2H₂O', knoopLabel: '~32', knoopMid: 32, durabilityNote: 'Scratched by fingernail; pearl/amber/ivory fall near 2.5–4.', wearTier: 'Collector Only' },
  { mohs: 3, mineral: 'Calcite', formula: 'CaCO₃', knoopLabel: '~135', knoopMid: 135, durabilityNote: 'Scratched by copper coin (~3); strong 3-direction cleavage.', wearTier: 'Collector Only' },
  { mohs: 4, mineral: 'Fluorite', formula: 'CaF₂', knoopLabel: '~163', knoopMid: 163, durabilityNote: 'Fragile 4-direction octahedral cleavage; unsuitable for rings.', wearTier: 'Occasional Pendant' },
  { mohs: 5, mineral: 'Apatite', formula: 'Ca₅(PO₄)₃(F,Cl,OH)', knoopLabel: '~430', knoopMid: 430, durabilityNote: 'Near window glass (~5.5); pendant/earring wear only.', wearTier: 'Pendant / Earrings' },
  { mohs: 6, mineral: 'Orthoclase', formula: 'KAlSi₃O₈', knoopLabel: '~560', knoopMid: 560, durabilityNote: 'Scratched by airborne quartz dust (Mohs 7).', wearTier: 'Protective Setting' },
  { mohs: 7, mineral: 'Quartz', formula: 'SiO₂', knoopLabel: '~820', knoopMid: 820, durabilityNote: 'Benchmark everyday abrasion threshold (household dust = quartz).', wearTier: 'Everyday (Careful)' },
  { mohs: 8, mineral: 'Topaz', formula: 'Al₂SiO₄(F,OH)₂', knoopLabel: '~1,340', knoopMid: 1340, durabilityNote: 'High scratch resistance, but basal cleavage lowers toughness.', wearTier: 'Everyday (Protect Cleavage)' },
  { mohs: 9, mineral: 'Corundum', formula: 'Al₂O₃', knoopLabel: '~1,800–2,000', knoopMid: 1900, durabilityNote: '2.2×–2.4× Knoop jump above Quartz; excellent everyday durability.', wearTier: 'Excellent Everyday' },
  { mohs: 10, mineral: 'Diamond', formula: 'C', knoopLabel: '~7,000–8,000', knoopMid: 7500, durabilityNote: '~4× Knoop jump above Corundum; directional cleavage still requires protection.', wearTier: 'Maximum Scratch Resistance' },
];

export const EVERYDAY_BENCHMARKS = [
  { id: 'fingernail', label: 'Human Fingernail', mohs: 2.5, knoopMid: 65, note: 'Scratches Gypsum (2) and Talc (1); cannot scratch Calcite (3).' },
  { id: 'copper', label: 'Copper Coin / Wire', mohs: 3.0, knoopMid: 135, note: 'Near Calcite (3); varies with alloy composition.' },
  { id: 'steel_knife', label: 'Carbon Steel Blade', mohs: 5.5, knoopMid: 495, note: 'Scratches Apatite (5); does not scratch Orthoclase (6) or Quartz (7).' },
  { id: 'window_glass', label: 'Ordinary Window Glass', mohs: 5.5, knoopMid: 500, note: 'Approximate benchmark near 5.5; varies by glass formulation.' },
  { id: 'quartz_dust', label: 'Household Airborne Quartz Dust', mohs: 7.0, knoopMid: 820, note: 'Primary cause of gradual polish dulling on gems below Mohs 7.' },
  { id: 'carbide', label: 'Tungsten Carbide / Emery', mohs: 9.0, knoopMid: 1900, note: 'Comparable to Corundum (9); only Diamond exceeds it markedly.' },
];

export const ANISOTROPY_NOTES = [
  { gem: 'Kyanite', detail: 'Extreme directional hardness anisotropy: Mohs 4.5–5 parallel to crystal length vs. 6.5–7 perpendicular.' },
  { gem: 'Diamond', detail: 'Hardest known natural mineral (Knoop ~7,000–8,000), yet exhibits perfect octahedral {111} cleavage and directional polishing hardness.' },
  { gem: 'Topaz', detail: 'Mohs 8 scratch resistance, but perfect basal {001} cleavage makes sharp blows hazardous during setting or wear.' },
  { gem: 'Jadeite / Nephrite', detail: 'Mohs 6–7 scratch hardness, yet interlocking fibrous microstructure produces exceptional toughness against fracture.' },
];

export function getAllComparableItems() {
  return [
    ...MOHS_KNOOP_TABLE.map(r => ({
      id: `mohs-${r.mohs}`,
      label: `Mohs ${r.mohs} · ${r.mineral}`,
      mohs: r.mohs,
      knoopMid: r.knoopMid,
      knoopLabel: r.knoopLabel,
      note: r.durabilityNote,
    })),
    ...EVERYDAY_BENCHMARKS.map(b => ({
      id: `obj-${b.id}`,
      label: `${b.label} (~${b.mohs})`,
      mohs: b.mohs,
      knoopMid: b.knoopMid,
      knoopLabel: `~${b.knoopMid}`,
      note: b.note,
    })),
  ];
}

export function compareHardness(itemA, itemB) {
  if (!itemA || !itemB) return null;
  const diff = itemA.mohs - itemB.mohs;
  const ratio = itemA.knoopMid >= itemB.knoopMid
    ? itemA.knoopMid / Math.max(1, itemB.knoopMid)
    : itemB.knoopMid / Math.max(1, itemA.knoopMid);

  let outcome;
  if (Math.abs(diff) < 1e-6) {
    outcome = `${itemA.label} and ${itemB.label} share comparable Mohs scratch resistance (~${itemA.mohs}) and may mutually abrade one another.`;
  } else if (diff > 0) {
    outcome = `${itemA.label} (Mohs ${itemA.mohs}) is harder and can scratch ${itemB.label} (Mohs ${itemB.mohs}).`;
  } else {
    outcome = `${itemB.label} (Mohs ${itemB.mohs}) is harder and can scratch ${itemA.label} (Mohs ${itemA.mohs}).`;
  }

  return {
    itemA,
    itemB,
    mohsDelta: Math.abs(diff),
    knoopRatio: ratio,
    harder: diff > 0 ? itemA : diff < 0 ? itemB : null,
    outcome,
  };
}
