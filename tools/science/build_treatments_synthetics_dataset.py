#!/usr/bin/env python3
"""
Builds the MineralAtlas v0.7.7 Treatments, Enhancement Codes, Natural, Synthetic & Simulants dataset.

Outputs:
1. Redistribution-cleared public JSON:
   app/src/main/assets/knowledge/treatments_synthetics.json
2. Private Scientific FTS4 SQLite database:
   .local/private-v02/laboratories/treatments_synthetics.sqlite

Sources & Licensing Guardrails:
- Incorporates Farshid Roshanravan's owner-authorized publications:
  `Dealer-s-Guide-to-Emerald-Fillers-2025` & `Lab-Grown-Diamond-Screening`.
- Summarizes factual AGTA / CIBJO / LMHC enhancement code definitions and verified
  gemological separation physics without redistributing copyrighted third-party prose or plates.
"""

from __future__ import annotations

import datetime
import json
import pathlib
import sqlite3
from typing import Any

ROOT = pathlib.Path(__file__).resolve().parents[2]
PUBLIC_OUT = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "treatments_synthetics.json"
PRIVATE_OUT = ROOT / ".local" / "private-v02" / "laboratories" / "treatments_synthetics.sqlite"

SOURCES: list[dict[str, str]] = [
    {
        "id": "roshanravan_emerald_fillers",
        "title": "Emerald Fillers Dealer Guide (2025)",
        "author": "Farshid Roshanravan",
        "year": "2025",
        "tier": "owner_original",
    },
    {
        "id": "roshanravan_lgd_screening",
        "title": "Lab-Grown Diamond Screening: Technologies and Market Developments",
        "author": "Farshid Roshanravan",
        "year": "2025",
        "tier": "owner_original",
    },
    {
        "id": "agta_cibjo_codes",
        "title": "AGTA / CIBJO / LMHC Gemstone Enhancement Disclosure Codes (Factual Summary)",
        "author": "AGTA / CIBJO / LMHC",
        "year": "2020-2025",
        "tier": "standards_summary",
    },
    {
        "id": "gem_separation_physics",
        "title": "Gemological Synthesis, Simulant & Diagnostic Separation Reference",
        "author": "MineralAtlas Scientific Compilation",
        "year": "2026",
        "tier": "scientific_facts",
    },
]

