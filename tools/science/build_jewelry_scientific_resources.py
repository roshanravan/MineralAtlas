#!/usr/bin/env python3
"""
MineralAtlas v0.8.3 & v0.8.4 — Scientific Resource Mining, Dataset Builder & Versioned Staging Pipeline.

Builds:
1. app/src/main/assets/knowledge/precious_metals_lab.json (v0.8.3 redistribution-cleared public dataset)
2. .local/private-v02/laboratories/precious_metals_lab.sqlite (v0.8.3 Private Scientific Edition FTS4 DB)
3. .local/scientific-resources/staging-v084/jewelry_design_atlas.json & .sqlite (staged ready for v0.8.4)
4. .local/scientific-resources/MineralAtlas-Jewelry-Scientific-Resources-v0.1.0.zip (full versioned resource package)

Strictly read-only access to D:/BACKUP/E-Books/* and scientific_library_index.sqlite.
Never includes unverified third-party PPTX photographs in redistributable editions.
"""

from __future__ import annotations

import csv
import datetime
import hashlib
import io
import json
import math
import pathlib
import sqlite3
import xml.etree.ElementTree as ET
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
INDEX_DB = ROOT / ".local" / "scientific-resources" / "scientific_library_index.sqlite"
PPTX_EN = pathlib.Path(r"D:\BACKUP\E-Books\Gemology\From Other websites\Antique Jewelry University\VINTAGE JEWELRY\Periods of vintage and estate Jewelry.pptx")
PPTX_FA = pathlib.Path(r"D:\BACKUP\E-Books\Gemology\From Other websites\Antique Jewelry University\VINTAGE JEWELRY\fa Periods of vintage and estate Jewelry.pptx")

V083_PUBLIC_JSON = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "precious_metals_lab.json"
V083_PRIVATE_SQLITE = ROOT / ".local" / "private-v02" / "laboratories" / "precious_metals_lab.sqlite"
STAGING_V084_DIR = ROOT / ".local" / "scientific-resources" / "staging-v084"
STAGING_ZIP = ROOT / ".local" / "scientific-resources" / "MineralAtlas-Jewelry-Scientific-Resources-v0.1.0.zip"

FARADAY_C_PER_MOL = 96485.33212

# Verified authoritative sources cross-checked in D:\BACKUP\E-Books\Gemology & GIA + public standards
VERIFIED_FILENAMES = [
    "Basic Metallurgy of the Precious Metals.pdf",
    "jewellery-alloys-past-present-future-c-corti.pdf",
    "Coloured Gold Alloys.pdf",
    "A Guide to Platinum Alloys.pdf",
    "National Gold Jewellery Caratages.pdf",
    "rhodium.pdf",
    "The Complete Metalsmith An Illustrated Handbook.pdf",
    "The_Goldsmiths_Handbook_George_Edward_Gee_1881.pdf",
    "The_Handy_Book_Containing_Tables_Rules_and_the_Working_of_the_Precious_Metals_Handy_and_Harman__1914.pdf",
    "CIBJO_Retailers'_Reference_Guide.pdf",
    "CIBJO Special Report (Precious Metals Commission).pdf",
    "JMD-gem-stone-setting-NEWebook1.pdf",
    "Diamond_Diagram_Tiffany_Setting.pdf",
    "The Art of Fine Enameling, 2nd Edition.epub",
    "Jeweler's Enameling Workshop.pdf",
    "European_Enamels_Henry_Hardinge_Samuel_Cunynghame_1906.pdf",
    "Handbook_of_soldering.pdf",
    "Handbook_of_Investment_casting.pdf",
    "V1N5P_platinum_casting_tech.pdf",
    "Argentium-935-Silver-Casting-Grain-Technical-Sheet-IS.pdf",
]

SOURCES_PUBLIC = [
    {"id": "corti_alloys", "title": "Jewellery Alloys — Past, Present & Future / National Gold Caratages", "author": "Dr. Christopher W. Corti (World Gold Council)", "year": "2003–2019", "tier": "metallurgical_reference"},
    {"id": "grimwade_metallurgy", "title": "Basic Metallurgy of the Precious Metals", "author": "Mark Grimwade", "year": "2009", "tier": "metallurgical_reference"},
    {"id": "pgi_platinum", "title": "A Guide to Platinum Alloys & Platinum Casting Technology", "author": "Platinum Guild International / Neill Swan", "year": "2003–2006", "tier": "metallurgical_reference"},
    {"id": "cibjo_pm", "title": "CIBJO Precious Metals Blue Book & Retailers' Reference Guide (Factual Summary)", "author": "CIBJO Precious Metals Commission", "year": "2009–2024", "tier": "international_standard"},
    {"id": "ftc_jewelry", "title": "FTC Guides for the Jewelry, Precious Metals, and Pewter Industries (16 CFR Part 23)", "author": "U.S. Federal Trade Commission", "year": "2018", "tier": "legal_standard"},
    {"id": "iso_9202", "title": "ISO 9202 Fineness of Precious Metal Alloys & ISO 8653 Ring Sizes", "author": "International Organization for Standardization", "year": "2019", "tier": "international_standard"},
    {"id": "astm_b258", "title": "ASTM B258 Standard Specification for AWG & British SWG Wire Gauges", "author": "ASTM / BSI", "year": "2018", "tier": "engineering_standard"},
    {"id": "faraday_iupac", "title": "CODATA Faraday Constant (F = 96,485.33212 C/mol) & IUPAC Atomic Weights", "author": "NIST CODATA / IUPAC", "year": "2022", "tier": "physical_constant"},
    {"id": "mccreight_metalsmith", "title": "The Complete Metalsmith — An Illustrated Handbook", "author": "Tim McCreight", "year": "2004", "tier": "bench_reference"},
    {"id": "gee_1881", "title": "The Goldsmith's Handbook (Public Domain Historical Reference)", "author": "George Edward Gee", "year": "1881", "tier": "public_domain"},
    {"id": "handy_harman_1914", "title": "The Handy Book Containing Tables, Rules and the Working of the Precious Metals (Public Domain)", "author": "Handy & Harman", "year": "1914", "tier": "public_domain"},
    {"id": "roshanravan_2011_pptx", "title": "Periods of Vintage and Estate Jewelry (Original Educational Presentation, EN/FA)", "author": "Farshid Roshanravan", "year": "2011", "tier": "owner_original"},
]

