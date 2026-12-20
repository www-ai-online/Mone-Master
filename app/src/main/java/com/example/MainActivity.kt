package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fmsinhalakeyboard.FmConverter
import com.example.fmsinhalakeyboard.FmConverterDialog
import com.example.fmsinhalakeyboard.FmKeyboardLayouts
import com.example.fmsinhalakeyboard.LankaTypeInfoDialog
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var requestedMicFromIme = false

    private val requestMicPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            Toast.makeText(
                this,
                "Microphone ready — tap the mic icon above 9 to dictate",
                Toast.LENGTH_SHORT
            ).show()
            if (requestedMicFromIme) {
                finish()
            }
        } else {
            Toast.makeText(
                this,
                "Microphone permission is needed for voice typing",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestedMicFromIme = intent?.getBooleanExtra(EXTRA_REQUEST_MIC_PERMISSION, false) == true
        if (requestedMicFromIme) {
            requestMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
        setContent {
            MyApplicationTheme {
                FmSinhalaCompanionApp()
            }
        }
    }

    companion object {
        const val EXTRA_REQUEST_MIC_PERMISSION = "extra_request_mic_permission"
    }
}

@Composable
fun FmSinhalaCompanionApp(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshImeStatus(context)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = uiState.selectedTab == CompanionTab.SETUP,
                    onClick = { viewModel.selectTab(CompanionTab.SETUP) },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.tab_setup)
                        )
                    },
                    label = { Text(stringResource(R.string.tab_setup)) },
                    modifier = Modifier.testTag("nav_setup")
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == CompanionTab.CONVERTER,
                    onClick = { viewModel.selectTab(CompanionTab.CONVERTER) },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Translate,
                            contentDescription = stringResource(R.string.tab_converter)
                        )
                    },
                    label = { Text(stringResource(R.string.tab_converter)) },
                    modifier = Modifier.testTag("nav_converter")
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == CompanionTab.KEYMAP,
                    onClick = { viewModel.selectTab(CompanionTab.KEYMAP) },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Keyboard,
                            contentDescription = stringResource(R.string.tab_layout)
                        )
                    },
                    label = { Text(stringResource(R.string.tab_layout)) },
                    modifier = Modifier.testTag("nav_keymap")
                )
            }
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HeroHeaderCard(
                    isReady = uiState.isKeyboardEnabled && uiState.isKeyboardSelected,
                    onRefresh = { viewModel.refreshImeStatus(context) },
                    onOpenInfo = { LankaTypeInfoDialog.show(context) }
                )

                AnimatedContent(
                    targetState = uiState.selectedTab,
                    label = "tab_content"
                ) { tab ->
                    when (tab) {
                        CompanionTab.SETUP -> SetupAndTestSection(
                            uiState = uiState,
                            onOpenImeSettings = {
                                context.startActivity(
                                    Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            },
                            onOpenImePicker = {
                                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                imm?.showInputMethodPicker()
                            },
                            onOpenThemes = {
                                context.startActivity(Intent(context, ThemesActivity::class.java))
                            },
                            onTestTextChange = viewModel::updateTestPadText
                        )

                        CompanionTab.CONVERTER -> ConverterSection(
                            direction = uiState.converterDirection,
                            unicodeInput = uiState.unicodeInput,
                            fmOutput = uiState.fmOutput,
                            onInputChange = viewModel::updateUnicodeInput,
                            onSwapDirection = viewModel::swapConverterDirection,
                            onOpenDialog = { FmConverterDialog.show(context) },
                            onCopied = { message ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(message)
                                }
                            }
                        )

                        CompanionTab.KEYMAP -> KeyMapSection(
                            previewMode = uiState.previewMode,
                            inspectedKey = uiState.inspectedKey,
                            onModeSelected = viewModel::selectPreviewMode,
                            onKeyInspect = viewModel::inspectKey
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun HeroHeaderCard(
    isReady: Boolean,
    onRefresh: () -> Unit,
    onOpenInfo: () -> Unit
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary
        )
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(id = R.drawable.ic_lanka_type_logo),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = 0.25f),
                                    RoundedCornerShape(12.dp)
                                )
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.ime_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = (if (isReady) EmeraldReady else AmberWarn).copy(alpha = 0.92f)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (isReady) R.string.status_ready else R.string.status_setup_needed
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenInfo,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("info_guide_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Info and Guide",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("refresh_status_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.refresh_status),
                                tint = Color.White
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.hero_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }
    }
}

