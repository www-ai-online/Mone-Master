package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.fmsinhalakeyboard.AppliedKeyboardTheme
import com.example.fmsinhalakeyboard.KeyBorderShape
import com.example.fmsinhalakeyboard.KeyboardThemeRepository
import com.example.fmsinhalakeyboard.KeyboardThemeSpec
import com.example.fmsinhalakeyboard.ThemeCategory
import com.example.fmsinhalakeyboard.TopBarStyle
import com.example.fmsinhalakeyboard.TopBarStyleManager
import com.example.fmsinhalakeyboard.TopBarTheme
import com.example.fmsinhalakeyboard.TopBarThemeManager
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.MyApplicationTheme
import kotlin.math.roundToInt

class ThemesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(darkTheme = true) {
                ThemesScreen(
                    onBack = { finish() },
                    onSaveAndClose = {
                        Toast.makeText(
                            this,
                            "Theme saved & applied to Lanka Type Keyboard",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                )
            }
        }
    }
}

private enum class ColorPickerTarget(val title: String) {
    TOP_BAR_BG("Top Bar Background Color"),
    TOP_BAR_BORDER("Top Bar Border Color"),
    KEY_TEXT("Keyboard Key Letter Color"),
    RIGHT_DOT("Right-Side Dot Color")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemesScreen(
    onBack: () -> Unit,
    onSaveAndClose: () -> Unit
) {
    val context = LocalContext.current
    var applied by remember { mutableStateOf(KeyboardThemeRepository.loadApplied(context)) }
    var selectedTopBarTheme by remember { mutableStateOf(TopBarThemeManager.getSelectedTheme(context)) }
    var topBarStyle by remember { mutableStateOf(TopBarStyleManager.getStyle(context)) }
    var previewSinhala by remember { mutableStateOf(false) }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var activeColorPickerTarget by remember { mutableStateOf<ColorPickerTarget?>(null) }

    val activeSpec = remember(applied.themeId) {
        KeyboardThemeRepository.getThemeById(applied.themeId)
    }

    fun updateAndPersist(next: AppliedKeyboardTheme) {
        applied = next
        KeyboardThemeRepository.saveApplied(context, next)
    }

    fun updateTopBarStyle(next: TopBarStyle) {
        topBarStyle = next
        TopBarStyleManager.saveStyle(context, next)
    }

    fun updateTopBarTheme(next: TopBarTheme) {
        selectedTopBarTheme = next
        TopBarThemeManager.saveSelectedTheme(context, next.id)
        updateTopBarStyle(
            topBarStyle.copy(
                bgColor = next.startColor,
                iconTint = next.iconTint,
                useCustomBgColor = false
            )
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color(0xFF0E141B),
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Themes",
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("themes_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            KeyboardThemeRepository.saveApplied(context, applied)
                            TopBarThemeManager.saveSelectedTheme(context, selectedTopBarTheme.id)
                            TopBarStyleManager.saveStyle(context, topBarStyle)
                            onSaveAndClose()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("themes_save_button")
                    ) {
                        Text(
                            text = "SAVE",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF2563EB)
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Live Sticky Keyboard Preview Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF111822))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiveKeyboardPreview(
                        spec = activeSpec,
                        applied = applied,
                        topBarTheme = selectedTopBarTheme,
                        topBarStyle = topBarStyle,
                        isSinhala = previewSinhala,
                        onToggleLanguage = { previewSinhala = !previewSinhala }
                    )

                    // Border switch + 100% Free Customize button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Border",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Switch(
                                checked = applied.borderEnabled,
                                onCheckedChange = { checked ->
                                    updateAndPersist(applied.copy(borderEnabled = checked))
                                },
                                modifier = Modifier.testTag("border_enable_switch")
                            )
                        }

