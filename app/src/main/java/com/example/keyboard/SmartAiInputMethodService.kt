package com.example.keyboard

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputType
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.ClipboardDatabase
import com.example.data.local.ClipboardItem
import com.example.data.local.ClipboardRepository
import com.example.settings.BanglaLayoutType
import com.example.settings.KeyboardLanguage
import com.example.settings.KeyboardPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Real system-wide Android InputMethodService for Smart AI Keyboard.
 * Supports offline Bangla (Alphabetical, Phonetic, Probhat), English QWERTY,
 * numeric/symbol layouts, inline emoji picker, privacy-safe local clipboard history,
 * customizable themes, vibration/sound feedback, and built-in voice typing.
 */
class SmartAiInputMethodService : InputMethodService() {

    private enum class KeyboardPage { LETTERS, SYMBOLS_1, SYMBOLS_2, EMOJI, CLIPBOARD, LAYOUTS, AI_QUICK }
    private enum class ShiftState { OFF, ON, CAPS }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var prefs: KeyboardPreferences
    private lateinit var clipboardRepo: ClipboardRepository
    private var clipboardManager: ClipboardManager? = null
    private var audioManager: AudioManager? = null

    private var activeLanguage: KeyboardLanguage = KeyboardLanguage.BANGLA
    private var activePage: KeyboardPage = KeyboardPage.LETTERS
    private var shiftState: ShiftState = ShiftState.OFF
    private var emojiCategoryIndex: Int = 0
    private var isPasswordField: Boolean = false
    private var phoneticBuffer = StringBuilder()

