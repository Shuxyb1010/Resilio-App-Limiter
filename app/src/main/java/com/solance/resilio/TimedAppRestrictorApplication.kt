package com.solance.resilio

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import androidx.work.WorkManager
import com.solance.resilio.service.ServiceManager

class TimedAppRestrictorApplication : Application() {
    
    companion object {
        private const val TAG = "TimedAppRestrictorApp"
        private var _instance: TimedAppRestrictorApplication? = null
        
        fun getInstance(): TimedAppRestrictorApplication {
            return _instance ?: throw IllegalStateException("Application not initialized")
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        _instance = this
        
        try {
            // Initialize WorkManager with configuration
            val config = Configuration.Builder()
                .setMinimumLoggingLevel(android.util.Log.INFO)
                .setDefaultProcessName("com.solance.resilio")
                .build()
            
            WorkManager.initialize(this, config)
            
            // Schedule daily reset when app starts
            val serviceManager = getServiceManager()
            serviceManager.scheduleDailyReset()
            Log.d(TAG, "Daily reset scheduled on app start")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize application", e)
        }
    }
    
    fun getServiceManager(): ServiceManager {
        return ServiceManager(this)
    }
} 