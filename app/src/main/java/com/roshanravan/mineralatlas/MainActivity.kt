package com.roshanravan.mineralatlas

import android.app.ActivityManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
            setTaskDescription(
                ActivityManager.TaskDescription.Builder()
                    .setLabel(getString(R.string.app_name))
                    .setIcon(R.mipmap.ic_launcher)
                    .build(),
            )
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
            val colors = applyAccessibilityColors(atlasColors(dark, preferences), preferences.typographyConfig.contrast, dark)
            val systemFontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
            val typography = buildAccessibleTypography(Typography(), preferences.typographyConfig, systemFontScale)
            SideEffect {
                val transparent = android.graphics.Color.TRANSPARENT
                val style = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            MaterialTheme(colorScheme = colors, typography = typography) {
                var showStartup by rememberSaveable { mutableStateOf(true) }
                var showWelcomeReplay by rememberSaveable { mutableStateOf(false) }
                var pendingOpenHelpCenter by rememberSaveable { mutableStateOf(false) }
                // MA-003: Opt-in automatic update check (OFF by default; disabled in Play Store flavor)
                LaunchedEffect(Unit) {
                    if (BuildConfig.ENABLE_GITHUB_UPDATER) {
                        val freq = AppUpdateCheckerStore.loadFrequency(applicationContext)
                        val lastMs = AppUpdateCheckerStore.loadLastCheckEpochMs(applicationContext)
                        if (AppUpdateEngine.shouldRunAutomaticCheck(freq, lastMs, System.currentTimeMillis())) {
                            runCatching { AppUpdateCheckerStore.checkNow(applicationContext) }
                        }
                    }
                }
                Box(Modifier.fillMaxSize()) {
                    Atlas(
                        repository = repository,
                        personal = personal,
                        preferences = preferences,
                        identificationHistory = identificationHistory,
                        onReplayWelcome = { showWelcomeReplay = true },
                        pendingOpenHelpCenter = pendingOpenHelpCenter,
                        onHelpCenterHandled = { pendingOpenHelpCenter = false },
                    )
                    if (!showStartup && (!preferences.welcomeCompleted || showWelcomeReplay)) {
                        FirstLaunchOnboardingScreen(
                            selectedRole = preferences.activeRole,
                            onSelectRole = { role -> personal.update { it.copy(activeRole = role) } },
                            onComplete = {
                                showWelcomeReplay = false
                                if (!preferences.welcomeCompleted) {
                                    personal.update {
                                        it.copy(
                                            welcomeCompleted = true,
                                            lastWhatsNewVersionCode = BuildConfig.VERSION_CODE,
                                        )
                                    }
                                }
                            },
                            onOpenHelpCenter = { pendingOpenHelpCenter = true },
                        )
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
        dark -> darkColorScheme(
            primary = Color(0xFF98E5CB), onPrimary = Color(0xFF08251D),
            primaryContainer = Color(0xFF164639), onPrimaryContainer = Color(0xFFBEF4DF),
            secondary = Color(0xFF9BD6CE), onSecondary = Color(0xFF153630),
            secondaryContainer = Color(0xFF234C46), onSecondaryContainer = Color(0xFFBCF0E7),
            tertiary = Color(0xFF8DCECB), onTertiary = Color(0xFF103633),
            tertiaryContainer = Color(0xFF214C49), onTertiaryContainer = Color(0xFFB5EEEA),
            outline = Color(0xFF869E95), outlineVariant = Color(0xFF415750),
            surfaceVariant = Color(0xFF31443E), onSurfaceVariant = Color(0xFFC1D0CA),
            background = Color(0xFF101519), surface = Color(0xFF101519),
            surfaceContainer = Color(0xFF1A2227), onSurface = Color(0xFFE1EAE7),
        )
        else -> lightColorScheme(
            primary = Color(0xFF136B56), onPrimary = Color.White,
            primaryContainer = Color(0xFFBCEEDC), onPrimaryContainer = Color(0xFF083A30),
            secondary = Color(0xFF31655D), onSecondary = Color.White,
            secondaryContainer = Color(0xFFC6EBE4), onSecondaryContainer = Color(0xFF153C35),
            tertiary = Color(0xFF216763), onTertiary = Color.White,
            tertiaryContainer = Color(0xFFBCEDEA), onTertiaryContainer = Color(0xFF123C39),
            outline = Color(0xFF697E75), outlineVariant = Color(0xFFBACBC3),
            surfaceVariant = Color(0xFFDCE9E2), onSurfaceVariant = Color(0xFF3E544B),
            background = Color(0xFFF6FAF7), surface = Color(0xFFF6FAF7),
            surfaceContainer = Color(0xFFE9F2EE), onSurface = Color(0xFF202826),
        )
    }
    return if (preferences.theme == AtlasTheme.Amoled) colors.copy(
        background = Color.Black, surface = Color.Black, surfaceContainer = Color(0xFF121718),
        surfaceContainerLow = Color(0xFF090C0D), surfaceContainerHigh = Color(0xFF1A2022),
    ) else colors
}

private enum class Destination(val icon: ImageVector? = null) {
    Discover(Icons.Filled.Home),
    Identify,
    Gemology,
    Jewelry,
    Tools(Icons.Filled.Build),
}

private const val MINERALOGY = "Explore"
private const val PROFILE = "mineral/{id}"
private const val VARIETY = "mineral/{id}/variety/{variety}"
private const val VIEWER = "mineral/{id}/photos/{page}"
private const val SETTINGS = "settings"
private const val ABOUT = "about"
private const val ABOUT_DETAIL = "about/{section}"
private const val FOUNDATION_SEARCH = "scientific-search"
private const val FOUNDATION_REFERENCE = "scientific-reference/{id}"
private const val GEMOLOGY = "gemology"
private const val JEWELRY = "jewelry"
private const val COLLECTION = "Collection"
private const val RECENTLY_USED = "recently-used"
private const val PROPERTY_ATLAS = "gem-property-atlas"
private const val TOOL = "tool/{name}?value={value}"

@Composable
private fun DestinationIcon(destination: Destination) {
    when (destination) {
        Destination.Gemology -> ScienceIcon(ScienceGlyph.Diamond, Modifier.size(22.dp))
        Destination.Jewelry -> ScienceIcon(ScienceGlyph.Ring, Modifier.size(22.dp))
        Destination.Identify -> Icon(painterResource(R.drawable.ic_identify), contentDescription = null, modifier = Modifier.size(22.dp))
        else -> destination.icon?.let { Icon(it, contentDescription = null, modifier = Modifier.size(22.dp)) }
    }
}

@Composable
private fun ToolbarHelpIconButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = "Contextual Help" },
    ) {
        Surface(
            modifier = Modifier.size(24.dp),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, LocalContentColor.current),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("?", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun resolveContextualHelp(route: String, toolName: String?): FeatureHelpEntry {
    if (route == TOOL && !toolName.isNullOrBlank()) {
        val tk = Toolkit.entries.firstOrNull { it.name == toolName }
        if (tk != null) return HelpRegistry.forToolkit(tk)
    }
    val fid = when (route) {
        Destination.Discover.name, RECENTLY_USED, COLLECTION -> "workspace.discover"
        MINERALOGY, PROFILE, VARIETY -> "workspace.explore"
        Destination.Identify.name -> "workspace.identify"
        GEMOLOGY -> "workspace.gemology"
        JEWELRY -> "workspace.jewelry"
        Destination.Tools.name -> "workspace.tools"
        PROPERTY_ATLAS -> "ref.gem_atlas"
        SETTINGS -> "guide.settings_themes"
        ABOUT, ABOUT_DETAIL -> "guide.troubleshooting"
        FOUNDATION_SEARCH -> "guide.navigation"
        else -> "guide.getting_started"
    }
    return HelpRegistry.forFeatureId(fid) ?: HelpRegistry.forFeatureId("guide.getting_started")!!
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Atlas(
    repository: ScienceRepository,
    personal: PreferencesRepository,
    preferences: AtlasPreferences,
    identificationHistory: IdentificationHistory,
    onReplayWelcome: () -> Unit,
    pendingOpenHelpCenter: Boolean = false,
    onHelpCenterHandled: () -> Unit = {},
) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: Destination.Discover.name
    val activeToolName = entry?.arguments?.getString("name")
    var profileTitle by remember(entry) { mutableStateOf<String?>(null) }
    var comparison by rememberSaveable { mutableStateOf(longArrayOf()) }
    var transferredReading by rememberSaveable { mutableStateOf<Bundle?>(null) }
    var activeHelpEntry by remember { mutableStateOf<FeatureHelpEntry?>(null) }
    var manualWhatsNewOpen by rememberSaveable { mutableStateOf(false) }

    val useNavigationRail = LocalConfiguration.current.screenWidthDp >= 600
    val isPrivateEdition = remember(repository) { repository.gemPropertyAtlas is AtlasData.Ready }
    val appContext = LocalContext.current.applicationContext
    val homePinCatalog = remember(appContext, isPrivateEdition) {
        val calcs = runCatching { PreciousMetalsStore.loadDataset(appContext).calculators }.getOrDefault(emptyList())
        eligibleHomePinEntries(isPrivateEdition = isPrivateEdition, jewelerCalcs = calcs)
    }
    val homePinnedSet = remember(preferences.homePinnedFeatureIds) {
        normalizeFeatureIds(preferences.homePinnedFeatureIds).toSet()
    }
    var recentFeatureIds by remember { mutableStateOf(UniversalSearchStore.loadRecentFeatureIds(appContext)) }
    val toggleHomePin: (String) -> Unit = { fid ->
        personal.update { it.withHomePinToggled(fid) }
    }

    fun transfer(property: Diagnostic, range: Interval) {
        transferredReading = Bundle().apply {
            putString(property.name, range.low.toString())
            if (range.high != range.low) putString("${property.name}.high", range.high.toString())
        }
    }

    fun routeOf(destination: Destination) = when (destination) {
        Destination.Gemology -> GEMOLOGY
        Destination.Jewelry -> JEWELRY
        else -> destination.name
    }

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

    fun openTool(tool: Toolkit, value: String = "") {
        UniversalSearchStore.recordToolkitLaunch(appContext, tool, value)
        recentFeatureIds = UniversalSearchStore.loadRecentFeatureIds(appContext)
        nav.navigate("tool/${tool.name}?value=${Uri.encode(value)}") { launchSingleTop = true }
    }

    fun openCollection() {
        UniversalSearchStore.recordFeatureLaunch(appContext, "discover.collection")
        recentFeatureIds = UniversalSearchStore.loadRecentFeatureIds(appContext)
        nav.navigate(COLLECTION) { launchSingleTop = true }
    }

    fun openMineralogy() {
        UniversalSearchStore.recordFeatureLaunch(appContext, "ref.mineralogy")
        recentFeatureIds = UniversalSearchStore.loadRecentFeatureIds(appContext)
        nav.navigate(MINERALOGY) { launchSingleTop = true }
    }

    fun launchUniversalDestination(dest: UniversalDestination, featureId: String? = null) {
        if (!featureId.isNullOrBlank()) {
            UniversalSearchStore.recordFeatureLaunch(appContext, featureId)
            recentFeatureIds = UniversalSearchStore.loadRecentFeatureIds(appContext)
        }
        when (dest) {
            is UniversalDestination.Tool -> {
                val toolkit = Toolkit.entries.firstOrNull { it.name == dest.toolkitName } ?: return
                val payload = when {
                    !dest.subtoolId.isNullOrBlank() && !dest.prefillQuery.isNullOrBlank() ->
                        "${dest.subtoolId}|${dest.prefillQuery}"
                    !dest.subtoolId.isNullOrBlank() -> dest.subtoolId
                    else -> dest.prefillQuery.orEmpty()
                }
                openTool(toolkit, payload)
            }
            is UniversalDestination.Identify -> {
                val mode = IdentifyMode.entries.firstOrNull { it.name == dest.modeName } ?: IdentifyMode.Gemology
                personal.update { it.copy(identifyMode = mode) }
                if (!dest.prefillColor.isNullOrBlank()) {
                    transferredReading = Bundle().apply { putString(Diagnostic.Color.name, dest.prefillColor) }
                }
                goTo(Destination.Identify)
            }
            UniversalDestination.GemPropertyAtlas -> {
                UniversalSearchStore.recordFeatureLaunch(appContext, "ref.gem_atlas")
                recentFeatureIds = UniversalSearchStore.loadRecentFeatureIds(appContext)
                nav.navigate(PROPERTY_ATLAS) { launchSingleTop = true }
            }
            UniversalDestination.Mineralogy -> openMineralogy()
            UniversalDestination.Collection -> openCollection()
            is UniversalDestination.AboutTarget -> {
                val section = AboutSection.entries.firstOrNull { it.name == dest.sectionName } ?: AboutSection.AboutMineralAtlas
                nav.navigate("about/${section.name}") { launchSingleTop = true }
            }
        }
    }

    LaunchedEffect(pendingOpenHelpCenter) {
        if (pendingOpenHelpCenter) {
            openTool(Toolkit.HelpCenter)
            onHelpCenterHandled()
        }
    }

    fun openReference(id: String) {
        nav.navigate("scientific-reference/${Uri.encode(id)}") { launchSingleTop = true }
    }

    var atlasSelection by rememberSaveable { mutableStateOf("") }
    var atlasReading by rememberSaveable { mutableStateOf<Bundle?>(null) }
    fun openAtlas() {
        UniversalSearchStore.recordFeatureLaunch(appContext, "ref.gem_atlas")
        recentFeatureIds = UniversalSearchStore.loadRecentFeatureIds(appContext)
        nav.navigate(PROPERTY_ATLAS) { launchSingleTop = true }
    }

    fun filterAtlas(ranges: Map<AtlasNumber, Interval>) {
        atlasReading = Bundle().apply {
            ranges.forEach { (property, range) ->
                putString("${property.name}.low", range.low.toString())
                putString("${property.name}.high", range.high.toString())
            }
        }
        openAtlas()
    }

    fun openSearch() {
        nav.navigate(FOUNDATION_SEARCH) { launchSingleTop = true }
    }

    fun addComparison(id: Long) {
        if (id !in comparison && comparison.size < 4) comparison += id
    }

    fun compare(id: Long) {
        addComparison(id)
        openTool(Toolkit.Compare)
    }

    // Genuine upgrade What's New dialog (never shown right after fresh-install onboarding Skip)
    val shouldShowUpgradeWhatsNew = preferences.welcomeCompleted &&
        preferences.whatsNewEnabled &&
        preferences.lastWhatsNewVersionCode > 0 &&
        preferences.lastWhatsNewVersionCode < BuildConfig.VERSION_CODE

    if (shouldShowUpgradeWhatsNew || manualWhatsNewOpen) {
        WhatsNewDialog(
            release = HelpRegistry.latestWhatsNew,
            onDismiss = {
                manualWhatsNewOpen = false
                if (preferences.lastWhatsNewVersionCode < BuildConfig.VERSION_CODE) {
                    personal.update { it.copy(lastWhatsNewVersionCode = BuildConfig.VERSION_CODE) }
                }
            },
            onOpenTool = { tk -> openTool(tk) },
        )
    }

    // Contextual Help overlay dialog (never leaves current screen or loses user inputs!)
    activeHelpEntry?.let { helpEntry ->
        ContextualHelpDialog(
            entry = helpEntry,
            showPracticalExamples = preferences.practicalExamplesEnabled,
            onDismiss = { activeHelpEntry = null },
            onOpenHelpCenter = { openTool(Toolkit.HelpCenter) },
            onOpenRelatedFeature = { fid ->
                activeHelpEntry = HelpRegistry.forFeatureId(fid)
            },
            onLaunchExample = { tk, q -> openTool(tk, q) },
        )
    }

    Row(Modifier.fillMaxSize()) {
        if (useNavigationRail && root != null) {
            NavigationRail(
                modifier = Modifier.fillMaxHeight().statusBarsPadding().navigationBarsPadding(),
            ) {
                Spacer(Modifier.height(8.dp))
                Destination.entries.forEach { destination ->
                    NavigationRailItem(
                        selected = root == destination,
                        onClick = { goTo(destination) },
                        icon = { DestinationIcon(destination) },
                        label = {
                            Text(
                                destination.name,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        }

        Scaffold(
            modifier = Modifier.weight(1f),
            topBar = {
                if (route != VIEWER) TopAppBar(
                    title = {
                        Text(
                            when (route) {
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
                                JEWELRY -> "Jewelry"
                                MINERALOGY -> "Mineralogy"
                                COLLECTION -> "Collection"
                                RECENTLY_USED -> "Recently Used"
                                PROPERTY_ATLAS -> "Gem Property Atlas"
                                TOOL -> Toolkit.entries.firstOrNull { it.name == activeToolName }?.label ?: "Scientific tools"
                                else -> "MineralAtlas"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        if (root == null) IconButton(onClick = { nav.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        val activeToolValue = entry?.arguments?.getString("value").orEmpty()
                        val pinnablePair = remember(route, activeToolName, activeToolValue, homePinCatalog) {
                            when (route) {
                                PROPERTY_ATLAS -> "ref.gem_atlas" to "Gem Property Atlas"
                                MINERALOGY -> "ref.mineralogy" to "Mineralogy"
                                TOOL -> {
                                    val tk = Toolkit.entries.firstOrNull { it.name == activeToolName }
                                    if (tk != null) {
                                        val subToken = activeToolValue.substringBefore('|').trim()
                                        val exactSub = if (subToken.isNotEmpty()) {
                                            homePinCatalog.firstOrNull {
                                                val d = it.destination
                                                d is UniversalDestination.Tool && d.toolkitName == tk.name && d.subtoolId == subToken
                                            }
                                        } else null
                                        if (exactSub != null) exactSub.id to exactSub.displayName
                                        else {
                                            val fid = featureIdForToolkit(tk)
                                            val match = homePinCatalog.firstOrNull { it.id == fid }
                                            if (match != null) match.id to match.displayName else null
                                        }
                                    } else null
                                }
                                else -> null
                            }
                        }
                        if (pinnablePair != null) {
                            val (pinFid, pinLabel) = pinnablePair
                            PinToggleIconButton(
                                isPinned = pinFid in homePinnedSet,
                                label = pinLabel,
                                onToggle = { toggleHomePin(pinFid) },
                            )
                        }
                        ToolbarHelpIconButton {
                            activeHelpEntry = resolveContextualHelp(route, activeToolName)
                        }
                        if (root != null && root != Destination.Discover) IconButton(onClick = ::openSearch) {
                            Icon(Icons.Filled.Search, contentDescription = "Search the atlas")
                        }
                        if (root != null) IconButton(onClick = { nav.navigate(SETTINGS) { launchSingleTop = true } }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings")
                        }
                    },
                )
            },
            bottomBar = {
                if (!useNavigationRail && root != null) NavigationBar {
                    Destination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = root == destination,
                            onClick = { goTo(destination) },
                            alwaysShowLabel = true,
                            icon = { DestinationIcon(destination) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            label = {
                                Text(
                                    text = destination.name,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            },
        ) { padding ->
            CompositionLocalProvider(
                LocalDictionaryStore provides repository.dictionary,
                LocalCutNavigation provides { id -> openTool(Toolkit.CutLibrary, id) },
                LocalDictionaryNavigation provides { dictEntry ->
                    nav.navigate("tool/${Toolkit.Glossary.name}?value=${Uri.encode(dictEntry.title + "\n" + dictEntry.id)}")
                },
            ) {
                NavHost(
                    nav,
                    startDestination = Destination.Discover.name,
                    modifier = Modifier.padding(padding).consumeWindowInsets(padding),
                ) {
                    composable(Destination.Discover.name) {
                        Discover(
                            repository = repository,
                            preferences = preferences,
                            homePinCatalog = homePinCatalog,
                            onOpen = ::open,
                            onAtlasSearch = ::openSearch,
                            onOpenMineralogy = ::openMineralogy,
                            onCollection = ::openCollection,
                            onOpenWorkbench = { openTool(Toolkit.ExaminationWorkbench) },
                            onOpenJewelryId = { openTool(Toolkit.PeriodAssistant) },
                            onOpenRecentlyUsed = {
                                recentFeatureIds = UniversalSearchStore.loadRecentFeatureIds(appContext)
                                nav.navigate(RECENTLY_USED) { launchSingleTop = true }
                            },
                            onToggleHomePin = toggleHomePin,
                            onMoveHomePin = { fid, delta -> personal.update { it.withHomePinMoved(fid, delta) } },
                            onResetDefaultHomePins = { personal.update { it.withResetHomePinsToDefault() } },
                            onToggleHomePinnedCollapsed = { personal.update { it.copy(homePinnedCollapsed = !it.homePinnedCollapsed) } },
                            onChangeHomePinLayoutMode = { mode -> personal.update { it.copy(homePinnedLayoutMode = mode) } },
                            onOpenPinnedDestination = ::launchUniversalDestination,
                            onSelectRole = { role -> personal.update { it.copy(activeRole = role) } },
                        )
                    }
                    composable(MINERALOGY) { Explore(repository, personal, preferences, ::open) }
                    composable(Destination.Identify.name) {
                        IdentificationScreen(
                            repository, identificationHistory, preferences,
                            onMode = { mode -> personal.update { it.copy(identifyMode = mode) } },
                            onLayout = { layout -> personal.update { it.copy(layout = layout) } },
                            onFavorite = { id -> personal.update { it.withFavorite(id) } },
                            onOpen = ::open, onCompare = ::compare, onAtlas = { id -> atlasSelection = id; openAtlas() },
                            onAtlasMeasurements = ::filterAtlas, transferredReading = transferredReading,
                            onTransferHandled = { transferredReading = null },
                        )
                    }
                    composable(Destination.Tools.name) {
                        ToolkitMenu(
                            pins = preferences.toolPins,
                            onPins = { pins -> personal.update { it.copy(toolPins = pins) } },
                            homePinnedIds = homePinnedSet,
                            onToggleHomePin = toggleHomePin,
                            onTool = { openTool(it) },
                            onSearch = ::openSearch,
                        )
                    }
                    composable(COLLECTION) { Collection(repository, preferences, ::open, ::compare) }
                    composable(RECENTLY_USED) {
                        RecentlyUsedScreen(
                            recentFeatureIds = recentFeatureIds,
                            catalog = homePinCatalog,
                            homePinnedIds = homePinnedSet,
                            onToggleHomePin = toggleHomePin,
                            onOpenDestination = ::launchUniversalDestination,
                            onClearHistory = { recentFeatureIds = UniversalSearchStore.clearRecentFeatures(appContext) },
                            onOpenFeatureFinder = ::openSearch,
                        )
                    }
                    composable(GEMOLOGY) {
                        GemologyHome(
                            pins = preferences.gemologyPins,
                            onPins = { pins -> personal.update { it.copy(gemologyPins = pins) } },
                            homePinnedIds = homePinnedSet,
                            onToggleHomePin = toggleHomePin,
                            openAtlas = ::openAtlas,
                            openMineralogy = ::openMineralogy,
                            openIdentify = {
                                personal.update { it.copy(identifyMode = IdentifyMode.Gemology) }
                                goTo(Destination.Identify)
                            },
                            openTool = { openTool(it) },
                            onSearch = ::openSearch,
                        )
                    }
                    composable(JEWELRY) {
                        Column(Modifier.fillMaxSize()) {
                            FirstUseHintBanner(
                                featureId = "workspace.jewelry",
                                preferences = preferences,
                                onDismiss = { fid -> personal.update { it.copy(seenFeatureHints = it.seenFeatureHints + fid) } },
                                onOpenHelp = { activeHelpEntry = HelpRegistry.forFeatureId("workspace.jewelry") },
                            )
                            Box(Modifier.weight(1f)) {
                                JewelryWorkspaceHome(
                                    pins = preferences.jewelryPins,
                                    onPins = { pins -> personal.update { it.copy(jewelryPins = pins) } },
                                    homePinnedIds = homePinnedSet,
                                    onToggleHomePin = toggleHomePin,
                                    onOpenTool = { tk, q -> openTool(tk, q) },
                                    onSearch = ::openSearch,
                                )
                            }
                        }
                    }
                    composable(FOUNDATION_SEARCH) {
                        val combinedPins = remember(preferences.gemologyPins, preferences.jewelryPins, preferences.toolPins) {
                            (preferences.gemologyPins + preferences.jewelryPins + preferences.toolPins).distinct()
                        }
                        UniversalSearchScreen(
                            repository = repository,
                            pinnedTools = combinedPins,
                            homePinnedIds = homePinnedSet,
                            homePinCatalog = homePinCatalog,
                            onToggleHomePin = toggleHomePin,
                            onMineral = ::open,
                            onReference = ::openReference,
                            onAtlas = ::openAtlas,
                            onOpenMineralogy = ::openMineralogy,
                            onCollection = ::openCollection,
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
                            activeRole = preferences.activeRole,
                            onSelectRole = { role -> personal.update { it.copy(activeRole = role) } },
                        )
                    }
                    composable(FOUNDATION_REFERENCE) { screen ->
                        FoundationReference(repository, screen.arguments?.getString("id").orEmpty(), ::openReference, ::open)
                    }
                    composable(PROPERTY_ATLAS) {
                        GemPropertyAtlas(
                            repository, ::open, atlasSelection, atlasReading,
                            onTransferHandled = { atlasSelection = ""; atlasReading = null },
                        ) { property, range ->
                            transfer(property.diagnostic, range)
                            goTo(Destination.Identify)
                        }
                    }
                    composable(TOOL, arguments = listOf(navArgument("value") { defaultValue = "" })) { screen ->
                        val toolName = screen.arguments?.getString("name").orEmpty()
                        val value = screen.arguments?.getString("value").orEmpty()
                        val toolkit = Toolkit.entries.firstOrNull { it.name == toolName }
                        Column(Modifier.fillMaxSize()) {
                            if (toolkit != null && toolkit != Toolkit.Glossary && toolkit != Toolkit.HelpCenter) {
                                val helpForTool = remember(toolkit) { HelpRegistry.forToolkit(toolkit) }
                                FirstUseHintBanner(
                                    featureId = helpForTool.featureId,
                                    preferences = preferences,
                                    onDismiss = { fid -> personal.update { it.copy(seenFeatureHints = it.seenFeatureHints + fid) } },
                                    onOpenHelp = { activeHelpEntry = helpForTool },
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                ToolRouteContent(
                                    toolkit = toolkit,
                                    value = value,
                                    repository = repository,
                                    personal = personal,
                                    preferences = preferences,
                                    isPrivateEdition = isPrivateEdition,
                                    comparison = comparison,
                                    onAddComparison = ::addComparison,
                                    onRemoveComparison = { id -> comparison = comparison.filterNot { it == id }.toLongArray() },
                                    onOpenMineral = ::open,
                                    onOpenReference = ::openReference,
                                    onOpenTool = ::openTool,
                                    onOpenAtlasWithSelection = { sel -> atlasSelection = sel; openAtlas() },
                                    onFilterAtlas = ::filterAtlas,
                                    onTransferToIdentify = { prop, range, tol ->
                                        transfer(prop, range)
                                        if (tol != null) transferredReading?.putString("${prop.name}.tolerance", tol.toString())
                                        goTo(Destination.Identify)
                                    },
                                    onOpenGemologyIdentify = { color ->
                                        personal.update { it.copy(identifyMode = IdentifyMode.Gemology) }
                                        if (color.isNotBlank()) {
                                            transferredReading = Bundle().apply { putString(Diagnostic.Color.name, color) }
                                        }
                                        goTo(Destination.Identify)
                                    },
                                )
                            }
                        }
                    }
                    composable(SETTINGS) {
                        Settings(
                            preferences = preferences,
                            personal = personal,
                            onAbout = { nav.navigate(ABOUT) { launchSingleTop = true } },
                            onBetaFeedback = { nav.navigate("about/${AboutSection.BetaFeedback.name}") { launchSingleTop = true } },
                            onReplayIntro = onReplayWelcome,
                            onOpenHelpCenter = { openTool(Toolkit.HelpCenter) },
                            onOpenWhatsNew = { manualWhatsNewOpen = true },
                            onOpenTestingAssistant = { openTool(Toolkit.TestingAssistant) },
                            onOpenDealerProfile = { openTool(Toolkit.AmlKycCompanion, "subtool:forms") },
                        )
                    }
                    composable(ABOUT) {
                        AboutHub(
                            repository = repository,
                            onSection = { section -> nav.navigate("about/${section.name}") { launchSingleTop = true } },
                            onReplayWelcome = onReplayWelcome,
                            onOpenTestingAssistant = { openTool(Toolkit.TestingAssistant) },
                        )
                    }
                    composable(ABOUT_DETAIL) { screen ->
                        val section = AboutSection.entries.firstOrNull { it.name == screen.arguments?.getString("section") }
                            ?: AboutSection.AboutMineralAtlas
                        AboutDetailScreen(
                            section = section,
                            repository = repository,
                            onOpenTestingAssistant = { openTool(Toolkit.TestingAssistant) },
                        )
                    }
                    composable(PROFILE, arguments = listOf(navArgument("id") { type = NavType.LongType })) { screen ->
                        val id = screen.arguments?.getLong("id") ?: return@composable
                        ProfileScreen(
                            repository, id, id in preferences.favorites,
                            onTitle = { profileTitle = it },
                            onFavorite = { personal.update { it.withFavorite(id) } },
                            onPhoto = { page -> nav.navigate("mineral/$id/photos/$page") },
                            onVariety = { variety -> nav.navigate("mineral/$id/variety/$variety") },
                            onCompare = { compare(id) },
                            onFormula = { openTool(Toolkit.Formula, it) },
                            onReference = ::openReference,
                            onOpenGemstoneProfile = { gemId -> openTool(Toolkit.GemstoneEncyclopedia, gemId) },
                        )
                    }
                    composable(
                        VARIETY,
                        arguments = listOf(
                            navArgument("id") { type = NavType.LongType },
                            navArgument("variety") { type = NavType.LongType },
                        ),
                    ) { screen ->
                        val id = screen.arguments?.getLong("id") ?: return@composable
                        val variety = screen.arguments?.getLong("variety") ?: return@composable
                        VarietyScreen(repository, id, variety) { nav.popBackStack() }
                    }
                    composable(
                        VIEWER,
                        arguments = listOf(
                            navArgument("id") { type = NavType.LongType },
                            navArgument("page") { type = NavType.IntType },
                        ),
                    ) { screen ->
                        val id = screen.arguments?.getLong("id") ?: return@composable
                        val start = screen.arguments?.getInt("page") ?: 0
                        PhotoViewer(repository, id, start) { nav.popBackStack() }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolRouteContent(
    toolkit: Toolkit?,
    value: String,
    repository: ScienceRepository,
    personal: PreferencesRepository,
    preferences: AtlasPreferences,
    isPrivateEdition: Boolean,
    comparison: LongArray,
    onAddComparison: (Long) -> Unit,
    onRemoveComparison: (Long) -> Unit,
    onOpenMineral: (Long) -> Unit,
    onOpenReference: (String) -> Unit,
    onOpenTool: (Toolkit, String) -> Unit,
    onOpenAtlasWithSelection: (String) -> Unit,
    onFilterAtlas: (Map<AtlasNumber, Interval>) -> Unit,
    onTransferToIdentify: (Diagnostic, Interval, Double?) -> Unit,
    onOpenGemologyIdentify: (String) -> Unit,
) {
    when (toolkit) {
        Toolkit.Gravity -> GravityTool(
            repository, onOpenMineral,
            onIdentify = { reading, tolerance -> onTransferToIdentify(Diagnostic.SpecificGravity, Interval(reading, reading), tolerance) },
            onAtlas = { reading, tolerance ->
                onFilterAtlas(mapOf(AtlasNumber.SG to Interval((reading - tolerance).coerceAtLeast(0.1), (reading + tolerance).coerceAtMost(30.0))))
            },
        )
        Toolkit.Birefringence -> BirefringenceTool(
            onTransfer = { onTransferToIdentify(Diagnostic.Birefringence, Interval(it, it), null) },
            onLookup = { onOpenTool(Toolkit.Index, it.toString()) },
            onAtlas = { onFilterAtlas(mapOf(AtlasNumber.Birefringence to Interval(it, it))) },
        )
        Toolkit.Carats, Toolkit.Cabochon, Toolkit.Calibrated, Toolkit.ReverseWeight -> WeightWorkflow(
            repository, onOpenMineral,
            initial = when (toolkit) {
                Toolkit.Calibrated -> WeightMode.Calibrated
                Toolkit.ReverseWeight -> WeightMode.Reverse
                else -> WeightMode.Forward
            },
            cabochonOnly = toolkit == Toolkit.Cabochon,
            onCutReference = { onOpenTool(Toolkit.CutLibrary, it.name) },
            onOpenParcel = { ct -> onOpenTool(Toolkit.Parcel, formatCarats(ct)) },
            initialQuery = value,
        )
        Toolkit.Parcel -> ParcelTool(value)
        Toolkit.CriticalAngle -> CriticalAngleTool(
            { index -> onTransferToIdentify(Diagnostic.RefractiveIndex, Interval(index, index), null) },
            { onFilterAtlas(mapOf(AtlasNumber.RI to Interval(it, it))) },
        )
        Toolkit.RingSize -> RingSizeTool()
        Toolkit.ColorReference -> ColorLab(repository, onOpenReference, onOpenMineral) { onOpenAtlasWithSelection(it) }
        Toolkit.CutLibrary -> CutLibrary(
            initial = value,
            onUseAsPlottingTemplate = { cutId -> onOpenTool(Toolkit.InclusionPlotter, "cut:$cutId") },
        )
        Toolkit.FancyDiamondLab -> FancyDiamondLabScreen(
            initialQuery = value,
            onOpenCutLibrary = { cut -> onOpenTool(Toolkit.CutLibrary, cut) },
            onOpenColorLab = { onOpenTool(Toolkit.ColorReference, "") },
        )
        Toolkit.PearlLab -> PearlLabScreen(
            initialQuery = value,
            onOpenColorLab = { onOpenTool(Toolkit.ColorReference, "") },
            onOpenUnitConverter = { onOpenTool(Toolkit.Units, "") },
        )
        Toolkit.JewelryHistory -> JewelryHistoryScreen(
            initialQuery = value,
            onOpenCutLibrary = { cut -> onOpenTool(Toolkit.CutLibrary, cut) },
            onOpenDictionary = { term -> onOpenTool(Toolkit.Glossary, term) },
        )
        Toolkit.PeriodAssistant -> JewelryPeriodIdScreen(
            onOpenPeriod = { period -> onOpenTool(Toolkit.JewelryHistory, period) },
            onOpenCutLibrary = { cut -> onOpenTool(Toolkit.CutLibrary, cut) },
            onOpenDictionary = { term -> onOpenTool(Toolkit.Glossary, term) },
        )
        Toolkit.KnowledgeMaps -> KnowledgeMapScreen(
            initialQuery = value,
            onOpenCanonicalLink = { linkType, linkId ->
                when (linkType) {
                    "CutLibrary" -> onOpenTool(Toolkit.CutLibrary, linkId)
                    "JewelryPeriod" -> onOpenTool(Toolkit.JewelryHistory, linkId)
                    "FancyDiamondLab" -> onOpenTool(Toolkit.FancyDiamondLab, linkId)
                    "PearlLab" -> onOpenTool(Toolkit.PearlLab, linkId)
                    "Dictionary" -> onOpenTool(Toolkit.Glossary, linkId)
                    "TradeColorTerm" -> onOpenTool(Toolkit.TradeColorTerms, linkId)
                    else -> onOpenTool(Toolkit.Glossary, linkId)
                }
            },
        )
        Toolkit.TradeColorTerms -> TradeColorScreen(
            initialQuery = value,
            onOpenColorLab = { onOpenTool(Toolkit.ColorReference, "") },
            onOpenFancyDiamondLab = { q -> onOpenTool(Toolkit.FancyDiamondLab, q) },
            onOpenPearlLab = { q -> onOpenTool(Toolkit.PearlLab, q) },
            onOpenDictionary = { term -> onOpenTool(Toolkit.Glossary, term) },
            onOpenKnowledgeMap = { mapId -> onOpenTool(Toolkit.KnowledgeMaps, mapId) },
        )
        Toolkit.GemstoneEncyclopedia -> GemstoneEncyclopediaScreen(
            initialQuery = value,
            repository = repository,
            onOpenMineralProfile = onOpenMineral,
            onOpenIdentify = onOpenGemologyIdentify,
            onOpenWeight = { gem -> onOpenTool(Toolkit.Carats, gem) },
            onOpenCalibrated = { gem -> onOpenTool(Toolkit.Calibrated, gem) },
            onOpenTradeColor = { term -> onOpenTool(Toolkit.TradeColorTerms, term) },
            onOpenKnowledgeMap = { mapId -> onOpenTool(Toolkit.KnowledgeMaps, mapId) },
            onOpenPearlLab = { onOpenTool(Toolkit.PearlLab, "") },
            onOpenFancyDiamondLab = { onOpenTool(Toolkit.FancyDiamondLab, "") },
            onOpenDictionary = { term -> onOpenTool(Toolkit.Glossary, term) },
        )
        Toolkit.TreatmentsSynthetics -> TreatmentsSyntheticsScreen(
            initialQuery = value,
            onOpenEncyclopedia = { gemId -> onOpenTool(Toolkit.GemstoneEncyclopedia, gemId) },
            onOpenKnowledgeMap = { mapId -> onOpenTool(Toolkit.KnowledgeMaps, mapId) },
            onOpenDictionary = { term -> onOpenTool(Toolkit.Glossary, term) },
        )
        Toolkit.OriginsPhenomena -> OriginsPhenomenaScreen(
            initialQuery = value,
            onOpenEncyclopedia = { gemId -> onOpenTool(Toolkit.GemstoneEncyclopedia, gemId) },
            onOpenTradeColor = { term -> onOpenTool(Toolkit.TradeColorTerms, term) },
            onOpenKnowledgeMap = { mapId -> onOpenTool(Toolkit.KnowledgeMaps, mapId) },
        )
        Toolkit.OpticsLab -> OpticsLabScreen(
            initialQuery = value,
            onOpenEncyclopedia = { gemId -> onOpenTool(Toolkit.GemstoneEncyclopedia, gemId) },
            onOpenTreatments = { q -> onOpenTool(Toolkit.TreatmentsSynthetics, q) },
            onOpenIdentifyWithRi = { low, high -> onTransferToIdentify(Diagnostic.RefractiveIndex, Interval(low, high), null) },
        )
        Toolkit.DiamondGrading -> DiamondGradingScreen(
            initialQuery = value,
            onOpenFancyDiamondLab = { onOpenTool(Toolkit.FancyDiamondLab, "") },
            onOpenCutLibrary = { cut -> onOpenTool(Toolkit.CutLibrary, cut) },
            onOpenKnowledgeMap = { mapId -> onOpenTool(Toolkit.KnowledgeMaps, mapId) },
            onOpenInclusionPlotter = { onOpenTool(Toolkit.InclusionPlotter, "mode:diamond") },
        )
        Toolkit.DiamondPriceCalculator -> DiamondPriceCalculatorScreen(
            initialQuery = value,
            onOpenWeightEstimator = { onOpenTool(Toolkit.Carats, "Diamond") },
        )
        Toolkit.DiamondRecutPlanner -> DiamondRecutPlannerScreen(
            initialQuery = value,
            onOpenDiamondPriceCalc = { onOpenTool(Toolkit.DiamondPriceCalculator, "") },
            onOpenInclusionPlotter = { onOpenTool(Toolkit.InclusionPlotter, "mode:diamond") },
            onOpenWorkbench = { onOpenTool(Toolkit.ExaminationWorkbench, "") },
        )
        Toolkit.ColoredStoneClarity -> ColoredStoneClarityScreen(
            initialQuery = value,
            onOpenCriticalAngle = { onOpenTool(Toolkit.CriticalAngle, "") },
            onOpenWeightEstimator = { onOpenTool(Toolkit.Carats, "") },
            onOpenEncyclopedia = { gem -> onOpenTool(Toolkit.GemstoneEncyclopedia, gem) },
        )
        Toolkit.InclusionPlotter -> InclusionPlotterScreen(initialQuery = value)
        Toolkit.ExaminationWorkbench -> ExaminationWorkbenchScreen(
            initialQuery = value,
            onOpenIdentify = { onOpenGemologyIdentify("") },
            onOpenPlotter = { onOpenTool(Toolkit.InclusionPlotter, "") },
            onOpenWeight = { onOpenTool(Toolkit.Carats, "") },
            onOpenMetalsLab = { onOpenTool(Toolkit.PreciousMetalsLab, "") },
            onOpenDesignAtlas = { onOpenTool(Toolkit.JewelryDesignAtlas, "") },
            onOpenPeriodAssistant = { onOpenTool(Toolkit.PeriodAssistant, "") },
        )
        Toolkit.OpalLab -> OpalLabScreen(onOpenTool = onOpenTool)
        Toolkit.TradeDisclosure -> TradeDisclosureScreen(initialQuery = value)
        Toolkit.DealerWorkbench -> DealerWorkbenchScreen()
        Toolkit.TradeCredit -> TradeCreditScreen()
        Toolkit.BrokerageContract -> BrokerageContractScreen()
        Toolkit.AmlKycCompanion -> AmlKycCompanionScreen(initialQuery = value)
        Toolkit.MultiLabComparator -> MultiLabComparatorScreen()
        Toolkit.PreciousMetalsLab -> PreciousMetalsLabScreen(
            initialQuery = value,
            homePinnedIds = normalizeFeatureIds(preferences.homePinnedFeatureIds).toSet(),
            onToggleHomePin = { fid -> personal.update { it.withHomePinToggled(fid) } },
            onOpenRingSize = { onOpenTool(Toolkit.RingSize, "") },
            onOpenWeightEstimator = { onOpenTool(Toolkit.Carats, "") },
            onOpenCalibrated = { onOpenTool(Toolkit.Calibrated, "") },
            onOpenParcel = { onOpenTool(Toolkit.Parcel, "") },
            onOpenPearlLab = { onOpenTool(Toolkit.PearlLab, "") },
            onOpenUnits = { onOpenTool(Toolkit.Units, "") },
        )
        Toolkit.JewelryDesignAtlas -> JewelryDesignAtlasScreen(
            initialQuery = value,
            onOpenCalculator = { q -> onOpenTool(Toolkit.PreciousMetalsLab, q) },
            onOpenHistoryPeriod = { period -> onOpenTool(Toolkit.JewelryHistory, period) },
            onOpenDictionary = { term -> onOpenTool(Toolkit.Glossary, term) },
        )
        Toolkit.BirthstonesTraditions -> BirthstonesTraditionsScreen(
            initialQuery = value,
            onOpenEncyclopedia = { gemId -> onOpenTool(Toolkit.GemstoneEncyclopedia, gemId) },
            onOpenPearlLab = { q -> onOpenTool(Toolkit.PearlLab, q) },
            onOpenFancyDiamondLab = { q -> onOpenTool(Toolkit.FancyDiamondLab, q) },
            onOpenMetalsLab = { q -> onOpenTool(Toolkit.PreciousMetalsLab, q) },
            onOpenDesignAtlas = { q -> onOpenTool(Toolkit.JewelryDesignAtlas, q) },
            onOpenHistory = { q -> onOpenTool(Toolkit.JewelryHistory, q) },
            onOpenDictionary = { term -> onOpenTool(Toolkit.Glossary, term) },
            onOpenCalibrated = { q -> onOpenTool(Toolkit.Calibrated, q) },
        )
        Toolkit.HelpCenter -> HelpCenterScreen(
            initialQuery = value,
            showPracticalExamples = preferences.practicalExamplesEnabled,
            onOpenTool = onOpenTool,
            onOpenTestingAssistant = { onOpenTool(Toolkit.TestingAssistant, "") },
        )
        Toolkit.TestingAssistant -> TestingAssistantScreen(
            isPrivateEdition = isPrivateEdition,
            onOpenTool = onOpenTool,
        )
        Toolkit.Formula -> FormulaTool(value)
        Toolkit.Units -> ConverterTool()
        Toolkit.Index -> OpticalLookup(repository, value, onOpenMineral)
        Toolkit.Compare -> ComparisonTool(repository, comparison, onAddComparison, onRemoveComparison, onOpenMineral)
        Toolkit.Mohs -> MohsTool(repository, onOpenMineral)
        Toolkit.Elements -> PeriodicTool(repository, onOpenMineral)
        Toolkit.Crystals -> CrystalTool(repository, onOpenMineral)
        Toolkit.Optics -> DictionaryScreen(repository, personal, value, true, onOpenMineral)
        Toolkit.Glossary -> DictionaryScreen(repository, personal, value, false, onOpenMineral)
        null -> Unit
    }
}

@Composable
private fun Settings(
    preferences: AtlasPreferences,
    personal: PreferencesRepository,
    onAbout: () -> Unit,
    onBetaFeedback: () -> Unit,
    onReplayIntro: () -> Unit,
    onOpenHelpCenter: () -> Unit,
    onOpenWhatsNew: () -> Unit,
    onOpenTestingAssistant: () -> Unit,
    onOpenDealerProfile: () -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Appearance", style = MaterialTheme.typography.titleMedium) }
        AtlasTheme.entries.forEach { theme ->
            item {
                ListItem(
                    headlineContent = { Text(theme.label) },
                    modifier = Modifier.selectable(
                        selected = preferences.theme == theme,
                        role = Role.RadioButton,
                        onClick = { personal.update { it.copy(theme = theme) } },
                    ),
                    leadingContent = { RadioButton(selected = preferences.theme == theme, onClick = null) },
                )
            }
        }
        if (Build.VERSION.SDK_INT >= 31) item {
            ListItem(
                headlineContent = { Text("Dynamic colors") },
                supportingContent = { Text("Use the device wallpaper palette") },
                trailingContent = {
                    Switch(
                        checked = preferences.dynamicColors,
                        onCheckedChange = { enabled -> personal.update { it.copy(dynamicColors = enabled) } },
                    )
                },
            )
        }
        item { Text("Workspace Role (Search Prioritization)", style = MaterialTheme.typography.titleMedium) }
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Soft-prioritizes matching tools to the top of search results with an \"Other Categories\" divider below. Never hides or locks out any tool.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ResponsiveChipFlow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                        UserRole.entries.forEach { role ->
                            FilterChip(
                                selected = preferences.activeRole == role,
                                onClick = { personal.update { it.copy(activeRole = role) } },
                                label = { NoWrapLabel(role.label) },
                            )
                        }
                    }
                    Text(
                        preferences.activeRole.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        item { Text("Discover homepage", style = MaterialTheme.typography.titleMedium) }
        item {
            ListItem(
                headlineContent = { Text("Show Pinned Tools on Discover") },
                supportingContent = { Text("Display your customizable direct tool shortcuts on the Discover homepage") },
                trailingContent = {
                    Switch(
                        checked = preferences.showHomePinnedTools,
                        onCheckedChange = { enabled -> personal.update { it.copy(showHomePinnedTools = enabled) } },
                    )
                },
            )
        }
        if (preferences.showHomePinnedTools) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pinned Tools layout", style = MaterialTheme.typography.labelLarge)
                    ResponsiveChipFlow {
                        HomePinnedLayoutMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.homePinnedLayoutMode == mode,
                                onClick = { personal.update { it.copy(homePinnedLayoutMode = mode) } },
                                label = { NoWrapLabel(mode.label) },
                            )
                        }
                    }
                    ResponsiveActionRow {
                        OutlinedButton(
                            onClick = { personal.update { it.withResetHomePinsToDefault() } },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { NoWrapLabel("Reset to Default Pins") }
                    }
                }
            }
        }
        item { Text("Mineralogy layout", style = MaterialTheme.typography.titleMedium) }
        item {
            ResponsiveChipFlow {
                BrowseLayout.entries.forEach { layout ->
                    FilterChip(
                        selected = preferences.layout == layout,
                        onClick = { personal.update { it.copy(layout = layout) } },
                        label = { NoWrapLabel(layout.label) },
                    )
                }
            }
        }
        if (preferences.searches.isNotEmpty()) item {
            TextButton(onClick = { personal.update { it.copy(searches = emptyList()) } }) { Text("Clear search history") }
        }
        item {
            FontAndAccessibilitySettingsCard(preferences = preferences, personal = personal)
        }
        item {
            HelpAndGuidanceSettingsSection(
                preferences = preferences,
                personal = personal,
                onReplayIntro = onReplayIntro,
                onOpenHelpCenter = onOpenHelpCenter,
                onOpenWhatsNew = onOpenWhatsNew,
            )
        }
        item {
            OutlinedCard(onClick = onOpenDealerProfile, modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text("Dealer Profile & AML Blank PDF Forms") },
                    supportingContent = { Text("Configure your own business header & generate 4 blank zero-PII compliance PDFs offline") },
                    leadingContent = { Icon(Icons.Filled.Info, contentDescription = null) },
                )
            }
        }
        item {
            SettingsOfflineBackupCard()
        }
        if (BuildConfig.ENABLE_GITHUB_UPDATER) {
            item {
                AppUpdateCheckerSettingsCard()
            }
        }
        item {
            OutlinedCard(onClick = onOpenTestingAssistant, modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text("In-App Testing Assistant") },
                    supportingContent = { Text("14-category physical-device checklist (${TestingRegistry.allCases.size} cases) & TXT/CSV/JSON/PDF export") },
                    leadingContent = { Icon(Icons.Filled.Info, contentDescription = null) },
                )
            }
        }
        item {
            OutlinedCard(onClick = onBetaFeedback, modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text("Beta Testing, Community & Feedback") },
                    supportingContent = { Text("Report bugs, scientific corrections, join Telegram community or suggest features") },
                    leadingContent = { Icon(Icons.Filled.Info, contentDescription = null) },
                )
            }
        }
        item {
            OutlinedCard(onClick = onAbout, modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text("About MineralAtlas & Creator") },
                    supportingContent = { Text("Farshid Roshanravan · Telegram, GitHub, optional Ko-fi support & licenses") },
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
                "Scoped offline backup: exports or restores your Examination Workbench dossiers and Saved Inclusion Plots locally as JSON. Favorites, pins, history, and preferences persist across upgrades on the same signing key; linked external photo URIs may need re-attachment on a different device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ResponsiveActionRow {
                OutlinedButton(
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = {
                        val dossiers = ExaminationWorkbenchStore.loadDossiers(context)
                        val file = ExaminationWorkbenchExporter.exportJsonBackup(context, dossiers)
                        ExaminationWorkbenchExporter.shareFile(context, file, "application/json", "MineralAtlas Dossiers Backup")
                        backupNote = "Exported ${dossiers.size} dossier(s) to ${file.name}."
                    },
                ) { NoWrapLabel("Backup Dossiers") }
                OutlinedButton(
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = {
                        importKind = "dossiers"
                        importLauncher.launch(arrayOf("application/json", "text/*"))
                    },
                ) { NoWrapLabel("Restore Dossiers") }
                OutlinedButton(
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = {
                        val plots = InclusionPlotterStore.loadSavedPlots(context)
                        val dir = java.io.File(context.cacheDir, "plot_exports").apply { mkdirs() }
                        val file = java.io.File(dir, "mineralatlas_plots_backup_${System.currentTimeMillis()}.json")
                        file.writeText(InclusionPlotterStore.serializePlotsJson(plots), Charsets.UTF_8)
                        InclusionPlotterExporter.shareExportedFile(context, file, "application/json", "MineralAtlas Inclusion Plots Backup")
                        backupNote = "Exported ${plots.size} inclusion plot(s) to ${file.name}."
                    },
                ) { NoWrapLabel("Backup Plots") }
                OutlinedButton(
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = {
                        importKind = "plots"
                        importLauncher.launch(arrayOf("application/json", "text/*"))
                    },
                ) { NoWrapLabel("Restore Plots") }
            }
            if (backupNote != null) {
                Text(backupNote.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
