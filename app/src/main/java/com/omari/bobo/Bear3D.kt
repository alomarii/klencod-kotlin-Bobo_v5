package com.omari.bobo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.*

/** شكل بيضاوي مجسم: المركز وأنصاف الأقطار واللون، مع دوران حول نقطة (للأذرع). */
private class Part(
    val x: Float, val y: Float, val z: Float,
    val rx: Float, val ry: Float, val rz: Float,
    val color: Color, val arm: Float = 0f, val eye: Boolean = false
)

private val Fur = Color(0xFFB97A45)
private val Cream = Color(0xFFF3D9B1)
private val Dark = Color(0xFF2B1B17)

// المحور y للأعلى، و z نحو المشاهد
private val BEAR = listOf(
    Part(0f, -0.45f, 0f, 0.72f, 0.78f, 0.6f, Fur),
    Part(0f, -0.5f, 0.3f, 0.48f, 0.55f, 0.36f, Cream),
    Part(0f, 0.6f, 0.02f, 0.66f, 0.6f, 0.58f, Fur),
    Part(-0.5f, 1.08f, 0f, 0.24f, 0.24f, 0.14f, Fur), Part(0.5f, 1.08f, 0f, 0.24f, 0.24f, 0.14f, Fur),
    Part(-0.5f, 1.08f, 0.1f, 0.13f, 0.13f, 0.08f, Cream), Part(0.5f, 1.08f, 0.1f, 0.13f, 0.13f, 0.08f, Cream),
    Part(0f, 0.42f, 0.5f, 0.29f, 0.22f, 0.22f, Cream),
    Part(0f, 0.5f, 0.72f, 0.1f, 0.07f, 0.07f, Dark),
    Part(-0.23f, 0.72f, 0.53f, 0.09f, 0.11f, 0.07f, Dark, eye = true),
    Part(0.23f, 0.72f, 0.53f, 0.09f, 0.11f, 0.07f, Dark, eye = true),
    Part(-0.2f, 0.76f, 0.61f, 0.028f, 0.028f, 0.02f, Color.White, eye = true),
    Part(0.26f, 0.76f, 0.61f, 0.028f, 0.028f, 0.02f, Color.White, eye = true),
    Part(-0.78f, -0.35f, 0.08f, 0.22f, 0.48f, 0.22f, Fur, arm = -1f),
    Part(0.78f, -0.35f, 0.08f, 0.22f, 0.48f, 0.22f, Fur, arm = 1f),
    Part(-0.4f, -1.18f, 0.18f, 0.3f, 0.3f, 0.42f, Fur), Part(0.4f, -1.18f, 0.18f, 0.3f, 0.3f, 0.42f, Fur),
    Part(-0.4f, -1.18f, 0.56f, 0.17f, 0.17f, 0.07f, Cream), Part(0.4f, -1.18f, 0.56f, 0.17f, 0.17f, 0.07f, Cream)
)

private const val LAT = 12
private const val LON = 18

// نقاط كرة واحدة تُعاد لكل جزء
private val SPHERE: List<FloatArray> = buildList {
    for (i in 0..LAT) for (j in 0..LON) {
        val a = -PIf / 2f + PIf * i / LAT
        val b = TAU * j / LON
        add(floatArrayOf(cos(a) * sin(b), sin(a), cos(a) * cos(b)))
    }
}

