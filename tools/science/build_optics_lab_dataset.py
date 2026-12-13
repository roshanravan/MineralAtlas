#!/usr/bin/env python3
"""
Builds the MineralAtlas v0.8.0 Absorption Spectrum Atlas, UV Fluorescence Atlas &
Interactive Refractometer dataset.

Outputs:
1. Redistribution-cleared public JSON:
   app/src/main/assets/knowledge/optics_lab.json
2. Private Scientific FTS4 SQLite database:
   .local/private-v02/laboratories/optics_lab.sqlite

Scientific Guardrail:
- Wavelengths (nm), UV excitation peaks (LWUV 365 nm / SWUV 254 nm), and optical
  refractometer physics are verified physical measurements and laws of optics.
"""

from __future__ import annotations

import datetime
import json
import pathlib
import sqlite3
from typing import Any

ROOT = pathlib.Path(__file__).resolve().parents[2]
PUBLIC_OUT = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "optics_lab.json"
PRIVATE_OUT = ROOT / ".local" / "private-v02" / "laboratories" / "optics_lab.sqlite"

SOURCES: list[dict[str, str]] = [
    {
        "id": "spectroscopy_physics",
        "title": "Visible-Light Gemological Absorption Spectroscopy Reference (400–700 nm Verified Lines & Bands)",
        "author": "MineralAtlas Optical Physics Compilation",
        "year": "2026",
        "tier": "scientific_facts",
    },
    {
        "id": "uv_luminescence_ref",
        "title": "LWUV (365 nm) & SWUV (254 nm) Gemological Luminescence Diagnostic Reference",
        "author": "MineralAtlas Optical Physics Compilation",
        "year": "2026",
        "tier": "scientific_facts",
    },
    {
        "id": "refractometry_optics",
        "title": "Critical-Angle Gemological Refractometry & Uniaxial/Biaxial Optic Sign Determination",
        "author": "MineralAtlas Optical Physics Compilation",
        "year": "2026",
        "tier": "scientific_facts",
    },
]


def feat(wl: float, width: float, strength: str, kind: str = "line") -> dict[str, Any]:
    return {"wavelengthNm": wl, "widthNm": width, "strength": strength, "kind": kind}


