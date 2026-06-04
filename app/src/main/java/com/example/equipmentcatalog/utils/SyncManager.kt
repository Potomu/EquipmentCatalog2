package com.example.equipmentcatalog.utils

import android.content.Context
import androidx.work.*
import com.example.equipmentcatalog.workers.SyncModuleWorker
import java.util.concurrent.TimeUnit

object SyncManager {

    private const val UNIQUE_WORK_NAME = "modules_sync"
    private const val SYNC_INTERVAL_MINUTES = 30L

    /**
     * Запуск периодической синхронизации
     */
    fun startPeriodicSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(false)
            .build()

        val syncRequest = PeriodicWorkRequestBuilder<SyncModuleWorker>(
            SYNC_INTERVAL_MINUTES, TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                1, TimeUnit.MINUTES
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            syncRequest
        )
    }

    fun startOneTimeSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncRequest = OneTimeWorkRequestBuilder<SyncModuleWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                1, TimeUnit.MINUTES
            )
            .build()

        WorkManager.getInstance(context).enqueue(syncRequest)
    }

    /**
     * Остановка синхронизации
     */
    fun stopSync(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        android.util.Log.d("SyncManager", "Periodic sync stopped")
    }
}