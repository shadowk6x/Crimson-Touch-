package com.crimson.touch.core.repository

import com.crimson.touch.core.network.ProviderError
import com.crimson.touch.core.network.ProviderResult
import com.crimson.touch.core.network.extension.DeclarativeExtensionPackage
import com.crimson.touch.core.network.extension.DeclarativeMediaExtension
import com.crimson.touch.core.network.extension.ExtensionPackageValidator
import com.crimson.touch.core.network.extension.ExtensionRegistry
import com.crimson.touch.core.network.extension.MediaExtension
import com.crimson.touch.core.model.ExtensionType
import com.crimson.touch.core.model.Torrent
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber
import com.crimson.touch.core.network.torrent.TorrentApi
import com.crimson.touch.core.network.torrent.TorznabConfig

data class ExtensionPackageListing(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val packageUrl: String?,
    val type: ExtensionType = ExtensionType.ANIME,
    val iconUrl: String? = null,
    val repositoryUrl: String? = null,
    val isNsfw: Boolean = false,
    val lang: String = "en",
    val hasSub: Boolean = true,
    val hasDub: Boolean = false
)

data class InstalledExtensionPackage(
    val id: String,
    val name: String,
    val version: String,
    val type: ExtensionType = ExtensionType.ANIME,
    val supportedTypes: Set<ExtensionType> = emptySet()
)

