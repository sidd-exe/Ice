package com.savagetomato.ice.domain.model

enum class Platform {
    CODEFORCES,
    ATCODER
}

enum class PlatformFilter {
    ALL,
    CODEFORCES,
    ATCODER
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class ThemePalette(val displayName: String) {
    GLACIAL_ICE("Glacial Ice"),
    AURORA_MINT("Aurora Mint"),
    VIOLET_NEBULA("Violet Nebula"),
    SUNSET_CORAL("Sunset Coral"),
    SOLAR_AMBER("Solar Amber"),
    SAKURA_ROSE("Sakura Rose"),
    EMERALD_PINE("Emerald Pine"),
    MIDNIGHT_COBALT("Midnight Cobalt"),
    CRIMSON_BERRY("Crimson Berry"),
    MATCHA_SAGE("Matcha Sage"),
    FOREST_SAGE("Forest Sage"),
    MONOCHROME_SLATE("Monochrome Slate");

    companion object {
        fun fromName(name: String?): ThemePalette =
            entries.find { it.name == name } ?: GLACIAL_ICE
    }
}

enum class ReminderLeadTime(val minutes: Long, val label: String) {
    FIFTEEN_MIN(15, "15 min"),
    THIRTY_MIN(30, "30 min"),
    ONE_HOUR(60, "1 hour"),
    THREE_HOURS(180, "3 hours");

    companion object {
        fun fromMinutes(minutes: Long): ReminderLeadTime =
            entries.find { it.minutes == minutes } ?: THIRTY_MIN
    }
}

enum class SyncMode(val label: String) {
    MANUAL("Manual"),
    ON_APP_OPEN("On App Open"),
    AUTO("Auto Sync");

    companion object {
        fun fromName(name: String?): SyncMode =
            entries.find { it.name == name } ?: ON_APP_OPEN
    }
}

enum class AutoSyncFrequency(val hours: Long, val label: String) {
    ONE_HOUR(1, "1h"),
    THREE_HOURS(3, "3h"),
    SIX_HOURS(6, "6h"),
    TWELVE_HOURS(12, "12h"),
    TWENTY_FOUR_HOURS(24, "24h");

    companion object {
        fun fromHours(hours: Long?): AutoSyncFrequency =
            entries.find { it.hours == hours } ?: SIX_HOURS
    }
}

enum class LinkOpenMode(val label: String) {
    IN_APP_TAB("In-App Tab"),
    EXTERNAL_BROWSER("External Browser");

    companion object {
        fun fromName(name: String?): LinkOpenMode =
            entries.find { it.name == name } ?: IN_APP_TAB
    }
}

enum class TimeFormatPreference(val label: String) {
    SYSTEM("System"),
    HOUR_12("12-hour"),
    HOUR_24("24-hour");

    companion object {
        fun fromName(name: String?): TimeFormatPreference =
            entries.find { it.name == name } ?: SYSTEM
    }
}
