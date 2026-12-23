package com.teag3.sky

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch

class MainActivity : Activity() {
    private val green = 0xFF2E7D66.toInt()
    private val ink = 0xFF10231D.toInt()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.statusBarColor = ink
        window.navigationBarColor = ink
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(22), dp(28), dp(22), dp(24))
            setBackgroundColor(0xFFF3F6F3.toInt())
        }
        page.addView(TextView(this).apply {
            text = "TEaG3sky"
            textSize = 30f
            setTextColor(ink)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        })
        page.addView(TextView(this).apply {
            text = getString(R.string.app_tagline)
            textSize = 15f
            setTextColor(0xFF52665E.toInt())
            setPadding(0, dp(4), 0, dp(20))
        })
        val status = TextView(this).apply {
            text = if (isAccessibilityEnabled()) "التحكم بالشاشة مفعّل" else "التحكم بالشاشة يحتاج إلى تفعيل"
            textSize = 14f
            setTextColor(if (isAccessibilityEnabled()) green else 0xFF9A641B.toInt())
        }
        page.addView(card(status))

        page.addView(section("التحكم الصوتي"))
        page.addView(MaterialButton(this).apply {
            text = getString(R.string.start_voice)
            setBackgroundColor(green)
            setOnClickListener {
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
                    ActivityCompat.requestPermissions(this@MainActivity, arrayOf(Manifest.permission.RECORD_AUDIO), 41)
                else startActivity(Intent(this@MainActivity, ListenActivity::class.java))
            }
        })
        page.addView(section("تفضيلات الصوت"))
        page.addView(MaterialSwitch(this).apply {
            text = "الأولوية للتعرف المحلي دون إنترنت"
            isChecked = Preferences.speechMode(this@MainActivity) == SpeechMode.LOCAL_FIRST
            setOnCheckedChangeListener { _, checked -> Preferences.setSpeechMode(this@MainActivity, if (checked) SpeechMode.LOCAL_FIRST else SpeechMode.ONLINE) }
        })
        page.addView(section("الذكاء الاصطناعي"))
        page.addView(MaterialSwitch(this).apply {
            text = "الوضع المحلي أولاً (سحابي عند تهيئة مزود)"
            isChecked = Preferences.aiMode(this@MainActivity) == AiMode.LOCAL_FIRST
            setOnCheckedChangeListener { _, checked -> Preferences.setAiMode(this@MainActivity, if (checked) AiMode.LOCAL_FIRST else AiMode.CLOUD) }
        })
        page.addView(TextView(this).apply {
            text = "المعالجة المحلية للأوامر الأساسية متاحة. ربط مزود ذكاء اصطناعي سحابي أو نموذج محلي محادثي مرحلة لاحقة؛ لا توجد مفاتيح API مضمنة."
            textSize = 12f
            setTextColor(0xFF52665E.toInt())
            setPadding(0, dp(4), 0, dp(12))
        })
        page.addView(section("الأذونات والخصوصية"))
        page.addView(TextView(this).apply {
            text = getString(R.string.privacy_note)
            textSize = 13f
            setTextColor(0xFF52665E.toInt())
        })
        page.addView(MaterialButton(this).apply {
            text = getString(R.string.enable_accessibility)
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        setContentView(android.widget.ScrollView(this).apply { addView(page) })
    }

    private fun section(label: String) = TextView(this).apply {
        text = label; textSize = 17f; setTextColor(ink)
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        setPadding(0, dp(18), 0, dp(8))
    }

    private fun card(child: View) = MaterialCardView(this).apply {
        radius = dp(16).toFloat()
        cardElevation = dp(1).toFloat()
        setCardBackgroundColor(0xFFFFFFFF.toInt())
        addView(child.apply { setPadding(dp(16), dp(14), dp(16), dp(14)) })
    }

    private fun isAccessibilityEnabled(): Boolean =
        Settings.Secure.getInt(contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0) == 1

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
