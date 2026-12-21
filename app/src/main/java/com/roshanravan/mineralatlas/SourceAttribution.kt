package com.roshanravan.mineralatlas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal data class SourceReferenceDetail(
    val title: String,
    val authorOrInstitution: String? = null,
    val publisher: String? = null,
    val edition: String? = null,
    val year: String? = null,
    val pageOrChart: String? = null,
    val sourceId: String? = null,
    val artworkId: String? = null,
    val technicalFilename: String? = null,
    val applicabilityNotes: String? = null,
    val limitations: String? = null,
    val sourceUrl: String? = null,
    val licensingInfo: String? = null,
) {
    fun shortLabel(): String = title.trim().ifBlank { "Local Scientific Reference" }
}

private val FILE_EXTENSION_REGEX = Regex("""\.(pdf|wmf|eps|sqlite|json|jsonl|csv|webp|txt|mdb|xlsx|xls)\b""", RegexOption.IGNORE_CASE)
private val EDITION_REGEX = Regex("""\b(\d+(?:st|nd|rd|th)\s+ed\.)""", RegexOption.IGNORE_CASE)

private data class KnownSourceSpec(
    val pattern: Regex,
    val title: String,
    val author: String? = null,
    val publisher: String? = null,
    val year: String? = null,
)

private val KNOWN_SOURCE_MAP: List<KnownSourceSpec> = listOf(
    KnownSourceSpec(
        Regex("""GI_LabManual(?:\.pdf)?|GIA Gem Identification Lab Manual""", RegexOption.IGNORE_CASE),
        title = "GIA Gem Identification Lab Manual",
        author = "Gemological Institute of America",
    ),
    KnownSourceSpec(
        Regex("""Gem Property Chart\s*A\s*&\s*B(?:\.pdf)?|GIA.*Gem Property Charts?\s*A\s*&\s*B""", RegexOption.IGNORE_CASE),
        title = "GIA Gem Property Charts A & B",
        author = "Gemological Institute of America",
        year = "1992",
    ),
    KnownSourceSpec(
        Regex("""Dictionary Of Gems And Gemology(?:\.pdf)?""", RegexOption.IGNORE_CASE),
        title = "Dictionary of Gems and Gemology",
    ),
    KnownSourceSpec(
        Regex("""Pocket Minerals(?:\s+SQLite)?""", RegexOption.IGNORE_CASE),
        title = "Pocket Minerals Reference Catalog",
    ),
    KnownSourceSpec(
        Regex("""Gems\s*(?:&|and)\s*Jewelry Appraising""", RegexOption.IGNORE_CASE),
        title = "Gems & Jewelry Appraising",
        author = "Anna M. Miller",
        year = "1988",
    ),
    KnownSourceSpec(
        Regex("""Estimating Weights of Mounted Colored Stones""", RegexOption.IGNORE_CASE),
        title = "Estimating Weights of Mounted Colored Stones",
        author = "Charles I. Carmona",
        year = "Fall 1998",
    ),
    KnownSourceSpec(
        Regex("""Gemmo\.eu""", RegexOption.IGNORE_CASE),
        title = "Gemmo.eu Gemological Reference",
        author = "Gemmo.eu",
    ),
    KnownSourceSpec(
        Regex("""International Ring Size(?:\s+Reference)?\s+Chart""", RegexOption.IGNORE_CASE),
        title = "International Ring Size Reference Chart",
    ),
    KnownSourceSpec(
        Regex("""Diamond Cut Technical Archive""", RegexOption.IGNORE_CASE),
        title = "Diamond Cut Technical Archive",
    ),
    KnownSourceSpec(
        Regex("""Diamond Shapes Collection""", RegexOption.IGNORE_CASE),
        title = "Diamond Shapes Reference Collection",
    ),
    KnownSourceSpec(
        Regex("""CIE\s*15(?::2018)?|CIE\s*1931""", RegexOption.IGNORE_CASE),
        title = "CIE 15:2018 Colorimetry (4th Edition)",
        author = "International Commission on Illumination (CIE)",
        year = "2018",
    ),
    KnownSourceSpec(
        Regex("""Sharma.*2005|CIEDE2000""", RegexOption.IGNORE_CASE),
        title = "The CIEDE2000 Color-Difference Formula: Implementation Notes, Supplementary Test Data, and Mathematical Observations",
        author = "G. Sharma, W. Wu & E. N. Dalal",
        publisher = "Color Research & Application 30(1), 21–30",
        year = "2005",
    ),
    KnownSourceSpec(
        Regex("""W3C CSS Color.*4|Ottosson.*OKLab|OKLab/OKLCH""", RegexOption.IGNORE_CASE),
        title = "W3C CSS Color Module Level 4 / OKLab Perceptual Color Space",
        author = "B. Ottosson & W3C CSS Working Group",
        year = "2020–2024",
    ),
    KnownSourceSpec(
        Regex("""ASTM\s*D1535|Newhall.*1943|Munsell\s+Renotation""", RegexOption.IGNORE_CASE),
        title = "Final Report of the O.S.A. Subcommittee on the Spacing of the Munsell Colors / ASTM D1535-08",
        author = "S. M. Newhall, D. Nickerson & D. B. Judd / ASTM International",
        year = "1943 / 2008",
    ),
    KnownSourceSpec(
        Regex("""Lam\s*1985|Bradford\s+CAT""", RegexOption.IGNORE_CASE),
        title = "Metamerism and Colour Constancy (Bradford Chromatic Adaptation Transform / ICC v4)",
        author = "K. M. Lam",
        year = "1985",
    ),
    KnownSourceSpec(
        Regex("""IEC\s*61966-2-1""", RegexOption.IGNORE_CASE),
        title = "IEC 61966-2-1:1999 Default RGB Colour Space — sRGB",
        author = "International Electrotechnical Commission",
        year = "1999",
    ),
    KnownSourceSpec(
        Regex("""Liu\s+et\s+al\.\s*1994|Sun\s+et\s+al\.\s*2017""", RegexOption.IGNORE_CASE),
        title = "Quantitative Color-Change & Cross-Illuminant Appearance Evaluation in Gemstones",
        author = "Y. Liu et al. (1994) / Z. Sun et al. (2017, Gems & Gemology)",
        year = "1994 / 2017",
    ),
)

