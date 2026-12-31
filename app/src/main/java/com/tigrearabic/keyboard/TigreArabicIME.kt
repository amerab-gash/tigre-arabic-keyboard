package com.tigrearabic.keyboard

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat

class TigreArabicIME : InputMethodService() {

    private enum class KeyboardMode {
        ARABIC,
        SYMBOLS,
        EMOJI
    }

    private val prefsName = "tigre_kb_prefs"
    private val mainHandler = Handler(Looper.getMainLooper())

    private var mode = KeyboardMode.ARABIC
    private var showAjamiRow = true
    private var isListening = false
    private var statusMessage: String? = null
    private var speechRecognizer: SpeechRecognizer? = null

    private lateinit var rootContainer: LinearLayout
    private var suggestionRow: LinearLayout? = null
    private var statusView: TextView? = null
    private var micButton: Button? = null

    private val harakatKeys = listOf("َ", "ُ", "ِ", "ْ", "ّ", "ێ", "ۉ", "ا", "أ", "إ", "آ", "ً", "ٌ", "ٍ", "ء")
    private val ajamiExtraKeys = listOf("گ", "ݣ", "چ", "چّ", "پ", "پّ", "ڤ", "ژ", "ڽ", "ة", "ى")

    private val arabicRow1 = listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج")
    private val arabicRow2 = listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط")
    private val arabicRow3 = listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ", "د", "ذ")

