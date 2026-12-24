package com.adam.android

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri

object QuranAudio {

    private const val RECITER = "Alafasy_128kbps"
    private const val BASE_URL = "https://everyayah.com/data/$RECITER/"
    private val quranRefRegex =
        Regex("""(\d{1,3})\s*:\s*(\d{1,3})(?:\s*[–\-—]\s*(\d{1,3}))?""")

    private var player: MediaPlayer? = null
    private var queue: List<String> = emptyList()
    private var index = 0
    private var onFailure: (() -> Unit)? = null

    fun ayahUrls(source: String): List<String> {
        val isQuran = source.contains("Коран", ignoreCase = true) ||
            source.contains("Аят", ignoreCase = true)
        if (!isQuran) return emptyList()
        val match = quranRefRegex.find(source) ?: return emptyList()
        val surah = match.groupValues[1].toIntOrNull() ?: return emptyList()
        val first = match.groupValues[2].toIntOrNull() ?: return emptyList()
        val last = match.groupValues[3].toIntOrNull() ?: first
        if (surah !in 1..114 || first !in 1..286) return emptyList()
        val end = if (last >= first && last <= 286) last else first
        return (first..minOf(end, first + 10)).map { ayah ->
            BASE_URL + String.format("%03d%03d.mp3", surah, ayah)
        }
    }

    fun play(context: Context, source: String, onFail: () -> Unit): Boolean {
        val urls = ayahUrls(source)
        if (urls.isEmpty()) return false
        stop()
        queue = urls
        index = 0
        onFailure = onFail
        playCurrent(context.applicationContext)
        return true
    }

    private fun playCurrent(context: Context) {
        val url = queue.getOrNull(index)
        if (url == null) {
            stop()
            return
        }
        val mediaPlayer = MediaPlayer()
        player = mediaPlayer
        mediaPlayer.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        mediaPlayer.setOnCompletionListener {
            runCatching { it.release() }
            if (player === it) player = null
            index += 1
            if (index < queue.size) playCurrent(context) else stop()
        }
        mediaPlayer.setOnErrorListener { _, _, _ ->
            runCatching { mediaPlayer.release() }
            if (player === mediaPlayer) player = null
            fail()
            true
        }
        runCatching {
            mediaPlayer.setDataSource(context, Uri.parse(url))
            mediaPlayer.setOnPreparedListener { prepared ->
                if (player === prepared) runCatching { prepared.start() }
            }
            mediaPlayer.prepareAsync()
        }.onFailure {
            runCatching { mediaPlayer.release() }
            if (player === mediaPlayer) player = null
            fail()
        }
    }

    private fun fail() {
        val callback = onFailure
        onFailure = null
        queue = emptyList()
        index = 0
        callback?.invoke()
    }

    fun stop() {
        val current = player
        player = null
        if (current != null) {
            runCatching { if (current.isPlaying) current.stop() }
            runCatching { current.release() }
        }
        queue = emptyList()
        index = 0
        onFailure = null
    }
}