SPECTRA: list[dict[str, Any]] = [
    {
        "id": "spec_ruby", "gemName": "Ruby (Corundum)", "chromophore": "Chromium (Cr3+)",
        "diagnosticSummary": "Classic Cr doublet at 694/692 nm (bright red emission in reflected light; dark in thick transmission), fine lines at 668 & 659 nm, broad green-yellow band 520–590 nm, and diagnostic blue triplet at 476, 475, 468 nm.",
        "features": [feat(694, 2, "strong", "emission"), feat(692, 2, "strong", "emission"), feat(668, 2, "weak"), feat(659, 2, "weak"), feat(555, 65, "strong", "band"), feat(476, 2, "strong"), feat(475, 2, "strong"), feat(468, 2, "moderate")],
        "keyBenchNote": "The 476/475/468 nm blue triplet separates Ruby from Red Spinel and Almandine Garnet in a hand spectroscope.",
    },
    {
        "id": "spec_emerald", "gemName": "Emerald (Beryl)", "chromophore": "Chromium (Cr3+) / Vanadium (V3+)",
        "diagnosticSummary": "Sharp Cr doublet at 683 & 680 nm, lines at 662, 646, 637 nm, broad yellow-orange absorption 580–630 nm, and violet cut-off below 430 nm.",
        "features": [feat(683, 2, "strong"), feat(680, 2, "strong"), feat(662, 2, "moderate"), feat(646, 2, "moderate"), feat(637, 2, "strong"), feat(605, 45, "moderate", "band"), feat(415, 30, "strong", "cutoff")],
        "keyBenchNote": "Fine red Cr lines around 683/680 nm distinguish Cr-bearing emerald from green glass and tourmaline; vanadium-only emeralds show weaker red lines.",
    },
    {
        "id": "spec_alexandrite", "gemName": "Alexandrite (Chrysoberyl)", "chromophore": "Chromium (Cr3+)",
        "diagnosticSummary": "Strong Cr doublet at 680/678 nm, lines at 665, 655, 645 nm, and a crucial broad yellow-orange band 550–630 nm creating balanced green & red transmission windows.",
        "features": [feat(680, 2, "strong"), feat(678, 2, "strong"), feat(665, 2, "weak"), feat(655, 2, "moderate"), feat(645, 2, "weak"), feat(585, 70, "strong", "band"), feat(420, 40, "strong", "cutoff")],
        "keyBenchNote": "The broad 585 nm central band is the physical engine of Alexandrite's daylight-green to incandescent-red color change.",
    },
    {
        "id": "spec_red_spinel", "gemName": "Red Spinel", "chromophore": "Chromium (Cr3+)",
        "diagnosticSummary": "Diagnostic 'organ-pipe' group of fluorescent red emission lines centered near 685 nm (686–675 nm) + broad green absorption band 490–595 nm (NO 475 nm ruby blue triplet!).",
        "features": [feat(686, 2, "strong", "emission"), feat(684, 2, "strong", "emission"), feat(675, 2, "moderate", "emission"), feat(656, 3, "moderate"), feat(540, 80, "strong", "band")],
        "keyBenchNote": "Organ-pipe red emission lines + absence of 476/475/468 nm triplet cleanly separate Red Spinel from Ruby.",
    },
    {
        "id": "spec_cobalt_spinel", "gemName": "Cobalt-Blue Spinel", "chromophore": "Cobalt (Co2+) + Iron",
        "diagnosticSummary": "Diagnostic Cobalt absorption trio: broad bands centered near 622, 580, and 550 nm (transmitting deep red -> Chelsea filter red!).",
        "features": [feat(622, 18, "strong", "band"), feat(580, 22, "strong", "band"), feat(550, 20, "strong", "band"), feat(459, 6, "moderate")],
        "keyBenchNote": "Natural cobalt spinel often shows a narrow 459 nm iron line alongside the Co bands; flame-fusion synthetic cobalt spinel lacks Fe and shows shifted intense bands at 635/580/544 nm.",
    },
    {
        "id": "spec_blue_sapphire", "gemName": "Blue Sapphire (Natural)", "chromophore": "Fe2+/Ti4+ IVCT + Fe3+",
        "diagnosticSummary": "Diagnostic sharp iron absorption line at 450 nm (often accompanied by 460 and 470 nm in iron-rich basaltic/Australian stones).",
        "features": [feat(450, 5, "strong"), feat(460, 4, "moderate"), feat(470, 4, "weak")],
        "keyBenchNote": "A distinct 450 nm line confirms natural iron-bearing sapphire (usually absent in flame-fusion synthetic blue sapphire; may be very weak in low-Fe Kashmir/Sri Lankan stones).",
    },
    {
        "id": "spec_yellow_green_sapphire", "gemName": "Yellow & Green Sapphire (Iron-Rich)", "chromophore": "Iron (Fe3+)",
        "diagnosticSummary": "Classic strong iron triplet in the blue-violet at 450, 460, and 470 nm (strongest in Australian/Thai green and yellow sapphires).",
        "features": [feat(450, 6, "strong"), feat(460, 5, "strong"), feat(470, 5, "moderate")],
        "keyBenchNote": "Immediately separates iron-bearing green/yellow sapphire from flame-fusion synthetic and golden beryl.",
    },
    {
        "id": "spec_almandine", "gemName": "Almandine & Rhodolite Garnet", "chromophore": "Iron (Fe2+)",
        "diagnosticSummary": "Unmistakable heavy Fe2+ triad: three broad strong bands at 505, 527, and 576 nm, plus weaker bands at 617 and 462 nm.",
        "features": [feat(617, 10, "weak", "band"), feat(576, 16, "strong", "band"), feat(527, 16, "strong", "band"), feat(505, 16, "strong", "band"), feat(462, 10, "moderate", "band")],
        "keyBenchNote": "One of the easiest diagnostic hand-spectroscope targets in gemology — separates Almandine/Rhodolite instantly from Ruby and Spinel.",
    },
    {
        "id": "spec_spessartine", "gemName": "Spessartine / Mandarin Garnet", "chromophore": "Manganese (Mn2+)",
        "diagnosticSummary": "Strong manganese bands in the blue-violet at 432, 424, and 412 nm (merging into violet cut-off), plus distinct bands at 462 and 485 nm.",
        "features": [feat(485, 8, "moderate", "band"), feat(462, 10, "moderate", "band"), feat(432, 10, "strong", "band"), feat(424, 8, "strong", "band"), feat(412, 12, "strong", "cutoff")],
        "keyBenchNote": "Strong 432/424/412 nm Mn series cleanly distinguishes Mandarin Spessartine from Hessonite and Citrine.",
    },
    {
        "id": "spec_demantoid", "gemName": "Demantoid Garnet (Andradite)", "chromophore": "Fe3+ + Cr3+",
        "diagnosticSummary": "Intense Fe3+ band at 443 nm (often cutting off violet completely), plus sharp Cr3+ lines near 693, 640, and 622 nm in fine green stones.",
        "features": [feat(693, 3, "moderate"), feat(640, 6, "moderate"), feat(622, 6, "moderate"), feat(443, 14, "strong", "band"), feat(415, 30, "strong", "cutoff")],
        "keyBenchNote": "443 nm iron cut-off separates Demantoid from Tsavorite, Peridot, and Emerald.",
    },
    {
        "id": "spec_peridot", "gemName": "Peridot (Olivine)", "chromophore": "Iron (Fe2+)",
        "diagnosticSummary": "Classic evenly spaced iron triplet in the blue at 453, 473, and 493 nm (plus weak 529 nm).",
        "features": [feat(529, 6, "weak"), feat(493, 7, "strong"), feat(473, 7, "strong"), feat(453, 8, "strong")],
        "keyBenchNote": "The clean 453/473/493 nm triplet is a textbook hand-spectroscope diagnostic for Peridot.",
    },
    {
        "id": "spec_sinhalite", "gemName": "Sinhalite", "chromophore": "Iron (Fe2+)",
        "diagnosticSummary": "Peridot-like iron spectrum PLUS an extra diagnostic band at 463 nm: 452, 463, 475, and 493 nm.",
        "features": [feat(526, 6, "weak"), feat(493, 7, "strong"), feat(475, 7, "strong"), feat(463, 6, "moderate"), feat(452, 8, "strong")],
        "keyBenchNote": "That fourth line at 463 nm cleanly distinguishes Sinhalite from greenish-brown Peridot.",
    },
    {
        "id": "spec_zircon", "gemName": "Zircon (High — Uranium Series)", "chromophore": "Trace Uranium (U4+)",
        "diagnosticSummary": "Famous razor-sharp U4+ absorption spectrum anchored by the iconic 653.5 nm line, plus 691, 662.5, 659, 589.5, 562.5, 537.5, 516, 484, and 432.5 nm!",
        "features": [feat(691, 2, "moderate"), feat(662.5, 2, "moderate"), feat(659, 2, "moderate"), feat(653.5, 2, "strong"), feat(589.5, 2, "moderate"), feat(562.5, 2, "moderate"), feat(537.5, 2, "strong"), feat(516, 2, "moderate"), feat(484, 2, "moderate"), feat(432.5, 2, "strong")],
        "keyBenchNote": "Even when only the 653.5 nm red line is visible (common in heat-treated blue zircon), it is uniquely diagnostic of Zircon!",
    },
    {
        "id": "spec_chrysoberyl", "gemName": "Yellow & Cat's Eye Chrysoberyl", "chromophore": "Iron (Fe3+)",
        "diagnosticSummary": "Strong broad iron absorption band at 444 nm (with weak auxiliary bands at 486 and 504 nm).",
        "features": [feat(504, 6, "weak"), feat(486, 6, "weak"), feat(444, 14, "strong", "band")],
        "keyBenchNote": "Strong 444 nm single broad band separates Chrysoberyl from Yellow Sapphire (450/460/470 triplet).",
    },
    {
        "id": "spec_aquamarine", "gemName": "Aquamarine (Beryl)", "chromophore": "Iron (Fe2+/Fe3+)",
        "diagnosticSummary": "Broad iron band at 427 nm and weaker line at 456 nm (plus orientation-dependent 537 nm in deep blue Maxixe/some natural stones).",
        "features": [feat(537, 5, "weak"), feat(456, 6, "moderate"), feat(427, 10, "strong", "band")],
        "keyBenchNote": "Simple blue-violet Fe bands separate Aquamarine from Blue Topaz (no lines) and Synthetic Spinel.",
    },
    {
        "id": "spec_jadeite_natural", "gemName": "Jadeite Jade (Natural Type A Green)", "chromophore": "Fe3+ + Cr3+",
        "diagnosticSummary": "Diagnostic sharp iron line at 437 nm (universal jadeite marker!) plus natural Cr3+ lines at 691, 655, and 630 nm in Imperial/fine green jadeite.",
        "features": [feat(691, 3, "strong"), feat(655, 4, "moderate"), feat(630, 4, "moderate"), feat(437, 4, "strong")],
        "keyBenchNote": "437 nm proves Jadeite (not Nephrite/Chrysoprase); sharp 691/655/630 lines indicate natural Cr color (contrast with broad 650 nm dye band!).",
    },
    {
        "id": "spec_jadeite_dyed", "gemName": "Dyed Green Jadeite (Type C) / Dyed Chalcedony", "chromophore": "Organic Green Dye",
        "diagnosticSummary": "Broad smudge-like dye absorption band spanning 630–670 nm (centered ~650 nm) replacing sharp natural Cr lines!",
        "features": [feat(650, 38, "strong", "band"), feat(437, 4, "moderate")],
        "keyBenchNote": "CRITICAL BENCH TEST: A broad fuzzy band around 650 nm immediately flags green organic dye in jadeite, quartzite, or chalcedony.",
    },
    {
        "id": "spec_diamond_cape", "gemName": "Diamond — Cape Series (Natural Type Ia)", "chromophore": "N3 Nitrogen Center (3N + Vacancy)",
        "diagnosticSummary": "Diagnostic sharp 415.5 nm 'Cape' line in deep violet, accompanied in deeper yellow stones by 478, 465, 452, and 435 nm lines.",
        "features": [feat(478, 3, "moderate"), feat(465, 3, "weak"), feat(452, 3, "moderate"), feat(435, 3, "weak"), feat(415.5, 3, "strong")],
        "keyBenchNote": "The 415.5 nm N3 line is a classic indicator of natural Type Ia diamond (absent in Type IIa / most lab-grown CVD & HPHT diamonds).",
    },
    {
        "id": "spec_diamond_irradiated", "gemName": "Diamond — Irradiated & Annealed (Treated Yellow/Orange)", "chromophore": "594 nm + H3/H4 Centers",
        "diagnosticSummary": "Diagnostic sharp 594 nm line (classic radiation+annealing marker) often paired with 503 nm (H3) and 496 nm (H4) lines.",
        "features": [feat(594, 3, "strong"), feat(503, 3, "strong"), feat(496, 3, "moderate"), feat(415.5, 3, "weak")],
        "keyBenchNote": "594 nm line is a classic warning sign of artificial irradiation + annealing in colored diamonds (verify with cryo-UV-Vis/PL).",
    },
    {
        "id": "spec_tanzanite", "gemName": "Tanzanite (Zoisite)", "chromophore": "Vanadium (V3+/V4+)",
        "diagnosticSummary": "Broad polarization-dependent vanadium absorption bands centered near 595, 528, and 455 nm.",
        "features": [feat(595, 25, "strong", "band"), feat(528, 22, "moderate", "band"), feat(455, 16, "moderate", "band")],
        "keyBenchNote": "Broad 595/528/455 nm bands vary dramatically as you rotate the stone due to strong pleochroism.",
    },
    {
        "id": "spec_apatite", "gemName": "Apatite (Rare-Earth Didymium Series)", "chromophore": "Neodymium (Nd) / Praseodymium (Pr)",
        "diagnosticSummary": "Razor-sharp 'didymium' rare-earth doublets in yellow (~580 nm) and green (~527 nm).",
        "features": [feat(584, 3, "strong"), feat(578, 3, "strong"), feat(529, 3, "moderate"), feat(525, 3, "moderate")],
        "keyBenchNote": "Didymium 580/527 nm rare-earth lines instantly separate Yellow/Green Apatite from Peridot, Beryl, and Paraíba Tourmaline.",
    },
    {
        "id": "spec_sphene", "gemName": "Sphene (Titanite)", "chromophore": "Rare-Earth Elements (Didymium) + Fe",
        "diagnosticSummary": "Fine rare-earth didymium lines centered around 582 nm and 530 nm.",
        "features": [feat(586, 3, "strong"), feat(582, 3, "strong"), feat(530, 3, "moderate")],
        "keyBenchNote": "Combines didymium lines with colossal birefringence (0.10–0.13) and 0.051 fire.",
    },
    {
        "id": "spec_rubellite", "gemName": "Rubellite & Pink Tourmaline", "chromophore": "Manganese (Mn3+)",
        "diagnosticSummary": "Broad absorption band in the green centered around 525 nm, plus fine blue lines at 458 and 451 nm.",
        "features": [feat(525, 40, "strong", "band"), feat(458, 3, "weak"), feat(451, 3, "weak")],
        "keyBenchNote": "Lacks the sharp red 694/685 nm lines of Ruby and Red Spinel.",
    },
    {
        "id": "spec_indicolite", "gemName": "Indicolite & Green Iron Tourmaline", "chromophore": "Iron (Fe2+)",
        "diagnosticSummary": "Complete absorption of red above ~640 nm plus a narrow diagnostic line at 498 nm.",
        "features": [feat(670, 60, "strong", "cutoff"), feat(498, 5, "moderate")],
        "keyBenchNote": "498 nm line + strong red cut-off characterize iron-bearing blue/green tourmaline.",
    },
    {
        "id": "spec_chrome_diopside", "gemName": "Chrome Diopside", "chromophore": "Chromium (Cr3+)",
        "diagnosticSummary": "Sharp Cr lines near 690 nm and distinctive close blue-green doublet at 508 and 505 nm.",
        "features": [feat(690, 3, "moderate"), feat(508, 3, "strong"), feat(505, 3, "strong"), feat(446, 5, "weak")],
        "keyBenchNote": "508/505 nm doublet + high birefringence (0.029) distinguish Chrome Diopside from Peridot and Tsavorite.",
    },
    {
        "id": "spec_turquoise", "gemName": "Turquoise (Reflected-Light Spectrum)", "chromophore": "Copper (Cu2+) + Iron",
        "diagnosticSummary": "Viewed in strong reflected light: diagnostic band at 432 nm and weaker companion at 420 nm (absent in dyed howlite/glass!).",
        "features": [feat(432, 8, "strong", "band"), feat(420, 8, "moderate", "band")],
        "keyBenchNote": "432 nm reflected-light band is one of the best non-destructive bench checks for genuine Turquoise.",
    },
    {
        "id": "spec_rhodochrosite", "gemName": "Rhodochrosite", "chromophore": "Manganese (Mn2+)",
        "diagnosticSummary": "Broad Mn band at 551 nm plus sharp bands at 454 and 410 nm.",
        "features": [feat(551, 22, "strong", "band"), feat(454, 10, "moderate", "band"), feat(410, 14, "strong", "band")],
        "keyBenchNote": "Characteristic Mn2+ bands separate Rhodochrosite from red coral and pink opal.",
    },
    {
        "id": "spec_verneuil_cobalt", "gemName": "Synthetic Flame-Fusion Cobalt Spinel", "chromophore": "Synthetic Cobalt (Co2+)",
        "diagnosticSummary": "Three intense wide Cobalt bands at 635, 580, and 544 nm (stronger & slightly shifted vs. natural cobalt spinel; zero 459 nm Fe line).",
        "features": [feat(635, 22, "strong", "band"), feat(580, 24, "strong", "band"), feat(544, 22, "strong", "band")],
        "keyBenchNote": "Classic blue-glass/synthetic-spinel cobalt trio — pair with RI 1.728 & tabby ADR.",
    },
    {
        "id": "spec_zircon_metamict", "gemName": "Green Low / Metamict Zircon", "chromophore": "U4+ in Radiation-Damaged Lattice",
        "diagnosticSummary": "Smudged, broadened 653.5 nm uranium band (lacks the razor-sharp multi-line high-zircon spectrum).",
        "features": [feat(653.5, 16, "strong", "band")],
        "keyBenchNote": "Broadened 653.5 nm band reflects alpha-recoil lattice metamictization.",
    },
    {
        "id": "spec_color_change_garnet", "gemName": "Color-Change Garnet (Pyrope–Spessartine)", "chromophore": "V3+/Cr3+ + Mn2+",
        "diagnosticSummary": "Broad V/Cr absorption band near 570 nm (driving color change) + Mn lines at 430 & 410 nm.",
        "features": [feat(570, 50, "strong", "band"), feat(430, 8, "strong"), feat(410, 10, "strong")],
        "keyBenchNote": "Combines Alexandrite-like 570 nm color-change band with garnet Mn blue-violet lines.",
    },
]

