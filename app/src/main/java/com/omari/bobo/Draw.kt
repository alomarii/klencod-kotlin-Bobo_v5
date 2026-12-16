package com.omari.bobo

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private val Ink = Color(0xFF3A2A66)
private val MouthIn = Color(0xFF5A1F3D)
private val Tongue = Color(0xFFFF7A9E)
private val ConfettiCols = listOf(
    Color(0xFFFF4D79), Color(0xFF4DD2FF), Color(0xFFFFD43B), Color(0xFF7CFF8E), Color(0xFFB57CFF)
)

// ───────────────────────────── العالم ─────────────────────────────

fun DrawScope.drawWorld(st: Stage, tm: TextMeasurer) {
    val w = size.width
    val h = size.height
    val floorTop = h * 0.64f
    val fh = h - floorTop
    val party = st.party
    val beat = st.beat
    val phase = if (party) beat - floor(beat) else 0f

    // الجدار
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFFFFF1DC), Color(0xFFFFD2BC)), 0f, floorTop),
        size = Size(w, floorTop)
    )
    val sw = w / 10f
    for (i in 0 until 10 step 2) drawRect(Color(0x0F8E5A3C), Offset(i * sw, 0f), Size(sw, floorTop))

    // النافذة
    val wl = w * 0.06f
    val wt = h * 0.1f
    val ww = w * 0.3f
    val wh = h * 0.2f
    drawRoundRect(Color.White, Offset(wl - 8f, wt - 8f), Size(ww + 16f, wh + 16f), CornerRadius(18f))
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFF8ED2FF), Color(0xFFD6F1FF)), wt, wt + wh),
        Offset(wl, wt), Size(ww, wh), CornerRadius(12f)
    )
    drawCircle(Color(0xFFFFE27A), ww * 0.13f, Offset(wl + ww * 0.75f, wt + wh * 0.3f))
    drawOval(Color(0xCCFFFFFF), Offset(wl + ww * 0.1f, wt + wh * 0.45f), Size(ww * 0.4f, wh * 0.18f))
    drawOval(Color(0xCCFFFFFF), Offset(wl + ww * 0.25f, wt + wh * 0.38f), Size(ww * 0.3f, wh * 0.18f))
    drawLine(Color.White, Offset(wl + ww / 2f, wt), Offset(wl + ww / 2f, wt + wh), 8f)
    drawLine(Color.White, Offset(wl, wt + wh / 2f), Offset(wl + ww, wt + wh / 2f), 8f)
    val shaft = Path().apply {
        moveTo(wl, wt + wh)
        lineTo(wl + ww, wt + wh)
        lineTo(wl + ww + w * 0.35f, floorTop + fh * 0.8f)
        lineTo(wl + w * 0.1f, floorTop + fh * 0.8f)
        close()
    }
    drawPath(shaft, Brush.verticalGradient(listOf(Color(0x33FFF3B0), Color(0x00FFF3B0)), wt + wh, h))

    // لوحة على الجدار
    val fx = w * 0.64f
    val fy = h * 0.12f
    val fw = w * 0.26f
    val fhh = h * 0.14f
    drawRoundRect(Color(0xFF8A5A3A), Offset(fx, fy), Size(fw, fhh), CornerRadius(10f))
    drawRoundRect(Color(0xFFFFF3DD), Offset(fx + 8f, fy + 8f), Size(fw - 16f, fhh - 16f), CornerRadius(6f))
    val mount = Path().apply {
        moveTo(fx + 8f, fy + fhh - 8f)
        lineTo(fx + fw * 0.35f, fy + fhh * 0.35f)
        lineTo(fx + fw * 0.55f, fy + fhh * 0.65f)
        lineTo(fx + fw * 0.72f, fy + fhh * 0.45f)
        lineTo(fx + fw - 8f, fy + fhh - 8f)
        close()
    }
    drawPath(mount, Color(0xFF7FC8A0))
    drawCircle(Color(0xFFFFB84D), fhh * 0.12f, Offset(fx + fw * 0.2f, fy + fhh * 0.3f))

    // الأرضية
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFFD9B58C), Color(0xFFB58559)), floorTop, h),
        Offset(0f, floorTop), Size(w, fh)
    )
    var prevY = floorTop
    for (k in 1..7) {
        val yy = floorTop + fh * (k / 8f).pow(1.5f)
        drawLine(Color(0x22000000), Offset(0f, yy), Offset(w, yy), 2f)
        val offs = if (k % 2 == 0) 0f else 0.5f
        for (c in 0..3) {
            val x = (c + offs) * w / 3f
            drawLine(Color(0x14000000), Offset(x, prevY), Offset(x, yy), 2f)
        }
        prevY = yy
    }
    drawRect(Color(0xFFFFF7EC), Offset(0f, floorTop - h * 0.012f), Size(w, h * 0.02f))
    drawRect(Color(0x33000000), Offset(0f, floorTop + h * 0.008f), Size(w, h * 0.006f))

    // السجادة
    val rcx = w * 0.5f
    val rcy = floorTop + fh * 0.55f
    val rrx = w * 0.47f
    val rry = fh * 0.36f
    drawOval(Color(0xE6B4455F), Offset(rcx - rrx, rcy - rry), Size(rrx * 2f, rry * 2f))
    drawOval(Color(0xE6F2C14E), Offset(rcx - rrx * 0.86f, rcy - rry * 0.82f), Size(rrx * 1.72f, rry * 1.64f))
    drawOval(Color(0xE6FFF0D9), Offset(rcx - rrx * 0.72f, rcy - rry * 0.64f), Size(rrx * 1.44f, rry * 1.28f))
    drawOval(Color(0xE67BC8C4), Offset(rcx - rrx * 0.45f, rcy - rry * 0.4f), Size(rrx * 0.9f, rry * 0.8f))

    // أضواء الحفلة
    if (party) {
        val cols = listOf(Color(0xFFFF4D79), Color(0xFF4DD2FF), Color(0xFFFFD43B))
        val cur = floor(beat).toInt()
        for (i in 0..2) {
            val a = 0.10f + 0.18f * (1f - phase) * (if (cur % 3 == i) 1f else 0.35f)
            val c = Offset(w * (0.15f + 0.35f * i), h * 0.25f)
            drawCircle(
                Brush.radialGradient(listOf(cols[i].copy(alpha = a), Color.Transparent), center = c, radius = w * 0.55f),
                radius = w * 0.55f, center = c
            )
        }
    }

    // غبار عائم
    val t = st.pets[0].time
    for (i in 0 until 14) {
        val px = (((i * 0.137f + t * 0.01f * (1f + i % 3)) % 1f) * w)
        val py = ((i * 0.291f + sin(t * 0.3f + i) * 0.05f + t * 0.005f) % 1f) * h * 0.7f
        drawCircle(Color(0x40FFFFFF), 3f + (i % 3), Offset(px, py))
    }

    // الشخصيات (الأبعد أولاً)
    val order = st.active.sortedBy { it.ground }
    for (p in order) {
        val height = max(0f, p.ground - (p.y + p.ry))
        val f = 1f / (1f + height / (p.S * 3f))
        drawOval(
            Color.Black.copy(alpha = 0.25f * f),
            Offset(p.x - p.rx * 1.1f * f, p.ground - p.S * 0.05f),
            Size(p.rx * 2.2f * f, p.S * 0.22f)
        )
    }
    for (f in st.food) drawFood(f, st.pets[0].S)
    for (p in order) {
        drawPet(p)
        drawParticles(p)
    }
    drawToys(st)

    // قصاصات
    for (q in st.confetti) {
        val c = ConfettiCols[(q.size * 37f).toInt() % ConfettiCols.size]
        drawRect(c, Offset(q.x, q.y), Size(q.size, q.size * 0.5f))
    }

    // الأعلام
    val flagCols = listOf(Color(0xFFFF6B8A), Color(0xFFFFD43B), Color(0xFF4DD2FF), Color(0xFF7CFF8E), Color(0xFFB57CFF))
    val bounce = if (party) abs(sin(beat * PIf)) * h * 0.004f else 0f
    var lx = 0f
    var ly = h * 0.04f
    for (i in 1..15) {
        val tt = i / 15f
        val x = tt * w
        val y = h * 0.04f + sin(tt * PIf) * h * 0.03f - bounce
        drawLine(Color(0xFF7A5A4A), Offset(lx, ly), Offset(x, y), 3f)
        val fl = Path().apply {
            moveTo(x - w * 0.025f, y)
            lineTo(x + w * 0.025f, y)
            lineTo(x, y + w * 0.05f)
            close()
        }
        drawPath(fl, flagCols[i % flagCols.size])
        lx = x
        ly = y
    }

    // فقاعات الكلام
    for (p in order) drawTag(p, tm)
    for (p in order) p.bubble?.let { drawBubble(p, it, tm) }

    // تعتيم أطراف الشاشة + النوم
    drawRect(
        Brush.radialGradient(
            listOf(Color.Transparent, Color(0x55000000)),
            center = Offset(w / 2f, h / 2f), radius = max(w, h) * 0.75f
        ),
        size = size
    )
    if (st.dim > 0.01f) drawRect(Color.Black.copy(alpha = st.dim), size = size)
}

