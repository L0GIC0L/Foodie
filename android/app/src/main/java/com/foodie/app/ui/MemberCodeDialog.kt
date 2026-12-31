package com.foodie.app.ui

import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import com.foodie.app.data.Code128
import com.foodie.app.data.qrCode
import com.foodie.app.ui.expressive.ConnectedChoice
import com.foodie.app.ui.theme.corner
import kotlin.math.floor
import kotlin.math.round

private const val QUIET_ZONE = 10

/** The dialog's own white border does the rest. */
private const val QR_QUIET_ZONE = 2

/**
 * The member number as a code to scan, black on white in every theme. While it is open the screen is as bright as it gets and
 * stays on. [onQr] changes between barcode and QR code, and [onPoints] goes on to the points.
 */
@Composable
fun MemberCodeDialog(card: Card, onQr: (Boolean) -> Unit, onPoints: () -> Unit, onDismiss: () -> Unit) {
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
            ConnectedChoice(listOf("Barcode", "QR code"), if (card.qr) 1 else 0, Modifier.padding(top = 12.dp)) { onQr(it == 1) }
            if (card.qr) QrCode(card.member) else Barcode(card.member)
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

@Composable
private fun Barcode(member: String) {
    val modules = remember(member) { Code128.encode(member) } ?: return NoCode("This number can't be drawn as a barcode. Try the QR code.")
    Canvas(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .height(110.dp)
            .semantics { contentDescription = "Barcode" },
    ) {
        val total = modules.sum() + QUIET_ZONE * 2
        // Fractional module width so the code always fits; edges are rounded to whole pixels
        // so bars stay crisp.
        val unit = size.width / total
        var pos = QUIET_ZONE
        modules.forEachIndexed { i, w ->
            val left = round(pos * unit)
            val right = round((pos + w) * unit)
            if (i % 2 == 0 && right > left) {
                drawRect(Color.Black, Offset(left, 0f), Size(right - left, size.height))
            }
            pos += w
        }
    }
}

@Composable
private fun QrCode(member: String) {
    val rows = remember(member) { qrCode(member) } ?: return NoCode("This is too long for a QR code.")
    Canvas(
        Modifier
            .padding(top = 16.dp)
            .size(220.dp)
            .semantics { contentDescription = "QR code" },
    ) {
        // Whole pixels, so that no seams show between the squares.
        val side = floor(size.width / (rows.size + 2 * QR_QUIET_ZONE)).coerceAtLeast(1f)
        val start = floor((size.width - side * rows.size) / 2)
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, dark -> if (dark) drawRect(Color.Black, Offset(start + x * side, start + y * side), Size(side, side)) }
        }
    }
}

@Composable
private fun NoCode(why: String) = Text(why, color = Color.DarkGray, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
