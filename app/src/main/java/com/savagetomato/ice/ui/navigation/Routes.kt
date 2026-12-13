package com.savagetomato.ice.ui.navigation

import com.savagetomato.ice.domain.model.Platform

object IceRoutes {
    // Dashboard Tab Stack
    const val DASHBOARD_ROOT = "dashboard/root"
    const val PLATFORM_INSIGHTS = "dashboard/insights/{platform}"
    fun platformInsights(platform: Platform): String = "dashboard/insights/${platform.name}"

    // Practice Tab Stack
    const val PRACTICE_REVISIT = "practice/revisit"
    const val PRACTICE_ROOT = "practice/root"
    const val PRACTICE_SETTINGS = "practice/settings"
    const val PRACTICE_REPORT = "practice/report"

    // Contests Tab Stack
    const val CONTESTS_ROOT = "contests/root"

    // Settings Tab Stack
    const val SETTINGS_ROOT = "settings/root"
    const val SETTINGS_ACCOUNTS = "settings/accounts"
    const val SETTINGS_APPEARANCE = "settings/appearance"
    const val SETTINGS_NOTIFICATIONS = "settings/notifications"
    const val SETTINGS_PRACTICE_CONTESTS = "settings/practice_contests"
    const val SETTINGS_PRACTICE_GENERATOR = "settings/practice_generator"
    const val SETTINGS_DATA_SYNC = "settings/data_sync"
    const val SETTINGS_ABOUT = "settings/about"
    const val SETTINGS_UPDATES = "settings/updates"
    const val SETTINGS_NIGHTLY = "settings/nightly"
    const val SETTINGS_DIAGNOSTICS = "settings/diagnostics"
    const val SETTINGS_DEBUG = "settings/debug"

    // Deep-link extras
    const val EXTRA_NAV_DESTINATION = "extra_nav_destination"
    const val DEST_DASHBOARD = "dashboard"
    const val EXTRA_DASHBOARD_CARD = "dashboard_card"
    const val DEST_PRACTICE = "practice"
    const val DEST_CONTESTS = "contests"
}
