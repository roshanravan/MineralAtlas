/**
 * MineralAtlas Web — Birthstones, Anniversaries, Gemstone Traditions & Gift Finder Engine
 * Exact read-only port of `BirthstonesTraditionsEngine.kt` (MineralAtlas Android v1.8.2 Build 64).
 *
 * Strictly separates modern jewelry trade conventions (JA, AGTA, GIA, NAJ, JJA) from
 * historical, regional, zodiac, planetary, seasonal, day-of-week, and cultural folklore.
 *
 * Zero DOM dependencies. Pure ES module.
 */

import { BIRTHSTONES_TRADITIONS_DATASET } from './wave5-data.js';

export { BIRTHSTONES_TRADITIONS_DATASET };

export const GIFT_DURABILITY_FILTERS = [
  { id: 'Any', label: 'Any Durability' },
  { id: 'HighEveryday', label: 'High Everyday (Mohs 7.5–10)' },
  { id: 'ProtectiveOccasional', label: 'Protective / Occasional' },
];

const MONTH_NAMES = [
  'January', 'February', 'March', 'April', 'May', 'June',
  'July', 'August', 'September', 'October', 'November', 'December',
];

export function maxDaysInMonth(month) {
  if (month === 2) return 29;
  if ([4, 6, 9, 11].includes(month)) return 30;
  return 31;
}

export function validateMonthDay(month, day) {
  if (day === null || day === undefined || day === '') return null;
  const d = Number(day);
  if (!Number.isInteger(d)) return 'Enter a whole calendar day number.';
  const maxDay = maxDaysInMonth(month);
  const monthName = MONTH_NAMES[Math.min(11, Math.max(0, month - 1))] || 'This month';
  if (d < 1) return 'Enter a calendar day starting at 1.';
  if (d > maxDay && month === 2) {
    return `${monthName} has up to 29 days (enter 1–29; Feb 29 is valid for leap-year birthdays).`;
  }
  if (d > maxDay) return `${monthName} has ${maxDay} days (enter 1–${maxDay}).`;
  return null;
}

export function resolveZodiacSignName(month, day) {
  const m = Math.min(12, Math.max(1, Number(month) || 1));
  const d = Math.min(maxDaysInMonth(m), Math.max(1, Number(day) || 1));
  switch (m) {
    case 1: return d <= 19 ? 'Capricorn' : 'Aquarius';
    case 2: return d <= 18 ? 'Aquarius' : 'Pisces';
    case 3: return d <= 20 ? 'Pisces' : 'Aries';
    case 4: return d <= 19 ? 'Aries' : 'Taurus';
    case 5: return d <= 20 ? 'Taurus' : 'Gemini';
    case 6: return d <= 21 ? 'Gemini' : 'Cancer';
    case 7: return d <= 22 ? 'Cancer' : 'Leo';
    case 8: return d <= 22 ? 'Leo' : 'Virgo';
    case 9: return d <= 22 ? 'Virgo' : 'Libra';
    case 10: return d <= 22 ? 'Libra' : 'Scorpio';
    case 11: return d <= 21 ? 'Scorpio' : 'Sagittarius';
    default: return d <= 21 ? 'Sagittarius' : 'Capricorn';
  }
}

export function findBirthstoneByMonth(monthNumber, dataset = BIRTHSTONES_TRADITIONS_DATASET) {
  return dataset.monthBirthstones.find(m => m.monthNumber === Number(monthNumber)) || null;
}

export function findZodiacByDate(month, day, dataset = BIRTHSTONES_TRADITIONS_DATASET) {
  if (validateMonthDay(month, day) !== null) return null;
  const sign = resolveZodiacSignName(month, day).toLowerCase();
  return dataset.zodiacGems.find(z => z.sign.toLowerCase() === sign) || null;
}

export function findSeasonByMonth(month, dataset = BIRTHSTONES_TRADITIONS_DATASET) {
  const m = Math.min(12, Math.max(1, Number(month) || 1));
  const season = [3, 4, 5].includes(m) ? 'Spring' : [6, 7, 8].includes(m) ? 'Summer' : [9, 10, 11].includes(m) ? 'Autumn' : 'Winter';
  return dataset.seasonalGems.find(s => s.season.toLowerCase() === season.toLowerCase()) || null;
}

export function findDayOfWeek(dayName, dataset = BIRTHSTONES_TRADITIONS_DATASET) {
  const low = String(dayName ?? '').trim().toLowerCase();
  return dataset.daysOfWeek.find(d => d.day.toLowerCase() === low) || null;
}

