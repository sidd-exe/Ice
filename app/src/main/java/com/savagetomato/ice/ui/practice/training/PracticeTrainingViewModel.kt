package com.savagetomato.ice.ui.practice.training

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.savagetomato.ice.data.local.CatalogContestEntity
import com.savagetomato.ice.data.local.ProfileEntity
import com.savagetomato.ice.data.local.RatingPointEntity
import com.savagetomato.ice.data.local.SolvedProblemEntity
import com.savagetomato.ice.data.local.CatalogProblemEntity
import com.savagetomato.ice.data.local.PracticeHistoryEntity
import com.savagetomato.ice.data.local.PracticeQueueEntity
import com.savagetomato.ice.data.local.RevisitProblemEntity
import com.savagetomato.ice.data.preferences.ContestCategoryCursor
import com.savagetomato.ice.data.preferences.ContestLadderCategory
import com.savagetomato.ice.data.preferences.ContestLadderPreferences
import com.savagetomato.ice.data.preferences.PartiallySolvedContestPolicy
import com.savagetomato.ice.data.preferences.ParticipatedContestPolicy
import com.savagetomato.ice.data.preferences.PracticeGeneratorPreferences
import com.savagetomato.ice.data.preferences.PracticePlatformScope
import com.savagetomato.ice.data.preferences.PracticeReminderPreferences
import com.savagetomato.ice.data.preferences.PracticeSourceMode
import com.savagetomato.ice.data.preferences.RevisitOrder
import com.savagetomato.ice.data.preferences.RevisitPreferences
import com.savagetomato.ice.data.remote.KenkooooSubmissionDto
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.di.AppContainer
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PracticeProblem
import com.savagetomato.ice.domain.practice.ContestProgressionResolver
import com.savagetomato.ice.domain.util.runSuspendCatching
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

sealed interface TrainingFeedbackEvent {
    data object VerifiedSuccess : TrainingFeedbackEvent
    data class VerifiedRejected(val message: String) : TrainingFeedbackEvent
    data class InfoMessage(val message: String) : TrainingFeedbackEvent
}

