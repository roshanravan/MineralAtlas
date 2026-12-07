#!/usr/bin/env python3
"""
Builds the MineralAtlas v0.7.8 Gemstone Origins & Optical Phenomena dataset.

Outputs:
1. Redistribution-cleared public JSON:
   app/src/main/assets/knowledge/origins_phenomena.json
2. Private Scientific FTS4 SQLite database:
   .local/private-v02/laboratories/origins_phenomena.sqlite

Scientific Guardrail:
- Geographic origin is an expert laboratory opinion combining microscopy, trace-element
  chemistry (LA-ICP-MS / EDXRF), and spectroscopy (UV-Vis, FTIR, Raman, PL).
- Color appearance alone NEVER proves geographic origin.
"""

from __future__ import annotations

import datetime
import json
import pathlib
import sqlite3
from typing import Any

ROOT = pathlib.Path(__file__).resolve().parents[2]
PUBLIC_OUT = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "origins_phenomena.json"
PRIVATE_OUT = ROOT / ".local" / "private-v02" / "laboratories" / "origins_phenomena.sqlite"

SOURCES: list[dict[str, str]] = [
    {
        "id": "roshanravan_provenance",
        "title": "Power of Provenance: Story, Origin & Paperwork That Move Prices",
        "author": "Farshid Roshanravan",
        "year": "2025",
        "tier": "owner_original",
    },
    {
        "id": "origin_geology_facts",
        "title": "Gemstone Deposit Geology, Inclusion Suites & Trace-Element Signatures (Factual Compilation)",
        "author": "MineralAtlas Scientific Compilation",
        "year": "2026",
        "tier": "scientific_facts",
    },
    {
        "id": "optical_phenomena_physics",
        "title": "Optical Mineralogy & Gemological Phenomena Physics Reference",
        "author": "MineralAtlas Scientific Compilation",
        "year": "2026",
        "tier": "scientific_facts",
    },
]


def dep(
    did: str, name: str, country: str, primary_gems: list[str], geology: str,
    inclusions: str, chemistry: str, optical_uv: str, limitations: str,
) -> dict[str, Any]:
    return {
        "id": did, "name": name, "country": country, "primaryGems": primary_gems,
        "geology": geology, "inclusions": inclusions, "chemistry": chemistry,
        "opticalUv": optical_uv, "limitations": limitations,
    }


