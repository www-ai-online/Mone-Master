package com.example.fmsinhalakeyboard

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import kotlin.math.max

enum class ThemeCategory {
    COLOR,
    GRADIENT,
    RADIAL,
    BORDER
}

enum class KeyBorderShape(
    val id: String,
    val label: String,
    val topStartDp: Float,
    val topEndDp: Float,
    val bottomEndDp: Float,
    val bottomStartDp: Float,
    val isOutlineEmphasis: Boolean = false
) {
    ROUNDED("rounded", "Rounded", 7f, 7f, 7f, 7f),
    SQUIRCLE("squircle", "Squircle", 12f, 12f, 12f, 12f),
    PILL("pill", "Pill", 24f, 24f, 24f, 24f),
    SHARP("sharp", "Sharp", 2f, 2f, 2f, 2f),
    LEAF("leaf", "Leaf", 14f, 3f, 14f, 3f),
    ARCH("arch", "Arch", 16f, 16f, 4f, 4f),
    OUTLINE("outline", "Neon Glow", 10f, 10f, 10f, 10f, isOutlineEmphasis = true);

    companion object {
        fun fromId(id: String?): KeyBorderShape =
            entries.firstOrNull { it.id == id } ?: ROUNDED
    }
}

data class KeyboardThemeSpec(
    val id: String,
    val name: String,
    val category: ThemeCategory,
    val backgroundColors: IntArray,
    val keyColor: Int,
    val specialKeyColor: Int,
    val accentColor: Int,
    val textColor: Int,
    val secondaryTextColor: Int,
    val defaultBorderColor: Int,
    val isDarkText: Boolean = false
)

data class AppliedKeyboardTheme(
    val themeId: String = DEFAULT_THEME_ID,
    val borderEnabled: Boolean = true,
    val borderShape: KeyBorderShape = KeyBorderShape.ROUNDED,
    val keySizeScale: Float = DEFAULT_KEY_SIZE_SCALE,
    val keySpacingDp: Float = DEFAULT_KEY_SPACING_DP,
    val keyTextSizeScale: Float = DEFAULT_KEY_TEXT_SIZE_SCALE
) {
    val isDefaultLayout: Boolean
        get() = kotlin.math.abs(keySizeScale - DEFAULT_KEY_SIZE_SCALE) < 0.005f &&
            kotlin.math.abs(keySpacingDp - DEFAULT_KEY_SPACING_DP) < 0.05f &&
            kotlin.math.abs(keyTextSizeScale - DEFAULT_KEY_TEXT_SIZE_SCALE) < 0.005f

    companion object {
        const val DEFAULT_THEME_ID = "color_02"
        const val DEFAULT_KEY_SIZE_SCALE = 1.0f
        const val DEFAULT_KEY_SPACING_DP = 2.0f
        const val DEFAULT_KEY_TEXT_SIZE_SCALE = 1.0f
        const val MIN_KEY_SIZE_SCALE = 0.85f
        const val MAX_KEY_SIZE_SCALE = 1.25f
        const val MIN_KEY_SPACING_DP = 1.0f
        const val MAX_KEY_SPACING_DP = 6.0f
        const val MIN_KEY_TEXT_SIZE_SCALE = 0.75f
        const val MAX_KEY_TEXT_SIZE_SCALE = 1.40f
    }
}

object KeyboardThemeRepository {

    const val PREFS_NAME = "fm_sinhala_ime_prefs"
    const val KEY_THEME_ID = "keyboard_theme_id"
    const val KEY_BORDER_ENABLED = "keyboard_border_enabled"
    const val KEY_BORDER_SHAPE = "keyboard_border_shape"
    const val KEY_SIZE_SCALE = "keyboard_key_size_scale"
    const val KEY_SPACING_DP = "keyboard_key_spacing_dp"
    const val KEY_TEXT_SIZE_SCALE = "keyboard_key_text_size_scale"

