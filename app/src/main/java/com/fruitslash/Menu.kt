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
                    .clickable { onGo(Screen.Shop) }.padding(horizontal = 10.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(16.dp)) {
                        drawCircle(Color(0xFFB7791F))
                        drawCircle(gold, size.minDimension * 0.38f)
                        drawCircle(Color(0xFFFFF3B0), size.minDimension * 0.14f, center * 0.75f)
                    }
                    Spacer(Modifier.width(8.dp))
                    Label("${store.coins}", 14, gold)
                    Spacer(Modifier.width(8.dp))
                    Label("+", 14, Color(0xFF3DE08A))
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
            // weights share the height, so nothing is ever cut off
            Column(Modifier.weight(1.1f).fillMaxHeight(), Arrangement.spacedBy(8.dp)) {
                Box(Modifier.fillMaxWidth().panel(Leaf).clickable { onGo(Screen.Stages) }.padding(vertical = 6.dp), Alignment.Center) {
                    Label("🗺️  STAGES   ${store.cleared()}/$STAGES", 18, gold)
                }
                Mode.entries.filter { it != Mode.Stage }.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().weight(1f), Arrangement.spacedBy(8.dp)) {
                        pair.forEach { m -> ModeCard(m, store.scores(m).firstOrNull() ?: 0, Modifier.weight(1f).fillMaxHeight()) { onPlay(m) } }
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    Tile("🎯", "$done/3", Modifier.weight(1f)) { onGo(Screen.Daily) }
                    Tile("🗡️", "Blades", Modifier.weight(1f)) { onGo(Screen.Shop) }
                    Tile("🏆", "Scores", Modifier.weight(1f)) { onGo(Screen.Scores) }
                    Tile("⚙️", "Set", Modifier.weight(1f)) { onGo(Screen.Settings) }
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

/** Glossy card: sunburst behind a big cut fruit, outlined title and a best-score badge. */
@Composable private fun ModeCard(m: Mode, best: Int, modifier: Modifier, onClick: () -> Unit) {
    val (color, icon, hint) = when (m) {
        Mode.Classic -> Triple(Color(0xFFFF3D4F), Fruit.Watermelon, "3 lives")
        Mode.Arcade -> Triple(Color(0xFF9B4DFF), Fruit.Orange, "60 sec rush")
        Mode.Zen -> Triple(Color(0xFF00B86B), Fruit.Kiwi, "No bombs")
        else -> Triple(Color(0xFF1E90FF), Fruit.Apple, "No limits")
    }
    val shape = RoundedCornerShape(20.dp)
    Box(modifier.shadow(10.dp, shape).clip(shape)
        .background(Brush.linearGradient(listOf(lerp(color, Color.White, 0.3f), color, lerp(color, Color.Black, 0.55f))))
        .border(3.dp, Brush.verticalGradient(listOf(Color(0xFFFFF3B0), Color(0xFFB7791F))), shape)
        .clickable(onClick = onClick)) {
        Canvas(Modifier.fillMaxSize()) {
            val at = Offset(size.width * 0.8f, size.height * 0.5f)
            for (i in 0 until 12) drawArc(Color.White.copy(alpha = 0.13f), i * 30f, 14f, true,
                at - Offset(size.width, size.width), androidx.compose.ui.geometry.Size(size.width * 2, size.width * 2))
            drawCircle(Color.White.copy(alpha = 0.25f), size.height * 0.36f, at)
            translate(at.x, at.y) { rotate(-18f, Offset.Zero) { scale(size.height / 105f, Offset.Zero) { fruit(icon, true) } } }
        }
        Column(Modifier.align(Alignment.CenterStart).padding(start = 12.dp)) {
            val title = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Black)
            Box {
                Text(m.title.uppercase(), style = title.copy(color = Color(0xAA000000), drawStyle = Stroke(10f, join = StrokeJoin.Round)))
                Text(m.title.uppercase(), style = title.copy(color = Color.White))
            }
            Label(hint, 11, Color(0xFFFFF3B0))
            Box(Modifier.padding(top = 3.dp).background(Color(0x99000000), shape).padding(horizontal = 8.dp)) { Label("★ $best", 12, gold) }
        }
    }
}

@Composable private fun Tile(icon: String, text: String, modifier: Modifier, onClick: () -> Unit) =
    Box(modifier.padding(horizontal = 3.dp).panel(Color(0xFFB7791F)).clickable(onClick = onClick).padding(vertical = 5.dp), Alignment.Center) {
        Label("$icon $text", 12)
    }
