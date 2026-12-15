package com.roshanravan.mineralatlas

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

private sealed interface ProfileState {
    data object Loading : ProfileState
    data object Missing : ProfileState
    data object Failed : ProfileState
    data class Ready(val value: MineralProfile) : ProfileState
}

@Composable
private fun rememberProfile(repository: ScienceRepository, id: Long): ProfileState {
    val state by produceState<ProfileState>(ProfileState.Loading, repository, id) {
        value = try {
            repository.profile(id)?.let(ProfileState::Ready) ?: ProfileState.Missing
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            ProfileState.Failed
        }
    }
    return state
}

@Composable
internal fun ProfileScreen(
    repository: ScienceRepository, id: Long, favorite: Boolean,
    onTitle: (String) -> Unit, onFavorite: () -> Unit, onPhoto: (Int) -> Unit, onVariety: (Long) -> Unit,
    onCompare: () -> Unit, onFormula: (String) -> Unit, onReference: (String) -> Unit,
    onOpenGemstoneProfile: (String) -> Unit = {},
) {
    when (val state = rememberProfile(repository, id)) {
        ProfileState.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
        ProfileState.Missing -> InlineMessage("Mineral profile unavailable.")
        ProfileState.Failed -> InlineMessage("Unable to load the mineral profile.")
        is ProfileState.Ready -> {
            SideEffect { onTitle(state.value.mineral.name) }
            ProfileContent(repository, state.value, favorite, onFavorite, onPhoto, onVariety, onCompare, onFormula, onReference, onOpenGemstoneProfile)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileContent(
    repository: ScienceRepository, profile: MineralProfile, favorite: Boolean,
    onFavorite: () -> Unit, onPhoto: (Int) -> Unit, onVariety: (Long) -> Unit,
    onCompare: () -> Unit, onFormula: (String) -> Unit, onReference: (String) -> Unit,
    onOpenGemstoneProfile: (String) -> Unit,
) {
    val context = LocalContext.current
    val mineral = profile.mineral
    val gemDataset = remember(context) { GemstoneEncyclopediaStore.loadDataset(context) }
    val relatedGemstones = remember(mineral.name, gemDataset) {
        GemMineralRelationshipRegistry.relatedGemstonesForMineral(mineral.name, gemDataset)
    }
    val dictionaryLinks by produceState(emptyList<DictionaryHit>(), repository, mineral.name) {
        value = repository.dictionary.forProfile(mineral.name)
    }
    LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    mineral.formula?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                }
                IconButton(onClick = onFavorite) {
                    Icon(if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        if (favorite) "Remove from favorites" else "Add to favorites")
                }
            }
        }
        item {
            if (dictionaryLinks.isNotEmpty()) ExpandableSection("Dictionary entries") {
                dictionaryLinks.forEach { DictionaryEntryLink(it) }
            }
            TextButton(onClick = onCompare) { Text("Compare mineral") }
            profile.referenceIds.forEach { reference ->
                val entity = repository.foundation.entities.getValue(reference)
                TextButton(onClick = { onReference(reference) }) { Text("${entity.name} · sourced evidence") }
            }
            profile.sourceFormula?.takeIf(String::isNotBlank)?.let { formula ->
                TextButton(onClick = { onFormula(formula) }) { Text("Open formula in calculator") }
                CopyValue(formula, "Copy chemical formula")
            }
        }
        item {
            val primary = profile.photos.firstOrNull()
            val image = rememberPhotograph(repository, primary?.id)
            val open = if (primary != null) Modifier.clickable(onClickLabel = "Open full-screen photograph") { onPhoto(0) }
                else Modifier
            Box(Modifier.fillMaxWidth().height(192.dp).background(MaterialTheme.colorScheme.surfaceContainer)
                .then(open), contentAlignment = Alignment.Center) {
                if (image == null) PhotoPlaceholder()
                else NativePhoto(image, mineral.name, Modifier.fillMaxSize())
            }
            primary?.attribution?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
        if (profile.photos.size > 1) item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(profile.photos, key = { _, photo -> photo.id }) { page, photo ->
                    Thumbnail(repository, mineral.copy(thumbnailId = photo.id),
                        Modifier.size(72.dp).clickable(onClickLabel = "Open photograph ${page + 1}") { onPhoto(page) })
                }
            }
        }
        if (relatedGemstones.isNotEmpty()) item(key = "related_gemstone_profiles") {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Related Gemstone Profiles (${relatedGemstones.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    ResponsiveChipFlow(horizontalSpacing = 8.dp, verticalSpacing = 6.dp) {
                        relatedGemstones.forEach { rel ->
                            ElevatedAssistChip(
                                onClick = { onOpenGemstoneProfile(rel.gem.id) },
                                label = { NoWrapLabel(rel.gem.name) },
                            )
                        }
                    }
                }
            }
        }
        if (profile.keyProperties.isNotEmpty()) item {
            Text("Diagnostic properties", style = MaterialTheme.typography.titleMedium)
            profile.keyProperties.forEach { Property(it) }
        }
        for (section in profile.sections) {
            if (section.title == "Geological occurrence") item(key = "aliases") {
                ExpandableSection("Varieties and synonyms") {
                    if (profile.aliases.isEmpty()) Text("No entries in this dataset.")
                    profile.aliases.forEach { alias ->
                        ListItem(headlineContent = { Text(alias.name) },
                            supportingContent = { Text(alias.displayKind) },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            modifier = Modifier.clickable(onClickLabel = "Open ${alias.name}") { onVariety(alias.id) })
                    }
                }
            }
            item(key = section.title) {
                ExpandableSection(section.title) {
                    if (section.fields.isEmpty()) Text("No entries in this dataset.")
                    section.fields.forEach { Property(it) }
                }
            }
        }
        item(key = "sources_and_references") {
            val profileRefs = buildList {
                add(SourceReferenceDetail(
                    title = "Pocket Minerals Reference Catalog",
                    applicabilityNotes = "Offline curated mineralogical properties and historical nomenclature.",
                ))
                profile.sections.flatMap { it.fields }
                    .filter { it.label.contains("reference", ignoreCase = true) }
                    .forEach { add(parseSourceReference(it.value)) }
                profile.referenceIds.forEach { refId ->
                    repository.foundation.forEntity(refId).mapNotNull { repository.foundation.sources[it.source] }.distinct().forEach { src ->
                        add(SourceReferenceDetail(
                            title = formatCleanSourceLabel(src.edition),
                            authorOrInstitution = src.issuer,
                            pageOrChart = src.locator.takeIf(String::isNotBlank),
                        ))
                    }
                }
                profile.photos.mapNotNull { it.attribution?.takeIf(String::isNotBlank) }.distinct().forEach { attr ->
                    add(SourceReferenceDetail(title = "Specimen Photograph Attribution", applicabilityNotes = formatCleanSourceLabel(attr)))
                }
            }
            Box(Modifier.padding(top = 8.dp)) {
                SourceAttributionLine(profileRefs)
            }
        }
    }
}

