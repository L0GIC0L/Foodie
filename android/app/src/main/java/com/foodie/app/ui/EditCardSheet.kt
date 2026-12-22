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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.foodie.app.data.Card

/**
 * Edits [card], or creates a new custom restaurant when [card] is null.
 * [onSave] receives the card with a blank id when creating; the caller assigns the id.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCardSheet(
    card: Card?,
    onSave: (Card) -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(card?.name ?: "") }
    var url by rememberSaveable { mutableStateOf(card?.url ?: "") }
    var rewardsUrl by rememberSaveable { mutableStateOf(card?.rewardsUrl ?: "") }
    var member by rememberSaveable { mutableStateOf(card?.member ?: "") }
    var points by rememberSaveable { mutableStateOf(card?.points ?: "") }
    var goal by rememberSaveable { mutableStateOf(card?.goal ?: "") }
    var notes by rememberSaveable { mutableStateOf(card?.notes ?: "") }
    var tried by rememberSaveable { mutableStateOf(false) }
    var confirmRemove by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(if (card == null) "Add your own" else "Edit ${card.name}", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                name, { name = it }, label = { Text("Name") }, singleLine = true,
                isError = tried && name.isBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                url, { url = it }, label = { Text("Ordering website") }, singleLine = true,
                isError = tried && url.isBlank(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                rewardsUrl, { rewardsUrl = it }, label = { Text("Rewards website (optional)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                member, { member = it }, label = { Text("Member number") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                points, { points = it.filter(Char::isDigit) }, label = { Text("Points") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                goal, { goal = it.filter(Char::isDigit) }, label = { Text("Next reward at") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (onRemove != null) {
                    OutlinedButton(onClick = { confirmRemove = true }) {
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        tried = true
                        if (name.isNotBlank() && url.isNotBlank()) {
                            val base = card ?: Card("", "", "")
                            onSave(
                                base.copy(
                                    name = name.trim(),
                                    url = normalizeUrl(url),
                                    rewardsUrl = normalizeUrl(rewardsUrl),
                                    member = member.trim(),
                                    points = points,
                                    goal = goal,
                                    notes = notes.trim(),
                                ),
                            )
                        }
                    },
                ) { Text("Save") }
            }
        }
    }

    if (confirmRemove && onRemove != null) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text("Remove ${card?.name}?") },
            text = { Text("This deletes its saved points, member number and notes from this device.") },
            confirmButton = { TextButton(onClick = onRemove) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancel") } },
        )
    }
}
