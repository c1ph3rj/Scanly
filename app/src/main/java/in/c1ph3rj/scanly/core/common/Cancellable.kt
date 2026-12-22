package `in`.c1ph3rj.scanly.core.common

import kotlin.coroutines.cancellation.CancellationException

/** Like [runCatching], but does not swallow coroutine cancellation or fatal errors. */
inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

/**
 * Like [runCatchingCancellable], but also catches running out of memory and a native library that
 * does not load on this device. For work on whole images, where the caller has something simpler to
 * show or save instead: a photo must never be lost because a model could not run.
 */
inline fun <T> runCatchingImageWork(block: () -> T): Result<T> =
    try {
        runCatchingCancellable(block)
    } catch (error: OutOfMemoryError) {
        Result.failure(error)
    } catch (error: LinkageError) {
        Result.failure(error)
    }
