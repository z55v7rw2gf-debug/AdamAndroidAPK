package com.adam.android

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

object AdamSpeech {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null

    fun speak(context: Context, text: String) {
        if (text.isBlank()) return
        val engine = tts
        if (engine == null) {
            pending = text
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ready = true
                    tts?.language = Locale("ru", "RU")
                    pending?.let { speakNow(it) }
                    pending = null
                }
            }
        } else if (ready) {
            speakNow(text)
        } else {
            pending = text
        }
    }

    private fun speakNow(text: String) {
        val engine = tts ?: return
        runCatching {
            engine.stop()
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "adam_speech")
        }
    }

    fun stop() {
        pending = null
        runCatching { tts?.stop() }
    }
}
