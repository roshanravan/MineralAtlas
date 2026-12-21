package com.roshanravan.mineralatlas.color

/**
 * Clean-room gemological nomenclature, ISO 4217 currency, and Gregorian calendar date validator (Phase V v1.1):
 * - 31 standardized colored-stone hues + warm/cool saturation terminology (GIA-aligned)
 * - 27 fancy-colored diamond hues + 9 fancy grades + modifier rules (King et al. 1994)
 * - 15 standardized AGTA enhancement disclosure codes (AGTA GIM 16th/17th Ed.)
 * - B12: Complete ISO 4217 active circulating currency code set (rejects fictitious codes such as ZZZ, AAA, XTS, XXX)
 * - B13: Strict Gregorian ISO-8601 calendar date validation (leap-year rules, month lengths, date boundaries)
 */
data class ColoredStoneHueDef(
    val id: Int,
    val abbr: String,
    val name: String,
    val primaryFamily: String,
    val isWarm: Boolean,
    val nominalOkLchHueDeg: Double,
)

data class AgtaCodeDef(
    val code: String,
    val label: String,
    val stability: String,
)

object GemNomenclatureValidator {
    val COLORED_STONE_HUES_31: List<ColoredStoneHueDef> = listOf(
        ColoredStoneHueDef(1, "R", "Red", "Red", true, 26.0),
        ColoredStoneHueDef(2, "oR", "orangy Red", "Red", true, 34.0),
        ColoredStoneHueDef(3, "RO", "Red-Orange", "Red-Orange", true, 42.0),
        ColoredStoneHueDef(4, "rO", "reddish Orange", "Orange", true, 50.0),
        ColoredStoneHueDef(5, "O", "Orange", "Orange", true, 58.0),
        ColoredStoneHueDef(6, "yO", "yellowish Orange", "Orange", true, 68.0),
        ColoredStoneHueDef(7, "YO", "Yellow-Orange", "Yellow-Orange", true, 78.0),
        ColoredStoneHueDef(8, "oY", "orangy Yellow", "Yellow", true, 90.0),
        ColoredStoneHueDef(9, "Y", "Yellow", "Yellow", true, 102.0),
        ColoredStoneHueDef(10, "gY", "greenish Yellow", "Yellow", true, 112.0),
        ColoredStoneHueDef(11, "YG", "Yellow-Green", "Yellow-Green", false, 122.0),
        ColoredStoneHueDef(12, "styG", "strongly yellowish Green", "Green", false, 130.0),
        ColoredStoneHueDef(13, "yG", "yellowish Green", "Green", false, 136.0),
        ColoredStoneHueDef(14, "slyG", "slightly yellowish Green", "Green", false, 142.0),
        ColoredStoneHueDef(15, "G", "Green", "Green", false, 148.0),
        ColoredStoneHueDef(16, "vslbG", "very slightly bluish Green", "Green", false, 156.0),
        ColoredStoneHueDef(17, "slbG", "slightly bluish Green", "Green", false, 164.0),
        ColoredStoneHueDef(18, "bG", "bluish Green", "Green", false, 174.0),
        ColoredStoneHueDef(19, "stbG", "strongly bluish Green", "Green", false, 184.0),
        ColoredStoneHueDef(20, "BG", "Blue-Green", "Blue-Green", false, 195.0),
        ColoredStoneHueDef(21, "stgB", "strongly greenish Blue", "Blue", false, 208.0),
        ColoredStoneHueDef(22, "gB", "greenish Blue", "Blue", false, 224.0),
        ColoredStoneHueDef(23, "vslgB", "very slightly greenish Blue", "Blue", false, 242.0),
        ColoredStoneHueDef(24, "B", "Blue", "Blue", false, 260.0),
        ColoredStoneHueDef(25, "vB", "violetish Blue", "Blue", false, 276.0),
        ColoredStoneHueDef(26, "bV", "bluish Violet", "Violet", false, 288.0),
        ColoredStoneHueDef(27, "V", "Violet", "Violet", false, 300.0),
        ColoredStoneHueDef(28, "P", "Purple", "Purple", false, 320.0),
        ColoredStoneHueDef(29, "rP", "reddish Purple", "Purple", false, 336.0),
        ColoredStoneHueDef(30, "RP", "Red-Purple", "Red-Purple", false, 350.0),
        ColoredStoneHueDef(31, "slpR", "slightly purplish Red", "Red", true, 12.0),
    )