    private var rootContainer: LinearLayout? = null
    private var stripContainer: FrameLayout? = null
    private var bodyContainer: FrameLayout? = null
    private var banglaTypeface: Typeface? = null
    private var uiTypeface: Typeface? = null

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListeningVoice: Boolean = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private var backspaceRunnable: Runnable? = null

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        captureCurrentClipboardIfAllowed()
    }

    override fun onCreate() {
        super.onCreate()
        prefs = KeyboardPreferences.getInstance(this)
        val settings = prefs.snapshot()
        activeLanguage = settings.defaultLanguage
        clipboardRepo = ClipboardRepository(ClipboardDatabase.getInstance(this).clipboardDao())
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        clipboardManager?.addPrimaryClipChangedListener(clipListener)

        banglaTypeface = try {
            ResourcesCompat.getFont(this, R.font.noto_sans_bengali)
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
        uiTypeface = try {
            ResourcesCompat.getFont(this, R.font.plus_jakarta_sans)
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
    }

    override fun onDestroy() {
        stopVoiceTyping()
        clipboardManager?.removePrimaryClipChangedListener(clipListener)
        stopBackspaceRepeat()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setPadding(0, dp(2), 0, dp(6))
        }
        rootContainer = root
        val strip = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(42)
            )
        }
        stripContainer = strip
        val body = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        bodyContainer = body
        root.addView(strip)
        root.addView(body)
        rebuildKeyboard()
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val settings = prefs.snapshot()
        phoneticBuffer.clear()
        isPasswordField = isSensitiveEditor(info)
        activePage = when (info?.inputType?.and(InputType.TYPE_MASK_CLASS)) {
            InputType.TYPE_CLASS_NUMBER,
            InputType.TYPE_CLASS_PHONE -> KeyboardPage.SYMBOLS_1
            else -> KeyboardPage.LETTERS
        }
        if (isPasswordField && activeLanguage == KeyboardLanguage.BANGLA) {
            activeLanguage = KeyboardLanguage.ENGLISH
        } else if (!restarting && !isPasswordField) {
            activeLanguage = settings.defaultLanguage
        }
        if (settings.autoCapitalize && activeLanguage == KeyboardLanguage.ENGLISH && !isPasswordField) {
            val caps = currentInputConnection?.getCursorCapsMode(info?.inputType ?: 0) ?: 0
            shiftState = if (caps != 0) ShiftState.ON else ShiftState.OFF
        } else {
            shiftState = ShiftState.OFF
        }
        rebuildKeyboard()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        stopVoiceTyping()
        stopBackspaceRepeat()
        phoneticBuffer.clear()
    }

    private fun isSensitiveEditor(info: EditorInfo?): Boolean {
        if (info == null) return false
        val type = info.inputType
        val inputClass = type and InputType.TYPE_MASK_CLASS
        val variation = type and InputType.TYPE_MASK_VARIATION
        if (inputClass == InputType.TYPE_CLASS_TEXT) {
            return variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        }
        if (inputClass == InputType.TYPE_CLASS_NUMBER) {
            return variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        return false
    }

    private fun captureCurrentClipboardIfAllowed() {
        if (isPasswordField) return
        val settings = prefs.snapshot()
        if (!settings.clipboardEnabled) return
        val clip: ClipData = clipboardManager?.primaryClip ?: return
        if (clip.itemCount <= 0) return
        val text = clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
        if (text.isBlank()) return
        // Avoid storing obvious OTP-free sensitive extras if marked sensitive on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val isSensitive = clip.description.extras?.getBoolean("android.content.extra.IS_SENSITIVE", false) ?: false
            if (isSensitive) return
        }
        serviceScope.launch(Dispatchers.IO) {
            clipboardRepo.recordClip(text)
        }
    }

    private fun currentTheme(): KeyboardThemeSpec =
        KeyboardThemes.byId(prefs.snapshot().themeId)

    private fun rebuildKeyboard() {
        val root = rootContainer ?: return
        val theme = currentTheme()
        root.setBackgroundColor(theme.backgroundColor)
        renderTopStrip(theme)
        renderBody(theme)
    }

    private fun renderTopStrip(theme: KeyboardThemeSpec) {
        val strip = stripContainer ?: return
        strip.removeAllViews()
        strip.setBackgroundColor(theme.toolbarColor)

        if (isListeningVoice) {
            val listeningRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), 0, dp(12), 0)
            }
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#EF4444"))
                }
                layoutParams = LinearLayout.LayoutParams(dp(10), dp(10)).apply {
                    marginEnd = dp(8)
                }
            }
            val label = TextView(this).apply {
                text = if (activeLanguage == KeyboardLanguage.BANGLA) "শুনছি... বাংলায় বলুন" else "Listening... Speak now"
                setTextColor(theme.textColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = banglaTypeface
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val stopBtn = TextView(this).apply {
                text = "Stop"
                setTextColor(theme.actionKeyTextColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.create(uiTypeface, Typeface.BOLD)
                setPadding(dp(14), dp(6), dp(14), dp(6))
                background = roundedDrawable(theme.accentColor, 16f)
                setOnClickListener {
                    playFeedback()
                    stopVoiceTyping()
                }
            }
            listeningRow.addView(dot)
            listeningRow.addView(label)
            listeningRow.addView(stopBtn)
            strip.addView(listeningRow)
            return
        }

        // If phonetic buffer has pending letters, show live Bangla suggestions right in the strip
        if (phoneticBuffer.isNotEmpty() && activeLanguage == KeyboardLanguage.BANGLA && activePage == KeyboardPage.LETTERS) {
            val suggestions = BanglaPhoneticEngine.suggestionsFor(phoneticBuffer.toString())
            val hsv = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), 0, dp(8), 0)
            }
            suggestions.forEachIndexed { idx, word ->
                val pill = TextView(this).apply {
                    text = word
                    typeface = if (idx == 0) Typeface.create(banglaTypeface, Typeface.BOLD) else banglaTypeface
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTextColor(if (idx == 0) theme.accentColor else theme.textColor)
                    setPadding(dp(14), dp(6), dp(14), dp(6))
                    background = roundedDrawable(
                        if (idx == 0) theme.keyColor else theme.specialKeyColor,
                        16f
                    )
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = dp(6) }
                    setOnClickListener {
                        playFeedback()
                        commitPhoneticSuggestion(word)
                    }
                }
                row.addView(pill)
            }
            hsv.addView(row)
            strip.addView(hsv)
            return
        }

        // Standard utility toolbar matching the dark teal aesthetic
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), 0, dp(6), 0)
        }

        fun toolbarButton(
            iconRes: Int,
            desc: String,
            highlighted: Boolean = false,
            onClick: () -> Unit
        ): FrameLayout {
            return FrameLayout(this).apply {
                contentDescription = desc
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                setOnClickListener {
                    playFeedback()
                    onClick()
                }
                val bg = FrameLayout(this@SmartAiInputMethodService).apply {
                    layoutParams = FrameLayout.LayoutParams(dp(36), dp(32), Gravity.CENTER)
                    background = roundedDrawable(
                        if (highlighted) theme.keyPressedColor else Color.TRANSPARENT,
                        12f
                    )
                }
                val iv = ImageView(this@SmartAiInputMethodService).apply {
                    setImageResource(iconRes)
                    setColorFilter(if (highlighted) theme.accentColor else theme.subTextColor)
                    layoutParams = FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER)
                }
                bg.addView(iv)
                addView(bg)
            }
        }

        bar.addView(toolbarButton(android.R.drawable.ic_dialog_dialer, "Layouts", activePage == KeyboardPage.LAYOUTS) {
            activePage = if (activePage == KeyboardPage.LAYOUTS) KeyboardPage.LETTERS else KeyboardPage.LAYOUTS
            rebuildKeyboard()
        })
        bar.addView(toolbarButton(android.R.drawable.ic_menu_edit, "Clipboard", activePage == KeyboardPage.CLIPBOARD) {
            activePage = if (activePage == KeyboardPage.CLIPBOARD) KeyboardPage.LETTERS else KeyboardPage.CLIPBOARD
            rebuildKeyboard()
        })

        // Center Brand / AI Quick trigger pill
        val centerBtn = FrameLayout(this).apply {
            contentDescription = "Smart AI Quick Tools"
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.3f)
            setOnClickListener {
                playFeedback()
                activePage = if (activePage == KeyboardPage.AI_QUICK) KeyboardPage.LETTERS else KeyboardPage.AI_QUICK
                rebuildKeyboard()
            }
        }
        val brandPill = TextView(this).apply {
            text = "✦ Smart AI"
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(if (activePage == KeyboardPage.AI_QUICK) theme.actionKeyTextColor else theme.accentColor)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(5), dp(12), dp(5))
            background = roundedDrawable(
                if (activePage == KeyboardPage.AI_QUICK) theme.accentColor else theme.specialKeyColor,
                14f
            )
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }
        centerBtn.addView(brandPill)
        bar.addView(centerBtn)

        bar.addView(toolbarButton(android.R.drawable.ic_menu_preferences, "Settings") {
            launchAppScreen("settings")
        })
        bar.addView(toolbarButton(android.R.drawable.ic_btn_speak_now, "Voice typing", isListeningVoice) {
            startVoiceTyping()
        })

        strip.addView(bar)
    }

    private fun renderBody(theme: KeyboardThemeSpec) {
        val body = bodyContainer ?: return
        body.removeAllViews()
        when (activePage) {
            KeyboardPage.LETTERS -> renderLettersPage(body, theme)
            KeyboardPage.SYMBOLS_1 -> renderSymbolsPage1(body, theme)
            KeyboardPage.SYMBOLS_2 -> renderSymbolsPage2(body, theme)
            KeyboardPage.EMOJI -> renderEmojiPage(body, theme)
            KeyboardPage.CLIPBOARD -> renderClipboardPage(body, theme)
            KeyboardPage.LAYOUTS -> renderLayoutsPage(body, theme)
            KeyboardPage.AI_QUICK -> renderAiQuickPage(body, theme)
        }
    }

    private fun renderLettersPage(body: FrameLayout, theme: KeyboardThemeSpec) {
        val settings = prefs.snapshot()
        val keyH = dp((44 * settings.keyHeightScale).toInt().coerceIn(38, 56))
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3), dp(3), dp(3), dp(2))
        }

        if (settings.showNumberRow) {
            val digits = if (activeLanguage == KeyboardLanguage.BANGLA) KeyboardLayouts.numberRowBn else KeyboardLayouts.numberRowEn
            container.addView(makeKeyRow(digits, theme, dp(34), textSizeSp = 15f))
        }

        if (activeLanguage == KeyboardLanguage.BANGLA) {
            when (settings.banglaLayout) {
                BanglaLayoutType.ALPHABETICAL -> {
                    // Quick kar (vowel sign) bar directly above Bangla alphabetical keys
                    container.addView(makeScrollableKarStrip(theme))
                    val bnKeyH = dp((38 * settings.keyHeightScale).toInt().coerceIn(33, 48))
                    container.addView(makeKeyRow(KeyboardLayouts.banglaAlphaRow1, theme, bnKeyH, textSizeSp = 17f, isBangla = true))
                    container.addView(makeKeyRow(KeyboardLayouts.banglaAlphaRow2, theme, bnKeyH, textSizeSp = 17f, isBangla = true))
                    container.addView(makeKeyRow(KeyboardLayouts.banglaAlphaRow3, theme, bnKeyH, textSizeSp = 17f, isBangla = true))
                    container.addView(makeKeyRow(KeyboardLayouts.banglaAlphaRow4, theme, bnKeyH, textSizeSp = 17f, isBangla = true))
                    container.addView(makeBanglaBottomLetterRow(theme, bnKeyH))
                }
                BanglaLayoutType.PHONETIC -> {
                    container.addView(makeKeyRow(KeyboardLayouts.englishRow1, theme, keyH, isPhonetic = true))
                    container.addView(makeKeyRow(KeyboardLayouts.englishRow2, theme, keyH, horizontalPadDp = 16, isPhonetic = true))
                    container.addView(makeShiftLetterBackspaceRow(KeyboardLayouts.englishRow3, theme, keyH, isPhonetic = true))
                }
                BanglaLayoutType.PROBHAT -> {
                    val shifted = shiftState != ShiftState.OFF
                    val r1 = if (shifted) KeyboardLayouts.probhatShiftRow1 else KeyboardLayouts.probhatRow1
                    val r2 = if (shifted) KeyboardLayouts.probhatShiftRow2 else KeyboardLayouts.probhatRow2
                    val r3 = if (shifted) KeyboardLayouts.probhatShiftRow3 else KeyboardLayouts.probhatRow3
                    container.addView(makeKeyRow(r1, theme, keyH, textSizeSp = 18f, isBangla = true))
                    container.addView(makeKeyRow(r2, theme, keyH, horizontalPadDp = 14, textSizeSp = 18f, isBangla = true))
                    container.addView(makeShiftLetterBackspaceRow(r3, theme, keyH, textSizeSp = 18f, isBangla = true))
                }
            }
        } else {
            val isUpper = shiftState != ShiftState.OFF
            val r1 = KeyboardLayouts.englishRow1.map { if (isUpper) it.uppercase() else it }
            val r2 = KeyboardLayouts.englishRow2.map { if (isUpper) it.uppercase() else it }
            val r3 = KeyboardLayouts.englishRow3.map { if (isUpper) it.uppercase() else it }
            container.addView(makeKeyRow(r1, theme, keyH))
            container.addView(makeKeyRow(r2, theme, keyH, horizontalPadDp = 16))
            container.addView(makeShiftLetterBackspaceRow(r3, theme, keyH))
        }

        container.addView(makeBottomControlRow(theme, dp((46 * settings.keyHeightScale).toInt().coerceIn(40, 56))))
        body.addView(container)
    }

    private fun makeScrollableKarStrip(theme: KeyboardThemeSpec): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(34)
            )
            setPadding(dp(2), 0, dp(2), dp(2))
        }
        KeyboardLayouts.banglaKarBar.forEach { kar ->
            val key = TextView(this).apply {
                text = "◌$kar"
                typeface = banglaTypeface
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setTextColor(theme.accentColor)
                background = keyDrawable(theme.specialKeyColor, theme.keyPressedColor, 6f)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = dp(1)
                    marginEnd = dp(1)
                }
                setOnClickListener {
                    playFeedback()
                    commitTextSafe(kar)
                }
            }
            row.addView(key)
        }
        return row
    }

    private fun makeBanglaBottomLetterRow(theme: KeyboardThemeSpec, heightPx: Int): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                heightPx + dp(4)
            )
            setPadding(0, dp(2), 0, dp(2))
        }
        KeyboardLayouts.banglaAlphaRow5.forEach { ch ->
            row.addView(createCharKey(ch, theme, 1f, 17f, isBangla = true, isPhonetic = false))
        }
        row.addView(createBackspaceKey(theme, 1.45f))
        return row
    }

    private fun renderSymbolsPage1(body: FrameLayout, theme: KeyboardThemeSpec) {
        val keyH = dp((46 * prefs.snapshot().keyHeightScale).toInt().coerceIn(40, 56))
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3), dp(4), dp(3), dp(2))
        }
        val nums = if (activeLanguage == KeyboardLanguage.BANGLA) KeyboardLayouts.numberRowBn else KeyboardLayouts.numberRowEn
        val row2 = if (activeLanguage == KeyboardLanguage.BANGLA) KeyboardLayouts.sym1Row2Bn else KeyboardLayouts.sym1Row2En
        container.addView(makeKeyRow(nums, theme, keyH, textSizeSp = 18f))
        container.addView(makeKeyRow(row2, theme, keyH, textSizeSp = 18f))
        val row3 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, keyH + dp(4))
            setPadding(0, dp(2), 0, dp(2))
        }
        row3.addView(createSpecialKey("=\\<", theme, 1.4f) {
            activePage = KeyboardPage.SYMBOLS_2
            rebuildKeyboard()
        })
        KeyboardLayouts.sym1Row3.forEach { ch ->
            row3.addView(createCharKey(ch, theme, 1f, 18f, isBangla = false, isPhonetic = false))
        }
        row3.addView(createBackspaceKey(theme, 1.4f))
        container.addView(row3)
        container.addView(makeBottomControlRow(theme, keyH, inSymbols = true))
        body.addView(container)
    }

    private fun renderSymbolsPage2(body: FrameLayout, theme: KeyboardThemeSpec) {
        val keyH = dp((46 * prefs.snapshot().keyHeightScale).toInt().coerceIn(40, 56))
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3), dp(4), dp(3), dp(2))
        }
        container.addView(makeKeyRow(KeyboardLayouts.sym2Row1, theme, keyH, textSizeSp = 17f))
        container.addView(makeKeyRow(KeyboardLayouts.sym2Row2, theme, keyH, textSizeSp = 17f))
        val row3 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, keyH + dp(4))
            setPadding(0, dp(2), 0, dp(2))
        }
        row3.addView(createSpecialKey("?123", theme, 1.4f) {
            activePage = KeyboardPage.SYMBOLS_1
            rebuildKeyboard()
        })
        KeyboardLayouts.sym2Row3.forEach { ch ->
            row3.addView(createCharKey(ch, theme, 1f, 17f, isBangla = false, isPhonetic = false))
        }
        row3.addView(createBackspaceKey(theme, 1.4f))
        container.addView(row3)
        container.addView(makeBottomControlRow(theme, keyH, inSymbols = true))
        body.addView(container)
    }

    private fun renderEmojiPage(body: FrameLayout, theme: KeyboardThemeSpec) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }
        // Category tab row
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(38))
        }
        KeyboardLayouts.emojiCategories.forEachIndexed { idx, (icon, _) ->
            val tab = TextView(this).apply {
                text = icon
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                background = roundedDrawable(
                    if (idx == emojiCategoryIndex) theme.keyPressedColor else Color.TRANSPARENT,
                    12f
                )
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                setOnClickListener {
                    playFeedback()
                    emojiCategoryIndex = idx
                    rebuildKeyboard()
                }
            }
            tabs.addView(tab)
        }
        container.addView(tabs)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(164))
        }
        val grid = GridLayout(this).apply {
            columnCount = 8
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        val emojis = KeyboardLayouts.emojiCategories[emojiCategoryIndex].second
        emojis.forEach { emoji ->
            val tv = TextView(this).apply {
                text = emoji
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
                setPadding(0, dp(6), 0, dp(6))
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(42)
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
                background = keyDrawable(Color.TRANSPARENT, theme.keyPressedColor, 8f)
                setOnClickListener {
                    playFeedback()
                    commitTextSafe(emoji)
                }
            }
            grid.addView(tv)
        }
        scroll.addView(grid)
        container.addView(scroll)

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42))
            setPadding(0, dp(4), 0, 0)
        }
        bottom.addView(createSpecialKey("ABC", theme, 1.4f) {
            activePage = KeyboardPage.LETTERS
            rebuildKeyboard()
        })
        bottom.addView(createSpecialKey(if (activeLanguage == KeyboardLanguage.BANGLA) "বাংলা" else "English", theme, 3.2f) {
            commitTextSafe(" ")
        })
        bottom.addView(createBackspaceKey(theme, 1.4f))
        container.addView(bottom)
        body.addView(container)
    }

    private fun renderClipboardPage(body: FrameLayout, theme: KeyboardThemeSpec) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(6))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(236)
            )
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), dp(6))
        }
        header.addView(TextView(this).apply {
            text = if (prefs.snapshot().clipboardEnabled) "Clipboard History (On-device)" else "Clipboard Paused"
            setTextColor(theme.textColor)
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        header.addView(TextView(this).apply {
            text = "Manage"
            setTextColor(theme.accentColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener {
                playFeedback()
                launchAppScreen("clipboard")
            }
        })
        container.addView(header)

        val listHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        scroll.addView(listHolder)
        container.addView(scroll)

        serviceScope.launch {
            val items: List<ClipboardItem> = withContext(Dispatchers.IO) { clipboardRepo.getRecentOnce() }
            listHolder.removeAllViews()
            if (isPasswordField) {
                listHolder.addView(makePanelMessage("Clipboard disabled in password fields for your privacy.", theme))
            } else if (items.isEmpty()) {
                listHolder.addView(makePanelMessage("Copy text anywhere to see it here. Stored locally only.", theme))
            } else {
                items.take(8).forEach { clip ->
                    val card = TextView(this@SmartAiInputMethodService).apply {
                        text = if (clip.pinned) "📌 ${clip.text}" else clip.text
                        maxLines = 2
                        ellipsize = TextUtils.TruncateAt.END
                        setTextColor(theme.textColor)
                        typeface = banglaTypeface
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        setPadding(dp(12), dp(10), dp(12), dp(10))
                        background = keyDrawable(theme.keyColor, theme.keyPressedColor, 10f)
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { bottomMargin = dp(6) }
                        setOnClickListener {
                            playFeedback()
                            commitTextSafe(clip.text)
                            activePage = KeyboardPage.LETTERS
                            rebuildKeyboard()
                        }
                    }
                    listHolder.addView(card)
                }
            }
        }

        container.addView(createSpecialKey("Back to keyboard", theme, 1f) {
            activePage = KeyboardPage.LETTERS
            rebuildKeyboard()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(38))
        })
        body.addView(container)
    }

    private fun renderLayoutsPage(body: FrameLayout, theme: KeyboardThemeSpec) {
        val settings = prefs.snapshot()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(236))
        }
        container.addView(TextView(this).apply {
            text = "Choose Keyboard Layout"
            setTextColor(theme.textColor)
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(dp(2), 0, dp(2), dp(8))
        })
        BanglaLayoutType.entries.forEach { layout ->
            val selected = activeLanguage == KeyboardLanguage.BANGLA && settings.banglaLayout == layout
            val card = TextView(this).apply {
                text = "${if (selected) "✓ " else ""}${layout.label}  —  ${layout.subtitle}"
                typeface = banglaTypeface
                setTextColor(if (selected) theme.actionKeyTextColor else theme.textColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = roundedDrawable(if (selected) theme.accentColor else theme.keyColor, 10f)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(6) }
                setOnClickListener {
                    playFeedback()
                    activeLanguage = KeyboardLanguage.BANGLA
                    prefs.setBanglaLayout(layout)
                    prefs.setDefaultLanguage(KeyboardLanguage.BANGLA)
                    phoneticBuffer.clear()
                    activePage = KeyboardPage.LETTERS
                    rebuildKeyboard()
                }
            }
            container.addView(card)
        }
        val engSelected = activeLanguage == KeyboardLanguage.ENGLISH
        container.addView(TextView(this).apply {
            text = "${if (engSelected) "✓ " else ""}English QWERTY  —  Standard US layout"
            setTextColor(if (engSelected) theme.actionKeyTextColor else theme.textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = roundedDrawable(if (engSelected) theme.accentColor else theme.keyColor, 10f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                playFeedback()
                activeLanguage = KeyboardLanguage.ENGLISH
                prefs.setDefaultLanguage(KeyboardLanguage.ENGLISH)
                phoneticBuffer.clear()
                activePage = KeyboardPage.LETTERS
                rebuildKeyboard()
            }
        })
        body.addView(container)
    }

    private fun renderAiQuickPage(body: FrameLayout, theme: KeyboardThemeSpec) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(236))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(8))
        }
        header.addView(TextView(this).apply {
            text = "✦ Quick Phrases & AI Writer"
            setTextColor(theme.textColor)
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        header.addView(TextView(this).apply {
            text = "Open AI Studio"
            setTextColor(theme.actionKeyTextColor)
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = roundedDrawable(theme.accentColor, 12f)
            setOnClickListener {
                playFeedback()
                launchAppScreen("ai_writer")
            }
        })
        container.addView(header)

        val phrases = if (activeLanguage == KeyboardLanguage.BANGLA) {
            BanglaPhoneticEngine.quickBanglaPhrases
        } else {
            BanglaPhoneticEngine.quickEnglishPhrases
        }
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        phrases.forEach { phrase ->
            col.addView(TextView(this).apply {
                text = phrase
                typeface = banglaTypeface
                setTextColor(theme.textColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setPadding(dp(14), dp(9), dp(14), dp(9))
                background = keyDrawable(theme.keyColor, theme.keyPressedColor, 10f)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(5) }
                setOnClickListener {
                    playFeedback()
                    commitTextSafe("$phrase ")
                    activePage = KeyboardPage.LETTERS
                    rebuildKeyboard()
                }
            })
        }
        scroll.addView(col)
        container.addView(scroll)
        container.addView(createSpecialKey("Back to keyboard", theme, 1f) {
            activePage = KeyboardPage.LETTERS
            rebuildKeyboard()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(36))
        })
        body.addView(container)
    }

    private fun makePanelMessage(msg: String, theme: KeyboardThemeSpec): TextView =
        TextView(this).apply {
            text = msg
            setTextColor(theme.subTextColor)
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }

    private fun makeKeyRow(
        keys: List<String>,
        theme: KeyboardThemeSpec,
        heightPx: Int,
        horizontalPadDp: Int = 0,
        textSizeSp: Float = 19f,
        isBangla: Boolean = false,
        isPhonetic: Boolean = false
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                heightPx + dp(4)
            )
            setPadding(dp(horizontalPadDp), dp(2), dp(horizontalPadDp), dp(2))
            keys.forEach { label ->
                addView(createCharKey(label, theme, 1f, textSizeSp, isBangla, isPhonetic))
            }
        }
    }

    private fun makeShiftLetterBackspaceRow(
        keys: List<String>,
        theme: KeyboardThemeSpec,
        heightPx: Int,
        textSizeSp: Float = 19f,
        isBangla: Boolean = false,
        isPhonetic: Boolean = false
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                heightPx + dp(4)
            )
            setPadding(0, dp(2), 0, dp(2))
            val shiftLabel = when (shiftState) {
                ShiftState.OFF -> "⇧"
                ShiftState.ON -> "⬆"
                ShiftState.CAPS -> "⇪"
            }
            addView(
                createSpecialKey(
                    shiftLabel,
                    theme,
                    1.45f,
                    active = shiftState != ShiftState.OFF
                ) {
                    shiftState = when (shiftState) {
                        ShiftState.OFF -> ShiftState.ON
                        ShiftState.ON -> ShiftState.CAPS
                        ShiftState.CAPS -> ShiftState.OFF
                    }
                    rebuildKeyboard()
                }
            )
            keys.forEach { label ->
                addView(createCharKey(label, theme, 1f, textSizeSp, isBangla, isPhonetic))
            }
            addView(createBackspaceKey(theme, 1.45f))
        }
    }

    private fun makeBottomControlRow(
        theme: KeyboardThemeSpec,
        heightPx: Int,
        inSymbols: Boolean = false
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                heightPx + dp(6)
            )
            setPadding(0, dp(3), 0, dp(3))

            // Mode switch (!?# / ABC)
            addView(createSpecialKey(if (inSymbols) "ABC" else "!?#", theme, 1.35f) {
                flushPhoneticIfNeeded()
                activePage = if (inSymbols) KeyboardPage.LETTERS else KeyboardPage.SYMBOLS_1
                rebuildKeyboard()
            })

            // Emoji key
            addView(createSpecialKey("☺", theme, 1.05f) {
                flushPhoneticIfNeeded()
                activePage = KeyboardPage.EMOJI
                rebuildKeyboard()
            })

            // Language switch button (long-press opens Android IME picker)
            val langBadge = if (activeLanguage == KeyboardLanguage.BANGLA) "🌐\nব" else "🌐\nEN"
            val langKey = TextView(this@SmartAiInputMethodService).apply {
                text = langBadge
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                setLineSpacing(0f, 0.85f)
                typeface = banglaTypeface
                setTextColor(theme.textColor)
                background = keyDrawable(theme.specialKeyColor, theme.keyPressedColor, 7f)
                contentDescription = "Switch Language"
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.15f).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
                setOnClickListener {
                    playFeedback()
                    switchLanguage()
                }
                setOnLongClickListener {
                    playFeedback()
                    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.showInputMethodPicker()
                    true
                }
            }
            addView(langKey)

            // Spacebar with active language & layout indicator
            val spaceLabel = when {
                activeLanguage == KeyboardLanguage.BANGLA && prefs.snapshot().banglaLayout == BanglaLayoutType.PHONETIC ->
                    "বাংলা ফোনেটিক"
                activeLanguage == KeyboardLanguage.BANGLA && prefs.snapshot().banglaLayout == BanglaLayoutType.PROBHAT ->
                    "বাংলা প্রভাত"
                activeLanguage == KeyboardLanguage.BANGLA ->
                    "বাংলা"
                else -> "English"
            }
            val spaceKey = TextView(this@SmartAiInputMethodService).apply {
                text = spaceLabel
                gravity = Gravity.CENTER
                typeface = banglaTypeface
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTextColor(theme.subTextColor)
                background = keyDrawable(theme.keyColor, theme.keyPressedColor, 7f)
                contentDescription = "Space"
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 3.8f).apply {
                    marginStart = dp(3)
                    marginEnd = dp(3)
                }
                setOnClickListener {
                    playFeedback()
                    if (phoneticBuffer.isNotEmpty() && activeLanguage == KeyboardLanguage.BANGLA) {
                        val best = BanglaPhoneticEngine.suggestionsFor(phoneticBuffer.toString()).firstOrNull()
                        commitPhoneticSuggestion(best ?: phoneticBuffer.toString())
                    } else {
                        commitTextSafe(" ")
                    }
                }
            }
            addView(spaceKey)

            // Danda / Period key
            val punc = if (activeLanguage == KeyboardLanguage.BANGLA) "।" else "."
            addView(createCharKey(punc, theme, 1.0f, 19f, isBangla = true, isPhonetic = false))

            // Enter / Action key with teal accent
            val actionIcon = resolveEnterLabel(currentInputEditorInfo)
            val enterKey = TextView(this@SmartAiInputMethodService).apply {
                text = actionIcon
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(theme.actionKeyTextColor)
                background = keyDrawable(theme.actionKeyColor, theme.keyPressedColor, 18f)
                contentDescription = "Enter"
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.45f).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
                setOnClickListener {
                    playFeedback()
                    flushPhoneticIfNeeded()
                    handleEnterKey()
                }
            }
            addView(enterKey)
        }
    }

    private fun createCharKey(
        label: String,
        theme: KeyboardThemeSpec,
        weight: Float,
        textSizeSp: Float,
        isBangla: Boolean,
        isPhonetic: Boolean
    ): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            typeface = if (isBangla) banglaTypeface else uiTypeface
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp)
            setTextColor(theme.textColor)
            background = keyDrawable(theme.keyColor, theme.keyPressedColor, 6f)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight).apply {
                marginStart = dp(2)
                marginEnd = dp(2)
            }
            setOnClickListener {
                playFeedback()
                if (isPhonetic && activeLanguage == KeyboardLanguage.BANGLA) {
                    val ch = if (shiftState != ShiftState.OFF) label.uppercase() else label
                    phoneticBuffer.append(ch)
                    currentInputConnection?.setComposingText(
                        BanglaPhoneticEngine.transliterate(phoneticBuffer.toString()),
                        1
                    )
                    if (shiftState == ShiftState.ON) {
                        shiftState = ShiftState.OFF
                        rebuildKeyboard()
                    } else {
                        renderTopStrip(currentTheme())
                    }
                } else {
                    commitTextSafe(label)
                    if (shiftState == ShiftState.ON && activeLanguage == KeyboardLanguage.ENGLISH) {
                        shiftState = ShiftState.OFF
                        rebuildKeyboard()
                    }
                }
            }
        }
    }

    private fun createSpecialKey(
        label: String,
        theme: KeyboardThemeSpec,
        weight: Float,
        active: Boolean = false,
        onClick: () -> Unit
    ): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(if (active) theme.actionKeyTextColor else theme.textColor)
            background = keyDrawable(
                if (active) theme.accentColor else theme.specialKeyColor,
                theme.keyPressedColor,
                7f
            )
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight).apply {
                marginStart = dp(2)
                marginEnd = dp(2)
            }
            setOnClickListener {
                playFeedback()
                onClick()
            }
        }
    }

    private fun createBackspaceKey(theme: KeyboardThemeSpec, weight: Float): TextView {
        return TextView(this).apply {
            text = "⌫"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(theme.textColor)
            background = keyDrawable(theme.specialKeyColor, theme.keyPressedColor, 7f)
            contentDescription = "Backspace"
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight).apply {
                marginStart = dp(2)
                marginEnd = dp(2)
            }
            setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.isPressed = true
                        playFeedback()
                        handleBackspace()
                        startBackspaceRepeat()
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.isPressed = false
                        stopBackspaceRepeat()
                        true
                    }
                    else -> false
                }
            }
        }
    }

    private fun startBackspaceRepeat() {
        stopBackspaceRepeat()
        val runnable = object : Runnable {
            override fun run() {
                handleBackspace()
                mainHandler.postDelayed(this, 65L)
            }
        }
        backspaceRunnable = runnable
        mainHandler.postDelayed(runnable, 380L)
    }

    private fun stopBackspaceRepeat() {
        backspaceRunnable?.let { mainHandler.removeCallbacks(it) }
        backspaceRunnable = null
    }

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        if (phoneticBuffer.isNotEmpty()) {
            phoneticBuffer.deleteCharAt(phoneticBuffer.length - 1)
            if (phoneticBuffer.isEmpty()) {
                ic.setComposingText("", 1)
                ic.finishComposingText()
            } else {
                ic.setComposingText(BanglaPhoneticEngine.transliterate(phoneticBuffer.toString()), 1)
            }
            renderTopStrip(currentTheme())
            return
        }
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
    }

    private fun commitPhoneticSuggestion(word: String) {
        val ic = currentInputConnection ?: return
        ic.commitText("$word ", 1)
        if (!isPasswordField) {
            prefs.incrementTypedCount(word.length + 1)
        }
        phoneticBuffer.clear()
        renderTopStrip(currentTheme())
    }

    private fun flushPhoneticIfNeeded() {
        if (phoneticBuffer.isEmpty()) return
        val word = BanglaPhoneticEngine.transliterate(phoneticBuffer.toString())
        currentInputConnection?.commitText(word, 1)
        phoneticBuffer.clear()
    }

    private fun commitTextSafe(text: String) {
        val ic: InputConnection = currentInputConnection ?: return
        ic.commitText(text, 1)
        if (!isPasswordField) {
            prefs.incrementTypedCount(text.length)
        }
    }

    private fun switchLanguage() {
        flushPhoneticIfNeeded()
        activeLanguage = if (activeLanguage == KeyboardLanguage.BANGLA) {
            KeyboardLanguage.ENGLISH
        } else {
            KeyboardLanguage.BANGLA
        }
        prefs.setDefaultLanguage(activeLanguage)
        activePage = KeyboardPage.LETTERS
        shiftState = ShiftState.OFF
        rebuildKeyboard()
    }

    private fun handleEnterKey() {
        val ic = currentInputConnection ?: return
        val info = currentInputEditorInfo
        val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        val hasAction = action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED &&
            (info?.imeOptions?.and(EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0)
        if (hasAction) {
            ic.performEditorAction(action)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
    }

    private fun resolveEnterLabel(info: EditorInfo?): String {
        return when (info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)) {
            EditorInfo.IME_ACTION_SEARCH -> "⌕"
            EditorInfo.IME_ACTION_SEND -> "➤"
            EditorInfo.IME_ACTION_GO -> "→"
            EditorInfo.IME_ACTION_DONE -> "✓"
            else -> "↵"
        }
    }

    private fun startVoiceTyping() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Grant Microphone permission in Smart AI Keyboard", Toast.LENGTH_SHORT).show()
            launchAppScreen("voice")
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Speech recognition not available on this device", Toast.LENGTH_SHORT).show()
            return
        }
        stopVoiceTyping()
        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer = recognizer
            val langTag = if (activeLanguage == KeyboardLanguage.BANGLA) "bn-BD" else "en-US"
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListeningVoice = true
                    renderTopStrip(currentTheme())
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListeningVoice = false
                    renderTopStrip(currentTheme())
                }
                override fun onError(error: Int) {
                    isListeningVoice = false
                    renderTopStrip(currentTheme())
                }
                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!text.isNullOrBlank()) {
                        commitTextSafe("$text ")
                    }
                    isListeningVoice = false
                    renderTopStrip(currentTheme())
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            recognizer.startListening(intent)
        } catch (_: Exception) {
            isListeningVoice = false
            renderTopStrip(currentTheme())
        }
    }

    private fun stopVoiceTyping() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        if (isListeningVoice) {
            isListeningVoice = false
            renderTopStrip(currentTheme())
        }
    }

    private fun launchAppScreen(route: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("target_route", route)
        }
        startActivity(intent)
    }

    private fun playFeedback() {
        val settings = prefs.snapshot()
        if (settings.vibrateOnKey) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator?.vibrate(
                        VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        v?.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        v?.vibrate(18L)
                    }
                }
            } catch (_: Exception) {
                rootContainer?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
        }
        if (settings.soundOnKey) {
            try {
                audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.5f)
            } catch (_: Exception) {
            }
        }
    }

    private fun keyDrawable(normalColor: Int, pressedColor: Int, radiusDp: Float): StateListDrawable {
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), roundedDrawable(pressedColor, radiusDp))
            addState(intArrayOf(), roundedDrawable(normalColor, radiusDp))
        }
    }

    private fun roundedDrawable(color: Int, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadius = dp(radiusDp.toInt()).toFloat()
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
}