/**
 * Strip raw filenames, extensions (.pdf/.wmf/.eps/.sqlite/.json/.csv/.webp), filesystem paths,
 * and technical PDF/worksheet counters, returning only the clean human-readable publication title.
 */
internal fun formatCleanSourceLabel(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    return parseSourceReference(trimmed).title
}

/**
 * Format the compact inline attribution label:
 * - Single distinct publication: "Source: <Clean Title>"
 * - Multiple distinct publications: "Sources (N)"
 */
internal fun formatCompactSourceSummary(references: List<SourceReferenceDetail>): String {
    val distinctTitles = references.map { it.title.trim() }.filter(String::isNotBlank).distinct()
    return when {
        distinctTitles.isEmpty() -> ""
        distinctTitles.size == 1 -> "Source: ${distinctTitles.single()}"
        else -> "Sources (${distinctTitles.size})"
    }
}

/**
 * Parse a raw citation or source string into structured bibliographic provenance while preserving
 * internal technical metadata (pages, filenames, applicability notes) for the compact Info dialog.
 */
internal fun parseSourceReference(
    raw: String,
    authorOverride: String? = null,
    artworkId: String? = null,
    technicalFilename: String? = null,
    applicabilityNotes: String? = null,
): SourceReferenceDetail {
    val trimmed = raw.trim()
    val hasRawFile = FILE_EXTENSION_REGEX.containsMatchIn(trimmed)
    val detectedFilename = technicalFilename ?: if (hasRawFile) trimmed else null

    val printedPage = Regex("""printed p\.\s*([0-9ivx-]+)""", RegexOption.IGNORE_CASE).find(trimmed)?.groupValues?.get(1)
    val simplePage = Regex("""(?:^|[,\s·])pp?\.\s*([0-9ivx,\s-]+)""", RegexOption.IGNORE_CASE).find(trimmed)?.groupValues?.get(1)?.trim()
    val pdfPage = Regex("""PDF pp?\.\s*([0-9,\s-]+)""", RegexOption.IGNORE_CASE).find(trimmed)?.groupValues?.get(1)?.trim()
    val worksheetRow = Regex("""worksheet row\s*(\d+)""", RegexOption.IGNORE_CASE).find(trimmed)?.groupValues?.get(1)
    val yearMatch = Regex("""\b(19\d{2}|20\d{2})\b""").find(trimmed)?.groupValues?.get(1)
    val editionMatch = EDITION_REGEX.find(trimmed)?.groupValues?.get(1)

    val segments = trimmed.split("·").map(String::trim).filter(String::isNotBlank)
    val detectedPublisher = segments.firstOrNull { it.equals("Springer", ignoreCase = true) }

    val extraNotes = buildList {
        applicabilityNotes?.takeIf(String::isNotBlank)?.let(::add)
        segments.drop(1).forEach { seg ->
            val lower = seg.lowercase()
            val isMeta = lower.startsWith("pdf p") || lower.startsWith("printed p.") ||
                lower.startsWith("worksheet row") || lower.matches(Regex("""(19|20)\d{2}""")) ||
                lower.startsWith("gem property chart") || lower.equals("springer") ||
                EDITION_REGEX.containsMatchIn(seg) || lower.startsWith("weight estimation formulas")
            if (!isMeta && !KNOWN_SOURCE_MAP.any { it.pattern.containsMatchIn(seg) } && seg.length > 2) {
                add(seg.replace(FILE_EXTENSION_REGEX, ""))
            }
        }
    }.distinct().joinToString(" · ").ifBlank { null }

    val pageSummary = buildList {
        when {
            printedPage != null -> add("p. $printedPage")
            simplePage != null -> add(if (simplePage.contains(',')) "pp. $simplePage" else "p. $simplePage")
            pdfPage != null -> add(if (pdfPage.contains(',')) "pp. $pdfPage" else "p. $pdfPage")
        }
        if (worksheetRow != null) add("Chart entry $worksheetRow")
    }.joinToString(" · ").ifBlank { null }

    for (spec in KNOWN_SOURCE_MAP) {
        if (spec.pattern.containsMatchIn(trimmed)) {
            return SourceReferenceDetail(
                title = spec.title,
                authorOrInstitution = authorOverride?.takeIf(String::isNotBlank) ?: spec.author,
                publisher = detectedPublisher ?: spec.publisher,
                edition = editionMatch,
                year = yearMatch ?: spec.year,
                pageOrChart = pageSummary,
                artworkId = artworkId,
                technicalFilename = detectedFilename,
                applicabilityNotes = extraNotes,
            )
        }
    }

    var cleanTitle = segments.firstOrNull() ?: trimmed
    if (cleanTitle.contains('/') || cleanTitle.contains('\\')) {
        val parts = cleanTitle.split('/', '\\').filter(String::isNotBlank)
        cleanTitle = parts.lastOrNull() ?: cleanTitle
    }
    cleanTitle = cleanTitle
        .replace(FILE_EXTENSION_REGEX, "")
        .replace(Regex("""\s*\(\s*(?:19|20)\d{2}\s*\)\s*$"""), "")
        .replace(Regex("""\s*,\s*pp?\.\s*[0-9ivx,\s-]+.*$""", RegexOption.IGNORE_CASE), "")
        .trim()
        .ifBlank { "Local Scientific Reference" }

    return SourceReferenceDetail(
        title = cleanTitle,
        authorOrInstitution = authorOverride?.takeIf(String::isNotBlank),
        publisher = detectedPublisher,
        edition = editionMatch,
        year = yearMatch,
        pageOrChart = pageSummary,
        artworkId = artworkId,
        technicalFilename = detectedFilename,
        applicabilityNotes = extraNotes,
    )
}