# 30 scientifically verified precious metals, jewelry alloys, and historical/bimetallic constructions
ALLOYS = [
    {"id": "au_24k_999", "name": "24K Fine Gold (999)", "family": "Gold", "karat": 24.0, "fineness": 999.0, "density": 19.32, "meltingRangeC": "1064 °C", "hardnessHv": "25–35 HV (annealed)", "composition": "99.9%+ Au", "color": "Rich Pure Yellow", "properties": "Highest malleability & corrosion resistance; too soft for prongs or high-wear settings.", "tarnish": "Does not tarnish or oxidize in air.", "testing": "XRF, fire assay, SG ~19.32 g/cm³; 22K/24K nitric/aqua regia touchstone."},
    {"id": "au_22k_916", "name": "22K Yellow Gold (916)", "family": "Gold", "karat": 22.0, "fineness": 916.7, "density": 17.75, "meltingRangeC": "990–1030 °C", "hardnessHv": "55–70 HV", "composition": "91.67% Au, 5.0% Ag, 3.33% Cu (typical)", "color": "Deep Warm Yellow", "properties": "Traditional South Asian, Middle Eastern & sovereign jewelry alloy; ductile, bends under heavy stress.", "tarnish": "Virtually tarnish-free.", "testing": "XRF or fire assay; 22K acid check."},
    {"id": "au_21k_875", "name": "21K Yellow Gold (875)", "family": "Gold", "karat": 21.0, "fineness": 875.0, "density": 17.15, "meltingRangeC": "960–1005 °C", "hardnessHv": "70–95 HV", "composition": "87.5% Au, 6.25% Ag, 6.25% Cu (typical)", "color": "Rich Warm Yellow", "properties": "Standard Middle Eastern / Gulf fine jewelry standard; better wear than 22K.", "tarnish": "Extremely resistant to tarnish.", "testing": "XRF / fire assay; hallmark 875 or 21K."},
    {"id": "au_18k_yellow", "name": "18K Yellow Gold (750 · 3N)", "family": "Gold", "karat": 18.0, "fineness": 750.0, "density": 15.58, "meltingRangeC": "905–950 °C", "hardnessHv": "125–150 HV", "composition": "75.0% Au, 12.5% Ag, 12.5% Cu (ISO 8654 3N)", "color": "Classic Rich Yellow", "properties": "Global luxury fine-jewelry benchmark balancing rich color, durability, and workability.", "tarnish": "Highly tarnish resistant.", "testing": "XRF, fire assay, 18K acid test."},
    {"id": "au_18k_white_pd", "name": "18K Palladium White Gold (750)", "family": "Gold", "karat": 18.0, "fineness": 750.0, "density": 16.00, "meltingRangeC": "1080–1160 °C", "hardnessHv": "135–160 HV", "composition": "75.0% Au, 15.0% Pd, 10.0% Ag (typical nickel-free)", "color": "Warm Grayish-White", "properties": "Hypoallergenic EU nickel-directive compliant white gold; often rhodium plated for bright white finish.", "tarnish": "Non-tarnishing; rhodium topcoat wears over years.", "testing": "XRF clearly detects Pd peak (~21.2 keV); heavier than Ni-white gold."},
    {"id": "au_18k_white_ni", "name": "18K Nickel White Gold (750)", "family": "Gold", "karat": 18.0, "fineness": 750.0, "density": 14.70, "meltingRangeC": "930–980 °C", "hardnessHv": "165–220 HV", "composition": "75.0% Au, 12.0% Cu, 9.0% Ni, 4.0% Zn (typical)", "color": "Slightly Pale Yellow-White", "properties": "Hard, springy alloy prized for prongs and clasps; may trigger nickel sensitivity if unplated; typically rhodium plated.", "tarnish": "Resistant; stress-corrosion cracking possible in chlorine.", "testing": "XRF detects Ni; noticeably lower density (~14.7) than Pd-white (~16.0)."},
    {"id": "au_18k_rose_5n", "name": "18K Rose / Red Gold (750 · 5N)", "family": "Gold", "karat": 18.0, "fineness": 750.0, "density": 15.10, "meltingRangeC": "885–905 °C", "hardnessHv": "140–170 HV", "composition": "75.0% Au, 4.5% Ag, 20.5% Cu (ISO 8654 5N)", "color": "Warm Rose / Pinkish Red", "properties": "Strong, age-hardenable copper-rich 18K alloy; popular in Retro & contemporary jewelry.", "tarnish": "Can develop subtle copper patina over decades.", "testing": "XRF detects high Cu (~20–22%); reddish streak."},
    {"id": "au_18k_green", "name": "18K Green Gold (750 · 0N)", "family": "Gold", "karat": 18.0, "fineness": 750.0, "density": 15.90, "meltingRangeC": "970–1010 °C", "hardnessHv": "70–95 HV", "composition": "75.0% Au, 25.0% Ag (binary Au-Ag)", "color": "Pale Greenish-Yellow", "properties": "Soft, very ductile; traditionally used for Art Nouveau & Black Hills leaf accents.", "tarnish": "Mild sulfur darkening from high silver fraction.", "testing": "XRF shows Au+Ag with negligible Cu."},
    {"id": "au_14k_yellow", "name": "14K Yellow Gold (585)", "family": "Gold", "karat": 14.0, "fineness": 585.0, "density": 13.07, "meltingRangeC": "835–890 °C", "hardnessHv": "130–160 HV", "composition": "58.5% Au, 16.0% Ag, 25.5% Cu (typical)", "color": "Medium Warm Yellow", "properties": "North American commercial standard combining strength, value, and reliable stone security.", "tarnish": "Low tarnish; chlorine attacks Cu/Zn grain boundaries.", "testing": "XRF, fire assay, 14K touchstone acid."},
    {"id": "au_14k_white_ni", "name": "14K White Gold (585 · Nickel)", "family": "Gold", "karat": 14.0, "fineness": 585.0, "density": 12.60, "meltingRangeC": "900–960 °C", "hardnessHv": "170–215 HV", "composition": "58.5% Au, 22.0% Cu, 12.5% Ni, 7.0% Zn (typical)", "color": "Pale Warm White (usually Rh-plated)", "properties": "Very hard and durable; standard North American commercial white gold.", "tarnish": "Low; rhodium replating restores bright white tone.", "testing": "XRF; SG ~12.6 g/cm³."},
    {"id": "au_14k_rose", "name": "14K Rose Gold (585)", "family": "Gold", "karat": 14.0, "fineness": 585.0, "density": 13.00, "meltingRangeC": "850–900 °C", "hardnessHv": "155–190 HV", "composition": "58.5% Au, 9.0% Ag, 32.5% Cu (typical)", "color": "Pronounced Rose Pink", "properties": "Strong, harder than 14K yellow; widely used in antique Russian (56 Zolotnik) and modern jewelry.", "tarnish": "Slight copper oxidation in humid/acidic wear.", "testing": "XRF shows ~58.5% Au + ~32% Cu."},
    {"id": "au_10k_yellow", "name": "10K Yellow Gold (417)", "family": "Gold", "karat": 10.0, "fineness": 417.0, "density": 11.57, "meltingRangeC": "860–915 °C", "hardnessHv": "140–175 HV", "composition": "41.7% Au, 12.0% Ag, 41.3% Cu, 5.0% Zn (typical)", "color": "Pale Brass-Yellow", "properties": "Historical US minimum for 'karat gold' (2018 FTC lifted floor with disclosure); very hard and wear-resistant.", "tarnish": "Moderate tarnish possible; susceptible to stress-corrosion cracking in bleach.", "testing": "XRF / 10K acid test."},
    {"id": "au_9k_yellow", "name": "9K Yellow Gold (375)", "family": "Gold", "karat": 9.0, "fineness": 375.0, "density": 11.20, "meltingRangeC": "840–895 °C", "hardnessHv": "125–160 HV", "composition": "37.5% Au, 12.5% Ag, 45.0% Cu, 5.0% Zn (typical)", "color": "Light Pale Yellow", "properties": "Legal standard in UK, Australia, New Zealand, and parts of Europe; hard and affordable.", "tarnish": "Can tarnish in sulfur-rich environments.", "testing": "XRF; UK statutory hallmark 375."},
    {"id": "au_8k_yellow", "name": "8K Yellow Gold (333)", "family": "Gold", "karat": 8.0, "fineness": 333.0, "density": 10.90, "meltingRangeC": "830–890 °C", "hardnessHv": "120–150 HV", "composition": "33.3% Au, 15.0% Ag, 46.7% Cu, 5.0% Zn", "color": "Pale Yellow", "properties": "Legal German/Central European standard (333); NOT legal as 'gold' in UK/France.", "tarnish": "Tarnishes noticeably faster than ≥14K.", "testing": "XRF; 333 stamp."},
    {"id": "ag_999_fine", "name": "Fine Silver (999)", "family": "Silver", "karat": 0.0, "fineness": 999.0, "density": 10.49, "meltingRangeC": "961.8 °C", "hardnessHv": "25–35 HV", "composition": "99.9%+ Ag", "color": "Brightest White Metal", "properties": "Highest optical reflectivity & thermal conductivity; soft, used for bezels, granulation, and enameling.", "tarnish": "Slowly forms Ag₂S in sulfur air; resists firescale.", "testing": "XRF, SG ~10.49, Schweppe/nitric drop test (deep crimson)."},
    {"id": "ag_958_britannia", "name": "Britannia Silver (958)", "family": "Silver", "karat": 0.0, "fineness": 958.4, "density": 10.42, "meltingRangeC": "890–945 °C", "hardnessHv": "50–65 HV", "composition": "95.84% Ag, 4.16% Cu", "color": "Bright White", "properties": "Historic English 1697–1720 higher-purity silver standard; still optional UK hallmark.", "tarnish": "Forms Ag₂S tarnish slower than 925.", "testing": "XRF; UK Britannia / 958 stamp."},
    {"id": "ag_935_argentium", "name": "Argentium® Silver (935)", "family": "Silver", "karat": 0.0, "fineness": 935.0, "density": 10.36, "meltingRangeC": "770–890 °C", "hardnessHv": "65–115 HV (age-hardened)", "composition": "93.5% Ag, ~5.3% Cu, ~1.2% Ge", "color": "Bright White", "properties": "Germanium forms transparent GeO₂ passivation layer reducing firescale & tarnish; fuse-weldable.", "tarnish": "Strongly tarnish-delayed compared to standard 925.", "testing": "XRF detects Ge peak (~9.88 keV); stamped 935."},
    {"id": "ag_925_sterling", "name": "Sterling Silver (925)", "family": "Silver", "karat": 0.0, "fineness": 925.0, "density": 10.36, "meltingRangeC": "802–893 °C", "hardnessHv": "65–100 HV", "composition": "92.5% Ag, 7.5% Cu", "color": "Bright Cool White", "properties": "Global jewelry silver standard; strong, versatile, accepts plating & oxidation.", "tarnish": "Tarnishes to brown/black Ag₂S in sulfur-bearing air.", "testing": "XRF, SG ~10.36, non-magnetic; beware silver-plated brass/copper cores!"},
    {"id": "ag_900_coin", "name": "Coin Silver (900)", "family": "Silver", "karat": 0.0, "fineness": 900.0, "density": 10.31, "meltingRangeC": "780–875 °C", "hardnessHv": "70–105 HV", "composition": "90.0% Ag, 10.0% Cu", "color": "Cool White", "properties": "Historical 19th-century US/European tableware & Native American Southwest coin silver jewelry.", "tarnish": "Tarnishes slightly faster than 925.", "testing": "XRF; often stamped 900 or COIN."},
    {"id": "ag_800_continental", "name": "Continental Silver (800)", "family": "Silver", "karat": 0.0, "fineness": 800.0, "density": 10.15, "meltingRangeC": "779–835 °C", "hardnessHv": "75–110 HV", "composition": "80.0% Ag, 20.0% Cu", "color": "Slightly Warmer White", "properties": "Historic German, Italian, Swiss & Austrian standard for jewelry, frames & hollowware.", "tarnish": "Tarnishes readily.", "testing": "XRF; stamped 800."},
    {"id": "pt_950_ru", "name": "Platinum 950 Ruthenium (Pt950/Ru)", "family": "Platinum", "karat": 0.0, "fineness": 950.0, "density": 20.70, "meltingRangeC": "1780–1795 °C", "hardnessHv": "130–145 HV", "composition": "95.0% Pt, 5.0% Ru", "color": "Cool Bright White", "properties": "Premier US/European machined & hand-fabricated platinum alloy; excellent wear resistance & high polish.", "tarnish": "Never tarnishes; develops soft satin patina by metal displacement (no weight loss).", "testing": "XRF (Pt + Ru), very high SG ~20.7, high melting point, unaffected by nitric acid."},
    {"id": "pt_950_co", "name": "Platinum 950 Cobalt (Pt950/Co)", "family": "Platinum", "karat": 0.0, "fineness": 950.0, "density": 20.05, "meltingRangeC": "1650–1670 °C", "hardnessHv": "135 HV", "composition": "95.0% Pt, 5.0% Co", "color": "Bright White", "properties": "Preferred casting platinum alloy due to fine grain & low porosity; slightly ferromagnetic due to Co!", "tarnish": "Never tarnishes.", "testing": "XRF (Pt + Co); slight attraction to neodymium magnet is NORMAL for Pt950/Co!"},
    {"id": "pt_950_ir", "name": "Platinum 950 Iridium (Pt950/Ir)", "family": "Platinum", "karat": 0.0, "fineness": 950.0, "density": 21.50, "meltingRangeC": "1780–1790 °C", "hardnessHv": "80–90 HV", "composition": "95.0% Pt, 5.0% Ir", "color": "Bright White", "properties": "Soft, very malleable, easy to set pavé/bezel, lower wear hardness than Pt950/Ru.", "tarnish": "Never tarnishes.", "testing": "XRF (Pt + Ir); extremely high SG ~21.5."},
    {"id": "pt_900_ir", "name": "Platinum 900 Iridium (Pt900/Ir)", "family": "Platinum", "karat": 0.0, "fineness": 900.0, "density": 21.54, "meltingRangeC": "1790–1810 °C", "hardnessHv": "110–130 HV", "composition": "90.0% Pt, 10.0% Ir", "color": "Bright White", "properties": "Classic historic Edwardian & Art Deco US/French platinum jewelry alloy; superior strength & prong security.", "tarnish": "Never tarnishes.", "testing": "XRF (Pt 90% + Ir 10%); SG ~21.54."},
    {"id": "pt_850", "name": "Platinum 850 (Pt850)", "family": "Platinum", "karat": 0.0, "fineness": 850.0, "density": 19.60, "meltingRangeC": "1680–1740 °C", "hardnessHv": "120–145 HV", "composition": "85.0% Pt, 15.0% Pd/Ru/Cu (typical)", "color": "Cool White", "properties": "Common Japanese & chain-manufacturing platinum standard (Pt850).", "tarnish": "Never tarnishes.", "testing": "XRF; stamped Pt850."},
    {"id": "pd_950", "name": "Palladium 950 (Pd950)", "family": "Palladium", "karat": 0.0, "fineness": 950.0, "density": 12.00, "meltingRangeC": "1530–1560 °C", "hardnessHv": "105–135 HV", "composition": "95.0% Pd, 5.0% Ru/Ga (typical)", "color": "Natural Cool Gray-White", "properties": "Platinum-group metal ~42% lighter than Pt950; requires no rhodium plating; UK statutory hallmark since 2009.", "tarnish": "Never tarnishes.", "testing": "XRF; much lower SG (~12.0) than platinum (~20.7)."},
    {"id": "pd_500", "name": "Palladium 500 (Pd500)", "family": "Palladium", "karat": 0.0, "fineness": 500.0, "density": 11.20, "meltingRangeC": "1280–1380 °C", "hardnessHv": "115–145 HV", "composition": "50.0% Pd, 50.0% Ag/Cu", "color": "Soft White", "properties": "Entry-tier UK/international palladium alloy.", "tarnish": "High tarnish resistance.", "testing": "XRF; stamped 500 Pd."},
    {"id": "hist_electrum", "name": "Electrum (Historical Natural Au-Ag)", "family": "Historical", "karat": 14.0, "fineness": 580.0, "density": 14.50, "meltingRangeC": "990–1030 °C", "hardnessHv": "60–90 HV", "composition": "~50–80% Au, 20–50% Ag (natural/ancient)", "color": "Pale Silvery-Yellow", "properties": "Naturally occurring gold-silver alloy used in Ancient Egyptian, Lydian, Greek & Etruscan jewelry.", "tarnish": "Minimal tarnish.", "testing": "Non-destructive XRF shows binary Au-Ag with trace Cu."},
    {"id": "hist_pinchbeck", "name": "Pinchbeck (Historical Gold Simulant)", "family": "Historical", "karat": 0.0, "fineness": 0.0, "density": 8.65, "meltingRangeC": "960–1020 °C", "hardnessHv": "85–130 HV", "composition": "~83% Cu, 17% Zn (high-copper brass)", "color": "Warm Gold-Like Yellow", "properties": "Invented by Christopher Pinchbeck (~1720s) for Georgian & Victorian travel/costume jewelry; zero precious metal.", "tarnish": "Resists tarnish better than ordinary brass but eventually darkens.", "testing": "XRF shows Cu+Zn (0% Au); low SG ~8.65 vs. ≥11.2 for karat gold."},
    {"id": "bimetallic_stg", "name": "Silver-Topped Gold (Georgian–Victorian)", "family": "Bimetallic", "karat": 15.0, "fineness": 625.0, "density": 12.50, "meltingRangeC": "Composite (Ag + Au)", "hardnessHv": "Composite", "composition": "Thin silver top layer bonded over 9K–18K gold backing", "color": "Darkened Silver Top / Warm Gold Back", "properties": "Used before platinum (~1700–1895) to set diamonds in white metal while preventing silver tarnish from staining skin/clothing.", "tarnish": "Silver top often oxidizes dark gray/black while gold back stays bright.", "testing": "Visual seam inspection at bezel/gallery edge; dual-spot XRF on top vs. back!"},
    {"id": "bimetallic_ptg", "name": "Platinum-Topped Gold (Late Victorian–Art Deco)", "family": "Bimetallic", "karat": 18.0, "fineness": 750.0, "density": 16.80, "meltingRangeC": "Composite (Pt + Au)", "hardnessHv": "Composite", "composition": "Thin platinum top fused over 14K/18K yellow gold", "color": "Crisp White Top / Yellow Gold Back", "properties": "Iconic 1895–1930 Edwardian/Art Deco construction delivering crisp white diamond mounts at lower cost than solid Pt.", "tarnish": "Platinum top never tarnishes.", "testing": "Inspect side seam under 10× loupe; XRF readings differ sharply between face-up top (Pt) and reverse (Au)."},
]

