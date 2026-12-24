package com.foodie.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import com.foodie.app.data.Card
import com.foodie.app.ui.components.roomForLargeTitle
import com.foodie.app.ui.expressive.Badge
import com.foodie.app.ui.expressive.ShapeBadge
import com.foodie.app.ui.expressive.arriving
import com.foodie.app.ui.expressive.pressedStackShape
import com.foodie.app.ui.theme.FoodieTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RestaurantList(
    cards: List<Card>,
    selectedId: String?,
    onOpen: (Card) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val large = roomForLargeTitle()
    val behavior = if (large) TopAppBarDefaults.exitUntilCollapsedScrollBehavior() else TopAppBarDefaults.pinnedScrollBehavior()
    val title: @Composable () -> Unit = { Text("Foodie", fontWeight = FontWeight.Bold) }
    val actions: @Composable RowScope.() -> Unit = {
        FilledTonalIconButton(onClick = onAdd, shapes = IconButtonDefaults.shapes()) { Icon(Icons.Filled.Add, contentDescription = "Add restaurant") }
    }
    Scaffold(
        modifier = modifier.nestedScroll(behavior.nestedScrollConnection),
        topBar = {
            if (large) MediumFlexibleTopAppBar(title, actions = actions, scrollBehavior = behavior) else TopAppBar(title, actions = actions, scrollBehavior = behavior)
        },
    ) { padding ->
        if (cards.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ShapeBadge(Icons.Rounded.Restaurant, Badge.PUFFY, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, size = 96.dp)
                Text("No restaurants yet", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Add the places you order from. Their ordering and rewards sites open right here in the app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = onAdd, shapes = ButtonDefaults.shapes()) { Text("Add a restaurant") }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(cards, key = { _, card -> card.id }) { i, card ->
                    RestaurantCard(card, i, cards.size, selected = card.id == selectedId, Modifier.animateItem().arriving(i)) { onOpen(card) }
                }
            }
        }
    }
}

/** A restaurant in the stack. Its badge changes shape while it is pressed or open. */
@Composable
private fun RestaurantCard(card: Card, index: Int, count: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val text = pointsText(card.points, card.goal)
    val hasGoal = (card.goal.trim().toLongOrNull() ?: 0L) > 0L
    val ready = hasGoal && progressFraction(card.points, card.goal) >= 1f
    val container by animateColorAsState(if (selected) scheme.secondaryContainer else scheme.surfaceContainer, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "card")
    val quiet = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = pressedStackShape(index, count, pressed),
        color = container,
        contentColor = if (selected) scheme.onSecondaryContainer else scheme.onSurface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.heightIn(min = 76.dp).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            // A reward that is ready stands out, as does the restaurant that is open.
            ShapeBadge(
                if (ready) Icons.Rounded.Redeem else Icons.Rounded.Restaurant, Badge.COOKIE,
                if (ready || selected) scheme.primary else scheme.primaryContainer, if (ready || selected) scheme.onPrimary else scheme.onPrimaryContainer,
                active = pressed || selected,
            )
            Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(card.name, style = MaterialTheme.typography.titleMedium)
                if (text.isNotEmpty()) Text(text, style = MaterialTheme.typography.bodyMedium, color = quiet)
                if (hasGoal) {
                    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
                    val progress by animateFloatAsState(progressFraction(card.points, card.goal), spec, label = "points")
                    LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, trackColor = scheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth())
                }
                if (card.warn.isNotBlank()) Text(card.warn, style = MaterialTheme.typography.bodySmall, color = scheme.error)
                if (card.notes.isNotBlank()) Text(card.notes, style = MaterialTheme.typography.bodySmall, color = quiet)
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
