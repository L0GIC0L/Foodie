package com.foodie.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import com.foodie.app.ui.FoodieApp
import com.foodie.app.ui.motion.AnimationSpeed

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AnimationSpeed.refresh(this)
        // uiMode is handled without recreation (so pages survive a dark-mode switch); re-apply the
        // system bar styles ourselves. Compose reads the new configuration and recomposes the theme.
        addOnConfigurationChangedListener { enableEdgeToEdge() }
        // The same recomposer setContent would make, except that animations run at the app's own speed.
        val recomposer = window.decorView.createLifecycleAwareWindowRecomposer(AnimationSpeed, lifecycle)
        setContent(parent = recomposer) { FoodieApp() }
    }

    override fun onStart() {
        super.onStart()
        AnimationSpeed.refresh(this)
    }
}
