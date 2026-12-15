package org.ossreviewtoolkit.workbench.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

import kotlinx.coroutines.CompletableDeferred

class DialogState<T> {
    private var onResult: CompletableDeferred<T>? by mutableStateOf(null)

    val isAwaiting get() = onResult != null

    /**
     * Wait for the result passed to [onResult]. If a result is already awaited, the older call is cancelled, so that
     * only the newest call receives the result and the older one does not wait forever.
     */
    suspend fun awaitResult(): T {
        val deferred = CompletableDeferred<T>()
        onResult?.cancel()
        onResult = deferred

        return try {
            deferred.await()
        } finally {
            // Only reset the state if it was not replaced by another call in the meantime.
            if (onResult === deferred) onResult = null
        }
    }

    fun onResult(result: T) = onResult?.complete(result)
}
