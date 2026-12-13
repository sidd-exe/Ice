package com.savagetomato.ice.ui.settings

import android.content.Context
import android.content.Intent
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
import javax.inject.Inject

internal val LocalUpdates = staticCompositionLocalOf<AppUpdatesViewModel> { error("Missing update host") }
private const val DOWNLOAD = "ice-apk-download"

@HiltViewModel
internal class AppUpdatesViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: UpdateRepository,
    private val store: SettingsDataStore
) : ViewModel() {
    private val work by lazy { WorkManager.getInstance(context) }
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
    var installing by mutableStateOf(false)
        private set
    var reports by mutableStateOf(emptyList<CrashReport>())
        private set
    var report by mutableStateOf<CrashReport?>(null)
    var preview by mutableStateOf<Update?>(null)
        private set
    var previewError by mutableStateOf<String?>(null)
        private set
    private var loadingPreview = false

    init {
        viewModelScope.launch {
            reports = CrashReports.load(context)
            report = reports.firstOrNull { it.fresh }
            var first = true
            store.settingsFlow.map { it.updates }.distinctUntilChanged().collect { next ->
                val changed = !isNightly && next.selectedChannel() != preferences.selectedChannel()
                if (!first && (changed || preferences.wifiOnly != next.wifiOnly ||
                        preferences.automaticDownload && !next.automaticDownload)) cancel()
                preferences = next
                if (first && next.checkOnStartup) check(manual = false)
                if (!first && changed) {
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

    fun loadPreview() {
        if (loadingPreview) return
        loadingPreview = true
        previewError = null
        viewModelScope.launch {
            runSuspendCatching { repository.nightly() }
                .onSuccess { preview = it }
                .onFailure { previewError = "Nightly isn’t available right now." }
            loadingPreview = false
        }
    }

    fun check(manual: Boolean = true) {
        if (BuildConfig.DEBUG) return
        checkJob?.cancel()
        checkJob = viewModelScope.launch {
            checking = true
            error = null
            runSuspendCatching {
                val result = repository.check(preferences.selectedChannel(), manual)
                val candidate = result.update
                val skipped = candidate != null && repository.isSkipped(candidate)
                val downloaded = withContext(Dispatchers.IO) {
                    val file = context.updateFile(candidate?.hash.orEmpty())
                    file.parentFile?.listFiles()?.filter { it != file && it.nameWithoutExtension.length == 64 }
                        ?.forEach { it.delete() }
                    file.isFile
                }
                val active = work.getWorkInfosForUniqueWorkFlow(DOWNLOAD).first().firstOrNull { !it.state.isFinished }
                observer?.cancel()
                snapshot = result
                ready = candidate != null && downloaded
                prompt = !manual && !skipped && candidate != null && report == null && preferences.checkOnStartup
                progress = null
                if (active != null && (candidate == null || candidate.hash !in active.tags)) cancel()
                if (candidate != null) {
                    observe(candidate)
                    if (!skipped && preferences.automaticDownload && (manual || preferences.checkOnStartup) &&
                        !ready && active?.tags?.contains(candidate.hash) != true) {
                        download(automatic = true)
                    }
                }
            }.onFailure {
                error = if (it is HttpException && it.code() in listOf(403, 429))
                    "GitHub’s request limit was reached. Try again later."
                else "Couldn’t check GitHub. Check your connection and try again."
            }
            checking = false
        }
    }

    private fun observe(update: Update) {
        observer = viewModelScope.launch {
            work.getWorkInfosForUniqueWorkFlow(DOWNLOAD).collect { infos ->
                val info = infos.firstOrNull { update.hash in it.tags } ?: return@collect
                progress = when (info.state) {
                    WorkInfo.State.RUNNING -> info.progress.getInt("percent", 0)
                    WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> -1
                    else -> null
                }
                when (info.state) {
                    WorkInfo.State.SUCCEEDED -> ready = withContext(Dispatchers.IO) { context.updateFile(update.hash).exists() }
                    WorkInfo.State.FAILED -> error = "Download or verification failed. Check for updates and retry."
                    WorkInfo.State.RUNNING -> error = null
                    else -> Unit
                }
            }
        }
    }

    fun download(automatic: Boolean = false) {
        val update = snapshot?.update ?: return
        if (progress != null || ready) return
        if (!automatic && preferences.wifiOnly && !context.onWifi()) {
            error = "Connect to Wi-Fi or turn off Wi-Fi only."
            return
        }
        error = null
        progress = -1
        val request = OneTimeWorkRequestBuilder<UpdateDownloadWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .addTag(update.hash)
            .setInputData(workDataOf(
                "version" to update.version, "code" to (update.code ?: 0), "url" to update.url,
                "size" to update.asset.size, "hash" to update.hash, "automatic" to automatic,
                "channel" to preferences.selectedChannel().name
            )).build()
        work.enqueueUniqueWork(DOWNLOAD, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel() {
        work.cancelUniqueWork(DOWNLOAD)
        progress = null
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
                        context.verifiedIntent(context.updateFile(update.hash), update.hash, update.version, update.code ?: 0)
                    }
                    if (snapshot?.update == update) launch(intent)
                }
            }.onFailure {
                ready = false
                error = "Couldn’t verify or open the installer. Download again."
            }
            installing = false
        }
    }
}