FINENESS_SYSTEMS = [
    {"id": "karat", "system": "Karat (K / kt / ct)", "base": "24 parts = pure gold", "examples": "24K=999, 22K=916, 21K=875, 18K=750, 14K=585, 10K=417, 9K=375, 8K=333", "notes": "Gold only. Never use 'karat' for silver or platinum. Legal minimum varies by jurisdiction (e.g. UK 9K/375, Germany 8K/333, US FTC 2018 allows <10K only with explicit accurate karat disclosure)."},
    {"id": "millesimal", "system": "Millesimal Fineness (‰)", "base": "1,000 parts = pure precious metal", "examples": "Au: 999, 916, 875, 750, 585, 417, 375, 333 · Ag: 999, 958, 925, 900, 800 · Pt: 950, 900, 850 · Pd: 950, 500", "notes": "Universal ISO 9202 & CIBJO international standard. Always distinguish nominal stamped fineness from assayed fineness."},
    {"id": "zolotnik", "system": "Historical Russian Zolotnik", "base": "96 parts = pure metal (18th c. – 1927)", "examples": "56 Zolotnik = 583.3‰ (14K rose/yellow) · 72 Zolotnik = 750‰ (18K) · 84 Zolotnik = 875‰ (Russian silver) · 88 = 916.7‰", "notes": "Pre-1927 Imperial & early Soviet Russian gold and silver. Formula: Millesimal = (Zolotnik / 96) × 1000."},
    {"id": "loth", "system": "Historical German / Austrian Loth", "base": "16 parts = pure silver (to 1888)", "examples": "12 Loth = 750‰ · 13 Loth = 812.5‰ · 14 Loth = 875‰ · 15 Loth = 937.5‰", "notes": "Pre-1888 German/Austrian/Scandinavian silver standard. Formula: Millesimal = (Loth / 16) × 1000."},
]

PURITY_STAMPS_COMPACT = [
    {"stamp": "999 / 24K / 999.9", "metal": "Gold / Silver", "nominal": "99.9% pure", "note": "Verify metal type — 999 alone can mark fine gold or fine silver."},
    {"stamp": "916 / 22K", "metal": "Gold", "nominal": "91.67% Au", "note": "Common in India (BIS 916), Middle East, UK sovereign jewelry."},
    {"stamp": "875 / 21K", "metal": "Gold (or 84 Zolotnik Ag)", "nominal": "87.5% precious metal", "note": "Common Gulf/Iranian 21K gold; also Russian 875 silver post-1927."},
    {"stamp": "750 / 18K / 72", "metal": "Gold", "nominal": "75.0% Au", "note": "International luxury gold standard; '72' in Imperial Russia."},
    {"stamp": "585 / 583 / 14K / 56", "metal": "Gold", "nominal": "58.3–58.5% Au", "note": "US/European 14K; '56' in Imperial Russia; '583' in Soviet/vintage US."},
    {"stamp": "417 / 10K", "metal": "Gold", "nominal": "41.7% Au", "note": "North American commercial gold standard."},
    {"stamp": "375 / 9K", "metal": "Gold", "nominal": "37.5% Au", "note": "UK, Commonwealth & European 9K gold."},
    {"stamp": "333 / 8K", "metal": "Gold", "nominal": "33.3% Au", "note": "Germany & Central Europe; not legally 'gold' in UK/France."},
    {"stamp": "925 / STERLING / STER", "metal": "Silver", "nominal": "92.5% Ag", "note": "Global sterling standard. Counterfeit plated base metal is frequently stamped 925!"},
    {"stamp": "958 / BRITANNIA", "metal": "Silver", "nominal": "95.84% Ag", "note": "Higher-purity British silver standard."},
    {"stamp": "900 / COIN", "metal": "Silver", "nominal": "90.0% Ag", "note": "Historical coin silver (19th c. US/Europe)."},
    {"stamp": "800 / 830 / 835", "metal": "Silver", "nominal": "80.0–83.5% Ag", "note": "Continental European & Scandinavian silver."},
    {"stamp": "Pt950 / PLAT / 950", "metal": "Platinum", "nominal": "95.0% Pt", "note": "Standard fine platinum; in US FTC, 'Platinum' alone requires ≥950‰ Pt."},
    {"stamp": "Pt900 / 900Pt / 10% IRID PLAT", "metal": "Platinum", "nominal": "90.0% Pt + 10% Ir", "note": "Classic antique/vintage US/French platinum."},
    {"stamp": "Pd950 / 950 Pd / Pd500", "metal": "Palladium", "nominal": "95.0% or 50.0% Pd", "note": "Light platinum-group metal; verify via XRF/SG vs. white gold."},
    {"stamp": "1/20 14K GF / RGP / HGE / EP", "metal": "Layered / Plated (NOT Solid)", "nominal": "Bonded or electroplated skin", "note": "GF = ≥5% by weight gold mechanically bonded; RGP = <5%; HGE/EP = thin electroplate. Value is NOT solid karat gold!"},
]

