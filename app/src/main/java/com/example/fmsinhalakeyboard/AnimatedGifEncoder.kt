package com.example.fmsinhalakeyboard

import java.io.ByteArrayOutputStream
import java.io.OutputStream

/**
 * Pure-Kotlin standards-compliant GIF89a animated encoder with LZW compression
 * and NETSCAPE2.0 infinite looping.
 */
class AnimatedGifEncoder(
    private val width: Int,
    private val height: Int,
    private val loopCount: Int = 0
) {
    private val frames = mutableListOf<Pair<IntArray, Int>>() // pixels (ARGB), delayMs

    // 256-entry fixed global palette: 6x6x6 color cube (0..215) + 40 grayscale shades (216..255)
    private val paletteR = IntArray(256)
    private val paletteG = IntArray(256)
    private val paletteB = IntArray(256)

    init {
        var idx = 0
        for (r in 0..5) {
            for (g in 0..5) {
                for (b in 0..5) {
                    paletteR[idx] = r * 51
                    paletteG[idx] = g * 51
                    paletteB[idx] = b * 51
                    idx++
                }
            }
        }
        for (i in 0 until 40) {
            val v = (i * 255) / 39
            paletteR[idx] = v
            paletteG[idx] = v
            paletteB[idx] = v
            idx++
        }
    }

    fun addFrame(argbPixels: IntArray, delayMs: Int) {
        require(argbPixels.size == width * height) {
            "Expected ${width * height} pixels, got ${argbPixels.size}"
        }
        frames.add(argbPixels to delayMs.coerceAtLeast(20))
    }

    fun encodeTo(out: OutputStream) {
        require(frames.isNotEmpty()) { "At least one frame is required to encode a GIF" }

        // GIF89a Header
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))

        // Logical Screen Descriptor
        writeShortLE(out, width)
        writeShortLE(out, height)
        out.write(0xF7) // Global Color Table Flag=1, Color Res=7 (8-bit), Sort=0, Size=7 (256 colors)
        out.write(0x00) // Background Color Index
        out.write(0x00) // Pixel Aspect Ratio

        // Global Color Table (256 * 3 bytes)
        for (i in 0 until 256) {
            out.write(paletteR[i])
            out.write(paletteG[i])
            out.write(paletteB[i])
        }

        // NETSCAPE2.0 Application Extension for looping
        out.write(0x21)
        out.write(0xFF)
        out.write(11)
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(3)
        out.write(1)
        writeShortLE(out, loopCount)
        out.write(0)

        val indexed = ByteArray(width * height)
        for ((pixels, delayMs) in frames) {
            // Graphic Control Extension
            out.write(0x21)
            out.write(0xF9)
            out.write(4)
            out.write(0x04) // disposal = do not dispose, no transparency
            writeShortLE(out, (delayMs / 10).coerceAtLeast(2)) // centiseconds
            out.write(0) // transparent color index
            out.write(0) // block terminator

            // Image Descriptor
            out.write(0x2C)
            writeShortLE(out, 0)
            writeShortLE(out, 0)
            writeShortLE(out, width)
            writeShortLE(out, height)
            out.write(0x00) // no local color table

            // Quantize ARGB -> palette index
            for (i in pixels.indices) {
                val c = pixels[i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                indexed[i] = quantizeColor(r, g, b).toByte()
            }

            // LZW Image Data
            writeLzwData(out, indexed, minCodeSize = 8)
        }

        // GIF Trailer
        out.write(0x3B)
        out.flush()
    }

    fun encodeToByteArray(): ByteArray {
        val baos = ByteArrayOutputStream(32 * 1024)
        encodeTo(baos)
        return baos.toByteArray()
    }

    private fun quantizeColor(r: Int, g: Int, b: Int): Int {
        val qr = (r + 25) / 51
        val qg = (g + 25) / 51
        val qb = (b + 25) / 51
        val cubeIdx = (qr.coerceIn(0, 5) * 36) + (qg.coerceIn(0, 5) * 6) + qb.coerceIn(0, 5)

        // If near-grayscale, check whether the 40-shade ramp is closer
        val maxDiff = maxOf(kotlin.math.abs(r - g), kotlin.math.abs(g - b), kotlin.math.abs(r - b))
        if (maxDiff <= 14) {
            val luma = (r * 30 + g * 59 + b * 11) / 100
            val graySlot = ((luma * 39 + 127) / 255).coerceIn(0, 39)
            val grayIdx = 216 + graySlot
            val cubeErr = colorDistSq(r, g, b, paletteR[cubeIdx], paletteG[cubeIdx], paletteB[cubeIdx])
            val grayErr = colorDistSq(r, g, b, paletteR[grayIdx], paletteG[grayIdx], paletteB[grayIdx])
            if (grayErr < cubeErr) return grayIdx
        }
        return cubeIdx
    }

    private fun colorDistSq(r1: Int, g1: Int, b1: Int, r2: Int, g2: Int, b2: Int): Int {
        val dr = r1 - r2
        val dg = g1 - g2
        val db = b1 - b2
        return dr * dr + dg * dg + db * db
    }

    private fun writeShortLE(out: OutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value shr 8) and 0xFF)
    }

    private fun writeLzwData(out: OutputStream, pixels: ByteArray, minCodeSize: Int) {
        val clearCode = 1 shl minCodeSize
        val eofCode = clearCode + 1
        var codeSize = minCodeSize + 1
        var nextCode = eofCode + 1

        out.write(minCodeSize)

        val bitWriter = GifBitWriter(out)
        val table = HashMap<Int, Int>(4096)

        bitWriter.writeBits(clearCode, codeSize)

        var prefix = pixels[0].toInt() and 0xFF
        for (i in 1 until pixels.size) {
            val k = pixels[i].toInt() and 0xFF
            val key = (prefix shl 8) or k
            val found = table[key]
            if (found != null) {
                prefix = found
            } else {
                bitWriter.writeBits(prefix, codeSize)
                if (nextCode < 4096) {
                    if (nextCode >= (1 shl codeSize) && codeSize < 12) {
                        codeSize++
                    }
                    table[key] = nextCode
                    nextCode++
                } else {
                    bitWriter.writeBits(clearCode, codeSize)
                    table.clear()
                    codeSize = minCodeSize + 1
                    nextCode = eofCode + 1
                }
                prefix = k
            }
        }

        bitWriter.writeBits(prefix, codeSize)
        bitWriter.writeBits(eofCode, codeSize)
        bitWriter.finish()
        out.write(0) // Block terminator
    }

    private class GifBitWriter(private val out: OutputStream) {
        private val block = ByteArray(255)
        private var blockLen = 0
        private var curAccum = 0
        private var curBits = 0

        fun writeBits(code: Int, bits: Int) {
            curAccum = curAccum or (code shl curBits)
            curBits += bits
            while (curBits >= 8) {
                emitByte(curAccum and 0xFF)
                curAccum = curAccum ushr 8
                curBits -= 8
            }
        }

        private fun emitByte(b: Int) {
            block[blockLen++] = b.toByte()
            if (blockLen == 255) {
                flushBlock()
            }
        }

        private fun flushBlock() {
            if (blockLen > 0) {
                out.write(blockLen)
                out.write(block, 0, blockLen)
                blockLen = 0
            }
        }

        fun finish() {
            if (curBits > 0) {
                emitByte(curAccum and 0xFF)
                curAccum = 0
                curBits = 0
            }
            flushBlock()
        }
    }

    companion object {
        fun isValidGifHeader(bytes: ByteArray): Boolean {
            if (bytes.size < 6) return false
            val header = String(bytes, 0, 6, Charsets.US_ASCII)
            return header == "GIF89a" || header == "GIF87a"
        }
    }
}
