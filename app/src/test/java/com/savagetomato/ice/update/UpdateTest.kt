package com.savagetomato.ice.update

import com.savagetomato.ice.BuildConfig
import com.savagetomato.ice.diagnostics.CrashReport
import com.savagetomato.ice.diagnostics.CrashReports
import com.savagetomato.ice.domain.model.SettingsBackupCodec
import com.savagetomato.ice.domain.model.UpdatePreferences
import com.savagetomato.ice.ui.settings.noteText
import androidx.compose.ui.text.SpanStyle
import java.io.IOException
import org.junit.Assert.*
import org.junit.Test

class UpdateTest {
    @Test fun transportFailuresRetryButInvalidApksAndFullStorageDoNot() {
        assertNull(downloadFailure(IOException("lost connection"), 0))
        assertNull(downloadFailure(IOException("timeout"), 1))
        assertNotNull(downloadFailure(IOException("timeout"), 2))
        assertTrue(downloadFailure(IOException("ENOSPC"), 0)!!.contains("space"))
        assertTrue(downloadFailure(IllegalArgumentException(), 0)!!.contains("verification"))
        assertNotNull(downloadFailure(javax.net.ssl.SSLException("TLS"), 0))
    }

    @Test fun notesKeepCodeLiteralAndLinkOnlyWebReferences() {
        val note = noteText("**Fix** `#5` and #42 [notes](https://github.com/sidd-exe/Ice) [bad](file:///tmp)", SpanStyle()) {}
        assertEquals("Fix #5 and #42 notes [bad](file:///tmp)", note.text)
        assertEquals(2, note.getLinkAnnotations(0, note.length).size)
        assertEquals("https://github.com/sidd-exe/Ice/issues/42",
            (note.getLinkAnnotations(0, note.length).first().item as androidx.compose.ui.text.LinkAnnotation.Url).url)
    }

    private fun release(tag: String) = Release(tag, emptyList(), "2026-12-13")
    private val installed = Version.parse("1.0.0-alpha.1")!!

    @Test fun githubFlagSelectsStreamAndVersionsAreComparedNumerically() {
        val releases = listOf(
            release("v1.0.1-alpha.10").copy(prerelease = true), release("v1.0.0"),
            release("v1.0.1-rc.1").copy(prerelease = true), release("unrecognized"),
            release("v2.0.0").copy(draft = true), release("v2.0.1").copy(prerelease = true)
        )
        assertEquals("v1.0.0", releases.newest(Channel.RELEASE, installed)?.tag_name)
        assertEquals("v2.0.1", releases.newest(Channel.PRERELEASE, installed)?.tag_name)
        assertNull(releases.newest(Channel.RELEASE, Version.parse("1.0.1-beta.1")!!))
        assertNull(releases.newest(Channel.PRERELEASE, Version.parse("2.0.1")!!))
        val markedFinal = listOf(release("v1.0.1-beta.10"), release("v1.0.1-beta.9"))
        for (channel in Channel.entries) {
            assertEquals("v1.0.1-beta.10", markedFinal.newest(channel, installed)?.tag_name)
        }
    }

    @Test fun oldBackupChannelsMigrateWithoutResettingDownloadConsent() {
        for (old in listOf("ALPHA", "BETA", "RC", "STABLE")) {
            val json = """{"updates":{"channel":"$old","wifiOnly":false,"checkOnStartup":false}}"""
            val pref = SettingsBackupCodec.decode(json).getOrThrow().toUserSettings(null).updates
            assertEquals(if (old == "STABLE") "RELEASE" else "PRERELEASE", pref.channel)
            assertFalse(pref.wifiOnly || pref.checkOnStartup || pref.automaticDownload)
        }
        assertEquals(Channel.PRERELEASE, UpdatePreferences().selectedChannel("1.0.0-rc.2"))
        assertEquals(Channel.RELEASE, UpdatePreferences().selectedChannel("1.0.0"))
    }

    @Test fun officialReleasesRequireMatchingApkAndDigest() {
        val hash = "f".repeat(64)
        for (version in listOf("1.2.3-alpha.1", "1.2.3-beta.1", "1.2.3-rc.1", "1.2.3")) {
            val release = release("v$version").copy(assets = listOf(Asset("Ice-v$version.apk", 1234, "sha256:$hash")))
            val update = release.update()
            assertEquals(version, update.version)
            assertEquals("2026-12-13", update.date)
            assertEquals("https://github.com/sidd-exe/Ice/releases/download/v$version/Ice-v$version.apk", update.url)
            assertEquals(hash, update.hash)
            assertThrows(NoSuchElementException::class.java) {
                release.copy(assets = listOf(Asset("Other.apk", 1234, "sha256:$hash"))).update()
            }
        }
        assertThrows(IllegalArgumentException::class.java) { release("unrecognized").update() }
        val bad = release("v1.0.0").copy(assets = listOf(Asset("Ice-v1.0.0.apk", 10, null)))
        assertThrows(IllegalArgumentException::class.java) { bad.update() }
    }

    @Test fun onlyAcceptNewBuildFromExactPackageAndSignerSet() {
        fun accepts(id: String = BuildConfig.APPLICATION_ID, code: Long = 5, keys: Set<String> = setOf("key")) =
            validUpgrade(id, "1.0.0", code, keys, "1.0.0", 4, setOf("key"))
        assertTrue(accepts())
        assertFalse(accepts(id = "other"))
        assertFalse(accepts(code = 4))
        assertFalse(accepts(code = 3))
        assertFalse(accepts(keys = setOf("other")))
        assertFalse(accepts(keys = setOf("key", "extra")))
    }

    @Test fun crashReportOmitsPrivateMessagesAndFileNamesAndBoundsIssueUrl() {
        val error = IllegalArgumentException("secret handle", IllegalStateException("secret token"))
        error.stackTrace = arrayOf(StackTraceElement("ice.Screen", "open", "/secret/path", 32))
        val trace = CrashReports.trace(error)
        assertTrue(trace.contains("ice.Screen.open(:32)"))
        assertTrue(trace.contains("IllegalStateException"))
        assertFalse(trace.contains("secret"))
        val url = CrashReport(1, trace.repeat(50), true).issueUrl()
        assertTrue(url.contains("template=crash_report.yml"))
        assertTrue(url.contains("clipboard"))
        assertTrue(url.length < 2000)
    }
}
