package com.example.coach.core.data

import kotlinx.coroutines.delay

class MockProfileImageRepository : ProfileImageRepository {
    private val images = mutableMapOf<String, ByteArray>()
    private var nextId = 1

    override suspend fun upload(bytes: ByteArray): String {
        delay(300)
        val ref = "img://profile/${nextId++}"
        images[ref] = bytes
        return ref
    }

    override suspend fun load(ref: String): ByteArray? {
        delay(300)
        return images[ref]
    }
}
