package com.example.equipmentcatalog.workers

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.equipmentcatalog.EquipmentCatalogApp

class SyncModuleWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "SyncModuleWorker"
    }

    override suspend fun doWork(): Result {
        return try {
            Log.d(TAG, "=== SYNC WORKER STARTED ===")

            val moduleRepository = EquipmentCatalogApp.getModuleRepository()

            // Проверяем доступность сервера
            if (!moduleRepository.isServerReachable()) {
                Log.d(TAG, "Server not reachable, will retry later")
                return Result.retry()
            }

            val result = moduleRepository.syncModules()

            if (result.isSuccess) {
                Log.d(TAG, "Sync completed successfully")
                Result.success()
            } else {
                Log.d(TAG, "Sync failed, will retry")
                Result.retry()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Sync worker error", e)
            Result.retry()
        }
    }
}