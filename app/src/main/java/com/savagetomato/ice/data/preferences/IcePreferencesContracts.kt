package com.savagetomato.ice.data.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.savagetomato.ice.domain.model.AcCategory
import com.savagetomato.ice.domain.model.CfCategory
import com.savagetomato.ice.domain.model.Platform
import kotlinx.serialization.Serializable

enum class PracticePlatformScope(val label: String) {
    BOTH("Both"),
    CF("CF"),
    AC("AC");

    companion object {
        fun fromName(name: String?): PracticePlatformScope =
            entries.find { it.name == name } ?: BOTH
    }
}

enum class RevisitOrder(val label: String) {
    OLDEST("Oldest"),
    HARDEST("Hardest"),
    RANDOM("Random");

    companion object {
        fun fromName(name: String?): RevisitOrder =
            entries.find { it.name == name } ?: OLDEST
    }
}

enum class AnimationFeel(val label: String) {
    EXPRESSIVE("Expressive"),
    SNAPPY("Snappy"),
    MINIMAL("Minimal");

    companion object {
        fun fromName(name: String?): AnimationFeel =
            entries.find { it.name == name } ?: EXPRESSIVE
    }
}

enum class HapticIntensity(val label: String, val scale: Float) {
    SUBTLE("Subtle", 0.45f),
    STANDARD("Standard", 0.75f),
    CRISP("Crisp", 1.0f);

    companion object {
        fun fromName(name: String?): HapticIntensity =
            entries.find { it.name == name } ?: STANDARD
    }
}

enum class PracticeSourceMode(val label: String) {
    CONTEST_ORDER("Contest Ladder"),
    RANDOM_UNSOLVED("Smart Mix");

    companion object {
        fun fromName(name: String?): PracticeSourceMode =
            entries.find { it.name == name } ?: CONTEST_ORDER
    }
}

enum class ContestStartDirection(val label: String) {
    NEWEST_TO_OLDEST("Latest Contests"),
    OLDEST_TO_NEWEST("From Beginning");

    companion object {
        fun fromName(name: String?): ContestStartDirection =
            entries.find { it.name == name } ?: NEWEST_TO_OLDEST
    }
}

enum class ParticipatedContestPolicy(val label: String) {
    SKIP_CONTEST("Skip Contest"),
    UNSOLVED_ONLY("Upsolve Remaining"),
    SHOW_ALL("Show All");

    companion object {
        fun fromName(name: String?): ParticipatedContestPolicy =
            entries.find { it.name == name } ?: UNSOLVED_ONLY
    }
}

enum class PartiallySolvedContestPolicy(val label: String) {
    UNSOLVED_ONLY("Remaining Unsolved"),
    SKIP_CONTEST("Skip Contest"),
    SHOW_ALL("Show All");

    companion object {
        fun fromName(name: String?): PartiallySolvedContestPolicy =
            entries.find { it.name == name } ?: UNSOLVED_ONLY
    }
}

enum class ContestLadderCategory(
    val platform: Platform,
    val label: String,
    val displayName: String
) {
    CF_DIV_1(Platform.CODEFORCES, "Div. 1", "Div. 1"),
    CF_DIV_2(Platform.CODEFORCES, "Div. 2", "Div. 2"),
    CF_DIV_3(Platform.CODEFORCES, "Div. 3", "Div. 3"),
    CF_DIV_4(Platform.CODEFORCES, "Div. 4", "Div. 4"),
    CF_EDUCATIONAL(Platform.CODEFORCES, "Educational", "Educational"),
    CF_GLOBAL(Platform.CODEFORCES, "Global / Other", "Global / Other"),
    AC_ABC(Platform.ATCODER, "ABC", "ABC (Beginner)"),
    AC_ARC(Platform.ATCODER, "ARC", "ARC (Regular)"),
    AC_AGC(Platform.ATCODER, "AGC", "AGC (Grand)"),
    AC_AHC(Platform.ATCODER, "AHC", "AHC (Heuristic)");

    fun matchesCatalogContest(platformName: String, catalogCategory: String, rawContestId: String, title: String): Boolean {
        if (platformName != platform.name) return false
        return when (this) {
            CF_DIV_1 -> catalogCategory == CfCategory.DIV_1.label || catalogCategory == CfCategory.DIV_1_2.label
            CF_DIV_2 -> catalogCategory == CfCategory.DIV_2.label || catalogCategory == CfCategory.DIV_1_2.label
            CF_DIV_3 -> catalogCategory == CfCategory.DIV_3.label
            CF_DIV_4 -> catalogCategory == CfCategory.DIV_4.label
            CF_EDUCATIONAL -> catalogCategory == CfCategory.EDUCATIONAL.label
            CF_GLOBAL -> catalogCategory == CfCategory.GLOBAL.label || catalogCategory == CfCategory.OTHER.label
            AC_ABC -> catalogCategory == AcCategory.ABC.label || catalogCategory == AcCategory.ABC_LIKE.label
            AC_ARC -> catalogCategory == AcCategory.ARC.label || catalogCategory == AcCategory.ARC_LIKE.label
            AC_AGC -> catalogCategory == AcCategory.AGC.label || catalogCategory == AcCategory.AGC_LIKE.label
            AC_AHC -> rawContestId.lowercase().startsWith("ahc") || title.contains("Heuristic", ignoreCase = true)
        }
    }

    companion object {
        fun fromName(name: String?): ContestLadderCategory? =
            entries.find { it.name == name }
    }
}

@Serializable
data class ContestCategoryCursor(
    val currentContestId: String? = null,
    val direction: ContestStartDirection = ContestStartDirection.NEWEST_TO_OLDEST
)

