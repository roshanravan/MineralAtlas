package com.roshanravan.mineralatlas

/**
 * Pure Kotlin (zero Android imports) Scientifically Verified Bidirectional Relationship Registry
 * linking MineralAtlas's 91 Gemstone Profiles (`gemstone_encyclopedia.json`) to verified
 * Mineral Encyclopedia records (`science.sqlite`, 4,144 minerals).
 *
 * Scientific governance rules:
 * - Every mapping has been audited against actual records in `science.sqlite`.
 * - Distinguishes mineral species, gemstone varieties, mineraloids, solid-solution series,
 *   mineral groups, and rock/mineral aggregates.
 * - Organic gem materials (Amber, Coral, Pearl, Whitby Jet, Ammolite), natural glasses
 *   (Moldavite, Obsidian), and synthetic/simulant references (Synthetic Moissanite, Cubic
 *   Zirconia, Synthetic Emerald) intentionally carry ZERO forced mineral profile links.
 */

internal enum class GemMineralRelationType(val label: String) {
    MineralSpecies("Mineral species"),
    GemstoneVariety("Variety"),
    Mineraloid("Mineraloid"),
    SolidSolutionSeries("Solid-solution series"),
    MineralGroup("Mineral group"),
    MineralAggregate("Mineral / rock aggregate"),
    Organic("Organic gem material"),
    NaturalGlass("Natural glass"),
    SyntheticReference("Synthetic / simulant reference"),
}

internal data class MineralTargetLink(
    /** Exact canonical `mineral.name` in `science.sqlite` (resolved via exact lookup at runtime). */
    val mineralName: String,
    /** Human-readable relationship role (e.g., "Primary mineral species", "Series end-member", "Primary constituent"). */
    val role: String,
    /** True when this is the primary recommended mineral profile link shown near the gemstone heading. */
    val isPrimary: Boolean = true,
)

internal data class GemMineralMapping(
    val gemId: String,
    val relationType: GemMineralRelationType,
    /** Concise scientifically accurate subtitle avoiding redundancy like "Corundum (Corundum)". */
    val relationshipSubtitle: String,
    /** Verified mineral profile targets in `science.sqlite`; empty for non-mineral / organic / synthetic gems. */
    val mineralLinks: List<MineralTargetLink>,
    /** Optional explanation when no single mineral profile link applies. */
    val scientificNote: String? = null,
)

internal data class RelatedGemstoneLink(
    val gem: GemstoneProfile,
    val relationType: GemMineralRelationType,
    val roleLabel: String,
)

internal object GemMineralRelationshipRegistry {

    private fun species(gemId: String, mineral: String, subtitle: String = "Mineral species"): GemMineralMapping =
        GemMineralMapping(
            gemId = gemId,
            relationType = GemMineralRelationType.MineralSpecies,
            relationshipSubtitle = subtitle,
            mineralLinks = listOf(MineralTargetLink(mineral, "Mineral species", isPrimary = true)),
        )

    private fun variety(gemId: String, mineral: String, subtitle: String = "Variety of $mineral"): GemMineralMapping =
        GemMineralMapping(
            gemId = gemId,
            relationType = GemMineralRelationType.GemstoneVariety,
            relationshipSubtitle = subtitle,
            mineralLinks = listOf(MineralTargetLink(mineral, "Variety of $mineral", isPrimary = true)),
        )

    private fun series(gemId: String, subtitle: String, vararg members: Pair<String, String>): GemMineralMapping =
        GemMineralMapping(
            gemId = gemId,
            relationType = GemMineralRelationType.SolidSolutionSeries,
            relationshipSubtitle = subtitle,
            mineralLinks = members.mapIndexed { idx, (name, role) ->
                MineralTargetLink(name, role, isPrimary = idx == 0)
            },
        )

    private fun aggregate(gemId: String, subtitle: String, vararg members: Pair<String, String>): GemMineralMapping =
        GemMineralMapping(
            gemId = gemId,
            relationType = GemMineralRelationType.MineralAggregate,
            relationshipSubtitle = subtitle,
            mineralLinks = members.mapIndexed { idx, (name, role) ->
                MineralTargetLink(name, role, isPrimary = idx == 0)
            },
        )

    private fun nonMineral(
        gemId: String,
        type: GemMineralRelationType,
        subtitle: String,
        note: String,
    ): GemMineralMapping = GemMineralMapping(
        gemId = gemId,
        relationType = type,
        relationshipSubtitle = subtitle,
        mineralLinks = emptyList(),
        scientificNote = note,
    )

