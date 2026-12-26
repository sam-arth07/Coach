package com.example.coach.core.data

import com.example.coach.core.session.AppVisibility
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine

/**
 * Fetches again and again, but only while the app is on screen, and at once when
 * [changes] has something new. A failure is only sent as long as nothing has loaded.
 */
internal fun <T> AppVisibility.polled(changes: Flow<*>, everyMs: Long, fetch: suspend () -> T): Flow<Result<T>> =
    channelFlow {
        var hasLoaded = false
        combine(isVisible, changes) { isVisible, _ -> isVisible }.collectLatest { isVisible ->
            while (isVisible) {
                try {
                    send(Result.success(fetch()))
                    hasLoaded = true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!hasLoaded) send(Result.failure(e))
                }
                delay(everyMs)
            }
        }
    }
