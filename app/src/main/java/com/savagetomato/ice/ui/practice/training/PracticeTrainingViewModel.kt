package com.savagetomato.ice.ui.practice.training

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.savagetomato.ice.data.local.AttemptedProblemEntity
import com.savagetomato.ice.data.local.CatalogProblemEntity
import com.savagetomato.ice.data.local.PracticeHistoryEntity
import com.savagetomato.ice.data.local.PracticeQueueEntity
import com.savagetomato.ice.data.local.ProfileEntity
import com.savagetomato.ice.data.local.RevisitProblemEntity
import com.savagetomato.ice.data.local.SolvedProblemEntity
import com.savagetomato.ice.data.preferences.PracticeGeneratorPreferences
import com.savagetomato.ice.data.preferences.PracticePlatformScope
import com.savagetomato.ice.data.preferences.PracticeReminderPreferences
import com.savagetomato.ice.data.preferences.RevisitViewOptions
import com.savagetomato.ice.data.remote.KenkooooSubmissionDto
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.di.AppContainer
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PracticeProblem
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
    val activeRevisitProblemIds: Set<String> = emptySet(),
    val solvedProblemIds: Set<String> = emptySet(),
    val attemptedProblemIds: Set<String> = emptySet(),
    val historyItems: List<PracticeHistoryEntity> = emptyList(),
    val generatorPrefs: PracticeGeneratorPreferences = PracticeGeneratorPreferences(),
    val reminderPrefs: PracticeReminderPreferences = PracticeReminderPreferences(),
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
    private val attemptedProblemDao = container.database.attemptedProblemDao()
    private val profileDao = container.database.profileDao()
    private val settingsDataStore = container.settingsDataStore
    val savedRevisit = revisitProblemDao.observeAll()
    val revisitContests = catalogContestDao.observeAll()
    val showProblemset = settingsDataStore.showProblemsetFlow
    val revisitView = settingsDataStore.revisitViewFlow

    fun setShowProblemset(value: Boolean) {
        viewModelScope.launch { settingsDataStore.setShowProblemset(value) }
    }

    fun setRevisitView(options: RevisitViewOptions) {
        viewModelScope.launch { settingsDataStore.setRevisitView(options) }
    }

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

    private val statusBundleFlow = combine(
        verifyingIds,
        recentlyVerifiedIds,
        isGeneratingQueue,
        isAutoVerifying,
        isRefreshingFlow
    ) { verifying, recent, generating, autoVerifying, refreshing ->
        StatusBundle(verifying, recent, generating, autoVerifying, refreshing)
    }

    private val judgeCacheFlow = combine(
        solvedProblemDao.observeAll(),
        attemptedProblemDao.observeAll()
    ) { solved, attempted ->
        solved.mapTo(HashSet()) { it.id } to attempted.mapTo(HashSet()) { it.id }
    }

    val uiState: StateFlow<PracticeTrainingUiState> = combine(
        daoBundleFlow,
        judgeCacheFlow,
        settingsDataStore.settingsFlow,
        statusBundleFlow
    ) { daos, judgeCache, settings, status ->
        val cfProfile = daos.profiles.find { it.platform == Platform.CODEFORCES.name }
        val acProfile = daos.profiles.find { it.platform == Platform.ATCODER.name }

        PracticeTrainingUiState(
            todayDate = daos.todayDate,
            queueItems = daos.queue,
            activeRevisitProblemIds = daos.revisit.mapTo(HashSet()) { it.problemId },
            solvedProblemIds = judgeCache.first,
            attemptedProblemIds = judgeCache.second,
            historyItems = daos.history,
            generatorPrefs = settings.practiceGenerator,
            reminderPrefs = settings.practiceReminder,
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
                val settings = settingsDataStore.getSettings()
                val syncErrors = mutableListOf<String>()

                withContext(Dispatchers.IO) {
                    coroutineScope {
                        val userSyncDeferred = async {
                            repository.syncAll(force = true)
                        }
                        val needCfCatalog = settings.cfHandle.isNotBlank() ||
                            settings.practicePlatformScope != PracticePlatformScope.AC
                        val needAcCatalog = settings.acHandle.isNotBlank() ||
                            settings.practicePlatformScope != PracticePlatformScope.CF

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

                val verifiedCount = verifyAllQueuesAndRevisit(forceFullCheck = true)
                ensureTodayQueueGenerated()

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
        val prefs = settingsDataStore.getSettings().practiceGenerator
        val existing = practiceQueueDao.getByDate(liveDate)
        val plan = computeQueueResizePlan(existing = existing, targetCount = prefs.questionCount)
        if (plan.trimIds.isNotEmpty()) {
            practiceQueueDao.deleteByIds(plan.trimIds)
        }
        if (plan.appendCount > 0) {
            generateQueueProblems(replaceUnverified = false, overridePrefs = prefs)
        }
    }

    fun rerollUnsolved() {
        viewModelScope.launch {
            generateQueueProblems(replaceUnverified = true)
        }
    }

    fun applyGeneratorPreferencesAndReroll(
        newPrefs: PracticeGeneratorPreferences,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            settingsDataStore.setPracticeQuestionCount(newPrefs.questionCount)
            settingsDataStore.setPracticePlatformScope(newPrefs.platformScope)
            settingsDataStore.setPracticeDifficultyRange(newPrefs.minDifficulty, newPrefs.maxDifficulty)
            settingsDataStore.setPracticeAutoScaleToRating(newPrefs.autoScaleToRating)
            settingsDataStore.setPracticeSkipAttempted(newPrefs.skipAttempted)
            settingsDataStore.setPracticeIncludedTags(newPrefs.includedTags)
            settingsDataStore.setPracticeExcludedTags(newPrefs.excludedTags)
            generateQueueProblems(replaceUnverified = true, overridePrefs = newPrefs)
            _feedbackEvents.tryEmit(TrainingFeedbackEvent.InfoMessage("Practice queue updated with new filters"))
            onComplete()
        }
    }

    private suspend fun generateQueueProblems(
        replaceUnverified: Boolean,
        overridePrefs: PracticeGeneratorPreferences? = null,
    ) {
        if (isGeneratingQueue.value) return
        isGeneratingQueue.value = true
        try {
            val liveDate = syncCurrentDate()
            val prefs = overridePrefs ?: settingsDataStore.getSettings().practiceGenerator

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
        verifyProblemAgainstJudge(
            verifyingKey = item.id,
            platformName = item.platform,
            problemId = item.problemId,
            title = item.title,
            difficulty = item.difficulty,
        ) { liveDate, now ->
            practiceQueueDao.updateVerified(item.id, true, now)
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
        }
    }

    fun verifyOrToggleRevisit(item: RevisitProblemEntity) {
        if (item.mastered) {
            viewModelScope.launch {
                revisitProblemDao.updateMastered(item.problemId, false, System.currentTimeMillis())
                _feedbackEvents.emit(TrainingFeedbackEvent.InfoMessage("Moved back to To review"))
            }
            return
        }
        if (item.problemId in verifyingIds.value) return
        verifyProblemAgainstJudge(
            verifyingKey = item.problemId,
            platformName = item.platform,
            problemId = item.problemId,
            title = item.title,
            difficulty = item.difficulty,
        ) { liveDate, now ->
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
            _feedbackEvents.emit(TrainingFeedbackEvent.InfoMessage("Verified AC & marked mastered!"))
        }
    }

    private fun verifyProblemAgainstJudge(
        verifyingKey: String,
        platformName: String,
        problemId: String,
        title: String,
        difficulty: Int?,
        onSolved: suspend (liveDate: String, nowMillis: Long) -> Unit,
    ) {
        viewModelScope.launch {
            verifyingIds.update { it + verifyingKey }
            try {
                val settings = settingsDataStore.getSettings()
                val platform = Platform.valueOf(platformName)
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

                when (checkProblemStatusOnJudge(platform, handle, problemId, title, difficulty)) {
                    JudgeProblemStatus.SOLVED -> {
                        val liveDate = syncCurrentDate()
                        val now = System.currentTimeMillis()
                        onSolved(liveDate, now)
                    }
                    JudgeProblemStatus.ATTEMPTED -> {
                        _feedbackEvents.emit(
                            TrainingFeedbackEvent.VerifiedRejected(
                                "Tried earlier by @$handle (not AC yet) — solve it on the judge first!"
                            )
                        )
                    }
                    JudgeProblemStatus.UNTRIED -> {
                        _feedbackEvents.emit(
                            TrainingFeedbackEvent.VerifiedRejected(
                                "No submission found yet for @$handle — solve it on the judge first!"
                            )
                        )
                    }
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
                verifyingIds.update { it - verifyingKey }
            }
        }
    }

    suspend fun autoVerifyRecentSubmissions(force: Boolean = false) {
        verifyAllQueuesAndRevisit(forceFullCheck = force)
    }

    private suspend fun verifyAllQueuesAndRevisit(forceFullCheck: Boolean): Int {
        if (isAutoVerifying.value) return 0
        val unverifiedQueue = practiceQueueDao.getAllUnverified()
        val activeRevisit = revisitProblemDao.getPendingVerification()
        if (!forceFullCheck && unverifiedQueue.isEmpty() && activeRevisit.isEmpty()) {
            return 0
        }

        val settings = settingsDataStore.getSettings()
        val cfHandle = settings.cfHandle.trim()
        val acHandle = settings.acHandle.trim()
        val dbSolvedIds = solvedProblemDao.observeAll().first().mapTo(HashSet()) { it.id }

        val needsCf = cfHandle.isNotBlank() && (
            forceFullCheck ||
                unverifiedQueue.any { it.platform == Platform.CODEFORCES.name } ||
                activeRevisit.any { it.platform == Platform.CODEFORCES.name }
            )
        val needsAc = acHandle.isNotBlank() && (
            forceFullCheck ||
                unverifiedQueue.any { it.platform == Platform.ATCODER.name } ||
                activeRevisit.any { it.platform == Platform.ATCODER.name }
            )

        isAutoVerifying.value = true
        try {
            val liveResults = if (needsCf || needsAc) {
                withContext(Dispatchers.IO) {
                    coroutineScope {
                        val cfDeferred = if (needsCf) {
                            async {
                                runSuspendCatching { fetchRecentCfSubmissions(cfHandle, count = if (forceFullCheck) 200 else 100) }
                                    .getOrNull()
                            }
                        } else null
                        val acDeferred = if (needsAc) {
                            async {
                                runSuspendCatching { fetchRecentAcSubmissions(acHandle) }
                                    .getOrNull()
                            }
                        } else null

                        val cfSnap = cfDeferred?.await()
                        val acSnap = acDeferred?.await()
                        persistJudgeSnapshots(cfSnap, acSnap)
                        JudgeSubmissionsSnapshot(
                            solvedIds = buildSet {
                                cfSnap?.solvedIds?.let { addAll(it) }
                                acSnap?.solvedIds?.let { addAll(it) }
                            },
                            attemptedIds = buildSet {
                                cfSnap?.attemptedIds?.let { addAll(it) }
                                acSnap?.attemptedIds?.let { addAll(it) }
                            }
                        )
                    }
                }
            } else {
                JudgeSubmissionsSnapshot()
            }

            val solvedIds = buildSet(dbSolvedIds.size + liveResults.solvedIds.size) {
                addAll(dbSolvedIds)
                addAll(liveResults.solvedIds)
            }
            lastAutoVerifyElapsedMs = System.currentTimeMillis()
            if (solvedIds.isEmpty()) return 0

            val completedDate = syncCurrentDate()
            val now = System.currentTimeMillis()
            val result = PracticeQueueSelector.resolveQueueVerifications(
                unverifiedQueue = unverifiedQueue,
                activeRevisit = activeRevisit,
                solvedIds = solvedIds,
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

            result.masteredRevisitItems.forEach { item ->
                if (revisitProblemDao.markAutomaticallyMastered(item.problemId, now) == 0) return@forEach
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

    private suspend fun checkProblemStatusOnJudge(
        platform: Platform,
        handle: String,
        problemId: String,
        title: String,
        difficulty: Int?,
    ): JudgeProblemStatus = withContext(Dispatchers.IO) {
        val snapshot = when (platform) {
            Platform.CODEFORCES -> fetchRecentCfSubmissions(handle, count = 200)
            Platform.ATCODER -> fetchRecentAcSubmissions(handle)
        }
        if (platform == Platform.CODEFORCES) {
            persistJudgeSnapshots(cfSnap = snapshot, acSnap = null)
        } else {
            persistJudgeSnapshots(cfSnap = null, acSnap = snapshot)
        }
        val dbSolvedIds = solvedProblemDao.observeAll().first().mapTo(HashSet()) { it.id }
        val dbAttemptedIds = attemptedProblemDao.observeByPlatform(platform.name).first()
            .mapTo(HashSet()) { it.id }

        val status = evaluateJudgeProblemStatus(
            problemId = problemId,
            liveSnapshot = snapshot,
            dbSolvedIds = dbSolvedIds,
            dbAttemptedIds = dbAttemptedIds,
        )
        if (status == JudgeProblemStatus.SOLVED && problemId !in dbSolvedIds) {
            solvedProblemDao.insertAll(
                listOf(
                    SolvedProblemEntity(
                        id = problemId,
                        platform = platform.name,
                        problemName = title,
                        rating = difficulty,
                        solvedAtSeconds = System.currentTimeMillis() / 1000L,
                    )
                )
            )
        }
        status
    }

    private suspend fun persistJudgeSnapshots(
        cfSnap: JudgeSubmissionsSnapshot?,
        acSnap: JudgeSubmissionsSnapshot?,
    ) {
        val attemptsToInsert = buildList {
            cfSnap?.attemptedIds?.forEach { id ->
                add(AttemptedProblemEntity(id = id, platform = Platform.CODEFORCES.name))
            }
            acSnap?.attemptedIds?.forEach { id ->
                add(AttemptedProblemEntity(id = id, platform = Platform.ATCODER.name))
            }
        }
        if (attemptsToInsert.isNotEmpty()) {
            attemptedProblemDao.insertAll(attemptsToInsert)
        }
    }

    private suspend fun fetchRecentCfSubmissions(handle: String, count: Int = 100): JudgeSubmissionsSnapshot {
        val response = codeforcesApi.getUserStatus(handle = handle, from = 1, count = count)
        if (response.status != "OK" || response.result == null) {
            throw IllegalStateException(response.comment ?: "Codeforces API error")
        }
        val solved = hashSetOf<String>()
        val attempted = hashSetOf<String>()
        response.result.forEach { sub ->
            val cid = sub.problem.contestId ?: sub.contestId ?: return@forEach
            val id = "cf_${cid}_${sub.problem.index}"
            if (sub.verdict == "OK") {
                solved.add(id)
            } else if (!sub.verdict.isNullOrBlank()) {
                attempted.add(id)
            }
        }
        return JudgeSubmissionsSnapshot(solvedIds = solved, attemptedIds = attempted - solved)
    }

    private suspend fun fetchRecentAcSubmissions(handle: String): JudgeSubmissionsSnapshot =
        fetchRecentAcSubmissionsFromBatches(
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

    suspend fun removeRevisitForUndo(problemId: String): RevisitProblemEntity? =
        revisitProblemDao.removeForUndo(problemId)

    suspend fun restoreRevisit(item: RevisitProblemEntity) {
        revisitProblemDao.restoreIfMissing(item)
    }

    fun applyPracticeFilters(
        prefs: PracticeGeneratorPreferences,
        onApplied: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val normalized = prefs.copy(
                questionCount = prefs.questionCount.coerceIn(1, 10),
                minDifficulty = minOf(prefs.minDifficulty, prefs.maxDifficulty),
                maxDifficulty = maxOf(prefs.minDifficulty, prefs.maxDifficulty),
            )
            settingsDataStore.updatePracticeGeneratorPreferences(normalized)
            generateQueueProblems(replaceUnverified = true, overridePrefs = normalized)
            _feedbackEvents.emit(
                TrainingFeedbackEvent.InfoMessage(
                    "Filters applied — Practice updated (${normalized.questionCount} questions)"
                )
            )
            onApplied()
        }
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

    private data class DaoBundle(
        val todayDate: String,
        val queue: List<PracticeQueueEntity>,
        val revisit: List<RevisitProblemEntity>,
        val history: List<PracticeHistoryEntity>,
        val profiles: List<ProfileEntity>
    )

    enum class JudgeProblemStatus {
        SOLVED,
        ATTEMPTED,
        UNTRIED
    }

    data class JudgeSubmissionsSnapshot(
        val solvedIds: Set<String> = emptySet(),
        val attemptedIds: Set<String> = emptySet(),
    )

    data class QueueResizePlan(
        val trimIds: List<String>,
        val appendCount: Int,
    )

    companion object {
        internal fun computeQueueResizePlan(
            existing: List<PracticeQueueEntity>,
            targetCount: Int,
        ): QueueResizePlan {
            val target = targetCount.coerceIn(1, 10)
            return when {
                existing.size < target -> QueueResizePlan(
                    trimIds = emptyList(),
                    appendCount = target - existing.size,
                )
                existing.size > target -> {
                    val excess = existing.size - target
                    val removable = existing
                        .filter { !it.verified }
                        .sortedByDescending { it.orderIndex }
                        .take(excess)
                        .map { it.id }
                    QueueResizePlan(trimIds = removable, appendCount = 0)
                }
                else -> QueueResizePlan(trimIds = emptyList(), appendCount = 0)
            }
        }

        internal fun evaluateJudgeProblemStatus(
            problemId: String,
            liveSnapshot: JudgeSubmissionsSnapshot,
            dbSolvedIds: Set<String>,
            dbAttemptedIds: Set<String>,
        ): JudgeProblemStatus = when {
            problemId in liveSnapshot.solvedIds || problemId in dbSolvedIds -> JudgeProblemStatus.SOLVED
            problemId in liveSnapshot.attemptedIds || problemId in dbAttemptedIds -> JudgeProblemStatus.ATTEMPTED
            else -> JudgeProblemStatus.UNTRIED
        }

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

        internal suspend fun fetchRecentAcSubmissionsFromBatches(
            fetchBatch: suspend (Long) -> List<KenkooooSubmissionDto>,
            nowEpochSeconds: Long = System.currentTimeMillis() / 1000L,
            maxPages: Int = 5
        ): JudgeSubmissionsSnapshot {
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
            val solved = hashSetOf<String>()
            val attempted = hashSetOf<String>()
            all.forEach { sub ->
                val id = "ac_${sub.problemId}"
                if (sub.result == "AC") solved.add(id) else attempted.add(id)
            }
            return JudgeSubmissionsSnapshot(solvedIds = solved, attemptedIds = attempted - solved)
        }

        internal suspend fun fetchRecentAcSolvedIdsFromBatches(
            fetchBatch: suspend (Long) -> List<KenkooooSubmissionDto>,
            nowEpochSeconds: Long = System.currentTimeMillis() / 1000L,
            maxPages: Int = 5
        ): Set<String> = fetchRecentAcSubmissionsFromBatches(
            fetchBatch = fetchBatch,
            nowEpochSeconds = nowEpochSeconds,
            maxPages = maxPages
        ).solvedIds
    }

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