internal fun GemSource.toReferenceDetail(): SourceReferenceDetail {
    val parsed = parseSourceReference(title, authorOverride = author)
    return parsed.copy(
        year = parsed.year ?: date.takeIf(String::isNotBlank),
        sourceUrl = url.takeIf(String::isNotBlank),
        applicabilityNotes = listOfNotNull(
            applies.takeIf(String::isNotBlank),
            verification.takeIf(String::isNotBlank),
        ).joinToString(" · ").ifBlank { parsed.applicabilityNotes },
        limitations = limitations.takeIf(String::isNotBlank),
    )
}

internal fun DictionaryCitation.toReferenceDetail(): SourceReferenceDetail {
    val parsed = parseSourceReference(edition, authorOverride = author)
    val pageText = pages.takeIf { it.isNotEmpty() }?.let {
        if (it.size == 1) "p. ${it.single()}" else "pp. ${it.joinToString(", ")}"
    }
    return parsed.copy(pageOrChart = pageText ?: parsed.pageOrChart)
}

/**
 * MA-007: Ordinary application interfaces do not display visible scientific source badges,
 * bibliographic popups, or citation icons. Complete source provenance remains preserved
 * internally in structured repository metadata and documentation.
 */
@Composable
internal fun ContextualSourceInfoIcon(
    @Suppress("UNUSED_PARAMETER") references: List<SourceReferenceDetail>,
    @Suppress("UNUSED_PARAMETER") modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") contentDescription: String = "Scientific reference details",
) {
    // Intentionally silent in ordinary UI per MA-007.
}