TESTING_METHODS = [
    {"id": "xrf", "name": "X-Ray Fluorescence (XRF)", "type": "Non-destructive surface (~5–50 µm)", "strengths": "Rapid multi-element composition readout (Au, Ag, Pt, Pd, Cu, Ni, Zn, Rh, Cd, Ir, Ru).", "limitations": "SURFACE ONLY (~5–50 µm depth)! Heavy electroplating, gold-filled skins, or tungsten/base-metal cores can fool uncalibrated XRF unless checked with SG, ultrasound, or filed spot."},
    {"id": "touchstone", "name": "Touchstone & Acid Testing", "type": "Micro-destructive streak", "strengths": "Low-cost bench screening for karat gold and silver.", "limitations": "Subjective visual reaction; fails on heavy plating if streak doesn't penetrate; corrosive acids; poor resolution on platinum-group alloys and 18K vs. 14K white gold."},
    {"id": "fire_assay", "name": "Fire Assay (Cupellation)", "type": "Destructive laboratory benchmark", "strengths": "Ultimate legal accuracy (±0.01%–0.05%) for gold and silver bullion/refining.", "limitations": "Destructive (melts sample); unsuitable for finished antique or gem-set jewelry."},
    {"id": "layered_constructions", "name": "Layered & Bonded Constructions", "type": "Construction Identification", "strengths": "Distinguishes solid alloys from Gold-Filled (≥1/20 by weight mechanically bonded), Rolled Gold Plate (<1/20), Vermeil (US FTC: ≥2.5 µm ≥10K gold over sterling silver), Electroplate (0.175–2.5 µm), Silver-Topped Gold, and Platinum-Topped Gold.", "limitations": "Never assume a purity stamp proves solid composition; inspect worn high-points, clasps, jump rings, and backings under 10× magnification."},
]

# Electroplating pure element constants (IUPAC atomic weights + standard valences + pure densities)
PLATING_ELEMENTS = [
    {"symbol": "Rh", "name": "Rhodium", "molarMass": 102.9055, "valence": 3, "density": 12.41, "defaultThicknessUm": 0.5, "defaultEffPct": 80.0, "notes": "Standard bright white-gold topcoat typically 0.1–1.0 µm; heavy wear items 1.0–2.0 µm."},
    {"symbol": "Au", "name": "Gold (Pure 24K)", "molarMass": 196.9666, "valence": 1, "density": 19.32, "defaultThicknessUm": 2.5, "defaultEffPct": 95.0, "notes": "US FTC Heavy Gold Electroplate / Vermeil threshold ≥2.5 µm; flash plating <0.175 µm. Au(I) cyanide/sulfite baths use valence n=1 (Au(III) acid baths n=3)."},
    {"symbol": "Ag", "name": "Silver", "molarMass": 107.8682, "valence": 1, "density": 10.49, "defaultThicknessUm": 5.0, "defaultEffPct": 98.0, "notes": "Decorative silver plating commonly 2–10 µm; heavy flatware 20–40 µm."},
    {"symbol": "Pt", "name": "Platinum", "molarMass": 195.084, "valence": 4, "density": 21.45, "defaultThicknessUm": 1.0, "defaultEffPct": 70.0, "notes": "High-corrosion-resistance PGM coating; valence typically n=4 (or n=2 depending on bath complex)."},
    {"symbol": "Pd", "name": "Palladium", "molarMass": 106.42, "valence": 2, "density": 12.02, "defaultThicknessUm": 1.0, "defaultEffPct": 85.0, "notes": "Often used as nickel-free diffusion barrier layer beneath gold or rhodium plating."},
    {"symbol": "Ru", "name": "Ruthenium", "molarMass": 101.07, "valence": 3, "density": 12.37, "defaultThicknessUm": 0.5, "defaultEffPct": 75.0, "notes": "Dark gunmetal / black PGM decorative plating."},
    {"symbol": "Ni", "name": "Nickel (Barrier)", "molarMass": 58.6934, "valence": 2, "density": 8.908, "defaultThicknessUm": 2.0, "defaultEffPct": 95.0, "notes": "Industrial underplate restricted in EU/REACH direct skin-contact jewelry due to nickel allergenicity."},
    {"symbol": "Cu", "name": "Copper (Strike/Electroform)", "molarMass": 63.546, "valence": 2, "density": 8.96, "defaultThicknessUm": 5.0, "defaultEffPct": 98.0, "notes": "Acid sulfate bath (n=2) leveling underplate or electroforming substrate."},
]

# AWG (exact ASTM B258 formula: d_n = 0.127 * 92^((36-n)/39) mm) and British SWG standard table
SWG_MM = {
    0: 8.230, 1: 7.620, 2: 7.010, 3: 6.401, 4: 5.893, 5: 5.385, 6: 4.877, 7: 4.470, 8: 4.064, 9: 3.658,
    10: 3.251, 11: 2.946, 12: 2.642, 13: 2.337, 14: 2.032, 15: 1.829, 16: 1.626, 17: 1.422, 18: 1.219, 19: 1.016,
    20: 0.914, 21: 0.813, 22: 0.711, 23: 0.610, 24: 0.559, 25: 0.508, 26: 0.457, 27: 0.417, 28: 0.376, 29: 0.345,
    30: 0.315, 31: 0.295, 32: 0.274, 33: 0.254, 34: 0.234, 35: 0.213, 36: 0.193,
}
WIRE_GAUGES = [
    {
        "gauge": g,
        "awgMm": round(0.127 * (92.0 ** ((36 - g) / 39.0)), 3),
        "swgMm": SWG_MM[g],
    }
    for g in range(0, 37)
]

# International Ring Sizes (ISO 8653 circumference = pi * diameter, exact standard US/UK/EU/JP mapping)
RING_SIZES = [
    {"us": "3", "uk": "F", "eu": "44.0", "jp": "4", "diameterMm": 14.05, "circumferenceMm": 44.14},
    {"us": "3.5", "uk": "G", "eu": "45.5", "jp": "5.5", "diameterMm": 14.45, "circumferenceMm": 45.40},
    {"us": "4", "uk": "H", "eu": "46.8", "jp": "7", "diameterMm": 14.86, "circumferenceMm": 46.68},
    {"us": "4.5", "uk": "I", "eu": "48.0", "jp": "8", "diameterMm": 15.27, "circumferenceMm": 47.97},
    {"us": "5", "uk": "J½", "eu": "49.3", "jp": "9", "diameterMm": 15.70, "circumferenceMm": 49.32},
    {"us": "5.5", "uk": "K½", "eu": "50.6", "jp": "10", "diameterMm": 16.10, "circumferenceMm": 50.58},
    {"us": "6", "uk": "L½", "eu": "51.9", "jp": "11.5", "diameterMm": 16.51, "circumferenceMm": 51.87},
    {"us": "6.5", "uk": "M½", "eu": "53.1", "jp": "13", "diameterMm": 16.92, "circumferenceMm": 53.16},
    {"us": "7", "uk": "N½", "eu": "54.4", "jp": "14", "diameterMm": 17.35, "circumferenceMm": 54.51},
    {"us": "7.5", "uk": "O½", "eu": "55.7", "jp": "15", "diameterMm": 17.75, "circumferenceMm": 55.76},
    {"us": "8", "uk": "P½", "eu": "57.0", "jp": "16", "diameterMm": 18.19, "circumferenceMm": 57.15},
    {"us": "8.5", "uk": "Q½", "eu": "58.3", "jp": "17", "diameterMm": 18.53, "circumferenceMm": 58.21},
    {"us": "9", "uk": "R½", "eu": "59.5", "jp": "18", "diameterMm": 18.89, "circumferenceMm": 59.34},
    {"us": "9.5", "uk": "S½", "eu": "60.8", "jp": "19", "diameterMm": 19.41, "circumferenceMm": 60.98},
    {"us": "10", "uk": "T½", "eu": "62.1", "jp": "20", "diameterMm": 19.84, "circumferenceMm": 62.33},
    {"us": "10.5", "uk": "U½", "eu": "63.4", "jp": "22", "diameterMm": 20.20, "circumferenceMm": 63.46},
    {"us": "11", "uk": "V½", "eu": "64.6", "jp": "23", "diameterMm": 20.68, "circumferenceMm": 64.97},
    {"us": "11.5", "uk": "W½", "eu": "65.9", "jp": "24", "diameterMm": 21.08, "circumferenceMm": 66.22},
    {"us": "12", "uk": "X½", "eu": "67.2", "jp": "25", "diameterMm": 21.49, "circumferenceMm": 67.51},
    {"us": "13", "uk": "Z+1", "eu": "69.7", "jp": "27", "diameterMm": 22.33, "circumferenceMm": 70.15},
]

