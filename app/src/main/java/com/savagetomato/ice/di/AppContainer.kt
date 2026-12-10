package com.savagetomato.ice.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.savagetomato.ice.BuildConfig
import com.savagetomato.ice.data.local.IceDatabase
import com.savagetomato.ice.data.local.SettingsDataStore
import com.savagetomato.ice.data.remote.AtCoderApi
import com.savagetomato.ice.data.remote.AtCoderContestScraper
import com.savagetomato.ice.data.remote.CodeforcesApi
import com.savagetomato.ice.data.remote.CodeforcesEnglishInterceptor
import com.savagetomato.ice.data.remote.EnglishHeaderInterceptor
import com.savagetomato.ice.data.remote.KenkooooApi
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.UserSettings
import com.savagetomato.ice.domain.util.runSuspendCatching
import com.savagetomato.ice.notification.ContestNotificationScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val httpCache = Cache(
        directory = File(appContext.cacheDir, "ice_http_cache"),
        maxSize = 20L * 1024L * 1024L
    )

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .cache(httpCache)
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

    private val codeforcesOkHttpClient: OkHttpClient = okHttpClient.newBuilder()
        .addInterceptor(CodeforcesEnglishInterceptor())
        .build()

    private val englishOkHttpClient: OkHttpClient = okHttpClient.newBuilder()
        .addInterceptor(EnglishHeaderInterceptor())
        .build()

    private val jsonMediaType = "application/json".toMediaType()

    private val codeforcesRetrofit: Retrofit = Retrofit.Builder()
        .baseUrl("https://codeforces.com/")
        .client(codeforcesOkHttpClient)
        .addConverterFactory(json.asConverterFactory(jsonMediaType))
        .build()

    private val atCoderRetrofit: Retrofit = Retrofit.Builder()
        .baseUrl("https://atcoder.jp/")
        .client(englishOkHttpClient)
        .addConverterFactory(json.asConverterFactory(jsonMediaType))
        .build()

    private val kenkooooRetrofit: Retrofit = Retrofit.Builder()
        .baseUrl("https://kenkoooo.com/")
        .client(englishOkHttpClient)
        .addConverterFactory(json.asConverterFactory(jsonMediaType))
        .build()

    val codeforcesApi: CodeforcesApi = codeforcesRetrofit.create(CodeforcesApi::class.java)
    val atCoderApi: AtCoderApi = atCoderRetrofit.create(AtCoderApi::class.java)
    val kenkooooApi: KenkooooApi = kenkooooRetrofit.create(KenkooooApi::class.java)
    val atCoderScraper: AtCoderContestScraper = AtCoderContestScraper(englishOkHttpClient)

    val database: IceDatabase = Room.databaseBuilder(
        appContext,
        IceDatabase::class.java,
        "ice.db"
    )
        .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
        .build()

    val settingsDataStore: SettingsDataStore = SettingsDataStore(appContext)

    val settingsSnapshotFlow: StateFlow<UserSettings?> = settingsDataStore.settingsFlow.stateIn(
        scope = appScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    val notificationScheduler: ContestNotificationScheduler = ContestNotificationScheduler(appContext)

    val repository: IceRepository = IceRepository(
        codeforcesApi = codeforcesApi,
        atCoderApi = atCoderApi,
        kenkooooApi = kenkooooApi,
        atCoderScraper = atCoderScraper,
        okHttpClient = okHttpClient,
        profileDao = database.profileDao(),
        ratingPointDao = database.ratingPointDao(),
        solvedProblemDao = database.solvedProblemDao(),
        contestDao = database.contestDao(),
        problemDifficultyDao = database.problemDifficultyDao(),
        catalogContestDao = database.catalogContestDao(),
        catalogProblemDao = database.catalogProblemDao(),
        attemptedProblemDao = database.attemptedProblemDao(),
        settingsDataStore = settingsDataStore,
        onContestsSynced = { notificationScheduler.rescheduleAll() },
        appScope = appScope
    )

    fun warmUpCaches() {
        appScope.launch {
            runSuspendCatching { repository.dashboardDataFlow.first() }
            runSuspendCatching { repository.upcomingContestsFlow.first() }
            runSuspendCatching {
                if (database.catalogContestDao().countByPlatform(Platform.CODEFORCES.name) > 0) {
                    repository.observePracticeContests(Platform.CODEFORCES).first()
                }
            }
            runSuspendCatching {
                if (database.catalogContestDao().countByPlatform(Platform.ATCODER.name) > 0) {
                    repository.observePracticeContests(Platform.ATCODER).first()
                }
            }
        }
    }
}
