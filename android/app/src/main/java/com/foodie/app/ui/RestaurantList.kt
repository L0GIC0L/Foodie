package com.foodie.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import com.foodie.app.data.Card
import com.foodie.app.ui.theme.FoodieTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantList(
    cards: List<Card>,
    selectedId: String?,
    onOpen: (Card) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Foodie") },
                actions = {
                    IconButton(onClick = onAdd) { Icon(Icons.Filled.Add, contentDescription = "Add restaurant") }
                },
            )
        },
    ) { padding ->
        if (cards.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("No restaurants yet", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Add the places you order from. Their ordering and rewards sites open right here in the app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
                Button(onClick = onAdd) { Text("Add a restaurant") }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(cards, key = { it.id }) { card ->
                    RestaurantCard(card, selected = card.id == selectedId, onClick = { onOpen(card) })
                }
            }
        }
    }
}

@Composable
private fun RestaurantCard(card: Card, selected: Boolean, onClick: () -> Unit) {
    val text = pointsText(card.points, card.goal)
    val hasGoal = (card.goal.trim().toLongOrNull() ?: 0L) > 0L
    ElevatedCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = if (selected) {
            CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        } else {
            CardDefaults.elevatedCardColors()
        },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(card.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (text.isNotEmpty()) {
                    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (hasGoal) {
                LinearProgressIndicator(
                    progress = { progressFraction(card.points, card.goal) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (card.warn.isNotBlank()) {
                Text(card.warn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            if (card.notes.isNotBlank()) {
                Text(card.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@PreviewScreenSizes
@Composable
private fun RestaurantListPreview() {
    FoodieTheme {
        RestaurantList(
            cards = listOf(
                Card("a", "Chipotle", "https://www.chipotle.com", points = "1200", goal = "1500", notes = "Free guac"),
                Card("b", "Dairy Queen", "https://www.dairyqueen.com", warn = "Rewards are mostly in their app."),
            ),
            selectedId = "a",
            onOpen = {},
            onAdd = {},
        )
    }
}