private fun DrawScope.drawFood(f: Food, s: Float) {
    val r = s * 0.28f
    val c = Offset(f.x, f.y)
    drawOval(Color(0x33000000), Offset(c.x - r, c.y + r * 0.8f), Size(r * 2f, r * 0.5f))
    when (f.kind) {
        0 -> {
            drawCircle(Color(0xFFE53935), r, c)
            drawCircle(Color(0x66FFFFFF), r * 0.25f, Offset(c.x - r * 0.35f, c.y - r * 0.35f))
            drawLine(Color(0xFF5D4037), Offset(c.x, c.y - r), Offset(c.x + r * 0.1f, c.y - r * 1.4f), r * 0.12f, StrokeCap.Round)
            drawOval(Color(0xFF43A047), Offset(c.x + r * 0.1f, c.y - r * 1.4f), Size(r * 0.6f, r * 0.3f))
        }
        1 -> {
            drawCircle(Color(0xFFC68642), r, c)
            for (i in 0..4) {
                val a = i * 1.26f + 0.4f
                drawCircle(Color(0xFF4E342E), r * 0.12f, Offset(c.x + cos(a) * r * 0.5f, c.y + sin(a) * r * 0.5f))
            }
        }
        else -> {
            drawCircle(Color(0xFFFF8FB1), r * 0.78f, c, style = Stroke(r * 0.5f))
            for (i in 0..5) {
                val a = i * 1.05f
                drawCircle(Color.White, r * 0.06f, Offset(c.x + cos(a) * r * 0.78f, c.y + sin(a) * r * 0.78f))
            }
        }
    }
}

