package com.solance.resilio.ui.viewmodel

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.solance.resilio.data.AppDatabase
import com.solance.resilio.model.App
import com.solance.resilio.repo.AppRepository
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

data class InstalledApp(
    val appId: String, // package name
    val appName: String,
    val icon: Drawable? = null,
    val isSelected: Boolean = false,
    val dailyLimitMs: Long = 0L, // in milliseconds
    val overrideCount: Int = 0
)

class AppPickerViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository: AppRepository
    private val _installedApps = MutableLiveData<List<InstalledApp>>()
    val installedApps: LiveData<List<InstalledApp>> = _installedApps
    
    private val _selectedApps = MutableLiveData<List<InstalledApp>>()
    val selectedApps: LiveData<List<InstalledApp>> = _selectedApps
    
    init {
        val appDao = AppDatabase.getDatabase(application).appDao()
        repository = AppRepository(appDao)
        loadInstalledApps()
    }
    
    private fun loadInstalledApps() {
        viewModelScope.launch {
            val packageManager = getApplication<Application>().packageManager
            val installedAppsList = mutableListOf<InstalledApp>()
            
            // First, get the current saved apps from database using DAO directly
            val savedApps = repository.getSavedApps()
            
            val packages = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
            
            var systemAppsCount = 0
            var userAppsCount = 0
            var ourAppCount = 0
            
            for (appInfo in packages) {
                // Debug: Log what we're checking
                val isOurApp = appInfo.packageName == getApplication<Application>().packageName
                val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                
                if (isOurApp) {
                    ourAppCount++
                    continue
                }
                
                // Check if this app is already saved
                val savedApp = savedApps.find { it.appId == appInfo.packageName }
                val isSelected = savedApp != null
                val dailyLimitMs = savedApp?.dailyLimit ?: 0L
                val overrideCount = savedApp?.overrideCount ?: 0
                
                if (isSystemApp) {
                    systemAppsCount++
                    // For debugging, let's include some system apps too
                    if (systemAppsCount <= 10) { // Include first 10 system apps for testing
                        val appName = try {
                            packageManager.getApplicationLabel(appInfo).toString()
                        } catch (e: Exception) {
                            appInfo.packageName
                        }
                        
                        val appIcon = try {
                            packageManager.getApplicationIcon(appInfo.packageName)
                        } catch (e: Exception) {
                            null
                        }
                        
                        installedAppsList.add(
                            InstalledApp(
                                appId = appInfo.packageName,
                                appName = appName,
                                icon = appIcon,
                                isSelected = isSelected,
                                dailyLimitMs = dailyLimitMs,
                                overrideCount = overrideCount
                            )
                        )
                    }
                } else {
                    userAppsCount++
                    val appName = try {
                        packageManager.getApplicationLabel(appInfo).toString()
                    } catch (e: Exception) {
                        appInfo.packageName
                    }
                    
                    val appIcon = try {
                        packageManager.getApplicationIcon(appInfo.packageName)
                    } catch (e: Exception) {
                        null
                    }
                    
                    // Add user-installed apps
                    installedAppsList.add(
                        InstalledApp(
                            appId = appInfo.packageName,
                            appName = appName,
                            icon = appIcon,
                            isSelected = isSelected,
                            dailyLimitMs = dailyLimitMs,
                            overrideCount = overrideCount
                        )
                    )
                }
            }
            
            // Sort by app name
            installedAppsList.sortBy { it.appName }
            _installedApps.value = installedAppsList
            
            val selectedApps = installedAppsList.filter { it.isSelected }
            if (selectedApps.isNotEmpty()) {
            }
            if (installedAppsList.isNotEmpty()) {
            } else {
            }
        }
    }
    
    fun toggleAppSelection(appId: String) {
        val currentApps = _installedApps.value?.toMutableList() ?: return
        val appIndex = currentApps.indexOfFirst { it.appId == appId }
        
        if (appIndex != -1) {
            val app = currentApps[appIndex]
            val newIsSelected = !app.isSelected
            
            if (newIsSelected) {
                // If selecting the app, set default limits (5 minutes daily)
                val newDailyLimitMs = TimeUnit.MINUTES.toMillis(5)
                val newOverrideCount = 2
                
                currentApps[appIndex] = app.copy(
                    isSelected = newIsSelected,
                    dailyLimitMs = newDailyLimitMs,
                    overrideCount = newOverrideCount
                )
                
            } else {
                // If deselecting the app, clear limits and remove from database
                currentApps[appIndex] = app.copy(
                    isSelected = newIsSelected,
                    dailyLimitMs = 0L,
                    overrideCount = 0
                )
                
                // Remove from database immediately
                viewModelScope.launch {
                    val appToDelete = App(
                        appId = app.appId,
                        appName = app.appName,
                        icon = null,
                        dailyLimit = 0L,
                        remainingBalance = 0L,
                        overrideCount = 0,
                        isEnabled = false
                    )
                    repository.deleteApp(appToDelete)
                }
                
            }
            
            _installedApps.value = currentApps
            updateSelectedApps()
        }
    }
    
    fun updateAppLimit(appId: String, dailyLimitMinutes: Int, overrideCount: Int) {
        val currentApps = _installedApps.value?.toMutableList() ?: return
        val appIndex = currentApps.indexOfFirst { it.appId == appId }
        
        if (appIndex != -1) {
            val app = currentApps[appIndex]
            val dailyLimitMs = TimeUnit.MINUTES.toMillis(dailyLimitMinutes.toLong())
            currentApps[appIndex] = app.copy(
                dailyLimitMs = dailyLimitMs,
                overrideCount = overrideCount
            )
            _installedApps.value = currentApps
            updateSelectedApps()
            
        }
    }
    
    private fun updateSelectedApps() {
        val selected = _installedApps.value?.filter { it.isSelected } ?: emptyList()
        _selectedApps.value = selected
    }
    
    fun saveSelectedApps() {
        viewModelScope.launch {
            // Get current saved apps to avoid duplicates
            val currentSavedApps = repository.allApps.value ?: emptyList()
            val currentSavedAppIds = currentSavedApps.map { it.appId }.toSet()
            
            // Save only newly selected apps that aren't already saved
            val appsToSave = _installedApps.value?.filter { app ->
                app.isSelected && !currentSavedAppIds.contains(app.appId)
            }?.map { installedApp ->
                App(
                    appId = installedApp.appId,
                    appName = installedApp.appName,
                    icon = null, // We'll store icon as string later if needed
                    dailyLimit = installedApp.dailyLimitMs,
                    remainingBalance = installedApp.dailyLimitMs, // Start with full balance
                    overrideCount = installedApp.overrideCount,
                    isEnabled = true
                )
            } ?: emptyList()
            
            if (appsToSave.isNotEmpty()) {
                repository.insertApps(appsToSave)
            } else {
            }
        }
    }
    
    fun getSelectedAppsCount(): Int {
        return _selectedApps.value?.size ?: 0
    }
    
    fun getConfiguredAppsCount(): Int {
        return _installedApps.value?.count { app ->
            app.isSelected
        } ?: 0
    }
} 