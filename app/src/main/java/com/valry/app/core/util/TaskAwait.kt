package com.valry.app.core.util

import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

suspend fun <T> Task<T>.awaitTask(): T {
    if (isComplete) {
        val error = exception
        if (error != null) throw error
        if (isCanceled) throw CancellationException("Task was cancelled")
        @Suppress("UNCHECKED_CAST")
        return result as T
    }
    return suspendCancellableCoroutine { cont ->
        addOnCompleteListener { task ->
            val error = task.exception
            when {
                error != null -> {
                    if (cont.isActive) cont.resumeWithException(error)
                }
                task.isCanceled -> cont.cancel()
                else -> {
                    @Suppress("UNCHECKED_CAST")
                    if (cont.isActive) cont.resume(task.result as T)
                }
            }
        }
    }
}
