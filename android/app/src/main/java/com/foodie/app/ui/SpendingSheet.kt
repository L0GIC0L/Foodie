package com.foodie.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.foodie.app.data.MonthSpending
import com.foodie.app.data.priceText
import com.foodie.app.ui.expressive.stackShape
import com.foodie.app.ui.theme.corner
import java.time.format.DateTimeFormatter

/** What all restaurants together cost in each month. The month that is tapped shows where. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpendingSheet(months: List<MonthSpending>, onDismiss: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(months.firstOrNull()?.month?.toString()) }
    val most = months.maxOfOrNull { it.cents }?.coerceAtLeast(1) ?: 1
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = scheme.surface) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Text("Spending", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("From the orders you noted with a price", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            LazyColumn(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                itemsIndexed(months, key = { _, m -> m.month.toString() }) { i, m ->
                    val shown = open == m.month.toString()
                    Surface(onClick = { open = if (shown) null else m.month.toString() }, shape = stackShape(i, months.size), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row {
                                Text(m.month.format(MONTH), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Text(priceText(m.cents), style = MaterialTheme.typography.titleMedium)
                            }
                            Box(Modifier.fillMaxWidth(m.cents.toFloat() / most).height(8.dp).clip(corner(4.dp)).background(scheme.primary))
                            if (shown) for ((name, cents) in m.places) Text("$name · ${priceText(cents)}", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

private val MONTH = DateTimeFormatter.ofPattern("MMMM yyyy")
