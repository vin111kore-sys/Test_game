package com.fruitslash

import android.graphics.Paint
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*

private val leaf = Color(0xFF52B847)
private fun path(block: Path.() -> Unit) = Path().apply(block)
private val berry = path { moveTo(0f, 30f); cubicTo(-22f, 16f, -38f, -8f, -24f, -22f); cubicTo(-12f, -30f, 12f, -30f, 24f, -22f); cubicTo(38f, -8f, 22f, 16f, 0f, 30f) }
private val banana = path { moveTo(-42f, -12f); quadraticTo(0f, 18f, 42f, -20f); quadraticTo(22f, 36f, -10f, 26f); quadraticTo(-34f, 18f, -42f, -12f) }
private val crown = path { moveTo(-18f, -36f); lineTo(-22f, -66f); lineTo(-6f, -50f); lineTo(0f, -72f); lineTo(8f, -50f); lineTo(22f, -66f); lineTo(18f, -36f); close() }
private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 26f; isFakeBoldText = true }

private fun DrawScope.shape(f: Fruit, c: Color) {
    when (f) {
        Fruit.Banana -> drawPath(banana, c)
        Fruit.Strawberry -> drawPath(berry, c)
        Fruit.Pineapple -> drawOval(c, Offset(-31f, -42f), Size(62f, 84f))
        else -> drawCircle(c, f.r, Offset.Zero)
    }
}

fun DrawScope.fruit(f: Fruit, cutFace: Boolean) {
    if (f == Fruit.Pineapple) drawPath(crown, leaf)
    shape(f, Color(f.skin))
    if (cutFace) {
        scale(0.83f, Offset.Zero) { shape(f, Color(f.flesh)) }
        if (f == Fruit.Orange) for (i in 0..7) rotate(i * 45f, Offset.Zero) { drawLine(Color(0xFFFFF0D0), Offset.Zero, Offset(0f, 27f), 2f) }
        if (f == Fruit.Kiwi) drawCircle(Color(0xFFF2F7D0), 8f, Offset.Zero)
        if (f == Fruit.Watermelon || f == Fruit.Kiwi || f == Fruit.Apple) for (i in 0..7)
            rotate(i * 45f, Offset.Zero) { drawCircle(Color(0xFF32180F), 2.5f, Offset(0f, f.r * 0.4f)) }
        return
    }
    when (f) {
        Fruit.Watermelon -> for (x in -2..2) drawOval(Color(0xFF17582C), Offset(x * 17f - 3, -38f + x * x * 4), Size(6f, 76f - x * x * 8))
        Fruit.Pineapple -> for (i in -2..2) {
            drawLine(Color(0xFF9A6200), Offset(-24f, i * 14f - 12), Offset(24f, i * 14f + 12), 2f)
            drawLine(Color(0xFF9A6200), Offset(-24f, i * 14f + 12), Offset(24f, i * 14f - 12), 2f)
        }
        Fruit.Strawberry -> {
            for (x in -1..1) for (y in -1..1) drawCircle(Color(0xFFFFE08A), 2f, Offset(x * 11f + y * 3, y * 11f))
            drawOval(leaf, Offset(-18f, -31f), Size(36f, 11f))
        }
        Fruit.Apple -> {
            drawLine(Color(0xFF5A3418), Offset(0f, -27f), Offset(4f, -43f), 4f, StrokeCap.Round)
            drawOval(leaf, Offset(4f, -44f), Size(19f, 10f))
        }
        else -> {}
    }
    if (f != Fruit.Banana) drawCircle(Color.White.copy(alpha = 0.3f), f.r * 0.2f, Offset(-f.r * 0.35f, -f.r * 0.35f))
}

fun DrawScope.world(g: Game) {
    g.splats.forEach { s ->
        val c = s.color.copy(alpha = 0.35f * s.life.coerceAtMost(1f))
        drawCircle(c, s.r * 0.8f, s.at)
        for (i in 0..6) rotate(i * 53f, s.at) { drawCircle(c, 4f + i, s.at + Offset(s.r + i * 4, 0f)) }
    }
    g.bodies.forEach { b ->
        withTransform({ translate(b.x, b.y) }) {
            val f = b.fruit
            if (f == null) {
                drawCircle(Color(0x55FF3030), 39f, Offset.Zero)
                drawCircle(Color(0xFF171717), 30f, Offset.Zero)
                drawLine(Color.Red, Offset(-12f, -12f), Offset(12f, 12f), 6f)
                drawLine(Color.Red, Offset(12f, -12f), Offset(-12f, 12f), 6f)
                drawLine(Color(0xFFC9A36A), Offset(0f, -30f), Offset(10f, -45f), 5f)
                drawCircle(Color.Yellow, 4f + (b.angle.toInt() and 3), Offset(10f, -45f))
            } else if (b.half == 0) rotate(b.angle, Offset.Zero) { fruit(f, false) }
            else rotate(b.cut + b.angle * 0.15f * b.half, Offset.Zero) {
                clipRect(-90f, if (b.half < 0) -90f else 0f, 90f, if (b.half < 0) 0f else 90f) {
                    rotate(b.angle - b.cut, Offset.Zero) { fruit(f, true) }
                }
            }
        }
    }
    g.particles.forEach { drawCircle(it.color.copy(alpha = it.life.coerceIn(0f, 1f)), it.size, Offset(it.x, it.y)) }
    g.popups.forEach {
        text.color = android.graphics.Color.argb((it.life * 255).toInt().coerceIn(0, 255), 255, 230, 90)
        drawContext.canvas.nativeCanvas.drawText(it.text, it.at.x.coerceIn(100f, 300f), it.at.y - (1 - it.life) * 50, text)
    }
}
