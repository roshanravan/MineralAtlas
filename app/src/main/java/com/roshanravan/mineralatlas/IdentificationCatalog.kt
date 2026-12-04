package com.roshanravan.mineralatlas

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase

private val groupNames = setOf("garnet", "tourmaline", "olivine", "feldspar", "apatite", "plagioclase", "mica",
    "zeolite", "pyroxene", "amphibole", "chlorite")
private val colors = setOf("black", "blue", "brown", "colorless", "gray", "green", "orange", "pink",
    "purple", "red", "violet", "white", "yellow")
private val shade = Regex("^(?:pale |light |dark |deep |bright |very pale )")
private val separator = Regex("\\s*(?:[,;/]|[-–] +| +(?:and|or|to) +)\\s*")

internal fun diagnosticTerms(raw: String?, accepted: Set<String>, shades: Boolean = false): Set<String> {
    val terms = raw?.let(::normalizeQuery)?.takeIf(String::isNotEmpty)?.split(separator)
        ?.map { part ->
            val plain = if (shades) part.replace(shade, "") else part
            when (plain) {
                "grey" -> "gray"
                "colourless" -> "colorless"
                else -> plain
            }
        }.orEmpty()
    return if (terms.all { it in accepted }) terms.toSet() else emptySet()
}

internal fun isIdentificationGroup(name: String, kind: String?): Boolean {
    val normalized = normalizeQuery(name)
    return kind == "group" || normalized in groupNames || normalized.endsWith(" group") ||
        normalized.endsWith(" supergroup") || normalized.endsWith("-group")
}

internal fun loadIdentificationCatalog(db: SQLiteDatabase): List<IdentificationRecord> = db.rawQuery(
    """SELECT m.id,m.name,m.formula_display,m.material_kind,p.color,p.streak,l.description luster_label,
       p.opacity,p.cleavage,p.tenacity,k.habit,c.system,p.hardness_min,p.hardness_max,
       o.optical_type,o.optical_sign,o.ri_a_min,o.ri_a_max,o.ri_b_min,o.ri_b_max,o.ri_c_min,o.ri_c_max,
       (SELECT photo.id FROM mineral_photo mp JOIN photo ON photo.id=mp.photo_id WHERE mp.mineral_id=m.id
        AND photo.readable=1 ORDER BY photo.id LIMIT 1) thumb
       FROM mineral m LEFT JOIN physical p ON p.mineral_id=m.id
       LEFT JOIN luster l ON CAST(l.id AS TEXT)=p.luster LEFT JOIN optical o ON o.mineral_id=m.id
       LEFT JOIN crystal_class c ON c.id=m.crystal_class_id LEFT JOIN crystallography k ON k.mineral_id=m.id
       WHERE m.name IS NOT NULL ORDER BY m.id""", null
).use { cursor ->
    buildList {
        while (cursor.moveToNext()) cursor.identificationRecord()?.let(::add)
    }
}

private fun Cursor.identificationRecord(): IdentificationRecord? {
    val name = getString(1)
    if (isIdentificationGroup(name, getString(3))) return null
    val mineral = MineralSummary(getLong(0), name, getString(2), getString(22))
    val fields = buildMap {
        fun recorded(property: Diagnostic, column: Int, source: String, terms: Set<String>) {
            if (terms.isNotEmpty()) put(property, RecordedProperty(getString(column), "Pocket Minerals · $source", terms))
        }
        recorded(Diagnostic.Color, 4, "Color", diagnosticTerms(getString(4), colors, shades = true))
        recorded(Diagnostic.Streak, 5, "Streak", diagnosticTerms(getString(5), colors, shades = true))
        val luster = getString(6)?.let(::normalizeQuery)?.replace(" (glassy)", "")?.replace(" (oily)", "")?.replace(" (dull)", "")
        recorded(Diagnostic.Luster, 6, "Luster reference entry", diagnosticTerms(luster,
            setOf("adamantine", "subadamantine", "earthy", "dull", "greasy", "metallic", "submetallic",
                "pearly", "resinous", "silky", "vitreous", "waxy")))
        recorded(Diagnostic.Transparency, 7, "Opacity", diagnosticTerms(getString(7),
            setOf("transparent", "translucent", "opaque")))
        val cleavage = getString(8)?.let(::normalizeQuery)
        val cleavageQuality = cleavage?.let { cleavagePattern.matchEntire(it)?.groupValues?.get(1) }
        recorded(Diagnostic.Cleavage, 8, "Cleavage", setOfNotNull(cleavageQuality))
        recorded(Diagnostic.Tenacity, 9, "Tenacity", diagnosticTerms(getString(9),
            setOf("brittle", "malleable", "ductile", "sectile", "flexible", "elastic")))
        val habit = getString(10)?.let(::normalizeQuery)?.removePrefix("crystals ")
        recorded(Diagnostic.Habit, 10, "Habit", diagnosticTerms(habit,
            setOf("acicular", "botryoidal", "cubic", "fibrous", "granular", "massive", "micaceous",
                "octahedral", "platy", "prismatic", "radiating", "tabular")))
        val system = getString(11)?.let(::normalizeQuery)?.substringBefore(" (pseudo")
            ?.replace("cubic (isometric)", "cubic / isometric")
        recorded(Diagnostic.CrystalSystem, 11, "Linked crystal class", setOfNotNull(system?.takeIf {
            it in setOf("cubic / isometric", "tetragonal", "hexagonal", "trigonal", "orthorhombic",
                "monoclinic", "triclinic", "amorphous", "noncrystalline")
        }))
        interval(12, 13, 1.0..10.0)?.let {
            put(Diagnostic.Hardness, RecordedProperty(it.display(), "Pocket Minerals · Mohs endpoints", ranges = listOf(it)))
        }
        val optical = diagnosticTerms(getString(14), setOf("isotropic", "uniaxial", "biaxial"))
        recorded(Diagnostic.OpticalCharacter, 14, "OpticalType", optical)
        val sign = when (getString(15)?.trim()) {
            "+" -> "positive"
            "-", "−" -> "negative"
            else -> null
        }
        if (optical.any { it == "uniaxial" || it == "biaxial" }) {
            recorded(Diagnostic.OpticSign, 15, "Sign", setOfNotNull(sign))
        }
        val slots = listOf("RIa", "RIb", "RIc").mapIndexedNotNull { index, label ->
            interval(16 + 2 * index, 17 + 2 * index, 1.0..5.0)?.let { label to it }
        }
        if (slots.isNotEmpty()) put(Diagnostic.RefractiveIndex, RecordedProperty(
            slots.joinToString("; ") { (label, interval) -> "$label ${interval.display()}" },
            "Pocket Minerals · source slots; optical directions unverified", ranges = slots.map { it.second }
        ))
    }
    return IdentificationRecord(mineral, fields)
}

private val cleavagePattern = Regex("""(?:\([0-9 -]+\)|\{[0-9 -]+\})\s+(perfect|good|fair|poor|distinct|indistinct)""")

private fun Cursor.interval(first: Int, second: Int, domain: ClosedFloatingPointRange<Double>): Interval? {
    if (isNull(first) || isNull(second)) return null
    val low = getDouble(first)
    val high = getDouble(second)
    return if (low in domain && high in domain && low <= high) Interval(low, high) else null
}
