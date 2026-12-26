package com.smartledger.aldaftar.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.ListenableWorker.Result as WorkResult
import com.smartledger.aldaftar.data.backup.AutomaticBackupCoordinator
import com.smartledger.aldaftar.data.cloud.CloudOperationException
import com.smartledger.aldaftar.platform.notifications.BackupNotificationManager
import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * النسخة اليومية الفعلية: تُحفظ محلياً أولاً، ثم تُرفع إلى Google Drive عند توفر الربط.
 * عند فشل الشبكة المؤقت، يعيد WorkManager المحاولة بدلاً من اعتبار النسخ السحابي ناجحاً.
 */
class DailyBackupWorker(
    appContext: Context,
    params: WorkerParameters,
    private val coordinator: AutomaticBackupCoordinator
) : CoroutineWorker(appContext, params) {

    private val notifications = BackupNotificationManager(appContext)

    override suspend fun doWork(): WorkResult {
        return try {
            when (val result = coordinator.runDaily()) {
                is AutomaticBackupCoordinator.Result.LocalAndCloud -> {
                    notifications.show(
<<<<<<< HEAD
                        applicationContext.getString(com.smartledger.aldaftar.R.string.backup_notif_success_title),
                        applicationContext.getString(com.smartledger.aldaftar.R.string.backup_notif_local_and_cloud_text, result.file.name),
=======
                        "تم النسخ الاحتياطي بنجاح",
                        "تم حفظ الأرشيف: ${result.file.name} (محلياً + السحابة)",
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                        result.publicUri
                    )
                    WorkResult.success()
                }
                is AutomaticBackupCoordinator.Result.LocalOnly -> {
                    val error = result.cloudError
                    if (error != null && shouldRetry(error) && runAttemptCount < 3) {
                        notifications.show(
<<<<<<< HEAD
                            applicationContext.getString(com.smartledger.aldaftar.R.string.backup_notif_local_retry_title),
                            applicationContext.getString(com.smartledger.aldaftar.R.string.backup_notif_local_retry_text, result.file.name),
=======
                            "تم حفظ النسخة محلياً",
                            "تم حفظ الأرشيف: ${result.file.name}. تعذر رفعه إلى السحابة مؤقتاً؛ ستتم إعادة المحاولة تلقائياً.",
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                            result.publicUri
                        )
                        WorkResult.retry()
                    } else {
                        notifications.show(
<<<<<<< HEAD
                            applicationContext.getString(com.smartledger.aldaftar.R.string.backup_notif_success_title),
                            if (error == null) {
                                applicationContext.getString(com.smartledger.aldaftar.R.string.backup_notif_local_only_text, result.file.name)
                            } else {
                                applicationContext.getString(com.smartledger.aldaftar.R.string.backup_notif_local_cloud_failed_text, result.file.name)
=======
                            "تم النسخ الاحتياطي بنجاح",
                            if (error == null) {
                                "تم حفظ الأرشيف: ${result.file.name} محلياً."
                            } else {
                                "تم حفظ الأرشيف: ${result.file.name} محلياً، وتعذر إكمال المزامنة السحابية."
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
                            },
                            result.publicUri
                        )
                        WorkResult.success()
                    }
                }
                AutomaticBackupCoordinator.Result.AlreadyRunning -> WorkResult.success()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            notifications.show(
<<<<<<< HEAD
                applicationContext.getString(com.smartledger.aldaftar.R.string.backup_notif_error_title),
                applicationContext.getString(com.smartledger.aldaftar.R.string.backup_notif_error_text)
=======
                "تعذر إكمال النسخ الاحتياطي",
                "حدث خطأ أثناء إنشاء نسخة اليوم؛ سيحاول التطبيق مرة أخرى تلقائياً."
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
            )
            if (runAttemptCount < 3) WorkResult.retry() else WorkResult.failure()
        }
    }

    private fun shouldRetry(error: Throwable): Boolean {
        val cause = error.cause
        return when (error) {
            is UnknownHostException, is SocketTimeoutException, is IOException -> true
            is CloudOperationException -> error.statusCode == 0 || error.statusCode == 408 || error.statusCode == 429 || error.statusCode in 500..599
            else -> cause?.let(::shouldRetry) == true
        }
    }
}
