package com.roshanravan.mineralatlas

import com.roshanravan.mineralatlas.DictionaryCategory.*

internal fun danai2009(vararg pages: Int) = DictionaryCitation(
    "Mohsen Manutchehr-Danai", "Dictionary of Gems and Gemology · Springer · 3rd ed. (2009)", pages.toList()
)

internal val dictionaryV03Additions = listOf(
    DictionaryEntry("Hue", "The attribute of a color that distinguishes families such as red, green and blue.",
        Color, related = listOf("Tone", "Saturation"), citations = listOf(danai2009(442))),
    DictionaryEntry("Tone", "How light or dark a gem's observed color appears under the stated viewing conditions.",
        Color, related = listOf("Hue", "Saturation"), citations = listOf(danai2009(856))),
    DictionaryEntry("Saturation", "The strength of an observed hue relative to a neutral appearance.",
        Color, related = listOf("Hue", "Tone"), additionalCategories = setOf(Chemistry),
        citations = listOf(danai2009(754)),
        senses = listOf(DictionarySense("Solution chemistry",
            "At stated conditions, a solution is saturated when it is at equilibrium with respect to adding more of a specified solute.",
            danai2009(754)))),
    DictionaryEntry("Critical angle", "When light travels from a higher-index medium toward a lower-index medium, this is the angle to the normal for which the transmitted ray runs along the boundary.",
        Optics, related = listOf("Refractive index", "Total internal reflection"), citations = listOf(danai2009(221))),
    DictionaryEntry("Total internal reflection", "Reflection at an interface when light approaches from the higher-index side at an incidence angle above the critical angle.",
        Optics, related = listOf("Critical angle"), abbreviations = listOf("TIR"), citations = listOf(danai2009(860))),
    DictionaryEntry("Luster", "The appearance of a material's surface in reflected light, for example metallic, vitreous or dull.",
        Physical, aliases = listOf("Lustre"), additionalCategories = setOf(Mineralogy), citations = listOf(danai2009(542, 543))),
    DictionaryEntry("Gemology", "The study and identification of gems and gem materials, including natural, treated and manufactured materials.",
        Gemology, aliases = listOf("Gemmology"), citations = listOf(danai2009(382))),
    DictionaryEntry("Karat", "A gold-fineness unit expressed in twenty-fourths. An 18-karat alloy is nominally 18 parts gold out of 24 by mass.",
        Jewelry, related = listOf("Carat"), abbreviations = listOf("kt"), citations = listOf(danai2009(496))),
    DictionaryEntry("Refraction", "A change in propagation direction at an interface where wave speed differs. A ray striking normally continues in the same direction.",
        Optics, related = listOf("Refractive index", "Critical angle"), citations = listOf(danai2009(720))),
    DictionaryEntry("Fire", "Flashes of spectral color caused by dispersion as a fashioned gem or its illumination moves.",
        Diamond, related = listOf("Dispersion"), additionalCategories = setOf(Optics), citations = listOf(danai2009(349))),
    DictionaryEntry("Biaxial", "Describes a crystal with two optical axes and three distinct principal refractive indices in the wavelength range under discussion.",
        Optics, related = listOf("Optic axes", "Biaxial positive", "Biaxial negative"), citations = listOf(danai2009(95))),
    DictionaryEntry("Uniaxial", "Describes a crystal with one optical axis and two distinct principal refractive indices.",
        Optics, related = listOf("Optic axes", "Uniaxial positive", "Uniaxial negative"), citations = listOf(danai2009(889)))
)

internal fun enrichDictionaryV03(entry: DictionaryEntry): DictionaryEntry = when (entry.title) {
    "Doublet" -> entry.copy(citations = listOf(danai2009(286, 287)), senses = listOf(
        DictionarySense("Spectroscopy", "Two closely spaced lines in an emission or absorption spectrum.", danai2009(287))))
    "Carat" -> entry.copy(related = listOf("Karat"), citations = listOf(danai2009(143, 144)))
    "Dispersion" -> entry.copy(related = listOf("Fire"), citations = listOf(danai2009(278)))
    "Specific gravity" -> entry.copy(citations = listOf(danai2009(796)))
    "Density" -> entry.copy(citations = listOf(danai2009(250)))
    "Cleavage" -> entry.copy(citations = listOf(danai2009(183)))
    "Table" -> entry.copy(citations = listOf(danai2009(836)))
    else -> entry
}
