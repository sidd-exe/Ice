package com.savagetomato.ice.update

import com.savagetomato.ice.BuildConfig
import com.savagetomato.ice.domain.model.UpdatePreferences
import kotlinx.serialization.Serializable

internal enum class Channel(val label: String, val description: String) {
    RELEASE("Release", "Official releases only. Recommended for everyday use."),
    PRERELEASE("Pre-release", "Get early builds as well as regular releases. Some features may be unstable.")
}

internal fun UpdatePreferences.selectedChannel(installed: String = BuildConfig.VERSION_NAME): Channel {
    val saved = migrated().channel
    return Channel.entries.find { it.name == saved }
        ?: if (Version.parse(installed)?.stage?.let { it < 3 } == true) Channel.PRERELEASE else Channel.RELEASE
}

internal data class Version(
    val major: Int, val minor: Int, val patch: Int, val stage: Int, val sequence: Int
) : Comparable<Version> {
    override fun compareTo(other: Version) = compareValuesBy(
        this, other, Version::major, Version::minor, Version::patch, Version::stage, Version::sequence
    )

    companion object {
        private val pattern = Regex("""(\d+)\.(\d+)\.(\d+)(?:-(alpha|beta|rc)(?:\.(\d+))?)?""")
        fun parse(name: String): Version? {
            val (major, minor, patch, suffix, number) = pattern.matchEntire(name)?.destructured ?: return null
            return Version(
                major.toIntOrNull() ?: return null, minor.toIntOrNull() ?: return null,
                patch.toIntOrNull() ?: return null, listOf("alpha", "beta", "rc", "").indexOf(suffix),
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
        if (version <= installed || (release.prerelease && channel == Channel.RELEASE)) return@mapNotNull null
        version to release
    }.maxByOrNull { it.first }?.second

@Serializable
internal data class Update(
    val version: String, val asset: Asset, val date: String, val notes: String, val prerelease: Boolean
) {
    val hash get() = asset.digest.orEmpty().removePrefix("sha256:")
    val tag get() = "v$version"
    val url get() = apkUrl(version)
}

internal fun apkUrl(version: String) =
    "https://github.com/sidd-exe/Ice/releases/download/v$version/Ice-v$version.apk"

internal fun Release.update(): Update {
    require(tag_name.startsWith("v") && Version.parse(tag_name.drop(1)) != null)
    val name = "Ice-$tag_name.apk"
    require(name.matches(Regex("""Ice-[a-zA-Z0-9.-]+\.apk""")))
    val asset = assets.single { it.name == name }
    require(asset.size in 1..256L * 1024 * 1024 && asset.digest?.matches(Regex("sha256:[a-f0-9]{64}")) == true)
    return Update(tag_name.drop(1), asset, requireNotNull(published_at).take(10),
        body.orEmpty().take(24000), prerelease)
}
