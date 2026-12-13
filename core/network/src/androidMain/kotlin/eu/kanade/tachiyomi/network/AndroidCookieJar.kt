package eu.kanade.tachiyomi.network

import android.webkit.CookieManager
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

/** Shares extension HTTP cookies with Android WebView based challenge pages. */
class AndroidCookieJar : CookieJar {
    private val manager: CookieManager = CookieManager.getInstance()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookies.forEach { cookie -> manager.setCookie(url.toString(), cookie.toString()) }
        manager.flush()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> = read(url)

    fun read(url: HttpUrl): List<Cookie> {
        val stored = manager.getCookie(url.toString()) ?: return emptyList()
        return stored.split(';').mapNotNull { raw -> Cookie.parse(url, raw.trim()) }
    }

    fun remove(url: HttpUrl, name: String) {
        val exists = read(url).any { it.name == name }
        if (!exists) return
        manager.setCookie(url.toString(), "$name=; Max-Age=0; Path=/")
        manager.flush()
    }
}
