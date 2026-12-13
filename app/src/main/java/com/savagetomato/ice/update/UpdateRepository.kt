package com.savagetomato.ice.update

import android.content.Context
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

    @Headers("Cache-Control: no-cache")
    @GET("repos/sidd-exe/Ice/releases/tags/nightly")
    suspend fun nightly(): Release

    @Headers("Cache-Control: no-cache")
    @GET("https://github.com/sidd-exe/Ice/releases/download/nightly/nightly.json")
    suspend fun metadata(): Nightly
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
    private val cache get() = File(context.cacheDir, "update.json")
    private val skipped get() = File(context.noBackupFilesDir, "skipped-update")

    suspend fun skip(update: Update) = withContext(Dispatchers.IO) { skipped.writeText(update.hash) }

    suspend fun isSkipped(update: Update) = withContext(Dispatchers.IO) {
        skipped.exists() && skipped.readText() == update.hash
    }

    suspend fun nightly() = withContext(Dispatchers.IO) { api.nightly().update(api.metadata()) }

    suspend fun check(channel: Channel, manual: Boolean): Snapshot = withContext(Dispatchers.IO) {
        val key = "${BuildConfig.VERSION_CODE}:$channel"
        val now = System.currentTimeMillis()
        if (!manual) {
            val saved = runCatching { json.decodeFromString<Snapshot>(cache.readText()) }.getOrNull()
            if (saved?.key == key && now - saved.checked in 0 until 6 * 3600_000L) return@withContext saved
        }
        val update = if (isNightly) {
            nightly().takeIf { it.code!! > BuildConfig.VERSION_CODE }
        } else {
            val installed = requireNotNull(Version.parse(BuildConfig.VERSION_NAME))
            var page = 1
            var candidate: Release?
            do {
                val releases = api.releases(page++)
                candidate = releases.newest(channel, installed)
            } while (candidate == null && releases.size == 100)
            candidate?.update()
        }
        Snapshot(key, now, update).also { cache.writeText(json.encodeToString(it)) }
    }
}
