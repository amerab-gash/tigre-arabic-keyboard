package com.tigrearabic.keyboard

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout

class TigreArabicIME : InputMethodService() {

    private enum class KeyboardMode {
        ARABIC,
        FIDEL,
        SYMBOLS
    }

    private var mode = KeyboardMode.ARABIC
    private var showAjamiRow = true
    private var selectedFidelRowIdx = 0
    private lateinit var rootContainer: LinearLayout

    // Core Tigre Fidel consonants (26 core + 5 extended = 31) with all 7 vowel orders
    private val fidelRows: List<Array<String>> = listOf(
        arrayOf("በ", "ቡ", "ቢ", "ባ", "ቤ", "ብ", "ቦ"),
        arrayOf("ሰ", "ሱ", "ሲ", "ሳ", "ሴ", "ስ", "ሶ"),
        arrayOf("ሸ", "ሹ", "ሺ", "ሻ", "ሼ", "ሽ", "ሾ"),
        arrayOf("አ", "ኡ", "ኢ", "ኣ", "ኤ", "እ", "ኦ"),
        arrayOf("ሐ", "ሑ", "ሒ", "ሓ", "ሔ", "ሕ", "ሖ"),
        arrayOf("ለ", "ሉ", "ሊ", "ላ", "ሌ", "ል", "ሎ"),
        arrayOf("ሀ", "ሁ", "ሂ", "ሃ", "ሄ", "ህ", "ሆ"),
        arrayOf("መ", "ሙ", "ሚ", "ማ", "ሜ", "ም", "ሞ"),
        arrayOf("ረ", "ሩ", "ሪ", "ራ", "ሬ", "ር", "ሮ"),
        arrayOf("ቀ", "ቁ", "ቂ", "ቃ", "ቄ", "ቅ", "ቆ"),
        arrayOf("ተ", "ቱ", "ቲ", "ታ", "ቴ", "ት", "ቶ"),
        arrayOf("ቸ", "ቹ", "ቺ", "ቻ", "ቼ", "ች", "ቾ"),
        arrayOf("ነ", "ኑ", "ኒ", "ና", "ኔ", "ን", "ኖ"),
        arrayOf("ከ", "ኩ", "ኪ", "ካ", "ኬ", "ክ", "ኮ"),
        arrayOf("ወ", "ዉ", "ዊ", "ዋ", "ዌ", "ው", "ዎ"),
        arrayOf("ዐ", "ዑ", "ዒ", "ዓ", "ዔ", "ዕ", "ዖ"),
        arrayOf("ዘ", "ዙ", "ዚ", "ዛ", "ዜ", "ዝ", "ዞ"),
        arrayOf("የ", "ዩ", "ዪ", "ያ", "ዬ", "ይ", "ዮ"),
        arrayOf("ደ", "ዱ", "ዲ", "ዳ", "ዴ", "ድ", "ዶ"),
        arrayOf("ጀ", "ጁ", "ጂ", "ጃ", "ጄ", "ጅ", "ጆ"),
        arrayOf("ገ", "ጉ", "ጊ", "ጋ", "ጌ", "ግ", "ጎ"),
        arrayOf("ጠ", "ጡ", "ጢ", "ጣ", "ጤ", "ጥ", "ጦ"),
        arrayOf("ጨ", "ጩ", "ጪ", "ጫ", "ጬ", "ጭ", "ጮ"),
        arrayOf("ጸ", "ጹ", "ጺ", "ጻ", "ጼ", "ጽ", "ጾ"),
        arrayOf("ፈ", "ፉ", "ፊ", "ፋ", "ፌ", "ፍ", "ፎ"),
        arrayOf("ፐ", "ፑ", "ፒ", "ፓ", "ፔ", "ፕ", "ፖ"),
        arrayOf("ጰ", "ጱ", "ጲ", "ጳ", "ጴ", "ጵ", "ጶ"),
        arrayOf("ቨ", "ቩ", "ቪ", "ቫ", "ቬ", "ቭ", "ቮ"),
        arrayOf("ኘ", "ኙ", "ኚ", "ኛ", "ኜ", "ኝ", "ኞ"),
        arrayOf("ኸ", "ኹ", "ኺ", "ኻ", "ኼ", "ኽ", "ኾ"),
        arrayOf("ዠ", "ዡ", "ዢ", "ዣ", "ዤ", "ዥ", "ዦ")
    )

    private val harakatKeys = listOf("َ", "ُ", "ِ", "ْ", "ّ", "ێ", "ۉ", "ا", "أ", "إ", "آ", "ً", "ٌ", "ٍ", "ء")
    private val ajamiExtraKeys = listOf("گ", "ݣ", "چ", "چّ", "پ", "پّ", "ڤ", "ژ", "ڽ", "ة", "ى")

    private val arabicRow1 = listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج")
    private val arabicRow2 = listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط")
    private val arabicRow3 = listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ", "د", "ذ")

    private val symRow1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    private val symRow2 = listOf("١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "٠")
    private val symRow3 = listOf("،", "؟", "؛", ".", "!", ":", "-", "_", "(", ")")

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

    override fun onCreateInputView(): View {
        rootContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#082E23"))
            setPadding(dp(4), dp(6), dp(4), dp(10))
        }
        renderKeyboard()
        return rootContainer
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (::rootContainer.isInitialized) {
            renderKeyboard()
        }
    }

    private fun commitText(text: String, view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        currentInputConnection?.commitText(text, 1)
    }

    private fun deleteOne(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        currentInputConnection?.deleteSurroundingText(1, 0)
    }

