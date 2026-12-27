package csd.elyric.insync.network

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Invocation
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HEAD
import retrofit2.http.HTTP
import retrofit2.http.OPTIONS
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import java.io.FileNotFoundException
import java.io.InputStream

internal class JsonMockInterceptor(private val openAsset: (String) -> InputStream) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val json = try {
            openAsset("mock/${request.apiPath()}.json").bufferedReader().use { it.readText() }
        } catch (_: FileNotFoundException) {
            null
        }
        val empty = json.isNullOrBlank() || json.trim() == "null"
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(if (empty) 204 else 200)
            .message(if (empty) "No Content" else "OK")
            .body(if (empty) "".toResponseBody() else json.orEmpty().toResponseBody(JSON))
            .build()
    }

    // Keep @Path placeholders so all IDs use the same fixture. @Url has no static path.
    private fun Request.apiPath(): String {
        val template = tag(Invocation::class.java)?.method()?.annotations?.firstNotNullOfOrNull {
            when (it) {
                is GET -> it.value
                is POST -> it.value
                is PUT -> it.value
                is PATCH -> it.value
                is DELETE -> it.value
                is OPTIONS -> it.value
                is HEAD -> it.value
                is HTTP -> it.path
                else -> null
            }
        }
        val path = template?.takeIf { it.isNotEmpty() } ?: url.encodedPath
        return path.substringBefore('?').substringBefore('#')
            .replaceFirst(AUTHORITY, "").trim('/')
    }

    private companion object {
        val AUTHORITY = Regex("^(?:https?:)?//[^/]*", RegexOption.IGNORE_CASE)
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
