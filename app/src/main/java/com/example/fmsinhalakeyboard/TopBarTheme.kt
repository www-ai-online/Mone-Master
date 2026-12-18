package com.example.fmsinhalakeyboard

import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable

data class TopBarTheme(
    val id: String,
    val name: String,
    val startColor: Int,
    val endColor: Int,
    val iconTint: Int,
    val isGradient: Boolean = false
) {
    fun toBackgroundDrawable(): Drawable {
        return if (isGradient) {
            GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(startColor, endColor)
            )
        } else {
            GradientDrawable().apply {
                setColor(startColor)
            }
        }
    }
}

object TopBarThemeManager {

    const val PREFS_NAME = "lanka_type_top_bar_prefs"
    const val KEY_TOP_BAR_THEME = "top_bar_theme_id"

    val themes: List<TopBarTheme> = listOf(
        TopBarTheme("tb_dark", "Midnight Dark", 0xFF12151C.toInt(), 0xFF12151C.toInt(), 0xFFFFFFFF.toInt(), false),
        TopBarTheme("tb_slate", "Slate Steel", 0xFF1E293B.toInt(), 0xFF334155.toInt(), 0xFFFFFFFF.toInt(), true),
        TopBarTheme("tb_ocean", "Ocean Blue", 0xFF0F4C81.toInt(), 0xFF0284C7.toInt(), 0xFFFFFFFF.toInt(), true),
        TopBarTheme("tb_emerald", "Emerald Mint", 0xFF065F46.toInt(), 0xFF10B981.toInt(), 0xFFFFFFFF.toInt(), true),
        TopBarTheme("tb_crimson", "Crimson Dusk", 0xFF7F1D1D.toInt(), 0xFFDC2626.toInt(), 0xFFFFFFFF.toInt(), true),
        TopBarTheme("tb_royal", "Royal Purple", 0xFF4C1D95.toInt(), 0xFF7C3AED.toInt(), 0xFFFFFFFF.toInt(), true),
        TopBarTheme("tb_amber", "Sunset Amber", 0xFFB45309.toInt(), 0xFFF59E0B.toInt(), 0xFF000000.toInt(), true),
        TopBarTheme("tb_light", "Clean Light", 0xFFF8FAFC.toInt(), 0xFFF8FAFC.toInt(), 0xFF0F172A.toInt(), false),
        TopBarTheme("tb_amoled", "AMOLED Black", 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFFE2E8F0.toInt(), false),
        TopBarTheme("tb_rose", "Rose Gold", 0xFF881337.toInt(), 0xFFF43F5E.toInt(), 0xFFFFFFFF.toInt(), true),
        TopBarTheme("tb_teal", "Deep Teal", 0xFF134E4A.toInt(), 0xFF14B8A6.toInt(), 0xFFFFFFFF.toInt(), true),
        TopBarTheme("tb_indigo", "Indigo Glow", 0xFF312E81.toInt(), 0xFF6366F1.toInt(), 0xFFFFFFFF.toInt(), true)
    )

    fun saveSelectedTheme(context: Context, themeId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TOP_BAR_THEME, themeId)
            .apply()
    }

    fun getSelectedTheme(context: Context): TopBarTheme {
        val savedId = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TOP_BAR_THEME, themes.first().id)
        return themes.find { it.id == savedId } ?: themes.first()
    }
}
