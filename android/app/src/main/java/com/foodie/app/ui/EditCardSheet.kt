package com.foodie.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.foodie.app.data.Card
import com.foodie.app.data.CodeType
import com.foodie.app.data.asText
import com.foodie.app.data.withCode
import com.foodie.app.ui.expressive.SectionTitle
import com.foodie.app.ui.expressive.stackShape
import com.foodie.app.ui.theme.corner
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Edits [card], or creates a new custom restaurant when [card] is null.
 * [onSave] receives the card with a blank id when creating; the caller assigns the id.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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
    var code by rememberSaveable { mutableStateOf<CodeType?>(null) }
    var points by rememberSaveable { mutableStateOf(card?.points ?: "") }
    var goal by rememberSaveable { mutableStateOf(card?.goal ?: "") }
    var notes by rememberSaveable { mutableStateOf(card?.notes ?: "") }
    var expires by rememberSaveable { mutableStateOf(card?.expires ?: "") }
    var tried by rememberSaveable { mutableStateOf(false) }
    var confirmRemove by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (card == null) "Add your own" else "Edit ${card.name}",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp),
            )
            Group("Restaurant") {
                Field(name, { name = it }, "Name", missing = tried && name.isBlank())
                Field(url, { url = it }, "Ordering website", KeyboardType.Uri, missing = tried && url.isBlank())
                Field(rewardsUrl, { rewardsUrl = it }, "Rewards website (optional)", KeyboardType.Uri)
            }
            Group("Your rewards") {
                MemberNumber(member, { member = it }) { number, type -> member = number; code = type }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field(points, { points = it.filter(Char::isDigit) }, "Points", KeyboardType.Number, Modifier.weight(1f))
                    Field(goal, { goal = it.filter(Char::isDigit) }, "Next reward at", KeyboardType.Number, Modifier.weight(1f))
                }
                LastDay(expires, "Points run out", "Points do not run out") { expires = it }
                Field(notes, { notes = it }, "Notes", singleLine = false)
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (onRemove != null) {
                    OutlinedButton(onClick = { confirmRemove = true }, shapes = ButtonDefaults.shapes()) {
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    shapes = ButtonDefaults.shapes(),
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
                                    expires = expires,
                                ).let { saved -> code?.let(saved::withCode) ?: saved },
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

/** Fields that belong together, on a card of their own under their heading. */
@Composable
private fun Group(title: String, fields: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionTitle(title)
        Surface(shape = stackShape(0, 1), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = fields)
        }
    }
}

/** The number of the member card, typed or read from the card, which also tells the type of its code. */
@Composable
private fun MemberNumber(number: String, onChange: (String) -> Unit, onScanned: (String, CodeType) -> Unit) {
    val context = LocalContext.current
    val scanner = LocalCardScanner.current
    var failed by rememberSaveable { mutableStateOf(false) }
    Field(
        number, onChange, "Member number", KeyboardType.Number,
        action = {
            IconButton(onClick = {
                failed = false
                scanner.scan(context, onFound = onScanned, onFailed = { failed = true })
            }) { Icon(Icons.Rounded.PhotoCamera, contentDescription = "Scan the member card") }
        },
    )
    if (failed) Text("The scanner did not start or found nothing. Try again, or type the number.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

/** The day something ends, picked from a calendar. The button says [what] and the day, and [never] takes the day away. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LastDay(expires: String, what: String, never: String, onChange: (String) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val day = remember(expires) { runCatching { LocalDate.parse(expires) }.getOrNull() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { picking = true }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.Event, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(if (day == null) "$what on…" else "$what ${day.asText()}", modifier = Modifier.padding(start = 8.dp))
        }
        if (day != null) IconButton(onClick = { onChange("") }) { Icon(Icons.Rounded.Close, contentDescription = never) }
    }
    if (day != null) Text("You get a reminder a week before and the day before.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (picking) {
        val state = rememberDatePickerState(initialSelectedDateMillis = day?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(enabled = state.selectedDateMillis != null, onClick = {
                    state.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()) }
                    picking = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
}

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    keyboard: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    missing: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value, onChange,
        label = { Text(label, maxLines = 1) },
        trailingIcon = action,
        singleLine = singleLine,
        isError = missing,
        supportingText = if (missing) { { Text("Needed to save") } } else null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        shape = corner(14.dp),
        modifier = modifier.fillMaxWidth(),
    )
}
