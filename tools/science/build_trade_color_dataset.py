#!/usr/bin/env python3
"""
Deterministic builder for MineralAtlas v0.7.5 Gemstone Trade Color Terminology Atlas.

Grounded in Farshid Roshanravan's original publication:
  "Distinguishing the Extraordinary: Trade Color Terms in Gemstones – Origins, Laboratory Criteria, and Ethical Debates"
  (https://github.com/roshanravan/Gemstone-Color-Terms)
supplemented with verified factual laboratory policies (SSEF 2017, SSEF/Gübelin 2015, GRS 2015, GIA, AGL, LMHC 2004–2025, CIBJO).

Non-negotiable scientific guardrails:
  - Never assigns trade color terms from RGB, HSV, or HSL values.
  - Never implies geographic origin merely from a color description.
  - Explicitly distinguishes commercial usage, scientific description, historical usage,
    laboratory criteria, geographic associations, origin limitations, treatments, and lab-vs-trade differences.
"""

from __future__ import annotations

import argparse
import datetime
import json
import pathlib
import sqlite3
from typing import Any


SOURCES = [
    {"id": "roshanravan_gct", "title": "Distinguishing the Extraordinary: Trade Color Terms in Gemstones", "author": "Farshid Roshanravan", "year": "2025", "tier": "owner_original"},
    {"id": "ssef_ggl_2015", "title": "Harmonization of Pigeon Blood Ruby & Royal Blue Sapphire Criteria", "author": "SSEF & Gübelin Gem Lab", "year": "2015", "tier": "lab_policy"},
    {"id": "ssef_2017", "title": "SSEF Criteria for Pigeon Blood & Royal Blue Colour Terms", "author": "SSEF Swiss Gemmological Institute", "year": "2017", "tier": "lab_policy"},
    {"id": "grs_2015", "title": "The Making of a Brand: GRS-Type Pigeon's Blood", "author": "GRS GemResearch Swisslab", "year": "2015", "tier": "lab_policy"},
    {"id": "lmhc_2025", "title": "LMHC Information Sheets (#4 Padparadscha, #6 Paraíba, 2025 Updates)", "author": "Laboratory Manual Harmonisation Committee", "year": "2004–2025", "tier": "international_standard"},
    {"id": "cibjo", "title": "CIBJO Gemstone & Pearl Blue Books", "author": "CIBJO — The World Jewellery Confederation", "year": "2020–2021", "tier": "international_standard"},
    {"id": "gia_gg", "title": "Gems & Gemology Monographs (Kashmir, Padparadscha, Paraíba, Colored Diamonds)", "author": "GIA", "year": "1983–2025", "tier": "peer_reviewed"},
]

LAB_POLICY_PROFILES = [
    {
        "lab": "SSEF & Gübelin",
        "stance": "Strict & Harmonized (since 2015)",
        "unheatedRequired": "Yes — strictly requires NO indications of heating for Pigeon's Blood and Royal Blue.",
        "originRule": "Color callout evaluated independently from geographic origin; Kashmir remains an origin determination only.",
        "notes": "Requires strong red UV fluorescence for Pigeon's Blood ruby; very conservative masterstone boundaries.",
    },
    {
        "lab": "GIA",
        "stance": "Conservative / Auxiliary Comment",
        "unheatedRequired": "Color callouts (e.g., Pigeon's Blood, Royal Blue) issued only for natural top-color gems without foreign residue; treatment disclosed separately.",
        "originRule": "Explicitly separates trade color callout from geographic origin report.",
        "notes": "Historically avoided poetic trade terms; now uses select defined terms strictly as supplementary comments.",
    },
    {
        "lab": "GRS",
        "stance": "Inclusive / Pioneered GRS-Type Callouts",
        "unheatedRequired": "Allows standard heat-treated rubies/sapphires with separate treatment disclosure (distinguishing unheated vs. heated).",
        "originRule": "Applies color-driven 'GRS-type' designations across multiple geographic origins (e.g., Myanmar & Mozambique).",
        "notes": "Broadened commercial adoption across trade markets while prompting industry debates over exclusivity.",
    },
    {
        "lab": "AGL",
        "stance": "Objective / Avoids Poetic Trade Labels",
        "unheatedRequired": "Focuses on transparent numeric/descriptive color grading and explicit clarity/heat enhancement stability codes.",
        "originRule": "Origin determination reported independently on Prestige/Origin reports.",
        "notes": "Historically refrains from printing poetic nicknames on standard certificates (sometimes offering separate explanatory letters).",
    },
    {
        "lab": "LMHC & CIBJO",
        "stance": "Partial International Harmonization",
        "unheatedRequired": "Strictly excludes beryllium diffusion from Padparadscha (IS #4) and B/C polymer/dye from Imperial Jade.",
        "originRule": "Explicitly defines Padparadscha (IS #4) and Paraíba (IS #6) as variety/color-composition terms, NOT geographic origins.",
        "notes": "No universal international numerical boundary yet harmonized for 'Pigeon's Blood', 'Royal Blue', or 'Jedi'.",
    },
]