private fun DrawScope.drawTag(p: Pet, tm: TextMeasurer) {
    if (!p.inited) return
    val txt = if (p.eaten > 0) "${p.name}  🍎${p.eaten}" else p.name
    val layout = tm.measure(
        txt,
        style = TextStyle(
            fontSize = 12.sp, color = Ink, fontWeight = FontWeight.Bold,
            textDirection = TextDirection.Content
        ),
        constraints = Constraints(maxWidth = (size.width * 0.4f).toInt())
    )
    val padX = 8.dp.toPx()
    val padY = 2.dp.toPx()
    val bw = layout.size.width + padX * 2f
    val bh = layout.size.height + padY * 2f
    val left = (p.x - bw / 2f).coerceIn(4f, max(4f, size.width - bw - 4f))
    val top = p.ground + 8.dp.toPx()
    drawRoundRect(Color.White.copy(alpha = 0.75f), Offset(left, top), Size(bw, bh), CornerRadius(bh / 2f))
    drawText(layout, topLeft = Offset(left + padX, top + padY))
}

private fun DrawScope.drawBubble(p: Pet, text: String, tm: TextMeasurer) {
    val maxW = (size.width * 0.6f).toInt()
    val layout = tm.measure(
        text,
        style = TextStyle(
            fontSize = 15.sp, color = Ink, fontWeight = FontWeight.Bold,
            textDirection = TextDirection.Content
        ),
        constraints = Constraints(maxWidth = maxW)
    )
    val pad = 12.dp.toPx()
    val bw = layout.size.width + pad * 2f
    val bh = layout.size.height + pad * 1.4f
    val left = (p.x - bw / 2f).coerceIn(8f, max(8f, size.width - bw - 8f))
    val top = max(8f, p.y - p.ry - p.S * 1.4f - bh)
    val a = (p.bubbleT * 3f).coerceIn(0f, 1f)
    drawRoundRect(Color.White.copy(alpha = 0.95f * a), Offset(left, top), Size(bw, bh), CornerRadius(pad * 1.4f))
    val tx = p.x.coerceIn(left + pad * 1.5f, left + bw - pad * 1.5f)
    val tail = Path().apply {
        moveTo(tx - 10f, top + bh - 1f)
        lineTo(tx + 10f, top + bh - 1f)
        lineTo(p.x.coerceIn(left, left + bw), top + bh + 14f)
        close()
    }
    drawPath(tail, Color.White.copy(alpha = 0.95f * a))
    drawText(layout, topLeft = Offset(left + pad, top + pad * 0.7f), alpha = a)
}

private fun heartPath(cx: Float, cy: Float, s: Float) = Path().apply {
    moveTo(cx, cy + s * 0.9f)
    cubicTo(cx - s * 1.6f, cy - s * 0.1f, cx - s * 0.8f, cy - s * 1.3f, cx, cy - s * 0.4f)
    cubicTo(cx + s * 0.8f, cy - s * 1.3f, cx + s * 1.6f, cy - s * 0.1f, cx, cy + s * 0.9f)
    close()
}

private fun DrawScope.drawParticles(p: Pet) {
    for (q in p.particles) {
        val a = (q.life / q.maxLife).coerceIn(0f, 1f)
        when (q.kind) {
            1 -> drawPath(heartPath(q.x, q.y, q.size), Color(0xFFFF4D79).copy(alpha = a))
            2 -> {
                val s = q.size
                val z = Path().apply {
                    moveTo(q.x, q.y); lineTo(q.x + s, q.y)
                    lineTo(q.x, q.y + s); lineTo(q.x + s, q.y + s)
                }
                drawPath(z, Color.White.copy(alpha = a), style = Stroke(s * 0.25f, cap = StrokeCap.Round))
            }
            3 -> drawCircle(Color.White.copy(alpha = a * 0.7f), q.size * (1.5f - a * 0.5f), Offset(q.x, q.y))
        }
    }
}

// ───────────────────────────── الشخصية ─────────────────────────────

