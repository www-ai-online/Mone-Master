package com.example.fmsinhalakeyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import kotlin.math.max
import kotlin.math.min

/**
 * Renders standalone Sinhala vowel signs/pillam using the device's real Unicode Sinhala
 * font while cleanly stripping the exact font-matched dotted circle (U+25CC).
 */
object SinhalaGlyphRenderer {

    private const val DOTTED_CIRCLE = "\u25CC"
    private const val REF_POST_AA = "\u25CC\u0DCF" // ◌ා (right of ◌)
    private const val REF_ABOVE_I = "\u25CC\u0DD2" // ◌ි (above ◌)
    private const val REF_BELOW_U = "\u25CC\u0DD4" // ◌ු (below ◌)

    private data class DottedCircleTemplate(
        val width: Int,
        val height: Int,
        val topOffset: Int,
        val baselineY: Float,
        val alpha: IntArray,
        val activeX: IntArray,
        val activeY: IntArray,
        val activeA: IntArray,
        val gapX: IntArray,
        val gapY: IntArray
    )

    private val bitmapCache = HashMap<String, Bitmap>()
    private val templateCache = HashMap<Int, DottedCircleTemplate?>()

    fun getSignDrawable(
        context: Context,
        sign: String,
        textSizePx: Float,
        tintColor: Int,
        fallbackResId: Int? = FmKeyboardLayouts.SIGN_DRAWABLE_MAP[sign]
    ): Drawable? {
        val bmp = getOrRenderGlyphBitmap(sign, textSizePx)
        if (bmp != null) {
            return BitmapDrawable(context.resources, bmp).apply {
                setTint(tintColor)
            }
        }
        if (fallbackResId != null) {
            return context.getDrawable(fallbackResId)?.mutate()?.apply {
                setTint(tintColor)
            }
        }
        return null
    }

    private fun getOrRenderGlyphBitmap(sign: String, textSizePx: Float): Bitmap? {
        val key = "$sign@${textSizePx.toInt()}"
        bitmapCache[key]?.let { return it }

        val rendered = renderGlyphWithoutDottedCircle(sign, textSizePx)
        if (rendered != null) {
            bitmapCache[key] = rendered
        }
        return rendered
    }

    private fun getOrBuildTemplate(renderPx: Float, paint: Paint): DottedCircleTemplate? {
        val cacheKey = renderPx.toInt()
        if (templateCache.containsKey(cacheKey)) {
            return templateCache[cacheKey]
        }

        val refW = (renderPx * 2.5f).toInt().coerceAtLeast(48)
        val refH = (renderPx * 2.4f).toInt().coerceAtLeast(48)
        val originX = renderPx * 0.65f
        val baselineY = refH * 0.58f

        val aAa = renderTextAlpha(REF_POST_AA, refW, refH, originX, baselineY, paint)
        val aIi = renderTextAlpha(REF_ABOVE_I, refW, refH, originX, baselineY, paint)
        val aUu = renderTextAlpha(REF_BELOW_U, refW, refH, originX, baselineY, paint)

        val (dxIi, dyIi) = findBestShift(aAa, aIi, refW, refH)
        val (dxUu, dyUu) = findBestShift(aAa, aUu, refW, refH)

        val intersected = IntArray(refW * refH)
        var tLeft = refW
        var tTop = refH
        var tRight = -1
        var tBottom = -1
        var activeCount = 0

        for (y in 0 until refH) {
            val iiY = y - dyIi
            val uuY = y - dyUu
            if (iiY !in 0 until refH || uuY !in 0 until refH) continue

            val rowOff = y * refW
            val iiRow = iiY * refW
            val uuRow = uuY * refW

            for (x in 0 until refW) {
                val iiX = x - dxIi
                val uuX = x - dxUu
                if (iiX !in 0 until refW || uuX !in 0 until refW) continue

                val v = min(
                    aAa[rowOff + x],
                    min(aIi[iiRow + iiX], aUu[uuRow + uuX])
                )
                intersected[rowOff + x] = v
                if (v > 15) {
                    activeCount++
                    if (x < tLeft) tLeft = x
                    if (x > tRight) tRight = x
                    if (y < tTop) tTop = y
                    if (y > tBottom) tBottom = y
                }
            }
        }

        val template = if (tRight >= tLeft && tBottom >= tTop && activeCount >= 12) {
            val tw = tRight - tLeft + 1
            val th = tBottom - tTop + 1
            val alpha = IntArray(tw * th)
            val actX = IntArray(activeCount)
            val actY = IntArray(activeCount)
            val actA = IntArray(activeCount)
            val gX = ArrayList<Int>()
            val gY = ArrayList<Int>()
            var k = 0

            for (ty in 0 until th) {
                val srcOff = (tTop + ty) * refW + tLeft
                val dstOff = ty * tw
                for (tx in 0 until tw) {
                    val a = intersected[srcOff + tx]
                    alpha[dstOff + tx] = a
                    if (a > 15) {
                        actX[k] = tx
                        actY[k] = ty
                        actA[k] = a
                        k++
                    } else if ((tx % 3 == 1) && (ty % 3 == 1)) {
                        gX.add(tx)
                        gY.add(ty)
                    }
                }
            }
            DottedCircleTemplate(
                width = tw,
                height = th,
                topOffset = tTop,
                baselineY = baselineY,
                alpha = alpha,
                activeX = actX.copyOf(k),
                activeY = actY.copyOf(k),
                activeA = actA.copyOf(k),
                gapX = gX.toIntArray(),
                gapY = gY.toIntArray()
            )
        } else {
            null
        }

        templateCache[cacheKey] = template
        return template
    }

