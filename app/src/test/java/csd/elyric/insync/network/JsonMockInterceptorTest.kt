package csd.elyric.insync.network

import csd.elyric.insync.data.Profile
import csd.elyric.insync.data.Friend
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import kotlin.system.measureTimeMillis
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url
import java.io.FileNotFoundException

class JsonMockInterceptorTest {
    @Test
    fun onlyMockDelaysDeliveryIncludingMissingFiles() = runBlocking {
        val api = mock("mock/api/friends.json" to """[{"id":"1","name":"周宁","account":"z"}]""")
            .create(WorkspaceApi::class.java)
        val elapsed = measureTimeMillis {
            val friends = async { networkRequest(mock = true) { api.friends() } }
            val meetings = async { networkRequest(mock = true) { api.meetings() } }
            withTimeout(1000L) {
                assertEquals(1, networkRequest(mock = false) { api.friends() }?.size)
            }
            assertTrue(!friends.isCompleted && !meetings.isCompleted)
            assertEquals("周宁", friends.await()?.single()?.name)
            assertNull(meetings.await())
        }
        assertTrue(elapsed >= 1450L)
    }

    @Test
    fun writesUseResourcePathsAndAcceptNoContent() = runBlocking {
        val calls = mutableListOf<String>()
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                calls.add("${request.method} ${request.url.encodedPath}")
                chain.proceed(request)
            }
            .addInterceptor(JsonMockInterceptor { throw FileNotFoundException(it) })
            .build()
        val api = retrofit("https://example.invalid/", client).create(WorkspaceApi::class.java)
        assertEquals(204, api.saveFriend("1", Friend("1", "周宁", "z")).code())
        assertEquals(204, api.removeMeeting("2").code())
        assertEquals(listOf("PUT /api/friends/1", "DELETE /api/meetings/2"), calls)
    }

    private interface TestApi {
        @POST("/api/users/{id}?view=short")
        suspend fun user(@Path("id") id: Int, @Query("lang") lang: String): Response<Profile>

        @GET
        suspend fun dynamic(@Url url: String): Response<Profile>
    }

    private fun mock(vararg files: Pair<String, String>) = retrofit(
        "https://example.invalid/base/",
        OkHttpClient.Builder()
            .addInterceptor(JsonMockInterceptor { path ->
                files.toMap()[path]?.byteInputStream() ?: throw FileNotFoundException(path)
            })
            .addInterceptor { error("Mock request reached the network chain") }
            .build(),
    )

    @Test
    fun missingFilesReturnNoContentAndEmptyLists() = runBlocking {
        val api = mock().create(WorkspaceApi::class.java)
        val response = api.profile()
        assertEquals(204, response.code())
        assertNull(response.body())
        assertTrue(api.friends().body().orEmpty().isEmpty())
        assertTrue(api.meetings().body().orEmpty().isEmpty())
    }

    @Test
    fun missingListsDoNotAffectOtherEndpoints() = runBlocking {
        val api = mock("mock/api/profile.json" to """{"nickname":"小林","extra":42}""")
            .create(WorkspaceApi::class.java)
        assertNull(api.meetings().body())
        assertEquals(Profile("小林"), api.profile().body())
    }

    @Test
    fun postUsesDeclaredPathForEveryIdAndQuery() = runBlocking {
        val api = mock("mock/api/users/{id}.json" to """{"nickname":"陈晨"}""")
            .create(TestApi::class.java)
        assertEquals(Profile("陈晨"), api.user(1, "zh").body())
        assertEquals(Profile("陈晨"), api.user(2, "en").body())
    }

    @Test
    fun dynamicUrlUsesOnlyPathAndHandlesEmptyFiles() = runBlocking {
        val api = mock(
            "mock/info.json" to """{"nickname":"abc"}""",
            "mock/empty.json" to "  ",
            "mock/none.json" to "null",
        ).create(TestApi::class.java)
        assertEquals(Profile("abc"), api.dynamic("https://other.invalid/info?x=1").body())
        assertNull(api.dynamic("/empty").body())
        assertNull(api.dynamic("/none").body())
    }
}
