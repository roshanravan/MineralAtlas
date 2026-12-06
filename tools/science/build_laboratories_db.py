#!/usr/bin/env python3
"""Deterministic builder for MineralAtlas Laboratory SQLite databases.

Produces two portable, offline-first, read-only SQLite databases:
1. diamonds.sqlite — Fancy Color Diamond Laboratory (active in v0.7.0 Build 25)
2. pearls.sqlite   — Pearl Laboratory (prepared concurrently for v0.7.1)

All scientific records are derived directly from the verified primary sources in
`.local/scientific-resources/` and reconciled with the owner-supplied staging
package (`MineralAtlas-Laboratories-Staging-v0.1.zip`). No scientific values,
study totals, or hue boundaries are invented.

Outputs are written strictly under `.local/` (never tracked in Git).
"""

from __future__ import annotations

import argparse
import json
import pathlib
import sqlite3
from typing import Any

REPO_ROOT = pathlib.Path(__file__).resolve().parents[2]
DEFAULT_DIAMOND_OUT = REPO_ROOT / ".local" / "private-v02" / "laboratories" / "diamonds.sqlite"
DEFAULT_PEARL_OUT = REPO_ROOT / ".local" / "private-v02" / "laboratories" / "pearls.sqlite"
STAGED_PEARL_COPY = REPO_ROOT / ".local" / "laboratories-staging-v01" / "built" / "pearls.sqlite"


# ---------------------------------------------------------------------------
# FANCY COLOR DIAMOND LABORATORY DATA (Verified from primary sources)
# ---------------------------------------------------------------------------

DIAMOND_SOURCES = [
    (
        "gg",
        "Gems & Gemology in Review: Colored Diamonds",
        "John M. King (Ed.), Gemological Institute of America",
        "Gemological Institute of America",
        2006,
        "Peer-reviewed compilation of G&G colored diamond grading, characterization, historic stones, and lab notes (1934–2006).",
    ),
    (
        "gw",
        "Gemewizard Fancy Diamond Color Description System",
        "Gemewizard / GemePro Diamond Mode Documentation",
        "Gemewizard",
        2010,
        "Commercial diamond color communication guide (27 hues, 6 fancy grades, shorthand notations). Kept strictly separate from GIA rules.",
    ),
    (
        "scale",
        "Colored Diamond Grading Scales & Report Glossary",
        "GIA & LMHC Standardized Report Terminology",
        "Gemological Reference Archive",
        2012,
        "Standardized GIA/LMHC D-to-Z and fancy color terminology, fluorescence statistics, and chameleon report phrasing.",
    ),
    (
        "cdgs",
        "Colored Diamond Definitions and Reference Tables",
        "GIA Color/Clarity Scales & Atlas-Tenhagen Cut Tables",
        "Gemological Reference Archive",
        1997,
        "Face-up fancy colored diamond grading overview, clarity grades, and Atlas-Tenhagen (1997) proportion reference tables.",
    ),
    (
        "gg_breeding09",
        "The \"Type\" Classification System of Diamonds and Its Importance in Gemology",
        "Christopher M. Breeding & James E. Shigley",
        "Gems & Gemology (GIA)",
        2009,
        "Gems & Gemology Vol. 45, No. 2, Summer 2009, pp. 96–111. Definitive gemological classification of Types IaA, IaB, Ib, IIa, and IIb and screening clues.",
    ),
    (
        "gg_bogert09",
        "Gray-to-Blue-to-Violet Hydrogen-Rich Diamonds from the Argyle Mine, Australia",
        "Carolyn H. van der Bogert, Christopher P. Smith, Thomas Hainschwang, and Shane F. McClure",
        "Gems & Gemology (GIA)",
        2009,
        "Gems & Gemology Vol. 45, No. 1, Spring 2009, pp. 20–37. Study of 20 Type IaB H-rich nonconductive Argyle gray-to-blue-to-violet (HGBV) diamonds.",
    ),
    (
        "gg_gaillou10",
        "The Wittelsbach-Graff and Hope Diamonds: Not Cut from the Same Rough",
        "Eloïse Gaillou, Wuyi Wang, Jeffrey E. Post, John M. King, James E. Butler, Alan T. Collins, and Thomas M. Moses",
        "Gems & Gemology (GIA)",
        2010,
        "Gems & Gemology Vol. 46, No. 2, Summer 2010, pp. 80–88. Boron concentration, phosphorescence half-life, DiamondView, and strain comparison of Hope and Wittelsbach-Graff.",
    ),
    (
        "gg_green18",
        "Natural-Color Green Diamonds: A Beautiful Conundrum",
        "Christopher M. Breeding, Sally Eaton-Magaña, and James E. Shigley",
        "Gems & Gemology (GIA)",
        2018,
        "Gems & Gemology Vol. 54, No. 1, Spring 2018, pp. 2–27. Decade GIA compilation of 50,000+ green diamonds (>9,000 pure green) covering GR1, H3, H-related, and Ni-related causes.",
    ),
    (
        "gg_blue18",
        "Natural-Color Blue, Gray, and Violet Diamonds: Allure of the Deep",
        "Sally Eaton-Magaña, Christopher M. Breeding, and James E. Shigley",
        "Gems & Gemology (GIA)",
        2018,
        "Gems & Gemology Vol. 54, No. 2, Summer 2018, pp. 112–131. Decade GIA compilation of 15,000+ natural blue/gray/violet diamonds.",
    ),
    (
        "gg_pink18",
        "Natural-Color Pink, Purple, Red, and Brown Diamonds: Band of Many Colors",
        "Sally Eaton-Magaña, Troy Ardon, Karen V. Smit, Christopher M. Breeding, and James E. Shigley",
        "Gems & Gemology (GIA)",
        2018,
        "Gems & Gemology Vol. 54, No. 4, Winter 2018, pp. 352–377. Compilation of 90,000+ natural pink/purple/red/brown diamonds (2008–2016) and IaA>B vs IaA<B lamellae.",
    ),
    (
        "gg_wb19",
        "Natural-Color Fancy White and Fancy Black Diamonds: Where Color and Clarity Converge",
        "Sally Eaton-Magaña, Troy Ardon, Christopher M. Breeding, and James E. Shigley",
        "Gems & Gemology (GIA)",
        2019,
        "Gems & Gemology Vol. 55, No. 3, Fall 2019, pp. 320–337. TEM characterization of hazy (dislocation loops) vs. cloudy (20–200 nm solid-N nano-inclusions) Fancy white and Fancy black diamonds.",
    ),
    (
        "gg_winston25",
        "A Study of the Winston Red: The Smithsonian's New Fancy Red Diamond",
        "Smithsonian NMNH, GIA, and Paris School of Mines Research Team",
        "Gems & Gemology (GIA)",
        2025,
        "Gems & Gemology Vol. 61, No. 1, Spring 2025, pp. 16–33. Scientific study of the 2.33 ct Fancy red Winston Red and census of 24 public-record >1 ct Fancy red diamonds.",
    ),
]

# Exact 27 GIA Colored Diamond Hues in clockwise order around the hue circle
# (King et al., 1994, G&G Vol. 30, No. 4 / G&G in Review p. 144, Fig. 19)
# plus 5 special/non-hue appearance categories (pp. 146–148).
ALL_9_GRADES = [
    "Faint",
    "Very Light",
    "Light",
    "Fancy Light",
    "Fancy",
    "Fancy Intense",
    "Fancy Vivid",
    "Fancy Deep",
    "Fancy Dark",
]
YELLOW_BROWN_GRADES = [
    "Fancy Light",
    "Fancy",
    "Fancy Intense",
    "Fancy Vivid",
    "Fancy Deep",
    "Fancy Dark",
]
FANCY_ONLY_GRADES = ["Fancy"]

# Format: (id, wheel_order, name, category, dominant_family, warmth, is_special,
#          modifier_role, valid_grades, dz_transition, low_sat_consolidation, swatch_hex, notes, source_id, locator)
DIAMOND_HUES = [
    ("hue.red", 1, "Red", "Hue Circle", "Red", "Warm", 0, "Single dominant hue", FANCY_ONLY_GRADES,
     "No D–Z equivalent; pale/moderate saturations shift to Pink rather than Light Red.",
     "Paler tones / lower saturations become Pink, then Brownish Pink and Brown-Pink.",
     "#B71C1C", "Exceedingly rare pure red region; GIA uses 'Fancy' only for Red because lighter or less saturated stones are called Pink or Brownish Pink.", "gg", "pp. 144–146, Figs. 19 & 23"),
    ("hue.orangy_red", 2, "Orangy Red", "Hue Circle", "Red", "Warm", 0, "Red dominant, orange modifier", ALL_9_GRADES,
     "No D–Z equivalent; lighter/lower saturations transition into Orangy Pink.",
     "At intermediate saturation becomes Orangy Pink; at low saturation consolidates into Brownish Pink / Brown-Pink.",
     "#C62828", "Red dominant with secondary orange component.", "gg", "pp. 144–146, Figs. 19 & 23"),
    ("hue.reddish_orange", 3, "Reddish Orange", "Hue Circle", "Orange", "Warm", 0, "Orange dominant, red modifier", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Low saturation warm hues shift toward Brownish Orange and Brown.",
     "#D84315", "Orange dominant with red modifier.", "gg", "pp. 144–146, Fig. 19"),
    ("hue.orange", 4, "Orange", "Hue Circle", "Orange", "Warm", 0, "Single dominant hue", ALL_9_GRADES,
     "No D–Z equivalent; pure natural orange without brown/yellow modifier is exceedingly rare.",
     "Low saturation or dark tone shifts toward Brownish Orange / Orange-Brown / Brown.",
     "#E65100", "Pure orange segment on GIA 27-hue circle (e.g., 5.54 ct Pumpkin Diamond, Fancy Vivid orange).", "gg", "pp. 44, 144, Fig. 19"),
    ("hue.yellowish_orange", 5, "Yellowish Orange", "Hue Circle", "Orange", "Warm", 0, "Orange dominant, yellow modifier", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Shifts toward Brownish Yellowish Orange / Brown at low saturation.",
     "#EF6C00", "Orange dominant modified by yellow.", "gg", "p. 144, Fig. 19"),
    ("hue.yellow_orange", 6, "Yellow-Orange", "Hue Circle", "Orange", "Warm", 0, "Strong yellow-orange transition (orange final/dominant)", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Consolidates into Brownish Orange / Brown at low saturation.",
     "#F57C00", "Hyphenated stronger modifier in GIA nomenclature; final hue (orange) remains dominant.", "gg", "pp. 142–144, Fig. 19"),
    ("hue.orange_yellow", 7, "Orange-Yellow", "Hue Circle", "Yellow", "Warm", 0, "Strong orange-yellow transition (yellow final/dominant)", YELLOW_BROWN_GRADES,
     "Very weak tones/saturations fall into D–Z; Fancy grades begin at Fancy Light.",
     "Shifts toward Brownish Yellow / Brown at low saturation and dark tone (King 1994 Fig. 24).",
     "#FB8C00", "Yellow dominant strongly modified by orange.", "gg", "pp. 144, 147, Figs. 19 & 24"),
    ("hue.orangy_yellow", 8, "Orangy Yellow", "Hue Circle", "Yellow", "Warm", 0, "Yellow dominant, orange modifier", YELLOW_BROWN_GRADES,
     "Weak saturations fall in D–Z range; Fancy grades begin at Fancy Light.",
     "Low saturation consolidates toward Brownish Yellow / Brown.",
     "#FFA726", "Warm yellow modified by orange; common in high-saturation yellow diamonds (King 2005).", "gg", "pp. 144, 198–199, Fig. 19"),
    ("hue.yellow", 9, "Yellow", "Hue Circle", "Yellow", "Warm", 0, "Single dominant hue", YELLOW_BROWN_GRADES,
     "Colorless-to-light yellow uses D–Z masterstones; Fancy range begins above Z at Fancy Light.",
     "At low saturation / dark tone shifts to Brownish Yellow or Grayish Yellow.",
     "#FDD835", "Most common fancy color family; attains wide saturation range, so Fancy Light requires stronger color than blue or pink (King 1994 Fig. 22).", "gg", "pp. 144–146, 190–212, Figs. 19 & 22"),
    ("hue.greenish_yellow", 10, "Greenish Yellow", "Hue Circle", "Yellow", "Warm-Cool Transition", 0, "Yellow dominant, green modifier", YELLOW_BROWN_GRADES,
     "Paler stones grade D–Z; Fancy grades begin at Fancy Light.",
     "Low saturation shifts toward Grayish Greenish Yellow or Brownish Greenish Yellow (frequent in Classic chameleon diamonds).",
     "#D4E157", "Yellow dominant with subtle green modifier.", "gg", "pp. 112–113, 144, Fig. 19"),
    ("hue.green_yellow", 11, "Green-Yellow", "Hue Circle", "Yellow", "Warm-Cool Transition", 0, "Strong green-yellow transition (yellow final/dominant)", YELLOW_BROWN_GRADES,
     "Paler tones fall near Z boundary.",
     "Low saturation consolidates with Grayish or Brownish modifiers.",
     "#C0CA33", "Yellow dominant strongly modified by green.", "gg", "p. 144, Fig. 19"),
    ("hue.yellow_green", 12, "Yellow-Green", "Hue Circle", "Green", "Cool-Warm Transition", 0, "Strong yellow-green transition (green final/dominant)", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Low saturation shifts toward Grayish Yellow-Green or Brownish Yellow-Green.",
     "#9CCC65", "Green dominant strongly modified by yellow.", "gg", "p. 144, Fig. 19"),
    ("hue.yellowish_green", 13, "Yellowish Green", "Hue Circle", "Green", "Cool-Warm Transition", 0, "Green dominant, yellow modifier", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Low saturation shifts toward Grayish Yellowish Green (common in chameleon diamonds).",
     "#7CB342", "Green dominant with yellow modifier.", "gg", "pp. 112–113, 144, Fig. 19"),
    ("hue.green", 14, "Green", "Hue Circle", "Green", "Cool", 0, "Single dominant hue", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Low saturation shifts toward Grayish Green / Gray.",
     "#2E7D32", "Pure natural green bodycolor is rare (e.g., ~41 ct Dresden Green) and typically requires spectroscopic lab origin testing.", "gg", "pp. 14–30, 144, Fig. 19"),
    ("hue.bluish_green", 15, "Bluish Green", "Hue Circle", "Green", "Cool", 0, "Green dominant, blue modifier", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Low saturation shifts toward Grayish Bluish Green / Gray.",
     "#00897B", "Green dominant modified by blue.", "gg", "p. 144, Fig. 19"),
    ("hue.blue_green", 16, "Blue-Green", "Hue Circle", "Green", "Cool", 0, "Strong blue-green transition (green final/dominant)", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Low saturation shifts toward Grayish Blue-Green.",
     "#00838F", "Green dominant strongly modified by blue (e.g., 5.51 ct Ocean Dream, Fancy Deep blue-green).", "gg", "pp. 44, 144, Fig. 19"),
    ("hue.green_blue", 17, "Green-Blue", "Hue Circle", "Blue", "Cool", 0, "Strong green-blue transition (blue final/dominant)", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Low saturation shifts toward Grayish Green-Blue.",
     "#0277BD", "Blue dominant strongly modified by green.", "gg", "p. 144, Fig. 19"),
    ("hue.greenish_blue", 18, "Greenish Blue", "Hue Circle", "Blue", "Cool", 0, "Blue dominant, green modifier", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Low saturation shifts toward Grayish Greenish Blue / Gray.",
     "#0288D1", "Blue dominant modified by green.", "gg", "p. 144, Fig. 19"),
    ("hue.blue", 19, "Blue", "Hue Circle", "Blue", "Cool", 0, "Single dominant hue", ALL_9_GRADES,
     "No D–Z equivalent; all 9 Fancy-grade terms from Faint to Fancy Vivid apply.",
     "Low saturation cool hues shift toward Grayish Blue and Gray.",
     "#1565C0", "Occurs in a much narrower saturation range than yellow (<1/3 of yellow saturation space), so Fancy grades occur at lower visual saturation (King 1994 Fig. 22; King 1998).", "gg", "pp. 144–146, 150–171, Figs. 19 & 22"),
    ("hue.violetish_blue", 20, "Violetish Blue", "Hue Circle", "Blue", "Cool", 0, "Blue dominant, violet modifier", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Low saturation shifts toward Grayish Blue / Gray.",
     "#283593", "Blue dominant modified by violet.", "gg", "p. 144, Fig. 19"),
    ("hue.bluish_violet", 21, "Bluish Violet", "Hue Circle", "Violet", "Cool", 0, "Violet dominant, blue modifier", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Low saturation shifts toward Grayish Violet / Gray.",
     "#4527A0", "Violet dominant modified by blue; hydrogen-rich nonconductive stones occur in this region.", "gg", "pp. 91–97, 144, Fig. 19"),
    ("hue.violet", 22, "Violet", "Hue Circle", "Violet", "Cool", 0, "Single dominant hue", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Low saturation shifts toward Grayish Violet / Gray.",
     "#5E35B1", "Rare cool violet region; often associated with hydrogen-rich Type Ia diamonds (e.g., Argyle).", "gg", "pp. 91–97, 144, Fig. 19"),
    ("hue.purple", 23, "Purple", "Hue Circle", "Purple", "Cool-Warm Transition", 0, "Single dominant hue", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Low saturation shifts toward Grayish Purple or Brownish Purple.",
     "#6A1B9A", "Distinct from Violet in GIA nomenclature (redder than violet, bluer than red).", "gg", "p. 144, Fig. 19"),
    ("hue.reddish_purple", 24, "Reddish Purple", "Hue Circle", "Purple", "Warm-Cool Transition", 0, "Purple dominant, red modifier", ALL_9_GRADES,
     "No D–Z equivalent; paler/lower saturations transition into Purple-Pink.",
     "At medium-to-light tones and moderate saturation shifts into Pink family (King 2002 Fig. 5).",
     "#8E24AA", "One of the 8 hue positions contributing to natural pink diamond populations.", "gg", "pp. 144, 176, Fig. 19"),
    ("hue.red_purple", 25, "Red-Purple", "Hue Circle", "Purple", "Warm", 0, "Strong red-purple transition (purple final/dominant)", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Paler tones shift into Purple-Pink / Pink.",
     "#AD1457", "Purple dominant strongly modified by red.", "gg", "pp. 144, 176, Fig. 19"),
    ("hue.purple_red", 26, "Purple-Red", "Hue Circle", "Red", "Warm", 0, "Strong purple-red transition (red final/dominant)", ALL_9_GRADES,
     "No D–Z equivalent.",
     "Paler tones substitute Pink (Purple-Pink / Purplish Pink).",
     "#C2185B", "Red dominant strongly modified by purple.", "gg", "pp. 144, 176, Fig. 19"),
    ("hue.purplish_red", 27, "Purplish Red", "Hue Circle", "Red", "Warm", 0, "Red dominant, purple modifier", ALL_9_GRADES,
     "No D–Z equivalent.",
     "At intermediate saturation becomes Purplish Pink; at low saturation consolidates into Brownish Pink / Brown-Pink (King 1994 Fig. 23).",
     "#AD1457", "Red dominant modified by purple (e.g., 0.95 ct Hancock Red, Fancy purplish red).", "gg", "pp. 128, 144–146, Figs. 19 & 23"),
    # 5 Special / Non-Hue Appearance Categories (King 1994 pp. 132, 146–148)
    ("special.pink", 28, "Pink", "Special Appearance Category", "Pink", "Warm", 1,
     "English-language substitute for paler/lower-saturation red-to-purple/orange hues", ALL_9_GRADES,
     "No D–Z equivalent; uses Faint through Fancy Vivid (note: Fancy Dark is rarely/not assigned to pure Pink in King 2002 Table 2).",
     "Covers 8 hues from Reddish Purple through Orange at light-to-medium tone and low-to-moderate saturation; consolidates to Brownish Pink / Brown-Pink at very low saturation.",
     "#F48FB1", "Not a separate spectral hue on the 27-hue circle, but a core GIA color description for paler reds and adjacent hues.", "gg", "pp. 146, 172–189, Figs. 23 & King 2002 Fig. 5"),
    ("special.brown", 29, "Brown", "Special Appearance Category", "Brown", "Warm", 1,
     "Low-saturation / dark-tone appearance of warm hues (yellow to red)", YELLOW_BROWN_GRADES,
     "Near-colorless to light brown uses letter grades plus word terms: K–M Faint brown, N–R Very Light brown, S–Z Light brown; stronger colors begin at Fancy Light brown.",
     "Warm hues (yellow, orange, red) consolidate into Brownish modifiers and Brown at low saturation and/or dark tone.",
     "#795548", "Common natural diamond color caused primarily by vacancy clusters along plastic deformation lamellae.", "gg", "pp. 132, 146–147"),
    ("special.gray", 30, "Gray", "Special Appearance Category", "Gray", "Cool / Achromatic", 1,
     "Very low-saturation achromatic or cool-hue appearance", ALL_9_GRADES,
     "K–M Faint gray, N–R Very Light gray, S–Z Light gray (verbal description without letter grade on colored reports); stronger tones use Fancy Light to Fancy Dark gray.",
     "Cool hues (blue, green, violet) lose discernible hue at very low saturation and consolidate into Grayish modifiers and Gray.",
     "#78909C", "So low in saturation that no hue is readily perceived—only light-to-dark tonal progression.", "gg", "pp. 132, 146–147"),
    ("special.white", 31, "White", "Special Appearance Category", "White", "Achromatic", 1,
     "Translucent milky / opalescent appearance from submicroscopic inclusions", FANCY_ONLY_GRADES,
     "No D–Z equivalent; uses 'Fancy white' only to avoid redundant terms like 'Light white'.",
     "Does not take standard Fancy Light/Intense/Vivid grades.",
     "#ECEFF1", "Natural opalescent/milky white diamonds caused by dense clouds of submicroscopic inclusions; GIA assigns 'Fancy' only.", "gg", "pp. 148, 289"),
    ("special.black", 32, "Black", "Special Appearance Category", "Black", "Achromatic", 1,
     "Opaque dark appearance from abundant dark mineral/graphite inclusions", FANCY_ONLY_GRADES,
     "No D–Z equivalent; uses 'Fancy black' only to avoid redundant terms like 'Dark black'.",
     "Does not take Fancy Dark/Deep/Intense/Vivid grades.",
     "#263238", "Natural black diamonds owe color to dense dark inclusions (graphite, hematite, magnetite, sulfides); GIA assigns 'Fancy' only.", "gg", "pp. 84–88, 99–108, 148, 281"),
]