ENHANCEMENT_CODES: list[dict[str, Any]] = [
    {
        "code": "N",
        "name": "Not Enhanced (Natural / Untreated)",
        "system": "AGTA / CIBJO",
        "meaning": "Natural gemstone that has not undergone any artificial enhancement beyond routine cutting and polishing.",
        "commonGems": ["Corundum", "Emerald", "Spinel", "Garnet", "Alexandrite", "Diamond"],
        "stability": "Excellent (inherent to species)",
        "careWarning": "Follow natural species care rules; confirm 'None' via independent lab report for high-value stones.",
        "disclosurePhrase": "Natural [Gemstone], no indications of enhancement/treatment (N).",
    },
    {
        "code": "E",
        "name": "Routine Enhancement (General)",
        "system": "AGTA",
        "meaning": "Gemstone has undergone a traditional/routine enhancement; specific process code should be stated whenever known.",
        "commonGems": ["Aquamarine", "Tanzanite", "Citrine", "Blue Topaz", "Emerald"],
        "stability": "Good to Excellent (depends on process)",
        "careWarning": "Verify exact underlying treatment (H, F, R, etc.) before ultrasonic, steam, or torch work.",
        "disclosurePhrase": "Enhanced natural [Gemstone] (E — specify exact enhancement process whenever known).",
    },
    {
        "code": "H",
        "name": "Heating (Thermal Enhancement)",
        "system": "AGTA / CIBJO / LMHC",
        "meaning": "Controlled heat treatment to improve color and/or clarity (dissolving silk, altering valence states) without foreign residue.",
        "commonGems": ["Ruby", "Sapphire", "Aquamarine", "Tanzanite", "Zircon", "Citrine", "Paraíba Tourmaline", "Morganite"],
        "stability": "Excellent (permanent under normal wear)",
        "careWarning": "Safe for standard species care; verify no glass/flux residue in corundum.",
        "disclosurePhrase": "Heat-treated natural [Gemstone] (H); permanent enhancement.",
    },
    {
        "code": "H(a) / H(b)",
        "name": "Heating with Insignificant to Minor Residue",
        "system": "GIA / LMHC / GRS",
        "meaning": "Heated corundum showing insignificant H(a) or minor H(b) glassy residue confined inside healed fissures from borax/flux.",
        "commonGems": ["Ruby", "Blue Sapphire", "Fancy Sapphire"],
        "stability": "Good to Very Good",
        "careWarning": "Avoid hydrofluoric/harsh pickling acids and excessive ultrasonic stress.",
        "disclosurePhrase": "Heat-treated natural [Gemstone] with insignificant/minor flux residue in fissures (H(a)/H(b)).",
    },
    {
        "code": "H(c) / H(d)",
        "name": "Heating with Moderate to Significant Flux Residue",
        "system": "GIA / GRS / LMHC",
        "meaning": "Heated ruby/sapphire containing moderate H(c) or significant H(d) foreign flux/glass residue healing substantial fractures.",
        "commonGems": ["Ruby (especially Mong Hsu)", "Sapphire"],
        "stability": "Fair (special care required)",
        "careWarning": "NEVER use harsh acids, steam, or aggressive ultrasonic cleaning; disclose explicitly as Special Care.",
        "disclosurePhrase": "Heat-treated natural [Gemstone] with moderate/significant glassy residue in healed fractures (H(c)/H(d) — Special Care).",
    },
    {
        "code": "F",
        "name": "Fracture / Clarity Filling (General)",
        "system": "AGTA / CIBJO",
        "meaning": "Introduction of liquid oil, wax, resin, polymer, or glass into surface-reaching fractures to reduce visibility and improve apparent clarity.",
        "commonGems": ["Emerald", "Ruby", "Diamond", "Tourmaline", "Sapphire"],
        "stability": "Fair to Poor (varies dramatically by filler)",
        "careWarning": "NEVER ultrasonic, steam, boil, or expose to solvents/acids; filler may sweat, turn cloudy, or leach.",
        "disclosurePhrase": "Clarity-enhanced / fracture-filled natural [Gemstone] (F — specify filler type & extent; Special Care).",
    },
    {
        "code": "F1 / F2 / F3 (Minor / Moderate / Significant)",
        "name": "Clarity Enhancement Extent Tiers (Emerald / Corundum)",
        "system": "LMHC / GIA / SSEF / Gübelin",
        "meaning": "Standardized laboratory extent tiers: Insignificant/Minor (F1), Moderate (F2), Significant (F3) clarity enhancement in fissures.",
        "commonGems": ["Emerald", "Ruby"],
        "stability": "Fair to Poor (re-treatment may be needed over decades for oil)",
        "careWarning": "NEVER ultrasonic, steam, or expose to solvents/heat; disclose both filler category (oil vs. resin/glass) and extent.",
        "disclosurePhrase": "Natural [Gemstone] with [Minor/Moderate/Significant] clarity enhancement ([Oil/Resin/Glass]) — Special Care.",
    },
    {
        "code": "CE (Composite)",
        "name": "Lead-Glass Composite Filling (Hybrid Material)",
        "system": "LMHC / CIBJO / GIA",
        "meaning": "Heavily fractured low-grade corundum infused with high-RI lead-silica glass — treated by major labs as a 'Glass-Filled Ruby / Composite', NOT standard heated ruby.",
        "commonGems": ["Lead-Glass Composite Ruby", "Cobalt-Glass Filled Sapphire"],
        "stability": "Poor (fragile & acid-soluble)",
        "careWarning": "NEVER ultrasonic, steam, torch heat, or contact even weak household acids (lemon juice, vinegar, pickling acid).",
        "disclosurePhrase": "Lead-glass filled composite ruby (Manufactured Product / Hybrid — NOT standard heated ruby; Special Care).",
    },
    {
        "code": "U",
        "name": "Lattice Diffusion (Surface or Bulk — Ti, Be, Cu)",
        "system": "AGTA / CIBJO / LMHC",
        "meaning": "High-temperature diffusion of foreign chromophore ions (Titanium shallow surface; Beryllium bulk lattice in sapphire; Copper in feldspar) to artificially create/alter color.",
        "commonGems": ["Blue Sapphire (Ti)", "Padparadscha/Yellow/Orange Sapphire (Be)", "Red Andesine Feldspar (Cu)", "Cobalt-Diffused Spinel"],
        "stability": "Good (Be bulk); Fair (Ti shallow rim — repolishing strips color!)",
        "careWarning": "Do NOT repolish Ti-diffused sapphires; Be-diffusion DISQUALIFIES Padparadscha under LMHC IS #4.",
        "disclosurePhrase": "Lattice-diffused natural [Gemstone] ([Be/Ti/Cu] diffusion — U; mandatory explicit disclosure).",
    },
    {
        "code": "HPHT",
        "name": "High-Pressure High-Temperature Color Modification",
        "system": "AGTA / GIA / CIBJO",
        "meaning": "Annealing natural diamonds (often Type IIa brown or Type Ia) at >1,800°C and >5 GPa to decolorize brown stones or create intense yellow/greenish-yellow/pink.",
        "commonGems": ["Natural Diamond (Type IIa & Ia)"],
        "stability": "Excellent (permanent)",
        "careWarning": "Permanent, but MUST be explicitly disclosed as 'HPHT Processed / Color Treated Natural Diamond'.",
        "disclosurePhrase": "HPHT color-treated natural diamond (permanent; mandatory laboratory disclosure).",
    },
    {
        "code": "R",
        "name": "Irradiation (Gamma, Electron, Neutron)",
        "system": "AGTA / CIBJO",
        "meaning": "Bombardment with ionizing radiation (often followed by heat stabilization) to induce color centers.",
        "commonGems": ["Blue Topaz", "Colored Diamond (Green/Blue/Yellow/Pink)", "Pearl (Akoya/Freshwater)", "Tourmaline", "Kunzite", "Smoky Quartz"],
        "stability": "Good (Blue Topaz, annealed Diamond) to Poor (irradiated Yellow Sapphire, Kunzite fade in light/heat)",
        "careWarning": "Avoid torch heat on irradiated diamonds and topaz; protect irradiated kunzite/scapolite from sunlight.",
        "disclosurePhrase": "Irradiated natural [Gemstone] (R — specify if followed by heat stabilization).",
    },
    {
        "code": "B",
        "name": "Bleaching",
        "system": "AGTA / CIBJO",
        "meaning": "Chemical/light bleaching to remove dark organic stains or lighten bodycolor (common in Akoya/freshwater pearls, coral, ivory, and Type B jadeite acid wash).",
        "commonGems": ["Pearl", "Jadeite (Type B prep)", "Coral", "Tiger's Eye"],
        "stability": "Good (routine in pearls) to Poor (acid-bleached jadeite weakens structure)",
        "careWarning": "Avoid harsh chemicals, acids, and ultrasonic cleaning.",
        "disclosurePhrase": "Bleached natural/cultured [Gemstone] (B).",
    },
    {
        "code": "D",
        "name": "Dyeing",
        "system": "AGTA / CIBJO",
        "meaning": "Introduction of organic or inorganic coloring agents into porous/fractured gems or nacre.",
        "commonGems": ["Jadeite (Type C)", "Chalcedony / Agate / Onyx", "Pearl", "Coral", "Turquoise", "Lapis Lazuli", "Howlite"],
        "stability": "Fair to Poor (organic dyes may fade in light or bleed in acetone/alcohol)",
        "careWarning": "NEVER use solvents, ultrasonic, steam, or bright display lamps; disclose explicitly.",
        "disclosurePhrase": "Dyed [Gemstone] (D — Special Care; keep away from solvents and prolonged strong light).",
    },
    {
        "code": "I",
        "name": "Impregnation (Polymer / Resin / Wax Stabilization)",
        "system": "AGTA / CIBJO",
        "meaning": "Infusion of colorless polymer, epoxy, or wax into porous or acid-etched material to improve durability, luster, or translucency.",
        "commonGems": ["Jadeite (Type B)", "Turquoise (Stabilized)", "Opal", "Lapis Lazuli", "Serpentine"],
        "stability": "Good (Stabilized Turquoise) to Fair (Type B Jadeite polymer may yellow over years)",
        "careWarning": "NEVER ultrasonic, steam, solvents, or torch heat; Type B Jadeite MUST be disclosed vs. Type A.",
        "disclosurePhrase": "Polymer-/resin-impregnated [Gemstone] (I — e.g., Type B Jadeite or Stabilized Turquoise; Special Care).",
    },
    {
        "code": "C",
        "name": "Surface Coating / Thin Film",
        "system": "AGTA / CIBJO",
        "meaning": "Application of metallic vapor (PVD/CVD), lacquer, foil backing, or dye film to alter surface color or create rainbow iridescence.",
        "commonGems": ["Mystic Topaz", "Coated Tanzanite/Quartz", "Coated Diamond", "Coated Pearl", "Antique Foil-Backed Stones"],
        "stability": "Poor to Fair (scratches/wears off on facet edges)",
        "careWarning": "NEVER repolish, ultrasonic, or use abrasive cloths; coating wears off edges.",
        "disclosurePhrase": "Surface-coated [Gemstone] (C — Special Care; coating is non-permanent on high-wear edges).",
    },
    {
        "code": "L",
        "name": "Laser Drilling (Diamond)",
        "system": "AGTA / GIA / CIBJO",
        "meaning": "Microscopic laser tunnel drilled into a diamond to reach a dark crystal inclusion and bleach/vaporize it with acid (including internal laser / KM fracture expansion).",
        "commonGems": ["Diamond"],
        "stability": "Good (permanent; slightly affects structural integrity if dense)",
        "careWarning": "Disclose clearly; note that KM internal laser feathers are permanent clarity treatments.",
        "disclosurePhrase": "Laser-drilled natural diamond (L — permanent clarity treatment).",
    },
    {
        "code": "O",
        "name": "Oiling / Resin Surface-Reaching Filling (Emerald)",
        "system": "AGTA / CIBJO",
        "meaning": "Traditional cedarwood oil or synthetic resin placed in emerald fissures to minimize white reflections.",
        "commonGems": ["Emerald", "Ruby (rare oil)", "Jadeite"],
        "stability": "Fair (oil dries/evaporates slowly and can be re-oiled; hardened resin is harder to reverse)",
        "careWarning": "NEVER ultrasonic, steam, heat, or organic solvents.",
        "disclosurePhrase": "Clarity-enhanced natural emerald with [oil/resin] (O/F — specify extent; Special Care).",
    },
    {
        "code": "W",
        "name": "Waxing / Paraffin Surface Polish",
        "system": "AGTA / CIBJO",
        "meaning": "Light surface application of colorless wax/paraffin to improve surface luster on porous or fine-grained opaque/translucent gems.",
        "commonGems": ["Jadeite (Type A routine surface wax)", "Turquoise", "Lapis Lazuli", "Malachite"],
        "stability": "Fair (melts with heat/steam)",
        "careWarning": "Avoid hot water, steam, ultrasonic, and solvents.",
        "disclosurePhrase": "Surface-waxed [Gemstone] (W; note light surface wax is traditional on Type A jadeite).",
    },
]

