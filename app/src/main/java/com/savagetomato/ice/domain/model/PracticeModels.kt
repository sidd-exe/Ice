package com.savagetomato.ice.domain.model

enum class ProblemStatus {
    SOLVED,
    ATTEMPTED,
    UNSOLVED
}

enum class PracticeViewMode {
    TABLE,
    LIST
}

enum class PracticeSortOrder(val label: String) {
    NEWEST_FIRST("Newest Contests First"),
    OLDEST_FIRST("Oldest Contests First"),
    DIFFICULTY_ASC("Difficulty (Low → High)"),
    DIFFICULTY_DESC("Difficulty (High → Low)")
}

enum class CfCategory(val label: String) {
    ALL("All"),
    DIV_1("Div. 1"),
    DIV_2("Div. 2"),
    DIV_3("Div. 3"),
    DIV_4("Div. 4"),
    DIV_1_2("Div. 1 + Div. 2"),
    EDUCATIONAL("Educational"),
    GLOBAL("Global"),
    OTHER("Other")
}

enum class AcCategory(val label: String) {
    ABC("ABC"),
    ARC("ARC"),
    AGC("AGC"),
    ABC_LIKE("ABC-Like"),
    ARC_LIKE("ARC-Like"),
    AGC_LIKE("AGC-Like"),
    OTHER("Other")
}

data class PracticeProblem(
    val id: String,
    val platform: Platform,
    val contestId: String,
    val rawContestId: String,
    val problemIndex: String,
    val title: String,
    val rating: Int?,
    val tags: List<String>,
    val url: String,
    val status: ProblemStatus = ProblemStatus.UNSOLVED
)

data class PracticeContestRow(
    val contestId: String,
    val rawContestId: String,
    val platform: Platform,
    val title: String,
    val startTimeSeconds: Long,
    val category: String,
    val problems: List<PracticeProblem>
)

fun classifyCodeforcesCategory(contestName: String): CfCategory {
    val lower = contestName.lowercase()
    val hasDiv1 = lower.contains("div. 1") || lower.contains("div.1")
    val hasDiv2 = lower.contains("div. 2") || lower.contains("div.2")
    val hasDiv3 = lower.contains("div. 3") || lower.contains("div.3")
    val hasDiv4 = lower.contains("div. 4") || lower.contains("div.4")

    return when {
        hasDiv1 && hasDiv2 -> CfCategory.DIV_1_2
        lower.contains("educational") -> CfCategory.EDUCATIONAL
        lower.contains("global") -> CfCategory.GLOBAL
        hasDiv1 -> CfCategory.DIV_1
        hasDiv2 -> CfCategory.DIV_2
        hasDiv3 -> CfCategory.DIV_3
        hasDiv4 -> CfCategory.DIV_4
        else -> CfCategory.OTHER
    }
}

fun classifyAtCoderCategory(
    contestId: String,
    rateChange: String,
    title: String
): AcCategory {
    val idLower = contestId.lowercase()
    val rate = rateChange.trim()
    return when {
        Regex("^abc\\d+.*").matches(idLower) -> AcCategory.ABC
        Regex("^arc\\d+.*").matches(idLower) -> AcCategory.ARC
        Regex("^agc\\d+.*").matches(idLower) -> AcCategory.AGC
        rate == "~ 1999" || rate == "- 1999" || rate == " ~ 1999" -> AcCategory.ABC_LIKE
        rate == "~ 2799" || rate == "- 2799" || rate == " ~ 2799" -> AcCategory.ARC_LIKE
        rate == "1200 -" || rate == "2000 -" || rate.equals("All", ignoreCase = true) -> AcCategory.AGC_LIKE
        title.contains("Beginner", ignoreCase = true) -> AcCategory.ABC_LIKE
        title.contains("Regular", ignoreCase = true) -> AcCategory.ARC_LIKE
        title.contains("Grand", ignoreCase = true) -> AcCategory.AGC_LIKE
        else -> AcCategory.OTHER
    }
}
