package com.fruitslash

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.*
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

@Composable fun Scores(store: Store, back: () -> Unit) = Frame("High scores", back) {
    Row(Modifier.fillMaxWidth()) {
        Mode.entries.filter { it != Mode.Stage }.forEach { m ->
            Column(Modifier.weight(1f).padding(5.dp).height(180.dp).panel(Color(0xFFB7791F)).padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Label(m.title, 20, Gold)
                val top = store.scores(m)
                if (top.isEmpty()) Label("No score yet", 13)
                top.forEachIndexed { i, v -> Label("${i + 1}.  $v", if (i == 0) 20 else 16) }
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(6.dp).panel(Color(0xFFB7791F)).padding(10.dp), Arrangement.SpaceEvenly) {
        Label("Games ${store.stat("games")}", 15)
        Label("Fruit ${store.stat("fruit")}", 15)
        Label("Bombs ${store.stat("bombs")}", 15)
        Label("Best combo ${store.stat("combo")}", 15)
    }
}

@Composable fun Settings(store: Store, audio: Audio, back: () -> Unit) = Frame("Settings", back) {
    var music by remember { mutableStateOf(store.music) }
    var sfx by remember { mutableStateOf(store.sfx) }
    Column(Modifier.width(420.dp).padding(top = 20.dp).panel(Color(0xFFB7791F)).padding(20.dp)) {
        Toggle("🎵  Music", music) { music = it; store.music = it; audio.syncMusic() }
        Toggle("🔊  Sound effects", sfx) { sfx = it; store.sfx = it }
    }
}

@Composable private fun Toggle(text: String, on: Boolean, change: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().padding(6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Label(text, 20)
        Switch(on, change)
    }

@Composable fun PlayScreen(mode: Mode, store: Store, audio: Audio, stage: Int, quit: () -> Unit) {
    var level by remember { mutableIntStateOf(stage) }
    var round by remember { mutableIntStateOf(0) }
    val game = remember(round) { Game(mode, Blade.entries[store.blade], level, fruitsAfter(store.cleared()), audio::play) }
    var paused by remember(round) { mutableStateOf(false) }
    var frame by remember { mutableLongStateOf(0L) }
    val trail = remember(round) { ArrayList<Pair<Offset, Long>>() }
    val best = remember(round) { store.scores(mode).firstOrNull() ?: 0 }
    val tint = Color(Blade.entries[store.blade].tint)
    val saved = remember(round) { store.coins }
    val bump = remember { Animatable(1f) }
    LaunchedEffect(game.landed) { if (game.landed > 0) { bump.snapTo(1.3f); bump.animateTo(1f) } }
    var canvasHeight by remember { mutableFloatStateOf(1f) }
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
    val before = remember(round) { store.cleared() }
    var bonus by remember(round) { mutableIntStateOf(0) }
    LaunchedEffect(game, game.over) { if (game.over) bonus = store.record(game) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { if (!game.over) paused = true }
    BackHandler { if (game.over) quit() else paused = !paused }


    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().pointerInput(game, paused) {
            if (!paused) awaitEachGesture {
                val k = SIDE / size.height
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
            val k = size.height / SIDE
            canvasHeight = size.height
            game.width = size.width / k
            scale(k, Offset.Zero) {
                wood(game.width, game.height)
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
            Column {
                Label("${game.score}", 36, Color(0xFFFFE15A))
                Row(Modifier.onGloballyPositioned { game.wallet = it.boundsInRoot().center * (SIDE / canvasHeight) }
                    .scale(bump.value).background(Color(0xDD2B1208), RoundedCornerShape(50))
                    .border(2.dp, Color(0xFFFFD43B), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Label("🪙 ${saved + game.landed}", 18, Color(0xFFFFD43B))
                }
            }
            if (mode == Mode.Stage) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Label("♥".repeat(game.lives.coerceAtLeast(0)) + "  ${game.seconds}s", 22, Color(0xFFFF8FA3))
                game.score // redraw the goal when the score changes
                Label("Stage $level: ${game.goal.value(game)}/${game.goal.target} ${game.goal.unit}", 15)
            } else Label(if (mode == Mode.Classic) "♥".repeat(game.lives.coerceAtLeast(0)) else if (mode == Mode.Endless) "∞" else "${game.seconds}s", 28,
                if (mode == Mode.Classic) Color(0xFFFF5C7A) else Color.White)
            TextButton({ if (!game.over) paused = true }) { Label("II", 26) }
        }
        Column(Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(top = 72.dp, end = 16.dp), horizontalAlignment = Alignment.End) {
            Label("Best ${maxOf(best, game.score)}", 14, Color(0xFFFFE15A))
            Label("Blast ${game.charge}/${game.blastTarget}", 12)
            LinearProgressIndicator({ game.charge.toFloat() / game.blastTarget }, Modifier.width(100.dp).height(6.dp), color = Color(0xFFFFB703))
        }
        if (paused || game.over) Box(Modifier.fillMaxSize().background(Color(0xCC14081F))) {
            Page {
                Label(if (!game.over) "Paused" else if (mode != Mode.Stage) "Game over"
                    else if (game.stars > 0) "Cleared  " + "★".repeat(game.stars) else "Stage failed", 36)
                val fresh = rewards.getOrNull(level / 2 - 1)
                if (game.over && mode == Mode.Stage && level % 2 == 0 && before == level - 1 && game.stars > 0 && fresh != null)
                    Label("New fruit unlocked: ${fresh.name}!", 22, Leaf)
                if (game.over) {
                    Label("Score: ${game.score}", 28, Color(0xFFFFE15A))
                    Label("+${game.coins} coins", 22, Color(0xFFFFC400))
                    if (bonus > 0) Label("Bonus: +$bonus coins", 18, Color(0xFF3DE08A))
                    Label("Fruit: ${game.sliced}   Best combo: ${game.bestCombo}")
                    if (mode == Mode.Stage && game.stars > 0 && level < STAGES) Choice("Next stage") { level++; round++ }
                    Choice("Play again") { round++ }
                } else Choice("Resume") { paused = false }
                if (mode == Mode.Endless && !game.over) Choice("Finish and save") { game.end() }
                else Choice(if (mode == Mode.Stage) "Stage map" else "Main menu") {
                    if (!game.over && game.sliced > 0) store.record(game) // keep the coins already shown
                    quit()
                }
            }
        }
    }
}
