package com.foodie.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import com.foodie.app.ui.FoodieApp
import com.foodie.app.ui.FoodieViewModel
import com.foodie.app.ui.motion.AnimationSpeed

class MainActivity : ComponentActivity() {
    private val model: FoodieViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AnimationSpeed.refresh(this)
        // uiMode is handled without recreation (so pages survive a dark-mode switch); re-apply the
        // system bar styles ourselves. Compose reads the new configuration and recomposes the theme.
        addOnConfigurationChangedListener { enableEdgeToEdge() }
        // The same recomposer setContent would make, except that animations run at the app's own speed.
        val recomposer = window.decorView.createLifecycleAwareWindowRecomposer(AnimationSpeed, lifecycle)
        setContent(parent = recomposer) { FoodieApp(model) }
        // Not again when the activity is made anew.
        if (savedInstanceState == null) open(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        open(intent)
    }

    /** A shortcut or the widget asks for a member code, but not again when the app is opened from the recent apps. */
    private fun open(intent: Intent) {
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) intent.getStringExtra(CODE)?.let(model::askCode)
    }

    override fun onStart() {
        super.onStart()
        AnimationSpeed.refresh(this)
    }

    companion object {
        const val CODE = "code"
    }
}
