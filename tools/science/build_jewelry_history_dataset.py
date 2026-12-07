#!/usr/bin/env python3
"""
Deterministic builder for MineralAtlas v0.7.3 Jewelry History Atlas & Historical Diamond Cut Evolution.

Sources (strictly redistribution-cleared for Standard & Community Beta JSON + Private SQLite):
  1. Farshid Roshanravan, "The Enduring Allure: A Master Timeline of Jewelry Through the Ages"
     (https://github.com/roshanravan/jewelry-history-timeline — owner-authored original resource)
  2. Verified US public-domain pre-1930 historical classics in local read-only Gills archive:
     - H. Clifford Smith, "Jewellery" (1908)
     - Joan Evans, "English Jewellery from the Fifth Century A.D. to 1800" (1921)
     - F. H. Marshall, "Catalogue of the Jewellery, Greek, Etruscan, and Roman, in the British Museum" (1911)
     - O. M. Dalton, "Catalogue of the Finger Rings: Early Christian, Byzantine, Teutonic, Mediaeval" (1912)
     - Augusto Castellani, "Gems: Notes and Extracts" (1871)
     - Mark Campbell, "Self-Instructor in the Art of Hair Work" (1867)
     - C. J. Jackson, "English Goldsmiths and Their Marks" (1905)
     - H. H. S. Cunynghame, "European Enamels" (1906)
     - Marcel Tolkowsky, "Diamond Design" (1919)

Preserves overlapping dates, regional variations, revivals, and distinctions between political eras,
artistic movements, revival styles, and non-Western parallel traditions. Never fabricates unverified facts.
"""

from __future__ import annotations

import argparse
import datetime
import json
import pathlib
import re
import sqlite3
from typing import Any


SOURCES = [
    {
        "id": "roshanravan_jht",
        "title": "The Enduring Allure: A Master Timeline of Jewelry Through the Ages",
        "author": "Farshid Roshanravan",
        "year": "2025",
        "tier": "owner_original",
        "license": "Original educational publication by Farshid Roshanravan (owner-authorized for MineralAtlas)",
    },
    {
        "id": "clifford_smith_1908",
        "title": "Jewellery",
        "author": "H. Clifford Smith",
        "year": "1908",
        "tier": "public_domain_classic",
        "license": "US Public Domain (Pre-1930)",
    },
    {
        "id": "evans_1921",
        "title": "English Jewellery from the Fifth Century A.D. to 1800",
        "author": "Joan Evans",
        "year": "1921",
        "tier": "public_domain_classic",
        "license": "US Public Domain (Pre-1930)",
    },
    {
        "id": "marshall_1911",
        "title": "Catalogue of the Jewellery, Greek, Etruscan, and Roman, in the British Museum",
        "author": "F. H. Marshall",
        "year": "1911",
        "tier": "public_domain_classic",
        "license": "US Public Domain (Pre-1930)",
    },
    {
        "id": "dalton_1912",
        "title": "Catalogue of the Finger Rings: Early Christian, Byzantine, Teutonic, Mediaeval",
        "author": "O. M. Dalton",
        "year": "1912",
        "tier": "public_domain_classic",
        "license": "US Public Domain (Pre-1930)",
    },
    {
        "id": "castellani_1871",
        "title": "Gems: Notes and Extracts",
        "author": "Augusto Castellani",
        "year": "1871",
        "tier": "public_domain_classic",
        "license": "US Public Domain (Pre-1930)",
    },
    {
        "id": "campbell_1867",
        "title": "Self-Instructor in the Art of Hair Work",
        "author": "Mark Campbell",
        "year": "1867",
        "tier": "public_domain_classic",
        "license": "US Public Domain (Pre-1930)",
    },
    {
        "id": "jackson_1905",
        "title": "English Goldsmiths and Their Marks",
        "author": "Charles James Jackson",
        "year": "1905",
        "tier": "public_domain_classic",
        "license": "US Public Domain (Pre-1930)",
    },
    {
        "id": "cunynghame_1906",
        "title": "European Enamels",
        "author": "Henry Hardinge Samuel Cunynghame",
        "year": "1906",
        "tier": "public_domain_classic",
        "license": "US Public Domain (Pre-1930)",
    },
    {
        "id": "tolkowsky_1919",
        "title": "Diamond Design: A Study of the Reflection and Refraction of Light in a Diamond",
        "author": "Marcel Tolkowsky",
        "year": "1919",
        "tier": "public_domain_classic",
        "license": "US Public Domain (Pre-1930)",
    },
]

