package com.foodie.app.ui

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.foodie.app.data.Card
import com.foodie.app.data.Coupon
import com.foodie.app.data.endText
import com.foodie.app.data.inOrder
import com.foodie.app.data.isSoon
import com.foodie.app.data.lastDay
import com.foodie.app.ui.expressive.stackShape
import com.foodie.app.ui.theme.corner
import kotlinx.coroutines.launch
import java.time.LocalDate

/** The coupons of [card], the one that ends next on top, with fields for a new one. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CouponsSheet(card: Card, today: LocalDate, onAdd: (Coupon) -> Unit, onRemove: (Coupon) -> Unit, onDismiss: () -> Unit) {
    var what by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var expires by rememberSaveable { mutableStateOf("") }
    val coupons = card.coupons.inOrder(today)
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Coupons for ${card.name}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                coupons.forEachIndexed { i, coupon -> CouponRow(coupon, today, i, coupons.size) { onRemove(coupon) } }
            }
            if (coupons.isNotEmpty()) Text("Tick a coupon off once you have used it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(what, { what = it }, Modifier.fillMaxWidth(), label = { Text("What you get") }, singleLine = true, shape = corner(14.dp))
            OutlinedTextField(code, { code = it }, Modifier.fillMaxWidth(), label = { Text("Code (optional)") }, singleLine = true, shape = corner(14.dp))
            LastDay(expires, "Ends", "Does not end") { expires = it }
            Button(
                onClick = {
                    onAdd(Coupon(what.trim(), code.trim(), expires))
                    what = ""
                    code = ""
                    expires = ""
                },
                enabled = what.isNotBlank(), shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth(),
            ) { Text("Add coupon") }
        }
    }
}

@Composable
private fun CouponRow(coupon: Coupon, today: LocalDate, index: Int, count: Int, onRemove: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    Surface(shape = stackShape(index, count), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(coupon.what, style = MaterialTheme.typography.titleMedium)
                if (coupon.code.isNotEmpty()) Text(coupon.code, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = scheme.primary)
                val soon = isSoon(coupon.lastDay, today)
                endText(coupon, today)?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = if (soon) scheme.error else scheme.onSurfaceVariant) }
            }
            if (coupon.code.isNotEmpty()) IconButton(onClick = { scope.launch { clipboard.setClipEntry(ClipData.newPlainText("Coupon", coupon.code).toClipEntry()) } }) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy the code of ${coupon.what}")
            }
            IconButton(onClick = onRemove) { Icon(Icons.Rounded.Check, contentDescription = "Used ${coupon.what}") }
        }
    }
}
