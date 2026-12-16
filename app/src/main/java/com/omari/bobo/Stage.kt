package com.omari.bobo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.random.Random

class Line(val who: Int, val text: String, val action: Int = 0)

private val SCRIPT = listOf(
    Line(0, "مرحباً يا أصدقائي! أنا بوبو."),
    Line(1, "وأنا ميمي. ما أجمل هذا اليوم!"),
    Line(2, "وأنا زغبول! هل أحد جائع؟"),
    Line(0, "أنا جائع قليلاً، لكنني أريد الرقص أكثر!"),
    Line(1, "هيا نرقص! واحد، اثنان، ثلاثة!", 1),
    Line(2, "أنا أحب هذه الموسيقى!"),
    Line(0, "انظروا كيف أدور!"),
    Line(1, "فرائي ناعم وأنا أرقص بخفة."),
    Line(2, "هاهاها، أنتم رائعون!"),
    Line(0, "شكراً لأنك لعبت معنا!", 2),
    Line(1, "عد إلينا قريباً!")
)

class Food(var x: Float, var y: Float, val kind: Int) {
    var vy = 0f
    var landed = false
}

/** المسرح: الشخصيات الثلاث + الموسيقى + الطعام + الحوار. */
class Stage(private val voice: Voice, val echo: Echo = Echo()) {
    val pets = listOf(Pet(SPECIES[0], 0), Pet(SPECIES[1], 1), Pet(SPECIES[2], 2))
    var w = 0f
    var h = 0f
    var party by mutableStateOf(false)
    private var partyStart = 0L
    var beat = 0f
    private var lastBeat = -1
    val food = ArrayList<Food>()
    val confetti = ArrayList<Particle>()
    private var speaker: Pet? = null
    private var echoPet: Pet? = null
    var hatState = 0
    var picked by mutableStateOf(setOf(0, 1, 2))
    val active: List<Pet> get() = pets.filter { it.idx in picked }
    var ball: Ball? = null
    val bubbles = ArrayList<Bubble>()

    fun applyZoom() {
        val z = when (picked.size) { 1 -> 1.4f; 2 -> 1.18f; else -> 1f }
        for (p in pets) p.zoom = z
    }

    /** اختيار شخصية أو إلغاؤها، مع بقاء واحدة على الأقل. */
    fun toggle(i: Int) {
        if (i in picked && picked.size == 1) return
        echo.cancel()
        voice.stop()
        val p = friends[i]
        if (i in picked) picked = picked - i
        else {
            picked = picked + i
            p.y = h * 0.2f
            p.vx = 0f
            p.vy = 0f
            p.wake()
        }
        applyZoom()
        Sfx.play(Sound.BOING)
        onChange()
    }
    var onChange: () -> Unit = {}
    var dim = 0f

    init {
        for (p in pets) {
            p.sfx = { Sfx.play(it) }
            p.onChange = { onChange() }
            p.onSpeak = { pet, text ->
                speaker = pet
                voice.speak(text, pet.sp.pitch, pet.sp.rate)
            }
        }
        Music.prepare()
    }

    /** يسمع الطفل ثم تعيد الشخصيات الثلاث كلامه بأصواتها. */
    fun startEcho(onEnd: (Boolean) -> Unit) {
        val friends = active
        val rates = FloatArray(friends.size) { (friends[it].sp.pitch * 0.95f).coerceIn(0.65f, 1.9f) }
        echo.start(
            rates,
            onTurn = { i, _ ->
                val p = pets[i]
                echoPet = p
                p.mimic()
                Sfx.play(Sound.SQUEAK)
            },
            onEnd = { heard ->
                echoPet = null
                onEnd(heard)
            }
        )
    }

    fun resize(nw: Float, nh: Float) {
        w = nw
        h = nh
        for (p in pets) p.resize(nw, nh)
    }

    fun pick(px: Float, py: Float): Pet? =
        active.sortedByDescending { it.ground }.firstOrNull { it.hit(px, py) }

    fun nearest(px: Float): Pet? = active.filter { !it.held }.minByOrNull { abs(it.x - px) }

    fun enableParty(on: Boolean) {
        if (on == party) return
        party = on
        if (on) {
            partyStart = System.nanoTime()
            Music.start()
            Sfx.play(Sound.YAY)
        } else {
            Music.stop()
            lastBeat = -1
        }
    }

