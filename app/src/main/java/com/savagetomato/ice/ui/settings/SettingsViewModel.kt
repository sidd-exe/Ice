package com.savagetomato.ice.ui.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.savagetomato.ice.data.local.SettingsDataStore
import com.savagetomato.ice.data.preferences.AnimationFeel
import com.savagetomato.ice.data.preferences.HapticIntensity
import com.savagetomato.ice.data.preferences.PracticeReminderPreferences
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.AcCategory
import com.savagetomato.ice.domain.model.AutoSyncFrequency
import com.savagetomato.ice.domain.model.CfCategory
import com.savagetomato.ice.domain.model.LinkOpenMode
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.ReminderLeadTime
import com.savagetomato.ice.domain.model.SyncMode
import com.savagetomato.ice.domain.model.ThemeMode
import com.savagetomato.ice.domain.model.ThemePalette
import com.savagetomato.ice.domain.model.TimeFormatPreference
import com.savagetomato.ice.domain.util.runSuspendCatching
import com.savagetomato.ice.notification.AutoSyncScheduler
import com.savagetomato.ice.notification.ContestNotificationScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val cfHandleInput: String = "",
    val acHandleInput: String = "",
    val savedCfHandle: String = "",
    val savedAcHandle: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val themePalette: ThemePalette = ThemePalette.GLACIAL_ICE,
    val reminderLeadTime: ReminderLeadTime = ReminderLeadTime.THIRTY_MIN,
    val liveNotificationsEnabled: Boolean = true,
    val liveUpdatesEnabled: Boolean = true,
    val eligible24hReminderEnabled: Boolean = true,
    val eligible30mReminderEnabled: Boolean = true,
    val dailyDigestEnabled: Boolean = true,
    val dailyDigestHour: Int = 8,
    val dailyDigestMinute: Int = 0,
    val contestStartedAlertEnabled: Boolean = true,
    val autoBellRegisteredContests: Boolean = true,
    val practiceReminderEnabled: Boolean = true,
    val practiceReminderHour: Int = 19,
    val practiceReminderMinute: Int = 0,
    val practiceReminderDays: Set<Int> = PracticeReminderPreferences.DEFAULT_DAYS,
    val hapticsEnabled: Boolean = true,
    val hapticIntensity: HapticIntensity = HapticIntensity.STANDARD,
    val expressiveAnimationsEnabled: Boolean = true,
    val animationFeel: AnimationFeel = AnimationFeel.EXPRESSIVE,
    val blurredNavBar: Boolean = true,
    val rememberPracticeFilters: Boolean = false,
    val showProblemDifficultyByDefault: Boolean = true,
    val linkOpenMode: LinkOpenMode = LinkOpenMode.IN_APP_TAB,
    val timeFormatPreference: TimeFormatPreference = TimeFormatPreference.SYSTEM,
    val cfCategoryOrder: List<CfCategory> = CfCategory.entries,
    val acCategoryOrder: List<AcCategory> = AcCategory.entries,
    val syncMode: SyncMode = SyncMode.ON_APP_OPEN,
    val autoSyncFrequency: AutoSyncFrequency = AutoSyncFrequency.SIX_HOURS,
    val syncWifiOnly: Boolean = false,
    val lastSyncedMillis: Long? = null,
    val isSavingHandles: Boolean = false,
    val isSyncing: Boolean = false,
    val editingPlatform: Platform? = null,
    val modalHandleInput: String = "",
    val modalError: String? = null,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

