package com.example.fmsinhalakeyboard

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates compact, looping animated reaction GIFs locally as a fallback
 * when an online GIF URL is unavailable or the device is offline.
 */
object AnimatedGifGenerator {

    private const val WIDTH = 240
    private const val HEIGHT = 144
    private const val FRAME_COUNT = 6
    private const val FRAME_DELAY_MS = 110

    fun generateFallbackGif(item: GifItem, targetFile: File): File {
        val parent = targetFile.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }

        val accent = item.accentColorHex.toInt()
        val darkAccent = Color.rgb(
            (Color.red(accent) * 0.42f).toInt().coerceIn(0, 255),
            (Color.green(accent) * 0.42f).toInt().coerceIn(0, 255),
            (Color.blue(accent) * 0.42f).toInt().coerceIn(0, 255)
        )
        val lightAccent = Color.rgb(
            (Color.red(accent) + (255 - Color.red(accent)) * 0.35f).toInt().coerceIn(0, 255),
            (Color.green(accent) + (255 - Color.green(accent)) * 0.35f).toInt().coerceIn(0, 255),
            (Color.blue(accent) + (255 - Color.blue(accent)) * 0.35f).toInt().coerceIn(0, 255)
        )

        val encoder = AnimatedGifEncoder(WIDTH, HEIGHT, loopCount = 0)
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val pixels = IntArray(WIDTH * HEIGHT)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val sparklePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(190, 255, 255, 255)
        }
        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 44f
            color = Color.WHITE
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
            color = Color.WHITE
        }
        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 13.5f
            color = Color.argb(230, 255, 255, 255)
        }
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(135, 0, 0, 0)
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 10.5f
            typeface = Typeface.DEFAULT_BOLD
            color = Color.WHITE
        }

        val badgeRect = RectF(WIDTH - 46f, 8f, WIDTH - 10f, 26f)
        val cardRect = RectF(6f, 6f, WIDTH - 6f, HEIGHT - 6f)

        try {
            for (frame in 0 until FRAME_COUNT) {
                val phase = (frame.toFloat() / FRAME_COUNT.toFloat()) * (2f * PI.toFloat())
                val bounceY = sin(phase) * 5.5f
                val pulse = 0.5f + 0.5f * sin(phase)

                // Clear & draw animated gradient backdrop
                canvas.drawColor(darkAccent)
                val shiftX = cos(phase) * 28f
                bgPaint.shader = LinearGradient(
                    shiftX, 0f,
                    WIDTH - shiftX, HEIGHT.toFloat(),
                    intArrayOf(darkAccent, accent, lightAccent),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(cardRect, 20f, 20f, bgPaint)

                // Expanding subtle pulse ring behind emoji
                ringPaint.color = Color.argb((75 + pulse * 100).toInt(), 255, 255, 255)
                canvas.drawCircle(WIDTH / 2f, 48f, 22f + pulse * 15f, ringPaint)

                // Orbiting sparkle dots
                for (s in 0 until 4) {
                    val ang = phase + s * (PI.toFloat() / 2f)
                    val sx = WIDTH / 2f + cos(ang) * 78f
                    val sy = HEIGHT / 2f + sin(ang) * 44f
                    val sr = 2.5f + pulse * 2f
                    canvas.drawCircle(sx, sy, sr, sparklePaint)
                }

                // Bouncing emoji centerpiece
                canvas.drawText(item.badgeEmoji, WIDTH / 2f, 60f + bounceY, emojiPaint)

                // Title & caption
                val clippedTitle = if (item.title.length > 18) item.title.take(17) + "…" else item.title
                val clippedCaption = if (item.caption.length > 26) item.caption.take(25) + "…" else item.caption
                canvas.drawText(clippedTitle, WIDTH / 2f, 99f, titlePaint)
                canvas.drawText(clippedCaption, WIDTH / 2f, 121f, captionPaint)

                // Crisp GIF corner tag
                canvas.drawRoundRect(badgeRect, 6f, 6f, badgeBgPaint)
                canvas.drawText("GIF", badgeRect.centerX(), badgeRect.centerY() + 4f, badgeTextPaint)

                bitmap.getPixels(pixels, 0, WIDTH, 0, 0, WIDTH, HEIGHT)
                encoder.addFrame(pixels.copyOf(), FRAME_DELAY_MS)
            }
        } finally {
            bitmap.recycle()
        }

        val tmpFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        try {
            FileOutputStream(tmpFile).use { fos ->
                encoder.encodeTo(fos)
            }
            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
        } catch (e: Exception) {
            tmpFile.delete()
            throw e
        }
        return targetFile
    }
}
