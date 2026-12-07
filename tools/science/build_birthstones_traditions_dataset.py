#!/usr/bin/env python3
"""
MineralAtlas — Birthstones, Anniversaries & Gemstone Traditions Dataset Builder (v1.0.0-rc4 Build 45).

Generates:
1. app/src/main/assets/knowledge/birthstones_traditions.json (100% English offline dataset)
2. .local/private-v02/laboratories/birthstones_traditions.sqlite (Private FTS4 search projection)

Sources consulted (read-only from D:\\BACKUP\\E-Books\\Gemology & D:\\BACKUP\\E-Books\\GIA):
- GIA Birthstone Reference & Poster (2018, incl. 2002 Tanzanite & 2016 Spinel updates)
- Manutchehr-Danai, Dictionary of Gems and Gemology (3rd Ed., Springer, 2009, p. 89 Table 1 & origin notes)
- Jewelers of America (JA) / AGTA Official Modern Birthstone & Wedding Anniversary Lists
- UK National Association of Jewellers (NAJ) & Japan National Jewelers Association (2021 Revised List)
- George Frederick Kunz, The Curious Lore of Precious Stones (1913) & The Magic of Jewels and Charms (1915)
- William Thomas & Kate Pavitt, The Book of Talismans, Amulets and Zodiacal Gems (1922)
- William Jones, Finger-Ring Lore: Historical, Legendary, Anecdotal (1877)

Scientific Integrity Guardrail:
Strictly distinguishes modern jewelry industry conventions from historical, regional, and cultural
traditions. Never presents astrological associations, folklore, healing beliefs, or symbolism as
scientifically established physical or medical properties.
"""
from __future__ import annotations

import datetime
import json
import sqlite3
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
PUBLIC_OUT = ROOT / "app" / "src" / "main" / "assets" / "knowledge" / "birthstones_traditions.json"
PRIVATE_OUT = ROOT / ".local" / "private-v02" / "laboratories" / "birthstones_traditions.sqlite"

SOURCES = [
    {"id": "gia_birthstones", "title": "GIA Birthstone Guide & Reference", "author": "Gemological Institute of America (GIA)", "year": "2018–2024", "category": "Industry Convention"},
    {"id": "ja_agta_lists", "title": "Official Modern Birthstone & Wedding Anniversary Gemstone Lists", "author": "Jewelers of America (JA) & AGTA", "year": "1912–2024", "category": "Industry Convention"},
    {"id": "manutchehr_danai_2009", "title": "Dictionary of Gems and Gemology (3rd Ed., p. 89 Birthstone Tables & Origin)", "author": "Mohsen Manutchehr-Danai", "year": "2009", "category": "Gemological Reference"},
    {"id": "naj_uk", "title": "UK Traditional & Modern Birthstone Guide", "author": "National Association of Jewellers (UK)", "year": "2020", "category": "Regional Convention"},
    {"id": "jja_japan_2021", "title": "Revised 29-Gemstone Official Birthstone List", "author": "Japan National Jewelers Association", "year": "2021", "category": "Regional Convention"},
    {"id": "kunz_1913_1915", "title": "The Curious Lore of Precious Stones (1913) & The Magic of Jewels and Charms (1915)", "author": "George Frederick Kunz", "year": "1913–1915", "category": "Historical Folklore"},
    {"id": "pavitt_1922", "title": "The Book of Talismans, Amulets and Zodiacal Gems", "author": "William Thomas Pavitt & Kate Pavitt", "year": "1922", "category": "Historical Folklore"},
    {"id": "jones_1877", "title": "Finger-Ring Lore: Historical, Legendary, Anecdotal", "author": "William Jones", "year": "1877", "category": "Historical Lore"},
]

DISCLAIMER = (
    "Modern birthstone and anniversary tables reflect jewelry trade conventions (JA, AGTA, GIA, NAJ, JJA). "
    "Historical, regional, zodiac, planetary, seasonal, day-of-week, and folklore traditions are documented strictly "
    "as cultural and historical references—never as scientifically established mineralogical, physical, or medical properties."
)

def gem_ref(name: str, gem_id: str, mineral_query: str = "", mohs: str = "", durability: str = "Moderate", color: str = "") -> dict:
    return {
        "name": name,
        "gemEncyclopediaId": gem_id,
        "mineralQuery": mineral_query or name,
        "mohs": mohs,
        "durability": durability,
        "color": color,
    }