class SettingsViewModel(
    private val repository: IceRepository,
    private val notificationScheduler: ContestNotificationScheduler? = null,
    private val autoSyncScheduler: AutoSyncScheduler? = null,
    private val settingsDataStore: SettingsDataStore? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var isCfDirty = false
    private var isAcDirty = false
    private var validationJob: Job? = null

    init {
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                _uiState.update { current ->
                    current.copy(
                        cfHandleInput = if (isCfDirty) current.cfHandleInput else settings.cfHandle,
                        acHandleInput = if (isAcDirty) current.acHandleInput else settings.acHandle,
                        savedCfHandle = settings.cfHandle,
                        savedAcHandle = settings.acHandle,
                        themeMode = settings.themeMode,
                        dynamicColor = settings.dynamicColor,
                        themePalette = settings.themePalette,
                        reminderLeadTime = settings.reminderLeadTime,
                        liveNotificationsEnabled = settings.liveNotificationsEnabled,
                        liveUpdatesEnabled = settings.liveUpdatesEnabled,
                        eligible24hReminderEnabled = settings.eligible24hReminderEnabled,
                        eligible30mReminderEnabled = settings.eligible30mReminderEnabled,
                        dailyDigestEnabled = settings.dailyDigestEnabled,
                        dailyDigestHour = settings.dailyDigestHour,
                        dailyDigestMinute = settings.dailyDigestMinute,
                        contestStartedAlertEnabled = settings.contestStartedAlertEnabled,
                        autoBellRegisteredContests = settings.autoBellRegisteredContests,
                        practiceReminderEnabled = settings.practiceReminderEnabled,
                        practiceReminderHour = settings.practiceReminderHour,
                        practiceReminderMinute = settings.practiceReminderMinute,
                        practiceReminderDays = settings.practiceReminderDays,
                        hapticsEnabled = settings.hapticsEnabled,
                        hapticIntensity = settings.hapticIntensity,
                        expressiveAnimationsEnabled = settings.expressiveAnimationsEnabled,
                        animationFeel = settings.animationFeel,
                        blurredNavBar = settings.blurredNavBar,
                        rememberPracticeFilters = settings.rememberPracticeFilters,
                        showProblemDifficultyByDefault = settings.showProblemDifficultyByDefault,
                        linkOpenMode = settings.linkOpenMode,
                        timeFormatPreference = settings.timeFormatPreference,
                        cfCategoryOrder = settings.cfCategoryOrder,
                        acCategoryOrder = settings.acCategoryOrder,
                        syncMode = settings.syncMode,
                        autoSyncFrequency = settings.autoSyncFrequency,
                        syncWifiOnly = settings.syncWifiOnly,
                        lastSyncedMillis = settings.lastSyncedMillis
                    )
                }
            }
        }
    }

    fun onCfHandleChange(value: String) {
        isCfDirty = true
        _uiState.update { it.copy(cfHandleInput = value) }
    }

    fun onAcHandleChange(value: String) {
        isAcDirty = true
        _uiState.update { it.copy(acHandleInput = value) }
    }

    fun openHandleModal(platform: Platform) {
        val current = _uiState.value
        val existing = when (platform) {
            Platform.CODEFORCES -> current.savedCfHandle
            Platform.ATCODER -> current.savedAcHandle
        }
        _uiState.update {
            it.copy(
                editingPlatform = platform,
                modalHandleInput = existing,
                modalError = null
            )
        }
    }

    fun onModalHandleChange(value: String) {
        _uiState.update { it.copy(modalHandleInput = value, modalError = null) }
    }

    fun dismissHandleModal() {
        validationJob?.cancel()
        validationJob = null
        _uiState.update {
            it.copy(
                isSavingHandles = false,
                editingPlatform = null,
                modalHandleInput = "",
                modalError = null
            )
        }
    }

    fun saveModalHandle() {
        val current = _uiState.value
        val platform = current.editingPlatform ?: return
        if (current.isSavingHandles || current.isSyncing) return

        val trimmed = current.modalHandleInput.trim()
        val newCf = if (platform == Platform.CODEFORCES) trimmed else current.savedCfHandle
        val newAc = if (platform == Platform.ATCODER) trimmed else current.savedAcHandle
        val platformLabel = if (platform == Platform.CODEFORCES) "Codeforces" else "AtCoder"

        validationJob?.cancel()
        validationJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSavingHandles = true,
                    modalError = null,
                    statusMessage = null,
                    isError = false
                )
            }

            try {
                val result = repository.saveAndValidateHandles(newCf, newAc)
                result.fold(
                    onSuccess = {
                        val message = if (trimmed.isBlank()) {
                            "$platformLabel handle cleared."
                        } else {
                            "$platformLabel handle saved and synced."
                        }
                        _uiState.update {
                            it.copy(
                                isSavingHandles = false,
                                editingPlatform = null,
                                modalHandleInput = "",
                                modalError = null,
                                statusMessage = message,
                                isError = false
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        _uiState.update {
                            it.copy(
                                isSavingHandles = false,
                                modalError = error.message ?: "Failed to validate $platformLabel handle."
                            )
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } finally {
                validationJob = null
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.setDynamicColor(enabled) }
    }

    fun setThemePalette(palette: ThemePalette) {
        viewModelScope.launch { repository.setThemePalette(palette) }
    }

    fun setReminderLeadTime(leadTime: ReminderLeadTime) {
        viewModelScope.launch {
            repository.setReminderLeadTime(leadTime)
            notificationScheduler?.rescheduleAll()
        }
    }

    fun setLiveNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setLiveNotificationsEnabled(enabled)
            notificationScheduler?.rescheduleAll()
        }
    }

    fun setLiveUpdatesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setLiveUpdatesEnabled(enabled)
            notificationScheduler?.rescheduleAll()
        }
    }

    fun setEligible24hReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setEligible24hReminderEnabled(enabled)
            notificationScheduler?.rescheduleAll()
        }
    }

    fun setEligible30mReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setEligible30mReminderEnabled(enabled)
            notificationScheduler?.rescheduleAll()
        }
    }

    fun setDailyDigestEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDailyDigestEnabled(enabled)
            notificationScheduler?.rescheduleAll()
        }
    }

    fun setDailyDigestTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.setDailyDigestTime(hour, minute)
            notificationScheduler?.rescheduleAll()
        }
    }

    fun setContestStartedAlertEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setContestStartedAlertEnabled(enabled)
            notificationScheduler?.rescheduleAll()
        }
    }

    fun setAutoBellRegisteredContests(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoBellRegisteredContests(enabled)
            if (enabled) {
                repository.enableRemindersForRegisteredContests()
            }
            notificationScheduler?.rescheduleAll()
        }
    }

    fun rescheduleNotifications() {
        viewModelScope.launch {
            notificationScheduler?.rescheduleAll()
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHapticsEnabled(enabled) }
    }

    fun setHapticIntensity(intensity: HapticIntensity) {
        viewModelScope.launch { settingsDataStore?.setHapticIntensity(intensity) }
    }

    fun setExpressiveAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore?.setExpressiveAnimationsEnabled(enabled) }
    }

    fun setAnimationFeel(feel: AnimationFeel) {
        viewModelScope.launch { settingsDataStore?.setAnimationFeel(feel) }
    }

    fun setBlurredNavBar(enabled: Boolean) {
        viewModelScope.launch { repository.setBlurredNavBar(enabled) }
    }

    fun setRememberPracticeFilters(enabled: Boolean) {
        viewModelScope.launch { repository.setRememberPracticeFilters(enabled) }
    }

    fun setShowProblemDifficultyByDefault(enabled: Boolean) {
        viewModelScope.launch { repository.setShowProblemDifficultyByDefault(enabled) }
    }

    fun setLinkOpenMode(mode: LinkOpenMode) {
        viewModelScope.launch { repository.setLinkOpenMode(mode) }
    }

    fun setTimeFormatPreference(preference: TimeFormatPreference) {
        viewModelScope.launch { repository.setTimeFormatPreference(preference) }
    }

    fun setCfCategoryOrder(order: List<CfCategory>) {
        viewModelScope.launch { repository.setCfCategoryOrder(order) }
    }

    fun setAcCategoryOrder(order: List<AcCategory>) {
        viewModelScope.launch { repository.setAcCategoryOrder(order) }
    }

    fun resetCategoryOrders() {
        viewModelScope.launch {
            repository.setCfCategoryOrder(CfCategory.entries)
            repository.setAcCategoryOrder(AcCategory.entries)
        }
    }

    fun setSyncMode(syncMode: SyncMode) {
        viewModelScope.launch {
            repository.setSyncMode(syncMode)
            autoSyncScheduler?.updateSchedule(
                syncMode = syncMode,
                frequency = _uiState.value.autoSyncFrequency,
                wifiOnly = _uiState.value.syncWifiOnly
            )
        }
    }

    fun setAutoSyncFrequency(frequency: AutoSyncFrequency) {
        viewModelScope.launch {
            repository.setAutoSyncFrequency(frequency)
            autoSyncScheduler?.updateSchedule(
                syncMode = _uiState.value.syncMode,
                frequency = frequency,
                wifiOnly = _uiState.value.syncWifiOnly
            )
        }
    }

    fun setSyncWifiOnly(wifiOnly: Boolean) {
        viewModelScope.launch {
            repository.setSyncWifiOnly(wifiOnly)
            autoSyncScheduler?.updateSchedule(
                syncMode = _uiState.value.syncMode,
                frequency = _uiState.value.autoSyncFrequency,
                wifiOnly = wifiOnly
            )
        }
    }

    fun setPracticeReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore?.setPracticeReminderEnabled(enabled)
            notificationScheduler?.reschedulePracticeReminder()
        }
    }

    fun setPracticeReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsDataStore?.setPracticeReminderTime(hour, minute)
            notificationScheduler?.reschedulePracticeReminder()
        }
    }

    fun setPracticeReminderDays(days: Set<Int>) {
        viewModelScope.launch {
            settingsDataStore?.setPracticeReminderDays(days)
            notificationScheduler?.reschedulePracticeReminder()
        }
    }

    fun exportBackupToUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            runSuspendCatching {
                val json = repository.exportSettingsBackupJson()
                withContext(Dispatchers.IO) {
                    val stream = contentResolver.openOutputStream(uri)
                        ?: error("Unable to open destination file.")
                    stream.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    }
                }
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        statusMessage = "Settings backup exported.",
                        isError = false
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        statusMessage = error.message ?: "Failed to export settings backup.",
                        isError = true
                    )
                }
            }
        }
    }

    fun importBackupFromUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            val result = runSuspendCatching {
                val raw = withContext(Dispatchers.IO) {
                    val stream = contentResolver.openInputStream(uri)
                        ?: error("Unable to read selected file.")
                    stream.use { it.bufferedReader(Charsets.UTF_8).readText() }
                }
                repository.importSettingsBackupJson(raw).getOrThrow()
            }
            result.fold(
                onSuccess = { restored ->
                    isCfDirty = false
                    isAcDirty = false
                    notificationScheduler?.rescheduleAll()
                    autoSyncScheduler?.updateSchedule(
                        syncMode = restored.syncMode,
                        frequency = restored.autoSyncFrequency,
                        wifiOnly = restored.syncWifiOnly
                    )
                    _uiState.update {
                        it.copy(
                            statusMessage = "Settings restored from backup.",
                            isError = false
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            statusMessage = error.message ?: "Invalid or unreadable backup file.",
                            isError = true
                        )
                    }
                }
            )
        }
    }

    fun syncNow() {
        val current = _uiState.value
        if (current.isSyncing || current.isSavingHandles) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSyncing = true,
                    statusMessage = null,
                    isError = false
                )
            }

            val result = repository.syncAll(force = true)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            statusMessage = "All data synced successfully.",
                            isError = false
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            statusMessage = error.message ?: "Sync failed. Please check your connection.",
                            isError = true
                        )
                    }
                }
            )
        }
    }

    fun clearCache() {
        val current = _uiState.value
        if (current.isSyncing || current.isSavingHandles) return

        viewModelScope.launch {
            repository.clearCache()
            _uiState.update {
                it.copy(
                    statusMessage = "Local cache cleared.",
                    isError = false
                )
            }
        }
    }

    fun dismissStatus() {
        _uiState.update { it.copy(statusMessage = null, isError = false) }
    }

    class Factory(
        private val repository: IceRepository,
        private val notificationScheduler: ContestNotificationScheduler? = null,
        private val autoSyncScheduler: AutoSyncScheduler? = null,
        private val settingsDataStore: SettingsDataStore? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                repository = repository,
                notificationScheduler = notificationScheduler,
                autoSyncScheduler = autoSyncScheduler,
                settingsDataStore = settingsDataStore
            ) as T
        }
    }
}
