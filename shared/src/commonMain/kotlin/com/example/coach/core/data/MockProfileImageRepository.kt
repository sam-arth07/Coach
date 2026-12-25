package com.example.coach.core.data

import kotlin.io.encoding.Base64
import kotlinx.coroutines.delay

/** Returns the photo itself as the ref (a data: URI), so it shows without a backend. */
class MockProfileImageRepository : ProfileImageRepository {
    override suspend fun upload(bytes: ByteArray): String {
        delay(300)
        return "data:image/jpeg;base64," + Base64.encode(bytes)
    }
}
