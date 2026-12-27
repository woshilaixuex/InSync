package csd.elyric.insync.network

import android.content.Context
import csd.elyric.insync.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException

internal suspend fun <T> networkRequest(
    mock: Boolean = BuildConfig.MOCK_NETWORK,
    call: suspend () -> Response<T>,
): T? = withContext(Dispatchers.IO) {
    val response = try {
        call()
    } catch (error: SerializationException) {
        throw IOException("Invalid response JSON", error)
    }
    if (mock) delay(1_500L)
    if (!response.isSuccessful) {
        response.errorBody()?.close()
        throw IOException("HTTP ${response.code()}")
    }
    response.body()
}

internal fun createRetrofit(context: Context): Retrofit {
    val client = OkHttpClient.Builder()
    if (BuildConfig.MOCK_NETWORK) {
        val assets = context.assets
        client.addInterceptor(JsonMockInterceptor { assets.open(it) })
    }
    return retrofit(BuildConfig.API_BASE_URL.ifEmpty { "https://mock.invalid/" }, client.build())
}

internal fun retrofit(baseUrl: String, client: OkHttpClient): Retrofit {
    val json = Json { ignoreUnknownKeys = true }
    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
}