# Authoritative structured enrichment overlays for periods (keyed by substring match on normalized name)
PERIOD_ENRICHMENTS: dict[str, dict[str, Any]] = {
    "ancient_egypt": {
        "metals": ["High-karat gold", "Electrum", "Silver (rarer than gold in Early Egypt)"],
        "gemstones": ["Lapis lazuli", "Carnelian", "Turquoise", "Faience", "Amethyst", "Feldspar"],
        "diamondCuts": [],
        "settings": ["Cloisonné cell inlay", "Sheet-gold bezel"],
        "manufacturing": ["Hammered gold sheet", "Chasing", "Soldering", "Cold inlay"],
        "enameling": ["Cloisonné stone/glass paste inlay (precursor to true vitreous enamel)"],
        "motifs": ["Scarab", "Lotus", "Falcon (Horus)", "Eye of Horus (Wedjat)", "Cartouche", "Uraeus"],
        "forms": ["Usekh broad collar", "Pectoral", "Signet ring", "Amuletic bracelet", "Diadem"],
        "hallmarking": "No standardized hallmarking; royal cartouches and temple inscriptions denote patronage.",
        "authentication": "Examine alloy purity, hand-beaten sheet seams, tool marks, and ancient glass/stone patina; distinguish sharply from 19th-c. and 1920s Egyptian Revival.",
        "reproductions": "1800s Napoleonic revival, 1870s Suez revival, 1922 Tutankhamun Art Deco Egyptian Revival, and modern tourist casts.",
        "overlaps": ["Mesopotamia & Levant", "Minoan & Mycenaean"],
        "revivals": ["Egyptian Revival"],
        "sources": ["roshanravan_jht", "clifford_smith_1908"],
    },
    "greek": {
        "metals": ["High-karat gold (20K–23K)", "Silver", "Bronze"],
        "gemstones": ["Garnet", "Carnelian", "Emerald (Hellenistic)", "Pearl", "Banded agate"],
        "diamondCuts": [],
        "settings": ["Bezel / box setting", "Wire-wrapped drops"],
        "manufacturing": ["Fine filigree", "Granulation", "Repoussé", "Die-forming over bronze formers"],
        "enameling": ["Selective white/blue/green vitreous enamel accents in Hellenistic wreaths & earrings"],
        "motifs": ["Herakles knot", "Laurel & oak wreaths", "Amphora", "Eros / Nike", "Bee", "Acorn"],
        "forms": ["Wreath diadem", "Boat/disc earrings", "Strap necklace", "Fibula", "Cameo & intaglio ring"],
        "hallmarking": "No hallmarking system.",
        "authentication": "Microscopic inspection of handmade twisted wire, solderless/colloidal granulation, and natural intergranular gold corrosion.",
        "reproductions": "Heavily revived by Castellani & Giuliano in 19th-century Archaeological Revival.",
        "overlaps": ["Etruscans", "Roman"],
        "revivals": ["Archaeological Revival"],
        "sources": ["roshanravan_jht", "marshall_1911"],
    },
    "etruscan": {
        "metals": ["High-karat gold (typically 18K–22K)"],
        "gemstones": ["Carnelian scarabs", "Amber", "Glass paste"],
        "diamondCuts": [],
        "settings": ["Swivel scarab mounts", "Box bezel"],
        "manufacturing": ["Microscopic colloidal granulation (a pulviscolo)", "Filigree", "Repoussé"],
        "enameling": ["Rare; metal surface contrast prioritized"],
        "motifs": ["Scarab", "Lion", "Acorn", "Sphinx", "Geometric granulation bands"],
        "forms": ["Bulla pendant", "Leech & boat earrings", "Swivel scarab ring", "Serpentine fibula"],
        "hallmarking": "No hallmarking system.",
        "authentication": "True Etruscan micro-granulation spheres can be <0.2 mm fused via copper-salt diffusion rather than flooded modern solder.",
        "reproductions": "Famous 19th-c. Castellani Archaeological Revival recreations often bear the crossed 'C' maker's mark.",
        "overlaps": ["Greek", "Roman"],
        "revivals": ["Archaeological Revival"],
        "sources": ["roshanravan_jht", "marshall_1911", "castellani_1871"],
    },
    "roman": {
        "metals": ["Gold", "Silver", "Bronze"],
        "gemstones": ["Emerald (hexagonal prisms)", "Sapphire", "Garnet", "Pearl", "Carnelian", "Sardonyx cameo"],
        "diamondCuts": ["Point Cut (natural octahedral crystals)"],
        "settings": ["Closed-back bezel", "Opus interrasile (pierced openwork)"],
        "manufacturing": ["Opus interrasile piercing", "Coin mounting", "Intaglio & cameo glyptics", "Casting"],
        "enameling": ["Champlevé bronze brooches in Roman provinces"],
        "motifs": ["Serpent", "Clasped hands (dextrarum iunctio)", "Herakles knot", "Imperial coin portraits"],
        "forms": ["Signet intaglio ring", "Coin pendant", "Snake armlet", "Crotalia pearl earrings", "Fibula"],
        "hallmarking": "No standardized jewelry hallmarks; late imperial silver ingots occasionally carry control stamps.",
        "authentication": "Verify hand-cut intaglio wheel marks, unpolished octahedral diamonds or tumbled cabochon gems, and opus interrasile chisel cuts.",
        "reproductions": "Neoclassical & Victorian Archaeological Revival cameos and intaglios.",
        "overlaps": ["Greek", "Etruscans", "Byzantine"],
        "revivals": ["Neoclassical", "Archaeological Revival"],
        "sources": ["roshanravan_jht", "marshall_1911", "dalton_1912"],
    },
    "byzantine": {
        "metals": ["High-karat gold", "Silver"],
        "gemstones": ["Pearl", "Emerald", "Sapphire", "Amethyst", "Garnet"],
        "diamondCuts": [],
        "settings": ["High box bezel", "Opus interrasile openwork", "Wire-strung pearl borders"],
        "manufacturing": ["Opus interrasile", "Niello", "Cloisonné gold cells", "Repoussé"],
        "enameling": ["Cloisonné enamel on gold (translucent & opaque polychrome)"],
        "motifs": ["Crosses", "Peacocks", "Monograms", "Imperial portraits", "Vines"],
        "forms": ["Pectoral cross", "Crescent earrings", "Marriage ring", "Broad openwork bracelet"],
        "hallmarking": "Byzantine silver control stamps (5th–7th c.) appear on plate; rare on gold jewelry.",
        "authentication": "Examine cloisonné wire strips, hand-pierced opus interrasile, and early Christian iconography.",
        "reproductions": "19th-century Byzantine/Gothic Revival and 20th-century museum reproductions.",
        "overlaps": ["Roman", "Medieval Europe", "Early Islamic"],
        "revivals": ["Gothic Revival", "Archaeological Revival"],
        "sources": ["roshanravan_jht", "dalton_1912", "cunynghame_1906"],
    },
    "medieval": {
        "metals": ["Gold", "Silver", "Gilt bronze", "Pewter"],
        "gemstones": ["Cabochon ruby", "Sapphire", "Emerald", "Garnet", "Pearl", "Natural octahedral diamond"],
        "diamondCuts": ["Point Cut", "Early Table Cut (late 14th–15th c.)"],
        "settings": ["High closed-back bezel (rub-over)", "Stirrup-shaped collets"],
        "manufacturing": ["Hand forging", "Engraving", "Niello", "Blackletter inscription"],
        "enameling": ["Champlevé (Limoges)", "Basse-taille", "Ronde-bosse (late Gothic)"],
        "motifs": ["Lombardic & blackletter posy inscriptions", "Religious saints", "Fleur-de-lis", "Trefoil", "Clasped hands (fede)"],
        "forms": ["Ring brooch", "Stirrup ring", "Posy ring", "Reliquary pendant", "Girdle belt mount"],
        "hallmarking": "Early guild touchmarks begin in Paris (1275) and London (1300 Leopard's Head), rarely struck on small rings.",
        "authentication": "Look for cabochon rather than faceted gems, closed-back settings, and period epigraphy.",
        "reproductions": "19th-c. Gothic Revival (Pugin, Froment-Meurice) and 20th-c. museum casts.",
        "overlaps": ["Byzantine", "Renaissance"],
        "revivals": ["Gothic Revival"],
        "sources": ["roshanravan_jht", "evans_1921", "dalton_1912", "jackson_1905"],
    },
    "renaissance": {
        "metals": ["High-karat gold (18K–22K)"],
        "gemstones": ["Table-cut & point-cut diamond", "Ruby", "Emerald", "Baroque pearl", "Hardstone cameo"],
        "diamondCuts": ["Point Cut", "Table Cut", "Early Rose Cut"],
        "settings": ["Closed-back foiled box bezel", "Table-cut collets"],
        "manufacturing": ["Lost-wax sculptural casting", "Chasing", "Back-side enameling (even hidden reverses decorated)"],
        "enameling": ["Ronde-bosse (encrusted 3D figures)", "Champlevé", "Painted enamel", "Basse-taille"],
        "motifs": ["Mythological sea monsters & ships", "Strapwork", "Putti", "Pelican in her piety", "Memento mori"],
        "forms": ["Architectural pendant", "Hat enseigne", "Carcanet collar", "Pomander", "Aigrette", "Signet ring"],
        "hallmarking": "Guild assay marks increasingly regulated in France, England, and German cities, though royal commissions often went unmarked.",
        "authentication": "Check reverse enamel workmanship, table-cut foil backs, and natural baroque pearl integration — Renaissance pieces were heavily forged in the 19th c. (e.g., Reinhold Vasters).",
        "reproductions": "19th-century Renaissance Revival (Giuliano, Froment-Meurice) and deliberate 19th-c. Vasters forgeries.",
        "overlaps": ["Medieval Europe", "Baroque"],
        "revivals": ["Victorian Grand", "Archaeological Revival"],
        "sources": ["roshanravan_jht", "clifford_smith_1908", "evans_1921", "cunynghame_1906"],
    },
    "baroque": {
        "metals": ["Gold", "Silver-topped gold (emerging for diamonds)"],
        "gemstones": ["Diamond (rose & Mazarin cuts)", "Emerald", "Ruby", "Pearl", "Topaz", "Garnet"],
        "diamondCuts": ["Rose Cut", "Mazarin Cut", "Peruzzi Cut", "Table Cut"],
        "settings": ["Closed-back foiled collets", "Silver-topped gold mounts"],
        "manufacturing": ["Pierced floral scrollwork", "Foil-backing for candlelight brilliance", "Black & white pea-pod enamel"],
        "enameling": ["Painted floral enamel (Toutin/Blois school)", "Pea-pod (cosse de pois) enamel", "Black mourning enamel"],
        "motifs": ["Sévigné bow", "Tulips & botanical sprays", "Acorn & ribbon knots", "Memento mori skulls"],
        "forms": ["Sevigné bow brooch", "Girandole earrings", "Stomacher", "Memento mori ring", "Pearl necklace"],
        "hallmarking": "French charge/discharge marks and English date letters exist on plate; personal gem-set jewelry rarely hallmarked.",
        "authentication": "Inspect hand-cut silver-topped gold backs, closed foiled settings, and rose/Mazarin facet asymmetry.",
        "reproductions": "Victorian & Edwardian bow brooches and modern Iberian/historical replicas.",
        "overlaps": ["Renaissance", "Rococo", "Georgian"],
        "revivals": [],
        "sources": ["roshanravan_jht", "evans_1921", "clifford_smith_1908"],
    },
    "rococo": {
        "metals": ["Gold", "Silver-topped gold", "Pinchbeck (copper-zinc simulant)"],
        "gemstones": ["Diamond", "Paste (Strass)", "Ruby", "Emerald", "Topaz", "Pearl", "Marcasite"],
        "diamondCuts": ["Rose Cut", "Old Mine Cut (early cushion brilliant)", "Peruzzi Cut"],
        "settings": ["Closed-back silver-topped gold", "Foil-backed paste collets"],
        "manufacturing": ["Asymmetrical C-scroll & rocaille chasing", "Repoussé", "Pierced openwork"],
        "enameling": ["Pastel painted enamel", "Translucent guilloché (late Rococo)"],
        "motifs": ["Asymmetrical C-scrolls", "Shells (rocaille)", "Garlands", "Ribbons", "Feathers", "Floral sprays"],
        "forms": ["Aigrette", "Girandole & pendeloque earrings", "Chatelaine", "Stomacher", "Rivière necklace"],
        "hallmarking": "Rare on gem-set pieces; French farmer-general marks appear on snuffboxes and gold mounts.",
        "authentication": "Candlelight-era closed foiled backs, hand-wrought asymmetrical scrolls, and old-cut diamonds or leaded Strass paste.",
        "reproductions": "Mid-19th-century Rococo Revival and 20th-century costume reproductions.",
        "overlaps": ["Baroque", "Georgian", "Neoclassical"],
        "revivals": [],
        "sources": ["roshanravan_jht", "evans_1921"],
    },
    "neoclassical": {
        "metals": ["Yellow gold", "Silver-topped gold", "Cut steel"],
        "gemstones": ["Hardstone & shell cameo", "Intaglio", "Pearl", "Diamond", "Amethyst", "Garnet"],
        "diamondCuts": ["Old Mine Cut", "Rose Cut", "Table Cut"],
        "settings": ["Closed-back collets", "Wire-framed cameo bezels"],
        "manufacturing": ["Engine-turned guilloché", "Wedgwood jasperware mounting", "Micromosaic setting"],
        "enameling": ["Deep royal blue & white guilloché enamel", "Grisaille sepia mourning miniature enamel"],
        "motifs": ["Urns", "Laurel wreaths", "Classical profiles", "Acorn & wheat sheaves", "Weeping willow (mourning)"],
        "forms": ["Cameo parure", "Navette / marquise ring", "Portrait miniature pendant", "Comb", "Bandeau"],
        "hallmarking": "Early French post-Revolution marks (1798 rooster) and UK duty marks (1784 King's Head).",
        "authentication": "Verify hand-engraved sepia ivory miniatures, glass crystals, closed backs, and thin gold sheet.",
        "reproductions": "Later Victorian & 20th-century souvenir micromosaics and shell cameos.",
        "overlaps": ["Georgian", "Rococo"],
        "revivals": ["Victorian Aesthetic"],
        "sources": ["roshanravan_jht", "evans_1921", "clifford_smith_1908"],
    },
    "georgian": {
        "metals": ["18K–22K Yellow gold", "Silver-topped gold (diamonds)", "Pinchbeck", "Cut steel", "Berlin iron (early 1800s)"],
        "gemstones": ["Old Mine & Rose-cut diamond", "Flat-cut garnet", "Topaz", "Amethyst", "Turquoise", "Seed pearl", "Strass paste"],
        "diamondCuts": ["Old Mine Cut", "Rose Cut", "Table Cut", "Peruzzi Cut"],
        "settings": ["Closed-back foiled settings", "Cut-down collets", "Pinched collets"],
        "manufacturing": ["100% hand-forged & hand-pierced", "Repoussé", "Cannetille filigree (1820s–30s)", "Foil backing"],
        "enameling": ["Black & white mourning enamel", "Deep blue guilloché", "Ivory sepia miniatures"],
        "motifs": ["Lover's eye", "Acrostic (REGARD / DEAREST)", "Urns & weeping willows", "Bows", "Floral sprays", "Crosses"],
        "forms": ["Rivière necklace", "Girandole earrings", "Parure", "Mourning ring", "Hairwork brooch", "Chatelaine"],
        "hallmarking": "UK jewelry was largely exempt from compulsory hallmarking until 1854 (except mourning rings & wedding bands); absence of marks is normal.",
        "authentication": "Check handmade irregularity, closed-back silver-topped gold, hand-cut C-clasps, old-cut diamonds with open culets, and absence of modern cast porosity.",
        "reproductions": "Modern 'Georgian-style' cast silver-topped-gold reproductions with modern single-cut/brilliant diamonds or artificial patina.",
        "overlaps": ["Baroque", "Rococo", "Neoclassical", "Early / Romantic"],
        "revivals": [],
        "mourning": True,
        "sources": ["roshanravan_jht", "evans_1921", "jackson_1905", "campbell_1867"],
    },
    "early_romantic": {
        "metals": ["18K–15K Yellow gold", "Rose gold", "Pinchbeck", "Silver-topped gold", "Berlin iron"],
        "gemstones": ["Turquoise", "Garnet", "Amethyst", "Seed pearl", "Coral", "Opal", "Old Mine diamond", "Hairwork"],
        "diamondCuts": ["Old Mine Cut", "Rose Cut"],
        "settings": ["Closed-back & early open-back collets", "Pavé turquoise", "Cannetille wirework"],
        "manufacturing": ["Early die-stamping combined with hand finishing", "Repoussé", "Cannetille", "Braided hairwork"],
        "enameling": ["Opaque turquoise/blue enamel", "Black & white mourning enamel"],
        "motifs": ["Serpent (Queen Victoria's engagement ring)", "Hearts", "Clasped hands", "Floral bouquets", "Acrostic words", "Doves"],
        "forms": ["Serpent ring & bracelet", "Locket", "Hairwork mourning brooch", "Cameo", "Turquoise pavé ring"],
        "hallmarking": "UK 1854 Act introduced lower gold standards (15ct, 12ct, 9ct); 15ct hallmark (625) is a strong Victorian/Edwardian indicator (discontinued 1932).",
        "authentication": "Inspect tube hinges, simple C-clasps, pin stems extending slightly past brooch rim, and genuine woven hair under beveled glass.",
        "reproductions": "Late 20th-c. Victorian-style cast serpent rings and reproduced lockets.",
        "overlaps": ["Georgian", "Grand / High Victorian", "Gothic Revival"],
        "revivals": ["Gothic Revival", "Renaissance Revival"],
        "mourning": True,
        "sources": ["roshanravan_jht", "campbell_1867", "jackson_1905"],
    },
    "grand_high_victorian": {
        "metals": ["18K & 15K Yellow gold", "9K gold", "Silver", "Whitby jet", "Bog oak", "Vulcanite / Gutta-percha"],
        "gemstones": ["Whitby jet", "Onyx", "Black enamel", "Garnet (Bohemian)", "Pearl", "Old Mine & early Old European diamond", "Amethyst", "Opal"],
        "diamondCuts": ["Old Mine Cut", "Early Old European Cut", "Rose Cut"],
        "settings": ["Star-set gypsy mounts", "Heavy bezel", "Cluster & fringe mounts"],
        "manufacturing": ["Electroplating & rolled gold", "Die-stamping", "Revival granulation (Castellani)", "Cameo & jet carving"],
        "enameling": ["Black mourning enamel", "Polychrome Renaissance revival enamel (Giuliano)"],
        "motifs": ["Mourning urns & 'In Memory Of'", "Etruscan amphorae & granulation", "Tassels", "Fringes", "Insects", "Padlocks"],
        "forms": ["Jet mourning parure", "Heavy hinged bangle", "Fringe necklace", "Locket", "Etruscan revival brooch", "Watch chain"],
        "hallmarking": "UK 15ct (625) and 9ct (375) marks common; French eagle's head (18K, post-1838); registration diamond marks (1842–1883).",
        "authentication": "Distinguish warm lightweight Whitby jet from heavier cold French jet (black glass) or vulcanite; verify original C-clasp & tube hinge.",
        "reproductions": "Modern black-glass mourning replicas and recast Etruscan-style brooches.",
        "overlaps": ["Early / Romantic", "Late / Aesthetic", "Archaeological Revival", "Egyptian Revival"],
        "revivals": ["Archaeological Revival", "Egyptian Revival", "Renaissance Revival"],
        "mourning": True,
        "sources": ["roshanravan_jht", "castellani_1871", "campbell_1867", "jackson_1905"],
    },
    "late_aesthetic": {
        "metals": ["15K & 18K Yellow gold", "Silver-topped gold", "Early Platinum (late 1890s)", "Sterling silver"],
        "gemstones": ["Old European Cut diamond", "Sapphire", "Ruby", "Emerald", "Peridot", "Moonstone", "Demantoid garnet", "Opal", "Pearl"],
        "diamondCuts": ["Old European Cut", "Old Mine Cut", "Rose Cut", "Single Cut"],
        "settings": ["Open-back claw/prong (Tiffany 1886)", "Knife-edge", "En tremblant", "Star & crescent pavé"],
        "manufacturing": ["Refined open-back piercing", "Japonisme mixed-metal inlay", "Early platinum-on-gold lamination"],
        "enameling": ["Guilloché enamel", "Japonisme polychrome enamel"],
        "motifs": ["Crescent moons & stars", "Swallows & butterflies", "Fans & cranes (Japonisme)", "Sunbursts", "Horseshoes", "Clovers"],
        "forms": ["Starburst brooch/pendant", "Crescent brooch", "Bangle", "Solitaire ring", "Bar brooch", "Hatpin"],
        "hallmarking": "UK 15ct/18ct/9ct, Tiffany & Co. marks, Russian 56 zolotnik (14K) marks.",
        "authentication": "Open-back settings appear widely after Kimberley diamond discoveries; watch for 19th-c. C-clasps vs. later safety-catch conversions.",
        "reproductions": "Frequent modern conversions of antique starburst brooches into pendants or rings.",
        "overlaps": ["Grand / High Victorian", "Arts & Crafts", "Art Nouveau", "Belle Époque / Edwardian"],
        "revivals": [],
        "sources": ["roshanravan_jht", "jackson_1905"],
    },
    "archaeological_revival": {
        "metals": ["18K–20K matte bloomed yellow gold"],
        "gemstones": ["Hardstone & shell cameo", "Micromosaic", "Cabochon garnet", "Lapis lazuli", "Pearl", "Turquoise"],
        "diamondCuts": ["Rose Cut (sparing accents)"],
        "settings": ["Bezel / rub-over collets", "Fine braided wire frames"],
        "manufacturing": ["Revived micro-granulation", "Twisted gold wire filigree", "Micromosaic tesserae", "Matte acid 'bloomed' gold finish"],
        "enameling": ["Cloisonné & opaque Byzantine-inspired enamel"],
        "motifs": ["Etruscan amphorae & lions", "Greek palmettes & Herakles knots", "Roman mosaics & 'ROMA' inscriptions", "Rams' heads"],
        "forms": ["Fringe necklace", "Bulla pendant", "Hinged ram's-head bangle", "Micromosaic brooch", "Cameo parure"],
        "hallmarking": "Castellani crossed 'C' mark; Carlo Giuliano 'C·G' mark; French eagle's head or UK hallmarks on London-branch pieces.",
        "authentication": "Compare 19th-c. revival clasps, bloomed gold patina, and maker's marks against genuinely ancient Etruscan/Greek corrosion & alloy metallurgy.",
        "reproductions": "Unmarked commercial 19th-c. copies of Castellani and modern Italian goldsmith reproductions.",
        "overlaps": ["Grand / High Victorian", "Egyptian Revival"],
        "revivals": ["Etruscans", "Greek", "Roman", "Byzantine"],
        "sources": ["roshanravan_jht", "castellani_1871", "clifford_smith_1908"],
    },
    "gothic_revival": {
        "metals": ["18K Gold", "Silver", "Gilt bronze"],
        "gemstones": ["Cabochon garnet", "Turquoise", "Pearl", "Amethyst", "Sapphire", "Emerald"],
        "diamondCuts": ["Table Cut", "Rose Cut"],
        "settings": ["Architectural closed-back bezel", "Quatrefoil & trefoil frames"],
        "manufacturing": ["Hand-chased pointed arches & tracery", "Polychrome enameling"],
        "enameling": ["Champlevé", "Basse-taille", "Translucent Gothic red/blue/green enamel"],
        "motifs": ["Pointed arches", "Quatrefoils & trefoils", "Fleur-de-lis", "Medieval knights & saints", "Heraldic shields"],
        "forms": ["Architectural brooch", "Pendant cross", "Châtelaine", "Signet ring", "Ecclesiastical-style necklace"],
        "hallmarking": "UK assay marks (London/Birmingham) and French eagle's head / crab marks (Froment-Meurice).",
        "authentication": "Distinguish 19th-c. Gothic Revival (e.g., A.W.N. Pugin, John Hardman, Froment-Meurice) from authentic medieval metalwork via solder, pin hardware, and alloy purity.",
        "reproductions": "Late 20th-c. fantasy 'medieval' pewter/silver casts.",
        "overlaps": ["Early / Romantic", "Grand / High Victorian"],
        "revivals": ["Medieval Europe"],
        "sources": ["roshanravan_jht", "clifford_smith_1908", "cunynghame_1906"],
    },
    "egyptian_revival": {
        "metals": ["18K Yellow gold (1860s–70s)", "Platinum & 18K gold (1920s Art Deco wave)", "Silver"],
        "gemstones": ["Lapis lazuli", "Turquoise", "Carnelian", "Onyx", "Faience scarabs", "Calibré emerald/ruby/sapphire (1920s)", "Old European & baguette diamonds (1920s)"],
        "diamondCuts": ["Old Mine Cut (1870s)", "Old European Cut & Baguette (1920s)"],
        "settings": ["Bezel (19th c.)", "Calibré channel & millegrain platinum (1920s)"],
        "manufacturing": ["Chasing & polychrome enamel (1870s)", "Precision platinum piercing & calibré stone cutting (1920s)"],
        "enameling": ["Opaque turquoise, cobalt, coral-red & black champlevé/cloisonné enamel"],
        "motifs": ["Winged scarab", "Pharaoh head", "Lotus & papyrus", "Sphinx", "Ankh", "Eye of Horus", "Hieroglyphic cartouche"],
        "forms": ["Scarab bracelet & brooch", "Pectoral pendant", "Art Deco Egyptian plaque brooch & bandeau (Cartier, Van Cleef & Arpels)"],
        "hallmarking": "French dog/eagle heads or UK marks depending on wave (1800s, 1870s Suez Canal, 1922 Tutankhamun).",
        "authentication": "Carefully separate the three waves (1800s Napoleonic, 1870s Victorian Suez, 1920s Art Deco Tutankhamun) by metal (gold vs. platinum) and cut (Old Mine vs. calibré/baguette).",
        "reproductions": "1970s museum exhibition reproductions and modern souvenir scarab jewelry.",
        "overlaps": ["Grand / High Victorian", "Art Deco"],
        "revivals": ["Ancient Egypt"],
        "sources": ["roshanravan_jht", "clifford_smith_1908"],
    },
    "arts_crafts": {
        "metals": ["Hammered silver", "15K & 18K Gold", "Copper", "Pewter (Liberty Cymric/Tudric)"],
        "gemstones": ["Cabochon moonstone", "Opal", "Turquoise matrix", "Chrysoprase", "Amethyst", "Blister pearl", "Labradorite", "Peridot"],
        "diamondCuts": ["Rarely used; emphasis on cabochon colored gems over faceted diamonds"],
        "settings": ["Simple hand-rubbed bezel", "Wire-wrapped cabochons"],
        "manufacturing": ["Hand-hammered planished surfaces (deliberate hammer marks)", "Chasing", "Riveted & wire construction"],
        "enameling": ["Champlevé", "Cloisonné", "Translucent peacock blue/green enamel on silver"],
        "motifs": ["Celtic knots & interlacing", "Stylized leaves & vines", "Peacocks", "Medieval simplicity"],
        "forms": ["Drop pendant", "Beaten-silver brooch", "Belt buckle", "Ring", "Necklace with blister pearls"],
        "hallmarking": "Guild & maker marks (Archibald Knox for Liberty, C.R. Ashbee Guild of Handicraft, Omar Ramsden, Sibyl Dunlop); UK silver hallmarks.",
        "authentication": "Authentic hand-planished silver shows crisp individual tool facets rather than uniform modern cast 'hammered' texture.",
        "reproductions": "Contemporary artisan Celtic/silver jewelry in Arts & Crafts revival style.",
        "overlaps": ["Late / Aesthetic", "Art Nouveau", "Belle Époque / Edwardian"],
        "revivals": ["Medieval Europe"],
        "sources": ["roshanravan_jht", "cunynghame_1906"],
    },
    "art_nouveau": {
        "metals": ["18K Gold", "Silver", "Horn", "Ivory", "Molded glass (Lalique)"],
        "gemstones": ["Opal", "Moonstone", "Baroque & freshwater pearl", "Peridot", "Demantoid garnet", "Plique-à-jour enamel", "Rose & Old European diamond accents"],
        "diamondCuts": ["Old European Cut", "Rose Cut", "Single Cut"],
        "settings": ["Bezel", "Organic sculptural prongs integrated into vines/petals"],
        "manufacturing": ["Lost-wax sculptural goldsmithing", "Carved horn & glass", "Fine chasing"],
        "enameling": ["Plique-à-jour (translucent backless stained-glass effect)", "Champlevé", "Basse-taille", "Paillon"],
        "motifs": ["Whiplash curves", "Flowing-haired female profiles", "Dragonflies & butterflies", "Irises, orchids, poppies", "Peacocks & snakes"],
        "forms": ["Dog-collar plaque", "Corsage ornament", "Hair comb", "Sculptural pendant", "Brooch"],
        "hallmarking": "French eagle's head (18K) & maker lozenges (René Lalique, Georges Fouquet, Henri Vever, Lucien Gaillard, Maison Masriera).",
        "authentication": "Inspect plique-à-jour enamel under magnification for hand-built cells and hairline firing crazing vs. modern epoxy/resin cold-enamel imitations.",
        "reproductions": "Spanish Masriera re-editions, 1970s Art Nouveau revivals, and modern cast copies with resin 'enamel'.",
        "overlaps": ["Late / Aesthetic", "Arts & Crafts", "Belle Époque / Edwardian"],
        "revivals": [],
        "sources": ["roshanravan_jht", "cunynghame_1906"],
    },
    "belle_epoque_edwardian": {
        "metals": ["Platinum (first era of pure platinum lacework)", "Platinum-topped 18K gold"],
        "gemstones": ["Old European Cut diamond", "Natural saltwater pearl", "Sapphire", "Emerald", "Ruby", "Aquamarine", "Demantoid garnet"],
        "diamondCuts": ["Old European Cut", "Rose Cut", "Single Cut", "Early Marquise & Pear"],
        "settings": ["Millegrain (beaded edges)", "Knife-edge wire", "Delicate pierced platinum lace / filigree", "Platinum-topped gold"],
        "manufacturing": ["Oxy-acetylene torch platinum fabrication (enabled gossamer lacy piercing)", "Hand engraving"],
        "enameling": ["Pastel guilloché enamel (Fabergé & French maisons)"],
        "motifs": ["Garlands & swags", "Laurel wreaths", "Bows & ribbons", "Lace & tassels", "Fleur-de-lis"],
        "forms": ["Choker / dog collar (collier de chien)", "Negligee & lavaliere pendant", "Tiara", "Sautoir", "Lacy plaque ring", "Bar brooch"],
        "hallmarking": "French dog's head (platinum, post-1912) or mascaron (pre-1912); Cartier, Boucheron, Chaumet, Tiffany, Fabergé marks.",
        "authentication": "Examine crisp hand-applied millegrain beads, hand-pierced saw-cut platinum gallery backs, and trombone clasps (replacing earlier C-clasps).",
        "reproductions": "Modern cast platinum/white-gold 'Edwardian' rings with uniform cast millegrain and modern round brilliant diamonds.",
        "overlaps": ["Art Nouveau", "Art Deco"],
        "revivals": ["Rococo", "Neoclassical"],
        "sources": ["roshanravan_jht", "jackson_1905"],
    },
    "art_deco": {
        "metals": ["Platinum (dominant)", "18K White gold (introduced commercially ~1915–20s)", "Yellow gold & steel accents (late 1930s)"],
        "gemstones": ["Old European & Transitional diamond", "Baguette, Emerald, Asscher & Carre-cut diamond", "Calibré ruby, sapphire & emerald", "Black onyx", "Rock crystal", "Coral", "Jadeite", "Lapis lazuli"],
        "diamondCuts": ["Transitional Cut", "Old European Cut", "Emerald Cut", "Square Emerald / Asscher-Style", "Baguette", "French Cut", "Carré", "Shield & Trapezoid"],
        "settings": ["Calibré channel setting", "Bead/pavé platinum", "Box/geometric millegrain", "Invisible / Mystery Set (Van Cleef & Arpels, 1933)"],
        "manufacturing": ["Precision geometric platinum fabrication", "Custom calibré stone cutting", "Black lacquer & onyx inlay"],
        "enameling": ["Black, red & geometric polychrome lacquer/champlevé enamel"],
        "motifs": ["Stepped skyscrapers & ziggurats", "Chevrons & sunrays", "Bold geometric symmetry", "Tutti Frutti carved Mughal gems", "Egyptian & East Asian motifs"],
        "forms": ["Long geometric sautoir", "Wide line/strap bracelet", "Double dress clip", "Cocktail ring", "Jabot pin", "Minaudière"],
        "hallmarking": "French dog's head (platinum), US 'PLAT' / 'IRID PLAT' / '10% IRID PLAT', Cartier/VCA/Boucheron/Mauboussin/Tiffany serial numbers.",
        "authentication": "Verify calibré stones cut specifically to channel curvature, Transitional/Old European/step cuts, crisp hand-engraved galleries, and period box/trombone clasps.",
        "reproductions": "Very widely reproduced! Watch for cast white-gold settings, modern RBC diamonds, synthetic calibré replacements, or laser-engraved fake signatures.",
        "overlaps": ["Belle Époque / Edwardian", "Egyptian Revival", "Retro / WWII"],
        "revivals": ["Egyptian Revival"],
        "sources": ["roshanravan_jht", "tolkowsky_1919"],
    },
    "retro_wwii": {
        "metals": ["14K & 18K Rose gold", "Yellow gold", "Green gold", "Palladium (wartime platinum substitute)"],
        "gemstones": ["Synthetic ruby & sapphire (calibré)", "Citrine", "Aquamarine", "Amethyst", "Topaz", "Small melee diamonds"],
        "diamondCuts": ["Modern Round Brilliant", "Transitional Cut", "Single Cut", "Baguette"],
        "settings": ["Invisible/channel synthetic rubies", "Bold sculptural prong & bezel", "Tubogas & gaspipe flexible links"],
        "manufacturing": ["Wartime gold-sheet forming (lightweight bold volume)", "Tubogas", "Tank-track articulated links", "Lost-wax casting expansion"],
        "enameling": ["Minimal; polished high-gloss gold surfaces prioritized"],
        "motifs": ["Oversized ribbons & bows", "Scrolls & fans", "Buckles", "Ballerinas & birds", "Tank treads"],
        "forms": ["Tank bracelet", "Convertible dress clip", "Bold cocktail ring", "Tubogas necklace", "Ludo briquette bracelet (VCA)"],
        "hallmarking": "US '14K'/'18K'/'PD', French eagle's head & owl import marks; Trabert & Hoeffer–Mauboussin, VCA, Cartier, Belperron, Boivin.",
        "authentication": "Wartime platinum restriction (US 1942) explains heavy rose/yellow gold and palladium mounts paired with large emerald-cut citrines/aquamarines and synthetic ruby accents.",
        "reproductions": "Later 1980s bold gold revivals and modern 'Retro-style' cast tank bracelets.",
        "overlaps": ["Art Deco", "Mid-Century Modern"],
        "revivals": [],
        "sources": ["roshanravan_jht"],
    },
    "mid_century_modern": {
        "metals": ["18K Textured yellow gold", "Platinum (post-war return)", "18K White gold"],
        "gemstones": ["Modern Round Brilliant, Marquise & Pear diamond", "Emerald", "Ruby", "Sapphire", "Turquoise", "Coral", "Cultured Akoya pearl"],
        "diamondCuts": ["Modern Round Brilliant", "Marquise", "Pear", "Baguette", "Emerald Cut"],
        "settings": ["Invisible wirework 'cluster' (Harry Winston)", "Florentine/brushed gold", "Wire-basket prong"],
        "manufacturing": ["Florentine & rope-twist gold texturing", "Articulated platinum clusters", "Investment casting"],
        "enameling": ["Paillonné & vibrant polychrome enamel (Jean Schlumberger, David Webb)"],
        "motifs": ["Asymmetrical starbursts", "Ribbons & textured leaves", "Animalier (David Webb, Cartier Panthère)", "Oceanic flora (Schlumberger)"],
        "forms": ["Cluster necklace & earclips", "Cocktail ring", "Textured gold brooch", "Rope bracelet", "Cultured pearl strand"],
        "hallmarking": "750 / 18K, 900–950 Platinum, Italian star-province marks, signed high jewelry houses.",
        "authentication": "Examine post-war modern brilliant proportions (post-Tolkowsky), clip-back earrings (omega/paddle backs), and fine hand-textured Florentine engraving.",
        "reproductions": "Modern cast animalier & starburst copies; verify crisp maker stamps and enamel quality.",
        "overlaps": ["Retro / WWII", "Studio / Modernist & Scandinavian"],
        "revivals": [],
        "sources": ["roshanravan_jht"],
    },
    "persia_iran": {
        "metals": ["High-karat gold (Achaemenid–Qajar)", "Silver"],
        "gemstones": ["Nishapur turquoise", "Persian Gulf (Basra) natural pearl", "Ruby", "Emerald", "Spinel", "Diamond (Golconda & Qajar rose/table cuts)", "Carnelian & agate"],
        "diamondCuts": ["Table Cut", "Rose Cut", "Golconda flat cuts"],
        "settings": ["Cloisonné polychrome inlay (Achaemenid)", "Closed-back foiled kundan/bezel", "Pavé turquoise"],
        "manufacturing": ["Polychrome gold inlay", "Repoussé & granulation", "Qajar painted enamel", "Calligraphic stone engraving"],
        "enameling": ["Mina / Qajar painted polychrome enamel (floral gol-o-bolbol, birds, court portraits)"],
        "motifs": ["Winged lions & ibex (Achaemenid)", "Sun & lion (Shir-o-Khorshid)", "Boteh / paisley", "Rose & nightingale (gol-o-bolbol)", "Calligraphic talismans"],
        "forms": ["Achaemenid penannular armlet (Oxus style)", "Jiqeh (turban aigrette)", "Bazuband (armband)", "Talismanic carnelian ring", "Enamel pendant"],
        "hallmarking": "Historic royal/guild workshops rarely used European hallmarks; modern Iranian fineness marks use Persian numerals (e.g., 750 = ۷۵۰).",
        "authentication": "Cross-check Persian Gulf natural pearls (X-radiography), Nishapur turquoise matrix, Qajar enamel brushwork, and period foil backs; note limited local monographs beyond museum records.",
        "reproductions": "Modern Qajar-style tourist enamel and composite turquoise settings.",
        "overlaps": ["Ancient Egypt", "Byzantine", "Early Islamic", "South Asia", "Ottoman Empire"],
        "revivals": [],
        "sources": ["roshanravan_jht"],
    },
    "south_asia": {
        "metals": ["22K–24K Pure gold (Kundan foil)", "Silver"],
        "gemstones": ["Polki (uncut flat/table diamond)", "Emerald (Colombian carved & cabochon)", "Ruby", "Spinel", "Natural pearl", "Sapphire"],
        "diamondCuts": ["Table Cut", "Rose Cut", "Lasque / Polki flat cuts"],
        "settings": ["Kundan (hyper-pure 24K gold foil cold-welded around gems over lac core)"],
        "manufacturing": ["Kundan setting", "Thewa (gold sheet on colored glass)", "Reverse enameling (Meenakari)", "Gemstone carving"],
        "enameling": ["Meenakari (Jaipur/Varanasi champlevé polychrome enamel on reverse and fronts)"],
        "motifs": ["Lotus", "Peacock", "Mango / paisley", "Makara (sea dragon)", "Navaratna (nine planetary gems)"],
        "forms": ["Sarpech (turban ornament)", "Bazuband", "Choker (Aad / Guluband)", "Jhumka earrings", "Nath (nose ring)", "Navaratna ring/bangle"],
        "hallmarking": "Historic Mughal & princely workshops were unhallmarked; modern India uses BIS Hallmarking (HUID).",
        "authentication": "Authentic antique Kundan shows hand-painted Meenakari reverse, natural lac core, and Golconda/lasque diamonds rather than modern synthetic foil backs.",
        "reproductions": "Widely continued living craft tradition — distinguish 18th–19th c. antique pieces from contemporary Jaipur Kundan by enamel pigments, wear, and diamond fluorescence/cutting.",
        "overlaps": ["Persia / Iran", "Early Islamic", "Art Deco"],
        "revivals": [],
        "sources": ["roshanravan_jht"],
    },
    "ottoman": {
        "metals": ["Gold", "Silver", "Tombac (gilt copper alloy)"],
        "gemstones": ["Rose-cut & table-cut diamond", "Emerald", "Ruby", "Turquoise", "Pearl", "Coral"],
        "diamondCuts": ["Rose Cut", "Table Cut", "Old Mine Cut (19th c.)"],
        "settings": ["Closed-back silver-topped gold", "High bezel collets"],
        "manufacturing": ["Filigree (telkari)", "Niello (savat)", "Repoussé", "Jewel-encrusted imperial ceremonial work"],
        "enameling": ["Polychrome floral enamel (18th–19th c. Ottoman-European fusion)"],
        "motifs": ["Tulip & carnation", "Crescent & star", "Tughra (imperial calligraphy)", "Rumi arabesques"],
        "forms": ["Sorguç (turban aigrette)", "Belts & buckles", "Rose-cut diamond rings (Elmas)", "Tombac ornaments"],
        "hallmarking": "Ottoman imperial Tughra & Sah assay stamps on silver (rarely on small gem-set rings).",
        "authentication": "Examine Ottoman silver-topped gold closed backs, rose-cut foil patina, and Tughra stamps where present.",
        "reproductions": "Modern Turkish 'Ottoman-style' cast silver/gold jewelry.",
        "overlaps": ["Byzantine", "Renaissance", "Persia / Iran", "Georgian"],
        "revivals": [],
        "sources": ["roshanravan_jht"],
    },
    "imperial_china": {
        "metals": ["High-karat yellow gold", "Silver-gilt", "Bronze"],
        "gemstones": ["Nephrite jade (Han–Ming)", "Jadeite jade (Qing Imperial)", "Kingfisher feathers (Tian-tsui)", "Pearl", "Coral", "Tourmaline", "Lapis lazuli"],
        "diamondCuts": [],
        "settings": ["Fine gold filigree bezels", "Inlaid feather cells (Tian-tsui)"],
        "manufacturing": ["Hardstone & jade carving", "Fine wire filigree", "Tian-tsui kingfisher feather inlay"],
        "enameling": ["Cloisonné (Jingtailan)", "Canton painted enamel"],
        "motifs": ["Dragon & phoenix", "Bat (fu — happiness)", "Ruyi cloud", "Lotus", "Shou (longevity)", "Cicada"],
        "forms": ["Jade bi disc & archer's ring", "Hairpin (zan / buyao)", "Phoenix headdress", "Court bead necklace (chaozhu)", "Fingernail guard"],
        "hallmarking": "Qing–Republic silver & gold shop marks (Chinese character stamps, e.g., 足金 'pure gold').",
        "authentication": "Verify jadeite (Type A untreated vs. B/C) vs. nephrite, genuine kingfisher feather iridescence vs. blue enamel/dyed paper, and hand-carved drill marks.",
        "reproductions": "Modern export cloisonné & dyed jadeite; verify under UV/FTIR.",
        "overlaps": ["Japan", "Korea", "Art Deco"],
        "revivals": [],
        "sources": ["roshanravan_jht"],
    },
    "japan": {
        "metals": ["Shakudō (gold-copper alloy)", "Shibuichi (silver-copper alloy)", "Gold", "Silver", "Copper", "Mokume-gane (wood-grain laminate)"],
        "gemstones": ["Coral", "Tortoiseshell", "Lacquer", "Pearl (Akoya cultured from 1893–1907 Mikimoto)", "Ivory", "Hardstones"],
        "diamondCuts": [],
        "settings": ["Flush metallic inlay (zōgan)", "Komai damascene"],
        "manufacturing": ["Mokume-gane lamination", "Shakudō patination", "Fine metalwork (kinkō)", "Carved lacquer & wood"],
        "enameling": ["Shippō-yaki cloisonné (Meiji peak)"],
        "motifs": ["Cranes", "Chrysanthemums & cherry blossoms", "Carp & waves", "Fans", "Bamboo", "Insects"],
        "forms": ["Kanzashi (hair ornaments)", "Netsuke & ojime (toggle & bead)", "Inrō", "Obidome (sash clasp)", "Menuki (adapted into Western jewelry)"],
        "hallmarking": "Artisan chisel signatures (mei) on metalwork and Meiji export marks.",
        "authentication": "Inspect patinated shakudō/shibuichi alloy tones, chisel signatures, and authentic Edo/Meiji carving detail.",
        "reproductions": "Late 19th-c. European Japonisme pieces inspired by Japan vs. authentic Japanese Meiji export craft.",
        "overlaps": ["Imperial China", "Late / Aesthetic", "Art Nouveau"],
        "revivals": [],
        "sources": ["roshanravan_jht"],
    },
}