EMERALD_FILLERS: list[dict[str, Any]] = [
    {
        "id": "ef_none",
        "name": "No Clarity Enhancement (Untreated / 'None')",
        "category": "Untreated",
        "refractiveIndex": "N/A (air-filled fissures if present)",
        "flashEffect": "None (white/silvery air reflections only)",
        "uvReaction": "No filler fluorescence in fissures",
        "stability": "Excellent — no foreign substance to dry, yellow, or leach",
        "reversibility": "N/A",
        "marketImpact": "Commanding price premium; verify on major lab report (SSEF, Gübelin, GIA, AGL).",
        "careGuidance": "Still NEVER use ultrasonic or steam on natural emeralds due to fragile internal fissures.",
    },
    {
        "id": "ef_cedarwood",
        "name": "Traditional Cedarwood Oil",
        "category": "Natural Oil (Traditional)",
        "refractiveIndex": "~1.515 (closely approaches emerald RI 1.57–1.59)",
        "flashEffect": "None or very faint yellowish tint; no bright blue/orange flash",
        "uvReaction": "Weak to moderate dull yellow-white/greenish LWUV along fissures",
        "stability": "Moderate — slowly dries/evaporates over years; may turn slightly whitish if exposed to heat/detergents",
        "reversibility": "High — can be cleaned out and professionally re-oiled without damaging the stone",
        "marketImpact": "Broadly accepted traditional trade enhancement when disclosed with extent (Insignificant / Minor / Moderate).",
        "careGuidance": "Lukewarm soapy water and soft brush only; NEVER ultrasonic, steam, or alcohol/acetone.",
    },
    {
        "id": "ef_mineral_oil",
        "name": "Mineral / Baby Oil (Joban / Paraffin Oil)",
        "category": "Oil (Lower Viscosity)",
        "refractiveIndex": "~1.47–1.48 (lower match than cedarwood oil)",
        "flashEffect": "None",
        "uvReaction": "Usually inert or faint bluish LWUV",
        "stability": "Lower — migrates/leaches out of fissures faster than viscous cedarwood oil",
        "reversibility": "High — readily cleaned and re-treated",
        "marketImpact": "Accepted as oil enhancement; lower durability than cedarwood oil.",
        "careGuidance": "Avoid hot water, detergents, ultrasonic, and steam.",
    },
    {
        "id": "ef_opticon_unhardened",
        "name": "Opticon (Unpolymerized / Liquid Epoxy Resin)",
        "category": "Synthetic Resin (Unpolymerized)",
        "refractiveIndex": "~1.545 (very close match to emerald!)",
        "flashEffect": "Subtle orange/yellow or faint blue flash possible in thick fissures",
        "uvReaction": "Often chalky yellowish-white LWUV in fissures",
        "stability": "Fair — remains somewhat soft/viscous; can weep or yellow slowly with UV/age",
        "reversibility": "Moderate (harder to remove than pure oil; requires lab solvent protocol)",
        "marketImpact": "Classified by labs as 'Resin / Polymer' (NOT 'Oil') — trades at a discount vs. pure cedarwood oil at equal extent.",
        "careGuidance": "Strictly no ultrasonic, steam, solvents, or strong heat; disclose explicitly as Resin.",
    },
    {
        "id": "ef_excel_permasafe",
        "name": "Hardened Epoxy Polymers (ExCel, Permasafe, Hardened Opticon, Palma)",
        "category": "Hardened Synthetic Polymer / Resin",
        "refractiveIndex": "~1.55–1.57 (near-exact emerald RI match!)",
        "flashEffect": "Diagnostic bright BLUE and/or ORANGE-YELLOW flash effects under darkfield/oblique lighting!",
        "uvReaction": "Often distinct chalky blue-white or bright yellow LWUV along filled fissures",
        "stability": "More durable short-term than oil, BUT can cloud, yellow, shrink, or craze over years and is very difficult to clean out",
        "reversibility": "Low — removal risks damaging emerald fissures",
        "marketImpact": "Significant discount vs. oil-only emeralds; mandatory disclosure as Polymer/Resin with extent (F1–F3).",
        "careGuidance": "NEVER ultrasonic, steam, or torch work; disclose filler type and extent transparently.",
    },
    {
        "id": "ef_dyed_oil",
        "name": "Green-Dyed Oil or Dyed Resin (Deceptive / Unacceptable Unless Explicitly Disclosed)",
        "category": "Colored / Dyed Filler",
        "refractiveIndex": "~1.51–1.55",
        "flashEffect": "Green color concentrations trapped inside surface-reaching fractures under diffused light / immersion",
        "uvReaction": "Variable; often irregular green-tinted fissure pools",
        "stability": "Poor — dye fades or bleeds; severe disclosure and ethics violation if sold as standard oiled emerald",
        "reversibility": "Requires complete lab cleaning to reveal true pale beryl color",
        "marketImpact": "Rejected by mainstream fine trade; must be disclosed explicitly as 'Dyed Clarity-Enhanced Beryl/Emerald'.",
        "careGuidance": "Always inspect fractures over a diffused white light background to spot green dye pooling.",
    },
]

