package com.roshanravan.mineralatlas

internal enum class CrystalSystem(val label: String) {
    Triclinic("Triclinic"), Monoclinic("Monoclinic"), Orthorhombic("Orthorhombic"),
    Tetragonal("Tetragonal"), Trigonal("Trigonal"), Hexagonal("Hexagonal"), Cubic("Cubic (Isometric)")
}

internal data class CrystalClassification(val label: String, val source: String)

private val crystalSystems = mapOf(
    "albite" to CrystalSystem.Triclinic,
    "orthoclase" to CrystalSystem.Monoclinic,
    "topaz" to CrystalSystem.Orthorhombic,
    "zircon" to CrystalSystem.Tetragonal,
    "corundum" to CrystalSystem.Trigonal,
    "calcite" to CrystalSystem.Trigonal,
    "quartz" to CrystalSystem.Trigonal,
    "schorl" to CrystalSystem.Trigonal,
    "beryl" to CrystalSystem.Hexagonal,
    "diamond" to CrystalSystem.Cubic,
    "fluorite" to CrystalSystem.Cubic,
    "spinel" to CrystalSystem.Cubic
)

internal fun verifiedCrystalClassification(name: String): CrystalClassification? {
    val species = normalizeQuery(name)
    if (species == "opal") return CrystalClassification("Amorphous", "GIA · Opal gem overview")
    val system = crystalSystems[species] ?: return null
    val source = when (species) {
        "corundum" -> "CSIRO Spectroscopy Database · Corundum, R-3c"
        "calcite", "quartz", "schorl", "beryl" -> "Handbook of Mineralogy · $name, interpreted by point group"
        else -> "Handbook of Mineralogy · $name"
    }
    return CrystalClassification(system.label, source)
}

internal fun supplementalBirefringence(name: String): RecordedProperty? {
    val (range, source) = when (normalizeQuery(name)) {
        "corundum" -> Interval(0.008, 0.010) to "GIA · measured Winza ruby and sapphire samples, 2008"
        "beryl" -> Interval(0.005, 0.006) to "GIA · most blue-to-yellow beryl samples in the 2020 study"
        else -> return null
    }
    return RecordedProperty(range.display(),
        "$source. Sample-scoped support only.", ranges = listOf(range), canContradict = false)
}