@Composable
private fun SetupAndTestSection(
    uiState: MainUiState,
    onOpenImeSettings: () -> Unit,
    onOpenImePicker: () -> Unit,
    onOpenThemes: () -> Unit,
    onTestTextChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SetupStepCard(
            title = stringResource(R.string.step_enable_title),
            description = if (uiState.isKeyboardEnabled) {
                stringResource(R.string.step_enable_done)
            } else {
                stringResource(R.string.step_enable_desc)
            },
            completed = uiState.isKeyboardEnabled,
            buttonLabel = stringResource(R.string.step_enable_btn),
            onClick = onOpenImeSettings,
            testTag = "enable_keyboard_button"
        )

        SetupStepCard(
            title = stringResource(R.string.step_select_title),
            description = if (uiState.isKeyboardSelected) {
                stringResource(R.string.step_select_done)
            } else {
                stringResource(R.string.step_select_desc)
            },
            completed = uiState.isKeyboardSelected,
            buttonLabel = stringResource(R.string.step_select_btn),
            onClick = onOpenImePicker,
            testTag = "select_keyboard_button"
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(28.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.themes_card_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.themes_card_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onOpenThemes,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_themes_button")
                ) {
                    Text(stringResource(R.string.open_themes_btn))
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.test_pad_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (uiState.testPadText.isNotEmpty()) {
                        TextButton(
                            onClick = { onTestTextChange("") },
                            modifier = Modifier.testTag("clear_test_pad_button")
                        ) {
                            Text(stringResource(R.string.clear_text))
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.testPadText,
                    onValueChange = onTestTextChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_pad_input"),
                    placeholder = { Text(stringResource(R.string.test_pad_hint)) },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
    }
}

@Composable
private fun SetupStepCard(
    title: String,
    description: String,
    completed: Boolean,
    buttonLabel: String,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (completed) EmeraldReady else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (completed) EmeraldReady else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (completed) {
                OutlinedButton(
                    onClick = onClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(testTag)
                ) {
                    Text(buttonLabel)
                }
            } else {
                Button(
                    onClick = onClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(testTag)
                ) {
                    Text(buttonLabel)
                }
            }
        }
    }
}

@Composable
private fun ConverterSection(
    direction: FmConverter.Direction,
    unicodeInput: String,
    fmOutput: String,
    onInputChange: (String) -> Unit,
    onSwapDirection: () -> Unit,
    onOpenDialog: () -> Unit,
    onCopied: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val fmFontFamily = remember { FontFamily(Font(R.font.abhaya_libre)) }
    val isUniToFm = direction == FmConverter.Direction.UNICODE_TO_FM
    val copiedMessage = if (isUniToFm) {
        stringResource(R.string.copied_feedback)
    } else {
        "Unicode text copied to clipboard"
    }
    val samples = remember(isUniToFm) {
        if (isUniToFm) {
            listOf(
                "ආයුබෝවන්",
                "ශ්‍රී ලංකා",
                "සිංහල යතුරුපුවරුව",
                "මිතුරා",
                "පරිගණක"
            )
        } else {
            listOf(
                "wdhqfndajka",
                "Y%S ,xld",
                "ñ;=rd",
                "mß.Kl",
                "fl%da"
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isUniToFm) "Unicode → FM (Legacy)" else "FM → Unicode",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isUniToFm) {
                                "Offline conversion with bundled FM font preview"
                            } else {
                                "Decode legacy FM text back into Sinhala Unicode"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(
                            onClick = onSwapDirection,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("swap_converter_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwapHoriz,
                                contentDescription = "Swap conversion direction",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Swap")
                        }
                        OutlinedButton(
                            onClick = onOpenDialog,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_converter_dialog_button")
                        ) {
                            Text("Popup")
                        }
                    }
                }

                OutlinedTextField(
                    value = unicodeInput,
                    onValueChange = onInputChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unicode_converter_input"),
                    textStyle = if (isUniToFm) {
                        TextStyle(fontSize = 16.sp)
                    } else {
                        TextStyle(fontFamily = fmFontFamily, fontSize = 18.sp)
                    },
                    placeholder = {
                        Text(
                            if (isUniToFm) {
                                stringResource(R.string.converter_hint)
                            } else {
                                "Paste legacy FM text (e.g., wdhqfndajka)…"
                            }
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp)
                )

                Text(
                    text = stringResource(R.string.quick_samples),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    samples.forEachIndexed { index, sample ->
                        FilterChip(
                            selected = unicodeInput == sample,
                            onClick = { onInputChange(sample) },
                            label = { Text(sample) },
                            modifier = Modifier.testTag("sample_chip_$index")
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUniToFm) {
                            stringResource(R.string.converter_output_label)
                        } else {
                            "Sinhala Unicode Output"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                    Icon(
                        imageVector = Icons.Outlined.SwapHoriz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(14.dp)
                ) {
                    Text(
                        text = when {
                            isUniToFm -> unicodeInput.ifEmpty { stringResource(R.string.converter_empty_output) }
                            else -> fmOutput.ifEmpty { stringResource(R.string.converter_empty_output) }
                        },
                        fontFamily = fmFontFamily,
                        fontSize = if (isUniToFm) 21.sp else 18.sp,
                        color = if (fmOutput.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.testTag("fm_converter_output")
                    )
                }

                if (isUniToFm && fmOutput.isNotEmpty()) {
                    Text(
                        text = "Raw ASCII: $fmOutput",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalButton(
                    onClick = {
                        if (fmOutput.isNotEmpty()) {
                            clipboardManager.setText(AnnotatedString(fmOutput))
                            onCopied(copiedMessage)
                        }
                    },
                    enabled = fmOutput.isNotEmpty(),
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("copy_fm_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (isUniToFm) stringResource(R.string.copy_fm) else "Copy Unicode Text"
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyMapSection(
    previewMode: PreviewKeyboardMode,
    inspectedKey: Pair<String, String>?,
    onModeSelected: (PreviewKeyboardMode) -> Unit,
    onKeyInspect: (String) -> Unit
) {
    val rows = when (previewMode) {
        PreviewKeyboardMode.NORMAL -> FmKeyboardLayouts.sinNormalRows
        PreviewKeyboardMode.SHIFT -> FmKeyboardLayouts.sinShiftRows
        PreviewKeyboardMode.SYMBOLS -> FmKeyboardLayouts.symbolRows
        PreviewKeyboardMode.SYMBOLS_SHIFT -> FmKeyboardLayouts.symbolShiftRows
        PreviewKeyboardMode.ENGLISH -> FmKeyboardLayouts.engRows
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.layout_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.layout_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modes = listOf(
                        PreviewKeyboardMode.NORMAL to stringResource(R.string.mode_normal),
                        PreviewKeyboardMode.SHIFT to stringResource(R.string.mode_shift),
                        PreviewKeyboardMode.SYMBOLS to stringResource(R.string.mode_symbols),
                        PreviewKeyboardMode.SYMBOLS_SHIFT to "?123 ↑",
                        PreviewKeyboardMode.ENGLISH to stringResource(R.string.mode_english)
                    )
                    modes.forEach { (mode, label) ->
                        FilterChip(
                            selected = previewMode == mode,
                            onClick = { onModeSelected(mode) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("mode_chip_${mode.name.lowercase()}")
                        )
                    }
                }

                if (inspectedKey != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Key: ${inspectedKey.first}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "FM: ${inspectedKey.second}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        // Visual dark keyboard preview matching FmSinhalaImeService
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF131820)
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row.forEach { key ->
                            val weight = when (key) {
                                "SPACE" -> 4.2f
                                "SHIFT", "BACK", "?123", "ABC", "ENTER", "LANG" -> 1.4f
                                else -> 1.0f
                            }
                            val isSpecial = key in setOf("SHIFT", "BACK", "?123", "ABC", "ENTER", "LANG")
                            val isShiftActive = previewMode == PreviewKeyboardMode.SHIFT ||
                                previewMode == PreviewKeyboardMode.SYMBOLS_SHIFT
                            val bgColor = when {
                                key == "SHIFT" && isShiftActive -> Color(0xFF2563EB)
                                key == "ENTER" -> Color(0xFF1D4ED8)
                                isSpecial -> Color(0xFF242C37)
                                else -> Color(0xFF323B48)
                            }
                            val display = when (key) {
                                "SHIFT" -> if (isShiftActive) "⬆" else "↑"
                                "BACK" -> "⌫"
                                "SPACE" -> when (previewMode) {
                                    PreviewKeyboardMode.ENGLISH -> "English"
                                    PreviewKeyboardMode.SYMBOLS,
                                    PreviewKeyboardMode.SYMBOLS_SHIFT -> "Space"
                                    else -> "සිංහල (FM)"
                                }
                                "ENTER" -> "↵"
                                "LANG" -> if (previewMode == PreviewKeyboardMode.ENGLISH) "En" else "සිං"
                                else -> key
                            }

                            val hint = when (previewMode) {
                                PreviewKeyboardMode.NORMAL -> FmKeyboardLayouts.SINHALA_LONG_PRESS_MAP[key]
                                    ?: if (key == ",") "," else null
                                PreviewKeyboardMode.SHIFT -> FmKeyboardLayouts.SINHALA_SHIFT_LONG_PRESS_MAP[key]
                                    ?: if (key == ",") "," else null
                                PreviewKeyboardMode.SYMBOLS,
                                PreviewKeyboardMode.SYMBOLS_SHIFT -> FmKeyboardLayouts.FM_SYMBOL_OUTPUT_HINTS[key]
                                else -> null
                            }
                            val signRes = FmKeyboardLayouts.SIGN_DRAWABLE_MAP[key]
                            val hintSignRes = hint?.let { FmKeyboardLayouts.SIGN_DRAWABLE_MAP[it] }

                            Box(
                                modifier = Modifier
                                    .weight(weight)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(bgColor)
                                    .clickable {
                                        if (key == "SHIFT") {
                                            when (previewMode) {
                                                PreviewKeyboardMode.SYMBOLS -> onModeSelected(PreviewKeyboardMode.SYMBOLS_SHIFT)
                                                PreviewKeyboardMode.SYMBOLS_SHIFT -> onModeSelected(PreviewKeyboardMode.SYMBOLS)
                                                PreviewKeyboardMode.NORMAL -> onModeSelected(PreviewKeyboardMode.SHIFT)
                                                PreviewKeyboardMode.SHIFT -> onModeSelected(PreviewKeyboardMode.NORMAL)
                                                else -> onKeyInspect(key)
                                            }
                                        } else {
                                            onKeyInspect(hint ?: key)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (signRes != null) {
                                    Icon(
                                        painter = painterResource(id = signRes),
                                        contentDescription = key,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = display,
                                        color = Color.White,
                                        fontSize = if (key == "SPACE") 13.sp else 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = if (hint != null &&
                                            (previewMode == PreviewKeyboardMode.SYMBOLS || previewMode == PreviewKeyboardMode.SYMBOLS_SHIFT)
                                        ) {
                                            Modifier.padding(top = if (key == ",") 3.dp else 6.dp)
                                        } else {
                                            Modifier
                                        }
                                    )
                                }
                                if (hint != null) {
                                    if (hintSignRes != null) {
                                        Icon(
                                            painter = painterResource(id = hintSignRes),
                                            contentDescription = hint,
                                            tint = Color(0xFFCBD5E1),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 2.dp, end = 2.dp)
                                                .size(10.dp)
                                        )
                                    } else {
                                        Text(
                                            text = hint,
                                            color = Color(0xFFCBD5E1),
                                            fontSize = if (hint.length > 1) 7.sp else 8.5.sp,
                                            maxLines = 1,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 1.dp, end = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
