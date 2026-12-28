package com.fruitslash

import android.os.Bundle
import android.os.Build
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

enum class Screen { Menu, Play, Scores, Settings, Shop, Daily, Stages }
val Backdrop = Brush.verticalGradient(listOf(Color(0xFFB45A1E), Color(0xFF3A1505)))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Sprites.load(resources, packageName)
        val store = Store(this)
        val audio = Audio(this, store).also { this.audio = it }
        setContent { MaterialTheme(darkColorScheme(primary = Color(0xFFFFB703), onPrimary = Color(0xFF2B1208))) {
            var screen by remember { mutableStateOf(Screen.Menu) }
            var stage by remember { mutableIntStateOf(1) }
            var mode by remember { mutableStateOf(Mode.Classic) }
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { audio.syncMusic() }
            LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { audio.pauseMusic() }
            BackHandler(screen != Screen.Menu && screen != Screen.Play) { screen = Screen.Menu }
            Box(Modifier.fillMaxSize().background(Backdrop)) {
                when (screen) {
                    Screen.Menu -> Menu(store, onPlay = { mode = it; screen = Screen.Play }, onGo = { screen = it })
                    Screen.Play -> PlayScreen(mode, store, audio, stage) { screen = if (mode == Mode.Stage) Screen.Stages else Screen.Menu }
                    Screen.Stages -> StageMap(store, { screen = Screen.Menu }) { stage = it; mode = Mode.Stage; screen = Screen.Play }
                    Screen.Daily -> DailyScreen(store) { screen = Screen.Menu }
                    Screen.Shop -> Shop(store) { screen = Screen.Menu }
                    Screen.Scores -> Scores(store) { screen = Screen.Menu }
                    Screen.Settings -> Settings(store, audio) { screen = Screen.Menu }
                }
            }
        } }
    }
    /** Full screen; a swipe from the edge shows the phone's bars for a moment. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        if (Build.VERSION.SDK_INT >= 28) window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private var audio: Audio? = null
    override fun onDestroy() { audio?.release(); super.onDestroy() }
}
