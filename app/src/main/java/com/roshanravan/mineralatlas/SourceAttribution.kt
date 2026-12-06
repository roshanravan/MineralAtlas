package com.roshanravan.mineralatlas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal data class SourceReferenceDetail(
    val title: String,
    val authorOrInstitution: String? = null,
    val edition: String? = null,
    val year: String? = null,
    val pageOrChart: String? = null,
    val artworkId: String? = null,
    val technicalFilename: String? = null,
    val applicabilityNotes: String? = null,
) {
    fun shortLabel(): String = buildList {
        add(title)
        year?.takeIf(String::isNotBlank)?.let { if (!title.contains(it)) add("($it)") }
        pageOrChart?.takeIf(String::isNotBlank)?.let {
            val cleanPage = it.replace(Regex("""\s*·\s*PDF p\.\s*\d+""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""PDF p\.\s*\d+\s*·?\s*""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""printed p\.\s*""", RegexOption.IGNORE_CASE), "p. ")
                .trim()
            if (cleanPage.isNotBlank() && !cleanPage.startsWith("worksheet row", ignoreCase = true)) add(cleanPage)
        }
    }.joinToString(" · ")
}

private val FILE_EXTENSION_REGEX = Regex("""\.(pdf|wmf|eps|sqlite|json|jsonl|csv|webp|txt|mdb|xlsx|xls)\b""", RegexOption.IGNORE_CASE)
private val KNOWN_SOURCE_MAP: List<Pair<Regex, Triple<String, String?, String?>>> = listOf(
    Regex("""GI_LabManual(?:\.pdf)?|GIA Gem Identification Lab Manual""", RegexOption.IGNORE_CASE) to
        Triple("GIA Gem Identification Lab Manual", "Gemological Institute of America", null),
    Regex("""Gem Property Chart\s*A\s*&\s*B(?:\.pdf)?|GIA.*Gem Property Charts?\s*A\s*&\s*B""", RegexOption.IGNORE_CASE) to
        Triple("GIA Gem Property Charts A & B", "Gemological Institute of America", "1992"),
    Regex("""Dictionary Of Gems And Gemology(?:\.pdf)?""", RegexOption.IGNORE_CASE) to
        Triple("Dictionary of Gems and Gemology", "Mohsen Manutchehr-Danai", null),
    Regex("""Pocket Minerals(?:\s+SQLite)?""", RegexOption.IGNORE_CASE) to
        Triple("Pocket Minerals Reference Catalog", null, null),
    Regex("""Gems\s*&\s*Jewelry Appraising""", RegexOption.IGNORE_CASE) to
        Triple("Gems & Jewelry Appraising", "Anna M. Miller", "1988"),
    Regex("""Estimating Weights of Mounted Colored Stones""", RegexOption.IGNORE_CASE) to
        Triple("Estimating Weights of Mounted Colored Stones", "Charles I. Carmona", "Fall 1998"),
    Regex("""Gemmo\.eu""", RegexOption.IGNORE_CASE) to
        Triple("Gemmo.eu Gemological Reference", "Gemmo.eu", null),
    Regex("""International Ring Size(?:\s+Reference)?\s+Chart""", RegexOption.IGNORE_CASE) to
        Triple("International Ring Size Reference Chart", null, null),
)

/**
 * Strip raw filenames, extensions (.pdf/.wmf/.eps/.sqlite/.json/.csv/.webp), filesystem paths,
 * and technical PDF/worksheet counters from ordinary user-facing source labels.
 */
internal fun formatCleanSourceLabel(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    return parseSourceReference(trimmed).shortLabel()
}

/**
 * Parse a raw citation or source string into structured scientific provenance while preserving
 * internal technical metadata (pages, filenames, applicability notes) for expandable inspection.
 */
