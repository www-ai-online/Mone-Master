package com.example.fmsinhalakeyboard

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable

data class TopBarStyle(
    val bgColor: Int = Color.parseColor("#1E1B4B"),
    val borderEnabled: Boolean = false,
    val borderColor: Int = Color.parseColor("#38BDF8"),
    val borderWidthPx: Int = 3,
    val iconTint: Int = Color.WHITE,
    val keyTextColor: Int = Color.WHITE,
    val rightDotColor: Int = Color.parseColor("#22C55E"),
    val useCustomBgColor: Boolean = false,
    val useCustomKeyTextColor: Boolean = false,
    val useCustomRightDotColor: Boolean = false
) {
    fun toTopBarDrawable(cornerRadiusPx: Float = 0f): Drawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            if (cornerRadiusPx > 0f) {
                cornerRadius = cornerRadiusPx
            }
            setColor(bgColor)
            if (borderEnabled) {
                setStroke(borderWidthPx, borderColor)
            }
        }
    }

    fun toDotDrawable(): Drawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(rightDotColor)
        }
    }

    companion object {
        fun computeContrastingIconTint(bgColor: Int): Int {
            val r = ((bgColor ushr 16) and 0xFF) / 255.0
            val g = ((bgColor ushr 8) and 0xFF) / 255.0
            val b = (bgColor and 0xFF) / 255.0
            val luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b
            return if (luminance > 0.62) 0xFF0F172A.toInt() else 0xFFFFFFFF.toInt()
        }
    }
}

object TopBarStyleManager {

    const val PREFS_NAME = "lanka_type_customization_prefs"
    const val KEY_BG_COLOR = "top_bar_bg_color"
    const val KEY_BORDER_ENABLED = "top_bar_border_enabled"
    const val KEY_BORDER_COLOR = "top_bar_border_color"
    const val KEY_BORDER_WIDTH_PX = "top_bar_border_width_px"
    const val KEY_ICON_TINT = "top_bar_icon_tint"
    const val KEY_KEY_TEXT_COLOR = "keyboard_key_text_color"
    const val KEY_RIGHT_DOT_COLOR = "right_dot_color"
    const val KEY_USE_CUSTOM_BG_COLOR = "use_custom_top_bar_bg_color"
    const val KEY_USE_CUSTOM_KEY_TEXT_COLOR = "use_custom_key_text_color"
    const val KEY_USE_CUSTOM_RIGHT_DOT_COLOR = "use_custom_right_dot_color"

    fun saveStyle(context: Context, style: TopBarStyle) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_BG_COLOR, style.bgColor)
            .putBoolean(KEY_BORDER_ENABLED, style.borderEnabled)
            .putInt(KEY_BORDER_COLOR, style.borderColor)
            .putInt(KEY_BORDER_WIDTH_PX, style.borderWidthPx)
            .putInt(KEY_ICON_TINT, style.iconTint)
            .putInt(KEY_KEY_TEXT_COLOR, style.keyTextColor)
            .putInt(KEY_RIGHT_DOT_COLOR, style.rightDotColor)
            .putBoolean(KEY_USE_CUSTOM_BG_COLOR, style.useCustomBgColor)
            .putBoolean(KEY_USE_CUSTOM_KEY_TEXT_COLOR, style.useCustomKeyTextColor)
            .putBoolean(KEY_USE_CUSTOM_RIGHT_DOT_COLOR, style.useCustomRightDotColor)
            .apply()
    }

    fun getStyle(context: Context): TopBarStyle {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return TopBarStyle(
            bgColor = prefs.getInt(KEY_BG_COLOR, Color.parseColor("#1E1B4B")),
            borderEnabled = prefs.getBoolean(KEY_BORDER_ENABLED, false),
            borderColor = prefs.getInt(KEY_BORDER_COLOR, Color.parseColor("#38BDF8")),
            borderWidthPx = prefs.getInt(KEY_BORDER_WIDTH_PX, 3),
            iconTint = prefs.getInt(KEY_ICON_TINT, Color.WHITE),
            keyTextColor = prefs.getInt(KEY_KEY_TEXT_COLOR, Color.WHITE),
            rightDotColor = prefs.getInt(KEY_RIGHT_DOT_COLOR, Color.parseColor("#22C55E")),
            useCustomBgColor = prefs.getBoolean(KEY_USE_CUSTOM_BG_COLOR, false),
            useCustomKeyTextColor = prefs.getBoolean(KEY_USE_CUSTOM_KEY_TEXT_COLOR, false),
            useCustomRightDotColor = prefs.getBoolean(KEY_USE_CUSTOM_RIGHT_DOT_COLOR, false)
        )
    }
}
