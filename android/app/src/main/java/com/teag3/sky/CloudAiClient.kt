package com.teag3.sky

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object CloudAiClient {
    fun complete(context: Context, prompt: String): String {
        require(prompt.isNotBlank()) { "الرسالة فارغة." }
        val endpoint = CloudSettings.endpoint(context)
        require(endpoint.startsWith("https://", true)) { "عنوان الخدمة يجب أن يستخدم HTTPS." }
        val key = CloudSettings.apiKey(context)
        require(key.isNotBlank()) { "لم يتم حفظ مفتاح API." }
        val model = CloudSettings.model(context)
        require(model.isNotBlank()) { "اسم النموذج غير محدد." }

        val parsedUrl = URL(endpoint)
        require(parsedUrl.protocol.equals("https", ignoreCase = true) && !parsedUrl.host.isNullOrBlank()) { "عنوان المزود غير صالح أو غير آمن." }
        val connection = (parsedUrl.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $key")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val body = JSONObject()
                .put("model", model)
                .put("messages", JSONArray().put(
                    JSONObject().put("role", "user").put("content", prompt)
                ))
                .put("temperature", 0.2)
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val detail = runCatching { JSONObject(response).optJSONObject("error")?.optString("message") }.getOrNull()
                throw IllegalStateException(detail?.takeIf { it.isNotBlank() } ?: "خدمة الذكاء السحابي أعادت HTTP $code")
            }
            val content = JSONObject(response).optJSONArray("choices")
                ?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty()
            return content.ifBlank { throw IllegalStateException("الخدمة لم تُرجع نصاً.") }
        } finally {
            connection.disconnect()
        }
    }
}
