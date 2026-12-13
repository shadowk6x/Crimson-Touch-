package com.crimson.touch

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Stores the AniList bearer token encrypted with an Android Keystore key. */
object AniListTokenStore {
    private const val PREFERENCES = "crimson_anilist_credentials"
    private const val TOKEN = "access_token_aes_gcm"
    private const val LEGACY_PREFERENCES = "crimson_touch_ui"
    private const val LEGACY_TOKEN = "anilist_token"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "crimson.anilist.credentials.v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    @Synchronized
    fun read(context: Context): String? {
        val encoded = preferences(context).getString(TOKEN, null) ?: return null
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        require(combined.size > IV_BYTES) { "Stored AniList credential is malformed." }
        val iv = combined.copyOfRange(0, IV_BYTES)
        val ciphertext = combined.copyOfRange(IV_BYTES, combined.size)
        return Cipher.getInstance(TRANSFORMATION).run {
            init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, iv))
            String(doFinal(ciphertext), Charsets.UTF_8)
        }
    }

    /** Migrates the old plaintext preference only after the encrypted write succeeds. */
    @Synchronized
    fun readOrMigrate(context: Context): String? {
        val legacyPreferences = context.applicationContext
            .getSharedPreferences(LEGACY_PREFERENCES, Context.MODE_PRIVATE)
        read(context)?.let { token ->
            if (legacyPreferences.contains(LEGACY_TOKEN)) {
                check(legacyPreferences.edit().remove(LEGACY_TOKEN).commit()) {
                    "Could not remove the plaintext AniList credential."
                }
            }
            return token
        }
        val legacy = legacyPreferences.getString(LEGACY_TOKEN, null)
            ?.takeIf(String::isNotBlank)
            ?: return null

        write(context, legacy)
        check(legacyPreferences.edit().remove(LEGACY_TOKEN).commit()) {
            "Could not remove the plaintext AniList credential."
        }
        return legacy
    }

    @Synchronized
    fun write(context: Context, token: String?) {
        val prefs = preferences(context)
        if (token.isNullOrBlank()) {
            check(prefs.edit().remove(TOKEN).commit()) { "Could not clear the AniList credential." }
            return
        }

        val plaintext = token.toByteArray(Charsets.UTF_8)
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey())
            val ciphertext = cipher.doFinal(plaintext)
            try {
                val combined = cipher.iv + ciphertext
                try {
                    check(prefs.edit().putString(TOKEN, Base64.encodeToString(combined, Base64.NO_WRAP)).commit()) {
                        "Could not save the encrypted AniList credential."
                    }
                } finally {
                    combined.fill(0)
                }
            } finally {
                ciphertext.fill(0)
            }
        } finally {
            plaintext.fill(0)
        }
    }

    private fun preferences(context: Context) = context.applicationContext
        .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).run {
            init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build()
            )
            generateKey()
        }
    }
}