DEPOSITS: list[dict[str, Any]] = [
    dep("org_mogok_ruby", "Mogok (Ruby & Sapphire)", "Myanmar (Burma)", ["Ruby", "Blue Sapphire", "Spinel", "Peridot"],
        "Marble-Hosted (Metamorphic) & Alluvial", "Dense nested patches of short rutile silk ('treacle' / swirling growth), rounded calcite, dolomite, apatite, sphene, hexagonal growth zoning.",
        "Very low Iron (Fe), elevated Chromium (Cr), low Vanadium (V) — marble-type chemistry.",
        "Strong to very strong red LWUV fluorescence (minimal iron quenching).",
        "Overlaps chemically with Vietnam (Luc Yen) & Tajikistan marble rubies; trace-element LA-ICP-MS + inclusion microscopy required."),
    dep("org_mong_hsu_ruby", "Mong Hsu", "Myanmar (Burma)", ["Ruby"],
        "Marble-Hosted (Metamorphic)", "Dark violet-blue central core (usually dissolved by heat), white cloud/snowflake boehmite-rutile clusters, fluorite, flux-healed fractures common.",
        "Low Fe, elevated Cr & Ti (Ti produces dark central core prior to heating).",
        "Moderate to strong red LWUV (slightly lower than classic Mogok).",
        "Most commercial stones are heated (often with flux residue H(a)–H(c)); verify unheated claims strictly."),
    dep("org_montepuez_ruby", "Montepuez (Cabo Delgado)", "Mozambique", ["Ruby"],
        "Amphibole-Related Metamorphic & Secondary Gravel", "Greenish/brownish amphibole needles, reflective iridescent mica platelets, hexagonal/pseudo-hexagonal rutile platelets, dark opaque sulfide/pyrite crystals with tension halos.",
        "Low-to-moderate Fe (higher than Mogok, lower than Thai basaltic) — wide overlap from marble-like fluorescence to iron-rich.",
        "Weak to strong red LWUV depending on Fe content (low-Fe 'Maninge Nice' vs. higher-Fe 'Mugloto').",
        "Low-Fe Mozambique rubies can visually rival Mogok rubies; color NEVER separates Mozambique from Myanmar — amphibole/mica inclusions & LA-ICP-MS are decisive."),
    dep("org_thai_cambodia_ruby", "Chanthaburi / Trat & Pailin", "Thailand / Cambodia", ["Ruby", "Blue Sapphire"],
        "Basalt-Hosted (Alkali Basalt)", "Distinct dark opaque pyrrhotite/garnet/plagioclase crystals surrounded by circular 'saturn-ring' tension discs, complete absence of rutile silk, twin planes.",
        "High Iron (Fe), low Vanadium (V) — classic basaltic trace signature.",
        "Weak to inert LWUV (high iron strongly quenches red fluorescence); darker purplish/brownish-red tone.",
        "High-Fe basaltic rubies from Thailand/Cambodia overlap with some Madagascar/Australian basaltic corundum; heat treatment is routine."),
    dep("org_winza_ruby", "Winza", "Tanzania", ["Ruby", "Sapphire"],
        "Metamorphic (Mafic / Amphibolite)", "Long orange-brown hair-like fibers, bluish color zones inside red crystals, angular growth bands.",
        "Moderate Fe, low Ga, distinctive Cr/Fe ratio.",
        "Weak to moderate red LWUV.",
        "Can overlap with Mozambique; microscopy + LA-ICP-MS required."),
    dep("org_luc_yen_ruby_spinel", "Luc Yen", "Vietnam", ["Ruby", "Cobalt Spinel", "Red/Pink Spinel"],
        "Marble-Hosted (Metamorphic)", "Calcite, phlogopite, boehmite needles, blue color clouds in ruby; octahedral negative crystals in neon/cobalt spinel.",
        "Marble-type low Fe ruby; Co2+-bearing vivid blue spinel with low Fe.",
        "Strong red LWUV in ruby & red spinel; Chelsea filter flashes red on cobalt spinel.",
        "Marble rubies overlap with Mogok; cobalt spinel must be lab-verified to exclude Verneuil synthesis or Co-diffusion."),
    dep("org_kashmir_sapphire", "Paddar Valley (Kashmir)", "India (Jammu & Kashmir)", ["Blue Sapphire"],
        "Metamorphic / Pegmatite-Skarn Contact", "Diagnostic ultra-fine milky 'velvety' dust/silk bands, snowballs/streamers, tourmaline, pargasite needles, zircon crystals without dark halos.",
        "Distinctive low Fe, low Ga, elevated Ti/Mg/Be-free metamorphic signature.",
        "Inert to weak reddish-orange LWUV; legendary sleepy velvety dispersion without dark extinction.",
        "Madagascar (Ilakaka/Bemainty) & Sri Lankan velvety sapphires closely mimic Kashmir visually! 'Kashmir' is STRICTLY a multi-analytical origin opinion, NEVER a color grade."),
    dep("org_sri_lanka_sapphire", "Ratnapura / Elahera (Ceylon)", "Sri Lanka", ["Blue Sapphire", "Padparadscha", "Fancy Sapphire", "Alexandrite", "Cat's Eye", "Spinel"],
        "Metamorphic Alluvial Gravels ('Illam')", "Long slender intact rutile silk needles (broken/dotted if heated), zircon crystals with dark brown 'halo' stress discs, negative crystals with CO2 bubbles, fingerprints.",
        "Low-to-moderate Fe, low Ga (classic metamorphic signature).",
        "Often glows weak orange-red/apricot LWUV (especially low-Fe Ceylon blue & yellow sapphires).",
        "Strong overlap with Madagascar (Ilakaka) due to shared Gondwana geology! Labs require detailed LA-ICP-MS + inclusions and sometimes report 'Sri Lanka or Madagascar'."),
    dep("org_madagascar_sapphire", "Ilakaka, Didy & Bemainty", "Madagascar", ["Blue Sapphire", "Padparadscha", "Pink Sapphire", "Ruby", "Demantoid"],
        "Metamorphic Alluvial & Basaltic", "Dense velvety dust clouds (Bemainty can mimic Kashmir!), zircon halos, fingerprints, monazite/apatite crystals, angular zoning.",
        "Metamorphic low-to-moderate Fe (Ilakaka/Bemainty) OR high-Fe basaltic (northern Madagascar).",
        "Variable LWUV (inert to weak orange-red in metamorphic stones).",
        "Geologically linked to Sri Lanka (Gondwana); origin calls require full trace-element & microscopic analysis."),
    dep("org_montana_sapphire", "Yogo Gulch & Rock Creek (Montana)", "United States", ["Blue Sapphire", "Teal / Parti Sapphire"],
        "Igneous Lamprophyre (Yogo) & Alluvial Secondary (Rock Creek)", "Yogo: flat tabular crystals, very clean, rutile silk rare; Rock Creek: fine silk, rutile needles, negative crystals, subtle teal/greenish-blue zoning.",
        "Moderate-to-high Fe, intermediate Ga (distinct magmatic/hybrid signature).",
        "Usually inert LWUV; Yogo sapphires are famously unheated cornflower blue.",
        "Rock Creek stones are frequently heat-treated; verify unheated status via intact silk/microscopy."),
    dep("org_australia_sapphire", "Anakie / New England", "Australia", ["Blue Sapphire", "Parti Green/Yellow Sapphire"],
        "Basalt-Hosted Alluvial", "Dense angular hexagonal color banding, dark iron-rich greenish-blue dichroism, plagioclase/columbite/uranpyrochlore crystals, strong rutile silk.",
        "High Iron (Fe) & elevated Gallium (Ga) — classic magmatic basalt signature.",
        "Inert LWUV; strong 450 nm Fe absorption band.",
        "Overlaps chemically with basaltic sapphires from Thailand, Cambodia, Nigeria, and China."),
    dep("org_muzo_colombia", "Muzo, Chivor & Coscuez (Boyacá)", "Colombia", ["Emerald"],
        "Hydrothermal Black Shale / Carbonate Veins (Sedimentary-Hydrothermal!)", "Diagnostic JAGGED / SPINY THREE-PHASE INCLUSIONS (brine liquid + CO2/CH4 gas bubble + halite cube!), parisite (Muzo), pyrite (Chivor), calcite rhombs, 'gota de aceite' (oil-drop) optical effect.",
        "Very low Iron (Fe), elevated Cr & V, distinctive oxygen isotope & Li/Cs/Rb trace signature.",
        "Inert to weak red LWUV (low iron quenching); vivid bluish-green to pure green.",
        "Jagged three-phase inclusions also occur in Afghanistan (Panjshir) & China (Davdar)! Confirm via trace chemistry (LA-ICP-MS) + oxygen isotopes."),
    dep("org_kafubu_zambia", "Kafubu Area (Kagem / Grizzly)", "Zambia", ["Emerald"],
        "Metamorphic-Hydrothermal (Pegmatite / Talc-Magnetite Schist)", "Rectangular/blocky two-phase fluid inclusions, dark brown biotite/phlogopite mica platelets, tremolite/actinolite needles, magnetite.",
        "Higher Iron (Fe), elevated Cs & Li — schist-hosted signature.",
        "Inert LWUV (iron-quenched); slightly cooler bluish-green tone and typically higher clarity than Colombian.",
        "Overlaps with Brazilian (Itabira/Bahia) & Ethiopian schist-hosted emeralds; LA-ICP-MS Li/Cs/Fe ratios distinguish reliably."),
    dep("org_brazil_emerald", "Bahia, Itabira & Goiás (Santa Terezinha)", "Brazil", ["Emerald"],
        "Schist-Hosted Metamorphic & Pegmatite", "Biotite mica platelets, talc, carbonate rhombs, dolomite, pyrite, two-phase cavities.",
        "Moderate-to-high Fe, variable V/Cr ratio (some Bahia stones are V-dominant!).",
        "Inert LWUV.",
        "Overlaps with Zambia & Madagascar; trace chemistry required for definitive origin calls."),
    dep("org_panjshir_emerald", "Panjshir Valley", "Afghanistan", ["Emerald"],
        "Hydrothermal Shear-Zone Metamorphic", "Elongated jagged multiphase inclusions (with multiple daughter salt crystals — can resemble Colombian three-phase!), fine needles, pyrite.",
        "Low-to-moderate Fe, distinct Sc/Cr/V/Li trace pattern.",
        "Inert to weak red LWUV.",
        "Multiphase inclusions closely mimic Colombian emeralds — trace chemistry is essential."),
    dep("org_shakiso_emerald", "Shakiso (Sebadu)", "Ethiopia", ["Emerald"],
        "Schist-Hosted Metamorphic", "Rectangular/blocky two-phase inclusions, mica platelets, wispy growth tubes — often very clean with vivid color.",
        "Low-to-moderate Fe, elevated alkali (Cs/Rb/Na) profile distinct from Zambia & Brazil.",
        "Inert LWUV.",
        "Can closely mimic Zambian and Brazilian emeralds visually; LA-ICP-MS separates cleanly."),
    dep("org_sandawana_emerald", "Sandawana", "Zimbabwe", ["Emerald"],
        "Schist-Hosted Pegmatite Contact", "Diagnostic tangled fibrous tremolite/actinolite needles ('hair-like fibers'), albite, intense saturated green even in small melee sizes.",
        "High Cr, elevated Li/Cs/Na.",
        "Inert LWUV.",
        "Mostly small sizes (<1 ct); classic tremolite needle mats are highly characteristic."),
    dep("org_paraiba_brazil", "São José da Batalha (Paraíba & Rio Grande do Norte)", "Brazil", ["Paraíba Tourmaline"],
        "Granitic Pegmatite (Cu-bearing)", "Liquid-filled trichites, hollow growth tubes, microscopic native copper platelets/dendrites (classic Brazilian diagnostic!).",
        "High Copper (Cu) & Manganese (Mn), elevated Zn/Bi/Pb trace ratios compared to African deposits.",
        "Inert LWUV; intense neon glow from Cu2+.",
        "LMHC IS #6 defines Paraíba by Cu content regardless of origin; LA-ICP-MS Bi/Pb/Ga/Sr ratios separate Brazil vs. Mozambique vs. Nigeria."),
    dep("org_mavuco_mozambique", "Mavuco (Alto Ligonha)", "Mozambique", ["Paraíba Tourmaline", "Morganite", "Aquamarine"],
        "Alluvial & Granitic Pegmatite", "Liquid feathers, growth tubes, occasional copper platelets, larger clean crystals than Brazil.",
        "Cu + Mn bearing; trace Ga/Sr/Pb ratios distinguish from Paraíba State (Brazil).",
        "Inert LWUV; routinely heated to remove purple Mn3+ tone.",
        "Often requires LA-ICP-MS to separate Mozambique from Brazil when high Cu saturation is present."),
    dep("org_nigeria_paraiba", "Oyo State (Edeko)", "Nigeria", ["Paraíba Tourmaline", "Blue Sapphire", "Aquamarine"],
        "Pegmatite", "Trichites, liquid veils, clean medium-to-pastel neon blue/violetish crystals.",
        "Cu + Mn bearing; distinct Pb/Bi/Ga trace signature.",
        "Inert LWUV.",
        "Overlaps visually with pale Brazilian & Mozambican stones; LA-ICP-MS required for origin."),
    dep("org_mahenge_spinel", "Mahenge (Ipanko)", "Tanzania", ["Red/Neon Pink Spinel", "Ruby"],
        "Marble-Hosted (Metamorphic)", "Octahedral negative crystals, iron-stained fissures, dolomitic marble host.",
        "Very low Fe, elevated Cr & Zn — produces vivid neon pink/red glow.",
        "Strong red LWUV fluorescence.",
        "Visually rivals Myanmar (Namya/Man Sin) 'Jedi' spinels; origin requires trace-element LA-ICP-MS."),
    dep("org_pamir_spinel", "Kuhi-i-Lal (Pamir Mountains)", "Tajikistan", ["Pink/Red Spinel ('Balas Ruby')"],
        "Marble-Hosted (High-Grade Metamorphic)", "Large historic crystals (crown-jewel 'Balas rubies' such as Timur Ruby!), octahedral negative crystals, calcite/forsterite.",
        "Low Fe, moderate Cr, characteristic trace Mg/Zn/V ratios.",
        "Strong red LWUV.",
        "Historic provenance milestone; overlaps with Mogok/Mahenge without trace chemistry."),
    dep("org_merelani_tanzanite", "Merelani Hills (Manyara)", "Tanzania", ["Tanzanite", "Tsavorite Garnet", "Green Grossular"],
        "Graphitic Gneiss / Hydrothermal Metamorphic", "Graphite platelets, actinolite/tremolite needles, fluid feathers — SOLE commercial deposit of Tanzanite worldwide!",
        "Vanadium (V3+) chromophore in Zoisite & Tsavorite.",
        "Inert LWUV; extreme pleochroism (blue/violet/burgundy unheated; blue/violet heated).",
        "Single known commercial origin for Tanzanite; Tsavorite also occurs across the border in Kenya (Tsavo) & Madagascar."),
    dep("org_tsavo_kenya", "Tsavo / Taita-Taveta", "Kenya", ["Tsavorite Garnet", "Ruby", "Sapphire"],
        "Graphitic Metamorphic Belt (Mozambique Belt)", "Fine silk needles, graphite, pyrite, calcite crystals.",
        "Vanadium (V) +/- Chromium (Cr) in calcium-aluminum grossular.",
        "Inert LWUV; isotropic SR.",
        "Shares Mozambique Belt geology with Merelani (Tanzania) & Madagascar."),
    dep("org_urals_demantoid_alex", "Ural Mountains (Bobrovka / Tokovaya)", "Russia", ["Demantoid Garnet", "Alexandrite", "Emerald"],
        "Ultramafic Serpentinite (Demantoid) & Mica Schist (Alexandrite)", "Classic radiating golden chrysotile 'horsetail' inclusions in Demantoid; fine fingerprints & dramatic daylight-green to incandescent-red shift in Alexandrite.",
        "Cr-bearing andradite (Demantoid); Cr-bearing chrysoberyl with low Fe (Alexandrite).",
        "Demantoid: inert + 0.057 dispersion; Alexandrite: strong red LWUV/SWUV.",
        "Horsetail inclusions also occur in Italy & Iran — verify trace chemistry for Russian origin calls."),
    dep("org_namibia_mandarin_demantoid", "Kunene River & Erongo", "Namibia", ["Mandarin Spessartine Garnet", "Demantoid Garnet", "Tourmaline"],
        "Metamorphic Skarn & Pegmatite", "Shredded-veil liquid inclusions in Mandarin Spessartine; Namibian Demantoid is clean and typically LACKS horsetail inclusions.",
        "High Mn2+ / very low Fe in Kunene Mandarin garnet.",
        "Inert LWUV; vivid pure orange.",
        "Nigerian & Mozambican spessartines overlap visually — geographic origin is rarely verifiable for spessartine."),
    dep("org_lightning_ridge_opal", "Lightning Ridge (NSW)", "Australia", ["Black Opal", "Dark Opal"],
        "Sedimentary (Cretaceous Claystone / Sandstone)", "Dark natural potch backing, vibrant stable play-of-color (non-hydrophane — ~5–6% water, high stability!).",
        "Amorphous hydrated silica (SiO2·nH2O) with uniform 150–300 nm spheres.",
        "Often shows weak-to-strong white/greenish LWUV + short phosphorescence.",
        "Verify solid natural backing vs. opal doublet/triplet and smoke-treated Ethiopian black opal."),
    dep("org_welo_opal", "Welo (Wollo Province)", "Ethiopia", ["Hydrophane Precious Opal", "Crystal Opal", "Play-of-Color Opal"],
        "Volcanic Rhyolitic Tuff (Nodular)", "Digit/honeycomb play-of-color patterns; HYDROPHANE (absorbs water/oils and can turn temporarily transparent!).",
        "Volcanic hydrated silica spheres (distinct trace Ba/Sr/Ca vs. Australian sedimentary opal).",
        "Often strong chalky white/greenish LWUV.",
        "Smoke- or sugar-treated Ethiopian opals imitate Australian Black Opal — verify natural bodytone & hydrophane behavior."),
    dep("org_hpakan_jadeite", "Hpakan (Kachin State)", "Myanmar (Burma)", ["Imperial Jadeite Jade", "Lavender Jadeite", "Maw-Sit-Sit"],
        "High-Pressure / Low-Temperature Subduction Serpentinite", "Interlocking fibrous-to-granular NaAlSi2O6 mosaic, Cr-rich vivid translucent 'Imperial' green veins.",
        "Pure jadeite end-member + Cr3+ (classic 437 nm Fe + Cr doublet).",
        "Type A untreated is inert; Type B polymer-impregnated glows chalky blue-white LWUV.",
        "Guatemala (Motagua Valley) also yields fine green/blue-green jadeite; FTIR is MANDATORY to separate Type A from Type B/C."),
    dep("org_nishapur_turquoise", "Nishapur (Khorasan)", "Iran (Persia)", ["Turquoise"],
        "Hydrothermal / Supergene Altered Trachyte", "Dense, fine-grained, high-polish robin's-egg blue to sky-blue nodules with minimal or delicate dark brown/black limonite matrix — 2,000+ year historical benchmark.",
        "Low-iron copper aluminum phosphate (CuAl6(PO4)4(OH)8·4H2O).",
        "Weak greenish-yellow to pale blue LWUV.",
        "Visually overlaps with Sleeping Beauty (Arizona) & Hubei (China); origin determination is rarely offered by major labs without rock matrix."),
    dep("org_badakhshan_lapis", "Sar-e-Sang (Badakhshan)", "Afghanistan", ["Lapis Lazuli"],
        "Contact-Metamorphic Marble", "Intense deep royal ultramarine lazurite with fine golden pyrite flecks and minimal white calcite — mined continuously for >6,000 years.",
        "Sulfur-rich lazurite + pyrite + minor calcite/diopside.",
        "Calcite specks glow bright orange-pink LWUV.",
        "Verify against dyed calcite-rich Chilean/Russian material and synthetic Gilson lapis."),
    dep("org_san_benito_benitoite", "San Benito County (Dallas Gem Mine)", "United States (California)", ["Benitoite"],
        "Hydrothermal Natrolite Veins in Blueschist/Serpentinite", "White natrolite matrix, crossite/neptunite needles — sole gem-quality deposit worldwide.",
        "Barium titanium ring silicate (BaTiSi3O9).",
        "LWUV: Inert; SWUV: INTENSE electric chalky blue + 0.046 fire!",
        "Single known commercial gem locality."),
    dep("org_argyle_diamond", "Argyle Mine (Historic, 1983–2020)", "Australia (Western Australia)", ["Pink Diamond", "Red Diamond", "Champagne / Cognac Diamond"],
        "Lamproite Pipe (High-Pressure Deformation)", "Dense brown/pink planar plastic-deformation graining lamellae (550 nm absorption band), Type IaAB.",
        "Aggregated nitrogen + plastic-deformation vacancy clusters (pink/red/brown); hydrogen-rich grays.",
        "Often moderate-to-strong blue LWUV.",
        "Mine closed in November 2020; authentic Argyle provenance relies on original Argyle Tender/lot documentation & laser inscription — pink color alone NEVER proves Argyle origin."),
    dep("org_golconda_diamond", "Golconda / Kollur (Historic)", "India", ["Type IIa Colorless Diamond", "Historic Blue/Pink Diamonds"],
        "Alluvial River Gravels (Krishna River)", "Historically celebrated for ultra-pure nitrogen-free Type IIa limpid transparency (e.g., Koh-i-Noor, Hope, Regent, Wittelsbach).",
        "Type IIa (nitrogen-free) or Type IIb (boron-bearing blue).",
        "Type IIa often inert or faint blue; Type IIb blue shows red/blue phosphorescence.",
        "CRITICAL GUARDRAIL: Type IIa purity occurs globally (Botswana, Lesotho, South Africa, Russia, Canada) AND in CVD/HPHT lab-grown diamonds! Type IIa NEVER proves historic Golconda origin without documented archival provenance."),
    dep("org_hematita_alexandrite", "Hematita (Minas Gerais)", "Brazil", ["Alexandrite"],
        "Pegmatite-Schist Metamorphic Contact", "Clean high-clarity crystals with vivid bluish-green (daylight) to purplish-red (incandescent) shift, fingerprints, two-phase inclusions.",
        "Balanced Cr3+ with low Fe3+.",
        "Strong red LWUV & SWUV.",
        "Overlaps with Russian Ural & Sri Lankan alexandrite; trace chemistry (Ga/Ge/Sn/Fe) required for origin opinion."),
    dep("org_ouro_preto_topaz", "Ouro Preto (Minas Gerais)", "Brazil", ["Imperial Topaz", "Euclase"],
        "Hydrothermal Kaolinized Quartz Veins", "Elongated two-phase liquid inclusions, tubular cavities, rich sherry/reddish-orange/pink-orange OH-rich topaz.",
        "Elevated Hydroxyl (OH-) relative to Fluorine (F-) raises RI (~1.63) & yields Imperial colors.",
        "Weak to moderate orange-yellow LWUV.",
        "Primary classic source of Imperial Topaz; pink Cr-topaz also occurs in Katlang (Pakistan)."),
]

