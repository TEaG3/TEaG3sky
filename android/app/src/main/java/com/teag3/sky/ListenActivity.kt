package com.teag3.sky

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class ListenActivity : Activity() {
    private var recognizer: SpeechRecognizer? = null
    private var completed = false

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 41)
        } else {
            startRecognition()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != 41) return
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            startRecognition()
        } else {
            toast("يلزم السماح باستخدام الميكروفون لتشغيل الأوامر الصوتية")
            finish()
        }
    }

    private fun startRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast("لا تتوفر خدمة التعرف على الكلام في هذا الجهاز")
            finish()
            return
        }

        val mode = Preferences.speechMode(this)
        val localAvailable = Build.VERSION.SDK_INT >= 31 &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(this)
        if (mode == SpeechMode.OFFLINE_ONLY && !localAvailable) {
            toast("التعرف الصوتي المحلي غير متوفر على هذا الجهاز")
            finish()
            return
        }

        recognizer = try {
            if (mode != SpeechMode.ONLINE && localAvailable && Build.VERSION.SDK_INT >= 31) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(this)
            } else {
                SpeechRecognizer.createSpeechRecognizer(this)
            }
        } catch (error: Exception) {
            if (mode == SpeechMode.OFFLINE_ONLY) {
                toast("تعذر تشغيل التعرف الصوتي المحلي")
                finish()
                return
            }
            runCatching { SpeechRecognizer.createSpeechRecognizer(this) }.getOrNull()
        }

        val activeRecognizer = recognizer
        if (activeRecognizer == null) {
            toast("تعذر تهيئة خدمة التعرف الصوتي")
            finish()
            return
        }

        activeRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
            override fun onPartialResults(partialResults: Bundle?) = Unit

            override fun onError(error: Int) {
                if (completed || isFinishing || isDestroyed) return
                completed = true
                val message = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "تعذر التقاط الصوت. تحقق من الميكروفون."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "إذن الميكروفون غير متاح."
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "تعذر الاتصال بخدمة التعرف الصوتي."
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "لم نلتقط كلاماً واضحاً. حاول مرة أخرى."
                    else -> "تعذر فهم الصوت. حاول مرة أخرى."
                }
                toast(message)
                finish()
            }

            override fun onResults(results: Bundle?) {
                if (completed || isFinishing || isDestroyed) return
                completed = true
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim()
                finish()
                if (spoken.isNullOrBlank()) {
                    toast("لم يتم التعرف على أي كلام.")
                    return
                }
                val service = ControlService.instance
                if (service == null) {
                    toast("خدمة التحكم غير جاهزة. فعّل خدمة TEaG3sky ثم أعد المحاولة.")
                } else {
                    service.runCommand(spoken)
                }
            }
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Preferences.arabicLocale(this@ListenActivity).tag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, Preferences.arabicLocale(this@ListenActivity).tag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "تكلّم الآن — العربية أو اللهجة العراقية")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, mode != SpeechMode.ONLINE)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        try {
            activeRecognizer.startListening(intent)
        } catch (_: Exception) {
            toast("تعذر بدء الاستماع. أغلق أي تطبيق يستخدم الميكروفون ثم حاول مجدداً.")
            finish()
        }
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    override fun onDestroy() {
        recognizer?.cancel()
        recognizer?.destroy()
        recognizer = null
        super.onDestroy()
    }
}
