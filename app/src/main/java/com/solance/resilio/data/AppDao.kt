package com.solance.resilio.data

import androidx.lifecycle.LiveData
import androidx.room.*
import com.solance.resilio.model.App
import com.solance.resilio.model.AppUsage

@Dao
interface AppDao {
    
    // App operations
    @Query("SELECT * FROM apps ORDER BY appName ASC")
    fun getAllApps(): LiveData<List<App>>
    
    @Query("SELECT * FROM apps WHERE isEnabled = 1 ORDER BY appName ASC")
    fun getEnabledApps(): LiveData<List<App>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApp(app: App)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApps(apps: List<App>)
    
    @Update
    suspend fun updateApp(app: App)
    
    @Delete
    suspend fun deleteApp(app: App)
    
    @Query("SELECT * FROM apps WHERE appId = :appId")
    suspend fun getAppByAppId(appId: String): App?
    
    // Debug query to check if data exists
    @Query("SELECT COUNT(*) FROM apps")
    suspend fun getAppCount(): Int
    
    @Query("SELECT * FROM apps ORDER BY appName ASC")
    suspend fun getSavedApps(): List<App>
    
    @Query("DELETE FROM apps")
    suspend fun clearAllApps(): Int
    
    // Reset daily limits
    @Query("UPDATE apps SET remainingBalance = dailyLimit, lastResetDate = :resetDate")
    suspend fun resetDailyLimits(resetDate: String)
    
    // Debug query to check apps after reset
    @Query("SELECT * FROM apps ORDER BY appName ASC")
    suspend fun getAppsAfterReset(): List<App>
    
    // UsageLog operations
    @Query("SELECT * FROM usage_log WHERE appId = :appId ORDER BY startTime DESC")
    fun getAppUsageByAppId(appId: String): LiveData<List<AppUsage>>
    
    @Query("SELECT * FROM usage_log WHERE startTime >= :startTime AND startTime < :endTime")
    fun getAppUsageInTimeRange(startTime: Long, endTime: Long): LiveData<List<AppUsage>>
    
    @Insert
    suspend fun insertAppUsage(appUsage: AppUsage)
    
    @Update
    suspend fun updateAppUsage(appUsage: AppUsage)
    
    @Query("SELECT SUM(endTime - startTime) FROM usage_log WHERE appId = :appId AND startTime >= :startTime AND startTime < :endTime AND endTime IS NOT NULL")
    suspend fun getTotalUsageInRange(appId: String, startTime: Long, endTime: Long): Long?
} 
