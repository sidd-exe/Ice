package com.savagetomato.ice.domain.model

import com.savagetomato.ice.data.preferences.AnimationFeel
import com.savagetomato.ice.data.preferences.ContestCategoryCursor
import com.savagetomato.ice.data.preferences.ContestLadderCategory
import com.savagetomato.ice.data.preferences.HapticIntensity
import com.savagetomato.ice.data.preferences.PartiallySolvedContestPolicy
import com.savagetomato.ice.data.preferences.ParticipatedContestPolicy
import com.savagetomato.ice.data.preferences.PracticePlatformScope
import com.savagetomato.ice.data.preferences.PracticeReminderPreferences
import com.savagetomato.ice.data.preferences.PracticeSourceMode
import com.savagetomato.ice.data.preferences.RevisitOrder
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
    val autoBellRegisteredContests: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val hapticIntensity: String = HapticIntensity.STANDARD.name,
    val expressiveAnimationsEnabled: Boolean = true,
    val animationFeel: String = AnimationFeel.EXPRESSIVE.name,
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
    val syncWifiOnly: Boolean = false,
    // Practice Generator (Smart Mix)
    val practiceQuestionCount: Int = 3,
    val practicePlatformScope: String = PracticePlatformScope.BOTH.name,
    val practiceMinDifficulty: Int = 800,
    val practiceMaxDifficulty: Int = 1800,
    val practiceAutoScaleToRating: Boolean = true,
    val practiceSkipAttempted: Boolean = false,
    val practiceIncludedTags: List<String> = emptyList(),
    val practiceExcludedTags: List<String> = emptyList(),
    // Revisit Deck
    val showRevisitSection: Boolean = true,
    val revisitCount: Int = 3,
    val revisitMinDifficulty: Int = 800,
    val revisitMaxDifficulty: Int = 2400,
    val revisitOrder: String = RevisitOrder.OLDEST.name,
    // Type 6 Practice Reminder
    val practiceReminderEnabled: Boolean = true,
    val practiceReminderHour: Int = 19,
    val practiceReminderMinute: Int = 0,
    val practiceReminderDays: List<Int> = PracticeReminderPreferences.DEFAULT_DAYS.sorted(),
    // Contest Ladder
    val practiceSourceMode: String = PracticeSourceMode.CONTEST_ORDER.name,
    val hasCompletedContestPracticeSetup: Boolean = false,
    val contestLadderCategories: List<String> = emptyList(),
    val activeContestLadderCategory: String? = null,
    val contestCategoryCursors: Map<String, ContestCategoryCursor> = emptyMap(),
    val participatedContestPolicy: String = ParticipatedContestPolicy.UNSOLVED_ONLY.name,
    val partiallySolvedContestPolicy: String = PartiallySolvedContestPolicy.UNSOLVED_ONLY.name,
    val hideSolvedInContestLadder: Boolean = true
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
            autoBellRegisteredContests = settings.autoBellRegisteredContests,
            hapticsEnabled = settings.hapticsEnabled,
            hapticIntensity = settings.hapticIntensity.name,
            expressiveAnimationsEnabled = settings.expressiveAnimationsEnabled,
            animationFeel = settings.animationFeel.name,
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
            syncWifiOnly = settings.syncWifiOnly,
            practiceQuestionCount = settings.practiceQuestionCount,
            practicePlatformScope = settings.practicePlatformScope.name,
            practiceMinDifficulty = settings.practiceMinDifficulty,
            practiceMaxDifficulty = settings.practiceMaxDifficulty,
            practiceAutoScaleToRating = settings.practiceAutoScaleToRating,
            practiceSkipAttempted = settings.practiceSkipAttempted,
            practiceIncludedTags = settings.practiceIncludedTags.sorted(),
            practiceExcludedTags = settings.practiceExcludedTags.sorted(),
            showRevisitSection = settings.showRevisitSection,
            revisitCount = settings.revisitCount,
            revisitMinDifficulty = settings.revisitMinDifficulty,
            revisitMaxDifficulty = settings.revisitMaxDifficulty,
            revisitOrder = settings.revisitOrder.name,
            practiceReminderEnabled = settings.practiceReminderEnabled,
            practiceReminderHour = settings.practiceReminderHour,
            practiceReminderMinute = settings.practiceReminderMinute,
            practiceReminderDays = settings.practiceReminderDays.sorted(),
            practiceSourceMode = settings.practiceSourceMode.name,
            hasCompletedContestPracticeSetup = settings.hasCompletedContestPracticeSetup,
            contestLadderCategories = settings.contestLadderCategories.map { it.name },
            activeContestLadderCategory = settings.activeContestLadderCategory?.name,
            contestCategoryCursors = settings.contestCategoryCursors.entries.associate { (cat, cursor) ->
                cat.name to cursor
            },
            participatedContestPolicy = settings.participatedContestPolicy.name,
            partiallySolvedContestPolicy = settings.partiallySolvedContestPolicy.name,
            hideSolvedInContestLadder = settings.hideSolvedInContestLadder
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
        val parsedLadderCategories = contestLadderCategories
            .mapNotNull { ContestLadderCategory.fromName(it) }
            .toSet()
        val parsedActiveLadder = ContestLadderCategory.fromName(activeContestLadderCategory)
            ?.takeIf { parsedLadderCategories.isEmpty() || it in parsedLadderCategories }
            ?: parsedLadderCategories.firstOrNull()
        val parsedCursors = contestCategoryCursors.entries.mapNotNull { (key, value) ->
            ContestLadderCategory.fromName(key)?.let { it to value }
        }.toMap()
        val parsedReminderDays = practiceReminderDays
            .filter { it in 1..7 }
            .toSet()
            .ifEmpty { PracticeReminderPreferences.DEFAULT_DAYS }
        val safePracticeMin = practiceMinDifficulty.coerceIn(0, 3500)
        val safePracticeMax = practiceMaxDifficulty.coerceIn(safePracticeMin, 3500)
        val safeRevisitMin = revisitMinDifficulty.coerceIn(0, 3500)
        val safeRevisitMax = revisitMaxDifficulty.coerceIn(safeRevisitMin, 3500)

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
            autoBellRegisteredContests = autoBellRegisteredContests,
            hapticsEnabled = hapticsEnabled,
            hapticIntensity = HapticIntensity.fromName(hapticIntensity),
            expressiveAnimationsEnabled = expressiveAnimationsEnabled,
            animationFeel = AnimationFeel.fromName(animationFeel),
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
            lastSyncedMillis = existingLastSyncedMillis,
            practiceQuestionCount = practiceQuestionCount.coerceIn(1, 10),
            practicePlatformScope = PracticePlatformScope.fromName(practicePlatformScope),
            practiceMinDifficulty = safePracticeMin,
            practiceMaxDifficulty = safePracticeMax,
            practiceAutoScaleToRating = practiceAutoScaleToRating,
            practiceSkipAttempted = practiceSkipAttempted,
            practiceIncludedTags = practiceIncludedTags.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
            practiceExcludedTags = practiceExcludedTags.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
            showRevisitSection = showRevisitSection,
            revisitCount = revisitCount.coerceIn(1, 10),
            revisitMinDifficulty = safeRevisitMin,
            revisitMaxDifficulty = safeRevisitMax,
            revisitOrder = RevisitOrder.fromName(revisitOrder),
            practiceReminderEnabled = practiceReminderEnabled,
            practiceReminderHour = practiceReminderHour.coerceIn(0, 23),
            practiceReminderMinute = practiceReminderMinute.coerceIn(0, 59),
            practiceReminderDays = parsedReminderDays,
            practiceSourceMode = PracticeSourceMode.fromName(practiceSourceMode),
            hasCompletedContestPracticeSetup = hasCompletedContestPracticeSetup,
            contestLadderCategories = parsedLadderCategories,
            activeContestLadderCategory = parsedActiveLadder,
            contestCategoryCursors = parsedCursors,
            participatedContestPolicy = ParticipatedContestPolicy.fromName(participatedContestPolicy),
            partiallySolvedContestPolicy = PartiallySolvedContestPolicy.fromName(partiallySolvedContestPolicy),
            hideSolvedInContestLadder = hideSolvedInContestLadder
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
        require(parsed.schemaVersion == SettingsBackup.CURRENT_SCHEMA_VERSION) {
            "Unsupported backup schema version."
        }
        parsed
    }
}