UV_PROFILES: list[dict[str, Any]] = [
    {"id": "uv_ruby_marble", "gem": "Ruby — Marble-Hosted (Mogok / Luc Yen / Low-Fe Mozambique)", "category": "Natural", "lwuv": "Strong to Very Strong Red", "swuv": "Weak to Moderate Red", "phosphorescence": "None", "chalky": False, "colorTag": "Red", "diagnosticNote": "Low iron allows bright Cr3+ red emission. Contrast with iron-rich Thai/basaltic rubies (weak/inert)."},
    {"id": "uv_ruby_basalt", "gem": "Ruby — Basalt-Hosted (Thailand / Cambodia / High-Fe)", "category": "Natural", "lwuv": "Inert to Very Weak Red", "swuv": "Inert", "phosphorescence": "None", "chalky": False, "colorTag": "Inert", "diagnosticNote": "High Fe2+/Fe3+ quenches Cr3+ red fluorescence."},
    {"id": "uv_ruby_synthetic", "gem": "Synthetic Ruby (Verneuil / Flux / Pulled)", "category": "Synthetic", "lwuv": "Very Strong Bright Red (uniform)", "swuv": "Strong Bright Red (stronger than most natural!)", "phosphorescence": "None", "chalky": False, "colorTag": "Red", "diagnosticNote": "Pure Fe-free synthesis yields blazing SWUV red; confirm with curved striae / flux veils."},
    {"id": "uv_sapphire_natural", "gem": "Blue Sapphire — Natural (Kashmir / Sri Lanka / Madagascar)", "category": "Natural", "lwuv": "Inert (Sri Lanka may glow weak orange/red)", "swuv": "Inert (rare weak chalky blue in heated)", "phosphorescence": "None", "chalky": False, "colorTag": "Inert", "diagnosticNote": "Most natural blue sapphires are inert; strong chalky green-blue SWUV flags heating or Verneuil synthesis."},
    {"id": "uv_sapphire_synthetic", "gem": "Synthetic Blue Sapphire (Verneuil Flame-Fusion)", "category": "Synthetic", "lwuv": "Inert", "swuv": "Strong Chalky Blue-White / Greenish-White", "phosphorescence": "None", "chalky": True, "colorTag": "Blue", "diagnosticNote": "Classic chalky blue-white SWUV diagnostic (also seen in some strongly heated natural sapphires — check curved striae!)."},
    {"id": "uv_sapphire_yellow_sri", "gem": "Yellow & Padparadscha Sapphire (Low-Fe Sri Lanka)", "category": "Natural", "lwuv": "Moderate to Strong Apricot-Orange / Reddish-Orange", "swuv": "Weak to Moderate Orange", "phosphorescence": "None", "chalky": False, "colorTag": "Orange", "diagnosticNote": "Distinctive apricot-orange LWUV contrasts with inert Fe-rich Thai/Australian yellow sapphires."},
    {"id": "uv_diamond_n3", "gem": "Natural Diamond (Type Ia — N3 Center)", "category": "Natural", "lwuv": "Inert to Very Strong Electric Blue (~30% fluoresce)", "swuv": "Inert to Weak Blue (ALWAYS weaker than LWUV!)", "phosphorescence": "Rare weak yellow (except Type IIb)", "chalky": False, "colorTag": "Blue", "diagnosticNote": "Classic natural rule: LWUV > SWUV in Type Ia diamonds; reverse (SWUV > LWUV) is a major HPHT/CVD screening trigger!"},
    {"id": "uv_diamond_hpht", "gem": "HPHT Lab-Grown Diamond (Colorless / Type IIa–IIb)", "category": "Synthetic", "lwuv": "Inert to Weak Yellow/Blue", "swuv": "Moderate to Strong Greenish-Yellow / Blue (SWUV > LWUV!)", "phosphorescence": "Strong persistent blue or greenish-yellow (seconds to minutes!)", "chalky": False, "colorTag": "Green", "diagnosticNote": "SWUV stronger than LWUV + persistent phosphorescence is a major HPHT screening flag — refer to FTIR/PL/DiamondView."},
    {"id": "uv_diamond_cvd", "gem": "CVD Lab-Grown Diamond (Type IIa)", "category": "Synthetic", "lwuv": "Inert to Weak Orange/Red", "swuv": "Weak to Moderate Orange, Red, or Greenish (SWUV > LWUV)", "phosphorescence": "Occasional weak blue/green", "chalky": False, "colorTag": "Orange", "diagnosticNote": "Orange-red SWUV > LWUV signals NV centers in CVD; absence of UV reaction NEVER proves natural diamond."},
    {"id": "uv_diamond_chameleon", "gem": "Chameleon Diamond (Natural)", "category": "Natural", "lwuv": "Strong Bright Yellow to Yellowish-Green", "swuv": "Moderate Yellow", "phosphorescence": "Strong persistent yellow phosphorescence (classic diagnostic!)", "chalky": False, "colorTag": "Yellow", "diagnosticNote": "Persistent yellow phosphorescence after LWUV/SWUV is a hallmark of true Chameleon diamonds."},
    {"id": "uv_benitoite", "gem": "Benitoite", "category": "Natural", "lwuv": "Inert", "swuv": "INTENSE Electric Chalky Blue (unmistakable!)", "phosphorescence": "None", "chalky": True, "colorTag": "Blue", "diagnosticNote": "One of the most diagnostic SWUV reactions in all of gemology — instantaneously separates Benitoite from Sapphire & Tanzanite."},
    {"id": "uv_fluorite", "gem": "Fluorite", "category": "Natural", "lwuv": "Strong Electric Blue-Violet (Eu2+)", "swuv": "Weak to Moderate Blue-Violet", "phosphorescence": "Occasional weak", "chalky": False, "colorTag": "Blue", "diagnosticNote": "The mineral that gave 'fluorescence' its name."},
    {"id": "uv_emerald_natural", "gem": "Emerald — Natural (Untreated vs. Resin-Filled)", "category": "Natural / Treated", "lwuv": "Inert to Weak Red (Colombian); RESIN FILLERS glow chalky yellow/blue-white inside fissures!", "swuv": "Inert", "phosphorescence": "None", "chalky": True, "colorTag": "Yellow", "diagnosticNote": "LWUV microscopy is a key bench check for Opticon/ExCel/Permasafe epoxy fillers glowing bright yellow/white along fissures."},
    {"id": "uv_emerald_flux_syn", "gem": "Flux-Grown Synthetic Emerald", "category": "Synthetic", "lwuv": "Moderate to Strong Red", "swuv": "Weak to Moderate Red", "phosphorescence": "None", "chalky": False, "colorTag": "Red", "diagnosticNote": "Iron-free flux emeralds glow strongly red in LWUV (and bright red through a Chelsea filter)."},
    {"id": "uv_spinel_natural", "gem": "Red & Pink Spinel (Natural)", "category": "Natural", "lwuv": "Strong Red (organ-pipe emission)", "swuv": "Weak to Moderate Red", "phosphorescence": "None", "chalky": False, "colorTag": "Red", "diagnosticNote": "Iron-poor Myanmar/Mahenge spinels fluoresce strongly red; iron-rich blue/gray spinels are inert."},
    {"id": "uv_spinel_verneuil", "gem": "Flame-Fusion Synthetic Spinel (Colorless / Light Blue)", "category": "Synthetic", "lwuv": "Inert to Weak Green/Blue", "swuv": "Strong Chalky Blue-White / Greenish-White", "phosphorescence": "None", "chalky": True, "colorTag": "Blue", "diagnosticNote": "Chalky SWUV + RI 1.728 + tabby ADR conclusively identify Verneuil synthetic spinel."},
    {"id": "uv_jadeite_type_a", "gem": "Jadeite Jade — Natural Type A", "category": "Natural", "lwuv": "Inert (pale white/lavender may show very weak glow)", "swuv": "Inert", "phosphorescence": "None", "chalky": False, "colorTag": "Inert", "diagnosticNote": "Untreated Type A green jadeite is typically inert under UV."},
    {"id": "uv_jadeite_type_b", "gem": "Jadeite Jade — Type B (Polymer-Impregnated)", "category": "Treated", "lwuv": "Moderate to Strong Chalky Bluish-White / Greenish-White", "swuv": "Weak Chalky", "phosphorescence": "None", "chalky": True, "colorTag": "Blue", "diagnosticNote": "Chalky blue-white LWUV is a classic Type B polymer warning sign (though newer inert polymers exist — FTIR is mandatory!)."},
    {"id": "uv_kunzite", "gem": "Kunzite (Pink Spodumene)", "category": "Natural", "lwuv": "Moderate to Strong Orange-Pink / Yellowish-Orange", "swuv": "Weak to Moderate Orange-Pink", "phosphorescence": "Distinct short phosphorescence", "chalky": False, "colorTag": "Orange", "diagnosticNote": "Separates Kunzite from inert Amethyst and weak-pink Morganite."},
    {"id": "uv_alexandrite", "gem": "Alexandrite (Natural & Synthetic)", "category": "Natural / Synthetic", "lwuv": "Weak to Strong Red (Cr3+)", "swuv": "Weak to Moderate Red", "phosphorescence": "None", "chalky": False, "colorTag": "Red", "diagnosticNote": "Cr3+ emission helps separate Alexandrite from inert Color-Change Garnet and inert Color-Change Diaspore."},
    {"id": "uv_opal_australian", "gem": "Precious Opal (Australian White / Crystal)", "category": "Natural", "lwuv": "Inert to Strong White / Greenish-Yellow / Bluish", "swuv": "Weak to Moderate White / Greenish", "phosphorescence": "Often distinct 1–5 sec white/greenish phosphorescence!", "chalky": True, "colorTag": "White", "diagnosticNote": "Short phosphorescence after LWUV off is a helpful indicator of natural sedimentary Australian white opal."},
    {"id": "uv_amber", "gem": "Amber (Baltic vs. Dominican Blue Amber)", "category": "Natural", "lwuv": "Baltic: Chalky Bluish-White / Yellow-Green; Dominican: INTENSE Electric Sky Blue!", "swuv": "Weak to Moderate", "phosphorescence": "None", "chalky": True, "colorTag": "Blue", "diagnosticNote": "Dominican blue amber's vivid LWUV sky-blue glow is caused by polycyclic aromatic perylene."},
    {"id": "uv_danburite", "gem": "Danburite", "category": "Natural", "lwuv": "Distinct Sky-Blue to Bluish-White", "swuv": "Weak Blue", "phosphorescence": "None", "chalky": False, "colorTag": "Blue", "diagnosticNote": "Sky-blue LWUV helps distinguish Danburite from colorless Topaz & Quartz."},
    {"id": "uv_scapolite", "gem": "Scapolite (Yellow / Violet)", "category": "Natural", "lwuv": "Strong Yellow-Orange or Bright Pink-Orange", "swuv": "Moderate Orange/Yellow", "phosphorescence": "None", "chalky": False, "colorTag": "Orange", "diagnosticNote": "Dramatic orange/yellow LWUV instantly separates Scapolite from inert Citrine & Amethyst."},
    {"id": "uv_zircon_white", "gem": "Zircon (Colorless / Yellow / Hyacinth)", "category": "Natural", "lwuv": "Weak to Strong Mustard Yellow / Orange", "swuv": "Moderate to Strong Mustard Yellow (classic!)", "phosphorescence": "Occasional brief", "chalky": False, "colorTag": "Yellow", "diagnosticNote": "Mustard-yellow SWUV separates colorless Zircon from Diamond and Synthetic Moissanite."},
    {"id": "uv_cz", "gem": "Cubic Zirconia (Colorless CZ)", "category": "Simulant", "lwuv": "Weak to Strong Yellow, Greenish-Yellow, or Orange", "swuv": "Distinct Yellowish-Green / Pale Yellow", "phosphorescence": "None", "chalky": False, "colorTag": "Yellow", "diagnosticNote": "Contrasts with electric blue LWUV common in Type Ia diamonds."},
    {"id": "uv_pearl_tahitian", "gem": "Tahitian Cultured Pearl (Natural Black Color)", "category": "Natural Color", "lwuv": "Weak to Moderate Reddish-Brown / Deep Red (porphyrin pigment!)", "swuv": "Inert to Very Weak", "phosphorescence": "None", "chalky": False, "colorTag": "Red", "diagnosticNote": "Reddish-brown LWUV confirms natural Pinctada margaritifera pigment (dyed silver-nitrate black pearls are inert!)."},
    {"id": "uv_hauyne", "gem": "Haüyne", "category": "Natural", "lwuv": "Distinct Bright Orange-Red to Pink", "swuv": "Weak Orange", "phosphorescence": "None", "chalky": False, "colorTag": "Orange", "diagnosticNote": "Bright orange-red LWUV + RI 1.50 identify Haüyne cleanly."},
    {"id": "uv_lapis_calcite", "gem": "Lapis Lazuli", "category": "Natural", "lwuv": "Calcite veins glow bright Orange-Pink; Lazurite inert to weak", "swuv": "Weak", "phosphorescence": "None", "chalky": False, "colorTag": "Orange", "diagnosticNote": "Orange-pink fluorescent veins reveal natural calcite inclusions."},
    {"id": "uv_apatite_yellow", "gem": "Apatite (Yellow / Violet)", "category": "Natural", "lwuv": "Moderate to Strong Violet-Pink or Mustard Yellow", "swuv": "Weak to Moderate", "phosphorescence": "None", "chalky": False, "colorTag": "Yellow", "diagnosticNote": "Helps separate Yellow Apatite from inert Peridot and Citrine."},
    {"id": "uv_garnet_inert", "gem": "Almandine, Pyrope, Spessartine, Tsavorite & Demantoid Garnets", "category": "Natural", "lwuv": "INERT (Iron quenches fluorescence across almost all red/orange/green garnets!)", "swuv": "INERT", "phosphorescence": "None", "chalky": False, "colorTag": "Inert", "diagnosticNote": "Total UV inertness rapidly separates Almandine/Rhodolite from red-glowing Ruby & Red Spinel (exception: rare Cr-rich grossular/hydrogrossular)."},
    {"id": "uv_peridot_inert", "gem": "Peridot, Tanzanite, Tourmaline, Iolite & Quartz", "category": "Natural", "lwuv": "Typically INERT", "swuv": "Typically INERT", "phosphorescence": "None", "chalky": False, "colorTag": "Inert", "diagnosticNote": "Useful negative diagnostic when screening against strongly fluorescent synthetics or look-alikes."},
]

