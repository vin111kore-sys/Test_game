package com.fruitslash

import android.content.Context

class Store(context: Context) {
    private val p = context.getSharedPreferences("fruit_slash", Context.MODE_PRIVATE)
    var music: Boolean get() = p.getBoolean("music", true); set(v) = p.edit().putBoolean("music", v).apply()
    var sfx: Boolean get() = p.getBoolean("sfx", true); set(v) = p.edit().putBoolean("sfx", v).apply()
    var blade: Int get() = p.getInt("blade", 0); set(v) = p.edit().putInt("blade", v).apply()
    var coins: Int get() = p.getInt("coins", 0); set(v) = p.edit().putInt("coins", v).apply()
    private var owned: Int get() = p.getInt("owned", 1); set(v) = p.edit().putInt("owned", v).apply()
    fun owns(b: Blade) = owned and (1 shl b.ordinal) != 0
    fun unlocked(b: Blade) = stat(b.stat) >= b.target
    fun buy(b: Blade) {
        if (owns(b) || !unlocked(b) || coins < b.price) return
        coins -= b.price
        owned = owned or (1 shl b.ordinal)
        blade = b.ordinal
    }
    fun scores(m: Mode) = p.getString(m.name, "")!!.split(",").mapNotNull { it.toIntOrNull() }
    fun stat(key: String) = p.getInt(key, 0)
    fun stars(n: Int) = p.getInt("star$n", 0)
    fun cleared() = (1..STAGES).takeWhile { stars(it) > 0 }.size
    private fun finishStage(g: Game): Int {
        if (g.mode != Mode.Stage) return 0
        val old = stars(g.stage)
        val new = g.stars
        if (new <= old) return 0
        p.edit().putInt("star${g.stage}", new).apply()
        return (new - old) * 10 + if (old == 0) 20 else 0
    }

    fun progress(day: Long, i: Int) = if (p.getLong("day", 0) == day) p.getInt("daily$i", 0) else 0

    private fun updateDaily(g: Game): Int {
        val day = today()
        val edit = p.edit()
        var reward = 0
        challenges(day).forEachIndexed { i, c ->
            val old = progress(day, i)
            val new = if (c.total) old + c.value(g) else maxOf(old, c.value(g))
            if (old < c.target && new >= c.target) reward += c.reward
            edit.putInt("daily$i", new)
        }
        edit.putLong("day", day).apply()
        return reward
    }

    /** Saves a finished game and returns the daily challenge coins it earned. */
    fun record(g: Game): Int {
        val reward = updateDaily(g) + finishStage(g)
        val top = (scores(g.mode) + g.score).sortedDescending().take(5)
        coins += g.coins + reward
        p.edit().putString(g.mode.name, top.joinToString(","))
            .putInt("games", stat("games") + 1).putInt("fruit", stat("fruit") + g.sliced)
            .putInt("bombs", stat("bombs") + g.bombsHit).putInt("combo", maxOf(stat("combo"), g.bestCombo))
            .apply()
        return reward
    }
}

/** A blade goes on sale once its target is met, and is then bought with coins. */
enum class Blade(val title: String, val tint: Long, val price: Int, val stat: String, val target: Int, val goal: String, val power: String) {
    Steel("Steel", 0xFF8795A1, 0, "fruit", 0, "", "A trusty starter"),
    Ocean("Frost Edge", 0xFF0A84FF, 60, "fruit", 50, "Slice 50 fruit", "Freeze lasts 8 seconds"),
    Jade("Jade Fang", 0xFF12B76A, 120, "combo", 4, "Make a 4 fruit combo", "Double Points lasts 14 seconds"),
    Time("Hourglass", 0xFFFF8A00, 200, "games", 10, "Play 10 games", "Fruit moves 15% slower"),
    Gold("Sun Sabre", 0xFFFFC400, 300, "fruit", 500, "Slice 500 fruit", "Earns double coins"),
    Royal("Royal Storm", 0xFFA23BEC, 500, "fruit", 1000, "Slice 1000 fruit", "Fruit Blast at 18 fruit")
}
