package com.savagetomato.ice.data.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey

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

}
