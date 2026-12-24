package com.adam.android

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.sin

fun adamHadithSource(hadith: String): String =
    if (hadith.contains("один из лучших ваших дней — это пятница")) {
        "Сунан Абу Дауда, 1047 · Сунан Ибн Маджи, 1085"
    } else {
        "Сахих аль-Бухари"
}

object StoryShare {

    private const val STORY_W = 1080
    private const val STORY_H = 1920
    private const val PANEL_LEFT = 48f
    private const val PANEL_RIGHT = STORY_W - 48f
    private const val PANEL_TOP = 470f
    private const val PANEL_BOTTOM = 1680f
    private const val CONTENT_LEFT = 92f
    private const val CONTENT_WIDTH = STORY_W - 184
    private const val CONTENT_TOP = 522f
    private const val CONTENT_BOTTOM = 1628f

    private val GOLD = Color.rgb(233, 195, 117)
    private val TEXT_COLOR = Color.rgb(244, 241, 234)
    private val SOFT_TEXT = Color.rgb(228, 224, 214)
    private val MUTED_TEXT = Color.rgb(155, 158, 150)

    private sealed class Block {
        data class Label(val text: String) : Block()
        data class SubLabel(val text: String) : Block()
        data class Arabic(val text: String) : Block()
        data class Transcription(val label: String, val text: String) : Block()
        data class Body(val text: String) : Block()
        data class Source(val text: String) : Block()
    }

    fun shareDua(context: Context, dua: Dua) {
        val blocks = mutableListOf<Block>()
        blocks.add(Block.Label("ДУА"))
        blocks.add(Block.Arabic(dua.arabic))
        if (dua.transcription.isNotBlank()) {
            blocks.add(Block.Transcription("КАК ЧИТАТЬ", dua.transcription))
        }
        blocks.add(Block.Body(dua.translation))
        blocks.add(Block.Source(dua.source))
        val fallback = buildString {
            append(dua.arabic)
            if (dua.transcription.isNotBlank()) {
                append("\n\n")
                append(dua.transcription)
            }
            append("\n\n")
            append(dua.translation)
            append("\n\n")
            append(dua.source)
        }
        shareStory(context, blocks, fallback)
    }

    fun shareHadith(context: Context, hadith: String, extra: HadithExtra?) {
        val source = adamHadithSource(hadith)
        val blocks = mutableListOf<Block>()
        blocks.add(Block.Label("ХАДИС"))
        blocks.add(Block.Body(hadith))
        if (extra != null) {
            blocks.add(Block.SubLabel(extra.note.uppercase()))
            blocks.add(Block.Arabic(extra.arabic))
            blocks.add(Block.Transcription("КАК ЧИТАТЬ", extra.transcription))
        }
        blocks.add(Block.Source(source))
        val fallback = buildString {
            append(hadith)
            if (extra != null) {
                append("\n\n")
                append(extra.arabic)
                append("\n\n")
                append(extra.transcription)
            }
            append("\n\n")
            append(source)
        }
        shareStory(context, blocks, fallback)
    }

