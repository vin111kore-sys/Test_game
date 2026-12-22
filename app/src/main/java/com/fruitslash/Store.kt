package com.fruitslash

import android.content.Context

class Store(context: Context) {
    private val p = context.getSharedPreferences("fruit_slash", Context.MODE_PRIVATE)
    var music: Boolean get() = p.getBoolean("music", true); set(v) = p.edit().putBoolean("music", v).apply()
    var sfx: Boolean get() = p.getBoolean("sfx", true); set(v) = p.edit().putBoolean("sfx", v).apply()
    var blade: Int get() = p.getInt("blade", 0); set(v) = p.edit().putInt("blade", v).apply()
    fun scores(m: Mode) = p.getString(m.name, "")!!.split(",").mapNotNull { it.toIntOrNull() }
    fun stat(key: String) = p.getInt(key, 0)
    fun record(g: Game) {
        val top = (scores(g.mode) + g.score).sortedDescending().take(5)
        p.edit().putString(g.mode.name, top.joinToString(","))
            .putInt("games", stat("games") + 1).putInt("fruit", stat("fruit") + g.sliced)
            .putInt("bombs", stat("bombs") + g.bombsHit).putInt("combo", maxOf(stat("combo"), g.bestCombo))
            .apply()
    }
}

/** Blades unlock with lifetime fruit sliced. */
enum class Blade(val tint: Long, val need: Int) { Steel(0xFF8795A1, 0), Ocean(0xFF0A84FF, 100), Jade(0xFF12B76A, 300), Royal(0xFFA23BEC, 700) }
