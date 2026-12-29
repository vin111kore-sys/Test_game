package com.fruitslash

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.graphics.Paint
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 34f; isFakeBoldText = true }

private val drop = Path().apply { moveTo(-3.2f, 0f); quadraticTo(-1f, -1f, 0f, -1f); cubicTo(1.35f, -1f, 1.35f, 1f, 0f, 1f); quadraticTo(-1f, 1f, -3.2f, 0f) }

/** Pre-rendered art. Each image covers 150 x 150 world units, centred on the object. */
object Sprites {
    private val images = HashMap<String, ImageBitmap>()
    fun load(res: Resources, pkg: String) {
        val names = Fruit.entries.flatMap { listOf(it.name.lowercase(), it.name.lowercase() + "_cut") } +
            Blade.entries.indices.map { "knife$it" }
        for (n in names) images[n] = BitmapFactory.decodeResource(res, res.getIdentifier(n, "drawable", pkg)).asImageBitmap()
    }
    operator fun get(n: String) = images.getValue(n)
}

private fun DrawScope.sprite(name: String, alpha: Float = 1f, filter: ColorFilter? = null) =
    drawImage(Sprites[name], dstOffset = IntOffset(-75, -75), dstSize = IntSize(150, 150),
        alpha = alpha, colorFilter = filter, filterQuality = FilterQuality.Medium)

fun DrawScope.fruit(f: Fruit, cutFace: Boolean) = sprite(f.name.lowercase() + if (cutFace) "_cut" else "")

fun DrawScope.wood(w: Float, h: Float) {
    for (i in 0..(w / 80).toInt()) {
        val x = i * 80f
        drawRect(Color(if (i % 2 == 0) 0xFF9C4A1A else 0xFF8A3E14), Offset(x, 0f), Size(80f, h))
        drawLine(Color(0xFF4A1E08), Offset(x, 0f), Offset(x, h), 3f)
        for (j in 1..3) drawLine(Color(0x22000000), Offset(x + j * 16, (i * 97f + j * 131) % h), Offset(x + j * 16, (i * 97f + j * 131) % h + 160), 2f)
    }
    drawRect(Brush.radialGradient(listOf(Color(0x33FFC15E), Color(0xAA1C0700)), Offset(w / 2, h / 2), w * 0.6f), size = Size(w, h))
}

fun DrawScope.knife(at: Offset, angle: Float, tint: Color) = withTransform({
    translate(at.x, at.y); rotate(angle, Offset.Zero)
    if (angle > 90f || angle < -90f) scale(1f, -1f, Offset.Zero)
}) {
    sprite("knife" + Blade.entries.indexOfFirst { Color(it.tint) == tint }.coerceAtLeast(0))
}

