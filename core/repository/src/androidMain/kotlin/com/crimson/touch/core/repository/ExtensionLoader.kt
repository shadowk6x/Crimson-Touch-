package com.crimson.touch.core.repository

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import dalvik.system.PathClassLoader
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.AnimeSourceFactory
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceFactory
import eu.kanade.tachiyomi.network.ExtensionRuntimeContext
import com.crimson.touch.core.model.ExtensionType
import org.xmlpull.v1.XmlPullParser
import java.io.File

data class LoadedExtension(
    val pkgName: String,
    val versionName: String,
    val versionCode: Long,
    val animeSources: List<AnimeSource>,
    val mangaSources: List<Source>,
    val isNsfw: Boolean,
)

object ExtensionLoader {

    private val ANIME_CLASS_KEYS = listOf(
        "tachiyomi.animeextension.class",
        "aniyomi.animeextension.class",
        "tachiyomix.animeextension.class",
        "aniyomix.animeextension.class"
    )
    private val ANIME_FACTORY_KEYS = listOf(
        "tachiyomi.animeextension.factory",
        "aniyomi.animeextension.factory"
    )
    private val MANGA_CLASS_KEYS = listOf(
        "tachiyomi.extension.class",
        "mihon.extension.class",
        "tachiyomix.extension.class"
    )
    private val MANGA_FACTORY_KEYS = listOf(
        "tachiyomi.extension.factory",
        "mihon.extension.factory"
    )
    private const val METADATA_NSFW = "n.nsfw"
    private const val ANIME_FEATURE = "tachiyomi.animeextension"
    private const val MANGA_FEATURE = "tachiyomi.extension"
    private const val ANIME_FEATURE_ALIASES = "aniyomi.animeextension"
    private const val MANGA_FEATURE_ALIASES = "mihon.extension"

    private val PACKAGE_FLAGS = PackageManager.GET_CONFIGURATIONS or
            PackageManager.GET_META_DATA or
            PackageManager.GET_RECEIVERS or
            PackageManager.GET_ACTIVITIES or
            PackageManager.GET_SERVICES

    fun getExtensionDir(context: Context): File = File(context.filesDir, "extension-packages").also { it.mkdirs() }