TERMS: list[dict[str, Any]] = [
    {
        "id": "pigeon_blood",
        "term": "Pigeon's Blood",
        "gemstoneSpecies": "Ruby (Corundum)",
        "standardizationStatus": "Strict Lab Callout (Divergent Criteria)",
        "commercialUsage": "Pinnacle commercial designation commanding substantial auction and wholesale premiums for top vivid red rubies.",
        "scientificDescription": "Pure, intensely saturated vivid red to very slightly purplish-red corundum (Cr3+ chromophore with ultra-low Fe quenching) exhibiting strong red LWUV fluorescence that adds face-up inner glow.",
        "historicalUsage": "Rooted in the Burmese expression 'ko-twe' ('pigeon's blood') describing finest Mogok marble-hosted rubies.",
        "labCriteria": {
            "SSEF & Gübelin": "Harmonized 2015: vivid red within masterstone range, strong red UV fluorescence, strictly UNHEATED.",
            "GIA": "Supplementary comment callout independent of origin; natural vivid red without foreign filler/residue.",
            "GRS": "'GRS-type Pigeon's Blood' applies to both unheated and conventionally heated vivid red rubies (disclosed separately) from Myanmar, Mozambique, etc.",
            "AGL": "Generally avoids poetic trade callouts on standard reports.",
        },
        "geographicAssociations": "Historically Mogok (Myanmar/Burma); modern qualifying stones also originate from Mozambique, Vietnam, Tajikistan, and Madagascar.",
        "originLimitations": "Color appearance or a 'Pigeon's Blood' callout NEVER proves Burmese origin. Geographic provenance requires independent inclusion, trace-element (LA-ICP-MS), and spectroscopic analysis.",
        "treatmentConsiderations": "SSEF & Gübelin strictly disqualify heated stones; lead-glass filling, flux-healing with significant residue, and beryllium diffusion disqualify the term across all major laboratories.",
        "labVsTradeDifferences": "Dealers often apply 'Pigeon's Blood' broadly to any bright red ruby, whereas top labs enforce narrow tone/saturation/fluorescence windows and divergent heating rules.",
        "canonicalLinkType": "ColorReference",
        "canonicalLinkId": "Ruby",
        "sourceIds": ["roshanravan_gct", "ssef_ggl_2015", "ssef_2017", "grs_2015"],
    },
    {
        "id": "royal_blue",
        "term": "Royal Blue",
        "gemstoneSpecies": "Blue Sapphire (Corundum)",
        "standardizationStatus": "Strict Lab Callout (Divergent Criteria)",
        "commercialUsage": "High-prestige trade designation for deeply saturated, rich velvety blue sapphires prized in fine jewelry.",
        "scientificDescription": "Medium-dark to dark, richly saturated pure blue to slightly violetish-blue corundum colored by Fe2+–Ti4+ intervalence charge transfer, with minimal gray or green secondary modifiers.",
        "historicalUsage": "Traditionally linked with historic royal jewels and finest Burmese (Mogok) and Sri Lankan sapphires.",
        "labCriteria": {
            "SSEF & Gübelin": "Harmonized 2015: narrow vivid deep-blue window; unheated required at SSEF/Gübelin.",
            "GIA": "Auxiliary color callout independent of geographic origin.",
            "GRS": "Used for vivid deep blue sapphires across origins (both unheated and heated disclosed separately).",
            "AGL": "Reports descriptive hue/tone/saturation rather than poetic trade nicknames.",
        },
        "geographicAssociations": "Historically Myanmar (Burma), Sri Lanka (Ceylon), Kashmir, and Madagascar.",
        "originLimitations": "'Royal Blue' describes face-up color only and NEVER implies Burmese or Kashmir origin.",
        "treatmentConsiderations": "Major labs diverge on whether standard thermal enhancement is permitted; titanium/beryllium lattice diffusion strictly disqualifies the designation.",
        "labVsTradeDifferences": "Commercial trade frequently blurs dark navy or over-dark basaltic sapphires into 'Royal Blue', whereas labs require high chroma without excessive extinction.",
        "canonicalLinkType": "ColorReference",
        "canonicalLinkId": "Sapphire",
        "sourceIds": ["roshanravan_gct", "ssef_ggl_2015", "ssef_2017"],
    },
    {
        "id": "cornflower_blue",
        "term": "Cornflower Blue",
        "gemstoneSpecies": "Blue Sapphire (Corundum)",
        "standardizationStatus": "Lab Callout (Non-Uniform)",
        "commercialUsage": "Evocative trade term for luminous, medium-toned velvety pure blue sapphires without overly dark extinction.",
        "scientificDescription": "Medium to medium-strong vivid pure blue (occasionally very slightly violetish-blue) corundum combining crisp brightness with fine microscopic light scattering.",
        "historicalUsage": "Compared classically to Centaurea cyanus petals; historically intertwined with fine Kashmir and bright Ceylon sapphires.",
        "labCriteria": {
            "SSEF & Gübelin": "Used selectively (distinct lighter, velvety lane compared to deeper Royal Blue).",
            "GRS": "Issues 'Cornflower Blue' color callouts for bright velvety blue sapphires across origins.",
            "GIA": "Descriptive trade benchmark; not a mandatory primary grade.",
        },
        "geographicAssociations": "Traditionally Kashmir and Sri Lanka; also Madagascar and Montana.",
        "originLimitations": "Bright velvety cornflower blue does NOT prove Kashmir or Sri Lankan origin.",
        "treatmentConsiderations": "Diffusion or fracture filling disqualifies; verify heat-treatment status independently.",
        "labVsTradeDifferences": "Trade boundaries between 'Cornflower Blue' and 'Royal Blue' overlap heavily depending on lighting temperature (daylight vs. incandescent).",
        "canonicalLinkType": "ColorReference",
        "canonicalLinkId": "Sapphire",
        "sourceIds": ["roshanravan_gct", "gia_gg"],
    },
    {
        "id": "kashmir_blue",
        "term": "Kashmir Blue",
        "gemstoneSpecies": "Blue Sapphire (Corundum)",
        "standardizationStatus": "Geographic Origin Only (Not Color-Only)",
        "commercialUsage": "Legendary benchmark term — legitimately a geographic origin designation, frequently misused commercially as a color-only shorthand.",
        "scientificDescription": "Velvety, slightly sleepy vivid medium-dark blue resulting from ultra-fine exsolved silk/cloud bands scattering light evenly across the stone.",
        "historicalUsage": "Originated from the 1881 high-altitude Paddar Valley discovery in Jammu & Kashmir, India (largely exhausted within decades).",
        "labCriteria": {
            "All Major Labs": "'Kashmir' is strictly a GEOGRAPHIC ORIGIN determination requiring diagnostic inclusion suites, milky zoning, and LA-ICP-MS trace chemistry — NEVER granted on color alone.",
            "CIBJO & LMHC": "Using 'Kashmir' to describe the color of a Madagascar or Sri Lankan sapphire is considered misleading trade practice.",
        },
        "geographicAssociations": "Paddar Valley, Jammu & Kashmir (India).",
        "originLimitations": "NEVER assign 'Kashmir' from color or velvety appearance alone — fine Madagascar and Sri Lankan sapphires can closely mimic the visual effect.",
        "treatmentConsiderations": "Classic antique Kashmir sapphires are predominantly unheated; high-temperature heating dissolves characteristic fine clouds.",
        "labVsTradeDifferences": "Informal trade slang ('Kashmir-like blue') conflicts sharply with laboratory & CIBJO ethical disclosure standards.",
        "canonicalLinkType": "ColorReference",
        "canonicalLinkId": "Sapphire",
        "sourceIds": ["roshanravan_gct", "gia_gg", "cibjo"],
    },
    {
        "id": "padparadscha",
        "term": "Padparadscha",
        "gemstoneSpecies": "Pinkish-Orange Sapphire (Corundum)",
        "standardizationStatus": "Harmonized by LMHC (IS #4)",
        "commercialUsage": "Prized collector variety name for delicate lotus-blossom pinkish-orange to orangy-pink sapphires.",
        "scientificDescription": "Delicate pastel to medium-vivid blend of pink (Cr3+) and orange (Fe3+ / trapped-hole color centers) free of strong brown or gray masking.",
        "historicalUsage": "Derived from Sinhalese 'padmaraga' ('lotus blossom'), traditionally mined in Sri Lanka.",
        "labCriteria": {
            "LMHC (IS #4)": "Harmonized definition (2011+): delicate pink-orange blend, natural color, excluding beryllium diffusion and unstable irradiation-induced orange.",
            "GIA / SSEF / Gübelin": "Require photochromic color-stability (fade) testing in addition to Be-diffusion screening (LA-ICP-MS).",
        },
        "geographicAssociations": "Historically Sri Lanka; also Madagascar, Tanzania (Tunduru), and Vietnam.",
        "originLimitations": "LMHC explicitly defines Padparadscha as a color variety independent of geographic origin — it does NOT imply Sri Lankan provenance.",
        "treatmentConsiderations": "Beryllium lattice diffusion strictly disqualifies the Padparadscha variety name across all LMHC labs; unstable orange color centers must be fade-tested.",
        "labVsTradeDifferences": "Dealers sometimes debate deeper salmon or brownish-orange stones that labs reject as 'orangy pink' or 'pinkish orange' rather than Padparadscha.",
        "canonicalLinkType": "ColorReference",
        "canonicalLinkId": "Sapphire",
        "sourceIds": ["roshanravan_gct", "lmhc_2025", "gia_gg"],
    },
    {
        "id": "paraiba",
        "term": "Paraíba",
        "gemstoneSpecies": "Cuprian Elbaite / Liddicoatite Tourmaline",
        "standardizationStatus": "Harmonized by LMHC (IS #6)",
        "commercialUsage": "Premier neon-blue/green tourmaline variety name commanding dramatic price differentials over standard indicolite.",
        "scientificDescription": "Vivid electric blue, greenish-blue, turquoise, or violetish-blue tourmaline whose color is driven by Cu2+ (copper) and Mn2+/Mn3+ absorption bands.",
        "historicalUsage": "Discovered 1989 at São José da Batalha, Paraíba State, Brazil; later found in Rio Grande do Norte (Brazil), Nigeria (2001), and Mozambique (2005).",
        "labCriteria": {
            "LMHC (IS #6)": "Harmonized (2012): defines 'Paraíba tourmaline' as copper- and manganese-bearing blue/greenish-blue/violetish-blue elbaite regardless of geographic origin.",
            "SSEF / Gübelin / GIA": "Require confirmed Cu presence (EDXRF / LA-ICP-MS) and issue geographic origin (Brazil vs. Mozambique vs. Nigeria) separately.",
        },
        "geographicAssociations": "Brazil (Paraíba & Rio Grande do Norte), Mozambique, and Nigeria.",
        "originLimitations": "LMHC 'Paraíba' is a chemical-variety term, NOT proof of Brazilian origin. Brazilian origin carries a separate market premium requiring LA-ICP-MS trace-element fingerprinting.",
        "treatmentConsiderations": "Low-temperature heating is routine to reduce Mn3+ purple tones and reveal pure Cu2+ neon blue; disclose when detected.",
        "labVsTradeDifferences": "Some purists restrict 'Paraíba' strictly to Paraíba State (Brazil) while LMHC/CIBJO permit the variety name for Cu-bearing stones from Africa with explicit origin disclosure.",
        "canonicalLinkType": "ColorReference",
        "canonicalLinkId": "Tourmaline",
        "sourceIds": ["roshanravan_gct", "lmhc_2025", "gia_gg"],
    },
    {
        "id": "mandarin",
        "term": "Mandarin",
        "gemstoneSpecies": "Spessartine Garnet",
        "standardizationStatus": "Commercial Variety Descriptor",
        "commercialUsage": "Popular trade name for bright, fiery pure orange to slightly yellowish-orange spessartine garnet.",
        "scientificDescription": "High-manganese (Mn2+) spessartine garnet with minimal iron (almandine) content, avoiding brownish or dark reddish-orange masking.",
        "historicalUsage": "Coined in the 1990s following discovery of vivid orange spessartines near the Kunene River in Namibia.",
        "labCriteria": {
            "Major Labs": "Recognized as a commercial color descriptor for bright orange spessartine; not a formal IMA mineral species.",
        },
        "geographicAssociations": "Originally Kunene River (Namibia); also Nigeria, Mozambique, Madagascar, and Tanzania.",
        "originLimitations": "Vivid orange color NEVER proves Namibian origin — fine low-iron spessartines occur widely in Nigeria and East Africa.",
        "treatmentConsiderations": "Spessartine garnet is generally untreated.",
        "labVsTradeDifferences": "Trade applies 'Mandarin' broadly to bright orange garnets, while labs report mineral species 'Spessartine Garnet' (sometimes noting trade descriptor separately).",
        "canonicalLinkType": "ColorReference",
        "canonicalLinkId": "Garnet",
        "sourceIds": ["roshanravan_gct"],
    },
    {
        "id": "santa_maria",
        "term": "Santa Maria",
        "gemstoneSpecies": "Aquamarine (Beryl)",
        "standardizationStatus": "Trade Benchmark / Non-Harmonized",
        "commercialUsage": "Top trade benchmark for deeply saturated, rich sky-to-ocean blue aquamarine.",
        "scientificDescription": "Fe2+/Fe3+ chromophore balance in beryl producing unusually strong blue saturation without pale washed-out tone.",
        "historicalUsage": "Named after the historic Santa Maria de Itabira mine in Minas Gerais, Brazil.",
        "labCriteria": {
            "Major Labs": "Not a universally standardized lab grade; some labs note 'Santa Maria' color callout or restrict it strictly to confirmed Brazilian origin.",
        },
        "geographicAssociations": "Historically Minas Gerais (Brazil); deep-blue aquamarines also come from Mozambique ('Santa Maria Africana') and Madagascar.",
        "originLimitations": "Deep blue color alone NEVER establishes Minas Gerais geographic origin.",
        "treatmentConsiderations": "Low-temperature heating (~400°C) is routine in aquamarine to remove greenish components and is generally undetectable by standard gemological testing.",
        "labVsTradeDifferences": "Trade routinely uses 'Santa Maria' for color intensity regardless of country, whereas origin-strict buyers expect Brazilian provenance.",
        "canonicalLinkType": "ColorReference",
        "canonicalLinkId": "Beryl",
        "sourceIds": ["roshanravan_gct"],
    },
    {
        "id": "jedi",
        "term": "Jedi",
        "gemstoneSpecies": "Spinel",
        "standardizationStatus": "Informal Trade & Collector Term",
        "commercialUsage": "High-demand collector nickname for intensely bright, neon pinkish-red spinels free of dark iron extinction.",
        "scientificDescription": "Chromium-dominant, ultra-low-iron MgAl2O4 spinel displaying luminous fluorescence and vivid face-up brightness even in low light.",
        "historicalUsage": "Coined in the 2000s by field gemologist Vincent Pardieu for bright Burmese spinels from Man Sin & Namya ('untouched by the dark side').",
        "labCriteria": {
            "Major Labs": "Informal trade term; major labs report 'Natural Spinel' with vivid pink-red color and separate geographic origin where determinable.",
        },
        "geographicAssociations": "Man Sin and Namya (Myanmar/Burma); luminous neon spinels also mined in Mahenge (Tanzania) and Luc Yen (Vietnam).",
        "originLimitations": "Bright neon pinkish-red appearance alone does NOT prove Man Sin or Namya origin.",
        "treatmentConsiderations": "Top natural spinels are unheated; always screen for flame-fusion or flux-grown synthetic spinels via RI, inclusions, and PL/Raman spectroscopy.",
        "labVsTradeDifferences": "Enthusiast/collector slang with no quantitative lab boundary; buyers should judge actual face-up color, clarity, and origin report rather than the nickname alone.",
        "canonicalLinkType": "ColorReference",
        "canonicalLinkId": "Spinel",
        "sourceIds": ["roshanravan_gct"],
    },
    {
        "id": "tsavorite",
        "term": "Tsavorite",
        "gemstoneSpecies": "Green Grossular Garnet",
        "standardizationStatus": "Accepted Variety Name (CIBJO)",
        "commercialUsage": "Widely accepted commercial variety name for vivid emerald-like green grossular garnet.",
        "scientificDescription": "Isotropic Ca3Al2(SiO4)3 garnet (RI ~1.740) colored vivid green to yellowish-green by V3+ and minor Cr3+.",
        "historicalUsage": "Named in 1974 by Henry Platt (Tiffany & Co.) after Tsavo National Park near Campbell Bridges' Kenyan discovery.",
        "labCriteria": {
            "CIBJO & Major Labs": "Accepted gemological variety name for natural V/Cr-bearing green grossular garnet.",
        },
        "geographicAssociations": "Kenya (Taita-Taveta / Tsavo), Tanzania (Merelani), and Madagascar.",
        "originLimitations": "The variety name 'Tsavorite' applies across East Africa and Madagascar and does not imply Kenyan origin.",
        "treatmentConsiderations": "Routinely untreated; screen carefully against emerald, tourmaline, chrome diopside, and green glass/YAG simulants.",
        "labVsTradeDifferences": "Well aligned between trade and laboratories; rare exception where a commercial name achieved full international acceptance.",
        "canonicalLinkType": "ColorReference",
        "canonicalLinkId": "Garnet",
        "sourceIds": ["roshanravan_gct", "cibjo"],
    },
    {
        "id": "imperial_jade",
        "term": "Imperial Jade",
        "gemstoneSpecies": "Jadeite Jade",
        "standardizationStatus": "Strict Trade & Lab Benchmark",
        "commercialUsage": "Highest prestige designation for translucent, intensely saturated emerald-green jadeite jade.",
        "scientificDescription": "Fine-grained interlocking jadeite pyroxene colored vivid pure emerald green by Cr3+ with high translucency ('old mine' fine texture).",
        "historicalUsage": "Rooted in Qing Dynasty Imperial China patronage of finest Burmese jadeite.",
        "labCriteria": {
            "CIBJO / LMHC / Major Labs": "Strictly requires natural untreated 'Type A' jadeite (no acid bleaching, polymer impregnation, or dyeing — verified by FTIR).",
        },
        "geographicAssociations": "Hpakan / Kachin State (Myanmar/Burma); fine green jadeite also occurs in Guatemala.",
        "originLimitations": "Green color alone never distinguishes untreated Type A jadeite from bleached/polymer-filled Type B or dyed Type C jadeite, nor Burmese vs. Guatemalan origin.",
        "treatmentConsiderations": "Any bleaching/polymer impregnation (Type B) or dyeing (Type C) immediately disqualifies 'Imperial Jade'.",
        "labVsTradeDifferences": "Trade sometimes stretches 'Imperial' to translucent medium-green stones; labs require FTIR Type A verification first.",
        "canonicalLinkType": "ColorReference",
        "canonicalLinkId": "Jadeite",
        "sourceIds": ["roshanravan_gct", "lmhc_2025", "cibjo"],
    },
    {
        "id": "imperial_topaz",
        "term": "Imperial Topaz",
        "gemstoneSpecies": "Topaz",
        "standardizationStatus": "Trade Benchmark (Varying Scope)",
        "commercialUsage": "Top trade designation for natural golden-orange to reddish-orange and pinkish-red OH-rich topaz.",
        "scientificDescription": "Natural fluorine-poor, hydroxyl-rich Al2SiO4(F,OH)2 topaz colored by Cr3+ and natural color centers (stable in daylight, unlike irradiated brown topaz).",
        "historicalUsage": "Linked historically to 19th-century Russian Imperial pink topaz (Urals) and Ouro Preto, Minas Gerais (Brazil).",
        "labCriteria": {
            "Major Labs": "Not uniformly defined across all labs; stricter definitions require reddish-orange to pinkish-red pleochroism rather than plain yellow/sherry brown.",
        },
        "geographicAssociations": "Ouro Preto (Minas Gerais, Brazil); historically Ural Mountains (Russia) and Katlang (Pakistan) for pink topaz.",
        "originLimitations": "Color alone does not confirm Ouro Preto geographic provenance.",
        "treatmentConsiderations": "Must distinguish natural color from irradiated/heated yellow-orange topaz or surface-coated pink/orange topaz.",
        "labVsTradeDifferences": "Dealers often include golden-sherry hues as 'Imperial', while strict connoisseurs reserve the term for orange-with-pink/red overtones.",
        "canonicalLinkType": "ColorReference",
        "canonicalLinkId": "Topaz",
        "sourceIds": ["roshanravan_gct"],
    },
    {
        "id": "neon",
        "term": "Neon / Electric",
        "gemstoneSpecies": "Paraíba Tourmaline, Spinel & Apatite",
        "standardizationStatus": "Informal Intensity Adjective",
        "commercialUsage": "Trade descriptor conveying luminous, high-chroma glowing appearance in fine Paraíba tourmalines and Mahenge spinels.",
        "scientificDescription": "High optical transmission in narrow spectral bands paired with strong chromophore contrast or fluorescence (Cu2+ in Paraíba; Cr3+ in low-Fe spinel).",
        "historicalUsage": "Entered modern gem trade vocabulary in the 1990s–2000s alongside Brazilian Paraíba and Tanzanian Mahenge discoveries.",
        "labCriteria": {
            "Major Labs": "Purely informal descriptive adjective — never an official GIA, SSEF, or CIBJO grade.",
        },
        "geographicAssociations": "Paraíba (Brazil/Mozambique), Mahenge (Tanzania), Luc Yen (Vietnam).",
        "originLimitations": "Carries zero geographic origin implication.",
        "treatmentConsiderations": "Verify natural gem identity carefully against neon blue apatite simulants, synthetic spinels, or surface-coated stones.",
        "labVsTradeDifferences": "Marketing adjective only; verify actual species, chemistry, and treatments on a laboratory report.",
        "canonicalLinkType": "ColorReference",
        "canonicalLinkId": "Tourmaline",
        "sourceIds": ["roshanravan_gct"],
    },
    {
        "id": "peacock",
        "term": "Peacock",
        "gemstoneSpecies": "Black-Lipped Cultured Pearl (Pinctada margaritifera)",
        "standardizationStatus": "Trade Benchmark (Cross-Linked to Pearl Lab)",
        "commercialUsage": "Most prized commercial color designation for Tahitian cultured pearls.",
        "scientificDescription": "Dark gray-to-black bodycolor combined with vivid iridescent greenish-pink/rose/purple overtone and orient from thin-film interference in aragonite nacre platelets.",
        "historicalUsage": "Classic French Polynesian cultured pearl trade benchmark.",
        "labCriteria": {
            "GIA & CIBJO": "GIA records bodycolor (Dark Gray/Black) + specific overtones (Green, Rose/Pink) & orient independently rather than relying solely on the 'Peacock' trade label.",
        },
        "geographicAssociations": "French Polynesia (Tahiti / Tuamotu Archipelago), Cook Islands, and Fiji.",
        "originLimitations": "Appearance does not separate French Polynesian vs. Cook Islands/Fiji farms or natural vs. color-treated pearls.",
        "treatmentConsiderations": "Screen carefully for silver-nitrate dyeing, organic dyes, or gamma irradiation via UV-Vis, fluorescence, and drill-hole examination.",
        "labVsTradeDifferences": "Use MineralAtlas Pearl Laboratory to record exact GIA bodycolor + overtone + orient rather than relying on informal 'Peacock' shorthand.",
        "canonicalLinkType": "PearlLab",
        "canonicalLinkId": "subtool:color|Peacock",
        "sourceIds": ["roshanravan_gct", "cibjo"],
    },
    {
        "id": "muzo_green",
        "term": "Muzo Green",
        "gemstoneSpecies": "Emerald (Beryl)",
        "standardizationStatus": "Origin-Linked Trade Benchmark",
        "commercialUsage": "Trade benchmark denoting deeply saturated, warm vivid bluish-green emerald associated with historic Colombian mines.",
        "scientificDescription": "Cr3+ and V3+-colored green beryl with rich saturation, bright crystal life, and minimal dark iron-induced bluish-black masking.",
        "historicalUsage": "Named after Colombia's legendary Muzo mining district in Boyacá.",
        "labCriteria": {
            "Major Labs": "Labs separate 'Vivid Green' color callout from geographic origin ('Colombia') and grade clarity enhancement (None / Insignificant / Minor / Moderate / Significant) independently.",
        },
        "geographicAssociations": "Muzo (Boyacá, Colombia); vivid green emeralds also originate from Zambia, Brazil, Afghanistan (Panjshir), and Ethiopia.",
        "originLimitations": "Rich vivid green color NEVER proves Colombian or Muzo mine origin — Zambian and Panjshir emeralds can rival Colombian saturation.",
        "treatmentConsiderations": "Clarity enhancement (cedarwood oil vs. epoxy resin/Opticon) and green-tinted oils must be tested and disclosed separately (see Emerald Fillers Mind Map).",
        "labVsTradeDifferences": "Never confuse a 'Muzo Green' color description with confirmed Muzo mine provenance.",
        "canonicalLinkType": "KnowledgeMaps",
        "canonicalLinkId": "kmap_dealer_s_guide_to_emerald_fillers_2025",
        "sourceIds": ["roshanravan_gct"],
    },
    {
        "id": "canary_champagne",
        "term": "Canary / Argyle Champagne & Cognac",
        "gemstoneSpecies": "Fancy Colored Diamond",
        "standardizationStatus": "Commercial Trade Terms (Cross-Linked to Diamond Lab)",
        "commercialUsage": "Widely used trade names for vivid pure yellow diamonds ('Canary') and Australian brown diamonds ('Argyle C1–C7 Champagne / Cognac').",
        "scientificDescription": "Canary: typically Type Ib isolated nitrogen (C-center) or intense N3/Cape yellow. Champagne/Cognac: plastic-deformation brown lattice clusters.",
        "historicalUsage": "Canary dates to 19th-c. yellow diamond trade; C1–C7 Champagne/Cognac standardized commercially by Argyle Mine (Western Australia).",
        "labCriteria": {
            "GIA": "Does NOT print 'Canary', 'Champagne', or 'Cognac' as official color grades; uses the 27-hue GIA Fancy Color system (e.g., Fancy Vivid Yellow, Fancy Brown).",
        },
        "geographicAssociations": "Argyle (Western Australia) for C1–C7 branding; yellow diamonds mined globally.",
        "originLimitations": "Trade nicknames never confirm geographic origin or natural vs. HPHT/irradiated color origin.",
        "treatmentConsiderations": "Verify natural vs. irradiated/annealed or HPHT-treated yellow/brown color and CVD/HPHT synthetic growth via FTIR, UV-Vis & PL spectroscopy.",
        "labVsTradeDifferences": "Use MineralAtlas Fancy Color Diamond Laboratory to translate commercial names into exact verified GIA nomenclature.",
        "canonicalLinkType": "FancyDiamondLab",
        "canonicalLinkId": "subtool:science",
        "sourceIds": ["roshanravan_gct", "gia_gg"],
    },
]