MONTH_BIRTHSTONES = [
    {
        "monthNumber": 1, "month": "January", "season": "Winter", "colorTheme": "Deep Red & Wine", "hexAccent": "#8E1B2A",
        "modern": [gem_ref("Garnet", "gem_rhodolite_pyrope_almandine", "Garnet", "6.5–7.5", "Good", "Red, Rhodolite, Tsavorite, Mandarin")],
        "traditional": ["Garnet"],
        "historicalNotes": "Associated with January in 15th-century European lists and the 1870 Tiffany & Co. birthstone poem ('constancy, true friendship, and fidelity').",
        "regionalVariations": {
            "US (JA / AGTA / GIA)": "Garnet (all species: Pyrope, Almandine, Rhodolite, Spessartine, Tsavorite, Demantoid)",
            "UK (NAJ)": "Garnet",
            "Japan (JJA 2021)": "Garnet",
            "Ayurvedic / Tibetan Historical": "Garnet (Ayurvedic); Emerald (Tibetan Mystical historical list)",
        },
        "symbolism": "Historically associated with constancy, safe travel, friendship, and devotion.",
        "careGuidance": "Warm soapy water is safe. Ultrasonic cleaning is generally safe for unfractured garnets (avoid on demantoid or fracture-filled stones); avoid steam.",
        "zodiacOverlap": ["Capricorn", "Aquarius"],
    },
    {
        "monthNumber": 2, "month": "February", "season": "Winter", "colorTheme": "Violet & Royal Purple", "hexAccent": "#6E3B9E",
        "modern": [gem_ref("Amethyst", "gem_amethyst", "Quartz", "7.0", "Good", "Purple, Violet, Siberian Deep Purple")],
        "traditional": ["Amethyst"],
        "historicalNotes": "Derived from Greek 'amethystos' ('not intoxicated'); ancient Greek lore linked its wine-like hue with clarity of mind and sobriety.",
        "regionalVariations": {
            "US (JA / AGTA / GIA)": "Amethyst",
            "UK (NAJ)": "Amethyst",
            "Japan (JJA 2021)": "Amethyst, Chrysoberyl Cat's-Eye",
            "Ayurvedic / Tibetan Historical": "Amethyst (Ayurvedic); Bloodstone (Tibetan Mystical list)",
        },
        "symbolism": "Traditionally linked with sincerity, peace of mind, and royal dignity.",
        "careGuidance": "Warm soapy water; ultrasonic generally safe if untreated. Avoid steam and prolonged strong heat or UV light, which can fade or alter color.",
        "zodiacOverlap": ["Aquarius", "Pisces"],
    },
    {
        "monthNumber": 3, "month": "March", "season": "Spring", "colorTheme": "Sea Blue & Forest Green", "hexAccent": "#2A93A8",
        "modern": [
            gem_ref("Aquamarine", "gem_aquamarine", "Beryl", "7.5–8.0", "High", "Pastel to Deep Sea Blue"),
            gem_ref("Bloodstone (Heliotrope)", "gem_heliotrope_bloodstone", "Quartz", "6.5–7.0", "Good", "Dark Green with Red Iron-Oxide Spots"),
        ],
        "traditional": ["Bloodstone", "Jasper"],
        "historicalNotes": "Bloodstone was the older traditional March stone; Aquamarine was formalized in the 1912 Jewelers of America modern list.",
        "regionalVariations": {
            "US (JA / AGTA / GIA)": "Aquamarine, Bloodstone",
            "UK (NAJ)": "Aquamarine, Bloodstone",
            "Japan (JJA 2021)": "Aquamarine, Coral, Bloodstone, Iolite",
            "Ayurvedic / Tibetan Historical": "Bloodstone (Ayurvedic); Jade (Tibetan Mystical list)",
        },
        "symbolism": "Aquamarine was historically carried by sailors as a symbolic talisman for calm seas; bloodstone was associated with courage in antiquity.",
        "careGuidance": "Aquamarine is well suited to daily wear; warm soapy water is safest (avoid ultrasonic if heavily included). Bloodstone cleans safely with mild soap.",
        "zodiacOverlap": ["Pisces", "Aries"],
    },
    {
        "monthNumber": 4, "month": "April", "season": "Spring", "colorTheme": "Brilliant Colorless & Fancy Hues", "hexAccent": "#7FA6C4",
        "modern": [gem_ref("Diamond", "gem_diamond", "Diamond", "10.0", "Very High", "Colorless (D–Z) & Fancy Colors")],
        "traditional": ["Diamond", "Sapphire (Medieval)"],
        "historicalNotes": "From Greek 'adamas' ('invincible'). Formalized as April's sole modern US birthstone in 1912.",
        "regionalVariations": {
            "US (JA / AGTA / GIA)": "Diamond",
            "UK (NAJ)": "Diamond (Rock Crystal Quartz sometimes cited historically)",
            "Japan (JJA 2021)": "Diamond, Morganite",
            "Ayurvedic / Tibetan Historical": "Diamond (Ayurvedic); Opal (Tibetan Mystical list)",
        },
        "symbolism": "Enduring symbol of strength, clarity, and lasting commitment across centuries of engagement-ring custom.",
        "careGuidance": "Highest scratch hardness (Mohs 10) but has octahedral cleavage—protect sharp corners/girdles from hard impacts. Avoid ultrasonic on fracture-filled diamonds.",
        "zodiacOverlap": ["Aries", "Taurus"],
    },
    {
        "monthNumber": 5, "month": "May", "season": "Spring", "colorTheme": "Lush Verdant Green", "hexAccent": "#1B7A4B",
        "modern": [gem_ref("Emerald", "gem_emerald", "Beryl", "7.5–8.0", "Occasional / Protective Setting", "Vivid Bluish Green to Green")],
        "traditional": ["Emerald", "Agate", "Chrysoprase"],
        "historicalNotes": "Prized in ancient Egypt (Cleopatra's mines at Sikait/Zabara) and Roman scholarship (Pliny the Elder praised its restful green color).",
        "regionalVariations": {
            "US (JA / AGTA / GIA)": "Emerald",
            "UK (NAJ)": "Emerald (Chrysoprase historically noted as alternative)",
            "Japan (JJA 2021)": "Emerald, Jadeite",
            "Ayurvedic / Tibetan Historical": "Agate (Ayurvedic); Sapphire (Tibetan Mystical list)",
        },
        "symbolism": "Historically associated with spring renewal, eloquence, and foresight.",
        "careGuidance": "NEVER use ultrasonic or steam cleaners—most emeralds contain surface-reaching fractures and oil/resin clarity fillers. Clean gently with lukewarm water only.",
        "zodiacOverlap": ["Taurus", "Gemini"],
    },
    {
        "monthNumber": 6, "month": "June", "season": "Summer", "colorTheme": "Lustrous Cream, Iridescent & Color-Change", "hexAccent": "#A58FB8",
        "modern": [
            gem_ref("Pearl", "gem_pearl_ref", "Aragonite", "2.5–4.5", "Delicate / Special Care", "White, Cream, Gold, Peacock, Rose"),
            gem_ref("Alexandrite", "gem_alexandrite", "Chrysoberyl", "8.5", "Very High", "Green in Daylight / Purplish Red in Incandescent"),
            gem_ref("Moonstone", "gem_moonstone", "Orthoclase", "6.0–6.5", "Occasional / Protective Setting", "Colorless to Peach with Blue Adularescence"),
        ],
        "traditional": ["Pearl", "Agate", "Alexandrite"],
        "historicalNotes": "Pearl and Moonstone appeared in the 1912 list; Alexandrite (discovered in Russia's Ural Mountains in the 1830s) was officially added by JA in 1952.",
        "regionalVariations": {
            "US (JA / AGTA / GIA)": "Pearl, Alexandrite, Moonstone",
            "UK (NAJ)": "Pearl, Moonstone, Alexandrite",
            "Japan (JJA 2021)": "Pearl, Moonstone, Alexandrite",
            "Ayurvedic / Tibetan Historical": "Pearl (Ayurvedic); Moonstone (Tibetan Mystical list)",
        },
        "symbolism": "Pearls symbolize purity and wisdom; Moonstone evokes lunar serenity; Alexandrite represents duality and adaptability.",
        "careGuidance": "Pearls are soft organic gems—keep away from perfume, acid, ultrasonic, and steam; wipe with a damp cloth. Alexandrite is tough (Mohs 8.5) and ideal for everyday rings.",
        "zodiacOverlap": ["Gemini", "Cancer"],
    },
    {
        "monthNumber": 7, "month": "July", "season": "Summer", "colorTheme": "Vivid Crimson Red", "hexAccent": "#B51D31",
        "modern": [gem_ref("Ruby", "gem_ruby", "Corundum", "9.0", "Very High", "Vivid Red to Slightly Purplish Red")],
        "traditional": ["Ruby", "Carnelian", "Onyx"],
        "historicalNotes": "Known in ancient Sanskrit texts as 'ratnaraj' ('king of precious stones'); Burmese warrior lore prized Mogok rubies as protective emblems.",
        "regionalVariations": {
            "US (JA / AGTA / GIA)": "Ruby",
            "UK (NAJ)": "Ruby",
            "Japan (JJA 2021)": "Ruby, Sphene",
            "Ayurvedic / Tibetan Historical": "Ruby (Ayurvedic & Tibetan Mystical lists)",
        },
        "symbolism": "Historically linked with passion, vitality, courage, and sovereignty.",
        "careGuidance": "Untreated and standard heat-treated rubies are exceptionally durable (Mohs 9). AVOID ultrasonic/steam/acids on lead-glass-filled or heavily fractured rubies.",
        "zodiacOverlap": ["Cancer", "Leo"],
    },
    {
        "monthNumber": 8, "month": "August", "season": "Summer", "colorTheme": "Olive Green, Vivid Red-Pink & Banded Warmth", "hexAccent": "#6E9A31",
        "modern": [
            gem_ref("Peridot", "gem_peridot", "Olivine", "6.5–7.0", "Moderate", "Yellowish Green to Olive Green"),
            gem_ref("Spinel", "gem_spinel", "Spinel", "8.0", "High", "Red, Pink, Cobalt Blue, Lavender, Gray"),
            gem_ref("Sardonyx", "gem_chalcedony_chrysoprase", "Quartz", "6.5–7.0", "Good", "Reddish Brown & White Banded Chalcedony"),
        ],
        "traditional": ["Sardonyx", "Carnelian", "Peridot"],
        "historicalNotes": "Sardonyx was the original 1912 August stone (with Peridot added in 1952); Spinel—historically confused with ruby in Crown Jewels—was officially added by JA/AGTA in August 2016.",
        "regionalVariations": {
            "US (JA / AGTA / GIA)": "Peridot, Spinel (added 2016), Sardonyx",
            "UK (NAJ)": "Peridot, Spinel, Sardonyx",
            "Japan (JJA 2021)": "Peridot, Sardonyx, Spinel",
            "Ayurvedic / Tibetan Historical": "Sapphire (Ayurvedic); Diamond (Tibetan Mystical list)",
        },
        "symbolism": "Ancient Egyptians called Zabargad Island peridot the 'gem of the sun'; sardonyx signets symbolized eloquence and marital harmony.",
        "careGuidance": "Spinel (Mohs 8) excels in everyday rings. Peridot is sensitive to thermal shock and acids—clean only with warm soapy water, never ultrasonic or steam.",
        "zodiacOverlap": ["Leo", "Virgo"],
    },
    {
        "monthNumber": 9, "month": "September", "season": "Autumn", "colorTheme": "Velvety Royal Blue & Fancy Corundum", "hexAccent": "#1E4B99",
        "modern": [gem_ref("Sapphire", "gem_blue_sapphire", "Corundum", "9.0", "Very High", "Blue, Padparadscha, Pink, Yellow, Teal")],
        "traditional": ["Sapphire", "Lapis Lazuli", "Chrysolite"],
        "historicalNotes": "Before modern mineralogy, ancient 'sapphirus' often referred to Lapis Lazuli; corundum sapphire became the canonical royal and ecclesiastical ring gem.",
        "regionalVariations": {
            "US (JA / AGTA / GIA)": "Sapphire (all corundum colors except red)",
            "UK (NAJ)": "Sapphire (Lapis Lazuli traditional alternative)",
            "Japan (JJA 2021)": "Sapphire, Kunzite",
            "Ayurvedic / Tibetan Historical": "Moonstone (Ayurvedic); Agate (Tibetan Mystical list)",
        },
        "symbolism": "Traditionally associated with wisdom, loyalty, nobility, and sincerity.",
        "careGuidance": "Mohs 9 makes sapphire one of the best everyday engagement and ring gemstones. Avoid ultrasonic on fracture-filled or heavily included stones.",
        "zodiacOverlap": ["Virgo", "Libra"],
    },
    {
        "monthNumber": 10, "month": "October", "season": "Autumn", "colorTheme": "Play-of-Color & Rainbow Spectrum", "hexAccent": "#C96A4B",
        "modern": [
            gem_ref("Opal", "gem_opal", "Opal", "5.5–6.5", "Delicate / Special Care", "Play-of-Color White, Black, Boulder, Fire"),
            gem_ref("Tourmaline", "gem_rubellite", "Tourmaline", "7.0–7.5", "Good", "Pink, Rubellite, Paraíba, Green, Bi-Color"),
        ],
        "traditional": ["Opal", "Beryl", "Tourmaline"],
        "historicalNotes": "Roman scholar Pliny marveled that opal combined the colors of many gems; Tourmaline was officially paired with Opal in the 1952 JA update.",
        "regionalVariations": {
            "US (JA / AGTA / GIA)": "Opal, Tourmaline",
            "UK (NAJ)": "Opal, Tourmaline",
            "Japan (JJA 2021)": "Opal, Tourmaline",
            "Ayurvedic / Tibetan Historical": "Opal (Ayurvedic); Jasper (Tibetan Mystical list)",
        },
        "symbolism": "Opal historically represented hope, creativity, and purity (19th-century unlucky-opal superstition stemmed largely from Walter Scott's 1829 novel 'Anne of Geierstein'). Tourmaline symbolizes artistic diversity.",
        "careGuidance": "NEVER put opal in ultrasonic, steam, or harsh dry heat (risk of crazing/dehydration; hydrophane opals absorb liquids). Clean tourmaline with warm soapy water only.",
        "zodiacOverlap": ["Libra", "Scorpio"],
    },
    {
        "monthNumber": 11, "month": "November", "season": "Autumn", "colorTheme": "Golden Honey, Sherry & Sunset Orange", "hexAccent": "#C88224",
        "modern": [
            gem_ref("Topaz", "gem_imperial_topaz", "Topaz", "8.0", "Moderate (Basal Cleavage)", "Imperial Sherry, Golden, Pink, Blue"),
            gem_ref("Citrine", "gem_citrine_ametrine", "Quartz", "7.0", "Good", "Golden Yellow, Madeira Orange-Brown"),
        ],
        "traditional": ["Topaz", "Citrine"],
        "historicalNotes": "Imperial Topaz (mined in Ouro Preto, Brazil) and golden Citrine share November; historically 'topaz' was also applied to peridot from Topazios Island in the Red Sea.",
        "regionalVariations": {
            "US (JA / AGTA / GIA)": "Topaz, Citrine",
            "UK (NAJ)": "Topaz, Citrine",
            "Japan (JJA 2021)": "Topaz, Citrine",
            "Ayurvedic / Tibetan Historical": "Topaz (Ayurvedic); Pearl (Tibetan Mystical list)",
        },
        "symbolism": "Traditionally linked with warmth, gratitude, friendship, and abundance.",
        "careGuidance": "Topaz has Mohs 8 hardness but perfect basal cleavage—protect from sharp knocks and never steam or ultrasonic clean. Citrine cleans easily in warm soapy water.",
        "zodiacOverlap": ["Scorpio", "Sagittarius"],
    },
    {
        "monthNumber": 12, "month": "December", "season": "Winter", "colorTheme": "Sky Blue, Violet-Blue & Ice Brilliance", "hexAccent": "#1F7EA8",
        "modern": [
            gem_ref("Tanzanite", "gem_tanzanite", "Zoisite", "6.0–7.0", "Occasional / Protective Setting", "Velvety Violet-Blue"),
            gem_ref("Turquoise", "gem_turquoise", "Turquoise", "5.0–6.0", "Delicate / Special Care", "Robin's-Egg Sky Blue to Bluish Green"),
            gem_ref("Zircon", "gem_zircon", "Zircon", "6.0–7.5", "Moderate", "Electric Blue, Colorless, Champagne, Hyacinth"),
            gem_ref("Blue Topaz", "gem_blue_topaz", "Topaz", "8.0", "Moderate (Basal Cleavage)", "Sky, Swiss & London Blue"),
        ],
        "traditional": ["Turquoise", "Lapis Lazuli", "Zircon", "Ruby (Ancient)"],
        "historicalNotes": "Turquoise and Lapis Lazuli stood in the 1912 list; Zircon was added in 1952; Tanzanite (discovered in Merelani, Tanzania in 1967) was added by AGTA/JA in 2002.",
        "regionalVariations": {
            "US (JA / AGTA / GIA)": "Tanzanite, Turquoise, Zircon (Blue Topaz widely recognized trade alternative)",
            "UK (NAJ)": "Turquoise, Tanzanite, Blue Topaz, Zircon",
            "Japan (JJA 2021)": "Turquoise, Lapis Lazuli, Tanzanite, Zircon",
            "Ayurvedic / Tibetan Historical": "Ruby (Ayurvedic); Onyx (Tibetan Mystical list)",
        },
        "symbolism": "Turquoise was treasured in ancient Egypt, Persia (Nishapur), China, and the American Southwest as an emblem of protection and good fortune.",
        "careGuidance": "Keep Tanzanite, Turquoise, and Zircon OUT of ultrasonic and steam cleaners. Turquoise is porous and sensitive to skin oils, cosmetics, and chemicals.",
        "zodiacOverlap": ["Sagittarius", "Capricorn"],
    },
]