    val colorThemes: List<KeyboardThemeSpec> by lazy { buildColorThemes() }
    val gradientThemes: List<KeyboardThemeSpec> by lazy { buildGradientThemes() }
    val radialThemes: List<KeyboardThemeSpec> by lazy { buildRadialThemes() }
    val borderThemes: List<KeyboardThemeSpec> by lazy { buildBorderThemes() }

    val allThemes: List<KeyboardThemeSpec> by lazy {
        colorThemes + gradientThemes + radialThemes + borderThemes
    }

    private val themeById: Map<String, KeyboardThemeSpec> by lazy {
        allThemes.associateBy { it.id }
    }

    fun getThemeById(id: String?): KeyboardThemeSpec =
        themeById[id] ?: colorThemes[1] // කළුවර dark default

    fun loadApplied(context: Context): AppliedKeyboardTheme {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val id = prefs.getString(KEY_THEME_ID, AppliedKeyboardTheme.DEFAULT_THEME_ID)
            ?: AppliedKeyboardTheme.DEFAULT_THEME_ID
        val borderEnabled = prefs.getBoolean(KEY_BORDER_ENABLED, true)
        val shape = KeyBorderShape.fromId(prefs.getString(KEY_BORDER_SHAPE, KeyBorderShape.ROUNDED.id))
        val sizeScale = prefs.getFloat(KEY_SIZE_SCALE, AppliedKeyboardTheme.DEFAULT_KEY_SIZE_SCALE)
            .coerceIn(AppliedKeyboardTheme.MIN_KEY_SIZE_SCALE, AppliedKeyboardTheme.MAX_KEY_SIZE_SCALE)
        val spacingDp = prefs.getFloat(KEY_SPACING_DP, AppliedKeyboardTheme.DEFAULT_KEY_SPACING_DP)
            .coerceIn(AppliedKeyboardTheme.MIN_KEY_SPACING_DP, AppliedKeyboardTheme.MAX_KEY_SPACING_DP)
        val textSizeScale = prefs.getFloat(KEY_TEXT_SIZE_SCALE, AppliedKeyboardTheme.DEFAULT_KEY_TEXT_SIZE_SCALE)
            .coerceIn(AppliedKeyboardTheme.MIN_KEY_TEXT_SIZE_SCALE, AppliedKeyboardTheme.MAX_KEY_TEXT_SIZE_SCALE)
        return AppliedKeyboardTheme(
            themeId = if (themeById.containsKey(id)) id else AppliedKeyboardTheme.DEFAULT_THEME_ID,
            borderEnabled = borderEnabled,
            borderShape = shape,
            keySizeScale = sizeScale,
            keySpacingDp = spacingDp,
            keyTextSizeScale = textSizeScale
        )
    }

