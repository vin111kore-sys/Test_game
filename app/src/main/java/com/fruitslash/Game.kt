package com.fruitslash

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.*
import kotlin.random.Random

/** World units along the short (vertical) side of the screen. */
const val SIDE = 540f
private const val G = 470f

enum class Mode(val title: String, val seconds: Int, val rule: String) {
    Classic("Classic", 0, "3 lives. Bombs end the run."),
    Arcade("Arcade", 60, "60 seconds. Bombs cost 10."),
    Zen("Zen", 90, "90 seconds. No bombs."),
    Endless("Endless", 0, "No timer. Finish from pause."),
    Stage("Stage", 45, "Reach the goal in time.")
}
enum class Fruit(val skin: Long, val flesh: Long, val r: Float, val juice: Long) {
    Apple(0xFFE5383B, 0xFFFFF1C9, 32f, 0xFFF4D35E), Watermelon(0xFF2D8A46, 0xFFFF4D6D, 46f, 0xFFFF1744),
    Orange(0xFFFF9500, 0xFFFFC65C, 33f, 0xFFFF9100), Banana(0xFFFFD93D, 0xFFFFF4B8, 40f, 0xFFFFE066),
    Pineapple(0xFFE9A820, 0xFFFFE566, 42f, 0xFFFFD000), Strawberry(0xFFF01E4F, 0xFFFF8FA3, 28f, 0xFFE8003A),
    Kiwi(0xFF8B5E34, 0xFF9BD64A, 29f, 0xFF7CD321),
    Mango(0xFFFFB300, 0xFFFFD040, 36f, 0xFFFFA000), Coconut(0xFF6B4423, 0xFFF5F5EF, 39f, 0xFFF4F4EC),
    DragonFruit(0xFFE2146E, 0xFFF6F4F2, 36f, 0xFFFF2E93), Grapes(0xFF7B2D9E, 0xFFCDE08A, 36f, 0xFF9B3FD0),
    Cherry(0xFFB3001B, 0xFFE8304A, 34f, 0xFFC4002E), Lemon(0xFFFFE119, 0xFFFFF27A, 33f, 0xFFFFF04D),
    Pomegranate(0xFFA50F28, 0xFFC8052D, 36f, 0xFFD6002F), GreenApple(0xFF82C323, 0xFFF0F5C0, 32f, 0xFFD4EC5A),
    Peach(0xFFFFAF5A, 0xFFFFBE46, 34f, 0xFFFFA646)
}
enum class Sfx { Launch, Slice, Bomb, Combo, Coin }

/** A coin flying from a cut fruit to the wallet; t runs from 0 to 1 (negative = waiting). */
class Coin(val from: Offset, var t: Float)

/** A fruit, bomb (fruit == null) or sliced half (half = -1 or 1). */
class Body(val fruit: Fruit?, var x: Float, var y: Float, var vx: Float, var vy: Float,
           var spin: Float, var angle: Float = 0f, val half: Int = 0, val cut: Float = 0f,
           val power: Int = 0) // 1 freeze, 2 double, 3 blast fruit
class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val size: Float, val color: Color)
class Splat(val at: Offset, val color: Color, val r: Float, var life: Float = 2.5f)
class Popup(val text: String, val at: Offset, var life: Float = 1f)