OPTICAL_PHENOMENA: list[dict[str, Any]] = [
    {
        "id": "ph_asterism", "name": "Asterism (4-, 6- & 12-Ray Stars)", "diagramKey": "asterism",
        "mechanism": "Reflection/scattering of directional light off two, three, or six intersecting sets of fine oriented needle inclusions ('silk').",
        "structuralCause": "Trigonal/hexagonal rutile needles at 60°/120° produce 6-ray stars (star ruby/sapphire/rose quartz); two intersecting needle sets at 90° produce 4-ray stars (star garnet/diopside); dual rutile + hematite sets produce 12-ray stars.",
        "cuttingRequirement": "High-dome cabochon cut precisely perpendicular to the crystal c-axis (basal plane) so the star centers cleanly on the dome apex.",
        "viewingProtocol": "Single pinpoint incandescent/LED light overhead — star legs glide smoothly across the dome as the stone tilts.",
        "classicGems": ["Star Ruby", "Star Sapphire", "Star Rose Quartz", "Star Almandine Garnet (4/6-ray)", "Black Star Diopside (4-ray)"],
        "caution": "Beware Linde/Verneuil synthetic star corundum (overly sharp painted-on rays, curved striae, flat matte unpolished base) and titanium surface-diffused stars.",
    },
    {
        "id": "ph_chatoyancy", "name": "Chatoyancy (Cat's Eye Effect)", "diagramKey": "chatoyancy",
        "mechanism": "Reflection of light perpendicular to a single dense parallel array of microscopic needles, fibers, or hollow growth tubes.",
        "structuralCause": "Fine parallel silk channels/needles (cymophane chrysoberyl), fibrous quartz pseudomorph after crocidolite (tiger's eye), or hollow tubes (tourmaline/apatite/aquamarine).",
        "cuttingRequirement": "High-dome oval or round cabochon with base parallel to the needle direction so the crisp bright band runs perpendicular to the needles.",
        "viewingProtocol": "Single overhead pinpoint light; side-lighting a fine chrysoberyl reveals the 'milk-and-honey' contrast (one half milky, one half honey-colored).",
        "classicGems": ["Cat's Eye Chrysoberyl (Cymophane)", "Tiger's Eye / Hawk's Eye", "Cat's Eye Tourmaline", "Cat's Eye Apatite", "Cat's Eye Scapolite", "Cat's Eye Alexandrite"],
        "caution": "Separate from synthetic fiber-optic glass ('Cathay stone') which shows honeycomb fiber cross-section along the base/girdle and low RI/SG.",
    },
    {
        "id": "ph_color_change", "name": "Color Change (Alexandrite Effect)", "diagramKey": "color_change",
        "mechanism": "Selective spectral absorption creating TWO balanced transmission windows (one in blue-green ~500 nm, one in red ~650 nm) separated by a strong ~580 nm yellow-orange absorption band.",
        "structuralCause": "Chromium (Cr3+) and/or Vanadium (V3+) ions in specific crystal-field environments. Daylight (blue-green rich) shifts appearance to green/teal; incandescent light (red-rich) shifts it to purplish-red.",
        "cuttingRequirement": "Faceted to optimize path length and pleochroism without dark extinction.",
        "viewingProtocol": "Compare under standardized Daylight-equivalent (~5500–6500K) vs. Incandescent (~2700K) illumination — NOT cool white LEDs!",
        "classicGems": ["Alexandrite (Chrysoberyl)", "Color-Change Garnet (Pyrope–Spessartine)", "Color-Change Sapphire", "Color-Change Diaspore (Zultanite)", "Color-Change Spinel", "Color-Change Fluorite"],
        "caution": "Do NOT confuse true Color Change (illumination shift) with Pleochroism (viewing-angle shift) or synthetic Vanadium flame-fusion 'alexandrite-like' sapphire!",
    },
    {
        "id": "ph_play_of_color", "name": "Play-of-Color (Opalescence / Diffraction)", "diagramKey": "play_of_color",
        "mechanism": "3D Bragg optical diffraction of white light by orderly stacked layers of uniform sub-microscopic amorphous silica spheres (150–300 nm diameter).",
        "structuralCause": "Sphere diameter governs maximum diffracted wavelength: smaller spheres (~150 nm) diffract violet/blue; larger spheres (~250–300 nm) diffract prized spectral red!",
        "cuttingRequirement": "Cabochon or freeform cut parallel to the precious opal color bar.",
        "viewingProtocol": "Observe under gentle directional light while rocking the stone through 360° to check rolling flash, directional dead zones, and pattern (harlequin, pinfire, broadflash).",
        "classicGems": ["Australian Black / White / Boulder Opal", "Ethiopian Welo Opal", "Mexican Fire Opal (play-of-color)"],
        "caution": "Distinct from simple milky 'opalescence' (Rayleigh scattering); inspect girdle for doublet/triplet seams and lizard-skin synthetic patterns.",
    },
    {
        "id": "ph_adularescence", "name": "Adularescence (Floating Moonstone Sheen)", "diagramKey": "adularescence",
        "mechanism": "Rayleigh/Mie scattering and thin-film interference of light across alternating ultra-thin exsolution lamellae of orthoclase and albite feldspar.",
        "structuralCause": "Thin lamellae (<100 nm) scatter electric blue light ('blue sheen moonstone'); thicker lamellae scatter silvery-white sheen.",
        "cuttingRequirement": "High-dome cabochon oriented carefully relative to the lamellar exsolution plane so the glowing billow floats across the apex.",
        "viewingProtocol": "View under soft directional light while tilting; true adularescence appears to hover just beneath the polished surface.",
        "classicGems": ["Orthoclase Moonstone (Adularia)", "Rainbow Moonstone (Transparent Labradorite)"],
        "caution": "Do NOT confuse with artificial 'Opalite' man-made glass (shows isotropic orange glow in transmitted light & gas bubbles).",
    },
    {
        "id": "ph_labradorescence", "name": "Labradorescence (Schiller Interference)", "diagramKey": "labradorescence",
        "mechanism": "Constructive thin-film optical interference from sub-microscopic Bøggild exsolution lamellae in intermediate plagioclase feldspar (~An50–An60).",
        "structuralCause": "Regular lamellar spacing (~100–250 nm) creates vivid metallic flashes of blue, green, gold, orange, or violet at specific critical reflection angles.",
        "cuttingRequirement": "Flat-to-low-dome cabochon or tablet cut parallel to the lamellar reflection plane.",
        "viewingProtocol": "Tilt gently under diffused light to catch the sharp angular flash.",
        "classicGems": ["Labradorite", "Spectrolite (Finland)", "Rainbow Moonstone (White Labradorite)"],
        "caution": "Color flashes vanish completely when viewed outside the reflection plane.",
    },
    {
        "id": "ph_aventurescence", "name": "Aventurescence (Metallic Spangle)", "diagramKey": "aventurescence",
        "mechanism": "Specular glitter/sparkle reflected from oriented flat microscopic metallic or mica platelets suspended inside a transparent/translucent host.",
        "structuralCause": "Copper platelets (Oregon sunstone), hematite/goethite platelets (Indian/Norwegian sunstone), or green Cr-fuchsite mica platelets (green aventurine quartz).",
        "cuttingRequirement": "Faceted or cabochon oriented so the flat faces of the platelets face up toward the viewer.",
        "viewingProtocol": "Oblique overhead light + 10× loupe reveals individual glistening metallic discs.",
        "classicGems": ["Oregon Copper Sunstone", "Hematite Sunstone", "Aventurine Quartz", "Bloodshot Iolite"],
        "caution": "Goldstone glass imitates sunstone using synthetic triangular copper crystals in isotropic glass.",
    },
    {
        "id": "ph_iridescence_orient", "name": "Iridescence & Pearl Orient", "diagramKey": "iridescence",
        "mechanism": "Thin-film optical interference & diffraction across stacked translucent microscopic aragonite platelets (nacre) or ultra-thin internal cleavage films.",
        "structuralCause": "Concentric ~300–500 nm aragonite nacre tablets in pearls & ammolite shells; micro-layered iron oxides in fire agate.",
        "cuttingRequirement": "Natural spherical/baroque pearl surface or thin shell cabochon (ammolite, fire agate).",
        "viewingProtocol": "Diffused daylight or daylight-balanced fluorescent light reveals shimmering rainbow overtones.",
        "classicGems": ["Natural & Cultured Pearls (Orient)", "Ammolite", "Fire Agate", "Iris Quartz / Rainbow Obsidian"],
        "caution": "Do NOT confuse genuine nacre orient with artificial titanium-vapor PVD coatings ('Mystic Topaz').",
    },
    {
        "id": "ph_dispersion", "name": "Dispersion (Spectral Fire)", "diagramKey": "dispersion",
        "mechanism": "Refractive index varies by wavelength (blue light bends more steeply than red light — Cauchy dispersion), splitting white light into spectral flashes.",
        "structuralCause": "Quantified as n(B, 686.7 nm) − n(G, 430.8 nm): Sphalerite (0.156), Synthetic Moissanite (0.104), CZ (0.060), Demantoid (0.057), Sphene (0.051), Benitoite (0.046), Diamond (0.044), Zircon (0.039).",
        "cuttingRequirement": "Precision-proportioned crown angles & facet geometry returning dispersed rays through the crown facets.",
        "viewingProtocol": "Spotlighting / pinpoint lights maximize crisp spectral fire; diffused light emphasizes brilliance/bodycolor.",
        "classicGems": ["Diamond", "Demantoid Garnet", "Sphene (Titanite)", "Benitoite", "Zircon", "Sphalerite", "Synthetic Moissanite"],
        "caution": "Excessive rainbow fire in a colorless stone with back-facet doubling is a red flag for Synthetic Moissanite (0.104 vs. Diamond 0.044).",
    },
    {
        "id": "ph_pleochroism", "name": "Pleochroism (Dichroism & Trichroism)", "diagramKey": "pleochroism",
        "mechanism": "Differential absorption of polarized light vibrating along distinct crystallographic axes in anisotropic (doubly refractive) crystals.",
        "structuralCause": "Uniaxial crystals (trigonal/tetragonal/hexagonal) show up to 2 colors (dichroism); biaxial crystals (orthorhombic/monoclinic/triclinic) show up to 3 colors (trichroism). Isotropic (cubic/amorphous) gems NEVER show pleochroism!",
        "cuttingRequirement": "Cutters orient tables perpendicular or parallel to the optic axis to showcase the richest hue (e.g., orienting sapphire away from greenish axis; tourmaline parallel to c-axis).",
        "viewingProtocol": "Examine through a calcite or polarizing dichroscope while rotating the stone through all orientations.",
        "classicGems": ["Andalusite (naked-eye mosaic!)", "Iolite", "Tanzanite", "Alexandrite", "Kunzite", "Tourmaline", "Ruby & Sapphire"],
        "caution": "Strong pleochroism immediately rules out isotropic gems (Garnet, Spinel, Diamond, Glass, CZ).",
    },
    {
        "id": "ph_tenebrescence", "name": "Tenebrescence (Reversible Photochromism)", "diagramKey": "tenebrescence",
        "mechanism": "Reversible color change triggered by exposure to UV light (trapping electrons at vacancy centers) and reversed by visible light or gentle heat.",
        "structuralCause": "Sulfur-chlorine defect centers in Hackmanite (sodalite) and certain Tugtupite / Chameleon diamonds (thermochromic/photochromic).",
        "cuttingRequirement": "Faceted or cabochon; display in dark box before UV demonstration.",
        "viewingProtocol": "Expose to SWUV/LWUV for 30–60 seconds to watch pale gray/pink deepen to rich raspberry-purple, then slowly fade under daylight.",
        "classicGems": ["Hackmanite (Sodalite)", "Tugtupite", "Chameleon Diamond (thermo/photochromic)", "Rare Unstable Orange Sapphire"],
        "caution": "In commercial sapphires/topaz, undesirable fading under light is a stability defect — labs perform formal fade tests on Padparadscha & yellow sapphires.",
    },
    {
        "id": "ph_luminescence", "name": "Fluorescence & Phosphorescence", "diagramKey": "luminescence",
        "mechanism": "Absorption of high-energy UV photons (LWUV 365 nm / SWUV 254 nm) followed by emission of lower-energy visible light (fluorescence = instant; phosphorescence = continues after UV off).",
        "structuralCause": "Activator ions/defects (Cr3+ red in ruby/spinel/alexandrite; Eu2+ blue in fluorite; N3 blue in diamond; B/defect phosphorescence in Type IIb & HPHT diamonds); Iron (Fe) acts as a strong fluorescence quencher!",
        "cuttingRequirement": "Any cut or rough specimen.",
        "viewingProtocol": "Examine in a dark viewing cabinet under calibrated LWUV (365 nm) and SWUV (254 nm) with UV-protective eyewear; switch UV off to check phosphorescence.",
        "classicGems": ["Benitoite (blazing SWUV blue)", "Fluorite (LWUV blue-violet)", "Marble Ruby & Spinel (LWUV red)", "Diamond (N3 blue; Type IIb/HPHT phosphorescence)", "Kunzite"],
        "caution": "See v0.8.0 UV Fluorescence Atlas for full LWUV/SWUV diagnostic matrix.",
    },
    {
        "id": "ph_schiller", "name": "Schiller (Directional Internal Sheen)", "diagramKey": "schiller",
        "mechanism": "Bronze, silvery, or pearly metallic luster reflected from parallel sub-microscopic exsolution lamellae or oriented cleavage/twinning planes.",
        "structuralCause": "Oriented microscopic inclusions or exsolution lamellae in hypersthene, bronzite, sunstone, and moonstone.",
        "cuttingRequirement": "Cabochon cut parallel to the reflective plane.",
        "viewingProtocol": "Rock gently under overhead light to see metallic shimmer glide across the surface.",
        "classicGems": ["Bronzite / Hypersthene", "Sunstone", "Moonstone", "Labradorite", "Pietersite"],
        "caution": "Distinct from sharp linear chatoyancy (broader metallic flash across whole plane).",
    },
    {
        "id": "ph_silk_velvet", "name": "Silk Scattering & Milk-and-Honey Velvet", "diagramKey": "silk_velvet",
        "mechanism": "Soft internal Mie scattering from dense ultra-fine sub-microscopic rutile needles ('silk') or cloud bands diffusing light gently throughout the crystal.",
        "structuralCause": "Intact ultra-fine rutile needles/dust in unheated Kashmir & Ceylon sapphires and fine Burmese rubies soften harsh extinction without turning the stone opaque.",
        "cuttingRequirement": "Balanced pavilion depth allowing scattered light to illuminate dark zones.",
        "viewingProtocol": "Diffuse brightfield light + fiber-optic side light reveals delicate silky glow.",
        "classicGems": ["Kashmir Blue Sapphire", "Unheated Mogok Ruby", "Sri Lankan Velvety Sapphire", "Cymophane Chrysoberyl (Milk-and-Honey)"],
        "caution": "Excessive coarse silk reduces transparency and value; heating dissolves fine silk into dotted remnants.",
    },
]

