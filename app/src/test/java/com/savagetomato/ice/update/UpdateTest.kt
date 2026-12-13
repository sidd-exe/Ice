package com.savagetomato.ice.update

import com.savagetomato.ice.BuildConfig
import com.savagetomato.ice.diagnostics.CrashReport
import com.savagetomato.ice.diagnostics.CrashReports
import org.junit.Assert.*
import org.junit.Test

class UpdateTest {
    private fun release(tag: String) = Release(tag, emptyList(), "2026-12-13")
    private val installed = Version.parse("1.0.0-alpha.1")!!

    @Test fun channelIsAMinimumStabilityAndNumbersAreComparedNumerically() {
        val releases = listOf(
            release("v1.0.1-alpha.10"), release("v1.0.1-alpha.9"), release("v1.0.0"),
            release("v1.0.1-beta.1"), release("v1.0.1-rc.1"), release("nightly"),
            release("v2.0.0").copy(draft = true), release("v2.0.1").copy(prerelease = true)
        )
        assertEquals("v1.0.0", releases.newest(Channel.STABLE, installed)?.tag_name)
        for (channel in listOf(Channel.ALPHA, Channel.BETA, Channel.RC)) {
            assertEquals("v1.0.1-rc.1", releases.newest(channel, installed)?.tag_name)
        }
        val alphas = releases.take(2)
        assertNull(alphas.newest(Channel.BETA, installed))
        assertEquals("v1.0.1-alpha.10", alphas.newest(Channel.ALPHA, installed)?.tag_name)
        assertNull(releases.newest(Channel.STABLE, Version.parse("1.0.1-beta.1")!!))
        assertNull(releases.newest(Channel.ALPHA, Version.parse("1.0.1-rc.1")!!))
    }

    @Test fun rollingReleaseRequiresMatchingMetadataAndUsesBuildDate() {
        val hash = "f".repeat(64)
        val metadata = Nightly("1.2.3-nightly.20261214+a0965e3", 123, "Ice-Nightly-20261214-a0965e3.apk", hash)
        val release = release("nightly").copy(assets = listOf(Asset(metadata.apk, 1234, "sha256:$hash")))
        assertEquals("2026-12-14", release.update(metadata).date)
        assertThrows(IllegalArgumentException::class.java) { release.update(metadata.copy(sha256 = "bad")) }
        assertThrows(IllegalArgumentException::class.java) { release.update(metadata.copy(version = "1.2.3")) }
        val bad = release("v1.0.0").copy(assets = listOf(Asset("Ice-v1.0.0.apk", 10, null)))
        assertThrows(IllegalArgumentException::class.java) { bad.update() }
    }

    @Test fun onlyAcceptNewBuildFromExactPackageAndSignerSet() {
        fun accepts(id: String = BuildConfig.APPLICATION_ID, code: Long = 5, keys: Set<String> = setOf("key")) =
            validUpgrade(id, "1.0.0", code, keys, "1.0.0", 0, 4, setOf("key"))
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
