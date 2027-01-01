package com.foodie.app.ui

import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.foodie.app.data.Card
import com.foodie.app.data.asText
import com.foodie.app.data.decodeBackup
import com.foodie.app.ui.settings.SettingPage
import com.foodie.app.ui.settings.settingGroup
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class PendingRestore(val json: String, val incoming: Int)

/** [last] is the day of the last backup, or null before the first. */
internal class BackupActions(val last: LocalDate?, val save: () -> Unit, val restore: () -> Unit, val signOut: () -> Unit)

/** Asks where to put a backup and writes it there. How it went is told to [say]. */
@Composable
internal fun rememberSaveBackup(vm: FoodieViewModel, say: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val cards = vm.cards.value
        val json = vm.exportJson()
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toByteArray()) } }.isSuccess
            }
            if (ok) vm.backedUp(cards)
            say(if (ok) "Backup saved" else "Couldn't save the backup")
        }
    }
    return { launcher.launch("foodie-backup-${LocalDate.now()}.json") }
}

/** Backing up, restoring and signing out, with the dialogs that ask first. What happened is told in [snackbar]. */
@Composable
internal fun rememberBackup(vm: FoodieViewModel, host: WebViewHost, snackbar: SnackbarHostState): BackupActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cards by vm.cards.collectAsState()
    var pending by remember { mutableStateOf<PendingRestore?>(null) }
    var confirmSignOut by remember { mutableStateOf(false) }

    fun say(msg: String) = scope.launch { snackbar.showSnackbar(msg) }

    val save = rememberSaveBackup(vm) { say(it) }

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

    return BackupActions(
        save = save,
        last = vm.backupLog.collectAsState().value.let { if (it.content == null) null else it.day },
        restore = { openLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
        signOut = { confirmSignOut = true },
    )
}

/** The page of Settings for the restaurants and logins on this phone. */
internal fun backupPage(backup: BackupActions) = SettingPage(
    "backup", "Backup and logins", "Your restaurants in a file, and signing out", Icons.Rounded.Restaurant, 68f,
    groups = listOf(
        settingGroup("Backup") {
            action("Back up to file", "Your restaurants are only on this phone. A file keeps a copy, or moves them to another phone." + (backup.last?.let { " Last backup: ${it.asText()}." } ?: ""), Icons.Rounded.Save, backup.save)
            action("Restore from file", "Replaces the restaurants on this phone with those from a backup", Icons.Rounded.Restore, backup.restore)
        },
        settingGroup("Logins") {
            action("Sign out of all restaurant sites", "Removes your logins from every site opened in this app. Your restaurants stay.", Icons.AutoMirrored.Rounded.Logout, backup.signOut)
        },
    ),
)
