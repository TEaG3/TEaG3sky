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
    @Volatile private var disposed = false
    private lateinit var endpoint: EditText
    private lateinit var model: EditText
    private lateinit var key: EditText
    private lateinit var prompt: EditText
    private lateinit var transcript: TextView
    private lateinit var transcriptScroll: ScrollView
    private lateinit var status: TextView
    private lateinit var send: MaterialButton

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.statusBarColor = 0xFF10231D.toInt()
        window.navigationBarColor = 0xFF10231D.toInt()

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
            text = "متوافق مع واجهة OpenAI Chat Completions. اختر مزوداً تثق به؛ تُرسل الرسالة التي تكتبها فقط، ولا تُرسل لقطات الشاشة."
            textSize = 13f
            setTextColor(0xFF52665E.toInt())
            setPadding(0, dp(6), 0, dp(12))
        })

        endpoint = field("رابط HTTPS الكامل", CloudSettings.endpoint(this))
        model = field("اسم النموذج لدى المزود", CloudSettings.model(this))
        key = field("مفتاح API (اتركه فارغاً للإبقاء على المحفوظ)", "")
        key.inputType = android.text.InputType.TYPE_CLASS_TEXT or
            android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        page.addView(label("إعدادات المزود"))
        page.addView(endpoint)
        page.addView(model)
        page.addView(key)

        status = TextView(this).apply {
            text = if (CloudSettings.hasKey(this@CloudAiActivity)) {
                "يوجد مفتاح محفوظ على هذا الجهاز."
            } else {
                "لم يُحفظ مفتاح API بعد."
            }
            textSize = 12f
            setTextColor(0xFF52665E.toInt())
            setPadding(0, dp(8), 0, dp(8))
        }
        page.addView(status)

        page.addView(MaterialButton(this).apply {
            text = "حفظ الإعدادات المشفرة"
            setOnClickListener {
                try {
                    CloudSettings.save(
                        this@CloudAiActivity,
                        endpoint.text.toString(),
                        model.text.toString(),
                        key.text.toString()
                    )
                    key.setText("")
                    status.text = "حُفظت الإعدادات، وخُزّن المفتاح مشفراً باستخدام Android Keystore."
                    Toast.makeText(this@CloudAiActivity, "تم حفظ الإعدادات", Toast.LENGTH_SHORT).show()
                } catch (error: Exception) {
                    status.text = error.message ?: "تعذر حفظ الإعدادات."
                }
            }
        })
        page.addView(MaterialButton(this).apply {
            text = "حذف المفتاح والإعدادات"
            setOnClickListener {
                CloudSettings.clear(this@CloudAiActivity)
                endpoint.setText("https://api.openai.com/v1/chat/completions")
                model.setText("")
                key.setText("")
                status.text = "حُذفت بيانات المزود من هذا الجهاز."
            }
        })

        page.addView(label("المحادثة"))
        transcript = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFF10231D.toInt())
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setTextIsSelectable(true)
        }
        transcriptScroll = ScrollView(this).apply {
            addView(transcript)
            layoutParams = LinearLayout.LayoutParams(-1, dp(240))
            setBackgroundColor(0xFFFFFFFF.toInt())
            isFillViewport = true
        }
        page.addView(transcriptScroll)

        prompt = field("اكتب رسالتك…", "")
        prompt.minLines = 2
        prompt.maxLines = 5
        page.addView(prompt)
        send = MaterialButton(this).apply {
            text = "إرسال إلى المزود السحابي"
            setOnClickListener { sendPrompt() }
        }
        page.addView(send)

        setContentView(ScrollView(this).apply {
            addView(page)
            isFillViewport = true
        })
    }

    private fun sendPrompt() {
        val message = prompt.text?.toString()?.trim().orEmpty()
        if (message.isBlank()) {
            status.text = "اكتب رسالة أولاً."
            return
        }
        if (message.length > 20_000) {
            status.text = "الرسالة طويلة جداً؛ اختصرها ثم أعد المحاولة."
            return
        }
        send.isEnabled = false
        prompt.isEnabled = false
        transcript.append("أنت: $message\n")
        transcriptScroll.post { transcriptScroll.fullScroll(View.FOCUS_DOWN) }
        prompt.setText("")
        status.text = "جارٍ الاتصال بالمزود…"
        worker.execute {
            try {
                val answer = CloudAiClient.complete(applicationContext, message)
                runOnUiThread {
                    if (!disposed && !isFinishing && !isDestroyed) {
                        transcript.append("TEaG3sky: $answer\n\n")
                        transcriptScroll.post { transcriptScroll.fullScroll(View.FOCUS_DOWN) }
                        status.text = "اكتمل الرد السحابي."
                        prompt.isEnabled = true
                        send.isEnabled = true
                    }
                }
            } catch (error: Exception) {
                runOnUiThread {
                    if (!disposed && !isFinishing && !isDestroyed) {
                        status.text = "تعذر الاتصال: ${error.message ?: "خطأ غير معروف"}"
                        prompt.isEnabled = true
                        send.isEnabled = true
                    }
                }
            }
        }
    }

    private fun label(value: String) = TextView(this).apply {
        text = value
        textSize = 16f
        setTextColor(0xFF10231D.toInt())
        setTypeface(null, android.graphics.Typeface.BOLD)
        setPadding(0, dp(16), 0, dp(6))
    }

    private fun field(hintText: String, value: String) = EditText(this).apply {
        hint = hintText
        setText(value)
        textSize = 14f
        maxLines = 2
    }

    override fun onDestroy() {
        disposed = true
        worker.shutdownNow()
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
