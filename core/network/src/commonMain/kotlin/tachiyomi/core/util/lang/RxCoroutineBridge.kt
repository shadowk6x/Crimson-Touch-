package tachiyomi.core.util.lang

import rx.Observable
import tachiyomi.core.common.util.lang.awaitSingle as awaitSingleCompat

/** Compatibility name used by older Aniyomi extension releases. */
suspend fun <T> Observable<T>.awaitSingle(): T = this.awaitSingleCompat()
