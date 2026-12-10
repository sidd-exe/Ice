package com.savagetomato.ice.data.repository

import com.savagetomato.ice.data.local.AttemptedProblemDao
import com.savagetomato.ice.data.local.AttemptedProblemEntity
import com.savagetomato.ice.data.local.CatalogContestDao
import com.savagetomato.ice.data.local.CatalogContestEntity
import com.savagetomato.ice.data.local.CatalogProblemDao
import com.savagetomato.ice.data.local.CatalogProblemEntity
import com.savagetomato.ice.data.local.ContestDao
import com.savagetomato.ice.data.local.ContestEntity
import com.savagetomato.ice.data.local.ProblemDifficultyDao
import com.savagetomato.ice.data.local.ProblemDifficultyEntity
import com.savagetomato.ice.data.local.ProfileDao
import com.savagetomato.ice.data.local.ProfileEntity
import com.savagetomato.ice.data.local.RatingPointDao
import com.savagetomato.ice.data.local.RatingPointEntity
import com.savagetomato.ice.data.local.SettingsDataStore
import com.savagetomato.ice.data.local.SolvedProblemDao
import com.savagetomato.ice.data.local.SolvedProblemEntity
import com.savagetomato.ice.data.remote.AtCoderApi
import com.savagetomato.ice.data.remote.AtCoderContestScraper
import com.savagetomato.ice.data.remote.CodeforcesApi
import com.savagetomato.ice.data.remote.CodeforcesRegistrantsChecker
import com.savagetomato.ice.data.remote.CfSubmissionDto
import com.savagetomato.ice.data.remote.KenkooooApi
import com.savagetomato.ice.data.remote.KenkooooSubmissionDto
import com.savagetomato.ice.domain.util.runSuspendCatching
import com.savagetomato.ice.domain.model.AcCategory
import com.savagetomato.ice.domain.model.ActivityDay
import com.savagetomato.ice.domain.model.AutoSyncFrequency
import com.savagetomato.ice.domain.model.CfCategory
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.DashboardData
import com.savagetomato.ice.domain.model.LinkOpenMode
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PlatformProfile
import com.savagetomato.ice.domain.model.PracticeContestRow
import com.savagetomato.ice.domain.model.PracticeProblem
import com.savagetomato.ice.domain.model.ProblemStatus
import com.savagetomato.ice.domain.model.RatingPoint
import com.savagetomato.ice.domain.model.ReminderLeadTime
import com.savagetomato.ice.domain.model.SettingsBackupCodec
import com.savagetomato.ice.domain.model.SolvedProblem
import com.savagetomato.ice.domain.model.SyncMode
import com.savagetomato.ice.domain.model.ThemeMode
import com.savagetomato.ice.domain.model.ThemePalette
import com.savagetomato.ice.domain.model.TimeFormatPreference
import com.savagetomato.ice.domain.model.UserSettings
import com.savagetomato.ice.domain.model.classifyAtCoderCategory
import com.savagetomato.ice.domain.model.classifyCodeforcesCategory
import com.savagetomato.ice.domain.model.inferCodeforcesRatingRange
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import okhttp3.OkHttpClient
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap

class IceRepository(
    private val codeforcesApi: CodeforcesApi,
    private val atCoderApi: AtCoderApi,
    private val kenkooooApi: KenkooooApi,
    private val atCoderScraper: AtCoderContestScraper,
    private val okHttpClient: OkHttpClient,
    private val profileDao: ProfileDao,
    private val ratingPointDao: RatingPointDao,
    private val solvedProblemDao: SolvedProblemDao,
    private val contestDao: ContestDao,
    private val problemDifficultyDao: ProblemDifficultyDao,
    private val catalogContestDao: CatalogContestDao,
    private val catalogProblemDao: CatalogProblemDao,
    private val attemptedProblemDao: AttemptedProblemDao,
    private val settingsDataStore: SettingsDataStore,
    private val onContestsSynced: (suspend () -> Unit)? = null,
    private val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) {
    private val practiceContestsFlowCache = ConcurrentHashMap<Platform, Flow<List<PracticeContestRow>>>()
    companion object {
        private const val CACHE_TTL_MILLIS = 15L * 60L * 1000L
        private const val PROBLEM_MODELS_TTL_MILLIS = 24L * 60L * 60L * 1000L
        private const val PRACTICE_CATALOG_TTL_MILLIS = 24L * 60L * 60L * 1000L
        private const val ACTIVITY_DAYS_COUNT = 365

        fun extractCodeforcesParticipatedContestIds(submissions: List<CfSubmissionDto>): Set<String> {
            return submissions
                .asSequence()
                .filter { sub ->
                    val type = sub.author?.participantType
                    type == "CONTESTANT" || type == "OUT_OF_COMPETITION"
                }
                .mapNotNull { sub ->
                    (sub.problem.contestId ?: sub.contestId)?.toString()
                }
                .toSet()
        }
    }

    val settingsFlow: Flow<UserSettings> = settingsDataStore.settingsFlow
        .shareIn(
            scope = appScope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = 15_000L,
                replayExpirationMillis = Long.MAX_VALUE
            ),
            replay = 1
        )

    val dashboardDataFlow: Flow<DashboardData> = combine(
        settingsFlow,
        profileDao.observeAll(),
        ratingPointDao.observeAll(),
        solvedProblemDao.observeAll()
    ) { settings, profileEntities, ratingEntities, solvedEntities ->
        val profiles = profileEntities.map { it.toDomain() }
        val ratingHistory = ratingEntities.map { it.toDomain() }
        val solvedProblems = solvedEntities.map { it.toDomain() }

        DashboardData(
            cfHandle = settings.cfHandle,
            acHandle = settings.acHandle,
            cfProfile = profiles.find { it.platform == Platform.CODEFORCES },
            acProfile = profiles.find { it.platform == Platform.ATCODER },
            ratingHistory = ratingHistory,
            solvedProblems = solvedProblems,
            activityDays = computeActivityDays(solvedProblems, ratingHistory),
            lastSyncedMillis = settings.lastSyncedMillis
        )
    }
        .flowOn(Dispatchers.Default)
        .shareIn(
            scope = appScope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = 15_000L,
                replayExpirationMillis = Long.MAX_VALUE
            ),
            replay = 1
        )

    val upcomingContestsFlow: Flow<List<Contest>> = contestDao.observeAll().map { entities ->
        val nowSeconds = Instant.now().epochSecond
        entities.map { it.toDomain() }
            .filter { it.startTimeSeconds + it.durationSeconds > nowSeconds }
            .sortedBy { it.startTimeSeconds }
    }
        .flowOn(Dispatchers.Default)
        .shareIn(
            scope = appScope,
            started = SharingStarted.WhileSubscribed(
                stopTimeoutMillis = 15_000L,
                replayExpirationMillis = Long.MAX_VALUE
            ),
            replay = 1
        )

    suspend fun syncAll(force: Boolean = false): Result<Unit> {
        val settings = settingsDataStore.getSettings()
        val langVersion = settingsDataStore.getProblemsetLangVersion()
        val needsLangMigration = langVersion < SettingsDataStore.CURRENT_PROBLEMSET_LANG_VERSION
        val effectiveForce = force || needsLangMigration
        val now = System.currentTimeMillis()
        if (!effectiveForce && settings.lastSyncedMillis != null && (now - settings.lastSyncedMillis) < CACHE_TTL_MILLIS) {
            return Result.success(Unit)
        }

        return runSuspendCatching {
            var firstFailure: Throwable? = null
            var cfCatalogMigrated = true
            var acCatalogMigrated = true

            supervisorScope {
                val cfDeferred = async {
                    runSuspendCatching {
                        if (settings.cfHandle.isNotBlank()) {
                            syncCodeforcesUser(settings.cfHandle)
                        } else {
                            clearPlatformUser(Platform.CODEFORCES)
                        }
                    }
                }
                val acDeferred = async {
                    runSuspendCatching {
                        if (settings.acHandle.isNotBlank()) {
                            syncAtCoderUser(settings.acHandle)
                        } else {
                            clearPlatformUser(Platform.ATCODER)
                        }
                    }
                }
                val contestsDeferred = async {
                    syncContests(force = effectiveForce)
                }
                val cfCatalogDeferred = if (needsLangMigration && catalogProblemDao.countByPlatform(Platform.CODEFORCES.name) > 0) {
                    async { runSuspendCatching { syncCodeforcesPracticeCatalog() } }
                } else null
                val acCatalogDeferred = if (needsLangMigration && catalogProblemDao.countByPlatform(Platform.ATCODER.name) > 0) {
                    async { runSuspendCatching { syncAtCoderPracticeCatalog() } }
                } else null

                cfDeferred.await().onFailure { if (firstFailure == null) firstFailure = it }
                acDeferred.await().onFailure { if (firstFailure == null) firstFailure = it }
                contestsDeferred.await().onFailure { if (firstFailure == null) firstFailure = it }
                cfCatalogDeferred?.await()?.onFailure { cfCatalogMigrated = false }
                acCatalogDeferred?.await()?.onFailure { acCatalogMigrated = false }
            }

            if (needsLangMigration && cfCatalogMigrated && acCatalogMigrated) {
                settingsDataStore.setProblemsetLangVersion(SettingsDataStore.CURRENT_PROBLEMSET_LANG_VERSION)
            }
            if (firstFailure != null) {
                throw firstFailure!!
            }
            settingsDataStore.setLastSyncedMillis(System.currentTimeMillis())
        }
    }

    suspend fun syncContests(force: Boolean = false): Result<Unit> {
        val lastContestsSync = settingsDataStore.getContestsSyncedMillis()
        val now = System.currentTimeMillis()
        if (!force && lastContestsSync != null && (now - lastContestsSync) < CACHE_TTL_MILLIS) {
            return Result.success(Unit)
        }

        return runSuspendCatching {
            val existing = contestDao.getAll().map { it.toDomain() }
            val existingCfRegistered = existing
                .filter { it.platform == Platform.CODEFORCES }
                .associate { it.id to it.isRegistered }
            val settings = settingsDataStore.getSettings()

            supervisorScope {
                val cfResult = async {
                    runSuspendCatching { fetchCodeforcesUpcomingContests(existingCfRegistered) }
                }
                val acResult = async { runSuspendCatching { atCoderScraper.fetchUpcomingContests() } }

                val cfRes = cfResult.await()
                val acRes = acResult.await()

                if (cfRes.isFailure && acRes.isFailure) {
                    throw cfRes.exceptionOrNull() ?: acRes.exceptionOrNull()
                        ?: IllegalStateException("Failed to sync contests")
                }

                val cfContests = cfRes.getOrElse {
                    existing.filter { it.platform == Platform.CODEFORCES }
                }
                val acContests = acRes.getOrElse {
                    existing.filter { it.platform == Platform.ATCODER }
                }

                val merged = (cfContests + acContests)
                    .sortedBy { it.startTimeSeconds }
                    .map { ContestEntity.fromDomain(it) }

                contestDao.replacePreservingReminders(
                    contests = merged,
                    autoBellRegistered = settings.autoBellRegisteredContests
                )
                settingsDataStore.setContestsSyncedMillis(System.currentTimeMillis())
                onContestsSynced?.invoke()
            }
        }
    }

    suspend fun saveAndValidateHandles(cfHandle: String, acHandle: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val trimmedCf = cfHandle.trim()
            val trimmedAc = acHandle.trim()

            if (trimmedCf.isNotBlank()) {
                val cfValid = try {
                    val response = codeforcesApi.getUserInfo(trimmedCf)
                    response.status == "OK" && !response.result.isNullOrEmpty()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    false
                }
                if (!cfValid) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Codeforces handle \"$trimmedCf\" was not found.")
                    )
                }
            }

            if (trimmedAc.isNotBlank()) {
                val acValid = try {
                    atCoderApi.getUserHistory(trimmedAc)
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    try {
                        atCoderScraper.userExists(trimmedAc)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        false
                    }
                }
                if (!acValid) {
                    return@withContext Result.failure(
                        IllegalArgumentException("AtCoder handle \"$trimmedAc\" was not found.")
                    )
                }
            }

            settingsDataStore.setHandles(trimmedCf, trimmedAc)
            syncAll(force = true)
        }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        settingsDataStore.setThemeMode(themeMode)
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        settingsDataStore.setDynamicColor(enabled)
    }

    suspend fun setThemePalette(palette: ThemePalette) {
        settingsDataStore.setThemePalette(palette)
    }

    suspend fun setLiveNotificationsEnabled(enabled: Boolean) {
        settingsDataStore.setLiveNotificationsEnabled(enabled)
    }

    suspend fun setLiveUpdatesEnabled(enabled: Boolean) {
        settingsDataStore.setLiveUpdatesEnabled(enabled)
    }

    suspend fun setEligible24hReminderEnabled(enabled: Boolean) {
        settingsDataStore.setEligible24hReminderEnabled(enabled)
    }

    suspend fun setEligible30mReminderEnabled(enabled: Boolean) {
        settingsDataStore.setEligible30mReminderEnabled(enabled)
    }

    suspend fun setDailyDigestEnabled(enabled: Boolean) {
        settingsDataStore.setDailyDigestEnabled(enabled)
    }

    suspend fun setDailyDigestTime(hour: Int, minute: Int) {
        settingsDataStore.setDailyDigestTime(hour, minute)
    }

    suspend fun setContestStartedAlertEnabled(enabled: Boolean) {
        settingsDataStore.setContestStartedAlertEnabled(enabled)
    }

    suspend fun setAutoBellRegisteredContests(enabled: Boolean) {
        settingsDataStore.setAutoBellRegisteredContests(enabled)
    }

    suspend fun enableRemindersForRegisteredContests() {
        contestDao.enableRemindersForRegistered()
    }

    suspend fun getCachedContests(): List<Contest> =
        contestDao.getAll().map { it.toDomain() }

    suspend fun getCachedContestById(contestId: String): Contest? =
        contestDao.getAll().find { it.id == contestId }?.toDomain()

    suspend fun setHapticsEnabled(enabled: Boolean) {
        settingsDataStore.setHapticsEnabled(enabled)
    }

    suspend fun setBlurredNavBar(enabled: Boolean) {
        settingsDataStore.setBlurredNavBar(enabled)
    }

    suspend fun setRememberPracticeFilters(enabled: Boolean) {
        settingsDataStore.setRememberPracticeFilters(enabled)
    }

    suspend fun setCfCategoryOrder(order: List<CfCategory>) {
        settingsDataStore.setCfCategoryOrder(order)
    }

    suspend fun setAcCategoryOrder(order: List<AcCategory>) {
        settingsDataStore.setAcCategoryOrder(order)
    }

    suspend fun setSavedPracticeFilterJson(json: String?) {
        settingsDataStore.setSavedPracticeFilterJson(json)
    }

    suspend fun setSyncMode(syncMode: SyncMode) {
        settingsDataStore.setSyncMode(syncMode)
    }

    suspend fun setAutoSyncFrequency(frequency: AutoSyncFrequency) {
        settingsDataStore.setAutoSyncFrequency(frequency)
    }

    suspend fun setShowProblemDifficultyByDefault(enabled: Boolean) {
        settingsDataStore.setShowProblemDifficultyByDefault(enabled)
    }

    suspend fun setLinkOpenMode(mode: LinkOpenMode) {
        settingsDataStore.setLinkOpenMode(mode)
    }

    suspend fun setTimeFormatPreference(preference: TimeFormatPreference) {
        settingsDataStore.setTimeFormatPreference(preference)
    }

    suspend fun setSyncWifiOnly(wifiOnly: Boolean) {
        settingsDataStore.setSyncWifiOnly(wifiOnly)
    }

    suspend fun exportSettingsBackupJson(): String {
        val current = settingsDataStore.getSettings()
        return SettingsBackupCodec.encode(current)
    }

    suspend fun importSettingsBackupJson(rawJson: String): Result<UserSettings> {
        val parsed = SettingsBackupCodec.decode(rawJson)
        return parsed.mapCatching { backup ->
            settingsDataStore.restoreFromBackup(backup)
        }
    }

    suspend fun setReminderLeadTime(leadTime: ReminderLeadTime) {
        settingsDataStore.setReminderLeadTime(leadTime)
    }

    suspend fun setContestReminder(contestId: String, scheduled: Boolean) {
        contestDao.updateReminderScheduled(contestId, scheduled)
    }

    suspend fun clearCache() {
        profileDao.deleteAll()
        ratingPointDao.deleteAll()
        solvedProblemDao.deleteAll()
        attemptedProblemDao.deleteAll()
        contestDao.deleteAll()
        problemDifficultyDao.deleteAll()
        catalogContestDao.deleteAll()
        catalogProblemDao.deleteAll()
        settingsDataStore.setCfParticipatedContestIds(emptySet())
        settingsDataStore.setLastSyncedMillis(null)
        settingsDataStore.setContestsSyncedMillis(null)
        settingsDataStore.setProblemModelsSyncedMillis(null)
        settingsDataStore.setCfCatalogSyncedMillis(null)
        settingsDataStore.setAcCatalogSyncedMillis(null)
    }

    fun observePracticeContests(platform: Platform): Flow<List<PracticeContestRow>> =
        practiceContestsFlowCache.getOrPut(platform) {
            combine(
                catalogContestDao.observeByPlatform(platform.name),
                catalogProblemDao.observeByPlatform(platform.name),
                solvedProblemDao.observeAll(),
                attemptedProblemDao.observeByPlatform(platform.name)
            ) { contestEntities, problemEntities, solvedEntities, attemptedEntities ->
                val solvedIds = solvedEntities
                    .asSequence()
                    .filter { it.platform == platform.name }
                    .map { it.id }
                    .toHashSet()
                val attemptedIds = attemptedEntities
                    .asSequence()
                    .map { it.id }
                    .toHashSet()

                val problemsByContest = problemEntities.groupBy { it.contestId }
                contestEntities.mapNotNull { contest ->
                    val rawProblems = problemsByContest[contest.id].orEmpty()
                    if (rawProblems.isEmpty()) return@mapNotNull null

                    val problems = rawProblems
                        .sortedBy { it.problemIndex }
                        .map { entity ->
                            val status = when {
                                entity.id in solvedIds -> ProblemStatus.SOLVED
                                entity.id in attemptedIds -> ProblemStatus.ATTEMPTED
                                else -> ProblemStatus.UNSOLVED
                            }
                            PracticeProblem(
                                id = entity.id,
                                platform = platform,
                                contestId = entity.contestId,
                                rawContestId = entity.rawContestId,
                                problemIndex = entity.problemIndex,
                                title = entity.title,
                                rating = entity.rating,
                                tags = if (entity.tagsCsv.isBlank()) {
                                    emptyList()
                                } else {
                                    entity.tagsCsv.split(',').filter { it.isNotBlank() }
                                },
                                url = entity.url,
                                status = status
                            )
                        }

                    PracticeContestRow(
                        contestId = contest.id,
                        rawContestId = contest.rawContestId,
                        platform = platform,
                        title = contest.title,
                        startTimeSeconds = contest.startTimeSeconds,
                        category = contest.category,
                        problems = problems
                    )
                }
            }
                .flowOn(Dispatchers.Default)
                .shareIn(
                    scope = appScope,
                    started = SharingStarted.WhileSubscribed(
                        stopTimeoutMillis = 30_000L,
                        replayExpirationMillis = Long.MAX_VALUE
                    ),
                    replay = 1
                )
        }

    suspend fun syncPracticeCatalog(platform: Platform, force: Boolean = false): Result<Unit> =
        withContext(Dispatchers.IO) {
            runSuspendCatching {
                val now = System.currentTimeMillis()
                val needsLangMigration =
                    settingsDataStore.getProblemsetLangVersion() < SettingsDataStore.CURRENT_PROBLEMSET_LANG_VERSION
                val effectiveForce = force || needsLangMigration
                val lastSynced = when (platform) {
                    Platform.CODEFORCES -> settingsDataStore.getCfCatalogSyncedMillis()
                    Platform.ATCODER -> settingsDataStore.getAcCatalogSyncedMillis()
                }
                val hasCached = catalogContestDao.countByPlatform(platform.name) > 0 &&
                    catalogProblemDao.countByPlatform(platform.name) > 0
                if (!effectiveForce && hasCached && lastSynced != null && (now - lastSynced) < PRACTICE_CATALOG_TTL_MILLIS) {
                    return@runSuspendCatching
                }

                when (platform) {
                    Platform.CODEFORCES -> syncCodeforcesPracticeCatalog()
                    Platform.ATCODER -> syncAtCoderPracticeCatalog()
                }
                if (needsLangMigration) {
                    settingsDataStore.setProblemsetLangVersion(SettingsDataStore.CURRENT_PROBLEMSET_LANG_VERSION)
                }
            }
        }

    private suspend fun syncCodeforcesPracticeCatalog() = coroutineScope {
        val contestsDeferred = async { codeforcesApi.getContestList(gym = false) }
        val problemsDeferred = async { codeforcesApi.getProblemsetProblems() }

        val contestsResponse = contestsDeferred.await()
        val problemsResponse = problemsDeferred.await()

        if (contestsResponse.status != "OK" || contestsResponse.result == null) {
            throw IllegalStateException(contestsResponse.comment ?: "Failed to load Codeforces contests")
        }
        if (problemsResponse.status != "OK" || problemsResponse.result == null) {
            throw IllegalStateException(problemsResponse.comment ?: "Failed to load Codeforces problemset")
        }

        val finishedContests = contestsResponse.result
            .filter { it.phase == "FINISHED" }
            .associateBy { it.id }

        val contestEntities = finishedContests.values.map { dto ->
            CatalogContestEntity(
                id = "cf_${dto.id}",
                rawContestId = dto.id.toString(),
                platform = Platform.CODEFORCES.name,
                title = dto.name,
                startTimeSeconds = dto.startTimeSeconds ?: 0L,
                category = classifyCodeforcesCategory(dto.name).label
            )
        }

        val problemEntities = problemsResponse.result.problems
            .mapNotNull { dto ->
                val cid = dto.contestId ?: return@mapNotNull null
                if (cid !in finishedContests || dto.index.isBlank()) return@mapNotNull null
                CatalogProblemEntity(
                    id = "cf_${cid}_${dto.index}",
                    platform = Platform.CODEFORCES.name,
                    contestId = "cf_$cid",
                    rawContestId = cid.toString(),
                    problemIndex = dto.index,
                    title = dto.name.ifBlank { "$cid${dto.index}" },
                    rating = dto.rating,
                    tagsCsv = dto.tags.joinToString(","),
                    url = "https://codeforces.com/contest/$cid/problem/${dto.index}"
                )
            }

        catalogContestDao.replaceForPlatform(Platform.CODEFORCES.name, contestEntities)
        catalogProblemDao.replaceForPlatform(Platform.CODEFORCES.name, problemEntities)
        settingsDataStore.setCfCatalogSyncedMillis(System.currentTimeMillis())
    }

    private suspend fun syncAtCoderPracticeCatalog() = coroutineScope {
        val contestsDeferred = async { kenkooooApi.getContests() }
        val problemsDeferred = async { kenkooooApi.getMergedProblems() }
        val difficultyDeferred = async { getProblemDifficultyMap() }

        val contests = contestsDeferred.await()
        val mergedProblems = problemsDeferred.await()
        val difficultyMap = difficultyDeferred.await()

        val contestEntities = contests.map { dto ->
            CatalogContestEntity(
                id = "ac_${dto.id}",
                rawContestId = dto.id,
                platform = Platform.ATCODER.name,
                title = dto.title,
                startTimeSeconds = dto.startEpochSecond,
                category = classifyAtCoderCategory(dto.id, dto.rateChange, dto.title).label
            )
        }

        val validContestIds = contests.mapTo(HashSet()) { it.id }
        val problemEntities = mergedProblems
            .filter { it.contestId in validContestIds && it.id.isNotBlank() }
            .map { dto ->
                CatalogProblemEntity(
                    id = "ac_${dto.id}",
                    platform = Platform.ATCODER.name,
                    contestId = "ac_${dto.contestId}",
                    rawContestId = dto.contestId,
                    problemIndex = dto.problemIndex.ifBlank { "?" },
                    title = chooseEnglishAtCoderTitle(dto.title, dto.name, dto.id),
                    rating = difficultyMap[dto.id],
                    tagsCsv = "",
                    url = "https://atcoder.jp/contests/${dto.contestId}/tasks/${dto.id}?lang=en"
                )
            }

        catalogContestDao.replaceForPlatform(Platform.ATCODER.name, contestEntities)
        catalogProblemDao.replaceForPlatform(Platform.ATCODER.name, problemEntities)
        settingsDataStore.setAcCatalogSyncedMillis(System.currentTimeMillis())
    }

    private suspend fun clearPlatformUser(platform: Platform) {
        profileDao.deleteByPlatform(platform.name)
        ratingPointDao.deleteByPlatform(platform.name)
        solvedProblemDao.deleteByPlatform(platform.name)
        attemptedProblemDao.deleteByPlatform(platform.name)
        if (platform == Platform.CODEFORCES) {
            settingsDataStore.setCfParticipatedContestIds(emptySet())
        }
    }

    private suspend fun syncCodeforcesUser(handle: String) = coroutineScope {
        val infoDeferred = async { codeforcesApi.getUserInfo(handle) }
        val ratingDeferred = async { codeforcesApi.getUserRating(handle) }
        val statusDeferred = async { codeforcesApi.getUserStatus(handle, from = 1, count = 1000) }

        val infoResponse = infoDeferred.await()
        if (infoResponse.status != "OK" || infoResponse.result.isNullOrEmpty()) {
            throw IllegalStateException(infoResponse.comment ?: "Failed to load Codeforces user")
        }
        val user = infoResponse.result.first()

        val ratingResponse = ratingDeferred.await()
        val ratingPoints = if (ratingResponse.status == "OK" && ratingResponse.result != null) {
            ratingResponse.result.map { item ->
                RatingPoint(
                    platform = Platform.CODEFORCES,
                    contestId = item.contestId.toString(),
                    contestName = item.contestName,
                    timestampSeconds = item.ratingUpdateTimeSeconds,
                    newRating = item.newRating,
                    oldRating = item.oldRating,
                    rank = item.rank
                )
            }
        } else {
            emptyList()
        }

        val statusResponse = statusDeferred.await()
        val solvedProblems = if (statusResponse.status == "OK" && statusResponse.result != null) {
            statusResponse.result
                .asSequence()
                .filter { it.verdict == "OK" }
                .sortedBy { it.creationTimeSeconds }
                .distinctBy { "${it.problem.contestId ?: it.contestId ?: 0}_${it.problem.index}" }
                .map { sub ->
                    val cid = sub.problem.contestId ?: sub.contestId ?: 0
                    SolvedProblem(
                        id = "cf_${cid}_${sub.problem.index}",
                        platform = Platform.CODEFORCES,
                        problemName = sub.problem.name.ifBlank { "${cid}${sub.problem.index}" },
                        rating = sub.problem.rating,
                        solvedAtSeconds = sub.creationTimeSeconds
                    )
                }
                .toList()
        } else {
            emptyList()
        }

        val cfSolvedIds = solvedProblems.mapTo(HashSet()) { it.id }
        val cfAttemptedEntities = if (statusResponse.status == "OK" && statusResponse.result != null) {
            statusResponse.result
                .asSequence()
                .filter { it.verdict != "OK" }
                .mapNotNull { sub ->
                    val cid = sub.problem.contestId ?: sub.contestId ?: return@mapNotNull null
                    val id = "cf_${cid}_${sub.problem.index}"
                    if (id in cfSolvedIds) null else id
                }
                .distinct()
                .map { AttemptedProblemEntity(id = it, platform = Platform.CODEFORCES.name) }
                .toList()
        } else {
            emptyList()
        }

        val rawAvatar = user.titlePhoto ?: user.avatar
        val avatarUrl = rawAvatar?.let { url ->
            if (url.startsWith("//")) "https:$url" else url
        }

        val profile = PlatformProfile(
            platform = Platform.CODEFORCES,
            handle = user.handle,
            rating = user.rating,
            maxRating = user.maxRating,
            rank = user.rank,
            avatarUrl = avatarUrl,
            solvedCount = solvedProblems.size
        )

        profileDao.upsert(ProfileEntity.fromDomain(profile))
        ratingPointDao.replaceForPlatform(
            Platform.CODEFORCES.name,
            ratingPoints.map { RatingPointEntity.fromDomain(it) }
        )
        solvedProblemDao.replaceForPlatform(
            Platform.CODEFORCES.name,
            solvedProblems.map { SolvedProblemEntity.fromDomain(it) }
        )
        attemptedProblemDao.replaceForPlatform(
            Platform.CODEFORCES.name,
            cfAttemptedEntities
        )
        val participatedContestIds = if (statusResponse.status == "OK" && statusResponse.result != null) {
            extractCodeforcesParticipatedContestIds(statusResponse.result)
        } else {
            emptySet()
        }
        settingsDataStore.setCfParticipatedContestIds(participatedContestIds)
    }

    private suspend fun syncAtCoderUser(handle: String) = coroutineScope {
        val historyDeferred = async {
            runSuspendCatching { atCoderApi.getUserHistory(handle) }.getOrElse { emptyList() }
        }
        val difficultyMapDeferred = async { getProblemDifficultyMap() }
        val submissionsDeferred = async { fetchAllAtCoderSubmissions(handle) }

        val historyItems = historyDeferred.await()
        val difficultyMap = difficultyMapDeferred.await()
        val submissions = submissionsDeferred.await()

        val ratingPoints = historyItems
            .filter { it.isRated }
            .mapNotNull { item ->
                val timestamp = runCatching {
                    OffsetDateTime.parse(item.endTime).toEpochSecond()
                }.getOrNull() ?: return@mapNotNull null

                RatingPoint(
                    platform = Platform.ATCODER,
                    contestId = item.contestScreenName.substringBefore('.').ifBlank { item.contestName },
                    contestName = item.contestName,
                    timestampSeconds = timestamp,
                    newRating = item.newRating,
                    oldRating = item.oldRating,
                    rank = item.place
                )
            }
            .sortedBy { it.timestampSeconds }

        val solvedProblems = submissions
            .asSequence()
            .filter { it.result == "AC" }
            .sortedBy { it.epochSecond }
            .distinctBy { it.problemId }
            .map { sub ->
                SolvedProblem(
                    id = "ac_${sub.problemId}",
                    platform = Platform.ATCODER,
                    problemName = sub.problemId,
                    rating = difficultyMap[sub.problemId],
                    solvedAtSeconds = sub.epochSecond
                )
            }
            .toList()

        val currentRating = ratingPoints.lastOrNull()?.newRating
        val maxRating = ratingPoints.maxOfOrNull { it.newRating }
        val profile = PlatformProfile(
            platform = Platform.ATCODER,
            handle = handle,
            rating = currentRating,
            maxRating = maxRating,
            rank = currentRating?.let(::atCoderRankTitle),
            avatarUrl = null,
            solvedCount = solvedProblems.size
        )

        val acSolvedIds = solvedProblems.mapTo(HashSet()) { it.id }
        val acAttemptedEntities = submissions
            .asSequence()
            .filter { it.result != "AC" }
            .map { "ac_${it.problemId}" }
            .filter { it !in acSolvedIds }
            .distinct()
            .map { AttemptedProblemEntity(id = it, platform = Platform.ATCODER.name) }
            .toList()

        profileDao.upsert(ProfileEntity.fromDomain(profile))
        ratingPointDao.replaceForPlatform(
            Platform.ATCODER.name,
            ratingPoints.map { RatingPointEntity.fromDomain(it) }
        )
        solvedProblemDao.replaceForPlatform(
            Platform.ATCODER.name,
            solvedProblems.map { SolvedProblemEntity.fromDomain(it) }
        )
        attemptedProblemDao.replaceForPlatform(
            Platform.ATCODER.name,
            acAttemptedEntities
        )
    }

    private suspend fun fetchAllAtCoderSubmissions(handle: String): List<KenkooooSubmissionDto> {
        val all = mutableListOf<KenkooooSubmissionDto>()
        var fromSecond = 0L
        val maxPages = 20
        for (page in 0 until maxPages) {
            val batch = kenkooooApi.getUserSubmissions(user = handle, fromSecond = fromSecond)
            if (batch.isEmpty()) break
            all.addAll(batch)
            if (batch.size < 500) break
            val maxEpoch = batch.maxOf { it.epochSecond }
            if (maxEpoch < fromSecond) break
            fromSecond = maxEpoch + 1L
        }
        return all
    }

    private suspend fun getProblemDifficultyMap(): Map<String, Int?> {
        val lastSynced = settingsDataStore.getProblemModelsSyncedMillis()
        val now = System.currentTimeMillis()
        val cached = problemDifficultyDao.getAll()

        if (cached.isNotEmpty() && lastSynced != null && (now - lastSynced) < PROBLEM_MODELS_TTL_MILLIS) {
            return cached.associate { it.problemId to it.difficulty }
        }

        return runSuspendCatching {
            val models = kenkooooApi.getProblemModels()
            val entities = models.map { (problemId, model) ->
                ProblemDifficultyEntity(
                    problemId = problemId,
                    difficulty = model.difficulty
                )
            }
            problemDifficultyDao.replaceAll(entities)
            settingsDataStore.setProblemModelsSyncedMillis(System.currentTimeMillis())
            models.mapValues { it.value.difficulty }
        }.getOrElse {
            cached.associate { it.problemId to it.difficulty }
        }
    }

    private suspend fun fetchCodeforcesUpcomingContests(
        existingRegisteredById: Map<String, Boolean> = emptyMap()
    ): List<Contest> {
        val response = codeforcesApi.getContestList(gym = false)
        if (response.status != "OK" || response.result == null) {
            throw IllegalStateException(response.comment ?: "Failed to load Codeforces contests")
        }
        val cfHandle = settingsDataStore.getSettings().cfHandle.trim()
        val cachedRating = if (cfHandle.isNotBlank()) {
            profileDao.getByPlatform(Platform.CODEFORCES.name)?.rating
        } else {
            null
        }
        val upcomingDtos = response.result
            .filter { it.phase == "BEFORE" && it.startTimeSeconds != null }
            .sortedBy { it.startTimeSeconds }

        val registeredIds = if (cfHandle.isNotBlank() && upcomingDtos.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                upcomingDtos.take(8).map { dto ->
                    async {
                        val checked = CodeforcesRegistrantsChecker.isUserRegistered(
                            contestId = dto.id,
                            handle = cfHandle,
                            cachedRating = cachedRating,
                            okHttpClient = okHttpClient
                        )
                        val isReg = checked ?: (existingRegisteredById["cf_${dto.id}"] ?: false)
                        if (isReg) dto.id else null
                    }
                }.mapNotNull { it.await() }.toSet()
            }
        } else {
            emptySet()
        }

        return upcomingDtos.map { dto ->
            Contest(
                id = "cf_${dto.id}",
                platform = Platform.CODEFORCES,
                name = dto.name,
                startTimeSeconds = dto.startTimeSeconds!!,
                durationSeconds = dto.durationSeconds,
                registerUrl = "https://codeforces.com/contestRegistration/${dto.id}",
                ratedRange = inferCodeforcesRatingRange(dto.name).label,
                isReminderScheduled = false,
                isRegistered = dto.id in registeredIds
            )
        }
    }

    private fun computeActivityDays(
        solvedProblems: List<SolvedProblem>,
        ratingHistory: List<RatingPoint>
    ): List<ActivityDay> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startDate = today.minusDays((ACTIVITY_DAYS_COUNT - 1).toLong())

        val solvedByDay = solvedProblems.groupBy { problem ->
            Instant.ofEpochSecond(problem.solvedAtSeconds).atZone(zone).toLocalDate()
        }
        val contestDays = ratingHistory.map { point ->
            Instant.ofEpochSecond(point.timestampSeconds).atZone(zone).toLocalDate()
        }.toSet()

        return (0 until ACTIVITY_DAYS_COUNT).map { offset ->
            val date = startDate.plusDays(offset.toLong())
            val daySolved = solvedByDay[date].orEmpty()
            val participated = date in contestDays
            var weight = daySolved.sumOf { problem ->
                (1.0f + ((problem.rating ?: 800) / 800f)).toDouble()
            }.toFloat()
            if (participated) {
                weight += 3.0f
            }
            ActivityDay(
                date = date,
                solvedCount = daySolved.size,
                weightedScore = weight,
                participatedInContest = participated
            )
        }
    }

    private fun chooseEnglishAtCoderTitle(
        title: String,
        name: String,
        fallbackId: String
    ): String {
        val cleanTitle = title.trim()
        val cleanName = name.trim()
        val hasCjk = cleanTitle.any { ch ->
            ch in '\u3040'..'\u30FF' || ch in '\u4E00'..'\u9FFF'
        }
        val nameIsAscii = cleanName.isNotEmpty() && cleanName.all { it.code < 128 }
        return when {
            hasCjk && nameIsAscii -> cleanName
            cleanTitle.isNotEmpty() -> cleanTitle
            cleanName.isNotEmpty() -> cleanName
            else -> fallbackId
        }
    }

    private fun atCoderRankTitle(rating: Int): String = when {
        rating < 400 -> "Gray"
        rating < 800 -> "Brown"
        rating < 1200 -> "Green"
        rating < 1600 -> "Cyan"
        rating < 2000 -> "Blue"
        rating < 2400 -> "Yellow"
        rating < 2800 -> "Orange"
        else -> "Red"
    }
}
