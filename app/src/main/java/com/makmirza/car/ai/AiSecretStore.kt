package com.makmirza.car.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AiSecretStore(context: Context) {

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "makmirza_car2_ai_aes_key"
        private const val PREF_FILE = "makmirza_car2_ai_vault"
        private const val KEY_GEMINI = "enc_gemini_key"
        private const val KEY_CUSTOM = "enc_custom_key"
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)

    fun saveGeminiKey(rawKey: String) = saveEncrypted(KEY_GEMINI, rawKey.trim())
    fun loadGeminiKey(): String = loadDecrypted(KEY_GEMINI)

    fun saveCustomKey(rawKey: String) = saveEncrypted(KEY_CUSTOM, rawKey.trim())
    fun loadCustomKey(): String = loadDecrypted(KEY_CUSTOM)

    fun hasKeyFor(provider: String): Boolean {
        return if (provider == "OPENAI_COMPAT") loadCustomKey().isNotBlank() else loadGeminiKey().isNotBlank()
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        kg.init(spec)
        return kg.generateKey()
    }

    private fun saveEncrypted(prefKey: String, value: String) {
        if (value.isEmpty()) {
            prefs.edit().remove(prefKey).apply()
            return
        }
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val enc = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + enc.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(enc, 0, combined, 1 + iv.size, enc.size)
            val b64 = Base64.encodeToString(combined, Base64.NO_WRAP)
            prefs.edit().putString(prefKey, b64).apply()
        } catch (_: Throwable) { }
    }

    private fun loadDecrypted(prefKey: String): String {
        val b64 = prefs.getString(prefKey, null) ?: return ""
        return try {
            val combined = Base64.decode(b64, Base64.NO_WRAP)
            val ivLen = combined[0].toInt() and 0xFF
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val enc = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(enc), Charsets.UTF_8)
        } catch (_: Throwable) {
            ""
        }
    }
}