DIAMOND_GRADE_TERMS = [
    ("grade.faint", 1, "Faint", "Very light", "Very weak", 0, 1, 0,
     "Lowest colored-diamond grade for non-D-to-Z hues (e.g., Blue, Pink, Green). For Yellow/Brown, equivalent strength falls in D–Z (K–M Faint brown/gray).", "gg", "pp. 132, 143–145"),
    ("grade.very_light", 2, "Very Light", "Very light to light", "Weak", 0, 1, 0,
     "Used for rare hues such as Blue, Pink, Green; in Brown/Gray corresponds to N–R verbal equivalence.", "gg", "pp. 132, 143–145"),
    ("grade.light", 3, "Light", "Light", "Weak to slight", 0, 1, 0,
     "Just below Fancy Light for rare hues; in Yellow corresponds to the upper D–Z range (S–Z Light yellow/brown/gray).", "gg", "pp. 132, 143–145"),
    ("grade.fancy_light", 4, "Fancy Light", "Light", "Moderate-low (above Z for yellow)", 1, 1, 0,
     "Entry point to Fancy grades for Yellow and Brown (above Z masterstone); lower saturation threshold for rare hues like Blue and Pink.", "gg", "pp. 144–147, Fig. 22"),
    ("grade.fancy", 5, "Fancy", "Light to medium-dark", "Moderate", 1, 1, 1,
     "Central Fancy grade—most populated grade in GIA Blue (49%), Pink (33%), and Yellow (46–49%) studies. Only Fancy grade used for Red, White, and Black.", "gg", "pp. 144–148, 159, 177, 200"),
    ("grade.fancy_intense", 6, "Fancy Intense", "Light to medium", "Strong", 1, 1, 0,
     "Higher saturation than Fancy in light-to-medium tones.", "gg", "pp. 144–147, Figs. 20 & 25"),
    ("grade.fancy_vivid", 7, "Fancy Vivid", "Light to medium", "Very strong / highest saturation", 1, 1, 0,
     "Introduced in King et al. (1994) for light-to-medium tone with the highest natural saturation (only 1% of Blue study, 3.7% of Pink study, 4–6% of Yellow study).", "gg", "pp. 130, 147, Figs. 20 & 25"),
    ("grade.fancy_deep", 8, "Fancy Deep", "Medium to dark", "Moderate to strong", 1, 1, 0,
     "Introduced in King et al. (1994) for medium-to-dark tone combined with moderate-to-high saturation (e.g., Hope Diamond: Fancy Deep grayish blue).", "gg", "pp. 130, 147, Fig. 20"),
    ("grade.fancy_dark", 9, "Fancy Dark", "Dark to very dark", "Low to moderate", 1, 1, 0,
     "Dark tone with lower saturation than Fancy Deep (common in dark grayish/brownish greens and Classic chameleon diamonds).", "gg", "pp. 112–113, 145–147, Fig. 20"),
]

GEMEWIZARD_NOTATIONS = [
    ("gw.slpP", "Fancy slpP", "Fancy slightly purplish Pink", "Pink (P)", "sl = slightly",
     "Gemewizard shorthand; GIA does NOT use 'slightly' or 'strongly' prefix words in official colored diamond color grades.", "gw", "p. 1"),
    ("gw.stpR", "Fancy deep stpR", "Fancy deep strongly purplish red", "Red (R)", "st = strongly",
     "Gemewizard shorthand; GIA expresses stronger modifiers via hyphenation (e.g., Purple-Red) rather than 'strongly'.", "gw", "p. 1"),
    ("gw.gy_yg", "Fancy light GY/YG", "Fancy light equal Green-Yellow / Yellow-Green", "Equal G & Y", "Equal dual hue",
     "Gemewizard equal-hue notation; in GIA colored diamond nomenclature, the final hue is always dominant (Green-Yellow = yellow dominant; Yellow-Green = green dominant).", "gw", "p. 1"),
    ("gw.grades", "6 Fancy Grades", "Light, Fancy Light, Fancy, Fancy Intense, Fancy Vivid, Fancy Dark", "All 27 GemePro hues", "Grade set",
     "Gemewizard Diamond Mode documents 6 grade tiers on its help reference, whereas GIA uses 9 terms (including Faint, Very Light, and Fancy Deep).", "gw", "p. 1"),
    ("gw.protocol", "GemePro Viewing Protocol", "Face-up only, non-fluorescent matte-white tray, overhead light perpendicular to table", "Viewing environment", "Protocol",
     "Consistent with face-up colored diamond evaluation, though screen comparisons cannot substitute for physical masterstones in a standardized grading box.", "gw", "p. 1"),
]

COLOR_CAUSES = [
    ("cause.n3_cape", "N3 & N2 Nitrogen Aggregates (Cape Series)", "N3 (3N + Vacancy)",
     "Selective absorption of violet/blue light by three-nitrogen-atom complexes around a vacancy.",
     "Sharp zero-phonon line at 415.2 nm (N3) with sidebands at 423, 435, 452, 465, and 478 nm (N2).",
     "Near-colorless (K–Z) to Fancy Vivid Yellow", "Type Ia (IaA/IaB/IaAB)",
     "Blue LWUV fluorescence (often weak/none in strong yellows; 92% of fluorescent yellows in King 2005 fluoresced blue).",
     "Accounts for 92.8% of natural Type I yellow diamonds (King 2005 Group 1, n=10,399).", "gg", "pp. 202–203, Fig. 17A"),
    ("cause.type_ib", "Isolated Single Nitrogen (C-Center)", "C-center (single substitutional N)",
     "Broad absorption continuum rising smoothly from ~500 nm toward ultraviolet.",
     "FTIR sharp peak at 1344 cm⁻¹ and broad band ~1130 cm⁻¹; featureless visible spectrum rising below 500 nm.",
     "Intense / Vivid Yellow ('True Canary'), Orangy Yellow, Orange, Brownish Yellow", "Type Ib (pure or mixed IaA/Ib)",
     "Typically inert to UV or weak yellow/orange; rare green H3 if annealed.",
     "Only ~0.8% of natural Type I yellow diamonds (King 2005 Group 4); also common in HPHT synthetic yellow diamonds—requires lab screening.", "gg", "pp. 203–204, 256, 275"),
    ("cause.h3_h4", "H3 & H4 Nitrogen-Vacancy Aggregates", "H3 (2N + V) / H4 (4N + V)",
     "Blue absorption coupled with green visible luminescence (transmission luminescence).",
     "H3 zero-phonon line at 503.2 nm (496 nm for H4) with absorption sidebands in blue/violet.",
     "Yellow, Greenish Yellow, Yellow-Green ('green transmitters')", "Type IaB (H3) / Type IaA+IaB (H4)",
     "Characteristic green luminescence under visible blue light and LWUV.",
     "Observed in 1.7% of natural Type I yellow diamonds (King 2005 Group 3); also widely produced by irradiation + annealing or HPHT treatment of Type Ia.", "gg", "pp. 70–75, 203, 262"),
    ("cause.gr1_radiation", "GR1 Radiation-Induced Carbon Vacancy", "GR1 (Neutral single carbon vacancy, V⁰)",
     "Natural alpha, beta, or gamma radiation from radioactive minerals/fluids displaces carbon atoms, absorbing red/orange light.",
     "GR1 zero-phonon line at 741.2 nm with broad absorption band ~550–741 nm; often accompanied by 3H (503.5 nm) and ND1 (393.6 nm).",
     "Green, Bluish Green, Blue-Green, Yellowish Green", "Type Ia or Type IIa (e.g., Dresden Green is Type IIa)",
     "Usually inert or weak; natural surface stains (green/brown) on naturals or culet aid origin assessment.",
     "Accounts for nearly half of >50,000 natural green diamonds seen at GIA (Breeding et al. 2018). Vacancies mobilize >600°C—jewelers must avoid overheating GR1 green diamonds during repair or polishing.", "gg_green18", "Spring 2018, pp. 3–6; G&G Review pp. 14–30"),
    ("cause.pink_550nm", "Plastic Deformation (550 nm Pink Lamellae)", "550 nm broad band (deformation-related)",
     "Absorption centered near ~550 nm (green-yellow) transmits red and blue, creating pink to red/purple color concentrated in parallel octahedral {111} slip planes (usually cut with {100} table).",
     "Broad ~550 nm absorption band (often with 390 nm band); Type IaA>B (e.g., Siberia) shows sharp straight 'slip/glide planes' with colorless zones between, whereas Type IaA<B (e.g., Argyle) shows softer 'graining' (Eaton-Magaña et al. 2018).",
     "Pink, Purplish Pink, Purple-Pink, Orangy Pink, Red, Purplish Red", "Type IaA/IaB (78% of King 2002 pinks) and Type IIa (22%, e.g., Golconda/Steinmetz/Winston Pink Legacy)",
     "Variable blue or orange-yellow fluorescence; strong strain birefringence along slip planes.",
     "Natural pink diamonds rarely show NV⁻ (637 nm) as primary color cause; Golconda/Type IIa pinks show more evenly distributed color than Argyle Type Ia pinks.", "gg_pink18", "Winter 2018, pp. 354–356; G&G Review pp. 172–189"),
    ("cause.brown_deformation", "Plastic Deformation Vacancy Clusters (Brown)", "Extended vacancy clusters along {111} slip planes",
     "Broad, monotonically increasing absorption from red into ultraviolet along plastically deformed octahedral planes.",
     "Featureless sloping visible absorption; prominent brown graining and 'tatami' anomalous double refraction between crossed polarizers; often amber center (~4165 cm⁻¹) in FTIR.",
     "Brown, Brownish Yellow, Brown-Pink, Champagne, Cognac", "Type Ia and Type IIa",
     "Variable; often inert or yellow-green/blue.",
     "HPHT annealing of Type IIa brown diamonds dissolves vacancy clusters, decolorizing them to colorless (D–F) or revealing latent pink/blue hues.", "gg", "pp. 89, 271–275"),
    ("cause.boron_iib", "Substitutional Boron Acceptor (Type IIb)", "Uncompensated substitutional Boron (B)",
     "Infrared-to-red absorption continuum extending from mid-IR across the red end of visible light leaves blue transmission.",
     "Diagnostic mid-IR peaks at 2802, 2455, and 2928 cm⁻¹; complete absence of detectable nitrogen; SWUV transparency down to ~225 nm.",
     "Blue, Grayish Blue, Greenish Blue, Violetish Blue (Faint to Fancy Vivid)", "Type IIb",
     "Inert to LWUV; SWUV often inert or weak red/blue-green phosphorescence (Hope Diamond famously phosphoresces strong orange-red).",
     "Electrically semiconductive (462 of 462 stones in King 1998 tested conductive); average saturation is <1/3 that of yellow diamonds.", "gg", "pp. 11–13, 150–171, 232–244"),
    ("cause.hydrogen", "Hydrogen-Related Defect Centers", "C–H / H-related (3107 cm⁻¹ family)",
     "High hydrogen concentrations produce violet-gray-blue or yellow-brown absorptions without electrical conductivity.",
     "Sharp FTIR peaks at 3107, 1405, 4496, 4167, 3236, 2786 cm⁻¹; visible bands at 474, 545, 555, 563 nm and ~700–860 nm.",
     "Grayish Blue, Gray-Violet, Violet (nonconductive), Brownish Yellow, Grayish Yellow", "Type Ia (high nitrogen + high hydrogen)",
     "Frequently yellow or chalky green/blue LWUV fluorescence.",
     "Explains natural-color NONCONDUCTIVE gray-to-blue and violet diamonds (Fritsch & Scarratt 1992) and 4.0% of natural yellow diamonds (King 2005 Group 2).", "gg", "pp. 91–97, 203"),
    ("cause.chameleon_480", "480 nm Band & Chameleon Defect Complex", "480 nm band + H + Ni-related complex",
     "Broad 480 nm absorption plus 600–900 nm red/NIR absorption causes olive-green room-temperature color that shifts reversibly upon gentle heating (~150°C) or dark storage.",
     "Broad 480 nm band, 425 nm H-band, FTIR 3107/1405 cm⁻¹; Classic = IaA + weak Ib (1344 cm⁻¹); Reverse = high IaB + H; PL Ni-related 794/882 nm.",
     "Grayish Yellowish Green / Olive → Intense Yellow/Orangy Yellow (Classic); Light Yellow → Greenish Yellow (Reverse)", "Type IaA (Classic) / Type IaB (Reverse)",
     "Diagnostic strong, persistent yellow phosphorescence after SWUV excitation (up to >1 hour in Classic chameleons).",
     "UV phosphorescence + FTIR identifies chameleons safely without needing repeated heating (Hainschwang et al. 2005, n=39).", "gg", "pp. 110–125"),
    ("cause.amber_center", "Amber Center (Deformed Type Ia)", "Amber center (~4165 cm⁻¹)",
     "Defect linked to plastic deformation in nitrogen-bearing diamonds contributing to brown-yellow and orange-brown bodycolors.",
     "Characteristic near-IR absorption centered at ~4165 cm⁻¹ (range 4065–4165 cm⁻¹).",
     "Brown-Yellow, Orangy Brown, Brownish Orange", "Type Ia (plastically deformed)",
     "Variable yellow/orange or inert.",
     "Documented in natural brown-yellow diamonds exhibiting both amber center and pink lamellae.", "gg", "p. 259"),
    ("cause.nickel", "Nickel-Related Optical Centers", "Ni / Ni–N defect complexes",
     "Trace nickel incorporated during diamond growth produces distinctive sharp absorptions and luminescence.",
     "PL/Vis features near 794 nm, 883/884 nm doublet (or 882 nm), 701/926 nm.",
     "Yellow, Yellowish Green, Chameleon-associated", "Type Ia (high-N natural) and HPHT synthetic (Ni catalyst)",
     "Distinctive yellow-green luminescence patterns.",
     "Found in rare natural high-nickel diamonds as well as HPHT synthetics grown with Ni-alloy catalysts—requires careful lab separation.", "gg", "pp. 122, 260–266"),
    ("cause.black_inclusions", "Dense Dark Mineral & Graphite Inclusions", "Graphite, magnetite, hematite, sulfides",
     "Opaque black appearance results from extreme light absorption and scattering by myriad microscopic dark inclusions and graphitized fractures rather than lattice defects.",
     "Usually Type Ia; opaque or near-opaque; graphite/iron oxide phases confirmed by Raman/XRD; some stones weakly magnetic (magnetite).",
     "Fancy Black", "Type Ia (most) or polycrystalline carbonado",
     "Inert to UV.",
     "Distinguish natural inclusion-colored black diamonds from artificially irradiated very dark green ('black') or high-temperature graphitized diamonds.", "gg", "pp. 84–88, 99–108, 281"),
    ("cause.white_clouds", "Submicroscopic Clouds, Dislocation Loops & Nano-Inclusions", "Dislocation loops (hazy IaB) / 20–200 nm solid-N nano-inclusions (cloudy)",
     "Light scattering by submicroscopic defects creates translucent milky or opalescent white appearance (distinct from D–F colorless 'white' diamonds).",
     "TEM research (Eaton-Magaña et al. 2019) separates 'hazy' Fancy white (dislocation loops formed from Type IaB platelets at 2400–2700°C) from 'cloudy' Fancy white (20–200 nm negative-crystal nano-inclusions of solid nitrogen).",
     "Fancy White", "Type Ia (predominantly IaB-rich)",
     "Often strong blue or chalky white LWUV/SWUV fluorescence.",
     "Fewer than 2,000 natural Fancy white & Fancy black stones submitted to GIA since 2008; graded solely as 'Fancy white'.", "gg_wb19", "Fall 2019, pp. 320–323; G&G Review pp. 148, 289"),
]

DIAMOND_TYPES = [
    ("type.iaa", "Type IaA", "Type I (Nitrogen-bearing)", "Pairs of adjacent substitutional nitrogen atoms (A aggregates)",
     "Strong absorption peak at 1282 cm⁻¹ (one-phonon region 1000–1332 cm⁻¹).",
     "Opaque below ~300 nm (absorbs SWUV)", "Electrically nonconductive",
     "Colorless to yellow (with N3), brown, Classic chameleon (IaA + H), pink (with 550 nm band)",
     "Very common in natural diamonds (A aggregates alone are optically inactive in the visible spectrum).", "gg", "pp. 115–116, 202–204"),
    ("type.iab_pure", "Type IaB", "Type I (Nitrogen-bearing)", "Four nitrogen atoms symmetrically surrounding a vacancy (B aggregates) + platelets",
     "Strong absorption peak at 1175 cm⁻¹ and 1010 cm⁻¹; platelet peak at ~1358–1375 cm⁻¹.",
     "Opaque below ~300 nm (absorbs SWUV)", "Electrically nonconductive",
     "Yellow (with N3/H3), Reverse chameleon (high IaB + H), Fancy White (cloud-rich), Brown",
     "Represents prolonged high-temperature mantle residence; common in combination with IaA.", "gg", "pp. 115–116, 203, 289"),
    ("type.iaab", "Type IaAB", "Type I (Nitrogen-bearing)", "Mixture of A aggregates (2N) and B aggregates (4N+V), usually accompanied by N3 (3N+V)",
     "Combined 1282 cm⁻¹ (A) and 1175 cm⁻¹ (B) peaks in mid-IR.",
     "Opaque below ~300 nm", "Electrically nonconductive",
     "Vast majority (~95%+) of natural diamonds: D–Z, Cape Fancy Yellows (92.8% of Type I yellows), Argyle Pinks (78% of King 2002 pinks), Browns, Greens (with GR1)",
     "Most abundant natural diamond classification (~98% of all natural diamonds are Type Ia).", "gg", "pp. 176–177, 202–203"),
    ("type.ib", "Type Ib", "Type I (Nitrogen-bearing)", "Isolated single substitutional nitrogen atoms (C-centers)",
     "Sharp peak at 1344 cm⁻¹ and broad band ~1130 cm⁻¹.",
     "Opaque below ~300 nm (absorbs strongly below 500 nm)", "Electrically nonconductive",
     "Intense/Vivid 'True Canary' Yellow, Orangy Yellow, Orange, Brownish Yellow",
     "Extremely rare in nature (~0.1% of natural diamonds; only 0.8% of King 2005 yellow subset), but typical of as-grown HPHT yellow synthetics.", "gg", "pp. 203–204, 256, 275"),
    ("type.iia", "Type IIa", "Type II (Virtually nitrogen-free)", "No infrared-detectable nitrogen (<~1–5 ppm) or boron",
     "No nitrogen peaks in 1000–1332 cm⁻¹ one-phonon region; only intrinsic two-phonon diamond absorption (1500–2665 cm⁻¹).",
     "Transparent to SWUV down to ~225 nm", "Electrically nonconductive",
     "Colorless ('Golconda'), Brown (plastic deformation), Pink (22% of King 2002 pinks, e.g., Steinmetz Pink), Green (e.g., Dresden Green), Orange (e.g., Pumpkin)",
     "Rare (~1–2% of natural diamonds); prime starting material for HPHT decolorization and CVD synthetic growth—always warrants lab screening.", "gg", "pp. 14–30, 32–42, 44, 177"),
    ("type.iib", "Type IIb", "Type II (Boron-bearing)", "Trace uncompensated substitutional boron (typically <1 ppm); virtually no nitrogen",
     "Diagnostic boron peaks at 2802, 2455, and 2928 cm⁻¹; no nitrogen absorption in 1000–1332 cm⁻¹.",
     "Transparent to SWUV down to ~225 nm", "Electrically semiconductive (p-type semiconductor)",
     "Blue, Grayish Blue, Violetish Blue, Gray (e.g., Hope, Blue Heart, Heart of Eternity)",
     "Exceedingly rare (<0.1% of natural diamonds); 100% of the 462 natural blue diamonds in King (1998) were electrically conductive.", "gg", "pp. 11–13, 150–171, 232–244"),
]

