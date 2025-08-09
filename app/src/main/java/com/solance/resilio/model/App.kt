package com.solance.resilio.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "apps")
data class App(
    @PrimaryKey
    val appId: String, // package name
    val appName: String,
    val icon: String? = null,
    val dailyLimit: Long = 0L, // in milliseconds
    val remainingBalance: Long = 0L, // in milliseconds
    val overrideCount: Int = 0,
    val isEnabled: Boolean = true,
    val lastResetDate: String? = null
) 
