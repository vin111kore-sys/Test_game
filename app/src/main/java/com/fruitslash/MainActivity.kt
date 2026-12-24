package com.fruitslash

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

enum class Screen { Menu, Play, Scores, Settings, Shop, Daily }
val Backdrop = Brush.verticalGradient(listOf(Color(0xFFB45A1E), Color(0xFF3A1505)))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Sprites.load(resources, packageName)
        val store = Store(this)
        val audio = Audio(this, store).also { this.audio = it }
        setContent {
            var screen by remember { mutableStateOf(Screen.Menu) }
            var mode by remember { mutableStateOf(Mode.Classic) }
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { audio.syncMusic() }
            LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { audio.pauseMusic() }
            BackHandler(screen != Screen.Menu && screen != Screen.Play) { screen = Screen.Menu }
            Box(Modifier.fillMaxSize().background(Backdrop)) {
                when (screen) {
                    Screen.Menu -> Menu(store, onPlay = { mode = it; screen = Screen.Play }, onGo = { screen = it })
                    Screen.Play -> PlayScreen(mode, store, audio) { screen = Screen.Menu }
                    Screen.Daily -> DailyScreen(store) { screen = Screen.Menu }
                    Screen.Shop -> Shop(store) { screen = Screen.Menu }
                    Screen.Scores -> Scores(store) { screen = Screen.Menu }
                    Screen.Settings -> Settings(store, audio) { screen = Screen.Menu }
                }
            }
        }
    }
    private var audio: Audio? = null
    override fun onDestroy() { audio?.release(); super.onDestroy() }
}
