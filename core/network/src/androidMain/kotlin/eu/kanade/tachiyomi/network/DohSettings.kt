package eu.kanade.tachiyomi.network

import android.content.Context
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap

enum class DohProvider(
    val key: String,
    val displayName: String,
    val description: String,
    internal val endpoint: String? = null,
    internal val bootstrapAddresses: List<String> = emptyList(),
) {
    SYSTEM(
        key = "system",
        displayName = "System DNS",
        description = "Use Android's network DNS and Private DNS setting.",
    ),
    CLOUDFLARE(
        key = "cloudflare",
        displayName = "Cloudflare",
        description = "Encrypted lookups through Cloudflare's 1.1.1.1 resolver.",
        endpoint = "https://cloudflare-dns.com/dns-query",
        bootstrapAddresses = listOf("1.1.1.1", "1.0.0.1"),
    ),
    GOOGLE(
        key = "google",
        displayName = "Google",
        description = "Encrypted lookups through Google Public DNS.",
        endpoint = "https://dns.google/dns-query",
        bootstrapAddresses = listOf("8.8.8.8", "8.8.4.4"),
    ),
    QUAD9(
        key = "quad9",
        displayName = "Quad9 Secure",
        description = "Encrypted lookups through Quad9's threat-blocking resolver.",
        endpoint = "https://dns.quad9.net/dns-query",
        bootstrapAddresses = listOf("9.9.9.9", "149.112.112.112"),
    );

    companion object {
        fun fromKey(key: String?): DohProvider = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

object DohSettings {
    const val PREFERENCE_KEY = "dns_provider"
    private const val PREFERENCES_FILE = "crimson_touch_ui"
    private val resolverCache = ConcurrentHashMap<DohProvider, Dns>()

    fun selectedProvider(context: Context): DohProvider = DohProvider.fromKey(
        context.applicationContext
            .getSharedPreferences(PREFERENCES_FILE, Context.MODE_PRIVATE)
            .getString(PREFERENCE_KEY, DohProvider.SYSTEM.key),
    )

    fun applyTo(builder: OkHttpClient.Builder, context: Context): OkHttpClient.Builder {
        val provider = selectedProvider(context)
        val endpoint = provider.endpoint ?: return builder

        // These literal IPs bootstrap TLS to the resolver hostname without
        // asking the device's DNS resolver to resolve the DoH provider itself.
        val dohDns = resolverCache.getOrPut(provider) {
            DnsOverHttps.Builder()
                .client(OkHttpClient.Builder().build())
                .url(endpoint.toHttpUrl())
                .bootstrapDnsHosts(*provider.bootstrapAddresses.map { InetAddress.getByName(it) }.toTypedArray())
                .build()
        }
        return builder.dns(FallbackDns(dohDns))
    }

    private class FallbackDns(private val dohDns: Dns) : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            if (hostname.equals("localhost", ignoreCase = true) ||
                hostname == "127.0.0.1" || hostname == "::1" ||
                hostname.endsWith(".local", ignoreCase = true)
            ) {
                return Dns.SYSTEM.lookup(hostname)
            }
            return try {
                dohDns.lookup(hostname)
            } catch (_: Exception) {
                Dns.SYSTEM.lookup(hostname)
            }
        }
    }
}
