package com.foodie.app.ui

import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import com.foodie.app.data.Card
import com.foodie.app.data.CodeType
import com.foodie.app.data.codeType
import com.foodie.app.ui.expressive.ConnectedChoice
import com.foodie.app.ui.theme.corner
import kotlin.math.floor
import kotlin.math.round

private const val QUIET_ZONE = 10

/** The dialog's own white border does the rest. */
private const val SQUARE_QUIET_ZONE = 2

/**
 * The member number as a code to scan, black on white in every theme. While it is open the screen is as bright as it gets and
 * stays on. [onType] changes how the code is drawn, and [onPoints] goes on to the points.
 */
@Composable
fun MemberCodeDialog(card: Card, onType: (CodeType) -> Unit, onPoints: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        BrightWindow()
        Column(
            Modifier
                .background(Color.White, corner(24.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(card.name, color = Color.Black, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            TypeChoice(card.codeType, onType)
            Code(card.codeType, card.member)
            Text(
                card.member,
                color = Color.Black,
                fontFamily = FontFamily.Monospace,
                fontSize = 20.sp,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                "Some chains use a code that changes every visit. If this one won't scan, sign in on the restaurant's Order or " +
                    "Rewards page here in the app and show the code there.",
                color = Color.DarkGray,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
            // On white whatever the theme, so in black.
            val colors = ButtonDefaults.textButtonColors(contentColor = Color.Black)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onPoints, colors = colors) { Text("Update points") }
                TextButton(onClick = onDismiss, colors = colors) { Text("Close") }
            }
        }
    }
}

/** Turns the brightness of the dialog's window all the way up and keeps the screen on. Both end with the window. */
@Composable
private fun BrightWindow() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    LaunchedEffect(window) {
        window ?: return@LaunchedEffect
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL }
    }
}

/** The type of the code: the two usual ones, and the others in a menu. */
@Composable
private fun TypeChoice(type: CodeType, onType: (CodeType) -> Unit) {
    val usual = listOf(CodeType.CODE_128, CodeType.QR)
    var more by remember { mutableStateOf(false) }
    Box(Modifier.padding(top = 12.dp)) {
        ConnectedChoice(usual.map { it.label } + if (type in usual) "Other" else type.label, usual.indexOf(type).takeIf { it >= 0 } ?: usual.size) {
            if (it < usual.size) onType(usual[it]) else more = true
        }
        DropdownMenu(more, onDismissRequest = { more = false }) {
            for (other in CodeType.entries - usual.toSet()) DropdownMenuItem(text = { Text(other.label) }, onClick = { more = false; onType(other) })
        }
    }
}

@Composable
private fun Code(type: CodeType, member: String) {
    val rows = remember(type, member) { type.draw(member) } ?: return NoCode("This number does not fit ${type.label}. Try another type of code.")
    if (type.flat) Bars(rows.first(), type.label) else Squares(rows, type.label)
}

@Composable
private fun Bars(row: BooleanArray, label: String) {
    Canvas(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .height(110.dp)
            .semantics { contentDescription = label },
    ) {
        // Fractional module width so the code always fits; edges are rounded to whole pixels
        // so bars stay crisp.
        val unit = size.width / (row.size + QUIET_ZONE * 2)
        var start = 0
        while (start < row.size) {
            var end = start
            while (end < row.size && row[end] == row[start]) end++
            val left = round((QUIET_ZONE + start) * unit)
            val right = round((QUIET_ZONE + end) * unit)
            if (row[start] && right > left) drawRect(Color.Black, Offset(left, 0f), Size(right - left, size.height))
            start = end
        }
    }
}

@Composable
private fun Squares(rows: List<BooleanArray>, label: String) {
    // A PDF417 code is much wider than high, the others are square.
    val columns = rows.first().size
    val wide = columns > rows.size
    Canvas(
        Modifier
            .padding(top = 16.dp)
            .then(if (wide) Modifier.fillMaxWidth().aspectRatio((columns + 2f * SQUARE_QUIET_ZONE) / (rows.size + 2 * SQUARE_QUIET_ZONE)) else Modifier.size(220.dp))
            .semantics { contentDescription = label },
    ) {
        // Whole pixels, so that no seams show between the squares.
        val side = floor(size.width / (columns + 2 * SQUARE_QUIET_ZONE)).coerceAtLeast(1f)
        val left = floor((size.width - side * columns) / 2)
        val top = floor((size.height - side * rows.size) / 2)
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, dark -> if (dark) drawRect(Color.Black, Offset(left + x * side, top + y * side), Size(side, side)) }
        }
    }
}

@Composable
private fun NoCode(why: String) = Text(why, color = Color.DarkGray, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
