package eu.kanade.tachiyomi.animesource

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceScreen
import eu.kanade.tachiyomi.network.ExtensionRuntimeContext

/** Runtime-compatible configurable anime source API used by installed extensions. */
interface ConfigurableAnimeSource : AnimeSource {
    fun getSourcePreferences(): SharedPreferences {
        val context = ExtensionRuntimeContext.context
            ?: error("Extension context was not attached")
        return context.getSharedPreferences(preferenceKey(), Context.MODE_PRIVATE)
    }

    fun setupPreferenceScreen(screen: PreferenceScreen)
}

fun ConfigurableAnimeSource.preferenceKey(): String = "source_$id"
