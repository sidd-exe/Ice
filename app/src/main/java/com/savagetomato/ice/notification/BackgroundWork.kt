package com.savagetomato.ice.notification

import android.database.sqlite.SQLiteDatabaseLockedException
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import java.io.IOException
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

internal fun shouldRetryWork(error: Exception, attempt: Int): Boolean {
    // WorkManager counts from zero. Bound each occurrence to three attempts.
    if (attempt >= 2) return false
    return when (error) {
        is HttpException -> error.code() in 500..599 || error.code() == 408 || error.code() == 429
        is IOException, is SQLiteDatabaseLockedException -> true
        else -> false
    }
}

internal suspend fun CoroutineWorker.runBackgroundWork(block: suspend () -> Result): Result =
    try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        val retry = shouldRetryWork(error, runAttemptCount)
        Log.w(
            "IceBackground",
            "${javaClass.simpleName} attempt ${runAttemptCount + 1}: ${error.javaClass.simpleName}, retry=$retry"
        )
        if (retry) Result.retry() else Result.failure()
    }