REFRACTOMETER_PRESETS: list[dict[str, Any]] = [
    {"id": "ref_ruby", "label": "Ruby / Sapphire (Uniaxial −)", "nLow": 1.762, "nHigh": 1.770, "motion": "one_const_one_moves_high", "spotMode": False},
    {"id": "ref_quartz", "label": "Amethyst / Citrine (Uniaxial +)", "nLow": 1.544, "nHigh": 1.553, "motion": "one_const_one_moves_low", "spotMode": False},
    {"id": "ref_emerald", "label": "Emerald / Beryl (Uniaxial −)", "nLow": 1.577, "nHigh": 1.583, "motion": "one_const_one_moves_high", "spotMode": False},
    {"id": "ref_spinel", "label": "Natural Spinel (Isotropic SR)", "nLow": 1.718, "nHigh": 1.718, "motion": "single_constant", "spotMode": False},
    {"id": "ref_tourmaline", "label": "Tourmaline (Uniaxial −, High DR)", "nLow": 1.624, "nHigh": 1.644, "motion": "one_const_one_moves_high", "spotMode": False},
    {"id": "ref_peridot", "label": "Peridot (Biaxial, Extreme DR)", "nLow": 1.654, "nHigh": 1.690, "motion": "both_move", "spotMode": False},
    {"id": "ref_tanzanite", "label": "Tanzanite (Biaxial +)", "nLow": 1.691, "nHigh": 1.700, "motion": "both_move", "spotMode": False},
    {"id": "ref_jadeite_spot", "label": "Jadeite Cabochon (Spot Reading)", "nLow": 1.660, "nHigh": 1.660, "motion": "spot", "spotMode": True},
    {"id": "ref_diamond_otl", "label": "Diamond / Zircon / Demantoid (OTL)", "nLow": 1.810, "nHigh": 1.810, "motion": "otl", "spotMode": False},
]


