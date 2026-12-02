package com.example.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.ImposterDatabase
import com.example.data.repository.CatalogSyncOutcome
import com.example.data.repository.GameRepository
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

private const val TAG = "CatalogSyncWorker"
private const val UNIQUE_SYNC_WORK_NAME = "party_games_github_catalog_sync"

class CatalogSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val database = ImposterDatabase.getInstance(applicationContext)
            val repository = GameRepository(database.imposterDao())
            val prefs = repository.getSyncPreferencesSnapshot()

            if (!prefs.autoTopUpEnabled) {
                return Result.success()
            }

            when (val outcome = repository.syncFromGitHubCatalog(forceCheck = false)) {
                is CatalogSyncOutcome.Synced -> {
                    Log.d(TAG, "Background sync added ${outcome.addedItems} prompts across ${outcome.updatedPacks} packs.")
                    Result.success()
                }
                is CatalogSyncOutcome.UpToDate -> Result.success()
                is CatalogSyncOutcome.Error -> {
                    Log.w(TAG, "Background catalog sync deferred: ${outcome.message}")
                    Result.retry()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "CatalogSyncWorker failed", e)
            Result.retry()
        }
    }
}

object CatalogSyncScheduler {

    fun syncSchedule(context: Context, enabled: Boolean) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            workManager.cancelUniqueWork(UNIQUE_SYNC_WORK_NAME)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<CatalogSyncWorker>(2, TimeUnit.DAYS)
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun isNetworkConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
