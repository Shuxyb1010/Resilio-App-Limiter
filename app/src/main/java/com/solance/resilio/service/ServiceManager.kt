package com.solance.resilio.service

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.util.Log

class ServiceManager(private val context: Context) {
    
    companion object {
        private const val TAG = "ServiceManager"
    }
    
    fun startTrackingService() {
        val intent = Intent(context, UsageTrackingService::class.java).apply {
            action = "START_TRACKING"
        }
        
        try {
            context.startForegroundService(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start usage tracking service", e)
        }
    }
    
    fun stopTrackingService() {
        val intent = Intent(context, UsageTrackingService::class.java).apply {
            action = "STOP_TRACKING"
        }
        
        try {
            context.startService(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop usage tracking service", e)
        }
    }
    
    fun startTimerOverlay(appId: String, appName: String, remainingBalance: Long, isOverride: Boolean = false) {
        val intent = Intent(context, TimerOverlayService::class.java).apply {
            action = "START_TIMER"
            putExtra("app_id", appId)
            putExtra("app_name", appName)
            putExtra("remaining_balance", remainingBalance)
            putExtra("is_override", isOverride)
        }
        
        try {
            context.startService(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start timer overlay", e)
        }
    }
    
    fun stopTimerOverlay() {
        val intent = Intent(context, TimerOverlayService::class.java).apply {
            action = "STOP_TIMER"
        }
        
        try {
            context.startService(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop timer overlay", e)
        }
    }
    
    fun refreshTimerOverlay(appId: String, appName: String, remainingBalance: Long, isOverride: Boolean = false) {
        val intent = Intent(context, TimerOverlayService::class.java).apply {
            action = "REFRESH_TIMER"
            putExtra("app_id", appId)
            putExtra("app_name", appName)
            putExtra("remaining_balance", remainingBalance)
            putExtra("is_override", isOverride)
        }
        
        try {
            context.startService(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to refresh timer overlay", e)
        }
    }
    
    fun scheduleDailyReset() {
        DailyResetWorker.scheduleDailyReset(context)
    }
    
    fun cancelDailyReset() {
        DailyResetWorker.cancelDailyReset(context)
    }
    
    fun isTrackingServiceRunning(): Boolean {
        return try {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            @Suppress("DEPRECATION")
            val runningServices = activityManager.getRunningServices(Integer.MAX_VALUE)
            
            for (service in runningServices) {
                if (UsageTrackingService::class.java.name == service.service.className) {
                    return true
                }
            }
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error checking if service is running", e)
            false
        }
    }
    
    fun checkServiceStatus(): String {
        return try {
            val isRunning = isTrackingServiceRunning()
            if (isRunning) {
                "Service is running"
            } else {
                "Service is not running"
            }
        } catch (e: Exception) {
            "Service error: ${e.message}"
        }
    }
} 