HISTORICAL_DIAMOND_CUT_EVOLUTION = [
    {
        "id": "cut_evo_point",
        "stageOrder": 1,
        "name": "Point Cut (Natural Octahedron)",
        "dateRange": "c. 1300 – 1500",
        "primaryPeriods": ["Roman", "Medieval Europe", "Renaissance"],
        "structuralTraits": "Natural eight-sided diamond octahedron lightly polished along natural crystal faces; no table facet, dark metallic reflection in closed-back foil bezel.",
        "tableRange": "0% (pointed apex)",
        "culet": "Natural octahedral point",
        "girdle": "Natural unbruted crystal edge",
        "cutLibraryQuery": "Table Cut",
        "archiveNote": "No individual Point Cut drawing exists in the WMF archive (documented transparently; earliest archive diagrams begin at Table Cut).",
        "sources": ["roshanravan_jht", "evans_1921"],
    },
    {
        "id": "cut_evo_table",
        "stageOrder": 2,
        "name": "Table Cut (and Hogback / Lasque)",
        "dateRange": "c. 1400 – 1650",
        "primaryPeriods": ["Medieval Europe", "Renaissance", "Baroque", "South Asia"],
        "structuralTraits": "Top octahedral point ground flat (~50% width) creating a square/rectangular table with steep four-sided bezel facets and optional small flat culet.",
        "tableRange": "45% – 55% (wide flat mirror)",
        "culet": "Small flat culet or point",
        "girdle": "Square/rectangular straight edges",
        "cutLibraryQuery": "Table Cut",
        "archiveNote": "6 verified individual drawings in MineralAtlas Diamond Shapes & Cuts.",
        "sources": ["roshanravan_jht", "clifford_smith_1908"],
    },
    {
        "id": "cut_evo_rose",
        "stageOrder": 3,
        "name": "Rose Cut & Double Rose Cut",
        "dateRange": "c. 1520 – 1900 (revived in 21st c.)",
        "primaryPeriods": ["Renaissance", "Baroque", "Rococo", "Georgian", "Victorian", "Ottoman Empire"],
        "structuralTraits": "Flat unfaceted base (single rose) or symmetrical domed base (double rose) topped by triangular facets radiating from a domed apex (Dutch 24-facet, Antwerp 6-facet, briolette-related). Designed for soft candlelight sparkle.",
        "tableRange": "None (domed apex)",
        "culet": "Flat base (single rose) or pointed apex (double rose)",
        "girdle": "Thin hand-shaped round, oval, pear, or irregular outline",
        "cutLibraryQuery": "Rose Cut",
        "archiveNote": "40 verified individual drawings (39 Rose Cut + 1 Double Rose) in Diamond Shapes & Cuts.",
        "sources": ["roshanravan_jht", "evans_1921"],
    },
    {
        "id": "cut_evo_mazarin",
        "stageOrder": 4,
        "name": "Mazarin Cut (Double-Cut Brilliant)",
        "dateRange": "c. 1640 – 1700",
        "primaryPeriods": ["Baroque"],
        "structuralTraits": "Early cushion-shaped brilliant with 17 crown facets (table + 8 bezel/corner + 8 star/upper facets) and large culet; credited historically to Cardinal Mazarin's workshop patronage.",
        "tableRange": "~40% – 50%",
        "culet": "Large open flat culet",
        "girdle": "Thick, rounded-square cushion outline",
        "cutLibraryQuery": "Mazarin",
        "archiveNote": "3 verified individual drawings in Diamond Shapes & Cuts.",
        "sources": ["roshanravan_jht", "tolkowsky_1919"],
    },
    {
        "id": "cut_evo_peruzzi",
        "stageOrder": 5,
        "name": "Peruzzi Cut (Triple-Cut Brilliant)",
        "dateRange": "c. 1690 – 1750",
        "primaryPeriods": ["Baroque", "Rococo", "Georgian"],
        "structuralTraits": "Expanded to 33 crown facets + 25 pavilion facets (58 total including culet) on a high-crowned cushion outline — direct ancestor of the Old Mine Cut.",
        "tableRange": "~40% – 48%",
        "culet": "Very large open culet",
        "girdle": "Irregular cushion outline",
        "cutLibraryQuery": "Peruzzi",
        "archiveNote": "3 verified individual drawings in Diamond Shapes & Cuts.",
        "sources": ["roshanravan_jht", "tolkowsky_1919"],
    },
    {
        "id": "cut_evo_old_mine",
        "stageOrder": 6,
        "name": "Old Mine Cut (OMC)",
        "dateRange": "c. 1720 – 1890",
        "primaryPeriods": ["Georgian", "Early / Romantic", "Grand / High Victorian"],
        "structuralTraits": "Hand-cleaved & hand-bruted cushion/squarish outline following rough octahedral shape; very high crown, small table, deep pavilion, blocky broad fire flashes, and large visible open culet.",
        "tableRange": "38% – 52%",
        "culet": "Large to very large open flat culet",
        "girdle": "Very thin to thick, hand-bruted / frosted",
        "cutLibraryQuery": "Old Mine",
        "archiveNote": "9 verified individual drawings in Diamond Shapes & Cuts (Old Cuts/Mine).",
        "sources": ["roshanravan_jht", "tolkowsky_1919"],
    },
    {
        "id": "cut_evo_old_european",
        "stageOrder": 7,
        "name": "Old European Cut (OEC)",
        "dateRange": "c. 1880 – 1930",
        "primaryPeriods": ["Late / Aesthetic", "Art Nouveau", "Belle Époque / Edwardian", "Art Deco"],
        "structuralTraits": "Enabled by motorized steam/electric bruting lathes producing truly circular outlines; retains high crown, small table, bold pastel checkerboard fire, and medium-to-large open culet.",
        "tableRange": "42% – 53%",
        "culet": "Medium to large open flat culet",
        "girdle": "Round, bruted/frosted, often thin-to-medium",
        "cutLibraryQuery": "Old European",
        "archiveNote": "26 verified individual drawings in Diamond Shapes & Cuts.",
        "sources": ["roshanravan_jht", "tolkowsky_1919"],
    },
    {
        "id": "cut_evo_transitional",
        "stageOrder": 8,
        "name": "Transitional Round Cut",
        "dateRange": "c. 1919 – 1945",
        "primaryPeriods": ["Art Deco", "Retro / WWII"],
        "structuralTraits": "Bridge between Old European and Modern Round Brilliant following Marcel Tolkowsky's 1919 optical analysis: larger table, lower crown, longer lower-girdle facets, and small-to-very-small culet.",
        "tableRange": "52% – 58%",
        "culet": "Small to very small (occasionally pointed)",
        "girdle": "Circular, bruted or early faceted",
        "cutLibraryQuery": "Transitional",
        "archiveNote": "23 verified individual drawings in Diamond Shapes & Cuts.",
        "sources": ["roshanravan_jht", "tolkowsky_1919"],
    },
    {
        "id": "cut_evo_step_deco",
        "stageOrder": 9,
        "name": "Art Deco Step & Geometric Cuts (Emerald, Asscher, Baguette, French, Carré)",
        "dateRange": "c. 1902 – 1940 (peak 1920s–30s)",
        "primaryPeriods": ["Belle Époque / Edwardian", "Art Deco", "Retro / WWII"],
        "structuralTraits": "Precision diamond sawing enabled crisp geometric step-cut architectures (Joseph Asscher 1902 patent, emerald cut, tapered baguettes, French cuts, calibré squares) emphasizing hall-of-mirrors clarity over busy sparkle.",
        "tableRange": "55% – 68%",
        "culet": "Keel line / small rectangular culet",
        "girdle": "Crisp straight edges & clipped octagonal corners",
        "cutLibraryQuery": "Emerald Cut",
        "archiveNote": "62 Emerald Cut + Asscher-Style + French Cut + Carré drawings in Diamond Shapes & Cuts.",
        "sources": ["roshanravan_jht"],
    },
    {
        "id": "cut_evo_modern_brilliant",
        "stageOrder": 10,
        "name": "Modern Round Brilliant & Contemporary Fancy Cuts",
        "dateRange": "c. 1940 – Present",
        "primaryPeriods": ["Mid-Century Modern", "Modernist", "Contemporary"],
        "structuralTraits": "57/58-facet mathematically proportioned round brilliant (Tolkowsky/GIA modern cut models) with crisp brilliance-fire balance, pointed culet, faceted/laser-inscribed girdle, plus Princess (1970s–80s), Radiant (1977), and laser-engineered specialty cuts.",
        "tableRange": "53% – 62%",
        "culet": "None / pointed (or very small)",
        "girdle": "Faceted or bruted, uniform symmetry",
        "cutLibraryQuery": "Round Brilliant",
        "archiveNote": "103 Round Brilliant + 73 Princess + 754 Specialty Cut drawings in Diamond Shapes & Cuts.",
        "sources": ["roshanravan_jht", "tolkowsky_1919"],
    },
]

