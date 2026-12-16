package com.omari.bobo

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** النطق العربي عبر TextToSpeech، وإذا لم يتوفر صوت عربي يستخدم أصوات ثرثرة مولّدة. */
class Voice(ctx: Context) {
    private var tts: TextToSpeech? = null
    @Volatile var ready = false
    @Volatile var speaking = false
    var enabled by mutableStateOf(true)
    private var counter = 0

    init {
        tts = TextToSpeech(ctx.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val t = tts
                val r = t?.setLanguage(Locale("ar")) ?: TextToSpeech.LANG_NOT_SUPPORTED
                ready = r >= TextToSpeech.LANG_AVAILABLE
                t?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        speaking = true
                    }

                    override fun onDone(utteranceId: String?) {
                        speaking = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        speaking = false
                    }
                })
            }
        }
    }

    fun speak(text: String, pitch: Float, rate: Float) {
        if (!enabled) return
        val t = tts
        if (ready && t != null) {
            t.setPitch(pitch)
            t.setSpeechRate(rate)
            counter++
            val res = t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "u$counter")
            if (res == TextToSpeech.ERROR) Sfx.babble(220f * pitch)
        } else {
            Sfx.babble(220f * pitch)
        }
    }

    fun stop() {
        tts?.stop()
        speaking = false
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
