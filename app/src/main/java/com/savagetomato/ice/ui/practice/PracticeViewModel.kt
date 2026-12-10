package com.savagetomato.ice.ui.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PracticeSortOrder
import com.savagetomato.ice.domain.model.PracticeViewMode
import com.savagetomato.ice.domain.model.ProblemStatus
import com.savagetomato.ice.domain.util.runSuspendCatching
import com.savagetomato.ice.ui.practice.problemset.DecoupledProblemsetFilters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@OptIn(ExperimentalCoroutinesApi::class)
class PracticeViewModel(
    private val repository: IceRepository
) : ViewModel() {

    private val filterState = MutableStateFlow(PracticeFilterState())
    private var decoupledFilters = DecoupledProblemsetFilters()
    private val isLoading = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val json = Json { ignoreUnknownKeys = true }
    private var rememberFiltersEnabled = false
    private var hasRestoredSavedFilters = false
    private var hasUserToggledDifficultyInSession = false

    private val catalogFlow = filterState
        .map { it.platform }
        .distinctUntilChanged()
        .flatMapLatest { platform -> repository.observePracticeContests(platform) }

    val uiState: StateFlow<PracticeUiState> = combine(
        catalogFlow,
        filterState,
        repository.settingsFlow,
        isLoading,
        errorMessage
    ) { allContests, filter, settings, loading, error ->
        rememberFiltersEnabled = settings.rememberPracticeFilters
        val categoryContests = allContests.filter { contest ->
            when (filter.platform) {
                Platform.CODEFORCES -> filter.cfCategory == com.savagetomato.ice.domain.model.CfCategory.ALL ||
                    contest.category == filter.cfCategory.label
                Platform.ATCODER -> contest.category == filter.acCategory.label
            }
        }

        val categoryTotalCount = categoryContests.sumOf { it.problems.size }
        val categorySolvedCount = categoryContests.sumOf { row ->
            row.problems.count { it.status == ProblemStatus.SOLVED }
        }

        val query = filter.searchQuery.trim().lowercase()
        val filteredContests = categoryContests.mapNotNull { contest ->
            if (filter.hideCompletedContests && contest.problems.all { it.status == ProblemStatus.SOLVED }) {
                return@mapNotNull null
            }

            val contestMatchesQuery = query.isNotEmpty() && (
                contest.title.lowercase().contains(query) ||
                    contest.rawContestId.lowercase().contains(query)
                )

            val matchingProblems = contest.problems.filter { problem ->
                if (filter.hideSolved && problem.status == ProblemStatus.SOLVED) return@filter false
                if (filter.attemptedOnly && problem.status != ProblemStatus.ATTEMPTED) return@filter false

                if (filter.minRating != null) {
                    val r = problem.rating ?: return@filter false
                    if (r < filter.minRating) return@filter false
                }
                if (filter.maxRating != null) {
                    val r = problem.rating ?: return@filter false
                    if (r > filter.maxRating) return@filter false
                }

                if (filter.platform == Platform.CODEFORCES && filter.selectedTags.isNotEmpty()) {
                    if (!problem.tags.any { it in filter.selectedTags }) return@filter false
                }

                if (query.isNotEmpty() && !contestMatchesQuery) {
                    val problemKey = "${problem.rawContestId}${problem.problemIndex}".lowercase()
                    val matchesProblem = problem.title.lowercase().contains(query) ||
                        problemKey.contains(query) ||
                        problem.id.lowercase().contains(query)
                    if (!matchesProblem) return@filter false
                }

                true
            }

            if (matchingProblems.isEmpty()) null else contest.copy(problems = matchingProblems)
        }

        val sortedContests = when (filter.sortOrder) {
            PracticeSortOrder.NEWEST_FIRST -> filteredContests.sortedByDescending { it.startTimeSeconds }
            PracticeSortOrder.OLDEST_FIRST -> filteredContests.sortedBy { it.startTimeSeconds }
            PracticeSortOrder.DIFFICULTY_ASC -> filteredContests.sortedBy { row ->
                row.problems.mapNotNull { it.rating }.minOrNull() ?: Int.MAX_VALUE
            }
            PracticeSortOrder.DIFFICULTY_DESC -> filteredContests.sortedByDescending { row ->
                row.problems.mapNotNull { it.rating }.maxOrNull() ?: Int.MIN_VALUE
            }
        }

        val flatList = if (filter.viewMode == PracticeViewMode.LIST) {
            val items = sortedContests.flatMap { contest ->
                contest.problems.map { problem ->
                    PracticeProblemListItem(
                        problem = problem,
                        contestTitle = contest.title,
                        startTimeSeconds = contest.startTimeSeconds
                    )
                }
            }
            when (filter.sortOrder) {
                PracticeSortOrder.NEWEST_FIRST -> items.sortedByDescending { it.startTimeSeconds }
                PracticeSortOrder.OLDEST_FIRST -> items.sortedBy { it.startTimeSeconds }
                PracticeSortOrder.DIFFICULTY_ASC -> items.sortedBy { it.problem.rating ?: Int.MAX_VALUE }
                PracticeSortOrder.DIFFICULTY_DESC -> items.sortedByDescending { it.problem.rating ?: Int.MIN_VALUE }
            }
        } else {
            emptyList()
        }

        PracticeUiState(
            filter = filter,
            cfCategoryOrder = settings.cfCategoryOrder,
            acCategoryOrder = settings.acCategoryOrder,
            contests = sortedContests,
            flatProblems = flatList,
            categorySolvedCount = categorySolvedCount,
            categoryTotalCount = categoryTotalCount,
            isLoading = loading,
            errorMessage = error
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = PracticeUiState(isLoading = true)
        )

    init {
        viewModelScope.launch {
            val settings = repository.settingsFlow.first()
            rememberFiltersEnabled = settings.rememberPracticeFilters
            if (settings.rememberPracticeFilters &&
                !settings.savedPracticeFilterJson.isNullOrBlank() &&
                !hasRestoredSavedFilters
            ) {
                hasRestoredSavedFilters = true
                runSuspendCatching {
                    json.decodeFromString<PracticeFilterState>(settings.savedPracticeFilterJson)
                }.onSuccess { restored ->
                    decoupledFilters = decoupledFilters.withLegacyFilterUpdate(restored)
                    filterState.value = restored
                }
            } else {
                filterState.update { it.copy(showDifficulty = settings.showProblemDifficultyByDefault) }
            }
            syncCatalog(filterState.value.platform, force = false)
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                if (!hasUserToggledDifficultyInSession && !settings.rememberPracticeFilters) {
                    filterState.update { current ->
                        if (current.showDifficulty != settings.showProblemDifficultyByDefault) {
                            current.copy(showDifficulty = settings.showProblemDifficultyByDefault)
                        } else {
                            current
                        }
                    }
                }
            }
        }
    }

    fun onEvent(event: PracticeEvent) {
        when (event) {
            is PracticeEvent.SelectPlatform -> selectPlatform(event.platform)
            is PracticeEvent.SelectViewMode -> {
                filterState.update { it.copy(viewMode = event.mode) }
                persistFiltersIfEnabled()
            }
            is PracticeEvent.SelectCfCategory -> {
                filterState.update { it.copy(cfCategory = event.category) }
                persistFiltersIfEnabled()
            }
            is PracticeEvent.SelectAcCategory -> {
                filterState.update { it.copy(acCategory = event.category) }
                persistFiltersIfEnabled()
            }
            is PracticeEvent.UpdateSearchQuery -> {
                filterState.update { it.copy(searchQuery = event.query) }
            }
            is PracticeEvent.UpdateFilter -> {
                val before = filterState.value
                filterState.update(event.transform)
                if (filterState.value.showDifficulty != before.showDifficulty) {
                    hasUserToggledDifficultyInSession = true
                }
                persistFiltersIfEnabled()
            }
            PracticeEvent.ResetFilters -> {
                decoupledFilters = decoupledFilters.resetFor(filterState.value.platform)
                filterState.update { decoupledFilters.toLegacyFilterState() }
                persistFiltersIfEnabled()
            }
            PracticeEvent.Refresh -> syncCatalog(filterState.value.platform, force = true)
            PracticeEvent.DismissError -> errorMessage.value = null
        }
    }

    private fun selectPlatform(platform: Platform) {
        if (filterState.value.platform == platform) return
        decoupledFilters = decoupledFilters
            .withLegacyFilterUpdate(filterState.value)
            .copy(activePlatform = platform)
        filterState.value = decoupledFilters.toLegacyFilterState()
        persistFiltersIfEnabled()
        syncCatalog(platform, force = false)
    }

    private fun persistFiltersIfEnabled() {
        if (!rememberFiltersEnabled) return
        val snapshot = filterState.value
        viewModelScope.launch {
            runSuspendCatching {
                repository.setSavedPracticeFilterJson(json.encodeToString(snapshot))
            }
        }
    }

    private fun syncCatalog(platform: Platform, force: Boolean) {
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            repository.syncPracticeCatalog(platform, force = force)
                .onFailure { err ->
                    errorMessage.value = err.message ?: "Failed to sync practice problems"
                }
            isLoading.value = false
        }
    }

    class Factory(
        private val repository: IceRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PracticeViewModel(repository) as T
        }
    }
}