    val allMappings: List<GemMineralMapping> = listOf(
        // Corundum
        variety("gem_ruby", "Corundum"),
        variety("gem_blue_sapphire", "Corundum"),
        variety("gem_padparadscha", "Corundum"),
        variety("gem_fancy_sapphire", "Corundum"),
        // Beryl
        variety("gem_emerald", "Beryl"),
        variety("gem_aquamarine", "Beryl"),
        variety("gem_morganite", "Beryl"),
        variety("gem_heliodor", "Beryl"),
        variety("gem_red_beryl", "Beryl"),
        variety("gem_goshenite", "Beryl"),
        // Diamond
        species("gem_diamond", "Diamond", "Native carbon mineral species"),
        // Chrysoberyl
        variety("gem_alexandrite", "Chrysoberyl"),
        variety("gem_cats_eye_chrysoberyl", "Chrysoberyl", "Chatoyant variety of Chrysoberyl"),
        species("gem_chrysoberyl_yellow", "Chrysoberyl", "Mineral species (Chrysoberyl)"),
        // Spinel
        species("gem_spinel", "Spinel", "Spinel-group mineral species"),
        variety("gem_spinel_cobalt", "Spinel", "Cobalt-colored variety of Spinel"),
        // Tourmaline supergroup (solid-solution species)
        series(
            "gem_paraiba",
            "Copper-bearing Tourmaline supergroup (Elbaite / Liddicoatite)",
            "Elbaite" to "Primary Tourmaline species",
            "Liddicoatite" to "Ca-rich Tourmaline species",
            "Tourmaline group" to "Mineral supergroup",
        ),
        series(
            "gem_rubellite",
            "Pink-to-red variety of Tourmaline (chiefly Elbaite)",
            "Elbaite" to "Primary Tourmaline species",
            "Tourmaline group" to "Mineral supergroup",
        ),
        series(
            "gem_indicolite",
            "Blue, green & chrome varieties of Tourmaline (Elbaite / Dravite)",
            "Elbaite" to "Primary Tourmaline species",
            "Dravite" to "Mg-rich chrome Tourmaline species",
            "Tourmaline group" to "Mineral supergroup",
        ),
        // Garnet group (species & solid-solution series)
        variety("gem_tsavorite", "Grossular", "Green variety of Grossular (Garnet group)"),
        variety("gem_hessonite", "Grossular", "Cinnamon variety of Grossular (Garnet group)"),
        variety("gem_demantoid", "Andradite", "Green variety of Andradite (Garnet group)"),
        variety("gem_mandarin_spessartine", "Spessartine", "Orange variety of Spessartine (Garnet group)"),
        series(
            "gem_rhodolite_pyrope_almandine",
            "Pyrope–Almandine solid-solution series (Garnet group)",
            "Pyrope" to "Mg end-member",
            "Almandine" to "Fe end-member",
        ),
        series(
            "gem_garnet_color_change",
            "Pyrope–Spessartine solid-solution series (Garnet group)",
            "Pyrope" to "Mg end-member",
            "Spessartine" to "Mn end-member",
        ),
        series(
            "gem_garnet_malaya",
            "Pyrope–Spessartine (–Almandine) series (Garnet group)",
            "Pyrope" to "Mg end-member",
            "Spessartine" to "Mn end-member",
            "Almandine" to "Minor Fe component",
        ),
        // Topaz
        variety("gem_imperial_topaz", "Topaz", "Cr-bearing variety of Topaz"),
        variety("gem_blue_topaz", "Topaz"),
        // Quartz & microcrystalline quartz
        variety("gem_amethyst", "Quartz"),
        variety("gem_citrine_ametrine", "Quartz", "Yellow & bi-color varieties of Quartz"),
        variety("gem_chalcedony_chrysoprase", "Quartz", "Cryptocrystalline variety of Quartz (Chalcedony)"),
        variety("gem_heliotrope_bloodstone", "Quartz", "Cryptocrystalline Quartz (Chalcedony / Jasper)"),
        variety("gem_tigers_eye", "Quartz", "Chatoyant fibrous Quartz pseudomorph"),
        variety("gem_rose_smoky_quartz", "Quartz"),
        aggregate(
            "gem_chrysocolla_chalcedony",
            "Aggregate of cryptocrystalline Quartz & Chrysocolla",
            "Quartz" to "Silica host",
            "Chrysocolla" to "Coloring copper silicate",
        ),
        aggregate(
            "gem_aventurine_quartz",
            "Quartzite aggregate with Cr-bearing Muscovite (Fuchsite)",
            "Quartz" to "Primary mineral host",
            "Muscovite" to "Aventurescent mica platelets",
        ),
        // Opal (mineraloid)
        GemMineralMapping(
            gemId = "gem_opal",
            relationType = GemMineralRelationType.Mineraloid,
            relationshipSubtitle = "Amorphous / disordered hydrated silica mineraloid",
            mineralLinks = listOf(MineralTargetLink("Opal", "Mineraloid profile", isPrimary = true)),
        ),
        // Jade
        species("gem_jadeite", "Jadeite", "Pyroxene mineral species (Jadeite Jade)"),
        series(
            "gem_nephrite",
            "Interlocking Actinolite–Tremolite amphibole aggregate (Nephrite Jade)",
            "Actinolite" to "Fe-bearing Amphibole end-member",
            "Tremolite" to "Mg-rich Amphibole end-member",
        ),
        // Zoisite & Olivine & Zircon
        variety("gem_tanzanite", "Zoisite", "Blue-violet variety of Zoisite"),
        series(
            "gem_peridot",
            "Gem variety of the Forsterite–Fayalite solid-solution series (Olivine)",
            "Forsterite" to "Mg-dominant Olivine species",
            "Olivine series" to "Olivine solid-solution series",
        ),
        species("gem_zircon", "Zircon", "Nesosilicate mineral species"),
        variety("gem_zircon_hyacinth", "Zircon", "Metamict / radiation-damaged low Zircon"),
        // Feldspar group
        series(
            "gem_moonstone",
            "Adularescent Orthoclase–Albite feldspar intergrowth",
            "Orthoclase" to "Primary K-feldspar host",
            "Albite" to "Exsolved Na-feldspar lamellae",
        ),
        species("gem_labradorite", "Labradorite", "Plagioclase feldspar intermediate species"),
        series(
            "gem_sunstone",
            "Aventurescent Oligoclase / Labradorite plagioclase feldspar",
            "Oligoclase" to "Primary Oregon/aventurescent plagioclase",
            "Labradorite" to "Ca-rich Oregon sunstone plagioclase",
        ),
        variety("gem_amazonite", "Microcline", "Blue-green variety of Microcline feldspar"),
        // Ornamental & Collector Mineral Species
        species("gem_turquoise", "Turquoise", "Hydrous copper aluminum phosphate species"),
        aggregate(
            "gem_lapis_lazuli",
            "Ornamental rock aggregate (Lazurite + Calcite + Pyrite)",
            "Lazurite" to "Primary blue feldspathoid constituent",
            "Calcite" to "White matrix constituent",
            "Pyrite" to "Metallic brassy accessory",
        ),
        species("gem_malachite", "Malachite", "Basic copper carbonate mineral species"),
        variety("gem_kunzite", "Spodumene", "Pink–lilac variety of Spodumene"),
        variety("gem_hiddenite_green_spodumene", "Spodumene", "Cr-bearing green variety of Spodumene"),
        species("gem_benitoite", "Benitoite", "Barium titanium ring-silicate species"),
        species("gem_andalusite", "Andalusite", "Aluminosilicate mineral species"),
        variety("gem_iolite", "Cordierite", "Gem variety of Cordierite"),
        series(
            "gem_apatite",
            "Apatite mineral group (chiefly Fluorapatite)",
            "Fluorapatite" to "Most common gem Apatite species",
            "Hydroxylapatite" to "OH-dominant Apatite species",
            "Chlorapatite" to "Cl-dominant Apatite species",
        ),
        species("gem_fluorite", "Fluorite", "Calcium fluoride halide mineral species"),
        variety("gem_chrome_diopside", "Diopside", "Chromium-colored variety of Diopside"),
        species("gem_kyanite", "Kyanite", "Aluminosilicate mineral species"),
        species("gem_rhodochrosite", "Rhodochrosite", "Manganese carbonate mineral species"),
        species("gem_sphene", "Titanite", "Calcium titanium silicate species (trade name: Sphene)"),
        variety("gem_zultanite_diaspore", "Diaspore", "Color-change gem variety of Diaspore"),
        species("gem_danburite", "Danburite", "Calcium borosilicate mineral species"),
        species("gem_euclase", "Euclase", "Beryllium aluminosilicate hydroxide species"),
        species("gem_pezzottaite", "Pezzottaite", "Cesium-rich Beryl-group mineral species"),
        species("gem_grandierite", "Grandidierite", "Magnesium aluminum borosilicate species"),
        species("gem_prehnite", "Prehnite", "Calcium aluminum phyllosilicate species"),
        variety("gem_larimar", "Pectolite", "Blue volcanic variety of Pectolite"),
        species("gem_sphalerite", "Sphalerite", "Zinc sulfide mineral species"),
        species("gem_rhodonite", "Rhodonite", "Manganese inosilicate mineral species"),
        species("gem_charoite", "Charoite", "Rare hydrated alkali silicate mineral species"),
        species("gem_sugilite", "Sugilite", "Ring-silicate mineral species"),
        species("gem_hematite", "Hematite", "Iron oxide mineral species"),
        species("gem_sinhalite", "Sinhalite", "Magnesium aluminum borate mineral species"),
        series(
            "gem_scapolite",
            "Marialite–Meionite solid-solution series (Scapolite)",
            "Marialite" to "Na-Cl end-member",
            "Meionite" to "Ca-CO₃ end-member",
            "Scapolite series" to "Mineral series profile",
        ),
        species("gem_kornerupine", "Kornerupine", "Magnesium aluminum borosilicate species"),
        species("gem_taaffeite", "Magnesiotaaffeite-2N2S", "IMA species Magnesiotaaffeite-2N'2S (trade name: Taaffeite)"),
        series(
            "gem_axinite",
            "Axinite mineral group (Ferro-axinite / Magnesio-axinite)",
            "Ferro-axinite" to "Fe-dominant Axinite species",
            "Magnesio-axinite" to "Mg-dominant Axinite species",
            "Axinite Series" to "Mineral series profile",
        ),
        series(
            "gem_serpentine",
            "Serpentine mineral subgroup (Antigorite / Lizardite)",
            "Antigorite" to "Primary Bowenite serpentine species",
            "Lizardite" to "Common Serpentine species",
        ),
        species("gem_hauyne", "Haüyne", "Sodalite-group feldspathoid mineral species"),
        species("gem_chrysocolla", "Chrysocolla", "Hydrated copper phyllosilicate mineraloid/species"),
        // Non-mineral: Organic gem materials (no forced mineral link)
        nonMineral(
            "gem_amber",
            GemMineralRelationType.Organic,
            "Organic gem material · Fossilized tree resin",
            "Amber is an organic fossilized resin, not an inorganic crystalline mineral species.",
        ),
        nonMineral(
            "gem_coral",
            GemMineralRelationType.Organic,
            "Organic gem material · Biogenic skeleton (CaCO₃ / Conchiolin)",
            "Precious coral is a biogenic skeletal material rather than an inorganic mineral specimen.",
        ),
        nonMineral(
            "gem_pearl_ref",
            GemMineralRelationType.Organic,
            "Organic gem material · Biogenic nacre (Aragonite + Conchiolin)",
            "Pearls are organic biogenic gems documented in MineralAtlas's dedicated Pearl Laboratory.",
        ),
        nonMineral(
            "gem_onyx_jet",
            GemMineralRelationType.Organic,
            "Organic gem material · Fossilized lignite wood (Whitby Jet)",
            "Jet is fossilized carbonaceous wood, not an inorganic mineral species.",
        ),
        nonMineral(
            "gem_ammolite",
            GemMineralRelationType.Organic,
            "Organic gem material · Fossilized ammonite shell nacre",
            "Ammolite is biogenic fossilized shell aragonite rather than an inorganic mineral occurrence.",
        ),
        // Non-mineral: Natural glasses
        nonMineral(
            "gem_moldavite",
            GemMineralRelationType.NaturalGlass,
            "Natural impact glass (Tektite · amorphous SiO₂)",
            "Moldavite is an amorphous meteorite-impact glass (tektite), not an IMA mineral species.",
        ),
        nonMineral(
            "gem_obsidian",
            GemMineralRelationType.NaturalGlass,
            "Natural volcanic glass (amorphous SiO₂)",
            "Obsidian is an amorphous felsic volcanic glass, not a crystalline mineral species.",
        ),
        // Non-mineral: Synthetic & simulant references
        nonMineral(
            "gem_synthetic_moissanite",
            GemMineralRelationType.SyntheticReference,
            "Synthetic diamond simulant · Laboratory-grown SiC",
            "Laboratory-manufactured silicon carbide simulant (distinct from rare natural meteoritic moissanite).",
        ),
        nonMineral(
            "gem_cubic_zirconia",
            GemMineralRelationType.SyntheticReference,
            "Synthetic diamond simulant · Stabilized cubic ZrO₂",
            "Laboratory-manufactured cubic zirconia simulant with no natural equivalent mineral species.",
        ),
        nonMineral(
            "gem_emerald_hydrothermal_ref",
            GemMineralRelationType.SyntheticReference,
            "Synthetic emerald reference (Flux & Hydrothermal Beryl)",
            "Laboratory-grown synthetic reference profile; see natural Emerald for the Beryl mineral profile.",
        ),
    )

