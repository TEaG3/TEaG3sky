package com.teag3.sky

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.button.MaterialButton

class CommandConfirmationActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.statusBarColor = 0xFF10231D.toInt()
        window.navigationBarColor = 0xFF10231D.toInt()

        val action = intent.getStringExtra("action").orEmpty().trim().uppercase()
        val value = intent.getStringExtra("value").orEmpty()
        val spoken = intent.getStringExtra("spoken").orEmpty()
        val valid = AiCommandValidator.isValid(action, value)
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
            setPadding(dp(24), dp(28), dp(24), dp(24))
            setBackgroundColor(0xFFF3F6F3.toInt())
        }
        page.addView(TextView(this).apply {
            text = "مراجعة الأمر قبل التنفيذ"
            textSize = 23f
            setTextColor(0xFF10231D.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        page.addView(TextView(this).apply {
            text = if (valid) {
                "راجع الأمر التالي بعناية. لن ينفذ المساعد شيئاً قبل موافقتك."
            } else {
                "رفضنا هذا الأمر لأنه غير معروف أو لا يطابق قواعد الأمان. لن يتم تنفيذ أي إجراء."
            }
            textSize = 14f
            setTextColor(if (valid) 0xFF52665E.toInt() else 0xFF9A332B.toInt())
            setPadding(0, dp(8), 0, dp(18))
        })
        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        details.addView(detail("الكلام الذي سمعه التطبيق", spoken.ifBlank { "غير متوفر" }))
        details.addView(detail("الأمر المقترح", labels[action] ?: "أمر غير معروف"))
        if (value.isNotBlank()) details.addView(detail("التفاصيل", value))
        page.addView(details)

        page.addView(TextView(this).apply {
            text = "تنبيه: راجع النص واسم التطبيق والعنصر المستهدف. لا توافق إذا لم يكن الأمر مطابقاً لما طلبته."
            textSize = 13f
            setTextColor(0xFF8A5B1A.toInt())
            setPadding(0, dp(18), 0, dp(12))
        })
        val confirm = MaterialButton(this).apply {
            text = "تأكيد وتنفيذ الأمر"
            isEnabled = valid
            setOnClickListener {
                val service = ControlService.instance
                if (service == null) {
                    Toast.makeText(this@CommandConfirmationActivity, "خدمة التحكم بالشاشة غير مفعّلة. فعّلها ثم أعد المحاولة.", Toast.LENGTH_LONG).show()
                } else {
                    isEnabled = false
                    service.runConfirmedCommand(action, value)
                    finish()
                }
            }
        }
        page.addView(confirm)
        page.addView(MaterialButton(this).apply {
            text = "إلغاء"
            setOnClickListener { finish() }
        })
        setContentView(ScrollView(this).apply { addView(page) })
    }

    private fun detail(title: String, value: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, 0, 0, dp(12))
        addView(TextView(this@CommandConfirmationActivity).apply {
            text = title
            textSize = 12f
            setTextColor(0xFF52665E.toInt())
        })
        addView(TextView(this@CommandConfirmationActivity).apply {
            text = value
            textSize = 16f
            setTextColor(0xFF10231D.toInt())
            setPadding(0, dp(3), 0, 0)
        })
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