fun interface PlatformExtensionLoader {
    fun loadExtensions(): List<Pair<String, List<MediaExtension>>>

    /** Installed package metadata remains available even if a source fails to initialize. */
    fun installedPackages(): List<InstalledExtensionPackage> = emptyList()
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class NetworkExtensionStoreProto(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val badgeLabel: String = "",
    @ProtoNumber(101) val extensionList: ExtensionListProto? = null,
    @ProtoNumber(102) val extensionListUrl: String? = null
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ExtensionListProto(
    @ProtoNumber(1) val extensions: List<ExtensionProto> = emptyList()
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ExtensionProto(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val packageName: String = "",
    @ProtoNumber(3) val versionName: String = "",
    @ProtoNumber(4) val versionCode: Long = 0,
    @ProtoNumber(5) val lang: String = "",
    @ProtoNumber(6) val isNsfw: Boolean = false,
    @ProtoNumber(7) val hasReadme: Boolean = false,
    @ProtoNumber(8) val icon: String = "",
    @ProtoNumber(9) val apk: String = "",
    @ProtoNumber(10) val sources: List<SourceProto> = emptyList(),
    @ProtoNumber(11) val resources: ResourcesProto = ResourcesProto()
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ResourcesProto(
    @ProtoNumber(1) val apkUrl: String = "",
    @ProtoNumber(2) val iconUrl: String = ""
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SourceProto(
    @ProtoNumber(1) val id: Long = 0,
    @ProtoNumber(2) val name: String = "",
    @ProtoNumber(3) val language: String = "",
    @ProtoNumber(4) val homeUrl: String = ""
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class LegacyExtensionCatalogProto(
    @ProtoNumber(1) val extensions: List<LegacyExtensionItemProto> = emptyList()
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class LegacyExtensionItemProto(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val pkg: String = "",
    @ProtoNumber(3) val version: String = "",
    @ProtoNumber(4) val code: Long = 0,
    @ProtoNumber(5) val lang: String = "",
    @ProtoNumber(6) val isNsfw: Boolean = false,
    @ProtoNumber(7) val hasReadme: Boolean = false,
    @ProtoNumber(8) val icon: String = "",
    @ProtoNumber(9) val apk: String = "",
    @ProtoNumber(10) val type: String = ""
)

@Serializable
private data class ApkMetaManifest(
    val id: String,
    val name: String,
    val version: String,
    val type: ExtensionType = ExtensionType.ANIME
)

/** Discovers, validates, installs, updates, removes, and activates provider packages (both APK extensions and declarative packages). */
class ExtensionPackageManager(
    val client: HttpClient,
    private val settingsStore: ManagementSettingsStore,
    private val packageStore: InstalledExtensionPackageStore,
    private val allowLoopbackHttp: Boolean = false,
    val platformLoader: PlatformExtensionLoader? = null
) {
    private val json = Json { ignoreUnknownKeys = true }
    suspend fun discover(repositoryUrl: String): ProviderResult<List<ExtensionPackageListing>> {
        var trimmed = repositoryUrl.trim().trimEnd('/')
        if (trimmed.startsWith("https://github.com/", ignoreCase = true)) {
            trimmed = trimmed.replace("https://github.com/", "https://raw.githubusercontent.com/").replace("/raw/", "/")
        }
        try { ExtensionPackageValidator.validateHttpsUrl(trimmed, allowLoopbackHttp) }
        catch (error: IllegalArgumentException) { return ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, error.message ?: "Invalid repository URL.")) }

        val cleanBase = cleanRepoUrl(trimmed)
        val candidates = mutableListOf<String>()
        if (trimmed.endsWith(".pb") || trimmed.endsWith(".json")) {
            candidates.add(trimmed)
        }
        val defaultEndpoints = listOf(
            "$cleanBase/index.pb",
            "$cleanBase/index.min.json",
            "$cleanBase/index.json",
            "$cleanBase/repo.json"
        )
        for (endpoint in defaultEndpoints) {
            if (endpoint !in candidates) candidates.add(endpoint)
        }

        var lastError: String? = null
        for (candidateUrl in candidates) {
            try {
                val response = client.get(candidateUrl)
                if (!response.status.isSuccess()) {
                    lastError = "HTTP ${response.status.value} for $candidateUrl"
                    continue
                }
                val rawBytes = response.bodyAsBytes()
                if (rawBytes.isEmpty()) {
                    lastError = "Empty response from $candidateUrl"
                    continue
                }
                val bytes = rawBytes.decompressIfGzipped()
                if (bytes.isEmpty()) {
                    lastError = "Decompression failed for $candidateUrl"
                    continue
                }

                val items = parseCatalogBytes(bytes, candidateUrl)
                if (items.isNotEmpty()) {
                    return ProviderResult.Success(items)
                } else {
                    lastError = "No extensions found in catalog at $candidateUrl"
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                lastError = "${error::class.simpleName}: ${error.message ?: "Network error"} for $candidateUrl"
            }
        }
        return ProviderResult.Failure(ProviderError.MalformedResponse(PROVIDER, lastError ?: "Could not fetch or parse extension catalog from candidate endpoints."))
    }

    suspend fun installFromUrl(
        packageUrl: String,
        expectedId: String? = null,
        expectedVersion: String? = null,
        displayName: String? = null,
        extensionType: ExtensionType = ExtensionType.ANIME
    ): ProviderResult<InstalledExtensionPackage> {
        try { ExtensionPackageValidator.validateHttpsUrl(packageUrl, allowLoopbackHttp) }
        catch (error: IllegalArgumentException) { return ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, error.message ?: "Invalid package URL.")) }

        val packagePath = packageUrl.substringBefore('#').substringBefore('?')
        val isApk = packagePath.substringAfterLast('/').endsWith(".apk", ignoreCase = true)
        if (isApk) {
            val fileName = packagePath.substringAfterLast('/')
            val id = (expectedId ?: fileName.dropLast(4).ifBlank { "custom.ext" }).lowercase()
            if (!ID_PATTERN.matches(id)) {
                return ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, "Invalid extension ID."))
            }
            return try {
                val response = client.get(packageUrl)
                if (!response.status.isSuccess()) return ProviderResult.Failure(ProviderError.ApiError(PROVIDER, response.status.value))
                val bytes = response.bodyAsBytes()
                if (bytes.isEmpty()) return ProviderResult.Failure(ProviderError.MalformedResponse(PROVIDER, "Downloaded extension package is empty."))
                if (bytes.size > MAX_APK_BYTES) return ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, "Extension APK exceeds the size limit."))
                if (!bytes.isZipArchive()) return ProviderResult.Failure(ProviderError.MalformedResponse(PROVIDER, "Downloaded extension package is not an APK archive."))

                val version = expectedVersion ?: "1.0.0"
                val name = displayName ?: id
                require(name.isNotBlank() && name.length <= 120) { "Invalid extension name." }

                packageStore.writeBytes(id, bytes)
                val metaJson = Json.encodeToString(ApkMetaManifest.serializer(), ApkMetaManifest(id, name, version, extensionType))
                packageStore.write(id, metaJson)
                persistInstalledIds()
                ProviderResult.Success(InstalledExtensionPackage(id, name, version, extensionType))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ProviderResult.Failure(ProviderError.NetworkFailure(PROVIDER))
            }
        }

        val payload = fetch(packageUrl)
        if (payload is ProviderResult.Failure) return payload
        val packageJson = (payload as ProviderResult.Success).value
        val definition = try {
            ExtensionPackageValidator.parseAndValidate(packageJson)
        } catch (error: IllegalArgumentException) {
            return ProviderResult.Failure(ProviderError.MalformedResponse(PROVIDER, error.message ?: "Invalid extension package."))
        }
        if (expectedId != null && !definition.id.equals(expectedId, ignoreCase = true)) {
            return ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, "Package ID does not match the repository entry."))
        }
        if (definition.id == RESERVED_BUILTIN_ID) {
            return ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, "Package ID is reserved."))
        }
        val existing = try { installedDefinitions()[definition.id] } catch (_: Exception) {
            return ProviderResult.Failure(ProviderError.MalformedResponse(PROVIDER, "Installed package storage contains invalid data."))
        }
        if (existing != null && compareVersions(definition.version, existing.version) < 0) {
            return ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, "An installed package cannot be downgraded."))
        }
        return try {
            packageStore.write(definition.id, packageJson)
            persistInstalledIds()
            ProviderResult.Success(definition.toInstalled())
        } catch (_: Exception) {
            ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, "Could not save the extension package."))
        }
    }

    suspend fun installPackage(packageJson: String): ProviderResult<InstalledExtensionPackage> {
        val definition = try {
            ExtensionPackageValidator.parseAndValidate(packageJson)
        } catch (error: IllegalArgumentException) {
            return ProviderResult.Failure(ProviderError.MalformedResponse(PROVIDER, error.message ?: "Invalid extension package."))
        }
        if (definition.id == RESERVED_BUILTIN_ID) {
            return ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, "Package ID is reserved."))
        }
        val existing = try { installedDefinitions()[definition.id] } catch (_: Exception) {
            return ProviderResult.Failure(ProviderError.MalformedResponse(PROVIDER, "Installed package storage contains invalid data."))
        }
        if (existing != null && compareVersions(definition.version, existing.version) <= 0) {
            return ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, "An installed package can only be updated to a higher version."))
        }
        return try {
            packageStore.write(definition.id, packageJson)
            persistInstalledIds()
            ProviderResult.Success(definition.toInstalled())
        } catch (_: Exception) {
            ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, "Could not save the extension package."))
        }
    }

    suspend fun uninstall(id: String, registry: ExtensionRegistry? = null): ProviderResult<Boolean> {
        if (!ID_PATTERN.matches(id)) {
            return ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, "Invalid extension ID."))
        }
        if (id in BUILTIN_IDS) {
            return ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, "Built-in providers cannot be removed as packages."))
        }
        return try {
            packageStore.delete(id)
            persistInstalledIds()
            registry?.unregister(id)
            registry?.unregister("aniyomi.$id")
            registry?.unregister("tachiyomi.$id")
            ProviderResult.Success(true)
        } catch (_: Exception) {
            ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, "Could not remove the extension package."))
        }
    }

    suspend fun activateInstalled(registry: ExtensionRegistry): ProviderResult<List<InstalledExtensionPackage>> {
        val activated = mutableListOf<InstalledExtensionPackage>()

        // Platform providers are rebuilt from the current package set on every refresh.
        // This removes sources that were uninstalled while the app was paused.
        registry.extensions()
            .map { it.id }
            .filter { it.startsWith("aniyomi.") || it.startsWith("tachiyomi.") }
            .forEach(registry::unregister)

        // 1. Try loading Android DEX APK extensions via platform loader
        if (platformLoader != null) {
            try {
                val loadedGroups = platformLoader.loadExtensions()
                for ((pkgName, extensions) in loadedGroups) {
                    for (extension in extensions) {
                        registry.unregister(extension.manifest.id)
                        registry.register(extension)
                    }
                    if (extensions.isNotEmpty()) {
                        val first = extensions.first()
                        activated += InstalledExtensionPackage(
                            id = pkgName,
                            name = first.manifest.name,
                            version = first.manifest.version,
                            type = first.manifest.type,
                            supportedTypes = extensions.mapTo(linkedSetOf()) { it.manifest.type }
                        )
                    }
                }
            } catch (_: Exception) {}
            try {
                for (packageInfo in platformLoader.installedPackages()) {
                    if (activated.none { it.id.equals(packageInfo.id, ignoreCase = true) }) {
                        activated += packageInfo
                    }
                }
            } catch (_: Exception) {}
        }

        // 2. Load declarative JSON packages and APK metadata manifests
        val files = try {
            packageStore.readAll()
        } catch (_: Exception) {
            return ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, "Could not read installed extension packages."))
        }
        for ((id, packageJson) in files) {
            if (id in BUILTIN_IDS) continue
            val isDeclarative = packageJson.contains("\"schemaVersion\"") || packageJson.contains("\"baseUrl\"") || packageJson.contains("\"operations\"")
            if (!isDeclarative) {
                try {
                    val meta = json.decodeFromString<ApkMetaManifest>(packageJson)
                    if (meta.id.isNotBlank() && meta.name.isNotBlank()) {
                        if (activated.none { it.id.equals(meta.id, ignoreCase = true) }) {
                            activated += InstalledExtensionPackage(meta.id, meta.name, meta.version, meta.type)
                        }
                        continue
                    }
                } catch (_: Exception) {}
            }

            val definition = try {
                ExtensionPackageValidator.parseAndValidate(packageJson)
            } catch (_: Exception) {
                continue
            }
            if (id != definition.id) continue
            registry.unregister(id)
            registry.register(DeclarativeMediaExtension(definition, client))
            if (activated.none { it.id.equals(definition.id, ignoreCase = true) }) {
                activated += definition.toInstalled()
            }
        }

        try {
            persistInstalledIds()
        } catch (_: Exception) {
            return ProviderResult.Failure(ProviderError.InvalidRequest(PROVIDER, "Could not persist installed extension state."))
        }
        return ProviderResult.Success(activated)
    }

    private suspend fun installedDefinitions(): Map<String, DeclarativeExtensionPackage> = packageStore.readAll().mapValuesNotNull { (_, text) ->
        try { ExtensionPackageValidator.parseAndValidate(text) } catch (_: Exception) { null }
    }

    private suspend fun persistInstalledIds() {
        val packageIds = packageStore.readAll().keys + packageStore.readAllBytes().keys
        settingsStore.updateSettings { settings ->
            val builtInIds = settings.installedProviderIds.filter { it in BUILTIN_IDS }.toSet()
            settings.copy(installedProviderIds = builtInIds + packageIds)
        }
    }

    private suspend fun fetch(url: String): ProviderResult<String> = try {
        val response = client.get(url)
        if (!response.status.isSuccess()) ProviderResult.Failure(ProviderError.ApiError(PROVIDER, response.status.value))
        else ProviderResult.Success(response.bodyAsText())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        ProviderResult.Failure(ProviderError.NetworkFailure(PROVIDER))
    }

    private fun DeclarativeExtensionPackage.toInstalled() = InstalledExtensionPackage(id, name, version, type, setOf(type))

    suspend fun testTorznabConnection(endpoint: String, apiKey: String?, category: String?): ProviderResult<Unit> {
        if (endpoint.isBlank()) return ProviderResult.Failure(
            ProviderError.InvalidRequest("Torznab", "Enter a Torznab API endpoint first.")
        )
        val config = try {
            TorznabConfig(endpoint, apiKey?.takeIf(String::isNotBlank), category?.takeIf(String::isNotBlank))
        } catch (error: IllegalArgumentException) {
            return ProviderResult.Failure(ProviderError.InvalidRequest("Torznab", "Enter a valid HTTP or HTTPS endpoint."))
        }
        return TorrentApi(client, config).testConnectionResult()
    }

    suspend fun searchTorznab(endpoint: String, apiKey: String?, category: String?, query: String): ProviderResult<List<Torrent>> {
        if (endpoint.isBlank()) return ProviderResult.Failure(
            ProviderError.InvalidRequest("Torznab", "Configure a Torznab endpoint before searching.")
        )
        val config = try {
            TorznabConfig(endpoint, apiKey?.takeIf(String::isNotBlank), category?.takeIf(String::isNotBlank))
        } catch (error: IllegalArgumentException) {
            return ProviderResult.Failure(ProviderError.InvalidRequest("Torznab", "Enter a valid HTTP or HTTPS endpoint."))
        }
        return TorrentApi(client, config).searchTorrentsResult(query)
    }

    private fun compareVersions(left: String, right: String): Int {
        val leftParts = left.split('.').map { it.toIntOrNull() ?: 0 }
        val rightParts = right.split('.').map { it.toIntOrNull() ?: 0 }
        for (index in 0..2) {
            val l = leftParts.getOrElse(index) { 0 }
            val r = rightParts.getOrElse(index) { 0 }
            val compared = l.compareTo(r)
            if (compared != 0) return compared
        }
        return 0
    }

    private companion object {
        const val PROVIDER = "ExtensionRepository"
        const val RESERVED_BUILTIN_ID = "anilist.catalog"
        const val MAX_APK_BYTES = 200 * 1024 * 1024
        val BUILTIN_IDS = setOf("anilist.catalog")
        val ID_PATTERN = Regex("[a-z0-9][a-z0-9._-]{1,63}")
    }
}

