package com.omari.bobo

import android.content.Context

/** حفظ تقدم اللعب على الجهاز: اسم كل شخصية، قبعتها، وعدد مرات أكلها. */
object Save {
    private const val FILE = "bobo_progress"
    const val MAX_NAME = 12

    fun load(ctx: Context, stage: Stage) {
        try {
            val sp = ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            stage.hatState = sp.getInt("hatState", 0).coerceIn(0, 2)
            val mask = sp.getInt("picked", 7)
            stage.picked = (0..2).filter { mask and (1 shl it) != 0 }.toSet().ifEmpty { setOf(0, 1, 2) }
            stage.applyZoom()
            stage.pets.forEachIndexed { i, p ->
                val n = sp.getString("name$i", null)?.trim()
                p.name = if (n.isNullOrEmpty()) p.sp.nameAr else n.take(MAX_NAME)
                p.hat = sp.getInt("hat$i", 0).coerceIn(0, 2)
                p.eaten = sp.getInt("eaten$i", 0).coerceAtLeast(0)
            }
        } catch (_: Throwable) {
        }
    }

    fun save(ctx: Context, stage: Stage) {
        try {
            val e = ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            e.putInt("hatState", stage.hatState)
            e.putInt("picked", stage.picked.sumOf { 1 shl it })
            stage.pets.forEachIndexed { i, p ->
                e.putString("name$i", p.name)
                e.putInt("hat$i", p.hat)
                e.putInt("eaten$i", p.eaten)
            }
            e.apply()
        } catch (_: Throwable) {
        }
    }
}
