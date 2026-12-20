package com.roshanravan.mineralatlas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class JewelryWorkspaceItem(
    val title: String,
    val subtitle: String,
    val glyph: ScienceGlyph,
    val tool: Toolkit,
    val query: String = "",
)

private data class JewelryWorkspaceSection(
    val title: String,
    val subtitle: String,
    val items: List<JewelryWorkspaceItem>,
)

private val JEWELRY_WORKSPACE_SECTIONS = listOf(
    JewelryWorkspaceSection(
        title = "Precious Metals & Metallurgy",
        subtitle = "Gold, silver, platinum, palladium, karat & fineness, historical purity systems & testing",
        items = listOf(
            JewelryWorkspaceItem(
                "Precious Metals & Alloy Calculators (15)",
                "Value, Karat/Fineness/Zolotnik/Loth, pure content, dilution, enrichment, mixed karat, scrap & refining",
                ScienceGlyph.Scale,
                Toolkit.PreciousMetalsLab,
                "cat:metals",
            ),
            JewelryWorkspaceItem(
                "Precious Metals Scientific Reference (31 Alloys)",
                "Gold, silver, platinum & palladium densities, melting ranges, compact textual purity stamps & XRF/assay limits",
                ScienceGlyph.Book,
                Toolkit.PreciousMetalsLab,
                "subtool:reference",
            ),
        ),
    ),
    JewelryWorkspaceSection(
        title = "Professional Jeweler's Calculators",
        subtitle = "All 60 scientifically validated jewelry engineering, sizing & fabrication calculators",
        items = listOf(
            JewelryWorkspaceItem(
                "Bracelets & Bangles (7 Calculators)",
                "Size converter, circular/Ramanujan oval bangle size & weight, tennis bracelet, link, resize & beaded",
                ScienceGlyph.Scale,
                Toolkit.PreciousMetalsLab,
                "cat:bracelets",
            ),
            JewelryWorkspaceItem(
                "Necklaces & Chains (8 Calculators)",
                "Length reference, chain weight, diamond rivière, graduated layout, bead & multi-strand, resizing",
                ScienceGlyph.Pearl,
                Toolkit.PreciousMetalsLab,
                "cat:necklaces",
            ),
            JewelryWorkspaceItem(
                "Earrings & Pairs (5 Calculators)",
                "Diamond stud, solid/hollow hoop torus weight, inside-out hoop, pair & user-tolerance matching",
                ScienceGlyph.Diamond,
                Toolkit.PreciousMetalsLab,
                "cat:earrings",
            ),
            JewelryWorkspaceItem(
                "Rings, Eternity & Settings (8 Calculators)",
                "Ring band weight (4 profiles), resizing, eternity/half-eternity, halo, pavé, channel & bezel neutral-axis",
                ScienceGlyph.Convert,
                Toolkit.PreciousMetalsLab,
                "cat:rings",
            ),
            JewelryWorkspaceItem(
                "Manufacturing, Bench & Casting (11 Calculators)",
                "Wire weight & ASTM AWG/SWG, sheet, tube, wax-to-metal, shrinkage, yield, jump rings, cost & markup vs. margin",
                ScienceGlyph.Scale,
                Toolkit.PreciousMetalsLab,
                "cat:manufacturing",
            ),
            JewelryWorkspaceItem(
                "Plating & Faraday Electrochemistry (6 Calculators)",
                "Coating thickness (µm/nm/µin), metal qty, surface area, cost, current density & Faraday deposition time",
                ScienceGlyph.Treatment,
                Toolkit.PreciousMetalsLab,
                "cat:plating",
            ),
            JewelryWorkspaceItem(
                "International Ring Size Converter",
                "US/CA, UK/AU, EU/ISO, Japan/China/Switzerland sizes, inside diameter & circumference",
                ScienceGlyph.Convert,
                Toolkit.RingSize,
            ),
        ),
    ),
    JewelryWorkspaceSection(
        title = "Jewelry Design & Construction",
        subtitle = "Styles, settings, interactive anatomy, chains, clasps & structural findings",
        items = listOf(
            JewelryWorkspaceItem(
                "Jewelry Styles & Models Atlas (68 Forms)",
                "Rings, earrings, necklaces, bracelets, brooches, pendants & regalia with historical context",
                ScienceGlyph.Book,
                Toolkit.JewelryDesignAtlas,
                "section:styles",
            ),
            JewelryWorkspaceItem(
                "Gemstone Setting Atlas & Comparison (25 Settings)",
                "Prong, bezel, pavé, channel, flush, invisible, tension & antique settings with side-by-side comparison",
                ScienceGlyph.Diamond,
                Toolkit.JewelryDesignAtlas,
                "section:settings",
            ),
            JewelryWorkspaceItem(
                "Interactive Jewelry Anatomy (10 Diagrams · 50 Hotspots)",
                "Pinch-to-zoom structural anatomy of rings, prongs, bezels, bangles, chains, earrings, brooches & clasps",
                ScienceGlyph.Crystal,
                Toolkit.JewelryDesignAtlas,
                "subtool:anatomy",
            ),
            JewelryWorkspaceItem(
                "Chain Styles & Link Constructions (21 Chains)",
                "Cable, curb, Cuban, Figaro, rope, Byzantine, wheat, snake, box, herringbone, Omega & Franco",
                ScienceGlyph.Scale,
                Toolkit.JewelryDesignAtlas,
                "section:chains",
            ),
            JewelryWorkspaceItem(
                "Clasps, Findings & Mechanisms (24 Profiles)",
                "Lobster, spring ring, box, toggle, bayonet, antique C-clasp, trombone, leverback, omega & bails",
                ScienceGlyph.Convert,
                Toolkit.JewelryDesignAtlas,
                "section:clasps",
            ),
        ),
    ),
    JewelryWorkspaceSection(
        title = "Manufacturing & Surface Treatments",
        subtitle = "Goldsmithing, casting, enameling, surface finishes & electroplating",
        items = listOf(
            JewelryWorkspaceItem(
                "Manufacturing & Decorative Techniques (22) + Enameling (8)",
                "Lost-wax casting, die striking, filigree, granulation, milgrain, mokume-gane, cloisonné, champlevé & plique-à-jour",
                ScienceGlyph.Book,
                Toolkit.JewelryDesignAtlas,
                "section:techniques",
            ),
            JewelryWorkspaceItem(
                "Metal Surface Finish Atlas (22 Finishes)",
                "Mechanical, decorative & chemical finishes: high polish, satin, Florentine, hammered, guilloché & oxidized",
                ScienceGlyph.Color,
                Toolkit.JewelryDesignAtlas,
                "section:finishes",
            ),
            JewelryWorkspaceItem(
                "Plating, Coatings & Surface Treatments (18 Profiles)",
                "Solid alloys, gold-filled, RGP, Sheffield plate, rhodium, vermeil, PVD, DLC, e-coating & fire gilding",
                ScienceGlyph.Treatment,
                Toolkit.JewelryDesignAtlas,
                "section:plating",
            ),
        ),
    ),
    JewelryWorkspaceSection(
        title = "Jewelry History & Education",
        subtitle = "42 global & Western eras, period ID, famous houses, antique cuts & 2011 presentation",
        items = listOf(
            JewelryWorkspaceItem(
                "Jewelry History Atlas & Timeline (42 Eras)",
                "Western eras, revival styles, 11 global traditions, Mourning track & side-by-side comparison",
                ScienceGlyph.Book,
                Toolkit.JewelryHistory,
            ),
            JewelryWorkspaceItem(
                "Jewelry Period Identification Assistant",
                "Component-level evidence evaluation for period attribution, revivals, alterations & composites",
                ScienceGlyph.Lens,
                Toolkit.PeriodAssistant,
            ),
            JewelryWorkspaceItem(
                "Important Jewelry Houses & Designers (14 Maisons)",
                "Castellani, Giuliano, Tiffany, Lalique, Fabergé, Cartier, Van Cleef & Arpels, Bulgari & more",
                ScienceGlyph.Book,
                Toolkit.JewelryHistory,
                "subtool:houses",
            ),
            JewelryWorkspaceItem(
                "Historical Diamond Cut Evolution (10 Stages)",
                "Point, Table, Rose, Mazarin, Peruzzi, Old Mine, Old European, Transitional & Modern Brilliants",
                ScienceGlyph.Diamond,
                Toolkit.JewelryHistory,
                "subtool:cuts",
            ),
            JewelryWorkspaceItem(
                "Periods of Vintage & Estate Jewelry",
                "Original 2011 educational reference by Farshid Roshanravan covering 9 historical jewelry eras",
                ScienceGlyph.Book,
                Toolkit.JewelryDesignAtlas,
                "subtool:presentation",
            ),
            JewelryWorkspaceItem(
                "Birthstones, Anniversaries & Gemstone Traditions",
                "Modern, traditional & regional birthstones, 31 wedding anniversaries, zodiac/Navaratna/day lore & folklore",
                ScienceGlyph.Crystal,
                Toolkit.BirthstonesTraditions,
            ),
            JewelryWorkspaceItem(
                "Interactive Jewelry Gift Finder",
                "Filter gemstones & metals by occasion, birth month, anniversary year, everyday durability & color",
                ScienceGlyph.Diamond,
                Toolkit.BirthstonesTraditions,
                "subtool:gift",
            ),
            JewelryWorkspaceItem(
                "Interactive Knowledge Maps (Jewelry & History)",
                "Overhauled radial & hierarchical visual mind maps linked directly to MineralAtlas tools",
                ScienceGlyph.KnowledgeMap,
                Toolkit.KnowledgeMaps,
            ),
        ),
    ),
    JewelryWorkspaceSection(
        title = "Professional Jewelry Examination",
        subtitle = "Multi-component dossiers, description builder, condition, repairs, provenance & PDF reports",
        items = listOf(
            JewelryWorkspaceItem(
                "Unified Professional Examination Workbench",
                "Shared Jewelry Record, multi-stone & metal dossiers, Appraisal Companion, condition/repairs, reviewed exports & PDF/JSON",
                ScienceGlyph.Book,
                Toolkit.ExaminationWorkbench,
            ),
            JewelryWorkspaceItem(
                "Dealer Inventory, Memo & Consignment Workbench",
                "Shared-record inventory, incoming/outgoing memo & consignment ledger, parcel reconciliation, ownership vs. custody & settlements",
                ScienceGlyph.Scale,
                Toolkit.DealerWorkbench,
            ),
            JewelryWorkspaceItem(
                "Trade Credit & Counterparty Risk",
                "Checked integer exposure ledger, historical as-of aging, partial memo-to-invoice conversion & separate currency totals",
                ScienceGlyph.Scale,
                Toolkit.TradeCredit,
            ),
            JewelryWorkspaceItem(
                "Brokerage & Trade Contract",
                "Flat, progressive & whole-amount commissions, deterministic multi-broker splits & evidence-reconciled settlement",
                ScienceGlyph.Book,
                Toolkit.BrokerageContract,
            ),
            JewelryWorkspaceItem(
                "AML / KYC Organizational Companion",
                "Structured zero-free-text KYC checklists, scoped encrypted vault references & user-defined review threshold flags",
                ScienceGlyph.Lens,
                Toolkit.AmlKycCompanion,
            ),
            JewelryWorkspaceItem(
                "Trade Disclosure & Misnomer Checker",
                "U.S. FTC 16 CFR Part 23 advisory disclosure review, treatment contradiction detection & misnomer cautions",
                ScienceGlyph.Treatment,
                Toolkit.TradeDisclosure,
            ),
            JewelryWorkspaceItem(
                "Professional Jewelry Description Builder",
                "Structured 28-field offline description composer separating Observed, Measured, Estimated & Reported facts",
                ScienceGlyph.Book,
                Toolkit.JewelryDesignAtlas,
                "subtool:description",
            ),
            JewelryWorkspaceItem(
                "Gemstone & Diamond Inclusion Plotter",
                "Crown & Pavilion plotting reusing 2,270 vector cut templates (392 C+P pairs) with PNG/SVG/PDF export",
                ScienceGlyph.Inclusion,
                Toolkit.InclusionPlotter,
            ),
        ),
    ),
)

