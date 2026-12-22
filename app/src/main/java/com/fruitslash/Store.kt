package com.fruitslash

import android.content.Context

class Store(context: Context) {
    private val p = context.getSharedPreferences("fruit_slash", Context.MODE_PRIVATE)
    var music: Boolean get() = p.getBoolean("music", true); set(v) = p.edit().putBoolean("music", v).apply()
    var sfx: Boolean get() = p.getBoolean("sfx", true); set(v) = p.edit().putBoolean("sfx", v).apply()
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
