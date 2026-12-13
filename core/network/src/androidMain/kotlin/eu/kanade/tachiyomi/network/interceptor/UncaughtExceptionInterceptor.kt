package eu.kanade.tachiyomi.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Compatibility interceptor expected by installed Aniyomi extensions.
 * Network failures stay scoped to the request and are exposed as IOExceptions.
 */
class UncaughtExceptionInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        return try {
            chain.proceed(chain.request())
        } catch (error: SocketTimeoutException) {
            throw IOException("Request timed out", error)
        } catch (error: OutOfMemoryError) {
            System.gc()
            throw IOException("Out of memory during network request", error)
        } catch (error: Exception) {
            if (error is IOException) throw error
            throw IOException(error)
        }
    }
}
