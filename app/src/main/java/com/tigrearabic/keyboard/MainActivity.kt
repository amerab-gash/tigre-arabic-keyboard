package com.tigrearabic.keyboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private val micRequestCode = 1001
    private val prefsName = "tigre_kb_prefs"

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

        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#082E23"))
            isFillViewport = true
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(32), dp(22), dp(32))
        }

        val titleAr = TextView(this).apply {
            text = "حروف التقري"
            textSize = 34f
            setTextColor(Color.parseColor("#FCF6E3"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val titleEn = TextView(this).apply {
            text = "Tigre Arabic Keyboard · v2.0"
            textSize = 16f
            setTextColor(Color.parseColor("#F2B830"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(14))
        }

        val subtitle = TextView(this).apply {
            text = "Tigre Arabic typing with Voice Speech-to-Text, smart word suggestions, typo correction, Ajami letters (گ ݣ چ پ ڤ ژ ڽ ێ ۉ), clipboard paste, and emoji."
            textSize = 13f
            setTextColor(Color.parseColor("#C8E0D6"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(22))
        }

        val enableBtn = Button(this).apply {
            text = "1. Enable Keyboard in Settings"
            textSize = 14f
            isAllCaps = false
            setTextColor(Color.parseColor("#082E23"))
            background = roundedBg("#F2B830", 12)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            }
        }

        val selectBtn = Button(this).apply {
            text = "2. Switch to Tigre Arabic Keyboard"
            textSize = 14f
            isAllCaps = false
            setTextColor(Color.parseColor("#0F2E24"))
            background = roundedBg("#FCF6E3", 12)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
            setOnClickListener {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            }
        }

        val micBtn = Button(this).apply {
            val granted = ContextCompat.checkSelfPermission(
                this@MainActivity,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            text = if (granted) "3. Microphone Ready ✓" else "3. Allow Microphone (Voice Typing)"
            textSize = 14f
            isAllCaps = false
            setTextColor(Color.parseColor("#FCF6E3"))
            background = roundedBg(if (granted) "#1A6B52" else "#0C3C2E", 12)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
            setOnClickListener {
                ActivityCompat.requestPermissions(
                    this@MainActivity,
                    arrayOf(Manifest.permission.RECORD_AUDIO),
                    micRequestCode
                )
            }
        }

        // Test box
        val testLabel = TextView(this).apply {
            text = "Test typing & voice here (جرّب الكتابة والصوت)"
            textSize = 13f
            setTextColor(Color.parseColor("#9FC4B5"))
            setPadding(0, dp(22), 0, dp(6))
        }

        val testBox = EditText(this).apply {
            hint = "اكتب بالتقري أو اضغط الميكروفون..."
            setHintTextColor(Color.parseColor("#6F9988"))
            setTextColor(Color.parseColor("#FCF6E3"))
            textSize = 21f
            minLines = 2
            gravity = Gravity.TOP or Gravity.RIGHT
            background = roundedBg("#0C3C2E", 12)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }

        // Settings Card
        val settingsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg("#0C3C2E", 14)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(20) }
        }

        val settingsTitle = TextView(this).apply {
            text = "Keyboard Settings · إعدادات الكيبورد"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#F2B830"))
            setPadding(0, 0, 0, dp(10))
        }

        val suggestionsSwitch = Switch(this).apply {
            text = "Word Suggestions & Corrections"
            setTextColor(Color.parseColor("#FCF6E3"))
            isChecked = prefs.getBoolean("suggestions_enabled", true)
            setPadding(0, dp(6), 0, dp(6))
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("suggestions_enabled", checked).apply()
            }
        }

        val hapticSwitch = Switch(this).apply {
            text = "Key Vibration (Haptic Feedback)"
            setTextColor(Color.parseColor("#FCF6E3"))
            isChecked = prefs.getBoolean("haptic_enabled", true)
            setPadding(0, dp(6), 0, dp(6))
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("haptic_enabled", checked).apply()
            }
        }

        val ajamiSwitch = Switch(this).apply {
            text = "Show Ajami Extra Row (گ چ پ ڤ) by Default"
            setTextColor(Color.parseColor("#FCF6E3"))
            isChecked = prefs.getBoolean("ajami_default", true)
            setPadding(0, dp(6), 0, dp(10))
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("ajami_default", checked).apply()
            }
        }

        val voiceLabel = TextView(this).apply {
            text = "Voice Typing Dialect (لغة الصوت)"
            textSize = 13f
            setTextColor(Color.parseColor("#9FC4B5"))
            setPadding(0, dp(6), 0, dp(4))
        }

        val currentLang = prefs.getString("voice_lang", "ar-SD") ?: "ar-SD"
        val radioGroup = RadioGroup(this).apply {
            orientation = RadioGroup.VERTICAL
        }
        val langOptions = listOf(
            "ar-SD" to "Arabic — Sudan / Eritrea (ar-SD)",
            "ar-SA" to "Arabic — Standard (ar-SA)",
            "ar-EG" to "Arabic — Egypt (ar-EG)"
        )
        langOptions.forEachIndexed { idx, (code, label) ->
            val rb = RadioButton(this).apply {
                id = 2000 + idx
                text = label
                setTextColor(Color.parseColor("#FCF6E3"))
                isChecked = code == currentLang
                setOnClickListener {
                    prefs.edit().putString("voice_lang", code).apply()
                }
            }
            radioGroup.addView(rb)
        }

        val clearLearnedBtn = Button(this).apply {
            text = "Clear Learned Words"
            textSize = 13f
            isAllCaps = false
            setTextColor(Color.parseColor("#FCF6E3"))
            background = roundedBg("#082E23", 10)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
            setOnClickListener {
                TigreSuggestions.clearLearnedWords(this@MainActivity)
                Toast.makeText(this@MainActivity, "Learned words cleared", Toast.LENGTH_SHORT).show()
            }
        }

        val voiceNote = TextView(this).apply {
            text = "Note: Android speech recognition uses Arabic dialects (ar-SD / ar-SA) because native spoken Tigre voice models are not yet available in Android."
            textSize = 11f
            setTextColor(Color.parseColor("#9FC4B5"))
            setPadding(0, dp(10), 0, 0)
        }

        settingsCard.addView(settingsTitle)
        settingsCard.addView(suggestionsSwitch)
        settingsCard.addView(hapticSwitch)
        settingsCard.addView(ajamiSwitch)
        settingsCard.addView(voiceLabel)
        settingsCard.addView(radioGroup)
        settingsCard.addView(clearLearnedBtn)
        settingsCard.addView(voiceNote)

        container.addView(titleAr)
        container.addView(titleEn)
        container.addView(subtitle)
        container.addView(enableBtn)
        container.addView(selectBtn)
        container.addView(micBtn)
        container.addView(testLabel)
        container.addView(testBox)
        container.addView(settingsCard)
        scroll.addView(container)
        setContentView(scroll)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == micRequestCode) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            val msg = if (granted) "Microphone ready for Voice Typing!" else "Microphone permission denied."
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            recreate()
        }
    }
}
