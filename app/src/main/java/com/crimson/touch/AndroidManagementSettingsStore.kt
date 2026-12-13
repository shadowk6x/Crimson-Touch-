package com.crimson.touch

import android.content.Context
import android.util.Base64
import android.util.AtomicFile
import com.crimson.touch.core.model.ManagementSettings
import com.crimson.touch.core.repository.InstalledExtensionPackageStore
import com.crimson.touch.core.repository.ManagementSettingsStore
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Non-secret preferences use app-private storage; the indexer key is AES-GCM encrypted with a Keystore key. */
class AndroidManagementSettingsStore(val context: Context) : ManagementSettingsStore, InstalledExtensionPackageStore {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val credentialPreferences = context.applicationContext.getSharedPreferences(CREDENTIAL_PREFERENCES, Context.MODE_PRIVATE)
    val packageDirectory = File(context.applicationContext.filesDir, "extension-packages")

    override suspend fun readSettings(): ManagementSettings =
        synchronized(SETTINGS_LOCK) {
            preferences.getString(SETTINGS, null)?.let { Json.decodeFromString<ManagementSettings>(it) }
                ?: ManagementSettings()
        }

    override suspend fun writeSettings(settings: ManagementSettings) {
        synchronized(SETTINGS_LOCK) {
            check(preferences.edit().putString(SETTINGS, Json.encodeToString(settings)).commit()) {
                "Could not save management settings."
            }
        }
    }

    override suspend fun updateSettings(transform: (ManagementSettings) -> ManagementSettings) {
        synchronized(SETTINGS_LOCK) {
            val current = preferences.getString(SETTINGS, null)
                ?.let { Json.decodeFromString<ManagementSettings>(it) }
                ?: ManagementSettings()
            val updated = transform(current)
            check(preferences.edit().putString(SETTINGS, Json.encodeToString(updated)).commit()) {
                "Could not save management settings."
            }
        }
    }

    override suspend fun readTorznabApiKey(): String? {
        credentialPreferences.getString(ENCRYPTED_KEY, null)?.let { stored ->
            val value = decryptApiKey(stored)
            if (preferences.contains(ENCRYPTED_KEY)) {
                check(preferences.edit().remove(ENCRYPTED_KEY).commit()) {
                    "Could not remove the old protected indexer key."
                }
            }
            return value
        }
        val legacy = preferences.getString(ENCRYPTED_KEY, null) ?: return null
        val value = decryptApiKey(legacy)
        check(credentialPreferences.edit().putString(ENCRYPTED_KEY, legacy).commit()) {
            "Could not migrate the protected indexer key."
        }
        check(preferences.edit().remove(ENCRYPTED_KEY).commit()) {
            "Could not remove the old protected indexer key."
        }
        return value
    }

    private fun decryptApiKey(stored: String): String {
        val combined = Base64.decode(stored, Base64.NO_WRAP)
        require(combined.size > GCM_IV_BYTES) { "Stored indexer key is malformed." }
        val iv = combined.copyOfRange(0, GCM_IV_BYTES)
        val ciphertext = combined.copyOfRange(GCM_IV_BYTES, combined.size)
        return Cipher.getInstance(TRANSFORMATION).run {
            init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(doFinal(ciphertext), Charsets.UTF_8)
        }
    }

    override suspend fun writeTorznabApiKey(apiKey: String?) {
        if (apiKey.isNullOrBlank()) {
            check(credentialPreferences.edit().remove(ENCRYPTED_KEY).commit()) { "Could not clear the stored indexer key." }
            check(preferences.edit().remove(ENCRYPTED_KEY).commit()) { "Could not clear the old stored indexer key." }
            return
        }
        val encrypted = Cipher.getInstance(TRANSFORMATION).run {
            init(Cipher.ENCRYPT_MODE, secretKey())
            iv + doFinal(apiKey.toByteArray(Charsets.UTF_8))
        }
        check(credentialPreferences.edit().putString(ENCRYPTED_KEY, Base64.encodeToString(encrypted, Base64.NO_WRAP)).commit()) {
            "Could not save the encrypted indexer key."
        }
        check(preferences.edit().remove(ENCRYPTED_KEY).commit()) { "Could not remove the old protected indexer key." }
    }

    override suspend fun readAll(): Map<String, String> {
        if (!packageDirectory.exists()) return emptyMap()
        return packageDirectory.listFiles().orEmpty().filter {
            it.isFile && it.name.endsWith(".json") && PACKAGE_ID.matches(it.name.removeSuffix(".json"))
        }
            .associate { file -> file.name.removeSuffix(".json") to AtomicFile(file).openRead().bufferedReader().use { it.readText() } }
    }

    override suspend fun write(id: String, packageJson: String) {
        require(PACKAGE_ID.matches(id)) { "Invalid installed package ID." }
        require(packageJson.encodeToByteArray().size <= PACKAGE_MAX_BYTES) { "Extension package exceeds the size limit." }
        check(packageDirectory.exists() || packageDirectory.mkdirs()) { "Could not create extension package storage." }
        val atomicFile = AtomicFile(File(packageDirectory, "$id.json"))
        val stream = atomicFile.startWrite()
        try {
            stream.write(packageJson.toByteArray(Charsets.UTF_8))
            atomicFile.finishWrite(stream)
        } catch (error: Exception) {
            atomicFile.failWrite(stream)
            throw error
        }
    }

    override suspend fun writeBytes(id: String, bytes: ByteArray) {
        require(PACKAGE_ID.matches(id)) { "Invalid installed extension ID." }
        require(bytes.size <= APK_MAX_BYTES) { "Extension APK exceeds the size limit." }
        check(packageDirectory.exists() || packageDirectory.mkdirs()) { "Could not create extension package storage." }
        val atomicFile = AtomicFile(File(packageDirectory, "$id.apk"))
        val stream = atomicFile.startWrite()
        try {
            stream.write(bytes)
            atomicFile.finishWrite(stream)
        } catch (error: Exception) {
            atomicFile.failWrite(stream)
            throw error
        }
    }

    override suspend fun readAllBytes(): Map<String, ByteArray> {
        if (!packageDirectory.exists()) return emptyMap()
        return packageDirectory.listFiles().orEmpty()
            .filter {
                it.isFile && (it.name.endsWith(".apk") || it.name.endsWith(".ext")) &&
                    PACKAGE_ID.matches(it.nameWithoutExtension)
            }
            .associate { file -> file.nameWithoutExtension to file.readBytes() }
    }

    override suspend fun delete(id: String) {
        require(PACKAGE_ID.matches(id)) { "Invalid installed package ID." }
        AtomicFile(File(packageDirectory, "$id.json")).delete()
        File(packageDirectory, "$id.apk").delete()
        File(packageDirectory, "$id.ext").delete()
    }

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

    private companion object {
        const val PREFERENCES = "crimson_management"
        const val CREDENTIAL_PREFERENCES = "crimson_management_credentials"
        const val SETTINGS = "settings_json"
        val SETTINGS_LOCK = Any()
        const val ENCRYPTED_KEY = "torznab_api_key_aes_gcm"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "crimson.torznab.credentials.v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_BYTES = 12
        const val GCM_TAG_BITS = 128
        const val PACKAGE_MAX_BYTES = 256 * 1024
        const val APK_MAX_BYTES = 200 * 1024 * 1024
        val PACKAGE_ID = Regex("[a-z0-9][a-z0-9._-]{1,63}")
    }
}
