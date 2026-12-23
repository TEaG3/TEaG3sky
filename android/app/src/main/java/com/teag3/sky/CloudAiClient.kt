package com.teag3.sky

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

object CloudAiClient {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 60_000
    private const val MAX_RESPONSE_BYTES = 1_048_576

    fun complete(context: Context, prompt: String): String {
        require(prompt.isNotBlank()) { "الرسالة فارغة." }
        require(prompt.length <= 20_000) { "الرسالة طويلة جداً؛ اختصرها ثم أعد المحاولة." }

        val endpoint = CloudSettings.endpoint(context)
        val parsedUrl = runCatching { URL(endpoint) }
            .getOrElse { throw IllegalArgumentException("عنوان المزود غير صالح.") }
        require(
            parsedUrl.protocol.equals("https", ignoreCase = true) &&
                parsedUrl.host.isNotBlank() &&
                parsedUrl.userInfo == null &&
                parsedUrl.ref == null
        ) { "استخدم رابط HTTPS صحيحاً من دون بيانات دخول أو جزء إضافي في الرابط." }

        val key = CloudSettings.apiKey(context)
        require(key.isNotBlank()) { "لم يتم حفظ مفتاح API." }
        val model = CloudSettings.model(context)
        require(model.isNotBlank()) { "اسم النموذج غير محدد." }

        val connection = (parsedUrl.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            useCaches = false
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Authorization", "Bearer $key")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Connection", "close")
        }

        try {
            val body = JSONObject()
                .put("model", model)
                .put("messages", JSONArray().put(
                    JSONObject().put("role", "user").put("content", prompt)
                ))
                .put("temperature", 0.2)

            connection.outputStream.use { output ->
                output.write(body.toString().toByteArray(Charsets.UTF_8))
                output.flush()
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.use { input ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(8_192)
                var total = 0
                while (true) {
                    val count = input.read(chunk)
                    if (count < 0) break
                    total += count
                    require(total <= MAX_RESPONSE_BYTES) { "استجابة المزود أكبر من الحد المسموح." }
                    buffer.write(chunk, 0, count)
                }
                buffer.toString(Charsets.UTF_8.name())
            }.orEmpty()

            if (code !in 200..299) {
                val detail = runCatching {
                    JSONObject(response).optJSONObject("error")?.optString("message")
                }.getOrNull()
                throw IllegalStateException(
                    detail?.takeIf { it.isNotBlank() }?.take(300)
                        ?: "خدمة الذكاء السحابي أعادت HTTP $code"
                )
            }

            val content = JSONObject(response).optJSONArray("choices")
                ?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty()
            return content.trim().ifBlank { throw IllegalStateException("الخدمة لم تُرجع نصاً.") }
        } finally {
            connection.disconnect()
        }
    }
}