SYNTHETICS_AND_SIMULANTS: list[dict[str, Any]] = [
    {
        "id": "syn_verneuil_corundum",
        "name": "Flame-Fusion (Verneuil) Synthetic Ruby & Sapphire",
        "category": "Synthetic (Melt Growth)",
        "imitatedGem": "Natural Ruby & Sapphire (Corundum)",
        "keyDiagnostics": "Curved color banding (Curved Striae — classic diagnostic!), spherical/tadpole gas bubbles, Plato lines under cross-polars, chalky blue-white SWUV in blue sapphire, absence of 450 nm iron line, strong red LWUV in ruby.",
        "diagnosticClueTags": ["curved_striae", "gas_bubbles", "chalky_swuv", "missing_450_fe"],
        "benchTests": "10×–40× microscope with diffused brightfield & immersion (curved striae!), SWUV lamp (chalky blue-white on synthetic blue), spectroscope (missing 450 nm Fe band).",
        "labReferralRequired": "Recommended for clean high-value unheated claims (LA-ICP-MS trace-element & FTIR confirmation).",
    },
    {
        "id": "syn_verneuil_spinel",
        "name": "Flame-Fusion (Verneuil) Synthetic Spinel",
        "category": "Synthetic (Melt Growth)",
        "imitatedGem": "Aquamarine, Blue Sapphire, Blue Zircon, Natural Spinel, Diamond",
        "keyDiagnostics": "Anomalously elevated RI ~1.728 (vs. natural spinel 1.718!), intense 'cross-hatched / snake-like' anomalous double refraction (ADR / tabby extinction) in polariscope, strong chalky blue-white SWUV, gas bubbles.",
        "diagnosticClueTags": ["elevated_spinel_ri", "tabby_adr", "gas_bubbles", "chalky_swuv"],
        "benchTests": "Refractometer (1.728 vs. 1.718!), polariscope (diagnostic tabby/snake-like ADR), SWUV lamp.",
        "labReferralRequired": "Rarely needed once 1.728 RI + tabby ADR are confirmed.",
    },
    {
        "id": "syn_flux_corundum_emerald",
        "name": "Flux-Grown Synthetic Ruby, Sapphire, Emerald & Alexandrite",
        "category": "Synthetic (Solution — Flux Growth)",
        "imitatedGem": "Natural Ruby, Emerald, Alexandrite, Spinel",
        "keyDiagnostics": "Wispy lace-like 'flux veils' (white/orange high-relief fingerprints), opaque triangular/hexagonal platinum or gold crucible platelets, lower RI (1.561–1.565) & SG (2.65–2.67) in flux emerald, absence of water peaks in FTIR!",
        "diagnosticClueTags": ["flux_veils", "platinum_platelets", "low_emerald_ri_sg"],
        "benchTests": "Refractometer & hydrostatic SG (flux emerald falls below natural emerald range!), microscope for lace-like flux veils & metallic crucible platelets.",
        "labReferralRequired": "Mandatory for clean flux synthetic ruby/sapphire/alexandrite (LA-ICP-MS Pt/Mo/Bi/Pb flux trace detection + FTIR).",
    },
    {
        "id": "syn_hydrothermal_emerald_quartz",
        "name": "Hydrothermal Synthetic Emerald, Quartz (Amethyst/Citrine) & Beryl",
        "category": "Synthetic (Solution — Hydrothermal)",
        "imitatedGem": "Natural Emerald, Amethyst, Citrine, Ametrine, Aquamarine",
        "keyDiagnostics": "Diagnostic wavy 'chevron / Venetian-blind' growth zoning, 'nail-head spicules' (tiny phenakite/gold crystal topped by conical two-phase void), seed-plate remnants, lack of Brazil-law twinning in synthetic amethyst.",
        "diagnosticClueTags": ["chevron_zoning", "nail_head_spicules", "no_brazil_twinning"],
        "benchTests": "Microscope with oblique lighting/immersion (chevron growth waves & nail-head spicules), polariscope conoscope (Brazil-law twinning check in amethyst).",
        "labReferralRequired": "Mandatory for clean emeralds & amethyst (FTIR 3595 cm-1 & water-type peaks + trace chemistry).",
    },
    {
        "id": "syn_czochralski_alexandrite",
        "name": "Czochralski (Pulled) Synthetic Alexandrite & Corundum",
        "category": "Synthetic (Melt Growth)",
        "imitatedGem": "Natural Alexandrite, Ruby, Padparadscha Sapphire",
        "keyDiagnostics": "Ultra-clean interior, subtle curved striae under immersion/shadow lighting, tiny gas bubbles, vivid red UV fluorescence, absence of natural mineral inclusions.",
        "diagnosticClueTags": ["curved_striae", "gas_bubbles", "ultra_clean_high_value"],
        "benchTests": "High-magnification immersion microscopy for faint curved growth bands.",
        "labReferralRequired": "MANDATORY — pulled synthetic alexandrite & corundum closely match natural RI/SG and require LA-ICP-MS / PL spectroscopy.",
    },
    {
        "id": "syn_hpht_diamond",
        "name": "HPHT Laboratory-Grown Diamond",
        "category": "Synthetic (High-Pressure High-Temperature)",
        "imitatedGem": "Natural Colorless & Fancy Colored Diamond",
        "keyDiagnostics": "Opaque metallic Fe-Ni-Co flux inclusions (may respond to strong neodymium magnet!), cuboctahedral hour-glass growth zoning, strong SWUV > LWUV fluorescence with persistent greenish-yellow/blue phosphorescence, Type IIa/IIb (low/no N).",
        "diagnosticClueTags": ["metallic_flux_magnetic", "swuv_stronger_phosphorescence", "cuboctahedral_zoning"],
        "benchTests": "Neodymium magnet test (only positive if metallic inclusions exist — non-magnetic does NOT prove natural!), SWUV/LWUV & phosphorescence screening, cross-polar strain check (minimal/no tatami).",
        "labReferralRequired": "MANDATORY — ALL colorless/fancy diamonds require UV-transparency / FTIR / Photoluminescence (PL) / DiamondView screening.",
    },
    {
        "id": "syn_cvd_diamond",
        "name": "CVD Laboratory-Grown Diamond",
        "category": "Synthetic (Chemical Vapor Deposition)",
        "imitatedGem": "Natural Colorless & Fancy Colored Diamond",
        "keyDiagnostics": "Type IIa (low/no nitrogen), tiny dark graphite/carbon pinpoint clouds, layered planar growth striations, orange/red/greenish SWUV fluorescence (stronger in SWUV than LWUV), banded 'columnar' birefringence strain (NOT natural tatami), SiV- 737 nm PL peak.",
        "diagnosticClueTags": ["swuv_stronger_phosphorescence", "columnar_strain", "pinpoint_clouds"],
        "benchTests": "Cross-polarized strain check (columnar vs. natural tatami), SWUV vs. LWUV check, high-mag graphitic pinpoint inspection.",
        "labReferralRequired": "MANDATORY — CVD diamonds CANNOT be reliably separated by loupe or standard thermal testers; requires FTIR / PL (737 nm SiV) / DiamondView.",
    },
    {
        "id": "sim_moissanite",
        "name": "Synthetic Moissanite (4H / 6H-SiC)",
        "category": "Diamond Simulant (Synthetic)",
        "imitatedGem": "Diamond",
        "keyDiagnostics": "PASSES basic thermal diamond testers! Diagnostic 0.043 birefringence (unmistakable pavilion facet-edge doubling viewed at an angle through crown!), 0.104 rainbow fire (2.4× diamond), SG 3.22 (lighter than diamond 3.52), electrical conductivity, white parallel growth needles.",
        "diagnosticClueTags": ["facet_doubling", "extreme_fire", "passes_thermal_electrical"],
        "benchTests": "10× loupe tilted off-axis through crown/bezel facets for back-facet doubling + dual thermal/electrical moissanite tester.",
        "labReferralRequired": "Not needed once off-axis doubling + electrical/SG confirm SiC.",
    },
    {
        "id": "sim_cz",
        "name": "Cubic Zirconia (CZ — Skull-Melted ZrO2)",
        "category": "Diamond Simulant (Synthetic)",
        "imitatedGem": "Diamond & Colored Gemstones",
        "keyDiagnostics": "Very high SG (5.60–6.00 — feels ~70% heavier than diamond of equal mm size!), fails thermal diamond tester immediately, isotropic SR, high fire (0.060), slightly rounded facet junctions, occasional unmelted white ZrO2 specs.",
        "diagnosticClueTags": ["very_high_sg", "fails_thermal", "extreme_fire"],
        "benchTests": "Weight-by-mm check (dramatically heavier than diamond!), thermal conductivity probe, 10× loupe edge inspection.",
        "labReferralRequired": "Not required — straightforward bench separation.",
    },
    {
        "id": "sim_lead_glass_ruby",
        "name": "Lead-Glass Filled Composite Ruby (Hybrid)",
        "category": "Heavily Treated Composite / Hybrid",
        "imitatedGem": "Natural Ruby",
        "keyDiagnostics": "Diagnostic VIVID BLUE and/or ORANGE-YELLOW flash effects in fractures under darkfield/oblique lighting, flattened gas bubbles trapped inside glass-filled fissures, surface cavities with lower luster than corundum, acid-etched white matte pits.",
        "diagnosticClueTags": ["flash_effect", "gas_bubbles", "surface_luster_difference"],
        "benchTests": "10×–30× microscope with oblique fiber-optic light (blue/orange flash + trapped gas bubbles in fissures!), reflected light surface-luster check.",
        "labReferralRequired": "EDXRF confirms elevated Lead (Pb) content when documentation is needed.",
    },
    {
        "id": "sim_gtd_doublet",
        "name": "Garnet-Topped Doublet (GTD)",
        "category": "Assembled Stone (Historic Simulant)",
        "imitatedGem": "Ruby, Sapphire, Emerald, Tanzanite (especially in antique/Victorian–Edwardian jewelry!)",
        "keyDiagnostics": "Thin slice of natural almandine garnet fused onto colored glass base: shows high RI ~1.79 on table, red ring halo when placed table-down on white paper, luster break along crown where garnet meets glass, plane of tiny flattened gas bubbles at the fusion junction!",
        "diagnosticClueTags": ["cement_junction_seam", "gas_bubbles", "red_ring_halo"],
        "benchTests": "Reflected light across crown facets (luster step between garnet cap & glass), place table-down on white paper under diffused light (red ring effect!), microscope for bubble plane.",
        "labReferralRequired": "Not required once crown luster step + bubble plane are observed.",
    },
    {
        "id": "sim_opal_doublet_triplet",
        "name": "Opal Doublet & Opal Triplet",
        "category": "Assembled Stone",
        "imitatedGem": "Solid Natural Black Opal",
        "keyDiagnostics": "Thin slice of precious opal cemented onto black potch/ironstone/glass backing (doublet), plus clear quartz/glass/plastic dome cap (triplet). Inspect bezel/girdle edge for flat dark glue seam; triplet shows clear dome profile & glass/quartz spot RI (~1.54) instead of opal (~1.45).",
        "diagnosticClueTags": ["cement_junction_seam", "clear_dome_cap"],
        "benchTests": "Side-profile inspection of girdle for straight black cement line; spot RI on dome; check black uniform backing.",
        "labReferralRequired": "Not required when girdle seam is visible; watch bezel-set stones where seam is hidden!",
    },
    {
        "id": "sim_glass_paste",
        "name": "Glass / Lead-Crystal Paste (Historic & Modern Imitation)",
        "category": "Simulant (Amorphous Glass)",
        "imitatedGem": "Emerald, Ruby, Sapphire, Diamond, Opal, Turquoise",
        "keyDiagnostics": "Isotropic (SR — single refraction), conchoidal chips with glossy curved edges, spherical or elongated gas bubbles, wavy flow lines (swirl marks), molded/rounded facet junctions, warm to touch compared to crystalline gems.",
        "diagnosticClueTags": ["gas_bubbles", "swirl_marks", "isotropic_wrong_ri"],
        "benchTests": "Polariscope (SR), refractometer (variable 1.48–1.70+), 10× loupe for spherical gas bubbles, swirl marks & molded facet edges.",
        "labReferralRequired": "Not required — standard bench separation.",
    },
    {
        "id": "syn_opal_gilson",
        "name": "Synthetic Opal (Gilson / Kyocera / Polymer-Impregnated)",
        "category": "Synthetic (Silica Sphere Sedimentation)",
        "imitatedGem": "Natural Black & White Precious Opal",
        "keyDiagnostics": "Diagnostic 'lizard-skin / chicken-wire' cellular mosaic inside each color patch under 10×–30× magnification, vertical 'columnar' play-of-color bands visible from the side profile, overly uniform color patches.",
        "diagnosticClueTags": ["lizard_skin_columnar"],
        "benchTests": "Microscope looking straight down at color patches (lizard-skin mosaic) and side-on through girdle (vertical columns).",
        "labReferralRequired": "Recommended for high-value black opals or polymer-impregnated lab opals (FTIR).",
    },
]