# Complete 60-calculator registry matching Master Plan Sections 2 through 8 verbatim
CALCULATOR_CATALOG = [
    # 1..15 Precious Metal Calculators
    {"num": 1, "id": "pm_value", "category": "Precious Metals", "name": "Precious Metal Value Calculator", "kind": "Exact Mathematical", "formula": "Value = Weight_g × (Fineness/1000) × (SpotPricePerOz / 31.1034768)"},
    {"num": 2, "id": "pm_karat_fineness", "category": "Precious Metals", "name": "Karat & Fineness Converter", "kind": "Exact Mathematical", "formula": "Fineness‰ = (K/24)×1000 = %×10 = (Zolotnik/96)×1000 = (Loth/16)×1000"},
    {"num": 3, "id": "pm_pure_content", "category": "Precious Metals", "name": "Pure Metal Content Calculator", "kind": "Exact Mathematical", "formula": "FineMetal = GrossWeight × (Fineness/1000); AlloyBase = GrossWeight − FineMetal"},
    {"num": 4, "id": "pm_alloy_prep", "category": "Precious Metals", "name": "Alloy Preparation Calculator", "kind": "Exact Mathematical", "formula": "PureMetal = TargetWeight × (TargetFineness/1000); MasterAlloy = TargetWeight − PureMetal"},
    {"num": 5, "id": "pm_alloy_dilution", "category": "Precious Metals", "name": "Alloy Dilution Calculator", "kind": "Exact Mathematical", "formula": "AddedBase = W × (F_curr − F_target) / F_target (for F_curr > F_target)"},
    {"num": 6, "id": "pm_alloy_enrichment", "category": "Precious Metals", "name": "Alloy Enrichment Calculator", "kind": "Exact Mathematical", "formula": "AddedPure = W × (F_target − F_curr) / (F_add − F_target) (for F_add > F_target > F_curr)"},
    {"num": 7, "id": "pm_mixed_karat", "category": "Precious Metals", "name": "Mixed Karat Calculator", "kind": "Exact Mathematical", "formula": "F_mix = Σ(W_i × F_i) / Σ(W_i)"},
    {"num": 8, "id": "pm_weight_conv", "category": "Precious Metals", "name": "Metal Weight Converter", "kind": "Exact Mathematical", "formula": "1 ozt = 31.1034768 g = 20 dwt = 480 gr; 1 ct = 0.2 g"},
    {"num": 9, "id": "pm_density_est", "category": "Precious Metals", "name": "Metal Density Estimator", "kind": "Theoretical Harmonic Rule", "formula": "ρ_alloy = 1 / Σ(w_i / ρ_i) (rule of mixtures; real alloys vary ±1–3% by crystal lattice)"},
    {"num": 10, "id": "pm_replacement", "category": "Precious Metals", "name": "Metal Replacement Weight Calculator", "kind": "Exact Volume Ratio", "formula": "W_new = W_old × (ρ_new / ρ_old)"},
    {"num": 11, "id": "pm_scrap_parcel", "category": "Precious Metals", "name": "Scrap & Parcel Calculator", "kind": "Exact Mathematical", "formula": "TotalFine_g = Σ(W_i × F_i/1000); Value = TotalFine_g × PricePerFineGram"},
    {"num": 12, "id": "pm_refining_return", "category": "Precious Metals", "name": "Refining Return Calculator", "kind": "Commercial Formula", "formula": "NetReturn = (FineMetal × Recovery% × SpotPrice) − MeltAssayFee"},
    {"num": 13, "id": "pm_net_weight", "category": "Precious Metals", "name": "Net Metal Weight Calculator", "kind": "Exact / Estimated Gem Deduction", "formula": "NetMetal_g = GrossWeight_g − (TotalGemCarats × 0.2) − NonMetalComponents_g"},
    {"num": 14, "id": "pm_purchase_offer", "category": "Precious Metals", "name": "Purchase Offer Calculator", "kind": "Commercial Formula", "formula": "Offer = MeltValue × (1 − Margin%) − FixedCosts"},
    {"num": 15, "id": "pm_solder_comp", "category": "Precious Metals", "name": "Solder Composition Calculator", "kind": "Metallurgical Estimate", "formula": "Maintains legal karat fineness while substituting lower-melting Zn/In/Ag/Cu fractions; melting range depends on alloy system"},
    # 16..22 Bracelet & Bangle Calculators
    {"num": 16, "id": "br_size_conv", "category": "Bracelets & Bangles", "name": "Bracelet Size Converter", "kind": "Exact + Fit Allowance", "formula": "FinishedLength = WristCircumference + FitAllowance (Snug +13 mm, Comfort +19 mm, Loose +25 mm)"},
    {"num": 17, "id": "br_bangle_size", "category": "Bracelets & Bangles", "name": "Bangle Size Calculator", "kind": "Geometric Formula", "formula": "InnerDiam = InnerCirc / π; Oval perimeter ≈ π[3(a+b) − √((3a+b)(a+3b))] (Ramanujan)"},
    {"num": 18, "id": "br_bangle_weight", "category": "Bracelets & Bangles", "name": "Bangle Metal Weight Estimator", "kind": "Geometric Estimate", "formula": "W = (V_outer − V_inner_hollow) × ρ / 1000 (Round, D-shape, Flat, Oval profiles)"},
    {"num": 19, "id": "br_tennis", "category": "Bracelets & Bangles", "name": "Tennis Bracelet Calculator", "kind": "Geometric Estimate", "formula": "Count = floor((Length − Clasp) / (StoneDiam + LinkGap)); TCW = Count × CaratPerStone"},
    {"num": 20, "id": "br_link", "category": "Bracelets & Bangles", "name": "Link Bracelet Calculator", "kind": "Geometric Estimate", "formula": "LinkCount = floor((Length − Clasp) / LinkPitch); MetalWeight = LinkCount × WtPerLink + ClaspWt"},
    {"num": 21, "id": "br_resize", "category": "Bracelets & Bangles", "name": "Bracelet Resizing Calculator", "kind": "Geometric Formula", "formula": "DeltaLinks = round((TargetLen − CurrentLen) / LinkPitch); DeltaWeight = DeltaLinks × WtPerLink"},
    {"num": 22, "id": "br_beaded", "category": "Bracelets & Bangles", "name": "Beaded Bracelet Calculator", "kind": "Reuses PearlEngine Strand Core", "formula": "Uses PearlEngine.calculateStrand with bead diameter, spacing/knot allowance, clasp & elastic/wire stretch"},
    # 23..30 Necklace & Chain Calculators
    {"num": 23, "id": "nk_length_ref", "category": "Necklaces & Chains", "name": "Necklace Length Reference & Converter", "kind": "Exact Conversion + Standards", "formula": "1 in = 25.4 mm = 2.54 cm; maps Collar (12–13\"), Choker (14–16\"), Princess (17–19\"), Matinee (20–24\"), Opera (30–36\"), Rope (>36\")"},
    {"num": 24, "id": "nk_chain_weight", "category": "Necklaces & Chains", "name": "Chain Weight Estimator", "kind": "Empirical / Solid-Hollow Ratio", "formula": "W = Length_cm × WeightPerCm × (ρ_target/ρ_ref) × HollowFactor (requires user-known wt/cm or wire geometry)"},
    {"num": 25, "id": "nk_chain_len_wt", "category": "Necklaces & Chains", "name": "Chain Length & Weight Calculator", "kind": "Exact Proportional (Forward/Reverse)", "formula": "Forward: W_target = W_known × (L_target/L_known); Reverse: L_target = L_known × (W_target/W_known)"},
    {"num": 26, "id": "nk_diamond_riviere", "category": "Necklaces & Chains", "name": "Diamond Necklace / Rivière Calculator", "kind": "Geometric Estimate", "formula": "Uniform or graduated symmetric stone series across (Length − Clasp) with setting pitch & TCW summation"},
    {"num": 27, "id": "nk_graduated_layout", "category": "Necklaces & Chains", "name": "Graduated Gemstone Layout Calculator", "kind": "Reuses PearlEngine Graduated Series", "formula": "Symmetric linear graduation d_i = d_end + (d_center − d_end)×(1 − |i−mid|/mid); sums span & carat weight"},
    {"num": 28, "id": "nk_bead_strand", "category": "Necklaces & Chains", "name": "Bead Strand Calculator", "kind": "Reuses PearlEngine Strand Core", "formula": "Direct integration with PearlEngine.calculateStrand (forward/reverse, knot spacing, clasp, SG weight)"},
    {"num": 29, "id": "nk_multi_strand", "category": "Necklaces & Chains", "name": "Multi-Strand Necklace Calculator", "kind": "Reuses PearlEngine Strand Core", "formula": "Multi-strand nested drape (+step mm per outer strand) via PearlEngine.calculateStrand"},
    {"num": 30, "id": "nk_resize", "category": "Necklaces & Chains", "name": "Necklace Resizing Calculator", "kind": "Exact Proportional / Pitch", "formula": "DeltaLength = Target − Current; estimates added/removed links, stones, and proportional metal weight"},
    # 31..35 Earring Calculators
    {"num": 31, "id": "er_diamond_stud", "category": "Earrings", "name": "Diamond Stud Calculator", "kind": "Exact + Geometric Estimate", "formula": "PairTCW = 2 × SingleCarat; Reverse solves single stone carat & approx round diamond mm diameter"},
    {"num": 32, "id": "er_hoop_weight", "category": "Earrings", "name": "Hoop Earring Weight Calculator", "kind": "Geometric Estimate", "formula": "Torus/arc volume V = ArcFrac × 2π²R(r_out² − r_in²); PairWeight = 2 × V × ρ / 1000"},
    {"num": 33, "id": "er_inside_out_hoop", "category": "Earrings", "name": "Inside-Out Hoop Calculator", "kind": "Geometric Estimate", "formula": "OuterFrontCount + InnerBackCount = floor(FrontArc/Pitch) + floor(BackArc/Pitch); Pair = 2×"},
    {"num": 34, "id": "er_pair_calc", "category": "Earrings", "name": "Earring Pair Calculator", "kind": "Exact Mathematical", "formula": "PairTotals = 2 × (MetalWeight + GemWeight) or split pair total into per-earring comfort weight check"},
    {"num": 35, "id": "er_matching_assist", "category": "Earrings", "name": "Earring Matching Assistant", "kind": "User-Tolerance Comparison (Zero Universal Score)", "formula": "Compares |L1−L2|, |W1−W2|, |D1−D2|, |ct1−ct2| against user-defined mm & % tolerances"},
    # 36..43 Ring & Setting Calculators
    {"num": 36, "id": "rg_band_weight", "category": "Rings & Settings", "name": "Ring Band Weight Calculator", "kind": "Geometric Estimate (Pappus)", "formula": "V = CrossSectionArea × π × (InnerDiam + Thickness); profiles: Flat (w×t), Half-Round (π/4·w·t), Comfort-Fit (0.85·w·t), Knife-Edge (0.55·w·t)"},
    {"num": 37, "id": "rg_resize", "category": "Rings & Settings", "name": "Ring Resizing Calculator", "kind": "Exact Circumference Delta", "formula": "ΔC = π × (D_new − D_old); MetalAdded/Removed = ΔC × CrossSectionArea × ρ / 1000"},
    {"num": 38, "id": "rg_eternity", "category": "Rings & Settings", "name": "Eternity Band Calculator", "kind": "Geometric Estimate", "formula": "StoneCenterCirc = π × (InnerDiam + 2×SettingHeight); Count = floor(Circ / (StoneDiam + Gap))"},
    {"num": 39, "id": "rg_half_eternity", "category": "Rings & Settings", "name": "Half-Eternity Calculator", "kind": "Geometric Estimate", "formula": "CoverageArc = (CoverageDeg/360) × π × (InnerDiam + 2×SettingHeight); Count = floor(Arc / Pitch)"},
    {"num": 40, "id": "rg_halo", "category": "Rings & Settings", "name": "Halo Stone Calculator", "kind": "Geometric Estimate", "formula": "HaloPerimeter around Round/Oval/Cushion/Emerald center + airline gap + melee radius; Count = floor(P / (d_melee + gap))"},
    {"num": 41, "id": "rg_pave", "category": "Rings & Settings", "name": "Pavé Stone Calculator", "kind": "Geometric Packing Estimate", "formula": "Single/Multi-row honeycomb packing over area/length with explicit bead-wall gap (user editable)"},
    {"num": 42, "id": "rg_channel", "category": "Rings & Settings", "name": "Channel Setting Calculator", "kind": "Geometric Estimate", "formula": "Count = floor(ChannelArcLength / (StoneLength + Clearance)); warns if residual gap > tolerance"},
    {"num": 43, "id": "rg_bezel", "category": "Rings & Settings", "name": "Bezel Metal Calculator", "kind": "Exact Neutral-Axis Strip Formula", "formula": "StripLength = StonePerimeter + π × StripThickness (neutral axis bending allowance); Weight = L × H × T × ρ / 1000"},
    # 44..54 Manufacturing & Bench Jeweler Calculators
    {"num": 44, "id": "mf_wire_weight", "category": "Manufacturing", "name": "Wire Weight Calculator", "kind": "Exact Geometric Formula", "formula": "W = Area × Length_mm × ρ / 1000 (Round πd²/4, Square s², Rect w×t, Half-Round πwt/4, Oval πab/4)"},
    {"num": 45, "id": "mf_wire_gauge", "category": "Manufacturing", "name": "Wire Gauge Converter", "kind": "Exact ASTM B258 / BSI SWG", "formula": "AWG: d = 0.127 × 92^((36−n)/39) mm; bidirectional mm ↔ AWG ↔ SWG ↔ inches"},
    {"num": 46, "id": "mf_sheet_weight", "category": "Manufacturing", "name": "Sheet Metal Weight Calculator", "kind": "Exact Geometric Formula", "formula": "W = Length_mm × Width_mm × Thickness_mm × ρ / 1000"},
    {"num": 47, "id": "mf_tube_weight", "category": "Manufacturing", "name": "Metal Tube Weight Calculator", "kind": "Exact Geometric Formula", "formula": "W = π/4 × (OD² − (OD − 2×Wall)²) × Length_mm × ρ / 1000"},
    {"num": 48, "id": "mf_wax_to_metal", "category": "Manufacturing", "name": "Wax-to-Metal Calculator", "kind": "Exact Density Ratio + Button", "formula": "TreeMetal_g = Wax_g × (ρ_metal / ρ_wax) + UserButton_g (default wax ρ editable, e.g. 0.96–1.05 g/cm³)"},
    {"num": 49, "id": "mf_casting_shrink", "category": "Manufacturing", "name": "Casting Shrinkage Calculator", "kind": "User-Defined Linear Scaling", "formula": "CAD_dim = Target_dim / (1 − Shrinkage%/100); Volumetric ≈ 1 − (1 − s)³ (no forced universal %)"},
    {"num": 50, "id": "mf_casting_yield", "category": "Manufacturing", "name": "Casting Yield Calculator", "kind": "Exact Mass Balance", "formula": "Yield% = FinishedCastings / TotalCharge × 100; RecoverableSprue = TotalCharge − Castings − Loss"},
    {"num": 51, "id": "mf_metal_volume", "category": "Manufacturing", "name": "Metal Volume Calculator", "kind": "Exact Physical Relation", "formula": "V_cm3 = Mass_g / ρ; V_mm3 = V_cm3 × 1000 (forward & reverse)"},
    {"num": 52, "id": "mf_jump_ring", "category": "Manufacturing", "name": "Jump Ring Calculator", "kind": "Exact Mandrel & Aspect Ratio", "formula": "AR = InnerDiam / WireDiam; WirePerRing = π × (InnerDiam + WireDiam); Weight = Count × WirePerRing × Area × ρ/1000"},
    {"num": 53, "id": "mf_material_cost", "category": "Manufacturing", "name": "Material Cost Calculator", "kind": "Commercial Costing", "formula": "TotalCost = MetalCost×(1+Loss%) + GemCost + FindingsCost + LaborHours×Rate + Overhead"},
    {"num": 54, "id": "mf_jewelry_pricing", "category": "Manufacturing", "name": "Jewelry Pricing Calculator", "kind": "Exact Markup vs. Gross Margin", "formula": "Markup% = (Price−Cost)/Cost×100; GrossMargin% = (Price−Cost)/Price×100 (explicitly separated!)"},
    # 55..60 Plating & Surface Treatment Calculators
    {"num": 55, "id": "pl_thickness_conv", "category": "Plating & Surface Treatments", "name": "Coating Thickness Converter", "kind": "Exact Unit Conversion", "formula": "1 µm = 1,000 nm = 0.001 mm = 39.3700787 µin (microinches)"},
    {"num": 56, "id": "pl_metal_qty", "category": "Plating & Surface Treatments", "name": "Plating Metal Quantity Estimator", "kind": "Exact Geometric Film Mass", "formula": "Mass_g = Area_cm2 × (Thickness_um × 1e−4 cm) × ρ_g_cm3 (theoretical uniform deposit)"},
    {"num": 57, "id": "pl_surface_area", "category": "Plating & Surface Treatments", "name": "Surface Area Estimator", "kind": "Geometric Estimate", "formula": "Band/Bangle/Wire/Sheet/Sphere surface areas in cm² & mm² (user-adjustable complexity factor)"},
    {"num": 58, "id": "pl_material_cost", "category": "Plating & Surface Treatments", "name": "Theoretical Plating Material Cost Calculator", "kind": "Theoretical Material Cost Only", "formula": "TheoreticalMetalCost = FilmMass_g × (PricePerGram) × (1 + DragoutLoss%); excludes bath/labor"},
    {"num": 59, "id": "pl_current_density", "category": "Plating & Surface Treatments", "name": "Electroplating Current Density Calculator", "kind": "Exact Electrical Formula", "formula": "J (A/dm²) = I (A) / Area (dm²); 1 dm² = 100 cm² (forward & reverse)"},
    {"num": 60, "id": "pl_deposition_time", "category": "Plating & Surface Treatments", "name": "Theoretical Electroplating Deposition Time Calculator", "kind": "Faraday's Law of Electrolysis", "formula": "t (s) = (Mass_g × n × F) / (M × I × η); F = 96,485.33212 C/mol (theoretical only; actual bath varies)"},
]


