package com.foodie.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.foodie.app.data.Card
import com.foodie.app.data.Order
import com.foodie.app.data.asText
import com.foodie.app.data.centsOf
import com.foodie.app.data.inMonth
import com.foodie.app.data.priceText
import com.foodie.app.data.spent
import com.foodie.app.data.withOrder
import com.foodie.app.ui.expressive.stackShape
import com.foodie.app.ui.theme.corner
import java.time.LocalDate

/** What was ordered at [card] and what it cost, with a field for today's order. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrdersSheet(card: Card, today: LocalDate, onChange: (Card.() -> Card) -> Unit, onDismiss: () -> Unit) {
    var what by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    val cents = centsOf(price)
    val wrong = price.isNotBlank() && cents == null
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = scheme.surface) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                Text("Orders at ${card.name}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (card.orders.isNotEmpty()) Text(
                    "${priceText(spent(inMonth(card.orders, today)))} this month · ${priceText(spent(card.orders))} in all",
                    style = MaterialTheme.typography.titleMedium, color = scheme.primary,
                )
            }
            OutlinedTextField(what, { what = it }, Modifier.fillMaxWidth(), label = { Text("What you ordered") }, shape = corner(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    price, { price = it }, Modifier.weight(1f), label = { Text("Price (optional)") }, singleLine = true, isError = wrong,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = corner(14.dp),
                )
                Button(
                    onClick = {
                        val order = Order(today.toString(), what.trim(), cents)
                        onChange { withOrder(order) }
                        what = ""
                        price = ""
                    },
                    enabled = what.isNotBlank() && !wrong, shapes = ButtonDefaults.shapes(),
                ) { Text("Add") }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                card.orders.forEachIndexed { i, order -> OrderRow(order, i, card.orders.size, onAgain = { onChange { withOrder(order.copy(day = today.toString())) } }, onRemove = { onChange { copy(orders = orders - order) } }) }
            }
        }
    }
}

@Composable
private fun OrderRow(order: Order, index: Int, count: Int, onAgain: () -> Unit, onRemove: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = stackShape(index, count), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(order.what, style = MaterialTheme.typography.titleMedium)
                val day = runCatching { LocalDate.parse(order.day).asText() }.getOrDefault(order.day)
                Text(listOfNotNull(day, order.cents?.let(::priceText)).joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
            IconButton(onClick = onAgain) { Icon(Icons.Rounded.Replay, contentDescription = "Ordered ${order.what} again today") }
            IconButton(onClick = onRemove) { Icon(Icons.Rounded.Close, contentDescription = "Remove ${order.what}") }
        }
    }
}
