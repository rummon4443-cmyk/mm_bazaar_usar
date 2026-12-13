package com.mmbazaar.user.core.datastore

import android.content.Context
import android.util.Base64
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores Supabase session credentials encrypted with an AES-256 key held by Android Keystore.
 * Existing plaintext sessions are migrated once and the old preference file is cleared.
 */
class SecureSessionStore(context: Context) {
    private val appContext = context.applicationContext
    private val securePrefs = appContext.getSharedPreferences(SECURE_PREFS, Context.MODE_PRIVATE)
    private val legacyPrefs = appContext.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)

    init {
        migrateLegacySession()
    }

    fun getString(key: String): String? {
        val encrypted = securePrefs.getString(key, null) ?: return null
        return runCatching { decrypt(encrypted) }.getOrElse {
            securePrefs.edit().remove(key).apply()
            null
        }
    }

    fun getLong(key: String, defaultValue: Long = 0L): Long =
        getString(key)?.toLongOrNull() ?: defaultValue

    fun putSession(values: Map<String, String>) {
        val editor = securePrefs.edit()
        values.forEach { (key, value) -> editor.putString(key, encrypt(value)) }
        editor.apply()
    }

    fun clear() {
        securePrefs.edit().clear().apply()
    }

    private fun migrateLegacySession() {
        if (securePrefs.getBoolean(MIGRATED_KEY, false)) return
        val values = linkedMapOf<String, String>()
        listOf("access", "refresh", "uid", "email").forEach { key ->
            legacyPrefs.getString(key, null)?.let { values[key] = it }
        }
        legacyPrefs.getLong("expires_at", 0L).takeIf { it > 0L }?.let {
            values["expires_at"] = it.toString()
        }
        if (values.isNotEmpty()) putSession(values)
        securePrefs.edit().putBoolean(MIGRATED_KEY, true).commit()
        legacyPrefs.edit().clear().commit()
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val payload = ByteBuffer.allocate(cipher.iv.size + encrypted.size)
            .put(cipher.iv)
            .put(encrypted)
            .array()
        return Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    private fun decrypt(value: String): String {
        val payload = Base64.decode(value, Base64.NO_WRAP)
        require(payload.size > IV_LENGTH) { "Invalid encrypted session value" }
        val buffer = ByteBuffer.wrap(payload)
        val iv = ByteArray(IV_LENGTH).also(buffer::get)
        val encrypted = ByteArray(buffer.remaining()).also(buffer::get)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
        return String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val SECURE_PREFS = "mmb_user_session_secure"
        const val LEGACY_PREFS = "mmb_user_session"
        const val MIGRATED_KEY = "__legacy_session_migrated"
        const val KEY_ALIAS = "mmb_user_session_aes"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH = 12
        const val TAG_LENGTH_BITS = 128
    }
}
