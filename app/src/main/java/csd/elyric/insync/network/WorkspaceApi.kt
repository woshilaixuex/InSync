package csd.elyric.insync.network

import csd.elyric.insync.data.Friend
import csd.elyric.insync.data.Meeting
import csd.elyric.insync.data.Profile
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

internal interface WorkspaceApi {
    @GET("api/profile")
    suspend fun profile(): Response<Profile>

    @GET("api/friends")
    suspend fun friends(): Response<List<Friend>>

    @PUT("api/friends/{id}")
    suspend fun saveFriend(@Path("id") id: String, @Body friend: Friend): Response<Unit>

    @DELETE("api/friends/{id}")
    suspend fun removeFriend(@Path("id") id: String): Response<Unit>

    @GET("api/meetings")
    suspend fun meetings(): Response<List<Meeting>>

    @PUT("api/meetings/{id}")
    suspend fun saveMeeting(@Path("id") id: String, @Body meeting: Meeting): Response<Unit>

    @DELETE("api/meetings/{id}")
    suspend fun removeMeeting(@Path("id") id: String): Response<Unit>
}
