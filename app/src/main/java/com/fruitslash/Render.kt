package com.fruitslash

import android.graphics.Paint
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

private val leaf = Color(0xFF52B847)
private fun path(block: Path.() -> Unit) = Path().apply(block)
private val berry = path { moveTo(0f, 30f); cubicTo(-22f, 16f, -38f, -8f, -24f, -22f); cubicTo(-12f, -30f, 12f, -30f, 24f, -22f); cubicTo(38f, -8f, 22f, 16f, 0f, 30f) }
private val banana = path { moveTo(-42f, -12f); quadraticTo(0f, 18f, 42f, -20f); quadraticTo(22f, 36f, -10f, 26f); quadraticTo(-34f, 18f, -42f, -12f) }
private val blade = path { moveTo(-24f, -10f); lineTo(22f, -10f); quadraticTo(46f, -8f, 56f, 4f); quadraticTo(20f, 12f, -24f, 9f); close() }
private val crown = path { moveTo(-18f, -36f); lineTo(-22f, -66f); lineTo(-6f, -50f); lineTo(0f, -72f); lineTo(8f, -50f); lineTo(22f, -66f); lineTo(18f, -36f); close() }
private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 26f; isFakeBoldText = true }

private val drop = path { moveTo(-3.2f, 0f); quadraticTo(-1f, -1f, 0f, -1f); cubicTo(1.35f, -1f, 1.35f, 1f, 0f, 1f); quadraticTo(-1f, 1f, -3.2f, 0f) }

private fun DrawScope.shape(f: Fruit, b: Brush) {
    when (f) {
        Fruit.Banana -> drawPath(banana, b)
        Fruit.Strawberry -> drawPath(berry, b)
        Fruit.Pineapple -> drawOval(b, Offset(-31f, -42f), Size(62f, 84f))
        else -> drawCircle(b, f.r, Offset.Zero)
    }
}

/** The light stays at the top left of the screen while the fruit spins. */
fun DrawScope.fruit(f: Fruit, cutFace: Boolean, angle: Float = 0f) {
    val a = Math.toRadians(-angle.toDouble())
    val cs = cos(a).toFloat(); val sn = sin(a).toFloat()
    val light = Offset((-cs + sn) * f.r * 0.4f, (-sn - cs) * f.r * 0.4f)
    val skin = Color(f.skin)
    if (f == Fruit.Pineapple) drawPath(crown, Brush.verticalGradient(listOf(leaf, Color(0xFF1F6B2A)), -72f, -36f))
    shape(f, Brush.radialGradient(listOf(lerp(skin, Color.White, 0.45f), skin, lerp(skin, Color.Black, 0.5f)), light, f.r * 1.9f))
    if (cutFace) {
        scale(0.88f, Offset.Zero) { shape(f, SolidColor(lerp(Color(f.flesh), Color.White, 0.65f))) }
        scale(0.78f, Offset.Zero) { shape(f, Brush.radialGradient(listOf(lerp(Color(f.flesh), Color.White, 0.3f), Color(f.flesh), lerp(Color(f.flesh), Color(f.juice), 0.6f)), Offset.Zero, f.r)) }
        if (f == Fruit.Orange || f == Fruit.Kiwi) for (i in 0..9) rotate(i * 36f, Offset.Zero) { drawLine(Color(0xAAFFF6D8), Offset.Zero, Offset(0f, f.r * 0.72f), 1.8f) }
        if (f == Fruit.Kiwi) drawCircle(Color(0xFFF2F7D0), 8f, Offset.Zero)
        if (f == Fruit.Watermelon || f == Fruit.Kiwi || f == Fruit.Apple) for (i in 0..7)
            rotate(i * 45f, Offset.Zero) { drawOval(Color(0xFF32180F), Offset(-2f, f.r * 0.34f), Size(4f, 7f)) }
        drawCircle(Color.White.copy(alpha = 0.6f), 3f, light * 0.6f)
        return
    }
    when (f) {
        Fruit.Watermelon -> for (x in -2..2) drawOval(Color(0xFF145226), Offset(x * 17f - 4, -40f + x * x * 4), Size(8f, 80f - x * x * 8))
        Fruit.Pineapple -> for (i in -2..2) {
            drawLine(Color(0xFF8A5200), Offset(-25f, i * 14f - 12), Offset(25f, i * 14f + 12), 2.5f)
            drawLine(Color(0xFF8A5200), Offset(-25f, i * 14f + 12), Offset(25f, i * 14f - 12), 2.5f)
        }
        Fruit.Orange, Fruit.Kiwi -> for (i in 1..24) drawCircle(Color.Black.copy(alpha = 0.15f), 1.3f,
            Offset(cos(i * 2.4f), sin(i * 2.4f)) * (f.r * 0.18f * sqrt(i.toFloat())))
        Fruit.Strawberry -> {
            for (x in -1..1) for (y in -1..1) drawOval(Color(0xFFFFE08A), Offset(x * 11f + y * 3 - 1.5f, y * 11f - 2), Size(3f, 5f))
            drawOval(leaf, Offset(-18f, -31f), Size(36f, 11f))
        }
        Fruit.Apple -> {
            drawLine(Color(0xFF5A3418), Offset(0f, -27f), Offset(4f, -43f), 4f, StrokeCap.Round)
            drawOval(leaf, Offset(4f, -44f), Size(19f, 10f))
        }
        else -> {}
    }
    // shading over the texture, then a glossy highlight
    shape(f, Brush.radialGradient(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.5f), center = light, radius = f.r * 1.8f))
    val shine = if (f == Fruit.Banana) Offset(8f, 16f) else light * 0.9f
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.75f), Color.Transparent), shine, f.r * 0.35f), f.r * 0.35f, shine)
}