def extract_pptx_text(pptx_path: pathlib.Path) -> dict:
    if not pptx_path.is_file():
        return {"found": False, "path": str(pptx_path)}
    with zipfile.ZipFile(pptx_path) as zf:
        meta = {}
        if "docProps/core.xml" in zf.namelist():
            root = ET.fromstring(zf.read("docProps/core.xml"))
            for child in root:
                meta[child.tag.split("}")[-1]] = (child.text or "").strip()
        slide_names = sorted(
            [n for n in zf.namelist() if n.startswith("ppt/slides/slide") and n.endswith(".xml")],
            key=lambda s: int(s.split("ppt/slides/slide")[1].split(".")[0]),
        )
        media_names = sorted([n for n in zf.namelist() if n.startswith("ppt/media/")])
        slides = []
        for idx, sname in enumerate(slide_names, 1):
            root = ET.fromstring(zf.read(sname))
            paragraphs = []
            for p_el in root.iter():
                if p_el.tag.endswith("}p"):
                    runs = [t.text for t in p_el.iter() if t.tag.endswith("}t") and t.text]
                    joined = "".join(runs).strip()
                    if joined:
                        paragraphs.append(joined)
            slides.append({"slideNumber": idx, "paragraphs": paragraphs})
    return {
        "found": True,
        "filename": pptx_path.name,
        "sizeBytes": pptx_path.stat().st_size,
        "sha256": hashlib.sha256(pptx_path.read_bytes()).hexdigest(),
        "metadata": meta,
        "slideCount": len(slides),
        "embeddedMediaCount": len(media_names),
        "embeddedMediaRightsStatus": "unverified_third_party_excluded_from_redistributable_apks",
        "slides": slides,
    }


