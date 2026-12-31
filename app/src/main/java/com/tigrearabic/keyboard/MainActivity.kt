package com.tigrearabic.keyboard

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    private fun roundedBg(colorHex: String, radiusDp: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(colorHex))
            cornerRadius = dp(radiusDp).toFloat()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#082E23"))
            isFillViewport = true
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(40), dp(24), dp(32))
        }

        val titleAr = TextView(this).apply {
            text = "حروف التقري"
            textSize = 32f
            setTextColor(Color.parseColor("#FCF6E3"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val titleFidel = TextView(this).apply {
            text = "ትግረ · Tigre Arabic Keyboard"
            textSize = 18f
            setTextColor(Color.parseColor("#F2B830"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(20))
        }

        val subtitle = TextView(this).apply {
            text = "Type Tigre in Arabic (with Ajami letters گ ݣ چ پ ڤ ژ ێ ۉ & harakat) or switch directly to Tigre Fidel (ትግረ) in any Android app."
            textSize = 14f
            setTextColor(Color.parseColor("#C8E0D6"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(28))
        }

        val enableBtn = Button(this).apply {
            text = "1. Enable Keyboard in Settings"
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.parseColor("#082E23"))
            background = roundedBg("#F2B830", 12)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            }
        }

        val selectBtn = Button(this).apply {
            text = "2. Switch to Tigre Arabic Keyboard"
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.parseColor("#0F2E24"))
            background = roundedBg("#FCF6E3", 12)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
            }
            layoutParams = lp
            setOnClickListener {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            }
        }

        val testLabel = TextView(this).apply {
            text = "3. Test typing here (جرّب الكتابة هنا)"
            textSize = 13f
            setTextColor(Color.parseColor("#9FC4B5"))
            setPadding(0, dp(28), 0, dp(8))
        }

        val testBox = EditText(this).apply {
            hint = "Tap here to test · اكتب هنا..."
            setHintTextColor(Color.parseColor("#6F9988"))
            setTextColor(Color.parseColor("#FCF6E3"))
            textSize = 20f
            minLines = 3
            gravity = Gravity.TOP or Gravity.START
            background = roundedBg("#0C3C2E", 12)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }

        val note = TextView(this).apply {
            text = "Tip: Inside the keyboard tap (گ/چ) to show Tigre Ajami letters, or tap (ትግረ) to switch to Tigre Fidel with all 7 vowel orders."
            textSize = 12f
            setTextColor(Color.parseColor("#9FC4B5"))
            setPadding(0, dp(18), 0, 0)
        }

        container.addView(titleAr)
        container.addView(titleFidel)
        container.addView(subtitle)
        container.addView(enableBtn)
        container.addView(selectBtn)
        container.addView(testLabel)
        container.addView(testBox)
        container.addView(note)
        scroll.addView(container)
        setContentView(scroll)
    }
}
