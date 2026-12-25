package com.example.coach.core.data

import com.example.coach.core.network.ApiException
import com.example.coach.core.network.NetworkConfig
import com.example.coach.core.network.mediaUrl
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class RemoteProfileImageRepositoryTest {
    private val uploads = mutableListOf<String>()

    private fun repository(uploadUrl: String, uploadStatus: HttpStatusCode = HttpStatusCode.OK): ProfileImageRepository {
        val backend = HttpClient(
            MockEngine {
                respond(
                    """{"uploadUrl":"$uploadUrl","ref":"/media/a/b.jpg"}""",
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        ) {
            install(ContentNegotiation) { json() }
            defaultRequest { contentType(ContentType.Application.Json) }
        }
        val media = HttpClient(
            MockEngine { request ->
                uploads += request.url.toString()
                respond("", uploadStatus)
            }
        )
        return RemoteProfileImageRepository(backend, media)
    }

    @Test
    fun uploadsToTheBackendWhenTheLinkIsRelative() = runTest {
        val ref = repository(uploadUrl = "/media/a/b.jpg?signature=1").upload(byteArrayOf(1))

        assertEquals("/media/a/b.jpg", ref)
        assertEquals(listOf("${NetworkConfig.baseUrl}/media/a/b.jpg?signature=1"), uploads)
    }

    @Test
    fun uploadsToTheBucketWhenTheLinkIsComplete() = runTest {
        repository(uploadUrl = "https://bucket.example.com/b.jpg?signature=1").upload(byteArrayOf(1))

        assertEquals(listOf("https://bucket.example.com/b.jpg?signature=1"), uploads)
    }

    @Test
    fun aRefusedUploadReturnsNoRef() = runTest {
        assertFailsWith<ApiException> {
            repository(uploadUrl = "/media/a/b.jpg", uploadStatus = HttpStatusCode.Forbidden).upload(byteArrayOf(1))
        }
    }

    @Test
    fun onlyRefsServedByTheBackendGetItsAddress() {
        val baseUrl = { "https://api.example.com/" }
        assertEquals("https://api.example.com/media/a/b.jpg", mediaUrl("/media/a/b.jpg", baseUrl))
        assertEquals("https://cdn.example.com/b.jpg", mediaUrl("https://cdn.example.com/b.jpg", baseUrl))
        assertEquals("data:image/jpeg;base64,AA==", mediaUrl("data:image/jpeg;base64,AA==", baseUrl))
    }
}
