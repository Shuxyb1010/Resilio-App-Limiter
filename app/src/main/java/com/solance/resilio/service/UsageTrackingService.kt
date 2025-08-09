package com.solance.resilio.service

import android.app.*
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.solance.resilio.MainActivity
import com.solance.resilio.R
import com.solance.resilio.data.AppDatabase
import com.solance.resilio.model.App
import com.solance.resilio.model.AppUsage
import com.solance.resilio.repo.AppRepository
import kotlinx.coroutines.*
import com.solance.resilio.TimedAppRestrictorApplication

class UsageTrackingService : Service() {
    
    companion object {
        private const val TAG = "UsageTrackingService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "usage_tracking_channel"
        private const val OVERRIDE_TIME_MS = 5 * 60 * 1000L // 5 minutes in milliseconds
    }
    
    private lateinit var repository: AppRepository
    private var currentAppId: String? = null
    private var currentUsageStartTime: Long = 0L
    private var isTracking = false
    private var serviceJob = SupervisorJob()
    private var serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)
    private var pollingJob: Job? = null
    private lateinit var prefs: android.content.SharedPreferences
    private val prefListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "efficient_polling") {
            restartPolling()
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        repository = AppRepository(AppDatabase.getDatabase(this).appDao())
        createNotificationChannel()
        prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "START_TRACKING" -> startTracking()
            "STOP_TRACKING" -> stopTracking()
            "CHECK_APP" -> {
                val appId = intent.getStringExtra("app_id")
                if (appId != null) {
                    serviceScope.launch {
                        checkAppLimit(appId)
                    }
                }
            }
        }
        
        return START_NOT_STICKY // Use NOT_STICKY for better lifecycle management
    }
    
    private fun startTracking() {
        if (isTracking) return
        
        isTracking = true
        startForeground(NOTIFICATION_ID, createNotification())
        restartPolling()
    }
    
    private fun restartPolling() {
        pollingJob?.cancel()
        val efficientPolling = prefs.getBoolean("efficient_polling", false)
        val pollInterval = if (efficientPolling) 5000L else 1000L
        pollingJob = serviceScope.launch {
            while (isTracking) {
                val currentApp = getCurrentForegroundApp(pollInterval)
                if (currentApp != null && currentApp != currentAppId) {
                    // App changed
                    
                    if (currentAppId != null) {
                        // Stop tracking previous app
                        stopTrackingCurrentApp()
                        // Stop timer overlay when leaving a selected app
                        try {
                            TimedAppRestrictorApplication.getInstance().getServiceManager().stopTimerOverlay()
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to stop timer overlay after leaving app: $currentAppId", e)
                        }
                    }
                    
                    // Start tracking new app
                    currentAppId = currentApp
                    currentUsageStartTime = System.currentTimeMillis()
                    checkAppLimit(currentApp)
                }
                
                delay(pollInterval) // Use selected interval
            }
        }
    }
    
    private fun stopTracking() {
        isTracking = false
        stopTrackingCurrentApp()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }
    
    private fun stopTrackingCurrentApp() {
        if (currentAppId != null && currentUsageStartTime > 0) {
            val endTime = System.currentTimeMillis()
            val duration = endTime - currentUsageStartTime
            
            serviceScope.launch {
                try {
                    // Update remaining balance
                    val app = repository.getAppByAppId(currentAppId!!)
                    if (app != null) {
                        if (app.remainingBalance > 0) {
                            val newBalance = maxOf(0L, app.remainingBalance - duration)
                            
                            repository.updateApp(app.copy(remainingBalance = newBalance))
                            
                            // Log usage
                            val usage = AppUsage(
                                appId = currentAppId!!,
                                startTime = currentUsageStartTime,
                                endTime = endTime
                            )
                            repository.insertAppUsage(usage)
                        }
                    } else {
                        Log.w(TAG, "App not found in database: $currentAppId")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error updating app usage", e)
                }
            }
            
            currentAppId = null
            currentUsageStartTime = 0L
        }
    }
    
    private fun getCurrentForegroundApp(pollInterval: Long = 1000L): String? {
        return try {
            val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val endTime = System.currentTimeMillis()
            val startTime = endTime - pollInterval // Match lookback to polling interval
            
            val usageEvents = usageStatsManager.queryEvents(startTime, endTime)
            if (usageEvents == null) {
                Log.w(TAG, "UsageEvents query returned null")
                return null
            }
            
            val event = UsageEvents.Event()
            var lastPackageName: String? = null
            
            while (usageEvents.hasNextEvent()) {
                usageEvents.getNextEvent(event)
                @Suppress("DEPRECATION")
                if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                    lastPackageName = event.packageName
                }
            }
            
            lastPackageName
        } catch (e: Exception) {
            Log.e(TAG, "Error getting current foreground app", e)
            null
        }
    }
    
    private suspend fun checkAppLimit(appId: String) {
        try {
            val app = repository.getAppByAppId(appId)
            if (app != null && app.isEnabled) {
                Log.d(TAG, "Checking limit for app: ${app.appName}, remaining: ${app.remainingBalance}ms")
                if (app.remainingBalance <= 0) {
                    // Show blocking overlay
                    showBlockingOverlay(app)
                } else {
                    // Start timer overlay
                    startTimerOverlay(app)
                }
            } else {
                Log.d(TAG, "App not found or disabled: $appId")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking app limit for $appId", e)
        }
    }
    
    private fun showBlockingOverlay(app: App) {
        try {
            Log.d(TAG, "Showing blocking overlay for ${app.appName} with override count: ${app.overrideCount}")
            val intent = Intent(this, BlockingOverlayActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra("app_id", app.appId)
                putExtra("app_name", app.appName)
                putExtra("override_count", app.overrideCount)
            }
            startActivity(intent)
            Log.d(TAG, "Blocking overlay started for ${app.appName}")
        } catch (e: Exception) {
            Log.e(TAG, "Error showing blocking overlay for ${app.appName}", e)
        }
    }
    
    private fun startTimerOverlay(app: App) {
        try {
            val intent = Intent(this, TimerOverlayService::class.java).apply {
                action = "START_TIMER"
                putExtra("app_id", app.appId)
                putExtra("app_name", app.appName)
                putExtra("remaining_balance", app.remainingBalance)
            }
            startService(intent)
            Log.d(TAG, "Timer overlay started for ${app.appName}")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting timer overlay for ${app.appName}", e)
        }
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Usage Tracking",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Tracks app usage for time limits"
            }
            
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE
        )
        
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Resilio")
            .setContentText("Monitoring app usage")
            .setSmallIcon(R.mipmap.ic_r_dotmatrix_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    override fun onDestroy() {
        super.onDestroy()
        isTracking = false
        pollingJob?.cancel()
        serviceJob.cancel()
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        // Clean up any other resources if needed
        Log.d(TAG, "Service destroyed")
    }
} 