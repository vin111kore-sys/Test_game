package com.fruitslash

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.*

const val STAGES = 24
private val starters = listOf(Fruit.Apple, Fruit.Orange, Fruit.Banana, Fruit.Watermelon)

/** One new fruit after every second stage, in this order. */
val rewards = listOf(Fruit.Strawberry, Fruit.Lemon, Fruit.Kiwi, Fruit.GreenApple, Fruit.Pineapple, Fruit.Cherry,
    Fruit.Peach, Fruit.Grapes, Fruit.Mango, Fruit.Coconut, Fruit.Pomegranate, Fruit.DragonFruit)

fun fruitsAfter(cleared: Int) = starters + rewards.take(cleared / 2)

/** Stages rotate through three goals: fruit sliced, score, and number of combos. */
class Goal(n: Int) {
    val kind = n % 3
    private val thrown = 45f / maxOf(0.65f, 1.12f - n * 0.02f) * (2f + (1 + n / 10) / 2f)
    private val slices = (thrown * (0.6f + n * 0.01f)).toInt()
    val target = when (kind) { 1 -> slices; 2 -> slices * 13 / 10; else -> 6 + n * 4 / 5 }
    val unit = when (kind) { 1 -> "fruit"; 2 -> "points"; else -> "combos" }
    fun value(g: Game) = when (kind) { 1 -> g.sliced - g.lost; 2 -> g.score; else -> g.combos }
    fun need(star: Int) = if (kind == 0) target + (star - 1) * 3 else target * (93 + 7 * star) / 100
}

@Composable fun StageMap(store: Store, back: () -> Unit, play: (Int) -> Unit) {
    val cleared = store.cleared()
    Frame("Stages", back, "★ ${(1..STAGES).sumOf { store.stars(it) }}/${STAGES * 3}") {
        (1..STAGES).chunked(8).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { n ->
                    val open = n <= cleared + 1
                    Column(Modifier.weight(1f).padding(4.dp).height(62.dp)
                        .panel(if (n == cleared + 1) Leaf else if (open) Gold else Color.Gray)
                        .clickable(enabled = open) { play(n) },
                        Arrangement.Center, Alignment.CenterHorizontally) {
                        Label(if (open) "$n" else "🔒", 20)
                        if (open) Label("★".repeat(store.stars(n)) + "☆".repeat(3 - store.stars(n)), 13, Gold)
                    }
                }
            }
        }
        val next = rewards.getOrNull(cleared / 2)
        if (next != null) Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(64.dp)) {
                translate(center.x, center.y) { scale(density * 0.55f, Offset.Zero) { fruit(next, false) } }
            }
            Label("Clear stage ${(cleared / 2 + 1) * 2} to unlock ${next.name}", 16, Gold)
        } else Label("All 16 fruits unlocked!", 18, Gold)
    }
}