private fun shadeColor(p: Pet, s: Int): Color = when (s) {
    0 -> p.sp.dark
    1 -> p.sp.main
    else -> p.sp.light
}

private fun bez(t: Float, a: Float, b: Float, c: Float, d: Float): Float {
    val u = 1f - t
    return u * u * u * a + 3f * u * u * t * b + 3f * u * t * t * c + t * t * t * d
}

private fun DrawScope.drawPet(p: Pet) {
    val S = p.S
    val rx = p.rx * p.sxScale
    val ry = p.ry
    val cx = p.x
    val cy = p.y
    val pivot = Offset(cx, cy - ry * 0.9f)
    val flip = if (p.flipT > 0f) (1f - p.flipT / 0.8f) * 360f else 0f
    translate(top = -S * 0.45f) {
    rotate(degrees = p.tilt * (180f / PIf) + flip, pivot = if (flip != 0f) Offset(cx, cy) else pivot) {
        drawBack(p, cx - p.eyeX * rx * 0.1f, cy, rx, ry, S)
        drawFurBody(p, cx, cy, rx, ry, S)
        val yaw = p.eyeX * rx * 0.2f
        val pitch = p.eyeY * ry * 0.07f
        if (!p.backView) drawFace(p, cx + yaw, cy + pitch, rx * (1f - abs(p.eyeX) * 0.08f), ry, S)
        drawLimbs(p, cx, cy, rx, ry, S)
        drawHat(p, cx + yaw * 0.5f, cy, ry, S)
    }
    }
}

/** ما يظهر خلف الجسم: هوائي / ذيل وأذنان / قرون وخصلة. */
private fun DrawScope.drawBack(p: Pet, cx: Float, cy: Float, rx: Float, ry: Float, S: Float) {
    val sp = p.sp
    when (sp.kind) {
        0 -> {
            val ay = cy - ry * 0.95f
            val aLen = S * 0.7f
            val tip = Offset(cx + sin(p.ant) * aLen, ay - cos(p.ant) * aLen)
            drawLine(Ink, Offset(cx, ay), tip, S * 0.07f, StrokeCap.Round)
            drawCircle(sp.accent, S * 0.15f, tip)
            drawCircle(Color(0x66FFFFFF), S * 0.05f, Offset(tip.x - S * 0.05f, tip.y - S * 0.05f))
        }
        1 -> {
            val happy = p.mood == Mood.HAPPY || p.mood == Mood.LOVE
            val wag = sin(p.time * (if (happy) 9f else 3f)) * S * 0.35f + p.ant * S * 0.5f
            val x0 = cx + rx * 0.7f
            val y0 = cy + ry * 0.55f
            val x1 = cx + rx * 1.7f
            val y1 = cy + ry * 0.7f
            val x2 = cx + rx * 1.6f + wag
            val y2 = cy - ry * 0.1f
            val x3 = cx + rx * 1.3f + wag * 1.4f
            val y3 = cy - ry * 0.8f
            val path = Path().apply {
                moveTo(x0, y0)
                cubicTo(x1, y1, x2, y2, x3, y3)
            }
            drawPath(path, sp.dark, style = Stroke(S * 0.34f, cap = StrokeCap.Round))
            drawPath(path, sp.main, style = Stroke(S * 0.26f, cap = StrokeCap.Round))
            for (i in 1..7) {
                val t = i / 8f
                drawCircle(
                    if (i % 2 == 0) sp.light else sp.main, S * 0.13f,
                    Offset(bez(t, x0, x1, x2, x3), bez(t, y0, y1, y2, y3))
                )
            }
            drawCircle(sp.light, S * 0.17f, Offset(x3, y3))
            // الأذنان
            for (sgn in floatArrayOf(-1f, 1f)) {
                val b1 = Offset(cx + sgn * rx * 0.15f, cy - ry * 0.85f)
                val b2 = Offset(cx + sgn * rx * 0.9f, cy - ry * 0.4f)
                val tip = Offset(cx + sgn * rx * 0.8f + p.ant * S * 0.4f, cy - ry * 1.45f + abs(p.ant) * S * 0.1f)
                val ear = Path().apply {
                    moveTo(b1.x, b1.y); lineTo(tip.x, tip.y); lineTo(b2.x, b2.y); close()
                }
                drawPath(ear, sp.main)
                val i1 = lerp(lerp(b1, tip, 0.2f), b2, 0.12f)
                val i2 = lerp(lerp(b2, tip, 0.2f), b1, 0.12f)
                val i3 = lerp(tip, lerp(b1, b2, 0.5f), 0.25f)
                val inner = Path().apply {
                    moveTo(i1.x, i1.y); lineTo(i3.x, i3.y); lineTo(i2.x, i2.y); close()
                }
                drawPath(inner, sp.accent)
                drawCircle(sp.light, S * 0.07f, tip)
                drawCircle(sp.main, S * 0.06f, lerp(tip, b1, 0.25f))
                drawCircle(sp.main, S * 0.06f, lerp(tip, b2, 0.25f))
            }
        }
        else -> {
            for (sgn in floatArrayOf(-1f, 1f)) {
                val bx = cx + sgn * rx * 0.5f
                val by = cy - ry * 0.9f
                val tip = Offset(cx + sgn * rx * 0.75f + p.ant * S * 0.2f, cy - ry * 1.38f)
                val horn = Path().apply {
                    moveTo(bx - S * 0.11f, by); lineTo(bx + S * 0.11f, by); lineTo(tip.x, tip.y); close()
                }
                drawPath(horn, sp.accent)
                drawLine(Color(0x33000000), Offset(bx, by), tip, S * 0.03f, StrokeCap.Round)
            }
            for (k in -1..1) {
                val ang = k * 0.45f + p.ant * 0.8f
                val len = S * (if (k == 0) 0.55f else 0.42f)
                val st = Offset(cx + k * S * 0.12f, cy - ry * 0.95f)
                val end = Offset(st.x + sin(ang) * len, st.y - cos(ang) * len)
                drawLine(sp.dark, st, end, S * 0.15f, StrokeCap.Round)
                drawLine(sp.main, st, end, S * 0.1f, StrokeCap.Round)
                drawCircle(sp.light, S * 0.1f, end)
            }
        }
    }
}

