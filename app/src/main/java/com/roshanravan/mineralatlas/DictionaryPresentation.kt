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