WEDDING_ANNIVERSARIES = [
    {"year": 1, "label": "1st Anniversary", "gemstone": "Gold Jewelry / Peridot", "gemEncyclopediaId": "gem_peridot", "preciousMetal": "Gold (14K / 18K)", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Paper", "modernGift": "Clocks / Gold Jewelry", "colorTheme": "Gold / Fresh Green", "notes": "Jewelers of America designates Gold jewelry for the 1st milestone alongside Peridot in some modern lists."},
    {"year": 2, "label": "2nd Anniversary", "gemstone": "Garnet", "gemEncyclopediaId": "gem_rhodolite_pyrope_almandine", "preciousMetal": "Rose or Yellow Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Cotton", "modernGift": "China", "colorTheme": "Deep Red", "notes": "Garnet's rich red and rhodolite tones offer accessible everyday wearability."},
    {"year": 3, "label": "3rd Anniversary", "gemstone": "Pearl", "gemEncyclopediaId": "gem_pearl_ref", "preciousMetal": "Sterling Silver or White Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Leather", "modernGift": "Crystal / Glass", "colorTheme": "Lustrous White & Cream", "notes": "Natural or cultured Akoya, South Sea, Tahitian, or Freshwater pearls."},
    {"year": 4, "label": "4th Anniversary", "gemstone": "Blue Topaz", "gemEncyclopediaId": "gem_blue_topaz", "preciousMetal": "White Gold or Platinum", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Fruit / Flowers", "modernGift": "Appliances / Blue Topaz", "colorTheme": "Sky to London Blue", "notes": "Protect Blue Topaz from sharp knocks due to perfect basal cleavage."},
    {"year": 5, "label": "5th Anniversary", "gemstone": "Sapphire", "gemEncyclopediaId": "gem_blue_sapphire", "preciousMetal": "Silver / White Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Wood", "modernGift": "Silverware", "colorTheme": "Royal Blue & Fancy Corundum", "notes": "First major 5-year gemstone milestone; Mohs 9 sapphire suits eternity bands and heirloom rings."},
    {"year": 6, "label": "6th Anniversary", "gemstone": "Amethyst", "gemEncyclopediaId": "gem_amethyst", "preciousMetal": "White or Yellow Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Candy / Iron", "modernGift": "Wood", "colorTheme": "Violet Purple", "notes": "Rich purple quartz prized for cocktail rings, pendants, and drop earrings."},
    {"year": 7, "label": "7th Anniversary", "gemstone": "Onyx / Yellow Sapphire", "gemEncyclopediaId": "gem_fancy_sapphire", "preciousMetal": "Copper / Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Wool / Copper", "modernGift": "Desk Sets", "colorTheme": "Black Onyx / Golden Yellow", "notes": "Black onyx is classic for signet rings and cufflinks; yellow sapphire offers Mohs 9 durability."},
    {"year": 8, "label": "8th Anniversary", "gemstone": "Tourmaline", "gemEncyclopediaId": "gem_rubellite", "preciousMetal": "Bronze / Rose Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Bronze / Pottery", "modernGift": "Linens / Lace", "colorTheme": "Rubellite Pink, Lagoon Blue & Green", "notes": "Tourmaline's unmatched color palette suits custom pendants and earrings."},
    {"year": 9, "label": "9th Anniversary", "gemstone": "Lapis Lazuli", "gemEncyclopediaId": "gem_lapis_lazuli", "preciousMetal": "Yellow Gold (18K / 22K)", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Pottery / Willow", "modernGift": "Leather", "colorTheme": "Ultramarine Blue with Pyrite Flecks", "notes": "Deep Badakhshan lapis pairs richly with high-karat yellow gold; avoid acids and ultrasonic cleaning."},
    {"year": 10, "label": "10th Anniversary", "gemstone": "Diamond", "gemEncyclopediaId": "gem_diamond", "preciousMetal": "Tin / Aluminum / Platinum or White Gold", "metalCalcQuery": "calc:rg_eternity", "traditionalGift": "Tin / Aluminum", "modernGift": "Diamond Jewelry", "colorTheme": "Brilliant White", "notes": "Popular milestone for diamond eternity bands, tennis bracelets, or diamond stud upgrades."},
    {"year": 11, "label": "11th Anniversary", "gemstone": "Turquoise", "gemEncyclopediaId": "gem_turquoise", "preciousMetal": "Steel / Sterling Silver / Yellow Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Steel", "modernGift": "Fashion Jewelry", "colorTheme": "Robin's-Egg Blue", "notes": "Best worn in pendants, earrings, or protective bezels away from moisture and chemicals."},
    {"year": 12, "label": "12th Anniversary", "gemstone": "Jade", "gemEncyclopediaId": "gem_jadeite", "preciousMetal": "Yellow Gold (18K / 24K)", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Silk / Linen", "modernGift": "Pearls / Colored Gems", "colorTheme": "Imperial Green & Lavender", "notes": "Tough interlocking texture (especially Type A jadeite and nephrite) well suited to bangles and carvings."},
    {"year": 13, "label": "13th Anniversary", "gemstone": "Citrine", "gemEncyclopediaId": "gem_citrine_ametrine", "preciousMetal": "Yellow Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Lace", "modernGift": "Textiles / Furs", "colorTheme": "Golden Amber & Madeira", "notes": "Warm golden quartz durable enough for everyday pendants and earrings."},
    {"year": 14, "label": "14th Anniversary", "gemstone": "Opal", "gemEncyclopediaId": "gem_opal", "preciousMetal": "Gold Jewelry (14K / 18K)", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Ivory (Historically — Replaced by Gold/Opal)", "modernGift": "Gold Jewelry", "colorTheme": "Play-of-Color Iridescence", "notes": "Modern trade replaces historical ivory with Gold Jewelry and Opal; always clean opal gently by hand."},
    {"year": 15, "label": "15th Anniversary", "gemstone": "Ruby", "gemEncyclopediaId": "gem_ruby", "preciousMetal": "Platinum or Yellow Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Crystal", "modernGift": "Watches", "colorTheme": "Crimson Red", "notes": "Major gemstone anniversary celebrating durability (Mohs 9) and timeless luxury."},
    {"year": 16, "label": "16th Anniversary", "gemstone": "Peridot", "gemEncyclopediaId": "gem_peridot", "preciousMetal": "Silver Hollowware / Yellow Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Wax (Historical)", "modernGift": "Silver Hollowware", "colorTheme": "Bright Olive Green", "notes": "Pairs vividly with 18K yellow gold; protect from hard impacts and thermal shock."},
    {"year": 17, "label": "17th Anniversary", "gemstone": "Carnelian / Watch Jewelry", "gemEncyclopediaId": "gem_chalcedony_chrysoprase", "preciousMetal": "Gold or Steel", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Furniture", "modernGift": "Furniture / Watches", "colorTheme": "Warm Terracotta Red-Orange", "notes": "Carnelian chalcedony is a classic intaglio and signet stone."},
    {"year": 18, "label": "18th Anniversary", "gemstone": "Cat's-Eye Chrysoberyl", "gemEncyclopediaId": "gem_cats_eye_chrysoberyl", "preciousMetal": "Yellow Gold or Platinum", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Porcelain", "modernGift": "Porcelain", "colorTheme": "Honey Milk-and-Honey Chatoyancy", "notes": "Mohs 8.5 chrysoberyl offers superb durability with dramatic single-ray chatoyancy."},
    {"year": 19, "label": "19th Anniversary", "gemstone": "Aquamarine", "gemEncyclopediaId": "gem_aquamarine", "preciousMetal": "Bronze / White Gold / Platinum", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Bronze", "modernGift": "Bronze", "colorTheme": "Clear Sea Blue", "notes": "Step-cut emerald-shape aquamarines highlight crisp clarity and serene blue tone."},
    {"year": 20, "label": "20th Anniversary", "gemstone": "Emerald", "gemEncyclopediaId": "gem_emerald", "preciousMetal": "Platinum", "metalCalcQuery": "calc:rg_band_weight", "traditionalGift": "China", "modernGift": "Platinum", "colorTheme": "Emerald Green & Platinum White", "notes": "Classic 20th pairing of Platinum (Pt950) and Emerald; bezel or halo mountings help protect emerald corners."},
    {"year": 25, "label": "25th Anniversary (Silver Jubilee)", "gemstone": "Silver Jubilee / Tsavorite or Diamond", "gemEncyclopediaId": "gem_tsavorite", "preciousMetal": "Sterling Silver (925) / Platinum", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Silver", "modernGift": "Silver", "colorTheme": "Luminous Silver", "notes": "Universally celebrated as the Silver Anniversary across North America, Europe, and the Commonwealth."},
    {"year": 30, "label": "30th Anniversary (Pearl Jubilee)", "gemstone": "Pearl", "gemEncyclopediaId": "gem_pearl_ref", "preciousMetal": "White or Yellow Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Pearl", "modernGift": "Diamond / Pearl", "colorTheme": "Lustrous Pearl White & Gold", "notes": "Signature milestone for fine Akoya, South Sea, or Tahitian strands—use Pearl Laboratory Strand Calculator to size."},
    {"year": 35, "label": "35th Anniversary (Coral / Emerald)", "gemstone": "Emerald / Precious Coral", "gemEncyclopediaId": "gem_emerald", "preciousMetal": "Jade / Yellow Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Coral", "modernGift": "Jade / Emerald", "colorTheme": "Verdant Green & Coral Red", "notes": "JA lists Emerald for the 35th anniversary alongside historical Coral and modern Jade traditions."},
    {"year": 40, "label": "40th Anniversary (Ruby Jubilee)", "gemstone": "Ruby", "gemEncyclopediaId": "gem_ruby", "preciousMetal": "18K Yellow Gold or Platinum", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Ruby", "modernGift": "Ruby", "colorTheme": "Deep Crimson Red", "notes": "Iconic Ruby Anniversary celebrated with fine untreated or heat-treated corundum rubies."},
    {"year": 45, "label": "45th Anniversary (Sapphire Jubilee)", "gemstone": "Sapphire", "gemEncyclopediaId": "gem_blue_sapphire", "preciousMetal": "Platinum or 18K White Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Sapphire", "modernGift": "Sapphire", "colorTheme": "Deep Velvet Blue", "notes": "Classic Sapphire Anniversary honoring blue, Kashmir-inspired, or fancy sapphires."},
    {"year": 50, "label": "50th Anniversary (Golden Jubilee)", "gemstone": "Imperial Topaz / Fancy Yellow Diamond", "gemEncyclopediaId": "gem_imperial_topaz", "preciousMetal": "Gold (18K / 22K / 24K)", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Gold", "modernGift": "Gold", "colorTheme": "Rich Precious Gold", "notes": "Universally honored as the Golden Anniversary; 18K/22K gold chains, cuffs, and yellow diamond jewels lead gift choices."},
    {"year": 55, "label": "55th Anniversary (Emerald Jubilee)", "gemstone": "Alexandrite / Emerald", "gemEncyclopediaId": "gem_alexandrite", "preciousMetal": "Platinum or 18K Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Emerald", "modernGift": "Emerald / Alexandrite", "colorTheme": "Emerald Green & Color-Change", "notes": "JA honors rare color-change Alexandrite for the 55th milestone alongside traditional Emerald."},
    {"year": 60, "label": "60th Anniversary (Diamond Jubilee)", "gemstone": "Diamond", "gemEncyclopediaId": "gem_diamond", "preciousMetal": "Platinum (Pt950) / White Gold", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Diamond", "modernGift": "Diamond", "colorTheme": "Brilliant Diamond White", "notes": "The classic Diamond Jubilee celebrated with heirloom diamonds."},
    {"year": 65, "label": "65th Anniversary (Blue Sapphire)", "gemstone": "Blue Star Sapphire / Blue Spinel", "gemEncyclopediaId": "gem_blue_sapphire", "preciousMetal": "Platinum", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Blue Sapphire", "modernGift": "Blue Sapphire", "colorTheme": "Starlight Blue", "notes": "Star sapphire displays 6-ray asterism from oriented rutile silk needles."},
    {"year": 70, "label": "70th Anniversary (Platinum Jubilee)", "gemstone": "Platinum / Diamond", "gemEncyclopediaId": "gem_diamond", "preciousMetal": "Platinum (Pt950)", "metalCalcQuery": "calc:rg_band_weight", "traditionalGift": "Platinum", "modernGift": "Platinum", "colorTheme": "Pure Platinum White", "notes": "Celebrates Platinum's extraordinary density (20.1–21.4 g/cm³), chemical stability, and lifelong patina."},
    {"year": 75, "label": "75th Anniversary (Diamond & Gold)", "gemstone": "Diamond", "gemEncyclopediaId": "gem_diamond", "preciousMetal": "Gold & Platinum", "metalCalcQuery": "calc:pm_value", "traditionalGift": "Diamond / Gold", "modernGift": "Diamond", "colorTheme": "Diamond & Sovereign Gold", "notes": "The rarest wedding jubilee uniting Diamond and Precious Gold."},
]

ZODIAC_GEMS = [
    {"sign": "Aries", "dates": "March 21 – April 19", "element": "Fire", "traditionalGems": ["Bloodstone", "Diamond"], "modernGems": ["Diamond", "Aquamarine"], "primaryGemId": "gem_diamond", "historicalNote": "Kunz (1913) and Pavitt (1922) record Bloodstone and Diamond as historical zodiacal stones for Aries. Cultural/astrological tradition only—not scientific."},
    {"sign": "Taurus", "dates": "April 20 – May 20", "element": "Earth", "traditionalGems": ["Sapphire", "Emerald"], "modernGems": ["Emerald", "Diamond"], "primaryGemId": "gem_emerald", "historicalNote": "Historical European zodiacal tables pair Taurus with Sapphire and spring Emerald. Cultural/astrological tradition only."},
    {"sign": "Gemini", "dates": "May 21 – June 21", "element": "Air", "traditionalGems": ["Agate", "Pearl"], "modernGems": ["Pearl", "Alexandrite", "Moonstone"], "primaryGemId": "gem_pearl_ref", "historicalNote": "Agate appears across classical zodiacal lists for Gemini alongside modern June pearls and alexandrite. Cultural tradition only."},
    {"sign": "Cancer", "dates": "June 22 – July 22", "element": "Water", "traditionalGems": ["Emerald", "Moonstone"], "modernGems": ["Ruby", "Pearl", "Moonstone"], "primaryGemId": "gem_ruby", "historicalNote": "Historical zodiacal sources connect Cancer with Emerald and lunar Moonstone, overlapping July's Ruby. Cultural tradition only."},
    {"sign": "Leo", "dates": "July 23 – August 22", "element": "Fire", "traditionalGems": ["Onyx", "Sardonyx", "Ruby"], "modernGems": ["Peridot", "Spinel", "Ruby"], "primaryGemId": "gem_peridot", "historicalNote": "Classical lapidaries linked Leo with Onyx, Sardonyx, and solar Ruby/Peridot. Cultural tradition only."},
    {"sign": "Virgo", "dates": "August 23 – September 22", "element": "Earth", "traditionalGems": ["Carnelian", "Sardonyx"], "modernGems": ["Sapphire", "Peridot"], "primaryGemId": "gem_blue_sapphire", "historicalNote": "Carnelian appears in traditional zodiac lists for Virgo, overlapping modern September Sapphire. Cultural tradition only."},
    {"sign": "Libra", "dates": "September 23 – October 22", "element": "Air", "traditionalGems": ["Peridot (Chrysolite)", "Opal"], "modernGems": ["Opal", "Tourmaline", "Sapphire"], "primaryGemId": "gem_opal", "historicalNote": "Kunz documents Chrysolite/Peridot historically for Libra alongside October's Opal and Tourmaline. Cultural tradition only."},
    {"sign": "Scorpio", "dates": "October 23 – November 21", "element": "Water", "traditionalGems": ["Beryl", "Topaz"], "modernGems": ["Topaz", "Citrine", "Tourmaline"], "primaryGemId": "gem_imperial_topaz", "historicalNote": "Historical tables associate Beryl and golden Topaz with Scorpio. Cultural tradition only."},
    {"sign": "Sagittarius", "dates": "November 22 – December 21", "element": "Fire", "traditionalGems": ["Topaz", "Turquoise"], "modernGems": ["Tanzanite", "Turquoise", "Zircon"], "primaryGemId": "gem_turquoise", "historicalNote": "Topaz and Turquoise appear widely in 19th- and 20th-century zodiac lists for Sagittarius. Cultural tradition only."},
    {"sign": "Capricorn", "dates": "December 22 – January 19", "element": "Earth", "traditionalGems": ["Ruby", "Garnet", "Onyx"], "modernGems": ["Garnet", "Tanzanite"], "primaryGemId": "gem_rhodolite_pyrope_almandine", "historicalNote": "Pavitt (1922) lists Ruby and Garnet in historical Capricorn tables. Cultural tradition only."},
    {"sign": "Aquarius", "dates": "January 20 – February 18", "element": "Air", "traditionalGems": ["Garnet", "Amethyst"], "modernGems": ["Amethyst", "Garnet"], "primaryGemId": "gem_amethyst", "historicalNote": "Garnet and February's Amethyst appear across classical and modern Aquarian tables. Cultural tradition only."},
    {"sign": "Pisces", "dates": "February 19 – March 20", "element": "Water", "traditionalGems": ["Amethyst", "Bloodstone"], "modernGems": ["Aquamarine", "Amethyst"], "primaryGemId": "gem_aquamarine", "historicalNote": "Amethyst, Bloodstone, and sea-toned Aquamarine represent traditional Pisces motifs. Cultural tradition only."},
]

SEASONAL_GEMS = [
    {"season": "Spring", "months": "March – May", "traditionalGems": ["Emerald", "Aquamarine", "Diamond", "Bloodstone", "Morganite"], "primaryGemId": "gem_emerald", "historicalSummary": "Historically associated with renewal, clear waters, and fresh green foliage across European lapidaries (Kunz 1913). Cultural tradition only."},
    {"season": "Summer", "months": "June – August", "traditionalGems": ["Ruby", "Peridot", "Pearl", "Alexandrite", "Spinel", "Sunstone"], "primaryGemId": "gem_ruby", "historicalSummary": "Warm solar reds, vivid olive greens, and maritime pearls traditionally represented peak summer vitality. Cultural tradition only."},
    {"season": "Autumn", "months": "September – November", "traditionalGems": ["Sapphire", "Opal", "Tourmaline", "Imperial Topaz", "Citrine", "Amber"], "primaryGemId": "gem_imperial_topaz", "historicalSummary": "Golden honey topaz, fiery opal, rainbow tourmaline, and deep autumn sapphires echo harvest hues. Cultural tradition only."},
    {"season": "Winter", "months": "December – February", "traditionalGems": ["Garnet", "Amethyst", "Turquoise", "Tanzanite", "Zircon", "Blue Topaz"], "primaryGemId": "gem_tanzanite", "historicalSummary": "Ice-blues, violet-blues, and rich wine-red garnets characterize classic winter birthstone palettes. Cultural tradition only."},
]

PLANETARY_TRADITIONS = [
    {"body": "Sun (Surya)", "tradition": "Navaratna (Vedic) & Classical Western", "gemstone": "Ruby", "gemEncyclopediaId": "gem_ruby", "historicalContext": "Central gem of the nine-stone Indian Navaratna ('nine gems') and solar stone in medieval European planetary lapidaries. Cultural/historical tradition only."},
    {"body": "Moon (Chandra)", "tradition": "Navaratna (Vedic) & Classical Western", "gemstone": "Pearl / Moonstone", "gemEncyclopediaId": "gem_pearl_ref", "historicalContext": "Natural pearl represents the Moon in Navaratna settings; adularescent moonstone appears widely in Western lunar lore. Cultural tradition only."},
    {"body": "Mars (Mangala)", "tradition": "Navaratna (Vedic) & Classical Western", "gemstone": "Red Coral / Bloodstone", "gemEncyclopediaId": "gem_coral", "historicalContext": "Mediterranean/Pacific red coral (Moonga) occupies the Mars position in Navaratna; bloodstone/ruby appear in Western planetary tables. Cultural tradition only."},
    {"body": "Mercury (Budha)", "tradition": "Navaratna (Vedic) & Classical Western", "gemstone": "Emerald", "gemEncyclopediaId": "gem_emerald", "historicalContext": "Emerald (Panna) represents Mercury in Jyotisha Navaratna jewelry and appears in Renaissance Hermetic treatises. Cultural tradition only."},
    {"body": "Jupiter (Brihaspati)", "tradition": "Navaratna (Vedic) & Classical Western", "gemstone": "Yellow Sapphire / Topaz", "gemEncyclopediaId": "gem_fancy_sapphire", "historicalContext": "Yellow sapphire (Pukhraj) represents Jupiter in Navaratna; amethyst or topaz appear in some European planetary systems. Cultural tradition only."},
    {"body": "Venus (Shukra)", "tradition": "Navaratna (Vedic) & Classical Western", "gemstone": "Diamond / White Sapphire", "gemEncyclopediaId": "gem_diamond", "historicalContext": "Diamond (Heera) represents Venus in Navaratna; emerald or turquoise appear in classical Western planetary lore. Cultural tradition only."},
    {"body": "Saturn (Shani)", "tradition": "Navaratna (Vedic) & Classical Western", "gemstone": "Blue Sapphire", "gemEncyclopediaId": "gem_blue_sapphire", "historicalContext": "Blue sapphire (Neelam) represents Saturn in Navaratna; onyx or dark garnet also appear in European medieval tables. Cultural tradition only."},
    {"body": "Rahu (Ascending Lunar Node)", "tradition": "Navaratna (Vedic)", "gemstone": "Hessonite Garnet (Gomed) / Zircon", "gemEncyclopediaId": "gem_hessonite", "historicalContext": "Cinnamon-colored hessonite garnet (or occasionally hyacinth zircon, as noted by GIA) represents Rahu in traditional Navaratna jewelry. Cultural tradition only."},
    {"body": "Ketu (Descending Lunar Node)", "tradition": "Navaratna (Vedic)", "gemstone": "Cat's-Eye Chrysoberyl (Lehsunia)", "gemEncyclopediaId": "gem_cats_eye_chrysoberyl", "historicalContext": "Chatoyant chrysoberyl represents Ketu in the nine-stone Navaratna tradition. Cultural tradition only."},
]

DAYS_OF_WEEK = [
    {"day": "Sunday", "planetaryRoot": "Sun", "gemstones": ["Ruby", "Topaz", "Sunstone"], "primaryGemId": "gem_ruby", "historicalNote": "Classical day-of-week birth lists (Kunz 1913; Pavitt 1922) assign solar Ruby or golden Topaz to Sunday. Cultural folklore only."},
    {"day": "Monday", "planetaryRoot": "Moon", "gemstones": ["Pearl", "Moonstone", "Rock Crystal"], "primaryGemId": "gem_pearl_ref", "historicalNote": "Lunar-associated Pearl and Moonstone traditionally mark Monday births. Cultural folklore only."},
    {"day": "Tuesday", "planetaryRoot": "Mars", "gemstones": ["Garnet", "Ruby", "Bloodstone"], "primaryGemId": "gem_rhodolite_pyrope_almandine", "historicalNote": "Warm red Garnet or martial Bloodstone appear in historical Tuesday lists. Cultural folklore only."},
    {"day": "Wednesday", "planetaryRoot": "Mercury", "gemstones": ["Cat's-Eye Chrysoberyl", "Amethyst", "Emerald"], "primaryGemId": "gem_cats_eye_chrysoberyl", "historicalNote": "Historical day-of-week lists cite Cymophane (Cat's-Eye) or Amethyst for Wednesday. Cultural folklore only."},
    {"day": "Thursday", "planetaryRoot": "Jupiter", "gemstones": ["Emerald", "Sapphire", "Yellow Sapphire"], "primaryGemId": "gem_emerald", "historicalNote": "Emerald and Sapphire traditionally represent Thursday in European day-of-week lists. Cultural folklore only."},
    {"day": "Friday", "planetaryRoot": "Venus", "gemstones": ["Topaz", "Diamond", "Emerald"], "primaryGemId": "gem_imperial_topaz", "historicalNote": "Topaz, Diamond, and Emerald appear in Friday traditions linked to Venus. Cultural folklore only."},
    {"day": "Saturday", "planetaryRoot": "Saturn", "gemstones": ["Sapphire", "Turquoise", "Onyx"], "primaryGemId": "gem_blue_sapphire", "historicalNote": "Blue Sapphire and Turquoise are historically paired with Saturday. Cultural folklore only."},
]

HISTORICAL_SYMBOLISM = [
    {"id": "sym_diamond", "gemstone": "Diamond", "gemEncyclopediaId": "gem_diamond", "etymology": "Greek 'adamas' (unconquerable / invincible)", "historicalThemes": "Strength, constancy, marital fidelity", "culturalOrigins": "Ancient India (Golconda), Renaissance Europe (1477 Archduke Maximilian betrothal ring), modern engagement tradition.", "scientificDistinction": "Extreme hardness (Mohs 10) and high refractive index (2.417) arise from covalent sp³ carbon bonding—not supernatural invincibility."},
    {"id": "sym_ruby", "gemstone": "Ruby", "gemEncyclopediaId": "gem_ruby", "etymology": "Latin 'ruber' (red); Sanskrit 'ratnaraj' (king of gems)", "historicalThemes": "Vitality, courage, royalty, passion", "culturalOrigins": "Myanmar (Mogok), Ancient India, Medieval European royal crowns.", "scientificDistinction": "Red color is caused strictly by trace Cr³⁺ substituting for Al³⁺ in corundum (Al₂O₃), with red UV fluorescence when iron is low."},
    {"id": "sym_sapphire", "gemstone": "Sapphire", "gemEncyclopediaId": "gem_blue_sapphire", "etymology": "Greek 'sappheiros' / Hebrew 'sappir' (blue stone)", "historicalThemes": "Wisdom, truth, loyalty, heaven", "culturalOrigins": "Ancient Persia, Sri Lanka (Ratnapura), Kashmir, European ecclesiastical and royal rings.", "scientificDistinction": "Blue color arises from Fe²⁺–Ti⁴⁺ intervalence charge transfer in corundum (Al₂O₃), unrelated to ancient celestial myths."},
    {"id": "sym_emerald", "gemstone": "Emerald", "gemEncyclopediaId": "gem_emerald", "etymology": "Greek 'smaragdos' / Sanskrit 'marakata' (green gem)", "historicalThemes": "Renewal, eloquence, keen sight, spring", "culturalOrigins": "Ancient Egypt (Wadi Sikait), Pre-Columbian Colombia (Muzo), Mughal India.", "scientificDistinction": "Green beryl colored by Cr³⁺ and/or V³⁺; natural crystal growth typically produces Type III inclusions ('jardin') requiring gentle care."},
    {"id": "sym_pearl", "gemstone": "Pearl", "gemEncyclopediaId": "gem_pearl_ref", "etymology": "Latin 'perna' / 'margarita'", "historicalThemes": "Purity, wisdom, lunar grace, maritime fortune", "culturalOrigins": "Persian Gulf (Basra), Sri Lanka (Mannar), China, Japan, Renaissance royal portraits.", "scientificDistinction": "Biogenic calcium carbonate (aragonite platelets + conchiolin); orient/luster stems from light interference across thin nacre layers."},
    {"id": "sym_amethyst", "gemstone": "Amethyst", "gemEncyclopediaId": "gem_amethyst", "etymology": "Greek 'amethystos' (not drunken)", "historicalThemes": "Sobriety, calm judgment, royal dignity", "culturalOrigins": "Ancient Greece (Bacchus myth), medieval bishops' rings, Russian Imperial jewelry.", "scientificDistinction": "Purple quartz (SiO₂) colored by trace iron (Fe³⁺/Fe⁴⁺) and natural gamma irradiation—no physiological effect on alcohol."},
    {"id": "sym_garnet", "gemstone": "Garnet", "gemEncyclopediaId": "gem_rhodolite_pyrope_almandine", "etymology": "Latin 'granatus' (pomegranate seed)", "historicalThemes": "Safe travel, friendship, devotion", "culturalOrigins": "Ancient Egypt, Roman wax-seal signet rings, 19th-century Bohemian garnet jewelry.", "scientificDistinction": "Isometric nesosilicate mineral group spanning diverse chemical end-members (pyrope, almandine, spessartine, grossular, andradite)."},
    {"id": "sym_opal", "gemstone": "Opal", "gemEncyclopediaId": "gem_opal", "etymology": "Sanskrit 'upala' / Latin 'opalus' (precious stone)", "historicalThemes": "Hope, imagination, prophecy (ancient) vs. 19th-century literary superstition", "culturalOrigins": "Ancient Rome, Hungary (Dubník), Australia (Lightning Ridge, Coober Pedy), Ethiopia.", "scientificDistinction": "Play-of-color is pure physical Bragg diffraction of light through ordered microscopic hydrous silica spheres (150–300 nm)."},
    {"id": "sym_turquoise", "gemstone": "Turquoise", "gemEncyclopediaId": "gem_turquoise", "etymology": "Old French 'pierre tourques' (Turkish stone, via Silk Road trade)", "historicalThemes": "Protection, good fortune, sky harmony", "culturalOrigins": "Nishapur (Iran/Persia), Sinai (Egypt), Ancient China, Native American Southwest jewelry.", "scientificDistinction": "Hydrous copper aluminum phosphate (CuAl₆(PO₄)₄(OH)₈·4H₂O); porous structure can absorb oils and shift color chemically over wear."},
    {"id": "sym_jade", "gemstone": "Jade (Jadeite & Nephrite)", "gemEncyclopediaId": "gem_jadeite", "etymology": "Spanish 'piedra de ijada' (loin stone); Chinese 'Yu'", "historicalThemes": "Five Confucian virtues (benevolence, righteousness, wisdom, courage, purity)", "culturalOrigins": "Neolithic & Imperial China (Hotan nephrite, Burmese jadeite), Mesoamerica (Olmec/Maya), Māori pounamu.", "scientificDistinction": "Two distinct minerals—pyroxene jadeite and amphibole nephrite—prized for exceptional toughness from interlocking fibrous/granular crystal textures."},
    {"id": "sym_lapis", "gemstone": "Lapis Lazuli", "gemEncyclopediaId": "gem_lapis_lazuli", "etymology": "Latin 'lapis' (stone) + Persian 'lajward' (blue / Sar-e-Sang)", "historicalThemes": "Night sky, royal authority, truth, sacred art", "culturalOrigins": "Badakhshan (Afghanistan, 6,000+ years), Sumerian Royal Tombs of Ur, Tutankhamun's funerary mask, Renaissance ultramarine pigment.", "scientificDistinction": "Metamorphic rock composed primarily of lazurite with white calcite and golden pyrite—not a single mineral species."},
    {"id": "sym_amber", "gemstone": "Amber", "gemEncyclopediaId": "gem_amber", "etymology": "Arabic 'anbar'; Greek 'elektron' (source of the word 'electricity')", "historicalThemes": "Warmth, solar light, ancient preservation", "culturalOrigins": "Baltic Amber Road, Roman trade, Dominican & Burmese fossilized resins.", "scientificDistinction": "Fossilized tree resin (organic polymer) exhibiting low SG (~1.08) and electrostatic attraction when rubbed—the historical origin of the term electricity."},
    {"id": "sym_aquamarine", "gemstone": "Aquamarine", "gemEncyclopediaId": "gem_aquamarine", "etymology": "Latin 'aqua marina' (seawater)", "historicalThemes": "Safe ocean voyage, serenity, clarity", "culturalOrigins": "Mediterranean maritime lore, Brazil (Santa Maria de Itabira), Art Deco cocktail jewelry.", "scientificDistinction": "Blue iron-bearing variety of beryl (Be₃Al₂Si₆O₁₈); heat treatment commonly removes greenish secondary tones."},
    {"id": "sym_peridot", "gemstone": "Peridot", "gemEncyclopediaId": "gem_peridot", "etymology": "Arabic 'faridat' (gem) / Old French 'peritot'", "historicalThemes": "Solar light, nocturnal radiance ('evening emerald')", "culturalOrigins": "Zabargad Island (Red Sea, 3,500+ years), Baroque cathedral treasuries, San Carlos & Pakistan deposits.", "scientificDistinction": "Gem-quality magnesium-rich olivine ((Mg,Fe)₂SiO₄) colored intrinsically (idiochromatic) by Fe²⁺; occasional extraterrestrial occurrence in pallasite meteorites."},
    {"id": "sym_spinel", "gemstone": "Spinel", "gemEncyclopediaId": "gem_spinel", "etymology": "Latin 'spina' (thorn, referencing sharp octahedral crystals)", "historicalThemes": "Historic 'Balas Ruby' of Crown Jewels, courage, renewal", "culturalOrigins": "Badakhshan, Mogok, Mahenge, British Crown Jewels ('Black Prince's Ruby' and 'Timur Ruby' are actually red spinels).", "scientificDistinction": "Singly refractive cubic magnesium aluminum oxide (MgAl₂O₄, Mohs 8)—distinct mineral species from trigonal corundum ruby."},
    {"id": "sym_alexandrite", "gemstone": "Alexandrite", "gemEncyclopediaId": "gem_alexandrite", "etymology": "Named for Tsar Alexander II of Russia (Ural Mountains, 1830s)", "historicalThemes": "Imperial contrast ('emerald by day, ruby by night'), adaptability", "culturalOrigins": "Russian Ural Mountains, Sri Lanka, Brazil, East Africa.", "scientificDistinction": "Color-change chrysoberyl (BeAl₂O₄) where Cr³⁺ creates balanced green and red transmission windows that shift under daylight vs. incandescent spectra."},
]

CULTURAL_TRADITIONS = [
    {"id": "trad_hoshen", "title": "The Breastplate of Aaron (Hoshen) & Twelve Stones", "regionPeriod": "Ancient Near East (Exodus 28; Josephus 1st c. CE; St. Jerome 5th c. CE)", "summary": "Both historian Flavius Josephus (1st century CE) and St. Jerome (5th century CE) connected the twelve gems of the High Priest's breastplate to the twelve months and twelve signs of the zodiac—widely cited by George F. Kunz and Manutchehr-Danai as the earliest literary root of Western birthstone traditions.", "linkedGems": ["gem_ruby", "gem_emerald", "gem_blue_sapphire", "gem_amethyst"]},
    {"id": "trad_polish_rotation", "title": "15th–18th Century Polish Monthly Birthstone Rotation", "regionPeriod": "Poland & Central Europe (c. 15th–18th centuries)", "summary": "The custom of wearing birthstones by calendar month gained widespread popularity in Poland; historically, wearers aimed to collect all twelve stones and rotate them each month rather than wearing only their birth month's gem.", "linkedGems": ["gem_rhodolite_pyrope_almandine", "gem_amethyst", "gem_diamond", "gem_ruby"]},
    {"id": "trad_tiffany_1870", "title": "Tiffany & Co. 1870 Gregorian Birthstone Verses", "regionPeriod": "New York, USA (1870)", "summary": "In 1870, Tiffany & Co. published a pamphlet of traditional rhymes ('of unknown author') pairing each calendar month with a birthstone and poetic sentiment, cementing English-speaking awareness of traditional birthstones.", "linkedGems": ["gem_rhodolite_pyrope_almandine", "gem_pearl_ref", "gem_opal", "gem_turquoise"]},
    {"id": "trad_ja_1912", "title": "1912 Standardization of the Modern Birthstone List", "regionPeriod": "Kansas City, USA (1912, updated 1952, 2002, 2016)", "summary": "The American National Association of Jewelers (predecessor to Jewelers of America) formally standardized the modern US birthstone list in 1912 to harmonize regional differences, later adding Alexandrite/Citrine/Tourmaline/Zircon (1952), Tanzanite (2002), and Spinel (2016).", "linkedGems": ["gem_tanzanite", "gem_spinel", "gem_alexandrite", "gem_aquamarine"]},
    {"id": "trad_navaratna", "title": "Vedic Navaratna ('Nine Gems') Tradition", "regionPeriod": "South & Southeast Asia (Ancient to Contemporary)", "summary": "Traditional Indian, Thai, and Sri Lankan courtly and devotional jewelry mounting nine specific gems (Ruby, Pearl, Red Coral, Emerald, Yellow Sapphire, Diamond, Blue Sapphire, Hessonite, Cat's-Eye Chrysoberyl) arranged around a central ruby symbolizing the nine celestial bodies of classical Jyotisha astronomy/astrology.", "linkedGems": ["gem_ruby", "gem_pearl_ref", "gem_coral", "gem_emerald", "gem_hessonite", "gem_cats_eye_chrysoberyl"]},
    {"id": "trad_victorian_acrostic", "title": "Georgian & Victorian Acrostic Jewelry (REGARD / DEAREST)", "regionPeriod": "Britain & France (c. 1790–1890)", "summary": "Sentimental rings and brooches spelled hidden messages using the first letters of gemstones—such as R-E-G-A-R-D (Ruby, Emerald, Garnet, Amethyst, Ruby, Diamond) and D-E-A-R-E-S-T (Diamond, Emerald, Amethyst, Ruby, Emerald, Sapphire, Topaz). Popularized by Parisian jeweler Jean-Baptiste Mellerio and embraced by Queen Victoria.", "linkedGems": ["gem_ruby", "gem_emerald", "gem_rhodolite_pyrope_almandine", "gem_amethyst", "gem_diamond"]},
    {"id": "trad_persian_turquoise", "title": "Persian Turquoise (Firoozeh) & Inscribed Carnelian", "regionPeriod": "Iran / Persia (2,000+ years)", "summary": "Nishapur in northeastern Iran has supplied prized robin's-egg blue turquoise for millennia, adorning royal regalia, architectural calligraphy, and rings alongside finely engraved carnelian (aqiq) signets.", "linkedGems": ["gem_turquoise", "gem_chalcedony_chrysoprase"]},
    {"id": "trad_chinese_jade", "title": "Chinese Imperial Jade (Yu) & Five Virtues", "regionPeriod": "China (Neolithic Hongshan/Liangzhu through Qing Dynasty)", "summary": "Confucian texts equated jade's smoothness, toughness, translucency, and chime with moral virtues; imperial court craftsmen elevated Hotan nephrite and later Burmese Imperial jadeite into supreme emblems of cultural heritage.", "linkedGems": ["gem_jadeite", "gem_nephrite"]},
    {"id": "trad_egyptian_amulets", "title": "Ancient Egyptian Turquoise, Lapis & Carnelian Inlays", "regionPeriod": "Ancient Egypt (Old Kingdom – Ptolemaic Era)", "summary": "Egyptian royal goldsmiths paired Sinai turquoise, Badakhshan lapis lazuli, and red carnelian in cloisonné pectorals, scarabs, and funerary collars symbolizing sky, solar rebirth, and royal continuity.", "linkedGems": ["gem_turquoise", "gem_lapis_lazuli", "gem_chalcedony_chrysoprase"]},
    {"id": "trad_medieval_lapidaries", "title": "Medieval European Lapidaries (Marbode of Rennes, 11th c.)", "regionPeriod": "Medieval Europe (11th–15th centuries)", "summary": "Poetic treatises such as Bishop Marbode's 'De Lapidibus' compiled Greco-Roman and Near Eastern gemstone lore on sixty stones. Modern historians study lapidaries to trace historic nomenclature (e.g., why medieval 'sapphirus' often meant lapis lazuli).", "linkedGems": ["gem_lapis_lazuli", "gem_amethyst", "gem_diamond"]},
    {"id": "trad_uk_japan_regional", "title": "Regional Trade Harmonization (UK NAJ & Japan 2021 Expansion)", "regionPeriod": "United Kingdom & Japan (20th–21st centuries)", "summary": "Birthstone conventions are not globally identical: the UK NAJ recognizes traditional alternatives like Lapis Lazuli and Chrysoprase, while Japan's National Jewelers Association expanded its official list to 29 gems in December 2021 (adding Morganite, Kunzite, Sphene, Iolite, Chrysoberyl Cat's-Eye, Jadeite, and Coral).", "linkedGems": ["gem_morganite", "gem_kunzite", "gem_sphene", "gem_iolite"]},
    {"id": "trad_wedding_jubilees", "title": "Evolution of Wedding Anniversary Gem & Metal Lists", "regionPeriod": "Germany, Britain & United States (18th–21st centuries)", "summary": "Early Germanic customs celebrated Silver (25th) and Gold (50th) wreathed jubilees; 19th-century Victorian etiquette books added Paper, Wood, Tin, and Diamond (60th), and the 1937 American National Retail Jewelers Association / modern Jewelers of America lists formalized yearly gemstone and precious-metal gifts.", "linkedGems": ["gem_diamond", "gem_ruby", "gem_blue_sapphire", "gem_pearl_ref"]},
]

GIFT_OCCASIONS = [
    {"id": "occ_birthday", "occasion": "Birthday", "summary": "Personalize by birth month (Modern JA/GIA or Regional alternative), zodiac tradition, or favorite color.", "recommendedGems": ["Garnet", "Amethyst", "Aquamarine", "Diamond", "Emerald", "Alexandrite", "Ruby", "Spinel", "Sapphire", "Tourmaline", "Imperial Topaz", "Tanzanite"], "recommendedMetals": ["14K Gold", "18K Gold", "Platinum", "Sterling Silver"], "suggestedStyles": ["Solitaire Pendant", "Birthstone Stackable Ring", "Stud Earrings", "Tennis Bracelet"]},
    {"id": "occ_anniversary", "occasion": "Wedding Anniversary", "summary": "Match the exact milestone year's gemstone and precious metal (e.g., 5th Sapphire, 10th Diamond, 20th Emerald/Platinum, 25th Silver, 30th Pearl, 40th Ruby, 50th Gold).", "recommendedGems": ["Diamond", "Sapphire", "Emerald", "Ruby", "Pearl", "Alexandrite", "Imperial Topaz"], "recommendedMetals": ["18K Gold", "Platinum (Pt950)", "Sterling Silver (925)"], "suggestedStyles": ["Eternity Band", "Half-Eternity Ring", "Rivière Necklace", "Diamond Studs", "Pearl Strand"]},
    {"id": "occ_engagement", "occasion": "Engagement / Proposal", "summary": "Prioritize daily durability (Mohs 8–10, strong toughness): Diamond, Sapphire, Ruby, Alexandrite, and Spinel excel in everyday rings.", "recommendedGems": ["Diamond", "Sapphire", "Ruby", "Alexandrite", "Spinel"], "recommendedMetals": ["Platinum (Pt950)", "18K Yellow Gold", "18K White Gold", "14K Rose Gold"], "suggestedStyles": ["Solitaire Ring", "Three-Stone Trilogy", "Halo Ring", "Toi et Moi", "Bezel-Set Band"]},
    {"id": "occ_new_baby", "occasion": "New Baby / Push Present", "summary": "Honor the baby's birth month in snag-free protective settings (bezel pendants, flush-set bands, or stackable birthstone eternity rings).", "recommendedGems": ["Diamond", "Sapphire", "Ruby", "Aquamarine", "Spinel", "Garnet", "Amethyst"], "recommendedMetals": ["14K Gold", "18K Gold", "Platinum"], "suggestedStyles": ["Bezel-Set Pendant", "Mother's Stackable Ring", "Flush-Set Band", "Huggie Hoops"]},
    {"id": "occ_graduation", "occasion": "Graduation & Career Milestone", "summary": "Classic lifelong pieces—diamond or pearl studs, signet rings, fine gold chains, or minimalist gemstone pendants.", "recommendedGems": ["Diamond", "Pearl", "Sapphire", "Garnet", "Aquamarine"], "recommendedMetals": ["14K Yellow Gold", "18K Gold", "Sterling Silver"], "suggestedStyles": ["Stud Earrings", "Signet Ring", "Box/Cable Chain Pendant", "Pearl Strand"]},
    {"id": "occ_everyday", "occasion": "Everyday Wear Gift", "summary": "Select high-durability stones (Mohs ≥ 7.5 without fragile cleavage) and sturdy settings (bezel, low-profile prong, or channel).", "recommendedGems": ["Diamond", "Sapphire", "Ruby", "Spinel", "Alexandrite", "Aquamarine", "Garnet", "Citrine"], "recommendedMetals": ["14K Gold", "Platinum (Pt950)", "18K Gold"], "suggestedStyles": ["Bezel Solitaire Pendant", "Stud Earrings", "Huggie Hoops", "Signet / Channel Band"]},
    {"id": "occ_statement", "occasion": "Special Occasion / Collector Piece", "summary": "Occasional-wear pendants, brooches, and cocktail rings unlock rarer or more delicate collector gems like Opal, Tanzanite, Emerald, Paraiba, and Moonstone.", "recommendedGems": ["Opal", "Tanzanite", "Emerald", "Tourmaline", "Moonstone", "Imperial Topaz", "Cat's-Eye Chrysoberyl"], "recommendedMetals": ["18K Yellow Gold", "Platinum (Pt950)", "18K Rose Gold"], "suggestedStyles": ["Cocktail Ring", "Lavalier Pendant", "Drop Earrings", "Art Deco Brooch"]},
]


def build_datasets() -> None:
    now_utc = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    payload = {
        "schema": "mineralatlas.birthstones_traditions.v1",
        "generatedUtc": now_utc,
        "disclaimer": DISCLAIMER,
        "sources": SOURCES,
        "monthBirthstones": MONTH_BIRTHSTONES,
        "weddingAnniversaries": WEDDING_ANNIVERSARIES,
        "zodiacGems": ZODIAC_GEMS,
        "seasonalGems": SEASONAL_GEMS,
        "planetaryTraditions": PLANETARY_TRADITIONS,
        "daysOfWeek": DAYS_OF_WEEK,
        "historicalSymbolism": HISTORICAL_SYMBOLISM,
        "culturalTraditions": CULTURAL_TRADITIONS,
        "giftOccasions": GIFT_OCCASIONS,
        "counts": {
            "months": len(MONTH_BIRTHSTONES),
            "anniversaries": len(WEDDING_ANNIVERSARIES),
            "zodiacSigns": len(ZODIAC_GEMS),
            "seasons": len(SEASONAL_GEMS),
            "planetaryTraditions": len(PLANETARY_TRADITIONS),
            "daysOfWeek": len(DAYS_OF_WEEK),
            "historicalSymbolism": len(HISTORICAL_SYMBOLISM),
            "culturalTraditions": len(CULTURAL_TRADITIONS),
            "giftOccasions": len(GIFT_OCCASIONS),
            "sources": len(SOURCES),
        },
    }

    PUBLIC_OUT.parent.mkdir(parents=True, exist_ok=True)
    PUBLIC_OUT.write_text(json.dumps(payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    # Build Private FTS4 SQLite projection
    PRIVATE_OUT.parent.mkdir(parents=True, exist_ok=True)
    if PRIVATE_OUT.exists():
        PRIVATE_OUT.unlink()
    con = sqlite3.connect(PRIVATE_OUT)
    try:
        cur = con.cursor()
        cur.executescript(
            """
            CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
            CREATE TABLE sources (id TEXT PRIMARY KEY, title TEXT, author TEXT, year TEXT, category TEXT);
            CREATE TABLE birthstones (month_number INTEGER PRIMARY KEY, month TEXT, payload_json TEXT);
            CREATE TABLE anniversaries (year INTEGER PRIMARY KEY, label TEXT, gemstone TEXT, precious_metal TEXT, payload_json TEXT);
            CREATE TABLE traditions (id TEXT PRIMARY KEY, kind TEXT, title TEXT, payload_json TEXT);
            CREATE VIRTUAL TABLE birthstones_fts USING fts4(kind, title, body);
            """
        )
        for k, v in payload["counts"].items():
            cur.execute("INSERT INTO meta VALUES (?, ?)", (k, str(v)))
        cur.execute("INSERT INTO meta VALUES ('schema', ?)", (payload["schema"],))
        cur.executemany(
            "INSERT INTO sources VALUES (?, ?, ?, ?, ?)",
            [(s["id"], s["title"], s["author"], s["year"], s["category"]) for s in SOURCES],
        )
        for m in MONTH_BIRTHSTONES:
            cur.execute("INSERT INTO birthstones VALUES (?, ?, ?)", (m["monthNumber"], m["month"], json.dumps(m, ensure_ascii=False)))
            gems = " ".join(g["name"] for g in m["modern"]) + " " + " ".join(m["traditional"])
            cur.execute("INSERT INTO birthstones_fts VALUES (?, ?, ?)", ("birthstone", m["month"], f"{gems} {m['historicalNotes']} {m['symbolism']}"))
        for a in WEDDING_ANNIVERSARIES:
            cur.execute("INSERT INTO anniversaries VALUES (?, ?, ?, ?, ?)", (a["year"], a["label"], a["gemstone"], a["preciousMetal"], json.dumps(a, ensure_ascii=False)))
            cur.execute("INSERT INTO birthstones_fts VALUES (?, ?, ?)", ("anniversary", a["label"], f"{a['gemstone']} {a['preciousMetal']} {a['traditionalGift']} {a['modernGift']} {a['notes']}"))
        for z in ZODIAC_GEMS:
            cur.execute("INSERT INTO traditions VALUES (?, ?, ?, ?)", (f"zodiac_{z['sign'].lower()}", "zodiac", z["sign"], json.dumps(z, ensure_ascii=False)))
            cur.execute("INSERT INTO birthstones_fts VALUES (?, ?, ?)", ("zodiac", z["sign"], f"{z['dates']} {' '.join(z['traditionalGems'] + z['modernGems'])} {z['historicalNote']}"))
        for p in PLANETARY_TRADITIONS:
            pid = f"planet_{p['body'].split()[0].lower()}"
            cur.execute("INSERT INTO traditions VALUES (?, ?, ?, ?)", (pid, "planetary", p["body"], json.dumps(p, ensure_ascii=False)))
            cur.execute("INSERT INTO birthstones_fts VALUES (?, ?, ?)", ("planetary", p["body"], f"{p['gemstone']} {p['tradition']} {p['historicalContext']}"))
        for c in CULTURAL_TRADITIONS:
            cur.execute("INSERT INTO traditions VALUES (?, ?, ?, ?)", (c["id"], "cultural", c["title"], json.dumps(c, ensure_ascii=False)))
            cur.execute("INSERT INTO birthstones_fts VALUES (?, ?, ?)", ("cultural", c["title"], f"{c['regionPeriod']} {c['summary']}"))
        con.commit()
    finally:
        con.close()

    print(f"Wrote {PUBLIC_OUT} ({PUBLIC_OUT.stat().st_size:,} B): {payload['counts']}")
    print(f"Wrote {PRIVATE_OUT} ({PRIVATE_OUT.stat().st_size:,} B) with FTS4 index.")


if __name__ == "__main__":
    build_datasets()