    val byGemId: Map<String, GemMineralMapping> = allMappings.associateBy(GemMineralMapping::gemId)

    private val gemIdsByMineralLower: Map<String, List<Pair<String, MineralTargetLink>>> = buildMap {
        val mutable = linkedMapOf<String, MutableList<Pair<String, MineralTargetLink>>>()
        allMappings.forEach { mapping ->
            mapping.mineralLinks.forEach { link ->
                mutable.getOrPut(link.mineralName.trim().lowercase()) { mutableListOf() }
                    .add(mapping.gemId to link)
            }
        }
        putAll(mutable)
    }

    fun mappingForGem(gemId: String): GemMineralMapping? = byGemId[gemId]

    /**
     * Clean, non-redundant gemstone profile subtitle using formatted chemical formula subscripts.
     * Avoids redundant strings like "Corundum (Corundum)".
     */
    fun displaySubtitle(gem: GemstoneProfile): String {
        val mapping = byGemId[gem.id]
        val base = mapping?.relationshipSubtitle ?: buildString {
            append(gem.species)
            if (gem.group.isNotBlank() && !gem.group.equals(gem.species, ignoreCase = true)) {
                append(" (").append(gem.group).append(')')
            }
        }
        val formattedFormula = displayFormula(gem.formula) ?: gem.formula
        return if (formattedFormula.isNotBlank()) "$base · $formattedFormula" else base
    }

