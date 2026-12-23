package com.teag3.sky

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object CloudSettings {
    private const val PREFS = "teag3sky_cloud"
    private const val ALIAS = "teag3sky_cloud_api_key_v1"
    private const val ENDPOINT = "endpoint"
    private const val MODEL = "model"
    private const val KEY = "key_ciphertext"
    private const val IV = "key_iv"

    fun endpoint(context: Context) = context.getSharedPreferences(PREFS, 0)
        .getString(ENDPOINT, "https://api.openai.com/v1/chat/completions").orEmpty()
    fun model(context: Context) = context.getSharedPreferences(PREFS, 0)
        .getString(MODEL, "").orEmpty()

    fun hasKey(context: Context): Boolean = context.getSharedPreferences(PREFS, 0)
        .contains(KEY)

    fun save(context: Context, endpoint: String, model: String, apiKey: String) {
        require(endpoint.startsWith("https://", ignoreCase = true)) { "يجب استخدام عنوان HTTPS آمن." }
        require(model.isNotBlank()) { "اسم النموذج مطلوب." }
        require(apiKey.isNotBlank() || hasKey(context)) { "مفتاح API مطلوب." }
        val editor = context.getSharedPreferences(PREFS, 0).edit()
            .putString(ENDPOINT, endpoint.trim())
            .putString(MODEL, model.trim())
        if (apiKey.isNotBlank()) {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey())
            val encrypted = cipher.doFinal(apiKey.toByteArray(Charsets.UTF_8))
            editor.putString(KEY, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
        }
        editor.apply()
    }

    fun apiKey(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val ciphertext = prefs.getString(KEY, null) ?: return ""
        val iv = prefs.getString(IV, null) ?: return ""
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            secretKey(),
            GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP))
        )
        return String(cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)), Charsets.UTF_8)
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, 0).edit().clear().apply()
        runCatching {
            val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            store.deleteEntry(ALIAS)
        }
    }

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
