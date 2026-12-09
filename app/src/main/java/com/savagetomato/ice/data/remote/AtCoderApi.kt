package com.savagetomato.ice.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

interface AtCoderApi {
    @GET("users/{handle}/history/json")
    suspend fun getUserHistory(
        @Path("handle") handle: String
    ): List<AtCoderHistoryItemDto>
}