    /**
     * Returns all verified Gemstone Profiles associated with a given Mineral Encyclopedia name
     * (e.g., "Corundum" -> Ruby, Blue Sapphire, Padparadscha Sapphire, Fancy Sapphire).
     */
    fun relatedGemstonesForMineral(
        mineralName: String,
        dataset: GemstoneEncyclopediaDataset,
    ): List<RelatedGemstoneLink> {
        val key = mineralName.trim().lowercase()
        val entries = gemIdsByMineralLower[key].orEmpty()
        return entries.mapNotNull { (gemId, target) ->
            val gem = dataset.gemsById[gemId] ?: return@mapNotNull null
            val mapping = byGemId[gemId] ?: return@mapNotNull null
            RelatedGemstoneLink(
                gem = gem,
                relationType = mapping.relationType,
                roleLabel = target.role,
            )
        }.distinctBy { it.gem.id }
    }

    /**
     * Returns verified related mineral names for a list of matched gemstone profiles
     * (used by Unified Global Search so searching "Ruby" surfaces Corundum as related species).
     */
    fun relatedMineralsForGemstones(gems: List<GemstoneProfile>): List<Pair<String, String>> {
        val seen = linkedSetOf<String>()
        val result = mutableListOf<Pair<String, String>>()
        for (gem in gems) {
            val mapping = byGemId[gem.id] ?: continue
            for (link in mapping.mineralLinks) {
                val key = link.mineralName.lowercase()
                if (seen.add(key)) {
                    val explanation = when (mapping.relationType) {
                        GemMineralRelationType.GemstoneVariety -> "Related mineral species for ${gem.name}"
                        GemMineralRelationType.MineralSpecies -> "Mineral profile for ${gem.name}"
                        GemMineralRelationType.Mineraloid -> "Mineraloid profile for ${gem.name}"
                        GemMineralRelationType.SolidSolutionSeries -> "Related series mineral for ${gem.name} (${link.role})"
                        GemMineralRelationType.MineralGroup -> "Related group mineral for ${gem.name}"
                        GemMineralRelationType.MineralAggregate -> "Primary constituent of ${gem.name} (${link.role})"
                        else -> "Related mineral for ${gem.name}"
                    }
                    result.add(link.mineralName to explanation)
                }
            }
        }
        return result
    }
}
