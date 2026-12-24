package com.fruitslash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.*
import java.util.TimeZone

/** total = progress adds up over the day; otherwise it is the best single game. */
class Challenge(val text: String, val target: Int, val reward: Int, val total: Boolean, val value: (Game) -> Int)

private val pool = listOf(
    Challenge("Slice 100 fruit", 100, 40, true) { it.sliced },
    Challenge("Slice 25 oranges", 25, 50, true) { it.counts[Fruit.Orange.ordinal] },
    Challenge("Score 40 in one game", 40, 40, false) { it.score },
    Challenge("Make a 4 fruit combo", 4, 30, false) { it.bestCombo },
    Challenge("Play 3 games", 3, 25, true) { 1 },
    Challenge("Slice 15 watermelons", 15, 45, true) { it.counts[Fruit.Watermelon.ordinal] },
    Challenge("Score 30 with no bomb hit (not Zen)", 30, 60, false) { if (it.bombsHit == 0 && it.mode != Mode.Zen) it.score else 0 },
    Challenge("Slice 20 strawberries", 20, 45, true) { it.counts[Fruit.Strawberry.ordinal] }
)

/** Day number in the phone's time zone, so challenges change at local midnight. */
fun today(): Long {
    val now = System.currentTimeMillis()
    return (now + TimeZone.getDefault().getOffset(now)) / 86_400_000L
}

fun challenges(day: Long) = listOf(0, 3, 5).map { pool[((day + it) % pool.size).toInt()] }

@Composable fun DailyScreen(store: Store, back: () -> Unit) = Page {
    val day = today()
    Label("Daily challenges", 30)
    Label("New ones every day at midnight", 13)
    challenges(day).forEachIndexed { i, c ->
        val done = store.progress(day, i).coerceAtMost(c.target)
        Column(Modifier.fillMaxWidth().padding(6.dp).background(Color(0xCC2B1208), RoundedCornerShape(16.dp)).padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Label(c.text, 17)
            LinearProgressIndicator({ done.toFloat() / c.target }, Modifier.fillMaxWidth().padding(8.dp))
            Label(if (done >= c.target) "Done! +${c.reward} coins" else "$done/${c.target}  •  ${c.reward} coins", 14, Color(0xFFFFE15A))
        }
    }
    Label("Wallet: ${store.coins} coins", 18)
    Choice("Back", back)
}
