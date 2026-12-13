package com.roshanravan.mineralatlas

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONObject

internal object ProjectIdentity {
    const val APP_NAME = "MineralAtlas"
    const val SUBTITLE = "Mineralogy · Gemology · Science"
    const val SUBTITLE_UPPER = "MINERALOGY · GEMOLOGY · SCIENCE"
    const val CREATOR_NAME = "Farshid Roshanravan"
    const val CREATOR_ROLE = "Founder & Creator of MineralAtlas"
    const val CREATOR_STARTUP_ROLES = "Gemologist · Appraiser · Author"
    const val CREATOR_IDENTITY_LINE = "Gemologist · Appraiser · Author · Independent Developer"
    const val CREATOR_PERSONAL_TAGLINE = "Jewelry by Profession, Geek by Passion."
    const val CREATOR_FULL_ROLES = "Gemologist · Appraiser · Diamond & Gemstone Dealer · Independent Author & Researcher"
    const val AFFILIATION = "Owner of Rayan Gems Inc."
    const val LOCATION = "New York, USA"
    const val ORIGIN_LINE = "Originally Pocket Minerals"
    const val TIMELINE_LINE = "Established 2009 · Reimagined 2026"
    const val TAGLINE = "Bridging gemological science, professional experience and technological innovation."
    const val SUPPORT_DESCRIPTION = "MineralAtlas is completely free and developed independently. If you find it useful, you can optionally support its ongoing development by buying the creator a coffee. Supporting is completely voluntary and does not unlock exclusive features."
    const val IDENTITY_NOTE = "Independent Scientific Software"
    const val DEVELOPMENT_STATUS = "Official Release"
    const val GITHUB_PROFILE_URL = "https://github.com/roshanravan"

    val aboutMineralAtlasParagraphs = listOf(
        "MineralAtlas is an independent scientific reference and professional toolkit dedicated to mineralogy, gemology and the practical study of gemstones.",
        "Originally developed as Pocket Minerals in 2009 for Windows and Windows Mobile, the project was reimagined in 2026 as MineralAtlas, combining an extensive mineralogical database with modern gemological identification systems, scientific calculators, graphical references and professional examination tools.",
        "Designed for gemologists, mineralogists, jewelry professionals, appraisers, collectors, researchers and students, MineralAtlas aims to make scientific knowledge accessible, practical and meaningful.",
        "The application is built around an offline-first philosophy, allowing its scientific resources and professional tools to remain accessible without an internet connection.",
        "Founded and created by Farshid Roshanravan, New York, USA.",
        "Established 2009 · Reimagined 2026.",
    )

    val creatorBiographyParagraphs = listOf(
        "Farshid Roshanravan is a New York-based gemologist, appraiser and professional dealer specializing in rare gemstones, fancy colored diamonds, antique, estate and important signed jewelry.",
        "As the owner of Rayan Gems Inc. and a member of the Diamond Dealers Club of New York (DDC) and the World Federation of Diamond Bourses (WFDB), his professional interests extend beyond the gemstone trade into gemological education, scientific research, industry analysis, technology and software development.",
        "He has authored and published independent articles, industry analyses, research-oriented publications and educational resources covering gemology, diamond identification, laboratory-grown diamonds, emerging screening technologies, market trends, consumer psychology and the evolving landscape of the jewelry industry.",
        "His work also includes open-access publications, interactive educational resources and visual knowledge maps designed to make complex scientific and industry-related subjects more accessible.",
        "By incorporating modern technology and artificial intelligence into his research, educational initiatives and software development, he continues to explore new ways of connecting traditional gemological expertise with digital innovation.",
        "Originally developed as Pocket Minerals in 2009, MineralAtlas represents the evolution of his vision to bring mineralogical knowledge, gemological science and professional examination tools together in one accessible scientific platform.",
        "Through MineralAtlas, he aims to serve gemologists, mineralogists, jewelry professionals, appraisers, collectors, researchers and students worldwide.",
    )

