package com.chromora.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.chromora.app.data.Filters

private data class SizeGroup(val name: String, val sizes: List<String>)
private val sizeGroups = listOf(
    SizeGroup("Portrait 9:16", listOf("720x1280", "900x1600", "1080x1920", "1440x2560", "2160x3840")),
    SizeGroup("Portrait 10:16", listOf("800x1280", "1000x1600", "1200x1920", "1600x2560", "2400x3840")),
    SizeGroup("Wide 16:9", listOf("1280x720", "1600x900", "1920x1080", "2560x1440", "3840x2160", "7680x4320")),
    SizeGroup("Wide 16:10", listOf("1280x800", "1600x1000", "1920x1200", "2560x1600", "3840x2400")),
    SizeGroup("Ultrawide", listOf("2560x1080", "3440x1440", "3840x1600")),
    SizeGroup("Standard 4:3", listOf("1280x960", "1600x1200", "1920x1440", "2560x1920", "3840x2880")),
    SizeGroup("Standard 5:4", listOf("1280x1024", "1600x1280", "1920x1536", "2560x2048", "3840x3072")),
    SizeGroup("Square 1:1", listOf("1080x1080", "1440x1440", "2160x2160"))
)

@Composable
internal fun ResolutionFilters(filters: Filters, onChange: (Filters) -> Unit) {
    var mode by rememberSaveable { mutableStateOf(if (filters.resolutions.isNotBlank()) "Exact" else if (filters.minimum.isNotBlank()) "At least" else "Any") }
    var group by rememberSaveable { mutableStateOf(sizeGroups.first().name) }
    var custom by rememberSaveable { mutableStateOf(false) }
    var width by rememberSaveable { mutableStateOf("") }
    var height by rememberSaveable { mutableStateOf("") }
    val selected = filters.resolutions.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    fun selectSize(value: String) {
        if (mode == "At least") onChange(filters.copy(minimum = if (filters.minimum == value) "" else value, resolutions = ""))
        else if (mode == "Exact") {
            val next = if (value in selected) selected - value else selected + value
            onChange(filters.copy(minimum = "", resolutions = next.joinToString(",")))
        }
    }
    Text("Choose a minimum size or match exact dimensions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("Any", "At least", "Exact").forEach { value ->
            FilterChip(selected = mode == value, onClick = {
                if (mode != value) {
                    mode = value
                    onChange(filters.copy(minimum = "", resolutions = ""))
                }
            }, label = { Text(if (value == "Exact") "Exactly" else value) })
        }
    }
    if (mode != "Any") {
        Text(if (mode == "At least") "Pick the smallest dimensions you will accept." else "Select one or more dimensions to match exactly.", style = MaterialTheme.typography.bodySmall)
        val current = if (mode == "At least") listOf(filters.minimum).filter { it.isNotBlank() } else selected.toList()
        if (current.isNotEmpty()) {
            Text("Selected sizes · tap a chip to remove", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                current.forEach { size -> FilterChip(selected = true, onClick = { selectSize(size) }, label = { Text(size.replace('x', '×')) }) }
            }
        }
        Text("Browse by shape", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            sizeGroups.forEach { option ->
                FilterChip(selected = group == option.name, onClick = { group = option.name }, label = { Text(option.name) })
            }
        }
        Text(sizeGroups.first { it.name == group }.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            sizeGroups.first { it.name == group }.sizes.forEach { size ->
                FilterChip(selected = if (mode == "At least") filters.minimum == size else size in selected,
                    onClick = { selectSize(size) }, label = { Text(size.replace('x', '×')) })
            }
        }
        TextButton(onClick = { custom = !custom }) { Text(if (custom) "Hide custom size" else "Enter custom size") }
        if (custom) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = width, onValueChange = { width = it.filter(Char::isDigit).take(6) }, label = { Text("Width") }, singleLine = true, shape = CircleShape, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                OutlinedTextField(value = height, onValueChange = { height = it.filter(Char::isDigit).take(6) }, label = { Text("Height") }, singleLine = true, shape = CircleShape, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
            }
            val valid = width.toIntOrNull()?.let { it > 0 } == true && height.toIntOrNull()?.let { it > 0 } == true
            TextButton(enabled = valid, onClick = {
                val size = "${width.toInt()}x${height.toInt()}"
                onChange(if (mode == "Exact") filters.copy(minimum = "", resolutions = (selected + size).joinToString(",")) else filters.copy(minimum = size, resolutions = ""))
                width = ""; height = ""
            }) { Text(if (mode == "Exact") "Add exact size" else "Set minimum size") }
        }
    }
}

@Composable
internal fun AspectRatioFilters(filters: Filters, onChange: (Filters) -> Unit) {
    val selectedRatios = filters.ratios.split(',').filter { it.isNotBlank() }.toSet()
    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text("Choose one or more ratios.", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        TextButton(enabled = selectedRatios.isNotEmpty(), onClick = { onChange(filters.copy(ratios = "")) }) {
            Text("Clear ratios")
        }
    }
    listOf("Portrait" to listOf("9x16", "10x16"), "Wide" to listOf("16x9", "16x10"),
        "Ultrawide" to listOf("21x9", "32x9", "48x9"), "Standard & square" to listOf("4x3", "5x4", "1x1")).forEach { (label, ratios) ->
        Text(label, style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ratios.forEach { value ->
                FilterChip(selected = value in selectedRatios, onClick = {
                    val next = if (value in selectedRatios) selectedRatios - value else selectedRatios + value
                    onChange(filters.copy(ratios = next.joinToString(",")))
                }, label = { Text(value.replace('x', ':')) })
            }
        }
    }
}
