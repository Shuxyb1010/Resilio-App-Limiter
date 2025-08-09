package com.solance.resilio.repo

import androidx.lifecycle.LiveData
import com.solance.resilio.data.AppDao
import com.solance.resilio.model.App
import com.solance.resilio.model.AppUsage

class AppRepository(private val appDao: AppDao) {
    
    // App operations
    val allApps: LiveData<List<App>> = appDao.getAllApps()
    val enabledApps: LiveData<List<App>> = appDao.getEnabledApps()
    
    suspend fun insertApp(app: App) {
        appDao.insertApp(app)
    }
    
    suspend fun insertApps(apps: List<App>) {
        appDao.insertApps(apps)
        
        // Debug: Check if data was actually inserted
        val count = appDao.getAppCount()
    }
    
    suspend fun updateApp(app: App) {
        try {
            appDao.updateApp(app)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    suspend fun deleteApp(app: App) {
        try {
            appDao.deleteApp(app)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    suspend fun getAppByAppId(appId: String): App? {
        return try {
            appDao.getAppByAppId(appId)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    suspend fun getAppCount(): Int {
        return try {
            appDao.getAppCount()
        } catch (e: Exception) {
            e.printStackTrace()
            0
        }
    }
    
    suspend fun getSavedApps(): List<App> {
        return try {
            appDao.getSavedApps()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
    
    suspend fun clearAllApps() {
        try {
            appDao.clearAllApps()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    // Reset daily limits
    suspend fun resetDailyLimits(resetDate: String) {
        println("DEBUG: Starting daily reset with date: $resetDate")
        appDao.resetDailyLimits(resetDate)
        
        // Debug: Check if reset actually happened
        val appsAfterReset = appDao.getAppsAfterReset()
        println("DEBUG: After reset, found ${appsAfterReset.size} apps")
        appsAfterReset.forEach { app ->
            println("DEBUG: App ${app.appName} - Daily limit: ${app.dailyLimit}, Remaining: ${app.remainingBalance}, Last reset: ${app.lastResetDate}")
        }
    }
    
    // UsageLog operations
    fun getAppUsageByAppId(appId: String): LiveData<List<AppUsage>> {
        return appDao.getAppUsageByAppId(appId)
    }
    
    fun getAppUsageInTimeRange(startTime: Long, endTime: Long): LiveData<List<AppUsage>> {
        return appDao.getAppUsageInTimeRange(startTime, endTime)
    }
    
    suspend fun insertAppUsage(appUsage: AppUsage) {
        appDao.insertAppUsage(appUsage)
    }
    
    suspend fun updateAppUsage(appUsage: AppUsage) {
        appDao.updateAppUsage(appUsage)
    }
    
    suspend fun getTotalUsageInRange(appId: String, startTime: Long, endTime: Long): Long {
        return appDao.getTotalUsageInRange(appId, startTime, endTime) ?: 0L
    }
} 
