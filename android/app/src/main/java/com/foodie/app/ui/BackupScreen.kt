package com.foodie.app.ui

import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.foodie.app.data.Card
import com.foodie.app.data.decodeBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private class PendingRestore(val json: String, val incoming: Int)

@Composable
fun BackupScreen(vm: FoodieViewModel, host: WebViewHost) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val cards by vm.cards.collectAsState()
    var pending by remember { mutableStateOf<PendingRestore?>(null) }
    var confirmSignOut by remember { mutableStateOf(false) }

    fun say(msg: String) = scope.launch { snackbar.showSnackbar(msg) }

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val json = vm.exportJson()
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toByteArray()) }
                }.isSuccess
            }
            say(if (ok) "Backup saved" else "Couldn't save the backup")
        }
    }

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val json = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)!!.use { String(it.readBytes()) } }.getOrNull()
            }
            if (json == null) {
                say("Couldn't read that file")
                return@launch
            }
            val parsed: List<Card>? = try { decodeBackup(json) } catch (_: Exception) { null }
            if (parsed == null) say("That isn't a valid Foodie backup")
            else pending = PendingRestore(json, parsed.size)
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Backup", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Your restaurant cards live only on this phone. Your logins live in the in-app browser. " +
                    "Back up the cards to a file to move them to another phone or keep a copy.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { createLauncher.launch("foodie-backup-${LocalDate.now()}.json") }) {
                    Text("Back up to file")
                }
                OutlinedButton(onClick = { openLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
                    Text("Restore from file")
                }
            }
            Text(
                "Signing out removes your logins from every restaurant site opened in this app. Your cards are kept.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = { confirmSignOut = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Sign out of all restaurant sites")
            }
        }
    }

    pending?.let { p ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Restore backup?") },
            text = { Text("Replace ${cards.size} cards with ${p.incoming} from backup?") },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    try {
                        vm.importJson(p.json)
                        say("Restored ${p.incoming} cards")
                    } catch (_: IllegalArgumentException) {
                        say("That isn't a valid Foodie backup")
                    }
                }) { Text("Replace") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Cancel") } },
        )
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out everywhere?") },
            text = { Text("You'll need to log in again on each restaurant site.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    CookieManager.getInstance().removeAllCookies {
                        // Runs on the main thread once the cookies are actually gone.
                        CookieManager.getInstance().flush()
                        WebStorage.getInstance().deleteAllData()
                        // Restaurants isn't composed while this screen is shown, so dropping the pages is safe;
                        // fresh WebViews are created when it returns.
                        host.destroyAll()
                        say("Signed out of all restaurant sites")
                    }
                }) { Text("Sign out") }
            },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") } },
        )
    }
}
