package com.omari.bobo

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/** موسيقى رقص مولّدة برمجياً (كيك + هات + باس + لحن) بحلقة مدتها 8 ضربات. */
object Music {
    private const val SR = 22050
    private const val BEAT = 11812                       // عينات الضربة (≈112 BPM)
    val BEAT_SEC: Float = BEAT.toFloat() / SR
    private var track: AudioTrack? = null
    @Volatile private var preparing = false
    @Volatile var t0 = 0L

    fun prepare() {
        if (track != null || preparing) return
        preparing = true
        Thread {
            try {
                build()
            } catch (_: Throwable) {
            } finally {
                preparing = false
            }
        }.start()
    }

    fun start() {
        t0 = System.nanoTime()
        try {
            track?.play()
        } catch (_: Throwable) {
        }
    }

    fun stop() {
        try {
            track?.pause()
            track?.setPlaybackHeadPosition(0)
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            track?.release()
        } catch (_: Throwable) {
        }
        track = null
    }

    private fun build() {
        val total = BEAT * 8
        val buf = FloatArray(total)
        val rnd = Random(1)

        fun kick(s0: Int) {
            var ph = 0.0
            for (n in 0 until 6000) {
                if (s0 + n >= total) break
                val t = n.toDouble() / SR
                val f = 45.0 + 110.0 * exp(-t * 35.0)
                ph += 2.0 * PI * f / SR
                buf[s0 + n] += (sin(ph) * exp(-t * 9.0) * 0.9).toFloat()
            }
        }

        fun noise(s0: Int, len: Int, decay: Double, amp: Float) {
            for (n in 0 until len) {
                if (s0 + n >= total) break
                val t = n.toDouble() / SR
                buf[s0 + n] += ((rnd.nextFloat() * 2f - 1f) * exp(-t * decay) * amp).toFloat()
            }
        }

        fun tone(s0: Int, len: Int, f: Double, decay: Double, amp: Float, harm: Double) {
            var ph = 0.0
            for (n in 0 until len) {
                if (s0 + n >= total) break
                val t = n.toDouble() / SR
                ph += 2.0 * PI * f / SR
                val v = sin(ph) + harm * sin(2.0 * ph)
                buf[s0 + n] += (v * exp(-t * decay) * amp).toFloat()
            }
        }

        val bass = doubleArrayOf(110.0, 110.0, 130.8, 98.0, 110.0, 110.0, 146.8, 98.0)
        val scale = doubleArrayOf(440.0, 523.25, 587.33, 659.25, 783.99, 880.0)
        val pat = intArrayOf(0, 2, 3, 2, 4, 3, 2, 0, 1, 3, 4, 5, 4, 3, 2, 1)

        for (b in 0 until 8) {
            val s0 = b * BEAT
            kick(s0)
            noise(s0 + BEAT / 2, 1500, 60.0, 0.22f)           // هات
            if (b % 4 == 1 || b % 4 == 3) noise(s0, 3500, 25.0, 0.35f) // تصفيق
            tone(s0, (BEAT * 0.45).toInt(), bass[b], 5.0, 0.4f, 0.3)
            tone(s0 + BEAT / 2, (BEAT * 0.3).toInt(), bass[b], 7.0, 0.25f, 0.3)
        }
        for (e in 0 until 16) {
            tone(e * (BEAT / 2), (BEAT * 0.45).toInt(), scale[pat[e]], 7.0, 0.2f, 0.25)
        }

        val data = ShortArray(total)
        for (i in 0 until total) data[i] = (tanh(buf[i] * 1.2f) * 0.9f * Short.MAX_VALUE).toInt().toShort()

        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SR)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(total * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        t.write(data, 0, total)
        t.setLoopPoints(0, total, -1)
        t.setVolume(0.7f)
        track = t
    }
}
