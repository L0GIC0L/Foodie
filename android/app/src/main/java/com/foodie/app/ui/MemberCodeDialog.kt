package com.foodie.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.foodie.app.data.Code128

private const val QUIET_ZONE = 10

@Composable
fun MemberCodeDialog(name: String, member: String, onDismiss: () -> Unit) {
    val modules = remember(member) { Code128.encode(member) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .background(Color.White, RoundedCornerShape(24.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(name, color = Color.Black, fontSize = 18.sp)
            if (modules != null) {
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                        .height(110.dp),
                ) {
                    val total = modules.sum() + QUIET_ZONE * 2
                    // Fractional module width so the code always fits; edges are rounded to whole pixels
                    // so bars stay crisp.
                    val unit = size.width / total
                    var pos = QUIET_ZONE
                    modules.forEachIndexed { i, w ->
                        val left = kotlin.math.round(pos * unit)
                        val right = kotlin.math.round((pos + w) * unit)
                        if (i % 2 == 0 && right > left) {
                            drawRect(Color.Black, Offset(left, 0f), Size(right - left, size.height))
                        }
                        pos += w
                    }
                }
            } else {
                Text(
                    "This number can't be drawn as a barcode.",
                    color = Color.DarkGray,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
            Text(
                member,
                color = Color.Black,
                fontFamily = FontFamily.Monospace,
                fontSize = 20.sp,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                "Turn your screen brightness up. Some chains use a code that changes every visit; " +
                    "if this one won't scan, sign in on the restaurant's Order or Rewards page here in the app and show the code there.",
                color = Color.DarkGray,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
            TextButton(onClick = onDismiss, modifier = Modifier.padding(top = 8.dp)) { Text("Close") }
        }
    }
}