    private fun shareStory(context: Context, blocks: List<Block>, fallbackText: String) {
        val bitmap = drawStory(context, blocks)
        val dir = File(context.cacheDir, "stories").apply { mkdirs() }
        val file = File(dir, "adam_story_${System.currentTimeMillis()}.png")
        runCatching {
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
        }
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
        val send = if (uri != null) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, fallbackText)
                putExtra(Intent.EXTRA_SUBJECT, "Яхья")
                clipData = ClipData.newRawUri("story", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, fallbackText)
            }
        }
        val chooser = Intent.createChooser(send, "Поделиться").apply {
            if (uri != null) {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        runCatching {
            context.startActivity(chooser)
        }.onFailure {
            val text = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, fallbackText)
            }
            runCatching { context.startActivity(Intent.createChooser(text, "Поделиться")) }
        }
    }

    private fun paintText(size: Float, bold: Boolean, color: Int, letter: Float = 0f): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            typeface = Typeface.create(
                "sans-serif",
                if (bold) Typeface.BOLD else Typeface.NORMAL
            )
            this.color = color
            letterSpacing = letter
        }
    }

    private fun textLayout(
        text: String,
        paint: TextPaint,
        alignment: Layout.Alignment,
        rtl: Boolean,
        lineSpacingAdd: Float
    ): StaticLayout {
        val builder = StaticLayout.Builder.obtain(text, 0, text.length, paint, CONTENT_WIDTH.toInt())
            .setAlignment(alignment)
            .setIncludePad(false)
            .setLineSpacing(lineSpacingAdd, 1.1f)
        if (rtl) {
            builder.setTextDirection(TextDirectionHeuristics.RTL)
        }
        return builder.build()
    }

    private fun runBlocks(canvas: Canvas?, blocks: List<Block>, scale: Float): Float {
        var y = CONTENT_TOP
        blocks.forEachIndexed { index, block ->
            if (index > 0) y += 18f * scale
            when (block) {
                is Block.Label -> {
                    val p = paintText(28f * scale, true, GOLD, 0.14f)
                    if (canvas != null) canvas.drawText(block.text, CONTENT_LEFT, y - p.fontMetrics.ascent, p)
                    y += (p.fontMetrics.descent - p.fontMetrics.ascent) + 12f * scale
                }
                is Block.SubLabel -> {
                    val p = paintText(24f * scale, true, GOLD, 0.1f)
                    if (canvas != null) canvas.drawText(block.text, CONTENT_LEFT, y - p.fontMetrics.ascent, p)
                    y += (p.fontMetrics.descent - p.fontMetrics.ascent) + 8f * scale
                }
                is Block.Arabic -> {
                    val p = paintText(54f * scale, false, TEXT_COLOR)
                    val layout = textLayout(
                        block.text,
                        p,
                        Layout.Alignment.ALIGN_OPPOSITE,
                        rtl = true,
                        lineSpacingAdd = 8f * scale
                    )
                    if (canvas != null) {
                        canvas.save()
                        canvas.translate(CONTENT_LEFT, y)
                        layout.draw(canvas)
                        canvas.restore()
                    }
                    y += layout.height + 14f * scale
                }
                is Block.Transcription -> {
                    val lp = paintText(22f * scale, true, GOLD, 0.14f)
                    if (canvas != null) canvas.drawText(block.label, CONTENT_LEFT, y - lp.fontMetrics.ascent, lp)
                    y += (lp.fontMetrics.descent - lp.fontMetrics.ascent) + 6f * scale
                    val p = paintText(32f * scale, false, SOFT_TEXT)
                    val layout = textLayout(
                        block.text,
                        p,
                        Layout.Alignment.ALIGN_NORMAL,
                        rtl = false,
                        lineSpacingAdd = 4f * scale
                    )
                    if (canvas != null) {
                        canvas.save()
                        canvas.translate(CONTENT_LEFT, y)
                        layout.draw(canvas)
                        canvas.restore()
                    }
                    y += layout.height + 12f * scale
                }
                is Block.Body -> {
                    val p = paintText(34f * scale, false, TEXT_COLOR)
                    val layout = textLayout(
                        block.text,
                        p,
                        Layout.Alignment.ALIGN_NORMAL,
                        rtl = false,
                        lineSpacingAdd = 5f * scale
                    )
                    if (canvas != null) {
                        canvas.save()
                        canvas.translate(CONTENT_LEFT, y)
                        layout.draw(canvas)
                        canvas.restore()
                    }
                    y += layout.height + 12f * scale
                }
                is Block.Source -> {
                    val p = paintText(24f * scale, false, MUTED_TEXT)
                    if (canvas != null) canvas.drawText(block.text, CONTENT_LEFT, y - p.fontMetrics.ascent, p)
                    y += (p.fontMetrics.descent - p.fontMetrics.ascent)
                }
            }
        }
        return y
    }

    private fun drawCentered(canvas: Canvas, text: String, top: Float, paint: TextPaint) {
        val x = (STORY_W - paint.measureText(text)) / 2f
        canvas.drawText(text, x, top - paint.fontMetrics.ascent, paint)
    }

    private fun drawMotif(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD }
        val outer = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        val inner = Path().apply { addCircle(cx + r * 0.5f, cy - r * 0.36f, r * 0.8f, Path.Direction.CW) }
        val crescent = Path().apply { op(outer, inner, Path.Op.DIFFERENCE) }
        canvas.drawPath(crescent, gold)

        val sx = cx + r * 1.48f
        val sy = cy - r * 0.8f
        val outerR = r * 0.36f
        val innerR = outerR * 0.42f
        val star = Path()
        for (i in 0 until 16) {
            val rad = if (i % 2 == 0) outerR else innerR
            val angle = Math.toRadians((-90 + i * 22.5).toDouble())
            val px = sx + (rad * cos(angle)).toFloat()
            val py = sy + (rad * sin(angle)).toFloat()
            if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
        }
        star.close()
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = GOLD
        }
        canvas.drawPath(star, stroke)
    }

    private fun drawBackground(canvas: Canvas) {
        val bg = Paint().apply {
            shader = RadialGradient(
                540f,
                300f,
                1250f,
                Color.rgb(24, 74, 54),
                Color.rgb(5, 21, 16),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPaint(bg)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.argb(70, 233, 195, 117)
        }
        canvas.drawRoundRect(RectF(44f, 44f, STORY_W - 44f, STORY_H - 44f), 64f, 64f, border)

        val panel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(13, 37, 27) }
        val panelRect = RectF(PANEL_LEFT, PANEL_TOP, PANEL_RIGHT, PANEL_BOTTOM)
        canvas.drawRoundRect(panelRect, 48f, 48f, panel)

        val panelBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(70, 233, 195, 117)
        }
        canvas.drawRoundRect(panelRect, 48f, 48f, panelBorder)
    }

    private var logoBitmap: Bitmap? = null

    private fun loadLogo(context: Context): Bitmap? {
        logoBitmap?.let { if (!it.isRecycled) return it }
        return runCatching {
            context.assets.open("yahya_logo.png").use { BitmapFactory.decodeStream(it) }
        }.getOrNull()?.also { logoBitmap = it }
    }

    private fun drawHeader(canvas: Canvas, logo: Bitmap?) {
        if (logo != null) {
            val size = 300f
            val left = (STORY_W - size) / 2f
            val dst = RectF(left, 58f, left + size, 58f + size)
            canvas.drawBitmap(
                logo,
                null,
                dst,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            val tagline = paintText(22f, false, GOLD, 0.06f)
            drawCentered(canvas, "намаз · хадисы · дуа · тасбих", 374f, tagline)
            return
        }
        drawMotif(canvas, 500f, 186f, 52f)

        val title = paintText(86f, true, GOLD, 0.16f)
        title.typeface = Typeface.create("serif", Typeface.BOLD)
        drawCentered(canvas, "ЯХЬЯ", 254f, title)

        val subtitle = paintText(25f, true, Color.rgb(214, 210, 200), 0.1f)
        drawCentered(canvas, "МУСУЛЬМАНСКИЙ ПОМОЩНИК", 350f, subtitle)

        val tagline = paintText(22f, false, GOLD, 0.06f)
        drawCentered(canvas, "намаз · хадисы · дуа · тасбих", 392f, tagline)
    }

    private fun drawFooter(canvas: Canvas) {
        val handle = paintText(28f, true, GOLD, 0.06f)
        drawCentered(canvas, "@yahya.namaz", 1704f, handle)
    }

    private fun drawStory(context: Context, blocks: List<Block>): Bitmap {
        val bitmap = Bitmap.createBitmap(STORY_W, STORY_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawBackground(canvas)
        drawHeader(canvas, loadLogo(context))

        val available = CONTENT_BOTTOM - CONTENT_TOP
        var scale = 1.0f
        while (scale > 0.42f && runBlocks(null, blocks, scale) > available) {
            scale -= 0.04f
        }
        runBlocks(canvas, blocks, scale)
        drawFooter(canvas)
        return bitmap
    }
}
