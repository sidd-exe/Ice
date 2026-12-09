package com.savagetomato.ice.ui.practice

import androidx.compose.runtime.Immutable
import com.savagetomato.ice.domain.model.AcCategory
import com.savagetomato.ice.domain.model.CfCategory
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PracticeContestRow
import com.savagetomato.ice.domain.model.PracticeProblem
import com.savagetomato.ice.domain.model.PracticeSortOrder
import com.savagetomato.ice.domain.model.PracticeViewMode
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class PracticeFilterState(
    val platform: Platform = Platform.CODEFORCES,
    val viewMode: PracticeViewMode = PracticeViewMode.TABLE,
    val cfCategory: CfCategory = CfCategory.ALL,
    val acCategory: AcCategory = AcCategory.ABC,
    val searchQuery: String = "",
    val showDifficulty: Boolean = true,
    val hideSolved: Boolean = false,
    val hideCompletedContests: Boolean = false,
    val attemptedOnly: Boolean = false,
    val minRating: Int? = null,
    val maxRating: Int? = null,
    val selectedTags: Set<String> = emptySet(),
    val sortOrder: PracticeSortOrder = PracticeSortOrder.NEWEST_FIRST
) {
    val activeFilterCount: Int
        get() {
            var count = 0
            if (hideSolved) count++
            if (hideCompletedContests) count++
            if (attemptedOnly) count++
            if (minRating != null || maxRating != null) count++
            if (selectedTags.isNotEmpty()) count++
            if (sortOrder != PracticeSortOrder.NEWEST_FIRST) count++
            return count
        }
}

@Immutable
data class PracticeProblemListItem(
    val problem: PracticeProblem,
    val contestTitle: String,
    val startTimeSeconds: Long
)

@Immutable
data class PracticeUiState(
    val filter: PracticeFilterState = PracticeFilterState(),
    val cfCategoryOrder: List<CfCategory> = CfCategory.entries,
    val acCategoryOrder: List<AcCategory> = AcCategory.entries,
    val contests: List<PracticeContestRow> = emptyList(),
    val flatProblems: List<PracticeProblemListItem> = emptyList(),
    val categorySolvedCount: Int = 0,
    val categoryTotalCount: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

sealed interface PracticeEvent {
    data class SelectPlatform(val platform: Platform) : PracticeEvent
    data class SelectViewMode(val mode: PracticeViewMode) : PracticeEvent
    data class SelectCfCategory(val category: CfCategory) : PracticeEvent
    data class SelectAcCategory(val category: AcCategory) : PracticeEvent
    data class UpdateSearchQuery(val query: String) : PracticeEvent
    data class UpdateFilter(val transform: (PracticeFilterState) -> PracticeFilterState) : PracticeEvent
    data object ResetFilters : PracticeEvent
    data object Refresh : PracticeEvent
    data object DismissError : PracticeEvent
}
