package com.example.model

import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MerriweatherFontFamily
import com.example.ui.theme.NotoSansSinhalaFontFamily
import com.example.ui.theme.PlayfairDisplayFontFamily
import java.io.File

data class FontOption(
    val id: String,
    val displayName: String,
    val cssFamily: String,
    val docxName: String,
    val isCustomFm: Boolean = false,
    val format: String? = null,
    val sizeBytes: Long = 0L,
    val filePath: String? = null
)

object BuiltInFonts {
    const val DEFAULT_FONT_ID = "inter"

    val options: List<FontOption> = listOf(
        FontOption("inter", "Inter", "'Inter', sans-serif", "Calibri"),
        FontOption("merriweather", "Merriweather", "'Merriweather', serif", "Georgia"),
        FontOption("playfair", "Playfair Display", "'Playfair Display', serif", "Times New Roman"),
        FontOption("jetbrains", "JetBrains Mono", "'JetBrains Mono', monospace", "Consolas"),
        FontOption("sinhala_noto", "Noto Sans Sinhala", "'Noto Sans Sinhala', sans-serif", "Iskoola Pota"),
        FontOption("sans", "Sans Serif", "sans-serif", "Arial"),
        FontOption("serif", "Serif", "serif", "Times New Roman"),
        FontOption("mono", "Monospace", "monospace", "Courier New")
    )

    fun composeFamily(fontId: String): FontFamily = when (fontId) {
        "inter" -> InterFontFamily
        "merriweather" -> MerriweatherFontFamily
        "playfair" -> PlayfairDisplayFontFamily
        "jetbrains" -> JetBrainsMonoFontFamily
        "sinhala_noto" -> NotoSansSinhalaFontFamily
        "sans" -> FontFamily.SansSerif
        "serif" -> FontFamily.Serif
        "mono" -> FontFamily.Monospace
        else -> InterFontFamily
    }
}

data class FmSamplePreset(
    val title: String,
    val fmAsciiText: String,
    val description: String
)

object FmFontSamples {
    val presets = listOf(
        FmSamplePreset(
            title = "Greeting (ආයුබෝවන්)",
            fmAsciiText = "wdhqfndajkaæ",
            description = "Legacy FM key-mapped greeting"
        ),
        FmSamplePreset(
            title = "Sri Lanka (ශ්‍රී ලංකා)",
            fmAsciiText = "Y%S ,xld",
            description = "Classic FM headline sample"
        ),
        FmSamplePreset(
            title = "Sinhala Language (සිංහල භාෂාව)",
            fmAsciiText = "isxy, NdIdj iy wlaIr l,dj",
            description = "Full sentence test for ligatures & vowel signs"
        ),
        FmSamplePreset(
            title = "Document Header Sample",
            fmAsciiText = "ld¾hd,Sh ,sms Ys¾Ih - 2026",
            description = "Formal heading & numeral check"
        )
    )
}

fun loadComposeFontFamily(filePath: String): FontFamily? {
    return try {
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) return null
        val androidTypeface = Typeface.createFromFile(file) ?: return null
        FontFamily(androidx.compose.ui.text.font.Typeface(androidTypeface))
    } catch (_: Exception) {
        null
    }
}
