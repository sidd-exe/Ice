package com.savagetomato.ice.di

import android.content.Context
import com.savagetomato.ice.BuildConfig
import com.savagetomato.ice.data.remote.AtCoderApi
import com.savagetomato.ice.data.remote.AtCoderContestScraper
import com.savagetomato.ice.data.remote.CodeforcesApi
import com.savagetomato.ice.data.remote.CodeforcesEnglishInterceptor
import com.savagetomato.ice.data.remote.EnglishHeaderInterceptor
import com.savagetomato.ice.data.remote.KenkooooApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun json(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun client(@ApplicationContext context: Context): OkHttpClient = OkHttpClient.Builder()
        .cache(Cache(File(context.cacheDir, "ice_http_cache"), 20L * 1024L * 1024L))
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            }
        )
        .build()

    @Provides
    @Singleton
    @CodeforcesClient
    fun codeforcesClient(client: OkHttpClient): OkHttpClient = client.newBuilder()
        .addInterceptor(CodeforcesEnglishInterceptor())
        .build()

    @Provides
    @Singleton
    @EnglishClient
    fun englishClient(client: OkHttpClient): OkHttpClient = client.newBuilder()
        .addInterceptor(EnglishHeaderInterceptor())
        .build()

    private val jsonMediaType = "application/json".toMediaType()

    private fun retrofit(url: String, client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(url)
        .client(client)
        .addConverterFactory(json.asConverterFactory(jsonMediaType))
        .build()

    @Provides
    @Singleton
    fun codeforcesApi(@CodeforcesClient client: OkHttpClient, json: Json): CodeforcesApi =
        retrofit("https://codeforces.com/", client, json).create(CodeforcesApi::class.java)

    @Provides
    @Singleton
    fun atCoderApi(@EnglishClient client: OkHttpClient, json: Json): AtCoderApi =
        retrofit("https://atcoder.jp/", client, json).create(AtCoderApi::class.java)

    @Provides
    @Singleton
    fun kenkooooApi(@EnglishClient client: OkHttpClient, json: Json): KenkooooApi =
        retrofit("https://kenkoooo.com/", client, json).create(KenkooooApi::class.java)

    @Provides
    @Singleton
    fun atCoderScraper(@EnglishClient client: OkHttpClient): AtCoderContestScraper =
        AtCoderContestScraper(client)
}
