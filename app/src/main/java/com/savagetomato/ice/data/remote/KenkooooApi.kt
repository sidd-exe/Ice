package com.savagetomato.ice.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface KenkooooApi {
    @GET("atcoder/atcoder-api/v3/user/submissions")
    suspend fun getUserSubmissions(
        @Query("user") user: String,
        @Query("from_second") fromSecond: Long = 0L
    ): List<KenkooooSubmissionDto>

    @GET("atcoder/resources/problem-models.json")
    suspend fun getProblemModels(): Map<String, KenkooooProblemModelDto>

    @GET("atcoder/resources/contests.json")
    suspend fun getContests(): List<KenkooooContestDto>

    @GET("atcoder/resources/merged-problems.json")
    suspend fun getMergedProblems(): List<KenkooooMergedProblemDto>
}