IMPORTANT_HOUSES = [
    {"id": "house_castellani", "name": "Castellani", "country": "Italy (Rome / Naples / London)", "activePeriod": "1814 – 1930", "associatedPeriods": ["Archaeological Revival", "Grand / High Victorian"], "signatureTechniques": "Revived Etruscan micro-granulation, braided wire filigree, Roman micromosaics & matte bloomed gold.", "hallmarkNotes": "Interlocking double 'C' maker's mark.", "sourceId": "castellani_1871"},
    {"id": "house_giuliano", "name": "Carlo & Arthur Giuliano", "country": "United Kingdom / Italy", "activePeriod": "1860 – 1914", "associatedPeriods": ["Archaeological Revival", "Grand / High Victorian", "Late / Aesthetic"], "signatureTechniques": "Renaissance & Archaeological Revival polychrome enameling (piqué black/white/blue/green) with fine wirework and fringe pendants.", "hallmarkNotes": "Oval cartouche stamped 'C·G' or 'C&A·G'.", "sourceId": "clifford_smith_1908"},
    {"id": "house_tiffany", "name": "Tiffany & Co.", "country": "United States (New York)", "activePeriod": "1837 – Present", "associatedPeriods": ["Grand / High Victorian", "Late / Aesthetic", "Art Nouveau", "Art Deco", "Mid-Century Modern", "Contemporary"], "signatureTechniques": "Six-prong Tiffany solitaire setting (1886), American colored stones (kunzite, morganite, Montana sapphire, tanzanite, tsavorite), Louis Comfort Tiffany Art Nouveau enamel & Jean Schlumberger.", "hallmarkNotes": "Signed 'TIFFANY & CO.' with fineness/metal stamps.", "sourceId": "roshanravan_jht"},
    {"id": "house_lalique", "name": "René Lalique", "country": "France (Paris)", "activePeriod": "1885 – 1912 (Jewelry)", "associatedPeriods": ["Art Nouveau"], "signatureTechniques": "Plique-à-jour enamel, sculpted horn, molded opalescent glass, baroque pearls & surreal flora/fauna compositions.", "hallmarkNotes": "Stamped 'LALIQUE' with French eagle's head & lozenge mark.", "sourceId": "roshanravan_jht"},
    {"id": "house_faberge", "name": "House of Fabergé", "country": "Russia (St. Petersburg / Moscow)", "activePeriod": "1842 – 1918", "associatedPeriods": ["Russian Imperial", "Belle Époque / Edwardian", "Late / Aesthetic"], "signatureTechniques": "Translucent guilloché enamel over engine-turned gold/silver, multicolored gold alloys, carved hardstone animals & Imperial Easter Eggs.", "hallmarkNotes": "Cyrillic 'ФАБЕРЖЕ' / 'KF' with workmaster initials (Perkhin, Wigström, Holmström) & 56/72 zolotnik marks.", "sourceId": "roshanravan_jht"},
    {"id": "house_cartier", "name": "Cartier", "country": "France (Paris / London / New York)", "activePeriod": "1847 – Present", "associatedPeriods": ["Belle Époque / Edwardian", "Art Deco", "Egyptian Revival", "Retro / WWII", "Mid-Century Modern", "Contemporary"], "signatureTechniques": "Platinum Garland style, Art Deco geometric & Egyptian Revival jewels, Tutti Frutti Mughal-carved gems, Panthère onyx-spotted pavé & Mystery clocks.", "hallmarkNotes": "Signed 'Cartier' (Paris/London/NY) with individual workshop serial numbers & French dog/eagle heads.", "sourceId": "roshanravan_jht"},
    {"id": "house_vca", "name": "Van Cleef & Arpels", "country": "France (Paris)", "activePeriod": "1906 – Present", "associatedPeriods": ["Art Deco", "Retro / WWII", "Mid-Century Modern", "Contemporary"], "signatureTechniques": "Mystery Set (Serti Mystérieux, patented 1933), Minaudière vanity cases, Ludo honeycomb/briquette bracelets, Zip necklace & Alhambra.", "hallmarkNotes": "Signed 'Van Cleef & Arpels' or 'VCA' with numbered production records & French hallmarks.", "sourceId": "roshanravan_jht"},
    {"id": "house_boucheron", "name": "Boucheron", "country": "France (Place Vendôme, Paris)", "activePeriod": "1858 – Present", "associatedPeriods": ["Grand / High Victorian", "Art Nouveau", "Belle Époque / Edwardian", "Art Deco", "Contemporary"], "signatureTechniques": "First jeweler on Place Vendôme (1893); Question Mark clasp-free necklace, plique-à-jour enamel & architectural Art Deco rock crystal.", "hallmarkNotes": "Signed 'Boucheron Paris' with French maker lozenge.", "sourceId": "roshanravan_jht"},
    {"id": "house_chaumet", "name": "Chaumet", "country": "France (Paris)", "activePeriod": "1780 – Present", "associatedPeriods": ["Neoclassical", "Georgian", "Belle Époque / Edwardian", "Art Deco"], "signatureTechniques": "Official jeweler to Napoleon & Empress Joséphine; neoclassical diadems/tiaras, Belle Époque platinum aigrettes & Art Deco linear rings.", "hallmarkNotes": "Historical Nitot / Fossin / Morel / Joseph Chaumet signatures & French assay marks.", "sourceId": "roshanravan_jht"},
    {"id": "house_bulgari", "name": "Bulgari (Bvlgari)", "country": "Italy (Rome)", "activePeriod": "1884 – Present", "associatedPeriods": ["Art Deco", "Mid-Century Modern", "Postmodern / Power Jewelry", "Contemporary"], "signatureTechniques": "Bold polychrome cabochon combinations (emerald, ruby, sapphire, amethyst, turquoise), Serpenti tubogas, and Monete ancient coin mounts.", "hallmarkNotes": "Signed 'BVLGARI' with Italian 750 & provincial assay stamps.", "sourceId": "roshanravan_jht"},
    {"id": "house_winston", "name": "Harry Winston", "country": "United States (New York)", "activePeriod": "1932 – Present", "associatedPeriods": ["Retro / WWII", "Mid-Century Modern", "Contemporary"], "signatureTechniques": "Minimal-metal platinum wirework 'Winston Cluster' highlighting pear, marquise & round diamonds; historic stewardship of the Hope, Jonker & Star of Sierra Leone diamonds.", "hallmarkNotes": "Signed 'Winston' / 'HW' with PT950/PLAT stamps.", "sourceId": "roshanravan_jht"},
    {"id": "house_belperron", "name": "Suzanne Belperron", "country": "France (Paris)", "activePeriod": "1919 – 1974", "associatedPeriods": ["Art Deco", "Retro / WWII", "Mid-Century Modern"], "signatureTechniques": "Sculptural carved chalcedony, rock crystal & virgin gold settings; famous motto 'My style is my signature' (deliberately left most pieces unsigned).", "hallmarkNotes": "Generally unsigned; authentic works often carry Groëné et Darde or Darde et Fils French workshop marks.", "sourceId": "roshanravan_jht"},
    {"id": "house_boivin", "name": "Maison René Boivin", "country": "France (Paris)", "activePeriod": "1890 – 1991", "associatedPeriods": ["Art Deco", "Retro / WWII", "Mid-Century Modern"], "signatureTechniques": "Articulated starfish brooches, sculptural modernist forms designed by Jeanne Boivin, Suzanne Belperron & Juliette Moutard.", "hallmarkNotes": "Frequently unsigned; verified via archive drawings & French workshop hallmarks.", "sourceId": "roshanravan_jht"},
    {"id": "house_webb", "name": "David Webb", "country": "United States (New York)", "activePeriod": "1948 – Present", "associatedPeriods": ["Mid-Century Modern", "Space-Age / Pop / Bohemian", "Postmodern / Power Jewelry"], "signatureTechniques": "Bold hammered 18K gold & platinum animalier enamel bracelets (zebra, frog, lion, makara), carved coral, rock crystal & turquoise.", "hallmarkNotes": "Signed 'WEBB' or 'DAVID WEBB' with 18K/PLAT marks.", "sourceId": "roshanravan_jht"},
]

