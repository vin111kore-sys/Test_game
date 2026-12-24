package com.fruitslash

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

@Composable fun Label(s: String, size: Int = 18, color: Color = Color.White) =
    Text(s, color = color, fontSize = size.sp, fontWeight = FontWeight.Black)

@Composable fun Choice(s: String, onClick: () -> Unit) = Button(onClick, Modifier.padding(6.dp).width(240.dp),
    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB703), contentColor = Color(0xFF2B1240))) {
    Text(s, fontSize = 20.sp, fontWeight = FontWeight.Bold)
}

@Composable fun Page(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.Center, Alignment.CenterHorizontally, content)

@Composable fun Menu(onPlay: (Mode) -> Unit, onGo: (Screen) -> Unit) = Page {
    Canvas(Modifier.fillMaxWidth().height(130.dp)) {
        listOf(Fruit.Orange, Fruit.Watermelon, Fruit.Strawberry).forEachIndexed { i, f ->
            translate(size.width * (i + 1) / 4, size.height / 2) { scale(density * 1.1f, Offset.Zero) { fruit(f, i == 1) } }
        }
    }
    Label("Fruit Slash", 48, Color(0xFFFFE15A))
    Spacer(Modifier.height(20.dp))
    Mode.entries.forEach { m -> Choice(m.title) { onPlay(m) }; Label(m.rule, 13) }
    Spacer(Modifier.height(20.dp))
    Choice("Daily challenges") { onGo(Screen.Daily) }
    Choice("Blade shop") { onGo(Screen.Shop) }
    Choice("High scores") { onGo(Screen.Scores) }
    Choice("Settings") { onGo(Screen.Settings) }
}

@Composable fun Scores(store: Store, back: () -> Unit) = Page {
    Label("High scores", 34)
    Mode.entries.forEach { m ->
        Spacer(Modifier.height(12.dp)); Label(m.title, 22, Color(0xFFFFB703))
        Label(store.scores(m).joinToString("   ").ifEmpty { "Play a round to set a score" })
    }
    Spacer(Modifier.height(20.dp))
    Label("Games played: ${store.stat("games")}")
    Label("Fruit sliced: ${store.stat("fruit")}")
    Label("Bombs hit: ${store.stat("bombs")}")
    Label("Best combo: ${store.stat("combo")}")
    Choice("Back", back)
}

@Composable fun Settings(store: Store, audio: Audio, back: () -> Unit) = Page {
    var music by remember { mutableStateOf(store.music) }
    var sfx by remember { mutableStateOf(store.sfx) }
    Label("Settings", 34)
    Choice(if (music) "Music: on" else "Music: off") { music = !music; store.music = music; audio.syncMusic() }
    Choice(if (sfx) "Sound effects: on" else "Sound effects: off") { sfx = !sfx; store.sfx = sfx }
    Choice("Back", back)
}

@Composable fun PlayScreen(mode: Mode, store: Store, audio: Audio, quit: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val game = remember(round) { Game(mode, Blade.entries[store.blade], audio::play) }
    var paused by remember(round) { mutableStateOf(false) }
    var frame by remember { mutableLongStateOf(0L) }
    val trail = remember(round) { ArrayList<Pair<Offset, Long>>() }
    val best = remember(round) { store.scores(mode).firstOrNull() ?: 0 }
    val tint = Color(Blade.entries[store.blade].tint)
    var blade by remember(round) { mutableStateOf<Offset?>(null) }
    val heading = remember(round) { floatArrayOf(-45f) }
    LaunchedEffect(game, paused) {
        var last = 0L
        while (!paused) withFrameNanos { now ->
            if (last != 0L) game.update(((now - last) / 1e9f).coerceAtMost(0.033f))
            last = now
            trail.removeAll { now - it.second > 130_000_000L }
            frame = now
        }
    }
    var bonus by remember(round) { mutableIntStateOf(0) }
    LaunchedEffect(game, game.over) { if (game.over) bonus = store.record(game) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { if (!game.over) paused = true }
    BackHandler { if (game.over) quit() else paused = !paused }


    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().pointerInput(game, paused) {
            if (!paused) awaitEachGesture {
                val k = W / size.width
                var prev = awaitFirstDown().position * k
                blade = prev
                while (true) {
                    val c = awaitPointerEvent().changes.first()
                    if (!c.pressed) break
                    val next = c.position * k
                    game.swipe(prev, next)
                    trail.add(next to frame)
                    val d = next - prev
                    if (d.getDistance() > 2f) heading[0] = Math.toDegrees(kotlin.math.atan2(d.y, d.x).toDouble()).toFloat()
                    blade = next
                    prev = next
                    c.consume()
                }
                trail.clear()
                blade = null
            }
        }) {
            frame // redraw each frame without recomposing
            val k = size.width / W
            game.height = size.height / k
            scale(k, Offset.Zero) {
                wood(game.height)
                world(game)
                for (i in 1 until trail.size)
                    {
                    drawLine(tint.copy(alpha = 0.5f), trail[i - 1].first, trail[i].first, 24f * i / trail.size, StrokeCap.Round)
                    drawLine(Color.White, trail[i - 1].first, trail[i].first, 9f * i / trail.size, StrokeCap.Round)
                }
                if (!paused && !game.over) blade?.let { knife(it, heading[0], tint) }
            }
            if (game.freeze > 0) drawRect(Color(0x334FD8FF))
            if (game.flash > 0) drawRect(Color.White.copy(alpha = game.flash))
        }
        Row(Modifier.fillMaxWidth().safeDrawingPadding().padding(16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Label("${game.score}", 36, Color(0xFFFFE15A))
            Label(if (mode == Mode.Classic) "♥".repeat(game.lives.coerceAtLeast(0)) else if (mode == Mode.Endless) "∞" else "${game.seconds}s", 28,
                if (mode == Mode.Classic) Color(0xFFFF5C7A) else Color.White)
            TextButton({ if (!game.over) paused = true }) { Label("II", 26) }
        }
        Column(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Label("Best ${maxOf(best, game.score)}   •   Blast ${game.charge}/${game.blastTarget}", 15, Color(0xFFFFE15A))
            LinearProgressIndicator({ game.charge.toFloat() / game.blastTarget }, Modifier.width(220.dp).height(8.dp), color = Color(0xFFFFB703))
        }
        if (paused || game.over) Box(Modifier.fillMaxSize().background(Color(0xCC14081F))) {
            Page {
                Label(if (game.over) "Game over" else "Paused", 40)
                if (game.over) {
                    Label("Score: ${game.score}", 28, Color(0xFFFFE15A))
                    Label("+${game.coins} coins", 22, Color(0xFFFFC400))
                    if (bonus > 0) Label("Daily challenge: +$bonus coins", 18, Color(0xFF3DE08A))
                    Label("Fruit: ${game.sliced}   Best combo: ${game.bestCombo}")
                    Choice("Play again") { round++ }
                } else Choice("Resume") { paused = false }
                if (mode == Mode.Endless && !game.over) Choice("Finish and save") { game.end() }
                else Choice("Main menu", quit)
            }
        }
    }
}