                        FilledTonalButton(
                            onClick = { showCustomizeDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("customize_border_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Customize")
                            Spacer(modifier = Modifier.width(6.dp))
                            FreeBadge()
                        }
                    }
                }

                // Scrollable Layout + Independent Top Bar/Key/Dot Customization + 200 Free Themes
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KeySizeAndSpacingCard(
                        applied = applied,
                        onSizeChange = { nextScale ->
                            updateAndPersist(applied.copy(keySizeScale = nextScale))
                        },
                        onSpacingChange = { nextSpacing ->
                            updateAndPersist(applied.copy(keySpacingDp = nextSpacing))
                        },
                        onTextSizeChange = { nextTextScale ->
                            updateAndPersist(applied.copy(keyTextSizeScale = nextTextScale))
                        },
                        onResetDefault = {
                            updateAndPersist(
                                applied.copy(
                                    keySizeScale = AppliedKeyboardTheme.DEFAULT_KEY_SIZE_SCALE,
                                    keySpacingDp = AppliedKeyboardTheme.DEFAULT_KEY_SPACING_DP,
                                    keyTextSizeScale = AppliedKeyboardTheme.DEFAULT_KEY_TEXT_SIZE_SCALE
                                )
                            )
                        }
                    )

                    TopBarAndKeyColorsCard(
                        topBarStyle = topBarStyle,
                        onSelectTopBarBgColor = { color ->
                            updateTopBarStyle(
                                topBarStyle.copy(
                                    bgColor = color,
                                    iconTint = TopBarStyle.computeContrastingIconTint(color),
                                    useCustomBgColor = true
                                )
                            )
                        },
                        onResetTopBarBgToPreset = {
                            updateTopBarStyle(
                                topBarStyle.copy(
                                    bgColor = selectedTopBarTheme.startColor,
                                    iconTint = selectedTopBarTheme.iconTint,
                                    useCustomBgColor = false
                                )
                            )
                        },
                        onToggleTopBarBorder = { enabled ->
                            updateTopBarStyle(topBarStyle.copy(borderEnabled = enabled))
                        },
                        onSelectTopBarBorderColor = { color ->
                            updateTopBarStyle(
                                topBarStyle.copy(
                                    borderEnabled = true,
                                    borderColor = color
                                )
                            )
                        },
                        onSelectKeyTextColor = { color ->
                            updateTopBarStyle(
                                topBarStyle.copy(
                                    keyTextColor = color,
                                    useCustomKeyTextColor = true
                                )
                            )
                        },
                        onResetKeyTextColor = {
                            updateTopBarStyle(
                                topBarStyle.copy(useCustomKeyTextColor = false)
                            )
                        },
                        onSelectRightDotColor = { color ->
                            updateTopBarStyle(
                                topBarStyle.copy(
                                    rightDotColor = color,
                                    useCustomRightDotColor = true
                                )
                            )
                        },
                        onResetRightDotColor = {
                            updateTopBarStyle(
                                topBarStyle.copy(useCustomRightDotColor = false)
                            )
                        },
                        onOpenCustomPicker = { target ->
                            activeColorPickerTarget = target
                        }
                    )

                    TopBarThemeCategoryCard(
                        themes = TopBarThemeManager.themes,
                        selectedThemeId = if (topBarStyle.useCustomBgColor) "" else selectedTopBarTheme.id,
                        onSelectTheme = { theme -> updateTopBarTheme(theme) }
                    )

                    ThemeCategoryCard(
                        title = "Color Themes",
                        themes = KeyboardThemeRepository.colorThemes,
                        selectedThemeId = applied.themeId,
                        onSelectTheme = { theme ->
                            updateAndPersist(applied.copy(themeId = theme.id))
                        }
                    )

                    ThemeCategoryCard(
                        title = "Gradient Themes",
                        themes = KeyboardThemeRepository.gradientThemes,
                        selectedThemeId = applied.themeId,
                        onSelectTheme = { theme ->
                            updateAndPersist(applied.copy(themeId = theme.id))
                        }
                    )

                    ThemeCategoryCard(
                        title = "Radial Themes",
                        themes = KeyboardThemeRepository.radialThemes,
                        selectedThemeId = applied.themeId,
                        onSelectTheme = { theme ->
                            updateAndPersist(applied.copy(themeId = theme.id))
                        }
                    )

                    ThemeCategoryCard(
                        title = "Border Themes",
                        themes = KeyboardThemeRepository.borderThemes,
                        selectedThemeId = applied.themeId,
                        onSelectTheme = { theme ->
                            updateAndPersist(
                                applied.copy(
                                    themeId = theme.id,
                                    borderEnabled = true
                                )
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    if (showCustomizeDialog) {
        CustomizeBorderDialog(
            spec = activeSpec,
            applied = applied,
            topBarTheme = selectedTopBarTheme,
            topBarStyle = topBarStyle,
            isSinhala = previewSinhala,
            onSelectShape = { shape ->
                // Immediately activates, applies, and persists the selected border shape
                updateAndPersist(
                    applied.copy(
                        borderEnabled = true,
                        borderShape = shape
                    )
                )
            },
            onDismiss = { showCustomizeDialog = false }
        )
    }

    activeColorPickerTarget?.let { target ->
        val initialColor = when (target) {
            ColorPickerTarget.TOP_BAR_BG -> topBarStyle.bgColor
            ColorPickerTarget.TOP_BAR_BORDER -> topBarStyle.borderColor
            ColorPickerTarget.KEY_TEXT -> if (topBarStyle.useCustomKeyTextColor) topBarStyle.keyTextColor else activeSpec.textColor
            ColorPickerTarget.RIGHT_DOT -> topBarStyle.rightDotColor
        }
        CustomColorPickerDialog(
            title = target.title,
            initialColorInt = initialColor,
            onConfirmColor = { chosenColor ->
                when (target) {
                    ColorPickerTarget.TOP_BAR_BG -> {
                        updateTopBarStyle(
                            topBarStyle.copy(
                                bgColor = chosenColor,
                                iconTint = TopBarStyle.computeContrastingIconTint(chosenColor),
                                useCustomBgColor = true
                            )
                        )
                    }
                    ColorPickerTarget.TOP_BAR_BORDER -> {
                        updateTopBarStyle(
                            topBarStyle.copy(
                                borderEnabled = true,
                                borderColor = chosenColor
                            )
                        )
                    }
                    ColorPickerTarget.KEY_TEXT -> {
                        updateTopBarStyle(
                            topBarStyle.copy(
                                keyTextColor = chosenColor,
                                useCustomKeyTextColor = true
                            )
                        )
                    }
                    ColorPickerTarget.RIGHT_DOT -> {
                        updateTopBarStyle(
                            topBarStyle.copy(
                                rightDotColor = chosenColor,
                                useCustomRightDotColor = true
                            )
                        )
                    }
                }
                activeColorPickerTarget = null
            },
            onDismiss = { activeColorPickerTarget = null }
        )
    }
}

@Composable
private fun FreeBadge() {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = Color(0xFF16A34A)
    ) {
        Text(
            text = "FREE",
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun KeySizeAndSpacingCard(
    applied: AppliedKeyboardTheme,
    onSizeChange: (Float) -> Unit,
    onSpacingChange: (Float) -> Unit,
    onTextSizeChange: (Float) -> Unit,
    onResetDefault: () -> Unit
) {
    val sizePercent = (applied.keySizeScale * 100f).roundToInt()
    val textSizePercent = (applied.keyTextSizeScale * 100f).roundToInt()
    val spacingRounded = (applied.keySpacingDp * 10f).roundToInt() / 10f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A222D))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Key Size & Spacing",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Resize keys and adjust gaps to prevent mistaps",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onResetDefault,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("key_layout_reset_default_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Default",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Key Size",
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (applied.isDefaultLayout && sizePercent == 100) "100% (Default)" else "$sizePercent%",
                        color = Color(0xFF60A5FA),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = applied.keySizeScale,
                    onValueChange = onSizeChange,
                    valueRange = AppliedKeyboardTheme.MIN_KEY_SIZE_SCALE..AppliedKeyboardTheme.MAX_KEY_SIZE_SCALE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("key_size_slider")
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Key Spacing",
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (spacingRounded == AppliedKeyboardTheme.DEFAULT_KEY_SPACING_DP) {
                            "${spacingRounded} dp (Default)"
                        } else {
                            "${spacingRounded} dp"
                        },
                        color = Color(0xFF60A5FA),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = applied.keySpacingDp,
                    onValueChange = onSpacingChange,
                    valueRange = AppliedKeyboardTheme.MIN_KEY_SPACING_DP..AppliedKeyboardTheme.MAX_KEY_SPACING_DP,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("key_spacing_slider")
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Key Letter Size",
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (textSizePercent == 100) "100% (Default)" else "$textSizePercent%",
                        color = Color(0xFF60A5FA),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = applied.keyTextSizeScale,
                    onValueChange = onTextSizeChange,
                    valueRange = AppliedKeyboardTheme.MIN_KEY_TEXT_SIZE_SCALE..AppliedKeyboardTheme.MAX_KEY_TEXT_SIZE_SCALE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("key_text_size_slider")
                )
            }
        }
    }
}