    private val symRow1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    private val symRow2 = listOf("١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "٠")
    private val symRow3 = listOf("،", "؟", "؛", ".", "!", ":", "-", "_", "(", ")")

    private val emojiRow1 = listOf("😊", "😂", "❤️", "🙏", "👍", "👏", "🤲", "🌙", "✨")
    private val emojiRow2 = listOf("😍", "🥰", "😢", "🔥", "🎉", "💯", "🌹", "☀️", "⭐")
    private val emojiRow3 = listOf("☕", "🍞", "💧", "🏠", "📱", "📚", "🇸🇩", "🇪🇷", "✅")

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    private fun bgDrawable(hex: String, radiusDp: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(hex))
            cornerRadius = dp(radiusDp).toFloat()
        }
    }

    private fun isHapticEnabled(): Boolean =
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).getBoolean("haptic_enabled", true)

    private fun isSuggestionsEnabled(): Boolean =
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).getBoolean("suggestions_enabled", true)

    private fun getVoiceLang(): String =
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).getString("voice_lang", "ar-SD") ?: "ar-SD"

    override fun onCreateInputView(): View {
        showAjamiRow = getSharedPreferences(prefsName, Context.MODE_PRIVATE).getBoolean("ajami_default", true)
        rootContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#082E23"))
            setPadding(dp(4), dp(5), dp(4), dp(10))
        }
        renderKeyboard()
        return rootContainer
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (::rootContainer.isInitialized) {
            renderKeyboard()
            updateSuggestions()
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        stopVoiceListening()
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        stopVoiceListening()
        speechRecognizer?.destroy()
        speechRecognizer = null
        super.onDestroy()
    }

    private fun haptic(view: View) {
        if (isHapticEnabled()) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    private fun getCurrentWordBeforeCursor(): String {
        val before = currentInputConnection?.getTextBeforeCursor(32, 0)?.toString() ?: return ""
        val idx = before.lastIndexOfAny(charArrayOf(' ', '\n', '\t', '،', '؟', '؛', '.', '!', ':'))
        return if (idx >= 0) before.substring(idx + 1) else before
    }

    private fun commitText(text: String, view: View) {
        haptic(view)
        if (text == " " || text == "\n") {
            val prevWord = getCurrentWordBeforeCursor()
            if (prevWord.length >= 2) {
                TigreSuggestions.learnWord(this, prevWord)
            }
        }
        currentInputConnection?.commitText(text, 1)
        updateSuggestions()
    }

    private fun applySuggestion(word: String, view: View) {
        haptic(view)
        val ic = currentInputConnection ?: return
        val current = getCurrentWordBeforeCursor()
        if (current.isNotEmpty()) {
            ic.deleteSurroundingText(current.length, 0)
        }
        ic.commitText("$word ", 1)
        TigreSuggestions.learnWord(this, word)
        updateSuggestions()
    }

    private fun deleteOne(view: View) {
        haptic(view)
        currentInputConnection?.deleteSurroundingText(1, 0)
        updateSuggestions()
    }

    private fun deleteWholeWord(view: View) {
        haptic(view)
        val ic = currentInputConnection ?: return
        val current = getCurrentWordBeforeCursor()
        if (current.isNotEmpty()) {
            ic.deleteSurroundingText(current.length, 0)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
        updateSuggestions()
    }

    private fun pasteFromClipboard(view: View) {
        haptic(view)
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val item = cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
        if (!item.isNullOrEmpty()) {
            currentInputConnection?.commitText(item, 1)
            setStatus("Pasted")
        } else {
            setStatus("Clipboard empty")
        }
        updateSuggestions()
    }

    private fun openSettings(view: View) {
        haptic(view)
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun sendEnter(view: View) {
        haptic(view)
        val prevWord = getCurrentWordBeforeCursor()
        if (prevWord.length >= 2) {
            TigreSuggestions.learnWord(this, prevWord)
        }
        val ic = currentInputConnection ?: return
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        updateSuggestions()
    }

    private fun setStatus(msg: String?, autoClearMs: Long = 2400L) {
        statusMessage = msg
        mainHandler.post {
            statusView?.text = msg ?: ""
            statusView?.visibility = if (msg.isNullOrEmpty()) View.GONE else View.VISIBLE
            updateMicAppearance()
        }
        if (msg != null && autoClearMs > 0L) {
            mainHandler.postDelayed({
                if (statusMessage == msg && !isListening) {
                    statusMessage = null
                    statusView?.visibility = View.GONE
                }
            }, autoClearMs)
        }
    }

    private fun updateMicAppearance() {
        micButton?.apply {
            text = if (isListening) "■ Stop" else "🎤"
            background = bgDrawable(if (isListening) "#DC2626" else "#16503E", 8)
            setTextColor(Color.parseColor("#FCF6E3"))
        }
    }

    private fun toggleVoiceTyping(view: View) {
        haptic(view)
        if (isListening) {
            stopVoiceListening()
            return
        }

        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasMic) {
            setStatus("Tap ⚙ then Allow Microphone", 4000L)
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            setStatus("Speech service not available on this phone", 3500L)
            return
        }

        mainHandler.post {
            try {
                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
                    speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            isListening = true
                            setStatus("Listening… تكلم الآن", 0L)
                        }
                        override fun onBeginningOfSpeech() {}
                        override fun onRmsChanged(rmsdB: Float) {}
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() {
                            setStatus("Processing… جاري التحويل", 0L)
                        }
                        override fun onError(error: Int) {
                            isListening = false
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_NO_MATCH -> "No speech heard — try again"
                                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Check internet for voice typing"
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Tap ⚙ to allow microphone"
                                else -> "Voice error — try again"
                            }
                            setStatus(msg, 3000L)
                        }
                        override fun onResults(results: Bundle?) {
                            isListening = false
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val spoken = matches?.firstOrNull()
                            if (!spoken.isNullOrBlank()) {
                                currentInputConnection?.commitText("$spoken ", 1)
                                updateSuggestions()
                                setStatus(null)
                            } else {
                                setStatus("No speech detected", 2200L)
                            }
                            updateMicAppearance()
                        }
                        override fun onPartialResults(partialResults: Bundle?) {
                            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                            if (!partial.isNullOrBlank()) {
                                statusView?.text = "… $partial"
                                statusView?.visibility = View.VISIBLE
                            }
                        }
                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, getVoiceLang())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                isListening = true
                updateMicAppearance()
                speechRecognizer?.startListening(intent)
            } catch (_: Exception) {
                isListening = false
                setStatus("Could not start voice typing", 3000L)
            }
        }
    }

    private fun stopVoiceListening() {
        isListening = false
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (_: Exception) {}
            if (statusMessage?.startsWith("Listening") == true || statusMessage?.startsWith("Processing") == true) {
                statusMessage = null
                statusView?.visibility = View.GONE
            }
            updateMicAppearance()
        }
    }

    private fun updateSuggestions() {
        val row = suggestionRow ?: return
        row.removeAllViews()
        if (!isSuggestionsEnabled()) {
            row.visibility = View.GONE
            return
        }
        row.visibility = View.VISIBLE

        val word = getCurrentWordBeforeCursor()
        val suggestions = TigreSuggestions.suggest(this, word, 5)

        for ((index, sug) in suggestions.withIndex()) {
            val btn = Button(this).apply {
                text = sug
                isAllCaps = false
                textSize = 15f
                typeface = if (index == 0 && word.isNotEmpty()) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(Color.parseColor(if (index == 0 && word.isNotEmpty()) "#082E23" else "#FCF6E3"))
                background = bgDrawable(if (index == 0 && word.isNotEmpty()) "#F2B830" else "#0C3C2E", 8)
                minHeight = dp(34)
                minimumHeight = dp(34)
                minWidth = dp(48)
                minimumWidth = dp(48)
                setPadding(dp(12), 0, dp(12), 0)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(34)
                ).apply {
                    setMargins(dp(2), dp(1), dp(2), dp(1))
                }
                setOnClickListener { applySuggestion(sug, it) }
            }
            row.addView(btn)
        }
    }

    private fun makeKey(
        label: String,
        bgHex: String = "#FCF6E3",
        textHex: String = "#0F2E24",
        heightDp: Int = 45,
        textSp: Float = 18f,
        weight: Float = 1f,
        bold: Boolean = true,
        onLongClick: ((View) -> Unit)? = null,
        onClick: (View) -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = textSp
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            setTextColor(Color.parseColor(textHex))
            background = bgDrawable(bgHex, 8)
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            setPadding(dp(2), 0, dp(2), 0)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, dp(heightDp), weight).apply {
                setMargins(dp(2), dp(2), dp(2), dp(2))
            }
            setOnClickListener { onClick(it) }
            if (onLongClick != null) {
                setOnLongClickListener {
                    onLongClick(it)
                    true
                }
            }
        }
    }

    private fun makeScrollStrip(
        items: List<String>,
        bgHex: String,
        textHex: String,
        onTap: (String, View) -> Unit
    ): HorizontalScrollView {
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(2), dp(1), dp(2), dp(2))
        }
        for (item in items) {
            val btn = Button(this).apply {
                text = item
                isAllCaps = false
                textSize = 17f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor(textHex))
                background = bgDrawable(bgHex, 8)
                minWidth = dp(38)
                minimumWidth = dp(38)
                minHeight = dp(36)
                minimumHeight = dp(36)
                setPadding(dp(9), 0, dp(9), 0)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(36)
                ).apply {
                    setMargins(dp(2), 0, dp(2), 0)
                }
                setOnClickListener { onTap(item, it) }
            }
            row.addView(btn)
        }
        scroll.addView(row)
        return scroll
    }

    private fun addKeyRow(keys: List<String>, heightDp: Int = 45, textSp: Float = 19f) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        for (k in keys) {
            row.addView(makeKey(k, heightDp = heightDp, textSp = textSp) { v -> commitText(k, v) })
        }
        rootContainer.addView(row)
    }

    private fun renderKeyboard() {
        rootContainer.removeAllViews()

        // 1. Live Voice / Status Banner (shown when listening or displaying feedback)
        val stView = TextView(this).apply {
            text = statusMessage ?: ""
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#082E23"))
            background = bgDrawable("#F2B830", 8)
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(6), dp(10), dp(6))
            visibility = if (statusMessage.isNullOrEmpty()) View.GONE else View.VISIBLE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(dp(2), dp(1), dp(2), dp(3))
            }
        }
        statusView = stView
        rootContainer.addView(stView)

        // 2. Smart Toolbar: Mic, Paste, Emoji, Ajami Toggle, Settings
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(2)
            }
        }

        val micBtn = makeKey(
            if (isListening) "■ Stop" else "🎤",
            bgHex = if (isListening) "#DC2626" else "#16503E",
            textHex = "#FCF6E3",
            heightDp = 36,
            textSp = 15f,
            weight = 1.2f
        ) { v -> toggleVoiceTyping(v) }
        micButton = micBtn

        toolbar.addView(micBtn)
        toolbar.addView(
            makeKey("📋", "#0C3C2E", "#FCF6E3", heightDp = 36, textSp = 15f, weight = 1f) { v ->
                pasteFromClipboard(v)
            }
        )
        toolbar.addView(
            makeKey(
                if (mode == KeyboardMode.EMOJI) "عربي" else "😊",
                if (mode == KeyboardMode.EMOJI) "#F2B830" else "#0C3C2E",
                if (mode == KeyboardMode.EMOJI) "#082E23" else "#FCF6E3",
                heightDp = 36,
                textSp = 14f,
                weight = 1f
            ) { v ->
                haptic(v)
                mode = if (mode == KeyboardMode.EMOJI) KeyboardMode.ARABIC else KeyboardMode.EMOJI
                renderKeyboard()
            }
        )
        toolbar.addView(
            makeKey(
                "گ/چ",
                if (showAjamiRow && mode == KeyboardMode.ARABIC) "#F2B830" else "#0C3C2E",
                if (showAjamiRow && mode == KeyboardMode.ARABIC) "#082E23" else "#FCF6E3",
                heightDp = 36,
                textSp = 13f,
                weight = 1.1f
            ) { v ->
                haptic(v)
                mode = KeyboardMode.ARABIC
                showAjamiRow = !showAjamiRow
                renderKeyboard()
            }
        )
        toolbar.addView(
            makeKey("⚙", "#0C3C2E", "#FCF6E3", heightDp = 36, textSp = 15f, weight = 1f) { v ->
                openSettings(v)
            }
        )
        rootContainer.addView(toolbar)

        // 3. Scrollable Suggestions & Typo Correction Strip
        val sugScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val sugRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(2), 0, dp(2), dp(2))
        }
        suggestionRow = sugRow
        sugScroll.addView(sugRow)
        rootContainer.addView(sugScroll)
        updateSuggestions()

        // 4. Active Keyboard Panel
        when (mode) {
            KeyboardMode.ARABIC -> {
                rootContainer.addView(
                    makeScrollStrip(harakatKeys, "#0C3C2E", "#F2B830") { ch, v ->
                        commitText(ch, v)
                    }
                )
                if (showAjamiRow) {
                    rootContainer.addView(
                        makeScrollStrip(ajamiExtraKeys, "#F2B830", "#082E23") { ch, v ->
                            commitText(ch, v)
                        }
                    )
                }
                addKeyRow(arabicRow1, heightDp = 45, textSp = 19f)
                addKeyRow(arabicRow2, heightDp = 45, textSp = 19f)

                val row3 = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                }
                for (k in arabicRow3) {
                    row3.addView(makeKey(k, heightDp = 45, textSp = 17f) { v -> commitText(k, v) })
                }
                row3.addView(
                    makeKey(
                        "⌫",
                        "#16503E",
                        "#FCF6E3",
                        heightDp = 45,
                        textSp = 17f,
                        weight = 1.6f,
                        onLongClick = { v -> deleteWholeWord(v) }
                    ) { v -> deleteOne(v) }
                )
                rootContainer.addView(row3)
            }

            KeyboardMode.SYMBOLS -> {
                addKeyRow(symRow1, heightDp = 48, textSp = 18f)
                addKeyRow(symRow2, heightDp = 48, textSp = 18f)
                val r3 = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                }
                for (k in symRow3) {
                    r3.addView(makeKey(k, heightDp = 46, textSp = 18f) { v -> commitText(k, v) })
                }
                r3.addView(
                    makeKey(
                        "⌫",
                        "#16503E",
                        "#FCF6E3",
                        heightDp = 46,
                        textSp = 17f,
                        weight = 1.5f,
                        onLongClick = { v -> deleteWholeWord(v) }
                    ) { v -> deleteOne(v) }
                )
                rootContainer.addView(r3)
            }

            KeyboardMode.EMOJI -> {
                addKeyRow(emojiRow1, heightDp = 48, textSp = 22f)
                addKeyRow(emojiRow2, heightDp = 48, textSp = 22f)
                addKeyRow(emojiRow3, heightDp = 48, textSp = 22f)
            }
        }

        // 5. Bottom Control Row
        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(2)
            }
        }

        bottomRow.addView(
            makeKey(
                if (mode == KeyboardMode.SYMBOLS) "عربي" else "123",
                "#0C3C2E",
                "#FCF6E3",
                heightDp = 45,
                textSp = 14f,
                weight = 1.3f
            ) { v ->
                haptic(v)
                mode = if (mode == KeyboardMode.SYMBOLS) KeyboardMode.ARABIC else KeyboardMode.SYMBOLS
                renderKeyboard()
            }
        )

        bottomRow.addView(
            makeKey("،", "#0C3C2E", "#FCF6E3", heightDp = 45, textSp = 18f, weight = 1f) { v ->
                commitText("،", v)
            }
        )

        bottomRow.addView(
            makeKey(
                "حروف التقري · Space",
                "#FCF6E3",
                "#0F2E24",
                heightDp = 45,
                textSp = 12f,
                weight = 4.2f,
                bold = false
            ) { v ->
                commitText(" ", v)
            }
        )

        bottomRow.addView(
            makeKey("↵", "#F2B830", "#082E23", heightDp = 45, textSp = 19f, weight = 1.4f) { v ->
                sendEnter(v)
            }
        )

        rootContainer.addView(bottomRow)
    }
}