    val professionalExpertise = listOf(
        "Gemology and scientific identification",
        "Antique, estate and important signed jewelry",
        "Rare gemstones and fancy colored diamonds",
        "Jewelry appraisal and evaluation",
        "Diamond and gemstone trading",
        "Industry research and market analysis",
        "Gemological education",
        "Artificial intelligence and technology",
        "Scientific software development",
    )

    val professionalAffiliations = listOf(
        "Diamond Dealers Club of New York (DDC)",
        "World Federation of Diamond Bourses (WFDB)",
    )
}

/**
 * Single source of truth for official MineralAtlas links, community channels,
 * and optional voluntary creator support. Never embeds API tokens, payment SDKs,
 * analytics, or tracking parameters.
 */
internal object ProjectContactConfig {
    val confirmedEmail: String? = "roshanravan@gmail.com"
    val githubProfileUrl: String = "https://github.com/roshanravan"
    val mineralAtlasRepoUrl: String = "https://github.com/roshanravan/MineralAtlas"
    /**
     * Kept false while the MineralAtlas repository remains private so general users
     * are not directed to a 404/private repository page.
     */
    val isRepositoryPublic: Boolean = false
    val telegramChannelUrl: String? = "https://roshanravan.url.lol/mineralatlas"
    val koFiUrl: String = "https://ko-fi.com/roshanravan"
    val koFiUsername: String = "roshanravan"
    val contactCategories = listOf(
        "General inquiries",
        "Technical support",
        "Scientific corrections",
        "Research contributions",
        "Privacy inquiries",
        "Creator correspondence",
    )
}

internal data class CreatorPublication(
    val id: String,
    val title: String,
    val author: String,
    val category: String,
    val date: String,
    val type: String,
    val platform: String,
    val url: String,
    val abstract: String,
    val hasMindMap: Boolean = false,
) {
    fun matches(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return "$title $author $category $date $type $platform $abstract".lowercase().contains(q)
    }
}

internal data class CreatorMindMap(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val url: String,
    val format: String,
    val localThumbnailAsset: String? = null,
    val localImageAsset: String? = null,
) {
    fun matches(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return "$title $category $description $format".lowercase().contains(q)
    }
}

internal data class SoftwareProject(
    val id: String,
    val name: String,
    val period: String,
    val platform: String,
    val status: String,
    val description: String,
    val url: String? = null,
)

internal data class CreatorPortfolio(
    val schema: Int,
    val creator: String,
    val githubProfileUrl: String,
    val publications: List<CreatorPublication>,
    val mindMaps: List<CreatorMindMap>,
    val softwareProjects: List<SoftwareProject>,
)

internal data class InstalledBuildInfo(
    val versionName: String,
    val versionCode: Long,
    val status: String,
    val edition: String,
    val datasetRevision: String?,
)

internal fun readInstalledBuildInfo(context: Context, isPrivateEdition: Boolean, datasetRevision: String?): InstalledBuildInfo {
    val pkgInfo = try {
        if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
    } catch (_: Exception) {
        null
    }
    val vName = pkgInfo?.versionName?.takeIf(String::isNotBlank) ?: BuildConfig.VERSION_NAME
    val vCode = if (pkgInfo == null) BuildConfig.VERSION_CODE.toLong()
    else if (Build.VERSION.SDK_INT >= 28) pkgInfo.longVersionCode
    else @Suppress("DEPRECATION") pkgInfo.versionCode.toLong()
    val edition = when {
        isPrivateEdition || BuildConfig.EDITION_CHANNEL.equals("full", ignoreCase = true) -> "Full Edition"
        BuildConfig.EDITION_CHANNEL.equals("community-beta", ignoreCase = true) -> "Community Beta Edition"
        else -> "Standard Edition"
    }
    return InstalledBuildInfo(
        versionName = vName,
        versionCode = vCode,
        status = ProjectIdentity.DEVELOPMENT_STATUS,
        edition = edition,
        datasetRevision = datasetRevision,
    )
}

