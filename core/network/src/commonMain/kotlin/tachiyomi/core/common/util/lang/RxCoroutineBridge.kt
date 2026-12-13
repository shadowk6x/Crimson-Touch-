package tachiyomi.core.common.util.lang

import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.suspendCancellableCoroutine
import rx.Observable
import rx.Subscriber
import rx.Subscription

/** RxJava 1 bridge expected by Aniyomi and Mihon extension bytecode. */
suspend fun <T> Observable<T>.awaitSingle(): T = single().awaitOne()

@OptIn(InternalCoroutinesApi::class)
private suspend fun <T> Observable<T>.awaitOne(): T = suspendCancellableCoroutine { continuation ->
    val subscription = subscribe(object : Subscriber<T>() {
        override fun onStart() {
            request(1)
        }

        override fun onNext(value: T) {
            val token = continuation.tryResume(value)
            if (token != null) continuation.completeResume(token)
        }

        override fun onCompleted() {
            if (continuation.isActive) {
                val token = continuation.tryResumeWithException(IllegalStateException("Observable completed without a value"))
                if (token != null) continuation.completeResume(token)
            }
        }

        override fun onError(error: Throwable) {
            val token = continuation.tryResumeWithException(error)
            if (token != null) continuation.completeResume(token)
        }
    })
    continuation.invokeOnCancellation { subscription.unsubscribe() }
}