@Composable
private fun ThemeCategoryCard(
    title: String,
    themes: List<KeyboardThemeSpec>,
    selectedThemeId: String,
    onSelectTheme: (KeyboardThemeSpec) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A222D))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    FreeBadge()
                }
                Text(
                    text = "${themes.size} free",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(themes, key = { it.id }) { theme ->
                    ThemeSwatchItem(
                        theme = theme,
                        isSelected = theme.id == selectedThemeId,
                        onClick = { onSelectTheme(theme) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBarThemeCategoryCard(
    themes: List<TopBarTheme>,
    selectedThemeId: String,
    onSelectTheme: (TopBarTheme) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A222D))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Top Bar Themes",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    FreeBadge()
                }
                Text(
                    text = "${themes.size} free",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(themes, key = { it.id }) { theme ->
                    val isSelected = theme.id == selectedThemeId
                    val swatchBrush: Brush = if (theme.isGradient) {
                        Brush.horizontalGradient(
                            listOf(Color(theme.startColor), Color(theme.endColor))
                        )
                    } else {
                        SolidColor(Color(theme.startColor))
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(74.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectTheme(theme) }
                            .padding(vertical = 2.dp)
                            .testTag("top_bar_theme_swatch_${theme.id}")
                    ) {
                        Box(
                            modifier = Modifier.size(66.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(swatchBrush)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) EmeraldReady else Color.White.copy(alpha = 0.16f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SwapHoriz,
                                    contentDescription = theme.name,
                                    tint = Color(theme.iconTint),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFDC2626))
                                        .border(1.5.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = theme.name,
                            color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeSwatchItem(
    theme: KeyboardThemeSpec,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val brush: Brush = when (theme.category) {
        ThemeCategory.COLOR, ThemeCategory.BORDER -> SolidColor(Color(theme.backgroundColors[0]))
        ThemeCategory.GRADIENT -> Brush.linearGradient(theme.backgroundColors.map { Color(it) })
        ThemeCategory.RADIAL -> Brush.radialGradient(theme.backgroundColors.map { Color(it) })
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(74.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag("theme_swatch_${theme.id}")
    ) {
        Box(
            modifier = Modifier.size(66.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(brush)
                    .then(
                        if (theme.category == ThemeCategory.BORDER) {
                            Modifier.border(
                                width = 3.dp,
                                color = Color(theme.defaultBorderColor),
                                shape = CircleShape
                            )
                        } else if (isSelected) {
                            Modifier.border(
                                width = 2.5.dp,
                                color = EmeraldReady,
                                shape = CircleShape
                            )
                        } else {
                            Modifier.border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.14f),
                                shape = CircleShape
                            )
                        }
                    )
            )

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDC2626))
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = theme.name,
            color = if (isSelected) Color.White else Color(0xFFCBD5E1),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CustomizeBorderDialog(
    spec: KeyboardThemeSpec,
    applied: AppliedKeyboardTheme,
    topBarTheme: TopBarTheme,
    topBarStyle: TopBarStyle,
    isSinhala: Boolean,
    onSelectShape: (KeyBorderShape) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF1A2029),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Customize Key Border",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    FreeBadge()
                }

                LiveKeyboardPreview(
                    spec = spec,
                    applied = applied.copy(borderEnabled = true),
                    topBarTheme = topBarTheme,
                    topBarStyle = topBarStyle,
                    isSinhala = isSinhala,
                    onToggleLanguage = {}
                )

                Text(
                    text = "Border Shape",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyBorderShape.entries.forEach { shape ->
                        val selected = shape == applied.borderShape
                        val keyShape = RoundedCornerShape(
                            topStart = shape.topStartDp.dp,
                            topEnd = shape.topEndDp.dp,
                            bottomEnd = shape.bottomEndDp.dp,
                            bottomStart = shape.bottomStartDp.dp
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.width(56.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(keyShape)
                                    .background(
                                        if (selected) Color(0xFF2563EB) else Color(0xFF334155)
                                    )
                                    .border(
                                        width = if (shape.isOutlineEmphasis || selected) 2.dp else 1.dp,
                                        color = if (selected) Color.White else Color(spec.defaultBorderColor),
                                        shape = keyShape
                                    )
                                    .clickable { onSelectShape(shape) }
                                    .testTag("border_shape_${shape.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "a",
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                text = shape.label,
                                color = if (selected) Color.White else Color(0xFF94A3B8),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = Color(0xFFCBD5E1))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("border_dialog_save")
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBarAndKeyColorsCard(
    topBarStyle: TopBarStyle,
    onSelectTopBarBgColor: (Int) -> Unit,
    onResetTopBarBgToPreset: () -> Unit,
    onToggleTopBarBorder: (Boolean) -> Unit,
    onSelectTopBarBorderColor: (Int) -> Unit,
    onSelectKeyTextColor: (Int) -> Unit,
    onResetKeyTextColor: () -> Unit,
    onSelectRightDotColor: (Int) -> Unit,
    onResetRightDotColor: () -> Unit,
    onOpenCustomPicker: (ColorPickerTarget) -> Unit
) {
    val topBarBgPalette = remember {
        listOf(
            0xFF12151C.toInt(),
            0xFF1E1B4B.toInt(),
            0xFF0F172A.toInt(),
            0xFF0F4C81.toInt(),
            0xFF065F46.toInt(),
            0xFF7F1D1D.toInt(),
            0xFF4C1D95.toInt(),
            0xFFB45309.toInt(),
            0xFF134E4A.toInt(),
            0xFF881337.toInt(),
            0xFF000000.toInt(),
            0xFFF8FAFC.toInt()
        )
    }
    val accentColorPalette = remember {
        listOf(
            0xFF38BDF8.toInt(),
            0xFF22C55E.toInt(),
            0xFFF59E0B.toInt(),
            0xFFEF4444.toInt(),
            0xFFA855F7.toInt(),
            0xFFEC4899.toInt(),
            0xFFFFFFFF.toInt(),
            0xFF14B8A6.toInt(),
            0xFF60A5FA.toInt(),
            0xFFFACC15.toInt()
        )
    }
    val keyTextPalette = remember {
        listOf(
            0xFFFFFFFF.toInt(),
            0xFF0F172A.toInt(),
            0xFF38BDF8.toInt(),
            0xFF4ADE80.toInt(),
            0xFFFACC15.toInt(),
            0xFFFB7185.toInt(),
            0xFFC084FC.toInt(),
            0xFFFB923C.toInt(),
            0xFF22D3EE.toInt(),
            0xFFCBD5E1.toInt()
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A222D))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Top Bar, Key Letter & Dot Colors",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    FreeBadge()
                }
            }

            // 1. Independent Top Bar Background Color
            ColorSwatchRowSection(
                label = "Top Bar Color",
                colors = topBarBgPalette,
                selectedColor = if (topBarStyle.useCustomBgColor) topBarStyle.bgColor else null,
                autoChipLabel = "Preset",
                isAutoSelected = !topBarStyle.useCustomBgColor,
                onSelectAuto = onResetTopBarBgToPreset,
                onSelectColor = onSelectTopBarBgColor,
                onOpenCustom = { onOpenCustomPicker(ColorPickerTarget.TOP_BAR_BG) },
                testTagPrefix = "topbar_bg"
            )

            // 2. Top Bar Border Switch + Independent Border Color
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Top Bar Border",
                        color = Color(0xFFE2E8F0),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Independent border around the top action bar",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = topBarStyle.borderEnabled,
                    onCheckedChange = onToggleTopBarBorder,
                    modifier = Modifier.testTag("top_bar_border_switch")
                )
            }

            ColorSwatchRowSection(
                label = "Top Bar Border Color",
                colors = accentColorPalette,
                selectedColor = if (topBarStyle.borderEnabled) topBarStyle.borderColor else null,
                autoChipLabel = null,
                isAutoSelected = false,
                onSelectAuto = {},
                onSelectColor = onSelectTopBarBorderColor,
                onOpenCustom = { onOpenCustomPicker(ColorPickerTarget.TOP_BAR_BORDER) },
                testTagPrefix = "topbar_border"
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 14.dp),
                color = Color.White.copy(alpha = 0.08f)
            )

            // 3. Keyboard Key Letter / Text Color
            ColorSwatchRowSection(
                label = "Key Letter Color",
                colors = keyTextPalette,
                selectedColor = if (topBarStyle.useCustomKeyTextColor) topBarStyle.keyTextColor else null,
                autoChipLabel = "Theme Auto",
                isAutoSelected = !topBarStyle.useCustomKeyTextColor,
                onSelectAuto = onResetKeyTextColor,
                onSelectColor = onSelectKeyTextColor,
                onOpenCustom = { onOpenCustomPicker(ColorPickerTarget.KEY_TEXT) },
                testTagPrefix = "key_text"
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 14.dp),
                color = Color.White.copy(alpha = 0.08f)
            )

            // 4. Right-Side Dot Color
            ColorSwatchRowSection(
                label = "Right-Side Dot Color",
                colors = accentColorPalette,
                selectedColor = if (topBarStyle.useCustomRightDotColor) topBarStyle.rightDotColor else null,
                autoChipLabel = "Default",
                isAutoSelected = !topBarStyle.useCustomRightDotColor,
                onSelectAuto = onResetRightDotColor,
                onSelectColor = onSelectRightDotColor,
                onOpenCustom = { onOpenCustomPicker(ColorPickerTarget.RIGHT_DOT) },
                testTagPrefix = "right_dot"
            )
        }
    }
}

@Composable
private fun ColorSwatchRowSection(
    label: String,
    colors: List<Int>,
    selectedColor: Int?,
    autoChipLabel: String?,
    isAutoSelected: Boolean,
    onSelectAuto: () -> Unit,
    onSelectColor: (Int) -> Unit,
    onOpenCustom: () -> Unit,
    testTagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            color = Color(0xFFE2E8F0),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (autoChipLabel != null) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(
                            if (isAutoSelected) Color(0xFF2563EB) else Color(0xFF273244)
                        )
                        .border(
                            width = if (isAutoSelected) 1.5.dp else 1.dp,
                            color = if (isAutoSelected) Color.White else Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(17.dp)
                        )
                        .clickable(onClick = onSelectAuto)
                        .padding(horizontal = 12.dp)
                        .testTag("${testTagPrefix}_auto"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = autoChipLabel,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            colors.forEachIndexed { index, colorInt ->
                val isSelected = selectedColor == colorInt
                val isLight = TopBarStyle.computeContrastingIconTint(colorInt) != AndroidColor.WHITE
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(colorInt))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) EmeraldReady else Color.White.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                        .clickable { onSelectColor(colorInt) }
                        .testTag("${testTagPrefix}_swatch_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Selected",
                            tint = if (isLight) Color.Black else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(Color(0xFF273244))
                    .border(
                        width = 1.dp,
                        color = Color(0xFF38BDF8).copy(alpha = 0.6f),
                        shape = RoundedCornerShape(17.dp)
                    )
                    .clickable(onClick = onOpenCustom)
                    .padding(horizontal = 10.dp)
                    .testTag("${testTagPrefix}_custom"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Colorize,
                        contentDescription = "Custom Color",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Custom",
                        color = Color(0xFF38BDF8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomColorPickerDialog(
    title: String,
    initialColorInt: Int,
    onConfirmColor: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var red by remember { mutableFloatStateOf(AndroidColor.red(initialColorInt).toFloat()) }
    var green by remember { mutableFloatStateOf(AndroidColor.green(initialColorInt).toFloat()) }
    var blue by remember { mutableFloatStateOf(AndroidColor.blue(initialColorInt).toFloat()) }
    val currentColorInt = AndroidColor.rgb(red.roundToInt(), green.roundToInt(), blue.roundToInt())
    var hexInput by remember(currentColorInt) {
        mutableStateOf(String.format("#%06X", 0xFFFFFF and currentColorInt))
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF1A2029),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(currentColorInt))
                            .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            hexInput = raw.uppercase()
                            val clean = raw.trim().removePrefix("#")
                            if (clean.length == 6) {
                                runCatching {
                                    val parsed = AndroidColor.parseColor("#$clean")
                                    red = AndroidColor.red(parsed).toFloat()
                                    green = AndroidColor.green(parsed).toFloat()
                                    blue = AndroidColor.blue(parsed).toFloat()
                                }
                            }
                        },
                        label = { Text("Hex Color (#RRGGBB)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Column {
                    Text(
                        text = "Red: ${red.roundToInt()}",
                        color = Color(0xFFFCA5A5),
                        fontSize = 12.sp
                    )
                    Slider(
                        value = red,
                        onValueChange = { red = it },
                        valueRange = 0f..255f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFEF4444),
                            activeTrackColor = Color(0xFFEF4444)
                        )
                    )
                }

                Column {
                    Text(
                        text = "Green: ${green.roundToInt()}",
                        color = Color(0xFF86EFAC),
                        fontSize = 12.sp
                    )
                    Slider(
                        value = green,
                        onValueChange = { green = it },
                        valueRange = 0f..255f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF22C55E),
                            activeTrackColor = Color(0xFF22C55E)
                        )
                    )
                }

                Column {
                    Text(
                        text = "Blue: ${blue.roundToInt()}",
                        color = Color(0xFF93C5FD),
                        fontSize = 12.sp
                    )
                    Slider(
                        value = blue,
                        onValueChange = { blue = it },
                        valueRange = 0f..255f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF3B82F6),
                            activeTrackColor = Color(0xFF3B82F6)
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = Color(0xFFCBD5E1))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirmColor(Color(currentColorInt).toArgb()) },
                        modifier = Modifier.testTag("custom_color_apply_button")
                    ) {
                        Text("Apply")
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveKeyboardPreview(
    spec: KeyboardThemeSpec,
    applied: AppliedKeyboardTheme,
    topBarTheme: TopBarTheme,
    topBarStyle: TopBarStyle,
    isSinhala: Boolean,
    onToggleLanguage: () -> Unit
) {
    val bgBrush: Brush = when (spec.category) {
        ThemeCategory.COLOR, ThemeCategory.BORDER -> SolidColor(Color(spec.backgroundColors[0]))
        ThemeCategory.GRADIENT -> Brush.linearGradient(spec.backgroundColors.map { Color(it) })
        ThemeCategory.RADIAL -> Brush.radialGradient(spec.backgroundColors.map { Color(it) })
    }
    val topBarBrush: Brush = if (topBarStyle.useCustomBgColor) {
        SolidColor(Color(topBarStyle.bgColor))
    } else if (topBarTheme.isGradient) {
        Brush.horizontalGradient(listOf(Color(topBarTheme.startColor), Color(topBarTheme.endColor)))
    } else {
        SolidColor(Color(topBarTheme.startColor))
    }
    val topBarIconColor = Color(
        if (topBarStyle.useCustomBgColor) topBarStyle.iconTint else topBarTheme.iconTint
    )
    val rightDotColor = Color(
        if (topBarStyle.useCustomRightDotColor) topBarStyle.rightDotColor else 0xFF22C55E.toInt()
    )

    val keyShape = RoundedCornerShape(
        topStart = applied.borderShape.topStartDp.dp,
        topEnd = applied.borderShape.topEndDp.dp,
        bottomEnd = applied.borderShape.bottomEndDp.dp,
        bottomStart = applied.borderShape.bottomStartDp.dp
    )

    val row1 = if (isSinhala) {
        listOf("ු", "අ", "ැ", "ර", "එ", "හ", "ම", "ස", "ද", "ච")
    } else {
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    }
    val row2 = if (isSinhala) {
        listOf("්", "ි", "ා", "ෙ", "ට", "ය", "ව", "න", "ක", "ත")
    } else {
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    }
    val row3 = if (isSinhala) {
        listOf("↑", "ං", "ජ", "ඩ", "ඉ", "බ", "ප", "ල", "ග", "⌫")
    } else {
        listOf("↑", "z", "x", "c", "v", "b", "n", "m", "⌫")
    }

    val textColor = Color(
        if (topBarStyle.useCustomKeyTextColor) topBarStyle.keyTextColor else spec.textColor
    )
    val hintColor = if (topBarStyle.useCustomKeyTextColor) {
        textColor.copy(alpha = 0.68f)
    } else {
        Color(spec.secondaryTextColor)
    }
    val previewKeyHeight = (30f * applied.keySizeScale).dp
    val previewSpacing = (applied.keySpacingDp * 1.4f).coerceIn(2f, 9f).dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(previewSpacing)) {
            // Independent Top bar preview: [Logo] [Convert] [Gear] [Lang] [Emoji] [Clip] ... [Mic above 9] [Dot above 0]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(topBarBrush)
                    .then(
                        if (topBarStyle.borderEnabled) {
                            Modifier.border(
                                width = 1.5.dp,
                                color = Color(topBarStyle.borderColor),
                                shape = RoundedCornerShape(8.dp)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(8f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_lanka_type_logo),
                        contentDescription = "Lanka Type",
                        modifier = Modifier.size(17.dp)
                    )
                    Icon(
                        imageVector = Icons.Outlined.SwapHoriz,
                        contentDescription = "FM Converter",
                        tint = topBarIconColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = topBarIconColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .clickable(onClick = onToggleLanguage)
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isSinhala) "සිං" else "En",
                            color = topBarIconColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.EmojiEmotions,
                        contentDescription = "Emoji",
                        tint = topBarIconColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Icon(
                        imageVector = Icons.Outlined.ContentPaste,
                        contentDescription = "Clipboard",
                        tint = topBarIconColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                // Directly above 9 key
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mic,
                        contentDescription = "Voice",
                        tint = topBarIconColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                // Directly above 0 key
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(rightDotColor)
                    )
                }
            }

            // Key rows
            listOf(row1, row2, row3).forEachIndexed { rowIdx, keys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(previewSpacing)
                ) {
                    keys.forEachIndexed { colIdx, label ->
                        val isSpecial = label == "↑" || label == "⌫"
                        val weight = if (isSpecial) 1.35f else 1f
                        PreviewKeyCell(
                            label = label,
                            topHint = if (rowIdx == 0 && !isSinhala) ((colIdx + 1) % 10).toString() else null,
                            spec = spec,
                            applied = applied,
                            isSpecial = isSpecial,
                            isEnter = false,
                            isBorderless = isSpecial,
                            shape = keyShape,
                            textColor = textColor,
                            hintColor = hintColor,
                            modifier = Modifier
                                .weight(weight)
                                .height(previewKeyHeight)
                        )
                    }
                }
            }

            // Bottom row with Helakuru-style borderless actions, globe icon, neutral Enter, and clear gap after '.'
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(previewSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val spaceLabel = if (isSinhala) "සිංහල (FM)" else "English"
                val bottomItems = listOf(
                    Triple("?123", 1.25f, true to false),
                    Triple("GLOBE", 1.15f, true to false),
                    Triple(",", 0.95f, false to false),
                    Triple(spaceLabel, 4.1f, false to false),
                    Triple(".", 0.95f, false to false),
                    Triple("ENTER", 1.35f, true to true)
                )
                bottomItems.forEach { (label, w, flags) ->
                    val isBorderless = label != spaceLabel
                    val extraPadding = when (label) {
                        "ENTER" -> Modifier.padding(start = 5.dp)
                        "." -> Modifier.padding(end = 3.dp)
                        else -> Modifier
                    }
                    PreviewKeyCell(
                        label = label,
                        topHint = null,
                        spec = spec,
                        applied = applied,
                        isSpecial = flags.first,
                        isEnter = flags.second,
                        isBorderless = isBorderless,
                        shape = keyShape,
                        textColor = textColor,
                        hintColor = hintColor,
                        modifier = Modifier
                            .weight(w)
                            .then(extraPadding)
                            .height(previewKeyHeight)
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewKeyCell(
    label: String,
    topHint: String?,
    spec: KeyboardThemeSpec,
    applied: AppliedKeyboardTheme,
    isSpecial: Boolean,
    isEnter: Boolean,
    isBorderless: Boolean,
    shape: RoundedCornerShape,
    textColor: Color,
    hintColor: Color,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isBorderless -> Color.Transparent
        !applied.borderEnabled -> Color.Transparent
        applied.borderShape.isOutlineEmphasis -> {
            if (spec.isDarkText) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.45f)
        }
        isSpecial || isEnter -> Color(spec.specialKeyColor)
        else -> Color(spec.keyColor)
    }
    val hasBorder = !isBorderless && applied.borderEnabled
    val borderStrokeWidth = when {
        isBorderless || !applied.borderEnabled -> 0.dp
        spec.category == ThemeCategory.BORDER || applied.borderShape.isOutlineEmphasis -> 1.3.dp
        else -> 0.8.dp
    }
    val borderStrokeColor = when {
        isBorderless || !applied.borderEnabled -> Color.Transparent
        spec.category == ThemeCategory.BORDER || applied.borderShape.isOutlineEmphasis -> Color(spec.defaultBorderColor)
        else -> Color(spec.defaultBorderColor).copy(alpha = 0.28f)
    }

    val textScale = applied.keyTextSizeScale.coerceIn(
        AppliedKeyboardTheme.MIN_KEY_TEXT_SIZE_SCALE,
        AppliedKeyboardTheme.MAX_KEY_TEXT_SIZE_SCALE
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .then(
                if (hasBorder && borderStrokeWidth > 0.dp) {
                    Modifier.border(borderStrokeWidth, borderStrokeColor, shape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        when (label) {
            "↑" -> Icon(
                painter = painterResource(id = R.drawable.ic_shift_normal),
                contentDescription = "Shift",
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
            "⌫" -> Icon(
                painter = painterResource(id = R.drawable.ic_backspace),
                contentDescription = "Backspace",
                tint = textColor,
                modifier = Modifier.size(15.dp)
            )
            "GLOBE" -> Icon(
                painter = painterResource(id = R.drawable.ic_globe),
                contentDescription = "Language",
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
            "ENTER" -> Icon(
                painter = painterResource(id = R.drawable.ic_action_enter),
                contentDescription = "Enter",
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
            else -> Text(
                text = label,
                color = textColor,
                fontSize = (if (label.length > 3) 9.5f else if (label == "," || label == ".") 14f else 12.5f).times(textScale).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (topHint != null) {
            Text(
                text = topHint,
                color = hintColor,
                fontSize = 7.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 3.dp, top = 1.dp)
            )
        }
    }
}
