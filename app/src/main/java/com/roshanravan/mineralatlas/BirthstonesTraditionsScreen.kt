package com.roshanravan.mineralatlas

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private enum class BirthstonesTab(val label: String) {
    BirthstoneFinder("Birthstone Finder"),
    AnniversaryFinder("Anniversary Finder"),
    GiftFinder("Gift Finder"),
    Traditions("Zodiac, Planetary & Days"),
    SymbolismFolklore("Symbolism & Folklore"),
}

private enum class TraditionSubSection(val label: String) {
    Zodiac("Zodiac (12)"),
    Seasonal("Seasonal (4)"),
    Planetary("Planetary & Navaratna (9)"),
    DaysOfWeek("Days of Week (7)"),
}

private enum class FolkloreSubSection(val label: String) {
    Symbolism("Historical Symbolism (16)"),
    Cultural("Cultural Traditions (12)"),
}

private fun parseAccentColor(hex: String, fallback: Color): Color {
    val clean = hex.trim().removePrefix("#")
    val parsed = clean.toLongOrNull(16) ?: return fallback
    return if (clean.length == 6) Color(0xFF000000L or parsed) else fallback
}

private fun traditionReferenceDetails(dataset: BirthstonesTraditionsDataset): List<SourceReferenceDetail> =
    dataset.sources.map { s ->
        SourceReferenceDetail(
            title = s.title,
            authorOrInstitution = s.author,
            year = s.year,
            licensingInfo = s.category,
            applicabilityNotes = "Factual reference synthesized for offline jewelry & gemology education",
        )
    }

