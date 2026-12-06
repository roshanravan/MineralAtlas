package com.roshanravan.mineralatlas

private val diamondForms = listOf("Bort", "Carbonado")

internal val dictionaryMaterialForms = listOf(
    DictionaryEntry("Bort",
        "A trade term for low-grade diamond material, including poorly formed crystals and fragments used as abrasives. Usage varies with the form and origin of the material.",
        DictionaryCategory.Trade, aliases = listOf("Boart"), related = listOf("Diamond", "Carbonado"),
        profiles = listOf("Diamond"), status = DictionaryStatus.Commercial, citations = listOf(danai2009(114))),
    DictionaryEntry("Carbonado",
        "An opaque, commonly dark natural aggregate of many small diamond grains. The name identifies this polycrystalline material form, which has historically been used as an abrasive.",
        DictionaryCategory.Gemology, related = listOf("Diamond", "Bort"), profiles = listOf("Diamond"),
        citations = listOf(danai2009(144))),
    DictionaryEntry("Step cut",
        "A faceting style with successive tiers of elongated facets, commonly parallel to the girdle outline. The emerald cut is a familiar example with truncated corners.",
        DictionaryCategory.Cutting, related = listOf("Facet", "Table", "Girdle", "Pavilion"),
        citations = listOf(danai2009(815))),
    DictionaryEntry("Oiling",
        "A clarity treatment that introduces oil into surface-reaching fissures. The oil can reduce the visual contrast between the fissure and the gem, as in some emeralds.",
        DictionaryCategory.Treatment, related = listOf("Emerald", "Fracture filling"),
        citations = listOf(danai2009(615)))
)

internal fun DictionaryEntry.enrichPresentation(): DictionaryEntry = when (id) {
    "diamond" -> copy(
        definition = definition + " Diamond and graphite have the same elemental composition but different structures. In transparent gem material, strong dispersion can produce colored flashes called fire.",
        related = related + diamondForms + listOf("Dispersion", "Chemical vapor deposition", "High-pressure high-temperature"),
        citations = citations + danai2009(255))
    "emerald" -> copy(
        definition = definition + " Inclusions and surface-reaching fissures can affect transparency. Oiling can make some fissures less visible, so treatment and the condition of the stone matter when describing it.",
        related = related + listOf("Inclusion", "Oiling", "Step cut"),
        citations = citations + danai2009(308))
    "chemical vapor deposition" -> copy(
        definition = definition + " In diamond growth, carbon from the gas enters the growing crystal on a substrate. In an identification report, CVD describes a growth process.",
        related = related + listOf("Diamond", "Synthetic gemstone", "High-pressure high-temperature"),
        citations = citations + danai2009(166))
    else -> this
}