private inline fun <K, V, R : Any> Map<K, V>.mapValuesNotNull(transform: (Map.Entry<K, V>) -> R?): Map<K, R> {
    val result = LinkedHashMap<K, R>()
    for (entry in this) {
        val value = transform(entry)
        if (value != null) result[entry.key] = value
    }
    return result
}

@OptIn(ExperimentalSerializationApi::class)
private fun parseCatalogBytes(bytes: ByteArray, url: String): List<ExtensionPackageListing> {
    val cleanBase = cleanRepoUrl(url)
    if (bytes.isEmpty()) return emptyList()

    fun isNoticeOrOutdated(pkg: String, name: String): Boolean {
        val lowerPkg = pkg.lowercase()
        val lowerName = name.lowercase()
        return lowerPkg.contains("outdated") ||
               lowerPkg.contains("updatetomihon") ||
               lowerPkg.contains("notice") ||
               lowerName.contains("outdated") ||
               lowerName.contains("update to mihon") ||
               lowerName.contains("notice") ||
               pkg.isBlank()
    }

    fun resolveApkUrl(apk: String): String {
        if (apk.isBlank()) return ""
        if (apk.startsWith("http://", ignoreCase = true) || apk.startsWith("https://", ignoreCase = true)) {
            return apk
        }
        val cleanApk = apk.trimStart('/')
        return if (cleanApk.startsWith("apk/")) {
            "$cleanBase/$cleanApk"
        } else {
            "$cleanBase/apk/$cleanApk"
        }
    }

    fun resolveIconUrl(iconPath: String?, pkgId: String = ""): String? {
        if (!iconPath.isNullOrBlank()) {
            if (iconPath.startsWith("http://", ignoreCase = true) || iconPath.startsWith("https://", ignoreCase = true)) {
                return iconPath
            }
            val cleanIcon = iconPath.trimStart('/')
            return if (cleanIcon.startsWith("icon/")) {
                "$cleanBase/$cleanIcon"
            } else {
                "$cleanBase/icon/$cleanIcon"
            }
        }
        if (pkgId.isNotBlank()) {
            return "$cleanBase/icon/$pkgId.png"
        }
        return null
    }

    val displayRepoUrl = cleanBase.removePrefix("https://").removePrefix("raw.githubusercontent.com/")

    // 1. Try Protobuf decode v2 (Keiyoushi, Mihon, Aniyomi standard index.pb)
    try {
        val v2Store = ProtoBuf.decodeFromByteArray(NetworkExtensionStoreProto.serializer(), bytes)
        val extList = v2Store.extensionList?.extensions.orEmpty()
        if (extList.isNotEmpty()) {
            return extList.mapNotNull { item ->
                val id = item.packageName.ifBlank { item.name.lowercase().replace(" ", ".") }
                if (isNoticeOrOutdated(id, item.name) || !EXTENSION_ID_PATTERN.matches(id)) return@mapNotNull null
                val lang = item.lang.ifBlank { item.sources.firstOrNull()?.language.orEmpty() }.ifBlank { "en" }
                val nameLower = item.name.lowercase()
                val isNsfw = checkIsNsfw(id, item.name, item.isNsfw)
                val hasDub = nameLower.contains("dub") || nameLower.contains("multi") || nameLower.contains("both") || item.sources.any { it.name.lowercase().contains("dub") }
                val hasSub = !nameLower.contains("dub-only")
                val apkUrl = item.apk.ifBlank { item.resources.apkUrl }
                val iconUrl = item.icon.ifBlank { item.resources.iconUrl }

                ExtensionPackageListing(
                    id = id,
                    name = item.name.ifBlank { id },
                    version = item.versionName.ifBlank { "1.0.0" },
                    description = if (lang.isNotBlank()) "Language: ${lang.uppercase()}" else "Extension package",
                    packageUrl = resolveApkUrl(apkUrl).ifBlank { null },
                    type = parseExtensionType(null, url, id),
                    iconUrl = resolveIconUrl(iconUrl, id),
                    repositoryUrl = displayRepoUrl,
                    isNsfw = isNsfw,
                    lang = lang,
                    hasSub = hasSub,
                    hasDub = hasDub
                )
            }
        }
    } catch (_: Exception) {}

    // 2. Try Legacy Protobuf decode
    try {
        val legacyProto = ProtoBuf.decodeFromByteArray(LegacyExtensionCatalogProto.serializer(), bytes)
        if (legacyProto.extensions.isNotEmpty()) {
            return legacyProto.extensions.mapNotNull { item ->
                val id = item.pkg.ifBlank { item.name.lowercase().replace(" ", ".") }
                if (isNoticeOrOutdated(id, item.name) || !EXTENSION_ID_PATTERN.matches(id)) return@mapNotNull null
                val nameLower = item.name.lowercase()
                val isNsfw = checkIsNsfw(id, item.name, item.isNsfw)

                ExtensionPackageListing(
                    id = id,
                    name = item.name.ifBlank { id },
                    version = item.version.ifBlank { "1.0.0" },
                    description = if (item.lang.isNotBlank()) "Language: ${item.lang.uppercase()}" else "Extension package",
                    packageUrl = resolveApkUrl(item.apk).ifBlank { null },
                    type = parseExtensionType(item.type, url, id),
                    iconUrl = resolveIconUrl(item.icon, id),
                    repositoryUrl = displayRepoUrl,
                    isNsfw = isNsfw,
                    lang = item.lang.ifBlank { "en" },
                    hasSub = !nameLower.contains("dub-only"),
                    hasDub = nameLower.contains("dub") || nameLower.contains("multi")
                )
            }
        }
    } catch (_: Exception) {}

    // 3. Try parsing as JSON
    try {
        val text = bytes.decodeToString().trim()
        if (text.startsWith("[") || text.startsWith("{")) {
            // Check if it's a legacy metadata-only repo file without extensions
            if (text.startsWith("{") && text.contains("\"meta\"") && !text.contains("\"extensions\"") && !text.contains("\"extensionList\"")) {
                return emptyList()
            }

            val element = Json.parseToJsonElement(text)
            val jsonArray = when (element) {
                is JsonArray -> element
                is JsonObject -> element["extensions"] as? JsonArray
                    ?: (element["extensionList"] as? JsonObject)?.get("extensions") as? JsonArray
                    ?: element["data"] as? JsonArray
                else -> null
            }
            if (jsonArray != null) {
                return jsonArray.mapNotNull { item ->
                    val value = item as? JsonObject ?: return@mapNotNull null
                    val id = value.string("pkg") ?: value.string("packageName") ?: value.string("id") ?: return@mapNotNull null
                    val name = value.string("name") ?: id
                    if (isNoticeOrOutdated(id, name) || !EXTENSION_ID_PATTERN.matches(id)) return@mapNotNull null

                    val apk = value.string("apk") ?: (value["resources"] as? JsonObject)?.string("apkUrl") ?: value.string("packageUrl").orEmpty()
                    val version = value.string("version") ?: value.string("versionName") ?: "1.0.0"
                    val lang = value.string("lang") ?: "en"
                    val icon = value.string("icon") ?: (value["resources"] as? JsonObject)?.string("iconUrl") ?: value.string("iconUrl")
                    val isNsfwRaw = value.boolean("isNsfw") == true ||
                                    value.boolean("nsfw") == true ||
                                    (value.int("nsfw") ?: 0) != 0 ||
                                    (value.int("isNsfw") ?: 0) != 0 ||
                                    (value.int("contentWarning") ?: 0) != 0 ||
                                    (value.int("contentRating") ?: 0) >= 18 ||
                                    value.string("contentRating")?.contains("18", true) == true

                    val isNsfw = checkIsNsfw(id, name, isNsfwRaw)
                    val nameLower = name.lowercase()

                    ExtensionPackageListing(
                        id = id,
                        name = name,
                        version = version,
                        description = if (lang.isNotBlank()) "Language: ${lang.uppercase()}" else value.string("description").orEmpty().ifBlank { "Extension package" },
                        packageUrl = resolveApkUrl(apk).ifBlank { null },
                        type = parseExtensionType(value.string("type"), url, id),
                        iconUrl = resolveIconUrl(icon, id),
                        repositoryUrl = displayRepoUrl,
                        isNsfw = isNsfw,
                        lang = lang,
                        hasSub = !nameLower.contains("dub-only"),
                        hasDub = nameLower.contains("dub") || nameLower.contains("multi") || nameLower.contains("both")
                    )
                }
            }
        }
    } catch (_: Exception) {}

    return emptyList()
}