EXPLICIT_REVIVALS = [
    (
        "archaeological_revival",
        "Archaeological Revival",
        "revival_style",
        "Europe (Italy, UK & France)",
        "c. 1850 – 1885",
        1850,
        1885,
        "19th-century scholarly revival of Ancient Etruscan, Greek, Roman, and Byzantine goldsmithing led by Fortunato Pio Castellani, Augusto Castellani, and Carlo Giuliano following major Mediterranean excavations.",
    ),
    (
        "gothic_revival",
        "Gothic Revival",
        "revival_style",
        "Europe (UK & France)",
        "c. 1835 – 1875",
        1835,
        1875,
        "Architectural medieval revival championed by A.W.N. Pugin and François-Désiré Froment-Meurice, translating pointed arches, quatrefoils, cabochon gems, and polychrome champlevé enamel into Victorian jewels.",
    ),
    (
        "egyptian_revival",
        "Egyptian Revival",
        "revival_style",
        "Europe & North America",
        "1800s · 1870s · 1920s (Three Waves)",
        1800,
        1935,
        "Three distinct Western waves triggered by Napoleon's Egyptian campaign (1798), the Suez Canal opening (1869), and Howard Carter's discovery of Tutankhamun's tomb (1922) — evolving from 19th-c. yellow gold & enamel to 1920s platinum Art Deco plaques.",
    ),
]


