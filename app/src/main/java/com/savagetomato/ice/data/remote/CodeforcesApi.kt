package com.savagetomato.ice.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface CodeforcesApi {
    @GET("api/user.info")
    suspend fun getUserInfo(
        @Query("handles") handles: String
    ): CfResponse<List<CfUserDto>>

    @GET("api/user.rating")
    suspend fun getUserRating(
        @Query("handle") handle: String
    ): CfResponse<List<CfRatingChangeDto>>

    @GET("api/user.status")
    suspend fun getUserStatus(
        @Query("handle") handle: String,
        @Query("from") from: Int = 1,
        @Query("count") count: Int = 1000
    ): CfResponse<List<CfSubmissionDto>>

    @GET("api/contest.list")
    suspend fun getContestList(
        @Query("gym") gym: Boolean = false
    ): CfResponse<List<CfContestDto>>

    @GET("api/problemset.problems")
    suspend fun getProblemsetProblems(): CfResponse<CfProblemsetResultDto>
}