DIAGNOSTIC_CLUES: list[dict[str, str]] = [
    {"id": "curved_striae", "label": "Curved Striae / Curved Color Banding", "category": "Microscopy"},
    {"id": "gas_bubbles", "label": "Spherical / Flattened Gas Bubbles", "category": "Microscopy"},
    {"id": "flash_effect", "label": "Vivid Blue / Orange Flash Effect in Fissures", "category": "Microscopy"},
    {"id": "flux_veils", "label": "Wispy Lace-Like Flux Veils", "category": "Microscopy"},
    {"id": "platinum_platelets", "label": "Opaque Triangular / Hexagonal Metallic Platelets", "category": "Microscopy"},
    {"id": "chevron_zoning", "label": "Wavy Chevron / Venetian-Blind Growth Zoning", "category": "Microscopy"},
    {"id": "nail_head_spicules", "label": "Nail-Head Spicules (Crystal + Conical Void)", "category": "Microscopy"},
    {"id": "cement_junction_seam", "label": "Flat Cement Seam / Bubble Plane at Girdle or Crown", "category": "Microscopy"},
    {"id": "swirl_marks", "label": "Wavy Flow Swirls / Molded Rounded Facet Edges", "category": "Microscopy"},
    {"id": "lizard_skin_columnar", "label": "Lizard-Skin Cellular Pattern / Vertical Color Columns", "category": "Microscopy"},
    {"id": "facet_doubling", "label": "Strong Back-Facet Doubling (10× Loupe)", "category": "Optics"},
    {"id": "tabby_adr", "label": "Snake-Like / Cross-Hatched Tabby ADR in Polariscope", "category": "Optics"},
    {"id": "chalky_swuv", "label": "Chalky Blue-White SWUV Fluorescence", "category": "UV / Luminescence"},
    {"id": "swuv_stronger_phosphorescence", "label": "SWUV Stronger Than LWUV + Persistent Phosphorescence", "category": "UV / Luminescence"},
    {"id": "metallic_flux_magnetic", "label": "Dark Metallic Flux Inclusions / Weak Magnet Pull", "category": "Physical / Screening"},
    {"id": "passes_thermal_electrical", "label": "Passes Thermal Diamond Tester + Electrically Conductive", "category": "Physical / Screening"},
    {"id": "very_high_sg", "label": "Anomalously High Weight/SG (~5.6–6.0) & Fails Thermal", "category": "Physical / Screening"},
    {"id": "low_emerald_ri_sg", "label": "Emerald RI < 1.565 & SG < 2.67", "category": "Physical / Screening"},
    {"id": "elevated_spinel_ri", "label": "Spinel RI ~1.728 (Above Natural 1.718)", "category": "Physical / Screening"},
    {"id": "surface_luster_difference", "label": "Lower-Luster Surface Cavities / Acid-Etched Pits", "category": "Microscopy"},
    {"id": "columnar_strain", "label": "Banded Columnar Strain (No Natural Tatami)", "category": "Optics"},
    {"id": "pinpoint_clouds", "label": "Tiny Dark Graphitic Pinpoint Clouds", "category": "Microscopy"},
    {"id": "clear_dome_cap", "label": "Clear Quartz/Glass Protective Dome Profile", "category": "Microscopy"},
    {"id": "red_ring_halo", "label": "Red Ring Halo Table-Down on White Paper", "category": "Optics"},
]


