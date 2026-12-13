package com.savagetomato.ice.ui.settings

import android.content.Context
import android.content.Intent
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import androidx.work.await
import com.savagetomato.ice.BuildConfig
import com.savagetomato.ice.data.local.SettingsDataStore
import com.savagetomato.ice.diagnostics.CrashReport
import com.savagetomato.ice.diagnostics.CrashReports
import com.savagetomato.ice.domain.model.UpdatePreferences
import com.savagetomato.ice.domain.util.runSuspendCatching
import com.savagetomato.ice.update.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.util.UUID
import java.io.IOException
import javax.inject.Inject

internal val LocalUpdates = staticCompositionLocalOf<AppUpdatesViewModel> { error("Missing update host") }

@HiltViewModel
internal class AppUpdatesViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: UpdateRepository,
    private val store: SettingsDataStore
) : ViewModel() {
    private val work by lazy { WorkManager.getInstance(context) }
    private val notifications = UpdateNotifications(context)
    private var checkJob: Job? = null
    private var observer: Job? = null
    var preferences by mutableStateOf(UpdatePreferences())
        private set
    var snapshot by mutableStateOf<Snapshot?>(null)
        private set
    var checking by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var prompt by mutableStateOf(false)
    var ready by mutableStateOf(false)
        private set
    var progress by mutableStateOf<Int?>(null)
        private set
    var transferred by mutableStateOf(0L)
        private set
    var retrying by mutableStateOf(false)
        private set
    var installing by mutableStateOf(false)
        private set
    var reports by mutableStateOf(emptyList<CrashReport>())
        private set
    var report by mutableStateOf<CrashReport?>(null)

    init {
        viewModelScope.launch {
            reports = CrashReports.load(context)
            report = reports.firstOrNull { it.fresh }
            var first = true
            store.settingsFlow.map { it.updates }.distinctUntilChanged().collect { next ->
                val changed = next.selectedChannel() != preferences.selectedChannel()
                if (!first && (changed || preferences.wifiOnly != next.wifiOnly ||
                        preferences.automaticDownload && !next.automaticDownload)) cancel()
                preferences = next
                if (first && !BuildConfig.DEBUG) check(manual = false)
                if (!first && changed) {
                    notifications.clear()
                    prompt = false
                    snapshot = null
                    ready = false
                    observer?.cancel()
                    check()
                }
                if (!next.checkOnStartup && !first) prompt = false
                first = false
            }
        }
    }

    fun change(transform: (UpdatePreferences) -> UpdatePreferences) {
        viewModelScope.launch {
            runSuspendCatching { store.changeUpdates(transform) }.onFailure { error = "Couldn’t save preferences." }
        }
    }

    fun clearReports() {
        viewModelScope.launch {
            report = null
            reports = CrashReports.load(context, clear = true)
        }
    }

    fun deleteReport(item: CrashReport) {
        viewModelScope.launch {
            if (CrashReports.delete(context, item)) {
                reports = reports.filterNot { it.time == item.time }
                report = null
            }
        }
    }

    fun check(manual: Boolean = true) {
        if (BuildConfig.DEBUG || progress != null || installing) return
        checkJob?.cancel()
        checkJob = viewModelScope.launch {
            checking = true
            error = null
            runSuspendCatching {
                val channel = preferences.selectedChannel()
                val cached = repository.cached(channel)
                if (!manual && cached?.update != null) {
                    // Restore queued work and verified downloads before attempting a network check.
                    attach(cached)
                    if (progress != null || prompt || !preferences.checkOnStartup) {
                        if (preferences.checkOnStartup && report == null && !repository.isSkipped(cached.update)) prompt = true
                        return@runSuspendCatching
                    }
                }
                if (!manual && !preferences.checkOnStartup) return@runSuspendCatching
                val result = repository.check(channel, manual)
                if (manual || cached?.update == null || cached.update != result.update) {
                    error = null
                    attach(result)
                } else {
                    snapshot = result
                }
                val candidate = result.update
                if (candidate == null) {
                    notifications.clear()
                } else if (!repository.isSkipped(candidate)) {
                    if (!manual && report == null && preferences.checkOnStartup) prompt = true
                    if (progress == null && !ready && error == null) {
                        if (preferences.automaticDownload && (manual || preferences.checkOnStartup) && !cancelled) download(true)
                        else if (!manual && cached?.update?.hash != candidate.hash) notifications.available(candidate.version)
                    }
                }
            }.onFailure {
                error = when {
                    it is HttpException && it.code() in listOf(403, 429) -> "GitHub’s request limit was reached. Try again later."
                    it is IOException -> "Couldn’t reach GitHub. Check your connection and try again."
                    it is HttpException -> "GitHub returned ${it.code()}. Try again later."
                    else -> "Release details or a verified APK are unavailable. Check again later."
                }
            }
            checking = false
        }
    }

    private var cancelled = false

    private suspend fun attach(result: Snapshot) {
        cancelled = false
        val update = result.update
        val infos = work.getWorkInfosForUniqueWorkFlow(DOWNLOAD).first()
        val active = infos.firstOrNull { !it.state.isFinished }
        if (active != null && (update == null || update.hash !in active.tags)) work.cancelWorkById(active.id)
        observer?.cancel()
        snapshot = result
        progress = null
        ready = withContext(Dispatchers.IO) {
            val file = update?.let { context.updateFile(it.hash) }
            context.updateFile("").parentFile?.listFiles()?.filter { it != file &&
                (it.nameWithoutExtension.length == 64 || it.lastModified() < System.currentTimeMillis() - 86400_000L)
            }?.forEach { it.delete() }
            if (update == null || file == null || !file.isFile) false else {
                runCatching { context.verifiedIntent(file, update.hash, update.version) }
                    .onFailure { file.delete() }.isSuccess
            }
        }
        if (update == null || ready) return
        if (active != null && update.hash in active.tags) {
            progress = -1
            observe(update, active.id)
        } else {
            val last = infos.firstOrNull { update.hash in it.tags }
            cancelled = last?.state == WorkInfo.State.CANCELLED
            if (last?.state == WorkInfo.State.FAILED) error = last.outputData.getString(DOWNLOAD_ERROR)
        }
    }

    private fun observe(update: Update, id: UUID) {
        observer?.cancel()
        observer = viewModelScope.launch {
            work.getWorkInfoByIdFlow(id).collect { info ->
                if (info == null || snapshot?.update != update) return@collect
                transferred = info.progress.getLong("bytes", 0)
                retrying = info.runAttemptCount > 0 && info.state == WorkInfo.State.ENQUEUED
                progress = when (info.state) {
                    WorkInfo.State.RUNNING -> info.progress.getInt("percent", 0)
                    WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> -1
                    else -> null
                }
                when (info.state) {
                    WorkInfo.State.SUCCEEDED -> {
                        ready = withContext(Dispatchers.IO) { context.updateFile(update.hash).isFile }
                        error = if (ready) null else "The download was cleared. Download again."
                    }
                    WorkInfo.State.FAILED -> error = info.outputData.getString(DOWNLOAD_ERROR) ?: "Download stopped. Check for updates and try again."
                    WorkInfo.State.CANCELLED -> {
                        cancelled = true
                        notifications.stop(id)
                        notifications.clear()
                    }
                    WorkInfo.State.RUNNING -> error = null
                    else -> Unit
                }
            }
        }
    }

    fun download(automatic: Boolean = false) {
        val update = snapshot?.update ?: return
        if (progress != null || ready) return
        cancelled = false
        error = null
        progress = -1
        transferred = 0
        retrying = false
        notifications.clear()
        val constraints = Constraints.Builder().apply {
            if (preferences.wifiOnly) {
                val wifi = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
                setRequiredNetworkRequest(wifi, NetworkType.CONNECTED)
            } else setRequiredNetworkType(NetworkType.CONNECTED)
        }.build()
        val request = OneTimeWorkRequestBuilder<UpdateDownloadWorker>()
            .setConstraints(constraints)
            .addTag(update.hash)
            .setInputData(workDataOf(
                "version" to update.version, "installed" to BuildConfig.VERSION_CODE,
                "size" to update.asset.size, "hash" to update.hash, "automatic" to automatic,
                "channel" to preferences.selectedChannel().name
            )).build()
        observer?.cancel()
        observer = viewModelScope.launch {
            runSuspendCatching { work.enqueueUniqueWork(DOWNLOAD, ExistingWorkPolicy.REPLACE, request).await() }
                .onSuccess { observe(update, request.id) }
                .onFailure {
                    progress = null
                    error = "Couldn’t queue the download. Try again."
                }
        }
    }

    fun cancel() {
        observer?.cancel()
        work.cancelUniqueWork(DOWNLOAD)
        notifications.clear()
        progress = null
        error = null
    }

    fun skip() {
        val update = snapshot?.update ?: return
        prompt = false
        cancel()
        viewModelScope.launch { runSuspendCatching { repository.skip(update) }.onFailure { error = "Couldn’t save skip." } }
    }

    fun install(launch: (Intent) -> Unit) {
        val update = snapshot?.update ?: return
        if (installing) return
        installing = true
        error = null
        viewModelScope.launch {
            runSuspendCatching {
                if (!context.packageManager.canRequestPackageInstalls()) {
                    launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri()))
                    error = "Allow installs from this app, then tap Install again."
                } else {
                    val intent = withContext(Dispatchers.IO) {
                        val file = context.updateFile(update.hash)
                        try {
                            context.verifiedIntent(file, update.hash, update.version)
                        } catch (invalid: IllegalArgumentException) {
                            file.delete()
                            throw invalid
                        }
                    }
                    if (snapshot?.update == update) {
                        notifications.clear()
                        launch(intent)
                    }
                }
            }.onFailure {
                if (it is IOException || it is IllegalArgumentException) {
                    ready = false
                    error = "The APK is missing or failed verification. Download again."
                } else error = "Android couldn’t open the installer. Check your app installation permissions."
            }
            installing = false
        }
    }
}
