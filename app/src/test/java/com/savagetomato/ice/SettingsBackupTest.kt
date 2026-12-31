package com.savagetomato.ice

import com.savagetomato.ice.data.preferences.AnimationFeel
import com.savagetomato.ice.data.preferences.HapticIntensity
import com.savagetomato.ice.data.preferences.PracticePlatformScope
import com.savagetomato.ice.data.preferences.RevisitOrder
import com.savagetomato.ice.domain.model.AcCategory
import com.savagetomato.ice.domain.model.AutoSyncFrequency
import com.savagetomato.ice.domain.model.CfCategory
import com.savagetomato.ice.domain.model.LinkOpenMode
import com.savagetomato.ice.domain.model.ReminderLeadTime
import com.savagetomato.ice.domain.model.SettingsBackupCodec
import com.savagetomato.ice.domain.model.SyncMode
import com.savagetomato.ice.domain.model.ThemeMode
import com.savagetomato.ice.domain.model.ThemePalette
import com.savagetomato.ice.domain.model.TimeFormatPreference
import com.savagetomato.ice.domain.model.UserSettings
import com.savagetomato.ice.domain.model.UpdatePreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupTest {

    @Test
    fun olderLadderFieldsDoNotPreventRestoringSmartMixSettings() {
        val json = """
            {"schemaVersion":1,"practiceQuestionCount":7,"practiceSourceMode":"CONTEST_ORDER",
            "contestLadderCategories":["CF_DIV_2"],"contestCategoryCursors":{"CF_DIV_2":{"currentContestId":"cf_1"}}}
        """.trimIndent()
        assertEquals(7, SettingsBackupCodec.decode(json).getOrThrow().toUserSettings().practiceQuestionCount)
    }

    @Test
    fun defaultSettingsUseGlacialIceAndLiveUpdates() {
        val defaults = UserSettings()
        assertFalse(defaults.dynamicColor)
        assertEquals(ThemePalette.GLACIAL_ICE, defaults.themePalette)
        assertTrue(defaults.liveUpdatesEnabled)
    }

    @Test
    fun backupRoundTripPreservesAllSettings() {
        val original = UserSettings(
            cfHandle = "tourist",
            acHandle = "rng_58",
            themeMode = ThemeMode.DARK,
            dynamicColor = false,
            themePalette = ThemePalette.AURORA_MINT,
            reminderLeadTime = ReminderLeadTime.ONE_HOUR,
            liveNotificationsEnabled = false,
            liveUpdatesEnabled = false,
            eligible24hReminderEnabled = false,
            eligible30mReminderEnabled = true,
            dailyDigestEnabled = true,
            dailyDigestHour = 7,
            dailyDigestMinute = 45,
            contestStartedAlertEnabled = false,
            hapticsEnabled = false,
            blurredNavBar = false,
            rememberPracticeFilters = true,
            showProblemDifficultyByDefault = false,
            linkOpenMode = LinkOpenMode.EXTERNAL_BROWSER,
            timeFormatPreference = TimeFormatPreference.HOUR_24,
            cfCategoryOrder = CfCategory.entries.reversed(),
            acCategoryOrder = AcCategory.entries.reversed(),
            savedPracticeFilterJson = "{\"platform\":\"ATCODER\"}",
            syncMode = SyncMode.AUTO,
            autoSyncFrequency = AutoSyncFrequency.TWELVE_HOURS,
            syncWifiOnly = true,
            updates = UpdatePreferences("PRERELEASE", checkOnStartup = false, automaticDownload = true,
                wifiOnly = false, saveCrashes = false),
            lastSyncedMillis = 123456789L,
            hapticIntensity = HapticIntensity.CRISP,
            expressiveAnimationsEnabled = false,
            animationFeel = AnimationFeel.SNAPPY,
            practiceQuestionCount = 6,
            practicePlatformScope = PracticePlatformScope.CF,
            practiceMinDifficulty = 1100,
            practiceMaxDifficulty = 2100,
            practiceAutoScaleToRating = false,
            practiceSkipAttempted = true,
            practiceIncludedTags = setOf("dp", "graphs"),
            practiceExcludedTags = setOf("geometry"),
            showRevisitSection = false,
            revisitCount = 5,
            revisitMinDifficulty = 900,
            revisitMaxDifficulty = 2200,
            revisitOrder = RevisitOrder.HARDEST,
            practiceReminderEnabled = false,
            practiceReminderHour = 21,
            practiceReminderMinute = 15,
            practiceReminderDays = setOf(1, 3, 5),
        )

        val encoded = SettingsBackupCodec.encode(original)
        val decoded = SettingsBackupCodec.decode(encoded).getOrThrow()
        val restored = decoded.toUserSettings(existingLastSyncedMillis = 999L)

        assertEquals(original.cfHandle, restored.cfHandle)
        assertEquals(original.acHandle, restored.acHandle)
        assertEquals(original.themeMode, restored.themeMode)
        assertEquals(original.dynamicColor, restored.dynamicColor)
        assertEquals(original.themePalette, restored.themePalette)
        assertEquals(original.reminderLeadTime, restored.reminderLeadTime)
        assertEquals(original.liveNotificationsEnabled, restored.liveNotificationsEnabled)
        assertEquals(original.liveUpdatesEnabled, restored.liveUpdatesEnabled)
        assertEquals(original.eligible24hReminderEnabled, restored.eligible24hReminderEnabled)
        assertEquals(original.eligible30mReminderEnabled, restored.eligible30mReminderEnabled)
        assertEquals(original.dailyDigestEnabled, restored.dailyDigestEnabled)
        assertEquals(original.dailyDigestHour, restored.dailyDigestHour)
        assertEquals(original.dailyDigestMinute, restored.dailyDigestMinute)
        assertEquals(original.contestStartedAlertEnabled, restored.contestStartedAlertEnabled)
        assertEquals(original.hapticsEnabled, restored.hapticsEnabled)
        assertEquals(original.blurredNavBar, restored.blurredNavBar)
        assertEquals(original.rememberPracticeFilters, restored.rememberPracticeFilters)
        assertEquals(original.showProblemDifficultyByDefault, restored.showProblemDifficultyByDefault)
        assertEquals(original.linkOpenMode, restored.linkOpenMode)
        assertEquals(original.timeFormatPreference, restored.timeFormatPreference)
        assertEquals(original.cfCategoryOrder, restored.cfCategoryOrder)
        assertEquals(original.acCategoryOrder, restored.acCategoryOrder)
        assertEquals(original.savedPracticeFilterJson, restored.savedPracticeFilterJson)
        assertEquals(original.syncMode, restored.syncMode)
        assertEquals(original.autoSyncFrequency, restored.autoSyncFrequency)
        assertEquals(original.syncWifiOnly, restored.syncWifiOnly)
        assertEquals(original.updates, restored.updates)
        assertEquals(999L, restored.lastSyncedMillis)
        assertEquals(original.hapticIntensity, restored.hapticIntensity)
        assertEquals(original.expressiveAnimationsEnabled, restored.expressiveAnimationsEnabled)
        assertEquals(original.animationFeel, restored.animationFeel)
        assertEquals(original.practiceQuestionCount, restored.practiceQuestionCount)
        assertEquals(original.practicePlatformScope, restored.practicePlatformScope)
        assertEquals(original.practiceMinDifficulty, restored.practiceMinDifficulty)
        assertEquals(original.practiceMaxDifficulty, restored.practiceMaxDifficulty)
        assertEquals(original.practiceAutoScaleToRating, restored.practiceAutoScaleToRating)
        assertEquals(original.practiceSkipAttempted, restored.practiceSkipAttempted)
        assertEquals(original.practiceIncludedTags, restored.practiceIncludedTags)
        assertEquals(original.practiceExcludedTags, restored.practiceExcludedTags)
        assertEquals(original.showRevisitSection, restored.showRevisitSection)
        assertEquals(original.revisitCount, restored.revisitCount)
        assertEquals(original.revisitMinDifficulty, restored.revisitMinDifficulty)
        assertEquals(original.revisitMaxDifficulty, restored.revisitMaxDifficulty)
        assertEquals(original.revisitOrder, restored.revisitOrder)
        assertEquals(original.practiceReminderEnabled, restored.practiceReminderEnabled)
        assertEquals(original.practiceReminderHour, restored.practiceReminderHour)
        assertEquals(original.practiceReminderMinute, restored.practiceReminderMinute)
        assertEquals(original.practiceReminderDays, restored.practiceReminderDays)

    }

    @Test
    fun decodeRejectsMalformedJson() {
        val result = SettingsBackupCodec.decode("not valid json")
        assertTrue(result.isFailure)
    }

    @Test
    fun decodeToleratesPartialJsonAndFillsMissingCategories() {
        val partialJson = """
            {
              "schemaVersion": 1,
              "practicePlatformScope": "AC",
              "cfHandle": "benq",
              "linkOpenMode": "EXTERNAL_BROWSER",
              "timeFormatPreference": "HOUR_12",
              "syncWifiOnly": true,
              "cfCategoryOrder": ["DIV_2", "INVALID_CATEGORY"]
            }
        """.trimIndent()

        val backup = SettingsBackupCodec.decode(partialJson).getOrThrow()
        val restored = backup.toUserSettings()

        assertEquals("benq", restored.cfHandle)
        assertEquals(LinkOpenMode.EXTERNAL_BROWSER, restored.linkOpenMode)
        assertEquals(TimeFormatPreference.HOUR_12, restored.timeFormatPreference)
        assertTrue(restored.syncWifiOnly)
        assertEquals(CfCategory.DIV_2, restored.cfCategoryOrder.first())
        assertEquals(CfCategory.entries.size, restored.cfCategoryOrder.size)
        assertEquals(AcCategory.entries, restored.acCategoryOrder)
    }
}
