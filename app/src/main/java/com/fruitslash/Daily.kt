package com.fruitslash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.*
import androidx.compose.ui.text.style.TextAlign
import java.util.TimeZone

/** total = progress adds up over the day; otherwise it is the best single game. */
class Challenge(val text: String, val target: Int, val reward: Int, val total: Boolean, val value: (Game) -> Int)

private val pool = listOf(
    Challenge("Slice 100 fruit", 100, 40, true) { it.sliced },
    Challenge("Slice 12 oranges", 12, 50, true) { it.counts[Fruit.Orange.ordinal] },
    Challenge("Score 40 in one game", 40, 40, false) { it.score },
    Challenge("Make a 4 fruit combo", 4, 30, false) { it.bestCombo },
    Challenge("Play 3 games", 3, 25, true) { 1 },
    Challenge("Slice 8 watermelons", 8, 45, true) { it.counts[Fruit.Watermelon.ordinal] },
    Challenge("Score 30 with no bomb hit (not Zen)", 30, 60, false) { if (it.bombsHit == 0 && it.mode != Mode.Zen) it.score else 0 },
    Challenge("Slice 10 strawberries", 10, 45, true) { it.counts[Fruit.Strawberry.ordinal] }
)

/** Day number in the phone's time zone, so challenges change at local midnight. */
fun today(): Long {
    val now = System.currentTimeMillis()
    return (now + TimeZone.getDefault().getOffset(now)) / 86_400_000L
}

fun challenges(day: Long) = listOf(0, 3, 5).map { pool[((day + it) % pool.size).toInt()] }

@Composable fun DailyScreen(store: Store, back: () -> Unit) = Frame("Daily challenges", back, "🪙 ${store.coins}") {
    val day = today()
    Row(Modifier.fillMaxWidth()) {
        challenges(day).forEachIndexed { i, c ->
            val done = store.progress(day, i).coerceAtMost(c.target)
            val complete = done >= c.target
            Column(Modifier.weight(1f).padding(6.dp).height(200.dp).panel(if (complete) Leaf else Color(0xFFB7791F)).padding(14.dp),
                Arrangement.SpaceBetween, Alignment.CenterHorizontally) {
                Label(if (complete) "✅" else "🎯", 30)
                Text(c.text, color = Color.White, fontSize = 17.sp, textAlign = TextAlign.Center)
                LinearProgressIndicator({ done.toFloat() / c.target }, Modifier.fillMaxWidth(), color = Leaf)
                Label(if (complete) "Done! +${c.reward}" else "$done/${c.target}  •  🪙 ${c.reward}", 15, Gold)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Label("New challenges every day at midnight", 13)
}