fun DrawScope.world(g: Game) {
    g.splats.forEach { s ->
        val c = s.color.copy(alpha = 0.55f * s.life.coerceAtMost(1f))
        drawCircle(c, s.r * 0.6f, s.at)
        for (i in 0..11) {
            val d = Offset(cos(i * 0.52f), sin(i * 0.52f)) * (s.r * (0.6f + (i * 7 % 10) / 10f))
            drawCircle(c, 3f + i * 5 % 8, s.at + d)
            if (i % 4 == 0) drawLine(c, s.at, s.at + d, 4f, StrokeCap.Round)
        }
        for (i in -1..1) {
            val top = s.at + Offset(i * s.r * 0.4f, s.r * 0.3f)
            val end = top + Offset(0f, (2.5f - s.life) * (22 + i * 8))
            drawLine(c, top, end, 4f, StrokeCap.Round)
            drawCircle(c, 3.5f, end)
        }
    }
    g.bodies.forEach { b ->
        withTransform({ translate(b.x, b.y) }) {
            val f = b.fruit
            if (b.power == 1 || b.power == 2) drawCircle(Brush.radialGradient(listOf(
                if (b.power == 1) Color(0xFF4FE3FF) else Color(0xFFFFE600), Color.Transparent), Offset.Zero, 70f), 70f, Offset.Zero)
            if (f == null && b.power == 4) rotate(b.angle, Offset.Zero) {
                // a bundle of three firecrackers
                for (x in -1..1) {
                    drawRoundRect(Color(if (x == 0) 0xFFFF2D3F else 0xFFC4132B), Offset(x * 17f - 8, -26f), Size(16f, 54f), CornerRadius(5f))
                    drawRect(Color(0xFFFFD43B), Offset(x * 17f - 8, -18f), Size(16f, 6f))
                    drawRect(Color(0xFFFFD43B), Offset(x * 17f - 8, 14f), Size(16f, 6f))
                    drawLine(Color(0xFFC9A36A), Offset(x * 17f, -26f), Offset(x * 6f, -42f), 3f)
                }
                drawCircle(Color(0x88FFE066), 9f + (b.angle.toInt() and 3), Offset(0f, -43f))
                drawCircle(Color.White, 4f, Offset(0f, -43f))
            } else if (f == null) {
                drawCircle(Color(0x55FF3030), 39f, Offset.Zero)
                drawCircle(Color(0xFF171717), 30f, Offset.Zero)
                drawCircle(Color.White, 13f, Offset(0f, -3f))
                drawRoundRect(Color.White, Offset(-8f, 5f), Size(16f, 10f), CornerRadius(3f))
                for (x in intArrayOf(-5, 5)) drawCircle(Color.Black, 4f, Offset(x.toFloat(), -3f))
                drawCircle(Color.White.copy(alpha = 0.35f), 5f, Offset(-17f, -17f))
                drawLine(Color(0xFFC9A36A), Offset(0f, -30f), Offset(10f, -45f), 5f)
                drawCircle(Color.Yellow, 4f + (b.angle.toInt() and 3), Offset(10f, -45f))
            } else if (b.half == 0) {
                translate(9f, 14f) { rotate(b.angle, Offset.Zero) { sprite(f.name.lowercase(), 0.3f, ColorFilter.tint(Color.Black)) } }
                rotate(b.angle, Offset.Zero) { fruit(f, false) }
            }
            else rotate(b.cut + b.angle * 0.15f * b.half, Offset.Zero) {
                clipRect(-90f, if (b.half < 0) -90f else 0f, 90f, if (b.half < 0) 0f else 90f) {
                    rotate(b.angle - b.cut, Offset.Zero) { fruit(f, false) }
                }
                scale(1f, 0.52f, Offset.Zero) { rotate(b.angle - b.cut, Offset.Zero) { fruit(f, true) } }
            }
        }
    }
    g.particles.forEach { p ->
        val alpha = (p.life * 2.5f).coerceIn(0f, 1f)
        withTransform({
            translate(p.x, p.y); rotate(Math.toDegrees(atan2(p.vy, p.vx).toDouble()).toFloat(), Offset.Zero)
            scale(p.size, p.size, Offset.Zero)
        }) {
            drawPath(drop, p.color, alpha)
            drawCircle(Color.White, 0.3f, Offset(0.2f, -0.35f), alpha * 0.8f)
        }
    }
    g.flyers.forEach { c ->
        if (c.t >= 0f) {
            val u = c.t * c.t
            val mid = Offset(c.from.x + 90f, c.from.y - 60f)
            val at = c.from * ((1 - u) * (1 - u)) + mid * (2 * u * (1 - u)) + g.wallet * (u * u)
            withTransform({ translate(at.x, at.y); scale(0.35f + 0.65f * abs(cos(c.t * 14f)), 1f, Offset.Zero) }) {
                drawCircle(Color(0x66FFE066), 17f, Offset.Zero)
                drawCircle(Color(0xFFB7791F), 12f, Offset.Zero)
                drawCircle(Color(0xFFFFD43B), 9.5f, Offset.Zero)
                drawCircle(Color(0xFFFFF3B0), 3.5f, Offset(-2f, -2f))
            }
        }
    }
    g.popups.forEach {
        text.color = android.graphics.Color.argb((it.life * 255).toInt().coerceIn(0, 255), 255, 230, 90)
        drawContext.canvas.nativeCanvas.drawText(it.text, it.at.x.coerceIn(120f, g.width - 120f), it.at.y - (1 - it.life) * 50, text)
    }
}
