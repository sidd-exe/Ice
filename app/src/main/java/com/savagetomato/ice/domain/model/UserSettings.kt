package com.savagetomato.ice.domain.model

import com.savagetomato.ice.data.preferences.AnimationFeel
import com.savagetomato.ice.data.preferences.ContestCategoryCursor
import com.savagetomato.ice.data.preferences.ContestLadderCategory
import com.savagetomato.ice.data.preferences.ContestLadderPreferences
import com.savagetomato.ice.data.preferences.HapticIntensity
import com.savagetomato.ice.data.preferences.MotionHapticsPreferences
import com.savagetomato.ice.data.preferences.PartiallySolvedContestPolicy
import com.savagetomato.ice.data.preferences.ParticipatedContestPolicy
import com.savagetomato.ice.data.preferences.PracticeGeneratorPreferences
import com.savagetomato.ice.data.preferences.PracticePlatformScope
import com.savagetomato.ice.data.preferences.PracticeReminderPreferences
import com.savagetomato.ice.data.preferences.PracticeSourceMode
import com.savagetomato.ice.data.preferences.RevisitOrder
import com.savagetomato.ice.data.preferences.RevisitPreferences

data class UserSettings(
    val cfHandle: String = "",
    val acHandle: String = "",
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
    val savedPracticeFilterJson: String? = null,
    val syncMode: SyncMode = SyncMode.ON_APP_OPEN,
    val autoSyncFrequency: AutoSyncFrequency = AutoSyncFrequency.SIX_HOURS,
    val syncWifiOnly: Boolean = false,
    val lastSyncedMillis: Long? = null,
    // Practice Generator Settings
    val practiceQuestionCount: Int = 3,
    val practicePlatformScope: PracticePlatformScope = PracticePlatformScope.BOTH,
    val practiceMinDifficulty: Int = 800,
    val practiceMaxDifficulty: Int = 1800,
    val practiceAutoScaleToRating: Boolean = true,
    val practiceSkipAttempted: Boolean = false,
    val practiceIncludedTags: Set<String> = emptySet(),
    val practiceExcludedTags: Set<String> = emptySet(),
    // Revisit Settings
    val showRevisitSection: Boolean = true,
    val revisitCount: Int = 3,
    val revisitMinDifficulty: Int = 800,
    val revisitMaxDifficulty: Int = 2400,
    val revisitOrder: RevisitOrder = RevisitOrder.OLDEST,
    // Practice Reminder (Type 6)
    val practiceReminderEnabled: Boolean = true,
    val practiceReminderHour: Int = 19,
    val practiceReminderMinute: Int = 0,
    val practiceReminderDays: Set<Int> = PracticeReminderPreferences.DEFAULT_DAYS,
    // Contest Order Practice Ladder
    val practiceSourceMode: PracticeSourceMode = PracticeSourceMode.CONTEST_ORDER,
    val hasCompletedContestPracticeSetup: Boolean = false,
    val contestLadderCategories: Set<ContestLadderCategory> = emptySet(),
    val activeContestLadderCategory: ContestLadderCategory? = null,
    val contestCategoryCursors: Map<ContestLadderCategory, ContestCategoryCursor> = emptyMap(),
    val participatedContestPolicy: ParticipatedContestPolicy = ParticipatedContestPolicy.UNSOLVED_ONLY,
    val partiallySolvedContestPolicy: PartiallySolvedContestPolicy = PartiallySolvedContestPolicy.UNSOLVED_ONLY,
    val hideSolvedInContestLadder: Boolean = true
) {
    val practiceGenerator: PracticeGeneratorPreferences
        get() = PracticeGeneratorPreferences(
            questionCount = practiceQuestionCount,
            platformScope = practicePlatformScope,
            minDifficulty = practiceMinDifficulty,
            maxDifficulty = practiceMaxDifficulty,
            autoScaleToRating = practiceAutoScaleToRating,
            skipAttempted = practiceSkipAttempted,
            includedTags = practiceIncludedTags,
            excludedTags = practiceExcludedTags
        )

    val revisit: RevisitPreferences
        get() = RevisitPreferences(
            showRevisitSection = showRevisitSection,
            revisitCount = revisitCount,
            revisitMinDifficulty = revisitMinDifficulty,
            revisitMaxDifficulty = revisitMaxDifficulty,
            revisitOrder = revisitOrder
        )

    val practiceReminder: PracticeReminderPreferences
        get() = PracticeReminderPreferences(
            enabled = practiceReminderEnabled,
            hour = practiceReminderHour,
            minute = practiceReminderMinute,
            days = practiceReminderDays
        )

    val motionHaptics: MotionHapticsPreferences
        get() = MotionHapticsPreferences(
            expressiveAnimationsEnabled = expressiveAnimationsEnabled,
            animationFeel = animationFeel,
            hapticsEnabled = hapticsEnabled,
            hapticIntensity = hapticIntensity
        )

    val contestLadder: ContestLadderPreferences
        get() = ContestLadderPreferences(
            sourceMode = practiceSourceMode,
            hasCompletedSetup = hasCompletedContestPracticeSetup,
            selectedCategories = contestLadderCategories,
            activeCategory = activeContestLadderCategory,
            categoryCursors = contestCategoryCursors,
            participatedPolicy = participatedContestPolicy,
            partiallySolvedPolicy = partiallySolvedContestPolicy,
            hideSolvedInContestLadder = hideSolvedInContestLadder
        )
}