export function findAnniversaryByYear(year, dataset = BIRTHSTONES_TRADITIONS_DATASET) {
  const sorted = [...dataset.weddingAnniversaries].sort((a, b) => a.year - b.year);
  const clamped = Math.max(1, Math.round(Number(year) || 1));
  const exact = sorted.find(a => a.year === clamped) || null;
  if (exact) {
    return {
      requestedYear: clamped,
      exact,
      nearestPrevious: exact,
      nearestNext: sorted.find(a => a.year > clamped) || null,
      summaryNote: `Official milestone match: ${exact.label} (${exact.gemstone} · ${exact.preciousMetal}).`,
    };
  }
  const prev = [...sorted].reverse().find(a => a.year < clamped) || null;
  const next = sorted.find(a => a.year > clamped) || null;
  let summaryNote = `Year ${clamped} does not have a separate canonical JA/AGTA milestone entry beyond annual years 1–20 and 5-year jubilees.`;
  if (prev && next) {
    summaryNote += ` Closest milestones: ${prev.label} (${prev.gemstone}) and upcoming ${next.label} (${next.gemstone}).`;
  } else if (prev) {
    summaryNote += ` Highest standard milestone: ${prev.label} (${prev.gemstone}).`;
  }
  return { requestedYear: clamped, exact: null, nearestPrevious: prev, nearestNext: next, summaryNote };
}

export function isHighEverydayDurability(durability) {
  const d = String(durability ?? '').toLowerCase();
  return d.includes('very high') || d.startsWith('high') || d === 'good';
}

export function recommendGifts(
  {
    occasionId,
    birthMonth = null,
    anniversaryYear = null,
    durabilityFilter = 'Any',
    colorQuery = '',
    metalQuery = '',
  } = {},
  dataset = BIRTHSTONES_TRADITIONS_DATASET,
) {
  const occasion = dataset.giftOccasions.find(o => o.id === occasionId) || dataset.giftOccasions[0];
  if (!occasion) return [];

  const gemCatalog = new Map();
  for (const m of dataset.monthBirthstones) {
    for (const g of m.modern) {
      if (!gemCatalog.has(g.gemEncyclopediaId)) gemCatalog.set(g.gemEncyclopediaId, { gem: g, care: m.careGuidance });
    }
  }

  const monthEntry = birthMonth ? findBirthstoneByMonth(birthMonth, dataset) : null;
  const annivResult = anniversaryYear ? findAnniversaryByYear(anniversaryYear, dataset) : null;
  const annivEntry = annivResult ? (annivResult.exact || annivResult.nearestNext || annivResult.nearestPrevious) : null;

  const colorQ = String(colorQuery ?? '').trim().toLowerCase();
  const metalQ = String(metalQuery ?? '').trim().toLowerCase();

  const candidates = [];
  for (const [gemId, { gem, care }] of gemCatalog.entries()) {
    const isHigh = isHighEverydayDurability(gem.durability);
    if (durabilityFilter === 'HighEveryday' && !isHigh) continue;
    if (durabilityFilter === 'ProtectiveOccasional' && isHigh) continue;

    if (colorQ && !`${gem.color} ${gem.name}`.toLowerCase().includes(colorQ)) continue;

    let score = 0;
    const reasons = [];

    const matchesOccasion = occasion.recommendedGems.some(r =>
      gem.name.toLowerCase().includes(r.toLowerCase()) || r.toLowerCase().includes(gem.name.toLowerCase())
    );
    if (matchesOccasion) {
      score += 40;
      reasons.push(`Matches ${occasion.occasion}`);
    }
    if (monthEntry && monthEntry.modern.some(mg => mg.gemEncyclopediaId === gemId)) {
      score += 55;
      reasons.push(`${monthEntry.month} Modern Birthstone`);
    }
    if (annivEntry && (annivEntry.gemEncyclopediaId === gemId || annivEntry.gemstone.toLowerCase().includes(gem.name.toLowerCase()))) {
      score += 55;
      reasons.push(`${annivEntry.label} Gemstone`);
    }
    if (colorQ) {
      score += 20;
      reasons.push(`Matches color '${colorQuery}'`);
    }

    const metalsRaw = [...(annivEntry ? [annivEntry.preciousMetal] : []), ...occasion.recommendedMetals];
    const metals = [...new Set(metalsRaw)];

    let filteredMetals = metals;
    if (metalQ) {
      filteredMetals = metals.filter(m => m.toLowerCase().includes(metalQ));
      if (!filteredMetals.length) continue;
      score += 15;
      reasons.push(`Pairs with ${metalQuery}`);
    }

    if (score === 0 && !birthMonth && !anniversaryYear && !colorQ && !metalQ) continue;
    if (score === 0) {
      score = 10;
      reasons.push('Compatible durability & metal pairing');
    }
    if ((occasion.id === 'occ_engagement' || occasion.id === 'occ_everyday') && isHigh) {
      score += 15;
    }

    let careAlert;
    if (/delicate/i.test(gem.durability)) {
      careAlert = `Delicate (Mohs ${gem.mohs}) — best for pendants/earrings; never ultrasonic or steam.`;
    } else if (/occasional/i.test(gem.durability)) {
      careAlert = `Protective setting advised (Mohs ${gem.mohs}) — bezel/halo shields edges; warm soapy water only.`;
    } else if (/cleavage/i.test(gem.durability)) {
      careAlert = `Cleavage caution (Mohs ${gem.mohs}) — avoid sharp impacts, ultrasonic, and steam.`;
    } else {
      careAlert = `Durable choice (Mohs ${gem.mohs}). ${care}`;
    }

    candidates.push({
      gemstoneName: gem.name,
      gemEncyclopediaId: gem.gemEncyclopediaId,
      mohs: gem.mohs,
      durability: gem.durability,
      color: gem.color,
      matchReason: reasons.join(' · '),
      recommendedMetals: filteredMetals.slice(0, 3),
      suggestedStyles: occasion.suggestedStyles.slice(0, 3),
      careAlert,
      score,
    });
  }

  return candidates.sort((a, b) => (b.score - a.score) || a.gemstoneName.localeCompare(b.gemstoneName));
}

