package com.teag3.sky

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch
import java.io.File
import java.io.FileOutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val green = 0xFF2E7D66.toInt()
    private val ink = 0xFF10231D.toInt()
    private val ioWorker = Executors.newSingleThreadExecutor()
    private lateinit var modelStatus: TextView
    private lateinit var accessibilityStatus: TextView
    private lateinit var importModelButton: MaterialButton

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.statusBarColor = ink
        window.navigationBarColor = ink
        val profile = DeviceProfile.detect(this)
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
        page.addView(section("ملاءمة الجهاز"))
        page.addView(card(TextView(this).apply {
            text = profileSummary(profile)
            textSize = 13f
            setTextColor(ink)
        }))
        accessibilityStatus = TextView(this).apply {
            textSize = 14f
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        refreshAccessibilityStatus()
        page.addView(card(accessibilityStatus))

        page.addView(section("التحكم الصوتي"))
        page.addView(MaterialButton(this).apply {
            text = getString(R.string.start_voice)
            setBackgroundColor(green)
            setOnClickListener {
                if (!isAccessibilityEnabled()) {
                    Toast.makeText(this@MainActivity, "فعّل خدمة TEaG3sky للتحكم بالشاشة أولاً.", Toast.LENGTH_LONG).show()
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                } else if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this@MainActivity, arrayOf(Manifest.permission.RECORD_AUDIO), 41)
                } else {
                    startActivity(Intent(this@MainActivity, ListenActivity::class.java))
                }
            }
        })
        page.addView(section("لغة التعرف الصوتي"))
        val locales = ArabicLocale.values()
        val localeSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, locales.map { it.label })
            setSelection(locales.indexOf(Preferences.arabicLocale(this@MainActivity)).coerceAtLeast(0))
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                    Preferences.setArabicLocale(this@MainActivity, locales[position])
                }
            }
        }
        page.addView(localeSpinner)
        page.addView(section("تفضيلات الصوت"))
        page.addView(MaterialSwitch(this).apply {
            text = "الأولوية للتعرف المحلي دون إنترنت"
            isChecked = Preferences.speechMode(this@MainActivity) == SpeechMode.LOCAL_FIRST
            setOnCheckedChangeListener { _, checked -> Preferences.setSpeechMode(this@MainActivity, if (checked) SpeechMode.LOCAL_FIRST else SpeechMode.ONLINE) }
        })
        page.addView(section("الذكاء الاصطناعي"))
        page.addView(MaterialSwitch(this).apply {
            text = "استخدام المحلي أولاً مع السحابي كخيار احتياطي"
            isChecked = Preferences.aiMode(this@MainActivity) == AiMode.BOTH || Preferences.aiMode(this@MainActivity) == AiMode.LOCAL_FIRST
            setOnCheckedChangeListener { _, checked -> Preferences.setAiMode(this@MainActivity, if (checked) AiMode.BOTH else AiMode.CLOUD) }
        })
        page.addView(TextView(this).apply {
            text = "الأوامر الأساسية تعمل محلياً. يمكنك استخدام نموذج محلي على الأجهزة المناسبة، أو إعداد مزود سحابي متوافق مع OpenAI API. اختر وضع المعالجة من هنا."
            textSize = 12f
            setTextColor(0xFF52665E.toInt())
            setPadding(0, dp(4), 0, dp(12))
        })
        page.addView(section("النموذج المحلي"))
        modelStatus = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFF52665E.toInt())
            text = modelStatusText()
            setPadding(0, 0, 0, dp(8))
        }
        page.addView(modelStatus)
        importModelButton = MaterialButton(this).apply {
            text = "استيراد ملف نموذج ‎.litertlm"
            setOnClickListener { chooseLocalModel() }
        }
        page.addView(importModelButton)
        page.addView(MaterialButton(this).apply {
            text = "فتح المساعد المحلي"
            setOnClickListener { openLocalAssistant(profile) }
        })
        page.addView(MaterialButton(this).apply {
            text = "إعداد الذكاء الاصطناعي السحابي والمحادثة"
            setOnClickListener { startActivity(Intent(this@MainActivity, CloudAiActivity::class.java)) }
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

    private fun modelFile(): File = File(File(filesDir, "models"), "assistant.litertlm")

    private fun modelStatusText(): String {
        val file = modelFile()
        return if (file.isFile && file.length() > 0L) {
            "النموذج مستورد: ${file.length() / (1024 * 1024)} MB — محفوظ داخل التطبيق."
        } else {
            "لم يتم استيراد نموذج. حجم النموذج المقترح يقارب 600 MB، ويُحفظ خارج APK."
        }
    }

    private fun chooseLocalModel() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivityForResult(intent, 42)
    }

    @Deprecated("Use the document picker result API in a future UI refactor")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 42 || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val displayName = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }.orEmpty()
        if (!displayName.endsWith(".litertlm", ignoreCase = true)) {
            Toast.makeText(this, "اختر ملفاً بامتداد .litertlm", Toast.LENGTH_LONG).show()
            return
        }
        modelStatus.text = "جارٍ استيراد النموذج والتحقق منه…"
        importModelButton.isEnabled = false
        ioWorker.execute {
            val destination = modelFile()
            val temporary = File(destination.parentFile, "assistant.litertlm.partial")
            try {
                destination.parentFile?.mkdirs()
                var copiedBytes = 0L
                contentResolver.openInputStream(uri).use { input ->
                    requireNotNull(input) { "تعذر فتح الملف المحدد" }
                    FileOutputStream(temporary).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            copiedBytes += count
                            require(copiedBytes <= 4L * 1024L * 1024L * 1024L) {
                                "حجم النموذج يتجاوز الحد الأقصى البالغ 4 GB."
                            }
                            output.write(buffer, 0, count)
                        }
                        output.flush()
                        output.fd.sync()
                    }
                }
                check(copiedBytes > 0L) { "الملف فارغ" }
                try {
                    Files.move(
                        temporary.toPath(),
                        destination.toPath(),
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING
                    )
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(
                        temporary.toPath(),
                        destination.toPath(),
                        StandardCopyOption.REPLACE_EXISTING
                    )
                }
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        modelStatus.text = modelStatusText()
                        importModelButton.isEnabled = true
                        Toast.makeText(this, "تم استيراد النموذج وحفظه بأمان.", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (error: Exception) {
                temporary.delete()
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        modelStatus.text = "فشل الاستيراد: ${error.message ?: "خطأ غير معروف"}"
                        importModelButton.isEnabled = true
                    }
                }
            }
        }
    }

    private fun openLocalAssistant(profile: DeviceProfile) {
        if (!modelFile().isFile) {
            Toast.makeText(this, "استورد ملف النموذج أولاً.", Toast.LENGTH_LONG).show()
            return
        }
        if (!profile.canOfferLocalLlm) {
            Toast.makeText(this, "هذا الجهاز غير مؤهل حالياً لتشغيل النموذج بأمان. ${profile.recommendation}", Toast.LENGTH_LONG).show()
            return
        }
        startActivity(Intent(this, LocalAiActivity::class.java))
    }

    private fun profileSummary(profile: DeviceProfile): String {
        val tier = when (profile.tier) {
            DeviceTier.LOW -> "ضعيف"
            DeviceTier.MEDIUM -> "متوسط"
            DeviceTier.HIGH -> "قوي"
        }
        val local = if (profile.canOfferLocalLlm) "متاح كتجربة اختيارية" else "غير موصى به حالياً"
        return "تصنيف الجهاز: $tier\nRAM: ${profile.totalRamMb / 1024} GB، المتاح: ${profile.availableRamMb / 1024} GB\nالأنوية: ${profile.cpuCores}\nالنموذج المحلي: $local\n${profile.recommendation}"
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

    private fun isAccessibilityEnabled(): Boolean {
        if (Settings.Secure.getInt(contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0) != 1) return false
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        val expected = ComponentName(this, ControlService::class.java).flattenToString()
        return enabledServices.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    private fun refreshAccessibilityStatus() {
        val enabled = isAccessibilityEnabled()
        accessibilityStatus.text = if (enabled) {
            "خدمة التحكم بالشاشة مفعّلة وجاهزة."
        } else {
            "خدمة التحكم بالشاشة غير مفعّلة. فعّل TEaG3sky من إعدادات إمكانية الوصول."
        }
        accessibilityStatus.setTextColor(if (enabled) green else 0xFF9A641B.toInt())
    }

    override fun onResume() {
        super.onResume()
        if (::accessibilityStatus.isInitialized) refreshAccessibilityStatus()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != 41) return
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            if (isAccessibilityEnabled()) {
                startActivity(Intent(this, ListenActivity::class.java))
            } else {
                Toast.makeText(this, "فعّل خدمة التحكم بالشاشة أولاً.", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(this, "يلزم السماح باستخدام الميكروفون لتشغيل الأوامر الصوتية.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        ioWorker.shutdown()
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