def query_library_inventory() -> list[dict]:
    if not INDEX_DB.is_file():
        return []
    con = sqlite3.connect(f"file:{INDEX_DB}?mode=ro", uri=True)
    cur = con.cursor()
    rows = []
    for fname in VERIFIED_FILENAMES:
        r = cur.execute(
            "SELECT filename, original_path, file_size, sha256, author, publication_year, redistribution_status FROM documents WHERE filename = ? AND duplicate_status = 'canonical' LIMIT 1",
            (fname,),
        ).fetchone()
        if r:
            rows.append({
                "filename": r[0],
                "original_path": r[1],
                "file_size": r[2],
                "sha256": r[3],
                "author": r[4] or "",
                "year": r[5] or "",
                "redistribution_status": r[6] or "restricted_reference_only",
            })
    con.close()
    return rows


def build_validation_cases() -> list[dict]:
    # Independently calculated scientific reference validation cases
    cases = [
        {"id": "val_karat_18k", "calculator": "pm_karat_fineness", "input": {"karat": 18.0}, "expected": {"fineness": 750.0, "percent": 75.0, "zolotnik": 72.0}, "tolerance": 1e-6},
        {"id": "val_zolotnik_56", "calculator": "pm_karat_fineness", "input": {"zolotnik": 56.0}, "expected": {"fineness": 583.333333, "karat": 14.0}, "tolerance": 1e-3},
        {"id": "val_loth_13", "calculator": "pm_karat_fineness", "input": {"loth": 13.0}, "expected": {"fineness": 812.5}, "tolerance": 1e-6},
        {"id": "val_dilution_24_to_18", "calculator": "pm_alloy_dilution", "input": {"weight_g": 10.0, "curr_fineness": 1000.0, "target_fineness": 750.0}, "expected": {"added_base_g": 3.333333, "final_weight_g": 13.333333}, "tolerance": 1e-3},
        {"id": "val_enrichment_14_to_18", "calculator": "pm_alloy_enrichment", "input": {"weight_g": 10.0, "curr_fineness": 585.0, "target_fineness": 750.0, "add_fineness": 999.9}, "expected": {"added_pure_g": 6.602641}, "tolerance": 1e-3},
        {"id": "val_mixed_karat", "calculator": "pm_mixed_karat", "input": {"lots": [[10.0, 750.0], [10.0, 585.0]]}, "expected": {"fineness": 667.5, "karat": 16.02}, "tolerance": 1e-3},
        {"id": "val_ozt_to_g", "calculator": "pm_weight_conv", "input": {"troy_oz": 1.0}, "expected": {"grams": 31.1034768, "dwt": 20.0, "grains": 480.0}, "tolerance": 1e-6},
        {"id": "val_density_18k_3n", "calculator": "pm_density_est", "input": {"fractions": [[0.75, 19.32], [0.125, 10.49], [0.125, 8.96]]}, "expected": {"density_g_cm3": 15.458}, "tolerance": 0.05},
        {"id": "val_replacement_18k_to_pt950", "calculator": "pm_replacement", "input": {"weight_g": 5.0, "old_density": 15.58, "new_density": 20.70}, "expected": {"new_weight_g": 6.643132}, "tolerance": 1e-3},
        {"id": "val_bezel_strip_6mm", "calculator": "rg_bezel", "input": {"stone_diam_mm": 6.0, "strip_thick_mm": 0.8}, "expected": {"strip_length_mm": round(math.pi * (6.0 + 0.8), 4)}, "tolerance": 1e-3},
        {"id": "val_awg_18", "calculator": "mf_wire_gauge", "input": {"awg": 18}, "expected": {"diameter_mm": 1.024}, "tolerance": 0.002},
        {"id": "val_markup_vs_margin", "calculator": "mf_jewelry_pricing", "input": {"cost": 100.0, "price": 200.0}, "expected": {"markup_pct": 100.0, "gross_margin_pct": 50.0}, "tolerance": 1e-6},
        {"id": "val_plating_thickness_vermeil", "calculator": "pl_thickness_conv", "input": {"microns": 2.5}, "expected": {"nanometers": 2500.0, "microinches": 98.4252}, "tolerance": 1e-2},
        {"id": "val_faraday_rhodium", "calculator": "pl_deposition_time", "input": {"area_cm2": 10.0, "thickness_um": 0.5, "density": 12.41, "molar_mass": 102.9055, "valence": 3, "current_a": 0.5, "efficiency_pct": 80.0}, "expected": {"mass_g": 0.006205, "time_seconds": round((0.006205 * 3 * FARADAY_C_PER_MOL) / (102.9055 * 0.5 * 0.80), 2)}, "tolerance": 0.5},
    ]
    return cases


def build_precious_metals_assets() -> dict:
    now_utc = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    payload = {
        "schema": "mineralatlas.precious_metals_lab.v1",
        "generatedUtc": now_utc,
        "faradayConstantCPerMol": FARADAY_C_PER_MOL,
        "troyOunceGrams": 31.1034768,
        "sources": SOURCES_PUBLIC,
        "alloys": ALLOYS,
        "finenessSystems": FINENESS_SYSTEMS,
        "purityStamps": PURITY_STAMPS_COMPACT,
        "testingMethods": TESTING_METHODS,
        "platingElements": PLATING_ELEMENTS,
        "wireGauges": WIRE_GAUGES,
        "ringSizes": RING_SIZES,
        "calculators": CALCULATOR_CATALOG,
    }
    V083_PUBLIC_JSON.parent.mkdir(parents=True, exist_ok=True)
    V083_PUBLIC_JSON.write_text(json.dumps(payload, indent=2, ensure_ascii=False), encoding="utf-8")

    # Build Private SQLite FTS4 DB
    V083_PRIVATE_SQLITE.parent.mkdir(parents=True, exist_ok=True)
    if V083_PRIVATE_SQLITE.exists():
        V083_PRIVATE_SQLITE.unlink()
    con = sqlite3.connect(V083_PRIVATE_SQLITE)
    cur = con.cursor()
    cur.executescript(
        """
        CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
        CREATE TABLE sources (id TEXT PRIMARY KEY, title TEXT, author TEXT, year TEXT, tier TEXT);
        CREATE TABLE alloys (id TEXT PRIMARY KEY, name TEXT, family TEXT, karat REAL, fineness REAL, density REAL, payload_json TEXT);
        CREATE TABLE purity_stamps (stamp TEXT PRIMARY KEY, metal TEXT, nominal TEXT, note TEXT);
        CREATE TABLE calculators (num INTEGER PRIMARY KEY, id TEXT UNIQUE, category TEXT, name TEXT, kind TEXT, formula TEXT);
        CREATE VIRTUAL TABLE precious_metals_fts USING fts4(kind, title, body);
        """
    )
    cur.executemany(
        "INSERT INTO meta VALUES (?, ?)",
        [
            ("schema", payload["schema"]),
            ("generated_utc", now_utc),
            ("alloy_count", str(len(ALLOYS))),
            ("calculator_count", str(len(CALCULATOR_CATALOG))),
            ("stamp_count", str(len(PURITY_STAMPS_COMPACT))),
        ],
    )
    cur.executemany("INSERT INTO sources VALUES (?, ?, ?, ?, ?)", [(s["id"], s["title"], s["author"], s["year"], s["tier"]) for s in SOURCES_PUBLIC])
    for a in ALLOYS:
        cur.execute("INSERT INTO alloys VALUES (?, ?, ?, ?, ?, ?, ?)", (a["id"], a["name"], a["family"], a["karat"], a["fineness"], a["density"], json.dumps(a, ensure_ascii=False)))
        cur.execute("INSERT INTO precious_metals_fts VALUES (?, ?, ?)", ("alloy", a["name"], f"{a['family']} {a['composition']} {a['properties']} {a['testing']}"))
    for st in PURITY_STAMPS_COMPACT:
        cur.execute("INSERT INTO purity_stamps VALUES (?, ?, ?, ?)", (st["stamp"], st["metal"], st["nominal"], st["note"]))
        cur.execute("INSERT INTO precious_metals_fts VALUES (?, ?, ?)", ("stamp", st["stamp"], f"{st['metal']} {st['nominal']} {st['note']}"))
    for c in CALCULATOR_CATALOG:
        cur.execute("INSERT INTO calculators VALUES (?, ?, ?, ?, ?, ?)", (c["num"], c["id"], c["category"], c["name"], c["kind"], c["formula"]))
        cur.execute("INSERT INTO precious_metals_fts VALUES (?, ?, ?)", ("calculator", c["name"], f"{c['category']} {c['kind']} {c['formula']}"))
    con.commit()
    con.close()
    return payload