@Composable
internal fun BirthstonesTraditionsScreen(
    initialQuery: String = "",
    onOpenEncyclopedia: (String) -> Unit = {},
    onOpenPearlLab: (String) -> Unit = {},
    onOpenFancyDiamondLab: (String) -> Unit = {},
    onOpenMetalsLab: (String) -> Unit = {},
    onOpenDesignAtlas: (String) -> Unit = {},
    onOpenHistory: (String) -> Unit = {},
    onOpenDictionary: (String) -> Unit = {},
    onOpenCalibrated: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val dataset = remember(context) { BirthstonesTraditionsStore.loadDataset(context) }

    var activeTab by rememberSaveable { mutableStateOf(BirthstonesTab.BirthstoneFinder) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var favorites by remember { mutableStateOf(BirthstonesTraditionsStore.loadFavorites(context)) }

    // Birthstone Finder state
    var selectedMonth by rememberSaveable { mutableStateOf(10) } // October default shows rich multi-gem + regional comparison
    var selectedDayText by rememberSaveable { mutableStateOf("15") }
    var selectedWeekday by rememberSaveable { mutableStateOf("Sunday") }

    // Anniversary Finder state
    var anniversaryYearText by rememberSaveable { mutableStateOf("25") }

    // Gift Finder state
    var selectedOccasionId by rememberSaveable { mutableStateOf("occ_birthday") }
    var giftMonthFilter by rememberSaveable { mutableStateOf(0) } // 0 = Any
    var giftAnnivYearText by rememberSaveable { mutableStateOf("") }
    var giftDurability by rememberSaveable { mutableStateOf(GiftDurabilityFilter.Any) }
    var giftColorQuery by rememberSaveable { mutableStateOf("") }
    var giftMetalQuery by rememberSaveable { mutableStateOf("") }

    // Sub-section filters
    var traditionSection by rememberSaveable { mutableStateOf(TraditionSubSection.Zodiac) }
    var folkloreSection by rememberSaveable { mutableStateOf(FolkloreSubSection.Symbolism) }

    // Support direct deep-links from Universal Tool Finder & Workspaces
    LaunchedEffect(initialQuery) {
        val raw = initialQuery.trim()
        if (raw.isEmpty()) return@LaunchedEffect
        val parts = raw.split('|', limit = 2)
        val first = parts[0].trim().lowercase()
        val tail = parts.getOrNull(1)?.trim().orEmpty()
        when (first) {
            "subtool:birthstone", "subtool:birthstones" -> {
                activeTab = BirthstonesTab.BirthstoneFinder
                BirthstonesTraditionsEngine.findBirthstoneByName(dataset, tail)?.let {
                    selectedMonth = it.monthNumber
                }
                return@LaunchedEffect
            }
            "subtool:anniversary", "subtool:anniversaries" -> {
                activeTab = BirthstonesTab.AnniversaryFinder
                tail.filter { it.isDigit() }.toIntOrNull()?.let { anniversaryYearText = it.toString() }
                return@LaunchedEffect
            }
            "subtool:gift", "subtool:gift_finder" -> {
                activeTab = BirthstonesTab.GiftFinder
                if (tail.isNotEmpty()) {
                    dataset.giftOccasions.firstOrNull {
                        it.id.equals(tail, true) || it.occasion.contains(tail, true)
                    }?.let { selectedOccasionId = it.id }
                }
                return@LaunchedEffect
            }
            "subtool:traditions", "subtool:zodiac" -> {
                activeTab = BirthstonesTab.Traditions
                traditionSection = TraditionSubSection.Zodiac
                return@LaunchedEffect
            }
            "subtool:planetary", "subtool:navaratna" -> {
                activeTab = BirthstonesTab.Traditions
                traditionSection = TraditionSubSection.Planetary
                return@LaunchedEffect
            }
            "subtool:folklore", "subtool:symbolism" -> {
                activeTab = BirthstonesTab.SymbolismFolklore
                return@LaunchedEffect
            }
        }
        // Smart auto-detection for free-text queries
        val q = tail.ifEmpty { raw }
        val lower = q.lowercase()
        val directMonth = BirthstonesTraditionsEngine.findBirthstoneByName(dataset, q)
        val yearNum = lower.removeSuffix("st").removeSuffix("nd").removeSuffix("rd").removeSuffix("th").toIntOrNull()
        when {
            directMonth != null -> {
                selectedMonth = directMonth.monthNumber
                activeTab = BirthstonesTab.BirthstoneFinder
            }
            lower.contains("anniversary") || lower.contains("jubilee") || (yearNum != null && yearNum in 1..75) -> {
                activeTab = BirthstonesTab.AnniversaryFinder
                if (yearNum != null) anniversaryYearText = yearNum.toString()
            }
            lower.contains("gift") -> {
                activeTab = BirthstonesTab.GiftFinder
            }
            lower.contains("navaratna") || lower.contains("planet") -> {
                activeTab = BirthstonesTab.Traditions
                traditionSection = TraditionSubSection.Planetary
            }
            lower.contains("zodiac") -> {
                activeTab = BirthstonesTab.Traditions
                traditionSection = TraditionSubSection.Zodiac
            }
            else -> {
                searchQuery = q
            }
        }
    }

    val searchHits = remember(dataset, searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else BirthstonesTraditionsEngine.searchAll(dataset, searchQuery)
    }

    fun toggleFav(key: String) {
        favorites = BirthstonesTraditionsStore.toggleFavorite(context, key)
    }

    Column(Modifier.fillMaxSize()) {
        // Header + Search + Favorites toggle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Birthstones, Anniversaries & Traditions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "${dataset.monthBirthstones.size} months · ${dataset.weddingAnniversaries.size} anniversaries · ${dataset.totalRecords} offline records",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ContextualSourceInfoIcon(traditionReferenceDetails(dataset))
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text("Search month, year, gem, zodiac, metal, occasion…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                )
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    label = { Text("${favorites.size}") },
                    leadingIcon = {
                        Icon(
                            if (favoritesOnly) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorites filter",
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            }
        }

        // Live global search results overlay when typing a query
        if (searchQuery.isNotBlank()) {
            GlobalTraditionSearchList(
                query = searchQuery,
                hits = searchHits,
                favorites = favorites,
                favoritesOnly = favoritesOnly,
                onToggleFavorite = ::toggleFav,
                onJumpToHit = { hit ->
                    searchQuery = ""
                    when (hit.category) {
                        TraditionSearchCategory.Birthstone -> {
                            hit.monthNumber?.let { selectedMonth = it }
                            activeTab = BirthstonesTab.BirthstoneFinder
                        }
                        TraditionSearchCategory.Anniversary -> {
                            hit.anniversaryYear?.let { anniversaryYearText = it.toString() }
                            activeTab = BirthstonesTab.AnniversaryFinder
                        }
                        TraditionSearchCategory.GiftOccasion -> {
                            hit.occasionId?.let { selectedOccasionId = it }
                            activeTab = BirthstonesTab.GiftFinder
                        }
                        TraditionSearchCategory.Zodiac -> {
                            traditionSection = TraditionSubSection.Zodiac
                            activeTab = BirthstonesTab.Traditions
                        }
                        TraditionSearchCategory.Season -> {
                            traditionSection = TraditionSubSection.Seasonal
                            activeTab = BirthstonesTab.Traditions
                        }
                        TraditionSearchCategory.Planetary -> {
                            traditionSection = TraditionSubSection.Planetary
                            activeTab = BirthstonesTab.Traditions
                        }
                        TraditionSearchCategory.DayOfWeek -> {
                            traditionSection = TraditionSubSection.DaysOfWeek
                            activeTab = BirthstonesTab.Traditions
                        }
                        TraditionSearchCategory.Symbolism -> {
                            folkloreSection = FolkloreSubSection.Symbolism
                            activeTab = BirthstonesTab.SymbolismFolklore
                        }
                        TraditionSearchCategory.Culture -> {
                            folkloreSection = FolkloreSubSection.Cultural
                            activeTab = BirthstonesTab.SymbolismFolklore
                        }
                    }
                },
                onOpenEncyclopedia = onOpenEncyclopedia,
            )
            return@Column
        }

        // Scrollable 5-tab bar
        PrimaryScrollableTabRow(selectedTabIndex = activeTab.ordinal, edgePadding = 12.dp) {
            BirthstonesTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (activeTab) {
            BirthstonesTab.BirthstoneFinder -> BirthstoneFinderTab(
                dataset = dataset,
                selectedMonth = selectedMonth,
                onSelectMonth = { selectedMonth = it },
                selectedDayText = selectedDayText,
                onDayTextChange = { selectedDayText = it.filter(Char::isDigit).take(2) },
                selectedWeekday = selectedWeekday,
                onSelectWeekday = { selectedWeekday = it },
                favorites = favorites,
                favoritesOnly = favoritesOnly,
                onToggleFavorite = ::toggleFav,
                onOpenEncyclopedia = onOpenEncyclopedia,
                onOpenPearlLab = onOpenPearlLab,
                onOpenFancyDiamondLab = onOpenFancyDiamondLab,
                onOpenDictionary = onOpenDictionary,
            )

            BirthstonesTab.AnniversaryFinder -> AnniversaryFinderTab(
                dataset = dataset,
                yearText = anniversaryYearText,
                onYearTextChange = { anniversaryYearText = it.filter(Char::isDigit).take(3) },
                favorites = favorites,
                favoritesOnly = favoritesOnly,
                onToggleFavorite = ::toggleFav,
                onOpenEncyclopedia = onOpenEncyclopedia,
                onOpenMetalsLab = onOpenMetalsLab,
                onOpenPearlLab = onOpenPearlLab,
            )

            BirthstonesTab.GiftFinder -> GiftFinderTab(
                dataset = dataset,
                selectedOccasionId = selectedOccasionId,
                onSelectOccasion = { selectedOccasionId = it },
                monthFilter = giftMonthFilter,
                onMonthFilter = { giftMonthFilter = it },
                annivYearText = giftAnnivYearText,
                onAnnivYearText = { giftAnnivYearText = it.filter(Char::isDigit).take(3) },
                durability = giftDurability,
                onDurability = { giftDurability = it },
                colorQuery = giftColorQuery,
                onColorQuery = { giftColorQuery = it },
                metalQuery = giftMetalQuery,
                onMetalQuery = { giftMetalQuery = it },
                onOpenEncyclopedia = onOpenEncyclopedia,
                onOpenMetalsLab = onOpenMetalsLab,
                onOpenDesignAtlas = onOpenDesignAtlas,
                onOpenCalibrated = onOpenCalibrated,
            )

            BirthstonesTab.Traditions -> TraditionsTab(
                dataset = dataset,
                section = traditionSection,
                onSection = { traditionSection = it },
                favorites = favorites,
                favoritesOnly = favoritesOnly,
                onToggleFavorite = ::toggleFav,
                onOpenEncyclopedia = onOpenEncyclopedia,
                onOpenPearlLab = onOpenPearlLab,
            )

            BirthstonesTab.SymbolismFolklore -> SymbolismFolkloreTab(
                dataset = dataset,
                section = folkloreSection,
                onSection = { folkloreSection = it },
                favorites = favorites,
                favoritesOnly = favoritesOnly,
                onToggleFavorite = ::toggleFav,
                onOpenEncyclopedia = onOpenEncyclopedia,
                onOpenHistory = onOpenHistory,
            )
        }
    }
}

@Composable
private fun ScientificDistinctionBanner(disclaimer: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Trade Conventions vs. Cultural Traditions",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                disclaimer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun GlobalTraditionSearchList(
    query: String,
    hits: List<TraditionSearchHit>,
    favorites: Set<String>,
    favoritesOnly: Boolean,
    onToggleFavorite: (String) -> Unit,
    onJumpToHit: (TraditionSearchHit) -> Unit,
    onOpenEncyclopedia: (String) -> Unit,
) {
    val visible = remember(hits, favorites, favoritesOnly) {
        if (!favoritesOnly) hits else hits.filter { it.favoriteKey != null && it.favoriteKey in favorites }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                "${visible.size} offline matches for \"$query\"",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (visible.isEmpty()) {
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Text(
                        "No matching birthstones, anniversaries, zodiac signs, metals, or traditions found. Try a month (e.g. October), year (25), gemstone (Spinel), metal (Platinum), or tradition (Navaratna).",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        items(visible, key = { "${it.category.name}_${it.title}_${it.subtitle}" }) { hit ->
            OutlinedCard(
                onClick = { onJumpToHit(hit) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AssistChip(
                            onClick = { onJumpToHit(hit) },
                            label = { Text(hit.category.label, style = MaterialTheme.typography.labelSmall) },
                        )
                        hit.favoriteKey?.let { key ->
                            IconButton(onClick = { onToggleFavorite(key) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    if (key in favorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Save favorite",
                                    tint = if (key in favorites) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Text(hit.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(hit.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ResponsiveActionRow {
                        TextButton(onClick = { onJumpToHit(hit) }, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Open in Tab") }
                        hit.primaryGemId?.takeIf { it.isNotBlank() }?.let { gemId ->
                            TextButton(onClick = { onOpenEncyclopedia(gemId) }, modifier = Modifier.heightIn(min = 48.dp)) { NoWrapLabel("Gemstone Encyclopedia") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BirthstoneFinderTab(
    dataset: BirthstonesTraditionsDataset,
    selectedMonth: Int,
    onSelectMonth: (Int) -> Unit,
    selectedDayText: String,
    onDayTextChange: (String) -> Unit,
    selectedWeekday: String,
    onSelectWeekday: (String) -> Unit,
    favorites: Set<String>,
    favoritesOnly: Boolean,
    onToggleFavorite: (String) -> Unit,
    onOpenEncyclopedia: (String) -> Unit,
    onOpenPearlLab: (String) -> Unit,
    onOpenFancyDiamondLab: (String) -> Unit,
    onOpenDictionary: (String) -> Unit,
) {
    val activeMonth = remember(dataset, selectedMonth) {
        BirthstonesTraditionsEngine.findBirthstoneByMonth(dataset, selectedMonth)
            ?: dataset.monthBirthstones.firstOrNull()
    }
    val maxDayForMonth = BirthstonesTraditionsEngine.maxDaysInMonth(selectedMonth)
    val parsedDay = selectedDayText.toIntOrNull()
    val dayValidationError = remember(selectedMonth, selectedDayText) {
        if (selectedDayText.isBlank()) null else BirthstonesTraditionsEngine.validateMonthDay(selectedMonth, parsedDay)
    }
    val dayInt = (parsedDay ?: 15).coerceIn(1, maxDayForMonth)
    val matchedZodiac = remember(dataset, selectedMonth, parsedDay, dayValidationError) {
        if (dayValidationError != null) null
        else BirthstonesTraditionsEngine.findZodiacByDate(dataset, selectedMonth, parsedDay ?: 15)
    }
    val matchedSeason = remember(dataset, selectedMonth) {
        BirthstonesTraditionsEngine.findSeasonByMonth(dataset, selectedMonth)
    }
    val matchedDay = remember(dataset, selectedWeekday) {
        BirthstonesTraditionsEngine.findDayOfWeek(dataset, selectedWeekday)
    }

    val monthsList = remember(dataset, favorites, favoritesOnly) {
        if (!favoritesOnly) dataset.monthBirthstones
        else dataset.monthBirthstones.filter { it.favoriteKey in favorites }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScientificDistinctionBanner(dataset.disclaimer) }

        // Interactive Month & Exact Birthday Picker
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Interactive Birthstone Finder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Select a birth month (and optional birth day or weekday) to compare modern trade birthstones, historical lists, and international variations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        dataset.monthBirthstones.forEach { m ->
                            FilterChip(
                                selected = m.monthNumber == selectedMonth,
                                onClick = { onSelectMonth(m.monthNumber) },
                                label = { Text(m.month.take(3)) },
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = selectedDayText,
                            onValueChange = onDayTextChange,
                            label = { Text("Birth Day (1–$maxDayForMonth)") },
                            isError = dayValidationError != null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(156.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text("Day of Week (Optional Folklore)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                dataset.daysOfWeek.forEach { d ->
                                    FilterChip(
                                        selected = d.day == selectedWeekday,
                                        onClick = { onSelectWeekday(d.day) },
                                        label = { Text(d.day.take(3)) },
                                    )
                                }
                            }
                        }
                    }
                    dayValidationError?.let { err ->
                        Text(
                            err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        // Featured Selected Month Card
        if (activeMonth != null && (!favoritesOnly || activeMonth.favoriteKey in favorites)) {
            item(key = "selected_month_${activeMonth.monthNumber}") {
                MonthBirthstoneDetailCard(
                    entry = activeMonth,
                    matchedZodiac = matchedZodiac,
                    matchedSeason = matchedSeason,
                    matchedDay = matchedDay,
                    dayNumber = dayInt,
                    isFavorite = activeMonth.favoriteKey in favorites,
                    onToggleFavorite = { onToggleFavorite(activeMonth.favoriteKey) },
                    onOpenEncyclopedia = onOpenEncyclopedia,
                    onOpenPearlLab = onOpenPearlLab,
                    onOpenFancyDiamondLab = onOpenFancyDiamondLab,
                    onOpenDictionary = onOpenDictionary,
                )
            }
        }

        item {
            Text(
                if (favoritesOnly) "Saved Favorite Months (${monthsList.size})" else "All 12 Calendar Months Quick Reference",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }

        items(monthsList, key = { "month_row_${it.monthNumber}" }) { m ->
            val accent = parseAccentColor(m.hexAccent, MaterialTheme.colorScheme.primary)
            OutlinedCard(
                onClick = { onSelectMonth(m.monthNumber) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .width(6.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${m.month} · ${m.modern.joinToString(", ") { it.name }}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Traditional: ${m.traditional.joinToString(", ")} · Season: ${m.season}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onToggleFavorite(m.favoriteKey) }) {
                        Icon(
                            if (m.favoriteKey in favorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorite ${m.month}",
                            tint = if (m.favoriteKey in favorites) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthBirthstoneDetailCard(
    entry: MonthBirthstoneEntry,
    matchedZodiac: ZodiacGemEntry?,
    matchedSeason: SeasonalGemEntry?,
    matchedDay: DayOfWeekGemEntry?,
    dayNumber: Int,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenEncyclopedia: (String) -> Unit,
    onOpenPearlLab: (String) -> Unit,
    onOpenFancyDiamondLab: (String) -> Unit,
    onOpenDictionary: (String) -> Unit,
) {
    val accent = parseAccentColor(entry.hexAccent, MaterialTheme.colorScheme.primary)
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(accent),
                    )
                    Column {
                        Text(
                            "${entry.month} Birthstones",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "${entry.colorTheme} · ${entry.season}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Save favorite month",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Modern Industry Birthstones
            Text("Modern Official Birthstones (JA / AGTA / GIA)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            entry.modern.forEach { gem ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AdaptiveLabelValueRow(
                            label = gem.name,
                            value = "Mohs ${gem.mohs} · ${gem.durability}",
                            labelStyle = MaterialTheme.typography.titleSmall,
                            labelFontWeight = FontWeight.SemiBold,
                            valueStyle = MaterialTheme.typography.labelSmall,
                            valueColor = MaterialTheme.colorScheme.primary,
                        )
                        Text("Color Range: ${gem.color}", style = MaterialTheme.typography.bodySmall)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { onOpenEncyclopedia(gem.gemEncyclopediaId) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                Text("Encyclopedia", style = MaterialTheme.typography.labelMedium)
                            }
                            if (gem.gemEncyclopediaId == "gem_pearl_ref") {
                                OutlinedButton(
                                    onClick = { onOpenPearlLab("") },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                ) { Text("Pearl Lab", style = MaterialTheme.typography.labelMedium) }
                            }
                            if (gem.gemEncyclopediaId == "gem_diamond") {
                                OutlinedButton(
                                    onClick = { onOpenFancyDiamondLab("") },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                ) { Text("Fancy Diamond Lab", style = MaterialTheme.typography.labelMedium) }
                            }
                            OutlinedButton(
                                onClick = { onOpenDictionary(gem.name) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            ) { Text("Glossary", style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }

            // Traditional & Historical
            Text("Traditional & Historical Birthstones", style = MaterialTheme.typography.labelLarge)
            Text("Historical Lists: ${entry.traditional.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(entry.historicalNotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            // Regional & International Variations
            HorizontalDivider()
            Text("International & Regional Variations", style = MaterialTheme.typography.labelLarge)
            entry.regionalVariations.forEach { (region, gems) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("$region:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(152.dp))
                    Text(gems, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                }
            }

            // Date-Resolved Zodiac, Season & Weekday Context (Explicitly Cultural)
            HorizontalDivider()
            Text("Date Profile (${entry.month} $dayNumber) — Cultural / Historical Context", style = MaterialTheme.typography.labelLarge)
            if (matchedZodiac != null) {
                Text(
                    "Zodiac Sign: ${matchedZodiac.sign} (${matchedZodiac.dates}) · Traditional: ${matchedZodiac.traditionalGems.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (matchedSeason != null) {
                Text(
                    "Season: ${matchedSeason.season} (${matchedSeason.months}) · Seasonal Palette: ${matchedSeason.traditionalGems.take(4).joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (matchedDay != null) {
                Text(
                    "Weekday (${matchedDay.day}): ${matchedDay.gemstones.joinToString(", ")} (historical weekday folklore only)",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            // Cultural Symbolism vs. Practical Gemological Care
            HorizontalDivider()
            Text("Historical Symbolism (Cultural Lore)", style = MaterialTheme.typography.labelLarge)
            Text(entry.symbolism, style = MaterialTheme.typography.bodySmall)

            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Gemological Care & Bench Guidance", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Text(entry.careGuidance, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun AnniversaryFinderTab(
    dataset: BirthstonesTraditionsDataset,
    yearText: String,
    onYearTextChange: (String) -> Unit,
    favorites: Set<String>,
    favoritesOnly: Boolean,
    onToggleFavorite: (String) -> Unit,
    onOpenEncyclopedia: (String) -> Unit,
    onOpenMetalsLab: (String) -> Unit,
    onOpenPearlLab: (String) -> Unit,
) {
    val requestedYear = yearText.toIntOrNull()?.coerceIn(1, 100) ?: 25
    val lookup = remember(dataset, requestedYear) {
        BirthstonesTraditionsEngine.findAnniversaryByYear(dataset, requestedYear)
    }
    val quickMilestones = listOf(1, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55, 60, 70, 75)
    val allRows = remember(dataset, favorites, favoritesOnly) {
        if (!favoritesOnly) dataset.weddingAnniversaries
        else dataset.weddingAnniversaries.filter { it.favoriteKey in favorites }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Interactive Wedding Anniversary Finder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Enter any anniversary year (1–75+) or pick a major jubilee to inspect official JA/AGTA anniversary gemstones, precious metals, and traditional vs. modern gifts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = onYearTextChange,
                        label = { Text("Anniversary Year (e.g. 10, 20, 25, 50)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickMilestones.forEach { y ->
                            FilterChip(
                                selected = requestedYear == y,
                                onClick = { onYearTextChange(y.toString()) },
                                label = { Text("Yr $y") },
                            )
                        }
                    }
                }
            }
        }

        // Featured Lookup Result
        item(key = "anniv_lookup_$requestedYear") {
            val target = lookup.exact ?: lookup.nearestNext ?: lookup.nearestPrevious
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(lookup.summaryNote, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    if (target != null) {
                        AnniversaryCardBody(
                            entry = target,
                            isFavorite = target.favoriteKey in favorites,
                            onToggleFavorite = { onToggleFavorite(target.favoriteKey) },
                            onOpenEncyclopedia = onOpenEncyclopedia,
                            onOpenMetalsLab = onOpenMetalsLab,
                            onOpenPearlLab = onOpenPearlLab,
                        )
                    }
                }
            }
        }

        item {
            Text(
                if (favoritesOnly) "Saved Favorite Anniversaries (${allRows.size})" else "Complete Milestone Table (${allRows.size} Milestones, Years 1–75)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }

        items(allRows, key = { "anniv_row_${it.year}" }) { entry ->
            OutlinedCard(
                onClick = { onYearTextChange(entry.year.toString()) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnniversaryCardBody(
                        entry = entry,
                        isFavorite = entry.favoriteKey in favorites,
                        onToggleFavorite = { onToggleFavorite(entry.favoriteKey) },
                        onOpenEncyclopedia = onOpenEncyclopedia,
                        onOpenMetalsLab = onOpenMetalsLab,
                        onOpenPearlLab = onOpenPearlLab,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnniversaryCardBody(
    entry: WeddingAnniversaryEntry,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenEncyclopedia: (String) -> Unit,
    onOpenMetalsLab: (String) -> Unit,
    onOpenPearlLab: (String) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(entry.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Theme: ${entry.colorTheme}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = "Favorite ${entry.label}",
                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    Text("Gemstone: ${entry.gemstone}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    Text("Precious Metal: ${entry.preciousMetal}", style = MaterialTheme.typography.bodyMedium)
    Text("Traditional Gift: ${entry.traditionalGift}  ·  Modern Gift: ${entry.modernGift}", style = MaterialTheme.typography.bodySmall)
    Text(entry.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(
            onClick = { onOpenEncyclopedia(entry.gemEncyclopediaId) },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        ) { Text("Gemstone Guide", style = MaterialTheme.typography.labelMedium) }
        OutlinedButton(
            onClick = { onOpenMetalsLab(entry.metalCalcQuery) },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        ) { Text("Precious Metals Lab", style = MaterialTheme.typography.labelMedium) }
        if (entry.gemEncyclopediaId == "gem_pearl_ref") {
            OutlinedButton(
                onClick = { onOpenPearlLab("") },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) { Text("Pearl Lab", style = MaterialTheme.typography.labelMedium) }
        }
    }
}

@Composable
private fun GiftFinderTab(
    dataset: BirthstonesTraditionsDataset,
    selectedOccasionId: String,
    onSelectOccasion: (String) -> Unit,
    monthFilter: Int,
    onMonthFilter: (Int) -> Unit,
    annivYearText: String,
    onAnnivYearText: (String) -> Unit,
    durability: GiftDurabilityFilter,
    onDurability: (GiftDurabilityFilter) -> Unit,
    colorQuery: String,
    onColorQuery: (String) -> Unit,
    metalQuery: String,
    onMetalQuery: (String) -> Unit,
    onOpenEncyclopedia: (String) -> Unit,
    onOpenMetalsLab: (String) -> Unit,
    onOpenDesignAtlas: (String) -> Unit,
    onOpenCalibrated: (String) -> Unit,
) {
    val activeOccasion = remember(dataset, selectedOccasionId) {
        dataset.giftOccasions.firstOrNull { it.id == selectedOccasionId } ?: dataset.giftOccasions.firstOrNull()
    }
    val annivYearInt = annivYearText.toIntOrNull()?.takeIf { it in 1..100 }
    val recommendations = remember(
        dataset, selectedOccasionId, monthFilter, annivYearInt, durability, colorQuery, metalQuery,
    ) {
        BirthstonesTraditionsEngine.recommendGifts(
            dataset = dataset,
            occasionId = selectedOccasionId,
            birthMonth = monthFilter.takeIf { it in 1..12 },
            anniversaryYear = annivYearInt,
            durabilityFilter = durability,
            colorQuery = colorQuery,
            metalQuery = metalQuery,
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Interactive Jewelry Gift Finder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Combine occasion, birth month, anniversary year, durability needs, color, and preferred metal to filter practical, gemologically sound jewelry gift options.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Text("1. Occasion", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        dataset.giftOccasions.forEach { occ ->
                            FilterChip(
                                selected = occ.id == selectedOccasionId,
                                onClick = { onSelectOccasion(occ.id) },
                                label = { Text(occ.occasion) },
                            )
                        }
                    }

                    activeOccasion?.let {
                        Text(it.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }

                    Text("2. Optional Birth Month", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = monthFilter == 0,
                            onClick = { onMonthFilter(0) },
                            label = { Text("Any Month") },
                        )
                        dataset.monthBirthstones.forEach { m ->
                            FilterChip(
                                selected = monthFilter == m.monthNumber,
                                onClick = { onMonthFilter(m.monthNumber) },
                                label = { Text(m.month.take(3)) },
                            )
                        }
                    }

                    Text("3. Wear Durability", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GiftDurabilityFilter.entries.forEach { d ->
                            FilterChip(
                                selected = durability == d,
                                onClick = { onDurability(d) },
                                label = { Text(d.label) },
                            )
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = annivYearText,
                            onValueChange = onAnnivYearText,
                            label = { Text("Anniv. Year") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.9f),
                        )
                        OutlinedTextField(
                            value = colorQuery,
                            onValueChange = onColorQuery,
                            label = { Text("Color (e.g. Blue)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.1f),
                        )
                        OutlinedTextField(
                            value = metalQuery,
                            onValueChange = onMetalQuery,
                            label = { Text("Metal (e.g. Gold)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.1f),
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Recommended Gift Options (${recommendations.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }

        if (recommendations.isEmpty()) {
            item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Text(
                        "No gemstones match all active filters simultaneously. Clear the color/metal filter or switch Durability to 'Any Durability' to broaden results.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        items(recommendations, key = { "gift_${it.gemEncyclopediaId}" }) { rec ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AdaptiveHeaderActionRow(
                        title = rec.gemstoneName,
                        titleStyle = MaterialTheme.typography.titleMedium,
                        titleFontWeight = FontWeight.SemiBold,
                    ) {
                        AssistChip(onClick = {}, label = { NoWrapLabel("Mohs ${rec.mohs} · ${rec.durability}", style = MaterialTheme.typography.labelSmall) })
                    }
                    Text(rec.matchReason, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Colors: ${rec.color}", style = MaterialTheme.typography.bodySmall)
                    Text("Metals: ${rec.recommendedMetals.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                    Text("Styles: ${rec.suggestedStyles.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                    Text(rec.careAlert, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { onOpenEncyclopedia(rec.gemEncyclopediaId) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) { Text("Encyclopedia", style = MaterialTheme.typography.labelMedium) }
                        OutlinedButton(
                            onClick = { onOpenDesignAtlas("") },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) { Text("Design & Settings", style = MaterialTheme.typography.labelMedium) }
                        OutlinedButton(
                            onClick = { onOpenMetalsLab("calc:pm_value") },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) { Text("Metals Lab", style = MaterialTheme.typography.labelMedium) }
                        OutlinedButton(
                            onClick = { onOpenCalibrated("") },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) { Text("Size Guide", style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TraditionsTab(
    dataset: BirthstonesTraditionsDataset,
    section: TraditionSubSection,
    onSection: (TraditionSubSection) -> Unit,
    favorites: Set<String>,
    favoritesOnly: Boolean,
    onToggleFavorite: (String) -> Unit,
    onOpenEncyclopedia: (String) -> Unit,
    onOpenPearlLab: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { ScientificDistinctionBanner(dataset.disclaimer) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TraditionSubSection.entries.forEach { s ->
                    FilterChip(
                        selected = section == s,
                        onClick = { onSection(s) },
                        label = { Text(s.label) },
                    )
                }
            }
        }

        when (section) {
            TraditionSubSection.Zodiac -> {
                val list = if (!favoritesOnly) dataset.zodiacGems else dataset.zodiacGems.filter { it.favoriteKey in favorites }
                items(list, key = { it.favoriteKey }) { z ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${z.sign} · ${z.dates}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("Element: ${z.element} · Cultural / Astrological Tradition", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                IconButton(onClick = { onToggleFavorite(z.favoriteKey) }) {
                                    Icon(
                                        if (z.favoriteKey in favorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Favorite ${z.sign}",
                                        tint = if (z.favoriteKey in favorites) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text("Traditional: ${z.traditionalGems.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                            Text("Modern Trade Overlap: ${z.modernGems.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                            Text(z.historicalNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = { onOpenEncyclopedia(z.primaryGemId) }) { Text("Open Primary Gem in Encyclopedia") }
                        }
                    }
                }
            }

            TraditionSubSection.Seasonal -> {
                val list = if (!favoritesOnly) dataset.seasonalGems else dataset.seasonalGems.filter { it.favoriteKey in favorites }
                items(list, key = { it.favoriteKey }) { s ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${s.season} (${s.months})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onToggleFavorite(s.favoriteKey) }) {
                                    Icon(
                                        if (s.favoriteKey in favorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Favorite ${s.season}",
                                        tint = if (s.favoriteKey in favorites) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text("Seasonal Gems: ${s.traditionalGems.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                            Text(s.historicalSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = { onOpenEncyclopedia(s.primaryGemId) }) { Text("Inspect Primary Gem") }
                        }
                    }
                }
            }

            TraditionSubSection.Planetary -> {
                val list = if (!favoritesOnly) dataset.planetaryTraditions else dataset.planetaryTraditions.filter { it.favoriteKey in favorites }
                items(list, key = { it.favoriteKey }) { p ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${p.body} — ${p.gemstone}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${p.tradition} · Historical Tradition Only", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                IconButton(onClick = { onToggleFavorite(p.favoriteKey) }) {
                                    Icon(
                                        if (p.favoriteKey in favorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Favorite ${p.body}",
                                        tint = if (p.favoriteKey in favorites) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(p.historicalContext, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            ResponsiveActionRow {
                                TextButton(onClick = { onOpenEncyclopedia(p.gemEncyclopediaId) }) { NoWrapLabel("Gemstone Encyclopedia") }
                                if (p.gemEncyclopediaId == "gem_pearl_ref") {
                                    TextButton(onClick = { onOpenPearlLab("") }) { NoWrapLabel("Pearl Lab") }
                                }
                            }
                        }
                    }
                }
            }

            TraditionSubSection.DaysOfWeek -> {
                val list = if (!favoritesOnly) dataset.daysOfWeek else dataset.daysOfWeek.filter { it.favoriteKey in favorites }
                items(list, key = { it.favoriteKey }) { d ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${d.day} (Classical Root: ${d.planetaryRoot})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onToggleFavorite(d.favoriteKey) }) {
                                    Icon(
                                        if (d.favoriteKey in favorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Favorite ${d.day}",
                                        tint = if (d.favoriteKey in favorites) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text("Associated Gems: ${d.gemstones.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                            Text(d.historicalNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = { onOpenEncyclopedia(d.primaryGemId) }) { Text("Open Primary Gem") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SymbolismFolkloreTab(
    dataset: BirthstonesTraditionsDataset,
    section: FolkloreSubSection,
    onSection: (FolkloreSubSection) -> Unit,
    favorites: Set<String>,
    favoritesOnly: Boolean,
    onToggleFavorite: (String) -> Unit,
    onOpenEncyclopedia: (String) -> Unit,
    onOpenHistory: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { ScientificDistinctionBanner(dataset.disclaimer) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FolkloreSubSection.entries.forEach { s ->
                    FilterChip(
                        selected = section == s,
                        onClick = { onSection(s) },
                        label = { Text(s.label) },
                    )
                }
            }
        }

        when (section) {
            FolkloreSubSection.Symbolism -> {
                val list = if (!favoritesOnly) dataset.historicalSymbolism else dataset.historicalSymbolism.filter { it.favoriteKey in favorites }
                items(list, key = { it.favoriteKey }) { s ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(s.gemstone, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onToggleFavorite(s.favoriteKey) }) {
                                    Icon(
                                        if (s.favoriteKey in favorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Favorite ${s.gemstone}",
                                        tint = if (s.favoriteKey in favorites) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text("Etymology: ${s.etymology}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text("Historical Themes (Cultural Lore): ${s.historicalThemes}", style = MaterialTheme.typography.bodySmall)
                            Text("Historical Context: ${s.culturalOrigins}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Mineralogical & Physical Science", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Text(s.scientificDistinction, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            TextButton(onClick = { onOpenEncyclopedia(s.gemEncyclopediaId) }) { Text("Open in Gemstone Encyclopedia") }
                        }
                    }
                }
            }

            FolkloreSubSection.Cultural -> {
                val list = if (!favoritesOnly) dataset.culturalTraditions else dataset.culturalTraditions.filter { it.favoriteKey in favorites }
                items(list, key = { it.favoriteKey }) { c ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(c.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(c.regionPeriod, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                IconButton(onClick = { onToggleFavorite(c.favoriteKey) }) {
                                    Icon(
                                        if (c.favoriteKey in favorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Favorite ${c.title}",
                                        tint = if (c.favoriteKey in favorites) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(c.summary, style = MaterialTheme.typography.bodySmall)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                c.linkedGems.forEach { gemId ->
                                    AssistChip(
                                        onClick = { onOpenEncyclopedia(gemId) },
                                        label = { Text(gemId.removePrefix("gem_").replace('_', ' ').replaceFirstChar(Char::uppercase)) },
                                    )
                                }
                                TextButton(onClick = { onOpenHistory("") }) { Text("Jewelry History Atlas") }
                            }
                        }
                    }
                }
            }
        }
    }
}
