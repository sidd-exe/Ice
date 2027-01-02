package com.savagetomato.ice.update

import android.content.Context
import android.util.AtomicFile
import com.savagetomato.ice.BuildConfig
import com.savagetomato.ice.di.EnglishClient
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Query
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

private interface ReleasesApi {
    @Headers("Cache-Control: no-cache")
    @GET("repos/sidd-exe/Ice/releases?per_page=100")
    suspend fun releases(@Query("page") page: Int): List<Release>
}

@Serializable
internal data class Snapshot(val key: String, val checked: Long, val update: Update?)

@Singleton
internal class UpdateRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    @EnglishClient client: OkHttpClient,
    private val json: Json
) {
    private val api by lazy {
        Retrofit.Builder().baseUrl("https://api.github.com/").client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build().create(ReleasesApi::class.java)
    }
    private val cache by lazy { AtomicFile(File(context.noBackupFilesDir, "release-check.json")) }
    private val skipped get() = File(context.noBackupFilesDir, "skipped-update")

    suspend fun skip(update: Update) = withContext(Dispatchers.IO) { skipped.writeText(update.hash) }

    suspend fun isSkipped(update: Update) = withContext(Dispatchers.IO) {
        skipped.exists() && skipped.readText() == update.hash
    }

    private fun key(channel: Channel) = "${BuildConfig.VERSION_CODE}:$channel"

    // Keep the last candidate available for notification taps, even offline or with checks disabled.
    suspend fun cached(channel: Channel): Snapshot? = withContext(Dispatchers.IO) {
        runCatching { json.decodeFromString<Snapshot>(cache.readFully().decodeToString()) }
            .getOrNull()?.takeIf { it.key == key(channel) }
    }

    suspend fun check(
        channel: Channel,
        activeDownload: Snapshot?,
        installedVersion: String = BuildConfig.VERSION_NAME
    ): Snapshot = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val installed = requireNotNull(Version.parse(installedVersion))
        var page = 1
        var candidate: Release?
        do {
            val releases = api.releases(page++)
            candidate = releases.newest(channel, installed)
        } while (candidate == null && releases.size == 100)
        val update = candidate?.update()
        // Keep the work identity recoverable across process death until the transfer finishes.
        if (activeDownload != null && activeDownload.update != update) return@withContext activeDownload
        val snapshot = Snapshot(key(channel), now, update)
        val output = cache.startWrite()
        try {
            output.write(json.encodeToString(snapshot).encodeToByteArray())
            cache.finishWrite(output)
        } catch (e: Exception) {
            cache.failWrite(output)
            throw e
        }
        snapshot
    }
}