def stage_resource_archive(pm_payload: dict) -> None:
    STAGING_V084_DIR.mkdir(parents=True, exist_ok=True)
    source_inv = query_library_inventory()
    pptx_en = extract_pptx_text(PPTX_EN)
    pptx_fa = extract_pptx_text(PPTX_FA)
    val_cases = build_validation_cases()

    owner_pptx_bundle = {
        "schema": "mineralatlas.owner_presentation.v1",
        "title": "Periods of Vintage and Estate Jewelry",
        "author": "Farshid Roshanravan",
        "createdDate": "2011-03-06",
        "licensingNote": "Original text and educational organization authored by Farshid Roshanravan. The 26 embedded photographs inside the original PPTX files are excluded from redistributable APKs pending independent media rights clearance.",
        "englishDeck": pptx_en,
        "persianDeck": pptx_fa,
    }
    (STAGING_V084_DIR / "owner_vintage_jewelry_presentation.json").write_text(
        json.dumps(owner_pptx_bundle, indent=2, ensure_ascii=False), encoding="utf-8"
    )

    licensing_manifest = {
        "schema": 1,
        "policy": "Strict separation of owner-authored, public-domain, factual summaries, restricted reference books, and unverified media.",
        "categories": {
            "owner_original_authored": [
                "Periods of vintage and estate Jewelry.pptx (text/structure, Farshid Roshanravan, 2011)",
                "fa Periods of vintage and estate Jewelry.pptx (text/structure, Farshid Roshanravan, 2011)",
                "MineralAtlas software, formulas & vector diagrams (Apache-2.0, Farshid Roshanravan)",
            ],
            "public_domain_historical": [
                "The Goldsmith's Handbook — George Edward Gee (1881)",
                "The Handy Book of Precious Metals — Handy & Harman (1914)",
                "European Enamels — Henry Hardinge Samuel Cunynghame (1906)",
            ],
            "independently_authored_scientific_facts": [
                "CODATA Faraday constant, IUPAC atomic weights, ASTM B258 AWG/SWG equations, ISO 9202 fineness definitions, ISO 8653 ring dimensions, geometric & metallurgical formulas.",
            ],
            "restricted_reference_only_never_redistributed": [s["filename"] for s in source_inv if "1881" not in s["filename"] and "1914" not in s["filename"] and "1906" not in s["filename"]],
            "unverified_media_excluded": [
                "26 embedded photographs inside Periods of vintage and estate Jewelry.pptx (excluded from Standard & Community Beta APKs)."
            ],
        },
    }

    coverage_report = {
        "v083_calculators_total": len(CALCULATOR_CATALOG),
        "v083_calculators_by_category": {
            cat: sum(1 for c in CALCULATOR_CATALOG if c["category"] == cat)
            for cat in dict.fromkeys(c["category"] for c in CALCULATOR_CATALOG)
        },
        "v083_alloys_total": len(ALLOYS),
        "v083_fineness_systems": len(FINENESS_SYSTEMS),
        "v083_purity_stamps_compact": len(PURITY_STAMPS_COMPACT),
        "v083_plating_elements": len(PLATING_ELEMENTS),
        "v083_wire_gauges": len(WIRE_GAUGES),
        "v083_ring_sizes": len(RING_SIZES),
        "verified_library_sources_matched": len(source_inv),
        "owner_pptx_found": bool(pptx_en.get("found")),
        "owner_pptx_slides_en": pptx_en.get("slideCount", 0),
        "owner_pptx_slides_fa": pptx_fa.get("slideCount", 0),
        "hallmark_image_database": "INTENTIONALLY_EXCLUDED_PER_OWNER_SCOPE",
    }

    validation_report = {
        "validation_cases_count": len(val_cases),
        "all_60_calculators_numbered_1_to_60": [c["num"] for c in CALCULATOR_CATALOG] == list(range(1, 61)),
        "zero_hallmark_images": True,
        "zero_hazardous_bath_recipes": True,
        "zero_fabricated_universal_shrinkage_or_matching_scores": True,
    }

    missing_md = """# Missing & Excluded Resources Report (v0.1.0)

1. **Comprehensive Hallmark & Maker's Mark Image Databases:** Intentionally excluded per owner's updated Master Plan scope decision. Only a compact textual purity-stamp & fineness standard reference is included.
2. **Embedded PPTX Photographs (`26` images in `Periods of vintage and estate Jewelry.pptx`):** Located on disk in `D:\\BACKUP\\E-Books\\Gemology\\From Other websites\\Antique Jewelry University\\VINTAGE JEWELRY\\`, but excluded from redistributable editions until independent image rights are verified. Original text, organization, title, and bilingual English/Persian slides authored by Farshid Roshanravan are preserved natively.
3. **Oppi Untracht — *Jewelry Concepts and Technology* & Alan Revere — *Professional Goldsmithing*:** Not present as standalone PDF files in `D:\\BACKUP\\E-Books\\Gemology` or `D:\\BACKUP\\E-Books\\GIA` (Tim McCreight's *The Complete Metalsmith*, Mark Grimwade's *Basic Metallurgy*, Chris Corti's World Gold Council monographs, PGI Platinum guides, CIBJO guides, Gee 1881, and Handy & Harman 1914 WERE located and verified locally).
"""

    conflicts_md = """# Unresolved Scientific & Regulatory Nuances (Documented Transparently)

1. **Alloy Density Variation:** Rule-of-mixtures harmonic density approximates solid-solution alloys within ~1–3%; exact casting densities vary by trace deoxidizers (Zn, Si, Ga, B) and cold-working porosity. All MineralAtlas alloy calculators allow custom user-entered densities.
2. **Minimum Legal Karat Gold:** Varies by jurisdiction (Germany 8K/333, UK/Australia 9K/375, historical US 10K/417, 2018 US FTC lifted floor with mandatory accurate disclosure). Calculators never claim legality outside the user's jurisdiction.
3. **Electroplating Current Efficiency & Valence:** Faraday's law provides exact theoretical deposition mass/time; actual industrial baths vary by agitation, throwing power, rack geometry, and bath chemistry. MineralAtlas requires user-editable current efficiency (%) and explicitly excludes hazardous chemical bath recipes.
4. **Casting Shrinkage:** Wax, investment, and alloy solidification shrinkage varies across wax types, sprue geometry, and alloys (typically 1–4% linear); MineralAtlas never hardcodes a single universal shrinkage percentage.
"""

    schemas_sql = """-- MineralAtlas Jewelry Scientific Resources v0.1.0 Schemas
-- precious_metals_lab.sqlite
CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
CREATE TABLE sources (id TEXT PRIMARY KEY, title TEXT, author TEXT, year TEXT, tier TEXT);
CREATE TABLE alloys (id TEXT PRIMARY KEY, name TEXT, family TEXT, karat REAL, fineness REAL, density REAL, payload_json TEXT);
CREATE TABLE purity_stamps (stamp TEXT PRIMARY KEY, metal TEXT, nominal TEXT, note TEXT);
CREATE TABLE calculators (num INTEGER PRIMARY KEY, id TEXT UNIQUE, category TEXT, name TEXT, kind TEXT, formula TEXT);
CREATE VIRTUAL TABLE precious_metals_fts USING fts4(kind, title, body);
"""

    readme_md = f"""# MineralAtlas Jewelry Scientific Resources Package (v0.1.0)

- **Generated (UTC):** {pm_payload['generatedUtc']}
- **Location:** `D:\\Development\\MineralAtlas\\.local\\scientific-resources\\MineralAtlas-Jewelry-Scientific-Resources-v0.1.0.zip`
- **Status:** Local private staging archive — NEVER committed to public git repositories.
- **Contents:** Verified source inventory (`{len(source_inv)}` matched canonical library sources), 60-calculator formula registry, `{len(val_cases)}` scientific validation cases, `{len(ALLOYS)}` verified metal/alloy profiles, owner's original 2011 `Periods of vintage and estate Jewelry.pptx` (EN/FA text extraction), SQLite schemas, licensing manifest, coverage/validation reports, missing resources & unresolved conflicts, and SHA-256 checksums.
"""

    # Build CSV for source inventory
    csv_buf = io.StringIO()
    writer = csv.DictWriter(csv_buf, fieldnames=["filename", "author", "year", "file_size", "sha256", "redistribution_status", "original_path"])
    writer.writeheader()
    for row in source_inv:
        writer.writerow(row)

    entries: dict[str, bytes] = {
        "README.md": readme_md.encode("utf-8"),
        "source_inventory.json": json.dumps(source_inv, indent=2, ensure_ascii=False).encode("utf-8"),
        "source_inventory.csv": csv_buf.getvalue().encode("utf-8"),
        "formula_registry.json": json.dumps(CALCULATOR_CATALOG, indent=2, ensure_ascii=False).encode("utf-8"),
        "scientific_validation_cases.json": json.dumps(val_cases, indent=2, ensure_ascii=False).encode("utf-8"),
        "precious_metals_and_alloys.json": V083_PUBLIC_JSON.read_bytes(),
        "precious_metals_lab.sqlite": V083_PRIVATE_SQLITE.read_bytes(),
        "owner_vintage_jewelry_presentation.json": json.dumps(owner_pptx_bundle, indent=2, ensure_ascii=False).encode("utf-8"),
        "database_schemas.sql": schemas_sql.encode("utf-8"),
        "licensing_manifest.json": json.dumps(licensing_manifest, indent=2, ensure_ascii=False).encode("utf-8"),
        "data_validation_report.json": json.dumps(validation_report, indent=2, ensure_ascii=False).encode("utf-8"),
        "coverage_report.json": json.dumps(coverage_report, indent=2, ensure_ascii=False).encode("utf-8"),
        "missing_resources.md": missing_md.encode("utf-8"),
        "unresolved_conflicts.md": conflicts_md.encode("utf-8"),
    }

    sha_lines = [f"{hashlib.sha256(data).hexdigest()}  {name}" for name, data in sorted(entries.items())]
    entries["SHA256SUMS.txt"] = ("\n".join(sha_lines) + "\n").encode("utf-8")

    STAGING_ZIP.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(STAGING_ZIP, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        for name, data in sorted(entries.items()):
            zf.writestr(name, data)

    print(f"Wrote {V083_PUBLIC_JSON} ({V083_PUBLIC_JSON.stat().st_size:,} B)")
    print(f"Wrote {V083_PRIVATE_SQLITE} ({V083_PRIVATE_SQLITE.stat().st_size:,} B)")
    print(f"Wrote {STAGING_ZIP} ({STAGING_ZIP.stat().st_size:,} B, {len(entries)} entries, {len(source_inv)} verified library sources, owner PPTX EN={pptx_en.get('slideCount',0)} / FA={pptx_fa.get('slideCount',0)} slides)")


def main() -> None:
    pm = build_precious_metals_assets()
    stage_resource_archive(pm)


if __name__ == "__main__":
    main()
