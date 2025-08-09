package com.solance.resilio.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.solance.resilio.TimedAppRestrictorApplication
import com.solance.resilio.data.AppDatabase
import com.solance.resilio.model.App
import com.solance.resilio.repo.AppRepository
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository: AppRepository
    private val _allApps = MutableLiveData<List<App>>()
    val allApps: LiveData<List<App>> = _allApps
    
    init {
        val appDao = AppDatabase.getDatabase(application).appDao()
        repository = AppRepository(appDao)
        
        viewModelScope.launch {
            loadAppsFromDatabase()
        }
    }
    
    private suspend fun loadAppsFromDatabase() {
        try {
            val apps = repository.getSavedApps()
            _allApps.postValue(apps)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    fun refreshApps() {
        viewModelScope.launch {
            try {
                val apps = repository.getSavedApps()
                _allApps.postValue(apps) // Update the MutableLiveData
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    fun clearDatabase() {
        viewModelScope.launch {
            try {
                repository.clearAllApps()
                _allApps.postValue(emptyList()) // Clear the MutableLiveData
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    fun insertApp(app: App) = viewModelScope.launch {
        try {
            repository.insertApp(app)
            refreshApps() // Refresh to update the UI
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    fun updateApp(app: App) = viewModelScope.launch {
        try {
            repository.updateApp(app)
            
            // Immediately update the local state
            val currentApps = _allApps.value?.toMutableList() ?: mutableListOf()
            val appIndex = currentApps.indexOfFirst { it.appId == app.appId }
            
            if (appIndex != -1) {
                currentApps[appIndex] = app
                _allApps.postValue(currentApps)
            } else {
                // If app not found in current list, refresh from database
                refreshApps()
            }
            
            // Notify service manager about the update
            try {
                val serviceManager = TimedAppRestrictorApplication.getInstance().getServiceManager()
                // The service will get fresh data from the repository on next check
            } catch (e: Exception) {
                // Service manager notification failed
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    fun deleteApp(app: App) = viewModelScope.launch {
        try {
            repository.deleteApp(app)
            
            // Update the local state
            val currentApps = _allApps.value?.toMutableList() ?: mutableListOf()
            currentApps.removeAll { it.appId == app.appId }
            _allApps.postValue(currentApps)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    // Test function to manually trigger daily reset
    fun testDailyReset() = viewModelScope.launch {
        try {
            val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
            repository.resetDailyLimits(today)
            
            // Force refresh the apps list to update UI
            val apps = repository.getSavedApps()
            println("DEBUG: After reset, found ${apps.size} apps")
            apps.forEach { app ->
                println("DEBUG: App ${app.appName} - Daily limit: ${app.dailyLimit}, Remaining: ${app.remainingBalance}")
            }
            _allApps.postValue(apps)
            
            // Also refresh the service manager to update any running services
            try {
                val serviceManager = TimedAppRestrictorApplication.getInstance().getServiceManager()
                // The service will get fresh data from the repository on next check
            } catch (e: Exception) {
                // Service manager notification failed
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    fun getRemainingTimeMs(app: App): Long {
        return app.remainingBalance
    }
    
    fun getRemainingTimeColor(app: App): String {
        val remaining = app.remainingBalance
        val total = app.dailyLimit
        
        return when {
            total == 0L -> "gray"
            remaining <= 0 -> "red"
            remaining <= total * 0.2 -> "orange"
            remaining <= total * 0.5 -> "yellow"
            else -> "green"
        }
    }
    
    fun formatTimeFromMs(milliseconds: Long): String {
        val hours = TimeUnit.MILLISECONDS.toHours(milliseconds)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(milliseconds) % 60
        
        return if (hours > 0) {
            "${hours}h ${minutes}m"
        } else {
            "${minutes}m"
        }
    }
    
    fun formatTimeFromMinutes(minutes: Int): String {
        val hours = minutes / 60
        val mins = minutes % 60
        return if (hours > 0) {
            "${hours}h ${mins}m"
        } else {
            "${mins}m"
        }
    }
    
    fun convertMinutesToMs(minutes: Int): Long {
        return TimeUnit.MINUTES.toMillis(minutes.toLong())
    }
    
    fun convertMsToMinutes(milliseconds: Long): Int {
        return TimeUnit.MILLISECONDS.toMinutes(milliseconds).toInt()
    }
    
    fun updateAllAppsTo5Minutes() = viewModelScope.launch {
        try {
            val apps = repository.getSavedApps()
            val updatedApps = apps.map { app ->
                app.copy(
                    dailyLimit = TimeUnit.MINUTES.toMillis(5),
                    remainingBalance = TimeUnit.MINUTES.toMillis(5)
                )
            }
            
            updatedApps.forEach { app ->
                repository.updateApp(app)
            }
            
            refreshApps() // Refresh to update the UI
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
} 