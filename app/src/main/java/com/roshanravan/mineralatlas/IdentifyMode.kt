package com.roshanravan.mineralatlas

internal enum class IdentifyMode(val heading: String, val action: String) {
    Quick("Quick Identification", "Find Matching Materials"),
    Gemology("Identify a Gemstone", "Find Matching Gemstones"),
    Mineralogy("Identify a Mineral", "Find Matching Minerals");

    companion object {
        fun fromSession(value: String, advanced: Boolean): IdentifyMode =
            entries.firstOrNull { it.name == value } ?: if (advanced) Mineralogy else Quick
    }
}

private val visual = listOf(Diagnostic.Color, Diagnostic.Transparency, Diagnostic.Pleochroism, Diagnostic.Luster)
private val optical = listOf(Diagnostic.RefractiveIndex, Diagnostic.Birefringence, Diagnostic.Refraction,
    Diagnostic.OpticalCharacter, Diagnostic.OpticSign, Diagnostic.Dispersion)
private val gemPhysical = listOf(Diagnostic.SpecificGravity, Diagnostic.Hardness, Diagnostic.Cleavage,
    Diagnostic.Tenacity, Diagnostic.Streak)
private val microscopy = listOf(Diagnostic.Magnification, Diagnostic.Doubling)
private val crystallographic = listOf(Diagnostic.CrystalSystem, Diagnostic.Habit)
private val mineral = listOf(Diagnostic.Hardness, Diagnostic.Streak, Diagnostic.Luster, Diagnostic.Cleavage,
    Diagnostic.Tenacity, Diagnostic.Habit, Diagnostic.CrystalSystem)

internal fun identifySections(mode: IdentifyMode): List<Pair<String, List<Diagnostic>>> = when (mode) {
    IdentifyMode.Quick -> listOf("Common observations" to listOf(Diagnostic.Color, Diagnostic.Transparency,
        Diagnostic.Luster, Diagnostic.Hardness, Diagnostic.SpecificGravity, Diagnostic.RefractiveIndex))
    IdentifyMode.Gemology -> listOf(
        "Visual observations" to visual,
        "Optical properties" to optical,
        "Physical properties" to gemPhysical,
        "Spectroscopic properties" to listOf(Diagnostic.Absorption),
        "Fluorescence" to listOf(Diagnostic.Fluorescence),
        "Microscopic observations" to microscopy,
        "Crystallographic properties" to crystallographic,
    )
    IdentifyMode.Mineralogy -> listOf(
        "Physical and crystallographic properties" to mineral,
        "Other visual observations" to visual.filterNot { it in mineral },
        "Specific gravity" to listOf(Diagnostic.SpecificGravity),
        "Optical properties" to optical,
        "Spectroscopy and fluorescence" to listOf(Diagnostic.Absorption, Diagnostic.Fluorescence),
        "Microscopic observations" to microscopy
    )
}

internal enum class ResultBand(val label: String) {
    Strong("Strong agreement"), Partial("Partial agreement"),
    Conflicting("Conflicting evidence"), Insufficient("Insufficient evidence")
}

internal fun IdentificationResult.band(): ResultBand = when (agreement) {
    Agreement.Strong, Agreement.Good -> ResultBand.Strong
    Agreement.Partial -> ResultBand.Partial
    Agreement.Mixed, Agreement.Incompatible -> ResultBand.Conflicting
    Agreement.Insufficient -> ResultBand.Insufficient
}
