package com.teag3.sky

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.button.MaterialButton
import java.util.concurrent.Executors

class CloudAiActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var endpoint: EditText
    private lateinit var model: EditText
    private lateinit var key: EditText
    private lateinit var prompt: EditText
    private lateinit var transcript: TextView
    private lateinit var status: TextView
    private lateinit var send: MaterialButton

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(18), dp(20), dp(18), dp(20))
            setBackgroundColor(0xFFF3F6F3.toInt())
        }
        page.addView(TextView(this).apply {
            text = "الذكاء الاصطناعي السحابي"
            textSize = 23f
            setTextColor(0xFF10231D.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        page.addView(TextView(this).apply {
            text = "متوافق مع واجهة OpenAI Chat Completions. استخدم مزوداً تثق به؛ تُرسل الرسالة التي تكتبها فقط، ولا تُرسل لقطات الشاشة."
            textSize = 13f
            setTextColor(0xFF52665E.toInt())
        })
        endpoint = field("رابط HTTPS الكامل", CloudSettings.endpoint(this))
        model = field("اسم النموذج لدى المزود", CloudSettings.model(this))
        key = field("مفتاح API (اتركه فارغاً للإبقاء على المحفوظ)", "")
        key.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        page.addView(label("إعدادات المزود"))
        page.addView(endpoint); page.addView(model); page.addView(key)
        page.addView(MaterialButton(this).apply {
            text = "حفظ الإعدادات المشفرة"
            setOnClickListener {
                try {
                    CloudSettings.save(this@CloudAiActivity, endpoint.text.toString(), model.text.toString(), key.text.toString())
                    key.setText("")
                    status.text = "حُفظ المفتاح مشفراً باستخدام Android Keystore."
                    Toast.makeText(this@CloudAiActivity, "تم حفظ الإعدادات", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) { status.text = e.message ?: "تعذر الحفظ" }
            }
        })
        page.addView(MaterialButton(this).apply {
            text = "حذف المفتاح والإعدادات"
            setOnClickListener {
                CloudSettings.clear(this@CloudAiActivity)
                endpoint.setText("https://api.openai.com/v1/chat/completions")
                model.setText(""); key.setText("")
                status.text = "حُذفت بيانات المزود من هذا الجهاز."
            }
        })
        page.addView(label("المحادثة"))
        transcript = TextView(this).apply { textSize = 14f; setTextColor(0xFF10231D.toInt()); setPadding(dp(10), dp(10), dp(10), dp(10)) }
        page.addView(ScrollView(this).apply {
            addView(transcript)
            layoutParams = LinearLayout.LayoutParams(-1, dp(220))
            setBackgroundColor(0xFFFFFFFF.toInt())
        })
        prompt = field("اكتب رسالتك…", "")
        page.addView(prompt)
        send = MaterialButton(this).apply {
            text = "إرسال إلى المزود السحابي"
            setOnClickListener { sendPrompt() }
        }
        page.addView(send)
        status = TextView(this).apply { textSize = 12f; setTextColor(0xFF52665E.toInt()); setPadding(0, dp(8), 0, 0) }
        page.addView(status)
        setContentView(ScrollView(this).apply { addView(page) })
    }

    private fun sendPrompt() {
        val text = prompt.text.toString().trim()
        if (text.isBlank()) return
        send.isEnabled = false
        transcript.append("أنت: $text\n")
        prompt.setText("")
        status.text = "جارٍ الاتصال بالمزود…"
        worker.execute {
            try {
                val answer = CloudAiClient.complete(this, text)
                runOnUiThread {
                    transcript.append("TEaG3sky: $answer\n\n")
                    status.text = "اكتمل الرد السحابي."
                    send.isEnabled = true
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "تعذر الاتصال: ${e.message ?: "خطأ غير معروف"}"
                    send.isEnabled = true
                }
            }
        }
    }

    private fun label(value: String) = TextView(this).apply {
        text = value; textSize = 16f; setTextColor(0xFF10231D.toInt())
        setTypeface(null, android.graphics.Typeface.BOLD); setPadding(0, dp(16), 0, dp(6))
    }
    private fun field(hintText: String, value: String) = EditText(this).apply {
        hint = hintText; setText(value); textSize = 14f; maxLines = 2
    }
    override fun onDestroy() { worker.shutdown(); super.onDestroy() }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