    fun isPackageInstalled(context: Context, pkgName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(pkgName, 0)
            }
            true
        } catch (_: Exception) {
            val privateFile = File(getExtensionDir(context), "$pkgName.apk")
            privateFile.exists()
        }
    }

    private fun Bundle.findString(keys: List<String>): String? {
        for (key in keys) {
            val str = getString(key) ?: get(key)?.toString()
            if (!str.isNullOrBlank()) return str
        }
        return null
    }

    fun isPackageAnExtension(pm: PackageManager, pkgInfo: PackageInfo): Boolean {
        val pkgName = pkgInfo.packageName
        val featureNames = pkgInfo.reqFeatures.orEmpty().mapNotNull { it.name }.toSet()
        if (featureNames.any { it == ANIME_FEATURE || it == ANIME_FEATURE_ALIASES || it == "tachiyomix.animeextension" || it == "aniyomix.animeextension" || it == MANGA_FEATURE || it == MANGA_FEATURE_ALIASES || it == "tachiyomix.extension" || it == "aniyomi.extension" }) {
            return true
        }

        if (pkgName.startsWith("eu.kanade.tachiyomi.animeextension") ||
            pkgName.startsWith("eu.kanade.tachiyomi.extension") ||
            pkgName.startsWith("aniyomi.animeextension") ||
            pkgName.startsWith("mihon.extension") ||
            pkgName.contains("animeextension") ||
            pkgName.startsWith("eu.kanade.tachiyomi.extension") ||
            pkgName.startsWith("eu.kanade.tachiyomi.animeextension")
        ) {
            return true
        }

        val apkPath = pkgInfo.applicationInfo?.sourceDir ?: pkgInfo.applicationInfo?.publicSourceDir
        val meta = pkgInfo.applicationInfo?.metaData ?: try {
            pm.getApplicationInfo(pkgName, PackageManager.GET_META_DATA).metaData
        } catch (_: Exception) {
            if (!apkPath.isNullOrBlank()) extractMetaDataFromApk(apkPath) else null
        } ?: return false

        return (ANIME_CLASS_KEYS + ANIME_FACTORY_KEYS + MANGA_CLASS_KEYS + MANGA_FACTORY_KEYS).any(meta::containsKey) ||
            meta.containsKey("aniyomix.name") || meta.containsKey("aniyomix.extensionLib") ||
            meta.containsKey("tachiyomi.animeextensionLib") || meta.containsKey("aniyomi.animeextensionLib") ||
            meta.containsKey("tachiyomi.extension")
    }

    private fun extractMetaDataFromApk(apkPath: String): Bundle {
        val bundle = Bundle()
        try {
            val assetManager = AssetManager::class.java.getDeclaredConstructor().newInstance()
            val addAssetPath = AssetManager::class.java.getMethod("addAssetPath", String::class.java)
            val cookie = addAssetPath.invoke(assetManager, apkPath) as? Int ?: 0
            if (cookie != 0) {
                val parser = assetManager.openXmlResourceParser(cookie, "AndroidManifest.xml")
                var eventType = parser.eventType
                while (eventType != XmlPullParser.END_DOCUMENT) {
                    if (eventType == XmlPullParser.START_TAG && parser.name == "meta-data") {
                        var name: String? = null
                        var value: String? = null
                        for (i in 0 until parser.attributeCount) {
                            when (parser.getAttributeName(i)) {
                                "name" -> name = parser.getAttributeValue(i)
                                "value" -> value = parser.getAttributeValue(i)
                            }
                        }
                        if (!name.isNullOrBlank() && !value.isNullOrBlank()) {
                            bundle.putString(name, value)
                        }
                    }
                    eventType = parser.next()
                }
                parser.close()
            }
        } catch (_: Throwable) {}
        return bundle
    }

    fun loadExtensionFromInfo(context: Context, pkgInfo: PackageInfo): LoadedExtension? {
        val pm = context.packageManager
        val pkgName = pkgInfo.packageName

        val appInfo = (try {
            pm.getApplicationInfo(pkgName, PackageManager.GET_META_DATA)
        } catch (_: Exception) {
            pkgInfo.applicationInfo
        }) ?: return null

        val apkPath = appInfo.sourceDir ?: appInfo.publicSourceDir ?: return null

        val metaData = (appInfo.metaData ?: Bundle()).apply {
            val extracted = extractMetaDataFromApk(apkPath)
            for (key in extracted.keySet()) {
                if (!containsKey(key)) {
                    putString(key, extracted.getString(key))
                }
            }
        }

        val isNsfw = metaData.getInt(METADATA_NSFW, 0) == 1
        val animeSources = mutableListOf<AnimeSource>()
        val mangaSources = mutableListOf<Source>()

        val animeClassStr = metaData.findString(ANIME_CLASS_KEYS)
        val animeFactoryStr = metaData.findString(ANIME_FACTORY_KEYS)
        val mangaClassStr = metaData.findString(MANGA_CLASS_KEYS)
        val mangaFactoryStr = metaData.findString(MANGA_FACTORY_KEYS)

        fun loadSources(
            classStr: String?,
            isAnime: Boolean
        ) {
            if (classStr.isNullOrBlank()) return
            val rawClasses = classStr.split(";").map { it.trim() }.filter { it.isNotBlank() }
            for (rawName in rawClasses) {
                val className = if (rawName.startsWith(".")) {
                    pkgName + rawName
                } else rawName

                val obj = instantiateClass(className, apkPath, appInfo.nativeLibraryDir, context) ?: continue
                if (isAnime) {
                    when (obj) {
                        is AnimeSource -> animeSources.add(obj)
                        is AnimeSourceFactory -> animeSources.addAll(obj.createSources())
                    }
                } else {
                    when (obj) {
                        is Source -> mangaSources.add(obj)
                        is SourceFactory -> mangaSources.addAll(obj.createSources())
                    }
                }
            }
        }

        loadSources(animeClassStr, isAnime = true)
        loadSources(animeFactoryStr, isAnime = true)
        loadSources(mangaClassStr, isAnime = false)
        loadSources(mangaFactoryStr, isAnime = false)

        if (animeSources.isEmpty() && mangaSources.isEmpty()) return null

        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toLong()
        }

        return LoadedExtension(
            pkgName = pkgName,
            versionName = pkgInfo.versionName ?: "1.0.0",
            versionCode = versionCode,
            animeSources = animeSources,
            mangaSources = mangaSources,
            isNsfw = isNsfw
        )
    }

    private fun instantiateClass(
        className: String,
        apkPath: String,
        nativeLibDir: String?,
        context: Context
    ): Any? {
        val libraryPath = nativeLibDir ?: context.applicationInfo.nativeLibraryDir
        val attempts = listOf<ClassLoader>(
            ChildFirstPathClassLoader(apkPath, libraryPath, context.classLoader),
            PathClassLoader(apkPath, libraryPath, context.classLoader),
            context.classLoader
        )
        for ((index, loader) in attempts.withIndex()) {
            try {
                return Class.forName(className, false, loader).getDeclaredConstructor().newInstance()
            } catch (error: Throwable) {
                Log.w(TAG, "Extension source load attempt ${index + 1} failed for $className", error)
            }
        }
        return null
    }

    fun loadExtension(context: Context, apkFile: File): LoadedExtension? {
        if (!apkFile.exists() || !apkFile.isFile) return null
        val pm = context.packageManager
        val flags = PACKAGE_FLAGS
        val pkgInfo = try {
            pm.getPackageArchiveInfo(apkFile.absolutePath, flags)?.apply {
                applicationInfo?.let { app ->
                    app.sourceDir = apkFile.absolutePath
                    app.publicSourceDir = apkFile.absolutePath
                }
            }
        } catch (_: Exception) {
            null
        } ?: try {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_META_DATA or PackageManager.GET_CONFIGURATIONS)?.apply {
                applicationInfo?.let { app ->
                    app.sourceDir = apkFile.absolutePath
                    app.publicSourceDir = apkFile.absolutePath
                }
            }
        } catch (_: Exception) {
            null
        } ?: return null

        return loadExtensionFromInfo(context, pkgInfo)
    }

    fun loadAllExtensions(context: Context): List<LoadedExtension> {
        ExtensionRuntimeContext.context = context.applicationContext
        val pm = context.packageManager
        val installed = mutableListOf<LoadedExtension>()

        // Shared APKs installed by Android.
        try {
            val pkgs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PACKAGE_FLAGS.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(PACKAGE_FLAGS)
            }
            for (pkg in pkgs) {
                if (!isPackageAnExtension(pm, pkg)) continue
                try {
                    val loaded = loadExtensionFromInfo(context, pkg)
                    if (loaded != null) {
                        val index = installed.indexOfFirst { it.pkgName == loaded.pkgName }
                        if (index < 0) installed.add(loaded)
                        else if (loaded.versionCode > installed[index].versionCode) installed[index] = loaded
                    } else {
                        Log.w(TAG, "Extension package was detected but no source could be loaded: ${pkg.packageName}")
                    }
                } catch (error: Throwable) {
                    Log.w(TAG, "Extension package failed to load: ${pkg.packageName}", error)
                }
            }
        } catch (error: Throwable) {
            Log.w(TAG, "Could not enumerate installed extension packages", error)
        }

        // Private packages support both Crimson Touch's .apk storage and legacy .ext storage.
        val privateDirs = listOf(
            getExtensionDir(context),
            File(context.filesDir, "exts")
        ).distinctBy { it.absolutePath }
        for (dir in privateDirs) {
            val packageFiles = dir.listFiles()?.filter {
                it.isFile && (it.extension.equals("apk", ignoreCase = true) || it.extension.equals("ext", ignoreCase = true))
            }.orEmpty()
            for (file in packageFiles) {
                try {
                    val loaded = loadExtension(context, file)
                    if (loaded != null) {
                        val index = installed.indexOfFirst { it.pkgName == loaded.pkgName }
                        if (index < 0) installed.add(loaded)
                        else if (loaded.versionCode > installed[index].versionCode) installed[index] = loaded
                    } else {
                        Log.w(TAG, "Private extension package could not be loaded: ${file.absolutePath}")
                    }
                } catch (error: Throwable) {
                    Log.w(TAG, "Private extension package failed to load: ${file.absolutePath}", error)
                }
            }
        }

        Log.i(TAG, "Loaded ${installed.size} extension package(s): ${installed.map { it.pkgName }}")
        return installed
    }

    /** Lists Android-installed extension packages independently from source initialization. */
    fun listInstalledPackages(context: Context): List<InstalledExtensionPackage> {
        val pm = context.packageManager
        val installed = mutableListOf<InstalledExtensionPackage>()
        val installedVersionCodes = mutableMapOf<String, Long>()
        val packages = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PACKAGE_FLAGS.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(PACKAGE_FLAGS)
            }
        } catch (error: Exception) {
            Log.w(TAG, "Could not enumerate installed extension metadata", error)
            return emptyList()
        }

        fun addPackage(pkg: PackageInfo) {
            if (!isPackageAnExtension(pm, pkg)) return
            val appInfo = pkg.applicationInfo ?: return
            val metadata = appInfo.metaData ?: Bundle()
            val features = pkg.reqFeatures.orEmpty().mapNotNull { it.name }.toSet()
            val anime = features.any { it in setOf(ANIME_FEATURE, ANIME_FEATURE_ALIASES, "tachiyomix.animeextension", "aniyomix.animeextension") } ||
                (ANIME_CLASS_KEYS + ANIME_FACTORY_KEYS).any(metadata::containsKey) ||
                pkg.packageName.contains("animeextension", ignoreCase = true)
            val manga = features.any { it in setOf(MANGA_FEATURE, MANGA_FEATURE_ALIASES, "tachiyomix.extension", "aniyomi.extension") } ||
                (MANGA_CLASS_KEYS + MANGA_FACTORY_KEYS).any(metadata::containsKey) ||
                (pkg.packageName.contains(".extension.", ignoreCase = true) && !anime)
            val supportedTypes = buildSet {
                if (anime) add(ExtensionType.ANIME)
                if (manga) add(ExtensionType.MANGA)
                if (isEmpty()) add(ExtensionType.ANIME)
            }
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkg.longVersionCode else {
                @Suppress("DEPRECATION")
                pkg.versionCode.toLong()
            }
            val existingIndex = installed.indexOfFirst { it.id.equals(pkg.packageName, ignoreCase = true) }
            if (existingIndex >= 0 && installedVersionCodes[pkg.packageName].orZero() >= versionCode) return
            val packageLabel = runCatching { appInfo.loadLabel(pm).toString() }.getOrNull()
                ?.removePrefix("Aniyomi: ")
                ?.removePrefix("Tachiyomi: ")
                ?.takeIf(String::isNotBlank) ?: pkg.packageName
            val summary = InstalledExtensionPackage(
                id = pkg.packageName,
                name = packageLabel,
                version = pkg.versionName ?: versionCode.toString(),
                type = supportedTypes.first(),
                supportedTypes = supportedTypes
            )
            if (existingIndex >= 0) installed[existingIndex] = summary else installed += summary
            installedVersionCodes[pkg.packageName] = versionCode
        }
        for (pkg in packages) addPackage(pkg)

        // Include APKs imported into Crimson Touch even when Android has not installed them system-wide.
        val privateDirs = listOf(getExtensionDir(context), File(context.filesDir, "exts"))
        for (dir in privateDirs) {
            for (file in dir.listFiles().orEmpty().filter {
                it.isFile && (it.extension.equals("apk", true) || it.extension.equals("ext", true))
            }) {
                val archive = runCatching {
                    @Suppress("DEPRECATION")
                    pm.getPackageArchiveInfo(file.absolutePath, PACKAGE_FLAGS)?.apply {
                        applicationInfo?.let { info ->
                            info.sourceDir = file.absolutePath
                            info.publicSourceDir = file.absolutePath
                        }
                    }
                }.getOrNull() ?: continue
                addPackage(archive)
            }
        }
        return installed
    }

    private fun Long?.orZero(): Long = this ?: 0L

    private const val TAG = "CrimsonExtensionLoader"
}