ETHICAL_GUIDANCE = [
    {
        "title": "Why Trade Color Terms Persist",
        "points": [
            "Evocative shorthand communicating exceptional color beauty and historical romance to collectors.",
            "Useful market benchmark when backed by an independent, reputable laboratory report and transparent disclosure.",
        ],
    },
    {
        "title": "Documented Risks & Controversies",
        "points": [
            "No single universal standard exists for 'Pigeon's Blood', 'Royal Blue', or 'Jedi' — a stone granted a trade callout by one laboratory may be declined by another.",
            "Origin confusion: buyers frequently misinterpret 'Pigeon's Blood', 'Kashmir Blue', or 'Paraíba' as guaranteed geographic origin rather than color/composition.",
            "Treatment ambiguity: divergent rules on whether conventionally heated stones qualify create pricing and disclosure disputes.",
        ],
    },
    {
        "title": "Professional Best Practices (MineralAtlas Guardrails)",
        "points": [
            "NEVER assign any trade color term from RGB, HSV, HSL, or smartphone screen color values.",
            "NEVER imply or infer geographic origin solely from a color description.",
            "Always separate (1) Scientific Color Description, (2) Treatment Disclosure, and (3) Independent Geographic Origin Opinion.",
        ],
    },
]


def write_sqlite(db_path: pathlib.Path, dataset: dict[str, Any]) -> int:
    db_path.parent.mkdir(parents=True, exist_ok=True)
    if db_path.exists():
        db_path.unlink()
    conn = sqlite3.connect(str(db_path))
    conn.execute("PRAGMA foreign_keys = ON")
    conn.executescript(
        """
        CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
        CREATE TABLE sources (id TEXT PRIMARY KEY, title TEXT NOT NULL, author TEXT NOT NULL, year TEXT NOT NULL, tier TEXT NOT NULL);
        CREATE TABLE trade_color_terms (
            id TEXT PRIMARY KEY, term TEXT NOT NULL, gemstone_species TEXT NOT NULL,
            standardization_status TEXT NOT NULL, commercial_usage TEXT NOT NULL,
            scientific_description TEXT NOT NULL, historical_usage TEXT NOT NULL,
            lab_criteria_json TEXT NOT NULL, geographic_associations TEXT NOT NULL,
            origin_limitations TEXT NOT NULL, treatment_considerations TEXT NOT NULL,
            lab_vs_trade_differences TEXT NOT NULL, canonical_link_type TEXT, canonical_link_id TEXT,
            source_ids_json TEXT NOT NULL
        );
        CREATE VIRTUAL TABLE trade_color_fts USING fts4(term_id, term, gemstone_species, body);
        """
    )
    for s in dataset["sources"]:
        conn.execute("INSERT INTO sources VALUES (?, ?, ?, ?, ?)", (s["id"], s["title"], s["author"], s["year"], s["tier"]))
    for t in dataset["terms"]:
        conn.execute(
            "INSERT INTO trade_color_terms VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            (
                t["id"], t["term"], t["gemstoneSpecies"], t["standardizationStatus"], t["commercialUsage"],
                t["scientificDescription"], t["historicalUsage"], json.dumps(t["labCriteria"], ensure_ascii=False),
                t["geographicAssociations"], t["originLimitations"], t["treatmentConsiderations"],
                t["labVsTradeDifferences"], t["canonicalLinkType"], t["canonicalLinkId"], json.dumps(t["sourceIds"]),
            ),
        )
        body = f"{t['commercialUsage']} {t['scientificDescription']} {t['historicalUsage']} {t['geographicAssociations']}"
        conn.execute("INSERT INTO trade_color_fts VALUES (?, ?, ?, ?)", (t["id"], t["term"], t["gemstoneSpecies"], body))
    conn.execute("INSERT INTO meta VALUES ('schema_version', '2')")
    conn.execute("INSERT INTO meta VALUES ('built_utc', ?)", (datetime.datetime.now(datetime.timezone.utc).isoformat(),))
    conn.commit()
    assert conn.execute("PRAGMA integrity_check").fetchone()[0] == "ok"
    assert not conn.execute("PRAGMA foreign_key_check").fetchall()
    conn.close()
    return db_path.stat().st_size


