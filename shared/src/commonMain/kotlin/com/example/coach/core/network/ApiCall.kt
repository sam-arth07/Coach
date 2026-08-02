package com.example.coach.core.network

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess

/** Parses a successful JSON body, or throws [ApiException] from the `{code,message}` error body. */
suspend inline fun <reified T> HttpResponse.bodyOrThrow(): T {
    if (!status.isSuccess()) throw toApiException()
    return body()
}

/** For calls with no meaningful success body (still surfaces error responses). */
suspend fun HttpResponse.throwOnError() {
    if (!status.isSuccess()) throw toApiException()
}

suspend fun HttpResponse.toApiException(): ApiException {
    val error = runCatching { body<ApiErrorBody>() }.getOrNull()
    return ApiException(
        message = error?.message ?: "Request failed (${status.value})",
        code = error?.code,
        httpStatus = status.value
    )
}