/** مقطع أسطواني مظلل: حافة داكنة ووسط وخط إضاءة. */
private fun DrawScope.tube(sp: Species, a: Offset, b: Offset, width: Float) {
    drawLine(sp.dark, a, b, width, StrokeCap.Round)
    val d = Offset(-width * 0.08f, -width * 0.08f)
    drawLine(sp.main, a + d, b + d, width * 0.72f, StrokeCap.Round)
    drawLine(sp.light.copy(alpha = 0.7f), a + d * 2.2f, b + d * 2.2f, width * 0.25f, StrokeCap.Round)
}

private fun DrawScope.ball3d(sp: Species, c: Offset, r: Float) {
    drawCircle(
        Brush.radialGradient(listOf(sp.light, sp.main, sp.dark), Offset(c.x - r * 0.35f, c.y - r * 0.4f), r * 1.6f),
        r, c
    )
}

private fun DrawScope.drawLimbs(p: Pet, cx: Float, cy: Float, rx: Float, ry: Float, S: Float) {
    val sp = p.sp
    val walking = p.onGround && abs(p.vx) > 25f
    // رجلان بركبتين
    for (sgn in floatArrayOf(-1f, 1f)) {
        val step = when {
            p.held -> sin(p.time * 7f + sgn) * 0.22f
            walking -> sin(p.time * 14f) * 0.25f * sgn
            p.dancing -> sin(p.time * 8f) * 0.15f * sgn
            else -> 0f
        }
        val hip = Offset(cx + sgn * rx * 0.4f, cy + ry * 0.75f)
        val foot = Offset(hip.x + step * S, cy + ry + S * 0.38f - max(0f, step) * S * 0.6f)
        val knee = Offset((hip.x + foot.x) / 2f + sgn * S * 0.1f, (hip.y + foot.y) / 2f)
        tube(sp, hip, knee, S * 0.34f)
        tube(sp, knee, foot, S * 0.27f)
        drawOval(sp.dark, Offset(foot.x - S * 0.26f, foot.y - S * 0.08f), Size(S * 0.52f, S * 0.25f))
        drawOval(sp.light, Offset(foot.x - S * 0.19f, foot.y - S * 0.07f), Size(S * 0.36f, S * 0.13f))
    }
    // ذراعان بمرفقين وكفين
    val happy = p.mood == Mood.HAPPY || p.mood == Mood.LOVE
    for (sgn in floatArrayOf(-1f, 1f)) {
        val shoulder = Offset(cx + sgn * rx * 0.85f, cy + ry * 0.05f)
        val wave = if (happy) sin(p.time * 9f + sgn) * 0.3f else sin(p.time * 2f) * 0.05f
        val up = (35f + 100f * p.armUp) * (PIf / 180f)
        val elbow = Offset(shoulder.x + sgn * sin(up) * S * 0.45f, shoulder.y + cos(up) * S * 0.45f)
        val fore = up + 0.25f + p.armUp * 0.5f + wave
        val hand = Offset(elbow.x + sgn * sin(fore) * S * 0.4f, elbow.y + cos(fore) * S * 0.4f)
        tube(sp, shoulder, elbow, S * 0.27f)
        tube(sp, elbow, hand, S * 0.22f)
        for (k in -1..1) {
            val f = fore + k * 0.6f
            ball3d(sp, Offset(hand.x + sgn * sin(f) * S * 0.13f, hand.y + cos(f) * S * 0.13f), S * 0.065f)
        }
        ball3d(sp, hand, S * 0.13f)
    }
}

