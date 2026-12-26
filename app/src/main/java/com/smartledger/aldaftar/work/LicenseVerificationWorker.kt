package com.smartledger.aldaftar.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
<<<<<<< HEAD

/**
 * Legacy no-op stub kept so any previously queued periodic job from older installs completes
 * cleanly without making any network calls. Licensing is strictly offline/local (`SLK1`).
 */
class LicenseVerificationWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = Result.success()
=======
import com.smartledger.aldaftar.data.license.LicenseRepository

class LicenseVerificationWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val repo = LicenseRepository(applicationContext)
        if (repo.snapshot().type == com.smartledger.aldaftar.domain.license.LicenseType.ACCOUNT) repo.verifyAccountOnline()
        Result.success()
    } catch (_: java.io.IOException) { Result.retry() }
      catch (_: Exception) { Result.failure() }
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
}
