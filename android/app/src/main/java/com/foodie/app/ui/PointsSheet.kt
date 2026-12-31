package com.foodie.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.foodie.app.data.Card
import com.foodie.app.ui.expressive.ConnectedChoice
import com.foodie.app.ui.theme.corner

private val ways = listOf("Earned", "Spent", "Now have")

/** The points after [typed] were earned (0), spent (1) or counted (2); null while there is no number. */
fun newPoints(points: String, typed: String, way: Int): Long? {
    val had = points.trim().toLongOrNull() ?: 0
    val n = typed.toLongOrNull() ?: return null
    return when (way) {
        0 -> had + n
        1 -> (had - n).coerceAtLeast(0)
        else -> n
    }
}

/** Changes the points of [card] without the whole form. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PointsSheet(card: Card, onSave: (Long) -> Unit, onDismiss: () -> Unit) {
    var way by rememberSaveable { mutableIntStateOf(0) }
    var typed by rememberSaveable { mutableStateOf("") }
    val next = newPoints(card.points, typed, way)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column {
                Text("Points at ${card.name}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    pointsText((next ?: newPoints(card.points, "0", 0)).toString(), card.goal),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            ConnectedChoice(ways, way) { way = it }
            OutlinedTextField(
                typed, { typed = it.filter(Char::isDigit).take(9) },
                label = { Text("Points") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions { next?.let(onSave) },
                shape = corner(14.dp),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
            Button(onClick = { next?.let(onSave) }, enabled = next != null, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) { Text("Save") }
        }
    }
}
