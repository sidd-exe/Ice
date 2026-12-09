package com.savagetomato.ice.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SettingsBackup(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val cfHandle: String = "",
    val acHandle: String = "",
    val themeMode: String = ThemeMode.SYSTEM.name,
    val dynamicColor: Boolean = false,
    val themePalette: String = ThemePalette.GLACIAL_ICE.name,
    val reminderLeadMinutes: Long = ReminderLeadTime.THIRTY_MIN.minutes,
    val liveNotificationsEnabled: Boolean = true,
    val liveUpdatesEnabled: Boolean = true,
    val eligible24hReminderEnabled: Boolean = true,
    val eligible30mReminderEnabled: Boolean = true,
    val dailyDigestEnabled: Boolean = true,
    val dailyDigestHour: Int = 8,
    val dailyDigestMinute: Int = 0,
    val contestStartedAlertEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val blurredNavBar: Boolean = true,
    val rememberPracticeFilters: Boolean = false,
    val showProblemDifficultyByDefault: Boolean = true,
    val linkOpenMode: String = LinkOpenMode.IN_APP_TAB.name,
    val timeFormatPreference: String = TimeFormatPreference.SYSTEM.name,
    val cfCategoryOrder: List<String> = CfCategory.entries.map { it.name },
    val acCategoryOrder: List<String> = AcCategory.entries.map { it.name },
    val savedPracticeFilterJson: String? = null,
    val syncMode: String = SyncMode.ON_APP_OPEN.name,
    val autoSyncFrequencyHours: Long = AutoSyncFrequency.SIX_HOURS.hours,
    val syncWifiOnly: Boolean = false
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1

        fun fromUserSettings(settings: UserSettings): SettingsBackup = SettingsBackup(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            cfHandle = settings.cfHandle,
            acHandle = settings.acHandle,
            themeMode = settings.themeMode.name,
            dynamicColor = settings.dynamicColor,
            themePalette = settings.themePalette.name,
            reminderLeadMinutes = settings.reminderLeadTime.minutes,
            liveNotificationsEnabled = settings.liveNotificationsEnabled,
            liveUpdatesEnabled = settings.liveUpdatesEnabled,
            eligible24hReminderEnabled = settings.eligible24hReminderEnabled,
            eligible30mReminderEnabled = settings.eligible30mReminderEnabled,
            dailyDigestEnabled = settings.dailyDigestEnabled,
            dailyDigestHour = settings.dailyDigestHour,
            dailyDigestMinute = settings.dailyDigestMinute,
            contestStartedAlertEnabled = settings.contestStartedAlertEnabled,
            hapticsEnabled = settings.hapticsEnabled,
            blurredNavBar = settings.blurredNavBar,
            rememberPracticeFilters = settings.rememberPracticeFilters,
            showProblemDifficultyByDefault = settings.showProblemDifficultyByDefault,
            linkOpenMode = settings.linkOpenMode.name,
            timeFormatPreference = settings.timeFormatPreference.name,
            cfCategoryOrder = settings.cfCategoryOrder.map { it.name },
            acCategoryOrder = settings.acCategoryOrder.map { it.name },
            savedPracticeFilterJson = settings.savedPracticeFilterJson,
            syncMode = settings.syncMode.name,
            autoSyncFrequencyHours = settings.autoSyncFrequency.hours,
            syncWifiOnly = settings.syncWifiOnly
        )
    }

    fun toUserSettings(existingLastSyncedMillis: Long? = null): UserSettings {
        val parsedThemeMode = runCatching { ThemeMode.valueOf(themeMode) }.getOrDefault(ThemeMode.SYSTEM)
        val parsedCfOrder = cfCategoryOrder
            .mapNotNull { name -> runCatching { CfCategory.valueOf(name) }.getOrNull() }
            .distinct()
            .let { parsed -> parsed + CfCategory.entries.filter { it !in parsed } }
        val parsedAcOrder = acCategoryOrder
            .mapNotNull { name -> runCatching { AcCategory.valueOf(name) }.getOrNull() }
            .distinct()
            .let { parsed -> parsed + AcCategory.entries.filter { it !in parsed } }

        return UserSettings(
            cfHandle = cfHandle.trim(),
            acHandle = acHandle.trim(),
            themeMode = parsedThemeMode,
            dynamicColor = dynamicColor,
            themePalette = ThemePalette.fromName(themePalette),
            reminderLeadTime = ReminderLeadTime.fromMinutes(reminderLeadMinutes),
            liveNotificationsEnabled = liveNotificationsEnabled,
            liveUpdatesEnabled = liveUpdatesEnabled,
            eligible24hReminderEnabled = eligible24hReminderEnabled,
            eligible30mReminderEnabled = eligible30mReminderEnabled,
            dailyDigestEnabled = dailyDigestEnabled,
            dailyDigestHour = dailyDigestHour.coerceIn(0, 23),
            dailyDigestMinute = dailyDigestMinute.coerceIn(0, 59),
            contestStartedAlertEnabled = contestStartedAlertEnabled,
            hapticsEnabled = hapticsEnabled,
            blurredNavBar = blurredNavBar,
            rememberPracticeFilters = rememberPracticeFilters,
            showProblemDifficultyByDefault = showProblemDifficultyByDefault,
            linkOpenMode = LinkOpenMode.fromName(linkOpenMode),
            timeFormatPreference = TimeFormatPreference.fromName(timeFormatPreference),
            cfCategoryOrder = parsedCfOrder,
            acCategoryOrder = parsedAcOrder,
            savedPracticeFilterJson = if (rememberPracticeFilters) savedPracticeFilterJson else null,
            syncMode = SyncMode.fromName(syncMode),
            autoSyncFrequency = AutoSyncFrequency.fromHours(autoSyncFrequencyHours),
            syncWifiOnly = syncWifiOnly,
            lastSyncedMillis = existingLastSyncedMillis
        )
    }
}

object SettingsBackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(settings: UserSettings): String =
        json.encodeToString(SettingsBackup.fromUserSettings(settings))

    fun decode(rawJson: String): Result<SettingsBackup> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.startsWith("{")) { "Backup file is not a valid JSON object." }
        val parsed = json.decodeFromString<SettingsBackup>(trimmed)
        require(parsed.schemaVersion >= 1) { "Unsupported backup schema version." }
        parsed
    }
}