def _find_enrichment(slug: str) -> dict[str, Any]:
    for key, val in PERIOD_ENRICHMENTS.items():
        if key in slug or slug in key:
            return val
    return {}


def parse_periods_from_timeline(timeline_readme: str) -> list[dict[str, Any]]:
    section_re = re.compile(
        r"^(##\s+[^\r\n]+)$|<details>\s*<summary>(.*?)</summary>(.*?)</details>",
        flags=re.M | re.S | re.I,
    )
    current_h2 = "General"
    periods: list[dict[str, Any]] = []
    seen: set[str] = set()

    for m in section_re.finditer(timeline_readme):
        if m.group(1):
            current_h2 = m.group(1).lstrip("#").strip()
            continue
        raw_title = re.sub(r"<[^>]+>", "", m.group(2)).strip()
        body = re.sub(r"<[^>]+>", "", m.group(3)).strip()
        if not raw_title or not body:
            continue
        clean_name = re.sub(r"\s*\([^)]*\)\s*$", "", raw_title).strip() or raw_title
        slug = re.sub(r"[^a-z0-9]+", "_", clean_name.lower()).strip("_")
        if slug in seen:
            continue
        seen.add(slug)

        dm = re.search(r"\(([^)]*(?:BCE|CE|\d{3,4}|Present|present|c\.)[^)]*)\)", raw_title)
        date_display = dm.group(1).strip() if dm else current_h2
        is_global = "parallel global" in current_h2.lower()
        is_movement = "artistic movement" in current_h2.lower() or any(
            w in clean_name.lower()
            for w in ("baroque", "rococo", "neoclassical", "art deco", "art nouveau", "arts & crafts", "modernist", "postmodern", "space-age")
        )
        taxonomy = "global_tradition" if is_global else ("artistic_movement" if is_movement else "political_era")
        region = (
            clean_name
            if is_global
            else (
                "Ancient Near East & Mediterranean"
                if "ancient" in current_h2.lower() or "classical" in current_h2.lower()
                else "Europe & North America"
            )
        )

        years = re.findall(r"(\d{3,5})\s*(BCE|CE)?", date_display, flags=re.I)
        start_y = None
        end_y = None
        if years:
            y0, era0 = int(years[0][0]), years[0][1].upper()
            start_y = -y0 if era0 == "BCE" or ("BCE" in date_display.upper() and "CE" not in date_display.upper()) else y0
            if len(years) >= 2:
                y1, era1 = int(years[-1][0]), years[-1][1].upper()
                end_y = -y1 if era1 == "BCE" else y1
            elif "present" in date_display.lower():
                end_y = 2026

        bullets = [ln.lstrip("-•* ").strip() for ln in body.splitlines() if ln.strip()]
        enr = _find_enrichment(slug)
        is_mourning = bool(
            enr.get("mourning")
            or any(w in (raw_title + " " + body).lower() for w in ("mourning", "jet", "hairwork", "sentimental", "memento mori"))
        )

        periods.append({
            "id": slug,
            "name": clean_name,
            "sectionGroup": current_h2,
            "taxonomyType": taxonomy,
            "regionGroup": region,
            "dateDisplay": date_display,
            "startYear": start_y,
            "endYear": end_y,
            "summary": " · ".join(bullets),
            "highlights": bullets,
            "metalsAndAlloys": enr.get("metals", []),
            "gemstones": enr.get("gemstones", []),
            "diamondCuts": enr.get("diamondCuts", []),
            "settings": enr.get("settings", []),
            "manufacturingTechniques": enr.get("manufacturing", []),
            "enamelingTechniques": enr.get("enameling", []),
            "motifs": enr.get("motifs", []),
            "jewelryForms": enr.get("forms", []),
            "hallmarkingNotes": enr.get("hallmarking", "Varies by region and guild jurisdiction; verify with statutory assay records."),
            "authenticationConsiderations": enr.get("authentication", "Evaluate alloy, setting construction, cutting style, tool marks, and wear holistically; never authenticate from a single trait."),
            "reproductionsAndAlterations": enr.get("reproductions", "Watch for later revivals, conversions, replaced gemstones, or modern cast copies."),
            "overlappingPeriods": enr.get("overlaps", []),
            "revivalStyles": enr.get("revivals", []),
            "isMourningRelevant": is_mourning,
            "sourceIds": enr.get("sources", ["roshanravan_jht"]),
        })

    # Add explicit Revival movement profiles so users can browse & compare revivals directly
    for rid, rname, rtax, rreg, rdate, rstart, rend, rsum in EXPLICIT_REVIVALS:
        if rid in seen:
            continue
        seen.add(rid)
        enr = _find_enrichment(rid)
        periods.append({
            "id": rid,
            "name": rname,
            "sectionGroup": "Revival Movements",
            "taxonomyType": rtax,
            "regionGroup": rreg,
            "dateDisplay": rdate,
            "startYear": rstart,
            "endYear": rend,
            "summary": rsum,
            "highlights": [rsum],
            "metalsAndAlloys": enr.get("metals", []),
            "gemstones": enr.get("gemstones", []),
            "diamondCuts": enr.get("diamondCuts", []),
            "settings": enr.get("settings", []),
            "manufacturingTechniques": enr.get("manufacturing", []),
            "enamelingTechniques": enr.get("enameling", []),
            "motifs": enr.get("motifs", []),
            "jewelryForms": enr.get("forms", []),
            "hallmarkingNotes": enr.get("hallmarking", ""),
            "authenticationConsiderations": enr.get("authentication", ""),
            "reproductionsAndAlterations": enr.get("reproductions", ""),
            "overlappingPeriods": enr.get("overlaps", []),
            "revivalStyles": enr.get("revivals", []),
            "isMourningRelevant": False,
            "sourceIds": enr.get("sources", ["roshanravan_jht"]),
        })

    return periods


