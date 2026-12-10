package com.savagetomato.ice.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.savagetomato.ice.data.preferences.AnimationFeel
import com.savagetomato.ice.data.preferences.ContestCategoryCursor
import com.savagetomato.ice.data.preferences.ContestLadderCategory
import com.savagetomato.ice.data.preferences.HapticIntensity
import com.savagetomato.ice.data.preferences.IcePreferenceKeys
import com.savagetomato.ice.data.preferences.PartiallySolvedContestPolicy
import com.savagetomato.ice.data.preferences.ParticipatedContestPolicy
import com.savagetomato.ice.data.preferences.PracticePlatformScope
import com.savagetomato.ice.data.preferences.PracticeReminderPreferences
import com.savagetomato.ice.data.preferences.PracticeSourceMode
import com.savagetomato.ice.data.preferences.RevisitOrder
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.savagetomato.ice.domain.model.AcCategory
import com.savagetomato.ice.domain.model.AutoSyncFrequency
import com.savagetomato.ice.domain.model.CfCategory
import com.savagetomato.ice.domain.model.LinkOpenMode
import com.savagetomato.ice.domain.model.ReminderLeadTime
import com.savagetomato.ice.domain.model.SettingsBackup
import com.savagetomato.ice.domain.model.SyncMode
import com.savagetomato.ice.domain.model.ThemeMode
import com.savagetomato.ice.domain.model.ThemePalette
import com.savagetomato.ice.domain.model.TimeFormatPreference
import com.savagetomato.ice.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "ice_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val CF_HANDLE = stringPreferencesKey("cf_handle")
        val AC_HANDLE = stringPreferencesKey("ac_handle")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val REMINDER_LEAD_MINUTES = longPreferencesKey("reminder_lead_minutes")
        val LIVE_NOTIFICATIONS = booleanPreferencesKey("live_notifications")
        val LIVE_UPDATES_ENABLED = booleanPreferencesKey("live_updates_enabled")
        val ELIGIBLE_24H_REMINDER = booleanPreferencesKey("eligible_24h_reminder")
        val ELIGIBLE_30M_REMINDER = booleanPreferencesKey("eligible_30m_reminder")
        val DAILY_DIGEST_ENABLED = booleanPreferencesKey("daily_digest_enabled")
        val DAILY_DIGEST_HOUR = intPreferencesKey("daily_digest_hour")
        val DAILY_DIGEST_MINUTE = intPreferencesKey("daily_digest_minute")
        val CONTEST_STARTED_ALERT = booleanPreferencesKey("contest_started_alert")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val BLURRED_NAV_BAR = booleanPreferencesKey("blurred_nav_bar")
        val REMEMBER_PRACTICE_FILTERS = booleanPreferencesKey("remember_practice_filters")
        val SHOW_PROBLEM_DIFFICULTY_BY_DEFAULT = booleanPreferencesKey("show_problem_difficulty_by_default")
        val LINK_OPEN_MODE = stringPreferencesKey("link_open_mode")
        val TIME_FORMAT_PREFERENCE = stringPreferencesKey("time_format_preference")
        val CF_CATEGORY_ORDER = stringPreferencesKey("cf_category_order")
        val AC_CATEGORY_ORDER = stringPreferencesKey("ac_category_order")
        val SAVED_PRACTICE_FILTER_JSON = stringPreferencesKey("saved_practice_filter_json")
        val SYNC_MODE = stringPreferencesKey("sync_mode")
        val AUTO_SYNC_FREQUENCY_HOURS = longPreferencesKey("auto_sync_frequency_hours")
        val SYNC_WIFI_ONLY = booleanPreferencesKey("sync_wifi_only")
        val LAST_SYNCED_MILLIS = longPreferencesKey("last_synced_millis")
        val CONTESTS_SYNCED_MILLIS = longPreferencesKey("contests_synced_millis")
        val PROBLEM_MODELS_SYNCED_MILLIS = longPreferencesKey("problem_models_synced_millis")
        val CF_CATALOG_SYNCED_MILLIS = longPreferencesKey("cf_catalog_synced_millis")
        val AC_CATALOG_SYNCED_MILLIS = longPreferencesKey("ac_catalog_synced_millis")
        val PROBLEMSET_LANG_VERSION = intPreferencesKey("problemset_lang_version")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        val themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrNull()
        } ?: ThemeMode.SYSTEM

        val cfOrder = parseCfCategoryOrder(prefs[Keys.CF_CATEGORY_ORDER])
        val acOrder = parseAcCategoryOrder(prefs[Keys.AC_CATEGORY_ORDER])

        UserSettings(
            cfHandle = prefs[Keys.CF_HANDLE].orEmpty(),
            acHandle = prefs[Keys.AC_HANDLE].orEmpty(),
            themeMode = themeMode,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            themePalette = ThemePalette.fromName(prefs[Keys.THEME_PALETTE]),
            reminderLeadTime = ReminderLeadTime.fromMinutes(
                prefs[Keys.REMINDER_LEAD_MINUTES] ?: ReminderLeadTime.THIRTY_MIN.minutes
            ),
            liveNotificationsEnabled = prefs[Keys.LIVE_NOTIFICATIONS] ?: true,
            liveUpdatesEnabled = prefs[Keys.LIVE_UPDATES_ENABLED] ?: true,
            eligible24hReminderEnabled = prefs[Keys.ELIGIBLE_24H_REMINDER] ?: true,
            eligible30mReminderEnabled = prefs[Keys.ELIGIBLE_30M_REMINDER] ?: true,
            dailyDigestEnabled = prefs[Keys.DAILY_DIGEST_ENABLED] ?: true,
            dailyDigestHour = (prefs[Keys.DAILY_DIGEST_HOUR] ?: 8).coerceIn(0, 23),
            dailyDigestMinute = (prefs[Keys.DAILY_DIGEST_MINUTE] ?: 0).coerceIn(0, 59),
            contestStartedAlertEnabled = prefs[Keys.CONTEST_STARTED_ALERT] ?: true,
            autoBellRegisteredContests = prefs[IcePreferenceKeys.AUTO_BELL_REGISTERED_CONTESTS] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            hapticIntensity = HapticIntensity.fromName(prefs[IcePreferenceKeys.HAPTIC_INTENSITY]),
            expressiveAnimationsEnabled = prefs[IcePreferenceKeys.EXPRESSIVE_ANIMATIONS_ENABLED] ?: true,
            animationFeel = AnimationFeel.fromName(prefs[IcePreferenceKeys.ANIMATION_FEEL]),
            blurredNavBar = prefs[Keys.BLURRED_NAV_BAR] ?: true,
            rememberPracticeFilters = prefs[Keys.REMEMBER_PRACTICE_FILTERS] ?: false,
            showProblemDifficultyByDefault = prefs[Keys.SHOW_PROBLEM_DIFFICULTY_BY_DEFAULT] ?: true,
            linkOpenMode = LinkOpenMode.fromName(prefs[Keys.LINK_OPEN_MODE]),
            timeFormatPreference = TimeFormatPreference.fromName(prefs[Keys.TIME_FORMAT_PREFERENCE]),
            cfCategoryOrder = cfOrder,
            acCategoryOrder = acOrder,
            savedPracticeFilterJson = prefs[Keys.SAVED_PRACTICE_FILTER_JSON],
            syncMode = SyncMode.fromName(prefs[Keys.SYNC_MODE]),
            autoSyncFrequency = AutoSyncFrequency.fromHours(prefs[Keys.AUTO_SYNC_FREQUENCY_HOURS]),
            syncWifiOnly = prefs[Keys.SYNC_WIFI_ONLY] ?: false,
            lastSyncedMillis = prefs[Keys.LAST_SYNCED_MILLIS],
            practiceQuestionCount = (prefs[IcePreferenceKeys.PRACTICE_QUESTION_COUNT] ?: 3).coerceIn(1, 10),
            practicePlatformScope = PracticePlatformScope.fromName(prefs[IcePreferenceKeys.PRACTICE_PLATFORM_SCOPE]),
            practiceMinDifficulty = prefs[IcePreferenceKeys.PRACTICE_MIN_DIFFICULTY] ?: 800,
            practiceMaxDifficulty = prefs[IcePreferenceKeys.PRACTICE_MAX_DIFFICULTY] ?: 1800,
            practiceAutoScaleToRating = prefs[IcePreferenceKeys.PRACTICE_AUTO_SCALE_TO_RATING] ?: true,
            practiceSkipAttempted = prefs[IcePreferenceKeys.PRACTICE_SKIP_ATTEMPTED] ?: false,
            practiceIncludedTags = prefs[IcePreferenceKeys.PRACTICE_INCLUDED_TAGS] ?: emptySet(),
            practiceExcludedTags = prefs[IcePreferenceKeys.PRACTICE_EXCLUDED_TAGS] ?: emptySet(),
            showRevisitSection = prefs[IcePreferenceKeys.SHOW_REVISIT_SECTION] ?: true,
            revisitCount = (prefs[IcePreferenceKeys.REVISIT_COUNT] ?: 3).coerceIn(1, 10),
            revisitMinDifficulty = prefs[IcePreferenceKeys.REVISIT_MIN_DIFFICULTY] ?: 800,
            revisitMaxDifficulty = prefs[IcePreferenceKeys.REVISIT_MAX_DIFFICULTY] ?: 2400,
            revisitOrder = RevisitOrder.fromName(prefs[IcePreferenceKeys.REVISIT_ORDER]),
            practiceReminderEnabled = prefs[IcePreferenceKeys.PRACTICE_REMINDER_ENABLED] ?: true,
            practiceReminderHour = (prefs[IcePreferenceKeys.PRACTICE_REMINDER_HOUR] ?: 19).coerceIn(0, 23),
            practiceReminderMinute = (prefs[IcePreferenceKeys.PRACTICE_REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            practiceReminderDays = prefs[IcePreferenceKeys.PRACTICE_REMINDER_DAYS]
                ?.mapNotNull { it.toIntOrNull() }
                ?.filter { it in 1..7 }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: PracticeReminderPreferences.DEFAULT_DAYS,
            practiceSourceMode = PracticeSourceMode.fromName(prefs[IcePreferenceKeys.PRACTICE_SOURCE_MODE]),
            hasCompletedContestPracticeSetup = prefs[IcePreferenceKeys.HAS_COMPLETED_CONTEST_PRACTICE_SETUP] ?: false,
            contestLadderCategories = prefs[IcePreferenceKeys.CONTEST_LADDER_CATEGORIES]
                ?.mapNotNull { ContestLadderCategory.fromName(it) }
                ?.toSet()
                ?: emptySet(),
            activeContestLadderCategory = ContestLadderCategory.fromName(
                prefs[IcePreferenceKeys.ACTIVE_CONTEST_LADDER_CATEGORY]
            ),
            contestCategoryCursors = parseCategoryCursors(prefs[IcePreferenceKeys.CONTEST_LADDER_CURSORS_JSON]),
            participatedContestPolicy = ParticipatedContestPolicy.fromName(
                prefs[IcePreferenceKeys.PARTICIPATED_CONTEST_POLICY]
            ),
            partiallySolvedContestPolicy = PartiallySolvedContestPolicy.fromName(
                prefs[IcePreferenceKeys.PARTIALLY_SOLVED_CONTEST_POLICY]
            ),
            hideSolvedInContestLadder = prefs[IcePreferenceKeys.HIDE_SOLVED_IN_CONTEST_LADDER] ?: true
        )
    }

    suspend fun getSettings(): UserSettings = settingsFlow.first()

    suspend fun setHandles(cfHandle: String, acHandle: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CF_HANDLE] = cfHandle.trim()
            prefs[Keys.AC_HANDLE] = acHandle.trim()
        }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun setThemePalette(palette: ThemePalette) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_PALETTE] = palette.name
        }
    }

    suspend fun setLiveNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LIVE_NOTIFICATIONS] = enabled
        }
    }

    suspend fun setLiveUpdatesEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LIVE_UPDATES_ENABLED] = enabled
        }
    }

    suspend fun setEligible24hReminderEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ELIGIBLE_24H_REMINDER] = enabled
        }
    }

    suspend fun setEligible30mReminderEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ELIGIBLE_30M_REMINDER] = enabled
        }
    }

    suspend fun setDailyDigestEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DAILY_DIGEST_ENABLED] = enabled
        }
    }

    suspend fun setDailyDigestTime(hour: Int, minute: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DAILY_DIGEST_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.DAILY_DIGEST_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setContestStartedAlertEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CONTEST_STARTED_ALERT] = enabled
        }
    }

    suspend fun setAutoBellRegisteredContests(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.AUTO_BELL_REGISTERED_CONTESTS] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setBlurredNavBar(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.BLURRED_NAV_BAR] = enabled
        }
    }

    suspend fun setRememberPracticeFilters(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.REMEMBER_PRACTICE_FILTERS] = enabled
            if (!enabled) {
                prefs.remove(Keys.SAVED_PRACTICE_FILTER_JSON)
            }
        }
    }

    suspend fun setCfCategoryOrder(order: List<CfCategory>) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CF_CATEGORY_ORDER] = order.joinToString(",") { it.name }
        }
    }

    suspend fun setAcCategoryOrder(order: List<AcCategory>) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.AC_CATEGORY_ORDER] = order.joinToString(",") { it.name }
        }
    }

    suspend fun setSavedPracticeFilterJson(json: String?) {
        context.settingsDataStore.edit { prefs ->
            if (json == null) {
                prefs.remove(Keys.SAVED_PRACTICE_FILTER_JSON)
            } else {
                prefs[Keys.SAVED_PRACTICE_FILTER_JSON] = json
            }
        }
    }

    suspend fun setSyncMode(syncMode: SyncMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SYNC_MODE] = syncMode.name
        }
    }

    suspend fun setAutoSyncFrequency(frequency: AutoSyncFrequency) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.AUTO_SYNC_FREQUENCY_HOURS] = frequency.hours
        }
    }

    suspend fun setShowProblemDifficultyByDefault(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SHOW_PROBLEM_DIFFICULTY_BY_DEFAULT] = enabled
        }
    }

    suspend fun setLinkOpenMode(mode: LinkOpenMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LINK_OPEN_MODE] = mode.name
        }
    }

    suspend fun setTimeFormatPreference(preference: TimeFormatPreference) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.TIME_FORMAT_PREFERENCE] = preference.name
        }
    }

    suspend fun setSyncWifiOnly(wifiOnly: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SYNC_WIFI_ONLY] = wifiOnly
        }
    }

    suspend fun restoreFromBackup(backup: SettingsBackup): UserSettings {
        val existingLastSynced = getSettings().lastSyncedMillis
        val restored = backup.toUserSettings(existingLastSyncedMillis = existingLastSynced)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CF_HANDLE] = restored.cfHandle
            prefs[Keys.AC_HANDLE] = restored.acHandle
            prefs[Keys.THEME_MODE] = restored.themeMode.name
            prefs[Keys.DYNAMIC_COLOR] = restored.dynamicColor
            prefs[Keys.THEME_PALETTE] = restored.themePalette.name
            prefs[Keys.REMINDER_LEAD_MINUTES] = restored.reminderLeadTime.minutes
            prefs[Keys.LIVE_NOTIFICATIONS] = restored.liveNotificationsEnabled
            prefs[Keys.LIVE_UPDATES_ENABLED] = restored.liveUpdatesEnabled
            prefs[Keys.ELIGIBLE_24H_REMINDER] = restored.eligible24hReminderEnabled
            prefs[Keys.ELIGIBLE_30M_REMINDER] = restored.eligible30mReminderEnabled
            prefs[Keys.DAILY_DIGEST_ENABLED] = restored.dailyDigestEnabled
            prefs[Keys.DAILY_DIGEST_HOUR] = restored.dailyDigestHour
            prefs[Keys.DAILY_DIGEST_MINUTE] = restored.dailyDigestMinute
            prefs[Keys.CONTEST_STARTED_ALERT] = restored.contestStartedAlertEnabled
            prefs[IcePreferenceKeys.AUTO_BELL_REGISTERED_CONTESTS] = restored.autoBellRegisteredContests
            prefs[Keys.HAPTICS_ENABLED] = restored.hapticsEnabled
            prefs[Keys.BLURRED_NAV_BAR] = restored.blurredNavBar
            prefs[Keys.REMEMBER_PRACTICE_FILTERS] = restored.rememberPracticeFilters
            prefs[Keys.SHOW_PROBLEM_DIFFICULTY_BY_DEFAULT] = restored.showProblemDifficultyByDefault
            prefs[Keys.LINK_OPEN_MODE] = restored.linkOpenMode.name
            prefs[Keys.TIME_FORMAT_PREFERENCE] = restored.timeFormatPreference.name
            prefs[Keys.CF_CATEGORY_ORDER] = restored.cfCategoryOrder.joinToString(",") { it.name }
            prefs[Keys.AC_CATEGORY_ORDER] = restored.acCategoryOrder.joinToString(",") { it.name }
            if (restored.savedPracticeFilterJson != null) {
                prefs[Keys.SAVED_PRACTICE_FILTER_JSON] = restored.savedPracticeFilterJson
            } else {
                prefs.remove(Keys.SAVED_PRACTICE_FILTER_JSON)
            }
            prefs[Keys.SYNC_MODE] = restored.syncMode.name
            prefs[Keys.AUTO_SYNC_FREQUENCY_HOURS] = restored.autoSyncFrequency.hours
            prefs[Keys.SYNC_WIFI_ONLY] = restored.syncWifiOnly
            // Motion & Haptics
            prefs[IcePreferenceKeys.HAPTIC_INTENSITY] = restored.hapticIntensity.name
            prefs[IcePreferenceKeys.EXPRESSIVE_ANIMATIONS_ENABLED] = restored.expressiveAnimationsEnabled
            prefs[IcePreferenceKeys.ANIMATION_FEEL] = restored.animationFeel.name
            // Practice Generator (Smart Mix)
            prefs[IcePreferenceKeys.PRACTICE_QUESTION_COUNT] = restored.practiceQuestionCount
            prefs[IcePreferenceKeys.PRACTICE_PLATFORM_SCOPE] = restored.practicePlatformScope.name
            prefs[IcePreferenceKeys.PRACTICE_MIN_DIFFICULTY] = restored.practiceMinDifficulty
            prefs[IcePreferenceKeys.PRACTICE_MAX_DIFFICULTY] = restored.practiceMaxDifficulty
            prefs[IcePreferenceKeys.PRACTICE_AUTO_SCALE_TO_RATING] = restored.practiceAutoScaleToRating
            prefs[IcePreferenceKeys.PRACTICE_SKIP_ATTEMPTED] = restored.practiceSkipAttempted
            prefs[IcePreferenceKeys.PRACTICE_INCLUDED_TAGS] = restored.practiceIncludedTags
            prefs[IcePreferenceKeys.PRACTICE_EXCLUDED_TAGS] = restored.practiceExcludedTags
            // Revisit
            prefs[IcePreferenceKeys.SHOW_REVISIT_SECTION] = restored.showRevisitSection
            prefs[IcePreferenceKeys.REVISIT_COUNT] = restored.revisitCount
            prefs[IcePreferenceKeys.REVISIT_MIN_DIFFICULTY] = restored.revisitMinDifficulty
            prefs[IcePreferenceKeys.REVISIT_MAX_DIFFICULTY] = restored.revisitMaxDifficulty
            prefs[IcePreferenceKeys.REVISIT_ORDER] = restored.revisitOrder.name
            // Type 6 Practice Reminder
            prefs[IcePreferenceKeys.PRACTICE_REMINDER_ENABLED] = restored.practiceReminderEnabled
            prefs[IcePreferenceKeys.PRACTICE_REMINDER_HOUR] = restored.practiceReminderHour
            prefs[IcePreferenceKeys.PRACTICE_REMINDER_MINUTE] = restored.practiceReminderMinute
            prefs[IcePreferenceKeys.PRACTICE_REMINDER_DAYS] = restored.practiceReminderDays.map { it.toString() }.toSet()
            // Contest Ladder
            prefs[IcePreferenceKeys.PRACTICE_SOURCE_MODE] = restored.practiceSourceMode.name
            prefs[IcePreferenceKeys.HAS_COMPLETED_CONTEST_PRACTICE_SETUP] = restored.hasCompletedContestPracticeSetup
            prefs[IcePreferenceKeys.CONTEST_LADDER_CATEGORIES] = restored.contestLadderCategories.map { it.name }.toSet()
            val activeCategory = restored.activeContestLadderCategory
            if (activeCategory != null) {
                prefs[IcePreferenceKeys.ACTIVE_CONTEST_LADDER_CATEGORY] = activeCategory.name
            } else {
                prefs.remove(IcePreferenceKeys.ACTIVE_CONTEST_LADDER_CATEGORY)
            }
            prefs[IcePreferenceKeys.CONTEST_LADDER_CURSORS_JSON] = encodeCategoryCursors(restored.contestCategoryCursors)
            prefs[IcePreferenceKeys.PARTICIPATED_CONTEST_POLICY] = restored.participatedContestPolicy.name
            prefs[IcePreferenceKeys.PARTIALLY_SOLVED_CONTEST_POLICY] = restored.partiallySolvedContestPolicy.name
            prefs[IcePreferenceKeys.HIDE_SOLVED_IN_CONTEST_LADDER] = restored.hideSolvedInContestLadder
        }
        return restored
    }

    val cfParticipatedContestIdsFlow: Flow<Set<String>> = context.settingsDataStore.data.map { prefs ->
        prefs[IcePreferenceKeys.CF_PARTICIPATED_CONTEST_IDS] ?: emptySet()
    }

    suspend fun setCfParticipatedContestIds(ids: Set<String>) {
        context.settingsDataStore.edit { prefs ->
            if (ids.isEmpty()) {
                prefs.remove(IcePreferenceKeys.CF_PARTICIPATED_CONTEST_IDS)
            } else {
                prefs[IcePreferenceKeys.CF_PARTICIPATED_CONTEST_IDS] = ids
            }
        }
    }

    private fun parseCfCategoryOrder(raw: String?): List<CfCategory> {
        if (raw.isNullOrBlank()) return CfCategory.entries
        val parsed = raw.split(",").mapNotNull { name ->
            runCatching { CfCategory.valueOf(name) }.getOrNull()
        }.distinct()
        val missing = CfCategory.entries.filter { it !in parsed }
        return parsed + missing
    }

    private fun parseAcCategoryOrder(raw: String?): List<AcCategory> {
        if (raw.isNullOrBlank()) return AcCategory.entries
        val parsed = raw.split(",").mapNotNull { name ->
            runCatching { AcCategory.valueOf(name) }.getOrNull()
        }.distinct()
        val missing = AcCategory.entries.filter { it !in parsed }
        return parsed + missing
    }

    suspend fun setReminderLeadTime(leadTime: ReminderLeadTime) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.REMINDER_LEAD_MINUTES] = leadTime.minutes
        }
    }

    suspend fun setLastSyncedMillis(millis: Long?) {
        context.settingsDataStore.edit { prefs ->
            if (millis == null) {
                prefs.remove(Keys.LAST_SYNCED_MILLIS)
            } else {
                prefs[Keys.LAST_SYNCED_MILLIS] = millis
            }
        }
    }

    suspend fun getContestsSyncedMillis(): Long? =
        context.settingsDataStore.data.first()[Keys.CONTESTS_SYNCED_MILLIS]

    suspend fun setContestsSyncedMillis(millis: Long?) {
        context.settingsDataStore.edit { prefs ->
            if (millis == null) {
                prefs.remove(Keys.CONTESTS_SYNCED_MILLIS)
            } else {
                prefs[Keys.CONTESTS_SYNCED_MILLIS] = millis
            }
        }
    }

    suspend fun getProblemModelsSyncedMillis(): Long? =
        context.settingsDataStore.data.first()[Keys.PROBLEM_MODELS_SYNCED_MILLIS]

    suspend fun setProblemModelsSyncedMillis(millis: Long?) {
        context.settingsDataStore.edit { prefs ->
            if (millis == null) {
                prefs.remove(Keys.PROBLEM_MODELS_SYNCED_MILLIS)
            } else {
                prefs[Keys.PROBLEM_MODELS_SYNCED_MILLIS] = millis
            }
        }
    }

    suspend fun getCfCatalogSyncedMillis(): Long? =
        context.settingsDataStore.data.first()[Keys.CF_CATALOG_SYNCED_MILLIS]

    suspend fun setCfCatalogSyncedMillis(millis: Long?) {
        context.settingsDataStore.edit { prefs ->
            if (millis == null) {
                prefs.remove(Keys.CF_CATALOG_SYNCED_MILLIS)
            } else {
                prefs[Keys.CF_CATALOG_SYNCED_MILLIS] = millis
            }
        }
    }

    suspend fun getAcCatalogSyncedMillis(): Long? =
        context.settingsDataStore.data.first()[Keys.AC_CATALOG_SYNCED_MILLIS]

    suspend fun setAcCatalogSyncedMillis(millis: Long?) {
        context.settingsDataStore.edit { prefs ->
            if (millis == null) {
                prefs.remove(Keys.AC_CATALOG_SYNCED_MILLIS)
            } else {
                prefs[Keys.AC_CATALOG_SYNCED_MILLIS] = millis
            }
        }
    }

    // Motion & Haptics
    suspend fun setExpressiveAnimationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.EXPRESSIVE_ANIMATIONS_ENABLED] = enabled
        }
    }

    suspend fun setAnimationFeel(feel: AnimationFeel) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.ANIMATION_FEEL] = feel.name
        }
    }

    suspend fun setHapticIntensity(intensity: HapticIntensity) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.HAPTIC_INTENSITY] = intensity.name
        }
    }

    // Practice Generator Settings
    suspend fun setPracticeQuestionCount(count: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.PRACTICE_QUESTION_COUNT] = count.coerceIn(1, 10)
        }
    }

    suspend fun setPracticePlatformScope(scope: PracticePlatformScope) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.PRACTICE_PLATFORM_SCOPE] = scope.name
        }
    }

    suspend fun setPracticeDifficultyRange(minDifficulty: Int, maxDifficulty: Int) {
        val low = minOf(minDifficulty, maxDifficulty)
        val high = maxOf(minDifficulty, maxDifficulty)
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.PRACTICE_MIN_DIFFICULTY] = low
            prefs[IcePreferenceKeys.PRACTICE_MAX_DIFFICULTY] = high
        }
    }

    suspend fun setPracticeAutoScaleToRating(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.PRACTICE_AUTO_SCALE_TO_RATING] = enabled
        }
    }

    suspend fun setPracticeSkipAttempted(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.PRACTICE_SKIP_ATTEMPTED] = enabled
        }
    }

    suspend fun setPracticeIncludedTags(tags: Set<String>) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.PRACTICE_INCLUDED_TAGS] = tags
        }
    }

    suspend fun setPracticeExcludedTags(tags: Set<String>) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.PRACTICE_EXCLUDED_TAGS] = tags
        }
    }

    // Revisit Settings
    suspend fun setShowRevisitSection(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.SHOW_REVISIT_SECTION] = enabled
        }
    }

    suspend fun setRevisitCount(count: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.REVISIT_COUNT] = count.coerceIn(1, 10)
        }
    }

    suspend fun setRevisitDifficultyRange(minDifficulty: Int, maxDifficulty: Int) {
        val low = minOf(minDifficulty, maxDifficulty)
        val high = maxOf(minDifficulty, maxDifficulty)
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.REVISIT_MIN_DIFFICULTY] = low
            prefs[IcePreferenceKeys.REVISIT_MAX_DIFFICULTY] = high
        }
    }

    suspend fun setRevisitOrder(order: RevisitOrder) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.REVISIT_ORDER] = order.name
        }
    }

    // Practice Reminder (Type 6)
    suspend fun setPracticeReminderEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.PRACTICE_REMINDER_ENABLED] = enabled
        }
    }

    suspend fun setPracticeReminderTime(hour: Int, minute: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.PRACTICE_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[IcePreferenceKeys.PRACTICE_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setPracticeReminderDays(days: Set<Int>) {
        val sanitized = days.filter { it in 1..7 }.toSet()
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.PRACTICE_REMINDER_DAYS] =
                sanitized.map { it.toString() }.toSet()
        }
    }

    suspend fun getProblemsetLangVersion(): Int =
        context.settingsDataStore.data.first()[Keys.PROBLEMSET_LANG_VERSION] ?: 0

    suspend fun setProblemsetLangVersion(version: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PROBLEMSET_LANG_VERSION] = version
        }
    }

    // Contest Order Practice Ladder
    suspend fun setPracticeSourceMode(mode: PracticeSourceMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.PRACTICE_SOURCE_MODE] = mode.name
        }
    }

    suspend fun setContestPracticeSetupCompleted(completed: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.HAS_COMPLETED_CONTEST_PRACTICE_SETUP] = completed
        }
    }

    suspend fun setContestLadderCategories(categories: Set<ContestLadderCategory>) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.CONTEST_LADDER_CATEGORIES] = categories.map { it.name }.toSet()
            val active = ContestLadderCategory.fromName(prefs[IcePreferenceKeys.ACTIVE_CONTEST_LADDER_CATEGORY])
            if (active == null || active !in categories) {
                val nextActive = categories.firstOrNull()
                if (nextActive != null) {
                    prefs[IcePreferenceKeys.ACTIVE_CONTEST_LADDER_CATEGORY] = nextActive.name
                } else {
                    prefs.remove(IcePreferenceKeys.ACTIVE_CONTEST_LADDER_CATEGORY)
                }
            }
        }
    }

    suspend fun setActiveContestLadderCategory(category: ContestLadderCategory?) {
        context.settingsDataStore.edit { prefs ->
            if (category == null) {
                prefs.remove(IcePreferenceKeys.ACTIVE_CONTEST_LADDER_CATEGORY)
            } else {
                prefs[IcePreferenceKeys.ACTIVE_CONTEST_LADDER_CATEGORY] = category.name
            }
        }
    }

    suspend fun setContestCategoryCursor(
        category: ContestLadderCategory,
        cursor: ContestCategoryCursor
    ) {
        context.settingsDataStore.edit { prefs ->
            val current = parseCategoryCursors(prefs[IcePreferenceKeys.CONTEST_LADDER_CURSORS_JSON]).toMutableMap()
            current[category] = cursor
            prefs[IcePreferenceKeys.CONTEST_LADDER_CURSORS_JSON] = encodeCategoryCursors(current)
        }
    }

    suspend fun saveContestLadderSetup(
        categories: Set<ContestLadderCategory>,
        cursors: Map<ContestLadderCategory, ContestCategoryCursor>,
        participatedPolicy: ParticipatedContestPolicy,
        partiallySolvedPolicy: PartiallySolvedContestPolicy
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.HAS_COMPLETED_CONTEST_PRACTICE_SETUP] = true
            prefs[IcePreferenceKeys.PRACTICE_SOURCE_MODE] = PracticeSourceMode.CONTEST_ORDER.name
            prefs[IcePreferenceKeys.CONTEST_LADDER_CATEGORIES] = categories.map { it.name }.toSet()
            val currentActive = ContestLadderCategory.fromName(prefs[IcePreferenceKeys.ACTIVE_CONTEST_LADDER_CATEGORY])
            val nextActive = if (currentActive != null && currentActive in categories) {
                currentActive
            } else {
                categories.firstOrNull()
            }
            if (nextActive != null) {
                prefs[IcePreferenceKeys.ACTIVE_CONTEST_LADDER_CATEGORY] = nextActive.name
            } else {
                prefs.remove(IcePreferenceKeys.ACTIVE_CONTEST_LADDER_CATEGORY)
            }
            val merged = parseCategoryCursors(prefs[IcePreferenceKeys.CONTEST_LADDER_CURSORS_JSON]).toMutableMap()
            merged.putAll(cursors)
            prefs[IcePreferenceKeys.CONTEST_LADDER_CURSORS_JSON] = encodeCategoryCursors(merged)
            prefs[IcePreferenceKeys.PARTICIPATED_CONTEST_POLICY] = participatedPolicy.name
            prefs[IcePreferenceKeys.PARTIALLY_SOLVED_CONTEST_POLICY] = partiallySolvedPolicy.name
        }
    }

    suspend fun setParticipatedContestPolicy(policy: ParticipatedContestPolicy) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.PARTICIPATED_CONTEST_POLICY] = policy.name
        }
    }

    suspend fun setPartiallySolvedContestPolicy(policy: PartiallySolvedContestPolicy) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.PARTIALLY_SOLVED_CONTEST_POLICY] = policy.name
        }
    }

    suspend fun setHideSolvedInContestLadder(hide: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[IcePreferenceKeys.HIDE_SOLVED_IN_CONTEST_LADDER] = hide
        }
    }

    suspend fun resetContestLadderProgress() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(IcePreferenceKeys.CONTEST_LADDER_CURSORS_JSON)
            prefs.remove(IcePreferenceKeys.HAS_COMPLETED_CONTEST_PRACTICE_SETUP)
        }
    }

    private fun parseCategoryCursors(raw: String?): Map<ContestLadderCategory, ContestCategoryCursor> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val decoded = cursorJson.decodeFromString<Map<String, ContestCategoryCursor>>(raw)
            decoded.mapNotNull { (key, value) ->
                ContestLadderCategory.fromName(key)?.let { it to value }
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    private fun encodeCategoryCursors(cursors: Map<ContestLadderCategory, ContestCategoryCursor>): String {
        val stringMap = cursors.entries.associate { (k, v) -> k.name to v }
        return cursorJson.encodeToString(stringMap)
    }

    companion object {
        const val CURRENT_PROBLEMSET_LANG_VERSION = 1
        private val cursorJson = Json { ignoreUnknownKeys = true }
    }
}