@Composable
private fun Property(field: ScientificField) {
    DictionaryLink(field.label)
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(field.label, modifier = Modifier.weight(.42f),
            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(field.value, modifier = Modifier.weight(.58f), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun ExpandableSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    Column {
        ListItem(headlineContent = { Text(title, style = MaterialTheme.typography.titleSmall) },
            trailingContent = { Text(if (expanded) "−" else "+", style = MaterialTheme.typography.titleMedium) },
            modifier = Modifier.clickable(onClickLabel = if (expanded) "Collapse $title" else "Expand $title") {
                expanded = !expanded
            })
        if (expanded) Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), content = content)
        HorizontalDivider()
    }
}

@Composable
internal fun VarietyScreen(repository: ScienceRepository, id: Long, varietyId: Long, onMineral: () -> Unit) {
    when (val state = rememberProfile(repository, id)) {
        ProfileState.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
        ProfileState.Failed, ProfileState.Missing -> InlineMessage("Variety unavailable.")
        is ProfileState.Ready -> {
            val alias = state.value.aliases.firstOrNull { it.id == varietyId }
            if (alias == null) InlineMessage("Variety unavailable.")
            else Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(alias.name, style = MaterialTheme.typography.headlineSmall)
                Text(alias.displayKind)
                alias.officialName?.let { Text("Name recorded in the historical source · $it") }
                OutlinedButton(onClick = onMineral) { Text("View ${state.value.mineral.name}") }
            }
        }
    }
}