def write_sqlite(db_path: pathlib.Path, dataset: dict[str, Any]) -> int:
    db_path.parent.mkdir(parents=True, exist_ok=True)
    if db_path.exists():
        db_path.unlink()
    conn = sqlite3.connect(str(db_path))
    conn.execute("PRAGMA foreign_keys = ON")
    conn.executescript(
        """
        CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL);
        CREATE TABLE sources (id TEXT PRIMARY KEY, title TEXT NOT NULL, author TEXT NOT NULL, year TEXT NOT NULL, tier TEXT NOT NULL, license TEXT NOT NULL);
        CREATE TABLE periods (
            id TEXT PRIMARY KEY, name TEXT NOT NULL, taxonomy_type TEXT NOT NULL, region_group TEXT NOT NULL,
            date_display TEXT NOT NULL, start_year INTEGER, end_year INTEGER, summary TEXT NOT NULL,
            hallmarking_notes TEXT NOT NULL, authentication_notes TEXT NOT NULL, reproductions_notes TEXT NOT NULL,
            is_mourning_relevant INTEGER NOT NULL, payload_json TEXT NOT NULL
        );
        CREATE TABLE cut_evolution (
            id TEXT PRIMARY KEY, stage_order INTEGER NOT NULL, name TEXT NOT NULL, date_range TEXT NOT NULL,
            structural_traits TEXT NOT NULL, cut_library_query TEXT NOT NULL, payload_json TEXT NOT NULL
        );
        CREATE TABLE makers_houses (
            id TEXT PRIMARY KEY, name TEXT NOT NULL, country TEXT NOT NULL, active_period TEXT NOT NULL,
            signature_techniques TEXT NOT NULL, source_id TEXT NOT NULL REFERENCES sources(id)
        );
        CREATE VIRTUAL TABLE history_fts USING fts4(entity_type, entity_id, title, body);
        """
    )
    for s in dataset["sources"]:
        conn.execute("INSERT INTO sources VALUES (?, ?, ?, ?, ?, ?)", (s["id"], s["title"], s["author"], s["year"], s["tier"], s["license"]))
    for p in dataset["periods"]:
        conn.execute(
            "INSERT INTO periods VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            (
                p["id"], p["name"], p["taxonomyType"], p["regionGroup"], p["dateDisplay"], p["startYear"], p["endYear"],
                p["summary"], p["hallmarkingNotes"], p["authenticationConsiderations"], p["reproductionsAndAlterations"],
                1 if p["isMourningRelevant"] else 0, json.dumps(p, ensure_ascii=False),
            ),
        )
        body = " ".join([p["summary"], " ".join(p["metalsAndAlloys"]), " ".join(p["gemstones"]), " ".join(p["diamondCuts"]), " ".join(p["motifs"])])
        conn.execute("INSERT INTO history_fts VALUES (?, ?, ?, ?)", ("period", p["id"], f"{p['name']} ({p['dateDisplay']})", body))
    for c in dataset["cutEvolution"]:
        conn.execute(
            "INSERT INTO cut_evolution VALUES (?, ?, ?, ?, ?, ?, ?)",
            (c["id"], c["stageOrder"], c["name"], c["dateRange"], c["structuralTraits"], c["cutLibraryQuery"], json.dumps(c, ensure_ascii=False)),
        )
        conn.execute("INSERT INTO history_fts VALUES (?, ?, ?, ?)", ("cut_evolution", c["id"], c["name"], c["structuralTraits"]))
    for h in dataset["houses"]:
        conn.execute(
            "INSERT INTO makers_houses VALUES (?, ?, ?, ?, ?, ?)",
            (h["id"], h["name"], h["country"], h["activePeriod"], h["signatureTechniques"], h["sourceId"]),
        )
        conn.execute("INSERT INTO history_fts VALUES (?, ?, ?, ?)", ("house", h["id"], h["name"], f"{h['country']} {h['signatureTechniques']}"))
    conn.execute("INSERT INTO meta VALUES ('schema_version', '2')")
    conn.execute("INSERT INTO meta VALUES ('built_utc', ?)", (datetime.datetime.now(datetime.timezone.utc).isoformat(),))
    conn.commit()
    assert conn.execute("PRAGMA integrity_check").fetchone()[0] == "ok"
    assert not conn.execute("PRAGMA foreign_key_check").fetchall()
    conn.close()
    return db_path.stat().st_size