    fun cycleHats() {
        hatState = (hatState + 1) % 3
        pets.forEachIndexed { i, p ->
            p.hat = if (hatState == 0) 0 else ((hatState + i - 1) % 2) + 1
        }
        Sfx.play(Sound.SQUEAK)
        onChange()
    }

    fun dropFood() {
        if (w <= 0f) return
        food.add(Food(w * 0.1f + Random.nextFloat() * w * 0.8f, -40f, Random.nextInt(3)))
    }

    suspend fun runDialogue() {
        for (l in SCRIPT) {
            if (l.who !in picked) continue
            pets[l.who].say(l.text)
            if (l.action == 1) enableParty(true)
            if (l.action == 2) enableParty(false)
            if (voice.ready && voice.enabled) {
                var t = 0L
                while (!voice.speaking && t < 1500L) {
                    delay(50)
                    t += 50
                }
                while (voice.speaking && t < 12000L) {
                    delay(100)
                    t += 100
                }
                delay(350)
            } else {
                delay((l.text.length * 75L).coerceIn(1300L, 5500L))
            }
        }
    }

    fun step(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0.001f, 0.033f)
        val pets = active
        stepToys(dt)
        beat = if (party) ((System.nanoTime() - partyStart) / 1e9f) / Music.BEAT_SEC else 0f

        if (voice.speaking) speaker?.keepTalking()
        if (echo.playing) echoPet?.keepTalking()
        if (echo.state == EchoState.LISTENING) {
            for (p in pets) if (!p.held) p.lookSoft(w * 0.5f, h * 0.6f)
        }
        for (p in pets) p.step(dt, beat, party)

        // ابتعاد لطيف بين الشخصيات
        for (i in pets.indices) {
            for (j in i + 1 until pets.size) {
                val a = pets[i]
                val b = pets[j]
                if (a.held || b.held || !a.onGround || !b.onGround) continue
                val d = b.x - a.x
                val minD = (a.rx + b.rx) * 0.9f
                if (abs(d) < minD) {
                    val s = if (d >= 0f) 1f else -1f
                    val corr = (minD - abs(d)) * min(1f, dt * 6f) * 0.5f
                    a.x -= s * corr
                    b.x += s * corr
                }
            }
        }

        // الأخريات تنظر إلى من تم رفعه
        val heldPet = pets.firstOrNull { it.held }
        if (heldPet != null) {
            for (p in pets) if (p !== heldPet && !p.held) p.lookSoft(heldPet.x, heldPet.y)
        }

        // طعام
        val foodGround = h * 0.80f
        val fit = food.iterator()
        while (fit.hasNext()) {
            val f = fit.next()
            if (!f.landed) {
                f.vy += h * 2f * dt
                f.y += f.vy * dt
                if (f.y >= foodGround) {
                    f.y = foodGround
                    f.landed = true
                    for (p in pets) p.wake()
                }
            } else {
                var best: Pet? = null
                var bd = Float.MAX_VALUE
                for (p in pets) {
                    if (p.held || p.mood == Mood.SLEEP) continue
                    val d = abs(p.x - f.x)
                    if (d < bd) {
                        bd = d
                        best = p
                    }
                }
                val b = best
                if (b != null) {
                    b.lookSoft(f.x, f.y)
                    if (bd < b.S * 0.9f && b.onGround) {
                        b.eat()
                        fit.remove()
                    } else {
                        b.goTo(f.x)
                    }
                }
            }
        }

        // قصاصات الحفلة
        val bi = floor(beat).toInt()
        if (party && bi != lastBeat) {
            lastBeat = bi
            repeat(5) {
                confetti.add(
                    Particle(
                        Random.nextFloat() * w, -20f,
                        (Random.nextFloat() - 0.5f) * 60f, h * (0.2f + Random.nextFloat() * 0.2f),
                        4f, 4, 8f + Random.nextFloat() * 8f
                    )
                )
            }
            while (confetti.size > 150) confetti.removeAt(0)
        }
        val cit = confetti.iterator()
        while (cit.hasNext()) {
            val q = cit.next()
            q.life -= dt
            q.x += q.vx * dt + kotlin.math.sin(q.life * 4f + q.size) * 0.6f
            q.y += q.vy * dt
            if (q.life <= 0f || q.y > h) cit.remove()
        }

        val allSleep = pets.all { it.mood == Mood.SLEEP }
        dim += ((if (allSleep) 0.35f else 0f) - dim) * min(1f, dt * 2f)
    }
}