    fun saveApplied(context: Context, applied: AppliedKeyboardTheme) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_ID, applied.themeId)
            .putBoolean(KEY_BORDER_ENABLED, applied.borderEnabled)
            .putString(KEY_BORDER_SHAPE, applied.borderShape.id)
            .putFloat(
                KEY_SIZE_SCALE,
                applied.keySizeScale.coerceIn(
                    AppliedKeyboardTheme.MIN_KEY_SIZE_SCALE,
                    AppliedKeyboardTheme.MAX_KEY_SIZE_SCALE
                )
            )
            .putFloat(
                KEY_SPACING_DP,
                applied.keySpacingDp.coerceIn(
                    AppliedKeyboardTheme.MIN_KEY_SPACING_DP,
                    AppliedKeyboardTheme.MAX_KEY_SPACING_DP
                )
            )
            .putFloat(
                KEY_TEXT_SIZE_SCALE,
                applied.keyTextSizeScale.coerceIn(
                    AppliedKeyboardTheme.MIN_KEY_TEXT_SIZE_SCALE,
                    AppliedKeyboardTheme.MAX_KEY_TEXT_SIZE_SCALE
                )
            )
            .apply()
    }

    fun buildRootBackgroundDrawable(
        spec: KeyboardThemeSpec,
        widthPx: Int = 1080,
        heightPx: Int = 820
    ): Drawable {
        return when (spec.category) {
            ThemeCategory.COLOR, ThemeCategory.BORDER -> {
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setColor(spec.backgroundColors[0])
                }
            }
            ThemeCategory.GRADIENT -> {
                GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    spec.backgroundColors
                ).apply {
                    shape = GradientDrawable.RECTANGLE
                    gradientType = GradientDrawable.LINEAR_GRADIENT
                }
            }
            ThemeCategory.RADIAL -> {
                val radius = max(widthPx, heightPx) * 0.65f
                GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    spec.backgroundColors
                ).apply {
                    shape = GradientDrawable.RECTANGLE
                    gradientType = GradientDrawable.RADIAL_GRADIENT
                    gradientRadius = radius
                    setGradientCenter(0.5f, 0.45f)
                }
            }
        }
    }

    fun buildKeyBackground(
        spec: KeyboardThemeSpec,
        applied: AppliedKeyboardTheme,
        isSpecial: Boolean,
        isEnter: Boolean,
        shiftState: Int, // 0 = normal, 1 = shift, 2 = caps
        dpScale: Float,
        isBorderlessAction: Boolean = false
    ): Drawable {
        val radii = floatArrayOf(
            applied.borderShape.topStartDp * dpScale,
            applied.borderShape.topStartDp * dpScale,
            applied.borderShape.topEndDp * dpScale,
            applied.borderShape.topEndDp * dpScale,
            applied.borderShape.bottomEndDp * dpScale,
            applied.borderShape.bottomEndDp * dpScale,
            applied.borderShape.bottomStartDp * dpScale,
            applied.borderShape.bottomStartDp * dpScale
        )

        val transparentAction = isBorderlessAction && shiftState == 0

        val fillColor = when {
            shiftState == 2 -> parseHexColor("#16A34A")
            shiftState == 1 -> spec.accentColor
            transparentAction -> 0x00000000
            !applied.borderEnabled -> 0x00000000
            applied.borderShape.isOutlineEmphasis -> {
                if (spec.isDarkText) argbInt(40, 255, 255, 255) else argbInt(120, 12, 16, 24)
            }
            isSpecial || isEnter -> spec.specialKeyColor
            else -> spec.keyColor
        }

        val strokeWidthPx = when {
            transparentAction -> 0
            !applied.borderEnabled -> 0
            spec.category == ThemeCategory.BORDER -> max(2, (1.5f * dpScale).toInt())
            applied.borderShape.isOutlineEmphasis -> max(2, (1.6f * dpScale).toInt())
            else -> max(1, (1.0f * dpScale).toInt())
        }

        val strokeColor = when {
            transparentAction -> 0x00000000
            !applied.borderEnabled -> 0x00000000
            spec.category == ThemeCategory.BORDER -> spec.defaultBorderColor
            applied.borderShape.isOutlineEmphasis -> spec.defaultBorderColor
            else -> argbInt(55, redCh(spec.defaultBorderColor), greenCh(spec.defaultBorderColor), blueCh(spec.defaultBorderColor))
        }

        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = radii
            setColor(fillColor)
            if (strokeWidthPx > 0) {
                setStroke(strokeWidthPx, strokeColor)
            }
        }
    }

    private fun parseHexColor(hex: String): Int {
        val clean = hex.removePrefix("#")
        val value = clean.toLong(16)
        return when (clean.length) {
            6 -> (0xFF000000L or value).toInt()
            8 -> value.toInt()
            else -> Color.BLACK
        }
    }

    private fun argbInt(a: Int, r: Int, g: Int, b: Int): Int =
        ((a and 0xFF) shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    private fun rgbInt(r: Int, g: Int, b: Int): Int = argbInt(255, r, g, b)

    private fun redCh(argb: Int): Int = (argb ushr 16) and 0xFF
    private fun greenCh(argb: Int): Int = (argb ushr 8) and 0xFF
    private fun blueCh(argb: Int): Int = argb and 0xFF

    private fun isLightColor(argb: Int): Boolean {
        val r = redCh(argb) / 255.0
        val g = greenCh(argb) / 255.0
        val b = blueCh(argb) / 255.0
        val luminance = 0.299 * r + 0.587 * g + 0.114 * b
        return luminance > 0.58
    }

    private fun solidSpec(
        index: Int,
        name: String,
        bgHex: String,
        accentHex: String? = null
    ): KeyboardThemeSpec {
        val bg = parseHexColor(bgHex)
        val light = isLightColor(bg)
        val accent = if (accentHex != null) parseHexColor(accentHex) else if (light) parseHexColor("#2563EB") else parseHexColor("#3B82F6")
        val keyBg = if (light) blendOverWhite(bg, 0.72f) else lighten(bg, 0.14f)
        val specialBg = if (light) darken(bg, 0.10f) else lighten(bg, 0.06f)
        val text = if (light) parseHexColor("#111827") else 0xFFFFFFFF.toInt()
        val sec = if (light) parseHexColor("#475569") else parseHexColor("#CBD5E1")
        val border = if (light) parseHexColor("#94A3B8") else lighten(bg, 0.35f)
        return KeyboardThemeSpec(
            id = "color_${index.toString().padStart(2, '0')}",
            name = name,
            category = ThemeCategory.COLOR,
            backgroundColors = intArrayOf(bg),
            keyColor = keyBg,
            specialKeyColor = specialBg,
            accentColor = accent,
            textColor = text,
            secondaryTextColor = sec,
            defaultBorderColor = border,
            isDarkText = light
        )
    }

    private fun gradientSpec(
        index: Int,
        name: String,
        c1Hex: String,
        c2Hex: String
    ): KeyboardThemeSpec {
        val c1 = parseHexColor(c1Hex)
        val c2 = parseHexColor(c2Hex)
        val light = isLightColor(c1) && isLightColor(c2)
        val keyBg = if (light) argbInt(175, 255, 255, 255) else argbInt(115, 16, 22, 34)
        val specialBg = if (light) argbInt(135, 226, 232, 240) else argbInt(150, 12, 16, 26)
        val text = if (light) parseHexColor("#0F172A") else 0xFFFFFFFF.toInt()
        val sec = if (light) parseHexColor("#334155") else parseHexColor("#E2E8F0")
        val border = if (light) argbInt(180, 100, 116, 139) else argbInt(160, 255, 255, 255)
        return KeyboardThemeSpec(
            id = "grad_${index.toString().padStart(2, '0')}",
            name = name,
            category = ThemeCategory.GRADIENT,
            backgroundColors = intArrayOf(c1, c2),
            keyColor = keyBg,
            specialKeyColor = specialBg,
            accentColor = if (light) darken(c1, 0.28f) else lighten(c1, 0.12f),
            textColor = text,
            secondaryTextColor = sec,
            defaultBorderColor = border,
            isDarkText = light
        )
    }

    private fun radialSpec(
        index: Int,
        name: String,
        centerHex: String,
        edgeHex: String
    ): KeyboardThemeSpec {
        val c1 = parseHexColor(centerHex)
        val c2 = parseHexColor(edgeHex)
        val light = isLightColor(c1) && isLightColor(c2)
        val keyBg = if (light) argbInt(165, 255, 255, 255) else argbInt(125, 14, 20, 32)
        val specialBg = if (light) argbInt(130, 226, 232, 240) else argbInt(165, 10, 15, 24)
        val text = if (light) parseHexColor("#0F172A") else 0xFFFFFFFF.toInt()
        val sec = if (light) parseHexColor("#334155") else parseHexColor("#E2E8F0")
        val border = if (light) argbInt(170, 100, 116, 139) else argbInt(175, 255, 255, 255)
        return KeyboardThemeSpec(
            id = "radial_${index.toString().padStart(2, '0')}",
            name = name,
            category = ThemeCategory.RADIAL,
            backgroundColors = intArrayOf(c1, c2),
            keyColor = keyBg,
            specialKeyColor = specialBg,
            accentColor = if (light) darken(c2, 0.28f) else c1,
            textColor = text,
            secondaryTextColor = sec,
            defaultBorderColor = border,
            isDarkText = light
        )
    }

    private fun borderSpec(
        index: Int,
        name: String,
        borderHex: String,
        bgHex: String = "#0B0F17"
    ): KeyboardThemeSpec {
        val bg = parseHexColor(bgHex)
        val border = parseHexColor(borderHex)
        return KeyboardThemeSpec(
            id = "border_${index.toString().padStart(2, '0')}",
            name = name,
            category = ThemeCategory.BORDER,
            backgroundColors = intArrayOf(bg),
            keyColor = parseHexColor("#111722"),
            specialKeyColor = parseHexColor("#182030"),
            accentColor = border,
            textColor = 0xFFFFFFFF.toInt(),
            secondaryTextColor = parseHexColor("#CBD5E1"),
            defaultBorderColor = border,
            isDarkText = false
        )
    }

    private fun blendOverWhite(color: Int, factor: Float): Int {
        val r = (redCh(color) + (255 - redCh(color)) * factor).toInt().coerceIn(0, 255)
        val g = (greenCh(color) + (255 - greenCh(color)) * factor).toInt().coerceIn(0, 255)
        val b = (blueCh(color) + (255 - blueCh(color)) * factor).toInt().coerceIn(0, 255)
        return rgbInt(r, g, b)
    }

    private fun lighten(color: Int, factor: Float): Int {
        val r = (redCh(color) + (255 - redCh(color)) * factor).toInt().coerceIn(0, 255)
        val g = (greenCh(color) + (255 - greenCh(color)) * factor).toInt().coerceIn(0, 255)
        val b = (blueCh(color) + (255 - blueCh(color)) * factor).toInt().coerceIn(0, 255)
        return rgbInt(r, g, b)
    }

    private fun darken(color: Int, factor: Float): Int {
        val r = (redCh(color) * (1f - factor)).toInt().coerceIn(0, 255)
        val g = (greenCh(color) * (1f - factor)).toInt().coerceIn(0, 255)
        val b = (blueCh(color) * (1f - factor)).toInt().coerceIn(0, 255)
        return rgbInt(r, g, b)
    }

    private fun buildColorThemes(): List<KeyboardThemeSpec> = listOf(
        solidSpec(1, "එළිය", "#E5E7EB", "#2563EB"),
        solidSpec(2, "කළුවර", "#131820", "#1D4ED8"),
        solidSpec(3, "Lover", "#DC2626", "#991B1B"),
        solidSpec(4, "Nature", "#4D6B53", "#15803D"),
        solidSpec(5, "SL", "#1E3A8A", "#D97706"),
        solidSpec(6, "Pure White", "#F8FAFC", "#0284C7"),
        solidSpec(7, "Obsidian", "#090D16", "#6366F1"),
        solidSpec(8, "Sky Mist", "#DBEAFE", "#1D4ED8"),
        solidSpec(9, "Crimson Dark", "#450A0A", "#EF4444"),
        solidSpec(10, "Forest", "#14532D", "#22C55E"),
        solidSpec(11, "Royal Navy", "#172554", "#38BDF8"),
        solidSpec(12, "Soft Cream", "#FEF3C7", "#B45309"),
        solidSpec(13, "Deep Plum", "#3B0764", "#A855F7"),
        solidSpec(14, "Mint Breeze", "#D1FAE5", "#059669"),
        solidSpec(15, "Charcoal", "#27272A", "#F97316"),
        solidSpec(16, "Ocean Teal", "#134E4A", "#14B8A6"),
        solidSpec(17, "Blush Rose", "#FFE4E6", "#E11D48"),
        solidSpec(18, "Amber Gold", "#78350F", "#F59E0B"),
        solidSpec(19, "Indigo", "#312E81", "#818CF8"),
        solidSpec(20, "Lavender", "#EDE9FE", "#7C3AED"),
        solidSpec(21, "Cobalt", "#1E40AF", "#60A5FA"),
        solidSpec(22, "Espresso", "#291D18", "#D97706"),
        solidSpec(23, "Sage", "#D9F99D", "#4D7C0F"),
        solidSpec(24, "Wine Red", "#6B0F1A", "#F43F5E"),
        solidSpec(25, "Slate", "#334155", "#38BDF8"),
        solidSpec(26, "Coral", "#9A3412", "#FB923C"),
        solidSpec(27, "Ice Blue", "#E0F2FE", "#0369A1"),
        solidSpec(28, "Magenta", "#701A75", "#E879F9"),
        solidSpec(29, "Olive", "#3F4E26", "#84CC16"),
        solidSpec(30, "Ash Grey", "#52525B", "#A1A1AA"),
        solidSpec(31, "Cyan Dark", "#164E63", "#22D3EE"),
        solidSpec(32, "Peach", "#FFEDD5", "#EA580C"),
        solidSpec(33, "Midnight", "#0F172A", "#2563EB"),
        solidSpec(34, "Burgundy", "#4C0519", "#FB7185"),
        solidSpec(35, "Jade", "#065F46", "#34D399"),
        solidSpec(36, "Lemon", "#FEF9C3", "#CA8A04"),
        solidSpec(37, "Steel", "#1E293B", "#0EA5E9"),
        solidSpec(38, "Orchid", "#581C87", "#C084FC"),
        solidSpec(39, "Sand", "#F5F0E6", "#92400E"),
        solidSpec(40, "Emerald", "#064E3B", "#10B981"),
        solidSpec(41, "Maroon", "#7F1D1D", "#F87171"),
        solidSpec(42, "Periwinkle", "#E0E7FF", "#4F46E5"),
        solidSpec(43, "Chocolate", "#3E2723", "#FF8A65"),
        solidSpec(44, "Turquoise", "#0E7490", "#67E8F9"),
        solidSpec(45, "Pink Pearl", "#FCE7F3", "#DB2777"),
        solidSpec(46, "Carbon", "#18181B", "#22C55E"),
        solidSpec(47, "Copper", "#7C2D12", "#FDBA74"),
        solidSpec(48, "Pistachio", "#ECFCCB", "#65A30D"),
        solidSpec(49, "Sapphire", "#0C4A6E", "#38BDF8"),
        solidSpec(50, "Deep Ink", "#0B1120", "#60A5FA")
    )

    private fun buildGradientThemes(): List<KeyboardThemeSpec> {
        val pairs = listOf(
            Triple("ජම්බු", "#B83280", "#1D4E68"),
            Triple("දම්පාට හැන්දෑව", "#A3E635", "#22D3EE"),
            Triple("Army", "#EF4444", "#581C87"),
            Triple("Superman", "#1D4ED8", "#B91C1C"),
            Triple("Ceylon Tea", "#064E3B", "#84CC16"),
            Triple("Sunset", "#F97316", "#BE185D"),
            Triple("Aurora", "#0EA5E9", "#10B981"),
            Triple("Cosmic", "#312E81", "#9333EA"),
            Triple("Neon Dusk", "#EC4899", "#3B82F6"),
            Triple("Deep Sea", "#0F172A", "#0369A1"),
            Triple("Gold Rush", "#78350F", "#F59E0B"),
            Triple("Velvet", "#4C0519", "#7E22CE"),
            Triple("Ice Mint", "#E0F2FE", "#A7F3D0"),
            Triple("Blossom", "#FCE7F3", "#DDD6FE"),
            Triple("Cyberpunk", "#0F172A", "#DB2777"),
            Triple("Tropical", "#059669", "#FACC15"),
            Triple("Volcano", "#7F1D1D", "#EA580C"),
            Triple("Electric", "#2563EB", "#06B6D4"),
            Triple("Twilight", "#1E1B4B", "#EC4899"),
            Triple("Emerald Tide", "#065F46", "#0D9488"),
            Triple("Mango", "#FB923C", "#FACC15"),
            Triple("Grapevine", "#4C1D95", "#BE123C"),
            Triple("Frost", "#CBD5E1", "#93C5FD"),
            Triple("Obsidian Blue", "#090D16", "#1E40AF"),
            Triple("Cherry", "#9F1239", "#FB7185"),
            Triple("Galaxy", "#020617", "#6D28D9"),
            Triple("Lagoon", "#0F766E", "#38BDF8"),
            Triple("Amber Glow", "#92400E", "#F43F5E"),
            Triple("Meadow", "#ECFCCB", "#BFDBFE"),
            Triple("Graphite", "#18181B", "#3F3F46"),
            Triple("Ruby Fire", "#881337", "#DC2626"),
            Triple("Sapphire", "#172554", "#0284C7"),
            Triple("Rose Gold", "#BE185D", "#FBBF24"),
            Triple("Moss", "#14532D", "#4D7C0F"),
            Triple("Midnight Purple", "#111827", "#7C3AED"),
            Triple("Citrus", "#D9F99D", "#FDE047"),
            Triple("Crimson Night", "#1F2937", "#B91C1C"),
            Triple("Cobalt Cyan", "#1E3A8A", "#22D3EE"),
            Triple("Orchid Haze", "#701A75", "#4338CA"),
            Triple("Bronze", "#451A03", "#B45309"),
            Triple("Cotton Candy", "#FBCFE8", "#BAE6FD"),
            Triple("Storm", "#1E293B", "#475569"),
            Triple("Laser", "#06B6D4", "#8B5CF6"),
            Triple("Flame", "#B91C1C", "#F97316"),
            Triple("Deep Olive", "#1A2E05", "#15803D"),
            Triple("Indigo Silk", "#1E1B4B", "#0891B2"),
            Triple("Coral Mist", "#FDA4AF", "#FED7AA"),
            Triple("Noir Teal", "#090D16", "#0F766E"),
            Triple("Royal Gold", "#172554", "#D97706"),
            Triple("Phoenix", "#991B1B", "#F59E0B")
        )
        return pairs.mapIndexed { i, (name, c1, c2) -> gradientSpec(i + 1, name, c1, c2) }
    }

    private fun buildRadialThemes(): List<KeyboardThemeSpec> {
        val pairs = listOf(
            Triple("Sunburst", "#FDE047", "#FB923C"),
            Triple("Aqua Glow", "#93C5FD", "#34D399"),
            Triple("Neon Lime", "#FACC15", "#4ADE80"),
            Triple("Cotton Bloom", "#FDA4AF", "#C4B5FD"),
            Triple("Deep Pulse", "#3B82F6", "#090D16"),
            Triple("Crimson Core", "#EF4444", "#18060B"),
            Triple("Emerald Core", "#10B981", "#052E16"),
            Triple("Violet Aura", "#C084FC", "#1E1B4B"),
            Triple("Amber Orb", "#FBBF24", "#451A03"),
            Triple("Cyan Flare", "#22D3EE", "#082F49"),
            Triple("Magenta Halo", "#F472B6", "#3B0764"),
            Triple("Arctic Light", "#E0F2FE", "#64748B"),
            Triple("Gold Nova", "#FDE68A", "#78350F"),
            Triple("Teal Core", "#2DD4BF", "#134E4A"),
            Triple("Lava Center", "#F97316", "#450A0A"),
            Triple("Indigo Core", "#818CF8", "#0F172A"),
            Triple("Rose Glow", "#FB7185", "#4C0519"),
            Triple("Mint Flare", "#6EE7B7", "#064E3B"),
            Triple("Solar Dawn", "#FEF08A", "#EA580C"),
            Triple("Cobalt Halo", "#60A5FA", "#172554"),
            Triple("Fuchsia Glow", "#E879F9", "#4A044E"),
            Triple("Jade Halo", "#34D399", "#022C22"),
            Triple("Tangerine", "#FDBA74", "#9A3412"),
            Triple("Frost Orb", "#F1F5F9", "#475569"),
            Triple("Orchid Core", "#D8B4FE", "#3B0764"),
            Triple("Laser Lime", "#BEF264", "#14532D"),
            Triple("Steel Pulse", "#94A3B8", "#0F172A"),
            Triple("Ruby Bloom", "#F87171", "#450A0A"),
            Triple("Ocean Pearl", "#67E8F9", "#1E3A8A"),
            Triple("Peach Aura", "#FED7AA", "#BE123C"),
            Triple("Electric Core", "#38BDF8", "#1E1B4B"),
            Triple("Limeade", "#D9F99D", "#15803D"),
            Triple("Plum Mist", "#DDD6FE", "#581C87"),
            Triple("Copper Core", "#FB923C", "#291D18"),
            Triple("Spring Glow", "#A7F3D0", "#0284C7"),
            Triple("Blood Moon", "#DC2626", "#090D16"),
            Triple("Royal Orb", "#6366F1", "#0B1120"),
            Triple("Blush Halo", "#FCE7F3", "#9D174D"),
            Triple("Golden Leaf", "#FACC15", "#3F6212"),
            Triple("Ice Pulse", "#BAE6FD", "#0F172A"),
            Triple("Neon Coral", "#FB7185", "#1E293B"),
            Triple("Lagoon Flare", "#14B8A6", "#042F2E"),
            Triple("Amethyst", "#A855F7", "#111827"),
            Triple("Sunlit Sky", "#FDE047", "#0284C7"),
            Triple("Raspberry", "#F43F5E", "#312E81"),
            Triple("Moss Halo", "#84CC16", "#14532D"),
            Triple("Midnight Spark", "#60A5FA", "#020617"),
            Triple("Warm Gold", "#F59E0B", "#1C1917"),
            Triple("Aurora Orb", "#22D3EE", "#4C1D95"),
            Triple("Lanka Glow", "#FBBF24", "#1D4ED8")
        )
        return pairs.mapIndexed { i, (name, c1, c2) -> radialSpec(i + 1, name, c1, c2) }
    }

    private fun buildBorderThemes(): List<KeyboardThemeSpec> {
        val entries = listOf(
            "Amber Rim" to "#F59E0B",
            "Ruby Rim" to "#DC2626",
            "Emerald Rim" to "#10B981",
            "Gold Rim" to "#FACC15",
            "Violet Rim" to "#9333EA",
            "Cyan Rim" to "#06B6D4",
            "Electric Blue" to "#3B82F6",
            "Hot Pink" to "#EC4899",
            "Neon Lime" to "#84CC16",
            "Tangerine" to "#F97316",
            "Ice Silver" to "#E2E8F0",
            "Crimson Glow" to "#EF4444",
            "Teal Spark" to "#14B8A6",
            "Orchid Ring" to "#C084FC",
            "Sky Edge" to "#38BDF8",
            "Rose Edge" to "#F43F5E",
            "Mint Edge" to "#34D399",
            "Indigo Edge" to "#6366F1",
            "Sun Edge" to "#FDE047",
            "Coral Edge" to "#FB7185",
            "Cobalt Ring" to "#2563EB",
            "Jade Ring" to "#059669",
            "Magenta Ring" to "#D946EF",
            "Bronze Ring" to "#D97706",
            "Steel Blue" to "#60A5FA",
            "Cherry Red" to "#E11D48",
            "Spring Green" to "#22C55E",
            "Lavender Ring" to "#A78BFA",
            "Turquoise" to "#2DD4BF",
            "Peach Ring" to "#FB923C",
            "Pearl White" to "#F8FAFC",
            "Deep Aqua" to "#0891B2",
            "Berry Ring" to "#BE185D",
            "Chartreuse" to "#A3E635",
            "Sapphire" to "#1D4ED8",
            "Fuchsia" to "#E879F9",
            "Honey Gold" to "#FBBF24",
            "Forest Line" to "#16A34A",
            "Scarlet" to "#B91C1C",
            "Periwinkle" to "#818CF8",
            "Seafoam" to "#6EE7B7",
            "Copper Line" to "#EA580C",
            "Glacier" to "#7DD3FC",
            "Plum Line" to "#A855F7",
            "Blush Line" to "#F472B6",
            "Citrus Line" to "#BEF264",
            "Ocean Line" to "#0284C7",
            "Flame Line" to "#F59E0B",
            "Lanka Gold" to "#FBBF24",
            "Lanka Cyan" to "#22D3EE"
        )
        return entries.mapIndexed { i, (name, hex) -> borderSpec(i + 1, name, hex) }
    }
}