@Composable
internal fun PhotoViewer(repository: ScienceRepository, id: Long, start: Int, onBack: () -> Unit) {
    val state = rememberProfile(repository, id)
    val profile = (state as? ProfileState.Ready)?.value
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White) }
            Text(profile?.mineral?.name ?: "Photograph", color = Color.White, maxLines = 1,
                overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
        }
        if (profile != null && profile.photos.isNotEmpty()) {
            val photos = profile.photos
            val pager = rememberPagerState(initialPage = start.coerceIn(photos.indices)) { photos.size }
            var zoomedPage by remember { mutableIntStateOf(-1) }
            HorizontalPager(state = pager, userScrollEnabled = zoomedPage != pager.currentPage,
                modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                val image = rememberPhotograph(repository, photos[page].id)
                if (image == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    PhotoPlaceholder(Color.White)
                } else ZoomablePhoto(image, profile.mineral.name) { zoomed ->
                    if (zoomed) zoomedPage = page else if (zoomedPage == page) zoomedPage = -1
                }
            }
            val photo = photos[pager.currentPage]
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${pager.currentPage + 1} / ${photos.size}", color = Color.White)
                Text(photo.attribution ?: "Photograph attribution unavailable",
                    color = Color.White, style = MaterialTheme.typography.bodySmall)
            }
        } else Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (state == ProfileState.Loading) CircularProgressIndicator(color = Color.White)
            else PhotoPlaceholder(Color.White)
        }
    }
}

@Composable
private fun rememberPhotograph(repository: ScienceRepository, id: String?): Bitmap? {
    val image by produceState<Bitmap?>(null, id, repository) {
        value = id?.let { repository.photograph(it) }
    }
    return image
}

@Composable
private fun PhotoPlaceholder(color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CrystalPlaceholder(Modifier.size(64.dp))
        Text("Photo unavailable", color = color)
    }
}

@Composable
private fun NativePhoto(image: Bitmap, name: String, modifier: Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val fit = minOf(1f, maxWidthPx / image.width, maxHeightPx / image.height)
        Image(image.asImageBitmap(), "Photograph of $name", contentScale = ContentScale.Fit,
            modifier = Modifier.size(with(density) { (image.width * fit).toDp() },
                with(density) { (image.height * fit).toDp() }))
    }
}

@Composable
private fun ZoomablePhoto(image: Bitmap, name: String, onZoom: (Boolean) -> Unit) {
    var scale by remember(image) { mutableFloatStateOf(1f) }
    var offset by remember(image) { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val width = with(density) { maxWidth.toPx() }
        val height = with(density) { maxHeight.toPx() }
        val fit = photoFitScale(width, height, image.width, image.height)
        val photoWidth = image.width * fit
        val photoHeight = image.height * fit
        val transform = rememberTransformableState { zoom, pan, _ ->
            scale = (scale * zoom).coerceIn(1f, 4f)
            val maxX = ((photoWidth * scale - width) / 2f).coerceAtLeast(0f)
            val maxY = ((photoHeight * scale - height) / 2f).coerceAtLeast(0f)
            offset = Offset((offset.x + pan.x).coerceIn(-maxX, maxX), (offset.y + pan.y).coerceIn(-maxY, maxY))
            onZoom(scale > 1f)
        }
        Box(Modifier.fillMaxSize().transformable(state = transform, canPan = { scale > 1f })
            .pointerInput(image) {
                detectTapGestures(onDoubleTap = {
                    scale = if (scale > 1f) 1f else 2.5f
                    offset = Offset.Zero
                    onZoom(scale > 1f)
                })
            }, contentAlignment = Alignment.Center) {
            Image(image.asImageBitmap(), "Photograph of $name", contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.Medium,
                modifier = Modifier.size(with(density) { photoWidth.toDp() }, with(density) { photoHeight.toDp() })
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    })
        }
    }
}

internal fun photoFitScale(width: Float, height: Float, photoWidth: Int, photoHeight: Int): Float =
    minOf(width / photoWidth, height / photoHeight)
