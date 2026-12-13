package com.savagetomato.ice.update

import com.savagetomato.ice.BuildConfig
import com.savagetomato.ice.domain.model.UpdatePreferences
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal val isNightly = BuildConfig.BUILD_TYPE == "nightly"

internal enum class Channel(val label: String, val description: String) {
    ALPHA("Alpha", "All releases, including early experiments"),
    BETA("Beta", "Beta builds, release candidates and stable releases"),
    RC("Release candidate", "Final testing builds and stable releases"),
    STABLE("Stable", "Only stable releases")
}

internal fun UpdatePreferences.selectedChannel() =
    Channel.entries.find { it.name == channel } ?: Version.parse(BuildConfig.VERSION_NAME)?.channel ?: Channel.STABLE

internal data class Version(
    val major: Int, val minor: Int, val patch: Int, val channel: Channel, val sequence: Int
) : Comparable<Version> {
    override fun compareTo(other: Version) = compareValuesBy(
        this, other, Version::major, Version::minor, Version::patch, Version::channel, Version::sequence
    )

    companion object {
        private val pattern = Regex("""(\d+)\.(\d+)\.(\d+)(?:-(alpha|beta|rc)(?:\.(\d+))?)?""")
        fun parse(name: String): Version? {
            val (major, minor, patch, suffix, number) = pattern.matchEntire(name)?.destructured ?: return null
            return Version(
                major.toIntOrNull() ?: return null, minor.toIntOrNull() ?: return null,
                patch.toIntOrNull() ?: return null, Channel.valueOf(suffix.ifEmpty { "stable" }.uppercase()),
                number.ifEmpty { "0" }.toIntOrNull() ?: return null
            )
        }
    }
}

@Serializable
internal data class Asset(val name: String, val size: Long, val digest: String? = null)

@Serializable
internal data class Release(
    val tag_name: String, val assets: List<Asset>, val published_at: String?,
    val body: String? = null, val draft: Boolean = false, val prerelease: Boolean = false
)

internal fun List<Release>.newest(channel: Channel, installed: Version): Release? =
    mapNotNull { release ->
        if (release.draft || !release.tag_name.startsWith("v")) return@mapNotNull null
        val version = Version.parse(release.tag_name.drop(1)) ?: return@mapNotNull null
        if (version <= installed || version.channel < channel ||
            (release.prerelease && version.channel == Channel.STABLE)) return@mapNotNull null
        version to release
    }.maxByOrNull { it.first }?.second

@Serializable
internal data class Update(
    val version: String, val code: Int?, val asset: Asset, val date: String, val notes: String
) {
    val hash get() = asset.digest.orEmpty().removePrefix("sha256:")
    val tag get() = if (code != null) "nightly" else "v$version"
    val url get() = "https://github.com/sidd-exe/Ice/releases/download/$tag/${asset.name}"
}

@Serializable
internal data class Nightly(val version: String, val code: Int, val apk: String, val sha256: String)

internal fun Release.update(nightly: Nightly? = null): Update {
    val name = nightly?.apk ?: "Ice-$tag_name.apk"
    require(name.matches(Regex("""Ice-[a-zA-Z0-9.-]+\.apk""")))
    val asset = assets.single { it.name == name }
    require(asset.size in 1..256L * 1024 * 1024 && asset.digest?.matches(Regex("sha256:[a-f0-9]{64}")) == true)
    val date = if (nightly != null) {
        require(tag_name == "nightly" && nightly.code > 0 && asset.digest == "sha256:${nightly.sha256}")
        val pattern = Regex("""\d+\.\d+\.\d+-nightly\.(\d{8})\+([a-f0-9]{7,40})""")
        val (day, sha) = requireNotNull(pattern.matchEntire(nightly.version)).destructured
        require(name == "Ice-Nightly-$day-$sha.apk")
        LocalDate.parse(day, DateTimeFormatter.BASIC_ISO_DATE).toString()
    } else requireNotNull(published_at).take(10)
    return Update(nightly?.version ?: tag_name.drop(1), nightly?.code, asset, date,
        body.orEmpty().take(6000))
}