class Game(val mode: Mode, private val blade: Blade, val stage: Int,
           private val fruits: List<Fruit>, private val play: (Sfx) -> Unit) {
    val height = SIDE
    var width = 890f
    val bodies = ArrayList<Body>()
    val particles = ArrayList<Particle>()
    val splats = ArrayList<Splat>()
    val popups = ArrayList<Popup>()
    var score by mutableIntStateOf(0); private set
    var lives by mutableIntStateOf(3); private set
    var seconds by mutableIntStateOf(mode.seconds); private set
    var over by mutableStateOf(false); private set
    var flash = 0f
    var combos by mutableIntStateOf(0); private set
    /** Fruit taken off the stage count by crackers. */
    var lost by mutableIntStateOf(0); private set
    private var timeUp = false
    val goal = Goal(stage)
    /** 0 = failed. Stars only count when the full time was survived. */
    val stars get() = if (!timeUp) 0 else (1..3).count { goal.value(this) >= goal.need(it) }
    val flyers = ArrayList<Coin>()
    var wallet = Offset(40f, 110f)
    var landed by mutableIntStateOf(0); private set
    private var minted = 0

    private fun mint(at: Offset) {
        var i = 0
        while (minted < coins) { flyers += Coin(at, -0.12f * i++); minted++ }
    }
    val blastTarget = if (blade == Blade.Royal) 18 else 25
    val coins get() = (sliced / 2 + bestCombo * 2) * (if (blade == Blade.Gold) 2 else 1)
    var freeze = 0f; var doubled = 0f; var blast = 0f
    var charge by mutableIntStateOf(0); private set
    val counts = IntArray(Fruit.entries.size)
    var sliced = 0; var bombsHit = 0; var bestCombo = 0
    private var elapsed = 0f
    private var wait = 0.6f
    private var combo = 0
    private var comboTime = 0f
    private var comboAt = Offset.Zero

    fun update(dt: Float) {
        flash = max(0f, flash - dt * 2)
        for (p in particles) { p.x += p.vx * dt; p.y += p.vy * dt; p.vy += G * dt; p.life -= dt }
        particles.removeAll { it.life <= 0 }
        splats.forEach { it.life -= dt }; splats.removeAll { it.life <= 0 }
        popups.forEach { it.life -= dt }; popups.removeAll { it.life <= 0 }
        for (c in flyers) c.t += dt * 1.5f
        val arrived = flyers.count { it.t >= 1f }
        if (arrived > 0) { flyers.removeAll { it.t >= 1f }; landed += arrived; play(Sfx.Coin) }
        freeze -= dt; doubled -= dt; blast -= dt
        val step = dt * (if (freeze > 0) 0.4f else 1f) * (if (blade == Blade.Time) 0.85f else 1f)
        val it = bodies.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b.x += b.vx * step; b.y += b.vy * step; b.vy += G * step; b.angle += b.spin * step
            if (b.y > height + 80 && b.vy > 0) {
                it.remove()
                if (mode == Mode.Classic && b.fruit != null && b.half == 0 && b.power != 3 && !over && --lives <= 0) finish()
            }
        }
        if (comboTime > 0) { comboTime -= dt; if (comboTime <= 0) endCombo() }
        if (over) return
        elapsed += step
        if (mode.seconds > 0) {
            seconds = max(0, ceil(mode.seconds - elapsed).toInt())
            if (seconds == 0) { finish(); timeUp = true; return }
        }
        wait -= step
        if (blast > 0) {
            if (wait <= 0) { spawn(true); wait = 0.18f }
        } else if (wait <= 0) {
            val count = if (mode == Mode.Stage) 2 + Random.nextInt(2 + stage / 10)
                else 1 + Random.nextInt(min(4, 2 + (elapsed / 20).toInt()))
            repeat(count) { spawn(false) }
            wait = if (mode == Mode.Stage) max(0.65f, 1.12f - stage * 0.02f) else max(0.9f, 1.9f - elapsed * 0.012f)
            play(Sfx.Launch)
        }
    }

    private fun spawn(blasting: Boolean) {
        val x = 80 + Random.nextFloat() * (width - 160)
        val rise = height * (0.6f + Random.nextFloat() * 0.25f)
        val bomb = !blasting && mode != Mode.Zen && Random.nextFloat() < (if (mode == Mode.Stage) 0.07f + stage * 0.002f else 0.13f)
        val cracker = !bomb && !blasting && mode != Mode.Zen && Random.nextFloat() < 0.07f
        bodies += Body(if (bomb || cracker) null else fruits.random(), x, height + 45,
            (width / 2 - x) * 0.25f + Random.nextFloat() * 60 - 30, -sqrt(2 * G * rise), Random.nextFloat() * 240 - 120,
            power = if (cracker) 4 else if (blasting) 3 else if (!bomb && Random.nextFloat() < 0.07f) 1 + Random.nextInt(2) else 0)
    }

    fun swipe(a: Offset, b: Offset) {
        val d = b - a
        if (over || d.getDistance() < 2f) return
        for (body in bodies.toList()) {
            if (over) return
            if (body.half != 0 || body !in bodies) continue
            val c = Offset(body.x, body.y)
            val t = (((c - a).x * d.x + (c - a).y * d.y) / d.getDistanceSquared()).coerceIn(0f, 1f)
            if ((a + d * t - c).getDistance() > (body.fruit?.r ?: 30f)) continue
            bodies.remove(body)
            val f = body.fruit
            if (f == null) { if (body.power == 4) crack(c) else explode(c); continue }
            val cut = atan2(d.y, d.x)
            for (side in intArrayOf(-1, 1)) bodies += Body(f, body.x, body.y,
                body.vx - sin(cut) * 110 * side, body.vy * 0.4f + cos(cut) * 110 * side,
                side * 150f, body.angle, side, Math.toDegrees(cut.toDouble()).toFloat())
            burst(c, Color(f.juice), 40)
            if (splats.size > 12) splats.removeAt(0)
            splats += Splat(c, Color(f.juice), f.r)
            body.fruit?.let { counts[it.ordinal]++ }
            score += if (doubled > 0) 2 else 1; sliced++
            if (body.power == 1) { freeze = if (blade == Blade.Ocean) 8f else 5f; popups += Popup("FREEZE!", c) }
            if (body.power == 2) { doubled = if (blade == Blade.Jade) 14f else 8f; popups += Popup("DOUBLE POINTS!", c) }
            if (body.power != 3 && blast <= 0 && ++charge >= blastTarget) {
                charge = 0; blast = 5f; wait = 0f; score += 20
                bodies.removeAll { it.fruit == null }
                popups += Popup("FRUIT BLAST! +20", Offset(width / 2, height / 2)); play(Sfx.Combo)
            }
            combo++; comboTime = 0.22f; comboAt = c
            play(Sfx.Slice)
            mint(c)
        }
    }

    private fun endCombo() {
        if (combo >= 3) {
            score += combo; bestCombo = max(bestCombo, combo); combos++
            popups += Popup("COMBO x$combo  +$combo", comboAt); play(Sfx.Combo)
            mint(comboAt)
        }
        combo = 0
    }

    private fun burst(at: Offset, color: Color, n: Int) = repeat(n) {
        if (particles.size < 250) {
            val a = Random.nextFloat() * 6.28f; val s = 40 + Random.nextFloat() * 220
            particles += Particle(at.x, at.y, cos(a) * s, sin(a) * s, 0.4f + Random.nextFloat() * 0.5f, 2 + Random.nextFloat() * 4, color)
        }
    }

    /** A cracker costs 10 points and 10 fruit (2 combos in combo stages) but does not end the game. */
    private fun crack(at: Offset) {
        play(Sfx.Bomb); flash = 0.4f; combo = 0
        for (color in listOf(0xFFFF3D4F, 0xFFFFD43B, 0xFF4FE3FF, 0xFF6BE04B)) burst(at, Color(color), 16)
        score = max(0, score - 10)
        lost += minOf(10, max(0, sliced - lost))
        combos = max(0, combos - 2)
        popups += Popup("CRACKER  -10", at)
    }

    private fun explode(at: Offset) {
        play(Sfx.Bomb); flash = 1f; bombsHit++; combo = 0
        burst(at, Color(0xFFFFB703), 40); burst(at, Color.DarkGray, 30)
        when (mode) {
            Mode.Classic, Mode.Stage -> finish()
            else -> { score = max(0, score - 10); popups += Popup("-10", at) }
        }
    }

    fun end() { if (!over) finish() }

    private fun finish() { endCombo(); over = true }
}