TREATMENTS_SCREENING = [
    ("treat.irradiation", "Laboratory Irradiation (Electron / Neutron / Cyclotron)", "Color Treatment",
     "Green, Blue-Green, Bluish Green, Very Dark Green ('Black')",
     "Color zoning concentrated at the culet, pavilion facets, or girdle ('umbrella effect' in cyclotron stones); absence of natural brown/green radiation stains on naturals.",
     "GR1 (741.2 nm) present as in natural stones; electron irradiation penetrates shallowly near faceted surfaces, whereas neutron irradiation colors uniformly. Requires cryogenic UV-Vis/PL/FTIR.",
     "GIA reports treated color origin and historically did not assign full natural Fancy grades on treated stones (updated modern reports clearly disclose 'Artificially Irradiated').",
     "Presence of GR1 alone NEVER proves either natural or treated origin; green diamonds require advanced gemological lab examination.", "gg", "pp. 70–75, 148, 226–231"),
    ("treat.irrad_anneal", "Irradiation + Annealing (Heat)", "Color Treatment",
     "Yellow, Orange, Brown, Pink, Red, Purple, Greenish Yellow",
     "Color zoning near culet/facets; unusually strong green transmission luminescence (H3) or bright orange-red fluorescence (NV centers in pink/red).",
     "H1b (4935 cm⁻¹) and H1c (5165 cm⁻¹) NIR peaks, 595 nm absorption line (diagnostic of irradiated + annealed Type Ia), strong H3 (503.2 nm)/H4 (496 nm), or strong NV⁰ (575 nm) / NV⁻ (637 nm) in treated pinks/reds.",
     "Disclosed as artificially irradiated and annealed.",
     "Scarratt (1982) noted that rare natural stones can show many irradiation-related bands; multiple converging spectral and microscopic cues are mandatory.", "gg", "pp. 70–75, 173, 256"),
    ("treat.hpht", "HPHT Annealing (High Pressure, High Temperature)", "Color Treatment",
     "Colorless (from Type IIa brown), Vivid Yellow / Yellow-Green / Greenish Yellow (from Type Ia brown), Pink/Blue enhancement",
     "Graphitized/etched fractures, frosted naturals, strong green H3 transmission luminescence in treated Type Ia greenish yellows; loss of brown graining.",
     "Dissolution of brown vacancy clusters; in Type Ia, conversion of N aggregates creating strong H3 (503.2 nm) + H2 (986.3 nm) + isolated N (1344 cm⁻¹); PL ratios of NV⁰ (575) / NV⁻ (637) and FWHM shifts in Type IIa.",
     "Disclosed as HPHT-processed / color origin treated.",
     "Cannot be identified reliably by standard loupe alone; requires FTIR + cryogenic PL spectroscopy.", "gg", "pp. 40, 122, 262"),
    ("treat.multistep", "Multi-Step Treatment (HPHT + Irradiation + Annealing)", "Color Treatment",
     "Intense Pink, Red, Purplish Red, Purple, Intense Yellow-Orange",
     "Intense uniform pink/red color lacking natural parallel {111} pink graining; often strong orange-red fluorescence under LWUV/SWUV.",
     "Dominated by strong NV⁻ (637 nm) and NV⁰ (575 nm) centers rather than natural 550 nm plastic-deformation band; H2/H3/595 nm signatures.",
     "Disclosed as treated color origin.",
     "High-value pink/red diamonds without natural pink graining should always undergo advanced laboratory testing.", "gg", "pp. 76–83, 173–175"),
    ("treat.coating", "Surface Coatings & Thin Films", "Surface Treatment",
     "Blue, Pink, Purple, Yellow, Orange (applied to D–Z or pale stones)",
     "Iridescent sheen in reflected light, scratches/worn edges along pavilion facet junctions, color concentrated on pavilion facets or near girdle.",
     "Non-permanent surface film detectable under diffused reflected light, high magnification, or chemical/optical surface analysis.",
     "Non-permanent coating; disclosed as surface-coated.",
     "Inspect pavilion facet junctions at 10×–60× in reflected light before assuming bodycolor.", "gg", "pp. 70–75"),
    ("treat.synthetics", "Laboratory-Grown Colored Diamonds (HPHT & CVD)", "Synthetic Origin",
     "Yellow/Orange (HPHT Type Ib), Blue (HPHT Type IIb), Pink/Red (irradiated/annealed HPHT or CVD), Colorless-to-Brown (CVD)",
     "HPHT: hourglass/cuboctahedral color zoning, metallic flux inclusions, cross-shaped fluorescence patterns. CVD: striated/layered strain patterns, pinpoint clouds, brown/pink post-growth traits.",
     "HPHT: pure Type Ib (1344 cm⁻¹), Ni-related 883/884 nm PL doublet, strong phosphorescence (Type IIb synthetic). CVD: SiV⁻ doublet at 736.6/736.9 nm, 3123 cm⁻¹ H-peak.",
     "Disclosed as Laboratory-Grown Diamond (HPHT or CVD) plus any post-growth color treatment.",
     "Screening instruments (SWUV transparency, DiamondView, PL/FTIR) are mandatory because synthetic colored diamonds share the same refractive index and hardness as natural diamonds.", "gg", "pp. 122, 204, 260–266"),
    ("screen.natural_cues", "Natural Color Examination Cues (Educational Reference)", "Examination Reference",
     "All natural fancy colors",
     "Green/brown radiation stains confined to naturals or surface-reaching fractures (green); parallel {111} pink/brown graining (pink/brown); electrical conductivity (Type IIb blue); persistent yellow SWUV phosphorescence (chameleon).",
     "FTIR diamond type + cryogenic UV-Vis + photoluminescence (PL) + DiamondView fluorescence imaging.",
     "GIA issues origin-of-color determinations only after full instrumental laboratory analysis.",
     "No single visual feature guarantees natural origin—MineralAtlas provides educational reference only and NEVER performs automated origin determination.", "gg", "pp. 14–30, 110–125, 150–189, 226–244"),
]

DIAMOND_TERMINOLOGY = [
    ("term.argyle_champagne", "Champagne & Cognac (C1–C7)", "Commercial / Mine Trade Scale",
     "Light Brown through Fancy Dark Brown / Orangy Brown",
     "Trade scale popularized by the Argyle mine (Western Australia) for natural brown diamonds: C1–C2 Light Champagne, C3–C4 Medium Champagne, C5–C6 Dark Champagne, and C7 Fancy Cognac.",
     "Commercial marketing scale—NOT official GIA report nomenclature (GIA uses D–Z with Faint/Very Light/Light brown, then Fancy Light to Fancy Dark brown).", "gg", "pp. 89, 128"),
    ("term.argyle_pink", "Argyle Pink Scale (1P–9P / PP / PR / PC)", "Commercial / Mine Trade Scale",
     "Faint Pink through Fancy Vivid Pink / Purplish Pink / Brownish Pink",
     "Historical Argyle mine sorting scale ranking pink intensity from 1P (most intense) to 9P (palest), with hue prefixes such as PP (Purplish Pink), P (Pink), PR (Pink Rosé), and PC (Pink Champagne).",
     "Mine-specific commercial classification; GIA reports use its 27-hue / 9-grade nomenclature independently.", "gg", "pp. 76–83, 128, 173"),
    ("term.canary", "Canary Yellow ('True Canary')", "Historical / Commercial Trade Term",
     "Fancy Intense Yellow or Fancy Vivid Yellow (often pure Type Ib)",
     "Trade term applied to richly saturated pure yellow diamonds. In strict gemological usage ('True Canary'), refers to rare natural Type Ib diamonds colored by isolated single nitrogen atoms (0.8% of King 2005 yellow study).",
     "Informally used in the trade for both Type Ia and Type Ib strong yellows; not an official GIA grade.", "gg", "pp. 203–204, 256, 269"),
    ("term.cape", "Cape Series / Cape Yellow", "Historical / Gemological Term",
     "Near-colorless to Light Yellow (K–Z) and Type Ia N3-colored Fancy Yellow",
     "Historical name (from the Cape Province, South Africa) for Type Ia diamonds displaying the N3/N2 'Cape' absorption lines (415.2 nm and 478 nm), accounting for 92.8% of natural Type I yellow diamonds.",
     "Describes spectroscopic cause (N3 center), not a specific GIA color grade.", "gg", "pp. 202–203"),
    ("term.chameleon", "Chameleon Diamond (Classic vs. Reverse)", "Gemological / Trade Term",
     "Typically Fancy Dark/Deep Grayish Yellowish Green or Brownish Greenish Yellow (Classic)",
     "Rare natural diamond exhibiting reversible temporary color change upon gentle heating (~150°C, thermochromism) and/or prolonged dark storage (photochromism), accompanied by persistent yellow SWUV phosphorescence. GIA currently recognizes only 'Classic' (both thermo- and photochromic) stones as chameleons.",
     "Reported as a comment on GIA/LMHC reports ('temporarily changes color when gently heated or left in darkness').", "gg", "pp. 110–125; Scale.pdf p. 8"),
    ("term.golconda", "Golconda Type (Type IIa)", "Historical Trade Term",
     "Colorless or pure Type IIa Pink/Blue/Green diamonds",
     "Historical reference to ancient Indian alluvial deposits famed for exceptionally pure, nitrogen-free Type IIa diamonds (e.g., Agra, Darya-i-Nur, Hope/Tavernier Blue).",
     "Refers historically to Indian provenance or loosely in trade to Type IIa clarity/purity—cannot prove geographic origin on its own.", "gg", "pp. 4–5, 174–177"),
    ("term.olive", "Olive Diamond", "Commercial / Historical Term",
     "Grayish Yellowish Green / Brownish Greenish Yellow",
     "Common trade shorthand for dark grayish/brownish green-yellow diamonds (including many Classic chameleon diamonds and hydrogen-rich stones). Appears in older 12-basic-hue summaries.",
     "Not an official hue on GIA's 27-hue circle (GIA uses combinations of Grayish/Brownish + Greenish Yellow / Yellowish Green).", "gg", "pp. 110–113, 144; CDGS p. 1"),
    ("term.fancy_white_black", "Fancy White & Fancy Black", "Official GIA Special Categories",
     "Fancy White / Fancy Black (single Fancy grade only)",
     "GIA applies only the 'Fancy' modifier to natural opalescent/milky white diamonds and opaque inclusion-colored black diamonds to avoid redundant phrases like 'Light white' or 'Dark black'.",
     "Official GIA convention (King et al. 1994, p. 148).", "gg", "pp. 148, 281, 289"),
    ("term.additional_color", "'Additional' Color Comment", "Official GIA Report Convention",
     "Reported as comment, excluded from characteristic color grade",
     "When a diamond displays a distinct secondary localized color (such as an orange iron-oxide fracture stain in a blue diamond), GIA omits it from the main color grade and notes it as a report comment.",
     "Distinct from modifying hues in the characteristic bodycolor.", "gg", "pp. 148, 217"),
    ("term.mounted_range", "Mounted Color Grade Range", "Official GIA Report Convention",
     "Expressed as a range (e.g., Fancy Light to Fancy yellow)",
     "Because mountings influence light return and face-up color perception, GIA expresses color grades for mounted colored diamonds as a range rather than a single grade.",
     "Unmounted examination in a standardized viewing box is always preferred.", "gg", "p. 148"),
]

# Verified Published Research Studies from G&G in Review: Colored Diamonds
DIAMOND_STUDIES = [
    (
        "study.blue_1998",
        "Natural-Color Type IIb Blue Diamonds",
        "John M. King, Thomas M. Moses, James E. Shigley, Christopher M. Welbourn, Simon C. Lawson, and Martin Cooper",
        1998,
        462,
        "Blue",
        "Comprehensive GIA study of 462 natural-color Type IIb blue diamonds (0.08–45.52 ct). All 462 tested electrically conductive. Blue occupies less than 1/3 the saturation range of yellow; 49% graded Fancy, 18% Fancy Intense, 10% Fancy Deep, 10% Fancy Light, and only 1% Fancy Vivid. Of 294 graded for clarity, 84% were VS2 or higher.",
        "gg",
        "pp. 150–171 (Fig. 6 p. 159; Table 2 p. 159)",
    ),
    (
        "study.pink_2002",
        "Natural-Color Pink Diamonds",
        "John M. King, James E. Shigley, Shane S. Guhin, Thomas H. Gelb, and Matthew Hall",
        2002,
        1490,
        "Pink",
        "GIA characterization of 1,490 natural-color pink diamonds spanning 8 hues from reddish purple to orange. 1,166 (78.3%) were Type I and 324 (21.7%) were Type II. In the four stronger grades (n = 972), Pink (290) and Purplish pink (283) dominated, while Brown-pink (75), Brownish pink (66), and Brownish orangy pink (66) were significant low-saturation groups.",
        "gg",
        "pp. 172–189 (Tables 2 & 3, p. 177)",
    ),
    (
        "study.yellow_2005",
        "Natural-Color Yellow Diamonds",
        "John M. King, James E. Shigley, Thomas H. Gelb, Shane S. Guhin, Matthew Hall, and Wuyi Wang",
        2005,
        24668,
        "Yellow",
        "Massive GIA study of 24,668 natural-color yellow diamonds (average weight 3.23 ct in 2003; 94% fancy shapes, led by rectangular/radiant at 38%). Clarity (n = 17,152) was 80% VS2 or higher. Spectroscopy (n = 10,399 Type I) showed 92.8% Cape (Group 1), 4.0% Hydrogen-rich (Group 2), 1.7% H3 green transmitters (Group 3), 0.8% Type Ib canary (Group 4), and 0.7% mixed Ia+weak Ib (Group 5).",
        "gg",
        "pp. 190–212 (Figs. 5, 6, 8, 10, 17; pp. 196–205)",
    ),
    (
        "study.chameleon_2005",
        "Collection of Chameleon Diamonds",
        "Thomas Hainschwang, Dusan Simic, Emmanuel Fritsch, Branko Deljanin, Sharrie Woodring, and Nicholas DelRe",
        2005,
        39,
        "Chameleon (Green-Yellow)",
        "Study of 39 chameleon diamonds (0.29–1.93 ct) differentiating Classic chameleons (31 stones, 79.5%: both thermochromic at ~150°C and photochromic in darkness; IaA + weak Ib + H) from Reverse chameleons (8 stones, 20.5%: solely thermochromic yellow → greenish yellow; high IaB + H). All 39 showed persistent yellow SWUV phosphorescence.",
        "gg",
        "pp. 110–125 (Table 1, pp. 112–113)",
    ),
    (
        "study.pink_decade_2018",
        "Decade GIA Pink, Purple, Red & Brown Diamond Study (2008–2016)",
        "Sally Eaton-Magaña, Troy Ardon, Karen V. Smit, Christopher M. Breeding, and James E. Shigley",
        2018,
        90000,
        "Pink / Red / Purple",
        "Large-scale GIA database compilation of 90,000+ natural-color pink, purple, red, and brown diamonds examined between 2008 and 2016. Unmodified pink led at 40% (54% of unmodified pinks were Faint, Very Light, or Light), followed by pinkish purple/purplish pink (28%), brownish pink/pinkish brown (17%), orangy pink (10%), unmodified brown (3%), modified purple (1%), unmodified red (0.5%), modified red (0.4%), and unmodified purple (0.05%).",
        "gg_pink18",
        "Winter 2018, pp. 352–355 (Fig. 3)",
    ),
    (
        "study.blue_decade_2018",
        "Decade GIA Blue, Gray & Violet Diamond Compilation",
        "Sally Eaton-Magaña, Christopher M. Breeding, and James E. Shigley",
        2018,
        15000,
        "Blue / Gray / Violet",
        "Decade GIA compilation of 15,000+ natural-color blue, gray, and violet diamonds (including >6,000 unmodified blue). Unmodified blue (37.8%) and gray (33.1%) dominated, followed by gray-blue/blue-gray, green-blue, and rare hydrogen-rich violet (e.g., Argyle Type IaB HGBV, van der Bogert et al. 2009). Over the same decade, green/blue/pink-red combined comprised <0.4% of all GIA diamond submissions, and pure green/blue/red <0.07%.",
        "gg_blue18",
        "Summer 2018, pp. 112–115; Spring 2018, p. 2",
    ),
]