PROVENANCE_CHECKLIST: list[dict[str, str]] = [
    {"id": "prov_lab_tier", "title": "1. Verify Independent Laboratory Tier & Currency", "detail": "Confirm report originates from a recognized gemological lab (GIA, SSEF, Gübelin, AGL, GRS) with matching report number, carat weight (to 0.01 ct), and millimeter dimensions."},
    {"id": "prov_separate_claims", "title": "2. Separate Color, Treatment & Origin Claims", "detail": "Never accept a trade color label ('Pigeon's Blood', 'Royal Blue', 'Paraíba') as proof of geographic origin or unheated status — verify all three lines independently on the certificate."},
    {"id": "prov_match_stone", "title": "3. Physically Match Stone to Report Plot / Photo", "detail": "Verify actual weight, L × W × D dimensions, cut shape, and internal inclusion landmarks against the certificate — switched stones are a classic fraud vector."},
    {"id": "prov_historic_chain", "title": "4. Audit Archival Provenance Chain (Estate / Signed / Historic)", "detail": "For claims like 'Golconda', 'Old Mine Kashmir', 'Argyle Tender', or signed houses (Cartier/VCA/Tiffany), require contemporaneous invoices, auction records, house archives, or laser inscriptions."},
    {"id": "prov_disclosure_match", "title": "5. Confirm Disclosure Completeness on Invoice", "detail": "Ensure the sales invoice explicitly states natural vs. lab-grown, all enhancements (H, F1–F3 oil/resin, Be-diffusion, HPHT), and any Special Care mandates."},
    {"id": "prov_retest_old", "title": "6. Recheck Outdated Reports (>5–10 Years Old)", "detail": "Older certificates predate modern beryllium diffusion, HPHT annealing, CVD diamond, and low-temperature heat detection protocols — re-verification protects high-value purchases."},
    {"id": "prov_origin_overlap", "title": "7. Respect Overlapping Origin Realities", "detail": "Understand that Gondwana sapphires (Sri Lanka vs. Madagascar) or marble rubies can overlap; reputable labs occasionally issue dual-origin or 'undetermined' opinions honestly."},
    {"id": "prov_red_flags", "title": "8. Screen for Paperwork Red Flags", "detail": "Watch for unverifiable in-house 'appraisals' substituting for lab reports, inflated retail replacement valuations used to imply wholesale bargain pricing, or missing online report lookup."},
]

