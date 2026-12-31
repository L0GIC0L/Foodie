package com.foodie.app.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.foodie.app.data.PRESETS
import com.foodie.app.data.Preset
import com.foodie.app.ui.expressive.Badge
import com.foodie.app.ui.expressive.ShapeBadge
import com.foodie.app.ui.expressive.arriving
import com.foodie.app.ui.expressive.pressedStackShape
import com.foodie.app.ui.expressive.stackShape
import com.foodie.app.ui.theme.corner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRestaurantSheet(
    existingNames: Set<String>,
    onPreset: (Preset) -> Unit,
    onCustom: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val added = remember(existingNames) { existingNames.map { it.lowercase() }.toSet() }
    val shown = PRESETS.filter { it.name.contains(query.trim(), ignoreCase = true) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Add a restaurant", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
            SearchField(query) { query = it }
            LazyColumn(
                Modifier.clip(stackShape(0, 1)),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                item(key = "own") { OwnRow(Modifier.animateItem().arriving(0).padding(bottom = 10.dp), onCustom) }
                itemsIndexed(shown, key = { _, p -> p.name }) { i, p ->
                    PresetRow(p, i, shown.size, p.name.lowercase() in added, Modifier.animateItem().arriving(i + 1)) { onPreset(p) }
                }
                if (shown.isEmpty()) item(key = "none") {
                    Text(
                        "Not on the list. Add it yourself with its website.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.animateItem().padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun SearchField(query: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    val none = Color.Transparent
    TextField(
        value = query,
        onValueChange = onChange,
        placeholder = { Text("Search restaurants") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = if (query.isEmpty()) null else {
            { IconButton(onClick = { onChange("") }) { Icon(Icons.Filled.Close, contentDescription = "Clear search") } }
        },
        singleLine = true,
        shape = corner(28.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = none,
            unfocusedIndicatorColor = none,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun OwnRow(modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = stackShape(0, 1),
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            ShapeBadge(Icons.Filled.Add, Badge.COOKIE, scheme.primary, scheme.onPrimary, active = pressed)
            Column(Modifier.padding(start = 14.dp)) {
                Text("Add your own", style = MaterialTheme.typography.titleMedium)
                Text("Any place with a website", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** A known restaurant in the stack; one that is already on the list only says so. */
@Composable
private fun PresetRow(preset: Preset, index: Int, count: Int, added: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Surface(
        onClick = onClick,
        enabled = !added,
        interactionSource = interaction,
        shape = pressedStackShape(index, count, pressed),
        color = scheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                preset.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (added) scheme.onSurfaceVariant else scheme.onSurface,
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            )
            if (added) Text("Added", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant, modifier = Modifier.padding(end = 8.dp))
            Icon(if (added) Icons.Filled.Check else Icons.Filled.Add, contentDescription = null, tint = if (added) scheme.onSurfaceVariant else scheme.primary)
        }
    }
}