internal fun formatDiagnosticDeviceInfo(build: InstalledBuildInfo, manufacturer: String, model: String, androidRelease: String, sdkInt: Int): String =
    buildString {
        appendLine("Application: ${ProjectIdentity.APP_NAME}")
        appendLine("Version: ${build.versionName} (Build ${build.versionCode})")
        appendLine("Status: ${build.status}")
        appendLine("Edition: ${build.edition}")
        build.datasetRevision?.let { appendLine("Scientific database revision: $it") }
        appendLine("Device: $manufacturer $model")
        append("Android: $androidRelease (API $sdkInt)")
    }

internal fun formatBugReportTemplate(build: InstalledBuildInfo, manufacturer: String, model: String, androidRelease: String, sdkInt: Int): String =
    buildString {
        appendLine("=== MineralAtlas Closed Beta Bug Report ===")
        appendLine("Application version: ${build.versionName} (Build ${build.versionCode})")
        appendLine("Application edition: ${build.edition}")
        appendLine("Device: $manufacturer $model")
        appendLine("Android version: $androidRelease (API $sdkInt)")
        appendLine("Affected module: ")
        appendLine("Severity (Low / Medium / High / Crash): ")
        appendLine("Problem description: ")
        appendLine("Steps to reproduce: ")
        appendLine("Expected behavior: ")
        appendLine("Actual behavior: ")
        appendLine("Screenshots attached (Yes/No): ")
        append("Additional observations: ")
    }

internal fun parseCreatorPortfolio(jsonText: String): CreatorPortfolio {
    val root = JSONObject(jsonText)
    val schema = root.getInt("schema")
    require(schema == 1) { "Unsupported creator portfolio schema: $schema" }
    val pubsJson = root.getJSONArray("publications")
    val pubs = (0 until pubsJson.length()).map { i ->
        val o = pubsJson.getJSONObject(i)
        CreatorPublication(
            id = o.getString("id"),
            title = o.getString("title"),
            author = o.getString("author"),
            category = o.getString("category"),
            date = o.getString("date"),
            type = o.getString("type"),
            platform = o.getString("platform"),
            url = o.getString("url"),
            abstract = o.getString("abstract"),
            hasMindMap = o.optBoolean("hasMindMap", false),
        )
    }
    val mapsJson = root.getJSONArray("mindMaps")
    val maps = (0 until mapsJson.length()).map { i ->
        val o = mapsJson.getJSONObject(i)
        CreatorMindMap(
            id = o.getString("id"),
            title = o.getString("title"),
            category = o.getString("category"),
            description = o.getString("description"),
            url = o.getString("url"),
            format = o.getString("format"),
            localThumbnailAsset = o.optString("localThumbnailAsset").ifBlank { null },
            localImageAsset = o.optString("localImageAsset").ifBlank { null },
        )
    }
    val projJson = root.getJSONArray("softwareProjects")
    val projects = (0 until projJson.length()).map { i ->
        val o = projJson.getJSONObject(i)
        SoftwareProject(
            id = o.getString("id"),
            name = o.getString("name"),
            period = o.getString("period"),
            platform = o.getString("platform"),
            status = o.getString("status"),
            description = o.getString("description"),
            url = if (o.isNull("url")) null else o.optString("url").ifBlank { null },
        )
    }
    return CreatorPortfolio(
        schema = schema,
        creator = root.getString("creator"),
        githubProfileUrl = root.getString("githubProfileUrl"),
        publications = pubs,
        mindMaps = maps,
        softwareProjects = projects,
    )
}

@Volatile private var cachedPortfolio: Pair<String, CreatorPortfolio>? = null

internal fun loadCreatorPortfolio(context: Context): CreatorPortfolio? {
    val key = context.packageCodePath
    cachedPortfolio?.takeIf { it.first == key }?.let { return it.second }
    val loaded = try {
        context.assets.open("creator/portfolio.json").bufferedReader().use { parseCreatorPortfolio(it.readText()) }
    } catch (_: Exception) {
        null
    }
    if (loaded != null) cachedPortfolio = key to loaded
    return loaded
}