DEPOSIT_COMPARISON_PRESETS: list[dict[str, Any]] = [
    {"id": "dcmp_ruby", "title": "Mogok vs. Mozambique vs. Thai Ruby", "depositIds": ["org_mogok_ruby", "org_montepuez_ruby", "org_thai_cambodia_ruby"]},
    {"id": "dcmp_sapphire", "title": "Kashmir vs. Sri Lanka vs. Madagascar vs. Montana Sapphire", "depositIds": ["org_kashmir_sapphire", "org_sri_lanka_sapphire", "org_madagascar_sapphire", "org_montana_sapphire"]},
    {"id": "dcmp_emerald", "title": "Colombia (Muzo) vs. Zambia (Kafubu) vs. Panjshir vs. Ethiopia", "depositIds": ["org_muzo_colombia", "org_kafubu_zambia", "org_panjshir_emerald", "org_shakiso_emerald"]},
    {"id": "dcmp_paraiba", "title": "Brazil (Paraíba) vs. Mozambique vs. Nigeria", "depositIds": ["org_paraiba_brazil", "org_mavuco_mozambique", "org_nigeria_paraiba"]},
]


def build_datasets() -> None:
    ids = {d["id"] for d in DEPOSITS}
    assert len(ids) == len(DEPOSITS)
    for p in DEPOSIT_COMPARISON_PRESETS:
        for did in p["depositIds"]:
            assert did in ids, f"Missing deposit {did}"

    payload = {
        "schema": "mineralatlas.origins_phenomena.v1",
        "generatedUtc": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "sources": SOURCES,
        "depositComparisonPresets": DEPOSIT_COMPARISON_PRESETS,
        "deposits": DEPOSITS,
        "opticalPhenomena": OPTICAL_PHENOMENA,
        "provenanceChecklist": PROVENANCE_CHECKLIST,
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
        CREATE TABLE deposits (id TEXT PRIMARY KEY, name TEXT NOT NULL, country TEXT NOT NULL, geology TEXT NOT NULL, payload_json TEXT NOT NULL);
        CREATE TABLE optical_phenomena (id TEXT PRIMARY KEY, name TEXT NOT NULL, diagram_key TEXT NOT NULL, payload_json TEXT NOT NULL);
        CREATE VIRTUAL TABLE origins_phenomena_fts USING fts4(record_type, record_id, title, body);
        """
    )
    cur.executemany(
        "INSERT INTO meta VALUES (?, ?)",
        [
            ("schema", payload["schema"]),
            ("generated_utc", payload["generatedUtc"]),
            ("deposit_count", str(len(DEPOSITS))),
            ("phenomena_count", str(len(OPTICAL_PHENOMENA))),
            ("provenance_count", str(len(PROVENANCE_CHECKLIST))),
        ],
    )
    cur.executemany("INSERT INTO sources VALUES (?, ?, ?, ?, ?)", [(s["id"], s["title"], s["author"], s["year"], s["tier"]) for s in SOURCES])
    for d in DEPOSITS:
        cur.execute("INSERT INTO deposits VALUES (?, ?, ?, ?, ?)", (d["id"], d["name"], d["country"], d["geology"], json.dumps(d, ensure_ascii=False)))
        cur.execute("INSERT INTO origins_phenomena_fts VALUES (?, ?, ?, ?)", ("deposit", d["id"], f"{d['name']} ({d['country']})", f"{' '.join(d['primaryGems'])} {d['geology']} {d['inclusions']} {d['chemistry']}"))
    for ph in OPTICAL_PHENOMENA:
        cur.execute("INSERT INTO optical_phenomena VALUES (?, ?, ?, ?)", (ph["id"], ph["name"], ph["diagramKey"], json.dumps(ph, ensure_ascii=False)))
        cur.execute("INSERT INTO origins_phenomena_fts VALUES (?, ?, ?, ?)", ("phenomenon", ph["id"], ph["name"], f"{ph['mechanism']} {ph['structuralCause']} {' '.join(ph['classicGems'])}"))
    con.commit()
    con.close()

    print(f"Wrote {PUBLIC_OUT} ({PUBLIC_OUT.stat().st_size} B): {len(DEPOSITS)} deposits, {len(OPTICAL_PHENOMENA)} optical phenomena, {len(PROVENANCE_CHECKLIST)} provenance checks.")
    print(f"Wrote {PRIVATE_OUT} ({PRIVATE_OUT.stat().st_size} B) with FTS4 index.")


if __name__ == "__main__":
    build_datasets()
