package com.example.coach.core.data

import com.example.coach.core.network.PresignRequestBody
import com.example.coach.core.network.PresignResponse
import com.example.coach.core.network.bodyOrThrow
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess

/**
 * 🔒 [presignClient] (our backend, authed) requests the presigned URL;
 * [mediaClient] (plain, no auth) does the actual S3 PUT/GET — see
 * [com.example.coach.core.network.createMediaHttpClient] for why those must
 * stay separate.
 */
class RemoteProfileImageRepository(
    private val presignClient: HttpClient,
    private val mediaClient: HttpClient
) : ProfileImageRepository {

    override suspend fun upload(bytes: ByteArray): String {
        val presign = presignClient.post("/media/presign") {
            setBody(PresignRequestBody(contentType = "image/jpeg"))
        }.bodyOrThrow<PresignResponse>()

        val putResponse = mediaClient.put(presign.uploadUrl) {
            contentType(ContentType.Image.JPEG)
            setBody(bytes)
        }
        if (!putResponse.status.isSuccess()) {
            throw com.example.coach.core.network.ApiException("Photo upload failed (${putResponse.status.value})")
        }

        return presign.ref
    }

    override suspend fun load(ref: String): ByteArray? {
        val response = mediaClient.get(ref)
        if (!response.status.isSuccess()) return null
        return response.body()
    }
}
