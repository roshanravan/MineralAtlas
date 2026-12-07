package com.roshanravan.mineralatlas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal enum class PinSurface(val defaults: List<Toolkit>) {
    Gemology(listOf(Toolkit.Carats, Toolkit.Gravity)),
    Jewelry(listOf(Toolkit.PreciousMetalsLab, Toolkit.JewelryDesignAtlas)),
    Tools(listOf(Toolkit.Birefringence, Toolkit.Units))
}

internal fun normalizePins(ids: List<String>): List<Toolkit> =
    ids.mapNotNull { id -> Toolkit.entries.firstOrNull { it.name == id } }.distinct()

internal fun List<Toolkit>.movePin(tool: Toolkit, delta: Int): List<Toolkit> {
    val from = indexOf(tool)
    val to = from + delta
    return if (from < 0 || to !in indices) this else toMutableList().apply { add(to, removeAt(from)) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PinnedTools(surface: PinSurface, pins: List<Toolkit>, onChange: (List<Toolkit>) -> Unit, open: (Toolkit) -> Unit) {
    var manage by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Pinned Tools", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleSmall)
        TextButton(onClick = { manage = true }) { Text("Manage Pinned Tools") }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        pins.forEach { tool -> AssistChip(onClick = { open(tool) }, label = { Text(tool.label) }) }
    }
    if (manage) AlertDialog(onDismissRequest = { manage = false }, title = { Text("Pinned tools · ${surface.name}") },
        text = {
            LazyColumn(Modifier.heightIn(max = 440.dp)) {
                items(pins + Toolkit.entries.filterNot { it in pins }, key = { it.name }) { tool ->
                    val index = pins.indexOf(tool)
                    Column {
                        Text(tool.label, style = MaterialTheme.typography.labelLarge)
                        Row {
                            TextButton(onClick = { onChange(if (index >= 0) pins - tool else pins + tool) }) {
                                Text(if (index >= 0) "Unpin" else "Pin")
                            }
                            if (index >= 0) {
                                TextButton(enabled = index > 0, onClick = { onChange(pins.movePin(tool, -1)) }) { Text("Move up") }
                                TextButton(enabled = index < pins.lastIndex, onClick = { onChange(pins.movePin(tool, 1)) }) { Text("Move down") }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = { onChange(surface.defaults) }) { Text("Restore defaults") } },
        confirmButton = { TextButton(onClick = { manage = false }) { Text("Done") } })
}
