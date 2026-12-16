package com.omari.bobo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.*
import kotlin.random.Random

class Ball(var x: Float, var y: Float, var vx: Float, var r: Float) {
    var vy = 0f
    var life = 25f
    var spin = 0f
}

class Bubble(var x: Float, var y: Float, val r: Float, val phase: Float)

fun Stage.throwBall() {
    if (w <= 0f) return
    ball = Ball(w * 0.5f, h * 0.2f, (Random.nextFloat() - 0.5f) * w, min(w, h) * 0.065f)
    active.forEach { it.wake() }
    Sfx.play(Sound.WHEE)
}

fun Stage.blowBubbles() {
    if (w <= 0f) return
    repeat(10) {
        bubbles.add(Bubble(Random.nextFloat() * w, h * (0.7f + Random.nextFloat() * 0.3f),
            w * (0.035f + Random.nextFloat() * 0.035f), Random.nextFloat() * TAU))
    }
    while (bubbles.size > 30) bubbles.removeAt(0)
    active.forEach { it.wake() }
}

/** لمس فقاعة يفرقعها، ولمس الكرة يركلها. */
fun Stage.touchToy(px: Float, py: Float): Boolean {
    val i = bubbles.indexOfLast { hypot(px - it.x, py - it.y) < it.r * 1.3f }
    if (i >= 0) {
        bubbles.removeAt(i)
        Sfx.play(Sound.SQUEAK)
        return true
    }
    val b = ball ?: return false
    if (hypot(px - b.x, py - b.y) > b.r * 1.6f) return false
    b.vy = -h * 1.1f
    b.vx = (b.x - px) * 12f
    Sfx.play(Sound.BOING)
    return true
}

fun Stage.stepToys(dt: Float) {
    for (q in bubbles) {
        q.y -= h * 0.09f * dt
        q.x += sin(q.y * 0.02f + q.phase) * w * 0.05f * dt
    }
    bubbles.removeAll { it.y < -it.r }
    if (bubbles.isNotEmpty()) active.firstOrNull()?.let { p ->
        for (o in active) if (!o.held) o.lookSoft(bubbles[0].x, bubbles[0].y)
    }

    val b = ball ?: return
    b.life -= dt
    b.vy += h * 1.6f * dt
    b.x += b.vx * dt
    b.y += b.vy * dt
    b.spin += b.vx * dt / b.r * 57.3f
    if (b.x < b.r || b.x > w - b.r) {
        b.x = b.x.coerceIn(b.r, w - b.r)
        b.vx = -b.vx * 0.85f
    }
    val floor = h * 0.77f - b.r
    if (b.y > floor) {
        b.y = floor
        b.vy = -b.vy * 0.7f
        b.vx *= 0.985f
    }
    for (p in active) {
        if (p.held) continue
        p.lookSoft(b.x, b.y)
        if (hypot(b.x - p.x, b.y - p.y) < p.rx + b.r && b.vy >= 0f) {
            b.vy = -h * (0.8f + Random.nextFloat() * 0.3f)
            b.vx = (b.x - p.x) * 5f + (Random.nextFloat() - 0.5f) * w * 0.5f
            p.mimic()
            Sfx.play(Sound.BOING)
        } else if (abs(b.x - p.x) > p.S) p.goTo(b.x)
    }
    if (b.life <= 0f) ball = null
}

fun DrawScope.drawToys(st: Stage) {
    st.ball?.let { b ->
        val c = Offset(b.x, b.y)
        rotate(b.spin, c) {
            val cols = listOf(Color(0xFFE53935), Color.White, Color(0xFF1E88E5), Color.White, Color(0xFFFFC107), Color.White)
            cols.forEachIndexed { i, col ->
                drawArc(col, i * 60f, 60f, true, Offset(c.x - b.r, c.y - b.r), Size(b.r * 2f, b.r * 2f))
            }
        }
        drawCircle(Brush.radialGradient(listOf(Color(0x66FFFFFF), Color.Transparent, Color(0x77000000)),
            Offset(c.x - b.r * 0.35f, c.y - b.r * 0.4f), b.r * 1.7f), b.r, c)
    }
    for (q in st.bubbles) {
        val c = Offset(q.x, q.y)
        drawCircle(Brush.radialGradient(listOf(Color.Transparent, Color(0x3380D8FF), Color(0x99E1BEFF)), c, q.r), q.r, c)
        drawCircle(Color(0xCCFFFFFF), q.r, c, style = Stroke(2f))
        drawCircle(Color.White, q.r * 0.14f, Offset(q.x - q.r * 0.4f, q.y - q.r * 0.4f))
    }
}

/** آلاف الشعيرات الدقيقة مع ظل وإضاءة حافة لإعطاء حجم مجسم. */
fun DrawScope.drawRealFur(p: Pet, cx: Float, cy: Float, rx: Float, ry: Float, S: Float, dragX: Float, dragY: Float) {
    val layers = Array(3) { ArrayList<Offset>(600) }
    val n = 1400
    for (i in 0 until n) {
        // توزيع حلزوني منتظم على الجسم
        val rad = sqrt((i + 0.5f) / n)
        val a = i * 2.39996f
        val ca = cos(a)
        val sa = sin(a)
        val x = cx + ca * rad * rx
        val y = cy + sa * rad * ry
        val len = S * (0.07f + 0.05f * rad) * (0.8f + (i % 5) * 0.1f)
        val sway = sin(p.time * 2f + i) * S * 0.008f
        val light = -ca * 0.5f - sa * 0.8f
        val k = if (light * rad > 0.3f) 2 else if (light * rad < -0.3f) 0 else 1
        layers[k].add(Offset(x, y))
        layers[k].add(Offset(x + ca * rad * len + sway + dragX * 0.3f, y + (sa * rad + 0.55f) * len + dragY * 0.3f))
    }
    val cols = listOf(p.sp.dark.copy(alpha = 0.75f), p.sp.main.copy(alpha = 0.8f), p.sp.light.copy(alpha = 0.85f))
    for (k in 0..2) drawPoints(layers[k], PointMode.Lines, cols[k], S * 0.014f, StrokeCap.Round)
    val c = Offset(cx - rx * 0.3f, cy - ry * 0.4f)
    drawOval(Brush.radialGradient(listOf(Color(0x30FFFFFF), Color.Transparent, Color(0x55200830)), c, max(rx, ry) * 1.5f),
        Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f))
    // إضاءة حافة علوية
    drawArc(
        Brush.verticalGradient(listOf(Color(0xAAFFFFFF), Color.Transparent), cy - ry, cy),
        180f, 180f, false, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f),
        style = Stroke(S * 0.05f, cap = StrokeCap.Round)
    )
}

fun DrawScope.drawIris(sp: Species, c: Offset, r: Float) {
    val iris = when (sp.kind) { 0 -> Color(0xFF3D7BD9); 1 -> Color(0xFF5DA83A); else -> Color(0xFFB8741A) }
    drawCircle(Brush.radialGradient(listOf(iris, iris, Color(0xFF1A1030)), c, r), r, c)
    if (sp.kind == 1) drawOval(Color(0xFF120A20), Offset(c.x - r * 0.25f, c.y - r * 0.7f), Size(r * 0.5f, r * 1.4f))
    else drawCircle(Color(0xFF120A20), r * 0.5f, c)
}