def build_datasets() -> None:
    payload = {
        "schema": "mineralatlas.optics_lab.v1",
        "generatedUtc": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "sources": SOURCES,
        "spectra": SPECTRA,
        "uvProfiles": UV_PROFILES,
        "refractometerPresets": REFRACTOMETER_PRESETS,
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
        CREATE TABLE spectra (id TEXT PRIMARY KEY, gem_name TEXT NOT NULL, chromophore TEXT NOT NULL, payload_json TEXT NOT NULL);
        CREATE TABLE uv_profiles (id TEXT PRIMARY KEY, gem TEXT NOT NULL, category TEXT NOT NULL, color_tag TEXT NOT NULL, payload_json TEXT NOT NULL);
        CREATE VIRTUAL TABLE optics_fts USING fts4(record_type, record_id, title, body);
        """
    )
    cur.executemany(
        "INSERT INTO meta VALUES (?, ?)",
        [
            ("schema", payload["schema"]),
            ("generated_utc", payload["generatedUtc"]),
            ("spectra_count", str(len(SPECTRA))),
            ("uv_count", str(len(UV_PROFILES))),
            ("refractometer_preset_count", str(len(REFRACTOMETER_PRESETS))),
        ],
    )
    cur.executemany("INSERT INTO sources VALUES (?, ?, ?, ?, ?)", [(s["id"], s["title"], s["author"], s["year"], s["tier"]) for s in SOURCES])
    for sp in SPECTRA:
        cur.execute("INSERT INTO spectra VALUES (?, ?, ?, ?)", (sp["id"], sp["gemName"], sp["chromophore"], json.dumps(sp, ensure_ascii=False)))
        wls = " ".join(str(f["wavelengthNm"]) for f in sp["features"])
        cur.execute("INSERT INTO optics_fts VALUES (?, ?, ?, ?)", ("spectrum", sp["id"], sp["gemName"], f"{sp['chromophore']} {wls} {sp['diagnosticSummary']} {sp['keyBenchNote']}"))
    for uv in UV_PROFILES:
        cur.execute("INSERT INTO uv_profiles VALUES (?, ?, ?, ?, ?)", (uv["id"], uv["gem"], uv["category"], uv["colorTag"], json.dumps(uv, ensure_ascii=False)))
        cur.execute("INSERT INTO optics_fts VALUES (?, ?, ?, ?)", ("uv", uv["id"], uv["gem"], f"{uv['category']} {uv['lwuv']} {uv['swuv']} {uv['phosphorescence']} {uv['diagnosticNote']}"))
    con.commit()
    con.close()

    print(f"Wrote {PUBLIC_OUT} ({PUBLIC_OUT.stat().st_size} B): {len(SPECTRA)} spectra, {len(UV_PROFILES)} UV profiles, {len(REFRACTOMETER_PRESETS)} refractometer presets.")
    print(f"Wrote {PRIVATE_OUT} ({PRIVATE_OUT.stat().st_size} B) with FTS4 index.")


if __name__ == "__main__":
    build_datasets()