def build_jewelry_history_assets(
    github_snapshot: pathlib.Path,
    public_json_out: pathlib.Path,
    private_sqlite_out: pathlib.Path | None = None,
) -> dict[str, Any]:
    docs = json.loads(github_snapshot.read_text(encoding="utf-8"))
    timeline_readme = docs.get("jewelry-history-timeline", {}).get("files", {}).get("README.md", "")
    periods = parse_periods_from_timeline(timeline_readme)
    dataset = {
        "schema": 1,
        "author": "Farshid Roshanravan",
        "generatedUtc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
        "sources": SOURCES,
        "periods": periods,
        "cutEvolution": HISTORICAL_DIAMOND_CUT_EVOLUTION,
        "houses": IMPORTANT_HOUSES,
    }
    public_json_out.parent.mkdir(parents=True, exist_ok=True)
    public_json_out.write_text(json.dumps(dataset, indent=2, ensure_ascii=False), encoding="utf-8")

    sqlite_bytes = 0
    if private_sqlite_out is not None:
        sqlite_bytes = write_sqlite(private_sqlite_out, dataset)

    return {
        "periods": len(periods),
        "western_and_revivals": sum(1 for p in periods if p["taxonomyType"] != "global_tradition"),
        "global_traditions": sum(1 for p in periods if p["taxonomyType"] == "global_tradition"),
        "cut_evolution_stages": len(HISTORICAL_DIAMOND_CUT_EVOLUTION),
        "houses": len(IMPORTANT_HOUSES),
        "sources": len(SOURCES),
        "public_json_bytes": public_json_out.stat().st_size,
        "private_sqlite_bytes": sqlite_bytes,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Build MineralAtlas v0.7.3 Jewelry History Atlas assets.")
    parser.add_argument(
        "--github-snapshot",
        type=pathlib.Path,
        default=pathlib.Path(".local/scientific-resources/owner-github-snapshot/github_full_docs.json"),
    )
    parser.add_argument(
        "--public-json",
        type=pathlib.Path,
        default=pathlib.Path("app/src/main/assets/knowledge/jewelry_history.json"),
    )
    parser.add_argument(
        "--private-sqlite",
        type=pathlib.Path,
        default=pathlib.Path(".local/private-v02/laboratories/jewelry_history.sqlite"),
    )
    args = parser.parse_args()
    summary = build_jewelry_history_assets(args.github_snapshot, args.public_json, args.private_sqlite)
    print(json.dumps(summary, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
