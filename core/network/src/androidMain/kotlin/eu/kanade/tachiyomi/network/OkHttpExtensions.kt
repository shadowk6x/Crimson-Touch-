package eu.kanade.tachiyomi.network

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import rx.Observable
import rx.Subscription
import java.util.concurrent.atomic.AtomicBoolean
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

suspend fun Call.await(): Response = suspendCancellableCoroutine { continuation ->
    enqueue(object : Callback {
        override fun onResponse(call: Call, response: Response) = continuation.resume(response)
        override fun onFailure(call: Call, e: IOException) {
            if (!continuation.isCancelled) continuation.resumeWithException(e)
        }
    })
    continuation.invokeOnCancellation { cancel() }
}

suspend fun Call.awaitSuccess(): Response {
    val response = await()
    if (!response.isSuccessful) {
        response.close()
        error("HTTP ${response.code}")
    }
    return response
}

/** RxJava 1 request bridge retained for installed Aniyomi/Mihon extensions. */
fun Call.asObservable(): Observable<Response> = Observable.create { subscriber ->
    val call = clone()
    val cancelled = AtomicBoolean(false)
    val subscription = object : Subscription {
        override fun unsubscribe() {
            cancelled.set(true)
            call.cancel()
        }

        override fun isUnsubscribed(): Boolean = cancelled.get() || call.isCanceled() || subscriber.isUnsubscribed
    }
    subscriber.add(subscription)
    if (subscriber.isUnsubscribed) return@create

    try {
        val response = call.execute()
        if (subscriber.isUnsubscribed) {
            response.close()
        } else {
            subscriber.onNext(response)
            if (subscriber.isUnsubscribed) response.close() else subscriber.onCompleted()
        }
    } catch (error: Throwable) {
        if (!subscriber.isUnsubscribed) subscriber.onError(error)
    }
}

fun Call.asObservableSuccess(): Observable<Response> = asObservable().map { response ->
    if (!response.isSuccessful) {
        val code = response.code
        response.close()
        throw HttpException(code)
    }
    response
}

class HttpException(val code: Int) : IllegalStateException("HTTP error $code")