# Format: (study_id, series_name, metric_unit, label, display_order, count_value, percent_value, sub_value_a, sub_label_a, sub_value_b, sub_label_b, notes)
DIAMOND_STUDY_SERIES = [
    # Blue 1998 — Fancy Grades (n = 462, exact counts from Fig. 6 p. 159)
    ("study.blue_1998", "Fancy Grade Distribution (n = 462)", "stones", "Faint", 1, 9, 1.9, None, None, None, None, "2% rounded in Fig. 6"),
    ("study.blue_1998", "Fancy Grade Distribution (n = 462)", "stones", "Very Light", 2, 10, 2.2, None, None, None, None, "2% rounded in Fig. 6"),
    ("study.blue_1998", "Fancy Grade Distribution (n = 462)", "stones", "Light", 3, 27, 5.8, None, None, None, None, "6% rounded in Fig. 6"),
    ("study.blue_1998", "Fancy Grade Distribution (n = 462)", "stones", "Fancy Light", 4, 44, 9.5, None, None, None, None, "10% rounded in Fig. 6"),
    ("study.blue_1998", "Fancy Grade Distribution (n = 462)", "stones", "Fancy", 5, 226, 48.9, None, None, None, None, "49% rounded in Fig. 6"),
    ("study.blue_1998", "Fancy Grade Distribution (n = 462)", "stones", "Fancy Intense", 6, 84, 18.2, None, None, None, None, "18% rounded in Fig. 6"),
    ("study.blue_1998", "Fancy Grade Distribution (n = 462)", "stones", "Fancy Deep", 7, 46, 10.0, None, None, None, None, "10% in Fig. 6"),
    ("study.blue_1998", "Fancy Grade Distribution (n = 462)", "stones", "Fancy Dark", 8, 10, 2.2, None, None, None, None, "2% rounded in Fig. 6"),
    ("study.blue_1998", "Fancy Grade Distribution (n = 462)", "stones", "Fancy Vivid", 9, 6, 1.3, None, None, None, None, "1% rounded in Fig. 6"),
    # Blue 1998 — Clarity (n = 294)
    ("study.blue_1998", "Clarity Distribution (n = 294)", "stones", "FL / IF", 1, 86, 29.3, None, None, None, None, "High purity typical of Type IIb"),
    ("study.blue_1998", "Clarity Distribution (n = 294)", "stones", "VVS1 – VVS2", 2, 63, 21.4, None, None, None, None, "51% VVS or better"),
    ("study.blue_1998", "Clarity Distribution (n = 294)", "stones", "VS1 – VS2", 3, 98, 33.3, None, None, None, None, "84% VS2 or better"),
    ("study.blue_1998", "Clarity Distribution (n = 294)", "stones", "SI1 – I3", 4, 47, 16.0, None, None, None, None, "Few solid inclusions; graining common"),
    # Pink 2002 — Table 2 Grade x Diamond Type (n = 1,490: 1,166 Type I + 324 Type II)
    ("study.pink_2002", "Grade × Diamond Type (n = 1,490)", "stones", "Faint", 1, 114, 7.7, 64, "Type I", 50, "Type II", "Table 2, p. 177"),
    ("study.pink_2002", "Grade × Diamond Type (n = 1,490)", "stones", "Very Light", 2, 78, 5.2, 49, "Type I", 29, "Type II", "Table 2, p. 177"),
    ("study.pink_2002", "Grade × Diamond Type (n = 1,490)", "stones", "Light", 3, 170, 11.4, 99, "Type I", 71, "Type II", "Table 2, p. 177"),
    ("study.pink_2002", "Grade × Diamond Type (n = 1,490)", "stones", "Fancy Light", 4, 156, 10.5, 104, "Type I", 52, "Type II", "Table 2, p. 177"),
    ("study.pink_2002", "Grade × Diamond Type (n = 1,490)", "stones", "Fancy", 5, 488, 32.8, 402, "Type I", 86, "Type II", "Table 2, p. 177"),
    ("study.pink_2002", "Grade × Diamond Type (n = 1,490)", "stones", "Fancy Intense", 6, 282, 18.9, 257, "Type I", 25, "Type II", "Table 2, p. 177"),
    ("study.pink_2002", "Grade × Diamond Type (n = 1,490)", "stones", "Fancy Deep", 7, 147, 9.9, 142, "Type I", 5, "Type II", "Table 2, p. 177"),
    ("study.pink_2002", "Grade × Diamond Type (n = 1,490)", "stones", "Fancy Vivid", 8, 55, 3.7, 49, "Type I", 6, "Type II", "Table 2, p. 177"),
    # Pink 2002 — Table 3 Color Modifiers in 4 Stronger Grades (n = 972)
    ("study.pink_2002", "Hue & Modifier Breakdown (n = 972)", "stones", "Pink (straight)", 1, 290, 29.8, None, None, None, None, "Table 3, p. 177 (Fancy/Intense/Deep/Vivid)"),
    ("study.pink_2002", "Hue & Modifier Breakdown (n = 972)", "stones", "Purplish pink", 2, 283, 29.1, None, None, None, None, "Table 3, p. 177"),
    ("study.pink_2002", "Hue & Modifier Breakdown (n = 972)", "stones", "Orangy pink", 3, 123, 12.7, None, None, None, None, "Table 3, p. 177"),
    ("study.pink_2002", "Hue & Modifier Breakdown (n = 972)", "stones", "Brown-pink", 4, 75, 7.7, None, None, None, None, "Table 3, p. 177"),
    ("study.pink_2002", "Hue & Modifier Breakdown (n = 972)", "stones", "Brownish pink", 5, 66, 6.8, None, None, None, None, "Table 3, p. 177"),
    ("study.pink_2002", "Hue & Modifier Breakdown (n = 972)", "stones", "Brownish orangy pink", 6, 66, 6.8, None, None, None, None, "Table 3, p. 177"),
    ("study.pink_2002", "Hue & Modifier Breakdown (n = 972)", "stones", "Purple-pink", 7, 50, 5.1, None, None, None, None, "Table 3, p. 177"),
    ("study.pink_2002", "Hue & Modifier Breakdown (n = 972)", "stones", "Brownish purplish pink", 8, 11, 1.1, None, None, None, None, "Table 3, p. 177"),
    ("study.pink_2002", "Hue & Modifier Breakdown (n = 972)", "stones", "Brownish purple-pink", 9, 8, 0.8, None, None, None, None, "Table 3, p. 177"),
    # Yellow 2005 — Weight (n = 24,668, Fig. 5 p. 196)
    ("study.yellow_2005", "Weight Distribution (n = 24,668)", "%", "< 0.99 ct", 1, None, 14.0, None, None, None, None, "Fig. 5, p. 196"),
    ("study.yellow_2005", "Weight Distribution (n = 24,668)", "%", "1.00 – 2.99 ct", 2, None, 56.0, None, None, None, None, "Majority of yellow submissions"),
    ("study.yellow_2005", "Weight Distribution (n = 24,668)", "%", "3.00 – 4.99 ct", 3, None, 13.0, None, None, None, None, "Nearly 1/3 weigh ≥3 ct"),
    ("study.yellow_2005", "Weight Distribution (n = 24,668)", "%", "5.00 – 9.99 ct", 4, None, 12.0, None, None, None, None, "Higher large-stone share than blue"),
    ("study.yellow_2005", "Weight Distribution (n = 24,668)", "%", "10.00+ ct", 5, None, 5.0, None, None, None, None, "23 stones >50 ct; 3 stones >100 ct"),
    # Yellow 2005 — Shape (n = 24,668, Fig. 6 p. 197)
    ("study.yellow_2005", "Cutting Shape Distribution (n = 24,668)", "%", "Rectangular / Radiant", 1, None, 38.0, None, None, None, None, "94% cut as fancy shapes to deepen face-up color"),
    ("study.yellow_2005", "Cutting Shape Distribution (n = 24,668)", "%", "Oval", 2, None, 15.0, None, None, None, None, "Fig. 6, p. 197"),
    ("study.yellow_2005", "Cutting Shape Distribution (n = 24,668)", "%", "Square / Radiant", 3, None, 14.0, None, None, None, None, "Fig. 6, p. 197"),
    ("study.yellow_2005", "Cutting Shape Distribution (n = 24,668)", "%", "Misc / Other", 4, None, 8.0, None, None, None, None, "Fig. 6, p. 197"),
    ("study.yellow_2005", "Cutting Shape Distribution (n = 24,668)", "%", "Pear", 5, None, 7.0, None, None, None, None, "Fig. 6, p. 197"),
    ("study.yellow_2005", "Cutting Shape Distribution (n = 24,668)", "%", "Cushion", 6, None, 6.0, None, None, None, None, "Fig. 6, p. 197"),
    ("study.yellow_2005", "Cutting Shape Distribution (n = 24,668)", "%", "Round Brilliant", 7, None, 6.0, None, None, None, None, "Only 6% rounds"),
    ("study.yellow_2005", "Cutting Shape Distribution (n = 24,668)", "%", "Emerald", 8, None, 3.0, None, None, None, None, "Fig. 6, p. 197"),
    ("study.yellow_2005", "Cutting Shape Distribution (n = 24,668)", "%", "Heart", 9, None, 3.0, None, None, None, None, "Fig. 6, p. 197"),
    # Yellow 2005 — Fancy Grade % (2003 vs 1998, Fig. 8 p. 200)
    ("study.yellow_2005", "Fancy Grade % (2003 vs 1998)", "%", "Fancy Light", 1, None, 21.0, 17, "1998 %", 21, "2003 %", "Fig. 8, p. 200"),
    ("study.yellow_2005", "Fancy Grade % (2003 vs 1998)", "%", "Fancy", 2, None, 46.0, 49, "1998 %", 46, "2003 %", "Fig. 8, p. 200"),
    ("study.yellow_2005", "Fancy Grade % (2003 vs 1998)", "%", "Fancy Intense", 3, None, 24.0, 26, "1998 %", 24, "2003 %", "Fig. 8, p. 200"),
    ("study.yellow_2005", "Fancy Grade % (2003 vs 1998)", "%", "Fancy Vivid", 4, None, 6.0, 4, "1998 %", 6, "2003 %", "Fig. 8, p. 200"),
    ("study.yellow_2005", "Fancy Grade % (2003 vs 1998)", "%", "Fancy Deep", 5, None, 2.0, 3, "1998 %", 2, "2003 %", "Fig. 8, p. 200"),
    ("study.yellow_2005", "Fancy Grade % (2003 vs 1998)", "%", "Fancy Dark", 6, None, 0.5, 1, "1998 (<1%)", 1, "2003 (<1%)", "Under 1% in both years"),
    # Yellow 2005 — Clarity (n = 17,152, Fig. 10 p. 200)
    ("study.yellow_2005", "Clarity Distribution (n = 17,152)", "%", "FL / IF", 1, None, 6.0, None, None, None, None, "Fig. 10, p. 200"),
    ("study.yellow_2005", "Clarity Distribution (n = 17,152)", "%", "VVS1 – VVS2", 2, None, 24.0, None, None, None, None, "30% VVS or better"),
    ("study.yellow_2005", "Clarity Distribution (n = 17,152)", "%", "VS1 – VS2", 3, None, 50.0, None, None, None, None, "80% VS2 or higher"),
    ("study.yellow_2005", "Clarity Distribution (n = 17,152)", "%", "SI1 – SI2", 4, None, 18.0, None, None, None, None, "Fig. 10, p. 200"),
    ("study.yellow_2005", "Clarity Distribution (n = 17,152)", "%", "I1 – I3", 5, None, 2.0, None, None, None, None, "Fig. 10, p. 200"),
    # Yellow 2005 — Spectroscopic Groups (n = 10,399 Type I, pp. 202–205)
    ("study.yellow_2005", "Spectroscopic Type I Groups (n = 10,399)", "%", "Group 1 · Cape (Type Ia N3/N2)", 1, None, 92.8, None, None, None, None, "Overwhelming majority of natural yellows"),
    ("study.yellow_2005", "Spectroscopic Type I Groups (n = 10,399)", "%", "Group 2 · Hydrogen-rich Type Ia", 2, None, 4.0, None, None, None, None, "Strong 3107 cm⁻¹ + 474/563 nm H features"),
    ("study.yellow_2005", "Spectroscopic Type I Groups (n = 10,399)", "%", "Group 3 · H3 Green Luminescence (IaB)", 3, None, 1.7, None, None, None, None, "Visible green luminescence from H3 (503.2 nm)"),
    ("study.yellow_2005", "Spectroscopic Type I Groups (n = 10,399)", "%", "Group 4 · True Canary (Type Ib)", 4, None, 0.8, None, None, None, None, "Isolated nitrogen (1344 cm⁻¹)"),
    ("study.yellow_2005", "Spectroscopic Type I Groups (n = 10,399)", "%", "Group 5 · High Ia + Weak Ib", 5, None, 0.7, None, None, None, None, "1650/1480/1450/1430 cm⁻¹ + weak 1344 cm⁻¹"),
    # Chameleon 2005 — Classic vs Reverse (n = 39, p. 113)
    ("study.chameleon_2005", "Chameleon Subgroups (n = 39)", "stones", "Classic (Thermo + Photochromic)", 1, 31, 79.5, None, None, None, None, "Olive-green → yellow; Type IaA + weak Ib + H; GIA-recognized"),
    ("study.chameleon_2005", "Chameleon Subgroups (n = 39)", "stones", "Reverse (Thermochromic only)", 2, 8, 20.5, None, None, None, None, "Light yellow → greenish yellow on heating; high Type IaB + H"),
    # Pink/Purple/Red/Brown Decade Study 2018 (n = 90,000+, Fig. 3 p. 355)
    ("study.pink_decade_2018", "Color Group Share (2008–2016, n = 90,000+)", "%", "Unmodified Pink", 1, None, 40.0, None, None, None, None, "54% graded Faint, Very Light, or Light"),
    ("study.pink_decade_2018", "Color Group Share (2008–2016, n = 90,000+)", "%", "Pinkish Purple to Purplish Pink", 2, None, 28.0, None, None, None, None, "Fig. 3, Winter 2018 G&G p. 355"),
    ("study.pink_decade_2018", "Color Group Share (2008–2016, n = 90,000+)", "%", "Brownish Pink to Pinkish Brown", 3, None, 17.0, None, None, None, None, "Fig. 3, Winter 2018 G&G p. 355"),
    ("study.pink_decade_2018", "Color Group Share (2008–2016, n = 90,000+)", "%", "Orangy Pink / Brownish Orangy Pink", 4, None, 10.0, None, None, None, None, "Fig. 3, Winter 2018 G&G p. 355"),
    ("study.pink_decade_2018", "Color Group Share (2008–2016, n = 90,000+)", "%", "Unmodified Brown (550 nm suite)", 5, None, 3.0, None, None, None, None, "Fig. 3, Winter 2018 G&G p. 355"),
    ("study.pink_decade_2018", "Color Group Share (2008–2016, n = 90,000+)", "%", "Purple with Brown/Gray Modifiers", 6, None, 1.0, None, None, None, None, "Fig. 3, Winter 2018 G&G p. 355"),
    ("study.pink_decade_2018", "Color Group Share (2008–2016, n = 90,000+)", "%", "Unmodified Red (Fancy red)", 7, None, 0.5, None, None, None, None, "Only 24 public-record >1 ct Fancy reds (Spring 2025)"),
    ("study.pink_decade_2018", "Color Group Share (2008–2016, n = 90,000+)", "%", "Modified Red (Brown/Purple/Orange-Red)", 8, None, 0.4, None, None, None, None, "Fig. 3, Winter 2018 G&G p. 355"),
    ("study.pink_decade_2018", "Color Group Share (2008–2016, n = 90,000+)", "%", "Unmodified Purple", 9, None, 0.05, None, None, None, None, "Rarest hue category in the 90,000+ study"),
    # Blue/Gray/Violet Decade Study 2018 (n = 15,000+, Summer 2018 p. 115)
    ("study.blue_decade_2018", "Color Group Share (n = 15,000+)", "%", "Unmodified Blue", 1, None, 37.8, None, None, None, None, ">6,000 stones; >50% boron Type IIb"),
    ("study.blue_decade_2018", "Color Group Share (n = 15,000+)", "%", "Gray", 2, None, 33.1, None, None, None, None, "Boron, hydrogen, or micro-inclusion causes"),
    ("study.blue_decade_2018", "Color Group Share (n = 15,000+)", "%", "Gray-Blue / Green-Blue / Violet (combined)", 3, None, 29.1, None, None, None, None, "Includes rare Argyle H-rich Type IaB violets"),
]

# 18 Verified Historic & Notable Colored Diamonds from G&G in Review
NOTABLE_DIAMONDS = [
    ("notable.hope", "The Hope Diamond", 45.52, "Fancy Deep grayish blue", "Type IIb", "Antique Cushion", "VS1", "1996 (re-examined)",
     "India (Golconda / Tavernier Blue lineage); Smithsonian Institution",
     "Electrically conductive boron-bearing Type IIb diamond; famous for strong, long-lasting orange-red phosphorescence after SWUV exposure. Benchmarked directly alongside the Blue Heart and Heart of Eternity.",
     "#2C4B7C", "gg", "pp. 11–13, 50–52"),
    ("notable.blue_heart", "The Blue Heart (Unzue / Eugénie Blue)", 30.62, "Fancy Deep blue", "Type IIb", "Heart Brilliant", "VS2", "1997 (re-examined)",
     "South Africa (Premier Mine attributed); Smithsonian Institution",
     "Higher saturation than the Hope Diamond (lacks the grayish modifier); electrically conductive Type IIb; compared side-by-side with Hope and Heart of Eternity in G&G (2003).",
     "#184B8C", "gg", "pp. 50–52, 150"),
    ("notable.heart_of_eternity", "The Heart of Eternity", 27.64, "Fancy Vivid blue", "Type IIb", "Heart Modified Brilliant", "VS2", "1999",
     "South Africa (Premier Mine); cut from 777 ct rough",
     "Exemplifies the highest saturation grade (Fancy Vivid) attainable in natural Type IIb blue diamonds; dramatically brighter and more vivid than Fancy Deep blue comparators.",
     "#1E88E5", "gg", "pp. 44–49, 50–52"),
    ("notable.dresden_green", "The Dresden Green", 41.0, "Fancy green (natural)", "Type IIa", "Antique Pear", "VS1 (est.)", "1741 (documented); 1988 GIA exam",
     "India (Golconda); Green Vault, Dresden, Germany",
     "Largest known natural-color green diamond; rare nitrogen-free Type IIa colored uniformly throughout by natural radiation (GR1 center) prior to 1741—proving natural origin long before modern irradiation.",
     "#2E8B57", "gg", "pp. 14–30"),
    ("notable.star_of_south", "The Star of the South", 128.48, "Fancy Light pinkish brown", "Type IIa (nominal)", "Cushion-shaped Oval", "VS2", "1853 (Brazil); 2002 GIA exam",
     "Minas Gerais, Brazil (cut from 261.38 ct rough)",
     "First Brazilian diamond to gain international renown; nominal Type IIa with faint pinkish brown hue caused by plastic deformation lamellae.",
     "#C49A8E", "gg", "pp. 32–42"),
    ("notable.allnatt", "The Allnatt", 101.29, "Fancy Vivid yellow", "Type Ia (Cape N3)", "Cushion", "VS2", "2000 (exhibition)",
     "South Africa (De Beers Premier Mine attributed)",
     "Among the largest Fancy Vivid yellow diamonds graded by GIA; Type Ia Cape-series N3 nitrogen defect produces extraordinary saturation.",
     "#FFD600", "gg", "pp. 44–49"),
    ("notable.steinmetz_pink", "The Steinmetz Pink (Pink Star)", 59.60, "Fancy Vivid pink", "Type IIa", "Mixed-Cut Oval", "IF (Internally Flawless)", "2001",
     "Southern Africa (cut from 132.5 ct rough)",
     "Largest Fancy Vivid pink diamond known at publication; exceptionally clean Type IIa diamond showing vivid 550 nm pink coloration.",
     "#F06292", "gg", "pp. 44–49"),
    ("notable.pumpkin", "The Pumpkin Diamond", 5.54, "Fancy Vivid orange", "Type IIa", "Cushion", "Not specified", "1997",
     "Central African Republic (cut from 11 ct rough)",
     "One of the largest known pure Fancy Vivid orange natural diamonds without brown or yellow modifiers; rare Type IIa orange.",
     "#F57C00", "gg", "pp. 44–49"),
    ("notable.ocean_dream", "The Ocean Dream", 5.51, "Fancy Deep blue-green", "Type Ia", "Triangular Modified Brilliant", "Not specified", "2003",
     "Central Africa",
     "Only known natural-color diamond of notable size graded Fancy Deep blue-green by GIA; color attributed to natural radiation exposure.",
     "#00796B", "gg", "pp. 44–49"),
    ("notable.moussaieff_red", "The Moussaieff Red", 5.11, "Fancy red", "Type Ia", "Triangular (Shield) Brilliant", "IF", "1997",
     "Minas Gerais, Brazil (cut from 13.9 ct rough)",
     "Largest known GIA-graded Fancy red diamond; pure red bodycolor caused by intense plastic deformation lamellae.",
     "#B71C1C", "gg", "pp. 44–49"),
    ("notable.hancock_red", "The Hancock Red", 0.95, "Fancy purplish red", "Type Ia", "Round Brilliant", "Not graded (inclusions visible)", "1956 (GIA); 1987 auction",
     "Brazil (attributed)",
     "Iconic 0.95 ct purplish red diamond that set a historic per-carat auction record ($926,000/ct in 1987), illustrating how rarity of color outweighs weight and clarity in fancy diamonds.",
     "#9C1C47", "gg", "pp. 6–10, 128–129"),
    ("notable.tiffany_yellow", "The Tiffany Yellow", 128.54, "Fancy yellow", "Type Ia (Cape)", "Cushion (90 facets)", "Not publicly graded", "1877 (Kimberley)",
     "Kimberley Mine, South Africa (287.42 ct rough); Tiffany & Co.",
     "Historic 90-facet cushion brilliant cut to maximize fire and rich yellow bodycolor rather than weight retention.",
     "#FBC02D", "gg", "pp. 4, 190"),
    ("notable.agra", "The Agra", 28.15, "Fancy Intense pink (recut weight)", "Type IIa", "Cushion", "Not specified", "1526 (historic); 1990 recut",
     "India (Golconda)",
     "Historic royal Indian pink diamond documented back to the Mughal Empire; recut from 32.24 ct to improve color and clarity.",
     "#EC407A", "gg", "pp. 128, 172"),
    ("notable.darya_i_nur", "The Darya-i-Nur", 182.0, "Pale pink (est. 175–195 ct)", "Type IIa (historical)", "Table Cut", "Historic", "17th century",
     "India (Golconda); Iranian Crown Jewels",
     "Largest known pink diamond in the world, cut as a classic flat Mughal table-cut diamond.",
     "#F8BBD0", "gg", "p. 172"),
    ("notable.hortensia", "The Hortensia", 20.53, "Pale orangy pink (historic)", "Historic", "Five-sided Shield", "Historic", "17th century",
     "India (Golconda); Louvre Museum, Paris",
     "Former French Crown Jewel notable for its pale peachy-pink hue and unusual five-sided antique cutting style.",
     "#F5A89A", "gg", "p. 172"),
    ("notable.begum_blue", "The Begum Blue", 13.78, "Fancy Deep blue", "Type IIb", "Heart Modified Brilliant", "IF", "1995 (auction)",
     "Uncertain / South Africa attributed",
     "Rare Internally Flawless Fancy Deep blue heart-shaped Type IIb diamond noted in GIA blue diamond literature.",
     "#1565C0", "gg", "p. 150"),
    ("notable.idols_eye", "The Idol's Eye", 70.21, "Light blue", "Type IIb", "Flat Pear / Cushion", "Historic", "17th century",
     "India (Golconda)",
     "Large historic pale blue diamond cited alongside the Hope and Blue Heart in King et al. (1998).",
     "#90CAF9", "gg", "p. 150"),
    ("notable.wittelsbach", "The Wittelsbach-Graff (recut from 35.56 ct Wittelsbach)", 31.06, "Fancy Deep blue (recut from Fancy Deep grayish blue)", "Type IIb (0.19 ± 0.03 ppm B)", "Antique Cushion (recut 2009)", "IF", "1673 (Vienna); 2010 Smithsonian study",
     "India (Golconda); recut from 35.56 ct in 2009",
     "Gaillou et al. (2010) proved the Wittelsbach-Graff (0.19 ± 0.03 ppm B, τ660 nm ~14 s, tatami strain, >200 μm DiamondView mosaic) and Hope (0.36 ± 0.06 ppm B, τ660 nm ~9 s, banded strain, <100 μm mosaic) were NOT cut from the same rough despite shared Indian origin and orange-red phosphorescence.",
     "#184B8C", "gg_gaillou10", "Summer 2010, pp. 80–88, Table 1"),
    ("notable.winston_red", "The Winston Red (formerly Raj Red)", 2.33, "Fancy red", "Type Ia (550 nm band)", "Old Mine Brilliant (Cushion)", "I2", "2023 GIA / 2025 Smithsonian NMNH",
     "Unknown (donated to Smithsonian National Gem Collection 2025)",
     "Largest unmodified Fancy red diamond on public display and 2nd-largest in the public record (behind 5.11 ct Moussaieff Red); only 24 public-record >1 ct Fancy red diamonds exist worldwide (G&G Spring 2025).",
     "#B71C1C", "gg_winston25", "Spring 2025, pp. 16–20, Table 1"),
    ("notable.blue_moon", "The Blue Moon of Josephine", 12.03, "Fancy Vivid blue", "Type IIb", "Cushion Modified Brilliant", "IF", "2015 (Sotheby's auction)",
     "South Africa (Cullinan Mine)",
     "Set a record >$4M/ct ($48.5M total in 2015) for a natural Type IIb Fancy Vivid blue diamond; highlighted in Eaton-Magaña et al. (2018).",
     "#1E88E5", "gg_blue18", "Summer 2018, p. 112"),
    ("notable.winston_pink_legacy", "The Winston Pink Legacy", 18.96, "Fancy Vivid pink", "Type IIa", "Rectangular Cut", "VS1", "2018 (Christie's auction)",
     "South Africa (attributed)",
     "Rare large Type IIa Fancy Vivid pink diamond achieving >$50M ($2.6M/ct) at Christie's 2018; featured in Eaton-Magaña et al. (2018).",
     "#EC407A", "gg_pink18", "Winter 2018, p. 352"),
    ("notable.black_orlov", "The Black Orlov", 67.50, "Fancy black", "Type Ia (heavily included)", "Cushion", "Opaque (not graded)", "19th c. provenance; 2019 G&G review",
     "India (historic provenance)",
     "One of the world's most famous natural Fancy black diamonds; examined alongside the Spirit of de Grisogono (312.24 ct) and Gruosi (115.34 ct) in Eaton-Magaña et al. (2019).",
     "#263238", "gg_wb19", "Fall 2019, pp. 320–321, Fig. 1"),
]

