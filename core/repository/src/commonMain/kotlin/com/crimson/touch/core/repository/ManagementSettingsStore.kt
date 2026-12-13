package com.crimson.touch.core.repository

import com.crimson.touch.core.model.ManagementSettings

/** Platform implementations must persist settings and protect the API key with the OS keystore. */
interface ManagementSettingsStore {
    suspend fun readSettings(): ManagementSettings
    suspend fun writeSettings(settings: ManagementSettings)
    suspend fun updateSettings(transform: (ManagementSettings) -> ManagementSettings) {
        writeSettings(transform(readSettings()))
    }
    suspend fun readTorznabApiKey(): String?
    suspend fun writeTorznabApiKey(apiKey: String?)
}

/** Persists a user-confirmed provider entry for an AniList title. */
class ProviderMediaMappingStore(private val settings: ManagementSettingsStore) {
    suspend fun get(providerId: String, anilistId: Long): String? =
        settings.readSettings().providerMediaMappings[key(providerId, anilistId)]

    suspend fun save(providerId: String, anilistId: Long, mediaId: String) {
        require(providerId.isNotBlank() && anilistId > 0L && mediaId.isNotBlank())
        settings.updateSettings { current ->
            current.copy(providerMediaMappings = current.providerMediaMappings + (key(providerId, anilistId) to mediaId))
        }
    }

    /** Saves a match only after the user explicitly chooses a result. */
    suspend fun saveManualSelection(providerId: String, anilistId: Long, mediaId: String) {
        require(providerId.isNotBlank() && anilistId > 0L && mediaId.isNotBlank())
        settings.updateSettings { current ->
            current.copy(
                providerMediaMappings = current.providerMediaMappings + (key(providerId, anilistId) to mediaId),
                preferredMediaProviders = current.preferredMediaProviders + (anilistId.toString() to providerId)
            )
        }
    }

    suspend fun clear(providerId: String, anilistId: Long) {
        settings.updateSettings { current ->
            current.copy(providerMediaMappings = current.providerMediaMappings - key(providerId, anilistId))
        }
    }

    suspend fun getPreferredProvider(anilistId: Long): String? =
        settings.readSettings().preferredMediaProviders[anilistId.toString()]

    suspend fun savePreferredProvider(anilistId: Long, providerId: String) {
        require(anilistId > 0L && providerId.isNotBlank())
        settings.updateSettings { current ->
            current.copy(preferredMediaProviders = current.preferredMediaProviders + (anilistId.toString() to providerId))
        }
    }

    private fun key(providerId: String, anilistId: Long): String = "$providerId:$anilistId"
}

/** Stores validated extension package files in app-private storage. */
interface InstalledExtensionPackageStore {
    suspend fun readAll(): Map<String, String>
    suspend fun write(id: String, packageJson: String)
    suspend fun writeBytes(id: String, bytes: ByteArray) {}
    suspend fun readAllBytes(): Map<String, ByteArray> = emptyMap()
    suspend fun delete(id: String)
}