fun DrawScope.wood(h: Float) {
    for (i in 0..5) {
        val x = i * W / 6
        drawRect(Color(if (i % 2 == 0) 0xFF9C4A1A else 0xFF8A3E14), Offset(x, 0f), Size(W / 6, h))
        drawLine(Color(0xFF4A1E08), Offset(x, 0f), Offset(x, h), 3f)
        for (j in 1..3) drawLine(Color(0x22000000), Offset(x + j * 16, (i * 97f + j * 131) % h), Offset(x + j * 16, (i * 97f + j * 131) % h + 160), 2f)
    }
    drawRect(Brush.radialGradient(listOf(Color(0x33FFC15E), Color(0xAA1C0700)), Offset(W / 2, h * 0.45f), h * 0.7f), size = Size(W, h))
}

fun DrawScope.knife(at: Offset, angle: Float, tint: Color) = withTransform({
    translate(at.x, at.y); rotate(angle, Offset.Zero)
    if (angle > 90f || angle < -90f) scale(1f, -1f, Offset.Zero)
}) {
    drawPath(blade, Brush.verticalGradient(listOf(tint, Color.White, tint), -12f, 10f))
    drawLine(Color.White, Offset(-24f, 5f), Offset(36f, 4f), 1.5f)
    drawRoundRect(Color(0xFFD4A53A), Offset(-32f, -13f), Size(8f, 25f), CornerRadius(3f))
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF9A5B2E), Color(0xFF3E1F0C)), -9f, 9f), Offset(-72f, -9f), Size(42f, 17f), CornerRadius(7f))
    for (x in intArrayOf(-62, -45)) drawCircle(Color(0xFFE8D8A8), 2.5f, Offset(x.toFloat(), 0f))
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
            if (f == null) {
                drawCircle(Color(0x55FF3030), 39f, Offset.Zero)
                drawCircle(Color(0xFF171717), 30f, Offset.Zero)
                drawCircle(Color.White, 13f, Offset(0f, -3f))
                drawRoundRect(Color.White, Offset(-8f, 5f), Size(16f, 10f), CornerRadius(3f))
                for (x in intArrayOf(-5, 5)) drawCircle(Color.Black, 4f, Offset(x.toFloat(), -3f))
                drawCircle(Color.White.copy(alpha = 0.35f), 5f, Offset(-17f, -17f))
                drawLine(Color(0xFFC9A36A), Offset(0f, -30f), Offset(10f, -45f), 5f)
                drawCircle(Color.Yellow, 4f + (b.angle.toInt() and 3), Offset(10f, -45f))
            } else if (b.half == 0) {
                translate(9f, 14f) { rotate(b.angle, Offset.Zero) { shape(f, SolidColor(Color(0x40000000))) } }
                rotate(b.angle, Offset.Zero) { fruit(f, false, b.angle) }
            }
            else rotate(b.cut + b.angle * 0.15f * b.half, Offset.Zero) {
                clipRect(-90f, if (b.half < 0) -90f else 0f, 90f, if (b.half < 0) 0f else 90f) {
                    rotate(b.angle - b.cut, Offset.Zero) { fruit(f, false, b.angle) }
                }
                scale(1f, 0.52f, Offset.Zero) { rotate(b.angle - b.cut, Offset.Zero) { fruit(f, true, b.angle) } }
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
    g.popups.forEach {
        text.color = android.graphics.Color.argb((it.life * 255).toInt().coerceIn(0, 255), 255, 230, 90)
        drawContext.canvas.nativeCanvas.drawText(it.text, it.at.x.coerceIn(100f, 300f), it.at.y - (1 - it.life) * 50, text)
    }
}