private fun featureIdForJewelryWorkspaceItem(item: JewelryWorkspaceItem): String {
    if (item.query.isNotBlank()) {
        val exact = FeatureRegistry.allFeatures.firstOrNull {
            val d = it.destination
            d is UniversalDestination.Tool && d.toolkitName == item.tool.name && d.subtoolId == item.query
        }
        if (exact != null) return exact.id
    }
    return featureIdForToolkit(item.tool)
}

/**
 * Dedicated Jewelry Workspace (MineralAtlas Part A — 6-Workspace Architecture).
 *
 * Shares the exact single underlying implementation for every tool via canonical `Toolkit`
 * destinations & subtool deep links — zero duplicated engines, databases, or saved records.
 */
@Composable
internal fun JewelryWorkspaceHome(
    pins: List<Toolkit>,
    onPins: (List<Toolkit>) -> Unit,
    homePinnedIds: Set<String> = emptySet(),
    onToggleHomePin: (String) -> Unit = {},
    onOpenTool: (Toolkit, String) -> Unit,
    onSearch: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            UniversalSearchBarTrigger(
                placeholder = "Search jewelry calculators, metals, settings & eras...",
                onClick = onSearch,
            )
        }
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Jewelry Workspace", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Precious metals, 60 validated jeweler's calculators, 208 design/setting/manufacturing profiles, jewelry history & professional examination — 100% offline.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        item {
            PinnedTools(PinSurface.Jewelry, pins, onPins) { tool -> onOpenTool(tool, "") }
        }
        JEWELRY_WORKSPACE_SECTIONS.forEach { section ->
            item(key = "hdr_${section.title}") {
                Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(section.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(section.items, key = { "${section.title}_${it.title}" }) { item ->
                val pinId = remember(item) { featureIdForJewelryWorkspaceItem(item) }
                OutlinedCard(
                    onClick = { onOpenTool(item.tool, item.query) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ListItem(
                        headlineContent = { Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text(item.subtitle, style = MaterialTheme.typography.bodySmall) },
                        leadingContent = { ScienceIcon(item.glyph, Modifier.size(28.dp)) },
                        trailingContent = {
                            PinToggleIconButton(
                                isPinned = pinId in homePinnedIds,
                                label = item.title,
                                onToggle = { onToggleHomePin(pinId) },
                            )
                        },
                    )
                }
            }
        }
    }
}
