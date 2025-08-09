package com.solance.resilio.service

import android.content.Context
import android.util.Log
import androidx.work.*
import com.solance.resilio.TimedAppRestrictorApplication
import com.solance.resilio.data.AppDatabase
import com.solance.resilio.repo.AppRepository
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class DailyResetWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    
    companion object {
        private const val TAG = "DailyResetWorker"
        private const val WORK_NAME = "daily_reset_worker"
        
        fun scheduleDailyReset(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .build()
            
            val resetTime = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1) // Tomorrow
                set(Calendar.HOUR_OF_DAY, 0) // Midnight
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            
            val delay = resetTime.timeInMillis - System.currentTimeMillis()
            
            val resetRequest = PeriodicWorkRequestBuilder<DailyResetWorker>(
                1, TimeUnit.DAYS
            )
                .setConstraints(constraints)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .addTag(WORK_NAME)
                .build()
            
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                resetRequest
            )
            
            Log.d(TAG, "Scheduled daily reset for ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(resetTime.time)}")
        }
        
        fun cancelDailyReset(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            Log.d(TAG, "Cancelled daily reset")
        }
    }
    
    override suspend fun doWork(): Result {
        Log.d(TAG, "Starting daily reset")
        
        return try {
            val repository = AppRepository(AppDatabase.getDatabase(applicationContext).appDao())
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            
            repository.resetDailyLimits(today)
            
            // Force refresh the apps list to update UI (same as manual refresh)
            val apps = repository.getSavedApps()
            Log.d(TAG, "After reset, found ${apps.size} apps")
            apps.forEach { app ->
                Log.d(TAG, "App ${app.appName} - Daily limit: ${app.dailyLimit}, Remaining: ${app.remainingBalance}")
            }
            
            // Also refresh the service manager to update any running services (same as manual refresh)
            try {
                val serviceManager = TimedAppRestrictorApplication.getInstance().getServiceManager()
                // The service will get fresh data from the repository on next check
            } catch (e: Exception) {
                // Service manager notification failed
            }
            
            Log.d(TAG, "Daily reset completed successfully")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Daily reset failed", e)
            Result.retry()
        }
    }
} 