fun checkIsNsfw(id: String, name: String, pkgIsNsfw: Boolean = false, contentRating: Int = 0): Boolean {
    if (pkgIsNsfw || contentRating != 0) return true
    val lowerId = id.lowercase()
    val lowerName = name.lowercase()
    val nsfwKeywords = listOf(
        "nsfw", "18+", "hentai", "doujin", "adult", "erotica", "ecchi",
        "pururin", "nhentai", "hitomi", "e-hentai", "exhentai", "luscious",
        "asmr18", "hanime", "hentaicity", "hentaistream", "allporn", "rule34",
        "8muses", "multporno", "submanga18", "fakku", "tsumino", "simplyhentai",
        "h-anime", "h-manga", "n-hentai"
    )
    return nsfwKeywords.any { lowerId.contains(it) || lowerName.contains(it) }
}

private val EXTENSION_ID_PATTERN = Regex("[a-z0-9][a-z0-9._-]{1,63}")

private fun ByteArray.isZipArchive(): Boolean =
    size >= 4 && this[0] == 0x50.toByte() && this[1] == 0x4B.toByte() &&
        (this[2] == 0x03.toByte() && this[3] == 0x04.toByte() ||
            this[2] == 0x05.toByte() && this[3] == 0x06.toByte() ||
            this[2] == 0x07.toByte() && this[3] == 0x08.toByte())

