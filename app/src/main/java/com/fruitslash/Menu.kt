package com.fruitslash

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

private val gold = Color(0xFFFFD43B)

@Composable fun Menu(store: Store, onPlay: (Mode) -> Unit, onGo: (Screen) -> Unit) {
    val loop = rememberInfiniteTransition(label = "menu")
    val time by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "drift")
    val pulse by loop.animateFloat(0.97f, 1.04f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse")
    val done = remember { challenges(today()).withIndex().count { store.progress(today(), it.index) >= it.value.target } }

    Box(Modifier.fillMaxSize()) {
        // wooden board with fruit drifting upwards
        Canvas(Modifier.fillMaxSize()) {
            val k = size.height / SIDE
            val w = size.width / k
            scale(k, Offset.Zero) {
                wood(w, SIDE)
                Fruit.entries.forEachIndexed { i, f ->
                    val y = SIDE + 80 - ((time + i * 0.0625f) % 1f) * (SIDE + 160)
                    translate(30f + (i * 137) % (w - 60), y) {
                        rotate(time * 360f * (if (i % 2 == 0) 1 else -1) + i * 50, Offset.Zero) {
                            scale(0.75f, Offset.Zero) { fruit(f, i % 3 == 0) }
                        }
                    }
                }
            }
            drawRect(Color(0x99000000))
        }
        // landscape: wallet and logo on the left, modes and tiles on the right
        Row(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(0.85f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            // wallet
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0xDD2B1208)).border(2.dp, gold, RoundedCornerShape(50))
                    .clickable { onGo(Screen.Shop) }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(24.dp)) {
                        drawCircle(Color(0xFFB7791F))
                        drawCircle(gold, size.minDimension * 0.38f)
                        drawCircle(Color(0xFFFFF3B0), size.minDimension * 0.14f, center * 0.75f)
                    }
                    Spacer(Modifier.width(8.dp))
                    Label("${store.coins}", 22, gold)
                    Spacer(Modifier.width(8.dp))
                    Label("+", 22, Color(0xFF3DE08A))
                }
            }
            // logo
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    translate(center.x, center.y) {
                        scale(density * 1.9f * pulse, Offset.Zero) {
                            knife(Offset.Zero, -28f, Color(Blade.entries[store.blade].tint))
                        }
                    }
                }
                Column(Modifier.scale(pulse), horizontalAlignment = Alignment.CenterHorizontally) {
                    Logo("FRUIT", Color(0xFFFF4D4D))
                    Logo("SLASH", Color(0xFF6BE04B))
                    Label("Blade: ${Blade.entries[store.blade].title}", 13)
                }
            }
            }
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.Center) {
            // modes
            Box(Modifier.fillMaxWidth().padding(5.dp).panel(Leaf).clickable { onGo(Screen.Stages) }.padding(10.dp), Alignment.Center) {
                Label("🗺️  STAGES   ${store.cleared()}/$STAGES", 22, gold)
            }
            Mode.entries.filter { it != Mode.Stage }.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth()) {
                    pair.forEach { m -> ModeCard(m, store.scores(m).firstOrNull() ?: 0, Modifier.weight(1f)) { onPlay(m) } }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Tile("🎯", "Daily $done/3", Modifier.weight(1f)) { onGo(Screen.Daily) }
                Tile("🗡️", "Blades", Modifier.weight(1f)) { onGo(Screen.Shop) }
                Tile("🏆", "Scores", Modifier.weight(1f)) { onGo(Screen.Scores) }
                Tile("⚙️", "Settings", Modifier.weight(1f)) { onGo(Screen.Settings) }
            }
            }
        }
    }
}

/** Outlined arcade lettering: a dark stroke under a gradient fill. */
@Composable private fun Logo(text: String, color: Color) = Box {
    val base = TextStyle(fontSize = 68.sp, fontWeight = FontWeight.Black)
    Text(text, style = base.copy(color = Color(0xFF2B0A02), drawStyle = Stroke(22f, join = StrokeJoin.Round)))
    Text(text, style = base.copy(brush = Brush.verticalGradient(listOf(gold, color))))
}

@Composable private fun ModeCard(m: Mode, best: Int, modifier: Modifier, onClick: () -> Unit) {
    val (color, icon) = when (m) {
        Mode.Classic -> Color(0xFFE5383B) to Fruit.Apple
        Mode.Arcade -> Color(0xFF7B3FE4) to Fruit.Pineapple
        Mode.Zen -> Color(0xFF12965A) to Fruit.Kiwi
        Mode.Endless -> Color(0xFF1677D2) to Fruit.Orange
        Mode.Stage -> Color(0xFFB7791F) to Fruit.Banana
    }
    Column(modifier.padding(5.dp).shadow(8.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp))
        .background(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.25f), lerp(color, Color.Black, 0.3f))))
        .border(2.dp, Color(0x88FFFFFF), RoundedCornerShape(22.dp))
        .clickable(onClick = onClick).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.fillMaxWidth().height(46.dp)) {
            translate(center.x, center.y) { scale(density * 0.6f, Offset.Zero) { fruit(icon, m == Mode.Zen) } }
        }
        Label(m.title, 22)
        Label("Best $best", 13, gold)
    }
}

@Composable private fun Tile(icon: String, text: String, modifier: Modifier, onClick: () -> Unit) =
    Column(modifier.padding(4.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xDD2B1208))
        .border(2.dp, Color(0xFFB7791F), RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(icon, fontSize = 24.sp)
        Label(text, 12)
    }
