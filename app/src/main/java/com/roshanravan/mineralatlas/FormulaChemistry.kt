package com.roshanravan.mineralatlas

internal data class ElementReference(
    val number: Int, val symbol: String, val name: String, val weightText: String, val category: String,
    val configuration: String, val oxidation: String
) {
    val standardWeight = weightText.toDoubleOrNull()?.takeIf { number !in missingStandardWeight }
    val period: Int get() = periodEnds.indexOfFirst { number <= it } + 1
    val group: Int? get() {
        val row = number - periodEnds.getOrElse(period - 2) { 0 }
        return when (period) {
            1 -> if (row == 1) 1 else 18
            2, 3 -> if (row <= 2) row else row + 10
            4, 5 -> row
            else -> when (row) {
                1, 2 -> row
                in 3..17 -> null
                else -> row - 14
            }
        }
    }
}

private val periodEnds = listOf(2, 10, 18, 36, 54, 86, 118)
private val missingStandardWeight = setOf(43, 61, 84, 85, 86, 87, 88, 89, 93, 94, 95, 96, 97, 98, 99,
    100, 101, 102, 103, 104, 105, 106, 107, 108, 109, 110, 111, 112, 113, 114, 115, 116, 117, 118)

internal fun readElements(lines: Sequence<String>): List<ElementReference> = lines.filter(String::isNotBlank)
    .map { line ->
        val data = line.split('\t')
        val (z, symbol, name, weight, category) = data
        ElementReference(z.toInt(), symbol, name, weight, category, data[5], data[6])
    }.toList()

internal sealed interface FormulaResult {
    data class Parsed(val atoms: Map<String, Double>) : FormulaResult
    data class Invalid(val reason: String) : FormulaResult
}

private val symbols = ("H He Li Be B C N O F Ne Na Mg Al Si P S Cl Ar K Ca Sc Ti V Cr Mn Fe Co Ni Cu Zn " +
    "Ga Ge As Se Br Kr Rb Sr Y Zr Nb Mo Tc Ru Rh Pd Ag Cd In Sn Sb Te I Xe Cs Ba La Ce Pr Nd Pm Sm Eu Gd " +
    "Tb Dy Ho Er Tm Yb Lu Hf Ta W Re Os Ir Pt Au Hg Tl Pb Bi Po At Rn Fr Ra Ac Th Pa U Np Pu Am Cm Bk Cf " +
    "Es Fm Md No Lr Rf Db Sg Bh Hs Mt Ds Rg Cn Nh Fl Mc Lv Ts Og").split(' ').toSet()
private val decimalHydration = Regex("\\d+\\.\\d+H2O(?:$|[·∙⋅])")
private val formulaNumber = Regex("[0-9]+(?:\\.[0-9]+)?")

internal fun parseFormula(raw: String): FormulaResult {
    val input = raw.trim()
    if (input.isEmpty()) return FormulaResult.Invalid("Enter a chemical formula.")
    if (input.length > 512) return FormulaResult.Invalid("The formula is too long.")
    val normalized = input.map { char ->
        if (char in '₀'..'₉') '0' + (char - '₀') else char
    }.joinToString("").replace(Regex("\\s*[·∙⋅]\\s*"), "·")
    if (decimalHydration.containsMatchIn(normalized))
        return FormulaResult.Invalid("Use a middle dot for hydration. The decimal dot here is ambiguous.")
    return try {
        val atoms = linkedMapOf<String, Double>()
        for (part in normalized.split('·')) {
            val parser = Stoichiometry(part)
            val coefficient = parser.quantity()
            mergeAtoms(atoms, parser.group(null, 0), coefficient)
        }
        FormulaResult.Parsed(atoms)
    } catch (error: FormulaError) {
        FormulaResult.Invalid(error.message ?: "The composition is ambiguous.")
    }
}

private class FormulaError(message: String) : IllegalArgumentException(message)
private fun mergeAtoms(target: MutableMap<String, Double>, values: Map<String, Double>, factor: Double) {
    values.forEach { (symbol, count) ->
        val total = (target[symbol] ?: 0.0) + factor * count
        if (!positive(total)) throw FormulaError("The atomic count is outside the supported range.")
        target[symbol] = total
    }
}

private class Stoichiometry(private val text: String) {
    private var cursor = 0
    fun quantity(): Double {
        val match = formulaNumber.matchAt(text, cursor) ?: return 1.0
        cursor += match.value.length
        return match.value.toDoubleOrNull()?.takeIf(::positive) ?: throw FormulaError("Atomic counts must be positive.")
    }

    fun group(end: Char?, depth: Int): Map<String, Double> {
        if (depth > 20) throw FormulaError("The formula has too many nested groups.")
        val group = linkedMapOf<String, Double>()
        while (cursor < text.length && text[cursor] != end) {
            val char = text[cursor++]
            when {
                char == '(' || char == '[' -> {
                    val nested = group(if (char == '(') ')' else ']', depth + 1)
                    mergeAtoms(group, nested, quantity())
                }
                char in 'A'..'Z' -> {
                    val symbol = if (text.getOrNull(cursor) in 'a'..'z') "$char${text[cursor++]}" else "$char"
                    if (symbol !in symbols) throw FormulaError("Unrecognized element or placeholder: $symbol.")
                    mergeAtoms(group, mapOf(symbol to 1.0), quantity())
                }
                else -> throw FormulaError("Variable composition, alternative occupancy, charges and ambiguous notation require an explicit composition.")
            }
        }
        if (end != null && text.getOrNull(cursor++) != end) throw FormulaError("Check the matching parentheses and brackets.")
        if (group.isEmpty()) throw FormulaError("Every formula segment must contain an element.")
        return group
    }
}

internal data class ElementMass(val symbol: String, val count: Double, val mass: Double)
internal data class MolarMass(val total: Double, val composition: List<ElementMass>)
internal fun molarMass(formula: FormulaResult.Parsed, elements: List<ElementReference>): MolarMass? {
    val bySymbol = elements.associateBy { it.symbol }
    val composition = formula.atoms.map { (symbol, count) ->
        val weight = bySymbol[symbol]?.standardWeight ?: return null
        val mass = count * weight
        if (!positive(mass)) return null
        ElementMass(symbol, count, mass)
    }
    return composition.sumOf { it.mass }.takeIf(::positive)?.let { MolarMass(it, composition) }
}
