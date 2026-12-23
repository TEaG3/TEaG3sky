package com.teag3.sky

import android.app.Activity
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.android.material.button.MaterialButton
import java.io.File
import java.util.concurrent.Executors

class LocalAiActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var engine: Engine? = null
    private var conversation: Conversation? = null
    @Volatile private var ready = false
    private lateinit var status: TextView
    private lateinit var transcript: TextView
    private lateinit var transcriptScroll: ScrollView
    private lateinit var prompt: EditText
    private lateinit var send: MaterialButton
    @Volatile private var disposed = false

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.statusBarColor = 0xFF10231D.toInt()
        window.navigationBarColor = 0xFF10231D.toInt()
        buildScreen()
        val model = File(File(filesDir, "models"), "assistant.litertlm")
        if (!model.isFile || model.length() == 0L) {
            status.text = "لم يتم استيراد ملف النموذج بعد. ارجع إلى الصفحة الرئيسية واستورد ملف .litertlm."
            return
        }
        val profile = DeviceProfile.detect(this)
        if (!profile.canOfferLocalLlm) {
            status.text = "أوقفنا تشغيل النموذج مؤقتاً حفاظاً على ذاكرة الجهاز. ${profile.recommendation}"
            return
        }
        status.text = "جارٍ تحميل النموذج المحلي… قد يستغرق ذلك بعض الوقت."
        worker.execute {
            var candidate: Engine? = null
            var initialized = false
            try {
                candidate = Engine(
                    EngineConfig(
                        modelPath = model.absolutePath,
                        backend = Backend.CPU(),
                        cacheDir = cacheDir.absolutePath
                    )
                )
                candidate.initialize()
                initialized = true
                val chat = candidate.createConversation(
                    ConversationConfig(
                        systemInstruction = Contents.of(
                            "أنت مساعد TEaG3sky المحلي. أجب باللغة العربية الواضحة، وافهم اللهجة العراقية. " +
                                "كن موجزاً ومفيداً. أنت محادثة فقط ولا تنفذ أوامر الجهاز ولا تدّعي تنفيذها."
                        )
                    )
                )
                engine = candidate
                conversation = chat
                ready = true
                main.post {
                    if (!disposed && !isFinishing && !isDestroyed) {
                        status.text = "النموذج المحلي جاهز — المعالجة تتم على الجهاز."
                        send.isEnabled = true
                    }
                }
            } catch (error: Exception) {
                runCatching { candidate?.close() }
                candidate = null
                main.post {
                    if (!disposed && !isFinishing && !isDestroyed) {
                        status.text = "تعذر تشغيل النموذج: ${error.message ?: "خطأ غير معروف"}"
                    }
                }
            }
        }
    }

    private fun buildScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(20), dp(24), dp(20), dp(20))
            setBackgroundColor(0xFFF3F6F3.toInt())
        }
        page.addView(TextView(this).apply {
            text = "المساعد المحلي"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF10231D.toInt())
        })
        status = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFF52665E.toInt())
            setPadding(0, dp(8), 0, dp(12))
        }
        page.addView(status)
        transcript = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFF10231D.toInt())
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setTextIsSelectable(true)
        }
        transcriptScroll = ScrollView(this).apply {
            addView(transcript)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
            setBackgroundColor(0xFFFFFFFF.toInt())
            isFillViewport = true
        }
        page.addView(transcriptScroll)
        prompt = EditText(this).apply {
            hint = "اكتب سؤالك بالعربية…"
            minLines = 2
            maxLines = 4
            textSize = 15f
        }
        page.addView(prompt)
        send = MaterialButton(this).apply {
            text = "إرسال إلى النموذج المحلي"
            isEnabled = false
            setOnClickListener { sendPrompt() }
        }
        page.addView(send)
        setContentView(page)
    }

    private fun sendPrompt() {
        val message = prompt.text?.toString()?.trim().orEmpty()
        if (message.isBlank() || !ready) return
        prompt.setText("")
        send.isEnabled = false
        prompt.isEnabled = false
        transcript.append("أنت: $message\n")
        transcriptScroll.post { transcriptScroll.fullScroll(View.FOCUS_DOWN) }
        status.text = "النموذج يفكر محلياً…"
        worker.execute {
            try {
                val answer = checkNotNull(conversation).sendMessage(message).toString()
                main.post {
                    if (!isFinishing && !isDestroyed) {
                        transcript.append("TEaG3sky: ${answer.ifBlank { "لم يُرجع النموذج نصاً." }}\n\n")
                        transcriptScroll.post { transcriptScroll.fullScroll(View.FOCUS_DOWN) }
                        status.text = "اكتمل الرد محلياً — لم يتم إرسال السؤال إلى خادم."
                        prompt.isEnabled = true
                        send.isEnabled = true
                    }
                }
            } catch (error: Exception) {
                main.post {
                    if (!isFinishing && !isDestroyed) {
                        status.text = "تعذر إنشاء الرد: ${error.message ?: "خطأ غير معروف"}"
                        prompt.isEnabled = true
                        send.isEnabled = true
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        disposed = true
        ready = false
        worker.execute {
            runCatching { conversation?.close() }
            conversation = null
            runCatching { engine?.close() }
            engine = null
        }
        worker.shutdown()
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
