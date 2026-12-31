package com.foodie.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.viewmodel.compose.viewModel
import com.foodie.app.data.UiPrefs
import com.foodie.app.ui.adaptive.Fold
import com.foodie.app.ui.adaptive.rememberFold
import com.foodie.app.ui.settings.SettingsScreen
import com.foodie.app.ui.theme.AppLook

private enum class Destination(val label: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    Restaurants("Restaurants", Icons.Outlined.Restaurant, Icons.Filled.Restaurant),
    Settings("Settings", Icons.Outlined.Settings, Icons.Filled.Settings),
}

/** The whole app in the look chosen in Settings. */
@Composable
fun FoodieApp(vm: FoodieViewModel = viewModel(), fold: Fold = rememberFold()) {
    val prefs by vm.look.collectAsState()
    AppLook(prefs, fold) { AppShell(vm, prefs) }
}

@Composable
private fun AppShell(vm: FoodieViewModel, prefs: UiPrefs) {
    var current by rememberSaveable { mutableStateOf(Destination.Restaurants) }
    /** The page of Settings that is open, if any. */
    var settingsPage by rememberSaveable { mutableStateOf<String?>(null) }
    var showAbout by rememberSaveable { mutableStateOf(false) }

    val askedCode by vm.askedCode.collectAsState()
    LaunchedEffect(askedCode) { if (askedCode != null) current = Destination.Restaurants }

    // Lives at the root so pages survive switching destinations.
    val host = remember { WebViewHost() }
    DisposableEffect(host) { onDispose { host.destroyAll() } }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            Destination.entries.forEach { destination ->
                val selected = destination == current
                item(
                    selected = selected,
                    onClick = {
                        // Settings, touched again, goes back to its list of pages.
                        if (selected) settingsPage = null
                        current = destination
                    },
                    icon = { Icon(if (selected) destination.selectedIcon else destination.icon, contentDescription = null) },
                    label = { Text(destination.label) },
                )
            }
        },
    ) {
        when (current) {
            Destination.Restaurants -> RestaurantsScreen(vm, host)
            Destination.Settings -> Box(Modifier.fillMaxSize()) {
                val snackbar = remember { SnackbarHostState() }
                BackHandler { current = Destination.Restaurants }
                SettingsScreen(
                    prefs = prefs,
                    change = vm::changeLook,
                    open = settingsPage,
                    onOpen = { settingsPage = it },
                    onAbout = { showAbout = true },
                    more = listOf(backupPage(rememberBackup(vm, host, snackbar))),
                )
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
    if (showAbout) AboutDialog { showAbout = false }
}

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    val links = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("About Foodie") },
        text = { Text("One place for your restaurant rewards. Each restaurant's own website opens here in the app, and your points, member numbers and notes stay on this phone.") },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        dismissButton = { TextButton(onClick = { runCatching { links.openUri("https://github.com/L0GIC0L/Foodie") } }) { Text("Source code") } },
    )
}
