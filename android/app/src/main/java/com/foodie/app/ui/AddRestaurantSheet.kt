package com.foodie.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.foodie.app.data.PRESETS
import com.foodie.app.data.Preset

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
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search restaurants") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(Modifier.padding(top = 8.dp)) {
                item {
                    ListItem(
                        headlineContent = { Text("Add your own") },
                        leadingContent = { Icon(Icons.Filled.Add, contentDescription = null) },
                        modifier = Modifier.clickable(onClick = onCustom),
                    )
                }
                items(shown, key = { it.name }) { p ->
                    val isAdded = p.name.lowercase() in added
                    ListItem(
                        headlineContent = { Text(p.name) },
                        trailingContent = {
                            if (isAdded) Text("Added", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        modifier = if (isAdded) Modifier else Modifier.clickable { onPreset(p) },
                    )
                }
            }
        }
    }
}
