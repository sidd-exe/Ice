package com.savagetomato.ice.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Network
import android.os.storage.StorageManager
import androidx.core.content.FileProvider
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.savagetomato.ice.BuildConfig
import com.savagetomato.ice.data.local.SettingsDataStore
import com.savagetomato.ice.di.EnglishClient
import com.savagetomato.ice.domain.util.runSuspendCatching
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.EOFException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private fun Context.activeWifi(): Network? {
    val manager = getSystemService(ConnectivityManager::class.java) ?: return null
    return manager.activeNetwork?.takeIf {
        manager.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }
}

internal fun Context.updateFile(hash: String) = File(cacheDir, "updates/$hash.apk")

internal const val DOWNLOAD = "ice-apk-download"
internal const val DOWNLOAD_ERROR = "download-error"
private class DownloadRejected(message: String) : Exception(message)

internal fun downloadFailure(error: Throwable, attempt: Int): String? = when {
    error is DownloadRejected -> error.message
    error is IOException && error.message?.contains("ENOSPC") == true -> "Not enough space. Free some storage and try again."
    error is javax.net.ssl.SSLException -> "Secure connection failed. Check your network and device clock."
    error is IOException && attempt < 2 -> null // Retry transient transport failures with WorkManager backoff.
    error is IOException -> "Download interrupted. Check your connection and free space, then retry."
    error is IllegalArgumentException -> "APK verification failed. Check for updates before downloading again."
    else -> "Couldn’t save the update. Check available storage and retry."
}

internal fun validUpgrade(
    packageName: String, version: String, code: Long, signers: Set<String>,
    expectedVersion: String, installedCode: Long, installedSigners: Set<String>
) = packageName == BuildConfig.APPLICATION_ID && version == expectedVersion &&
    code > installedCode &&
    installedSigners.isNotEmpty() && installedSigners == signers

internal fun Context.verifiedIntent(file: File, hash: String, version: String): Intent {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(65536)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    require(digest.digest().toHexString() == hash)
    val flags = PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
    val apk = requireNotNull(packageManager.getPackageArchiveInfo(file.path, flags))
    val installed = packageManager.getPackageInfo(packageName, flags)
    fun PackageInfo.signers() =
        requireNotNull(signingInfo).apkContentsSigners.map { it.toCharsString() }.toSet()
    require(validUpgrade(apk.packageName, apk.versionName.orEmpty(), apk.longVersionCode, apk.signers(),
        version, installed.longVersionCode, installed.signers()))
    return Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(FileProvider.getUriForFile(this@verifiedIntent, "$packageName.updates", file),
            "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

@HiltWorker
class UpdateDownloadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    @EnglishClient private val client: OkHttpClient,
    private val settings: SettingsDataStore
) : CoroutineWorker(context, params) {
    private val notifications = UpdateNotifications(applicationContext)

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val hash = inputData.getString("hash") ?: return@withContext Result.failure()
        val version = inputData.getString("version") ?: return@withContext Result.failure()
        val size = inputData.getLong("size", 0)
        if (BuildConfig.DEBUG || !hash.matches(Regex("[0-9a-f]{64}")) || Version.parse(version) == null ||
            size !in 1..256L * 1024 * 1024 || inputData.getInt("installed", -1) != BuildConfig.VERSION_CODE
        ) return@withContext Result.failure()
        val file = applicationContext.updateFile(hash)
        val directory = file.parentFile ?: return@withContext Result.failure()
        val partial = File(directory, "$id.apk")
        try {
            runSuspendCatching {
                val prefs = settings.getSettings().updates
                if (prefs.selectedChannel().name != inputData.getString("channel") ||
                    inputData.getBoolean("automatic", false) && !prefs.automaticDownload
                ) return@withContext Result.failure()
                val wifi = if (prefs.wifiOnly) applicationContext.activeWifi() ?: return@withContext Result.retry() else null
                directory.mkdirs()
                partial.delete()
                val storage = applicationContext.getSystemService(StorageManager::class.java)
                if (storage != null && storage.getAllocatableBytes(storage.getUuidForPath(applicationContext.cacheDir)) < size) {
                    throw DownloadRejected("Not enough space. Free some storage and try again.")
                }
                notifications.clear()
                transfer(partial, version, size, wifi)
                applicationContext.verifiedIntent(partial, hash, version)
                ensureActive()
                check(partial.renameTo(file))
                notifications.ready(version)
                Result.success()
            }.getOrElse { failure ->
                ensureActive()
                val message = downloadFailure(failure, runAttemptCount)
                if (message == null) {
                    notifications.retry(version)
                    Result.retry()
                } else {
                    notifications.failed(message)
                    Result.failure(workDataOf(DOWNLOAD_ERROR to message))
                }
            }
        } finally {
            partial.delete()
            notifications.stop(id)
        }
    }

    private suspend fun transfer(partial: File, version: String, size: Long, wifi: Network?) = coroutineScope {
        val request = Request.Builder().url(apkUrl(version)).build()
        val call = client.newBuilder().cache(null).followSslRedirects(false)
            // Keep redirects and reconnects on the same Wi-Fi network if mobile data takes over.
            .apply { if (wifi != null) socketFactory(wifi.socketFactory) }
            .callTimeout(7, TimeUnit.MINUTES).build().newCall(request)
        // Interrupt blocking reads as soon as WorkManager stops this job.
        val cancellation = launch(start = CoroutineStart.UNDISPATCHED) {
            try { awaitCancellation() } finally { call.cancel() }
        }
        try {
            notifications.progress(id, version, 0)
            call.execute().use { response ->
                when (response.code) {
                    200 -> Unit
                    408, 429, in 500..599 -> throw IOException("HTTP ${response.code}")
                    404, 410 -> throw DownloadRejected("This APK is no longer available. Check for updates again.")
                    else -> throw DownloadRejected("GitHub declined the download (${response.code}). Try again later.")
                }
                val length = response.body.contentLength()
                require(length < 0 || length == size)
                partial.outputStream().buffered().use { output ->
                    val input = response.body.byteStream()
                    val buffer = ByteArray(65536)
                    var total = 0L
                    var progress = -1
                    var notified = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= size)
                        output.write(buffer, 0, count)
                        val percent = (100 * total / size).toInt()
                        if (percent != progress) {
                            if (wifi != null && applicationContext.activeWifi() != wifi) throw IOException("Wi-Fi disconnected")
                            progress = percent
                            setProgress(workDataOf("percent" to percent, "bytes" to total))
                            val now = android.os.SystemClock.elapsedRealtime()
                            if (now - notified >= 750 || percent == 100) {
                                notifications.progress(id, version, percent)
                                notified = now
                            }
                        }
                    }
                    if (total != size) throw EOFException()
                }
            }
        } finally {
            cancellation.cancel()
        }
    }
}