# Legacy-compatible reference rows (preserves all 19 starter rows + enriches with full domain terms)
DIAMOND_REFERENCES = [
    ("diamonds.attribute.hue", "attribute", "Hue", "Color family — 27 named positions on GIA's continuous hue circle plus special appearance categories (Pink, Brown, Gray, White, Black).", "gg", "pp. 142–146, Fig. 19"),
    ("diamonds.attribute.tone", "attribute", "Tone", "Relative lightness or darkness of the characteristic face-up color.", "gg", "pp. 142–143"),
    ("diamonds.attribute.saturation", "attribute", "Saturation", "Relative strength or purity of color; asymmetrical across hues (blue <1/3 the saturation range of yellow).", "gg", "pp. 142–146, Fig. 22"),
    ("diamonds.attribute.dominant_hue", "attribute", "Dominant hue", "Final hue term in GIA colored diamond nomenclature (e.g., Greenish Yellow = yellow dominant; Yellowish Green = green dominant).", "gg", "pp. 142–144"),
    ("diamonds.attribute.color_distribution", "attribute", "Color distribution", "Reported separately as Even or Uneven; not part of the Fancy-grade term itself.", "gg", "pp. 142–143, 148"),
    ("diamonds.grade.faint", "grade", "Faint", "Reference term; applicability depends on hue (used for blue/pink/green, not yellow D–Z); no automatic grade assignment.", "gg", "pp. 143–145; Table 2 p. 177"),
    ("diamonds.grade.very_light", "grade", "Very Light", "Reference term; applicability depends on hue; no automatic grade assignment.", "gg", "pp. 143–145; Table 2 p. 177"),
    ("diamonds.grade.light", "grade", "Light", "Reference term; applicability depends on hue; no automatic grade assignment.", "gg", "pp. 143–145; Table 2 p. 177"),
    ("diamonds.grade.fancy_light", "grade", "Fancy Light", "Reference term; entry point for Yellow and Brown Fancy grades above Z; no automatic grade assignment.", "gg", "pp. 143–146; Table 2 p. 177"),
    ("diamonds.grade.fancy", "grade", "Fancy", "Reference term; most populated grade across Blue/Pink/Yellow studies and sole grade for Red, White, and Black.", "gg", "pp. 143–148; Table 2 p. 177"),
    ("diamonds.grade.fancy_intense", "grade", "Fancy Intense", "Reference term; light-to-medium tone with strong saturation; no automatic grade assignment.", "gg", "pp. 143–147; Table 2 p. 177"),
    ("diamonds.grade.fancy_vivid", "grade", "Fancy Vivid", "Reference term; light-to-medium tone with highest natural saturation (introduced King et al. 1994).", "gg", "pp. 130, 147; Table 2 p. 177"),
    ("diamonds.grade.fancy_deep", "grade", "Fancy Deep", "Reference term; medium-to-dark tone with moderate-to-high saturation (introduced King et al. 1994).", "gg", "pp. 130, 147; Table 2 p. 177"),
    ("diamonds.grade.fancy_dark", "grade", "Fancy Dark", "Reference term; dark tone with low-to-moderate saturation; no automatic grade assignment.", "gg", "pp. 143–147; Table 2 p. 177"),
    ("diamonds.description.fancy_intense_pink", "description", "Fancy Intense Pink", "Example description illustrating grade + single hue.", "gw", "p. 1"),
    ("diamonds.description.fancy_dark_yellowish_green", "description", "Fancy Dark Yellowish Green", "Green dominant, yellow modifier (dark tone, low-to-moderate saturation).", "gw", "p. 1"),
    ("diamonds.description.slpp", "description", "slpP", "Gemewizard shorthand: slightly purplish Pink (keep strictly separate from GIA rules).", "gw", "p. 1"),
    ("diamonds.description.stpr", "description", "stpR", "Gemewizard shorthand: strongly purplish red (keep strictly separate from GIA rules).", "gw", "p. 1"),
    ("diamonds.description.gy/yg", "description", "GY/YG", "Gemewizard equal-color notation; keep strictly separate from GIA final-hue-dominant rules.", "gw", "p. 1"),
    ("diamonds.protocol.face_up", "protocol", "Face-Up Characteristic Color", "Unlike D–Z grading (table-down through pavilion), fancy colored diamonds are graded face-up in a standardized daylight viewing box.", "gg", "pp. 131, 141–143; Scale.pdf p. 2"),
    ("diamonds.protocol.no_rgb_grading", "protocol", "Visual Masterstone Comparison Only", "King et al. (1994) explicitly note that instrumental/screen color readings cannot replace trained visual grading with masterstones and Munsell comparators.", "gg", "pp. 147–148"),
    ("diamonds.protocol.fluorescence_stats", "protocol", "Diamond Fluorescence Overview", "25–35% of lab-submitted diamonds fluoresce under LWUV (>95% blue); <0.2% show oily/hazy appearance from extremely strong fluorescence.", "scale", "p. 5"),
]

# Exact Pink 2002 Table 2 (backward-compatible staging table)
DIAMOND_STUDY_GRADE_COMPAT = [
    ("Faint", 114, 64, 50, "gg", "p. 177, Table 2, natural-color pink diamond study (2002)"),
    ("Very Light", 78, 49, 29, "gg", "p. 177, Table 2, natural-color pink diamond study (2002)"),
    ("Light", 170, 99, 71, "gg", "p. 177, Table 2, natural-color pink diamond study (2002)"),
    ("Fancy Light", 156, 104, 52, "gg", "p. 177, Table 2, natural-color pink diamond study (2002)"),
    ("Fancy", 488, 402, 86, "gg", "p. 177, Table 2, natural-color pink diamond study (2002)"),
    ("Fancy Intense", 282, 257, 25, "gg", "p. 177, Table 2, natural-color pink diamond study (2002)"),
    ("Fancy Deep", 147, 142, 5, "gg", "p. 177, Table 2, natural-color pink diamond study (2002)"),
    ("Fancy Vivid", 55, 49, 6, "gg", "p. 177, Table 2, natural-color pink diamond study (2002)"),
]


# ---------------------------------------------------------------------------
# PEARL LABORATORY DATA (Prepared concurrently for v0.7.1 — verified sources)
# ---------------------------------------------------------------------------

PEARL_SOURCES = [
    (
        "gia11",
        "GIA Pearls",
        "Gemological Institute of America",
        "Gemological Institute of America",
        2011,
        "GIA Pearls coursebook Assignments 1–8 covering value factors, farming, processing/treatments, Akoya, Freshwater, South Sea, Tahitian, and business standards.",
    ),
    (
        "gia00",
        "GIA Pearl Grading: Pearl Description System Manual",
        "Gemological Institute of America",
        "Gemological Institute of America",
        2000,
        "GIA Pearl Description System Manual detailing grading environment, seven value factors, color terminology grids, and shape/luster/surface/nacre/matching criteria.",
    ),
    (
        "cibjo20",
        "CIBJO Pearl Blue Book",
        "CIBJO Pearl Commission",
        "CIBJO (World Jewellery Confederation)",
        2020,
        "International normative pearl trade terminology and disclosure standards (Natural, Cultured, Composite, Imitation).",
    ),
    (
        "cibjo21",
        "CIBJO Guide for Classifying Natural Pearls and Cultured Pearls",
        "CIBJO Pearl Commission",
        "CIBJO (World Jewellery Confederation)",
        2021,
        "International classification parameters for natural Akoya complex and Pinctada maxima cultured pearls plus general varieties.",
    ),
    (
        "gg_pearl21",
        "Pearl Classification: The GIA 7 Pearl Value Factors",
        "Joyce Wing Yan Ho & Sally Chan Shih",
        "Gems & Gemology (GIA)",
        2021,
        "Gems & Gemology Vol. 57, No. 2, Summer 2021, pp. 135–137. Standardized GIA 7 Pearl Value Factors chart overview.",
    ),
    (
        "gg_pearl25",
        "GIA 7 Pearl Value Factors: An Update on Nacre Classification",
        "Gemological Institute of America (Gem News International)",
        "Gems & Gemology (GIA)",
        2025,
        "Gems & Gemology Summer 2025, pp. 210–211. Introduces 5-tier Nacre classification scale (Excellent to Poor) evaluating surface/sub-surface nacre continuity ('movement').",
    ),
    (
        "ssef_xray17",
        "Simultaneous X-Radiography, Phase-Contrast and Darkfield Imaging to Separate Natural from Cultured Pearls",
        "Michael S. Krzemnicki, Carina S. Hanser, and Vincent Revol",
        "The Journal of Gemmology (Gem-A / SSEF)",
        2017,
        "Journal of Gemmology Vol. 35, No. 7, 2017, pp. 628–638. Grating-interferometer simultaneous absorption, phase-contrast, and darkfield imaging of single pearls and full strands.",
    ),
]