    private fun renderTextAlpha(
        text: String,
        w: Int,
        h: Int,
        x: Float,
        baselineY: Float,
        paint: Paint
    ): IntArray {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawText(text, x, baselineY, paint)
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        bmp.recycle()
        val alphas = IntArray(pixels.size)
        for (i in pixels.indices) {
            alphas[i] = Color.alpha(pixels[i])
        }
        return alphas
    }

    private fun findBestShift(
        refAlpha: IntArray,
        otherAlpha: IntArray,
        w: Int,
        h: Int
    ): Pair<Int, Int> {
        var minX = w
        var maxX = -1
        var minY = h
        var maxY = -1
        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                if (refAlpha[rowOff + x] > 15) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < minX || maxY < minY) return 0 to 0

        fun evalShift(dx: Int, dy: Int, step: Int): Long {
            var score = 0L
            var y = minY
            while (y <= maxY) {
                val oy = y - dy
                if (oy in 0 until h) {
                    val refRow = y * w
                    val otherRow = oy * w
                    var x = minX
                    while (x <= maxX) {
                        val ox = x - dx
                        if (ox in 0 until w) {
                            val ra = refAlpha[refRow + x]
                            val oa = otherAlpha[otherRow + ox]
                            if (ra > 15 && oa > 15) {
                                score += min(ra, oa)
                            }
                        }
                        x += step
                    }
                }
                y += step
            }
            return score
        }

        var coarseDx = 0
        var coarseDy = 0
        var coarseScore = Long.MIN_VALUE
        for (dy in -6..6 step 2) {
            for (dx in -18..18 step 2) {
                val s = evalShift(dx, dy, 2)
                if (s > coarseScore) {
                    coarseScore = s
                    coarseDx = dx
                    coarseDy = dy
                }
            }
        }

