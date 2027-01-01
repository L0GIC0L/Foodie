package com.foodie.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Loyalty
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import com.foodie.app.data.Card
import com.foodie.app.data.CardSort
import com.foodie.app.data.arranged
import com.foodie.app.data.couponText
import com.foodie.app.data.expiryText
import com.foodie.app.data.inOrder
import com.foodie.app.data.isOver
import com.foodie.app.data.isSoon
import com.foodie.app.data.lastDay
import com.foodie.app.data.runsOutSoon
import com.foodie.app.ui.components.roomForLargeTitle
import com.foodie.app.ui.expressive.Badge
import com.foodie.app.ui.expressive.ShapeBadge
import com.foodie.app.ui.expressive.arriving
import com.foodie.app.ui.expressive.pressedStackShape
import com.foodie.app.ui.theme.FoodieTheme
import com.foodie.app.ui.theme.corner
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RestaurantList(
    cards: List<Card>,
    selectedId: String?,
    onOpen: (Card) -> Unit,
    onAdd: () -> Unit,
    actions: CardActions = CardActions(),
    modifier: Modifier = Modifier,
    /** Null while no price was noted. */
    onSpending: (() -> Unit)? = null,
    sort: CardSort = CardSort.NAME,
    onSort: (CardSort) -> Unit = {},
    /** Shown above the restaurants. */
    note: (@Composable () -> Unit)? = null,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val long = cards.size >= LONG
    val shown = remember(cards, sort, query, long) { arranged(cards, sort, if (long) query else "") }
    val large = roomForLargeTitle()
    val behavior = if (large) TopAppBarDefaults.exitUntilCollapsedScrollBehavior() else TopAppBarDefaults.pinnedScrollBehavior()
    val title: @Composable () -> Unit = { Text("Foodie", fontWeight = FontWeight.Bold) }
    val bar: @Composable RowScope.() -> Unit = {
        if (onSpending != null) IconButton(onClick = onSpending) { Icon(Icons.Rounded.Payments, contentDescription = "Spending") }
        if (cards.size > 1) SortMenu(sort, onSort)
        FilledTonalIconButton(onClick = onAdd, shapes = IconButtonDefaults.shapes()) { Icon(Icons.Filled.Add, contentDescription = "Add restaurant") }
    }
    Scaffold(
        modifier = modifier.nestedScroll(behavior.nestedScrollConnection),
        topBar = {
            if (large) MediumFlexibleTopAppBar(title, actions = bar, scrollBehavior = behavior) else TopAppBar(title, actions = bar, scrollBehavior = behavior)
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
                if (note != null) item(key = "note") { Box(Modifier.animateItem().padding(bottom = 10.dp)) { note() } }
                if (long) item(key = "search") { SearchField(query, Modifier.padding(bottom = 10.dp)) { query = it } }
                if (shown.isEmpty()) item(key = "none") { Text("Nothing found for “$query”.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp)) }
                itemsIndexed(shown, key = { _, card -> card.id }) { i, card ->
                    RestaurantCard(card, i, shown.size, selected = card.id == selectedId, actions, Modifier.animateItem().arriving(i)) { onOpen(card) }
                }
            }
        }
    }
}

/** Says [text] about the backup, with a way to make one now or to be left alone for a while. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BackupNote(text: String, onSave: () -> Unit, onLater: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = corner(24.dp), color = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Text(text, style = MaterialTheme.typography.bodyMedium)
            }
            Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onLater, shapes = ButtonDefaults.shapes()) { Text("Later") }
                Button(onClick = onSave, shapes = ButtonDefaults.shapes()) { Text("Back up") }
            }
        }
    }
}

/** From this many restaurants on the list has a search field. */
private const val LONG = 8

@Composable
private fun SortMenu(sort: CardSort, onSort: (CardSort) -> Unit) = Box {
    var open by rememberSaveable { mutableStateOf(false) }
    IconButton(onClick = { open = true }) { Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort by ${sort.label}") }
    DropdownMenu(open, onDismissRequest = { open = false }) {
        for (way in CardSort.entries) DropdownMenuItem(
            { Text(way.label) }, { open = false; onSort(way) },
            trailingIcon = if (way == sort) { { Icon(Icons.Rounded.Check, contentDescription = "Chosen") } } else null,
        )
    }
}

/** What can be done with a restaurant from the list. */
class CardActions(
    val code: (Card) -> Unit = {},
    val favorite: (Card) -> Unit = {},
    val points: (Card) -> Unit = {},
    val orders: (Card) -> Unit = {},
    val coupons: (Card) -> Unit = {},
    val edit: (Card) -> Unit = {},
)

/** A restaurant in the stack. Its badge changes shape while it is pressed or open. */
@Composable
private fun RestaurantCard(card: Card, index: Int, count: Int, selected: Boolean, actions: CardActions, modifier: Modifier, onClick: () -> Unit) {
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
        Row(Modifier.heightIn(min = 76.dp).padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            // A reward that is ready stands out, as does the restaurant that is open.
            ShapeBadge(
                if (ready) Icons.Rounded.Redeem else Icons.Rounded.Restaurant, Badge.COOKIE,
                if (ready || selected) scheme.primary else scheme.primaryContainer, if (ready || selected) scheme.onPrimary else scheme.onPrimaryContainer,
                active = pressed || selected,
            )
            Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(card.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f, fill = false))
                    if (card.favorite) Icon(Icons.Rounded.Star, contentDescription = "Favorite", tint = scheme.primary, modifier = Modifier.size(18.dp))
                }
                if (text.isNotEmpty()) Text(text, style = MaterialTheme.typography.bodyMedium, color = quiet)
                val today = LocalDate.now()
                expiryText(card, today)?.let {
                    val soon = runsOutSoon(card, today)
                    Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = if (soon) FontWeight.Bold else null, color = if (soon) scheme.error else quiet)
                }
                val coupons = card.coupons.filterNot { it.isOver(today) }.inOrder(today)
                coupons.firstOrNull()?.let {
                    val soon = isSoon(it.lastDay, today)
                    val more = if (coupons.size > 1) " · ${coupons.size - 1} more" else ""
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.LocalOffer, contentDescription = "Coupon", tint = if (soon) scheme.error else scheme.primary, modifier = Modifier.size(16.dp))
                        Text(couponText(it, today) + more, style = MaterialTheme.typography.bodyMedium, fontWeight = if (soon) FontWeight.Bold else null, color = if (soon) scheme.error else quiet)
                    }
                }
                if (hasGoal) {
                    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
                    val progress by animateFloatAsState(progressFraction(card.points, card.goal), spec, label = "points")
                    LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, trackColor = scheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth())
                }
                if (card.warn.isNotBlank()) Text(card.warn, style = MaterialTheme.typography.bodySmall, color = scheme.error)
                if (card.notes.isNotBlank()) Text(card.notes, style = MaterialTheme.typography.bodySmall, color = quiet)
            }
            if (card.member.isNotBlank()) IconButton(onClick = { actions.code(card) }) { Icon(Icons.Rounded.QrCode2, contentDescription = "Member code of ${card.name}") }
            CardMenu(card, actions)
        }
    }
}

@Composable
private fun CardMenu(card: Card, actions: CardActions) = Box {
    var open by rememberSaveable { mutableStateOf(false) }
    IconButton(onClick = { open = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = "More for ${card.name}") }
    DropdownMenu(open, onDismissRequest = { open = false }) {
        fun pick(action: (Card) -> Unit): () -> Unit = { open = false; action(card) }
        DropdownMenuItem({ Text(if (card.favorite) "Remove from favorites" else "Add to favorites") }, pick(actions.favorite), leadingIcon = { Icon(if (card.favorite) Icons.Rounded.StarBorder else Icons.Rounded.Star, contentDescription = null) })
        DropdownMenuItem({ Text("Update points") }, pick(actions.points), leadingIcon = { Icon(Icons.Rounded.Loyalty, contentDescription = null) })
        DropdownMenuItem({ Text("Coupons") }, pick(actions.coupons), leadingIcon = { Icon(Icons.Rounded.LocalOffer, contentDescription = null) })
        DropdownMenuItem({ Text("Orders") }, pick(actions.orders), leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null) })
        DropdownMenuItem({ Text("Edit") }, pick(actions.edit), leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) })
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