# Exact 19 GIA Pearl Hues (GIA Pearls 2011, Assignment 1, pp. 26–27) + 3 Neutrals + 3 Near-Neutrals
PEARL_HUES = [
    # Warm (10)
    ("pearl.hue.purplish_red", 1, "Purplish Red", "Warm", 0, 0, "#A9325A", "Warm side of GIA 19-hue pearl circle.", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.red", 2, "Red", "Warm", 0, 0, "#C0392B", "Warm pearl hue family (often seen as pink/rose bodycolor at light tone).", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.orangy_red", 3, "Orangy Red", "Warm", 0, 0, "#D35436", "Warm red-orange transition.", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.reddish_orange", 4, "Reddish Orange", "Warm", 0, 0, "#DC7633", "Warm orange-red (notable in freshwater & non-nacreous Melo/Conch).", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.orange", 5, "Orange", "Warm", 0, 0, "#E67E22", "Warm orange pearl hue (freshwater apricot/peach, Melo).", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.yellowish_orange", 6, "Yellowish Orange", "Warm", 0, 0, "#EB984E", "Warm golden-orange transition.", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.orangy_yellow", 7, "Orangy Yellow", "Warm", 0, 0, "#F5B041", "Warm golden South Sea range.", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.yellow", 8, "Yellow", "Warm", 0, 0, "#F4D03F", "Classic yellow / golden South Sea and Akoya range.", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.greenish_yellow", 9, "Greenish Yellow", "Warm", 0, 0, "#D4DC53", "Warm yellow-green transition.", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.yellowish_green", 10, "Yellowish Green", "Warm", 0, 0, "#9CCC65", "Warm boundary into green (Tahitian pistachio/olive tones).", "gia11", "Assignment 1, p. 27"),
    # Cool (9)
    ("pearl.hue.green", 11, "Green", "Cool", 0, 0, "#43A047", "Cool green (Tahitian green / peacock component).", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.bluish_green", 12, "Bluish Green", "Cool", 0, 0, "#26A69A", "Cool Tahitian / abalone green-blue.", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.blue_green", 13, "Blue-Green", "Cool", 0, 0, "#00897B", "Cool blue-green range.", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.green_blue", 14, "Green-Blue", "Cool", 0, 0, "#00838F", "Cool green-blue range.", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.greenish_blue", 15, "Greenish Blue", "Cool", 0, 0, "#0288D1", "Cool greenish blue.", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.blue", 16, "Blue", "Cool", 0, 0, "#1E88E5", "Cool blue (baroque blue Akoya, Tahitian blue-gray).", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.violet", 17, "Violet", "Cool", 0, 0, "#5E35B1", "Cool violet (freshwater lavender / Tahitian aubergine).", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.purple", 18, "Purple", "Cool", 0, 0, "#8E24AA", "Cool purple (freshwater purple/lavender).", "gia11", "Assignment 1, p. 27"),
    ("pearl.hue.reddish_purple", 19, "Reddish Purple", "Cool", 0, 0, "#AB47BC", "Cool purple-red boundary.", "gia11", "Assignment 1, p. 27"),
    # Neutrals (3)
    ("pearl.neutral.white", 20, "White", "Neutral", 1, 0, "#F5F5F5", "Achromatic neutral white bodycolor (Akoya, South Sea, Freshwater).", "gia11", "Assignment 1, p. 26"),
    ("pearl.neutral.gray", 21, "Gray", "Neutral", 1, 0, "#90A4AE", "Achromatic neutral gray bodycolor (Tahitian, Akoya, South Sea).", "gia11", "Assignment 1, p. 26"),
    ("pearl.neutral.black", 22, "Black", "Neutral", 1, 0, "#263238", "Achromatic neutral black bodycolor (Tahitian / dyed).", "gia11", "Assignment 1, p. 26"),
    # Near-Neutrals (3)
    ("pearl.near.silver", 23, "Silver", "Near-Neutral", 0, 1, "#CFD8DC", "Near-neutral cool light gray/white with metallic sheen.", "gia11", "Assignment 1, p. 26"),
    ("pearl.near.cream", 24, "Cream", "Near-Neutral", 0, 1, "#FFF3E0", "Near-neutral very light yellowish white.", "gia11", "Assignment 1, p. 26"),
    ("pearl.near.brown", 25, "Brown", "Near-Neutral", 0, 1, "#8D6E63", "Near-neutral brown/bronze/chocolate bodycolor.", "gia11", "Assignment 1, p. 26"),
]

# All 7 GIA Pearl Value Factors & official classification terms
PEARL_VALUE_FACTORS = [
    # 1. Size
    ("vf.size.mm", 1, "Size", "Measurement", "Millimeter Diameter (to 0.1 mm)", 1,
     "Measured perpendicular to drill hole for round/near-round; length × width (× depth) for symmetrical/baroque shapes; strands expressed in 0.5 mm ranges (e.g., 7.0–7.5 mm).",
     "Use millimeter gauge / Leveridge gauge with gentle contact to avoid scratching nacre.", "gia11", "Assignment 1, pp. 19–20"),
    # 2. Shape (7 official GIA terms across 3 categories: Spherical, Symmetrical, Baroque)
    ("vf.shape.round", 2, "Shape", "Spherical", "Round", 1, "Appears visually spherical to the unaided eye.", "Roll gently and inspect from multiple angles.", "gia11", "Assignment 1, p. 21"),
    ("vf.shape.near_round", 2, "Shape", "Spherical", "Near-round", 2, "Minor departure from spherical (slightly elongated or flattened).", "Observe silhouette symmetry across axes.", "gia11", "Assignment 1, p. 21"),
    ("vf.shape.oval", 2, "Shape", "Symmetrical", "Oval", 3, "Symmetrical elongated outline rounded at both ends.", "Measure length × width.", "gia11", "Assignment 1, p. 21"),
    ("vf.shape.button", 2, "Shape", "Symmetrical", "Button", 4, "Flattened circular outline, dome-like in profile.", "Inspect profile height vs. diameter.", "gia11", "Assignment 1, p. 21"),
    ("vf.shape.drop", 2, "Shape", "Symmetrical", "Drop", 5, "Symmetrical pear or teardrop outline.", "Check rotational symmetry around vertical axis.", "gia11", "Assignment 1, p. 21"),
    ("vf.shape.semi_baroque", 2, "Shape", "Baroque", "Semi-baroque", 6, "Slightly irregular off-round or off-symmetrical form.", "Note mild asymmetry.", "gia11", "Assignment 1, p. 21"),
    ("vf.shape.baroque", 2, "Shape", "Baroque", "Baroque", 7, "Noticeably irregular, asymmetric, non-symmetrical outline.", "Record maximum × minimum dimensions.", "gia11", "Assignment 1, p. 21"),
    # 3. Color (3 components)
    ("vf.color.bodycolor", 3, "Color", "Color Component", "Bodycolor", 1, "Dominant overall color of the pearl (19 hues, 3 neutrals, or 3 near-neutrals).", "Evaluate on neutral matte-white/gray background under daylight-equivalent light.", "gia11", "Assignment 1, pp. 24–28"),
    ("vf.color.overtone", 3, "Color", "Color Component", "Overtone", 2, "One or more translucent colors (e.g., rosé, green, silver) lying over the bodycolor.", "Inspect gently under diffused daylight; optional/may be absent.", "gia11", "Assignment 1, p. 25"),
    ("vf.color.orient", 3, "Color", "Color Component", "Orient", 3, "Iridescent rainbow-like play of shimmering colors on or just below the surface caused by light diffraction/interference in aragonite platelets.", "Rotate pearl under diffused light; distinct from single-hue overtone.", "gia11", "Assignment 1, p. 25"),
    # 4. Luster (5 official grades)
    ("vf.luster.excellent", 4, "Luster", "Luster Grade", "Excellent", 1, "Reflections appear bright, sharp, and distinct.", "Examine clarity of overhead light-source reflection on the pearl surface.", "gia11", "Assignment 1, p. 32"),
    ("vf.luster.very_good", 4, "Luster", "Luster Grade", "Very Good", 2, "Reflections appear bright and nearly sharp.", "Compare against GIA Pearl Master Set if available.", "gia11", "Assignment 1, p. 32"),
    ("vf.luster.good", 4, "Luster", "Luster Grade", "Good", 3, "Reflections appear bright but not sharp, slightly hazy around edges.", "Observe reflection edge sharpness.", "gia11", "Assignment 1, p. 32"),
    ("vf.luster.fair", 4, "Luster", "Luster Grade", "Fair", 4, "Reflections appear weak and blurred.", "Note soft diffused reflection.", "gia11", "Assignment 1, p. 32"),
    ("vf.luster.poor", 4, "Luster", "Luster Grade", "Poor", 5, "Reflections appear dim and diffused (chalky/dull).", "Often linked to thin or damaged nacre.", "gia11", "Assignment 1, p. 32"),
    # 5. Surface (4 official grades)
    ("vf.surface.clean", 5, "Surface", "Surface Grade", "Clean", 1, "Blemish-free or contains minute surface characteristics very difficult to see by a trained observer.", "Examine unaided at standard viewing distance, then confirm with 10× loupe.", "gia11", "Assignment 1, p. 34"),
    ("vf.surface.lightly_spotted", 5, "Surface", "Surface Grade", "Lightly Spotted", 2, "Minor surface irregularities visible when examined closely.", "Note type (abrasion, bumps, circles, pits, spots) and location relative to drill hole.", "gia11", "Assignment 1, p. 34"),
    ("vf.surface.moderately_spotted", 5, "Surface", "Surface Grade", "Moderately Spotted", 3, "Noticeable surface characteristics affecting appearance.", "Assess size, number, contrast, and visibility.", "gia11", "Assignment 1, p. 34"),
    ("vf.surface.heavily_spotted", 5, "Surface", "Surface Grade", "Heavily Spotted", 4, "Obvious surface irregularities that may affect durability (cracks, chips, peeling nacre).", "Check durability impact.", "gia11", "Assignment 1, p. 34"),
    # 6. Nacre Quality (4 official grades — applicable to bead-nucleated cultured pearls)
    ("vf.nacre.acceptable", 6, "Nacre Quality", "Nacre Grade", "Acceptable", 1, "Nacre is thick enough for good luster and durability; nucleus not visible.", "Inspect drill hole under 10× magnification and look for 'blinking' while rotating.", "gia11", "Assignment 1, p. 35"),
    ("vf.nacre.nucleus_visible", 6, "Nacre Quality", "Nacre Grade", "Nucleus Visible", 2, "Thin nacre allows the bead nucleus (banding/blinking) to show through.", "Rotate pearl under light to detect rhythmic 'blinking' reflection from shell bead.", "gia11", "Assignment 1, p. 35"),
    ("vf.nacre.chalky", 6, "Nacre Quality", "Nacre Grade", "Chalky Appearance", 3, "Dull, chalky surface caused by thin or poorly crystallized nacre.", "Inspect alongside luster.", "gia11", "Assignment 1, p. 35"),
    ("vf.nacre.peeling", 6, "Nacre Quality", "Nacre Grade (Classic 2011)", "Peeling / Cracked", 4, "Exposed bead nucleus or peeling/flaking nacre layers compromising durability.", "Check around drill holes and edges.", "gia11", "Assignment 1, p. 35"),
    # 2025 GIA Nacre Scale Update (preserved alongside classic 2011 terms without overwriting)
    ("vf.nacre25.excellent", 6, "Nacre Quality", "Nacre Scale (2025 GIA Update)", "Excellent (2025 Nacre)", 5, "Smooth continuous nacre free of visible surface or sub-surface structural/textural movement features.", "Visual observation without magnification under suitable lighting (G&G Summer 2025, pp. 210–211).", "gg_pearl25", "Summer 2025, pp. 210–211"),
    ("vf.nacre25.very_good", 6, "Nacre Quality", "Nacre Scale (2025 GIA Update)", "Very Good (2025 Nacre)", 6, "Very minor nacre movement features (e.g., subtle hammering, planar edges, orange peel, or striae) with strong continuity.", "Visual observation without magnification under diffused daylight.", "gg_pearl25", "Summer 2025, pp. 210–211"),
    ("vf.nacre25.good", 6, "Nacre Quality", "Nacre Scale (2025 GIA Update)", "Good (2025 Nacre)", 7, "Noticeable nacre continuity variations (hammering, seams, orange peel, bubbles) that soften reflections modestly.", "Observe reflection continuity across entire surface.", "gg_pearl25", "Summer 2025, pp. 210–211"),
    ("vf.nacre25.fair", 6, "Nacre Quality", "Nacre Scale (2025 GIA Update)", "Fair (2025 Nacre)", 8, "Pronounced surface or sub-surface nacre movement affecting luster/appearance.", "Document specific movement features (hammering, seams, striae).", "gg_pearl25", "Summer 2025, pp. 210–211"),
    ("vf.nacre25.poor", 6, "Nacre Quality", "Nacre Scale (2025 GIA Update)", "Poor (2025 Nacre)", 9, "Severe structural disruption (sub-surface cracks, very thin/chalky or peeling nacre) threatening durability.", "Assess durability risk carefully.", "gg_pearl25", "Summer 2025, pp. 210–211"),
    # 7. Matching (5 official grades — for strands, pairs, and suites)
    ("vf.matching.excellent", 7, "Matching", "Matching Grade", "Excellent", 1, "Pearls appear uniform in all value factors (or smoothly graduated by design).", "Lay strand straight on white grading tray; compare adjacent and opposite pearls.", "gia11", "Assignment 1, p. 37"),
    ("vf.matching.very_good", 7, "Matching", "Matching Grade", "Very Good", 2, "Very minor variations in one or more value factors.", "Compare across full strand.", "gia11", "Assignment 1, p. 37"),
    ("vf.matching.good", 7, "Matching", "Matching Grade", "Good", 3, "Minor variations noticeable on close inspection.", "Compare symmetry on left/right sides of strand.", "gia11", "Assignment 1, p. 37"),
    ("vf.matching.fair", 7, "Matching", "Matching Grade", "Fair", 4, "Noticeable variations in size, shape, color, luster, or surface.", "Document most mismatched factor.", "gia11", "Assignment 1, p. 37"),
    ("vf.matching.poor", 7, "Matching", "Matching Grade", "Poor", 5, "Obvious variations detracting from overall harmony.", "Record individual anomalies.", "gia11", "Assignment 1, p. 37"),
]

PEARL_MOLLUSK_SPECIES = [
    ("mollusk.akoya", "Akoya Cultured Pearl", "Pinctada fucata (martensii)", "Akoya pearl oyster", "Saltwater",
     "Bead-nucleated (mother-of-pearl bead + mantle tissue)", "2.0–10.0 mm (commonly 6.0–8.5 mm)",
     "White, cream, silver, light yellow; rosé, silver, green overtones; occasional natural blue/gray",
     "Japan, China, Vietnam, Australia", 1,
     "Celebrated for mirror-like luster and classic roundness; typically 1–2 pearls per mollusk.", "gia11", "Assignment 4, pp. 130–160"),
    ("mollusk.south_sea", "South Sea Cultured Pearl", "Pinctada maxima", "Silver-lipped & Gold-lipped pearl oyster", "Saltwater",
     "Bead-nucleated (thick nacre growth over 18–24+ months)", "9.0–20.0+ mm (commonly 10.0–15.0 mm)",
     "White, silver, cream, yellow, golden",
     "Australia (white/silver), Indonesia, Philippines, Myanmar (golden/yellow)", 1,
     "Largest pearl-producing oyster; prized for thick satiny nacre and large sizes.", "gia11", "Assignment 6, pp. 198–238"),
    ("mollusk.tahitian", "Tahitian Cultured Pearl", "Pinctada margaritifera (cumingii)", "Black-lipped pearl oyster", "Saltwater",
     "Bead-nucleated", "8.0–16.0+ mm (commonly 9.0–13.0 mm)",
     "Black, gray, dark green, blue, purple, brown; famous 'peacock' (green-pink/purple) overtones",
     "French Polynesia (CIBJO definition), Cook Islands, Fiji", 1,
     "Natural dark bodycolors and rich iridescent overtones without dyeing.", "gia11", "Assignment 7, pp. 240–272"),
    ("mollusk.freshwater_china", "Chinese Freshwater Cultured Pearl", "Hyriopsis cumingii (and hybrids)", "Triangle mussel", "Freshwater",
     "Primarily mantle-tissue nucleated (non-beaded); also modern bead-nucleated ('Edison'/coin/fireball)", "3.0–14.0+ mm",
     "White, cream, pink, orange/peach, lavender/purple (natural); dyed black/metallic",
     "China (Zhejiang, Jiangsu, Hunan, Hubei)", 1,
     "Produces multiple pearls per mussel (up to 20–40+); solid nacre in non-beaded pearls.", "gia11", "Assignment 5, pp. 162–196"),
    ("mollusk.biwa", "Biwa Freshwater Cultured Pearl", "Hyriopsis schlegelii", "Biwa pearly mussel", "Freshwater",
     "Mantle-tissue nucleated", "4.0–10.0 mm", "White, cream, pink, orange, violet",
     "Lake Biwa, Japan (historic) & Kasumi hybrids", 1,
     "Pioneering freshwater cultured pearl species; Lake Biwa production declined due to pollution.", "gia11", "Assignment 5, pp. 164–167"),
    ("mollusk.sea_of_cortez", "Sea of Cortez Cultured Pearl", "Pteria sterna", "Rainbow-lipped pearl oyster", "Saltwater",
     "Bead-nucleated (and mabe)", "8.0–11.0 mm", "Gray, black, green, blue, purple, bronze with strong rainbow overtones",
     "Guaymas, Sea of Cortez, Mexico", 1,
     "Rare boutique saltwater pearl displaying strong red LWUV fluorescence.", "gia11", "Assignment 1 & 7"),
    ("mollusk.mabe", "Mabe / Assembled Blister Pearl", "Pteria penguin (and P. maxima / P. margaritifera)", "Penguin wing oyster", "Saltwater",
     "Hemispherical nucleus cemented to inside of shell, then cut, backed with resin/MOP", "10.0–20.0+ mm",
     "White, silver, pink, golden, gray, rainbow", "Japan, Indonesia, Australia, Mexico, French Polynesia", 1,
     "Assembled blister pearls have flat mother-of-pearl backing and resin filler.", "gia11", "Assignment 1 & 2"),
    ("mollusk.natural_gulf", "Natural Saltwater Pearl (Oriental / Basra)", "Pinctada radiata / Pinctada imbricata", "Persian Gulf / Ceylon pearl oyster", "Saltwater (Natural)",
     "Natural (no human intervention; concentric nacre throughout)", "2.0–10.0+ mm",
     "White, cream, light yellow with rosé/green overtones", "Persian Gulf, Red Sea, Sri Lanka (Gulf of Mannar), Venezuela", 1,
     "Requires X-radiography (microradiography) to distinguish reliably from cultured pearls.", "gia11", "Assignment 1, pp. 11–12"),
    ("mollusk.abalone", "Abalone Pearl (Natural & Cultured)", "Haliotis spp.", "Abalone (univalve gastropod)", "Saltwater",
     "Natural horn/tooth-shaped or cultured blister (mabe)", "8.0–25.0+ mm",
     "Intense iridescent blue, green, purple, pink, peacock", "New Zealand (Paua), California, Mexico, Japan, Korea", 1,
     "Univalve mollusk famous for dramatic metallic-iridescent nacre.", "gia11", "Assignment 1, p. 18"),
    ("mollusk.conch", "Conch Pearl", "Strombus gigas (Aliger gigas)", "Queen conch (univalve gastropod)", "Saltwater (Natural)",
     "Natural non-nacreous calcareous concretion (~1 in 10,000 shells)", "3.0–12.0+ mm (commonly oval/baroque)",
     "Pink, salmon, orange, yellow, brown, white with distinctive porcelain 'flame structure'",
     "Caribbean Sea and adjacent Atlantic", 0,
     "Non-nacreous; valued for vivid pink color and silky chatoyant flame structure (crossed-lamellar aragonite).", "gia11", "Assignment 1, pp. 14–15"),
    ("mollusk.melo", "Melo Pearl", "Melo melo", "Indian volute / bailer shell (univalve)", "Saltwater (Natural)",
     "Natural non-nacreous calcareous concretion", "6.0–30.0+ mm (often spherical/oval)",
     "Vivid orange, yellow-orange, brownish orange, tan with porcelain flame structure",
     "South China Sea, Myanmar, Thailand, Vietnam, Cambodia", 0,
     "Non-nacreous porcelain pearl prized for rich orange color and distinct flame pattern.", "gia11", "Assignment 1, p. 15"),
    ("mollusk.pipi", "Pipi Pearl", "Pinctada maculata", "Maculated pearl oyster", "Saltwater (Natural)",
     "Natural nacreous (small golden/orange-yellow pearls)", "2.0–8.0 mm",
     "Rich golden yellow, orange, cream, white with strong luster",
     "French Polynesia (Tuamotu / Gambier Islands), Cook Islands, Indo-Pacific", 1,
     "Small wild saltwater pearl oyster prized by collectors for intense natural golden-yellow hues.", "gia11", "Assignment 1; G&G Winter 2018 p. 71"),
    ("mollusk.quahog", "Quahog Pearl", "Mercenaria mercenaria", "Northern quahog / cherrystone clam", "Saltwater (Natural)",
     "Natural non-nacreous porcelain concretion", "3.0–15.0 mm (commonly 3.0–8.0 mm)",
     "White, lavender, violet, deep purple, reddish brown, blackish",
     "Atlantic coast of North America (New England to Long Island / Chesapeake)", 0,
     "Non-nacreous clam pearl with porcelain luster; deep purple specimens are rare collector gems.", "gia11", "Assignment 1, p. 13"),
    ("mollusk.pen", "Pen Shell Pearl", "Pinna nobilis / Atrina maura", "Mediterranean / Pacific pen shell (Pinnidae)", "Saltwater (Natural)",
     "Natural calcareous concretion (prismatic calcite/aragonite)", "3.0–10.0 mm",
     "Reddish, orangy, amber-brown, black, tinted pink, white",
     "Mediterranean Sea (P. nobilis), Pacific coast of Mexico (A. maura / A. tuberculosa)", 0,
     "Often brittle/cracked upon drying due to high organic content; handle with care.", "gia11", "Assignment 1, p. 14"),
    ("mollusk.tridacna", "Giant Clam Pearl (Tridacna)", "Tridacna gigas (Tridacninae)", "Giant clam", "Saltwater (Natural)",
     "Natural non-nacreous calcareous concretion (porcelain / flame structure)", "5.0–50.0+ mm",
     "White, cream, porcelain ivory (sometimes exhibiting silky flame structure)",
     "Indo-Pacific coral reefs (Philippines, Indonesia, South Pacific)", 0,
     "Non-nacreous giant clam pearls; subject to CITES trade restrictions for protected Tridacninae species.", "cibjo20", "CIBJO Pearl Blue Book 2020; G&G Summer 2019 p. 59"),
]

# Verified GIA 7 Official Shapes + 6 Documented Commercial/Descriptive Modifiers
PEARL_SHAPES = [
    ("shape.round", 1, "Round", "Spherical", 1, "Single diameter (d) measured perpendicular to drill hole", "Sphere: V = π·d³/6",
     "Visually spherical from all viewing angles; rarest and most prized shape in both natural and cultured pearls.", "gia11", "Assignment 1, pp. 20–21"),
    ("shape.near_round", 2, "Near-round", "Spherical", 1, "Minimum × maximum diameter (d₁ × d₂) perpendicular to drill hole", "Sphere/Ellipsoid approximation",
     "Appears nearly spherical to the unaided eye with minor elongation or flattening.", "gia11", "Assignment 1, p. 21"),
    ("shape.oval", 3, "Oval", "Symmetrical", 1, "Length × width (× depth if flattened)", "Triaxial ellipsoid: V = π·L·W·D/6",
     "Symmetrical elongated form rounded evenly at both ends (includes egg-like symmetrical ovals).", "gia11", "Assignment 1, p. 21"),
    ("shape.button", 4, "Button", "Symmetrical", 1, "Diameter (d) × height/thickness (h)", "Oblate spheroid: V = π·d²·h/6",
     "Circular in top-down outline but noticeably flattened along the vertical axis; popular for stud earrings and rings.", "gia11", "Assignment 1, p. 21"),
    ("shape.drop", 5, "Drop", "Symmetrical", 1, "Length (L) × maximum width/diameter (W)", "Tapered rotational solid: V ≈ k·π·W²·L/6",
     "Symmetrical teardrop or pear-shaped outline tapering toward one end; ideal for pendants and drop earrings.", "gia11", "Assignment 1, p. 21"),
    ("shape.semi_baroque", 6, "Semi-baroque", "Baroque", 1, "Maximum × minimum dimensions (L × W × D)", "Triaxial ellipsoid approximation (approximate only)",
     "Slightly irregular off-round, off-oval, off-button, or off-drop outline.", "gia11", "Assignment 1, p. 21"),
    ("shape.baroque", 7, "Baroque", "Baroque", 1, "Length × width × depth (maximum × minimum axes)", "Approximate ellipsoid only; direct scale measurement preferred",
     "Noticeably irregular, asymmetric, freeform shape; prized in designer jewelry for unique organic character.", "gia11", "Assignment 1, p. 21"),
    # Documented descriptive modifiers / commercial forms
    ("shape.circled", 8, "Circled / Ringed (Modifier)", "Shape Modifier", 0, "Combine with base shape (e.g., Circled Near-round, Circled Drop)", "Use base shape geometry",
     "Displays one or more concentric grooves or ridges around its circumference; GIA combines 'circled' with the primary shape term.", "gia11", "Assignment 1, pp. 25, 43"),
    ("shape.keshi", 9, "Keshi (Non-Beaded Byproduct)", "Descriptive / Growth Form", 0, "Maximum × minimum dimensions (mm)", "Highly irregular — weigh directly on scale",
     "Japanese for 'poppy seed'; accidental non-beaded pearls formed from loose mantle tissue during saltwater or freshwater culturing. Solid nacre, typically baroque.", "gia11", "Assignment 2, p. 71; GIA Manual p. 5"),
    ("shape.coin", 10, "Coin Pearl (Bead-Nucleated Disc)", "Commercial Cultured Form", 0, "Diameter × thickness (mm)", "Flattened disc/oblate volume",
     "Flat, circular freshwater cultured pearl grown around a flat disc-shaped shell or wax bead nucleus.", "gia11", "Assignment 5"),
    ("shape.blister", 11, "Blister Pearl", "Attached Shell Form", 0, "Length × width × dome height (mm)", "Domed hemisphere/segment",
     "Pearl grown attached to the interior wall of the mollusk shell; one side is flat and lacks nacre after cutting.", "gia00", "GIA Pearl Grading Manual p. 5"),
    ("shape.mabe", 12, "Mabe (Assembled Blister Pearl)", "Composite / Assembled Form", 0, "Diameter/length × width × dome height (mm)", "Composite (hollow shell + resin + MOP backing — do not use solid-pearl SG!)",
     "Assembled cultured blister pearl cut from shell, nucleus removed, filled with resin/bead, and backed with mother-of-pearl. Must be disclosed as assembled/composite.", "gia00", "GIA Manual p. 5; CIBJO 2020 p. 8"),
    ("shape.stick", 13, "Stick / Biwa Baroque", "Commercial Baroque Form", 0, "Length × width × thickness (mm)", "Irregular — weigh directly on scale",
     "Elongated, slender, irregular freshwater baroque cultured pearl historically associated with Lake Biwa and modern tissue-nucleated harvests.", "gia11", "Assignment 5"),
]

PEARL_OVERTONES = [
    ("overtone.none", "None (Bodycolor Only)", "Neutral", "#FFFFFF", "Pure bodycolor with no discernible translucent secondary overtone.", "gia11", "Assignment 1, p. 25"),
    ("overtone.rose", "Rosé (Pink)", "Warm", "#F8BBD0", "Classic translucent pink overtone prized on white Akoya and South Sea pearls.", "gia11", "Assignment 1, p. 25"),
    ("overtone.silver", "Silver", "Cool / Near-Neutral", "#CFD8DC", "Cool bright metallic-white sheen common on white South Sea and Akoya pearls.", "gia11", "Assignment 1, p. 25"),
    ("overtone.green", "Green", "Cool", "#81C784", "Translucent green overtone characteristic of fine Tahitian and some Akoya pearls.", "gia11", "Assignment 1, p. 25"),
    ("overtone.blue", "Blue", "Cool", "#64B5F6", "Cool blue overtone seen on silver-gray Tahitian and baroque Akoya pearls.", "gia11", "Assignment 1, p. 25"),
    ("overtone.violet", "Violet / Aubergine", "Cool", "#9575CD", "Deep purplish-violet overtone valued on dark Tahitian pearls.", "gia11", "Assignment 1, p. 25"),
    ("overtone.peacock", "Peacock (Green with Pink/Purple)", "Multi-Overtone", "#26A69A", "Trade term for coveted dark Tahitian pearls combining strong green overtone with pink/purple iridescent accents.", "gia11", "Assignment 7"),
    ("overtone.golden", "Cream / Golden", "Warm", "#FFE082", "Warm yellowish-gold overtone seen on cream Akoya and golden South Sea pearls.", "gia11", "Assignment 1 & 6"),
    ("overtone.orient", "Orient (Iridescent Rainbow)", "Phenomenon", "#80DEEA", "Shimmering multi-color rainbow iridescence caused by light diffraction and interference through translucent aragonite platelets.", "gia11", "Assignment 1, pp. 10, 25"),
]

PEARL_TERMINOLOGY = [
    ("pterm.nacre", "Nacre", "Composition & Structure",
     "Microscopic overlapping hexagonal platelets of crystalline aragonite (CaCO₃) bound by organic conchiolin secreted by the mollusk's mantle tissue. When lining the shell interior it is called mother-of-pearl; on a pearl it is nacre.",
     "gia11", "Assignment 1, p. 10; Manual p. 2"),
    ("pterm.aragonite", "Aragonite & Calcite", "Composition & Structure",
     "Orthorhombic calcium carbonate (aragonite) forms lustrous overlapping nacreous platelets; coarser trigonal calcite crystals are often associated with lower luster or non-nacreous prismatic structures.",
     "gia00", "GIA Pearl Grading Manual p. 3"),
    ("pterm.conchiolin", "Conchiolin", "Composition & Structure",
     "Complex organic scleroprotein ('glue') binding calcium carbonate crystals in nacre and hosting natural pigments responsible for pearl bodycolor.",
     "gia11", "Assignment 1, pp. 28, 43; CIBJO 2021 p. 3"),
    ("pterm.orient", "Orient", "Optical Phenomenon",
     "Iridescent rainbow-like play of multiple shimmering colors on or just beneath the pearl surface caused by diffraction and thin-film interference in translucent aragonite layers.",
     "gia11", "Assignment 1, pp. 10, 25"),
    ("pterm.flame", "Flame Structure", "Optical Phenomenon",
     "Silky, chatoyant, undulating flame-like optical pattern seen in fine non-nacreous porcelain pearls (Conch, Melo, Tridacna) caused by intersecting crossed-lamellar aragonite bundles.",
     "gia11", "Assignment 1, pp. 14–15, 43"),
    ("pterm.blinking", "Blinking (Thin Nacre Cue)", "Examination Cue",
     "Rhythmic flashing light-and-dark effect seen when rotating a bead-nucleated cultured pearl under light, caused by banded mother-of-pearl bead reflections showing through thin nacre.",
     "gia11", "Assignment 1, p. 35"),
    ("pterm.candling", "Candling", "Examination Method",
     "Directing a concentrated fiber-optic or penlight beam through a pearl in a darkened environment to observe internal banding or a bead-to-nacre boundary (helpful screening cue, not definitive proof of natural origin).",
     "gia11", "Assignment 1, p. 43"),
    ("pterm.hama_age", "Hama-age Auction", "Trade & Market",
     "Traditional Japanese pearl-farmers' cooperative auctions where Akoya cultured pearls are sold in plastic tubs weighing ~500 momme (~4 lb / 1.875 kg; ~5,000 6-mm or ~3,500 7-mm pearls).",
     "gia11", "Assignment 4, p. 155"),
    ("pterm.momme_kan", "Momme & Kan", "Weight Units",
     "Traditional Japanese cultured pearl trade weight units: 1 momme = 3.75 g = 18.75 ct (0.132 oz); 1 kan = 1,000 momme = 3.75 kg (8.26 lb).",
     "gia11", "Assignment 4, p. 155; CIBJO 2020 p. 12"),
    ("pterm.grain_methgal", "Pearl Grain & Methgal", "Weight Units",
     "Traditional natural pearl weight units: 1 pearl grain = 0.25 ct = 0.05 g (4 grains = 1 carat); 1 Arabian Gulf methgal = 4.5 g (22.5 ct / 90 grains).",
     "cibjo20", "CIBJO Pearl Blue Book 2020, Clause 4.1.5, p. 12"),
    ("pterm.cibjo_disclosure", "CIBJO Disclosure & (SC) Special Care", "Trade Standards",
     "CIBJO mandates equal-prominence written and verbal disclosure of cultured status, freshwater origin, and all non-routine treatments (dyeing, irradiation, maeshori, coating, waxing, filling, heating). Special Care (SC) applies to hollow Abalone pearls and light/X-ray-sensitive Conch pearls.",
     "cibjo20", "CIBJO Pearl Blue Book 2020, Clauses 4.1–4.5, pp. 11–18"),
    ("pterm.nacre_2025", "GIA 2025 Nacre Classification Update", "Modern Grading Standard",
     "In Summer 2025, GIA expanded Nacre from Acceptable/Unacceptable into a 5-tier scale (Excellent, Very Good, Good, Fair, Poor) assessing visual nacre continuity ('movement': hammering, bubbles, orange peel, seams, planar edges, striae, sub-surface cracks).",
     "gg_pearl25", "G&G Summer 2025, pp. 210–211"),
    ("pterm.edison", "Edison / Bead-Nucleated Freshwater Pearl", "Modern Cultivation",
     "Large (11–16+ mm) round, colorful bead-nucleated freshwater cultured pearls grown in Hyriopsis cumingii hybrid mussels in China; requires laboratory screening for optical brightening or color treatment.",
     "gia11", "Assignment 5; G&G Summer 2021 p. 27"),
    ("pterm.rounding", "CIBJO Strand Measurement Rounding Rule", "Measurement Standard",
     "Uniform strand sizes state maximum diameter of the largest and minimum diameter of the smallest pearl perpendicular to the drill hole; any rounding must be downwards, never upwards.",
     "cibjo20", "CIBJO Pearl Blue Book 2020, p. 13"),
]

PEARL_STUDIES = [
    ("pstudy.size_ranges", "Cultured & Natural Pearl Typical Diameter Ranges by Mollusk Type",
     "Gemological Institute of America (GIA Pearls)", 2011, 8,
     "Comparative diameter benchmarks across major commercial saltwater, freshwater, and non-nacreous pearl types (millimeters).",
     "gia11", "Assignments 1, 4–7"),
    ("pstudy.hama_age_lot", "Akoya 500-Momme Hama-age Tub Reference Counts",
     "Gemological Institute of America (GIA Pearls)", 2011, 500,
     "Verified Japanese Akoya auction lot conversion: 1 tub = 500 momme (1,875 g = 9,375 ct) holds ~5,000 6-mm pearls or ~3,500 7-mm pearls.",
     "gia11", "Assignment 4, p. 155"),
]

PEARL_STUDY_SERIES = [
    ("pstudy.size_ranges", "Typical Upper Diameter Benchmark (mm)", "mm", "Akoya (P. fucata)", 1, 10, 10.0, "Commonly 6.0–8.5 mm (range 2–10 mm)"),
    ("pstudy.size_ranges", "Typical Upper Diameter Benchmark (mm)", "mm", "Natural Gulf / Basra (P. radiata)", 2, 10, 10.0, "Typically 2–10 mm"),
    ("pstudy.size_ranges", "Typical Upper Diameter Benchmark (mm)", "mm", "Sea of Cortez (P. sterna)", 3, 11, 11.0, "Typically 8–11 mm"),
    ("pstudy.size_ranges", "Typical Upper Diameter Benchmark (mm)", "mm", "Conch (S. gigas)", 4, 12, 12.0, "Typically 3–12+ mm (non-nacreous)"),
    ("pstudy.size_ranges", "Typical Upper Diameter Benchmark (mm)", "mm", "Chinese Freshwater (H. cumingii)", 5, 14, 14.0, "3–14+ mm (bead-nucleated up to 16 mm)"),
    ("pstudy.size_ranges", "Typical Upper Diameter Benchmark (mm)", "mm", "Tahitian (P. margaritifera)", 6, 16, 16.0, "Commonly 9–13 mm (range 8–16+ mm)"),
    ("pstudy.size_ranges", "Typical Upper Diameter Benchmark (mm)", "mm", "South Sea (P. maxima)", 7, 20, 20.0, "Commonly 10–15 mm (range 9–20+ mm)"),
    ("pstudy.size_ranges", "Typical Upper Diameter Benchmark (mm)", "mm", "Melo (Melo melo)", 8, 30, 30.0, "6–30+ mm (non-nacreous)"),
    ("pstudy.hama_age_lot", "Approximate Pearls per 500-Momme Tub (1,875 g)", "pearls", "6.0 mm Akoya (~0.375 g/pearl)", 1, 5000, 100.0, "GIA Pearls 2011, p. 155"),
    ("pstudy.hama_age_lot", "Approximate Pearls per 500-Momme Tub (1,875 g)", "pearls", "7.0 mm Akoya (~0.536 g/pearl)", 2, 3500, 70.0, "GIA Pearls 2011, p. 155"),
]

PEARL_TREATMENTS_TESTING = [
    ("ptreat.bleaching", "Bleaching", "Routine Processing / Treatment", "Akoya & Chinese Freshwater cultured pearls",
     "Uniform bright white bodycolor; difficult to detect visually alone.",
     "Routine industry processing (hydrogen peroxide / light) to even out dark organic conchiolin.",
     "Standard routine processing in white Akoya/freshwater; disclose when required by trade standards.", "gia11", "Assignment 3, pp. 100–101"),
    ("ptreat.maeshori", "Maeshori (Pre-Treatment / Luster Enhancement)", "Processing / Treatment", "Akoya & Freshwater cultured pearls",
     "Enhanced brightness and tighter surface appearance; subtle smoothing of nacre platelets.",
     "Thermal/chemical/solvent pre-treatment applied before bleaching to improve luster.",
     "Disclosed as luster enhancement / pre-treatment per CIBJO/GIA guidance.", "gia11", "Assignment 3, pp. 102–103"),
    ("ptreat.dyeing", "Dyeing & Silver Nitrate Staining", "Color Treatment", "Akoya, Freshwater, South Sea (black, chocolate, pink/rosé, golden)",
     "Dye concentration inside drill holes, around blemishes, or along the conchiolin boundary between bead and nacre (10× loupe).",
     "UV-Vis / Raman spectroscopy (absence of natural Tahitian porphyrin/carotenoid signatures); EDXRF detects silver (Ag) in silver-nitrate blackened pearls.",
     "Must be disclosed as dyed / color-treated.", "gia11", "Assignment 3, pp. 104–106"),
    ("ptreat.irradiation", "Gamma Irradiation", "Color Treatment", "Freshwater (dark gray/black/bronze with iridescent sheen) & Akoya (blue-gray)",
     "Dark metallic gray/black freshwater pearls or bluish Akoya; in Akoya, gamma rays darken the freshwater shell bead nucleus visible through translucent nacre.",
     "Drill-hole inspection shows darkened bead nucleus (Akoya); ESR / spectroscopy in lab.",
     "Must be disclosed as irradiated.", "gia11", "Assignment 3, p. 107"),
    ("ptreat.coating", "Coating, Waxing & Polishing", "Surface Treatment", "Cultured & imitation pearls",
     "Unusually glassy/plastic sheen, peeling/bubbles around drill holes, lack of fine nacreous platelet texture at 30×–60×.",
     "FTIR detects polymer/lacquer coatings; hot-point caution (never test destructively on customer pearls).",
     "Non-routine polymer coatings must be disclosed; gentle tumbling/buffing with bamboo/walnut chips is routine.", "gia11", "Assignment 3, pp. 108–109"),
    ("ptreat.imitations", "Imitation Pearls (Glass, Plastic, Shell Pearl)", "Imitation Identification", "All market segments (Majorica, coated glass, MOP 'shell pearls')",
     "Smooth grainy/pebbly sprayed surface at 10×–40× (lacks overlapping aragonite platelets), chipped coating around drill hole revealing glass/plastic/MOP core, uniform identical shapes/sizes.",
     "Refractive index / SG (plastic light ~1.05–1.3; glass/shell bead heavier), X-radiography shows uniform core with thin paint layer.",
     "Must NEVER be called 'pearl' or 'cultured pearl'—disclose clearly as Imitation / Simulated Pearl.", "gia11", "Assignment 3, pp. 110–115"),
    ("ptreat.testing_xray", "Natural vs. Cultured Separation (X-Radiography)", "Laboratory Testing", "All nacreous pearls",
     "Magnification of drill hole may reveal bead-to-nacre demarcation line in bead-nucleated saltwater pearls, but cannot separate natural pearls from non-beaded freshwater pearls.",
     "Real-time microradiography / X-ray computed microtomography (CT) reveals concentric growth rings (natural) vs. round shell bead (saltwater cultured) vs. irregular linear void (non-beaded freshwater).",
     "Definitive natural vs. cultured identification requires gemological laboratory X-ray examination.", "gia11", "Assignment 3, pp. 116–125"),
    ("ptreat.testing_phase_contrast", "Grating-Interferometer Phase-Contrast & Darkfield X-Ray Imaging", "Advanced Laboratory Testing", "Single pearls & full strands",
     "Complements standard microradiography without requiring unstringing of necklaces.",
     "Simultaneously generates conventional X-radiograph, differential phase-contrast image, and small-angle scattering (darkfield) image highly sensitive to tiny fissures, organic conchiolin layers, and cavities.",
     "Advanced complementary method to micro-focus radiography and micro-CT (Krzemnicki et al., SSEF, 2017).", "ssef_xray17", "JoG Vol. 35(7), pp. 628–638"),
    ("ptreat.cibjo_classification", "CIBJO International Pearl Classification & Disclosure", "Normative Trade Standard", "Natural, Cultured, Composite & Imitation",
     "Separates Natural Pearls (no human intervention), Cultured Pearls (human intervention), Artificially Produced Composite Cultured Products (e.g., assembled mabe), and Imitations.",
     "Normative definitions harmonizing international trade disclosure alongside GIA 7 Value Factors.",
     "Mandates clear distinction between natural, cultured, composite, and imitation pearls.", "cibjo20", "CIBJO Pearl Blue Book 2020, Section 3, p. 10"),
]

PEARL_STRAND_STANDARDS = [
    ("strand.collar", "Collar", "12–13 in.", "30–33 cm", "Fits tightly around the mid-neck (often multi-strand)", "Common formal/Victorian style.", "gia11", "Assignment 8, p. 294"),
    ("strand.choker", "Choker", "14–16 in.", "36–41 cm", "Rests at the base of the neck", "Classic versatile retail length.", "gia11", "Assignment 8, p. 294"),
    ("strand.princess", "Princess", "17–19 in.", "43–48 cm", "Rests just below the collarbone", "Most popular single-strand necklace length (classic 18 in.).", "gia11", "Assignment 8, p. 294"),
    ("strand.matinee", "Matinee", "20–24 in.", "51–61 cm", "Falls to the top of the bust", "Business and semi-formal wear.", "gia11", "Assignment 8, p. 294"),
    ("strand.opera", "Opera", "30–36 in.", "76–91 cm", "Falls below the bust; can be doubled as a choker", "Formal evening length.", "gia11", "Assignment 8, p. 294"),
    ("strand.rope", "Rope (Lariat)", "Over 36 in.", "Over 91 cm", "Extra-long strand worn knotted, doubled, or tripled", "Versatile multi-wrap styling.", "gia11", "Assignment 8, p. 294"),
    ("unit.momme", "Momme (Weight Unit)", "1 momme = 3.75 g", "18.75 ct (0.132 oz)", "Japanese cultured pearl lot weight unit", "1,000 momme = 1 kan (3.75 kg / 8.26 lb). One 500-momme tub holds ~5,000 6-mm or ~3,500 7-mm Akoya pearls.", "gia11", "Assignment 4, p. 155"),
    ("unit.grain", "Pearl Grain (Weight Unit)", "1 grain = 0.25 ct", "0.05 g (4 grains = 1 ct)", "Traditional natural pearl weight unit", "Still used for historic natural saltwater pearl valuation (base-price per grain squared).", "gia11", "Assignment 1 & 8"),
]

PEARL_REFERENCES = [
    ("pearls.factor.size", "factor", "Size", "Independent examination field measured in millimeters to 0.1 mm.", "gia11", "Assignment 1, pp. 19–20"),
    ("pearls.factor.shape", "factor", "Shape", "Independent examination field across 7 GIA terms (Spherical, Symmetrical, Baroque).", "gia11", "Assignment 1, p. 21"),
    ("pearls.factor.color", "factor", "Color", "Independent examination field combining Bodycolor (19 hues + 3 neutrals + 3 near-neutrals), Overtone, and Orient.", "gia11", "Assignment 1, pp. 24–28"),
    ("pearls.factor.luster", "factor", "Luster", "Independent examination field graded Excellent, Very Good, Good, Fair, or Poor.", "gia11", "Assignment 1, p. 32"),
    ("pearls.factor.surface", "factor", "Surface", "Independent examination field graded Clean, Lightly Spotted, Moderately Spotted, or Heavily Spotted.", "gia11", "Assignment 1, p. 34"),
    ("pearls.factor.nacre_quality", "factor", "Nacre quality", "Independent examination field (Acceptable, Nucleus Visible, Chalky, Peeling) for bead-nucleated cultured pearls.", "gia11", "Assignment 1, p. 35"),
    ("pearls.factor.matching", "factor", "Matching", "Independent examination field graded Excellent to Poor for strands, pairs, and suites.", "gia11", "Assignment 1, p. 37"),
    ("pearls.protocol.environment", "protocol", "Pearl Grading Environment", "Evaluate against matte-white or neutral gray tray under diffused daylight-equivalent illumination without direct glare.", "gia00", "p. 6"),
    ("pearls.protocol.no_auto_grade", "protocol", "Visual Master Comparison Required", "Pearl luster, overtone, orient, and nacre quality cannot be determined automatically from screen color swatches or uncalibrated photos.", "gia00", "pp. 6–14"),
]


def _recreate_db(path: pathlib.Path) -> sqlite3.Connection:
    path.parent.mkdir(parents=True, exist_ok=True)
    if path.exists():
        path.unlink()
    con = sqlite3.connect(path)
    con.execute("PRAGMA foreign_keys = ON;")
    con.execute("PRAGMA page_size = 4096;")
    return con


def build_diamonds_db(output_path: pathlib.Path) -> dict[str, int]:
    con = _recreate_db(output_path)
    cur = con.cursor()

    # Core tables (preserving staging schema columns + structured extensions)
    cur.executescript(
        """
        CREATE TABLE source (
            id TEXT PRIMARY KEY,
            title TEXT NOT NULL,
            author TEXT,
            publisher TEXT,
            year INTEGER NOT NULL,
            notes TEXT
        );

        CREATE TABLE reference (
            id TEXT PRIMARY KEY,
            category TEXT NOT NULL,
            term TEXT NOT NULL,
            note TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE study_grade (
            grade TEXT PRIMARY KEY,
            total INTEGER NOT NULL,
            type_i INTEGER NOT NULL,
            type_ii INTEGER NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE hues (
            id TEXT PRIMARY KEY,
            wheel_order INTEGER NOT NULL UNIQUE,
            name TEXT NOT NULL UNIQUE,
            category TEXT NOT NULL,
            dominant_family TEXT NOT NULL,
            warmth TEXT NOT NULL,
            is_special INTEGER NOT NULL CHECK(is_special IN (0, 1)),
            modifier_role TEXT NOT NULL,
            valid_grades_json TEXT NOT NULL,
            dz_transition TEXT NOT NULL,
            low_sat_consolidation TEXT NOT NULL,
            swatch_hex TEXT NOT NULL,
            notes TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE grade_terms (
            id TEXT PRIMARY KEY,
            rank_order INTEGER NOT NULL UNIQUE,
            name TEXT NOT NULL UNIQUE,
            tone_range TEXT NOT NULL,
            saturation_range TEXT NOT NULL,
            applies_to_yellow INTEGER NOT NULL CHECK(applies_to_yellow IN (0, 1)),
            applies_to_blue_pink INTEGER NOT NULL CHECK(applies_to_blue_pink IN (0, 1)),
            applies_to_white_black INTEGER NOT NULL CHECK(applies_to_white_black IN (0, 1)),
            notes TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE gemewizard_notations (
            id TEXT PRIMARY KEY,
            code TEXT NOT NULL,
            full_description TEXT NOT NULL,
            dominant_hue TEXT NOT NULL,
            modifier_strength TEXT NOT NULL,
            system_boundary_note TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE color_causes (
            id TEXT PRIMARY KEY,
            name TEXT NOT NULL,
            defect_code TEXT NOT NULL,
            optical_mechanism TEXT NOT NULL,
            spectral_features TEXT NOT NULL,
            typical_hues TEXT NOT NULL,
            diamond_types TEXT NOT NULL,
            luminescence TEXT NOT NULL,
            stability_notes TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE diamond_types (
            id TEXT PRIMARY KEY,
            type_code TEXT NOT NULL UNIQUE,
            parent_type TEXT NOT NULL,
            impurity_structure TEXT NOT NULL,
            ir_features TEXT NOT NULL,
            swuv_transparency TEXT NOT NULL,
            electrical_conductivity TEXT NOT NULL,
            typical_colors TEXT NOT NULL,
            rarity_note TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE treatments_screening (
            id TEXT PRIMARY KEY,
            process_name TEXT NOT NULL,
            category TEXT NOT NULL,
            target_colors TEXT NOT NULL,
            visual_microscopic_cues TEXT NOT NULL,
            spectroscopic_lab_cues TEXT NOT NULL,
            reporting_policy TEXT NOT NULL,
            caution_note TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE terminology (
            id TEXT PRIMARY KEY,
            term TEXT NOT NULL,
            classification TEXT NOT NULL,
            official_gia_equivalent TEXT NOT NULL,
            description TEXT NOT NULL,
            trade_caution TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE studies (
            id TEXT PRIMARY KEY,
            title TEXT NOT NULL,
            authors TEXT NOT NULL,
            year INTEGER NOT NULL,
            sample_size INTEGER NOT NULL,
            hue_focus TEXT NOT NULL,
            summary TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE study_series (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            study_id TEXT NOT NULL REFERENCES studies(id),
            series_name TEXT NOT NULL,
            metric_unit TEXT NOT NULL,
            label TEXT NOT NULL,
            display_order INTEGER NOT NULL,
            count_value INTEGER,
            percent_value REAL NOT NULL,
            sub_value_a INTEGER,
            sub_label_a TEXT,
            sub_value_b INTEGER,
            sub_label_b TEXT,
            notes TEXT
        );

        CREATE TABLE notable_diamonds (
            id TEXT PRIMARY KEY,
            name TEXT NOT NULL,
            weight_ct REAL NOT NULL,
            gia_color_grade TEXT NOT NULL,
            diamond_type TEXT NOT NULL,
            cut_shape TEXT NOT NULL,
            clarity_grade TEXT NOT NULL,
            notable_year TEXT NOT NULL,
            origin_provenance TEXT NOT NULL,
            scientific_highlights TEXT NOT NULL,
            swatch_hex TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE meta (
            key TEXT PRIMARY KEY,
            value TEXT NOT NULL
        );

        CREATE VIRTUAL TABLE search USING fts4(term, note, category, ref_id);
        """
    )

    cur.executemany(
        "INSERT INTO source(id, title, author, publisher, year, notes) VALUES (?,?,?,?,?,?)",
        DIAMOND_SOURCES,
    )
    cur.executemany(
        "INSERT INTO study_grade(grade, total, type_i, type_ii, source_id, locator) VALUES (?,?,?,?,?,?)",
        DIAMOND_STUDY_GRADE_COMPAT,
    )
    cur.executemany(
        """INSERT INTO hues(
            id, wheel_order, name, category, dominant_family, warmth, is_special,
            modifier_role, valid_grades_json, dz_transition, low_sat_consolidation,
            swatch_hex, notes, source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)""",
        [
            (
                h[0], h[1], h[2], h[3], h[4], h[5], h[6], h[7],
                json.dumps(h[8], ensure_ascii=False),
                h[9], h[10], h[11], h[12], h[13], h[14],
            )
            for h in DIAMOND_HUES
        ],
    )
    cur.executemany(
        """INSERT INTO grade_terms(
            id, rank_order, name, tone_range, saturation_range,
            applies_to_yellow, applies_to_blue_pink, applies_to_white_black,
            notes, source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?,?,?,?)""",
        DIAMOND_GRADE_TERMS,
    )
    cur.executemany(
        """INSERT INTO gemewizard_notations(
            id, code, full_description, dominant_hue, modifier_strength,
            system_boundary_note, source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?)""",
        GEMEWIZARD_NOTATIONS,
    )
    cur.executemany(
        """INSERT INTO color_causes(
            id, name, defect_code, optical_mechanism, spectral_features,
            typical_hues, diamond_types, luminescence, stability_notes,
            source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?,?,?,?)""",
        COLOR_CAUSES,
    )
    cur.executemany(
        """INSERT INTO diamond_types(
            id, type_code, parent_type, impurity_structure, ir_features,
            swuv_transparency, electrical_conductivity, typical_colors,
            rarity_note, source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?,?,?,?)""",
        DIAMOND_TYPES,
    )
    cur.executemany(
        """INSERT INTO treatments_screening(
            id, process_name, category, target_colors, visual_microscopic_cues,
            spectroscopic_lab_cues, reporting_policy, caution_note,
            source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?,?,?)""",
        TREATMENTS_SCREENING,
    )
    cur.executemany(
        """INSERT INTO terminology(
            id, term, classification, official_gia_equivalent, description,
            trade_caution, source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?)""",
        DIAMOND_TERMINOLOGY,
    )
    cur.executemany(
        """INSERT INTO studies(
            id, title, authors, year, sample_size, hue_focus, summary, source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?,?)""",
        DIAMOND_STUDIES,
    )
    cur.executemany(
        """INSERT INTO study_series(
            study_id, series_name, metric_unit, label, display_order,
            count_value, percent_value, sub_value_a, sub_label_a,
            sub_value_b, sub_label_b, notes
        ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)""",
        DIAMOND_STUDY_SERIES,
    )
    cur.executemany(
        """INSERT INTO notable_diamonds(
            id, name, weight_ct, gia_color_grade, diamond_type, cut_shape,
            clarity_grade, notable_year, origin_provenance, scientific_highlights,
            swatch_hex, source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)""",
        NOTABLE_DIAMONDS,
    )

    # Populate unified `reference` table + FTS4 `search` index
    all_refs = list(DIAMOND_REFERENCES)
    for h in DIAMOND_HUES:
        all_refs.append((f"diamonds.{h[0]}", "hue" if h[6] == 0 else "special_color", h[2], f"{h[7]}. {h[12]}", h[13], h[14]))
    for c in COLOR_CAUSES:
        all_refs.append((f"diamonds.{c[0]}", "color_cause", c[1], f"{c[2]} — {c[4]} Typical hues: {c[5]}.", c[9], c[10]))
    for dt in DIAMOND_TYPES:
        all_refs.append((f"diamonds.{dt[0]}", "diamond_type", dt[1], f"{dt[3]}. IR: {dt[4]} Colors: {dt[7]}.", dt[9], dt[10]))
    for tr in TREATMENTS_SCREENING:
        all_refs.append((f"diamonds.{tr[0]}", "treatment_screening", tr[1], f"{tr[3]}. {tr[5]}", tr[8], tr[9]))
    for tm in DIAMOND_TERMINOLOGY:
        all_refs.append((f"diamonds.{tm[0]}", "terminology", tm[1], f"{tm[4]} ({tm[2]}).", tm[6], tm[7]))
    for nd in NOTABLE_DIAMONDS:
        all_refs.append((f"diamonds.{nd[0]}", "notable_diamond", nd[1], f"{nd[2]} ct · {nd[3]} · {nd[4]} · {nd[9]}", nd[11], nd[12]))

    cur.executemany(
        "INSERT INTO reference(id, category, term, note, source_id, locator) VALUES (?,?,?,?,?,?)",
        all_refs,
    )
    cur.executemany(
        "INSERT INTO search(term, note, category, ref_id) VALUES (?,?,?,?)",
        [(r[2], r[3], r[1], r[0]) for r in all_refs],
    )

    cur.executemany(
        "INSERT INTO meta(key, value) VALUES (?,?)",
        [
            ("schema_version", "2"),
            ("laboratory", "fancy_color_diamond"),
            ("milestone", "0.7.0"),
            ("verified_gia_hues", "27"),
            ("special_color_categories", "5"),
            ("verified_studies", str(len(DIAMOND_STUDIES))),
            ("notable_diamonds", str(len(NOTABLE_DIAMONDS))),
        ],
    )

    con.commit()
    counts = {
        tbl: cur.execute(f"SELECT COUNT(*) FROM {tbl}").fetchone()[0]
        for tbl in (
            "source", "reference", "study_grade", "hues", "grade_terms",
            "gemewizard_notations", "color_causes", "diamond_types",
            "treatments_screening", "terminology", "studies", "study_series",
            "notable_diamonds", "search",
        )
    }
    con.execute("VACUUM;")
    con.close()
    return counts


def build_pearls_db(output_path: pathlib.Path) -> dict[str, int]:
    con = _recreate_db(output_path)
    cur = con.cursor()

    cur.executescript(
        """
        CREATE TABLE source (
            id TEXT PRIMARY KEY,
            title TEXT NOT NULL,
            author TEXT,
            publisher TEXT,
            year INTEGER NOT NULL,
            notes TEXT
        );

        CREATE TABLE reference (
            id TEXT PRIMARY KEY,
            category TEXT NOT NULL,
            term TEXT NOT NULL,
            note TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE study_grade (
            grade TEXT PRIMARY KEY,
            total INTEGER,
            type_i INTEGER,
            type_ii INTEGER,
            source_id TEXT REFERENCES source(id),
            locator TEXT
        );

        CREATE TABLE pearl_hues (
            id TEXT PRIMARY KEY,
            wheel_order INTEGER NOT NULL UNIQUE,
            name TEXT NOT NULL UNIQUE,
            hue_group TEXT NOT NULL,
            is_neutral INTEGER NOT NULL CHECK(is_neutral IN (0, 1)),
            is_near_neutral INTEGER NOT NULL CHECK(is_near_neutral IN (0, 1)),
            swatch_hex TEXT NOT NULL,
            notes TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE value_factors (
            id TEXT PRIMARY KEY,
            factor_order INTEGER NOT NULL,
            factor_name TEXT NOT NULL,
            category TEXT NOT NULL,
            grade_term TEXT NOT NULL,
            grade_rank INTEGER NOT NULL,
            definition TEXT NOT NULL,
            observation_protocol TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE mollusk_species (
            id TEXT PRIMARY KEY,
            common_type TEXT NOT NULL,
            scientific_name TEXT NOT NULL,
            common_mollusk TEXT NOT NULL,
            habitat_water TEXT NOT NULL,
            nucleation_method TEXT NOT NULL,
            typical_size_mm TEXT NOT NULL,
            typical_colors TEXT NOT NULL,
            key_regions TEXT NOT NULL,
            nacreous INTEGER NOT NULL CHECK(nacreous IN (0, 1)),
            notes TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE treatments_testing (
            id TEXT PRIMARY KEY,
            name TEXT NOT NULL,
            category TEXT NOT NULL,
            target_pearls TEXT NOT NULL,
            visual_cues TEXT NOT NULL,
            lab_testing_cues TEXT NOT NULL,
            disclosure_notes TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE strand_standards (
            id TEXT PRIMARY KEY,
            style_name TEXT NOT NULL,
            length_inches TEXT NOT NULL,
            length_cm TEXT NOT NULL,
            typical_use TEXT NOT NULL,
            notes TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE pearl_shapes (
            id TEXT PRIMARY KEY,
            display_order INTEGER NOT NULL UNIQUE,
            name TEXT NOT NULL UNIQUE,
            shape_group TEXT NOT NULL,
            is_official_gia INTEGER NOT NULL CHECK(is_official_gia IN (0, 1)),
            measurement_axes TEXT NOT NULL,
            volume_model TEXT NOT NULL,
            description TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE pearl_overtones (
            id TEXT PRIMARY KEY,
            name TEXT NOT NULL UNIQUE,
            tone_group TEXT NOT NULL,
            swatch_hex TEXT NOT NULL,
            description TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE pearl_terminology (
            id TEXT PRIMARY KEY,
            term TEXT NOT NULL,
            category TEXT NOT NULL,
            definition TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE pearl_studies (
            id TEXT PRIMARY KEY,
            title TEXT NOT NULL,
            authors TEXT NOT NULL,
            year INTEGER NOT NULL,
            sample_size INTEGER NOT NULL,
            summary TEXT NOT NULL,
            source_id TEXT NOT NULL REFERENCES source(id),
            locator TEXT NOT NULL
        );

        CREATE TABLE pearl_study_series (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            study_id TEXT NOT NULL REFERENCES pearl_studies(id),
            series_name TEXT NOT NULL,
            metric_unit TEXT NOT NULL,
            label TEXT NOT NULL,
            display_order INTEGER NOT NULL,
            count_value INTEGER,
            numeric_value REAL NOT NULL,
            notes TEXT
        );

        CREATE TABLE meta (
            key TEXT PRIMARY KEY,
            value TEXT NOT NULL
        );

        CREATE VIRTUAL TABLE search USING fts4(term, note, category, ref_id);
        """
    )

    cur.executemany(
        "INSERT INTO source(id, title, author, publisher, year, notes) VALUES (?,?,?,?,?,?)",
        PEARL_SOURCES,
    )
    cur.executemany(
        """INSERT INTO pearl_hues(
            id, wheel_order, name, hue_group, is_neutral, is_near_neutral,
            swatch_hex, notes, source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?,?,?)""",
        PEARL_HUES,
    )
    cur.executemany(
        """INSERT INTO value_factors(
            id, factor_order, factor_name, category, grade_term, grade_rank,
            definition, observation_protocol, source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?,?,?)""",
        PEARL_VALUE_FACTORS,
    )
    cur.executemany(
        """INSERT INTO mollusk_species(
            id, common_type, scientific_name, common_mollusk, habitat_water,
            nucleation_method, typical_size_mm, typical_colors, key_regions,
            nacreous, notes, source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)""",
        PEARL_MOLLUSK_SPECIES,
    )
    cur.executemany(
        """INSERT INTO treatments_testing(
            id, name, category, target_pearls, visual_cues, lab_testing_cues,
            disclosure_notes, source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?,?)""",
        PEARL_TREATMENTS_TESTING,
    )
    cur.executemany(
        """INSERT INTO strand_standards(
            id, style_name, length_inches, length_cm, typical_use, notes, source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?)""",
        PEARL_STRAND_STANDARDS,
    )
    cur.executemany(
        """INSERT INTO pearl_shapes(
            id, display_order, name, shape_group, is_official_gia,
            measurement_axes, volume_model, description, source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?,?,?)""",
        PEARL_SHAPES,
    )
    cur.executemany(
        """INSERT INTO pearl_overtones(
            id, name, tone_group, swatch_hex, description, source_id, locator
        ) VALUES (?,?,?,?,?,?,?)""",
        PEARL_OVERTONES,
    )
    cur.executemany(
        """INSERT INTO pearl_terminology(
            id, term, category, definition, source_id, locator
        ) VALUES (?,?,?,?,?,?)""",
        PEARL_TERMINOLOGY,
    )
    cur.executemany(
        """INSERT INTO pearl_studies(
            id, title, authors, year, sample_size, summary, source_id, locator
        ) VALUES (?,?,?,?,?,?,?,?)""",
        PEARL_STUDIES,
    )
    cur.executemany(
        """INSERT INTO pearl_study_series(
            study_id, series_name, metric_unit, label, display_order,
            count_value, numeric_value, notes
        ) VALUES (?,?,?,?,?,?,?,?)""",
        PEARL_STUDY_SERIES,
    )

    all_refs = list(PEARL_REFERENCES)
    for ph in PEARL_HUES:
        cat = "neutral" if ph[4] else ("near_neutral" if ph[5] else "hue")
        all_refs.append((f"pearls.{ph[0]}", cat, ph[2], f"{ph[3]} pearl color. {ph[7]}", ph[8], ph[9]))
    for vf in PEARL_VALUE_FACTORS:
        all_refs.append((f"pearls.{vf[0]}", vf[2].lower().replace(" ", "_"), vf[4], f"{vf[2]} ({vf[3]}): {vf[6]}", vf[8], vf[9]))
    for ms in PEARL_MOLLUSK_SPECIES:
        all_refs.append((f"pearls.{ms[0]}", "mollusk_species", f"{ms[1]} ({ms[2]})", f"{ms[4]} · {ms[5]} · {ms[6]} · {ms[10]}", ms[11], ms[12]))
    for tt in PEARL_TREATMENTS_TESTING:
        all_refs.append((f"pearls.{tt[0]}", "treatment_testing", tt[1], f"{tt[2]} ({tt[3]}): {tt[4]} Lab: {tt[5]}", tt[7], tt[8]))
    for ss in PEARL_STRAND_STANDARDS:
        all_refs.append((f"pearls.{ss[0]}", "strand_unit", ss[1], f"{ss[2]} ({ss[3]}) — {ss[4]}. {ss[5]}", ss[6], ss[7]))
    for sh in PEARL_SHAPES:
        all_refs.append((f"pearls.{sh[0]}", "shape_detail", sh[2], f"{sh[3]} · Axes: {sh[5]}. {sh[7]}", sh[8], sh[9]))
    for pt in PEARL_TERMINOLOGY:
        all_refs.append((f"pearls.{pt[0]}", "terminology", pt[1], f"{pt[2]}: {pt[3]}", pt[4], pt[5]))

    cur.executemany(
        "INSERT INTO reference(id, category, term, note, source_id, locator) VALUES (?,?,?,?,?,?)",
        all_refs,
    )
    cur.executemany(
        "INSERT INTO search(term, note, category, ref_id) VALUES (?,?,?,?)",
        [(r[2], r[3], r[1], r[0]) for r in all_refs],
    )
    cur.executemany(
        "INSERT INTO meta(key, value) VALUES (?,?)",
        [
            ("schema_version", "3"),
            ("laboratory", "pearl"),
            ("target_milestone", "0.7.1"),
            ("verified_gia_hues", "19"),
            ("neutrals", "3"),
            ("near_neutrals", "3"),
            ("value_factors", "7"),
            ("mollusk_species", str(len(PEARL_MOLLUSK_SPECIES))),
            ("shapes", str(len(PEARL_SHAPES))),
            ("terminology", str(len(PEARL_TERMINOLOGY))),
        ],
    )

    con.commit()
    counts = {
        tbl: cur.execute(f"SELECT COUNT(*) FROM {tbl}").fetchone()[0]
        for tbl in (
            "source", "reference", "pearl_hues", "value_factors",
            "mollusk_species", "treatments_testing", "strand_standards",
            "pearl_shapes", "pearl_overtones", "pearl_terminology",
            "pearl_studies", "pearl_study_series", "search",
        )
    }
    con.execute("VACUUM;")
    con.close()
    return counts


def main() -> None:
    parser = argparse.ArgumentParser(description="Build MineralAtlas laboratory SQLite databases.")
    parser.add_argument("--diamonds-out", type=pathlib.Path, default=DEFAULT_DIAMOND_OUT)
    parser.add_argument("--pearls-out", type=pathlib.Path, default=DEFAULT_PEARL_OUT)
    args = parser.parse_args()

    d_counts = build_diamonds_db(args.diamonds_out)
    p_counts = build_pearls_db(args.pearls_out)
    if args.pearls_out == DEFAULT_PEARL_OUT:
        STAGED_PEARL_COPY.parent.mkdir(parents=True, exist_ok=True)
        STAGED_PEARL_COPY.write_bytes(args.pearls_out.read_bytes())
    print(f"Built {args.diamonds_out} ({args.diamonds_out.stat().st_size:,} bytes): {d_counts}")
    print(f"Built {args.pearls_out} ({args.pearls_out.stat().st_size:,} bytes): {p_counts}")


if __name__ == "__main__":
    main()
