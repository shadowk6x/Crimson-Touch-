package eu.kanade.tachiyomi.network

import android.content.Context

object ExtensionRuntimeContext {
    @Volatile
    var context: Context? = null
}