def build_trade_color_assets(public_json_out: pathlib.Path, private_sqlite_out: pathlib.Path | None = None) -> dict[str, Any]:
    dataset = {
        "schema": 1,
        "author": "Farshid Roshanravan",
        "generatedUtc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
        "sources": SOURCES,
        "labPolicies": LAB_POLICY_PROFILES,
        "ethicalGuidance": ETHICAL_GUIDANCE,
        "terms": TERMS,
    }
    public_json_out.parent.mkdir(parents=True, exist_ok=True)
    public_json_out.write_text(json.dumps(dataset, indent=2, ensure_ascii=False), encoding="utf-8")
    sqlite_bytes = write_sqlite(private_sqlite_out, dataset) if private_sqlite_out is not None else 0
    return {
        "terms": len(TERMS),
        "lab_policies": len(LAB_POLICY_PROFILES),
        "sources": len(SOURCES),
        "public_json_bytes": public_json_out.stat().st_size,
        "private_sqlite_bytes": sqlite_bytes,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Build MineralAtlas v0.7.5 Gemstone Trade Color Terminology Atlas assets.")
    parser.add_argument("--public-json", type=pathlib.Path, default=pathlib.Path("app/src/main/assets/knowledge/trade_color_terms.json"))
    parser.add_argument("--private-sqlite", type=pathlib.Path, default=pathlib.Path(".local/private-v02/laboratories/trade_color_terms.sqlite"))
    args = parser.parse_args()
    print(json.dumps(build_trade_color_assets(args.public_json, args.private_sqlite), indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
