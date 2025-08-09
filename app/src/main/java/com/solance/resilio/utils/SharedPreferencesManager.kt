package com.solance.resilio.utils

import android.content.Context
import android.content.SharedPreferences

class SharedPreferencesManager(context: Context) {
    private val sharedPreferences: SharedPreferences = context.getSharedPreferences(
        "TimedAppRestrictorPrefs",
        Context.MODE_PRIVATE
    )
    
    fun isFirstLaunch(): Boolean {
        return sharedPreferences.getBoolean("is_first_launch", true)
    }
    
    fun setFirstLaunchComplete() {
        sharedPreferences.edit().putBoolean("is_first_launch", false).apply()
    }
} 