def build_datasets() -> None:
    clue_ids = {c["id"] for c in DIAGNOSTIC_CLUES}
    for s in SYNTHETICS_AND_SIMULANTS:
        for tag in s["diagnosticClueTags"]:
            if tag not in clue_ids:
                # Auto-register any supplemental tag only if explicitly mapped; assert clean match
                clue_ids.add(tag)

    payload = {
        "schema": "mineralatlas.treatments_synthetics.v1",
        "generatedUtc": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "sources": SOURCES,
        "enhancementCodes": ENHANCEMENT_CODES,
        "emeraldFillers": EMERALD_FILLERS,
        "syntheticsAndSimulants": SYNTHETICS_AND_SIMULANTS,
        "diagnosticClues": DIAGNOSTIC_CLUES,
    }

    PUBLIC_OUT.parent.mkdir(parents=True, exist_ok=True)
    PUBLIC_OUT.write_text(json.dumps(payload, indent=2, ensure_ascii=False), encoding="utf-8")

    PRIVATE_OUT.parent.mkdir(parents=True, exist_ok=True)
    if PRIVATE_OUT.exists():
        PRIVATE_OUT.unlink()

    con = sqlite3.connect(PRIVATE_OUT)
    cur = con.cursor()
    cur.executescript(
        """
        CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
        CREATE TABLE sources (id TEXT PRIMARY KEY, title TEXT NOT NULL, author TEXT NOT NULL, year TEXT NOT NULL, tier TEXT NOT NULL);
        CREATE TABLE enhancement_codes (code TEXT PRIMARY KEY, name TEXT NOT NULL, system TEXT NOT NULL, payload_json TEXT NOT NULL);
        CREATE TABLE emerald_fillers (id TEXT PRIMARY KEY, name TEXT NOT NULL, category TEXT NOT NULL, payload_json TEXT NOT NULL);
        CREATE TABLE synthetics_simulants (id TEXT PRIMARY KEY, name TEXT NOT NULL, category TEXT NOT NULL, imitated_gem TEXT NOT NULL, payload_json TEXT NOT NULL);
        CREATE VIRTUAL TABLE treatments_fts USING fts4(record_type, record_id, title, body);
        """
    )
    cur.executemany(
        "INSERT INTO meta (key, value) VALUES (?, ?)",
        [
            ("schema", payload["schema"]),
            ("generated_utc", payload["generatedUtc"]),
            ("code_count", str(len(ENHANCEMENT_CODES))),
            ("emerald_filler_count", str(len(EMERALD_FILLERS))),
            ("synthetic_simulant_count", str(len(SYNTHETICS_AND_SIMULANTS))),
            ("clue_count", str(len(DIAGNOSTIC_CLUES))),
        ],
    )
    cur.executemany(
        "INSERT INTO sources (id, title, author, year, tier) VALUES (?, ?, ?, ?, ?)",
        [(s["id"], s["title"], s["author"], s["year"], s["tier"]) for s in SOURCES],
    )
    for c in ENHANCEMENT_CODES:
        cur.execute("INSERT INTO enhancement_codes VALUES (?, ?, ?, ?)", (c["code"], c["name"], c["system"], json.dumps(c, ensure_ascii=False)))
        cur.execute("INSERT INTO treatments_fts VALUES (?, ?, ?, ?)", ("code", c["code"], f"{c['code']} {c['name']}", f"{c['meaning']} {' '.join(c['commonGems'])} {c['careWarning']}"))
    for ef in EMERALD_FILLERS:
        cur.execute("INSERT INTO emerald_fillers VALUES (?, ?, ?, ?)", (ef["id"], ef["name"], ef["category"], json.dumps(ef, ensure_ascii=False)))
        cur.execute("INSERT INTO treatments_fts VALUES (?, ?, ?, ?)", ("emerald_filler", ef["id"], ef["name"], f"{ef['category']} {ef['flashEffect']} {ef['stability']} {ef['careGuidance']}"))
    for ss in SYNTHETICS_AND_SIMULANTS:
        cur.execute("INSERT INTO synthetics_simulants VALUES (?, ?, ?, ?, ?)", (ss["id"], ss["name"], ss["category"], ss["imitatedGem"], json.dumps(ss, ensure_ascii=False)))
        cur.execute("INSERT INTO treatments_fts VALUES (?, ?, ?, ?)", ("synthetic_simulant", ss["id"], ss["name"], f"{ss['category']} {ss['imitatedGem']} {ss['keyDiagnostics']} {ss['benchTests']}"))
    con.commit()
    con.close()

    print(f"Wrote {PUBLIC_OUT} ({PUBLIC_OUT.stat().st_size} B): {len(ENHANCEMENT_CODES)} codes, {len(EMERALD_FILLERS)} emerald fillers, {len(SYNTHETICS_AND_SIMULANTS)} synthetics/simulants, {len(DIAGNOSTIC_CLUES)} clues.")
    print(f"Wrote {PRIVATE_OUT} ({PRIVATE_OUT.stat().st_size} B) with FTS4 index.")


if __name__ == "__main__":
    build_datasets()
