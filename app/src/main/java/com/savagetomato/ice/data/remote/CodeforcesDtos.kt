package com.savagetomato.ice.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class CfResponse<T>(
    val status: String,
    val comment: String? = null,
    val result: T? = null
)

/** A successful empty list is valid for a new account. A missing payload must never replace a cache. */
internal fun <T : Any> CfResponse<T>.requireResult(resource: String): T {
    if (status != "OK" && comment?.contains("Call limit exceeded", ignoreCase = true) == true) {
        throw java.io.IOException("Codeforces rate limit exceeded while loading $resource")
    }
    check(status == "OK" && result != null) { comment ?: "Failed to load Codeforces $resource" }
    return result
}

@Serializable
data class CfUserDto(
    val handle: String,
    val rating: Int? = null,
    val maxRating: Int? = null,
    val rank: String? = null,
    val maxRank: String? = null,
    val titlePhoto: String? = null,
    val avatar: String? = null
)

@Serializable
data class CfRatingChangeDto(
    val contestId: Int,
    val contestName: String,
    val handle: String,
    val rank: Int,
    val ratingUpdateTimeSeconds: Long,
    val oldRating: Int,
    val newRating: Int
)

@Serializable
data class CfPartyDto(
    val participantType: String? = null
)

@Serializable
data class CfSubmissionDto(
    val id: Long,
    val contestId: Int? = null,
    val creationTimeSeconds: Long,
    val problem: CfProblemDto,
    val author: CfPartyDto? = null,
    val verdict: String? = null
)

@Serializable
data class CfProblemDto(
    val contestId: Int? = null,
    val index: String = "",
    val name: String = "",
    val rating: Int? = null,
    val tags: List<String> = emptyList()
)

@Serializable
data class CfProblemsetResultDto(
    val problems: List<CfProblemDto> = emptyList()
)

@Serializable
data class CfContestDto(
    val id: Int,
    val name: String,
    val type: String = "",
    val phase: String = "",
    val durationSeconds: Long = 0,
    val startTimeSeconds: Long? = null
)
