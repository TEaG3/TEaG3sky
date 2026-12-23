package com.teag3.sky

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.Toast

class ControlService : AccessibilityService() {
    companion object { @Volatile var instance: ControlService? = null }
    private var mic: Button? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        val button = Button(this).apply {
            text = "🎙"
            textSize = 20f
            contentDescription = "ابدأ أمراً صوتياً"
            setOnClickListener {
                startActivity(Intent(this@ControlService, ListenActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL }
        runCatching { getSystemService(WindowManager::class.java).addView(button, params); mic = button }
    }

    override fun onDestroy() {
        mic?.let { runCatching { getSystemService(WindowManager::class.java).removeView(it) } }
        mic = null
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    fun runCommand(raw: String) {
        val command = CommandParser.parse(raw)
        if (command.action == Action.UNKNOWN) {
            if (Preferences.aiMode(this) != AiMode.LOCAL_ONLY && CloudSettings.hasKey(this)) {
                interpretWithCloud(raw)
            } else {
                say("لم أفهم الأمر. جرّب صياغة أخرى أو أعد إعداد المساعد السحابي.")
            }
            return
        }
        executeCommand(command, raw)
    }

    fun runConfirmedCommand(actionName: String, value: String) {
        if (!AiCommandValidator.isValid(actionName, value)) {
            say("الأمر المقترح غير صالح أو يتجاوز الحدود المسموحة.")
            return
        }
        val action = runCatching { Action.valueOf(actionName.trim().uppercase()) }.getOrNull()
        if (action == null || action == Action.UNKNOWN) {
            say("الأمر المقترح غير صالح.")
            return
        }
        executeCommand(VoiceCommand(action, value), "أمر الذكاء الاصطناعي")
    }

    private fun executeCommand(command: VoiceCommand, raw: String) {
        val success = when (command.action) {
            Action.OPEN -> open(command.value)
            Action.TYPE -> type(command.value)
            Action.CLICK -> click(command.value)
            Action.SCROLL_DOWN -> swipe(true)
            Action.SCROLL_UP -> swipe(false)
            Action.BACK -> performGlobalAction(GLOBAL_ACTION_BACK)
            Action.HOME -> performGlobalAction(GLOBAL_ACTION_HOME)
            Action.NOTIFICATIONS -> performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            Action.RECENTS -> performGlobalAction(GLOBAL_ACTION_RECENTS)
            Action.STOP -> true
            Action.UNKNOWN -> false
        }
        if (!success) say("لم أنفذ الأمر: $raw")
    }

    private fun interpretWithCloud(raw: String) {
        say("أحلل الأمر صوتياً عبر المزود السحابي…")
        Thread {
            try {
                val prompt = """
                    صنّف طلب التحكم الصوتي التالي إلى أمر واحد فقط.
                    أعد JSON صالحاً فقط دون تنسيق إضافي وبالمفاتيح action و value.
                    action يجب أن تكون واحدة من: OPEN, TYPE, CLICK, SCROLL_UP, SCROLL_DOWN, BACK, HOME, NOTIFICATIONS, RECENTS, STOP.
                    لا تخترع أسماء تطبيقات أو نصوصاً غير منطوقة. إذا لم يكن الطلب واضحاً أعد {"action":"UNKNOWN","value":""}.
                    لا تقترح شراء أو دفع أو حذف أو إرسال أو أي إجراء حساس.
                    النص المنطوق: "$raw"
                """.trimIndent()
                val response = CloudAiClient.complete(this, prompt)
                val first = response.indexOf('{')
                val last = response.lastIndexOf('}')
                require(first >= 0 && last > first) { "لم يرجع النموذج JSON صالحاً." }
                val json = org.json.JSONObject(response.substring(first, last + 1))
                val action = json.optString("action", "UNKNOWN").uppercase()
                val value = json.optString("value", "").trim()
                val allowed = setOf("OPEN", "TYPE", "CLICK", "SCROLL_UP", "SCROLL_DOWN", "BACK", "HOME", "NOTIFICATIONS", "RECENTS", "STOP")
                if (action !in allowed || ((action == "OPEN" || action == "TYPE" || action == "CLICK") && value.isBlank())) {
                    Handler(Looper.getMainLooper()).post { say("لم يتمكن المساعد من تحويل الكلام إلى أمر آمن وواضح.") }
                    return@Thread
                }
                val intent = Intent(this, CommandConfirmationActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra("action", action)
                    .putExtra("value", value)
                    .putExtra("spoken", raw)
                Handler(Looper.getMainLooper()).post { startActivity(intent) }
            } catch (error: Exception) {
                Handler(Looper.getMainLooper()).post { say("تعذر تحليل الأمر سحابياً: " + (error.message ?: "خطأ غير معروف")) }
            }
        }.start()
    }

    private fun say(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private fun swipe(down: Boolean): Boolean {
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels / 2f
        val start = if (down) metrics.heightPixels * .78f else metrics.heightPixels * .28f
        val end = if (down) metrics.heightPixels * .28f else metrics.heightPixels * .78f
        val path = Path().apply { moveTo(x, start); lineTo(x, end) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 350)).build()
        return dispatchGesture(gesture, null, null)
    }

    private fun launch(intent: Intent): Boolean = runCatching {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    }.getOrDefault(false)

    private fun open(rawName: String): Boolean {
        val candidates = CommandParser.appNameCandidates(rawName)
        if (candidates.any { it in setOf("الاعدادات", "اعدادات", "الضبط", "ضبط") })
            return launch(Intent(Settings.ACTION_SETTINGS))
        if (candidates.any { it in setOf("الكاميرا", "كاميرا") })
            return launch(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
        if (candidates.any { it in setOf("المتصفح", "متصفح", "انترنت") })
            return launch(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")))
        if (candidates.any { it in setOf("الحاسبه", "حاسبه", "الاله الحاسبه", "اله حاسبه") })
            return launch(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR))
        val aliases = mapOf(
            "واتساب" to "com.whatsapp", "واتس اب" to "com.whatsapp", "يوتيوب" to "com.google.android.youtube",
            "تلغرام" to "org.telegram.messenger", "تيليجرام" to "org.telegram.messenger", "تليكرام" to "org.telegram.messenger",
            "انستغرام" to "com.instagram.android", "انستقرام" to "com.instagram.android",
            "فيسبوك" to "com.facebook.katana", "كروم" to "com.android.chrome"
        )
        val packageName = candidates.firstNotNullOfOrNull { aliases[it] }
        if (packageName != null) return packageManager.getLaunchIntentForPackage(packageName)?.let(::launch) ?: false
        val launchables = packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        )
        val matches = launchables.filter {
            CommandParser.appNameCandidates(it.loadLabel(packageManager).toString()).any { label -> label in candidates }
        }
        if (matches.size != 1) return false
        val pkg = matches.single().activityInfo.packageName
        return packageManager.getLaunchIntentForPackage(pkg)?.let(::launch) ?: false
    }

    private fun collect(node: AccessibilityNodeInfo?, output: MutableList<AccessibilityNodeInfo>) {
        if (node == null || !node.isVisibleToUser) return
        output.add(node)
        for (index in 0 until node.childCount) collect(node.getChild(index), output)
    }

    private fun click(label: String): Boolean {
        val wanted = CommandParser.normalize(label)
        if (wanted.isBlank()) return false
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        collect(rootInActiveWindow, nodes)
        val matches = nodes.filter {
            CommandParser.normalize((it.text ?: it.contentDescription ?: "").toString()) == wanted
        }
        if (matches.size != 1) {
            say(if (matches.isEmpty()) "لم أجد عنصراً بهذا الاسم" else "وجدت أكثر من عنصر مطابق؛ لم أضغط أيّاً منها")
            return false
        }
        var target: AccessibilityNodeInfo? = matches.single()
        while (target != null && !target.isClickable) target = target.parent
        if (target == null) return false
        val danger = listOf("حذف", "احذف", "شراء", "اشتر", "دفع", "ادفع", "ارسال", "ارسل", "delete", "buy", "pay", "send")
        val targetText = CommandParser.normalize((target.text ?: target.contentDescription ?: "").toString())
        if (danger.any { it in targetText || it in wanted }) {
            say("هذا إجراء حساس. أكمله يدوياً بعد مراجعة التفاصيل.")
            return false
        }
        return target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    private fun type(value: String): Boolean {
        val field = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
        if (value.isBlank() || field.isPassword || !field.isEditable) return false
        val current = if (field.isShowingHintText) "" else field.text?.toString().orEmpty()
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, current + value)
        }
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }
}