export function searchAllTraditions(rawQuery, dataset = BIRTHSTONES_TRADITIONS_DATASET) {
  const q = String(rawQuery ?? '').trim().toLowerCase();
  if (!q) return [];
  const stripped = q.replace(/(st|nd|rd|th)$/, '');
  const yearQuery = /^\d+$/.test(stripped) ? Number(stripped) : null;
  const hits = [];

  for (const m of dataset.monthBirthstones) {
    const hay = `${m.month} ${m.season} ${m.colorTheme} ${m.modern.map(g => `${g.name} ${g.color}`).join(' ')} ${m.traditional.join(' ')} ${Object.entries(m.regionalVariations || {}).map(([k, v]) => `${k} ${v}`).join(' ')} ${(m.zodiacOverlap || []).join(' ')} ${m.symbolism} ${m.historicalNotes}`.toLowerCase();
    if (hay.includes(q) || yearQuery === m.monthNumber) {
      hits.push({ category: 'Birthstone', title: `${m.month} Birthstones`, subtitle: `${m.modern.map(g => g.name).join(', ')} · Traditional: ${m.traditional.join(', ')}`, monthNumber: m.monthNumber });
    }
  }
  for (const a of dataset.weddingAnniversaries) {
    const hay = `${a.year} ${a.label} ${a.gemstone} ${a.preciousMetal} ${a.traditionalGift} ${a.modernGift} ${a.colorTheme} ${a.notes}`.toLowerCase();
    if (hay.includes(q) || (yearQuery !== null && a.year === yearQuery)) {
      hits.push({ category: 'Anniversary', title: a.label, subtitle: `${a.gemstone} · Metal: ${a.preciousMetal} · Traditional: ${a.traditionalGift}`, anniversaryYear: a.year });
    }
  }
  for (const z of dataset.zodiacGems) {
    const hay = `${z.sign} ${z.dates} ${z.element} ${z.traditionalGems.join(' ')} ${z.modernGems.join(' ')} ${z.historicalNote}`.toLowerCase();
    if (hay.includes(q)) {
      hits.push({ category: 'Zodiac', title: `${z.sign} (${z.dates})`, subtitle: `Traditional: ${z.traditionalGems.join(', ')} · Modern: ${z.modernGems.join(', ')}` });
    }
  }
  for (const s of dataset.seasonalGems) {
    const hay = `${s.season} ${s.months} ${s.traditionalGems.join(' ')} ${s.historicalSummary}`.toLowerCase();
    if (hay.includes(q)) {
      hits.push({ category: 'Season', title: `${s.season} (${s.months})`, subtitle: s.traditionalGems.join(', ') });
    }
  }
  for (const p of dataset.planetaryTraditions) {
    const hay = `${p.body} ${p.tradition} ${p.gemstone} ${p.historicalContext}`.toLowerCase();
    if (hay.includes(q)) {
      hits.push({ category: 'Planetary / Navaratna', title: `${p.body} — ${p.gemstone}`, subtitle: p.tradition });
    }
  }
  for (const d of dataset.daysOfWeek) {
    const hay = `${d.day} ${d.planetaryRoot} ${d.gemstones.join(' ')} ${d.historicalNote}`.toLowerCase();
    if (hay.includes(q)) {
      hits.push({ category: 'Day of Week', title: `${d.day} (${d.planetaryRoot})`, subtitle: d.gemstones.join(', ') });
    }
  }
  for (const s of dataset.historicalSymbolism) {
    const hay = `${s.gemstone} ${s.etymology} ${s.historicalThemes} ${s.culturalOrigins} ${s.scientificDistinction}`.toLowerCase();
    if (hay.includes(q)) {
      hits.push({ category: 'Historical Symbolism', title: `${s.gemstone} Symbolism`, subtitle: s.historicalThemes });
    }
  }
  for (const c of dataset.culturalTraditions) {
    const hay = `${c.title} ${c.regionPeriod} ${c.summary}`.toLowerCase();
    if (hay.includes(q)) {
      hits.push({ category: 'Cultural Tradition', title: c.title, subtitle: c.regionPeriod });
    }
  }
  for (const o of dataset.giftOccasions) {
    const hay = `${o.occasion} ${o.summary} ${o.recommendedGems.join(' ')} ${o.recommendedMetals.join(' ')} ${o.suggestedStyles.join(' ')}`.toLowerCase();
    if (hay.includes(q)) {
      hits.push({ category: 'Gift Occasion', title: `Gift Guide: ${o.occasion}`, subtitle: o.recommendedGems.slice(0, 5).join(', '), occasionId: o.id });
    }
  }
  return hits;
}
