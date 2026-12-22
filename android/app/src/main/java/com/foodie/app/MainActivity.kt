package com.foodie.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.foodie.app.ui.FoodieApp
import com.foodie.app.ui.theme.FoodieTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // uiMode is handled without recreation (so pages survive a dark-mode switch); re-apply the
        // system bar styles ourselves. Compose reads the new configuration and recomposes the theme.
        addOnConfigurationChangedListener { enableEdgeToEdge() }
        setContent {
            FoodieTheme { FoodieApp() }
        }
    }
}