    val TONE_LABELS: Map<Int, String> = mapOf(
        0 to "Colorless", 1 to "Extremely Light", 2 to "Very Light", 3 to "Light",
        4 to "Medium Light", 5 to "Medium", 6 to "Medium Dark", 7 to "Dark",
        8 to "Very Dark", 9 to "Extremely Dark", 10 to "Black",
    )

    fun saturationDescriptor(level: Int, isWarm: Boolean): String = when (level) {
        1 -> if (isWarm) "Brownish" else "Grayish"
        2 -> if (isWarm) "Slightly Brownish" else "Slightly Grayish"
        3 -> if (isWarm) "Very Slightly Brownish" else "Very Slightly Grayish"
        4 -> "Moderately Strong"
        5 -> "Strong"
        6 -> "Vivid"
        else -> throw IllegalArgumentException("Invalid saturation level $level (must be 1..6)")
    }

    fun formatColoredStoneNotation(hueId: Int, tone: Int, saturation: Int): String {
        val h = COLORED_STONE_HUES_31.firstOrNull { it.id == hueId }
            ?: throw IllegalArgumentException("Invalid hueId $hueId")
        require(tone in 0..10) { "Tone out of range 0..10" }
        require(saturation in 1..6) { "Saturation out of range 1..6" }
        return "${h.abbr} $tone/$saturation (${h.name}, ${TONE_LABELS[tone]}, ${saturationDescriptor(saturation, h.isWarm)})"
    }

    val FANCY_DIAMOND_GRADES_9 = listOf(
        "Faint", "Very Light", "Light", "Fancy Light", "Fancy",
        "Fancy Dark", "Fancy Intense", "Fancy Deep", "Fancy Vivid",
    )

    val FANCY_DIAMOND_HUES_27 = listOf(
        "Red", "orangy Red", "Red-Orange", "reddish Orange", "Orange",
        "yellowish Orange", "Yellow-Orange", "orangy Yellow", "Yellow", "greenish Yellow",
        "Green-Yellow", "Yellow-Green", "yellowish Green", "Green", "bluish Green",
        "Blue-Green", "greenish Blue", "Blue", "violetish Blue", "bluish Violet",
        "Violet", "Purple", "reddish Purple", "Red-Purple", "purplish Red",
        "Pink", "Purplish Pink",
    )

    fun validateFancyDiamondDescription(grade: String, primaryHue: String, modifiers: List<String> = emptyList()): Result<String> {
        if (grade !in FANCY_DIAMOND_GRADES_9) return Result.failure(IllegalArgumentException("Unknown fancy grade: $grade"))
        if (modifiers.size > 2) return Result.failure(IllegalArgumentException("At most 2 modifiers permitted"))
        if (primaryHue.equals("Red", ignoreCase = true) && modifiers.isEmpty() && grade != "Fancy") {
            return Result.failure(IllegalArgumentException("Pure Red diamond is graded 'Fancy Red' (not '$grade Red')"))
        }
        val parts = listOf(grade) + modifiers.filter { it.isNotBlank() } + listOf(primaryHue)
        return Result.success(parts.joinToString(" "))
    }

    val AGTA_CODES: Map<String, AgtaCodeDef> = listOf(
        AgtaCodeDef("N", "Natural / No known enhancement", "Excellent"),
        AgtaCodeDef("H", "Heating", "Excellent"),
        AgtaCodeDef("HR", "Heating with residue", "Good"),
        AgtaCodeDef("O", "Oiling / colorless resin fissure filling", "Fair-Good"),
        AgtaCodeDef("F", "Filling (glass/polymer/colored resin)", "Poor-Fair"),
        AgtaCodeDef("R", "Irradiation", "Variable"),
        AgtaCodeDef("U", "Diffusion", "Excellent (surface Ti sensitive to recut)"),
        AgtaCodeDef("HP", "High Pressure High Temperature (HPHT)", "Excellent"),
        AgtaCodeDef("B", "Bleaching", "Good"),
        AgtaCodeDef("C", "Coating", "Poor-Fair"),
        AgtaCodeDef("D", "Dyeing", "Poor-Fair"),
        AgtaCodeDef("I", "Impregnation", "Fair-Good"),
        AgtaCodeDef("L", "Laser drilling", "Good"),
        AgtaCodeDef("W", "Waxing / surface oiling", "Fair"),
        AgtaCodeDef("ASBL", "Assembled stone (doublet/triplet)", "Fair"),
    ).associateBy { it.code }

