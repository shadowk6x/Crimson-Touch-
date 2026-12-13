package com.crimson.touch.core.repository

import dalvik.system.PathClassLoader
import java.io.InputStream
import java.net.URL
import java.util.Enumeration

class ChildFirstPathClassLoader(
    dexPath: String,
    librarySearchPath: String?,
    parent: ClassLoader
) : PathClassLoader(dexPath, librarySearchPath, parent) {

    private val systemClassLoader: ClassLoader? = getSystemClassLoader()

    override fun loadClass(name: String?, resolve: Boolean): Class<*> {
        var loaded = findLoadedClass(name)
        if (loaded == null && name != null && isSharedClass(name)) {
            loaded = try {
                parent?.loadClass(name)
            } catch (_: ClassNotFoundException) {
                null
            }
        }
        if (loaded == null && systemClassLoader != null) {
            try {
                loaded = systemClassLoader.loadClass(name)
            } catch (_: ClassNotFoundException) {
                // Continue with this extension APK.
            }
        }
        if (loaded == null) {
            loaded = try {
                findClass(name)
            } catch (_: ClassNotFoundException) {
                super.loadClass(name, resolve)
            }
        }
        if (resolve) resolveClass(loaded)
        return loaded
    }

    private fun isSharedClass(name: String): Boolean =
        name.startsWith("java.") ||
            name.startsWith("javax.") ||
            name.startsWith("kotlin.") ||
            name.startsWith("kotlinx.") ||
            name.startsWith("androidx.") ||
            name.startsWith("okhttp3.") ||
            name.startsWith("okio.") ||
            name.startsWith("eu.kanade.tachiyomi.animesource.") ||
            name.startsWith("eu.kanade.tachiyomi.source.") ||
            name.startsWith("eu.kanade.tachiyomi.network.") ||
            name.startsWith("com.crimson.touch.")

    override fun getResource(name: String?): URL? {
        return systemClassLoader?.getResource(name)
            ?: findResource(name)
            ?: super.getResource(name)
    }

    override fun getResources(name: String?): Enumeration<URL> {
        val systemUrls = systemClassLoader?.getResources(name)
        val localUrls = findResources(name)
        val parentUrls = parent?.getResources(name)
        val urls = buildList {
            while (systemUrls?.hasMoreElements() == true) add(systemUrls.nextElement())
            while (localUrls?.hasMoreElements() == true) add(localUrls.nextElement())
            while (parentUrls?.hasMoreElements() == true) add(parentUrls.nextElement())
        }
        return object : Enumeration<URL> {
            val iterator = urls.iterator()
            override fun hasMoreElements() = iterator.hasNext()
            override fun nextElement() = iterator.next()
        }
    }

    override fun getResourceAsStream(name: String?): InputStream? {
        return try {
            getResource(name)?.openStream()
        } catch (_: Exception) {
            null
        }
    }
}
