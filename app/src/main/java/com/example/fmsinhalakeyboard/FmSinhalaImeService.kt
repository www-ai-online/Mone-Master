package com.example.fmsinhalakeyboard

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.FmConverterActivity
import com.example.MainActivity
import com.example.R
import com.example.ThemesActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class FmSinhalaImeService : InputMethodService() {

    private enum class Mode { SINHALA, ENGLISH, SYMBOLS }

    private enum class PanelKey {
        SIN_NORMAL,
        SIN_SHIFT,
        ENG_NORMAL,
        ENG_SHIFT,
        ENG_CAPS,
        SYMBOLS,
        SYMBOLS_SHIFT
    }

    private var currentMode = Mode.SINHALA
    private var lastLanguageMode = Mode.SINHALA
    private var isShift = false
    private var isCapsLock = false
    private var shiftTapCount = 0
    private var lastShiftTapTimeMs = 0L
    private var isFmMode = true
    private var isEmojiView = false
    private var isGifView = false
    private var isClipboardView = false
    private var isTopBarDrawerOpen = false
    private var isVoiceListening = false
    private var selectedEmojiCategoryIndex = 0
    private var selectedGifCategoryIndex = 0
    private var emojiFilterKeyword: String = ""

    private var appliedTheme = AppliedKeyboardTheme()
    private var themeSpec = KeyboardThemeRepository.getThemeById(AppliedKeyboardTheme.DEFAULT_THEME_ID)
    private var topBarTheme = TopBarThemeManager.themes.first()
    private var topBarStyle = TopBarStyle()

    private val composer = SinhalaComposer()
    private val loadedEmojis = mutableListOf<String>()

    private var currentEnterAction: EnterActionType = EnterActionType.NEWLINE

    private data class EnterKeySlot(
        val keyFrame: FrameLayout,
        val iconView: ImageView,
        val labelView: TextView,
        val textColor: Int
    )

    private lateinit var rootContainer: LinearLayout
    private lateinit var topBarContainer: LinearLayout
    private lateinit var topBarIconsContainer: LinearLayout
    private lateinit var suggestionBarContainer: LinearLayout
    private var suggestionController: TypingSuggestionController? = null
    private lateinit var bodyContainer: FrameLayout
    private lateinit var actionStripContainer: LinearLayout
    private lateinit var settingsTouchContainer: FrameLayout
    private lateinit var settingsIconView: ImageView
    private lateinit var settingsBg: GradientDrawable
    private lateinit var langBadge: TextView
    private lateinit var langBadgeBg: GradientDrawable
    private lateinit var convertTouchContainer: FrameLayout
    private lateinit var convertIconView: ImageView
    private lateinit var infoTouchContainer: FrameLayout
    private lateinit var infoIconView: ImageView
    private lateinit var emojiToggleButton: FrameLayout
    private lateinit var emojiIconView: ImageView
    private lateinit var emojiToggleBg: GradientDrawable
    private lateinit var emojiActiveIndicator: View
    private lateinit var clipToggleButton: FrameLayout
    private lateinit var clipIconView: ImageView
    private lateinit var clipToggleBg: GradientDrawable
    private lateinit var clipActiveIndicator: View
    private lateinit var gifToggleButton: FrameLayout
    private lateinit var gifToggleLabel: TextView
    private lateinit var gifToggleBg: GradientDrawable
    private lateinit var gifActiveIndicator: View
    private lateinit var micTouchContainer: FrameLayout
    private lateinit var micPulseRing: View
    private lateinit var micIconView: ImageView
    private lateinit var micBg: GradientDrawable
    private lateinit var dotTouchContainer: FrameLayout
    private lateinit var dotBg: GradientDrawable

    private var micPulseAnimator: ObjectAnimator? = null
    private var lastRmsPulseMs = 0L

    private val cachedPanels = mutableMapOf<PanelKey, LinearLayout>()
    private val spaceLabelsByPanel = mutableMapOf<PanelKey, TextView>()
    private val enterKeySlotsByPanel = mutableMapOf<PanelKey, EnterKeySlot>()
    private var emojiPanelView: LinearLayout? = null
    private var gifPanelView: LinearLayout? = null
    private var clipboardPanelView: LinearLayout? = null
    private var bottomInsetPx = 0

    private val gifScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val gifPreviewSemaphore = Semaphore(3)
    private val gifOnlineUrlsByCategory = mutableMapOf<String, List<String>>()
    private val gifFetchedCategories = mutableSetOf<String>()
    private var gifStatusText: String? = null
    private var gifBusyItemId: String? = null
    private var gifPanelGeneration = 0

    private lateinit var prefs: SharedPreferences
    private lateinit var topBarPrefs: SharedPreferences
    private lateinit var topBarStylePrefs: SharedPreferences
    private lateinit var clipboardManager: ClipboardManager
    private lateinit var clipStore: ClipboardClipManager
    private lateinit var voiceController: VoiceDictationController
    private var lastIgnoredClipText: String? = null

    private val prefChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (
            key == KeyboardThemeRepository.KEY_THEME_ID ||
            key == KeyboardThemeRepository.KEY_BORDER_ENABLED ||
            key == KeyboardThemeRepository.KEY_BORDER_SHAPE ||
            key == KeyboardThemeRepository.KEY_SIZE_SCALE ||
            key == KeyboardThemeRepository.KEY_SPACING_DP
        ) {
            uiHandler.post {
                reloadThemeAndRebuildUi()
            }
        }
    }

    private val topBarPrefChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == TopBarThemeManager.KEY_TOP_BAR_THEME) {
            uiHandler.post {
                topBarTheme = TopBarThemeManager.getSelectedTheme(this@FmSinhalaImeService)
                if (::rootContainer.isInitialized) {
                    updateTopBarState()
                }
            }
        }
    }

    private val topBarStyleChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        uiHandler.post {
            val prevKeyColor = topBarStyle.keyTextColor
            val prevUseKeyColor = topBarStyle.useCustomKeyTextColor
            topBarStyle = TopBarStyleManager.getStyle(this@FmSinhalaImeService)
            if (::rootContainer.isInitialized) {
                if (prevKeyColor != topBarStyle.keyTextColor || prevUseKeyColor != topBarStyle.useCustomKeyTextColor) {
                    reloadThemeAndRebuildUi()
                } else {
                    updateTopBarState()
                }
            }
        }
    }

    private val primaryClipListener = ClipboardManager.OnPrimaryClipChangedListener {
        syncFromSystemClipboard(forceIfChanged = true)
        if (isClipboardView && ::bodyContainer.isInitialized) {
            uiHandler.post {
                if (isClipboardView && ::bodyContainer.isInitialized) {
                    showOrRebuildClipboardPanel()
                }
            }
        }
    }

    private val uiHandler = Handler(Looper.getMainLooper())
    private var activeLongPressRunnable: Runnable? = null

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences(KeyboardThemeRepository.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(prefChangeListener)
        topBarPrefs = getSharedPreferences(TopBarThemeManager.PREFS_NAME, Context.MODE_PRIVATE)
        topBarPrefs.registerOnSharedPreferenceChangeListener(topBarPrefChangeListener)
        topBarStylePrefs = getSharedPreferences(TopBarStyleManager.PREFS_NAME, Context.MODE_PRIVATE)
        topBarStylePrefs.registerOnSharedPreferenceChangeListener(topBarStyleChangeListener)
        loadCurrentThemeState()
        loadSavedEmojis()
        WordSuggestionEngine.ensureLoaded(this)

        clipStore = ClipboardClipManager(SharedPreferencesClipStorage(this))
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboardManager.addPrimaryClipChangedListener(primaryClipListener)
        syncFromSystemClipboard(forceIfChanged = false)

        voiceController = VoiceDictationController(
            context = this,
            inputConnectionProvider = { currentInputConnection },
            isFmOutputActive = { currentMode == Mode.SINHALA && isFmMode },
            languageTagProvider = { if (currentMode == Mode.SINHALA) "si-LK" else "en-US" },
            onListeningStateChanged = { listening ->
                uiHandler.post {
                    isVoiceListening = listening
                    if (::rootContainer.isInitialized) {
                        updateTopBarState()
                    }
                }
            },
            onRmsChanged = { rmsdB ->
                uiHandler.post {
                    if (isVoiceListening && ::micPulseRing.isInitialized) {
                        applyRmsVisualLevel(rmsdB)
                    }
                }
            },
            onStatusMessage = { msg ->
                uiHandler.post {
                    Toast.makeText(this@FmSinhalaImeService, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    override fun onCreateInputView(): View {
        val horizPad = dp(6)
        val topPad = dp(6)
        val baseBottomPad = dp(10)

        loadCurrentThemeState()

        rootContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = KeyboardThemeRepository.buildRootBackgroundDrawable(themeSpec)
            setPadding(horizPad, topPad, horizPad, baseBottomPad + bottomInsetPx)
        }

        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { view, insets ->
            val navBarInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            bottomInsetPx = navBarInsets.bottom
            view.setPadding(horizPad, topPad, horizPad, baseBottomPad + bottomInsetPx)
            insets
        }

        rootContainer.addView(createTopBar())

        bodyContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        rootContainer.addView(bodyContainer)

        cachedPanels.clear()
        spaceLabelsByPanel.clear()
        enterKeySlotsByPanel.clear()
        emojiPanelView = null
        gifPanelView = null
        clipboardPanelView = null
        getOrBuildPanel(PanelKey.SIN_NORMAL)
        getOrBuildPanel(PanelKey.SIN_SHIFT)

        syncUiVisibility()
        return rootContainer
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        currentEnterAction = EnterActionResolver.resolve(attribute)
        if (::rootContainer.isInitialized) {
            refreshEnterKeys()
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        cancelPendingLongPress()
        composer.reset()
        syncFromSystemClipboard(forceIfChanged = false)
        currentEnterAction = EnterActionResolver.resolve(info)

        val prevTheme = appliedTheme
        val prevStyle = topBarStyle
        loadCurrentThemeState()
        if (::rootContainer.isInitialized) {
            isShift = false
            isCapsLock = false
            shiftTapCount = 0
            isEmojiView = false
            isGifView = false
            isClipboardView = false
            isTopBarDrawerOpen = false
            if (::actionStripContainer.isInitialized) {
                actionStripContainer.animate().cancel()
                actionStripContainer.visibility = View.GONE
                actionStripContainer.alpha = 1f
                actionStripContainer.translationX = 0f
            }
            if (
                prevTheme != appliedTheme ||
                prevStyle.keyTextColor != topBarStyle.keyTextColor ||
                prevStyle.useCustomKeyTextColor != topBarStyle.useCustomKeyTextColor
            ) {
                reloadThemeAndRebuildUi()
            } else {
                refreshEnterKeys()
                syncUiVisibility()
            }
            suggestionController?.onStartInput() ?: hideSuggestions()
        }
    }

    override fun onFinishInput() {
        super.onFinishInput()
        if (::voiceController.isInitialized && voiceController.isListening) {
            voiceController.stop()
        }
        isVoiceListening = false
        stopMicPulseAnimation()
        uiHandler.removeCallbacksAndMessages(null)
        activeLongPressRunnable = null
        composer.reset()
        hideSuggestions()
    }

    override fun onDestroy() {
        gifScope.cancel()
        stopMicPulseAnimation()
        uiHandler.removeCallbacksAndMessages(null)
        activeLongPressRunnable = null
        if (::voiceController.isInitialized) {
            voiceController.destroy()
        }
        if (::prefs.isInitialized) {
            prefs.unregisterOnSharedPreferenceChangeListener(prefChangeListener)
        }
        if (::topBarPrefs.isInitialized) {
            topBarPrefs.unregisterOnSharedPreferenceChangeListener(topBarPrefChangeListener)
        }
        if (::topBarStylePrefs.isInitialized) {
            topBarStylePrefs.unregisterOnSharedPreferenceChangeListener(topBarStyleChangeListener)
        }
        if (::clipboardManager.isInitialized) {
            clipboardManager.removePrimaryClipChangedListener(primaryClipListener)
        }
        super.onDestroy()
    }

    private fun loadCurrentThemeState() {
        appliedTheme = KeyboardThemeRepository.loadApplied(this)
        themeSpec = KeyboardThemeRepository.getThemeById(appliedTheme.themeId)
        topBarTheme = TopBarThemeManager.getSelectedTheme(this)
        topBarStyle = TopBarStyleManager.getStyle(this)
    }

    private fun reloadThemeAndRebuildUi() {
        loadCurrentThemeState()
        if (!::rootContainer.isInitialized || !::bodyContainer.isInitialized) return
        rootContainer.background = KeyboardThemeRepository.buildRootBackgroundDrawable(themeSpec)
        cachedPanels.clear()
        spaceLabelsByPanel.clear()
        enterKeySlotsByPanel.clear()
        emojiPanelView = null
        gifPanelView = null
        clipboardPanelView = null
        bodyContainer.removeAllViews()
        hideSuggestions()
        syncUiVisibility()
    }

    private fun cancelPendingLongPress() {
        activeLongPressRunnable?.let { uiHandler.removeCallbacks(it) }
        activeLongPressRunnable = null
    }

    private fun createTopBar(): View {
        // 10-column alignment grid matching the 10 number keys below:
        // Columns 1..8 (weight 8f): Settings Gear + Lang + Convert + Emoji + Clipboard
        // Column 9 (weight 1f): Microphone directly above "9" key
        // Column 10 (weight 1f): Green/Grey FM/Unicode dot directly above "0" key
        topBarContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(42)
            ).apply {
                bottomMargin = dp(4)
            }
            setPadding(dp(4), dp(2), dp(4), dp(2))
        }

        topBarIconsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }
        topBarContainer.addView(topBarIconsContainer)

        suggestionBarContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }
        topBarContainer.addView(suggestionBarContainer)

        val leftGroup = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                8f
            )
            setPadding(dp(2), 0, dp(2), 0)
        }

        // Far-left Lanka Type Logo toggle drawer button
        val logoBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(6).toFloat()
            setColor(Color.TRANSPARENT)
        }
        val logoTouchContainer = FrameLayout(this).apply {
            isClickable = true
            isFocusable = true
            contentDescription = "Lanka Type Menu"
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                marginEnd = dp(2)
            }
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                logoBg,
                null
            )
            setOnClickListener {
                cancelPendingLongPress()
                actionStripContainer.animate().cancel()
                isTopBarDrawerOpen = !isTopBarDrawerOpen
                if (isTopBarDrawerOpen) {
                    actionStripContainer.visibility = View.VISIBLE
                    actionStripContainer.alpha = 0f
                    actionStripContainer.translationX = -dp(14).toFloat()
                    actionStripContainer.animate()
                        .alpha(1f)
                        .translationX(0f)
                        .setDuration(180L)
                        .start()
                } else {
                    actionStripContainer.animate()
                        .alpha(0f)
                        .translationX(-dp(14).toFloat())
                        .setDuration(150L)
                        .withEndAction {
                            if (!isTopBarDrawerOpen) {
                                actionStripContainer.visibility = View.GONE
                                actionStripContainer.alpha = 1f
                                actionStripContainer.translationX = 0f
                            }
                        }
                        .start()
                }
            }
        }
        val logoImageView = ImageView(this).apply {
            setImageResource(R.drawable.ic_lanka_type_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            isClickable = false
            isFocusable = false
            layoutParams = FrameLayout.LayoutParams(dp(23), dp(23), Gravity.CENTER)
        }
        logoTouchContainer.addView(logoImageView)
        leftGroup.addView(logoTouchContainer)

        // Slide/expand action strip container (icons only, NO "Lanka Type" text)
        actionStripContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            ).apply {
                marginEnd = dp(2)
            }
        }

        // Convert button inside action strip -> opens FmConverterActivity (first revealed icon)
        val convertBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(6).toFloat()
            setColor(Color.TRANSPARENT)
        }
        convertTouchContainer = FrameLayout(this).apply {
            isClickable = true
            isFocusable = true
            contentDescription = "Unicode FM Converter"
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                marginEnd = dp(2)
            }
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                convertBg,
                null
            )
            setOnClickListener {
                cancelPendingLongPress()
                stopVoiceIfActive()
                composer.reset()
                val intent = Intent(this@FmSinhalaImeService, FmConverterActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            }
        }
        convertIconView = ImageView(this).apply {
            setImageResource(R.drawable.ic_convert)
            scaleType = ImageView.ScaleType.FIT_CENTER
            isClickable = false
            isFocusable = false
            layoutParams = FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER)
        }
        convertTouchContainer.addView(convertIconView)
        actionStripContainer.addView(convertTouchContainer)

        // Settings (gear) button inside action strip -> opens ThemesActivity
        settingsBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(6).toFloat()
            setColor(Color.TRANSPARENT)
        }
        settingsTouchContainer = FrameLayout(this).apply {
            isClickable = true
            isFocusable = true
            contentDescription = "Themes Settings"
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                marginEnd = dp(2)
            }
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                settingsBg,
                null
            )
            setOnClickListener {
                cancelPendingLongPress()
                if (::voiceController.isInitialized && voiceController.isListening) {
                    voiceController.stop()
                }
                val intent = Intent(this@FmSinhalaImeService, ThemesActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            }
        }
        settingsIconView = ImageView(this).apply {
            setImageResource(R.drawable.ic_settings)
            scaleType = ImageView.ScaleType.FIT_CENTER
            isClickable = false
            isFocusable = false
            layoutParams = FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER)
        }
        settingsTouchContainer.addView(settingsIconView)
        actionStripContainer.addView(settingsTouchContainer)

        // Info & Guide button inside action strip -> opens LankaTypeInfoDialog
        val infoBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(6).toFloat()
            setColor(Color.TRANSPARENT)
        }
        infoTouchContainer = FrameLayout(this).apply {
            isClickable = true
            isFocusable = true
            contentDescription = "Lanka Type Info and Guide"
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                marginEnd = dp(2)
            }
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                infoBg,
                null
            )
            setOnClickListener {
                cancelPendingLongPress()
                stopVoiceIfActive()
                val token = window?.window?.decorView?.windowToken ?: rootContainer.windowToken
                LankaTypeInfoDialog.show(
                    context = this@FmSinhalaImeService,
                    windowToken = token
                )
            }
        }
        infoIconView = ImageView(this).apply {
            setImageResource(R.drawable.ic_info)
            scaleType = ImageView.ScaleType.FIT_CENTER
            isClickable = false
            isFocusable = false
            layoutParams = FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER)
        }
        infoTouchContainer.addView(infoIconView)
        actionStripContainer.addView(infoTouchContainer)

        leftGroup.addView(actionStripContainer)

        langBadgeBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(6).toFloat()
            setColor(Color.TRANSPARENT)
        }
        langBadge = TextView(this).apply {
            text = "සිං"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                langBadgeBg,
                null
            )
            setOnClickListener {
                cancelPendingLongPress()
                stopVoiceIfActive()
                composer.reset()
                isShift = false
                isCapsLock = false
                shiftTapCount = 0
                isEmojiView = false
                isGifView = false
                isClipboardView = false
                isTopBarDrawerOpen = false
                if (::actionStripContainer.isInitialized) {
                    actionStripContainer.visibility = View.GONE
                }
                currentMode = if (currentMode == Mode.SINHALA) Mode.ENGLISH else Mode.SINHALA
                lastLanguageMode = currentMode
                syncUiVisibility()
            }
        }
        leftGroup.addView(langBadge)


        emojiToggleBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(6).toFloat()
            setColor(Color.TRANSPARENT)
        }
        val emojiSlot = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(34)).apply {
                marginStart = dp(4)
            }
        }
        emojiToggleButton = FrameLayout(this).apply {
            isClickable = true
            isFocusable = true
            contentDescription = "Emoji picker"
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                emojiToggleBg,
                null
            )
            setOnClickListener {
                cancelPendingLongPress()
                composer.reset()
                shiftTapCount = 0
                isEmojiView = !isEmojiView
                isGifView = false
                isClipboardView = false
                syncUiVisibility()
            }
        }
        emojiIconView = ImageView(this).apply {
            setImageResource(R.drawable.ic_emoji)
            scaleType = ImageView.ScaleType.FIT_CENTER
            isClickable = false
            isFocusable = false
            layoutParams = FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER)
        }
        emojiToggleButton.addView(emojiIconView)
        emojiActiveIndicator = View(this).apply {
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(dp(18), dp(2), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        }
        emojiSlot.addView(emojiToggleButton)
        emojiSlot.addView(emojiActiveIndicator)
        leftGroup.addView(emojiSlot)

        clipToggleBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(6).toFloat()
            setColor(Color.TRANSPARENT)
        }
        val clipSlot = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(34)).apply {
                marginStart = dp(4)
            }
        }
        clipToggleButton = FrameLayout(this).apply {
            isClickable = true
            isFocusable = true
            contentDescription = "Clipboard clips"
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                clipToggleBg,
                null
            )
            setOnClickListener {
                cancelPendingLongPress()
                composer.reset()
                shiftTapCount = 0
                isClipboardView = !isClipboardView
                isEmojiView = false
                isGifView = false
                if (isClipboardView) {
                    syncFromSystemClipboard(forceIfChanged = false)
                }
                syncUiVisibility()
            }
        }
        clipIconView = ImageView(this).apply {
            setImageResource(R.drawable.ic_clipboard)
            scaleType = ImageView.ScaleType.FIT_CENTER
            isClickable = false
            isFocusable = false
            layoutParams = FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER)
        }
        clipToggleButton.addView(clipIconView)
        clipActiveIndicator = View(this).apply {
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(dp(18), dp(2), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        }
        clipSlot.addView(clipToggleButton)
        clipSlot.addView(clipActiveIndicator)
        leftGroup.addView(clipSlot)

        gifToggleBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(6).toFloat()
            setColor(Color.TRANSPARENT)
        }
        val gifSlot = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(34)).apply {
                marginStart = dp(2)
            }
        }
        gifToggleButton = FrameLayout(this).apply {
            isClickable = true
            isFocusable = true
            contentDescription = "GIF picker"
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                gifToggleBg,
                null
            )
            setOnClickListener {
                cancelPendingLongPress()
                composer.reset()
                shiftTapCount = 0
                isGifView = !isGifView
                isEmojiView = false
                isClipboardView = false
                syncUiVisibility()
            }
        }
        gifToggleLabel = TextView(this).apply {
            text = "GIF"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            isClickable = false
            isFocusable = false
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        gifToggleButton.addView(gifToggleLabel)
        gifActiveIndicator = View(this).apply {
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(dp(20), dp(2), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        }
        gifSlot.addView(gifToggleButton)
        gifSlot.addView(gifActiveIndicator)
        leftGroup.addView(gifSlot)
        topBarIconsContainer.addView(leftGroup)

        // Mic button aligned strictly ABOVE the "9" key (column 9 of 10)
        micBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(8).toFloat()
            setColor(Color.TRANSPARENT)
        }
        micTouchContainer = FrameLayout(this).apply {
            isClickable = true
            isFocusable = true
            clipChildren = false
            contentDescription = "Voice typing"
            layoutParams = LinearLayout.LayoutParams(
                0,
                dp(32),
                1f
            ).apply {
                marginStart = dp(1)
                marginEnd = dp(1)
            }
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                micBg,
                null
            )
            setOnClickListener {
                cancelPendingLongPress()
                composer.reset()
                onMicButtonPressed()
            }
        }
        micPulseRing = View(this).apply {
            visibility = View.GONE
            isClickable = false
            isFocusable = false
            layoutParams = FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#38EF4444"))
                setStroke(dp(1.5f), Color.parseColor("#EF4444"))
            }
        }
        micIconView = ImageView(this).apply {
            setImageResource(R.drawable.ic_mic)
            scaleType = ImageView.ScaleType.FIT_CENTER
            isClickable = false
            isFocusable = false
            layoutParams = FrameLayout.LayoutParams(dp(19), dp(19), Gravity.CENTER)
        }
        micTouchContainer.addView(micPulseRing)
        micTouchContainer.addView(micIconView)
        topBarIconsContainer.addView(micTouchContainer)

        // Clickable circular dot indicator aligned above "0" key:
        // GREEN = FM mode (OfficeSuite), GREY = Unicode mode (Gmail / WhatsApp)
        dotBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
        }
        dotTouchContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                0,
                dp(34),
                1f
            )
            isClickable = true
            isFocusable = true
            val rippleBg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(8).toFloat()
                setColor(Color.TRANSPARENT)
            }
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#33FFFFFF")),
                rippleBg,
                null
            )
            setOnClickListener {
                cancelPendingLongPress()
                composer.reset()
                isFmMode = !isFmMode
                rebuildKeyPanelsPreservingOverlay()
                updateTopBarState()
                refreshSpaceLabels()
                hideSuggestions()
                if (isEmojiView) showOrRebuildEmojiPanel()
                if (isGifView) showOrRebuildGifPanel()
                if (isClipboardView) showOrRebuildClipboardPanel()
            }
        }

        val dotView = View(this).apply {
            val sizePx = dp(14)
            layoutParams = FrameLayout.LayoutParams(sizePx, sizePx, Gravity.CENTER)
            background = dotBg
        }
        dotTouchContainer.addView(dotView)
        topBarIconsContainer.addView(dotTouchContainer)

        suggestionController = TypingSuggestionController(
            context = this,
            topBarIconsView = topBarIconsContainer,
            suggestionContainer = suggestionBarContainer,
            inputConnectionProvider = { currentInputConnection },
            isFmOutputActive = { currentMode == Mode.SINHALA && isFmMode },
            styleProvider = {
                val textColor = if (topBarStyle.useCustomBgColor) topBarStyle.iconTint else topBarTheme.iconTint
                val dividerColor = Color.argb(
                    85,
                    Color.red(textColor),
                    Color.green(textColor),
                    Color.blue(textColor)
                )
                textColor to dividerColor
            },
            onAfterSuggestionCommitted = {
                stopVoiceIfActive()
                composer.reset()
                if (isShift && !isCapsLock) {
                    isShift = false
                    syncUiVisibility()
                }
            }
        )

        updateTopBarState()
        return topBarContainer
    }

    private fun onMicButtonPressed() {
        if (voiceController.isListening) {
            voiceController.stop()
            return
        }

        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!granted) {
            Toast.makeText(
                this,
                "Please allow Microphone permission for voice typing",
                Toast.LENGTH_SHORT
            ).show()
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(MainActivity.EXTRA_REQUEST_MIC_PERMISSION, true)
            }
            startActivity(intent)
            return
        }

        voiceController.start()
    }

    private fun stopVoiceIfActive() {
        if (::voiceController.isInitialized && voiceController.isListening) {
            voiceController.stop()
        }
    }

    private fun resolveSpaceLabel(mode: Mode): String = when (mode) {
        Mode.SINHALA -> if (isFmMode) "සිංහල (FM)" else "සිංහල"
        Mode.ENGLISH -> "English"
        Mode.SYMBOLS -> "Space"
    }

    private fun refreshSpaceLabels() {
        spaceLabelsByPanel[PanelKey.SIN_NORMAL]?.text = resolveSpaceLabel(Mode.SINHALA)
        spaceLabelsByPanel[PanelKey.SIN_SHIFT]?.text = resolveSpaceLabel(Mode.SINHALA)
        spaceLabelsByPanel[PanelKey.ENG_NORMAL]?.text = resolveSpaceLabel(Mode.ENGLISH)
        spaceLabelsByPanel[PanelKey.ENG_SHIFT]?.text = resolveSpaceLabel(Mode.ENGLISH)
        spaceLabelsByPanel[PanelKey.ENG_CAPS]?.text = resolveSpaceLabel(Mode.ENGLISH)
        spaceLabelsByPanel[PanelKey.SYMBOLS]?.text = resolveSpaceLabel(Mode.SYMBOLS)
        spaceLabelsByPanel[PanelKey.SYMBOLS_SHIFT]?.text = resolveSpaceLabel(Mode.SYMBOLS)
    }

    private fun updateTopBarState() {
        // Apply independent TopBarStyle / TopBarTheme background, border, icon tint, and right-side dot color
        val iconTint = if (topBarStyle.useCustomBgColor) topBarStyle.iconTint else topBarTheme.iconTint
        val bgDrawable = if (topBarStyle.useCustomBgColor) {
            topBarStyle.copy(borderWidthPx = dp(1.5f)).toTopBarDrawable(cornerRadiusPx = dp(8).toFloat())
        } else {
            topBarTheme.toBackgroundDrawable().also { d ->
                if (d is GradientDrawable) {
                    d.cornerRadius = dp(8).toFloat()
                    if (topBarStyle.borderEnabled) {
                        d.setStroke(dp(1.5f), topBarStyle.borderColor)
                    }
                }
            }
        }
        topBarContainer.background = bgDrawable

        settingsBg.setColor(Color.TRANSPARENT)
        settingsIconView.setColorFilter(iconTint)

        langBadge.text = when (currentMode) {
            Mode.SINHALA -> "සිං"
            Mode.ENGLISH -> "En"
            Mode.SYMBOLS -> "?123"
        }
        langBadge.setTextColor(iconTint)
        langBadgeBg.setColor(Color.TRANSPARENT)

        convertIconView.setColorFilter(iconTint)
        infoIconView.setColorFilter(iconTint)

        emojiToggleBg.setColor(Color.TRANSPARENT)
        emojiIconView.setColorFilter(if (isEmojiView) themeSpec.accentColor else iconTint)
        emojiActiveIndicator.visibility = if (isEmojiView) View.VISIBLE else View.GONE
        emojiActiveIndicator.setBackgroundColor(themeSpec.accentColor)

        clipToggleBg.setColor(Color.TRANSPARENT)
        clipIconView.setColorFilter(if (isClipboardView) themeSpec.accentColor else iconTint)
        clipActiveIndicator.visibility = if (isClipboardView) View.VISIBLE else View.GONE
        clipActiveIndicator.setBackgroundColor(themeSpec.accentColor)

        if (::gifToggleLabel.isInitialized) {
            gifToggleBg.setColor(Color.TRANSPARENT)
            gifToggleLabel.setTextColor(if (isGifView) themeSpec.accentColor else iconTint)
            gifActiveIndicator.visibility = if (isGifView) View.VISIBLE else View.GONE
            gifActiveIndicator.setBackgroundColor(themeSpec.accentColor)
        }

        // Pulsing listening indicator around the Mic icon (no "REC" text)
        micBg.setColor(Color.TRANSPARENT)
        micBg.setStroke(0, Color.TRANSPARENT)
        if (isVoiceListening) {
            micIconView.setColorFilter(Color.parseColor("#EF4444"))
            micTouchContainer.contentDescription = "Listening (tap to stop)"
            startMicPulseAnimation()
        } else {
            stopMicPulseAnimation()
            micIconView.setColorFilter(iconTint)
            micTouchContainer.contentDescription = "Voice typing"
        }

        dotTouchContainer.contentDescription = if (isFmMode) "FM Mode On" else "Unicode Mode On"
        if (topBarStyle.useCustomRightDotColor) {
            val dotColor = topBarStyle.rightDotColor
            if (isFmMode) {
                dotBg.setColor(dotColor)
                dotBg.setStroke(dp(1), Color.argb(180, 255, 255, 255))
            } else {
                dotBg.setColor(
                    Color.argb(
                        75,
                        Color.red(dotColor),
                        Color.green(dotColor),
                        Color.blue(dotColor)
                    )
                )
                dotBg.setStroke(dp(1.5f), dotColor)
            }
        } else {
            if (isFmMode) {
                dotBg.setColor(Color.parseColor("#22C55E"))
                dotBg.setStroke(dp(1), Color.parseColor("#86EFAC"))
            } else {
                dotBg.setColor(Color.parseColor("#6B7280"))
                dotBg.setStroke(dp(1), Color.parseColor("#9CA3AF"))
            }
        }
    }

    private fun startMicPulseAnimation() {
        if (!::micPulseRing.isInitialized) return
        micPulseRing.visibility = View.VISIBLE
        if (micPulseAnimator?.isRunning == true) return
        micPulseRing.scaleX = 0.95f
        micPulseRing.scaleY = 0.95f
        micPulseRing.alpha = 0.9f
        micPulseAnimator = ObjectAnimator.ofPropertyValuesHolder(
            micPulseRing,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 0.95f, 1.32f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.95f, 1.32f),
            PropertyValuesHolder.ofFloat(View.ALPHA, 0.95f, 0.35f)
        ).apply {
            duration = 750L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
    }

    private fun stopMicPulseAnimation() {
        micPulseAnimator?.cancel()
        micPulseAnimator = null
        if (::micPulseRing.isInitialized) {
            micPulseRing.visibility = View.GONE
            micPulseRing.scaleX = 1f
            micPulseRing.scaleY = 1f
            micPulseRing.alpha = 1f
        }
        if (::micIconView.isInitialized) {
            micIconView.scaleX = 1f
            micIconView.scaleY = 1f
        }
    }

    private fun applyRmsVisualLevel(rmsdB: Float) {
        val now = System.currentTimeMillis()
        if (now - lastRmsPulseMs < 50L) return
        lastRmsPulseMs = now
        val level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
        val iconScale = 1.0f + level * 0.22f
        val ringScale = 1.02f + level * 0.55f
        micIconView.animate()
            .scaleX(iconScale)
            .scaleY(iconScale)
            .setDuration(75L)
            .start()
        if (level > 0.2f) {
            micPulseRing.scaleX = maxOf(micPulseRing.scaleX, ringScale)
            micPulseRing.scaleY = maxOf(micPulseRing.scaleY, ringScale)
        }
    }

    private fun activePanelKey(): PanelKey = when (currentMode) {
        Mode.SINHALA -> if (isShift) PanelKey.SIN_SHIFT else PanelKey.SIN_NORMAL
        Mode.ENGLISH -> when {
            isCapsLock -> PanelKey.ENG_CAPS
            isShift -> PanelKey.ENG_SHIFT
            else -> PanelKey.ENG_NORMAL
        }
        Mode.SYMBOLS -> if (isShift) PanelKey.SYMBOLS_SHIFT else PanelKey.SYMBOLS
    }

    private fun clearPanelPressedStates(panel: LinearLayout) {
        for (i in 0 until panel.childCount) {
            val row = panel.getChildAt(i) as? LinearLayout ?: continue
            for (j in 0 until row.childCount) {
                val child = row.getChildAt(j)
                if (child.isPressed) {
                    child.isPressed = false
                }
            }
        }
    }

    private fun rebuildKeyPanelsPreservingOverlay() {
        for (panel in cachedPanels.values) {
            bodyContainer.removeView(panel)
        }
        cachedPanels.clear()
        spaceLabelsByPanel.clear()
        enterKeySlotsByPanel.clear()
        if (!isEmojiView && !isGifView && !isClipboardView) {
            syncUiVisibility()
        }
    }

    private fun resolveKeyDisplayLabel(key: String, panelMode: Mode, panelShift: Boolean): String = when (key) {
        "SPACE" -> resolveSpaceLabel(panelMode)
        else -> if (panelMode == Mode.ENGLISH && panelShift) key.uppercase() else key
    }

    private fun syncUiVisibility() {
        updateTopBarState()
        when {
            isEmojiView -> {
                hideSuggestions()
                for (panel in cachedPanels.values) {
                    if (panel.visibility == View.VISIBLE) {
                        clearPanelPressedStates(panel)
                        panel.visibility = View.GONE
                    }
                }
                gifPanelView?.visibility = View.GONE
                clipboardPanelView?.visibility = View.GONE
                showOrRebuildEmojiPanel()
            }
            isGifView -> {
                hideSuggestions()
                for (panel in cachedPanels.values) {
                    if (panel.visibility == View.VISIBLE) {
                        clearPanelPressedStates(panel)
                        panel.visibility = View.GONE
                    }
                }
                emojiPanelView?.visibility = View.GONE
                clipboardPanelView?.visibility = View.GONE
                showOrRebuildGifPanel()
            }
            isClipboardView -> {
                hideSuggestions()
                for (panel in cachedPanels.values) {
                    if (panel.visibility == View.VISIBLE) {
                        clearPanelPressedStates(panel)
                        panel.visibility = View.GONE
                    }
                }
                emojiPanelView?.visibility = View.GONE
                gifPanelView?.visibility = View.GONE
                showOrRebuildClipboardPanel()
            }
            else -> {
                if (currentMode == Mode.SYMBOLS) {
                    hideSuggestions()
                }
                emojiPanelView?.visibility = View.GONE
                gifPanelView?.visibility = View.GONE
                clipboardPanelView?.visibility = View.GONE
                val targetKey = activePanelKey()
                val targetPanel = getOrBuildPanel(targetKey)
                for ((key, panel) in cachedPanels) {
                    if (key == targetKey) {
                        panel.visibility = View.VISIBLE
                    } else if (panel.visibility == View.VISIBLE) {
                        clearPanelPressedStates(panel)
                        panel.visibility = View.GONE
                    }
                }
                targetPanel.visibility = View.VISIBLE
            }
        }
    }

    private fun getOrBuildPanel(panelKey: PanelKey): LinearLayout {
        cachedPanels[panelKey]?.let { return it }
        val built = buildKeyPanel(panelKey)
        built.visibility = View.GONE
        cachedPanels[panelKey] = built
        bodyContainer.addView(built)
        return built
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildKeyPanel(panelKey: PanelKey): LinearLayout {
        val rows = when (panelKey) {
            PanelKey.SIN_NORMAL -> FmKeyboardLayouts.sinNormalRows
            PanelKey.SIN_SHIFT -> FmKeyboardLayouts.sinShiftRows
            PanelKey.ENG_NORMAL, PanelKey.ENG_SHIFT, PanelKey.ENG_CAPS -> FmKeyboardLayouts.engRows
            PanelKey.SYMBOLS -> FmKeyboardLayouts.symbolRows
            PanelKey.SYMBOLS_SHIFT -> FmKeyboardLayouts.symbolShiftRows
        }
        val panelCaps = (panelKey == PanelKey.ENG_CAPS)
        val panelShift = (
            panelKey == PanelKey.SIN_SHIFT ||
                panelKey == PanelKey.ENG_SHIFT ||
                panelKey == PanelKey.SYMBOLS_SHIFT ||
                panelCaps
            )
        val panelMode = when (panelKey) {
            PanelKey.SIN_NORMAL, PanelKey.SIN_SHIFT -> Mode.SINHALA
            PanelKey.ENG_NORMAL, PanelKey.ENG_SHIFT, PanelKey.ENG_CAPS -> Mode.ENGLISH
            PanelKey.SYMBOLS, PanelKey.SYMBOLS_SHIFT -> Mode.SYMBOLS
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val dpScale = resources.displayMetrics.density
        val sizeScale = appliedTheme.keySizeScale.coerceIn(
            AppliedKeyboardTheme.MIN_KEY_SIZE_SCALE,
            AppliedKeyboardTheme.MAX_KEY_SIZE_SCALE
        )
        val spacingDp = appliedTheme.keySpacingDp.coerceIn(
            AppliedKeyboardTheme.MIN_KEY_SPACING_DP,
            AppliedKeyboardTheme.MAX_KEY_SPACING_DP
        )
        val textSizeScale = appliedTheme.keyTextSizeScale.coerceIn(
            AppliedKeyboardTheme.MIN_KEY_TEXT_SIZE_SCALE,
            AppliedKeyboardTheme.MAX_KEY_TEXT_SIZE_SCALE
        )
        val fontScale = ((0.92f + 0.08f * sizeScale) * textSizeScale).coerceIn(0.72f, 1.48f)
        val keyHeightPx = dp(48f * sizeScale)
        val rowBottomMargin = dp(3f + spacingDp * 2f)
        val keySideMargin = dp(spacingDp)
        val mainTextPx = sp(20f * fontScale)
        val maxIconPx = dp(30f * fontScale)
        val maxHintIconPx = dp(12f * fontScale)

        for (row in rows) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    keyHeightPx
                ).apply {
                    bottomMargin = rowBottomMargin
                }
            }

            for (key in row) {
                val weight = when (key) {
                    "SPACE" -> 4.1f
                    "?123", "ABC" -> 1.25f
                    "LANG" -> 1.15f
                    ",", "." -> 0.95f
                    "SHIFT", "BACK", "ENTER" -> 1.35f
                    else -> 1.0f
                }
                val isSpecial = key in SPECIAL_KEYS
                val isEnter = key == "ENTER"
                val isBorderless = key in BORDERLESS_KEYS
                val shiftState = when {
                    key == "SHIFT" && panelCaps -> 2
                    key == "SHIFT" && panelShift -> 1
                    else -> 0
                }

                val shapeDrawable = KeyboardThemeRepository.buildKeyBackground(
                    spec = themeSpec,
                    applied = appliedTheme,
                    isSpecial = isSpecial,
                    isEnter = isEnter,
                    shiftState = shiftState,
                    dpScale = dpScale,
                    isBorderlessAction = isBorderless
                )
                val rippleColor = ColorStateList.valueOf(
                    if (themeSpec.isDarkText) Color.parseColor("#30000000") else Color.parseColor("#4DFFFFFF")
                )
                val keyBackground = RippleDrawable(rippleColor, shapeDrawable, null)

                val customTextColor = if (topBarStyle.useCustomKeyTextColor) {
                    topBarStyle.keyTextColor
                } else {
                    themeSpec.textColor
                }
                val effectiveTextColor = when {
                    shiftState > 0 -> Color.WHITE
                    else -> customTextColor
                }
                val effectiveHintColor = if (topBarStyle.useCustomKeyTextColor) {
                    Color.argb(
                        178,
                        Color.red(customTextColor),
                        Color.green(customTextColor),
                        Color.blue(customTextColor)
                    )
                } else {
                    themeSpec.secondaryTextColor
                }

                val longPressHint = when (panelKey) {
                    PanelKey.SIN_NORMAL -> FmKeyboardLayouts.SINHALA_LONG_PRESS_MAP[key]
                    PanelKey.SIN_SHIFT -> FmKeyboardLayouts.SINHALA_SHIFT_LONG_PRESS_MAP[key]
                    else -> null
                }
                val fmSymbolHint = if (isFmMode) {
                    when (panelKey) {
                        PanelKey.SYMBOLS, PanelKey.SYMBOLS_SHIFT -> FmKeyboardLayouts.FM_SYMBOL_OUTPUT_HINTS[key]
                        PanelKey.ENG_NORMAL, PanelKey.ENG_SHIFT, PanelKey.ENG_CAPS -> FmKeyboardLayouts.FM_ENG_KEY_HINTS[key]
                        PanelKey.SIN_NORMAL, PanelKey.SIN_SHIFT -> if (key == ",") "," else null
                        else -> null
                    }
                } else {
                    null
                }
                val cornerHint = longPressHint ?: fmSymbolHint

                val isSignKey = key in FmKeyboardLayouts.SIGN_DRAWABLE_MAP
                val isHintSign = cornerHint != null && cornerHint in FmKeyboardLayouts.SIGN_DRAWABLE_MAP

                val keyFrame = FrameLayout(this).apply {
                    isClickable = true
                    isFocusable = true
                    background = keyBackground
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        weight
                    ).apply {
                        marginStart = if (key == "ENTER") dp(spacingDp + 6f) else keySideMargin
                        marginEnd = if (key == ".") dp(spacingDp + 4f) else keySideMargin
                    }
                }

                if (isSignKey) {
                    val signDrawable = SinhalaGlyphRenderer.getSignDrawable(
                        context = this,
                        sign = key,
                        textSizePx = mainTextPx,
                        tintColor = effectiveTextColor
                    )
                    if (signDrawable is BitmapDrawable) {
                        var targetW = (signDrawable.intrinsicWidth / 2f).roundToInt().coerceAtLeast(dp(6))
                        var targetH = (signDrawable.intrinsicHeight / 2f).roundToInt().coerceAtLeast(dp(6))
                        if (targetW > maxIconPx || targetH > maxIconPx) {
                            val scale = minOf(maxIconPx.toFloat() / targetW, maxIconPx.toFloat() / targetH)
                            targetW = (targetW * scale).roundToInt()
                            targetH = (targetH * scale).roundToInt()
                        }
                        val signIcon = ImageView(this).apply {
                            setImageDrawable(signDrawable)
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            contentDescription = key
                            isClickable = false
                            isFocusable = false
                            layoutParams = FrameLayout.LayoutParams(targetW, targetH, Gravity.CENTER)
                        }
                        keyFrame.addView(signIcon)
                    } else if (signDrawable != null) {
                        val signIcon = ImageView(this).apply {
                            setImageDrawable(signDrawable)
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            contentDescription = key
                            isClickable = false
                            isFocusable = false
                            layoutParams = FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER)
                        }
                        keyFrame.addView(signIcon)
                    }
                } else if (key == "ENTER") {
                    val iconSize = dp((24f * fontScale).coerceIn(20f, 32f))
                    val enterIcon = ImageView(this).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        isClickable = false
                        isFocusable = false
                        layoutParams = FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER)
                    }
                    val enterLabel = TextView(this).apply {
                        setTextColor(effectiveTextColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f * fontScale)
                        typeface = Typeface.DEFAULT_BOLD
                        gravity = Gravity.CENTER
                        maxLines = 1
                        isSingleLine = true
                        isClickable = false
                        isFocusable = false
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    }
                    keyFrame.addView(enterIcon)
                    keyFrame.addView(enterLabel)
                    val slot = EnterKeySlot(
                        keyFrame = keyFrame,
                        iconView = enterIcon,
                        labelView = enterLabel,
                        textColor = effectiveTextColor
                    )
                    enterKeySlotsByPanel[panelKey] = slot
                    applyEnterKeyAppearance(slot, currentEnterAction)
                } else if (key == "SHIFT") {
                    val iconRes = when {
                        panelCaps -> R.drawable.ic_shift_caps
                        panelShift -> R.drawable.ic_shift_active
                        else -> R.drawable.ic_shift_normal
                    }
                    val iconSize = dp((25f * (0.85f + 0.15f * fontScale)).coerceIn(21f, 32f))
                    val shiftIcon = ImageView(this).apply {
                        setImageResource(iconRes)
                        setColorFilter(effectiveTextColor)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        contentDescription = when {
                            panelCaps -> "Caps Lock on"
                            panelShift -> "Shift on"
                            else -> "Shift"
                        }
                        isClickable = false
                        isFocusable = false
                        layoutParams = FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER)
                    }
                    keyFrame.addView(shiftIcon)
                } else if (key == "BACK") {
                    val iconSize = dp((24f * (0.85f + 0.15f * fontScale)).coerceIn(20f, 30f))
                    val backIcon = ImageView(this).apply {
                        setImageResource(R.drawable.ic_backspace)
                        setColorFilter(effectiveTextColor)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        contentDescription = "Backspace"
                        isClickable = false
                        isFocusable = false
                        layoutParams = FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER)
                    }
                    keyFrame.addView(backIcon)
                } else if (key == "LANG") {
                    val langModeForLabel = if (panelMode == Mode.SYMBOLS) lastLanguageMode else panelMode
                    val langBadgeInsideGlobe = if (langModeForLabel == Mode.SINHALA) "සි" else "E"
                    val globeSize = dp((27f * (0.88f + 0.12f * fontScale)).coerceIn(24f, 34f))
                    val globeHolder = FrameLayout(this).apply {
                        isClickable = false
                        isFocusable = false
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    }
                    val globeIcon = ImageView(this).apply {
                        setImageResource(R.drawable.ic_globe_cutout)
                        setColorFilter(effectiveTextColor)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        contentDescription = if (langModeForLabel == Mode.ENGLISH) "Switch to Sinhala" else "Switch to English"
                        isClickable = false
                        isFocusable = false
                        layoutParams = FrameLayout.LayoutParams(globeSize, globeSize, Gravity.CENTER)
                    }
                    val insideTextSp = if (langModeForLabel == Mode.SINHALA) {
                        (9.5f * fontScale).coerceIn(8.5f, 12f)
                    } else {
                        (10.5f * fontScale).coerceIn(9f, 13f)
                    }
                    val insideText = TextView(this).apply {
                        text = langBadgeInsideGlobe
                        setTextColor(effectiveTextColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, insideTextSp)
                        typeface = Typeface.DEFAULT_BOLD
                        gravity = Gravity.CENTER
                        maxLines = 1
                        includeFontPadding = false
                        isClickable = false
                        isFocusable = false
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            Gravity.CENTER
                        )
                    }
                    globeHolder.addView(globeIcon)
                    globeHolder.addView(insideText)
                    keyFrame.addView(globeHolder)
                } else if (key == "?123") {
                    val symContent = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        isClickable = false
                        isFocusable = false
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    }
                    val miniEmoji = ImageView(this).apply {
                        setImageResource(R.drawable.ic_emoji)
                        setColorFilter(effectiveTextColor)
                        alpha = 0.88f
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        contentDescription = "Hold for emojis"
                        isClickable = false
                        isFocusable = false
                        layoutParams = LinearLayout.LayoutParams(dp(11.5f), dp(11.5f)).apply {
                            bottomMargin = dp(1)
                        }
                    }
                    val symText = TextView(this).apply {
                        text = "?123"
                        setTextColor(effectiveTextColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, (13.5f * fontScale).coerceIn(11f, 17f))
                        typeface = Typeface.DEFAULT_BOLD
                        gravity = Gravity.CENTER
                        maxLines = 1
                        includeFontPadding = false
                        isClickable = false
                        isFocusable = false
                    }
                    symContent.addView(miniEmoji)
                    symContent.addView(symText)
                    keyFrame.addView(symContent)
                } else {
                    val displayLabel = resolveKeyDisplayLabel(key, panelMode, panelShift)
                    val baseTextSizeSp = when (key) {
                        "SPACE" -> 14.5f
                        "?123", "ABC" -> 14.5f
                        ",", "." -> 22f
                        else -> 20f
                    }
                    val mainTopPad = when {
                        fmSymbolHint == null -> 0
                        panelKey == PanelKey.SYMBOLS || panelKey == PanelKey.SYMBOLS_SHIFT -> {
                            if (key == ",") dp(4) else dp(7)
                        }
                        else -> 0
                    }
                    val mainText = TextView(this).apply {
                        text = displayLabel
                        setTextColor(effectiveTextColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, baseTextSizeSp * fontScale)
                        typeface = Typeface.DEFAULT_BOLD
                        gravity = Gravity.CENTER
                        maxLines = 1
                        isSingleLine = true
                        isClickable = false
                        isFocusable = false
                        setPadding(0, mainTopPad, 0, 0)
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    }
                    if (key == "SPACE") {
                        spaceLabelsByPanel[panelKey] = mainText
                    }
                    keyFrame.addView(mainText)
                }

                if (cornerHint != null) {
                    if (isHintSign) {
                        val hintDrawable = SinhalaGlyphRenderer.getSignDrawable(
                            context = this,
                            sign = cornerHint,
                            textSizePx = mainTextPx,
                            tintColor = effectiveHintColor
                        )
                        if (hintDrawable is BitmapDrawable) {
                            var hW = (hintDrawable.intrinsicWidth / 3.4f).roundToInt().coerceAtLeast(dp(5))
                            var hH = (hintDrawable.intrinsicHeight / 3.4f).roundToInt().coerceAtLeast(dp(5))
                            if (hW > maxHintIconPx || hH > maxHintIconPx) {
                                val scale = minOf(maxHintIconPx.toFloat() / hW, maxHintIconPx.toFloat() / hH)
                                hW = (hW * scale).roundToInt()
                                hH = (hH * scale).roundToInt()
                            }
                            val hintIcon = ImageView(this).apply {
                                setImageDrawable(hintDrawable)
                                scaleType = ImageView.ScaleType.FIT_CENTER
                                contentDescription = cornerHint
                                isClickable = false
                                isFocusable = false
                                layoutParams = FrameLayout.LayoutParams(
                                    hW,
                                    hH,
                                    Gravity.TOP or Gravity.END
                                ).apply {
                                    topMargin = dp(3)
                                    marginEnd = dp(3)
                                }
                            }
                            keyFrame.addView(hintIcon)
                        } else if (hintDrawable != null) {
                            val hintIcon = ImageView(this).apply {
                                setImageDrawable(hintDrawable)
                                scaleType = ImageView.ScaleType.FIT_CENTER
                                contentDescription = cornerHint
                                isClickable = false
                                isFocusable = false
                                layoutParams = FrameLayout.LayoutParams(
                                    dp(13),
                                    dp(13),
                                    Gravity.TOP or Gravity.END
                                ).apply {
                                    topMargin = dp(2)
                                    marginEnd = dp(3)
                                }
                            }
                            keyFrame.addView(hintIcon)
                        }
                    } else {
                        val hintText = TextView(this).apply {
                            text = cornerHint
                            setTextColor(effectiveHintColor)
                            setTextSize(
                                TypedValue.COMPLEX_UNIT_SP,
                                when {
                                    fmSymbolHint != null && cornerHint.length > 1 -> 8f
                                    fmSymbolHint != null -> 9.5f
                                    else -> 10.5f
                                }
                            )
                            typeface = if (fmSymbolHint != null) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                            includeFontPadding = false
                            maxLines = 1
                            isSingleLine = true
                            alpha = if (fmSymbolHint != null) 0.9f else 1f
                            gravity = Gravity.TOP or Gravity.END
                            isClickable = false
                            isFocusable = false
                            setPadding(0, dp(2), dp(3f), 0)
                            layoutParams = FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT
                            )
                        }
                        keyFrame.addView(hintText)
                    }
                }

                attachFastKeyTouchListener(
                    view = keyFrame,
                    key = key,
                    longPressHint = longPressHint
                )
                rowLayout.addView(keyFrame)
            }
            container.addView(rowLayout)
        }

        return container
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachFastKeyTouchListener(
        view: View,
        key: String,
        longPressHint: String?
    ) {
        if (key == "BACK" || key == "SPACE") {
            val repeatDelayMs = if (key == "BACK") BACK_REPEAT_DELAY_MS else SPACE_REPEAT_DELAY_MS
            val repeatIntervalMs = if (key == "BACK") BACK_REPEAT_INTERVAL_MS else SPACE_REPEAT_INTERVAL_MS
            var isKeyHeld = false
            var repeatRunnable: Runnable? = null
            view.setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        cancelPendingLongPress()
                        stopVoiceIfActive()
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                        v.drawableHotspotChanged(event.x, event.y)
                        v.isPressed = true
                        isKeyHeld = true
                        onKeyPress(key)
                        repeatRunnable?.let { uiHandler.removeCallbacks(it) }
                        val r = object : Runnable {
                            override fun run() {
                                if (isKeyHeld && v.isPressed && v.isShown) {
                                    onKeyPress(key)
                                    uiHandler.postDelayed(this, repeatIntervalMs)
                                } else {
                                    isKeyHeld = false
                                    repeatRunnable = null
                                }
                            }
                        }
                        repeatRunnable = r
                        uiHandler.postDelayed(r, repeatDelayMs)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        isKeyHeld = false
                        v.isPressed = false
                        repeatRunnable?.let { uiHandler.removeCallbacks(it) }
                        repeatRunnable = null
                        true
                    }
                    else -> false
                }
            }
            return
        }

        if (key == "LANG") {
            var longPressTriggered = false
            view.setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        cancelPendingLongPress()
                        v.drawableHotspotChanged(event.x, event.y)
                        v.isPressed = true
                        longPressTriggered = false
                        val r = Runnable {
                            longPressTriggered = true
                            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                            imm?.showInputMethodPicker()
                        }
                        activeLongPressRunnable = r
                        uiHandler.postDelayed(r, LONG_PRESS_TIMEOUT_MS)
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        v.isPressed = false
                        cancelPendingLongPress()
                        if (!longPressTriggered) {
                            onKeyPress("LANG")
                        }
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        v.isPressed = false
                        cancelPendingLongPress()
                        true
                    }
                    else -> false
                }
            }
            return
        }

        if (key == "?123") {
            var longPressTriggered = false
            view.setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        cancelPendingLongPress()
                        stopVoiceIfActive()
                        v.drawableHotspotChanged(event.x, event.y)
                        v.isPressed = true
                        longPressTriggered = false
                        val r = Runnable {
                            longPressTriggered = true
                            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            composer.reset()
                            shiftTapCount = 0
                            isEmojiView = true
                            isGifView = false
                            isClipboardView = false
                            syncUiVisibility()
                        }
                        activeLongPressRunnable = r
                        uiHandler.postDelayed(r, LONG_PRESS_TIMEOUT_MS)
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        v.isPressed = false
                        cancelPendingLongPress()
                        if (!longPressTriggered) {
                            onKeyPress("?123")
                        }
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        v.isPressed = false
                        cancelPendingLongPress()
                        true
                    }
                    else -> false
                }
            }
            return
        }

        if (longPressHint != null) {
            var holdActive = false
            var pendingUnshift = false
            view.setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        cancelPendingLongPress()
                        stopVoiceIfActive()
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                        v.drawableHotspotChanged(event.x, event.y)
                        v.isPressed = true
                        holdActive = true

                        val preTapSnap = composer.snapshot()
                        val wasShift = isShift
                        val tapAction = onSinhalaTap(key, deferUnshift = wasShift)
                        pendingUnshift = wasShift

                        if (tapAction != null) {
                            val r = Runnable {
                                if (holdActive) {
                                    holdActive = false
                                    pendingUnshift = false
                                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    replaceWithLongPress(preTapSnap, tapAction, longPressHint, wasShift)
                                }
                                activeLongPressRunnable = null
                            }
                            activeLongPressRunnable = r
                            uiHandler.postDelayed(r, LONG_PRESS_TIMEOUT_MS)
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        holdActive = false
                        v.isPressed = false
                        cancelPendingLongPress()
                        if (pendingUnshift && isShift) {
                            pendingUnshift = false
                            isShift = false
                            syncUiVisibility()
                        } else {
                            pendingUnshift = false
                        }
                        true
                    }
                    else -> false
                }
            }
            return
        }

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    cancelPendingLongPress()
                    if (key != "SHIFT") {
                        stopVoiceIfActive()
                    }
                    v.drawableHotspotChanged(event.x, event.y)
                    v.isPressed = true
                    onKeyPress(key)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    true
                }
                else -> false
            }
        }
    }

    private fun onSinhalaTap(key: String, deferUnshift: Boolean = false): SinhalaComposer.CommitAction? {
        val ic = currentInputConnection ?: return null
        val action = composer.processKey(key, isFmMode)
        applyCommitAction(ic, action)
        if (isShift && !deferUnshift) {
            isShift = false
            syncUiVisibility()
        }
        refreshSuggestions()
        return action
    }

    private fun replaceWithLongPress(
        preTapSnap: SinhalaComposer.Snapshot,
        tapAction: SinhalaComposer.CommitAction,
        longPressHint: String,
        wasShift: Boolean
    ) {
        val ic = currentInputConnection ?: return
        val action = composer.restoreAndApply(preTapSnap, tapAction, longPressHint, isFmMode)
        applyCommitAction(ic, action)
        if (wasShift || isShift) {
            isShift = false
            syncUiVisibility()
        }
        refreshSuggestions()
    }

    private fun applyCommitAction(
        ic: android.view.inputmethod.InputConnection,
        action: SinhalaComposer.CommitAction
    ) {
        if (action.deleteBeforeCursor > 0) {
            ic.beginBatchEdit()
            ic.deleteSurroundingText(action.deleteBeforeCursor, 0)
            if (action.commitText.isNotEmpty()) {
                ic.commitText(action.commitText, 1)
            }
            ic.endBatchEdit()
        } else if (action.commitText.isNotEmpty()) {
            ic.commitText(action.commitText, 1)
        }
    }

    private fun showOrRebuildEmojiPanel() {
        emojiPanelView?.let { bodyContainer.removeView(it) }
        val panel = buildEmojiPanel()
        emojiPanelView = panel
        bodyContainer.addView(panel)
    }

    private fun showOrRebuildGifPanel() {
        val categories = GifCatalog.categories
        val safeIdx = selectedGifCategoryIndex.coerceIn(0, categories.lastIndex)
        val activeCategory = categories[safeIdx]
        val generation = ++gifPanelGeneration

        val cachedUrls = gifOnlineUrlsByCategory[activeCategory.id].orEmpty()
        val status = when {
            gifBusyItemId != null -> "Sending GIF…"
            cachedUrls.isNotEmpty() -> "Online & cached"
            activeCategory.id in gifFetchedCategories -> "Animated GIFs ready"
            else -> "Loading online…"
        }
        gifStatusText = status

        gifPanelView?.let { bodyContainer.removeView(it) }
        val panel = GifPanelHelper.buildGifPanel(
            context = this,
            selectedCategoryIndex = safeIdx,
            accentColor = themeSpec.accentColor,
            cardColor = panelCardColor(),
            buttonColor = panelButtonColor(),
            textColor = panelTextColor(),
            subTextColor = panelSubTextColor(),
            isDarkText = themeSpec.isDarkText,
            bottomBar = buildSecondaryPanelBottomBar {
                isGifView = false
                syncUiVisibility()
            },
            onlineUrls = cachedUrls,
            statusLabel = gifStatusText,
            busyItemId = gifBusyItemId,
            onSelectCategory = { idx ->
                selectedGifCategoryIndex = idx
                showOrRebuildGifPanel()
            },
            onSwitchToEmoji = {
                isGifView = false
                isEmojiView = true
                syncUiVisibility()
            },
            onBindPreview = { item, onlineUrl, previewView, fallbackEmoji ->
                bindGifPreview(item, onlineUrl, previewView, fallbackEmoji, generation)
            },
            onGifSelected = { item, onlineUrl ->
                sendAnimatedGif(item, onlineUrl)
            }
        )
        gifPanelView = panel
        bodyContainer.addView(panel)

        // Fetch online HTTPS GIF URLs once per category when not yet resolved
        if (activeCategory.id !in gifFetchedCategories && cachedUrls.isEmpty()) {
            val catId = activeCategory.id
            val catQuery = activeCategory.searchQuery
            gifScope.launch {
                val urls = GifMediaManager.fetchOnlineUrlsForCategory(catId, catQuery)
                gifFetchedCategories.add(catId)
                if (urls.isNotEmpty()) {
                    gifOnlineUrlsByCategory[catId] = urls
                }
                if (isGifView &&
                    selectedGifCategoryIndex.coerceIn(0, categories.lastIndex) == safeIdx &&
                    gifPanelGeneration == generation
                ) {
                    showOrRebuildGifPanel()
                }
            }
        }
    }

    private fun bindGifPreview(
        item: GifItem,
        onlineUrl: String?,
        previewView: ImageView,
        fallbackEmoji: TextView,
        panelGeneration: Int
    ) {
        gifScope.launch {
            val drawable = gifPreviewSemaphore.withPermit {
                withContext(Dispatchers.IO) {
                    val cached = GifMediaManager.cachedFileFor(this@FmSinhalaImeService, item.id)
                    if (GifMediaManager.isValidCachedGif(cached)) {
                        return@withContext GifMediaManager.loadPreviewDrawable(this@FmSinhalaImeService, cached)
                    }
                    // Download online preview eagerly; generate offline GIF fallback lazily when online URL is absent
                    if (onlineUrl != null) {
                        val resolved = GifMediaManager.resolveGifFile(this@FmSinhalaImeService, item, onlineUrl)
                        GifMediaManager.loadPreviewDrawable(this@FmSinhalaImeService, resolved.file)
                    } else {
                        null
                    }
                }
            }
            if (drawable != null &&
                isGifView &&
                gifPanelGeneration == panelGeneration &&
                previewView.tag == item.id
            ) {
                previewView.setImageDrawable(drawable)
                fallbackEmoji.visibility = View.INVISIBLE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && drawable is AnimatedImageDrawable) {
                    drawable.start()
                }
            }
        }
    }

    private fun sendAnimatedGif(item: GifItem, onlineUrl: String?) {
        if (gifBusyItemId != null) return
        val ic = currentInputConnection
        val editorInfo = currentInputEditorInfo
        if (ic == null || editorInfo == null) {
            Toast.makeText(this, "No active text field for GIF", Toast.LENGTH_SHORT).show()
            return
        }
        if (!GifContentSender.supportsGif(editorInfo)) {
            Toast.makeText(this, "This app doesn't support sending GIFs", Toast.LENGTH_SHORT).show()
            return
        }

        composer.reset()
        gifBusyItemId = item.id
        showOrRebuildGifPanel()

        gifScope.launch {
            val result = try {
                val resolved = GifMediaManager.resolveGifFile(this@FmSinhalaImeService, item, onlineUrl)
                val freshIc = currentInputConnection ?: ic
                val freshEditorInfo = currentInputEditorInfo ?: editorInfo
                GifContentSender.sendGifFile(
                    context = this@FmSinhalaImeService,
                    inputConnection = freshIc,
                    editorInfo = freshEditorInfo,
                    gifFile = resolved.file,
                    descriptionLabel = item.title,
                    linkUrl = if (resolved.fromOnline) onlineUrl else null
                )
            } catch (e: Exception) {
                GifContentSender.SendResult.Failed(e.message ?: "Unable to load GIF")
            } finally {
                gifBusyItemId = null
            }

            if (isGifView) {
                showOrRebuildGifPanel()
            }

            when (result) {
                is GifContentSender.SendResult.Sent -> Unit
                is GifContentSender.SendResult.UnsupportedApp -> {
                    Toast.makeText(
                        this@FmSinhalaImeService,
                        "This app doesn't support sending GIFs",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                is GifContentSender.SendResult.Failed -> {
                    Toast.makeText(
                        this@FmSinhalaImeService,
                        result.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun buildEmojiPanel(): LinearLayout {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val categories = FmKeyboardLayouts.emojiCategories
        val safeIndex = selectedEmojiCategoryIndex.coerceIn(0, categories.lastIndex)
        val activeCategory = categories[safeIndex]

        // Switcher & Search Filter Bar
        val switcherRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(36)
            ).apply {
                bottomMargin = dp(5)
            }
            setPadding(dp(4), dp(2), dp(4), dp(2))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(6).toFloat()
                setColor(panelCardColor())
            }
        }

        val emojiActivePill = TextView(this).apply {
            text = "😀 Emoji"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(4), dp(10), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(28)
            ).apply {
                marginEnd = dp(4)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(6).toFloat()
                setColor(themeSpec.accentColor)
            }
        }
        switcherRow.addView(emojiActivePill)

        val gifSwitchBtn = Button(this).apply {
            text = "GIF"
            isAllCaps = false
            setTextColor(panelTextColor())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(10), 0, dp(10), 0)
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            stateListAnimator = null
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(28)
            ).apply {
                marginEnd = dp(6)
            }
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(6).toFloat()
                    setColor(panelButtonColor())
                },
                null
            )
            setOnClickListener {
                isEmojiView = false
                isGifView = true
                syncUiVisibility()
            }
        }
        switcherRow.addView(gifSwitchBtn)

        val searchScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                1f
            )
        }
        val filterChipsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val quickFilters = listOf("", "happy", "love", "hand", "nature", "food", "party", "සතුට")
        for (keyword in quickFilters) {
            val isActive = emojiFilterKeyword == keyword
            val chipLabel = if (keyword.isEmpty()) "All" else keyword.replaceFirstChar { it.uppercase() }
            val chip = Button(this).apply {
                text = if (keyword.isEmpty()) "🔍 All" else chipLabel
                isAllCaps = false
                setTextColor(if (isActive) Color.WHITE else panelTextColor())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                setPadding(dp(8), 0, dp(8), 0)
                minWidth = 0
                minimumWidth = 0
                minHeight = 0
                minimumHeight = 0
                stateListAnimator = null
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(26)
                ).apply {
                    marginEnd = dp(4)
                }
                background = RippleDrawable(
                    ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                    GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(13).toFloat()
                        setColor(if (isActive) themeSpec.accentColor else panelButtonColor())
                    },
                    null
                )
                setOnClickListener {
                    emojiFilterKeyword = keyword
                    showOrRebuildEmojiPanel()
                }
            }
            filterChipsRow.addView(chip)
        }
        searchScroll.addView(filterChipsRow)
        switcherRow.addView(searchScroll)
        panel.addView(switcherRow)

        val loadedBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(36)
            ).apply {
                bottomMargin = dp(5)
            }
            setPadding(dp(6), dp(2), dp(6), dp(2))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(6).toFloat()
                setColor(panelCardColor())
            }
        }

        val loadedLabel = TextView(this).apply {
            text = "Recent"
            setTextColor(panelSubTextColor())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, dp(8), 0)
        }
        loadedBar.addView(loadedLabel)

        if (loadedEmojis.isEmpty()) {
            val emptyHint = TextView(this).apply {
                text = "Tap an emoji below to add here"
                setTextColor(panelSubTextColor())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            }
            loadedBar.addView(emptyHint)
        } else {
            val loadedScroll = HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1f
                )
            }
            val loadedRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            for (emoji in loadedEmojis) {
                val recentBtn = Button(this).apply {
                    text = emoji
                    isAllCaps = false
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                    setPadding(0, 0, 0, 0)
                    minWidth = 0
                    minimumWidth = 0
                    minHeight = 0
                    minimumHeight = 0
                    stateListAnimator = null
                    layoutParams = LinearLayout.LayoutParams(dp(36), dp(32)).apply {
                        marginEnd = dp(4)
                    }
                    val shape = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(6).toFloat()
                        setColor(panelButtonColor())
                    }
                    background = RippleDrawable(
                        ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                        shape,
                        null
                    )
                    setOnClickListener {
                        commitEmojiOnly(emoji)
                    }
                }
                loadedRow.addView(recentBtn)
            }
            loadedScroll.addView(loadedRow)
            loadedBar.addView(loadedScroll)
        }
        panel.addView(loadedBar)

        val tabsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(36)
            ).apply {
                bottomMargin = dp(6)
            }
        }

        categories.forEachIndexed { index, category ->
            val isSelected = index == safeIndex
            val tabBtn = Button(this).apply {
                text = category.icon
                isAllCaps = false
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                setPadding(0, 0, 0, 0)
                minWidth = 0
                minimumWidth = 0
                minHeight = 0
                minimumHeight = 0
                stateListAnimator = null
                contentDescription = category.label
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1f
                ).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
                val shape = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(6).toFloat()
                    setColor(if (isSelected) themeSpec.accentColor else panelButtonColor())
                }
                background = RippleDrawable(
                    ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                    shape,
                    null
                )
                setOnClickListener {
                    selectedEmojiCategoryIndex = index
                    emojiFilterKeyword = ""
                    showOrRebuildEmojiPanel()
                }
            }
            tabsRow.addView(tabBtn)
        }
        panel.addView(tabsRow)

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(120)
            ).apply {
                bottomMargin = dp(6)
            }
        }

        val gridContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val displayedEmojis = if (emojiFilterKeyword.isNotBlank()) {
            val q = emojiFilterKeyword.lowercase()
            categories.filter { cat ->
                cat.label.lowercase().contains(q) || cat.keywords.any { it.lowercase().contains(q) }
            }.flatMap { it.emojis }.ifEmpty { activeCategory.emojis }
        } else {
            activeCategory.emojis
        }

        val columns = 8
        val emojiRows = displayedEmojis.chunked(columns)
        for (emojiRow in emojiRows) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(40)
                ).apply {
                    bottomMargin = dp(4)
                }
            }

            for (i in 0 until columns) {
                val emoji = emojiRow.getOrNull(i)
                if (emoji != null) {
                    val emojiBtn = Button(this).apply {
                        text = emoji
                        isAllCaps = false
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                        setPadding(0, 0, 0, 0)
                        minWidth = 0
                        minimumWidth = 0
                        minHeight = 0
                        minimumHeight = 0
                        stateListAnimator = null
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            1f
                        ).apply {
                            marginStart = dp(2)
                            marginEnd = dp(2)
                        }
                        val shape = GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = dp(6).toFloat()
                            setColor(panelButtonColor())
                        }
                        background = RippleDrawable(
                            ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                            shape,
                            null
                        )
                        setOnClickListener {
                            commitAndLoadEmoji(emoji)
                        }
                    }
                    rowLayout.addView(emojiBtn)
                } else {
                    val spacer = View(this).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            1f
                        ).apply {
                            marginStart = dp(2)
                            marginEnd = dp(2)
                        }
                    }
                    rowLayout.addView(spacer)
                }
            }
            gridContainer.addView(rowLayout)
        }
        scrollView.addView(gridContainer)
        panel.addView(scrollView)

        panel.addView(buildSecondaryPanelBottomBar {
            isEmojiView = false
            syncUiVisibility()
        })
        return panel
    }

    private fun refreshEnterKeys() {
        for (slot in enterKeySlotsByPanel.values) {
            applyEnterKeyAppearance(slot, currentEnterAction)
        }
    }

    private fun applyEnterKeyAppearance(slot: EnterKeySlot, action: EnterActionType) {
        slot.keyFrame.contentDescription = action.contentDescription
        val iconRes = when (action) {
            EnterActionType.SEARCH -> R.drawable.ic_action_search
            EnterActionType.GO -> R.drawable.ic_action_go
            EnterActionType.SEND -> R.drawable.ic_action_send
            EnterActionType.NEXT -> R.drawable.ic_action_next
            EnterActionType.PREVIOUS -> R.drawable.ic_action_previous
            EnterActionType.DONE -> R.drawable.ic_action_done
            EnterActionType.SINGLE_LINE_ENTER, EnterActionType.NEWLINE -> R.drawable.ic_action_enter
        }
        if (iconRes != 0) {
            slot.iconView.setImageResource(iconRes)
            slot.iconView.setColorFilter(slot.textColor)
            slot.iconView.visibility = View.VISIBLE
            slot.labelView.visibility = View.GONE
        } else {
            slot.iconView.visibility = View.GONE
            slot.labelView.text = action.fallbackLabel
            slot.labelView.visibility = View.VISIBLE
        }
    }

    private fun panelCardColor(): Int =
        if (themeSpec.isDarkText) Color.parseColor("#E2E8F0") else Color.parseColor("#1E293B")

    private fun panelButtonColor(): Int =
        if (themeSpec.isDarkText) Color.parseColor("#CBD5E1") else Color.parseColor("#334155")

    private fun panelTextColor(): Int =
        themeSpec.textColor

    private fun panelSubTextColor(): Int =
        themeSpec.secondaryTextColor

    private fun buildSecondaryPanelBottomBar(onBackToKeys: () -> Unit): LinearLayout {
        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(46f * appliedTheme.keySizeScale.coerceIn(
                    AppliedKeyboardTheme.MIN_KEY_SIZE_SCALE,
                    AppliedKeyboardTheme.MAX_KEY_SIZE_SCALE
                ))
            )
        }

        val backToKeyboardBtn = Button(this).apply {
            text = if (currentMode == Mode.SINHALA) "අ" else "ABC"
            isAllCaps = false
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(0, 0, 0, 0)
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            stateListAnimator = null
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                1.6f
            ).apply {
                marginStart = dp(2)
                marginEnd = dp(2)
            }
            val shape = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(7).toFloat()
                setColor(themeSpec.accentColor)
            }
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                shape,
                null
            )
            setOnClickListener { onBackToKeys() }
        }
        bottomRow.addView(backToKeyboardBtn)

        val spaceBtn = Button(this).apply {
            text = resolveSpaceLabel(currentMode)
            isAllCaps = false
            setTextColor(panelTextColor())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            setPadding(0, 0, 0, 0)
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            stateListAnimator = null
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                4.2f
            ).apply {
                marginStart = dp(2)
                marginEnd = dp(2)
            }
            val shape = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(7).toFloat()
                setColor(panelButtonColor())
            }
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                shape,
                null
            )
            setOnClickListener {
                currentInputConnection?.commitText(" ", 1)
            }
        }
        bottomRow.addView(spaceBtn)

        val backspaceBtn = Button(this).apply {
            text = "⌫"
            isAllCaps = false
            setTextColor(panelTextColor())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setPadding(0, 0, 0, 0)
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            stateListAnimator = null
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.MATCH_PARENT,
                1.4f
            ).apply {
                marginStart = dp(2)
                marginEnd = dp(2)
            }
            val shape = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(7).toFloat()
                setColor(panelButtonColor())
            }
            background = RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                shape,
                null
            )
        }
        attachFastKeyTouchListener(backspaceBtn, "BACK", null)
        bottomRow.addView(backspaceBtn)

        return bottomRow
    }

    private fun commitEmojiOnly(emoji: String) {
        val ic = currentInputConnection ?: return
        composer.reset()
        ic.commitText(emoji, 1)
    }

    private fun commitAndLoadEmoji(emoji: String) {
        val ic = currentInputConnection ?: return
        composer.reset()
        ic.commitText(emoji, 1)

        loadedEmojis.remove(emoji)
        loadedEmojis.add(0, emoji)
        if (loadedEmojis.size > MAX_LOADED_EMOJIS) {
            loadedEmojis.subList(MAX_LOADED_EMOJIS, loadedEmojis.size).clear()
        }
        saveLoadedEmojis()
        showOrRebuildEmojiPanel()
    }

    private fun loadSavedEmojis() {
        val raw = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LOADED_EMOJIS, null)
            .orEmpty()
        loadedEmojis.clear()
        if (raw.isNotEmpty()) {
            loadedEmojis.addAll(raw.split(EMOJI_SEPARATOR).filter { it.isNotEmpty() }.take(MAX_LOADED_EMOJIS))
        }
    }

    private fun saveLoadedEmojis() {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LOADED_EMOJIS, loadedEmojis.joinToString(EMOJI_SEPARATOR))
            .apply()
    }

    private fun currentClipboardTextOrNull(): String? {
        return try {
            val clip = clipboardManager.primaryClip
            if (clip != null && clip.itemCount > 0) {
                clip.getItemAt(0).coerceToText(this)?.toString()?.takeIf { it.isNotBlank() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun syncFromSystemClipboard(forceIfChanged: Boolean) {
        if (!::clipStore.isInitialized || !::clipboardManager.isInitialized) return
        val text = currentClipboardTextOrNull() ?: return
        if (!forceIfChanged && text == lastIgnoredClipText) {
            return
        }
        lastIgnoredClipText = null
        clipStore.addOrTouchClip(text)
    }

    private fun showOrRebuildClipboardPanel() {
        clipboardPanelView?.let { bodyContainer.removeView(it) }
        val panel = buildClipboardPanel()
        clipboardPanelView = panel
        bodyContainer.addView(panel)
    }

    private fun buildClipboardPanel(): LinearLayout {
        val activeClips = clipStore.getActiveClips()
        val hasUnpinned = activeClips.any { !it.isPinned }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(34)
            ).apply {
                bottomMargin = dp(6)
            }
            setPadding(dp(8), dp(2), dp(6), dp(2))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(6).toFloat()
                setColor(panelCardColor())
            }
        }

        val headerTitle = TextView(this).apply {
            text = if (activeClips.isEmpty()) "Tips" else "Clips • Pin නොකළ clips පැයකින් නැති වේ"
            setTextColor(panelTextColor())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }
        headerRow.addView(headerTitle)

        if (hasUnpinned) {
            val clearBtn = Button(this).apply {
                text = "Clear"
                isAllCaps = false
                setTextColor(themeSpec.accentColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setPadding(dp(8), 0, dp(8), 0)
                minWidth = 0
                minimumWidth = 0
                minHeight = 0
                minimumHeight = 0
                stateListAnimator = null
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(28)
                )
                val shape = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(5).toFloat()
                    setColor(panelButtonColor())
                }
                background = RippleDrawable(
                    ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                    shape,
                    null
                )
                setOnClickListener {
                    lastIgnoredClipText = currentClipboardTextOrNull()
                    clipStore.clearUnpinned()
                    showOrRebuildClipboardPanel()
                }
            }
            headerRow.addView(clearBtn)
        }
        panel.addView(headerRow)

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(190)
            ).apply {
                bottomMargin = dp(6)
            }
        }

        val listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        if (activeClips.isEmpty()) {
            val tips = listOf(
                "ඔබ copy කරන සෑම වාක්‍යයක්ම clip එකක් ලෙසින් මෙහි දිස්වෙයි. එම clips එබීමෙන් වාක්‍යයම එකවර type කළ හැක.",
                "දිගටම තබා ගැනීමට අවශ්‍ය clips ඇත්නම් pin (📌) කරගන්න.",
                "Pin කර නොගන්නා clips පැයකට පසු ඉබේම නැති වී යයි."
            )
            for (tipBody in tips) {
                val tipCard = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = dp(7)
                    }
                    setPadding(dp(12), dp(9), dp(12), dp(9))
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(10).toFloat()
                        setColor(panelButtonColor())
                        setStroke(dp(1), Color.parseColor("#334155"))
                    }
                }

                val tipTitle = TextView(this).apply {
                    text = "Tip"
                    setTextColor(panelSubTextColor())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding(0, 0, 0, dp(2))
                }
                tipCard.addView(tipTitle)

                val tipText = TextView(this).apply {
                    text = tipBody
                    setTextColor(panelTextColor())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setLineSpacing(dp(2).toFloat(), 1f)
                }
                tipCard.addView(tipText)
                listContainer.addView(tipCard)
            }
        } else {
            val nowMs = System.currentTimeMillis()
            for (clip in activeClips) {
                val rowCard = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = dp(6)
                    }
                    setPadding(dp(10), dp(7), dp(6), dp(7))
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(9).toFloat()
                        setColor(panelButtonColor())
                        setStroke(
                            dp(1),
                            if (clip.isPinned) themeSpec.accentColor else Color.parseColor("#334155")
                        )
                    }
                }

                val textCol = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    isClickable = true
                    isFocusable = true
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply {
                        marginEnd = dp(6)
                    }
                    val rippleBg = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(6).toFloat()
                        setColor(Color.TRANSPARENT)
                    }
                    background = RippleDrawable(
                        ColorStateList.valueOf(Color.parseColor("#33FFFFFF")),
                        rippleBg,
                        null
                    )
                    setPadding(dp(4), dp(3), dp(4), dp(3))
                    setOnClickListener {
                        composer.reset()
                        currentInputConnection?.commitText(clip.text, 1)
                    }
                }

                val clipTextView = TextView(this).apply {
                    text = clip.text
                    setTextColor(panelTextColor())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    maxLines = 3
                    ellipsize = TextUtils.TruncateAt.END
                }
                textCol.addView(clipTextView)

                val metaView = TextView(this).apply {
                    text = if (clip.isPinned) {
                        "📌 Pinned"
                    } else {
                        "විනාඩි ${clipStore.remainingMinutes(clip, nowMs)} කින් මැකේ"
                    }
                    setTextColor(
                        if (clip.isPinned) themeSpec.accentColor else panelSubTextColor()
                    )
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                    setPadding(0, dp(2), 0, 0)
                }
                textCol.addView(metaView)
                rowCard.addView(textCol)

                val pinBtn = Button(this).apply {
                    text = "📌"
                    isAllCaps = false
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                    setPadding(0, 0, 0, 0)
                    minWidth = 0
                    minimumWidth = 0
                    minHeight = 0
                    minimumHeight = 0
                    stateListAnimator = null
                    contentDescription = if (clip.isPinned) "Unpin clip" else "Pin clip"
                    layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply {
                        marginEnd = dp(4)
                    }
                    val shape = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(6).toFloat()
                        setColor(if (clip.isPinned) themeSpec.accentColor else panelCardColor())
                    }
                    background = RippleDrawable(
                        ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                        shape,
                        null
                    )
                    setOnClickListener {
                        clipStore.togglePin(clip.id)
                        showOrRebuildClipboardPanel()
                    }
                }
                rowCard.addView(pinBtn)

                val deleteBtn = Button(this).apply {
                    text = "✕"
                    isAllCaps = false
                    setTextColor(panelSubTextColor())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setPadding(0, 0, 0, 0)
                    minWidth = 0
                    minimumWidth = 0
                    minHeight = 0
                    minimumHeight = 0
                    stateListAnimator = null
                    contentDescription = "Delete clip"
                    layoutParams = LinearLayout.LayoutParams(dp(34), dp(36))
                    val shape = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dp(6).toFloat()
                        setColor(panelCardColor())
                    }
                    background = RippleDrawable(
                        ColorStateList.valueOf(Color.parseColor("#40FFFFFF")),
                        shape,
                        null
                    )
                    setOnClickListener {
                        if (clip.text == currentClipboardTextOrNull()) {
                            lastIgnoredClipText = clip.text
                        }
                        clipStore.deleteClip(clip.id)
                        showOrRebuildClipboardPanel()
                    }
                }
                rowCard.addView(deleteBtn)
                listContainer.addView(rowCard)
            }
        }

        scrollView.addView(listContainer)
        panel.addView(scrollView)

        panel.addView(buildSecondaryPanelBottomBar {
            isClipboardView = false
            syncUiVisibility()
        })
        return panel
    }

    private fun hideSuggestions() {
        val controller = suggestionController
        if (controller != null) {
            controller.resetWordAndShowIcons()
        } else if (::topBarIconsContainer.isInitialized && ::suggestionBarContainer.isInitialized) {
            SuggestionTopBarHelper.showTopBarIcons(topBarIconsContainer, suggestionBarContainer)
        }
    }

    private fun refreshSuggestions() {
        val controller = suggestionController ?: return
        if (isEmojiView || isGifView || isClipboardView || currentMode == Mode.SYMBOLS) {
            controller.resetWordAndShowIcons()
            return
        }
        controller.refreshFromInputConnection(
            inputConnection = currentInputConnection,
            isEnglishMode = currentMode == Mode.ENGLISH,
            isFmMode = isFmMode
        )
    }

    private fun onKeyPress(key: String) {
        val ic = currentInputConnection ?: return

        if (key != "SHIFT") {
            shiftTapCount = 0
        }

        when (key) {
            "SHIFT" -> {
                if (isCapsLock) {
                    isCapsLock = false
                    isShift = false
                    shiftTapCount = 0
                } else if (currentMode == Mode.ENGLISH) {
                    val now = System.currentTimeMillis()
                    shiftTapCount = if (now - lastShiftTapTimeMs <= SHIFT_TRIPLE_TAP_WINDOW_MS) {
                        shiftTapCount + 1
                    } else {
                        1
                    }
                    lastShiftTapTimeMs = now
                    if (shiftTapCount >= 3) {
                        isCapsLock = true
                        isShift = true
                        shiftTapCount = 0
                    } else {
                        isShift = !isShift
                    }
                } else {
                    shiftTapCount = 0
                    isShift = !isShift
                }
                syncUiVisibility()
            }
            "?123" -> {
                composer.reset()
                isShift = false
                isCapsLock = false
                currentMode = Mode.SYMBOLS
                hideSuggestions()
                syncUiVisibility()
            }
            "ABC" -> {
                composer.reset()
                isShift = false
                isCapsLock = false
                currentMode = Mode.ENGLISH
                lastLanguageMode = Mode.ENGLISH
                hideSuggestions()
                syncUiVisibility()
            }
            "LANG" -> {
                composer.reset()
                isShift = false
                isCapsLock = false
                currentMode = if (currentMode == Mode.SINHALA) Mode.ENGLISH else Mode.SINHALA
                lastLanguageMode = currentMode
                hideSuggestions()
                syncUiVisibility()
            }
            "SPACE" -> {
                composer.reset()
                ic.commitText(" ", 1)
                hideSuggestions()
            }
            "ENTER" -> {
                composer.reset()
                val action = EnterActionResolver.resolve(currentInputEditorInfo)
                currentEnterAction = action
                EnterActionResolver.dispatchAction(
                    ic = ic,
                    action = action,
                    sendDefaultOrEnterKey = {
                        if (!sendDefaultEditorAction(true)) {
                            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
                        }
                    }
                )
                hideSuggestions()
            }
            "," -> {
                composer.reset()
                val outComma = if (isFmMode && currentMode == Mode.SINHALA) "\"" else ","
                ic.commitText(outComma, 1)
                if (isShift && !isCapsLock && currentMode != Mode.SYMBOLS) {
                    isShift = false
                    syncUiVisibility()
                }
                hideSuggestions()
            }
            "." -> {
                composer.reset()
                val outPeriod = if (isFmMode && currentMode != Mode.ENGLISH) "'" else "."
                ic.commitText(outPeriod, 1)
                if (isShift && !isCapsLock && currentMode != Mode.SYMBOLS) {
                    isShift = false
                    syncUiVisibility()
                }
                hideSuggestions()
            }
            "BACK" -> {
                val backAction = composer.backspace(isFmMode)
                if (backAction != null) {
                    applyCommitAction(ic, backAction)
                    refreshSuggestions()
                } else {
                    composer.reset()
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                    uiHandler.postDelayed({ refreshSuggestions() }, 25L)
                }
            }
            else -> {
                if (currentMode == Mode.SYMBOLS && isFmMode) {
                    val mappedSym = FmKeyboardLayouts.FM_SYMBOL_OUTPUT_HINTS[key] ?: key
                    ic.commitText(mappedSym, 1)
                    if (isShift && !isCapsLock) {
                        isShift = false
                        syncUiVisibility()
                    }
                    hideSuggestions()
                    return
                }
                if (currentMode != Mode.SINHALA) {
                    val uppercase = currentMode == Mode.ENGLISH && (isShift || isCapsLock)
                    val out = if (uppercase) key.uppercase() else key
                    ic.commitText(out, 1)
                    if (isShift && !isCapsLock && currentMode != Mode.SYMBOLS) {
                        isShift = false
                        syncUiVisibility()
                    }
                    if (currentMode == Mode.ENGLISH) {
                        refreshSuggestions()
                    } else {
                        hideSuggestions()
                    }
                    return
                }

                val action = composer.processKey(key, isFmMode)
                applyCommitAction(ic, action)

                if (isShift) {
                    isShift = false
                    syncUiVisibility()
                }
                refreshSuggestions()
            }
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            resources.displayMetrics
        ).roundToInt()

    private fun sp(value: Float): Float =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            value,
            resources.displayMetrics
        )

    companion object {
        private val SPECIAL_KEYS = setOf("SHIFT", "BACK", "?123", "ABC", "ENTER", "LANG")
        private val BORDERLESS_KEYS = setOf("SHIFT", "BACK", "?123", "ABC", "LANG", ",", ".", "ENTER")
        private const val PREFS_NAME = KeyboardThemeRepository.PREFS_NAME
        private const val KEY_LOADED_EMOJIS = "loaded_emojis"
        private const val EMOJI_SEPARATOR = "\t"
        private const val MAX_LOADED_EMOJIS = 20
        private const val LONG_PRESS_TIMEOUT_MS = 280L
        private const val SHIFT_TRIPLE_TAP_WINDOW_MS = 1000L
        private const val BACK_REPEAT_DELAY_MS = 300L
        private const val BACK_REPEAT_INTERVAL_MS = 45L
        private const val SPACE_REPEAT_DELAY_MS = 350L
        private const val SPACE_REPEAT_INTERVAL_MS = 65L
    }
}
