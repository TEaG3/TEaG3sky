package com.teag3.sky

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.button.MaterialButton

class CommandConfirmationActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val action = intent.getStringExtra("action").orEmpty()
        val value = intent.getStringExtra("value").orEmpty()
        val spoken = intent.getStringExtra("spoken").orEmpty()
        val labels = mapOf(
            "OPEN" to "فتح تطبيق أو وجهة",
            "TYPE" to "كتابة نص",
            "CLICK" to "الضغط على عنصر",
            "SCROLL_UP" to "التمرير للأعلى",
            "SCROLL_DOWN" to "التمرير للأسفل",
            "BACK" to "رجوع",
            "HOME" to "الشاشة الرئيسية",
            "NOTIFICATIONS" to "فتح الإشعارات",
            "RECENTS" to "التطبيقات الأخيرة",
            "STOP" to "إيقاف"
        )
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(24), dp(32), dp(24), dp(24))
            setBackgroundColor(0xFFF3F6F3.toInt())
        }
        page.addView(TextView(this).apply {
            text = "تأكيد أمر المساعد"
            textSize = 24f
            setTextColor(0xFF10231D.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        page.addView(TextView(this).apply {
            text = "الكلام الذي سمعه التطبيق:\n$spoken\n\nالأمر المقترح:\n${labels[action] ?: action}\n\nالتفاصيل:\n$value"
            textSize = 17f
            setTextColor(0xFF263A32.toInt())
            setPadding(0, dp(22), 0, dp(22))
        })
        page.addView(TextView(this).apply {
            text = "لن يُنفذ أي إجراء حتى تضغط تأكيد. راجع اسم التطبيق أو النص أو العنصر قبل المتابعة."
            textSize = 13f
            setTextColor(0xFF8A5B1A.toInt())
        })
        page.addView(MaterialButton(this).apply {
            text = "تأكيد وتنفيذ الأمر"
            setOnClickListener {
                val service = ControlService.instance
                if (service == null) {
                    Toast.makeText(this@CommandConfirmationActivity, "فعّل خدمة التحكم بالشاشة أولاً.", Toast.LENGTH_LONG).show()
                } else {
                    service.runConfirmedCommand(action, value)
                }
                finish()
            }
        })
        page.addView(MaterialButton(this).apply {
            text = "إلغاء"
            setOnClickListener { finish() }
        })
        setContentView(page)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
