package com.omari.bobo

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class EchoState { IDLE, LISTENING, PLAYING }

/**
 * تسجيل كلام الطفل ثم إعادته بصوت كل شخصية (حاد للقطة، غليظ للوحش...).
 * التسجيل يتوقف تلقائياً عند الصمت، والإعادة بتغيير سرعة التشغيل فيتغير الصوت.
 */
class Echo {
    var state by mutableStateOf(EchoState.IDLE)
        private set

    /** صحيحة فقط أثناء خروج الصوت فعلياً، ليحرّك المسرح فم الشخصية. */
    @Volatile var playing = false
        private set

    @Volatile private var cancelled = false
    @Volatile private var worker: Thread? = null
    private val main = Handler(Looper.getMainLooper())

    private companion object {
        const val SR = 16000
        const val CHUNK = SR / 50          // 20 مللي ثانية
        const val WAIT_SPEECH_SEC = 5      // أقصى انتظار لبدء الكلام
        const val MAX_SPEECH_SEC = 5       // أقصى طول للتسجيل
        const val SILENCE_END_MS = 800     // صمت ينهي التسجيل
    }

    /**
     * @param rates سرعة التشغيل لكل شخصية بالترتيب (أكبر من 1 = أحدّ).
     * @param onTurn تُستدعى على الخيط الرئيسي عند بدء كل شخصية: (رقمها، مدة كلامها بالثواني).
     * @param onEnd تُستدعى على الخيط الرئيسي عند الانتهاء: heard = هل سُمع كلام فعلاً.
     */
    fun start(rates: FloatArray, onTurn: (Int, Float) -> Unit, onEnd: (heard: Boolean) -> Unit) {
        if (state != EchoState.IDLE) return
        cancelled = false
        state = EchoState.LISTENING
        val t = Thread {
            var heard = false
            try {
                val data = record()
                if (data != null && !cancelled) {
                    heard = true
                    state = EchoState.PLAYING
                    for (i in rates.indices) {
                        if (cancelled) break
                        val sec = data.size / (SR * rates[i])
                        main.post { onTurn(i, sec) }
                        play(data, rates[i])
                        sleepCancellable(250)
                    }
                }
            } catch (_: Throwable) {
            } finally {
                playing = false
                state = EchoState.IDLE
                worker = null
                val h = heard && !cancelled
                main.post { onEnd(h) }
            }
        }
        worker = t
        t.start()
    }

    fun cancel() {
        cancelled = true
    }

    fun release() {
        cancelled = true
    }

    private fun sleepCancellable(ms: Long) {
        var t = 0L
        while (t < ms && !cancelled) {
            Thread.sleep(20)
            t += 20
        }
    }

    /** يسجل حتى يسمع كلاماً ثم يسكت. يعيد null إذا لم يُسمع شيء. */
    private fun record(): ShortArray? {
        val minBuf = AudioRecord.getMinBufferSize(
            SR, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) return null
        val rec = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC, SR,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                max(minBuf, CHUNK * 8) * 2
            )
        } catch (_: Throwable) {
            return null
        }
        if (rec.state != AudioRecord.STATE_INITIALIZED) {
            rec.release()
            return null
        }
        val cap = SR * (WAIT_SPEECH_SEC + MAX_SPEECH_SEC + 1)
        val buf = ShortArray(cap)
        val chunk = ShortArray(CHUNK)
        var pos = 0
        try {
            rec.startRecording()
            var noise = 0.0
            var calib = 0
            var thr = 700.0
            var speaking = false
            var startIdx = 0
            var lastVoice = 0
            var voiced = 0
            while (!cancelled && pos + CHUNK <= cap) {
                var got = 0
                while (got < CHUNK) {
                    val n = rec.read(chunk, got, CHUNK - got)
                    if (n <= 0) return null
                    got += n
                }
                System.arraycopy(chunk, 0, buf, pos, CHUNK)
                var sum = 0.0
                for (s in chunk) sum += s.toDouble() * s
                val rms = sqrt(sum / CHUNK)
                pos += CHUNK

                // أول 200 مللي ثانية: قياس ضجيج الغرفة
                if (calib < 10) {
                    noise += rms
                    calib++
                    if (calib == 10) thr = max(noise / 10.0 * 3.0, 600.0)
                    continue
                }
                if (!speaking) {
                    if (rms > thr) {
                        speaking = true
                        startIdx = max(0, pos - CHUNK * 9)
                        lastVoice = pos
                        voiced = 1
                    } else if (pos > SR * WAIT_SPEECH_SEC) {
                        return null
                    }
                } else {
                    if (rms > thr) {
                        lastVoice = pos
                        voiced++
                    }
                    val silentMs = (pos - lastVoice) * 1000L / SR
                    if (silentMs >= SILENCE_END_MS || pos - startIdx > SR * MAX_SPEECH_SEC) break
                }
            }
            if (cancelled || !speaking || voiced < 5) return null
            val end = min(pos, lastVoice + SR / 4)
            if (end - startIdx < SR / 3) return null
            return finish(buf.copyOfRange(startIdx, end))
        } catch (_: Throwable) {
            return null
        } finally {
            try {
                rec.stop()
            } catch (_: Throwable) {
            }
            rec.release()
        }
    }

    /** يرفع مستوى الصوت ويضيف تلاشياً بسيطاً في الأطراف لتجنب الطقطقة. */
    private fun finish(d: ShortArray): ShortArray {
        var peak = 1
        for (s in d) peak = max(peak, abs(s.toInt()))
        val gain = min(8f, 26000f / peak)
        val fade = SR / 100
        for (i in d.indices) {
            var v = d[i] * gain
            if (i < fade) v *= i / fade.toFloat()
            if (i >= d.size - fade) v *= (d.size - 1 - i) / fade.toFloat()
            d[i] = v.coerceIn(-32767f, 32767f).toInt().toShort()
        }
        return d
    }

    private fun play(data: ShortArray, rate: Float) {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SR)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(data.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(data, 0, data.size)
            var r = rate
            try {
                track.playbackRate = (SR * rate).toInt()
            } catch (_: Throwable) {
                r = 1f
            }
            playing = true
            track.play()
            val ms = (data.size * 1000L / (SR * r)).toLong() + 150
            var t = 0L
            while (t < ms && !cancelled) {
                Thread.sleep(20)
                t += 20
            }
            try {
                track.stop()
            } catch (_: Throwable) {
            }
        } finally {
            playing = false
            track.release()
        }
    }
}
