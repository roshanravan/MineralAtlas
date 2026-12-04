package com.roshanravan.mineralatlas

import android.os.Bundle
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = ScienceRepository(applicationContext)
        setContent {
            val colors = if (isSystemInDarkTheme()) {
                darkColorScheme(primary = Color(0xFF92D8C2), background = Color(0xFF101917),
                    surface = Color(0xFF101917), primaryContainer = Color(0xFF174C40))
            } else {
                lightColorScheme(primary = Color(0xFF146B56), background = Color(0xFFF6FAF7),
                    surface = Color(0xFFF6FAF7), primaryContainer = Color(0xFFB9EFDC))
            }
            MaterialTheme(colorScheme = colors) { Atlas(repository) }
        }
    }
}

private enum class Destination(val label: String, val icon: ImageVector) {
    Discover("Discover", Icons.Filled.Home),
    Explore("Explore", Icons.Filled.Search),
    Identify("Identify", Icons.Filled.Info),
    Tools("Tools", Icons.Filled.Build),
    Collection("Collection", Icons.Filled.Favorite)
}

private const val ABOUT = "about"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Atlas(repository: ScienceRepository) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: Destination.Discover.name
    fun goTo(destination: Destination) {
        nav.navigate(destination.name) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (route == ABOUT) "About" else "MineralAtlas") },
                navigationIcon = {
                    if (route == ABOUT) TextButton(onClick = { nav.popBackStack() }) { Text("Back") }
                },
                actions = {
                    if (route != ABOUT) IconButton(onClick = { nav.navigate(ABOUT) { launchSingleTop = true } }) {
                        Icon(Icons.Filled.Info, contentDescription = "About MineralAtlas")
                    }
                }
            )
        },
        bottomBar = {
            if (route != ABOUT) NavigationBar {
                Destination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = route == destination.name,
                        onClick = { goTo(destination) },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(nav, startDestination = Destination.Discover.name, modifier = Modifier.padding(padding)) {
            composable(Destination.Discover.name) { Discover { goTo(Destination.Explore) } }
            composable(Destination.Explore.name) { Explore(repository) }
            composable(Destination.Identify.name) {
                Milestone("Identify", "Property-based mineral identification is planned for v0.3.")
            }
            composable(Destination.Tools.name) {
                Milestone("Scientific tools", "The periodic table, Mohs scale and scientific calculators are planned for v0.5.")
            }
            composable(Destination.Collection.name) {
                Milestone("Collection", "Personal specimen records and the field notebook are planned for v0.6.")
            }
            composable(ABOUT) {
                Milestone("Mineralogy & Gemology Reference",
                    "MineralAtlas v0.1.0\n\nCreator and Scientific Direction\nFarshid Roshanravan, Gemologist\n\nMineralAtlas is the modern successor to Pocket Minerals, originally developed around 2009.")
            }
        }
    }
}

@Composable
private fun Discover(onExplore: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Discover. Identify. Understand.", style = MaterialTheme.typography.headlineLarge)
                    Text("Mineralogy & Gemology Reference", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onExplore) { Text("Explore minerals") }
                }
            }
        }
    }
}

@Composable
private fun Milestone(title: String, body: String) {
    LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text(title, style = MaterialTheme.typography.headlineMedium) }
        item { Text(body, style = MaterialTheme.typography.bodyLarge) }
    }
}

private sealed interface ExploreState {
    data object Loading : ExploreState
    data object Unavailable : ExploreState
    data object Failed : ExploreState
    data class Results(val minerals: List<MineralSummary>) : ExploreState
}

@Composable
private fun Explore(repository: ScienceRepository) {
    var query by rememberSaveable { mutableStateOf("") }
    var state by remember { mutableStateOf<ExploreState>(ExploreState.Loading) }
    LaunchedEffect(query, repository) {
        state = ExploreState.Loading
        if (query.isNotBlank()) delay(180)
        state = try {
            repository.browse(query)?.let(ExploreState::Results) ?: ExploreState.Unavailable
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            ExploreState.Failed
        }
    }
    LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Explore minerals", style = MaterialTheme.typography.headlineMedium) }
        if (state != ExploreState.Unavailable) item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Name, formula or variety") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        when (val current = state) {
            ExploreState.Loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            ExploreState.Unavailable -> item { Text("This build has no scientific database. A private build can include the local Pocket Minerals reference.") }
            ExploreState.Failed -> item { Text("Unable to read the scientific database.") }
            is ExploreState.Results -> {
                if (current.minerals.isEmpty()) item { Text("No minerals found.") }
                if (current.minerals.size == 100) item { Text("Showing the first 100 results. Search to narrow the list.") }
                items(current.minerals, key = { it.id }) { mineral ->
                    ListItem(
                        headlineContent = { Text(mineral.name) },
                        supportingContent = mineral.formula?.let { formula -> { Text(formula) } },
                        leadingContent = { MineralThumbnail(repository, mineral) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MineralThumbnail(repository: ScienceRepository, mineral: MineralSummary) {
    val id = mineral.thumbnailId
    val bitmap by produceState<Bitmap?>(null, id, repository) {
        value = id?.let { repository.thumbnail(it) }
    }
    val photo = bitmap
    if (photo != null) {
        Image(photo.asImageBitmap(), contentDescription = "Photograph of ${mineral.name}",
            modifier = Modifier.size(56.dp))
    } else {
        Icon(Icons.Filled.Info, contentDescription = "Photo unavailable",
            modifier = Modifier.padding(16.dp).size(24.dp))
    }
}