private fun DrawScope3(
    scope: androidx.compose.ui.graphics.drawscope.DrawScope,
    yaw: Float, pitch: Float, time: Float, jump: Float
) = with(scope) {
    val pos = ArrayList<Offset>()
    val cols = ArrayList<Color>()
    val tris = ArrayList<Pair<Float, IntArray>>()
    val scale = min(size.width, size.height) * 0.28f
    val cy = cos(yaw); val sy = sin(yaw)
    val cp = cos(pitch); val sp = sin(pitch)
    val hop = sin(jump * PIf) * 0.5f
    val blink = if (time % 3.5f < 0.14f) 0.15f else 1f

    for (part in BEAR) {
        val base = pos.size
        val nz = FloatArray(SPHERE.size)
        val zs = FloatArray(SPHERE.size)
        val swing = part.arm * (0.45f + if (jump > 0f) 1.6f + sin(time * 14f) * 0.3f else sin(time * 2f) * 0.08f)
        val cs = cos(swing); val sn = sin(swing)
        SPHERE.forEachIndexed { k, u ->
            var x = part.x + u[0] * part.rx
            var y = part.y + u[1] * part.ry * (if (part.eye) blink else 1f)
            val z = part.z + u[2] * part.rz
            var nx = u[0] / part.rx
            var ny = u[1] / part.ry
            var n2 = u[2] / part.rz
            if (part.arm != 0f) {
                // تدوير الذراع حول الكتف
                val px = part.arm * 0.6f
                val dx = x - px; val dy = y
                x = px + dx * cs - dy * sn
                y = dx * sn + dy * cs
                val a = nx * cs - ny * sn
                ny = nx * sn + ny * cs
                nx = a
            }
            val len = sqrt(nx * nx + ny * ny + n2 * n2)
            nx /= len; ny /= len; n2 /= len
            // دوران المجسم كله ثم الإسقاط المنظوري
            val x1 = x * cy + z * sy
            val z1 = -x * sy + z * cy
            val y2 = y * cp - z1 * sp
            val z2 = y * sp + z1 * cp
            val nx1 = nx * cy + n2 * sy
            val nz1 = -nx * sy + n2 * cy
            val ny2 = ny * cp - nz1 * sp
            val nz2 = ny * sp + nz1 * cp
            val f = 6f / (6f - z2)
            pos.add(Offset(size.width / 2f + x1 * f * scale, size.height / 2f - (y2 + hop) * f * scale))
            val light = max(0f, -0.45f * nx1 + 0.6f * ny2 + 0.66f * nz2)
            val shine = light.pow(24) * 0.25f
            val grain = if (part.color == Fur) ((k * 37) % 7 - 3) * 0.012f else 0f
            val s = 0.38f + 0.7f * light + grain
            cols.add(Color(
                (part.color.red * s + shine).coerceIn(0f, 1f),
                (part.color.green * s + shine).coerceIn(0f, 1f),
                (part.color.blue * s + shine).coerceIn(0f, 1f)
            ))
            nz[k] = nz2
            zs[k] = z2
        }
        for (i in 0 until LAT) for (j in 0 until LON) {
            val a = i * (LON + 1) + j
            val b = a + LON + 1
            for (t in arrayOf(intArrayOf(a, a + 1, b), intArrayOf(a + 1, b + 1, b))) {
                if (nz[t[0]] + nz[t[1]] + nz[t[2]] <= -0.3f) continue
                val depth = zs[t[0]] + zs[t[1]] + zs[t[2]]
                tris.add(depth to intArrayOf(base + t[0], base + t[1], base + t[2]))
            }
        }
    }
    tris.sortBy { it.first }
    val indices = ArrayList<Int>(tris.size * 3)
    for (t in tris) for (i in t.second) indices.add(i)

    drawOval(Color(0x44000000), Offset(size.width / 2f - scale * 0.9f, size.height / 2f + scale * 1.45f),
        androidx.compose.ui.geometry.Size(scale * 1.8f, scale * 0.25f))
    drawIntoCanvas {
        it.drawVertices(
            Vertices(VertexMode.Triangles, pos, pos, cols, indices),
            BlendMode.Modulate, Paint().apply { color = Color.White }
        )
    }
}

@Composable
fun Bear3DScreen(onClose: () -> Unit) {
    var yaw by remember { mutableFloatStateOf(0.4f) }
    var pitch by remember { mutableFloatStateOf(0f) }
    var time by remember { mutableFloatStateOf(0f) }
    var jump by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameNanos { t ->
            val dt = if (last == 0L) 0f else ((t - last) / 1e9f).coerceAtMost(0.05f)
            last = t
            time += dt
            if (jump > 0f) jump = if (jump + dt >= 1f) 0f else jump + dt
        }
    }
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFBDE3FF), Color(0xFFFFE3C4))))
            .pointerInput(Unit) {
                detectTapGestures {
                    if (jump == 0f) {
                        jump = 0.001f
                        Sfx.play(Sound.GIGGLE)
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, d ->
                    change.consume()
                    yaw += d.x * 0.01f
                    pitch = (pitch + d.y * 0.005f).coerceIn(-0.6f, 0.6f)
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) { DrawScope3(this, yaw, pitch, time, jump) }
        Button(onClose, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp)) {
            Text("رجوع للأصدقاء")
        }
    }
}