/** جسم زغبي: حلقة خصلات + خطوط فرو داخلية + بطن. الفرو يتأخر خلف الحركة. */
private fun DrawScope.drawFurBody(p: Pet, cx: Float, cy: Float, rx: Float, ry: Float, S: Float) {
    val sp = p.sp
    val dragX = (-p.vx * 0.00005f * S).coerceIn(-S * 0.14f, S * 0.14f)
    val dragY = (-p.vy * 0.00005f * S).coerceIn(-S * 0.14f, S * 0.14f)

    // حلقة الخصلات
    for (i in 0 until p.N) {
        val a = p.tAng[i]
        val ca = cos(a)
        val sa = sin(a)
        val sway = sin(p.time * 2.2f + p.tPh[i]) * S * 0.015f
        val k = 0.6f + 0.4f * p.tSz[i]
        val bx = cx + ca * rx + dragX * k + ca * sway
        val by = cy + sa * ry + dragY * k + sa * sway
        val r = S * 0.15f * p.tSz[i]
        val col = shadeColor(p, p.tShade[i])
        drawCircle(col, r, Offset(bx, by))
        if (i % 2 == 0) {
            val s0 = Offset(bx + ca * r * 0.6f, by + sa * r * 0.6f)
            val e0 = Offset(s0.x + ca * S * 0.14f + dragX * 0.5f, s0.y + sa * S * 0.14f + dragY * 0.5f)
            drawLine(col, s0, e0, S * 0.022f, StrokeCap.Round)
        }
    }

    // الجسم
    drawOval(
        Brush.radialGradient(
            colorStops = arrayOf(0f to sp.light, 0.6f to sp.main, 1f to sp.dark),
            center = Offset(cx - rx * 0.25f, cy - ry * 0.35f),
            radius = max(rx, ry) * 1.35f
        ),
        Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f)
    )

    // خطوط الفرو
    for (i in 0 until p.M) {
        val a = p.sAng[i]
        val px = cx + cos(a) * p.sRad[i] * rx * 0.95f
        val py = cy + sin(a) * p.sRad[i] * ry * 0.95f
        val dx = cos(a) * 0.6f
        val dy = sin(a) * 0.6f + 0.5f
        val len = S * p.sLen[i]
        val sway = sin(p.time * 1.8f + i) * S * 0.01f
        val col = shadeColor(p, p.sShade[i]).copy(alpha = 0.5f)
        drawLine(
            col, Offset(px, py),
            Offset(px + dx * len + dragX * 0.3f + sway, py + dy * len + dragY * 0.3f),
            S * 0.03f, StrokeCap.Round
        )
    }

    drawRealFur(p, cx, cy, rx, ry, S, dragX, dragY)

    if (p.backView) {
        // خلف الشخصية: كرة ذيل زغبية
        drawCircle(sp.light, S * 0.22f, Offset(cx, cy + ry * 0.35f))
        drawCircle(sp.main, S * 0.14f, Offset(cx, cy + ry * 0.35f))
        return
    }

    // البطن
    val bcx = cx
    val bcy = cy + ry * 0.45f
    val brx = rx * 0.55f
    val bry = ry * 0.4f
    drawOval(sp.belly, Offset(bcx - brx, bcy - bry), Size(brx * 2f, bry * 2f))
    for (i in 0 until p.B) {
        val px = bcx + p.bX[i] * brx
        val py = bcy + p.bY[i] * bry
        val col = if (p.bShade[i] == 0) sp.light else Color(0x33000000)
        drawLine(
            col.copy(alpha = 0.45f), Offset(px, py),
            Offset(px + dragX * 0.2f, py + S * 0.09f + dragY * 0.2f), S * 0.025f, StrokeCap.Round
        )
    }
}

private fun DrawScope.mouthOpen(cx: Float, top: Float, hw: Float, hh: Float, fangs: Boolean) {
    drawArc(MouthIn, 0f, 180f, true, Offset(cx - hw, top - hh), Size(hw * 2f, hh * 2f))
    drawOval(Tongue, Offset(cx - hw * 0.5f, top + hh * 0.45f), Size(hw, hh * 0.55f))
    if (fangs) {
        for (sgn in floatArrayOf(-1f, 1f)) {
            val f = Path().apply {
                moveTo(cx + sgn * hw * 0.45f, top)
                lineTo(cx + sgn * hw * 0.75f, top)
                lineTo(cx + sgn * hw * 0.6f, top + hh * 0.4f)
                close()
            }
            drawPath(f, Color.White)
        }
    }
}

private fun DrawScope.heartEye(cx: Float, cy: Float, s: Float) {
    drawPath(heartPath(cx, cy, s), Color(0xFFFF4D79))
}

