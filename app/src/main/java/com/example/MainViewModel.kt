package com.example

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.ViewModel
import com.example.fmsinhalakeyboard.FmConverter
import com.example.fmsinhalakeyboard.FmSinhalaImeService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class CompanionTab {
    SETUP,
    CONVERTER,
    KEYMAP
}

enum class PreviewKeyboardMode {
    NORMAL,
    SHIFT,
    SYMBOLS,
    SYMBOLS_SHIFT,
    ENGLISH
}

data class MainUiState(
    val selectedTab: CompanionTab = CompanionTab.SETUP,
    val isKeyboardEnabled: Boolean = false,
    val isKeyboardSelected: Boolean = false,
    val testPadText: String = "",
    val converterDirection: FmConverter.Direction = FmConverter.Direction.UNICODE_TO_FM,
    val unicodeInput: String = "ආයුබෝවන් ශ්‍රී ලංකා",
    val fmOutput: String = FmConverter.convert("ආයුබෝවන් ශ්‍රී ලංකා", FmConverter.Direction.UNICODE_TO_FM),
    val previewMode: PreviewKeyboardMode = PreviewKeyboardMode.NORMAL,
    val inspectedKey: Pair<String, String>? = "ක" to FmConverter.convertUniToFm("ක")
)

class MainViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    fun refreshImeStatus(context: Context) {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val imeComponent = ComponentName(context, FmSinhalaImeService::class.java)
        val expectedId = imeComponent.flattenToShortString()
        val expectedFullId = imeComponent.flattenToString()

        val isEnabled = imm?.enabledInputMethodList?.any { info ->
            info.id == expectedId || info.id == expectedFullId ||
                info.component == imeComponent
        } == true

        val defaultIme = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        )
        val isSelected = defaultIme == expectedId || defaultIme == expectedFullId

        _uiState.update {
            it.copy(
                isKeyboardEnabled = isEnabled,
                isKeyboardSelected = isSelected
            )
        }
    }

    fun selectTab(tab: CompanionTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun updateTestPadText(value: String) {
        _uiState.update { it.copy(testPadText = value) }
    }

    fun updateUnicodeInput(value: String) {
        _uiState.update { state ->
            state.copy(
                unicodeInput = value,
                fmOutput = FmConverter.convert(value, state.converterDirection)
            )
        }
    }

    fun swapConverterDirection() {
        _uiState.update { state ->
            val nextDir = if (state.converterDirection == FmConverter.Direction.UNICODE_TO_FM) {
                FmConverter.Direction.FM_TO_UNICODE
            } else {
                FmConverter.Direction.UNICODE_TO_FM
            }
            val nextInput = state.fmOutput
            state.copy(
                converterDirection = nextDir,
                unicodeInput = nextInput,
                fmOutput = FmConverter.convert(nextInput, nextDir)
            )
        }
    }

    fun selectPreviewMode(mode: PreviewKeyboardMode) {
        _uiState.update { it.copy(previewMode = mode) }
    }

    fun inspectKey(keyLabel: String) {
        val mapped = when (keyLabel) {
            "SHIFT" -> "Toggle Shift"
            "BACK" -> "Backspace"
            "?123" -> "Symbols Layout"
            "ABC" -> "English QWERTY"
            "LANG" -> "Switch Sinhala / English"
            "SPACE" -> "Space (' ')"
            "ENTER" -> "New Line (\\n)"
            else -> FmConverter.convertUniToFm(keyLabel).ifEmpty { keyLabel }
        }
        _uiState.update { it.copy(inspectedKey = keyLabel to mapped) }
    }
}
