package com.example.coach.core.image

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.map.Mapper
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import com.example.coach.core.network.mediaUrl
import io.ktor.client.HttpClient

/**
 * Loads every photo in the app, off the main thread, scaled to the size shown and
 * cached in memory and on disk. A photo that can't be loaded is an error state of
 * that one image, never an exception in a ViewModel.
 *
 * [mediaClient] must be the one without the session token, see
 * [com.example.coach.core.network.createMediaHttpClient].
 */
fun createCoachImageLoader(context: PlatformContext, mediaClient: HttpClient): ImageLoader =
    ImageLoader.Builder(context)
        .components {
            add(Mapper<String, String> { ref, _ -> mediaUrl(ref) })
            add(KtorNetworkFetcherFactory(httpClient = { mediaClient }))
        }
        .crossfade(true)
        .build()