private fun DrawScope.drawFace(p: Pet, cx: Float, cy: Float, rx: Float, ry: Float, S: Float) {
    val sp = p.sp
    val kind = sp.kind
    val eyeY = cy - ry * 0.18f
    val ex = rx * 0.42f
    val er = S * 0.2f * (if (kind == 1) 1.15f else if (kind == 2) 0.9f else 1f) * (0.55f + 0.45f * p.sxScale)
    val closed = if (p.mood == Mood.SLEEP) 1f else p.blinkAmount
    val happy = p.mood == Mood.HAPPY || p.mood == Mood.LOVE

    for (sgn in floatArrayOf(-1f, 1f)) {
        val ecx = cx + sgn * ex
        when (p.mood) {
            Mood.LOVE -> heartEye(ecx, eyeY, er * 0.9f)
            Mood.HAPPY -> drawArc(
                Ink, 200f, 140f, false,
                Offset(ecx - er, eyeY - er * 0.6f), Size(er * 2f, er * 1.6f),
                style = Stroke(S * 0.07f, cap = StrokeCap.Round)
            )
            Mood.SLEEP -> drawArc(
                Ink, 20f, 140f, false,
                Offset(ecx - er, eyeY - er * 0.8f), Size(er * 2f, er * 1.6f),
                style = Stroke(S * 0.07f, cap = StrokeCap.Round)
            )
            Mood.DIZZY -> {
                val d = er * 0.8f
                drawLine(Ink, Offset(ecx - d, eyeY - d), Offset(ecx + d, eyeY + d), S * 0.07f, StrokeCap.Round)
                drawLine(Ink, Offset(ecx - d, eyeY + d), Offset(ecx + d, eyeY - d), S * 0.07f, StrokeCap.Round)
            }
            else -> {
                val big = if (p.mood == Mood.SCARED || p.mood == Mood.SURPRISED) 1.25f else 1f
                val open = 1f
                val eh = er * big * open
                drawOval(Color.White, Offset(ecx - er * big, eyeY - eh), Size(er * 2f * big, eh * 2f))
                if (open > 0.2f) {
                    val pr = er * 0.55f * (if (p.mood == Mood.SCARED) 0.7f else 1f) * open.coerceAtLeast(0.3f)
                    val pp = Offset(ecx + p.eyeX * er * 0.4f, eyeY + p.eyeY * er * 0.4f)
                    drawIris(sp, pp, pr * 1.3f)
                    drawCircle(Color.White, pr * 0.34f, Offset(pp.x - pr * 0.3f, pp.y - pr * 0.3f))
                    drawArc(sp.dark, 190f, 160f, false, Offset(ecx - er * big, eyeY - eh), Size(er * 2f * big, eh * 2f), style = Stroke(S * 0.05f, cap = StrokeCap.Round))
                    drawCircle(Color.White, pr * 0.17f, Offset(pp.x + pr * 0.35f, pp.y + pr * 0.35f))
                }
            }
        }
        // الجفن ينزل فوق العين بلون الفرو
        val eyesOpen = p.mood == Mood.IDLE || p.mood == Mood.SCARED || p.mood == Mood.SURPRISED
        if (eyesOpen && closed > 0.01f) {
            val r = er * (if (p.mood == Mood.IDLE) 1f else 1.25f) * 1.08f
            val eye = Path().apply { addOval(Rect(ecx - r, eyeY - r, ecx + r, eyeY + r)) }
            clipPath(eye) {
                val edge = eyeY - r + 2f * r * closed
                drawRect(sp.main, Offset(ecx - r, eyeY - r), Size(r * 2f, edge - (eyeY - r)))
                drawLine(sp.dark, Offset(ecx - r, edge), Offset(ecx + r, edge), S * 0.05f)
            }
        }
        // حاجبان لزغبول
        if (kind == 2 && p.mood == Mood.IDLE) {
            drawLine(
                Ink, Offset(ecx + sgn * er, eyeY - er * 1.7f), Offset(ecx - sgn * er * 0.8f, eyeY - er * 1.2f),
                S * 0.05f, StrokeCap.Round
            )
        }
    }

    // الخدّان
    val cheek = S * 0.13f * (if (happy) 1.3f else 1f)
    for (sgn in floatArrayOf(-1f, 1f)) {
        val at = Offset(cx + sgn * rx * 0.68f, cy + ry * 0.12f)
        val blush = if (p.petting) 1.7f else 1f
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFFFF5C8D).copy(alpha = if (p.petting) 0.8f else 0.4f), Color.Transparent),
                at, cheek * blush * 1.3f
            ),
            cheek * blush * 1.3f, at
        )
    }

    val my = cy + ry * (if (kind == 1) 0.3f else 0.2f)

    // أنف وشوارب لميمي
    if (kind == 1) {
        val n = S * 0.07f
        val ny = cy + ry * 0.1f
        val nose = Path().apply {
            moveTo(cx - n, ny); lineTo(cx + n, ny); lineTo(cx, ny + n * 1.2f); close()
        }
        drawPath(nose, sp.accent)
        for (sgn in floatArrayOf(-1f, 1f)) {
            for (k in -1..1) {
                val s0 = Offset(cx + sgn * rx * 0.45f, cy + ry * 0.16f + k * S * 0.05f)
                drawLine(
                    sp.dark.copy(alpha = 0.7f), s0,
                    Offset(s0.x + sgn * S * 0.5f, s0.y + k * S * 0.09f), S * 0.02f, StrokeCap.Round
                )
            }
        }
    }

    // الفم
    val talking = p.talkT > 0f
    val eating = p.eatT > 0f
    if (talking || eating) {
        val oa = if (talking) 0.25f + 0.75f * abs(sin(p.time * 13f)) else 0.2f + 0.5f * abs(sin(p.time * 10f))
        mouthOpen(cx, my - S * 0.02f, S * (0.12f + 0.08f * oa), S * 0.24f * oa, kind == 2)
    } else when (p.mood) {
        Mood.HAPPY, Mood.LOVE -> mouthOpen(cx, my - S * 0.02f, S * 0.24f, S * 0.22f, kind == 2)
        Mood.SCARED -> drawOval(MouthIn, Offset(cx - S * 0.12f, my - S * 0.04f), Size(S * 0.24f, S * 0.32f))
        Mood.SURPRISED -> drawOval(MouthIn, Offset(cx - S * 0.08f, my - S * 0.02f), Size(S * 0.16f, S * 0.22f))
        Mood.DIZZY -> {
            val m = Path().apply {
                moveTo(cx - S * 0.15f, my + S * 0.05f)
                quadraticTo(cx - S * 0.075f, my - S * 0.05f, cx, my + S * 0.05f)
                quadraticTo(cx + S * 0.075f, my + S * 0.15f, cx + S * 0.15f, my + S * 0.05f)
            }
            drawPath(m, Ink, style = Stroke(S * 0.06f, cap = StrokeCap.Round))
        }
        Mood.SLEEP -> drawCircle(Ink, S * (0.05f + 0.02f * sin(p.time * 1.6f)), Offset(cx, my + S * 0.05f))
        Mood.IDLE -> {
            if (kind == 1) {
                drawArc(
                    Ink, 0f, 160f, false, Offset(cx - S * 0.14f, my - S * 0.08f), Size(S * 0.14f, S * 0.12f),
                    style = Stroke(S * 0.04f, cap = StrokeCap.Round)
                )
                drawArc(
                    Ink, 20f, 160f, false, Offset(cx, my - S * 0.08f), Size(S * 0.14f, S * 0.12f),
                    style = Stroke(S * 0.04f, cap = StrokeCap.Round)
                )
            } else {
                drawArc(
                    Ink, 20f, 140f, false, Offset(cx - S * 0.14f, my - S * 0.1f), Size(S * 0.28f, S * 0.2f),
                    style = Stroke(S * 0.06f, cap = StrokeCap.Round)
                )
            }
        }
    }

    // نجوم الدوخة
    if (p.mood == Mood.DIZZY) {
        for (i in 0..2) {
            val a = p.time * 5f + i * 2.09f
            drawCircle(
                Color(0xFFFFD43B), S * 0.07f,
                Offset(cx + cos(a) * rx * 0.7f, cy - ry * 1.15f + sin(a) * S * 0.15f)
            )
        }
    }
}

