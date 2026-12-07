package com.roshanravan.mineralatlas

import android.os.Build
import android.os.Bundle
import android.app.ActivityManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import android.net.Uri
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33) {
            setTaskDescription(ActivityManager.TaskDescription.Builder()
                .setLabel(getString(R.string.app_name)).setIcon(R.mipmap.ic_launcher).build())
        }
        val repository = ScienceRepository(applicationContext)
        val personal = PreferencesRepository(applicationContext)
        val identificationHistory = IdentificationHistory(applicationContext)
        setContent {
            val preferences by personal.state.collectAsState()
            val dark = when (preferences.theme) {
                AtlasTheme.System -> isSystemInDarkTheme()
                AtlasTheme.Dark, AtlasTheme.Amoled -> true
                AtlasTheme.Light -> false
            }
            val colors = atlasColors(dark, preferences)
            SideEffect {
                val transparent = android.graphics.Color.TRANSPARENT
                val style = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            MaterialTheme(colorScheme = colors) {
                var showStartup by rememberSaveable { mutableStateOf(true) }
                var showWelcomeReplay by rememberSaveable { mutableStateOf(false) }
                Box(Modifier.fillMaxSize()) {
                    Atlas(
                        repository = repository,
                        personal = personal,
                        preferences = preferences,
                        identificationHistory = identificationHistory,
                        onReplayWelcome = { showWelcomeReplay = true },
                    )
                    if (!showStartup && (!preferences.welcomeCompleted || showWelcomeReplay)) {
                        FirstLaunchWelcomeScreen {
                            showWelcomeReplay = false
                            if (!preferences.welcomeCompleted) {
                                personal.update { it.copy(welcomeCompleted = true) }
                            }
                        }
                    }
                    BrandedStartupOverlay(
                        visible = showStartup,
                        isDark = dark,
                        isAmoled = preferences.theme == AtlasTheme.Amoled,
                        onDismiss = { showStartup = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun atlasColors(dark: Boolean, preferences: AtlasPreferences): ColorScheme {
    val context = LocalContext.current
    val dynamic = preferences.dynamicColors && Build.VERSION.SDK_INT >= 31
    val colors = when {
        dynamic && dark -> dynamicDarkColorScheme(context)
        dynamic -> dynamicLightColorScheme(context)
        dark -> darkColorScheme(primary = Color(0xFF98E5CB), onPrimary = Color(0xFF08251D),
            primaryContainer = Color(0xFF164639), onPrimaryContainer = Color(0xFFBEF4DF),
            secondary = Color(0xFF9BD6CE), onSecondary = Color(0xFF153630),
            secondaryContainer = Color(0xFF234C46), onSecondaryContainer = Color(0xFFBCF0E7),
            tertiary = Color(0xFF8DCECB), onTertiary = Color(0xFF103633),
            tertiaryContainer = Color(0xFF214C49), onTertiaryContainer = Color(0xFFB5EEEA),
            outline = Color(0xFF869E95), outlineVariant = Color(0xFF415750),
            surfaceVariant = Color(0xFF31443E), onSurfaceVariant = Color(0xFFC1D0CA),
            background = Color(0xFF101519), surface = Color(0xFF101519),
            surfaceContainer = Color(0xFF1A2227), onSurface = Color(0xFFE1EAE7))
        else -> lightColorScheme(primary = Color(0xFF136B56), onPrimary = Color.White,
            primaryContainer = Color(0xFFBCEEDC), onPrimaryContainer = Color(0xFF083A30),
            secondary = Color(0xFF31655D), onSecondary = Color.White,
            secondaryContainer = Color(0xFFC6EBE4), onSecondaryContainer = Color(0xFF153C35),
            tertiary = Color(0xFF216763), onTertiary = Color.White,
            tertiaryContainer = Color(0xFFBCEDEA), onTertiaryContainer = Color(0xFF123C39),
            outline = Color(0xFF697E75), outlineVariant = Color(0xFFBACBC3),
            surfaceVariant = Color(0xFFDCE9E2), onSurfaceVariant = Color(0xFF3E544B),
            background = Color(0xFFF6FAF7), surface = Color(0xFFF6FAF7),
            surfaceContainer = Color(0xFFE9F2EE), onSurface = Color(0xFF202826))
    }
    return if (preferences.theme == AtlasTheme.Amoled) colors.copy(
        background = Color.Black, surface = Color.Black, surfaceContainer = Color(0xFF121718),
        surfaceContainerLow = Color(0xFF090C0D), surfaceContainerHigh = Color(0xFF1A2022)
    ) else colors
}

private enum class Destination(val icon: ImageVector? = null) {
    Discover(Icons.Filled.Home), Explore(Icons.Filled.Search), Identify,
    Gemology, Tools(Icons.Filled.Build)
}

private const val PROFILE = "mineral/{id}"
private const val VARIETY = "mineral/{id}/variety/{variety}"
private const val VIEWER = "mineral/{id}/photos/{page}"
private const val SETTINGS = "settings"
private const val ABOUT = "about"
private const val ABOUT_DETAIL = "about/{section}"
private const val FOUNDATION_SEARCH = "scientific-search"
private const val FOUNDATION_REFERENCE = "scientific-reference/{id}"
private const val GEMOLOGY = "gemology"
private const val COLLECTION = "Collection"
private const val PROPERTY_ATLAS = "gem-property-atlas"
private const val TOOL = "tool/{name}?value={value}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Atlas(repository: ScienceRepository, personal: PreferencesRepository, preferences: AtlasPreferences,
                  identificationHistory: IdentificationHistory, onReplayWelcome: () -> Unit) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: Destination.Discover.name
    var profileTitle by remember(entry) { mutableStateOf<String?>(null) }
    var comparison by rememberSaveable { mutableStateOf(longArrayOf()) }
    var transferredReading by rememberSaveable { mutableStateOf<Bundle?>(null) }
    fun transfer(property: Diagnostic, range: Interval) {
        transferredReading = Bundle().apply {
            putString(property.name, range.low.toString())
            if (range.high != range.low) putString("${property.name}.high", range.high.toString())
        }
    }
    fun routeOf(destination: Destination) = if (destination == Destination.Gemology) GEMOLOGY else destination.name
    val root = Destination.entries.firstOrNull { routeOf(it) == route }
    fun goTo(destination: Destination) {
        nav.navigate(routeOf(destination)) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    fun open(id: Long) {
        personal.update { it.withViewed(id) }
        nav.navigate("mineral/$id") { launchSingleTop = true }
    }
    val appContext = LocalContext.current.applicationContext
    fun openTool(tool: Toolkit, value: String = "") {
        UniversalSearchStore.recordToolkitLaunch(appContext, tool)
        nav.navigate("tool/${tool.name}?value=${Uri.encode(value)}") { launchSingleTop = true }
    }
    fun openReference(id: String) { nav.navigate("scientific-reference/${Uri.encode(id)}") { launchSingleTop = true } }
    var atlasSelection by rememberSaveable { mutableStateOf("") }
    var atlasReading by rememberSaveable { mutableStateOf<Bundle?>(null) }
    fun openAtlas() { nav.navigate(PROPERTY_ATLAS) { launchSingleTop = true } }
    fun filterAtlas(ranges: Map<AtlasNumber, Interval>) {
        atlasReading = Bundle().apply {
            ranges.forEach { (property, range) ->
                putString("${property.name}.low", range.low.toString())
                putString("${property.name}.high", range.high.toString())
            }
        }
        openAtlas()
    }
    fun openSearch() { nav.navigate(FOUNDATION_SEARCH) { launchSingleTop = true } }
    fun addComparison(id: Long) {
        if (id !in comparison && comparison.size < 4) comparison += id
    }
    fun compare(id: Long) {
        addComparison(id)
        openTool(Toolkit.Compare)
    }
    Scaffold(
        topBar = {
            if (route != VIEWER) TopAppBar(
                title = {
                    Text(when (route) {
                        PROFILE -> profileTitle ?: "Mineral profile"
                        VARIETY -> "Variety"
                        SETTINGS -> "Settings"
                        ABOUT -> "About"
                        ABOUT_DETAIL -> AboutSection.entries.firstOrNull {
                            it.name == entry?.arguments?.getString("section")
                        }?.title ?: "About"
                        FOUNDATION_SEARCH -> "Universal Tool Finder"
                        FOUNDATION_REFERENCE -> "Scientific reference"
                        GEMOLOGY -> "Gemology"
                        COLLECTION -> "Collection"
                        PROPERTY_ATLAS -> "Gem Property Atlas"
                        TOOL -> Toolkit.entries.firstOrNull { it.name == entry?.arguments?.getString("name") }?.label ?: "Scientific tools"
                        else -> "MineralAtlas"
                    }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    if (root == null) IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (root != null && root != Destination.Discover) IconButton(onClick = ::openSearch) {
                        Icon(Icons.Filled.Search, contentDescription = "Search the atlas")
                    }
                    if (root != null) IconButton(onClick = { nav.navigate(SETTINGS) { launchSingleTop = true } }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        bottomBar = {
            if (root != null) NavigationBar {
                Destination.entries.forEach { destination ->
                    NavigationBarItem(selected = root == destination, onClick = { goTo(destination) },
                        icon = {
                            val icon = destination.icon
                            if (destination == Destination.Gemology) ScienceIcon(ScienceGlyph.Diamond, Modifier.size(24.dp))
                            else if (icon != null) Icon(icon, contentDescription = null)
                            else Icon(painterResource(R.drawable.ic_identify), contentDescription = null)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        label = { Text(destination.name) })
                }
            }
        }
    ) { padding ->
        CompositionLocalProvider(LocalDictionaryStore provides repository.dictionary,
            LocalCutNavigation provides { id -> openTool(Toolkit.CutLibrary, id) }, LocalDictionaryNavigation provides { entry ->
            nav.navigate("tool/${Toolkit.Glossary.name}?value=${Uri.encode(entry.title + "\n" + entry.id)}")
        }) {
        NavHost(nav, startDestination = Destination.Discover.name,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {
            composable(Destination.Discover.name) {
                Discover(
                    repository = repository,
                    preferences = preferences,
                    onOpen = ::open,
                    onAtlasSearch = ::openSearch,
                    onCollection = { nav.navigate(COLLECTION) { launchSingleTop = true } },
                    onOpenHistory = { openTool(Toolkit.JewelryHistory) },
                    onOpenKnowledgeMaps = { openTool(Toolkit.KnowledgeMaps) },
                )
            }
            composable(Destination.Explore.name) { Explore(repository, personal, preferences, ::open) }
            composable(Destination.Identify.name) {
                IdentificationScreen(repository, identificationHistory, preferences,
                    onMode = { mode -> personal.update { it.copy(identifyMode = mode) } },
                    onLayout = { layout -> personal.update { it.copy(layout = layout) } },
                    onFavorite = { id -> personal.update { it.withFavorite(id) } },
                    onOpen = ::open, onCompare = ::compare, onAtlas = { id -> atlasSelection = id; openAtlas() },
                    onAtlasMeasurements = ::filterAtlas, transferredReading = transferredReading,
                    onTransferHandled = { transferredReading = null })
            }
            composable(Destination.Tools.name) {
                ToolkitMenu(
                    pins = preferences.toolPins,
                    onPins = { pins -> personal.update { it.copy(toolPins = pins) } },
                    onTool = { openTool(it) },
                    onSearch = ::openSearch,
                )
            }
            composable(COLLECTION) { Collection(repository, preferences, ::open, ::compare) }
            composable(GEMOLOGY) {
                GemologyHome(
                    pins = preferences.gemologyPins,
                    onPins = { pins -> personal.update { it.copy(gemologyPins = pins) } },
                    openAtlas = ::openAtlas,
                    openIdentify = {
                        personal.update { it.copy(identifyMode = IdentifyMode.Gemology) }
                        goTo(Destination.Identify)
                    },
                    openTool = { openTool(it) },
                    onSearch = ::openSearch,
                )
            }
            composable(FOUNDATION_SEARCH) {
                val combinedPins = remember(preferences.gemologyPins, preferences.toolPins) {
                    (preferences.gemologyPins + preferences.toolPins).distinct()
                }
                UniversalSearchScreen(
                    repository = repository,
                    pinnedTools = combinedPins,
                    onMineral = ::open,
                    onReference = ::openReference,
                    onAtlas = ::openAtlas,
                    onTool = { tool, query -> openTool(tool, query) },
                    onIdentify = { mode, prefillColor ->
                        personal.update { it.copy(identifyMode = mode) }
                        if (!prefillColor.isNullOrBlank()) {
                            transferredReading = Bundle().apply {
                                putString(Diagnostic.Color.name, prefillColor)
                            }
                        }
                        goTo(Destination.Identify)
                    },
                    onAboutSection = { section ->
                        nav.navigate("about/${section.name}") { launchSingleTop = true }
                    },
                )
            }
            composable(FOUNDATION_REFERENCE) { screen ->
                FoundationReference(repository, screen.arguments?.getString("id").orEmpty(), ::openReference, ::open)
            }
            composable(PROPERTY_ATLAS) {
                GemPropertyAtlas(repository, ::open, atlasSelection, atlasReading,
                    onTransferHandled = { atlasSelection = ""; atlasReading = null }) { property, range ->
                    transfer(property.diagnostic, range)
                    goTo(Destination.Identify)
                }
            }
            composable(TOOL, arguments = listOf(navArgument("value") { defaultValue = "" })) { screen ->
                val value = screen.arguments?.getString("value").orEmpty()
                when (Toolkit.entries.firstOrNull { it.name == screen.arguments?.getString("name") }) {
                    Toolkit.Gravity -> GravityTool(repository, ::open,
                        onIdentify = { reading, tolerance ->
                            transfer(Diagnostic.SpecificGravity, Interval(reading, reading))
                            transferredReading?.putString("SpecificGravity.tolerance", tolerance.toString())
                            goTo(Destination.Identify)
                        }, onAtlas = { reading, tolerance ->
                            filterAtlas(mapOf(AtlasNumber.SG to Interval(
                                (reading - tolerance).coerceAtLeast(0.1), (reading + tolerance).coerceAtMost(30.0))))
                        })
                    Toolkit.Birefringence -> BirefringenceTool(onTransfer = {
                        transfer(Diagnostic.Birefringence, Interval(it, it))
                        goTo(Destination.Identify)
                    }, onLookup = { openTool(Toolkit.Index, it.toString()) },
                        onAtlas = { filterAtlas(mapOf(AtlasNumber.Birefringence to Interval(it, it))) })
                    Toolkit.Carats, Toolkit.Cabochon, Toolkit.Calibrated, Toolkit.ReverseWeight -> WeightWorkflow(
                        repository, ::open, initial = when (screen.arguments?.getString("name")) {
                            Toolkit.Calibrated.name -> WeightMode.Calibrated
                            Toolkit.ReverseWeight.name -> WeightMode.Reverse
                            else -> WeightMode.Forward
                        },
                        cabochonOnly = screen.arguments?.getString("name") == Toolkit.Cabochon.name,
                        onCutReference = { openTool(Toolkit.CutLibrary, it.name) },
                        onOpenParcel = { ct -> openTool(Toolkit.Parcel, formatCarats(ct)) },
                        initialQuery = value)
                    Toolkit.Parcel -> ParcelTool(value)
                    Toolkit.CriticalAngle -> CriticalAngleTool({ index ->
                        transfer(Diagnostic.RefractiveIndex, Interval(index, index))
                        goTo(Destination.Identify)
                    }, { filterAtlas(mapOf(AtlasNumber.RI to Interval(it, it))) })
                    Toolkit.RingSize -> RingSizeTool()
                    Toolkit.ColorReference -> ColorLab(repository, ::openReference, ::open) { atlasSelection = it; openAtlas() }
                    Toolkit.CutLibrary -> CutLibrary(
                        initial = value,
                        onUseAsPlottingTemplate = { cutId -> openTool(Toolkit.InclusionPlotter, "cut:$cutId") },
                    )
                    Toolkit.FancyDiamondLab -> FancyDiamondLabScreen(
                        initialQuery = value,
                        onOpenCutLibrary = { cut -> openTool(Toolkit.CutLibrary, cut) },
                        onOpenColorLab = { openTool(Toolkit.ColorReference) },
                    )
                    Toolkit.PearlLab -> PearlLabScreen(
                        initialQuery = value,
                        onOpenColorLab = { openTool(Toolkit.ColorReference) },
                        onOpenUnitConverter = { openTool(Toolkit.Units) },
                    )
                    Toolkit.JewelryHistory -> JewelryHistoryScreen(
                        initialQuery = value,
                        onOpenCutLibrary = { cut -> openTool(Toolkit.CutLibrary, cut) },
                        onOpenDictionary = { term -> openTool(Toolkit.Glossary, term) },
                    )
                    Toolkit.PeriodAssistant -> JewelryPeriodIdScreen(
                        onOpenPeriod = { period -> openTool(Toolkit.JewelryHistory, period) },
                        onOpenCutLibrary = { cut -> openTool(Toolkit.CutLibrary, cut) },
                        onOpenDictionary = { term -> openTool(Toolkit.Glossary, term) },
                    )
                    Toolkit.KnowledgeMaps -> KnowledgeMapScreen(
                        initialQuery = value,
                        onOpenCanonicalLink = { linkType, linkId ->
                            when (linkType) {
                                "CutLibrary" -> openTool(Toolkit.CutLibrary, linkId)
                                "JewelryPeriod" -> openTool(Toolkit.JewelryHistory, linkId)
                                "FancyDiamondLab" -> openTool(Toolkit.FancyDiamondLab, linkId)
                                "PearlLab" -> openTool(Toolkit.PearlLab, linkId)
                                "Dictionary" -> openTool(Toolkit.Glossary, linkId)
                                "TradeColorTerm" -> openTool(Toolkit.TradeColorTerms, linkId)
                                else -> openTool(Toolkit.Glossary, linkId)
                            }
                        },
                    )
                    Toolkit.TradeColorTerms -> TradeColorScreen(
                        initialQuery = value,
                        onOpenColorLab = { openTool(Toolkit.ColorReference) },
                        onOpenFancyDiamondLab = { q -> openTool(Toolkit.FancyDiamondLab, q) },
                        onOpenPearlLab = { q -> openTool(Toolkit.PearlLab, q) },
                        onOpenDictionary = { term -> openTool(Toolkit.Glossary, term) },
                        onOpenKnowledgeMap = { mapId -> openTool(Toolkit.KnowledgeMaps, mapId) },
                    )
                    Toolkit.GemstoneEncyclopedia -> GemstoneEncyclopediaScreen(
                        initialQuery = value,
                        onOpenIdentify = { color ->
                            personal.update { it.copy(identifyMode = IdentifyMode.Gemology) }
                            if (color.isNotBlank()) {
                                transferredReading = Bundle().apply { putString(Diagnostic.Color.name, color) }
                            }
                            goTo(Destination.Identify)
                        },
                        onOpenWeight = { gem -> openTool(Toolkit.Carats, gem) },
                        onOpenCalibrated = { gem -> openTool(Toolkit.Calibrated, gem) },
                        onOpenTradeColor = { term -> openTool(Toolkit.TradeColorTerms, term) },
                        onOpenKnowledgeMap = { mapId -> openTool(Toolkit.KnowledgeMaps, mapId) },
                        onOpenPearlLab = { openTool(Toolkit.PearlLab) },
                        onOpenFancyDiamondLab = { openTool(Toolkit.FancyDiamondLab) },
                        onOpenDictionary = { term -> openTool(Toolkit.Glossary, term) },
                    )
                    Toolkit.TreatmentsSynthetics -> TreatmentsSyntheticsScreen(
                        initialQuery = value,
                        onOpenEncyclopedia = { gemId -> openTool(Toolkit.GemstoneEncyclopedia, gemId) },
                        onOpenKnowledgeMap = { mapId -> openTool(Toolkit.KnowledgeMaps, mapId) },
                        onOpenDictionary = { term -> openTool(Toolkit.Glossary, term) },
                    )
                    Toolkit.OriginsPhenomena -> OriginsPhenomenaScreen(
                        initialQuery = value,
                        onOpenEncyclopedia = { gemId -> openTool(Toolkit.GemstoneEncyclopedia, gemId) },
                        onOpenTradeColor = { term -> openTool(Toolkit.TradeColorTerms, term) },
                        onOpenKnowledgeMap = { mapId -> openTool(Toolkit.KnowledgeMaps, mapId) },
                    )
                    Toolkit.OpticsLab -> OpticsLabScreen(
                        initialQuery = value,
                        onOpenEncyclopedia = { gemId -> openTool(Toolkit.GemstoneEncyclopedia, gemId) },
                        onOpenTreatments = { q -> openTool(Toolkit.TreatmentsSynthetics, q) },
                        onOpenIdentifyWithRi = { low, high ->
                            transfer(Diagnostic.RefractiveIndex, Interval(low, high))
                            goTo(Destination.Identify)
                        },
                    )
                    Toolkit.DiamondGrading -> DiamondGradingScreen(
                        initialQuery = value,
                        onOpenFancyDiamondLab = { openTool(Toolkit.FancyDiamondLab) },
                        onOpenCutLibrary = { cut -> openTool(Toolkit.CutLibrary, cut) },
                        onOpenKnowledgeMap = { mapId -> openTool(Toolkit.KnowledgeMaps, mapId) },
                        onOpenInclusionPlotter = { openTool(Toolkit.InclusionPlotter, "mode:diamond") },
                    )
                    Toolkit.ColoredStoneClarity -> ColoredStoneClarityScreen(
                        initialQuery = value,
                        onOpenCriticalAngle = { openTool(Toolkit.CriticalAngle) },
                        onOpenWeightEstimator = { openTool(Toolkit.Carats) },
                        onOpenEncyclopedia = { gem -> openTool(Toolkit.GemstoneEncyclopedia, gem) },
                    )
                    Toolkit.InclusionPlotter -> InclusionPlotterScreen(initialQuery = value)
                    Toolkit.ExaminationWorkbench -> ExaminationWorkbenchScreen(
                        initialQuery = value,
                        onOpenIdentify = {
                            personal.update { it.copy(identifyMode = IdentifyMode.Gemology) }
                            goTo(Destination.Identify)
                        },
                        onOpenPlotter = { openTool(Toolkit.InclusionPlotter) },
                        onOpenWeight = { openTool(Toolkit.Carats) },
                        onOpenMetalsLab = { openTool(Toolkit.PreciousMetalsLab) },
                        onOpenDesignAtlas = { openTool(Toolkit.JewelryDesignAtlas) },
                        onOpenPeriodAssistant = { openTool(Toolkit.PeriodAssistant) },
                    )
                    Toolkit.PreciousMetalsLab -> PreciousMetalsLabScreen(
                        initialQuery = value,
                        onOpenRingSize = { openTool(Toolkit.RingSize) },
                        onOpenWeightEstimator = { openTool(Toolkit.Carats) },
                        onOpenCalibrated = { openTool(Toolkit.Calibrated) },
                        onOpenParcel = { openTool(Toolkit.Parcel) },
                        onOpenPearlLab = { openTool(Toolkit.PearlLab) },
                        onOpenUnits = { openTool(Toolkit.Units) },
                    )
                    Toolkit.JewelryDesignAtlas -> JewelryDesignAtlasScreen(
                        initialQuery = value,
                        onOpenCalculator = { q -> openTool(Toolkit.PreciousMetalsLab, q) },
                        onOpenHistoryPeriod = { period -> openTool(Toolkit.JewelryHistory, period) },
                        onOpenDictionary = { term -> openTool(Toolkit.Glossary, term) },
                    )
                    Toolkit.Formula -> FormulaTool(value)
                    Toolkit.Units -> ConverterTool()
                    Toolkit.Index -> OpticalLookup(repository, value, ::open)
                    Toolkit.Compare -> ComparisonTool(repository, comparison, ::addComparison,
                        { id -> comparison = comparison.filterNot { it == id }.toLongArray() }, ::open)
                    Toolkit.Mohs -> MohsTool(repository, ::open)
                    Toolkit.Elements -> PeriodicTool(repository, ::open)
                    Toolkit.Crystals -> CrystalTool(repository, ::open)
                    Toolkit.Optics -> DictionaryScreen(repository, personal, value, true, ::open)
                    Toolkit.Glossary -> DictionaryScreen(repository, personal, value, false, ::open)
                    null -> Unit
                }
            }
            composable(SETTINGS) {
                Settings(
                    preferences = preferences,
                    personal = personal,
                    onAbout = { nav.navigate(ABOUT) { launchSingleTop = true } },
                    onBetaFeedback = { nav.navigate("about/${AboutSection.BetaFeedback.name}") { launchSingleTop = true } },
                )
            }
            composable(ABOUT) {
                AboutHub(
                    repository = repository,
                    onSection = { section -> nav.navigate("about/${section.name}") { launchSingleTop = true } },
                    onReplayWelcome = onReplayWelcome,
                )
            }
            composable(ABOUT_DETAIL) { screen ->
                val section = AboutSection.entries.firstOrNull { it.name == screen.arguments?.getString("section") }
                    ?: AboutSection.AboutMineralAtlas
                AboutDetailScreen(section, repository)
            }
            composable(PROFILE, arguments = listOf(navArgument("id") { type = NavType.LongType })) { screen ->
                val id = screen.arguments?.getLong("id") ?: return@composable
                ProfileScreen(repository, id, id in preferences.favorites,
                    onTitle = { profileTitle = it },
                    onFavorite = { personal.update { it.withFavorite(id) } },
                    onPhoto = { page -> nav.navigate("mineral/$id/photos/$page") },
                    onVariety = { variety -> nav.navigate("mineral/$id/variety/$variety") },
                    onCompare = { compare(id) }, onFormula = { openTool(Toolkit.Formula, it) }, onReference = ::openReference)
            }
            composable(VARIETY, arguments = listOf(navArgument("id") { type = NavType.LongType },
                navArgument("variety") { type = NavType.LongType })) { screen ->
                val id = screen.arguments?.getLong("id") ?: return@composable
                val variety = screen.arguments?.getLong("variety") ?: return@composable
                VarietyScreen(repository, id, variety) { nav.popBackStack() }
            }
            composable(VIEWER, arguments = listOf(navArgument("id") { type = NavType.LongType },
                navArgument("page") { type = NavType.IntType })) { screen ->
                val id = screen.arguments?.getLong("id") ?: return@composable
                val start = screen.arguments?.getInt("page") ?: 0
                PhotoViewer(repository, id, start) { nav.popBackStack() }
            }
        }
        }
    }
}

@Composable
private fun Settings(
    preferences: AtlasPreferences,
    personal: PreferencesRepository,
    onAbout: () -> Unit,
    onBetaFeedback: () -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Appearance", style = MaterialTheme.typography.titleMedium) }
        AtlasTheme.entries.forEach { theme ->
            item {
                ListItem(headlineContent = { Text(theme.label) },
                    modifier = Modifier.selectable(selected = preferences.theme == theme, role = Role.RadioButton,
                        onClick = { personal.update { it.copy(theme = theme) } }),
                    leadingContent = { RadioButton(selected = preferences.theme == theme, onClick = null) })
            }
        }
        if (Build.VERSION.SDK_INT >= 31) item {
            ListItem(headlineContent = { Text("Dynamic colors") },
                supportingContent = { Text("Use the device wallpaper palette") },
                trailingContent = { Switch(checked = preferences.dynamicColors,
                    onCheckedChange = { enabled -> personal.update { it.copy(dynamicColors = enabled) } }) })
        }
        item { Text("Explore layout", style = MaterialTheme.typography.titleMedium) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrowseLayout.entries.forEach { layout ->
                    FilterChip(selected = preferences.layout == layout,
                        onClick = { personal.update { it.copy(layout = layout) } }, label = { Text(layout.label) })
                }
            }
        }
        if (preferences.searches.isNotEmpty()) item {
            TextButton(onClick = { personal.update { it.copy(searches = emptyList()) } }) { Text("Clear search history") }
        }
        item {
            SettingsOfflineBackupCard()
        }
        item {
            OutlinedCard(onClick = onBetaFeedback, modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text("Beta Testing & Feedback") },
                    supportingContent = { Text("Report bugs, scientific corrections, UX issues or suggestions") },
                    leadingContent = { Icon(Icons.Filled.Info, contentDescription = null) },
                )
            }
        }
        item {
            OutlinedCard(onClick = onAbout, modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text("About MineralAtlas") },
                    supportingContent = { Text("Creator, research portfolio, Closed Beta info & licenses") },
                    leadingContent = { Icon(Icons.Filled.Info, contentDescription = null) },
                )
            }
        }
    }
}

@Composable
private fun SettingsOfflineBackupCard() {
    val context = LocalContext.current
    var backupNote by remember { mutableStateOf<String?>(null) }
    var importKind by remember { mutableStateOf("dossiers") }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val raw = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
            if (!raw.isNullOrBlank()) {
                if (importKind == "plots") {
                    val (cnt, _) = InclusionPlotterStore.mergeImportedPlots(context, raw)
                    backupNote = "Restored $cnt inclusion plot(s) offline."
                } else {
                    val (cnt, _) = ExaminationWorkbenchStore.mergeImportedDossiers(context, raw)
                    backupNote = "Restored $cnt examination dossier(s) offline."
                }
            } else {
                backupNote = "Selected backup file could not be read."
            }
        }
    }

    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Offline Backup & Data Portability", style = MaterialTheme.typography.titleMedium)
            Text(
                "Export or restore your Examination Workbench dossiers and Saved Inclusion Plots locally as JSON (zero cloud, zero network permissions).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val dossiers = ExaminationWorkbenchStore.loadDossiers(context)
                    val file = ExaminationWorkbenchExporter.exportJsonBackup(context, dossiers)
                    ExaminationWorkbenchExporter.shareFile(context, file, "application/json", "MineralAtlas Dossiers Backup")
                    backupNote = "Exported ${dossiers.size} dossier(s) to ${file.name}."
                }) { Text("Backup Dossiers") }
                OutlinedButton(onClick = {
                    importKind = "dossiers"
                    importLauncher.launch(arrayOf("application/json", "text/*"))
                }) { Text("Restore Dossiers") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val plots = InclusionPlotterStore.loadSavedPlots(context)
                    val dir = java.io.File(context.cacheDir, "plot_exports").apply { mkdirs() }
                    val file = java.io.File(dir, "mineralatlas_plots_backup_${System.currentTimeMillis()}.json")
                    file.writeText(InclusionPlotterStore.serializePlotsJson(plots), Charsets.UTF_8)
                    InclusionPlotterExporter.shareExportedFile(context, file, "application/json", "MineralAtlas Inclusion Plots Backup")
                    backupNote = "Exported ${plots.size} inclusion plot(s) to ${file.name}."
                }) { Text("Backup Plots") }
                OutlinedButton(onClick = {
                    importKind = "plots"
                    importLauncher.launch(arrayOf("application/json", "text/*"))
                }) { Text("Restore Plots") }
            }
            if (backupNote != null) {
                Text(backupNote.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