/**
 * Application-wide contextual provenance entry point. Renders only an unobtrusive info icon
 * in normal interfaces and displays full bibliographic details in a compact dialog on tap.
 */
@Composable
internal fun SourceAttributionLine(
    references: List<SourceReferenceDetail>,
    modifier: Modifier = Modifier,
) {
    ContextualSourceInfoIcon(references = references, modifier = modifier)
}

/** Backward-compatible entry point delegating to the unobtrusive contextual info icon standard. */
@Composable
internal fun SourceReferencesSection(
    references: List<SourceReferenceDetail>,
    @Suppress("UNUSED_PARAMETER") heading: String = "Sources",
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") initiallyExpanded: Boolean = false,
) {
    ContextualSourceInfoIcon(references = references, modifier = modifier)
}

@Composable
internal fun SourceReferenceBlock(ref: SourceReferenceDetail) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(ref.title, style = MaterialTheme.typography.titleSmall)
        ref.authorOrInstitution?.takeIf(String::isNotBlank)?.let {
            Text("Author / Institution: $it", style = MaterialTheme.typography.bodySmall)
        }
        val pubLine = listOfNotNull(
            ref.publisher?.takeIf(String::isNotBlank)?.let { "Publisher: $it" },
            ref.edition?.takeIf(String::isNotBlank)?.let { "Edition: $it" },
            ref.year?.takeIf(String::isNotBlank)?.let { "Year: $it" },
        ).joinToString(" · ")
        if (pubLine.isNotBlank()) {
            Text(pubLine, style = MaterialTheme.typography.bodySmall)
        }
        ref.pageOrChart?.takeIf(String::isNotBlank)?.let {
            Text("Reference: $it", style = MaterialTheme.typography.bodySmall)
        }
        ref.applicabilityNotes?.takeIf(String::isNotBlank)?.let {
            Text("Applicability: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ref.limitations?.takeIf(String::isNotBlank)?.let {
            Text("Limitations: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ref.sourceUrl?.takeIf(String::isNotBlank)?.let {
            Text("URL: $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ref.licensingInfo?.takeIf(String::isNotBlank)?.let {
            Text("Licensing: $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val tech = buildList {
            ref.sourceId?.takeIf(String::isNotBlank)?.let { add("Source ID: $it") }
            ref.technicalFilename?.takeIf(String::isNotBlank)?.let { add("Archive record: $it") }
            ref.artworkId?.takeIf(String::isNotBlank)?.let { add("ID: ${it.take(22)}") }
        }
        if (tech.isNotEmpty()) {
            Text(
                tech.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
