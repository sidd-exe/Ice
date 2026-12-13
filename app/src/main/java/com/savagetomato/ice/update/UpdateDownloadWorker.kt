package com.savagetomato.ice.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest

internal fun Context.onWifi(): Boolean {
    val manager = getSystemService(ConnectivityManager::class.java) ?: return false
    return manager.getNetworkCapabilities(manager.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
}

internal fun Context.updateFile(hash: String) = File(cacheDir, "updates/$hash.apk")

internal fun validUpgrade(
    packageName: String, version: String, code: Long, signers: Set<String>,
    expectedVersion: String, expectedCode: Int, installedCode: Long, installedSigners: Set<String>
) = packageName == BuildConfig.APPLICATION_ID && version == expectedVersion &&
    code > installedCode && (expectedCode == 0 || expectedCode.toLong() == code) &&
    installedSigners.isNotEmpty() && installedSigners == signers

internal fun Context.verifiedIntent(file: File, hash: String, version: String, code: Int): Intent {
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
        version, code, installed.longVersionCode, installed.signers()))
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
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val hash = inputData.getString("hash") ?: return@withContext Result.failure()
        val file = applicationContext.updateFile(hash)
        val partial = File(file.parentFile, "$id.apk")
        try {
            runSuspendCatching {
                val prefs = settings.getSettings().updates
                require(!BuildConfig.DEBUG && (isNightly || prefs.selectedChannel().name == inputData.getString("channel")))
                require(!inputData.getBoolean("automatic", false) || prefs.automaticDownload)
                val wifiOnly = prefs.wifiOnly
                if (wifiOnly && !applicationContext.onWifi()) return@withContext Result.retry()
                val size = inputData.getLong("size", 0)
                val request = Request.Builder().url(requireNotNull(inputData.getString("url"))).build()
                partial.parentFile!!.mkdirs()
                client.newBuilder().cache(null).build().newCall(request).execute().use { response ->
                    require(response.isSuccessful)
                    response.body.byteStream().use { input ->
                        partial.outputStream().use { output ->
                            val buffer = ByteArray(65536)
                            var total = 0L
                            var progress = -1
                            while (true) {
                                ensureActive()
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= size)
                                output.write(buffer, 0, count)
                                val percent = (100 * total / size).toInt()
                                if (percent != progress) {
                                    if (wifiOnly && !applicationContext.onWifi()) return@withContext Result.retry()
                                    progress = percent
                                    setProgress(workDataOf("percent" to percent))
                                }
                            }
                            require(total == size)
                        }
                    }
                }
                applicationContext.verifiedIntent(partial, hash, inputData.getString("version")!!, inputData.getInt("code", 0))
                ensureActive()
                check(partial.renameTo(file))
                Result.success()
            }.getOrElse { Result.failure() }
        } finally {
            partial.delete()
        }
    }
}