private fun parseExtensionType(rawType: String?, repoUrl: String = "", id: String = ""): ExtensionType {
    val lowerId = id.lowercase()
    val lowerUrl = repoUrl.lowercase()
    val lowerRaw = rawType.orEmpty().lowercase()

    // 1. Explicit Package ID signals
    if (lowerId.contains("animeextension") || lowerId.contains("animextension") || lowerId.contains("aniyomi")) {
        return ExtensionType.ANIME
    }
    if (lowerId.contains("tachiyomi.extension") || lowerId.contains("mangaextension") || lowerId.contains(".extension.")) {
        return ExtensionType.MANGA
    }

    // 2. Explicit Raw Type
    if (lowerRaw == "anime") return ExtensionType.ANIME
    if (lowerRaw == "manga") return ExtensionType.MANGA
    if (lowerRaw == "torrent") return ExtensionType.TORRENT
    if (lowerRaw == "novel") return ExtensionType.NOVEL

    // 3. Keywords in ID
    if (lowerId.contains("torrent") || lowerId.contains("nyaa")) return ExtensionType.TORRENT
    if (lowerId.contains("novel")) return ExtensionType.NOVEL
    if (lowerId.contains("manga") || lowerId.contains("comic")) return ExtensionType.MANGA
    if (lowerId.contains("anime") || lowerId.contains("video")) return ExtensionType.ANIME

    // 4. Repository URL context
    if (lowerUrl.contains("keiyoushi") || lowerUrl.contains("manga-repo")) {
        return ExtensionType.MANGA
    }
    if (lowerUrl.contains("anime-repo") || lowerUrl.contains("aniyomi")) {
        return ExtensionType.ANIME
    }

    return ExtensionType.ANIME
}

private fun cleanRepoUrl(url: String): String =
    url.trim()
        .replace("https://github.com/", "https://raw.githubusercontent.com/")
        .replace("/raw/", "/")
        .removeSuffix("/index.pb")
        .removeSuffix("/index.json")
        .removeSuffix("/index.min.json")
        .removeSuffix("/repo.json")
        .trimEnd('/')

private fun ByteArray.decompressIfGzipped(): ByteArray {
    if (size >= 2 && this[0] == 0x1F.toByte() && this[1] == 0x8B.toByte()) {
        return try {
            val bis = java.io.ByteArrayInputStream(this)
            val gzis = java.util.zip.GZIPInputStream(bis)
            gzis.readBytes()
        } catch (_: Exception) {
            this
        }
    }
    return this
}

private fun kotlinx.serialization.json.JsonObject.string(key: String): String? =
    this[key]?.jsonPrimitive?.contentOrNull

private fun kotlinx.serialization.json.JsonObject.boolean(key: String): Boolean? =
    this[key]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull()

private fun kotlinx.serialization.json.JsonObject.int(key: String): Int? =
    this[key]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
