package com.savagetomato.ice.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class UpdatePreferences(
    val channel: String? = null,
    val checkOnStartup: Boolean = true,
    val automaticDownload: Boolean = false,
    val wifiOnly: Boolean = true,
    val saveCrashes: Boolean = true
) {
    fun migrated(): UpdatePreferences = when (channel) {
        "STABLE" -> copy(channel = "RELEASE")
        "ALPHA", "BETA", "RC" -> copy(channel = "PRERELEASE")
        else -> this
    }
}