    /**
     * Phase V v1.1 B12: Complete ISO 4217 Table A.1 active circulating currency codes (157 official codes).
     * Excludes non-currency/test placeholders (XTS, XXX) and rejects fictitious codes (e.g., ZZZ, AAA).
     * Note: Fancy Diamond grammar authority in MineralAtlas remains FancyDiamondEngine.kt (27+5 hues),
     * and the full 18-code AGTA enhancement catalog remains assets/knowledge/treatments_synthetics.json.
     */
    val ISO_4217_ACTIVE_CURRENCIES: Set<String> = setOf(
        "AED", "AFN", "ALL", "AMD", "ANG", "AOA", "ARS", "AUD", "AWG", "AZN",
        "BAM", "BBD", "BDT", "BGN", "BHD", "BIF", "BMD", "BND", "BOB", "BRL",
        "BSD", "BTN", "BWP", "BYN", "BZD", "CAD", "CDF", "CHF", "CLP", "CNY",
        "COP", "CRC", "CUP", "CVE", "CZK", "DJF", "DKK", "DOP", "DZD", "EGP",
        "ERN", "ETB", "EUR", "FJD", "FKP", "GBP", "GEL", "GHS", "GIP", "GMD",
        "GNF", "GTQ", "GYD", "HKD", "HNL", "HTG", "HUF", "IDR", "ILS", "INR",
        "IQD", "IRR", "ISK", "JMD", "JOD", "JPY", "KES", "KGS", "KHR", "KMF",
        "KPW", "KRW", "KWD", "KYD", "KZT", "LAK", "LBP", "LKR", "LRD", "LSL",
        "LYD", "MAD", "MDL", "MGA", "MKD", "MMK", "MNT", "MOP", "MRU", "MUR",
        "MVR", "MWK", "MXN", "MYR", "MZN", "NAD", "NGN", "NIO", "NOK", "NPR",
        "NZD", "OMR", "PAB", "PEN", "PGK", "PHP", "PKR", "PLN", "PYG", "QAR",
        "RON", "RSD", "RUB", "RWF", "SAR", "SBD", "SCR", "SDG", "SEK", "SGD",
        "SHP", "SLE", "SOS", "SRD", "SSP", "STN", "SVC", "SYP", "SZL", "THB",
        "TJS", "TMT", "TND", "TOP", "TRY", "TTD", "TWD", "TZS", "UAH", "UGX",
        "USD", "UYU", "UZS", "VED", "VES", "VND", "VUV", "WST", "XAF", "XCD",
        "XCG", "XOF", "XPF", "YER", "ZAR", "ZMW", "ZWG",
    )

    fun isValidIso4217Currency(code: String): Boolean = code in ISO_4217_ACTIVE_CURRENCIES

    /**
     * Phase V v1.1 B13: Strict Gregorian ISO-8601 calendar date validator (YYYY-MM-DD, years 1900..2999),
     * matching the exact pure-arithmetic SQLite CHECK constraint in schema_v2.sql.
     */
    fun isValidGregorianIsoDate(dateStr: String): Boolean {
        if (dateStr.length != 10 || dateStr[4] != '-' || dateStr[7] != '-') return false
        val y = dateStr.substring(0, 4).toIntOrNull() ?: return false
        val m = dateStr.substring(5, 7).toIntOrNull() ?: return false
        val d = dateStr.substring(8, 10).toIntOrNull() ?: return false
        if (y !in 1900..2999 || m !in 1..12) return false
        val isLeap = (y % 400 == 0) || (y % 4 == 0 && y % 100 != 0)
        val maxDay = when (m) {
            2 -> if (isLeap) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        return d in 1..maxDay
    }
}