@Immutable
data class PracticeTrainingUiState(
    val todayDate: String = LocalDate.now().toString(),
    val queueItems: List<PracticeQueueEntity> = emptyList(),
    val revisitItems: List<RevisitProblemEntity> = emptyList(),
    val activeRevisitProblemIds: Set<String> = emptySet(),
    val historyItems: List<PracticeHistoryEntity> = emptyList(),
    val generatorPrefs: PracticeGeneratorPreferences = PracticeGeneratorPreferences(),
    val revisitPrefs: RevisitPreferences = RevisitPreferences(),
    val reminderPrefs: PracticeReminderPreferences = PracticeReminderPreferences(),
    val contestLadderPrefs: ContestLadderPreferences = ContestLadderPreferences(),
    val contestQueueItems: List<PracticeQueueEntity> = emptyList(),
    val activeContestId: String? = null,
    val activeContestTitle: String? = null,
    val activeContestAllProblemsCount: Int = 0,
    val activeContestSolvedCount: Int = 0,
    val hasNextContest: Boolean = false,
    val catalogContests: List<CatalogContestEntity> = emptyList(),
    val showDifficulty: Boolean = true,
    val cfHandle: String = "",
    val acHandle: String = "",
    val cfRating: Int? = null,
    val acRating: Int? = null,
    val currentStreakDays: Int = 0,
    val verifyingIds: Set<String> = emptySet(),
    val recentlyVerifiedIds: Set<String> = emptySet(),
    val isGeneratingQueue: Boolean = false,
    val isAutoVerifying: Boolean = false,
    val isRefreshing: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class PracticeTrainingViewModel(
    private val container: AppContainer,
    private val repository: IceRepository,
    private val clockDateProvider: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val practiceQueueDao = container.database.practiceQueueDao()
    private val practiceHistoryDao = container.database.practiceHistoryDao()
    private val revisitProblemDao = container.database.revisitProblemDao()
    private val catalogContestDao = container.database.catalogContestDao()
    private val catalogProblemDao = container.database.catalogProblemDao()
    private val solvedProblemDao = container.database.solvedProblemDao()
    private val ratingPointDao = container.database.ratingPointDao()
    private val attemptedProblemDao = container.database.attemptedProblemDao()
    private val profileDao = container.database.profileDao()
    private val settingsDataStore = container.settingsDataStore
    private val codeforcesApi = container.codeforcesApi
    private val kenkooooApi = container.kenkooooApi

    private val dateController = ReactiveDateController(clockDateProvider)
    private val currentDateFlow get() = dateController.currentDateFlow
    private val verifyingIds = MutableStateFlow<Set<String>>(emptySet())
    private val recentlyVerifiedIds = MutableStateFlow<Set<String>>(emptySet())
    private val isGeneratingQueue = MutableStateFlow(false)
    private val isAutoVerifying = MutableStateFlow(false)
    private val isRefreshingFlow = MutableStateFlow(false)
    private var lastAutoVerifyElapsedMs = 0L

    private val _feedbackEvents = MutableSharedFlow<TrainingFeedbackEvent>(extraBufferCapacity = 8)
    val feedbackEvents: SharedFlow<TrainingFeedbackEvent> = _feedbackEvents.asSharedFlow()

    private val daoBundleFlow = combine(
        currentDateFlow,
        currentDateFlow.flatMapLatest { date -> practiceQueueDao.observeByDate(date) },
        revisitProblemDao.observeActive(),
        practiceHistoryDao.observeAll(),
        profileDao.observeAll()
    ) { date, queue, revisit, history, profiles ->
        DaoBundle(date, queue, revisit, history, profiles)
    }

    private val ladderCatalogBundleFlow = combine(
        catalogContestDao.observeAll(),
        catalogProblemDao.observeAll(),
        solvedProblemDao.observeAll(),
        ratingPointDao.observeAll(),
        settingsDataStore.cfParticipatedContestIdsFlow
    ) { contests, problems, solved, ratings, cfParticipated ->
        val problemsByContest = problems.groupBy { it.contestId }
        val solvedIds = solved.mapTo(HashSet(solved.size)) { it.id }
        val participatedIds = buildSet(ratings.size * 2 + cfParticipated.size * 2) {
            ratings.forEach { point ->
                add(point.contestId)
                val prefix = if (point.platform == Platform.CODEFORCES.name) "cf_" else "ac_"
                add("$prefix${point.contestId}")
            }
            cfParticipated.forEach { cid ->
                add(cid)
                add("cf_$cid")
            }
        }
        LadderCatalogBundle(
            contests = contests,
            problemsByContest = problemsByContest,
            solvedIds = solvedIds,
            participatedContestIds = participatedIds
        )
    }.flowOn(Dispatchers.Default)

    private val statusBundleFlow = combine(
        verifyingIds,
        recentlyVerifiedIds,
        isGeneratingQueue,
        isAutoVerifying,
        isRefreshingFlow
    ) { verifying, recent, generating, autoVerifying, refreshing ->
        StatusBundle(verifying, recent, generating, autoVerifying, refreshing)
    }

    val uiState: StateFlow<PracticeTrainingUiState> = combine(
        daoBundleFlow,
        ladderCatalogBundleFlow,
        settingsDataStore.settingsFlow,
        statusBundleFlow
    ) { daos, ladderCatalog, settings, status ->
        val cfProfile = daos.profiles.find { it.platform == Platform.CODEFORCES.name }
        val acProfile = daos.profiles.find { it.platform == Platform.ATCODER.name }
        val filteredRevisit = PracticeQueueSelector.selectRevisitProblems(
            activeRevisit = daos.revisit,
            preferences = settings.revisit
        )

        val ladderPrefs = settings.contestLadder
        val activeCategory = ladderPrefs.activeCategory
            ?.takeIf { it in ladderPrefs.selectedCategories }
            ?: ladderPrefs.selectedCategories.firstOrNull()

        val solvedProblemIds = buildSet(
            ladderCatalog.solvedIds.size + daos.history.size + daos.queue.size
        ) {
            addAll(ladderCatalog.solvedIds)
            daos.history.forEach { add(it.problemId) }
            daos.queue.filter { it.verified }.forEach { add(it.problemId) }
        }

        val progression = if (activeCategory != null) {
            val cursor = ladderPrefs.categoryCursors[activeCategory] ?: ContestCategoryCursor()
            ContestProgressionResolver.resolveActiveContest(
                contests = ladderCatalog.contests,
                problemsByContestId = ladderCatalog.problemsByContest,
                category = activeCategory,
                cursor = cursor,
                solvedProblemIds = solvedProblemIds,
                participatedContestIds = ladderCatalog.participatedContestIds,
                participatedPolicy = ladderPrefs.participatedPolicy,
                partiallySolvedPolicy = ladderPrefs.partiallySolvedPolicy,
                hideSolvedProblems = ladderPrefs.hideSolvedInContestLadder
            )
        } else {
            null
        }

        val contestQueueItems = progression?.visibleProblems?.mapIndexed { idx, problem ->
            PracticeQueueEntity(
                id = "LADDER_${problem.id}",
                assignedDate = daos.todayDate,
                platform = problem.platform,
                problemId = problem.id,
                contestId = problem.rawContestId,
                problemIndex = problem.problemIndex,
                title = problem.title,
                difficulty = problem.rating,
                tagsCsv = problem.tagsCsv,
                url = problem.url,
                verified = problem.id in solvedProblemIds,
                verifiedAtMillis = null,
                orderIndex = idx
            )
        }.orEmpty()

        PracticeTrainingUiState(
            todayDate = daos.todayDate,
            queueItems = daos.queue,
            revisitItems = filteredRevisit,
            activeRevisitProblemIds = daos.revisit.mapTo(HashSet()) { it.problemId },
            historyItems = daos.history,
            generatorPrefs = settings.practiceGenerator,
            revisitPrefs = settings.revisit,
            reminderPrefs = settings.practiceReminder,
            contestLadderPrefs = ladderPrefs.copy(activeCategory = activeCategory),
            contestQueueItems = contestQueueItems,
            activeContestId = progression?.contest?.id,
            activeContestTitle = progression?.contest?.title,
            activeContestAllProblemsCount = progression?.allContestProblemsCount ?: 0,
            activeContestSolvedCount = progression?.solvedInContestCount ?: 0,
            hasNextContest = progression?.nextContestId != null,
            catalogContests = ladderCatalog.contests,
            showDifficulty = settings.showProblemDifficultyByDefault,
            cfHandle = settings.cfHandle,
            acHandle = settings.acHandle,
            cfRating = cfProfile?.rating,
            acRating = acProfile?.rating,
            currentStreakDays = computeCurrentPracticeStreak(
                history = daos.history,
                today = LocalDate.parse(daos.todayDate)
            ),
            verifyingIds = status.verifyingIds,
            recentlyVerifiedIds = status.recentlyVerifiedIds,
            isGeneratingQueue = status.isGeneratingQueue,
            isAutoVerifying = status.isAutoVerifying,
            isRefreshing = status.isRefreshing
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(15_000L),
        initialValue = PracticeTrainingUiState(todayDate = currentDateFlow.value)
    )

    init {
        viewModelScope.launch {
            runSuspendCatching {
                val cutoffDate = clockDateProvider().minusDays(14).toString()
                practiceQueueDao.deleteBeforeDate(cutoffDate)
            }
            syncCurrentDate()
            ensureTodayQueueGenerated()
            autoVerifyRecentSubmissions(force = false)
        }
        viewModelScope.launch {
            while (isActive) {
                val waitMillis = millisUntilNextMidnight(ZonedDateTime.now(ZoneId.systemDefault()))
                delay(waitMillis + 250L)
                if (dateController.refresh()) {
                    ensureTodayQueueGenerated()
                }
            }
        }
    }

    fun syncCurrentDate(): String {
        dateController.refresh()
        return dateController.currentDate
    }

    fun onResume() {
        viewModelScope.launch {
            val dateChanged = dateController.refresh() || dateController.currentDate != uiState.value.todayDate
            if (dateChanged) {
                ensureTodayQueueGenerated()
            }
            val nowMs = System.currentTimeMillis()
            if (dateChanged || nowMs - lastAutoVerifyElapsedMs >= 20_000L) {
                autoVerifyRecentSubmissions(force = false)
            }
        }
    }

    fun refreshPractice() {
        if (isRefreshingFlow.value) return
        viewModelScope.launch {
            syncCurrentDate()
            isRefreshingFlow.value = true
            try {
                val previousUnverifiedLadder = uiState.value.contestQueueItems.filter { !it.verified }
                val settings = settingsDataStore.getSettings()
                val syncErrors = mutableListOf<String>()

                withContext(Dispatchers.IO) {
                    coroutineScope {
                        val userSyncDeferred = async {
                            repository.syncAll(force = true)
                        }
                        val needCfCatalog = settings.cfHandle.isNotBlank() ||
                            settings.practicePlatformScope != PracticePlatformScope.AC ||
                            settings.contestLadderCategories.any { it.platform == Platform.CODEFORCES }
                        val needAcCatalog = settings.acHandle.isNotBlank() ||
                            settings.practicePlatformScope != PracticePlatformScope.CF ||
                            settings.contestLadderCategories.any { it.platform == Platform.ATCODER }

                        val cfCatalogDeferred = if (needCfCatalog) {
                            async { repository.syncPracticeCatalog(Platform.CODEFORCES, force = true) }
                        } else null
                        val acCatalogDeferred = if (needAcCatalog) {
                            async { repository.syncPracticeCatalog(Platform.ATCODER, force = true) }
                        } else null

                        userSyncDeferred.await().onFailure { err ->
                            syncErrors.add(err.message ?: "Profile & submissions sync failed")
                        }
                        cfCatalogDeferred?.await()?.onFailure { err ->
                            syncErrors.add(err.message ?: "CF catalog sync failed")
                        }
                        acCatalogDeferred?.await()?.onFailure { err ->
                            syncErrors.add(err.message ?: "AC catalog sync failed")
                        }
                    }
                }

                val verifiedCount = verifyAllQueuesAndRevisit(
                    forceFullCheck = true,
                    previousUnverifiedLadder = previousUnverifiedLadder
                )

                if (settings.practiceSourceMode == PracticeSourceMode.RANDOM_UNSOLVED) {
                    ensureTodayQueueGenerated()
                }

                if (verifiedCount == 0) {
                    if (syncErrors.isNotEmpty() && syncErrors.size >= 2) {
                        _feedbackEvents.tryEmit(
                            TrainingFeedbackEvent.InfoMessage(syncErrors.first())
                        )
                    } else {
                        _feedbackEvents.tryEmit(
                            TrainingFeedbackEvent.InfoMessage("All data synced & queues checked")
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _feedbackEvents.tryEmit(
                    TrainingFeedbackEvent.InfoMessage(
                        t.message ?: "Refresh failed. Check your connection."
                    )
                )
            } finally {
                isRefreshingFlow.value = false
            }
        }
    }

    suspend fun ensureTodayQueueGenerated() {
        val liveDate = syncCurrentDate()
        val existing = practiceQueueDao.getByDate(liveDate)
        if (existing.isNotEmpty()) return
        generateQueueProblems(replaceUnverified = false)
    }

    fun rerollUnsolved() {
        viewModelScope.launch {
            generateQueueProblems(replaceUnverified = true)
        }
    }

    private suspend fun generateQueueProblems(replaceUnverified: Boolean) {
        if (isGeneratingQueue.value) return
        isGeneratingQueue.value = true
        try {
            val liveDate = syncCurrentDate()
            val settings = settingsDataStore.getSettings()
            val prefs = settings.practiceGenerator

            ensureCatalogsLoaded(prefs.platformScope)

            val existing = practiceQueueDao.getByDate(liveDate)
            val keptVerified = if (replaceUnverified) {
                practiceQueueDao.deleteUnverifiedByDate(liveDate)
                existing.filter { it.verified }
            } else {
                existing
            }

            val needed = (prefs.questionCount - keptVerified.size).coerceAtLeast(0)
            if (needed == 0) return

            val candidates = loadCandidateProblems(prefs.platformScope)
            val solvedIds = solvedProblemDao.observeAll().first().mapTo(HashSet()) { it.id }
            val attemptedIds = buildSet {
                if (prefs.platformScope != PracticePlatformScope.AC) {
                    attemptedProblemDao.observeByPlatform(Platform.CODEFORCES.name).first()
                        .forEach { add(it.id) }
                }
                if (prefs.platformScope != PracticePlatformScope.CF) {
                    attemptedProblemDao.observeByPlatform(Platform.ATCODER.name).first()
                        .forEach { add(it.id) }
                }
            }

            val profiles = profileDao.observeAll().first()
            val cfRating = profiles.find { it.platform == Platform.CODEFORCES.name }?.rating
            val acRating = profiles.find { it.platform == Platform.ATCODER.name }?.rating
            val excludedExisting = keptVerified.mapTo(HashSet()) { it.problemId }

            val picked = withContext(Dispatchers.Default) {
                PracticeQueueSelector.selectQueueProblems(
                    candidates = candidates,
                    solvedProblemIds = solvedIds,
                    attemptedProblemIds = attemptedIds,
                    preferences = prefs,
                    cfUserRating = cfRating,
                    acUserRating = acRating,
                    count = needed,
                    excludedExistingProblemIds = excludedExisting
                )
            }

            val startIndex = (keptVerified.maxOfOrNull { it.orderIndex } ?: -1) + 1
            val entities = picked.mapIndexed { offset, problem ->
                PracticeQueueEntity(
                    id = "${liveDate}_${problem.id}_${UUID.randomUUID().toString().take(6)}",
                    assignedDate = liveDate,
                    platform = problem.platform,
                    problemId = problem.id,
                    contestId = problem.rawContestId,
                    problemIndex = problem.problemIndex,
                    title = problem.title,
                    difficulty = problem.rating,
                    tagsCsv = problem.tagsCsv,
                    url = problem.url,
                    verified = false,
                    verifiedAtMillis = null,
                    orderIndex = startIndex + offset
                )
            }

            if (entities.isNotEmpty()) {
                practiceQueueDao.insertAll(entities)
            } else if (replaceUnverified) {
                _feedbackEvents.tryEmit(
                    TrainingFeedbackEvent.InfoMessage(
                        "No matching unsolved problems found. Try widening difficulty or tag filters."
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            _feedbackEvents.tryEmit(
                TrainingFeedbackEvent.InfoMessage(
                    t.message ?: "Unable to generate practice queue."
                )
            )
        } finally {
            isGeneratingQueue.value = false
        }
    }

    private suspend fun ensureCatalogsLoaded(scope: PracticePlatformScope) {
        if (scope == PracticePlatformScope.BOTH || scope == PracticePlatformScope.CF) {
            if (catalogProblemDao.countByPlatform(Platform.CODEFORCES.name) == 0) {
                repository.syncPracticeCatalog(Platform.CODEFORCES, force = false)
            }
        }
        if (scope == PracticePlatformScope.BOTH || scope == PracticePlatformScope.AC) {
            if (catalogProblemDao.countByPlatform(Platform.ATCODER.name) == 0) {
                repository.syncPracticeCatalog(Platform.ATCODER, force = false)
            }
        }
    }

    private suspend fun loadCandidateProblems(scope: PracticePlatformScope): List<CatalogProblemEntity> {
        return buildList {
            if (scope == PracticePlatformScope.BOTH || scope == PracticePlatformScope.CF) {
                addAll(catalogProblemDao.observeByPlatform(Platform.CODEFORCES.name).first())
            }
            if (scope == PracticePlatformScope.BOTH || scope == PracticePlatformScope.AC) {
                addAll(catalogProblemDao.observeByPlatform(Platform.ATCODER.name).first())
            }
        }
    }

    fun verifyQueueProblem(item: PracticeQueueEntity) {
        if (item.verified || item.id in verifyingIds.value) return
        viewModelScope.launch {
            verifyingIds.update { it + item.id }
            try {
                val settings = settingsDataStore.getSettings()
                val platform = Platform.valueOf(item.platform)
                val handle = when (platform) {
                    Platform.CODEFORCES -> settings.cfHandle.trim()
                    Platform.ATCODER -> settings.acHandle.trim()
                }
                if (handle.isBlank()) {
                    val label = if (platform == Platform.CODEFORCES) "Codeforces" else "AtCoder"
                    _feedbackEvents.emit(
                        TrainingFeedbackEvent.VerifiedRejected(
                            "Connect your $label handle in Settings first!"
                        )
                    )
                    return@launch
                }

                val isSolved = checkProblemSolvedOnJudge(platform, handle, item.problemId)
                if (isSolved) {
                    val liveDate = syncCurrentDate()
                    val now = System.currentTimeMillis()
                    if (!item.id.startsWith("LADDER_")) {
                        practiceQueueDao.updateVerified(item.id, true, now)
                    }
                    practiceHistoryDao.insert(
                        PracticeHistoryEntity(
                            id = "DAILY_${item.problemId}_$liveDate",
                            problemId = item.problemId,
                            platform = item.platform,
                            title = item.title,
                            difficulty = item.difficulty,
                            tagsCsv = item.tagsCsv,
                            url = item.url,
                            source = "DAILY_PRACTICE",
                            completedAtMillis = now,
                            completedDate = liveDate
                        )
                    )
                    recentlyVerifiedIds.update { it + item.id }
                    _feedbackEvents.emit(TrainingFeedbackEvent.VerifiedSuccess)
                } else {
                    _feedbackEvents.emit(
                        TrainingFeedbackEvent.VerifiedRejected(
                            "No accepted submission found yet for @$handle — solve it on the judge first!"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _feedbackEvents.emit(
                    TrainingFeedbackEvent.VerifiedRejected(
                        t.message ?: "Verification failed. Check your connection and try again."
                    )
                )
            } finally {
                verifyingIds.update { it - item.id }
            }
        }
    }

    fun verifyRevisitProblem(item: RevisitProblemEntity) {
        if (item.mastered || item.problemId in verifyingIds.value) return
        viewModelScope.launch {
            verifyingIds.update { it + item.problemId }
            try {
                val settings = settingsDataStore.getSettings()
                val platform = Platform.valueOf(item.platform)
                val handle = when (platform) {
                    Platform.CODEFORCES -> settings.cfHandle.trim()
                    Platform.ATCODER -> settings.acHandle.trim()
                }
                if (handle.isBlank()) {
                    val label = if (platform == Platform.CODEFORCES) "Codeforces" else "AtCoder"
                    _feedbackEvents.emit(
                        TrainingFeedbackEvent.VerifiedRejected(
                            "Connect your $label handle in Settings first!"
                        )
                    )
                    return@launch
                }

                val isSolved = checkProblemSolvedOnJudge(platform, handle, item.problemId)
                if (isSolved) {
                    val liveDate = syncCurrentDate()
                    val now = System.currentTimeMillis()
                    revisitProblemDao.updateMastered(item.problemId, true, now)
                    practiceHistoryDao.insert(
                        PracticeHistoryEntity(
                            id = "REVISIT_${item.problemId}_$now",
                            problemId = item.problemId,
                            platform = item.platform,
                            title = item.title,
                            difficulty = item.difficulty,
                            tagsCsv = item.tagsCsv,
                            url = item.url,
                            source = "REVISIT",
                            completedAtMillis = now,
                            completedDate = liveDate
                        )
                    )
                    recentlyVerifiedIds.update { it + item.problemId }
                    _feedbackEvents.emit(TrainingFeedbackEvent.VerifiedSuccess)
                } else {
                    _feedbackEvents.emit(
                        TrainingFeedbackEvent.VerifiedRejected(
                            "No accepted submission found yet for @$handle — solve it on the judge first!"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _feedbackEvents.emit(
                    TrainingFeedbackEvent.VerifiedRejected(
                        t.message ?: "Verification failed. Check your connection and try again."
                    )
                )
            } finally {
                verifyingIds.update { it - item.problemId }
            }
        }
    }

    suspend fun autoVerifyRecentSubmissions(force: Boolean = false) {
        val visibleLadder = uiState.value.contestQueueItems.filter { !it.verified }
        verifyAllQueuesAndRevisit(
            forceFullCheck = force,
            previousUnverifiedLadder = visibleLadder
        )
    }

    private suspend fun verifyAllQueuesAndRevisit(
        forceFullCheck: Boolean,
        previousUnverifiedLadder: List<PracticeQueueEntity>
    ): Int {
        if (isAutoVerifying.value) return 0
        val unverifiedQueue = practiceQueueDao.getAllUnverified()
        val activeRevisit = revisitProblemDao.getActive()
        if (!forceFullCheck && unverifiedQueue.isEmpty() && activeRevisit.isEmpty() && previousUnverifiedLadder.isEmpty()) {
            return 0
        }

        val settings = settingsDataStore.getSettings()
        val cfHandle = settings.cfHandle.trim()
        val acHandle = settings.acHandle.trim()
        val dbSolvedIds = solvedProblemDao.observeAll().first().mapTo(HashSet()) { it.id }

        val needsCf = cfHandle.isNotBlank() && (
            forceFullCheck ||
                unverifiedQueue.any { it.platform == Platform.CODEFORCES.name } ||
                activeRevisit.any { it.platform == Platform.CODEFORCES.name } ||
                previousUnverifiedLadder.any { it.platform == Platform.CODEFORCES.name }
            )
        val needsAc = acHandle.isNotBlank() && (
            forceFullCheck ||
                unverifiedQueue.any { it.platform == Platform.ATCODER.name } ||
                activeRevisit.any { it.platform == Platform.ATCODER.name } ||
                previousUnverifiedLadder.any { it.platform == Platform.ATCODER.name }
            )

        isAutoVerifying.value = true
        try {
            val recentLiveIds = if (needsCf || needsAc) {
                withContext(Dispatchers.IO) {
                    coroutineScope {
                        val cfDeferred = if (needsCf) {
                            async<Set<String>> {
                                runSuspendCatching { fetchRecentCfSolvedIds(cfHandle, count = if (forceFullCheck) 200 else 100) }
                                    .getOrDefault(emptySet())
                            }
                        } else null
                        val acDeferred = if (needsAc) {
                            async<Set<String>> {
                                runSuspendCatching { fetchRecentAcSolvedIds(acHandle) }
                                    .getOrDefault(emptySet())
                            }
                        } else null

                        buildSet {
                            cfDeferred?.await()?.let { addAll(it) }
                            acDeferred?.await()?.let { addAll(it) }
                        }
                    }
                }
            } else {
                emptySet()
            }

            val solvedIds = buildSet(dbSolvedIds.size + recentLiveIds.size) {
                addAll(dbSolvedIds)
                addAll(recentLiveIds)
            }
            lastAutoVerifyElapsedMs = System.currentTimeMillis()
            if (solvedIds.isEmpty()) return 0

            val completedDate = syncCurrentDate()
            val now = System.currentTimeMillis()
            val existingHistoryIds = practiceHistoryDao.observeAll().first().mapTo(HashSet()) { it.problemId }
            val result = PracticeQueueSelector.resolveQueueVerifications(
                unverifiedQueue = unverifiedQueue,
                unverifiedLadderItems = previousUnverifiedLadder,
                activeRevisit = activeRevisit,
                solvedIds = solvedIds,
                existingHistoryProblemIds = existingHistoryIds,
                nowMillis = now,
                forceFullCheck = forceFullCheck
            )

            result.verifiedQueueItems.forEach { item ->
                practiceQueueDao.updateVerified(item.id, true, now)
                practiceHistoryDao.insert(
                    PracticeHistoryEntity(
                        id = "DAILY_${item.problemId}_${item.assignedDate}",
                        problemId = item.problemId,
                        platform = item.platform,
                        title = item.title,
                        difficulty = item.difficulty,
                        tagsCsv = item.tagsCsv,
                        url = item.url,
                        source = "DAILY_PRACTICE",
                        completedAtMillis = now,
                        completedDate = completedDate
                    )
                )
                recentlyVerifiedIds.update { it + item.id }
            }

            result.verifiedLadderItems.forEach { item ->
                practiceHistoryDao.insert(
                    PracticeHistoryEntity(
                        id = "DAILY_${item.problemId}_$completedDate",
                        problemId = item.problemId,
                        platform = item.platform,
                        title = item.title,
                        difficulty = item.difficulty,
                        tagsCsv = item.tagsCsv,
                        url = item.url,
                        source = "DAILY_PRACTICE",
                        completedAtMillis = now,
                        completedDate = completedDate
                    )
                )
                recentlyVerifiedIds.update { it + item.id }
            }

            result.masteredRevisitItems.forEach { item ->
                revisitProblemDao.updateMastered(item.problemId, true, now)
                practiceHistoryDao.insert(
                    PracticeHistoryEntity(
                        id = "REVISIT_${item.problemId}_$now",
                        problemId = item.problemId,
                        platform = item.platform,
                        title = item.title,
                        difficulty = item.difficulty,
                        tagsCsv = item.tagsCsv,
                        url = item.url,
                        source = "REVISIT",
                        completedAtMillis = now,
                        completedDate = completedDate
                    )
                )
                recentlyVerifiedIds.update { it + item.problemId }
            }

            val newlyVerifiedCount = result.totalVerifiedCount
            if (newlyVerifiedCount > 0) {
                _feedbackEvents.tryEmit(TrainingFeedbackEvent.VerifiedSuccess)
                _feedbackEvents.tryEmit(
                    TrainingFeedbackEvent.InfoMessage(
                        "Synced & verified $newlyVerifiedCount solved ${if (newlyVerifiedCount == 1) "problem" else "problems"}!"
                    )
                )
            }
            return newlyVerifiedCount
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Silent on background auto-verify
            return 0
        } finally {
            isAutoVerifying.value = false
        }
    }

    private suspend fun checkProblemSolvedOnJudge(
        platform: Platform,
        handle: String,
        problemId: String
    ): Boolean = withContext(Dispatchers.IO) {
        when (platform) {
            Platform.CODEFORCES -> problemId in fetchRecentCfSolvedIds(handle)
            Platform.ATCODER -> problemId in fetchRecentAcSolvedIds(handle)
        }
    }

    private suspend fun fetchRecentCfSolvedIds(handle: String, count: Int = 100): Set<String> {
        val response = codeforcesApi.getUserStatus(handle = handle, from = 1, count = count)
        if (response.status != "OK" || response.result == null) {
            throw IllegalStateException(response.comment ?: "Codeforces API error")
        }
        return response.result
            .asSequence()
            .filter { it.verdict == "OK" }
            .mapNotNull { sub ->
                val cid = sub.problem.contestId ?: sub.contestId ?: return@mapNotNull null
                "cf_${cid}_${sub.problem.index}"
            }
            .toSet()
    }

    private suspend fun fetchRecentAcSolvedIds(handle: String): Set<String> =
        fetchRecentAcSolvedIdsFromBatches(
            fetchBatch = { fromSecond ->
                kenkooooApi.getUserSubmissions(user = handle, fromSecond = fromSecond)
            }
        )

    fun toggleBookmarkToRevisit(item: PracticeQueueEntity) {
        viewModelScope.launch {
            if (revisitProblemDao.exists(item.problemId)) {
                revisitProblemDao.deleteByProblemId(item.problemId)
                _feedbackEvents.tryEmit(TrainingFeedbackEvent.InfoMessage("Removed from Revisit queue"))
            } else {
                revisitProblemDao.upsert(
                    RevisitProblemEntity(
                        problemId = item.problemId,
                        platform = item.platform,
                        contestId = item.contestId,
                        problemIndex = item.problemIndex,
                        title = item.title,
                        difficulty = item.difficulty,
                        tagsCsv = item.tagsCsv,
                        url = item.url,
                        addedAtMillis = System.currentTimeMillis(),
                        mastered = false,
                        masteredAtMillis = null
                    )
                )
                _feedbackEvents.tryEmit(TrainingFeedbackEvent.InfoMessage("Bookmarked to Revisit"))
            }
        }
    }

    fun toggleBookmarkProblem(problem: PracticeProblem) {
        viewModelScope.launch {
            if (revisitProblemDao.exists(problem.id)) {
                revisitProblemDao.deleteByProblemId(problem.id)
                _feedbackEvents.tryEmit(TrainingFeedbackEvent.InfoMessage("Removed from Revisit"))
            } else {
                revisitProblemDao.upsert(
                    RevisitProblemEntity(
                        problemId = problem.id,
                        platform = problem.platform.name,
                        contestId = problem.rawContestId,
                        problemIndex = problem.problemIndex,
                        title = problem.title,
                        difficulty = problem.rating,
                        tagsCsv = problem.tags.joinToString(","),
                        url = problem.url,
                        addedAtMillis = System.currentTimeMillis(),
                        mastered = false,
                        masteredAtMillis = null
                    )
                )
                _feedbackEvents.tryEmit(TrainingFeedbackEvent.InfoMessage("Bookmarked to Revisit"))
            }
        }
    }

    fun removeRevisitProblem(problemId: String) {
        viewModelScope.launch {
            revisitProblemDao.deleteByProblemId(problemId)
        }
    }

    // Settings mutations
    fun setQuestionCount(count: Int) {
        viewModelScope.launch { settingsDataStore.setPracticeQuestionCount(count) }
    }

    fun setPlatformScope(scope: PracticePlatformScope) {
        viewModelScope.launch { settingsDataStore.setPracticePlatformScope(scope) }
    }

    fun setDifficultyRange(min: Int, max: Int) {
        viewModelScope.launch { settingsDataStore.setPracticeDifficultyRange(min, max) }
    }

    fun setAutoScaleToRating(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setPracticeAutoScaleToRating(enabled) }
    }

    fun setSkipAttempted(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setPracticeSkipAttempted(enabled) }
    }

    fun setIncludedTags(tags: Set<String>) {
        viewModelScope.launch { settingsDataStore.setPracticeIncludedTags(tags) }
    }

    fun setExcludedTags(tags: Set<String>) {
        viewModelScope.launch { settingsDataStore.setPracticeExcludedTags(tags) }
    }

    fun setShowRevisitSection(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setShowRevisitSection(enabled) }
    }

    fun setRevisitCount(count: Int) {
        viewModelScope.launch { settingsDataStore.setRevisitCount(count) }
    }

    fun setRevisitDifficultyRange(min: Int, max: Int) {
        viewModelScope.launch { settingsDataStore.setRevisitDifficultyRange(min, max) }
    }

    fun setRevisitOrder(order: RevisitOrder) {
        viewModelScope.launch { settingsDataStore.setRevisitOrder(order) }
    }

    fun setPracticeReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setPracticeReminderEnabled(enabled)
            container.notificationScheduler.reschedulePracticeReminder()
        }
    }

    fun setPracticeReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsDataStore.setPracticeReminderTime(hour, minute)
            container.notificationScheduler.reschedulePracticeReminder()
        }
    }

    fun setPracticeReminderDays(days: Set<Int>) {
        viewModelScope.launch {
            settingsDataStore.setPracticeReminderDays(days)
            container.notificationScheduler.reschedulePracticeReminder()
        }
    }

    // Contest Order Practice Ladder mutations
    fun setPracticeSourceMode(mode: PracticeSourceMode) {
        viewModelScope.launch {
            settingsDataStore.setPracticeSourceMode(mode)
            if (mode == PracticeSourceMode.CONTEST_ORDER) {
                ensureContestLadderCatalogsLoaded()
            }
        }
    }

    fun ensureContestLadderCatalogsLoaded() {
        viewModelScope.launch(Dispatchers.IO) {
            val settings = settingsDataStore.getSettings()
            if (settings.cfHandle.isNotBlank() || settings.contestLadderCategories.any { it.platform == Platform.CODEFORCES }) {
                if (catalogContestDao.countByPlatform(Platform.CODEFORCES.name) == 0) {
                    repository.syncPracticeCatalog(Platform.CODEFORCES, force = false)
                }
            }
            if (settings.acHandle.isNotBlank() || settings.contestLadderCategories.any { it.platform == Platform.ATCODER }) {
                if (catalogContestDao.countByPlatform(Platform.ATCODER.name) == 0) {
                    repository.syncPracticeCatalog(Platform.ATCODER, force = false)
                }
            }
        }
    }

    fun saveContestLadderSetup(
        categories: Set<ContestLadderCategory>,
        cursors: Map<ContestLadderCategory, ContestCategoryCursor>,
        participatedPolicy: ParticipatedContestPolicy,
        partiallySolvedPolicy: PartiallySolvedContestPolicy
    ) {
        viewModelScope.launch {
            settingsDataStore.saveContestLadderSetup(
                categories = categories,
                cursors = cursors,
                participatedPolicy = participatedPolicy,
                partiallySolvedPolicy = partiallySolvedPolicy
            )
            ensureContestLadderCatalogsLoaded()
        }
    }

    fun setContestLadderCategories(categories: Set<ContestLadderCategory>) {
        viewModelScope.launch {
            settingsDataStore.setContestLadderCategories(categories)
            ensureContestLadderCatalogsLoaded()
        }
    }

    fun selectActiveContestCategory(category: ContestLadderCategory) {
        viewModelScope.launch {
            settingsDataStore.setActiveContestLadderCategory(category)
        }
    }

    fun cycleActiveContestCategory() {
        val state = uiState.value.contestLadderPrefs
        val list = state.selectedCategories.toList()
        if (list.size <= 1) return
        val currentIdx = list.indexOf(state.activeCategory).coerceAtLeast(0)
        val next = list[(currentIdx + 1) % list.size]
        selectActiveContestCategory(next)
    }

    fun setContestCategoryCursor(
        category: ContestLadderCategory,
        cursor: ContestCategoryCursor
    ) {
        viewModelScope.launch {
            settingsDataStore.setContestCategoryCursor(category, cursor)
        }
    }

    fun advanceToNextContest() {
        val state = uiState.value
        val activeCategory = state.contestLadderPrefs.activeCategory ?: return
        val currentContestId = state.activeContestId ?: return
        viewModelScope.launch {
            val cursor = state.contestLadderPrefs.categoryCursors[activeCategory] ?: ContestCategoryCursor()
            val ordered = ContestProgressionResolver.orderedContestsForCategory(
                contests = state.catalogContests,
                category = activeCategory,
                direction = cursor.direction
            )
            val currentIdx = ordered.indexOfFirst { it.id == currentContestId }
            val nextContest = if (currentIdx >= 0 && currentIdx + 1 < ordered.size) {
                ordered[currentIdx + 1]
            } else null

            if (nextContest != null) {
                settingsDataStore.setContestCategoryCursor(
                    activeCategory,
                    cursor.copy(currentContestId = nextContest.id)
                )
            } else {
                _feedbackEvents.tryEmit(
                    TrainingFeedbackEvent.InfoMessage("Reached the end of ${activeCategory.displayName}")
                )
            }
        }
    }

    fun setParticipatedContestPolicy(policy: ParticipatedContestPolicy) {
        viewModelScope.launch { settingsDataStore.setParticipatedContestPolicy(policy) }
    }

    fun setPartiallySolvedContestPolicy(policy: PartiallySolvedContestPolicy) {
        viewModelScope.launch { settingsDataStore.setPartiallySolvedContestPolicy(policy) }
    }

    fun setHideSolvedInContestLadder(hide: Boolean) {
        viewModelScope.launch { settingsDataStore.setHideSolvedInContestLadder(hide) }
    }

    fun resetContestLadderProgress() {
        viewModelScope.launch {
            settingsDataStore.resetContestLadderProgress()
            _feedbackEvents.tryEmit(TrainingFeedbackEvent.InfoMessage("Contest ladder progress reset"))
        }
    }

    private data class DaoBundle(
        val todayDate: String,
        val queue: List<PracticeQueueEntity>,
        val revisit: List<RevisitProblemEntity>,
        val history: List<PracticeHistoryEntity>,
        val profiles: List<ProfileEntity>
    )

    companion object {
        internal fun millisUntilNextMidnight(nowZoned: ZonedDateTime): Long {
            val nextMidnight = nowZoned.toLocalDate().plusDays(1).atStartOfDay(nowZoned.zone)
            return Duration.between(nowZoned, nextMidnight).toMillis().coerceAtLeast(1_000L)
        }

        internal fun computeCurrentPracticeStreak(
            history: List<PracticeHistoryEntity>,
            today: LocalDate = LocalDate.now()
        ): Int {
            if (history.isEmpty()) return 0
            val completedDates = history.mapNotNull {
                runCatching { LocalDate.parse(it.completedDate) }.getOrNull()
            }.toSet()
            if (completedDates.isEmpty()) return 0
            var cursor = if (today in completedDates) today else today.minusDays(1)
            var streak = 0
            while (cursor in completedDates) {
                streak++
                cursor = cursor.minusDays(1)
            }
            return streak
        }

        internal suspend fun fetchRecentAcSolvedIdsFromBatches(
            fetchBatch: suspend (Long) -> List<KenkooooSubmissionDto>,
            nowEpochSeconds: Long = System.currentTimeMillis() / 1000L,
            maxPages: Int = 5
        ): Set<String> {
            val thirtyDaysAgo = (nowEpochSeconds - 30L * 24L * 3600L).coerceAtLeast(0L)
            val all = mutableListOf<KenkooooSubmissionDto>()
            var fromSecond = thirtyDaysAgo
            for (page in 0 until maxPages) {
                val batch = fetchBatch(fromSecond)
                if (batch.isEmpty()) break
                all.addAll(batch)
                if (batch.size < 500) break
                val maxEpoch = batch.maxOf { it.epochSecond }
                if (maxEpoch < fromSecond) break
                fromSecond = maxEpoch + 1L
            }
            return all
                .asSequence()
                .filter { it.result == "AC" }
                .map { "ac_${it.problemId}" }
                .toSet()
        }
    }

    private data class LadderCatalogBundle(
        val contests: List<CatalogContestEntity>,
        val problemsByContest: Map<String, List<CatalogProblemEntity>>,
        val solvedIds: Set<String>,
        val participatedContestIds: Set<String>
    )

    private data class StatusBundle(
        val verifyingIds: Set<String>,
        val recentlyVerifiedIds: Set<String>,
        val isGeneratingQueue: Boolean,
        val isAutoVerifying: Boolean,
        val isRefreshing: Boolean
    )

    class Factory(
        private val container: AppContainer,
        private val repository: IceRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PracticeTrainingViewModel(container, repository) as T
        }
    }
}

internal class ReactiveDateController(
    private val clockDateProvider: () -> LocalDate = { LocalDate.now() }
) {
    val currentDateFlow = MutableStateFlow(clockDateProvider().toString())

    val currentDate: String
        get() = currentDateFlow.value

    fun refresh(): Boolean {
        val liveDate = clockDateProvider().toString()
        return if (currentDateFlow.value != liveDate) {
            currentDateFlow.value = liveDate
            true
        } else {
            false
        }
    }
}
