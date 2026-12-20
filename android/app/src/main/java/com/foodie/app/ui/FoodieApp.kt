package com.foodie.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

private enum class Destination(val label: String, val icon: ImageVector) {
    Restaurants("Restaurants", Icons.Filled.Home),
    Backup("Backup", Icons.Filled.Settings),
}

@Composable
fun FoodieApp() {
    var current by rememberSaveable { mutableStateOf(Destination.Restaurants) }

    val vm: FoodieViewModel = viewModel()
    // Lives at the root so pages survive switching destinations.
    val host = remember { WebViewHost() }
    DisposableEffect(host) { onDispose { host.destroyAll() } }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            Destination.entries.forEach { destination ->
                item(
                    selected = destination == current,
                    onClick = { current = destination },
                    icon = { Icon(destination.icon, contentDescription = null) },
                    label = { Text(destination.label) },
                )
            }
        },
    ) {
        when (current) {
            Destination.Restaurants -> RestaurantsScreen(vm, host)
            Destination.Backup -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Backup (coming soon)")
            }
        }
    }
}