    private fun sendEnter(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        val ic = currentInputConnection ?: return
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
    }

    private fun makeKey(
        label: String,
        bgHex: String = "#FCF6E3",
        textHex: String = "#0F2E24",
        heightDp: Int = 44,
        textSp: Float = 17f,
        weight: Float = 1f,
        bold: Boolean = true,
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
        }
    }

    private fun makeScrollStrip(items: List<String>, bgHex: String, textHex: String, onTap: (String, View) -> Unit): HorizontalScrollView {
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(2), dp(1), dp(2), dp(3))
        }
        for (item in items) {
            val btn = Button(this).apply {
                text = item
                isAllCaps = false
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor(textHex))
                background = bgDrawable(bgHex, 8)
                minWidth = dp(40)
                minimumWidth = dp(40)
                minHeight = dp(38)
                minimumHeight = dp(38)
                setPadding(dp(10), 0, dp(10), 0)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(38)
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

    private fun addKeyRow(keys: List<String>, heightDp: Int = 44, textSp: Float = 18f) {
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

        when (mode) {
            KeyboardMode.ARABIC -> {
                // Top harakat & Tigre vowel strip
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
                addKeyRow(arabicRow1, heightDp = 44, textSp = 19f)
                addKeyRow(arabicRow2, heightDp = 44, textSp = 19f)

                val row3 = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                }
                for (k in arabicRow3) {
                    row3.addView(makeKey(k, heightDp = 44, textSp = 17f) { v -> commitText(k, v) })
                }
                row3.addView(
                    makeKey("⌫", "#16503E", "#FCF6E3", heightDp = 44, textSp = 17f, weight = 1.6f) { v ->
                        deleteOne(v)
                    }
                )
                rootContainer.addView(row3)
            }

            KeyboardMode.FIDEL -> {
                // 7 vowel orders for the currently selected consonant
                val activeVowels = fidelRows[selectedFidelRowIdx]
                rootContainer.addView(
                    makeScrollStrip(activeVowels.toList(), "#F2B830", "#082E23") { glyph, v ->
                        commitText(glyph, v)
                    }
                )
                // Consonant rows in compact grid (4 rows x 8 cols)
                val bases = fidelRows.map { it[0] }
                val chunked = bases.chunked(8)
                for ((rowOffset, group) in chunked.withIndex()) {
                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                    }
                    group.forEachIndexed { colIdx, glyph ->
                        val globalIdx = rowOffset * 8 + colIdx
                        val isSelected = globalIdx == selectedFidelRowIdx
                        row.addView(
                            makeKey(
                                glyph,
                                bgHex = if (isSelected) "#F2B830" else "#FCF6E3",
                                textHex = if (isSelected) "#082E23" else "#0F2E24",
                                heightDp = 40,
                                textSp = 18f
                            ) { v ->
                                selectedFidelRowIdx = globalIdx
                                commitText(glyph, v)
                                renderKeyboard()
                            }
                        )
                    }
                    if (rowOffset == chunked.lastIndex) {
                        row.addView(
                            makeKey("⌫", "#16503E", "#FCF6E3", heightDp = 40, textSp = 16f, weight = 1.4f) { v ->
                                deleteOne(v)
                            }
                        )
                    }
                    rootContainer.addView(row)
                }
            }

            KeyboardMode.SYMBOLS -> {
                addKeyRow(symRow1, heightDp = 46, textSp = 18f)
                addKeyRow(symRow2, heightDp = 46, textSp = 18f)
                val r3 = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                }
                for (k in symRow3) {
                    r3.addView(makeKey(k, heightDp = 44, textSp = 18f) { v -> commitText(k, v) })
                }
                r3.addView(
                    makeKey("⌫", "#16503E", "#FCF6E3", heightDp = 44, textSp = 17f, weight = 1.5f) { v ->
                        deleteOne(v)
                    }
                )
                rootContainer.addView(r3)
            }
        }

        // Bottom control row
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
                heightDp = 44,
                textSp = 13f,
                weight = 1.2f
            ) {
                mode = if (mode == KeyboardMode.SYMBOLS) KeyboardMode.ARABIC else KeyboardMode.SYMBOLS
                renderKeyboard()
            }
        )

        bottomRow.addView(
            makeKey(
                if (mode == KeyboardMode.FIDEL) "عربي" else "ትግረ",
                "#16503E",
                "#F2B830",
                heightDp = 44,
                textSp = 14f,
                weight = 1.3f
            ) {
                mode = if (mode == KeyboardMode.FIDEL) KeyboardMode.ARABIC else KeyboardMode.FIDEL
                renderKeyboard()
            }
        )

        if (mode == KeyboardMode.ARABIC) {
            bottomRow.addView(
                makeKey(
                    "گ/چ",
                    if (showAjamiRow) "#F2B830" else "#0C3C2E",
                    if (showAjamiRow) "#082E23" else "#FCF6E3",
                    heightDp = 44,
                    textSp = 12f,
                    weight = 1.1f
                ) {
                    showAjamiRow = !showAjamiRow
                    renderKeyboard()
                }
            )
        }

        bottomRow.addView(
            makeKey(
                "حروف التقري · Space",
                "#FCF6E3",
                "#0F2E24",
                heightDp = 44,
                textSp = 12f,
                weight = 3.2f,
                bold = false
            ) { v ->
                commitText(" ", v)
            }
        )

        bottomRow.addView(
            makeKey("↵", "#F2B830", "#082E23", heightDp = 44, textSp = 18f, weight = 1.3f) { v ->
                sendEnter(v)
            }
        )

        rootContainer.addView(bottomRow)
    }
}
