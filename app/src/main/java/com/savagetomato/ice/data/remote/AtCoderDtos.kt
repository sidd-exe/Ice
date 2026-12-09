package com.savagetomato.ice.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AtCoderHistoryItemDto(
    @SerialName("IsRated") val isRated: Boolean = false,
    @SerialName("Place") val place: Int = 0,
    @SerialName("OldRating") val oldRating: Int = 0,
    @SerialName("NewRating") val newRating: Int = 0,
    @SerialName("ContestName") val contestName: String = "",
    @SerialName("ContestScreenName") val contestScreenName: String = "",
    @SerialName("EndTime") val endTime: String = ""
)

@Serializable
data class KenkooooSubmissionDto(
    val id: Long,
    @SerialName("epoch_second") val epochSecond: Long,
    @SerialName("problem_id") val problemId: String,
    @SerialName("contest_id") val contestId: String,
    val result: String
)

@Serializable
data class KenkooooProblemModelDto(
    val difficulty: Int? = null
)

@Serializable
data class KenkooooContestDto(
    val id: String,
    @SerialName("start_epoch_second") val startEpochSecond: Long = 0L,
    @SerialName("duration_second") val durationSecond: Long = 0L,
    val title: String = "",
    @SerialName("rate_change") val rateChange: String = ""
)

@Serializable
data class KenkooooMergedProblemDto(
    val id: String,
    @SerialName("contest_id") val contestId: String,
    @SerialName("problem_index") val problemIndex: String = "",
    val name: String = "",
    val title: String = ""
)