internal fun parseSourceReference(
    raw: String,
    artworkId: String? = null,
    technicalFilename: String? = null,
    applicabilityNotes: String? = null,
): SourceReferenceDetail {
    val trimmed = raw.trim()
    val hasRawFile = FILE_EXTENSION_REGEX.containsMatchIn(trimmed)
    val detectedFilename = technicalFilename ?: if (hasRawFile) trimmed else null

    // Extract page / chart references before cleaning title
    val printedPage = Regex("""printed p\.\s*([0-9ivx-]+)""", RegexOption.IGNORE_CASE).find(trimmed)?.groupValues?.get(1)
    val simplePage = Regex("""(?:^|[,\s·])p\.\s*([0-9ivx-]+)""", RegexOption.IGNORE_CASE).find(trimmed)?.groupValues?.get(1)
    val pdfPage = Regex("""PDF p\.\s*(\d+)""", RegexOption.IGNORE_CASE).find(trimmed)?.groupValues?.get(1)
    val worksheetRow = Regex("""worksheet row\s*(\d+)""", RegexOption.IGNORE_CASE).find(trimmed)?.groupValues?.get(1)
    val yearMatch = Regex("""\b(19\d{2}|20\d{2})\b""").find(trimmed)?.groupValues?.get(1)

    // Extract scope/applicability segments after page markers (e.g., "transparent red, pink, and purple gems")
    val segments = trimmed.split("·").map(String::trim).filter(String::isNotBlank)
    val extraNotes = buildList {
        applicabilityNotes?.takeIf(String::isNotBlank)?.let(::add)
        segments.drop(1).forEach { seg ->
            val lower = seg.lowercase()
            val isMeta = lower.startsWith("pdf p.") || lower.startsWith("printed p.") ||
                lower.startsWith("worksheet row") || lower.matches(Regex("""(19|20)\d{2}""")) ||
                lower.startsWith("gem property chart")
            if (!isMeta && !KNOWN_SOURCE_MAP.any { it.first.containsMatchIn(seg) } && seg.length > 3) {
                add(seg.replace(FILE_EXTENSION_REGEX, ""))
            }
        }
    }.distinct().joinToString(" · ").ifBlank { null }

    val pageSummary = buildList {
        when {
            printedPage != null -> add("p. $printedPage")
            simplePage != null -> add("p. $simplePage")
        }
        if (pdfPage != null && printedPage == null && simplePage == null) add("Ref. p. $pdfPage")
        if (worksheetRow != null) add("Chart entry $worksheetRow")
    }.joinToString(" · ").ifBlank { null }

    for ((regex, mapped) in KNOWN_SOURCE_MAP) {
        if (regex.containsMatchIn(trimmed)) {
            return SourceReferenceDetail(
                title = mapped.first,
                authorOrInstitution = mapped.second,
                year = yearMatch ?: mapped.third,
                pageOrChart = pageSummary,
                artworkId = artworkId,
                technicalFilename = detectedFilename,
                applicabilityNotes = extraNotes,
            )
        }
    }

    // Generic safe cleanup: strip path segments and file extensions without inventing titles
    var cleanTitle = segments.firstOrNull() ?: trimmed
    if (cleanTitle.contains('/') || cleanTitle.contains('\\')) {
        val parts = cleanTitle.split('/', '\\').filter(String::isNotBlank)
        cleanTitle = parts.lastOrNull() ?: cleanTitle
    }
    cleanTitle = cleanTitle
        .replace(FILE_EXTENSION_REGEX, "")
        .replace(Regex("""\s*\(\s*(?:19|20)\d{2}\s*\)\s*$"""), "")
        .replace(Regex("""\s*,\s*p\.\s*[0-9ivx-]+.*$""", RegexOption.IGNORE_CASE), "")
        .trim()
        .ifBlank { "Local Scientific Reference" }

    return SourceReferenceDetail(
        title = cleanTitle,
        year = yearMatch,
        pageOrChart = pageSummary,
        artworkId = artworkId,
        technicalFilename = detectedFilename,
        applicabilityNotes = extraNotes,
    )
}

internal fun GemSource.toReferenceDetail(): SourceReferenceDetail = SourceReferenceDetail(
    title = formatCleanSourceLabel(title).ifBlank { title.replace(FILE_EXTENSION_REGEX, "").trim() },
    authorOrInstitution = author.takeIf(String::isNotBlank),
    year = date.takeIf(String::isNotBlank),
    applicabilityNotes = listOfNotNull(
        applies.takeIf(String::isNotBlank),
        limitations.takeIf(String::isNotBlank),
        verification.takeIf(String::isNotBlank),
    ).joinToString(" · ").ifBlank { null },
)

@Composable
internal fun SourceReferencesSection(
    references: List<SourceReferenceDetail>,
    heading: String = "Sources & References",
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
) {
    val distinct = remember(references) {
        references.distinctBy { "${it.title}|${it.pageOrChart}|${it.technicalFilename}|${it.artworkId}" }
    }
    if (distinct.isEmpty()) return
    var expanded by remember(distinct) { mutableStateOf(initiallyExpanded) }
    OutlinedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "$heading (${distinct.size})",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    if (expanded) "Hide" else "Show",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (!expanded) {
                Text(
                    distinct.map { it.title }.distinct().take(3).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                HorizontalDivider()
                distinct.forEachIndexed { idx, ref ->
                    if (idx > 0) HorizontalDivider(Modifier.padding(vertical = 2.dp))
                    SourceReferenceBlock(ref)
                }
            }
        }
    }
}

@Composable
internal fun SourceReferenceBlock(ref: SourceReferenceDetail) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(ref.title, style = MaterialTheme.typography.labelLarge)
        val meta = buildList {
            ref.authorOrInstitution?.takeIf(String::isNotBlank)?.let(::add)
            ref.edition?.takeIf(String::isNotBlank)?.let(::add)
            ref.year?.takeIf(String::isNotBlank)?.let(::add)
            ref.pageOrChart?.takeIf(String::isNotBlank)?.let(::add)
        }
        if (meta.isNotEmpty()) {
            Text(
                meta.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ref.applicabilityNotes?.takeIf(String::isNotBlank)?.let {
            Text(it, style = MaterialTheme.typography.bodySmall)
        }
        val tech = buildList {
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

@Composable
internal fun SourceInfoButton(
    references: List<SourceReferenceDetail>,
    dialogTitle: String = "Sources & References",
) {
    if (references.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }, modifier = Modifier.size(32.dp)) {
        Icon(Icons.Outlined.Info, dialogTitle, tint = MaterialTheme.colorScheme.primary)
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(dialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    references.distinctBy { "${it.title}|${it.pageOrChart}|${it.technicalFilename}" }.forEachIndexed { idx, ref ->
                        if (idx > 0) HorizontalDivider()
                        SourceReferenceBlock(ref)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Close") } },
        )
    }
}