private fun DrawScope.drawHat(p: Pet, cx: Float, cy: Float, ry: Float, S: Float) {
    if (p.hat == 0) return
    val top = cy - ry * 0.95f
    if (p.hat == 1) {
        val cone = Path().apply {
            moveTo(cx - S * 0.38f, top + S * 0.08f)
            lineTo(cx + S * 0.38f, top + S * 0.08f)
            lineTo(cx + S * 0.05f, top - S * 0.9f)
            close()
        }
        drawPath(cone, p.sp.accent)
        drawLine(Color.White, Offset(cx - S * 0.25f, top - S * 0.15f), Offset(cx + S * 0.22f, top - S * 0.3f), S * 0.06f, StrokeCap.Round)
        drawLine(Color.White, Offset(cx - S * 0.12f, top - S * 0.42f), Offset(cx + S * 0.14f, top - S * 0.52f), S * 0.05f, StrokeCap.Round)
        drawCircle(Color(0xFFFFD43B), S * 0.1f, Offset(cx + S * 0.05f, top - S * 0.9f))
    } else {
        val wd = S * 0.35f
        val hh = S * 0.14f
        val crown = Path().apply {
            moveTo(cx - wd, top + hh)
            lineTo(cx - wd, top - hh)
            lineTo(cx - wd / 2f, top)
            lineTo(cx, top - hh * 1.9f)
            lineTo(cx + wd / 2f, top)
            lineTo(cx + wd, top - hh)
            lineTo(cx + wd, top + hh)
            close()
        }
        drawPath(crown, Color(0xFFFFC83D))
        drawRect(Color(0x33000000), Offset(cx - wd, top + hh * 0.6f), Size(wd * 2f, hh * 0.4f))
        drawCircle(Color(0xFFE53935), S * 0.05f, Offset(cx, top + hh * 0.1f))
        drawCircle(Color(0xFF4DD2FF), S * 0.04f, Offset(cx - wd * 0.6f, top + hh * 0.3f))
        drawCircle(Color(0xFF7CFF8E), S * 0.04f, Offset(cx + wd * 0.6f, top + hh * 0.3f))
    }
}