data class ContestLadderPreferences(
    val sourceMode: PracticeSourceMode = PracticeSourceMode.CONTEST_ORDER,
    val hasCompletedSetup: Boolean = false,
    val selectedCategories: Set<ContestLadderCategory> = emptySet(),
    val activeCategory: ContestLadderCategory? = null,
    val categoryCursors: Map<ContestLadderCategory, ContestCategoryCursor> = emptyMap(),
    val participatedPolicy: ParticipatedContestPolicy = ParticipatedContestPolicy.UNSOLVED_ONLY,
    val partiallySolvedPolicy: PartiallySolvedContestPolicy = PartiallySolvedContestPolicy.UNSOLVED_ONLY,
    val hideSolvedInContestLadder: Boolean = true
)

data class PracticeGeneratorPreferences(
    val questionCount: Int = 3,
    val platformScope: PracticePlatformScope = PracticePlatformScope.BOTH,
    val minDifficulty: Int = 800,
    val maxDifficulty: Int = 1800,
    val autoScaleToRating: Boolean = true,
    val skipAttempted: Boolean = false,
    val includedTags: Set<String> = emptySet(),
    val excludedTags: Set<String> = emptySet()
)

data class RevisitPreferences(
    val showRevisitSection: Boolean = true,
    val revisitCount: Int = 3,
    val revisitMinDifficulty: Int = 800,
    val revisitMaxDifficulty: Int = 2400,
    val revisitOrder: RevisitOrder = RevisitOrder.OLDEST
)

data class PracticeReminderPreferences(
    val enabled: Boolean = true,
    val hour: Int = 19,
    val minute: Int = 0,
    val days: Set<Int> = DEFAULT_DAYS
) {
    companion object {
        val DEFAULT_DAYS: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7)
    }
}

data class MotionHapticsPreferences(
    val expressiveAnimationsEnabled: Boolean = true,
    val animationFeel: AnimationFeel = AnimationFeel.EXPRESSIVE,
    val hapticsEnabled: Boolean = true,
    val hapticIntensity: HapticIntensity = HapticIntensity.STANDARD
)

object IcePreferenceKeys {
    // Practice Generator
    val PRACTICE_QUESTION_COUNT = intPreferencesKey("practice_question_count")
    val PRACTICE_PLATFORM_SCOPE = stringPreferencesKey("practice_platform_scope")
    val PRACTICE_MIN_DIFFICULTY = intPreferencesKey("practice_min_difficulty")
    val PRACTICE_MAX_DIFFICULTY = intPreferencesKey("practice_max_difficulty")
    val PRACTICE_AUTO_SCALE_TO_RATING = booleanPreferencesKey("practice_auto_scale_to_rating")
    val PRACTICE_SKIP_ATTEMPTED = booleanPreferencesKey("practice_skip_attempted")
    val PRACTICE_INCLUDED_TAGS = stringSetPreferencesKey("practice_included_tags")
    val PRACTICE_EXCLUDED_TAGS = stringSetPreferencesKey("practice_excluded_tags")

    // Revisit
    val SHOW_REVISIT_SECTION = booleanPreferencesKey("show_revisit_section")
    val REVISIT_COUNT = intPreferencesKey("revisit_count")
    val REVISIT_MIN_DIFFICULTY = intPreferencesKey("revisit_min_difficulty")
    val REVISIT_MAX_DIFFICULTY = intPreferencesKey("revisit_max_difficulty")
    val REVISIT_ORDER = stringPreferencesKey("revisit_order")

    // Practice Reminder (Type 6)
    val PRACTICE_REMINDER_ENABLED = booleanPreferencesKey("practice_reminder_enabled")
    val PRACTICE_REMINDER_HOUR = intPreferencesKey("practice_reminder_hour")
    val PRACTICE_REMINDER_MINUTE = intPreferencesKey("practice_reminder_minute")
    val PRACTICE_REMINDER_DAYS = stringSetPreferencesKey("practice_reminder_days")

    // Motion & Haptics
    val EXPRESSIVE_ANIMATIONS_ENABLED = booleanPreferencesKey("expressive_animations_enabled")
    val ANIMATION_FEEL = stringPreferencesKey("animation_feel")
    val HAPTIC_INTENSITY = stringPreferencesKey("haptic_intensity")

    // Contest Auto-Bell
    val AUTO_BELL_REGISTERED_CONTESTS = booleanPreferencesKey("auto_bell_registered_contests")

    // Contest Order Practice Ladder
    val PRACTICE_SOURCE_MODE = stringPreferencesKey("practice_source_mode")
    val HAS_COMPLETED_CONTEST_PRACTICE_SETUP = booleanPreferencesKey("has_completed_contest_practice_setup")
    val CONTEST_LADDER_CATEGORIES = stringSetPreferencesKey("contest_ladder_categories")
    val ACTIVE_CONTEST_LADDER_CATEGORY = stringPreferencesKey("active_contest_ladder_category")
    val CONTEST_LADDER_CURSORS_JSON = stringPreferencesKey("contest_ladder_cursors_json")
    val PARTICIPATED_CONTEST_POLICY = stringPreferencesKey("participated_contest_policy")
    val PARTIALLY_SOLVED_CONTEST_POLICY = stringPreferencesKey("partially_solved_contest_policy")
    val HIDE_SOLVED_IN_CONTEST_LADDER = booleanPreferencesKey("hide_solved_in_contest_ladder")
    val CF_PARTICIPATED_CONTEST_IDS = stringSetPreferencesKey("cf_participated_contest_ids")
}
