package com.adam.android

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

object AdamSpeech {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null

    fun speak(context: Context, text: String) {
        if (text.isBlank()) return
        QuranAudio.stop()
        val engine = tts
        if (engine == null) {
            pending = text
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val created = tts
                    if (created != null) {
                        prepareVoice(created)
                        ready = true
                        pending?.let { speakNow(it) }
                        pending = null
                    }
                }
            }
        } else if (ready) {
            speakNow(text)
        } else {
            pending = text
        }
    }

    private fun prepareVoice(engine: TextToSpeech) {
        runCatching {
            engine.language = Locale("ru", "RU")
            pickMaleVoice(engine)?.let { engine.voice = it }
            engine.setPitch(0.9f)
            engine.setSpeechRate(0.93f)
        }
    }

    private fun pickMaleVoice(engine: TextToSpeech): Voice? {
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val ruVoices = voices.filter { it.locale.language == "ru" }
        if (ruVoices.isEmpty()) return null
        return ruVoices.maxByOrNull { voice ->
            val name = voice.name.lowercase()
            var score = 0
            if (voice.locale.country.equals("RU", ignoreCase = true)) score += 4
            if (name.contains("female") || name.contains("woman")) score -= 8
            if (name.contains("male") || name.contains("man")) score += 8
            // Google TTS Russian: rud — мужской голос, rue/ruf — женские
            if (name.contains("-rud-") || name.contains("rud-local") || name.contains("rud-network")) {
                score += 10
            }
            if (name.contains("-rue-") || name.contains("-ruf-")) score -= 6
            // Samsung TTS
            if (name.contains("smtm")) score += 6
            if (name.contains("smtf")) score -= 6
            if (voice.quality >= Voice.QUALITY_HIGH) score += 2
            if (!voice.isNetworkConnectionRequired) score += 2
            score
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
        QuranAudio.stop()
    }
}

