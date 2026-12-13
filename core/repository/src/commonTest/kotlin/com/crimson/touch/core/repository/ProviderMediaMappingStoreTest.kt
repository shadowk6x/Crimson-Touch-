package com.crimson.touch.core.repository

import com.crimson.touch.core.model.ManagementSettings
import com.crimson.touch.core.model.Media
import com.crimson.touch.core.model.MediaTitle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class ProviderMediaMappingStoreTest {
    @Test
    fun manualSelectionUsesProviderScopedIdAndSavedMappingPersistsAndClears() = runTest {
        val settings = FakeSettings()
        val mappings = ProviderMediaMappingStore(settings)
        val results = listOf(
            Media(id = "provider-1", title = MediaTitle(userPreferred = "Wrong")),
            Media(id = "provider:second", title = MediaTitle(userPreferred = "Correct"))
        )
        val selected = selectManualProviderMedia(results, "provider:second")
        assertEquals("Correct", selected?.title?.userPreferred)

        mappings.save("sample-provider", 42L, selected!!.id)
        assertEquals("provider:second", mappings.get("sample-provider", 42L))
        assertNull(mappings.get("another-provider", 42L))
        mappings.clear("sample-provider", 42L)
        assertNull(mappings.get("sample-provider", 42L))
    }

    private class FakeSettings : ManagementSettingsStore {
        private var settings = ManagementSettings()
        override suspend fun readSettings() = settings
        override suspend fun writeSettings(settings: ManagementSettings) { this.settings = settings }
        override suspend fun readTorznabApiKey(): String? = null
        override suspend fun writeTorznabApiKey(apiKey: String?) = Unit
    }
}