        var bestDx = coarseDx
        var bestDy = coarseDy
        var bestScore = Long.MIN_VALUE
        for (dy in max(-6, coarseDy - 2)..min(6, coarseDy + 2)) {
            for (dx in max(-18, coarseDx - 2)..min(18, coarseDx + 2)) {
                val s = evalShift(dx, dy, 1)
                if (s > bestScore) {
                    bestScore = s
                    bestDx = dx
                    bestDy = dy
                }
            }
        }
        return bestDx to bestDy
    }

    private fun renderGlyphWithoutDottedCircle(sign: String, textSizePx: Float): Bitmap? {
        if (textSizePx <= 0f) return null

        val oversample = 2f
        val renderPx = textSizePx * oversample
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = renderPx
            typeface = Typeface.DEFAULT
        }

        val template = getOrBuildTemplate(renderPx, paint) ?: return null

        val compW = (renderPx * 3.1f).toInt().coerceAtLeast(template.width + 24)
        val compH = (renderPx * 2.4f).toInt().coerceAtLeast(template.height + 24)
        val compBaseline = compH * 0.58f

        val compAlphas = renderTextAlpha(
            text = "$DOTTED_CIRCLE$sign",
            w = compW,
            h = compH,
            x = renderPx * 0.55f,
            baselineY = compBaseline,
            paint = paint
        )

        val expectedDy = (template.topOffset + (compBaseline - template.baselineY))
            .toInt()
            .coerceIn(0, compH - template.height)
        val minDy = max(0, expectedDy - 6)
        val maxDy = min(compH - template.height, expectedDy + 6)
        val maxDx = compW - template.width

        val actX = template.activeX
        val actY = template.activeY
        val actA = template.activeA
        val gapX = template.gapX
        val gapY = template.gapY

        fun scoreAt(dx: Int, dy: Int): Long {
            var score = 0L
            for (i in actX.indices) {
                val ca = compAlphas[(dy + actY[i]) * compW + dx + actX[i]]
                val ta = actA[i]
                score += min(ca, ta)
                if (ta > ca) {
                    score -= 3L * (ta - ca)
                }
            }
            for (i in gapX.indices) {
                val ca = compAlphas[(dy + gapY[i]) * compW + dx + gapX[i]]
                if (ca > 40) {
                    score -= ca.toLong()
                }
            }
            return score
        }

        var coarseDx = 0
        var coarseDy = expectedDy
        var coarseScore = Long.MIN_VALUE
        var dy = minDy
        while (dy <= maxDy) {
            var dx = 0
            while (dx <= maxDx) {
                val s = scoreAt(dx, dy)
                if (s > coarseScore) {
                    coarseScore = s
                    coarseDx = dx
                    coarseDy = dy
                }
                dx += 2
            }
            dy += 2
        }

        var bestDx = coarseDx
        var bestDy = coarseDy
        var bestScore = Long.MIN_VALUE
        for (ry in max(minDy, coarseDy - 2)..min(maxDy, coarseDy + 2)) {
            for (rx in max(0, coarseDx - 2)..min(maxDx, coarseDx + 2)) {
                val s = scoreAt(rx, ry)
                if (s > bestScore) {
                    bestScore = s
                    bestDx = rx
                    bestDy = ry
                }
            }
        }

        val tw = template.width
        val th = template.height
        val tmplAlpha = template.alpha
        val outAlphas = compAlphas.copyOf()

        if (bestScore > 0L) {
            for (ty in 0 until th) {
                val compRow = (bestDy + ty) * compW + bestDx
                val tmplRow = ty * tw
                for (tx in 0 until tw) {
                    val ta = tmplAlpha[tmplRow + tx]
                    val neighborMax = max4NeighborAlpha(tmplAlpha, tw, th, tx, ty)
                    val eraseMask = max(ta, (neighborMax * 0.9f).toInt())
                    if (eraseMask > 10) {
                        val idx = compRow + tx
                        val ca = outAlphas[idx]
                        val sub = (eraseMask * 1.25f).toInt()
                        val remaining = (ca - sub).coerceAtLeast(0)
                        outAlphas[idx] = if (remaining < 28) 0 else remaining
                    }
                }
            }
        }

        var rLeft = compW
        var rTop = compH
        var rRight = -1
        var rBottom = -1
        for (y in 0 until compH) {
            val rowOff = y * compW
            for (x in 0 until compW) {
                if (outAlphas[rowOff + x] >= 28) {
                    if (x < rLeft) rLeft = x
                    if (x > rRight) rRight = x
                    if (y < rTop) rTop = y
                    if (y > rBottom) rBottom = y
                }
            }
        }
        if (rRight < rLeft || rBottom < rTop) {
            return null
        }

        val pad = 2
        val cLeft = (rLeft - pad).coerceAtLeast(0)
        val cTop = (rTop - pad).coerceAtLeast(0)
        val cRight = (rRight + pad).coerceAtMost(compW - 1)
        val cBottom = (rBottom + pad).coerceAtMost(compH - 1)
        val outW = cRight - cLeft + 1
        val outH = cBottom - cTop + 1

        val outPixels = IntArray(outW * outH)
        for (y in 0 until outH) {
            val srcRow = (cTop + y) * compW + cLeft
            val dstRow = y * outW
            for (x in 0 until outW) {
                val a = outAlphas[srcRow + x]
                outPixels[dstRow + x] = if (a < 28) 0 else Color.argb(a, 255, 255, 255)
            }
        }
        return Bitmap.createBitmap(outPixels, outW, outH, Bitmap.Config.ARGB_8888)
    }

    private fun max4NeighborAlpha(alpha: IntArray, w: Int, h: Int, x: Int, y: Int): Int {
        var m = alpha[y * w + x]
        if (x > 0) m = max(m, alpha[y * w + (x - 1)])
        if (x + 1 < w) m = max(m, alpha[y * w + (x + 1)])
        if (y > 0) m = max(m, alpha[(y - 1) * w + x])
        if (y + 1 < h) m = max(m, alpha[(y + 1) * w + x])
        return m
    }
}