internal val dictionaryCoverageEntries = listOf(
    DictionaryEntry("Hydrothermal", "Describes processes involving hot aqueous solutions. In geology those fluids can transport dissolved constituents and form or alter minerals as temperature, pressure or fluid chemistry changes.",
        DictionaryCategory.Geology, related = listOf("Hydrothermal synthesis"), citations = listOf(danai2009(446))),
    DictionaryEntry("Hydrothermal synthesis", "Crystal growth from a hot, pressurized aqueous solution. A temperature difference inside the vessel can drive dissolved material from a nutrient zone to cooler seed crystals, where it is deposited.",
        DictionaryCategory.Synthetic, aliases = listOf("Hydrothermal method", "Hydrothermal growth"),
        related = listOf("Hydrothermal", "Flux growth", "Synthetic gem"), citations = listOf(danai2009(446))),
    DictionaryEntry("Flux growth", "Growth from a molten solvent that dissolves the crystal ingredients. Crystals form as the solution becomes supersaturated, for example during slow cooling.",
        DictionaryCategory.Synthetic, aliases = listOf("Flux-fusion method"),
        related = listOf("Hydrothermal synthesis", "Synthetic gem"), citations = listOf(danai2009(361))),
    DictionaryEntry("Ballas", "A broadly rounded polycrystalline diamond aggregate. Its structure distinguishes it from a rounded single diamond crystal. Historical spelling can overlap with the unrelated trade name Balas ruby.",
        DictionaryCategory.Gemology, related = listOf("Diamond", "Carbonado", "Bort", "Balas ruby"),
        profiles = listOf("Diamond"), citations = listOf(danai2009(75, 76))),
    DictionaryEntry("Adularescence", "A soft internal sheen that appears to move as the viewing or lighting angle changes. In moonstone it is associated with fine-scale internal layering in feldspar.",
        DictionaryCategory.Optics, related = listOf("Moonstone", "Labradorescence"), citations = listOf(danai2009(18))),
    DictionaryEntry("Uniaxial", "An optically anisotropic material with one optic axis. Its ordinary and principal extraordinary refractive indices determine its optic sign.",
        DictionaryCategory.Optics, aliases = listOf("Uniaxial crystal"),
        related = listOf("Optic axes", "Optic sign", "Uniaxial positive", "Uniaxial negative"), citations = listOf(danai2009(889))),
    DictionaryEntry("Biaxial", "An optically anisotropic material with two optic axes and three distinct principal refractive indices. Along either optic axis the two propagation indices coincide.",
        DictionaryCategory.Optics, aliases = listOf("Biaxial crystal"),
        related = listOf("Optic axes", "Optic sign", "Biaxial positive", "Biaxial negative"), citations = listOf(danai2009(95))),
    DictionaryEntry("Optic sign", "The positive or negative optical classification of an anisotropic material. In a uniaxial material it depends on the ordering of the ordinary and extraordinary indices. In biaxial materials it follows the principal vibration direction of the acute bisectrix.",
        DictionaryCategory.Optics, aliases = listOf("Optical sign"),
        related = listOf("Uniaxial", "Biaxial", "Refractive index"), citations = listOf(danai2009(626, 95, 889))),
    DictionaryEntry("Jardin", "An emerald trade expression for a garden-like appearance produced by visible internal inclusions and fissures. The visual impression alone does not identify origin or treatment.",
        DictionaryCategory.Trade, related = listOf("Emerald", "Inclusion", "Fracture filling"), citations = listOf(danai2009(486))),
    DictionaryEntry("Trapiche emerald", "Emerald displaying a radial pattern of dark boundaries or inclusions arranged around a growth center, often with six spokes. The pattern reflects the crystal's growth structure.",
        DictionaryCategory.Gemology, related = listOf("Emerald", "Inclusion"), profiles = listOf("Beryl"), citations = listOf(danai2009(868))),
    DictionaryEntry("Emerald cut", "A step-cut outline, commonly rectangular, with truncated corners and tiers of facets. This cutting style is used on several gem materials, including diamond and emerald.",
        DictionaryCategory.Cutting, related = listOf("Step cut", "Facet", "Table"), citations = listOf(danai2009(309))),
    DictionaryEntry("Oriental emerald", "A historical misleading name for green sapphire, which is corundum. Emerald is a green variety of beryl.",
        DictionaryCategory.Misnomer, status = DictionaryStatus.Misleading, profiles = listOf("Corundum"),
        related = listOf("Sapphire", "Corundum", "Emerald"), citations = listOf(danai2009(628)))
)

private val reviewedBibliography = mapOf(
    "anisotropic" to danai2009(228), "anomalous double refraction" to danai2009(48),
    "beryl" to danai2009(91), "corundum" to danai2009(216),
    "biaxial negative" to danai2009(95, 625), "biaxial positive" to danai2009(95, 625),
    "conoscope observation" to danai2009(206), "crystal habit" to danai2009(230),
    "crystal system" to danai2009(232), "dichroism" to danai2009(271),
    "dichroscope" to danai2009(271), "double refraction" to danai2009(285),
    "fluorescence" to danai2009(358), "fracture" to danai2009(366, 367), "hardness" to danai2009(419),
    "inclusion" to danai2009(458, 459), "interference figures" to danai2009(471),
    "isometric" to danai2009(481), "isotropic" to danai2009(481),
    "opaque" to danai2009(623), "optic axes" to danai2009(625),
    "optical absorption" to danai2009(13), "paragenesis" to danai2009(639),
    "phosphorescence" to danai2009(664), "pleochroism" to danai2009(677),
    "polariscope" to danai2009(679), "polymorph" to danai2009(683),
    "refractive index" to danai2009(465, 721), "refractometer" to danai2009(721),
    "robert m shipley" to DictionaryCitation("Robert M. Shipley", "Dictionary of Gems and Gemology", emptyList()),
    "sg" to danai2009(769), "simulant" to danai2009(780, 781), "single refraction" to danai2009(481, 781),
    "solid solution" to danai2009(793), "spectroscope" to danai2009(797), "streak" to danai2009(820, 821),
    "synthetic gem" to danai2009(830), "tenacity" to danai2009(844),
    "translucent" to danai2009(866), "transparency" to danai2009(866), "treatment" to danai2009(870),
    "trichroism" to danai2009(871), "twinning" to danai2009(882),
    "type locality" to DictionaryCitation("International Mineralogical Association", "Commission on New Minerals, Nomenclature and Classification", emptyList()),
    "uniaxial negative" to danai2009(625, 889), "uniaxial positive" to danai2009(625, 889),
    "unit cell" to danai2009(889)
)

internal fun DictionaryEntry.withReviewedBibliography(): DictionaryEntry =
    reviewedBibliography[id]?.let { copy(citations = (citations + it).distinct()) } ?: this
